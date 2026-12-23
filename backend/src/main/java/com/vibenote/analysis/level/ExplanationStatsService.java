package com.vibenote.analysis.level;

import com.vibenote.analysis.level.ExplanationFeedbackMapper.LevelCount;
import com.vibenote.analysis.level.ExplanationFeedbackMapper.ReasonCount;
import com.vibenote.analysis.level.dto.ExplanationReportStatsResponse;
import com.vibenote.analysis.level.dto.ExplanationReportStatsResponse.LevelStats;
import com.vibenote.analysis.level.dto.ExplanationReportStatsResponse.ReportCounts;
import com.vibenote.analysis.level.dto.ExplanationReportStatsResponse.SwitchStats;
import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 관리자 설명 신고·수준 지표 (WP-6 F4 AC25). */
@Service
public class ExplanationStatsService {

    static final int DEFAULT_DAYS = 30;
    static final int MAX_DAYS = 90;
    static final String DAYS_INVALID = "days는 1~90입니다.";

    private final ExplanationFeedbackMapper mapper;
    private final Clock clock;

    ExplanationStatsService(ExplanationFeedbackMapper mapper, Clock clock) {
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ExplanationReportStatsResponse stats(Integer days) {
        int d = days == null ? DEFAULT_DAYS : days;
        if (d < 1 || d > MAX_DAYS) {
            throw new BusinessException(ErrorCode.COMMON_400, Map.of("days", DAYS_INVALID));
        }
        LocalDateTime since = LocalDateTime.now(clock).minusDays(d);

        Map<Level, Long> sets = byLevel(mapper.countOriginalSets(since));
        byLevel(mapper.countRunSets(since)).forEach((l, c) -> sets.merge(l, c, Long::sum));
        Map<Level, Long> mismatch = byLevel(mapper.countMismatchSets(since));
        Map<Level, Map<ReportReason, Long>> reports = new EnumMap<>(Level.class);
        for (ReasonCount r : mapper.countReports(since)) {
            reports.computeIfAbsent(r.level(), l -> new EnumMap<>(ReportReason.class))
                    .put(r.reason(), r.count());
        }

        List<LevelStats> levels = new ArrayList<>();
        for (Level level : Level.values()) {
            long total = sets.getOrDefault(level, 0L);
            Map<ReportReason, Long> counts = reports.getOrDefault(level, Map.of());
            levels.add(
                    new LevelStats(
                            level,
                            total,
                            new ReportCounts(
                                    counts.getOrDefault(ReportReason.CODE_MISMATCH, 0L),
                                    counts.getOrDefault(ReportReason.HARD_TO_UNDERSTAND, 0L),
                                    counts.getOrDefault(ReportReason.LEVEL_MISMATCH, 0L)),
                            rate(mismatch.getOrDefault(level, 0L), total)));
        }
        List<SwitchStats> switches =
                mapper.countSwitches(since).stream()
                        .map(s -> new SwitchStats(s.fromLevel(), s.toLevel(), s.count()))
                        .sorted(
                                Comparator.comparingLong(SwitchStats::count)
                                        .reversed()
                                        .thenComparing(SwitchStats::from)
                                        .thenComparing(SwitchStats::to))
                        .toList();
        return new ExplanationReportStatsResponse(d, levels, switches);
    }

    /** 신고가 기간 밖에 만든 묶음에 달릴 수 있어 1을 넘지 않게 자른다. */
    static double rate(long mismatch, long total) {
        if (total == 0) {
            return 0.0;
        }
        return Math.round(Math.min(1.0, (double) mismatch / total) * 1000) / 1000.0;
    }

    private static Map<Level, Long> byLevel(List<LevelCount> rows) {
        Map<Level, Long> result = new EnumMap<>(Level.class);
        rows.forEach(r -> result.merge(r.level(), r.count(), Long::sum));
        return result;
    }
}
