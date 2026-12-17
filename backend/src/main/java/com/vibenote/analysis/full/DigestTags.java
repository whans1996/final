package com.vibenote.analysis.full;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 파일 요약 태그 목록 {@code analysis/digest-tags.json} (AX-1 AC12). 목록 밖 태그는 버린다. */
public final class DigestTags {

    public static final String RESOURCE = "analysis/digest-tags.json";
    private static final List<String> TAGS = load();

    private DigestTags() {}

    public static List<String> all() {
        return TAGS;
    }

    /** 목록에 있는 태그만 순서대로 최대 3개 (중복 없음). */
    public static List<String> filter(List<String> tags) {
        if (tags == null) {
            return List.of();
        }
        Set<String> out = new LinkedHashSet<>();
        for (String tag : tags) {
            if (tag != null && TAGS.contains(tag.trim())) {
                out.add(tag.trim());
            }
            if (out.size() == 3) {
                break;
            }
        }
        return new ArrayList<>(out);
    }

    private static List<String> load() {
        try (InputStream in = new ClassPathResource(RESOURCE).getInputStream()) {
            JsonNode root = JsonMapper.builder().build().readTree(in);
            List<String> tags = new ArrayList<>();
            root.path("tags").forEach(t -> tags.add(t.asString()));
            return List.copyOf(tags);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
