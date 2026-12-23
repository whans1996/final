package com.vibenote.quiz;

import com.vibenote.analysis.concept.ConceptAnchor;
import com.vibenote.analysis.concept.LinkedConcept;
import com.vibenote.analysis.domain.AnalysisFile;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 문항의 {@code conceptId}를 질문·근거와 맞춘다 (AU-1 AC10). 카드 대표 토큰({@link ConceptAnchor#tokens})이 질문·정답
 * 보기·근거 인용·코드에 없으면 근거 파일에 연결된 개념 중 토큰이 맞는 카드로 바꾸고, 없으면 null로 둬 복습에 엉뚱한 카드가 들어가지 않게 한다. 토큰이 없는 일반
 * 카드는 근거 파일의 다른 카드 토큰이 문항에 나올 때만 그 카드로 바꾼다. 그래도 안 바뀌면 카드 이름 낱말 점수가 더 높은 연결 카드로 바꾼다 (#559).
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
        // #559: 애너테이션이 없는 카드끼리는 이름 낱말로 견준다 (트랜잭션 문항에 '예외 처리' 카드가 붙은 실제 사례)
        Long byName = byName(q, assigned, concepts, fileId);
        if (byName != null) {
            return byName;
        }
        // 토큰이 없는 일반 카드는 확인할 수 없으니 그대로, 토큰이 있는데 안 맞으면 비운다
        return own.isEmpty() ? q.conceptId() : null;
    }

    /** 카드 이름에서 뺄 흔한 낱말 (어느 카드에나 붙어 구분하지 못한다). */
    private static final Set<String> STOP =
            Set.of(
                    "기본", "활용", "처리", "문법", "구조", "과정", "방법", "사용", "개념", "만들기", "차이", "문제", "규칙",
                    "설정", "관리", "api");

    private static final Pattern SPLIT = Pattern.compile("[\\s·,/()]+");

    /**
     * 이름 낱말 점수가 지금 카드보다 높은 연결 카드 (#559). 질문에 나온 낱말은 2점, 정답 보기·코드·근거에만 나온 낱말은 1점이다. 같으면 근거 파일의 카드,
     * 그다음 목록 순서를 고른다. 지금 카드보다 높은 카드가 없으면 null.
     */
    private static Long byName(
            GeneratedQuestion q,
            LinkedConcept assigned,
            List<LinkedConcept> concepts,
            Long fileId) {
        String question = q.question().toLowerCase(Locale.ROOT);
        String rest = text(q).toLowerCase(Locale.ROOT);
        int current = assigned == null ? 0 : score(assigned.name(), question, rest);
        LinkedConcept best = null;
        int bestScore = current;
        for (LinkedConcept c : concepts) {
            if (assigned != null && c.conceptId() == assigned.conceptId()) {
                continue;
            }
            // 애너테이션 카드는 그 애너테이션이 문항에 있을 때만 후보다 (AC10 토큰 검증을 이름 낱말로 우회하지 않게, Codex #560)
            Set<String> tokens = ConceptAnchor.tokens(c.name());
            if (!tokens.isEmpty() && !ConceptAnchor.mentions(text(q), tokens)) {
                continue;
            }
            int score = score(c.name(), question, rest);
            boolean tieOnFile =
                    best != null
                            && score == bestScore
                            && fileId != null
                            && fileId.equals(c.fileId())
                            && !fileId.equals(best.fileId());
            if (score > bestScore || tieOnFile) {
                best = c;
                bestScore = score;
            }
        }
        return best == null ? null : best.conceptId();
    }

    static int score(String name, String question, String rest) {
        int score = 0;
        for (String word : words(name)) {
            if (found(question, word)) {
                score += 2;
            } else if (found(rest, word)) {
                score += 1;
            }
        }
        return score;
    }

    /** 카드 이름의 낱말 (소문자). 괄호 안 항목도 쓰고, 한글 낱말 끝의 조사(와·과·의·을·를)는 뗀다. */
    static Set<String> words(String name) {
        Set<String> words = new LinkedHashSet<>();
        if (name == null) {
            return words;
        }
        for (String raw : SPLIT.split(name.toLowerCase(Locale.ROOT))) {
            String w = raw.strip();
            if (w.length() >= 3
                    && isHangul(w.charAt(w.length() - 1))
                    && "와과의을를".indexOf(w.charAt(w.length() - 1)) >= 0) {
                w = w.substring(0, w.length() - 1);
            }
            boolean hangul = !w.isEmpty() && isHangul(w.charAt(0));
            if (w.length() < (hangul ? 2 : 3) || STOP.contains(w)) {
                continue;
            }
            words.add(w);
        }
        return words;
    }

    /** 한글 낱말은 조사가 붙으니 포함만, 영문 낱말은 앞뒤가 이름 글자가 아니어야 한다. */
    private static boolean found(String text, String word) {
        if (isHangul(word.charAt(0))) {
            return text.contains(word);
        }
        int at = text.indexOf(word);
        while (at >= 0) {
            int after = at + word.length();
            boolean startOk = at == 0 || !asciiName(text.charAt(at - 1));
            boolean endOk = after >= text.length() || !asciiName(text.charAt(after));
            if (startOk && endOk) {
                return true;
            }
            at = text.indexOf(word, at + 1);
        }
        return false;
    }

    /** 영문 이름 글자 (한글 조사는 경계로 본다: {@code join은}). */
    private static boolean asciiName(char c) {
        return c < 128 && (Character.isLetterOrDigit(c) || c == '_' || c == '$');
    }

    private static boolean isHangul(char c) {
        return c >= '\uAC00' && c <= '\uD7A3';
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
