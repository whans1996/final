package com.vibenote.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisService.FileRef;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.concept.ConceptQueryService;
import com.vibenote.quiz.domain.QuestionType;
import com.vibenote.quiz.domain.WrongNoteRow;
import com.vibenote.quiz.dto.WrongNoteItemResponse;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** NU-3 AC2: 오답 노트 응답을 만들 때 파일 원문은 (분석, 경로) 묶음마다 한 번만, 쿼리 한 번으로 읽는다. */
class WrongNoteEvidenceTest {

    private static WrongNoteRow row(long questionId, long analysisId, QuizEvidence evidence) {
        return new WrongNoteRow(
                questionId,
                1,
                analysisId,
                "분석",
                null,
                "질문",
                new String[] {"a", "b", "c", "d"},
                0,
                "해설",
                1,
                1,
                LocalDateTime.of(2026, 11, 18, 9, 0).minusMinutes(questionId),
                QuestionType.MCQ,
                null,
                evidence);
    }

    @Test
    @SuppressWarnings("unchecked")
    void AC2_항목이_여럿이어도_같은_분석_경로의_원문은_한_번만_읽는다() {
        QuizMapper mapper = mock(QuizMapper.class);
        ConceptQueryService concepts = mock(ConceptQueryService.class);
        AnalysisService analysisService = mock(AnalysisService.class);
        QuizEvidence same = new QuizEvidence("A.java", "insert(study);");
        when(mapper.countWrongNotes(anyLong())).thenReturn(4);
        when(mapper.findWrongNotes(anyLong(), anyInt()))
                .thenReturn(
                        List.of(
                                row(1, 7, same),
                                row(2, 7, same),
                                row(3, 7, new QuizEvidence("A.java", "log(x);")),
                                row(4, 8, same)));
        when(concepts.findPublishedSummaries(any())).thenReturn(List.of());
        AnalysisFile a7 = new AnalysisFile();
        a7.setId(70L);
        a7.setAnalysisId(7);
        a7.setPath("A.java");
        a7.setContent("class A {\n  insert(study);\n  log(x);\n}\n");
        when(analysisService.findFilesByPaths(any())).thenReturn(List.of(a7));
        when(analysisService.viewableIds(anyLong(), any())).thenReturn(Set.of(7L, 8L));

        WrongNoteService service =
                new WrongNoteService(mapper, concepts, new EvidenceLocator(analysisService));
        List<WrongNoteItemResponse> items = service.getWrongNotes(5).groups().get(0).items();

        ArgumentCaptor<Collection<FileRef>> refs = ArgumentCaptor.forClass(Collection.class);
        verify(analysisService, times(1)).findFilesByPaths(refs.capture());
        assertThat(refs.getValue())
                .containsExactlyInAnyOrder(new FileRef(7, "A.java"), new FileRef(8, "A.java"));
        assertThat(items).hasSize(4);
        assertThat(items.get(0).evidence().fileId()).isEqualTo(70);
        assertThat(items.get(0).evidence().startLine()).isEqualTo(2);
        assertThat(items.get(1).evidence().startLine()).isEqualTo(2);
        assertThat(items.get(2).evidence().startLine()).isEqualTo(3);
        assertThat(items.get(3).evidence()).isNull();
    }
}
