package com.vibenote.analysis.explain;

import com.vibenote.common.Level;
import com.vibenote.llm.LlmStage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * 수준별 프롬프트 템플릿 ({@code classpath:prompts/<stage>/<level>.md}). {@code {{name}}} 자리를 값으로 한 번에 바꾼다. 값
 * 안의 {@code {{...}}}(예: Vue 템플릿)는 다시 바꾸지 않는다. 읽은 템플릿은 캐시한다.
 *
 * <p>템플릿에 {@code {{levelGuide}}} 자리가 있고 호출부가 값을 주지 않으면 그 수준의 기준표({@code
 * prompts/_levels/<level>.md})로 채운다 (F-27b AC1). 기준표는 기동 때가 아니라 처음 필요할 때 읽는다.
 */
@Component
public class PromptTemplates {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\w+)}}");

    /** 수준 기준표 자리 이름. */
    static final String LEVEL_GUIDE = "levelGuide";

    static final String LEVELS_DIR = "prompts/_levels/";

    private final Map<String, String> cache = new ConcurrentHashMap<>();
    private final String levelsDir;

    public PromptTemplates() {
        this(LEVELS_DIR);
    }

    PromptTemplates(String levelsDir) {
        this.levelsDir = levelsDir;
    }

    public String render(LlmStage stage, Level level, Map<String, String> values) {
        return fill(path(stage, level), level, values);
    }

    /**
     * 수준과 무관한 템플릿 {@code prompts/<stage>/common.md} (F-27b QUIZ_CHECK). {@code {{levelGuide}}}를 쓸 수
     * 없다.
     */
    public String render(LlmStage stage, Map<String, String> values) {
        return fill(commonPath(stage), null, values);
    }

    static String commonPath(LlmStage stage) {
        return "prompts/" + stage.key() + "/common.md";
    }

    private String fill(String path, Level level, Map<String, String> values) {
        String template = cache.computeIfAbsent(path, PromptTemplates::load);
        Matcher m = PLACEHOLDER.matcher(template);
        StringBuilder out = new StringBuilder(template.length());
        while (m.find()) {
            String value = values.get(m.group(1));
            if (value == null && level != null && LEVEL_GUIDE.equals(m.group(1))) {
                value = levelGuide(level);
            }
            if (value == null) {
                throw new IllegalStateException(path + "의 {{" + m.group(1) + "}} 값이 없습니다.");
            }
            m.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        m.appendTail(out);
        return out.toString();
    }

    static String path(LlmStage stage, Level level) {
        return "prompts/" + stage.key() + "/" + level.name().toLowerCase(Locale.ROOT) + ".md";
    }

    static String levelGuidePath(Level level) {
        return LEVELS_DIR + level.name().toLowerCase(Locale.ROOT) + ".md";
    }

    private String levelGuide(Level level) {
        String guidePath = levelsDir + level.name().toLowerCase(Locale.ROOT) + ".md";
        return cache.computeIfAbsent(guidePath, PromptTemplates::load).strip();
    }

    private static String load(String path) {
        ClassPathResource resource = new ClassPathResource(path);
        if (!resource.exists()) {
            throw new IllegalStateException("프롬프트 템플릿·수준 기준표가 없습니다: " + path);
        }
        try (InputStream in = resource.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
