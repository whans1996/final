package com.vibenote.analysis.structure.js;

import java.util.Map;

/**
 * import·export from·import()·require() 하나 (F-21a AC6).
 *
 * @param bindings 지역 이름 → 가져온 이름 ({@code default}, {@code *}, 또는 내보낸 이름)
 */
public final class JsImport {

    private final String specifier;
    private final int line;
    private final Map<String, String> bindings;
    private final boolean typeOnly;
    private Long target;

    public JsImport(String specifier, int line, Map<String, String> bindings) {
        this(specifier, line, bindings, false);
    }

    /**
     * @param typeOnly 타입만 가져온다({@code import type}·{@code export type … from}·모든 이름이 {@code type}).
     *     실행 시 지워지므로 간선을 만들지 않는다 (F-26b AC1)
     */
    public JsImport(String specifier, int line, Map<String, String> bindings, boolean typeOnly) {
        this.specifier = specifier;
        this.line = line;
        this.bindings = bindings;
        this.typeOnly = typeOnly;
    }

    public boolean typeOnly() {
        return typeOnly;
    }

    public String specifier() {
        return specifier;
    }

    public int line() {
        return line;
    }

    public Map<String, String> bindings() {
        return bindings;
    }

    /** 풀린 선별 파일 ID. 패키지이거나 선별되지 않았으면 null. */
    public Long target() {
        return target;
    }

    void setTarget(Long target) {
        this.target = target;
    }
}
