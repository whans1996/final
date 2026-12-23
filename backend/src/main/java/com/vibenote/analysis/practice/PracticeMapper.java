package com.vibenote.analysis.practice;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** UX-7 AC89·AC90 실무 과제·포트폴리오가 읽는 행. SQL: resources/mapper/analysis/PracticeMapper.xml */
@Mapper
public interface PracticeMapper {

    /** 분석의 선정 파일 원문 (경로순). 원문은 file_blobs에서 읽는다 */
    List<PracticeRules.Source> findSelectedSources(@Param("analysisId") long analysisId);

    /** AS-1 AC3: 테스트 파일 원문 (경로순, 최대 {@code limit}개). 선정 밖이라 분석 주인에게만 쓴다 */
    List<PracticeRules.Source> findTestSources(
            @Param("analysisId") long analysisId, @Param("limit") int limit);

    /** 이 분석에 붙은(숨기지 않은) 공개 개념 이름 (카드 id 순) */
    List<String> findConceptNames(@Param("analysisId") long analysisId);

    /** 지금 묶음(보관 안 함)의 면접 질문 중 {@code userId}가 답한 것과 그 최신 원래 답 (꼬리 질문 답 제외, 질문 번호 순) */
    List<AnsweredQuestion> findAnsweredQuestions(
            @Param("analysisId") long analysisId, @Param("userId") long userId);

    record AnsweredQuestion(int no, String question, String answer) {}
}
