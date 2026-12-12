package com.vibenote.team;

import com.vibenote.common.config.ClockConfig;
import com.vibenote.quiz.dto.LastAttemptResponse;
import com.vibenote.team.domain.BaseAnalysis;
import com.vibenote.team.domain.MemberAnswer;
import com.vibenote.team.domain.QuestionFile;
import com.vibenote.team.domain.QuestionNcsUnit;
import com.vibenote.team.dto.CorrectCountResponse;
import com.vibenote.team.dto.MemberModuleResponse;
import com.vibenote.team.dto.TeamProjectAnalysisRefResponse;
import com.vibenote.team.dto.TeamProjectMemberResponse;
import com.vibenote.team.dto.TeamProjectModuleResponse;
import com.vibenote.team.dto.TeamProjectNcsUnitResponse;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 팀 프로젝트 이해도 계산 (T-1a AC7·AC8). DB를 보지 않는 순수 계산이다.
 *
 * <p>멤버마다 자기 기준 분석 퀴즈의 문항을 레이어로 나누고(F-20b와 같은 레이어 순서, 알 수 없으면 {@code other}), 자기 최근 풀이의 정오를 센다. 파일이
 * 있는 문항은 담당 폴더 안이면 내 담당, 밖이면 안 만든 부분이다. 담당 폴더가 없으면 나누지 않는다(null). 팀 레이어는 푼 멤버들의 합이고, 합이 0인 레이어는 넣지
 * 않는다. 능력단위(K-2b AC3)는 문항의 개념에 연결된 능력단위마다 같은 방식으로 더하고, 정답률 낮은 순으로 준다.
 */
final class TeamProjectUnderstandingCalculator {

    private static final String OTHER = "other";

    /** 계산에 필요한 멤버 정보. 순서가 곧 응답 순서다. shareLevel은 팀 공개 수준 (WP-1 T1). */
    record Member(long userId, String nickname, TeamRole role, ShareLevel shareLevel) {

        /** 공개 수준을 따지지 않는 계산 (T-1a 단위 테스트). */
        Member(long userId, String nickname, TeamRole role) {
            this(userId, nickname, role, ShareLevel.DETAIL);
        }
    }

    record Result(
            int analyzedMemberCount,
            int solvedMemberCount,
            List<TeamProjectModuleResponse> modules,
            List<TeamProjectMemberResponse> members,
            List<TeamProjectNcsUnitResponse> ncsUnits,
            boolean totalsHidden) {}

    private TeamProjectUnderstandingCalculator() {}

    static Result calculate(
            List<Member> members,
            Map<Long, BaseAnalysis> baseByUser,
            List<QuestionFile> questions,
            List<MemberAnswer> answers,
            Map<Long, List<String>> ownedByUser) {
        return calculate(members, baseByUser, questions, answers, ownedByUser, List.of());
    }

    /** {@code questionNcsUnits}: 문항마다 개념에 연결된 능력단위 (문항 하나에 여러 행). */
    static Result calculate(
            List<Member> members,
            Map<Long, BaseAnalysis> baseByUser,
            List<QuestionFile> questions,
            List<MemberAnswer> answers,
            Map<Long, List<String>> ownedByUser,
            List<QuestionNcsUnit> questionNcsUnits) {
        return calculate(
                members, baseByUser, questions, answers, ownedByUser, questionNcsUnits, null);
    }

    /**
     * WP-1 T1 (AC13): {@code viewerId}가 아닌 멤버는 DETAIL일 때만 개인 값(기준 분석·풀이·레이어·내 담당)을 주고, 아니면 닉네임·역할·
     * 공개 수준·담당 폴더만 준다. 팀 합계(분석·푼 멤버 수, 레이어, 능력단위)는 보는 사람과 관계없이 HIDDEN만 뺀다. 합계로 SUMMARY 멤버 한 명의
     * 레이어·능력단위 값을 역산할 수 있으면 둘 다 빈 목록으로 둔다 (#454).
     */
    static Result calculate(
            List<Member> members,
            Map<Long, BaseAnalysis> baseByUser,
            List<QuestionFile> questions,
            List<MemberAnswer> answers,
            Map<Long, List<String>> ownedByUser,
            List<QuestionNcsUnit> questionNcsUnits,
            Long viewerId) {
        Map<Long, List<QuestionNcsUnit>> ncsByQuestion = new HashMap<>();
        for (QuestionNcsUnit n : questionNcsUnits) {
            ncsByQuestion.computeIfAbsent(n.questionId(), k -> new ArrayList<>()).add(n);
        }
        Map<String, NcsTally> ncsTallies = new HashMap<>();
        Map<Long, List<QuestionFile>> questionsByQuiz = new HashMap<>();
        for (QuestionFile q : questions) {
            questionsByQuiz.computeIfAbsent(q.getQuizId(), k -> new ArrayList<>()).add(q);
        }
        Map<Long, List<MemberAnswer>> answersByUser = new HashMap<>();
        for (MemberAnswer a : answers) {
            answersByUser.computeIfAbsent(a.userId(), k -> new ArrayList<>()).add(a);
        }

        int[] teamCorrect = new int[TeamUnderstandingCalculator.LAYER_ORDER.size()];
        int[] teamTotal = new int[TeamUnderstandingCalculator.LAYER_ORDER.size()];
        List<TeamProjectMemberResponse> results = new ArrayList<>(members.size());
        int analyzed = 0;
        int solved = 0;
        List<Member> summed = new ArrayList<>(); // 합계에 실제로 든 멤버 (#454 리뷰)
        for (Member member : members) {
            BaseAnalysis base = baseByUser.get(member.userId());
            List<String> owned = ownedByUser.getOrDefault(member.userId(), List.of());
            List<MemberAnswer> rows = base == null ? null : answersByUser.get(member.userId());
            boolean counts = member.shareLevel().countsInTeam();
            boolean visible =
                    member.shareLevel() == ShareLevel.DETAIL
                            || (viewerId != null && viewerId == member.userId());
            if (base != null && counts) {
                analyzed++;
            }
            if (!visible) {
                results.add(
                        new TeamProjectMemberResponse(
                                member.userId(),
                                member.nickname(),
                                member.role(),
                                member.shareLevel(),
                                null,
                                false,
                                owned,
                                null,
                                List.of(),
                                null,
                                null,
                                null));
            }
            if (base == null || base.getQuizId() == null || rows == null) {
                if (!visible) continue;
                results.add(
                        new TeamProjectMemberResponse(
                                member.userId(),
                                member.nickname(),
                                member.role(),
                                member.shareLevel(),
                                analysisRef(base),
                                base != null && base.getQuizId() != null,
                                owned,
                                null,
                                List.of(),
                                null,
                                null,
                                null));
                continue;
            }
            if (counts) {
                solved++;
                summed.add(member);
            }
            Map<Long, Boolean> correctByQuestion = new HashMap<>();
            for (MemberAnswer a : rows) {
                if (a.questionId() != null) {
                    correctByQuestion.put(a.questionId(), Boolean.TRUE.equals(a.correct()));
                }
            }
            int[] correct = new int[teamCorrect.length];
            int[] total = new int[teamCorrect.length];
            int mineCorrect = 0, mineTotal = 0, notMineCorrect = 0, notMineTotal = 0;
            for (QuestionFile q : questionsByQuiz.getOrDefault(base.getQuizId(), List.of())) {
                int layer = layerIndex(q.getLayer());
                boolean ok = correctByQuestion.getOrDefault(q.getQuestionId(), false);
                for (QuestionNcsUnit n :
                        counts
                                ? ncsByQuestion.getOrDefault(q.getQuestionId(), List.of())
                                : List.<QuestionNcsUnit>of()) {
                    NcsTally tally = ncsTallies.computeIfAbsent(n.code(), k -> new NcsTally(n));
                    tally.total++;
                    if (ok) tally.correct++;
                }
                total[layer]++;
                if (ok) correct[layer]++;
                if (q.getPath() == null) continue;
                if (OwnershipPaths.covers(owned, q.getPath())) {
                    mineTotal++;
                    if (ok) mineCorrect++;
                } else {
                    notMineTotal++;
                    if (ok) notMineCorrect++;
                }
            }
            List<MemberModuleResponse> modules = new ArrayList<>();
            for (int i = 0; i < total.length; i++) {
                if (total[i] == 0) continue;
                modules.add(
                        new MemberModuleResponse(
                                TeamUnderstandingCalculator.LAYER_ORDER.get(i),
                                correct[i],
                                total[i]));
                if (counts) {
                    teamCorrect[i] += correct[i];
                    teamTotal[i] += total[i];
                }
            }
            if (!visible) continue;
            boolean split = !owned.isEmpty();
            MemberAnswer first = rows.get(0);
            results.add(
                    new TeamProjectMemberResponse(
                            member.userId(),
                            member.nickname(),
                            member.role(),
                            member.shareLevel(),
                            analysisRef(base),
                            true,
                            owned,
                            new LastAttemptResponse(
                                    first.attemptId(),
                                    first.score(),
                                    first.total(),
                                    first.createdAt().atZone(ClockConfig.ZONE).toOffsetDateTime()),
                            modules,
                            split ? new CorrectCountResponse(mineCorrect, mineTotal) : null,
                            split ? new CorrectCountResponse(notMineCorrect, notMineTotal) : null,
                            null));
        }

        boolean hidden =
                TeamTotals.reversible(summed, viewerId, Member::userId, Member::shareLevel);
        if (hidden) {
            return new Result(analyzed, solved, List.of(), results, List.of(), true);
        }
        List<TeamProjectModuleResponse> modules = new ArrayList<>();
        for (int i = 0; i < teamTotal.length; i++) {
            if (teamTotal[i] == 0) continue;
            modules.add(
                    new TeamProjectModuleResponse(
                            TeamUnderstandingCalculator.LAYER_ORDER.get(i),
                            teamCorrect[i],
                            teamTotal[i],
                            (int) Math.round(teamCorrect[i] * 100.0 / teamTotal[i])));
        }
        List<TeamProjectNcsUnitResponse> ncsUnits =
                ncsTallies.values().stream()
                        .map(NcsTally::toResponse)
                        .sorted(
                                Comparator.comparingInt(TeamProjectNcsUnitResponse::correctRate)
                                        .thenComparing(
                                                Comparator.comparingInt(
                                                                TeamProjectNcsUnitResponse::total)
                                                        .reversed())
                                        .thenComparing(TeamProjectNcsUnitResponse::code))
                        .toList();
        return new Result(analyzed, solved, modules, results, ncsUnits, false);
    }

    /** 능력단위 하나의 정오 합. */
    private static final class NcsTally {
        private final QuestionNcsUnit unit;
        private int correct;
        private int total;

        NcsTally(QuestionNcsUnit unit) {
            this.unit = unit;
        }

        TeamProjectNcsUnitResponse toResponse() {
            return new TeamProjectNcsUnitResponse(
                    unit.code(),
                    unit.name(),
                    unit.subClass(),
                    correct,
                    total,
                    (int) Math.round(correct * 100.0 / total));
        }
    }

    private static TeamProjectAnalysisRefResponse analysisRef(BaseAnalysis base) {
        if (base == null) return null;
        return new TeamProjectAnalysisRefResponse(
                base.getAnalysisId(),
                base.getLevel(),
                base.getVersionNumber(),
                base.getCreatedAt().atZone(ClockConfig.ZONE).toOffsetDateTime());
    }

    private static int layerIndex(String layer) {
        int index = layer == null ? -1 : TeamUnderstandingCalculator.LAYER_ORDER.indexOf(layer);
        return index >= 0 ? index : TeamUnderstandingCalculator.LAYER_ORDER.indexOf(OTHER);
    }
}
