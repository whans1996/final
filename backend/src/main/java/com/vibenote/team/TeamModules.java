package com.vibenote.team;

import com.vibenote.team.domain.FileModule;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 팀 프로젝트에서 함께 쓰는 모듈 이름 (#596). 모듈은 분석마다 따로 정해지므로(AX-1 {@code module_key}, 전체 해설을 돌리지 않은 분석은 없음) 팀원
 * 기준 분석마다 같은 파일의 모듈 이름이 다를 수 있다. 그러면 히트맵 행과 "설명할 수 있는 사람" 묶음이 둘로 갈리므로, 파일 경로마다 모듈을 한 번만 정한다.
 *
 * <ol>
 *   <li>기준 분석들 가운데 그 경로에 모듈을 정한 것이 있으면 그 이름 (여럿이면 가장 최근 분석)
 *   <li>없으면 같은 폴더의 다른 파일들이 가장 많이 속한 모듈 (같은 수면 이름순 첫째)
 *   <li>그것도 없으면 상위 폴더 (루트 파일은 "/")
 * </ol>
 *
 * 보는 사람과 관계없이 같은 결과가 나온다 (히트맵·레이더·작성 지도가 같은 이름을 쓴다).
 */
final class TeamModules {

    private final Map<String, String> keyByPath;
    private final Map<String, String> keyByFolder;

    private TeamModules(Map<String, String> keyByPath, Map<String, String> keyByFolder) {
        this.keyByPath = keyByPath;
        this.keyByFolder = keyByFolder;
    }

    /**
     * @param rows 기준 분석들의 (경로, 모듈). 최근 분석이 먼저 온다
     */
    static TeamModules of(List<FileModule> rows) {
        Map<String, String> byPath = new HashMap<>();
        for (FileModule r : rows) {
            if (isBlank(r.getPath()) || isBlank(r.getModuleKey())) continue;
            byPath.putIfAbsent(r.getPath(), r.getModuleKey());
        }
        Map<String, Map<String, Integer>> votes = new HashMap<>();
        byPath.forEach(
                (path, key) ->
                        votes.computeIfAbsent(folderOf(path), k -> new TreeMap<>())
                                .merge(key, 1, Integer::sum));
        Map<String, String> byFolder = new HashMap<>();
        votes.forEach(
                (folder, counts) -> {
                    String best = null;
                    int max = 0;
                    for (Map.Entry<String, Integer> e : counts.entrySet()) {
                        if (e.getValue() > max) {
                            best = e.getKey();
                            max = e.getValue();
                        }
                    }
                    byFolder.put(folder, best);
                });
        return new TeamModules(byPath, byFolder);
    }

    /** 경로의 모듈. 경로가 없으면 null. */
    String moduleOf(String path) {
        if (isBlank(path)) return null;
        String key = keyByPath.get(path);
        if (key != null) return key;
        String folder = folderOf(path);
        key = keyByFolder.get(folder);
        if (key != null) return key;
        return folder.isEmpty() ? "/" : folder;
    }

    private static String folderOf(String path) {
        int slash = path.lastIndexOf('/');
        return slash <= 0 ? "" : path.substring(0, slash);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
