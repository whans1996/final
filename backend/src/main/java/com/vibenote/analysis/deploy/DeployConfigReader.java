package com.vibenote.analysis.deploy;

import com.vibenote.analysis.deploy.DeployConfig.Fact;
import com.vibenote.analysis.deploy.DeployConfig.Kind;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.SequenceNode;

/** Dockerfile·Docker Compose·GitHub Actions 파일에 적힌 사실을 줄 번호와 함께 읽는다 (AS-1 AC5). 해석하지 못하면 빈 목록이다. */
public final class DeployConfigReader {

    /** 파일 하나에서 보이는 사실 수. */
    static final int MAX_FACTS = 8;

    private static final int MAX_VALUE = 120;

    private static final Pattern INSTRUCTION = Pattern.compile("\\s*([A-Za-z]+)\\s+(.*)");
    private static final Pattern FROM =
            Pattern.compile("(?i)(?:--\\S+\\s+)*(\\S+)(?:\\s+AS\\s+(\\S+))?\\s*");
    private static final Pattern HEREDOC = Pattern.compile("<<-?[\"']?(\\w+)[\"']?");

    private DeployConfigReader() {}

    public static DeployConfig read(long fileId, String path, String content) {
        Kind kind = Kind.of(path);
        List<Fact> facts = List.of();
        if (kind != null && content != null) {
            try {
                facts =
                        switch (kind) {
                            case DOCKERFILE -> dockerfile(content);
                            case COMPOSE -> compose(content);
                            case WORKFLOW -> workflow(content);
                        };
            } catch (RuntimeException | StackOverflowError e) {
                facts = List.of(); // 깨진 파일: 무엇이 적혔는지 모른다
            }
        }
        return new DeployConfig(fileId, path, kind, facts.stream().limit(MAX_FACTS).toList());
    }

    /** 가린 값 표시. {@code [A=[REDACTED], B=1]}처럼 목록 안에 있으면 YAML이 깨지므로 읽는 동안만 대괄호 없는 낱말로 바꾼다. */
    private static final String HIDDEN = "[REDACTED]";

    private static final String HIDDEN_WORD = "‹REDACTED›";

    /** 줄 끝까지 가리면서 닫는 따옴표도 함께 사라진 목록 항목 ({@code - "A=‹REDACTED›}). */
    private static final Pattern OPEN_QUOTE =
            Pattern.compile("(?m)^([ \\t]*+-[ \\t]++([\"'])[^\"'\\n]*‹REDACTED›)(?=\\r?$)");

    private static String readable(String content) {
        return OPEN_QUOTE.matcher(content.replace(HIDDEN, HIDDEN_WORD)).replaceAll("$1$2");
    }

    private record Stage(String image, int line) {}

    private static List<Fact> dockerfile(String content) {
        String[] lines = content.split("\n", -1);
        Map<String, Stage> named = new HashMap<>();
        List<Stage> stages = new ArrayList<>();
        Fact expose = null;
        Fact start = null;
        boolean entrypoint = false;
        for (int i = 0; i < lines.length; i++) {
            int at = i + 1;
            if (lines[i].stripLeading().startsWith("#")) {
                continue;
            }
            StringBuilder joined = new StringBuilder(lines[i].stripTrailing());
            while (!joined.isEmpty()
                    && joined.charAt(joined.length() - 1) == '\\'
                    && i + 1 < lines.length) {
                joined.setLength(joined.length() - 1);
                i++;
                if (!lines[i].stripLeading().startsWith("#")) {
                    joined.append(lines[i].strip());
                } else {
                    joined.append('\\'); // 이어진 줄 사이의 주석은 건너뛰고 계속 잇는다
                }
            }
            Matcher m = INSTRUCTION.matcher(joined);
            if (!m.matches()) {
                continue;
            }
            String value = m.group(2).strip();
            switch (m.group(1).toUpperCase(Locale.ROOT)) {
                case "FROM" -> {
                    Matcher f = FROM.matcher(value);
                    if (f.matches()) {
                        Stage stage =
                                named.getOrDefault(
                                        f.group(1).toLowerCase(Locale.ROOT),
                                        new Stage(f.group(1), at));
                        if (f.group(2) != null) {
                            named.put(f.group(2).toLowerCase(Locale.ROOT), stage);
                        }
                        stages.add(stage);
                        // 앞 단계의 포트·시작 명령은 실행 이미지의 것이 아니다
                        expose = null;
                        start = null;
                        entrypoint = false;
                    }
                }
                case "EXPOSE" -> {
                    String ports = value.replaceAll("\\s+", ", ");
                    expose =
                            expose == null
                                    ? fact("여는 포트", ports, at)
                                    : fact("여는 포트", expose.value() + ", " + ports, expose.line());
                }
                case "ENTRYPOINT" -> {
                    start = fact("시작 명령", value, at);
                    entrypoint = true;
                }
                case "CMD" -> {
                    if (!entrypoint) {
                        start = fact("시작 명령", value, at);
                    }
                }
                case "RUN", "COPY", "ADD" -> {
                    Matcher h = HEREDOC.matcher(value);
                    if (h.find()) {
                        while (i + 1 < lines.length && !lines[++i].strip().equals(h.group(1))) {
                            // heredoc 본문은 Dockerfile 명령이 아니다
                        }
                    }
                }
                default -> {}
            }
        }
        if (stages.isEmpty()) {
            return List.of();
        }
        List<Fact> facts = new ArrayList<>();
        Stage last = stages.getLast();
        stages.stream()
                .limit(stages.size() - 1L)
                .distinct()
                .filter(s -> !s.equals(last))
                .limit(MAX_FACTS - 3L)
                .forEach(s -> facts.add(fact("빌드 이미지", s.image(), s.line())));
        facts.add(fact("실행 이미지", last.image(), last.line()));
        if (expose != null) {
            facts.add(expose);
        }
        if (start != null) {
            facts.add(start);
        }
        facts.sort(Comparator.comparingInt(Fact::line));
        return facts;
    }

    private static List<Fact> compose(String content) {
        List<Fact> facts = new ArrayList<>();
        if (!(value(root(content), "services") instanceof MappingNode services)) {
            return facts;
        }
        for (NodeTuple service : services.getValue()) {
            List<String> parts = new ArrayList<>();
            Node body = service.getValueNode();
            if (text(value(body, "image")) != null) {
                parts.add(text(value(body, "image")));
            }
            if (value(body, "build") != null) {
                parts.add("직접 빌드");
            }
            if (value(body, "ports") instanceof SequenceNode ports && !ports.getValue().isEmpty()) {
                List<String> shown = new ArrayList<>();
                for (Node p : ports.getValue()) {
                    String target = text(value(p, "target"));
                    String published = text(value(p, "published"));
                    String port =
                            target == null || published == null
                                    ? target != null ? target : text(p)
                                    : published + ":" + target;
                    if (port != null) {
                        shown.add(port);
                    }
                }
                parts.add("포트 " + String.join(", ", shown));
            }
            // <<·extends의 내용까지 합치지 않는다. 적혀 있지 않다고 잘못 말하지 않게 이어받는다고만 쓴다
            if (value(body, "<<") != null
                    || value(body, "extends") != null
                    || !(body instanceof MappingNode)) {
                parts.add("다른 설정을 이어받음");
            }
            String name = text(service.getKeyNode());
            facts.add(
                    fact(
                            "서비스 " + (name == null ? "(이름을 읽지 못함)" : name),
                            parts.isEmpty() ? "이미지·포트가 적혀 있지 않음" : String.join(" · ", parts),
                            line(service.getKeyNode())));
            if (facts.size() == MAX_FACTS) {
                break;
            }
        }
        return facts;
    }

    private static List<Fact> workflow(String content) {
        List<Fact> facts = new ArrayList<>();
        if (!(root(content) instanceof MappingNode root)) {
            return facts;
        }
        for (NodeTuple entry : root.getValue()) {
            String key = text(entry.getKeyNode());
            Node body = entry.getValueNode();
            String label =
                    switch (key == null ? "" : key) {
                        case "name" -> "이름";
                        case "on" -> "시작 조건";
                        case "jobs" -> "작업";
                        default -> null;
                    };
            String names = label == null ? "" : names(body);
            if (!names.isEmpty()) {
                facts.add(fact(label, names, line(entry.getKeyNode())));
            }
        }
        return facts;
    }

    /** 글자 하나, 목록의 글자들, 묶음의 이름들을 쉼표로 잇는다. */
    private static String names(Node node) {
        List<String> names = new ArrayList<>();
        if (node instanceof SequenceNode s) {
            s.getValue().forEach(n -> names.add(text(n)));
        } else if (node instanceof MappingNode m) {
            m.getValue().forEach(t -> names.add(text(t.getKeyNode())));
        } else {
            names.add(text(node));
        }
        names.removeIf(n -> n == null || n.isBlank());
        return String.join(", ", names);
    }

    /** 값을 만들지 않고 구조만 읽는다 (별칭을 펼치지 않아 부풀린 파일에도 안전하다). */
    private static Node root(String content) {
        return new Yaml(new SafeConstructor(new LoaderOptions()))
                .compose(new StringReader(readable(content)));
    }

    private static Node value(Node node, String key) {
        if (node instanceof MappingNode m) {
            for (NodeTuple t : m.getValue()) {
                if (key.equals(text(t.getKeyNode()))) {
                    return t.getValueNode();
                }
            }
        }
        return null;
    }

    private static String text(Node node) {
        return node instanceof ScalarNode s ? s.getValue().replace(HIDDEN_WORD, HIDDEN) : null;
    }

    private static int line(Node node) {
        return node.getStartMark().getLine() + 1;
    }

    private static Fact fact(String label, String value, int line) {
        return new Fact(clip(label), clip(value), line);
    }

    private static String clip(String s) {
        return s.length() <= MAX_VALUE ? s : s.substring(0, MAX_VALUE - 1) + "…";
    }
}
