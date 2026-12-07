package com.vibenote.analysis.flow.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.domain.AnalysisDetail;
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

    private static AnalysisStructureResponse structure(boolean truncated) {
        return new AnalysisStructureResponse(
                List.of(), List.of(), List.of(), truncated, false, List.of());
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

        assertThat(service.attach(7, in)).isSameAs(in);
        verifyNoInteractions(structureService, analysisService, flowMapper);
    }

    @Test
    void AC10_두_번째_조회부터는_근거를_다시_계산하지_않는다() {
        when(structureService.forDoneAnalysis(anyLong(), any())).thenReturn(structure(false));

        service.attach(7, List.of(flow(1, FlowStatus.DONE)));
        List<FlowResponse> second = service.attach(7, List.of(flow(1, FlowStatus.DONE)));

        assertThat(second.get(0).webLayer()).isNotNull();
        verify(structureService, times(1)).forDoneAnalysis(anyLong(), any());
        verify(analysisService, times(1)).findFiles(7);
    }

    @Test
    void AC10_잘린_구조로_만든_근거는_캐시하지_않는다() {
        when(structureService.forDoneAnalysis(anyLong(), any())).thenReturn(structure(true));

        service.attach(7, List.of(flow(1, FlowStatus.DONE)));
        service.attach(7, List.of(flow(1, FlowStatus.DONE)));

        verify(structureService, times(2)).forDoneAnalysis(anyLong(), any());
    }

    @Test
    void AC9_구조_계산_자리가_없으면_webLayer_없이_그대로_준다() {
        when(structureService.forDoneAnalysis(anyLong(), any()))
                .thenThrow(new BusinessException(ErrorCode.ANALYSIS_007));
        List<FlowResponse> in = List.of(flow(1, FlowStatus.DONE), flow(2, FlowStatus.PENDING));

        List<FlowResponse> out = service.attach(7, in);

        assertThat(out).isSameAs(in);
        assertThat(out.get(0).webLayer()).isNull();
    }

    @Test
    void AC9_DONE이_아닌_흐름은_webLayer가_null() {
        when(structureService.forDoneAnalysis(anyLong(), any())).thenReturn(structure(false));

        List<FlowResponse> out =
                service.attach(7, List.of(flow(1, FlowStatus.DONE), flow(2, FlowStatus.PENDING)));

        assertThat(out.get(0).webLayer()).isNotNull();
        assertThat(out.get(1).webLayer()).isNull();
    }
}
