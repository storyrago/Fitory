package com.fitory.product.application;

/** 찜 버튼의 상태. wishCount는 지금 찜해 둔 사람 수다. */
public record WishView(boolean wished, int wishCount) {
}
