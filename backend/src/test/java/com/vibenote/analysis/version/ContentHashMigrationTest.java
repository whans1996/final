package com.vibenote.analysis.version;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.common.IntegrationTestBase;
import java.util.Map;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * P-1b V20 파일 해시 (docs/specs/P-1b-incremental-reanalysis.md AC7). 같은 컨테이너의 별도 스키마에 V19까지 적용하고 행을 넣은
 * 뒤 V20을 적용한다. 앱 스키마(vibenote)는 건드리지 않는다.
 */
class ContentHashMigrationTest extends IntegrationTestBase {

    private static final String SCHEMA = "v20_content_hash";
    private static final String KOREAN = "// 로그인 토큰을 검증한다 ✅\nclass JwtProvider {}\n";
    private static final String ASCII = "package a;\nclass A {}\n";

    private final JdbcTemplate root = new JdbcTemplate(dataSource(""));

    private static DriverManagerDataSource dataSource(String schema) {
        // Testcontainers MySQL은 root 비밀번호를 앱 계정 비밀번호와 같게 둔다
        String url =
                "jdbc:mysql://%s:%d/%s"
                        .formatted(MYSQL.getHost(), MYSQL.getMappedPort(3306), schema);
        return new DriverManagerDataSource(url, "root", MYSQL.getPassword());
    }

    private static Flyway flyway(String target) {
        return Flyway.configure()
                .dataSource(dataSource(SCHEMA))
                .locations("classpath:db/migration")
                .placeholderReplacement(false)
                // 반복 마이그레이션(R__seed_concepts.sql)은 늘 최신 스키마의 열을 써서 target보다 새 열이 없으면 실패한다
                .repeatableSqlMigrationPrefix("SKIP_REPEATABLE")
                .target(target)
                .load();
    }

    @AfterEach
    void dropSchema() {
        root.execute("DROP DATABASE IF EXISTS " + SCHEMA);
    }

    @Test
    void AC7_V20은_기존_파일_행의_해시를_채우고_새_행도_원문으로_해시를_계산한다() {
        root.execute("DROP DATABASE IF EXISTS " + SCHEMA);
        root.execute("CREATE DATABASE " + SCHEMA);
        flyway("19").migrate();
        JdbcTemplate db = new JdbcTemplate(dataSource(SCHEMA));
        long analysisId = insertAnalysis(db);
        insertFile(db, analysisId, "src/JwtProvider.java", KOREAN);
        insertFile(db, analysisId, "src/A.java", ASCII);

        flyway("20").migrate();

        assertThat(hashOf(db, "src/JwtProvider.java")).isEqualTo(ContentHash.sha256Hex(KOREAN));
        assertThat(hashOf(db, "src/A.java")).isEqualTo(ContentHash.sha256Hex(ASCII));
        // 마이그레이션 뒤 넣은 행도 INSERT가 해시를 몰라도 채워진다
        insertFile(db, analysisId, "src/B.java", KOREAN + "// 바뀜\n");
        assertThat(hashOf(db, "src/B.java")).isEqualTo(ContentHash.sha256Hex(KOREAN + "// 바뀜\n"));
        Map<String, Object> row =
                db.queryForMap(
                        "SELECT change_type, explanation_reused FROM analysis_files WHERE path ="
                                + " 'src/A.java'");
        assertThat(row.get("change_type")).isNull();
        assertThat(row.get("explanation_reused")).isEqualTo(false);
        Map<String, Object> analysis =
                db.queryForMap(
                        "SELECT base_analysis_id, base_version_id, removed_files, removed_paths"
                                + " FROM analyses WHERE id = ?",
                        analysisId);
        assertThat(analysis.values()).containsOnlyNulls();
        assertThat(
                        db.queryForObject(
                                "SELECT IS_NULLABLE FROM information_schema.COLUMNS WHERE"
                                        + " TABLE_SCHEMA = ? AND TABLE_NAME = 'analysis_concepts'"
                                        + " AND COLUMN_NAME = 'new_in_version'",
                                String.class,
                                SCHEMA))
                .isEqualTo("YES");
    }

    private static long insertAnalysis(JdbcTemplate db) {
        db.update(
                "INSERT INTO users (email, password_hash, nickname, level)"
                        + " VALUES ('me@v20.test', 'x', 'me', 'JUNIOR')");
        long userId =
                db.queryForObject("SELECT id FROM users WHERE email = 'me@v20.test'", Long.class);
        db.update(
                "INSERT INTO projects (user_id, source_type, name) VALUES (?, 'ZIP', 'p')", userId);
        // DriverManagerDataSource는 문장마다 새 연결이라 LAST_INSERT_ID()를 쓸 수 없다
        long projectId = db.queryForObject("SELECT MAX(id) FROM projects", Long.class);
        db.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status) VALUES (?, ?, 'ZIP', 'p', 'p', 'JUNIOR', 'DONE')",
                userId,
                projectId);
        return db.queryForObject("SELECT MAX(id) FROM analyses", Long.class);
    }

    private static void insertFile(JdbcTemplate db, long analysisId, String path, String content) {
        db.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content) VALUES (?, ?,"
                        + " 'service', ?)",
                analysisId,
                path,
                content);
    }

    private static String hashOf(JdbcTemplate db, String path) {
        return db.queryForObject(
                "SELECT content_hash FROM analysis_files WHERE path = ?", String.class, path);
    }
}
