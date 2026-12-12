package com.vibenote.analysis.pipeline;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

/** WP-5 AC32: 중점 낱말과 선별 점수 +5. */
class FocusWordsTest {

    @Test
    void WP5_AC32_2글자_이상_낱말을_소문자로_앞에서부터_5개까지_뽑는다() {
        assertThat(FocusWords.of("로그인과 JWT 인증 흐름")).containsExactly("로그인과", "jwt", "인증", "흐름");
        assertThat(FocusWords.of("a b, Auth/auth · c ORDER Pay cart user mail"))
                .containsExactly("auth", "order", "pay", "cart", "user");
        assertThat(FocusWords.of(null)).isEmpty();
        assertThat(FocusWords.of("  ")).isEmpty();
    }

    @Test
    void WP5_AC32_경로에_낱말이_들면_관련_파일이다() {
        List<String> words = FocusWords.of("JWT 인증");
        assertThat(FocusWords.matches("src/main/java/a/JwtTokenProvider.java", words)).isTrue();
        assertThat(FocusWords.matches("src/main/java/a/TodoService.java", words)).isFalse();
        assertThat(FocusWords.matches("src/main/java/a/JwtTokenProvider.java", List.of()))
                .isFalse();
    }

    @Test
    void WP5_AC32_경로에_중점_낱말이_든_파일은_점수가_5_높아_선별에_든다() {
        ImportanceRanker ranker =
                new ImportanceRanker(
                        new SelectionProperties(3, 50_000_000, Duration.ofSeconds(10)));
        List<SourceFile> index =
                List.of(
                        new SourceFile(
                                "src/main/java/a/AlphaService.java", "class AlphaService {}"),
                        new SourceFile("src/main/java/a/JwtService.java", "class JwtService {}"));

        RankedFile plain = ranker.rank(index, 1).get(0);
        List<RankedFile> focused = ranker.rank(index, 1, FocusWords.of("JWT"));

        assertThat(plain.path()).endsWith("AlphaService.java");
        assertThat(focused.get(0).path()).endsWith("JwtService.java");
        assertThat(focused.get(0).selected()).isTrue();
        RankedFile jwt =
                ranker.rank(index, 2).stream()
                        .filter(f -> f.path().endsWith("JwtService.java"))
                        .findFirst()
                        .orElseThrow();
        assertThat(focused.get(0).importance()).isEqualTo(jwt.importance() + 5);
    }
}
