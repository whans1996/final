package com.vibenote.concept.myquestion;

import com.vibenote.concept.dto.MyQuestionItem;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** user_questions (WP-7 AC13). 모든 조회는 회원 것만. */
@Mapper
public interface MyQuestionMapper {

    /** 넣고 새 id를 돌려준다. */
    void insert(
            @Param("userId") long userId,
            @Param("conceptId") long conceptId,
            @Param("q") MyQuestionRequest q);

    long lastInsertId();

    Optional<MyQuestionItem> findOwned(
            @Param("userId") long userId, @Param("conceptId") long conceptId, @Param("id") long id);

    /** 회원의 그 카드 문항 수를 잠금 읽기로 센다 (동시에 만들어 상한을 넘지 않게). */
    int countByConceptLocking(@Param("userId") long userId, @Param("conceptId") long conceptId);

    List<MyQuestionItem> findByConcept(
            @Param("userId") long userId, @Param("conceptId") long conceptId);

    /** 오늘 복습용: 카드들의 내 문항 (카드 id, 만든 순). {@code conceptIds}는 비어 있으면 안 된다. */
    List<Row> findByConcepts(
            @Param("userId") long userId, @Param("conceptIds") Collection<Long> conceptIds);

    int update(@Param("userId") long userId, @Param("id") long id, @Param("q") MyQuestionRequest q);

    int delete(
            @Param("userId") long userId, @Param("conceptId") long conceptId, @Param("id") long id);

    /** 카드 id가 붙은 문항 한 줄. */
    record Row(
            long conceptId,
            long id,
            String type,
            String question,
            List<String> choices,
            int answerIndex,
            String explanation) {

        public MyQuestionItem toItem() {
            return new MyQuestionItem(id, type, question, choices, answerIndex, explanation);
        }
    }
}
