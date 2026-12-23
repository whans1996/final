package com.vibenote.analysis.flow.unit;

import com.vibenote.analysis.full.RouteStep;
import java.util.List;
import java.util.Map;

/** 흐름 단계 코드 조각 (UX-8a 6절 입력, AC7 예측 문항 코드). */
public final class FlowCode {

    /** 단계 하나에 넣는 코드 글자 상한 (spec 6절). */
    public static final int STEP_CHARS = 2000;

    private FlowCode() {}

    /** 단계 메서드 줄(번호 붙임). 줄 범위가 없으면 파일 앞부분. {@code maxChars}자까지. */
    public static String numbered(String content, RouteStep s, int maxChars) {
        if (content == null) {
            return "";
        }
        String[] lines = content.split("\n", -1);
        int start = s.startLine() == null ? 1 : Math.max(1, s.startLine());
        int end = s.endLine() == null ? lines.length : Math.min(lines.length, s.endLine());
        StringBuilder out = new StringBuilder();
        for (int i = start; i <= end; i++) {
            String line = i + ": " + lines[i - 1] + "\n";
            if (out.length() + line.length() > maxChars) {
                out.append("… (이하 생략)\n");
                break;
            }
            out.append(line);
        }
        return out.toString();
    }

    /** 단계 메서드 줄 그대로(번호 없이) 최대 {@code maxLines}줄. 줄 범위가 없거나 원문이 없으면 null (AC7). */
    public static String plain(String content, RouteStep s, int maxLines) {
        if (content == null || s.startLine() == null || s.endLine() == null) {
            return null;
        }
        String[] lines = content.split("\n", -1);
        int start = Math.max(1, s.startLine());
        int end = Math.min(lines.length, Math.min(s.endLine(), start + maxLines - 1));
        if (start > end) {
            return null;
        }
        StringBuilder out = new StringBuilder();
        for (int i = start; i <= end; i++) {
            out.append(lines[i - 1].stripTrailing());
            if (i < end) {
                out.append('\n');
            }
        }
        return out.toString();
    }

    /** 흐름 단계 파일들의 경로와 원문 (실존 검사 대상). */
    public static String content(List<RouteStep> steps, Map<Long, String> contents) {
        StringBuilder s = new StringBuilder();
        for (RouteStep step : steps) {
            String c = contents.get(step.fileId());
            s.append(step.path()).append('\n').append(c == null ? "" : c).append('\n');
        }
        return s.toString();
    }

    /** {@code 파일 이름 · 메서드} (AC7 예측 문항 선택지). 메서드가 없으면 파일 이름만. */
    public static String label(RouteStep s) {
        String name = s.path().substring(s.path().lastIndexOf('/') + 1);
        return s.symbol() == null ? name : name + " · " + s.symbol();
    }
}
