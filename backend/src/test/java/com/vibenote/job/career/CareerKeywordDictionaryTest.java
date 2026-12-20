package com.vibenote.job.career;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.common.IntegrationTestBase;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** UX-7 AC83·AC86 사전·트랙 이름이 시드와 맞는지 (카드 이름을 바꾸면 여기서 알린다). */
class CareerKeywordDictionaryTest extends IntegrationTestBase {

    @Autowired JdbcTemplate jdbc;

    @Test
    void UX7_AC83_별칭_사전의_카드는_모두_공개_시드_카드다() {
        List<String> published =
                jdbc.queryForList(
                        "SELECT name FROM concepts WHERE status = 'PUBLISHED'", String.class);

        assertThat(PostingKeywords.ALIASES)
                .allSatisfy(alias -> assertThat(published).contains(alias.cardName()));
    }

    @Test
    void UX7_AC86_직무마다_트랙이_시드에_있다() {
        List<String> tracks =
                jdbc.queryForList("SELECT track_key FROM concept_tracks", String.class);

        for (CareerJobRole role : CareerJobRole.values()) {
            assertThat(tracks).containsAll(role.trackKeys());
        }
    }
}
