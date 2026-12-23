package com.vibenote.interview;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class FeedbackAgreementTest {

    private static final InterviewEvidence AT = new InterviewEvidence(1, "OrderService.java", 3, 9);

    private static AnswerClaim supported(String text) {
        return new AnswerClaim(text, ClaimVerdict.SUPPORTED, AT, "코드에 있어요.");
    }

    private static InterviewMatch match(AnswerClaim... claims) {
        List<AnswerClaim> list = List.of(claims);
        return new InterviewMatch(
                list,
                new AnswerRubric(AnswerScoring.evidence(list), 4, 0, null, 60, "t", "t", null),
                "q",
                AT);
    }

    private static StoredFeedback.ConceptError error(String quote) {
        return new StoredFeedback.ConceptError(quote, "품절이어도 결제를 불러요.", null);
    }

    @Test
    void UX17_AC19_첨삭이_틀렸다고_짚은_말을_코드_대조가_확인됨으로_보이지_않는다() {
        InterviewMatch result =
                FeedbackAgreement.apply(
                        match(supported("품절이면 결제를 부르지 않고 주문을 끝낸다")),
                        "품절이면 결제를 부르지 않고 바로 주문을 끝냅니다.",
                        List.of(error("품절이면 결제를 부르지 않고 바로 주문을 끝냅니다.")));

        AnswerClaim claim = result.claims().get(0);
        assertThat(claim.verdict()).isEqualTo(ClaimVerdict.CONTRADICTED);
        assertThat(claim.evidence()).isNull();
        assertThat(claim.reason()).isEqualTo("품절이어도 결제를 불러요.");
        assertThat(result.rubric().evidence()).isZero();
        assertThat(result.rubric().why()).isEqualTo(2);
        assertThat(result.rubric().total()).isEqualTo(AnswerScoring.total(0.0, 2, 0, null));
    }

    @Test
    void UX17_AC19_첨삭이_짚지_않은_다른_주장은_그대로_둔다() {
        InterviewMatch result =
                FeedbackAgreement.apply(
                        match(
                                supported("주문 저장과 재고 차감을 한 트랜잭션으로 묶는다"),
                                supported("품절이면 결제를 부르지 않고 주문을 끝낸다")),
                        "주문 저장과 재고 차감을 한 트랜잭션으로 묶습니다. 품절이면 결제를 부르지 않고 바로 주문을 끝냅니다.",
                        List.of(error("품절이면 결제를 부르지 않고 바로 주문을 끝냅니다.")));

        assertThat(result.claims())
                .extracting(AnswerClaim::verdict)
                .containsExactly(ClaimVerdict.SUPPORTED, ClaimVerdict.CONTRADICTED);
        assertThat(result.rubric().evidence()).isEqualTo(2.5);
        assertThat(result.rubric().why()).isEqualTo(4);
    }

    @Test
    void UX17_AC19_주어나_부정만_다른_맞는_문장은_틀린_문장과_섞이지_않는다() {
        String wrong = "컨트롤러는 트랜잭션 경계를 관리합니다";
        for (String right : List.of("서비스는 트랜잭션 경계를 관리합니다", "컨트롤러는 트랜잭션 경계를 관리하지 않습니다")) {
            InterviewMatch result =
                    FeedbackAgreement.apply(
                            match(supported(right), supported(wrong)),
                            right + ". " + wrong + ".",
                            List.of(error(wrong + ".")));

            assertThat(result.claims())
                    .as(right)
                    .extracting(AnswerClaim::verdict)
                    .containsExactly(ClaimVerdict.SUPPORTED, ClaimVerdict.CONTRADICTED);
        }
    }

    @Test
    void UX17_AC19_짚은_곳이_없거나_대조를_못_했으면_바꾸지_않는다() {
        InterviewMatch before = match(supported("품절이면 결제를 부르지 않는다"));

        assertThat(FeedbackAgreement.apply(before, "x", List.of())).isSameAs(before);
        assertThat(FeedbackAgreement.apply(null, "x", List.of(error("x")))).isNull();
    }
}
