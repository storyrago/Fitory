package com.fitory.ranking.infra;

import com.fitory.ranking.domain.ActivityRepository;
import com.fitory.ranking.domain.BusinessTime;
import com.fitory.ranking.domain.picks.SubTypeActivity;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcActivityRepository implements ActivityRepository {

    private record Views(int count, LocalDate last) {}

    private final JdbcClient jdbc;

    public JdbcActivityRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<SubTypeActivity> activity(long memberId, LocalDate since) {
        Map<String, Views> views = new LinkedHashMap<>();
        jdbc.sql("""
                        SELECT s.sub_type, count(*) AS views, max(v.view_date) AS last_viewed
                        FROM member_views v JOIN product_stats s ON s.product_id = v.product_id
                        WHERE v.member_id = ? AND v.view_date >= ?
                        GROUP BY s.sub_type""")
                .params(memberId, since)
                .query((RowCallbackHandler) rs -> {
                    views.put(rs.getString("sub_type"),
                            new Views(rs.getInt("views"), rs.getObject("last_viewed", LocalDate.class)));
                });
        Map<String, Integer> purchases = new LinkedHashMap<>();
        jdbc.sql("""
                        SELECT s.sub_type, count(*) AS purchases
                        FROM member_purchases p JOIN product_stats s ON s.product_id = p.product_id
                        WHERE p.member_id = ? AND p.confirmed_at >= ? AND p.cancelled_quantity < p.quantity
                        GROUP BY s.sub_type""")
                .params(memberId, OffsetDateTime.ofInstant(BusinessTime.startOfDay(since), ZoneOffset.UTC))
                .query((RowCallbackHandler) rs -> {
                    purchases.put(rs.getString("sub_type"), rs.getInt("purchases"));
                });

        List<SubTypeActivity> result = new ArrayList<>();
        views.forEach((subType, v) ->
                result.add(new SubTypeActivity(subType, v.count(), purchases.getOrDefault(subType, 0), v.last())));
        purchases.forEach((subType, count) -> {
            if (!views.containsKey(subType)) {
                result.add(new SubTypeActivity(subType, 0, count, null));
            }
        });
        return result;
    }
}
