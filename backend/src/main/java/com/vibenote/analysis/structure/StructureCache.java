package com.vibenote.analysis.structure;

import com.vibenote.analysis.AnalysisDeletedEvent;
import com.vibenote.analysis.AnalysisFileExplainedEvent;
import com.vibenote.analysis.AnalysisFileSelectionChangedEvent;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 구조 계산 결과 캐시와 동시 계산 상한 (F-21a 5.3절 4). 분석 id 단위로 메모리에만 둔다 (DB 저장 없음).
 *
 * <p>DONE 분석의 선별 파일·역할·개요는 바뀌지 않으므로(요청 시 파일 설명이 저장되면 그 분석만 비운다)(파일은 SELECTING, 역할·개요는 EXPLAINING 때
 * 쓰고 그 뒤에는 삭제만 있다) 결과를 그대로 다시 쓴다. 같은 분석을 동시에 요청하면 계산은 하나만 하고 나머지는 그 결과를 기다린다. 계산은 전체에서 {@code
 * maxConcurrent}개까지만 하고, {@code queueTimeout} 안에 자리가 나지 않으면 ANALYSIS_007이다. 열람 권한은 캐시와 상관없이 호출자가 매
 * 요청 확인한다.
 */
@Component
public class StructureCache {

    /**
     * 계산 결과. cacheable이 거짓(작업 예산을 다 씀 등)이면 응답만 하고 캐시에 두지 않는다. keepBriefly면 캐시하지 않는 결과도 {@link
     * #BRIEF} 동안은 다시 쓴다 (WP-5 AC15 scope=all: 큰 저장소에서 예산을 다 써도 탭을 열 때마다 최대 3초 계산·동시 계산 자리를 잡지 않게).
     */
    public record Computed(
            AnalysisStructureResponse response, boolean cacheable, boolean keepBriefly) {
        public Computed(AnalysisStructureResponse response, boolean cacheable) {
            this(response, cacheable, false);
        }
    }

    /** 예산을 다 쓴 scope=all 결과를 다시 쓰는 시간. 지나면 다음 요청이 다시 계산한다(그때는 덜 바쁠 수 있다). */
    static final Duration BRIEF = Duration.ofSeconds(60);

    /** 분석 id와 범위 (WP-5 AC15: 범위마다 따로 둔다). */
    private record Key(long analysisId, StructureScope scope) {}

    private final Map<Key, AnalysisStructureResponse> results;

    /** 잠깐만 두는 결과의 만료 시각(System.nanoTime). results를 잡고 다룬다. */
    private final Map<Key, Long> briefUntil = new HashMap<>();

    private final Duration brief;
    private final Map<Key, CompletableFuture<AnalysisStructureResponse>> running =
            new ConcurrentHashMap<>();
    private final Semaphore permits;

    /**
     * 비우기 세대 (#439). 비울 때마다 1 늘린다. 계산 시작 때 읽은 값과 넣기 직전 값이 다르면 그 사이 비우기가 있었으므로 결과를 넣지 않는다(옛 선별·설명으로
     * 계산했을 수 있다). 분석마다 두지 않고 하나로 두어 크기가 자라지 않는다. 다른 분석의 비우기와 겹쳐 한 번 덜 캐시될 뿐이다. results를 잡고 다룬다.
     */
    private long generation;

    private final Duration queueTimeout;

    @Autowired
    public StructureCache(StructureProperties properties) {
        this(properties, BRIEF);
    }

    StructureCache(StructureProperties properties, Duration brief) {
        this.brief = brief;
        int size = Math.max(0, properties.cacheSize());
        this.results =
                new LinkedHashMap<>(16, 0.75f, true) {
                    @Override
                    protected boolean removeEldestEntry(
                            Map.Entry<Key, AnalysisStructureResponse> eldest) {
                        if (size() > size) {
                            briefUntil.remove(eldest.getKey());
                            return true;
                        }
                        return false;
                    }
                };
        this.permits = new Semaphore(Math.max(1, properties.maxConcurrent()), true);
        this.queueTimeout = properties.queueTimeout();
    }

    /**
     * DONE 분석의 결과. 캐시에 있으면 그것을, 같은 분석을 계산 중이면 그 결과를 기다려 주고, 아니면 동시 계산 상한 안에서 계산해 cacheable이면 넣는다.
     * 계산이 예외로 끝나면 기다리던 요청도 같은 예외다.
     */
    public AnalysisStructureResponse get(long analysisId, Supplier<Computed> compute) {
        return get(analysisId, StructureScope.SELECTED, compute);
    }

    /** 범위별 DONE 분석 결과 (WP-5 AC15). 범위마다 캐시·계산 중 표시를 따로 둔다. */
    public AnalysisStructureResponse get(
            long analysisId, StructureScope scope, Supplier<Computed> compute) {
        Key key = new Key(analysisId, scope);
        AnalysisStructureResponse cached = cached(key);
        if (cached != null) {
            return cached;
        }
        CompletableFuture<AnalysisStructureResponse> mine = new CompletableFuture<>();
        CompletableFuture<AnalysisStructureResponse> other = running.putIfAbsent(key, mine);
        if (other != null) {
            return await(other);
        }
        try {
            // 첫 확인과 등록 사이에 다른 요청이 계산을 마쳤을 수 있다
            AnalysisStructureResponse response = cached(key);
            if (response == null) {
                long started = generation();
                Computed computed = limited(compute);
                response = computed.response();
                synchronized (results) {
                    if (generation != started) {
                        // #439: 계산 중에 비우기가 있었다. 이 응답은 돌려주되 캐시에는 넣지 않는다
                    } else if (computed.cacheable()) {
                        results.put(key, response);
                        briefUntil.remove(key);
                    } else if (computed.keepBriefly() && brief.isPositive()) {
                        results.put(key, response);
                        briefUntil.put(key, System.nanoTime() + brief.toNanos());
                    }
                }
            }
            mine.complete(response);
            return response;
        } catch (RuntimeException | Error e) {
            mine.completeExceptionally(e);
            throw e;
        } finally {
            // 결과를 넣은 뒤에 지운다: 새 요청은 계산 중 표시나 캐시 중 하나를 본다
            running.remove(key, mine);
        }
    }

    /** 캐시 없이 동시 계산 상한 안에서만 계산한다 (진행 중·실패한 분석). */
    public AnalysisStructureResponse compute(Supplier<Computed> compute) {
        return limited(compute).response();
    }

    /** 삭제가 커밋되면 비운다. 그 전에 시작한 계산이 뒤늦게 넣어도 열람 확인이 404로 막고, 크기 상한이 결국 밀어낸다. */
    // #439 리뷰: 구조 캐시(0)를 웹 근거 캐시(10)보다 먼저 비워, 새 웹 근거 계산이 옛 구조를 받지 않게 한다
    @org.springframework.core.annotation.Order(0)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void evict(AnalysisDeletedEvent event) {
        synchronized (results) {
            evictAll(event.analysisId());
        }
    }

    /** 요청 시 파일 설명이 저장되면 그 분석의 노드 역할·요약이 바뀌므로 커밋 뒤 비운다 (WP-5 AC4, Codex #434). */
    // #439 리뷰: 구조 캐시(0)를 웹 근거 캐시(10)보다 먼저 비워, 새 웹 근거 계산이 옛 구조를 받지 않게 한다
    @org.springframework.core.annotation.Order(0)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void evict(AnalysisFileExplainedEvent event) {
        synchronized (results) {
            evictAll(event.analysisId());
        }
    }

    /** 파일을 분석에 넣거나 빼면 선별 파일 지도·scope=all 노드의 selected가 바뀌므로 커밋 뒤 비운다 (WP-5 AC30). */
    // #439 리뷰: 구조 캐시(0)를 웹 근거 캐시(10)보다 먼저 비워, 새 웹 근거 계산이 옛 구조를 받지 않게 한다
    @org.springframework.core.annotation.Order(0)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void evict(AnalysisFileSelectionChangedEvent event) {
        synchronized (results) {
            evictAll(event.analysisId());
        }
    }

    boolean contains(long analysisId) {
        return contains(analysisId, StructureScope.SELECTED);
    }

    boolean contains(long analysisId, StructureScope scope) {
        synchronized (results) {
            return results.containsKey(new Key(analysisId, scope));
        }
    }

    private long generation() {
        synchronized (results) {
            return generation;
        }
    }

    /** 호출자가 results를 잡고 부른다. 진행 중 표시도 지워 새 요청이 옛 계산을 기다리지 않게 한다 (#439). */
    private void evictAll(long analysisId) {
        generation++;
        running.keySet().removeIf(k -> k.analysisId() == analysisId);
        for (StructureScope scope : StructureScope.values()) {
            results.remove(new Key(analysisId, scope));
            briefUntil.remove(new Key(analysisId, scope));
        }
    }

    private AnalysisStructureResponse cached(Key key) {
        synchronized (results) {
            Long until = briefUntil.get(key);
            if (until != null && System.nanoTime() - until >= 0) {
                results.remove(key);
                briefUntil.remove(key);
                return null;
            }
            return results.get(key);
        }
    }

    private Computed limited(Supplier<Computed> compute) {
        boolean acquired;
        try {
            acquired = permits.tryAcquire(queueTimeout.toNanos(), TimeUnit.NANOSECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.ANALYSIS_007);
        }
        if (!acquired) {
            throw new BusinessException(ErrorCode.ANALYSIS_007);
        }
        try {
            return compute.get();
        } finally {
            permits.release();
        }
    }

    private static AnalysisStructureResponse await(
            CompletableFuture<AnalysisStructureResponse> future) {
        try {
            return future.join();
        } catch (CompletionException e) {
            if (e.getCause() instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (e.getCause() instanceof Error error) {
                throw error;
            }
            throw e;
        }
    }
}
