package com.vibenote.news;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.common.IntegrationTestBase;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** FR-1f AC73: 수집 출처는 data/datasets.json에 등록한 것과 같다 (규칙 11, 새 외부 데이터는 먼저 등록). */
class NewsPropertiesTest extends IntegrationTestBase {

    @Autowired NewsProperties props;

    @Test
    void AC73_피드_목록은_datasets_json_DS13_sources와_같고_DS12가_등록돼_있다() {
        JsonNode datasets =
                JsonMapper.builder()
                        .build()
                        .readTree(Path.of("../data/datasets.json").toFile())
                        .path("datasets");
        List<NewsProperties.Feed> registered = new ArrayList<>();
        boolean hackerNews = false;
        for (JsonNode ds : datasets) {
            if ("DS-12".equals(ds.path("id").asString(""))) {
                hackerNews = "runtime".equals(ds.path("split").asString(""));
            }
            if ("DS-13".equals(ds.path("id").asString(""))) {
                assertThat(ds.path("split").asString("")).isEqualTo("runtime");
                assertThat(ds.path("license").asString("")).contains("200자").contains("언론사");
                for (JsonNode source : ds.path("sources")) {
                    registered.add(
                            new NewsProperties.Feed(
                                    source.path("name").asString(""),
                                    source.path("url").asString("")));
                }
            }
        }

        assertThat(hackerNews).as("DS-12 Hacker News 등록").isTrue();
        assertThat(props.feeds()).isNotEmpty().containsExactlyElementsOf(registered);
        assertThat(props.feeds())
                .allSatisfy(f -> assertThat(f.name().length()).isLessThanOrEqualTo(30));
        assertThat(props.hackerNewsTop()).isEqualTo(30);
        assertThat(props.perFeed()).isEqualTo(10);
        assertThat(props.tagBatch()).isEqualTo(20);
        assertThat(props.tagRounds()).isEqualTo(3);
    }
}
