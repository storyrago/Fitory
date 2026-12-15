package com.fitory.ranking.infra;

import com.fitory.ranking.domain.ActivityRepository;
import com.fitory.ranking.domain.BusinessTime;
import com.fitory.ranking.domain.picks.SubTypeActivity;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
        OffsetDateTime sinceStart = OffsetDateTime.ofInstant(BusinessTime.startOfDay(since), ZoneOffset.UTC);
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
                .params(memberId, sinceStart)
                .query((RowCallbackHandler) rs -> {
                    purchases.put(rs.getString("sub_type"), rs.getInt("purchases"));
                });
        Map<String, Integer> wishes = new LinkedHashMap<>();
        jdbc.sql("""
                        SELECT s.sub_type, count(*) AS wishes
                        FROM member_wishes w JOIN product_stats s ON s.product_id = w.product_id
                        WHERE w.member_id = ? AND w.wished AND w.wished_at >= ?
                        GROUP BY s.sub_type""")
                .params(memberId, sinceStart)
                .query((RowCallbackHandler) rs -> {
                    wishes.put(rs.getString("sub_type"), rs.getInt("wishes"));
                });

        Set<String> subTypes = new LinkedHashSet<>(views.keySet());
        subTypes.addAll(purchases.keySet());
        subTypes.addAll(wishes.keySet());
        List<SubTypeActivity> result = new ArrayList<>();
        for (String subType : subTypes) {
            Views v = views.get(subType);
            result.add(new SubTypeActivity(subType, v == null ? 0 : v.count(), purchases.getOrDefault(subType, 0),
                    wishes.getOrDefault(subType, 0), v == null ? null : v.last()));
        }
        return result;
    }
}
