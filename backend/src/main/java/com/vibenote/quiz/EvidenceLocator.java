package com.vibenote.quiz;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisService.FileRef;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.quiz.dto.QuizEvidenceResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * 문항 근거 인용({@link QuizEvidence})을 그 분석의 같은 경로 파일 원문에서 찾아 파일 ID와 1-기준 줄 범위를 붙인다 (NU-3 AC1·AC2). 원문은
 * (분석, 경로) 묶음마다 한 번, 쿼리 한 번으로 읽는다.
 *
 * <p>비교 규칙은 {@link QuizEvidence#check}와 같다: 인용은 줄 앞 번호({@code 12: })를 뗀 것과 그대로인 것을 차례로 맞춰 보고, 양쪽 모두
 * 공백 연속(줄바꿈 포함)을 공백 하나로 줄여 비교한다. 원문에는 줄 번호가 없으므로 원문 쪽 번호는 떼지 않는다.
 */
@Component
public class EvidenceLocator {

    private final AnalysisService analysisService;

    public EvidenceLocator(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    /**
     * 근거를 찾을 문항 하나.
     *
     * @param analysisId 문항이 속한 분석
     * @param evidence 저장된 근거. 없으면 null
     */
    public record Target(long analysisId, QuizEvidence evidence) {}

    /** 1-기준 줄 범위 (start ≤ end). */
    /** 원문의 줄 범위 (1부터, 끝 포함). */
    public record LineRange(int start, int end) {}

    /**
     * @param viewerId 근거를 볼 회원. 이 회원이 열 수 없는 분석(퀴즈만 공유받은 팀 분석 등)의 근거는 누르면 ANALYSIS_404라 null로 둔다
     * @return {@code targets}와 같은 순서의 근거 위치. 근거가 없거나 경로가 분석 파일에 없거나 분석을 열 수 없으면 null, 인용을 원문에서 못
     *     찾으면 줄만 null
     */
    public List<QuizEvidenceResponse> locate(long viewerId, List<Target> targets) {
        Set<Long> viewable =
                analysisService.viewableIds(
                        viewerId,
                        targets.stream()
                                .filter(t -> t.evidence() != null && t.evidence().path() != null)
                                .map(Target::analysisId)
                                .toList());
        Set<FileRef> refs = new LinkedHashSet<>();
        for (Target t : targets) {
            if (t.evidence() != null
                    && t.evidence().path() != null
                    && viewable.contains(t.analysisId())) {
                refs.add(new FileRef(t.analysisId(), t.evidence().path()));
            }
        }
        Map<FileRef, AnalysisFile> files = new HashMap<>();
        if (!refs.isEmpty()) {
            // 경로 비교는 열 콜레이션(대소문자 무시)이라 경로가 글자 그대로 같은 것만, 같은 경로가 여럿이면 id가 작은 것
            for (AnalysisFile f : analysisService.findFilesByPaths(refs)) {
                FileRef key = new FileRef(f.getAnalysisId(), f.getPath());
                if (refs.contains(key)) {
                    files.putIfAbsent(key, f);
                }
            }
        }
        List<QuizEvidenceResponse> out = new ArrayList<>(targets.size());
        for (Target t : targets) {
            QuizEvidence ev = t.evidence();
            AnalysisFile file =
                    ev == null || ev.path() == null
                            ? null
                            : files.get(new FileRef(t.analysisId(), ev.path()));
            if (file == null) {
                out.add(null);
                continue;
            }
            LineRange lines = find(file.getContent(), ev.quote());
            out.add(
                    new QuizEvidenceResponse(
                            ev.path(),
                            ev.quote(),
                            file.getId(),
                            lines == null ? null : lines.start(),
                            lines == null ? null : lines.end()));
        }
        return out;
    }

    /**
     * 원문에서 인용이 처음 나오는 줄 범위. 원문·인용이 없거나 못 찾으면 null.
     *
     * <p>원문 줄마다 공백을 줄여 공백 하나로 이은 글에서 인용(공백을 줄인 것)을 찾고, 찾은 첫 글자와 끝 글자가 속한 줄을 범위로 한다. 그래서 공백만 다른 인용,
     * 여러 줄 인용, 사이에 빈 줄이 있는 인용도 원문 줄 그대로의 범위가 된다.
     */
    public static LineRange find(String content, String quote) {
        if (content == null || quote == null) {
            return null;
        }
        StringBuilder haystack = new StringBuilder();
        List<Integer> lineOf = new ArrayList<>();
        int lineNo = 0;
        for (String line : content.split("\\R", -1)) {
            lineNo++;
            String text = QuizEvidence.spaces(line);
            if (text.isEmpty()) {
                continue;
            }
            if (!haystack.isEmpty()) {
                haystack.append(' ');
                lineOf.add(lineNo);
            }
            haystack.append(text);
            for (int i = 0; i < text.length(); i++) {
                lineOf.add(lineNo);
            }
        }
        String raw = quote.strip();
        for (String candidate : List.of(QuizEvidence.stripLineNumbers(raw), raw)) {
            String needle = QuizEvidence.spaces(candidate);
            if (needle.isEmpty()) {
                continue;
            }
            int at = haystack.indexOf(needle);
            if (at >= 0) {
                return new LineRange(lineOf.get(at), lineOf.get(at + needle.length() - 1));
            }
        }
        // AU-1 AC2: 생략 표시로 줄이거나 줄을 건너뛴 인용은 첫 조각부터 끝 조각까지
        for (String candidate : List.of(QuizEvidence.stripLineNumbers(raw), raw)) {
            int[] span = QuizEvidence.match(haystack, QuizEvidence.pieces(candidate));
            if (span != null) {
                return new LineRange(lineOf.get(span[0]), lineOf.get(span[1] - 1));
            }
        }
        return null;
    }
}
