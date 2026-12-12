package com.vibenote.analysis.flow.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.vibenote.analysis.AnalysisDeletedEvent;
import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.EvidenceGrade;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.explain.ApiEndpoint;
import com.vibenote.analysis.flow.FlowMapper;
import com.vibenote.analysis.flow.FlowProperties;
import com.vibenote.analysis.flow.FlowResponse;
import com.vibenote.analysis.flow.FlowStatus;
import com.vibenote.analysis.flow.FlowStep;
import com.vibenote.analysis.structure.AnalysisStructureResponse;
import com.vibenote.analysis.structure.StructureService;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** W-1 AC9·AC10 웹 바깥 층 붙이기·캐시 (docs/specs/W-1-web-outer-layer.md 5.3절). */
class FlowWebLayerServiceTest {

    private final AnalysisService analysisService = mock(AnalysisService.class);
    private final StructureService structureService = mock(StructureService.class);
    private final FlowMapper flowMapper = mock(FlowMapper.class);
    private FlowWebLayerService service;

    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-12-08T10:00:00+09:00");

    private static FlowResponse flow(long id, FlowStatus status) {
        boolean done = status == FlowStatus.DONE;
        return new FlowResponse(
                id,
                "POST",
                "/api/todos",
                com.vibenote.analysis.flow.FlowScenario.NORMAL,
                status,
                null,
                null,
                done ? "요약" : null,
                done
                        ? List.of(new FlowStep(1, "controller", 101L, "C.java", null, "t", "d"))
                        : null,
                NOW,
                null);
    }

    private static AnalysisStructureResponse structure(boolean budgetExhausted) {
        return structure(budgetExhausted, budgetExhausted);
    }

    private static AnalysisStructureResponse structure(
            boolean edgesTruncated, boolean budgetExhausted) {
        return new AnalysisStructureResponse(
                List.of(), List.of(), List.of(), edgesTruncated, false, List.of(), budgetExhausted);
    }

    @BeforeEach
    void setUp() {
        service =
                new FlowWebLayerService(
                        analysisService,
                        structureService,
                        flowMapper,
                        new FlowProperties(24000, 8, 3, 12, 3, 50));
        AnalysisDetail detail = new AnalysisDetail();
        detail.setOverview(
                new AnalysisOverview(
                        "요약",
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of(new ApiEndpoint("POST", "/api/todos", 101L))));
        when(flowMapper.findAnalysis(anyLong())).thenReturn(Optional.of(detail));
        when(flowMapper.findPublishedConcepts(any())).thenReturn(List.of());
        when(analysisService.findFiles(anyLong())).thenReturn(List.of());
        when(analysisService.findControllerFiles(anyLong())).thenReturn(List.of());
    }

    @Test
    void AC10_DONE_흐름이_없으면_아무것도_계산하지_않는다() {
        List<FlowResponse> in = List.of(flow(1, FlowStatus.PENDING), flow(2, FlowStatus.FAILED));

        assertThat(service.attach(7, null, in)).isSameAs(in);
        verifyNoInteractions(structureService, analysisService, flowMapper);
    }

    @Test
    void AC10_두_번째_조회부터는_근거를_다시_계산하지_않는다() {
        when(structureService.forDoneAnalysis(anyLong(), any())).thenReturn(structure(false));

        service.attach(7, null, List.of(flow(1, FlowStatus.DONE)));
        List<FlowResponse> second = service.attach(7, null, List.of(flow(1, FlowStatus.DONE)));

        assertThat(second.get(0).webLayer()).isNotNull();
        verify(structureService, times(1)).forDoneAnalysis(anyLong(), any());
        verify(analysisService, times(1)).findFiles(7);
    }

    @Test
    void AC10_작업_예산을_다_쓴_구조로_만든_근거는_캐시하지_않는다() {
        when(structureService.forDoneAnalysis(anyLong(), any())).thenReturn(structure(true));

        service.attach(7, null, List.of(flow(1, FlowStatus.DONE)));
        service.attach(7, null, List.of(flow(1, FlowStatus.DONE)));

        verify(structureService, times(2)).forDoneAnalysis(anyLong(), any());
    }

    @Test
    void AC10_간선만_상한을_넘은_구조는_근거를_캐시한다() {
        // 간선 상한(150개) 초과는 화면 표시용 자르기라 httpCalls는 온전하다 (reviewer)
        when(structureService.forDoneAnalysis(anyLong(), any())).thenReturn(structure(true, false));

        service.attach(7, null, List.of(flow(1, FlowStatus.DONE)));
        service.attach(7, null, List.of(flow(1, FlowStatus.DONE)));

        verify(structureService, times(1)).forDoneAnalysis(anyLong(), any());
        verify(analysisService, times(1)).findFiles(7);
    }

    @Test
    void 이슈439_근거_계산_중에_비우기가_끼어들면_그_결과는_캐시에_넣지_않는다() {
        when(structureService.forDoneAnalysis(anyLong(), any()))
                .thenAnswer(
                        invocation -> {
                            service.evict(
                                    new com.vibenote.analysis.AnalysisFileSelectionChangedEvent(7));
                            return structure(false);
                        })
                .thenReturn(structure(false));

        service.attach(7, null, List.of(flow(1, FlowStatus.DONE)));
        service.attach(7, null, List.of(flow(1, FlowStatus.DONE)));
        service.attach(7, null, List.of(flow(1, FlowStatus.DONE)));

        // 첫 결과는 넣지 않아 두 번째가 다시 계산하고, 그 결과는 캐시되어 세 번째는 계산하지 않는다
        verify(structureService, times(2)).forDoneAnalysis(anyLong(), any());
    }

    @Test
    void AC10_분석을_지우면_근거_캐시를_비운다() {
        when(structureService.forDoneAnalysis(anyLong(), any())).thenReturn(structure(false));

        service.attach(7, null, List.of(flow(1, FlowStatus.DONE)));
        service.evict(new AnalysisDeletedEvent(7));
        service.attach(7, null, List.of(flow(1, FlowStatus.DONE)));

        verify(structureService, times(2)).forDoneAnalysis(anyLong(), any());
    }

    @Test
    void AC10_같은_분석을_동시에_조회하면_근거는_한_번만_계산한다() throws Exception {
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch secondCall = new CountDownLatch(1);
        AtomicInteger calls = new AtomicInteger();
        when(structureService.forDoneAnalysis(anyLong(), any()))
                .thenAnswer(
                        inv -> {
                            if (calls.incrementAndGet() == 1) {
                                entered.countDown();
                                // 두 번째 요청이 따로 계산하러 들어오면 바로 풀린다. 한 번만 계산하면 시간이 다 될 때까지 기다린다
                                secondCall.await(500, TimeUnit.MILLISECONDS);
                            } else {
                                secondCall.countDown();
                            }
                            return structure(false);
                        });
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<List<FlowResponse>> first =
                    pool.submit(() -> service.attach(7, null, List.of(flow(1, FlowStatus.DONE))));
            assertThat(entered.await(5, TimeUnit.SECONDS)).isTrue();
            Future<List<FlowResponse>> second =
                    pool.submit(() -> service.attach(7, null, List.of(flow(1, FlowStatus.DONE))));

            assertThat(first.get(5, TimeUnit.SECONDS).get(0).webLayer()).isNotNull();
            assertThat(second.get(5, TimeUnit.SECONDS).get(0).webLayer()).isNotNull();
        } finally {
            pool.shutdownNow();
        }
        assertThat(calls.get()).isEqualTo(1);
        verify(analysisService, times(1)).findFiles(7);
    }

    @Test
    void AC9_구조_계산_자리가_없으면_webLayer_없이_그대로_준다() {
        when(structureService.forDoneAnalysis(anyLong(), any()))
                .thenThrow(new BusinessException(ErrorCode.ANALYSIS_007));
        List<FlowResponse> in = List.of(flow(1, FlowStatus.DONE), flow(2, FlowStatus.PENDING));

        List<FlowResponse> out = service.attach(7, null, in);

        // WP-5 AC2: 구조를 모르면 webLayer 없이, 단계 근거는 이어짐을 확인하지 못한 채로 준다
        assertThat(out).hasSize(2);
        assertThat(out.get(0).webLayer()).isNull();
        assertThat(out.get(0).steps().get(0).grade()).isEqualTo(EvidenceGrade.AI);
        assertThat(out.get(1)).isSameAs(in.get(1));
    }

    @Test
    void AC9_예상하지_못한_예외여도_webLayer_없이_주고_다음_조회에서_다시_계산한다() {
        when(structureService.forDoneAnalysis(anyLong(), any()))
                .thenThrow(new IllegalStateException("boom"))
                .thenReturn(structure(false));
        List<FlowResponse> in = List.of(flow(1, FlowStatus.DONE));

        assertThat(service.attach(7, null, in).get(0).webLayer()).isNull();
        assertThat(service.attach(7, null, in).get(0).webLayer()).isNotNull();
        verify(structureService, times(2)).forDoneAnalysis(anyLong(), any());
    }

    @Test
    void WP5_AC1_구조_계산이_실패해도_줄_범위는_캐시하고_원문은_한_번만_읽는다() {
        when(structureService.forDoneAnalysis(anyLong(), any()))
                .thenThrow(new BusinessException(ErrorCode.ANALYSIS_007));
        AnalysisFile file = new AnalysisFile();
        file.setId(101L);
        file.setPath("C.java");
        file.setContent("class C {\n    void run() {\n    }\n}\n");
        when(analysisService.findFilesByIds(7, java.util.Set.of(101L))).thenReturn(List.of(file));
        FlowResponse in =
                new FlowResponse(
                        1,
                        "POST",
                        "/api/todos",
                        com.vibenote.analysis.flow.FlowScenario.NORMAL,
                        FlowStatus.DONE,
                        null,
                        null,
                        "요약",
                        List.of(new FlowStep(1, "controller", 101L, "C.java", "C.run", "t", "d")),
                        NOW,
                        null);

        FlowStep first = service.attach(7, null, List.of(in)).get(0).steps().get(0);
        FlowStep again = service.attach(7, null, List.of(in)).get(0).steps().get(0);

        assertThat(first.startLine()).isEqualTo(2);
        assertThat(first.endLine()).isEqualTo(3);
        assertThat(first.grade()).isEqualTo(EvidenceGrade.CODE);
        assertThat(again.startLine()).isEqualTo(2);
        verify(analysisService, times(1)).findFilesByIds(anyLong(), any());
    }

    @Test
    void WP5_AC31_분석에서_뺀_파일도_단계_줄_범위를_찾고_선별이_바뀌어도_원문을_다시_읽지_않는다() {
        when(structureService.forDoneAnalysis(anyLong(), any())).thenReturn(structure(false));
        AnalysisFile file = new AnalysisFile();
        file.setId(101L);
        file.setPath("C.java");
        file.setContent("class C {\n    void run() {\n    }\n}\n");
        // 선별 파일에는 없다 (분석에서 뺌)
        when(analysisService.findFiles(7)).thenReturn(List.of());
        when(analysisService.findFilesByIds(7, java.util.Set.of(101L))).thenReturn(List.of(file));
        FlowResponse in =
                new FlowResponse(
                        1,
                        "POST",
                        "/api/todos",
                        com.vibenote.analysis.flow.FlowScenario.NORMAL,
                        FlowStatus.DONE,
                        null,
                        null,
                        "요약",
                        List.of(new FlowStep(1, "controller", 101L, "C.java", "C.run", "t", "d")),
                        NOW,
                        null);

        FlowStep excluded = service.attach(7, null, List.of(in)).get(0).steps().get(0);
        service.evict(new com.vibenote.analysis.AnalysisFileSelectionChangedEvent(7));
        FlowStep again = service.attach(7, null, List.of(in)).get(0).steps().get(0);

        assertThat(excluded.startLine()).isEqualTo(2);
        assertThat(excluded.endLine()).isEqualTo(3);
        assertThat(again.startLine()).isEqualTo(2);
        verify(analysisService, times(1)).findFilesByIds(anyLong(), any());
    }

    @Test
    void AC9_개념_카드_조회가_실패해도_흐름은_webLayer_없이_준다() {
        // Codex #434: 개념 조회가 구조 근거 계산 뒤로 옮겨져도 같은 예외 복구 범위를 지킨다
        when(structureService.forDoneAnalysis(anyLong(), any())).thenReturn(structure(false));
        when(flowMapper.findPublishedConcepts(any())).thenThrow(new IllegalStateException("db"));

        List<FlowResponse> out = service.attach(7, null, List.of(flow(1, FlowStatus.DONE)));

        assertThat(out).hasSize(1);
        assertThat(out.get(0).webLayer()).isNull();
        assertThat(out.get(0).steps()).hasSize(1);
    }

    @Test
    void AC9_DONE이_아닌_흐름은_webLayer가_null() {
        when(structureService.forDoneAnalysis(anyLong(), any())).thenReturn(structure(false));

        List<FlowResponse> out =
                service.attach(
                        7, null, List.of(flow(1, FlowStatus.DONE), flow(2, FlowStatus.PENDING)));

        assertThat(out.get(0).webLayer()).isNotNull();
        assertThat(out.get(1).webLayer()).isNull();
    }
}
