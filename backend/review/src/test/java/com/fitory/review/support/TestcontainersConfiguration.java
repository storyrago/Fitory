package com.fitory.review.support;

import com.fitory.review.infra.storage.S3PhotoStorage;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.kafka.config.TopicBuilder;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(DockerImageName.parse("postgres:19-alpine"));
    }

    @Bean
    @ServiceConnection
    KafkaContainer kafkaContainer() {
        return new KafkaContainer(DockerImageName.parse("apache/kafka:4.4.0"));
    }

    /** 실제 환경에서는 order가 기동할 때 만든다. 테스트에는 order가 없으므로 같은 모양으로 만든다. */
    @Bean
    NewTopic orderEventsTopic() {
        return TopicBuilder.name("order-events").partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic orderEventsDltTopic() {
        return TopicBuilder.name("order-events.DLT").partitions(3).replicas(1).build();
    }

    /**
     * R2 대신 쓴다. 같은 S3 API라 S3PhotoStorage 코드는 그대로다.
     * Docker Hub의 minio/minio 이미지를 더 받을 수 없어 chainguard/minio를 다이제스트로 고정해 쓴다.
     */
    @Bean
    GenericContainer<?> minioContainer() {
        return new GenericContainer<>(DockerImageName.parse(
                "chainguard/minio@sha256:1d62b9f15204c202bb495aab15a1ab9e07b436cb14a9b31fc2934efe36166bfe"))
                .withEnv("MINIO_ROOT_USER", TestS3.ACCESS_KEY)
                .withEnv("MINIO_ROOT_PASSWORD", TestS3.SECRET_KEY)
                .withCommand("server", "/data")
                .withExposedPorts(9000)
                .waitingFor(Wait.forHttp("/minio/health/live").forPort(9000));
    }

    @Bean
    TestS3 testS3(GenericContainer<?> minioContainer) {
        if (!minioContainer.isRunning()) {
            minioContainer.start();
        }
        TestS3 s3 = new TestS3("http://" + minioContainer.getHost() + ":" + minioContainer.getMappedPort(9000));
        s3.createBucket();
        return s3;
    }

    /** 실제 빈(PhotoStorageConfig)은 R2 값이 없어 UnconfiguredPhotoStorage가 된다. 이 빈이 그보다 먼저 쓰인다. */
    @Bean
    @Primary
    SwitchablePhotoStorage testPhotoStorage(TestS3 testS3) {
        return new SwitchablePhotoStorage(new S3PhotoStorage(testS3.r2()));
    }
}
