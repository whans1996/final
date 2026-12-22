package com.vibenote.team;

import java.util.EnumMap;
import java.util.Map;

/**
 * 개인 레이더의 역할 요구선 (FR-1h AC90). 목표 직무(UX-7 {@code user_career_goal.job_role})마다 영역별 0~100 기준이다. 채용
 * 공고의 일반적인 비중을 따른 A의 판단값이고(spec 10절 FR-1h 결정 ③), 점수가 아니라 "어디를 더 보면 좋은가"의 방향만 보인다.
 */
final class TeamRadarRoles {

    static final String UNDECIDED = "UNDECIDED";

    private static final Map<String, String> LABELS =
            Map.of(
                    "BACKEND",
                    "백엔드",
                    "FRONTEND",
                    "프론트엔드",
                    "FULLSTACK",
                    "풀스택",
                    "DATA",
                    "데이터",
                    UNDECIDED,
                    "아직 모름");

    private static final Map<String, Map<TeamArea, Integer>> REQUIRED =
            Map.of(
                    "BACKEND",
                    line(30, 80, 60, 60, 70),
                    "FRONTEND",
                    line(80, 30, 60, 50, 20),
                    "FULLSTACK",
                    line(70, 70, 60, 50, 50),
                    "DATA",
                    line(20, 40, 40, 60, 80),
                    UNDECIDED,
                    line(50, 50, 50, 50, 50));

    private TeamRadarRoles() {}

    /** 모르는 직무·null이면 {@link #UNDECIDED}. */
    static String normalize(String jobRole) {
        return jobRole != null && REQUIRED.containsKey(jobRole) ? jobRole : UNDECIDED;
    }

    static String label(String jobRole) {
        return LABELS.get(normalize(jobRole));
    }

    static int required(String jobRole, TeamArea area) {
        return REQUIRED.get(normalize(jobRole)).get(area);
    }

    private static Map<TeamArea, Integer> line(int fe, int be, int network, int cs, int db) {
        Map<TeamArea, Integer> map = new EnumMap<>(TeamArea.class);
        map.put(TeamArea.FE, fe);
        map.put(TeamArea.BE, be);
        map.put(TeamArea.NETWORK, network);
        map.put(TeamArea.CS, cs);
        map.put(TeamArea.DB, db);
        return map;
    }
}
