package com.vibenote.coverletter;

import com.vibenote.interview.InterviewEvidence;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 자소서 검증 결과 (WP-9 3절 {@code GET /api/cover-letters/{id}}). 원문을 저장하지 않았으면 {@code originalText}와 문장마다
 * {@code text}가 {@code null}이고 {@code claim}만 있다. 본인만 받는다 (R5).
 */
@Schema(description = "자소서 검증 결과")
public record CoverLetterResponse(
        @Schema(description = "검증 ID", example = "31") long id,
        @Schema(description = "분석 ID", example = "12") long analysisId,
        @Schema(description = "종류", example = "CHECK") CoverLetterMode mode,
        @Schema(description = "처리 상태", example = "DONE") CoverLetterStatus status,
        @Schema(nullable = true, description = "FAILED일 때 화면에 보일 문구", example = "null")
                String errorMessage,
        @Schema(description = "원문을 저장했는지", example = "false") boolean originalSaved,
        @Schema(nullable = true, description = "저장한 원문 (저장 안 했거나 지웠으면 null)") String originalText,
        @Schema(description = "판정에 쓴 담당 폴더 (개인 프로젝트·담당이 유효하지 않으면 빈 배열)") List<String> ownedPaths,
        @Schema(description = "문장별 판정 (CHECK DONE만, 그 밖에는 빈 배열)") List<SentenceView> sentences,
        @Schema(description = "예상 면접 질문 3~5개 (L2)") List<CoverLetterResult.Question> questions,
        @Schema(description = "자소서에 없는 강점 0~3개 (L4)") List<StrengthView> missingStrengths,
        @Schema(nullable = true, description = "희망 직무와 맞춰 보기 (L6). 희망 직무가 없거나 MATERIAL이면 null")
                JobMatch jobMatch,
        @Schema(description = "쓸 거리 (L7 MATERIAL만)") List<MaterialView> materials,
        @Schema(description = "소재별 빈칸 질문 (L7)") List<CoverLetterResult.Blank> blanks,
        @Schema(description = "STAR 뼈대 (L7). action·result는 늘 null") List<StarView> star,
        @Schema(description = "요청 시각", example = "2026-12-08T10:12:00+09:00")
                OffsetDateTime requestedAt,
        @Schema(nullable = true, description = "끝난 시각", example = "2026-12-08T10:12:40+09:00")
                OffsetDateTime completedAt,
        @Schema(
                        nullable = true,
                        description =
                                "이 자소서로 면접 질문 만들기 상태 (FR-1f AC67). 만든 적 없으면 null, FAILED면 다시 요청할 수"
                                        + " 있다. DONE이면 그 분석의 면접 목록에 coverLetterId가 이 검증인 질문이 있다",
                        example = "DONE")
                CoverLetterQuestionStatus questionStatus) {

    @Schema(description = "관련 개념 카드 (지금 숨김이 아닌 카드만)")
    public record ConceptRef(
            @Schema(description = "카드 ID", example = "7") long id,
            @Schema(description = "카드 이름", example = "트랜잭션") String name) {}

    @Schema(description = "문장 하나의 판정")
    public record SentenceView(
            @Schema(description = "문장 번호 (1부터)", example = "1") int no,
            @Schema(nullable = true, description = "나눈 문장 원문 (원문을 저장했을 때만)") String text,
            @Schema(description = "AI가 줄인 주장 요약 (40자 이내)", example = "게시판 댓글 기능 담당") String claim,
            @Schema(description = "라벨", example = "PARTIAL") CoverLetterLabel label,
            @Schema(description = "근거 코드 0~3곳") List<InterviewEvidence> evidence,
            @Schema(description = "관련 카드 0~3개") List<ConceptRef> concepts,
            @Schema(nullable = true, description = "과장 경고 (L3)")
                    CoverLetterResult.Warning warning) {}

    @Schema(description = "자소서에 없는 강점")
    public record StrengthView(
            @Schema(description = "제목", example = "댓글 삭제 권한 검사") String title,
            @Schema(description = "설명", example = "작성자만 지울 수 있게 서비스에서 확인합니다.") String detail,
            @Schema(description = "근거 코드") List<InterviewEvidence> evidence,
            @Schema(description = "관련 카드") List<ConceptRef> concepts) {}

    @Schema(description = "쓸 거리 (L7)")
    public record MaterialView(
            @Schema(description = "소재 번호", example = "1") int no,
            @Schema(description = "제목", example = "댓글 작성자 확인") String title,
            @Schema(description = "설명") String detail,
            @Schema(description = "근거 코드") List<InterviewEvidence> evidence,
            @Schema(description = "관련 카드") List<ConceptRef> concepts) {}

    @Schema(description = "STAR 뼈대. 행동·결과는 직접 쓴다")
    public record StarView(
            @Schema(description = "소재 번호", example = "1") int materialNo,
            @Schema(description = "상황 (S)") String situation,
            @Schema(description = "과제 (T)") String task,
            @Schema(nullable = true, description = "행동 (A). 늘 null") String action,
            @Schema(nullable = true, description = "결과 (R). 늘 null") String result) {}

    @Schema(description = "희망 직무와 맞춰 보기 (L6)")
    public record JobMatch(
            @Schema(description = "희망 직무") Job job,
            @Schema(description = "자소서에 나온 파일") List<Mentioned> mentioned,
            @Schema(description = "자소서에 안 나온 직무 관련 파일 (최대 5개)") List<NotMentioned> notMentioned) {

        @Schema(description = "직무")
        public record Job(
                @Schema(description = "코드", example = "APP_SW") String code,
                @Schema(description = "이름", example = "응용SW 개발자") String name) {}

        @Schema(description = "자소서에 나온 파일")
        public record Mentioned(
                @Schema(description = "파일 경로") String path,
                @Schema(description = "그 파일이 근거인 문장 번호") List<Integer> sentenceNos) {}

        @Schema(description = "자소서에 안 나온 파일")
        public record NotMentioned(
                @Schema(description = "파일 경로") String path,
                @Schema(description = "관련 카드") List<ConceptRef> concepts) {}
    }
}
