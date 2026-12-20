-- 생성 파일, 직접 고치지 말 것.
-- 원본은 data/seed/tracks.json(트랙 이름·설명·카드 이름 순서)이고 `node scripts/seed-build.mjs`로 다시 만든다 (UX-7 AC74).
-- CI가 `seed-build.mjs --check`로 원본과 같은지 확인한다.
-- 이름순으로 R__seed_concepts.sql 뒤에 실행된다 (카드가 먼저 있어야 이름으로 연결한다).
-- 트랙 카드는 모두 지운 뒤 다시 넣고, 트랙은 key 기준 upsert, 파일에 없는 트랙은 지운다.

DELETE FROM concept_track_items;

INSERT INTO concept_tracks (track_key, name, description, sort_order)
VALUES
('web-basics', '웹 기본 (처음 시작)', '주소창에 주소를 넣으면 무슨 일이 일어나는지부터 HTTP·REST·쿠키·CORS까지, 웹 개발을 시작할 때 먼저 알아 두면 좋은 카드를 쉬운 순서로 모았어요.', 1),
('spring-backend', 'Spring 백엔드 입문', '빈과 의존성 주입에서 시작해 컨트롤러·서비스·매퍼로 API 하나를 끝까지 만드는 데 필요한 카드를 순서대로 읽어요.', 2),
('vue-frontend', 'Vue 프론트엔드 입문', '반응성과 템플릿 문법부터 컴포넌트 사이 데이터 주고받기, 라우터와 Pinia까지 Vue 화면 하나를 만드는 순서로 모았어요.', 3),
('db-sql', 'DB·SQL 기초', '테이블을 잇는 키와 관계부터 JOIN·집계·인덱스·트랜잭션까지, 내 프로젝트의 테이블과 쿼리를 설명할 수 있게 돕는 카드예요.', 4),
('cs-basics', 'CS 기초 (자료구조·운영체제)', '배열·스택·해시 테이블 같은 자료구조와 시간 복잡도, 스레드와 동기화까지 코딩 테스트와 면접에서 자주 만나는 기초를 다져요.', 5),
('interview-core', '면접 대비 핵심', '백엔드 주니어 면접에서 자주 묻는 객체지향·스프링·DB·보안 주제를 골랐어요. 내 프로젝트 코드와 엮어 설명해 보세요.', 6)
AS seed
ON DUPLICATE KEY UPDATE
    name        = seed.name,
    description = seed.description,
    sort_order  = seed.sort_order;

DELETE FROM concept_tracks WHERE track_key NOT IN ('web-basics', 'spring-backend', 'vue-frontend', 'db-sql', 'cs-basics', 'interview-core');

INSERT INTO concept_track_items (track_key, position, concept_id)
SELECT l.track_key, l.position, c.id
FROM (
    SELECT 'web-basics' AS track_key, 1 AS position, 'URI 구조 (스킴·호스트·경로·쿼리)' AS name
    UNION ALL SELECT 'web-basics', 2, 'DNS 이름 해석'
    UNION ALL SELECT 'web-basics', 3, 'TCP와 UDP'
    UNION ALL SELECT 'web-basics', 4, 'HTTP 메시지 구조 (요청 줄·헤더·본문)'
    UNION ALL SELECT 'web-basics', 5, 'HTTP 상태 코드 (2xx·4xx·5xx)'
    UNION ALL SELECT 'web-basics', 6, 'REST API와 HTTP 메서드'
    UNION ALL SELECT 'web-basics', 7, 'JSON.parse와 JSON.stringify'
    UNION ALL SELECT 'web-basics', 8, '쿠키와 세션'
    UNION ALL SELECT 'web-basics', 9, '브라우저 렌더링 과정'
    UNION ALL SELECT 'web-basics', 10, 'CORS'
    UNION ALL SELECT 'spring-backend', 1, 'IoC 컨테이너와 빈'
    UNION ALL SELECT 'spring-backend', 2, '컴포넌트 스캔과 스테레오타입'
    UNION ALL SELECT 'spring-backend', 3, '의존성 주입 (DI)'
    UNION ALL SELECT 'spring-backend', 4, '@RestController와 요청 매핑'
    UNION ALL SELECT 'spring-backend', 5, '요청 파라미터 바인딩 (@PathVariable·@RequestParam·@RequestBody)'
    UNION ALL SELECT 'spring-backend', 6, 'ResponseEntity와 HTTP 상태 코드'
    UNION ALL SELECT 'spring-backend', 7, '계층형 구조 (Controller·Service·Mapper)'
    UNION ALL SELECT 'spring-backend', 8, 'MyBatis 스프링 부트 설정'
    UNION ALL SELECT 'spring-backend', 9, 'Mapper 인터페이스와 XML 매퍼'
    UNION ALL SELECT 'spring-backend', 10, 'Bean Validation (@Valid)'
    UNION ALL SELECT 'spring-backend', 11, '전역 예외 처리 (@RestControllerAdvice)'
    UNION ALL SELECT 'spring-backend', 12, '@Transactional 선언적 트랜잭션'
    UNION ALL SELECT 'vue-frontend', 1, 'ES 모듈 (import·export)'
    UNION ALL SELECT 'vue-frontend', 2, '반응성 (ref·reactive)'
    UNION ALL SELECT 'vue-frontend', 3, 'v-if·v-for와 key'
    UNION ALL SELECT 'vue-frontend', 4, '이벤트 처리와 수식어 (@submit.prevent)'
    UNION ALL SELECT 'vue-frontend', 5, 'props와 emit'
    UNION ALL SELECT 'vue-frontend', 6, 'v-model과 defineModel'
    UNION ALL SELECT 'vue-frontend', 7, 'computed와 watch'
    UNION ALL SELECT 'vue-frontend', 8, '생명주기 훅 (onMounted·onUnmounted)'
    UNION ALL SELECT 'vue-frontend', 9, '라우트와 동적 매칭 (Vue Router)'
    UNION ALL SELECT 'vue-frontend', 10, 'RouterLink와 이름 있는 라우트'
    UNION ALL SELECT 'vue-frontend', 11, 'Pinia 스토어'
    UNION ALL SELECT 'vue-frontend', 12, '컴포저블'
    UNION ALL SELECT 'db-sql', 1, '기본 키와 외래 키'
    UNION ALL SELECT 'db-sql', 2, '제약 조건 (NOT NULL·DEFAULT·CHECK)'
    UNION ALL SELECT 'db-sql', 3, 'ERD와 관계 (1:1·1:N·N:M)'
    UNION ALL SELECT 'db-sql', 4, 'JOIN (INNER·LEFT)'
    UNION ALL SELECT 'db-sql', 5, 'GROUP BY와 집계 함수'
    UNION ALL SELECT 'db-sql', 6, '서브쿼리 (IN·EXISTS·스칼라)'
    UNION ALL SELECT 'db-sql', 7, '정규화 (1NF·2NF·3NF)와 반정규화'
    UNION ALL SELECT 'db-sql', 8, '인덱스와 복합 인덱스'
    UNION ALL SELECT 'db-sql', 9, 'EXPLAIN 실행 계획'
    UNION ALL SELECT 'db-sql', 10, '트랜잭션 기본 (START TRANSACTION·COMMIT·ROLLBACK)'
    UNION ALL SELECT 'db-sql', 11, '중복 키 처리 (UNIQUE·ON DUPLICATE KEY UPDATE)'
    UNION ALL SELECT 'db-sql', 12, '트랜잭션 격리 수준 (InnoDB)'
    UNION ALL SELECT 'cs-basics', 1, '배열과 리스트 (ArrayList·LinkedList)'
    UNION ALL SELECT 'cs-basics', 2, '시간 복잡도 (Big-O)'
    UNION ALL SELECT 'cs-basics', 3, '스택과 큐'
    UNION ALL SELECT 'cs-basics', 4, '재귀'
    UNION ALL SELECT 'cs-basics', 5, '이분 탐색'
    UNION ALL SELECT 'cs-basics', 6, '정렬 알고리즘 (버블·삽입·병합·퀵)'
    UNION ALL SELECT 'cs-basics', 7, '해시 테이블과 equals·hashCode'
    UNION ALL SELECT 'cs-basics', 8, '트리 (이진 트리·이진 탐색 트리)'
    UNION ALL SELECT 'cs-basics', 9, '프로세스와 스레드'
    UNION ALL SELECT 'cs-basics', 10, '경쟁 상태와 동기화'
    UNION ALL SELECT 'cs-basics', 11, '교착 상태 (데드락)'
    UNION ALL SELECT 'interview-core', 1, '인터페이스와 다형성'
    UNION ALL SELECT 'interview-core', 2, '객체지향 4대 특성 (캡슐화·상속·추상화·다형성)'
    UNION ALL SELECT 'interview-core', 3, '프로세스와 스레드'
    UNION ALL SELECT 'interview-core', 4, '의존성 주입 (DI)'
    UNION ALL SELECT 'interview-core', 5, 'AOP (관점 지향 프로그래밍)'
    UNION ALL SELECT 'interview-core', 6, '인증과 인가'
    UNION ALL SELECT 'interview-core', 7, 'JWT 기반 인증'
    UNION ALL SELECT 'interview-core', 8, '인덱스와 복합 인덱스'
    UNION ALL SELECT 'interview-core', 9, '@Transactional 선언적 트랜잭션'
    UNION ALL SELECT 'interview-core', 10, '트랜잭션 격리 수준 (InnoDB)'
    UNION ALL SELECT 'interview-core', 11, 'N+1 쿼리 문제'
    UNION ALL SELECT 'interview-core', 12, 'HTTPS와 TLS 핸드셰이크'
) l
JOIN concepts c ON c.name = l.name AND c.source = 'SEED';
