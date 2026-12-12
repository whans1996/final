package com.vibenote.reviewplan;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.reviewplan.domain.CautionMerge;
import org.junit.jupiter.api.Test;

/** 이슈 461: 수준 본문 뒤에 공통 본문 "## 주의" 중 빠진 항목을 붙인다 (FE utils/conceptLevels.js levelContent와 같은 규칙). */
class CautionMergeTest {

    @Test
    void 이슈461_수준_본문에_없는_공통_주의_항목만_놓치기_쉬운_점으로_붙인다() {
        String common =
                "## 핵심\n- 서비스 메서드에 붙인다.\n\n## 주의\n- 같은 클래스 안 호출은 프록시를 거치지 않는다.\n"
                        + "- checked 예외는 롤백하지 않는다.\n";
        String level = "## 핵심\n- 본문\n\n## 주의\n- checked 예외는 롤백하지 않는다.";

        assertThat(CautionMerge.merge(level, common))
                .isEqualTo(
                        "## 핵심\n- 본문\n\n## 주의\n- checked 예외는 롤백하지 않는다.\n\n"
                                + "## 놓치기 쉬운 점\n- 같은 클래스 안 호출은 프록시를 거치지 않는다.");
    }

    @Test
    void 이슈461_문단_꼴_주의도_붙이고_더_읽기_링크_줄은_뺀다() {
        String level = "## 핵심\n- 본문";
        assertThat(CautionMerge.merge(level, "## 주의\n필드 주입은 불리하다.\n\n## 예시\n- 무시"))
                .isEqualTo("## 핵심\n- 본문\n\n## 놓치기 쉬운 점\n- 필드 주입은 불리하다.");
        assertThat(CautionMerge.merge(level, "## 주의\n- 출처를 명시한다.\n더 읽기: MDN https://x"))
                .isEqualTo("## 핵심\n- 본문\n\n## 놓치기 쉬운 점\n- 출처를 명시한다.");
    }

    @Test
    void 이슈461_빠진_항목이_없거나_주의_절이_없거나_한쪽이_비었으면_수준_본문_그대로() {
        assertThat(CautionMerge.merge("## 주의\n- A 주의", "## 주의\n- A 주의")).isEqualTo("## 주의\n- A 주의");
        assertThat(CautionMerge.merge("본문", "## 핵심\n- 핵심만")).isEqualTo("본문");
        assertThat(CautionMerge.merge("본문", null)).isEqualTo("본문");
        assertThat(CautionMerge.merge(null, "## 주의\n- A")).isNull();
    }
}
