package com.vibenote.interview;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * I-2 통합 테스트 공통. 정리는 {@link InterviewTestSupport}와 같다 (analyses → analysis_pitches는 FK CASCADE).
 */
abstract class PitchTestSupport extends InterviewTestSupport {

    /** 근거가 파일 1(TodoController.java) L1-L2인 정상 내용. {@code conceptId}가 있으면 첫 항목에 연결한다. */
    static String contentJson(Long fileId, Long conceptId) {
        String concepts = conceptId == null ? "[]" : "[" + conceptId + "]";
        return ("{\"shortScript\":\"30초 소개\",\"longScript\":\"2분"
                    + " 소개\",\"techChoices\":[{\"name\":\"Spring MVC\",\"role\":\"TodoController가"
                    + " 요청을 받습니다.\",\"alternatives\":[\"WebFlux\"],\"tradeoff\":\"스레드를 요청마다 씁니다.\","
                    + "\"evidence\":[{\"fileId\":%d,\"path\":\"src/main/java/todo/TodoController.java\","
                    + "\"startLine\":1,\"endLine\":2}],\"conceptIds\":%s},{\"name\":\"@Transactional\",\"role\":\"TodoService.create를"
                    + " 묶습니다.\",\"alternatives\":[],\"tradeoff\":\"경계가 서비스에 고정됩니다.\","
                    + "\"evidence\":[{\"fileId\":%d,\"path\":\"src/main/java/todo/TodoService.java\","
                    + "\"startLine\":2,\"endLine\":3}],\"conceptIds\":[]}]}")
                .formatted(fileId, concepts, fileId);
    }

    long insertPitch(long analysisId, String status, int regenerations, String errorCode) {
        return insertPitch(analysisId, status, regenerations, errorCode, null);
    }

    long insertPitch(
            long analysisId, String status, int regenerations, String errorCode, String content) {
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        jdbc.update(
                "INSERT INTO analysis_pitches (analysis_id, status, error_code, regenerations,"
                        + " content, generated_at, created_at, updated_at) VALUES (?, ?, ?, ?, ?,"
                        + " ?, ?, ?)",
                analysisId,
                status,
                errorCode,
                regenerations,
                content,
                status.equals("DONE") ? now : null,
                now,
                now);
        return jdbc.queryForObject(
                "SELECT id FROM analysis_pitches WHERE analysis_id = ?", Long.class, analysisId);
    }

    Map<String, Object> pitchRow(long analysisId) {
        return jdbc.queryForMap("SELECT * FROM analysis_pitches WHERE analysis_id = ?", analysisId);
    }

    int pitchCount(long analysisId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM analysis_pitches WHERE analysis_id = ?",
                Integer.class,
                analysisId);
    }
}
