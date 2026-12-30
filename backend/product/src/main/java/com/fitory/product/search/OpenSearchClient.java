package com.fitory.product.search;

import java.io.ByteArrayOutputStream;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * OpenSearch를 HTTP로 부르고 오류를 구분한다. 다른 클래스는 HTTP를 모른다.
 *
 * <p>닿지 않음, 시간 초과, 429, 5xx는 {@link SearchUnavailableException}, 404는 {@link IndexMissingException}이다.
 * 그 밖의 4xx는 요청을 잘못 만든 것이라 {@link IllegalStateException}이다.
 */
@Component
public class OpenSearchClient {

    /** 검색과 색인이 쓰는 별칭. 실제 인덱스는 products-로 시작한다. */
    public static final String ALIAS = "products";

    private static final String INDEX_PATTERN = ALIAS + "-*";
    private static final MediaType NDJSON = MediaType.parseMediaType("application/x-ndjson");

    private final JsonMapper mapper = new JsonMapper();
    private final RestClient searchHttp;
    private final RestClient indexHttp;

    public OpenSearchClient(SearchProperties properties) {
        this.searchHttp = http(properties, properties.readTimeout());
        this.indexHttp = http(properties, properties.bulkTimeout());
    }

    private static RestClient http(SearchProperties properties, Duration readTimeout) {
        HttpClient http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(properties.connectTimeout())
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(readTimeout);
        return RestClient.builder().baseUrl(properties.url()).requestFactory(factory).build();
    }

    public void createIndex(String index, Map<String, Object> body) {
        send(indexHttp, HttpMethod.PUT, "/{index}", body, index);
    }

    /**
     * 문서를 덮어쓰고 지운다. 일부가 거부돼도 나머지는 반영된다. 이미 없는 문서를 지우는 것은 성공이다.
     * 문서 하나라도 429·5xx나 인덱스 없음이면 예외를 던진다. 다시 해도 결과가 같으므로 전체를 다시 하면 된다.
     */
    public BulkResult bulk(String index, List<ProductDocument> upserts, Collection<Long> deletes) {
        if (upserts.isEmpty() && deletes.isEmpty()) {
            return new BulkResult(Map.of());
        }
        ByteArrayOutputStream lines = new ByteArrayOutputStream();
        for (ProductDocument document : upserts) {
            writeLine(lines, Map.of("index", Map.of("_id", Long.toString(document.productId()))));
            writeLine(lines, IndexDefinition.source(document));
        }
        for (Long productId : deletes) {
            writeLine(lines, Map.of("delete", Map.of("_id", Long.toString(productId))));
        }
        // 별칭이 없을 때 products라는 이름의 인덱스가 생기지 않게 한다
        boolean requireAlias = ALIAS.equals(index);
        JsonNode response = exchange(indexHttp, HttpMethod.POST, "/{index}/_bulk?require_alias={requireAlias}",
                NDJSON, lines.toByteArray(), index, requireAlias);
        return new BulkResult(rejected(response));
    }

    private void writeLine(ByteArrayOutputStream lines, Map<String, Object> value) {
        lines.writeBytes(mapper.writeValueAsBytes(value));
        lines.write('\n');
    }

    private static Map<Long, String> rejected(JsonNode response) {
        Map<Long, String> rejected = new LinkedHashMap<>();
        for (JsonNode item : response.path("items")) {
            JsonNode result = item.iterator().next(); // {"index": {...}} 또는 {"delete": {...}}
            JsonNode error = result.path("error");
            if (error.isMissingNode()) {
                continue; // 없는 문서를 지우면 404지만 error가 없다
            }
            int status = result.path("status").asInt();
            String reason = reason(error);
            if (status == 404) {
                throw new IndexMissingException(reason);
            }
            if (isTemporary(status)) {
                throw new SearchUnavailableException(status + " " + reason);
            }
            rejected.put(Long.parseLong(result.path("_id").asString()), reason);
        }
        return rejected;
    }

    private static String reason(JsonNode error) {
        String reason = error.path("type").asString("") + ": " + error.path("reason").asString("");
        String cause = error.path("caused_by").path("reason").asString("");
        return cause.isEmpty() ? reason : reason + " (" + cause + ")";
    }

    /** 지금까지 넣은 문서를 검색과 count에 보이게 한다. */
    public void refresh(String index) {
        send(indexHttp, HttpMethod.POST, "/{index}/_refresh", null, index);
    }

    public long count(String index) {
        return send(indexHttp, HttpMethod.GET, "/{index}/_count", null, index).path("count").asLong();
    }

    /** 별칭을 이 인덱스로 옮기고 나머지 products-* 인덱스를 지운다. 한 요청이라 검색이 빈 별칭을 보지 않는다. */
    public void pointAlias(String index) {
        List<Map<String, Object>> actions = new ArrayList<>();
        actions.add(Map.of("add", Map.of("index", index, "alias", ALIAS)));
        for (String existing : send(indexHttp, HttpMethod.GET, "/{pattern}/_alias", null, INDEX_PATTERN)
                .propertyNames()) {
            if (!existing.equals(index)) {
                actions.add(Map.of("remove_index", Map.of("index", existing)));
            }
        }
        send(indexHttp, HttpMethod.POST, "/_aliases", Map.of("actions", actions));
    }

    /** 이미 없으면 아무 일도 하지 않는다. */
    public void deleteIndex(String index) {
        send(indexHttp, HttpMethod.DELETE, "/{index}?ignore_unavailable=true", null, index);
    }

    /** 별칭이 가리키는 인덱스. 별칭이 없으면 빈 값. */
    public Optional<IndexInfo> current() {
        try {
            JsonNode response = send(indexHttp, HttpMethod.GET, "/{alias}/_mapping", null, ALIAS);
            return response.propertyNames().stream().findFirst().map(name -> new IndexInfo(name,
                    response.path(name).path("mappings").path("_meta").path("schema_version").asInt(0)));
        } catch (IndexMissingException e) {
            return Optional.empty();
        }
    }

    /** 별칭에서 찾는다. 응답 제한 시간이 짧다. */
    public JsonNode search(Map<String, Object> body) {
        return send(searchHttp, HttpMethod.POST, "/{alias}/_search", body, ALIAS);
    }

    private JsonNode send(RestClient http, HttpMethod method, String uri, Map<String, Object> body,
                          Object... uriVariables) {
        byte[] json = body == null ? null : mapper.writeValueAsBytes(body);
        return exchange(http, method, uri, MediaType.APPLICATION_JSON, json, uriVariables);
    }

    private JsonNode exchange(RestClient http, HttpMethod method, String uri, MediaType contentType, byte[] body,
                              Object... uriVariables) {
        try {
            RestClient.RequestBodySpec request = http.method(method).uri(uri, uriVariables);
            if (body != null) {
                request.contentType(contentType).body(body);
            }
            return mapper.readTree(request.retrieve().requiredBody(byte[].class));
        } catch (RestClientResponseException e) {
            throw translate(e);
        } catch (RestClientException | JacksonException | IllegalStateException e) {
            // 연결 실패, 시간 초과, 비었거나 깨진 응답
            throw new SearchUnavailableException("OpenSearch의 응답을 받지 못했습니다: " + e.getMessage(), e);
        }
    }

    private static RuntimeException translate(RestClientResponseException e) {
        int status = e.getStatusCode().value();
        String message = "OpenSearch가 오류를 돌려줬습니다: " + e.getMessage();
        if (status == 404) {
            return new IndexMissingException(message, e);
        }
        if (isTemporary(status)) {
            return new SearchUnavailableException(message, e);
        }
        return new IllegalStateException(message, e);
    }

    private static boolean isTemporary(int status) {
        return status == 429 || status >= 500;
    }
}
