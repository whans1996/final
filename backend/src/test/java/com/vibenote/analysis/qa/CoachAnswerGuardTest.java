package com.vibenote.analysis.qa;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** FR-1c AC34 응답 검사 규칙 (LLM 없음). */
class CoachAnswerGuardTest {

    final QaQuiz quiz =
            new QaQuiz(
                    1L,
                    "역할은?",
                    "[\"저장과 재고 차감을 한 트랜잭션으로 묶어 함께 되돌린다\", \"로그만 남긴다\"]",
                    0,
                    "실패하면 저장 전체를 롤백한다는 뜻이에요",
                    "____ Order save()",
                    null,
                    null,
                    null,
                    null);

    @Test
    void FR1c_AC34_정답_보기와_15자_이상_이어서_겹치면_걸린다_공백_문장부호는_무시() {
        assertThat(CoachAnswerGuard.leaks("답은 저장과 재고 차감을, 한 트랜잭션으로 묶는 거예요", quiz)).isTrue();
        assertThat(CoachAnswerGuard.leaks("실패하면 저장 전체를 롤백한다는 뜻이라고 보세요", quiz)).isTrue();
    }

    @Test
    void FR1c_AC34_짧게_겹치거나_문항이_없으면_통과() {
        assertThat(CoachAnswerGuard.leaks("트랜잭션이 무엇을 묶는지 보세요", quiz)).isFalse();
        assertThat(CoachAnswerGuard.leaks("저장과 재고 차감", null)).isFalse();
        assertThat(
                        new QaQuiz(2L, "q", "[\"짧음\"]", 0, null, null, null, null, null, null)
                                .answerText())
                .isEqualTo("짧음");
        // 코드형 문항은 문제에 보이는 코드도 넣는다 (Codex 리뷰)
        assertThat(quiz.prompt())
                .contains("1) 저장과", "2) 로그만", "문제 코드:\n____ Order save()")
                .doesNotContain("롤백한다는");
    }

    @Test
    void FR1c_AC34_정답_번호를_말하거나_짧은_정답_보기를_통째로_옮기면_걸린다_리뷰() {
        QaQuiz code =
                new QaQuiz(
                        3L,
                        "전파 속성은?",
                        "[\"REQUIRED\", \"REQUIRES_NEW\", \"NEVER\"]",
                        1,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null);
        assertThat(CoachAnswerGuard.leaks("정답은 2번이에요", code)).isTrue();
        assertThat(CoachAnswerGuard.leaks("보기 2를 다시 보세요", code)).isTrue();
        assertThat(CoachAnswerGuard.leaks("requires_new 를 쓰면 새 트랜잭션이죠", code)).isTrue();
        // 줄 안내("2번째 줄")·다른 번호·다른 보기는 통과
        assertThat(CoachAnswerGuard.leaks("2번째 줄의 어노테이션을 다시 읽어 보세요", code)).isFalse();
        assertThat(CoachAnswerGuard.leaks("1번 보기와 무엇이 다를까요?", code)).isFalse();
        assertThat(CoachAnswerGuard.leaks("12번 줄을 보세요", code)).isFalse();
    }

    @Test
    void FR1c_AC34_정답_번호와_같은_줄_번호_안내는_통과하고_보기_번호는_계속_걸린다_Codex() {
        QaQuiz third =
                new QaQuiz(
                        4L,
                        "어노테이션은?",
                        "[\"@Service\", \"@Component\", \"@Transactional\"]",
                        2,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null);
        // 정답이 3번인데 코드 3번 줄·단계를 가리키는 정상 힌트
        assertThat(CoachAnswerGuard.leaks("OrderService.java의 3번 줄에 있는 어노테이션을 확인해 보세요", third))
                .isFalse();
        assertThat(CoachAnswerGuard.leaks("3번줄부터 읽어 보세요", third)).isFalse();
        assertThat(CoachAnswerGuard.leaks("3번 라인의 선언을 보세요", third)).isFalse();
        assertThat(CoachAnswerGuard.leaks("Line 3번을 다시 볼까요?", third)).isFalse();
        assertThat(CoachAnswerGuard.leaks("3번~7번 줄이 한 묶음이에요", third)).isFalse();
        assertThat(CoachAnswerGuard.leaks("3번부터 7번 줄까지 읽어 보세요", third)).isFalse();
        assertThat(CoachAnswerGuard.leaks("1~3번 줄을 차례로 읽어 보세요", third)).isFalse();
        assertThat(CoachAnswerGuard.leaks("이 흐름의 3번 단계가 무엇을 부르나요?", third)).isFalse();
        assertThat(CoachAnswerGuard.leaks("정답은 3번 줄 근처에서 찾을 수 있어요", third)).isFalse();
        // 보기 번호를 말하면 계속 걸린다 (줄 안내가 함께 있어도)
        assertThat(CoachAnswerGuard.leaks("3번이 맞아요", third)).isTrue();
        assertThat(CoachAnswerGuard.leaks("3번 보기를 고르세요", third)).isTrue();
        assertThat(CoachAnswerGuard.leaks("정답은 3번입니다", third)).isTrue();
        assertThat(CoachAnswerGuard.leaks("3번 줄을 보면 3번이 답인 걸 알 수 있어요", third)).isTrue();
        assertThat(CoachAnswerGuard.leaks("보기 3의 3번 줄을 보세요", third)).isTrue();
    }
}
