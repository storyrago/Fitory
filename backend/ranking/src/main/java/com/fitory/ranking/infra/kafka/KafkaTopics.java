package com.fitory.ranking.infra.kafka;

/** 토픽과 소비자 그룹 이름. order-events와 order-events.DLT는 order가 만든다. */
public final class KafkaTopics {

    public static final String DLT_SUFFIX = ".DLT";
    public static final String ORDER_EVENTS = "order-events";
    public static final String ORDER_EVENTS_DLT = ORDER_EVENTS + DLT_SUFFIX;
    public static final String CONSUMER_GROUP = "ranking-service";
    public static final String DLT_CONSUMER_GROUP = "ranking-service-dlt";

    private KafkaTopics() {}
}
