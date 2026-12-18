package com.vibenote.interview;

import com.vibenote.analysis.AnalysisStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 내 프로젝트별 설명 준비도 (NU-3 AC17). 최근에 분석한 프로젝트 순. */
@Schema(description = "내 프로젝트별 설명(면접) 준비도")
public record InterviewReadinessResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "최근에 분석한 프로젝트 순, 최대 limit개")
                List<ProjectReadiness> projects) {

    /** 프로젝트 하나의 준비도. 그 프로젝트의 최신(미삭제) 분석의 지금 면접 질문 묶음 기준이다. */
    @Schema(description = "프로젝트 하나의 설명 준비도")
    public record ProjectReadiness(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "프로젝트 ID",
                            example = "5")
                    long projectId,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "프로젝트 이름",
                            example = "studymate")
                    String projectName,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "그 프로젝트의 가장 최근 분석 ID (면접 질문 기준)",
                            example = "31")
                    long analysisId,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "그 분석의 진행 상태",
                            example = "DONE")
                    AnalysisStatus analysisStatus,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "지금 면접 질문 수 (보관한 옛 묶음 제외). 질문을 만들지 않았으면 0",
                            example = "12")
                    int questionCount,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "내 답이 하나라도 있는 질문 수 (꼬리 질문 답은 세지 않는다)",
                            example = "3")
                    int answeredCount,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "가장 최근 DONE 피드백 등급이 GOOD인 질문 수 (원래 질문의 답 기준, 꼬리 답 제외)",
                            example = "1")
                    int goodCount) {}
}
