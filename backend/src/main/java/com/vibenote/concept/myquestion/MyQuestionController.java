package com.vibenote.concept.myquestion;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.concept.dto.MyQuestionItem;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 카드의 내 문항 (WP-7 AC13, I5). 본인만 보고 고친다. */
@Tag(name = "개념 카드")
@RestController
@RequestMapping("/api/concepts/{id:\\d+}/my-questions")
public class MyQuestionController {

    private final MyQuestionService service;

    public MyQuestionController(MyQuestionService service) {
        this.service = service;
    }

    @Operation(summary = "내 문항 목록", description = "그 카드에 내가 만든 문항 (만든 순, 정답 포함).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없거나 공개되지 않은 카드 (CONCEPT_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping
    public MyQuestionListResponse listMyQuestions(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return service.list(user.id(), id);
    }

    @Operation(summary = "내 문항 만들기", description = "OX(선지 2)·MCQ(선지 4), 질문 5~300자, 카드마다 20개.")
    @ApiResponse(responseCode = "201", description = "만듦")
    @ApiResponse(
            responseCode = "400",
            description = "유형·선지 수·정답 위치·질문 길이 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없거나 공개되지 않은 카드 (CONCEPT_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "그 카드의 내 문항이 20개 (CONCEPT_005)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MyQuestionItem createMyQuestion(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @Valid @RequestBody MyQuestionRequest request) {
        return service.create(user.id(), id, request);
    }

    @Operation(summary = "내 문항 고치기")
    @ApiResponse(responseCode = "200", description = "고침")
    @ApiResponse(
            responseCode = "400",
            description = "유형·선지 수·정답 위치·질문 길이 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "내 문항이 아님, 남의 문항·다른 카드 (QUIZ_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping("/{qid:\\d+}")
    public MyQuestionItem updateMyQuestion(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @PathVariable long qid,
            @Valid @RequestBody MyQuestionRequest request) {
        return service.update(user.id(), id, qid, request);
    }

    @Operation(summary = "내 문항 지우기")
    @ApiResponse(responseCode = "204", description = "지움")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "내 문항이 아님 (QUIZ_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/{qid:\\d+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMyQuestion(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id, @PathVariable long qid) {
        service.delete(user.id(), id, qid);
    }
}
