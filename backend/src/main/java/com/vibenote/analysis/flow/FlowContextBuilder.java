package com.vibenote.analysis.flow;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.pipeline.JavaComments;
import com.vibenote.analysis.pipeline.Layer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 실행 흐름 프롬프트의 입력 파일을 고르고 이어 붙인다 (F-07 AC2·AC3). LLM 없이 규칙으로 추적하는 순수 함수다.
 *
 * <p>controller 파일에서 시작해, 주석 밖의 대문자 식별자와 파일 기본 이름이 같은(또는 {@code 이름Impl}) service·mapper 파일을 1단계로
 * 넣고, 넣은 service 파일에서 같은 규칙으로 1단계 더 넣는다.
 */
public final class FlowContextBuilder {

    private static final Pattern TYPE_NAME = Pattern.compile("\\b[A-Z]\\w*");
    private static final List<String> LAYERS =
            List.of(Layer.CONTROLLER.value(), Layer.SERVICE.value(), Layer.MAPPER.value());

    private FlowContextBuilder() {}

    /**
     * @param controllerFileId API 매핑이 있는 파일 (개요 {@code apis[].fileId})
     * @return controller → service → mapper 순, 같은 layer 안은 id 오름차순, 최대 {@code maxFiles}개.
     *     controller 파일이 없으면 빈 목록
     */
    public static List<AnalysisFile> inputFiles(
            List<AnalysisFile> files, long controllerFileId, int maxFiles) {
        return inputFiles(files, controllerFileId, maxFiles, false);
    }

    /**
     * 실패 흐름(#462)이면 {@code @RestControllerAdvice}·{@code @ControllerAdvice} 파일을 controller 바로 다음에
     * 넣는다. 실패 지시가 요구하는 "예외 처리" 단계의 근거이고, 합계 길이 상한에 잘리지 않게 앞에 둔다.
     */
    public static List<AnalysisFile> inputFiles(
            List<AnalysisFile> files, long controllerFileId, int maxFiles, boolean failure) {
        AnalysisFile controller =
                files.stream()
                        .filter(f -> f.getId() != null && f.getId() == controllerFileId)
                        .findFirst()
                        .orElse(null);
        if (controller == null) {
            return List.of();
        }
        List<AnalysisFile> candidates =
                files.stream()
                        .filter(
                                f ->
                                        Layer.SERVICE.value().equals(f.getLayer())
                                                || Layer.MAPPER.value().equals(f.getLayer()))
                        .toList();

        Set<AnalysisFile> picked = new LinkedHashSet<>();
        picked.add(controller);
        List<AnalysisFile> first = referenced(controller, candidates);
        picked.addAll(first);
        for (AnalysisFile f : first) {
            if (Layer.SERVICE.value().equals(f.getLayer())) {
                picked.addAll(referenced(f, candidates));
            }
        }
        List<AnalysisFile> ordered =
                new ArrayList<>(
                        picked.stream()
                                .sorted(
                                        Comparator.comparingInt(
                                                        (AnalysisFile f) ->
                                                                LAYERS.indexOf(f.getLayer()))
                                                .thenComparing(AnalysisFile::getId))
                                .toList());
        if (failure) {
            // 하나만: 처리기가 여럿이면 글자 상한 때문에 실패가 실제로 나는 service·mapper가 빠진다 (리뷰 권장 2).
            // 웹 바깥 층 근거(WebFactsReader)와 같은 것을 고른다 (PR #471 Codex). 이미 단계 파일이면 더하지 않는다
            pickErrorAdvice(files)
                    .filter(advice -> !picked.contains(advice))
                    .ifPresent(advice -> ordered.add(Math.min(1, ordered.size()), advice));
        }
        return ordered.stream().limit(maxFiles).toList();
    }

    private static final Pattern ADVICE =
            Pattern.compile("@(?:\\w+\\.)*(?:Rest)?ControllerAdvice\\b");
    private static final Pattern REST_ADVICE =
            Pattern.compile("@(?:\\w+\\.)*RestControllerAdvice\\b");

    /**
     * 오류 응답을 만드는 처리기: {@code @ExceptionHandler} 메서드가 있거나 {@code ResponseEntityExceptionHandler}를
     * 상속한다.
     */
    private static final Pattern ERROR_HANDLING =
            Pattern.compile(
                    "@(?:\\w+\\.)*ExceptionHandler\\b|\\bextends\\s+(?:\\w+\\.)*ResponseEntityExceptionHandler\\b");

    /**
     * 실패 흐름의 전역 예외 처리기 하나 (#462): 테스트 레이어가 아닌 처리기 중 {@code @RestControllerAdvice} 먼저, 그다음 id 순. LLM
     * 입력과 웹 바깥 층 근거가 같은 파일을 쓴다.
     */
    public static java.util.Optional<AnalysisFile> pickErrorAdvice(
            java.util.Collection<AnalysisFile> files) {
        return files.stream()
                .filter(f -> f.getId() != null && isErrorAdvice(f))
                .min(
                        Comparator.comparing(
                                        (AnalysisFile f) ->
                                                !REST_ADVICE
                                                        .matcher(JavaComments.strip(f.getContent()))
                                                        .find())
                                .thenComparing(AnalysisFile::getId));
    }

    /** 테스트 레이어가 아닌 .java 전역 예외 처리기인지 (#462). 저장할 때 {@code error_advice}도 이것으로 계산한다 (#470). */
    public static boolean isErrorAdvice(AnalysisFile file) {
        return file.getContent() != null
                && !"test".equals(file.getLayer())
                && file.getPath() != null
                && file.getPath().endsWith(".java")
                && isErrorAdvice(JavaComments.strip(file.getContent()));
    }

    /**
     * 전역 예외 처리기인지 (#462): {@code @RestControllerAdvice}·{@code @ControllerAdvice}가 있고 오류 응답을 만든다.
     * {@code ResponseBodyAdvice}·{@code @InitBinder}만 있는 advice는 아니다 (리뷰 권장 2). 주석을 지운 코드를 받는다.
     */
    public static boolean isErrorAdvice(String code) {
        return ADVICE.matcher(code).find() && ERROR_HANDLING.matcher(code).find();
    }

    /**
     * 파일들을 {@code <<<FILE no=.. path=.. layer=..>>>}로 감싸 순서대로 잇는다. 파일은 {@code maxFileChars}에서 자르고,
     * 다음 파일이 합계 {@code maxChars}를 넘기면 멈춘다. 첫 파일(controller)은 항상 넣는다.
     */
    public static String render(List<AnalysisFile> inputFiles, int maxFileChars, int maxChars) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < inputFiles.size(); i++) {
            String block =
                    (i == 0 ? "" : "\n\n")
                            + ExplainPrompts.fileBlock(i + 1, inputFiles.get(i), maxFileChars);
            if (i > 0 && out.length() + block.length() > maxChars) {
                break;
            }
            out.append(block);
        }
        return out.toString();
    }

    /** {@code from}의 주석 밖 대문자 식별자가 가리키는 후보 파일. */
    private static List<AnalysisFile> referenced(AnalysisFile from, List<AnalysisFile> candidates) {
        Set<String> names = new HashSet<>();
        Matcher m = TYPE_NAME.matcher(JavaComments.strip(from.getContent()));
        while (m.find()) {
            names.add(m.group());
            names.add(m.group() + "Impl");
        }
        List<AnalysisFile> result = new ArrayList<>();
        for (AnalysisFile f : candidates) {
            if (f != from && names.contains(baseName(f.getPath()))) {
                result.add(f);
            }
        }
        return result;
    }

    private static String baseName(String path) {
        String name = path.substring(path.lastIndexOf('/') + 1);
        int dot = name.lastIndexOf('.');
        return dot < 0 ? name : name.substring(0, dot);
    }
}
