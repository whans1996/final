package com.vibenote.job.career;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** UX-7 AC83 공고 키워드 뽑기 (AI 없음, 카드 이름·별칭 사전). */
class PostingKeywordsTest {

    private static Map<String, Long> cards(String... names) {
        Map<String, Long> map = new LinkedHashMap<>();
        for (int i = 0; i < names.length; i++) {
            map.put(names[i], (long) i + 1);
        }
        return map;
    }

    private static List<String> keywords(String text, Map<String, Long> published) {
        return PostingKeywords.extract(text, published).stream()
                .map(PostingKeywords.Match::keyword)
                .toList();
    }

    @Test
    void UX7_AC83_별칭은_대소문자를_무시하고_공고에_나온_순서로_준다() {
        Map<String, Long> published =
                cards("IoC 컨테이너와 빈", "Redis 캐시 저장소", "엔티티 매핑 (@Entity·@Id·@GeneratedValue)");

        assertThat(keywords("REDIS 캐시와 jpa, 그리고 스프링", published))
                .containsExactly("Redis", "JPA", "Spring");
    }

    @Test
    void UX7_AC83_영문_별칭은_단어_경계에서만_맞고_한글은_막는_말_안에서_맞지_않는다() {
        Map<String, Long> published = cards("인터페이스와 다형성", "async/await와 Promise");

        assertThat(keywords("JavaScript 개발자, 자바스크립트 필수", published)).containsExactly("JavaScript");
        assertThat(keywords("Java/Kotlin 우대, 자바 경험", published)).containsExactly("Java");
        assertThat(keywords("Javas", published)).isEmpty();
    }

    @Test
    void UX7_AC83_카드_이름과_괄호_안_별칭도_찾고_한_카드는_한_번만_센다() {
        Map<String, Long> published =
                cards("의존성 주입 (DI)", "CORS", "교착 상태 (데드락)", "JOIN (INNER·LEFT)");

        List<PostingKeywords.Match> matches =
                PostingKeywords.extract("DI와 의존성 주입, CORS 설정, 데드락 경험, LEFT 정렬", published);

        assertThat(matches)
                .extracting(PostingKeywords.Match::keyword)
                .containsExactly("DI", "CORS", "데드락");
        assertThat(PostingKeywords.nameTerms("JOIN (INNER·LEFT)")).containsExactly("JOIN");
        assertThat(PostingKeywords.nameTerms("교착 상태 (데드락)")).containsExactly("교착 상태", "데드락");
    }

    @Test
    void UX7_AC83_공개_카드에_없는_사전_항목은_건너뛰고_빈_공고는_빈_목록() {
        assertThat(keywords("Spring Redis", cards("CORS"))).isEmpty();
        assertThat(keywords(null, cards("CORS"))).isEmpty();
        assertThat(keywords("  ", cards("CORS"))).isEmpty();
        assertThat(keywords("CORS", Map.of())).isEmpty();
    }

    @Test
    void UX7_AC83_키워드는_최대_30개() {
        Map<String, Long> published = new LinkedHashMap<>();
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 40; i++) {
            published.put("카드이름" + (char) ('가' + i), (long) i);
            text.append("카드이름").append((char) ('가' + i)).append(' ');
        }
        assertThat(PostingKeywords.extract(text.toString(), published)).hasSize(30);
    }

    // ── TR-1 AC4: 사전에 있지만 공개 카드가 없는 기술은 말없이 빠지지 않고 따로 준다 ──

    @Test
    void TR1_AC4_카드가_없는_기술은_공고에_나온_순서로_따로_준다() {
        Map<String, Long> published = cards("IoC 컨테이너와 빈");

        assertThat(
                        PostingKeywords.uncovered(
                                "Kafka·쿠버네티스(k8s) 운영, Spring 필수, kafka 재언급", published))
                .containsExactly("Kafka", "Kubernetes");
    }

    @Test
    void TR1_AC4_영문은_단어_경계에서만_맞고_카드로_잡힌_말은_다시_주지_않는다() {
        Map<String, Long> published = cards("IoC 컨테이너와 빈");

        assertThat(PostingKeywords.uncovered("Gopher Gohan Kafkaesque pythonic", published))
                .isEmpty();
        assertThat(PostingKeywords.uncovered("", published)).isEmpty();
        assertThat(PostingKeywords.uncovered(null, published)).isEmpty();
    }

    @Test
    void TR1_AC4_별칭의_대표_카드가_공개되지_않았으면_카드가_없는_기술로_준다() {
        assertThat(PostingKeywords.uncovered("Redis 캐시", cards("IoC 컨테이너와 빈")))
                .containsExactly("Redis");
        assertThat(PostingKeywords.uncovered("Redis 캐시", cards("Redis 캐시 저장소"))).isEmpty();
    }
}
