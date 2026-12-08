package com.fitory.size.infra.client;

import com.fitory.size.application.product.ProductNotFoundException;
import com.fitory.size.application.product.ProductSizeInfo;
import com.fitory.size.application.product.ProductUnavailableException;
import com.fitory.size.application.product.SizeOption;
import com.fitory.size.application.product.VariantSizeInfo;
import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.ShoulderType;
import com.fitory.size.domain.Silhouette;
import com.fitory.size.domain.SubType;
import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class HttpProductSizeClient implements ProductSizeClient {

    private static final Logger log = LoggerFactory.getLogger(HttpProductSizeClient.class);

    private final RestClient productClient;

    public HttpProductSizeClient(@Qualifier("productClient") RestClient productClient) {
        this.productClient = productClient;
    }

    @Override
    public VariantSizeInfo variant(long variantId) {
        VariantBody b = fetch("/internal/variants/{id}/size-info", variantId, VariantBody.class);
        require(b.category(), "category");
        require(b.subType(), "subType");
        require(b.fit(), "fit");
        require(b.sizeLabel(), "sizeLabel");
        return new VariantSizeInfo(b.productId(), b.variantId(), b.brandName(), b.productName(), b.category(),
                b.subType(), b.fit(), b.shoulderType(), b.silhouette(), b.sizeLabel(), toMap(b.measurements()));
    }

    @Override
    public ProductSizeInfo product(long productId) {
        ProductBody b = fetch("/internal/products/{id}/size-info", productId, ProductBody.class);
        require(b.category(), "category");
        require(b.subType(), "subType");
        require(b.fit(), "fit");
        if (b.sizes() == null || b.sizes().isEmpty()) {
            throw new ProductUnavailableException("product 응답에 sizes가 비어 있습니다");
        }
        List<SizeOption> sizes = b.sizes().stream()
                .map(s -> {
                    require(s, "sizes 항목");
                    require(s.sizeLabel(), "sizes.sizeLabel");
                    return new SizeOption(s.variantId(), s.sizeLabel(), toMap(s.measurements()));
                })
                .toList();
        return new ProductSizeInfo(b.productId(), b.brandName(), b.productName(), b.category(), b.subType(), b.fit(),
                b.shoulderType(), b.silhouette(), sizes);
    }

    private <T> T fetch(String path, long id, Class<T> type) {
        try {
            T body = productClient.get().uri(path, id).retrieve().body(type);
            if (body == null) {
                throw new ProductUnavailableException("product가 빈 응답을 줬습니다: " + id);
            }
            return body;
        } catch (HttpClientErrorException.NotFound e) {
            throw new ProductNotFoundException(id);
        } catch (RestClientException e) {
            log.warn("product에 사이즈 정보를 묻지 못했습니다. 번호 {}: {}", id, e.getMessage());
            throw new ProductUnavailableException("product에 사이즈 정보를 묻지 못했습니다: " + id, e);
        }
    }

    private static Map<MeasurementItem, BigDecimal> toMap(List<MeasurementBody> measurements) {
        Map<MeasurementItem, BigDecimal> map = new EnumMap<>(MeasurementItem.class);
        if (measurements != null) {
            for (MeasurementBody m : measurements) {
                require(m, "measurements 항목");
                require(m.item(), "measurements.item");
                require(m.valueCm(), "measurements.valueCm");
                map.put(m.item(), m.valueCm());
            }
        }
        return map;
    }

    // 형태가 어긋난 응답은 늦게 NPE로 터지기 전에 여기서 막는다
    private static void require(Object value, String field) {
        if (value == null) {
            throw new ProductUnavailableException("product 응답에 " + field + " 값이 없습니다");
        }
    }

    record MeasurementBody(MeasurementItem item, BigDecimal valueCm) {
    }

    record VariantBody(long productId, long variantId, String brandName, String productName, Category category,
                       SubType subType, Fit fit, ShoulderType shoulderType, Silhouette silhouette, String sizeLabel,
                       List<MeasurementBody> measurements) {
    }

    record SizeBody(long variantId, String sizeLabel, List<MeasurementBody> measurements) {
    }

    record ProductBody(long productId, String brandName, String productName, Category category, SubType subType,
                       Fit fit, ShoulderType shoulderType, Silhouette silhouette, List<SizeBody> sizes) {
    }
}
