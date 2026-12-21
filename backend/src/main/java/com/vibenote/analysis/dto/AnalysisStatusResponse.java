package com.vibenote.analysis.dto;

import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.analysis.domain.AnalysisStatusCounts;
import com.vibenote.common.config.ClockConfig;
import com.vibenote.quiz.QuizFailReason;
import com.vibenote.quiz.QuizStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;

/** 분석 진행 상태 (F-05a AC13). 화면이 2초마다 폴링한다. */
@Schema(description = "분석 진행 상태")
public record AnalysisStatusResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "분석 ID", example = "42")
                long analysisId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "진행 상태",
                        example = "FILTERING")
                AnalysisStatus status,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "진행률 (0~100). FAILED면 실패 직전 값",
                        example = "15")
                int progress,
        @Schema(
                        description =
                                "실패 사유 코드. FAILED가 아니면 null. ANALYSIS_021은 주인이 취소함 (WP-4 AC9),"
                                    + " ANALYSIS_022는 저장소는 있는데 고른 브랜치가 없음 (WP-4 AC22)."
                                    + " ANALYSIS_413은 저장소 아카이브 크기 초과(URL 분석)에서만 나오고, 코드 파일 수·합계로는"
                                    + " 실패하지 않는다",
                        example = "ANALYSIS_413",
                        nullable = true,
                        allowableValues = {
                            "ANALYSIS_004",
                            "ANALYSIS_400",
                            "ANALYSIS_413",
                            "ANALYSIS_415",
                            "ANALYSIS_021",
                            "ANALYSIS_022",
                            "ANALYSIS_500",
                            "ANALYSIS_502",
                            "ANALYSIS_503",
                            "LLM_502",
                            "LLM_503"
                        })
                String errorCode,
        @Schema(
                        description = "사용자에게 보여 줄 실패 사유. FAILED가 아니면 null",
                        example = "저장소 아카이브가 200MB를 넘습니다. ZIP으로 필요한 코드만 올려 주세요.",
                        nullable = true)
                String errorMessage,
        @Schema(
                        description =
                                "저장소 주소(정규화). ZIP 분석이면 null. FAILED 화면의 \"저장소 보기\" 링크 (F-19 AC12)",
                        example = "https://github.com/octo/todo-app",
                        nullable = true)
                String sourceUrl,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "마지막 상태 변경 시각",
                        example = "2026-11-24T14:20:01+09:00")
                OffsetDateTime updatedAt,
        @Schema(
                        description =
                                "퀴즈 상태. GENERATING 재생성 중, READY 퀴즈 있음, FAILED 생성 실패(다시 만들 수 있음)."
                                        + " QUIZ 단계를 끝내기 전이면 null (L-1a)",
                        example = "READY",
                        nullable = true)
                QuizStatus quizStatus,
        @Schema(
                        description =
                                "퀴즈 실패 이유 (#559). quizStatus가 FAILED일 때만 값이 있고, 이유를 모르면(중단 등) null."
                                    + " LLM_UNAVAILABLE AI 서비스 응답 없음, NO_VALID_QUESTIONS 근거를 확인할 수"
                                    + " 있는 문항 없음, ALL_REJECTED 정답이 하나인지 점검에서 모두 빠짐",
                        example = "NO_VALID_QUESTIONS",
                        nullable = true)
                QuizFailReason quizFailReason,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "개요가 저장되었는지. EXPLAINING 중 true가 되면 화면이 개요를 먼저 보여 준다 (F-28a, #113)",
                        example = "true")
                boolean overviewReady,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "선별해 저장한 파일 수 (상세의 fileCount와 같다). SELECTING 전이면 0",
                        example = "30")
                int selectedFileCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "설명이 저장된 선별 파일 수 (상세의 explainedFileCount와 같다). 진행 화면의 \"파일 설명"
                                        + " n/m\"",
                        example = "6")
                int explainedFileCount,
        @Schema(
                        description =
                                "QUEUED일 때 대기 순번 (내 앞에서 기다리는 분석 수 + 1, 전체 회원 기준). 그 밖에는 null (WP-4"
                                        + " AC6)",
                        example = "2",
                        nullable = true)
                Integer queuePosition,
        @ArraySchema(
                        arraySchema =
                                @Schema(
                                        requiredMode = Schema.RequiredMode.REQUIRED,
                                        description =
                                                "설명이 저장된 선별 파일 경로, 저장 순서로 최대 30개 (WP-4 AC7 진행 기록)."
                                                    + " 기준 분석에서 재사용한 설명 포함. EXPLAINING 전·대기 중·끝난"
                                                    + " 분석은 빈 배열"),
                        schema =
                                @Schema(
                                        example =
                                                "src/main/java/sample/mybatis/xml/SampleXmlApplication.java"))
                List<String> recentFiles,
        @Schema(
                        description =
                                "남은 예상 시간(초) = round(최근 DONE 20개 소요 시간 중앙값 × (100 − 진행률) / 100)"
                                        + " (WP-4 AC21). 표본이 3개 미만이거나 대기 중·끝난 분석이면 null",
                        example = "126",
                        nullable = true)
                Integer estimatedSecondsLeft,
        @Schema(
                        description =
                                "같은 프로젝트·커밋·수준의 이전 DONE 분석 ID (WP-4 AC20). 바뀐 파일이 없어 설명을 재사용했다는"
                                        + " 안내용. 간이 모드로 끝난 분석은 세지 않고, 주인이 아니거나 없으면 null",
                        example = "41",
                        nullable = true)
                Long sameCommitAnalysisId,
        @Schema(
                        description = "인덱스에 담은 파일 수 (AU-1 AC17 예상 시간 계산). SELECTING 전이면 null",
                        example = "1450",
                        nullable = true)
                Integer indexedFileCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "모든 파일 해설을 켜고 요청했는지 (AX-1 AC1, AU-1 AC17 예상 시간 계산)",
                        example = "true")
                boolean fullAnalysis) {

    public static AnalysisStatusResponse from(
            Analysis analysis,
            AnalysisStatusCounts counts,
            Integer queuePosition,
            List<String> recentFiles,
            Integer estimatedSecondsLeft,
            Long sameCommitAnalysisId) {
        return new AnalysisStatusResponse(
                analysis.getId(),
                analysis.getStatus(),
                analysis.getProgress(),
                analysis.getErrorCode(),
                analysis.getErrorMessage(),
                analysis.getSourceUrl(),
                analysis.getUpdatedAt().atZone(ClockConfig.ZONE).toOffsetDateTime(),
                analysis.getQuizStatus(),
                analysis.getQuizStatus() == QuizStatus.FAILED ? analysis.getQuizFailReason() : null,
                counts.overviewReady(),
                counts.selectedFileCount(),
                counts.explainedFileCount(),
                queuePosition,
                recentFiles,
                estimatedSecondsLeft,
                sameCommitAnalysisId,
                counts.indexedFileCount(),
                analysis.isFullAnalysis());
    }
}
