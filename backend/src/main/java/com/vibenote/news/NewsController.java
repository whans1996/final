package com.vibenote.news;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.news.dto.NewsItemResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "뉴스", description = "개발 뉴스 (Hacker News·기업 기술블로그 제목·링크) 와 개념 카드 연결 (FR-1f)")
@RestController
@RequestMapping("/api/news")
public class NewsController {

    private final NewsService newsService;

    public NewsController(NewsService newsService) {
        this.newsService = newsService;
    }

    @Operation(
            summary = "개발 뉴스 목록",
            description =
                    "3시간마다 모은 Hacker News·기업 기술블로그 글의 제목·원문 링크·발췌(200자)를 준다. 최신 100개 안에서 내 분석"
                            + " 개념과 겹치는 글(related=true)이 위, 그 안에서는 최신순. 글마다 연결된 공개 개념 카드가 있다"
                            + " (FR-1f AC75). 본문은 저장하지 않고 원문으로 보낸다.")
    @ApiResponse(responseCode = "200", description = "조회 성공 (모은 글이 없으면 빈 배열)")
    @ApiResponse(
            responseCode = "400",
            description = "limit이 1~50 밖 (COMMON_400, details.limit)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping
    public List<NewsItemResponse> list(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(description = "가져올 글 수 (1~50, 기본 20)", example = "20")
                    @RequestParam(required = false)
                    Integer limit) {
        return newsService.list(user.id(), limit);
    }
}
