package com.vibenote.team;

import com.vibenote.team.domain.BaseAnalysis;
import com.vibenote.team.domain.MemberAnswer;
import com.vibenote.team.domain.Ownership;
import com.vibenote.team.domain.QuestionFile;
import com.vibenote.team.domain.TeamProject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 팀 프로젝트 하나의 이해도 계산 재료 (T-1a 상세·WP-10 팀 현황이 함께 쓴다). 참여를 켠 멤버의 기준 분석, 그 퀴즈 문항과 파일 경로, 멤버 자신의 최근 풀이
 * 답, 담당 폴더, 기준 분석에 아래 파일이 없는 담당 폴더(T7).
 */
record TeamProjectSnapshot(
        Map<Long, BaseAnalysis> baseByUser,
        List<BaseAnalysis> withQuiz,
        List<QuestionFile> questions,
        List<MemberAnswer> answers,
        Map<Long, List<String>> ownedByUser,
        Map<Long, Set<String>> missingByUser) {

    static TeamProjectSnapshot load(TeamProjectMapper mapper, long teamId, TeamProject project) {
        Map<Long, BaseAnalysis> baseByUser = new HashMap<>();
        for (BaseAnalysis base :
                mapper.findBaseAnalyses(teamId, project.getId(), project.getSourceUrl())) {
            baseByUser.put(base.getUserId(), base);
        }
        List<BaseAnalysis> withQuiz =
                baseByUser.values().stream().filter(b -> b.getQuizId() != null).toList();
        List<QuestionFile> questions =
                withQuiz.isEmpty()
                        ? List.of()
                        : mapper.findQuestionFiles(
                                withQuiz.stream().map(BaseAnalysis::getQuizId).toList());
        List<MemberAnswer> answers =
                withQuiz.isEmpty() ? List.of() : mapper.findLatestOwnAnswers(withQuiz);
        Map<Long, List<String>> ownedByUser = new HashMap<>();
        for (Ownership o : mapper.findOwnerships(project.getId())) {
            ownedByUser.computeIfAbsent(o.getUserId(), k -> new ArrayList<>()).add(o.getPath());
        }
        Map<Long, Set<String>> missingByUser = new HashMap<>();
        if (!baseByUser.isEmpty() && !ownedByUser.isEmpty()) {
            for (Ownership o :
                    mapper.findMissingOwnerships(
                            project.getId(), List.copyOf(baseByUser.values()))) {
                missingByUser
                        .computeIfAbsent(o.getUserId(), k -> new LinkedHashSet<>())
                        .add(o.getPath());
            }
        }
        return new TeamProjectSnapshot(
                baseByUser, withQuiz, questions, answers, ownedByUser, missingByUser);
    }

    /** 담당 폴더 가운데 기준 분석에 없는 것, 고른 순서 (AC9). */
    List<String> missingPaths(long userId) {
        Set<String> missing = missingByUser.getOrDefault(userId, Set.of());
        return ownedByUser.getOrDefault(userId, List.of()).stream()
                .filter(missing::contains)
                .toList();
    }
}
