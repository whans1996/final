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

    /**
     * 회원 행을 잠근다. 행이 0개인 카드에 첫 문항을 동시에 넣으면 gap lock끼리 교착하므로(reviewer 권장 2) 같은 회원의 추가를 회원 행으로 줄 세운다.
     * 탈퇴도 회원 행을 먼저 잠가 순서가 같다.
     */
    void lockUser(@Param("userId") long userId);

    /**
     * 회원의 그 카드 문항 수 ({@link #lockUser} 뒤에 부른다). 잠금 읽기라 REPEATABLE READ 스냅샷이 아니라 최신 커밋을 센다 (잠금 전에 잡힌
     * 스냅샷이면 그사이 다른 요청이 넣은 문항을 못 봐 상한을 넘는다, PR #424 Codex 리뷰).
     */
    int countByConcept(@Param("userId") long userId, @Param("conceptId") long conceptId);

    /** 탈퇴: 회원의 내 문항을 모두 지운다 (soft delete라 FK CASCADE가 돌지 않는다). */
    int deleteAllOf(@Param("userId") long userId);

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
