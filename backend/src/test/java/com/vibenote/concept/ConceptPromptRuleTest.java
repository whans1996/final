package com.vibenote.concept;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/**
 * WP-1 AC23 (V6): 개념 추출이 만든 새 카드 초안은 공개 카드가 될 수 있으므로, 이 프로젝트의 클래스·파일 경로·코드 조각을 카드 본문에 쓰지 않게 프롬프트
 * 3개가 규칙을 둔다.
 */
class ConceptPromptRuleTest {

    static final String RULE =
            "새 카드의 `name`·`summary`·`body`·`levelSummaries`에는 이 프로젝트의 클래스·파일 경로·코드 조각을 쓰지 않는다"
                    + " (`contextNote`에만 쓴다).";

    @Test
    void AC23_개념_추출_프롬프트_3개에_새_카드_프로젝트_정보_금지_규칙이_있다() throws IOException {
        for (String level : new String[] {"beginner", "junior", "senior"}) {
            String path = "/prompts/concept/" + level + ".md";
            try (InputStream in = getClass().getResourceAsStream(path)) {
                assertThat(in).as(path).isNotNull();
                assertThat(new String(in.readAllBytes(), StandardCharsets.UTF_8))
                        .as(path)
                        .contains(RULE);
            }
        }
    }
}
