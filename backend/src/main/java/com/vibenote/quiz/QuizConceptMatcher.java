package com.vibenote.quiz;

import com.vibenote.analysis.concept.ConceptAnchor;
import com.vibenote.analysis.concept.LinkedConcept;
import com.vibenote.analysis.domain.AnalysisFile;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 문항의 {@code conceptId}를 질문·근거와 맞춘다 (AU-1 AC10). 카드 대표 토큰({@link ConceptAnchor#tokens})이 질문·정답
 * 보기·근거 인용·코드에 없으면 근거 파일에 연결된 개념 중 토큰이 맞는 카드로 바꾸고, 없으면 null로 둬 복습에 엉뚱한 카드가 들어가지 않게 한다. 토큰이 없는 일반
 * 카드는 근거 파일의 다른 카드 토큰이 문항에 나올 때만 그 카드로 바꾼다.
 */
final class QuizConceptMatcher {

    private QuizConceptMatcher() {}

    static List<GeneratedQuestion> rematch(
            List<GeneratedQuestion> questions,
            List<LinkedConcept> concepts,
            List<AnalysisFile> files) {
        Map<Long, LinkedConcept> byId =
                concepts.stream()
                        .collect(
                                Collectors.toMap(
                                        LinkedConcept::conceptId,
                                        Function.identity(),
                                        (a, b) -> a));
        Map<String, Long> fileIdOf =
                files.stream()
                        .filter(f -> f.getPath() != null && f.getId() != null)
                        .collect(
                                Collectors.toMap(
                                        AnalysisFile::getPath, AnalysisFile::getId, (a, b) -> a));
        List<GeneratedQuestion> out = new ArrayList<>(questions.size());
        for (GeneratedQuestion q : questions) {
            out.add(withConcept(q, match(q, byId, fileIdOf, concepts)));
        }
        return out;
    }

    private static Long match(
            GeneratedQuestion q,
            Map<Long, LinkedConcept> byId,
            Map<String, Long> fileIdOf,
            List<LinkedConcept> concepts) {
        String text = text(q);
        LinkedConcept assigned = q.conceptId() == null ? null : byId.get(q.conceptId());
        Set<String> own = assigned == null ? Set.of() : ConceptAnchor.tokens(assigned.name());
        if (!own.isEmpty() && ConceptAnchor.mentions(text, own)) {
            return q.conceptId();
        }
        Long fileId = q.evidence() == null ? null : fileIdOf.get(q.evidence().path());
        Long better =
                fileId == null
                        ? null
                        : concepts.stream()
                                .filter(c -> fileId.equals(c.fileId()))
                                .filter(
                                        c -> {
                                            Set<String> t = ConceptAnchor.tokens(c.name());
                                            return !t.isEmpty() && ConceptAnchor.mentions(text, t);
                                        })
                                .map(LinkedConcept::conceptId)
                                .findFirst()
                                .orElse(null);
        if (better != null) {
            return better;
        }
        // 토큰이 없는 일반 카드는 확인할 수 없으니 그대로, 토큰이 있는데 안 맞으면 비운다
        return own.isEmpty() ? q.conceptId() : null;
    }

    private static String text(GeneratedQuestion q) {
        StringBuilder sb = new StringBuilder(q.question());
        // 보기는 정답만 본다: 오답 보기에만 나온 토큰으로 개념을 확정하면 평가하지 않은 카드의 복습이 바뀐다 (Codex #549)
        if (q.choices() != null && q.answerIndex() >= 0 && q.answerIndex() < q.choices().size()) {
            sb.append('\n').append(q.choices().get(q.answerIndex()));
        }
        if (q.code() != null) {
            sb.append('\n').append(q.code());
        }
        if (q.evidence() != null) {
            sb.append('\n').append(q.evidence().quote());
        }
        return sb.toString();
    }

    private static GeneratedQuestion withConcept(GeneratedQuestion q, Long conceptId) {
        if (Objects.equals(conceptId, q.conceptId())) {
            return q;
        }
        return new GeneratedQuestion(
                conceptId,
                q.question(),
                q.choices(),
                q.answerIndex(),
                q.explanation(),
                q.type(),
                q.code(),
                q.evidence());
    }
}
