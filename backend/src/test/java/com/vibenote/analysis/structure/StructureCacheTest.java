package com.vibenote.analysis.structure;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.AnalysisDeletedEvent;
import com.vibenote.analysis.structure.StructureCache.Computed;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** WP-5 AC15 리뷰: 예산을 다 쓴 scope=all 결과는 잠깐만 다시 쓴다. */
class StructureCacheTest {

    private static final StructureProperties PROPERTIES =
            new StructureProperties(
                    150, 100, 1_000, Duration.ofSeconds(3), 8, 2, Duration.ofSeconds(1), 400, 600);

    private static final AnalysisStructureResponse EMPTY =
            new AnalysisStructureResponse(
                    List.of(), List.of(), List.of(), false, false, List.of(), false);

    @Test
    void WP5_AC15_예산을_다_쓴_all_결과는_잠깐_다시_쓰고_삭제하면_비운다() {
        StructureCache cache = new StructureCache(PROPERTIES, Duration.ofHours(1));
        AtomicInteger computed = new AtomicInteger();

        cache.get(
                1,
                StructureScope.ALL,
                () -> {
                    computed.incrementAndGet();
                    return new Computed(EMPTY, false, true);
                });
        cache.get(
                1,
                StructureScope.ALL,
                () -> {
                    computed.incrementAndGet();
                    return new Computed(EMPTY, false, true);
                });

        assertThat(computed).hasValue(1);
        assertThat(cache.contains(1, StructureScope.ALL)).isTrue();

        cache.evict(new AnalysisDeletedEvent(1));
        assertThat(cache.contains(1, StructureScope.ALL)).isFalse();
    }

    @Test
    void WP5_AC15_잠깐_두는_시간이_지나면_다시_계산하고_keepBriefly가_아니면_두지_않는다() {
        StructureCache expired = new StructureCache(PROPERTIES, Duration.ofNanos(1));
        AtomicInteger computed = new AtomicInteger();
        for (int i = 0; i < 2; i++) {
            expired.get(
                    1,
                    StructureScope.ALL,
                    () -> {
                        computed.incrementAndGet();
                        return new Computed(EMPTY, false, true);
                    });
        }
        assertThat(computed).hasValue(2);

        StructureCache cache = new StructureCache(PROPERTIES, Duration.ofHours(1));
        cache.get(2, StructureScope.SELECTED, () -> new Computed(EMPTY, false));
        assertThat(cache.contains(2, StructureScope.SELECTED)).isFalse();
    }
}
