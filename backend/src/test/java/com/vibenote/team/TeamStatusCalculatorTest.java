package com.vibenote.team;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.common.Level;
import com.vibenote.team.TeamProjectUnderstandingCalculator.Member;
import com.vibenote.team.domain.BaseAnalysis;
import com.vibenote.team.domain.MemberAnswer;
import com.vibenote.team.domain.QuestionFile;
import com.vibenote.team.dto.OwnershipFolderResponse;
import com.vibenote.team.dto.TeamMemberRefResponse;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** 담당 지도 순수 계산 (WP-10 AC4·AC9). */
class TeamStatusCalculatorTest {

    private static final LocalDateTime AT = LocalDateTime.of(2026, 12, 7, 12, 0);
    private static final Member A = new Member(1, "a", TeamRole.OWNER, ShareLevel.DETAIL);
    private static final Member B = new Member(2, "b", TeamRole.MEMBER, ShareLevel.DETAIL);
    private static final Member C = new Member(3, "c", TeamRole.MEMBER, ShareLevel.SUMMARY);

    /**
     * 담당 폴더 밖 문항만 푼 SUMMARY 멤버. C와 함께 기준 분석 퀴즈를 풀었으면 합계에 든 SUMMARY가 둘이라 이해한 수를 숨기지 않는다 (#454, 리뷰:
     * 풀지 않은 멤버는 세지 않는다).
     */
    private static final Member E = new Member(5, "e", TeamRole.MEMBER, ShareLevel.SUMMARY);

    private static BaseAnalysis base(long userId, Long quizId) {
        BaseAnalysis base = new BaseAnalysis();
        ReflectionTestUtils.setField(base, "userId", userId);
        ReflectionTestUtils.setField(base, "analysisId", 10 + userId);
        ReflectionTestUtils.setField(base, "level", Level.JUNIOR);
        ReflectionTestUtils.setField(base, "createdAt", AT);
        ReflectionTestUtils.setField(base, "quizId", quizId);
        return base;
    }

    private static QuestionFile question(long quizId, long questionId, String path) {
        QuestionFile q = new QuestionFile();
        ReflectionTestUtils.setField(q, "quizId", quizId);
        ReflectionTestUtils.setField(q, "questionId", questionId);
        ReflectionTestUtils.setField(q, "layer", "service");
        ReflectionTestUtils.setField(q, "path", path);
        return q;
    }

    /** quizId의 문항 n개를 path 아래에 만들고 앞 correct개를 맞힌다. 문항 id는 quizId * 100 + i. */
    private static void solve(
            long userId,
            long quizId,
            String path,
            int n,
            int correct,
            List<QuestionFile> questions,
            List<MemberAnswer> answers) {
        for (int i = 0; i < n; i++) {
            long id = quizId * 100 + questions.size();
            questions.add(question(quizId, id, path));
            answers.add(new MemberAnswer(userId, quizId, 0, 0, AT, id, i < correct));
        }
    }

    @Test
    void AC4_정답률_60퍼센트_이상이면_이해로_센다_3_of_5는_이해_1_of_2는_아님() {
        List<QuestionFile> questions = new ArrayList<>();
        List<MemberAnswer> answers = new ArrayList<>();
        solve(1, 21, "be/team/A.java", 5, 3, questions, answers);
        solve(2, 22, "be/team/B.java", 2, 1, questions, answers);
        solve(3, 23, "be/team/sub/C.java", 1, 1, questions, answers);
        solve(5, 25, "docs/E.md", 1, 1, questions, answers);

        List<OwnershipFolderResponse> folders =
                TeamStatusCalculator.folders(
                        List.of(A, B, C, E),
                        1L,
                        Map.of(1L, List.of("be/team"), 2L, List.of("be/team", "fe")),
                        Map.of(
                                1L, base(1, 21L),
                                2L, base(2, 22L),
                                3L, base(3, 23L),
                                5L, base(5, 25L)),
                        questions,
                        answers,
                        Map.of());

        assertThat(folders)
                .extracting(OwnershipFolderResponse::path)
                .containsExactly("be/team", "fe");
        OwnershipFolderResponse team = folders.get(0);
        assertThat(team.owners())
                .containsExactly(
                        new TeamMemberRefResponse(1, "a"), new TeamMemberRefResponse(2, "b"));
        assertThat(team.understoodCount()).isEqualTo(2); // A 3/5, C 1/1 (B 1/2 아님)
        assertThat(team.understoodBy()).containsExactly(new TeamMemberRefResponse(1, "a"));
        assertThat(folders.get(1).understoodCount()).isZero();
    }

    @Test
    void 이슈454_리뷰_기준_분석_퀴즈를_풀지_않은_SUMMARY는_세지_않아_이해한_수를_숨긴다() {
        List<QuestionFile> questions = new ArrayList<>();
        List<MemberAnswer> answers = new ArrayList<>();
        solve(1, 21, "be/team/A.java", 5, 3, questions, answers);
        solve(3, 23, "be/team/sub/C.java", 1, 1, questions, answers);

        // E는 SUMMARY지만 풀지 않아 합계에 없다. 합계에 든 SUMMARY는 C 하나라 A가 보면 C의 결과가 드러난다
        List<OwnershipFolderResponse> folders =
                TeamStatusCalculator.folders(
                        List.of(A, C, E),
                        1L,
                        Map.of(1L, List.of("be/team")),
                        Map.of(1L, base(1, 21L), 3L, base(3, 23L)),
                        questions,
                        answers,
                        Map.of());

        assertThat(folders.get(0).understoodCount()).isNull();
    }

    @Test
    void 이슈454_보는_사람과_DETAIL을_빼면_SUMMARY가_하나면_이해한_수를_숨긴다() {
        List<QuestionFile> questions = new ArrayList<>();
        List<MemberAnswer> answers = new ArrayList<>();
        solve(1, 21, "be/team/A.java", 5, 3, questions, answers);
        solve(3, 23, "be/team/sub/C.java", 1, 1, questions, answers);

        List<OwnershipFolderResponse> folders =
                TeamStatusCalculator.folders(
                        List.of(A, B, C),
                        1L,
                        Map.of(1L, List.of("be/team")),
                        Map.of(1L, base(1, 21L), 3L, base(3, 23L)),
                        questions,
                        answers,
                        Map.of());

        // 이해한 수 2 − 보이는 이름 A = C가 이해했음을 알 수 있어 숨긴다. 이름은 그대로 준다
        assertThat(folders.get(0).understoodCount()).isNull();
        assertThat(folders.get(0).understoodBy())
                .containsExactly(new TeamMemberRefResponse(1, "a"));
    }

    @Test
    void AC4_풀이가_없거나_퀴즈가_없으면_이해로_세지_않는다() {
        List<QuestionFile> questions = List.of(question(21, 1, "be/A.java"));

        List<OwnershipFolderResponse> folders =
                TeamStatusCalculator.folders(
                        List.of(A, B),
                        1L,
                        Map.of(1L, List.of("be")),
                        Map.of(1L, base(1, 21L), 2L, base(2, null)),
                        questions,
                        List.of(),
                        Map.of());

        assertThat(folders.get(0).understoodCount()).isZero();
    }

    @Test
    void AC4_비슷한_이름의_폴더는_아래로_보지_않는다() {
        List<QuestionFile> questions = new ArrayList<>();
        List<MemberAnswer> answers = new ArrayList<>();
        solve(1, 21, "be/teams/A.java", 1, 1, questions, answers);

        List<OwnershipFolderResponse> folders =
                TeamStatusCalculator.folders(
                        List.of(A),
                        1L,
                        Map.of(1L, List.of("be/team")),
                        Map.of(1L, base(1, 21L)),
                        questions,
                        answers,
                        Map.of());

        assertThat(folders.get(0).understoodCount()).isZero();
    }

    @Test
    void AC9_기준_분석이_있는_담당자_모두에게_없으면_missing이고_기준_분석이_없으면_모름이다() {
        List<OwnershipFolderResponse> folders =
                TeamStatusCalculator.folders(
                        List.of(A, B, C),
                        1L,
                        Map.of(
                                1L, List.of("old", "shared"),
                                2L, List.of("shared"),
                                3L, List.of("unknown")),
                        Map.of(1L, base(1, null), 2L, base(2, null)),
                        List.of(),
                        List.of(),
                        Map.of(1L, Set.of("old", "shared")));

        assertThat(folders)
                .extracting(OwnershipFolderResponse::path)
                .containsExactly("old", "shared", "unknown");
        assertThat(folders)
                .extracting(OwnershipFolderResponse::missing)
                .containsExactly(true, false, false);
    }
}
