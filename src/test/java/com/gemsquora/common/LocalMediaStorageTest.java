package com.gemsquora.common;

import com.gemsquora.product.MediaType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LocalMediaStorageTest {
    @TempDir Path directory;

    @Test void storesAndDeletesValidatedImageInsideConfiguredDirectory() throws Exception {
        LocalMediaStorage storage = new LocalMediaStorage(directory.toString());
        byte[] pngHeader = {(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a};
        String filename = storage.store(new MockMultipartFile("file", "gem.png", "image/png", pngHeader), MediaType.IMAGE);
        assertTrue(filename.endsWith(".png"));
        assertTrue(Files.isRegularFile(directory.resolve(filename)));
        storage.delete(filename);
        assertFalse(Files.exists(directory.resolve(filename)));
    }

    @Test void rejectsContentWhoseSignatureDoesNotMatchTheSelectedType() {
        LocalMediaStorage storage = new LocalMediaStorage(directory.toString());
        MockMultipartFile fakeImage = new MockMultipartFile("file", "fake.png", "image/png", "%PDF-not-an-image".getBytes());
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> storage.store(fakeImage, MediaType.IMAGE));
        assertEquals(415, error.getStatusCode().value());
    }
}
