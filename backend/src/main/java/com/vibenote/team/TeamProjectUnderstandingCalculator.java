package com.vibenote.team;

import com.vibenote.common.config.ClockConfig;
import com.vibenote.quiz.dto.LastAttemptResponse;
import com.vibenote.team.domain.BaseAnalysis;
import com.vibenote.team.domain.MemberAnswer;
import com.vibenote.team.domain.QuestionFile;
import com.vibenote.team.dto.CorrectCountResponse;
import com.vibenote.team.dto.MemberModuleResponse;
import com.vibenote.team.dto.TeamProjectAnalysisRefResponse;
import com.vibenote.team.dto.TeamProjectMemberResponse;
import com.vibenote.team.dto.TeamProjectModuleResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 팀 프로젝트 이해도 계산 (T-1a AC7·AC8). DB를 보지 않는 순수 계산이다.
 *
 * <p>멤버마다 자기 기준 분석 퀴즈의 문항을 레이어로 나누고(F-20b와 같은 레이어 순서, 알 수 없으면 {@code other}), 자기 최근 풀이의 정오를 센다. 파일이
 * 있는 문항은 담당 폴더 안이면 내 담당, 밖이면 안 만든 부분이다. 담당 폴더가 없으면 나누지 않는다(null). 팀 레이어는 푼 멤버들의 합이고, 합이 0인 레이어는 넣지
 * 않는다.
 */
final class TeamProjectUnderstandingCalculator {

    private static final String OTHER = "other";

    /** 계산에 필요한 멤버 정보. 순서가 곧 응답 순서다. */
    record Member(long userId, String nickname, TeamRole role) {}

    record Result(
            int analyzedMemberCount,
            int solvedMemberCount,
            List<TeamProjectModuleResponse> modules,
            List<TeamProjectMemberResponse> members) {}

    private TeamProjectUnderstandingCalculator() {}

    static Result calculate(
            List<Member> members,
            Map<Long, BaseAnalysis> baseByUser,
            List<QuestionFile> questions,
            List<MemberAnswer> answers,
            Map<Long, List<String>> ownedByUser) {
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
        for (Member member : members) {
            BaseAnalysis base = baseByUser.get(member.userId());
            List<String> owned = ownedByUser.getOrDefault(member.userId(), List.of());
            List<MemberAnswer> rows = base == null ? null : answersByUser.get(member.userId());
            if (base != null) {
                analyzed++;
            }
            if (base == null || base.getQuizId() == null || rows == null) {
                results.add(
                        new TeamProjectMemberResponse(
                                member.userId(),
                                member.nickname(),
                                member.role(),
                                analysisRef(base),
                                base != null && base.getQuizId() != null,
                                owned,
                                null,
                                List.of(),
                                null,
                                null));
                continue;
            }
            solved++;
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
                teamCorrect[i] += correct[i];
                teamTotal[i] += total[i];
            }
            boolean split = !owned.isEmpty();
            MemberAnswer first = rows.get(0);
            results.add(
                    new TeamProjectMemberResponse(
                            member.userId(),
                            member.nickname(),
                            member.role(),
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
                            split ? new CorrectCountResponse(notMineCorrect, notMineTotal) : null));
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
        return new Result(analyzed, solved, modules, results);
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
