package com.vibenote.analysis.level;

import com.vibenote.common.Level;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 설명 고치기·메모(I3)와 "틀렸어요" 신고(C5), 관리자 수준 지표(F4) (WP-6 PR②). */
@Mapper
public interface ExplanationFeedbackMapper {

    List<ExplanationNote> findNotes(
            @Param("analysisId") long analysisId, @Param("level") Level level);

    Optional<ExplanationNote> findNote(
            @Param("analysisId") long analysisId, @Param("key") ParagraphKey key);

    void upsertNote(
            @Param("analysisId") long analysisId,
            @Param("key") ParagraphKey key,
            @Param("editedText") String editedText,
            @Param("memo") String memo,
            @Param("now") LocalDateTime now);

    int deleteNote(@Param("analysisId") long analysisId, @Param("key") ParagraphKey key);

    List<ExplanationReport> findReports(
            @Param("userId") long userId,
            @Param("analysisId") long analysisId,
            @Param("level") Level level);

    void upsertReport(
            @Param("userId") long userId,
            @Param("analysisId") long analysisId,
            @Param("key") ParagraphKey key,
            @Param("reason") ReportReason reason,
            @Param("now") LocalDateTime now);

    // ── F4 관리자 지표 (AC25) ──

    /** 기간 안에 DONE이 된 원래 수준 분석 수 (수준별). */
    List<LevelCount> countOriginalSets(@Param("since") LocalDateTime since);

    /** 기간 안에 DONE이 된 수준 전환 작업 수 (수준별). */
    List<LevelCount> countRunSets(@Param("since") LocalDateTime since);

    /** 기간 안의 신고 수 (수준·이유별). */
    List<ReasonCount> countReports(@Param("since") LocalDateTime since);

    /** LEVEL_MISMATCH 신고가 하나라도 있는 (분석, 수준) 묶음 수 (수준별). */
    List<LevelCount> countMismatchSets(@Param("since") LocalDateTime since);

    /** 기간 안에 DONE이 된 수준 전환 작업 수 (원래 수준 → 목표 수준). */
    List<SwitchCount> countSwitches(@Param("since") LocalDateTime since);

    record LevelCount(Level level, long count) {}

    record ReasonCount(Level level, ReportReason reason, long count) {}

    record SwitchCount(Level fromLevel, Level toLevel, long count) {}
}
