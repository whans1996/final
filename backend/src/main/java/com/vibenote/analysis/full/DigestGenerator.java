package com.vibenote.analysis.full;

import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * 파일 묶음 하나의 요약 (AX-1 AC8~AC12). 묶음을 한 번에 보내고, 요약 속 이름이 코드에 없는 파일만 단독으로 한 번 다시 보낸다. 그래도 없는 이름이 있으면
 * {@code grounded=false}로 두고 그 이름은 symbols에서 뺀다. 트랜잭션 밖에서 부른다.
 */
@Component
class DigestGenerator {

    /** 묶음 결과. digests에 없는 대상은 요약하지 못한 것이다 (AC5 failed). */
    /**
     * @param retryError 이름 실존 검사 재시도가 실패한 예외 중 첫 것(없으면 null). 첫 초안은 남기지만 호출자가 예산 소진인지 보고 실행을 멈추게 한다
     *     (AC17, Codex 리뷰)
     */
    record Result(Map<Long, FileDigest> digests, long tokens, RuntimeException retryError) {}

    /**
     * 프로젝트 공통 입력.
     *
     * @param knownNames 인덱스의 파일 이름(확장자 뺀 것). 다른 파일의 클래스 이름을 요약에 써도 실존으로 본다
     * @param paths 인덱스 경로 (테스트 대상 고르기·검사)
     */
    record Context(
            long analysisId,
            Long userId,
            String projectName,
            String stack,
            Set<String> knownNames,
            Set<String> paths) {}

    private final LlmCallGate gate;
    private final PromptTemplates templates;
    private final FullRunProperties properties;

    DigestGenerator(LlmCallGate gate, PromptTemplates templates, FullRunProperties properties) {
        this.gate = gate;
        this.templates = templates;
        this.properties = properties;
    }

    /** 묶음 호출이 실패하면 예외를 그대로 던진다 (호출자가 묶음 전체를 실패로 센다). */
    Result generate(Context ctx, List<DigestTarget> batch) {
        LlmResponse response = call(ctx, batch);
        long tokens = response.inputTokens() + response.outputTokens();
        Map<Integer, DigestResponseParser.Draft> drafts =
                DigestResponseParser.parse(response.content());
        Map<Long, FileDigest> out = new LinkedHashMap<>();
        RuntimeException retryError = null;
        for (int i = 0; i < batch.size(); i++) {
            DigestTarget target = batch.get(i);
            DigestResponseParser.Draft draft = drafts.get(i + 1);
            if (draft == null) {
                continue;
            }
            List<String> missing = missing(ctx, target, draft);
            if (!missing.isEmpty() && retryError == null) {
                // AC10: 그 파일만 한 번 다시. 재시도가 한 번 실패하면(예산 소진 등) 같은 묶음의 나머지는 다시 부르지 않는다
                try {
                    LlmResponse retry = call(ctx, List.of(target));
                    tokens += retry.inputTokens() + retry.outputTokens();
                    DigestResponseParser.Draft second =
                            DigestResponseParser.parse(retry.content()).get(1);
                    if (second != null) {
                        draft = second;
                        missing = missing(ctx, target, draft);
                        response = retry;
                    }
                } catch (RuntimeException e) {
                    // 다시 쓰기에 실패하면 첫 초안을 추정으로 남기고, 예외는 호출자에게 알린다
                    retryError = e;
                }
            }
            out.put(target.fileId(), digest(ctx, target, draft, missing, response));
        }
        return new Result(out, tokens, retryError);
    }

    private LlmResponse call(Context ctx, List<DigestTarget> batch) {
        String prompt =
                templates.render(
                        LlmStage.DIGEST,
                        Map.of(
                                "projectName",
                                ExplainPrompts.escapeDelimiters(nonNull(ctx.projectName())),
                                "stack",
                                ExplainPrompts.stack(ctx.stack()),
                                "tags",
                                String.join(", ", DigestTags.all()),
                                "fileList",
                                DigestPrompts.fileList(new ArrayList<>(ctx.paths())),
                                "files",
                                DigestPrompts.files(batch, properties.maxFileChars())));
        return gate.call(
                new LlmRequest(LlmStage.DIGEST, null, prompt, ctx.userId(), ctx.analysisId()));
    }

    private static List<String> missing(
            Context ctx, DigestTarget target, DigestResponseParser.Draft draft) {
        Set<String> names =
                GroundingChecker.names(
                        draft.symbols(), draft.role(), draft.summary(), draft.verifies());
        return GroundingChecker.missing(names, target.content(), ctx.knownNames());
    }

    private static FileDigest digest(
            Context ctx,
            DigestTarget target,
            DigestResponseParser.Draft draft,
            List<String> missing,
            LlmResponse response) {
        List<String> lines =
                target.content() == null ? List.of() : target.content().lines().toList();
        List<String> symbols = new ArrayList<>();
        for (String s : draft.symbols()) {
            if (!missing.contains(s) && !symbols.contains(s)) {
                symbols.add(s);
            }
        }
        List<Evidence> evidence = new ArrayList<>();
        for (Evidence e : draft.evidence()) {
            if (evidence.size() < 3
                    && GroundingChecker.validEvidence(
                            lines, e.startLine(), e.endLine(), e.symbol())) {
                evidence.add(e);
            }
        }
        FileKind kind = target.kind();
        DigestExtra extra =
                new DigestExtra(
                        kind == FileKind.TEST ? draft.verifies() : null,
                        kind == FileKind.TEST
                                ? draft.targets().stream()
                                        .filter(ctx.paths()::contains)
                                        .filter(p -> !p.equals(target.path()))
                                        .distinct()
                                        .limit(5)
                                        .toList()
                                : List.of(),
                        kind == FileKind.MIGRATION ? schemaChange(draft, target) : null,
                        draft.layerGuess());
        return new FileDigest(
                target.contentHash(),
                DigestPrompts.PROMPT_VERSION,
                response.model(),
                kind,
                draft.role(),
                draft.summary(),
                DigestTags.filter(draft.tags()),
                symbols,
                evidence,
                extra,
                missing.isEmpty(),
                response.inputTokens(),
                response.outputTokens());
    }

    /** AC27: SQL에 실제로 있는 테이블·열 이름만 남긴다. */
    private static List<String> schemaChange(
            DigestResponseParser.Draft draft, DigestTarget target) {
        if (draft.schemaChange() == null) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (String item : draft.schemaChange()) {
            String[] parts = item.replace("`", "").split("\\.");
            boolean exists = parts.length <= 2;
            for (String p : parts) {
                exists &= GroundingChecker.occurs(p.strip(), target.content());
            }
            if (exists && !out.contains(item)) {
                out.add(item.replace("`", ""));
            }
        }
        return out;
    }

    private static String nonNull(String s) {
        return s == null ? "" : s;
    }
}
