package com.vibenote.analysis.flow.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.full.FullRunService;
import com.vibenote.analysis.sample.SampleFlowFiles;
import com.vibenote.analysis.usage.AiUsageService;
import com.vibenote.user.UserService;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class FlowUnitServiceTest {

    private final FlowUnitMapper mapper = mock(FlowUnitMapper.class);
    private final AnalysisService analysisService = mock(AnalysisService.class);
    private final FullRunService fullRunService = mock(FullRunService.class);

    private FlowUnitService service(boolean ui) {
        return new FlowUnitService(
                mapper,
                mock(FlowSelfExplanationMapper.class),
                analysisService,
                fullRunService,
                mock(SampleFlowFiles.class),
                mock(UserService.class),
                mock(AiUsageService.class),
                new FlowUnitProperties(ui, 5, 3),
                mock(ApplicationEventPublisher.class),
                Clock.systemDefaultZone());
    }

    private AnalysisDetail analysis() {
        AnalysisDetail a = new AnalysisDetail();
        a.setId(7L);
        a.setUserId(1L);
        a.setStatus(AnalysisStatus.DONE);
        a.setFullAnalysis(true);
        return a;
    }

    @Test
    void AC21_스위치가_꺼지면_ui는_CLASSIC이고_흐름은_그대로_준다() {
        given(analysisService.checkViewableDetail(any(AnalysisViewer.class), eq(7L)))
                .willReturn(analysis());
        given(mapper.findUnits(7L))
                .willReturn(
                        List.of(
                                new FlowUnitRow(
                                        41L,
                                        7L,
                                        1,
                                        "POST",
                                        "/api/todos",
                                        "할 일 추가",
                                        null,
                                        "[]",
                                        true,
                                        "flow-unit-v1",
                                        "mock",
                                        null,
                                        "ROUTE",
                                        "DONE",
                                        null)));
        given(fullRunService.snapshot(anyLong()))
                .willReturn(
                        Optional.of(new FullRunService.Snapshot("DONE", Map.of("FLOWS", "DONE"))));

        var off = service(false).list(AnalysisViewer.member(1L), 7L);
        var on = service(true).list(AnalysisViewer.member(1L), 7L);

        assertThat(off.ui()).isEqualTo("CLASSIC");
        assertThat(off.units()).hasSize(1);
        assertThat(on.ui()).isEqualTo("FLOW_UNITS");
        assertThat(on.status()).isEqualTo("DONE");
        // 스위치가 꺼지면 학습 길도 지금(UX-7) 그대로다 (AC20)
        assertThat(service(false).firstOpenUnit(AnalysisViewer.member(1L), analysis())).isEmpty();
    }
}
