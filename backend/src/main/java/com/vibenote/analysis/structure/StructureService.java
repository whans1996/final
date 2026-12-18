package com.vibenote.analysis.structure;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.explain.ApiDetector;
import com.vibenote.analysis.explain.ApiEndpoint;
import com.vibenote.analysis.flow.FileSymbol;
import com.vibenote.analysis.flow.FileSymbols;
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
    private final StructureAnalyzer allAnalyzer;
    private final StructureCache cache;
    private final int allMaxNodes;
    private final int allMaxEdges;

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
        // scope=all은 간선을 노드를 자른 뒤에 자르므로 계산 때는 자르지 않는다
        this.allAnalyzer =
                new StructureAnalyzer(
                        Integer.MAX_VALUE,
                        properties.maxUnresolved(),
                        properties.maxWorkSteps(),
                        properties.allMaxWorkTime());
        this.allMaxNodes = properties.allMaxNodes();
        this.allMaxEdges = properties.allMaxEdges();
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
        return get(viewer, analysisId, StructureScope.SELECTED);
    }

    /**
     * 범위를 골라 본다 (WP-5 AC15). {@code ALL}은 주인에게만 인덱스 파일 전체를 주고, 남·비회원은 선별 파일만 준다 (WP-1 공개 범위: 선별 밖
     * 파일은 남에게 보이지 않는다).
     */
    public AnalysisStructureResponse get(
            AnalysisViewer viewer, long analysisId, StructureScope scope) {
        AnalysisDetail analysis = analysisService.checkViewableDetail(viewer, analysisId);
        AnalysisOverview overview = analysis.getOverview();
        if (scope == StructureScope.ALL && viewer.isOwnerOf(analysis.getUserId())) {
            if (analysis.getStatus() == AnalysisStatus.DONE) {
                return cache.get(
                        analysisId, StructureScope.ALL, () -> computeAll(analysisId, overview));
            }
            return cache.compute(() -> computeAll(analysisId, overview));
        }
        if (analysis.getStatus() == AnalysisStatus.DONE) {
            return cache.get(analysisId, () -> compute(analysisId, overview));
        }
        return cache.compute(() -> compute(analysisId, overview));
    }

    /** 코드 지도 메서드 단계의 파일 선언 목록 (WP-5 AC16). 권한은 파일 하나 조회와 같다 (선별 밖 파일은 주인만). */
    public List<FileSymbol> fileSymbols(AnalysisViewer viewer, long analysisId, long fileId) {
        AnalysisFile file = analysisService.findViewableFile(viewer, analysisId, fileId);
        return FileSymbols.list(file.getContent(), file.getPath());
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
     * 인덱스 파일 전체의 구조 (WP-5 AC15). 간선은 전체 파일 사이에서 계산하고 노드·간선을 상한까지 자른다. context-path는 선별 파일에서만 읽는다
     * (테스트 설정 파일이 섞이지 않게).
     */
    private Computed computeAll(long analysisId, AnalysisOverview overview) {
        List<AnalysisFile> files = analysisService.findStructureFiles(analysisId);
        List<ApiEndpoint> apis = overview == null ? null : overview.apis();
        List<AnalysisFile> apiFiles =
                apis == null ? List.of() : analysisService.findControllerFiles(analysisId);
        WorkBudget budget = allAnalyzer.newBudget();
        AnalysisStructureResponse full =
                analyze(
                        allAnalyzer,
                        files,
                        ContextPathReader.read(
                                files.stream().filter(AnalysisFile::isSelected).toList()),
                        apiFiles,
                        apis,
                        budget);
        // 예산을 다 쓴 결과도 잠깐은 다시 쓴다 (주인이 탭을 열 때마다 큰 저장소 전체를 다시 계산하지 않게)
        return new Computed(
                StructureScope.limit(full, allMaxNodes, allMaxEdges), !budget.exhausted(), true);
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
        return analyze(analyzer, files, ContextPathReader.read(files), apiFiles, apis, budget);
    }

    /** context-path를 따로 받는다 (scope=all). */
    static AnalysisStructureResponse analyze(
            StructureAnalyzer analyzer,
            List<AnalysisFile> files,
            String contextPath,
            List<AnalysisFile> apiFiles,
            List<ApiEndpoint> apis,
            WorkBudget budget) {
        // 개요의 API 목록은 apiFiles로 탐지한 것이다. 잘렸거나 건너뛴 매핑이 있었는지, 다른 파일의 같은 method+path를
        // 목록에서 뺐는지(#122)는 다시 훑어 안다
        boolean incomplete = false;
        if (apis != null) {
            ApiDetector.Detection detection = ApiDetector.scan(apiFiles);
            incomplete = detection.incomplete();
            if (!detection.duplicates().isEmpty() || !detection.unprefixed().isEmpty()) {
                // 저장된 개요에 같은 method+path가 있을 때만 덧붙인다. 없으면 중복만 유일한 후보가 되어 틀린 간선을 확정한다.
                // #436 리뷰: 다시 훑은 목록(접두를 아는 라우트가 남는다)도 같이 합친 뒤 접두를 모르는 것을 뺀다. 저장된 목록이 접두를
                // 모르는 라우트를 남겼어도 같은 method+path의 맞는 라우트가 사라지지 않는다
                Set<String> keys = new HashSet<>();
                apis.forEach(api -> keys.add(api.method() + " " + api.path()));
                java.util.LinkedHashSet<ApiEndpoint> merged = new java.util.LinkedHashSet<>(apis);
                java.util.stream.Stream.concat(
                                detection.apis().stream(), detection.duplicates().stream())
                        .filter(d -> keys.contains(d.method() + " " + d.path()))
                        .forEach(merged::add);
                // 접두를 정하지 못한 Express 라우터의 라우트는 실제 URL과 달라 HTTP 간선 후보로 쓰지 않는다 (목록에는 남는다)
                apis = detection.withoutUnprefixed(new ArrayList<>(merged));
            }
        }
        return analyzer.analyze(files, apis, contextPath, incomplete, budget);
    }
}
