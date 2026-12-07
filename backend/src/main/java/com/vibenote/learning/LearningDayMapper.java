package com.vibenote.learning;

import com.vibenote.learning.domain.LearningDayRow;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * SQL: resources/mapper/learning/LearningDayMapper.xml. 하루 학습 기록 {@code learning_days} (WP-7 G8,
 * AC22).
 */
@Mapper
public interface LearningDayMapper {

    /** 그날 행이 없으면 만들고 퀴즈 답 수를 더한다. */
    void addQuiz(
            @Param("userId") long userId, @Param("day") LocalDate day, @Param("count") int count);

    /** 그날 행이 없으면 만들고 복습 평가 수를 더한다. */
    void addReview(
            @Param("userId") long userId, @Param("day") LocalDate day, @Param("count") int count);

    /** 그날 복습 평가 수를 빼되 0 밑으로 내리지 않는다 (되돌리기). 행이 없으면 아무것도 하지 않는다. */
    void subtractReview(
            @Param("userId") long userId, @Param("day") LocalDate day, @Param("count") int count);

    /** 그날 그 카드를 처음 열었으면 1, 이미 열었으면 0 (같은 날 같은 카드는 1번). */
    int insertRead(
            @Param("userId") long userId,
            @Param("conceptId") long conceptId,
            @Param("day") LocalDate day);

    /** {@code from}~{@code to}(포함)의 기록 행. 없는 날은 행이 없다. */
    List<LearningDayRow> findDays(
            @Param("userId") long userId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** 그날 읽은 카드 수를 1 더한다. */
    void addRead(@Param("userId") long userId, @Param("day") LocalDate day);
}
