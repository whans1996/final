package com.vibenote.common.web;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 메모리 고정 창 요청 한도 (WP-2 AC17·AC18). 키마다 창 시작 시각과 횟수를 기억한다. 서버 한 대(배포 VM)만 쓰므로 공유 저장소는 두지 않는다.
 *
 * <p>항목이 {@code maxKeys}에 닿으면 끝난 창을 먼저 지우고, 그래도 차 있으면 가장 오래된 창 하나를 지워 표가 무한히 커지지 않는다.
 */
public class FixedWindowRateLimiter {

    /** 허용이면 {@code retryAfter}가 0이다. */
    public record Decision(boolean allowed, long retryAfterSeconds) {}

    private record Window(Instant start, Duration length, int count) {
        boolean expired(Instant now) {
            return !now.isBefore(start.plus(length));
        }
    }

    private final Clock clock;
    private final int maxKeys;
    private final Map<String, Window> windows = new LinkedHashMap<>();

    public FixedWindowRateLimiter(Clock clock, int maxKeys) {
        this.clock = clock;
        this.maxKeys = maxKeys;
    }

    /** 이 요청을 세고 허용 여부를 돌려준다. 거절된 요청도 창 안에서는 세지 않는다 (창이 끝나면 바로 다시 된다). */
    public synchronized Decision tryAcquire(String key, int limit, Duration window) {
        Instant now = clock.instant();
        Window current = windows.get(key);
        if (current == null || current.expired(now)) {
            if (current == null) {
                makeRoom(now);
            }
            windows.put(key, new Window(now, window, 1));
            return new Decision(true, 0);
        }
        if (current.count() >= limit) {
            long remainingMillis =
                    Duration.between(now, current.start().plus(current.length())).toMillis();
            return new Decision(false, Math.max(1, (remainingMillis + 999) / 1000));
        }
        windows.put(key, new Window(current.start(), current.length(), current.count() + 1));
        return new Decision(true, 0);
    }

    /** 지금 기억하는 항목 수 (테스트용). */
    public synchronized int size() {
        return windows.size();
    }

    private void makeRoom(Instant now) {
        if (windows.size() < maxKeys) {
            return;
        }
        windows.values().removeIf(w -> w.expired(now));
        if (windows.size() >= maxKeys) {
            windows.entrySet().stream()
                    .min(Comparator.comparing(e -> e.getValue().start()))
                    .map(Map.Entry::getKey)
                    .ifPresent(windows::remove);
        }
    }
}
