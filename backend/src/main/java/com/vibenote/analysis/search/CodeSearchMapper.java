package com.vibenote.analysis.search;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CodeSearchMapper {

    /**
     * 경로나 원문에 keyword(LIKE 와일드카드를 '!'로 이스케이프한 값)가 든 파일의 원문. selectedOnly면 선정 파일만. 선정 파일 먼저, 그다음
     * 경로순.
     */
    List<SearchFile> findFiles(
            @Param("analysisId") long analysisId,
            @Param("selectedOnly") boolean selectedOnly,
            @Param("keyword") String keyword);
}
