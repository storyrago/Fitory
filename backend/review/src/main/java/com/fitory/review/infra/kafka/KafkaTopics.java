package com.fitory.review.infra.kafka;

/** 토픽과 소비자 그룹 이름. order-events는 order가, review-events는 review가 만든다. */
public final class KafkaTopics {

    public static final String DLT_SUFFIX = ".DLT";
    public static final String ORDER_EVENTS = "order-events";
    public static final String ORDER_EVENTS_DLT = ORDER_EVENTS + DLT_SUFFIX;
    public static final String REVIEW_EVENTS = "review-events";
    public static final String REVIEW_EVENTS_DLT = REVIEW_EVENTS + DLT_SUFFIX;
    public static final int PARTITIONS = 3;
    public static final String CONSUMER_GROUP = "review-service";
    public static final String DLT_CONSUMER_GROUP = "review-service-dlt";

    private KafkaTopics() {}
}
