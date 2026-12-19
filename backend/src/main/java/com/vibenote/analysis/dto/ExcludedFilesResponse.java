package com.vibenote.analysis.dto;

import com.vibenote.analysis.AnalysisMapper.ExcludedRow;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 인덱스 상한으로 뺀 파일 목록 (AU-1 AC16). 경로는 앞 200개만 저장하고 폴더별로 묶는다. */
@Schema(description = "인덱스 상한(개수·합계·단일 파일 크기)으로 뺀 파일")
public record ExcludedFilesResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "뺀 파일 수 (분석 결과의 \"N개 파일은 제외했어요\"와 같다)",
                        example = "487")
                int total,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "목록에 담은 경로 수 (최대 200. AU-1 전 분석은 0)",
                        example = "200")
                int shown,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "폴더별 묶음 (경로 수 많은 순)")
                List<Group> groups) {

    /** 폴더 묶음의 깊이 (앞 3단계 폴더). */
    static final int FOLDER_DEPTH = 3;

    @Schema(description = "폴더 하나의 뺀 파일")
    public record Group(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "폴더 (앞 3단계, 루트 파일은 빈 문자열)",
                            example = "backend/src/test")
                    String folder,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "목록에 담은 이 폴더의 경로 수",
                            example = "120")
                    int count,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "경로 (읽는 순서)",
                            example = "[\"backend/src/test/java/a/ATest.java\"]")
                    List<String> paths) {}

    public static ExcludedFilesResponse from(ExcludedRow row) {
        List<String> paths =
                row.excludedFiles() == null || row.excludedFiles().paths() == null
                        ? List.of()
                        : row.excludedFiles().paths();
        Map<String, List<String>> byFolder = new LinkedHashMap<>();
        paths.forEach(p -> byFolder.computeIfAbsent(folder(p), k -> new ArrayList<>()).add(p));
        List<Group> groups =
                byFolder.entrySet().stream()
                        .map(
                                e ->
                                        new Group(
                                                e.getKey(),
                                                e.getValue().size(),
                                                List.copyOf(e.getValue())))
                        .sorted(
                                Comparator.comparingInt(Group::count)
                                        .reversed()
                                        .thenComparing(Group::folder))
                        .toList();
        return new ExcludedFilesResponse(
                Math.max(row.droppedFiles(), paths.size()), paths.size(), groups);
    }

    static String folder(String path) {
        String[] parts = path.split("/");
        int depth = Math.min(FOLDER_DEPTH, parts.length - 1);
        return String.join("/", java.util.Arrays.copyOf(parts, Math.max(0, depth)));
    }
}
