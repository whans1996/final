package com.vibenote.coverletter;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 자소서 검증 요청 (WP-9 AC1·AC6·AC30). 값 검증은 권한 판단(404) 뒤에 서비스가 한다 (spec 2절 판단 순서). 그래서 {@code mode}도
 * 문자열로 받아 잘못된 값을 {@code details.mode}로 알린다.
 */
@Schema(description = "자소서 검증 요청")
public record CoverLetterRequest(
        @Schema(
                        description = "CHECK(자소서를 넣음) 또는 MATERIAL(자소서 없이 쓸 거리 찾기)",
                        allowableValues = {"CHECK", "MATERIAL"},
                        example = "CHECK")
                String mode,
        @Schema(
                        nullable = true,
                        description =
                                "자소서 (CHECK만, 공백을 지운 뒤 50~3000자, 문장 40개 이하). MATERIAL이면 보내지 않는다",
                        example = "저는 게시판 프로젝트에서 댓글 기능을 맡았습니다. MyBatis 동적 SQL로 검색 조건을 조합했습니다.")
                String text,
        @Schema(
                        nullable = true,
                        description = "원문 저장 (기본 false. 끄면 확인이 끝난 뒤 원문을 지운다)",
                        example = "false")
                Boolean saveOriginal,
        @Schema(description = "외부 LLM 전송 동의. true여야 보낼 수 있다", example = "true") Boolean consent) {}
