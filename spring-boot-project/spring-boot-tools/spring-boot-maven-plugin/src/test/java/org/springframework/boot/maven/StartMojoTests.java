/*
 * Copyright 2026 the ltsboot contributors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.springframework.boot.maven;

import java.io.File;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import javax.management.MBeanServer;
import javax.management.ObjectName;
import javax.management.remote.JMXConnector;
import javax.management.remote.JMXConnectorFactory;
import javax.management.remote.JMXServiceURL;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Tests for {@code StartMojo} and {@code StopMojo} JMX authentication.
 *
 * @author ltsboot contributors
 */
class StartMojoTests {

	@TempDir
	Path tempDir;

	@Test
	void resolveJvmArgumentsEnablesAuthenticatedLoopbackJmx() throws Exception {
		Object mojo = createStartMojo(9001, this.tempDir);
		List<String> args = Arrays.asList(invokeResolveJvmArguments(mojo).asArray());
		Path passwordFile = this.tempDir.resolve("org.springframework.boot.jmxremote.password");
		Path accessFile = this.tempDir.resolve("org.springframework.boot.jmxremote.access");
		assertThat(args)
			.contains("-Dcom.sun.management.jmxremote", "-Dcom.sun.management.jmxremote.port=9001",
					"-Dcom.sun.management.jmxremote.rmi.port=9001", "-Dcom.sun.management.jmxremote.local.only=true",
					"-Dcom.sun.management.jmxremote.host=127.0.0.1", "-Dcom.sun.management.jmxremote.authenticate=true",
					"-Dcom.sun.management.jmxremote.password.file=" + passwordFile,
					"-Dcom.sun.management.jmxremote.password.toHashes=false",
					"-Dcom.sun.management.jmxremote.access.file=" + accessFile,
					"-Dcom.sun.management.jmxremote.ssl=false", "-Djava.rmi.server.hostname=127.0.0.1")
			.doesNotContain("-Dcom.sun.management.jmxremote.authenticate=false");
		assertThat(passwordFile).isRegularFile();
		assertThat(accessFile).isRegularFile();
		String passwordLine = new String(Files.readAllBytes(passwordFile), StandardCharsets.UTF_8).trim();
		assertThat(passwordLine).startsWith("maven-build ");
		String password = passwordLine.substring("maven-build ".length());
		assertThat(password).isNotBlank();
		String accessLine = new String(Files.readAllBytes(accessFile), StandardCharsets.UTF_8).trim();
		assertThat(accessLine).isEqualTo("maven-build readwrite");
		if (FileSystems.getDefault().supportedFileAttributeViews().contains("posix")) {
			Set<PosixFilePermission> passwordPermissions = Files.getPosixFilePermissions(passwordFile);
			assertThat(passwordPermissions).containsExactlyInAnyOrder(PosixFilePermission.OWNER_READ,
					PosixFilePermission.OWNER_WRITE);
			Set<PosixFilePermission> accessPermissions = Files.getPosixFilePermissions(accessFile);
			assertThat(accessPermissions).containsExactlyInAnyOrder(PosixFilePermission.OWNER_READ,
					PosixFilePermission.OWNER_WRITE);
		}
		assertThat(invokeStopMojoReadPassword(this.tempDir)).isEqualTo(password);
	}

	@Test
	void resolveJvmArgumentsGeneratesUniquePasswordPerMojo() throws Exception {
		Path dirOne = Files.createDirectories(this.tempDir.resolve("one"));
		Path dirTwo = Files.createDirectories(this.tempDir.resolve("two"));
		invokeResolveJvmArguments(createStartMojo(9001, dirOne));
		invokeResolveJvmArguments(createStartMojo(9002, dirTwo));
		Path passwordOne = dirOne.resolve("org.springframework.boot.jmxremote.password");
		Path passwordTwo = dirTwo.resolve("org.springframework.boot.jmxremote.password");
		assertThat(passwordOne).isRegularFile();
		assertThat(passwordTwo).isRegularFile();
		String contentOne = new String(Files.readAllBytes(passwordOne), StandardCharsets.UTF_8).trim();
		String contentTwo = new String(Files.readAllBytes(passwordTwo), StandardCharsets.UTF_8).trim();
		assertThat(contentOne).isNotEqualTo(contentTwo);
	}

	@Test
	void forkedJvmRequiresJmxAuthenticationAndAcceptsStopMojoCredentials() throws Exception {
		int jmxPort = findFreePort();
		Object mojo = createStartMojo(jmxPort, this.tempDir);
		List<String> command = new ArrayList<>();
		command.add(new File(System.getProperty("java.home"), "bin/java").getAbsolutePath());
		command.addAll(Arrays.asList(invokeResolveJvmArguments(mojo).asArray()));
		command.add("-cp");
		command.add(System.getProperty("java.class.path"));
		command.add(TestAdminApplication.class.getName());
		Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
		try {
			String password = invokeStopMojoReadPassword(this.tempDir);
			JMXConnector connector = waitForJmxConnector(process, jmxPort, password);
			try {
				JMXServiceURL serviceUrl = new JMXServiceURL(
						"service:jmx:rmi:///jndi/rmi://127.0.0.1:" + jmxPort + "/jmxrmi");
				assertThatExceptionOfType(SecurityException.class)
					.isThrownBy(() -> JMXConnectorFactory.connect(serviceUrl, null));
				assertThatExceptionOfType(SecurityException.class)
					.isThrownBy(() -> SpringApplicationAdminClient.connect(jmxPort, "wrong-password"));
				SpringApplicationAdminClient client = new SpringApplicationAdminClient(
						connector.getMBeanServerConnection(), SpringApplicationAdminClient.DEFAULT_OBJECT_NAME);
				waitUntilReady(client);
				try {
					client.stop();
				}
				catch (IOException ex) {
					// Forked JVM may exit before RMI returns (same as StopMojo)
				}
			}
			finally {
				try {
					connector.close();
				}
				catch (IOException ex) {
					// Forked JVM may already have exited after stop()
				}
			}
			assertThat(process.waitFor(10, TimeUnit.SECONDS)).isTrue();
			assertThat(process.exitValue()).isZero();
		}
		finally {
			process.destroyForcibly();
		}
	}

	private JMXConnector waitForJmxConnector(Process process, int port, String password) throws Exception {
		long deadline = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(15);
		IOException lastException = null;
		while (System.currentTimeMillis() < deadline && process.isAlive()) {
			try {
				return SpringApplicationAdminClient.connect(port, password);
			}
			catch (IOException ex) {
				lastException = ex;
				Thread.sleep(100);
			}
		}
		throw new IllegalStateException("Timed out waiting for forked JMX server on port " + port, lastException);
	}

	private void waitUntilReady(SpringApplicationAdminClient client) throws Exception {
		long deadline = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(15);
		while (System.currentTimeMillis() < deadline) {
			if (client.isReady()) {
				return;
			}
			Thread.sleep(100);
		}
		throw new IllegalStateException("Timed out waiting for TestAdminApplication MBean to be ready");
	}

	private int findFreePort() throws IOException {
		try (ServerSocket socket = new ServerSocket(0)) {
			return socket.getLocalPort();
		}
	}

	private Object createStartMojo(int jmxPort, Path buildDirectory) throws Exception {
		Class<?> startMojoClass = Class.forName("org.springframework.boot.maven.StartMojo");
		Object mojo = startMojoClass.getDeclaredConstructor().newInstance();
		setField(startMojoClass.getSuperclass(), mojo, "fork", true);
		setField(startMojoClass, mojo, "jmxPort", jmxPort);
		setFieldIfPresent(startMojoClass, mojo, "buildDirectory", buildDirectory.toString());
		return mojo;
	}

	private RunArguments invokeResolveJvmArguments(Object mojo) throws Exception {
		Method method = mojo.getClass().getDeclaredMethod("resolveJvmArguments");
		method.setAccessible(true);
		return (RunArguments) method.invoke(mojo);
	}

	private String invokeStopMojoReadPassword(Path buildDirectory) throws Exception {
		Class<?> stopMojoClass = Class.forName("org.springframework.boot.maven.StopMojo");
		Object stopMojo = stopMojoClass.getDeclaredConstructor().newInstance();
		setField(stopMojoClass, stopMojo, "buildDirectory", buildDirectory.toString());
		Method method = stopMojoClass.getDeclaredMethod("readPassword");
		method.setAccessible(true);
		return (String) method.invoke(stopMojo);
	}

	private void setField(Class<?> type, Object target, String name, Object value) throws Exception {
		Field field = type.getDeclaredField(name);
		field.setAccessible(true);
		field.set(target, value);
	}

	private void setFieldIfPresent(Class<?> type, Object target, String name, Object value) throws Exception {
		try {
			setField(type, target, name, value);
		}
		catch (NoSuchFieldException ex) {
			// Ignore before fix
		}
	}

	public static class TestAdminApplication {

		private static final Object LOCK = new Object();

		public static void main(String[] args) throws Exception {
			MBeanServer mbs = ManagementFactory.getPlatformMBeanServer();
			ObjectName name = new ObjectName(SpringApplicationAdminClient.DEFAULT_OBJECT_NAME);
			SpringApplicationAdmin mbean = new SpringApplicationAdmin();
			mbs.registerMBean(mbean, name);
			mbean.ready = true;
			long deadline = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(30);
			while (!mbean.shutdownInvoked && System.currentTimeMillis() < deadline) {
				synchronized (LOCK) {
					LOCK.wait(100);
				}
			}
		}

		public interface SpringApplicationAdminMXBean {

			boolean isReady();

			void shutdown();

		}

		static class SpringApplicationAdmin implements SpringApplicationAdminMXBean {

			private volatile boolean ready;

			private volatile boolean shutdownInvoked;

			@Override
			public boolean isReady() {
				return this.ready;
			}

			@Override
			public void shutdown() {
				this.shutdownInvoked = true;
				synchronized (LOCK) {
					LOCK.notifyAll();
				}
			}

		}

	}

}
