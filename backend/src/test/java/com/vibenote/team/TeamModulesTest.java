package com.vibenote.team;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.team.domain.FileModule;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 팀 프로젝트 공통 모듈 이름 (#596, FR-1h 히트맵·작성 지도). */
class TeamModulesTest {

    @Test
    void ISSUE596_분석이_정한_모듈이_있으면_그_이름이고_여럿이면_먼저_온_최근_분석_것이다() {
        TeamModules modules =
                TeamModules.of(
                        List.of(
                                new FileModule("src/auth/AuthController.java", "src/auth"),
                                new FileModule("src/auth/AuthController.java", "src")));

        assertThat(modules.moduleOf("src/auth/AuthController.java")).isEqualTo("src/auth");
    }

    @Test
    void ISSUE596_모듈이_없는_파일은_같은_폴더_파일들이_가장_많이_속한_모듈을_따른다() {
        TeamModules modules =
                TeamModules.of(
                        List.of(
                                new FileModule("src/auth/dto/LoginRequest.java", "src/auth"),
                                new FileModule("src/auth/dto/LoginResponse.java", "src/auth"),
                                new FileModule("src/auth/dto/Token.java", "src/auth/dto@DOMAIN"),
                                new FileModule("App.java", "(root)")));

        // 전체 해설을 돌리지 않은 분석에만 있는 파일
        assertThat(modules.moduleOf("src/auth/dto/SignupRequest.java")).isEqualTo("src/auth");
        assertThat(modules.moduleOf("Main.java")).isEqualTo("(root)");
    }

    @Test
    void ISSUE596_같은_수면_이름순_첫째_모듈이라_보는_순서와_관계없이_같다() {
        List<FileModule> rows =
                List.of(
                        new FileModule("src/a/One.java", "src/a@WEB"),
                        new FileModule("src/a/Two.java", "src/a@DATA"));

        assertThat(TeamModules.of(rows).moduleOf("src/a/Three.java")).isEqualTo("src/a@DATA");
        assertThat(TeamModules.of(rows.reversed()).moduleOf("src/a/Three.java"))
                .isEqualTo("src/a@DATA");
    }

    @Test
    void ISSUE596_아는_모듈이_없으면_상위_폴더이고_루트_파일은_슬래시_경로가_없으면_null() {
        TeamModules modules =
                TeamModules.of(List.of(new FileModule(null, "x"), new FileModule("a/B.java", " ")));

        assertThat(modules.moduleOf("src/user/UserMapper.java")).isEqualTo("src/user");
        assertThat(modules.moduleOf("a/B.java")).isEqualTo("a");
        assertThat(modules.moduleOf("README.md")).isEqualTo("/");
        assertThat(modules.moduleOf("/README.md")).isEqualTo("/");
        assertThat(modules.moduleOf(null)).isNull();
        assertThat(modules.moduleOf(" ")).isNull();
    }
}
