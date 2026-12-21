package com.vibenote.analysis.qa;

/** 흐름 단원 한 단계의 근거 파일·줄 (FR-1c AC28, {@code CodeQuestionMapper.findStepRange}). 줄은 없을 수 있다. */
public record StepRange(Long fileId, Integer startLine, Integer endLine) {}
