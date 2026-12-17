package com.vibenote.analysis.full;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 모듈 묶기 (AX-1 AC13). LLM이 아니라 코드가 정한다: 층 묶음 안에서 폴더로 묶고, 파일이 2개 미만인 폴더는 부모 폴더로 합친다. 같은 폴더가 두 층 묶음에
 * 걸치면 키 뒤에 {@code @<묶음>}을 붙여 구분한다.
 */
final class ModuleGrouper {

    static final String ROOT = "(root)";

    /** 모듈 하나. folder는 합친 뒤의 폴더(루트는 빈 문자열). */
    record Module(String key, LayerGroup group, String folder, List<FullRunFile> files) {}

    private ModuleGrouper() {}

    static List<Module> group(List<FullRunFile> files) {
        Map<LayerGroup, Map<String, List<FullRunFile>>> byGroup = new EnumMap<>(LayerGroup.class);
        for (FullRunFile f : files) {
            LayerGroup g = LayerGroup.of(f.layer());
            if (g == null) {
                continue;
            }
            byGroup.computeIfAbsent(g, k -> new TreeMap<>())
                    .computeIfAbsent(parent(f.path()), k -> new ArrayList<>())
                    .add(f);
        }
        Map<String, Integer> folderGroups = new HashMap<>();
        Map<LayerGroup, Map<String, List<FullRunFile>>> merged = new EnumMap<>(LayerGroup.class);
        byGroup.forEach(
                (g, folders) -> {
                    Map<String, List<FullRunFile>> m = merge(folders);
                    merged.put(g, m);
                    m.keySet().forEach(k -> folderGroups.merge(k, 1, Integer::sum));
                });
        List<Module> out = new ArrayList<>();
        merged.forEach(
                (g, folders) ->
                        folders.forEach(
                                (folder, fs) -> {
                                    String base = folder.isEmpty() ? ROOT : folder;
                                    String key =
                                            folderGroups.get(folder) > 1
                                                    ? base + "@" + g.name()
                                                    : base;
                                    fs.sort(Comparator.comparing(FullRunFile::path));
                                    out.add(new Module(key, g, folder, List.copyOf(fs)));
                                }));
        return out;
    }

    /** 깊은 폴더부터 보며 파일 2개 미만이면 부모로 올린다. */
    private static Map<String, List<FullRunFile>> merge(Map<String, List<FullRunFile>> folders) {
        Map<String, List<FullRunFile>> work = new HashMap<>();
        folders.forEach((k, v) -> work.put(k, new ArrayList<>(v)));
        boolean changed = true;
        while (changed) {
            changed = false;
            List<String> keys = new ArrayList<>(work.keySet());
            keys.sort(Comparator.comparingInt(ModuleGrouper::depth).reversed());
            for (String folder : keys) {
                List<FullRunFile> fs = work.get(folder);
                if (fs != null && fs.size() < 2 && !folder.isEmpty()) {
                    work.remove(folder);
                    work.computeIfAbsent(parent(folder), k -> new ArrayList<>()).addAll(fs);
                    changed = true;
                    break;
                }
            }
        }
        return new TreeMap<>(work);
    }

    static String parent(String path) {
        int slash = path.lastIndexOf('/');
        return slash < 0 ? "" : path.substring(0, slash);
    }

    private static int depth(String folder) {
        return folder.isEmpty() ? 0 : folder.split("/").length;
    }
}
