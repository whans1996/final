package com.vibenote.analysis.search;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.common.mybatis.LikeEscape;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 분석 안 코드 검색 (docs/specs/WP-11-qa-search.md K3 AC12·AC13). 경로나 줄 내용에 검색어가 글자 그대로(대소문자 무시) 들어간 곳을
 * 찾는다. 주인은 인덱스 전체, 그 밖(공개·공유 토큰)은 선정 파일만 본다 (기획서 7.8절 결정 9). 원문은 이미 비밀값을 가린 {@code file_blobs}이다.
 */
@Service
public class CodeSearchService {

    static final int MAX_HITS = 50;
    static final int MAX_LINES_PER_FILE = 5;

    /** DB에서 읽는 파일 상한 (UC-1 B3). 이만큼 읽었으면 뒤에 더 있을 수 있어 truncated다. */
    static final int MAX_FILES = 200;

    static final int MAX_PREVIEW = 200;

    private final AnalysisService analysisService;
    private final CodeSearchMapper mapper;

    public CodeSearchService(AnalysisService analysisService, CodeSearchMapper mapper) {
        this.analysisService = analysisService;
        this.mapper = mapper;
    }

    /** 검색어 길이 (trim 후) */
    static final int QUERY_MIN = 2;

    static final int QUERY_MAX = 50;

    /** q는 앞뒤 공백을 지운 뒤 2~50자여야 한다 (아니면 COMMON_400, 권한 확인보다 먼저). */
    @Transactional(readOnly = true)
    public CodeSearchResponse search(AnalysisViewer viewer, long analysisId, String q) {
        String query = q == null ? "" : q.strip();
        if (query.length() < QUERY_MIN || query.length() > QUERY_MAX) {
            throw new BusinessException(
                    ErrorCode.COMMON_400, Map.of("q", "검색어는 2자 이상 50자 이하로 입력하세요."));
        }
        Analysis analysis = analysisService.checkViewable(viewer, analysisId);
        if (analysis.getStatus() != AnalysisStatus.DONE) {
            throw new BusinessException(ErrorCode.ANALYSIS_031);
        }
        boolean owner = viewer.isOwnerOf(analysis.getUserId());
        String needle = query.toLowerCase(Locale.ROOT);
        List<CodeSearchResponse.Hit> hits = new ArrayList<>();
        List<SearchFile> files =
                mapper.findFiles(analysisId, !owner, LikeEscape.escape(query), MAX_FILES + 1);
        // 하나 더 읽어 상한을 넘는지만 본다 (정확히 MAX_FILES개면 잘린 것이 아니다)
        boolean moreFiles = files.size() > MAX_FILES;
        for (SearchFile file : moreFiles ? files.subList(0, MAX_FILES) : files) {
            List<CodeSearchResponse.Hit> found = searchFile(file, needle);
            for (CodeSearchResponse.Hit hit : found) {
                if (hits.size() == MAX_HITS) {
                    return new CodeSearchResponse(query, hits, true);
                }
                hits.add(hit);
            }
        }
        return new CodeSearchResponse(query, hits, moreFiles);
    }

    private static List<CodeSearchResponse.Hit> searchFile(SearchFile file, String needle) {
        List<CodeSearchResponse.Hit> found = new ArrayList<>();
        String content = file.content() == null ? "" : file.content();
        String[] lines = content.split("\r?\n", -1);
        for (int i = 0; i < lines.length && found.size() < MAX_LINES_PER_FILE; i++) {
            if (lines[i].toLowerCase(Locale.ROOT).contains(needle)) {
                String line = lines[i];
                found.add(
                        new CodeSearchResponse.Hit(
                                file.id(),
                                file.path(),
                                i + 1,
                                line.length() > MAX_PREVIEW
                                        ? line.substring(0, MAX_PREVIEW)
                                        : line));
            }
        }
        if (found.isEmpty() && file.path().toLowerCase(Locale.ROOT).contains(needle)) {
            found.add(new CodeSearchResponse.Hit(file.id(), file.path(), null, null));
        }
        return found;
    }
}
