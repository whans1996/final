package com.vibenote.team;

import com.vibenote.challenge.ChallengeProgressService;
import java.util.List;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

/**
 * 데모 팀 "스터디메이트" 팀원의 최근 학습 기록을 기동일 기준으로 넣는다 (docs/specs/NU-2-new-ui-fixes.md AC7). 데모 시드의 활동 날짜는
 * 11월로 고정이라 시연일에 팀 현황 7일·30일 창이 비어 보였다.
 *
 * <p>Flyway 반복 마이그레이션은 내용이 같으면 다시 적용되지 않으므로, 모든 싱글톤(Flyway 마이그레이션 포함)이 만들어진 뒤 기동할 때마다 {@code
 * classpath:demo/recent-activity.sql}을 실행한다. 스크립트는 다시 실행해도 중복 행을 만들지 않고, 끝낸 복습 계획은 전에 넣은 행을 지우고 다시
 * 넣어 날이 바뀐 뒤 다시 띄워도 쌓이지 않는다. 실패하면 경고만 남기고 기동을 이어 간다.
 *
 * <p>끝낸 복습 계획을 넣으므로 그 회원이 참여 중인 미달성 챌린지의 달성도를 F-25 규칙({@link
 * ChallengeProgressService#recountOpen})으로 다시 센다. 데모 시드의 "progress = 다시 센 값" 불변식(DS-09 AC11)을 지킨다.
 */
@Component
@Profile("demo")
public class DemoRecentActivitySeed implements SmartInitializingSingleton {

    static final String SCRIPT = "demo/recent-activity.sql";

    private static final Logger log = LoggerFactory.getLogger(DemoRecentActivitySeed.class);

    /** 스크립트가 기록을 넣는 회원 (팀장·팀원. 시연 주인공은 빠진다). */
    static final List<String> MEMBERS =
            List.of("minjun@example.com", "seoyeon@example.com", "jiho@example.com");

    private final DataSource dataSource;
    private final JdbcTemplate jdbc;
    private final ChallengeProgressService progressService;

    public DemoRecentActivitySeed(
            DataSource dataSource, JdbcTemplate jdbc, ChallengeProgressService progressService) {
        this.dataSource = dataSource;
        this.jdbc = jdbc;
        this.progressService = progressService;
    }

    @Override
    public void afterSingletonsInstantiated() {
        // 배포는 prod,demo로 뜬다. DB 상태(숨긴 카드 등) 때문에 시드가 실패해도 서버 기동은 막지 않는다 (NU-2 reviewer)
        try {
            seed();
        } catch (DataAccessException e) {
            log.warn("데모 팀원의 최근 학습 기록을 넣지 못했습니다 ({}): {}", SCRIPT, e.getMessage());
        }
    }

    /** 스크립트를 한 연결에서 실행한다 (임시 테이블을 문장 사이에 쓴다). */
    public void seed() {
        new ResourceDatabasePopulator(new ClassPathResource(SCRIPT)).execute(dataSource);
        // 결과를 다 읽은 뒤 센다 (recountOpen은 행을 잠그는 자기 트랜잭션이다)
        List<long[]> open =
                jdbc.query(
                        "SELECT p.challenge_id, p.user_id FROM challenge_participants p"
                                + " JOIN users u ON u.id = p.user_id"
                                + " WHERE p.completed_at IS NULL AND u.email IN (?, ?, ?)",
                        (rs, i) -> new long[] {rs.getLong(1), rs.getLong(2)},
                        MEMBERS.toArray());
        open.forEach(p -> progressService.recountOpen(p[0], p[1]));
        log.info("데모 팀원의 최근 학습 기록을 오늘 기준으로 넣었습니다 ({}).", SCRIPT);
    }
}
