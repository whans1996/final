package com.vibenote.interview;

import java.util.List;

/**
 * 저장하는 소개 자료 ({@code analysis_pitches.content}, I-2 4절). 개념은 id만 두고 이름은 조회할 때 지금 숨김이 아닌 카드로 채운다.
 *
 * @param shortScript 30초 소개 (400자 이하)
 * @param longScript 2분 소개 (1,500자 이하)
 * @param techChoices 기술 선택 이유 (2~6개)
 */
public record PitchContent(String shortScript, String longScript, List<TechChoice> techChoices) {}
