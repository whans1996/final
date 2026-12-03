package com.vibenote.seedsource;

import com.vibenote.seedsource.PageFetcher.Fetch;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.function.Function;

/**
 * reference가 HTTP 403이면 사람이 브라우저로 저장한 페이지를 읽는다 (K-3d AC5, #280). dev.mysql.com이 러너 요청을 403으로 거절하지만
 * robots.txt는 {@code /doc/}를 허용하므로, UA를 위장하지 않고 사람이 "웹페이지, HTML만"으로 저장한 파일을 쓴다. 저장본은 {@code
 * <root>/<host>/<URL 경로>}에 두고(경로가 {@code /}로 끝나면 {@code index.html}) 커밋하지 않는다. 403이 아닌
 * 실패(404·네트워크·허용 목록 밖)는 저장본이 있어도 쓰지 않는다 (없어진 페이지를 옛 저장본으로 가리지 않게).
 */
final class SavedPages {

    static final String VIA = "saved";

    private final Path root;
    private final Function<String, Fetch> direct;

    SavedPages(Path root, Function<String, Fetch> direct) {
        this.root = root.toAbsolutePath().normalize();
        this.direct = direct;
    }

    Fetch fetch(String url) {
        Fetch f = direct.apply(url);
        if (f.ok() || f.status() != 403) return f;
        Path file = pathFor(root, url);
        if (file == null || !Files.isRegularFile(file)) return f;
        try {
            String html = Files.readString(file, StandardCharsets.UTF_8);
            return new Fetch(true, 403, PageFetcher.withoutFragment(url), html, null, VIA);
        } catch (IOException e) {
            throw new UncheckedIOException("저장본을 읽지 못했습니다: " + file, e);
        }
    }

    /** 저장본 경로. URL이 아니거나 호스트 폴더 밖을 가리키면 null */
    static Path pathFor(Path root, String url) {
        URI uri;
        try {
            uri = URI.create(PageFetcher.withoutFragment(url));
        } catch (IllegalArgumentException e) {
            return null;
        }
        if (uri.getHost() == null) return null;
        String path = uri.getPath() == null || uri.getPath().isEmpty() ? "/" : uri.getPath();
        if (path.endsWith("/")) path += "index.html";
        Path hostDir =
                root.toAbsolutePath().normalize().resolve(uri.getHost().toLowerCase(Locale.ROOT));
        Path file = hostDir.resolve(path.substring(1)).normalize();
        return file.startsWith(hostDir) && !file.equals(hostDir) ? file : null;
    }
}
