package com.fitory.size.application;

import com.fitory.size.application.product.ProductNotFoundException;
import com.fitory.size.application.product.ProductSizeInfo;
import com.fitory.size.application.product.ProductUnavailableException;
import com.fitory.size.domain.recommend.RecommendationResult;
import com.fitory.size.domain.recommend.Recommender;
import com.fitory.size.domain.recommend.TargetProduct;
import com.fitory.size.infra.client.ProductSizeClient;
import org.springframework.stereotype.Service;

@Service
public class RecommendationService {

    private final ProductSizeClient products;
    private final CandidateReader candidates;
    private final Recommender recommender;

    public RecommendationService(ProductSizeClient products, CandidateReader candidates, Recommender recommender) {
        this.products = products;
        this.candidates = candidates;
        this.recommender = recommender;
    }

    /** memberId가 null이면(비로그인) product를 부르지 않고 LOGIN_REQUIRED를 준다. */
    public RecommendationResult recommend(Long memberId, long productId) {
        if (memberId == null) {
            return RecommendationResult.loginRequired();
        }
        ProductSizeInfo product = fetch(productId);
        TargetProduct target = new TargetProduct(product.category(), product.subType(), product.fit(),
                product.shoulderType(), product.silhouette(), product.sizes());
        RecommendationInputs inputs = candidates.read(memberId, product.category());
        return recommender.recommend(target, inputs.candidates(), inputs.preference());
    }

    /** product 실패는 503으로 돌려준다. 화면은 추천 카드에만 "추천을 불러오지 못했습니다"를 보여 준다(9장). */
    private ProductSizeInfo fetch(long productId) {
        try {
            return products.product(productId);
        } catch (ProductNotFoundException e) {
            throw new ApiException(ErrorCode.PRODUCT_NOT_FOUND);
        } catch (ProductUnavailableException e) {
            throw new ApiException(ErrorCode.DEPENDENCY_UNAVAILABLE);
        }
    }
}
