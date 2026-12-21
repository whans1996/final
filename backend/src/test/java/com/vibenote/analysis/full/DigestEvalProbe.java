package com.vibenote.analysis.full;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 평가 러너의 파일 요약(digest) 단계 (AX-1 AC45). 앱과 같은 {@link DigestGenerator}로 인덱스의 모든 코드 파일을 묶음으로 요약하고,
 * LLM이 처음 낸 초안(검사 전)으로 코드로 재는 항목을 센다: 스키마 적합률, 이름 실존률, 근거 줄 유효율, 층 분류 일치율, 태그 목록 준수율, 추정 비율, 파일당
 * 토큰.
 *
 * <p>DB를 쓰지 않는다. 테스트 소스에 두어 {@code analysis.full}의 패키지 전용 클래스를 그대로 부른다.
 */
public final class DigestEvalProbe {

    private DigestEvalProbe() {}

    /**
     * @param index 평가 러너가 고른 인덱스 (선별 밖 파일 포함, 원문 있는 것만 요약)
     * @param batches 묶음 수 상한 ({@code Integer.MAX_VALUE}면 전부)
     */
    public static Map<String, Object> run(
            LlmClient client,
            List<AnalysisFile> index,
            String projectName,
            String stack,
            int batchSize,
            int maxFileChars,
            int batches) {
        FullRunProperties properties =
                new FullRunProperties(
                        true,
                        true,
                        false,
                        false,
                        false,
                        false,
                        batchSize,
                        maxFileChars,
                        20,
                        5,
                        8,
                        1,
                        200_000,
                        2,
                        false,
                        new FullRunProperties.Explain(false, 0, 0));
        List<String> rawContents = new ArrayList<>();
        LlmClient capturing =
                request -> {
                    LlmResponse response = client.complete(request);
                    if (request.stage() == LlmStage.DIGEST) {
                        rawContents.add(response.content());
                    }
                    return response;
                };
        DigestGenerator generator =
                new DigestGenerator(
                        new LlmCallGate(capturing, properties), new PromptTemplates(), properties);

        List<DigestTarget> targets = new ArrayList<>();
        Set<String> known = new LinkedHashSet<>();
        Set<String> paths = new LinkedHashSet<>();
        long id = 1;
        for (AnalysisFile f : index) {
            if (f.getContent() == null) {
                continue;
            }
            targets.add(new DigestTarget(id++, f.getPath(), f.getLayer(), null, f.getContent()));
            paths.add(f.getPath());
            String name = f.getPath().substring(f.getPath().lastIndexOf('/') + 1);
            known.add(name.contains(".") ? name.substring(0, name.lastIndexOf('.')) : name);
        }
        DigestGenerator.Context ctx =
                new DigestGenerator.Context(0L, null, projectName, stack, known, paths);

        Counts c = new Counts();
        int batchCount = 0;
        for (int from = 0; from < targets.size() && batchCount < batches; from += batchSize) {
            List<DigestTarget> batch =
                    targets.subList(from, Math.min(from + batchSize, targets.size()));
            batchCount++;
            c.files += batch.size();
            int before = rawContents.size();
            try {
                DigestGenerator.Result result = generator.generate(ctx, batch);
                c.tokens += result.tokens();
                for (FileDigest d : result.digests().values()) {
                    c.digested++;
                    if (!d.grounded()) {
                        c.guessed++;
                    }
                }
            } catch (RuntimeException e) {
                c.failedBatches++;
                if (c.firstError == null) {
                    c.firstError = e.getClass().getSimpleName() + ": " + e.getMessage();
                }
            }
            // 묶음의 첫 응답(검사·다시 쓰기 전 초안)으로 잰다
            if (rawContents.size() > before) {
                measure(rawContents.get(before), batch, ctx, c);
            }
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("files", c.files);
        out.put("batches", batchCount);
        out.put("failedBatches", c.failedBatches);
        out.put("firstError", c.firstError);
        out.put("schemaFitRate", rate(c.drafts, c.files));
        out.put("nameExistRate", rate(c.namesFound, c.names));
        out.put("evidenceValidRate", rate(c.evidenceValid, c.evidence));
        out.put("layerMatchRate", rate(c.layerMatch, c.layerJudged));
        out.put("tagListRate", rate(c.tagsInList, c.tags));
        out.put("guessRate", rate(c.guessed, c.digested));
        out.put("tokensPerFile", c.digested == 0 ? null : c.tokens / c.digested);
        return out;
    }

    private static void measure(
            String content, List<DigestTarget> batch, DigestGenerator.Context ctx, Counts c) {
        Map<Integer, DigestResponseParser.Draft> drafts;
        try {
            drafts = DigestResponseParser.parse(content);
        } catch (RuntimeException e) {
            return;
        }
        Set<String> tagList = new LinkedHashSet<>(DigestTags.all());
        for (int i = 0; i < batch.size(); i++) {
            DigestResponseParser.Draft d = drafts.get(i + 1);
            if (d == null) {
                continue;
            }
            DigestTarget t = batch.get(i);
            c.drafts++;
            Set<String> names =
                    GroundingChecker.names(d.symbols(), d.role(), d.summary(), d.verifies());
            c.names += names.size();
            c.namesFound +=
                    names.size()
                            - GroundingChecker.missing(names, t.content(), ctx.knownNames()).size();
            List<String> lines = t.content().lines().toList();
            for (Evidence e : d.evidence()) {
                c.evidence++;
                if (GroundingChecker.validEvidence(lines, e.startLine(), e.endLine(), e.symbol())) {
                    c.evidenceValid++;
                }
            }
            for (String tag : d.tags()) {
                c.tags++;
                if (tagList.contains(tag)) {
                    c.tagsInList++;
                }
            }
            if (t.layer() != null && d.layerGuess() != null) {
                c.layerJudged++;
                if (t.layer()
                        .toLowerCase(Locale.ROOT)
                        .equals(d.layerGuess().toLowerCase(Locale.ROOT))) {
                    c.layerMatch++;
                }
            }
        }
    }

    private static Double rate(long hit, long total) {
        return total == 0 ? null : Math.round(hit * 1000.0 / total) / 1000.0;
    }

    private static final class Counts {
        long files;
        long drafts;
        long names;
        long namesFound;
        long evidence;
        long evidenceValid;
        long tags;
        long tagsInList;
        long layerJudged;
        long layerMatch;
        long digested;
        long guessed;
        long tokens;
        long failedBatches;
        String firstError;
    }
}
