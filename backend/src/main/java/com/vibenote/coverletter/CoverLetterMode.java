package com.vibenote.coverletter;

/** 자소서 검증 종류 (WP-9 1.3절). */
public enum CoverLetterMode {
    /** 자소서를 넣어 문장마다 코드 근거를 찾는다 (L1~L4·L6). */
    CHECK,
    /** 자소서가 없을 때 근거 있는 소재·빈칸 질문·STAR 뼈대를 준다 (L7). */
    MATERIAL
}
