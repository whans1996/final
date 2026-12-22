package com.vibenote.analysis;

import com.vibenote.analysis.qa.CodeQuestionMapper;
import com.vibenote.analysis.qa.QaFile;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * 분석의 파일 원문을 다른 도메인에 내준다. 면접 답변↔코드 대조(FR-1e {@code interview.InterviewMatchService})처럼 분석 밖 도메인이
 * {@code analysis.qa}의 Mapper를 직접 부르지 않게 하는 창구다 (backend/CLAUDE.md 레이어 규칙, #594).
 *
 * <p>권한(내 분석인지)·삭제 여부는 부르는 쪽이 이미 확인한 분석 ID를 넘긴다.
 */
@Service
public class AnalysisSourceService {

    private final CodeQuestionMapper mapper;

    public AnalysisSourceService(CodeQuestionMapper mapper) {
        this.mapper = mapper;
    }

    /** 분석의 모든 파일 원문 (선정 여부와 무관, 파일 id순). */
    public List<QaFile> findAllFiles(long analysisId) {
        return mapper.findAllFiles(analysisId, false);
    }
}
