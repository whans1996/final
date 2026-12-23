package com.vibenote.team;

import com.vibenote.team.TeamProjectUnderstandingCalculator.Member;
import com.vibenote.team.domain.BaseAnalysis;
import com.vibenote.team.domain.MemberAnswer;
import com.vibenote.team.domain.QuestionFile;
import com.vibenote.team.dto.OwnershipFolderResponse;
import com.vibenote.team.dto.TeamMemberRefResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * 팀 현황 담당 지도 계산 (WP-10 AC4·AC9). DB를 보지 않는 순수 계산이다.
 *
 * <p>폴더 = 모든 멤버 담당 폴더의 합집합(경로 순). 폴더를 이해한 멤버 = 공개 수준이 HIDDEN이 아니고, 기준 분석 퀴즈의 자기 최근 풀이에서 그 폴더 아래 파일
 * 문항이 1개 이상이고 그 정답률이 {@value #UNDERSTOOD_RATE}% 이상인 멤버. 담당자도 같은 기준으로만 센다. 이름(understoodBy)은 본인과
 * DETAIL만 준다. 그 수로 SUMMARY 멤버 한 명이 이해했는지 알 수 있으면 수를 null로 둔다 (#454).
 */
final class TeamStatusCalculator {

    /** "이해"로 보는 정답률 하한 % (퀴즈 통과선 관례, spec 9절). */
    static final int UNDERSTOOD_RATE = 60;

    private TeamStatusCalculator() {}

    /**
     * @param members 지금 멤버 (응답 순서 = 팀장 → 가입 순)
     * @param ownedByUser 회원마다 담당 폴더 (고른 순서)
     * @param baseByUser 참여를 켠 멤버의 기준 분석
     * @param questions 기준 분석 퀴즈들의 문항과 파일 경로
     * @param answers 기준 분석마다 그 멤버 자신의 최근 풀이 답
     * @param missingByUser 회원마다 기준 분석에 아래 파일이 없는 담당 폴더
     */
    static List<OwnershipFolderResponse> folders(
            List<Member> members,
            long viewerId,
            Map<Long, List<String>> ownedByUser,
            Map<Long, BaseAnalysis> baseByUser,
            List<QuestionFile> questions,
            List<MemberAnswer> answers,
            Map<Long, Set<String>> missingByUser) {
        Set<String> paths = new TreeSet<>();
        ownedByUser.values().forEach(paths::addAll);
        if (paths.isEmpty()) return List.of();

        Map<Long, List<QuestionFile>> questionsByQuiz = new HashMap<>();
        for (QuestionFile q : questions) {
            questionsByQuiz.computeIfAbsent(q.getQuizId(), k -> new ArrayList<>()).add(q);
        }
        Map<Long, Map<Long, Boolean>> correctByUser = new HashMap<>();
        for (MemberAnswer a : answers) {
            Map<Long, Boolean> byQuestion =
                    correctByUser.computeIfAbsent(a.userId(), k -> new HashMap<>());
            if (a.questionId() != null) {
                byQuestion.put(a.questionId(), Boolean.TRUE.equals(a.correct()));
            }
        }

        // #454: 이해한 수에서 보이는 이름을 빼면 SUMMARY 한 명의 결과가 나오면 수를 숨긴다. 기준 분석 퀴즈를 푼(합계에 든) 멤버만 센다 (리뷰)
        List<Member> summed =
                members.stream()
                        .filter(
                                m ->
                                        baseByUser.containsKey(m.userId())
                                                && correctByUser.containsKey(m.userId()))
                        .toList();
        boolean hidden =
                TeamTotals.reversible(summed, viewerId, Member::userId, Member::shareLevel);

        List<OwnershipFolderResponse> result = new ArrayList<>(paths.size());
        for (String path : paths) {
            List<TeamMemberRefResponse> owners = new ArrayList<>();
            List<TeamMemberRefResponse> understoodBy = new ArrayList<>();
            int understood = 0;
            boolean anyOwnerWithBase = false;
            boolean allMissing = true;
            for (Member m : members) {
                if (ownedByUser.getOrDefault(m.userId(), List.of()).contains(path)) {
                    owners.add(ref(m));
                    if (baseByUser.containsKey(m.userId())) {
                        anyOwnerWithBase = true;
                        if (!missingByUser.getOrDefault(m.userId(), Set.of()).contains(path)) {
                            allMissing = false;
                        }
                    }
                }
                if (!m.shareLevel().countsInTeam()
                        || !understands(
                                baseByUser.get(m.userId()),
                                correctByUser.get(m.userId()),
                                questionsByQuiz,
                                path)) {
                    continue;
                }
                understood++;
                if (m.userId() == viewerId || m.shareLevel() == ShareLevel.DETAIL) {
                    understoodBy.add(ref(m));
                }
            }
            result.add(
                    new OwnershipFolderResponse(
                            path,
                            List.copyOf(owners),
                            hidden ? null : understood,
                            List.copyOf(understoodBy),
                            anyOwnerWithBase && allMissing));
        }
        return List.copyOf(result);
    }

    /** 기준 분석 퀴즈의 최근 풀이에서 폴더 아래 문항이 있고 정답률이 하한 이상인가. 답하지 않은 문항은 틀린 것으로 본다. */
    private static boolean understands(
            BaseAnalysis base,
            Map<Long, Boolean> correctByQuestion,
            Map<Long, List<QuestionFile>> questionsByQuiz,
            String path) {
        if (base == null || base.getQuizId() == null || correctByQuestion == null) {
            return false;
        }
        int total = 0;
        int correct = 0;
        List<String> folder = List.of(path);
        for (QuestionFile q : questionsByQuiz.getOrDefault(base.getQuizId(), List.of())) {
            if (q.getPath() == null || !OwnershipPaths.covers(folder, q.getPath())) continue;
            total++;
            if (correctByQuestion.getOrDefault(q.getQuestionId(), false)) correct++;
        }
        return total > 0 && correct * 100 >= UNDERSTOOD_RATE * total;
    }

    private static TeamMemberRefResponse ref(Member m) {
        return new TeamMemberRefResponse(m.userId(), m.nickname());
    }
}
