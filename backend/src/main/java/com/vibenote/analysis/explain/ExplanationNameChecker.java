package com.vibenote.analysis.explain;

import com.vibenote.analysis.AnalysisMapper;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.full.GroundingChecker;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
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

    /** 분석이 저장하지 않는 파일의 이름({@code `index.html`}). 코드에 있는지 알 수 없어 보지 않는다. */
    private static final Pattern UNREAD_FILE =
            Pattern.compile(
                    "`[\\w.$-]{1,100}\\.(?:html?|css|scss|sass|less|json|md|txt|csv|ya?ml|properties|env|lock|svg|png|jpe?g|gif|ico|py|kt|kts|jsp|svelte)`");

    /** 파일 하나에서 다른 파일까지 찾아볼 이름 상한. */
    private static final int MAX_NAMES = 20;

    /** 다른 파일을 이만큼씩 가져와 본다. */
    private static final int BATCH = 20;

    /** 비슷한 이름만 든 파일이 이보다 많으면 그만 본다. 못 다 본 이름은 "추정"이라 하지 않는다. */
    private static final int MAX_BATCHES = 10;

    private final AnalysisMapper mapper;

    ExplanationNameChecker(AnalysisMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * 원래 수준과 다른 수준 설명, 주인이 고친 설명에 나온 이름 가운데 그 파일에도, 프로젝트의 다른 파일(경로 포함)에도 없는 것 (나온 순서). 설명이 없으면 빈
     * 목록.
     *
     * @param file 원문이 든 파일
     */
    public List<String> unverified(AnalysisFile file) {
        if (file.getSummary() == null) {
            return List.of();
        }
        List<String> texts = new ArrayList<>();
        texts.add(file.getSummary());
        texts.addAll(mapper.findOtherFileSummaries(file.getAnalysisId(), file.getId()));
        texts.replaceAll(text -> UNREAD_FILE.matcher(text).replaceAll(" "));
        Set<String> names = GroundingChecker.names(List.of(), texts.toArray(String[]::new));
        List<String> left =
                new ArrayList<>(
                        GroundingChecker.missing(names, file.getContent(), NOT_NAMES).stream()
                                .limit(MAX_NAMES)
                                .toList());
        long afterId = 0;
        for (int i = 0; i < MAX_BATCHES && !left.isEmpty(); i++) {
            List<AnalysisFile> files =
                    mapper.findFilesMentioning(file.getAnalysisId(), left, afterId, BATCH);
            for (AnalysisFile other : files) {
                left.removeIf(
                        name ->
                                GroundingChecker.occurs(name, other.getContent())
                                        || GroundingChecker.occurs(name, other.getPath()));
            }
            if (files.size() < BATCH) {
                return List.copyOf(left);
            }
            afterId = files.getLast().getId();
        }
        return List.of();
    }
}
