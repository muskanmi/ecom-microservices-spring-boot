package com.ecommerce.catalogservice.storage;

import java.io.IOException;
import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

/**
 * Stores images in any S3-compatible bucket (MinIO locally, AWS S3 or Cloudflare R2 in the cloud).
 * The database keeps the full public URL, so browsers load images straight from the bucket/CDN
 * and the API is not involved when a page is shown.
 */
@Component
@Primary // the legacy local-disk bean also implements ImageStorage; S3 is the one to inject
@ConditionalOnProperty(name = "storage.type", havingValue = "s3")
public class S3ImageStorage implements ImageStorage {

    private final S3Client s3;
    private final LocalImageStorage legacy;
    private final String bucket;
    private final String publicBaseUrl;

    public S3ImageStorage(S3Client s3, S3Properties properties, LocalImageStorage legacy) {
        this.s3 = s3;
        this.legacy = legacy;
        this.bucket = properties.getBucket();
        String base = properties.getPublicUrl();
        this.publicBaseUrl = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    @Override
    public String store(Long productId, MultipartFile file) {
        String extension = ImageValidator.validate(file);
        String key = "products/" + productId + "/" + UUID.randomUUID() + "." + extension;
        try {
            s3.putObject(
                    PutObjectRequest.builder()
                            .bucket(bucket)
                            .key(key)
                            .contentType(file.getContentType())
                            .cacheControl("public, max-age=31536000, immutable")
                            .build(),
                    RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
        } catch (IOException e) {
            throw new RuntimeException("Could not read the uploaded image", e);
        }
        return publicBaseUrl + "/" + key;
    }

    @Override
    public void delete(String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) {
            return;
        }
        String prefix = publicBaseUrl + "/";
        if (imageUrl.startsWith(prefix)) {
            s3.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucket)
                    .key(imageUrl.substring(prefix.length()))
                    .build());
        } else {
            // Images uploaded before the move to S3 still live on local disk.
            legacy.delete(imageUrl);
        }
    }
}
