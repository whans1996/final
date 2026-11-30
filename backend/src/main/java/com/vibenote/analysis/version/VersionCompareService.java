package com.vibenote.analysis.version;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 증분 재분석의 기준 분석을 고르고 파일을 비교한다 (docs/specs/P-1b-incremental-reanalysis.md AC1·AC2). SELECTING이 인덱스를
 * 저장한 트랜잭션 안에서 부른다. 비교 결과는 이번 분석 행에만 저장하므로 기준 분석이 나중에 지워져도 남는다 (분석 삭제가 파일 행을 지운다).
 */
@Service
public class VersionCompareService {

    /** analyses.removed_paths에 남기는 경로 수 상한. 개수는 removed_files에 모두 센다. */
    static final int MAX_REMOVED_PATHS = 200;

    /** 면접 프롬프트에 넣는 바뀐 선별 파일 수 상한 (AC10). */
    static final int MAX_PROMPT_CHANGED_FILES = 20;

    private final VersionCompareMapper mapper;

    public VersionCompareService(VersionCompareMapper mapper) {
        this.mapper = mapper;
    }

    /** 기준 분석이 없으면 아무것도 저장하지 않는다 (지금처럼 전체 분석). */
    @Transactional(propagation = Propagation.MANDATORY)
    public void compare(long analysisId) {
        Optional<BaseRef> found = mapper.findBase(analysisId);
        if (found.isEmpty()) {
            return;
        }
        BaseRef base = found.get();
        Map<String, String> baseHashes = new HashMap<>();
        for (FileHash f : mapper.findFileHashes(base.analysisId())) {
            baseHashes.putIfAbsent(f.path(), f.contentHash());
        }
        Map<ChangeType, List<Long>> ids = new EnumMap<>(ChangeType.class);
        Set<String> paths = new HashSet<>();
        for (FileHash f : mapper.findFileHashes(analysisId)) {
            paths.add(f.path());
            ids.computeIfAbsent(changeOf(f, baseHashes.get(f.path())), k -> new ArrayList<>())
                    .add(f.id());
        }
        ids.forEach((type, list) -> mapper.updateChangeType(analysisId, list, type));
        List<String> removed =
                baseHashes.keySet().stream().filter(p -> !paths.contains(p)).sorted().toList();
        mapper.updateBase(
                analysisId,
                base.analysisId(),
                base.versionId(),
                removed.size(),
                removed.subList(0, Math.min(MAX_REMOVED_PATHS, removed.size())));
    }

    /**
     * 안 바뀐 선별 파일에 기준 분석의 설명을 복사한다 (AC3). 기준 분석이 없거나 그사이 삭제됐으면 0개다 (AC6). 복사하지 못한 선별 파일은 호출자가 LLM으로
     * 설명한다.
     *
     * @return 복사한 파일 수
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public int copyExplanations(long analysisId) {
        return mapper.copyExplanations(analysisId);
    }

    /**
     * 추출 결과를 저장한 뒤 기준 분석의 개념 연결을 안 바뀐 파일로 복사하고 새 개념을 표시한다 (AC4). 추출 결과가 먼저이므로 복사는 남은 자리만 채운다.
     *
     * @param slots 더 연결할 수 있는 수 ({@code concept.max-links} - 이미 연결한 수)
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void copyConceptLinks(long analysisId, int slots) {
        if (slots > 0) {
            mapper.copyConceptLinks(analysisId, slots);
        }
        mapper.markNewInVersion(analysisId);
    }

    /** 기준 분석이 있고 지금 삭제되지 않았으면 true (AC6: 삭제됐으면 복사할 기준 연결이 없다). */
    @Transactional(readOnly = true)
    public boolean baseAvailable(long analysisId) {
        return mapper.baseAvailable(analysisId);
    }

    /** 기준이 있는 분석의 새·바뀐 선별 파일 (중요도 내림차순 20개까지, AC10). 기준이 없으면 빈 목록. */
    @Transactional(readOnly = true)
    public List<ChangedPath> changedSelectedFiles(long analysisId) {
        return mapper.findChangedSelectedFiles(analysisId, MAX_PROMPT_CHANGED_FILES);
    }

    private static ChangeType changeOf(FileHash file, String baseHash) {
        if (baseHash == null) {
            return ChangeType.ADDED;
        }
        return baseHash.equals(file.contentHash()) ? ChangeType.UNCHANGED : ChangeType.MODIFIED;
    }
}
