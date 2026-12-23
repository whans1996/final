package com.vibenote.analysis.full;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 전체 파일 해설 저장 (AX-1). SQL은 {@code mapper/analysis/FullRunMapper.xml}. 실행 행 갱신은 시작 때 읽은 실행 번호({@code
 * attempts})와 진행 중 상태일 때만 쓴다 (watchdog·다시 채우기 뒤 늦게 끝난 작업이 덮어쓰지 않게).
 */
@Mapper
public interface FullRunMapper {

    Optional<FullRunRow> findRun(long analysisId);

    /** 행이 없을 때만 PENDING 행을 만든다. 만들었으면 1. */
    int insertRun(
            @Param("analysisId") long analysisId,
            @Param("phases") String phases,
            @Param("now") LocalDateTime now);

    /** 진행 중이 아니면 실행 번호를 올리고 PENDING으로 되돌린다 (POST /full-run). 바꿨으면 1. */
    int restartRun(
            @Param("analysisId") long analysisId,
            @Param("phases") String phases,
            @Param("now") LocalDateTime now);

    /** 진행 중이 아니면 실행 번호를 올리고 PENDING으로, 단계 JSON은 FLOWS만 PENDING으로 바꾼 것 (UX-8a AC10). 바꿨으면 1. */
    int restartFlows(
            @Param("analysisId") long analysisId,
            @Param("phases") String phases,
            @Param("now") LocalDateTime now);

    int markRunning(
            @Param("analysisId") long analysisId,
            @Param("attempt") int attempt,
            @Param("now") LocalDateTime now);

    /** 진행률과 토큰(더하기)을 남긴다. RUNNING이고 실행 번호가 같을 때만. */
    int updateProgress(
            @Param("analysisId") long analysisId,
            @Param("attempt") int attempt,
            @Param("phase") String phase,
            @Param("phases") String phases,
            @Param("tokens") long tokens,
            @Param("now") LocalDateTime now);

    int finish(
            @Param("analysisId") long analysisId,
            @Param("attempt") int attempt,
            @Param("status") String status,
            @Param("errorCode") String errorCode,
            @Param("phases") String phases,
            @Param("now") LocalDateTime now);

    /** before 이후 갱신이 없는 진행 중 실행을 FAILED로 (AC6 watchdog). before가 null이면 모두 (재기동 복구). */
    int failStuck(
            @Param("errorCode") String errorCode,
            @Param("before") LocalDateTime before,
            @Param("now") LocalDateTime now);

    /**
     * 결과 저장 트랜잭션 맨 앞에서 이 실행(번호)이 아직 RUNNING인지 행 잠금과 함께 본다. 분석 삭제(cancelRun)·watchdog·다시 채우기와 늦은 저장이
     * 엇갈리지 않게 한다 (Codex 리뷰).
     */
    int lockRunning(@Param("analysisId") long analysisId, @Param("attempt") int attempt);

    /** 분석을 지우면 진행 중 실행을 FAILED로 바꿔 작업의 다음 진행 저장이 0행이 되어 멈추게 한다 (PR 리뷰). */
    int cancelRun(
            @Param("analysisId") long analysisId,
            @Param("errorCode") String errorCode,
            @Param("now") LocalDateTime now);

    /** 지운 파일들의 내용 해시 중 더 쓰는 파일이 없는 요약 캐시를 지운다 (file_blobs 정리와 같은 방식, PR 리뷰). */
    int deleteOrphanDigests(@Param("hashes") Collection<String> hashes);

    /** doc 층을 뺀 분석 파일 + 원문. */
    List<FullRunFile> findFiles(long analysisId);

    List<DigestRow> findDigests(
            @Param("hashes") Collection<String> hashes,
            @Param("promptVersion") String promptVersion,
            @Param("model") String model);

    /** 같은 키가 있으면 그대로 둔다 (먼저 저장한 것이 캐시다). */
    int insertDigest(@Param("d") DigestRow digest, @Param("now") LocalDateTime now);

    int attachDigest(
            @Param("fileId") long fileId,
            @Param("hash") String hash,
            @Param("promptVersion") String promptVersion,
            @Param("model") String model);

    /** 지도용 파일 (doc 제외, 원문 없이) + 선별 파일 설명 역할 + 붙은 요약. */
    List<MapFileRow> findMapFiles(long analysisId);

    /** 파일 하나 (doc 포함). 없으면 빈 값. */
    Optional<MapFileRow> findMapFile(
            @Param("analysisId") long analysisId, @Param("fileId") long fileId);

    /** 분석 파일마다 붙은 요약의 역할·요약 (모듈 요약 입력·지도). */
    List<DigestBrief> findBriefs(long analysisId);

    /**
     * 보강 연결(origin=EXPANDED) 중 이 분석 퀴즈에 보강 문항이 하나도 없는 것 (AC29, #540). 문항 생성이 실패한 개념을 다시 채우기가 되살린다.
     * 숨긴 카드·주인이 숨긴 연결은 뺀다. 숨긴 문항도 문항으로 센다.
     */
    List<com.vibenote.analysis.concept.ExpandedLink> findExpandedWithoutQuestions(long analysisId);

    /** 파일에 붙은 요약 (없으면 빈 값). */
    Optional<DigestRow> findFileDigest(@Param("fileId") long fileId);

    // ── 테스트 대상·변경 지도 (AC26·AC32·AC33) ──

    /** 같은 분석에서 요약의 테스트 대상(targets)에 이 경로가 있는 테스트 파일. */
    List<TestRef> findTestedBy(@Param("analysisId") long analysisId, @Param("path") String path);

    /** 비교 기준 분석: 저장한 기준(지워지지 않은 것), 없으면 같은 프로젝트의 바로 앞 DONE 분석. */
    Optional<MapBase> findMapBase(@Param("analysisId") long analysisId);

    /** 고른 기준(예전 바뀐 부분 주소의 base, AC42): 같은 회원·같은 프로젝트의 다른 미삭제 DONE 분석일 때만. */
    Optional<MapBase> findChosenMapBase(
            @Param("analysisId") long analysisId, @Param("baseId") long baseId);

    /** 기준 분석의 같은 경로 파일이 다른 원문이면 그 원문의 요약 (가장 최근 것). */
    Optional<String> findPreviousSummary(
            @Param("baseId") long baseId,
            @Param("path") String path,
            @Param("contentHash") String contentHash);

    /** 전체 실행이 이 분석에서 자세히 해설한 선별 밖 파일 수 (분석당 상한에 쓴다). */
    int countFullRunExplained(long analysisId);

    List<ModuleRow> findModules(long analysisId);

    Optional<ModuleRow> findCachedModule(
            @Param("cacheKey") String cacheKey,
            @Param("promptVersion") String promptVersion,
            @Param("model") String model);

    int deleteModules(long analysisId);

    int insertModule(@Param("m") ModuleRow module);

    int attachModule(
            @Param("fileIds") Collection<Long> fileIds, @Param("moduleKey") String moduleKey);

    // ── 요청 경로 (AC22~AC24) ──

    List<RouteRow> findRoutes(long analysisId);

    /** 같은 캐시 키로 저장된 경로의 단계 JSON (어느 분석 것이든 같은 문장이다). */
    Optional<String> findCachedRouteSteps(@Param("cacheKey") String cacheKey);

    int deleteRoutes(long analysisId);

    int insertRoute(@Param("r") RouteRow route, @Param("now") LocalDateTime now);
}
