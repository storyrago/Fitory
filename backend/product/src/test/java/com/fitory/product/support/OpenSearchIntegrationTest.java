package com.fitory.product.support;

import com.fitory.product.search.OpenSearchClient;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.ImageFromDockerfile;

/** nori를 넣은 OpenSearch까지 띄우는 테스트. 컨테이너는 테스트 전체에서 하나만 띄우고, 테스트마다 인덱스를 지운다. */
public abstract class OpenSearchIntegrationTest extends IntegrationTest {

    private static final int PORT = 9200;

    // 이미지는 지우지 않고 남겨 다음 실행에서 다시 쓴다. 컨테이너는 Testcontainers가 끝날 때 지운다
    private static final GenericContainer<?> OPENSEARCH = new GenericContainer<>(
            new ImageFromDockerfile("fitory-opensearch-test", false)
                    .withDockerfile(Path.of("../../opensearch/Dockerfile")))
            .withEnv("discovery.type", "single-node")
            .withEnv("DISABLE_SECURITY_PLUGIN", "true")
            .withEnv("DISABLE_INSTALL_DEMO_CONFIG", "true")
            .withEnv("action.auto_create_index", "false")
            .withEnv("OPENSEARCH_JAVA_OPTS", "-Xms512m -Xmx512m")
            .withExposedPorts(PORT)
            .waitingFor(Wait.forHttp("/_cluster/health").forPort(PORT).withStartupTimeout(Duration.ofMinutes(3)));

    @DynamicPropertySource
    static void openSearchUrl(DynamicPropertyRegistry registry) {
        OPENSEARCH.start(); // 이미 떠 있으면 아무 일도 하지 않는다
        registry.add("fitory.search.url",
                () -> "http://" + OPENSEARCH.getHost() + ":" + OPENSEARCH.getMappedPort(PORT));
    }

    @Autowired
    protected OpenSearchClient openSearch;

    @BeforeEach
    void deleteIndexes() {
        openSearch.deleteIndex("products-*");
    }
}
