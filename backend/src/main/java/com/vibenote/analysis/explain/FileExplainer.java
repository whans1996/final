package com.vibenote.analysis.explain;

import static com.vibenote.analysis.explain.LlmJsonCall.cut;
import static com.vibenote.analysis.explain.LlmJsonCall.text;

import com.vibenote.analysis.domain.Analysis;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * 파일 묶음(최대 `batch-size`개, 기본 5) 하나를 LLM 1회로 설명한다 (F-06 AC2~AC6). 묶음이 실패해도 분석은 계속되므로 예외 대신 빈 결과를
 * 돌려준다.
 *
 * <p>{@code @Transactional} 안에서 부르지 않는다 ({@link LlmClient} 주석).
 */
@Component
public class FileExplainer {

    private static final Logger log = LoggerFactory.getLogger(FileExplainer.class);
    static final int MAX_ROLE = 100;
    static final int MAX_EXPLANATION = 1500;
    static final int MAX_WHY_THIS_WAY = 500;
    static final int MAX_MISCONCEPTION = 300;

    private final LlmClient llm;
    private final PromptTemplates templates;
    private final ExplainProperties properties;

    public FileExplainer(LlmClient llm, PromptTemplates templates, ExplainProperties properties) {
        this.llm = llm;
        this.templates = templates;
        this.properties = properties;
    }

    /**
     * @return 응답에 있던 파일의 역할·설명 (응답에 없는 파일은 빠진다). 두 번 다 형식이 틀리거나 LLM이 응답하지 못하면 빈 목록
     */
    public List<FileExplanation> explain(
            Analysis analysis,
            String overviewSummary,
            AnalysisOverview.Metaphor metaphor,
            List<AnalysisFile> batch) {
        return explain(analysis, analysis.getLevel(), overviewSummary, metaphor, batch);
    }

    /**
     * 분석의 원래 수준이 아닌 {@code level}로 설명한다 (WP-6 AC3 수준 전환).
     *
     * @param metaphor 입문 개요의 비유 (WP-6 AC16). 입문 템플릿만 쓴다. 없으면 null
     */
    public List<FileExplanation> explain(
            Analysis analysis,
            Level level,
            String overviewSummary,
            AnalysisOverview.Metaphor metaphor,
            List<AnalysisFile> batch) {
        String prompt =
                templates.render(
                        LlmStage.FILE,
                        level,
                        Map.of(
                                "stack",
                                ExplainPrompts.stack(analysis.getStackSummary()),
                                "projectName",
                                ExplainPrompts.escapeDelimiters(analysis.getProjectName()),
                                "overviewSummary",
                                ExplainPrompts.escapeDelimiters(overviewSummary),
                                "projectMetaphor",
                                ExplainPrompts.metaphor(metaphor),
                                "files",
                                ExplainPrompts.files(batch, properties.maxFileChars()),
                                "userFocus",
                                ExplainPrompts.userFocus(analysis.getFocus())));
        LlmRequest request =
                new LlmRequest(
                        LlmStage.FILE, level, prompt, analysis.getUserId(), analysis.getId());
        try {
            return LlmJsonCall.call(llm, request, root -> parse(root, batch))
                    .orElseGet(
                            () -> {
                                log.warn("분석 {} 파일 묶음: 형식 오류로 건너뜀", analysis.getId());
                                return List.of();
                            });
        } catch (BusinessException e) {
            log.warn("분석 {} 파일 묶음: LLM 실패로 건너뜀 ({})", analysis.getId(), e.getErrorCode());
            return List.of();
        }
    }

    /**
     * 응답 검증·정리. 평가 러너(E-1)도 재시도 끝의 빈 결과가 형식 오류인지 정상 빈 목록인지 가리려고 마지막 응답을 이 메서드로 다시 읽는다 (#221).
     *
     * @throws InvalidResponseException 형식이 틀림
     */
    public static List<FileExplanation> parse(JsonNode root, List<AnalysisFile> batch) {
        JsonNode files = root.get("files");
        if (!root.isObject() || files == null || !files.isArray()) {
            throw new InvalidResponseException("files가 배열이 아님");
        }
        List<FileExplanation> result = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        for (JsonNode item : files) {
            JsonNode no = item.get("no");
            if (!item.isObject() || no == null || !no.isIntegralNumber()) {
                throw new InvalidResponseException("files[].no가 정수가 아님");
            }
            int n = no.asInt();
            // 버릴 항목(범위 밖·중복 no)의 필드 오류로 묶음 전체를 다시 요청하지 않도록 먼저 거른다 (AC4)
            if (n < 1 || n > batch.size() || !seen.add(n)) {
                continue;
            }
            String role = text(item, "role");
            String explanation = text(item, "explanation");
            // 빈 설명을 저장하면 화면은 "설명을 만들지 못했습니다"인데 explainedFileCount에는 세어진다. NULL로 남긴다
            if (explanation.isBlank()) {
                continue;
            }
            result.add(
                    new FileExplanation(
                            batch.get(n - 1).getId(),
                            role.isBlank() ? null : cut(role, MAX_ROLE),
                            cut(explanation, MAX_EXPLANATION),
                            learningField(item, "whyThisWay", MAX_WHY_THIS_WAY),
                            learningField(item, "commonMisconception", MAX_MISCONCEPTION)));
        }
        return result;
    }

    /**
     * 선택 학습 필드 (F-27b AC3). 문자열이 아니거나(키 없음·null·숫자·배열) 공백뿐이거나 모델이 글자로 쓴 "null"이면 null (화면에 null이
     * 보이지 않게, UX-17). 이 필드 때문에 묶음을 다시 요청하지 않는다.
     */
    private static String learningField(JsonNode item, String field, int max) {
        JsonNode value = item.get(field);
        if (value == null || !value.isString()) {
            return null;
        }
        String stripped = value.asString().strip();
        return stripped.isEmpty() || stripped.equalsIgnoreCase("null") ? null : cut(stripped, max);
    }
}
