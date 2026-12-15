package com.fitory.product.infra.kafka;

/** 토픽과 소비자 그룹 이름. review-events와 그 DLT는 review가, wishlist-events와 그 DLT는 product가 만든다. */
public final class KafkaTopics {

    public static final String DLT_SUFFIX = ".DLT";
    public static final String REVIEW_EVENTS = "review-events";
    public static final String REVIEW_EVENTS_DLT = REVIEW_EVENTS + DLT_SUFFIX;
    public static final String WISHLIST_EVENTS = "wishlist-events";
    public static final String WISHLIST_EVENTS_DLT = WISHLIST_EVENTS + DLT_SUFFIX;
    public static final int PARTITIONS = 3;
    public static final String CONSUMER_GROUP = "product-service";
    public static final String DLT_CONSUMER_GROUP = "product-service-dlt";

    private KafkaTopics() {}
}
