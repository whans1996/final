package com.vibenote.news.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;

@Schema(description = "개발 뉴스 한 건 (제목·원문 링크·발췌만, 본문 없음)")
public record NewsItemResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "31") long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "출처 이름 (Hacker News·기업 기술블로그)",
                        example = "우아한형제들 기술블로그")
                String source,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "제목",
                        example = "Spring Boot 4로 올린 이야기")
                String title,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "원문 주소 (새 창으로 연다)",
                        example = "https://techblog.woowahan.com/12345/")
                String url,
        @Schema(nullable = true, description = "피드 요약 앞 200자. 없으면 null") String excerpt,
        @Schema(
                        nullable = true,
                        description = "원문 발행 시각. 피드에 없으면 null",
                        example = "2026-12-21T09:00:00+09:00")
                OffsetDateTime publishedAt,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "연결된 공개 개념 카드 (0~3개)")
                List<NewsConceptResponse> concepts,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "내 분석 개념과 겹치는 글인지 (겹치면 목록 위쪽)",
                        example = "true")
                boolean related) {}
