package com.fitory.ranking.domain.picks;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * 전체 자리를 점수 비율로 나눈다(최대 나머지 방식). 최소 자리보다 적게 받은 구역은 최소로 올리고,
 * 남은 자리를 나머지 구역끼리 다시 나눈다. 정수로만 계산해 결과가 늘 같다.
 */
public final class SlotAllocator {

    private SlotAllocator() {}

    /** scores는 0보다 큰 값. 구역 수 × min이 total을 넘으면 안 된다. */
    public static List<Integer> allocate(List<Integer> scores, int total, int min) {
        int n = scores.size();
        if (n == 0) {
            return List.of();
        }
        if ((long) n * min > total) {
            throw new IllegalArgumentException("구역 수 × 최소 자리가 전체 자리보다 많습니다: " + n + " × " + min + " > " + total);
        }
        boolean[] fixed = new boolean[n];
        int[] slots = new int[n];
        boolean changed = true;
        while (changed) {
            int free = total;
            long scoreSum = 0;
            for (int i = 0; i < n; i++) {
                if (fixed[i]) {
                    free -= min;
                } else {
                    scoreSum += scores.get(i);
                }
            }
            distribute(scores, fixed, free, scoreSum, slots);
            changed = false;
            for (int i = 0; i < n; i++) {
                if (!fixed[i] && slots[i] < min) {
                    fixed[i] = true;
                    slots[i] = min;
                    changed = true;
                }
            }
        }
        return Arrays.stream(slots).boxed().toList();
    }

    /** 고정하지 않은 구역에 free자리를 나눈다. 나머지가 같으면 앞 구역(점수가 높은 쪽)이 먼저 받는다. */
    private static void distribute(List<Integer> scores, boolean[] fixed, int free, long scoreSum, int[] slots) {
        List<Integer> open = new ArrayList<>();
        long[] remainders = new long[slots.length];
        int given = 0;
        for (int i = 0; i < slots.length; i++) {
            if (fixed[i]) {
                continue;
            }
            open.add(i);
            long quota = (long) free * scores.get(i);
            slots[i] = (int) (quota / scoreSum);
            remainders[i] = quota % scoreSum;
            given += slots[i];
        }
        open.sort(Comparator.comparingLong((Integer i) -> remainders[i]).reversed().thenComparingInt(i -> i));
        for (int k = 0; k < free - given; k++) {
            slots[open.get(k)]++;
        }
    }
}
