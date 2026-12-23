package com.vibenote.interview;

import com.vibenote.analysis.explain.LlmJsonCall;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 첨삭과 코드 대조가 같은 말을 두고 반대로 판정하지 않게 맞춘다 (UX-17 AC19). 첨삭이 코드와 다르다고 짚은 문장(정정까지 있다)을 대조가 "근거 있음"으로 보면,
 * 한 화면에서 같은 말이 틀렸다고도 맞았다고도 보인다. 이때 그 주장을 {@code CONTRADICTED}로 바꾸고 이유에 정정을 넣은 뒤 점수를 다시 계산한다.
 */
final class FeedbackAgreement {

    /**
     * 주장의 두 글자 묶음 가운데 짚은 문장에도 있는 비율이 이 값 이상이고, 답의 나머지 문장보다 짚은 문장과 더 가까우면 같은 말로 본다. "서비스는 …"과 "컨트롤러는
     * …"처럼 비슷한 두 문장이 함께 있으면 맞는 쪽 주장은 자기 문장과 더 가까워 바뀌지 않는다.
     */
    static final double SAME_STATEMENT = 0.5;

    private FeedbackAgreement() {}

    static InterviewMatch apply(
            InterviewMatch match, String answer, List<StoredFeedback.ConceptError> errors) {
        if (match == null || errors == null || errors.isEmpty()) {
            return match;
        }
        List<AnswerClaim> claims = new ArrayList<>();
        boolean changed = false;
        for (AnswerClaim claim : match.claims()) {
            StoredFeedback.ConceptError error =
                    claim.verdict() == ClaimVerdict.SUPPORTED
                            ? sameAs(claim, answer, errors)
                            : null;
            if (error == null) {
                claims.add(claim);
                continue;
            }
            changed = true;
            claims.add(
                    new AnswerClaim(
                            claim.text(),
                            ClaimVerdict.CONTRADICTED,
                            null,
                            LlmJsonCall.cut(
                                    error.correction(), InterviewMatchService.MAX_REASON_CHARS)));
        }
        if (!changed) {
            return match;
        }
        AnswerRubric r = match.rubric();
        Double evidence = AnswerScoring.evidence(claims);
        int why = InterviewMatchService.capWhy(r.why(), claims);
        AnswerRubric rubric =
                new AnswerRubric(
                        evidence,
                        why,
                        r.tradeoff(),
                        r.delivery(),
                        AnswerScoring.total(evidence, why, r.tradeoff(), r.delivery()),
                        r.whyTip(),
                        r.tradeoffTip(),
                        r.consistency());
        return new InterviewMatch(
                List.copyOf(claims), rubric, match.followUpQuestion(), match.followUpEvidence());
    }

    private static StoredFeedback.ConceptError sameAs(
            AnswerClaim claim, String answer, List<StoredFeedback.ConceptError> errors) {
        String text = letters(claim.text());
        for (StoredFeedback.ConceptError error : errors) {
            String quote = letters(error.quote());
            double same = shared(text, quote);
            if (same >= SAME_STATEMENT
                    && others(answer, quote).stream().noneMatch(o -> shared(text, o) >= same)) {
                return error;
            }
        }
        return null;
    }

    /** 답에서 짚은 문장을 뺀 나머지 문장들. */
    private static List<String> others(String answer, String quote) {
        List<String> result = new ArrayList<>();
        for (String sentence : (answer == null ? "" : answer).split("[.!?]\\s+|\\R")) {
            String plain = letters(sentence);
            int at = plain.indexOf(quote);
            if (at >= 0) {
                result.add(plain.substring(0, at));
                result.add(plain.substring(at + quote.length()));
            } else if (!quote.contains(plain)) {
                result.add(plain);
            }
        }
        return result;
    }

    /** text의 두 글자 묶음 가운데 other에도 있는 비율. */
    private static double shared(String text, String other) {
        Set<String> words = pairs(text);
        Set<String> found = pairs(other);
        long count = words.stream().filter(found::contains).count();
        return words.isEmpty() ? 0 : (double) count / words.size();
    }

    private static String letters(String text) {
        return (text == null ? "" : text)
                .replaceAll("[^\\p{L}\\p{N}]", "")
                .toLowerCase(Locale.ROOT);
    }

    private static Set<String> pairs(String plain) {
        Set<String> result = new HashSet<>();
        for (int i = 0; i + 1 < plain.length(); i++) {
            result.add(plain.substring(i, i + 2));
        }
        return result;
    }
}
