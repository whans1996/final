package com.vibenote.analysis.level;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.level.dto.ExplanationNoteRequest;
import com.vibenote.analysis.level.dto.ExplanationParagraph;
import com.vibenote.analysis.level.dto.ExplanationReportRequest;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 설명 고치기·메모(I3, AC21~AC23)와 "틀렸어요" 신고(C5, AC18·AC19). 원본 설명 행은 바꾸지 않고 문단 키로 따로 저장한다. 검사 순서는 spec
 * AC19·AC23: 분석 404 → 형식 400 → 문단 404.
 */
@Service
public class ExplanationFeedbackService {

    static final int MAX_TEXT = 2000;
    static final int MAX_MEMO = 500;
    static final String TEXT_INVALID = "고친 글은 1~2,000자입니다.";
    static final String MEMO_INVALID = "메모는 1~500자입니다.";
    static final String REASON_INVALID =
            "reason은 CODE_MISMATCH·HARD_TO_UNDERSTAND·LEVEL_MISMATCH 중 하나입니다.";

    private final ExplanationFeedbackMapper feedbackMapper;
    private final LevelExplanationService explanationService;
    private final AnalysisService analysisService;
    private final Clock clock;

    ExplanationFeedbackService(
            ExplanationFeedbackMapper feedbackMapper,
            LevelExplanationService explanationService,
            AnalysisService analysisService,
            Clock clock) {
        this.feedbackMapper = feedbackMapper;
        this.explanationService = explanationService;
        this.analysisService = analysisService;
        this.clock = clock;
    }

    /** 주인이 문단을 고치거나 메모를 단다. 둘 다 null이면 행을 지운다 (AC21~AC23). */
    @Transactional
    public ExplanationParagraph saveNote(
            long userId, long analysisId, ExplanationNoteRequest request) {
        // 분석 행을 잠가 삭제(#457, 분석 행 → 메모 삭제)와 차례로 돈다. 잠그지 않으면 삭제 직전에 확인을 통과한 저장이 지운 분석에 메모를 다시 만든다
        analysisService
                .lockOwnedDetail(userId, analysisId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        ParagraphKey key =
                ParagraphKey.parse(
                        request.level(), request.targetType(), request.targetId(), request.field());
        check(request.text(), MAX_TEXT, "text", TEXT_INVALID);
        check(request.memo(), MAX_MEMO, "memo", MEMO_INVALID);
        String aiText = aiText(AnalysisViewer.member(userId), analysisId, key);

        ExplanationNote note = null;
        if (request.text() == null && request.memo() == null) {
            feedbackMapper.deleteNote(analysisId, key);
        } else {
            feedbackMapper.upsertNote(
                    analysisId, key, request.text(), request.memo(), LocalDateTime.now(clock));
            note =
                    new ExplanationNote(
                            key.targetType(),
                            key.targetId(),
                            key.field(),
                            request.text(),
                            request.memo());
        }
        ReportReason myReport =
                feedbackMapper.findReports(userId, analysisId, key.level()).stream()
                        .filter(
                                r ->
                                        r.targetType() == key.targetType()
                                                && r.targetId() == key.targetId()
                                                && r.field().equals(key.field()))
                        .map(ExplanationReport::reason)
                        .findFirst()
                        .orElse(null);
        return LevelExplanationService.paragraph(key, aiText, note, myReport);
    }

    /** 고친 글과 메모를 모두 지운다 (AC23 DELETE). */
    @Transactional
    public void deleteNote(
            long userId,
            long analysisId,
            String level,
            String targetType,
            Long targetId,
            String field) {
        analysisService.checkOwned(userId, analysisId);
        ParagraphKey key = ParagraphKey.parse(level, targetType, targetId, field);
        aiText(AnalysisViewer.member(userId), analysisId, key);
        feedbackMapper.deleteNote(analysisId, key);
    }

    /** 볼 수 있는 문단에 "틀렸어요"를 남긴다. 같은 문단을 다시 신고하면 이유만 바뀐다 (AC18). */
    @Transactional
    public ReportReason report(
            AnalysisViewer viewer, long analysisId, ExplanationReportRequest request) {
        analysisService.checkViewableDetail(viewer, analysisId);
        ParagraphKey key =
                ParagraphKey.parse(
                        request.level(), request.targetType(), request.targetId(), request.field());
        ReportReason reason = parseReason(request.reason());
        aiText(viewer, analysisId, key);
        feedbackMapper.upsertReport(
                viewer.userId(), analysisId, key, reason, LocalDateTime.now(clock));
        return reason;
    }

    private String aiText(AnalysisViewer viewer, long analysisId, ParagraphKey key) {
        return explanationService
                .aiText(viewer, analysisId, key)
                .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_018));
    }

    private static void check(String value, int max, String field, String message) {
        if (value != null && (value.isBlank() || value.length() > max)) {
            throw new BusinessException(ErrorCode.COMMON_400, Map.of(field, message));
        }
    }

    private static ReportReason parseReason(String reason) {
        try {
            return ReportReason.valueOf(reason == null ? "" : reason);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.COMMON_400, Map.of("reason", REASON_INVALID));
        }
    }
}
