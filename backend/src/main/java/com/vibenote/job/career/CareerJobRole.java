package com.vibenote.job.career;

import com.vibenote.job.JobRole;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * 채용 직무 (UX-7 AC81). 설정에서는 채용 공고에 쓰는 이름으로 고르고, NCS 직무({@link JobRole}, WP-8 역량 지도)는 뒤에서 이 매핑으로 정한다.
 * 직무 준비도(AC86)는 {@link #trackKeys} 순서의 개념 카드 트랙(V74 {@code concept_tracks})을 본다.
 */
public enum CareerJobRole {
    BACKEND("백엔드", JobRole.APP_SW, List.of("spring-backend", "db-sql")),
    FRONTEND("프론트엔드", JobRole.UI_UX, List.of("web-basics", "vue-frontend")),
    FULLSTACK("풀스택", JobRole.APP_SW, List.of("spring-backend", "vue-frontend")),
    DATA("데이터", JobRole.DB, List.of("db-sql")),
    UNDECIDED("아직 모름", null, List.of("web-basics"));

    /** 허용 값 목록 ({@code @Pattern}·문서용). */
    public static final String PATTERN = "BACKEND|FRONTEND|FULLSTACK|DATA|UNDECIDED";

    public static final String MESSAGE = "희망 직무는 백엔드·프론트엔드·풀스택·데이터·아직 모름 중 하나예요.";

    private final String label;
    private final JobRole ncsJob;
    private final List<String> trackKeys;

    CareerJobRole(String label, JobRole ncsJob, List<String> trackKeys) {
        this.label = label;
        this.ncsJob = ncsJob;
        this.trackKeys = trackKeys;
    }

    /** 화면에 보이는 채용 직무명. */
    public String label() {
        return label;
    }

    /** 뒤에서 매핑하는 NCS 직무. 아직 모름이면 null (희망 NCS 직무를 지운다). */
    public JobRole ncsJob() {
        return ncsJob;
    }

    /** 직무 준비도에 쓰는 트랙 키 (보이는 순서). */
    public List<String> trackKeys() {
        return trackKeys;
    }

    /** 정확히 같은 이름만 받는다. null·모르는 값이면 empty. */
    public static Optional<CareerJobRole> parse(String value) {
        if (value == null) {
            return Optional.empty();
        }
        return Arrays.stream(values()).filter(r -> r.name().equals(value)).findFirst();
    }
}
