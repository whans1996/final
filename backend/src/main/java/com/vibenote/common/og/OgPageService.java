package com.vibenote.common.og;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

/**
 * 공유 미리보기 봇에게 줄 OG 메타 HTML (docs/specs/WP-12b-shell.md AC25~AC29, R11). Caddy가 봇 User-Agent만 이리로
 * 보낸다.
 *
 * <ul>
 *   <li>공개 분석: WP-1 비회원 공개 규칙({@link AnalysisService#checkViewableDetail(AnalysisViewer, long)}에
 *       비회원 viewer)을 그대로 쓴다. 비밀 링크 토큰·로그인 주인은 보지 않는다 (AC25)
 *   <li>볼 수 없는 분석·회원은 모두 같은 사이트 기본 HTML이다. 상태 코드·본문으로 있는지를 구분할 수 없게 (AC26)
 *   <li>모든 값은 HTML 이스케이프한다 (AC28)
 * </ul>
 */
@Service
public class OgPageService {

    static final String SITE_NAME = "바이브노트";
    static final String SITE_TITLE = "바이브노트 — AI가 쓴 코드를 내 지식으로";
    static final String SITE_DESCRIPTION =
            "AI가 쓴 코드를 수준별 설명 → 개념 카드 → 퀴즈·복습으로 내 지식으로 만들고, 내 프로젝트를 근거를 들어 설명하세요.";
    static final String DEFAULT_BIO = "바이브노트에서 내 프로젝트를 설명할 수 있게 공부하고 있어요.";
    static final int DESCRIPTION_LIMIT = 120;

    private static final AnalysisViewer GUEST = new AnalysisViewer(null, null);

    private final AnalysisService analysisService;
    private final UserService userService;
    private final String baseUrl;

    public OgPageService(
            AnalysisService analysisService,
            UserService userService,
            @Value("${app.public-base-url:http://localhost:5173}") String baseUrl) {
        this.analysisService = analysisService;
        this.userService = userService;
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    public String site() {
        return page(SITE_TITLE, SITE_DESCRIPTION, baseUrl + "/");
    }

    /** id가 숫자가 아니거나 비회원이 볼 수 없는 분석이면 사이트 기본 HTML. */
    public String analysis(String rawId) {
        Long id = parseId(rawId);
        if (id == null) {
            return site();
        }
        AnalysisDetail detail;
        try {
            detail = analysisService.checkViewableDetail(GUEST, id);
        } catch (BusinessException notViewable) {
            return site();
        }
        String name = firstText(detail.getTitle(), detail.getProjectName(), SITE_NAME);
        String summary = detail.getOverview() == null ? null : detail.getOverview().summary();
        return page(
                name + " 분석 · " + SITE_NAME,
                clip(firstText(summary, SITE_DESCRIPTION)),
                baseUrl + "/analyses/" + id);
    }

    /** 없거나 탈퇴한 회원이면 사이트 기본 HTML. 닉네임·소개만 쓴다 (이메일·역할 없음, AC27). */
    public String user(String rawId) {
        Long id = parseId(rawId);
        if (id == null) {
            return site();
        }
        User user;
        try {
            user = userService.getPublicMember(id);
        } catch (BusinessException notFound) {
            return site();
        }
        return page(
                user.getNickname() + " · " + SITE_NAME,
                clip(firstText(user.getBio(), DEFAULT_BIO)),
                baseUrl + "/users/" + id);
    }

    private String page(String title, String description, String url) {
        String t = escape(title);
        String d = escape(description);
        String u = escape(url);
        String image = escape(baseUrl + "/og-image.png");
        return "<!doctype html>\n"
                + "<html lang=\"ko\"><head>\n"
                + "<meta charset=\"utf-8\">\n"
                + "<title>"
                + t
                + "</title>\n"
                + meta("name", "description", d)
                + meta("property", "og:site_name", SITE_NAME)
                + meta("property", "og:type", "website")
                + meta("property", "og:title", t)
                + meta("property", "og:description", d)
                + meta("property", "og:url", u)
                + meta("property", "og:image", image)
                + meta("property", "og:image:width", "1200")
                + meta("property", "og:image:height", "630")
                + meta("name", "twitter:card", "summary_large_image")
                + "<link rel=\"canonical\" href=\""
                + u
                + "\">\n"
                + "</head><body></body></html>\n";
    }

    /** HTML 특수 문자(&lt; &gt; &quot; &amp; &#39;)만 바꾼다. UTF-8이라 ·—→… 같은 글자는 그대로 둔다 (AC28). */
    private static String escape(String text) {
        return HtmlUtils.htmlEscape(text, StandardCharsets.UTF_8.name());
    }

    private static String meta(String attr, String key, String escapedContent) {
        return "<meta " + attr + "=\"" + key + "\" content=\"" + escapedContent + "\">\n";
    }

    private static Long parseId(String raw) {
        if (raw == null || !raw.matches("\\d{1,18}")) {
            return null;
        }
        return Long.parseLong(raw);
    }

    private static String firstText(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.strip();
            }
        }
        return "";
    }

    /** 줄바꿈·연속 공백을 한 칸으로 줄이고 앞 120자(코드 포인트)만, 잘렸으면 "…". */
    static String clip(String text) {
        String flat = text.replaceAll("\\s+", " ").strip();
        if (flat.codePointCount(0, flat.length()) <= DESCRIPTION_LIMIT) {
            return flat;
        }
        return flat.substring(0, flat.offsetByCodePoints(0, DESCRIPTION_LIMIT)) + "…";
    }
}
