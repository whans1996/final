package com.vibenote.team;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestProjects;
import org.junit.jupiter.api.Test;

/** WP-3 팀장 위임·팀장 떠나기·팀 초대 코드 만료 (docs/specs/WP-3-account-notice.md AC12·AC13·AC15·AC25·AC26). */
class TeamOwnerTransferTest extends TeamTestSupport {

    static final String OWNER = "/api/teams/{id}/owner";
    static final String LEAVE = "/api/teams/{id}/members/me";
    static final String TEAM = "/api/teams/{id}";

    String role(long teamId, long userId) {
        return jdbc.queryForObject(
                "SELECT role FROM team_members WHERE team_id = ? AND user_id = ?",
                String.class,
                teamId,
                userId);
    }

    long ownerOf(long teamId) {
        return jdbc.queryForObject("SELECT owner_id FROM teams WHERE id = ?", Long.class, teamId);
    }

    @Test
    void AC12_팀장이_팀원을_고르면_204이고_역할과_owner_id가_바뀐다() throws Exception {
        long owner = insertUser("wp3owner");
        long v = insertUser("wp3v");
        long team = insertTeam(owner, "팀", "WP3T0001", BASE);
        addMember(team, v, BASE.plusMinutes(1));

        perform(put(OWNER, team), owner, "{\"userId\":" + v + "}")
                .andExpect(status().isNoContent());

        assertThat(role(team, v)).isEqualTo("OWNER");
        assertThat(role(team, owner)).isEqualTo("MEMBER");
        assertThat(ownerOf(team)).isEqualTo(v);
    }

    @Test
    void AC12_팀원이_아니면_TEAM_005_자기_자신이면_COMMON_400_팀장이_아니면_TEAM_403_멤버가_아니면_TEAM_404()
            throws Exception {
        long owner = insertUser("wp3owner");
        long v = insertUser("wp3v");
        long stranger = insertUser("wp3stranger");
        long team = insertTeam(owner, "팀", "WP3T0001", BASE);
        addMember(team, v, BASE.plusMinutes(1));

        perform(put(OWNER, team), owner, "{\"userId\":" + stranger + "}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_005"));
        perform(put(OWNER, team), owner, "{\"userId\":" + owner + "}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        perform(put(OWNER, team), v, "{\"userId\":" + v + "}")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TEAM_403"));
        perform(put(OWNER, team), stranger, "{\"userId\":" + v + "}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_404"));
        perform(put(OWNER, 99999999L), owner, "{\"userId\":" + v + "}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_404"));
        assertThat(ownerOf(team)).isEqualTo(owner);
    }

    @Test
    void AC13_팀원이_있는_팀장이_떠나면_가장_먼저_가입한_팀원이_팀장이_된다() throws Exception {
        long owner = insertUser("wp3owner");
        long late = insertUser("wp3late");
        long early = insertUser("wp3early");
        long tieLow = insertUser("wp3tielow");
        long team = insertTeam(owner, "팀", "WP3T0001", BASE);
        addMember(team, late, BASE.plusMinutes(5));
        addMember(team, early, BASE.plusMinutes(1));
        addMember(team, tieLow, BASE.plusMinutes(5));

        perform(delete(LEAVE, team), owner).andExpect(status().isNoContent());

        assertThat(isMember(team, owner)).isFalse();
        assertThat(role(team, early)).isEqualTo("OWNER");
        assertThat(ownerOf(team)).isEqualTo(early);
        assertThat(memberCount(team)).isEqualTo(3);
    }

    @Test
    void AC13_팀장이_넘기고_떠나면_내_공유_분석과_담당_폴더만_정리되고_팀원의_것은_남는다() throws Exception {
        long owner = insertUser("wp3owner");
        long v = insertUser("wp3v");
        long team = insertTeam(owner, "팀", "WP3T0001", BASE);
        addMember(team, v, BASE.plusMinutes(1));
        long mine = doneAnalysis(owner, "내 분석");
        long theirs = doneAnalysis(v, "팀원 분석");
        jdbc.update(
                "INSERT INTO team_analyses (team_id, analysis_id) VALUES (?, ?), (?, ?)",
                team,
                mine,
                team,
                theirs);
        jdbc.update(
                "INSERT INTO team_projects (team_id, source_url, name, created_by, created_at)"
                        + " VALUES (?, 'https://github.com/demo/wp3', 'wp3', ?, ?)",
                team,
                owner,
                BASE);
        long project = lastId();
        jdbc.update(
                "INSERT INTO team_project_ownerships (team_project_id, user_id, position, path)"
                        + " VALUES (?, ?, 0, 'src/a'), (?, ?, 0, 'src/b')",
                project,
                owner,
                project,
                v);

        perform(delete(LEAVE, team), owner).andExpect(status().isNoContent());

        assertThat(ownerOf(team)).isEqualTo(v);
        assertThat(
                        count(
                                "SELECT COUNT(*) FROM team_analyses WHERE team_id = ? AND"
                                        + " analysis_id = ?",
                                team,
                                mine))
                .isZero();
        assertThat(
                        count(
                                "SELECT COUNT(*) FROM team_analyses WHERE team_id = ? AND"
                                        + " analysis_id = ?",
                                team,
                                theirs))
                .isEqualTo(1);
        assertThat(
                        count(
                                "SELECT COUNT(*) FROM team_project_ownerships WHERE team_project_id"
                                        + " = ? AND user_id = ?",
                                project,
                                owner))
                .isZero();
        assertThat(
                        count(
                                "SELECT COUNT(*) FROM team_project_ownerships WHERE team_project_id"
                                        + " = ? AND user_id = ?",
                                project,
                                v))
                .isEqualTo(1);
        assertThat(count("SELECT COUNT(*) FROM team_projects WHERE id = ?", project)).isEqualTo(1);
    }

    private long doneAnalysis(long userId, String title) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, progress, created_at) VALUES (?, ?, 'ZIP', ?, ?,"
                        + " 'JUNIOR', 'DONE', 100, ?)",
                userId,
                TestProjects.zip(jdbc, userId),
                "proj-" + title,
                title,
                BASE);
        return lastId();
    }

    @Test
    void AC13_같은_시각에_가입했으면_회원_ID_작은_쪽이_팀장이_된다() throws Exception {
        long owner = insertUser("wp3owner");
        long first = insertUser("wp3first");
        long second = insertUser("wp3second");
        long team = insertTeam(owner, "팀", "WP3T0001", BASE);
        addMember(team, second, BASE.plusMinutes(1));
        addMember(team, first, BASE.plusMinutes(1));

        perform(delete(LEAVE, team), owner).andExpect(status().isNoContent());

        assertThat(ownerOf(team)).isEqualTo(Math.min(first, second));
    }

    @Test
    void AC13_혼자인_팀장이_떠나면_팀을_지운다() throws Exception {
        long owner = insertUser("wp3owner");
        long team = insertTeam(owner, "팀", "WP3T0001", BASE);

        perform(delete(LEAVE, team), owner).andExpect(status().isNoContent());

        assertThat(count("SELECT COUNT(*) FROM teams WHERE id = ?", team)).isZero();
    }

    @Test
    void AC15_팀장에게만_nextOwnerId가_있고_혼자면_null이다() throws Exception {
        long owner = insertUser("wp3owner");
        long v = insertUser("wp3v");
        long w = insertUser("wp3w");
        long team = insertTeam(owner, "팀", "WP3T0001", BASE);
        addMember(team, w, BASE.plusMinutes(2));
        addMember(team, v, BASE.plusMinutes(1));
        long solo = insertTeam(owner, "혼자", "WP3T0002", BASE);

        perform(get(TEAM, team), owner)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextOwnerId").value(v))
                .andExpect(jsonPath("$.inviteCodeExpiresAt").isString());
        perform(get(TEAM, team), v)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextOwnerId").isEmpty())
                .andExpect(jsonPath("$.inviteCodeExpiresAt").isEmpty());
        perform(get(TEAM, solo), owner)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextOwnerId").isEmpty());
    }

    @Test
    void AC25_팀을_만들거나_코드를_다시_만들면_만료가_7일_뒤다() throws Exception {
        long owner = insertUser("wp3owner");

        String created =
                perform(post("/api/teams"), owner, "{\"name\":\"새 팀\"}")
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.inviteCodeExpiresAt").isString())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        long team = objectMapper.readTree(created).get("id").asLong();
        assertThat(
                        count(
                                "SELECT COUNT(*) FROM teams WHERE id = ? AND invite_code_expires_at"
                                        + " BETWEEN NOW() + INTERVAL 7 DAY - INTERVAL 1 MINUTE AND"
                                        + " NOW() + INTERVAL 7 DAY + INTERVAL 1 MINUTE",
                                team))
                .isEqualTo(1);

        jdbc.update(
                "UPDATE teams SET invite_code_expires_at = NOW() - INTERVAL 1 DAY WHERE id = ?",
                team);
        perform(post("/api/teams/{id}/invite-code", team), owner)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inviteCodeExpiresAt").isString());
        assertThat(
                        count(
                                "SELECT COUNT(*) FROM teams WHERE id = ? AND invite_code_expires_at"
                                        + " > NOW() + INTERVAL 6 DAY",
                                team))
                .isEqualTo(1);
    }

    @Test
    void AC26_만료된_팀_초대_코드로_가입하면_400_TEAM_017() throws Exception {
        long owner = insertUser("wp3owner");
        long w = insertUser("wp3w");
        long team = insertTeam(owner, "팀", "WP3T0001", BASE);
        jdbc.update(
                "UPDATE teams SET invite_code_expires_at = NOW() - INTERVAL 1 MINUTE WHERE id = ?",
                team);

        perform(post("/api/teams/join"), w, "{\"inviteCode\":\"WP3T0001\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("TEAM_017"))
                .andExpect(jsonPath("$.message").value("만료된 초대 코드입니다. 팀장에게 새 코드를 받으세요."));
        assertThat(isMember(team, w)).isFalse();
    }
}
