package com.vibenote.quiz;

/**
 * 흐름 단원 확인 문항 하나 (UX-8a AC6). 문항 자체는 퀴즈 문항과 같고, 흐름과 틀리면 돌아갈 단계가 붙는다.
 *
 * @param stepOrder 틀리면 돌아갈 단계 order
 */
public record FlowQuizQuestion(long flowUnitId, int stepOrder, GeneratedQuestion question) {}
