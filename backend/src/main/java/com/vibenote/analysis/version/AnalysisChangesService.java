package com.vibenote.analysis.version;

import com.github.difflib.DiffUtils;
import com.github.difflib.UnifiedDiffUtils;
import com.github.difflib.patch.Patch;
import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.common.config.ClockConfig;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 이번 버전에서 바뀐 부분 조회 (docs/specs/P-1b-incremental-reanalysis.md AC8·AC9). 기준을 고르지 않으면 분석할 때 저장한 비교
 * 결과를 읽고, 같은 프로젝트의 다른 이전 분석을 고르면 그 자리에서 파일 해시로 비교한다 (WP-11 AC16). 줄 차이는 두 원문을 비교한다 (AC17).
 */
@Service
public class AnalysisChangesService {

    static final int CONTEXT_LINES = 3;
    static final int MAX_DIFF_LINES = 2_000;
    private static final Pattern HUNK_HEADER =
            Pattern.compile("^@@ -(\\d+)(?:,\\d+)? \\+(\\d+)(?:,\\d+)? @@");

    private final AnalysisService analysisService;
    private final VersionCompareMapper mapper;

    public AnalysisChangesService(AnalysisService analysisService, VersionCompareMapper mapper) {
        this.analysisService = analysisService;
        this.mapper = mapper;
    }

    /** 기존 동작 (기준을 고르지 않음). */
    @Transactional(readOnly = true)
    public AnalysisChangesResponse get(long userId, long analysisId) {
        return get(userId, analysisId, null);
    }

    /**
     * 내 미삭제 분석만 (공개·팀 공유여도 남의 것은 404). DONE이 아니면 409. base가 저장한 기준과 다르면 고를 수 있는 이전 분석인지 보고(아니면
     * CHANGES_400) 그 자리에서 비교한다.
     */
    @Transactional(readOnly = true)
    public AnalysisChangesResponse get(long userId, long analysisId, Long base) {
        requireOwnedDone(userId, analysisId);
        List<AnalysisChangesResponse.BaseOption> bases = baseOptions(analysisId);
        ChangesHeader header = mapper.findChangesHeader(analysisId);
        Long stored = header == null ? null : header.baseAnalysisId();
        if (base != null && !base.equals(stored)) {
            requireCandidate(bases, base);
            return compareWith(analysisId, base, bases);
        }
        if (header == null || header.baseVersionId() == null) {
            return AnalysisChangesResponse.empty(bases);
        }
        ChangeCounts counts = mapper.countChanges(analysisId);
        List<String> removedPaths =
                header.removedPaths() == null ? List.of() : header.removedPaths();
        int removed = header.removedFiles() == null ? 0 : header.removedFiles();
        return new AnalysisChangesResponse(
                toBase(header),
                new AnalysisChangesResponse.Summary(
                        counts.added(),
                        counts.modified(),
                        removed,
                        counts.unchanged(),
                        counts.reusedExplanations(),
                        counts.newExplanations()),
                mapper.findChangedFiles(analysisId),
                removedPaths,
                removed > removedPaths.size(),
                mapper.findNewConcepts(analysisId),
                bases);
    }

    /**
     * 바뀐 파일 하나의 줄 차이 (AC17). base가 없으면 저장한 기준 분석과 비교한다. 기준이 없으면 CHANGES_400, 어느 쪽에도 없는 경로면
     * ANALYSIS_404. 한쪽에만 있으면 전부 더한 줄이나 뺀 줄이다.
     */
    @Transactional(readOnly = true)
    public FileDiffResponse diff(long userId, long analysisId, String path, Long base) {
        requireOwnedDone(userId, analysisId);
        Long baseId = base;
        if (baseId == null) {
            ChangesHeader header = mapper.findChangesHeader(analysisId);
            baseId = header == null ? null : header.baseAnalysisId();
            if (baseId == null) {
                throw new BusinessException(ErrorCode.CHANGES_400);
            }
        } else {
            requireCandidate(baseOptions(analysisId), baseId);
        }
        String now = mapper.findContentByPath(analysisId, path);
        String before = mapper.findContentByPath(baseId, path);
        if (now == null && before == null) {
            throw new BusinessException(ErrorCode.ANALYSIS_404);
        }
        List<String> oldLines = lines(before);
        List<String> newLines = lines(now);
        boolean truncated = oldLines.size() > MAX_DIFF_LINES || newLines.size() > MAX_DIFF_LINES;
        oldLines = oldLines.subList(0, Math.min(MAX_DIFF_LINES, oldLines.size()));
        newLines = newLines.subList(0, Math.min(MAX_DIFF_LINES, newLines.size()));
        return new FileDiffResponse(path, hunks(oldLines, newLines), truncated);
    }

    static List<FileDiffResponse.Hunk> hunks(List<String> oldLines, List<String> newLines) {
        Patch<String> patch = DiffUtils.diff(oldLines, newLines);
        if (patch.getDeltas().isEmpty()) {
            return List.of();
        }
        List<String> unified =
                UnifiedDiffUtils.generateUnifiedDiff("a", "b", oldLines, patch, CONTEXT_LINES);
        List<FileDiffResponse.Hunk> hunks = new ArrayList<>();
        int oldStart = 0;
        int newStart = 0;
        List<FileDiffResponse.Line> current = null;
        // 머리 두 줄(--- a, +++ b) 뒤에 @@ 머리와 줄들이 온다
        for (String line : unified.subList(2, unified.size())) {
            Matcher header = HUNK_HEADER.matcher(line);
            if (header.find()) {
                if (current != null)
                    hunks.add(new FileDiffResponse.Hunk(oldStart, newStart, current));
                oldStart = Integer.parseInt(header.group(1));
                newStart = Integer.parseInt(header.group(2));
                current = new ArrayList<>();
            } else if (current != null && !line.isEmpty()) {
                String type =
                        switch (line.charAt(0)) {
                            case '+' -> "ADDED";
                            case '-' -> "REMOVED";
                            default -> "CONTEXT";
                        };
                current.add(new FileDiffResponse.Line(type, line.substring(1)));
            } else if (current != null) {
                current.add(new FileDiffResponse.Line("CONTEXT", ""));
            }
        }
        if (current != null) hunks.add(new FileDiffResponse.Hunk(oldStart, newStart, current));
        return hunks;
    }

    private static List<String> lines(String content) {
        if (content == null || content.isEmpty()) return List.of();
        return Arrays.asList(content.split("\r?\n", -1));
    }

    private AnalysisChangesResponse compareWith(
            long analysisId, long baseId, List<AnalysisChangesResponse.BaseOption> bases) {
        List<CompareFile> files = mapper.findCompareFiles(analysisId);
        Map<String, String> baseHashes = new HashMap<>();
        for (CompareFile f : mapper.findCompareFiles(baseId)) {
            baseHashes.put(f.path(), f.contentHash());
        }
        Set<String> paths = new HashSet<>();
        List<AnalysisChangesResponse.ChangedFile> changed = new ArrayList<>();
        int added = 0;
        int modified = 0;
        int unchanged = 0;
        for (CompareFile f : files) {
            paths.add(f.path());
            String before = baseHashes.get(f.path());
            ChangeType type;
            if (before == null) {
                type = ChangeType.ADDED;
                added++;
            } else if (!before.equals(f.contentHash())) {
                type = ChangeType.MODIFIED;
                modified++;
            } else {
                unchanged++;
                continue;
            }
            changed.add(
                    new AnalysisChangesResponse.ChangedFile(
                            f.id(), f.path(), type, f.selected(), false, f.role()));
        }
        List<String> removed =
                baseHashes.keySet().stream().filter(p -> !paths.contains(p)).sorted().toList();
        return new AnalysisChangesResponse(
                toBase(mapper.findVersionHeaderOf(baseId)),
                new AnalysisChangesResponse.Summary(
                        added, modified, removed.size(), unchanged, 0, 0),
                changed,
                removed.subList(
                        0, Math.min(VersionCompareService.MAX_REMOVED_PATHS, removed.size())),
                removed.size() > VersionCompareService.MAX_REMOVED_PATHS,
                mapper.findNewConceptsAgainst(analysisId, baseId),
                bases);
    }

    private static AnalysisChangesResponse.Base toBase(ChangesHeader header) {
        return new AnalysisChangesResponse.Base(
                header.baseAnalysisId(),
                header.baseVersionId() == null ? 0 : header.baseVersionId(),
                header.versionNumber() == null ? 0 : header.versionNumber(),
                header.commitSha(),
                header.commitMessage(),
                header.committedAt() == null
                        ? null
                        : header.committedAt().atZone(ClockConfig.ZONE).toOffsetDateTime());
    }

    private List<AnalysisChangesResponse.BaseOption> baseOptions(long analysisId) {
        return mapper.findBaseCandidates(analysisId).stream()
                .map(
                        c ->
                                new AnalysisChangesResponse.BaseOption(
                                        c.analysisId(),
                                        c.versionNumber(),
                                        c.level(),
                                        c.createdAt().atZone(ClockConfig.ZONE).toOffsetDateTime()))
                .toList();
    }

    private static void requireCandidate(
            List<AnalysisChangesResponse.BaseOption> bases, long baseId) {
        if (bases.stream().noneMatch(b -> b.analysisId() == baseId)) {
            throw new BusinessException(ErrorCode.CHANGES_400);
        }
    }

    private void requireOwnedDone(long userId, long analysisId) {
        Analysis analysis =
                analysisService
                        .findOwned(userId, analysisId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        if (analysis.getStatus() != AnalysisStatus.DONE) {
            throw new BusinessException(ErrorCode.CHANGES_409);
        }
    }
}
