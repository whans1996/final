package com.vibenote.analysis.concept;

import com.vibenote.analysis.EvidenceGrade;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 개념 등장 위치 lineHint({@code L12}·{@code L12-L30})를 코드로 확인한다 (WP-5 AC3, 1.2절 결정 2). 줄 범위가 그 파일 줄 수
 * 안이면 {@link EvidenceGrade#CODE}, 형식이 틀리거나 범위를 넘거나 파일이 없으면 {@link EvidenceGrade#AI}이고 줄은 null이다.
 * lineHint 글자는 바꾸지 않는다. 분석 개념 탭(A)과 카드 상세 등장 위치(B)가 함께 쓴다.
 */
public final class ConceptLocationGrader {

    private static final Pattern HINT = Pattern.compile("L(\\d{1,7})(?:\\s*-\\s*L?(\\d{1,7}))?");
    private static final ConceptLocation UNKNOWN =
            new ConceptLocation(null, null, EvidenceGrade.AI);

    private ConceptLocationGrader() {}

    /**
     * @param lineHint 저장된 줄 위치 (null 가능)
     * @param lineCount 그 파일의 줄 수. 파일이 없으면 null
     */
    public static ConceptLocation grade(String lineHint, Integer lineCount) {
        if (lineHint == null || lineCount == null) {
            return UNKNOWN;
        }
        Matcher m = HINT.matcher(lineHint.strip());
        if (!m.matches()) {
            return UNKNOWN;
        }
        int start = Integer.parseInt(m.group(1));
        int end = m.group(2) == null ? start : Integer.parseInt(m.group(2));
        if (start < 1 || end < start || end > lineCount) {
            return UNKNOWN;
        }
        return new ConceptLocation(start, end, EvidenceGrade.CODE);
    }
}
