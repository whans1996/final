package com.vibenote.analysis.structure;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.explain.ApiDetector;
import com.vibenote.analysis.explain.ApiEndpoint;
import com.vibenote.analysis.structure.StructureCache.Computed;
import com.vibenote.analysis.structure.http.ContextPathReader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * 분석 구조 그래프 조회 (F-21a AC12·AC13). 결과는 DB에 저장하지 않고 요청 때 계산한다. DONE 분석은 {@link StructureCache}에 두고 다시
 * 쓴다 (5.3절 4).
 */
@Service
public class StructureService {

    private final AnalysisService analysisService;
    private final StructureAnalyzer analyzer;
    private final StructureCache cache;

    public StructureService(
            AnalysisService analysisService, StructureProperties properties, StructureCache cache) {
        this.analysisService = analysisService;
        this.cache = cache;
        this.analyzer =
                new StructureAnalyzer(
                        properties.maxEdges(),
                        properties.maxUnresolved(),
                        properties.maxWorkSteps(),
                        properties.maxWorkTime());
    }

    /**
     * 볼 수 없으면 ANALYSIS_404 (캐시에 있어도 매 요청 확인한다). 개요가 없으면(진행 중) HTTP 판정을 건너뛴다. 동시 계산 자리를 기다려도 나지 않으면
     * ANALYSIS_007. 계산은 CPU만 쓰므로 트랜잭션으로 감싸지 않는다 (계산하는 동안 DB 커넥션을 잡지 않게). 확인과 파일 조회 사이에 분석이 지워지면 파일이
     * 없는 것과 같다.
     */
    public AnalysisStructureResponse get(long userId, long analysisId) {
        return get(AnalysisViewer.member(userId), analysisId);
    }

    /** 비회원도 받는 공개 GET (WP-1 AC4). 비회원은 공개·DONE 분석만 본다. */
    public AnalysisStructureResponse get(AnalysisViewer viewer, long analysisId) {
        AnalysisDetail analysis = analysisService.checkViewableDetail(viewer, analysisId);
        AnalysisOverview overview = analysis.getOverview();
        if (analysis.getStatus() == AnalysisStatus.DONE) {
            return cache.get(analysisId, () -> compute(analysisId, overview));
        }
        return cache.compute(() -> compute(analysisId, overview));
    }

    /**
     * 실행 흐름 웹 바깥 층(W-1 5.3절)이 쓰는 DONE 분석의 구조. 열람 권한은 호출자가 이미 확인했다. 구조 탭과 같은 캐시·동시 계산 상한을 쓴다(자리가 나지
     * 않으면 ANALYSIS_007).
     */
    public AnalysisStructureResponse forDoneAnalysis(long analysisId, AnalysisOverview overview) {
        return cache.get(analysisId, () -> compute(analysisId, overview));
    }

    /** 자리를 얻은 뒤에 파일을 읽고 예산을 만든다. 예산을 다 쓴 결과(시간에 따라 달라질 수 있음)는 캐시하지 않는다. */
    private Computed compute(long analysisId, AnalysisOverview overview) {
        var files = analysisService.findFiles(analysisId);
        List<ApiEndpoint> apis = overview == null ? null : overview.apis();
        List<AnalysisFile> apiFiles =
                apis == null ? List.of() : analysisService.findControllerFiles(analysisId);
        WorkBudget budget = analyzer.newBudget();
        AnalysisStructureResponse response = analyze(analyzer, files, apiFiles, apis, budget);
        return new Computed(response, !budget.exhausted());
    }

    /**
     * 선별 파일과 개요의 API 목록으로 구조를 계산한다. 서비스와 평가 러너(SD-1 AC1, 보고서 {@code structure})가 같은 경로를 쓴다.
     *
     * @param files 선별 파일 (구조 노드)
     * @param apiFiles 개요의 API를 탐지한 controller 파일(선별 밖 포함, F-26b 5.5절). 잘림·중복을 다시 훑는 데 쓴다. 다른 layer가
     *     섞여도 controller만 본다
     * @param apis 개요의 API 목록. 개요가 없으면(진행 중) null이고 HTTP 판정을 건너뛴다
     */
    public static AnalysisStructureResponse analyze(
            StructureAnalyzer analyzer,
            List<AnalysisFile> files,
            List<AnalysisFile> apiFiles,
            List<ApiEndpoint> apis,
            WorkBudget budget) {
        // 개요의 API 목록은 apiFiles로 탐지한 것이다. 잘렸거나 건너뛴 매핑이 있었는지, 다른 파일의 같은 method+path를
        // 목록에서 뺐는지(#122)는 다시 훑어 안다
        boolean incomplete = false;
        if (apis != null) {
            ApiDetector.Detection detection = ApiDetector.scan(apiFiles);
            incomplete = detection.incomplete();
            if (!detection.duplicates().isEmpty()) {
                // 저장된 개요에 같은 method+path가 있을 때만 덧붙인다. 없으면 중복만 유일한 후보가 되어 틀린 간선을 확정한다
                Set<String> keys = new HashSet<>();
                apis.forEach(api -> keys.add(api.method() + " " + api.path()));
                List<ApiEndpoint> merged = new ArrayList<>(apis);
                detection.duplicates().stream()
                        .filter(d -> keys.contains(d.method() + " " + d.path()))
                        .forEach(merged::add);
                apis = merged;
            }
        }
        return analyzer.analyze(files, apis, ContextPathReader.read(files), incomplete, budget);
    }
}
