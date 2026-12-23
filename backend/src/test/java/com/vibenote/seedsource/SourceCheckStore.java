package com.vibenote.seedsource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import tools.jackson.core.util.DefaultIndenter;
import tools.jackson.core.util.DefaultPrettyPrinter;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * 출처 대조 결과 {@code data/seed/source-check.json} (K-3b AC7·AC11). 카드 경로순, 칸 순서 고정, 줄바꿈 {@code \n}이라
 * 같은 결과면 어느 PC에서 써도 바이트까지 같다. 페이지 본문·발췌는 넣지 않는다 (라이선스). 형식은 spec 4절.
 */
final class SourceCheckStore {

    static final int VERSION = 1;
    private static final ObjectMapper JSON = JsonMapper.builder().build();

    /**
     * @param chars 추출 단락 글자 수 합계 (K-3c AC4). 열림 실패나 이 칸이 없던 옛 결과면 null
     * @param via {@code "saved"}면 403이라 사람이 브라우저로 저장한 페이지로 열었다 (K-3d AC5). 직접 받았거나 옛 결과면 null
     */
    record Open(boolean ok, Integer status, String note, Integer chars, String via) {}

    record StoredSentence(
            String section,
            int no,
            String text,
            String verdict,
            List<Integer> passages,
            String reason) {}

    /**
     * @param model 요청한 모델 (설정값. 다시 판정 조건에 쓴다)
     * @param respondedModel 실제로 응답한 모델
     * @param cardHash 판정한 카드 절의 해시 (판정 전이면 null)
     * @param pageHash 판정에 쓴 페이지 본문의 해시 (판정 전이면 null)
     */
    record Entry(
            String reference,
            String finalUrl,
            Open open,
            String cardHash,
            String pageHash,
            String model,
            String respondedModel,
            String promptVersion,
            String judgedAt,
            List<StoredSentence> sentences,
            boolean flag,
            List<String> flagReasons) {

        Entry withPromptVersion(String version) {
            return new Entry(
                    reference,
                    finalUrl,
                    open,
                    cardHash,
                    pageHash,
                    model,
                    respondedModel,
                    version,
                    judgedAt,
                    sentences,
                    flag,
                    flagReasons);
        }

        /** 판정 칸(reference·최종 URL 포함)은 그대로 두고 열림 결과와 플래그 이유만 바꾼다 */
        Entry withOpen(Open open, List<String> flagReasons) {
            return new Entry(
                    reference,
                    finalUrl,
                    open,
                    cardHash,
                    pageHash,
                    model,
                    respondedModel,
                    promptVersion,
                    judgedAt,
                    sentences,
                    !flagReasons.isEmpty(),
                    flagReasons);
        }
    }

    private SourceCheckStore() {}

    static Map<String, Entry> read(Path file) throws IOException {
        Map<String, Entry> out = new TreeMap<>();
        if (!Files.exists(file)) return out;
        JsonNode root = JSON.readTree(Files.readString(file, StandardCharsets.UTF_8));
        for (Map.Entry<String, JsonNode> e : root.path("cards").properties()) {
            JsonNode n = e.getValue();
            JsonNode o = n.path("open");
            List<StoredSentence> sentences = new ArrayList<>();
            for (JsonNode s : n.path("sentences")) {
                List<Integer> passages = new ArrayList<>();
                s.path("passages").forEach(p -> passages.add(p.asInt()));
                sentences.add(
                        new StoredSentence(
                                s.path("section").asString(),
                                s.path("no").asInt(),
                                s.path("text").asString(),
                                s.path("verdict").asString(),
                                List.copyOf(passages),
                                s.path("reason").asString("")));
            }
            List<String> reasons = new ArrayList<>();
            n.path("flagReasons").forEach(r -> reasons.add(r.asString()));
            out.put(
                    e.getKey(),
                    new Entry(
                            text(n, "reference"),
                            text(n, "finalUrl"),
                            new Open(
                                    o.path("ok").asBoolean(false),
                                    o.path("status").isNumber() ? o.path("status").asInt() : null,
                                    text(o, "note"),
                                    o.path("chars").isNumber() ? o.path("chars").asInt() : null,
                                    text(o, "via")),
                            text(n, "cardHash"),
                            text(n, "pageHash"),
                            text(n, "model"),
                            text(n, "respondedModel"),
                            text(n, "promptVersion"),
                            text(n, "judgedAt"),
                            List.copyOf(sentences),
                            n.path("flag").asBoolean(false),
                            List.copyOf(reasons)));
        }
        return out;
    }

    private static String text(JsonNode node, String key) {
        JsonNode v = node.get(key);
        return v == null || v.isNull() ? null : v.asString();
    }

    static void write(Path file, Map<String, Entry> entries) throws IOException {
        Map<String, Object> cards = new LinkedHashMap<>();
        new TreeMap<>(entries).forEach((k, v) -> cards.put(k, toMap(v)));
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("version", VERSION);
        root.put("cards", cards);
        writeJson(file, root);
    }

    /** {@code \n} 줄바꿈·2칸 들여쓰기로 쓴다 (PC마다 줄바꿈이 달라지지 않게) */
    static void writeJson(Path file, Object value) throws IOException {
        DefaultPrettyPrinter printer =
                new DefaultPrettyPrinter().withObjectIndenter(new DefaultIndenter("  ", "\n"));
        String json = JSON.writer().with(printer).writeValueAsString(value);
        Files.createDirectories(file.toAbsolutePath().getParent());
        Files.writeString(file, json + "\n", StandardCharsets.UTF_8);
    }

    private static Map<String, Object> toMap(Entry e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("reference", e.reference());
        m.put("finalUrl", e.finalUrl());
        Map<String, Object> open = new LinkedHashMap<>();
        open.put("ok", e.open().ok());
        open.put("status", e.open().status());
        open.put("note", e.open().note());
        open.put("chars", e.open().chars());
        // 저장본으로 연 경우만 남긴다 (K-3d AC5). 직접 받은 결과는 칸을 만들지 않아 기존 파일이 그대로다
        if (e.open().via() != null) open.put("via", e.open().via());
        m.put("open", open);
        m.put("cardHash", e.cardHash());
        m.put("pageHash", e.pageHash());
        m.put("model", e.model());
        m.put("respondedModel", e.respondedModel());
        m.put("promptVersion", e.promptVersion());
        m.put("judgedAt", e.judgedAt());
        List<Object> sentences = new ArrayList<>();
        for (StoredSentence s : e.sentences()) {
            Map<String, Object> sm = new LinkedHashMap<>();
            sm.put("section", s.section());
            sm.put("no", s.no());
            sm.put("text", s.text());
            sm.put("verdict", s.verdict());
            sm.put("passages", s.passages());
            sm.put("reason", s.reason());
            sentences.add(sm);
        }
        m.put("sentences", sentences);
        m.put("flag", e.flag());
        m.put("flagReasons", e.flagReasons());
        return m;
    }

    /**
     * 판정 대상 절을 {@link SeedCard#JUDGED_SECTIONS} 순서로 {@code ## <절>\n<내용>\n}로 이어 붙인 UTF-8의 SHA-256 앞
     * 16자리 (AC11). {@code scripts/seed-check.mjs}가 같은 값을 계산한다.
     */
    static String cardHash(SeedCard card) {
        StringBuilder s = new StringBuilder();
        for (String section : SeedCard.JUDGED_SECTIONS) {
            String text = card.sections().get(section);
            if (text != null)
                s.append("## ").append(section).append('\n').append(text).append('\n');
        }
        return hash(s.toString());
    }

    static String hash(String text) {
        try {
            byte[] digest =
                    MessageDigest.getInstance("SHA-256")
                            .digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest).substring(0, 16);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
