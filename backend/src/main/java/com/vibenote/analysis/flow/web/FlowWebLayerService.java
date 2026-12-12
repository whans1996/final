package com.vibenote.analysis.flow.web;

import com.vibenote.analysis.AnalysisDeletedEvent;
import com.vibenote.analysis.AnalysisFileSelectionChangedEvent;
import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.explain.ApiEndpoint;
import com.vibenote.analysis.flow.FileLinks;
import com.vibenote.analysis.flow.FlowEvidenceGrader;
import com.vibenote.analysis.flow.FlowMapper;
import com.vibenote.analysis.flow.FlowProperties;
import com.vibenote.analysis.flow.FlowResponse;
import com.vibenote.analysis.flow.FlowStatus;
import com.vibenote.analysis.flow.FlowStep;
import com.vibenote.analysis.flow.SymbolLocator;
import com.vibenote.analysis.flow.SymbolRange;
import com.vibenote.analysis.structure.AnalysisStructureResponse;
import com.vibenote.analysis.structure.StructureService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
 *
 * <p>WP-5 AC1·AC2: 같은 자리에서 단계마다 symbol 선언 줄 범위와 근거 등급({@link FlowEvidenceGrader})도 붙인다. 구조 간선(이어짐)과
 * 찾은 줄 범위는 웹 근거와 같은 분석 id LRU 항목에 둔다. 구조를 계산하지 못하거나 작업 예산을 다 쓰면 이어짐을 모르는 것으로 보고(2단계부터 AI) 캐시하지 않는다.
 * 저장된 steps JSON은 바꾸지 않는다.
 */
@Service
public class FlowWebLayerService {

    private static final Logger log = LoggerFactory.getLogger(FlowWebLayerService.class);

    private final AnalysisService analysisService;
    private final StructureService structureService;
    private final FlowMapper flowMapper;
    private final Map<Long, FlowFacts> cache;

    /**
     * 분석 id → ("fileId symbol" → 찾은 줄 범위, 못 찾으면 empty). DONE 분석의 파일은 바뀌지 않으므로 구조 계산 실패·예산 초과와 상관없이
     * 캐시한다 (구조 캐시와 떼어 둔다, WP-5 리뷰: 실패 때마다 원문을 다시 읽고 파싱하지 않게).
     */
    private final Map<Long, Map<String, Optional<SymbolRange>>> rangeCache;

    private final Map<Long, CompletableFuture<FlowFacts>> running = new ConcurrentHashMap<>();

    /** 비우기 세대 (#439, {@code StructureCache}와 같은 방식). cache를 잡고 다룬다. */
    private long generation;

    /**
     * 분석 하나의 근거 (캐시 항목).
     *
     * @param web 웹 바깥 층 근거. 개요에 API 목록이 없으면 null
     * @param links 구조 간선으로 이어진 파일. 작업 예산을 다 써 모르면 null
     */
    private record FlowFacts(WebFacts web, FileLinks links) {}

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
                    protected boolean removeEldestEntry(Map.Entry<Long, FlowFacts> eldest) {
                        return size() > size;
                    }
                };
        this.rangeCache =
                new LinkedHashMap<>(16, 0.75f, true) {
                    @Override
                    protected boolean removeEldestEntry(
                            Map.Entry<Long, Map<String, Optional<SymbolRange>>> eldest) {
                        return size() > size;
                    }
                };
    }

    /**
     * DONE 흐름마다 웹 바깥 층을 붙인 응답. DONE 흐름이 없으면 아무것도 계산하지 않는다. 열람 권한은 호출자가 이미 확인했다.
     *
     * <p>#468: 웹 근거는 보는 사람에 맞춘다. 주인에게는 선별 밖 파일 근거에도 fileId가 있고, 남(비회원 포함)에게는 선별 밖 파일 근거를 빼며 근거가 남지
     * 않은 단계는 싣지 않는다. 캐시(분석 단위)는 보는 사람과 무관한 값만 둔다.
     *
     * @param viewerId 보는 회원 id. 비회원이면 null
     * @return 같은 순서의 응답. 계산하지 못하면 받은 그대로
     */
    public List<FlowResponse> attach(long analysisId, Long viewerId, List<FlowResponse> responses) {
        if (responses.stream().noneMatch(FlowWebLayerService::done)) {
            return responses;
        }
        AnalysisOverview overview = null;
        FlowFacts facts = null;
        boolean owner = false;
        // 이 조회에서 선별 파일 원문은 한 번만 읽는다 (웹 근거). 줄 범위는 단계 파일만 따로 읽는다 (AC31)
        SelectedFiles files = new SelectedFiles(analysisId);
        try {
            Optional<AnalysisDetail> analysis = flowMapper.findAnalysis(analysisId);
            overview = analysis.map(AnalysisDetail::getOverview).orElse(null);
            owner =
                    viewerId != null
                            && analysis.map(a -> viewerId.equals(a.getUserId())).orElse(false);
            facts = facts(analysisId, overview, files);
        } catch (RuntimeException e) {
            // AC9: 구조 계산 자리 없음(ANALYSIS_007)·예상하지 못한 오류여도 흐름 조회는 그대로 준다 (근거 등급은 이어짐을 모르는 AI)
            log.warn("실행 흐름 근거를 계산하지 못함 analysisId={}: {}", analysisId, e.toString());
        }
        Ranges ranges = new Ranges(rangeMemo(analysisId), () -> stepFiles(analysisId, responses));
        FileLinks links = facts == null ? null : facts.links();
        WebFacts web = facts == null ? null : facts.web();
        Map<String, Long> controllers = new HashMap<>();
        if (web != null) {
            for (ApiEndpoint api : overview.apis()) {
                controllers.putIfAbsent(api.method() + " " + api.path(), api.fileId());
            }
        }
        Map<String, Long> conceptIds = Map.of();
        if (web != null) {
            try {
                conceptIds = conceptIds();
            } catch (RuntimeException e) {
                // W-1 AC9: 개념 카드 조회가 실패해도 흐름 조회는 막지 않는다 (webLayer만 뺀다, Codex #434)
                log.warn("웹 바깥 층 개념 카드를 읽지 못함 analysisId={}: {}", analysisId, e.toString());
                web = null;
            }
        }
        List<FlowResponse> out = new ArrayList<>(responses.size());
        for (FlowResponse response : responses) {
            if (!done(response)) {
                out.add(response);
                continue;
            }
            List<FlowStep> steps = gradeSafely(analysisId, response.steps(), ranges, links);
            FlowResponse graded = response.withSteps(steps);
            if (web != null) {
                try {
                    graded =
                            graded.withWebLayer(
                                    WebLayerBuilder.scope(
                                            WebLayerBuilder.build(
                                                    response.method(),
                                                    response.path(),
                                                    response.scenario(),
                                                    controllers.get(
                                                            response.method()
                                                                    + " "
                                                                    + response.path()),
                                                    steps,
                                                    web,
                                                    conceptIds),
                                            owner,
                                            web));
                } catch (RuntimeException e) {
                    log.warn(
                            "웹 바깥 층을 만들지 못함 analysisId={} flowId={}: {}",
                            analysisId,
                            response.id(),
                            e.toString());
                }
            }
            out.add(graded);
        }
        return out;
    }

    /** 근거 계산이 실패해도 흐름 조회는 막지 않는다 (단계는 저장된 그대로). */
    private List<FlowStep> gradeSafely(
            long analysisId, List<FlowStep> steps, Ranges ranges, FileLinks links) {
        try {
            return FlowEvidenceGrader.grade(steps, ranges::find, links);
        } catch (RuntimeException e) {
            log.warn("실행 흐름 단계 근거를 판정하지 못함 analysisId={}: {}", analysisId, e.toString());
            return steps;
        }
    }

    /**
     * 이 조회의 DONE 흐름 단계가 가리키는 파일(선별 여부와 상관없음). 주인에게는 분석에서 뺀 파일도 흐름 근거가 그대로 보인다 (WP-5 AC31, 남에게는
     * FlowStepScope가 그 단계의 fileId를 지운다, #468).
     */
    private List<AnalysisFile> stepFiles(long analysisId, List<FlowResponse> responses) {
        java.util.Set<Long> ids = new java.util.TreeSet<>();
        for (FlowResponse response : responses) {
            if (done(response)) {
                for (FlowStep step : response.steps()) {
                    if (step.fileId() != null) {
                        ids.add(step.fileId());
                    }
                }
            }
        }
        return analysisService.findFilesByIds(analysisId, ids);
    }

    /**
     * 단계 symbol의 줄 범위 (WP-5 AC1). 캐시에 없는 것이 처음 나오면 단계 파일 원문을 한 번만 읽는다 (단계의 fileId는 만들 때 선별 파일에만
     * 붙지만(FlowResponseParser), 뒤에 분석에서 빼도 원문은 그대로라 선별 여부와 상관없이 읽는다, AC31).
     */
    private static final class Ranges {
        private final Map<String, Optional<SymbolRange>> memo;
        private final java.util.function.Supplier<List<AnalysisFile>> source;
        private Map<Long, AnalysisFile> files;

        Ranges(
                Map<String, Optional<SymbolRange>> memo,
                java.util.function.Supplier<List<AnalysisFile>> source) {
            this.memo = memo;
            this.source = source;
        }

        SymbolRange find(long fileId, String symbol) {
            String key = fileId + " " + symbol;
            Optional<SymbolRange> cached = memo.get(key);
            if (cached != null) {
                return cached.orElse(null);
            }
            if (files == null) {
                files = new HashMap<>();
                source.get().forEach(f -> files.put(f.getId(), f));
            }
            AnalysisFile file = files.get(fileId);
            Optional<SymbolRange> range =
                    Optional.ofNullable(
                            file == null
                                    ? null
                                    : SymbolLocator.locate(
                                            file.getContent(), symbol, file.getPath()));
            memo.put(key, range);
            return range.orElse(null);
        }
    }

    private static boolean done(FlowResponse response) {
        return response.status() == FlowStatus.DONE && response.steps() != null;
    }

    /** 한 조회 안에서 선별 파일 목록을 처음 필요할 때 한 번만 읽는다. */
    private final class SelectedFiles {
        private final long analysisId;
        private List<AnalysisFile> list;

        SelectedFiles(long analysisId) {
            this.analysisId = analysisId;
        }

        List<AnalysisFile> get() {
            if (list == null) {
                list = analysisService.findFiles(analysisId);
            }
            return list;
        }
    }

    private Map<String, Optional<SymbolRange>> rangeMemo(long analysisId) {
        synchronized (rangeCache) {
            return rangeCache.computeIfAbsent(analysisId, id -> new ConcurrentHashMap<>());
        }
    }

    private FlowFacts facts(long analysisId, AnalysisOverview overview, SelectedFiles selected) {
        FlowFacts cached = cached(analysisId);
        if (cached != null) {
            return cached;
        }
        CompletableFuture<FlowFacts> mine = new CompletableFuture<>();
        CompletableFuture<FlowFacts> other = running.putIfAbsent(analysisId, mine);
        if (other != null) {
            return await(other);
        }
        try {
            // 첫 확인과 등록 사이에 다른 요청이 계산을 마쳤을 수 있다
            FlowFacts facts = cached(analysisId);
            if (facts == null) {
                long started;
                synchronized (cache) {
                    started = generation;
                }
                AnalysisStructureResponse structure =
                        structureService.forDoneAnalysis(analysisId, overview);
                WebFacts web = null;
                if (overview != null && overview.apis() != null) {
                    List<AnalysisFile> files = new ArrayList<>(selected.get());
                    files.addAll(analysisService.findControllerFiles(analysisId));
                    // #462: 실패 흐름의 "오류 응답" 단계 근거 (선별 밖이어도 경로·줄)
                    files.addAll(analysisService.findAdviceFiles(analysisId));
                    web = WebFactsReader.read(files, structure.httpCalls());
                }
                // 작업 예산을 다 쓴 구조는 간선·FE 호출을 덜 찾았을 수 있어 이어짐을 모르는 것으로 본다 (WP-5 AC2)
                FileLinks links =
                        structure.budgetExhausted() ? null : FileLinks.of(structure.edges());
                facts = new FlowFacts(web, links);
                // 그런 구조로 만든 근거는 시간에 따라 달라지므로 캐시하지 않는다 (구조 캐시와 같은 기준)
                if (!structure.budgetExhausted()) {
                    synchronized (cache) {
                        // #439: 계산 중에 비우기가 있었으면 옛 선별로 만든 근거라 넣지 않는다
                        if (generation == started) {
                            cache.put(analysisId, facts);
                        }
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

    /**
     * 파일을 분석에 넣거나 빼면 구조 간선(흐름 단계 등급, WP-5 AC2)이 바뀌므로 커밋 뒤 비운다 (WP-5 AC30). 줄 범위는 선별 여부와 상관없이 원문으로
     * 찾으므로 그대로 둔다 (AC31).
     */
    // #439 리뷰: 구조 캐시(0)를 웹 근거 캐시(10)보다 먼저 비워, 새 웹 근거 계산이 옛 구조를 받지 않게 한다
    @org.springframework.core.annotation.Order(10)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void evict(AnalysisFileSelectionChangedEvent event) {
        synchronized (cache) {
            generation++;
            cache.remove(event.analysisId());
        }
        running.remove(event.analysisId());
    }

    /** 삭제가 커밋되면 비운다. 그 전에 시작한 계산이 뒤늦게 넣어도 열람 확인이 404로 막고, 크기 상한이 결국 밀어낸다. */
    // #439 리뷰: 구조 캐시(0)를 웹 근거 캐시(10)보다 먼저 비워, 새 웹 근거 계산이 옛 구조를 받지 않게 한다
    @org.springframework.core.annotation.Order(10)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void evict(AnalysisDeletedEvent event) {
        synchronized (cache) {
            generation++;
            cache.remove(event.analysisId());
        }
        running.remove(event.analysisId());
        synchronized (rangeCache) {
            rangeCache.remove(event.analysisId());
        }
    }

    private FlowFacts cached(long analysisId) {
        synchronized (cache) {
            return cache.get(analysisId);
        }
    }

    private static FlowFacts await(CompletableFuture<FlowFacts> other) {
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
