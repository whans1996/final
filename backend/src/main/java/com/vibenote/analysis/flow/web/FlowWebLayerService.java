package com.vibenote.analysis.flow.web;

import com.vibenote.analysis.AnalysisDeletedEvent;
import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.explain.ApiEndpoint;
import com.vibenote.analysis.flow.FlowMapper;
import com.vibenote.analysis.flow.FlowProperties;
import com.vibenote.analysis.flow.FlowResponse;
import com.vibenote.analysis.flow.FlowStatus;
import com.vibenote.analysis.structure.AnalysisStructureResponse;
import com.vibenote.analysis.structure.StructureService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 실행 흐름 응답에 웹 바깥 층을 붙인다 (W-1 5.3절). 근거 계산은 CPU 작업이라 트랜잭션 밖(컨트롤러가 서비스 응답 뒤에 부름)에서 하고, DONE 분석의 파일은
 * 바뀌지 않으므로 분석 id별로 메모리에 둔다 (AC10). 같은 분석을 동시에 조회하면 근거는 한 번만 계산하고 나머지는 그 결과를 기다린다(3초 폴링이 겹쳐도 파일 원문을
 * 여러 번 읽지 않게). 계산하지 못하면 흐름 조회를 막지 않고 webLayer를 null로 둔다 (AC9).
 */
@Service
public class FlowWebLayerService {

    private static final Logger log = LoggerFactory.getLogger(FlowWebLayerService.class);

    private final AnalysisService analysisService;
    private final StructureService structureService;
    private final FlowMapper flowMapper;
    private final Map<Long, WebFacts> cache;
    private final Map<Long, CompletableFuture<WebFacts>> running = new ConcurrentHashMap<>();

    public FlowWebLayerService(
            AnalysisService analysisService,
            StructureService structureService,
            FlowMapper flowMapper,
            FlowProperties properties) {
        this.analysisService = analysisService;
        this.structureService = structureService;
        this.flowMapper = flowMapper;
        int size = Math.max(0, properties.webCacheSize());
        this.cache =
                new LinkedHashMap<>(16, 0.75f, true) {
                    @Override
                    protected boolean removeEldestEntry(Map.Entry<Long, WebFacts> eldest) {
                        return size() > size;
                    }
                };
    }

    /**
     * DONE 흐름마다 웹 바깥 층을 붙인 응답. DONE 흐름이 없으면 아무것도 계산하지 않는다. 열람 권한은 호출자가 이미 확인했다.
     *
     * @return 같은 순서의 응답. 계산하지 못하면 받은 그대로
     */
    public List<FlowResponse> attach(long analysisId, List<FlowResponse> responses) {
        if (responses.stream().noneMatch(FlowWebLayerService::done)) {
            return responses;
        }
        try {
            AnalysisOverview overview =
                    flowMapper
                            .findAnalysis(analysisId)
                            .map(AnalysisDetail::getOverview)
                            .orElse(null);
            if (overview == null || overview.apis() == null) {
                return responses;
            }
            Map<String, Long> controllers = new HashMap<>();
            for (ApiEndpoint api : overview.apis()) {
                controllers.putIfAbsent(api.method() + " " + api.path(), api.fileId());
            }
            WebFacts facts = facts(analysisId, overview);
            Map<String, Long> conceptIds = conceptIds();
            List<FlowResponse> out = new ArrayList<>(responses.size());
            for (FlowResponse response : responses) {
                if (!done(response)) {
                    out.add(response);
                    continue;
                }
                out.add(
                        response.withWebLayer(
                                WebLayerBuilder.build(
                                        response.method(),
                                        response.path(),
                                        controllers.get(response.method() + " " + response.path()),
                                        response.steps(),
                                        facts,
                                        conceptIds)));
            }
            return out;
        } catch (RuntimeException e) {
            // AC9: 구조 계산 자리 없음(ANALYSIS_007)·예상하지 못한 오류여도 흐름 조회는 그대로 준다
            log.warn("실행 흐름 웹 바깥 층을 계산하지 못함 analysisId={}: {}", analysisId, e.toString());
            return responses;
        }
    }

    private static boolean done(FlowResponse response) {
        return response.status() == FlowStatus.DONE && response.steps() != null;
    }

    private WebFacts facts(long analysisId, AnalysisOverview overview) {
        WebFacts cached = cached(analysisId);
        if (cached != null) {
            return cached;
        }
        CompletableFuture<WebFacts> mine = new CompletableFuture<>();
        CompletableFuture<WebFacts> other = running.putIfAbsent(analysisId, mine);
        if (other != null) {
            return await(other);
        }
        try {
            // 첫 확인과 등록 사이에 다른 요청이 계산을 마쳤을 수 있다
            WebFacts facts = cached(analysisId);
            if (facts == null) {
                AnalysisStructureResponse structure =
                        structureService.forDoneAnalysis(analysisId, overview);
                List<AnalysisFile> files = new ArrayList<>(analysisService.findFiles(analysisId));
                files.addAll(analysisService.findControllerFiles(analysisId));
                facts = WebFactsReader.read(files, structure.httpCalls());
                // 작업 예산을 다 쓴 구조는 FE 호출을 덜 찾았을 수 있고 시간에 따라 달라지므로 근거도 캐시하지 않는다 (구조 캐시와 같은 기준)
                if (!structure.budgetExhausted()) {
                    synchronized (cache) {
                        cache.put(analysisId, facts);
                    }
                }
            }
            mine.complete(facts);
            return facts;
        } catch (RuntimeException | Error e) {
            mine.completeExceptionally(e);
            throw e;
        } finally {
            // 결과를 넣은 뒤에 지운다: 새 요청은 계산 중 표시나 캐시 중 하나를 본다
            running.remove(analysisId, mine);
        }
    }

    /** 삭제가 커밋되면 비운다. 그 전에 시작한 계산이 뒤늦게 넣어도 열람 확인이 404로 막고, 크기 상한이 결국 밀어낸다. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void evict(AnalysisDeletedEvent event) {
        synchronized (cache) {
            cache.remove(event.analysisId());
        }
    }

    private WebFacts cached(long analysisId) {
        synchronized (cache) {
            return cache.get(analysisId);
        }
    }

    private static WebFacts await(CompletableFuture<WebFacts> other) {
        try {
            return other.join();
        } catch (CompletionException e) {
            if (e.getCause() instanceof RuntimeException r) {
                throw r;
            }
            throw e;
        }
    }

    /** 관리자가 카드를 숨기면 바로 빠지도록 캐시하지 않는다 (AC8). */
    private Map<String, Long> conceptIds() {
        Map<String, Long> ids = new HashMap<>();
        for (WebConcept concept : flowMapper.findPublishedConcepts(WebConceptNames.all())) {
            ids.put(concept.name(), concept.id());
        }
        return ids;
    }
}
