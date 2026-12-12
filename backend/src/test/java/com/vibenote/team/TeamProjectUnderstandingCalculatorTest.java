package com.vibenote.team;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.common.Level;
import com.vibenote.team.TeamProjectUnderstandingCalculator.Member;
import com.vibenote.team.TeamProjectUnderstandingCalculator.Result;
import com.vibenote.team.domain.BaseAnalysis;
import com.vibenote.team.domain.MemberAnswer;
import com.vibenote.team.domain.QuestionFile;
import com.vibenote.team.domain.QuestionNcsUnit;
import com.vibenote.team.dto.CorrectCountResponse;
import com.vibenote.team.dto.MemberModuleResponse;
import com.vibenote.team.dto.TeamProjectMemberResponse;
import com.vibenote.team.dto.TeamProjectModuleResponse;
import com.vibenote.team.dto.TeamProjectNcsUnitResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** 팀 프로젝트 이해도 순수 계산 (T-1a AC7·AC8, K-2b AC3·AC4). */
class TeamProjectUnderstandingCalculatorTest {

    private static final LocalDateTime AT = LocalDateTime.of(2026, 12, 3, 12, 0);
    private static final Member A = new Member(1, "a", TeamRole.OWNER);
    private static final Member B = new Member(2, "b", TeamRole.MEMBER);
    private static final Member C = new Member(3, "c", TeamRole.MEMBER);

    private static BaseAnalysis base(long userId, long analysisId, Long quizId) {
        BaseAnalysis base = new BaseAnalysis();
        ReflectionTestUtils.setField(base, "userId", userId);
        ReflectionTestUtils.setField(base, "analysisId", analysisId);
        ReflectionTestUtils.setField(base, "level", Level.JUNIOR);
        ReflectionTestUtils.setField(base, "createdAt", AT);
        ReflectionTestUtils.setField(base, "quizId", quizId);
        return base;
    }

    private static QuestionFile question(long quizId, long questionId, String layer, String path) {
        QuestionFile q = new QuestionFile();
        ReflectionTestUtils.setField(q, "quizId", quizId);
        ReflectionTestUtils.setField(q, "questionId", questionId);
        ReflectionTestUtils.setField(q, "layer", layer);
        ReflectionTestUtils.setField(q, "path", path);
        return q;
    }

    private static MemberAnswer answer(long userId, long questionId, boolean correct) {
        return new MemberAnswer(userId, 100 + userId, 0, 0, AT, questionId, correct);
    }

    @Test
    void AC7_모르는_레이어는_기타이고_담당_폴더로_내_담당과_안_만든_부분을_나눈다() {
        Result result =
                TeamProjectUnderstandingCalculator.calculate(
                        List.of(A, B, C),
                        Map.of(1L, base(1, 11, 21L), 2L, base(2, 12, 22L)),
                        List.of(
                                question(21, 1, "controller", "be/AuthController.java"),
                                question(21, 2, "weird", "fe/views/x.vue"),
                                question(21, 3, null, null),
                                question(22, 4, "service", "be/AuthService.java")),
                        List.of(
                                answer(1, 1, false),
                                answer(1, 2, true),
                                answer(1, 3, true),
                                answer(2, 4, true)),
                        Map.of(1L, List.of("fe/views")));

        assertThat(result.analyzedMemberCount()).isEqualTo(2);
        assertThat(result.solvedMemberCount()).isEqualTo(2);
        assertThat(result.modules())
                .containsExactly(
                        new TeamProjectModuleResponse("controller", 0, 1, 0),
                        new TeamProjectModuleResponse("service", 1, 1, 100),
                        new TeamProjectModuleResponse("other", 2, 2, 100));
        TeamProjectMemberResponse a = result.members().get(0);
        assertThat(a.modules())
                .containsExactly(
                        new MemberModuleResponse("controller", 0, 1),
                        new MemberModuleResponse("other", 2, 2));
        assertThat(a.mine()).isEqualTo(new CorrectCountResponse(1, 1));
        assertThat(a.notMine()).isEqualTo(new CorrectCountResponse(0, 1));
        TeamProjectMemberResponse b = result.members().get(1);
        assertThat(b.mine()).isNull();
        assertThat(b.notMine()).isNull();
        TeamProjectMemberResponse c = result.members().get(2);
        assertThat(c.analysis()).isNull();
        assertThat(c.hasQuiz()).isFalse();
        assertThat(c.modules()).isEmpty();
    }

    @Test
    void AC8_퀴즈가_없거나_풀이가_없으면_푼_멤버가_아니고_답하지_않은_문항은_틀린_것이다() {
        Result result =
                TeamProjectUnderstandingCalculator.calculate(
                        List.of(A, B),
                        Map.of(1L, base(1, 11, null), 2L, base(2, 12, 22L)),
                        List.of(question(22, 4, "service", "be/S.java")),
                        List.of(),
                        Map.of());
        assertThat(result.analyzedMemberCount()).isEqualTo(2);
        assertThat(result.solvedMemberCount()).isZero();
        assertThat(result.modules()).isEmpty();
        assertThat(result.members().get(0).hasQuiz()).isFalse();
        assertThat(result.members().get(1).hasQuiz()).isTrue();
        assertThat(result.members().get(1).lastAttempt()).isNull();

        Result partial =
                TeamProjectUnderstandingCalculator.calculate(
                        List.of(B),
                        Map.of(2L, base(2, 12, 22L)),
                        List.of(
                                question(22, 4, "service", "be/S.java"),
                                question(22, 5, "service", "be/T.java")),
                        List.of(answer(2, 4, true)),
                        Map.of());
        assertThat(partial.modules())
                .containsExactly(new TeamProjectModuleResponse("service", 1, 2, 50));
    }

    @Test
    void K2b_AC3_문항_하나가_여러_능력단위에_더해지고_정답률_낮은_순_문항_많은_순_코드_순이다() {
        Result result =
                TeamProjectUnderstandingCalculator.calculate(
                        List.of(A, B, C),
                        Map.of(1L, base(1, 11, 21L), 2L, base(2, 12, 22L), 3L, base(3, 13, 23L)),
                        List.of(
                                question(21, 1, "controller", "be/A.java"),
                                question(21, 2, "vue", "fe/B.vue"),
                                question(21, 3, null, null),
                                question(22, 4, "controller", "be/A.java"),
                                question(23, 5, "service", "be/C.java")),
                        List.of(
                                answer(1, 1, true),
                                answer(1, 2, false),
                                answer(1, 3, true),
                                answer(2, 4, false)),
                        Map.of(),
                        List.of(
                                new QuestionNcsUnit(1, "S", "서버", "응용"),
                                new QuestionNcsUnit(1, "I", "인터페이스", "응용"),
                                new QuestionNcsUnit(2, "U", "화면", "응용"),
                                new QuestionNcsUnit(4, "S", "서버", "응용"),
                                new QuestionNcsUnit(4, "I", "인터페이스", "응용"),
                                new QuestionNcsUnit(5, "D", "DB", "DB")));

        // C는 풀지 않아 q5(D)는 세지 않는다. q3은 능력단위가 없다
        assertThat(result.ncsUnits())
                .containsExactly(
                        new TeamProjectNcsUnitResponse("U", "화면", "응용", 0, 1, 0),
                        new TeamProjectNcsUnitResponse("I", "인터페이스", "응용", 1, 2, 50),
                        new TeamProjectNcsUnitResponse("S", "서버", "응용", 1, 2, 50));
    }

    @Test
    void K2b_AC4_능력단위를_주지_않으면_빈_목록이다() {
        Result result =
                TeamProjectUnderstandingCalculator.calculate(
                        List.of(A),
                        Map.of(1L, base(1, 11, 21L)),
                        List.of(question(21, 1, "controller", "be/A.java")),
                        List.of(answer(1, 1, true)),
                        Map.of());
        assertThat(result.ncsUnits()).isEmpty();
    }

    @Test
    void WP1_AC13_남의_SUMMARY_HIDDEN_행은_담당_폴더만_남기고_HIDDEN은_합계에서도_뺀다() {
        Member d = new Member(1, "d", TeamRole.OWNER, ShareLevel.DETAIL);
        Member sm = new Member(2, "s", TeamRole.MEMBER, ShareLevel.SUMMARY);
        Member h = new Member(3, "h", TeamRole.MEMBER, ShareLevel.HIDDEN);
        Map<Long, BaseAnalysis> bases =
                Map.of(
                        1L, base(1, 11, 21L),
                        2L, base(2, 12, 22L),
                        3L, base(3, 13, 23L),
                        4L, base(4, 14, 24L));
        List<QuestionFile> questions =
                List.of(
                        question(21, 1, "service", "src/a/A.java"),
                        question(22, 2, "service", "src/a/A.java"),
                        question(23, 3, "service", "src/a/A.java"),
                        question(24, 4, "service", "src/a/A.java"));
        List<MemberAnswer> answers =
                List.of(
                        answer(1, 1, true),
                        answer(2, 2, false),
                        answer(3, 3, true),
                        answer(4, 4, false));
        Map<Long, List<String>> owned = Map.of(2L, List.of("src/a"), 3L, List.of("src/a"));
        // #454: 합계에 든 SUMMARY가 하나면 합계를 숨기므로 분석하고 푼 SUMMARY 멤버를 하나 더 둔다
        Member s2 = new Member(4, "s2", TeamRole.MEMBER, ShareLevel.SUMMARY);

        Result asOther =
                TeamProjectUnderstandingCalculator.calculate(
                        List.of(d, sm, h, s2), bases, questions, answers, owned, List.of(), 99L);
        assertThat(asOther.totalsHidden()).isFalse();
        assertThat(asOther.analyzedMemberCount()).isEqualTo(3);
        assertThat(asOther.solvedMemberCount()).isEqualTo(3);
        assertThat(asOther.modules().get(0).correct()).isEqualTo(1);
        assertThat(asOther.modules().get(0).total()).isEqualTo(3);
        assertThat(asOther.members().get(0).analysis()).isNotNull();
        for (int i : new int[] {1, 2}) {
            var row = asOther.members().get(i);
            assertThat(row.analysis()).isNull();
            assertThat(row.hasQuiz()).isFalse();
            assertThat(row.lastAttempt()).isNull();
            assertThat(row.modules()).isEmpty();
            assertThat(row.mine()).isNull();
            assertThat(row.notMine()).isNull();
            assertThat(row.ownedPaths()).containsExactly("src/a");
        }

        Result asSummary =
                TeamProjectUnderstandingCalculator.calculate(
                        List.of(d, sm, h), bases, questions, answers, owned, List.of(), 2L);
        assertThat(asSummary.members().get(1).lastAttempt()).isNotNull();
        assertThat(asSummary.members().get(1).mine().total()).isEqualTo(1);
        assertThat(asSummary.analyzedMemberCount()).isEqualTo(2);

        // #454: 남은 SUMMARY가 하나면 레이어·능력단위 합계를 비우고 멤버 행·참여 수는 그대로 준다
        Result reversible =
                TeamProjectUnderstandingCalculator.calculate(
                        List.of(d, sm, h), bases, questions, answers, owned, List.of(), 1L);
        assertThat(reversible.totalsHidden()).isTrue();
        assertThat(reversible.modules()).isEmpty();
        assertThat(reversible.ncsUnits()).isEmpty();
        assertThat(reversible.analyzedMemberCount()).isEqualTo(2);
        assertThat(reversible.members().get(0).lastAttempt()).isNotNull();
    }
}
