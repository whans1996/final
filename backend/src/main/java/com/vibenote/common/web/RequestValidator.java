package com.vibenote.common.web;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * 권한 확인 뒤에 Service가 요청 본문을 검증할 때 쓴다 ({@code @Valid}는 Controller에 들어가기 전에 실행되어 403보다 400이 먼저 나간다).
 * 응답 형식({@code COMMON_400}, 필드별 details)은 {@code GlobalExceptionHandler.handleConstraint}가 정한다.
 */
@Component
public class RequestValidator {

    private final Validator validator;

    public RequestValidator(Validator validator) {
        this.validator = validator;
    }

    /** {@code @Valid}와 같은 제약을 검증한다. 어긋나면 {@link ConstraintViolationException}이다. */
    public <T> void validate(T request) {
        Set<ConstraintViolation<T>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
    }
}
