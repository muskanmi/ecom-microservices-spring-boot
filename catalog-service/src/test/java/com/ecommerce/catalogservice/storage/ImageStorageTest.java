package com.ecommerce.catalogservice.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

class ImageStorageTest {

    private static MockMultipartFile png() {
        return new MockMultipartFile("file", "shoe.png", "image/png", new byte[] {1, 2, 3});
    }

    @Test
    void validatorRejectsNonImagesEmptyAndHugeFiles() {
        var pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", new byte[] {1});
        var empty = new MockMultipartFile("file", "a.png", "image/png", new byte[0]);
        var huge = new MockMultipartFile("file", "a.png", "image/png",
                new byte[(int) ImageValidator.MAX_BYTES + 1]);

        assertThrows(IllegalArgumentException.class, () -> ImageValidator.validate(pdf));
        assertThrows(IllegalArgumentException.class, () -> ImageValidator.validate(empty));
        assertThrows(IllegalArgumentException.class, () -> ImageValidator.validate(huge));
        assertEquals("png", ImageValidator.validate(png()));
    }

    @Test
    void localStorageSavesAndDeletes(@TempDir Path dir) {
        var storage = new LocalImageStorage(dir.toString());

        String url = storage.store(7L, png());

        assertTrue(url.startsWith("/uploads/products/7/") && url.endsWith(".png"));
        Path saved = dir.resolve(url.substring("/uploads/".length()));
        assertTrue(Files.exists(saved));

        storage.delete(url);
        assertFalse(Files.exists(saved));
    }

    @Test
    void s3StorageUploadsToBucketAndReturnsPublicUrl(@TempDir Path dir) {
        S3Client s3 = mock(S3Client.class);
        var props = new S3Properties();
        props.setBucket("ecom-products");
        props.setPublicUrl("http://localhost:9000/ecom-products/");
        var storage = new S3ImageStorage(s3, props, new LocalImageStorage(dir.toString()));

        String url = storage.store(3L, png());

        var captor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3).putObject(captor.capture(), any(RequestBody.class));
        assertEquals("ecom-products", captor.getValue().bucket());
        assertEquals("image/png", captor.getValue().contentType());
        assertTrue(captor.getValue().key().startsWith("products/3/"));
        assertEquals("http://localhost:9000/ecom-products/" + captor.getValue().key(), url);
    }

    @Test
    void s3DeleteRemovesObjectForBucketUrlsAndFallsBackToDiskForLegacyUrls(@TempDir Path dir) throws Exception {
        S3Client s3 = mock(S3Client.class);
        var props = new S3Properties();
        props.setBucket("ecom-products");
        props.setPublicUrl("http://localhost:9000/ecom-products");
        var local = new LocalImageStorage(dir.toString());
        var storage = new S3ImageStorage(s3, props, local);

        storage.delete("http://localhost:9000/ecom-products/products/3/abc.png");
        var captor = ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(s3).deleteObject(captor.capture());
        assertEquals("products/3/abc.png", captor.getValue().key());

        Path legacyFile = dir.resolve("products/5/old.png");
        Files.createDirectories(legacyFile.getParent());
        Files.write(legacyFile, new byte[] {1});
        storage.delete("/uploads/products/5/old.png");
        assertFalse(Files.exists(legacyFile));
    }
}
