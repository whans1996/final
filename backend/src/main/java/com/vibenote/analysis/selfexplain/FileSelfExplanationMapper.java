package com.vibenote.analysis.selfexplain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 파일 대상 {@code self_explanations} (AX-1 AC35·AC39). SQL:
 * resources/mapper/analysis/FileSelfExplanationMapper.xml. 하루 한도 세기·실패 기록·시작 시각·지우기·탈퇴 정리는 카드 단위
 * 매퍼가 표 전체로 한다.
 */
@Mapper
public interface FileSelfExplanationMapper {

    void insert(FileSelfExplanation explanation);

    /** 분석을 지우면 그 분석의 파일 단위 설명 글·결과를 지운다. 행은 하루 한도(AC39 "지운 것 포함")를 세려고 남긴다 (V70, PR 리뷰). */
    int softDeleteByAnalysis(@Param("analysisId") long analysisId, @Param("now") LocalDateTime now);

    Optional<FileSelfExplanation> findById(@Param("id") long id);

    /** 그 파일의 내 설명, 지운 것 빼고 최근 순. */
    List<FileSelfExplanation> findByFile(
            @Param("fileId") long fileId, @Param("userId") long userId, @Param("limit") int limit);

    /** 첨삭에 쓸 파일 정보 (경로·원문·간단 해설 요약·프로젝트 이름). */
    Optional<FileContext> findContext(@Param("id") long id);

    int complete(
            @Param("id") long id,
            @Param("result") FileSelfExplanationResult result,
            @Param("now") LocalDateTime now);

    record FileContext(String path, String content, String summary, String projectName) {}
}
