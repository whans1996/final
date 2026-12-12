package com.vibenote.job;

import com.vibenote.concept.ncs.NcsUnitService;
import com.vibenote.concept.ncs.dto.NcsUnitSummaryResponse;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 직무 ↔ NCS 세분류·환승역·채용 검색어 ({@code classpath:ncs/job-roles.json}, WP-8 1.3절). 기동 때 한 번 읽어 형식을
 * 검사하고(6개 직무가 고정 순서로 한 번씩, 환승역 3개 이하), 모든 빈이 만들어진 뒤(Flyway 이후) {@code ncs_units}와 대조한다(세분류에 능력단위가
 * 있음, 환승역은 있는 능력단위이고 다른 세분류). 어긋나면 기동 실패.
 */
@Component
public class JobRoles implements SmartInitializingSingleton {

    static final String PATH = "ncs/job-roles.json";
    static final int MAX_RELATED = 3;
    static final String QUERY_PLACEHOLDER = "{query}";

    private final Map<JobRole, JobDefinition> byRole;
    private final String searchUrlTemplate;
    private final NcsUnitService ncsUnitService;

    @Autowired
    public JobRoles(NcsUnitService ncsUnitService) {
        this(PATH, ncsUnitService);
    }

    JobRoles(String path, NcsUnitService ncsUnitService) {
        this.ncsUnitService = ncsUnitService;
        ClassPathResource resource = new ClassPathResource(path);
        if (!resource.exists()) {
            throw new IllegalStateException("직무 정의 파일이 없습니다: " + path);
        }
        JsonNode root;
        try (InputStream in = resource.getInputStream()) {
            root = JsonMapper.builder().build().readTree(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        this.searchUrlTemplate = text(root, "searchUrlTemplate", path);
        if (!searchUrlTemplate.startsWith("https://")
                || !searchUrlTemplate.contains(QUERY_PLACEHOLDER)) {
            throw invalid(path, "searchUrlTemplate은 https:// 주소이고 {query}가 있어야 합니다");
        }
        List<JobDefinition> read = new ArrayList<>();
        JsonNode roles = root.get("roles");
        if (roles == null || !roles.isArray()) {
            throw invalid(path, "roles 배열이 없습니다");
        }
        for (JsonNode node : roles) {
            String code = text(node, "code", path);
            JobRole role =
                    JobRole.parse(code).orElseThrow(() -> invalid(path, "모르는 직무 코드: " + code));
            List<String> related = strings(node, "related", path);
            if (related.size() > MAX_RELATED || new HashSet<>(related).size() != related.size()) {
                throw invalid(path, code + " 환승역은 서로 다른 능력단위 " + MAX_RELATED + "개 이하여야 합니다");
            }
            List<String> jobsCd = strings(node, "work24JobsCd", path);
            if (jobsCd.isEmpty() || !jobsCd.stream().allMatch(cd -> cd.matches("[0-9]{3}"))) {
                throw invalid(path, code + " work24JobsCd는 3자리 직종코드 1개 이상이어야 합니다");
            }
            List<String> titleKeywords = strings(node, "titleKeywords", path);
            if (titleKeywords.isEmpty() || titleKeywords.stream().anyMatch(String::isBlank)) {
                throw invalid(path, code + " titleKeywords는 빈 값이 아닌 말 1개 이상이어야 합니다");
            }
            read.add(
                    new JobDefinition(
                            role,
                            text(node, "name", path),
                            text(node, "subClass", path),
                            text(node, "description", path),
                            related,
                            text(node, "jobSearch", path),
                            jobsCd,
                            titleKeywords));
        }
        List<JobRole> order = read.stream().map(JobDefinition::role).toList();
        if (!order.equals(List.of(JobRole.values()))) {
            throw invalid(
                    path, "roles는 " + List.of(JobRole.values()) + " 순서로 한 번씩 있어야 합니다: " + order);
        }
        Map<JobRole, JobDefinition> map = new EnumMap<>(JobRole.class);
        read.forEach(d -> map.put(d.role(), d));
        this.byRole = map;
    }

    @Override
    public void afterSingletonsInstantiated() {
        Map<String, String> subClassByCode = new java.util.HashMap<>();
        for (NcsUnitSummaryResponse unit : ncsUnitService.list(null)) {
            subClassByCode.put(unit.code(), unit.subClass());
        }
        validateUnits(subClassByCode);
    }

    /** {@code ncs_units}(코드 → 세분류)와 대조한다. 어긋나면 IllegalStateException (기동 실패). */
    void validateUnits(Map<String, String> subClassByCode) {
        Set<String> problems = new java.util.LinkedHashSet<>();
        for (JobDefinition def : all()) {
            if (!subClassByCode.containsValue(def.subClass())) {
                problems.add(def.role() + " 세분류 '" + def.subClass() + "'의 능력단위가 ncs_units에 없습니다");
            }
            for (String code : def.related()) {
                String unitSubClass = subClassByCode.get(code);
                if (unitSubClass == null) {
                    problems.add(def.role() + " 환승역 " + code + "이 ncs_units에 없습니다");
                } else if (def.subClass().equals(unitSubClass)) {
                    problems.add(def.role() + " 환승역 " + code + "은 같은 세분류입니다 (다른 세분류여야 합니다)");
                }
            }
        }
        if (!problems.isEmpty()) {
            throw new IllegalStateException(PATH + " 이(가) ncs_units와 맞지 않습니다: " + problems);
        }
    }

    /** 고정 순서의 6개 직무. */
    public List<JobDefinition> all() {
        return List.copyOf(byRole.values());
    }

    public JobDefinition get(JobRole role) {
        return byRole.get(role);
    }

    /** 고용24 채용정보 검색 주소 (AC16). 검색어를 UTF-8로 URL 인코딩한다. */
    public String searchUrl(JobDefinition def) {
        return searchUrlTemplate.replace(
                QUERY_PLACEHOLDER,
                URLEncoder.encode(def.searchQuery(), StandardCharsets.UTF_8).replace("+", "%20"));
    }

    private static String text(JsonNode node, String field, String path) {
        JsonNode value = node.get(field);
        if (value == null || !value.isString() || value.asString().isBlank()) {
            throw invalid(path, "'" + field + "'이(가) 비어 있습니다");
        }
        return value.asString().strip();
    }

    private static List<String> strings(JsonNode node, String field, String path) {
        JsonNode value = node.get(field);
        if (value == null || !value.isArray()) {
            throw invalid(path, "'" + field + "' 배열이 없습니다");
        }
        List<String> out = new ArrayList<>();
        for (JsonNode item : value) {
            if (!item.isString() || item.asString().isBlank()) {
                throw invalid(path, "'" + field + "'에 빈 값이 있습니다");
            }
            out.add(item.asString().strip());
        }
        return out;
    }

    private static IllegalStateException invalid(String path, String message) {
        return new IllegalStateException(path + " 형식 오류: " + message);
    }
}
