package com.vibenote.quiz;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.quiz.dto.QuestionHiddenRequest;
import com.vibenote.quiz.dto.QuizAttemptDetailResponse;
import com.vibenote.quiz.dto.QuizAttemptRequest;
import com.vibenote.quiz.dto.QuizAttemptResponse;
import com.vibenote.quiz.dto.QuizAttemptSummaryResponse;
import com.vibenote.quiz.dto.QuizMoreRequest;
import com.vibenote.quiz.dto.QuizRegenerationResponse;
import com.vibenote.quiz.dto.QuizResponse;
import com.vibenote.quiz.dto.WrongNoteResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 코드 이해 퀴즈 (docs/specs/F-14-code-quiz.md 3절)와 재생성 (L-1a), 풀이 기록·오답 노트 (L-1b). 로그인 필요. */
@Tag(name = "퀴즈", description = "분석한 코드로 만든 객관식 퀴즈 조회, 다시 만들기, 풀이 제출·채점, 풀이 기록, 오답 노트")
@RestController
@RequestMapping("/api")
public class QuizController {

    private final QuizService quizService;
    private final QuizRegenerationService quizRegenerationService;
    private final WrongNoteService wrongNoteService;

    public QuizController(
            QuizService quizService,
            QuizRegenerationService quizRegenerationService,
            WrongNoteService wrongNoteService) {
        this.quizService = quizService;
        this.quizRegenerationService = quizRegenerationService;
        this.wrongNoteService = wrongNoteService;
    }

    @Operation(
            summary = "분석의 퀴즈 조회",
            description =
                    "문항(정답·해설·개념 제외)과 요청자의 가장 최근 풀이 요약. 분석 주인과 그 분석을 공유받은 팀 멤버(F-20b)가"
                            + " 볼 수 있다. LLM을 부르지 않는다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description =
                    "없는·삭제된 분석, 내 분석도 내가 멤버인 팀에 공유된 분석도 아님 (ANALYSIS_404), 퀴즈가 없음" + " (QUIZ_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/analyses/{id:\\d+}/quiz")
    public QuizResponse getQuiz(@AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return quizService.getQuiz(user.id(), id);
    }

    @Operation(
            summary = "퀴즈 문항 숨기기·다시 보이기",
            description =
                    "내 분석 퀴즈의 문항을 숨기거나 다시 보인다. 숨긴 문항은 모든 사람의 퀴즈 조회·채점·오답 노트·학습함 판정에서 빠지고 지난"
                            + " 풀이 기록에는 남는다. 응답은 바뀐 퀴즈다 (WP-7 AC19).")
    @ApiResponse(responseCode = "200", description = "바뀐 퀴즈")
    @ApiResponse(
            responseCode = "400",
            description = "hidden 없음 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "내 분석이 아님 (ANALYSIS_404), 퀴즈나 그 퀴즈의 문항이 없음 (QUIZ_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description =
                    "보이는 문항이 하나뿐인데 숨기려 함 (QUIZ_409, details.hidden), 신고 인정으로 무효가 된 문항을 다시 보이게 함"
                            + " (QUIZ_004, UC-2)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PatchMapping("/analyses/{id:\\d+}/quiz/questions/{questionId:\\d+}")
    public QuizResponse setQuestionHidden(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @PathVariable long questionId,
            @Valid @RequestBody QuestionHiddenRequest request) {
        return quizService.setQuestionHidden(user.id(), id, questionId, request.hidden());
    }

    @Operation(
            summary = "퀴즈 다시 만들기·문항 더 만들기",
            description =
                    "생성에 실패한(quizStatus = FAILED) 내 완료 분석의 퀴즈를 같은 입력으로 다시 만든다. 퀴즈가 READY면 지금 문항과"
                        + " 겹치지 않는 문항 count개(3~10, 기본 5)를 difficulty(EASY·NORMAL·HARD, 기본 NORMAL)로"
                        + " 덧붙인다 (지금 풀이·오답 기록은 그대로, 실패해도 READY, WP-7 AC20). 바로 202를 주고 생성은 백그라운드에서"
                        + " 하며, 결과는 /api/analyses/{id}/status의 quizStatus로 확인한다. 둘 다 분석당 3회까지이고"
                        + " 실패해도 횟수는 돌아오지 않는다.")
    @ApiResponse(responseCode = "202", description = "접수됨 (quizStatus = GENERATING)")
    @ApiResponse(
            responseCode = "400",
            description = "count가 3~10 밖이거나 difficulty가 목록 밖 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는·삭제된 분석, 남의 분석(팀 공유 멤버 포함) (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description =
                    "분석이 DONE이 아니거나 만드는 중이거나 퀴즈 상태가 맞지 않음, 덧붙이면 문항이 30개를 넘음 (QUIZ_409,"
                            + " details.count)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "재생성 횟수를 다 씀 (QUIZ_429)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/analyses/{id:\\d+}/quiz")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public QuizRegenerationResponse regenerate(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @Valid @RequestBody(required = false) QuizMoreRequest more) {
        return quizRegenerationService.request(
                user.id(), id, more == null ? new QuizMoreRequest(null, null) : more);
    }

    @Operation(
            summary = "퀴즈 풀이 제출·채점",
            description =
                    "문항마다 한 번씩 답하면 채점해 저장하고, 틀린 문항의 공개 개념을 내일 복습 계획에 넣는다."
                            + " 같은 퀴즈를 여러 번 풀 수 있다. 분석 주인과 그 분석을 공유받은 팀 멤버(F-20b)가 낼 수 있고,"
                            + " 풀이·복습 계획은 요청자의 것이다.")
    @ApiResponse(responseCode = "201", description = "채점 성공")
    @ApiResponse(
            responseCode = "400",
            description = "answers 검증 실패 (COMMON_400), 문항마다 한 번씩 답하지 않음 (QUIZ_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 퀴즈, 삭제된 분석의 퀴즈, 내 분석도 내가 멤버인 팀에 공유된 분석도 아닌 퀴즈 (QUIZ_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/quizzes/{quizId:\\d+}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public QuizAttemptResponse submit(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long quizId,
            @Valid @RequestBody QuizAttemptRequest request) {
        return quizService.submit(user.id(), quizId, request);
    }

    @Operation(
            summary = "내 풀이 기록 목록",
            description =
                    "그 퀴즈의 요청자 풀이만 최신순(createdAt 내림차순, 같으면 id 내림차순)으로 최근 20개. 없으면 []. 분석 주인과 그"
                            + " 분석을 공유받은 팀 멤버가 자기 풀이를 볼 수 있다 (L-1b).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 퀴즈, 삭제된 분석의 퀴즈, 내 분석도 내가 멤버인 팀에 공유된 분석도 아닌 퀴즈 (QUIZ_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/quizzes/{quizId:\\d+}/attempts")
    public List<QuizAttemptSummaryResponse> getAttempts(
            @AuthenticationPrincipal AuthUser user, @PathVariable long quizId) {
        return quizService.getAttempts(user.id(), quizId);
    }

    @Operation(
            summary = "내 풀이 상세",
            description = "지난 풀이 하나의 문항별 내 답·정답·해설·관련 공개 카드. 선택지·위치는 저장된 순서 기준이다 (L-1b).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "퀴즈가 없거나 열 수 없음 (QUIZ_404), 풀이가 남의 것·다른 퀴즈의 것이거나 없음" + " (QUIZ_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/quizzes/{quizId:\\d+}/attempts/{attemptId:\\d+}")
    public QuizAttemptDetailResponse getAttempt(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long quizId,
            @PathVariable long attemptId) {
        return quizService.getAttempt(user.id(), quizId, attemptId);
    }

    @Operation(
            summary = "내 오답 노트",
            description =
                    "지금 열 수 있는 분석(내 미삭제 분석·내가 멤버인 팀에 공유된 미삭제 분석)에서 내 마지막 답이 틀린 문항을 개념별로"
                            + " 묶는다. 최근에 답한 200개까지 담고 totalCount는 전체 수다 (L-1b).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/users/me/wrong-notes")
    public WrongNoteResponse getWrongNotes(@AuthenticationPrincipal AuthUser user) {
        return wrongNoteService.getWrongNotes(user.id());
    }
}
