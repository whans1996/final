package com.vibenote.concept.ncs;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * 카테고리 → 기본 NCS 능력단위 코드 ({@code classpath:ncs/category-defaults.json}, K-2a spec 4절 표). 시드 생성기
 * ({@code scripts/seed-build.mjs}, AC2)와 AI 초안 카드 연결(AC3)이 같은 파일을 읽는다. 기동 때 한 번 읽고 파일이 없으면 기동 실패.
 */
@Component
public class NcsCategoryDefaults {

    static final String PATH = "ncs/category-defaults.json";

    private final Map<String, List<String>> codesByCategory;

    public NcsCategoryDefaults() {
        ClassPathResource resource = new ClassPathResource(PATH);
        if (!resource.exists()) {
            throw new IllegalStateException("NCS 카테고리 기본 연결 파일이 없습니다: " + PATH);
        }
        try (InputStream in = resource.getInputStream()) {
            Map<String, List<String>> read =
                    JsonMapper.builder()
                            .build()
                            .readValue(
                                    in,
                                    new TypeReference<LinkedHashMap<String, List<String>>>() {});
            Map<String, List<String>> copy = new LinkedHashMap<>();
            read.forEach((category, codes) -> copy.put(category, List.copyOf(codes)));
            this.codesByCategory = Map.copyOf(copy);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** 그 카테고리의 기본 능력단위 코드. 표에 없는 카테고리면 빈 목록 */
    public List<String> codesFor(String category) {
        return category == null ? List.of() : codesByCategory.getOrDefault(category, List.of());
    }
}
