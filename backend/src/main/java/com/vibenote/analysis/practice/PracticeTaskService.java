package com.vibenote.analysis.practice;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisViewer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * UX-7 AC89 분석의 선정 파일에서 "실무 수준으로 고쳐 보기" 과제를 규칙으로 찾는다. 선정 파일만 보므로 주인·공개 분석을 보는 남·비밀 링크가 같은 결과를 받고,
 * 근거 줄은 누구나 파일 탭에서 열 수 있다 (선정 밖 파일은 주인만 열 수 있다, WP-1 AC3). 볼 수 없는 분석이면 ANALYSIS_404.
 */
@Service
public class PracticeTaskService {

    private final AnalysisService analysisService;
    private final PracticeMapper mapper;

    public PracticeTaskService(AnalysisService analysisService, PracticeMapper mapper) {
        this.analysisService = analysisService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PracticeTasksResponse tasks(AnalysisViewer viewer, long analysisId) {
        analysisService.checkViewable(viewer, analysisId);
        return PracticeTasksResponse.from(
                PracticeRules.select(
                        mapper.findSelectedSources(analysisId), PracticeRules.MAX_TASKS));
    }
}
