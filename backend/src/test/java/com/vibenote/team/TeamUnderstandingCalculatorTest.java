package com.vibenote.team;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.team.TeamUnderstandingCalculator.Member;
import com.vibenote.team.TeamUnderstandingCalculator.Result;
import com.vibenote.team.domain.MemberAnswer;
import com.vibenote.team.domain.QuestionLayer;
import com.vibenote.team.dto.ModuleUnderstandingResponse;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** F-20b 팀 이해도 계산 (AC6·AC7). */
class TeamUnderstandingCalculatorTest {

    private static final LocalDateTime AT = LocalDateTime.of(2026, 11, 25, 15, 0);
    private static final Member A = new Member(1, "a", TeamRole.OWNER);
    private static final Member B = new Member(2, "b", TeamRole.MEMBER);
    private static final Member C = new Member(3, "c", TeamRole.MEMBER);

    /** userId의 풀이 하나를 문항 id 1..n의 정오로 만든다. */
    private static List<MemberAnswer> attempt(long userId, boolean... correct) {
        int score = 0;
        for (boolean c : correct) if (c) score++;
        List<MemberAnswer> rows = new ArrayList<>();
        for (int i = 0; i < correct.length; i++) {
            rows.add(
                    new MemberAnswer(
                            userId, 100 + userId, score, correct.length, AT, i + 1L, correct[i]));
        }
        return rows;
    }

    private static List<MemberAnswer> concat(List<MemberAnswer> a, List<MemberAnswer> b) {
        List<MemberAnswer> all = new ArrayList<>(a);
        all.addAll(b);
        return all;
    }

    @Test
    void AC6_레이어_순서대로_문항이_있는_모듈만_주고_모르는_레이어와_null은_기타다() {
        List<QuestionLayer> questions =
                List.of(
                        new QuestionLayer(1, "vue"),
                        new QuestionLayer(2, null),
                        new QuestionLayer(3, "controller"),
                        new QuestionLayer(4, "weird"),
                        new QuestionLayer(5, "domain"));

        Result r = TeamUnderstandingCalculator.calculate(questions, List.of(A), List.of());

        assertThat(r.modules())
                .extracting(ModuleUnderstandingResponse::layer)
                .containsExactly("controller", "vue", "domain", "other");
        assertThat(r.modules().get(3).questionCount()).isEqualTo(2);
    }

    @Test
    void AC6_정답률은_푼_멤버들의_맞힌_수_합을_문항_수_합으로_나눠_반올림한다() {
        List<QuestionLayer> questions =
                List.of(
                        new QuestionLayer(1, "service"),
                        new QuestionLayer(2, "service"),
                        new QuestionLayer(3, "service"));
        // A 2/3, B 0/3, C 안 풂 → 2/6 = 33.3 → 33 / A 2/3 → 66.7 → 67
        Result two =
                TeamUnderstandingCalculator.calculate(
                        questions,
                        List.of(A, B, C),
                        concat(attempt(1, true, true, false), attempt(2, false, false, false)));
        Result one =
                TeamUnderstandingCalculator.calculate(
                        questions, List.of(A, B, C), attempt(1, true, true, false));

        assertThat(two.solvedMemberCount()).isEqualTo(2);
        assertThat(two.modules().get(0).correctRate()).isEqualTo(33);
        assertThat(one.modules().get(0).correctRate()).isEqualTo(67);
        assertThat(two.members().get(0).lastAttempt().score()).isEqualTo(2);
        assertThat(two.members().get(0).modules().get(0).correct()).isEqualTo(2);
        assertThat(two.members().get(0).modules().get(0).total()).isEqualTo(3);
        assertThat(two.members().get(2).lastAttempt()).isNull();
        assertThat(two.members().get(2).modules()).isEmpty();
    }

    @Test
    void AC7_아무도_풀지_않았으면_정답률이_null이고_멤버_순서는_입력_순서다() {
        Result r =
                TeamUnderstandingCalculator.calculate(
                        List.of(new QuestionLayer(1, "mapper")), List.of(B, A), List.of());

        assertThat(r.solvedMemberCount()).isZero();
        assertThat(r.modules().get(0).correctRate()).isNull();
        assertThat(r.members()).extracting(m -> m.userId()).containsExactly(2L, 1L);
    }

    @Test
    void WP1_AC13_남의_SUMMARY_HIDDEN_행은_비우고_HIDDEN은_합계에서도_뺀다() {
        Member d = new Member(1, "d", TeamRole.OWNER, ShareLevel.DETAIL);
        Member sm = new Member(2, "s", TeamRole.MEMBER, ShareLevel.SUMMARY);
        Member h = new Member(3, "h", TeamRole.MEMBER, ShareLevel.HIDDEN);
        // #454: 합계에 든 SUMMARY가 하나면 합계를 숨기므로 푼 SUMMARY 멤버를 하나 더 둔다
        Member s2 = new Member(4, "s2", TeamRole.MEMBER, ShareLevel.SUMMARY);
        List<QuestionLayer> questions = List.of(new QuestionLayer(1, "service"));
        List<MemberAnswer> answers =
                concat(
                        concat(concat(attempt(1, true), attempt(2, false)), attempt(3, true)),
                        attempt(4, false));

        Result asOther =
                TeamUnderstandingCalculator.calculate(
                        questions, List.of(d, sm, h, s2), answers, 99L);
        // D 1/1 + S 0/1 + S2 0/1 = 33, H는 빠진다
        assertThat(asOther.solvedMemberCount()).isEqualTo(3);
        assertThat(asOther.modules().get(0).correctRate()).isEqualTo(33);
        assertThat(asOther.members().get(0).lastAttempt()).isNotNull();
        assertThat(asOther.members().get(1).lastAttempt()).isNull();
        assertThat(asOther.members().get(1).modules()).isEmpty();
        assertThat(asOther.members().get(1).shareLevel()).isEqualTo(ShareLevel.SUMMARY);
        assertThat(asOther.members().get(2).lastAttempt()).isNull();

        Result asHidden =
                TeamUnderstandingCalculator.calculate(
                        questions, List.of(d, sm, h, s2), answers, 3L);
        assertThat(asHidden.solvedMemberCount()).isEqualTo(3);
        assertThat(asHidden.modules().get(0).correctRate()).isEqualTo(33);
        assertThat(asHidden.members().get(2).lastAttempt().score()).isEqualTo(1);
    }

    @Test
    void 이슈454_리뷰_풀지_않은_SUMMARY는_세지_않아_정답률을_숨긴다() {
        Member d = new Member(1, "d", TeamRole.OWNER, ShareLevel.DETAIL);
        Member sm = new Member(2, "s", TeamRole.MEMBER, ShareLevel.SUMMARY);
        Member s2 = new Member(4, "s2", TeamRole.MEMBER, ShareLevel.SUMMARY);
        List<QuestionLayer> questions = List.of(new QuestionLayer(1, "service"));
        // 푼 사람 수 2(D·S)가 보이므로 S2가 풀지 않았으면 합계에서 S의 값이 드러난다
        List<MemberAnswer> answers = concat(attempt(1, true), attempt(2, false));

        Result r =
                TeamUnderstandingCalculator.calculate(questions, List.of(d, sm, s2), answers, 1L);

        assertThat(r.totalsHidden()).isTrue();
        assertThat(r.modules().get(0).correctRate()).isNull();
    }

    @Test
    void 이슈454_보는_사람과_DETAIL을_빼면_SUMMARY가_하나면_모듈_정답률을_숨긴다() {
        Member d = new Member(1, "d", TeamRole.OWNER, ShareLevel.DETAIL);
        Member sm = new Member(2, "s", TeamRole.MEMBER, ShareLevel.SUMMARY);
        Member h = new Member(3, "h", TeamRole.MEMBER, ShareLevel.HIDDEN);
        List<QuestionLayer> questions = List.of(new QuestionLayer(1, "service"));
        List<MemberAnswer> answers = concat(attempt(1, true), attempt(2, false));

        Result asDetail =
                TeamUnderstandingCalculator.calculate(questions, List.of(d, sm, h), answers, 1L);
        assertThat(asDetail.totalsHidden()).isTrue();
        assertThat(asDetail.modules().get(0).questionCount()).isEqualTo(1);
        assertThat(asDetail.modules().get(0).correctRate()).isNull();
        assertThat(asDetail.members().get(0).lastAttempt()).isNotNull();

        // 그 SUMMARY 본인이 보면 남은 SUMMARY가 없다
        Result asSummary =
                TeamUnderstandingCalculator.calculate(questions, List.of(d, sm, h), answers, 2L);
        assertThat(asSummary.totalsHidden()).isFalse();
        assertThat(asSummary.modules().get(0).correctRate()).isEqualTo(50);
    }
}
