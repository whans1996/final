package com.vibenote.analysis.dto;

import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.SourceType;
import com.vibenote.analysis.concept.ConceptStatus;
import com.vibenote.analysis.deploy.DeployConfig;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.pipeline.UnsupportedFiles;
import com.vibenote.analysis.stack.StackDepth;
import com.vibenote.common.Level;
import com.vibenote.common.config.ClockConfig;
import com.vibenote.quiz.QuizFailReason;
import com.vibenote.quiz.QuizStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;

/** 분석 상세 (F-06 AC9). 결과 화면(SC-07)이 DONE이 되면 한 번 불러온다. 공개 분석은 다른 회원도 본다 (F-19 AC9). */
@Schema(description = "분석 상세 (개요 포함)")
public record AnalysisDetailResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "분석 ID", example = "42")
                long id,
        @Schema(description = "제목", example = "todo-app", nullable = true) String title,
        @Schema(
                        description = "메모. 주인이 아니면(mine = false) 항상 null",
                        example = "JWT 필터 순서 다시 보기",
                        nullable = true)
                String memo,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "요청한 회원의 분석인지",
                        example = "true")
                boolean mine,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "분석 주인")
                AnalysisOwnerResponse owner,
        @Schema(description = "프로젝트 이름", example = "todo-app", nullable = true) String projectName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "입력 종류", example = "ZIP")
                SourceType sourceType,
        @Schema(
                        description = "저장소 주소(정규화). ZIP 분석이면 null (F-05b AC12)",
                        example = "https://github.com/octo/todo-app",
                        nullable = true)
                String sourceUrl,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "분석 수준",
                        example = "JUNIOR")
                Level level,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "진행 상태",
                        example = "DONE")
                AnalysisStatus status,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "진행률 (0~100)",
                        example = "100")
                int progress,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "공개 여부",
                        example = "false")
                boolean isPublic,
        @Schema(description = "실패 사유 코드. FAILED가 아니면 null", example = "LLM_503", nullable = true)
                String errorCode,
        @Schema(description = "실패 사유 문구. FAILED가 아니면 null", nullable = true) String errorMessage,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "요청 시각",
                        example = "2026-11-24T14:20:00+09:00")
                OffsetDateTime createdAt,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "선별해 저장한 파일 수",
                        example = "14")
                int fileCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "설명이 만들어진 파일 수",
                        example = "14")
                int explainedFileCount,
        @Schema(
                        nullable = true,
                        description =
                                "인덱스에 담은 파일 수 (커버리지, F-28a). F-26a 이전 분석이거나 인덱스를 만들기 전이면 null",
                        example = "120")
                Integer indexedFileCount,
        @Schema(
                        nullable = true,
                        description =
                                "상한(파일 수·합계·단일 크기)을 넘어 인덱스에서 뺀 파일 수 (F-28a). F-26a 이전 분석이면 null",
                        example = "15")
                Integer droppedFileCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "간이 모드 여부. 성공한 LLM 호출 중 서버의 로컬 AI(Ollama)가 1건 이상이면 true."
                                        + " 처리 중이면 그 시점까지의 기록으로 계산한다 (F-27)",
                        example = "false")
                boolean liteMode,
        @Schema(nullable = true, description = "프로젝트 개요. 개요 생성 전·실패 시 null")
                AnalysisOverview overview,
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
                        description = "퀴즈 다시 만들기 남은 횟수 (분석당 3회 − 사용, 최소 0, L-1a)",
                        example = "2",
                        minimum = "0")
                int quizRegenerationsLeft,
        @Schema(
                        nullable = true,
                        description =
                                "붙은 프로젝트 (P-1a). 주인이 아니면(mine = false) null (주인의 프로젝트 이름·id, #468)")
                AnalysisProjectRefResponse project,
        @Schema(
                        nullable = true,
                        description =
                                "붙은 버전 (P-1a). 저장소 분석이 아직 FETCHING이거나 받기 전에 실패했으면 null. 주인이"
                                        + " 아니면(mine = false) null (커밋 sha·메시지, #468)")
                AnalysisVersionRefResponse version,
        @Schema(
                        description =
                                "증분 재분석의 기준 버전 번호 (P-1b). 같은 프로젝트·수준의 이전 분석과 비교했으면 그 버전 번호, 아니면"
                                        + " null. 주인에게는 \"바뀐 부분\" 탭을 보이는 기준이다",
                        example = "1",
                        nullable = true)
                Integer baseVersionNumber,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "읽지 않은 지원 밖 파일 (WP-4 C4). 다른 언어 코드·문서 등. 무시 폴더·생성물·비밀 파일·이미지는 세지"
                                        + " 않는다. 없으면 count 0")
                UnsupportedFilesResponse unsupportedFiles,
        @Schema(
                        description =
                                "같은 프로젝트·커밋·수준의 이전 DONE 분석 ID (WP-4 C6). 바뀐 파일이 없어 설명을 재사용했다는 안내용."
                                    + " 간이 모드로 끝난 분석은 세지 않는다. 수준이 다르거나 ZIP이거나 주인이 아니거나 없으면 null",
                        example = "41",
                        nullable = true)
                Long sameCommitAnalysisId,
        @Schema(
                        description = "감지한 스택 (WP-4 D3). 프롬프트 첫 줄에 쓴다. 선별 전·이전 분석이면 null",
                        example = "Spring Boot·MyBatis 백엔드와 React·TypeScript 프런트",
                        nullable = true)
                String stackSummary,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "스택마다 어디까지 읽었는지 (AS-1 AC1). 깊은 순. 찾은 API와 요청 흐름이 지나간 파일로 계산한다. 개요가"
                                        + " 없으면 빈 목록")
                List<StackDepth> stackDepths,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "실행·배포 구성 파일(Dockerfile·Docker Compose·GitHub Actions)에 적힌 사실 (AS-1"
                                        + " AC5). 주인이 아니거나 그런 파일이 없으면 빈 목록")
                List<DeployConfig> deployConfigs,
        @Schema(description = "분석한 브랜치 (WP-4 D2). 기본 브랜치면 null", example = "dev", nullable = true)
                String sourceRef,
        @Schema(description = "분석한 하위 폴더 (WP-4 D2). 전체면 null", example = "backend", nullable = true)
                String sourceSubdir,
        @Schema(
                        description =
                                "요청 때 적은 중점 (WP-5 AC32). 없거나 주인이 아니면(mine = false) null (메모처럼 주인만"
                                        + " 본다)",
                        example = "로그인과 JWT 인증 흐름",
                        nullable = true)
                String focus,
        @Schema(
                        description =
                                "개념 추출 결과 (WP-5 AC34): READY 연결 있음, EMPTY 연결 0개, FAILED 추출 실패,"
                                        + " RUNNING 다시 뽑는 중. 추출 전이거나 이전 분석이면 null",
                        example = "READY",
                        nullable = true)
                ConceptStatus conceptStatus,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "남은 개념 다시 뽑기 횟수 (WP-5 AC35, 분석당 analysis.concept.max-reruns)",
                        example = "2")
                int conceptRerunsLeft,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "같은 프로젝트에 이 분석보다 먼저 끝낸 내 분석이 있어 \"바뀐 부분\"에서 비교할 수 있는지 (WP-11"
                                        + " AC17). 수준·버전 번호와 관계없다. 주인이 아니면 false",
                        example = "true")
                boolean canCompare,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "분석당 FAILED가 아닌 실행 흐름 상한 (analysis.flow.max-per-analysis)",
                        example = "6")
                int maxFlows) {

    /** 지원 밖 파일 수와 확장자별 개수 (WP-4 AC19). */
    @Schema(description = "지원 밖 파일")
    public record UnsupportedFilesResponse(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "전체 개수",
                            example = "15")
                    int count,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "확장자별 개수. 많은 순 최대 5개")
                    List<ExtensionCount> extensions) {}

    @Schema(description = "확장자별 지원 밖 파일 수")
    public record ExtensionCount(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "점 없는 소문자 확장자",
                            example = "py")
                    String ext,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "개수", example = "12")
                    int count) {}

    /**
     * viewerId가 주인이 아니면 메모를 숨긴다 (F-19 AC9). 비회원이면 viewerId가 null이다 (WP-1 AC4).
     *
     * @param maxRegenerations 분석당 퀴즈 재생성 상한 ({@code quiz.max-regenerations})
     * @param maxConceptReruns 분석당 개념 다시 뽑기 상한 ({@code analysis.concept.max-reruns})
     * @param stackDepths 스택별 읽은 깊이 (AS-1 AC1)
     * @param deployConfigs 실행·배포 구성 (AS-1 AC5). 주인이 아니면 빈 목록
     * @param maxFlows 분석당 실행 흐름 상한 ({@code analysis.flow.max-per-analysis})
     */
    public static AnalysisDetailResponse from(
            AnalysisDetail a,
            Long viewerId,
            int maxRegenerations,
            int maxConceptReruns,
            List<StackDepth> stackDepths,
            List<DeployConfig> deployConfigs,
            int maxFlows) {
        boolean mine = viewerId != null && viewerId.equals(a.getUserId());
        return new AnalysisDetailResponse(
                a.getId(),
                a.getTitle(),
                mine ? a.getMemo() : null,
                mine,
                new AnalysisOwnerResponse(a.getUserId(), a.getOwnerNickname()),
                a.getProjectName(),
                a.getSourceType(),
                a.getSourceUrl(),
                a.getLevel(),
                a.getStatus(),
                a.getProgress(),
                a.getIsPublic(),
                a.getErrorCode(),
                a.getErrorMessage(),
                a.getCreatedAt().atZone(ClockConfig.ZONE).toOffsetDateTime(),
                a.getFileCount(),
                a.getExplainedFileCount(),
                a.getIndexedFiles(),
                a.getDroppedFiles(),
                a.isLiteMode(),
                a.getOverview(),
                a.getQuizStatus(),
                a.getQuizStatus() == QuizStatus.FAILED ? a.getQuizFailReason() : null,
                Math.max(0, maxRegenerations - a.getQuizRegenerationsUsed()),
                // #468: 주인의 프로젝트 이름·id와 커밋 sha·메시지는 주인에게만 준다
                mine
                        ? new AnalysisProjectRefResponse(a.getProjectId(), a.getProjectRefName())
                        : null,
                !mine || a.getProjectVersionId() == null
                        ? null
                        : new AnalysisVersionRefResponse(
                                a.getProjectVersionId(),
                                a.getVersionNumber(),
                                a.getVersionCommitSha(),
                                a.getVersionCommitMessage(),
                                a.getVersionCommittedAt() == null
                                        ? null
                                        : a.getVersionCommittedAt()
                                                .atZone(ClockConfig.ZONE)
                                                .toOffsetDateTime()),
                a.getBaseVersionNumber(),
                new UnsupportedFilesResponse(
                        a.getUnsupportedFileCount(),
                        a.getUnsupportedExtensions() == null
                                ? List.of()
                                : UnsupportedFiles.shown(List.of(a.getUnsupportedExtensions()))
                                        .stream()
                                        .map(e -> new ExtensionCount(e.ext(), e.count()))
                                        .toList()),
                // 이전 분석은 주인의 것(비공개일 수 있다)이라 주인에게만 준다
                mine ? a.getSameCommitAnalysisId() : null,
                a.getStackSummary(),
                stackDepths,
                deployConfigs,
                emptyToNull(a.getSourceRef()),
                emptyToNull(a.getSourceSubdir()),
                mine ? a.getFocus() : null,
                a.getConceptStatus(),
                Math.max(0, maxConceptReruns - a.getConceptReruns()),
                // 이전 분석은 주인의 것(비공개일 수 있다)이라 주인에게만 알린다
                mine && a.isHasEarlierAnalyses(),
                maxFlows);
    }

    private static String emptyToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }
}
