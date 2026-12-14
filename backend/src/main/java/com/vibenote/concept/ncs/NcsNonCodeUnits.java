package com.vibenote.concept.ncs;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * 코드로 다루지 않는 NCS 능력단위 ({@code classpath:ncs/non-code-units.json}, UC-6 C3). 관리·계획·면담·물리 보안처럼 코드 카드로
 * 배우기 어려운 단위라 "카드가 아직 없는 단위"와 구분해 보인다. 기동 때 한 번 읽고 파일이 없으면 기동 실패.
 */
@Component
public class NcsNonCodeUnits {

    static final String PATH = "ncs/non-code-units.json";

    /** 파일 한 항목. reason은 사람이 읽는 근거다 */
    record Entry(String code, String name, String reason) {}

    private final Set<String> codes;

    public NcsNonCodeUnits() {
        ClassPathResource resource = new ClassPathResource(PATH);
        if (!resource.exists()) {
            throw new IllegalStateException("코드 밖 NCS 능력단위 파일이 없습니다: " + PATH);
        }
        try (InputStream in = resource.getInputStream()) {
            List<Entry> entries =
                    JsonMapper.builder().build().readValue(in, new TypeReference<List<Entry>>() {});
            this.codes = entries.stream().map(Entry::code).collect(Collectors.toUnmodifiableSet());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** 코드로 다루는 단위면 true */
    public boolean codeCovered(String code) {
        return !codes.contains(code);
    }

    Set<String> codes() {
        return codes;
    }
}
