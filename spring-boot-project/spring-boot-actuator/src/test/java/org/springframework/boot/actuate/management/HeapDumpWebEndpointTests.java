/*
 * Copyright 2012-2021 the original author or authors.
 * Modifications Copyright 2026 the ltsboot contributors.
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

package org.springframework.boot.actuate.management;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import org.springframework.boot.actuate.endpoint.web.WebEndpointResponse;
import org.springframework.core.io.Resource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Tests for {@link HeapDumpWebEndpoint}.
 *
 * @author Andy Wilkinson
 */
class HeapDumpWebEndpointTests {

	@Test
	void parallelRequestProducesTooManyRequestsResponse() throws InterruptedException {
		CountDownLatch dumpingLatch = new CountDownLatch(1);
		CountDownLatch blockingLatch = new CountDownLatch(1);
		HeapDumpWebEndpoint slowEndpoint = new HeapDumpWebEndpoint(2500) {

			@Override
			protected HeapDumper createHeapDumper() {
				return (file, live) -> {
					dumpingLatch.countDown();
					blockingLatch.await();
				};
			}

		};
		Thread thread = new Thread(() -> slowEndpoint.heapDump(true));
		thread.start();
		dumpingLatch.await();
		assertThat(slowEndpoint.heapDump(true).getStatus()).isEqualTo(429);
		blockingLatch.countDown();
		thread.join();
	}

	@Test
	void heapDumpCreatesOwnerOnlyTempDirectoryAndHprofFile() throws Exception {
		assumeTrue(FileSystems.getDefault().supportedFileAttributeViews().contains("posix"));
		HeapDumpWebEndpoint endpoint = new HeapDumpWebEndpoint();
		WebEndpointResponse<Resource> response = endpoint.heapDump(true);
		assertThat(response.getStatus()).isEqualTo(200);
		Resource resource = response.getBody();
		assertThat(resource).isNotNull();
		Path dumpFile = resource.getFile().toPath();
		Path parentDir = dumpFile.getParent();
		try {
			Set<PosixFilePermission> filePermissions = Files.getPosixFilePermissions(dumpFile);
			assertThat(filePermissions).containsExactlyInAnyOrder(PosixFilePermission.OWNER_READ,
					PosixFilePermission.OWNER_WRITE);
			Set<PosixFilePermission> dirPermissions = Files.getPosixFilePermissions(parentDir);
			assertThat(dirPermissions).containsExactlyInAnyOrder(PosixFilePermission.OWNER_READ,
					PosixFilePermission.OWNER_WRITE, PosixFilePermission.OWNER_EXECUTE);
		}
		finally {
			try (InputStream inputStream = resource.getInputStream()) {
				assertThat(inputStream.read()).isNotEqualTo(-1);
			}
		}
		assertThat(dumpFile).doesNotExist();
		assertThat(parentDir).doesNotExist();
	}

	@Test
	void heapDumpWithCustomDumperRestrictsPermissionsToOwner() throws Exception {
		assumeTrue(FileSystems.getDefault().supportedFileAttributeViews().contains("posix"));
		HeapDumpWebEndpoint endpoint = new HeapDumpWebEndpoint() {

			@Override
			protected HeapDumper createHeapDumper() {
				return (file, live) -> Files.write(file.toPath(), "HEAPDUMP".getBytes(StandardCharsets.UTF_8));
			}

		};
		WebEndpointResponse<Resource> response = endpoint.heapDump(true);
		assertThat(response.getStatus()).isEqualTo(200);
		Resource resource = response.getBody();
		assertThat(resource).isNotNull();
		Path dumpFile = resource.getFile().toPath();
		Path parentDir = dumpFile.getParent();
		try {
			Set<PosixFilePermission> filePermissions = Files.getPosixFilePermissions(dumpFile);
			assertThat(filePermissions).containsExactlyInAnyOrder(PosixFilePermission.OWNER_READ,
					PosixFilePermission.OWNER_WRITE);
			Set<PosixFilePermission> dirPermissions = Files.getPosixFilePermissions(parentDir);
			assertThat(dirPermissions).containsExactlyInAnyOrder(PosixFilePermission.OWNER_READ,
					PosixFilePermission.OWNER_WRITE, PosixFilePermission.OWNER_EXECUTE);
		}
		finally {
			try (InputStream inputStream = resource.getInputStream()) {
				assertThat(inputStream.read()).isNotEqualTo(-1);
			}
		}
		assertThat(dumpFile).doesNotExist();
		assertThat(parentDir).doesNotExist();
	}

	@Test
	void heapDumpFailureCleansUpTempDirectory() {
		AtomicReference<File> dumpFile = new AtomicReference<>();
		HeapDumpWebEndpoint endpoint = new HeapDumpWebEndpoint() {

			@Override
			protected HeapDumper createHeapDumper() {
				return (file, live) -> {
					dumpFile.set(file);
					throw new IOException("Simulated dump failure");
				};
			}

		};
		WebEndpointResponse<Resource> response = endpoint.heapDump(true);
		assertThat(response.getStatus()).isEqualTo(500);
		assertThat(dumpFile.get()).isNotNull();
		assertThat(dumpFile.get()).doesNotExist();
		assertThat(dumpFile.get().getParentFile()).doesNotExist();
	}

}
