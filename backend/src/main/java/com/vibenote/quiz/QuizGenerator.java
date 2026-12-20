package com.vibenote.quiz;

import com.vibenote.analysis.concept.LinkedConcept;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import com.vibenote.llm.LlmUnavailableException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * 분석의 퀴즈를 LLM으로 만든다 (F-14 AC2·AC4). 형식 오류는 1회 재시도하고, 두 번 다 틀리거나 LLM이 응답하지 못하면 퀴즈 없이 계속하도록 빈 목록을
 * 돌려준다 (분석은 DONE).
 *
 * <p>만든 문항은 정답 유일 2차 점검(QUIZ_CHECK) 1회로 정답이 하나로 정해지지 않는 문항을 뺀다 (F-27b AC8~AC10). 점검이 실패하면 점검 없이 만든
 * 문항을 그대로 쓴다. 분석 파이프라인·L-1a 재생성·평가 러너가 모두 이 클래스를 거친다 (AC11).
 *
 * <p>{@code @Transactional} 안에서 부르지 않는다 ({@link LlmClient} 주석).
 */
@Component
public class QuizGenerator {

    private static final Logger log = LoggerFactory.getLogger(QuizGenerator.class);

    private final LlmClient llm;
    private final PromptTemplates templates;
    private final QuizProperties properties;

    public QuizGenerator(LlmClient llm, PromptTemplates templates, QuizProperties properties) {
        this.llm = llm;
        this.templates = templates;
        this.properties = properties;
    }

    /**
     * 점검까지 마친 문항과 점검 결과 (평가 보고서용, AC11).
     *
     * @param questions 저장할 문항 (순서 = 문항 번호). 생성이 실패했거나 점검이 모두 뺐으면 빈 목록
     * @param checkRemoved 점검으로 뺀 문항 수
     * @param checkFailed 점검 호출이 형식 오류 2회·LLM 실패로 끝나 점검 없이 돌려줬는지
     * @param failReason 문항이 없으면 그 이유, 있으면 null (#559)
     */
    public record Result(
            List<GeneratedQuestion> questions,
            int checkRemoved,
            boolean checkFailed,
            QuizFailReason failReason) {

        /** 문항이 있는 결과. */
        public Result(List<GeneratedQuestion> questions, int checkRemoved, boolean checkFailed) {
            this(
                    questions,
                    checkRemoved,
                    checkFailed,
                    questions.isEmpty() ? QuizFailReason.ALL_REJECTED : null);
        }

        static Result failed(QuizFailReason reason) {
            return new Result(List.of(), 0, false, reason);
        }
    }

    /**
     * @param concepts 분석의 연결 개념 (HIDDEN 제외, {@code concept_id} 오름차순)
     * @param files 선별 파일 전체 (id 오름차순)
     * @return 저장할 문항 (순서 = 문항 번호). 실패하면 빈 목록
     */
    public List<GeneratedQuestion> generate(
            Analysis analysis, List<LinkedConcept> concepts, List<AnalysisFile> files) {
        return generateChecked(analysis, concepts, files).questions();
    }

    /** {@link #generate}와 같고 점검 결과를 함께 돌려준다. */
    public Result generateChecked(
            Analysis analysis, List<LinkedConcept> concepts, List<AnalysisFile> files) {
        return generate(
                analysis,
                concepts,
                files,
                "",
                properties.minQuestions(),
                properties.maxQuestions(),
                false);
    }

    /**
     * 문항 더 만들기 (WP-7 AC20). 기본 프롬프트 뒤에 {@link QuizPrompts#moreSection}을 붙여 {@code count}개까지 받고 정답
     * 유일 점검을 거친다. 실패하면 빈 목록.
     */
    public List<GeneratedQuestion> generateMore(
            Analysis analysis,
            List<LinkedConcept> concepts,
            List<AnalysisFile> files,
            int count,
            QuizDifficulty difficulty,
            List<String> existingQuestions) {
        return generate(
                        analysis,
                        concepts,
                        files,
                        QuizPrompts.moreSection(count, difficulty, existingQuestions),
                        1,
                        count,
                        false)
                .questions();
    }

    /**
     * {@link #generateMore}와 같지만 문항 생성 호출의 LLM 실패·형식 오류 2회를 빈 목록 대신 예외로 올린다. 전체 파일 보강 문항(AX-1
     * AC29)이 실패를 다시 채우기 대상으로 세려고 쓴다 (#540). 점검이 모두 뺀 빈 목록과 점검 호출 실패(점검 없이 돌려줌)는 그대로다.
     *
     * @throws RuntimeException 문항 생성 호출이 실패했을 때 ({@code BusinessException(LLM_503)} 등은 그대로)
     */
    public List<GeneratedQuestion> generateMoreOrThrow(
            Analysis analysis,
            List<LinkedConcept> concepts,
            List<AnalysisFile> files,
            int count,
            QuizDifficulty difficulty,
            List<String> existingQuestions) {
        return generate(
                        analysis,
                        concepts,
                        files,
                        QuizPrompts.moreSection(count, difficulty, existingQuestions),
                        1,
                        count,
                        true)
                .questions();
    }

    /**
     * @param strict 문항 생성 호출의 LLM 실패·형식 오류 2회를 예외로 올린다 (아니면 빈 목록)
     */
    private Result generate(
            Analysis analysis,
            List<LinkedConcept> concepts,
            List<AnalysisFile> files,
            String extra,
            int min,
            int max,
            boolean strict) {
        QuizPrompts.Input input = QuizPrompts.input(concepts, files, properties);
        String projectName = ExplainPrompts.escapeDelimiters(analysis.getProjectName());
        String prompt =
                templates.render(
                                LlmStage.QUIZ,
                                analysis.getLevel(),
                                Map.of(
                                        "stack", ExplainPrompts.stack(analysis.getStackSummary()),
                                        "projectName", projectName,
                                        "concepts", input.concepts(),
                                        "misconceptions", input.misconceptions(),
                                        "files", input.files(),
                                        "perFileMax", QuizPrompts.perFileMax(input.sources(), max)))
                        + extra;
        // AU-1 AC4: 기본 퀴즈는 유효 문항이 1개라도 있으면 받고, min보다 모자란 수만 한 번 더 받아 합친다 (남은 문항을 버리지 않는다)
        boolean topUp = extra.isEmpty() && min > 1;
        int firstMin = topUp ? 1 : min;
        List<GeneratedQuestion> questions;
        try {
            questions =
                    LlmJsonCall.call(
                                    llm,
                                    request(LlmStage.QUIZ, analysis, prompt),
                                    root -> parse(analysis, input, root, firstMin, max))
                            .orElseGet(
                                    () -> {
                                        if (strict) {
                                            throw new LlmJsonCall.InvalidResponseException(
                                                    "퀴즈 생성 형식 오류 2회");
                                        }
                                        log.warn("분석 {} 퀴즈 생성: 형식 오류로 퀴즈 없이 계속", analysis.getId());
                                        return List.of();
                                    });
        } catch (BusinessException e) {
            if (strict) {
                throw e;
            }
            log.warn("분석 {} 퀴즈 생성: LLM 실패로 퀴즈 없이 계속 ({})", analysis.getId(), e.getErrorCode());
            return Result.failed(QuizFailReason.LLM_UNAVAILABLE);
        }
        if (topUp && !questions.isEmpty() && questions.size() < min) {
            questions = topUp(analysis, input, prompt, questions, min, max);
        }
        if (questions.isEmpty()) {
            // 형식 오류 2회: 규칙을 지킨 문항이 하나도 없었다 (근거 인용·보기 4개 등)
            return Result.failed(QuizFailReason.NO_VALID_QUESTIONS);
        }
        // AU-1 AC10: 카드 대표 토큰이 문항에 없으면 근거 파일의 맞는 카드로 바꾸거나 비운다
        questions = QuizConceptMatcher.rematch(questions, concepts, files);
        return check(analysis, projectName, input, questions);
    }

    /** 응답을 파싱하고 버린 이유를 규칙별로 남긴다 (AU-1 AC1). 유효 문항이 {@code min}보다 적으면 형식 오류. */
    private static List<GeneratedQuestion> parse(
            Analysis analysis, QuizPrompts.Input input, JsonNode root, int min, int max) {
        QuizResponseParser.Parsed parsed =
                QuizResponseParser.parseAll(
                        root, input.conceptIds(), input.sources(), analysis.getId(), max);
        if (!parsed.dropped().isEmpty()
                || parsed.lengthWarnings() > 0
                || parsed.longestAnswers() > 0) {
            log.info("분석 {} 퀴즈 문항 검사: {}", analysis.getId(), parsed.summary());
        }
        if (parsed.questions().size() < min) {
            throw new LlmJsonCall.InvalidResponseException(
                    "유효 문항 " + parsed.questions().size() + "개 (" + parsed.summary() + ")");
        }
        return parsed.questions();
    }

    /**
     * 모자란 수만 "문항 더 만들기" 지시로 한 번 더 받아 뒤에 붙인다 (AU-1 AC4). 이미 있는 질문과 같은 문항은 뺀다. 보충이 실패하면 있는 문항 그대로다.
     */
    private List<GeneratedQuestion> topUp(
            Analysis analysis,
            QuizPrompts.Input input,
            String basePrompt,
            List<GeneratedQuestion> questions,
            int min,
            int max) {
        int need = min - questions.size();
        List<String> asked = questions.stream().map(GeneratedQuestion::question).toList();
        String prompt = basePrompt + QuizPrompts.moreSection(need, QuizDifficulty.NORMAL, asked);
        List<GeneratedQuestion> more;
        try {
            more =
                    LlmJsonCall.call(
                                    llm,
                                    request(LlmStage.QUIZ, analysis, prompt),
                                    // 겹친 문항을 빼고도 채울 수 있게 넉넉히 읽고 아래에서 need개만 붙인다
                                    root -> parse(analysis, input, root, 1, min))
                            .orElse(List.of());
        } catch (BusinessException e) {
            log.warn(
                    "분석 {} 퀴즈 보충: LLM 실패로 {}문항으로 계속 ({})",
                    analysis.getId(),
                    questions.size(),
                    e.getErrorCode());
            return questions;
        }
        List<GeneratedQuestion> merged =
                mergeTopUp(
                        questions, more, min, QuizResponseParser.perFileCap(input.sources(), max));
        log.info(
                "분석 {} 퀴즈 보충: {}문항 + {}문항",
                analysis.getId(),
                questions.size(),
                merged.size() - questions.size());
        return merged;
    }

    /**
     * 보충 문항을 min개까지 뒤에 붙인다. 이미 있는 질문과 같은 문항은 빼고, 근거 파일별 상한은 첫 응답에서 센 수에 이어서 센다 (파서의 카운터는 호출마다 새로
     * 세므로 합칠 때 다시 본다, Codex #549).
     */
    static List<GeneratedQuestion> mergeTopUp(
            List<GeneratedQuestion> questions,
            List<GeneratedQuestion> more,
            int min,
            int perFileCap) {
        Set<String> seen = new HashSet<>();
        Map<String, Integer> perFile = new HashMap<>();
        for (GeneratedQuestion q : questions) {
            seen.add(q.question());
            if (q.evidence() != null) {
                perFile.merge(q.evidence().path(), 1, Integer::sum);
            }
        }
        List<GeneratedQuestion> merged = new ArrayList<>(questions);
        for (GeneratedQuestion q : more) {
            if (merged.size() >= min) {
                break;
            }
            if (seen.contains(q.question())) {
                continue;
            }
            if (q.evidence() != null
                    && perFile.getOrDefault(q.evidence().path(), 0) >= perFileCap) {
                continue;
            }
            seen.add(q.question());
            if (q.evidence() != null) {
                perFile.merge(q.evidence().path(), 1, Integer::sum);
            }
            merged.add(q);
        }
        return merged;
    }

    private Result check(
            Analysis analysis,
            String projectName,
            QuizPrompts.Input input,
            List<GeneratedQuestion> questions) {
        String prompt =
                templates.render(
                        LlmStage.QUIZ_CHECK,
                        Map.of(
                                "stack",
                                ExplainPrompts.stack(analysis.getStackSummary()),
                                "projectName",
                                projectName,
                                "questions",
                                QuizCheck.questions(questions),
                                "files",
                                input.files()));
        Optional<QuizCheck.Outcome> outcome;
        try {
            outcome =
                    LlmJsonCall.call(
                            llm,
                            request(LlmStage.QUIZ_CHECK, analysis, prompt),
                            root -> QuizCheck.read(root, questions));
        } catch (BusinessException e) {
            log.warn("분석 {} 퀴즈 점검: LLM 실패로 점검 없이 저장 ({})", analysis.getId(), e.getErrorCode());
            return new Result(questions, 0, true);
        } catch (LlmUnavailableException e) {
            // 폴백 없는 공급자(평가 러너)는 LLM_503 대신 이 예외를 그대로 올린다. 점검 실패는 원래 문항이다 (AC9)
            log.warn("분석 {} 퀴즈 점검: LLM 실패로 점검 없이 저장 ({})", analysis.getId(), e.getMessage());
            return new Result(questions, 0, true);
        }
        if (outcome.isEmpty()) {
            log.warn("분석 {} 퀴즈 점검: 형식 오류로 점검 없이 저장", analysis.getId());
            return new Result(questions, 0, true);
        }
        Map<Integer, String> removed = outcome.get().rejected();
        Map<Integer, QuizCheck.Rewrite> rewrites = outcome.get().rewrites();
        long longest = questions.stream().filter(QuizCheck::rewritable).count();
        if (longest > 0) {
            // #559: 정답만 길던 문항 중 오답을 다시 쓴 수 (재점검 전)
            log.info(
                    "분석 {} 퀴즈 점검: 정답이 가장 긴 문항 {}개 중 {}개의 오답을 다시 씀",
                    analysis.getId(),
                    longest,
                    rewrites.size());
        }
        if (!removed.isEmpty()) {
            log.info(
                    "분석 {} 퀴즈 점검: {}문항 중 {}문항 제외 {}",
                    analysis.getId(),
                    questions.size(),
                    removed.size(),
                    removed);
        }
        List<GeneratedQuestion> rewritten =
                rewrites.isEmpty()
                        ? questions
                        : recheck(analysis, projectName, input, questions, rewrites);
        return new Result(QuizCheck.keep(rewritten, removed.keySet()), removed.size(), false);
    }

    /**
     * 다시 쓴 오답이 정답과 같은 말이 되지 않았는지 다시 쓴 문항만 한 번 더 점검한다 (#559, promptEval에서 10개 중 1개가 정답과 같은 뜻이 됨).
     * {@code UNIQUE}가 아니거나 판정이 없으면 그 문항은 원래 보기로 돌리고, 점검 호출이 실패하면 모두 원래 보기로 돌린다. 문항은 빼지 않는다.
     */
    private List<GeneratedQuestion> recheck(
            Analysis analysis,
            String projectName,
            QuizPrompts.Input input,
            List<GeneratedQuestion> questions,
            Map<Integer, QuizCheck.Rewrite> rewrites) {
        List<Integer> numbers = rewrites.keySet().stream().sorted().toList();
        List<GeneratedQuestion> applied = QuizCheck.apply(questions, rewrites);
        List<GeneratedQuestion> subset = numbers.stream().map(n -> applied.get(n - 1)).toList();
        String prompt =
                templates.render(
                        LlmStage.QUIZ_CHECK,
                        Map.of(
                                "stack",
                                ExplainPrompts.stack(analysis.getStackSummary()),
                                "projectName",
                                projectName,
                                "questions",
                                QuizCheck.questions(subset),
                                "files",
                                input.files()));
        Optional<Map<Integer, String>> verdicts;
        try {
            verdicts =
                    LlmJsonCall.call(
                            llm,
                            request(LlmStage.QUIZ_CHECK, analysis, prompt),
                            root -> QuizCheck.rejected(root, subset.size()));
        } catch (BusinessException | LlmUnavailableException e) {
            log.warn("분석 {} 퀴즈 점검: 다시 쓴 오답 재점검 실패로 원래 보기 유지", analysis.getId());
            return questions;
        }
        if (verdicts.isEmpty()) {
            log.warn("분석 {} 퀴즈 점검: 다시 쓴 오답 재점검 형식 오류로 원래 보기 유지", analysis.getId());
            return questions;
        }
        Map<Integer, QuizCheck.Rewrite> kept = new HashMap<>();
        for (int i = 0; i < numbers.size(); i++) {
            if (!verdicts.get().containsKey(i + 1)) {
                kept.put(numbers.get(i), rewrites.get(numbers.get(i)));
            }
        }
        log.info(
                "분석 {} 퀴즈 점검: 다시 쓴 오답 {}개 중 {}개 유지 (나머지는 원래 보기) {}",
                analysis.getId(),
                rewrites.size(),
                kept.size(),
                verdicts.get());
        return QuizCheck.apply(questions, kept);
    }

    private static LlmRequest request(LlmStage stage, Analysis analysis, String prompt) {
        return new LlmRequest(
                stage, analysis.getLevel(), prompt, analysis.getUserId(), analysis.getId());
    }
}
