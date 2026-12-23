package com.vibenote.concept;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.vibenote.concept.domain.Concept;
import com.vibenote.concept.ncs.NcsCategoryDefaults;
import com.vibenote.concept.ncs.NcsUnitMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

/** K-2a AC3 기본 능력단위 연결이 요청보다 적게 들어가면 WARN 한 줄 (reviewer). 연결 자체는 ConceptLinkServiceTest가 본다. */
class ConceptDraftServiceTest {

    private final ConceptMapper conceptMapper = mock(ConceptMapper.class);
    private final NcsUnitMapper ncsUnitMapper = mock(NcsUnitMapper.class);
    private final ConceptDraftService service =
            new ConceptDraftService(conceptMapper, ncsUnitMapper, new NcsCategoryDefaults());

    private List<ILoggingEvent> createMybatisDraft(int inserted) {
        doAnswer(
                        inv -> {
                            ((Concept) inv.getArgument(0)).setId(42L);
                            return null;
                        })
                .when(conceptMapper)
                .insertDraft(any());
        when(ncsUnitMapper.isUnlinkedAiConcept(42L)).thenReturn(true);
        when(ncsUnitMapper.insertLinksIgnore(eq(42L), anyList())).thenReturn(inserted);

        Logger logger = (Logger) LoggerFactory.getLogger(ConceptDraftService.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            // mybatis 기본 연결은 2개 (resources/ncs/category-defaults.json)
            service.createDraft(
                    "초안",
                    "mybatis",
                    com.vibenote.common.Level.JUNIOR,
                    "요약",
                    "본문",
                    null,
                    null,
                    null);
        } finally {
            logger.detachAppender(appender);
        }
        return appender.list;
    }

    @Test
    void K2a_AC3_기본_연결이_요청보다_적게_들어가면_카드와_카테고리를_WARN으로_남긴다() {
        List<ILoggingEvent> events = createMybatisDraft(1);

        assertThat(events).hasSize(1);
        assertThat(events.get(0).getLevel()).isEqualTo(Level.WARN);
        assertThat(events.get(0).getFormattedMessage()).contains("42").contains("mybatis");
    }

    @Test
    void K2a_AC3_기본_연결이_모두_들어가면_로그가_없다() {
        assertThat(createMybatisDraft(2)).isEmpty();
    }
}
