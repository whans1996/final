package com.vibenote.team.dto;

import com.vibenote.team.ShareLevel;
import com.vibenote.team.TeamRole;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

/**
 * 팀 현황의 멤버 한 행 (WP-10 AC2·AC5). 본인이 아니고 DETAIL이 아니면 개인 값(마지막 학습일·퀴즈·복습·면접 답변 수·내 담당 결과)이 null이다. 점수
 * 순 정렬은 하지 않는다 (팀장 → 가입 순).
 */
@Schema(description = "팀 현황 멤버 행")
public record TeamMemberStatusResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "회원 ID", example = "3")
                long userId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "닉네임", example = "동환")
                String nickname,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "팀 역할",
                        example = "OWNER")
                TeamRole role,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이 멤버의 팀 공개 수준",
                        example = "DETAIL")
                ShareLevel shareLevel,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "요청한 본인 행인지",
                        example = "true")
                boolean me,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "고른 팀 프로젝트의 담당 폴더 (늘 보임). 프로젝트를 고르지 않았거나 없으면 빈 배열")
                List<String> ownedPaths,
        @Schema(
                        description = "마지막 학습일 (퀴즈·복습·읽기, 기간과 무관). 없거나 비공개면 null",
                        example = "2026-12-07",
                        nullable = true)
                LocalDate lastStudyDate,
        @Schema(description = "기간 안 퀴즈 풀이 수. 비공개면 null", example = "3", nullable = true)
                Integer quizCount,
        @Schema(description = "기간 안 복습 수. 비공개면 null", example = "1", nullable = true)
                Integer reviewCount,
        @Schema(description = "기간 안 피드백을 받은 면접 답변 수. 비공개면 null", example = "2", nullable = true)
                Integer interviewAnswerCount,
        @Schema(
                        description = "고른 팀 프로젝트에서 담당 폴더 안 문항 결과 (T-1a). 프로젝트·담당·풀이가 없거나 비공개면 null",
                        nullable = true)
                CorrectCountResponse mine,
        @Schema(description = "담당 폴더 밖 문항 결과 (T-1a). 프로젝트·담당·풀이가 없거나 비공개면 null", nullable = true)
                CorrectCountResponse notMine) {}
