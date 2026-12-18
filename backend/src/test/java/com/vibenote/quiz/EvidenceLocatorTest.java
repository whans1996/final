package com.vibenote.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisService.FileRef;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.quiz.EvidenceLocator.LineRange;
import com.vibenote.quiz.EvidenceLocator.Target;
import com.vibenote.quiz.dto.QuizEvidenceResponse;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** NU-3 AC1·AC2: 인용을 파일 원문에서 찾아 줄 범위를 잡고, (분석, 경로) 묶음마다 원문을 한 번에 읽는다. */
class EvidenceLocatorTest {

    private static final String SOURCE =
            """
            package demo;

            public class StudyService {
                public void create(Study study) {
                    studyMapper.insert(study);
                    log.info("created");
                }
            }
            """;

    @Test
    void AC1_한_줄_인용은_그_줄을_준다() {
        assertThat(EvidenceLocator.find(SOURCE, "studyMapper.insert(study);"))
                .isEqualTo(new LineRange(5, 5));
    }

    @Test
    void AC1_줄_번호를_붙인_인용은_번호를_떼고_찾는다() {
        assertThat(EvidenceLocator.find(SOURCE, "3: public class StudyService {"))
                .isEqualTo(new LineRange(3, 3));
    }

    @Test
    void AC1_공백이_달라도_찾는다() {
        assertThat(EvidenceLocator.find(SOURCE, "\t  log.info(\"created\");   "))
                .isEqualTo(new LineRange(6, 6));
        assertThat(EvidenceLocator.find(SOURCE, "public   void\tcreate(Study  study) {"))
                .isEqualTo(new LineRange(4, 4));
    }

    @Test
    void AC1_여러_줄_인용은_첫_줄부터_끝_줄까지다() {
        assertThat(
                        EvidenceLocator.find(
                                SOURCE,
                                "5:        studyMapper.insert(study);\n"
                                        + "6:   log.info(\"created\");\n"
                                        + "7: }"))
                .isEqualTo(new LineRange(5, 7));
    }

    @Test
    void AC1_빈_줄을_건너_이어지는_인용도_끝_줄까지_잡는다() {
        assertThat(EvidenceLocator.find(SOURCE, "package demo;\n\npublic class StudyService {"))
                .isEqualTo(new LineRange(1, 3));
    }

    @Test
    void AC1_원문_줄이_숫자로_시작하면_번호를_떼지_않은_인용으로도_찾는다() {
        String yaml = "server:\n  port: 8080\n200: ok\n";
        assertThat(EvidenceLocator.find(yaml, "200: ok")).isEqualTo(new LineRange(3, 3));
    }

    @Test
    void AC1_원문에_없거나_빈_인용은_null이다() {
        assertThat(EvidenceLocator.find(SOURCE, "studyMapper.delete(study);")).isNull();
        assertThat(EvidenceLocator.find(SOURCE, "   ")).isNull();
        assertThat(EvidenceLocator.find(null, "studyMapper.insert(study);")).isNull();
    }

    private static AnalysisFile file(long id, long analysisId, String path, String content) {
        AnalysisFile f = new AnalysisFile();
        f.setId((long) id);
        f.setAnalysisId(analysisId);
        f.setPath(path);
        f.setContent(content);
        return f;
    }

    @Test
    @SuppressWarnings("unchecked")
    void AC2_같은_분석_경로의_원문은_한_번에_한_번만_읽고_결과는_입력_순서다() {
        AnalysisService analysisService = mock(AnalysisService.class);
        when(analysisService.findFilesByPaths(any()))
                .thenReturn(
                        List.of(
                                file(10, 1, "A.java", SOURCE),
                                file(11, 1, "A.java", "다른 파일"),
                                file(20, 2, "A.java", "class Other {}")));
        when(analysisService.viewableIds(anyLong(), any())).thenReturn(Set.of(1L, 2L));
        EvidenceLocator locator = new EvidenceLocator(analysisService);

        List<Target> targets = new ArrayList<>();
        targets.add(new Target(1, new QuizEvidence("A.java", "studyMapper.insert(study);")));
        targets.add(new Target(1, new QuizEvidence("A.java", "log.info(\"created\");")));
        targets.add(new Target(1, null));
        targets.add(new Target(2, new QuizEvidence("A.java", "없는 인용 문장")));
        targets.add(new Target(2, new QuizEvidence("B.java", "studyMapper.insert(study);")));

        List<QuizEvidenceResponse> out = locator.locate(9, targets);

        ArgumentCaptor<Collection<FileRef>> refs = ArgumentCaptor.forClass(Collection.class);
        verify(analysisService, times(1)).findFilesByPaths(refs.capture());
        assertThat(refs.getValue())
                .containsExactlyInAnyOrder(
                        new FileRef(1, "A.java"),
                        new FileRef(2, "A.java"),
                        new FileRef(2, "B.java"));
        assertThat(out)
                .containsExactly(
                        new QuizEvidenceResponse("A.java", "studyMapper.insert(study);", 10, 5, 5),
                        new QuizEvidenceResponse("A.java", "log.info(\"created\");", 10, 6, 6),
                        null,
                        new QuizEvidenceResponse("A.java", "없는 인용 문장", 20, null, null),
                        null);
    }

    @Test
    void AC2_근거가_하나도_없으면_원문을_읽지_않는다() {
        AnalysisService analysisService = mock(AnalysisService.class);
        EvidenceLocator locator = new EvidenceLocator(analysisService);

        assertThat(locator.locate(9, Arrays.asList(new Target(1, null), new Target(2, null))))
                .containsExactly(null, null);
        assertThat(locator.locate(9, List.of())).isEmpty();
        verify(analysisService, times(0)).findFilesByPaths(any());
    }

    @Test
    void AC1_보는_회원이_열_수_없는_분석의_근거는_원문을_읽지_않고_null이다() {
        // 퀴즈만 공유받은 팀 분석(content_open 거짓)은 근거 링크를 눌러도 ANALYSIS_404라 링크를 주지 않는다 (Codex P2)
        AnalysisService analysisService = mock(AnalysisService.class);
        when(analysisService.viewableIds(anyLong(), any())).thenReturn(Set.of());
        EvidenceLocator locator = new EvidenceLocator(analysisService);

        assertThat(
                        locator.locate(
                                9,
                                List.of(
                                        new Target(
                                                1,
                                                new QuizEvidence(
                                                        "A.java", "studyMapper.insert(study);")))))
                .containsExactly((QuizEvidenceResponse) null);
        verify(analysisService).viewableIds(9, List.of(1L));
        verify(analysisService, times(0)).findFilesByPaths(any());
    }
}
