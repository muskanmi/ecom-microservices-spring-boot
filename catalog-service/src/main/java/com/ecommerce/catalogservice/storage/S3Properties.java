package com.ecommerce.catalogservice.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Component
@ConditionalOnProperty(name = "storage.type", havingValue = "s3")
@ConfigurationProperties(prefix = "storage.s3")
public class S3Properties {

    /** Leave empty for AWS S3. Set for MinIO / Cloudflare R2. */
    private String endpoint = "";
    private String region = "us-east-1";
    private String bucket;
    private String accessKey;
    private String secretKey;
    /** Base URL browsers use to read images, e.g. http://localhost:9000/ecom-products */
    private String publicUrl;
    /** MinIO needs path-style URLs (host/bucket/key). */
    private boolean pathStyle = true;
}
