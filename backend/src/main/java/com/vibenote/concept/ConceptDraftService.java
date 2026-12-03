package com.vibenote.concept;

import com.vibenote.common.Level;
import com.vibenote.concept.domain.Concept;
import com.vibenote.concept.ncs.NcsCategoryDefaults;
import com.vibenote.concept.ncs.NcsUnitMapper;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 분석의 개념 추출(F-08, A)이 카드를 읽고 AI 초안을 만드는 입구. 분석 도메인이 {@link ConceptMapper}를 직접 부르지 않게 한다. 관리자
 * 검수(F-13)는 B의 서비스가 한다.
 */
@Service
public class ConceptDraftService {

    private static final Logger log = LoggerFactory.getLogger(ConceptDraftService.class);

    private final ConceptMapper conceptMapper;
    private final NcsUnitMapper ncsUnitMapper;
    private final NcsCategoryDefaults ncsDefaults;

    public ConceptDraftService(
            ConceptMapper conceptMapper,
            NcsUnitMapper ncsUnitMapper,
            NcsCategoryDefaults ncsDefaults) {
        this.conceptMapper = conceptMapper;
        this.ncsUnitMapper = ncsUnitMapper;
        this.ncsDefaults = ncsDefaults;
    }

    /** 상태와 상관없는 전체 카드 (id·name·category·status만, id 오름차순). */
    @Transactional(readOnly = true)
    public List<Concept> findAllForMatching() {
        return conceptMapper.findAllForMatching();
    }

    /**
     * {@code DRAFT·AI} 카드를 만든다. 같은 이름의 카드가 이미 있으면(동시 INSERT 등) 만들지 않고 그 카드의 id를 돌려준다 (F-08 AC5).
     * 수준별 한 줄 요약은 없으면 null이고 수준별 본문은 비워 둔다 (K-1 AC7). 호출자의 트랜잭션에 참여한다.
     */
    @Transactional
    public long createDraft(
            String name,
            String category,
            Level difficulty,
            String summary,
            String body,
            String summaryBeginner,
            String summaryJunior,
            String summarySenior) {
        Concept concept = new Concept();
        concept.setName(name);
        concept.setCategory(category);
        concept.setDifficulty(difficulty);
        concept.setSummary(summary);
        concept.setBody(body);
        concept.setSummaryBeginner(summaryBeginner);
        concept.setSummaryJunior(summaryJunior);
        concept.setSummarySenior(summarySenior);
        conceptMapper.insertDraft(concept);
        // K-2a AC3: 카테고리 기본 능력단위를 같은 트랜잭션에서 연결한다. 같은 이름의 기존 카드에 닿았으면 그 연결을 바꾸지 않는다
        // (K-2a 전에 만든 연결 없는 AI 초안이면 이때 기본 연결을 받는다)
        List<String> codes = ncsDefaults.codesFor(category);
        if (!codes.isEmpty() && ncsUnitMapper.isUnlinkedAiConcept(concept.getId())) {
            int inserted = ncsUnitMapper.insertLinksIgnore(concept.getId(), codes);
            // IGNORE가 없는 코드(FK)를 경고로 바꾸므로 기본 연결 파일과 DB가 어긋나면 여기서만 드러난다
            if (inserted < codes.size()) {
                log.warn(
                        "개념 {} ({}): 기본 능력단위 {}개 중 {}개만 연결했다 (category-defaults.json과 ncs_units"
                                + " 확인)",
                        concept.getId(),
                        category,
                        codes.size(),
                        inserted);
            }
        }
        return concept.getId();
    }

    /** ids 중 HIDDEN 카드의 id (K-1 AC10). ids가 비면 빈 집합. 호출자의 트랜잭션에 참여한다. */
    @Transactional
    public Set<Long> findHiddenIds(Collection<Long> ids) {
        return ids.isEmpty() ? Set.of() : Set.copyOf(conceptMapper.findHiddenIds(List.copyOf(ids)));
    }
}
