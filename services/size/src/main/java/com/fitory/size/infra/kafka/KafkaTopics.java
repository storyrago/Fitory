package com.fitory.size.infra.kafka;

/** 토픽과 소비자 그룹 이름. 토픽은 order가 만든다. */
public final class KafkaTopics {

    public static final String ORDER_EVENTS = "order-events";
    public static final String DLT_SUFFIX = ".DLT";
    public static final String ORDER_EVENTS_DLT = ORDER_EVENTS + DLT_SUFFIX;
    public static final String CONSUMER_GROUP = "size-service";
    public static final String DLT_CONSUMER_GROUP = "size-service-dlt";

    private KafkaTopics() {}
}
