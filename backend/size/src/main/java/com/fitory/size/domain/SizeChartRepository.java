package com.fitory.size.domain;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SizeChartRepository extends JpaRepository<SizeChart, SizeChart.Key> {

    /** 라벨 하나의 항목별 범위. 상의는 CHEST, 바지 문자는 WAIST와 HIP, 바지 인치는 WAIST. */
    List<SizeChart> findBySystemAndLabel(SizeSystem system, String label);

    boolean existsBySystemAndLabel(SizeSystem system, String label);

    /** 표기별 라벨. 표기 안에서는 작은 사이즈부터(그 라벨의 가장 작은 min_cm 순). */
    @Query("""
            select new com.fitory.size.domain.SizeChartLabel(c.system, c.label)
            from SizeChart c
            group by c.system, c.label
            order by c.system, min(c.minCm)""")
    List<SizeChartLabel> findLabels();
}
