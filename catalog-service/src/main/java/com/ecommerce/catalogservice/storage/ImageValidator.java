package com.ecommerce.catalogservice.storage;

import java.util.Map;

import org.springframework.web.multipart.MultipartFile;

/** Accepts only real, reasonably small web images. */
public final class ImageValidator {

    public static final long MAX_BYTES = 5L * 1024 * 1024;

    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "image/gif", "gif");

    private ImageValidator() {
    }

    /** Throws if the file is not an acceptable image; returns the safe file extension. */
    public static String validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Image file is required");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("Image must be 5 MB or smaller");
        }
        String type = file.getContentType() == null ? "" : file.getContentType().toLowerCase();
        String extension = EXTENSIONS.get(type);
        if (extension == null) {
            throw new IllegalArgumentException("Only JPG, PNG, WebP or GIF images are allowed");
        }
        return extension;
    }
}
