package com.vibenote.job.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 직무별 채용 검색 링크 (WP-8 AC16). 공고 데이터는 받지 않는다. */
@Schema(description = "채용 검색 링크")
public record JobSearchResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "제공처", example = "고용24")
                String provider,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "그 직무 검색어를 넣은 고용24 채용정보 검색 주소",
                        example =
                                "https://www.work24.go.kr/wk/a/b/1200/retriveDtlEmpSrchList.do?srcKeyword=%EB%8D%B0%EC%9D%B4%ED%84%B0%EB%B2%A0%EC%9D%B4%EC%8A%A4%20%EC%97%94%EC%A7%80%EB%8B%88%EC%96%B4")
                String url) {

    public static final String PROVIDER = "고용24";
}
