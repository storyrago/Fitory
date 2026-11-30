package com.fitory.product.infra;

import com.fitory.product.domain.Category;
import com.fitory.product.domain.CodeTable;
import com.fitory.product.domain.MeasurementItem;
import com.fitory.product.domain.SubType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.simple.JdbcClient;

@Configuration
public class CodeTableConfig {

    /** 서비스가 시작할 때 한 번 읽는다. Flyway가 먼저 끝난 뒤에 실행된다. 행이 수십 개뿐인 기준 데이터라 엔티티를 만들지 않고 SQL로 읽는다. */
    @Bean
    CodeTable codeTable(JdbcClient jdbc) {
        List<SubType> subTypes = jdbc.sql("SELECT code, category, name, sort_order FROM sub_types")
                .query((rs, rowNum) -> new SubType(rs.getString("code"), Category.valueOf(rs.getString("category")),
                        rs.getString("name"), rs.getInt("sort_order")))
                .list();
        Map<String, List<MeasurementItem>> items = new HashMap<>();
        jdbc.sql("SELECT sub_type, item FROM sub_type_measurement_items ORDER BY sub_type, sort_order")
                .query((RowCallbackHandler) rs -> items
                        .computeIfAbsent(rs.getString("sub_type"), key -> new ArrayList<>())
                        .add(MeasurementItem.valueOf(rs.getString("item"))));
        items.replaceAll((key, value) -> List.copyOf(value));
        return new CodeTable(subTypes, items);
    }
}
