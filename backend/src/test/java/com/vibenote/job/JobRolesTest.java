package com.vibenote.job;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** WP-8 4절: job-roles.json 형식 검사와 ncs_units 대조 (어긋나면 기동 실패). */
class JobRolesTest {

    /** 6개 세분류마다 능력단위 하나 + 모든 환승역이 다른 세분류("응용 외")에 있는 ncs_units. */
    private static Map<String, String> validUnits(JobRoles roles) {
        Map<String, String> units = new HashMap<>();
        for (JobDefinition def : roles.all()) {
            units.put("main-" + def.role(), def.subClass());
        }
        for (JobDefinition def : roles.all()) {
            for (String code : def.related()) {
                units.putIfAbsent(code, "다른 세분류");
            }
        }
        return units;
    }

    @Test
    void AC1_저장소의_파일은_6개_직무를_고정_순서로_읽는다() {
        JobRoles roles = new JobRoles(null);
        assertThat(roles.all()).extracting(JobDefinition::role).containsExactly(JobRole.values());
        JobDefinition db = roles.get(JobRole.DB);
        assertThat(db.subClass()).isEqualTo("DB엔지니어링");
        assertThat(db.related()).hasSize(3);
        assertThat(db.covers("2001020413_19v4", "DB엔지니어링")).isTrue();
        assertThat(db.covers("2001020211_23v6", "응용SW엔지니어링")).isTrue();
        assertThat(db.covers("2001020225_23v6", "응용SW엔지니어링")).isFalse();
        assertThat(db.isRelated("2001020211_23v6", "응용SW엔지니어링")).isTrue();
    }

    @Test
    void 순서가_다르거나_빠진_직무가_있으면_기동_실패() {
        assertThatThrownBy(() -> new JobRoles("ncs/job-roles-bad-order.json", null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("순서");
    }

    @Test
    void 환승역이_3개를_넘으면_기동_실패() {
        assertThatThrownBy(() -> new JobRoles("ncs/job-roles-bad-related.json", null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("환승역");
    }

    @Test
    void 고용24_직종코드가_없으면_기동_실패() {
        assertThatThrownBy(() -> new JobRoles("ncs/job-roles-bad-jobscd.json", null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("work24JobsCd");
    }

    @Test
    void 이슈396_공고_제목_키워드가_없으면_기동_실패() {
        assertThatThrownBy(() -> new JobRoles("ncs/job-roles-bad-keywords.json", null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("titleKeywords는 말 1개 이상");
    }

    @Test
    void 세분류나_환승역이_ncs_units와_맞지_않으면_기동_실패() {
        JobRoles roles = new JobRoles(null);

        Map<String, String> missingRelated = validUnits(roles);
        missingRelated.remove("2001020413_19v4");
        assertThatThrownBy(() -> roles.validateUnits(missingRelated))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("2001020413_19v4이 ncs_units에 없습니다");

        Map<String, String> missingSubClass = validUnits(roles);
        missingSubClass.remove("main-ARCHITECTURE");
        assertThatThrownBy(() -> roles.validateUnits(missingSubClass))
                .hasMessageContaining("SW아키텍처");

        Map<String, String> sameSubClass = validUnits(roles);
        sameSubClass.put("2001020413_19v4", "응용SW엔지니어링");
        assertThatThrownBy(() -> roles.validateUnits(sameSubClass)).hasMessageContaining("같은 세분류");
    }

    @Test
    void ncs_units와_맞으면_통과한다() {
        JobRoles roles = new JobRoles(null);
        roles.validateUnits(validUnits(roles));
    }
}
