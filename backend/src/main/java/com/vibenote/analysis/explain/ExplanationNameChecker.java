package com.vibenote.analysis.explain;

import com.vibenote.analysis.AnalysisMapper;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.full.GroundingChecker;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import org.springframework.stereotype.Component;

/**
 * 파일 설명의 백틱 이름이 프로젝트 코드에 실제로 있는지 본다 (TR-1 AC7). 읽을 때 계산하므로 이미 만든 분석에도 듣고 AI를 부르지 않는다. "왜 이렇게
 * 썼나"·"흔한 오해"는 코드에 없는 것을 일부러 말하는 자리라 보지 않는다.
 */
@Component
public class ExplanationNameChecker {

    /** 코드의 이름이 아니라 말로 쓰는 낱말. */
    private static final Set<String> NOT_NAMES =
            Set.of("GET", "POST", "PUT", "PATCH", "DELETE", "null", "true", "false", "undefined");

    /** 파일 하나에서 다른 파일까지 찾아볼 이름 상한. */
    private static final int MAX_NAMES = 20;

    private final AnalysisMapper mapper;

    ExplanationNameChecker(AnalysisMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * 원래 수준과 다른 수준 설명에 나온 이름 가운데 그 파일에도, 프로젝트의 다른 파일(경로 포함)에도 없는 것 (나온 순서). 설명이 없으면 빈 목록.
     *
     * @param file 원문이 든 파일
     */
    public List<String> unverified(AnalysisFile file) {
        if (file.getSummary() == null) {
            return List.of();
        }
        List<String> texts = new ArrayList<>();
        texts.add(file.getSummary());
        texts.addAll(mapper.findFileLevelSummaries(file.getAnalysisId(), file.getId()));
        Set<String> names = GroundingChecker.names(List.of(), texts.toArray(String[]::new));
        List<String> elsewhere =
                GroundingChecker.missing(names, file.getContent(), NOT_NAMES).stream()
                        .limit(MAX_NAMES)
                        .toList();
        if (elsewhere.isEmpty()) {
            return List.of();
        }
        String[] found =
                mapper.findNamesInCode(file.getAnalysisId(), elsewhere)
                        .replaceAll("[\\[\\]\\s]", "")
                        .split(",");
        return IntStream.range(0, elsewhere.size())
                .filter(i -> !found[i].equals("1"))
                .mapToObj(elsewhere::get)
                .toList();
    }
}
