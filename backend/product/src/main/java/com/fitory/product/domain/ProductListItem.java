package com.fitory.product.domain;

/**
 * 상품 목록의 카드 한 장. 별점은 review가 보낸 사본이다.
 *
 * @param status        목록 API는 판매 중인 상품만 주므로 ON_SALE이다. 찜 목록에서는 STOPPED일 수 있다
 * @param ratingAverage 소수 첫째 자리. 후기가 없으면 null
 * @param wishCount     지금 찜해 둔 사람 수
 * @param wished        로그인한 회원이 찜했는지. 비로그인이면 false
 */
public record ProductListItem(long id, long brandId, String brandName, String name, String mainImage,
                              int listPrice, int discountRate, int salePrice, boolean soldOut, String status,
                              Double ratingAverage, int reviewCount, int wishCount, boolean wished) {

    public ProductListItem withWished(boolean value) {
        return new ProductListItem(id, brandId, brandName, name, mainImage, listPrice, discountRate, salePrice,
                soldOut, status, ratingAverage, reviewCount, wishCount, value);
    }
}
