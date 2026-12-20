package com.ecommerce.catalogservice.storage;

import org.springframework.web.multipart.MultipartFile;

/**
 * Where product images live. The rest of the service only talks to this
 * interface, so the backing store (local disk, MinIO, AWS S3, Cloudflare R2)
 * is a configuration choice, not a code change.
 */
public interface ImageStorage {

    /**
     * Validates and stores the file for a product.
     *
     * @return the URL to save in the database (absolute for S3, "/uploads/..." for local disk)
     */
    String store(Long productId, MultipartFile file);

    /** Removes a previously stored image. Unknown or blank URLs are ignored. */
    void delete(String imageUrl);
}
