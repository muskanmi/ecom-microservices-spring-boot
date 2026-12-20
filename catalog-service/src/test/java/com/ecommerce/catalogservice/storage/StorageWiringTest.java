package com.ecommerce.catalogservice.storage;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/** Proves Spring can pick exactly one ImageStorage in each mode (this once failed at startup). */
class StorageWiringTest {

    @Configuration
    @EnableConfigurationProperties(S3Properties.class)
    @Import({S3Config.class, S3ImageStorage.class, LocalImageStorage.class})
    static class Wiring {
    }

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(Wiring.class);

    @Test
    void s3ModeInjectsTheS3StorageEvenThoughALegacyLocalBeanExists() {
        runner.withPropertyValues(
                        "storage.type=s3",
                        "storage.s3.endpoint=http://localhost:9099",
                        "storage.s3.bucket=ecom-products",
                        "storage.s3.access-key=test",
                        "storage.s3.secret-key=test",
                        "storage.s3.public-url=http://localhost:9099/ecom-products")
                .run(ctx -> {
                    assertThat(ctx).hasNotFailed();
                    assertThat(ctx.getBean(ImageStorage.class)).isInstanceOf(S3ImageStorage.class);
                });
    }

    @Test
    void localModeInjectsTheLocalStorage() {
        runner.withPropertyValues("storage.type=local", "storage.local.dir=target/test-uploads")
                .run(ctx -> {
                    assertThat(ctx).hasNotFailed();
                    assertThat(ctx.getBean(ImageStorage.class)).isInstanceOf(LocalImageStorage.class);
                });
    }
}
