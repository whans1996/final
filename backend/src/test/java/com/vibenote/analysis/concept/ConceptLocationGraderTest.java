package com.vibenote.analysis.concept;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.EvidenceGrade;
import org.junit.jupiter.api.Test;

/** WP-5 AC3 개념 등장 위치의 줄 판정 (docs/specs/WP-5-code-map.md). */
class ConceptLocationGraderTest {

    @Test
    void WP5_AC3_줄_범위가_파일_안이면_CODE() {
        assertThat(ConceptLocationGrader.grade("L12-L30", 120))
                .isEqualTo(new ConceptLocation(12, 30, EvidenceGrade.CODE));
        assertThat(ConceptLocationGrader.grade("L120", 120))
                .isEqualTo(new ConceptLocation(120, 120, EvidenceGrade.CODE));
        assertThat(ConceptLocationGrader.grade(" L3-5 ", 10))
                .isEqualTo(new ConceptLocation(3, 5, EvidenceGrade.CODE));
    }

    @Test
    void WP5_AC3_파일_줄_수를_넘거나_형식이_틀리거나_파일이_없으면_AI() {
        ConceptLocation none = new ConceptLocation(null, null, EvidenceGrade.AI);
        assertThat(ConceptLocationGrader.grade("L118-L140", 120)).isEqualTo(none);
        assertThat(ConceptLocationGrader.grade("L30-L12", 120)).isEqualTo(none);
        assertThat(ConceptLocationGrader.grade("L0", 120)).isEqualTo(none);
        assertThat(ConceptLocationGrader.grade("12줄 근처", 120)).isEqualTo(none);
        assertThat(ConceptLocationGrader.grade("L99999999999", 120)).isEqualTo(none);
        assertThat(ConceptLocationGrader.grade(null, 120)).isEqualTo(none);
        assertThat(ConceptLocationGrader.grade("L1-L2", null)).isEqualTo(none);
    }
}
