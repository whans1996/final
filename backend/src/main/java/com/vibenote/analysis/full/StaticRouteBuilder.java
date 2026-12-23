package com.vibenote.analysis.full;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.ApiDetector;
import com.vibenote.analysis.explain.ApiEndpoint;
import com.vibenote.analysis.explain.JsApiRoutes;
import com.vibenote.analysis.flow.FileSymbol;
import com.vibenote.analysis.flow.FileSymbols;
import com.vibenote.analysis.flow.SymbolLocator;
import com.vibenote.analysis.flow.SymbolRange;
import com.vibenote.analysis.pipeline.Layer;
import com.vibenote.analysis.structure.AnalysisStructureResponse;
import com.vibenote.analysis.structure.EdgeType;
import com.vibenote.analysis.structure.HttpCallSite;
import com.vibenote.analysis.structure.StructureEdge;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * API 엔드포인트마다 코드로 정적 요청 경로를 만든다 (AX-1 AC22). 순서는 FE 호출 위치(구조 그래프 HTTP 호출) → 컨트롤러 메서드 → 서비스 메서드 → 매퍼
 * 메서드 → 매퍼 XML 문장이다. 다음 단계는 앞 단계 메서드 본문의 {@code 이름.메서드(} 호출 중, 앞 파일이 코드로 참조하는(IMPORT 간선) 다음 층 파일에
 * 실제로 선언된 메서드만 잇는다. 찾지 못하면 거기서 멈춘다 (단계를 지어내지 않는다). LLM을 쓰지 않는 순수 함수다.
 *
 * <p>Spring Data 리포지토리는 상속한 메서드({@code save} 등)도 잇고 엔티티·테이블을 마지막 단계로 둔다 (AS-1 AC4). Next.js App
 * Router의 {@code route.ts}는 가져온 함수를 {@link #MAX_SERVER_STEPS}개까지 따라간다 (AS-1 AC6).
 */
public final class StaticRouteBuilder {

    private static final Pattern CALL =
            Pattern.compile(
                    "\\b([A-Za-z_$][\\w$]*)\\s*(\\(\\s*\\))?\\s*\\.\\s*([A-Za-z_$][\\w$]*)\\s*\\(");

    /** 라우트 파일 뒤에 잇는 서버 함수 단계 수 상한. */
    static final int MAX_SERVER_STEPS = 4;

    /** 데이터를 바꾸는 리포지토리 메서드 이름. */
    private static final Pattern WRITES =
            Pattern.compile("^(?:save|delete|remove|insert|update|persist)");

    private StaticRouteBuilder() {}

    /**
     * @param files 분석 파일 (원문 포함)
     * @param structure 같은 파일로 계산한 구조 (간선 상한 없이). HTTP 호출 위치와 IMPORT·MYBATIS 간선을 쓴다
     * @param apis 경로를 만들 엔드포인트 ({@link ApiDetector#scan}의 apis)
     */
    public static List<StaticRoute> build(
            List<AnalysisFile> files, AnalysisStructureResponse structure, List<ApiEndpoint> apis) {
        Map<Long, AnalysisFile> byId = new HashMap<>();
        files.forEach(f -> byId.put(f.getId(), f));
        Map<Long, List<StructureEdge>> imports = new HashMap<>();
        Map<Long, List<StructureEdge>> mybatis = new HashMap<>();
        for (StructureEdge e : structure.edges()) {
            if (e.type() == EdgeType.IMPORT) {
                imports.computeIfAbsent(e.from(), k -> new ArrayList<>()).add(e);
            } else if (e.type() == EdgeType.MYBATIS) {
                mybatis.computeIfAbsent(e.from(), k -> new ArrayList<>()).add(e);
            }
        }
        Map<Long, List<FileSymbol>> symbols = new HashMap<>();
        Map<Long, List<ApiDetector.Handler>> handlers = new HashMap<>();
        Builder b =
                new Builder(
                        byId,
                        imports,
                        mybatis,
                        symbols,
                        new HashMap<>(),
                        new HashMap<>(),
                        new HashMap<>());
        JsServerCalls server = new JsServerCalls(byId);

        List<StaticRoute> routes = new ArrayList<>();
        for (ApiEndpoint api : apis) {
            AnalysisFile controller = api.fileId() == null ? null : byId.get(api.fileId());
            if (controller == null) {
                continue;
            }
            List<RouteStep> steps = new ArrayList<>();
            RouteStep fe = b.feStep(structure.httpCalls(), api);
            if (fe != null) {
                steps.add(fe);
            }
            if (JsApiRoutes.isNextAppRoute(controller.getPath())) {
                steps.addAll(b.nextSteps(controller, api.method(), server));
                routes.add(ordered(api, steps));
                continue;
            }
            String handler =
                    handlers
                            .computeIfAbsent(
                                    controller.getId(),
                                    id ->
                                            isJava(controller)
                                                    ? ApiDetector.handlers(controller.getContent())
                                                    : List.of())
                            .stream()
                            .filter(h -> h.api().method().equals(api.method()))
                            .filter(h -> h.api().path().equals(api.path()))
                            .map(ApiDetector.Handler::name)
                            .filter(Objects::nonNull)
                            .findFirst()
                            .orElse(null);
            FileSymbol method = handler == null ? null : b.method(controller, handler);
            steps.add(b.step(controller, method));
            AnalysisFile from = controller;
            FileSymbol at = method;
            // 컨트롤러 → (서비스) → 매퍼. 서비스를 건너뛰고 매퍼를 바로 부르는 컨트롤러도 잇는다
            List<Set<String>> next =
                    List.of(
                            Set.of(Layer.SERVICE.value(), Layer.MAPPER.value()),
                            Set.of(Layer.MAPPER.value()));
            for (Set<String> layers : next) {
                if (at == null || Layer.MAPPER.value().equals(from.getLayer())) {
                    break;
                }
                Callee callee = b.callee(from, at, layers, !"GET".equals(api.method()));
                if (callee == null) {
                    at = null;
                    break;
                }
                steps.add(b.step(callee.file(), callee.method()));
                from = callee.file();
                at = callee.method();
            }
            if (at != null && Layer.MAPPER.value().equals(from.getLayer()) && isJava(from)) {
                RouteStep xml = b.xmlStep(from, at.name());
                RouteStep last = xml != null ? xml : b.entityStep(from, at.name());
                if (last != null) {
                    steps.add(last);
                }
            }
            routes.add(ordered(api, steps));
        }
        return routes;
    }

    private static StaticRoute ordered(ApiEndpoint api, List<RouteStep> steps) {
        List<RouteStep> ordered = new ArrayList<>();
        for (int i = 0; i < steps.size(); i++) {
            ordered.add(steps.get(i).withOrder(i + 1));
        }
        return new StaticRoute(api.method(), api.path(), ordered);
    }

    private static boolean isJava(AnalysisFile f) {
        return f.getPath().toLowerCase(Locale.ROOT).endsWith(".java");
    }

    private record Callee(AnalysisFile file, FileSymbol method) {}

    private record Builder(
            Map<Long, AnalysisFile> byId,
            Map<Long, List<StructureEdge>> imports,
            Map<Long, List<StructureEdge>> mybatis,
            Map<Long, List<FileSymbol>> symbols,
            Map<Long, String> masks,
            Map<Long, Optional<JpaRepositories.Repository>> repositories,
            Map<Long, Optional<JpaRepositories.Entity>> entities) {

        /** Spring Data 리포지토리 인터페이스면 그 정보, 아니면 null. */
        JpaRepositories.Repository repository(AnalysisFile f) {
            return repositories
                    .computeIfAbsent(
                            f.getId(),
                            id ->
                                    Optional.ofNullable(
                                            isJava(f)
                                                    ? JpaRepositories.repository(
                                                            f.getContent(), baseName(f.getPath()))
                                                    : null))
                    .orElse(null);
        }

        /** 리포지토리가 물려받은 메서드. 선언이 이 파일에 없으므로 상속 선언 줄을 근거로 둔다 (AS-1 AC4). */
        private FileSymbol inherited(AnalysisFile f, String name) {
            if (!Layer.MAPPER.value().equals(f.getLayer())) {
                return null;
            }
            JpaRepositories.Repository repo = repository(f);
            return repo == null || !repo.inherited().contains(name)
                    ? null
                    : new FileSymbol(
                            name, FileSymbol.Kind.METHOD, repo.startLine(), repo.endLine());
        }

        /** 리포지토리가 다루는 엔티티. 쿼리를 직접 쓴 메서드는 다른 테이블을 볼 수 있어 잇지 않는다 (AS-1 AC4). */
        RouteStep entityStep(AnalysisFile repository, String method) {
            JpaRepositories.Repository repo = repository(repository);
            if (repo == null || repo.custom().contains(method)) {
                return null;
            }
            List<AnalysisFile> named =
                    imports.getOrDefault(repository.getId(), List.of()).stream()
                            .map(e -> byId.get(e.to()))
                            .filter(Objects::nonNull)
                            .filter(StaticRouteBuilder::isJava)
                            .filter(f -> baseName(f.getPath()).equals(repo.entity()))
                            .distinct()
                            .toList();
            if (named.size() != 1) {
                return null;
            }
            AnalysisFile f = named.getFirst();
            JpaRepositories.Entity entity =
                    entities.computeIfAbsent(
                                    f.getId(),
                                    id ->
                                            Optional.ofNullable(
                                                    JpaRepositories.entity(
                                                            f.getContent(), repo.entity())))
                            .orElse(null);
            return entity == null
                    ? null
                    : new RouteStep(
                            0,
                            f.getLayer(),
                            f.getId(),
                            f.getPath(),
                            null,
                            entity.startLine(),
                            entity.endLine(),
                            null,
                            true,
                            entity.table());
        }

        /** Next.js 라우트 함수와 거기서 이어지는 서버 함수들 (AS-1 AC6). */
        List<RouteStep> nextSteps(AnalysisFile route, String httpMethod, JsServerCalls server) {
            List<RouteStep> steps = new ArrayList<>();
            FileSymbol at = method(route, httpMethod);
            steps.add(step(route, at));
            AnalysisFile from = route;
            Set<String> seen = new HashSet<>();
            seen.add(route.getId() + " " + httpMethod);
            while (at != null && steps.size() <= MAX_SERVER_STEPS) {
                JsServerCalls.Target target = server.next(from, at);
                if (target == null
                        || !seen.add(target.file().getId() + " " + target.function().name())) {
                    break;
                }
                from = target.file();
                at = target.function();
                steps.add(
                        new RouteStep(
                                0,
                                RouteStep.SERVER,
                                from.getId(),
                                from.getPath(),
                                at.name(),
                                at.startLine(),
                                at.endLine(),
                                null,
                                true));
            }
            return steps;
        }

        String masked(AnalysisFile f) {
            return masks.computeIfAbsent(
                    f.getId(), id -> SymbolLocator.maskCode(f.getContent(), f.getPath()));
        }

        List<FileSymbol> symbols(AnalysisFile f) {
            return symbols.computeIfAbsent(
                    f.getId(), id -> FileSymbols.list(f.getContent(), f.getPath()));
        }

        /** 그 이름의 메서드 선언 (같은 이름이 여럿이면 본문이 있는 첫 것). */
        FileSymbol method(AnalysisFile f, String name) {
            List<FileSymbol> found =
                    symbols(f).stream()
                            .filter(s -> s.kind() != FileSymbol.Kind.CONSTRUCTOR)
                            .filter(s -> s.name().equals(name))
                            .toList();
            return found.stream()
                    .filter(s -> s.endLine() > s.startLine())
                    .findFirst()
                    .orElse(found.isEmpty() ? null : found.get(0));
        }

        RouteStep step(AnalysisFile f, FileSymbol m) {
            return new RouteStep(
                    0,
                    f.getLayer(),
                    f.getId(),
                    f.getPath(),
                    m == null ? null : m.name(),
                    m == null ? null : m.startLine(),
                    m == null ? null : m.endLine(),
                    null,
                    true);
        }

        /** 이 API를 부르는 FE 호출 위치 중 (파일 ID, 줄) 첫 것. 그 줄을 감싸는 가장 안쪽 함수가 단계 메서드다. */
        RouteStep feStep(List<HttpCallSite> calls, ApiEndpoint api) {
            HttpCallSite site =
                    calls.stream()
                            .filter(c -> c.method().equals(api.method()))
                            .filter(c -> c.path().equals(api.path()))
                            .filter(c -> byId.containsKey(c.fromFileId()))
                            .min(
                                    Comparator.comparingLong(HttpCallSite::fromFileId)
                                            .thenComparingInt(HttpCallSite::line))
                            .orElse(null);
            if (site == null) {
                return null;
            }
            AnalysisFile f = byId.get(site.fromFileId());
            FileSymbol around =
                    symbols(f).stream()
                            .filter(s -> s.startLine() <= site.line() && site.line() <= s.endLine())
                            .min(Comparator.comparingInt(s -> s.endLine() - s.startLine()))
                            .orElse(null);
            if (around != null) {
                return step(f, around);
            }
            return new RouteStep(
                    0,
                    f.getLayer(),
                    f.getId(),
                    f.getPath(),
                    null,
                    site.line(),
                    site.line(),
                    null,
                    true);
        }

        /**
         * {@code at} 본문에서 부르는 메서드 중 {@code from}이 참조하는 {@code layers} 층 파일에 선언된 첫 것. 인터페이스 대신 그 구현
         * ({@code 이름Impl} 등, 같은 층에서 인터페이스를 참조하는 파일)에 본문이 있으면 구현을 고른다.
         *
         * <p>쓰는 요청({@code write})이 Spring Data 리포지토리를 먼저 조회하고 나중에 저장하면 저장하는 쪽을 고른다: 글 등록 흐름이 작성자를
         * 찾는 테이블에서 끝나지 않게 (AS-1 AC4). MyBatis 매퍼는 첫 호출 그대로다.
         */
        Callee callee(AnalysisFile from, FileSymbol at, Set<String> layers, boolean write) {
            List<AnalysisFile> targets = new ArrayList<>();
            for (StructureEdge e : imports.getOrDefault(from.getId(), List.of())) {
                AnalysisFile to = byId.get(e.to());
                if (to != null
                        && !to.getId().equals(from.getId())
                        && layers.contains(to.getLayer())) {
                    targets.add(to);
                }
            }
            if (targets.isEmpty()) {
                return null;
            }
            // 주석·문자열 속 호출(예: `// service.delete();`)은 실제 호출이 아니다 (AC22, Codex 리뷰)
            String body = lines(masked(from), at.startLine(), at.endLine());
            Matcher m = CALL.matcher(body);
            Callee read = null;
            while (m.find()) {
                // 수신자(필드·인자·클래스 이름)의 타입을 알면 그 파일만 본다. 모르는데 같은 이름 메서드가 여러 파일에 있으면 확정할 수 없어
                // 거기서 멈춘다 (AC22 "단계를 지어내지 않는다", Codex 리뷰)
                String receiver = m.group(2) == null ? m.group(1) : null;
                String type = receiver == null ? null : declaredType(from, receiver, targets);
                String name = m.group(3);
                List<Callee> found = new ArrayList<>();
                for (AnalysisFile t : targets) {
                    if (type != null && !baseName(t.getPath()).equals(type)) {
                        continue;
                    }
                    FileSymbol s = method(t, name);
                    if (s == null) {
                        // 상속 메서드 이름은 흔해서(save·delete) 받는 쪽 타입이 확인될 때만 잇는다 (AS-1 AC4)
                        FileSymbol base =
                                type == null || !type.equals(soleType(from, receiver))
                                        ? null
                                        : inherited(t, name);
                        if (base != null) {
                            found.add(new Callee(t, base));
                        }
                        continue;
                    }
                    Callee impl = s.endLine() == s.startLine() ? implementation(t, name) : null;
                    found.add(impl != null ? impl : new Callee(t, s));
                }
                if (found.size() == 1) {
                    Callee one = found.get(0);
                    boolean data = write && repository(one.file()) != null;
                    if (read == null && (!data || WRITES.matcher(name).find())) {
                        return one;
                    }
                    if (read == null) {
                        read = one;
                    } else if (data && WRITES.matcher(name).find()) {
                        return one;
                    }
                }
                if (found.size() > 1) {
                    return read;
                }
            }
            return read;
        }

        /** 이 파일에서 그 이름으로 선언된 타입이 하나뿐일 때만 그 타입. 메서드마다 다른 타입의 변수면 null. */
        private String soleType(AnalysisFile from, String receiver) {
            Matcher d =
                    Pattern.compile(
                                    "\\b(var|[A-Z][\\w$]*)(?:<[^<>]*>)?\\s+"
                                            + Pattern.quote(receiver)
                                            + "\\s*[;,)=:]")
                            .matcher(masked(from));
            String type = null;
            while (d.find()) {
                if (type != null && !type.equals(d.group(1))) {
                    return null;
                }
                type = d.group(1);
            }
            return type;
        }

        /**
         * 수신자 이름의 선언 타입 (필드·생성자 인자·지역 변수 {@code Type name;}·{@code Type name,}·{@code Type
         * name)}·{@code Type name =}). 수신자가 대상 파일 이름 그대로면(정적 호출) 그 이름. 못 찾으면 null.
         */
        private String declaredType(
                AnalysisFile from, String receiver, List<AnalysisFile> targets) {
            for (AnalysisFile t : targets) {
                if (baseName(t.getPath()).equals(receiver)) {
                    return receiver;
                }
            }
            Matcher d =
                    Pattern.compile(
                                    "\\b([A-Z][\\w$]*)(?:<[^<>]*>)?\\s+"
                                            + Pattern.quote(receiver)
                                            + "\\s*[;,)=]")
                            .matcher(masked(from));
            return d.find() ? d.group(1) : null;
        }

        /** 같은 층에서 인터페이스 {@code iface}를 참조하고 이름이 그 이름으로 시작하는 파일 중 본문 있는 메서드. */
        private Callee implementation(AnalysisFile iface, String name) {
            String base = baseName(iface.getPath());
            for (Map.Entry<Long, List<StructureEdge>> e : imports.entrySet()) {
                AnalysisFile impl = byId.get(e.getKey());
                if (impl == null
                        || !Objects.equals(impl.getLayer(), iface.getLayer())
                        || !baseName(impl.getPath()).startsWith(base)
                        || impl.getId().equals(iface.getId())
                        || e.getValue().stream().noneMatch(x -> x.to() == iface.getId())) {
                    continue;
                }
                FileSymbol s = method(impl, name);
                if (s != null && s.endLine() > s.startLine()) {
                    return new Callee(impl, s);
                }
            }
            return null;
        }

        /** 매퍼 인터페이스와 이어진 MyBatis XML에서 그 id의 문장. */
        RouteStep xmlStep(AnalysisFile mapper, String name) {
            for (StructureEdge e : mybatis.getOrDefault(mapper.getId(), List.of())) {
                AnalysisFile xml = byId.get(e.to());
                if (xml == null || !xml.getPath().toLowerCase(Locale.ROOT).endsWith(".xml")) {
                    continue;
                }
                SymbolRange r = SymbolLocator.locate(xml.getContent(), name, xml.getPath());
                if (r != null) {
                    return new RouteStep(
                            0,
                            xml.getLayer(),
                            xml.getId(),
                            xml.getPath(),
                            name,
                            r.start(),
                            r.end(),
                            null,
                            true);
                }
            }
            return null;
        }
    }

    private static String baseName(String path) {
        String name = path.substring(path.lastIndexOf('/') + 1);
        int dot = name.indexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    /** 1부터 센 줄 범위의 원문. */
    static String lines(String content, Integer start, Integer end) {
        if (content == null || start == null || end == null) {
            return "";
        }
        String[] all = content.split("\n", -1);
        int from = Math.max(1, start);
        int to = Math.min(all.length, end);
        StringBuilder s = new StringBuilder();
        for (int i = from; i <= to; i++) {
            s.append(all[i - 1]).append('\n');
        }
        return s.toString();
    }
}
