package com.vibenote.coverletter;

import com.vibenote.interview.InterviewEvidence;
import java.util.List;

/**
 * {@code cover_letter_checks.result} JSON (WP-9 4절). 문장 원문은 넣지 않는다: 문장 칸에는 AI가 줄인 주장 요약({@code
 * claim}, 40자 이내)만 둔다 (1.1절 결정 2). CHECK면 {@code sentences}·{@code questions}·{@code
 * missingStrengths}, MATERIAL이면 {@code materials}·{@code blanks}·{@code star}가 찬다.
 */
public record CoverLetterResult(
        List<Sentence> sentences,
        List<Question> questions,
        List<Strength> missingStrengths,
        List<Material> materials,
        List<Blank> blanks,
        List<Star> star) {

    public CoverLetterResult {
        sentences = sentences == null ? List.of() : List.copyOf(sentences);
        questions = questions == null ? List.of() : List.copyOf(questions);
        missingStrengths = missingStrengths == null ? List.of() : List.copyOf(missingStrengths);
        materials = materials == null ? List.of() : List.copyOf(materials);
        blanks = blanks == null ? List.of() : List.copyOf(blanks);
        star = star == null ? List.of() : List.copyOf(star);
    }

    static CoverLetterResult check(
            List<Sentence> sentences, List<Question> questions, List<Strength> strengths) {
        return new CoverLetterResult(sentences, questions, strengths, null, null, null);
    }

    static CoverLetterResult material(
            List<Material> materials, List<Blank> blanks, List<Star> star) {
        return new CoverLetterResult(null, null, null, materials, blanks, star);
    }

    /** 문장 하나의 판정. {@code no}는 {@link CoverLetterSentences#split}의 번호(1부터). */
    public record Sentence(
            int no,
            String claim,
            CoverLetterLabel label,
            List<InterviewEvidence> evidence,
            List<Long> conceptIds,
            Warning warning) {}

    /** 과장 경고 (L3, AC14). */
    public record Warning(String type, List<String> paths) {
        static final String OUTSIDE_OWNERSHIP = "OUTSIDE_OWNERSHIP";
    }

    /** 문장에서 나올 면접 질문 (L2, AC13). */
    public record Question(int sentenceNo, String question, String intent) {}

    /** 자소서에 빠진 강점 (L4, AC15). */
    public record Strength(
            String title, String detail, List<InterviewEvidence> evidence, List<Long> conceptIds) {}

    /** 쓸 거리 (L7, AC30). */
    public record Material(
            int no,
            String title,
            String detail,
            List<InterviewEvidence> evidence,
            List<Long> conceptIds) {}

    /** 소재에 대한 빈칸 질문 (L7). 답은 저장하지 않는다. */
    public record Blank(int materialNo, String question) {}

    /** STAR 뼈대 (L7). 행동·결과는 늘 비운다 (대필 없음, 1.2절). */
    public record Star(int materialNo, String situation, String task) {}
}
