-- 생성 파일, 직접 고치지 말 것.
-- 원본은 시드 카드 frontmatter `prereq:`(쉼표로 나눈 카드 이름)이고 `node scripts/seed-build.mjs`로 다시 만든다 (WP-7 AC12, G9).
-- CI가 `seed-build.mjs --check`로 원본과 같은지 확인한다.
-- 이름순으로 R__seed_concepts.sql 뒤에 실행된다 (카드가 먼저 있어야 이름으로 연결한다).
-- 시드 카드(source=SEED)의 선수 연결은 지운 뒤 이름으로 다시 넣는다.

DELETE cp FROM concept_prerequisites cp JOIN concepts c ON c.id = cp.concept_id WHERE c.source = 'SEED';

INSERT INTO concept_prerequisites (concept_id, prereq_id)
SELECT c.id, p.id
FROM (
    SELECT '컬렉션 프레임워크 (List·Set·Map)' AS name, '제네릭' AS prereq
    UNION ALL SELECT 'CompletableFuture (비동기 조합)', '람다와 함수형 인터페이스'
    UNION ALL SELECT 'CompletableFuture (비동기 조합)', '프로세스와 스레드'
    UNION ALL SELECT '애너테이션 만들기 (@Retention·@Target)', 'enum 활용'
    UNION ALL SELECT '예외 처리와 커스텀 예외', '인터페이스와 다형성'
    UNION ALL SELECT '제네릭', '인터페이스와 다형성'
    UNION ALL SELECT '컬렉션과 불변 컬렉션 (List·Set·Map)', '컬렉션 프레임워크 (List·Set·Map)'
    UNION ALL SELECT '인터페이스와 다형성', '접근 제어자 (public·protected·private)'
    UNION ALL SELECT '람다와 함수형 인터페이스', '인터페이스와 다형성'
    UNION ALL SELECT 'Optional', '람다와 함수형 인터페이스'
    UNION ALL SELECT '패턴 매칭 switch와 record 패턴 (Java 21)', 'switch 식과 instanceof 패턴 매칭'
    UNION ALL SELECT '패턴 매칭 switch와 record 패턴 (Java 21)', 'record'
    UNION ALL SELECT '패턴 매칭 switch와 record 패턴 (Java 21)', 'sealed 클래스와 인터페이스'
    UNION ALL SELECT 'record', '접근 제어자 (public·protected·private)'
    UNION ALL SELECT 'sealed 클래스와 인터페이스', '인터페이스와 다형성'
    UNION ALL SELECT '스트림 API', '람다와 함수형 인터페이스'
    UNION ALL SELECT '스트림 API', '컬렉션 프레임워크 (List·Set·Map)'
    UNION ALL SELECT 'switch 식과 instanceof 패턴 매칭', 'enum 활용'
    UNION ALL SELECT '텍스트 블록과 var', 'String과 StringBuilder'
    UNION ALL SELECT 'try-with-resources', '예외 처리와 커스텀 예외'
    UNION ALL SELECT '가상 스레드 (Java 21)', '프로세스와 스레드'
    UNION ALL SELECT 'async/await와 Promise', '예외 처리 (try·catch·throw)'
    UNION ALL SELECT '쿠키와 세션', 'HTTP 메시지 구조 (요청 줄·헤더·본문)'
    UNION ALL SELECT 'Fetch API', 'async/await와 Promise'
    UNION ALL SELECT 'Fetch API', 'JSON.parse와 JSON.stringify'
    UNION ALL SELECT 'XSS (교차 사이트 스크립팅) 방어', '쿠키와 세션'
    UNION ALL SELECT '문자 집합과 콜레이션 (utf8mb4)', '문자 인코딩 (유니코드·UTF-8)'
    UNION ALL SELECT '제약 조건 (NOT NULL·DEFAULT·CHECK)', '기본 키와 외래 키'
    UNION ALL SELECT 'EXPLAIN 실행 계획', '인덱스와 복합 인덱스'
    UNION ALL SELECT 'GROUP BY와 집계 함수', 'JOIN (INNER·LEFT)'
    UNION ALL SELECT '인덱스와 복합 인덱스', '기본 키와 외래 키'
    UNION ALL SELECT '트랜잭션 격리 수준 (InnoDB)', '트랜잭션 기본 (START TRANSACTION·COMMIT·ROLLBACK)'
    UNION ALL SELECT 'JOIN (INNER·LEFT)', '기본 키와 외래 키'
    UNION ALL SELECT '잠금 읽기 (SELECT … FOR UPDATE)', '트랜잭션 격리 수준 (InnoDB)'
    UNION ALL SELECT '서브쿼리 (IN·EXISTS·스칼라)', 'JOIN (INNER·LEFT)'
    UNION ALL SELECT '중복 키 처리 (UNIQUE·ON DUPLICATE KEY UPDATE)', '기본 키와 외래 키'
    UNION ALL SELECT '배열 메서드 (map·filter·reduce)', 'this와 화살표 함수'
    UNION ALL SELECT 'JavaScript 클래스 문법', 'this와 화살표 함수'
    UNION ALL SELECT '이벤트 루프와 마이크로태스크', 'async/await와 Promise'
    UNION ALL SELECT 'Map과 Set', '동등 비교 (==·===)와 truthy·falsy'
    UNION ALL SELECT '옵셔널 체이닝과 널 병합 (?.·??)', '동등 비교 (==·===)와 truthy·falsy'
    UNION ALL SELECT 'Web Storage (localStorage·sessionStorage)', 'JSON.parse와 JSON.stringify'
    UNION ALL SELECT '브라우저 렌더링 과정', 'HTTP 메시지 구조 (요청 줄·헤더·본문)'
    UNION ALL SELECT 'DNS 이름 해석', 'URI 구조 (스킴·호스트·경로·쿼리)'
    UNION ALL SELECT '해시 테이블과 equals·hashCode', '컬렉션 프레임워크 (List·Set·Map)'
    UNION ALL SELECT 'HTTP 캐싱 (Cache-Control·ETag)', 'HTTP 메시지 구조 (요청 줄·헤더·본문)'
    UNION ALL SELECT 'HTTP 캐싱 (Cache-Control·ETag)', 'HTTP 상태 코드 (2xx·4xx·5xx)'
    UNION ALL SELECT '경쟁 상태와 동기화', '프로세스와 스레드'
) l
JOIN concepts c ON c.name = l.name AND c.source = 'SEED'
JOIN concepts p ON p.name = l.prereq;
