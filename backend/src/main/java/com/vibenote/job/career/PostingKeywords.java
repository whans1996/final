package com.vibenote.job.career;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 채용 공고 본문에서 개념 카드 키워드를 뽑는다 (UX-7 AC83, AI 없음). 두 가지 사전을 쓴다.
 *
 * <ol>
 *   <li>별칭 사전 {@link #ALIASES}: 공고에 자주 나오는 말(Spring·JPA·Docker 등) → 대표 카드 이름. 공개 카드에 없는 이름은 건너뛴다
 *   <li>카드 이름: 괄호 앞 이름과 괄호 안 별칭(·로 나열한 것은 빼고) 예) "의존성 주입 (DI)" → "의존성 주입", "DI"
 * </ol>
 *
 * <p>대소문자를 무시한다. 영문 말은 앞뒤가 영문·숫자가 아닐 때만 맞는다("Java"가 "JavaScript"에 걸리지 않게). 한글 말은 포함이면 맞고, {@link
 * Alias#blockers}에 있는 말 안에서는 맞지 않는다("자바"가 "자바스크립트"에). 한 카드는 한 번만, 공고에 처음 나온 순서로 최대 {@link
 * #MAX_KEYWORDS}개를 준다.
 */
final class PostingKeywords {

    static final int MAX_KEYWORDS = 30;

    /** 공고 말 → 대표 카드. keyword는 화면에 보이는 이름이다. */
    record Alias(String keyword, String cardName, List<String> words, List<String> blockers) {
        Alias(String keyword, String cardName, String... words) {
            this(keyword, cardName, List.of(words), List.of());
        }
    }

    /** 찾은 키워드 하나. position은 공고에서 처음 나온 위치. */
    record Match(String keyword, long conceptId, String name, int position) {}

    static final List<Alias> ALIASES =
            List.of(
                    new Alias("Spring", "IoC 컨테이너와 빈", "spring", "스프링"),
                    new Alias(
                            "Spring Boot",
                            "스프링 부트 자동 구성",
                            "spring boot",
                            "springboot",
                            "스프링 부트",
                            "스프링부트"),
                    new Alias(
                            "Spring Security",
                            "SecurityFilterChain",
                            "spring security",
                            "스프링 시큐리티"),
                    new Alias("JPA", "엔티티 매핑 (@Entity·@Id·@GeneratedValue)", "jpa", "hibernate"),
                    new Alias("MyBatis", "Mapper 인터페이스와 XML 매퍼", "mybatis", "마이바티스"),
                    new Alias("SQL", "JOIN (INNER·LEFT)", "sql"),
                    new Alias(
                            "RDBMS",
                            "기본 키와 외래 키",
                            "rdbms",
                            "mysql",
                            "mariadb",
                            "postgresql",
                            "oracle",
                            "관계형 데이터베이스"),
                    new Alias("인덱스·쿼리 튜닝", "인덱스와 복합 인덱스", "인덱스", "쿼리 튜닝", "쿼리 최적화", "실행 계획"),
                    new Alias("트랜잭션", "@Transactional 선언적 트랜잭션", "트랜잭션", "transaction"),
                    new Alias("DB 설계", "ERD와 관계 (1:1·1:N·N:M)", "db 설계", "데이터 모델링", "erd", "정규화"),
                    // K-4(12-22): 1차 새 카드가 생겨 "아직 다루지 않는 기술"에서 카드 연결로 옮김
                    new Alias("Kafka", "Kafka 핵심 (토픽·파티션·컨슈머 그룹)", "kafka", "카프카"),
                    new Alias("Redis", "Redis 캐시 저장소", "redis"),
                    new Alias("REST API", "REST API와 HTTP 메서드", "rest", "restful", "api 설계"),
                    new Alias("HTTP", "HTTP 메시지 구조 (요청 줄·헤더·본문)", "http"),
                    new Alias("HTTPS·TLS", "HTTPS와 TLS 핸드셰이크", "https", "tls", "ssl"),
                    new Alias("JWT", "JWT 기반 인증", "jwt"),
                    new Alias("OAuth", "OAuth2 소셜 로그인", "oauth", "oauth2", "소셜 로그인"),
                    new Alias("인증·인가", "인증과 인가", "인증", "authentication", "authorization"),
                    new Alias("보안", "보안 목표와 위협 모델 (기밀성·무결성·가용성)", "보안", "owasp"),
                    new Alias("XSS", "XSS (교차 사이트 스크립팅) 방어", "xss"),
                    new Alias("Java", "인터페이스와 다형성", List.of("java", "자바"), List.of("자바스크립트")),
                    new Alias("객체지향", "객체지향 4대 특성 (캡슐화·상속·추상화·다형성)", "객체지향", "객체 지향", "oop"),
                    new Alias(
                            "JavaScript",
                            "async/await와 Promise",
                            "javascript",
                            "자바스크립트",
                            "es6",
                            "ecmascript"),
                    new Alias("TypeScript", "기본 타입과 타입 추론", "typescript", "타입스크립트"),
                    new Alias("Vue", "반응성 (ref·reactive)", "vue", "vue.js", "vuejs", "vue3"),
                    new Alias("상태 관리", "Pinia 스토어", "pinia", "vuex", "상태 관리"),
                    new Alias("React", "useState 상태", "react", "리액트"),
                    new Alias(
                            "Next.js",
                            "React 프레임워크로 시작하기 (Next.js 같은 풀스택 프레임워크)",
                            "next.js",
                            "nextjs"),
                    new Alias("HTML", "시맨틱 요소 (header·main·nav·section)", "html", "html5"),
                    new Alias("CSS", "Flexbox 레이아웃", "css", "css3", "scss", "tailwind"),
                    new Alias("반응형 웹", "반응형 디자인 (미디어 쿼리·모바일 우선)", "반응형", "responsive"),
                    new Alias(
                            "웹 접근성",
                            "웹 접근성 기본 (alt·aria-label·키보드 포커스)",
                            "웹 접근성",
                            "접근성",
                            "wcag",
                            "a11y"),
                    new Alias(
                            "Git",
                            "Git 브랜치와 병합 (git merge)",
                            "git",
                            "github",
                            "gitlab",
                            "형상 관리",
                            "버전 관리"),
                    new Alias("코드 리뷰", "풀 리퀘스트와 코드 리뷰", "코드 리뷰", "code review"),
                    new Alias(
                            "CI/CD",
                            "GitHub Actions CI 워크플로",
                            "ci/cd",
                            "ci",
                            "github actions",
                            "jenkins"),
                    new Alias("Docker", "Dockerfile과 멀티 스테이지 빌드", "docker", "도커"),
                    new Alias("클라우드", "클라우드 가상 서버(VM)에 배포하기", "aws", "ec2", "gcp", "azure", "클라우드"),
                    new Alias("무중단 배포", "무중단 배포와 우아한 종료 (롤링·블루그린)", "무중단", "블루그린", "blue-green"),
                    new Alias(
                            "테스트 코드",
                            "JUnit 테스트 기본 (@Test·@BeforeEach·단언)",
                            "테스트 코드",
                            "단위 테스트",
                            "unit test",
                            "junit",
                            "tdd"),
                    new Alias("통합 테스트", "Testcontainers 통합 테스트", "통합 테스트", "testcontainers"),
                    new Alias(
                            "Linux", "터미널 명령줄 기초 (cd·ls·pwd)", "linux", "리눅스", "shell", "쉘", "터미널"),
                    new Alias(
                            "자료구조·알고리즘",
                            "시간 복잡도 (Big-O)",
                            "자료구조",
                            "알고리즘",
                            "data structure",
                            "algorithm",
                            "코딩 테스트"),
                    new Alias("운영체제", "프로세스와 스레드", "운영체제", "멀티스레드", "멀티 스레드", "동시성", "os"),
                    new Alias("네트워크", "OSI·TCP/IP 계층 모델", "네트워크", "network", "tcp/ip"),
                    new Alias("디자인 패턴", "전략 패턴 (Strategy)", "디자인 패턴", "design pattern"),
                    new Alias(
                            "계층형 구조",
                            "계층형 구조 (Controller·Service·Mapper)",
                            "레이어드",
                            "layered",
                            "계층형"),
                    new Alias(
                            "MSA",
                            "모듈러 모놀리스 (Spring Modulith 애플리케이션 모듈)",
                            "msa",
                            "마이크로서비스",
                            "microservice"),
                    new Alias("WebSocket", "WebSocket 양방향 통신", "websocket", "웹소켓"),
                    new Alias(
                            "로깅·모니터링", "로깅 (SLF4J·Logback)", "로깅", "logging", "모니터링", "monitoring"),
                    new Alias("API 문서", "OpenAPI 문서화 (springdoc)", "swagger", "openapi", "api 문서"),
                    new Alias("GraphQL", "Spring for GraphQL 컨트롤러 (@QueryMapping)", "graphql"),
                    new Alias(
                            "빌드 도구",
                            "Gradle 의존성 구성 (implementation·testImplementation)",
                            "gradle",
                            "maven"),
                    new Alias("Vite", "Vite 환경 변수와 모드 (import.meta.env)", "vite", "webpack"),
                    new Alias("axios", "axios 인스턴스와 기본 설정 (axios.create)", "axios"),
                    new Alias("Lombok", "Lombok (@Getter·@Data·생성자 애너테이션)", "lombok"));

    /** 공고 말이지만 아직 공개 카드가 없는 기술 (TR-1 AC4). keyword는 화면에 보이는 이름이다. */
    record Uncovered(String keyword, List<String> words) {
        Uncovered(String keyword, String... words) {
            this(keyword, List.of(words));
        }
    }

    static final int MAX_UNCOVERED = 10;

    /**
     * 카드가 없는 기술 사전 (TR-1 AC4). 준비도 계산에는 넣지 않고 "아직 다루지 않는 기술"로 따로 보인다. 공개 카드 이름에 이 말이 들어가면 카드가 생긴
     * 것이므로 주지 않는다 (그때 {@link #ALIASES}에 줄을 더한다).
     */
    static final List<Uncovered> UNCOVERED =
            List.of(
                    new Uncovered("Kubernetes", "kubernetes", "k8s", "쿠버네티스"),
                    new Uncovered("Elasticsearch", "elasticsearch", "엘라스틱서치"),
                    new Uncovered("MongoDB", "mongodb", "몽고db"),
                    new Uncovered("RabbitMQ", "rabbitmq"),
                    new Uncovered("Terraform", "terraform"),
                    new Uncovered("Jenkins", "jenkins", "젠킨스"),
                    new Uncovered("Python", "python", "파이썬"),
                    new Uncovered("Django", "django"),
                    new Uncovered("FastAPI", "fastapi"),
                    new Uncovered("Node.js", "node.js", "nodejs"),
                    new Uncovered("NestJS", "nestjs"),
                    new Uncovered("Kotlin", "kotlin", "코틀린"),
                    new Uncovered("Go", "golang"),
                    new Uncovered("Next.js", "next.js", "nextjs"),
                    new Uncovered("Flutter", "flutter", "플러터"),
                    new Uncovered("Swift", "swift"),
                    new Uncovered("Android", "android", "안드로이드"),
                    new Uncovered("Spark", "spark"),
                    new Uncovered("Airflow", "airflow"),
                    new Uncovered("Hadoop", "hadoop", "하둡"),
                    new Uncovered("PostgreSQL", "postgresql", "postgres"));

    private PostingKeywords() {}

    /**
     * 공고에 나왔지만 공개 카드로 잇지 못한 기술 이름 (TR-1 AC4). 별칭의 대표 카드가 공개되지 않은 것과 {@link #UNCOVERED} 사전에서 찾고,
     * {@link #extract}가 카드로 잡은 말은 빼고, 공고에 처음 나온 순서로 최대 {@link #MAX_UNCOVERED}개를 준다.
     */
    static List<String> uncovered(String postingText, Map<String, Long> published) {
        if (postingText == null || postingText.isBlank()) {
            return List.of();
        }
        String text = postingText.toLowerCase(Locale.ROOT);
        java.util.Set<String> covered = new java.util.HashSet<>();
        for (Match m : extract(postingText, published)) {
            covered.add(m.keyword().toLowerCase(Locale.ROOT));
        }
        String cardNames = String.join("\n", published.keySet()).toLowerCase(Locale.ROOT);
        Map<String, Integer> found = new LinkedHashMap<>();
        for (Alias alias : ALIASES) {
            if (published.containsKey(alias.cardName())) {
                continue;
            }
            int position = firstPosition(blank(text, alias.blockers()), alias.words());
            if (position >= 0) {
                found.merge(alias.keyword(), position, Math::min);
            }
        }
        for (Uncovered term : UNCOVERED) {
            if (firstPosition(cardNames, term.words()) >= 0) {
                continue;
            }
            int position = firstPosition(text, term.words());
            if (position >= 0) {
                found.merge(term.keyword(), position, Math::min);
            }
        }
        return found.entrySet().stream()
                .filter(e -> !covered.contains(e.getKey().toLowerCase(Locale.ROOT)))
                .sorted(
                        Map.Entry.<String, Integer>comparingByValue()
                                .thenComparing(Map.Entry.comparingByKey()))
                .limit(MAX_UNCOVERED)
                .map(Map.Entry::getKey)
                .toList();
    }

    /**
     * 공고 본문에서 카드 키워드를 뽑는다.
     *
     * @param postingText 공고 본문 (null·빈 값이면 빈 목록)
     * @param published 공개 카드 이름 → id
     */
    static List<Match> extract(String postingText, Map<String, Long> published) {
        if (postingText == null || postingText.isBlank() || published.isEmpty()) {
            return List.of();
        }
        String text = postingText.toLowerCase(Locale.ROOT);
        Map<Long, Match> byConcept = new LinkedHashMap<>();
        for (Alias alias : ALIASES) {
            Long id = published.get(alias.cardName());
            if (id == null) {
                continue;
            }
            String searched = blank(text, alias.blockers());
            int position = firstPosition(searched, alias.words());
            if (position >= 0) {
                keep(byConcept, new Match(alias.keyword(), id, alias.cardName(), position));
            }
        }
        for (Map.Entry<String, Long> card : published.entrySet()) {
            Match first = null;
            for (String term : nameTerms(card.getKey())) {
                int position = firstPosition(text, List.of(term));
                if (position >= 0 && (first == null || position < first.position())) {
                    first = new Match(term, card.getValue(), card.getKey(), position);
                }
            }
            if (first != null) {
                keep(byConcept, first);
            }
        }
        return byConcept.values().stream()
                .sorted(Comparator.comparingInt(Match::position).thenComparing(Match::keyword))
                .limit(MAX_KEYWORDS)
                .toList();
    }

    /** 카드 이름에서 찾을 말: 괄호 앞 이름, 괄호 안이 ·나 ,나 /로 나열한 것이 아니면 괄호 안 말. 한 글자는 뺀다. */
    static List<String> nameTerms(String name) {
        List<String> terms = new ArrayList<>();
        int open = name.indexOf(" (");
        if (open > 0 && name.endsWith(")")) {
            add(terms, name.substring(0, open));
            String inner = name.substring(open + 2, name.length() - 1);
            if (!inner.contains("·") && !inner.contains(",") && !inner.contains("/")) {
                add(terms, inner);
            }
        } else {
            add(terms, name);
        }
        return terms;
    }

    private static void add(List<String> terms, String term) {
        String t = term.strip();
        if (t.length() >= 2) {
            terms.add(t);
        }
    }

    private static void keep(Map<Long, Match> byConcept, Match match) {
        Match old = byConcept.get(match.conceptId());
        if (old == null || match.position() < old.position()) {
            byConcept.put(match.conceptId(), match);
        }
    }

    /** blockers 말을 같은 길이의 공백으로 바꾼다 (위치는 그대로). */
    private static String blank(String text, List<String> blockers) {
        String result = text;
        for (String blocker : blockers) {
            result = result.replace(blocker, " ".repeat(blocker.length()));
        }
        return result;
    }

    /** words 중 하나가 처음 나온 위치. 없으면 -1. */
    static int firstPosition(String lowerText, List<String> words) {
        int best = -1;
        for (String word : words) {
            String w = word.toLowerCase(Locale.ROOT);
            boolean ascii = isAscii(w);
            int from = 0;
            while (true) {
                int at = lowerText.indexOf(w, from);
                if (at < 0) {
                    break;
                }
                if (!ascii || bounded(lowerText, at, at + w.length())) {
                    if (best < 0 || at < best) {
                        best = at;
                    }
                    break;
                }
                from = at + 1;
            }
        }
        return best;
    }

    private static boolean bounded(String text, int start, int end) {
        return (start == 0 || !isWordChar(text.charAt(start - 1)))
                && (end >= text.length() || !isWordChar(text.charAt(end)));
    }

    private static boolean isWordChar(char c) {
        return (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9');
    }

    private static boolean isAscii(String s) {
        return s.chars().allMatch(c -> c < 128);
    }
}
