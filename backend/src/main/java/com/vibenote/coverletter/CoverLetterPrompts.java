package com.vibenote.coverletter;

import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.interview.InterviewPrompts;
import java.util.List;

/**
 * 자소서 프롬프트 조각 (WP-9 AC16). 자소서 원문은 {@code <<<COVER_LETTER>>>}~{@code <<<END COVER_LETTER>>>} 안에만
 * {@code [n] 문장} 형식으로 넣는다. 문장 안의 {@code <<<}는 바꿔 블록을 끝내지 못하게 한다.
 */
public final class CoverLetterPrompts {

    static final String NONE = "(없음)";

    private CoverLetterPrompts() {}

    /** {@code [1] 문장} 줄. 줄바꿈은 공백으로 바꾼다 (나눈 문장 안에는 없지만 지킨다). */
    public static String coverLetter(List<String> sentences) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < sentences.size(); i++) {
            if (i > 0) {
                out.append('\n');
            }
            out.append('[')
                    .append(i + 1)
                    .append("] ")
                    .append(
                            ExplainPrompts.escapeDelimiters(
                                    sentences.get(i).replaceAll("\\R", " ")));
        }
        return out.toString();
    }

    /** "지원자의 담당 (팀 프로젝트)" 절 전체. 담당이 유효하지 않으면 빈 문자열이라 절이 통째로 빠진다 (AC16·AC19와 같은 방식). */
    public static String ownershipSection(InterviewPrompts.Input input) {
        if (input.ownedPaths().isEmpty()) {
            return "";
        }
        return "## 지원자의 담당 (팀 프로젝트)\n\n"
                + input.ownership()
                + "\n\n(규칙) 파일 목록의 \"(내 담당)\"은 지원자가 만든 파일, \"(팀원)\"은 다른 팀원이 만든 파일이다."
                + " 문장이 '내가 했다'는 뜻인지(firstPerson)를 정확히 표시한다.\n\n";
    }
}
