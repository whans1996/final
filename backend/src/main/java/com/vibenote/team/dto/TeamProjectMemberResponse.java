package com.vibenote.team.dto;

import com.vibenote.quiz.dto.LastAttemptResponse;
import com.vibenote.team.ShareLevel;
import com.vibenote.team.TeamRole;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 팀 프로젝트 화면의 멤버 한 명 (T-1a AC7·AC8). 남의 SUMMARY·HIDDEN 행은 개인 값을 비운다 (WP-1 AC13). */
@Schema(description = "팀 프로젝트 멤버별 이해도")
public record TeamProjectMemberResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "회원 ID", example = "3")
                long userId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "닉네임", example = "새싹개발자")
                String nickname,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "팀 역할",
                        example = "OWNER")
                TeamRole role,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "이 멤버의 팀 공개 수준 (WP-1 T1). 본인이 아니고 DETAIL이 아니면 개인 값(분석·풀이·레이어)이 비어"
                                        + " 있다",
                        example = "DETAIL")
                ShareLevel shareLevel,
        @Schema(description = "기준 분석 (이 저장소의 가장 최근 DONE 분석). 없으면 null", nullable = true)
                TeamProjectAnalysisRefResponse analysis,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "기준 분석에 퀴즈가 있는지",
                        example = "true")
                boolean hasQuiz,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "담당 폴더 (고른 순서). 없으면 빈 배열")
                List<String> ownedPaths,
        @Schema(description = "기준 분석 퀴즈에서 이 멤버의 가장 최근 풀이. 없으면 null", nullable = true)
                LastAttemptResponse lastAttempt,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "레이어별 맞힌 수 (레이어 순서). 풀이가 없으면 빈 배열")
                List<MemberModuleResponse> modules,
        @Schema(description = "담당 폴더 안 파일 문항의 결과. 담당 폴더나 풀이가 없으면 null", nullable = true)
                CorrectCountResponse mine,
        @Schema(description = "담당 폴더 밖 파일 문항(내가 안 만든 부분)의 결과. 담당 폴더나 풀이가 없으면 null", nullable = true)
                CorrectCountResponse notMine,
        @Schema(
                        description =
                                "희망 직무 (WP-8). 본인 행과 DETAIL 행만 값이 있고 남의 SUMMARY·HIDDEN 행과 정하지 않은"
                                        + " 멤버는 null",
                        example = "DB",
                        nullable = true,
                        allowableValues = {
                            "APP_SW",
                            "DB",
                            "SECURITY",
                            "UI_UX",
                            "ARCHITECTURE",
                            "TEST"
                        })
                String desiredJob,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "담당 폴더 가운데 이 멤버의 기준 분석에 아래 파일이 하나도 없는 폴더 (WP-10 T7, 고른 순서). 기준 분석이"
                                        + " 없으면 빈 배열 (모름). 담당 폴더처럼 늘 보인다")
                List<String> missingPaths) {

    /** 계산기가 만드는 행. 빠진 폴더는 {@link #withMissingPaths}로 채운다. */
    public TeamProjectMemberResponse(
            long userId,
            String nickname,
            TeamRole role,
            ShareLevel shareLevel,
            TeamProjectAnalysisRefResponse analysis,
            boolean hasQuiz,
            List<String> ownedPaths,
            LastAttemptResponse lastAttempt,
            List<MemberModuleResponse> modules,
            CorrectCountResponse mine,
            CorrectCountResponse notMine,
            String desiredJob) {
        this(
                userId,
                nickname,
                role,
                shareLevel,
                analysis,
                hasQuiz,
                ownedPaths,
                lastAttempt,
                modules,
                mine,
                notMine,
                desiredJob,
                List.of());
    }

    /** 빠진 담당 폴더를 채운 사본 (WP-10 AC9). */
    public TeamProjectMemberResponse withMissingPaths(List<String> paths) {
        return new TeamProjectMemberResponse(
                userId,
                nickname,
                role,
                shareLevel,
                analysis,
                hasQuiz,
                ownedPaths,
                lastAttempt,
                modules,
                mine,
                notMine,
                desiredJob,
                paths);
    }

    /** 희망 직무를 채운 사본 (WP-8 AC15). */
    public TeamProjectMemberResponse withDesiredJob(String job) {
        return new TeamProjectMemberResponse(
                userId,
                nickname,
                role,
                shareLevel,
                analysis,
                hasQuiz,
                ownedPaths,
                lastAttempt,
                modules,
                mine,
                notMine,
                job,
                missingPaths);
    }
}
