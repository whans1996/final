package com.vibenote.analysis.search;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CodeSearchMapper {

    /** 분석의 파일 원문. selectedOnly면 선정 파일만. 선정 파일 먼저, 그다음 경로순. */
    List<SearchFile> findFiles(
            @Param("analysisId") long analysisId, @Param("selectedOnly") boolean selectedOnly);
}
