package com.vibenote.interview;

import static com.vibenote.analysis.explain.ExplainPrompts.escapeDelimiters;

import com.vibenote.analysis.concept.LinkedConcept;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.team.OwnershipPaths;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 소개 자료 프롬프트의 입력 조각 (I-2 AC2, 5.2절). 개요·개념 목록·줄 번호를 붙인 코드는 면접 입력({@link InterviewPrompts}, I-1a
 * AC2)을 그대로 쓰고, 파일 목록에만 그 파일을 그렇게 쓴 이유({@code whyThisWay}, F-27b)를 더한다. 응답 검증에 쓸 파일 순서·코드를 넣은 줄
 * 수·개념 id는 {@link #base()}에 있다.
 */
public final class PitchPrompts {

    /** 파일 목록에 넣는 {@code whyThisWay} 상한. */
    static final int WHY_MAX_CHARS = 200;

    private PitchPrompts() {}

    /** "지원자의 담당 (팀 프로젝트)" 절 (WP-9 AC36). 담당이 유효하지 않으면 빈 문자열. */
    public static String ownershipSection(Input input) {
        if (input.base().ownedPaths().isEmpty()) {
            return "";
        }
        return "## 지원자의 담당 (팀 프로젝트)\n\n"
                + input.base().ownership()
                + "\n\n(규칙) 이 프로젝트는 팀 프로젝트다. 파일 목록의 \"(내 담당)\"은 지원자가 만든 파일, \"(팀원)\"은 다른 팀원이 만든"
                + " 파일이다. 소개 스크립트에서 담당 밖 기능은 '팀이 만든'으로 쓰고 '제가 만들었다'로 쓰지 않는다. 지원자가 맡은 부분은"
                + " \"제가 맡은\"으로 분명히 나눈다.\n\n";
    }

    /**
     * @param overview 개요 요약·기술 스택·레이어 역할·API (면접과 같음)
     * @param fileList {@code no. path [layer] role} 줄과, 있으면 그 아래 {@code 왜: …} 줄
     * @param concepts {@code id | name | contextNote} 줄 (면접과 같음)
     * @param code 줄 번호를 붙여 구분자로 감싼 코드 (면접과 같음)
     * @param base 면접 입력. 응답의 근거·개념은 이 안에서만 받는다
     */
    public record Input(
            String overview,
            String fileList,
            String concepts,
            String code,
            InterviewPrompts.Input base) {}

    /**
     * @param overview 분석 개요 (없으면 null)
     * @param files 선별 파일 전체 (content·importance·whyThisWay 포함)
     * @param concepts 분석에 연결된 개념 (HIDDEN은 뺀다)
     */
    public static Input input(
            AnalysisOverview overview,
            List<AnalysisFile> files,
            List<LinkedConcept> concepts,
            InterviewProperties props) {
        return input(overview, files, concepts, props, List.of());
    }

    /**
     * @param ownedPaths 분석 주인의 팀 프로젝트 담당 폴더 (WP-9 AC36, T3). 면접과 같은 규칙으로 유효할 때만 파일 목록에 "(내
     *     담당)"·"(팀원)"을 붙이고 {@link #ownershipSection} 절을 채운다
     */
    public static Input input(
            AnalysisOverview overview,
            List<AnalysisFile> files,
            List<LinkedConcept> concepts,
            InterviewProperties props,
            List<String> ownedPaths) {
        InterviewPrompts.Input base =
                InterviewPrompts.input(overview, files, concepts, props, Set.of(), ownedPaths);
        List<String> validOwned = base.ownedPaths();
        List<String> lines = new ArrayList<>();
        List<AnalysisFile> ordered = base.orderedFiles();
        for (int i = 0; i < ordered.size(); i++) {
            AnalysisFile f = ordered.get(i);
            StringBuilder line =
                    new StringBuilder()
                            .append(i + 1)
                            .append(". ")
                            .append(f.getPath())
                            .append(" [")
                            .append(f.getLayer())
                            .append(']');
            if (f.getRole() != null) {
                line.append(' ').append(InterviewPrompts.oneLine(f.getRole()));
            }
            if (!validOwned.isEmpty()) {
                line.append(OwnershipPaths.covers(validOwned, f.getPath()) ? " (내 담당)" : " (팀원)");
            }
            String why = InterviewPrompts.oneLine(f.getWhyThisWay()).strip();
            if (!why.isEmpty()) {
                line.append("\n   왜: ").append(LlmJsonCall.cut(why, WHY_MAX_CHARS));
            }
            lines.add(escapeDelimiters(line.toString()));
        }
        String fileList =
                lines.isEmpty()
                        ? InterviewPrompts.NONE
                        : ExplainPrompts.limitLines(lines, props.fileListMaxChars(), "줄");
        return new Input(
                base.overview(),
                fileList,
                base.concepts(),
                base.files().isEmpty() ? InterviewPrompts.NONE : base.files(),
                base);
    }
}
