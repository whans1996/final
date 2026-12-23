package com.vibenote.analysis.selfexplain;

import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.analysis.full.ConfigValueStripper;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.selfexplain.SelfExplanationSaveService;
import com.vibenote.concept.selfexplain.SelfExplanationStatus;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * PENDING 파일 단위 설명 하나를 처리한다: 파일 원문(줄 번호)·간단 해설 요약·근거 칩·내 글로 프롬프트 → LLM 1회(형식 오류면 1회 더) → 검증·저장
 * (AX-1 AC35). 실패하면 FAILED로 두고 하루 한도에 세지 않는다. 로그에 내 글을 남기지 않는다.
 *
 * <p>{@code @Transactional} 안에서 부르지 않는다. 짧은 작업 실행기 스레드에서 돈다.
 */
@Component
public class FileSelfExplanationGenerator {

    /** 프롬프트에 넣는 원문 상한 (글자). 넘으면 뒤를 자르고 그 사실을 적는다. */
    static final int MAX_CODE_CHARS = 12_000;

    private static final Logger log = LoggerFactory.getLogger(FileSelfExplanationGenerator.class);

    private final FileSelfExplanationMapper mapper;
    private final SelfExplanationSaveService saveService;
    private final LlmClient llm;
    private final PromptTemplates templates;
    private final java.time.Clock clock;

    public FileSelfExplanationGenerator(
            FileSelfExplanationMapper mapper,
            SelfExplanationSaveService saveService,
            LlmClient llm,
            PromptTemplates templates,
            java.time.Clock clock) {
        this.mapper = mapper;
        this.saveService = saveService;
        this.llm = llm;
        this.templates = templates;
        this.clock = clock;
    }

    public void generate(long id) {
        try {
            Optional<FileSelfExplanation> pending =
                    mapper.findById(id)
                            .filter(e -> e.getStatus() == SelfExplanationStatus.PENDING)
                            .filter(e -> e.getText() != null);
            Optional<FileSelfExplanationMapper.FileContext> context = mapper.findContext(id);
            if (pending.isEmpty() || context.isEmpty()) {
                return;
            }
            Optional<FileSelfExplanationResult> result = call(pending.get(), context.get());
            if (result.isPresent()) {
                mapper.complete(
                        id,
                        result.get(),
                        java.time.LocalDateTime.now(clock)
                                .truncatedTo(java.time.temporal.ChronoUnit.SECONDS));
            } else {
                log.warn("파일 설명 첨삭 {}: 형식 오류가 두 번 나 FAILED", id);
                markFailed(id, ErrorCode.LLM_502);
            }
        } catch (BusinessException e) {
            log.warn("파일 설명 첨삭 {}: 실패로 FAILED ({})", id, e.getErrorCode());
            markFailed(id, e.getErrorCode());
        } catch (RuntimeException e) {
            log.error("파일 설명 첨삭 {}: 예기치 못한 오류로 FAILED ({})", id, e.getClass().getName());
            markFailed(id, ErrorCode.ANALYSIS_500);
        } catch (Error e) {
            log.error("파일 설명 첨삭 {}: 치명적 오류로 FAILED", id);
            markFailed(id, ErrorCode.ANALYSIS_500);
            throw e;
        }
    }

    private void markFailed(long id, ErrorCode code) {
        try {
            saveService.markFailed(id, code);
        } catch (RuntimeException e) {
            log.error("파일 설명 첨삭 {}: FAILED 기록 실패 ({})", id, code);
        }
    }

    private Optional<FileSelfExplanationResult> call(
            FileSelfExplanation explanation, FileSelfExplanationMapper.FileContext file) {
        // AC7과 같게 설정 파일은 값을 지운 본문을 보낸다 (지운 줄도 빈 줄로 남아 줄 번호는 그대로, PR 리뷰)
        String content =
                file.content() == null
                        ? ""
                        : ConfigValueStripper.strip(file.path(), file.content());
        int lineCount = FileSelfExplanationService.lineCount(content);
        String cited =
                explanation.getCitedLines() == null || explanation.getCitedLines().length == 0
                        ? "(없음)"
                        : Stream.of(explanation.getCitedLines())
                                .map(r -> "- " + r.startLine() + "~" + r.endLine() + "줄")
                                .collect(Collectors.joining("\n"));
        String prompt =
                templates.render(
                        LlmStage.FILE_SELF_EXPLAIN,
                        Map.of(
                                "projectName",
                                ExplainPrompts.escapeDelimiters(nullToEmpty(file.projectName())),
                                "path",
                                ExplainPrompts.escapeDelimiters(file.path()),
                                "level",
                                explanation.getLevel().name(),
                                "summary",
                                file.summary() == null
                                        ? "(없음)"
                                        : ExplainPrompts.escapeDelimiters(file.summary()),
                                "code",
                                ExplainPrompts.escapeDelimiters(numbered(content)),
                                "cited",
                                cited,
                                "explanation",
                                ExplainPrompts.escapeDelimiters(explanation.getText())));
        LlmRequest request =
                new LlmRequest(
                        LlmStage.FILE_SELF_EXPLAIN,
                        explanation.getLevel(),
                        prompt,
                        explanation.getUserId(),
                        explanation.getAnalysisId());
        String text = explanation.getText();
        return LlmJsonCall.call(
                llm, request, root -> FileSelfExplanationParser.parse(root, text, lineCount));
    }

    /** 줄마다 앞에 번호(`12: `)를 붙이고, 상한을 넘으면 자른다. */
    static String numbered(String content) {
        String[] lines = content.split("\\R", -1);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (i == lines.length - 1 && lines[i].isEmpty()) {
                break;
            }
            String line = (i + 1) + ": " + lines[i] + "\n";
            if (out.length() + line.length() > MAX_CODE_CHARS) {
                out.append("// ... (이하 ").append(lines.length - i).append("줄 생략)\n");
                break;
            }
            out.append(line);
        }
        return out.toString();
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
