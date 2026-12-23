package com.vibenote.analysis;

import com.vibenote.analysis.domain.Analysis;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.domain.AnalysisListItem;
import com.vibenote.analysis.domain.AnalysisStatusCounts;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.pipeline.UnsupportedFiles;
import com.vibenote.analysis.stack.StackDepth;
import com.vibenote.quiz.QuizFailReason;
import com.vibenote.quiz.QuizStatus;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/analysis/AnalysisMapper.xml */
@Mapper
public interface AnalysisMapper {

    /** 분석을 버전에 붙인다 (P-1a FETCHING). */
    void updateVersion(@Param("id") long id, @Param("versionId") long versionId);

    /** 생성된 id를 {@code analysis.id}에 채운다. created_at·updated_at은 서비스의 Clock 값으로 넣는다. */
    void insert(Analysis analysis);

    /** since 이후 만든 분석 중 FAILED가 아닌 것의 수. 일일 한도용이라 soft delete된 분석도 센다 (V2 규칙). */
    long countRequestedSince(@Param("userId") long userId, @Param("since") LocalDateTime since);

    /**
     * 내 미삭제 분석, created_at 최신순(같으면 id 내림차순). 붙은 버전 번호를 함께 준다 (P-1a AC12). keyword(LIKE 이스케이프됨)는
     * 제목·메모·프로젝트 이름, statuses는 상태 목록 (둘 다 null이면 조건 없음, WP-11 U6).
     */
    List<AnalysisListItem> findByUser(
            @Param("userId") long userId,
            @Param("keyword") String keyword,
            @Param("statuses") List<String> statuses,
            @Param("size") int size,
            @Param("offset") long offset);

    long countByUser(
            @Param("userId") long userId,
            @Param("keyword") String keyword,
            @Param("statuses") List<String> statuses);

    /** 본인의 미삭제 DONE 분석, 최근 완료 순 {@code limit}개 (UC-8 L3). */
    List<Analysis> findRecentDone(@Param("userId") long userId, @Param("limit") int limit);

    /** 본인의 미삭제 분석. 없거나 남의 것이거나 삭제됐으면 empty. */
    Optional<Analysis> findOwned(@Param("id") long id, @Param("userId") long userId);

    /** 진행 중인 분석을 FAILED로 바꾼다 (progress는 그대로). 이미 DONE·FAILED면 바꾸지 않는다. */
    int markFailed(
            @Param("id") long id,
            @Param("errorCode") String errorCode,
            @Param("errorMessage") String errorMessage,
            @Param("now") LocalDateTime now);

    /** id로 찾는다 (삭제 여부와 상관없음). 파이프라인 내부용. */
    Optional<Analysis> findById(long id);

    /** 단계 진입. 이미 DONE·FAILED면 바꾸지 않는다 (0 반환). */
    int updateStage(
            @Param("id") long id,
            @Param("status") AnalysisStatus status,
            @Param("progress") int progress,
            @Param("now") LocalDateTime now);

    /**
     * 원문을 file_blobs에 넣는다. 같은 해시가 있으면 그대로 둔다 (WP-2 AC28). {@link #insertFiles}보다 먼저, 같은 트랜잭션에서 부른다.
     */
    void insertBlobs(@Param("files") List<AnalysisFile> files);

    void insertFiles(@Param("files") List<AnalysisFile> files);

    /** 인덱스에 담은 파일 수와 상한으로 버린 파일 수 (F-26a AC2), 뺀 파일 경로 (AU-1 AC16, 없으면 null). */
    void updateIndexCounts(
            @Param("id") long id,
            @Param("indexedFiles") int indexedFiles,
            @Param("droppedFiles") int droppedFiles,
            @Param("excludedFiles") com.vibenote.analysis.pipeline.ExcludedFiles excludedFiles);

    /** 주인의 미삭제 분석에서 뺀 파일 (AU-1 AC16). 분석이 없거나 남의 것이면 empty. */
    java.util.Optional<ExcludedRow> findExcludedFiles(
            @Param("id") long id, @Param("userId") long userId);

    /**
     * @param droppedFiles 상한으로 뺀 파일 수
     * @param excludedFiles 뺀 파일 경로 (AU-1 전 분석·뺀 파일 없음이면 null)
     */
    record ExcludedRow(
            int droppedFiles, com.vibenote.analysis.pipeline.ExcludedFiles excludedFiles) {}

    /** 같은 프로젝트·커밋·수준의 이전 DONE 분석 ID (WP-4 AC20). 없으면 null. */
    Long findSameCommitAnalysisId(@Param("id") long id);

    /** 최근 DONE 분석 {@code limit}개의 소요 시간(초), 완료 시각 역순 (WP-4 AC21). */
    List<Long> findRecentDurations(@Param("limit") int limit);

    /** 감지한 스택(WP-4 AC25)과 지원 밖 파일(AC19). 호출자가 lockInProgress로 행을 잠근 뒤 부른다. */
    void updateIndexSummary(
            @Param("id") long id,
            @Param("stackSummary") String stackSummary,
            @Param("unsupportedFileCount") int unsupportedFileCount,
            @Param("unsupportedExtensions") UnsupportedFiles.Extension[] unsupportedExtensions);

    /** 분석의 선별 파일 전체(content 포함), id 오름차순 = 선별 우선순위. 파이프라인 내부용. */
    List<AnalysisFile> findFiles(long analysisId);

    /**
     * 분석의 인덱스 전체(선별 여부와 상관없음), id 오름차순 (F-26a 5.5절). 개요 입력용이라 content는 루트 README.md만 채우고 나머지는
     * null이다 (인덱스 합계 최대 30MB를 다시 읽지 않기 위해).
     */
    List<AnalysisFile> findIndexFiles(long analysisId);

    /** 분석 파일 전체의 id·path·layer·selected (원문 없음, id 오름차순). 흐름 단계를 보는 사람에 맞출 때 쓴다 (#468). */
    List<AnalysisFile> findFileRefs(long analysisId);

    /**
     * API 탐지·실행 흐름 입력 (F-26b 5.5절): 선별 파일 + 선별 밖 controller·service·mapper layer 파일(content 포함), 선별
     * 파일 먼저(id 오름차순) 그다음 선별 밖(id 오름차순). {@code selected}를 채운다.
     */
    List<AnalysisFile> findApiAndFlowFiles(long analysisId);

    /**
     * controller layer 파일 전체(선별 여부와 상관없음, content·selected 포함), id 오름차순. 구조 계산이 API를 다시 훑는다 (F-26b
     * AC10).
     */
    List<AnalysisFile> findControllerFiles(long analysisId);

    /** #462 전역 예외 처리기로 보이는 Java 파일 (선별 밖 포함, content 포함). */
    List<AnalysisFile> findAdviceFiles(long analysisId);

    /**
     * 분석의 파일 중 id가 주어진 것(선별 여부와 상관없음, content 포함), id 오름차순. 실행 흐름 단계의 줄 범위를 찾는다 (WP-5 AC1·AC31:
     * 분석에서 뺀 파일도 흐름 근거는 그대로).
     */
    List<AnalysisFile> findFilesByIds(
            @Param("analysisId") long analysisId, @Param("ids") java.util.Collection<Long> ids);

    /**
     * (분석, 경로) 묶음의 파일 (선별 여부와 상관없음, id·analysisId·path·content), id 오름차순 (NU-3 AC1·AC2). refs는 비지
     * 않는다.
     */
    List<AnalysisFile> findFilesByPaths(
            @Param("refs") java.util.Collection<AnalysisService.FileRef> refs);

    /**
     * 구조 그래프 scope=all 입력 (WP-5 AC15): 인덱스 파일 전체(선별 여부와 상관없음, content·selected·역할·요약 포함), id 오름차순.
     */
    List<AnalysisFile> findStructureFiles(long analysisId);

    /**
     * 분석의 파일 목록(content 제외, F-06 AC10). selected면 선별 파일 id 오름차순, 아니면 선별 밖 파일 경로 오름차순(열 콜레이션이라 대소문자
     * 무시, F-28b AC1).
     */
    List<AnalysisFile> findFileSummaries(
            @Param("analysisId") long analysisId, @Param("selected") boolean selected);

    /** 그 분석의 파일 하나(content 포함, 선별 밖 포함 F-28b AC2). 다른 분석의 파일이면 empty (F-06 AC11). */
    Optional<AnalysisFile> findFile(
            @Param("analysisId") long analysisId, @Param("fileId") long fileId);

    /** TR-1 AC7: 그 파일의 주인이 고친 설명과 다른 수준 설명 본문 (WP-6). */
    List<String> findOtherFileSummaries(
            @Param("analysisId") long analysisId, @Param("fileId") long fileId);

    /** TR-1 AC7: 원문이나 경로에 이 이름 가운데 하나라도 (대소문자까지 같게) 든 파일의 id·경로·원문, {@code afterId} 뒤부터. */
    List<AnalysisFile> findFilesMentioning(
            @Param("analysisId") long analysisId,
            @Param("names") Collection<String> names,
            @Param("afterId") long afterId,
            @Param("limit") int limit);

    /**
     * 전체 실행 EXPLAIN 대상 (UX-8a AC19): 선별 밖 코드 파일(doc·test·migration 제외) 중 설명이 없고 요청 시 설명이 진행 중이 아닌
     * 것, 중요도 높은 순(같으면 경로순).
     */
    List<Long> findExplainTargetIds(long analysisId);

    /** EXPLAIN 해설 저장 (UX-8a AC19). 그사이 설명이 생겼거나 요청 시 설명이 진행 중이면 바꾸지 않는다. 바꾼 행 수. */
    int saveFullRunExplanation(
            @Param("e") com.vibenote.analysis.explain.FileExplanation explanation);

    /** 파일 하나(content 포함)를 id로 찾는다. 요청 시 설명 작업용 (F-28b). 분석 삭제로 행이 지워졌으면 empty. */
    Optional<AnalysisFile> findFileById(long fileId);

    /** 회원의 분석(soft delete 포함) 파일 중 since 이후 요청 시 설명을 요청했고 PENDING·DONE인 수 (F-28b AC7). */
    long countFileExplainSince(@Param("userId") long userId, @Param("since") LocalDateTime since);

    /** 요청 시 설명을 PENDING으로 두고 요청 시각을 남긴다 (F-28b AC3). */
    void startFileExplain(@Param("fileId") long fileId, @Param("now") LocalDateTime now);

    /** PENDING인 파일에 설명을 저장하고 DONE으로 바꾼다 (F-28b AC3). 바꾼 행 수. */
    int finishFileExplain(
            @Param("fileId") long fileId,
            @Param("role") String role,
            @Param("summary") String summary,
            @Param("whyThisWay") String whyThisWay,
            @Param("commonMisconception") String commonMisconception,
            @Param("attempt") Integer attempt);

    /** PENDING인 파일을 FAILED로 바꾼다 (F-28b AC5). 바꾼 행 수. */
    int failFileExplain(@Param("fileId") long fileId, @Param("attempt") Integer attempt);

    /**
     * PENDING인 요청 시 설명을 모두 FAILED로 바꾼다 (재시작 복구, F-28b AC10). 바꾼 행 수. {@code before}가 있으면 그 시각보다 오래
     * 멈춘 것만 (WP-2 AC25 감시).
     */
    int failInterruptedFileExplains(@Param("before") LocalDateTime before);

    /**
     * 볼 수 있는 분석: 미삭제이고 내 것이거나 공개·DONE이고 주인이 ACTIVE (F-19). 아니면 empty. userId가 null(비회원)이면 공개 분석만
     * (WP-1 AC4). shareTokenHash가 활성(now 기준 만료·취소 안 됨) 비밀 링크와 맞으면 비공개여도 공개 분석과 같은 조건으로 본다 (AC18).
     */
    Optional<Analysis> findViewable(
            @Param("id") long id,
            @Param("userId") Long userId,
            @Param("shareTokenHash") String shareTokenHash,
            @Param("now") LocalDateTime now);

    /** WP-1 AC7 공개 전 미리보기의 선별 파일 한 줄. redactedCount는 내용 속 marker 수. */
    record PreviewFileRow(long id, String path, String layer, int redactedCount) {}

    /** 선별 파일과 각 파일 내용의 marker({@code [REDACTED]}) 수, id 순 (WP-1 AC7). */
    List<PreviewFileRow> findPreviewFiles(
            @Param("analysisId") long analysisId, @Param("marker") String marker);

    /** 선별 파일 수 (WP-5 AC30·AC31). */
    int countSelectedFiles(@Param("analysisId") long analysisId);

    /** 파일을 분석에 넣거나 뺀다 (WP-5 AC30·AC31). */
    void updateFileSelected(@Param("fileId") long fileId, @Param("selected") boolean selected);

    /** 선별 밖 파일 수 (WP-1 AC7). */
    int countUnselectedFiles(@Param("analysisId") long analysisId);

    /** 진행 화면의 개요 저장 여부·선별·설명 파일 수 (F-28a AC7). 권한은 호출자가 먼저 확인한다. */
    AnalysisStatusCounts findStatusCounts(@Param("id") long id);

    /** 볼 수 있는 분석 + overview + 파일 수 (F-06 AC9) + 주인 닉네임 (F-19 AC9). */
    Optional<AnalysisDetail> findViewableDetail(
            @Param("id") long id,
            @Param("userId") Long userId,
            @Param("shareTokenHash") String shareTokenHash,
            @Param("now") LocalDateTime now);

    /** AS-1 AC1: 확장자마다 파일 수와 API·요청 흐름이 닿은 파일 수 (설정·테스트·문서, 매퍼가 아닌 XML 제외). */
    List<StackDepth.Reach> findStackReach(@Param("id") long id);

    /** AS-1 AC5: 실행·배포 구성 파일의 경로와 내용 (경로순). */
    List<AnalysisFile> findDeployFiles(
            @Param("analysisId") long analysisId, @Param("limit") int limit);

    /** 내 미삭제 분석의 제목·메모를 바꾼다 (F-19 AC1). 바꾼 행 수. */
    int updateInfo(
            @Param("id") long id,
            @Param("userId") long userId,
            @Param("title") String title,
            @Param("memo") String memo,
            @Param("now") LocalDateTime now);

    /** 내 미삭제 분석의 공개 여부. 공개는 DONE일 때만 바꾼다 (F-19 AC4·AC5). 바꾼 행 수. */
    int updateVisibility(
            @Param("id") long id,
            @Param("userId") long userId,
            @Param("isPublic") boolean isPublic,
            @Param("now") LocalDateTime now);

    /** 내 미삭제 DONE·FAILED 분석에 deleted_at을 채운다 (F-19 AC6·AC7). 바꾼 행 수. */
    int softDelete(
            @Param("id") long id, @Param("userId") long userId, @Param("now") LocalDateTime now);

    /** 내 미삭제 FAILED URL 분석에 deleted_at을 채운다 (L-1a AC1·AC3). 바꾼 행 수. */
    int softDeleteFailedUrl(
            @Param("id") long id, @Param("userId") long userId, @Param("now") LocalDateTime now);

    /** QUIZ 단계의 퀴즈 상태 (L-1a AC4). */
    void updateQuizStatus(@Param("id") long id, @Param("quizStatus") QuizStatus quizStatus);

    /** 퀴즈 실패 이유 (#559). null이면 비운다. */
    void updateQuizFailReason(@Param("id") long id, @Param("reason") QuizFailReason reason);

    /**
     * 내 미삭제 DONE 분석의 퀴즈가 FAILED이고 재생성 횟수가 max 미만이면 GENERATING으로 바꾸고 횟수를 1 늘린다 (L-1a AC5). 바꾼 행 수.
     */
    int startQuizRegeneration(
            @Param("id") long id, @Param("userId") long userId, @Param("max") int max);

    /**
     * 내 미삭제 DONE 분석의 퀴즈가 READY이고 재생성 횟수가 max 미만이면 GENERATING으로 바꾸고 횟수를 1 늘린다 (WP-7 AC20 문항 더 만들기).
     * 바꾼 행 수.
     */
    int startQuizAppend(@Param("id") long id, @Param("userId") long userId, @Param("max") int max);

    /** 재생성 실패로 끝낸다: 퀴즈 행이 있으면(덧붙이기) READY, 없으면 FAILED (L-1a AC6, WP-7 AC20). 바꾼 행 수. */
    int failQuizRegeneration(@Param("id") long id, @Param("attempt") Integer attempt);

    /** 퀴즈 재생성 실행 번호 = 지금까지 요청 수 (UC-1: 감시로 실패한 옛 실행이 다시 요청한 결과를 덮지 않게). 행이 없으면 null */
    Integer findQuizAttempt(@Param("id") long id);

    /** 재생성 중(GENERATING)이고 삭제되지 않은 분석의 퀴즈 상태를 바꾼다 (L-1a AC5·AC6·AC8). 바꾼 행 수. */
    int finishQuizRegeneration(
            @Param("id") long id,
            @Param("quizStatus") QuizStatus quizStatus,
            @Param("attempt") Integer attempt,
            @Param("refund") boolean refund);

    /** 퀴즈 재생성 중(GENERATING)이고 삭제되지 않은 분석인지 (L-1a AC8). */
    boolean isQuizRegenerating(@Param("id") long id);

    /** GENERATING인 퀴즈를 모두 FAILED로 바꾼다 (재시작 복구, L-1a AC8). */
    int failInterruptedQuizRegenerations(@Param("before") LocalDateTime before);

    /** 실행기에서 시작한 시각 (UC-1 S2). 감시는 이 시각부터 재고, 시작 전 대기는 세지 않는다. 바꾼 행 수. */
    int markFileExplainStarted(@Param("id") long id, @Param("now") LocalDateTime now);

    /** 실행기에서 시작한 시각 (UC-1 S2). 감시는 이 시각부터 재고, 시작 전 대기는 세지 않는다. 바꾼 행 수. */
    int markQuizStarted(@Param("id") long id, @Param("now") LocalDateTime now);

    /** 본인의 미삭제 분석 + overview를 {@code FOR UPDATE}로 잠근다 (I-1a AC7). 아니면 empty. */
    Optional<AnalysisDetail> lockOwnedDetail(@Param("id") long id, @Param("userId") long userId);

    /** 분석 + overview (삭제 여부와 상관없음). */
    Optional<AnalysisDetail> findDetailById(long id);

    /** 진행 중이고 삭제되지 않은 분석이면 행을 잠그고 id를 돌려준다 (#91). */
    Optional<Long> lockInProgress(long id);

    /**
     * 회원의 미삭제 분석 id 전체 (진행 중 포함)를 잠금 읽기로 얻는다. 회원 탈퇴 정리용 (#91). 탈퇴 트랜잭션의 스냅샷 뒤에 커밋된 분석도 보도록 일반
     * SELECT가 아니라 최신 커밋을 읽는 FOR UPDATE를 쓴다.
     */
    List<Long> findUndeletedIds(long userId);

    void deleteConceptLinks(long analysisId);

    void deleteFlows(long analysisId);

    /** 분석 파일이 참조하는 원문 해시 (중복 없음, WP-2 AC29). */
    List<String> findContentHashes(long analysisId);

    void deleteFiles(long analysisId);

    /** 주어진 해시 중 어떤 analysis_files도 참조하지 않는 원문을 지운다 (WP-2 AC29). 지운 행 수. */
    int deleteOrphanBlobs(@Param("hashes") List<String> hashes);

    void updateOverview(@Param("id") long id, @Param("overview") AnalysisOverview overview);

    /** 실행기를 기다리는 미삭제 분석 중 id가 이것보다 작은 것의 수 (WP-4 AC6 대기 순번 = 이 값 + 1). */
    int countQueuedBefore(long id);

    /** 설명이 저장된 선별 파일 경로, 저장 순서(explained_at, id)로 최대 30개 (WP-4 AC7 진행 기록). */
    List<String> findRecentExplainedPaths(long analysisId);

    /** 주인의 진행 중 미삭제 분석을 FAILED·취소 사유로 바꾼다 (WP-4 AC9, progress는 그대로). 바꾼 행 수. */
    int cancel(
            @Param("id") long id,
            @Param("userId") long userId,
            @Param("errorCode") String errorCode,
            @Param("errorMessage") String errorMessage,
            @Param("now") LocalDateTime now);

    void updateFileExplanation(
            @Param("analysisId") long analysisId,
            @Param("fileId") long fileId,
            @Param("role") String role,
            @Param("summary") String summary,
            @Param("whyThisWay") String whyThisWay,
            @Param("commonMisconception") String commonMisconception,
            @Param("now") LocalDateTime now);

    /**
     * 진행 중인 미삭제 분석을 FAILED로 바꾼다 (progress는 그대로, 재시작 복구). {@code before}가 있으면 그 시각보다 오래 멈춘 것만 (WP-2
     * AC25 감시). {@link #findInterrupted}로 고른 뒤 같은 조건으로 한 행씩 바꾼다 (NT-2 AC4: 바꾼 분석마다 알림).
     */
    List<Analysis> findInterrupted(@Param("before") LocalDateTime before);

    int failInterrupted(
            @Param("id") long id,
            @Param("errorCode") String errorCode,
            @Param("errorMessage") String errorMessage,
            @Param("now") LocalDateTime now,
            @Param("before") LocalDateTime before);
}
