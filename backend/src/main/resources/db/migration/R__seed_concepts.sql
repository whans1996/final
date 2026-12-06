-- 생성 파일, 직접 고치지 말 것.
-- 원본은 data/seed/concepts/<category>/<slug>.md 카드 파일이고 `node scripts/seed-build.mjs`로 다시 만든다.
-- CI가 `seed-build.mjs --check`로 원본과 같은지 확인하고, `seed-check.mjs`가 형식·예제를 검사한다 (K-3a).
--
-- 시드 개념 카드 (DS-05, WBS 2.5). 반복 마이그레이션이라 내용이 바뀌면 다시 적용된다.
--
-- 출처 규칙 (docs/산출물/09-데이터셋.md DS-01 카드 작성 규칙)
--   - 근거는 DS-01(split content) 공식 문서만 쓴다. 평가(eval) 저장소 코드는 쓰지 않는다.
--   - 본문은 팀이 직접 쓴다. 원문 번역·각색 금지. Oracle·Swagger·MDN은 링크만 건다.
--   - 예제 코드는 개념에 맞게 새로 쓴다. reference_url은 대표 출처 1개.
-- 주의
--   - name(UNIQUE) 기준 upsert라 id는 유지된다(찜·리뷰 FK 보존). 대신 카드 파일을 고치면
--     관리자(F-13)가 화면에서 수정한 시드 카드 내용이 카드 파일 내용으로 덮어써진다.
--   - status는 검수 전 초안(DRAFT)일 때만 파일 값으로 바꾼다(F-13 AC12). 새 카드와 AI가 먼저 초안으로
--     만든 이름은 파일의 PUBLISHED가 되고, 관리자가 정한 PUBLISHED·HIDDEN은 유지한다.
--     시드 카드를 내리려면 관리자 화면에서 숨긴다. (status 줄은 source보다 먼저 둔다: 기존 값을 본다)
--   - 카드 이름을 바꾸면 새 카드가 생긴다. 이름은 바꾸지 말고 필요하면 새 카드를 추가한다.
--   - 작은따옴표와 역슬래시는 생성기가 이스케이프한다 (MySQL 기본 모드에서 역슬래시는 이스케이프 문자).

INSERT INTO concepts (name, category, difficulty, summary, summary_beginner, summary_junior, summary_senior,
                      body, body_beginner, body_junior, body_senior, example_code, status, source, reference_url) VALUES

-- ───────────── java ─────────────

-- data/seed/concepts/java/access-modifiers.md
('접근 제어자 (public·protected·private)', 'java', 'BEGINNER',
 '접근 제어자는 클래스와 그 멤버의 이름을 코드의 어느 위치에서 쓸 수 있는지 정한다. 범위가 넓은 순서로 `public`, `protected`, 아무것도 안 붙인 package 접근, `private`이 있고, 상태는 감추고 꼭 필요한 동작만 여는 데 쓴다.',
 '접근 제어자는 클래스 안의 값과 기능에 다는 "출입 허용 범위" 표시예요. 누구나 쓰게 할지(public), 같은 묶음 안에서만 쓰게 할지(표시 없음), 그 클래스 안에서만 쓰게 할지(private)를 정해요.', '필드는 `private`으로 시작하고, 바깥에 필요한 동작만 `public` 메서드로 연다. 같은 패키지에서만 쓰는 도우미는 제어자를 생략하고, 하위 클래스가 바꿔 쓸 자리만 `protected`로 둔다. 다른 패키지 하위 클래스의 `protected` 접근은 자기 타입 객체를 통해서만 된다.', '접근 제어는 바깥에 약속하는 표면과 언제든 바꿀 수 있는 구현을 가르는 경계다. 넓게 열면 당장 쓰기 편하지만, 열어 둔 멤버를 쓰는 코드가 늘수록 그 멤버는 바꾸기 어려운 약속이 된다.',
 '## 핵심
- `private`: 그 멤버를 선언한 최상위 클래스의 중괄호 안에서만 쓸 수 있다. 같은 파일 안의 중첩 클래스도 여기에 들어간다.
- package 접근(제어자 생략): 같은 패키지에 있는 코드라면 어느 클래스든 쓸 수 있다.
- `protected`: package 접근 범위에 더해, 다른 패키지에 있는 하위 클래스도 쓸 수 있다. 단, 인스턴스 필드·메서드는 하위 클래스 자기 타입의 객체를 통해서만이다.
- `public`: 어느 패키지에서든 쓸 수 있다.
- 최상위 클래스에는 `public`을 붙이거나 생략하는 것만 허용된다. `private`·`protected`는 클래스 안의 멤버에만 붙는다.

## 주의
- 제어자를 깜빡 빼먹으면 `public`이 아니라 package 접근이 된다. 다른 패키지에서 쓰려는데 보이지 않는다면 이것부터 확인해 보자.
- 필드를 `public`으로 열면 누구나 값을 바꿀 수 있어 규칙을 지킬 곳이 사라진다. 바뀌지 않는 상수를 빼면 필드는 `private`으로 두는 편이 좋다.',
 '회원 정보를 보관하는 은행 금고를 떠올려 보세요. 창구(public)에서는 누구나 "이 비밀번호가 맞나요?"라고 물어볼 수 있어요. 하지만 금고 안의 진짜 비밀번호 기록(private)은 직원만 볼 수 있어요. 손님은 정해진 창구 업무로만 금고와 대화해요.

예제의 `Member` 클래스가 이렇게 되어 있어요. `passwordHash`는 `private`이라 클래스 밖에서는 읽지도 고치지도 못해요. 대신 `matches()`로 비밀번호가 맞는지만 물어볼 수 있고, 바꾸고 싶으면 `changePassword()`를 거쳐야 해요. 이 메서드는 지금 비밀번호부터 확인하니까, 아무나 비밀번호를 바꿀 수 없어요. 이렇게 데이터를 숨기고 정해진 메서드로만 다루게 하는 것을 캡슐화라고 해요.

제어자를 아무것도 안 붙인 `lastLoginIp`는 같은 패키지 안의 클래스끼리만 쓸 수 있어요. `protected`인 `badge()`는 `AdminMember`처럼 `Member`를 물려받은 클래스가 내용을 바꿔 쓸 수 있게 열어 둔 거예요.

## 용어
- **멤버**: 클래스 안에 선언한 필드, 메서드, 중첩 클래스를 함께 부르는 말이에요.
- **패키지**: 관련 있는 클래스를 묶어 두는 폴더 같은 단위예요.
- **하위 클래스**: `extends`로 다른 클래스를 물려받은 클래스예요. 예제의 `AdminMember`예요.
- **캡슐화**: 내부 데이터를 숨기고 정해진 메서드로만 다루게 하는 설계 방법이에요.
- **컴파일 오류**: 프로그램을 실행하기 전, 자바가 코드를 검사하다 멈추는 오류예요. 막힌 멤버를 쓰면 이 오류가 나요.

## 언제 보게 되나
- 요청·응답 객체나 도메인 클래스에서 `private` 필드와 `public` 메서드가 짝을 이룬 모습을 보게 돼요.
- 다른 패키지에서 메서드를 부르려는데 "보이지 않는다"는 컴파일 오류가 나면 접근 제어자를 확인해 보세요.', '## 예제로 보는 범위
- `MAX_NICKNAME`: `public static final` 상수라 어디서 읽어도 안전하다.
- `email`, `passwordHash`, `hash()`: `private`이라 `Member` 중괄호 밖에서는 이름조차 쓸 수 없다. `MemberDemo`에서 `m.passwordHash`를 쓰면 컴파일 오류다.
- `lastLoginIp`: 제어자가 없어 package 접근이다. 예제의 세 클래스는 모두 같은 패키지(이름 없는 패키지)에 있으므로 `MemberDemo`가 쓸 수 있다.
- `level`, `badge()`: `protected`라 하위 클래스 `AdminMember`가 생성자에서 `level`을 정하고 `badge()`를 재정의한다.

## 순서
1. 새 필드는 `private`으로 선언한다.
2. 바깥에서 필요한 동작만 메서드로 만든다. 같은 패키지에서만 필요하면 제어자를 생략하고, 다른 패키지에서도 필요하면 `public`을 붙인다.
3. 하위 클래스가 바꿔 쓸 지점이 분명할 때만 `protected`를 고른다.
- 좁게 시작하는 이유는 넓히기는 쉬워도 좁히기는 어렵기 때문이다. 이미 다른 코드가 쓰는 멤버를 좁히면 그 코드가 컴파일되지 않는다.

## 주의
- 재정의하는 메서드는 원래 메서드보다 접근 범위를 좁힐 수 없다. `protected` 메서드를 `private`으로 재정의하면 컴파일 오류다.
- 다른 패키지의 하위 클래스라도 부모 타입 변수로 받은 객체의 `protected` 멤버에는 접근할 수 없다. `AdminMember`가 다른 패키지에 있다면, 그 안에서 `Member` 타입 매개변수 `other`로 받은 객체의 `other.level`은 막히고 `AdminMember` 타입 객체를 통해서만 쓸 수 있다.
- 접근 범위와 이름이 보이는 범위(scope)는 다른 개념이다. 지역 변수에는 접근 제어자를 붙이지 않는다.', '## 경계 설계
접근 제어자는 "이 이름을 누가 써도 되는가"를 컴파일러가 강제하게 만드는 장치다. 그래서 공개 범위를 정하는 일은 곧 호환성 약속을 정하는 일이다. `public` 멤버는 다른 패키지의 코드가 언제든 의존할 수 있으므로 이름, 매개변수, 의미를 바꾸기 어렵다. `private` 멤버는 바꿔도 그 클래스만 다시 컴파일하면 된다. 예제의 `hash()`를 `private`으로 둔 것도 해시 방식을 나중에 바꿔도 바깥 코드가 영향을 받지 않게 하려는 선택이다.

## protected를 고를 때
`protected`는 이름과 달리 넓다. 같은 패키지 전체에 열리고, 다른 패키지에서는 상속 관계를 통해 열린다. 하위 클래스가 바꿔 쓸 지점을 열면 상속으로 확장할 수 있지만, 그 지점의 호출 순서와 의미까지 약속하게 된다. 확장 지점이 하나뿐이라면 상속 대신 인터페이스를 받는 구성을 검토하는 편이 변경에 덜 묶인다.

## 패키지와 모듈
package 접근은 "같은 팀이 함께 고치는 단위" 안에서만 쓰는 도우미를 숨기는 데 쓸 만하다. 패키지 구조를 도메인별로 나누면 이 경계가 도메인 경계와 맞아떨어진다. 모듈을 쓰는 프로젝트라면 한 단계가 더 있다. `public` 클래스라도 모듈이 그 패키지를 내보내지 않으면 다른 모듈에서는 쓸 수 없으므로, 라이브러리의 공개 API와 내부 구현 패키지를 모듈 단위로 가를 수 있다.',
 'class Member {
    public static final int MAX_NICKNAME = 20;           // 바뀌지 않는 상수만 public 필드로

    private final String email;                          // Member 중괄호 안에서만
    private String passwordHash;
    protected int level;                                 // 같은 패키지 + 다른 패키지의 하위 클래스
    String lastLoginIp;                                  // 제어자 없음: 같은 패키지만

    public Member(String email, String rawPassword) {
        this.email = email;
        this.passwordHash = hash(rawPassword);
    }

    public String email() { return email; }

    public boolean matches(String rawPassword) {         // 비밀번호는 비교만 허용
        return passwordHash.equals(hash(rawPassword));
    }

    public void changePassword(String oldPassword, String newPassword) {
        if (!matches(oldPassword)) {
            throw new IllegalArgumentException("현재 비밀번호가 다릅니다");
        }
        passwordHash = hash(newPassword);
    }

    private static String hash(String raw) {             // 내부 구현: 바깥에 감춘다
        return Integer.toHexString(raw.hashCode());       // 예시용. 실제 비밀번호 저장에는 쓰지 않는다
    }

    protected String badge() { return "Lv." + level; }   // 하위 클래스가 바꿔 쓸 자리
}

class AdminMember extends Member {
    AdminMember(String email, String rawPassword) {
        super(email, rawPassword);
        level = 99;
    }

    @Override
    protected String badge() { return "관리자 " + super.badge(); }
}

class MemberDemo {
    public static void main(String[] args) {
        Member m = new Member("minji@vibe.note", "pw1234");
        System.out.println(m.matches("pw1234"));         // true
        m.lastLoginIp = "127.0.0.1";                     // 같은 패키지라 접근 가능
        System.out.println(new AdminMember("root@vibe.note", "x").badge()); // 관리자 Lv.99
        // m.passwordHash = "...";                       // 컴파일 오류: private
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/javase/specs/jls/se21/html/jls-6.html'),

-- data/seed/concepts/java/collection-framework.md
('컬렉션 프레임워크 (List·Set·Map)', 'java', 'BEGINNER',
 '컬렉션 프레임워크는 객체 여러 개를 담고 꺼내는 방식을 인터페이스(`List`·`Set`·`Queue`·`Map` 등)로 정하고, 그 인터페이스마다 바꿔 끼울 수 있는 구현 클래스를 함께 제공하는 JDK 라이브러리다.',
 '컬렉션은 값을 여러 개 담는 정리함 세트예요. 순서대로 줄 세우는 List, 같은 것은 한 번만 넣는 Set, 이름표로 찾는 Map, 앞뒤로 넣고 빼는 Deque가 있어요.', '변수는 `List`·`Set`·`Map`·`Deque` 인터페이스로 선언하고, 생성할 때만 `ArrayList`·`LinkedHashSet`·`HashMap`·`ArrayDeque` 같은 구현을 고른다. 정렬된 키가 필요하면 같은 `Map` 자리에 `TreeMap`을 넣는다. 돌면서 지울 때는 `removeIf`를 쓴다.', '컬렉션 프레임워크는 "무엇을 하는가"(인터페이스)와 "어떻게 저장하는가"(구현)를 나눠 알고리즘을 한 번만 쓰게 했다. 대신 성능 특성과 원소 비교 규칙은 타입이 아니라 구현 선택에 달려 있으므로, 접근 패턴을 보고 구현을 고르는 일은 사용하는 쪽의 몫이다.',
 '## 핵심
- `List`는 순서와 위치(인덱스)가 있고 중복을 허용한다. `Set`은 같은 원소를 한 번만 담는다. `Queue`·`Deque`는 앞이나 뒤에서 넣고 빼는 데 맞춰져 있다. 이 넷은 `Collection` 인터페이스 아래에 있다.
- `Map`은 키 하나에 값 하나를 짝지어 담는다. `Collection`을 상속하지 않지만 `keySet()`·`values()`·`entrySet()`으로 키와 값을 컬렉션처럼 볼 수 있다.
- 구현 클래스 이름은 대체로 "저장 방식 + 인터페이스" 꼴이다. `ArrayList`는 배열로 만든 `List`, `TreeMap`은 트리로 만든 `Map`이다.
- `Collections`·`Arrays` 클래스에는 정렬, 뒤집기, 빈 컬렉션 만들기 같은 공용 도우미 메서드가 있다.

## 주의
- 변수와 매개변수는 `List<String>`처럼 인터페이스 타입으로 선언하는 편이 좋다. 구현을 바꿀 때 생성하는 한 줄만 고치면 된다.
- 기본 구현(`ArrayList`, `HashMap` 등)은 동기화되어 있지 않다. 여러 스레드가 함께 고친다면 `java.util.concurrent`의 동시성 컬렉션을 고른다.',
 '책상 서랍 정리함을 떠올려 보세요. 번호 순서대로 꽂는 파일철, 같은 스티커는 한 장만 넣는 스티커 통, 이름표가 붙은 칸막이 상자, 위아래로 쌓았다 꺼내는 쟁반이 있어요. 자바의 컬렉션도 이렇게 쓰임새가 다른 담는 도구를 미리 만들어 둔 것이에요. 직접 자료구조를 짜지 않고 골라 쓰면 돼요.

예제는 오늘 푼 퀴즈 기록을 여러 컬렉션에 담아 봐요.
- `solved`(List): 푼 순서대로 개념 이름을 적어요. "트랜잭션"이 두 번 나와도 둘 다 남아요.
- `distinct`(Set): 같은 이름은 한 번만 남겨요.
- `wrong`(Map): "트랜잭션 → 2"처럼 개념 이름표로 틀린 횟수를 찾아요.
- `recent`(Deque): 최근 본 개념을 앞에 넣고, 세 개가 넘으면 가장 오래된 것을 뒤에서 빼요.

## 용어
- **인터페이스**: `List`처럼 "무엇을 할 수 있는지"만 정해 둔 약속이에요.
- **구현 클래스**: `ArrayList`처럼 그 약속을 실제 코드로 지키는 클래스예요.
- **인덱스**: List에서 몇 번째 칸인지 나타내는 번호예요. 0부터 세요.
- **키와 값**: Map에서 찾을 때 쓰는 이름표가 키, 그 이름표에 붙은 내용이 값이에요.
- **제네릭 `<String>`**: 컬렉션에 어떤 타입의 값을 담을지 꺾쇠 안에 적는 표시예요.

## 언제 보게 되나
- 조회 결과 목록을 `List`로 돌려주거나, 이름별 개수를 `Map`에 모으는 코드에서 만나요.
- 중복을 없애려고 `List`를 `Set`에 옮겨 담는 코드도 볼 수 있어요.', '## 인터페이스와 구현 고르기
- `List`: 끝에 붙이고 인덱스로 읽는 일이 많으면 `ArrayList`를 고른다.
- `Set`: 순서가 상관없으면 `HashSet`, 넣은 순서를 지키려면 `LinkedHashSet`, 정렬 순서가 필요하면 `TreeSet`을 고른다. 예제의 `distinct`가 `[트랜잭션, 인덱스]`로 나오는 것은 `LinkedHashSet`이기 때문이다.
- `Map`: 같은 기준으로 `HashMap`·`LinkedHashMap`·`TreeMap` 중에서 고른다. 예제는 `new TreeMap<>(wrong)`으로 같은 내용을 키 정렬 순서로 다시 담는다.
- `Deque`: 스택과 큐 둘 다 필요하면 `ArrayDeque`를 쓴다. `addFirst`·`removeLast`처럼 양쪽 끝을 다룬다.

## 순서
1. 변수 타입을 인터페이스로 정한다 (`Map<String, Integer> wrong`).
2. 생성할 때만 구현 클래스를 적는다 (`new HashMap<>()`).
3. 다른 구현이 필요해지면 생성 부분만 바꾼다. 나머지 코드는 인터페이스 메서드만 부르므로 그대로 동작한다.

## 주의
- for-each로 도는 중에 같은 컬렉션의 `remove`를 부르면 반복자가 변경을 알아채고 `ConcurrentModificationException`을 던질 수 있다. 예제처럼 `removeIf`를 쓰거나 반복자의 `remove()`를 쓴다.
- `List.of(...)` 같은 수정 불가 컬렉션에 `add`를 부르면 `UnsupportedOperationException`이 난다. 고쳐야 하면 `new ArrayList<>(원본)`으로 복사한다 (java/immutable-collections 카드).
- 일부 구현은 `null`을 받지 않는다. `TreeMap`은 자연 순서로 비교할 때 `null` 키를 넣으면 예외를 던진다.', '## 인터페이스로 나눈 이유
프레임워크의 핵심 결정은 알고리즘이 구현이 아니라 인터페이스에 의존하게 만든 것이다. `Collections.sort`나 `removeIf`는 어떤 `List`든 같은 방식으로 다룬다. 그래서 새 자료구조를 만들어도 인터페이스만 지키면 기존 알고리즘을 공짜로 얻는다. 대가로 인터페이스 수를 적게 유지하려고, 쓰기 연산 일부를 "지원하지 않으면 예외를 던져도 되는" 선택적 연산으로 두었다. 받은 `List`를 고칠 수 있는지는 타입이 아니라 만든 쪽의 문서로 알아야 한다.

## 구현 선택은 접근 패턴으로
같은 `Map`이라도 `HashMap`은 평균 상수 시간 조회를, `TreeMap`은 로그 시간 조회와 범위 탐색을, `LinkedHashMap`은 순서 보존을 준다. 무엇이 자주 일어나는지(끝에 추가, 중간 삽입, 키 범위 조회, 순회)를 먼저 따지고 고르기를 권한다. 예를 들어 중간 삽입이 빠르다는 이유만으로 `LinkedList`를 고르면, 인덱스로 읽는 비용이 원소 수에 비례해 오히려 느려질 수 있다.

## 원소 비교 규칙
`HashSet`·`HashMap`은 원소의 `equals()`·`hashCode()`로, `TreeSet`·`TreeMap`은 `compareTo()`나 `Comparator`로 같은 원소인지 판단한다. 비교 결과가 0인데 `equals()`는 다르다고 하는 타입을 `TreeSet`에 넣으면 한쪽이 중복으로 사라진다. 정렬 컬렉션에 넣을 타입은 비교 규칙을 `equals()`와 맞춰 두는 편이 안전하다.

## 동시성 선택지
`Collections.synchronizedList` 같은 래퍼는 메서드 하나하나를 잠글 뿐이라, 순회처럼 여러 호출에 걸친 작업은 따로 잠가야 한다. 여러 스레드가 공유하는 자료라면 `ConcurrentHashMap`처럼 동시 접근을 전제로 설계된 구현부터 검토하기를 권한다.',
 'import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

class StudyLog {
    public static void main(String[] args) {
        // List: 순서대로, 중복 허용 - 오늘 푼 퀴즈의 개념 이름
        List<String> solved = new ArrayList<>();
        solved.add("트랜잭션");
        solved.add("인덱스");
        solved.add("트랜잭션");
        System.out.println(solved.get(0) + ", 총 " + solved.size()); // 트랜잭션, 총 3

        // Set: 중복 없이 - 넣은 순서를 지키는 구현
        Set<String> distinct = new LinkedHashSet<>(solved);
        System.out.println(distinct);                    // [트랜잭션, 인덱스]

        // Map: 키로 값 찾기 - 개념별 틀린 횟수
        Map<String, Integer> wrong = new HashMap<>();
        for (String name : solved) {
            wrong.put(name, wrong.getOrDefault(name, 0) + 1);
        }
        System.out.println(wrong.get("트랜잭션"));       // 2

        // 같은 Map 자리에 구현만 바꿔 끼우기: 키 정렬 순서
        Map<String, Integer> sorted = new TreeMap<>(wrong);
        System.out.println(sorted);                      // {인덱스=1, 트랜잭션=2}

        // Deque: 최근 본 개념 3개만 유지
        Deque<String> recent = new ArrayDeque<>();
        for (String name : List.of("record", "enum", "Optional", "스트림")) {
            recent.addFirst(name);
            if (recent.size() > 3) {
                recent.removeLast();
            }
        }
        System.out.println(recent);                      // [스트림, Optional, enum]

        // 돌면서 지우기: for-each 안의 remove 대신 removeIf
        solved.removeIf(name -> name.equals("인덱스"));
        System.out.println(solved);                      // [트랜잭션, 트랜잭션]
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/doc-files/coll-overview.html'),

-- data/seed/concepts/java/completable-future.md
('CompletableFuture (비동기 조합)', 'java', 'SENIOR',
 'CompletableFuture는 아직 끝나지 않은 작업의 결과 자리를 나타내는 객체로, 결과가 나오면 실행할 다음 단계를 미리 연결해 둘 수 있다. 서로 독립된 호출은 동시에 시작하고, 앞 결과가 필요한 호출은 이어 붙이며, 실패와 시간 초과도 단계로 처리한다.',
 'CompletableFuture는 음식점 주문 알림 앱 같아요. 주문을 넣어 두고 다른 일을 하다가, 음식이 나오면 "가져와서 식탁에 차려 줘" 같은 다음 일이 이어서 실행되도록 미리 걸어 둘 수 있어요.', '독립된 호출은 `supplyAsync(작업, executor)`로 함께 시작하고, 앞 결과가 필요한 호출은 `thenCompose`로 잇는다. `exceptionally`·`completeOnTimeout`으로 실패와 지연을 대체 값으로 바꾸고, `allOf(...).join()`으로 한 번 기다린 뒤 각 결과를 `join()`으로 꺼낸다.', 'CompletableFuture는 콜백 중첩 없이 비동기 단계를 그래프로 엮게 해 준다. 대신 각 단계가 어느 스레드에서 실행될지, 예외가 어떻게 감싸져 전달될지가 호출 방식과 executor 선택에 따라 달라지므로 그것까지 설계해야 한다.',
 '## 핵심
- 시작: `supplyAsync(값을 내는 작업, executor)`, `runAsync(값 없는 작업, executor)`.
- 잇기: `thenApply`는 결과를 바꾸고, `thenCompose`는 결과를 받아 또 다른 CompletableFuture를 만드는 호출을 잇고, `thenCombine`은 두 결과가 모두 나오면 합친다.
- 모으기: `allOf(...)`는 넘긴 작업이 모두 끝나면 완료된다. 값은 담지 않으므로 끝난 뒤 각 future에서 `join()`으로 꺼낸다.
- 실패와 시간: `exceptionally`로 대체 값을 정하고, `handle`은 성공 값과 예외를 함께 받는다. `orTimeout`·`completeOnTimeout`(Java 9+)으로 시간 제한을 건다.

## 주의
- executor를 넘기지 않은 async 메서드는 JVM 공용 `ForkJoinPool`에서 돈다. DB·HTTP처럼 기다리는 호출은 전용 스레드 풀을 넘기기를 권한다.
- 독립된 호출마다 곧바로 `join()`하면 하나씩 차례로 기다리게 되어 비동기 이점이 사라진다. 모두 시작한 뒤 마지막에 한 번 기다리는 편이 좋다.',
 '배달 앱으로 음식을 시켰다고 생각해 보세요. 주문을 넣은 뒤 화면 앞에서 멍하니 기다리지 않고 다른 일을 해요. 음식이 도착하면 앱이 알려 주고, 그때 미리 정해 둔 다음 일(상 차리기)을 하면 돼요. CompletableFuture도 오래 걸리는 일을 맡겨 두고 "끝나면 이걸 해 줘"를 연결해 두는 도구예요.

예제는 학습 대시보드 화면을 만들어요. 회원 정보, 오늘 복습할 개수, 퀴즈 정답률을 가져와야 하는데 하나하나 기다리면 시간이 다 더해져요.
- 회원 정보와 정답률은 서로 상관없으니 동시에 주문해요.
- 복습 개수는 회원 번호를 알아야 물어볼 수 있으니, 회원 정보가 오면 이어서 주문해요.
- 정답률 서버가 고장 나면 화면 전체가 멈추지 않도록 "-1(알 수 없음)"을 대신 써요.

## 용어
- **비동기**: 일을 맡겨 두고 끝날 때까지 멈춰 기다리지 않는 방식이에요.
- **완료**: 작업이 결과를 내고 끝난 상태예요. 실패해서 끝나면 "예외로 완료됐다"고 해요.
- **스레드 풀(executor)**: 작업을 실제로 실행해 줄 일꾼 스레드를 모아 둔 곳이에요. 예제의 `io`예요.
- **`join()`**: 결과가 나올 때까지 기다렸다가 꺼내는 메서드예요.
- **시간 제한**: 정한 시간 안에 결과가 안 오면 대신 쓸 값을 정해 두는 것이에요.

## 언제 보게 되나
- 한 화면에 필요한 데이터를 여러 서비스에서 동시에 가져와 합치는 코드에서 만나요.
- 외부 AI·HTTP 호출을 여러 개 보내고 모두 끝나기를 기다리는 코드에서도 볼 수 있어요.', '## 예제 흐름
1. `io`라는 고정 크기 스레드 풀을 만든다. 모든 async 호출에 이 풀을 넘겨 공용 풀과 분리한다.
2. `member`와 `accuracy`를 `supplyAsync`로 거의 동시에 시작한다.
3. `due`는 `member.thenCompose(m -> supplyAsync(() -> countDueReviews(m.id()), io))`다. 회원 결과가 나와야 시작하며, 안쪽이 돌려준 future를 한 겹으로 펴 준다. `thenApply`를 썼다면 `CompletableFuture<CompletableFuture<Integer>>`가 된다.
4. `accuracy`는 예외로 끝나므로 `exceptionally`가 -1.0을 돌려준다. `completeOnTimeout(-1.0, 1, SECONDS)`는 1초 안에 값이 없으면 같은 값으로 완료시킨다.
5. `allOf(member, due, accuracy).join()`으로 한 번 기다린다. 전체 시간은 각 작업 시간의 합이 아니라 가장 긴 경로(회원 200ms + 복습 300ms)에 가깝다.
6. 끝난 future에서 `join()`으로 값을 꺼내 `Dashboard`를 만든다.

## 예외가 전달되는 방식
- 앞 단계가 예외로 끝나면 뒤의 `thenApply`·`thenCompose`는 실행되지 않고, 그 예외를 원인으로 담은 `CompletionException`으로 완료된다. 그래서 `exceptionally`는 대체 값을 넣고 싶은 지점 바로 뒤에 둔다.
- `join()`은 실패를 `CompletionException`으로, `get()`은 `ExecutionException`으로 감싸 던진다. 실제 원인은 `getCause()`로 본다.

## 주의
- `allOf`에 넘긴 작업 중 하나라도 실패하면 `allOf` 결과도 실패한다. 실패를 허용할 작업은 `exceptionally`로 먼저 감싸 두는 편이 좋다.
- 직접 만든 스레드 풀은 다 쓰면 `shutdown()`으로 닫는다.', '## 실행 스레드는 호출 방식이 정한다
`thenApply`처럼 Async가 붙지 않은 단계는 정해진 스레드가 없다. 어느 스레드가 실행할지는 API 문서도 열어 두었다. 실제로는 앞 단계가 이미 끝났다면 단계를 등록한 스레드에서, 아직이라면 앞 단계를 완료시킨 스레드에서 실행되는 경우가 많다. 그래서 무거운 변환을 Async 없이 걸면 의도치 않게 요청 스레드나 I/O 풀 스레드를 붙잡을 수 있다. 오래 걸리는 단계는 `thenApplyAsync(fn, executor)`처럼 실행 위치를 명시하기를 권한다.

공용 `ForkJoinPool`은 JVM 전체가 함께 쓰는 풀이다. 블로킹 호출이 그 스레드를 오래 잡으면 병렬 스트림 같은 다른 사용처까지 느려진다. 공용 풀의 병렬도가 1 이하로 잡힌 환경이라면 작업마다 새 스레드를 만들어 실행한다는 점도 운영 환경 설정을 볼 때 염두에 둘 만하다.

## 취소와 시간 제한의 한계
`cancel(true)`는 future를 `CancellationException`으로 완료시킬 뿐, 이미 실행 중인 작업 스레드를 인터럽트하지 않는다. `orTimeout`도 마찬가지로 기다림을 끝낼 뿐 뒤에서 도는 호출을 멈추지 않는다. 외부 호출 자체를 끊어야 한다면 HTTP 클라이언트나 드라이버의 타임아웃을 함께 설정해야 한다.

## 넘겨줄 때의 방어
future를 다른 모듈에 돌려주면 받은 쪽이 `complete`를 불러 결과를 바꿔 버릴 수 있다. 읽기만 허용하려면 `minimalCompletionStage()`로 `CompletionStage`만 노출하거나 `copy()`로 넘기는 방법이 있다.

## 다른 선택지
요청마다 독립 호출이 몇 개뿐이고 Java 21을 쓴다면, 가상 스레드에서 블로킹 코드를 그대로 쓰는 편이 읽기 쉬울 수 있다 (java/virtual-thread 카드). 단계 그래프가 복잡하고 부분 실패·대체 값 정책이 많을수록 CompletableFuture의 조합 API가 이점을 가진다.',
 'import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class StudyDashboard {

    record Member(long id, String nickname) { }
    record Dashboard(String nickname, int dueReviews, double accuracy) { }

    static Member loadMember(long id) { pause(200); return new Member(id, "민지"); }
    static int countDueReviews(long memberId) { pause(300); return 4; }
    static double quizAccuracy(long memberId) {
        pause(100);
        throw new IllegalStateException("통계 서버 응답 없음");
    }

    static void pause(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    public static void main(String[] args) {
        ExecutorService io = Executors.newFixedThreadPool(4);    // 기다리는 호출 전용 풀
        try {
            CompletableFuture<Member> member =
                    CompletableFuture.supplyAsync(() -> loadMember(7L), io);
            // 회원을 읽은 뒤에만 부를 수 있는 호출은 thenCompose로 잇는다
            CompletableFuture<Integer> due = member.thenCompose(
                    m -> CompletableFuture.supplyAsync(() -> countDueReviews(m.id()), io));
            // 회원과 상관없는 호출은 처음부터 함께 시작하고, 실패·지연에 대비한다
            CompletableFuture<Double> accuracy = CompletableFuture
                    .supplyAsync(() -> quizAccuracy(7L), io)
                    .exceptionally(ex -> -1.0)                    // 실패하면 "알 수 없음"
                    .completeOnTimeout(-1.0, 1, TimeUnit.SECONDS); // 1초 넘으면 같은 값

            CompletableFuture.allOf(member, due, accuracy).join(); // 한 번만 기다린다
            Dashboard d = new Dashboard(member.join().nickname(), due.join(), accuracy.join());
            System.out.println(d); // Dashboard[nickname=민지, dueReviews=4, accuracy=-1.0]

            String title = member.thenApply(m -> m.nickname() + "님의 학습 현황").join();
            System.out.println(title);
        } finally {
            io.shutdown();
        }
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/concurrent/CompletableFuture.html'),

-- data/seed/concepts/java/custom-annotation.md
('애너테이션 만들기 (@Retention·@Target)', 'java', 'JUNIOR',
 '직접 만드는 애너테이션은 `@interface`로 선언하고, 값을 담을 요소를 메서드 모양으로 적는다. 그 위에 `@Target`으로 붙일 수 있는 자리를, `@Retention`으로 소스·클래스 파일·실행 중 어디까지 정보를 남길지를 정한다.',
 '애너테이션은 코드에 붙이는 메모 스티커예요. 직접 만들 때는 어디에 붙일 수 있는지(@Target)와 스티커를 언제까지 떼지 않고 둘지(@Retention)를 함께 정해요.', '`@Retention(RUNTIME)`과 `@Target(METHOD)`를 붙인 `@interface`를 선언하고, 요소는 `Level level();`, `int maxQuestions() default 3;`처럼 적는다. 한 자리에 여러 번 붙이려면 `@Repeatable`과 담는 애너테이션을 함께 만들고 `getAnnotationsByType`으로 읽는다.', '애너테이션은 선언(메타데이터)과 처리(동작)를 분리한다. 붙이는 쪽 코드는 깔끔해지지만, 효과가 읽는 쪽에 숨어 있어 보존 정책이나 대상 위치를 잘못 정하면 아무 일도 일어나지 않는 표시가 남는다.',
 '## 핵심
- `@interface Prompt { Level level(); int maxQuestions() default 3; }`처럼 선언하면 `level`, `maxQuestions`가 요소가 된다. `default`가 없는 요소는 붙일 때 반드시 값을 적어야 한다.
- 요소 타입은 기본형, `String`, `Class`, enum, 다른 애너테이션, 그리고 이것들의 1차원 배열로 제한된다. 요소 메서드에는 매개변수나 `throws`를 쓸 수 없다.
- 보존 정책은 `SOURCE`(컴파일 뒤 버림), `CLASS`(클래스 파일까지), `RUNTIME`(실행 중 리플렉션으로 읽기 가능) 셋이다. `@Retention`을 생략하면 `CLASS`로 다룬다.
- 애너테이션은 스스로 아무 일도 하지 않는다. 컴파일러, 도구, 프레임워크, 직접 쓴 리플렉션 코드처럼 읽는 쪽이 있어야 효과가 생긴다.

## 주의
- 실행 중에 읽을 애너테이션에 `@Retention(RetentionPolicy.RUNTIME)`을 빠뜨리면 컴파일은 되지만 읽는 코드가 아무것도 찾지 못한다.
- 요소 값에 `null`을 줄 수 없다. "값 없음"이 필요하면 빈 문자열이나 빈 배열 `{}`을 기본값으로 두는 편이 좋다.',
 '책에 붙이는 색깔 인덱스 스티커를 떠올려 보세요. 노란 스티커는 "시험에 나옴", 빨간 스티커는 "다시 보기"라고 정해 두면, 나중에 그 스티커만 찾아서 그 쪽을 펼쳐요. 스티커 자체는 책 내용을 바꾸지 않아요. 스티커를 찾아 읽는 사람이 있어야 쓸모가 생겨요.

애너테이션도 코드에 붙이는 스티커예요. 예제의 `@Prompt`는 퀴즈 생성 메서드에 "초급용으로 3문항", "고급용으로 5문항" 같은 정보를 붙여요. 그리고 `PromptReader`가 실행 중에 그 스티커를 찾아 읽어요.

스티커를 직접 만들 때는 두 가지를 정해요.
- 어디에 붙일 수 있나요? `@Target(ElementType.METHOD)`는 "메서드에만"이에요.
- 언제까지 남겨 둘까요? `@Retention(RetentionPolicy.RUNTIME)`은 "프로그램이 실행되는 동안에도 읽을 수 있게"예요. 예제의 `@Draft`는 `SOURCE`라서 컴파일이 끝나면 사라지고, 그래서 실행 중에 찾으면 `false`가 나와요.

## 용어
- **`@interface`**: 새 애너테이션 타입을 만드는 키워드예요.
- **요소**: 애너테이션에 적는 값 칸이에요. `level()`처럼 메서드 모양으로 선언해요.
- **기본값(`default`)**: 값을 적지 않았을 때 대신 쓰는 값이에요.
- **메타 애너테이션**: `@Target`, `@Retention`처럼 애너테이션 선언 위에 붙이는 애너테이션이에요.
- **리플렉션**: 실행 중인 프로그램이 클래스와 메서드의 정보를 들여다보는 기능이에요.
- **enum**: 정해진 값 몇 개만 고를 수 있게 만든 타입이에요. 예제의 `Level`이에요.

## 언제 보게 되나
- 입력값 검사, 권한 확인, 로그 남기기처럼 여러 메서드에 같은 규칙을 표시하는 코드에서 직접 만든 애너테이션을 만나요.
- 프레임워크 애너테이션이 왜 어떤 자리에는 붙지 않는지 궁금할 때 `@Target`을 보면 답이 나와요.', '## 예제로 보는 선언 규칙
- `level()`은 기본값이 없어 `@Prompt(level = Level.BEGINNER)`처럼 꼭 적는다. 빠뜨리면 컴파일 오류다.
- `maxQuestions()`는 기본값 3, `tags()`는 빈 배열이 기본값이다. 배열 요소에 값이 하나뿐이면 중괄호 없이 `tags = "설계"`로 쓸 수 있다.
- `@Draft`처럼 요소가 없는 애너테이션은 마커라 부르고 괄호 없이 붙인다.
- 요소가 하나이고 이름이 `value`면 `@Prompts({...})`처럼 이름을 생략할 수 있다.

## 반복해서 붙이기
1. `@Prompt`에 `@Repeatable(Prompts.class)`를 붙인다.
2. 담는 애너테이션 `@Prompts`를 만들고 `Prompt[] value();` 요소를 둔다. 보존 기간은 `@Prompt`보다 짧지 않게, 붙일 수 있는 자리는 `@Prompt`보다 넓지 않게 둔다. 어긋나면 컴파일 오류다.
3. `@Prompt`를 한 메서드에 두 번 붙이면 컴파일러가 `@Prompts`로 감싸 저장한다.
4. 읽을 때는 `getAnnotationsByType(Prompt.class)`를 쓴다. `getAnnotation(Prompt.class)`는 감싸진 경우 `null`을 돌려준다.

## 주의
- `@Target`에 같은 `ElementType`을 두 번 적으면 컴파일 오류다.
- 지역 변수에 붙인 애너테이션은 보존 정책과 상관없이 클래스 파일에 남지 않는다.
- 애너테이션 타입에는 `extends`나 타입 매개변수를 쓸 수 없다. 공통 요소를 물려주는 방식으로 설계할 수 없다는 뜻이다.', '## 왜 이렇게 제한했나
애너테이션 요소 타입을 상수로 표현할 수 있는 것으로 묶고 `null`·상속·제네릭을 막은 것은, 애너테이션을 "컴파일 시점에 값이 확정되는 단순한 데이터"로 유지하려는 선택이다. 그래서 클래스 파일에 그대로 기록하고 어떤 도구든 같은 방식으로 읽을 수 있다. 표현력은 낮지만, 복잡한 규칙을 애너테이션 하나에 몰아넣지 못하게 막는 효과도 있다.

## 기본값과 호환성
기본값은 애너테이션을 붙인 클래스에 새겨지지 않고 읽는 시점에 채워진다. 그래서 공용 라이브러리에서 `maxQuestions()`의 기본값을 3에서 4로 바꾸면, 값을 적지 않은 기존 클래스는 다시 컴파일하지 않아도 새 기본값을 보게 된다. 의도한 변경이면 편하지만, 동작이 조용히 바뀌는 셈이라 기본값 변경은 릴리스 노트에 남기기를 권한다.

## 보존 정책 고르기
- 컴파일러나 정적 분석 도구만 보면 되는 표시는 `SOURCE`로 두어 결과물에 흔적을 남기지 않는다.
- 바이트코드 도구가 읽을 표시는 `CLASS`가 맞다.
- 실행 중 프레임워크나 리플렉션 코드가 읽어야 하면 `RUNTIME`이다. 이때 읽는 코드가 어디 있는지 애너테이션 문서 주석에 적어 두면, 붙이는 사람이 효과를 추적하기 쉽다.

## 다른 선택지
설정이 메서드마다 조금씩 다르고 코드를 따라가며 읽혀야 한다면, 애너테이션 대신 설정 객체를 메서드 인자로 넘기는 편이 디버깅하기 쉽다. 같은 규칙을 여러 곳에 선언적으로 붙이는 일이 많을 때 애너테이션이 값을 한다.',
 'import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Method;

enum Level { BEGINNER, JUNIOR, SENIOR }

@Retention(RetentionPolicy.RUNTIME)            // 실행 중 리플렉션으로 읽을 수 있게
@Target(ElementType.METHOD)                    // 메서드에만
@Repeatable(Prompts.class)                     // 한 메서드에 여러 번 붙일 수 있게
@interface Prompt {
    Level level();                             // 기본값 없음: 붙일 때 꼭 적는다
    int maxQuestions() default 3;
    String[] tags() default {};                // null 대신 빈 배열
}

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@interface Prompts {                           // 반복된 @Prompt를 담는 그릇
    Prompt[] value();
}

@Retention(RetentionPolicy.SOURCE)             // 컴파일이 끝나면 사라진다
@Target(ElementType.TYPE)
@interface Draft { }                           // 요소 없는 마커

@Draft
class QuizGenerator {
    @Prompt(level = Level.BEGINNER)
    @Prompt(level = Level.SENIOR, maxQuestions = 5, tags = {"설계", "대가"})
    void generate() { }

    void helper() { }                          // 애너테이션 없음
}

class PromptReader {
    public static void main(String[] args) {
        for (Method m : QuizGenerator.class.getDeclaredMethods()) {
            for (Prompt p : m.getAnnotationsByType(Prompt.class)) {
                System.out.println(m.getName() + " " + p.level()
                        + " 최대 " + p.maxQuestions() + "문항, 태그 " + p.tags().length + "개");
            }
        }
        // generate BEGINNER 최대 3문항, 태그 0개
        // generate SENIOR 최대 5문항, 태그 2개
        System.out.println(QuizGenerator.class.isAnnotationPresent(Draft.class)); // false
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/javase/specs/jls/se21/html/jls-9.html'),

-- data/seed/concepts/java/enum.md
('enum 활용', 'java', 'JUNIOR',
 'enum은 가능한 값이 몇 개로 정해진 집합을 하나의 타입으로 만든다. enum도 클래스라서 상수마다 값을 담는 필드, 생성자, 메서드를 함께 둘 수 있고, 잘못된 값이 들어올 틈을 컴파일 단계에서 막는다.',
 'enum은 고를 수 있는 보기가 정해진 객관식 문항 같아요. 보기에 없는 답은 적을 수 없어서, 이상한 값이 들어와 프로그램이 헷갈리는 일을 막아 줘요.', '`enum ReviewStep { FIRST(1), SECOND(3), ...; }`처럼 상수 목록 뒤에 필드·생성자·메서드를 둔다. 상수별 동작은 메서드 안의 `switch`로 나누고, 상수를 키로 쓰는 맵은 `EnumMap`을 쓴다. 문자열은 `valueOf`로 바꾸되 없는 이름이면 예외가 난다.', 'enum은 인스턴스 집합을 선언에 고정해 값과 그 값에 딸린 데이터·동작을 한 타입에 모은다. 대신 상수가 컴파일 시점에 정해져 있어야 하고 다른 클래스를 상속할 수 없으므로, 운영 중에 늘어나는 목록에는 맞지 않는다.',
 '## 핵심
- enum 타입 변수에는 선언에 적힌 상수 중 하나(또는 `null`)만 들어간다. 문자열이나 정수 상수로 상태를 나타낼 때처럼 오타 값이 섞이지 않는다.
- 상수 옆 괄호의 값은 생성자로 전달된다. `FIRST(1)`이면 생성자가 1을 받아 필드에 담는다.
- 컴파일러가 `values()`(선언 순서의 전체 배열)와 `valueOf(String)`(이름으로 상수 찾기)을 만들어 준다. 모든 enum은 `name()`·`ordinal()`도 가진다.
- 상수는 타입마다 하나씩만 존재하므로 `==`로 비교해도 된다.

## 주의
- 필드나 메서드를 두려면 상수 목록을 본문 맨 앞에 쓰고 세미콜론으로 끝내야 한다.
- 생성자에 `public`이나 `protected`를 붙일 수 없다. `new`로 상수를 더 만들 수 없게 하려는 규칙이다.
- DB나 JSON에 저장할 때는 `ordinal()` 숫자보다 `name()` 문자열을 쓰는 편이 안전하다. 상수 순서를 바꾸면 숫자의 뜻이 바뀐다.',
 '시험지의 객관식 문항을 떠올려 보세요. 보기 ①②③④ 중에서만 고를 수 있고 "⑤ 아무거나"는 쓸 수 없어요. enum도 미리 정한 보기 중 하나만 변수에 넣을 수 있게 하는 타입이에요.

예제의 `ReviewStep`은 복습 단계를 나타내요. 보기는 `FIRST`(첫 복습), `SECOND`, `THIRD`, `MASTERED`(다 외움) 넷뿐이에요. 단계마다 "다음 복습까지 며칠"이라는 숫자도 함께 들고 있어서, `FIRST`는 1일 뒤, `SECOND`는 3일 뒤처럼 날짜를 계산할 수 있어요. 퀴즈를 맞히면 다음 단계로, 틀리면 다시 `FIRST`로 돌아가요.

만약 단계를 그냥 문자열 `"second"`로 적었다면, 누가 `"secnod"`라고 잘못 써도 프로그램은 몰라요. enum으로 만들면 없는 이름은 컴파일할 때 바로 걸려요.

## 용어
- **상수**: enum에 미리 적어 둔 값 하나하나예요. 이름은 보통 대문자로 써요.
- **필드**: 객체가 들고 있는 값이에요. 예제의 `daysUntilNext`예요.
- **생성자**: 상수가 만들어질 때 괄호 안 값을 받아 필드에 넣는 부분이에요.
- **메서드**: 객체가 할 수 있는 동작이에요. 예제의 `next()`, `dueFrom()`이에요.
- **컴파일**: 코드를 실행하기 전에 자바가 검사하고 번역하는 단계예요.

## 언제 보게 되나
- 회원 등급, 분석 진행 상태, 학습 수준처럼 값이 몇 개로 정해진 것을 다루는 코드에서 만나요.
- 오류 코드에 HTTP 상태와 메시지를 묶어 두는 코드에서도 볼 수 있어요.', '## 선언 순서
1. 상수 목록을 본문 첫머리에 적는다. 필드나 메서드가 뒤따르면 마지막 상수 뒤에 세미콜론을 찍는다.
2. 필드는 `private final`로 두어 상수가 들고 있는 값이 바뀌지 않게 한다.
3. 생성자를 둔다. 접근 제어자를 생략해도 `private`으로 다룬다.
4. 메서드를 둔다. 예제의 `next(boolean correct)`는 `switch (this)`로 상수마다 다음 단계를 정한다.

## 예제에서 볼 것
- `switch` 식이 네 상수를 모두 다루므로 `default`가 없어도 컴파일된다. 나중에 상수를 추가하면 이 `switch`가 컴파일 오류를 내서 빠진 분기를 알려 준다.
- `ReviewStep.valueOf("THIRD")`는 이름이 정확히 같아야 한다. `"third"`처럼 대소문자가 다르면 `IllegalArgumentException`이 난다. 외부 입력을 바꿀 때는 이 예외를 처리해 두는 편이 좋다.
- `EnumMap`은 키를 상수 선언 순서로 유지하고 내부를 배열로 다뤄 가볍다. 출력이 `{FIRST=2, SECOND=1}`로 넣은 순서와 상관없이 정렬되어 나온다.

## 주의
- 모든 enum은 이미 `java.lang.Enum`을 물려받았으므로 `extends`를 쓸 수 없다. 인터페이스 구현(`implements`)은 된다.
- `values()`는 부를 때마다 새 배열을 만든다. 자주 부르는 반복문 안이라면 결과를 변수에 담아 쓰는 편이 좋다.', '## 값과 동작을 한곳에
enum의 설계 핵심은 상수가 정수가 아니라 객체라는 점이다. 생성자를 바깥에서 부를 수 없으니 인스턴스 집합이 선언에 고정되고, 각 상수는 자기 데이터와 동작을 가진다. 그래서 "복습 단계가 몇 일 뒤인가"를 서비스 코드 곳곳의 `if`로 흩어 두는 대신 `ReviewStep`에 모을 수 있다. 새 단계를 추가할 때 고칠 곳이 enum 하나로 줄고, 예제처럼 `switch` 식을 쓰면 빠진 분기를 컴파일러가 찾아 준다.

## 상수마다 다른 동작
상수별 동작이 길어지면 enum 안에 추상 메서드를 선언하고 상수마다 `{ ... }` 본문으로 구현하는 방법도 있다. `switch` 한 곳에 모으는 방식은 전체 규칙을 한눈에 보기 좋고, 상수별 본문은 상수와 동작을 나란히 두기 좋다. 규칙이 서로 얽혀 있는지 독립적인지로 고르기를 권한다.

## 대가와 경계
- 상속을 포기했다. 여러 enum이 공통 동작을 가져야 하면 인터페이스를 함께 구현하게 하고, 공통 로직은 인터페이스의 default 메서드나 별도 클래스로 둔다.
- 목록이 코드에 박힌다. 관리자가 화면에서 항목을 추가하는 카테고리처럼 운영 중에 바뀌는 집합을 enum으로 만들면 항목 하나에도 배포가 필요하다. 그런 집합은 DB 테이블로 두는 편이 맞다.
- 저장 형식이 계약이 된다. 상수 이름을 DB에 저장했다면 상수 이름을 바꾸는 일은 데이터 마이그레이션이 필요한 변경이다.',
 'import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;

enum ReviewStep {
    FIRST(1), SECOND(3), THIRD(7), MASTERED(30);         // 상수 목록이 맨 앞, 세미콜론으로 끝

    private final int daysUntilNext;                     // 상수마다 다른 값

    ReviewStep(int daysUntilNext) {                      // 제어자가 없어도 private으로 다룬다
        this.daysUntilNext = daysUntilNext;
    }

    ReviewStep next(boolean correct) {                   // 상태 전이 규칙을 enum 안에 둔다
        if (!correct) {
            return FIRST;
        }
        return switch (this) {                           // 네 상수를 모두 다뤄 default가 없다
            case FIRST -> SECOND;
            case SECOND -> THIRD;
            case THIRD, MASTERED -> MASTERED;
        };
    }

    LocalDate dueFrom(LocalDate today) {
        return today.plusDays(daysUntilNext);
    }
}

class ReviewDemo {
    public static void main(String[] args) {
        LocalDate today = LocalDate.of(2026, 12, 6);
        ReviewStep step = ReviewStep.FIRST;
        for (boolean correct : new boolean[] {true, true, false, true}) {
            step = step.next(correct);
            System.out.println(step + " → " + step.dueFrom(today));
        }
        // SECOND → 2026-12-09, THIRD → 2026-12-13, FIRST → 2026-12-07, SECOND → 2026-12-09

        System.out.println(ReviewStep.valueOf("THIRD").name()); // THIRD ("third"면 예외)

        Map<ReviewStep, Integer> cards = new EnumMap<>(ReviewStep.class);
        cards.merge(ReviewStep.SECOND, 1, Integer::sum);
        cards.merge(ReviewStep.FIRST, 2, Integer::sum);
        System.out.println(cards);                               // {FIRST=2, SECOND=1}
        System.out.println(step == ReviewStep.SECOND);           // true: 상수는 하나뿐이라 == 비교
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/javase/tutorial/java/javaOO/enum.html'),

-- data/seed/concepts/java/exception-custom.md
('예외 처리와 커스텀 예외', 'java', 'BEGINNER',
 '예외는 메서드가 정상적으로 일을 끝낼 수 없을 때 그 사실을 호출한 쪽에 알리는 객체다. `throw`로 던지면 실행이 멈추고 가장 가까운 `catch`로 건너뛰며, 직접 만든 예외 클래스로 무엇이 잘못됐는지를 이름과 필드에 담는다.',
 '예외는 택배 기사가 "이 주소로는 배달할 수 없어요"라고 반송 표를 붙이는 것과 같아요. 배달을 멈추고, 반송 표를 처리할 수 있는 곳으로 상자를 바로 보내요.', '조회 실패 같은 규칙 위반은 `RuntimeException`을 상속한 예외로, 호출자가 대응을 골라야 하는 외부 실패는 `Exception`을 상속한 checked 예외로 만든다. 예외를 바꿔 던질 때는 `super(메시지, cause)`로 원인을 잇고, `catch`는 좁은 타입부터 쓴다.', 'checked 예외는 실패 가능성을 메서드 시그니처에 새겨 처리 누락을 컴파일러가 잡게 한다. 그 대가로 계약이 호출 사슬, 재정의, 람다까지 번지므로, 계층 경계에서 예외를 어떤 타입으로 바꿔 넘길지가 설계 판단이 된다.',
 '## 핵심
- 예외는 `Throwable`을 상속한 객체다. `RuntimeException`과 `Error` 계열은 unchecked, 그 밖의 `Exception` 계열은 checked다.
- checked 예외를 던질 수 있는 메서드는 `throws` 절에 적어야 하고, 부르는 쪽은 잡거나 다시 `throws`로 넘겨야 컴파일된다. unchecked 예외에는 이 검사가 없다.
- 커스텀 예외는 `Exception`이나 `RuntimeException`을 상속해 만들고, 생성자에서 `super(메시지)` 또는 `super(메시지, 원인)`을 부른다. 필요한 정보(예: 퀴즈 번호)는 필드로 담는다.

## 주의
- `catch (Exception e) { }`처럼 아무것도 하지 않으면 실패가 흔적 없이 사라진다. 처리할 수 없다면 로그를 남기거나 다시 던지는 편이 좋다.
- 다른 예외로 바꿔 던질 때는 원래 예외를 원인(cause)으로 넘겨야 첫 실패 지점의 스택 트레이스가 남는다.',
 '택배 배송을 떠올려 보세요. 기사가 상자를 들고 가다가 주소가 없는 건물이라는 걸 알게 되면, 억지로 아무 집에나 두지 않아요. 상자에 "주소 불명" 반송 표를 붙이고 배송을 멈춘 뒤, 반송 처리 센터로 보내요. 센터는 반송 표를 읽고 보낸 사람에게 연락하는 식으로 처리해요.

자바의 예외도 같아요. 메서드가 일을 끝낼 수 없는 상황을 만나면 예외 객체(반송 표)를 만들어 `throw`로 던져요. 그러면 그 아래 코드는 실행되지 않고, 예외를 받아 줄 `catch` 블록(반송 처리 센터)으로 곧장 이동해요.

예제의 `QuizService.question(99L)`은 없는 퀴즈 번호를 받았어요. 그래서 `QuizNotFoundException`을 던지고, 바로 다음 줄 "출력되지 않음"은 정말 출력되지 않아요. `catch`가 예외를 받아 메시지를 보여 주고, 마지막으로 `finally`가 실행돼요. 예외 이름만 봐도 "퀴즈를 못 찾았구나"를 알 수 있게 직접 만든 예외가 커스텀 예외예요.

## 용어
- **`throw`**: 예외를 던지는 키워드예요.
- **`try`·`catch`**: `try` 안에서 예외가 나면 그 타입을 받는 `catch`가 처리해요.
- **`finally`**: 예외가 나든 안 나든 마지막에 실행되는 블록이에요.
- **checked 예외**: 컴파일러가 "처리하거나 넘긴다고 적으세요"라고 확인하는 예외예요.
- **unchecked 예외**: `RuntimeException` 계열처럼 컴파일러가 확인하지 않는 예외예요.
- **원인(cause)**: 예외를 다른 예외로 바꿔 던질 때 안에 넣어 두는 처음 예외예요.
- **스택 트레이스**: 예외가 어느 메서드의 몇 번째 줄에서 났는지 거꾸로 적어 둔 기록이에요.

## 언제 보게 되나
- 백엔드 코드에서 "없는 회원", "권한 없음" 같은 상황을 이름 붙인 예외로 던지고 한곳에서 응답으로 바꾸는 구조를 만나요.
- 파일이나 네트워크를 다루는 메서드를 부를 때 `IOException`을 처리하라는 컴파일 오류를 보게 돼요.', '## 예제로 보는 두 가지 커스텀 예외
- `QuizNotFoundException`은 `RuntimeException`을 상속한다. 없는 번호를 요청한 것은 호출자가 그 자리에서 복구하기 어려운 규칙 위반이라 unchecked로 두었다. 그래서 `question()`에 `throws` 절이 없다. 퀴즈 번호를 필드 `quizId`로 담아 받는 쪽이 메시지를 파싱하지 않아도 된다.
- `RepoFetchException`은 `Exception`을 상속한 checked 예외다. 저장소를 못 가져온 것은 호출자가 재시도나 안내 문구를 골라야 하는 실패라 `throws RepoFetchException`으로 드러냈다. 안쪽의 `IOException`을 `super(메시지, cause)`로 넘겨 원인을 잇는다.

## 흐름
1. 예외가 던져지면 그 메서드의 남은 코드는 건너뛴다.
2. 둘러싼 `try`에서 던져진 예외 타입과 같거나 상위 타입인 `catch`를 위에서부터 찾는다. 없으면 호출한 메서드로 거슬러 올라가며 같은 일을 한다.
3. 맞는 `catch`를 찾든 못 찾든, 지나가는 `try`에 `finally`가 있으면 실행된다.
4. 끝까지 아무도 잡지 않으면 스레드가 스택 트레이스를 남기고 끝난다.

## 주의
- `catch`는 하위 타입부터 쓴다. `catch (Exception e)` 뒤에 `catch (IOException e)`를 두면 뒤쪽은 절대 실행될 수 없어 컴파일 오류다.
- 처리 방법이 같은 여러 예외는 `catch (IOException | TimeoutException e)`처럼 묶을 수 있다. 서로 상속 관계인 타입을 함께 묶으면 컴파일 오류다.
- `try` 블록이 던질 수 없는 checked 예외를 `catch`하면 컴파일 오류다. `Exception`과 `Throwable`은 예외다.', '## checked 예외라는 선택
checked 예외는 "이 메서드는 이렇게 실패할 수 있다"를 타입 시스템에 올린 장치다. 호출자가 처리를 잊으면 컴파일이 실패하므로 놓치기 쉬운 실패를 강제로 마주하게 한다. 대가는 전파다. 재정의 메서드는 원래 메서드가 선언한 checked 예외와 그 하위 타입만 던질 수 있고, 람다 본문은 대상 함수형 인터페이스가 허용하는 예외만 던질 수 있다. 그래서 스트림 안에서 `IOException`을 던지는 메서드를 부르기 불편하다.

## 계층 경계에서 바꿔 던지기
저수준 예외(`IOException`, SQL 예외)를 그대로 위로 올리면 상위 계층이 하위 구현에 묶인다. 예제의 `RepoFetchException`처럼 경계에서 도메인 의미를 가진 예외로 바꾸고 원래 예외를 원인으로 남기면, 상위 코드는 "저장소를 못 가져왔다"만 알면 되고 진단 정보는 잃지 않는다. 웹 애플리케이션이라면 이런 예외를 한곳에서 응답 코드로 바꾸는 구조와 잘 맞는다.

## unchecked를 고를 때
호출자가 할 수 있는 일이 "요청을 실패로 끝낸다"뿐이라면 checked로 만들어도 `throws`만 늘어난다. 이런 실패는 unchecked로 두고 전역 처리기에 맡기는 편이 코드를 단순하게 한다. 대신 컴파일러가 처리를 확인해 주지 않으므로, 메서드 문서 주석의 `@throws`와 테스트로 계약을 보완하기를 권한다.

## 피할 것
- `Error`는 메모리 부족처럼 애플리케이션이 복구하기 어려운 문제를 뜻한다. `catch (Throwable t)`로 이것까지 삼키면 프로세스가 망가진 상태로 계속 돌 수 있다.
- 예외를 정상 흐름 분기(값이 있는지 확인 등)에 쓰면 스택 트레이스를 만드는 비용이 들고 읽기도 어렵다. 예상되는 "없음"은 `Optional`이나 반환값으로 표현하는 편이 낫다.',
 'import java.io.IOException;
import java.util.Map;

// 규칙 위반: 호출자가 그 자리에서 복구하기 어려우니 unchecked
class QuizNotFoundException extends RuntimeException {
    private final long quizId;
    QuizNotFoundException(long quizId) {
        super("퀴즈를 찾을 수 없습니다: " + quizId);
        this.quizId = quizId;
    }
    long quizId() { return quizId; }
}

// 외부 실패: 호출자가 대응을 골라야 하니 checked, 원인을 cause로 보존
class RepoFetchException extends Exception {
    RepoFetchException(String repoUrl, Throwable cause) {
        super("저장소를 가져오지 못했습니다: " + repoUrl, cause);
    }
}

class QuizService {
    private final Map<Long, String> quizzes = Map.of(1L, "record의 접근자 이름은?");

    String question(long quizId) {                       // unchecked라 throws 절이 없다
        String q = quizzes.get(quizId);
        if (q == null) {
            throw new QuizNotFoundException(quizId);
        }
        return q;
    }
    String fetchReadme(String repoUrl) throws RepoFetchException {
        try {
            throw new IOException("연결 시간 초과");      // 네트워크 실패를 흉내
        } catch (IOException e) {
            throw new RepoFetchException(repoUrl, e);   // 원래 예외를 원인으로 넘긴다
        }
    }
}

class ExceptionDemo {
    public static void main(String[] args) {
        QuizService service = new QuizService();
        try {
            System.out.println(service.question(1L));
            System.out.println(service.question(99L));  // 여기서 던져진다
            System.out.println("출력되지 않음");
        } catch (QuizNotFoundException e) {
            System.out.println(e.getMessage() + " (id=" + e.quizId() + ")");
        } finally {
            System.out.println("finally는 항상 실행");
        }

        try {
            service.fetchReadme("https://example.com/repo.git");
        } catch (RepoFetchException e) {
            System.out.println(e.getMessage() + " / 원인: " + e.getCause().getMessage());
        }
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/javase/specs/jls/se21/html/jls-11.html'),

-- data/seed/concepts/java/generics.md
('제네릭', 'java', 'JUNIOR',
 '제네릭은 클래스·인터페이스·메서드가 다룰 타입을 매개변수(`T`)로 비워 두고, 쓰는 쪽이 `Shelf<Concept>`처럼 실제 타입을 채우게 하는 문법이다. 잘못된 타입을 넣는 실수를 컴파일 시점에 잡고 꺼낼 때 형변환을 없앤다.',
 '제네릭은 보관 상자에 "이 상자에는 개념 카드만"처럼 담을 종류를 적어 두는 문법이에요. 다른 종류를 넣으려고 하면 실행하기 전에 자바가 알려 주고, 꺼낼 때도 무엇이 나올지 확실해요.', '`class Shelf<T>`로 선언하고 `Shelf<Concept>`처럼 타입 인자를 채운다. `<T extends Comparable<T>>` 경계로 쓸 수 있는 메서드를 보장하고, 읽기 전용 매개변수는 `? extends`, 쓰기 전용은 `? super`로 받는다. 로 타입은 쓰지 않는다.', '제네릭은 컴파일 시점에만 타입을 검사하고 실행 코드에서는 타입 인자를 지운다(소거). 덕분에 옛 코드와 호환되지만, 실행 중에는 `List<String>`과 `List<Integer>`를 구분할 수 없어 무시한 unchecked 경고가 나중에 엉뚱한 곳의 예외로 드러난다.',
 '## 핵심
- `class Shelf<T>`의 `T`는 타입 매개변수, `Shelf<Concept>`의 `Concept`은 타입 인자다. 타입 인자를 채운 `Shelf<Concept>`을 매개변수화 타입이라 부른다.
- `<T extends Comparable<T>>`처럼 경계를 두면 그 조건을 만족하는 타입만 받고, 메서드 안에서 `compareTo`를 부를 수 있다.
- 와일드카드 `?`는 "어떤 타입이든"을 뜻한다. 읽기만 하는 매개변수는 `List<? extends CharSequence>`, 넣기만 하는 매개변수는 `List<? super String>`으로 받으면 더 많은 타입을 받아 준다.
- `new Shelf<>()`의 빈 꺾쇠(다이아몬드)는 왼쪽 선언에서 타입 인자를 추론한다.

## 주의
- 꺾쇠 없이 `List`라고만 쓴 로 타입은 타입 검사를 끈다. 다른 타입을 넣어도 경고만 나고, 오류는 나중에 값을 꺼내는 줄에서 `ClassCastException`으로 터진다.
- `List<String>`은 `List<Object>`의 하위 타입이 아니다. 둘을 함께 받고 싶다면 와일드카드를 쓴다.',
 '이사할 때 상자마다 "책", "그릇"이라고 써 두면, 책 상자에 그릇을 넣으려는 순간 "어, 여기 아니네" 하고 알아챌 수 있어요. 꺼낼 때도 열기 전부터 책이 나올 걸 알아요.

예제의 `Shelf<T>`는 이름표를 붙일 수 있는 선반이에요. `T`는 "아직 정하지 않은 종류"라는 빈칸이에요. `Shelf<Concept>`이라고 쓰면 빈칸이 `Concept`(개념 카드)으로 채워져서, 이 선반에는 개념 카드만 올릴 수 있어요. 문자열을 올리려고 하면 실행하기도 전에 컴파일 오류가 나요. 그리고 `first()`로 꺼낸 값은 이미 `Concept`이라서 따로 바꿔 줄 필요가 없어요.

같은 `Shelf` 클래스로 `Shelf<String>`도 만들 수 있어요. 선반 만드는 코드는 한 번만 쓰고, 담을 종류만 바꿔 쓰는 거예요.

## 용어
- **타입 매개변수**: `Shelf<T>`의 `T`처럼 나중에 실제 타입으로 채울 빈칸이에요.
- **타입 인자**: `Shelf<Concept>`의 `Concept`처럼 빈칸에 넣은 실제 타입이에요.
- **형변환**: 값을 다른 타입으로 바꿔 보는 것이에요. 제네릭을 쓰면 꺼낼 때 하지 않아도 돼요.
- **컴파일 오류**: 실행 전에 자바가 코드를 검사하다 찾아낸 잘못이에요.
- **로 타입**: 꺾쇠 없이 `List`처럼 쓴 이름이에요. 이름표를 뗀 상자라 검사가 꺼져요.

## 언제 보게 되나
- `List<Member>`, `Map<String, Integer>`처럼 컬렉션을 만들 때마다 꺾쇠 안의 타입으로 만나요.
- 페이지 응답이나 API 응답을 감싸는 클래스를 `ApiResponse<T>`처럼 한 번만 만들어 여러 타입에 쓰는 코드에서도 볼 수 있어요.', '## 예제로 보는 규칙
1. `Shelf<Concept> concepts = new Shelf<>()`에서 오른쪽 타입 인자는 왼쪽에서 추론된다.
2. `concepts.first()`는 `Concept`을 돌려준다. 컴파일러가 `T` 자리를 `Concept`으로 바꿔 검사하기 때문이다.
3. `map`은 클래스의 `T`와 별개로 자기 타입 매개변수 `<R>`을 가진 제네릭 메서드다. `concepts.map(Concept::name)`을 부르면 `R`이 `String`으로 추론되어 `Shelf<String>`이 나온다.
4. `worst`의 `<T extends Comparable<T>>` 경계 덕분에 `t.compareTo(max)`를 부를 수 있다. `Concept`이 `Comparable<Concept>`을 구현하므로 받을 수 있다.
5. `totalLength(List<? extends CharSequence>)`는 `List<String>`도 받는다. 원소를 `CharSequence`로 읽을 수는 있지만, 정확한 원소 타입을 모르니 새 값을 넣을 수는 없다.
6. `addDefaults(List<? super String>)`는 `List<Object>`도 받는다. `String`을 넣는 것은 안전하지만 꺼낸 값은 `Object`로만 볼 수 있다.

## 기억법
매개변수에서 값을 꺼내 쓰기만 하면 `? extends`, 값을 넣기만 하면 `? super`, 둘 다 하면 와일드카드 없이 정확한 타입을 쓴다.

## 주의
- 타입 매개변수로는 `new T()`나 `new T[10]`을 쓸 수 없다. 실행 중에 `T`가 무엇인지 남아 있지 않기 때문이다. 필요하면 `Supplier<T>`나 `Class<T>`를 인자로 받는다.
- 기본형은 타입 인자가 될 수 없다. `Shelf<int>` 대신 `Shelf<Integer>`를 쓴다.', '## 소거라는 타협
자바 제네릭은 타입 인자를 컴파일 단계에서만 쓰고, 바이트코드에서는 타입 변수를 경계 타입(경계가 없으면 `Object`)으로 바꾼다. 제네릭 이전에 만든 라이브러리와 클래스 파일을 그대로 쓸 수 있게 하려는 선택이었다. 대가로 실행 중에는 `Shelf<Concept>`과 `Shelf<String>`이 같은 클래스이고, `instanceof`로 타입 인자를 확인하거나 `T` 배열을 만들 수 없다. 소거 후 시그니처가 같아지는 두 오버로드(`void f(List<String>)`와 `void f(List<Integer>)`)도 함께 선언할 수 없다.

## 힙 오염
예제 끝의 `List raw = names.items(); raw.add(42);`는 경고만 내고 컴파일된다. 이제 `List<String>`이라고 믿는 리스트 안에 정수가 들어 있다. 이 상태를 힙 오염이라 하고, 예외는 넣은 줄이 아니라 나중에 `String`으로 꺼내는 줄에서 `ClassCastException`으로 난다. 원인과 증상이 멀리 떨어져 추적이 어렵다. unchecked 경고는 끄기보다 원인을 없애기를 권하고, 꼭 억제해야 한다면 범위를 지역 변수 하나로 좁히고 안전한 이유를 주석으로 남기는 편이 좋다.

제네릭 가변 인자(`List<String>...`)도 내부적으로 배열을 만들어 같은 위험이 있다. 메서드 본문이 그 배열에 다른 타입을 넣지 않는다는 확신이 있을 때만 `@SafeVarargs`로 호출부 경고를 끈다.

## API 설계 기준
공개 메서드의 매개변수에 와일드카드를 쓰면 호출하는 쪽이 받을 수 있는 타입이 넓어진다. 반대로 반환 타입에 와일드카드를 쓰면 받는 쪽이 매번 와일드카드를 다뤄야 하므로 피하는 편이 좋다. 타입 매개변수가 하나의 메서드 안에서만 쓰인다면 클래스가 아니라 메서드에 두어 범위를 좁힌다.',
 'import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

record Concept(String name, int wrongCount) implements Comparable<Concept> {
    public int compareTo(Concept o) { return Integer.compare(wrongCount, o.wrongCount); }
}

// 무엇을 담을지는 쓰는 쪽이 T로 정한다
class Shelf<T> {
    private final List<T> items = new ArrayList<>();

    void put(T item) { items.add(item); }
    T first() { return items.get(0); }
    List<T> items() { return items; }

    <R> Shelf<R> map(Function<? super T, ? extends R> f) {   // 제네릭 메서드
        Shelf<R> out = new Shelf<>();
        for (T item : items) out.put(f.apply(item));
        return out;
    }
}

class GenericsDemo {
    static <T extends Comparable<T>> T worst(List<T> list) { // 경계: Comparable만
        T max = list.get(0);
        for (T t : list) if (t.compareTo(max) > 0) max = t;
        return max;
    }

    static int totalLength(List<? extends CharSequence> texts) { // 읽기만
        int sum = 0;
        for (CharSequence t : texts) sum += t.length();
        return sum;
    }

    static void addDefaults(List<? super String> target) { target.add("복습"); } // 넣기만

    public static void main(String[] args) {
        Shelf<Concept> concepts = new Shelf<>();             // 다이아몬드
        concepts.put(new Concept("트랜잭션", 3));
        concepts.put(new Concept("인덱스", 5));
        Concept c = concepts.first();                         // 형변환 없이 꺼낸다
        // concepts.put("조인");                              // 컴파일 오류: Concept 자리에 String

        Shelf<String> names = concepts.map(Concept::name);
        System.out.println(names.items());                    // [트랜잭션, 인덱스]
        System.out.println(worst(concepts.items()).name());   // 인덱스
        System.out.println(totalLength(names.items()));       // 7

        List<Object> anything = new ArrayList<>();
        addDefaults(anything);                                // List<Object>도 받는다
        System.out.println(anything + " " + c.name());        // [복습] 트랜잭션

        List raw = names.items();                             // 로 타입: 검사가 꺼진다 (경고)
        raw.add(42);                                          // 힙 오염: 컴파일은 된다
        // String third = names.items().get(2);              // 여기서 ClassCastException
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/javase/specs/jls/se21/html/jls-4.html'),

-- data/seed/concepts/java/immutable-collections.md
('컬렉션과 불변 컬렉션 (List·Set·Map)', 'java', 'BEGINNER',
 '`List.of`·`Set.of`·`Map.of`(Java 9+)와 `copyOf`(Java 10+)는 만든 뒤 원소를 더하거나 빼거나 바꿀 수 없는 수정 불가 컬렉션을 돌려준다. 여러 곳에 넘겨도 누군가 몰래 내용을 바꿀 걱정이 없다.',
 '불변 컬렉션은 찍어 둔 사진 같은 목록이에요. 사진을 찍은 뒤에는 그 안의 내용을 고칠 수 없어서, 여러 사람에게 나눠 줘도 모두 같은 내용을 봐요.', '고정 목록은 `List.of`·`Set.of`·`Map.of`로, 모아 둔 가변 컬렉션은 `List.copyOf`로 수정 불가 사본을 만든다. 변경하면 `UnsupportedOperationException`, `null`은 `NullPointerException`, `Set.of`·`Map.of` 중복은 `IllegalArgumentException`이다. `Collections.unmodifiableList`는 원본을 비추는 뷰라 다르다.', '수정 불가 컬렉션은 공유와 방어적 복사를 싸고 안전하게 만들어 준다. 대신 원소 하나를 바꿀 때마다 새 사본이 필요하므로, 계속 바뀌는 데이터는 가변 컬렉션으로 다루고 경계를 넘길 때만 굳히는 편이 맞다.',
 '## 핵심
- 짧은 고정 목록은 `List.of("BEGINNER", "JUNIOR")`, 키·값 묶음은 `Map.of("JUNIOR", 70, ...)`처럼 한 줄로 만든다.
- 이미 있는 컬렉션의 그 순간 내용을 굳히려면 `List.copyOf(원본)`을 쓴다. 나중에 원본이 바뀌어도 사본은 그대로다.
- 이 컬렉션에 `add`·`remove`·`set`·`put` 같은 변경 메서드를 부르면 `UnsupportedOperationException`이 난다.
- `null` 원소(맵은 `null` 키와 값)를 받지 않는다. 넣으려 하면 `NullPointerException`이다.

## 주의
- `Set.of`에 같은 원소를, `Map.of`에 같은 키를 두 번 넣으면 `IllegalArgumentException`이 난다.
- `Set.of`·`Map.of`의 순회 순서는 정해져 있지 않다. 화면 순서가 중요하다면 `List`를 쓰거나 `LinkedHashMap`에 담는다.
- 막히는 것은 컬렉션의 구조뿐이다. 안에 든 원소 객체가 바뀔 수 있다면 그 변화는 그대로 보인다.',
 '학교 게시판에 붙은 시간표를 떠올려 보세요. 휴대폰으로 사진을 찍어 두면, 나중에 누가 게시판 시간표를 고쳐도 내 사진 속 시간표는 그대로예요. 반대로 교실 창문 너머로 게시판을 보고 있다면, 누가 시간표를 고치는 순간 나도 바뀐 내용을 보게 되죠.

`List.copyOf`는 사진 찍기와 같아요. 예제의 `Quiz`는 보기 목록을 받을 때 `List.copyOf`로 사진을 찍어 보관해요. 그래서 원래 목록 `draft`에 "volatile"을 더해도 퀴즈 보기는 2개 그대로예요.

`Collections.unmodifiableList`는 창문 너머로 보기와 같아요. 창문으로는 게시판을 직접 고칠 수 없지만(수정 불가), 다른 사람이 게시판을 고치면 그 변화가 보여요. 예제의 `view`가 3개로 늘어난 이유예요.

사진처럼 만든 컬렉션에 `add`로 무언가를 더하려 하면 자바가 예외를 던져 "이건 고칠 수 없어요"라고 알려 줘요.

## 용어
- **컬렉션**: 값 여러 개를 담는 자료 구조예요. `List`는 순서 있는 목록, `Set`은 중복 없는 모음, `Map`은 키와 값의 짝이에요.
- **수정 불가**: 원소를 더하거나 빼거나 바꿀 수 없는 상태예요.
- **스냅숏**: 어느 순간의 내용을 그대로 복사해 둔 것이에요.
- **뷰**: 원본을 복사하지 않고 비춰 보여 주는 창이에요. 원본이 바뀌면 같이 바뀌어 보여요.
- **예외**: 프로그램이 "이건 할 수 없어요"라고 알리는 신호예요.

## 언제 보게 되나
- 카테고리 목록이나 수준별 합격 점수처럼 프로그램 안에서 바뀌지 않는 값을 `List.of`·`Map.of`로 정해 두는 코드에서 만나요.
- 응답 객체나 record 생성자에서 받은 목록을 `List.copyOf`로 감싸 보관하는 코드도 볼 수 있어요.', '## 만드는 방법
- 원소가 정해져 있으면 `List.of(...)`, `Set.of(...)`, `Map.of(k1, v1, ...)`를 쓴다. `Map.of`는 10쌍까지라 그보다 많으면 `Map.ofEntries(Map.entry(k, v), ...)`를 쓴다.
- 이미 있는 컬렉션에서 만들 때는 `List.copyOf`·`Set.copyOf`·`Map.copyOf`를 쓴다. 넘긴 컬렉션이 이미 수정 불가 컬렉션이면 복사를 건너뛰고 그대로 돌려줄 수 있다.
- 스트림 결과는 `stream.toList()`(Java 16+)나 `Collectors.toUnmodifiableList()`·`toUnmodifiableSet()`·`toUnmodifiableMap()`으로 수정 불가 컬렉션을 얻는다.

## 예제에서 확인하는 동작
1. `categories.add("react")` → `UnsupportedOperationException`.
2. `List.of("정답", null)` → `NullPointerException`. 원소가 `null`일 수 있는 데이터라면 `ArrayList`에 담는다.
3. `Set.of("java", "java")` → `IllegalArgumentException`. 중복이 있을 수 있는 입력은 `Set.copyOf(list)`로 만들면 예외 없이 하나만 남는다.
4. `Quiz`의 compact 생성자가 `List.copyOf(choices)`로 스냅숏을 보관하므로 `draft`를 나중에 고쳐도 `quiz.choices()`는 바뀌지 않는다.

## 순서
1. 원소를 모으는 동안은 `ArrayList`처럼 수정 가능한 컬렉션을 쓴다.
2. 다 모았으면 한 번 `copyOf`로 굳혀 바깥에 넘긴다.
- 불변 컬렉션에 원소 하나를 더하려면 전체를 새로 복사해야 하므로, 고치는 동안에는 가변 컬렉션이 싸다.

## 주의
- `Map.of`에 키와 값을 번갈아 적다가 개수가 어긋나면 컴파일 오류가 나지만, 키와 값의 자리를 바꿔 적은 실수는 타입이 같으면 잡히지 않는다. 쌍이 많으면 `Map.entry`로 적는 편이 읽기 좋다.', '## 왜 수정 불가를 기본으로 두나
값을 여러 계층과 스레드가 함께 볼 때 가장 큰 위험은 "누가 언제 고쳤는가"를 모르는 것이다. 수정 불가 컬렉션은 구조 변경 자체를 막아, 동기화 없이도 여러 스레드가 안전하게 읽을 수 있게 한다. 그래서 record나 응답 객체가 받은 목록을 `copyOf`로 굳혀 두면, 생성 뒤의 상태가 생성 시점과 같다는 보장을 그 객체 안에서 지킬 수 있다.

## 뷰와 사본의 선택
`Collections.unmodifiableList`는 복사 비용이 없지만 원본을 쥔 코드가 여전히 내용을 바꿀 수 있다. 내부 상태를 읽기 전용으로 노출하면서 최신 값을 보여 주고 싶을 때는 뷰가, 바깥에 넘긴 뒤 내용이 변하지 않아야 할 때는 사본이 맞다. 두 의도를 섞으면 "읽기 전용인 줄 알았는데 값이 바뀐다"는 버그가 생긴다.

## 비용과 한계
- 팩토리가 돌려주는 구현은 크기에 맞춘 내부 클래스라 `ArrayList`보다 메모리를 적게 쓰지만, 원소를 하나 바꿀 때마다 전체를 다시 만들어야 한다. 원소가 자주 바뀌는 큰 컬렉션이라면 가변 컬렉션을 감추고 메서드로만 고치게 하는 편이 낫다.
- 불변은 얕다. 원소가 가변 객체라면 원소 타입도 record처럼 바뀌지 않는 타입으로 설계해야 깊은 불변이 된다.
- 이 컬렉션들은 객체 동일성에 기대지 않도록 설계되었다. `==` 비교나 `synchronized` 잠금 대상으로 쓰지 않기를 권한다.',
 'import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

record Quiz(String question, List<String> choices) {
    Quiz {
        choices = List.copyOf(choices);                      // 받은 목록의 스냅숏을 보관
    }
}

class ImmutableDemo {
    public static void main(String[] args) {
        Set<String> categories = Set.of("java", "spring", "database");
        Map<String, Integer> passScore = Map.of("BEGINNER", 60, "JUNIOR", 70, "SENIOR", 80);
        System.out.println(categories.contains("java") + " " + passScore.get("JUNIOR")); // true 70

        try {
            categories.add("react");
        } catch (UnsupportedOperationException e) {
            System.out.println("수정 불가: add");
        }
        try {
            List.of("정답", null);
        } catch (NullPointerException e) {
            System.out.println("null 원소 금지");
        }
        try {
            Set.of("java", "java");
        } catch (IllegalArgumentException e) {
            System.out.println("Set.of 중복 금지");
        }

        // 모으는 동안은 가변 리스트, 넘길 때 copyOf로 굳힌다
        List<String> draft = new ArrayList<>(List.of("final", "static"));
        Quiz quiz = new Quiz("record 필드에 붙는 제어자는?", draft);
        List<String> view = Collections.unmodifiableList(draft); // 원본을 비추는 뷰

        draft.add("volatile");                                   // 원본을 고치면
        System.out.println(view.size());                         // 3: 뷰에는 보인다
        System.out.println(quiz.choices().size());               // 2: 스냅숏은 그대로
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/17/core/creating-immutable-lists-sets-and-maps.html'),

-- data/seed/concepts/java/interface-polymorphism.md
('인터페이스와 다형성', 'java', 'BEGINNER',
 '인터페이스는 "이 이름의 메서드를 이런 입력과 결과로 제공한다"는 약속만 담은 타입이고, 클래스가 `implements`로 그 약속을 채운다. 인터페이스 타입 변수 하나로 여러 구현을 같은 방식으로 부르고, 실제 동작은 들어 있는 객체가 정하는 것이 다형성이다.',
 '인터페이스는 "채점기라면 답을 받아 맞았는지 알려 줘야 한다"처럼 할 일만 정한 약속서예요. 약속을 지키는 채점기라면 어떤 방식으로 만들었든 똑같이 꽂아 쓸 수 있어요.', '`interface Grader { boolean isCorrect(String answer); }`처럼 추상 메서드를 선언하고, 클래스가 `implements Grader`로 본문을 채운다. 공통 동작은 `default` 메서드, 구현을 감춘 생성은 `static` 메서드로 두며, 쓰는 쪽은 `Grader` 타입에만 의존한다.', '인터페이스는 쓰는 쪽과 만드는 쪽이 서로의 구현을 몰라도 되게 하는 계약이다. 구현은 언제든 바꿀 수 있지만 계약 자체는 공개한 순간부터 바꾸기 어려우므로, 작게 시작하고 늘릴 때는 default 메서드로 호환성을 지킨다.',
 '## 핵심
- 인터페이스에는 본문 없는 추상 메서드, 본문이 있는 `default`·`static`·`private` 메서드, 상수를 둘 수 있다. 인스턴스 필드는 둘 수 없다.
- 클래스는 `implements`로 인터페이스를 구현하고 추상 메서드마다 본문을 채운다. 한 클래스가 인터페이스 여러 개를 구현할 수 있다.
- 인터페이스는 `new`로 만들 수 없다. 대신 `Grader grader = new KeywordGrader(...)`처럼 구현 객체를 인터페이스 타입 변수에 담는다.
- `grader.isCorrect(...)`를 부르면 변수 타입이 아니라 실제 객체의 메서드가 실행된다. 같은 호출이 객체에 따라 다르게 동작한다.

## 주의
- 쓰는 쪽은 구현 클래스 대신 인터페이스 타입으로 받는 편이 좋다. 구현을 바꾸거나 테스트용 가짜 구현을 넣을 때 쓰는 쪽을 고치지 않아도 된다.
- 이미 여러 곳에서 구현하는 인터페이스에 추상 메서드를 새로 넣으면 모든 구현 클래스가 컴파일되지 않는다.',
 '게임기 컨트롤러 단자를 떠올려 보세요. 단자 모양이라는 약속만 지키면, 어느 회사가 만든 컨트롤러든 꽂아서 쓸 수 있어요. 게임기는 컨트롤러 속이 어떻게 생겼는지 몰라도 "A 버튼 눌림" 신호만 받으면 돼요.

예제의 `Grader`(채점기)가 그 단자 모양이에요. "답을 받아서 맞았는지 알려 준다"(`isCorrect`)는 약속만 정해 두었어요. 실제 채점기는 두 가지예요.
- `Grader.exact("record")`: 답이 정확히 "record"일 때만 정답이에요.
- `KeywordGrader`: 답에 "불변", "접근자" 같은 핵심 단어가 모두 들어 있으면 정답이에요.

`QuizSession`은 어떤 채점기가 들어왔는지 몰라요. 그냥 `grader.isCorrect(answer)`를 부를 뿐이에요. 그런데 들어 있는 채점기에 따라 결과가 달라져요. 같은 "record"라는 답이 첫 번째 퀴즈에서는 정답, 두 번째에서는 오답이 되는 이유예요. 이렇게 같은 부름에 객체마다 다르게 반응하는 성질을 다형성이라고 해요.

## 용어
- **인터페이스**: 메서드 이름과 입력·결과만 정한 약속이에요.
- **구현(`implements`)**: 클래스가 인터페이스의 약속을 실제 코드로 채우는 것이에요.
- **추상 메서드**: 본문 없이 이름과 모양만 적은 메서드예요. 중괄호 대신 세미콜론으로 끝나요.
- **`default` 메서드**: 인터페이스 안에 미리 본문을 적어 둔 메서드예요. 구현 클래스가 그대로 쓰거나 바꿔 쓸 수 있어요.
- **다형성**: 같은 메서드 호출이 실제 객체에 따라 다르게 동작하는 성질이에요.
- **재정의(`@Override`)**: 물려받은 메서드를 구현 클래스에서 다시 쓰는 것이에요.

## 언제 보게 되나
- 서비스 코드가 저장소나 외부 API를 인터페이스 타입으로 받아 쓰는 구조에서 만나요.
- 테스트에서 진짜 구현 대신 가짜(Mock) 구현을 끼워 넣는 코드에서도 볼 수 있어요.', '## 예제로 보는 구성
- `isCorrect(String)`: 추상 메서드라 구현마다 본문을 채운다. 추상 메서드가 하나뿐이라 `Grader`는 함수형 인터페이스이기도 하다. 그래서 `Grader.exact`가 람다로 구현을 만들어 돌려줄 수 있다.
- `score(String)`: `default` 메서드라 구현 클래스가 아무것도 안 해도 "정답 10점, 오답 0점"을 얻는다. `KeywordGrader`는 핵심 단어 비율로 부분 점수를 주도록 재정의했다.
- `exact(String)`: `static` 메서드다. 인터페이스 이름으로 부르며(`Grader.exact(...)`), 구현 클래스를 바깥에 드러내지 않고 객체를 만들어 준다.
- `QuizSession`: 필드 타입이 `Grader`다. 어떤 구현을 받을지는 생성자에 넘기는 쪽이 정한다.

## 순서
1. 쓰는 쪽에 필요한 동작만 골라 인터페이스로 선언한다.
2. 구현 클래스가 `implements`로 메서드를 채운다. 인터페이스 메서드는 `public`이므로 구현도 `public`이어야 한다.
3. 쓰는 쪽은 인터페이스 타입으로 받아 메서드를 부른다. 실행 중에 실제 객체의 메서드가 골라진다.

## 주의
- 구현 클래스가 추상 메서드를 하나라도 채우지 않으면 그 클래스는 `abstract`로 선언해야 하고, 객체를 만들 수 없다.
- 인터페이스 필드는 자동으로 `public static final` 상수다. 인스턴스마다 다른 상태를 둘 곳이 아니다.
- 두 인터페이스가 같은 이름의 `default` 메서드를 주면, 구현 클래스는 그 메서드를 직접 재정의해 충돌을 풀어야 한다.', '## 계약으로서의 인터페이스
인터페이스의 가치는 의존 방향을 바꾸는 데 있다. `QuizSession`은 `Grader`라는 약속에만 기대므로, 채점 방식이 늘어나도 `QuizSession`은 다시 컴파일하지 않는다. 서로 다른 팀이나 모듈이 상대 구현을 기다리지 않고 동시에 작업할 수 있는 것도 이 덕분이다. 반대로 약속을 공개한 뒤에는 메서드 이름, 매개변수, 의미를 바꾸기 어렵다. 쓰는 쪽에 꼭 필요한 메서드만 담아 작게 시작하기를 권한다.

## 계약을 늘리는 방법
이미 구현이 많은 인터페이스에 기능을 더할 때는 추상 메서드 대신 `default` 메서드를 넣으면 기존 구현이 그대로 컴파일된다. 다만 default 구현은 모든 구현 클래스의 사정을 모른 채 쓰이므로, 기존 구현의 불변식을 깨지 않는 동작만 넣는 편이 안전하다.

## 추상 클래스와 고르기
구현끼리 공유할 상태(필드)나 생성자 로직이 있으면 추상 클래스가 맞고, 서로 관계없는 클래스들이 같은 역할을 하게 하려면 인터페이스가 맞다. 클래스는 하나만 상속할 수 있지만 인터페이스는 여러 개 구현할 수 있다는 점도 기준이 된다.

## 나누지 않아도 될 때
구현이 하나뿐이고 바깥에 공개하지 않으며 테스트에서 바꿔 끼울 필요도 없다면, 인터페이스를 미리 만들어 두는 것은 이득 없이 파일만 늘린다. 두 번째 구현이나 경계가 생길 때 추출해도 늦지 않다.',
 'import java.util.List;

interface Grader {
    boolean isCorrect(String answer);                    // 약속: 본문 없이 모양만

    default int score(String answer) {                   // 공통 동작은 default로
        return isCorrect(answer) ? 10 : 0;
    }

    static Grader exact(String expected) {               // 구현을 감추는 static 팩토리
        return answer -> expected.equals(answer.trim());
    }
}

class KeywordGrader implements Grader {
    private final List<String> keywords;

    KeywordGrader(List<String> keywords) { this.keywords = keywords; }

    @Override
    public boolean isCorrect(String answer) {
        return keywords.stream().allMatch(answer::contains);
    }

    @Override
    public int score(String answer) {                    // default도 필요하면 재정의
        long hit = keywords.stream().filter(answer::contains).count();
        return (int) (10 * hit / keywords.size());
    }
}

class QuizSession {
    private final Grader grader;                         // 인터페이스 타입에만 의존

    QuizSession(Grader grader) { this.grader = grader; }

    String submit(String answer) {
        String result = grader.isCorrect(answer) ? "정답" : "오답";
        return result + " (" + grader.score(answer) + "점)";
    }
}

class GraderDemo {
    public static void main(String[] args) {
        List<QuizSession> sessions = List.of(
                new QuizSession(Grader.exact("record")),
                new QuizSession(new KeywordGrader(List.of("불변", "접근자"))));
        for (QuizSession s : sessions) {
            System.out.println(s.submit("record"));      // 같은 호출, 구현마다 다른 결과
        }
        // 정답 (10점) → 오답 (0점)
        System.out.println(sessions.get(1).submit("불변이고 접근자가 생긴다")); // 정답 (10점)
        System.out.println(sessions.get(1).submit("불변이다"));              // 오답 (5점)
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/javase/tutorial/java/IandI/createinterface.html'),

-- data/seed/concepts/java/java-time.md
('날짜와 시간 API (java.time)', 'java', 'BEGINNER',
 '`java.time`(Java 8+)은 날짜, 시각, 시점, 기간을 뜻에 따라 다른 타입으로 나눠 다루는 API다. `LocalDate`·`LocalDateTime`·`Instant`·`ZonedDateTime`·`Duration`·`Period` 모두 바뀌지 않는 객체라, 계산하면 새 객체를 돌려준다.',
 'java.time은 달력, 손목시계, 세계 시계, 타이머를 한데 모은 도구 상자예요. "복습할 날짜", "분석에 걸린 시간"처럼 필요한 것에 맞는 도구를 골라 써요.', '`LocalDate.now(clock)`으로 오늘을 얻고 `plusDays`·`with(TemporalAdjusters.next(...))`로 새 날짜를 계산한다. 날짜 사이는 `Period`·`ChronoUnit.DAYS.between`, 시점 사이는 `Duration.between`으로 재고, 시점을 지역 시각으로 보여 줄 때만 `atZone`을 쓴다.', 'java.time은 "언제인가"를 시점(`Instant`)과 지역 시각(`Local*`), 그 둘을 잇는 시간대·오프셋으로 나눠 의미가 섞이는 버그를 타입으로 막는다. 대신 어떤 값을 어떤 타입으로 저장하고 어디서 시간대를 붙일지 정하는 일은 설계자가 해야 한다.',
 '## 핵심
- 달력 날짜만 필요하면 `LocalDate`, 벽시계 날짜와 시각이면 `LocalDateTime`, 세계 어디서나 같은 한 순간이면 `Instant`, 특정 지역의 시각이면 `ZonedDateTime`을 쓴다.
- 길이를 나타내는 타입은 둘이다. `Duration`은 초·나노초 단위의 정확한 길이, `Period`는 "1개월 3일"처럼 달력 단위의 길이다.
- 월은 1부터 12까지 센다. `LocalDate.of(2026, 11, 17)`은 11월 17일이다.
- "지금"은 `Clock`에서 얻을 수 있다. `LocalDate.now(clock)`처럼 시계를 넘기면 테스트에서 시각을 고정할 수 있다.

## 주의
- 모든 타입이 불변이라 `today.plusDays(3)`의 결과를 변수에 받지 않으면 아무 일도 일어나지 않는다.
- 인자 없는 `LocalDateTime.now()`는 JVM 기본 시간대를 따른다. 서버마다 시간대 설정이 다르면 같은 코드가 다른 날짜를 만든다. 시간대나 `Clock`을 명시하는 편이 안전하다.',
 '책상 위에 탁상 달력, 벽시계, 세계 시계, 스톱워치가 있다고 해 볼게요. 다음 복습 날짜를 적을 때는 달력만 보면 되고, 해외 친구와 통화 시간을 맞출 때는 세계 시계가 필요하고, 분석이 얼마나 걸렸는지 잴 때는 스톱워치를 써요. java.time도 이렇게 쓰임새마다 다른 타입을 줘요.

예제의 `ReviewCalendar`에서는
- `LocalDate`(달력)로 오늘과 3일 뒤 복습 날짜, 다음 월요일 주간 퀴즈 날짜를 구해요.
- `Period`로 가입한 날부터 며칠이 지났는지 세요.
- `Duration`(스톱워치)으로 분석에 걸린 시간을 밀리초로 재요.
- `ZonedDateTime`(세계 시계)으로 같은 순간을 서울과 뉴욕 시각으로 보여 줘요.

날짜 객체는 한 번 만들면 바뀌지 않아요. `plusDays(3)`은 원래 날짜를 고치는 게 아니라 3일 뒤 날짜를 새로 만들어 줘요. 그래서 결과를 변수에 꼭 받아야 해요.

## 용어
- **불변**: 한 번 만든 객체의 값이 바뀌지 않는다는 뜻이에요.
- **시간대**: "Asia/Seoul"처럼 지역마다 정해진 시각 규칙이에요. 서머타임 같은 변화도 담고 있어요.
- **오프셋**: "+09:00"처럼 세계 표준시(UTC)와 몇 시간 차이 나는지 적은 값이에요.
- **UTC**: 세계 시각의 기준이 되는 시간이에요. 서울은 UTC보다 9시간 빨라요.
- **`Clock`**: "지금이 언제인지" 알려 주는 객체예요. 테스트에서는 멈춘 시계를 넣을 수 있어요.
- **포매터**: 날짜를 "2026-12-06 10:30" 같은 글자로 바꾸는 도구예요.

## 언제 보게 되나
- 가입일, 작성일, 복습 예정일처럼 날짜가 들어가는 도메인 객체의 필드에서 만나요.
- 처리 시간을 로그에 남기거나, 화면에 날짜를 보기 좋게 표시하는 코드에서도 볼 수 있어요.', '## 예제 흐름
1. `Clock.fixed(Instant.parse("2026-12-06T01:30:00Z"), SEOUL)`로 멈춘 시계를 만든다. 실행할 때마다 같은 결과가 나와 테스트에 쓰기 좋다.
2. 같은 시계에서 `Instant.now(clock)`(한 시점), `LocalDateTime.now(clock)`(서울 벽시계 10:30), `LocalDate.now(clock)`(오늘)을 얻는다.
3. `today.plusDays(3)`은 새 날짜를 돌려준다. 바로 다음 줄의 `today.plusDays(100)`은 결과를 버렸으므로 `today`는 그대로다.
4. `today.with(TemporalAdjusters.next(DayOfWeek.MONDAY))`는 "다음 월요일" 같은 달력 규칙을 표현한다.
5. `Period.between(joined, today)`는 년·월·일로 나눈 길이(`P19D`), `ChronoUnit.DAYS.between`은 총 일수(19)다.
6. `Duration.between(requested, now)`는 두 시점 사이의 정확한 길이다. `toMillis()`로 밀리초를 꺼낸다.
7. `now.atZone(...)`으로 한 시점을 지역 시각으로 바꾸고, `DateTimeFormatter`로 글자로 만든다.

## 메서드 이름 규칙
예제에 나온 메서드만 모아 봐도 앞말이 역할을 알려 준다. `LocalDate.of`·`Instant.parse`처럼 객체를 새로 만드는 쪽은 정적 메서드이고, `plusDays`·`minusMillis`는 값을 옮긴 새 객체를, `with(...)`는 한 부분만 갈아 끼운 새 객체를 돌려준다. `atZone`은 시점에 시간대를 붙여 다른 타입을 만들고, `toMillis`는 값을 다른 표현으로 꺼낸다. 이 앞말은 패키지 전체에서 같은 뜻으로 쓰이므로 처음 보는 메서드도 짐작하기 쉽다.

## 주의
- `DateTimeFormatter`는 불변이라 상수로 만들어 여러 스레드가 함께 써도 된다.
- 문서에 따로 적힌 경우가 아니면 이 패키지의 메서드는 `null` 인자를 받지 않고 `NullPointerException`을 던진다. 값이 없을 수 있는 날짜는 호출 전에 걸러 낸다.
- 옛 `java.util.Date`와 만나는 지점에서는 `date.toInstant()`·`Date.from(instant)`로 바꾸고, 안쪽 코드는 java.time 타입만 쓰는 편이 좋다.', '## 의미별로 나눈 타입
옛 `Date`는 이름과 달리 시점 하나를 담으면서 출력할 때는 기본 시간대를 섞어 썼다. java.time은 이것을 갈라, 시점(`Instant`)과 지역 시각(`LocalDateTime`), 그리고 둘을 잇는 규칙(`ZoneId`, `ZoneOffset`)을 별도 타입으로 만들었다. 시간대 없이 시점을 계산하려 하면 컴파일러가 막으므로, "서버 시간대가 바뀌자 날짜가 하루 밀렸다" 같은 버그를 타입 수준에서 줄인다.

## 저장과 표시의 경계
- 언제 일어났는지 기록하는 값(분석 요청 시각, 로그)은 시점으로 다루고, 사람에게 보여 줄 때만 사용자 시간대로 바꾸기를 권한다.
- "매일 오전 9시 알림", "생일"처럼 지역의 벽시계 의미가 본질인 값은 `LocalTime`·`LocalDate`로 두고, 실행할 때 시간대를 붙인다.
- 저장소가 시간대 이름을 담지 못하고 오프셋만 담을 수 있다면 `OffsetDateTime`이 경계용 타입이 된다. 오프셋은 서머타임 규칙을 모르므로 미래 시각 계산에는 `ZoneId`가 필요하다.

## 서머타임이 있는 지역의 계산
`ZonedDateTime`에서 `plusDays(1)`은 "다음 날 같은 벽시계 시각"이고, `plusHours(24)`는 "정확히 24시간 뒤"다. 서머타임이 바뀌는 날에는 두 결과가 한 시간 어긋난다. 사용자의 일정에는 달력 단위(`Period`, `plusDays`), 타임아웃이나 측정에는 정확한 길이(`Duration`)를 쓰는 식으로 의도에 맞춰 고른다.

## 시계를 주입하는 이유
`now()`를 곳곳에서 직접 부르면 시각에 따라 결과가 달라지는 코드를 테스트할 방법이 없다. `Clock`을 생성자로 받아 쓰면 운영에서는 시스템 시계를, 테스트에서는 예제처럼 고정 시계를 넣을 수 있다.',
 'import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;

class ReviewCalendar {
    static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm XXX");

    public static void main(String[] args) {
        // 테스트에서도 같은 결과가 나오게 "지금"을 고정한 시계
        Clock clock = Clock.fixed(Instant.parse("2026-12-06T01:30:00Z"), SEOUL);

        Instant now = Instant.now(clock);                         // 시간대 없는 한 시점
        LocalDateTime seoulNow = LocalDateTime.now(clock);        // 서울 벽시계: 2026-12-06T10:30
        LocalDate today = LocalDate.now(clock);

        LocalDate nextReview = today.plusDays(3);                 // 새 객체를 돌려준다
        today.plusDays(100);                                      // 결과를 버리면 today는 그대로
        LocalDate weeklyQuiz = today.with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        System.out.println(seoulNow + " / 복습 " + nextReview + " / 주간 퀴즈 " + weeklyQuiz);
        // 2026-12-06T10:30 / 복습 2026-12-09 / 주간 퀴즈 2026-12-07

        LocalDate joined = LocalDate.of(2026, 11, 17);            // 월은 1부터 센다
        Period sinceJoin = Period.between(joined, today);         // 달력 단위 길이
        long days = ChronoUnit.DAYS.between(joined, today);       // 총 일수
        System.out.println(sinceJoin + " = " + days + "일");      // P19D = 19일

        Instant requested = now.minusMillis(2_350);
        Duration took = Duration.between(requested, now);         // 정확한 길이
        System.out.println("분석 소요 " + took.toMillis() + "ms"); // 2350ms

        ZonedDateTime inNewYork = now.atZone(ZoneId.of("America/New_York"));
        System.out.println(now.atZone(SEOUL).format(FMT) + " = " + inNewYork.format(FMT));
        // 2026-12-06 10:30 +09:00 = 2026-12-05 20:30 -05:00
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/time/package-summary.html'),

-- data/seed/concepts/java/junit5.md
('JUnit 테스트 기본 (@Test·@BeforeEach·단언)', 'java', 'BEGINNER',
 'JUnit(Jupiter) 테스트 클래스는 `@Test` 메서드와 `@BeforeEach`·`@AfterEach` 같은 생명주기 메서드로 이루어진다. 이 메서드들은 public일 필요가 없지만 private이면 안 되고 값을 반환하지 않는다.',
 'JUnit은 내가 만든 코드가 맞게 동작하는지 대신 확인해 주는 채점기예요. 확인할 내용을 `@Test` 메서드에 적고, 매번 필요한 준비는 `@BeforeEach` 메서드에 적어요.', '`@Test` 메서드와 `@BeforeAll`·`@BeforeEach`·`@AfterEach`·`@AfterAll` 생명주기 메서드는 private·abstract가 아니어야 하고 값을 반환하지 않는다(`@TestFactory`만 예외). 상위 클래스·인터페이스에서 물려받은 메서드도 실행된다.', 'JUnit은 테스트 클래스와 메서드에 public을 요구하지 않는다. 대신 상위 클래스에서 물려받은 테스트·필드도 하위 클래스에 적용되므로 상속 구조가 실행 범위를 넓힌다는 점을 감안해야 한다.',
 '## 핵심
- `@Test`가 붙은 메서드가 테스트 메서드이고, `@BeforeAll`·`@BeforeEach`·`@AfterEach`·`@AfterAll`이 붙은 메서드가 생명주기 메서드다.
- 테스트 메서드와 생명주기 메서드는 abstract이면 안 되고 값을 반환하지 않는다. 값을 반환해야 하는 `@TestFactory` 메서드만 예외다.
- 테스트 클래스·테스트 메서드·생명주기 메서드는 public일 필요가 없지만 private이면 안 된다.
- 이 메서드들은 그 클래스에 직접 선언해도 되고, 상위 클래스나 인터페이스에서 물려받아도 된다.

## 주의
- 특별한 이유가 없으면 `public`을 빼고 package-private으로 두기를 권한다.
- 문서의 표준 테스트 클래스 예제에서 `@BeforeAll`·`@AfterAll` 메서드는 static으로 선언되어 있다. 이 모양을 따르기를 권한다.
- 결과 확인은 보통 `assertEquals(기대값, 실제값)`처럼 기대값을 앞에 두는 편이 실패 메시지를 읽기 쉽다.',
 '시험지를 채점하는 선생님을 떠올려 보세요. 정답표가 있으면 답안지가 몇 장이든 빠르게 채점할 수 있어요. 테스트 코드는 이 정답표예요. 확인할 내용 하나를 `@Test` 메서드 하나에 적어 두면 JUnit이 실행해 보고 성공인지 실패인지 알려 줘요.

채점 전에 매번 책상을 정리하듯, 테스트마다 필요한 준비는 `@BeforeEach` 메서드에, 정리는 `@AfterEach` 메서드에 적어요. 테스트 메서드는 `void`로 만들고 `public`은 붙이지 않아도 돼요. 단 `private`으로 만들면 안 돼요.

## 용어
- 테스트 메서드: `@Test`가 붙은 메서드예요. 하나가 확인 항목 하나예요.
- 생명주기 메서드: `@BeforeEach`·`@AfterEach`처럼 테스트 앞뒤에 준비·정리를 맡는 메서드예요.
- 단언(assertion): `assertEquals`처럼 "이 값이어야 한다"고 확인하는 문장이에요.
- void: 돌려주는 값이 없다는 뜻이에요.
- public·private: 다른 곳에서 볼 수 있는지 정하는 표시(접근 제어자)예요. public은 모두에게 열려 있고 private은 그 클래스 안에서만 보여요.
- package-private: 접근 제어자를 아무것도 붙이지 않은 상태예요.

## 언제 보게 되나
- 프로젝트의 `src/test/java` 폴더에서 `@Test`가 붙은 클래스를 보게 돼요.', '## 핵심
- 테스트 메서드와 생명주기 메서드는 abstract가 아니어야 하고 값을 반환하지 않는다. `@TestFactory`만 값을 반환해야 한다.
- 접근 제어: 클래스와 메서드는 public이 아니어도 되지만 private이면 안 된다. 다른 패키지의 클래스가 이 테스트 클래스를 상속하거나 모듈 경로에서 테스트하는 등 기술적인 이유가 있을 때만 public을 붙이기를 권한다.
- `@Disabled("이유")`를 붙인 테스트는 건너뛴다. `assumeTrue(조건)`의 조건이 거짓이면 그 테스트는 실패가 아니라 중단(aborted)으로 끝나고 뒤의 코드는 실행되지 않는다.
- `assertThrows(예외.class, () -> 코드)`로 코드가 그 예외를 던지는지 확인한다.

## 순서
- `@BeforeAll`(static) → 테스트마다 [`@BeforeEach` → `@Test` → `@AfterEach`] → `@AfterAll`(static) 순으로 놓는 것이 표준 테스트 클래스의 모양이다.
- 준비를 `@BeforeEach`에 모아 두면 각 테스트가 다른 테스트에 기대지 않고 같은 출발점에서 시작하게 만들기 쉽다.

## 주의
- 테스트 메서드에서 값을 반환하도록 선언하지 않는다. 결과는 반환 대신 단언으로 확인한다.
- 상위 클래스의 `@Test` 메서드는 하위 클래스가 재정의하지 않는 한 하위 클래스에서도 실행된다. 공통 테스트를 상위 클래스에 둘 때 이 점을 확인한다.', 'JUnit은 테스트 클래스·테스트 메서드·생명주기 메서드에 public을 요구하지 않고 private만 막는다. 그래서 테스트 코드에서 불필요한 `public`을 걷어 낼 수 있고, 문서도 기술적인 이유가 없으면 public을 생략하기를 권한다. public이 필요한 경우는 다른 패키지에서 이 테스트 클래스를 상속하거나 자바 모듈 시스템의 모듈 경로에서 테스트할 때다.

상속은 편리함과 위험을 함께 준다. 테스트 클래스의 필드와 테스트·생명주기 메서드는 상속되므로, 상위 클래스의 `@TempDir` 필드나 `@Test` 메서드는 하위 클래스에서도 항상 적용된다. 특히 다른 패키지에 있는 상위 클래스의 package-private `@Test` 메서드는 하위 클래스가 재정의할 수 없으므로 하위 클래스에서 항상 적용된다. 공통 테스트를 상위 클래스로 뽑을 때는 접근 제어자로 재정의 가능 여부를 정해 두기를 권한다.

작성 형태도 고를 수 있다. 상태가 필요 없는 테스트 클래스는 자바 record로 쓸 수 있다. Kotlin에서는 static 생명주기 메서드를 `companion object`에 `@JvmStatic`으로 두고, `suspend` 테스트는 JUnit이 `runBlocking`으로 실행한다. 지연을 건너뛰거나 가상 시간을 다뤄야 하면 일반 `@Test` 안에서 `kotlinx-coroutines-test`의 `runTest`를 쓰는 편이 낫다.',
 'import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

class CartTest {                          // public 없이 package-private

    private List<Integer> cart;

    @BeforeAll
    static void initAll() {               // 표준 예제처럼 static
        System.out.println("전체 시작");
    }

    @BeforeEach
    void init() {                         // 테스트마다 같은 출발점
        cart = new ArrayList<>();
        cart.add(1000);
    }

    @Test
    void addItem() {                      // void, private 아님
        cart.add(2500);
        int total = cart.stream().mapToInt(Integer::intValue).sum();
        assertEquals(3500, total);        // (기대값, 실제값)
    }

    @Test
    void outOfRange() {
        assertThrows(IndexOutOfBoundsException.class, () -> cart.get(5));
    }

    @Test
    void onlyOnCi() {
        assumeTrue(System.getenv("CI") != null); // 거짓이면 실패가 아니라 중단
        assertEquals(1, cart.size());
    }

    @Test
    @Disabled("할인 규칙 확정 전")
    void discount() { }

    @AfterEach
    void tearDown() {
        cart.clear();
    }

    @AfterAll
    static void tearDownAll() {
        System.out.println("전체 끝");
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.junit.org/current/writing-tests/test-classes-and-methods.html'),

-- data/seed/concepts/java/lambda-functional-interface.md
('람다와 함수형 인터페이스', 'java', 'JUNIOR',
 '람다식은 추상 메서드가 하나뿐인 인터페이스(함수형 인터페이스)를 클래스 선언 없이 그 자리에서 구현하는 짧은 문법이다. "무엇을 고를지", "어떻게 바꿀지" 같은 동작을 값처럼 메서드에 넘길 수 있게 해 준다.',
 '람다는 "이런 것만 골라 줘", "이렇게 바꿔 줘" 같은 짧은 지시 쪽지예요. 쪽지를 메서드에 건네면, 메서드는 자기 일을 하다가 필요한 순간에 쪽지대로 해 줘요.', '`Predicate<Concept> weak = c -> c.wrongCount() >= threshold;`처럼 함수형 인터페이스 변수에 람다를 담아 넘긴다. `and`·`negate`로 조건을 조합하고, 직접 만든 인터페이스에는 `@FunctionalInterface`를 붙인다. 바깥 지역 변수는 사실상 final일 때만 읽을 수 있다.', '람다는 동작을 매개변수화해 순회와 정책을 분리한다. 람다 자체에는 고정 타입이 없고 자리에 따라 정해지므로 표현은 간결하지만, 오버로딩이 겹치거나 checked 예외를 던져야 할 때는 대상 타입이 발목을 잡는다.',
 '## 핵심
- 모양은 `(매개변수) -> 식` 또는 `(매개변수) -> { 문장들 }`이다. 매개변수가 하나면 괄호를, 타입이 추론되면 타입을 생략할 수 있다.
- 람다의 타입은 람다가 놓인 자리가 기대하는 함수형 인터페이스로 정해진다. 같은 람다라도 `Predicate` 자리에 놓이면 `Predicate`가 된다.
- 자주 쓰는 모양은 `java.util.function`에 준비되어 있다. 참·거짓 판단은 `Predicate<T>`, 변환은 `Function<T, R>`, 소비는 `Consumer<T>`, 공급은 `Supplier<T>`다.
- 이미 있는 메서드를 그대로 넘길 때는 `Concept::wrongCount`, `log::add`, `ArrayList::new` 같은 메서드 참조로 더 줄일 수 있다.

## 주의
- 람다 안에서 쓰는 바깥 지역 변수는 final이거나, 선언 뒤 다시 대입하지 않는 "사실상 final"이어야 한다.
- 본문이 여러 줄로 길어지면 이름 있는 메서드로 빼고 메서드 참조로 넘기는 편이 읽기 쉽다.',
 '도서관 사서에게 쪽지를 건넨다고 생각해 보세요. 사서는 책장을 처음부터 끝까지 훑는 일을 늘 같은 방식으로 해요. 우리는 쪽지에 "자바 책만", "제목만 적어 줘" 같은 조건만 적어 건네요. 조건이 바뀌어도 사서의 훑는 방식은 그대로고, 쪽지만 바꾸면 돼요.

예제의 `pickForReview` 메서드가 사서예요. 개념 목록을 처음부터 끝까지 훑어 이름을 모으는 일은 늘 같아요. 대신 "어떤 개념을 고를지"는 쪽지(`Predicate`)로 받아요.
- `weak.and(notJava)` 쪽지를 주면 2번 이상 틀렸고 자바가 아닌 개념만 골라요.
- `weak.negate()` 쪽지를 주면 틀린 횟수가 2번보다 적은 개념만 골라요.

`c -> c.wrongCount() >= threshold`가 쪽지 하나예요. 화살표 왼쪽 `c`는 받은 개념, 오른쪽은 고를지 말지 판단하는 식이에요.

## 용어
- **람다식**: 화살표(`->`)로 쓰는 짧은 함수예요. 왼쪽은 받는 값, 오른쪽은 할 일이에요.
- **인터페이스**: "이런 메서드가 있어야 해요"라고 정한 약속이에요.
- **함수형 인터페이스**: 채워야 할 메서드가 딱 하나인 인터페이스예요. 람다는 이 인터페이스의 구현이 돼요.
- **메서드 참조**: `Concept::name`처럼 이미 있는 메서드를 가리키는 짧은 표현이에요.
- **스트림**: 목록을 흘려 보내며 고르고 바꾸는 도구예요. 예제 끝의 `sorted`, `map`, `forEach`가 스트림이에요.

## 언제 보게 되나
- 스트림의 `filter`, `map`, `forEach` 괄호 안에서 만나요.
- 정렬 기준(`Comparator`)을 만들거나, 나중에 실행할 동작(콜백)을 넘기는 코드에서도 볼 수 있어요.', '## 예제로 보는 쓰임
1. `weak`, `notJava`는 `Predicate<Concept>` 변수다. `weak.and(notJava)`는 두 조건을 모두 만족해야 참인 새 `Predicate`를, `weak.negate()`는 결과를 뒤집은 새 `Predicate`를 만든다.
2. `pickForReview(List<Concept>, Predicate<Concept>)`는 훑기와 이름 모으기만 구현하고 고르는 규칙은 인자로 받는다. 규칙을 바꿔 두 번 불러도 메서드는 하나다.
3. `ScoreRule`은 직접 만든 함수형 인터페이스다. 매개변수가 둘이라 `(correct, total) -> ...`처럼 괄호로 감싼다.
4. `label`은 개념을 "이름(틀린 횟수)" 글자로 바꾸는 `Function<Concept, String>`이고, `remember`는 `log::add`로 만든 `Consumer<String>`이다. `log.add`는 `boolean`을 돌려주지만 반환값이 없는 `Consumer` 자리에도 놓일 수 있고, 반환값은 버려진다.
5. `ArrayList::new`는 생성자 참조로, `Supplier<List<String>>`의 `get()`을 부를 때마다 새 리스트를 만든다.

## 메서드 참조 네 가지
- 정적 메서드: `Integer::parseInt`
- 특정 객체의 메서드: `log::add`
- 임의 객체의 메서드(첫 인자가 그 객체): `Concept::wrongCount`
- 생성자: `ArrayList::new`

## 주의
- 예제의 `threshold = 3;` 주석을 풀면, 람다가 쓰는 변수가 더는 사실상 final이 아니어서 컴파일 오류가 난다. 값을 바꿔 가며 모으고 싶다면 반환값으로 결과를 받는 구조로 바꾼다.
- `@FunctionalInterface`를 붙이면 추상 메서드가 둘 이상일 때 컴파일 오류로 알려 준다. `default`·`static` 메서드는 개수에 들어가지 않는다.
- 람다 안의 `this`는 람다를 둘러싼 객체를 가리킨다. 익명 클래스 안의 `this`가 익명 클래스 자신을 가리키는 것과 다르다.', '## 동작의 매개변수화
람다의 설계 목적은 "어떻게 순회하는가"와 "무엇을 하는가"를 떼어 내는 것이다. 예제의 `pickForReview`처럼 순회 코드를 한 번만 쓰고 고르는 규칙은 인자로 받으면, 조건이 늘어도 메서드를 복제하지 않는다. 스트림 API 전체가 이 아이디어 위에 서 있다.

## 대상 타입 추론의 대가
람다는 놓인 자리에서 타입을 얻으므로, 대상 타입을 알 수 없는 곳(예: `Object` 변수, `var`)에는 그대로 쓸 수 없다. 같은 이름의 메서드가 `Function`과 `Consumer`를 각각 받도록 오버로딩되어 있으면 람다 모양에 따라 모호성 오류가 날 수 있다. 공개 API를 설계할 때는 함수형 인터페이스를 받는 오버로드를 겹치게 만들지 않는 편이 좋다.

## 표준 인터페이스와 직접 만든 인터페이스
`Predicate<Concept>`처럼 표준 타입은 `and`·`or`·`negate`·`andThen` 같은 조합 메서드를 공짜로 준다. 반면 `ScoreRule.score(correct, total)`처럼 도메인 이름이 드러나야 의미가 읽히는 동작이라면 직접 선언한 인터페이스가 낫다. 매개변수 순서가 헷갈리기 쉬운 `BiFunction<Integer, Integer, Integer>`보다 이름 붙은 메서드가 실수를 줄인다.

## 한계
- 표준 함수형 인터페이스의 메서드는 checked 예외를 선언하지 않는다. `IOException`을 던지는 메서드를 람다 안에서 부르려면 안에서 잡아 unchecked 예외로 바꾸거나, `throws`를 선언한 인터페이스를 직접 만들어야 한다.
- 람다는 이름이 없어 스택 트레이스에서 위치를 찾기 어렵다. 로직이 복잡해지면 이름 있는 메서드로 빼서 메서드 참조로 넘기기를 권한다.',
 'import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

record Concept(String name, String category, int wrongCount) { }

@FunctionalInterface                                     // 추상 메서드가 하나인지 컴파일러가 확인
interface ScoreRule {
    int score(int correct, int total);
}

class LambdaDemo {
    // 훑으며 이름을 모으는 일은 한 번만 쓰고, 고르는 규칙만 인자로 받는다
    static List<String> pickForReview(List<Concept> concepts, Predicate<Concept> rule) {
        List<String> names = new ArrayList<>();
        for (Concept c : concepts) {
            if (rule.test(c)) {
                names.add(c.name());
            }
        }
        return names;
    }

    public static void main(String[] args) {
        List<Concept> concepts = List.of(
                new Concept("트랜잭션", "spring", 4),
                new Concept("인덱스", "database", 1),
                new Concept("record", "java", 3));

        int threshold = 2;                               // 사실상 final: 다시 대입하지 않는다
        Predicate<Concept> weak = c -> c.wrongCount() >= threshold;
        Predicate<Concept> notJava = c -> !c.category().equals("java");

        System.out.println(pickForReview(concepts, weak.and(notJava))); // [트랜잭션]
        System.out.println(pickForReview(concepts, weak.negate()));     // [인덱스]
        // threshold = 3;                                // 이 줄을 넣으면 위 람다가 컴파일 오류

        ScoreRule percent = (correct, total) -> correct * 100 / total;
        System.out.println(percent.score(7, 10) + "점"); // 70점

        Supplier<List<String>> fresh = ArrayList::new;   // 생성자 참조
        List<String> log = fresh.get();
        Function<Concept, String> label = c -> c.name() + "(" + c.wrongCount() + ")";
        Consumer<String> remember = log::add;            // 특정 객체의 메서드 참조
        concepts.stream()
                .sorted(Comparator.comparingInt(Concept::wrongCount).reversed())
                .map(label)
                .forEach(remember);
        System.out.println(log);                         // [트랜잭션(4), record(3), 인덱스(1)]
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/javase/tutorial/java/javaOO/lambdaexpressions.html'),

-- data/seed/concepts/java/lombok.md
('Lombok (@Getter·@Data·생성자 애너테이션)', 'java', 'JUNIOR',
 'Lombok의 @Data는 getter·setter·toString·equals·hashCode·생성자 같은 상용구 코드를 컴파일할 때 대신 만들어 주는 애너테이션이다. 클래스는 짧아지지만 무엇이 생기는지 알고 써야 한다.',
 'Lombok은 클래스 위에 스티커 한 장(@Data)을 붙이면 값을 꺼내고 넣는 메서드 같은 반복 코드를 대신 써 주는 도구예요. 코드는 짧아지지만 보이지 않는 메서드가 생긴다는 점을 기억해야 해요.', '`@Data`는 모든 필드의 getter, final이 아닌 필드의 setter, 필드 기반 toString·equals·hashCode, final 필드를 받는 생성자를 만든다. 옵션은 `@ToString`·`@Getter` 등을 따로 붙여 조정한다.', '@Data는 POJO·빈의 상용구를 한 줄로 없애는 대신 모든 필드를 setter와 equals에 노출한다. 바꿀 필요 없는 값 묶음이면 언어 기능인 record가, 세밀한 통제가 필요하면 개별 애너테이션이 대안이다.',
 '## 핵심
- `@Data`는 `@ToString`, `@EqualsAndHashCode`, 모든 필드의 `@Getter`, final이 아닌 필드의 `@Setter`, `@RequiredArgsConstructor`를 한 번에 붙인 것과 같다.
- 생성되는 생성자는 final 필드 전부와, 초기값 없이 `@NonNull`이 붙은 필드를 받는다. 직접 쓴 생성자가 하나라도 있으면 생성자는 만들지 않는다.
- 만들어지는 getter·setter는 모두 public이다. 범위를 바꾸려면 필드나 클래스에 `@Getter`·`@Setter`를 `AccessLevel`과 함께 따로 붙인다.
- equals·hashCode·toString은 클래스의 필드를 사용한다. transient 필드는 equals·hashCode에서 빠지고, static 필드는 모든 생성 메서드에서 빠진다.

## 주의
- `@Data`에는 `exclude`·`callSuper` 같은 옵션을 줄 수 없다. 옵션이 필요하면 `@ToString(exclude = ...)`처럼 해당 애너테이션을 따로 붙인다.
- 같은 이름·같은 매개변수 개수의 메서드가 이미 있으면 Lombok은 경고 없이 그 메서드를 만들지 않는다. `equals(MyType o)`처럼 타입이 달라도 마찬가지다.
- 비밀번호 같은 필드가 있는 클래스는 toString에서 빼 두기를 권한다. 기본 toString에는 필드 값이 함께 찍힌다.',
 '회원 정보를 담는 클래스를 만들 때마다 값을 꺼내는 메서드, 값을 넣는 메서드, 비교·출력 메서드를 손으로 쓰면 지루하고 실수도 생겨요. Lombok은 이런 반복 코드를 대신 써 주는 도우미예요. 서류 양식에 도장 하나를 찍으면 정해진 칸이 한꺼번에 채워지는 것처럼, 클래스 위에 `@Data` 한 줄을 붙이면 필요한 메서드가 만들어져요.

다만 만들어진 메서드는 소스 파일에 보이지 않아요. 그래서 `getEmail()`을 부르는 코드가 있는데 클래스 안에 그 메서드가 안 보이면, 클래스 위의 Lombok 애너테이션을 먼저 확인해 보세요.

## 용어
- 애너테이션: `@Data`처럼 `@`로 시작해 코드에 붙이는 표시예요. 도구가 이 표시를 보고 일을 해요.
- getter·setter: 필드 값을 꺼내는 `getXxx()`, 값을 바꾸는 `setXxx()` 메서드예요.
- 상용구 코드: 클래스마다 거의 똑같이 반복되는 코드를 말해요.
- final 필드: 한 번 정하면 바꿀 수 없는 필드예요. `@Data`는 이 필드에는 setter를 만들지 않아요.

## 언제 보게 되나
- 요청·응답 데이터를 담는 DTO 클래스나 엔티티 클래스 위에서 `@Data`, `@Getter`, 생성자 애너테이션을 보게 돼요.', '## 핵심
- `@Data` = `@Getter`(모든 필드) + `@Setter`(final이 아닌 필드) + `@ToString` + `@EqualsAndHashCode` + `@RequiredArgsConstructor`.
- `@RequiredArgsConstructor`가 만드는 생성자는 final 필드 전부와, 초기값 없이 `@NonNull`이 붙은 필드를 매개변수로 받는다.
- 생성된 getter·setter는 public이다. `@Setter(AccessLevel.PACKAGE)`처럼 필드에 붙이면 범위가 바뀌고, `AccessLevel.NONE`이면 아예 만들지 않는다.

## 순서
1. Lombok은 클래스에 이미 있는 메서드와 생성자를 먼저 본다.
2. 같은 이름과 같은 매개변수 개수의 메서드가 있으면 그 메서드는 만들지 않고, 생성자가 하나라도 있으면 생성자도 만들지 않는다.
3. 그다음 `@ToString(exclude = "password")`처럼 따로 붙인 애너테이션이 있으면 그 설정을 따른다. `@Data` 자체로는 이런 옵션을 줄 수 없어서 이렇게 나눈 것이다.

## 주의
- `@Data` 클래스에 생성자를 직접 하나 추가하면 Lombok이 만들던 생성자가 사라진다. 그 생성자를 쓰던 코드가 컴파일 오류가 나면 이 순서를 떠올린다.
- equals·hashCode가 모든 필드를 쓰므로, setter로 값을 바꾼 객체를 `HashSet` 키로 두지 않는 편이 좋다.
- static 필드는 getter·setter·equals 어디에도 들어가지 않는다.', '@Data는 평범한 POJO·빈에 붙는 상용구를 한 번에 만들어 주는 단축키로 설계되었다. 대신 "모든 필드에 getter, final 아닌 모든 필드에 setter, 모든 필드로 equals·hashCode"라는 넓은 기본값을 받아들여야 하고, 세부 옵션은 @Data에서 줄 수 없다. 노출 범위를 좁히고 싶은 클래스라면 @Getter, @ToString 같은 개별 애너테이션만 고르거나 AccessLevel로 setter를 막는 편이 의도가 잘 드러난다.

record와 고르는 기준은 변경 가능성이다. record는 언어가 제공하는 final 클래스이고 컴포넌트 필드도 final이라 setter가 없다. 바꿀 필요 없는 값 묶음이면 record로 충분하고 외부 도구도 필요 없다. 반대로 값을 바꾸는 빈이 필요하거나 `getXxx()` 이름의 접근자가 필요하면 @Data가 맞는다.

위험은 보이지 않는 생성 규칙에서 나온다. 같은 이름의 메서드가 있으면 경고 없이 생성을 건너뛰므로, 매개변수 타입이 다른 equals를 실수로 써 두면 진짜 equals가 만들어지지 않는다. 팀에서 @Data를 쓰지 않기로 정했다면 `lombok.data.flagUsage` 설정으로 사용을 경고나 오류로 표시할 수 있다.',
 '// Lombok 사용 (Lombok이 있는 프로젝트에서)
import lombok.Data;
import lombok.ToString;

@Data
@ToString(exclude = "password")
public class MemberForm {
    private final String email;   // final → 생성자 매개변수, setter 없음
    private String nickname;
    private String password;
}

import java.util.Objects;

// 위 Lombok 코드와 같은 뜻을 직접 쓴 코드
class MemberForm {
    private final String email;
    private String nickname;
    private String password;

    public MemberForm(String email) {   // @RequiredArgsConstructor: final 필드만 받는다
        this.email = email;
    }

    public String getEmail() { return email; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    @Override
    public boolean equals(Object o) {
        if (o == this) return true;
        if (!(o instanceof MemberForm other)) return false;
        return Objects.equals(email, other.email)
                && Objects.equals(nickname, other.nickname)
                && Objects.equals(password, other.password);
    }

    @Override
    public int hashCode() {
        return Objects.hash(email, nickname, password);
    }

    @Override
    public String toString() {   // exclude = "password"라 비밀번호는 출력하지 않는다
        return "MemberForm(email=" + email + ", nickname=" + nickname + ")";
    }
}

// 바꿀 필요 없는 값 묶음이면 record로 충분하다
record MemberView(String email, String nickname) { }',
 'PUBLISHED', 'SEED', 'https://projectlombok.org/features/Data'),

-- data/seed/concepts/java/optional.md
('Optional', 'java', 'JUNIOR',
 '`Optional<T>`는 값이 하나 들어 있거나 비어 있는 상자로, "결과가 없을 수도 있다"는 사실을 메서드의 반환 타입에 드러낸다. 받는 쪽은 비어 있는 경우의 처리를 `orElse`·`orElseThrow` 같은 메서드로 정해야 값을 꺼낼 수 있다.',
 'Optional은 "선물이 들어 있을 수도, 비어 있을 수도 있는 포장 상자"예요. 상자를 받은 사람은 비어 있을 때 어떻게 할지 정해야 열 수 있어서, 빈 값 때문에 프로그램이 갑자기 멈추는 일을 줄여 줘요.', '`findByEmail`처럼 결과가 없을 수 있는 조회는 `Optional.ofNullable(...)`로 감싸 돌려준다. 받는 쪽은 `map`·`filter`·`or`로 이어 붙이고 마지막에 `orElse`·`orElseGet`·`orElseThrow`로 한 번 꺼낸다. 비싼 기본값은 `orElseGet`으로 미룬다.', 'Optional은 "결과 없음"을 반환 타입의 일부로 만들어 호출자가 무시하지 못하게 한다. 대신 객체 하나를 더 감싸는 비용과, Optional 참조 자체는 절대 null이면 안 된다는 새 규칙을 팀 전체가 지켜야 한다.',
 '## 핵심
- 조회 메서드가 `Optional<Member>`를 돌려주면, 부르는 쪽은 회원이 없을 수 있다는 것을 시그니처만 보고 안다.
- 만들기: null일 수 있는 값은 `Optional.ofNullable(v)`, 반드시 있는 값은 `Optional.of(v)`, 빈 상자는 `Optional.empty()`.
- 이어 붙이기: `map`은 값이 있을 때만 바꾸고, `filter`는 조건에 맞을 때만 남기고, `or`는 비었을 때 다른 Optional을 시도한다. 중간에 비면 빈 상자가 끝까지 흘러간다.
- 꺼내기: `orElse(기본값)`, `orElseGet(만드는 함수)`, `orElseThrow()`, `orElseThrow(예외 만드는 함수)`.

## 주의
- `isPresent()`로 확인하지 않고 `get()`을 부르면 null 확인을 건너뛴 것과 같다. 꺼낼 때는 비었을 때의 처리를 함께 적는 `orElse` 계열을 쓰는 편이 좋다.
- Optional은 반환 타입을 위해 만들어졌다. 필드나 메서드 매개변수 타입으로 쓰기를 권하지 않는다.',
 '친구에게 포장된 상자를 받았는데, 흔들어 봐도 안에 무언가 있는지 모른다고 해 볼게요. 그냥 손을 넣었다가 비어 있으면 당황하겠죠. Optional은 상자에 "비어 있을 수 있음"이라고 적혀 있는 것과 같아요. 그래서 받는 사람은 미리 "비어 있으면 이렇게 하자"를 정하고 열어요.

예제에서 `findByEmail("minji@vibe.note")`는 회원 민지가 든 상자를, `findByEmail("nobody@vibe.note")`는 빈 상자를 돌려줘요. 빈 상자를 받았을 때는 이렇게 처리해요.
- `orElse("알 수 없음")`: 비었으면 이 글자를 대신 써요.
- `or(repo::findGuest)`: 비었으면 "손님" 상자를 대신 받아요.
- `orElseThrow(...)`: 비었으면 "회원 없음" 오류를 내요.

민지의 자기소개(`bio`)는 null이라서, `map(Member::bio)`를 거치면 빈 상자가 돼요. 그래서 "소개가 아직 없어요"가 나와요.

## 용어
- **null**: "아무것도 가리키지 않음"을 뜻하는 값이에요. null인 변수의 메서드를 부르면 `NullPointerException` 오류가 나요.
- **비어 있음**: Optional 상자에 값이 없는 상태예요. `isEmpty()`가 true예요.
- **기본값**: 상자가 비었을 때 대신 쓸 값이에요.
- **메서드 참조**: `Member::nickname`처럼 이미 있는 메서드를 짧게 가리키는 표현이에요.
- **record**: 값을 담는 클래스를 짧게 만드는 문법이에요. 예제의 `Member`예요.

## 언제 보게 되나
- 저장소의 `findById`, `findByEmail` 같은 조회 메서드가 `Optional<Member>`를 돌려주는 코드에서 만나요.
- 스트림의 `findFirst()`, `max()`도 결과를 Optional로 돌려줘요.', '## 예제 흐름
1. `findByEmail`은 맵 조회 결과를 `Optional.ofNullable`로 감싼다. 결과가 null이면 빈 Optional이 된다. 여기서 `Optional.of`를 쓰면 null일 때 `NullPointerException`이 난다.
2. `.map(Member::nickname).orElse("알 수 없음")`: 값이 있으면 별명으로 바꾸고, 없으면 기본값을 쓴다.
3. `.map(Member::bio)`: 함수가 null을 돌려주면 결과는 빈 Optional이다. 이어진 `filter`와 `orElseGet`은 빈 상자 기준으로 동작한다.
4. `.or(repo::findGuest)`: 비었을 때 다른 Optional을 돌려주는 함수를 실행한다. 값이 아니라 Optional이 필요할 때 쓴다.
5. `ifPresentOrElse(있을 때, 없을 때)`: 꺼내지 않고 두 경우의 동작만 정한다.
6. `.flatMap(Optional::stream)`: `Stream<Optional<Member>>`에서 값이 든 것만 남긴다.

## map과 flatMap
변환 함수가 이미 `Optional`을 돌려준다면 `map` 대신 `flatMap`을 쓴다. `map`을 쓰면 `Optional<Optional<T>>`처럼 상자가 두 겹이 된다.

## 주의
- `orElse(계산())`의 인자는 값이 있어도 먼저 계산된다. 기본값을 만드는 데 조회나 객체 생성이 필요하면 `orElseGet(() -> 계산())`으로 미룬다.
- 비어 있는지는 메서드로 묻는다. `Optional.empty()`가 늘 같은 객체를 돌려준다는 약속이 없어서, `==`로 비교한 코드는 맞는 듯 보여도 언제든 틀릴 수 있다. 검사는 `isEmpty()`로 한다.
- Optional 타입 변수에 null을 대입하지 않는다. 값이 없으면 `Optional.empty()`를 쓴다.', '## 반환 타입에 머무는 이유
Optional의 목적은 "결과가 없을 수 있음"을 API 경계에서 강제로 드러내는 것이다. 반환 타입에서는 이 목적이 잘 맞는다. 필드나 매개변수로 넓히면 이야기가 달라진다. 매개변수가 `Optional<String>`이면 호출자는 값, 빈 Optional, null Optional 세 가지를 넘길 수 있어 오히려 경우가 늘어난다. 필드라면 직렬화나 프레임워크 매핑과 어울리지 않을 수 있다. 선택 인자는 오버로딩으로 나누고, null을 허용하는 필드는 getter에서만 `Optional.ofNullable(field)`로 감싸 돌려주는 방식이 경계를 지키기 쉽다.

## 동일성에 기대지 않기
Optional은 값 기반 클래스로 문서화되어 있다. 같은 값을 담은 두 Optional이 같은 객체라는 보장도, 다른 객체라는 보장도 없다. 그래서 `==` 비교, 잠금 대상(`synchronized`)으로 쓰기, 식별 해시에 기대는 코드는 JDK가 바뀌면 동작이 달라질 수 있다.

## 비었을 때의 의도를 이름으로 고르기
- 없으면 오류인 상황: `orElseThrow(() -> new 도메인예외(...))`로 무엇이 없는지 드러낸다.
- 대체 출처가 있는 상황: `or(다른 조회)`로 Optional을 유지한 채 넘긴다.
- 기본값이 싼 상황: `orElse`, 비싼 상황: `orElseGet`.
- 컬렉션을 돌려주는 메서드는 Optional로 감싸지 말고 빈 컬렉션을 돌려주는 편이 단순하다.

## 비용
Optional은 객체 하나를 더 만든다. 아주 많은 원소를 다루는 반복문 안이라면 할당 비용이 보일 수 있고, 기본형에는 박싱을 피하는 `OptionalInt`·`OptionalLong`·`OptionalDouble`이 있다.',
 'import java.util.List;
import java.util.Map;
import java.util.Optional;

record Member(long id, String email, String nickname, String bio) { }

class MemberRepository {
    private final Map<String, Member> byEmail = Map.of(
            "minji@vibe.note", new Member(1, "minji@vibe.note", "민지", null));

    Optional<Member> findByEmail(String email) {             // 없을 수 있음을 반환 타입으로
        return Optional.ofNullable(byEmail.get(email));
    }

    Optional<Member> findGuest() {
        return Optional.of(new Member(0, "", "손님", "둘러보는 중"));
    }
}

class OptionalDemo {
    public static void main(String[] args) {
        MemberRepository repo = new MemberRepository();

        String name = repo.findByEmail("minji@vibe.note")
                .map(Member::nickname)                        // 값이 있을 때만 변환
                .orElse("알 수 없음");
        System.out.println(name);                             // 민지

        String bio = repo.findByEmail("minji@vibe.note")
                .map(Member::bio)                             // bio가 null이면 빈 Optional
                .filter(b -> !b.isBlank())
                .orElseGet(() -> "소개가 아직 없어요");         // 비었을 때만 계산
        System.out.println(bio);

        Member viewer = repo.findByEmail("nobody@vibe.note")
                .or(repo::findGuest)                          // 비었으면 다른 Optional을 시도
                .orElseThrow();
        System.out.println(viewer.nickname());                // 손님

        repo.findByEmail("nobody@vibe.note").ifPresentOrElse(
                m -> System.out.println("환영합니다 " + m.nickname()),
                () -> System.out.println("가입하지 않은 이메일"));

        try {
            repo.findByEmail("nobody@vibe.note")
                    .orElseThrow(() -> new IllegalArgumentException("회원 없음"));
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());               // 회원 없음
        }

        List<String> found = List.of("minji@vibe.note", "x@vibe.note").stream()
                .map(repo::findByEmail)
                .flatMap(Optional::stream)                    // 값이 든 것만 남긴다
                .map(Member::nickname)
                .toList();
        System.out.println(found);                            // [민지]
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Optional.html'),

-- data/seed/concepts/java/pattern-matching-switch.md
('패턴 매칭 switch와 record 패턴 (Java 21)', 'java', 'SENIOR',
 'Java 21의 패턴 매칭 switch는 값이 같은지뿐 아니라 어떤 타입인지, record라면 안에 무엇이 들었는지까지 보고 분기한다. `when` 가드와 `case null`을 쓸 수 있고, sealed 타입을 다루면 빠진 경우를 컴파일러가 찾아 준다.',
 '패턴 매칭 switch는 들어온 물건의 "종류와 내용"을 보고 갈 곳을 정하는 분류 기계예요. 값이 정확히 같은지만 보던 예전 switch와 달리, 상자 종류와 상자 안 내용, 추가 조건까지 보고 나눠요.', '`switch (submission)`에서 `case Submission(long id, Choice(int i)) when i == 2 ->`처럼 record 패턴과 가드를 쓰고, `case null`로 null을 처리한다. 좁은 case를 먼저 두고, sealed 타입을 빠짐없이 다루면 `default`가 필요 없다.', '패턴 매칭 switch는 데이터와 그 데이터를 다루는 연산을 분리하는 설계를 언어 차원에서 지원한다. 새 연산을 추가하기는 쉬워지지만, 새 하위 타입을 추가하면 그 타입을 다루는 모든 switch를 고쳐야 한다. 완전성 검사가 그 수정 지점을 알려 준다.',
 '## 핵심
- 타입 패턴 `case Choice c ->`는 타입 확인과 형변환, 변수 선언을 한 번에 한다.
- record 패턴 `case Submission(long id, Choice(int i)) ->`는 record의 구성 요소를 꺼내며, 안쪽에 다른 패턴을 겹쳐 쓸 수 있다.
- `when` 뒤에 조건을 붙이면 패턴이 맞고 조건도 참일 때만 그 case를 고른다.
- `case null ->`로 null을 switch 안에서 처리한다. null을 다루는 case가 없으면 선택식이 null일 때 `NullPointerException`이 난다.
- 선택식 타입이 sealed라면 허용된 하위 타입을 모두 다룰 때 `default` 없이 컴파일된다.

## 주의
- 앞의 case가 뒤 case에 맞는 값을 모두 먼저 가져가면(예: 넓은 타입이 좁은 타입보다 앞) 컴파일 오류다. 좁은 타입과 가드가 붙은 case를 위에 둔다.
- 이 문법은 Java 21에서 정식 기능이 되었다. 그보다 낮은 버전으로 컴파일하는 프로젝트에서는 `if (x instanceof T t)` 연쇄로 써야 한다.',
 '우체국 분류 기계를 떠올려 보세요. 들어온 우편물이 편지인지 소포인지 먼저 보고, 소포라면 무게가 얼마인지까지 확인해 "무거운 소포 칸", "가벼운 소포 칸"으로 보내요. 패턴 매칭 switch도 들어온 값의 종류(타입)를 보고, 그 안에 든 내용까지 꺼내 확인한 뒤 갈 길을 정해요.

예제는 퀴즈 제출물(`Submission`)을 채점해요. 제출물 안에는 세 종류의 답 중 하나가 들어 있어요.
- `Choice`: 객관식 번호를 고른 답
- `ShortText`: 짧은 글로 쓴 답
- `Skipped`: 건너뛴 답

`case Submission(long id, Choice(int i)) when i == CORRECT_INDEX`는 "객관식 답이고, 고른 번호가 정답 번호이면"이라는 뜻이에요. 한 줄로 종류 확인, 번호 꺼내기, 조건 확인을 모두 해요. 제출물 자체가 없으면(null) `case null`이 "제출 없음"으로 처리해요.

## 용어
- **선택식**: `switch (s)`의 괄호 안 값이에요. 이 값을 보고 갈 길을 골라요.
- **패턴**: "이 타입이면 이 이름으로 받겠다"는 표현이에요. `Choice c`처럼 써요.
- **record**: 값을 담는 클래스를 짧게 만드는 문법이에요. 괄호 안에 담을 값들을 적어요.
- **가드(`when`)**: 패턴 뒤에 붙이는 추가 조건이에요.
- **sealed**: "이 타입의 하위 타입은 이것들뿐"이라고 명단을 정해 두는 표시예요.
- **null**: 아무것도 가리키지 않는 값이에요.

## 언제 보게 되나
- 이벤트 종류, 응답 종류, 결제 수단처럼 정해진 몇 가지 모양 중 하나인 데이터를 나눠 처리하는 최신 자바 코드에서 만나요.
- sealed 인터페이스와 record 여러 개를 함께 선언한 코드 근처에서 볼 수 있어요.', '## 예제로 보는 규칙
1. `grade`의 선택식 타입은 `Submission`이다. 위에서부터 차례로 맞춰 보고 처음 맞는 case 하나만 실행한다.
2. `Choice(int i)` 가드 case가 `Choice c` case보다 위에 있다. 가드가 붙은 case는 뒤 case를 가리지 않으므로 이 순서가 맞다. 순서를 뒤집으면 가드 case에 도달할 수 없어 컴파일 오류다.
3. `ShortText(String t) when t.isBlank()` 뒤에 가드 없는 `ShortText(String t)`를 두어 나머지 글 답을 받는다.
4. `Skipped()`는 구성 요소가 없는 record 패턴이다.
5. `QuizAnswer`가 sealed이고 `Choice`·`ShortText`·`Skipped`를 모두 다뤘으므로 `default`가 없다.
6. `describe(Object)`처럼 선택식이 sealed가 아닌 타입이면 모든 값을 다룰 수 없으니 `default`나 `case Object o` 같은 포괄 case가 필요하다.

## 선택식과 변수 범위
- 선택식에는 참조 타입과 `char`·`byte`·`short`·`int`(및 래퍼)를 쓸 수 있다. `long`·`float`·`double`·`boolean`은 Java 21 기준으로 쓸 수 없다.
- 패턴 변수(`id`, `i`, `t`)는 그 case의 오른쪽에서만 쓸 수 있다.

## 주의
- null과 나머지를 한 줄에서 처리하려면 `case null, default ->`를 쓴다. 패턴과 null을 한 case에 섞을 수는 없다.
- 콜론(`:`) 형태로 쓸 때 패턴 case로 흘러 들어가는 fall-through는 컴파일 오류다. 화살표 형태를 쓰는 편이 안전하다.
- record 패턴의 구성 요소 타입은 `var`로 줄일 수 있다(`Submission(var id, var a)`). 다만 타입이 보이지 않으면 읽기 어려워진다.', '## 데이터 중심 설계
지금까지 자바에서 "종류마다 다른 동작"은 보통 하위 클래스가 메서드를 재정의하는 다형성으로 풀었다. 이 방식은 새 종류를 추가하기 쉽지만, 새 연산(채점, 통계, 화면 표시)을 추가하려면 모든 클래스를 고쳐야 한다. sealed 타입 + record + 패턴 매칭 switch는 반대 방향을 택한다. 데이터는 단순한 record로 두고 연산은 switch 하나로 모으므로 새 연산은 메서드 하나로 끝난다. 대신 새 종류(예: `Voice` 답)를 추가하면 모든 switch가 영향을 받는다. 이때 `default` 없이 쓴 switch는 컴파일 오류로 수정 지점을 전부 알려 주므로, 의도적으로 `default`를 빼 두는 편이 변경에 강하다.

## 실행 시점의 어긋남
완전성은 컴파일할 때 검사한다. switch를 담은 클래스를 컴파일한 뒤 sealed 계층에 하위 타입을 추가하고 그 계층만 다시 컴파일하면, 예전 switch는 새 타입을 만나 실행 중 `MatchException`을 던진다. 계층을 다른 모듈이나 라이브러리로 배포한다면, 하위 타입 추가를 호환성이 깨지는 변경으로 다루고 사용하는 쪽도 다시 컴파일하게 하는 편이 안전하다.

## 고르는 기준
- 종류가 닫혀 있고 연산이 자주 늘어나는 도메인(응답 종류, 이벤트, 결과 타입)은 패턴 매칭 switch가 맞다.
- 바깥 팀이 종류를 계속 추가하는 확장 지점이라면 인터페이스와 재정의가 맞다. 이런 곳에 switch를 두면 종류가 추가될 때마다 switch를 쥔 쪽이 따라 고쳐야 한다.
- 가드가 길어지면 분기 규칙이 switch 안에 숨어 읽기 어렵다. 조건이 도메인 개념이라면 record의 메서드(예: `choice.isCorrect()`)로 옮기기를 권한다.',
 'import java.util.Arrays;
import java.util.List;

sealed interface QuizAnswer permits Choice, ShortText, Skipped { }
record Choice(int index) implements QuizAnswer { }
record ShortText(String text) implements QuizAnswer { }
record Skipped() implements QuizAnswer { }

record Submission(long memberId, QuizAnswer answer) { }

class Grading {
    static final int CORRECT_INDEX = 2;

    static String grade(Submission s) {
        return switch (s) {
            case null -> "제출 없음";                              // null도 case로 처리
            case Submission(long id, Choice(int i)) when i == CORRECT_INDEX -> id + "번: 정답";
            case Submission(long id, Choice c) -> id + "번: 오답(" + c.index() + "번 선택)";
            case Submission(long id, ShortText(String t)) when t.isBlank() -> id + "번: 빈 답안";
            case Submission(long id, ShortText(String t)) -> id + "번: 서술형 채점 대기(" + t.length() + "자)";
            case Submission(long id, Skipped()) -> id + "번: 건너뜀";
        };   // QuizAnswer가 sealed라 default 없이 완전하다
    }

    static String describe(Object o) {                         // sealed가 아니면 포괄 case가 필요
        return switch (o) {
            case Integer n when n < 0 -> "음수 점수";
            case Integer n -> "점수 " + n;
            case String str -> "문자열 " + str.length() + "자";
            default -> "기타 " + o.getClass().getSimpleName();
        };
    }

    public static void main(String[] args) {
        List<Submission> inbox = Arrays.asList(
                new Submission(1, new Choice(2)),
                new Submission(2, new Choice(4)),
                new Submission(3, new ShortText("불변 데이터 운반자")),
                new Submission(4, new Skipped()),
                null);
        inbox.forEach(s -> System.out.println(grade(s)));
        // 1번: 정답 / 2번: 오답(4번 선택) / 3번: 서술형 채점 대기(10자) / 4번: 건너뜀 / 제출 없음
        System.out.println(describe(-5) + ", " + describe("record") + ", " + describe(3.0));
        // 음수 점수, 문자열 6자, 기타 Double
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/21/language/pattern-matching-switch.html'),

-- data/seed/concepts/java/record.md
('record', 'java', 'JUNIOR',
 'record는 값 몇 개를 묶어 나르는 클래스를 헤더 한 줄로 선언하는 문법이다. 괄호 안에 적은 구성 요소마다 `private final` 필드와 같은 이름의 접근자가 생기고, 생성자와 `equals`·`hashCode`·`toString`도 컴파일러가 만든다.',
 'record는 칸이 정해진 신청서 양식 같아요. 어떤 칸이 있는지만 적으면 양식을 채우는 법, 읽는 법, 두 장을 비교하는 법을 자바가 알아서 만들어 줘요.', '헤더에 구성 요소를 적으면 필드·접근자·생성자·`equals`·`hashCode`·`toString`이 생긴다. 값 검사와 방어적 복사는 compact 생성자(`ReviewPlan { ... }`)에 두고, 이름 있는 생성 방법은 정적 팩토리로 둔다. 메서드 안에서만 쓰는 묶음은 로컬 record로 선언한다.', 'record는 "이 클래스의 상태는 헤더에 적힌 값이 전부"라고 선언하는 대가로 상용구 코드를 없앤다. 상태를 숨기거나 상속으로 확장할 수 없으므로, 구성 요소가 곧 공개 API가 된다는 점을 감안하고 써야 한다.',
 '## 핵심
- `record ReviewPlan(long memberId, LocalDate dueDate, List<String> concepts) { }`라고 쓰면 필드 3개, 접근자 `memberId()`·`dueDate()`·`concepts()`, 세 값을 받는 생성자가 생긴다. 접근자 이름에는 `get`이 붙지 않는다.
- `equals`는 같은 record 타입이고 구성 요소 값이 모두 같으면 참이다. `toString`은 이름과 값을 모두 보여 준다.
- 필드가 final이라 만든 뒤 값을 바꿀 수 없다. 다른 값이 필요하면 새 객체를 만든다.
- 정적 필드·정적 메서드·일반 메서드를 둘 수 있고 인터페이스를 구현할 수 있다.

## 주의
- 불변은 얕다. 구성 요소가 `List`처럼 바뀌는 객체라면 바깥에서 그 목록을 고칠 수 있다. 생성자에서 `List.copyOf`로 복사해 두는 편이 안전하다.
- record는 다른 클래스를 상속할 수 없고, 다른 클래스가 record를 상속할 수도 없다.',
 '학원 상담 신청서를 떠올려 보세요. 이름, 연락처, 희망 날짜 칸이 정해져 있고, 한 번 제출한 신청서는 고치지 않아요. 바꾸고 싶으면 새 신청서를 써요. record가 이런 양식이에요.

예제의 `ReviewPlan`(복습 계획)은 칸이 세 개예요. 누구의 계획인지(`memberId`), 언제 복습하는지(`dueDate`), 어떤 개념을 복습하는지(`concepts`). 이 세 칸만 적었는데, 자바가 이런 것들을 자동으로 만들어 줘요.
- 칸을 채워 계획을 만드는 생성자
- 칸 값을 읽는 메서드 `plan.dueDate()` (앞에 `get`이 붙지 않아요)
- 두 계획의 칸 값이 모두 같은지 비교하는 `equals`
- 계획 내용을 글자로 보여 주는 `toString`

양식을 받을 때 검사도 할 수 있어요. 예제에서는 개념이 하나도 없거나 5개를 넘으면 "개념은 1~5개" 오류를 내요.

## 용어
- **구성 요소**: record 이름 뒤 괄호 안에 적은 값 하나하나예요. 예제의 `memberId`, `dueDate`, `concepts`예요.
- **접근자**: 구성 요소 값을 읽는 메서드예요. 이름이 구성 요소와 같아요.
- **생성자**: 객체를 만들 때 값을 받아 칸에 넣는 부분이에요.
- **final**: 한 번 정한 값을 다시 바꿀 수 없다는 표시예요.
- **불변**: 만든 뒤 내용이 바뀌지 않는 성질이에요.

## 언제 보게 되나
- 요청·응답 객체(DTO)처럼 값을 담아 계층 사이로 나르는 클래스에서 만나요.
- 메서드 안에서 중간 계산 결과를 잠깐 묶어 둘 때도 볼 수 있어요.', '## 예제로 보는 쓰임
1. `ReviewPlan { ... }`은 compact 생성자다. 매개변수 목록을 적지 않고, 본문이 끝나면 매개변수 값이 같은 이름의 필드에 자동으로 대입된다. 본문에서 `this.concepts = ...`처럼 직접 대입하지 않는다.
2. 본문에서 개수를 검사해 어긋나면 `IllegalArgumentException`을 던진다. 그다음 `concepts = List.copyOf(concepts);`로 매개변수 자체를 바꾸면, 바뀐 값(복사본)이 필드에 들어간다. 그래서 `picked`에 "조인"을 더해도 `plan.concepts()`는 그대로다.
3. `tomorrow(...)`는 정적 팩토리다. "내일 복습"처럼 생성 의도를 이름으로 드러낸다.
4. `isDue(today)`처럼 구성 요소로 계산하는 메서드를 record 안에 둘 수 있다.
5. `plan.equals(same)`은 참, `plan == same`은 거짓이다. 값이 같아도 다른 객체다.
6. `record Load(LocalDate day, int count)`는 `main` 안에 선언한 로컬 record다. 스트림 중간 결과를 이름 있는 타입으로 묶는다.

## 주의
- record 본문에 인스턴스 필드나 인스턴스 초기화 블록을 선언하면 컴파일 오류다. 상태는 헤더에만 둔다.
- 접근자를 직접 구현할 때는 `public`이어야 하고 반환 타입이 구성 요소와 같아야 한다.
- 배열 구성 요소는 `equals`가 배열 내용을 비교하지 않는다(배열의 동일성을 본다). 값 비교가 필요하면 `List`를 쓰는 편이 좋다.', '## 투명한 데이터 운반자
record의 설계 의도는 "상태가 곧 헤더"인 클래스를 언어가 인정하는 것이다. 헤더가 상태 전체를 드러내므로 생성자·접근자·`equals`·`hashCode`·`toString`의 의미가 하나로 정해지고, 컴파일러가 그것을 대신 만들 수 있다. 그 대가로 클래스는 암묵적으로 final이고 `java.lang.Record`만 상속하며, 헤더 밖 인스턴스 상태를 가질 수 없다. 캐시 필드나 지연 계산한 값처럼 숨은 상태가 필요하다면 일반 클래스가 맞다.

## 불변식은 생성자에 모은다
record 객체는 반드시 캐노니컬 생성자를 거쳐 만들어진다. `Serializable`을 구현한 record는 역직렬화할 때도 이 생성자를 부르므로, compact 생성자에 둔 검사와 방어적 복사가 우회되지 않는다. 예제처럼 개수 제한과 `List.copyOf`를 생성자에 두면 "존재하는 모든 `ReviewPlan`은 개념이 1~5개이고 목록이 바뀌지 않는다"는 불변식을 타입이 보장한다.

## 구성 요소가 곧 API
구성 요소의 이름과 순서가 생성자 시그니처, 접근자, `toString` 형식, `equals` 의미를 모두 정한다. 공개 API에 record를 내놓은 뒤 구성 요소를 추가하거나 순서를 바꾸면 생성자를 부르는 모든 코드가 깨진다. 외부에 노출되는 타입이라면 정적 팩토리를 함께 제공해 생성 경로를 하나 더 두거나, 변경 가능성이 큰 묶음은 처음부터 일반 클래스로 두는 편이 낫다.

## 피할 것
- 접근자에 부수 효과를 넣거나 `equals`를 일부 구성 요소만 비교하도록 바꾸면 "값이 같으면 같다"는 기대가 깨진다.
- 구성 요소 수가 많아 생성자 인자 순서를 헷갈리기 쉬운 record는 같은 타입 인자끼리 자리가 바뀌어도 컴파일러가 잡지 못한다. 의미 있는 값 타입(예: `MemberId`)으로 감싸면 실수를 줄일 수 있다.',
 'import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

record ReviewPlan(long memberId, LocalDate dueDate, List<String> concepts) {
    static final int MAX_CONCEPTS = 5;                       // static 필드는 둘 수 있다

    ReviewPlan {                                             // compact 생성자: 검사·정리, 대입은 자동
        if (concepts.isEmpty() || concepts.size() > MAX_CONCEPTS) {
            throw new IllegalArgumentException("개념은 1~5개: " + concepts.size());
        }
        concepts = List.copyOf(concepts);                    // 바뀐 매개변수 값이 필드에 들어간다
    }

    static ReviewPlan tomorrow(long memberId, LocalDate today, List<String> concepts) {
        return new ReviewPlan(memberId, today.plusDays(1), concepts);   // 이름 있는 생성 방법
    }

    boolean isDue(LocalDate today) {                         // 구성 요소로 계산하는 메서드
        return !dueDate.isAfter(today);
    }
}

class RecordDemo {
    public static void main(String[] args) {
        LocalDate today = LocalDate.of(2026, 12, 6);
        List<String> picked = new ArrayList<>(List.of("트랜잭션", "인덱스"));
        ReviewPlan plan = ReviewPlan.tomorrow(7, today, picked);

        picked.add("조인");                                   // 원본을 고쳐도
        System.out.println(plan.concepts());                  // [트랜잭션, 인덱스]
        System.out.println(plan.dueDate() + " " + plan.isDue(today)); // 2026-12-07 false

        ReviewPlan same = new ReviewPlan(7, LocalDate.of(2026, 12, 7), List.of("트랜잭션", "인덱스"));
        System.out.println(plan.equals(same) + " " + (plan == same)); // true false
        System.out.println(plan); // ReviewPlan[memberId=7, dueDate=2026-12-07, concepts=[트랜잭션, 인덱스]]

        try {
            new ReviewPlan(7, today, List.of());
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());               // 개념은 1~5개: 0
        }

        record Load(LocalDate day, int count) { }             // 메서드 안에서만 쓰는 로컬 record
        List<Load> loads = List.of(plan, same).stream()
                .map(p -> new Load(p.dueDate(), p.concepts().size()))
                .sorted(Comparator.comparingInt(Load::count).reversed())
                .toList();
        System.out.println(loads.get(0));                     // Load[day=2026-12-07, count=2]
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/17/language/records.html'),

-- data/seed/concepts/java/sealed-class.md
('sealed 클래스와 인터페이스', 'java', 'JUNIOR',
 'sealed(Java 17)는 클래스나 인터페이스에 "나를 상속·구현할 수 있는 타입은 이것들뿐"이라는 명단을 `permits`로 붙이는 문법이다. 명단 밖의 타입은 상속할 수 없으므로, 컴파일러와 읽는 사람 모두 가능한 하위 타입을 전부 알 수 있다.',
 'sealed는 "우리 동아리 회원은 이 사람들뿐이에요"라고 명단을 붙여 두는 문법이에요. 명단에 없는 클래스가 상속하려고 하면 자바가 막아요.', '`sealed` 제어자와 `permits` 절로 직접 하위 타입을 정하고, 각 하위 타입은 `final`·`sealed`·`non-sealed` 중 하나를 고른다. 같은 파일에 하위 타입을 모두 두면 `permits`를 생략할 수 있고, 하위 타입은 같은 패키지(모듈을 쓰면 같은 모듈)에 둔다.', 'sealed는 상속을 코드 재사용 수단이 아니라 "가능한 경우를 닫는" 모델링 수단으로 쓰게 한다. 닫힌 계층 덕분에 컴파일러가 완전성과 불가능한 형변환을 검사할 수 있지만, 하위 타입의 위치와 추가 방식이 묶인다.',
 '## 핵심
- `sealed abstract class StudyMaterial permits ConceptCard, QuizSet, Note`처럼 선언하면 세 클래스만 `StudyMaterial`을 직접 상속할 수 있다.
- 명단에 오른 하위 타입은 `final`(더 상속 불가), `sealed`(다시 명단 지정), `non-sealed`(제한 해제) 중 하나를 반드시 선언한다. record는 원래 final이라 따로 적지 않는다.
- 인터페이스도 같은 방식으로 봉인할 수 있다. 결과 종류, 이벤트 종류처럼 경우의 수가 정해진 모델을 record와 함께 표현하기 좋다.
- 실행 중에는 `Class.isSealed()`와 `getPermittedSubclasses()`로 명단을 확인할 수 있다.

## 주의
- 명단의 하위 타입은 같은 모듈 안에 있어야 하고, 모듈을 쓰지 않는 코드라면 같은 패키지에 있어야 한다.
- 바깥 팀이 하위 타입을 계속 추가해야 하는 확장 지점이라면 봉인하지 않는 편이 맞다.',
 '동아리 출입문에 회원 명단이 붙어 있다고 생각해 보세요. 명단에 이름이 있는 사람만 동아리 이름으로 활동할 수 있어요. 그리고 회원마다 "나는 신입을 받지 않아요", "나는 내 명단을 따로 관리해요", "나는 누구든 받아요" 중 하나를 정해요.

예제의 `StudyMaterial`(학습 자료)이 이런 동아리예요. 명단(`permits`)에는 `ConceptCard`(개념 카드), `QuizSet`(퀴즈 묶음), `Note`(노트) 셋만 있어요.
- `ConceptCard`는 `final`: 더 이상 아래로 상속을 받지 않아요.
- `QuizSet`은 `sealed`: 자기 명단을 따로 두고 `DailyQuiz`만 받아요.
- `Note`는 `non-sealed`: 누구든 상속할 수 있게 열어 줘요. 그래서 명단에 없는 `MemoNote`도 `Note` 아래로 들어올 수 있어요.

명단에 없는 `Hack` 클래스가 `StudyMaterial`을 바로 상속하려고 하면 컴파일 오류가 나요. 그래서 "학습 자료는 이 세 종류 중 하나"라는 사실이 코드로 보장돼요.

## 용어
- **상속**: 기존 클래스의 기능을 물려받아 새 클래스를 만드는 것이에요. `extends`로 써요.
- **`permits`**: 상속을 허락할 클래스 명단을 적는 자리예요.
- **`final`**: 더는 아무도 상속할 수 없다는 표시예요.
- **`non-sealed`**: 명단 제한을 풀어 누구나 다시 상속할 수 있게 하는 표시예요.
- **record**: 값을 담는 클래스를 짧게 만드는 문법이에요. 자동으로 `final`이에요.
- **컴파일 오류**: 실행 전에 자바가 코드를 검사하다 멈추는 오류예요.

## 언제 보게 되나
- 성공·실패 같은 결과 타입이나 이벤트 종류를 sealed 인터페이스와 record 여러 개로 나타낸 코드에서 만나요.
- 패턴 매칭 switch로 하위 타입마다 다르게 처리하는 코드와 함께 볼 수 있어요.', '## 선언 순서
1. 부모에 `sealed`를 붙이고 `permits` 뒤에 직접 하위 타입을 적는다. 하위 타입이 모두 같은 소스 파일에 있으면 `permits`를 생략해도 컴파일러가 그 파일 안의 하위 타입으로 명단을 만든다.
2. 각 하위 타입은 부모를 직접 `extends`(인터페이스면 `implements`)한다. 명단에 있는데 상속하지 않으면 컴파일 오류다.
3. 각 하위 타입에 `final`·`sealed`·`non-sealed` 중 하나를 붙인다. 하나도 안 붙이면 컴파일 오류다.

## 예제에서 볼 것
- `ReviewEvent`는 봉인한 인터페이스이고 구현은 record `Scheduled`, `Completed` 둘이다. record는 자동으로 final이라 제어자를 적지 않았다.
- `label` 메서드는 `instanceof` 패턴으로 두 경우를 나눈다. if 연쇄는 컴파일러가 빠진 경우를 검사해 주지 않아 마지막에 예외를 던져 둔다. Java 21 이상이라면 같은 일을 `default` 없는 switch로 쓸 수 있다 (java/pattern-matching-switch 카드).
- `getPermittedSubclasses()`는 `[ConceptCard, QuizSet, Note]`를 돌려준다. `MemoNote`는 `Note`의 하위 타입일 뿐 명단에는 없다.

## 주의
- 하위 타입을 다른 패키지에 흩어 두면, 이름 있는 같은 모듈 안일 때만 컴파일된다.
- `non-sealed` 가지 아래로는 부모가 더 이상 하위 타입을 통제할 수 없다.', '## 상속을 닫는 이유
상속은 보통 코드를 물려주려고 쓰지만, sealed는 "이 도메인에 가능한 종류는 이것뿐"이라는 사실을 표현하려고 쓴다. 학습 자료가 세 종류뿐이라는 규칙을 문서가 아니라 타입으로 강제하면, 라이브러리를 쓰는 쪽이 임의의 하위 타입을 만들어 넣는 일을 막을 수 있다. 한편 부모 타입 자체는 공개해 두고 쓸 수 있게 하므로, `final` 클래스처럼 아예 닫는 것과 패키지 접근으로 숨기는 것 사이의 선택지가 생겼다.

## 컴파일러가 얻는 정보
닫힌 계층에서는 컴파일러가 하위 타입 전부를 안다. 그래서 패턴 매칭 switch의 완전성을 검사할 수 있고, 형변환도 더 엄격히 본다. 예를 들어 `ReviewEvent`를 구현하지 않는 일반 클래스 `Plain`(final 아님)으로 `(Plain) event`처럼 형변환하면, 허용된 하위 타입 중 어느 것도 `Plain`이 될 수 없으므로 컴파일 오류가 된다. 봉인하지 않은 인터페이스였다면 `Plain`의 하위 클래스가 그 인터페이스를 구현할 가능성 때문에 허용됐을 형변환이다.

## 가지마다 내리는 선택
- `final`은 그 가지를 완전히 닫는다.
- `sealed`는 한 단계 아래에서 다시 명단을 관리한다. 예제의 `QuizSet`처럼 세부 종류가 정해진 경우에 맞다.
- `non-sealed`는 그 지점부터 확장을 연다. 사용자 정의 노트처럼 바깥 확장이 필요한 가지만 열고 나머지는 닫아 두는 혼합 설계가 가능하지만, 열린 가지 아래에서는 완전성 보장이 약해진다는 점을 감안해야 한다.

## 대가
하위 타입이 같은 모듈이나 패키지에 있어야 하고 부모를 컴파일할 때 모두 보여야 하므로, 플러그인처럼 외부 배포물이 하위 타입을 더하는 구조와는 맞지 않는다. 명단에 하위 타입을 추가하는 것도 그 타입을 다루는 모든 switch에 영향을 주는 변경이므로, 공개 라이브러리라면 호환성 변경으로 다루기를 권한다.',
 'import java.util.Arrays;

// 학습 자료 종류를 닫아 둔다: 이 셋만 StudyMaterial을 직접 상속할 수 있다
sealed abstract class StudyMaterial permits ConceptCard, QuizSet, Note {
    abstract String title();
}

final class ConceptCard extends StudyMaterial {                // final: 여기서 끝
    String title() { return "개념 카드"; }
}

sealed class QuizSet extends StudyMaterial permits DailyQuiz { // sealed: 한 단계 더 명단 관리
    String title() { return "퀴즈 묶음"; }
}

final class DailyQuiz extends QuizSet {
    String title() { return "오늘의 퀴즈"; }
}

non-sealed class Note extends StudyMaterial {                  // non-sealed: 여기부터 열림
    String title() { return "노트"; }
}

class MemoNote extends Note {                                  // Note 아래라 명단 없이 허용
    String title() { return "메모"; }
}

// class Hack extends StudyMaterial { }                        // 컴파일 오류: 명단에 없음

sealed interface ReviewEvent permits Scheduled, Completed { }  // 인터페이스도 봉인한다
record Scheduled(long planId, String date) implements ReviewEvent { }  // record는 자동 final
record Completed(long planId, int score) implements ReviewEvent { }

class SealedDemo {
    static String label(ReviewEvent e) {
        if (e instanceof Scheduled s) return s.planId() + "번 계획: " + s.date() + " 예정";
        if (e instanceof Completed c) return c.planId() + "번 계획: " + c.score() + "점 완료";
        throw new IllegalStateException("알 수 없는 이벤트");   // if 연쇄는 완전성을 검사하지 않는다
    }

    public static void main(String[] args) {
        System.out.println(label(new Scheduled(3, "2026-12-09")));
        System.out.println(label(new Completed(3, 90)));

        System.out.println(StudyMaterial.class.isSealed());     // true
        Object[] names = Arrays.stream(StudyMaterial.class.getPermittedSubclasses())
                .map(Class::getSimpleName)
                .toArray();
        System.out.println(Arrays.toString(names));             // [ConceptCard, QuizSet, Note]
        System.out.println(new MemoNote().title());             // 메모
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/17/language/sealed-classes-and-interfaces.html'),

-- data/seed/concepts/java/stream-api.md
('스트림 API', 'java', 'JUNIOR',
 '스트림은 컬렉션 같은 소스의 원소를 거르기·바꾸기·정렬·모으기 연산의 사슬로 흘려 보내 결과를 만드는 API다. 반복문 대신 원하는 처리 단계를 순서대로 적고, 실제 계산은 마지막 연산을 부를 때 한 번에 일어난다.',
 '스트림은 컨베이어 벨트 위에 물건을 올려 "고르기", "포장하기", "상자에 모으기" 작업대를 차례로 지나가게 하는 방법이에요. 반복문을 직접 짜지 않고 어떤 작업을 할지만 순서대로 적어요.', '`results.stream().filter(...).sorted(...).map(...).toList()`처럼 소스 → 중간 연산 → 최종 연산 순으로 잇는다. 그룹별 집계는 `Collectors.groupingBy`와 하위 컬렉터, 합계는 `mapToInt(...).sum()`, 존재 확인은 `anyMatch`를 쓴다. 중간 연산은 최종 연산 전까지 실행되지 않는다.', '스트림은 연산을 지연시켜 한 번의 순회로 합치고 필요한 만큼만 계산하게 한다. 그 대신 람다가 언제, 몇 번, 어느 스레드에서 실행될지는 보장되지 않으므로, 부수 효과 없는 함수와 리덕션으로 결과를 만드는 규율을 지켜야 한다.',
 '## 핵심
- 한 파이프라인은 소스(`list.stream()`), 중간 연산 0개 이상(`filter`·`map`·`sorted`·`limit`), 최종 연산 하나(`toList`·`collect`·`count`·`anyMatch`)로 이루어진다.
- 중간 연산은 새 스트림을 돌려줄 뿐 바로 실행되지 않는다. 최종 연산이 불릴 때 소스를 한 번 훑으며 모든 단계를 함께 처리한다.
- 결과는 언제나 새로 만들어진다. 예제에서 60점 미만을 걸러 낸 뒤에도 `results`에는 다섯 건이 그대로 있고, 거른 결과는 새 리스트 `passed`에만 담긴다.
- 스트림 객체는 일회용이다. 예제의 `lazy`처럼 `findFirst()`까지 부른 스트림에 다른 최종 연산을 또 걸면 예외가 나므로, 다시 셀 일이 있으면 `results.stream()`을 새로 부른다.

## 주의
- 결과 목록은 스트림이 직접 만들게 한다. 바깥에 빈 `ArrayList`를 두고 `forEach`로 채우는 코드는 나중에 병렬 스트림으로 바꾸면 쉽게 깨진다. `toList()`나 `collect(...)`로 받는 편이 좋다.
- `stream.toList()`(Java 16+)는 수정할 수 없는 리스트를 돌려준다. 결과에 원소를 더해야 하는 코드라면 `Collectors.toCollection(ArrayList::new)`로 모은다.',
 '과일 포장 공장의 컨베이어 벨트를 떠올려 보세요. 사과가 벨트를 타고 "흠집 난 것 골라내기" → "크기순으로 줄 세우기" → "이름표 붙이기" → "상자에 담기" 작업대를 차례로 지나가요. 스트림도 목록을 벨트에 올리고 작업대를 이어 붙여 결과를 만들어요.

예제는 퀴즈 결과 목록으로 이런 작업을 해요.
- `filter`: 60점 이상만 남겨요.
- `sorted`: 점수가 높은 순으로 줄 세워요.
- `map`: "민지:90" 같은 글자로 바꿔요.
- `toList`: 결과를 목록 상자에 담아요.

재미있는 점은 마지막 "상자에 담기"를 하기 전까지 벨트가 움직이지 않는다는 거예요. 예제의 `lazy` 부분을 보면 "아직 아무것도 검사하지 않음"이 먼저 나와요. `findFirst`를 부르는 순간에야 검사가 시작되고, 80점 넘는 첫 결과를 찾자마자 멈춰요.

## 용어
- **소스**: 벨트에 올릴 원소가 나오는 곳이에요. 리스트, 배열 등이 있어요.
- **중간 연산**: `filter`, `map`처럼 다음 작업대로 넘겨주는 작업이에요.
- **최종 연산**: `toList`, `count`처럼 결과를 내고 벨트를 끝내는 작업이에요.
- **지연 실행**: 최종 연산을 부르기 전까지 실제로 아무 일도 하지 않는 성질이에요.
- **람다**: `r -> r.score() >= 60`처럼 화살표로 쓰는 짧은 함수예요.
- **record**: 값을 담는 클래스를 짧게 만드는 문법이에요. 예제의 `QuizResult`예요.

## 언제 보게 되나
- DB에서 읽은 목록을 화면용 응답 목록으로 바꿀 때 `list.stream().map(...).toList()` 모양으로 만나요.
- 카테고리별 개수나 평균을 구하는 통계 코드에서 `Collectors.groupingBy`를 볼 수 있어요.', '## 예제로 보는 연산
1. `passed`: `filter` → `sorted` → `map` → `toList`. `sorted`는 비교 함수를 받아 점수 내림차순으로 정렬한다.
2. `avgByCategory`: `groupingBy(분류 함수, 맵 만들기, 하위 컬렉터)`. 분류 기준은 `category`, 맵은 키 순서를 위해 `TreeMap::new`, 각 그룹 값은 `averagingInt`로 계산한 평균이다.
3. `total`: `mapToInt`로 `IntStream`을 만들어 `sum()`한다. 박싱 없이 기본형으로 더한다.
4. `anyFail`: 조건에 맞는 원소를 하나 찾으면 나머지를 보지 않고 끝난다. `findFirst`·`limit`·`allMatch`도 이렇게 일찍 멈출 수 있다.
5. `lazy`: 중간 연산만 붙인 스트림이라 출력이 없다. `findFirst()`가 불리자 첫 원소부터 검사해 "민지"(90점)에서 멈춘다.
6. 같은 `lazy`로 `count()`를 부르면 이미 쓴 스트림이라 `IllegalStateException`이 난다.

## 중간 연산의 두 종류
- 상태 없는 연산(`filter`, `map`)은 원소 하나만 보고 처리한다.
- 상태 있는 연산(`sorted`, `distinct`)은 다른 원소를 알아야 하므로, 결과를 내기 전에 입력 전체를 모을 수 있다. 무한 스트림에 `sorted`를 걸면 끝나지 않는다.

## 주의
- 람다 안에서 `results.add(...)`처럼 지금 흘려 보내는 원본 목록을 건드리지 않는다. `ArrayList` 같은 일반 컬렉션이라면 `ConcurrentModificationException`이 나거나 결과가 틀어질 수 있다.
- 람다 안에서 checked 예외를 던지는 메서드를 부르기 어렵다. 이런 처리가 많다면 for문이 더 단순할 수 있다.', '## 지연과 융합
스트림 설계의 출발점은 "할 일을 미리 적어 두고 마지막에 한꺼번에 실행한다"는 것이다. 중간 연산을 미루면 `filter`·`map`을 원소마다 한 번의 순회로 합칠 수 있고, `findFirst`처럼 답이 나오면 바로 멈출 수 있다. 무한 스트림이나 아주 큰 소스를 다룰 수 있는 것도 이 덕분이다. 대가는 실행 시점이 코드 위치와 다르다는 점이다. 예외가 나면 스택 트레이스에 람다 줄과 최종 연산을 부른 줄 사이로 스트림 내부 프레임이 여러 겹 끼어, 반복문보다 따라가기 어렵다.

## 부수 효과와 실행 보장
스트림은 람다가 각 원소에 정확히 몇 번, 어떤 순서로 실행될지 약속하지 않는다. 결과에 영향이 없다고 판단되면 일부 단계를 건너뛸 수도 있다. 예를 들어 크기를 소스에서 바로 알 수 있으면 `count()`가 앞의 `map`을 실행하지 않을 수 있다. 그래서 `peek`이나 `map` 안에 로그 쓰기, 카운터 증가 같은 부수 효과를 두고 그것에 기대면 안 된다. 결과는 `collect`·`reduce`·`toList` 같은 리덕션으로 만들기를 권한다.

## 병렬 스트림
`parallelStream()`은 소스를 나눠 여러 스레드에서 처리한다. 원소 수가 많고 원소당 계산이 무거우며 연산이 상태 없고 결합 법칙을 지킬 때 이득이 있다. `sorted`·`limit`처럼 만남 순서에 묶인 연산이 끼면 이득이 줄어든다. 병렬 스트림은 기본적으로 JVM 공용 `ForkJoinPool`을 쓰므로, 블로킹 I/O를 병렬 스트림에 넣으면 다른 병렬 작업까지 느려질 수 있다.

## 반복문을 고를 때
인덱스가 필요한 처리, 여러 변수를 함께 갱신하는 누적 계산, checked 예외가 섞인 I/O는 for문이 더 읽기 쉽다. 스트림은 "변환과 집계"가 중심일 때 가장 잘 읽힌다.',
 'import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

record QuizResult(String member, String category, int score) { }

class StreamDemo {
    public static void main(String[] args) {
        List<QuizResult> results = List.of(
                new QuizResult("민지", "java", 90),
                new QuizResult("준호", "spring", 55),
                new QuizResult("민지", "spring", 70),
                new QuizResult("서연", "java", 40),
                new QuizResult("준호", "java", 85));

        // 소스 → 중간 연산 → 최종 연산
        List<String> passed = results.stream()
                .filter(r -> r.score() >= 60)
                .sorted((a, b) -> Integer.compare(b.score(), a.score()))
                .map(r -> r.member() + ":" + r.score())
                .toList();                                        // 수정 불가 리스트
        System.out.println(passed);                               // [민지:90, 준호:85, 민지:70]

        Map<String, Double> avgByCategory = results.stream()
                .collect(Collectors.groupingBy(QuizResult::category, TreeMap::new,
                        Collectors.averagingInt(QuizResult::score)));
        System.out.println(avgByCategory);                        // {java=71.66..., spring=62.5}

        int total = results.stream().mapToInt(QuizResult::score).sum();   // 기본형 스트림
        boolean anyFail = results.stream().anyMatch(r -> r.score() < 50); // 찾으면 바로 멈춘다
        System.out.println(total + " " + anyFail);                // 340 true

        // 지연 실행: 최종 연산 전에는 filter가 한 번도 돌지 않는다
        Stream<QuizResult> lazy = results.stream().filter(r -> {
            System.out.println("검사 " + r.member());
            return r.score() >= 80;
        });
        System.out.println("아직 아무것도 검사하지 않음");
        System.out.println(lazy.findFirst().orElseThrow().member()); // 검사 민지 → 민지

        try {
            lazy.count();                                         // 이미 쓴 스트림
        } catch (IllegalStateException e) {
            System.out.println("스트림은 한 번만 쓸 수 있다");
        }
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/package-summary.html'),

-- data/seed/concepts/java/string-stringbuilder.md
('String과 StringBuilder', 'java', 'BEGINNER',
 'String은 한 번 만들면 내용이 바뀌지 않는 문자열이고, StringBuilder는 같은 버퍼에 글자를 붙이고 끼우고 지울 수 있는 가변 문자열이다. 여러 조각을 반복해서 이어 붙일 때는 StringBuilder에 모은 뒤 `toString()`으로 String을 한 번 만든다.',
 'String은 인쇄해서 코팅한 이름표라 글자를 고칠 수 없고, StringBuilder는 화이트보드라 계속 덧쓰고 지울 수 있어요. 글자를 여러 번 이어 붙일 때는 화이트보드에 다 쓴 뒤 마지막에 한 번 인쇄해요.', '`new StringBuilder(용량)`을 반복문 밖에 만들고 `append`를 이어 부른 뒤 `toString()`으로 꺼낸다. 끝의 구분자는 `setLength(length() - 1)`로 지우고, 구분자가 있는 목록은 `StringJoiner`나 `String.join`이 더 간단하다. 내용 비교는 `equals`가 아니라 `compareTo`·`contentEquals`로 한다.', 'String을 불변으로 두어 공유와 캐싱을 안전하게 만든 대가로, 조각을 이어 붙이는 작업은 가변 버퍼인 StringBuilder가 맡는다. StringBuilder는 동기화를 빼서 단일 스레드에서 빠른 대신 스레드 안전하지 않고 값 비교 의미도 갖지 않는다.',
 '## 핵심
- String의 `concat`, `replace`, `toUpperCase` 같은 메서드는 원래 문자열을 고치지 않고 새 String을 돌려준다.
- StringBuilder는 `append`(끝에 붙이기), `insert`(위치에 끼우기), `delete`·`replace`(범위 지우기·바꾸기), `setLength`(길이 자르기)로 같은 객체의 내용을 바꾼다.
- `append`는 자기 자신을 돌려주므로 `sb.append(a).append('','').append(b)`처럼 이어 쓸 수 있다. 숫자·문자·객체 등 어떤 값이든 글자로 바꿔 붙인다.
- 내부 버퍼가 차면 자동으로 늘어난다. 결과 길이를 대략 안다면 `new StringBuilder(64)`처럼 처음 용량을 줄 수 있다.

## 주의
- 반복문 안에서 `result += 조각`을 쓰면 반복마다 새 String이 생긴다. 반복문 밖에 StringBuilder 하나를 두고 `append`하는 편이 좋다.
- StringBuilder는 `equals`를 재정의하지 않아 내용이 같아도 `false`다. 내용 비교는 `compareTo(...) == 0`이나 `"문자열".contentEquals(sb)`로 한다.',
 '회의실 문에 붙이는 코팅된 이름표를 떠올려 보세요. 글자 하나를 고치려면 새로 인쇄해서 다시 코팅해야 해요. String이 이 이름표와 같아요. `title.concat(" 목록")`을 해도 원래 `title`은 그대로이고, 새 이름표가 하나 더 생겨요.

화이트보드는 달라요. 끝에 글을 덧붙이거나, 중간에 끼워 넣거나, 일부를 지워도 같은 보드를 계속 써요. StringBuilder가 화이트보드예요.

예제의 `csv` 메서드는 틀린 개념 목록으로 표 형식 글을 만들어요. 줄마다 새 이름표를 인쇄하는 대신, 화이트보드(`sb`) 하나에 "트랜잭션,3", "인덱스,1"을 차례로 덧붙이고, 마지막에 남은 줄바꿈 하나를 지운 뒤 `toString()`으로 완성본을 한 번 인쇄해요.

## 용어
- **불변**: 만든 뒤 내용을 바꿀 수 없다는 뜻이에요. String이 그래요.
- **가변**: 만든 뒤에도 내용을 바꿀 수 있다는 뜻이에요. StringBuilder가 그래요.
- **버퍼**: 글자를 모아 두는 내부 저장 공간이에요.
- **용량**: 버퍼가 지금 담을 수 있는 글자 수예요. 넘치면 자동으로 늘어나요.
- **스레드**: 프로그램 안에서 동시에 일하는 작업 흐름이에요.
- **CSV**: 값을 쉼표로 나눠 적은 표 형식 글이에요.

## 언제 보게 되나
- 반복문으로 로그 메시지, CSV 내보내기, 프롬프트 문자열을 조립하는 코드에서 만나요.
- 문자열을 뒤집거나 특정 위치에 글자를 끼워 넣는 코드에서도 볼 수 있어요.', '## 예제로 보는 메서드
1. `new StringBuilder(64)`: 처음 용량 64로 시작한다. 인자 없이 만들면 용량 16에서 시작해 필요할 때 늘어난다.
2. `append(w.concept()).append('','').append(w.count())`: 문자열, 문자, 정수를 차례로 붙인다. 정수는 `"3"`처럼 글자로 바뀌어 붙는다.
3. `sb.setLength(sb.length() - 1)`: 길이를 줄여 마지막 글자를 버린다. `deleteCharAt(sb.length() - 1)`도 같은 일을 한다.
4. `tag.insert(1, "learn-")`: 1번 위치 앞에 끼워 넣어 `#learn-java`가 된다. `tag.replace(0, 1, "@")`는 0번 글자를 바꿔 `@learn-java`를 만든다.
5. `a.equals(b)`는 `false`, `a.compareTo(b) == 0`은 `true`(Java 11+), `"record".contentEquals(a)`는 `true`다.
6. `append(nickname)`에서 `nickname`이 null이면 오류 없이 `"null"` 네 글자가 붙는다. 화면용 문자열이라면 null을 먼저 걸러 두는 편이 좋다.

## 순서
1. 반복문 밖에서 StringBuilder를 하나 만든다.
2. 반복문 안에서는 `append`만 한다.
3. 반복이 끝난 뒤 남은 구분자를 정리하고 `toString()`을 한 번 부른다.

## 주의
- 한 식 안에서 `"a" + b + "c"`처럼 연결하는 것은 컴파일러가 효율적으로 처리하므로 굳이 StringBuilder로 바꾸지 않아도 된다. 문제는 반복문에서 String 변수에 계속 `+=`하는 경우다.
- 같은 StringBuilder를 여러 스레드가 함께 고치면 내용이 깨질 수 있다. 이때는 동기화된 StringBuffer를 쓰거나, 스레드마다 따로 만든다.', '## 불변 String과 가변 버퍼의 분업
String을 불변으로 만든 덕분에 같은 문자열을 여러 곳이 복사 없이 함께 쓰고, 해시 값을 한 번 계산해 재사용하며, 맵의 키로 넣은 뒤 내용이 바뀔 걱정이 없다. 그 대가로 String만으로 문자열을 조립하면 단계마다 새 객체와 복사가 생긴다. StringBuilder는 이 조립 비용을 맡는 짝이다. 조립하는 동안만 가변 버퍼를 쓰고, 다 만든 결과는 불변 String으로 넘기는 경계가 설계의 핵심이다.

## StringBuffer와의 관계
StringBuilder는 StringBuffer와 같은 API를 가지되 동기화를 뺀 클래스다. 문자열 조립은 대부분 메서드 하나 안에서 끝나 다른 스레드와 공유할 일이 없으므로, 잠금 비용이 없는 StringBuilder를 기본으로 고르기를 권한다. 여러 스레드가 한 버퍼를 함께 써야 하는 드문 구조라면 StringBuffer를 쓰기보다, 각 스레드가 자기 조각을 만든 뒤 마지막에 합치는 구조를 먼저 검토하는 편이 낫다.

## 비교와 키로 쓰기
예제의 `a`와 `b`는 글자가 같은데 `equals`는 `false`, `compareTo`는 0이었다. "같은 객체인가"와 "정렬하면 같은 자리인가"의 답이 갈린 것이다. 이 차이는 컬렉션에 넣을 때 드러난다. `HashSet`에 두 버퍼를 넣으면 둘로 세고, `TreeSet`에 넣으면 하나만 남는다. 넣은 뒤 `append`로 내용을 바꾸면 어느 쪽에서도 다시 찾기 어렵다. 키나 원소가 필요하면 `toString()`으로 만든 String을 쓴다.

## 용량 조정
결과 길이를 대략 알면 처음 용량을 주어 버퍼 재할당과 복사를 줄일 수 있다. 다만 효과는 아주 긴 문자열을 반복해서 만들 때나 측정으로 보일 정도이므로, 근거 없이 큰 값을 넣어 메모리를 낭비하지 않는 편이 좋다.',
 'import java.util.List;
import java.util.StringJoiner;

class ReportBuilder {
    record Wrong(String concept, int count) { }

    static String csv(List<Wrong> rows) {
        StringBuilder sb = new StringBuilder(64);              // 대략 길이를 알면 처음 용량을 준다
        sb.append("개념,틀린 횟수\\n");
        for (Wrong w : rows) {
            sb.append(w.concept()).append('','').append(w.count()).append(''\\n''); // 같은 버퍼에 덧붙인다
        }
        sb.setLength(sb.length() - 1);                          // 마지막 줄바꿈 하나 지우기
        return sb.toString();                                   // 다 만든 뒤 한 번 String으로
    }

    public static void main(String[] args) {
        String title = "오늘의 복습";
        String longer = title.concat(" 목록");                   // String은 그대로, 새 String이 생긴다
        System.out.println(title + " / " + longer);             // 오늘의 복습 / 오늘의 복습 목록

        System.out.println(csv(List.of(new Wrong("트랜잭션", 3), new Wrong("인덱스", 1))));

        StringBuilder tag = new StringBuilder("#java");
        tag.insert(1, "learn-");                                // #learn-java
        tag.replace(0, 1, "@");                                 // @learn-java
        System.out.println(tag);

        StringBuilder a = new StringBuilder("record");
        StringBuilder b = new StringBuilder("record");
        System.out.println(a.equals(b));                        // false: 객체를 비교
        System.out.println(a.compareTo(b) == 0);                // true
        System.out.println("record".contentEquals(a));          // true

        String nickname = null;
        System.out.println(new StringBuilder("작성자: ").append(nickname)); // 작성자: null

        StringJoiner joiner = new StringJoiner(", ", "[", "]"); // 구분자 있는 목록은 이쪽이 간단
        joiner.add("record").add("enum").add("sealed");
        System.out.println(joiner);                             // [record, enum, sealed]
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/StringBuilder.html'),

-- data/seed/concepts/java/switch-expression-instanceof.md
('switch 식과 instanceof 패턴 매칭', 'java', 'JUNIOR',
 'switch 식(Java 14+)은 화살표 갈래로 값을 바로 만들어 switch 전체를 하나의 값으로 쓰게 하고, 다음 갈래로 흘러내리는 실수를 없앤다. instanceof 패턴(Java 16+)은 타입 확인과 형변환, 변수 선언을 한 번에 한다.',
 'switch 식은 버튼을 누르면 그 버튼의 결과 하나만 나오는 자판기 같아요. 예전 switch처럼 옆 버튼 결과까지 줄줄이 나오는 일이 없고, 나온 결과를 바로 변수에 담을 수 있어요.', '`return switch (rating) { case AGAIN -> 1; case GOOD, EASY -> { ...; yield n; } ... };`처럼 쓴다. 화살표 갈래는 흘러내리지 않고, enum 상수를 모두 다루면 `default`가 필요 없다. instanceof 패턴 변수는 조건이 참으로 확정되는 범위에서만 쓸 수 있다.', 'switch 식은 분기를 값으로 만들고 완전성을 검사해 빠진 경우를 컴파일 시점에 드러낸다. 그 대가로 식 안에서 `break`·`continue`·`return`으로 바깥 흐름을 바꿀 수 없으므로, 값을 계산하는 일과 흐름을 바꾸는 일을 분리하게 된다.',
 '## 핵심
- `case GOOD, EASY -> 값;`처럼 화살표 갈래는 맞는 갈래 하나만 실행하고 끝난다. `break`가 필요 없다.
- switch 식은 값을 돌려주므로 `int days = switch (rating) { ... };`처럼 대입하거나 `return`에 바로 쓸 수 있다.
- 갈래에서 여러 문장이 필요하면 중괄호 블록을 쓰고 `yield 값;`으로 결과를 정한다.
- switch 식은 가능한 모든 값을 다뤄야 한다. enum이라면 상수를 모두 적거나 `default`를 둔다.
- `if (answer instanceof String text)`가 참이면 그 안에서 `text`를 바로 `String`으로 쓴다.

## 주의
- 콜론(`case X:`) 형태의 switch 문은 `break`를 빠뜨리면 다음 갈래까지 실행된다. 새로 쓰는 분기는 화살표 형태를 고르는 편이 좋다.
- enum 상수를 모두 다룬 switch 식에 `default`를 넣으면, 나중에 상수가 늘어도 컴파일러가 알려 주지 않는다. 넣을지는 의도를 정하고 고르기를 권한다.',
 '자판기를 떠올려 보세요. 콜라 버튼을 누르면 콜라 하나만 나와요. 그런데 고장 난 자판기는 콜라 버튼을 눌렀는데 사이다, 주스까지 줄줄이 나와요. 예전 `case X:` 형태의 switch는 `break`를 깜빡하면 이렇게 다음 갈래까지 실행됐어요. 예제의 `legacyLabel(HARD)`가 "어려움"이 아니라 "좋음"을 돌려주는 것이 그 실수예요.

화살표(`->`)를 쓰는 switch 식은 맞는 갈래 하나만 실행하고 끝나요. 게다가 결과를 값으로 돌려줘요. 예제의 `nextIntervalDays`는 복습 평가(`AGAIN`, `HARD`, `GOOD`, `EASY`)에 따라 다음 복습까지 며칠 기다릴지를 계산해서 바로 돌려줘요.

`instanceof` 패턴은 "이 답이 글자(String)라면 `text`라는 이름으로 받을게"라는 뜻이에요. 확인과 동시에 이름을 붙여 주니, 따로 바꿔 담는 코드를 쓰지 않아도 돼요.

## 용어
- **식**: 계산하면 값 하나가 나오는 코드예요. `1 + 2`처럼요.
- **문**: 값을 만들지 않고 일을 하는 코드예요. 예전 switch는 문이었어요.
- **fall-through**: 한 갈래가 끝난 뒤 멈추지 않고 다음 갈래로 흘러내리는 동작이에요.
- **`yield`**: switch 식의 블록 안에서 "이 값이 결과예요"라고 알리는 키워드예요.
- **enum**: 정해진 값 몇 개 중 하나만 고를 수 있는 타입이에요. 예제의 `Rating`이에요.
- **형변환**: 값을 다른 타입으로 바꿔 보는 것이에요. `(String) answer`처럼 써요.

## 언제 보게 되나
- 상태나 등급 enum에 따라 숫자, 메시지, 색상을 정하는 코드에서 만나요.
- 여러 타입이 올 수 있는 값(`Object`)을 받아 종류별로 처리하는 코드에서 `instanceof` 패턴을 볼 수 있어요.', '## 예제로 보는 switch 식
1. `case AGAIN -> 1;`: 오른쪽 식의 값이 switch 식의 값이 된다.
2. `case GOOD, EASY -> { ... yield ...; }`: 여러 상수를 쉼표로 묶고, 블록 안에서 계산한 뒤 `yield`로 값을 낸다. 블록에서 `yield`를 빠뜨리면 컴파일 오류다.
3. 네 상수를 모두 다뤘으므로 `default`가 없다. `Rating`에 상수가 추가되면 이 switch가 컴파일 오류를 내 빠진 갈래를 알려 준다.
4. `legacyLabel`은 콜론 형태의 switch 문이다. `HARD` 갈래에 `break`가 없어 `GOOD` 갈래까지 실행된다.

## 예제로 보는 instanceof 패턴
- `answer instanceof String text && !text.isBlank()`: `&&` 오른쪽은 왼쪽이 참일 때만 실행되므로 거기서 `text`를 쓸 수 있다. `||`로 이으면 `text`가 확정되지 않아 쓸 수 없다.
- `if (!(answer instanceof Integer choice)) return ...;`: 부정형으로 걸러 내고 바로 빠져나가면, 그 아래 코드에서는 `choice`가 확정되어 쓸 수 있다.

## 주의
- switch 식 안에서 `return`, `break`, `continue`로 바깥 메서드나 반복문의 흐름을 바꿀 수 없다. 갈래에서 예외를 던지는 것은 된다.
- `break`는 switch 문에서, `yield`는 switch 식에서만 쓴다.
- 화살표 형태는 switch 문에도 쓸 수 있다. 값을 만들지 않는 분기라도 화살표 형태로 쓰면 fall-through 실수를 피한다.', '## 문에서 식으로
예전 switch는 문이라, 결과를 얻으려면 변수를 미리 선언하고 갈래마다 대입해야 했다. 갈래 하나에서 대입이나 `break`를 빠뜨려도 컴파일러가 잡지 못하는 경우가 많았다. switch 식은 분기 결과를 값으로 만들어 "모든 갈래가 값을 낸다"는 것을 컴파일러가 확인하게 했다. 대신 식은 값 하나로 끝나거나 예외를 던져야 하므로, 식 안에서 바깥 반복문을 `continue`하는 식의 흐름 제어를 포기했다. 반복문 안에서 특정 값일 때 건너뛰어야 한다면 그 조건을 switch 밖에서 먼저 처리하기를 권한다.

## 완전성과 default의 선택
enum을 다루는 switch 식에서 상수를 모두 적고 `default`를 빼면, 상수 추가가 곧 컴파일 오류가 되어 수정 지점을 놓치지 않는다. 반대로 외부 라이브러리의 enum처럼 상수가 늘어날 수 있는데 다시 컴파일할 수 없는 상황이라면, 컴파일 뒤에 추가된 상수가 실행 중 오류(Java 21부터는 `MatchException`, 그 전에는 `IncompatibleClassChangeError`)로 이어질 수 있다. 내가 관리하는 enum은 `default` 없이, 바깥 enum은 의미 있는 `default`를 두는 식으로 소유권에 따라 고르는 편이 낫다.

## 흐름에 따른 변수 범위
instanceof 패턴 변수는 선언된 블록이 아니라 "조건이 참으로 확정되는 곳"에서만 보인다. 이 규칙 덕분에 부정형 검사 후 조기 반환하는 가드 스타일과 잘 맞는다. 다만 같은 이름의 필드가 있으면 패턴 변수가 범위 안에서 필드를 가리므로, 패턴 변수 이름은 필드와 겹치지 않게 짓는 편이 읽기 쉽다.

## 다음 단계
타입마다 다르게 처리하는 if 연쇄가 길어지면, Java 21의 패턴 매칭 switch로 옮겨 완전성 검사까지 받는 방법이 있다 (java/pattern-matching-switch 카드).',
 'enum Rating { AGAIN, HARD, GOOD, EASY }

class SwitchDemo {
    // switch 식: 갈래마다 값을 내고, switch 전체가 하나의 값이 된다
    static int nextIntervalDays(Rating rating, int current) {
        return switch (rating) {
            case AGAIN -> 1;
            case HARD -> Math.max(1, current);
            case GOOD, EASY -> {                                 // 여러 상수를 한 갈래로
                int grown = current * 2;
                yield rating == Rating.EASY ? grown + 2 : grown; // 블록에서는 yield
            }
        };                                                       // 네 상수를 모두 다뤄 default 없음
    }

    // 예전 switch 문: break를 빠뜨리면 다음 갈래로 흘러내린다
    static String legacyLabel(Rating rating) {
        String label;
        switch (rating) {
            case AGAIN:
                label = "다시";
                break;
            case HARD:
                label = "어려움";                                // break가 없다
            case GOOD:
                label = "좋음";
                break;
            default:
                label = "쉬움";
        }
        return label;
    }

    // instanceof 패턴: 확인·형변환·변수 선언을 한 번에
    static String describe(Object answer) {
        if (answer instanceof String text && !text.isBlank()) {  // && 오른쪽에서 바로 text 사용
            return "서술형 " + text.length() + "자";
        }
        if (!(answer instanceof Integer choice)) {               // 부정형으로 걸러 내면
            return "알 수 없는 답";
        }
        return "객관식 " + choice + "번";                         // 여기서는 choice가 확정
    }

    public static void main(String[] args) {
        System.out.println(nextIntervalDays(Rating.GOOD, 3));    // 6
        System.out.println(nextIntervalDays(Rating.EASY, 3));    // 8
        System.out.println(legacyLabel(Rating.HARD));            // 좋음 (fall-through)
        System.out.println(describe("불변 객체") + ", " + describe(2) + ", " + describe(" "));
        // 서술형 5자, 객관식 2번, 알 수 없는 답
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/17/language/switch-expressions-and-statements.html'),

-- data/seed/concepts/java/text-block-var.md
('텍스트 블록과 var', 'java', 'BEGINNER',
 '텍스트 블록(Java 15+)은 큰따옴표 세 개 사이에 여러 줄 문자열을 보이는 모양 그대로 적는 문법이고, var(Java 10+)는 지역 변수의 타입을 오른쪽 값에서 컴파일러가 추론하게 하는 예약된 타입 이름이다.',
 '텍스트 블록은 여러 줄 글을 공책에 쓰듯 그대로 붙여 넣는 문자열이에요. 줄마다 따옴표와 더하기, `\\n`을 붙이지 않아도 돼요. `var`는 "타입은 오른쪽을 보면 알 수 있으니 자바가 알아서 정해 줘"라는 줄임 표현이에요.', '텍스트 블록은 `"""` 뒤 줄바꿈부터 시작하고, 닫는 `"""`의 위치로 끝 줄바꿈과 남길 들여쓰기를 정한다. 줄 잇기는 `\\`, 줄 끝 공백은 `\\s`로 남긴다. `var`는 초기값에서 구체 타입을 추론하며, 다이아몬드와 함께 쓰면 `Object`로 추론될 수 있다.', '텍스트 블록은 여러 줄 문자열에서 문법 잡음을 걷어 내는 대신, 무엇이 들여쓰기이고 무엇이 내용인지를 컴파일러 규칙에 맡긴다. `var`는 중복된 타입 표기를 줄이는 대신 타입 정보를 읽는 사람의 추론에 맡기므로, 둘 다 읽기 쉬움이 늘어나는 자리에서만 이득이다.',
 '## 핵심
- 텍스트 블록은 여는 `"""` 다음 줄부터 내용을 쓴다. 줄바꿈과 큰따옴표를 이스케이프하지 않아도 되어 프롬프트, JSON, SQL 같은 문자열이 읽기 쉬워진다.
- 코드 모양을 맞추려고 넣은 공통 들여쓰기와 각 줄 끝 공백은 컴파일러가 지운다. 결과는 평범한 `String`이다.
- 값은 `"""...""".formatted(a, b)`로 `%s` 자리에 채운다.
- `var`는 `var counts = Map.of(...)`처럼 초기값이 있는 지역 변수와 for 문 변수에 쓴다(Java 11부터는 람다 매개변수에도 쓸 수 있다). 타입은 컴파일할 때 정해지고 바뀌지 않는다.

## 주의
- 오른쪽만 봐서 타입을 알기 어려운 곳(`var result = service.run();`)에 `var`를 쓰면 읽는 사람이 메서드 선언을 찾아가야 한다. 타입이 드러나는 곳에만 쓰는 편이 좋다.
- 필드, 메서드 매개변수, 반환 타입에는 `var`를 쓸 수 없다.',
 '선생님께 보낼 긴 메시지를 쓴다고 생각해 보세요. 예전 방식은 한 줄을 쓸 때마다 "여기서 줄 바꿈"이라는 기호(`\\n`)를 넣고, 줄끼리 더하기(`+`)로 이어 붙여야 했어요. 텍스트 블록은 공책 한 장에 쓰고 싶은 모양 그대로 여러 줄을 적는 방식이에요. 큰따옴표 세 개(`"""`)로 열고 닫으면, 그 사이의 줄바꿈과 따옴표가 그대로 글이 돼요.

예제의 `EXPLAIN`은 AI에게 보낼 설명 요청 프롬프트예요. 네 줄짜리 글을 그대로 적고, `%s` 자리에 수준("JUNIOR")과 파일 이름을 `formatted`로 채워요. 안에 `"한 문단"`처럼 큰따옴표가 있어도 그냥 쓰면 돼요.

`var`는 변수 타입 적기를 줄여 줘요. `var counts = Map.of("트랜잭션", 3, "인덱스", 1);`에서 오른쪽을 보면 글자를 숫자에 짝지은 맵이라는 걸 알 수 있으니, 자바가 타입을 알아서 정해요. 한 번 정해진 타입은 바뀌지 않아서, 나중에 다른 종류의 값을 넣으려 하면 오류가 나요.

## 용어
- **문자열 리터럴**: 코드에 직접 적은 글자 값이에요. `"안녕"`처럼요.
- **이스케이프**: `\\n`(줄바꿈), `\\"`(따옴표)처럼 특별한 글자를 나타내려고 앞에 `\\`를 붙이는 방법이에요.
- **들여쓰기**: 줄 앞의 공백이에요. 코드 모양을 맞추려고 넣은 공백은 텍스트 블록에서 지워져요.
- **프롬프트**: AI에게 보내는 요청 글이에요.
- **지역 변수**: 메서드 안에서만 쓰는 변수예요. `var`는 여기에만 쓸 수 있어요.
- **추론**: 적혀 있지 않은 것을 주어진 단서로 알아내는 일이에요.

## 언제 보게 되나
- LLM 프롬프트 템플릿, 테스트의 기대 JSON, 긴 SQL 문자열을 코드에 둘 때 텍스트 블록을 만나요.
- 반복문 변수나 타입 이름이 아주 긴 지역 변수에서 `var`를 볼 수 있어요.', '## 예제로 보는 텍스트 블록 규칙
1. `EXPLAIN`: 닫는 `"""`가 마지막 내용 줄 다음 줄에 있어 문자열 끝에 줄바꿈이 붙는다. 그래서 `print`만 써도 줄이 바뀐다.
2. `json`: 닫는 `"""`를 내용 줄 끝에 붙였으므로 끝 줄바꿈이 없다.
3. `indented`: 가장 덜 들여쓴 줄(닫는 `"""` 줄도 포함)을 기준으로 공통 들여쓰기를 지운다. 닫는 `"""`를 내용보다 두 칸 왼쪽에 두었으니 각 줄 앞에 공백 두 칸이 남는다.
4. `oneLine`: 줄 끝의 `\\`는 줄바꿈을 넣지 않고 다음 줄과 잇는다. `\\s`는 공백 한 칸이며, 줄 끝 공백 제거가 끝난 뒤에 처리되므로 지워지지 않는다.
5. 여는 `"""` 바로 뒤 같은 줄에 내용을 쓰면 컴파일 오류다.

## 예제로 보는 var 규칙
- `var counts = Map.of(...)`는 `Map<String, Integer>`, for 문의 `var entry`는 `Map.Entry<String, Integer>`로 추론된다.
- `var names = List.of(...)` 뒤에 `names = 10;`을 쓰면 컴파일 오류다. 타입은 처음 정해진 `List<String>`에 고정된다.
- 초기값 없는 `var x;`, `var x = null;`, `var arr = {1, 2};`, 대상 타입이 없는 람다 `var f = () -> 1;`은 모두 추론할 단서가 없어 컴파일 오류다.

## 주의
- 텍스트 블록 들여쓰기에 탭과 공백을 섞으면 둘 다 한 글자로 세어져 화면과 다른 결과가 나올 수 있다. 한 가지로 통일한다.
- 텍스트 블록 안의 줄바꿈은 운영체제와 상관없이 `\\n`이다. 운영체제 줄바꿈이 필요하면 `replace("\\n", System.lineSeparator())`로 바꾼다.', '## 들여쓰기를 컴파일러에 맡긴 이유
여러 줄 문자열을 소스 코드 안에 넣으면, 코드의 들여쓰기와 문자열 내용의 들여쓰기가 섞인다. 모든 공백을 내용으로 보면 메서드를 한 단계 안쪽으로 옮길 때마다 문자열이 바뀐다. 텍스트 블록은 "우연한" 공통 들여쓰기를 지우고 상대적인 들여쓰기만 내용으로 남기는 규칙을 택해, 코드 정렬과 문자열 내용을 분리했다. 대가로 결과를 정확히 알려면 닫는 `"""` 위치, 탭·공백 혼용, 줄 끝 공백 규칙을 알아야 한다. 프롬프트나 기대 JSON처럼 공백이 결과를 바꾸는 문자열이라면 테스트에서 실제 값을 한 번 확인하기를 권한다.

## 외부 텍스트와 같은 규칙 적용
파일에서 읽은 템플릿에도 같은 처리를 하고 싶다면 `String.stripIndent()`가 같은 들여쓰기 제거 규칙을, `translateEscapes()`가 이스케이프 해석을 해 준다. 템플릿을 코드 밖 리소스 파일로 뺄지, 텍스트 블록으로 코드 안에 둘지는 누가 고치느냐로 고르는 편이 좋다. 개발자만 고치는 짧은 템플릿은 텍스트 블록이, 운영 중 바꾸거나 비개발자가 다듬는 긴 템플릿은 리소스 파일이 맞다.

## var가 숨기는 것
- `var`는 인터페이스가 아니라 오른쪽의 구체 타입으로 추론한다. `var list = new ArrayList<String>()`는 `List`가 아니라 `ArrayList<String>`이다. 지역 변수라 영향은 작지만, 나중에 다른 구현을 대입하려 하면 컴파일 오류가 난다.
- 다이아몬드와 함께 `var list = new ArrayList<>()`라고 쓰면 단서가 없어 `ArrayList<Object>`로 추론된다. 이 조합은 피하는 편이 좋다.
- 숫자 리터럴은 `var n = 0;`이면 `int`다. `long`이 필요하면 `0L`처럼 리터럴에 드러내야 한다.

`var`는 키워드가 아니라 예약된 타입 이름이라, 예전 코드에 `var`라는 이름의 변수가 있어도 그대로 컴파일된다. 다만 `var`라는 이름의 클래스는 만들 수 없다.',
 'import java.util.List;
import java.util.Map;

class PromptTemplate {
    // 여러 줄 프롬프트: 따옴표와 줄바꿈을 이스케이프하지 않는다
    static final String EXPLAIN = """
            너는 주니어 개발자에게 코드를 설명하는 선생님이다.
            수준: %s
            다음 파일을 "한 문단"으로 설명해 줘.
            파일 이름: %s
            """;

    public static void main(String[] args) {
        String prompt = EXPLAIN.formatted("JUNIOR", "ReviewPlan.java");
        System.out.print(prompt);                             // 끝에 줄바꿈이 있다

        String json = """
                {"memberId": 7, "level": "JUNIOR"}""";       // 닫는 """를 붙이면 끝 줄바꿈 없음
        System.out.println(json.endsWith("}"));               // true

        String indented = """
                  SELECT name
                  FROM concepts
                """;                                          // 닫는 """를 왼쪽으로 내린 만큼 남는다
        System.out.println(indented.startsWith("  SELECT"));  // true

        String oneLine = """
                복습 목록은 \\
                내일 보내요.\\s""";                             // \\ 로 줄을 잇고 \\s 로 끝 공백을 남긴다
        System.out.println("[" + oneLine + "]");              // [복습 목록은 내일 보내요. ]

        var counts = Map.of("트랜잭션", 3, "인덱스", 1);       // Map<String, Integer>로 추론
        for (var entry : counts.entrySet()) {                 // Map.Entry<String, Integer>
            if (entry.getValue() > 2) {
                System.out.println(entry.getKey() + " 복습 필요");
            }
        }
        var names = List.of("record", "enum");
        // names = 10;                                        // 컴파일 오류: 타입은 List<String>에 고정
        System.out.println(names.size());                     // 2
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/17/text-blocks/index.html'),

-- data/seed/concepts/java/try-with-resources.md
('try-with-resources', 'java', 'JUNIOR',
 'try-with-resources는 `try (...)` 괄호 안에서 연 `AutoCloseable` 자원을 블록이 끝날 때 자동으로 닫아 주는 문장이다. 정상 종료든 예외든 연 순서의 반대로 닫고, 닫다가 난 예외는 버리지 않고 원래 예외에 붙여 둔다.',
 'try-with-resources는 "나갈 때 불 끄고 문 잠그기"를 자동으로 해 주는 장치예요. 쓸 것을 괄호 안에 적어 두면, 일이 잘 끝나도, 도중에 문제가 생겨도 자바가 대신 정리해 줘요.', '`try (TempDir dir = ...; ZipStream zip = ...)`처럼 연 자원은 블록 뒤에 역순으로 `close()`된다. 중간 자원을 열다 실패하면 이미 연 것만 닫고, 블록 예외와 닫기 예외가 함께 나면 닫기 예외는 `getSuppressed()`로 확인한다.', 'try-with-resources는 중첩된 try-finally로 풀어 쓰는 규칙을 언어가 정해, 닫는 순서와 예외 보존을 보장한다. 대가로 자원의 수명이 블록 하나에 묶이므로, 블록을 넘어 살아야 하는 자원은 소유권을 넘기는 설계가 따로 필요하다.',
 '## 핵심
- 괄호에 적을 수 있는 것은 `AutoCloseable`(또는 그 하위 타입 `Closeable`)을 구현한 객체다. 파일 스트림, DB 연결, 압축 파일 리더 등이 해당한다.
- 자원은 세미콜론으로 구분해 여러 개 열 수 있다. 왼쪽부터 열고, 블록이 끝나면 오른쪽부터 닫는다.
- 블록과 닫기 양쪽에서 예외가 나면, 바깥으로 나가는 것은 블록의 예외이고 닫기 예외는 `getSuppressed()` 목록에 들어간다.
- Java 9부터는 이미 선언한 final 또는 사실상 final 변수를 `try (shared)`처럼 괄호에 적을 수도 있다.

## 주의
- 자원을 괄호 밖에서 만들고 괄호에 적지 않으면 자동으로 닫히지 않는다.
- `catch`·`finally` 블록이 실행될 때는 자원이 이미 닫혀 있다. 그 안에서 자원을 다시 쓰지 않는다.',
 '실험실을 쓰고 나갈 때를 떠올려 보세요. 가스 밸브를 잠그고, 불을 끄고, 문을 잠가야 해요. 그런데 실험 도중 갑자기 경보가 울려 뛰쳐나가면 이걸 잊기 쉬워요. try-with-resources는 문에 달린 자동 장치 같아서, 어떻게 나가든 들어온 순서의 반대로 하나씩 정리해 줘요.

예제는 업로드한 ZIP 파일을 분석해요. 먼저 임시 폴더(`TempDir`)를 만들고, 그 폴더를 써서 ZIP 파일(`ZipStream`)을 열어요. 일이 끝나면 나중에 연 ZIP을 먼저 닫고, 그다음 임시 폴더를 지워요. 폴더를 먼저 지우면 아직 열려 있는 ZIP이 갈 곳을 잃으니까요.

ZIP을 읽다 오류가 나고, 닫을 때도 오류가 나면 어떻게 될까요? 자바는 처음 난 "엔트리 읽기 실패"를 주인공으로 알려 주고, 닫을 때 난 오류는 그 옆에 "억제된 예외"로 붙여 둬요. 두 오류 모두 기록에 남아요.

## 용어
- **자원**: 파일, 네트워크 연결, DB 연결, 임시 폴더처럼 다 쓰면 꼭 정리해야 하는 것이에요.
- **`AutoCloseable`**: `close()` 메서드를 가진 타입이라는 약속이에요. 이걸 지켜야 괄호 안에 적을 수 있어요.
- **`close()`**: 자원을 정리하는 메서드예요.
- **예외**: 실행 중에 생긴 문제를 알리는 신호예요.
- **억제된 예외**: 먼저 난 예외에 덧붙여 기록되는 두 번째 예외예요.
- **역순**: 거꾸로 된 순서예요. 마지막에 연 것을 먼저 닫아요.

## 언제 보게 되나
- 파일을 읽는 스트림, JDBC 연결과 쿼리 객체, 압축 파일을 여는 코드에서 만나요.
- `ExecutorService`(Java 19+)처럼 닫을 수 있게 바뀐 객체를 괄호 안에서 여는 코드도 볼 수 있어요.', '## 예제 흐름
1. `analyze(false)`: `TempDir`을 만들고, 그 `dir`를 인자로 `ZipStream`을 연다. 뒤 자원이 앞 자원에 기대므로 이 순서로 적는다.
2. `zip.readEntry()`가 예외를 던진다. 블록을 빠져나가며 `zip`을 먼저 닫고(이때 닫기 예외가 남), 그다음 `dir`를 닫는다.
3. `catch`가 받는 것은 "엔트리 읽기 실패"이고, "ZIP 닫기 실패"는 그 예외의 `getSuppressed()`에 들어 있다.
4. `analyze(true)`: `ZipStream` 생성자가 실패한다. 이미 열린 `dir`만 닫고, 열리지 않은 `zip`은 닫지 않는다.
5. `try (shared)`: 괄호 밖에서 만든 변수를 그대로 적었다. 이 변수는 다시 대입하지 않는 사실상 final이어야 한다.
6. `try (TempDir none = null)`: 값이 null인 자원은 `close()`를 부르지 않고 넘어간다.

## 닫기 규칙
- 괄호에 선언한 자원 변수는 암묵적으로 final이다. 블록 안에서 다른 객체를 대입할 수 없다.
- 한 자원의 `close()`가 예외를 던져도 나머지 자원은 계속 닫는다.
- 블록은 정상인데 닫기만 실패하면, 그 닫기 예외가 바깥으로 나간다.

## 주의
- 직접 만드는 자원의 `close()`는 두 번 불려도 문제없게(멱등) 만들기를 권한다.
- 자원을 메서드 밖으로 돌려줘야 한다면 그 메서드 안에서 try-with-resources로 닫으면 안 된다. 받는 쪽이 닫도록 넘긴다.', '## 언어가 정한 번역 규칙
명세는 이 문장을 자원 하나짜리 try-with-resources의 중첩으로 풀고, 각 단계를 try-catch-finally로 다시 풀어 의미를 정한다. 손으로 쓴 `finally { close(); }`는 닫기 예외가 원래 예외를 덮어쓰기 쉬워 진짜 원인을 잃곤 했다. 번역 규칙은 원래 예외를 살리고 닫기 예외를 억제된 예외로 붙인다. 정보는 남지만, 장애를 분석할 때 로그에서 `Suppressed:` 부분까지 읽어야 한다는 운영 습관이 따라와야 한다.

## catch·finally가 붙었을 때
`catch`나 `finally`가 있는 형태는 자원 명세가 안쪽 try로 들어간 것으로 번역된다. 그래서 `catch`는 블록의 예외뿐 아니라 자원을 열거나 닫다가 난 예외도 잡는다. 예제의 `catch (IllegalStateException e)`가 "ZIP 열기 실패"까지 받는 이유다. 반대로 열기 실패와 처리 실패를 다르게 다루고 싶다면 예외 타입을 나누거나 try를 두 겹으로 나누는 편이 의도가 분명하다.

## 수명이 블록을 넘을 때
이 문장은 "연 곳에서 닫는다"는 구조를 강제한다. 분석 작업 하나 동안 임시 폴더와 여러 스트림이 함께 살아야 한다면, 그것들을 필드로 가진 객체(예: `AnalysisWorkspace`)를 만들고 그 객체 자체를 `AutoCloseable`로 구현해 호출하는 쪽의 try-with-resources에 맡기는 방식이 맞다. 그 `close()` 안에서도 자식 자원을 역순으로 닫고, 하나가 실패해도 나머지를 닫도록 같은 규칙을 지키기를 권한다.

## close()에서 피할 것
`close()`가 오래 기다리거나 `InterruptedException`을 던지면, 억제된 예외로 붙는 과정에서 인터럽트 신호가 묻힐 수 있다. 정리 작업은 짧고 실패해도 다른 정리를 막지 않게 만드는 편이 안전하다.',
 'class TempDir implements AutoCloseable {                     // 분석용 임시 폴더를 흉내 낸 자원
    private final String name;
    TempDir(String name) { this.name = name; System.out.println("만듦 " + name); }
    @Override public void close() { System.out.println("지움 " + name); }
}

class ZipStream implements AutoCloseable {
    private final boolean brokenClose;
    ZipStream(TempDir dir, boolean failOpen, boolean brokenClose) {
        if (failOpen) throw new IllegalStateException("ZIP 열기 실패");
        this.brokenClose = brokenClose;
        System.out.println("열림 zip");
    }
    String readEntry() { throw new IllegalStateException("엔트리 읽기 실패"); }
    @Override public void close() {
        System.out.println("닫힘 zip");
        if (brokenClose) throw new IllegalStateException("ZIP 닫기 실패");
    }
}

class UploadAnalyzer {
    static void analyze(boolean failOpen) {
        try (TempDir dir = new TempDir("upload-1");
             ZipStream zip = new ZipStream(dir, failOpen, true)) {   // 앞 자원으로 뒤 자원을 연다
            zip.readEntry();
        } catch (IllegalStateException e) {                          // 이때는 이미 모두 닫혔다
            System.out.println("잡음: " + e.getMessage());
            for (Throwable s : e.getSuppressed()) {
                System.out.println("  억제됨: " + s.getMessage());
            }
        }
    }

    public static void main(String[] args) {
        analyze(false);
        // 만듦 upload-1 → 열림 zip → 닫힘 zip → 지움 upload-1
        // 잡음: 엔트리 읽기 실패 / 억제됨: ZIP 닫기 실패
        analyze(true);
        // 만듦 upload-1 → 지움 upload-1 → 잡음: ZIP 열기 실패 (열리지 않은 zip은 닫지 않는다)

        TempDir shared = new TempDir("cache");                     // 사실상 final 변수 (Java 9+)
        try (shared) {
            System.out.println("cache 사용");
        }
        try (TempDir none = null) {                                // null 자원은 close를 부르지 않는다
            System.out.println("자원 없이 실행");
        }
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/javase/specs/jls/se21/html/jls-14.html'),

-- data/seed/concepts/java/virtual-thread.md
('가상 스레드 (Java 21)', 'java', 'SENIOR',
 '가상 스레드는 Java 21에서 정식 기능이 된 가벼운 스레드로, JVM이 적은 수의 운영체제 스레드 위에 아주 많은 가상 스레드를 번갈아 올려 실행한다. 기다리는 동안 운영체제 스레드를 내려놓으므로, 요청마다 스레드 하나를 쓰는 블로킹 코드를 그대로 두고도 동시 처리량을 늘릴 수 있다.',
 '가상 스레드는 기다리는 동안 자리를 비켜 주는 아주 가벼운 일꾼이에요. 진짜 책상(운영체제 스레드)은 몇 개 없어도, 기다리는 일꾼이 자리를 비켜 주니 아주 많은 일꾼이 번갈아 일할 수 있어요.', '`Executors.newVirtualThreadPerTaskExecutor()`를 try-with-resources로 열고 작업마다 `submit`하면 작업마다 새 가상 스레드가 생긴다. 블로킹 호출 중에는 캐리어에서 내려가 다른 가상 스레드가 그 자리를 쓴다. 외부 API 동시 호출 수는 풀 크기 대신 `Semaphore`로 제한한다.', '가상 스레드는 스레드를 비싼 공유 자원에서 작업마다 쓰고 버리는 값싼 객체로 바꿔, 요청당 스레드 모델을 다시 쓸 만하게 만든다. 대신 풀로 하던 동시성 제한을 명시적으로 옮겨야 하고, 캐리어를 놓지 못하는 고정 구간을 찾아 줄여야 한다.',
 '## 핵심
- 만들기: `Thread.ofVirtual().start(작업)`, `Thread.startVirtualThread(작업)`, 그리고 작업마다 새 가상 스레드를 만드는 `Executors.newVirtualThreadPerTaskExecutor()`.
- 가상 스레드가 `sleep`이나 블로킹 I/O로 기다리면 JVM이 그 스레드를 운영체제 스레드(캐리어)에서 내리고, 빈 캐리어에 다른 가상 스레드를 올린다.
- 효과는 처리량이다. 기다리는 시간이 긴 작업을 동시에 많이 처리할 수 있게 되지만, 작업 하나가 빨라지지는 않는다.
- 가상 스레드도 `java.lang.Thread`라서 기존 동기화, `ThreadLocal`, 디버거를 그대로 쓴다. 다만 예전 방식의 스레드 덤프에는 가상 스레드가 빠지므로 `jcmd <pid> Thread.dump_to_file`로 받는다.

## 주의
- 계산만 오래 하는 CPU 작업은 이득이 없다. 기다림이 많은 I/O 작업에 쓰는 편이 맞다.
- 가상 스레드는 싸게 만드는 것이 전제라 풀에 모아 재사용하지 않는다. 동시 실행 수를 줄여야 하면 `Semaphore`로 제한한다.',
 '은행 창구를 떠올려 보세요. 창구는 3개뿐인데, 손님이 서류를 작성하는 동안에도 창구를 붙잡고 있으면 3명밖에 상대할 수 없어요. 그런데 서류를 쓰는 동안 잠깐 옆 테이블로 비켜 있다가 다 쓰면 다시 창구로 오면, 같은 3개 창구로 훨씬 많은 손님을 처리할 수 있어요.

창구가 운영체제 스레드(캐리어)이고, 손님이 가상 스레드예요. 예제는 Java 파일 50개의 설명을 AI에게 요청해요. 요청 하나는 응답을 기다리는 시간이 대부분이에요(`Thread.sleep(100)`으로 흉내 냈어요). 가상 스레드 50개를 만들면, 기다리는 동안 창구를 비켜 주니까 적은 수의 창구로도 50개 요청을 거의 동시에 보낼 수 있어요.

그런데 AI 서비스가 "한 번에 10개까지만 받아요"라고 한다면요? 예제의 `Semaphore(10)`이 번호표 기계 역할을 해요. 번호표 10장이 다 나가면 다음 손님은 번호표가 돌아올 때까지 기다려요. 그래서 50개를 처리하는 데 약 0.5초가 걸려요.

## 용어
- **스레드**: 프로그램 안에서 코드를 실행하는 흐름이에요.
- **플랫폼 스레드**: 운영체제 스레드 하나를 계속 붙잡고 쓰는 예전 방식의 스레드예요.
- **캐리어**: 가상 스레드를 태워 실제로 실행해 주는 플랫폼 스레드예요.
- **블로킹**: 응답이 올 때까지 멈춰서 기다리는 것이에요.
- **세마포어(`Semaphore`)**: 동시에 들어갈 수 있는 수를 번호표로 제한하는 도구예요.
- **처리량**: 같은 시간에 끝내는 일의 양이에요.

## 언제 보게 되나
- 외부 API나 DB 호출을 많이 동시에 보내는 서버 코드에서 만나요.
- 스레드 풀 크기를 정하던 코드를 `newVirtualThreadPerTaskExecutor()`로 바꾸는 변경에서 볼 수 있어요.', '## 예제 흐름
1. `newVirtualThreadPerTaskExecutor()`를 try-with-resources로 연다. 이 executor는 풀을 두지 않고 `submit`마다 새 가상 스레드를 만든다.
2. 파일 50개를 `submit`하면 가상 스레드 50개가 생긴다.
3. 각 작업은 `LLM_SLOTS.acquire()`로 번호표를 받는다. 10장이 다 나갔으면 그 가상 스레드만 멈춰 기다리고, 캐리어는 다른 가상 스레드를 실행한다.
4. `Thread.sleep(100)` 동안 가상 스레드는 캐리어에서 내려간다. 끝나면 다시 올라가 이어서 실행된다.
5. `finally`에서 `release()`로 번호표를 돌려준다. 예외가 나도 돌려주도록 `finally`에 둔다.
6. `r.get()`으로 결과를 기다린다. 블록을 빠져나가면 `close()`가 남은 작업이 끝나기를 기다린다.
7. `Thread.ofVirtual().name("explain-", 0)`은 이름에 0부터 번호를 붙이는 빌더다. `isVirtual()`로 가상 스레드인지 확인한다.

## 쓰는 방법
- 블로킹 API를 피해 비동기 콜백으로 바꿀 필요가 없다. 동기 코드를 그대로 쓰는 것이 가상 스레드의 장점이다.
- 가상 스레드는 항상 데몬 스레드다. 가상 스레드가 남아 있어도 다른 스레드가 모두 끝나면 JVM이 종료될 수 있으므로, 예제처럼 결과를 기다리거나 executor를 닫아 끝을 확인한다.

## 주의
- 가상 스레드 수만큼 `ThreadLocal` 값이 생긴다. 큰 객체를 캐시처럼 담으면 메모리가 빠르게 늘어난다.
- 동시에 도는 작업이 늘면 DB 커넥션 수나 외부 API 한도가 먼저 바닥난다. 자원마다 상한을 따로 둔다.', '## 왜 다시 요청당 스레드인가
요청 하나를 스레드 하나로 처리하는 동기 코드는 읽기 쉽고 디버깅하기 쉽지만, 플랫폼 스레드가 비싸 동시 요청 수가 스레드 수에 묶였다. 그래서 처리량을 위해 비동기 콜백이나 리액티브 스타일로 옮겨 가는 대가를 치렀다. 가상 스레드는 스레드 생성과 블로킹 비용을 낮춰, 동기 스타일을 유지하면서 동시 처리량을 얻는 길을 다시 열었다. 코드는 여전히 요청 하나에 스레드 하나를 쓰지만, 기다리는 동안 운영체제 스레드를 돌려받아 다른 요청에 빌려주는 일은 JVM이 맡는다.

## 풀이 하던 일을 옮기기
플랫폼 스레드 시절의 `newFixedThreadPool(n)`에서 n은 "스레드가 비싸니 n개만 만든다"와 "DB나 외부 API에 n개까지만 보낸다"라는 두 뜻을 한 숫자에 묶어 두었다. 가상 스레드로 바꾸면 앞의 이유는 사라지고 뒤의 제한만 남는다. 그 제한은 지키려는 자원 곁으로 옮긴다. 예제는 AI 호출 바로 앞에 `Semaphore`를 두었다. 이렇게 나눠 두면 "AI 호출은 10개, DB는 커넥션 풀 크기만큼"처럼 자원마다 다른 상한이 코드에 그대로 드러난다.

## 고정(pinning)
Java 21에서는 가상 스레드가 `synchronized` 블록이나 메서드 안에서 블로킹하거나 네이티브 메서드를 실행하는 동안 캐리어에서 내려가지 못한다. 이렇게 고정된 동안에는 캐리어 하나가 통째로 묶이므로, 자주 오래 고정되면 처리량 이득이 사라진다. JFR의 `jdk.VirtualThreadPinned` 이벤트로 고정 구간을 찾을 수 있다. JDK 24부터는 `synchronized` 때문에 고정되는 일이 없어졌지만, Java 21을 쓰는 동안은 이 점을 염두에 둔다. 블로킹 호출을 감싸는 잠금이 자주 오래 걸린다면 `ReentrantLock`으로 바꾸는 방법을 검토하기를 권한다.

## 맞지 않는 곳
- CPU 계산이 대부분인 작업은 캐리어 수만큼만 동시에 돈다. 병렬 계산에는 기존 풀이나 병렬 스트림이 맞다.
- 이미 비동기 프레임워크로 작성한 코드는 스레드를 오래 붙잡지 않으므로 이득이 작다. 비동기 코드와 블로킹 코드를 한 요청 안에 섞으면 두 모델의 단점을 함께 떠안기 쉽다.',
 'import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;

public class FileExplainBatch {

    static final Semaphore LLM_SLOTS = new Semaphore(10);     // 외부 API 동시 호출 상한

    static String explain(String file) throws InterruptedException {
        LLM_SLOTS.acquire();                                   // 자리가 없으면 이 가상 스레드만 기다린다
        try {
            Thread.sleep(100);                                 // 블로킹 호출 흉내: 이동안 캐리어를 내려놓는다
            return file + " 설명 완료";
        } finally {
            LLM_SLOTS.release();                               // 예외가 나도 번호표를 돌려준다
        }
    }

    public static void main(String[] args) throws Exception {
        List<String> files = new ArrayList<>();
        for (int i = 1; i <= 50; i++) files.add("File" + i + ".java");

        Instant start = Instant.now();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) { // 작업마다 새 가상 스레드
            List<Future<String>> results = new ArrayList<>();
            for (String f : files) {
                results.add(executor.submit(() -> explain(f)));
            }
            for (Future<String> r : results) r.get();          // 동기 코드처럼 기다린다
        }                                                       // close()가 남은 작업을 기다린다
        long ms = Duration.between(start, Instant.now()).toMillis();
        System.out.println("50개 처리: " + ms + "ms");          // 상한 10이라 약 500ms 이상

        Thread t = Thread.ofVirtual().name("explain-", 0).start(() ->
                System.out.println(Thread.currentThread().getName()
                        + " virtual=" + Thread.currentThread().isVirtual())); // explain-0 virtual=true
        t.join();
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/21/core/virtual-threads.html'),

-- ───────────── spring ─────────────

-- data/seed/concepts/spring/actuator.md
('Actuator (헬스 체크·메트릭)', 'spring', 'BEGINNER',
 'Spring Boot Actuator는 애플리케이션 상태 확인(health), 메트릭, 설정 정보 같은 운영용 엔드포인트를 /actuator 아래에 제공한다.',
 'Actuator는 앱에 달린 계기판 같아요. `/actuator/health` 같은 주소로 앱이 지금 건강한지 코드를 열지 않고도 밖에서 확인할 수 있게 해 줘요.', 'Actuator는 health 같은 내장 엔드포인트를 HTTP나 JMX로 노출한다. HTTP에서는 `/actuator` 뒤에 엔드포인트 ID가 붙고, 노출 범위는 `management.endpoints.web.exposure.include`로 정한다.', 'Actuator는 접근 허용(access)과 노출(exposure)을 나누고 HTTP에는 기본으로 health만 연다. 운영 정보를 쉽게 얻는 대신, 무엇을 열고 어떻게 보호할지는 개발자가 직접 책임진다.',
 '## 핵심
- `spring-boot-starter-actuator` 의존성을 추가하면 `/actuator/health`가 열린다. DB 연결 같은 하위 상태도 함께 점검한다.
- 웹에는 기본적으로 health만 노출된다. 나머지는 `management.endpoints.web.exposure.include`로 고른다.
- 로드밸런서·컨테이너 오케스트레이터의 헬스 체크, 배포 후 확인에 쓴다.
- 메트릭은 Micrometer로 수집해 Prometheus 같은 모니터링 도구로 보낸다.

## 주의
- `env`, `heapdump`, `configprops`는 비밀 값이나 메모리 내용이 드러날 수 있다. 공개 포트에 열지 않는다.
- `include: "*"` 설정은 개발용으로만 쓴다.
- Spring Security를 쓰면 actuator 경로의 접근 규칙도 따로 정한다.',
 '자동차 계기판을 떠올려 보세요. 보닛을 열지 않아도 연료와 엔진 온도를 볼 수 있죠. Actuator는 실행 중인 스프링 부트 앱에 이런 계기판을 붙여 줘요. 가장 많이 쓰는 것은 health 엔드포인트로, 앱의 기본 건강 상태를 알려 줘요.

## 용어
- 엔드포인트: 앱 상태를 보거나 조작하는 창구예요. health처럼 이미 들어 있는 것도 있고 직접 만들 수도 있어요.
- 노출(exposure): 엔드포인트를 HTTP나 JMX로 밖에서 접근할 수 있게 여는 일이에요.
- `/actuator/health`: health 엔드포인트의 기본 주소예요. HTTP에서는 `/actuator` 뒤에 엔드포인트 이름이 붙어요.

## 언제 보게 되나
- 배포한 뒤 앱이 제대로 떴는지 확인할 때 이 주소를 호출해요.
- 쿠버네티스 같은 환경에서 앱이 살아 있는지, 요청을 받을 준비가 됐는지 묻는 주소로도 써요.

보안 때문에 처음에는 HTTP로 health만 열려 있어요. 다른 엔드포인트를 더 열 때는 민감한 정보가 담겨 있지 않은지 먼저 확인하는 습관을 들이세요.', '## 핵심
- 엔드포인트는 접근이 허용되고(access) 노출되어야(exposure) 쓸 수 있다. 내장 엔드포인트는 이 조건을 만족할 때만 자동 구성된다.
- HTTP 노출은 `management.endpoints.web.exposure.include`·`exclude`로 정한다. 기본으로는 health만 HTTP에 노출된다.
- 접근 권한은 엔드포인트마다 `management.endpoint.<id>.access`로 정한다. 기본으로 shutdown과 heapdump를 뺀 엔드포인트는 접근이 제한되지 않는다.
- health 그룹(`management.endpoint.health.group.<이름>.include=db`)으로 원하는 지표만 묶을 수 있다. 쿠버네티스에서는 `/actuator/health/liveness`·`/actuator/health/readiness`가 따로 열린다.

## 순서
1. 열 엔드포인트에 민감한 정보가 담겼는지 확인한다.
2. 방화벽 뒤에 두거나 Spring Security로 보호한다.
3. 그다음 `exposure.include`를 넓힌다.
노출부터 넓히면 보호 규칙이 생기기 전까지 정보가 그대로 열리므로 이 순서를 지킨다.

## 주의
- Spring Security가 있으면 CSRF 보호가 기본으로 켜져 있어, POST가 필요한 shutdown·loggers나 PUT·DELETE 요청은 403을 받는다.
- 응답이 10초를 넘는 health 지표는 경고 로그를 남긴다. 기준은 `management.endpoint.health.logging.slow-indicator-threshold`로 바꾼다.', '## 설계 의도
- 접근 허용과 노출을 분리해 "호출할 수 있는가"와 "원격에서 보이는가"를 따로 통제한다. HTTP 기본 노출을 health로 좁힌 것은 편의보다 안전을 고른 결과다.
- `/env`·`/configprops`·`/quartz`의 값은 기본으로 `******`로 가려진다. 값을 바로 읽는 편의를 포기하고 유출 위험을 줄였다.

## 다른 선택지와 기준
- Spring Security가 있고 다른 `SecurityFilterChain`이 없으면 Boot가 health를 뺀 actuator를 보호한다. 직접 `SecurityFilterChain`을 정의하면 자동 구성이 완전히 물러나므로, `EndpointRequest.toAnyEndpoint()`로 actuator 규칙을 만들고 나머지 경로용 체인도 따로 둔다.
- 관리 포트(`management.server.port`)를 분리하면 보안상 이점이 있지만, 관리 컨텍스트는 본 앱과 포트·커넥션 풀을 공유하지 않는다.

## 실제 위험
- 분리된 포트의 프로브는 본 앱이 새 연결을 받지 못해도 성공할 수 있다. liveness·readiness 그룹은 메인 포트에도 두는 편이 낫다.
- 모든 인스턴스가 공유하는 외부 시스템을 readiness에 넣으면, 그 시스템이 내려갈 때 인스턴스가 모두 서비스에서 빠진다. 빼면 호출하는 쪽에서 서킷 브레이커 등으로 실패를 다뤄야 한다.',
 '# application.yml
management:
  endpoints:
    web:
      exposure:
        include: health, info, metrics
  endpoint:
    health:
      show-details: when-authorized

# 확인
GET /actuator/health   ->  {"status":"UP"}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-boot/reference/actuator/endpoints.html'),

-- data/seed/concepts/spring/aop.md
('AOP (관점 지향 프로그래밍)', 'spring', 'SENIOR',
 'AOP는 로깅·트랜잭션·권한 확인처럼 여러 곳에 반복되는 부가 기능을 핵심 로직과 분리해 한곳에서 적용하는 기법이다. 스프링은 프록시 객체로 이를 구현한다.',
 'AOP는 여러 방에 같은 화재경보기를 하나씩 설치하는 대신, 건물 전체에 경보 시스템을 한 번에 까는 것과 비슷해요. 트랜잭션처럼 여러 클래스에 걸친 일을 한곳에 모아 적용해요.', '`@Aspect` 클래스에 Pointcut 표현식과 Advice(`@Before`, `@AfterReturning`, `@Around` 등)를 정의하면, 스프링 AOP가 프록시로 대상 메서드 실행 앞뒤에 그 동작을 끼워 넣는다.', '스프링 AOP는 런타임 프록시로 위빙해 별도 컴파일러 없이 쓸 수 있는 대신, 조인 포인트를 메서드 실행으로만 한정한다.',
 '## 핵심
- Aspect(부가 기능 모듈), Advice(언제 무엇을 할지: `@Before`, `@Around` 등), Pointcut(어디에 적용할지)으로 구성된다.
- 스프링 AOP는 빈을 프록시로 감싸 메서드 호출 앞뒤에 끼어든다. `@Transactional`도 이 방식이다.

## 주의
- 같은 클래스 안에서 자기 메서드를 호출(self-invocation)하면 프록시를 거치지 않아 AOP가 적용되지 않는다.
- private 메서드에는 적용되지 않는다.
- 너무 넓은 Pointcut은 어디서 무엇이 실행되는지 추적하기 어렵게 만든다.',
 '건물마다 방이 많다고 생각해 보세요. 방마다 직접 경보기를 달면 하나를 바꿀 때 모든 방을 돌아다녀야 해요. 대신 건물 전체를 덮는 경보 시스템을 한 번 깔면 관리가 한곳에서 끝나요. AOP는 트랜잭션 관리처럼 여러 클래스에 공통으로 필요한 일을 이렇게 한곳에 모으는 방법이에요.

## 용어
- Aspect: 여러 클래스에 걸친 관심사(예: 트랜잭션 관리)를 묶은 모듈이에요. 스프링에서는 `@Aspect`를 붙인 평범한 클래스로 만들 수 있어요.
- Join point: 프로그램 실행 중 끼어들 수 있는 지점이에요. 스프링 AOP에서는 항상 메서드 실행을 뜻해요.
- Advice: 그 지점에서 실제로 하는 일이에요. 메서드 실행 전(before), 후(after), 앞뒤를 감싸는(around) 종류가 있어요.
- Pointcut: 어느 지점에 Advice를 적용할지 고르는 조건이에요.

## 언제 보게 되나
`@Aspect`가 붙은 클래스나 `execution(...)` 같은 표현식을 보면 AOP 코드예요. 처음에는 "어디에(Pointcut) 무엇을(Advice) 하는지"만 읽어 내도 충분해요.', '## 핵심
- Pointcut은 조인 포인트를 고르는 조건이고, 스프링은 기본으로 AspectJ 포인트컷 표현식 언어를 쓴다.
- Advice는 Pointcut과 연결되어, 조건에 맞는 모든 조인 포인트에서 실행된다.
- Advice 파라미터는 정적 타입이라 `Object` 배열 대신 반환값 타입 같은 알맞은 타입으로 받는다.

## 실행 시점
- `@Before`: 메서드 실행 전에 돈다. 예외를 던지지 않는 한 실행 흐름을 막지 못한다.
- `@AfterReturning`: 메서드가 예외 없이 정상 반환한 뒤 돈다.
- `@AfterThrowing`: 메서드가 예외를 던지고 끝났을 때 돈다.
- `@After`: 정상이든 예외든 끝나기만 하면 돈다(finally와 같다).
- `@Around`: 메서드 호출 앞뒤를 감싼다. 원래 메서드로 진행할지, 자기 값을 반환하거나 예외를 던져 건너뛸지를 직접 정한다.

## 주의
- 필요한 동작을 할 수 있는 가장 약한 Advice를 고른다. 반환값으로 캐시를 갱신하는 정도라면 `@Around`보다 `@AfterReturning`이 낫다.
- `@Around`에서는 `proceed()`를 직접 호출해야 하므로, 빠뜨리면 원래 메서드가 실행되지 않는다. 더 구체적인 Advice는 이런 실수 자체를 막는다.', '## 설계 의도
- 스프링 AOP는 다른 순수 자바 AOP 프레임워크처럼 런타임에 위빙한다. AspectJ 컴파일러나 로드 타임 위빙 없이 쓸 수 있는 대신, 조인 포인트는 메서드 실행으로만 한정된다.
- 대상 객체는 항상 프록시로 감싸이고, 프록시는 JDK 동적 프록시나 CGLIB 프록시다. Advice는 조인 포인트를 둘러싼 인터셉터 체인으로 표현된다.
- 용어는 직관적이지 않지만 스프링 고유 용어를 만들지 않고 일반 AOP 용어를 그대로 따랐다.

## 다른 선택지와 기준
- Aspect는 `@Aspect` 애너테이션 방식(@AspectJ 스타일)이나 스키마 기반 방식으로 만들 수 있다.
- Introduction으로 기존 빈에 새 인터페이스와 구현을 덧붙일 수 있다(예: `IsModified` 인터페이스로 캐싱 단순화).
- Advice 종류는 가장 덜 강력한 것을 고른다. `@Around`는 모든 경우를 덮지만 프로그래밍 모델이 복잡해지고 실수 여지가 커진다.

## 실제 가치
Pointcut은 객체 상속 구조와 무관하게 Advice를 겨냥하게 해 준다. 예를 들어 서비스 계층의 모든 비즈니스 메서드처럼 여러 객체에 흩어진 메서드에 선언적 트랜잭션을 한 번에 적용할 수 있다. 단순 인터셉션만 제공하던 이전 기술과 구분되는 지점이 이것이다.',
 '@Aspect
@Component
public class TimingAspect {

    @Around("execution(* com.example..service.*.*(..))")
    public Object measure(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.currentTimeMillis();
        try {
            return pjp.proceed();
        } finally {
            long ms = System.currentTimeMillis() - start;
            System.out.println(pjp.getSignature() + " " + ms + "ms");
        }
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/aop/introduction-defn.html'),

-- data/seed/concepts/spring/async.md
('@Async 비동기 실행', 'spring', 'JUNIOR',
 '@Async를 붙인 메서드는 부르면 호출한 쪽이 바로 반환되고, 실제 실행은 Spring `TaskExecutor`에 제출된 작업에서 일어난다. 호출자는 기다리지 않고 다른 일을 하다가, 값이 필요하면 `Future`의 `get()`으로 받는다.',
 '@Async는 세탁소에 옷을 맡기고 영수증만 받아 바로 나오는 것과 같아요. 메서드를 부른 쪽은 기다리지 않고, 실제 일은 다른 스레드가 맡아서 해요.', '`@EnableAsync`로 켜고 메서드에 `@Async`를 붙이면, 호출은 즉시 반환되고 실제 실행은 Spring `TaskExecutor`에 제출된 작업에서 일어난다. 값을 돌려주려면 `Future`나 `CompletableFuture`를 반환한다.', '`@Async`는 실행을 `TaskExecutor` 추상화에 맡겨 Java SE와 Jakarta EE 환경의 차이를 감춘다. 대신 `void` 메서드의 예외는 호출자에게 전달되지 않아 따로 처리해야 한다.',
 '## 핵심
- 설정 클래스에 `@EnableAsync`를 붙인다.
- 반환 타입은 `void` 또는 `CompletableFuture<T>`.
- Boot는 `ThreadPoolTaskExecutor`를 자동 구성한다. 이 실행기는 core·max 크기와 큐 용량을 빈 속성으로 설정한다.

## 주의
- `void` 메서드의 예외는 호출자에게 전달되지 않는다. 메서드 안에서 잡아 실패 상태를 기록하거나 `AsyncUncaughtExceptionHandler`를 둔다.
- 큐 용량은 기본으로 제한이 없어, 스레드가 모두 바쁠 때 작업이 계속 쌓이면 `OutOfMemoryError`가 날 수 있다. 큐가 무제한이면 max 크기도 효과가 없으니 큐 용량을 정해 둔다.',
 '세탁소를 떠올려 보세요. 옷을 맡기면 직원이 영수증을 주고, 나는 세탁이 끝날 때까지 기다리지 않고 다른 볼일을 봐요. 세탁은 가게 안쪽에서 따로 진행되죠. `@Async`를 붙인 메서드도 이렇게, 부른 쪽은 곧바로 다음 줄로 넘어가고 실제 일은 뒤에서 다른 스레드가 처리해요.

## 용어
- 스레드: 프로그램 안에서 일을 하나씩 처리하는 작업자예요.
- 스레드 풀: 작업자 여러 명을 미리 두고 일을 나눠 맡기는 묶음이에요.
- `TaskExecutor`: 스프링에서 "이 일을 실행해 줘"라고 맡기는 창구예요. 맡긴 일을 언제 돌릴지는 이 창구가 정해요.
- `Future`: 세탁소 영수증처럼, 나중에 결과를 찾아갈 수 있는 표예요.

## 언제 보게 되나
결과를 돌려주는 `@Async` 메서드라면 반환 타입이 `Future`나 `CompletableFuture`로 되어 있는 걸 보게 돼요. 설정 클래스에 `@EnableAsync`가 함께 있어야 동작한다는 것부터 기억해 두세요.', '## 핵심
- `@Configuration` 클래스에 `@EnableAsync`를 붙여야 `@Async`가 동작한다(`@Scheduled`는 `@EnableScheduling`).
- 값을 돌려주려면 반환 타입이 `Future`여야 한다. `CompletableFuture`를 쓰면 다음 처리 단계와 바로 조합할 수 있다.
- XML로 켤 때는 `<task:annotation-driven executor="myExecutor"/>`처럼 `@Async` 메서드를 돌릴 실행기를 `executor` 속성으로 지정한다.

## 순서
1. 호출자가 `@Async` 메서드를 부르면 즉시 반환된다.
2. 실제 실행은 `TaskExecutor`에 제출된 작업으로 큐에 들어간다.
3. `TaskExecutor`가 내부 규칙에 따라 언제 실행할지 정한다.
4. `Future`를 반환했다면 호출자는 다른 일을 하다가 `get()`으로 결과를 받는다.

## 주의
- `void` 메서드에서 던진 예외는 잡히지 않고 호출자에게 전달되지 않는다. `AsyncUncaughtExceptionHandler`로 처리한다. `Future`를 반환하면 예외는 `get()`을 부를 때 던져진다.
- `ThreadPoolTaskExecutor`는 활성 스레드가 core 크기보다 적으면 빈 스레드를 쓰고, core에 닿으면 큐에 넣고, 큐가 가득 차야 max 크기까지 스레드를 늘린다. max까지 차면 작업을 거부한다.', '## 설계 의도
- `TaskExecutor`는 `java.util.concurrent.Executor`와 같은 모양의 인터페이스(`execute(Runnable)`)다. Java SE와 Jakarta EE 환경의 차이를 이 추상화 뒤로 숨긴다.
- "executor"라는 이름은 실제 구현이 풀이라는 보장이 없음을 뜻한다. 단일 스레드이거나 동기 실행일 수도 있다.
- `@Async`에 XML 대응이 없는 이유는, 메서드가 처음부터 비동기로 설계되어야지 밖에서 비동기로 다시 선언할 대상이 아니라고 보기 때문이다.

## 다른 선택지와 기준
- `ThreadPoolTaskExecutor`: 가장 많이 쓰인다. `ThreadPoolExecutor` 설정(core·max 크기, 큐 용량)을 빈 속성으로 열고, 일시 정지·재개와 우아한 종료를 지원한다.
- `SimpleAsyncTaskExecutor`: 스레드를 재사용하지 않고 호출마다 새 스레드를 만든다. 동시 실행 한도를 둘 수 있고, `virtualThreads` 옵션으로 JDK 21 가상 스레드를 쓴다.
- 다른 종류의 `Executor`에 맞춰야 하면 `ConcurrentTaskExecutor`를 쓴다.
- `TaskDecorator`로 제출된 작업을 감싸 실행 전후 동작(로깅 등)을 끼워 넣을 수 있다.

## 실제 위험
`void` 반환은 예외가 조용히 사라지는 경로가 된다. 실패를 알아야 하는 작업이면 `Future` 계열을 반환하거나 `AsyncUncaughtExceptionHandler`를 반드시 둔다.',
 '@Configuration
@EnableAsync
public class AsyncConfig { }

@Service
public class AnalysisWorker {

    @Async
    public void run(long analysisId) {
        try {
            pipeline.execute(analysisId);
            statusService.markDone(analysisId);
        } catch (Exception e) {
            log.error("분석 실패 id={}", analysisId, e);
            statusService.markFailed(analysisId, e.getMessage());
        }
    }
}

// Controller → Service가 저장 후 다른 빈의 @Async 메서드 호출 → 즉시 202 응답',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/integration/scheduling.html'),

-- data/seed/concepts/spring/auto-configuration.md
('스프링 부트 자동 구성', 'spring', 'JUNIOR',
 '자동 구성(Auto-configuration)은 클래스패스에 있는 라이브러리와 설정값을 보고 필요한 빈을 스프링 부트가 알아서 등록해 주는 기능이다.',
 '자동 구성은 이사 갈 때 짐을 보고 알아서 가구를 배치해 주는 도우미 같아요. 추가한 라이브러리를 보고 스프링 부트가 필요한 설정을 대신 만들어 줘요.', '`@SpringBootApplication`(또는 `@EnableAutoConfiguration`)을 붙이면 Boot가 클래스패스의 jar를 보고 빈을 구성한다. 원치 않는 구성은 `exclude`·`excludeName`이나 `spring.autoconfigure.exclude`로 끈다.', '자동 구성은 비침투적이라 내 빈을 정의하면 해당 부분이 물러난다. 대신 공개 API로 보장되는 것은 자동 구성 클래스 이름뿐이고, 안쪽 설정 클래스와 빈 메서드는 내부용이다.',
 '## 핵심
- 예: HSQLDB가 클래스패스에 있고 DB 연결 빈을 직접 정의하지 않았다면 메모리 DB가 자동으로 구성된다.
- 자동 구성은 "내가 같은 빈을 직접 정의하지 않았을 때만" 동작한다(조건부 등록). 직접 정의하면 그쪽이 우선한다.
- 원치 않는 자동 구성 클래스는 `@SpringBootApplication`의 `exclude` 속성으로 끈다.

## 주의
- 어떤 자동 구성이 왜 적용됐는지 알려면 `--debug`로 실행해 콘솔에 찍히는 조건 평가 보고서를 본다.
- `@SpringBootApplication`이나 `@EnableAutoConfiguration`은 둘 중 하나만, 주 `@Configuration` 클래스에 한 번만 붙인다.
- 자동 구성 클래스에서 공개 API로 보는 것은 클래스 이름뿐이다. 안쪽의 중첩 설정 클래스나 빈 메서드는 내부용이라 직접 쓰지 않는다.',
 '이사를 도와주는 사람을 떠올려 보세요. 침대와 책상이 들어오는 걸 보고 "여기는 침실이겠구나" 하고 알아서 배치해 줘요. 내가 직접 놓은 가구가 있으면 그 자리는 건드리지 않아요. 스프링 부트의 자동 구성도 이렇게 내가 추가한 라이브러리를 보고 필요한 설정을 대신 만들어 줘요.

## 용어
- 클래스패스: 내가 추가한 jar 의존성이 올라가는 자리로, 자동 구성은 여기에 무엇이 있는지 보고 움직여요.
- `DataSource`: DB 연결을 맡는 빈이에요. 내가 직접 만들면 Boot가 준비한 기본 내장 DB 지원은 물러나요.
- `@SpringBootApplication`: 메인 클래스에 붙는 애너테이션으로, 자동 구성을 켜는 역할도 해요.

## 언제 보게 되나
- 예를 들어 HSQLDB가 클래스패스에 있고 DB 연결 빈을 직접 만들지 않았다면, Boot가 메모리 DB를 알아서 구성해요.
- 메인 클래스에 `@SpringBootApplication`이 붙어 있다면 그 앱은 자동 구성을 켜 둔 거예요.

궁금하면 앱을 `--debug`로 실행해 보세요. 어떤 자동 구성이 왜 적용됐는지 콘솔에 보고서가 찍혀요.', '## 핵심
- 자동 구성은 `@Configuration` 클래스 하나에 `@EnableAutoConfiguration`이나 `@SpringBootApplication`을 붙여야 켜진다. 둘 중 하나만, 주 설정 클래스에 한 번만 붙인다.
- 내 `DataSource` 빈을 추가하면 기본 내장 DB 지원이 물러난다.
- 엔티티·Spring Data 리포지토리 같은 것은 기본 자동 구성 패키지에서 찾으며, 이 패키지는 `@EnableAutoConfiguration`(직접 붙였거나 `@SpringBootApplication`에 들어 있는 것)이 정한다. 다른 패키지는 `@AutoConfigurationPackage`로 더한다.

## 끄는 방법
- 클래스를 알면 `@SpringBootApplication(exclude = { DataSourceAutoConfiguration.class })`.
- 클래스가 클래스패스에 없으면 `excludeName`에 전체 이름을 쓴다.
- 설정 파일에서는 `spring.autoconfigure.exclude`를 쓴다. 애너테이션과 속성을 함께 써도 된다.

## 디버깅 순서
1. 이상한 빈이 생기면 먼저 `--debug`로 실행해 조건 보고서를 본다.
2. 원인이 된 자동 구성 클래스 이름을 찾는다.
3. 그 이름으로 `exclude`하거나 내 빈을 정의해 대체한다.
짐작으로 빈을 덮어쓰기보다 보고서부터 보는 편이 진짜 원인을 찾기 쉽다.', '## 설계 의도
- 자동 구성은 비침투적이다. 언제든 내 설정을 정의해 자동 구성의 특정 부분만 대체할 수 있어, 문서도 이를 자동 구성을 점진적으로 바꿔 나가는 방식으로 설명한다.
- 켜는 지점을 `@EnableAutoConfiguration` 하나로 모았다. 여러 곳에 붙이지 말고 주 `@Configuration` 클래스 한 곳에만 둔다.

## 공개 API의 경계
- 자동 구성 클래스는 public이지만 공개 API로 보는 것은 클래스 이름뿐이다. 이름은 끄는 데 쓰라고 공개된 것이다.
- 안쪽의 중첩 설정 클래스나 빈 메서드는 내부용이며, 문서도 이를 직접 쓰지 말라고 권한다.

## 다른 선택지와 기준
- 특정 자동 구성이 맞지 않으면 내 빈을 정의해 물러나게 하는 방법과 `exclude`로 아예 끄는 방법이 있다. 일부만 바꾸고 싶으면 빈 정의, 그 기능 전체가 필요 없으면 `exclude`가 맞다.
- 끌 클래스가 클래스패스에 없으면 `excludeName`, 설정 파일에서 끄려면 `spring.autoconfigure.exclude` 속성을 쓴다.
- 어떤 자동 구성이 왜 적용됐는지는 `--debug`가 남기는 조건 보고서가 근거다.',
 '# application.yml 만으로 DataSource와 MyBatis SqlSessionFactory가 자동 구성된다
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/app
    username: app
    password: change-me
mybatis:
  mapper-locations: classpath:mapper/**/*.xml',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-boot/reference/using/auto-configuration.html'),

-- data/seed/concepts/spring/bean-lifecycle.md
('빈 생명주기 콜백 (@PostConstruct·@PreDestroy)', 'spring', 'JUNIOR',
 '빈이 의존성을 모두 받은 뒤 한 번 할 준비 작업은 `@PostConstruct`, 컨테이너가 닫힐 때 할 정리 작업은 `@PreDestroy` 메서드에 둔다. 스프링 인터페이스에 묶이지 않는 방식이라 권장된다.',
 '빈 생명주기 콜백은 가게 문을 열 때 하는 개점 준비와 문을 닫을 때 하는 마감 정리를 정해 두는 체크리스트 같아요. 스프링이 알맞은 때에 그 메서드를 불러 줘요.', '`@PostConstruct` 메서드는 빈이 의존성을 받은 뒤 초기화 단계에서, `@PreDestroy` 메서드는 컨테이너가 빈을 없앨 때 불린다. `InitializingBean`·`@Bean(initMethod)`와 함께 쓰면 애너테이션이 먼저 불린다.', 'JSR-250 애너테이션을 권장하는 까닭은 빈이 스프링 인터페이스에 묶이지 않기 때문이다. 다만 초기화 콜백은 싱글턴 생성 잠금 안에서 돌므로, 외부 빈을 부르는 작업은 모든 싱글턴이 준비된 뒤의 콜백으로 미뤄야 한다.',
 '## 핵심
- 초기화 콜백 방식은 `@PostConstruct`, `InitializingBean.afterPropertiesSet()`, `@Bean(initMethod = "...")` 세 가지다.
- 소멸 콜백 방식은 `@PreDestroy`, `DisposableBean.destroy()`, `@Bean(destroyMethod = "...")` 세 가지다.
- 여러 방식을 함께 쓰면 초기화는 `@PostConstruct` → `afterPropertiesSet()` → 지정한 init 메서드, 소멸은 `@PreDestroy` → `destroy()` → 지정한 destroy 메서드 순으로 불린다.
- 문서는 `InitializingBean`·`DisposableBean` 대신 `@PostConstruct`·`@PreDestroy`나 일반 메서드 지정을 권한다. 코드가 스프링에 불필요하게 묶이기 때문이다.

## 주의
- `@PostConstruct`를 포함한 초기화 메서드는 컨테이너의 싱글턴 생성 잠금 안에서 실행된다. 설정 검사나 자료 구조 준비만 하고, 다른 빈을 불러 일을 시키는 작업은 넣지 않는다. 초기화 교착 상태 위험이 있다.
- 무거운 준비 작업(예: 비동기 DB 준비)은 `SmartInitializingSingleton.afterSingletonsInstantiated()`나 `@EventListener(ContextRefreshedEvent.class)`로 옮긴다.
- 초기화 콜백은 AOP 인터셉터가 적용되기 전의 원래 빈에서 불린다.',
 '빵집을 떠올려 보세요. 아침에 문을 열기 전에 오븐을 켜고 진열대를 정리하고, 밤에 문을 닫을 때 오븐을 끄고 남은 빵을 정리하죠. 스프링 빈에도 이런 "개점 준비"와 "마감 정리" 시간이 있어요.

`@PostConstruct`를 붙인 메서드는 빈이 필요한 부품을 다 받은 다음 한 번 불려요. 설정 값이 올바른지 확인하는 일에 알맞아요. `@PreDestroy`를 붙인 메서드는 앱이 꺼질 때 불려서, 열어 둔 자원을 정리하는 데 써요.

## 용어
- 빈(bean): 스프링이 만들어 관리하는 객체예요.
- 생명주기: 빈이 만들어지고, 준비되고, 쓰이다가, 없어지는 전체 과정이에요.
- 콜백(callback): 정해진 때가 되면 스프링이 대신 불러 주는 메서드예요.
- 컨테이너: 빈을 만들고 관리하는 스프링의 본체예요.
- JSR-250: `@PostConstruct`·`@PreDestroy`를 정한 자바 표준 규격 이름이에요.

## 언제 보게 되나요
캐시를 미리 채우거나 설정 값을 검사하는 코드에 `@PostConstruct`가 붙어 있는 것을 볼 수 있어요. 그 메서드 안에서 무엇을 하는지 살펴보면 앱이 켜질 때 어떤 일이 일어나는지 알 수 있어요.', '## 핵심
- 자바 설정에서는 `@Bean(initMethod = "init", destroyMethod = "close")`처럼 일반 메서드를 콜백으로 지정할 수 있다.
- 같은 메서드 이름을 여러 방식으로 지정하면 그 메서드는 한 번만 불린다.
- 자바 설정의 `@Bean`은 공개 `close`·`shutdown` 메서드를 소멸 메서드로 추론하는 것이 기본 동작이다. `AutoCloseable`·`Closeable` 구현체가 여기에 맞는다.

## 순서
1. 생성자가 불리고 의존성이 주입된다.
2. 초기화: `@PostConstruct` → `afterPropertiesSet()` → 지정한 init 메서드.
3. `@PostConstruct`가 끝나야 빈이 완전히 초기화되어 다른 곳에 공개될 준비가 된 것으로 본다.
4. 모든 일반 싱글턴 초기화가 끝난 뒤 `afterSingletonsInstantiated()`나 `ContextRefreshedEvent` 리스너가 불린다.
5. 컨테이너가 닫히면 `@PreDestroy` → `destroy()` → 지정한 destroy 메서드.

컨테이너는 의존성을 모두 넣은 직후에 초기화 콜백을 부른다고 보장한다. 그래서 생성자 대신 초기화 메서드에서 주입된 값을 검사하는 편이 안전하다.

## 주의
- 초기화 메서드는 싱글턴 생성 잠금 안에서 돌므로 외부 빈에 일을 시키지 말고, 4단계 콜백으로 옮긴다.
- 초기화 콜백 시점에는 AOP 프록시가 아직 적용되지 않았다. `@Transactional` 같은 동작을 기대하는 작업은 초기화 메서드에 두지 않는다.', '## 설계 의도
콜백 방식을 세 가지로 둔 것은 결합도를 고르게 하려는 것이다. 문서는 스프링 인터페이스(`InitializingBean`·`DisposableBean`) 대신 JSR-250 애너테이션이나 일반 메서드 지정을 권한다. 앞의 것은 빈 코드를 스프링에 불필요하게 묶는다.

## 다른 선택지
- 클래스를 고칠 수 없거나 외부 라이브러리 객체라면 `@Bean(initMethod, destroyMethod)`로 지정한다.
- 모든 싱글턴이 준비된 뒤 할 무거운 작업은 `SmartInitializingSingleton`이나 `ApplicationListener<ContextRefreshedEvent>`(또는 `@EventListener(ContextRefreshedEvent.class)`)로 둔다. 이 콜백들은 싱글턴 생성 잠금 밖에서 불린다.
- 시작·정지 자체를 다뤄야 하면 `Lifecycle`·`SmartLifecycle`을 쓴다. `SmartLifecycle`은 단계(phase) 값이 낮을수록 먼저 시작하고 나중에 멈춘다.

## 위험
- `@PostConstruct`에서 다른 빈을 불러 일을 시키면 초기화 교착 상태 위험이 있다.
- 정지 알림이 소멸 전에 온다는 보장은 없다. 실행 중인 컨텍스트를 새로 고치거나(hot refresh) 새로 고침 시도가 멈췄을 때는 소멸 메서드만 불리므로, 꼭 해야 할 정리는 소멸 콜백에 둔다.',
 'import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// 호출 순서를 보이려고 세 방식을 한 클래스에 모았다 (실제로는 애너테이션 하나씩이면 충분하다)
class UploadStorage implements InitializingBean, DisposableBean, SmartInitializingSingleton {
    private final String dir;

    UploadStorage(String dir) { this.dir = dir; } // 생성자: 값만 받는다

    @PostConstruct
    void validate() {                       // 1. 설정 검사만 (싱글턴 생성 잠금 안)
        if (dir.isBlank()) throw new IllegalStateException("업로드 폴더가 비어 있음");
        System.out.println("1 @PostConstruct");
    }

    @Override public void afterPropertiesSet() { System.out.println("2 afterPropertiesSet"); }

    void init() { System.out.println("3 initMethod"); }

    @Override public void afterSingletonsInstantiated() {
        System.out.println("4 모든 싱글턴 준비 뒤: 무거운 준비 작업은 여기서");
    }

    @PreDestroy void flush() { System.out.println("5 @PreDestroy"); }

    @Override public void destroy() { System.out.println("6 DisposableBean.destroy"); }

    void close() { System.out.println("7 destroyMethod"); }
}

@Configuration
class StorageConfig {
    @Bean(initMethod = "init", destroyMethod = "close")
    UploadStorage uploadStorage() { return new UploadStorage("./uploads"); }
}

class LifecycleDemo {
    public static void main(String[] args) {
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(StorageConfig.class)) {
            ctx.getBean(UploadStorage.class); // 시작하며 1 → 2 → 3 → 4
        } // 닫히며 5 → 6 → 7
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/beans/factory-nature.html'),

-- data/seed/concepts/spring/bean-scope.md
('빈 스코프', 'spring', 'JUNIOR',
 '빈 스코프는 빈 인스턴스가 얼마나 오래, 몇 개 존재하는지를 정한다. 기본은 싱글톤이고, 필요하면 prototype·request·session 스코프를 쓴다.',
 '빈 스코프는 물건을 모두가 같이 쓰는 공용품으로 둘지, 손님마다 새로 내주는 일회용품으로 둘지 정하는 규칙이에요. 기본은 하나를 모두가 같이 쓰는 싱글톤이에요.', '스코프는 빈 정의 하나로 인스턴스가 몇 개, 얼마 동안 만들어지는지 정한다. singleton은 컨테이너에 하나, prototype은 주입·`getBean()` 요청마다 새로, request·session은 HTTP 요청·세션마다 하나다.', '기본 싱글톤은 인스턴스를 캐시해 공유하므로 상태 없는 빈에 맞는다. 더 짧은 스코프 빈을 긴 스코프에 넣으려면 스코프 프록시라는 간접 계층을 받아들여야 한다.',
 '## 핵심
- singleton: 컨테이너당 하나. 대부분의 서비스·매퍼가 여기에 해당한다.
- prototype: 요청할 때마다 새로 만든다. 컨테이너는 만든 뒤 소멸을 관리하지 않는다.
- request·session: 웹 요청·HTTP 세션마다 하나. 요청 추적 ID처럼 요청 단위 정보를 담을 때 쓴다.

## 실무에서
- 대부분은 싱글톤 + 상태 없는(stateless) 빈으로 충분하다. 다른 스코프가 필요해 보이면 먼저 "메서드 파라미터로 넘기면 되지 않나"를 생각한다.
- 싱글톤 빈이 더 짧은 스코프(request·prototype) 빈을 쓰려면 `ObjectProvider`로 꺼내거나 스코프 프록시(`proxyMode`)를 쓴다.

## 주의
- 싱글톤 빈이 prototype 빈을 생성자로 주입받으면 처음 한 번만 만들어진다.
- 싱글톤 빈에 변경 가능한 필드를 두면 요청끼리 값이 섞인다(동시성 문제).',
 '카페를 떠올려 보세요. 정수기는 하나를 모든 손님이 같이 써요. 반면 컵은 손님마다 새로 내주고, 손님이 떠나면 치워요. 스프링의 빈도 이렇게 "하나를 모두가 공유할지", "요청마다 새로 만들지"를 정할 수 있고, 이 규칙을 스코프라고 불러요.

## 용어
- 빈: 스프링 컨테이너가 만들어 관리하는 객체예요.
- singleton(싱글톤): 컨테이너 안에 딱 하나만 만들어 모두가 같이 쓰는 방식이에요. 따로 정하지 않으면 이게 기본이에요.
- prototype(프로토타입): 빈을 달라고 할 때마다 새로 만들어 주는 방식이에요.
- request·session: 웹 앱에서 HTTP 요청 하나, 또는 로그인 세션 하나마다 따로 만드는 방식이에요.

## 언제 보게 되나
대부분의 서비스 클래스는 기본값인 싱글톤이라 스코프 설정을 볼 일이 드물어요. 요청마다 다른 값을 담아야 하는 객체를 만들 때 request나 session 스코프를 만나게 돼요. 그때는 "이 객체가 누구와 공유되는가"를 먼저 떠올려 보세요.', '## 핵심
- singleton: 컨테이너가 정확히 한 인스턴스를 만들어 싱글톤 캐시에 두고, 이후 모든 요청에 그 객체를 돌려준다.
- prototype: 다른 빈에 주입되거나 `getBean()`으로 요청될 때마다 새 인스턴스를 만든다. 상태가 있는 빈은 prototype, 상태 없는 빈은 singleton이 원칙이다.
- request·session: 요청(또는 세션)마다 인스턴스가 따로 생기고, 그 요청이 끝나거나 세션이 버려지면 함께 버려진다. 다른 요청은 그 상태 변화를 보지 못한다.
- request·session·application·websocket 스코프는 웹용 `ApplicationContext`에서만 쓸 수 있다. 일반 컨테이너에서 쓰면 알 수 없는 스코프라며 `IllegalStateException`이 난다.

## 순서
싱글톤 빈의 의존성은 그 싱글톤이 만들어질 때 한 번만 해석·주입된다.
1. 컨테이너가 싱글톤 빈을 만든다.
2. 그 순간 prototype 의존성을 새로 하나 만들어 넣는다.
3. 이후로는 그 하나만 계속 쓰인다.
그래서 싱글톤에 prototype을 주입해도 매번 새 객체를 받지 못한다. 실행 중에 여러 번 새 인스턴스가 필요하면 메서드 주입(Method Injection)을 쓴다.

## 주의
싱글톤 빈에 session 스코프 빈을 그냥 주입하면 처음 주입된 객체 하나만 계속 쓴다. 스코프 프록시(`<aop:scoped-proxy/>`)로 감싸야 세션마다 맞는 객체로 위임된다.', '## 설계 의도
- 싱글톤을 기본으로 두고 캐시해 공유하는 구조는 상태 없는 빈을 전제한다. DAO가 보통 prototype이 아닌 것도 대화 상태를 들고 있지 않기 때문이다.
- 의존성을 생성 시점에 한 번만 주입하는 단순한 모델을 택했다. 그 대가로 짧은 스코프 빈을 긴 스코프에 넣을 때 별도 장치가 필요하다.

## 다른 선택지와 기준
- 스코프 프록시: 대상과 같은 공개 인터페이스를 가진 프록시를 주입하고, 호출 때마다 현재 스코프(요청·세션)에서 진짜 객체를 꺼내 위임한다. 쓰는 쪽은 프록시인 줄 모른다.
- 메서드 주입: 싱글톤이 실행 중 prototype 새 인스턴스를 여러 번 얻어야 할 때 쓴다.
- `HttpServletRequest`·`HttpSession` 같은 객체는 타입 기반 자동 주입으로 바로 받을 수 있다. 이때도 스프링은 보통 프록시를 넣으므로 싱글톤 빈에서도 동작한다.
- 스코프는 확장할 수 있어 `registerScope(..)`나 `CustomScopeConfigurer`로 직접 등록한다. 단, 기존 스코프를 재정의하는 것은 나쁜 관행이고 singleton·prototype은 덮어쓸 수 없다.

## 실제 위험
웹 스코프는 singleton·prototype과 달리 약간의 초기 설정이 필요하다. `DispatcherServlet`·`RequestContextListener`·`RequestContextFilter`가 HTTP 요청을 처리 스레드에 묶어 줘야 호출 체인 아래에서 request·session 빈을 쓸 수 있다. 웹 스코프 빈을 요청 처리 밖(예: 별도 스레드)에서 쓰려 한다면 이 바인딩이 있는지부터 확인한다.',
 '@Component
@RequestScope                        // 요청마다 새 인스턴스, 싱글톤에는 프록시가 주입된다
public class RequestContext {
    private final String traceId = UUID.randomUUID().toString();
    public String traceId() { return traceId; }
}

@Service
public class AnalysisService {
    private final RequestContext requestContext;

    public AnalysisService(RequestContext requestContext) {
        this.requestContext = requestContext;
    }

    public void request() {
        log.info("[{}] 분석 요청", requestContext.traceId());
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/beans/factory-scopes.html'),

-- data/seed/concepts/spring/cacheable.md
('캐시 추상화 (@Cacheable)', 'spring', 'JUNIOR',
 '@Cacheable을 붙인 메서드는 같은 인자로 다시 호출되면 메서드를 실행하지 않고 저장해 둔 결과를 돌려준다. 캐시는 키-값 저장소라서 호출마다 인자로 키를 만들어 저장한 값을 찾는다.',
 '@Cacheable은 자주 받는 질문의 답을 메모장에 적어 두는 것과 같아요. 같은 질문이 다시 오면 다시 계산하지 않고 적어 둔 답을 바로 돌려줘요.', '`@Cacheable("books")`는 결과를 캐시에 넣고 같은 인자로 다시 부르면 메서드를 건너뛰고 캐시 값을 돌려준다. `@CachePut`은 항상 실행해 캐시를 갱신하고, `@CacheEvict`는 캐시를 비운다.', '캐시 추상화는 애너테이션 선언만으로 캐시 채우기·갱신·삭제를 분리해 준다. 대신 기본 키 생성기는 모든 메서드 시그니처에 맞지 않아, 메서드마다 SpEL `key`로 키를 정하는 방식이 권장된다.',
 '## 핵심
- 클래스에 `@CacheConfig("books")`를 붙이면 캐시 이름 같은 설정을 메서드들이 공유하지만, 그것만으로 캐시가 켜지지는 않는다.
- `@Cacheable(cacheNames = "concepts", key = "#id")`: 결과를 저장하고 재사용한다.
- `@CacheEvict`: 데이터가 바뀔 때 캐시를 지운다. `@CachePut`: 항상 실행하고 결과로 캐시를 갱신한다.
- 캐시는 설정된 `CacheManager`에서 가져오며, 예를 들어 `CaffeineCacheManager`를 `cacheManager` 빈으로 둘 수 있다.

## 주의
- 캐시에 낡은 데이터가 남지 않게 하려면 데이터를 바꾸는 경로에 `@CacheEvict`를 함께 두는 편이 안전하다.
- `<cache:annotation-driven/>`을 DispatcherServlet의 `WebApplicationContext`에 두면 같은 컨텍스트의 컨트롤러만 살피고 서비스의 캐시 애너테이션은 찾지 않는다.
- 캐시된 값은 호출자의 컨텍스트와 상관없이 돌려주므로, 결과를 바꾸는 값은 메서드 인자로 넘겨 키에 들어가게 한다.',
 '도서관 안내 데스크를 떠올려 보세요. "이 책 어디 있어요?"라는 질문을 받을 때마다 서고를 다 뒤지면 오래 걸려요. 그래서 한 번 찾은 위치를 메모장에 적어 두고, 같은 질문이 오면 메모를 보고 바로 답해요. `@Cacheable`을 붙인 메서드도 이렇게 결과를 저장해 두고, 같은 인자로 다시 불리면 메서드를 실행하지 않고 저장한 값을 돌려줘요.

## 용어
- 캐시: 기본적으로 키와 값을 짝지어 두는 저장소예요.
- 키: 캐시에서 값을 찾는 이름표로, 메서드를 부를 때마다 인자로 만들어져요.
- 캐시 비우기(evict): 캐시에서 낡았거나 안 쓰는 데이터를 지우는 일이에요.

## 언제 보게 되나
책을 찾는 메서드 위에 `@Cacheable("books")`가 붙어 있으면, 그 결과를 `books`라는 캐시에 담아 둔다는 뜻이에요. 처음에는 `@Cacheable`과 `@CacheEvict`가 각각 어느 메서드에 붙어 있는지 짝지어 보며 읽어 보세요.', '## 핵심
- `@Cacheable`에는 최소한 캐시 이름이 필요하다. `@Cacheable({"books", "isbns"})`처럼 여러 캐시를 줄 수도 있다.
- 키는 기본으로 `KeyGenerator`(`SimpleKeyGenerator`)가 인자로 만든다. 인자가 여러 개면 복합 키를 쓴다.
- `key = "#isbn"`처럼 SpEL로 필요한 인자(또는 그 속성)만 골라 키를 만들 수 있다. 메서드 시그니처가 제각각이라 기본 생성기보다 이 방식이 권장된다.
- `condition = "#name.length() < 32"`처럼 캐시를 적용할 조건을 걸 수 있다.

## 애너테이션별 실행 방식
- `@Cacheable`: 캐시에 값이 있으면 메서드 호출을 건너뛴다. 결과를 캐시에 넣어야 하므로 반환값이 필요하다.
- `@CachePut`: 메서드를 항상 실행하고 그 결과를 캐시에 넣는다. 흐름 최적화가 아니라 캐시 채우기용이다.
- `@CacheEvict`: 캐시에서 데이터를 지우는 트리거다. 반환값을 쓰지 않으므로 `void` 메서드에도 붙일 수 있고, `allEntries = true`면 키 하나가 아니라 캐시 전체를 비운다.
- `@Caching`: 키나 조건이 다른 같은 종류의 애너테이션을 한 메서드에 여러 개 붙일 때 쓴다.

## 주의
- `key`와 `keyGenerator`는 함께 쓸 수 없다. 둘 다 지정하면 예외가 난다. `cacheManager`와 `cacheResolver`도 마찬가지다.
- 메서드 결과 `#result`는 `unless`, `@CachePut`의 식, `beforeInvocation`이 false인 `@CacheEvict`의 식에서만 쓸 수 있다. 결과를 보고 저장을 막으려면 `unless = "#result.hardback"`처럼 `unless`를 쓴다.', '## 설계 의도
- 채우기(`@Cacheable`)·갱신(`@CachePut`)·삭제(`@CacheEvict`)를 별도 애너테이션으로 나눠 각 메서드의 의도를 선언으로 드러낸다.
- `@Cacheable`·`@CachePut`·`@CacheEvict`·`@CacheConfig`는 메타 애너테이션으로 쓸 수 있다. 키나 조건까지 적은 캐시 선언을 `@SlowService` 같은 내 애너테이션 하나로 바꾸면 선언 중복이 사라지고, 코드에 `org.springframework` import를 들일 수 없을 때도 쓸모 있다.

## 다른 선택지와 기준
- 키: 메서드별 SpEL `key`가 기본 권장이고, 규칙이 복잡하거나 공유해야 하면 `keyGenerator` 빈을 지정한다.
- 캐시 선택: 고정이면 `cacheManager`, 실행 시점 인자로 캐시를 골라야 하면 `CacheResolver`를 쓴다. 둘을 같이 주면 `CacheResolver`가 지정한 `CacheManager`를 무시한다.

## 실제 위험
- Spring 4.0 이전 키 전략은 인자의 `hashCode()`만 봐서 키 충돌이 날 수 있었다. 예전 `DefaultKeyGenerator`를 되살릴 때는 이 점을 감안한다.
- 리액티브 메서드에 붙이면 `Mono`는 발행된 객체를, `Flux`는 미리 모은 목록을 통째로 저장하는 거친 방식이다. 조합·배압이 얽힌 정교한 리액티브 흐름에는 맞지 않는다.
- `@Retryable`과 함께 쓰면 재시도 Advice가 가장 바깥에 놓여, 매 재시도가 캐시를 먼저 확인한다.',
 '@Configuration
@EnableCaching
public class CacheConfig { }

@Service
public class ConceptService {

    @Cacheable(cacheNames = "concept", key = "#id")
    public ConceptResponse get(long id) {
        return ConceptResponse.from(conceptMapper.findById(id));
    }

    @CacheEvict(cacheNames = "concept", key = "#id")
    @Transactional
    public void update(long id, ConceptUpdateRequest req) {
        conceptMapper.update(id, req);
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/integration/cache/annotations.html'),

-- data/seed/concepts/spring/component-scan.md
('컴포넌트 스캔과 스테레오타입', 'spring', 'BEGINNER',
 '컴포넌트 스캔은 지정한 패키지 아래에서 @Component 계열 어노테이션이 붙은 클래스를 찾아 자동으로 빈으로 등록하는 기능이다.',
 '컴포넌트 스캔은 출석부 없이 이름표를 단 학생만 골라 출석을 부르는 것과 같아요. `@Component` 같은 이름표가 붙은 클래스를 스프링이 찾아 알아서 빈으로 등록해요.', '`@ComponentScan`(XML은 `<context:component-scan>`)이 지정한 패키지의 클래스패스를 훑어 `@Component`·`@Service`·`@Repository`·`@Controller`·`@Configuration`이 붙은 클래스를 빈으로 등록한다.', '컴포넌트 스캔은 빈 등록을 XML 대신 클래스 위 애너테이션으로 옮겨 설정을 줄인다. 대신 무엇이 등록되는지가 패키지 구조와 필터 규칙에 흩어져 한눈에 보이지 않는다.',
 '## 핵심
- `@Component`와 그 특수화인 `@Service`, `@Repository`, `@Controller`(`@RestController`)를 스테레오타입 어노테이션이라 한다.
- 스프링 부트는 `@SpringBootApplication`이 붙은 클래스의 패키지와 하위 패키지를 스캔한다.
- 역할별 어노테이션은 의도를 드러내고, `@Repository`는 DB 예외 변환 같은 추가 기능도 받는다.

## 주의
메인 클래스보다 바깥 패키지에 둔 클래스는 스캔되지 않아 "빈을 찾을 수 없음" 오류가 난다.',
 '교실에서 선생님이 출석부 없이 "이름표 단 사람 손 드세요"라고 하는 장면을 떠올려 보세요. 이름표를 단 학생만 출석으로 처리되죠. 컴포넌트 스캔도 정해 둔 패키지 안을 돌아다니며 `@Component` 같은 이름표가 붙은 클래스만 찾아 스프링이 관리하는 객체로 등록해요.

## 용어
- 빈: 스프링이 만들어 관리하는 객체예요.
- 스테레오타입 애너테이션: 클래스의 역할을 알려 주는 이름표예요. `@Component`가 기본이고, `@Service`(서비스), `@Repository`(DB 접근), `@Controller`(화면·요청 처리)가 역할별 이름표예요.
- 패키지: 클래스를 묶어 두는 폴더 같은 단위예요. 스캔은 정해진 패키지와 그 아래를 살펴봐요.

## 언제 보게 되나
서비스 클래스 위에 `@Service`, DB 접근 클래스 위에 `@Repository`가 붙어 있는 것을 거의 모든 스프링 프로젝트에서 보게 돼요. 덕분에 빈을 하나하나 직접 등록하지 않아도 돼요.', '## 핵심
- 기본으로 감지되는 후보는 `@Component`·`@Repository`·`@Service`·`@Controller`·`@Configuration`, 그리고 `@Component`를 메타 애너테이션으로 단 사용자 애너테이션이 붙은 클래스뿐이다.
- `@Service`는 `@Component`로 메타 애너테이션되어 있어 `@Component`와 똑같이 처리된다. `@RestController`는 `@Controller`와 `@ResponseBody`를 합친 합성 애너테이션이다.
- 패키지는 `{"org.example.config", "org.example.service.**"}`처럼 여러 개나 패턴으로 줄 수 있다.
- 빈 이름은 `@Service("myMovieLister")`처럼 지정하지 않으면 클래스 이름 첫 글자를 소문자로 바꾼 값이 된다(`MovieFinderImpl` → `movieFinderImpl`).

## 순서
1. `@ComponentScan`(Boot에서는 `@SpringBootApplication`에 들어 있음)이 정한 기준 패키지 아래 클래스를 훑는다.
2. 기본 필터에 맞는 클래스(위 애너테이션이 붙은 것)만 후보로 고른다.
3. 후보를 빈으로 등록하고, 컨테이너가 인스턴스를 만들면서 생성자 등으로 의존성을 주입한다.

스캔이 후보를 빈으로 등록해야 컨테이너가 그 빈을 다른 빈에 주입할 수 있다.

## 범위 조정
- `includeFilters`·`excludeFilters`에 `type`과 `expression`(또는 패턴)을 주어 후보를 더하거나 뺀다.
- `useDefaultFilters = false`면 위의 기본 감지가 꺼지고 필터로 고른 것만 등록된다.

## 주의
- 서비스 계층에는 `@Component`보다 `@Service`가 낫다. 도구 처리나 Aspect 연결에 더 알맞고, 앞으로 추가 의미가 붙을 수도 있다.
- `@Repository`는 영속 계층의 자동 예외 변환 대상 표시로도 쓰이므로 DAO에 붙인다.', '## 설계 의도
- 스테레오타입을 역할별로 나눈 것은 등록만이 아니라 도구 처리와 Aspect 연결을 위한 표지이기도 하다. 역할별 애너테이션은 포인트컷의 좋은 대상이 된다.
- 메타 애너테이션 구조 덕분에 내 애너테이션도 `@Component`로 메타 애너테이션하면 스캔 대상이 된다.

## 다른 선택지와 기준
- 스캔 외에 `@Component` 클래스 안의 `@Bean` 메서드로 빈 정의를 기여할 수도 있다. 이 메서드에는 `@Qualifier`·`@Scope`·`@Lazy`를 함께 단다.
- 이름 생성 규칙을 바꾸려면 `BeanNameGenerator`(XML `name-generator`), 스코프 해석은 `scope-resolver`, 비싱글톤 스코프용 프록시는 `scoped-proxy`(`no`·`interfaces`·`targetClass`)로 조정한다.
- 주입 지점의 `@Lazy`는 지연 해석 프록시를 넣지만 기능이 제한적이다. 선택적 의존성과 얽힌 복잡한 지연 처리는 `ObjectProvider`가 권장된다.

## 실제 위험
- Spring Framework 6.1부터 관례 기반 스테레오타입 이름 지원이 폐기 예정이다. 사용자 스테레오타입은 `@AliasFor(annotation = Component.class, attribute = "value")`로 명시적 별칭을 둬야 한다.
- 자바 모듈 시스템에서는 컴포넌트 클래스가 `module-info`에서 export되어야 하고, 비공개 멤버를 스프링이 호출해야 하면 `opens`로 열어야 한다.',
 'package com.example.app;

@SpringBootApplication   // com.example.app 이하를 스캔
public class App { }

package com.example.app.user;

@Service                 // 자동으로 빈 등록
public class UserService { }',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/beans/classpath-scanning.html'),

-- data/seed/concepts/spring/configuration-bean.md
('@Configuration과 @Bean', 'spring', 'JUNIOR',
 '@Configuration 클래스 안의 @Bean 메서드는 반환한 객체를 빈으로 등록한다. 직접 만든 클래스가 아니라 라이브러리 객체를 빈으로 쓰거나 생성 과정을 코드로 제어할 때 쓴다.',
 '`@Bean`은 스프링에게 "이 물건은 내가 직접 만들어 줄 테니 맡아서 관리해 줘"라고 건네는 방법이에요. 메서드가 만든 객체가 그대로 빈이 돼요.', '`@Configuration`이나 `@Component` 클래스의 메서드에 `@Bean`을 붙이면, 반환 타입의 빈 정의가 `ApplicationContext`에 등록된다. 빈 이름은 기본으로 메서드 이름이다.', '`@Bean` 메서드는 객체 생성 과정을 자바 코드로 직접 제어하게 해 준다. 대신 반환 타입을 넓게 선언하면 컨테이너가 실제 타입을 늦게 알게 되어 타입 매칭이 흔들릴 수 있다.',
 '## 핵심
- 컴포넌트 스캔은 내가 만든 클래스에, `@Bean`은 외부 라이브러리 객체(예: `PasswordEncoder`, `RestClient`)에 주로 쓴다.
- 메서드 이름이 기본 빈 이름이 된다.
- `@Configuration` 클래스에서 다른 `@Bean` 메서드를 호출해도 같은 싱글톤 빈이 반환된다.

## 주의
같은 타입 빈이 둘 이상이면 주입할 때 모호해진다. `@Primary`나 `@Qualifier`로 고른다.',
 '빵집을 떠올려 보세요. 대부분의 빵은 가게가 정해진 방식대로 굽지만, 손님이 "이건 제가 직접 만든 케이크예요, 진열해 주세요"라고 맡길 수도 있어요. 컴포넌트 스캔이 가게가 알아서 굽는 빵이라면, `@Bean`은 내가 직접 만든 객체를 스프링에게 맡기는 방법이에요.

## 용어
- 빈: 스프링이 관리하는 객체예요.
- `@Configuration`: 빈을 만드는 메서드들을 모아 두는 설정 클래스라는 표시예요.
- `@Bean`: "이 메서드가 돌려주는 객체를 빈으로 등록해 줘"라는 표시예요.
- `ApplicationContext`: 빈을 담아 관리하는 스프링 컨테이너예요.

## 언제 보게 되나
설정 클래스 안에 `@Bean`이 붙은 메서드가 여러 개 있고, 각 메서드가 `new`로 객체를 만들어 돌려주는 코드를 자주 보게 돼요. 메서드 이름이 곧 빈 이름이 된다는 것만 먼저 기억해 두세요.', '## 핵심
- `@Bean`은 `@Configuration` 클래스나 `@Component` 클래스 안에서 쓸 수 있다.
- 빈 이름은 기본으로 메서드 이름이다. `@Bean(name = ...)`으로 바꾸고, 문자열 배열을 주면 별칭 여러 개가 된다.
- 기본 스코프는 singleton이고 `@Scope`로 바꾼다. 스코프 프록시가 필요하면 `proxyMode`(`TARGET_CLASS`·`INTERFACES`·`NO`)를 준다.
- `@Description`으로 빈 설명을 달 수 있다. JMX 등으로 모니터링할 때 유용하다.

## 의존성과 생명주기
- `@Bean` 메서드의 파라미터가 그 빈을 만드는 데 필요한 의존성이다. 해석 방식은 생성자 주입과 거의 같다.
- `@PostConstruct`·`@PreDestroy`, `InitializingBean`·`DisposableBean`·`Lifecycle`, `*Aware` 인터페이스를 모두 지원한다.
- `@Bean(initMethod = ..., destroyMethod = ...)`로 초기화·소멸 메서드를 지정할 수 있다. 직접 자바 코드로 만드는 것이니 생성 중에 초기화 메서드를 바로 불러도 된다.

## 주의
public `close`나 `shutdown` 메서드가 있는 빈은 자동으로 소멸 콜백에 등록된다. JNDI로 얻은 자원처럼 수명이 앱 밖에서 관리되는 객체, 특히 `DataSource`는 `@Bean(destroyMethod = "")`로 이를 끈다.', '## 설계 의도
- `@Bean`은 XML `<bean>` 선언을 자바 메서드로 옮긴 것이라, 생성 과정 전체를 코드로 표현할 수 있다. 자바로 직접 다루므로 모든 것을 컨테이너 생명주기에 맡길 필요도 없다.
- 인터페이스의 default 메서드에도 빈을 정의할 수 있어, 여러 인터페이스를 구현하는 방식으로 설정을 조합할 수 있다.

## 반환 타입 고르는 기준
- 반환 타입을 인터페이스로 선언하면 컨테이너는 싱글톤이 만들어지기 전까지 그 인터페이스 타입만 안다.
- 지연되지 않은 싱글톤은 선언 순서대로 만들어지므로, 구현 타입(`@Autowired TransferServiceImpl`)으로 찾는 주입은 시점에 따라 결과가 달라질 수 있다.
- 항상 서비스 인터페이스로만 참조한다면 인터페이스 반환도 괜찮다. 여러 인터페이스를 구현하거나 구현 타입으로 참조될 수 있다면 가능한 한 구체적인 타입을 반환한다.

## 다른 선택지
- JNDI 자원은 `JndiObjectFactoryBean`보다 `JndiTemplate`·`JndiLocatorDelegate`로 직접 조회한다. `FactoryBean` 타입을 반환하게 되면 다른 `@Bean` 메서드에서 참조하기 어려워진다.
- Spring Framework 7.0부터는 `ConfigurationBeanNameGenerator`(예: `FullyQualifiedConfigurationBeanNameGenerator`)로 기본 이름 규칙을 바꿀 수 있다.',
 '@Configuration
public class SecurityBeans {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/beans/java/bean-annotation.html'),

-- data/seed/concepts/spring/configuration-properties.md
('외부 설정과 @ConfigurationProperties', 'spring', 'JUNIOR',
 '스프링 부트는 application.yml, 환경변수, 실행 인자에서 설정값을 읽는다. @ConfigurationProperties는 관련 설정을 타입이 있는 객체 하나로 묶어 준다.',
 '외부 설정은 요리법은 그대로 두고 소금 양만 메모지로 바꿔 끼우는 것과 같아요. 코드를 고치지 않고 설정 파일이나 환경변수로 값을 바꿔 여러 환경에서 같은 앱을 돌려요.', '설정값은 `@Value("${name}")`로 하나씩 주입하거나, `Environment`로 읽거나, `@ConfigurationProperties(prefix = "...")` 객체에 묶어 받는다. 원본은 properties·YAML 파일, 환경변수, 실행 인자 등이다.', '`@ConfigurationProperties`는 흩어진 설정을 타입 있는 빈 하나로 묶어 검증과 느슨한 바인딩(relaxed binding)을 얻는다. 대신 값 하나를 바로 꽂는 간편함은 줄고, SpEL 식을 쓰려면 `@Value`를 함께 써야 한다.',
 '## 핵심
- 우선순위가 있다. 실행 인자와 환경변수가 설정 파일보다 우선하므로, 운영 값은 환경변수로 덮어쓴다.
- `@Value("${...}")`는 값 하나, `@ConfigurationProperties(prefix = "...")`는 묶음에 적합하다.
- record로 선언하면 불변 설정 객체가 된다.

## 주의
비밀 값(API 키, DB 비밀번호)은 설정 파일에 쓰지 말고 환경변수나 configtree(마운트된 파일)처럼 파일 밖에서 받는다. 저장소에 한번 커밋하면 이력에 남으니 조심한다.',
 '요리책을 떠올려 보세요. 요리법(코드)은 그대로 두고, 집마다 입맛에 맞게 "소금 1스푼" 같은 부분만 메모지로 바꿔 끼우면 편하죠. 스프링 부트의 외부 설정도 이렇게 코드는 그대로 두고 값만 밖에서 바꿀 수 있게 해 줘요. 덕분에 개발 PC와 서버에서 같은 코드를 다른 값으로 돌릴 수 있어요.

## 용어
- 외부 설정: 코드 밖에 두는 설정값이에요. `application.properties`·`application.yaml` 파일, 환경변수, 실행할 때 주는 인자 등이 있어요.
- `@Value`: 설정값 하나를 필드에 넣어 달라는 표시예요.
- `@ConfigurationProperties`: 같은 접두사로 시작하는 설정 여러 개를 객체 하나에 묶어 받는 방법이에요.
- 프로필: `application-{profile}.properties`처럼 환경별로 나눈 설정 파일이에요.

## 언제 보게 되나
`application.yml`에 DB 주소나 업로드 폴더 같은 값이 적혀 있고, 코드에서 `@Value`나 `@ConfigurationProperties`로 그 값을 읽는 모습을 자주 보게 돼요. 값이 여러 개로 묶이면 `@ConfigurationProperties` 쪽이 읽기 편해요.', '## 핵심
- jar 안의 `application.properties`에 기본값을 두고, 새 환경에서는 jar 밖의 `application.properties`로 덮어쓴다. 일회성 테스트는 `--name="Spring"` 같은 실행 인자로 준다.
- 같은 위치에 `.properties`와 YAML이 함께 있으면 `.properties`가 우선한다. 앱 전체에서 한 형식만 쓰는 것이 권장된다.
- 값 안에서 `${name}`으로 다른 값을 참조하고, `${name:default}`로 기본값을 줄 수 있다.
- `@ConfigurationProperties`의 prefix는 kebab-case(`my.main-project.person`)로 쓴다. 생성자 파라미터·record 컴포넌트에는 `@DefaultValue`로 기본값을 준다.

## 위치 지정 순서
- `spring.config.location`은 기본 위치를 대체하고, `spring.config.additional-location`은 기본 위치에 더한다. 추가 위치의 값이 기본 위치 값을 덮어쓸 수 있다.
- 지정한 위치가 없으면 `ConfigDataLocationNotFoundException`으로 앱이 시작되지 않는다. 없어도 되는 위치에는 `optional:` 접두사를 붙인다.

## 주의
- `@Value`를 쓴다면 kebab-case 소문자 이름(`${demo.item-price}`)으로 참조한다. 그래야 `demo.itemPrice`와 환경변수 `DEMO_ITEMPRICE`까지 함께 잡힌다.
- `@PropertySource`로 더한 값은 컨텍스트 refresh 때 들어오므로 `logging.*`·`spring.main.*`처럼 그 전에 읽히는 설정에는 늦다.', '## 설계 의도
- `@Value`는 핵심 컨테이너 기능이고, `@ConfigurationProperties`는 강타입 빈이 설정을 관리·검증하게 하는 Boot의 대안이다. 속성이 많거나 계층형일수록 후자가 맞다.
- 공개 API로 보는 것은 `@ConfigurationProperties`에 매핑되는 속성 이름이고, 그 클래스의 getter·setter는 직접 쓰라고 둔 것이 아니다.

## 다른 선택지와 기준
- SpEL이 필요하면 `@Value`를 쓴다. 설정 파일 안의 SpEL은 파일을 읽을 때가 아니라 `@Value`로 소비될 때 평가된다.
- 타입 변환을 바꾸려면 `conversionService` 빈, `CustomEditorConfigurer`, `@ConfigurationPropertiesBinding` 변환기 중 고른다.
- 여러 앱이 같은 시스템 환경을 공유하면 `SpringApplication.setEnvironmentPrefix(…)`로 환경변수 접두사를 나눈다.

## 실제 위험
- `Optional`을 설정 속성으로 쓰는 것은 권장되지 않는다. 값이 없으면 빈 `Optional`이 아니라 `null`이 바인딩된다.
- JSON 설정(`SPRING_APPLICATION_JSON`)의 null은 값 없음으로 취급되어, 낮은 순위의 값을 null로 덮어쓸 수 없다.
- 값이 왜 그렇게 정해졌는지 모르겠다면 actuator의 `env`·`configprops` 엔드포인트로 진단한다.',
 '@ConfigurationProperties(prefix = "app.upload")
public record UploadProperties(String dir, long maxBytes) { }

@SpringBootApplication
@ConfigurationPropertiesScan
public class App { }

# application.yml
app:
  upload:
    dir: ./uploads
    max-bytes: 2097152',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-boot/reference/features/external-config.html'),

-- data/seed/concepts/spring/dependency-injection.md
('의존성 주입 (DI)', 'spring', 'BEGINNER',
 '의존성 주입은 객체가 필요한 다른 객체를 스스로 만들지 않고 외부(스프링 컨테이너)로부터 받는 방식이다. 생성자 주입이 권장된다.',
 '의존성 주입은 요리사가 재료를 직접 사러 가지 않고, 주방에서 손질된 재료를 받아 요리만 하는 것과 같아요. 객체는 필요한 다른 객체를 스프링에게서 받아 써요.', '스프링 컨테이너는 생성자 인자나 setter 메서드로 의존 객체를 넣어 준다. 필수 의존성은 생성자로, 선택 의존성은 setter나 설정 메서드로 받는 것이 기본 원칙이다.', '생성자 주입은 필수 의존성을 `final` 필드로 고정하고 인자를 코드로 검증하게 해 준다. setter 주입은 선택 의존성을 나중에 넣는 유연함을 주는 대신, 필수라는 사실을 따로 표시해야 한다.',
 '## 핵심
- 생성자 주입: 필드를 `final`로 둘 수 있고, 필요한 의존성이 빠지면 객체가 만들어지지 않는다.
- 생성자가 하나면 `@Autowired`를 생략해도 된다.
- 테스트에서 가짜 객체를 생성자로 넣기 쉽다.

## AI 코드에서 보이는 모습
Lombok `@RequiredArgsConstructor`와 `private final` 필드를 함께 쓴 모습으로 볼 수 있다. 이것도 생성자 주입이다.

## 주의
필드에 `@Autowired`를 붙이는 필드 주입은 테스트와 불변성에 불리하다.',
 '식당 주방을 떠올려 보세요. 요리사가 요리할 때마다 시장에 가서 재료를 사 오면 요리에 집중하기 어려워요. 대신 누군가 재료를 준비해 건네주면 요리사는 요리만 하면 돼요. 의존성 주입에서 요리사는 내 클래스, 재료는 그 클래스가 쓰는 다른 객체, 재료를 건네주는 쪽은 스프링 컨테이너예요.

## 용어
- 의존성: 어떤 객체가 일을 하려고 필요로 하는 다른 객체예요. 예를 들어 영화 목록을 보여 주는 객체는 영화를 찾아 주는 객체가 필요해요.
- 주입: 그 필요한 객체를 밖에서 넣어 주는 일이에요.
- 생성자 주입: 객체를 만들 때 생성자의 인자로 받는 방식이에요.
- setter 주입: 객체를 만든 뒤 `setXxx` 메서드로 받는 방식이에요.

## 언제 보게 되나
서비스 클래스 맨 위에 `private final` 필드가 있고, 그 값을 생성자에서 받는 코드를 자주 보게 돼요. 그게 바로 생성자 주입이에요. 처음에는 "필요한 건 생성자로 받는다"만 기억해도 충분해요.', '## 핵심
- 생성자 기반 DI: 컨테이너가 생성자 인자로 의존 객체를 넘긴다. 받은 값을 `final` 필드에 담을 수 있다.
- setter 기반 DI: 컨테이너가 객체를 만든 뒤 setter 메서드를 호출해 값을 넣는다.
- static 팩토리 메서드로 빈을 만들 때도, 그 메서드의 인자는 반환되는 빈의 의존성으로 취급된다.
- 두 방식은 한 클래스에서 섞어 쓸 수 있다.

## 고르는 기준
- 없으면 동작할 수 없는 필수 의존성은 생성자로 받는다.
- 없어도 되는 선택 의존성은 setter나 설정 메서드로 받는다.
- setter에 `@Autowired`를 붙여 필수로 만들 수도 있지만, 생성자로 받고 인자를 코드로 검증하는 편이 더 낫다.
- 생성자 안에서 받은 인자가 비어 있지 않은지 바로 확인해 두면, 잘못 만든 객체가 쓰이기 전에 문제를 드러낼 수 있다.

## 주의
- 필수 의존성을 setter로 받는 코드는 위 기준에 어긋나므로, 생성자로 옮길지 먼저 검토한다.
- 숫자·문자열 같은 값도 빈과 마찬가지로 생성자 인자로 받을 수 있다. 의존성이 객체일 필요는 없다.', '## 설계 의도
- 생성자 주입은 의존성을 객체 생성 시점에 확정한다. 필드를 `final`로 둘 수 있고, 인자 검증을 생성자 한곳에서 할 수 있다.
- setter 주입은 값을 setter 메서드로 따로 넣는 방식이라 선택 의존성에 어울린다. setter로 받는 값을 필수로 만들려면 `@Autowired`를 붙여야 하는데, 문서는 이보다 생성자 주입을 권한다.

## 다른 선택지와 기준
- 생성자, setter, static 팩토리 메서드 인자가 모두 주입 지점이 될 수 있다. 생성자를 private으로 두고 팩토리 메서드로만 만들게 하는 설계도 가능하다.
- 문서의 경험칙은 "필수는 생성자, 선택은 setter·설정 메서드"다. setter에 `@Autowired`를 붙여 필수로 만드는 방법보다 생성자 주입과 인자 검증이 권장된다.

## 리뷰 기준
AI가 만든 코드에서 필수 협력 객체를 setter로 받고 있다면 생성자 주입으로 바꿀지 검토한다. 반대로 생성자 인자가 지나치게 많아진다면, 주입 방식보다 클래스가 너무 많은 일을 하는지부터 본다.',
 '@Service
public class OrderService {
    private final OrderMapper orderMapper;
    private final PaymentClient paymentClient;

    public OrderService(OrderMapper orderMapper, PaymentClient paymentClient) {
        this.orderMapper = orderMapper;
        this.paymentClient = paymentClient;
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/beans/dependencies/factory-collaborators.html'),

-- data/seed/concepts/spring/flyway.md
('Flyway DB 마이그레이션', 'spring', 'BEGINNER',
 'Flyway는 `V1__init.sql`처럼 버전이 붙은 SQL 스크립트로 DB 스키마를 만들고 초기화하는 마이그레이션 도구다. Flyway 모듈을 클래스패스에 넣으면 스프링 부트가 시작할 때 `Flyway.migrate()`로 마이그레이션을 실행한다.',
 'Flyway는 DB 구조를 바꾼 기록을 번호 붙은 일기장처럼 쌓아 두는 도구예요. 앱이 켜질 때 그 기록을 순서대로 실행해 어느 컴퓨터에서든 같은 DB 구조를 만들어 줘요.', 'Flyway 모듈을 클래스패스에 넣으면 Boot가 시작할 때 `Flyway.migrate()`를 호출한다. `classpath:db/migration`의 `V<VERSION>__<NAME>.sql` 스크립트가 대상이고, 위치는 `spring.flyway.locations`로 바꾼다.', 'Flyway 같은 마이그레이션 도구를 쓰면 스키마 생성 수단을 하나로 모아야 한다. 이런 도구가 감지되면 `ddl-auto` 기본값이 `none`이 되어 스키마 생성을 마이그레이션 스크립트에 맡긴다.',
 '## 핵심
- `V1__init.sql`, `V2__add_column.sql`: 버전 마이그레이션. 이름은 `V<VERSION>__<NAME>.sql`이고 버전은 `2_1`처럼 밑줄로 구분할 수 있다.
- 스크립트는 기본으로 `classpath:db/migration`에 두며, 위치는 `spring.flyway.locations`로 바꾼다.
- 스프링 부트는 의존성만 있으면 시작 시 자동으로 마이그레이션한다. Flyway 10 이상에서 MySQL을 쓰려면 `flyway-mysql` 모듈도 추가한다.

## 주의
- 이미 적용된 V 파일을 고치기보다, 바꿀 내용은 새 버전 파일로 더하는 편이 안전하다.
- Flyway를 쓰면서 `schema.sql`·`data.sql`을 함께 쓰는 것은 권장되지 않고, 지원도 앞으로 제거될 예정이다.
- 여럿이 함께 작업한다면 새 파일을 만들기 전에 최신 버전 번호부터 확인하는 습관을 들이자.',
 '반 친구들이 함께 쓰는 교환 일기장을 떠올려 보세요. 1번, 2번, 3번처럼 번호가 붙어 있어서 누가 읽어도 같은 순서로 이야기를 따라갈 수 있어요. Flyway도 DB 구조를 바꾸는 SQL 파일에 버전 번호를 붙여 두고, 앱이 시작할 때 순서대로 실행해 줘요.

## 용어
- 마이그레이션: DB 구조(테이블, 컬럼)를 바꾸는 작업이에요. 여기서는 그 작업을 적은 SQL 파일을 말해요.
- 스키마: DB 안에 어떤 테이블과 컬럼이 있는지 정한 설계도예요.
- `V1__init.sql`: 파일 이름 규칙이에요. `V` 뒤에 버전, 밑줄 두 개, 그다음에 이름이 와요.
- `db/migration`: 이 파일들을 넣어 두는 기본 폴더예요.

## 언제 보게 되나
스프링 부트 프로젝트에 Flyway 모듈이 들어 있으면 `db/migration` 폴더에서 `V1__init.sql`, `V2__...sql` 같은 스크립트를 보게 돼요. 테이블을 바꾸고 싶다면 기존 파일을 고치기보다 새 번호의 파일을 더하는 편이 안전해요.', '## 핵심
- 시작할 때 마이그레이션을 돌리려면 Flyway 모듈을 클래스패스에 넣는다. 메모리·파일 DB는 `spring-boot-starter-flyway`로 되고, MySQL은 `org.flywaydb:flyway-mysql` 같은 DB별 모듈이 더 필요하다.
- 스크립트 이름은 `V<VERSION>__<NAME>.sql`이고 버전은 `1`이나 `2_1`처럼 밑줄로 구분한다.
- `spring.flyway.locations`에 `classpath:`·`filesystem:` 위치를 쉼표로 여러 개 줄 수 있다. `classpath:db/migration/{vendor}`로 DB 종류별 폴더를 쓸 수도 있다.
- 마이그레이션은 `JavaMigration`을 구현한 빈으로 자바로도 쓸 수 있다.

## 순서
1. Boot가 Flyway를 자동 구성하고, 기본으로 `@Primary` `DataSource`를 쓴다.
2. 시작 시 `Flyway.migrate()`로 마이그레이션을 실행한다.
3. 테스트 실행이면 `src/test/resources/db/migration`의 스크립트(예: `V9999__test-data.sql`)가 운영 마이그레이션 뒤에 실행된다.
JPA `EntityManagerFactory`처럼 DB 초기화에 의존하는 빈은 Boot가 감지해, 스키마가 준비된 뒤에 만들어지게 한다.

## 주의
- Flyway를 쓰면서 `schema.sql`·`data.sql`을 함께 쓰지 않는다. 권장되지 않고, 지원도 앞으로 제거될 예정이다.
- 테스트용 마이그레이션 파일은 테스트를 실행할 때만 돌고, uber jar나 컨테이너에 포함되지 않는다.', '## 설계 의도
- Boot는 스키마 생성 수단을 하나만 쓰라고 권한다. Flyway·Liquibase를 쓰면 그것만으로 스키마를 만들고 초기화하는 구조다.
- `ddl-auto`는 내장 DB이고 Flyway·Liquibase가 감지되지 않을 때만 `create-drop`이 기본이고, 그 밖에는 `none`이다. 마이그레이션 도구가 감지되면 기본값이 `none`이 되어 스키마 생성을 마이그레이션 쪽에 맡긴다.

## 다른 선택지와 기준
- 기본 SQL 스크립트(`schema.sql`·`data.sql`): 간단하지만 기본으로 내장 메모리 DB에서만 실행된다. 항상 돌리려면 `spring.sql.init.mode=always`가 필요하다.
- Liquibase: YAML·JSON·XML·SQL 변경 로그를 지원한다. 여러 형식이 필요하면 고려한다.
- 더 세밀한 제어가 필요하면 `FlywayConfigurationCustomizer` 빈으로 설정을 다듬거나, `FlywayMigrationStrategy` 빈으로 `migrate()` 호출 방식을 바꾼다.
- 본 앱과 다른 `DataSource`로 마이그레이션하려면 `@FlywayDataSource` 빈을 두거나 `spring.flyway.url`·`user`·`password`로 Flyway 전용 `DataSource`를 쓴다. 두 `DataSource`를 함께 두면 `@Bean`의 `defaultCandidate`를 false로 한다.

## 실제 위험
- 프로필별로 `spring.flyway.locations`를 바꿔 dev 전용 마이그레이션을 돌릴 수 있지만, 그만큼 환경마다 실행된 스크립트 집합이 달라진다. 어떤 위치가 어느 프로필에서 켜지는지 문서로 남겨 두는 편이 좋다.',
 'src/main/resources/db/migration/
├─ V1__init.sql
├─ V2__analysis_soft_delete.sql
├─ V3__add_concept_tags.sql      ← 변경은 새 파일로
└─ R__seed_concepts.sql          ← 바뀌면 다시 실행

-- V3__add_concept_tags.sql
ALTER TABLE concepts ADD COLUMN tags VARCHAR(200) NULL;

# application.yml
spring:
  flyway:
    enabled: true
    locations: classpath:db/migration',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-boot/how-to/data-initialization.html'),

-- data/seed/concepts/spring/graphql-controller.md
('Spring for GraphQL 컨트롤러 (@QueryMapping)', 'spring', 'JUNIOR',
 'Spring for GraphQL에서는 `@Controller` 클래스의 메서드에 `@QueryMapping`·`@MutationMapping`·`@SchemaMapping`을 붙여 GraphQL 스키마의 필드 하나를 그 메서드가 채우게 한다. 인자는 `@Argument`로 받는다.',
 'GraphQL 컨트롤러는 손님이 주문서에 적은 항목마다 담당 요리사를 정해 두는 주방 배치표 같아요. 스키마에 적힌 칸 하나를 메서드 하나가 채워요.', '`@QueryMapping`·`@MutationMapping`이 붙은 메서드는 스키마의 `Query`·`Mutation` 아래 같은 이름 필드의 `DataFetcher`로 등록되고, `@Argument`가 필드 인자를 파라미터에 바인딩한다. 하위 필드는 `@SchemaMapping`으로 채운다.', 'URL 대신 스키마 필드 단위로 핸들러를 나눠, 클라이언트가 고른 필드만 해당 메서드가 계산하게 한다. 대가는 부모마다 하위 필드를 따로 불러오는 비용을 `@BatchMapping`·`BatchLoaderRegistry`로 따로 다뤄야 한다는 점이다.',
 '## 핵심
- `@SchemaMapping`은 핸들러 메서드를 스키마의 한 필드에 연결하고, 그 필드의 `DataFetcher`로 선언한다.
- `@QueryMapping`·`@MutationMapping`·`@SubscriptionMapping`은 `typeName`을 `Query`·`Mutation`·`Subscription`으로 정해 둔 `@SchemaMapping`의 지름길이다.
- 속성을 생략하면 필드 이름은 메서드 이름, 타입 이름은 메서드에 주입되는 부모(source) 객체의 단순 클래스 이름이 된다.
- `@Argument`는 이름이 같은 필드 인자를 꺼내 대상 객체에 바인딩한다. 단순 타입이 아니면 주 생성자로 만든다.

## 주의
- `@Argument`에는 필수 여부나 기본값 옵션이 없다. 둘 다 GraphQL 스키마에 적으면 GraphQL Java가 지킨다.
- 인자 이름은 기본으로 메서드 파라미터 이름에서 찾으므로, 컴파일할 때 `-parameters` 같은 이름 정보가 없으면 `@Argument("bookInput")`처럼 직접 적는다.
- `@Argument Map<String, Object>`는 그 인자 하나의 원본 값을 준다. 인자 전체 맵이 필요하면 `@Arguments`를 쓴다.',
 '뷔페 식당에서 손님이 접시에 담을 음식을 고르면, 음식마다 맡은 요리사가 따로 있죠. 샐러드 담당은 샐러드만, 스테이크 담당은 스테이크만 만들어요. GraphQL도 비슷해요. 클라이언트가 "책 제목과 저자 이름만 줘"라고 고르면, 스키마에 적힌 칸마다 정해진 메서드가 불려서 그 칸을 채워요.

스프링에서는 그 담당 표시를 애너테이션으로 해요. `@QueryMapping`은 "읽기 주문 담당", `@MutationMapping`은 "바꾸기 주문 담당"이라는 표시예요.

## 용어
- GraphQL: 클라이언트가 필요한 필드를 골라 요청하는 API 질의 언어예요.
- 스키마: 어떤 타입과 필드를 요청할 수 있는지 적어 둔 메뉴판이에요. `type Query { ... }`처럼 써요.
- Query·Mutation: 데이터를 읽는 요청과 바꾸는 요청이에요.
- 필드 인자: `bookById(id: 1)`의 `id`처럼 필드를 부를 때 함께 넘기는 값이에요.
- `@Argument`: 그 필드 인자를 메서드 파라미터로 받게 하는 표시예요.
- 애너테이션: `@QueryMapping`처럼 메서드 위에 붙이는 표시예요.

## 언제 보게 되나요
GraphQL API를 쓰는 스프링 프로젝트를 열면 `.graphqls` 스키마 파일과 `@QueryMapping`이 붙은 컨트롤러가 짝으로 보여요. 메서드 이름과 스키마 필드 이름을 나란히 놓고 보면 연결이 보여요.', '## 핵심
- `@QueryMapping`은 `@SchemaMapping(typeName = "Query")`의 지름길이다. 메서드 이름이 곧 `Query` 아래 필드 이름이 된다.
- 하위 필드는 `@SchemaMapping`으로 연결한다. `Author author(Book book)`처럼 부모 객체를 파라미터로 받으면 타입 이름 `Book`과 필드 이름 `author`가 기본값으로 정해진다.
- 클래스에 `@SchemaMapping(typeName="Book")`을 붙이면 그 클래스 메서드 전체의 기본 타입 이름이 된다.
- `@Argument BookInput bookInput`은 인자 `bookInput` 값으로 `BookInput`을 만든다. 중첩 객체도 생성자로 재귀적으로 만든다.

## 순서
1. `@Controller` 빈이 컴포넌트 스캔으로 등록된다.
2. `AnnotatedControllerConfigurer`가 `@Controller` 빈을 찾아 애너테이션이 붙은 메서드를 `RuntimeWiring.Builder`로 `DataFetcher`에 등록한다. 부트 스타터는 이 구성 빈을 자동으로 선언한다.
3. 요청이 오면 고른 필드마다 등록된 메서드가 불리고, `@Argument`가 인자를 바인딩한다.

등록이 먼저 끝나야 스키마의 각 필드가 어떤 메서드를 부를지 정해져 있으므로, 연결은 시작 단계에서 이루어진다.

## 주의
- `@Argument`로는 "인자를 보내지 않음"과 "null을 보냄"을 구분할 수 없다. 둘 다 `null`이나 빈 `Optional`이 된다.
- 인자 검증이 필요하면 `@Argument @Valid BookInput bookInput`처럼 붙인다.', '## 설계 의도
핸들러를 URL이 아니라 스키마 필드에 묶어, 응답 모양을 클라이언트의 선택에 맡기고 서버는 필드별 계산만 책임진다. `@QueryMapping` 같은 지름길은 `@SchemaMapping`의 `typeName`을 미리 정한 메타 애너테이션일 뿐이라 규칙은 하나로 유지된다.

## 다른 선택지
- 부분 수정처럼 "생략"과 "null"을 구분해야 하면 `@Argument` 대신 `ArgumentValue`로 받는다.
- 입력을 객체 대신 좁은 인터페이스로 받고 싶으면, Spring Data가 클래스패스에 있을 때 `@ProjectedPayload` 프로젝션 인터페이스를 쓴다.
- 하위 필드를 묶어 불러올 때는 `@BatchMapping`이 간단한 경우의 지름길이고, 부모 호출의 인자나 문맥이 필요하면 `BatchLoaderRegistry`를 쓴다.
- `Query` 아래 작업이 너무 많아지면 스키마에 네임스페이스 타입을 두고 클래스 수준 `@SchemaMapping`으로 나누는 방법도 있다.

## 위험
- Hibernate Validator는 Kotlin 코루틴 메서드와 호환되지 않아 파라미터를 살피다 실패한다. 코틀린으로 옮길 때 `@Valid` 인자 검증을 조심해서 본다.
- 컨트롤러 안 예외는 `@GraphQlExceptionHandler` 메서드로 `GraphQLError`를 만들어 돌려줄 수 있다.',
 '# src/main/resources/graphql/schema.graphqls
type Query {
  bookById(id: ID!): Book
}

type Mutation {
  addBook(bookInput: BookInput!): Book
}
input BookInput {
  title: String!
  authorId: ID!
}

type Book {
  id: ID!
  title: String!
  author: Author      # 아래 @SchemaMapping 메서드가 채운다
}

type Author {
  id: ID!
  name: String!
}

// Spring for GraphQL (예제 검사 클래스패스에 없어 text로 둔다)
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

record Book(Long id, String title, Long authorId) {}
record Author(Long id, String name) {}
record BookInput(String title, Long authorId) {}

@Controller
public class BookController {
    private final BookService bookService;
    private final AuthorService authorService;
    public BookController(BookService bookService, AuthorService authorService) {
        this.bookService = bookService;
        this.authorService = authorService;
    }

    @QueryMapping                     // Query.bookById
    public Book bookById(@Argument Long id) {
        return bookService.find(id);
    }

    @MutationMapping                  // Mutation.addBook
    public Book addBook(@Argument BookInput bookInput) {
        return bookService.create(bookInput.title(), bookInput.authorId());
    }

    @SchemaMapping                    // Book.author (타입은 파라미터 Book, 필드는 메서드 이름)
    public Author author(Book book) {
        return authorService.find(book.authorId());
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-graphql/reference/controllers.html'),

-- data/seed/concepts/spring/ioc-container-bean.md
('IoC 컨테이너와 빈', 'spring', 'BEGINNER',
 '스프링 IoC 컨테이너(`ApplicationContext`)는 설정 메타데이터를 읽어 애플리케이션을 이루는 객체인 빈을 만들고 설정하고 서로 조립한다. 코드는 필요한 의존성을 메타데이터로 선언하기만 하면 된다.',
 'IoC 컨테이너는 설명서(설정 메타데이터)를 읽고 내 애플리케이션의 객체를 대신 만들어 서로 연결해 주는 곳이에요. 이 컨테이너가 만들고 조립하는 객체들을 빈이라고 불러요.', '`ApplicationContext`가 IoC 컨테이너다. 설정 메타데이터(`@Service` 같은 애너테이션, `@Configuration` 클래스의 `@Bean` 메서드, XML)를 읽어 빈을 만들고 설정하고 서로 연결한다.', 'IoC 컨테이너는 설정 메타데이터를 쓰는 형식과 완전히 분리되어 애너테이션·Java·XML 설정을 섞어 쓸 수 있고, 애플리케이션 코드가 `getBean()`을 부르지 않으면 스프링 API에 의존하지 않는다. 대신 의존성은 자동 주입 애너테이션 같은 메타데이터로 선언한다.',
 '## 핵심
- `ApplicationContext`가 빈을 만들고, 의존 관계를 연결하고, 생명주기를 관리한다.
- 빈은 서비스, 저장소(DAO), 웹 컨트롤러처럼 애플리케이션을 실제로 이루는 객체다.

## AI 코드에서 보이는 모습
컴포넌트 클래스에 단 애너테이션(`@Service` 같은)과 `@Configuration` 클래스의 `@Bean` 메서드가 모두 빈을 정의하는 설정 메타데이터다.

## 주의
주문 한 건 같은 세밀한 도메인 객체는 보통 빈으로 등록하지 않는다. 그런 객체는 저장소와 비즈니스 로직이 만들고 불러온다.',
 '처음에는 식당 주방에 빗대어 생각하면 쉬워요. 요리사(내 클래스)가 재료를 직접 사 오지 않고 주방 관리자(컨테이너)가 준비해 둔 재료로 요리만 한다고 떠올려 보세요. 스프링에서는 컨테이너가 설정 메타데이터를 읽고 객체를 만들어 서로 연결해 줘요.

## 용어
- IoC 컨테이너: `ApplicationContext`라는 인터페이스가 나타내는 것으로, 빈을 만들고 설정하고 조립하는 일을 맡아요.
- 빈(Bean): 컨테이너가 만들어 관리하는 객체예요. 서비스, 저장소(DAO), 웹 컨트롤러 같은 객체를 보통 빈으로 정의해요.
- 설정 메타데이터: 컨테이너에게 무엇을 만들고 설정하고 조립할지 알려 주는 정보예요. 애너테이션을 단 클래스, 설정 클래스, XML 파일로 쓸 수 있어요.

## 언제 보게 되나요
스프링 부트 프로젝트에서는 실행할 때 컨테이너가 자동으로 만들어지기 때문에 직접 만들 일이 거의 없어요. 대신 애너테이션을 단 컴포넌트 클래스나 자동 주입 애너테이션처럼 의존성을 메타데이터로 선언한 코드를 보면, 그 객체는 컨테이너가 넣어 준다고 이해하면 돼요.', '## 핵심
- `org.springframework.context.ApplicationContext` 인터페이스가 IoC 컨테이너를 나타낸다. 빈을 생성(instantiate)하고, 설정(configure)하고, 서로 조립(assemble)한다.
- 컨테이너는 설정 메타데이터를 읽어 무엇을 만들지 안다. 컴포넌트 클래스에 단 애너테이션, `@Configuration` 클래스의 `@Bean` 메서드, XML·Groovy 파일이 모두 메타데이터다.
- `@Configuration` 클래스 안의 `@Bean` 메서드 하나가 빈 정의 하나에 대응한다.
- 독립 실행 애플리케이션에서는 `AnnotationConfigApplicationContext` 등을 직접 만들지만, 스프링 부트는 관례에 따라 컨텍스트를 알아서 띄운다.

## 순서
1. 애플리케이션 클래스와 설정 메타데이터가 컨테이너에 주어진다.
2. 컨테이너가 빈 정의를 읽고 객체를 만들고 설정한다.
3. 빈 사이의 의존 관계를 연결한다.
4. `ApplicationContext`가 만들어지고 초기화가 끝나면 바로 실행할 수 있는 애플리케이션이 된다.

메타데이터가 먼저인 이유는 컨테이너가 그 설명서 없이는 무엇을 무엇에 연결할지 알 수 없기 때문이다.

## 주의
- `context.getBean(...)`으로 빈을 꺼낼 수는 있지만, 애플리케이션 코드에서는 호출하지 않는 것이 이상적이다. 대신 자동 주입(autowiring) 애너테이션 같은 메타데이터로 의존성을 선언한다.
- 주문 한 건 같은 세밀한 도메인 객체는 보통 컨테이너에 등록하지 않는다. 그런 객체는 저장소와 비즈니스 로직이 만들고 불러온다.', '## 설계 의도
스프링 IoC 컨테이너는 설정 메타데이터가 어떤 형식으로 쓰였는지와 완전히 분리되어 있다. 그래서 애너테이션 기반 설정, Java 기반 설정(`@Configuration`·`@Bean`·`@Import`·`@DependsOn`), XML, Groovy를 한 애플리케이션에서 함께 쓸 수 있고, `GenericApplicationContext`에 `XmlBeanDefinitionReader` 같은 리더를 여러 개 붙여 서로 다른 출처의 빈 정의를 섞을 수도 있다. 또 코드가 `getBean()`을 전혀 부르지 않으면 스프링 API에 의존하지 않게 된다는 점이 주입 방식을 택한 핵심 이유다.

## 선택지와 기준
- 애너테이션 기반 설정은 애플리케이션의 컴포넌트 클래스 자체에 메타데이터를 단다.
- Java 기반 설정은 `@Configuration` 클래스를 써서 애플리케이션 클래스 바깥에서 빈을 정의한다.

## 위험
- XML 설정을 나눌 때 `../`로 상위 디렉터리를 가리키는 상대 경로는 권장되지 않는다. 특히 `classpath:` URL에서는 클래스패스 구성이 바뀌면 다른 디렉터리를 고를 수 있다.
- 절대 경로를 쓰면 설정이 특정 위치에 묶이므로, `${…}` 플레이스홀더로 한 단계 간접화하는 편이 낫다.',
 '@Service
public class GreetingService {
    public String greet(String name) {
        return "안녕하세요, " + name;
    }
}

// 직접 new 하지 않고 컨테이너에서 받는다
@RestController
public class GreetingController {
    private final GreetingService greetingService;

    public GreetingController(GreetingService greetingService) {
        this.greetingService = greetingService;
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/beans/basics.html'),

-- data/seed/concepts/spring/layered-architecture.md
('계층형 구조 (Controller·Service·Mapper)', 'spring', 'BEGINNER',
 '웹 애플리케이션을 요청 처리(Controller), 비즈니스 로직(Service), 데이터 접근(Mapper·Repository) 계층으로 나누는 구조다. 보통 각 계층은 아래 계층만 호출하도록 짠다.',
 '계층형 구조는 식당의 홀 직원·요리사·창고 담당처럼 일을 나눠 맡기는 방식이에요. 스프링에서는 `@Controller`, `@Service`, `@Repository` 이름표로 각 클래스가 어느 층인지 표시해요.', '`@Controller`(표현), `@Service`(서비스), `@Repository`(영속성)는 모두 `@Component`를 특수화한 스테레오타입 애너테이션이다. 컴포넌트 스캔이 이들을 찾아 빈으로 등록한다.', '같은 `@Component`라도 계층별 스테레오타입을 따로 둔 이유는 도구·애스펙트가 역할을 알아보게 하려는 것이다. `@Repository`의 예외 변환처럼 계층에 의미를 싣는 대신, 애너테이션 선택이 동작에 영향을 준다.',
 '## 핵심
- Controller: 보통 요청을 받고 검증한 뒤 Service를 호출하고 응답을 돌려준다. 비즈니스 로직은 Service에 두기를 권한다.
- Service: 규칙과 트랜잭션을 담당한다.
- Mapper: SQL을 실행한다.

## AI 코드에서 보이는 모습
AI가 만든 코드에서 Controller가 바로 Mapper를 부르거나 Service에 HTTP 관련 코드가 섞여 있으면 조심해서 본다. 계층을 건너뛰면 트랜잭션과 테스트 경계가 흐려지기 쉽다.

## 주의
DB 행 객체를 그대로 응답으로 내보내면 비밀번호 같은 필드가 노출될 수 있으니 응답 DTO로 바꿔서 보내기를 권한다.',
 '식당을 떠올려 보세요. 홀 직원은 손님 주문을 받고, 요리사는 요리를 하고, 창고 담당은 재료를 꺼내 와요. 홀 직원이 창고에 직접 들어가지 않듯이, 코드도 역할을 나눠 두면 어디를 고쳐야 할지 찾기 쉬워요.

스프링에서는 클래스 위에 이름표를 붙여 역할을 알려 줘요. 이름표가 붙은 클래스는 스프링이 자동으로 찾아서 관리해요.

## 용어
- 스테레오타입 애너테이션: 클래스의 역할을 알려 주는 이름표예요. `@Controller`, `@Service`, `@Repository`, `@Component`가 있어요.
- `@Component`: "스프링이 관리하는 부품"이라는 가장 일반적인 이름표예요. 나머지 셋은 이것을 더 구체적으로 만든 것이에요.
- 컴포넌트 스캔: 스프링이 패키지를 훑으면서 이름표 붙은 클래스를 찾아 등록하는 과정이에요.
- DAO: 데이터베이스에 접근하는 일을 맡는 객체예요.

## 언제 보게 되나요
AI가 만든 백엔드 코드를 열면 거의 모든 클래스 맨 위에 이 이름표가 붙어 있어요. 이름표만 봐도 그 클래스가 요청을 받는 쪽인지, 규칙을 처리하는 쪽인지, 데이터를 다루는 쪽인지 알 수 있어요.', '## 핵심
- `@Component`는 스프링이 관리하는 모든 컴포넌트에 쓰는 일반 스테레오타입이다. `@Repository`·`@Service`·`@Controller`는 각각 영속성·서비스·표현 계층용으로 특수화한 것이다.
- `@Service`는 `@Component`로 메타 애너테이션되어 있어 `@Component`와 똑같이 취급된다. `@RestController`는 `@Controller`와 `@ResponseBody`를 합친 합성 애너테이션이다.
- `@Repository`는 DAO 역할의 표시이며, 영속성 계층에서 예외를 자동으로 변환하는 대상이 된다.
- 빈 이름을 정하려면 `@Service("myMovieLister")`처럼 값을 준다.

## 순서
1. `@ComponentScan`(XML이면 `<context:component-scan>`)이 지정한 패키지를 훑는다.
2. 기본 필터는 `@Component`·`@Repository`·`@Service`·`@Controller`·`@Configuration`, 그리고 `@Component`로 메타 애너테이션된 사용자 애너테이션이 붙은 클래스만 후보로 고른다.
3. 후보를 빈으로 등록하고, `SimpleMovieLister(MovieFinder movieFinder)` 같은 생성자로 아래 계층 빈을 주입한다.

스캔이 후보 클래스(예: `@Repository`가 붙은 `JpaMovieFinder`)를 빈으로 등록해야 컨테이너가 그 빈을 위 계층에 주입할 수 있다.

## 주의
- 서비스 계층에 `@Component`를 쓸지 `@Service`를 쓸지 고민된다면 `@Service`가 더 낫다.
- 이름표가 없거나 스캔 패키지 밖에 있는 클래스는 빈으로 등록되지 않는다.', '## 설계 의도
`@Component` 하나로도 등록은 되지만, 계층별 스테레오타입을 쓰면 도구가 처리하거나 애스펙트와 연결하기에 더 알맞다. 예를 들어 스테레오타입은 포인트컷 대상으로 쓰기 좋다. `@Repository`는 이미 예외 자동 변환의 표시로 쓰이고, 세 애너테이션은 앞으로의 스프링 버전에서 추가 의미를 가질 수도 있다. 즉 계층 구분을 이름에만 두지 않고 프레임워크가 읽을 수 있는 메타데이터로 만든 것이다.

## 다른 선택지
- `@ComponentScan`의 `includeFilters`·`excludeFilters`로 후보를 바꿀 수 있다. 예를 들어 `@Repository`를 모두 빼고 이름이 `.*Stub.*Repository`인 클래스만 넣는 구성이 가능하다.
- `useDefaultFilters=false`로 기본 감지를 끄면 스테레오타입 자동 감지가 모두 꺼진다.

## 위험
- 스프링 프레임워크 6.1부터 관례 기반 스테레오타입 이름 지원이 폐기 예정이다. 직접 만든 스테레오타입 애너테이션은 `@AliasFor`로 `@Component`의 `value`에 대한 별칭을 명시해야 한다.',
 '@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable long id) {
        return userService.getUser(id);          // Controller -> Service
    }
}

@Service
public class UserService {
    private final UserMapper userMapper;

    public UserService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public UserResponse getUser(long id) {
        User user = userMapper.findById(id);     // Service -> Mapper
        return UserResponse.from(user);
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/beans/classpath-scanning.html#beans-stereotype-annotations'),

-- data/seed/concepts/spring/logging.md
('로깅 (SLF4J·Logback)', 'spring', 'BEGINNER',
 '스프링 부트는 SLF4J 인터페이스와 Logback 구현으로 로그를 남긴다. 로그 레벨(ERROR·WARN·INFO·DEBUG·TRACE)과 패키지별 설정으로 필요한 만큼만 출력한다.',
 '로그는 프로그램이 쓰는 일기장이에요. 스프링 부트는 처음부터 Logback이라는 일기장을 준비해 두고, 얼마나 자세히 적을지를 레벨로 정하게 해 줘요.', '스타터를 쓰면 Logback이 기본이고, 기본 설정은 콘솔에 ERROR·WARN·INFO만 찍는다. `logging.level.<로거 이름>=<레벨>`로 로거별 레벨을, `logging.file.name`으로 파일 출력을 켠다.', '스프링 부트는 로깅 구현을 열어 두고 `logging.*` 속성을 구현과 독립적으로 만들었다. 덕분에 구현을 바꿔도 설정이 유지되지만, Logback 고유 설정 키 같은 것은 부트가 관리하지 않는다.',
 '## 핵심
- 보통 `LoggerFactory.getLogger(클래스)`로 로거를 만들고, Lombok을 쓰는 프로젝트는 `@Slf4j`로 대신하기도 한다.
- 문자열 더하기 대신 `{}` 자리 표시자를 쓰기를 권한다. 레벨이 꺼져 있을 때 문자열을 만드는 비용을 줄일 수 있다.
- 예외는 마지막 인자로 넘겨 스택 트레이스가 함께 찍히게 한다.
- `logging.level.패키지=debug`로 패키지별 레벨을 정한다.

## 최신 문법
- Boot 3.4부터 `logging.structured.format.console=ecs`(또는 logstash)로 JSON 구조화 로그를 설정 한 줄로 낸다. 로그 수집 도구에서 필드로 검색할 수 있다.

## 주의
- 로거를 쓰면 시간·레벨·스레드 정보가 붙고 레벨로 출력을 조절할 수 있으니, 서버 코드에서는 `System.out.println` 대신 로거를 쓰기를 권한다.
- 비밀번호, 토큰, API 키, 개인정보는 로그에 남기지 않도록 주의한다.
- 반복문 안 INFO 로그는 로그 양을 크게 늘리므로 피하는 편이 좋다.',
 '로그는 프로그램이 스스로 쓰는 일기장이라고 생각하면 쉬워요. "몇 시에 누가 로그인했다", "여기서 오류가 났다" 같은 기록이 쌓이면 나중에 문제가 생겼을 때 일기를 거꾸로 읽어 원인을 찾을 수 있어요.

일기를 너무 자세히 쓰면 읽기 힘들고, 너무 대충 쓰면 쓸모가 없어요. 그래서 기록마다 중요도(레벨)를 붙이고, 지금은 어느 중요도 이상만 적을지 설정으로 골라요.

## 용어
- 로그 레벨: 기록의 중요도예요. 높은 순서로 ERROR, WARN, INFO, DEBUG, TRACE가 있어요.
- 로거(Logger): 기록을 남기는 도구예요. 보통 패키지나 클래스 이름으로 구분해요.
- Logback: 스프링 부트 스타터가 기본으로 쓰는 로깅 구현이에요.
- 콘솔: 프로그램을 실행한 터미널 화면이에요. 기본 설정에서는 로그가 여기에만 나와요.

## 언제 보게 되나요
서버를 켜면 터미널에 시간·레벨·메시지가 줄줄이 찍히는 것이 바로 로그예요. AI가 만든 코드에서 `log.info(...)`나 `application.yml`의 `logging.level` 설정을 보면 이 일기장을 쓰고 있는 거예요.', '## 핵심
- 스프링 부트는 내부 로깅에 Commons Logging을 쓰고 실제 구현은 열어 둔다. 스타터를 쓰면 Logback이 쓰이고, JUL·Commons Logging·Log4J·SLF4J를 쓰는 라이브러리도 제대로 동작하도록 라우팅이 포함된다.
- 레벨은 `logging.level.<로거 이름>=<레벨>`로 정하고, 루트 로거는 `logging.level.root`로 정한다. 값은 TRACE·DEBUG·INFO·WARN·ERROR·FATAL·OFF 중 하나다.
- 기본으로는 콘솔에만 쓴다. 파일로도 남기려면 `logging.file.name` 또는 `logging.file.path`를 설정한다. 둘 다 있으면 `logging.file.name`만 쓰인다.

## 순서
1. 코드에서 `log.info(...)`처럼 레벨을 골라 로그를 남긴다.
2. 그 로거에 설정한 레벨(`logging.level.<이름>`)보다 낮은 메시지는 걸러진다. 기본 설정에서는 ERROR·WARN·INFO만 통과한다.
3. 통과한 메시지는 콘솔로 나가고, 파일 속성을 설정했다면 파일에도 쓰인다. 파일은 10MB에 도달하면 교체된다.

레벨로 먼저 거르므로 끈 레벨의 메시지는 콘솔에도 파일에도 남지 않는다.

## 주의
- `--debug`로 실행하는 디버그 모드는 내장 컨테이너·Hibernate·스프링 부트 같은 핵심 로거만 자세히 찍는다. 내 애플리케이션 전체가 DEBUG가 되는 것은 아니다.
- Logback에는 FATAL 레벨이 없고 ERROR로 매핑된다.
- 로깅 속성 안의 플레이스홀더는 스프링 부트 문법을 쓴다. Logback을 쓸 때 기본값 구분자는 `:-`가 아니라 `:`이다.', '## 설계 의도
로깅 속성을 실제 로깅 인프라와 독립적으로 만든 덕분에 같은 `logging.*` 설정이 Logback·Log4j2·JUL에서 통한다. 그 대가로 `logback.configurationFile` 같은 구현 고유 키는 스프링 부트가 관리하지 않고, 롤링 정책 세부 설정도 Logback·Log4j2가 아니면 직접 구성해야 한다.

## 다른 선택지
- 구조화 로깅: `logging.structured.format.console`(또는 `.file`)을 `ecs`·`gelf`·`logstash`로 두면 JSON으로 찍는다. 이 형식들은 MDC의 키·값을 JSON에 넣고, SLF4J fluent API의 `addKeyValue`로도 값을 더할 수 있다. 필드는 `logging.structured.json.include`·`exclude`·`rename`·`add`로 조정한다.
- 사람이 읽는 텍스트 로그에 MDC 값을 넣으려면 `logging.pattern.level`만 덮어써도 된다.
- 직접 `StructuredLogFormatter`를 구현할 수도 있지만, 제네릭 타입이 `ILoggingEvent`(Logback)나 `LogEvent`(Log4j2)라서 특정 로깅 시스템에 묶인다.

## 위험
- 서블릿 컨테이너나 애플리케이션 서버에 배포하면 JUL로 남긴 로그는 애플리케이션 로그로 라우팅되지 않는다.
- 로그 정리용 셧다운 훅은 war로 배포할 때 자동 등록되지 않고, 컨텍스트 계층이 복잡하면 맞지 않을 수 있다.',
 '@Service
public class LoginService {
    private static final Logger log = LoggerFactory.getLogger(LoginService.class);

    public void login(String email) {
        log.info("로그인 시도 email={}", maskEmail(email));
        try {
            ...
        } catch (Exception e) {
            log.error("로그인 처리 실패 email={}", maskEmail(email), e);  // 예외는 마지막 인자
            throw e;
        }
    }
}

# application.yml
logging:
  level:
    root: info
    com.vibenote: debug
    org.springframework.security: warn',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-boot/reference/features/logging.html'),

-- data/seed/concepts/spring/mockito-bean.md
('@MockitoBean으로 빈 바꿔치기', 'spring', 'JUNIOR',
 '`@MockitoBean`·`@MockitoSpyBean`은 테스트용 ApplicationContext 안의 빈을 Mockito 목이나 스파이로 바꿔 끼운다. 협력 빈의 대답을 정해 두고 대상 빈만 시험할 때 쓴다.',
 '`@MockitoBean`은 연극에서 바쁜 배우 대신 대역을 세우는 것과 같아요. 테스트하는 동안 스프링이 들고 있는 진짜 부품 하나를 정해 둔 대답만 하는 가짜로 바꿔 줘요.', '`@MockitoBean`은 필드 타입(후보가 여럿이면 `@Qualifier`나 필드 이름)으로 컨텍스트의 빈을 찾아 Mockito 목으로 교체하고, `@MockitoSpyBean`은 원래 빈을 감싼 스파이로 교체한다.', '빈 교체를 컨텍스트 수준에서 해 주므로 대상 빈의 배선은 그대로 두고 협력자만 갈아 끼울 수 있다. 대신 교체 구성이 다르면 컨텍스트를 새로 만들어야 하고, 목은 AOP 프록시 밖에 놓인다.',
 '## 핵심
- `@MockitoBean`은 컨텍스트의 빈을 Mockito 목으로, `@MockitoSpyBean`은 원래 빈을 감싼 스파이로 바꾼다.
- 필드나 생성자 파라미터에 붙이면 그 타입으로 바꿀 빈을 찾는다. 후보가 여럿이면 `@Qualifier`를 붙이고, 없으면 필드·파라미터 이름이 대신 쓰인다.
- `@MockitoBean`은 맞는 빈이 없으면 새로 만든다(REPLACE_OR_CREATE). `enforceOverride = true`면 있는 빈을 바꾸기만 한다.
- `@MockitoSpyBean`은 원래 빈의 초기 인스턴스를 잡아 스파이를 만들므로 후보 빈이 정확히 하나여야 한다.

## 주의
- `@MockitoBean`으로 바꾼 목은 컨테이너의 후처리를 건너뛰므로, 원래 빈이 `@Transactional`·`@Cacheable` 때문에 AOP 프록시로 감싸졌더라도 목은 감싸지지 않는다.
- 필드 이름을 포함한 한정자는 컨텍스트를 따로 만들지 판단하는 데 쓰인다. 여러 테스트 클래스에서 같은 빈을 바꾼다면 필드 이름을 맞춰 두기를 권한다.
- 프로토타입이나 스코프 빈을 목·스파이로 바꾸면 싱글턴으로 취급된다.
- 옛 글에서 스프링 부트의 `@MockBean`을 보면, 이 프로젝트에서는 같은 자리에 `@MockitoBean`을 쓰는 편이 좋다.',
 '학교 연극 리허설에서 주인공 친구가 결석하면 다른 학생이 대본을 들고 대역을 서죠. 대역은 정해진 대사만 읽지만, 주인공은 그 덕분에 자기 장면을 연습할 수 있어요. `@MockitoBean`도 같아요. 내가 시험하고 싶은 서비스가 DB 조회 부품을 쓴다면, 그 부품을 정해 둔 값만 돌려주는 가짜로 바꿔 서비스만 따로 확인해요.

`@MockitoSpyBean`은 조금 달라요. 진짜 부품을 그대로 쓰면서, 어떤 메서드가 불렸는지 옆에서 기록하는 관찰자를 붙여요.

## 용어
- 빈(bean): 스프링이 만들어 들고 있다가 필요한 곳에 넣어 주는 객체예요.
- ApplicationContext: 빈들을 담아 관리하는 스프링의 상자예요.
- 목(mock): 진짜 대신 세우는 가짜 객체예요. 미리 정한 대답만 해요.
- 스파이(spy): 진짜 객체를 감싸서 호출을 기록하고, 원하면 일부 대답만 바꿀 수 있는 객체예요.
- Mockito: 자바에서 목과 스파이를 만드는 라이브러리예요.

## 언제 보게 되나요
서비스나 컨트롤러 테스트를 만들어 달라고 하면 테스트 클래스 필드에 `@MockitoBean`이 붙은 코드가 나올 수 있어요. 어떤 부품이 가짜인지 그 필드를 보면 알 수 있어요.', '## 핵심
- 필드나 생성자 파라미터에 붙이면 타입으로 대상 빈을 찾는다. 후보가 여럿이면 `@Qualifier`, 없으면 필드·파라미터 이름이 한정자로 쓰인다. `@MockitoBean("service")`처럼 이름을 직접 줄 수도 있다.
- 클래스에 붙일 때는 `types` 속성으로 타입을 준다. 이름을 함께 주면 `types`에는 타입 하나만 둔다.
- 필드 접근 제한자에는 제약이 없다.

## 순서
1. 테스트 컨텍스트를 만들 때 `@MockitoBean` 필드에 맞는 빈을 찾는다. 있으면 목으로 바꾸고, 없으면 목을 새 빈으로 만든다.
2. `@MockitoSpyBean`은 원래 빈의 초기 인스턴스를 잡아 스파이로 감싼다. 원래 빈이 AOP 프록시 대상이면 프록시는 여전히 만들어지고 스파이를 감싼다.
3. 테스트 메서드에서 `given(...)`이나 `doReturn(...).when(spy)`로 대답을 정한 뒤 대상 빈을 부른다.

대답을 먼저 정하는 까닭은 대상 빈이 호출되는 순간 목이 그 대답을 돌려주기 때문이다. 문서 예제도 스파이의 대답은 `doReturn(...).when(spy)` 형태로 바꾼다.

## 주의
- `@MockitoSpyBean`은 후보 빈이 정확히 하나일 때만 쓸 수 있고, `@Scope(proxyMode = ScopedProxyMode.TARGET_CLASS)` 같은 스코프 프록시에는 쓸 수 없다.
- `FactoryBean`이 만드는 빈을 목으로 바꾸면 `FactoryBean` 자체가 아니라 그것이 만드는 객체 타입의 싱글턴 목이 들어간다.', '## 설계 의도
빈 교체를 테스트 클래스의 선언으로 옮겨, 설정 파일을 따로 만들지 않고도 컨텍스트의 일부만 바꾼다. 교체 전략도 나뉜다. `@MockitoBean`은 없으면 만드는 REPLACE_OR_CREATE, `enforceOverride = true`면 반드시 있어야 하는 REPLACE, `@MockitoSpyBean`은 원래 빈을 감싸는 WRAP이다.

## 다른 선택지
- 같은 교체 구성을 여러 테스트에서 쓰려면 `@MockitoBean(types = {...})`를 메타 애너테이션으로 묶은 합성 애너테이션을 만든다.
- 진짜 동작은 두고 호출만 확인하거나 일부만 바꿀 때는 `@MockitoSpyBean`을 고른다. 이때 AOP 프록시는 스파이를 감싼 채 남는다.

## 위험
- 목은 컨테이너 후처리를 건너뛰어 AOP 프록시로 감싸지지 않는다. `@Transactional`·`@Cacheable`·`@Retryable` 동작까지 함께 시험하려던 테스트라면 그 동작이 빠진다.
- 한정자(필드 이름 포함)가 다르면 별도 ApplicationContext가 만들어질 수 있다. 테스트 클래스마다 필드 이름이 제각각이면 불필요한 컨텍스트가 늘어난다.
- `@ContextHierarchy`와 함께 쓰면 기본으로 모든 계층에 적용된다. 한 계층에만 적용하려면 `contextName`을 맞춘다.',
 'import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

class PointRepository {
    int balance(long userId) { throw new UnsupportedOperationException("실제로는 DB 조회"); }
}
class PriceCalculator {
    int discountRate() { return 10; }
}

class CheckoutService {
    private final PointRepository points;
    private final PriceCalculator calculator;
    CheckoutService(PointRepository points, PriceCalculator calculator) { this.points = points; this.calculator = calculator; }

    int pay(long userId, int price) {
        int discounted = price * (100 - calculator.discountRate()) / 100;
        return Math.max(0, discounted - points.balance(userId));
    }
}

@Configuration
class CheckoutConfig {
    @Bean PointRepository pointRepository() { return new PointRepository(); }
    @Bean PriceCalculator priceCalculator() { return new PriceCalculator(); }
    @Bean CheckoutService checkoutService(PointRepository p, PriceCalculator c) { return new CheckoutService(p, c); }
}

@SpringJUnitConfig(CheckoutConfig.class)
class CheckoutServiceTest {
    @Autowired CheckoutService checkoutService;      // 진짜 빈 (안에 든 협력 빈이 바뀐다)
    @MockitoBean PointRepository pointRepository;    // 타입으로 찾아 목으로 교체
    @MockitoSpyBean PriceCalculator priceCalculator; // 진짜를 감싼 스파이

    @Test
    void 포인트를_빼고_결제한다() {
        given(pointRepository.balance(1L)).willReturn(3000);
        assertThat(checkoutService.pay(1L, 10000)).isEqualTo(6000); // 10% 할인 9000 - 3000
        verify(priceCalculator).discountRate(); // 스파이는 진짜 메서드를 부르고 호출을 기록한다
    }

    @Test
    void 스파이의_대답은_doReturn으로_바꾼다() {
        doReturn(50).when(priceCalculator).discountRate();
        given(pointRepository.balance(1L)).willReturn(0);
        assertThat(checkoutService.pay(1L, 10000)).isEqualTo(5000);
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/testing/annotations/integration-spring/annotation-mockitobean.html'),

-- data/seed/concepts/spring/profile.md
('프로파일 (@Profile)', 'spring', 'JUNIOR',
 '프로파일은 실행 환경(local, test, prod 등)에 따라 다른 빈과 설정을 활성화하는 기능이다.',
 '프로파일은 상황에 따라 갈아 끼우는 옷장 같은 기능이에요. "개발용"을 켜면 연습용 부품이, "운영용"을 켜면 진짜 부품이 등록되도록 미리 나눠 둘 수 있어요.', '`@Profile("production")`이 붙은 클래스나 `@Bean` 메서드는 그 프로파일이 활성일 때만 등록된다. 활성화는 `spring.profiles.active` 속성이나 `Environment`의 `setActiveProfiles()`로 한다.', '환경별 빈 차이를 시스템 변수와 XML import 조합 대신 컨테이너 기능으로 옮겼다. 설정은 한곳에 모이지만, 프로파일을 켜지 않으면 필요한 빈이 아예 없어 시작 단계에서 실패할 수 있다.',
 '## 핵심
- `@Profile("local")`이 붙은 빈은 그 프로파일이 활성일 때만 등록된다.
- 스프링 부트는 `application-{프로파일}.yml`을 함께 읽는다.
- `spring.profiles.active`(실행 인자, 환경변수)로 켠다.

## AI 코드에서 보이는 모습
개발용 Mock 구현과 운영용 실제 구현을 프로파일로 나누는 패턴이 많다.

## 주의
운영 설정 파일에 비밀번호나 API 키를 직접 쓰지 말고 환경변수로 받는다.',
 '여행 가방을 싼다고 생각해 보세요. 바다에 갈 때는 수영복을, 산에 갈 때는 등산화를 넣죠. 가방(애플리케이션)은 같지만 어디로 가느냐(실행 환경)에 따라 넣는 물건이 달라져요. 프로파일은 이렇게 "이 환경에서는 이 부품을 쓴다"를 미리 이름표로 정해 두는 기능이에요.

예를 들어 내 컴퓨터에서 개발할 때는 메모리 안에서만 도는 가짜 데이터베이스를 쓰고, 실제 서버에서는 진짜 데이터베이스에 연결하게 나눌 수 있어요.

## 용어
- 프로파일: 환경마다 묶어 둔 빈 정의 그룹의 이름이에요. `development`, `production`처럼 지어요.
- 활성(active) 프로파일: 지금 켜져 있는 프로파일이에요. 여러 개를 동시에 켤 수도 있어요.
- 기본(default) 프로파일: 아무 프로파일도 켜지 않았을 때 적용되는 프로파일이에요. 이름이 `default`예요.

## 언제 보게 되나요
AI가 만든 설정 클래스에서 `@Profile("local")` 같은 줄을 보거나, 실행 명령에 `spring.profiles.active`가 들어 있으면 프로파일을 쓰고 있는 거예요.', '## 핵심
- `@Profile`은 지정한 프로파일 중 하나 이상이 활성일 때만 그 컴포넌트를 등록 대상으로 만든다. 클래스에도, `@Bean` 메서드에도 붙일 수 있다.
- `@Configuration` 클래스에 붙이면 그 안의 모든 `@Bean` 메서드와 `@Import`가 함께 건너뛰어진다.
- `@Profile({"p1", "!p2"})`는 p1이 활성이거나 p2가 비활성이면 등록된다. 식에는 `!`·`&`·`|`를 쓸 수 있다.

## 순서
1. 실행 전에 활성 프로파일을 정한다. `spring.profiles.active`는 시스템 환경변수, JVM 시스템 속성(`-Dspring.profiles.active="profile1,profile2"`), web.xml 서블릿 컨텍스트 파라미터, JNDI로 줄 수 있다. 통합 테스트에서는 `@ActiveProfiles`를 쓴다.
2. 컨테이너가 빈 정의를 읽으면서 `@Profile` 조건을 확인한다.
3. 조건이 맞는 빈만 등록한다. 아무 프로파일도 켜지 않았다면 `default` 프로파일의 빈이 쓰인다.

활성 프로파일이 먼저 정해져야 등록 여부를 판단할 수 있다. 그래서 프로파일을 켜지 않고 실행하면 `NoSuchBeanDefinitionException`이 날 수 있다.

## 주의
- 어떤 프로파일이든 하나라도 켜면 `default` 프로파일은 적용되지 않는다.
- 같은 빈을 프로파일별로 나눌 때는 메서드 이름을 다르게 짓고 `@Bean("dataSource")`처럼 빈 이름을 같게 준다.', '## 설계 의도
예전에는 환경별 설정을 시스템 환경변수와 `${placeholder}`가 든 XML `<import/>`를 조합해 갈아 끼웠다. 빈 정의 프로파일은 이 문제를 핵심 컨테이너 기능으로 끌어들여, "상황 A에서는 이 빈 묶음, 상황 B에서는 저 묶음"을 선언으로 표현하게 했다. `Environment`가 활성·기본 프로파일을 판단하는 책임을 진다.

## 선택지와 기준
- 클래스 단위 `@Profile`은 설정 묶음 전체를 바꿀 때, 메서드 단위는 빈 하나의 변형만 바꿀 때 알맞다.
- `@Profile("production")`을 메타 애너테이션으로 써서 `@Production` 같은 합성 애너테이션을 만들 수 있다.
- XML 프로파일은 프로파일 식을 지원하지 않는다. `!`로 부정하거나 `<beans profile>`을 중첩해 AND를 표현한다.
- 기본 프로파일 이름은 `setDefaultProfiles()`나 `spring.profiles.default`로 바꿀 수 있다.

## 위험
- 이름이 같은 `@Bean` 메서드를 오버로딩하면 `@Profile` 조건을 모든 오버로드에 일관되게 달아야 한다. 어긋나면 첫 선언의 조건만 의미가 있어서, 인자 시그니처로 변형을 고르는 용도로는 쓸 수 없다.',
 '@Configuration
public class MailConfig {

    @Bean
    @Profile("local")
    public MailSender fakeMailSender() {
        return new LoggingMailSender();
    }

    @Bean
    @Profile("prod")
    public MailSender smtpMailSender() {
        return new SmtpMailSender();
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/beans/environment.html'),

-- data/seed/concepts/spring/rest-client.md
('RestClient (외부 API 호출)', 'spring', 'JUNIOR',
 'RestClient는 Spring 6.1(Boot 3.2)에 추가된 동기 HTTP 클라이언트다. 메서드를 이어 붙이는 방식으로 외부 API를 호출하고 응답을 객체로 받는다. 인터페이스만 선언하는 HTTP 인터페이스(@HttpExchange)와 함께 쓸 수 있다.',
 'RestClient는 내 서버가 다른 회사 서버에 전화를 걸어 정보를 물어보는 전화기 같은 도구예요. 받은 대답(JSON)을 자바 객체로 바꿔 주는 일까지 대신 해 줘요.', '`RestClient`는 동기 HTTP 클라이언트다. `restClient.get().uri(...).retrieve().body(Pet.class)`처럼 메서드를 이어 요청을 만들고, 응답 본문을 Jackson 등으로 자바 객체로 변환해 받는다.', 'RestClient는 HTTP 라이브러리 위에 fluent API를 얹은 추상화로, RestTemplate과 같은 인프라를 공유해 옮겨 가기 쉽다. 대신 동기 방식이라 비동기·스트리밍이 필요하면 WebClient를 따로 써야 한다.',
 '## 핵심
- `restClient.get().uri(...).retrieve().body(타입)` 순서로 쓴다.
- 4xx·5xx 응답은 기본적으로 예외(`RestClientResponseException`)가 된다. `onStatus`로 상태별 처리를 바꾼다.
- Boot는 `RestClient.Builder` 빈을 제공한다. 주입받아 `baseUrl`, 기본 헤더를 정한 뒤 `build()`한다.
- HTTP 인터페이스: `@GetExchange("/users/{id}")`처럼 메서드만 선언하면 구현이 자동으로 만들어진다.

## 최신 문법
- `RestTemplate`은 유지 보수 모드다. 새 코드는 RestClient를 쓴다. `WebClient`는 리액티브(WebFlux) 스택용이다.

## 주의
- **타임아웃을 꼭 설정한다.** 외부 서버가 응답하지 않으면 요청 스레드가 계속 묶인다.
- 외부 호출을 `@Transactional` 안에서 하면 응답을 기다리는 동안 DB 커넥션을 잡는다. 호출과 저장을 나눈다.
- API 키는 환경변수로 받고 로그에 찍지 않는다.',
 '식당 주방에서 재료가 떨어지면 거래처에 전화를 걸어 주문하죠. 내 서버도 날씨, 결제, 지도처럼 직접 갖고 있지 않은 정보가 필요하면 다른 서버에 요청을 보내요. RestClient는 이 전화를 대신 걸어 주는 전화기예요. 번호(주소)를 누르고, 무엇을 원하는지 말하고, 돌아온 대답을 받아 적어 주죠.

대답은 보통 JSON이라는 글자 덩어리로 오는데, RestClient가 이걸 내가 만든 자바 클래스 객체로 바꿔 줘서 바로 꺼내 쓸 수 있어요.

## 용어
- HTTP 클라이언트: 다른 서버에 HTTP 요청을 보내는 쪽 프로그램이에요.
- 동기(synchronous): 대답이 올 때까지 기다렸다가 다음 줄로 넘어가는 방식이에요.
- URI 템플릿: `/pets/{id}`처럼 빈칸을 두고 나중에 값을 채우는 주소 모양이에요.
- 상태 코드: 서버가 돌려주는 결과 번호예요. 4xx는 요청 쪽 문제, 5xx는 서버 쪽 문제를 뜻해요.

## 언제 보게 되나요
AI에게 "외부 API 붙여 줘"라고 하면 `RestClient.builder()`나 `restClient.get()`으로 시작하는 코드가 나올 수 있어요. 예전 코드에서는 같은 일을 `RestTemplate`으로 하기도 해요.', '## 핵심
- `RestClient.create()`로 기본 클라이언트를, `RestClient.builder()`로 `baseUrl`·`defaultHeader`·`requestInterceptor` 등을 정한 클라이언트를 만든다.
- 요청 헤더는 `header(String, String)`, `accept(MediaType…)` 등으로, 본문이 있는 POST·PUT·PATCH는 `contentType(...)`과 `body(...)`로 정한다.
- 응답은 `retrieve()` 뒤에 `body(Class)`, 리스트 같은 제네릭 타입은 `body(ParameterizedTypeReference)`, 상태·헤더까지 필요하면 `toEntity(...)`, 본문이 없으면 `toBodilessEntity()`로 받는다.

## 순서
1. `get()`·`post()` 등으로 HTTP 메서드를 고른다.
2. `uri("https://example.com/orders/{id}", id)`로 주소를 정한다. 빌더에 `baseUrl`을 줬다면 생략할 수 있다.
3. 헤더·본문을 붙인다.
4. `retrieve()`로 요청을 보낸다.
5. `body(...)` 등으로 응답을 원하는 타입으로 변환한다.

요청을 모두 조립한 뒤에야 `retrieve()`로 보내고, 응답을 받은 뒤에야 변환할 수 있으므로 이 순서가 고정된다.

## 주의
- 4xx·5xx 응답을 받으면 기본으로 `RestClientException`의 하위 예외가 난다. 상태별로 다르게 처리하려면 `retrieve()` 뒤에 `onStatus(HttpStatusCode::is4xxClientError, ...)`를 붙인다.
- `retrieve()` 대신 `exchange()`를 쓰면 응답 전체를 직접 다루는 대신 상태 핸들러가 적용되지 않는다. 에러 처리를 직접 해야 한다.', '## 설계 의도
RestClient는 HTTP 라이브러리를 감싸는 추상화이고, 요청 팩토리(`requestFactory`)로 실제 라이브러리를 바꿀 수 있다. RestTemplate과 같은 인프라를 쓰므로 기존의 `ClientHttpRequestFactory`·`ClientHttpRequestInterceptor`를 그대로 재사용할 수 있다. 스프링 프레임워크 7.0부터 RestTemplate은 RestClient를 위해 폐기 예정이 되었고 이후 버전에서 제거될 예정이다.

## 다른 선택지
- WebClient: 비동기·스트리밍 시나리오라면 리액티브 WebClient를 고려한다.
- HTTP 인터페이스: `@HttpExchange` 메서드로 자바 인터페이스를 선언하고 `HttpServiceProxyFactory`로 프록시 클라이언트를 만든다. 어댑터(`RestClientAdapter`·`WebClientAdapter`·`RestTemplateAdapter`)만 바꾸면 밑의 클라이언트를 갈아 끼울 수 있고, 서버 쪽 `@Controller`가 같은 인터페이스를 구현할 수도 있다.
- 고르는 기준: 호출부를 직접 세밀하게 제어하려면 RestClient를, 외부 API가 많고 형태가 반복되면 HTTP 인터페이스를 쓰는 편이 읽기 쉽다.

## 위험
- HTTP 인터페이스에서는 에러 상태 처리를 클라이언트 쪽에서 정한다. RestClient라면 빌더의 `defaultStatusHandler`로 정하지 않으면 호출마다 처리가 흩어진다.',
 '@Configuration
public class GithubClientConfig {

    @Bean
    public RestClient githubRestClient(RestClient.Builder builder) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(10));
        return builder
                .baseUrl("https://api.github.com")
                .defaultHeader("Accept", "application/vnd.github+json")
                .requestFactory(factory)
                .build();
    }
}

Repo repo = githubRestClient.get()
        .uri("/repos/{owner}/{name}", owner, name)
        .retrieve()
        .onStatus(status -> status.value() == 404, (req, res) -> {
            throw new BusinessException(ErrorCode.REPO_NOT_FOUND);
        })
        .body(Repo.class);

// HTTP 인터페이스
public interface GithubApi {
    @GetExchange("/repos/{owner}/{name}")
    Repo getRepo(@PathVariable String owner, @PathVariable String name);
}

GithubApi api = HttpServiceProxyFactory
        .builderFor(RestClientAdapter.create(githubRestClient))
        .build()
        .createClient(GithubApi.class);',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/integration/rest-clients.html'),

-- data/seed/concepts/spring/scheduled.md
('@Scheduled 스케줄링', 'spring', 'JUNIOR',
 '@Scheduled를 붙인 메서드는 정해진 주기나 cron 표현식에 따라 자동으로 실행된다. 만료 데이터 정리, 집계, 알림 같은 배치 작업에 쓴다.',
 '`@Scheduled`는 메서드에 붙이는 알람 시계예요. "5초마다", "평일 오전마다"처럼 정해 두면 스프링이 그때마다 그 메서드를 알아서 실행해 줘요.', '`@EnableScheduling`을 켜고 메서드에 `@Scheduled(fixedDelay = 5000)`, `fixedRate`, `cron = "*/5 * * * * MON-FRI"` 같은 트리거 정보를 달면 스케줄러가 주기적으로 호출한다.', '스케줄링을 `TaskScheduler` 추상화 뒤에 둬서 배포 환경과 분리했다. 애너테이션 하나로 간단해지는 대신, 같은 메서드가 여러 번 등록되면 겹쳐 실행될 수 있어 등록 경로를 스스로 관리해야 한다.',
 '## 핵심
- 설정 클래스에 `@EnableScheduling`을 붙인다.
- `fixedRate`: 시작 시점 기준 주기. `fixedDelay`: 이전 실행이 끝난 뒤 기다리는 시간. `cron`: 달력 기준.
- 스프링 cron은 **6자리**(초 분 시 일 월 요일)다. 리눅스 crontab(5자리)과 다르다.
- `zone = "Asia/Seoul"`로 시간대를 명시한다.

## 주의
- Boot 기본 스케줄러 스레드는 1개다. 작업 하나가 오래 걸리면 다른 작업이 밀린다. `spring.task.scheduling.pool.size`로 늘린다.
- 서버를 여러 대 띄우면 **모든 서버에서 실행된다.** 한 번만 실행해야 하면 DB 락 같은 분산 락이 필요하다.
- 예외가 나도 다음 주기에 다시 실행되지만 로그를 남기지 않으면 실패를 모른다.',
 '아침마다 울리는 알람 시계를 떠올려 보세요. 한 번 맞춰 두면 내가 잊어도 정해진 시간에 울리죠. `@Scheduled`도 같아요. 메서드 위에 "몇 초마다" 또는 "어느 요일 몇 시에"를 적어 두면 스프링이 시간에 맞춰 그 메서드를 실행해요.

예를 들어 오래된 데이터를 매일 정리하거나, 일정 간격으로 통계를 모으는 일을 사람이 버튼을 누르지 않아도 하게 만들 수 있어요.

## 용어
- 스케줄러: 정해진 시간에 작업을 실행해 주는 관리자예요.
- fixedDelay: 앞 실행이 끝난 뒤부터 시간을 재서 다시 실행해요.
- fixedRate: 앞 실행이 시작한 시각부터 시간을 재서 다시 실행해요.
- cron 표현식: "초 분 시 일 월 요일" 여섯 칸으로 달력 시간을 적는 방법이에요.

## 언제 보게 되나요
AI가 "매일 만료된 토큰 지우기" 같은 기능을 만들 때 `@Scheduled`가 붙은 메서드와, 설정 클래스의 `@EnableScheduling`이 함께 나와요.', '## 핵심
- `@Configuration` 클래스 하나에 `@EnableScheduling`을 붙여야 `@Scheduled`가 동작한다. XML이면 `<task:annotation-driven>`을 쓴다.
- 기본 시간 단위는 밀리초다. `timeUnit = TimeUnit.SECONDS`로 바꿀 수 있다.
- `fixedDelay`는 이전 호출이 끝난 시점부터, `fixedRate`는 연속된 호출의 시작 시점 사이를 잰다.
- `initialDelay`로 첫 실행 전 대기 시간을 준다. `initialDelay`만 주면 한 번만 실행된다.
- `cron`은 공백으로 구분한 여섯 필드이고, `zone` 속성으로 시간대를 정한다. `@hourly` 같은 매크로도 쓸 수 있다.

## 순서
1. `@EnableScheduling`이 스케줄링 지원을 켠다.
2. 컨테이너가 빈에서 `@Scheduled` 메서드와 트리거 정보를 찾는다.
3. 스케줄러가 트리거에 맞춰 메서드를 호출한다.

애너테이션 지원이 먼저 켜져야 메서드를 찾아 등록할 수 있다.

## 주의
- 스케줄 메서드는 반환형이 `void`이고 인자가 없어야 한다. 다른 객체가 필요하면 의존성 주입으로 받는다.
- `@Scheduled`를 한 메서드에 여러 개 달면 각각 따로 트리거되어 겹쳐 실행될 수 있다.', '## 설계 의도
스프링은 `TaskExecutor`·`TaskScheduler` 인터페이스로 작업 실행과 스케줄링을 추상화했다. 그 덕분에 애플리케이션의 스케줄링 요구가 배포 환경과 분리되고, 애플리케이션이 스레드를 직접 만들면 안 되는 Jakarta EE 서버에서는 `DefaultManagedTaskScheduler`가 서버의 관리형 실행기에 위임한다.

## 다른 선택지
- `ThreadPoolTaskScheduler`: 6.1부터 스프링 생명주기 관리를 통한 일시 정지·재개와 우아한 종료를 지원한다.
- `SimpleAsyncTaskScheduler`: JDK 21 가상 스레드에 맞춘 옵션으로, 실행마다 새 스레드를 띄운다. fixed-delay 작업은 모두 스케줄러 스레드 하나에서 돌기 때문에 이 옵션에서는 fixed-rate나 cron이 권장된다.
- 트리거 추상화(`CronTrigger`·`PeriodicTrigger`)를 쓰면 트리거를 외부에서 주입해 바꿀 수 있다. 더 큰 요구라면 Quartz 통합도 있다.

## 위험
- 같은 `@Scheduled` 클래스의 인스턴스를 실행 중에 여러 개 만들면 인스턴스마다 콜백이 등록된다.
- 컨테이너에 일반 빈으로 등록한 클래스에 `@Configurable`까지 붙이면 초기화가 두 번 일어나 각 메서드가 두 번씩 호출된다.',
 '@Configuration
@EnableScheduling
public class SchedulingConfig { }

@Component
public class CleanupJob {

    // 매일 새벽 4시 (초 분 시 일 월 요일)
    @Scheduled(cron = "0 0 4 * * *", zone = "Asia/Seoul")
    public void deleteExpiredTokens() {
        int deleted = refreshTokenMapper.deleteExpired(LocalDateTime.now());
        log.info("만료 토큰 {}건 삭제", deleted);
    }

    @Scheduled(fixedDelay = 60_000)   // 끝나고 1분 뒤 다시
    public void retryFailedNotifications() { ... }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/integration/scheduling.html#scheduling-annotation-support-scheduled'),

-- data/seed/concepts/spring/spring-boot-test.md
('스프링 부트 테스트 (@SpringBootTest·@WebMvcTest)', 'spring', 'JUNIOR',
 '테스트 클래스에 `@SpringBootTest`나 `@WebMvcTest(대상 컨트롤러.class)`를 붙여 스프링 부트 애플리케이션을 시험한다. MockMvc로 실제 서버 없이 HTTP 요청을 보내 검증한다.',
 '스프링 부트 테스트는 가게 문을 열기 전에 하는 리허설 같아요. 진짜 손님 없이 가짜 주문(요청)을 넣어 보고, 직원(컨트롤러)이 제대로 응답하는지 확인해요.', '`@SpringBootTest`나 `@WebMvcTest(XxxController.class)`로 테스트 컨텍스트를 올리고, `MockMvc`·`MockMvcTester`로 HTTP 서버 없이 요청을 보내 응답을 검증한다. 컨트롤러가 쓰는 서비스는 `@MockitoBean`으로 바꾼다.', '`@WebMvcTest` 슬라이스는 대상 컨트롤러가 쓰는 서비스를 `@MockitoBean`으로 바꿔 검증 범위를 컨트롤러로 좁히는 대신, 가짜로 바꾼 서비스의 실제 동작은 검증 밖으로 뺀다. 그래서 무엇을 실제 빈으로 두고 무엇을 가짜로 둘지가 테스트 설계의 핵심이다.',
 '## 핵심
- `@SpringBootTest` + `@AutoConfigureMockMvc`: 컨트롤러부터 DB까지 실제 빈으로 검증한다.
- `@WebMvcTest(XxxController.class)`: 대상 컨트롤러를 지정하고, 그 컨트롤러가 쓰는 서비스는 `@MockitoBean` 필드로 가짜를 넣는다.
- MockMvc: `perform(get(...))` → `andExpect(status().isOk())`, `jsonPath("$.field")`로 응답을 검사한다.

## 최신 문법
- Spring Framework 6.2·Boot 3.4부터 가짜 빈은 `@MockitoBean`으로 만든다.
- AssertJ 스타일의 `MockMvcTester`도 추가되었다.

## 주의
- `MockMvcTester`는 AssertJ가 클래스패스에 있을 때 쓸 수 있다.
- 실제 포트로 띄워 시험하려면 `@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)`로 바꾸고 `RestTestClient`로 요청한다.',
 '연극 공연 전 리허설을 떠올려 보세요. 진짜 관객은 없지만 배우가 대사를 맞게 하는지, 조명이 제때 켜지는지 미리 확인하죠. 스프링 부트 테스트도 진짜 사용자 없이 가짜 요청을 보내서 내 서버가 올바르게 대답하는지 확인하는 리허설이에요.

전체 무대를 다 세우고 하는 리허설(통합 테스트)도 있고, 한 장면만 따로 연습하는 리허설(슬라이스 테스트)도 있어요. 한 장면만 연습할 때는 다른 배우 대신 대역을 세워요.

## 용어
- 통합 테스트: 애플리케이션의 여러 부분을 함께 띄워서 확인하는 테스트예요.
- 슬라이스 테스트: 컨트롤러처럼 한 부분만 잘라서 띄우는 테스트예요.
- 목(Mock): 진짜 대신 세우는 대역 객체예요. 정해 둔 대답만 돌려줘요.
- MockMvc: 실제 서버 없이 컨트롤러에 가짜 HTTP 요청을 보내는 도구예요.

## 언제 보게 되나요
AI가 컨트롤러를 만들고 나서 테스트도 써 달라고 하면 `@WebMvcTest`, `@MockitoBean`, `mvc.perform(get(...))` 같은 코드가 함께 나와요.', '## 핵심
- `@SpringBootTest`에 `@AutoConfigureMockMvc`를 더하면 `MockMvc`를 주입받아 `mvc.perform(get("/")).andExpect(status().isOk())`로 검증한다.
- `@WebMvcTest`도 `MockMvc`를 자동 구성한다. AssertJ가 있으면 `MockMvcTester`도 자동 구성되어 `assertThat(mvc.get().uri("/")).hasStatusOk()`처럼 쓸 수 있다.
- `@WebMvcTest`에서 컨트롤러가 의존하는 서비스는 `@MockitoBean`으로 가짜 빈을 만들고 BDDMockito의 `given(...).willReturn(...)`으로 대답을 정한다.
- `@WebMvcTest`에 `@AutoConfigureRestTestClient`를 더하면 같은 컨트롤러를 `RestTestClient`로도 시험할 수 있다.

## 순서
1. 테스트 클래스에 `@WebMvcTest`를 붙이고 `MockMvcTester` 같은 클라이언트를 `@Autowired`로 주입받는다.
2. `@MockitoBean` 필드가 컨텍스트 안의 해당 빈을 가짜로 바꾼다.
3. 테스트 메서드에서 `given(...)`으로 가짜의 대답을 먼저 정한다.
4. 요청을 보내고 상태·본문을 검증한다.

요청을 보내는 순간 컨트롤러가 가짜 서비스를 부르므로, 그 전에 대답을 정해 둬야 원하는 값으로 컨트롤러를 시험할 수 있다. 공식 예제도 `given(...).willReturn(...)`으로 대답을 정한 다음에 요청을 보내고 결과를 검사한다.

## 주의
- `MockMvcTester`는 AssertJ가 클래스패스에 있을 때만 자동 구성된다.
- `@WebMvcTest(UserVehicleController.class)`처럼 대상 컨트롤러를 지정해 범위를 좁힌다.', '## 설계 의도
Mock MVC는 전체 HTTP 서버를 띄우지 않고 MVC 컨트롤러를 빠르게 시험하려고 만든 방식이다. `@WebMvcTest` 슬라이스 테스트는 그 위에서 컨트롤러가 의존하는 서비스를 `@MockitoBean`으로 대체해 검증 대상을 컨트롤러에 집중시킨다. 대가는 가짜로 바꾼 부분의 실제 동작이 검증 밖으로 빠진다는 점이다.

## 다른 선택지
- `MockMvc`: 기존 `perform(...).andExpect(...)` 스타일.
- `MockMvcTester`: AssertJ 스타일 단언.
- `RestTestClient`: `@AutoConfigureRestTestClient`로 주입받아 `exchange()` 뒤 `expectStatus()`로 검증한다. `RestTestClientResponse`로 AssertJ 단언도 쓸 수 있다.
- `WebTestClient`: 스프링 WebFlux가 클래스패스에 있을 때 쓴다.
- `@AutoConfigureRestDocs`를 붙이면 같은 테스트에서 API 문서 조각을 만든다.

AssertJ 단언을 원하면 `MockMvcTester`나 `RestTestClientResponse`를, WebFlux가 클래스패스에 있으면 `WebTestClient`를 고른다.

## 위험
- 가짜 빈은 `given(...).willReturn(...)`으로 정해 둔 값을 돌려줄 뿐이다. 서비스와 붙인 흐름은 `@SpringBootTest` 테스트로 한 번 더 확인해 두기를 권한다.',
 '@WebMvcTest(ConceptController.class)
class ConceptControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean ConceptService conceptService;   // Boot 3.4+

    @Test
    void 카드_상세를_조회한다() throws Exception {
        given(conceptService.get(1L))
                .willReturn(new ConceptResponse(1L, "AOP", "spring"));

        mockMvc.perform(get("/api/concepts/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("AOP"));
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html'),

-- data/seed/concepts/spring/testcontainers.md
('Testcontainers 통합 테스트', 'spring', 'JUNIOR',
 'Testcontainers는 테스트를 실행할 때 Docker로 실제 DB(MySQL 등)를 띄워 준다. H2 같은 대체 DB가 아니라 운영과 같은 DB로 SQL을 검증한다.',
 'Testcontainers는 테스트할 때만 잠깐 진짜 데이터베이스를 빌려 오는 도구예요. Docker라는 상자 안에 MySQL 같은 서비스를 띄워 두고, 테스트가 그 진짜 서비스와 대화하게 해 줘요.', 'Testcontainers는 JUnit과 통합되어 테스트 전에 Docker 컨테이너를 띄운다. `@Testcontainers`와 static 필드의 `@Container`, 그리고 `@ServiceConnection`으로 컨테이너 접속 정보를 스프링 설정에 연결한다.', '가짜 대신 실제 백엔드 서비스로 통합 테스트를 하는 대신 Docker 의존과 컨테이너 생명주기 관리 부담을 진다. 특히 캐시된 스프링 컨텍스트보다 컨테이너가 먼저 멈추지 않게 관리 방식을 골라야 한다.',
 '## 핵심
- Docker가 실행 중이어야 한다.
- Boot 3.1부터 `@ServiceConnection`을 붙이면 컨테이너 주소·계정이 데이터소스 설정에 자동으로 연결된다. 예전에는 `@DynamicPropertySource`로 직접 넣었다.
- 컨테이너를 `static`으로 두면 테스트 클래스 안에서 한 번만 띄운다. 여러 클래스가 공유하는 싱글톤 컨테이너로 만들면 더 빠르다.
- Flyway 마이그레이션도 테스트 시작 시 그대로 적용된다.

## 주의
- H2로 테스트하면 MySQL 전용 문법(ENUM, JSON, ON DUPLICATE KEY)에서 운영과 다르게 동작할 수 있으니 주의한다.
- 컨테이너 이미지는 운영 DB 버전과 맞추기를 권한다(`mysql:8.4`).
- 처음 실행할 때 이미지를 내려받아 오래 걸린다. CI에서는 이미지 캐시를 고려하는 편이 좋다.',
 '요리 대회 연습을 할 때 장난감 부엌이 아니라 진짜 부엌을 잠깐 빌려 쓰면 실전과 똑같이 연습할 수 있죠. Testcontainers는 테스트할 때 진짜 데이터베이스를 잠깐 빌려 오는 도구예요. 테스트가 시작되면 상자(컨테이너)를 열어 MySQL 같은 서비스를 켜고, 테스트가 끝나면 상자를 닫아요.

이렇게 하면 "내 컴퓨터에서는 되는데 실제 DB에서는 안 되는" 문제를 미리 찾을 수 있어요.

## 용어
- Docker: 프로그램을 상자(컨테이너)에 담아 어디서나 똑같이 실행하게 해 주는 도구예요.
- 컨테이너: Docker가 띄운 작은 실행 환경이에요. 안에서 데이터베이스 같은 서비스가 돌아가요.
- 이미지: 컨테이너를 만드는 설계도예요. `mysql:8.4`처럼 이름과 버전으로 불러요.
- 통합 테스트: 실제 서비스와 연결해서 여러 부분을 함께 확인하는 테스트예요.

## 언제 보게 되나요
테스트 클래스 위에 `@Testcontainers`가 붙어 있거나, 필드에 `@Container`·`@ServiceConnection`이 보이면 이 도구로 실제 DB를 띄우는 테스트예요.', '## 핵심
- `@Testcontainers`는 일반 JUnit 테스트에도, `@SpringBootTest`와 함께도 쓸 수 있다. 컨테이너는 static 필드에 `@Container`로 선언한다.
- 컨테이너에 `@ServiceConnection`을 붙이면 스프링 부트가 `ConnectionDetails` 빈을 자동으로 만들어 자동 구성에 넘기고, 연결 관련 설정 속성을 덮어쓴다. `spring-boot-testcontainers` 모듈을 테스트 의존성으로 추가해야 한다.
- 서비스 연결 없이 쓰려면 `@DynamicPropertySource` 메서드에서 컨테이너가 알려 주는 접속 정보를 속성으로 직접 넣는다. 예제의 MySQL 컨테이너라면 `registry.add("spring.datasource.url", mysql::getJdbcUrl)`처럼 쓴다.
- 컨테이너를 `@TestConfiguration` 안의 `@Bean`으로 정의해 스프링 빈으로 관리할 수도 있다.

## 순서
1. JUnit 확장이 테스트 실행 전에 컨테이너를 띄운다.
2. 스프링이 컨테이너 정보로 연결 정보를 만든다(`@ServiceConnection` 또는 `@DynamicPropertySource`).
3. 애플리케이션 컨텍스트가 그 연결 정보로 빈을 만든다.
4. JUnit 확장을 쓰면 static 필드는 테스트 클래스가 끝난 뒤, non-static 필드는 테스트 메서드마다 컨테이너가 멈춘다.

컨테이너가 먼저 떠 있어야 접속 주소를 알 수 있으므로 1이 컨텍스트 생성보다 앞선다.

## 주의
- 연결 정보는 기본으로 Docker 이미지 이름의 저장소 부분으로 찾는다. `GenericContainer`는 어떤 이미지인지 알 수 없으므로 `@ServiceConnection(name = "redis")`처럼 이름을 알려 줘야 한다.', '## 설계 의도
스프링 부트는 Testcontainers 컨테이너를 빈으로 관리하거나, `ContainerConnectionDetailsFactory`가 컨테이너 타입·이미지 이름으로 `ConnectionDetails` 빈을 만들게 해서 접속 설정을 코드에서 지웠다. 연결 속성을 하나씩 옮겨 적는 `@DynamicPropertySource`보다 선언이 짧지만, 지원하는 팩토리가 있는 서비스에서만 자동으로 된다.

## 관리 방식 고르기
- JUnit 확장(`@Testcontainers`·`@Container`): 가장 간단하지만 컨테이너가 테스트 클래스나 메서드가 끝나면 멈춘다.
- 스프링 빈(`@TestConfiguration`의 `@Bean`) 또는 `@ImportTestcontainers`: 컨테이너 수명이 애플리케이션 컨텍스트를 따른다.
- 흔한 패턴은 컨테이너를 인터페이스의 static 필드로 선언하고 `@ImportTestcontainers(MyContainers.class)`로 가져오는 것이다.

## 위험
- 스프링 TestContext 프레임워크는 같은 설정의 컨텍스트를 캐시해 다른 테스트에 재사용한다. JUnit 확장이 이미 멈춘 컨테이너에 기대는 빈이 캐시에 남아 있으면 뒤 테스트나 빈 소멸 콜백이 실패할 수 있다.
- 컨테이너를 빈으로 관리하지 않으면 빈과 컨테이너의 종료 순서가 보장되지 않아 연결이 끊겨 예외가 날 수 있다. 컨텍스트를 캐시하는 동안 계속 써야 한다면 빈으로 관리하거나 `@ImportTestcontainers`를 쓴다.',
 '@SpringBootTest
@Testcontainers
class ConceptMapperTest {

    @Container
    @ServiceConnection                       // Boot 3.1+: 데이터소스 자동 연결
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4");

    @Autowired ConceptMapper conceptMapper;

    @Test
    void 공개된_카드만_검색한다() {
        List<Concept> result = conceptMapper.search("트랜잭션", null);
        assertThat(result).allMatch(c -> c.status() == Status.PUBLISHED);
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-boot/reference/testing/testcontainers.html'),

-- data/seed/concepts/spring/transaction-propagation.md
('트랜잭션 전파와 롤백 규칙', 'spring', 'SENIOR',
 '트랜잭션 전파(propagation)는 이미 트랜잭션이 진행 중일 때 새 @Transactional 메서드가 그 트랜잭션에 참여할지, 새로 시작할지를 정한다.',
 '트랜잭션 전파는 이미 진행 중인 작업 묶음이 있을 때, 새로 부른 메서드가 그 묶음에 같이 탈지 따로 새 묶음을 만들지 정하는 규칙이에요.', '`PROPAGATION_REQUIRED`는 바깥 트랜잭션에 참여하거나 없으면 새로 만들고, `REQUIRES_NEW`는 항상 독립된 물리 트랜잭션을, `NESTED`는 한 물리 트랜잭션 안에서 세이브포인트를 쓴다.', '전파 설정은 논리 트랜잭션 범위를 물리 트랜잭션에 어떻게 대응시킬지 고르는 일이다. 독립성을 얻으려면 커넥션을 더 쓰고, 자원을 아끼려면 안쪽 실패가 바깥 커밋을 막는 것을 받아들여야 한다.',
 '## 핵심
- REQUIRED(기본): 있으면 참여하고 없으면 새로 만든다. 안쪽에서 롤백이 표시되면 바깥 전체가 롤백된다.
- REQUIRES_NEW: 바깥 트랜잭션을 잠시 멈추고 독립 트랜잭션을 연다. 실패 로그처럼 바깥이 롤백돼도 남겨야 하는 기록에 쓴다.
- `rollbackFor`로 checked 예외도 롤백 대상으로 지정할 수 있다.

## 주의
- 안쪽 REQUIRED 메서드가 던진 예외를 바깥에서 잡아 삼켜도 이미 rollback-only로 표시되어 바깥 커밋 시 `UnexpectedRollbackException`이 난다.
- REQUIRES_NEW는 커넥션을 하나 더 쓰므로 남용하면 커넥션 풀이 고갈될 수 있다.',
 '친구들과 버스를 타고 여행 간다고 해 볼게요. 이미 출발한 버스가 있으면 같이 타고 가는 게 보통이에요(참여). 그런데 어떤 친구는 따로 택시를 불러 독립적으로 가기도 해요(새로 시작). 같은 버스를 탔다면 버스가 멈추면 모두 멈추고, 택시를 탔다면 버스와 상관없이 움직여요.

트랜잭션 전파도 같아요. 이미 트랜잭션이 진행 중일 때 새로 부른 메서드가 그 트랜잭션에 함께 탈지, 따로 자기 트랜잭션을 만들지 정해요.

## 용어
- 전파(propagation): 진행 중인 트랜잭션을 다음 메서드로 이어 줄지 정하는 규칙이에요.
- 물리 트랜잭션: 데이터베이스에서 실제로 열리는 진짜 트랜잭션이에요.
- 논리 트랜잭션: 스프링이 메서드마다 나눠 보는 트랜잭션 범위예요. 여러 논리 범위가 물리 트랜잭션 하나를 같이 쓸 수 있어요.
- rollback-only: "이 트랜잭션은 결국 롤백해야 한다"는 표시예요.

## 언제 보게 되나요
AI가 만든 코드에서 `@Transactional(propagation = Propagation.REQUIRES_NEW)` 같은 줄을 보거나, 테스트 중 `UnexpectedRollbackException`을 만나면 전파 규칙을 알아야 해요.', '## 핵심
- `PROPAGATION_REQUIRED`: 트랜잭션이 없으면 현재 범위에서 새로 열고, 있으면 바깥 트랜잭션에 참여한다. 같은 스레드에서 서비스 메서드가 여러 저장소 메서드를 부르는 구조에 알맞은 기본값이다.
- `PROPAGATION_REQUIRES_NEW`: 바깥 트랜잭션에 참여하지 않고 항상 독립된 물리 트랜잭션을 쓴다. 안쪽과 바깥이 각자 커밋·롤백된다.
- `PROPAGATION_NESTED`: 물리 트랜잭션 하나에 세이브포인트를 여러 개 두고, 안쪽 범위만 되돌린 뒤 바깥은 계속 진행할 수 있다. JDBC 세이브포인트에 대응하므로 JDBC 리소스 트랜잭션에서만 동작한다.

## 순서
REQUIRED에서 안쪽이 실패하는 경우는 이렇게 흘러간다.
1. 바깥 메서드와 안쪽 메서드가 각자 논리 범위를 갖지만 같은 물리 트랜잭션을 쓴다.
2. 안쪽 범위가 rollback-only 표시를 남긴다.
3. 바깥 범위는 그 사실을 모른 채 커밋을 시도한다.
4. 실제로는 롤백되고 `UnexpectedRollbackException`이 던져진다.

이 예외는 호출자가 커밋된 줄 착각하지 않도록 일부러 던지는 것이다.

## 주의
- 참여하는 트랜잭션은 바깥 범위의 특성을 따르고, 안쪽에 적은 격리 수준·타임아웃·read-only 설정은 조용히 무시된다.', '## 설계 의도
스프링은 메서드마다 논리 트랜잭션 범위를 만들고, 전파 설정으로 그 범위들을 물리 트랜잭션에 어떻게 대응시킬지 정한다. REQUIRED는 모든 범위를 한 물리 트랜잭션에 묶어 자원을 아끼는 대신, 안쪽의 rollback-only가 바깥 커밋을 막는다.

## 선택지와 기준
- 안쪽 실패를 바깥과 분리해야 한다면 REQUIRES_NEW. 안쪽은 끝나자마자 락을 풀고, 자기 격리 수준·타임아웃·read-only를 따로 선언할 수 있다.
- 일부만 되돌리고 같은 트랜잭션을 이어 가려면 NESTED. 단 JDBC 리소스 트랜잭션(`DataSourceTransactionManager`)에서만 된다.
- 안쪽 선언이 무시되는 것이 싫다면 트랜잭션 매니저의 `validateExistingTransaction`을 true로 둔다. 격리 수준이 다르거나 read-only가 어긋나는 참여를 거부한다.

## 위험
- REQUIRES_NEW는 바깥 트랜잭션의 커넥션을 쥔 채 새 커넥션을 얻는다. 여러 스레드가 동시에 그러면 커넥션 풀이 고갈되고 교착 상태까지 갈 수 있다. 풀 크기가 동시 스레드 수보다 최소 1 이상 크지 않다면 쓰지 않는다.',
 '@Service
public class AuditService {

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(String action, String reason) {
        auditMapper.insert(action, reason);   // 바깥이 롤백돼도 남는다
    }
}

@Transactional(rollbackFor = IOException.class)
public void importFile(Path path) throws IOException { }',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/tx-propagation.html'),

-- data/seed/concepts/spring/transactional-event-listener.md
('애플리케이션 이벤트 (@TransactionalEventListener)', 'spring', 'SENIOR',
 '@TransactionalEventListener는 이벤트 리스너를 이벤트가 발행된 트랜잭션의 단계에 묶는다. 기본으로는 그 트랜잭션이 커밋된 뒤에 이벤트를 처리하므로, 트랜잭션 결과가 리스너에게 중요할 때 쓴다.',
 '@TransactionalEventListener는 "저장이 확실히 끝나면 그때 알려 줘"라고 맡겨 둔 리스너예요. 이벤트를 발행한 트랜잭션이 커밋된 뒤에 이벤트를 처리해요.', '`@TransactionalEventListener`는 리스너를 트랜잭션 단계에 묶는다. 기본 `phase`는 `AFTER_COMMIT`이고 `BEFORE_COMMIT`·`AFTER_ROLLBACK`·`AFTER_COMPLETION`으로 바꿀 수 있으며, 트랜잭션이 없으면 호출되지 않는다.', '리스너 실행을 트랜잭션 결과에 묶어 커밋된 결과에만 반응하게 한다. 트랜잭션이 없으면 그 의미를 지킬 수 없으므로 기본으로 리스너를 호출하지 않는 쪽을 택했고, 예외는 `fallbackExecution`으로 명시해야 한다.',
 '## 핵심
- 일반 리스너는 `@EventListener`로 등록하고, 트랜잭션에 묶어야 하면 `@TransactionalEventListener`를 쓴다. 스프링 4.2부터 가능하다.
- 기본으로 커밋 단계(`AFTER_COMMIT`)에 묶여, 이벤트를 발행한 트랜잭션이 성공적으로 커밋된 뒤에만 처리한다.
- `phase` 속성으로 `BEFORE_COMMIT`, `AFTER_ROLLBACK`, 커밋이든 롤백이든 완료 시점인 `AFTER_COMPLETION`을 고를 수 있다.

## AI 코드에서 보이는 모습
공식 예제에서는 한 컴포넌트가 주문 생성 이벤트를 발행하고, 리스너는 그 트랜잭션이 커밋된 뒤에만 `CreationEvent<Order>`를 받아 처리한다.

## 주의
- 진행 중인 트랜잭션이 없으면 리스너는 아예 호출되지 않는다. 이 동작은 `fallbackExecution = true`로 바꿀 수 있다.
- 리액티브 트랜잭션은 스레드 로컬 대신 Reactor 컨텍스트를 쓰므로, 트랜잭션 컨텍스트를 이벤트의 source로 담아 발행해야 한다.',
 '온라인 쇼핑에 빗대어 볼게요. 결제가 확실히 끝난 뒤에야 "주문 완료" 문자를 보내야지, 결제가 실패했는데 문자부터 가면 곤란하겠죠. `@TransactionalEventListener`는 이런 순서를 맞춰 주는 리스너예요. 기본으로는 이벤트를 발행한 트랜잭션이 성공적으로 커밋된 뒤에 이벤트를 처리해요.

공식 문서 예제에서도 한 컴포넌트가 주문 생성 이벤트를 발행하고, 리스너는 그 트랜잭션이 커밋된 뒤에만 이벤트를 처리해요.

## 용어
- 리스너: 이벤트를 받아 처리하는 메서드예요. 트랜잭션과 상관없는 보통 리스너는 `@EventListener`로 만들어요.
- 커밋·롤백: 트랜잭션이 끝나는 두 가지 결과예요. 커밋은 확정, 롤백은 취소예요.
- 단계(phase): 리스너를 트랜잭션의 어느 시점에 실행할지 정하는 값이에요. 기본은 커밋 뒤(`AFTER_COMMIT`)예요.

## 언제 보게 되나요
저장한 결과가 확정된 뒤에 해야 하는 일을 나눌 때 이 애너테이션을 만나게 돼요. 트랜잭션이 없는 곳에서 발행하면 리스너가 아예 불리지 않으니, 리스너가 움직이지 않으면 트랜잭션 안에서 발행했는지부터 확인해 보세요.', '## 핵심
- 공식 예제처럼 `@Component` 빈의 메서드에 `@TransactionalEventListener`를 달고, 받을 이벤트(예: `CreationEvent<Order>`)를 파라미터로 선언한다.
- `phase` 속성으로 묶을 단계를 고른다. `BEFORE_COMMIT`, `AFTER_COMMIT`(기본), `AFTER_ROLLBACK`, 그리고 커밋·롤백을 모두 포함하는 완료 시점 `AFTER_COMPLETION`이 있다.
- 실행 중인 트랜잭션이 없으면 리스너는 호출되지 않는다. `fallbackExecution = true`를 주면 트랜잭션이 없어도 호출된다.

## 순서
1. 트랜잭션 안에서 컴포넌트가 이벤트(예: 주문 생성)를 발행한다.
2. 리스너는 지정한 트랜잭션 단계에 묶인다.
3. 기본 `AFTER_COMMIT`이면 트랜잭션이 성공적으로 커밋된 뒤에 리스너가 이벤트를 처리한다.

이 순서를 두는 이유는 현재 트랜잭션의 결과가 리스너에게 중요하기 때문이다. 결과가 정해진 뒤에 처리해야 리스너가 그 결과에 맞게 동작할 수 있다.

## 주의
- 롤백됐을 때 처리하려면 `AFTER_ROLLBACK`을, 성공·실패 모두 처리하려면 `AFTER_COMPLETION`을 명시한다.
- 리스너가 동작하지 않으면 먼저 발행 지점이 트랜잭션 안인지, `fallbackExecution`이 필요한지 확인하는 편이 빠르다.', '## 설계 의도
스프링 4.2부터 리스너를 트랜잭션 단계에 묶을 수 있게 한 것은, 현재 트랜잭션의 결과가 리스너에게 중요할 때 이벤트를 더 유연하게 쓰게 하려는 것이다. 트랜잭션이 없으면 요구한 의미를 지킬 수 없으므로 기본으로 리스너를 아예 호출하지 않는다. 그 대가로 트랜잭션 밖에서도 처리하려면 `fallbackExecution = true`로 명시해야 한다.

## 다른 선택지
- 트랜잭션 결과와 상관없는 처리라면 일반 `@EventListener`로 등록한다.
- 커밋 직전에 처리할 일은 `BEFORE_COMMIT`, 롤백 대응은 `AFTER_ROLLBACK`, 결과와 관계없이 마무리할 일은 `AFTER_COMPLETION`으로 고른다.

## 위험
- 6.1부터 `PlatformTransactionManager`의 스레드 바운드 트랜잭션과 `ReactiveTransactionManager`의 리액티브 트랜잭션을 모두 지원한다. 전자에서는 리스너가 현재 스레드에 묶인 트랜잭션을 보는 것이 보장된다.
- 리액티브 트랜잭션은 스레드 로컬이 아니라 Reactor 컨텍스트를 쓰므로, 트랜잭션 컨텍스트를 발행하는 이벤트 인스턴스의 source로 넣어야 한다. 자세한 방법은 `TransactionalEventPublisher` javadoc을 따른다.',
 'public record AnalysisRequested(long analysisId) { }

@Service
public class AnalysisService {

    @Transactional
    public long request(AnalysisRequest req, long userId) {
        Analysis analysis = Analysis.of(req, userId);
        analysisMapper.insert(analysis);  // useGeneratedKeys로 id가 채워진다
        events.publishEvent(new AnalysisRequested(analysis.getId()));
        return analysis.getId();          // 커밋되면 리스너가 실행된다
    }
}

@Component
public class AnalysisStarter {

    @Async
    @TransactionalEventListener      // 기본 AFTER_COMMIT
    public void on(AnalysisRequested event) {
        worker.run(event.analysisId());
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/data-access/transaction/event.html'),

-- data/seed/concepts/spring/transactional.md
('@Transactional 선언적 트랜잭션', 'spring', 'JUNIOR',
 '`@Transactional`은 스프링 AOP가 메서드에 트랜잭션 동작을 입히는 선언적 트랜잭션 관리 방식이고, 기본 규칙은 unchecked 예외에서만 자동으로 롤백하는 것이다.',
 '`@Transactional`은 "이 일은 전부 되거나 전부 없던 일로" 하라는 약속 도장이에요. 중간에 문제가 생기면 스프링이 그때까지 한 변경을 되돌려 줘요.', '`@Transactional`은 스프링 AOP로 동작하는 선언적 트랜잭션이다. 메서드 단위로 트랜잭션 동작을 정하고, 기본 규칙은 unchecked 예외에서만 자동 롤백이며 롤백 규칙으로 바꿀 수 있다.', '트랜잭션 코드를 비즈니스 코드 밖(AOP)으로 빼서 애플리케이션 코드 영향을 최소로 했다. 대신 동작이 설정과 규칙에 숨어 있어, 기본 롤백 규칙과 원격 호출 미지원 같은 경계를 알고 써야 한다.',
 '## 핵심
- 여러 SQL이 "모두 성공하거나 모두 실패"해야 하는 메서드(예: 주문 저장 + 재고 차감)에 붙이기를 권한다.
- 보통 Service 계층 메서드에 붙인다.
- 조회만 하는 메서드는 `@Transactional(readOnly = true)`로 의도를 드러내기를 권한다.

## 주의
- 기본 설정은 unchecked 예외(`RuntimeException`)에서만 롤백한다. checked 예외에서도 롤백하려면 롤백 규칙으로 그 예외를 지정해야 한다.
- 같은 클래스 안에서 직접 부르는 호출은 프록시를 거치지 않아 트랜잭션이 적용되지 않으므로, 트랜잭션 메서드는 다른 빈에서 부르기를 권한다.
- 트랜잭션 안에서 외부 API처럼 오래 걸리는 호출을 하면 그동안 DB 커넥션을 잡고 있게 되므로 피하기를 권한다.',
 '은행 송금을 떠올려 보세요. 내 계좌에서 돈이 빠지고 친구 계좌에 돈이 들어가야 송금이 끝나요. 만약 빼는 것만 되고 넣는 게 실패하면 돈이 사라지겠죠. 그래서 두 일을 하나로 묶어 "둘 다 되거나, 둘 다 안 된 것으로" 처리해요. 이 묶음을 트랜잭션이라고 해요.

스프링에서는 메서드 위에 `@Transactional`을 붙이기만 하면 이 묶음 처리를 스프링이 대신 해 줘요. 트랜잭션을 시작하고 끝내는 코드를 내가 직접 쓰지 않아도 돼요.

## 용어
- 롤백: 도중에 문제가 생겼을 때 그때까지 한 변경을 처음 상태로 되돌리는 거예요.
- 선언적: 트랜잭션을 시작하고 끝내는 코드를 직접 쓰지 않고, `@Transactional` 같은 표시로 "이렇게 처리해 줘"라고 알려 두는 방식이에요.

## 언제 보게 되나요
저장·수정·삭제를 여러 번 하는 서비스 메서드 위에서 `@Transactional`을 보게 돼요.', '## 핵심
- 스프링의 선언적 트랜잭션 관리는 스프링 AOP로 구현된다. 트랜잭션 애스펙트 코드는 프레임워크에 들어 있어서 AOP 개념을 몰라도 쓸 수 있다.
- 트랜잭션 동작은 개별 메서드 수준까지 지정할 수 있고, EJB 같은 특별한 클래스가 아니라 어떤 클래스에도 적용할 수 있다.
- JTA 트랜잭션이든 JDBC·JPA·Hibernate의 로컬 트랜잭션이든 설정만 바꿔 같은 방식으로 쓴다.

## 순서
1. 호출이 들어오면 트랜잭션 애스펙트가 먼저 트랜잭션을 연다.
2. 실제 메서드 본문이 실행되고, 정상으로 끝나면 커밋한다.
3. unchecked 예외(`RuntimeException`·`Error`)가 나면 롤백한다.

트랜잭션 애스펙트가 메서드 호출을 감싸는 AOP advice로 동작하기 때문에, 본문보다 먼저 시작하고 본문이 끝난 뒤에 커밋·롤백을 정할 수 있다.

## 주의
- 스프링의 기본 동작은 EJB 관례를 따라 unchecked 예외에서만 자동 롤백한다. checked 예외에서도 롤백해야 한다면 롤백 규칙(`@Transactional(rollbackFor = ...)`)으로 그 예외를 지정한다.
- 코드에서 직접 되돌려야 할 때는 `TransactionStatus`의 `setRollbackOnly()`를 부를 수 있지만, 보통은 설정의 롤백 규칙으로 해결한다.', '## 설계 의도
대부분의 스프링 사용자는 선언적 트랜잭션을 고른다. 애플리케이션 코드에 미치는 영향이 가장 적어서 비침투적인 경량 컨테이너라는 이상에 맞기 때문이다. 롤백 규칙을 자바 코드가 아닌 설정으로 선언하면 비즈니스 객체가 스프링 트랜잭션 API를 import하지 않아도 되므로 트랜잭션 인프라에 의존하지 않는다.

## EJB CMT와 비교
- EJB CMT는 JTA에 묶이지만 스프링 방식은 어떤 환경에서도 동작한다.
- 스프링은 EJB에 없는 선언적 롤백 규칙을 제공하고, AOP로 롤백 시점에 사용자 동작을 끼워 넣거나 트랜잭션 advice 옆에 다른 advice를 더할 수 있다.

## 위험과 한계
- 스프링은 고급 애플리케이션 서버처럼 원격 호출을 넘어 트랜잭션 컨텍스트를 전파하지 않는다. 문서도 보통은 트랜잭션이 원격 호출에 걸치지 않기를 원한다고 말한다.
- checked 예외는 기본 규칙으로 롤백되지 않으므로, 롤백이 필요한 업무 예외는 규칙에 넣었는지 확인한다.',
 '@Service
public class OrderService {

    @Transactional
    public void placeOrder(OrderRequest req) {
        orderMapper.insert(req);
        stockMapper.decrease(req.productId(), req.quantity());
        // 여기서 RuntimeException이 나면 insert도 롤백된다.
        // checked 예외는 rollbackFor로 정하지 않으면 커밋된다
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative.html'),

-- data/seed/concepts/spring/value-annotation.md
('@Value로 설정 값 주입', 'spring', 'BEGINNER',
 '`@Value("${키}")`는 application.properties 같은 외부 설정 값을 빈의 생성자 파라미터나 필드에 넣는다. `${키:기본값}`으로 기본값을 주고, `#{...}`로 SpEL 식을 계산할 수도 있다.',
 '`@Value`는 코드 밖 설정 파일에 적어 둔 값을 꺼내 와 변수에 채워 주는 쪽지 같아요. 값이 바뀌어도 코드를 고치지 않고 설정 파일만 바꾸면 돼요.', '`@Value("${app.key}")`를 생성자 파라미터나 필드에 붙이면 프로퍼티 값을 주입하고, `${app.key:기본값}`으로 기본값을, `#{...}`로 SpEL 계산 값을 넣는다. 문자열은 `ConversionService`가 대상 타입으로 바꾼다.', '`@Value`는 키 하나를 주입 지점에 바로 묶어 가볍게 쓰는 대신, 키 이름이 코드 곳곳에 흩어진다. 못 찾은 키를 시작 단계에서 실패시킬지 글자 그대로 넣을지는 `PropertySourcesPlaceholderConfigurer` 유무로 갈린다.',
 '## 핵심
- `@Value("${catalog.name}")`는 외부 설정에서 `catalog.name` 값을 찾아 주입한다.
- `${catalog.name:defaultCatalog}`처럼 콜론 뒤에 기본값을 줄 수 있다.
- 문자열 값은 `int`·`Integer` 같은 단순 타입으로 자동 변환되고, 쉼표로 나눈 값은 `String[]`으로 바뀐다.
- `#{...}` 안에 SpEL 식을 쓰면 값이 실행 시점에 계산된다.

## 주의
- 스프링의 기본 값 해석기는 관대해서, 키를 못 찾으면 `${catalog.name}` 글자 그대로를 값으로 넣는다. 엄격하게 막으려면 `PropertySourcesPlaceholderConfigurer` 빈을 선언한다.
- 스프링 부트는 `PropertySourcesPlaceholderConfigurer` 빈을 기본으로 구성해 application.properties·application.yml에서 값을 읽는다.
- 같은 접두사의 설정이 여러 개라면 `@ConfigurationProperties`로 묶어 받는 편이 관리하기 쉽다.
- 비밀 키 값은 설정 파일에 직접 적기보다 환경변수에서 읽어 오기를 권한다.',
 '식당 주방을 떠올려 보세요. 요리사는 레시피(코드)를 외우고 있지만, 오늘의 메뉴 가격은 벽에 붙은 메뉴판(설정 파일)을 보고 말하죠. 가격이 바뀌면 레시피가 아니라 메뉴판만 고쳐요. `@Value`가 바로 "메뉴판에서 이 줄을 읽어 와"라는 표시예요.

`@Value("${catalog.name}")`라고 쓰면 설정 파일에서 `catalog.name` 줄을 찾아 그 값을 넣어 줘요. `${catalog.name:defaultCatalog}`처럼 콜론 뒤에 값을 적으면, 줄이 없을 때 쓸 기본값이 돼요. `"30"`처럼 글자로 적힌 값도 `int` 변수라면 숫자로 바꿔 넣어 줘요.

## 용어
- 설정 파일(application.properties): `키=값` 모양으로 앱 설정을 적어 두는 파일이에요. 스프링 부트는 application.yml도 읽어요.
- 자리 표시자(placeholder): `${...}`처럼 "여기에 설정 값을 채워 줘"라고 비워 둔 자리예요.
- 주입: 스프링이 값이나 객체를 대신 넣어 주는 일이에요.
- SpEL: `#{...}` 안에 쓰는 스프링 표현식 언어예요. 간단한 계산을 할 수 있어요.

## 언제 보게 되나요
로그인 기능을 만들면 JWT 비밀 키나 토큰 만료 시간을 `@Value("${jwt.secret}")`처럼 받아 오는 코드가 나와요. 그 키가 설정 파일 어디에 있는지 찾아보면 흐름이 보여요.', '## 핵심
- 생성자 파라미터에 붙이는 형태가 문서 예제의 기본 모양이다: `MovieRecommender(@Value("${catalog.name}") String catalog)`.
- `${key:default}`는 키가 없을 때 기본값을 쓴다.
- 스프링의 `BeanPostProcessor`가 내부에서 `ConversionService`로 문자열을 대상 타입으로 바꾼다. 직접 만든 타입으로 바꾸려면 컨버터를 등록한 `ConversionService` 빈을 제공한다.
- `#{systemProperties[''user.catalog''] + ''Catalog''}`처럼 SpEL을 쓰면 실행 시점에 계산되고, `#{{''Thriller'': 100}}`처럼 맵 같은 구조도 만들 수 있다.

## 순서
1. 설정 소스(스프링 부트라면 application.properties·application.yml)가 준비된다.
2. 빈을 만들 때 `${...}` 자리 표시자를 설정 값으로 푼다.
3. 풀린 문자열을 파라미터 타입으로 변환해 넣는다.

변환은 값이 풀린 다음에 일어난다. 그래서 키를 못 찾았을 때 무엇을 넣느냐(글자 그대로인지, 실패인지)가 변환 결과에도 영향을 준다.

## 주의
- 기본 해석기는 못 찾은 키를 `${catalog.name}` 글자 그대로 넣는다. `PropertySourcesPlaceholderConfigurer` 빈이 있으면 풀 수 없는 `${}`가 하나라도 있을 때 초기화가 실패한다.
- 자바 설정으로 `PropertySourcesPlaceholderConfigurer`를 등록할 때 `@Bean` 메서드는 `static`이어야 한다.', '## 설계 의도
`@Value`는 주입 지점마다 키를 직접 적는 방식이라 설정 클래스 없이 바로 쓸 수 있다. 대신 같은 키가 여러 클래스에 문자열로 흩어지고, 타입 변환은 `ConversionService`에 맡긴다.

## 다른 선택지
- 못 찾은 키를 시작 단계에서 잡고 싶다면 `PropertySourcesPlaceholderConfigurer`를 둔다. 스프링 부트는 이 빈을 기본으로 구성한다.
- `setPlaceholderPrefix()`·`setValueSeparator()`·`setEscapeCharacter()`로 자리 표시자 문법을 바꿀 수 있다.
- 같은 접두사의 값이 여러 개면 `@ConfigurationProperties`로 한 객체에 묶는 편이 키 관리와 검증에 낫다.

## 위험
- 부트를 쓰지 않는 구성에서 해석기가 관대하면, 키 오타가 `${...}` 문자열로 그대로 들어가 늦게서야 드러난다.
- SpEL은 실행 시점에 계산되므로 식이 길어질수록 설정 값의 출처를 따라가기 어렵다. 계산은 짧게 두기를 권한다.',
 'import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class JwtSettings {
    private final String secret;
    private final int expireMinutes;
    private final String[] allowedOrigins;
    private final Map<String, Integer> quizCountByLevel;

    JwtSettings(
            @Value("${app.jwt.secret}") String secret,                // 키가 없으면 부트에서는 시작 실패
            @Value("${app.jwt.expire-minutes:30}") int expireMinutes, // 없으면 30, 문자열을 int로 변환
            @Value("${app.cors.origins}") String[] allowedOrigins,     // 쉼표로 나눈 값 → 배열
            @Value("#{{''BEGINNER'': 3, ''JUNIOR'': 5}}") Map<String, Integer> quizCountByLevel) { // SpEL
        this.secret = secret;
        this.expireMinutes = expireMinutes;
        this.allowedOrigins = allowedOrigins;
        this.quizCountByLevel = quizCountByLevel;
    }

    int expireMinutes() { return expireMinutes; }
    boolean allows(String origin) { return java.util.Arrays.asList(allowedOrigins).contains(origin); }
    int quizCount(String level) { return quizCountByLevel.getOrDefault(level, 3); }
    boolean hasSecret() { return !secret.isBlank(); }
}

# application.properties (비밀 값은 환경변수에서 읽는다)
app.jwt.secret=${JWT_SECRET}
app.cors.origins=http://localhost:5173,https://vibenote.example
# app.jwt.expire-minutes 는 적지 않아 기본값 30이 쓰인다',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/beans/annotation-config/value-annotations.html'),

-- ───────────── web ─────────────

-- data/seed/concepts/web/async-await-promise.md
('async/await와 Promise', 'web', 'BEGINNER',
 'Promise는 아직 끝나지 않은 작업의 결과를 나중에 받기로 한 약속을 값으로 만든 객체다. 결과를 쓸 코드는 `then`·`catch`로 붙이고, async/await는 같은 일을 위에서 아래로 읽히는 모양으로 쓰게 해 주는 문법이다.',
 'Promise는 "결과가 나오면 알려 줄게" 하고 먼저 받아 두는 교환권이에요. async/await를 쓰면 교환권을 받은 뒤 결과가 올 때까지 기다리는 코드를 평소처럼 한 줄씩 쓸 수 있어요.', '`then`은 새 Promise를 돌려주어 단계를 잇게 하고, 거부는 체인 끝 `catch`가 받는다. async 함수에서는 같은 흐름을 `await`와 `try/catch`로 쓰고, 독립된 요청은 `Promise.all`로 동시에 시작한다.', 'Promise는 비동기 결과를 넘기고 조합할 수 있는 값으로 만들어, 콜백을 남의 함수에 맡기던 방식의 불확실성을 줄였다. async/await는 그 위의 문법일 뿐이라 의미는 같고, 대신 순차 대기와 빠뜨린 await가 코드 모양만으로는 잘 보이지 않는다.',
 '## 핵심
- Promise는 대기 상태에서 시작해 이행이나 거부 중 한 번만 결정되고, 결정된 뒤에는 바뀌지 않는다.
- `then`은 호출할 때마다 새 Promise를 돌려준다. 콜백이 값을 반환하면 그 값으로, Promise를 반환하면 그 Promise가 끝난 결과로 다음 단계가 이어진다.
- `catch(f)`는 `then(undefined, f)`와 같다. 체인 끝에 하나만 두면 앞 단계 어디서 난 거부든 받는다.
- async 함수는 항상 Promise를 돌려준다. 함수 안에서 `return`한 값은 이행 값이, 던진 예외는 거부 이유가 된다.
- `await`는 그 async 함수의 실행만 멈추고, 프로그램 전체를 멈추지 않는다.

## 주의
- `await`를 빠뜨리면 결과 대신 Promise 객체를 다루게 된다. 예제의 `forgotAwait`처럼 속성이 `undefined`로 나와도 오류가 나지 않아 늦게 발견된다.
- `then` 콜백 안에서 새 비동기 작업을 시작했다면 그 Promise를 `return`해야 다음 단계가 기다린다.
- 서로 기다릴 필요가 없는 요청을 `await`로 하나씩 부르면 시간이 더해진다. 동시에 시작하려면 `Promise.all`을 쓴다.',
 '빵집에서 케이크를 주문하면 교환권을 받아요. 케이크가 다 될 때까지 계산대 앞에 서 있지 않고, 다른 볼일을 보다가 "다 됐어요" 연락이 오면 찾으러 가요. Promise가 이 교환권이에요. 서버에서 데이터를 받아 오는 함수는 데이터 대신 교환권을 먼저 돌려줘요.

교환권에는 두 가지 결말이 있어요. 케이크를 받는 경우(이행)와 "재료가 떨어졌어요" 연락을 받는 경우(거부)예요. `then`에는 받았을 때 할 일을, `catch`에는 못 받았을 때 할 일을 적어 둬요.

`async`가 붙은 함수 안에서는 교환권 앞에 `await`를 붙여 "결과가 나올 때까지 여기서 기다릴게"라고 쓸 수 있어요. 이렇게 하면 `then`을 여러 번 잇지 않아도 위에서 아래로 읽히는 코드가 돼요. 기다리는 동안에도 화면은 멈추지 않아요. 그 함수만 잠깐 쉬는 거예요.

## 용어
- 비동기: 시간이 걸리는 일을 맡겨 두고, 끝나기를 기다리지 않고 다음 일을 하는 방식이에요
- Promise: 비동기 작업의 결과를 나중에 받을 수 있게 해 주는 객체예요
- 이행·거부: Promise가 성공으로 끝나는 것과 실패로 끝나는 것이에요
- then·catch: 이행했을 때와 거부됐을 때 할 일을 붙이는 메서드예요
- async·await: 기다리는 코드를 위에서 아래로 쓰게 해 주는 키워드예요

## 언제 보게 되나
Vue 컴포넌트나 Pinia 스토어에서 서버 API를 부르는 함수를 열면 `await`가 붙은 줄이 있어요. 그 줄을 차례로 따라가면 화면이 무엇을 기다리는지 보여요.', '## 핵심
- 예제 1번 `loadConceptsUrl`은 `then`을 두 번 이었다. 첫 `then` 콜백이 두 번째 `api.get`의 Promise를 `return`하므로, 다음 `then`은 그 요청이 끝난 결과를 받는다.
- 2번 `loadConceptsUrlAsync`는 같은 흐름을 `await`로 썼다. 체인 끝 `catch`가 하던 일을 `try/catch`가 맡는다.
- 3번 `loadDashboard`는 내 정보와 오늘 복습 계획을 `Promise.all`로 동시에 요청한다. 결과 배열의 순서는 끝난 순서가 아니라 넘긴 순서다.
- 안 읽은 알림 수처럼 실패해도 화면을 띄울 수 있는 부가 정보는 `Promise.allSettled`로 받는다. 각 결과는 `{ status: "fulfilled", value }`나 `{ status: "rejected", reason }` 모양이다.

## 순서
1. `then` 콜백은 Promise가 이미 이행된 상태여도 그 자리에서 바로 불리지 않고, 지금 실행 중인 코드가 끝난 뒤 불린다.
2. async 함수는 첫 `await`까지는 동기로 실행되고, 그다음은 기다리던 Promise가 결정된 뒤 이어진다.
3. `Promise.all`은 모두 이행되면 이행하고, 하나라도 거부되면 그 이유로 바로 거부된다.

1번처럼 콜백을 항상 나중에 부르는 이유는, 이미 끝난 Promise인지 아닌지에 따라 실행 순서가 달라지지 않게 하려는 것이다.

## 그 밖의 조합
- `Promise.any`: 처음으로 이행한 결과를 쓴다. 모두 거부되면 거부된다.
- `Promise.race`: 이행이든 거부든 가장 먼저 결정된 결과를 따른다.', '## 설계 의도
콜백 방식에서는 결과를 받을 함수를 상대 코드에 넘겨 두므로, 그 함수가 몇 번, 언제 불릴지가 상대 구현에 달려 있었다. Promise는 방향을 뒤집는다. 상대는 결과 상자만 돌려주고, 할 일은 받은 쪽이 상자에 붙인다. 상자의 결과는 한 번만 정해지고 붙인 일은 늘 지금 코드가 끝난 뒤에 돈다는 규칙을 언어가 지켜 주며, 상자 여러 개를 `Promise.all` 같은 함수로 묶을 수도 있다. async/await는 이 규칙 위에 얹은 문법이라, axios처럼 Promise를 돌려주는 함수는 고치지 않고 바로 `await`할 수 있다.

## 대가
- 줄마다 `await`를 붙이면 서로 상관없는 요청도 앞 요청이 끝나야 출발한다. 화면 하나가 API 세 개를 부르면 대기 시간이 셋의 합이 된다.
- Promise에는 멈춤 버튼이 없다. `Promise.all`이 첫 실패로 끝나도 이미 보낸 다른 요청은 서버까지 가서 처리되고, 우리 코드가 그 결과를 보지 않을 뿐이다. 요청을 실제로 끊으려면 axios나 fetch에 `AbortController`의 `signal`을 넘긴다.

## 다른 선택지
- 화면이 결과 전부를 있어야만 그릴 수 있으면 `Promise.all`, 일부가 빠져도 그릴 수 있으면 `Promise.allSettled`를 쓴다.
- 앞 결과가 다음 요청 주소를 정하는 경우(예제 1·2번)는 기다리는 순서가 맞다. 목록을 하나씩 차례로 처리해야 하면 `for...of` 안에서 `await`한다.
- `setTimeout` 같은 콜백 API를 Promise로 바꾸는 `new Promise(...)` 코드는 예제의 `fakeGet`처럼 한 곳에 모아 둔다. 그러면 컴포넌트와 Pinia 스토어는 `await`만 쓰게 된다.

## 위험
아무도 받지 않은 거부는 콘솔 경고와 전역 `unhandledrejection` 이벤트로만 드러난다. 전역 처리기에서는 어느 화면의 어느 요청이었는지 알기 어렵다. 비동기 함수를 부르면 결과를 `return`하거나 `await`해서, 실패가 그 화면의 `catch`까지 올라오게 한다.',
 '// 서버 대신 쓰는 가짜 API: 10ms 뒤에 요청 주소를 그대로 돌려준다
// 콜백 API(setTimeout)를 Promise로 바꾸는 코드는 여기 한 곳에만 둔다
function fakeGet(url) {
  return new Promise((resolve, reject) => {
    setTimeout(() => {
      if (url.endsWith("/unread-count")) reject(new Error("알림 서버 점검 중"));
      else resolve({ data: { url } });
    }, 10);
  });
}
const api = { get: fakeGet };

// 1) then 체인: 다음 요청의 Promise를 return해야 다음 then이 기다린다
function loadConceptsUrl(analysisId) {
  return api
    .get(`/api/analyses/${analysisId}`)
    .then((res) => api.get(`${res.data.url}/concepts`))
    .then((res) => res.data.url)
    .catch((e) => `실패: ${e.message}`);
}

// 2) 같은 흐름을 async/await로
async function loadConceptsUrlAsync(analysisId) {
  try {
    const analysis = await api.get(`/api/analyses/${analysisId}`);
    const concepts = await api.get(`${analysis.data.url}/concepts`);
    return concepts.data.url;
  } catch (e) {
    return `실패: ${e.message}`;
  }
}

// 3) 서로 기다릴 필요 없는 요청은 동시에 시작한다
async function loadDashboard() {
  const [me, today] = await Promise.all([
    api.get("/api/users/me"),
    api.get("/api/review-plans/today"),
  ]);
  const [unread] = await Promise.allSettled([api.get("/api/notifications/unread-count")]);
  return {
    me: me.data.url,
    today: today.data.url,
    unread: unread.status === "fulfilled" ? unread.value.data : unread.reason.message,
  };
}

// 4) await를 빠뜨리면 Promise 객체의 속성을 읽는다
async function forgotAwait() {
  const res = api.get("/api/users/me/wrong-notes");
  return res.data;
}

loadConceptsUrl(5).then(console.log); // /api/analyses/5/concepts
loadConceptsUrlAsync(5).then(console.log); // /api/analyses/5/concepts
loadDashboard().then(console.log);
// { me: ''/api/users/me'', today: ''/api/review-plans/today'', unread: ''알림 서버 점검 중'' }
forgotAwait().then(console.log); // undefined
// 실제로는 undefined가 가장 먼저 찍힌다. forgotAwait는 아무 요청도 기다리지 않기 때문이다',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Using_promises'),

-- data/seed/concepts/web/bean-validation.md
('Bean Validation (@Valid)', 'web', 'JUNIOR',
 'Bean Validation은 모델 필드에 `@NotNull`·`@Size`·`@Min` 같은 제약을 선언해 두면 검증기가 그 선언대로 객체를 검사하게 하는 Java API이고, 스프링이 이를 지원한다.',
 'Bean Validation은 입력 칸마다 "꼭 채우기", "64자 이하" 같은 규칙 스티커를 붙여 두면, 검사기가 그 스티커대로 값이 맞는지 대신 확인해 주는 방식이에요.', '필드에 `@NotNull`·`@Size`·`@Min` 같은 제약 애너테이션을 선언하면 Bean Validation 검증기가 그 선언대로 객체를 검사한다. 스프링은 `LocalValidatorFactoryBean`으로 검증기를 빈으로 만들어 주입할 수 있게 한다.', '검증 규칙을 흩어진 if 문 대신 모델 위의 선언(메타데이터)으로 모아 여러 계층이 공유하게 했지만, 서비스 메서드 검증은 AOP 프록시에 기대므로 프록시의 제약을 그대로 안는다.',
 '## 핵심
- `DataBinder`에 검증기를 설정하고 `binder.validate()`를 부르면 검증 오류가 binder의 `BindingResult`에 자동으로 쌓인다.
- 스프링 MVC는 AOP 없이 같은 메서드 검증 기반을 내장으로 지원한다.
- 클래스패스에 Hibernate Validator 같은 공급자가 있으면 자동으로 감지된다.

## 패키지 이름
- 검증 API 타입은 `jakarta.validation` 패키지에 있다 (`jakarta.validation.Validator`, `jakarta.validation.ConstraintValidator`). AI가 다른 패키지를 import한 코드를 내놓으면 이 이름부터 확인해 보자.

## 주의
- 서비스 메서드를 검증하려면 대상 클래스에 `@Validated`를 붙여야 한다. 메서드 파라미터에 제약만 있고 클래스에 `@Validated`가 없으면 빠뜨리지 않았는지 확인한다.
- 메서드 검증은 프록시를 거치므로 메서드·접근자로 호출해야 하고, 직접 필드 접근으로는 동작하지 않는다.
- 입력 형식은 DTO 제약으로, "이미 가입된 이메일" 같은 비즈니스 규칙은 Service에서 확인하는 편이 역할이 잘 나뉜다.',
 '놀이기구 입구에 "키 120cm 이상" 표지판이 붙어 있으면, 직원은 표지판에 적힌 대로만 확인하면 돼요. Bean Validation도 같아요. 데이터를 담는 클래스의 필드 위에 "비어 있으면 안 됨", "64자 이하", "0 이상" 같은 규칙을 애너테이션으로 붙여 두면, 검증기가 그 규칙대로 값을 검사해요. 규칙을 if 문으로 여기저기 흩어 쓰지 않아도 되고, 규칙이 필드 바로 옆에 있어 읽기도 쉬워요.

## 용어
- 제약(constraint): 값이 지켜야 할 규칙이에요. `@NotNull`, `@Size(max=64)`, `@Min(0)`처럼 써요. 기본 제공 규칙 말고 직접 만든 규칙도 쓸 수 있어요.
- 검증기(Validator): 붙어 있는 규칙을 읽고 실제 값을 확인하는 부품이에요.
- 애너테이션: `@`로 시작하는 표시예요. 코드에 설명표를 붙이는 것과 비슷해요.
- Hibernate Validator: Bean Validation 공급자 중 하나예요. 클래스패스에 있으면 스프링이 알아서 찾아 써요.

## 언제 보게 되나
AI가 만든 회원가입·글쓰기 요청 클래스(DTO)를 열면 필드마다 `@NotNull`, `@Size` 같은 애너테이션이 줄줄이 붙어 있는 것을 볼 수 있어요. 그 클래스가 "어떤 입력을 받아 주는지"가 거기에 적혀 있다고 생각하면 돼요.', '## 핵심
- 필드에 제약을 선언하면 런타임이 그 제약을 강제한다. 기본 제약 외에 직접 만든 제약도 쓸 수 있다.
- `LocalValidatorFactoryBean`을 빈으로 두면 기본 부트스트랩으로 Bean Validation이 초기화되고, 클래스패스에 있는 Hibernate Validator 같은 공급자가 자동으로 감지된다.
- 이 빈은 `jakarta.validation.Validator`를 구현하고 스프링의 `org.springframework.validation.Validator`로도 적응하므로 어느 쪽 타입으로도 주입받을 수 있다.

## 순서
1. `DataBinder`를 대상 객체로 만들고 `setValidator`로 검증기를 정한 뒤, `binder.bind(...)`로 값을 대상 객체에 채운다.
2. `binder.validate()`를 호출해 검증기를 실행한다. 검증 오류는 `getBindingResult()`로 꺼낸다.
3. `LocalValidatorFactoryBean`이 스프링 Validator로 쓰이면 내부 jakarta 검증기를 부른 뒤 `ConstraintViolation`을 `FieldError`로 바꿔 `Errors`에 등록한다.

문서 예제도 대상 객체에 바인딩을 마친 다음 검증 로직을 호출하는 순서다.

## 주의
- `@Valid` 메서드 파라미터는 필드·속성의 위반까지 연쇄(cascade)로 잡히고, 그 결과는 오류를 `FieldError`로 보여 주는 `ParameterErrors`로 묶인다.
- 서비스 메서드 파라미터를 검증하려면 `MethodValidationPostProcessor`를 빈으로 등록하고 클래스에 `@Validated`를 붙인다.
- `@Size` 위반이면 `Size.person.name`, `Size.name`, `Size.java.lang.String`, `Size` 같은 오류 코드가 만들어지므로, 메시지 소스에 그 코드로 문구를 등록해 기본 메시지를 바꿀 수 있다.', '제약을 애너테이션 메타데이터로 선언하게 한 것은 검증 규칙을 모델 옆에 모아 웹·서비스 계층이 같은 규칙을 공유하게 하려는 설계다. 대신 규칙이 언제 실행되는지는 프레임워크가 정하므로, 호출 경로마다 검증이 실제로 도는지 확인해야 한다.

### 다른 선택지
- 메서드 검증(`MethodValidationPostProcessor` + `@Validated`): 서비스 경계에서 파라미터를 검사한다. 인터페이스 메서드면 JDK 동적 프록시, 아니면 CGLIB 프록시에 기대므로 프록시의 제약을 받고, 직접 필드 접근으로는 동작하지 않는다.
- 스프링 MVC·WebFlux의 내장 메서드 검증: 같은 기반을 AOP 없이 쓴다. 웹 입력만 검사하면 이쪽으로 충분하다.
- `DataBinder`에 로컬로 거는 스프링 `Validator`: `addValidators`·`replaceValidators`로 여러 검증기를 걸 수 있어, 전역 Bean Validation과 로컬 규칙을 함께 쓸 때 맞다.

### 예외 모양 고르기
기본은 `ConstraintViolationException`이다. `setAdaptConstraintViolations(true)`를 켜면 `MethodValidationException`이 나고, 오류가 파라미터별 `ParameterValidationResult`로 묶인다. 오류 응답을 파라미터 단위로 만들려면 후자가 다루기 쉽다.

### 위험
커스텀 `ConstraintValidator`는 `SpringConstraintValidatorFactory` 덕분에 다른 빈을 주입받을 수 있다. 편하지만 DB 조회 같은 무거운 의존을 넣으면 검증이 느려지고 단위 테스트가 어려워지니 꼭 필요한 곳에만 쓴다.',
 'import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, max = 64) String password,
        @NotBlank @Size(max = 20) String nickname) { }

@PostMapping("/api/auth/signup")
public ResponseEntity<Void> signup(@Valid @RequestBody SignupRequest req) { ... }',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/validation/beanvalidation.html'),

-- data/seed/concepts/web/cookie-session.md
('쿠키와 세션', 'web', 'BEGINNER',
 'HTTP 요청은 서로를 기억하지 못한다. 쿠키는 서버가 브라우저에 맡겨 두고 다음 요청마다 돌려받는 작은 값이고, 세션은 사용자 상태를 서버에 두고 그 열쇠(세션 ID)만 쿠키로 오가게 하는 방식이다.',
 '쿠키는 서버가 브라우저에게 맡긴 번호표예요. 브라우저가 요청할 때마다 번호표를 같이 내밀면, 서버는 "아까 로그인한 그 사람이구나" 하고 알아봐요. 진짜 정보는 서버가 따로 보관해요.', '로그인 성공 응답의 `Set-Cookie`로 세션 ID를 내려주면 브라우저가 이후 요청의 `Cookie`에 자동으로 붙인다. 세션 ID 쿠키에는 `HttpOnly`·`Secure`·`SameSite`를 함께 둔다.', '쿠키는 브라우저가 알아서 보낸다는 편리함 때문에 공격자가 꾸민 요청에도 실린다. 세션 ID를 쿠키로 다루는 설계는 XSS로 값이 새는 길과 CSRF로 대신 쓰이는 길을 둘 다 막아야 완성된다.',
 '## 핵심
- 서버가 응답 헤더 `Set-Cookie`로 값을 주면 브라우저가 저장하고, 조건이 맞는 다음 요청에 `Cookie` 헤더로 실어 보낸다. 클라이언트 코드가 따로 할 일은 없다.
- 세션 방식에서는 로그인 정보·장바구니 같은 상태가 서버 저장소에 있고, 쿠키에는 그 상태를 찾는 무작위 ID만 담긴다. 그래서 서버가 세션을 지우면 쿠키가 남아 있어도 로그인은 끝난다.
- 쿠키 속성으로 수명(`Max-Age`·`Expires`), 보낼 범위(`Domain`·`Path`), 안전 장치(`Secure`·`HttpOnly`·`SameSite`)를 정한다.

## 주의
- 쿠키는 매 요청에 실려 가므로 크게 만들수록 모든 요청이 무거워진다. 화면 설정처럼 브라우저 안에서만 쓰는 값은 Web Storage나 IndexedDB가 맞다.
- 비밀번호나 개인정보를 쿠키 값에 직접 넣지 않는다. 사용자가 볼 수 있고 바꿀 수도 있는 값이다.
- 쿠키로 로그인을 유지하면 브라우저가 다른 사이트에서 시작된 요청에도 쿠키를 붙일 수 있어 CSRF 대책이 함께 필요하다.',
 '목욕탕에 들어가면 신발장 열쇠를 받죠. 신발은 신발장(서버)에 있고, 손목에는 열쇠 번호(쿠키)만 차고 다녀요. 나갈 때 번호만 보여 주면 내 신발을 찾아 줘요.

웹도 비슷해요. HTTP는 요청 하나하나를 따로 처리해서, 방금 로그인한 사람이 다음 요청을 보내도 누군지 몰라요. 그래서 세션 방식을 쓰는 쇼핑몰 서버는 로그인에 성공하면 "이 번호를 갖고 다니세요"라며 쿠키를 건네요. 그 뒤로 브라우저는 장바구니나 주문 내역을 불러올 때마다 번호를 함께 보내고, 서버는 번호로 보관해 둔 회원 정보를 찾아요.

바이브노트는 조금 달라요. 서버에 세션을 두지 않고, 로그인 증명(토큰)은 화면 메모리에 들고 다니며, 그 증명을 다시 받는 데 쓰는 열쇠 하나만 쿠키로 둬요.

## 용어
- **쿠키**: 서버가 브라우저에 저장해 달라고 보내는 작은 이름=값 쌍이에요.
- **세션**: 서버가 로그인한 사용자의 상태를 기억해 두는 공간이에요. 세션 ID는 그 공간을 찾는 번호예요.
- **헤더**: 요청·응답 앞에 붙는 설명 줄이에요. `Set-Cookie`, `Cookie`가 헤더 이름이에요.
- **HttpOnly**: 이 쿠키는 자바스크립트가 읽지 못하게 하라는 표시예요.
- **Secure**: HTTPS로 암호화된 연결에서만 보내라는 표시예요.', '## 순서
1. 로그인 성공 응답에 `Set-Cookie`가 하나 이상 온다. 한 헤더에 쿠키 하나씩이다.
2. 브라우저는 이름·값과 속성을 함께 저장한다.
3. 이후 요청의 주소가 `Domain`·`Path`에 맞고, 만료되지 않았고, `Secure`·`SameSite` 조건도 통과하면, 해당 쿠키들을 세미콜론으로 이어 `Cookie` 헤더 하나로 보낸다.
4. 서버는 쿠키의 세션 ID로 저장소에서 사용자를 찾는다.

## 속성
- 수명: `Max-Age`(초)나 `Expires`(날짜)가 없으면 세션 쿠키가 되어 브라우저 세션이 끝날 때 지워진다. 둘 다 있으면 `Max-Age`가 우선한다.
- `Domain`: 빼면 쿠키를 만든 호스트에만 보낸다. 적으면 그 도메인의 서브도메인에도 보낸다.
- `Path`: 그 경로와 하위 경로 요청에 보낸다. `Path=/api`면 `/api/quizzes`에도 간다.
- `SameSite`: 다른 사이트에서 시작된 요청에 보낼지 정한다. `Strict`는 보내지 않고, `Lax`는 다른 사이트의 링크를 눌러 페이지 자체가 바뀌는 GET 이동에만 보내며, `None`은 항상 보내되 `Secure`가 있어야 한다.

## 주의
- 쿠키를 지우려면 같은 이름·`Path`·`Domain`으로 `Max-Age=0`을 내려준다. 이름이 같아도 `Path`나 `Domain`이 다르면 다른 쿠키로 취급되어 지워지지 않는다.
- FE와 API의 출처가 다르면 요청에 자격 증명을 포함하는 옵션(`credentials`)과 서버의 CORS 허용 설정이 모두 있어야 쿠키가 오간다.', '## 설계 의도
쿠키는 클라이언트 코드 없이 상태를 이어 주려고 만든 장치라, "누가 시작한 요청이든 조건만 맞으면 보낸다"가 기본값이다. 이 성질이 세션 유지를 쉽게 만들지만 공격 표면도 만든다.

## 위험과 대응
- 탈취: 스크립트가 읽을 수 있는 세션 쿠키는 XSS 한 번으로 밖으로 보내진다. 세션 ID 쿠키에는 `HttpOnly`를 두고, 평문 구간에서 엿보이지 않게 `Secure`를 둔다.
- 대신 쓰기(CSRF): 다른 사이트의 폼이나 이미지 요청에도 쿠키가 붙을 수 있다. `SameSite`를 기본으로 두고, 상태를 바꾸는 요청에는 CSRF 토큰 같은 추가 확인을 겹친다.
- 하위 도메인 덮어쓰기: 같은 상위 도메인을 쓰는 다른 서브도메인이 같은 이름의 쿠키를 심을 수 있다. 이름 앞에 `__Host-`를 붙이면 `Secure`, `Path=/`, `Domain` 없음 조건을 만족해야만 저장되어 이런 덮어쓰기를 막는다.

## 다른 선택지
세션 대신 서명된 토큰에 사용자 정보를 담으면 서버 저장소 조회가 사라지지만, 발급한 토큰을 중간에 무효화하기 어려워진다. 즉시 로그아웃·강제 만료가 중요하면 서버 세션 쪽이 다루기 쉽다. 바이브노트는 그 중간을 택했다. 수명이 짧은 Access JWT는 FE 메모리에만 두고 `Authorization` 헤더로 보내며, 재발급용 Refresh 토큰만 `HttpOnly`·`SameSite=Strict`·`Path=/api/auth` 쿠키로 두어 다른 API 요청에는 실리지 않게 했다. 추적 목적의 쿠키는 지역에 따라 저장 전 사용자 동의를 받아야 할 수 있다.',
 '### 세션 방식 쇼핑몰 예시 (바이브노트는 세션 대신 JWT를 쓴다)
### 1) 로그인 성공: 세션 ID와 언어 설정 쿠키를 내려준다
POST /api/login HTTP/1.1
Host: shop.example
Content-Type: application/json

HTTP/1.1 200 OK
Set-Cookie: __Host-SID=7f3a9c0e; Path=/; Secure; HttpOnly; SameSite=Lax
Set-Cookie: lang=ko; Path=/; Max-Age=2592000; Secure; SameSite=Lax

### 2) 다음 요청: 브라우저가 두 쿠키를 한 헤더로 모아 보낸다
GET /api/cart HTTP/1.1
Host: shop.example
Cookie: __Host-SID=7f3a9c0e; lang=ko

### 3) 로그아웃: 서버 세션을 지우고, 같은 이름·Path로 Max-Age=0을 보내 쿠키도 지운다
POST /api/logout HTTP/1.1
Host: shop.example
Cookie: __Host-SID=7f3a9c0e; lang=ko

HTTP/1.1 204 No Content
Set-Cookie: __Host-SID=; Path=/; Secure; HttpOnly; SameSite=Lax; Max-Age=0

// shop.example 페이지에서 같은 호스트의 API를 부른다.
// fetch 기본값(credentials: "same-origin")만으로 브라우저가 두 쿠키를 붙인다
async function loadMyCart() {
  const res = await fetch("/api/cart");
  if (!res.ok) throw new Error(`장바구니 조회 실패: ${res.status}`);
  return res.json();
}

// 다른 출처(예: api.shop.example)를 부를 때는 credentials: "include"와 서버의 CORS 허용이 모두 필요하다.
// 그래도 __Host- 쿠키는 만든 호스트(shop.example) 전용이라 api.shop.example 요청에는 실리지 않는다.

// HttpOnly 쿠키는 스크립트에 보이지 않는다
// shop.example 페이지에서 document.cookie를 읽으면 "lang=ko"만 나온다',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/ko/docs/Web/HTTP/Guides/Cookies'),

-- data/seed/concepts/web/cors.md
('CORS', 'web', 'JUNIOR',
 'CORS는 브라우저가 다른 출처(도메인·포트)로 보내는 요청을 서버가 허용하는지 확인하는 규칙이다. 프론트(5173)와 백엔드(8080)를 따로 띄우면 바로 CORS 오류를 만난다.',
 'CORS는 브라우저가 "다른 곳(출처)에서 온 요청"을 서버가 허락했는지 확인하는 방문자 명단 같은 거예요. 서버가 명단에 적어 준 출처의 화면만 응답을 받을 수 있어요.', '스프링 MVC는 `@CrossOrigin`이나 `WebMvcConfigurer.addCorsMappings`로 허용할 출처·메서드·헤더를 선언하게 하고, `HandlerMapping`이 preflight 요청에는 직접 응답하고 실제 요청에는 CORS 응답 헤더를 붙인다.', 'CORS는 IFRAME·JSONP 같은 우회 대신 서버가 허용 범위를 선언하게 한 규약이다. 자격 증명을 허용할수록 설정한 도메인을 깊이 신뢰하게 되어 공격 표면이 넓어진다.',
 '## 핵심
- 출처는 프로토콜 + 호스트 + 포트다. 포트만 달라도 다른 출처다.
- 브라우저는 응답의 `Access-Control-Allow-Origin` 등 헤더를 보고 허용 여부를 판단한다. 서버가 아니라 브라우저가 막는 것이다.
- JSON 요청이나 Authorization 헤더가 있으면 먼저 OPTIONS 사전 요청(preflight)을 보낸다.

## 주의
- 스프링 시큐리티를 쓰면 시큐리티 설정에서도 CORS를 켜야 preflight가 인증에 막히지 않는다.
- `allowedOrigins("*")`와 자격 증명 허용을 같이 쓸 수 없다. 허용할 출처를 명시한다.

더 읽기: MDN 교차 출처 리소스 공유 https://developer.mozilla.org/ko/docs/Web/HTTP/Guides/CORS',
 '아파트 경비실을 떠올려 보세요. 방문객이 오면 경비원은 그 집이 미리 알려 준 방문자 명단을 보고 들여보낼지 정해요. 브라우저가 경비원이고, 서버의 CORS 설정이 방문자 명단이에요.

브라우저는 보안 때문에 지금 페이지와 다른 출처로 보내는 자바스크립트 요청을 기본으로 막아요. 한 탭에 은행 사이트, 다른 탭에 나쁜 사이트가 열려 있을 때, 나쁜 사이트의 스크립트가 내 로그인 정보로 은행 API를 부르면 안 되니까요. 서버가 "이 출처는 괜찮다"고 미리 선언해 두어야 브라우저가 응답을 화면에 넘겨줘요.

## 용어
- 출처(origin): 요청을 보낸 페이지가 어디인지를 나타내요. 요청의 `Origin` 헤더에 담겨 가요.
- preflight: 본 요청 전에 "이렇게 보내도 되나요?" 하고 먼저 묻는 예비 요청이에요.
- 자격 증명(credentials): 쿠키처럼 사용자를 알아보는 정보예요.

## 언제 보게 되나
프론트엔드 개발 서버와 백엔드 서버를 따로 띄우고 처음 API를 부를 때, 브라우저 콘솔에 CORS 오류가 빨갛게 뜨는 것으로 처음 만나요.', '## 핵심
- 교차 출처 요청(`Origin` 헤더가 있고 요청 호스트와 다른 요청)을 받으려면 CORS 설정을 명시해야 한다. 맞는 설정이 없으면 CORS 헤더가 붙지 않고 브라우저가 응답을 거부한다.
- 메서드·클래스 단위는 `@CrossOrigin`, 전역은 `addCorsMappings`에서 `registry.addMapping("/api/**")`로 선언한다.
- `@CrossOrigin` 기본값은 모든 출처·모든 헤더·그 메서드에 매핑된 HTTP 메서드, `maxAge` 30분이다. 전역 설정의 기본 메서드는 GET·HEAD·POST다.

## 순서
1. `HandlerMapping`이 요청을 핸들러에 매핑한다.
2. 그 요청과 핸들러에 맞는 CORS 설정을 확인한다.
3. preflight 요청이면 바로 응답하고, 단순·실제 요청이면 가로채 검증한 뒤 필요한 CORS 응답 헤더를 붙인다.

핸들러를 먼저 찾는 이유는 전역 설정에 핸들러별 `@CrossOrigin` 설정까지 합쳐야 최종 허용 범위가 정해지기 때문이다.

## 주의
- 전역 설정에서 PUT·DELETE가 필요하면 `allowedMethods`에 직접 적는다. 기본은 GET·HEAD·POST뿐이다.
- `allowCredentials(true)`를 켜면 `allowedOrigins`에 `"*"`를 쓸 수 없다. 구체적인 도메인을 적거나 `allowedOriginPatterns`를 쓴다.
- 스프링 시큐리티는 자체 CORS 지원이 있으므로, `CorsFilter`를 따로 만들기 전에 시큐리티 쪽 설정을 먼저 확인한다.', 'CORS는 브라우저가 막고 서버가 허용 범위를 선언하는 구조다. IFRAME이나 JSONP처럼 덜 안전하고 기능도 약한 우회 대신, 표준 헤더로 허용 범위를 표현하게 한 것이 설계 의도다. 대가는 서버 설정이 곧 보안 정책이 된다는 점이다.

### 설정 위치 고르기
- `@CrossOrigin`: 핸들러 단위로 세밀하다. 대신 흩어지면 전체 정책을 한눈에 보기 어렵다.
- `addCorsMappings` 전역 설정: 하나의 전역 맵이 모든 `HandlerMapping`에 전달된다. 대부분 앱의 기본 선택이다.
- `CorsFilter` + `CorsConfigurationSource`: 필터 단계에서 처리한다. 스프링 시큐리티와 함께 쓸 때는 시큐리티의 내장 지원과 겹치지 않게 본다.

전역과 로컬 설정은 대체로 더해진다(출처 목록을 합친다). `allowCredentials`·`maxAge`처럼 값 하나만 받는 속성은 로컬 값이 전역 값을 덮는다.

### 위험
- `allowCredentials`는 설정한 도메인을 높게 신뢰하는 선택이다. 쿠키·CSRF 토큰 같은 사용자별 민감 정보가 노출될 표면이 넓어진다.
- 자격 증명을 켠 상태에서 `allowedHeaders`·`allowedMethods`의 `"*"`는 preflight 요청의 헤더·메서드를 그대로 복사해 돌려준다. `exposedHeaders`의 `"*"`는 자격 증명 여부와 상관없이 와일드카드 그대로 쓰인다. 편하지만 가능하면 유한한 값 목록을 둔다.',
 '@Configuration
public class CorsConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("http://localhost:5173")
                .allowedMethods("GET", "POST", "PATCH", "DELETE")
                .allowCredentials(true);
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/web/webmvc-cors.html'),

-- data/seed/concepts/web/custom-validator.md
('커스텀 검증 애너테이션 (ConstraintValidator)', 'web', 'JUNIOR',
 '기본 제약(`@NotBlank` 등)으로 표현할 수 없는 규칙은 `@Constraint` 애너테이션과 `ConstraintValidator` 구현 한 쌍으로 직접 만든다. 스프링이 검증기를 만들어 주므로 다른 빈을 주입받아 쓸 수 있다.',
 '커스텀 검증 애너테이션은 기본 검사 도장으로는 부족할 때 우리 서비스만의 검사 도장을 새로 파는 일이에요. 도장(애너테이션)과 실제로 확인하는 검사원(검증기)을 한 쌍으로 만들어요.', '`@Constraint(validatedBy = XxxValidator.class)`를 붙인 애너테이션을 만들고 `ConstraintValidator<A, T>`의 `isValid`를 구현한다. 스프링이 검증기를 만들기 때문에 생성자로 다른 빈을 주입받을 수 있다.', '제약 선언과 검사 구현을 분리해 같은 규칙을 DTO 필드와 메서드 파라미터 어디에나 붙이게 했다. 검증기를 스프링 빈처럼 만들어 저장소 조회 같은 규칙도 넣을 수 있지만, 메서드 검증은 프록시를 거친 호출에서만 동작한다.',
 '## 핵심
- 제약 하나는 두 부분으로 이뤄진다: 제약과 속성을 선언하는 `@Constraint` 애너테이션, 실제 검사를 하는 `jakarta.validation.ConstraintValidator` 구현.
- `@Constraint(validatedBy = ...)`가 구현 클래스를 가리키고, 실행 중 제약 애너테이션을 만나면 `ConstraintValidatorFactory`가 그 구현을 만든다.
- `LocalValidatorFactoryBean`은 기본으로 `SpringConstraintValidatorFactory`를 구성해 스프링이 검증기를 만들게 하므로, 검증기도 다른 빈처럼 의존성을 주입받는다.
- 서비스 메서드의 파라미터를 검사하려면 `MethodValidationPostProcessor`를 두고 대상 클래스에 `@Validated`를 붙인다.

## 주의
- 스프링 메서드 검증은 AOP 프록시에 기대므로 프록시를 거친 메서드 호출만 검사된다. 필드에 직접 접근하면 동작하지 않는다.
- 스프링 MVC는 같은 메서드 검증을 AOP 없이 기본으로 지원한다.
- 기본 오류 메시지는 `MessageSource` 메시지 파일에 오류 코드로 키를 적어 바꿀 수 있다.',
 '놀이공원 입구에는 "키 120cm 이상" 같은 기본 표지판이 있죠. 그런데 "올해 연간 회원권이 있는 사람만" 같은 규칙은 표지판만으로는 확인할 수 없어서, 회원 명단을 볼 수 있는 직원이 필요해요. 커스텀 검증 애너테이션이 그 역할이에요. 표지판(애너테이션)을 붙여 두면 직원(검증기)이 실제로 확인해요.

스프링에서는 그 직원이 다른 부품을 넘겨받을 수 있어요. 그래서 "목록에 있는 카테고리인지" 같은 확인도 할 수 있어요.

## 용어
- 검증(validation): 들어온 값이 규칙에 맞는지 확인하는 일이에요.
- Bean Validation: `@NotBlank`·`@Size`처럼 애너테이션으로 규칙을 선언하는 자바 표준이에요.
- 제약(constraint): `@NotBlank`처럼 값이 지켜야 할 규칙 하나예요.
- 검증기(validator): 그 규칙을 실제로 검사하는 클래스예요.
- 의존성 주입: 스프링이 필요한 부품을 객체에 대신 넣어 주는 일이에요.

## 언제 보게 되나요
요청 DTO에 `@ValidCategory`처럼 처음 보는 애너테이션이 붙어 있으면, 그 이름으로 `ConstraintValidator`를 구현한 클래스를 찾아보세요. 실제 규칙은 그 클래스의 `isValid` 메서드에 있어요.', '## 핵심
- 애너테이션에 `@Constraint(validatedBy = AllowedCategoryValidator.class)`와 `@Target`·`@Retention(RUNTIME)`을 붙인다.
- 검증기는 `ConstraintValidator<AllowedCategory, String>`을 구현하고 `isValid(value, context)`에서 참·거짓을 돌려준다.
- 스프링이 검증기를 만들므로 문서 예제처럼 `@Autowired` 필드나 생성자로 다른 빈을 받을 수 있다.
- 컨트롤러에서는 `@Valid @RequestBody`로 DTO를 검사하고, 서비스 메서드는 클래스에 `@Validated`를 붙여 파라미터를 검사한다.

## 순서
1. 요청 DTO나 메서드 파라미터에 붙은 제약 애너테이션을 만난다.
2. `ConstraintValidatorFactory`(스프링에서는 `SpringConstraintValidatorFactory`)가 `validatedBy`에 적힌 검증기를 만든다. 이때 의존성이 주입된다.
3. `isValid`가 불려 결과가 위반 목록으로 모인다.
4. 메서드 검증에서는 기본으로 `ConstraintViolationException`이 던져진다.

검증기가 스프링을 거쳐 만들어지기 때문에 2단계에서 주입이 가능하다. 그래서 검증기를 직접 `new`로 만들지 않고 애너테이션으로만 연결한다.

## 주의
- `MethodValidationPostProcessor`의 `setAdaptConstraintViolations(true)`를 켜면 `ConstraintViolationException` 대신 파라미터별로 묶은 `MethodValidationException`이 던져진다.
- 같은 클래스 안에서 자기 메서드를 부르면 프록시를 거치지 않아 메서드 검증이 일어나지 않는다.', '## 설계 의도
선언(`@Constraint`)과 구현(`ConstraintValidator`)을 나눠, 도메인 모델에는 규칙의 이름만 남기고 검사 로직은 교체 가능한 클래스로 뺐다. 스프링은 `SpringConstraintValidatorFactory`로 검증기 생성을 맡아 주입을 열어 줬다. 대가는 검증기가 다른 빈에 기대면 그 규칙을 스프링 밖에서 단독으로 쓰기 어려워진다는 점이다.

## 다른 선택지
- Bean Validation API를 직접 쓰려면 `jakarta.validation.Validator`를, 스프링 `Errors`에 `FieldError`로 받으려면 `org.springframework.validation.Validator`를 주입받는다. `LocalValidatorFactoryBean`이 둘 다 구현한다.
- 메서드 검증 예외를 다루기 쉽게 하려면 `setAdaptConstraintViolations(true)`로 `MethodValidationException`을 받는다. 파라미터별 `ParameterValidationResult`로 오류가 묶인다.
- 스프링 MVC 컨트롤러라면 AOP 없이 기본 메서드 검증을 쓸 수 있다.

## 위험
- 메서드 검증은 JDK 동적 프록시나 CGLIB 프록시에 기대므로, 프록시를 거치지 않는 호출이나 필드 직접 접근에서는 검사가 빠진다.
- 검증기 안에서 저장소를 조회하면 검사마다 외부 호출이 생긴다. 규칙이 무거우면 서비스 로직으로 옮길지 따져 보기를 권한다.',
 'import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = AllowedCategoryValidator.class)
@interface AllowedCategory {
    String message() default "지원하지 않는 카테고리입니다";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}

@Component
class CategoryRegistry {
    private final Set<String> names = Set.of("java", "spring", "web");
    boolean exists(String name) { return names.contains(name); }
}

// 스프링이 만들어 주므로 다른 빈을 생성자로 받을 수 있다
class AllowedCategoryValidator implements ConstraintValidator<AllowedCategory, String> {
    private final CategoryRegistry registry;
    AllowedCategoryValidator(CategoryRegistry registry) { this.registry = registry; }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || registry.exists(value); // null 검사는 @NotBlank에 맡긴다
    }
}

record CardRequest(@NotBlank String name, @NotBlank @AllowedCategory String category) {}

@RestController
class CardController {
    @PostMapping("/api/cards")
    String create(@Valid @RequestBody CardRequest request) { return request.name(); }
}

@Service
@Validated // 스프링 메서드 검증 대상: 프록시를 거친 호출만 검사한다
class CardService {
    public String move(@AllowedCategory String category, @NotBlank String name) { return category + "/" + name; }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/core/validation/beanvalidation.html'),

-- data/seed/concepts/web/dispatcher-servlet.md
('DispatcherServlet 요청 처리 흐름', 'web', 'JUNIOR',
 '스프링 MVC는 프런트 컨트롤러 패턴을 따른다. 모든 요청을 서블릿 하나인 `DispatcherServlet`이 먼저 받고, 요청 매핑·뷰 결정·예외 처리 같은 실제 일은 스프링 설정에서 찾은 위임 컴포넌트에 맡긴다.',
 '`DispatcherServlet`은 큰 회사의 안내 데스크 같아요. 모든 방문객(요청)이 먼저 여기로 와서, 담당 부서(컨트롤러)로 안내받아요.', '`DispatcherServlet`은 서블릿 컨테이너에 등록된 중앙 서블릿으로, 스프링 설정에서 찾은 위임 컴포넌트를 이용해 요청을 처리할 핸들러를 고르고 뷰 결정과 예외 처리를 맡긴다.', '처리 순서는 서블릿 하나에 고정하고 각 단계는 교체 가능한 위임 컴포넌트로 뺀 설계다. 덕분에 설정만으로 흐름을 바꿀 수 있지만, 요청 하나가 어떤 컴포넌트를 거쳤는지는 코드만 봐서는 드러나지 않는다.',
 '## 핵심
- `DispatcherServlet`은 요청 처리의 공통 알고리즘을 제공하는 중앙 서블릿이고, 실제 작업은 설정으로 바꿀 수 있는 위임 컴포넌트가 한다.
- 다른 서블릿처럼 서블릿 명세에 따라 자바 설정이나 `web.xml`로 선언하고 URL에 매핑해야 한다.
- 등록된 뒤에는 스프링 설정에서 요청 매핑, 뷰 결정, 예외 처리 등에 필요한 위임 컴포넌트를 찾는다.
- 스프링 부트는 다른 순서로 시작한다. 스프링 설정으로 자신과 내장 서블릿 컨테이너를 띄우고, 설정에서 찾은 `Filter`·`Servlet` 선언을 컨테이너에 등록한다.

## 주의
- 스프링 부트 프로젝트에서는 `DispatcherServlet`을 직접 등록하는 코드를 보통 쓰지 않는다. 옛 예제의 `WebApplicationInitializer`·`web.xml`은 부트 없이 구성할 때의 방식이다.
- `@RestController` 메서드는 서블릿이 아니다. 요청은 먼저 `DispatcherServlet`으로 들어오고, 위임 컴포넌트를 거쳐 컨트롤러 메서드에 닿는다고 이해하면 흐름을 따라가기 쉽다.',
 '큰 병원에 가면 먼저 접수 창구에 들러요. 접수 직원은 직접 진료하지 않아요. 증상을 듣고 어느 과로 갈지 정해 주고, 진료가 끝나면 결과를 받아 안내해 줘요. `DispatcherServlet`이 바로 이 접수 창구예요.

브라우저나 프론트엔드가 보낸 요청은 모두 이 서블릿 하나로 먼저 들어와요. 이 서블릿은 "이 주소는 어느 컨트롤러가 맡지?"를 찾아 일을 넘기고, 문제가 생기면 예외 처리 담당에게 넘겨요. 실제 일은 각 담당이 하고, 접수 창구는 정해진 순서대로 연결만 해요.

## 용어
- 서블릿(Servlet): 자바 웹 서버에서 HTTP 요청을 받아 응답을 만드는 객체예요.
- 서블릿 컨테이너: 톰캣처럼 서블릿을 실행하고 요청을 전해 주는 프로그램이에요.
- 프런트 컨트롤러: 모든 요청을 한 입구에서 먼저 받는 설계 방식이에요.
- 위임 컴포넌트: 입구가 일을 넘기는 담당 객체들이에요.
- 매핑: 요청 주소와 그 요청을 처리할 메서드를 짝지어 두는 일이에요.

## 언제 보게 되나요
오류 로그의 스택 트레이스 중간에 `DispatcherServlet`이 보여요. 내 컨트롤러 메서드가 어떤 경로로 불렸는지 따라갈 때 이 이름이 출발점이 돼요.', '## 핵심
- `DispatcherServlet`은 공통 처리 알고리즘을 갖고, 요청 매핑·뷰 결정·예외 처리는 스프링 설정에서 찾은 위임 컴포넌트가 맡는다.
- 부트 없이 구성할 때는 `WebApplicationInitializer`를 구현해 `new DispatcherServlet(context)`를 `servletContext.addServlet(...)`으로 등록하고 `addMapping(...)`으로 URL에 매핑한다. 이 구현은 서블릿 컨테이너가 자동으로 찾는다.
- `ServletContext` API를 직접 쓰는 대신 `AbstractAnnotationConfigDispatcherServletInitializer`를 상속해 필요한 메서드만 재정의할 수도 있다.
- 위임 컴포넌트의 구체적인 종류는 같은 문서의 하위 절(Special Bean Types)에서 이어 다룬다. `HandlerMapping`·`HandlerAdapter`·`HandlerExceptionResolver`·`ViewResolver` 같은 이름이 거기서 나온다.

## 순서
1. 스프링 웹 설정을 담은 `ApplicationContext`를 만든다.
2. 그 컨텍스트로 `DispatcherServlet`을 만들어 서블릿 컨테이너에 등록하고 URL에 매핑한다.
3. `DispatcherServlet`이 컨텍스트에서 위임 컴포넌트를 찾는다.
4. 요청이 오면 요청 매핑으로 처리할 컨트롤러 메서드를 정하고, 예외가 나면 예외 처리 컴포넌트에, 화면이 필요하면 뷰 결정 컴포넌트에 맡긴다.

컨텍스트가 먼저 있어야 3단계에서 위임 컴포넌트를 찾을 수 있으므로, 예제도 컨텍스트를 만든 뒤 서블릿을 만든다.

## 주의
- 스프링 부트는 이 등록 과정을 스프링 설정으로 대신한다. 부트 프로젝트에 `WebApplicationInitializer`를 따로 추가하기보다 부트 설정을 쓰는 편이 좋다.', '## 설계 의도
프런트 컨트롤러가 공통 알고리즘만 갖고 실제 일은 설정 가능한 위임 컴포넌트에 맡기는 구조라, 문서 표현대로 유연하고 다양한 작업 흐름을 지원한다. 위임 컴포넌트를 스프링 설정에서 찾으므로 빈을 바꾸면 처리 방식이 바뀐다. 대가는 흐름이 설정에 흩어져 있어 한 요청의 경로를 코드만으로 추적하기 어렵다는 점이다.

## 다른 선택지
- 부트 없이: `WebApplicationInitializer` 직접 구현, `AbstractAnnotationConfigDispatcherServletInitializer` 상속, 또는 `web.xml` 선언.
- 프로그래밍 방식이라면 `AnnotationConfigWebApplicationContext` 대신 `GenericWebApplicationContext`를 쓸 수 있다.
- 스프링 부트: 서블릿 컨테이너 생명주기에 끼어드는 대신 스프링 설정으로 내장 컨테이너를 띄우고 `Filter`·`Servlet` 빈을 등록한다.
- 리액티브 스택에는 같은 역할을 하는 별도 구성 요소가 있다.

## 위험
- 부트 프로젝트에 서블릿 컨테이너 방식의 초기화 코드를 섞으면, 시작 순서가 두 갈래가 되어 어느 쪽 설정이 적용되는지 헷갈리기 쉽다. 한 방식으로 맞추기를 권한다.',
 'import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletRegistration;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.WebApplicationInitializer;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

// 스프링 부트 없이 구성할 때: 서블릿 컨테이너가 이 클래스를 찾아 시작할 때 부른다
// (스프링 부트는 이 등록을 스프링 설정으로 대신하므로 이 클래스가 필요 없다)
class StudyWebInitializer implements WebApplicationInitializer {

    @Override
    public void onStartup(ServletContext servletContext) {
        // 1. 위임 컴포넌트를 찾을 스프링 웹 설정
        AnnotationConfigWebApplicationContext context = new AnnotationConfigWebApplicationContext();
        context.register(StudyWebConfig.class, HelloController.class);

        // 2. 중앙 서블릿 하나를 만들어 등록하고 모든 경로에 매핑
        DispatcherServlet dispatcher = new DispatcherServlet(context);
        ServletRegistration.Dynamic registration = servletContext.addServlet("dispatcher", dispatcher);
        registration.setLoadOnStartup(1);
        registration.addMapping("/");
    }
}

@Configuration
@EnableWebMvc
class StudyWebConfig { }

// 요청 매핑으로 찾아져 실제 일을 맡는 컨트롤러 (GET /hello)
@RestController
class HelloController {

    @GetMapping("/hello")
    String hello() { return "hi"; }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-servlet.html'),

-- data/seed/concepts/web/fetch-api.md
('Fetch API', 'web', 'BEGINNER',
 'Fetch API는 브라우저 표준 함수 `fetch()`로 HTTP 요청을 보내고 응답을 `Response` 객체로 받는 인터페이스다. 결과가 Promise로 오므로 `await`와 함께 쓰고, 상태 확인과 본문 읽기는 호출하는 쪽이 직접 한다.',
 'fetch는 서버에 "이 자료 보내 주세요"라고 편지를 부치는 함수예요. 답장 봉투가 먼저 오고, 봉투를 열어야 안의 내용(JSON)을 읽을 수 있어요. 봉투가 왔다고 좋은 소식인 건 아니라서 `ok` 표시를 꼭 확인해요.', '`await fetch(url, { method, headers, body, signal })`로 `Response`를 받고, `res.ok`·`res.status`를 확인한 뒤 `await res.json()`으로 본문을 읽는다. 4xx·5xx는 거부되지 않으므로 오류로 바꾸는 일은 직접 한다.', 'fetch는 요청과 응답을 `Request`·`Response`·`Headers` 객체로 드러낸 저수준 API다. HTTP 의미(상태 코드 해석, 오류 본문 형식, 시간 제한)를 정하지 않으므로, 앱마다 이 정책을 한 곳의 공통 함수로 모아 두는 편이 좋다.',
 '## 핵심
- `fetch(주소, 옵션)`은 응답 헤더가 도착하면 `Response`로 이행하는 Promise를 돌려준다. 본문은 `json()`·`text()`·`blob()`을 다시 `await`해서 읽는다.
- 서버가 404나 500으로 답해도 Promise는 이행된다. 거부는 네트워크 연결 실패, CORS 차단, 요청 취소처럼 응답 자체를 받지 못했을 때만 일어난다. 그래서 `res.ok`(상태 200~299)를 직접 확인한다.
- JSON을 보낼 때는 `body`에 `JSON.stringify(데이터)`를 넣고 `Content-Type: application/json` 헤더를 함께 적는다. `FormData`를 보낼 때는 Content-Type을 적지 않아야 브라우저가 경계값까지 알맞게 채운다.
- 쿠키 같은 자격 증명은 기본값(`credentials: "same-origin"`)에서 같은 출처 요청에만 실린다.
- 시간 제한이나 취소는 `AbortController`의 `signal`을 옵션으로 넘기고 `abort()`를 부른다.

## 주의
- 응답 본문은 한 번만 읽을 수 있다. 두 번 필요하면 읽기 전에 `res.clone()`으로 복사한다.
- 본문이 없는 204 응답에 `res.json()`을 부르면 해석 오류가 난다. 상태를 보고 건너뛴다.',
 '친구에게 편지로 부탁을 한다고 해 볼게요. 편지를 부치면(요청) 얼마 뒤 답장 봉투가 와요(응답). 봉투 겉에는 "잘 처리했어요"인지 "그런 건 없어요"인지 적힌 표시(상태 코드)가 있고, 안에는 자세한 내용(본문)이 들어 있어요.

`fetch()`도 이 순서예요. 먼저 봉투(`Response`)가 오고, 내용은 `json()`으로 한 번 더 열어야 해요. 두 번 다 시간이 걸리는 일이라 `await`를 두 번 써요.

헷갈리기 쉬운 점은, "그런 퀴즈는 없어요(404)"라는 답장도 fetch 입장에서는 무사히 도착한 편지라는 거예요. 우체국이 편지를 잃어버린 경우(네트워크 오류)만 실패로 쳐요. 그래서 봉투의 `ok` 표시를 보고 좋은 소식인지 직접 확인해야 해요.

## 용어
- 요청: 브라우저가 서버에 보내는 부탁이에요. 주소, 방법(GET·POST), 내용이 들어가요
- 응답: 서버가 돌려준 답이에요. 상태 코드, 헤더, 본문으로 이루어져요
- 상태 코드: 결과를 나타내는 세 자리 숫자예요. 200번대는 성공, 404는 찾을 수 없음, 500번대는 서버 오류예요
- 본문: 응답 안에 든 실제 내용이에요
- JSON: 서버와 데이터를 주고받을 때 쓰는 글자 형식이에요
- `res.ok`: 상태 코드가 200~299이면 참이 되는 표시예요

## 언제 보게 되나
AI가 만들어 준 화면 코드에서 서버 데이터를 불러오는 부분을 열면 `fetch(` 호출을 만날 수 있어요. 바이브노트 프론트엔드는 같은 일을 axios라는 라이브러리를 감싼 공통 요청 함수로 해요.', '## 순서 (예제 `apiFetch`)
1. `AbortController`를 만들고 `setTimeout`으로 10초 뒤 `abort()`를 예약한다. 이 `signal`을 옵션에 넘긴다.
2. `fetch`에 `method`, `headers`, `body`, `credentials`, `signal`을 넘긴다. 보낼 데이터가 있을 때만 `JSON.stringify`와 Content-Type을 붙인다.
3. `Response`를 받으면 `res.ok`부터 본다. 실패면 오류 본문을 읽어 `Error`로 던진다. 오류 본문이 JSON이 아닐 수도 있으므로 `json()` 실패는 `statusText`로 대신한다.
4. 성공이면 204는 `null`로, 나머지는 `res.json()`으로 돌려준다.
5. `finally`에서 타이머를 지운다. 성공·실패와 상관없이 실행된다.

3번을 먼저 하는 이유는 404·500 응답도 이행으로 오기 때문이다. 확인하지 않으면 `{ code, message }` 같은 오류 본문을 정상 데이터로 화면에 그리게 된다.

## 핵심
- 거부 이유로 구분할 수 있다. 네트워크·CORS 문제는 `TypeError`, `abort()`로 취소하면 이름이 `AbortError`인 `DOMException`이다.
- `credentials`는 `same-origin`(기본), `include`(다른 출처에도 싣기), `omit`(싣지 않기) 중 하나다.
- `res.headers.get("content-type")`으로 본문 형식을 확인한 뒤 읽는 방법도 있다.

## 주의
- 본문을 읽는 메서드를 두 번 부르면 이미 사용된 본문이라 `TypeError`가 난다.', '## 설계 의도
fetch는 HTTP를 거의 그대로 보여 주는 부품에 가깝다. 요청과 응답이 각각 객체라서 만들어 두고 넘기거나 복사할 수 있고, 결과는 Promise라 `await`로 받는다. 상태 코드도 숫자로 건네줄 뿐 성공·실패를 대신 판정하지 않는다. 덕분에 404를 "아직 없음"이라는 정상 결과로 쓰는 API도 그대로 다룰 수 있지만, 판정 규칙은 앱이 정해야 한다.

## 대가
호출마다 `ok` 확인, 오류 본문 해석, JSON 파싱, 시간 제한을 되풀이해야 한다. 이 코드가 화면마다 흩어지면 어떤 곳은 확인을 빠뜨리고 어떤 곳은 다른 형식으로 오류를 띄운다. 예제처럼 공통 함수(`apiFetch`) 하나에 정책을 모으고, 화면 코드(`submitQuiz`)는 경로와 데이터만 넘기는 구조를 권한다.

## 다른 선택지
- 요청 라이브러리를 쓸 수도 있다. 바이브노트 FE는 axios 인스턴스 하나에 기본 경로(`/api`), 시간 제한, `Authorization` 헤더 붙이기를 모아 두었다. axios는 기본 설정에서 2xx 밖 상태를 거부로 바꾸므로, fetch와 섞어 쓰는 곳이 있으면 오류 처리 방식을 맞춘다.
- 시간 제한은 직접 만든 `AbortController` 대신 `AbortSignal.timeout(ms)`로 만든 신호를 넘길 수도 있다. 이때 시간 초과 거부의 이름은 `AbortError`가 아니라 `TimeoutError`다. 사용자가 누르는 취소 버튼까지 다뤄야 하면 컨트롤러를 직접 두는 편이 낫다.

## 위험
다른 출처의 API에 쿠키를 실어 보내려고 `credentials: "include"`를 켜면, 응답을 받으려면 서버도 맞춰 줘야 한다. 서버는 허용 출처를 `*`가 아닌 `https://app.example` 같은 정확한 값으로 돌려주고 `Access-Control-Allow-Credentials: true`도 보내야 하며, 하나라도 빠지면 브라우저가 응답을 스크립트에 넘기지 않는다. 쿠키가 실리는 요청이 늘수록 CSRF를 신경 쓸 곳도 늘어나므로 꼭 필요한 요청에만 켠다.',
 '// 공통 요청 함수: 상태 확인, 오류 변환, JSON 파싱, 시간 제한을 한곳에 모은다
async function apiFetch(path, { method = "GET", body, timeoutMs = 10_000 } = {}) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    const res = await fetch(path, {
      method,
      headers: body ? { "Content-Type": "application/json" } : {},
      body: body ? JSON.stringify(body) : undefined,
      credentials: "same-origin",
      signal: controller.signal,
    });
    if (!res.ok) {
      // 404·500도 여기까지 온다: fetch는 이 경우 거부하지 않는다
      const err = await res.json().catch(() => ({ message: res.statusText }));
      throw new Error(`${res.status} ${err.message}`);
    }
    return res.status === 204 ? null : await res.json();
  } finally {
    clearTimeout(timer);
  }
}

// 화면 코드는 경로와 데이터만 넘긴다
function submitQuiz(quizId, choice) {
  return apiFetch(`/api/quizzes/${quizId}/attempts`, { method: "POST", body: { choice } });
}

// 브라우저 없이 확인하려고 fetch를 가짜 서버로 바꾼다 (실제 앱에서는 하지 않는다)
globalThis.fetch = async (path, init) => {
  if (path.startsWith("/api/quizzes/99/")) {
    return Response.json({ code: "QUIZ_NOT_FOUND", message: "퀴즈를 찾을 수 없습니다" }, { status: 404 });
  }
  const { choice } = JSON.parse(init.body);
  return Response.json({ correct: choice === 2 });
};

submitQuiz(1, 2).then(console.log); // { correct: true }
submitQuiz(99, 1).catch((e) => console.log(e.message)); // 404 퀴즈를 찾을 수 없습니다',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/ko/docs/Web/API/Fetch_API/Using_Fetch'),

-- data/seed/concepts/web/filter-interceptor.md
('필터와 인터셉터', 'web', 'SENIOR',
 '서블릿 `Filter`는 나머지 필터 체인과 대상 서블릿 처리의 앞뒤에 공통 로직을 끼워 넣고, spring-web은 CORS·URL 처리 같은 필터를 기본 제공한다. 컨트롤러 단위로 끼어들 일은 인터셉터에 맡기는 편이 구분하기 쉽다.',
 '필터와 인터셉터는 건물 정문 보안 검색대와 각 층 사무실 앞 안내원 같은 거예요. 둘 다 요청이 목적지에 닿기 전에 공통으로 확인할 일을 한곳에서 맡아요.', '필터는 `OncePerRequestFilter`의 `doFilterInternal`에서 `chain.doFilter` 앞뒤로, 인터셉터는 `HandlerInterceptor`의 `preHandle`·`postHandle`·`afterCompletion`으로 끼어든다. 요청은 필터 → `DispatcherServlet` → 인터셉터 → 컨트롤러 순서로 들어간다.', '필터는 서블릿 전체를 감싸 `DispatcherServlet`보다 앞에서 요청을 다루지만 아직 어느 핸들러가 처리할지 모르고, 인터셉터는 핸들러가 정해진 뒤 `DispatcherServlet` 안에서 돈다. 그래서 일마다 층과 필터 순서를 함께 정해야 한다.',
 '## 핵심
- 필터(`jakarta.servlet.Filter`)는 서블릿 API의 부품으로, 나머지 필터 체인과 대상 서블릿 처리의 앞과 뒤에서 실행된다. 스프링 MVC에서 그 대상 서블릿은 `DispatcherServlet`이다.
- 인터셉터(`HandlerInterceptor`)는 `DispatcherServlet` 안에서 컨트롤러 호출 앞뒤에 끼어든다. 메서드는 `preHandle`·`postHandle`·`afterCompletion` 세 개다.
- 요청은 필터 → `DispatcherServlet` → `preHandle` → 컨트롤러 → `postHandle` → `afterCompletion` 순서로 지나간다.
- 스프링 부트에서는 `Filter`를 빈으로 선언하면 부트가 등록해 준다. 인터셉터는 보통 `WebMvcConfigurer.addInterceptors`에서 경로 패턴과 함께 등록한다.

## 주의
- 필터는 나머지 필터 체인과 대상 서블릿 처리의 앞뒤를 감싸므로, 요청을 막을 때가 아니면 `chain.doFilter(request, response)`를 부르는 편이 좋다.
- `preHandle`이 `false`를 돌려주면 컨트롤러가 불리지 않는다. 막을 때는 상태 코드 같은 응답을 직접 써 주는 편이 좋다.
- 스프링 시큐리티와 함께 CORS를 다룰 때는 인터셉터 대신 내장 `CorsFilter`를 시큐리티 필터 체인보다 앞에 둔다.',
 '큰 회사 건물을 떠올려 보세요. 정문 보안 검색대는 누가 어느 층에 가든 모든 방문객을 똑같이 확인해요. 반면 층마다 있는 안내원은 "이 사무실에 온 사람"만 보고 필요한 안내를 해 주죠. 필터가 정문 검색대, 인터셉터가 층별 안내원에 가까워요.

둘 다 요청이 컨트롤러에 닿기 전후로 끼어들어 공통 작업을 하게 해 줘요. 다른 출처에서 온 요청을 허용할지 정하는 일(CORS)이나 주소 끝의 `/`를 정리하는 일을 컨트롤러마다 따로 쓰지 않고 한곳에 맡길 수 있어요.

## 용어
- 필터(Filter): 모든 요청이 지나가는 입구에서 일하는 부품이에요.
- 인터셉터(Interceptor): 스프링 MVC 안에서 컨트롤러 호출 앞뒤에 끼어드는 부품이에요.
- 공통 관심사: 여러 기능이 똑같이 필요로 하는 일이에요.

## 언제 보게 되나
스프링 부트 프로젝트에서는 `Filter`를 빈으로 선언만 해도 부트가 등록해 줘요. 그래서 설정 클래스에 필터 빈이 보이면 이 이야기예요. AI 코드에서 공통 처리를 발견하면 필터인지 인터셉터인지부터 확인해 보세요.', '## 핵심
- 필터를 직접 만들 때는 스프링 빈 수명주기와 묶이는 `GenericFilterBean`이나, REQUEST 디스패치에서 한 번만 실행되고 FORWARD 디스패치는 건너뛰는 `OncePerRequestFilter`를 상속한다. `doFilterInternal` 안의 `chain.doFilter(req, res)` 줄이 ''앞''과 ''뒤''의 경계다.
- 인터셉터는 `HandlerInterceptor`를 구현하고 `addInterceptors`에서 `addPathPatterns("/api/**")`처럼 걸 경로를 고른다. 세 메서드에는 처리할 핸들러가 `handler` 인자로 들어온다.

## 순서
1. 필터들이 차례로 `chain.doFilter` 앞부분을 실행한다.
2. 마지막 필터 다음에 `DispatcherServlet`이 요청을 받아 처리할 컨트롤러 메서드를 찾는다.
3. 인터셉터의 `preHandle`이 실행된다. `true`면 계속하고 `false`면 여기서 멈춘다.
4. 컨트롤러 메서드가 실행된다.
5. 컨트롤러가 예외 없이 끝나면 `postHandle`이 실행된다.
6. 요청 처리가 모두 끝나면 `afterCompletion`이 실행된다. 단, 그 인터셉터의 `preHandle`이 `true`를 돌려준 경우에만 불린다. 예외가 났다면 `ex` 인자로 받는다.
7. 필터들이 `chain.doFilter` 다음 줄(뒷부분)을 안쪽 필터부터 차례로 실행한다.

## 왜 이 순서인가
필터는 서블릿 바깥에 있어서 아직 어느 컨트롤러가 처리할지 모른다. 인터셉터는 `DispatcherServlet`이 핸들러를 고른 뒤에 불리므로 경로 패턴별로 걸 수 있다. 그래서 요청·응답 내용을 다루는 일이나 모든 요청에 걸 일, 보안처럼 일찍 적용해야 하는 일은 필터에, 핸들러와 엮인 세밀한 전처리는 인터셉터에 두는 편이 좋다.

## 주의
- 걸린 시간처럼 앞뒤를 잇는 값은 예제처럼 `preHandle`에서 요청 속성에 넣고 `afterCompletion`에서 꺼내는 편이 안전하다. `postHandle`은 컨트롤러가 정상 종료했을 때만 불린다.
- 부트에서 `FilterRegistrationBean`으로 등록한 필터가 비동기·오류 처리에도 걸려야 하면 `DispatcherType.ASYNC`·`ERROR`를 `REQUEST`와 함께 넣는다.', '## 설계 의도
서블릿 필터는 나머지 필터 체인과 서블릿 전체를 앞뒤로 감싸는 가장 바깥 층이라, 핸들러 정보 없이 모든 요청을 한곳에서 다룬다. 인터셉터는 핸들러가 정해진 뒤에 돌지만 `DispatcherServlet`을 거친 요청만 본다. 두 층을 나눈 덕분에 일마다 필요한 정보와 범위에 맞는 위치를 고를 수 있다.

## 다른 선택지
- **필터 대 인터셉터**: 필터는 뒤로 넘기는 요청·응답 객체를 바꿔 끼울 수 있어, 멀티파트·GZIP 압축처럼 요청·응답 내용 자체를 다루는 일에 맞는다.
- CORS: 스프링 MVC는 컨트롤러 애너테이션으로 세밀한 CORS 설정을 지원하지만, 스프링 시큐리티와 함께 쓸 때 문서는 시큐리티 필터 체인보다 앞에 둔 내장 `CorsFilter`에 기대라고 권한다.
- 끝 슬래시: 스프링 MVC의 끝 슬래시 매칭은 보안상 이유로 6.0에서 deprecated, 7.0에서 제거되었다. 대신 `UrlHandlerFilter`가 필터 층에서 끝 슬래시를 지워, URL 기반 인가 판단과 요청 매핑이 같은 경로를 보게 한다.
- 기반 클래스: `OncePerRequestFilter`는 ASYNC·ERROR 디스패치에 관여할지도 정할 수 있어, 한 요청에 여러 디스패치가 생기는 경우에 고르기 좋다.

## 위험
- 요청을 감싸 바꾸는 `ForwardedHeaderFilter`는 `RequestContextFilter` 같은 다른 필터보다 앞에 둬야 뒤쪽 처리기가 바뀐 요청을 본다. 순서가 어긋나면 뒤쪽이 프록시를 거치기 전 요청 정보를 보지 못한다.
- `ShallowEtagHeaderFilter`는 응답을 매번 끝까지 만들므로 대역폭만 아끼고 CPU는 아끼지 못한다.
- 인터셉터는 컨트롤러 경로 매칭과 어긋날 수 있어 보안 계층으로는 맞지 않다. 문서는 스프링 시큐리티나 서블릿 필터 체인으로 가능한 한 일찍 적용하라고 권한다.
- `@ResponseBody`·`ResponseEntity` 메서드는 `postHandle` 전에 응답이 이미 쓰여 커밋되므로 `postHandle`에서 헤더를 바꿀 수 없다.',
 'import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// 필터: DispatcherServlet 바깥에서 모든 요청을 감싼다
class RequestIdFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        res.setHeader("X-Request-Id", UUID.randomUUID().toString()); // 앞부분
        chain.doFilter(req, res); // 나머지 필터 → DispatcherServlet → 인터셉터 → 컨트롤러
    }
}

// 인터셉터: DispatcherServlet 안에서 컨트롤러 앞뒤에 끼어든다
class RequestTimeInterceptor implements HandlerInterceptor {
    private static final Logger log = LoggerFactory.getLogger(RequestTimeInterceptor.class);

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        req.setAttribute("start", System.currentTimeMillis());
        return true; // false면 컨트롤러를 부르지 않는다
    }

    @Override
    public void postHandle(HttpServletRequest req, HttpServletResponse res, Object handler, ModelAndView mv) {
        log.debug("컨트롤러 정상 종료: {}", handler); // 예외가 나면 불리지 않는다
    }

    @Override
    public void afterCompletion(HttpServletRequest req, HttpServletResponse res, Object handler, Exception ex) {
        long ms = System.currentTimeMillis() - (long) req.getAttribute("start");
        log.info("{} {} {}ms error={}", req.getMethod(), req.getRequestURI(), ms, ex != null); // ex: 처리되지 않은 예외만 (@ExceptionHandler가 처리했으면 null)
    }
}

@Configuration
class WebConfig implements WebMvcConfigurer {
    @Bean
    RequestIdFilter requestIdFilter() { // 부트가 필터 빈을 찾아 등록한다
        return new RequestIdFilter();
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new RequestTimeInterceptor()).addPathPatterns("/api/**");
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/web/webmvc/filters.html'),

-- data/seed/concepts/web/jackson-json.md
('JSON 직렬화 (Jackson)', 'web', 'JUNIOR',
 '스프링 부트는 Jackson 라이브러리로 자바 객체와 JSON을 서로 변환한다. 요청 본문은 객체로(역직렬화), 반환값은 JSON으로(직렬화) 바뀐다.',
 'Jackson은 자바 객체와 JSON 글자 사이를 오가는 통역사예요. 스프링 부트가 이 통역사를 미리 준비해 두기 때문에 우리는 대부분 객체만 다루면 돼요.', '스프링 부트는 Jackson 3을 기본 라이브러리로 쓰고, 클래스패스에 Jackson이 있으면 `JsonMapper` 빈을 자동 구성한다. 직접 만든 `ValueSerializer`·`ValueDeserializer`는 `@JacksonComponent`로 등록한다.', '부트는 JSON 매퍼를 자동 구성해 설정을 속성과 빈 등록으로 줄였지만, Jackson 2에서 3으로 옮겨 가는 동안 두 버전이 함께 있으면 어느 매퍼를 쓸지 영역마다 직접 정해야 한다.',
 '## 핵심
- JSON 필드 이름은 보통 getter(record는 접근자) 이름을 따른다.
- Jackson 애너테이션(`@JsonProperty`, `@JsonIgnore` 등)으로 이름과 포함 여부를 조정한다.

## 주의
- 엔티티를 그대로 반환하면 원치 않는 필드(비밀번호 해시 등)까지 나갈 수 있으니 응답 DTO를 쓴다.
- 서로를 참조하는 객체는 무한 재귀로 직렬화가 실패할 수 있으니 DTO로 끊는 편이 좋다.',
 '외국인 친구와 이야기할 때 통역사가 있으면 나는 내 말로 말하고, 통역사가 알아서 바꿔 전해 주죠. 서버에서도 비슷한 일이 일어나요. 자바 코드는 객체로 생각하고, 브라우저와는 JSON이라는 글자 형식으로 대화해요. Jackson이 그 사이의 통역사예요.

스프링 부트는 Jackson을 기본 통역사로 골라 두고 기본 설정까지 해 둬요. 그래서 처음에는 Jackson 설정 코드를 따로 쓰지 않아도 되고, 날짜 모양처럼 특별히 바꾸고 싶은 것이 생길 때만 손대면 돼요.

## 용어
- 직렬화: 객체를 JSON 같은 글자로 바꾸는 일이에요.
- 역직렬화: 반대로 JSON 글자를 객체로 되돌리는 일이에요.
- 자동 구성: 라이브러리가 프로젝트에 들어 있으면 스프링 부트가 알아서 기본 설정을 해 주는 것이에요.
- 빈(Bean): 스프링이 만들어 관리하는 객체예요.

## 언제 보게 되나
AI가 쓴 코드에 `JsonMapper`를 주입받는 줄이 있거나, `@JacksonComponent`가 붙은 직렬화 클래스가 있을 때 만나요. 응답 JSON 모양이 예상과 다를 때도 Jackson 쪽을 살펴보게 돼요.', '## 핵심
- Jackson 3이 기본이며 `spring-boot-starter-json`에 들어 있다. 클래스패스에 있으면 `JsonMapper` 빈이 자동 구성되고, 설정 속성으로 동작을 조정할 수 있다.
- Jackson 3의 패키지는 `tools.jackson.*`이다 (예: `tools.jackson.databind.ValueSerializer`).
- 특정 타입의 JSON 모양을 직접 정하려면 `ValueSerializer`·`ValueDeserializer`를 구현한다.

## 등록 순서
1. 직렬화기 클래스(또는 직렬화기를 내부 클래스로 가진 클래스)에 `@JacksonComponent`를 붙인다.
2. `@JacksonComponent`는 `@Component`를 메타 애너테이션으로 가지므로 컴포넌트 스캔으로 빈이 된다.
3. 애플리케이션 컨텍스트의 모든 `@JacksonComponent` 빈이 Jackson에 자동 등록된다.

보통 Jackson 모듈을 만들어 등록하던 일을 빈 하나로 줄인 것이다. 그래서 컴포넌트 스캔 범위 밖에 두면 2단계에서 빠져 등록되지 않는다.

## 주의
- 수정할 수 없는 클래스에는 `@JacksonMixin` 클래스로 애너테이션을 덧붙인다. 부트가 애플리케이션 패키지를 스캔해 `JacksonMixinModule`로 등록한다.
- 객체 하나를 쓰는 직렬화기는 `ObjectValueSerializer`의 `serializeObject`를 쓰면 객체 시작·끝 쓰기를 직접 하지 않아도 된다. 역직렬화 쪽에는 `nullSafeValue`가 있다.
- 검색으로 찾은 예제가 `ObjectMapper` 같은 Jackson 2용 이름을 쓰면 버전부터 확인한다.', '부트의 JSON 지원은 "라이브러리를 클래스패스에 두면 매퍼 빈이 생기고, 조정은 속성과 빈으로 한다"는 자동 구성 원칙을 따른다. 매퍼를 직접 만들지 않으니 설정이 한곳에 모이지만, 기본값이 어디서 오는지는 코드에 드러나지 않는다.

### 다른 선택지
- Jackson 3: 기본이자 권장 라이브러리다.
- Jackson 2: `spring-boot-jackson2` 모듈이 `ObjectMapper` 빈과 `spring.jackson2.*` 속성, `Jackson2ObjectMapperBuilderCustomizer`를 준다. 이후 4.x 릴리스에서 제거될 예정이라 이전용으로만 쓴다.
- Gson, JSON-B(Eclipse Yasson 권장), Kotlin Serialization도 자동 구성된다.

### 커스터마이즈 방식 고르기
- 설정 속성: 전역 동작만 바꿀 때.
- `@JacksonComponent` 직렬화기: 특정 타입의 JSON 모양을 코드로 정할 때.
- `@JacksonMixin`: 고칠 수 없는 클래스에 애너테이션을 덧입힐 때.

### 위험
Jackson 2와 3이 함께 있으면 Jackson 2를 우선할지를 영역마다 따로 정한다. 스프링 MVC는 `spring.http.converters.preferred-json-mapper`, WebFlux는 `spring.http.codecs.preferred-json-mapper`이고 웹소켓 메시징·RSocket·GraphQL에도 각자 속성이 있다. 한쪽만 `jackson2`로 바꾸면 일부 경로만 다른 매퍼를 쓰게 되니 이전 기간에는 목록을 함께 점검한다.',
 'public record UserResponse(
        long id,
        String nickname,
        @JsonProperty("joinedAt") LocalDateTime createdAt) { }

// 응답: {"id":1,"nickname":"vibecoder","joinedAt":"2026-11-18T10:00:00"}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-boot/reference/features/json.html'),

-- data/seed/concepts/web/mock-mvc.md
('MockMvc로 컨트롤러 테스트 (@WebMvcTest)', 'web', 'JUNIOR',
 '`@WebMvcTest`는 스프링 MVC 인프라와 컨트롤러 쪽 빈만 올리는 웹 계층 슬라이스 테스트다. 자동 구성된 `MockMvc`로 서버를 띄우지 않고 요청을 보내 상태 코드와 JSON 본문을 확인한다.',
 'MockMvc 테스트는 식당 주방에 손님 없이 주문서만 넣어 보고, 카운터 직원(컨트롤러)이 주문을 제대로 받아 응답하는지 확인하는 연습이에요. 진짜 서버를 켜지 않아서 빨라요.', '`@WebMvcTest(XxxController.class)`로 웹 계층만 올리고, 주입받은 `MockMvc`로 `perform(get(...))` 요청을 보낸 뒤 `andExpect(status().isOk())`, `jsonPath(...)`로 응답을 검증한다. 서비스 의존성은 `@MockitoBean`으로 채운다.', '`@WebMvcTest`는 스캔할 빈을 웹 계층으로 제한해 컨트롤러 검증을 빠르게 하는 대신, 서비스·저장소와 서블릿 컨테이너 수준 동작은 범위 밖에 둔다. 그 틈은 `@SpringBootTest` 테스트로 메운다.',
 '## 핵심
- `@WebMvcTest`는 `@Controller`·`@ControllerAdvice`·`Filter`·`HandlerInterceptor`·`WebMvcConfigurer`·`Converter` 같은 웹 계층 빈만 스캔한다.
- 일반 `@Component`와 `@ConfigurationProperties` 빈은 스캔되지 않는다. 컨트롤러가 쓰는 서비스는 `@MockitoBean`으로 넣는다.
- `@WebMvcTest`는 `MockMvc`를 자동 구성하고, AssertJ가 있으면 `MockMvcTester`도 구성한다.
- 전체 컨텍스트로 시험하려면 `@SpringBootTest`에 `@AutoConfigureMockMvc`를 붙여 같은 `MockMvc`를 받는다.

## 주의
- 목 처리는 스프링 MVC 계층에서 일어나므로, 더 아래 서블릿 컨테이너 동작에 기대는 코드는 MockMvc로 바로 시험할 수 없다.
- 스프링 시큐리티가 클래스패스에 있으면 `@WebMvcTest`도 보안 설정 빈을 스캔한다. 보안을 통째로 끄기보다 스프링 시큐리티의 테스트 지원을 쓰기를 권한다.
- `@ConfigurationProperties` 빈이 필요하면 `@EnableConfigurationProperties`로 포함한다.',
 '새 직원이 들어오면 실제 손님을 받기 전에 가짜 주문서로 연습시키죠. 주문서를 받아 주방에 전하고, 손님에게 무엇을 돌려주는지만 봐요. 주방 안(서비스·DB)은 이 연습에서 관심 밖이라, 정해진 음식이 나온다고 미리 약속해 둬요.

`@WebMvcTest`가 이 연습장이에요. 컨트롤러처럼 요청을 받는 쪽 부품만 준비하고, `MockMvc`라는 도구로 가짜 HTTP 요청을 보내요. 그리고 응답 상태가 200인지, JSON에 원하는 값이 들어 있는지 확인해요.

## 용어
- 컨트롤러: HTTP 요청을 받아 응답을 돌려주는 클래스예요.
- 슬라이스 테스트: 앱 전체가 아니라 웹 계층 같은 한 층만 잘라 띄우는 테스트예요.
- MockMvc: 진짜 서버 없이 컨트롤러에 요청을 보내 보는 도구예요.
- 상태 코드: 200(성공), 404(없음)처럼 응답 결과를 숫자로 알려 주는 값이에요.
- `@MockitoBean`: 진짜 서비스 대신 대답이 정해진 가짜를 끼워 넣는 표시예요.

## 언제 보게 되나요
컨트롤러를 만든 뒤 테스트를 부탁하면 `@WebMvcTest`와 `mockMvc.perform(...)`, `andExpect(...)`가 이어진 코드가 나와요. 어떤 부품이 가짜인지부터 확인하면 테스트가 무엇을 보장하는지 알 수 있어요.', '## 핵심
- `@WebMvcTest(TagController.class)`처럼 컨트롤러 하나로 범위를 좁히고, 필요한 협력 빈은 `@MockitoBean`으로 채우는 것이 보통의 모양이다.
- `mockMvc.perform(get("/api/tags/1"))`로 요청을 보내고 `.andExpect(status().isOk())`, `.andExpect(jsonPath("$.name").value("spring"))`로 결과를 단언한다.
- `MockMvc`와 `MockMvcTester`는 내부에서 같은 `MockMvc` 인스턴스를 쓰므로 한쪽 설정이 둘 다에 적용된다.
- 서블릿 필터 적용 여부처럼 자동 구성 요소를 바꾸려면 `@AutoConfigureMockMvc`의 속성을 쓴다.

## 순서
1. `@WebMvcTest`가 MVC 인프라와 웹 계층 빈만으로 컨텍스트를 만든다.
2. `@MockitoBean` 필드가 서비스 자리에 가짜를 넣는다.
3. `given(...).willReturn(...)`으로 가짜의 대답을 정한다.
4. `perform`으로 요청을 보내고 `andExpect`로 상태·본문을 확인한다.

`@Service` 같은 일반 `@Component`는 스캔되지 않으므로, 2단계에서 가짜를 넣지 않으면 컨트롤러가 의존하는 빈을 찾지 못한다. 대답을 정하는 3단계가 요청보다 앞서야 컨트롤러가 그 값을 받는다.

## 주의
- 시큐리티가 클래스패스에 있으면 보안 설정이 함께 올라와 인증 없는 요청이 거부될 수 있다. `@WithMockUser` 같은 시큐리티 테스트 지원으로 사용자를 넣어 시험하기를 권한다.
- MockMvc는 서블릿 컨테이너를 띄우지 않으므로 컨테이너 수준 동작 확인은 실제 서버로 띄운 테스트에 맡긴다.', '## 설계 의도
`@WebMvcTest`는 스캔 대상을 웹 계층 빈 목록으로 제한해, 컨트롤러 시험에 필요 없는 빈을 띄우지 않는다. 목 처리를 MVC 계층에서 하므로 서버를 띄우는 테스트보다 보통 빠르다. 대가는 서블릿 컨테이너 수준 동작을 직접 시험할 수 없다는 점이다.

## 다른 선택지
- 전체 `ApplicationContext`가 필요하면 `@SpringBootTest`(기본 `MOCK` 환경)에 `@AutoConfigureMockMvc`를 더한다. 같은 목 웹 환경에서 실제 서비스까지 함께 돈다.
- 단언 스타일은 Hamcrest 기반 `MockMvc`, AssertJ 기반 `MockMvcTester`, MockMvc를 서버로 끼운 `RestTestClient`·`WebTestClient` 중에서 고른다.
- `@AutoConfigureRestDocs`를 함께 붙이면 같은 테스트에서 API 문서 조각을 만든다.

## 위험
- 컨트롤러 테스트가 통과해도 가짜로 바꾼 서비스의 실제 동작은 검증되지 않는다. 핵심 흐름은 `@SpringBootTest` 테스트로 한 번 더 묶어 두기를 권한다.
- 보안 설정을 끄고 시험하면 운영의 접근 규칙이 테스트에서 빠진다. 스프링 시큐리티의 테스트 지원으로 보안을 켠 채 시험하는 편이 낫다.',
 'import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.stereotype.Service;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

record TagResponse(long id, String name) {}

@Service
class TagService {
    TagResponse find(long id) { throw new UnsupportedOperationException("실제로는 DB 조회"); }
}

@RestController
class TagController {
    private final TagService tagService;

    TagController(TagService tagService) { this.tagService = tagService; }

    @GetMapping("/api/tags/{id}")
    TagResponse get(@PathVariable long id) { return tagService.find(id); }
}

// TagController와 MVC 인프라만 올린다. @Service는 스캔되지 않으므로 가짜로 채운다
@WebMvcTest(TagController.class)
class TagControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean TagService tagService;

    @Test
    @WithMockUser // 시큐리티가 있으면 보안 설정도 올라오므로 로그인 사용자를 넣는다
    void 태그를_조회한다() throws Exception {
        given(tagService.find(1L)).willReturn(new TagResponse(1L, "spring"));

        mockMvc.perform(get("/api/tags/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("spring"));
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html'),

-- data/seed/concepts/web/multipart-upload.md
('파일 업로드 (MultipartFile)', 'web', 'JUNIOR',
 '브라우저가 multipart/form-data로 보낸 파일은 스프링에서 MultipartFile로 받는다. 크기·형식 검증과 저장 경로 처리가 보안의 핵심이다.',
 '파일 업로드는 글자 칸과 첨부 파일을 한 봉투에 칸칸이 나눠 담아 보내는 것과 같아요. 스프링은 그 봉투를 열어 파일 칸을 `MultipartFile`이라는 모양으로 건네줘요.', '`MultipartResolver`가 켜져 있으면 `multipart/form-data` POST 요청이 파싱되어 일반 요청 파라미터처럼 쓰인다. 파일은 `@RequestParam("file") MultipartFile`로, JSON 부분은 `@RequestPart`로 받는다.', '멀티파트를 일반 요청 파라미터·데이터 바인딩 모델에 그대로 얹어 받는 방법을 통일했지만, 그만큼 파라미터 선언 방식에 따라 변환 경로와 검증 예외가 달라진다.',
 '## 핵심
- 컨트롤러 파라미터 `@RequestParam("file") MultipartFile file` 또는 `@RequestPart`로 받는다. 파일과 JSON을 함께 받을 때는 `@RequestPart`를 쓴다.
- 크기 제한: `spring.servlet.multipart.max-file-size`, `max-request-size`. 넘으면 `MaxUploadSizeExceededException`이 난다.
- `file.getOriginalFilename()`, `getContentType()`, `getSize()`, `transferTo(경로)`.

## 주의 (보안)
- **원래 파일 이름을 그대로 저장 경로에 쓰지 않는다.** `../../`가 들어 있으면 의도하지 않은 위치에 써진다(경로 조작). 저장 이름은 UUID로 만든다.
- 파일 이름은 클라이언트가 보낸 값이라 그대로 믿지 않고, `Content-Type`도 마찬가지로 본다. 허용 목록(jpg·png·webp)과 파일 앞부분의 매직 바이트를 함께 확인하기를 권한다.
- ZIP을 풀 때는 엔트리 경로가 대상 폴더 밖으로 나가는지 검사하는 편이 안전하다(Zip Slip).
- 업로드 폴더는 실행 권한이 없는 곳에 두고, 웹 루트에 바로 노출하지 않기를 권한다.',
 '이사할 때 상자 하나에 칸막이를 넣고 "옷", "책", "서류"라고 이름표를 붙여 담는다고 생각해 보세요. 받는 사람은 이름표를 보고 칸마다 꺼내면 돼요. 파일 업로드 요청도 이렇게 생겼어요. 이름 같은 글자 칸과 이미지 같은 파일 칸이 이름표(파라미터 이름)를 달고 한 요청에 담겨 와요.

스프링은 이 상자를 대신 열어서, 글자 칸은 평범한 값으로, 파일 칸은 `MultipartFile`로 건네줘요. 우리는 이름표만 맞춰 받으면 돼요.

## 용어
- multipart/form-data: 여러 칸(파트)을 한 요청에 담는 형식이에요. 파일을 보낼 때 써요.
- 파트(part): 그 요청 안의 칸 하나예요. 글자일 수도, 파일일 수도, JSON일 수도 있어요.
- MultipartFile: 스프링이 파일 칸을 건네줄 때 쓰는 모양이에요. 비었는지 확인하고 내용을 꺼낼 수 있어요.

## 언제 보게 되나
프로필 사진이나 첨부 파일 기능을 만들 때 만나요. AI가 쓴 업로드 코드는 파일을 받는 부분은 잘 쓰지만, 크기 제한이나 저장할 이름 정하기를 빠뜨리는 경우가 있으니 그 부분을 꼭 같이 보세요.', '## 핵심
- `@RequestParam("name") String name`과 `@RequestParam("file") MultipartFile file`을 나란히 받을 수 있다. `file.isEmpty()`로 비었는지 보고 `getBytes()`로 내용을 꺼낸다.
- 같은 이름으로 여러 파일이 오면 `List<MultipartFile>`로 선언한다. 이름 없이 `Map<String, MultipartFile>`·`MultiValueMap`으로 선언하면 파라미터 이름별로 채워진다.
- 폼 객체에 `MultipartFile` 필드를 두고 데이터 바인딩으로 받을 수도 있다.

## 순서
1. `MultipartResolver`가 `multipart/form-data` 요청 본문을 파싱한다.
2. 파트들이 일반 요청 파라미터처럼 노출된다.
3. 컨트롤러 파라미터 선언에 따라 `MultipartFile`·문자열·폼 객체로 넘어온다. `@RequestPart`는 `HttpMessageConverter`로 변환해 넘긴다.

파싱이 먼저 끝나야 각 파트를 파라미터 이름으로 찾을 수 있어서 이 순서다.

## 주의
- JSON 파트를 `@RequestParam`으로 받으면 그냥 문자열이다. 객체로 받으려면 `@RequestPart("meta-data") MetaData`처럼 쓴다 (`@RequestBody`와 비슷하게 역직렬화된다).
- `@RequestPart`에 `@Valid`를 붙이면 Bean Validation이 돌고, 실패하면 기본적으로 `MethodArgumentNotValidException`이 나서 400이 된다. `Errors`·`BindingResult` 파라미터를 함께 두면 컨트롤러 안에서 처리할 수 있다.', '스프링 MVC는 멀티파트를 별도 API로 만들지 않고 일반 요청 파라미터와 데이터 바인딩 모델에 얹었다. 덕분에 폼 필드와 파일을 같은 방식으로 받지만, 선언을 어떻게 하느냐에 따라 변환 경로가 달라진다.

### 다른 선택지
- `@RequestParam` + `MultipartFile`: 브라우저 폼 업로드에 가장 단순하다.
- `@RequestPart`: 브라우저가 아닌 클라이언트가 `multipart/mixed`로 JSON과 파일을 함께 보내는 REST 시나리오에 맞는다. JSON 파트가 메시지 컨버터를 거쳐 객체가 된다.
- 폼 객체 바인딩: 필드가 많을 때 파라미터 목록을 줄인다.
- `jakarta.servlet.http.Part`: 서블릿 멀티파트 파싱을 쓸 때 스프링 타입 대신 서블릿 표준 타입으로 받는다.

### 위험
- 검증 예외의 종류가 파라미터 구성에 따라 바뀐다. `@Valid @RequestPart`만 있으면 `MethodArgumentNotValidException`이지만, 다른 파라미터에 `@Constraint` 애너테이션이 있어 메서드 검증이 적용되면 `HandlerMethodValidationException`이 난다. 전역 예외 처리기에서 둘 다 400 응답으로 바꾸는지 확인한다.
- 파일 이름·크기·형식은 클라이언트가 정하는 값이다. 저장 이름은 서버가 새로 만들고, 크기 제한은 설정으로 두는 편이 안전하다.',
 '@PostMapping(value = "/api/challenges/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
public ImageResponse upload(@PathVariable long id, @RequestParam("file") MultipartFile file)
        throws IOException {
    if (file.isEmpty() || file.getSize() > 2 * 1024 * 1024) {
        throw new BusinessException(ErrorCode.INVALID_FILE);
    }
    String ext = imageValidator.verifiedExtension(file);   // 확장자 + MIME + 매직 바이트
    String savedName = UUID.randomUUID() + "." + ext;      // 원래 이름은 쓰지 않는다
    Path target = uploadDir.resolve(savedName).normalize();
    if (!target.startsWith(uploadDir)) {
        throw new BusinessException(ErrorCode.INVALID_FILE);
    }
    file.transferTo(target);
    return new ImageResponse("/uploads/" + savedName);
}

# application.yml
spring:
  servlet:
    multipart:
      max-file-size: 2MB
      max-request-size: 3MB',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/multipart-forms.html'),

-- data/seed/concepts/web/problem-detail.md
('ProblemDetail 오류 응답 (RFC 9457)', 'web', 'JUNIOR',
 '`ProblemDetail`은 오류 응답 본문을 RFC 9457 표준 모양(type·title·status·detail 등)으로 담는 스프링 객체다. `@ExceptionHandler`에서 돌려주면 그 status가 HTTP 상태가 되고, 팀마다 제각각인 오류 형식을 표준으로 맞출 수 있다.',
 '`ProblemDetail`은 오류가 났을 때 쓰는 정해진 양식의 사고 신고서 같아요. 어떤 종류인지, 제목, 상태 번호, 자세한 설명 칸이 정해져 있어서 받는 쪽이 늘 같은 방식으로 읽을 수 있어요.', '`ProblemDetail.forStatusAndDetail(status, detail)`로 만든 객체를 `@ExceptionHandler`에서 돌려주면 `application/problem+json` 본문의 RFC 9457 응답이 된다. 직접 만든 예외는 `ErrorResponseException`을 상속해 응답 모양을 예외가 들게 할 수 있다.', '오류 본문을 표준 형식에 맞춰 클라이언트가 형식 하나로 해석하게 하고, 예외가 응답 모양을 스스로 들게 해 처리기를 단순하게 했다. 대신 자체 오류 코드 같은 필드는 비표준 속성으로 얹어야 하고, 기본 메시지가 내부 정보를 드러내지 않게 다듬는 일이 남는다.',
 '## 핵심
- `ProblemDetail`은 RFC 9457 표준 필드와 비표준 필드를 함께 담는 단순한 그릇이다.
- `ErrorResponse`는 HTTP 상태·헤더·RFC 9457 본문을 드러내는 계약이고, 스프링 MVC 예외는 모두 이것을 구현한다. `ErrorResponseException`은 그 기본 구현이라 직접 만든 예외의 부모로 쓰기 좋다.
- `@ExceptionHandler`나 `@RequestMapping` 메서드에서 `ProblemDetail`·`ErrorResponse`를 돌려주면 RFC 9457 응답이 되고, `ProblemDetail`의 status가 HTTP 상태를 정한다.
- `ResponseEntityExceptionHandler`를 상속한 `@ControllerAdvice`를 두면 스프링 MVC 기본 예외와 `ErrorResponseException`이 모두 이 형식으로 바뀐다.

## 주의
- 비표준 필드는 `properties` 맵에 넣는다. Jackson을 쓰면 이 맵이 JSON 최상위 속성으로 펼쳐진다.
- 스프링 MVC 예외의 기본 상세 문구가 구현 내부를 드러내지 않도록 메시지를 바꿔 두는 편이 좋다.
- 스프링 부트에서 `spring.mvc.problemdetails.enabled`를 켜면 부트가 `ResponseEntityExceptionHandler`를 자동 구성한다. 특정 기본 예외를 직접 처리하려면 순서 0인 부트 핸들러보다 앞서게 별도 `@ControllerAdvice`의 순서를 정한다.',
 '회사에서 사고가 나면 정해진 신고서 양식을 써요. "사고 종류, 제목, 처리 결과 번호, 자세한 내용" 칸이 정해져 있어서, 누가 써도 담당자가 같은 방식으로 읽죠. 서버의 오류 응답도 이런 양식이 있으면 프론트엔드가 오류를 한 가지 방법으로 처리할 수 있어요.

RFC 9457이 그 양식의 표준이고, 스프링에서는 `ProblemDetail` 객체가 그 신고서예요. 오류 처리 메서드가 이 객체를 돌려주면 스프링이 표준 모양의 JSON으로 바꿔 보내요. 표준 칸 말고 우리 팀만의 오류 코드도 덧붙일 수 있어요.

## 용어
- RFC 9457: HTTP API의 오류 응답 본문 모양을 정한 표준 문서예요.
- type: 오류 종류를 가리키는 URI예요.
- title: 오류 종류를 짧게 설명한 제목이에요.
- status: 404·409 같은 HTTP 상태 코드예요.
- detail: 이번 오류에 대한 자세한 설명이에요.
- `@ExceptionHandler`: 예외가 나면 대신 응답을 만드는 메서드에 붙이는 표시예요.
- `@RestControllerAdvice`: 컨트롤러에서 난 예외를 한곳에서 대신 처리하는 클래스에 붙이는 표시예요.

## 언제 보게 되나요
오류 응답이 `{"type": ..., "title": ..., "status": 404, "detail": ...}` 모양이면 `ProblemDetail`일 수 있어요. 그 응답을 만드는 `@RestControllerAdvice` 클래스를 찾아보면 오류 문구를 어디서 정하는지 알 수 있어요.', '## 핵심
- `@ExceptionHandler` 메서드가 `ProblemDetail`을 돌려주면 그 status가 HTTP 상태가 된다.
- Jackson JSON·XML 코덱은 `ProblemDetail`에 `application/problem+json`·`application/problem+xml`을 생성 미디어 타입으로 써서 콘텐츠 협상에서 우선되게 한다.
- 비표준 필드는 `properties` 맵에 넣거나(`setProperty("code", ...)`), `ProblemDetail`을 상속해 전용 속성을 둔다. 상속할 때는 복사 생성자로 기존 객체에서 만든다.
- 직접 만든 예외가 `ErrorResponseException`을 상속하면, `ResponseEntityExceptionHandler`를 상속한 advice가 따로 핸들러 없이 그 예외를 RFC 9457 본문으로 바꾼다.

## 순서
1. 컨트롤러에서 예외가 던져진다.
2. `ResponseEntityExceptionHandler`의 `@ExceptionHandler` 메서드가 `ErrorResponse` 예외(스프링 기본 웹 예외 포함)를 받는다.
3. `MessageSource`로 type·title·detail 메시지 코드를 풀어 `ProblemDetail` 필드를 고친다.
4. status로 HTTP 상태를 정하고 본문을 쓴다.

메시지 코드를 3단계에서 푸는 덕분에 예외 클래스를 고치지 않고 메시지 파일만으로 문구를 바꾸고 다국어로 낼 수 있다.

## 주의
- 메시지 코드 기본 규칙은 title은 `problemDetail.title.`, type은 `problemDetail.type.` 뒤에 예외의 전체 클래스 이름을, detail은 `problemDetail.` 뒤에 클래스 이름(필요하면 접미사)을 붙인다.
- 7.1부터는 `instance` 필드를 요청 경로로 채우지 않는다 (그 이전 버전에서는 요청 경로가 들어가 예제 응답과 다를 수 있다). 문제 발생 하나를 가리키는 식별자로 쓰라는 명세의 뜻에 맞춘 변경이다.', '## 설계 의도
예외가 `ErrorResponse`를 구현해 자신이 어떤 HTTP 응답이 되는지 스스로 드러내게 하고, `ResponseEntityExceptionHandler`가 이를 한곳에서 표준 본문으로 렌더링한다. 형식을 표준에 맞춘 대신 팀 고유 정보는 비표준 속성으로 얹는다.

## 다른 선택지
- 모든 RFC 9457 응답에 공통 처리를 하려면 `WebMvcConfigurer`로 `ErrorResponse` 인터셉터를 등록한다.
- 클라이언트 쪽에서는 `RestClientResponseException`·`WebClientResponseException`의 `getResponseBodyAs`로 본문을 `ProblemDetail`이나 그 하위 클래스로 읽는다.

## 위험
- 부트의 자동 구성 핸들러는 순서 0이라, 같은 예외를 맡는 내 advice의 순서를 정하지 않으면 내 처리가 적용되지 않을 수 있다.',
 'import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

// 예외가 자신의 HTTP 응답 모양(상태·본문)을 직접 들고 있다
class CardNotFoundException extends ErrorResponseException {
    CardNotFoundException(long id) {
        super(HttpStatus.NOT_FOUND, problem(id), null);
    }

    private static ProblemDetail problem(long id) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "카드 " + id + "번이 없습니다");
        pd.setType(URI.create("https://vibenote.example/problems/card-not-found"));
        pd.setTitle("카드를 찾을 수 없음");
        pd.setProperty("code", "CARD_404"); // 비표준 필드 → JSON 최상위 속성
        return pd;
    }
}

// 스프링 MVC 기본 예외와 ErrorResponseException(위 예외 포함)을 RFC 9457 본문으로 바꾼다
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    // 직접 만든 핸들러도 ProblemDetail을 돌려주면 같은 형식이 된다
    @ExceptionHandler(IllegalStateException.class)
    ProblemDetail handleState(IllegalStateException ex) {
        ProblemDetail pd = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        pd.setTitle("요청을 지금 처리할 수 없음");
        pd.setDetail("잠시 후 다시 시도해 주세요"); // 내부 메시지(ex.getMessage())는 내보내지 않는다
        return pd;
    }
}

HTTP/1.1 404 Not Found
Content-Type: application/problem+json

{"type":"https://vibenote.example/problems/card-not-found","title":"카드를 찾을 수 없음","status":404,"detail":"카드 4번이 없습니다","code":"CARD_404"}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-rest-exceptions.html'),

-- data/seed/concepts/web/request-binding.md
('요청 파라미터 바인딩 (@PathVariable·@RequestParam·@RequestBody)', 'web', 'BEGINNER',
 '컨트롤러 메서드 파라미터에 어노테이션을 붙여 URL 경로, 쿼리 문자열, 요청 본문(JSON)의 값을 자바 객체로 받는다.',
 '요청 바인딩은 주문서의 여러 칸(주소, 옵션, 요청 사항)에서 필요한 값을 꺼내 메서드 매개변수 자리에 하나씩 넣어 주는 일이에요. 우리는 어느 칸에서 꺼낼지만 표시하면 돼요.', '컨트롤러 메서드 파라미터에 `@PathVariable`(URI 변수), `@RequestParam`(요청 파라미터), `@RequestBody`(본문)를 붙이면 스프링이 값을 꺼내 선언한 타입으로 변환해 넣어 준다.', '파라미터 선언만으로 요청의 어느 부분을 어떻게 변환할지 정하게 해 서블릿 API 의존을 줄였지만, 애너테이션을 생략했을 때의 기본 규칙이 의도와 다르게 작동할 수 있다.',
 '## 핵심
- `@PathVariable`: `/users/{id}`의 `id`처럼 경로의 일부.
- `@RequestParam`: `?page=2&keyword=spring` 같은 쿼리 문자열. `required = false`, `defaultValue`로 선택값을 지정한다.
- `@RequestBody`: 요청 본문 JSON을 객체(주로 record DTO)로 변환한다.

## 주의
- 식별자는 경로, 검색·필터·정렬 조건은 쿼리, 생성·수정 데이터는 본문에 두는 것이 일반적이다.
- 본문 JSON 형식이 틀리면 400 응답이 난다. 전역 예외 처리에서 일관된 에러 형식으로 바꿔 준다.',
 '식당 주문서를 떠올려 보세요. 테이블 번호, 메뉴, 요청 사항이 서로 다른 칸에 적혀 있고, 주방은 칸을 보고 필요한 값을 꺼내 쓰죠. 서버에 오는 요청도 여러 칸으로 되어 있어요. 주소(URL) 안의 값, 주소 뒤 `?` 다음에 붙는 값, 요청 본문에 담긴 JSON이 따로따로 와요.

스프링에서는 컨트롤러 메서드의 매개변수 앞에 "이 값은 어느 칸에서 꺼내라"는 표시를 붙여요. 그러면 스프링이 값을 꺼내 숫자나 객체처럼 원하는 모양으로 바꿔 넣어 줘요. 직접 문자열을 잘라 내고 숫자로 바꾸는 코드를 쓰지 않아도 돼요.

## 용어
- 바인딩: 요청에 담긴 값을 메서드 매개변수에 연결해 넣는 일이에요.
- `@PathVariable`: 주소 안의 `{id}` 같은 자리에서 값을 꺼내요.
- `@RequestParam`: `?page=2` 같은 요청 파라미터에서 값을 꺼내요.
- `@RequestBody`: 요청 본문(보통 JSON)을 객체로 바꿔요.

## 언제 보게 되나
AI가 만든 컨트롤러의 메서드 선언부를 보면 매개변수 앞에 이 애너테이션들이 붙어 있어요. 그 한 줄만 읽어도 이 API가 어떤 입력을 어디서 받는지 알 수 있어요.', '## 핵심
- `@PathVariable`은 URI 템플릿 변수, `@RequestParam`은 서블릿 요청 파라미터(멀티파트 파일 포함), `@RequestHeader`는 헤더, `@CookieValue`는 쿠키 값을 꺼낸다. 값은 선언한 타입으로 변환된다.
- `@RequestBody`는 본문을 `HttpMessageConverter`로 선언한 타입으로 변환한다. 헤더까지 함께 필요하면 `HttpEntity<B>`로 받는다.
- `required` 속성이 있는 애너테이션과 `java.util.Optional`을 함께 쓰면 `required=false`와 같다.

## 순서 (애너테이션이 없을 때)
1. 지원 목록에 있는 타입(`HttpServletRequest`, `Principal`, `Locale` 등)이면 그것으로 해석한다.
2. 아니고 단순 타입(`BeanUtils#isSimpleProperty` 기준)이면 `@RequestParam`으로 해석한다.
3. 그 밖의 타입은 `@ModelAttribute`로 해석되어 데이터 바인딩과 검증이 적용된다.

그래서 DTO 파라미터에서 `@RequestBody`를 빠뜨리면 JSON 본문을 읽지 않고 `@ModelAttribute`로 바인딩된다. "값이 다 null로 들어온다"면 이것부터 확인한다.

## 주의
- 검증 오류를 직접 받으려면 `Errors`나 `BindingResult`를 검증 대상 파라미터 바로 뒤에 선언해야 한다.
- `HttpSession` 파라미터는 세션이 반드시 있게 만든다. 세션 접근은 스레드 안전하지 않다.
- 리액티브 타입은 메서드 인자로 지원되지 않는다.', '스프링 MVC는 컨트롤러를 서블릿 API에서 떼어 내고, 파라미터 선언이 곧 요청 해석 규칙이 되게 했다. 시그니처만 봐도 입력이 드러나고 테스트가 쉬워지는 대신, 해석 규칙이 애너테이션·타입·기본 규칙에 나뉘어 있어 생략이 많을수록 동작을 추론하기 어렵다.

### 다른 선택지
- 저수준 접근: `HttpServletRequest`, `InputStream`·`Reader`(원본 본문), `WebRequest`(서블릿 API를 직접 쓰지 않는 일반 접근). 변환 규칙을 직접 다뤄야 할 때만 쓴다.
- `@RequestBody`와 `HttpEntity<B>`: 본문만 필요하면 전자, 헤더도 함께 보려면 후자.
- `@ModelAttribute`: 폼·쿼리 파라미터 여러 개를 객체 하나로 묶는다.

### 위험
- `HttpSession`을 받으면 세션이 강제로 생긴다. 같은 세션에 동시 요청이 허용된다면 `RequestMappingHandlerAdapter`의 `synchronizeOnSession`을 켜는 것을 검토한다.
- `Principal` 파라미터는 `@AuthenticationPrincipal`이 붙으면 스프링 시큐리티 리졸버가 `Authentication#getPrincipal`로 풀고, 없으면 `HttpServletRequest#getUserPrincipal`로 `Authentication` 자체가 들어온다. 같은 자리처럼 보여도 들어오는 객체가 다르다.
- 공개 API는 애너테이션 생략 규칙에 기대지 말고 명시하는 편이 안전하다.',
 '@GetMapping("/api/concepts")
public PageResponse<ConceptResponse> search(
        @RequestParam(required = false) String keyword,
        @RequestParam(defaultValue = "1") int page) { ... }

@PatchMapping("/api/posts/{id}")
public PostResponse update(@PathVariable long id, @RequestBody PostUpdateRequest req) { ... }',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/arguments.html'),

-- data/seed/concepts/web/response-entity.md
('ResponseEntity와 HTTP 상태 코드', 'web', 'BEGINNER',
 '`ResponseEntity`는 `HttpEntity`(헤더·본문)에 HTTP 상태 코드를 더한 클래스로, `@Controller` 메서드의 반환값으로 쓰면 상태·헤더·본문을 직접 정할 수 있다. `RestTemplate`의 `getForEntity()`도 이 타입을 돌려준다.',
 'ResponseEntity는 답장 택배를 통째로 꾸미는 도구예요. 상자 안 물건(본문)뿐 아니라 상자 겉의 송장과 스티커(상태 코드, 헤더)까지 직접 정해서 보낼 수 있어요.', '`ResponseEntity.created(location).header(...).body(...)`처럼 정적 빌더로 상태·헤더·본문을 정해 `@Controller` 메서드에서 반환한다. 생성자 `new ResponseEntity<>(body, headers, HttpStatus.CREATED)`로도 같은 응답을 만든다.', '상태마다 정적 빌더를 두고 본문을 받는 `BodyBuilder`와 헤더만 받는 `HeadersBuilder`를 나눠 응답 모양을 타입에 드러냈지만, 같은 응답을 생성자·빌더·`ok(body)`로 각각 만들 수 있어 프로젝트 안에서 방식을 정해 두는 편이 좋다.',
 '## 핵심
- 정적 빌더로 상태를 고른다: `ok()`(OK), `created(URI)`(CREATED와 `Location` 헤더), `accepted()`(ACCEPTED), `noContent()`(NO_CONTENT), `badRequest()`, `notFound()`, `internalServerError()`.
- 그 밖의 상태는 `status(int)`나 `status(HttpStatusCode)`로 정한다.
- 빌더에 `header(이름, 값)`으로 헤더를 더하고 `body(...)`로 본문을 넣는다.
- `ok(body)`는 본문과 OK 상태를 한 번에 만드는 줄임이다.

## 주의
- `noContent()`·`notFound()`는 본문을 넣는 `BodyBuilder`가 아니라 헤더만 더하는 `HeadersBuilder`를 돌려준다.
- 실패인데 OK에 `{"success": false}`를 담아 보내기보다 `badRequest()`·`notFound()` 같은 상태로 알리는 편이 클라이언트가 알아채기 쉽다.',
 '택배를 보낼 때 상자 안 물건만 중요한 게 아니죠. 겉에 송장과 "파손 주의" 스티커가 붙어 있어야 받는 쪽이 어떻게 다룰지 알아요. 서버 응답도 같아요. 데이터(본문) 말고도 상태 코드와 헤더라는 겉 정보가 함께 가요.

`ResponseEntity`를 돌려주면 이 겉 정보까지 직접 정할 수 있어요. 예를 들어 `ResponseEntity.created(주소)`는 "새로 만들었어요"(CREATED) 상태와 새 자원의 주소를 담은 `Location` 헤더를 함께 붙여 줘요. 보낼 내용이 없을 때는 `ResponseEntity.noContent()`로 NO_CONTENT 상태를 보내요.

## 용어
- 상태 코드: 요청이 어떻게 처리됐는지 알려 주는 값이에요. OK, CREATED, NOT_FOUND 같은 이름이 있어요.
- 헤더: 응답에 붙는 이름-값 메모예요. `header("MyResponseHeader", "MyValue")`처럼 붙여요.
- 본문(body): 실제로 전달하는 데이터예요.
- `ResponseEntity<T>`: 여기서 `T`는 본문의 타입이에요.

## 언제 보게 되나
AI가 만든 컨트롤러에서 반환 타입이 `ResponseEntity<...>`인 메서드를 보면, `return` 줄의 `ok`·`created`·`noContent` 같은 이름부터 읽어 보세요. 그 이름이 곧 응답 상태예요.', '## 핵심
- `ResponseEntity<T>`는 `HttpEntity<T>`를 확장해 `HttpStatusCode` 상태를 더한 클래스다. 본문·헤더는 상속한 `getBody()`·`getHeaders()`로, 상태는 `getStatusCode()`로 읽는다.
- 정적 메서드는 상태를 정한 빌더를 돌려준다. `ok()`·`created(URI)`·`accepted()`·`badRequest()`·`status(...)`는 `BodyBuilder`이고, `noContent()`·`notFound()`는 `HeadersBuilder`다.
- `ok(body)`·`of(Optional)`·`ofNullable(body)`는 빌더 없이 바로 `ResponseEntity`를 만드는 줄임이다.

## 순서
1. 정적 메서드로 상태를 정한다 (`ResponseEntity.created(location)`).
2. `header("MyResponseHeader", "MyValue")`처럼 헤더를 더한다.
3. `BodyBuilder`라면 `body(...)`로 본문을 넣어 응답을 완성한다.

상태를 정하는 첫 호출이 어떤 빌더를 돌려줄지 정하므로, 본문을 넣을 수 있는지가 그 자리에서 갈린다.

## 주의
- `of(Optional)`·`ofNullable(body)`는 값이 비었거나 null이면 빈 본문과 NOT FOUND 상태로 응답한다.
- 7.0부터 `unprocessableEntity()`는 deprecated이고, 대신 `unprocessableContent()`를 쓴다.', '`ResponseEntity`는 `HttpEntity`에 상태 코드만 더한 얇은 확장이라, 서버의 `@Controller` 반환값과 `RestTemplate`의 `getForEntity()`·`exchange()` 결과가 같은 타입을 쓴다. 정적 빌더는 상태마다 이름을 붙여 응답 의도를 코드에 드러내고, 본문을 받는 빌더와 헤더만 받는 빌더를 타입으로 나눴다.

### 다른 선택지와 고르는 기준
- 생성자 `new ResponseEntity<>(body, headers, status)`: `HttpHeaders` 객체를 따로 만들어 둘 때 쓴다.
- 정적 빌더 `created(location).header(...).body(...)`: 상태·헤더·본문을 한 줄로 이어 쓸 때 쓴다.
- `ok(body)`·`ofNullable(body)`: 상태가 OK(값이 없으면 NOT FOUND)로 정해진 조회에 맞다.
- `ProblemDetail`: 더할 헤더가 없으면 `ResponseEntity`로 감쌀 필요 없이 컨트롤러에서 바로 반환할 수 있다. 헤더가 필요하면 `ResponseEntity.of(problemDetail)`로 그 상태를 따르는 빌더를 얻는다.

### 위험
- `MultiValueMap` 헤더를 받는 생성자는 7.0에서 deprecated되어 앞으로 제거될 예정이다. 이전 예제를 따라 쓴 코드는 `HttpHeaders`를 받는 생성자로 바꿔 둔다.
- 객체 반환·`ResponseEntity`·`ProblemDetail`이 섞이면 응답 규칙을 읽기 어렵다. 성공과 오류 응답 방식을 하나씩 정해 두는 편이 좋다.',
 '@PostMapping("/api/posts")
public ResponseEntity<PostResponse> create(@RequestBody PostRequest req) {
    PostResponse created = postService.create(req);
    return ResponseEntity
            .created(URI.create("/api/posts/" + created.id()))
            .body(created);
}

@DeleteMapping("/api/posts/{id}")
public ResponseEntity<Void> delete(@PathVariable long id) {
    postService.delete(id);
    return ResponseEntity.noContent().build();
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/http/ResponseEntity.html'),

-- data/seed/concepts/web/rest-controller-advice.md
('전역 예외 처리 (@RestControllerAdvice)', 'web', 'JUNIOR',
 '`@ControllerAdvice`(REST API에서는 흔히 `@RestControllerAdvice`) 클래스에 `@ExceptionHandler` 메서드를 두면, 컨트롤러 메서드에서 나온 예외를 컨트롤러 밖 한곳에서 받아 오류 응답으로 바꿀 수 있다.',
 '전역 예외 처리는 건물 곳곳에서 생긴 문제를 한 고객센터 창구로 모아 같은 안내문으로 답해 주는 것과 같아요. 컨트롤러마다 따로 사과문을 쓰지 않아도 돼요.', '`@ControllerAdvice` 클래스의 `@ExceptionHandler` 메서드는 메서드 인자로 선언한 예외 타입에 맞는 컨트롤러 예외를 받아, `ResponseEntity`나 RFC 9457 형식의 `ProblemDetail`을 반환해 오류 응답을 만든다.', '`@ExceptionHandler`는 `DispatcherServlet`의 `HandlerExceptionResolver` 구조 위에서 동작해 예외 처리를 컨트롤러 밖에 모은다. 대신 루트·원인 예외 매칭의 차이가 예상과 다를 수 있고, advice가 여럿이면 우선순위가 매칭 깊이보다 앞선다.',
 '## 핵심
- `@ExceptionHandler` 메서드는 처리할 예외 타입을 메서드 인자로 선언해 고른다.
- 바로 던져진 최상위 예외뿐 아니라 감싼 예외 안에 든 원인(cause) 예외도 매칭된다.
- 더 구체적인 예외 타입의 핸들러가 우선한다.
- 반환값으로 `ResponseEntity`, `@ResponseBody` 객체, RFC 9457 형식의 `ProblemDetail`·`ErrorResponse`를 쓸 수 있다.

## 주의
- `handle(Exception ex)`처럼 넓은 인자로 받으면 감싼 예외 상황에서 감싼 예외가 들어오므로, 실제 예외는 `ex.getCause()`로 꺼내야 한다.
- advice가 여러 개면 우선순위가 높은 advice의 원인 매칭이 낮은 advice의 최상위 매칭보다 먼저 선택된다.
- 팀 안에서는 모든 API가 같은 오류 응답 형식을 쓰도록 맞춰 두는 편이 프론트엔드가 해석하기 쉽다.',
 '큰 쇼핑몰에서 어느 매장에서 문제가 생기든 손님은 1층 고객센터로 안내받죠. 고객센터는 문제 종류를 보고 정해진 안내문으로 답해요. 전역 예외 처리도 같아요. 컨트롤러 여러 곳에서 오류(예외)가 나도, 한 클래스가 그것을 모아 받아 같은 모양의 오류 응답으로 바꿔 보내요.

어떤 예외를 맡을지는 처리 메서드의 인자에 예외 종류를 적어서 정해요.

## 용어
- 예외(exception): 파일을 못 읽을 때 나는 `IOException`처럼, 컨트롤러 메서드가 일을 끝내지 못하고 던지는 오류 객체예요.
- `@ExceptionHandler`: 컨트롤러 메서드에서 나온 예외를 처리하는 메서드에 붙이는 애너테이션이에요.
- `@ControllerAdvice`: `@ExceptionHandler` 메서드를 컨트롤러가 아닌 별도 클래스에 모아 둘 때 붙여요 (REST API에서는 `@RestControllerAdvice`로 자주 보여요).
- `ResponseEntity`: 헤더와 본문까지 담은 응답 전체를 나타내는 객체예요. 예외 처리 메서드가 이걸 돌려주면 그대로 응답이 돼요.

## 언제 보게 되나
AI가 만든 백엔드 프로젝트에서 `GlobalExceptionHandler` 같은 클래스가 보이면, 화면의 오류 메시지가 어디서 만들어지는지 찾을 때 이 클래스부터 열어 보는 편이 빨라요.', '## 핵심
- `@Controller`나 `@ControllerAdvice` 클래스에 `@ExceptionHandler` 메서드를 두면 컨트롤러 메서드의 예외를 처리한다. 컨트롤러 안에 두면 그 컨트롤러만, advice에 두면 여러 컨트롤러에 적용된다.
- 처리할 예외 타입은 메서드 인자로 선언하는 것이 좋다. 애너테이션에 `@ExceptionHandler({A.class, B.class})`처럼 좁혀 적을 수도 있다.
- 반환값은 `ResponseEntity<B>`, `@ResponseBody` 객체, RFC 9457 형식의 `ErrorResponse`·`ProblemDetail` 등을 쓸 수 있다.

## 순서
1. 컨트롤러 메서드에서 예외가 전파된다.
2. `DispatcherServlet`의 `HandlerExceptionResolver` 구조가 맞는 `@ExceptionHandler`를 찾는다. 바로 던져진 최상위 예외뿐 아니라 감싼 예외 안의 원인(cause)도 어느 깊이든 매칭된다.
3. 여러 메서드가 맞으면 원인 매칭보다 최상위(root) 매칭이 우선하고, `ExceptionDepthComparator`가 던져진 타입에서 가까운 순으로 정렬한다.
4. 고른 메서드의 반환값이 응답이 된다.

## 주의
- `handle(Exception ex)`처럼 넓은 인자로 여러 타입을 받으면, 감싼 예외 상황에서는 감싼 예외가 들어온다. 실제 예외는 `ex.getCause()`로 찾아야 한다.
- 오류 응답의 `Model` 인자는 항상 비어 있다.', '예외 처리를 컨트롤러 밖 `HandlerExceptionResolver` 단계로 모은 덕에 컨트롤러는 정상 흐름만 남는다. 대가는 루트 예외와 원인 예외 매칭의 차이가 예상과 다르게 동작할 수 있다는 점이다.

### 설계 포인트
- 인자 시그니처는 가능한 한 구체적으로 둔다. 여러 타입을 한 메서드로 받기보다 타입마다 `@ExceptionHandler`를 나누면 루트·원인 불일치가 줄어든다.
- 같은 예외라도 `produces`로 미디어 타입을 나눌 수 있다. API 클라이언트에는 JSON 오류, 브라우저에는 HTML 오류 화면을 주는 식이며 중복으로 거부되지 않는다.
- 핸들러가 예외를 원래 모양 그대로 다시 던지면 처음부터 매칭되지 않은 것처럼 나머지 해석 체인으로 넘어간다. 최상위 매칭만 다루고 싶거나 정적으로 정할 수 없는 상황에 따라 처리 여부를 가를 때 쓸모 있다.

### 위험
- 루트가 원인보다 우선한다는 규칙은 한 클래스 안에서만 적용된다. advice가 여러 개면 우선순위가 높은 advice의 원인 매칭이 낮은 advice의 루트 매칭보다 먼저 선택된다. 그래서 주요 루트 예외 매핑은 order로 우선순위를 정한 `@ControllerAdvice`에 선언하라고 권한다.
- `HttpSession` 인자는 세션을 강제로 만들고 세션 접근은 스레드 안전하지 않다. 예외 처리에서 세션을 꼭 써야 하는지 먼저 따진다.',
 '@RestControllerAdvice
public class GlobalExceptionHandler {

    // 자체 형식: {"code":"USER_404","message":"회원을 찾을 수 없습니다"}
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handle(BusinessException e) {
        ErrorCode code = e.getErrorCode();
        return ResponseEntity.status(code.status())
                .body(new ErrorResponse(code.name(), code.message()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnknown(Exception e) {
        log.error("처리되지 않은 예외", e);
        return ResponseEntity.internalServerError()
                .body(new ErrorResponse("SERVER_500", "서버 오류가 발생했습니다"));
    }
}

// ProblemDetail 방식 (RFC 9457)
@ExceptionHandler(BusinessException.class)
public ProblemDetail handle(BusinessException e) {
    ProblemDetail pd = ProblemDetail.forStatusAndDetail(e.getErrorCode().status(), e.getMessage());
    pd.setTitle("요청을 처리할 수 없습니다");
    pd.setProperty("code", e.getErrorCode().name());
    return pd;
}
// {"type":"about:blank","title":"요청을 처리할 수 없습니다","status":404,"detail":"...","code":"USER_404"}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-exceptionhandler.html'),

-- data/seed/concepts/web/rest-controller.md
('@RestController와 요청 매핑', 'web', 'BEGINNER',
 '@RestController는 메서드 반환값을 JSON 같은 응답 본문으로 바로 쓰는 컨트롤러다. @GetMapping·@PostMapping 등으로 URL과 HTTP 메서드를 메서드에 연결한다.',
 '요청 매핑은 회사 안내 데스크가 "이 주소로 온 이 종류의 요청은 저 담당자에게" 하고 연결해 주는 것과 같아요. `@GetMapping` 같은 표시가 그 안내표예요.', '`@RequestMapping`은 URL·HTTP 메서드·요청 파라미터·헤더·미디어 타입으로 요청을 컨트롤러 메서드에 연결한다. 클래스에는 공통 경로를, 메서드에는 `@GetMapping`·`@PostMapping` 같은 메서드별 단축 애너테이션을 둔다.', '애너테이션 선언으로 매핑 규칙을 코드 옆에 두어 읽기 쉽게 했지만, 매핑 조건이 여러 속성에 흩어지므로 HTTP 메서드를 생략하거나 같은 요소에 매핑을 겹쳐 두면 의도와 다른 요청까지 받게 된다.',
 '## 핵심
- `@RestController` = `@Controller` + `@ResponseBody`.
- 클래스의 `@RequestMapping("/api/posts")`가 공통 경로, 메서드의 `@GetMapping("/{id}")`가 세부 경로다.
- 반환한 객체는 Jackson이 JSON으로 바꾼다.

## 주의
같은 URL과 메서드 조합이 두 군데 매핑되면 애플리케이션이 시작되지 않는다.',
 '큰 건물 1층 안내 데스크를 떠올려 보세요. 방문객이 "3층 회계팀에 서류 내러 왔어요"라고 하면, 안내원이 목적지와 용건을 보고 담당자에게 보내 주죠. 스프링 MVC의 요청 매핑도 같아요. 요청이 어느 주소(URL)로, 어떤 방식(조회, 등록 같은 HTTP 메서드)으로 왔는지 보고 그 일을 맡은 메서드를 찾아 연결해요.

클래스 위에 공통 주소를 적고, 메서드 위에는 `@GetMapping`, `@PostMapping`처럼 방식과 세부 주소를 적어요. 주소 안의 `{id}` 같은 자리는 값을 꺼내 쓰는 빈칸이에요.

## 용어
- 컨트롤러: 요청을 받아 처리하는 클래스예요.
- 매핑: 요청과 처리할 메서드를 짝지어 두는 일이에요.
- HTTP 메서드: 요청의 종류예요. 조회는 GET, 등록은 POST처럼 나뉘어요.
- 엔드포인트: 주소와 메서드가 짝지어진 API 하나예요.

## 언제 보게 되나
AI가 만든 백엔드 코드에서 `...Controller` 클래스를 열면 맨 위에 이 표시들이 모여 있어요. 화면이 부르는 API가 어느 메서드로 가는지 찾을 때 이 줄들을 먼저 봐요.', '## 핵심
- 클래스 레벨 `@RequestMapping("/persons")`는 공통 매핑, 메서드 레벨 `@GetMapping("/{id}")`는 구체적인 엔드포인트로 좁힌다.
- `@GetMapping`·`@PostMapping`·`@PutMapping`·`@DeleteMapping`·`@PatchMapping`은 `@RequestMapping`을 메타 애너테이션으로 가진 조합 애너테이션이다. 그냥 `@RequestMapping`은 기본으로 모든 HTTP 메서드에 매칭되므로 메서드별 단축형을 쓰는 편이 낫다.
- 매핑을 더 좁히는 속성: `consumes`(요청 Content-Type), `produces`(Accept와 맞출 응답 타입), `params`, `headers`.

## 순서
1. 요청 URL 경로를 미리 파싱된 `PathPattern`과 비교한다.
2. 여러 패턴이 맞으면 가장 잘 맞는 하나를 고른다.
3. 고른 메서드의 `@PathVariable` 등이 채워져 실행된다.

패턴을 미리 파싱해 두기 때문에 인코딩·경로 파라미터를 다루기 쉽고 매칭도 빠르다.

## 주의
- 같은 요소에 `@RequestMapping` 계열을 두 개 붙이면 경고만 남고 첫 번째 매핑만 쓰인다. `@GetMapping`과 `@PostMapping`을 한 메서드에 같이 붙이는 AI 코드는 의도대로 동작하지 않는다.
- `{name:정규식}` 문법으로 URI 변수에 정규식을 걸 수 있다.
- `@GetMapping`은 HEAD 요청도 자동으로 지원하므로 따로 매핑하지 않아도 된다.', '애너테이션 매핑은 규칙을 핸들러 옆에 두어 찾기 쉽게 한 대신, 조건이 경로·메서드·헤더·미디어 타입·버전에 흩어진다. 그래서 무엇을 생략했는지가 곧 무엇을 받을지가 된다.

### 다른 선택지
- `RequestMappingHandlerMapping.registerMapping`으로 코드에서 매핑을 등록할 수 있다. 런타임에 엔드포인트를 정해야 할 때 쓴다.
- `@HttpExchange` 인터페이스를 서버 컨트롤러가 구현하는 방식도 지원한다. 클라이언트와 계약을 공유해 편하지만 결합도가 높아지므로 공개 API보다는 내부 API에 맞는다. `@RequestMapping`이 여러 요청을 패턴으로 받는 데 비해 `@HttpExchange`는 엔드포인트 하나를 구체적으로 선언한다.
- API 버전: MVC 설정에서 버전 해석 방법을 정하면 `version` 속성으로 매핑한다. 버전 없는 메서드는 어떤 버전에도 맞지만 우선순위가 가장 낮다.

### 위험
- HTTP 메서드를 선언하지 않은 `@RequestMapping`은 OPTIONS 응답의 Allow 헤더에 GET·HEAD·POST·PUT·PATCH·DELETE·OPTIONS를 모두 내건다. 지원하는 메서드는 항상 명시한다.
- `@ResponseBody`·`ResponseEntity` 메서드는 URL 경로 확장자로 다른 콘텐츠 타입을 요청받을 수 있어 RFD 공격 위험이 있다. 스프링은 특정 조건에서 `Content-Disposition` 헤더를 붙여 막지만, 브라우저에 URL을 직접 입력할 때 부작용이 생길 수 있다.',
 '@RestController
@RequestMapping("/api/posts")
public class PostController {

    @GetMapping
    public List<PostResponse> list() { return postService.findAll(); }

    @PostMapping
    public PostResponse create(@RequestBody PostRequest req) { return postService.create(req); }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable long id) { postService.delete(id); }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-requestmapping.html'),

-- data/seed/concepts/web/rest-http-methods.md
('REST API와 HTTP 메서드', 'web', 'BEGINNER',
 'REST API는 대상 자원(target resource)을 URI로 가리키고, 그 자원에 적용할 동작은 요청의 목적을 알리는 HTTP 메서드(request method)로 나타내는 설계 방식이다.',
 'HTTP 메서드는 도서관 창구에서 "빌려 주세요", "반납할게요", "새 책 등록해 주세요"처럼 요청의 종류를 말하는 동사예요. 주소(URL)는 어떤 책인지, 메서드는 무엇을 할지를 나타내요.', 'RFC 9110은 GET(현재 표현 조회), POST(대상 자원이 처리할 정보 전달), PUT(대상 자원의 상태 생성·교체), DELETE 같은 표준 메서드의 의미를 정하고, PUT·DELETE와 안전한 메서드를 멱등으로 규정한다.', 'HTTP의 표준 메서드는 자원별로 정의되지 않아 균일한 인터페이스로 가시성과 재사용을 얻었다. 대신 그 의미를 지키는 책임은 자원을 만드는 서버 쪽에 있다.',
 '## 핵심
- URI는 대상 자원을 가리키고, 그 자원에 적용할 동작은 메서드가 정한다. `GET /api/posts/3`은 현재 표현(representation) 전송, `DELETE /api/posts/3`은 현재 표현 제거, `POST /api/posts`는 새 자원 생성이다.
- GET은 안전한 메서드(safe method)라 클라이언트가 서버 상태 변경을 요청하지도 기대하지도 않는다.
- PUT은 전체 교체, PATCH는 일부 수정에 쓴다.
- 같은 요청을 여러 번 보내도 서버에 의도한 효과가 한 번과 같은 성질이 멱등(idempotent)이고, PUT·DELETE와 안전한 메서드(GET 등)가 여기에 해당하며 POST는 해당하지 않는다.

## 주의
`GET /api/deletePost?id=3`처럼 동사를 URL에 넣는 설계는 캐시·크롤러가 데이터를 지우는 사고로 이어질 수 있다.',
 '도서관 창구를 떠올려 보세요. 같은 책(자원)을 두고도 "보여 주세요", "이 내용으로 바꿔 주세요", "없애 주세요"처럼 하고 싶은 일이 다르죠. 웹에서는 책이 URL로, 하고 싶은 일이 HTTP 메서드로 표현돼요. 대부분의 웹 통신은 GET, 즉 "이 주소의 자원을 보여 주세요"라는 요청이에요.

안전한 메서드와 그렇지 않은 메서드를 나눠 두었기 때문에, 검색 엔진의 자동 수집 프로그램도 해를 끼칠 걱정 없이 움직일 수 있어요. 예를 들어 GET은 "보기만 하는 요청"이라고 믿기 때문에 링크를 자동으로 따라가며 GET을 보내기도 해요.

## 용어
- 자원: URL이 가리키는 대상이에요. 글 하나, 사용자 한 명 같은 것이요.
- 표현(representation): 자원의 지금 상태를 담아 주고받는 데이터예요. 자원 자체를 보내는 게 아니라 그 모습을 보내는 거예요.
- 멱등(idempotent): 같은 요청을 여러 번 보내도 서버에 의도한 효과가 한 번 보낸 것과 같은 성질이에요.

## 언제 보게 되나
AI가 만든 컨트롤러의 `@GetMapping`, `@PostMapping`을 볼 때, 그리고 API 명세서에서 "어떤 메서드로 부를지" 정할 때 만나요.', '## 핵심
- GET: 대상 자원의 현재 표현을 달라는 요청이다. GET 요청 본문(content)에는 정해진 의미가 없어서, 클라이언트는 원 서버(origin server)가 미리 지원을 밝힌 경우가 아니면 본문을 보내지 않아야 한다.
- POST: 본문은 대상 자원이 처리할 정보다. 200 응답 본문은 처리 결과일 수도 있고 처리 뒤의 새 상태일 수도 있다.
- PUT: 본문의 표현대로 대상 자원의 상태를 만들거나 교체해 달라는 요청이다. 성공하면 이어지는 GET이 같은 표현을 돌려줄 것으로 기대할 수 있다.
- DELETE: 허용하는 자원이 비교적 적다. PUT으로 만들었거나 POST의 201 응답 `Location`으로 알려진 자원을 되돌리는 데 쓸 수 있다.

## 멱등과 안전
- 안전한 메서드(GET 등)와 PUT·DELETE는 멱등(idempotent)이다. 같은 요청을 여러 번 보내도 서버에 미치는 의도된 효과가 한 번과 같다.
- POST는 안전하지 않은 메서드라 캐시된 POST 응답으로 새 POST 요청을 대신하지 않는다.

## 주의
- `page?do=delete`처럼 URL 파라미터로 동작을 고르는 설계에서, 위험한 동작은 GET으로 실행되지 않게 막아야 한다. 링크 점검·미리 가져오기·검색 색인 같은 자동 GET이 데이터를 바꿔 버린다.
- 폼의 쿼리 필드처럼 사용자 입력으로 GET의 대상 URI(target URI)를 만들면 URI에 드러나면 안 될 민감한 정보가 들어갈 수 있다. 응답 캐시 이점이 없다면 GET 대신 POST를 써서 그 정보를 URI가 아닌 요청 본문에 담을 수 있다.', 'RFC 9110의 핵심 선택은 표준 메서드를 자원별로 정의하지 않는 것이다. 한 번 정한 메서드는 어떤 자원에 적용해도 같은 의미를 가져야 하고, 그런 균일한 인터페이스 덕에 네트워크 기반 시스템에서 가시성과 재사용이 좋아진다. 자원 식별자가 어떤 구현에 대응하는지는 원 서버(origin server)만 알면 되지만, URI 파라미터로 동작을 고르게 만들었다면 그 동작을 메서드 의미와 맞출 책임은 자원 소유자에게 있다.

### 설계 선택지
- 전체 교체가 의도면 PUT이다. 다만 PUT 성공은 처리 시점에 의도가 이뤄졌다는 뜻일 뿐, 다른 클라이언트가 동시에 바꾸면 이어지는 GET에서 같은 상태를 본다는 보장은 없다.
- 데이터 처리 과정에 데이터 블록을 넘기거나 아직 식별되지 않은 새 자원을 만드는 일은 POST다. 응답에 영수증을 담고 `Content-Location`으로 그 영수증을 나중에 GET할 주소를 줄 수 있다.
- 상태를 바꾼 응답에 대상 URI와 같은 `Content-Location`을 넣으면 응답 본문이 새 표현이라는 뜻이라, 클라이언트가 GET을 다시 보내지 않고 로컬 사본을 갱신할 수 있다.

### 위험
- 잃어버린 갱신(lost update): 여러 클라이언트가 같은 자원을 동시에 PUT·DELETE하면 한쪽 작업이 덮인다. ETag가 있으면 `If-Match`, 없으면 `If-Unmodified-Since` 조건부 요청으로 막는다.
- GET 본문은 요청 밀반입(request smuggling) 공격 가능성 때문에 일부 구현이 요청을 거부하고 연결을 닫을 수 있다. 원 서버도 요청 경로의 중간 장치를 모를 수 있으니 GET 본문을 받는 사적인 합의에 기대지 않아야 한다.
- 캐시 의미는 GET·HEAD·POST에 정의되어 있지만 대부분의 캐시 구현은 GET과 HEAD만 지원한다.',
 'GET    /api/posts?page=1        목록
GET    /api/posts/42            상세
POST   /api/posts               생성 (201 + Location)
PATCH  /api/posts/42            일부 수정
DELETE /api/posts/42            삭제 (204)
POST   /api/posts/42/likes      하위 자원 생성 (좋아요)',
 'PUBLISHED', 'SEED', 'https://www.rfc-editor.org/rfc/rfc9110.html#section-9'),

-- data/seed/concepts/web/springdoc-openapi.md
('OpenAPI 문서화 (springdoc)', 'web', 'BEGINNER',
 'springdoc-openapi는 스프링 컨트롤러를 분석해 OpenAPI 명세(JSON)와 Swagger UI 화면을 자동으로 만들어 준다. 만든 문서는 swagger-api 애너테이션으로 설명을 보탤 수 있다.',
 'springdoc은 식당 메뉴판을 주방 레시피에서 자동으로 뽑아 주는 도구예요. 컨트롤러 코드를 보고 "어떤 API가 있고 무엇을 주고받는지" 적힌 문서와 직접 눌러 볼 수 있는 화면을 만들어 줘요.', '`springdoc-openapi-starter-webmvc-ui` 의존성을 넣으면 `/v3/api-docs`에 OpenAPI 명세(JSON)가, `/swagger-ui.html`에 Swagger UI가 생긴다. 설명은 이 스타터에 들어 있는 swagger 3 애너테이션(`io.swagger.v3.oas.annotations`)의 `@Operation`·`@ApiResponse`·`@Schema`로 채운다.', 'springdoc은 떠 있는 애플리케이션이 `/v3/api-docs`로 명세를 내주는 방식이라, 빌드 때 파일이 필요하면 Maven 플러그인이 앱을 띄워 받아 와야 한다. 문서 엔드포인트는 자체 인증이 없어 보호는 애플리케이션 몫이다.',
 '## 핵심
- 의존성만 추가하면 `/v3/api-docs`(명세)와 `/swagger-ui.html`(화면)이 생긴다.
- `@Operation`(요약), 응답 코드별 `@ApiResponse`, `@Schema`(스키마) 같은 swagger 애너테이션으로 문서를 보완한다.
- 프론트엔드와 API 모양을 맞출 때 이 문서를 기준으로 삼는 편이 편하다.

## 주의
- `/swagger-ui`는 자체 인증·인가가 없어 애플리케이션이 직접 보호해야 한다.
- 운영에서 화면을 끄려면 `springdoc.swagger-ui.enabled=false`를 쓴다.',
 '식당에서 메뉴판을 손으로 따로 만들면, 메뉴가 바뀔 때마다 고치는 걸 잊기 쉬워요. 주방 레시피에서 메뉴판을 자동으로 뽑아낸다면 늘 최신이겠죠. springdoc이 하는 일이 이거예요. 컨트롤러 코드를 읽어서 API 목록, 요청·응답 모양을 문서로 만들어 줘요.

만들어진 문서는 JSON·YAML 형식과 HTML 화면 두 가지로 나와요. 기계가 읽는 명세 파일(JSON)과, 사람이 브라우저에서 보고 직접 요청을 보내 볼 수 있는 Swagger UI 화면이에요. 프론트엔드와 백엔드가 API 모양을 맞출 때 이 화면을 같이 보면 편해요.

## 용어
- OpenAPI 명세: springdoc이 `/v3/api-docs`(JSON)와 `/v3/api-docs.yaml`(YAML)로 내주는 API 설명 문서예요.
- Swagger UI: `/swagger-ui.html`에서 열리는, 명세를 사람이 보기 좋은 HTML 화면으로 보여 주는 페이지예요.
- `springdoc-openapi-starter-webmvc-ui`: 명세와 Swagger UI 화면을 함께 켜 주는 의존성이에요 (명세만 필요하면 `springdoc-openapi-starter-webmvc-api`).

## 언제 보게 되나
AI가 만든 컨트롤러에 `@Operation`, `@Schema` 같은 애너테이션이 붙어 있다면, 백엔드를 띄우고 `/swagger-ui.html`을 열어 그 설명이 화면에 어떻게 나오는지 확인해 보세요.', '## 핵심
- 의존성 하나로 JSON/YAML 명세와 HTML 화면이 자동 생성된다. 명세는 `/v3/api-docs`(YAML은 `/v3/api-docs.yaml`), 화면은 `/swagger-ui.html`이다.
- 설명은 swagger 3 애너테이션으로 보탠다. `@Operation(summary = ...)` 안에 응답 코드별 `@ApiResponse`를 두고, 응답 본문 타입은 `@Schema(implementation = ...)`로 적는다.
- 제목·버전·라이선스·보안 스킴 같은 문서 정보는 `OpenAPI`를 반환하는 `@Bean`에서 `Info`·`License`·`Components`로 정한다.

## 순서
1. 의존성을 넣고 애플리케이션을 띄우면 springdoc이 `/v3/api-docs`에서 명세를 내준다.
2. Swagger UI는 명세 URL을 읽어 화면을 그리므로 `springdoc.swagger-ui.url`로 다른 명세 파일을 가리킬 수도 있다.

그래서 화면이 이상하면 먼저 `/v3/api-docs` JSON을 열어 보는 편이 원인을 찾기 쉽다.

## 주의
- springfox에서 옮길 때는 springfox·swagger 2 의존성을 지우고 `springdoc-openapi-starter-webmvc-ui`를 넣은 뒤, swagger 2 애너테이션을 swagger 3(`io.swagger.v3.oas.annotations`) 것으로 바꾼다.
- 루트에 `public/index.html` 같은 정적 콘텐츠가 있고 덮이지 않게 하려면 `springdoc.swagger-ui.path`로 화면 경로를 따로 정한다.
- 명세 엔드포인트를 끄려면 `springdoc.api-docs.enabled=false`를 쓴다.', 'springdoc은 떠 있는 애플리케이션이 `/v3/api-docs`로 명세를 내주는 구조다. 그래서 명세 파일이 필요하면 앱을 띄워 받아 와야 하고, 문서 엔드포인트의 보호도 앱이 맡는다.

### 다른 선택지
- 화면 없이 명세만: `springdoc-openapi-starter-webmvc-ui` 대신 `springdoc-openapi-starter-webmvc-api`를 넣는다.
- 빌드 때 명세 파일 만들기: Maven 플러그인은 통합 테스트 전에 앱을 띄워 `/v3/api-docs`를 받아 `openapi.json`으로 저장한다. 명세를 저장소에 남겨 변경을 비교하고 싶다면 이 방식이 어울린다.
- 코드로 보강: `OpenApiCustomizer` 빈은 애플리케이션 컨텍스트가 뜬 뒤 실행되어 springdoc이 등록한 변환기를 거치므로 다형성·`@Deprecated`가 처리되지만, `ModelConverters`를 직접 부르면 이 처리를 건너뛴다.
- actuator 쪽으로: `springdoc.use-management-port=true`로 명세·화면 엔드포인트를 actuator 기본 경로 아래에 둔다.

### 위험
- `/swagger-ui`와 MCP 엔드포인트(`/mcp` 등)는 자체 인증·인가가 없어 애플리케이션이 보호해야 한다. MCP의 변경 도구 승인 옵션도 사람 확인 단계일 뿐 접근 제어가 아니다.
- 3.2.1은 Jackson 3과 swagger-core 3.0으로 옮겨 swagger 아티팩트 이름과 매퍼 커스터마이즈 방식이 바뀌었다. 다른 변경은 changelog에 정리되어 있다.',
 '@Tag(name = "게시판", description = "게시글 CRUD")
@RestController
@RequestMapping("/api/posts")
public class PostController {

    @Operation(summary = "게시글 상세 조회")
    @ApiResponse(responseCode = "404", description = "게시글 없음")
    @GetMapping("/{id}")
    public PostResponse get(@PathVariable long id) { ... }
}

public record PostResponse(
        @Schema(description = "게시글 ID", example = "42") long id,
        @Schema(description = "제목", example = "MyBatis 질문") String title) { }',
 'PUBLISHED', 'SEED', 'https://springdoc.org/'),

-- data/seed/concepts/web/sse.md
('SSE (서버 전송 이벤트)', 'web', 'JUNIOR',
 'SSE(Server-Sent Events)는 서버가 보낸 이벤트를 W3C SSE 형식으로 이어서 흘려보내는 스트림이고, 스프링 MVC에서는 컨트롤러가 `SseEmitter`를 반환해 만든다. 브라우저로 스트리밍할 때 주로 쓰는 선택지다.',
 'SSE는 라디오 방송처럼, 한 번 주파수를 맞춰 두면 서버가 새 소식이 생길 때마다 계속 보내 주는 방식이에요. 브라우저가 "새 소식 있어요?" 하고 매번 묻지 않아도 돼요.', '스프링 MVC 컨트롤러가 `produces = TEXT_EVENT_STREAM_VALUE`로 `SseEmitter`를 반환하면 응답이 열린 채 남고, 다른 스레드에서 `emitter.send()`로 W3C SSE 형식 이벤트를 보내다가 `complete()`로 끝낸다.', 'SSE는 서블릿 비동기 처리 위에서 응답을 열어 둔 채 컨테이너 스레드를 돌려주는 방식이다. 대신 응답에 쓰는 각 동작은 별도 스레드에서 블로킹으로 일어나고, 서블릿 API가 클라이언트 이탈을 알려 주지 않아 하트비트를 주기적으로 보내야 한다.',
 '## 핵심
- 스프링 MVC는 `SseEmitter`를 반환해 SSE를 보낸다. 응답 타입은 `text/event-stream`.
- 컨트롤러는 emitter를 어딘가에 저장해 두고, 다른 스레드에서 `send()`로 이벤트를 보내다가 `complete()`로 끝낸다.
- Internet Explorer는 SSE를 지원하지 않으므로, 넓은 브라우저 대응이 필요하면 SockJS 대체 전송을 쓰는 WebSocket 메시징을 고려한다.

## 비교
- `DeferredResult`: 값 하나를 다른 스레드에서 나중에 채워 돌려준다.
- `ResponseBodyEmitter`: 객체 여러 개를 `HttpMessageConverter`로 직렬화해 이어서 쓴다.
- SSE: HTTP 그대로, 서버 → 클라이언트 단방향. 응답을 열어 둔 채 이벤트를 이어서 보낸다.
- WebSocket(STOMP, SockJS): 하트비트가 내장되어 있다.

## 주의
- `SseEmitter`에 타임아웃 기본값을 정하고, 일이 끝나면 `complete()`로 닫는다.
- 서블릿 API는 클라이언트가 떠난 것을 알려 주지 않으니 하트비트를 주기적으로 보낸다.
- 서블릿 컨테이너에서 비동기 처리를 켜야 하며, Filter·Servlet 선언의 `asyncSupported`를 true로 둔다.',
 '라디오를 생각해 보세요. 한 번 주파수를 맞추면 방송국이 뉴스가 생길 때마다 알아서 들려주죠. 내가 1분마다 방송국에 전화해 "새 뉴스 있어요?" 하고 물을 필요가 없어요. SSE도 같아요. 브라우저가 서버에 한 번 연결해 두면, 서버가 새 이벤트가 생길 때마다 그 연결로 계속 보내 줘요.

방향은 서버에서 브라우저 쪽 한 방향이에요. 브라우저로 데이터를 흘려보낼 때 주로 쓰는 방법이에요.

## 용어
- 이벤트: 서버가 `send()`를 부를 때마다 W3C SSE 형식으로 보내지는 소식 하나예요.
- 스트림: `send()`로 보낸 값들이 한 응답 안에 차례로 이어지는 흐름이에요.
- `SseEmitter`: 스프링에서 SSE 이벤트를 보내는 도구예요.
- 하트비트: 연결이 아직 살아 있는지 알려고 주기적으로 보내는 빈(주석만 있는) 이벤트 같은 신호예요.

## 언제 보게 되나
AI가 만든 코드에서 `SseEmitter`나 `text/event-stream`이 보이면, 오래 걸리는 작업의 결과를 화면에 조금씩 보내 주는 코드인지 살펴보세요.', '## 핵심
- `SseEmitter`는 `ResponseBodyEmitter`의 하위 클래스로, 보낸 이벤트를 W3C SSE 형식으로 쓴다.
- 컨트롤러는 emitter를 만들어 어딘가에 저장해 두고 반환한다. 이벤트는 다른 스레드에서 `send()`로 보내고, 끝나면 `complete()`를 부른다.
- 타임아웃은 `SseEmitter`에 기본값을 정할 수 있다. 서블릿 컨테이너 수준에서 비동기 처리가 켜져 있어야 한다.

## 순서
1. 컨트롤러가 `SseEmitter`를 반환하면 스프링 MVC가 요청을 비동기 모드(`request.startAsync()`)로 바꾼다.
2. 필터·서블릿 체인은 빠져나가고 컨테이너 스레드는 풀려나지만 응답은 열린 채 남는다.
3. 다른 스레드가 `send()`할 때마다 응답에 이벤트가 쓰인다.
4. `complete()`나 오류로 요청이 마무리된다.

이 순서인 이유는 서블릿 API가 원래 필터·서블릿 체인을 한 번 지나가도록 만들어져, 체인은 빠져나가되 응답만 열어 두어야 나중에 이어서 쓸 수 있기 때문이다.

## 주의
- `send()`가 `IOException`을 던지면(클라이언트가 떠난 경우 등) `complete`나 `completeWithError`를 직접 부르지 않는다. 컨테이너가 오류 알림을 시작하고 스프링 MVC가 정리한다.
- 서블릿 API는 클라이언트가 떠난 것을 알려 주지 않는다. 빈(주석만 있는) 이벤트 같은 하트비트를 주기적으로 보내야 끊긴 연결을 알아챌 수 있다.', '스프링 MVC의 SSE는 서블릿 비동기 처리 위에 있다. 요청을 비동기 모드로 바꿔 필터·서블릿 체인을 빠져나가게 하고 응답만 열어 두는 구조라, 기존 MVC 스택을 그대로 쓰면서 스트리밍을 얻는다. 포기한 것은 논블로킹이다. 응답에 쓰는 각 동작은 별도 스레드에서 블로킹으로 일어나며, 쓰기마다 추가 스레드가 필요 없는 WebFlux와 다르다.

### 다른 선택지
- `ResponseBodyEmitter`: SSE 형식이 필요 없는 객체 스트림.
- `StreamingResponseBody`: 파일 다운로드처럼 메시지 변환 없이 `OutputStream`에 바로 쓸 때.
- `Flux<ServerSentEvent>` 같은 리액티브 타입: `text/event-stream`·`application/x-ndjson`처럼 스트리밍 미디어 타입이면 emitter처럼 적응된다. `application/json`이면 `DeferredResult<List<?>>`처럼 한 번에 모아 보낸다.
- WebSocket(STOMP, SockJS): 하트비트가 내장되어 있고, SSE를 지원하지 않는 브라우저까지 넓게 대응한다.

### 위험
- 클라이언트 이탈을 알 수 없으므로 하트비트 없이 두면 끊긴 emitter가 쌓인다. 저장소에서 emitter를 지우는 정리 경로를 완료·타임아웃·오류 모두에 둔다.
- `DeferredResult` 값이 정해질 때나 emitter 오류로 `completeWithError`가 불릴 때, 같은 URL로 ASYNC 디스패치가 한 번 더 일어난다. Filter 매핑은 ASYNC 디스패치 타입도 처리하도록 선언해야 하고, `AsyncHandlerInterceptor`는 첫 요청에서 `postHandle`·`afterCompletion` 대신 `afterConcurrentHandlingStarted`를 받는다.',
 '@GetMapping(value = "/api/analyses/{id}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public SseEmitter subscribe(@PathVariable long id) {
    SseEmitter emitter = new SseEmitter(Duration.ofMinutes(5).toMillis());
    progressPublisher.register(id, emitter);
    emitter.onCompletion(() -> progressPublisher.remove(id, emitter));
    emitter.onTimeout(emitter::complete);
    return emitter;
}

// 진행률이 바뀔 때
emitter.send(SseEmitter.event().name("progress").data(Map.of("status", "EXPLAINING", "progress", 60)));

// 브라우저
const source = new EventSource("/api/analyses/42/events");
source.addEventListener("progress", (e) => {
  const { status, progress } = JSON.parse(e.data);
});',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-async.html'),

-- ───────────── security ─────────────

-- data/seed/concepts/security/authentication-authorization.md
('인증과 인가', 'security', 'BEGINNER',
 '인증(Authentication)은 "누구인가"를 확인하는 것이고, 인가(Authorization)는 "그 사람이 이 일을 해도 되는가"를 판단하는 것이다.',
 '회사 출입증으로 "누구인지" 확인하는 게 인증이고, 그 사람이 "서버실 문까지 열 수 있는지" 따지는 게 인가예요. 둘은 이어져 있지만 서로 다른 질문이에요.', '인증이 끝나면 `Authentication` 객체에 `GrantedAuthority` 목록이 담기고, 이후 `AuthorizationManager`가 그 권한을 읽어 `authorize`로 접근 허용 여부를 결정한다.', '스프링 시큐리티는 "권한을 채우는 쪽(AuthenticationManager)"과 "권한으로 판단하는 쪽(AuthorizationManager)"을 나눠, 판단 로직을 요청·메서드·메시지 어디서나 같은 인터페이스로 갈아 끼울 수 있게 했다.',
 '## 핵심
- 인증 실패는 401 Unauthorized, 인증은 됐지만 권한이 없으면 403 Forbidden이다.
- 스프링 시큐리티는 인증 결과를 `SecurityContext`에 담고, URL 규칙이나 `@PreAuthorize`로 인가를 판단한다.

## 주의
- "로그인했는가"만 확인하고 "내 글인가"를 확인하지 않으면 남의 글을 수정·삭제할 수 있다. 소유자 확인은 Service에서 한다.
- 관리자 API는 URL 규칙으로 역할을 강제한다.',
 '놀이공원을 떠올려 보세요. 입구에서 티켓을 확인하는 건 "이 사람이 정말 손님인가"를 보는 인증이에요. 그다음 놀이기구마다 "자유이용권인가, 키 120cm 이상인가"를 보는 건 인가예요. 티켓이 있어도 모든 기구를 탈 수 있는 건 아니죠.

## 용어
- **인증(Authentication)**: 로그인처럼 "당신이 누구인지" 확인하는 과정이에요.
- **인가(Authorization)**: 확인된 사람이 "이 기능을 써도 되는지" 판단하는 과정이에요.
- **권한(Authority)**: "글 읽기", "글 삭제"처럼 사람에게 붙은 허가 표시예요.
- **역할(Role)**: 관리자·일반 회원처럼 사용자 종류를 나타내는 권한이에요. 스프링에서는 `ROLE_ADMIN`처럼 `ROLE_` 접두어가 붙어요.

스프링 시큐리티 설정에서 `hasRole("ADMIN")`이나 `authenticated()`를 보면, 앞의 것은 인가 규칙이고 뒤의 것은 "인증된 사람만"이라는 뜻이에요. AI가 만든 API에서 로그인 확인만 있고 "내 글인지" 확인이 없다면 인가가 빠진 거예요.', '## 핵심
- 모든 `Authentication` 구현은 주체(principal)에게 부여된 `GrantedAuthority` 목록을 갖는다. 스프링 시큐리티가 기본으로 주는 구현은 문자열을 감싸는 `SimpleGrantedAuthority`다.
- 역할 기반 규칙은 기본으로 `ROLE_` 접두어를 붙인다. "USER" 역할을 요구하면 `getAuthority()`가 "ROLE_USER"인 권한을 찾는다. 접두어는 `GrantedAuthorityDefaults` 빈으로 바꾼다.
- 가장 흔한 판단자는 `AuthorityAuthorizationManager`다. 설정된 권한 중 하나라도 있으면 허용한다.
- `AuthenticatedAuthorizationManager`는 익명, 완전 인증, remember-me 인증 사용자를 구분한다.

## 순서
1. `AuthenticationManager`가 인증을 마치며 `Authentication`에 `GrantedAuthority`를 넣는다.
2. 요청·메서드 단위 인가 컴포넌트가 `AuthorizationManager.authorize(authentication, secureObject)`를 부른다.
3. 결과가 허용이면 진행하고, 거부면 접근이 막힌다. 판단을 하지 않을 때는 null을 돌려줄 수 있다.

인가는 인증이 채워 둔 권한을 읽기만 하므로 반드시 인증 뒤에 온다. 그래서 `authorize`는 `Authentication`을 `Supplier`로 받는다.

## 주의
- `hasRole("ROLE_ADMIN")`처럼 접두어를 두 번 붙이는 실수가 흔하다.', '## 설계 의도
`AuthorizationManager`는 요청 기반·메서드 기반·메시지 기반 인가 컴포넌트가 모두 호출하는 최종 판단자다. `authorize`에 보호 대상 객체(secureObject)가 함께 넘어오므로, 예를 들어 `MethodInvocation`의 Customer 인자를 꺼내 "이 주체가 이 고객을 다룰 수 있는가"를 판단하는 로직도 같은 자리에 넣을 수 있다.

## 다른 선택지
- 직접 `AuthorizationManager`를 구현해 Open Policy Agent나 자체 권한 DB를 조회하게 할 수 있다.
- `ConditionalAuthorizationManager`는 조건에 따라 두 매니저 중 하나에 위임한다. 두 번째 인증 수단을 등록한 사용자에게만 다중 인증을 요구하는 경우에 쓴다.
- role hierarchy로 어떤 역할이 다른 역할을 포함하는지 정해, URL 인가와 `@PreAuthorize`·`@Secured`·JSR-250 인가에 한 번에 적용할 수 있다.
- 예전 `AccessDecisionManager`·`AccessDecisionVoter` 투표 방식은 레거시 컴포넌트다. 쓰려면 `spring-security-access` 의존성이 필요하고, 어댑터로 `AuthorizationManager`에 이어 붙일 수 있다.

## 위험
remember-me 로그인과 완전 인증을 같은 것으로 취급하면 민감한 작업이 재확인 없이 열린다. 많은 사이트가 remember-me에는 제한된 접근만 주고 전체 접근은 다시 로그인하게 한다.',
 'http.authorizeHttpRequests(auth -> auth
        .requestMatchers("/api/auth/**").permitAll()      // 인증 불필요
        .requestMatchers("/api/admin/**").hasRole("ADMIN") // 인가: 관리자만
        .anyRequest().authenticated());                    // 나머지는 인증 필요

// 소유자 확인 (인가)
if (post.userId() != loginUserId) {
    throw new BusinessException(ErrorCode.FORBIDDEN);
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/servlet/authorization/architecture.html'),

-- data/seed/concepts/security/authentication-principal.md
('현재 사용자 꺼내기 (SecurityContext·@AuthenticationPrincipal)', 'security', 'JUNIOR',
 '스프링 시큐리티는 인증된 사용자를 SecurityContextHolder 안의 Authentication에 담아 둔다. 컨트롤러는 @AuthenticationPrincipal로 그 principal을 파라미터로 바로 받는다.',
 '놀이공원 입구에서 받은 손목 밴드와 같아요. 로그인에 성공하면 스프링 시큐리티가 "이 사람은 누구"라는 밴드를 채워 주고, 컨트롤러는 @AuthenticationPrincipal로 그 밴드를 보고 사용자를 알아요.', '인증 필터가 SecurityContextHolder.setContext()로 Authentication을 넣으면, 컨트롤러는 @AuthenticationPrincipal로 principal을, @CurrentSecurityContext로 SecurityContext를 받는다.', 'SecurityContextHolder는 ThreadLocal에 인증 정보를 두어 인자 전달 없이 어디서든 꺼내게 한다. 편한 대신 스레드 경계를 넘으면 정보가 따라가지 않아 저장 전략을 따로 정해야 한다.',
 '## 핵심
- `SecurityContextHolder` → `SecurityContext` → `Authentication` 순으로 들어 있다. `Authentication`에는 principal(누구인가), credentials(주로 비밀번호), authorities(권한)가 있다.
- 스프링 시큐리티는 `SecurityContextHolder`가 어떻게 채워졌는지 따지지 않는다. 값이 있으면 그것을 현재 인증된 사용자로 쓴다. 그래서 JWT 필터가 직접 넣어도 된다.
- 채울 때는 `SecurityContextHolder.createEmptyContext()`로 새 컨텍스트를 만들어 `setAuthentication` 후 `setContext`로 넣는다.
- Spring MVC에서는 `@AuthenticationPrincipal`로 현재 principal을, `@CurrentSecurityContext`로 `SecurityContext` 전체를 받는다.
- 기본 저장 방식은 `ThreadLocal`이라 같은 스레드의 메서드는 인자로 넘기지 않아도 꺼낼 수 있다.

## 주의
- `SecurityContextHolder.getContext().setAuthentication(auth)`처럼 이미 있는 컨텍스트를 고치는 코드를 볼 수 있다. 공식 문서는 여러 스레드 간 경쟁 상태를 피하려면 새 컨텍스트를 만들어 넣으라고 권한다.
- `@AuthenticationPrincipal` 파라미터 타입은 필터가 principal로 넣은 객체 타입과 맞춘다. 필터는 `AuthUser`를 넣었는데 컨트롤러는 `UserDetails`로 받으면 원하는 값을 받지 못한다.
- 요청 스레드에서 새로 만든 스레드는 기본 설정으로는 같은 컨텍스트를 보지 못한다. 필요하면 `MODE_INHERITABLETHREADLOCAL` 같은 저장 전략을 검토한다.',
 '로그인한 사용자가 "내 정보 보기"를 누르면, 서버는 요청을 보낸 사람이 누구인지 알아야 해요. 스프링 시큐리티는 그 정보를 요청마다 정해진 보관함에 넣어 둬요.

놀이공원 손목 밴드를 떠올려 보세요. 입구(인증 필터)에서 표를 확인하면 밴드를 채워 주고, 안에 있는 놀이기구(컨트롤러)는 표를 다시 보지 않고 밴드만 봐요. 컨트롤러 메서드에 `@AuthenticationPrincipal`을 붙인 파라미터를 두면 그 밴드에 적힌 사용자를 바로 받아요.

## 용어
- **SecurityContextHolder**: 지금 요청의 인증 정보를 담아 두는 보관함이에요.
- **Authentication**: "누가, 어떤 권한으로" 들어왔는지 담은 객체예요.
- **principal**: Authentication 안에서 "누구인가"를 나타내는 값이에요. 프로젝트마다 직접 만든 사용자 객체를 넣기도 해요.
- **JWT**: 로그인한 사용자가 서버에서 받아 요청마다 보내는, 서명된 신분 확인용 문자열이에요.

## 언제 보게 되나
JWT로 로그인하는 API를 AI로 만들었다면, 토큰을 확인하는 필터와 `@AuthenticationPrincipal`을 쓰는 컨트롤러가 짝으로 나올 거예요. 필터가 넣은 것과 컨트롤러가 받는 것이 같은 종류인지 한번 확인해 보세요.', '## 핵심
`Authentication`은 두 가지 역할을 한다. 로그인할 때는 사용자가 낸 자격 증명을 `AuthenticationManager`에 넘기는 입력이고, 인증 뒤에는 `SecurityContext`에서 꺼내는 현재 사용자다. 현재 사용자에서는 `getName()`, `getPrincipal()`, `getAuthorities()`를 쓴다.

## 순서
1. JWT 필터가 토큰을 검증하고 principal(예: `AuthUser`)과 권한으로 `Authentication`을 만든다.
2. `SecurityContextHolder.createEmptyContext()`로 새 `SecurityContext`를 만들고 `setAuthentication`으로 넣은 뒤 `SecurityContextHolder.setContext`로 등록한다.
3. 같은 요청 스레드에서 컨트롤러가 실행되면 `@AuthenticationPrincipal AuthUser user`로 principal을 받는다. 서비스에서는 `SecurityContextHolder.getContext().getAuthentication()`으로 꺼낼 수도 있다.
4. 요청 처리가 끝나면 `FilterChainProxy`가 컨텍스트를 비운다.

새 컨텍스트를 만들어 넣는 이유는 이미 있는 컨텍스트를 고치면 여러 스레드 사이에 경쟁 상태가 생길 수 있기 때문이다. 요청이 끝날 때 비우는 이유는 스레드가 다음 요청에 재사용될 때 이전 사용자가 남지 않게 하려는 것이다.

## 주의
- `AuthenticationManager`에 넘기는 입력용 `Authentication`은 `isAuthenticated()`가 `false`다. 필터에서 컨텍스트에 넣는 것은 인증된 상태로 만든 객체인지 확인한다.
- 서블릿 API만 필요하면 `HttpServletRequest#getRemoteUser`로 사용자 이름을 얻을 수도 있다.', '`SecurityContextHolder`가 기본으로 `ThreadLocal`을 쓰는 이유는 인증 정보를 모든 메서드 시그니처에 넘기지 않게 하려는 것이다. 대가는 정보가 스레드에 묶인다는 점이다. 요청 스레드가 새 스레드를 만들어 일을 넘기면 기본 모드에서는 그 스레드가 같은 사용자를 보지 못한다. 문서에 있는 대안은 `MODE_INHERITABLETHREADLOCAL`(만든 스레드에 같은 신원을 물려줌)과 `MODE_GLOBAL`(JVM 전체가 하나를 공유, Swing 같은 독립 실행 앱용)이며, 시스템 속성이나 `SecurityContextHolder`의 정적 메서드로 바꾼다.

컨트롤러에서 꺼내는 방법도 고를 수 있다. `@AuthenticationPrincipal`은 principal만 받아 시그니처가 단순해진다. 권한까지 봐야 하면 `@CurrentSecurityContext`로 컨텍스트 전체를 받는다. 서비스 깊은 곳에서 `SecurityContextHolder`를 직접 부를 수도 있지만, 그러면 서비스가 스프링 시큐리티에 직접 기대게 될 수 있다.

위험은 두 가지다. 이미 있는 컨텍스트를 `getContext().setAuthentication`으로 고치면 스레드 간 경쟁 상태가 생길 수 있다. 또 `ProviderManager`는 기본으로 인증 결과에서 민감한 credentials를 지우므로, `UserDetails`를 캐시해 쓰는 무상태 앱에서는 캐시된 객체가 함께 지워지지 않게 복사하거나 `eraseCredentialsAfterAuthentication`을 조정한다.',
 'import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.filter.OncePerRequestFilter;

// 필터가 principal로 넣는 객체. 컨트롤러 파라미터 타입과 같아야 한다
record AuthUser(long id) {}

class JwtAuthFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        Long userId = verify(request.getHeader("Authorization"));
        if (userId != null) {
            Authentication auth = UsernamePasswordAuthenticationToken.authenticated(
                    new AuthUser(userId), null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
            SecurityContext context = SecurityContextHolder.createEmptyContext(); // 새로 만든다
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
        }
        chain.doFilter(request, response);
    }

    private Long verify(String header) {
        return header != null && header.startsWith("Bearer ") ? 1L : null; // 실제로는 서명·만료 검증
    }
}

@RestController
class MeController {
    @GetMapping("/api/users/me")
    long me(@AuthenticationPrincipal AuthUser user) {
        return user.id();
    }

    @GetMapping("/api/users/me/authorities")
    String authorities(@CurrentSecurityContext SecurityContext context) {
        return context.getAuthentication().getAuthorities().toString();
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/servlet/authentication/architecture.html'),

-- data/seed/concepts/security/authorize-http-requests.md
('URL별 인가 규칙 (authorizeHttpRequests)', 'security', 'JUNIOR',
 '`authorizeHttpRequests`는 요청 경로·HTTP 메서드마다 `permitAll`·`hasRole`·`authenticated` 같은 인가 규칙을 선언하는 Spring Security 설정이다. 규칙은 나열한 순서대로 보고 첫 일치만 적용한다.',
 '건물 입구의 출입 안내판처럼 "로비는 누구나, 사무실은 사원증, 서버실은 관리자만"을 적어 두는 설정이에요. 경비원은 안내판을 위에서부터 읽다가 처음 맞는 줄을 따라요.', '`authorizeHttpRequests`에 `requestMatchers("/api/admin/**").hasRole("ADMIN")`처럼 매처와 규칙을 나열하면 `AuthorizationFilter`가 선언 순서대로 비교해 처음 맞는 규칙으로 허용하거나 `AccessDeniedException`을 던진다.', '규칙을 우선순위 순서로 나열하고 `AuthorizationFilter`가 처음 맞는 규칙만 적용하므로, 규칙을 위에서부터 차례로 읽으면 결과를 알 수 있다. 대가로 규칙 목록은 선언한 순서대로 하나씩 검토되므로, 규칙 배치 순서를 개발자가 직접 맞춰야 한다.',
 '## 핵심
- 규칙 하나는 요청 매처(`requestMatchers(...)`, `anyRequest()`)와 인가 규칙의 쌍이다. `AuthorizationFilter`는 이 쌍을 선언한 순서대로 보고 처음 맞는 규칙만 요청에 적용한다.
- `permitAll`은 인가가 필요 없는 공개 엔드포인트, `denyAll`은 어떤 경우에도 허용하지 않는 규칙이다. 두 경우 모두 세션에서 `Authentication`을 꺼내지 않는다.
- `hasAuthority`는 일치하는 `GrantedAuthority`를 요구하고, `hasRole`은 `ROLE_`(또는 설정한 기본 접두어)를 붙여 주는 `hasAuthority`의 지름길이다.
- `requestMatchers`에는 경로 문자열 말고도 `HttpMethod`, `RegexRequestMatcher`, 직접 만든 `RequestMatcher`를 줄 수 있다.

## 주의
- 첫 일치만 쓰이므로, 문서 예처럼 `/endpoint` 규칙을 `/**`보다 먼저 두면 `/**`가 `/endpoint`에도 맞더라도 문제가 없다. 좁은 규칙을 위에, `anyRequest()`를 맨 끝에 두는 편이 좋다.
- 기본으로 모든 디스패처 타입(dispatcher type)을 인가하므로 `FORWARD`·`ERROR` 디스패치에서 미묘한 불일치로 뜻밖의 `AccessDeniedException`이 날 수 있다. 필요하면 `dispatcherTypeMatchers(FORWARD, ERROR).permitAll()`을 둔다.',
 '회사 건물 입구에 출입 안내판이 있다고 해 볼게요. "로비: 누구나", "서버실: 관리자만", "그 밖의 곳: 사원증 필요". 경비원은 위에서부터 읽다가 처음 맞는 줄대로 판단하고 그 아래 줄은 보지 않아요. 그래서 "그 밖의 곳" 줄이 맨 위에 있으면 서버실도 사원증만으로 들어가게 돼요. `authorizeHttpRequests`가 이 안내판이에요.

## 용어
- **인가(authorization)**: 누구인지 확인된 요청이 이 주소를 써도 되는지 판단하는 일이에요.
- **요청 매처**: "이 요청이 어떤 주소에 해당하는가"를 가려내는 조건이에요. `requestMatchers("/api/auth/**")`처럼 써요.
- **`permitAll`**: 누구나 들어올 수 있는 공개 주소라는 뜻이에요.
- **`authenticated`**: 로그인(인증)한 요청만 허용한다는 뜻이에요.
- **`hasRole`**: 관리자 같은 특정 역할이 있어야 허용한다는 뜻이에요.
- **`anyRequest`**: 위 줄들에 걸리지 않은 나머지 모든 요청이에요.

## 언제 보게 되나
AI가 만든 `SecurityConfig`에서 `.requestMatchers(...).permitAll()` 줄이 이어진 부분이 이 안내판이에요. 줄 순서와 마지막 `anyRequest()` 줄을 꼭 확인해 보세요.', '## 순서
1. 먼저 `AuthorizationFilter`가 `SecurityContextHolder`에서 `Authentication`을 꺼내는 `Supplier`를 만든다.
2. 그 `Supplier`와 `HttpServletRequest`를 `AuthorizationManager`에 넘기고, `AuthorizationManager`는 요청을 `authorizeHttpRequests`의 패턴과 맞춰 해당 규칙을 실행한다.
3. 인가가 거부되면 `AuthorizationDeniedEvent`가 발행되고 `AccessDeniedException`이 던져지며, `ExceptionTranslationFilter`가 이 예외를 처리한다.
4. 접근이 허용되면 `AuthorizationGrantedEvent`가 발행되고, `AuthorizationFilter`가 `FilterChain`을 이어 가 애플리케이션이 평소대로 처리한다.

## 왜 이 순서인가
`AuthorizationManager` API는 `Supplier<Authentication>`을 쓰므로, 요청이 항상 허용되거나 항상 거부되는 규칙에서는 `Authentication`을 조회하지 않아 요청이 더 빨라진다.

## 핵심
- `AuthorizationFilter`는 기본으로 Spring Security 필터 체인의 마지막에 있다. 그래서 인증 필터와 공격 방어 필터는 인가를 요구하지 않는다.
- 내가 만든 필터를 `AuthorizationFilter` 앞에 넣으면 그 필터도 인가를 요구하지 않는다.
- `AuthorizationFilter`는 요청마다뿐 아니라 디스패치(dispatch)마다 실행된다. 그래서 뷰로 포워드하거나 오류를 디스패치하면 원래 요청에 한 번, 그 디스패치에 한 번 해서 인가가 두 번 일어난다.

## 주의
- 규칙은 나열한 순서대로 처리되고 첫 일치만 적용되므로, `/api/**`를 `/api/admin/**`보다 먼저 두면 `/api/admin/**` 요청에도 `/api/**` 규칙이 적용되어 관리자 규칙은 쓰이지 않는다. 좁은 규칙을 먼저 두는 편이 좋다.', '## 설계 의도
Spring Security는 기본으로 모든 요청에 인증을 요구하지만, `HttpSecurity`를 쓰면 인가 규칙을 직접 선언해야 한다. 마지막 규칙을 `anyRequest().denyAll()`로 두면 규칙 목록이 허용 목록(allow list)이 되어, 새 경로에 규칙을 깜빡해도 열리지 않는다. 문서는 기본 거부를 건강한 보안 습관으로 본다.

## 다른 선택지
- 정적 리소스(static resource)는 필터 체인에서 무시하기보다 `permitAll`로 허용하는 편이 더 안전하다. 정적 리소스에도 보안 헤더를 써야 하는데, 무시된 요청에는 Spring Security가 헤더를 쓸 수 없기 때문이다. Spring Security 6부터는 인가 규칙이 필요할 때만 세션을 조회해 예전의 성능 대가도 사라졌다.
- `securityMatchers`는 주어진 `HttpSecurity`를 요청에 적용할지 정하고, `requestMatchers`는 그 요청에 적용할 인가 규칙을 정한다.
- 경로 변수와 현재 사용자를 비교하는 등 규칙이 복잡하면 `access(...)`로 직접 만든 `AuthorizationManager`를 쓴다.

## 위험
- `REQUEST` 디스패치에서 만든 보안 컨텍스트가 뒤 디스패치로 이어지더라도, 미묘한 불일치로 `FORWARD`·`ERROR` 디스패치에서 뜻밖의 `AccessDeniedException`이 날 수 있다.',
 'import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
class AuthorizationConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                // 뷰 포워드와 오류 응답 디스패치는 허용한다
                .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                // 위에서부터 처음 맞는 규칙 하나만 적용된다: 좁은 규칙을 먼저 둔다
                .requestMatchers("/api/auth/**", "/css/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN") // ROLE_ADMIN을 찾는다
                .requestMatchers(HttpMethod.DELETE, "/api/notes/**").hasAnyRole("USER", "ADMIN")
                .requestMatchers("/api/**").authenticated()
                // 위 규칙에 걸리지 않은 나머지는 모두 거부한다 (허용 목록)
                .anyRequest().denyAll());
        // 잘못된 순서 예: "/api/**" 규칙을 "/api/admin/**"보다 먼저 두면
        // 관리자 API도 로그인만으로 열린다
        return http.build();
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/servlet/authorization/authorize-http-requests.html'),

-- data/seed/concepts/security/csrf.md
('CSRF (사이트 간 요청 위조)', 'security', 'JUNIOR',
 'CSRF는 사용자가 로그인한 상태에서 공격자 사이트가 사용자 브라우저를 이용해 우리 서버로 원치 않는 요청(송금, 탈퇴)을 보내게 하는 공격이다. 브라우저가 쿠키를 자동으로 붙이기 때문에 생긴다.',
 '내가 은행 사이트에 로그인해 둔 사이, 다른 사이트가 내 브라우저를 몰래 시켜 "송금" 버튼을 누르게 하는 공격이에요. 서버는 진짜 내 화면에서 온 요청인지 확인하는 비밀 번호(토큰)로 막아요.', '스프링 시큐리티는 POST 같은 안전하지 않은 HTTP 메서드에 대해 CSRF 보호를 기본으로 켠다. `CsrfFilter`가 저장된 `CsrfToken`과 요청에 담긴 토큰을 비교하고, 틀리거나 없으면 `AccessDeniedException`으로 막는다.', 'CSRF 방어는 서버가 기대 토큰을 어디에 저장하고(세션·쿠키), 요청에서 어떻게 꺼낼지(헤더·파라미터)를 나눠 설계한다. BREACH 대비 무작위화와 지연 토큰이 기본이 되면서 SPA 연동에는 별도 설정이 필요해졌다.',
 '## 핵심
- 공격 조건: 인증 정보가 **쿠키로 자동 전송**되고, 서버가 요청 출처를 확인하지 않을 때.
- 방어:
  - CSRF 토큰: 서버가 준 임의 값을 요청 헤더·폼에 담아 보내게 하고 검증한다. 스프링 시큐리티는 기본으로 켜져 있다.
  - `SameSite` 쿠키 속성(Lax·Strict): 다른 사이트에서 시작된 요청에 쿠키를 붙이지 않는다.
  - 상태를 바꾸는 작업은 GET으로 만들지 않는다.

## CSRF를 꺼도 되는 경우
- 브라우저가 쿠키로 자동 인증하지 않는 API(예: `Authorization: Bearer` 헤더만 쓰고 JWT를 메모리에 보관)라면 CSRF 보호를 끌 수 있다.
- 단, Refresh 토큰처럼 **쿠키로 받는 엔드포인트가 있으면** 그 경로는 SameSite=Strict 등으로 따로 지킨다.

## 주의
- 예제 코드에 `csrf.disable()`이 있으면 서버의 인증 방식부터 확인한다. 세션·쿠키 인증을 쓰는 서버에서 끄면 바로 취약해진다.
- 시큐리티 6부터 CSRF 토큰은 요청마다 값을 가려서(XOR) 내보내고, 실제로 쓰일 때까지 만들지 않는다(지연 로딩). 그래서 Boot 2 시절 예제처럼 `CookieCsrfTokenRepository.withHttpOnlyFalse()` 한 줄만 넣으면 SPA에서 403이 난다. 공식 문서의 "Single-Page Applications" 절 구성을 따른다.',
 '편지 봉투에 찍는 "비밀 도장"을 떠올려 보세요. 우리 회사에서 보낸 서류에는 매번 회사만 아는 도장이 찍혀 있어요. 누군가 회사 이름만 적어서 가짜 서류를 보내도 도장이 없으니 바로 들통나죠. CSRF 토큰이 그 도장이에요.

## 용어
- **CSRF**: 사이트 간 요청 위조. 로그인된 브라우저를 이용해 사용자가 원하지 않은 요청을 보내게 하는 공격이에요.
- **CSRF 토큰**: 서버가 만든 임의의 값이에요. 진짜 화면에서만 알 수 있어서, 요청에 이 값이 맞게 들어 있는지로 진짜 요청을 가려요.
- **안전하지 않은 메서드**: POST처럼 서버 데이터를 바꾸는 요청 방식이에요.

로그인 기능이 있는 웹 서비스를 만들면 꼭 생각해야 하는 주제예요. AI가 만든 보안 설정에서 `csrf.disable()` 한 줄이 보이면, 우리 서비스가 끄더라도 괜찮은 구조인지 한 번 따져 보세요.', '## 핵심
- 기본 저장소는 `HttpSessionCsrfTokenRepository`로, 기대 토큰을 세션에 둔다.
- `CookieCsrfTokenRepository`는 토큰을 `XSRF-TOKEN` 쿠키에 쓰고, `X-XSRF-TOKEN` 헤더나 `_csrf` 파라미터에서 읽는다. 이 이름은 Angular에서 온 기본값이다.
- 토큰은 POST 같은 요청과, `<form>`의 숨은 `<input>`처럼 토큰을 화면에 그리는 요청에서 필요하다. JSON을 쓰는 JavaScript 앱은 헤더로 보내면 된다.

## 순서
1. `CsrfFilter`가 현재 요청에 CSRF 보호가 필요한지 판단한다. 필요 없으면 바로 다음 필터로 넘긴다.
2. 필요하면 `DeferredCsrfToken`에서 저장된 `CsrfToken`을 그제야 읽는다.
3. `CsrfTokenRequestHandler`가 클라이언트가 보낸 실제 토큰을 꺼낸다.
4. 두 값이 맞으면 진행하고, 틀리거나 없으면 `AccessDeniedHandler`로 넘긴다.

토큰 로딩을 2단계까지 미루는 이유는 보호가 필요 없는 요청에서 세션 접근 같은 비용을 아끼기 위해서다.

## 주의
- 스프링 시큐리티 6부터 `CsrfToken`은 요청마다 무작위성을 넣는다. 쿠키에 담긴 원래 값만 아는 SPA는 그대로 보내면 검증에 실패하므로 `csrf.spa()` 같은 SPA용 설정을 쓴다.
- 일부 경로만 빼려면 `ignoringRequestMatchers("/api/*")`처럼 범위를 좁혀 끈다.', '## 설계 의도
보호가 기본으로 켜져 있어 끄려면 코드로 명시해야 한다. 저장(`CsrfTokenRepository`)과 요청 처리(`CsrfTokenRequestHandler`)를 분리해, 세션·쿠키·직접 구현한 저장소를 바꿔 끼워도 검증 흐름은 같게 유지된다. 6에서 토큰 무작위화로 BREACH 공격을 막는 대신, 쿠키로 원래 값을 읽는 JavaScript 앱과의 연동이 복잡해졌다.

## 다른 선택지
- SPA: `csrf.spa()`(XML은 `<spa/>`)로 무작위화와 지연 토큰을 함께 고려한 구성을 쓴다.
- 여러 페이지 앱: 쿠키 대신 meta 태그나 응답 헤더로 토큰을 내보낼 수 있다. 다만 모든 엔드포인트에 적용되는 `@ControllerAdvice`로 내보내면 요청마다 토큰을 읽게 되어, 세션 저장소에서는 지연 토큰의 이점이 사라진다. 컨트롤러 계층은 필터 체인 뒤에 호출된다는 점도 기억한다.
- 브라우저 트래픽을 받지 않는 백엔드는 CSRF를 끌 수 있다고 문서가 안내한다.

## 위험
- 브라우저가 쓰는 서버에서 전체를 `disable()`하면 보호가 통째로 사라진다. 끌 필요가 있으면 경로 단위로 좁힌다.
- 본문에서 토큰을 읽으려고 `MultipartFilter`를 시큐리티 필터 앞에 두면, 누구나 서버에 임시 파일을 올릴 수 있다. 문서는 대부분 서버에서 영향이 작다고 보고 이 방식을 권하지만, 허용하는 위험을 알고 고른다.',
 '// JWT를 헤더로만 받는 API 서버
http.csrf(csrf -> csrf.disable())
    .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

// 세션·쿠키 인증 + SPA (시큐리티 6): 쿠키로 CSRF 토큰을 주고 헤더로 돌려받는다
http.csrf(csrf -> csrf
        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
        // 6의 기본 핸들러(XOR)는 쿠키 원문 값을 거부한다. 원문 값을 받는 핸들러로 바꾼다
        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()));
// 토큰은 지연 로딩이라 첫 요청에 쿠키가 없을 수 있다.
// 토큰을 한 번 읽어 주는 필터를 추가한다 (공식 문서 Single-Page Applications 절)
// 프론트: 상태를 바꾸는 요청마다 X-XSRF-TOKEN 헤더에 XSRF-TOKEN 쿠키 값을 담는다',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html'),

-- data/seed/concepts/security/exception-handling.md
('인증·인가 실패 응답 (AuthenticationEntryPoint·AccessDeniedHandler)', 'security', 'JUNIOR',
 '보안 필터에서 난 인증 실패는 AuthenticationEntryPoint가, 인가 실패는 AccessDeniedHandler가 응답으로 바꾼다. 둘을 직접 구현하면 401·403 응답을 API의 JSON 형식에 맞출 수 있다.',
 '건물 출입 관리와 같아요. 출입증이 없는 사람은 안내 데스크(AuthenticationEntryPoint)로 보내고, 출입증은 있지만 들어갈 수 없는 층이면 경비(AccessDeniedHandler)가 막아요.', 'ExceptionTranslationFilter는 AuthenticationException이나 미인증 사용자를 AuthenticationEntryPoint로, 인증된 사용자의 AccessDeniedException을 AccessDeniedHandler로 보내 HTTP 응답을 만든다.', '보안 예외를 필터 한 곳에서 응답으로 바꿔 컨트롤러가 인증·인가 실패를 몰라도 되게 한다. 대신 그 필터보다 앞이나 체인 밖에서 난 예외는 이 경로를 타지 않아 따로 다뤄야 한다.',
 '## 핵심
- `ExceptionTranslationFilter`가 뒤쪽 필터와 애플리케이션에서 던진 `AuthenticationException`·`AccessDeniedException`을 HTTP 응답으로 바꾼다.
- 사용자가 인증되지 않았거나 `AuthenticationException`이면 "인증 시작"으로 간다. `SecurityContextHolder`를 비우고, 요청을 `RequestCache`에 저장한 뒤, `AuthenticationEntryPoint`로 자격 증명을 요구한다.
- 인증은 됐는데 `AccessDeniedException`이면 `AccessDeniedHandler`가 처리한다.
- `AuthorizationFilter`나 메서드 보안(`@PreAuthorize`)이 던진 예외도 여기서 잡힌다.

## 주의
- 401(인증 필요)과 403(권한 없음)은 섞어 쓰기 쉽다. 보통 API는 EntryPoint에서 401, AccessDeniedHandler에서 403을 돌려주게 나눈다.
- 로그인하지 않은 사용자가 보호된 URL에 오면 `AccessDeniedException`이 나도 AccessDeniedHandler가 아니라 EntryPoint로 간다. 403 응답을 고치려고 Handler만 바꾸면 이 경우가 바뀌지 않는다.
- `ExceptionTranslationFilter`는 자기가 호출한 나머지 체인에서 나온 예외를 잡는다. 그보다 앞에 둔 JWT 필터에서 예외를 던지면 이 흐름으로 처리되는지 따로 확인한다.',
 '로그인이 필요한 API를 로그인 없이 부르거나, 일반 사용자가 관리자 API를 부르면 서버는 "안 돼요"라고 답해야 해요. 이때 어떤 모양으로 답할지 정하는 부품이 둘 있어요.

회사 건물을 떠올려 보세요. 출입증이 아예 없는 사람은 안내 데스크로 보내 "먼저 출입증을 받아 오세요"라고 해요. 출입증은 있지만 임원 층에 가려는 직원은 경비가 "이 층은 권한이 없어요"라고 막아요. 앞의 안내 데스크가 `AuthenticationEntryPoint`, 뒤의 경비가 `AccessDeniedHandler`예요.

## 용어
- **인증**: "누구인지" 확인하는 일이에요. 실패하면 보통 401로 답해요.
- **인가**: "이 일을 해도 되는지" 확인하는 일이에요. 실패하면 보통 403으로 답해요.
- **예외**: 프로그램이 "문제가 생겼다"고 알리는 신호예요.

프론트엔드가 401을 받으면 로그인 화면으로, 403을 받으면 "권한 없음" 안내로 보내는 경우가 많아요. 그래서 둘이 뒤섞이면 화면이 엉뚱하게 움직여요. AI가 만든 보안 설정에서 이 두 이름을 보면 각각 어떤 상태 코드를 돌려주는지 확인해 보세요.', '## 핵심
`ExceptionTranslationFilter`는 보안 필터 중 하나로, 기본 필터 순서에서 `AnonymousAuthenticationFilter` 뒤, `AuthorizationFilter` 앞에 있다. 하는 일은 `try`로 나머지 체인(`filterChain.doFilter`)을 호출하고, 그 안에서 보안 예외가 나오면 응답으로 바꾸는 것이다.

## 순서
1. 나머지 필터와 컨트롤러를 호출한다. 예외가 없으면 아무것도 하지 않는다.
2. 예외가 `AuthenticationException`이거나 사용자가 인증되지 않았으면 "인증 시작"을 한다. `SecurityContextHolder`를 비우고, 인증 성공 뒤 다시 보낼 수 있게 요청을 `RequestCache`에 저장하고, `AuthenticationEntryPoint`로 자격 증명을 요구한다(로그인 페이지로 보내거나 `WWW-Authenticate` 헤더를 보냄).
3. 그 밖의 `AccessDeniedException`이면 `AccessDeniedHandler`를 호출한다.

인증 여부를 먼저 보는 순서는 "아직 누구인지 모르는 사람"에게는 권한 없음보다 인증을 요구하는 편이 맞다는 판단으로 이해하면 된다.

## 주의
- 요청 저장이 필요 없는 API 서버라면 `NullRequestCache`로 저장을 끌 수 있다.
- 기본 응답에는 거부 이유가 없다. 401·403이 나면 스프링 시큐리티 로그를 먼저 본다.
- 예외를 던지는 필터는 `ExceptionTranslationFilter`보다 뒤에 있어야 이 처리를 받는다. 커스텀 필터 위치는 `addFilterBefore`·`addFilterAfter`로 정한다.', '인증·인가 실패를 `ExceptionTranslationFilter` 한 곳에서 번역하는 설계 덕분에 `AuthorizationFilter`와 메서드 보안은 예외만 던지면 되고, 응답 형식은 EntryPoint와 Handler 두 지점에서만 정한다. 컨트롤러가 보안 실패를 알 필요가 없다는 것이 얻는 점이다.

포기하는 것은 범위다. 이 필터는 자기가 감싼 `doFilter` 호출 안에서 나온 예외만 다룬다. 기본 순서에서 이 필터보다 앞에 있는 필터가 던진 예외는 이 경로 밖에 있다. JWT 필터를 인증 필터 근처(앞쪽)에 두는 흔한 구성에서는, 토큰 오류 때 필터가 직접 응답을 쓸지 예외를 던질지 정해 두고 실제 응답을 테스트로 확인한다.

또 하나의 선택은 요청 저장이다. 기본 `HttpSessionRequestCache`는 인증 시작 때 원래 요청을 세션에 저장해 로그인 뒤 되돌려 준다. 화면 로그인에는 편하지만, 무상태 API에는 필요 없는 세션 사용이 될 수 있어 `NullRequestCache`로 바꾸는 선택지가 있다.

필터를 `@Component`로 등록하면 서블릿 컨테이너와 스프링 시큐리티가 한 번씩, 다른 순서로 호출할 수 있다. 이 경우 `FilterRegistrationBean`의 `setEnabled(false)`로 컨테이너 등록을 끈다.',
 'import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.savedrequest.NullRequestCache;

@Configuration
class SecurityConfig {

    // 인증 없음·인증 실패 → 401
    @Bean
    AuthenticationEntryPoint jsonEntryPoint() {
        return (request, response, ex) ->
                writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "UNAUTHORIZED");
    }

    // 인증은 됐지만 권한 없음 → 403
    @Bean
    AccessDeniedHandler jsonAccessDeniedHandler() {
        return (request, response, ex) ->
                writeError(response, HttpServletResponse.SC_FORBIDDEN, "FORBIDDEN");
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, AuthenticationEntryPoint entryPoint,
            AccessDeniedHandler deniedHandler) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .requestCache(cache -> cache.requestCache(new NullRequestCache())) // API: 요청 저장 안 함
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(deniedHandler));
        return http.build();
    }

    private static void writeError(HttpServletResponse response, int status, String code)
            throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\\"code\\":\\"" + code + "\\"}");
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/servlet/architecture.html'),

-- data/seed/concepts/security/jwt.md
('JWT 기반 인증', 'security', 'SENIOR',
 'JWT는 클레임 집합(JWT Claims Set)을 JSON 객체로 표현하고 JWS(서명·MAC)나 JWE(암호화) 구조에 담아, 마침표로 구분한 base64url 부분들로 주고받는 토큰 형식이다. 발급자·대상·만료 같은 정보를 압축된 문자열로 전달하려고 쓴다.',
 'JWT는 "누가 발급했고, 누구 것이고, 언제까지 쓸 수 있는지"를 적은 쪽지에 위조 방지 도장을 찍어 둔 출입증 같은 거예요. 마침표로 나뉜 긴 문자열 모양으로 주고받아요.', 'JWT는 JOSE Header와 `iss`·`sub`·`aud`·`exp` 등을 담은 JWT Claims Set을 base64url로 인코딩한 부분들을 마침표로 이어 붙인 문자열이다. 헤더가 JWS용이면 클레임이 서명되거나 MAC되고, JWE용이면 암호화된다.', 'RFC 7519는 클레임 이름을 짧게 두어 표현을 압축(compact)하는 데 집중하고, 어떤 클레임을 필수로 할지는 애플리케이션이 정하게 남겨 둔다. 범용성을 얻은 대신 `aud`·`exp` 확인과 키 신뢰 같은 검증 규칙은 쓰는 쪽이 직접 챙겨야 한다.',
 '## 핵심
- JWT는 JOSE Header와 JWT Claims Set으로 이루어지고, JOSE Header는 클레임 집합에 어떤 암호 연산을 적용했는지 나타낸다.
- JWT는 마침표(`.`)로 구분한 URL-safe 부분들의 나열이고, 각 부분은 base64url로 인코딩한 값이다.
- 등록 클레임은 `iss`(발급자)·`sub`(주체)·`aud`(대상)·`exp`(만료 시각)·`nbf`(이 시각 전 사용 금지)·`iat`(발급 시각)·`jti`(토큰 식별자)이고, 모두 쓸지 말지 고를 수 있는 선택 사항(OPTIONAL)이다.
- `exp`·`nbf`·`iat` 값은 NumericDate, 곧 1970-01-01T00:00:00Z UTC부터 센 초 수다.

## 주의
- 현재 시각이 `exp`보다 앞서야 토큰을 받아들일 수 있다. 시계 차이(clock skew)를 감안해 몇 분 이내의 작은 여유(leeway)를 둘 수 있다.
- `aud`가 있는데 처리하는 쪽을 나타내는 값이 그 안에 없으면 토큰을 거부해야 한다.
- `alg`가 `none`인 Unsecured JWT는 서명 값이 빈 문자열이다. 암호로 보호되지 않은 JWT 내용은 신뢰 판단(trust decision)의 근거로 쓰지 않는다.',
 '축제장 입구에서 팔찌를 받는다고 해 볼게요. 팔찌에는 "어느 본부가 발급했는지", "누구 것인지", "언제까지 유효한지"가 적혀 있고, 위조를 막는 도장이 찍혀 있어요. JWT가 이 팔찌이고, 적힌 항목이 클레임, 도장이 서명이에요.

## 용어
- **클레임**: 토큰에 담긴 정보 한 조각이에요. 이름과 값의 쌍으로 적어요.
- **JWT Claims Set**: 클레임들을 모아 둔 JSON 객체예요.
- **JOSE Header**: 이 토큰에 서명을 했는지, 암호화를 했는지 같은 처리 방식을 적어 둔 부분이에요.
- **base64url**: JWT의 각 부분을 URL에 넣어도 안전한 글자로 바꾸는 인코딩이에요.
- **`exp`**: 이 시각부터는 토큰을 받아 주면 안 되는 만료 시각이에요.

## 언제 보게 되나
AI가 만든 로그인 코드에서 마침표로 나뉜 긴 문자열이 요청과 함께 오가면 JWT일 가능성이 커요. 처음에는 그 안의 `exp`(만료)와 `iss`(발급자)가 어떻게 쓰이는지부터 살펴보세요.', '## 핵심
- JOSE Header가 JWS용이면 JWT Claims Set이 JWS Payload가 되어 서명이나 MAC이 붙고, JWE용이면 Claims Set이 JWE로 암호화된다.
- `iss`는 토큰을 발급한 주체(principal)를, `sub`는 토큰이 말하는 대상 주체를 나타내며 둘 다 대소문자를 구분하는(case-sensitive) StringOrURI 값이다. `sub`는 발급자 안에서 고유하거나 전역에서 고유해야 한다. `aud`는 보통 문자열 배열이고, 대상이 하나면 문자열 하나로 써도 된다.
- `jti`는 토큰마다 겹치지 않게 붙이는 고유 식별자(unique identifier)로, 같은 JWT가 다시 쓰이는 재전송(replay)을 막는 데 쓸 수 있다.
- `iat`는 발급 시각이라 토큰의 나이(age), 곧 발급 뒤 얼마나 지났는지 판단하는 데 쓸 수 있다.

## 순서
1. 마침표로 나뉜 부분 중 JOSE Header를 base64url로 풀어 JWS인지 JWE인지, 어떤 연산이 적용됐는지 본다.
2. 서명(또는 MAC)이나 암호화를 확인한다. 이때 쓰는 키는 토큰의 발급자(`iss`)가 통제하는 키임을 확인할 수 있어야 한다.
3. 그다음 Claims Set에서 `nbf`·`exp`로 지금 처리해도 되는 시간인지, `aud`로 내가 대상인지를 확인한다.

JWT 내용은 암호로 보호되고 판단에 필요한 맥락과 묶이기 전까지는 신뢰 판단에 쓸 수 없다. 그래서 클레임을 읽고 판단하기 전에 보호 여부부터 확인한다.

## 주의
- `nbf`는 그 시각 "전"에는 받아들이면 안 되는 시각이라, 현재 시각이 `nbf`와 같거나 그 뒤여야 한다.
- 직접 만든 클레임 이름은 레지스트리에 등록하거나 충돌에 강한 이름으로 지어 공개 클레임으로 쓴다. 발급자와 수신자가 합의한 비공개 클레임으로 쓸 수도 있다.', '## 설계 의도
등록 클레임은 모두 선택 사항이고 RFC는 쓸모 있는 클레임의 출발점만 준다. 어떤 클레임이 필수인지는 JWT를 쓰는 애플리케이션(application)이 정하고, 클레임 처리(processing) 방식도 대개 애플리케이션마다 다르다. 이름이 세 글자로 짧은 것도 표현을 압축하려는 목표 때문이다.

## 다른 선택지
- 클레임을 서명만 할지(JWS) 암호화할지(JWE) 고를 수 있고, JWT를 다른 JWS나 JWE로 한 번 더 감싸 Nested JWT를 만들 수도 있다.
- 암호화된 JWT에서 복호화 전에 `iss`·`sub`·`aud`를 봐야 한다면 이 클레임을 헤더 파라미터로 복제할 수 있다. 받는 쪽은 복제된 값이 Claims Set의 값과 같은지 확인해야 한다.
- JWT를 담은 바깥 구조에 서명하는 식으로 다른 수단이 보호를 맡는다면 서명·암호화 없이 `alg`가 `none`인 Unsecured JWT를 쓸 수 있다.

## 위험
- Unsecured JWT는 서명 값이 빈 문자열이라 내용이 보호되지 않는다. 바깥 보호 수단이 없는 경로에서 `alg: none` 토큰을 받아 주면, 보호되지 않은 내용으로 신뢰 판단을 하는 셈이다.
- 비대칭 개인 키와 대칭 비밀 키를 지키는 일은 JWT를 다루는 쪽이 풀어야 할 보안 문제다.
- 발급자가 여럿이면 `jti` 값이 발급자 사이에서도 겹치지 않게 해야 한다.',
 '// 요청
GET /api/users/me
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIiwicm9sZSI6IlVTRVIiLCJleHAiOjE3OTk5OTk5OTl9.서명

// 필터에서 검증
String token = resolveBearer(request);
if (token != null && jwtTokenProvider.isValid(token)) {
    long userId = jwtTokenProvider.getUserId(token);
    Authentication auth = new UsernamePasswordAuthenticationToken(
            new AuthUser(userId), null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
    SecurityContextHolder.getContext().setAuthentication(auth);
}',
 'PUBLISHED', 'SEED', 'https://www.rfc-editor.org/rfc/rfc7519'),

-- data/seed/concepts/security/method-security.md
('메서드 보안 (@PreAuthorize)', 'security', 'JUNIOR',
 '메서드 보안은 요청 수준에 더해 메서드 수준에서도 인가를 모델링하는 기능으로, 메서드에 `@PreAuthorize`를 붙이면 메서드 호출 전에 권한을 검사한다. SpEL 식으로 역할뿐 아니라 파라미터 값까지 조건으로 쓸 수 있다.',
 '건물 입구 경비원 말고, 중요한 방 문 앞마다 따로 서 있는 경비원이에요. 메서드 위에 "관리자만" 같은 표시를 붙이면, 그 메서드가 실행되기 직전에 자격을 확인해요.', '`@EnableMethodSecurity`를 켜면 `@PreAuthorize`·`@PostAuthorize` 등이 동작한다. `@PreAuthorize`는 메서드 호출 전에, `@PostAuthorize`는 `returnObject`를 돌려주기 직전에 SpEL 식을 평가한다.', '메서드 보안은 메서드 파라미터와 반환값이 인가 판단에 들어가는 세밀한 규칙을 메서드 곁에 두게 한다. 대신 규칙이 코드 곳곳에 흩어지고 SpEL 문자열이라 컴파일 검사를 받지 못한다.',
 '## 핵심
- `@EnableMethodSecurity`로 켠다. 예전 `@EnableGlobalMethodSecurity`는 이제 사용 중단되었고 옮기기가 권장된다.
- `@PreAuthorize("hasRole(''ADMIN'')")`: 관리자만 호출할 수 있다.
- `@PreAuthorize("#userId == authentication.principal.id")`: 메서드 파라미터가 들어간 식을 평가해 `#userId`를 로그인 사용자와 비교한다.
- 실패하면 인터셉터가 `AccessDeniedException`을 던지고, `ExceptionTranslationFilter`가 이를 잡아 403 상태 코드로 응답한다.

## URL 규칙과 비교
- 메서드 수준 인가와 요청 수준 인가 중 무엇을 더 쓸지는 어느 정도 취향 문제이고, 가장 큰 차이는 인가 규칙을 어디에 둘지다.
- 메서드 보안은 서비스 계층에서 보안을 강제하거나, 메서드 파라미터·반환값이 판단에 들어가는 세밀한 인가 로직에 알맞다.
- 소유자 확인(내 글만 수정)처럼 DB 조회가 필요한 검사는 Service 코드나 커스텀 빈 호출(`@bean.check(...)`)로 하기도 한다.

## 주의
- 어노테이션 방식에서는 어노테이션이 없는 메서드는 보호되지 않으므로, `HttpSecurity`에 모든 요청을 받는 규칙(catch-all rule)을 함께 두기를 권한다.
- SpEL은 문자열이라 오타를 컴파일 때 잡지 못할 수 있다. 테스트로 확인한다.',
 '박물관을 떠올려 보세요. 입구에서 표를 확인하는 경비원(URL 규칙)이 있지만, 귀중품 보관실 문 앞에는 "직원만 출입"이라는 경비원이 따로 있어요. 어느 복도로 돌아오든 그 방에 들어가려면 결국 문 앞 경비원을 지나야 하죠. 메서드 보안이 그 문 앞 경비원이에요.

## 용어
- **메서드 보안**: 클래스의 메서드 하나하나에 권한 조건을 붙이는 방식이에요.
- **`@PreAuthorize`**: "실행하기 전에 이 조건을 확인해"라는 표시예요.
- **`@PostAuthorize`**: "실행한 뒤 결과를 돌려주기 전에 확인해"라는 표시예요. 결과가 내 것인지 볼 때 써요.
- **SpEL**: `hasRole(''ADMIN'')`처럼 따옴표 안에 쓰는 스프링의 작은 조건식 언어예요.

AI가 만든 서비스 클래스에서 메서드 위에 `@PreAuthorize(...)`가 보이면 이 기능이에요. 권한이 없으면 메서드가 아예 실행되지 않고 접근 거부 오류가 나요.', '## 핵심
- `@EnableMethodSecurity`는 `@PreAuthorize`·`@PostAuthorize`·`@PreFilter`·`@PostFilter`를 기본으로 켠다. 예전 `@EnableGlobalMethodSecurity`를 쓰고 있다면 `@EnableMethodSecurity`로 옮기기를 권한다.
- `@PreAuthorize("hasAuthority(''db'') and hasRole(''ADMIN'')")`처럼 조건을 조합하고, `@authz.decide()`처럼 빈 메서드를 부를 수 있다.
- 메서드 파라미터는 SpEL에서 `#이름`으로 참조하고, 이름은 `DefaultSecurityParameterNameDiscoverer`가 찾는다. Spring Data의 `@Param("n")`이 붙어 있으면 그 값을 이름으로 써서 `#n == authentication.name`처럼 비교한다.
- `@PreAuthorize`는 클래스·인터페이스 수준에도 둘 수 있고, `@IsAdmin` 같은 메타 어노테이션(meta annotation)으로 묶을 수 있다.

## 순서
1. 메서드 호출이 들어오면 인가 매니저가 `MethodSecurityExpressionHandler`로 SpEL 식을 파싱한다.
2. `Supplier<Authentication>`과 `MethodInvocation`을 담은 `MethodSecurityExpressionRoot`로 평가 컨텍스트(`EvaluationContext`)를 만든다.
3. 평가가 통과하면 Spring AOP가 메서드를 호출한다. 실패하면 인터셉터가 `AuthorizationDeniedEvent`를 발행하고 `AccessDeniedException`을 던진다.
4. `@PostAuthorize`가 있으면 `returnObject`로 결과를 검사한 뒤 돌려준다.

`Authentication`을 Supplier로 받는 이유는 실제로 필요할 때까지 조회를 미루기 위해서다. 이 지연 조회는 `@EnableGlobalMethodSecurity` 대신 `@EnableMethodSecurity`를 쓸 때 자동으로 적용된다.

## 주의
- 문서처럼 `@WithMockUser(roles="ADMIN")` 테스트로 인가 규칙이 지켜지는지 확인하기를 권한다: 허용 역할은 통과하고 다른 역할은 `AccessDeniedException`이 나는지 본다.', '## 설계 의도
`@PreAuthorize`·`@PostAuthorize`에 SpEL 식을 쓰면 스프링 시큐리티가 알맞은 `AuthorizationManager` 인스턴스를 만들어 준다. `@EnableMethodSecurity`는 메타데이터 소스·결정 매니저·투표자(voter) 대신 단순해진 `AuthorizationManager` API를 쓴다. 어노테이션은 편의 계층이고, 필요하면 그 아래를 직접 다룰 수 있다.

## 다른 선택지
- `@EnableMethodSecurity(prePostEnabled = false)`로 기본 advisor를 끄고, `AuthorizationManagerBeforeMethodInterceptor.preAuthorize(...)`로 직접 만든 매니저를 등록할 수 있다.
- 어노테이션 없이 AspectJ 포인트컷(`execution(* com.mycompany.*Service.*(..))`)에 `hasRole("USER")`를 걸어 서비스 전체를 한 번에 보호할 수 있다. 규칙이 한곳에 모이지만 메서드를 읽어서는 규칙이 보이지 않는다.
- pre·post 어노테이션용 `AuthorizationManager` 인스턴스 생성을 직접 제어하려면 커스텀 `AuthorizationManagerFactory`를 만든다. 예를 들어 모든 역할 검사에 ADMIN 허용을 더한다.
- `@AuthorizeReturnObject`는 반환 객체의 메서드에도 인가를 이어 붙인다.

## 위험
- `@PostAuthorize`는 메서드가 반환된 뒤 검사하므로, 데이터베이스 쓰기를 하는 클래스에는 권장되지 않는다. 실행 자체가 부수 효과를 남기는 메서드에는 맞지 않는다.
- 메타 어노테이션 템플릿(`hasRole(''{value}'')`)은 편하지만, 값이 식 안에 그대로 들어가므로 호출부에서 넘기는 문자열을 정해 둔 값으로만 쓴다.',
 '@Configuration
@EnableMethodSecurity
public class MethodSecurityConfig { }

@Service
public class AdminConceptService {

    @PreAuthorize("hasRole(''ADMIN'')")
    public void publish(long conceptId) {
        conceptMapper.updateStatus(conceptId, Status.PUBLISHED);
    }
}

@PreAuthorize("#userId == authentication.principal.id")
public ProfileResponse getMyProfile(long userId) { ... }',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/servlet/authorization/method-security.html'),

-- data/seed/concepts/security/oauth2-login.md
('OAuth2 소셜 로그인', 'security', 'SENIOR',
 'OAuth 2.0 로그인은 "이 사람이 누구인가"를 구글·깃허브 같은 제공자가 확인하게 하고, 우리 서버는 제공자가 돌려준 인가 코드로 토큰과 사용자 정보를 받아 우리 회원과 연결하는 방식이다. 우리 DB에 그 사용자의 비밀번호를 둘 필요가 없다.',
 '우리 서비스가 회원을 직접 확인하지 않고, 구글 같은 큰 서비스가 "이 사람 맞아요"라고 확인해 준 결과를 믿고 들여보내는 방식이에요. 사용자는 새 비밀번호를 만들지 않고 쓰던 계정으로 바로 들어올 수 있어요.', '`spring.security.oauth2.client.registration.<id>`에 client-id·client-secret을 적으면 부트가 `ClientRegistration`을 만든다. `oauth2Login()`을 켜면 `/oauth2/authorization/<id>`로 로그인을 시작하고, 제공자가 `/login/oauth2/code/<id>`로 돌려보낸 요청을 처리한다.', '사용자 인증을 제공자에게 넘기는 대신, 우리는 redirect URI·제공자 주소·식별자 속성을 정확히 맞추고, 제공자 계정을 우리 회원과 우리 토큰 체계에 잇는 부분을 책임진다. 스프링은 흔한 제공자의 기본값과 자동 구성으로 앞부분의 부담을 줄여 준다.',
 '## 핵심
- 한 번의 로그인은 다섯 걸음이다. ① 서버가 브라우저를 제공자의 인가 주소로 보낸다 ② 사용자가 제공자에서 로그인하고 동의한다 ③ 제공자가 인가 코드를 붙여 우리 redirect URI로 돌려보낸다 ④ 서버가 코드를 토큰으로 바꾸고 그 토큰으로 사용자 정보를 받는다 ⑤ 받은 정보를 우리 회원과 연결한다.
- 스프링 시큐리티에서는 `oauth2Login()`이 ①·③·④를 맡는 필터를 건다. 제공자 하나의 설정은 `ClientRegistration` 하나에 담기고, 스프링 부트에서는 `spring.security.oauth2.client.registration.<id>` 속성으로 만든다.
- 구글·깃허브·페이스북·X는 인가·토큰·사용자 정보 주소가 `CommonOAuth2Provider`에 이미 들어 있어 client-id와 client-secret만 적으면 된다. Okta도 이 목록에 있지만 회사마다 주소가 달라 주소는 직접 적는다. 카카오·네이버처럼 목록에 없는 곳도 `provider.<id>` 아래에 주소들을 직접 적는다.
- 바이브노트는 지금 이메일·비밀번호로 로그인하고, Access JWT는 메모리에, Refresh 토큰은 `HttpOnly` 쿠키에 둔다. 소셜 로그인을 붙인다면 ⑤ 뒤에 이 두 토큰을 똑같이 발급하는 연결 고리를 직접 만들어야 한다.

## 주의
- client-secret은 우리 서버만 아는 값이다. 환경변수로 넣고 저장소·프론트 코드에는 두지 않는다.
- 서버가 인가 요청에 담아 보내는 redirect URI가 제공자 콘솔에 등록한 주소와 맞지 않으면 제공자가 돌려보내기를 거부한다. 구글처럼 완전히 같아야 받아 주는 곳이 많으니 스킴·포트·경로까지 맞춘다.
- 로그인 뒤 우리 토큰을 `?token=...` 같은 URL 쿼리로 프론트에 넘기면 브라우저 기록·서버 로그에 남는다. 쿠키로 넘기고 프론트가 API로 받아 가게 한다.
- 이메일이 같다는 이유만으로 기존 바이브노트 계정에 자동으로 붙이지 않는다. 제공자가 그 이메일을 확인했는지 보고, 가능하면 사용자가 직접 연결하게 한다.',
 '공연장 입장을 떠올려 보세요. 공연장 직원이 관객의 신분증을 하나하나 검사하지 않고, 예매 사이트에서 본인 확인을 마친 관객에게 입장 팔찌를 채워 줘요. 공연장이 우리 서비스, 예매 사이트가 구글이나 깃허브, 팔찌가 우리 서비스의 로그인 토큰이에요.

바이브노트는 지금 이메일과 비밀번호로 가입하고 로그인해요. 여기에 "깃허브로 계속하기" 버튼을 붙인다면 이 방식을 쓰게 돼요. 사용자는 비밀번호를 하나 더 외우지 않아도 되고, 우리 서버는 그 사람의 깃허브 비밀번호를 볼 일이 없어요.

## 용어
- **제공자**: 사용자를 대신 확인해 주는 외부 서비스예요. 구글, 깃허브, 카카오 같은 곳이에요.
- **Client ID·Client Secret**: 제공자 개발자 콘솔에 우리 앱을 등록하면 받는 아이디와 비밀 값이에요. 비밀 값은 서버만 알고 있어야 해요.
- **Redirect URI**: 사용자가 제공자에서 로그인을 마친 뒤 돌아올 우리 서비스 주소예요.
- **동의 화면**: "이 앱이 내 이메일을 봐도 될까요?"라고 제공자가 사용자에게 묻는 화면이에요.
- **인가 코드**: 제공자가 돌려보낼 때 붙여 주는 한 번 쓰는 쪽지예요. 서버가 이것을 토큰으로 바꿔요.

설정 파일에 `oauth2.client.registration`이 보이면, 제공자 콘솔에 적은 주소·값과 서버 설정이 같은지부터 확인해 보세요.', '## 설정 읽는 법
- `registration.<id>` 아래는 "우리 앱이 그 제공자에게 누구인가"다. client-id, client-secret, scope, redirect-uri가 여기 온다.
- `provider.<id>` 아래는 "그 제공자의 주소는 어디인가"다. `authorization-uri`, `token-uri`, `user-info-uri`, `user-name-attribute`, `jwk-set-uri`가 여기 온다.
- `<id>`가 `github`처럼 `CommonOAuth2Provider` 이름과 같으면(대소문자 무관) provider 절이 없어도 된다. 깃허브 OAuth 앱을 개발용·운영용으로 따로 만들어 등록 이름을 `github-dev`·`github-prod`로 나눴다면 이름으로는 기본값을 찾지 못하므로, 각 등록에 `provider: github`를 적는다.

## 순서
로컬에서 깃허브 로그인을 확인하는 흐름이다.
1. 깃허브 개발자 설정에서 OAuth 앱을 만들고, 돌아올 주소로 `http://localhost:8080/login/oauth2/code/github`을 적는다. 기본 템플릿 `{baseUrl}/login/oauth2/code/{registrationId}`를 채운 값이다.
2. 받은 값을 환경변수로 넣고 `application.yml`에서 `${...}`로 읽는다.
3. 브라우저에서 `/oauth2/authorization/github`로 가면 깃허브 로그인 화면으로 넘어간다.
4. 동의 후 1번 주소로 돌아오면 필터가 코드를 토큰으로 바꾸고 사용자 정보를 받아 로그인 성공 처리로 넘긴다.

1번에 등록한 주소와 서버가 3번에서 깃허브에 알려 주는 주소가 다르면, 깃허브는 로그인 대신 redirect URI 오류를 보여 준다.

## 주의
- 서버가 프록시나 로드 밸런서 뒤에 있으면 `{baseUrl}`이 내부 주소로 채워질 수 있다. 바깥 주소가 들어가는지 확인하고, 스프링 부트라면 `server.forward-headers-strategy` 설정을 살펴본다.
- 깃허브에서 이메일을 비공개로 둔 사용자는 사용자 정보 응답의 `email`이 비어 있을 수 있다. 회원 연결 키를 이메일로 잡지 말고 제공자 이름과 제공자 쪽 사용자 id 조합으로 잡는다.', '## 설계 의도
설정을 "제공자마다 같은 값"과 "앱마다 다른 값"으로 나눈 구조다. 큰 제공자의 엔드포인트 주소는 어느 앱에서나 같으므로 스프링이 `CommonOAuth2Provider`에 상수로 들고 있고, 개발자는 앱마다 다른 client-id·secret만 넣는다. 제공자가 표준 메타데이터를 공개한다면 `issuer-uri` 하나만 적어도 된다. 앱이 시작할 때 그 주소의 공개 설정 문서를 읽어 나머지 주소를 채우므로, 그 순간 제공자에 접속할 수 있어야 한다.

## 자동 구성과 내 설정
- 스프링 부트 4는 이 일을 두 자동 구성으로 나눈다. `OAuth2ClientAutoConfiguration`은 속성을 읽어 `ClientRegistrationRepository`와 `OAuth2AuthorizedClientService` 빈을 만든다. 서블릿 앱에서는 `OAuth2ClientWebSecurityAutoConfiguration`이 `oauth2Login()`을 켠 `SecurityFilterChain`을 더하는데, 앱에 `SecurityFilterChain` 빈이 하나도 없을 때만 그렇게 한다.
- 바이브노트는 `SecurityConfig`에 체인을 직접 정의했으므로 부트가 로그인 체인을 만들지 않는다. 등록 정보 빈은 속성만 있으면 그대로 생기니, 기존 체인에 `oauth2Login()`을 더하는 것으로 충분하다.
- 등록 정보를 속성 대신 코드로 관리하려면 `ClientRegistrationRepository` 빈을 직접 등록한다. 같은 타입의 빈이 있으면 부트는 속성으로 만드는 쪽을 건너뛴다.

## 무상태 JWT와 잇기
- 로그인 성공 처리기(`successHandler`)에서 `OAuth2AuthenticationToken`의 등록 id와 사용자 속성으로 회원을 찾거나 만들고, 이메일 로그인과 같은 방식으로 우리 토큰을 발급한다.
- `oauth2Login()`은 ①에서 만든 인가 요청(`state` 포함)을 기본 저장소 `HttpSessionOAuth2AuthorizationRequestRepository`로 HTTP 세션에 보관했다가 ③에서 대조한다. 바이브노트 체인처럼 세션 정책이 `STATELESS`여도 이 저장소는 세션을 만든다. 세션을 아예 없애려면 `AuthorizationRequestRepository`를 쿠키 기반으로 직접 구현해 `authorizationEndpoint`에 끼운다. 스프링이 기본으로 주는 쿠키 구현은 없다.

## 위험
- `user-name-attribute`는 사용자 정보에서 식별자로 쓸 속성이다. 구글 OpenID Connect는 `sub`, 깃허브는 `id`처럼 제공자마다 다르므로 바꿀 수 없는 값을 고른다. 표시 이름처럼 바뀌는 값을 고르면 같은 사람이 다른 회원이 된다.
- 계정 연결을 이메일로 자동 처리하면, 이메일을 확인하지 않는 제공자에서 남의 이메일로 가입한 공격자가 기존 계정을 가져갈 수 있다.',
 '# application.yml: 값은 환경변수로만 넣는다
spring:
  security:
    oauth2:
      client:
        registration:
          github:
            client-id: ${GITHUB_CLIENT_ID}
            client-secret: ${GITHUB_CLIENT_SECRET}
            scope: read:user, user:email

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

@Configuration
class SocialLoginConfig {

    // 바이브노트처럼 체인이 이미 있다면 새 체인을 만들지 말고, 기존 체인에 .oauth2Login(...) 줄만 더한다
    @Bean
    SecurityFilterChain socialLoginChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                        .requestMatchers("/oauth2/**", "/login/oauth2/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2Login(oauth -> oauth.successHandler(linkMemberAndIssueTokens()));
        return http.build();
    }

    // 제공자 확인이 끝난 뒤: 우리 회원과 연결하고 우리 토큰을 발급한다
    AuthenticationSuccessHandler linkMemberAndIssueTokens() {
        return (request, response, authentication) -> {
            OAuth2AuthenticationToken token = (OAuth2AuthenticationToken) authentication;
            String provider = token.getAuthorizedClientRegistrationId(); // "github"
            OAuth2User user = token.getPrincipal();
            Object providerUserId = user.getAttribute("id"); // 깃허브의 바뀌지 않는 사용자 번호
            // 1) (provider, providerUserId)로 회원을 찾거나 새로 만든다
            // 2) Refresh 토큰은 HttpOnly 쿠키로 내려주고, Access JWT는 프론트가 /api/auth/refresh로 받아 간다
            response.sendRedirect("/login/complete?provider=" + provider);
        };
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/servlet/oauth2/login/core.html'),

-- data/seed/concepts/security/password-encoder.md
('비밀번호 해싱 (PasswordEncoder)', 'security', 'BEGINNER',
 '비밀번호는 되돌릴 수 없고 일부러 느린 해시(BCrypt 등)로 바꿔 저장하고, 로그인할 때는 입력값을 같은 방식으로 다시 계산해 맞춰 본다. 스프링 시큐리티에서는 `PasswordEncoder`의 `encode`와 `matches`가 이 두 일을 맡는다.',
 '비밀번호를 그대로 적어 두지 않고, 다시는 원래대로 되돌릴 수 없는 모양으로 바꿔 저장하는 방법이에요. 로그인할 때는 입력한 비밀번호도 똑같이 바꿔 본 뒤 결과가 맞는지 확인해요.', '가입 때 `passwordEncoder.encode(raw)`를 저장하고, 로그인 때 `matches(raw, stored)`로 확인한다. BCrypt는 솔트를 결과에 함께 담으므로 문자열 비교로는 확인할 수 없고, 여러 알고리즘을 섞어 쓰려면 `{bcrypt}` 같은 접두어를 붙이는 `DelegatingPasswordEncoder`를 쓴다.', '일부러 느린 적응형 해시로 유출 뒤의 대입 공격 비용을 높이는 대신, 로그인마다 CPU 비용을 치른다. 알고리즘 교체를 위해 저장값에 알고리즘 표시를 남기고, 느린 비교가 만드는 응답 시간 차이로 회원 존재가 드러나지 않게 설계해야 한다.',
 '## 핵심
- 가입할 때 `encode(원문)`의 결과만 DB에 넣고, 로그인할 때 `matches(입력값, 저장값)`으로 확인한다. 해시를 원문으로 되돌리는 메서드는 없다.
- BCrypt 결과는 `$2a$10$`로 시작하는 60자 문자열이다. 알고리즘 버전, 비용(10), 무작위 솔트, 해시가 한 문자열에 같이 들어 있어서, 같은 비밀번호도 저장할 때마다 다른 값이 나온다.
- 그래서 `equals`로 비교하거나 `WHERE password_hash = ?`로 회원을 찾을 수 없다. 이메일로 회원을 먼저 찾고 `matches`로 확인한다.
- 느린 것이 목적이다. BCrypt는 비용 값이 1 오를 때마다 계산 시간이 두 배가 되어, 해시가 유출돼도 하나씩 대입해 보는 공격이 비싸진다.
- 바이브노트는 `BCryptPasswordEncoder`를 빈으로 등록해 가입·로그인·비밀번호 변경에 쓴다.

## 주의
- MD5·SHA-256을 한 번 거친 값은 그래픽 카드로 초당 수십억 개를 계산할 수 있어 비밀번호 저장에 쓰지 않는다.
- 비밀번호가 로그에 남지 않게 한다. 자바 record의 자동 `toString()`은 모든 필드를 출력하므로, 로그인 요청 객체를 통째로 로그에 찍으면 비밀번호도 찍힌다.',
 '달걀 프라이를 떠올려 보세요. 날달걀을 프라이로 만들기는 쉽지만, 프라이를 날달걀로 되돌릴 수는 없어요. 그래도 "이 달걀로 부친 게 맞나?"는 같은 방법으로 하나 더 부쳐 보면 알 수 있죠. 비밀번호 해싱이 이래요. 서버는 부쳐 놓은 결과만 보관하고, 로그인할 때 입력한 비밀번호를 같은 방법으로 부쳐 맞춰 봐요.

바이브노트 회원 정보에도 비밀번호 칸에는 `$2a$10$`로 시작하는 알 수 없는 글자 60개만 들어 있어요. 관리자도 원래 비밀번호를 알 수 없어서, 비밀번호를 잊으면 "찾기"가 아니라 "새로 정하기"를 해야 해요.

## 용어
- **해시**: 값을 정해진 규칙으로 바꾼 결과예요. 원래 값으로 되돌리기 어렵게 만들어요.
- **단방향**: 바꾸기는 쉽고 되돌리기는 사실상 불가능하다는 뜻이에요.
- **솔트**: 해시할 때 섞는 무작위 값이에요. 같은 비밀번호라도 결과가 매번 달라지게 해요.
- **BCrypt**: 일부러 느리게 만든 비밀번호 전용 해시 방식이에요.

회원가입이나 로그인 코드를 볼 때 비밀번호를 그대로 DB에 넣거나 `equals`로 비교하는 부분이 있다면, 반드시 고쳐야 할 곳이에요.', '## 순서
1. **가입**: `encode(request.password())`의 결과를 회원 행의 해시 칸에 저장한다.
2. **로그인**: 이메일로 회원을 찾고 `matches(입력값, 저장된 해시)`로 확인한다. 저장값 안의 솔트와 비용을 꺼내 입력값을 같은 조건으로 다시 계산한다.
3. **비밀번호 변경**: 현재 비밀번호를 `matches`로 확인하고, 새 비밀번호를 `encode`해서 바꿔 넣는다.

## 핵심
- 등록 방법은 두 가지다. `new BCryptPasswordEncoder()`는 `$2a$...`만 만들고 읽는다. `PasswordEncoderFactories.createDelegatingPasswordEncoder()`는 `{bcrypt}$2a$...`처럼 알고리즘 이름을 앞에 붙여 저장하고, 읽을 때 그 이름을 보고 맞는 인코더에 넘긴다.
- 비용 값은 `new BCryptPasswordEncoder(12)`처럼 생성자로 정한다. 인자를 주지 않으면 10이다. 운영 서버에서 `encode` 한 번에 걸리는 시간을 재 보고 정한다.
- BCrypt는 입력의 앞 72바이트까지만 쓴다. 스프링 시큐리티 7의 `BCryptPasswordEncoder`는 72바이트를 넘는 비밀번호를 `encode`하면 `IllegalArgumentException`을 던진다. 한글은 UTF-8에서 글자당 3바이트라 25자면 넘으므로, 가입 요청 검증에서 바이트 길이 상한을 먼저 확인해 입력 오류로 돌려준다.

## 주의
- 지금처럼 접두어 없는 `$2a$...` 해시가 쌓인 상태에서 빈을 `DelegatingPasswordEncoder`로 바꾸면, 기존 회원 로그인이 `matches`에서 `IllegalArgumentException`으로 실패한다. 접두어가 없는 해시를 어느 인코더에 넘길지 정해 두지 않았기 때문이다. 스프링 시큐리티 7에서는 아래 문장으로 시작하는 메시지가 나온다. 6.3 이하 버전을 다룬 글에서 보이는 `There is no PasswordEncoder mapped for the id "null"`도 같은 원인이다.

```text
Given that there is no default password encoder configured, each password must have a password encoding prefix.
```

- 해결은 `setDefaultPasswordEncoderForMatches(new BCryptPasswordEncoder())`로 "접두어가 없으면 BCrypt로 읽어라"를 지정하는 것이다. 새로 저장하는 값에는 `{bcrypt}`가 붙고, 옛 값도 계속 확인된다. 오류 메시지가 함께 권하는 `{noop}` 접두어는 평문 비교라서 운영 데이터에 쓰지 않는다.', '## 설계 의도
하드웨어는 계속 빨라지므로 고정된 해시는 시간이 지나면 약해진다. 그래서 비용을 올릴 수 있는 적응형 함수를 쓰고, 저장값에 알고리즘 표시를 함께 두어 새 비밀번호는 새 방식으로, 옛 비밀번호는 옛 방식으로 확인할 수 있게 했다. 느린 비교를 요청마다 돌릴 수는 없으므로, 로그인 한 번에 비밀번호를 확인하고 이후 요청은 세션이나 토큰 같은 짧은 자격 증명으로 처리한다. 바이브노트가 로그인 때만 BCrypt를 돌리고 이후 요청은 Access JWT로 확인하는 것도 같은 구조다.

## 다른 선택지
고르는 기준은 "공격자의 장비에서 무엇을 비싸게 만들 것인가"다.
- **Argon2**: 계산 한 번에 큰 메모리를 요구한다. 코어는 많지만 코어당 메모리가 적은 그래픽 카드로 대량 대입하기가 BCrypt보다 어렵다. 스프링의 `Argon2PasswordEncoder`는 BouncyCastle 의존성을 따로 추가해야 쓸 수 있다.
- **SCrypt**: Argon2보다 먼저 나온 메모리 요구형 함수다. 스프링 구현은 이것도 BouncyCastle을 쓴다.
- **PBKDF2**: 메모리 요구는 없지만, 미국 정부 암호 모듈 인증(FIPS 140)을 받아야 하는 공공·금융 시스템에서 허용되는 방식이라 그런 곳에서 고른다.
- 스프링 시큐리티 7에는 Password4j 라이브러리를 감싼 인코더(`BcryptPassword4jPasswordEncoder` 등)가 새로 생겼다. 쓰려면 Password4j 의존성을 추가한다.

## 위험
- **응답 시간으로 회원 찾기**: 이메일로 회원을 못 찾으면 곧바로 실패를 돌려주고 찾았을 때만 `matches`를 부르면, 없는 이메일의 응답이 BCrypt 한 번만큼 빠르다. 오류 메시지를 똑같이 맞춰도 이 시간 차이로 가입 여부가 드러난다. 회원이 없을 때도 미리 만들어 둔 가짜 해시로 `matches`를 한 번 돌리면 차이가 사라진다. 스프링의 `DaoAuthenticationProvider`를 거치면 이 처리가 들어 있지만, 바이브노트처럼 로그인 서비스를 직접 짠 구조에서는 직접 넣어야 한다.
- **유출된 비밀번호**: BCrypt는 `password123`도 똑같이 성실하게 해시할 뿐, 그 값이 약한지는 따지지 않는다. 스프링 시큐리티의 `CompromisedPasswordChecker`(구현체 `HaveIBeenPwnedRestApiPasswordChecker`)는 비밀번호가 공개된 유출 목록에 있는지 확인해 준다. 빈으로 두면 `DaoAuthenticationProvider`는 로그인 때 알아서 쓰지만, 가입·비밀번호 변경 API에서는 직접 호출해야 한다.',
 'import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

public class PasswordHashTour {

    static final PasswordEncoder BCRYPT = new BCryptPasswordEncoder(); // 비용 10
    // 회원이 없을 때 시간을 맞추려고 쓰는 가짜 해시
    static final String DUMMY_HASH = BCRYPT.encode("no-such-member");

    static boolean checkLogin(String storedHashOrNull, String rawPassword) {
        String hash = storedHashOrNull != null ? storedHashOrNull : DUMMY_HASH;
        boolean matched = BCRYPT.matches(rawPassword, hash); // 회원이 없어도 한 번은 계산한다
        return storedHashOrNull != null && matched;
    }

    public static void main(String[] args) {
        String first = BCRYPT.encode("quiz-master-77");
        String second = BCRYPT.encode("quiz-master-77");
        System.out.println(first.length());                // 60
        System.out.println(first.startsWith("$2a$10$"));   // true
        System.out.println(first.equals(second));          // false: 솔트가 매번 다르다
        System.out.println(checkLogin(second, "quiz-master-77")); // true
        System.out.println(checkLogin(second, "quiz-master-78")); // false
        System.out.println(checkLogin(null, "quiz-master-77"));   // false

        // 접두어 방식으로 옮겨 갈 때: 접두어 없는 옛 해시도 BCrypt로 읽게 한다
        DelegatingPasswordEncoder delegating =
                (DelegatingPasswordEncoder) PasswordEncoderFactories.createDelegatingPasswordEncoder();
        delegating.setDefaultPasswordEncoderForMatches(BCRYPT);
        System.out.println(delegating.encode("quiz-master-77").startsWith("{bcrypt}")); // true
        System.out.println(delegating.matches("quiz-master-77", first));                // true
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html'),

-- data/seed/concepts/security/refresh-token.md
('Refresh 토큰과 Access 토큰 재발급', 'security', 'JUNIOR',
 'Refresh 토큰은 지금 쓰는 access 토큰이 무효가 되거나 만료됐을 때 새 access 토큰을 얻는 데 쓰는 자격 증명(credentials)이다. 인가 서버(authorization server)에만 쓰고 리소스 서버(resource server)에는 보내지 않는다.',
 '놀이기구 앞에서 보여 주는 하루 팔찌가 access 토큰이라면, 팔찌가 끊겼을 때 매표소에서만 보여 주고 새 팔찌를 받는 회원증이 refresh 토큰이에요.', '클라이언트는 토큰 엔드포인트에 `grant_type=refresh_token`과 `refresh_token`을 보내고, 인가 서버는 (기밀 클라이언트라면) 클라이언트를 인증하고 refresh 토큰을 검증한 뒤 새 access 토큰을 주며 새 refresh 토큰도 줄 수 있다.', 'refresh 토큰을 두면 access 토큰을 자원 소유자가 허락한 것보다 짧은 수명·적은 권한으로 발급할 수 있고, 재발급 요청은 인가 서버에만 보낸다. 대신 인가 서버는 refresh 토큰과 클라이언트의 묶음(binding)을 유지하고 확인해야 하며, 클라이언트 인증이 불가능하면 오용을 찾아낼 다른 수단을 두는 것이 권장된다.',
 '## 핵심
- access 토큰은 보호된 자원(protected resource)에 접근할 때 쓰는 자격 증명(credentials)이고, refresh 토큰은 access 토큰을 얻을 때 쓰는 자격 증명이다.
- refresh 토큰 발급은 선택 사항이고 인가 서버(authorization server)의 재량이다. 발급한다면 access 토큰을 줄 때 함께 준다.
- refresh 토큰은 인가 서버에서만 쓰도록 되어 있어 리소스 서버(resource server)로는 보내지 않는다.
- 재발급은 토큰 엔드포인트에 `x-www-form-urlencoded` 형식으로 `grant_type=refresh_token`과 `refresh_token` 매개변수를 보내 요청하고(둘 다 필수), `scope`는 선택이다.

## 주의
- 재발급 요청의 `scope`에는 자원 소유자(resource owner)가 처음에 허락하지 않은 범위를 넣을 수 없다. `scope`를 빼면 원래 허락받은 범위와 같은 것으로 본다.
- 인가 서버가 새 refresh 토큰을 주면 클라이언트는 예전 refresh 토큰을 버리고 새 것으로 바꿔야 한다.
- refresh 토큰은 전송·저장 중에 기밀로 지켜야 하고, 서버 인증이 있는 TLS로만 보내야 한다.',
 '놀이공원을 떠올려 보세요. 놀이기구 앞에서는 하루 팔찌만 보여 주면 돼요. 팔찌가 끊어지면 매표소에 회원증을 보여 주고 새 팔찌를 받아요. 회원증은 놀이기구 앞에서는 꺼내지 않고 매표소에서만 써요. access 토큰이 팔찌, refresh 토큰이 회원증, 매표소가 인가 서버, 놀이기구가 리소스 서버예요.

## 용어
- **자격 증명**: 내가 누구인지, 무엇을 할 수 있는지 증명하는 값이에요.
- **access 토큰**: 보호된 자원에 접근할 때 쓰는 자격 증명 문자열이에요.
- **refresh 토큰**: 새 access 토큰을 받을 때 인가 서버에만 보여 주는 자격 증명 문자열이에요.
- **클라이언트**: 인가 서버에서 토큰을 받아 리소스 서버에 보호된 자원을 요청하는 애플리케이션이에요. 웹 앱이나 모바일 앱이 여기에 해당해요.
- **인가 서버(authorization server)**: 클라이언트를 인증하고 access 토큰과 refresh 토큰을 발급하는 서버예요.
- **리소스 서버(resource server)**: access 토큰을 검증하고 보호된 자원 요청을 처리하는 서버예요.
- **스코프**: 토큰으로 할 수 있는 일의 범위예요.

## 언제 보게 되나
AI가 만든 로그인 코드에 `refreshToken` 필드나 재발급용 경로가 있다면 이 흐름이에요. 그 경로에 어떤 토큰을 보내는지, 새 refresh 토큰을 받으면 예전 것을 버리는지 살펴보세요.', '## 순서
1. 클라이언트가 인가 서버(authorization server)에 인증하며 인가 그랜트(authorization grant)를 내면, 인가 서버가 access 토큰과 refresh 토큰을 준다.
2. 클라이언트는 access 토큰을 제시하며 리소스 서버(resource server)에 보호된 자원 요청을 보낸다. access 토큰이 만료될 때까지 이 단계를 되풀이한다.
3. 토큰이 무효이면 리소스 서버가 `invalid token error`를 돌려준다. 클라이언트가 access 토큰 만료를 미리 알면 이 단계를 건너뛰고 4단계로 간다.
4. 클라이언트가 refresh 토큰을 인가 서버에 보내 새 access 토큰을 요청한다.
5. 인가 서버는 (기밀 클라이언트라면) 클라이언트를 인증하고 refresh 토큰을 검증한 뒤 새 access 토큰을 주고, 새 refresh 토큰을 함께 줄 수도 있다.

## 왜 이 순서인가
refresh 토큰은 보통 오래 쓰는 자격 증명이라 발급받은 클라이언트에 묶여 있다. 그래서 인가 서버는 기밀 클라이언트(confidential client)나 클라이언트 자격 증명을 받은 클라이언트에 클라이언트 인증을 요구하고, refresh 토큰이 인증된 그 클라이언트에게 발급된 것인지 확인한 다음에 토큰을 검증한다.

## 주의
- 검증에 실패하거나 요청이 잘못됐으면 인가 서버는 5.2절에 정한 오류 응답을 돌려준다.
- 토큰을 담은 응답에는 `Cache-Control: no-store`와 `Pragma: no-cache`를 넣어야 한다.
- 새 refresh 토큰을 발급하면 그 범위(`scope`)는 클라이언트가 요청에 담아 보낸 refresh 토큰의 범위와 같아야 한다.', '## 설계 의도
refresh 토큰을 두면 access 토큰을 자원 소유자(resource owner)가 허락한 것보다 짧은 수명과 적은 권한으로 발급하고, 같거나 더 좁은 범위(scope)의 access 토큰을 더 받을 수 있다. refresh 토큰은 인가 서버 전용이라 리소스 서버로는 보내지 않는다. refresh 토큰은 발급받은 클라이언트에 묶여 있으므로, 인가 서버는 그 묶음(binding)을 유지하고 클라이언트 신원을 인증할 수 있을 때마다 확인해야 한다.

## 다른 선택지
- 회전(refresh token rotation): access 토큰을 재발급할 때마다 새 refresh 토큰을 주고 이전 refresh 토큰은 무효로 한다.
- 인가 서버는 새 refresh 토큰을 준 뒤 예전 refresh 토큰을 폐기할 수도 있고, 아예 refresh 토큰을 발급하지 않을 수도 있다.

## 위험
- 클라이언트 인증이 불가능하면 묶음을 확인할 수 없으므로, 인가 서버는 refresh 토큰 오용을 찾아낼 다른 수단을 두는 것이 권장된다.',
 '### 1) 처음 토큰 응답: access 토큰과 함께 refresh 토큰을 준다 (발급 여부는 인가 서버가 정한다)
HTTP/1.1 200 OK
Content-Type: application/json;charset=UTF-8
Cache-Control: no-store
Pragma: no-cache

{"access_token":"at-1a2b3c","token_type":"Bearer","expires_in":3600,"refresh_token":"rt-9x8y7z"}

### 2) access 토큰이 만료되면 리소스 서버가 아니라 인가 서버의 토큰 엔드포인트로 재발급을 요청한다
POST /token HTTP/1.1
Host: auth.example.com
Authorization: Basic Y2xpZW50LWlkOmNsaWVudC1zZWNyZXQ=
Content-Type: application/x-www-form-urlencoded

grant_type=refresh_token&refresh_token=rt-9x8y7z

### 3) 재발급 응답: 새 refresh 토큰이 오면 클라이언트는 rt-9x8y7z를 버리고 rt-4d5e6f로 바꾼다
HTTP/1.1 200 OK
Content-Type: application/json;charset=UTF-8
Cache-Control: no-store
Pragma: no-cache

{"access_token":"at-7g8h9i","token_type":"Bearer","expires_in":3600,"refresh_token":"rt-4d5e6f"}

### 4) 무효·만료·폐기된 refresh 토큰을 보내면
HTTP/1.1 400 Bad Request
Content-Type: application/json;charset=UTF-8
Cache-Control: no-store
Pragma: no-cache

{"error":"invalid_grant"}',
 'PUBLISHED', 'SEED', 'https://www.rfc-editor.org/rfc/rfc6749'),

-- data/seed/concepts/security/secret-management.md
('비밀 값 관리 (환경 변수로 키 받기)', 'security', 'JUNIOR',
 'JWT 서명 키나 DB 비밀번호 같은 비밀 값은 저장소에 커밋되는 설정 파일 대신 환경 변수나 저장소 밖 파일로 넘기기를 권한다. 스프링 부트의 외부 설정(externalized configuration)이 그 값을 `@Value`·`@ConfigurationProperties`에 채워 준다.',
 '비밀번호 같은 비밀 값을 코드 파일에 적어 두지 않고, 프로그램을 켤 때 바깥에서 따로 건네주는 방법이에요. 스프링 부트는 환경 변수나 바깥 설정 파일에 적힌 값을 읽어 설정에 채워 넣어요.', '스프링 부트는 `application.properties`, OS 환경 변수, 명령줄 인자 같은 설정 소스를 정해진 순서로 읽고 뒤 소스가 앞 값을 덮어쓴다. `@Value("${jwt.secret}")`는 환경 변수 `JWT_SECRET`으로도 채워진다.', '설정을 코드 밖 여러 소스로 열고 우선순위로 덮어쓰게 해, 같은 애플리케이션 코드를 환경마다 다른 값으로 실행할 수 있게 했다. 대신 어느 소스의 값이 실제로 쓰였는지 따져 봐야 하고, 속성 값 암호화는 기본으로 제공하지 않는다.',
 '## 핵심
- 스프링 부트는 여러 설정 소스를 정해진 순서로 읽고, 나중에 고려되는 소스가 앞 소스의 값을 덮어쓴다. 설정 파일(`application.properties`) 뒤에 OS 환경 변수, Java 시스템 속성, 명령줄 인자가 차례로 온다.
- 속성 이름을 환경 변수 이름으로 바꿀 때는 점(`.`)을 밑줄(`_`)로 바꾸고, 대시(`-`)를 지우고, 대문자로 바꾼다. `jwt.secret`은 `JWT_SECRET`이 된다.
- `spring.config.import`로 다른 위치의 설정 파일을 가져올 수 있다. `optional:` 접두어를 붙이면 그 파일이 없어도 애플리케이션이 시작된다.
- 비밀 값은 저장소에 커밋되는 파일에 적지 말고, 실행 환경에서 환경 변수나 `.gitignore`에 넣은 파일로 넘기기를 권한다.

## 주의
- `optional:` 없이 지정한 설정 위치에 파일이 없으면 `ConfigDataLocationNotFoundException`이 나고 애플리케이션이 시작되지 않는다.
- `@Value`에는 속성 이름을 정규형(소문자 kebab-case)으로 쓰는 편이 좋다. `@Value("${demo.itemPrice}")`로 쓰면 `application.properties`의 `demo.item-price` 형태는 찾지 못한다.
- 한 번 커밋한 키는 파일에서 지워도 커밋 기록에 남으므로, 그 키는 새 값으로 바꾸기를 권한다.',
 '집 설계도에 현관 비밀번호를 적어 두면, 설계도를 본 사람은 누구나 문을 열 수 있어요. 그래서 비밀번호는 설계도와 따로, 입주하는 사람에게만 건네주죠. 코드 저장소가 설계도이고, JWT 서명 키나 DB 비밀번호가 현관 비밀번호예요. 스프링 부트는 프로그램을 켤 때 바깥에서 건네준 값을 읽어 설정에 채워 주는 기능을 갖고 있어요.

## 용어
- **비밀 값(secret)**: 서명 키, DB 비밀번호처럼 다른 사람이 알면 안 되는 설정 값이에요.
- **환경 변수**: 프로그램을 실행하는 운영체제 쪽에서 넘겨주는 `이름=값` 쌍이에요. `JWT_SECRET`처럼 대문자와 밑줄로 써요.
- **`application.properties`**: 스프링 부트가 시작할 때 자동으로 찾아 읽는 설정 파일이에요.
- **외부 설정**: 설정 값을 코드 밖(환경 변수, 바깥 파일, 명령줄)에서 넣는 방식이에요.
- **커밋**: 파일의 현재 상태를 저장소 기록에 남기는 일이에요.

## 언제 보게 되나
AI가 만든 코드에서 `@Value("${jwt.secret}")` 같은 줄을 보면, 그 값이 어디서 오는지 찾아보세요. `application.properties`에 실제 키가 그대로 적혀 있다면 환경 변수 `JWT_SECRET`으로 옮기는 편이 좋아요.', '## 핵심
- 설정 소스 우선순위(뒤가 이김)에서 주요 소스만 추리면 기본 속성 → `@PropertySource` → 설정 파일 → OS 환경 변수 → Java 시스템 속성 순이고, 명령줄 인자는 그보다 뒤라 더 강하다.
- 설정 파일끼리는 jar 안의 `application.properties` → jar 안의 프로필별 `application-{profile}.properties` → jar 밖 파일 → jar 밖 프로필별 파일 순으로 고려되어 뒤 파일이 이긴다.
- `@Value("${jwt.secret}")`처럼 정규형 이름으로 쓰면 설정 파일의 `jwt.secret`과 시스템 환경의 `JWT_SECRET`을 모두 찾는다.

## 순서
1. jar에 들어 있는 `application.properties`가 먼저 읽혀 기본값을 깐다.
2. 실행 위치의 설정 파일과 `spring.config.import=optional:file:./secret.properties`로 가져온 파일이 그 위에 얹힌다.
3. 실행 환경의 `JWT_SECRET` 환경 변수가 파일 값을 덮어쓴다.

나중 소스가 덮어쓰는 구조라서, 배포 환경에서 넣는 값이 jar 안에 굳어 있는 값을 이긴다. 그래서 jar에는 비밀이 아닌 기본값만 두고 비밀 값은 마지막 단계에서 넣는 편이 좋다.

## 주의
- `spring.config.location`·`spring.config.additional-location`은 아주 이른 시점에 읽히므로 `application.properties` 안이 아니라 환경 변수, 시스템 속성, 명령줄 인자로 준다.
- 같은 위치에 `.properties`와 YAML 파일이 함께 있으면 `.properties`가 우선한다. 문서는 한 형식만 쓰기를 권한다.', '## 설계 의도
외부 설정은 같은 애플리케이션 코드를 여러 환경에서 쓰도록 값을 코드 밖으로 빼고, 소스마다 우선순위를 두어 덮어쓰게 했다. 덕분에 빌드 결과물을 바꾸지 않고 실행 환경에서 키를 넣을 수 있지만, 값이 여러 곳에 흩어지는 대가가 있다.

## 다른 선택지
- 문서는 환경 변수에 값을 두는 방식이 특히 비밀 값에서 단점이 있다고 말한다. 대안으로 Kubernetes `Secrets`나 Docker secrets처럼 볼륨에 파일로 마운트된 값을 `configtree:` 접두어로 읽는 구성 트리(configuration tree)가 있고, 폴더·파일 이름이 속성 이름이 된다.
- 자격 증명을 안전하게 보관해야 하면 Spring Cloud Vault로 HashiCorp Vault에 외부 설정을 둘 수 있다.
- 속성이 여러 개이거나 계층 구조면 `@Value` 대신 `@ConfigurationProperties`로 타입 있는 객체에 묶는 편이 낫다. relaxed binding을 온전히 지원하고 검증도 붙일 수 있다.

## 위험
- 스프링 부트는 속성 값 암호화를 기본으로 지원하지 않는다. 암호화된 값이 필요하면 별도 수단을 골라야 한다.
- `spring.config.additional-location`으로 더한 위치의 속성은 기본 위치의 값을 덮어쓸 수 있다. 어느 파일이 최종 값을 줬는지 확인하기를 권한다.',
 '# application.properties (저장소에 커밋되는 파일): jwt.secret은 여기 적지 않는다
spring.application.name=demo
# 실행 위치에 secret.properties가 있으면 가져오고, 없어도 시작은 된다 (이 파일은 .gitignore에 넣는다)
spring.config.import=optional:file:./secret.properties

import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// jwt.secret 값은 secret.properties나 환경 변수 JWT_SECRET에서 온다
@Component
class JwtKeyHolder {
    private final byte[] key;

    JwtKeyHolder(@Value("${jwt.secret}") String secret) {
        if (secret.isBlank()) {
            throw new IllegalStateException("jwt.secret이 비어 있다");
        }
        this.key = secret.getBytes(StandardCharsets.UTF_8);
    }

    byte[] key() {
        return key.clone();
    }
}

# 실행 환경에서 환경 변수로 넘긴다 (jwt.secret ← JWT_SECRET, 파일 값보다 우선)
export JWT_SECRET=''여기에-길고-임의로-만든-값''
java -jar demo.jar

# 저장소 밖 파일 위치를 더할 때는 명령줄 인자로 준다
java -jar demo.jar --spring.config.additional-location=optional:file:/etc/demo/secret.properties',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-boot/reference/features/external-config.html'),

-- data/seed/concepts/security/security-filter-chain.md
('SecurityFilterChain', 'security', 'JUNIOR',
 '스프링 시큐리티는 요청이 컨트롤러에 닿기 전에 여러 보안 필터를 순서대로 통과시킨다. SecurityFilterChain 빈으로 어떤 필터를 어떤 규칙으로 쓸지 설정한다.',
 '공항 보안 검색대처럼, 요청이 컨트롤러에 닿기 전에 여러 검사대를 차례로 지나게 하는 장치예요. 어떤 검사대를 어떤 순서로 둘지 정한 목록이 SecurityFilterChain이에요.', '`FilterChainProxy`는 요청마다 맞는 `SecurityFilterChain`을 골라 그 안의 보안 필터(`CsrfFilter`, `UsernamePasswordAuthenticationFilter`, `AuthorizationFilter` 등)를 정해진 순서로 실행한다. 체인은 `HttpSecurity`로 만들어 `@Bean`으로 등록한다.', '보안을 서블릿 컨테이너가 아니라 스프링 빈 안의 필터 체인으로 관리해 의존성 주입·요청 조건 매칭·체인 분리를 얻었다. 대신 필터 순서와 중복 등록 같은 함정을 개발자가 이해하고 있어야 한다.',
 '## 핵심
- `HttpSecurity`로 CSRF, 세션 정책, URL별 권한, 커스텀 필터 위치를 정한다.
- JWT 방식 API 서버는 보통 세션을 쓰지 않고(STATELESS), CSRF를 끄고, JWT 검증 필터를 `addFilterBefore`로 `UsernamePasswordAuthenticationFilter` 앞에 두는 구성을 많이 쓴다.
- 401·403 응답 형식은 `AuthenticationEntryPoint`, `AccessDeniedHandler`로 바꾼다.

## Security 6(Boot 3)에서 바뀐 점
- `WebSecurityConfigurerAdapter`를 상속해 `configure(HttpSecurity)`를 오버라이드하는 방식은 **제거되었다**. `SecurityFilterChain`을 `@Bean`으로 등록한다.
- `authorizeRequests` → `authorizeHttpRequests`, `antMatchers`·`mvcMatchers` → `requestMatchers`.
- `.and()`로 잇는 체인 대신 람다 DSL(`csrf(csrf -> csrf.disable())`)을 쓴다. 예전 방식은 사용 중단되었다.
- AI가 Boot 2 시절 예제를 내면 위 세 가지가 섞여 컴파일되지 않을 수 있다.

## 주의
- `permitAll` 경로 목록이 넓으면 보호해야 할 API까지 열릴 수 있으니 주의한다. 기본은 `authenticated()`로 두고 공개 경로만 연다.
- 규칙은 위에서부터 처음 맞는 것이 적용된다. `anyRequest()`는 마지막에 둔다.
- 세션 쿠키 기반 인증이라면 CSRF를 끄면 안 된다.',
 '공항을 떠올려 보세요. 탑승구에 가기 전에 신분증 확인, 짐 검사, 몸 검색을 차례로 지나요. 순서가 바뀌면 곤란하겠죠. 신분을 확인하기도 전에 "이 사람은 1등석 라운지 출입 가능"이라고 판단할 수는 없으니까요.

## 용어
- **필터(Filter)**: 요청이 컨트롤러로 가기 전에 잠깐 붙잡아 검사하거나 바꾸는 코드예요.
- **필터 체인**: 필터들을 순서대로 이어 놓은 줄이에요.
- **SecurityFilterChain**: 스프링 시큐리티가 쓰는 보안 필터들의 줄이에요. 어느 요청에 어떤 검사를 할지 정해요.
- **HttpSecurity**: 이 줄을 설정할 때 쓰는 도구예요. `csrf`, `formLogin` 같은 메서드로 필터를 켜고 꺼요.

AI가 만든 스프링 부트 프로젝트에 `SecurityConfig` 클래스가 있고 그 안에 `SecurityFilterChain`을 돌려주는 `@Bean` 메서드가 있다면, 이 서버의 보안 규칙이 거기 모여 있다는 뜻이에요.', '## 핵심
- `HttpSecurity`의 DSL 메서드가 필터를 추가한다. 예: `csrf()`는 `CsrfFilter`, `formLogin()`은 `UsernamePasswordAuthenticationFilter`, `authorizeHttpRequests()`는 `AuthorizationFilter`.
- 직접 만든 필터는 `addFilterBefore`·`addFilterAfter`·`addFilterAt`으로 기준 필터의 앞·뒤·같은 자리에 넣는다.
- 어떤 필터를 빼고 싶으면 `httpBasic(basic -> basic.disable())`처럼 DSL의 disable을 쓴다.
- 시작 로그에 "Will secure any request with [...]"로 실제 필터 목록이 찍힌다.

## 순서
1. 서블릿 컨테이너가 요청 URI 경로를 보고 필터와 서블릿(DispatcherServlet)으로 FilterChain을 만든다.
2. `DelegatingFilterProxy`가 스프링 빈인 `FilterChainProxy`에 일을 넘긴다.
3. `FilterChainProxy`가 등록된 `SecurityFilterChain` 중 처음 맞는 하나를 고른다.
4. 그 체인의 보안 필터가 정해진 순서대로 실행된다. 예를 들어 `CsrfFilter`가 앞쪽에서 먼저 돈다.

필터는 자기 뒤쪽 필터와 서블릿에만 영향을 주므로 순서가 매우 중요하다. 인증 필터가 인가 필터보다 먼저 와야 인가 단계가 누구인지 알 수 있다.

## 주의
- 커스텀 필터에 `@Component`를 붙이면 스프링 부트가 컨테이너에도 등록해, 컨테이너와 스프링 시큐리티에서 두 번, 다른 순서로 실행될 수 있다. `FilterRegistrationBean`의 enabled를 false로 둔다.
- `httpBasic()`을 켠 채 `addFilterAt(basic, BasicAuthenticationFilter.class)`를 하면 같은 종류 필터가 두 번 들어간다.', '## 설계 의도
서블릿 컨테이너는 스프링 빈을 모르고, 필터 등록은 컨테이너 시작 전에 끝나야 한다. `DelegatingFilterProxy`는 실제 필터 빈 조회를 늦춰 이 문제를 푼다. 그 뒤의 `FilterChainProxy`는 스프링 시큐리티 서블릿 지원의 출발점이라 문제를 추적할 때 디버그 지점으로 좋다.

## 다른 선택지
- 컨테이너 필터는 URL만으로 호출 여부를 정하지만, `FilterChainProxy`는 `RequestMatcher`로 `HttpServletRequest`의 무엇이든 기준으로 체인을 고를 수 있다.
- `SecurityFilterChain`을 여러 개 두면 `/api/**`와 나머지처럼 체인마다 따로 구성할 수 있다. 처음 맞는 체인 하나만 실행되므로 좁은 패턴의 체인을 앞에 둔다. 특정 요청을 무시하려고 필터가 0개인 체인을 둘 수도 있다.

## 위험
- 체인 순서를 잘못 두면 넓은 패턴의 체인이 먼저 잡아 다른 체인 규칙이 적용되지 않는다.
- 인증이 필요한 자원에 인증 없이 오면 `RequestCache`가 요청을 저장했다가 인증 뒤 다시 보낸다. 세션을 쓰지 않는 API라면 `NullRequestCache`로 저장하지 않게 할 수 있다. 보통 필터 순서를 다 알 필요는 없지만, 필요하면 `FilterOrderRegistration` 코드를 확인한다.',
 '@Bean
public SecurityFilterChain filterChain(HttpSecurity http, JwtAuthenticationFilter jwtFilter)
        throws Exception {
    http.csrf(csrf -> csrf.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .anyRequest().authenticated())
        .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
    return http.build();
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/servlet/architecture.html'),

-- data/seed/concepts/security/security-headers.md
('보안 응답 헤더 (HSTS·X-Frame-Options·CSP)', 'security', 'JUNIOR',
 '보안 응답 헤더는 서버가 브라우저에게 "이 응답은 이렇게만 다뤄라"라고 지시하는 줄이다. Spring Security는 캐시 금지·형식 추측 금지·HTTPS 고정·프레임 금지 헤더를 기본으로 붙이고, CSP처럼 사이트마다 답이 다른 헤더는 `headers()` 설정에서 직접 켜게 한다.',
 '서버가 응답과 함께 "이 화면은 다른 사이트 안에 넣지 마", "앞으로는 안전한 주소로만 와" 같은 안내를 붙여 보내는 거예요. Spring Security를 쓰면 이런 안내 몇 가지가 처음부터 붙어 있어요.', '기본 묶음(캐시 금지, `nosniff`, HTTPS에서만 붙는 HSTS, `X-Frame-Options: DENY`, `X-XSS-Protection: 0`)은 그대로 두고, `http.headers()`의 헤더별 메서드로 필요한 것만 바꾸거나 CSP·`Referrer-Policy` 같은 헤더를 더한다.', '보안 헤더를 켜진 상태로 시작하고 헤더 단위로 조정하게 해서, 설정을 잊어도 기본 보호가 남는다. 대신 CSP처럼 사이트 구조에 따라 정답이 다른 헤더는 개발자가 정책을 설계해야 하고, 헤더를 따르지 않는 클라이언트에는 효과가 없다.',
 '## 핵심
아무것도 설정하지 않아도 붙는 헤더와, 각각이 막는 일은 다음과 같다.
- `Cache-Control`·`Pragma`·`Expires`: 로그인한 회원의 응답이 공용 PC 브라우저나 중간 캐시에 남지 않게 한다.
- `X-Content-Type-Options: nosniff`: 브라우저가 내용을 보고 형식을 짐작하지 못하게 한다. 텍스트로 올린 파일이 스크립트로 실행되는 일을 막는다.
- `Strict-Transport-Security`(HSTS): 정해진 기간 동안 이 사이트에는 HTTPS로만 접속하게 한다. HTTPS 요청의 응답에만 붙는다.
- `X-Frame-Options: DENY`: 다른 사이트가 우리 화면을 `iframe`에 넣고 투명하게 덮어 클릭을 훔치는 공격(클릭재킹)을 막는다.
- `X-XSS-Protection: 0`: 오래된 브라우저의 XSS 필터를 끄라고 알린다. 그 필터 자체가 악용된 사례가 있어서다.

CSP, `Referrer-Policy`, `Permissions-Policy`, `Clear-Site-Data`는 기본으로 붙지 않는다. 필요하면 `http.headers(headers -> ...)` 안에서 헤더별 메서드로 켠다.

## 주의
- `headers.disable()`은 위의 기본 헤더를 모두 없앤다. 헤더 하나만 바꾸려면 그 헤더의 메서드만 설정한다.
- `defaultsDisabled()` 뒤에는 직접 적은 헤더만 남는다.
- 헤더는 브라우저가 읽고 따를 때만 효과가 있다. `curl`이나 서버끼리의 호출에는 아무 보호도 주지 않는다.',
 '약국에서 받은 약 봉투에는 "식후 30분", "냉장 보관" 같은 안내가 적혀 있죠. 약사가 적어 주고, 환자는 그 안내를 보고 약을 다뤄요. 보안 응답 헤더는 서버(약사)가 응답에 적어 보내는 이런 안내이고, 브라우저(환자)가 그대로 따라요.

예를 들어 "이 화면을 다른 사이트 안에 넣어 보여 주지 마"라는 안내가 있으면, 나쁜 사이트가 바이브노트 화면을 몰래 자기 페이지에 끼워 넣어 클릭을 유도할 수 없어요. "앞으로 1년간 이 사이트는 HTTPS로만 접속해"라는 안내가 있으면, 사용자가 주소를 `http://`로 쳐도 브라우저가 알아서 안전한 주소로 바꿔요.

## 용어
- **응답 헤더**: 서버가 응답 내용과 함께 보내는 `이름: 값` 모양의 추가 정보예요.
- **HSTS**: 이 사이트에는 HTTPS로만 접속하라고 브라우저에 알리는 헤더예요.
- **클릭재킹**: 진짜 사이트를 투명하게 겹쳐 놓고 사용자가 모르게 버튼을 누르게 하는 속임수예요.
- **CSP**: 어느 곳에서 온 스크립트·이미지만 써도 되는지 정해 주는 헤더예요.
- **캐시**: 브라우저가 받은 응답을 저장해 두었다가 다시 쓰는 것이에요.

## 직접 확인하기
브라우저 개발자 도구의 Network 탭에서 바이브노트 API 요청 하나를 눌러 응답 헤더를 보세요. `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff` 같은 줄이 보이면 Spring Security의 기본 안내가 붙어 있는 거예요.', '## 순서
기본 헤더가 어떻게 붙는지 직접 보는 방법이다.
1. 백엔드를 로컬에서 띄우고 `curl -I http://localhost:8080/api/concepts`로 응답 헤더만 본다.
2. `Cache-Control`, `X-Content-Type-Options`, `X-Frame-Options`, `X-XSS-Protection`이 보인다. `Strict-Transport-Security`는 보이지 않는다. HTTP 요청이기 때문이다.
3. HTTPS로 배포한 서버에 같은 요청을 보내면 HSTS 줄이 함께 보인다.

## 바꾸는 방법
상황별로 `http.headers(headers -> ...)` 안에서 고칠 곳이 다르다.
- **처음 CSP를 붙일 때**: 바로 막으면 화면이 깨질 수 있으므로 `contentSecurityPolicy(csp -> csp.policyDirectives("...").reportOnly())`로 `Content-Security-Policy-Report-Only`부터 보내고, 콘솔에 뜨는 위반을 정리한 뒤 `reportOnly()`를 뺀다.
- **운영 도메인을 HTTPS로 옮긴 뒤**: `httpStrictTransportSecurity(hsts -> hsts.maxAgeInSeconds(...).includeSubDomains(true))`로 기간과 하위 도메인 범위를 정한다. 기간은 짧게 시작해 늘린다.
- **같은 사이트의 다른 화면이 API 응답을 `iframe`에 띄워야 할 때**: `frameOptions(frame -> frame.sameOrigin())`로 `DENY`를 `SAMEORIGIN`으로 낮춘다.
- **전용 메서드가 없는 헤더**: `addHeaderWriter(new StaticHeadersWriter("헤더이름", "값"))`로 고정 값을 더한다.

## 주의
- 로그아웃 때 브라우저 캐시·쿠키를 비우는 `Clear-Site-Data`는 Spring Security의 `logout()`에 `HeaderWriterLogoutHandler`를 더하는 방식으로 붙는다. 바이브노트처럼 `logout()`을 끄고 로그아웃 API를 직접 만든 구조에서는 이 핸들러가 돌지 않으므로, 필요하면 로그아웃 응답에 헤더를 직접 넣는다.
- 기본 `Cache-Control: no-cache, no-store, ...` 때문에 이미지·스크립트까지 매번 새로 받는다고 `cacheControl`을 통째로 끄면, 로그인한 회원의 API 응답도 캐시에 남는다. 캐시해도 되는 응답에만 컨트롤러나 리소스 설정에서 `Cache-Control`을 직접 적는다. 응답에 이미 적힌 `Cache-Control`이 있으면 Spring Security는 기본값으로 덮지 않는다.', '## 설계 의도
Spring Security는 보안 헤더를 켠 채로 시작하고, 자주 쓰는 헤더는 전용 메서드로, 나머지는 `HeaderWriter`를 끼우는 확장점으로 열어 두었다. 설정을 하나도 하지 않은 앱도 기본 보호를 얻는다. CSP가 기본 묶음에 없는 이유는 반대다. 어떤 스크립트·이미지 출처를 허용할지는 앱마다 달라서 라이브러리가 안전한 기본값을 고를 수 없다.

## 다른 선택지
- **HTML을 주는 곳에 둔다**: CSP와 프레임 제한은 브라우저가 문서(HTML)를 열 때 적용된다. 화면은 프론트 서버가, 데이터는 API가 주는 구조라면 실제로 효과가 나는 곳은 HTML을 내려주는 쪽(웹 서버 설정)이다. API의 JSON 응답에는 기본 헤더로 충분한 경우가 많다.
- **`<meta>` 태그로 CSP 넣기**: SPA의 `index.html`에 `<meta http-equiv="Content-Security-Policy">`로 넣을 수 있지만, 이 방식에서는 `frame-ancestors`·`report-uri`·`sandbox` 지시어가 무시되고 보고 전용 모드도 쓸 수 없다. 프레임 제한과 위반 보고가 필요하면 응답 헤더로 보낸다.
- **`frame-ancestors`**: CSP의 `frame-ancestors`는 허용할 출처를 여러 개 적을 수 있어 `X-Frame-Options`보다 세밀하다. 강제 모드 CSP에 이 지시어가 있으면 브라우저는 `X-Frame-Options`를 보지 않는다. 보고 전용 CSP에만 있으면 `X-Frame-Options`가 그대로 적용된다.
- **경로별 헤더**: Swagger UI(`/swagger-ui/**`)처럼 HTML을 내려주는 일부 경로에만 다른 정책을 주고 싶다면, `DelegatingRequestMatcherHeaderWriter`로 "이 경로면 이 헤더"를 묶어 `addHeaderWriter`에 넣는다.

## 위험
- HSTS에 `preload`를 켜고 브라우저 목록에 등록하면 되돌리기가 어렵고, `includeSubDomains`는 아직 HTTPS가 아닌 하위 도메인을 접속 불가로 만든다.
- 공개 키 고정(HPKP)은 키를 잘못 고정하면 사이트가 오래 열리지 않는 위험 때문에 주요 브라우저가 지원을 없앴다. Spring Security 7에도 `httpPublicKeyPinning`이 남아 있지만 폐기 예정 표시가 붙어 있고, 보내도 효과가 없다.
- 리버스 프록시(nginx 등)와 애플리케이션이 같은 헤더를 각각 붙이면 응답에 두 줄이 나간다. CSP가 두 개면 브라우저는 둘 다 적용해 양쪽이 모두 허용하는 것만 통과시키고, `X-Frame-Options`가 `DENY`와 `SAMEORIGIN`처럼 서로 다르면 프레임을 아예 막는다. 한쪽에서 완화한 설정이 효과가 없어지므로 헤더를 붙이는 곳을 한 군데로 정한다.',
 'import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

@Configuration
class ApiHeaderConfig {

    @Bean
    SecurityFilterChain apiChain(HttpSecurity http) throws Exception {
        http.headers(headers -> headers
                // 기본 묶음(캐시 금지·nosniff·HSTS·X-Frame-Options DENY)은 건드리지 않는다
                // CSP: 보고 전용이라 막지 않고 위반을 브라우저 콘솔에 알리기만 한다 (보고 주소를 적으면 서버로도 받는다)
                .contentSecurityPolicy(csp -> csp
                        .policyDirectives("default-src ''self''; img-src ''self'' data:; frame-ancestors ''none''")
                        .reportOnly())
                // 다른 사이트로 나가는 요청에는 출처(도메인)만 알린다
                .referrerPolicy(referrer -> referrer
                        .policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                // 쓰지 않는 브라우저 기능은 끈다
                .permissionsPolicyHeader(permissions -> permissions
                        .policy("camera=(), microphone=(), geolocation=()")));
        return http.build();
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/servlet/exploits/headers.html'),

-- data/seed/concepts/security/security-test.md
('보안 테스트 (@WithMockUser)', 'security', 'JUNIOR',
 '@WithMockUser는 테스트 메서드가 실행되기 전에 가짜 로그인 사용자를 SecurityContext에 넣는다. 실제 회원이나 토큰 없이 권한별 동작(허용·거부)을 시험할 수 있다.',
 '연극 리허설에서 배우에게 "오늘은 관리자 역할"이라는 이름표를 붙여 주는 것과 같아요. @WithMockUser는 진짜 로그인 없이 테스트 동안만 가짜 사용자로 행동하게 해요.', '@WithMockUser(username, roles, authorities)는 beforeTestMethod 시점에 UsernamePasswordAuthenticationToken을 SecurityContext에 넣는다. @WithAnonymousUser·@WithUserDetails·@WithSecurityContext로 사용자 종류를 바꾼다.', '테스트용 SecurityContext를 애너테이션으로 선언해 인증 절차와 권한 검증을 떼어 놓는다. 빠르고 읽기 쉬운 대신 실제 토큰 검증 경로는 건너뛰므로, 그 경로는 요청에 직접 인증을 넣는 테스트로 따로 확인한다.',
 '## 핵심
- 기본 사용자는 username `user`, password `password`, 권한 `ROLE_USER`다. 사용자가 실제로 존재할 필요는 없다.
- `roles = {"USER", "ADMIN"}`은 `ROLE_` 접두사를 붙여 `ROLE_USER`·`ROLE_ADMIN`이 되고, `authorities = {"ADMIN"}`은 접두사 없이 그대로 들어간다.
- 클래스에 붙이면 모든 테스트가 그 사용자로 실행되고, 일부만 `@WithAnonymousUser`로 익명 사용자로 바꿀 수 있다.
- `@WithUserDetails`는 `UserDetailsService`에서 실제 사용자를 읽어 오고, `@WithSecurityContext`는 팩토리로 원하는 `SecurityContext`를 직접 만든다.

## 주의
- `@WithMockUser`의 principal은 스프링 시큐리티의 `User`다. 컨트롤러가 `@AuthenticationPrincipal AuthUser`처럼 직접 만든 타입을 받는다면 `@WithSecurityContext`로 같은 타입의 principal을 넣는다.
- `hasRole("ADMIN")` 규칙을 시험하면서 `authorities = "ADMIN"`을 주면 접두사가 없어 기대와 다르게 거부될 수 있다. 역할은 `roles`로 준다.
- 실행 중인 서버에 실제 HTTP 요청을 보내는 테스트에는 이 애너테이션이 적용되지 않는다. 그때는 요청 자체에 인증(예: Bearer 토큰)을 넣는다.
- CSRF 보호를 켠 설정이라면 MockMvc로 보내는 POST·PUT·DELETE 요청에 CSRF 토큰을 함께 넣는지 확인한다. 빠뜨리면 권한 문제가 아닌데도 거부되어 원인을 헷갈린다.',
 '권한을 검사하는 API를 테스트하려면 "로그인한 상태"가 필요해요. 그런데 테스트마다 회원 가입, 로그인, 토큰 발급을 하면 테스트가 길어지고 느려져요.

연극 리허설을 떠올려 보세요. 진짜 왕이 무대에 설 필요는 없어요. 배우에게 "왕" 이름표만 붙이면 다른 배우들이 왕처럼 대해 줘요. `@WithMockUser`가 그 이름표예요. 테스트 메서드 위에 붙이면 그 테스트 동안만 가짜 사용자가 로그인한 것처럼 동작해요.

## 용어
- **SecurityContext**: 지금 로그인한 사용자 정보를 담아 두는 곳이에요.
- **역할(role)**: "일반 사용자", "관리자"처럼 사용자의 등급이에요. 스프링 시큐리티는 이름 앞에 `ROLE_`을 붙여 관리해요.
- **익명 사용자**: 로그인하지 않은 사용자예요. `@WithAnonymousUser`로 흉내 내요.

AI가 만든 보안 테스트에서 "관리자는 성공, 일반 사용자는 거부" 같은 짝을 보면 메서드마다 이 이름표가 다르게 붙어 있을 거예요. 이름표만 보고도 어떤 상황을 시험하는지 읽을 수 있어요.', '## 핵심
`@WithMockUser`는 `UsernamePasswordAuthenticationToken`을 만들어 `SecurityContext`에 넣고, principal로 스프링 시큐리티의 `User`를 쓴다. `@WithMockUser("customUser")`로 이름만 바꾸거나 `roles`·`authorities`로 권한을 정한다.

## 순서
1. 테스트 메서드가 시작되기 전에 `WithSecurityContextTestExecutionListener`가 애너테이션을 읽어 `SecurityContextHolder`를 채운다.
2. 기본 시점은 `TestExecutionListener.beforeTestMethod`로, JUnit의 `@BeforeEach`보다 앞이다.
3. 테스트가 끝나면 컨텍스트를 비운다.

`@BeforeEach`에서 테스트 사용자를 DB에 만든 뒤 `@WithUserDetails`로 읽어야 한다면 순서가 맞지 않는다. 이때 `setupBefore = TestExecutionEvent.TEST_EXECUTION`을 주면 `@BeforeEach` 뒤, 테스트 메서드 직전에 컨텍스트를 만든다.

## 주의
- `@WithUserDetails`는 `@WithMockUser`와 달리 사용자가 실제로 있어야 한다.
- 같은 사용자 설정을 여러 클래스에서 쓰면 `@WithMockUser(value = "rob", roles = "ADMIN")`을 메타 애너테이션으로 묶는다.
- JUnit 5의 `@Nested`를 쓰면 바깥 클래스에 붙인 애너테이션이 안쪽 클래스에도 적용된다.', '테스트 지원 애너테이션의 설계 의도는 "누가 요청했는가"를 테스트 선언으로 옮기는 것이다. 권한 규칙 검증이 로그인 절차나 토큰 발급과 분리되어 빠르고 읽기 쉬워진다. 포기하는 것은 진짜 인증 경로다. 애너테이션은 `SecurityContext`를 직접 채우므로 JWT 필터의 서명·만료 검증은 실행되지 않는다. 실행 중인 서버로 실제 HTTP 요청을 보내는 테스트에는 적용되지도 않는다.

고르는 기준은 principal이 무엇이어야 하느냐다. 권한만 보면 되면 `@WithMockUser`, 실제 `UserDetailsService`의 결과가 필요하면 `@WithUserDetails`(사용자 존재 필요, 빈 이름은 `userDetailsServiceBeanName`으로 지정), 직접 만든 principal 타입이 필요하면 `@WithSecurityContext`와 `WithSecurityContextFactory`다. 팩토리에는 `@Autowired` 같은 스프링 애너테이션을 쓸 수 있다.

위험은 테스트와 운영의 principal이 달라지는 것이다. 운영 필터는 `AuthUser`를 넣는데 테스트는 `User`를 넣으면, 권한 테스트는 통과해도 principal을 쓰는 코드는 검증되지 않는다. 그래서 커스텀 principal을 쓰는 프로젝트는 팩토리 기반 애너테이션을 하나 만들어 공유한다.',
 'import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.context.support.WithSecurityContext;
import org.springframework.security.test.context.support.WithSecurityContextFactory;
import org.springframework.test.web.servlet.MockMvc;

record AuthUser(long id) {} // 운영 필터가 넣는 principal과 같은 타입

@Retention(RetentionPolicy.RUNTIME)
@WithSecurityContext(factory = WithAuthUserFactory.class)
@interface WithAuthUser {
    long id() default 1L;
}

class WithAuthUserFactory implements WithSecurityContextFactory<WithAuthUser> {
    @Override
    public SecurityContext createSecurityContext(WithAuthUser annotation) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                new AuthUser(annotation.id()), null, List.of(new SimpleGrantedAuthority("ROLE_USER"))));
        return context;
    }
}

@SpringBootTest
@AutoConfigureMockMvc
class ArticleSecurityTest {

    @Autowired MockMvc mockMvc;

    @Test
    @WithMockUser(roles = "USER") // 권한 ROLE_USER, principal은 스프링 시큐리티 User
    void 일반_사용자는_관리자_API에서_403() throws Exception {
        mockMvc.perform(get("/api/admin/stats")).andExpect(status().isForbidden());
    }

    @Test
    @WithAuthUser(id = 7L)
    void 로그인한_사용자는_글을_쓴다() throws Exception {
        mockMvc.perform(post("/api/articles").with(csrf()) // CSRF를 켠 설정이면 필요
                        .contentType("application/json").content("{\\"title\\":\\"t\\"}"))
                .andExpect(status().isCreated());
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/servlet/test/method.html'),

-- data/seed/concepts/security/session-management.md
('세션 관리와 STATELESS', 'security', 'SENIOR',
 '스프링 시큐리티는 기본으로 인증 정보를 HTTP 세션에 저장해 다음 요청에서 다시 쓴다. JWT API는 SessionCreationPolicy.STATELESS로 세션을 만들지 않고 요청마다 토큰으로 다시 인증한다.',
 '세션은 서버가 "이 손님은 아까 로그인했어"라고 적어 두는 장부예요. STATELESS는 장부를 쓰지 않고, 손님이 올 때마다 신분증(JWT)을 다시 보여 주게 하는 방식이에요.', 'SessionCreationPolicy.STATELESS는 HttpSession을 만들지 않게 하고 NullSecurityContextRepository를 써서 인증 정보를 요청 사이에 저장하지 않는다. 그래서 요청마다 필터가 토큰으로 다시 인증한다.', 'STATELESS는 서버 저장 상태를 없애 요청마다 재인증하는 대신 세션에 기대던 기능(동시 세션 제어, 요청 저장 후 복귀)을 포기한다. 세션이 필요한 경로만 다른 체인으로 나누는 선택지가 있다.',
 '## 핵심
- `sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))`를 쓰면 `SecurityContextRepository`가 `NullSecurityContextRepository`로 바뀌고, 요청을 세션에 저장하는 일도 막힌다.
- Spring Security 6부터 `SecurityContextHolderFilter`는 저장소에서 컨텍스트를 읽기만 한다. 요청 사이에 유지하려면 `SecurityContextRepository`로 명시적으로 저장해야 한다.
- 세션을 쓰는 앱은 동시 세션 제어(`maximumSessions(1)`)와 세션 고정 보호(`sessionFixation`)를 설정할 수 있다.
- `NEVER`로 두어도 인증 뒤 원래 요청으로 돌아가려고 요청을 세션에 저장하면서 세션이 생길 수 있다.

## 주의
- STATELESS로 바꿨다면 CSRF 설정도 함께 다시 본다. 다만 쿠키로 인증하는 경로가 남아 있다면 CSRF 보호를 끄지 않는다.
- 세션 고정 보호를 `none`으로 끄면 앱이 공격에 취약해진다. 권장되지 않는다.
- 사용자 정의 `UserDetails`로 동시 세션 제어를 쓰면 `equals()`와 `hashCode()`를 재정의한다.',
 '웹 서버는 기본적으로 요청 하나하나를 따로 받아요. 그래서 "방금 로그인한 사람"을 기억하려면 어딘가에 적어 둬야 해요. 스프링 시큐리티는 기본으로 그 기록을 세션이라는 서버 쪽 저장 공간에 둬요.

카페 단골 장부를 떠올려 보세요. 세션 방식은 사장님이 장부에 "3번 손님은 회원"이라고 적어 두고 다음에 알아보는 방식이에요. STATELESS 방식은 장부를 아예 쓰지 않아요. 손님은 올 때마다 회원 카드(JWT)를 보여 주고, 사장님은 카드가 진짜인지 매번 확인해요.

## 용어
- **세션(HttpSession)**: 서버가 사용자별로 정보를 잠깐 보관하는 공간이에요.
- **JWT**: 서버가 서명해 발급하는 로그인 증명 토큰이에요. 요청마다 함께 보내 "나는 로그인한 누구"임을 보여 줘요.
- **STATELESS**: 서버가 요청 사이에 인증 상태를 보관하지 않는다는 뜻이에요.
- **세션 고정 공격**: 공격자가 미리 정한 세션 번호를 피해자가 로그인할 때 그대로 쓰게 만드는 공격이에요.

JWT로 로그인하는 API의 보안 설정에 `SessionCreationPolicy.STATELESS`가 있다면, 이 한 줄이 "장부를 쓰지 않는다"는 뜻이라는 것만 알아도 설정이 훨씬 읽기 쉬워져요.', '## 핵심
기본 설정에서 스프링 시큐리티는 인증된 `SecurityContext`를 HTTP 세션에 저장한다. `SessionCreationPolicy.STATELESS`를 주면 세션을 만들지 않는다. 내부적으로는 `NullSecurityContextRepository`를 써서 컨텍스트를 저장하지 않고, 요청을 세션에 저장하는 일도 막는다.

## 순서
1. 요청이 오면 `SecurityContextHolderFilter`가 `SecurityContextRepository`에서 컨텍스트를 읽어 `SecurityContextHolder`에 채운다. STATELESS라면 읽어 올 것이 없다.
2. JWT 필터가 토큰을 검증해 `SecurityContextHolder`에 인증을 넣는다.
3. 요청이 끝나도 저장소가 `NullSecurityContextRepository`라 남는 것이 없다. 다음 요청은 1번부터 다시 한다.

요청마다 다시 인증하는 이유는 HTTP Basic처럼 매 요청 자격 증명을 보내는 방식에는 저장할 상태가 필요 없기 때문이다. Bearer 토큰 인증도 같은 성격이다.

## 주의
- Spring Security 6부터는 컨텍스트를 자동으로 저장하지 않는다. 세션 로그인을 직접 구현하면 `SecurityContextRepository`로 명시적으로 저장해야 다음 요청에서 로그인이 유지된다.
- `NEVER`는 "세션을 새로 만들지 않는다"에 가깝지만, 요청 저장 때문에 세션이 생기는 경우가 있다. 세션을 완전히 없애려면 STATELESS를 쓴다.
- 로그아웃 때 세션 쿠키를 지우려면 `Clear-Site-Data` 헤더를 쓰는 `HeaderWriterLogoutHandler`나 `deleteCookies("JSESSIONID")`를 쓴다. 후자는 컨테이너마다 동작을 확인한다.', 'STATELESS의 설계 의도는 인증 상태를 서버에 두지 않는 것이다. 얻는 것은 세션 저장소 없이 요청마다 독립적으로 인증하는 단순함이고, 포기하는 것은 세션에 기대는 기능들이다. 동시 세션 제어(`maximumSessions`, `maxSessionsPreventsLogin`)는 세션 레지스트리와 `HttpSessionEventPublisher`를 전제로 하고, 인증 뒤 원래 요청으로 돌려보내는 요청 저장도 세션을 쓴다.

다른 선택지는 문서 안에 있다. 첫째, Bearer 토큰처럼 무상태 인증을 쓰면서도 `HttpSessionSecurityContextRepository`를 지정해 인증 결과를 세션에 저장할 수 있다. 둘째, 체인을 나눠 API는 STATELESS로, 관리자 화면처럼 세션 로그인이 필요한 경로는 세션 정책과 동시 세션 제어를 두는 구성이다. 기준은 "서버가 로그인 상태를 기억해야 하는 기능이 그 경로에 있는가"다.

실제 위험도 있다. 세션 고정 보호를 `none`으로 끄면 취약해지므로 기본값(Servlet 3.1 이상은 `changeSessionId`)을 유지한다. `invalidSessionUrl`은 로그아웃 뒤 브라우저를 닫지 않고 다시 로그인할 때 세션 쿠키가 남아 있으면 잘못 오류를 보고할 수 있어, 로그아웃 때 쿠키를 지우게 설정한다. Spring Security 5에서 올렸다면 `requireExplicitSave`는 이전 동작을 잠시 유지하는 마이그레이션용 설정임을 기억한다.',
 'import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
class SessionConfig {

    // JWT API: 세션을 만들지 않고, 요청마다 토큰으로 다시 인증한다
    @Bean
    @Order(1)
    SecurityFilterChain apiChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/api/**")
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 세션 쿠키로 인증하지 않는 경로이므로 CSRF 정책도 함께 다시 정한다
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth.anyRequest().authenticated());
        return http.build();
    }

    // 관리자 화면: 세션 로그인. 세션 고정 보호 유지, 동시 로그인 1개, 두 번째 로그인 거부
    @Bean
    @Order(2)
    SecurityFilterChain adminChain(HttpSecurity http) throws Exception {
        http.sessionManagement(s -> s
                        .sessionFixation(fixation -> fixation.changeSessionId())
                        .maximumSessions(1)
                        .maxSessionsPreventsLogin(true))
                .formLogin(Customizer.withDefaults())
                .logout(logout -> logout.deleteCookies("JSESSIONID"))
                .authorizeHttpRequests(auth -> auth.anyRequest().hasRole("ADMIN"));
        return http.build();
    }

    // 동시 세션 제어가 세션 종료를 알 수 있게 등록한다
    @Bean
    HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.spring.io/spring-security/reference/servlet/authentication/session-management.html'),

-- data/seed/concepts/security/xss.md
('XSS (교차 사이트 스크립팅) 방어', 'security', 'JUNIOR',
 'XSS는 사용자가 넣은 값이 페이지 안에서 코드로 해석되어, 그 페이지를 연 다른 사람의 브라우저에서 공격자 스크립트가 도는 문제다. 스크립트는 우리 사이트 권한으로 돌기 때문에 화면 조작, 사용자 대신 API 호출, 읽을 수 있는 토큰 유출로 이어진다.',
 'XSS는 글자인 척 들어온 명령이 다른 사람 화면에서 몰래 실행되는 공격이에요. 남이 쓴 내용은 화면에 넣기 전에 "그냥 글자"로 바꿔 두면 막을 수 있어요.', '외부 값이 인코딩·정화 없이 HTML·속성·URL 자리에 들어가면 스크립트로 실행된다. `{{ }}` 출력을 기본으로 쓰고, `v-html`에는 정화한 값만 넣고, CSP를 보조로 둔다.', 'XSS 방어는 삽입 위치별 인코딩·정화라는 1차 방어와, 뚫렸을 때 실행을 막는 CSP라는 2차 방어를 겹치는 구조다. 어느 한쪽만 믿으면 설정 하나가 어긋날 때 바로 무너진다.',
 '## 핵심
- 값이 들어오는 길에 따라 나눈다. 저장해 둔 글이 모든 방문자에게 보이는 저장형, 요청 값(검색어·URL 파라미터)이 응답에 그대로 비치는 반사형, 프론트 코드가 값을 직접 HTML로 넣는 DOM 기반이 있다.
- 첫 방어선은 넣는 순간의 처리다. 글자로만 보이게 바꾸는 인코딩(이스케이프)이 기본이고, HTML을 살려야 할 때만 위험한 부분을 걸러내는 정화를 쓴다.
- Vue 템플릿의 `{{ }}` 출력은 글자 노드로 들어가 HTML로 해석되지 않는다. 반대로 `v-html`, `innerHTML`은 문자열을 HTML로 해석하므로 넣기 전에 정화가 필요하다.
- 두 번째 방어선은 콘텐츠 보안 정책(CSP)이다. 허용하지 않은 스크립트가 실행되지 않게 브라우저에 규칙을 준다.

## 주의
- 링크 주소(`href`)에 사용자 값을 넣으면 `javascript:`로 시작하는 주소가 클릭 시 실행될 수 있다. 템플릿의 자동 인코딩은 이것을 막지 않으므로 허용할 스킴을 직접 확인한다.
- LLM이 만든 설명도 외부 입력이다. 바이브노트는 AI 설명과 카드 본문을 HTML로 넣지 않고, 굵게·코드 같은 몇 가지 표기만 직접 해석해 글자로 그린다. 다른 화면에서 HTML을 그려야 한다면 사용자 글과 똑같이 정화를 거친다.',
 '반 친구들이 쪽지를 써서 게시판에 붙인다고 해 볼게요. 쪽지는 읽기만 하면 되는데, 이 게시판은 쪽지에 "이걸 본 사람은 사물함 비밀번호를 크게 말하기"라고 적혀 있으면 정말로 그대로 따라 하는 이상한 게시판이에요. 브라우저가 바로 그래요. 페이지 안에 코드처럼 생긴 글이 섞이면 실행해 버려요.

그래서 바이브노트는 회원이 쓴 글이나 AI가 만든 설명을 화면에 넣을 때 "이건 그냥 글자야"라고 표시해서 넣어요. 그러면 `<` 같은 기호가 섞인 명령처럼 생긴 글도 화면에 글자 그대로 보일 뿐 실행되지 않아요.

## 용어
- **XSS(교차 사이트 스크립팅)**: 남의 코드를 우리 사이트 코드처럼 실행시키는 공격이에요.
- **스크립트**: 브라우저가 실행하는 자바스크립트 코드예요.
- **인코딩(이스케이프)**: `<`, `>` 같은 기호를 화면용 글자로 바꿔 HTML로 해석되지 않게 하는 처리예요.
- **정화(새니타이즈)**: HTML은 살리되 위험한 태그·속성만 골라 지우는 처리예요.
- **CSP**: "이 페이지에서는 이런 스크립트만 실행해도 된다"고 브라우저에 알려 주는 규칙이에요.', '## 순서
1. 공격자가 커뮤니티 댓글에 `<img src=x onerror="...">`를 저장한다.
2. 그 댓글을 보여 주는 화면이 `v-html`로 내용을 넣는다고 하자. (바이브노트 댓글 화면은 `v-html`을 쓰지 않는다.)
3. 브라우저가 `<img>` 요소를 만들고, 이미지 로드가 실패하면서 `onerror` 속성의 코드가 실행된다.

`innerHTML`로 넣은 `<script>` 태그는 실행되지 않지만, 위처럼 이벤트 속성을 쓰면 실행된다. 그래서 "script 태그만 지우면 된다"는 처리로는 부족하다.

## 방어 고르기
- 글자로만 보이면 되는 값: `{{ memo }}`로 출력한다. 가장 단순하고 안전하다.
- HTML 서식이 꼭 필요한 값: 널리 쓰이는 정화 라이브러리(DOMPurify 등)로 걸러낸 결과만 `v-html`에 넣는다. 굵게·코드 정도만 필요하면 그 표기만 직접 해석해 컴포넌트로 그리는 편이 더 안전하다.
- 링크 주소: `new URL()`로 해석해 `http:`·`https:`인지 확인한 뒤 바인딩한다.

## 주의
- 정화 규칙을 정규식으로 직접 만드는 것은 피하는 편이 좋다. HTML 해석 규칙이 복잡해서 빠져나갈 틈이 생기기 쉽다.
- 토큰을 `HttpOnly` 쿠키에 두면 스크립트가 토큰을 읽지는 못하지만, 그 페이지에서 사용자 대신 요청을 보내는 것까지 막지는 못한다.', '## 설계 관점
외부 값이 어디에 꽂히느냐에 따라 위험이 다르다. Vue의 `{{ }}`와 일반 속성 바인딩은 값을 글자로만 다루지만, `:href`에 들어간 `javascript:` 주소나 `:onclick` 같은 이벤트 속성, 동적으로 만든 `<script>`·`<style>` 안은 그 보호 밖이다. 그래서 출력마다 인코딩을 맞추는 것보다, 외부 값이 이런 자리에 닿지 않게 컴포넌트 구조를 정하는 편이 근본 해법이다.

## 다른 선택지
- 렌더링 형식 바꾸기: LLM 설명을 HTML 대신 마크다운 일부 문법만 해석하는 컴포넌트로 그리면 정화할 범위가 좁아진다.
- Trusted Types: CSP로 켜면 `innerHTML` 같은 위험한 대입에 일반 문자열을 넘길 때 오류가 나고, 미리 등록한 정책 함수가 만든 값만 통과한다. 정화를 대신해 주지는 않으므로 정책 함수 안에 쓸 정화 도구는 따로 고른다.
- 엄격한 CSP: nonce나 hash가 맞는 스크립트만 실행시키면, 주입된 인라인 스크립트와 인라인 이벤트 핸들러가 막힌다.

## 대가
엄격한 CSP는 인라인 스크립트·인라인 이벤트 핸들러를 쓰던 코드를 고쳐야 적용할 수 있다. 그래서 먼저 보고 전용 헤더(`Content-Security-Policy-Report-Only`)로 위반만 모아 본 뒤 차단으로 바꾸는 순서를 권한다. CSP는 예비 방어이므로, 이것을 이유로 출력 인코딩을 생략하지 않는다.',
 '// 인코딩이 하는 일: HTML 특수 문자를 화면용 글자로 바꾼다
function escapeHtml(text) {
  return text
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll(''"'', "&quot;")
    .replaceAll("''", "&#39;");
}

const comment = ''<img src=x onerror="fetch(`/api/notifications`)">'';
console.log(escapeHtml(comment));
// &lt;img src=x onerror=&quot;fetch(`/api/notifications`)&quot;&gt;

// 링크 주소는 스킴을 확인한다
function safeLink(input) {
  try {
    const url = new URL(input, "https://vibenote.example");
    return ["http:", "https:"].includes(url.protocol) ? url.href : "#";
  } catch {
    return "#";
  }
}
console.log(safeLink("javascript:alert(1)")); // #
console.log(safeLink("/concepts/12")); // https://vibenote.example/concepts/12

<!-- HTML 서식을 꼭 살려야 하는 화면의 예 (바이브노트는 v-html 대신 직접 해석한 블록을 텍스트로 그린다) -->
<script setup>
import { computed } from "vue";
import DOMPurify from "dompurify";

const props = defineProps({ memo: String, explanationHtml: String, link: String });

// 서식이 필요한 HTML만 정화해서 v-html에 넣는다
const safeExplanation = computed(() => DOMPurify.sanitize(props.explanationHtml ?? ""));
const safeHref = computed(() => {
  try {
    const url = new URL(props.link ?? "", window.location.origin);
    return ["http:", "https:"].includes(url.protocol) ? url.href : "#";
  } catch {
    return "#";
  }
});
</script>

<template>
  <p>{{ memo }}</p>
  <div v-html="safeExplanation"></div>
  <a :href="safeHref">참고 링크</a>
</template>',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/en-US/docs/Web/Security/Attacks/XSS'),

-- ───────────── mybatis ─────────────

-- data/seed/concepts/mybatis/annotation-mapper.md
('어노테이션 매퍼 (@Select·@Insert)', 'mybatis', 'BEGINNER',
 'MyBatis는 XML 대신 Mapper 인터페이스 메서드에 @Select·@Insert·@Update·@Delete로 SQL을 직접 적을 수도 있다. 어노테이션은 XML과 같은 설정 API 위에서 동작하며, 매핑 구문을 간단하게 구현하는 방법이다.',
 'SQL을 별도 XML 파일에 따로 두지 않고, 자바 인터페이스 메서드 위에 붙은 메모처럼 바로 적어 두는 방법이에요. `@Select`·`@Insert` 같은 어노테이션 하나가 그 메서드가 실행할 SQL을 나타내요.', 'Mapper 인터페이스 메서드에 `@Select`·`@Insert`·`@Update`·`@Delete`로 SQL을 적고, `@Param`으로 파라미터 이름을, `@Options`로 생성 키 같은 구문 옵션을 정한다.', '어노테이션은 짧은 매핑 구문을 파일 이동 없이 구현하게 해 주지만, 자바 어노테이션의 제약 때문에 조인 매핑처럼 가장 강력한 매핑은 표현하지 못한다는 대가가 있다.',
 '## 핵심
- `@Select("SELECT ... WHERE id = #{id}")`처럼 쓴다. 파라미터 규칙(`#{}`)은 XML과 같다.
- `@Options(useGeneratedKeys = true, keyProperty = "id")`로 생성 키를 받는다.
- SQL을 문자열 배열로 주면 MyBatis가 각 조각 사이에 공백을 넣어 하나로 합친다.
- 같은 Mapper 안에서 어노테이션 메서드와 XML 메서드를 섞어 쓸 수 있다(같은 메서드를 양쪽에 정의하면 오류).

## 언제 XML을 쓰나
- 동적 SQL(`<if>`, `<foreach>`), 긴 조인, resultMap 중첩 매핑은 XML이 낫다. 문서도 복잡하고 유연해야 하는 매핑에는 자바 어노테이션이 제한적이라고 밝힌다.
- 조인 매핑은 어노테이션 API로 지원되지 않는다.

## 주의
`@Options`를 붙이면 적지 않은 속성까지 기본값이 적용되므로, 그 기본값이 기대와 다른 결과를 만들지 않는지 확인한다.',
 '비유하자면 어노테이션 매퍼는 책 본문 옆 여백에 짧은 메모를 적어 두는 것과 같아요. MyBatis는 원래 SQL을 XML 파일에 적는 프레임워크였고, MyBatis 3부터는 자바 어노테이션으로도 매핑 구문을 적을 수 있게 되었어요.

## 용어
- **Mapper 인터페이스**: 매핑된 SQL 구문을 실행하는 메서드를 모아 둔 자바 인터페이스예요. 다른 인터페이스를 구현하거나 클래스를 상속할 필요가 없어요.
- **어노테이션**: `@Select`·`@Insert`처럼 메서드에 붙여, 그 메서드가 실행할 SQL을 적는 표시예요.
- **`#{param1}`·`@Param`**: 파라미터가 여러 개면 `#{param1}`, `#{param2}`처럼 순서대로 이름이 붙고, `@Param("name")`을 달면 원하는 이름으로 부를 수 있어요.

Mapper 메서드의 이름이 곧 실행할 구문의 ID라서, 메서드 위에 붙은 어노테이션을 보면 어떤 SQL이 실행되는지 알 수 있어요. 조인처럼 복잡한 매핑은 어노테이션으로 표현하기 어려우니, 그런 결과 매핑은 XML `<resultMap>`에 두고 `@ResultMap`으로 가져다 쓸 수 있어요.', '## 핵심
- `@Select`·`@Insert`·`@Update`·`@Delete`는 실행할 SQL을 문자열 하나 또는 문자열 배열로 받는다. 배열을 주면 MyBatis가 공백을 넣어 하나로 합쳐 주므로 줄을 나눌 때 생기는 공백 누락을 줄여 준다.
- 파라미터가 여러 개면 기본 이름은 `#{param1}`, `#{param2}` 순서다. `@Param("person")`을 붙이면 `#{person}`으로 부를 수 있다.
- `@Options(useGeneratedKeys = true, keyProperty = "id")`처럼 구문 옵션을 한곳에서 정한다.
- XML에 정의한 `<resultMap>`은 `@ResultMap("id")`로 재사용할 수 있다.

## 순서
1. Mapper 메서드를 호출하면 그 호출이 대응하는 SqlSession 구문 실행 메서드에 연결된다.
2. MyBatis는 메서드 이름을 매핑된 구문의 ID로 보고 그 구문을 찾는다.
3. 파라미터를 `#{}` 자리에 채워 SQL을 실행하고, 결과를 반환 타입이나 `@Results`·`@ResultMap` 규칙대로 객체로 만든다.

메서드 이름이 곧 구문 ID이기 때문에, 같은 메서드 시그니처를 두 인터페이스에 두는 것은 허용되지 않는다.

## 주의
- `@Options`를 쓰면 적지 않은 속성도 모두 기본값으로 채워진다. 자바 어노테이션은 null을 줄 수 없기 때문이다. 예를 들어 `useCache`·`flushCache` 기본값이 의도와 맞는지 확인한다.
- `@SelectKey`를 함께 쓰면 `@Options`의 keyProperty 설정은 무시된다.', 'MyBatis는 처음부터 XML 기반 프레임워크였고, MyBatis 3에서 자바 설정 API가 생기면서 어노테이션 설정이 그 위에 얹혔다. 그래서 어노테이션은 XML과 같은 기반 위의 다른 표현이지, 별도 엔진이 아니다.

## 포기한 것
- 문서가 직접 밝히듯 복잡하고 유연해야 하는 매핑에서 자바 어노테이션은 제한적이다. 특히 조인 매핑은 어노테이션 API로 지원되지 않는데, 자바 어노테이션이 순환 참조를 허용하지 않기 때문이다. `@One`·`@Many`는 별도 select를 부르는 방식이 중심이 된다.
- `@Options`는 속성을 비워 둘 수 없어서, 하나만 바꾸려 해도 나머지 기본값이 함께 적용된다. 문서도 이 기본값이 기대하지 않은 결과를 만들지 않게 주의하라고 한다.

## 다른 선택지
- `@SelectProvider` 같은 Provider 어노테이션은 SQL을 돌려주는 클래스·메서드를 지정해, 실행할 때 SQL을 만든다. 동적 SQL을 문자열 안 `<script>`보다 읽기 쉽게 만드는 대안이다.
- 결과 매핑이 복잡하면 XML `<resultMap>`을 두고 `@ResultMap`으로 참조해 섞어 쓸 수 있다.

그래서 조인 매핑이 필요한 구문은 XML `<resultMap>`에 두고, 간단한 매핑 구문만 어노테이션으로 적는 식으로 나눠 쓸 수 있다.',
 '@Mapper
public interface FollowMapper {

    @Select("SELECT COUNT(*) FROM follows WHERE following_id = #{userId}")
    long countFollowers(long userId);

    @Insert("INSERT INTO follows (follower_id, following_id) VALUES (#{followerId}, #{followingId})")
    int insert(@Param("followerId") long followerId, @Param("followingId") long followingId);

    @Select("""
            SELECT u.id, u.nickname
            FROM follows f JOIN users u ON u.id = f.follower_id
            WHERE f.following_id = #{userId}
            ORDER BY f.created_at DESC
            """)
    List<FollowerRow> findFollowers(long userId);
}',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/java-api.html'),

-- data/seed/concepts/mybatis/association-collection.md
('연관 매핑 (<association>·<collection>)', 'mybatis', 'JUNIOR',
 '`<association>`은 객체 하나(has-one, 블로그의 작가), `<collection>`은 객체 목록(블로그의 글들)을 결과 매핑 안에 채운다. 둘 다 다른 select를 부르는 중첩 select와, 조인 결과를 resultMap으로 나누는 중첩 결과 중 하나로 쓴다.',
 '블로그 객체 안에 "작가 한 명"을 넣는 칸이 association, "글 여러 개"를 넣는 칸이 collection이에요. 따로 물어봐서 채울지, 한 번에 합쳐 받은 표에서 나눠 채울지 고를 수 있어요.', '`<association>`은 `javaType`, `<collection>`은 `ofType`으로 대상 타입을 적고, `select`+`column`(중첩 select)이나 안쪽 매핑·`resultMap`(중첩 결과)으로 채운다. 재사용하는 resultMap은 `columnPrefix`로 컬럼 접두어를 맞춘다.', '연관 객체를 별도 구문으로 읽을지 조인 결과에서 나눌지를 `select`↔`resultMap` 속성으로 고르게 했다. 다만 중첩 결과는 SQL(조인·별칭)도 함께 바꿔야 한다. 중첩 select는 구문이 단순한 대신 실행 횟수가 늘고, 중첩 결과는 한 번에 읽는 대신 별칭·id·접두어 관리를 떠안는다.',
 '## 핵심
- `<association property="author" javaType="Author">`는 한 객체, `<collection property="posts" ofType="Post">`는 List 안 요소 타입을 적는다.
- 중첩 select: `select="selectAuthor" column="author_id"`로 다른 구문을 부르고, `column` 값을 그 구문의 파라미터로 넘긴다.
- 중첩 결과: 조인한 하나의 ResultSet을 안쪽 매핑이나 `resultMap="authorResult"`로 나눠 담는다.
- 같은 resultMap을 다른 컬럼 묶음에 다시 쓸 때는 `columnPrefix="co_"`로 접두어를 붙인 컬럼을 읽게 한다.

## 주의
- 중첩 결과 매핑에서는 각 단계에 `<id>`를 두어 같은 행을 하나로 묶게 한다. 기본키가 가장 좋은 선택이다.
- 큰 목록에 중첩 select를 쓰면 행마다 구문이 실행된다. 목록 화면은 조인 + 중첩 결과를 먼저 검토하기를 권한다 (N+1 카드 참고).',
 '택배 상자 안에 작은 상자를 넣는 모습을 떠올려 보세요. 큰 상자(블로그)에는 작가 상자 하나(association)와 글 상자 여러 개(collection)가 들어가요. 작은 상자를 채우는 방법은 두 가지예요. 작가 정보를 따로 한 번 더 물어보고 받아서 넣는 방법(중첩 select), 그리고 처음부터 블로그와 작가를 합친 큰 표를 받아 칸을 나눠 넣는 방법(중첩 결과)이에요.

## 용어
- **resultMap**: SQL 결과의 칸을 자바 객체의 어느 속성에 담을지 적어 둔 대응표예요.
- **has-one**: "하나를 가진다"는 관계예요. 블로그는 작가 한 명을 가져요.
- **javaType / ofType**: 채울 객체의 자바 타입이에요. ofType은 목록 안에 든 요소의 타입이에요.
- **중첩 select**: 연관 객체를 다른 SELECT 구문을 한 번 더 실행해 채우는 방법이에요.
- **중첩 결과**: 여러 테이블을 조인한 한 번의 결과에서 연관 객체를 나눠 채우는 방법이에요.
- **columnPrefix**: `co_`처럼 컬럼 이름 앞에 붙은 접두어를 떼고 읽게 하는 속성이에요.

## 언제 보게 되나
AI가 만든 매퍼 XML의 `<resultMap>` 안에서 `<association>`·`<collection>` 줄을 보게 돼요. 상세 화면처럼 객체 안에 객체가 필요할 때 쓰여요.', '## 핵심
- 중첩 select의 `column`은 값을 대상 select의 파라미터로 넘긴다. 복합키는 `column="{prop1=col1,prop2=col2}"`로 여러 컬럼을 넘긴다.
- 중첩 결과는 안쪽에 `<id>`·`<result>`를 바로 적는 방식과, 외부 `<resultMap>`을 `resultMap` 속성으로 참조하는 방식이 있다. 외부 참조는 Author 매핑을 다른 곳에서 재사용하게 해 준다.
- `<collection>`의 `ofType`은 자바빈 프로퍼티 타입(List)과 컬렉션 요소 타입(Post)을 구분하려고 필요하다. 중첩 select에서 `javaType="ArrayList"`는 생략할 수 있다.
- 작가(author)와 공동 작가(coAuthor)처럼 같은 타입이 두 번 나오면 하나의 `authorResult`를 두고 공동 작가 쪽에 `columnPrefix="co_"`를 준다.

## 순서
1. SQL에서 조인 컬럼에 겹치지 않는 별칭을 준다 (`author_id`, `co_author_id`).
2. 부모 resultMap에 부모 `<id>`·`<result>`를 적는다.
3. `<association>`·`<collection>`에 안쪽 매핑을 적거나 `resultMap`·`columnPrefix`로 외부 매핑을 연결한다.

별칭을 먼저 정해야 3단계에서 어떤 컬럼을 어느 객체로 보낼지, 접두어를 무엇으로 둘지 정할 수 있다.

## 주의
- 자식 객체는 기본적으로 매핑할 컬럼 중 하나라도 null이 아니면 만들어진다. 특정 컬럼이 있을 때만 만들려면 `notNullColumn`을 쓴다.
- `columnPrefix`를 줬다면 SQL 별칭도 그 접두어로 시작해야 값이 채워진다.', '## 설계 의도
`<association>`과 `<collection>`은 같은 속성 체계를 써서 has-one과 목록을 같은 방식으로 익히게 한다. 채우는 전략은 `select`↔`resultMap` 속성으로 고르지만, 중첩 결과는 SQL(조인·별칭)도 함께 바꿔야 한다. `resultMap` 속성은 다른 select를 호출하는 대신 쓰는 대체 방법으로, 조인한 ResultSet에서 반복되는 데이터를 결과맵을 "연결"해 다루게 한다.

## 다른 선택지와 기준
- 매핑을 재사용해야 하면 외부 resultMap + `columnPrefix`, 한 곳에서만 쓰면 안쪽에 내포한 매핑이 읽기 쉽다. 문서는 재사용성을 원하면 긴 형태를 쓸 수 있다고 소개한다.
- 한 건만 읽는 상세 화면이고 연관 구문을 따로 재사용하고 싶다면 중첩 select로 구문을 작게 두는 선택도 있다.

## 위험
- 문서도 복잡한 association·collection 매핑은 어려운 주제라고 인정한다. 단계를 한 번에 깊게 쌓지 말고 조금씩 늘리며 테스트로 확인하는 편이 좋다.',
 '<mapper namespace="com.example.blog.BlogMapper">
  <!-- 작가 매핑 한 벌을 author와 coAuthor에 함께 쓴다 -->
  <resultMap id="authorResult" type="Author">
    <id property="id" column="author_id"/>
    <result property="username" column="author_username"/>
  </resultMap>

  <resultMap id="blogResult" type="Blog">
    <id property="id" column="blog_id"/>
    <result property="title" column="blog_title"/>
    <association property="author" resultMap="authorResult"/>
    <!-- 중첩 select로 채우면: <association property="author" column="author_id" javaType="Author" select="selectAuthor"/> -->
    <association property="coAuthor" resultMap="authorResult" columnPrefix="co_"/>
    <collection property="posts" ofType="Post">
      <id property="id" column="post_id"/>
      <result property="subject" column="post_subject"/>
    </collection>
  </resultMap>

  <select id="selectBlog" resultMap="blogResult">
    SELECT b.id AS blog_id, b.title AS blog_title,
           a.id AS author_id, a.username AS author_username,
           ca.id AS co_author_id, ca.username AS co_author_username,
           p.id AS post_id, p.subject AS post_subject
    FROM blog b
    JOIN author a ON a.id = b.author_id
    LEFT JOIN author ca ON ca.id = b.co_author_id
    LEFT JOIN post p ON p.blog_id = b.id
    WHERE b.id = #{id}
  </select>
</mapper>',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/sqlmap-xml.html'),

-- data/seed/concepts/mybatis/dynamic-sql.md
('동적 SQL', 'mybatis', 'JUNIOR',
 '동적 SQL은 조건에 따라 SQL 일부를 넣거나 빼는 MyBatis 기능이다. <if>, <where>, <choose>, <foreach>, <set> 태그를 쓴다.',
 '검색 화면에서 사용자가 채운 칸만 조건으로 쓰고 싶을 때, 상황에 맞게 SQL 문장 조각을 끼웠다 뺐다 해 주는 기능이에요. 쉼표나 AND를 손으로 맞추지 않아도 돼요.', '매퍼 XML에서 `<if>`·`<choose>`·`<where>`·`<set>`·`<trim>`·`<foreach>`·`<bind>`로 SQL을 조건부로 조립한다. 조건식은 OGNL 표현식으로 쓴다.', '문자열을 이어 붙이는 대신 태그로 SQL 구조를 표현해 공백·쉼표 실수를 줄인다. 대신 실제로 실행될 SQL이 화면에 그대로 보이지 않아 조건이 모두 빠졌을 때의 결과를 따로 따져야 한다.',
 '## 핵심
- `<where>`는 안쪽 조건이 하나라도 있으면 WHERE를 붙이고, 맨 앞의 AND·OR를 정리한다.
- `<foreach>`는 `IN (...)` 목록이나 여러 행 INSERT에 쓴다.
- `<set>`은 수정할 필드만 골라 UPDATE할 때 끝의 쉼표를 정리한다.

## 주의
- `<foreach>`에 빈 목록이 들어오면 `IN ()`이 되어 SQL 오류가 난다. 호출 전에 빈 목록을 처리한다.
- 조건이 모두 빠지면 전체 조회·전체 수정이 될 수 있다. 특히 UPDATE·DELETE에서 조심한다.',
 '동적 SQL은 레고 블록 조립과 비슷해요. 기본 판(SELECT ... FROM)은 늘 깔고, 사용자가 제목을 입력했으면 "제목 블록", 작성자를 골랐으면 "작성자 블록"을 그때그때 끼워요.

## 용어
- **조건(test)**: `<if test="title != null">`처럼 "이 값이 있으면"을 적는 부분이에요.
- **`<where>`**: 조건이 하나라도 붙으면 `WHERE`를 대신 써 주고, 맨 앞에 남은 `AND`·`OR`를 지워 주는 태그예요.
- **`<foreach>`**: 목록에 든 값을 하나씩 꺼내 `IN (1, 2, 3)` 같은 모양을 만들어 줘요.

자바 코드로 SQL 문자열을 직접 붙이다 보면 공백이나 쉼표를 하나 빠뜨려서 오류가 나기 쉬워요. 검색·필터 화면이나 일부 칸만 바꾸는 수정 기능의 매퍼 XML을 열면 이 태그들을 만나게 될 거예요.', '## 핵심
- `<if test="...">`: 조건이 참일 때만 안쪽 SQL을 넣는다. 가장 많이 쓰는 태그다.
- `<choose>`·`<when>`·`<otherwise>`: 자바의 switch처럼 여러 경우 중 하나만 고른다.
- `<where>`: 안쪽에서 내용이 나오면 `WHERE`를 붙이고, 내용이 `AND`·`OR`로 시작하면 그것을 지운다.
- `<set>`: UPDATE에서 `SET`을 붙이고 끝에 남는 쉼표를 지운다.
- `<foreach collection item index open separator close>`: List·Set·배열·Map을 돌며 반복한다. Map이면 index가 키, item이 값이 된다.

## 순서
1. 매퍼 메서드가 호출되면 파라미터 객체를 기준으로 각 태그의 `test`를 평가한다.
2. 참인 조각만 남겨 SQL 문장을 만든다.
3. `<where>`·`<set>`이 앞뒤 키워드와 구분자를 정리한 뒤 `#{}` 자리에 값을 바인딩해 실행한다.

`<where>` 없이 `WHERE` 뒤에 `<if>`만 두면, 조건이 모두 빠질 때 `SELECT * FROM BLOG WHERE`가, 첫 조건만 빠질 때 `WHERE AND ...`가 만들어져 실패한다. 그래서 정리 태그가 조건 조립 뒤에 동작해야 한다.

## 주의
- 어노테이션 매퍼에서 동적 태그를 쓰려면 SQL 전체를 `<script>`로 감싸야 한다.
- LIKE 패턴처럼 값을 가공할 때는 `<bind>`로 변수를 만들어 `#{pattern}`으로 쓰면 된다.', '## 설계 의도
MyBatis 3는 이전 버전보다 익혀야 할 엘리먼트를 절반 이하로 줄이고, 나머지 분기는 OGNL 표현식에 맡겼다. 태그 수를 줄인 대신 조건 로직이 `test` 문자열 안으로 들어가므로, 컴파일 시점 검사는 받지 못한다.

`<where>`와 `<set>`은 사실 `<trim>`의 특수한 형태다. `<trim prefix="WHERE" prefixOverrides="AND |OR ">`가 `<where>`와 같고, `<trim prefix="SET" suffixOverrides=",">`가 `<set>`과 같다. 기본 태그가 기대와 다르게 동작하면 `<trim>`으로 직접 규칙을 정하면 된다.

## 다른 선택지
- MyBatis 3.2부터 스크립트 언어를 플러그인으로 바꿀 수 있다. 기본 `xml` 언어는 동적 태그를 모두 쓸 수 있고, `raw` 언어는 동적 태그 없이 파라미터만 치환해 조금 더 빠르다. 구문에 `lang="raw"`나 `@Lang(RawLanguageDriver.class)`로 지정한다.
- `_databaseId` 변수로 데이터베이스 제품별 SQL을 한 구문 안에서 나눌 수 있다.

## 위험
조건이 모두 거짓이면 `<where>`는 WHERE 자체를 만들지 않으므로 전체 행이 대상이 된다. 조회에서는 성능 문제, UPDATE·DELETE에서는 데이터 사고로 이어지므로 필수 조건은 태그 밖에 고정해 둔다.',
 '<select id="search" resultType="Concept">
  SELECT id, name, category, difficulty FROM concepts
  <where>
    status = ''PUBLISHED''
    <if test="keyword != null and keyword != ''''">
      AND name LIKE CONCAT(''%'', #{keyword}, ''%'')
    </if>
    <if test="category != null">AND category = #{category}</if>
    <if test="ids != null and ids.size() > 0">
      AND id IN
      <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
    </if>
  </where>
</select>',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/dynamic-sql.html'),

-- data/seed/concepts/mybatis/foreach-batch.md
('<foreach>로 IN 목록·여러 행 넣기', 'mybatis', 'JUNIOR',
 '`<foreach>`는 List·배열·Map 같은 컬렉션을 돌며 SQL 조각을 반복해 만드는 동적 SQL 태그다. `open`·`separator`·`close`로 `IN (1, 2, 3)` 같은 목록이나 여러 행 INSERT의 값 목록을 만든다.',
 '장바구니에 담긴 물건 번호를 하나씩 꺼내 쉼표로 이어 `(1, 2, 3)` 같은 목록을 만들어 주는 태그예요. 목록이 길어져도 SQL을 손으로 늘려 쓰지 않아도 돼요.', '`<foreach collection item index open separator close>`가 컬렉션 요소마다 안쪽 SQL을 반복하고, 사이에 구분자를, 앞뒤에 여는·닫는 문자열을 붙인다. List·Set·배열은 index가 순번, Map은 index가 키, item이 값이다.', '반복 조립을 태그 속성으로 선언해 쉼표·괄호 실수를 없앤다. 대신 목록 크기에 따라 SQL 길이가 달라지므로, 빈 목록과 아주 긴 목록에서 어떤 SQL이 나가는지는 호출하는 쪽이 따로 챙겨야 한다.',
 '## 핵심
- `collection`에 반복할 컬렉션을, `item`에 요소를 받을 변수 이름을, `index`에 순번(Map이면 키) 변수 이름을 적는다.
- `open`·`close`는 반복 전체의 앞뒤 문자열, `separator`는 반복 사이에 넣을 구분자다.
- 안쪽에서는 `#{item}`처럼 `#{}`로 값을 바인딩한다.
- IN 조건이 대표적인 쓰임이고, `separator=","`로 `(…), (…)`를 이어 여러 행 INSERT의 VALUES 목록도 만든다.

## 주의
- 빈 목록이 들어올 수 있다면 매퍼를 부르기 전에 서비스에서 걸러 두기를 권한다 (비었으면 빈 결과를 바로 돌려준다). `<if>`로 IN 조건을 감싸기만 하면 목록이 비었을 때 조건이 통째로 빠져 전체 행이 대상이 된다.
- 목록 값을 `${}`로 이어 붙이는 대신 `#{item}`으로 바인딩한다.',
 '구슬 목걸이를 꿰는 장면을 떠올려 보세요. 구슬(목록의 값)을 하나씩 꺼내 꿰고, 구슬 사이에는 매듭(쉼표)을 짓고, 양 끝에는 고리(괄호)를 달아요. `<foreach>`가 이 일을 해요. `[3, 5, 8]`이라는 목록을 받으면 `(3, 5, 8)` 모양을 만들어 `WHERE id IN` 뒤에 붙여 줘요. 여러 사람을 한 번에 회원 가입시킬 때처럼, 여러 줄을 한 번에 INSERT하는 SQL을 만들 때도 같은 방식으로 써요.

## 용어
- **컬렉션**: List, Set, 배열, Map처럼 값을 여러 개 담은 묶음이에요.
- **item**: 반복할 때마다 꺼낸 값 하나를 부르는 이름이에요.
- **separator**: 값과 값 사이에 넣을 글자예요. 보통 쉼표예요.
- **open / close**: 맨 앞과 맨 뒤에 붙일 글자예요. 예: `(`와 `)`.
- **IN 조건**: "이 목록 안에 있는 것만"을 뜻하는 SQL 조건이에요.

## 언제 보게 되나
선택한 여러 항목을 한 번에 조회·삭제하거나, 여러 줄을 한 번에 저장하는 기능에서 AI가 쓴 매퍼 XML의 `<foreach>`를 보게 돼요.', '## 핵심
- 컬렉션 파라미터로 List·Set 같은 반복 가능한 객체, 배열, Map을 넘길 수 있다. 반복 가능한 객체·배열에서 `index`는 현재 몇 번째 반복인지, `item`은 꺼낸 요소다. Map에서는 `index`가 키, `item`이 값이다.
- `collection` 속성에는 보통 매퍼 메서드 파라미터 이름을 적는다. 예제처럼 `@Param("ids")`를 붙였다면 `collection="ids"`다.
- 요소가 객체면 `#{item.username}`처럼 프로퍼티를 꺼내 쓴다.

## 순서
1. `collection`에서 컬렉션을 꺼낸다.
2. `open` 문자열을 붙인다.
3. 요소마다 `item`(과 `index`)에 값을 담고 안쪽 SQL을 만든다. 두 번째 요소부터는 앞에 `separator`를 넣는다.
4. `close` 문자열을 붙인다.

구분자를 반복 "사이"에만 넣기 때문에 마지막에 남는 쉼표를 손으로 지울 필요가 없다.

## 주의
- 문서 예제처럼 `open="ID in ("`까지 `<foreach>`에 넣고 `<where>`로 감싸면, 조건 키워드도 반복 결과에 따라 붙는다. 목록이 비었을 때 의도와 다른 SQL이 될 수 있으니 빈 목록 처리를 먼저 정한다.
- 목록이 아주 길면 SQL 한 문장도 그만큼 길어진다. 한 번에 넘길 개수를 나눠 호출하기를 권한다.', '## 설계 의도
MyBatis 3는 동적 SQL 엘리먼트를 `if`·`choose`·`trim`·`foreach` 정도로 줄이고 조건은 OGNL 표현식에 맡겼다. `<foreach>`는 그중 반복을 맡아, 공백이나 쉼표를 빠뜨리기 쉬운 문자열 조립을 `open`·`separator`·`close` 선언으로 바꾼다. 문서가 말하듯 JDBC로 동적 SQL을 만들 때의 어려움을 덜어 주는 쪽을 택했다.

## 다른 선택지와 기준
- 어노테이션 매퍼에서도 SQL을 `<script>`로 감싸면 `<foreach>`를 쓸 수 있다. 짧은 IN 조회는 어노테이션, 여러 행 INSERT처럼 긴 구문은 XML이 읽기 쉽다.
- 값을 가공해 써야 하면 `<bind>`로 OGNL 변수를 만들어 `#{}`로 넘긴다.

## 위험
- 목록 크기가 SQL 모양을 바꾸므로, 빈 목록·한 개·여러 개 경우를 각각 테스트해 두는 편이 좋다. 특히 DELETE·UPDATE의 IN 조건이 빠지면 대상이 넓어질 수 있으니 필수 조건은 태그 밖에 고정해 둔다.
- 여러 행 INSERT를 한 문장으로 보내는 방식은 데이터베이스가 다중 레코드 입력을 지원해야 쓸 수 있다.',
 '<mapper namespace="com.example.user.UserMapper">
  <!-- List<User> findByIds(@Param("ids") List<Long> ids)
       ids가 비었으면 서비스에서 매퍼를 부르지 않고 빈 목록을 돌려준다 -->
  <select id="findByIds" resultType="User">
    SELECT id, username, email FROM users
    WHERE deleted = 0
      AND id IN
      <foreach collection="ids" item="id" open="(" separator="," close=")">
        #{id}
      </foreach>
  </select>

  <!-- int insertAll(@Param("users") List<User> users): 여러 행을 한 문장으로 -->
  <insert id="insertAll">
    INSERT INTO users (username, email) VALUES
    <foreach collection="users" item="u" separator=",">
      (#{u.username}, #{u.email})
    </foreach>
  </insert>
</mapper>',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/dynamic-sql.html'),

-- data/seed/concepts/mybatis/generated-keys.md
('생성 키 받기 (useGeneratedKeys)', 'mybatis', 'BEGINNER',
 'MySQL·SQL Server처럼 자동 생성 키를 지원하는 DB에서는 useGeneratedKeys와 keyProperty로, DB가 만든 키를 INSERT에 넘긴 파라미터 객체의 프로퍼티에 받을 수 있다. 내부적으로는 JDBC getGeneratedKeys 메서드를 쓴다.',
 '새 글을 저장하면 DB가 글 번호(id)를 알아서 매겨 줘요. `useGeneratedKeys`를 켜면 DB가 만든 그 번호를, 저장할 때 넘긴 객체에 바로 받아 올 수 있어요.', '`<insert useGeneratedKeys="true" keyProperty="id">`는 JDBC `getGeneratedKeys`로 DB가 만든 키를 읽어 파라미터 객체의 `id` 프로퍼티에 넣는다. 자동 생성 키가 없는 DB는 `<selectKey>`를 쓴다.', '키 생성을 DB에 맡기고 드라이버의 `getGeneratedKeys`로 돌려받는 방식은 단순하지만, 결과가 반환값이 아니라 파라미터 객체 변경으로 전달되고 DB마다 지원 방식이 다르다는 대가가 있다.',
 '## 핵심
- `<insert useGeneratedKeys="true" keyProperty="id">`: DB가 만든 키를 파라미터 객체의 `id` 필드에 넣는다.
- `keyProperty`는 `getGeneratedKeys`나 `<selectKey>`가 돌려준 키를 넣을 프로퍼티이고, 키 칼럼이 여러 개면 쉼표로 나열한다. id는 파라미터 객체에서 꺼낸다.
- 두 속성은 insert·update 구문에만 적용되고, `useGeneratedKeys`의 기본값은 false다.

## 주의
- 자동 생성 키를 지원하지 않는 DB에서는 `<selectKey>`로 키를 INSERT 전(BEFORE)이나 후(AFTER)에 조회해 프로퍼티에 넣는다.
- 키 칼럼이 테이블의 첫 번째 칼럼이 아닌 DB(PostgreSQL 등)에서는 `keyColumn`으로 칼럼 이름을 지정해야 한다.',
 '비유하자면 은행 번호표와 같아요. 번호는 내가 정하지 않고 기계(DB)가 매겨 주며, 그 종이를 손에 쥐어야(객체에 채워져야) 다음 일을 할 수 있어요.

## 용어
- **자동 생성 키**: MySQL의 AUTO_INCREMENT처럼 DB가 새 행마다 알아서 매기는 번호예요.
- **useGeneratedKeys**: "DB가 만든 번호를 받아 와 줘"라는 스위치예요. 켜지 않으면 받아 오지 않아요.
- **keyProperty**: 받아 온 번호를 객체의 어느 칸(필드)에 넣을지 정하는 이름이에요.

MySQL이나 SQL Server처럼 자동 생성 키를 지원하는 DB라면 `<insert>`에 `useGeneratedKeys`와 `keyProperty` 두 속성만 붙이면 돼요. 자동 생성 키를 지원하지 않는 DB에서는 `<selectKey>`라는 다른 방법으로 비슷한 효과를 낼 수 있어요.', '## 핵심
- `useGeneratedKeys`는 insert·update에만 적용되며 기본값은 false다. 켜면 MyBatis가 JDBC `getGeneratedKeys` 메서드를 사용한다.
- `keyProperty`는 돌려받은 키를 넣을 프로퍼티 이름이다. 기본값은 설정하지 않음이고, 키 칼럼이 여러 개면 쉼표로 나열한다.
- `keyColumn`은 키 칼럼이 테이블의 첫 번째 칼럼이 아닌 DB(PostgreSQL 등)에서만 필요하다.
- `<foreach>`로 여러 행을 한 번에 넣는 INSERT에도 같은 속성을 붙이는 예가 문서에 있다.

## 순서
1. 파라미터 객체의 프로퍼티 값이 `#{}` 자리에 바인딩되어 INSERT가 실행된다.
2. DB가 AUTO_INCREMENT 등으로 키를 만든다.
3. MyBatis가 `getGeneratedKeys`로 키를 읽어 `keyProperty`에 지정한 프로퍼티에 넣는다.
4. 호출한 쪽은 파라미터 객체에서 키를 꺼낸다.

키는 INSERT가 끝나야 존재하므로 3단계는 반드시 실행 뒤에 온다. 그래서 키를 받을 곳은 메서드 반환값이 아니라 이미 넘긴 파라미터 객체다.

## 주의
- 자동 생성 키를 지원하지 않는 DB에서는 이 설정 대신 `<selectKey>`로 키를 만든다.', '## 설계 의도
MyBatis는 키 생성을 직접 하지 않고 JDBC 드라이버의 `getGeneratedKeys`에 위임한다. 덕분에 MySQL·SQL Server처럼 자동 생성 키를 지원하는 DB에서는 속성 두 개로 끝나지만, 결과를 파라미터 객체에 써 넣는 부수 효과로 전달한다는 점을 받아들여야 한다.

## 다른 선택지
- `<selectKey keyProperty order>`: 키를 구하는 별도 SQL을 둔다. `order="BEFORE"`면 키를 먼저 조회해 프로퍼티에 넣은 뒤 INSERT를 실행하고, `AFTER`면 INSERT 뒤에 selectKey를 실행한다. 자동 생성 키가 없는 DB에서 비슷한 효과를 낸다.

## 위험
- 오라클 같은 DB는 insert 구문 안에서 일관된 호출 형태로 키를 처리하므로, 키를 얻는 방식이 DB마다 다르다는 점을 매퍼를 옮길 때 다시 확인해야 한다.',
 'public class PostInsert {            // 키를 받으려면 가변 객체
    private Long id;
    private final long userId;
    private final String title;
    // 생성자, getter, setId 생략
}

<insert id="insert" useGeneratedKeys="true" keyProperty="id">
  INSERT INTO posts (user_id, title) VALUES (#{userId}, #{title})
</insert>

PostInsert param = new PostInsert(userId, req.title());
int rows = postMapper.insert(param);   // rows = 1 (행 수)
long newId = param.getId();            // 생성된 id',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/sqlmap-xml.html'),

-- data/seed/concepts/mybatis/hash-vs-dollar.md
('#{}와 ${}의 차이 (SQL 인젝션)', 'mybatis', 'JUNIOR',
 'MyBatis의 #{}는 PreparedStatement 파라미터(?)를 만들어 그 자리에 값을 설정하고, ${}는 문자열을 바꾸거나 이스케이프하지 않고 SQL 구문에 그대로 넣는다. 사용자 입력을 ${}로 넘기면 SQL 주입 공격에 노출된다.',
 '`#{}`는 SQL의 `?` 자리에 값을 따로 채워 넣고, `${}`는 글자를 SQL 문장에 그대로 끼워 넣어요. 사용자가 입력한 값은 꼭 봉투(`#{}`)에 넣어야 안전해요.', '`#{value}`는 "prepared" 되어 PreparedStatement 파라미터(`?`)에 값이 설정되고, `${column}`은 지정한 문자열로 직접 대체되며 이스케이프되지 않는다. `${}`는 테이블·칼럼 이름처럼 SQL 메타데이터가 동적일 때 유용하다.', '`#{}`는 PreparedStatement 파라미터로 값을 안전하게 넣고, `${}`는 칼럼 이름이나 ORDER BY처럼 구문 자체를 바꾸는 문자열 대체를 맡는다. 대신 `${}`는 이스케이프를 하지 않으므로 사용자 입력 검사는 호출하는 쪽이 직접 해야 한다.',
 '## 핵심
- `#{}`를 쓰면 MyBatis가 PreparedStatement 파라미터를 만들고, JDBC에서 `?`로 값을 넘기는 것과 같은 방식으로 동작한다.
- `${column}`은 지정한 문자열로 직접 대체되며, MyBatis는 그 문자열을 변경하거나 이스케이프하지 않는다.
- `${}`는 테이블·칼럼 이름 같은 SQL 메타데이터가 동적이거나, ORDER BY처럼 구문에 변하지 않는 값을 넣고 싶을 때 쓴다.

## 주의
- 사용자로부터 받은 값을 변경 없이 `${}`로 넘기면 SQL 주입 공격에 노출되므로 그렇게 쓰지 않는다.
- 사용자 입력을 다뤄야 한다면 언제나 직접 이스케이프하고 검사한다.',
 '식당 주문서를 떠올려 보세요. `#{}`는 주문서 양식의 "메뉴" 칸에 손님이 쓴 글자를 그대로 칸 안에만 적는 거예요. 손님이 "그리고 계산은 공짜"라고 써도 그냥 메뉴 이름으로 취급돼요. `${}`는 손님이 쓴 글자를 주방 지시서 본문에 그대로 옮겨 적는 거라, 엉뚱한 지시가 섞여 들어갈 수 있어요.

## 용어
- **바인딩**: SQL 문장은 먼저 정해 두고, 값만 나중에 정해진 자리에 끼워 넣는 일이에요.
- **SQL 인젝션**: 입력값에 SQL 조각을 섞어 원래 의도와 다른 쿼리를 실행시키는 공격이에요.
- **PreparedStatement**: 값 자리를 `?`로 비워 둔 SQL을 미리 준비해 두는 JDBC 방식이에요.

정렬할 칼럼 이름처럼 SQL 구조 자체가 바뀌어야 하는 자리에서는 `${}`가 쓰이기도 해요. 다만 사용자가 보낸 값을 그대로 `${}`에 넣는 건 안전하지 않아서, 그런 값은 직접 확인하고 이스케이프해야 해요.', '## 핵심
- `#{}`를 쓰면 MyBatis가 PreparedStatement 파라미터를 만들고 `?` 자리에 값을 설정한다.
- Integer·String 같은 단순 타입은 프로퍼티가 없어 파라미터 전체가 값을 대체하고, User 같은 객체를 넘기면 id·username 같은 프로퍼티를 찾아 PreparedStatement 파라미터로 전달한다.
- `${}`는 문자열을 그대로 SQL에 끼우며, MyBatis는 이 문자열을 바꾸거나 이스케이프하지 않는다.
- `${}`가 쓸모 있는 곳은 ORDER BY 대상이나 조회할 칼럼 이름처럼 SQL 메타데이터가 동적인 경우다.

## 순서
1. MyBatis가 구문을 읽을 때 `${}`는 먼저 문자열로 치환되어 SQL 텍스트의 일부가 된다.
2. `#{}` 자리는 "prepared" 되어 PreparedStatement의 `?` 파라미터가 된다.
3. `#{}`에 해당하는 값은 그 `?` 파라미터에 설정된다.

`${}`가 문장 구조를 만드는 단계에 끼어들기 때문에 입력에 따옴표나 키워드가 있으면 SQL 자체가 바뀐다. `#{}`는 구조가 정해진 뒤 값만 넣으므로 그럴 수 없다.

## 주의
- 사용자 입력을 `${}`로 넘기지 않는다. 사용자에게 받은 값을 변경 없이 구문에 넣으면 SQL 주입 공격에 노출될 수 있다.
- 사용자 입력이 섞일 수 있다면 그 값을 직접 이스케이프하고 검사한다.', '## 설계 의도
MyBatis는 `#{}`를 PreparedStatement 파라미터로 만들어, 안전한 바인딩을 기본 문법으로 둔다. 그러나 테이블·칼럼 이름이나 ORDER BY 대상은 PreparedStatement 파라미터로 바인딩할 수 없어서, 문자열 대체 `${}`를 별도 문법으로 남겼다.

## 포기한 것
`${}`에 대해 MyBatis는 이스케이프도 검사도 하지 않는다. 그래서 사용자 입력이라면 언제나 직접 이스케이프하고 검사해야 한다는 책임이 호출 코드에 남는다.

## 다른 선택지
- 값만 바뀌는 자리라면 `#{}`로 충분하다. `${}`는 테이블·칼럼 이름처럼 메타데이터가 바뀌는 자리로 좁혀 쓰는 편이 안전하다.
- 문서 예시처럼 칼럼 이름만 `${column}`으로 바꾸고 비교할 값은 `#{value}`로 두면, 문자열 대체를 칼럼 이름 한 곳으로 묶을 수 있다.

## 위험
사용자로부터 받은 값이 변경 없이 `${}`에 들어가면 SQL 주입 공격에 노출된다. `${}`를 쓰는 메서드는 그 문자열이 어디서 오는지 호출 경로까지 함께 검토해 보자.',
 '<!-- 위험: keyword에 따옴표와 OR 1=1을 넣으면 전체 조회 -->
<select id="searchUnsafe" resultType="Post">
  SELECT * FROM posts WHERE title LIKE ''%${keyword}%''
</select>

<!-- 안전 -->
<select id="search" resultType="Post">
  SELECT * FROM posts
  WHERE title LIKE CONCAT(''%'', #{keyword}, ''%'')
  ORDER BY
  <choose>
    <when test="sort == ''POPULAR''">like_count DESC</when>
    <otherwise>created_at DESC</otherwise>
  </choose>
</select>',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/sqlmap-xml.html'),

-- data/seed/concepts/mybatis/mapper-xml.md
('Mapper 인터페이스와 XML 매퍼', 'mybatis', 'BEGINNER',
 'MyBatis는 자바 인터페이스(Mapper)의 메서드와 XML에 적은 SQL을 연결한다. 메서드를 호출하면 연결된 SQL이 실행되고 결과가 객체로 매핑된다.',
 '자바 쪽에는 "이런 일을 해 줘"라는 메뉴판(인터페이스)만 두고, 실제 요리법(SQL)은 XML 파일에 따로 적어 두는 방식이에요. MyBatis가 둘을 이름으로 짝지어 줘요.', 'XML 매퍼의 `namespace`를 Mapper 인터페이스 전체 이름에, 구문 `id`를 메서드 이름에 맞추면 `session.getMapper(BlogMapper.class)`로 얻은 객체의 메서드 호출이 그 구문을 실행한다.', '문자열 구문 ID 호출 대신 인터페이스로 바인딩해 타입 안전성과 IDE 지원을 얻는다. 대가는 namespace·id라는 이름 규칙을 자바와 XML 두 곳에서 맞춰야 한다는 점이다.',
 '## 핵심
- XML의 `namespace`는 Mapper 인터페이스의 전체 이름, 각 SQL의 `id`는 메서드 이름과 같아야 한다.
- 파라미터는 `#{이름}`으로 받는다. 파라미터가 여러 개면 `@Param`으로 이름을 붙인다.
- `resultType`은 결과를 담을 클래스다. `map-underscore-to-camel-case`를 켜면 `created_at` 컬럼이 `createdAt` 필드로 들어간다.

## 주의
namespace나 id 오타는 실행 시점에 `Invalid bound statement` 오류로 드러난다.',
 '식당 메뉴판과 주방 레시피 북을 떠올려 보세요. 손님(서비스 코드)은 메뉴판에서 "1번 메뉴 주세요"라고만 말해요. 주방은 레시피 북에서 1번 메뉴 레시피를 찾아 요리하죠. 메뉴판이 Mapper 인터페이스, 레시피 북이 XML 매퍼예요.

## 용어
- **Mapper 인터페이스**: 메서드 이름·파라미터·반환 타입만 적힌 자바 인터페이스예요. 구현 클래스는 직접 만들지 않아요.
- **XML 매퍼**: `<select>`·`<insert>` 같은 태그 안에 SQL을 적어 둔 파일이에요. 한 파일에 여러 SQL을 둘 수 있어요.
- **namespace**: XML 매퍼가 어느 인터페이스 짝인지 알려 주는 이름표예요.

AI가 만든 스프링 프로젝트에서 `XxxMapper.java`와 `resources/mapper/XxxMapper.xml`이 쌍으로 보이면 이 구조예요. 메서드를 찾았는데 SQL이 안 보이면, 같은 이름의 XML 파일을 열어 보면 돼요.', '## 핵심
- `<mapper namespace="org.mybatis.example.BlogMapper">` 안의 `<select id="selectBlog">`는 전체 이름 `org.mybatis.example.BlogMapper.selectBlog`로 등록된다.
- 이 이름은 같은 이름의 Mapper 인터페이스 메서드와 바로 이어진다. 그래서 `mapper.selectBlog(101)`이 `session.selectOne("...selectBlog", 101)`과 같은 일을 한다.
- 인터페이스 방식은 문자열에 의존하지 않고, 반환 타입을 캐스팅할 필요가 없으며, IDE 도움을 받기 쉽다.
- 네임스페이스는 예전 버전에서는 선택이었지만 지금은 필수다.

## 순서
1. 설정의 `<mappers>`에 XML 매퍼를 등록하고 `SqlSessionFactory`를 만든다.
2. `SqlSession`을 열고 `getMapper(BlogMapper.class)`로 Mapper 인스턴스를 얻는다.
3. 메서드를 호출하면 namespace + 메서드 이름으로 구문을 찾아 실행한다.
4. 작업이 끝나면 try-with-resources로 `SqlSession`을 닫는다.

Mapper 인스턴스는 `SqlSession`에서 만들어지므로 세션보다 오래 살 수 없다. 그래서 세션을 먼저 열고 마지막에 닫는 순서가 된다.

## 주의
- `selectAllThings` 같은 짧은 이름은 모호하면 오류가 나니 되도록 전체 이름을 쓴다.
- `SqlSession`은 스레드에 안전하지 않다. static 필드나 인스턴스 필드에 두지 않는다.', '## 설계 의도
SQL을 XML로 분리한 것은 SQL을 일급 산출물로 다루려는 선택이다. 인터페이스 바인딩은 그 위에 타입 안전한 호출 경로를 얹는다. 대신 이름 일치라는 약속이 컴파일러 밖에 있어서, 어긋나면 실행 시점에야 드러난다.

## 수명 관리
문서가 권하는 스코프는 분명하다. `SqlSessionFactoryBuilder`는 메서드 스코프, `SqlSessionFactory`는 애플리케이션 스코프(다시 빌드하면 나쁜 냄새), `SqlSession`은 요청 또는 메서드 스코프, Mapper 인스턴스는 메서드 스코프다. 스코프를 잘못 잡으면 동시성 문제가 생긴다. 스프링 같은 DI 프레임워크를 쓰면 MyBatis-Spring이 세션과 매퍼를 빈으로 주입해 이 수명 관리를 대신 맡는다.

## 다른 선택지
- 같은 구문을 `@Select` 어노테이션으로 정의할 수 있다. 간단한 구문은 더 깔끔하지만 복잡한 구문에서는 제한적이라, 세부 매핑에는 XML이 여전히 필요하다.
- XML 설정 없이 `Configuration` 클래스로 자바 설정을 할 수도 있다.

어느 쪽이든 팀이 일관된 방식을 정하는 것이 중요하며, 어노테이션과 XML은 서로 쉽게 옮길 수 있다.',
 '@Mapper
public interface PostMapper {
    Post findById(long id);
    List<Post> findByUser(@Param("userId") long userId, @Param("size") int size);
}

<!-- resources/mapper/post/PostMapper.xml -->
<mapper namespace="com.example.post.PostMapper">
  <select id="findById" resultType="com.example.post.domain.Post">
    SELECT id, user_id, title, created_at FROM posts WHERE id = #{id}
  </select>
</mapper>',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/getting-started.html'),

-- data/seed/concepts/mybatis/mybatis-test.md
('매퍼 슬라이스 테스트 (@MybatisTest)', 'mybatis', 'JUNIOR',
 '@MybatisTest는 Mapper 인터페이스와 SqlSession을 시험하는 데 필요한 부분만 띄우는 테스트 애너테이션이다. 앱 전체를 올리지 않아 매퍼 SQL을 빠르게 실제로 실행해 볼 수 있다.',
 '자동차 전체를 몰아 보지 않고 엔진만 따로 떼어 시험대에 올리는 것과 같아요. @MybatisTest는 DB와 SQL 부분만 켜서 매퍼가 제대로 동작하는지 빠르게 확인해요.', '@MybatisTest는 SqlSessionFactory·SqlSessionTemplate·매퍼 인터페이스와 내장 DB만 구성하고, 테스트마다 트랜잭션을 롤백한다. 실제 DB는 @AutoConfigureTestDatabase(replace = NONE)로 쓴다.', '@MybatisTest는 일반 @Component를 빼고 MyBatis 관련 구성만 올려 속도와 격리를 얻는다. 대신 서비스와 함께 동작하는 흐름은 검증하지 못하므로 필요한 빈은 @Import로 직접 고른다.',
 '## 핵심
- 기본으로 `SqlSessionFactory`·`SqlSessionTemplate`과 매퍼 인터페이스를 구성하고, 내장 메모리 DB를 준비한다.
- 각 테스트는 트랜잭션 안에서 돌고 끝나면 롤백된다. 테스트끼리 데이터가 남지 않는다.
- 일반 `@Component` 빈(서비스 등)은 올라오지 않는다. 매퍼를 쓰는 DAO를 함께 시험하려면 `@Import(CityDao.class)`처럼 직접 가져온다.
- 실제 DB(예: 테스트용 MySQL)를 그대로 쓰려면 `@AutoConfigureTestDatabase(replace = Replace.NONE)`를 붙인다.
- `@WebMvcTest`처럼 다른 `@...Test`와 함께 써야 하면 `@MybatisTest` 대신 `@AutoConfigureMybatis`를 붙인다.

## 주의
- 기본 동작은 내장 메모리 DB로 바꾸는 것이다. MySQL 전용 문법을 쓰는 매퍼라면 `Replace.NONE`으로 실제 DB를 쓰는지 확인한다.
- `@MybatisTest`는 `@SpringBootApplication` 클래스를 찾아 쓴다. 그 클래스에 붙은 설정 때문에 예상하지 못한 오류가 나거나 필요 없는 빈이 올라올 수 있다.
- 매퍼 하나만 확인하는 테스트에 `@SpringBootTest`가 붙어 있으면 앱 전체를 띄우는지 확인한다. 매퍼만 볼 때는 `@MybatisTest` 슬라이스 테스트를 쓰는 편이 가볍다.',
 '매퍼에 적은 SQL은 문자열이라서, 실제로 DB에 보내 보기 전에는 맞는지 알기 어려워요. 그렇다고 테스트할 때마다 앱 전체를 켜면 느리고 상관없는 부분까지 함께 움직여요.

자동차 엔진을 시험대에 따로 올려 놓고 돌려 보는 것을 떠올려 보세요. 바퀴나 핸들은 없어도 엔진이 제대로 도는지는 확인할 수 있어요. `@MybatisTest`도 매퍼와 DB 연결에 필요한 부분만 켜요. 서비스나 컨트롤러 같은 다른 부품은 켜지 않아요.

## 용어
- **슬라이스 테스트**: 앱의 한 층(여기서는 DB 접근 층)만 잘라서 시험하는 테스트예요.
- **내장 메모리 DB**: 테스트하는 동안만 메모리에 만들어지는 임시 데이터베이스예요.
- **롤백**: 테스트에서 넣은 데이터를 끝날 때 되돌려 없애는 일이에요.

테스트가 끝나면 넣은 데이터가 되돌려지기 때문에, 다음 테스트는 깨끗한 상태에서 시작해요. AI가 만든 프로젝트에서 `XxxMapperTest` 같은 테스트 클래스를 열면 이 애너테이션을 보게 될 거예요.', '## 핵심
`@MybatisTest`를 테스트 클래스에 붙이면 `SqlSessionFactory`, `SqlSessionTemplate`, 매퍼 인터페이스가 구성되고 기본으로 내장 메모리 DB가 준비된다. DataSource·트랜잭션·Flyway 같은 자동 구성도 함께 들어온다. 매퍼는 `@Autowired`로 바로 주입받는다.

## 순서
1. 테스트 컨텍스트가 `@SpringBootApplication` 클래스를 찾아 기준으로 삼는다.
2. MyBatis 관련 자동 구성과 DataSource를 올린다. `@AutoConfigureTestDatabase(replace = Replace.NONE)`가 있으면 내장 DB로 바꾸지 않고 설정된 DB를 쓴다.
3. 테스트 메서드마다 트랜잭션을 열고, 끝나면 롤백한다.

롤백이 기본인 이유는 테스트끼리 데이터를 공유하지 않게 하려는 것이다. 그래서 같은 테이블에 같은 값을 넣는 테스트가 여러 개여도 서로 영향을 주지 않는다.

## 주의
- 서비스 같은 일반 `@Component`는 컨텍스트에 없다. 주입하려 하면 빈을 찾지 못한다. 꼭 필요하면 `@Import`로 가져온다.
- 다른 `@...Test` 애너테이션과 동시에 붙일 수 없다. 컨트롤러 테스트에서 매퍼까지 쓰려면 `@WebMvcTest`와 `@AutoConfigureMybatis`를 함께 쓴다.
- `@SpringBootApplication` 클래스에 붙은 설정이 테스트에 끼어들 수 있다. 문제가 되면 테스트와 같은 패키지에 테스트 전용 `@SpringBootApplication` 클래스를 둔다.', '`@MybatisTest`의 설계는 "MyBatis 층만 진짜로 실행하고 나머지는 올리지 않는다"이다. 일반 `@Component`를 빼서 컨텍스트가 작고 빠르며, 테스트가 매퍼 SQL과 매핑에만 집중한다. 포기하는 것은 서비스 로직·트랜잭션 경계와 함께 동작하는 흐름의 검증이다.

고를 수 있는 조합은 세 가지다. 매퍼만 볼 때는 `@MybatisTest`, 매퍼를 감싼 DAO까지 볼 때는 `@MybatisTest` + `@Import`, 컨트롤러와 매퍼를 함께 볼 때는 `@WebMvcTest` + `@AutoConfigureMybatis`다. 그 이상은 전체 컨텍스트 테스트의 몫이다.

위험은 두 가지다. 첫째, 기본 내장 DB는 운영 DB와 SQL 방언이 다를 수 있어 테스트는 통과해도 운영에서 깨질 수 있다. `Replace.NONE`으로 실제와 같은 DB를 쓰는 편이 안전하다. 둘째, `@SpringBootApplication` 자동 탐지 때문에 메인 클래스의 설정이 슬라이스에 섞여 예상 밖의 오류나 불필요한 빈이 생길 수 있다. 이때는 테스트 패키지에 전용 `@SpringBootApplication`을 두어 탐지 지점을 바꾼다.',
 'import static org.assertj.core.api.Assertions.assertThat;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

class Tag {
    private Long id;
    private String name;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}

@Mapper
interface TagMapper {
    @Insert("INSERT INTO tags (name) VALUES (#{name})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Tag tag);

    @Select("SELECT COUNT(*) FROM tags WHERE name = #{name}")
    long countByName(@Param("name") String name);
}

// 매퍼·SqlSession 관련 구성만 올린다. @Service 같은 일반 @Component는 없다
@MybatisTest
// 기본은 내장 메모리 DB로 바꾼다. 설정된 실제 DB(예: 테스트용 MySQL)를 쓰려면 NONE
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TagMapperTest {

    @Autowired
    TagMapper tagMapper;

    @Test
    void 저장하면_생성_키가_채워지고_조회된다() {
        Tag tag = new Tag();
        tag.setName("spring");

        tagMapper.insert(tag);

        assertThat(tag.getId()).isNotNull();
        assertThat(tagMapper.countByName("spring")).isEqualTo(1L);
        // 테스트가 끝나면 롤백되어 다음 테스트에는 남지 않는다
    }
}',
 'PUBLISHED', 'SEED', 'https://mybatis.org/spring-boot-starter/mybatis-spring-boot-test-autoconfigure/'),

-- data/seed/concepts/mybatis/n-plus-one.md
('N+1 쿼리 문제', 'mybatis', 'SENIOR',
 'N+1 문제는 목록을 한 번 조회한 뒤, 각 레코드의 연관 데이터를 불러오려고 다른 select 구문을 레코드마다 다시 실행하는 문제다. MyBatis 문서는 이 방식이 큰 데이터나 목록에서 수백, 수천 번의 SQL 실행을 낳을 수 있다고 설명한다.',
 '목록을 한 번 받아 온 뒤, 항목마다 짝이 되는 정보를 따로따로 다시 물어보느라 조회 횟수가 항목 수만큼 늘어나는 문제예요. 목록이 길면 수백, 수천 번의 조회가 생길 수 있어요.', '`<association>`·`<collection>`의 `select` 속성으로 연관 객체를 별도 구문에서 불러오면 간단하지만, 큰 목록에서는 "N+1 Selects 문제"가 생긴다. 테이블을 조인하고 `resultMap` 속성으로 내포된 결과를 매핑하면 개별 구문 실행을 피할 수 있다.', '내포된 select는 구문을 간단하게 두는 대신 큰 목록에서 SQL 실행 수가 크게 늘고, 조인 기반 내포된 결과 매핑은 한 번에 가져오는 대신 `<id>` 지정과 칼럼 별칭 관리를 떠안는다.',
 '## 핵심
- `<association>`·`<collection>`의 `select` 속성으로 다른 매핑 구문을 불러 연관 객체를 채우는 방식은 간단하지만, 큰 데이터나 목록에서는 제대로 작동하지 않는다.
- 대안은 테이블을 조인한 하나의 ResultSet을 `resultMap` 속성으로 연결한 결과맵에 매핑하는 내포된 결과(Nested Results) 방식이다.
- 목록을 받자마자 반복하며 내포된 데이터에 접근하면 지연 로딩을 켜 두어도 성능이 많이 나빠진다.

## 주의
- 조인 결과를 매핑할 때는 `<id>`에 결과 중 유일한 것을 가려낼 프로퍼티를 지정한다. 기본키가 가장 좋은 선택이다.
- 조인할 때는 칼럼 이름이 겹치지 않게 별칭을 주고, 필요하면 `columnPrefix`로 칼럼을 나눈다.',
 '비유하자면 도서관에서 학생 명단을 한 번 받은 뒤, 학생마다 빌린 책을 한 명씩 다시 묻는 것과 같아요. MyBatis 문서는 목록을 불러온 뒤 연관 데이터를 별도 select로 하나씩 불러오는 이 방식이 "N+1 Selects 문제"를 가진다고 설명해요.

## 용어
- **N+1**: 목록을 가져오는 조회 1번에, 목록의 각 항목을 위한 조회 N번이 더해진다는 뜻이에요.
- **association**: Blog가 Author 하나를 가지는 것처럼 "하나를 가지는(has-one)" 관계를 매핑하는 MyBatis 엘리먼트예요.
- **collection**: Blog가 가진 Post 목록처럼 List로 된 연관 데이터를 매핑할 때 쓰는 엘리먼트예요.
- **조인(JOIN)**: 여러 테이블을 엮어 하나의 결과(ResultSet)로 가져오는 방법이에요.

연관 데이터를 별도 select로 불러오는 매핑은 간단해서 쓰기 쉽지만, 큰 데이터나 목록에서는 제대로 작동하지 않아요. 그럴 때는 개별 구문을 여러 번 실행하는 대신 테이블을 조인해 한 번에 가져오는 방법을 쓸 수 있어요.', '## 핵심
- `<association>`·`<collection>`의 `select` 속성은 다른 매핑 구문의 ID다. `column`의 값이 그 select의 파라미터로 넘어간다.
- 이 방식은 간단하지만 큰 데이터나 목록에서는 잘 동작하지 않으며, 문서는 이를 "N+1 Selects 문제"라고 부른다.
- 대안은 중첩 결과(Nested Results)다. 테이블을 조인한 하나의 ResultSet을 `resultMap` 속성으로 연결한 결과맵에 매핑한다.

## 순서
1. Blog를 불러오는 select 구문이 실행된다.
2. 목록의 Blog마다 resultMap이 author 프로퍼티를 채우려고 `selectAuthor` 구문을 다시 부른다.
3. 목록이 크면 이런 구문 실행이 쌓여 수백, 수천 번의 SQL 실행으로 이어질 수 있다.

중첩 결과 매핑은 조인 결과를 한 번 받아 행을 돌며 부모·자식 객체를 조립하므로 2단계가 사라진다. 이때 MyBatis는 `<id>` 값으로 같은 부모 행을 알아보기 때문에 `<id>`를 지정하는 편이 좋다.

## 주의
- 목록을 불러온 직후 반복문으로 내포된 데이터에 접근하면 지연 로딩이 호출되어 성능이 많이 나빠진다.
- `<id>`에는 결과 중 유일한 것을 가려낼 수 있는 프로퍼티를 고른다. 기본키가 가장 좋다.', '## 설계 의도
`<collection>`은 조인에서 내포된 select와 내포된 결과를 모두 쓸 수 있고, `resultMap` 속성은 다른 select 구문을 호출하는 대신 쓰는 대체 방법이다. 중첩 select는 구문은 단순하지만 실행 횟수가 결과 행 수에 비례한다. 중첩 결과는 조인 한 번으로 끝나지만 resultMap에 조인 칼럼 별칭을 맞추고, 조인 결과의 중복 행을 `<id>`로 묶어 객체로 접어야 한다. 문서는 `<id>`가 캐시와 중첩 결과 매핑에서 특히 성능에 영향을 준다고 설명한다.

## 고르는 기준
- 중첩 select는 큰 데이터나 목록에서 제대로 작동하지 않으므로, 목록을 다룰 때는 조인 기반 중첩 결과를 먼저 검토하는 편이 좋다.
- 문서도 association·collection의 중첩 단계와 조합에는 제한이 없지만, 매핑할 때 성능을 생각하고 단위 테스트와 성능 테스트로 가장 좋은 방법을 찾으라고 권한다.

## 위험
- 자동 매핑을 FULL로 두고 조인 결과의 Blog와 Author를 함께 자동 매핑하면, 결과의 id 칼럼 때문에 Author의 id가 Blog의 id로 채워질 수 있다. 기본값인 PARTIAL을 유지하고, 조인할 때는 칼럼에 별칭을 주어 이름을 구분한다.
- `notNullColumn`을 지정하지 않으면 자식 객체는 칼럼 중 하나라도 null이 아니면 만들어진다. 값이 있어야 하는 칼럼을 지정하면 그 칼럼이 null이 아닐 때만 자식 객체를 만든다.',
 '<!-- 문제: 내포된 select. Blog 목록 1번 + Blog마다 selectAuthor N번 = N+1번 실행 -->
<resultMap id="blogResult" type="Blog">
  <id property="id" column="id"/>
  <result property="title" column="title"/>
  <association property="author" column="author_id" javaType="Author" select="selectAuthor"/>
</resultMap>

<select id="selectBlogs" resultMap="blogResult">
  SELECT id, title, author_id FROM blog
</select>

<!-- column="author_id" 값이 이 구문의 파라미터로 넘어간다 -->
<select id="selectAuthor" resultType="Author">
  SELECT id, username, email FROM author WHERE id = #{id}
</select>

<!-- 해결: 조인 한 번 + 내포된 결과(resultMap) 매핑. 별칭으로 칼럼 이름을 구분한다 -->
<select id="selectBlogsWithAuthor" resultMap="blogWithAuthorResult">
  SELECT
    B.id       AS blog_id,
    B.title    AS blog_title,
    A.id       AS author_id,
    A.username AS author_username,
    A.email    AS author_email
  FROM blog B
  LEFT OUTER JOIN author A ON B.author_id = A.id
</select>

<resultMap id="blogWithAuthorResult" type="Blog">
  <!-- id: 같은 Blog 행을 가려내는 값. 기본키를 쓴다 -->
  <id property="id" column="blog_id"/>
  <result property="title" column="blog_title"/>
  <!-- select 대신 resultMap 속성, columnPrefix로 author_ 칼럼만 Author에 매핑 -->
  <association property="author" resultMap="authorResult" columnPrefix="author_"/>
</resultMap>

<resultMap id="authorResult" type="Author">
  <id property="id" column="id"/>
  <result property="username" column="username"/>
  <result property="email" column="email"/>
</resultMap>',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/sqlmap-xml.html'),

-- data/seed/concepts/mybatis/paging.md
('페이징 쿼리 (LIMIT·OFFSET과 COUNT)', 'mybatis', 'JUNIOR',
 '목록 API는 보통 한 번에 일부만 돌려준다. MySQL에서는 보통 LIMIT·OFFSET으로 한 페이지를 가져오고, 같은 조건의 COUNT(*)로 전체 개수를 구해 페이지 정보를 만든다.',
 '책을 한 번에 다 펼치지 않고 한 쪽씩 넘겨 보듯, 목록을 몇 개씩 잘라서 가져오는 방법이에요. "이번 쪽 내용"과 "전체 몇 쪽인지"를 따로 물어봐요.', '목록 구문에 `LIMIT #{size} OFFSET #{offset}`을 두고, 같은 조건의 COUNT 구문을 따로 만든다. 공통 WHERE는 `<sql id>` 조각으로 정의하고 두 구문에서 `<include refid>`로 불러 쓴다.', '목록과 개수를 두 구문으로 나누면 각각 단순해지지만 조건이 어긋날 위험이 생긴다. `<sql>` 조각 재사용과 `#{}` 바인딩으로 그 위험과 주입 위험을 함께 줄이는 것이 MyBatis식 해법이다.',
 '## 핵심
- `OFFSET = (page - 1) * size`. 페이지 번호 계산은 Java(DTO)에서 하고 SQL에는 값만 넘긴다.
- 목록 쿼리와 COUNT 쿼리는 **같은 WHERE 조건**을 써야 한다. `<sql>` 조각으로 공유하면 어긋나지 않는다.
- 페이지마다 같은 순서로 나오게 하려면 `ORDER BY`를 두고 고유 키(id)를 마지막 정렬 기준으로 넣는 편이 좋다.
- size에는 상한(예: 100)을 두기를 권한다.

## 주의
- OFFSET이 큰 뒤쪽 페이지는 느려지기 쉽다. 무한 스크롤처럼 끝없이 넘기는 화면은 "마지막으로 본 id 다음부터"(커서 방식)로 가져오는 편이 좋다.
- 정렬 컬럼을 사용자 입력으로 받을 때는 `${}` 대신 `<choose>`나 enum 화이트리스트로 고른다. `${}`는 문자열을 바꾸거나 이스케이프하지 않고 그대로 넣기 때문이다.',
 '게시판 화면 아래의 "1 2 3 … 10" 버튼을 떠올려 보세요. 글이 천 개 있어도 화면에는 20개만 보여 주고, 버튼 개수를 정하려면 "전체 글이 몇 개인지"도 알아야 해요. 그래서 페이징은 보통 두 번 물어봐요. "이번 쪽 20개 주세요"와 "전체 몇 개예요?"예요.

## 용어
- **LIMIT**: 몇 개까지만 가져올지 정하는 SQL 문법이에요.
- **OFFSET**: 앞에서 몇 개를 건너뛸지 정해요. 3쪽이면 앞의 두 쪽만큼 건너뛰어요.
- **COUNT(\\*)**: 조건에 맞는 행이 모두 몇 개인지 세는 SQL이에요.
- **SQL 조각**: 여러 SQL에서 똑같이 쓰는 부분을 한 번만 적어 두고 불러 쓰는 것이에요.

목록 API, 검색 결과 화면, 관리자 표 화면을 만들 때 이런 모양을 만나게 돼요. 목록 쿼리와 개수 쿼리의 조건이 서로 같은지 꼭 비교해 보세요.', '## 핵심
- `<sql id="searchWhere">`로 다른 구문에서 재사용할 SQL 조각을 정의하고, 목록·COUNT 구문에서 `<include refid="searchWhere"/>`로 넣는다.
- `#{size}`·`#{offset}`은 PreparedStatement 파라미터(`?`)로 바인딩된다. 예제처럼 검색 조건 객체를 넘기면 그 객체의 `size`·`offset` 프로퍼티 값이 들어가고, Integer 같은 단순 타입 하나를 넘기면 프로퍼티가 없으므로 파라미터 전체가 그 자리에 들어간다.
- 정렬 대상 칼럼처럼 SQL 구조가 바뀌는 부분에 `${}`를 쓰면 MyBatis는 문자열을 바꾸거나 이스케이프하지 않고 그대로 SQL에 넣는다. 사용자 입력이면 SQL 주입 위험이 있다.

## 순서
1. 서비스가 페이지 번호와 크기로 offset을 계산해 검색 조건 객체에 담는다.
2. COUNT 구문으로 전체 개수를 구한다.
3. 같은 조건으로 목록 구문을 실행해 한 페이지를 가져온다.
4. 두 결과로 페이지 응답을 만든다.

offset 계산을 SQL 밖에서 하는 이유는 SQL에는 값만 바인딩하는 편이 읽기 쉽고 검증하기 쉬워서다. 두 쿼리가 같은 `<sql>` 조각을 쓰기 때문에 순서를 바꿔도 결과 조건은 같다.

## 주의
- 조건을 한쪽 구문에만 추가하면 페이지 수와 실제 목록이 어긋난다. 조건은 공유 조각에만 넣는 습관을 들인다.
- 정렬 기준을 요청으로 받으면 `<choose>`로 허용된 정렬만 고르게 한다.', '## 설계 의도
이 카드의 방식은 페이징을 SQL(LIMIT·OFFSET)로 직접 쓰고, 반복되는 부분은 MyBatis `<sql>` 조각으로 재사용한다. `<sql>` 조각은 로딩 시점에 정적으로 포함된다. 조각 안의 프로퍼티 값은 포함하는 쪽마다 달라질 수 있어서, 같은 WHERE를 목록과 COUNT에서 공유하면서도 일부를 바꿔 쓸 수 있다.

## 포기한 것
SQL을 직접 쓰는 만큼 DB 방언(MySQL의 LIMIT·OFFSET 등)을 매퍼가 그대로 떠안는다. DB를 여러 개 지원해야 하면 databaseIdProvider를 설정하고 구문별 `databaseId`로 나누는 방법이 있다. 같은 구문에 databaseId가 있는 것과 없는 것이 함께 있으면 뒤에 말한 쪽, 곧 databaseId가 없는 구문이 무시된다.

## 다른 선택지와 위험
- 정렬을 `${}`로 바꾸는 것은 빠른 방법이지만, 문서가 경고하듯 사용자 입력을 그대로 넘기면 SQL 주입에 노출된다.
- 매퍼 파일에 `<cache>`를 켜면 캐시가 그 네임스페이스에 묶여 select 결과가 캐시되고, insert·update·delete 구문이 캐시를 지운다. flushInterval을 두지 않으면 주기적으로 지우지 않고 구문이 호출될 때만 지운다. 자주 바뀌는 목록에 캐시를 붙일 때는 이 동작을 먼저 확인하기를 권한다.
- 오래 걸리는 COUNT가 걱정되면 구문의 `timeout`으로 최대 대기 시간을 둘 수 있다. 다만 드라이버에 따라 지원되지 않을 수 있다.',
 '<sql id="searchWhere">
  <where>
    status = ''PUBLISHED''
    <if test="category != null">AND category = #{category}</if>
  </where>
</sql>

<select id="findPage" resultType="Concept">
  SELECT id, name, category, difficulty FROM concepts
  <include refid="searchWhere"/>
  ORDER BY created_at DESC, id DESC
  LIMIT #{size} OFFSET #{offset}
</select>

<select id="count" resultType="long">
  SELECT COUNT(*) FROM concepts
  <include refid="searchWhere"/>
</select>

// Service
long total = conceptMapper.count(query);
List<Concept> items = conceptMapper.findPage(query);   // query.offset() = (page - 1) * size
return new PageResponse<>(items, total, query.page(), query.size());',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/sqlmap-xml.html'),

-- data/seed/concepts/mybatis/param-annotation.md
('여러 파라미터 전달 (@Param)', 'mybatis', 'BEGINNER',
 'Mapper 메서드가 파라미터를 여러 개 받을 때 @Param("이름")을 붙이면 SQL에서 #{이름}으로 그 값을 가리킬 수 있다. 붙이지 않으면 위치 이름(param1, param2)으로만 가리킨다.',
 '택배 상자 여러 개에 이름표를 붙여 보내는 것과 같아요. @Param이 이름표이고, SQL은 그 이름표를 보고 #{이름}으로 맞는 값을 꺼내요.', '@Param("name")은 매퍼 메서드 파라미터에 이름을 붙여 SQL의 #{name}과 연결한다. 없으면 여러 파라미터는 #{param1}, #{param2}처럼 위치 이름으로 불린다.', '@Param은 SQL에서 쓸 이름을 파라미터 위치가 아니라 애너테이션 값으로 정하게 한다. 애너테이션이 조금 늘어나는 대신 위치 이름보다 읽기 쉬운 SQL을 얻고, SQL 프로바이더에서는 필요한 인자만 선언할 수 있다.',
 '## 핵심
- 파라미터가 여러 개인 Mapper 메서드는 기본적으로 순서대로 `#{param1}`, `#{param2}`라는 이름이 붙는다.
- `@Param("authorId") long authorId`처럼 붙이면 SQL에서 `#{authorId}`로 쓴다. 이름은 애너테이션 값이 정한다.
- `RowBounds`를 함께 넘기면 조회 결과 개수를 제한할 수 있다. `RowBounds`는 offset과 limit를 생성자로 받는다.
- SQL 프로바이더(`@SelectProvider` 등)에서는 `@Param`을 쓰면 프로바이더 메서드에 실제로 쓰는 인자만 선언해도 된다. 쓰지 않으면 매퍼 메서드와 같은 인자를 모두 선언해야 한다.

## 주의
- 파라미터가 둘 이상인데 `@Param` 없이 `#{userId}`처럼 이름으로 쓰는 코드는 한 번 의심해 보자. 여러 파라미터의 기본 이름은 목록의 위치로 정해지므로, 이름으로 가리키려면 `@Param`을 붙인다.
- `@Param` 값과 `#{}` 안의 이름이 정확히 같은지는 매퍼 테스트로 실제 실행해 확인하는 편이 안전하다.',
 'Mapper 메서드는 자바 코드이고, 실제로 실행되는 것은 문자열로 적은 SQL이에요. 메서드가 값을 하나만 받으면 헷갈릴 일이 적지만, 둘 이상 받으면 SQL은 "어느 값이 어디에 들어가는지"를 알아야 해요.

택배 상자에 이름표를 붙여 보낸다고 생각해 보세요. 이름표가 없으면 "첫 번째 상자, 두 번째 상자"처럼 순서로만 부를 수 있어요. MyBatis도 이름표가 없으면 `#{param1}`, `#{param2}`처럼 순서로 이름을 붙여요. `@Param("authorId")`를 붙이면 그 상자를 `#{authorId}`라는 이름으로 부를 수 있어요.

## 용어
- **Mapper 메서드**: SQL 한 개와 연결된 인터페이스 메서드예요.
- **`#{}`**: SQL 안에서 메서드로 받은 값을 넣을 자리예요.
- **`@Param`**: 파라미터에 SQL에서 쓸 이름을 붙이는 애너테이션이에요.

AI가 만든 코드에서 "작성자 id와 글 제목으로 찾기"처럼 조건이 두 개 이상인 조회·수정 메서드를 볼 때 이 개념을 만나게 돼요. 처음에는 파라미터마다 `@Param`이 붙어 있는지, 그 이름이 SQL의 `#{}`와 같은지부터 살펴보세요.', '## 핵심
파라미터가 여러 개인 매퍼 메서드에서 MyBatis는 기본으로 위치 이름 `#{param1}`, `#{param2}`를 붙인다. `@Param("slug")`를 붙인 파라미터는 `#{slug}`라는 이름으로 SQL에 연결된다. 그래서 `findByAuthorAndSlug(@Param("authorId") long authorId, @Param("slug") String slug)`라면 SQL에 `#{authorId}`와 `#{slug}`를 쓴다.

## 순서
1. 매퍼 메서드를 호출하면 MyBatis가 넘어온 인자들에 이름을 붙인다. `@Param`이 있으면 그 값, 없으면 위치 이름을 쓴다.
2. SQL에서는 그 이름을 `#{person}`처럼 `#{}` 안에 써서 해당 파라미터를 가리킨다.
3. `RowBounds` 인자는 SQL 값으로 쓰이지 않고 결과를 몇 건 건너뛰고 몇 건 가져올지(offset·limit) 정하는 데 쓰인다.

이 순서로 보면, `#{}`에 쓴 이름이 틀렸을 때 1단계에서 붙은 이름(`@Param` 값이나 위치 이름)과 비교해 보면 된다는 걸 알 수 있다.

## 주의
- 파라미터가 둘 이상이면 일부에만 붙이기보다 모두 `@Param`을 붙이는 규칙을 두는 편이 읽기 쉽다.
- SQL 프로바이더 메서드를 쓸 때 `@Param`이 없으면 매퍼 메서드와 같은 인자를 모두 선언해야 한다. `@Param`을 쓰면 필요한 인자만 받을 수 있다.
- 이름 오타는 매퍼 테스트에서 실제로 실행해 확인하는 습관을 들이자.', '`@Param`이 없는 기본 이름은 위치 기반(`param1`, `param2`)이다. `@Param`은 이 이름을 애너테이션 값으로 바꿔, SQL이 `#{param2}` 대신 `#{slug}`처럼 의미 있는 이름을 쓰게 한다. 시그니처가 조금 길어지지만 조건 두세 개짜리 조회라면 `@Param`을 붙이는 편이 읽기 쉽다.

파라미터를 하나의 객체로 묶어 넘기는 방법도 고려할 만하다. SqlSession의 구문 실행 메서드도 구문 ID와 파라미터 객체 하나(원시 타입, 자바빈, POJO, Map)를 받는다. 조건이 많아지는 검색 메서드라면 조건 객체 하나로 묶는 편이 시그니처를 다루기 쉽다. 결과 개수 제한은 offset과 limit를 생성자로 받는 `RowBounds`로도 할 수 있다.

SQL 프로바이더에서는 `@Param`이 프로바이더 메서드의 인자 선언까지 바꾼다. `@Param`을 쓰면 필요한 인자만 받을 수 있어, 매퍼 시그니처가 바뀔 때 프로바이더가 함께 깨지는 범위가 줄어든다.',
 'import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.session.RowBounds;

record ArticleRow(long id, String title, long authorId) {}

record ArticleSearch(String keyword, long authorId) {}

@Mapper
interface ArticleMapper {

    // 파라미터 2개: 이름을 붙였으므로 #{authorId}, #{slug}로 쓴다
    @Select("SELECT id, title, author_id FROM articles WHERE author_id = #{authorId} AND slug = #{slug}")
    ArticleRow findByAuthorAndSlug(@Param("authorId") long authorId, @Param("slug") String slug);

    // @Param이 없으면 위치 이름(param1, param2)으로만 가리킨다. 순서를 바꾸면 값이 뒤바뀐다
    @Select("SELECT id, title, author_id FROM articles WHERE author_id = #{param1} AND slug = #{param2}")
    ArticleRow findByPosition(long authorId, String slug);

    // 객체에 이름을 붙이면 #{이름.속성}으로 꺼낸다
    @Select("""
            SELECT id, title, author_id FROM articles
            WHERE author_id = #{cond.authorId} AND title LIKE CONCAT(''%'', #{cond.keyword}, ''%'')
            """)
    List<ArticleRow> search(@Param("cond") ArticleSearch cond);

    // RowBounds는 SQL 값이 아니라 결과 개수 제한용이다
    @Select("SELECT id, title, author_id FROM articles WHERE author_id = #{authorId} ORDER BY id DESC")
    List<ArticleRow> findRecent(@Param("authorId") long authorId, RowBounds bounds);

    @Update("UPDATE articles SET title = #{title} WHERE id = #{id}")
    int updateTitle(@Param("id") long id, @Param("title") String title);
}',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/java-api.html'),

-- data/seed/concepts/mybatis/result-map.md
('resultMap과 연관 매핑', 'mybatis', 'JUNIOR',
 'resultMap은 조회 결과 컬럼을 객체 필드에 어떻게 넣을지 직접 정의하는 MyBatis 설정이다. 조인 결과를 객체 안의 객체(association)나 목록(collection)으로 묶을 때 쓴다.',
 '조회 결과 표의 각 칸을 자바 객체의 어느 칸에 넣을지 적어 둔 "짝 맞추기 표"예요. 게시글 안에 작성자, 댓글 목록처럼 객체 안에 객체가 들어갈 때 특히 필요해요.', '`<resultMap>`은 `<id>`·`<result>`로 칼럼과 프로퍼티를 잇고, `<association>`(has-one)과 `<collection ofType>`(목록)으로 조인 결과를 중첩 객체로 묶는다. `<constructor>`로 생성자 주입도 한다.', 'MyBatis는 DB 구조가 객체 모델과 다를 수 있다고 보고 그 간극을 결과 매핑으로 메운다. 매핑을 SQL과 분리해 유연함을 얻는 대신, 칼럼 별칭과 id 설계를 개발자가 직접 맞춰야 한다.',
 '## 핵심
- `<id>`는 행을 구분하는 키다. collection 매핑에서 같은 부모 행을 하나로 묶는 기준이 된다.
- `<association>`: 1:1 (게시글 → 작성자), `<collection>`: 1:N (게시글 → 댓글 목록).
- 단순 이름 차이는 `map-underscore-to-camel-case`나 SQL 별칭으로 해결하고, 중첩 구조일 때 resultMap을 쓴다.

## 주의
- 조인한 테이블 컬럼 이름이 겹치면(`id`) 별칭으로 구분해야 값이 섞이지 않는다.
- `<id>`를 빠뜨리면 collection이 부모 행마다 따로 만들어질 수 있다.',
 '이사할 때 상자마다 "부엌", "침실" 라벨을 붙이는 것과 비슷해요. 조회 결과는 한 줄로 쭉 이어진 표인데, 자바에서는 "게시글 상자 안에 작성자 상자, 댓글 상자 여러 개"처럼 정리해야 해요. resultMap은 표의 어느 칸이 어느 상자의 어느 자리로 가는지 적은 라벨표예요.

## 용어
- **칼럼**: DB 조회 결과 표의 세로 칸 이름이에요. 예: `author_id`.
- **프로퍼티**: 자바 객체의 필드 이름이에요. 예: `author.id`.
- **association**: 하나만 딸린 객체(게시글의 작성자 한 명)를 채우는 부분이에요.
- **collection**: 여러 개 딸린 목록(게시글의 댓글들)을 채우는 부분이에요.

칼럼 이름과 필드 이름이 그대로 같으면 MyBatis가 알아서 맞춰 주기 때문에 resultMap이 필요 없어요. 조인으로 여러 테이블을 한 번에 읽어 객체 안에 객체를 만들 때, AI가 쓴 매퍼에서 긴 `<resultMap>`을 보게 될 거예요.', '## 핵심
- `<id>`와 `<result>`는 칼럼 하나를 프로퍼티 하나에 잇는다. 차이는 `<id>`가 객체 인스턴스를 구분하는 기준이라는 점이며, 캐시와 중첩 결과 매핑에서 성능을 높인다.
- `property`에는 `address.street.number`처럼 점 표기로 깊은 프로퍼티를 적을 수 있다.
- `<collection>`은 `ofType`으로 목록 안 요소 타입을 적는다. 프로퍼티 타입(List)과 요소 타입을 구분하기 위해서다.
- 조인할 때는 칼럼 별칭을 겹치지 않게 주고, 다른 resultMap을 재사용하면 `columnPrefix`로 접두어를 지정한다.

## 순서
1. SQL이 조인 결과를 한 줄씩 돌려준다.
2. MyBatis가 각 줄에서 부모의 `<id>` 칼럼을 보고 이미 만든 객체인지 확인한다.
3. 새 부모면 객체를 만들고, 같은 부모면 기존 객체를 쓴다.
4. 같은 줄의 자식 칼럼으로 association 객체를 채우거나 collection에 요소를 더한다.

2단계가 있어서 부모가 같은 여러 줄이 하나의 객체로 접힌다. `<id>`가 없거나 유일하지 않으면 이 판단이 흐려지므로, 가능하면 기본키를 `<id>`로 둔다.

## 주의
- `autoMapping`을 FULL로 두면 조인 결과에서 Blog와 Author의 `id`가 섞일 수 있다. 기본값은 PARTIAL이다.
- 자식 객체는 칼럼 하나라도 null이 아니면 만들어진다. 바꾸려면 `notNullColumn`을 쓴다.', '## 설계 의도
문서는 MyBatis가 "데이터베이스는 원하는 모양이 아니다"라는 기준으로 만들어졌다고 말한다. 정규화가 완벽하지 않고 하나의 DB가 모든 애플리케이션에 맞을 수도 없으니, 매핑을 SQL과 따로 서술해 객체 모델을 지키게 한 것이다. 간단한 구문은 resultType과 이름 기준 자동 매핑으로 충분하고, resultMap은 관계를 서술할 때 필요하다.

## 다른 선택지
- 연관 객체를 `select` 속성으로 별도 구문에서 읽을 수 있다. 단순하지만 큰 목록에서는 N+1 문제가 생긴다. 조인한 ResultSet을 `resultMap` 속성으로 연결한 중첩 결과가 그 대안이다.
- 불변 객체가 필요하면 `<constructor>`의 `idArg`·`arg`로 생성자에 값을 넣는다. 3.4.3부터 `name`으로 매개변수를 지정해 순서와 상관없이 쓸 수 있다.
- 한 결과에서 타입이 갈리면 `<discriminator>`가 칼럼 값에 따라 다른 resultMap을 고른다. 일치하는 경우가 없으면 바깥 resultMap을 쓴다.

## 위험
association·collection 중첩 단계에는 제한이 없어서 하나의 resultMap이 지나치게 커지기 쉽다. 문서도 매핑할 때 성능을 생각하라고 경고한다. 큰 매핑은 한 번에 만들지 말고 조금씩 늘리며 테스트로 확인하는 편이 디버깅에 유리하다.',
 '<resultMap id="postWithComments" type="PostDetail">
  <id property="id" column="post_id"/>
  <result property="title" column="title"/>
  <association property="author" javaType="Author">
    <id property="id" column="author_id"/>
    <result property="nickname" column="author_nickname"/>
  </association>
  <collection property="comments" ofType="Comment">
    <id property="id" column="comment_id"/>
    <result property="content" column="comment_content"/>
  </collection>
</resultMap>

<select id="findDetail" resultMap="postWithComments">
  SELECT p.id AS post_id, p.title,
         u.id AS author_id, u.nickname AS author_nickname,
         c.id AS comment_id, c.content AS comment_content
  FROM posts p
  JOIN users u ON u.id = p.user_id
  LEFT JOIN comments c ON c.post_id = p.id
  WHERE p.id = #{id}
</select>',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/sqlmap-xml.html#Result_Maps'),

-- data/seed/concepts/mybatis/spring-boot-starter.md
('MyBatis 스프링 부트 설정', 'mybatis', 'BEGINNER',
 'mybatis-spring-boot-starter는 DataSource를 보고 SqlSessionFactory를 자동으로 만들고, @Mapper 인터페이스를 빈으로 등록해 준다. 설정은 application.yml의 mybatis.* 항목으로 한다.',
 'MyBatis를 스프링 부트에서 쓰려면 원래 이것저것 조립해야 하는데, 그 조립을 대신 해 주는 "조립 완료 키트"예요. 의존성 한 줄과 설정 몇 줄이면 매퍼를 바로 주입받아 쓸 수 있어요.', 'starter는 기존 DataSource를 찾아 `SqlSessionFactoryBean`으로 `SqlSessionFactory`를 만들고, `SqlSessionTemplate`을 등록한 뒤 `@Mapper` 인터페이스를 스캔해 빈으로 등록한다. 설정은 `mybatis.*` 프로퍼티로 한다.', '자동 구성은 반복 설정을 거의 0으로 줄이는 대신 무엇이 언제 만들어지는지를 숨긴다. 수동 설정으로 넘어가는 순간 자동 구성이 해 주던 일(예: SpringBootVFS)을 직접 챙겨야 한다.',
 '## 핵심
- `mybatis.mapper-locations`: XML 매퍼 파일 위치.
- `mybatis.configuration.map-underscore-to-camel-case: true`: `user_id` → `userId` 자동 매핑.
- `mybatis.type-aliases-package`: resultType에 패키지 없이 클래스 이름만 쓸 수 있게 한다.
- `@Mapper`를 붙이거나 `@MapperScan`으로 패키지를 지정해 Mapper를 등록한다.

## 버전 맞추기
- Spring Boot 3(Java 17+)에는 `mybatis-spring-boot-starter` **3.x**를 쓴다. 2.x는 Boot 2용이라 Boot 3에서 자동 구성이 동작하지 않는다.
- AI가 오래된 예제의 버전(2.x)을 그대로 넣는 경우가 많다. 의존성 버전을 먼저 확인한다.

## 주의
XML 위치 설정이 틀리면 앱은 뜨지만 호출 시점에 `Invalid bound statement (not found)` 오류가 난다.',
 '가구를 살 때 부품만 오는 제품과 조립된 채 오는 제품이 있죠. MyBatis를 스프링에서 쓰려면 원래 `SqlSessionFactory`와 매퍼 인터페이스를 직접 만들어 연결해야 해요. starter는 이걸 조립된 채로 배달해 주는 서비스예요.

## 용어
- **starter**: 필요한 라이브러리와 자동 설정을 한 번에 묶어 둔 스프링 부트 의존성이에요.
- **DataSource**: DB 연결을 빌려주는 객체예요. 보통 `spring.datasource.*` 설정으로 만들어져요.
- **빈(Bean)**: 스프링이 만들어 관리하고, 필요한 곳에 넣어 주는 객체예요.
- **`@Mapper`**: "이 인터페이스를 MyBatis 매퍼로 등록해 줘"라는 표시예요.

AI가 만든 스프링 부트 프로젝트의 `build.gradle`에서 `mybatis-spring-boot-starter`를, `application.yml`에서 `mybatis:`로 시작하는 설정을 보게 될 거예요. 매퍼를 서비스 생성자에 그냥 받아 쓰는 코드가 동작하는 이유가 바로 이 키트 덕분이에요.', '## 핵심
- 스프링에서 MyBatis를 쓰려면 최소한 `SqlSessionFactory` 하나와 매퍼 인터페이스 하나가 필요하다. starter가 이 둘을 자동으로 준비한다.
- 설정 접두어는 `mybatis`다. `mapper-locations`(XML 매퍼 위치), `type-aliases-package`(별칭으로 쓸 클래스 패키지), `type-handlers-package`, `executor-type`(SIMPLE·REUSE·BATCH), `configuration.*`(MyBatis Core 설정)을 둔다.
- `configuration.*`는 `config-location`(별도 MyBatis XML 설정 파일)과 동시에 쓸 수 없다.

## 순서
1. 이미 있는 DataSource를 자동 감지한다.
2. 그 DataSource로 `SqlSessionFactoryBean`을 통해 `SqlSessionFactory`를 만들어 등록한다.
3. `SqlSessionFactory`에서 `SqlSessionTemplate`을 만들어 등록한다.
4. 매퍼를 스캔해 `SqlSessionTemplate`과 연결하고 스프링 컨텍스트에 등록한다.

각 단계가 앞 단계의 결과를 입력으로 쓰기 때문에 이 순서가 고정된다. DataSource 설정이 없으면 뒤 단계가 모두 만들어지지 않는다.

## 주의
- 기본 스캔 대상은 `@Mapper`가 붙은 인터페이스다. 다른 어노테이션이나 마커 인터페이스로 스캔하려면 `@MapperScan`을 쓴다.
- 컨텍스트에 `MapperFactoryBean`이 하나라도 있으면 자동 스캔을 시작하지 않는다. 매퍼를 `@Bean`으로 직접 등록하면 다른 매퍼가 사라질 수 있다.', '## 설계 의도
starter의 목표는 반복 코드를 거의 0으로 줄이고 XML 설정을 줄이는 것이다. 그래서 기본값을 정해 두고, 바꿀 지점은 확장 인터페이스로 열어 두었다. `ConfigurationCustomizer` 빈을 만들면 자동 구성된 MyBatis `Configuration`을, `SqlSessionFactoryBeanCustomizer` 빈(2.2.2 이상)을 만들면 `SqlSessionFactoryBean`을 고칠 수 있다. 문서 예제처럼 Interceptor·TypeHandler·LanguageDriver·DatabaseIdProvider를 빈으로 등록하면 자동 구성이 감지해 쓴다.

## 다른 선택지
- 데이터소스가 여러 개면 `SqlSessionFactoryBean`을 직접 만드는 수동 설정이 필요하다. 이때는 자동 구성이 쓰던 `SpringBootVFS`를 `factoryBean.setVfs(SpringBootVFS.class)`로 직접 지정해야 한다. 실행 가능한 jar에서 타입 별칭·타입 핸들러 클래스를 찾는 데 쓰이기 때문이다.
- `inject-sql-session-on-mapper-scan`을 false로 하면 2.2.1 이전 동작으로 돌아간다. spring-native와 함께 쓰면 기본값 true를 유지한다.

## 위험
- 자동 감지되는 LanguageDriver가 하나뿐이면 자동으로 기본 스크립트 언어가 된다. 의존성 하나 추가로 동적 SQL 해석 방식이 바뀔 수 있다.
- starter는 MyBatis-Spring·Spring Boot·Java 버전 요구사항이 정해져 있다. 버전 표를 확인하지 않고 예제 버전을 복사하면 자동 구성이 맞지 않을 수 있다.',
 '# application.yml
mybatis:
  mapper-locations: classpath:mapper/**/*.xml
  type-aliases-package: com.example.domain
  configuration:
    map-underscore-to-camel-case: true
    default-fetch-size: 100',
 'PUBLISHED', 'SEED', 'https://mybatis.org/spring-boot-starter/mybatis-spring-boot-autoconfigure/'),

-- data/seed/concepts/mybatis/sql-include.md
('SQL 조각 재사용 (<sql>·<include>)', 'mybatis', 'JUNIOR',
 '`<sql id>`는 여러 구문에서 다시 쓸 SQL 조각(컬럼 목록 등)을 정의하고, `<include refid>`로 그 조각을 구문 안에 끼워 넣는다. `<property>`로 별칭 같은 값을 포함할 때마다 다르게 줄 수 있다.',
 '여러 SQL에 똑같이 들어가는 컬럼 목록을 "도장"으로 한 번 만들어 두고, 필요한 곳마다 꾹 찍어 쓰는 기능이에요. 도장을 고치면 찍은 곳이 모두 함께 바뀌어요.', '`<sql id="...">`로 재사용할 SQL 조각을 정의하고 `<include refid="...">`로 구문에 포함한다. 조각 안의 `${name}` 자리는 `<include>` 안의 `<property name value>`로 로딩 시점에 채운다.', '매퍼 XML 안에서 SQL 중복을 줄이는 텍스트 수준 재사용이다. 컬럼 목록을 한곳에서 관리하는 대신, 구문을 읽을 때 조각 정의를 따라가야 실제 SQL이 보인다.',
 '## 핵심
- `<sql id="userColumns">`에 반복되는 컬럼 목록을 한 번만 적고, 각 구문에서 `<include refid="userColumns"/>`로 가져온다.
- 조각 안에 `${alias}`처럼 자리를 두고, `<include>` 안의 `<property name="alias" value="t1"/>`로 값을 채운다. 포함할 때마다 다른 값을 줄 수 있다.
- 이 프로퍼티 값은 실행할 때가 아니라 매퍼를 로딩하는 시점에 정적으로 채워진다.
- `refid` 자체에도 `${include_target}`처럼 프로퍼티를 써서 어떤 조각을 넣을지 바꿀 수 있다.

## 주의
- 조각 안의 `${}`에는 `<property>`로 적은 고정값(별칭·테이블 접두어)만 넣는다. 사용자 입력 값은 `${}` 대신 `#{}`로 바인딩한다. `${}` 문자열 대체에 사용자 값을 넣으면 SQL 주입 공격에 노출된다.
- 조각을 너무 잘게 나누면 실제 실행될 SQL을 읽기 어려워진다. 컬럼 목록처럼 여러 구문이 똑같이 쓰는 부분부터 묶기를 권한다.',
 '회사 서류마다 회사 주소를 손으로 쓰지 않고 주소 도장을 찍는다고 생각해 보세요. 주소가 바뀌면 도장 하나만 새로 파면 돼요. MyBatis의 `<sql>`이 그 도장이고, `<include>`가 도장을 찍는 동작이에요. 게시글 목록 조회, 상세 조회, 검색 조회가 모두 같은 컬럼을 읽는다면 컬럼 목록을 `<sql>`로 한 번만 적어 두고 세 곳에서 `<include>`로 가져와요. 도장에 빈칸을 두고 찍을 때마다 다른 글자를 넣을 수도 있어요.

## 용어
- **SQL 조각(fragment)**: 완전한 SQL 문장이 아니라 그 일부(컬럼 목록, 조건 등)예요.
- **refid**: 가져올 조각의 이름(id)을 가리키는 속성이에요.
- **property**: 조각의 빈칸(`${alias}`)에 넣을 값을 정하는 태그예요.
- **별칭(alias)**: `posts p`의 `p`처럼 테이블을 짧게 부르는 이름이에요.

## 언제 보게 되나
AI가 만든 매퍼 XML 위쪽에 `<sql id="...Columns">`가 있고, 아래 select 구문들이 `<include refid="...">`로 그것을 가져다 쓰는 모양을 보게 돼요.', '## 핵심
- `<sql>`은 매퍼 XML의 최상위 엘리먼트 중 하나로, 다른 구문에서 재사용할 SQL 조각을 정의한다.
- `<include refid="userColumns"><property name="alias" value="t1"/></include>`처럼 포함할 때 프로퍼티를 넘기면 조각 안 `${alias}`가 `t1`으로 바뀐다. 같은 조각을 `t1`, `t2`로 두 번 넣을 수도 있다.
- 조각이 다른 조각을 `<include>`할 수 있고, 그때 `refid="${include_target}"`처럼 넘겨받은 프로퍼티로 대상을 정할 수 있다.

## 순서
1. 매퍼 XML을 로딩할 때 `<include>`를 만나면 `refid`의 `<sql>` 조각을 찾는다.
2. `<property>` 값으로 조각 안의 `${...}` 자리를 채운다.
3. 완성된 조각이 구문 안 그 위치에 들어간다.
4. 구문을 실행할 때는 남은 `#{...}`만 PreparedStatement 파라미터로 바인딩된다.

1~3단계가 로딩 시점에 끝나기 때문에, 조각 안 `${}`는 실행 때 들어오는 메서드 파라미터가 아니라 `<property>`로 적어 둔 고정값을 채우는 용도로 쓴다.

## 주의
- 조인한 두 테이블에 같은 조각을 쓸 때는 별칭 프로퍼티를 달리 주고, 겹치는 컬럼 이름은 SQL 별칭으로 구분한다.
- 사용자 입력이 테이블·컬럼 이름을 고르게 해야 한다면 `${}`에 그대로 넣는 대신, 허용 목록과 대조해 검증한 값만 쓴다.', '## 설계 의도
MyBatis는 SQL을 개발자가 직접 쓰게 하는 대신, 반복을 줄일 도구로 `<sql>`·`<include>`를 둔다. 프로퍼티 값을 로딩 시점에 정적으로 채우게 해서 조각 재사용을 SQL 텍스트 조립으로 한정했다. 실행 시점의 값은 계속 `#{}` 파라미터 바인딩이 맡는다.

## 다른 선택지와 기준
- 컬럼 이름과 프로퍼티 이름 차이만 문제라면 조각보다 `<resultMap>`이나 SQL 별칭으로 푸는 편이 맞다. 조각은 SQL 텍스트 중복을, 결과 매핑은 객체 매핑 중복을 줄인다.
- 결과 매핑 쪽 재사용은 `<resultMap extends>`나 외부 resultMap 참조로 따로 할 수 있다.
- 테이블·컬럼 이름이 실행 때마다 달라져야 하는 경우는 `${}` 문자열 대체를 쓸 수 있지만, 문서는 사용자 입력을 이렇게 넘기는 것이 안전하지 않다고 경고한다.

## 위험
조각과 `refid` 프로퍼티가 겹겹이 쌓이면 최종 SQL이 어떤 모양인지 XML만 보고 알기 어렵다. 조각은 컬럼 목록처럼 뜻이 분명한 단위로 두고, 중첩은 한두 단계에서 멈추기를 권한다.',
 '<mapper namespace="com.example.post.PostMapper">
  <!-- 여러 구문이 함께 쓰는 컬럼 목록. ${alias}는 include할 때 채운다 -->
  <sql id="postColumns">
    ${alias}.id, ${alias}.title, ${alias}.created_at
  </sql>

  <select id="findById" resultType="Post">
    SELECT
      <include refid="postColumns"><property name="alias" value="p"/></include>
    FROM posts p
    WHERE p.id = #{id}
  </select>

  <select id="findByAuthor" resultType="Post">
    SELECT
      <include refid="postColumns"><property name="alias" value="p"/></include>
    FROM posts p
    JOIN users u ON u.id = p.user_id
    WHERE u.nickname = #{nickname}
    ORDER BY p.created_at DESC
  </select>
</mapper>',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/sqlmap-xml.html'),

-- data/seed/concepts/mybatis/type-handler.md
('TypeHandler (JSON·커스텀 타입 매핑)', 'mybatis', 'SENIOR',
 'TypeHandler는 MyBatis가 PreparedStatement에 파라미터를 넣고 ResultSet에서 값을 꺼낼 때 알맞은 자바 타입의 값을 다루게 해 준다. 지원하지 않거나 비표준인 타입은 TypeHandler를 직접 구현해 자바 타입에 매핑한다.',
 'TypeHandler는 자바 값과 DB 값 사이의 통역사 같은 거예요. MyBatis가 지원하지 않는 타입이라면 통역 규칙을 직접 만들어 그 타입에 연결할 수 있어요.', 'TypeHandler는 MyBatis가 `PreparedStatement`에 파라미터를 넣고 `ResultSet`에서 값을 꺼낼 때마다 쓰인다. 지원하지 않는 타입은 TypeHandler 인터페이스를 구현하거나 `BaseTypeHandler<T>`를 상속해 만들고, 그 핸들러를 자바 타입에 매핑한다.', 'MyBatis는 DB 메타데이터로 타입을 추론하지 않고 등록된 핸들러를 자바 타입·JDBC 타입 조합으로 고른다. 예측 가능한 대신, 핸들러 선택이 틀어지면 조용히 잘못된 변환이 일어날 수 있다.',
 '## 핵심
- 지원하지 않는 타입은 TypeHandler 인터페이스를 구현해 직접 만든다. 문서 예제처럼 `BaseTypeHandler<T>`를 상속하면 저장용 `setNonNullParameter`와 조회용 `getNullableResult`를 구현하게 된다.
- enum, java.time, 기본 타입은 MyBatis가 이미 처리한다.
- 전역 적용은 설정 파일의 `<typeHandlers>`에 핸들러와 `javaType`을 등록하고, 특정 자리에만 쓰려면 SQL 구문에 사용할 핸들러를 명시한다.

## 주의
- 기존 타입(예: String과 VARCHAR)에 핸들러를 등록하면 이미 있는 핸들러를 덮어쓴다. 그래서 전역 등록보다 필요한 매핑에만 지정하는 편이 안전하다.
- MyBatis는 DB 메타데이터로 타입을 판단하지 않으므로, 파라미터와 결과에 맞는 핸들러가 매핑되어 있는지 직접 확인해야 한다.
- `@MappedJdbcTypes`를 붙인 핸들러는 결과 매핑에서 선택되지 않을 수 있으니, 필요하면 `includeNullJdbcType=true`를 준다.',
 'TypeHandler는 해외 여행의 환전소에 비유할 수 있어요. 비유하면 한국 돈(자바 값)을 내면 현지 돈(DB 값)으로 바꿔 주고, 돌아올 때는 반대로 바꿔 주는 곳이에요. 문자열이나 숫자, 날짜처럼 흔한 돈은 기본 환전소가 이미 다 처리해 줘요. MyBatis가 지원하지 않는 특별한 타입은 환전 규칙을 직접 만들어 그 타입에 연결해야 해요.

## 용어
- **TypeHandler**: MyBatis가 SQL에 파라미터를 넣고 결과에서 값을 꺼낼 때, 값을 알맞은 자바 타입으로 다뤄 주는 클래스예요.
- **JDBC 타입**: `@MappedJdbcTypes(JdbcType.VARCHAR)`처럼 핸들러에 지정하는 DB 쪽 값의 종류예요.
- **enum**: MyBatis는 기본으로 `EnumTypeHandler`를 써서 enum 값을 이름으로 바꿔 저장해요.

enum을 이름 대신 숫자 코드로 저장해야 할 때 이 개념을 만나게 돼요. 이때 설정 파일에 `EnumOrdinalTypeHandler`를 등록하면 순서 값으로 저장돼요. AI가 만든 코드에서 `extends BaseTypeHandler`가 보이면, 처음에는 그 핸들러가 어떤 자바 타입을 바꾸는지부터 찾아보세요.', '## 핵심
- 지원하지 않거나 비표준인 타입은 TypeHandler 인터페이스를 구현해 직접 만든다. 편하게 `BaseTypeHandler<T>`를 상속하면 저장용 `setNonNullParameter` 하나와 조회용 `getNullableResult` 세 가지(칼럼 이름·칼럼 번호·CallableStatement)를 구현하면 된다.
- MyBatis는 제네릭 타입 인자를 보고 핸들러가 다루는 자바 타입을 안다. `@MappedTypes`로 자바 타입 목록을, `@MappedJdbcTypes`로 JDBC 타입 목록을 직접 지정할 수 있다.
- 3.4.5부터 JSR-310(java.time)을 기본으로 지원한다.

## 순서
1. 파라미터를 바인딩할 때 MyBatis가 값의 자바 타입(필요하면 JDBC 타입)으로 핸들러를 고른다.
2. 핸들러의 `setNonNullParameter`가 `PreparedStatement`에 값을 넣는다.
3. 결과를 읽을 때 resultMap은 `javaType=해당 타입, jdbcType=null` 조합으로 핸들러를 고른다.
4. `getNullableResult`가 `ResultSet` 값을 자바 객체로 바꾼다.

3단계에서 jdbcType이 null로 들어가기 때문에, `@MappedJdbcTypes`를 붙인 핸들러는 결과 매핑에서 선택되지 않을 수 있다. 이때는 `includeNullJdbcType=true`를 준다. 그 자바 타입의 핸들러가 하나만 등록돼 있으면 설정하지 않아도 그 핸들러를 쓴다.

## 주의
- 기존 String·VARCHAR 핸들러를 덮어쓰면 그 타입을 쓰는 모든 매핑이 영향을 받는다.', '## 설계 의도
MyBatis는 구문이 실행될 때까지 데이터 타입을 모르고, DB 메타데이터도 보지 않는다. 그래서 타입 판단을 런타임 추론이 아니라 등록된 핸들러 매핑에 맡긴다. 결과가 예측 가능하고 빠르지만, 정확한 핸들러를 파라미터와 결과에 연결할 책임은 설정하는 쪽에 있다.

## 범위 고르기
- 전역 등록: `<typeHandlers>`에 핸들러를 두면 그 자바 타입 전체에 적용된다. 예를 들어 `EnumOrdinalTypeHandler`를 `RoundingMode`에 등록하면 이름 대신 순서 값을 저장한다.
- 구문 단위 지정: 같은 enum을 어떤 곳은 숫자, 어떤 곳은 문자열로 저장해야 하면 `<result typeHandler>`나 `#{field, typeHandler=...}`로 그 자리에만 다른 핸들러를 쓴다.
- 제네릭 핸들러: 클래스를 받는 생성자를 두면 MyBatis가 핸들러를 만들 때 실제 클래스를 넘긴다. `EnumTypeHandler`가 이렇게 Enum을 확장한 모든 클래스를 다룬다.

## 위험
- `@MappedTypes`는 javaType 속성이 함께 지정되면, `@MappedJdbcTypes`는 jdbcType 속성이 함께 지정되면 무시된다. 어노테이션만 믿고 XML 속성을 함께 쓰면 의도와 다른 핸들러가 고를 수 있다.
- JDBC 타입 자동 검색은 어노테이션을 명시한 경우에만 된다. 전역 enum 기본 핸들러는 `defaultEnumTypeHandler` 설정(3.4.5부터)으로 바꿀 수 있으므로, 기존 데이터의 저장 형식과 맞는지 먼저 확인한다.',
 'public class JsonTypeHandler<T> extends BaseTypeHandler<T> {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final Class<T> type;

    public JsonTypeHandler(Class<T> type) { this.type = type; }

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, T value, JdbcType jdbcType)
            throws SQLException {
        try {
            ps.setString(i, MAPPER.writeValueAsString(value));
        } catch (JsonProcessingException e) {
            throw new SQLException("JSON 변환 실패", e);
        }
    }

    @Override
    public T getNullableResult(ResultSet rs, String column) throws SQLException {
        return parse(rs.getString(column));
    }
    // getNullableResult(ResultSet, int), getNullableResult(CallableStatement, int), parse 생략
}

<result property="steps" column="steps" javaType="com.example.FlowStep[]"
        typeHandler="com.example.common.mybatis.JsonTypeHandler"/>',
 'PUBLISHED', 'SEED', 'https://mybatis.org/mybatis-3/ko/configuration.html#typeHandlers'),

-- ───────────── vue ─────────────

-- data/seed/concepts/vue/composables.md
('컴포저블', 'vue', 'JUNIOR',
 '컴포저블은 상태와 로직을 묶어 여러 컴포넌트에서 재사용하는 함수다. 이름은 보통 use로 시작한다(useFetch, useAuth).',
 '컴포저블은 여러 화면에서 똑같이 쓰는 "상태가 있는 기능"을 함수 하나로 꺼내 둔 도구 상자예요. 필요한 컴포넌트가 불러 쓰기만 하면 돼요.', '컴포저블은 `ref`·`watchEffect`·`onMounted` 같은 컴포지션 API로 상태를 가진 로직을 감싸고, 필요한 ref들을 객체로 반환하는 `use`로 시작하는 함수다.', '컴포저블은 믹스인의 속성 출처 불명·이름 충돌·암묵적 결합을 명시적인 인자와 반환값으로 바꾼 설계다. 대신 setup 맥락에서 동기적으로 호출해야 한다는 제약을 받아들인다.',
 '## 핵심
- 안에서 `ref`, `computed`, `watch`, 생명주기 훅을 써서 상태 로직을 캡슐화하고 필요한 값을 반환한다.
- 호출할 때마다 새 상태가 만들어진다. 전역으로 공유할 상태는 상태 관리(Pinia 같은 스토어)로 따로 다룬다.
- 반환할 때 여러 ref를 담은 평범한 객체로 돌려주면 구조 분해해도 반응성이 유지된다.

## 주의
- `<script setup>` 안이나 setup 시점에 동기적으로 호출해야 생명주기 훅이 올바르게 연결된다.',
 '날짜를 예쁘게 바꾸는 함수처럼 입력을 넣으면 바로 결과가 나오는 함수는 "상태가 없는" 함수예요. 반면 마우스 위치처럼 시간이 지나며 계속 바뀌는 값을 들고 있는 기능은 "상태가 있는" 로직이에요. 컴포저블은 이런 상태 있는 로직을 함수로 꺼내 여러 컴포넌트가 나눠 쓰게 해 줘요.

비유하면 컴포저블은 "조립 키트"예요. 키트를 하나 뜯을 때마다 새 부품 세트가 나오듯, 컴포넌트가 `useMouse()`를 부를 때마다 자기만의 x, y 값을 따로 받아요. 그래서 서로 값을 망가뜨리지 않아요.

## 용어
- 컴포지션 API: `ref`, `onMounted`처럼 함수로 상태와 생명주기를 다루는 Vue의 API 모음
- 상태: 시간이 지나며 바뀌는 값 (마우스 위치, 불러온 데이터 등)
- 부수 효과: 이벤트 리스너 등록, 데이터 불러오기처럼 함수 바깥에 영향을 주는 일

## 언제 보게 되나
AI가 만든 코드에서 `useFetch`, `useAuth`처럼 `use`로 시작하는 함수는 컴포저블인 경우가 많아요. 컴포넌트에서는 `const { data, error } = useFetch(url)`처럼 꺼내 써요.', '## 핵심
- 이름은 camelCase로 쓰고 `use`로 시작하는 것이 관례다.
- 안에서 `ref`, `watch`, `watchEffect`, `onMounted`, `onUnmounted` 등 컴포지션 API를 모두 쓸 수 있다.
- 권장 반환 형태는 여러 ref를 담은 평범한 객체다. 그래야 `const { x, y } = useMouse()`처럼 구조 분해해도 반응성이 남는다.
- 인자로 ref나 getter가 올 수 있다면 `toValue()`로 값을 꺼낸다. ref면 `.value`, 함수면 호출 결과, 둘 다 아니면 그대로 돌려준다.

## 순서
1. 컴포넌트의 `<script setup>`(또는 `setup()`)이 실행되며 컴포저블을 동기적으로 호출한다.
2. 컴포저블 안의 `onMounted`·`watchEffect`가 지금 활성인 컴포넌트 인스턴스에 등록된다.
3. 마운트 뒤 `onMounted`에서 리스너를 붙이고, 언마운트 때 `onUnmounted`에서 떼어 낸다.

이 순서가 중요한 이유는 Vue가 활성 컴포넌트 인스턴스를 알 수 있는 곳이 setup 맥락뿐이기 때문이다. 그래야 생명주기 훅을 등록하고, 언마운트 때 watcher를 함께 해제해 메모리 누수를 막는다.

## 주의
- URL이 바뀔 때마다 다시 불러오려면 `toValue(url)`을 `watchEffect` 콜백 안에서 호출해야 의존성이 추적된다. 바깥에서 한 번 꺼내 두면 다시 실행되지 않는다.
- `reactive()` 객체를 반환하면 구조 분해 시 반응성 연결이 끊긴다.
- 리스너를 붙였다면 `onUnmounted`에서 반드시 정리한다.', '## 설계 의도
Vue 2의 믹스인도 로직을 재사용했지만, 여러 믹스인을 섞으면 어떤 속성이 어디서 왔는지 흐려지고, 같은 키를 등록하면 충돌하며, 믹스인끼리 공유 키로 암묵적으로 엮였다. 컴포저블은 값을 반환하고 인자로 넘기는 일반 함수 모양을 택해 이 세 문제를 없앴다. 그래서 Vue 3는 믹스인을 마이그레이션용으로만 남겨 두고 권장하지 않는다.

## 대가
활성 인스턴스에 기대는 구조라 `<script setup>`이나 `setup()`에서 동기적으로 불러야 한다. `await` 뒤에서도 부를 수 있는 곳은 컴파일러가 맥락을 복원해 주는 `<script setup>`뿐이다.

## 다른 선택지
- 렌더리스 컴포넌트(스코프 슬롯): 로직과 시각적 레이아웃을 함께 재사용할 때 맞다. 다만 인스턴스가 추가로 생겨 앱 전체에 퍼지면 성능 부담이 된다. 순수 로직만 나눌 때는 컴포저블이 낫다.
- 공유 상태: 컴포저블은 호출마다 새 상태를 만든다. 여러 컴포넌트가 한 상태를 함께 봐야 하면 상태 관리 방식을 따로 고른다.

## 위험
SSR 앱이라면 DOM을 만지는 부수 효과는 `onMounted` 같은 마운트 이후 훅에 둔다. 이 훅들은 브라우저에서만 호출되어 DOM 접근이 보장되기 때문이다.',
 '// composables/useFetch.js
import { ref, watchEffect, toValue } from "vue";

// url: 문자열, ref, getter 모두 받는다
export function useFetch(url) {
  const data = ref(null);
  const error = ref(null);

  watchEffect(() => {
    // toValue(url)을 콜백 안에서 불러야 url 안의 반응형 값이 의존성으로 추적된다
    const target = toValue(url);
    data.value = null;
    error.value = null;

    fetch(target)
      .then((res) => res.json())
      .then((json) => (data.value = json))
      .catch((err) => (error.value = err));
  });

  // ref를 담은 평범한 객체로 반환 → 구조 분해해도 반응성이 남는다
  return { data, error };
}

<!-- components/PostDetail.vue -->
<script setup>
import { useFetch } from "../composables/useFetch.js";

const props = defineProps({ id: Number });

// getter를 넘기면 props.id가 바뀔 때마다 watchEffect가 다시 불러온다
const { data, error } = useFetch(() => `/api/posts/${props.id}`);
</script>

<template>
  <p v-if="error">불러오지 못했어요: {{ error.message }}</p>
  <pre v-else-if="data">{{ data }}</pre>
  <p v-else>불러오는 중...</p>
</template>',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/guide/reusability/composables'),

-- data/seed/concepts/vue/computed-watch.md
('computed와 watch', 'vue', 'JUNIOR',
 'computed는 파생 값을 선언적으로 계산하는 데 쓰고, DOM 변경이나 비동기 작업 결과로 다른 상태를 바꾸는 부수 효과는 상태 변화에 반응하는 watch(감시자)로 수행한다.',
 'computed는 다른 값으로 새 값을 계산해 보여 주는 "자동 계산 칸"이고, watch는 값이 바뀌면 서버 요청 같은 일을 대신 해 주는 "알림 담당"이에요.', '`computed()`로 파생 값을 선언적으로 계산하고, 상태 변화에 반응하는 부수 효과는 `watch(source, callback, options)`나 의존성을 자동으로 추적하는 `watchEffect()`로 수행한다.', 'computed는 파생 값 계산만 맡고 부수 효과는 감시자로 분리한다. watch는 의존성 추적과 부수 효과를 나눠 실행 시점을 정밀하게 제어하고, watchEffect는 둘을 합쳐 간결한 대신 의존성이 명시적이지 않다.',
 '## 핵심
- computed: 다른 반응형 상태에서 파생 값을 선언적으로 계산한다.
- watch: 반응형 상태가 바뀔 때마다 콜백을 실행해 부수 효과를 수행한다. 질문이 바뀌면 API를 불러 답을 가져오는 식이다.
- watch의 소스는 ref(계산된 ref 포함), 반응형 객체, getter 함수, 이들을 담은 배열이 될 수 있다.
- `immediate: true`로 콜백을 처음에 바로 한 번 실행할 수 있고, `watchEffect()`는 콜백에서 읽은 반응형 값을 자동으로 추적한다.

## 주의
- `watch(obj.count, ...)`처럼 반응형 객체의 속성을 바로 넘기면 숫자가 전달되어 동작하지 않는다. `() => obj.count` getter로 감싼다.
- watch는 기본으로 얕게 동작해 중첩 속성 변경에는 반응하지 않는다. `deep: true`로 바꿀 수 있지만 큰 데이터 구조에서는 모든 중첩 속성을 순회해 비용이 크다.
- 요청이 끝나기 전에 소스가 다시 바뀌면 오래된 값으로 콜백 로직이 실행된다. `onWatcherCleanup()`이나 `onCleanup`으로 이전 요청을 취소한다.',
 '엑셀 표에 빗대어 볼게요. 합계 칸은 다른 칸의 숫자로 값을 계산해 보여 주기만 해요. computed가 이런 칸이에요. 다른 반응형 값에서 새 값을 어떻게 계산하는지 선언적으로 적어 둬요.

그런데 값이 바뀌었을 때 계산 말고 다른 일을 해야 할 때가 있어요. 공식 문서 예제에서는 사용자가 입력한 질문에 물음표가 들어가면 서버에 요청을 보내 답을 받아 와요. 이런 일은 watch가 맡아요. 지켜보는 값이 바뀔 때마다 넘겨 둔 콜백을 실행해 줘요.

## 용어
- 반응형 상태: Vue가 변화를 지켜보는 값이에요. `ref()`나 `reactive()`로 만들어요.
- 부수 효과: DOM을 바꾸거나 비동기 작업 결과로 다른 상태를 바꾸는 것처럼, 값을 계산하는 것 말고 다른 일을 하는 것이에요.
- 선언적: 계산 순서를 일일이 시키지 않고 "이 값은 저 값들로 이렇게 만든다"는 관계만 적어 두는 방식이에요.
- 콜백: 값이 바뀌었을 때 실행해 달라고 watch에 넘기는 함수예요. 새 값과 이전 값을 받아요.

## 언제 보게 되나
AI가 만든 Vue 코드에서 `watch(keyword, async (value) => ...)`처럼 검색어가 바뀌면 목록을 다시 불러오는 코드가 보이면 watch를 쓰는 거예요. 화면에 보여 줄 값을 계산하기만 하면 computed부터, 값이 바뀔 때 요청을 보내야 하면 watch를 떠올려 보세요.', '## 핵심
- `watch(source, callback, options)`의 소스는 ref(계산된 ref 포함), 반응형 객체, getter 함수, 여러 소스의 배열이 될 수 있다. 콜백은 새 값과 이전 값을 받는다.
- 반응형 객체를 직접 넘기면 암묵적으로 깊은 감시자가 된다. getter가 객체를 반환하면 다른 객체를 반환할 때만 실행되며, `{ deep: true }`를 주면 깊게 감시한다.
- `immediate: true`는 콜백을 즉시 한 번 실행하고, `once: true`(3.4+)는 소스가 바뀔 때 한 번만 실행한다.
- `watchEffect()`는 콜백을 즉시 실행하면서, 동기 실행 중에 읽은 반응형 값을 의존성으로 자동 추적한다.

## 순서
1. 반응형 상태가 바뀌면 컴포넌트 업데이트와 감시자 콜백이 함께 트리거될 수 있다.
2. 감시자 콜백은 중복 호출을 막기 위해 배치 처리된다.
3. 기본으로 콜백은 상위 컴포넌트 업데이트 뒤, 소유 컴포넌트의 DOM 업데이트 전에 실행된다.

그래서 기본 콜백에서 소유 컴포넌트의 DOM을 읽으면 업데이트 전 상태다. 업데이트된 DOM이 필요하면 `flush: ''post''`나 `watchPostEffect()`를 쓴다.

## 주의
- `watch(obj.count, ...)`는 숫자를 넘기므로 동작하지 않는다. `() => obj.count`처럼 getter로 감싼다.
- 비동기 콜백을 쓰는 `watchEffect()`는 첫 `await` 전에 읽은 속성만 추적한다.', '## 설계 의도
computed는 파생 값을 선언적으로 계산하는 역할로 두고, DOM 변경이나 비동기 결과에 따른 상태 변경 같은 부수 효과는 감시자로 나눴다. watch는 명시한 소스만 추적하고 소스가 실제로 바뀔 때만 콜백을 실행해, 의존성 추적과 부수 효과를 분리하고 실행 시점을 정밀하게 제어하게 한다. watchEffect는 둘을 한 단계로 합쳐 편리하고 간결한 대신 반응형 의존성이 명시적이지 않다.

## 다른 선택지와 기준
- 의존성이 여러 개이면 `watchEffect()`로 의존성 목록을 직접 관리하지 않아도 된다. 중첩 구조의 일부 속성만 쓴다면 실제로 읽은 속성만 추적하므로 깊은 감시자보다 효율적일 수 있다.
- `flush: ''sync''`는 배치 없이 변경마다 실행되므로 단순한 불리언 감시에만 쓰고, 배열처럼 동기적으로 여러 번 바뀌는 소스에는 피한다.

## 위험
- 깊은 감시는 모든 중첩 속성을 순회하므로 큰 데이터 구조에서 비용이 크다.
- `onWatcherCleanup()`(3.5+)은 콜백의 동기 실행 중에만 호출할 수 있어 `await` 뒤에서는 쓸 수 없다. 이때는 콜백 인자로 받은 `onCleanup`을 쓴다.
- 비동기 콜백 안에서 만든 감시자는 소유 컴포넌트에 바인딩되지 않으므로, 메모리 누수를 막으려면 반환된 핸들 함수로 직접 중단해야 한다.',
 '<script setup>
import { ref, computed, watch } from "vue";

const keyword = ref("");
const concepts = ref([]);

const count = computed(() => concepts.value.length);

watch(keyword, async (value) => {
  concepts.value = await fetchConcepts({ keyword: value });
});
</script>',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/guide/essentials/watchers'),

-- data/seed/concepts/vue/dynamic-route-matching.md
('라우트와 동적 매칭 (Vue Router)', 'vue', 'BEGINNER',
 'Vue Router는 URL 경로와 화면 컴포넌트를 연결한다. /users/:id처럼 경로 일부를 파라미터로 받아 같은 화면에서 다른 데이터를 보여 주고, 화면 코드를 필요할 때 불러오도록(lazy loading) 나눈다.',
 '동적 라우트는 `/users/:id`처럼 주소의 한 칸을 빈칸으로 남겨 두는 방식이에요. 빈칸에 무엇이 들어와도 같은 화면을 보여 주고, 들어온 값만 바꿔 써요.', '라우트 `path`에 `:id` 같은 동적 세그먼트(param)를 두면 매칭된 값이 `route.params`로 노출된다. 컴포지션 API에서는 `useRoute()`로 route 객체를 얻는다.', '같은 패턴의 URL을 한 컴포넌트 인스턴스로 재사용해 생성·파괴 비용을 아낀다. 대가로 일부 생명주기 훅이 다시 불리지 않아, param 변화에 직접 반응하는 코드가 필요하다.',
 '## 핵심
- 라우트 정의: `{ path: "/concepts/:id", name: "concept-detail", component: ... }`.
- 컴포넌트에서 `useRoute().params.id`로 값을 읽는다. **값은 문자열**이다.
- 이동: `<RouterLink :to="{ name: ''concept-detail'', params: { id } }">` 또는 `router.push(...)`. 이름으로 이동하면 경로가 바뀌어도 코드를 고치지 않는다.
- 지연 로딩: `component: () => import("@/views/ConceptDetailView.vue")`. 첫 화면 로딩이 가벼워진다.
- 없는 경로: `{ path: "/:pathMatch(.*)*", component: NotFoundView }`.

## 주의
- `/concepts/1`에서 `/concepts/2`로 이동하면 **같은 컴포넌트가 재사용**되어 `onMounted`가 다시 실행되지 않는다. `watch(() => route.params.id, load)`로 다시 불러온다.
- 숫자로 쓸 때는 `Number(route.params.id)`로 바꾸고, 잘못된 값이면 404 화면으로 보낸다.',
 '호텔 객실 안내판을 떠올려 보세요. 모든 방이 같은 구조라면 "객실 ___호" 안내판 하나만 만들어 두고 번호만 바꿔 붙이면 돼요. Vue Router의 동적 라우트도 같아요. `/users/johnny`와 `/users/jolyne`은 주소가 다르지만, `/users/:id`라는 라우트 하나에 함께 걸려 같은 User 화면을 보여 줘요. 화면은 빈칸에 들어온 값(`johnny`, `jolyne`)을 꺼내 사용자마다 다른 내용을 그려요.

## 용어
- 라우트: 주소(경로)와 보여 줄 컴포넌트를 짝지어 둔 규칙
- param(파라미터): 경로에서 콜론(`:`)으로 시작하는 빈칸. 실제 주소의 그 자리 값이 담긴다
- `route.params`: 지금 주소에서 꺼낸 param 값이 모인 객체

## 언제 보게 되나
게시글 상세, 사용자 프로필처럼 "목록에서 하나를 눌러 들어가는 화면"에서 거의 항상 봐요. AI가 만든 라우터 설정에 `path: ''/posts/:id''` 같은 줄이 있다면 이 기능이에요. 존재하지 않는 주소를 잡는 404 화면 라우트도 같은 문법으로 만들어요.', '## 핵심
- 라우트 배열(`createRouter`에 넘김)에 `{ path: ''/users/:id'', component: User }`처럼 콜론으로 동적 세그먼트를 정의한다.
- 매칭되면 모든 컴포넌트에서 `route.params`로 값을 읽는다. 템플릿에서는 `$route.params.id`, `<script setup>`에서는 `useRoute()`.
- 한 경로에 param을 여러 개 둘 수 있다. `/users/:username/posts/:postId`는 `{ username, postId }`가 된다. `postId: ''123''`처럼 값은 문자열이다.
- route 객체에는 `route.query`, `route.hash`도 있다.

## 순서
1. `/users/johnny`에서 `/users/jolyne`으로 이동한다.
2. 두 경로가 같은 컴포넌트를 그리므로 기존 인스턴스를 재사용한다.
3. 그래서 일부 생명주기 훅이 다시 호출되지 않고, 처음 불러온 데이터가 그대로 남는다.
4. `watch(() => route.params.id, (newId, oldId) => { ... })`로 param 변화를 지켜보거나, `onBeforeRouteUpdate(async (to, from) => { ... })`에서 `to.params.id`로 다시 불러온다.

## 주의
- 일반 param은 `/` 사이의 글자만 맞춘다. 슬래시까지 포함해 모두 잡으려면 `/:pathMatch(.*)*`처럼 param 뒤 괄호에 정규식을 둔다.
- 이름 붙인 catch-all 라우트로 `router.push`할 때는 경로를 문자열 하나가 아닌 세그먼트 배열로 넘긴다. 그렇지 않으면 슬래시가 퍼센트 인코딩된다.', '## 설계 의도
같은 컴포넌트를 그리는 두 경로 사이에서는 인스턴스를 없애고 새로 만드는 대신 재사용한다. 효율은 얻지만, 생성 시점에 한 번 데이터를 불러오는 코드는 param이 바뀌어도 다시 돌지 않는다는 대가가 있다.

## 다른 선택지와 기준
- `watch`로 `route.params`를 감시: 바뀐 뒤에 반응하면 충분할 때 쓴다. 옵션 API에서는 `created`에서 `this.$watch`로 같은 일을 한다.
- `beforeRouteUpdate`(컴포지션 API는 `onBeforeRouteUpdate`) 내비게이션 가드: 이동이 확정되기 전에 실행되고 이동을 취소할 수도 있다. 새 데이터를 받기 전에 이동을 막아야 할 수 있다면 이쪽이 맞다.

## catch-all의 세부
`(.*)` 정규식이 슬래시까지 맞추고, 뒤의 `*`는 정규식이 아니라 반복 param 수식어다. 이 수식어가 있으면 매칭 경로를 세그먼트 배열로 저장하고 루트(`/`)면 빈 문자열이 된다. 이름 붙인 라우트로 URL을 다시 만들 때 이 배열을 쓰므로, 수식어를 빼면 슬래시가 인코딩된 단일 문자열이 된다. `pathMatch`라는 이름은 관례일 뿐이다.

## 위험
History 모드를 쓰면 서버 설정도 문서 지침대로 맞춰야 한다. 경로 문법은 express에서 영감을 받은 자체 문법이라, 선택 param이나 사용자 정규식 같은 고급 패턴은 별도 문서를 확인한다.',
 '// router/index.js
const routes = [
  { path: "/", name: "home", component: HomeView },
  {
    path: "/concepts/:id",
    name: "concept-detail",
    component: () => import("@/views/ConceptDetailView.vue"),   // 지연 로딩
  },
  { path: "/:pathMatch(.*)*", name: "not-found", component: NotFoundView },
];

<!-- ConceptDetailView.vue -->
<script setup>
import { ref, watch } from "vue";
import { useRoute } from "vue-router";

const route = useRoute();
const concept = ref(null);

watch(
  () => route.params.id,
  async (id) => { concept.value = await fetchConcept(Number(id)); },
  { immediate: true },
);
</script>',
 'PUBLISHED', 'SEED', 'https://router.vuejs.org/guide/essentials/dynamic-matching.html'),

-- data/seed/concepts/vue/event-modifiers.md
('이벤트 처리와 수식어 (@submit.prevent)', 'vue', 'BEGINNER',
 '`v-on`(줄여서 `@`)은 DOM 이벤트가 일어날 때 실행할 코드를 연결하는 디렉티브다. `@submit.prevent`처럼 점으로 붙이는 수식어가 `preventDefault()` 같은 DOM 처리를 대신해 핸들러는 데이터 로직에 집중한다.',
 '버튼을 누르거나 폼을 보낼 때 "이 일을 해 줘"라고 연결하는 방법이 `@click`, `@submit`이에요. 뒤에 `.prevent`처럼 꼬리표를 붙이면 새로고침 같은 브라우저 기본 행동을 막아 줘요.', '`@event="..."`에 인라인 문이나 메서드 이름을 넣어 리스너를 단다. `.prevent`·`.stop`·`.self` 수식어는 `event.preventDefault()`·`stopPropagation()` 호출을 대신하고, `.enter`·`.ctrl`·`.exact` 같은 키 수식어로 조건을 건다.', 'DOM 이벤트 세부 처리를 템플릿의 수식어로 옮겨 메서드를 데이터 로직에 집중시킨다. 대가로 수식어 순서가 생성 코드 순서가 되므로, 조합할 때 순서를 의식해야 한다.',
 '## 핵심
- `v-on:click="handler"` 또는 `@click="handler"`로 쓴다. 값은 인라인 핸들러(`count++`)나 메서드 핸들러(`greet`)다.
- 메서드 핸들러는 네이티브 DOM Event 객체를 자동으로 받는다. 인라인 핸들러에서는 `$event`나 화살표 함수로 이벤트를 넘긴다.
- 이벤트 수식어: `.stop`(전파 중단), `.prevent`(기본 동작 막기), `.self`, `.capture`, `.once`, `.passive`.
- 키 수식어: `@keyup.enter`처럼 키 이름을 붙이면 그 키일 때만 핸들러가 불린다.

## 주의
- 폼 제출 버튼을 눌렀는데 페이지가 새로고침되면 `<form @submit.prevent="onSubmit">`으로 기본 동작을 막는다.
- `.passive`와 `.prevent`는 함께 쓰지 않는다. 브라우저 경고가 날 수 있다.
- 수식어는 적은 순서대로 코드가 만들어지므로 `.prevent.self`와 `.self.prevent`는 다르게 동작한다.',
 '초인종을 떠올려 보세요. 초인종(버튼)이 눌리면 "문을 연다"라는 행동을 미리 연결해 두는 것이 `@click`이에요. 그런데 어떤 초인종은 누르면 집 전체 조명이 깜빡이는 기본 기능이 있다고 해 볼게요. `.prevent`는 그 기본 기능은 끄고 내가 연결한 행동만 하게 하는 꼬리표예요. 폼을 보낼 때 브라우저가 페이지를 새로고침하는 기본 행동을 `@submit.prevent`가 막아 줘요.

## 용어
- **이벤트**: 클릭, 키 입력, 폼 제출처럼 화면에서 일어나는 일이에요.
- **핸들러**: 이벤트가 일어나면 실행되는 코드나 함수예요.
- **v-on / @**: 이벤트와 핸들러를 연결하는 Vue 문법이에요. `@`는 줄임말이에요.
- **수식어**: `.prevent`처럼 점으로 붙이는 꼬리표예요. 이벤트를 어떻게 다룰지 바꿔요.
- **기본 동작**: 폼 제출 시 새로고침처럼 브라우저가 원래 하는 행동이에요.

## 언제 보게 되나
로그인·글쓰기 폼에서 AI가 쓴 `<form @submit.prevent="onSubmit">`과, 검색창의 `@keyup.enter="search"`를 보게 돼요.', '## 핵심
- 메서드 vs 인라인 감지: 템플릿 컴파일러는 값이 `foo`, `foo.bar`, `foo[''bar'']`처럼 식별자·속성 경로면 메서드 핸들러로, `foo()`·`count++`면 인라인 핸들러로 처리한다.
- 인자 넘기기: `@click="say(''hello'')"`처럼 인라인에서 메서드를 호출하면 이벤트 대신 원하는 인자를 넘길 수 있다. 원래 이벤트도 필요하면 `say(''hi'', $event)`나 `(event) => say(''hi'', event)`로 쓴다.
- `.capture`·`.once`·`.passive`는 네이티브 `addEventListener` 옵션과 같다. `.once`는 최대 한 번만 실행된다.
- 시스템 수정 키 `.ctrl`·`.alt`·`.shift`·`.meta`, 정확한 조합을 요구하는 `.exact`, 마우스 버튼 `.left`·`.right`·`.middle`이 있다.

## 순서
수식어는 적은 순서대로 코드가 생성된다.
1. `@click.prevent.self`는 먼저 기본 동작을 막고 그다음 대상 검사를 하므로, 해당 엘리먼트와 자식 모두에서 클릭 기본 동작이 막힌다.
2. `@click.self.prevent`는 대상이 그 엘리먼트일 때만 다음으로 넘어가므로, 해당 엘리먼트 클릭에서만 기본 동작이 막힌다.

## 주의
- `keyup.ctrl`은 ctrl을 누른 상태에서 다른 키를 뗄 때 불린다. ctrl만 뗄 때는 불리지 않는다.
- `@click.ctrl`은 Alt·Shift가 함께 눌려도 실행된다. ctrl만일 때로 제한하려면 `@click.ctrl.exact`를 쓴다.', '## 설계 의도
핸들러 안에서 `event.preventDefault()`나 `event.stopPropagation()`을 부르는 일은 매우 흔하다. 문서는 메서드가 DOM 이벤트 세부사항 대신 데이터 로직에만 집중하는 편이 낫다고 보고, 이 처리를 디렉티브 접미사인 수식어로 옮겼다. 덕분에 같은 메서드를 다른 이벤트·다른 조건에서 재사용하기 쉽다.

## 다른 선택지와 기준
- 단순한 상태 변경은 인라인 핸들러, 로직이 길면 메서드 핸들러를 쓴다.
- 이벤트 객체와 커스텀 인자가 모두 필요하면 `$event` 또는 인라인 화살표 함수 중 하나를 고른다.
- 키는 `KeyboardEvent.key` 값을 케밥 케이스로 바꿔 `@keyup.page-down`처럼 바로 쓸 수 있고, 자주 쓰는 키는 `.enter`·`.esc`·`.delete` 같은 별칭이 있다. `.delete`는 Delete와 Backspace를 모두 잡는다.

## 위험
- `.left`·`.right`·`.middle`은 물리 버튼이 아니라 주·보조·보조2 포인팅 이벤트를 뜻한다. 왼손잡이 마우스 설정이나 트랙패드 탭에서는 물리적 위치와 다르게 트리거될 수 있다.
- `.passive`는 브라우저에 기본 동작을 막지 않겠다고 알리므로 `.prevent`와 같이 쓰면 경고가 난다.',
 '<script setup>
import { ref } from ''vue''

const email = ref('''')
const message = ref('''')

function onSubmit() {
  // .prevent가 새로고침을 막아 주므로 여기서는 데이터만 다룬다
  message.value = `${email.value}로 로그인 요청`
}

function clear(reason, event) {
  // 인라인 핸들러에서 $event로 원래 이벤트를 넘겨받는다
  console.log(reason, event.type)
  email.value = ''''
}
</script>

<template>
  <form @submit.prevent="onSubmit">
    <input v-model="email" @keyup.esc="clear(''esc'', $event)" placeholder="이메일" />
    <button type="submit">로그인</button>
  </form>
  <!-- 최대 한 번만 실행 -->
  <button type="button" @click.once="clear(''once'', $event)">한 번만 지우기</button>
  <!-- Ctrl만 눌렀을 때만 실행 -->
  <button type="button" @click.ctrl.exact="clear(''ctrl'', $event)">Ctrl+클릭</button>
  <p>{{ message }}</p>
</template>',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/guide/essentials/event-handling'),

-- data/seed/concepts/vue/lazy-route.md
('라우트 지연 로딩 (동적 import)', 'vue', 'JUNIOR',
 '라우트 지연 로딩은 `component: () => import(''./views/X.vue'')`처럼 화면 컴포넌트를 동적 import로 적어, 그 라우트에 처음 들어갈 때 불러오게 하는 방법이다. 번들을 라우트별 청크로 나눠 첫 로딩을 가볍게 한다.',
 '모든 화면을 처음부터 한꺼번에 받지 않고, 사용자가 그 화면에 처음 들어갈 때 그 화면만 받아 오게 하는 방법이에요. 첫 화면이 더 빨리 떠요.', '라우트의 `component`에 `() => import(''./views/X.vue'')`처럼 Promise를 반환하는 함수를 주면, Vue Router가 첫 진입 때만 불러와 캐시한다. 번들러가 이 동적 import를 보고 별도 청크로 나눈다.', '라우트 단위로 코드를 나눠 첫 번들 크기를 줄이는 대신, 화면에 처음 들어갈 때 청크 요청이 하나 더 생긴다. 함께 쓰이는 화면은 같은 청크로 묶어 요청 수와 청크 크기 사이에서 균형을 잡는다.',
 '## 핵심
- 정적 `import UserDetails from ...` 대신 `const UserDetails = () => import(...)`로 바꾸면 된다. 라우트 정의 안에 바로 적어도 된다.
- `component`(와 `components`) 옵션은 컴포넌트의 Promise를 반환하는 함수를 받는다. 처음 들어갈 때만 가져오고 그 뒤에는 캐시된 것을 쓴다.
- Vite나 webpack 같은 번들러를 쓰면 동적 import만으로 코드 분할이 자동으로 된다.
- 같은 라우트 아래 컴포넌트를 한 번의 요청으로 받고 싶으면 같은 청크로 묶는다 (Vite는 `manualChunks`).

## 주의
- `defineAsyncComponent`로 만든 비동기 컴포넌트를 라우트 컴포넌트로 쓰지 않는다. 라우트 컴포넌트에는 `() => import()` 함수를 그대로 준다.
- 함수형 컴포넌트를 라우트 컴포넌트로 쓰려면 `displayName`을 붙여 지연 로딩 함수와 구분되게 한다.',
 '뷔페 대신 주문하면 그때 나오는 식당을 떠올려 보세요. 뷔페는 모든 음식을 미리 차려 두느라 문을 여는 데 오래 걸리지만, 주문식은 손님이 고른 음식만 만들어 내요. 라우트 지연 로딩도 앱의 모든 화면 코드를 처음에 다 받는 대신, 사용자가 어떤 화면에 처음 들어갈 때 그 화면 코드만 받아 와요. 한 번 받은 화면은 기억해 두었다가 다시 들어갈 때 그대로 써요.

## 용어
- **라우트(route)**: 주소(URL)와 보여 줄 화면을 짝지어 둔 한 줄이에요. `/users/1`로 가면 사용자 화면이 뜨는 식이에요.
- **번들(bundle)**: 여러 자바스크립트 파일을 묶어 브라우저가 받기 좋게 만든 결과 파일이에요.
- **청크(chunk)**: 번들을 나눈 조각이에요. 필요할 때 따로 받아 와요.
- **동적 import**: `import(''./파일'')`처럼 실행 중에 필요한 순간 파일을 불러오는 문법이에요.
- **Promise**: "나중에 결과를 줄게"라는 약속 객체예요.

## 언제 보게 되나
AI가 만든 `router/index.js`에서 `component: () => import(''@/views/...'')` 줄을 보게 돼요. 위쪽에 import 문 없이 화살표 함수로 화면을 적어 둔 모양이라면 지연 로딩이에요.', '## 핵심
- `component: () => import(''./views/UserDetails.vue'')`처럼 쓴다. 함수가 Promise를 반환하기만 하면 되므로 `() => Promise.resolve({ /* 컴포넌트 정의 */ })` 같은 더 복잡한 함수도 된다.
- 문서는 일반적으로 모든 라우트에 동적 import를 쓰는 편이 좋다고 권한다.
- Vite: `vite.config.js`의 `build.rollupOptions.output.manualChunks`에 청크 이름과 파일 목록을 적어 묶는다.
- webpack: `import(/* webpackChunkName: "group-user" */ ''./UserDetails.vue'')`처럼 같은 청크 이름 주석을 달면 같은 비동기 청크로 묶인다.

## 순서
1. 앱이 시작될 때는 라우트 정의만 있고 화면 컴포넌트 코드는 아직 받지 않는다.
2. 사용자가 그 라우트에 처음 들어가면 Vue Router가 함수를 호출해 컴포넌트를 가져온다.
3. 가져온 컴포넌트를 RouterView에 그리고, 다음 진입부터는 캐시된 버전을 쓴다.

2단계가 진입 시점에 있기 때문에 사용자가 가지 않는 화면의 코드는 끝까지 내려받지 않는다.

## 주의
- 라우트 컴포넌트는 그냥 함수여야 한다. 비동기 컴포넌트는 라우트 컴포넌트 안에서 쓰는 것은 괜찮다.
- 라우트 파일 위쪽에 view 컴포넌트의 정적 import가 남아 있지 않은지 확인하기를 권한다. 문서는 정적 import를 동적 import로 바꾸라고 안내한다.', '## 설계 의도
번들러로 앱을 만들면 JavaScript 번들이 커져 페이지 로드 시간에 영향을 준다. 라우트별로 청크를 나누고 방문할 때만 불러오면 더 효율적이라는 것이 이 기능의 출발점이다. Vue Router는 별도 API를 만들지 않고 "Promise를 반환하는 함수"라는 약속만 정해, 동적 import와 번들러의 코드 분할에 그대로 올라탔다.

## 다른 선택지와 기준
- 정적 import(첫 번들에 들어감)와 동적 import는 라우트마다 `component`에 골라 쓸 수 있다. 문서는 모든 라우트에 동적 import를 쓰는 편이 좋다고 권한다.

## 위험
- 라우트 컴포넌트 자리에 함수를 받기 때문에, Vue Router는 함수형 컴포넌트와 지연 로딩 함수를 구분할 방법이 필요하다. 그래서 함수형 컴포넌트를 라우트 컴포넌트로 쓰려면 `displayName`을 붙여야 한다. 흔한 경우는 아니다.',
 '// router/index.js
import { createRouter, createWebHistory } from ''vue-router''

// 정적 import 대신 Promise를 반환하는 함수로 적는다
const UserDetails = () => import(''../views/UserDetails.vue'')

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: ''/users/:id'', component: UserDetails },
    // 라우트 정의 안에 바로 적어도 된다
    { path: ''/users/:id/dashboard'', component: () => import(''../views/UserDashboard.vue'') },
    { path: ''/users/:id/edit'', component: () => import(''../views/UserProfileEdit.vue'') },
  ],
})

// vite.config.js: 사용자 화면 셋을 같은 청크(group-user)로 묶는다
import { defineConfig } from ''vite''

export default defineConfig({
  build: {
    rollupOptions: {
      output: {
        manualChunks: {
          ''group-user'': [
            ''./src/views/UserDetails.vue'',
            ''./src/views/UserDashboard.vue'',
            ''./src/views/UserProfileEdit.vue'',
          ],
        },
      },
    },
  },
})',
 'PUBLISHED', 'SEED', 'https://router.vuejs.org/guide/advanced/lazy-loading.html'),

-- data/seed/concepts/vue/lifecycle-hooks.md
('생명주기 훅 (onMounted·onUnmounted)', 'vue', 'JUNIOR',
 '생명주기 훅은 컴포넌트가 화면에 붙을 때, 갱신될 때, 사라질 때 실행할 코드를 등록하는 함수다. 첫 데이터 로딩과 정리(cleanup)에 쓴다.',
 '생명주기 훅은 컴포넌트가 화면에 붙은 뒤, 다시 그려진 뒤, 사라진 뒤에 "이때 이 일을 해 줘" 하고 미리 맡겨 두는 알람이에요.', '`onMounted`·`onUpdated`·`onUnmounted` 등은 setup 단계에서 동기적으로 호출해 마운트·DOM 업데이트·언마운트 시점에 실행될 콜백을 등록한다.', '훅을 setup 시점의 동기 등록으로 묶어 인스턴스와 정확히 연결하는 대신, 비동기 흐름 중에는 등록할 수 없다는 제약을 둔다. 대부분의 훅은 SSR에서 호출되지 않는다.',
 '## 핵심
- `onMounted`: DOM이 그려진 뒤 실행된다. 첫 API 호출, DOM 측정, 외부 라이브러리 초기화.
- `onUnmounted`(`onBeforeUnmount`): 컴포넌트가 사라질 때 실행된다. 타이머, 이벤트 리스너, `EventSource`, 구독을 정리한다.
- `onUpdated`: 반응형 상태 변경으로 다시 그린 뒤 실행된다. 상태를 바꾸면 무한 갱신에 빠질 수 있어 드물게 쓴다.
- `<script setup>` 본문 자체가 예전의 `created` 시점이다.

## 주의
- `setInterval`, `window.addEventListener`를 등록하고 정리하지 않으면 페이지를 떠난 뒤에도 계속 실행된다(메모리 누수, 중복 요청).
- 훅은 setup 시점에 동기적으로 등록해야 한다. `await` 뒤에서 등록하면 연결되지 않는다.',
 '이사 과정에 비유해 볼게요. 짐을 다 들여놓은 뒤에야 가구 위치를 재고 인터넷을 연결할 수 있죠. 이사를 나갈 때는 전기와 가스를 꼭 끊어야 하고요. 컴포넌트도 비슷해요. 화면에 다 붙은 뒤(`onMounted`)에야 그려진 요소를 만질 수 있고, 사라진 뒤(`onUnmounted`)에는 켜 두었던 타이머나 이벤트 리스너를 정리해야 해요. 정리하지 않으면 화면을 떠난 뒤에도 계속 돌아가요.

## 용어
- 마운트: 컴포넌트의 DOM이 만들어져 부모 안에 들어간 상태
- 언마운트: 컴포넌트가 화면에서 빠진 상태
- 콜백: 나중에 불러 달라고 넘겨 두는 함수

## 언제 보게 되나
AI가 만든 Vue 코드에서 `onMounted(() => { ... })` 안에서 DOM을 만지거나, `setInterval`을 켜고 `onUnmounted`에서 `clearInterval`로 끄는 모습을 볼 수 있어요. 짝이 맞는지 꼭 확인해 보세요.', '## 핵심
- `onMounted`: 모든 동기 자식이 마운트되고 자기 DOM 트리가 부모 컨테이너에 삽입된 뒤 호출된다. 렌더링된 DOM이나 템플릿 ref에 접근하는 부수 효과를 둔다.
- `onUpdated`: 반응형 상태 변경으로 DOM 트리가 업데이트된 뒤 호출된다.
- `onUnmounted`: 모든 자식이 언마운트되고 렌더 효과·setup 중 만든 computed·watcher가 멈춘 뒤 호출된다. 타이머·DOM 리스너·서버 연결을 정리한다.
- `onBeforeMount`·`onBeforeUpdate`·`onBeforeUnmount`는 각각 그 직전에 불린다. `onBeforeUnmount` 시점의 인스턴스는 아직 완전히 동작한다.

## 순서
1. setup 단계에서 훅을 동기적으로 등록한다. 이 페이지의 모든 API가 이 규칙을 따른다.
2. `onBeforeMount`(반응형 상태 설정은 끝났고 DOM 노드는 아직 없음) → `onMounted`.
3. 상태가 바뀌면 `onBeforeUpdate` → `onUpdated`. 부모의 updated는 자식 훅 뒤에 호출된다.
4. 제거될 때 `onBeforeUnmount` → `onUnmounted`.

## 주의
- `onUpdated` 안에서 컴포넌트 상태를 바꾸면 무한 업데이트 루프가 날 수 있다. 상태를 바꿔야 하면 `onBeforeUpdate`가 안전하다.
- 여러 상태 변경이 한 렌더 사이클로 묶이므로, 특정 변경 직후의 DOM이 필요하면 `nextTick()`을 쓴다.', '## 설계 의도
훅을 setup 단계에서 동기적으로만 호출하게 한 것은 등록 시점에 어떤 인스턴스의 훅인지 확정하기 위해서다. 대신 `await` 이후처럼 setup 흐름을 벗어난 곳에서는 등록을 기대할 수 없다.

## SSR과 클라이언트 분리
마운트·업데이트·언마운트 계열 훅은 서버 사이드 렌더링 중에 호출되지 않는다. 그래서 `onMounted`는 DOM 코드를 클라이언트로 한정하는 경계로 쓰인다. 서버에서 미리 데이터를 가져와야 하면 SSR 중에만 호출되는 `onServerPrefetch`에 Promise를 반환하는 함수를 등록한다. 서버 렌더러는 그 Promise가 해결될 때까지 기다린다. 클라이언트에서 동적으로 렌더링된 경우를 위해 `onMounted`에서 데이터가 비었는지 확인하는 패턴이 함께 쓰인다.

## 오류 경계
`onErrorCaptured`는 하위 컴포넌트에서 전파된 오류를 받는다. 여러 훅이 있으면 아래에서 위로 버블링되며, `false`를 반환하면 위쪽 훅과 `app.config.errorHandler`로 더 전파되지 않는다.

## 위험
- 오류 상태를 보여 줄 때 오류를 낸 원래 콘텐츠를 다시 렌더링하면 무한 렌더 루프에 빠진다.
- 앱 루트 컨테이너가 문서 안에 있을 때만 `onMounted` 시점의 DOM이 문서 안에 있다고 보장된다.
- 비동기 컴포넌트나 `<Suspense>` 트리 안의 자식은 부모 마운트 조건에 포함되지 않는다.',
 '<script setup>
import { ref, onMounted, onUnmounted } from "vue";

const props = defineProps({ analysisId: Number });
const status = ref(null);
let timer = null;

async function refresh() {
  status.value = await fetchAnalysisStatus(props.analysisId);
  if (status.value.status === "DONE" || status.value.status === "FAILED") {
    clearInterval(timer);
  }
}

onMounted(() => {
  refresh();
  timer = setInterval(refresh, 3000);   // 3초마다 진행률 조회
});

onUnmounted(() => clearInterval(timer)); // 화면을 떠나면 멈춘다
</script>',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/api/composition-api-lifecycle'),

-- data/seed/concepts/vue/navigation-guards.md
('네비게이션 가드 (Vue Router)', 'vue', 'JUNIOR',
 '네비게이션 가드는 라우트 이동 직전에 실행되는 함수다. 로그인하지 않은 사용자를 로그인 화면으로 보내는 등 이동을 허용·취소·변경할 수 있다.',
 '네비게이션 가드는 페이지를 옮기기 직전에 서 있는 "문지기"예요. 들어가도 되는지 보고 통과시키거나, 막거나, 다른 페이지로 돌려보내요.', '`router.beforeEach((to, from) => ...)` 같은 가드는 이동 중에 호출되어 반환값으로 결정한다. `false`면 취소, 라우트 위치면 리다이렉트, `undefined`·`true`면 다음 가드로 넘긴다.', '가드를 전역·라우트별·컴포넌트 안 세 층으로 나눠 관심사별로 걸 수 있게 했다. `next` 콜백 대신 반환값으로 결정하게 바꿔 두 번 호출 같은 실수를 구조적으로 없앴다.',
 '## 핵심
- 전역 가드 `router.beforeEach((to, from) => ...)`에서 `false`를 반환하면 이동을 취소하고, 경로를 반환하면 그곳으로 보낸다.
- 라우트에 `meta: { requiresAuth: true }`를 달아 가드에서 확인하는 방식이 일반적이다.
- 가드 안에서 Pinia 스토어를 쓸 수 있다(앱에 Pinia가 설치된 뒤 호출).

## 주의
프론트엔드 가드는 화면 이동만 막는다. 보안은 반드시 백엔드 API가 인증·인가로 지켜야 한다.',
 '놀이공원 입구를 떠올려 보세요. 문지기가 표를 확인하고, 표가 없으면 매표소로 보내고, 문제가 있으면 아예 못 들어가게 막아요. Vue Router의 네비게이션 가드도 페이지 이동이 일어날 때마다 이런 확인을 해요. 예를 들어 로그인하지 않은 사용자가 마이페이지로 가려 하면 로그인 화면으로 돌려보낼 수 있어요.

## 용어
- 네비게이션: 한 라우트(페이지)에서 다른 라우트로 옮기는 일
- `to`: 가려는 곳의 라우트 정보
- `from`: 지금 떠나는 곳의 라우트 정보
- 리다이렉트: 원래 가려던 곳 대신 다른 곳으로 보내는 것

## 언제 보게 되나
AI가 만든 라우터 파일(`router/index.js`)에서 `router.beforeEach`로 로그인 여부를 확인하는 코드를 볼 수 있어요. 글을 쓰다 페이지를 떠나려 할 때 "저장하지 않은 내용이 있어요" 창이 뜨는 것도 가드로 만들어요. 다만 가드는 화면 이동만 막을 뿐이라, 데이터 보호는 서버가 따로 해야 한다는 점을 기억하세요.', '## 핵심
- 전역: `router.beforeEach`(모든 이동), `router.beforeResolve`(이동 확정 직전), `router.afterEach`(이동 뒤, 결과를 바꿀 수 없음).
- 라우트별: 라우트 정의의 `beforeEnter`. 함수 배열로 여러 가드를 재사용할 수 있다.
- 컴포넌트 안: `beforeRouteEnter`·`beforeRouteUpdate`·`beforeRouteLeave`. 컴포지션 API에서는 `onBeforeRouteUpdate`·`onBeforeRouteLeave`.
- 반환값: `false`는 취소(주소창이 바뀌었으면 `from`으로 되돌림), 라우트 위치는 리다이렉트(`router.push`처럼 `name`·`replace: true` 사용 가능), 오류를 던지면 취소되고 `router.onError()` 콜백이 불린다.

## 순서
1. 전역 `beforeEach`가 먼저 호출된다.
2. 컴포넌트 안 가드와 비동기 라우트 컴포넌트가 처리된 뒤 `beforeResolve`가 이동 확정 직전에 호출된다.
3. 이동이 끝나면 `afterEach(to, from, failure)`가 불린다.

`beforeResolve`가 늦게 불리는 덕분에, 사용자가 페이지에 못 들어가는 경우 하지 않아도 될 데이터 패칭을 여기에 두기 좋다.

## 주의
- 로그인 리다이렉트에는 `to.name !== ''Login''` 조건을 둬서 무한 리다이렉트를 막는다.
- 세 번째 인자 `next`를 선언하면 반드시 경로마다 한 번만 호출해야 한다. Vue Router 5.0.3부터 개발 모드에서 사용 중단 경고가 나므로 값을 반환하는 방식으로 쓴다.', '## 설계 의도
가드를 세 층으로 나눈 이유는 검사 범위가 다르기 때문이다. 앱 전체 규칙(인증)은 전역, 특정 라우트 진입 규칙은 `beforeEnter`, 화면 상태에 달린 규칙(저장 안 한 편집)은 컴포넌트 안에 둔다. `next` 인자는 흔한 실수의 원인이라 RFC를 거쳐 제거 대상이 되었고, 반환값 방식으로 결정이 한 번만 나게 됐다.

## 다른 선택지와 기준
- `beforeEnter` 대신 라우트 `meta` 필드 + 전역 가드로 비슷한 동작을 만들 수 있다. 여러 라우트에 같은 규칙을 걸 때는 meta 쪽이 관리하기 쉽다.
- 인증은 이른 `beforeEach`, 권한 요청·데이터 준비처럼 무거운 일은 `beforeResolve`, 분석 전송·제목 변경은 `afterEach`에서 `failure`가 없을 때 한다.
- Vue 3.3부터 가드 안에서 `inject()`를 쓸 수 있어 `app.provide()` 값이나 Pinia 스토어를 읽을 수 있다.

## 위험
- `beforeEnter`는 다른 라우트에서 들어올 때만 실행된다. `/users/2`에서 `/users/3`처럼 params·query·hash만 바뀌면 다시 불리지 않는다.
- `beforeRouteEnter`는 인스턴스가 만들어지기 전이라 `this`가 없다.
- `next`를 선언만 하고 호출하지 않으면 값을 반환해도 이동이 실패하거나 끝나지 않는다.
- `__VUE_OPTIONS_API__`를 `false`로 두면 옵션 API 가드는 호출되지 않는다.',
 '// router/index.js
router.beforeEach((to) => {
  const auth = useAuthStore();
  if (to.meta.requiresAuth && !auth.isLoggedIn) {
    return { name: "login", query: { redirect: to.fullPath } };
  }
});

// 라우트 정의
const routes = [{ path: "/analyses", component: AnalysisList, meta: { requiresAuth: true } }];',
 'PUBLISHED', 'SEED', 'https://router.vuejs.org/guide/advanced/navigation-guards.html'),

-- data/seed/concepts/vue/pinia-store.md
('Pinia 스토어', 'vue', 'BEGINNER',
 'Pinia는 Vue의 공식 상태 관리 라이브러리다. 로그인 사용자처럼 여러 화면이 함께 쓰는 상태를 스토어 하나에 모아 두고 어디서나 읽고 바꾼다.',
 'Pinia 스토어는 여러 화면이 함께 쓰는 정보를 넣어 두는 "공용 게시판"이에요. 어느 화면에서든 같은 게시판을 꺼내 읽고 고칠 수 있어요.', '`defineStore(id, options | setupFn)`로 스토어를 정의하고, 컴포넌트의 `<script setup>`에서 `useXxxStore()`를 호출해 state·getters·actions에 접근한다.', 'Pinia는 옵션 스토어(쉬움)와 setup 스토어(유연함) 두 문법을 함께 둔다. setup 스토어는 watcher·컴포저블을 자유롭게 쓰는 대신 비공개 state를 가질 수 없고 SSR에서 복잡해진다.',
 '## 핵심
- `defineStore("이름", ...)`로 정의한다. state(상태), getters(계산 값), actions(상태를 바꾸는 함수, API 호출)로 구성된다.
- setup 문법을 쓰면 `ref`가 state, `computed`가 getter, 함수가 action이 된다.
- 컴포넌트에서 `useXxxStore()`로 꺼내 쓴다.

## 주의
- 한 화면에서만 쓰는 상태까지 스토어에 넣으면 흐름이 복잡해진다.
- 새로고침하면 스토어 상태는 사라진다. 유지가 필요한 값(토큰 등)은 저장 위치와 보안을 따로 결정한다.',
 '학교 교실 앞 게시판을 떠올려 보세요. 시간표나 공지처럼 모두가 알아야 하는 정보는 각자 공책에 따로 적지 않고 게시판 하나에 붙여 둬요. 누군가 공지를 바꾸면 모두가 바뀐 공지를 보게 되죠. Pinia 스토어가 바로 이 게시판이에요. 로그인한 사용자 정보, 장바구니처럼 여러 화면이 함께 보는 값을 한곳에 모아 둬요.

## 용어
- 스토어: 공유할 상태와 그 상태를 다루는 함수를 묶은 단위
- state: 스토어가 들고 있는 데이터
- getters: state로 계산한 값 (컴포넌트의 computed와 비슷함)
- actions: state를 바꾸는 함수 (컴포넌트의 메서드와 비슷함)

## 언제 보게 되나
AI가 만든 Vue 프로젝트의 `stores/` 폴더에 `useAuthStore`, `useCartStore`처럼 `use…Store` 이름의 파일이 있다면 Pinia 스토어예요. 화면에서는 `const store = useCounterStore()`처럼 꺼내 써요.', '## 핵심
- `defineStore()`의 첫 인자는 앱 전체에서 고유한 id다. Pinia가 이 id로 스토어를 devtools에 연결한다. 반환 함수 이름은 `use`와 `Store`로 감싸는 것이 관례다.
- 두 번째 인자는 옵션 객체(`state`·`getters`·`actions`) 또는 setup 함수다.
- setup 스토어에서는 `ref()`가 state, `computed()`가 getter, 함수가 action이 된다. state는 모두 반환해야 Pinia가 state로 인식한다.
- 스토어마다 파일을 따로 두면 번들러 코드 분할과 TypeScript 추론을 얻는다.

## 순서
1. `defineStore()`는 정의만 한다. 이 시점에는 스토어가 만들어지지 않는다.
2. 컴포넌트 `<script setup>`(또는 `setup()`)에서 `useCounterStore()`를 처음 호출할 때 스토어가 생성된다.
3. 반환된 `store`에서 state·getters·actions를 바로 쓴다. `reactive`로 감싼 객체라 getter에 `.value`를 붙이지 않는다.

## 주의
- `const { name, doubleCount } = store`처럼 구조 분해하면 반응성이 끊겨 값이 처음 값에 고정된다. state·getter는 `storeToRefs(store)`로 꺼내고, action은 스토어에 바인딩되어 있어 그대로 구조 분해해도 된다.
- 옵션 스토어의 action 안에서는 `this.count++`처럼 `this`로 state에 접근한다.', '## 설계 의도
Pinia는 Vue의 옵션 API·컴포지션 API 구분을 그대로 가져와 두 문법을 둔다. 옵션 스토어는 다루기 쉽고, setup 스토어는 스토어 안에서 watcher를 만들고 컴포저블을 자유롭게 쓸 수 있어 더 유연하다. 문서는 어느 쪽이 정답이라 하지 않고 익숙한 쪽을 고르라고 한다.

## setup 스토어의 대가
- 비공개 state를 둘 수 없다. state를 일부만 반환하거나 readonly로 만들면 SSR, devtools, 플러그인이 깨진다.
- 컴포저블을 쓰면 SSR에서 복잡해진다.
- `inject()`나 `useRoute()`로 앱 수준에서 제공된 값을 읽을 수 있지만, route나 주입값은 스토어 소유가 아니므로 반환하지 않는다. 컴포넌트에서 직접 `useRoute()`·`inject()`로 읽으면 된다.

## 고르는 기준
- 팀이 옵션 API에 익숙하고 스토어 로직이 단순하면 옵션 스토어.
- 스토어 안에서 다른 상태를 감시하거나 기존 컴포저블을 재사용해야 하면 setup 스토어.
- 아직 setup 컴포넌트를 쓰지 않는 코드에서는 map 헬퍼로 Pinia를 쓸 수 있다.

## 위험
스토어가 `reactive` 객체라는 점을 놓치고 구조 분해하면 화면이 갱신되지 않는 버그가 조용히 생긴다.',
 '// stores/auth.js
import { defineStore } from "pinia";
import { ref, computed } from "vue";

export const useAuthStore = defineStore("auth", () => {
  const user = ref(null);
  const isLoggedIn = computed(() => user.value !== null);

  async function login(email, password) {
    const res = await api.post("/api/auth/login", { email, password });
    user.value = res.data.user;
  }

  function logout() {
    user.value = null;
  }

  return { user, isLoggedIn, login, logout };
});',
 'PUBLISHED', 'SEED', 'https://pinia.vuejs.org/core-concepts/'),

-- data/seed/concepts/vue/props-emit.md
('props와 emit', 'vue', 'BEGINNER',
 '부모 컴포넌트는 props로 자식에게 데이터를 내려주고, 자식은 emit으로 이벤트를 올려 부모에게 알린다. 데이터는 아래로, 이벤트는 위로 흐른다.',
 'props는 부모 컴포넌트가 자식에게 건네주는 "택배 상자"예요. 자식은 상자 안 물건을 쓰기만 하고, 바꾸고 싶으면 부모에게 이벤트로 알려요.', '`defineProps()`로 받을 prop의 이름·타입·필수 여부·기본값을 선언한다. prop은 부모에서 자식으로 흐르는 단방향 바인딩이고, 자식은 이벤트를 발생시켜 부모가 상태를 바꾸게 한다.', 'prop을 읽기 전용 하향 바인딩으로 두어 자식이 부모 상태를 몰래 바꾸는 일을 막고 데이터 흐름을 추적하기 쉽게 했다. 대신 객체·배열의 중첩 변경까지 막지는 않는다.',
 '## 핵심
- `defineProps`로 받을 값과 타입을 선언한다.
- `defineEmits`로 올릴 이벤트 이름을 선언하고, `emit("이름", 값)`으로 보낸다.
- 부모는 `<Child :item="x" @remove="onRemove" />`처럼 연결한다.

## 최신 문법 (Vue 3.5)
- `const { title, size = "md" } = defineProps({ ... })`처럼 props를 구조 분해해도 반응성이 유지되고, 기본값을 자바스크립트 문법으로 줄 수 있다.
- 단, 구조 분해한 값을 `watch`하려면 `watch(() => title, ...)`처럼 함수로 감싼다.
- 부모와 값을 양방향으로 묶는 경우(입력 컴포넌트)는 props + emit 대신 `defineModel`(3.4+)이 더 간단하다.

## 주의
- 자식이 props를 직접 바꾸면 안 된다(읽기 전용). 바꾸고 싶으면 이벤트를 올려 부모가 바꾸게 한다.
- 여러 단계 아래로 계속 전달해야 하면 provide/inject나 Pinia 스토어를 고려한다.',
 '부모가 자식에게 택배를 보낸다고 생각해 보세요. 부모는 상자에 "제목", "좋아요 수" 같은 물건을 넣어 보내고, 자식은 받은 물건으로 화면을 그려요. 자식이 물건을 마음대로 바꿔 버리면 부모는 무슨 일이 생겼는지 모르게 되죠. 그래서 자식은 받은 값을 고치지 않고, 바꾸고 싶으면 "이렇게 바꿔 주세요" 하고 부모에게 이벤트를 보내요. 그러면 부모가 직접 값을 바꾸고 새 상자를 다시 보내 줘요.

## 용어
- prop: 부모가 자식 컴포넌트에 넘기는 값
- 단방향 데이터 흐름: 값이 부모에서 자식 쪽으로만 흐르는 것
- `:` (v-bind): 값을 글자 그대로가 아니라 자바스크립트 표현식으로 넘기라는 표시

## 언제 보게 되나
`<BlogPost :title="post.title" />`처럼 컴포넌트 태그에 속성을 넘기는 곳, 그리고 자식 파일 맨 위의 `defineProps(...)`에서 거의 항상 봐요. 숫자 `42`나 `false`를 넘길 때도 `:`를 붙여야 글자가 아닌 값으로 전달돼요.', '## 핵심
- `<script setup>`에서는 `defineProps()` 매크로, 아니면 `props` 옵션으로 선언한다. 둘은 같은 옵션 API를 공유한다.
- 객체 문법에서는 키가 prop 이름, 값이 타입 생성자다. `{ type, required, default, validator }`로 검증을 건다. 객체·배열 기본값은 팩토리 함수에서 반환한다.
- 모든 prop은 기본적으로 선택이다. 전달되지 않으면 Boolean이 아닌 prop은 `undefined`, Boolean prop은 `false`가 된다.
- 선언은 camelCase(`greetingMessage`), 템플릿에서 전달할 때는 kebab-case(`greeting-message`)가 관례다.

## 순서
1. props는 컴포넌트 인스턴스가 생성되기 전에 검증된다.
2. 그래서 `default`·`validator` 안에서는 `data`·`computed` 같은 인스턴스 속성을 쓸 수 없다.
3. 부모가 업데이트되면 자식의 모든 prop이 최신 값으로 갱신된다. 자식이 바꾼 값은 이때 덮어써지므로 직접 바꾸면 안 된다.

## 주의
- `props.foo = ''bar''`는 읽기 전용이라 콘솔 경고가 난다. 초기값으로만 쓸 거면 `ref(props.initialCounter)`, 변환이 필요하면 `computed(() => props.size.trim())`로 만든다.
- 3.5부터 `const { foo } = defineProps(...)` 구조 분해도 반응성이 유지된다. 다만 `watch(foo, ...)`는 동작하지 않으니 `watch(() => foo, ...)`로 감싼다.', '## 설계 의도
prop은 하향식 단방향 바인딩이다. 자식이 실수로 부모 상태를 바꾸는 일을 막아 앱의 데이터 흐름을 읽기 쉽게 만드는 것이 목적이다. 명시적 선언을 요구하는 이유도 있다. 선언된 prop과 폴스루 속성을 Vue가 구분해야 하기 때문이다.

## 포기한 것
객체·배열 prop의 중첩 속성 변경은 막지 않는다. 자바스크립트가 참조로 전달하고, Vue가 이를 막는 것은 비효율적이라서다. 그 결과 자식이 부모 상태에 영향을 줄 수 있고 부모 쪽에서는 드러나지 않는다. 설계상 강하게 묶인 부모·자식이 아니라면 자식이 이벤트를 발생시켜 부모가 바꾸게 한다.

## 다른 선택지와 기준
- 타입 기반 선언 `defineProps<{ msg: string }>()`는 런타임 선언으로 컴파일된다. TypeScript를 쓰면 이쪽이 중복이 적다. 기본값은 3.5의 구조 분해 기본값 문법과 잘 맞는다.
- 런타임 선언은 커스텀 클래스를 `type`에 넣어 `instanceof`로 검사하거나 `validator`를 붙일 수 있다.

## 위험
- `[String, Boolean]` 순서로 선언하면 속성만 쓴 `disabled`가 `true`가 아니라 빈 문자열이 된다. Boolean을 String보다 앞에 둔다.
- `defineProps()` 인자는 컴파일 때 바깥 스코프로 옮겨지므로 `<script setup>`의 다른 변수를 참조할 수 없다.
- prop 검증 경고는 개발 빌드에서만 나온다.',
 '<!-- ConceptItem.vue -->
<script setup>
const props = defineProps({ concept: { type: Object, required: true } });
const emit = defineEmits(["wish"]);
</script>

<template>
  <li>
    {{ props.concept.name }}
    <button @click="emit(''wish'', props.concept.id)">찜</button>
  </li>
</template>

<!-- 부모 -->
<ConceptItem v-for="c in concepts" :key="c.id" :concept="c" @wish="toggleWish" />',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/guide/components/props'),

-- data/seed/concepts/vue/provide-inject.md
('provide/inject', 'vue', 'JUNIOR',
 'provide/inject는 상위 컴포넌트가 제공한 값을 중간 컴포넌트를 거치지 않고 하위 컴포넌트가 바로 꺼내 쓰는 방법이다. props를 여러 단계로 계속 넘기는 문제(prop drilling)를 줄인다.',
 'provide/inject는 할머니가 손주에게 직접 용돈을 보내는 것처럼, 위쪽 컴포넌트가 중간 단계를 건너뛰고 아래쪽 컴포넌트에 값을 바로 건네는 방법이에요.', '조상 컴포넌트가 `provide(key, value)`로 값을 제공하면 깊이와 상관없이 자손이 `inject(key, 기본값)`으로 꺼낸다. 키는 문자열이나 Symbol이다.', 'prop drilling을 없애려고 조상을 의존성 제공자로 만드는 설계다. 중간 컴포넌트의 선언이 사라지는 대신, 값이 어디서 왔는지 코드에 덜 드러나고 키 충돌 관리가 필요해진다.',
 '## 핵심
- 상위: `provide(키, 값)`. 하위: `inject(키, 기본값)`.
- ref를 provide하면 하위에서도 반응형으로 갱신된다.
- 키는 문자열보다 `Symbol`을 파일로 export해 쓰면 이름 충돌을 막는다.
- 앱 전체에는 `app.provide`로 제공한다.

## 언제 무엇을
- 부모-자식 한 단계: props/emit.
- 특정 컴포넌트 트리 안에서만 공유(탭 그룹, 폼 컨텍스트): provide/inject.
- 앱 전체에서 공유(로그인 사용자): Pinia 스토어.

## 주의
- 하위에서 값을 마음대로 바꾸면 흐름을 추적하기 어렵다. `readonly`로 제공하고, 바꾸는 함수를 함께 provide한다.
- 어디서 제공된 값인지 코드만 보고 찾기 어렵다. 남용하지 않는다.',
 '할머니가 손주에게 용돈을 주고 싶은데, 매번 엄마 아빠를 거쳐 전달해야 한다면 번거롭겠죠. 엄마 아빠는 그 돈에 관심도 없는데 받아서 넘기는 일만 해야 하니까요. Vue에서 props로 깊은 자식에게 값을 넘길 때 생기는 일이 이와 같아요. 이것을 "props drilling"이라고 불러요.

provide/inject를 쓰면 할머니(위쪽 컴포넌트)가 "이 이름으로 값을 맡겨 둘게"라고 provide하고, 손주(아래쪽 컴포넌트)는 같은 이름으로 inject해서 바로 꺼내요. 중간 컴포넌트는 아무것도 하지 않아도 돼요.

## 용어
- provide: 자손이 쓸 수 있게 값을 맡겨 두는 것
- inject: 조상이 맡긴 값을 이름(키)으로 꺼내는 것
- 주입 키: 값을 찾을 때 쓰는 이름. 글자(문자열)나 Symbol을 쓴다

## 언제 보게 되나
폼 안의 여러 입력 칸, 탭 묶음처럼 한 덩어리 컴포넌트들이 같은 정보를 나눠 볼 때 쓰여요. 앱 전체에 값을 주는 `app.provide(...)`는 플러그인 코드에서 보게 돼요.', '## 핵심
- `provide()`는 키와 값을 받는다. 한 컴포넌트가 서로 다른 키로 여러 번 호출할 수 있다.
- 값으로 `ref` 같은 반응형 상태를 넘기면 자손이 제공자와 반응형으로 연결된다. 주입된 ref는 자동 언래핑되지 않는다.
- 같은 키를 여러 조상이 제공하면 부모 체인에서 가장 가까운 쪽 값을 쓴다.
- `app.provide()`로 제공한 값은 앱의 모든 컴포넌트에서 쓸 수 있다.

## 순서
1. `<script setup>`이 아니면 `provide()`·`inject()`는 `setup()` 안에서 동기적으로 호출해야 한다.
2. 옵션 API에서는 주입이 컴포넌트 자체 상태보다 먼저 해결된다. 그래서 `data()`에서 주입된 값을 초기값으로 쓸 수 있다.
3. 키를 찾지 못하면 런타임 경고가 난다. 선택적 제공자라면 `inject(''message'', ''default value'')`처럼 기본값을 준다.

## 주의
- 기본값을 만드는 비용이 크면 `inject(''key'', () => new ExpensiveClass(), true)`처럼 세 번째 인자를 `true`로 두어 팩토리 함수로 처리한다.
- 옵션 API의 `provide()` 함수에서 `this.message`를 그대로 넘기면 반응형이 아니다. `computed(() => this.message)`로 감싼다.
- 자손이 값을 바꿔야 하면 상태와 함께 변경 함수(`updateLocation`)를 제공한다.', '## 설계 의도
props만 쓰면 관심 없는 중간 컴포넌트까지 prop을 선언하고 전달해야 하고, 체인이 길수록 영향받는 컴포넌트가 늘어난다. provide/inject는 조상을 자손 전체의 의존성 제공자로 만들어 이 전달을 없앴다. 대가로 값의 출처가 템플릿에서 보이지 않게 된다.

## 변경 책임을 어디에 두나
문서는 반응형 상태의 변경을 가능하면 제공자 안에서만 하라고 권한다. 상태와 변경 로직이 한 컴포넌트에 있어야 유지보수가 쉽다. 자손이 바꿔야 하면 변경 함수를 함께 제공하고, 아예 바꾸지 못하게 하려면 `readonly()`로 감싸 제공한다.

## 다른 선택지와 기준
- 한두 단계 전달이면 props가 더 명시적이다.
- 특정 컴포넌트 트리 안에서 공유하면 컴포넌트 provide, 앱 전체나 플러그인이 제공하면 `app.provide()`.
- 옵션 API에서 로컬 이름을 바꾸려면 `inject: { localMessage: { from: ''message'' } }` 객체 문법을 쓴다.

## 위험
대규모 앱이나 다른 개발자가 쓸 컴포넌트에서 문자열 키를 쓰면 충돌할 수 있다. Symbol 키를 별도 파일에서 export해 제공자·주입자가 같은 키를 import하게 한다.',
 '// keys.js
export const FormKey = Symbol("form");

<!-- ConceptForm.vue (상위) -->
<script setup>
import { provide, reactive, readonly } from "vue";
import { FormKey } from "./keys";

const errors = reactive({});
function setError(field, message) { errors[field] = message; }
provide(FormKey, { errors: readonly(errors), setError });
</script>

<!-- FormField.vue (몇 단계 아래) -->
<script setup>
import { inject } from "vue";
import { FormKey } from "./keys";

const props = defineProps({ name: String });
const { errors } = inject(FormKey);
</script>

<template>
  <slot />
  <p v-if="errors[props.name]" class="error">{{ errors[props.name] }}</p>
</template>',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/guide/components/provide-inject'),

-- data/seed/concepts/vue/reactivity.md
('반응성 (ref·reactive)', 'vue', 'BEGINNER',
 'Vue의 반응성은 상태가 바뀌면 그 상태를 쓰는 화면이 자동으로 다시 그려지는 성질이다. Composition API에서는 ref와 reactive로 반응형 상태를 만든다.',
 '반응성은 값이 바뀌면 그 값을 보여 주는 화면이 저절로 다시 그려지는 성질이에요. 값을 `ref`라는 상자에 담아 두면 Vue가 상자를 지켜봐요.', '`ref()`는 값을 `.value` 속성이 있는 객체로 감싸고, `reactive()`는 객체 자체를 Proxy로 만든다. 렌더링 때 읽힌 상태가 바뀌면 그 상태를 쓰는 컴포넌트가 다시 렌더링된다.', 'Vue는 getter·setter와 Proxy로 접근을 가로채 의존성을 추적한다. 단순 변수는 가로챌 수 없어 `.value`라는 문법 비용을 받아들였고, `reactive()`는 교체·구조 분해에 약해 `ref()`가 기본으로 권장된다.',
 '## 핵심
- `ref(값)`: 어떤 타입이든 감싼다. 스크립트에서는 `.value`로 읽고 쓰고, 템플릿에서는 `.value` 없이 쓴다.
- `reactive(객체)`: 객체 자체를 반응형으로 만든다. 객체·배열에만 쓸 수 있다.
- 공식 문서는 기본 선택으로 `ref`를 권한다.

## Options API와 비교
- Vue 2 시절 방식인 Options API는 `data()`, `methods`, `computed` 객체 속성으로 컴포넌트를 나눠 쓰고 `this.count`로 접근한다.
- Vue 3의 `<script setup>` + Composition API는 `ref`·함수를 그냥 선언하고, 관련 로직을 한곳에 모으거나 컴포저블로 빼기 쉽다.
- AI가 두 방식을 한 컴포넌트에 섞어 내는 경우가 있다. 한 프로젝트 안에서는 한 방식으로 통일한다.

## 주의
- `reactive` 객체를 구조 분해하거나 통째로 새 객체를 대입하면 반응성이 끊긴다.
- 스크립트에서 `.value`를 빼먹는 실수가 흔하다.',
 '택배 보관함에 센서가 달려 있다고 상상해 보세요. 누군가 상자 안의 물건을 바꾸면 센서가 알아채고, 그 상자를 지켜보던 사람에게 바로 알려 줘요. Vue의 `ref`가 이 센서 달린 상자예요. `const count = ref(0)`처럼 값을 상자에 넣어 두면, 화면은 이 상자를 지켜보다가 값이 바뀌면 알아서 다시 그려져요. 그냥 변수 `let count = 0`은 센서가 없어서 바뀌어도 화면이 모르고요.

## 용어
- 반응형 상태: 바뀌면 화면이 자동으로 갱신되는 값
- `.value`: `ref` 상자 안의 실제 값을 꺼내거나 바꾸는 손잡이. 스크립트에서는 붙이고, 템플릿에서는 생략한다
- 렌더링: 상태를 바탕으로 화면(DOM)을 그리는 일

## 언제 보게 되나
AI가 만든 Vue 3 코드의 `<script setup>`에서 `const items = ref([])`, `count.value++` 같은 줄을 거의 항상 봐요. 화면이 안 바뀌는 버그가 나면 `.value`를 빼먹었는지, 그냥 변수로 선언했는지 먼저 확인해 보세요.', '## 핵심
- `ref(값)`은 어떤 값이든 담고 깊은 반응성을 가진다. 중첩 객체·배열을 바꿔도 감지된다. 객체 값은 내부에서 `reactive()`로 변환된다.
- `reactive(객체)`는 객체·배열·Map·Set에만 쓸 수 있고 원시 타입은 안 된다. 반환값은 원본과 다른 Proxy이며, 프록시만 반응형이다.
- `<script setup>`에서 선언한 최상위 변수·함수는 템플릿에서 바로 쓸 수 있다. 템플릿에서 ref는 자동 언래핑되어 `.value`를 붙이지 않는다.
- 깊은 반응성이 필요 없으면 `shallowRef()`·`shallowReactive()`로 끈다.

## 순서
1. 컴포넌트가 처음 렌더링될 때 Vue는 사용된 ref를 모두 추적한다.
2. ref가 바뀌면 추적 중인 컴포넌트의 재렌더링이 트리거된다.
3. DOM 업데이트는 동기적으로 적용되지 않고 "다음 틱"까지 모인다. 그래서 상태를 여러 번 바꿔도 컴포넌트는 한 번만 업데이트된다.
4. 바뀐 DOM을 바로 읽어야 하면 `await nextTick()` 뒤에 읽는다.

## 주의
- `let state = reactive({...})`에 새 `reactive()`를 다시 대입하면 첫 참조와 연결이 끊긴다.
- `let { count } = state`처럼 원시 속성을 구조 분해하거나 함수에 넘기면 반응성이 끊긴다.
- 템플릿 언래핑은 최상위 속성에만 된다. `{{ object.id + 1 }}`은 `[object Object]1`이 되므로 `id`를 최상위로 구조 분해한다.', '## 설계 의도
일반 자바스크립트는 단순 변수의 읽기·쓰기를 감지할 수 없다. Vue는 객체 속성의 getter에서 추적하고 setter에서 트리거하는 방식을 택했고, 그 결과가 ref의 `.value`다. 같은 이유로 ref는 함수에 넘겨도 최신 값과 반응성 연결을 유지해 재사용 코드로 빼기 좋다.

## ref와 reactive 중 무엇을
`reactive()`는 속성 접근으로 추적하므로 같은 객체 참조를 계속 써야 한다. 객체 교체, 원시 속성 구조 분해, 속성을 함수에 넘기기에서 연결이 끊기고 원시 타입은 담지 못한다. 문서는 이 한계 때문에 `ref()`를 기본으로 권한다. `reactive()` 안의 ref는 자동 언래핑되지만, 반응형 배열이나 Map의 요소인 ref는 언래핑되지 않아 `.value`가 필요하다는 비대칭도 기억한다.

## 성능 선택지
깊은 반응성은 편하지만 대용량 객체를 관찰하는 비용이 든다. `shallowRef()`는 `.value` 접근만 추적하므로 큰 불변 구조나 외부 라이브러리가 관리하는 상태에 쓴다.

## 위험
- 원본 객체를 직접 바꾸면 업데이트가 일어나지 않는다. 항상 프록시만 다룬다.
- 옵션 API에서 `data()`에 없던 속성을 `this`에 직접 붙이면 반응형 업데이트를 일으키지 못한다.
- 디바운스처럼 상태를 가진 함수를 `methods`에 바로 두면 인스턴스끼리 공유되어 서로 간섭한다.',
 '<script setup>
import { ref } from "vue";

const count = ref(0);
const todos = ref([]);

function add(text) {
  todos.value.push({ id: Date.now(), text });
  count.value++;
}
</script>

<template>
  <p>할 일 {{ count }}개</p>
  <button @click="add(''새 할 일'')">추가</button>
</template>',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/guide/essentials/reactivity-fundamentals'),

-- data/seed/concepts/vue/router-link.md
('RouterLink와 이름 있는 라우트', 'vue', 'BEGINNER',
 'RouterLink는 Vue Router가 제공하는 링크 컴포넌트이고, RouterView는 현재 URL에 맞는 화면 컴포넌트를 그리는 자리다. 일반 a 태그 대신 RouterLink를 쓰면 페이지를 새로 불러오지 않고 URL만 바꿔 화면을 옮긴다.',
 'RouterLink는 앱 안에서 화면을 옮겨 주는 "엘리베이터 버튼"이고, RouterView는 문이 열리면 그 층의 화면이 나타나는 "자리"예요. 건물 밖으로 나갔다 들어오지 않고 화면만 바꿔요.', '`<RouterLink to="...">`로 링크를 만들면 Vue Router가 페이지를 다시 불러오지 않고 URL을 바꾸고, `<RouterView />`가 그 경로에 매핑된 컴포넌트를 렌더링한다. 코드에서는 `useRouter().push()`로 이동한다.', '라우팅을 Vue 컴포넌트 시스템 위에 올려 URL과 화면을 선언적으로 잇는다. 링크 생성·인코딩을 RouterLink에 맡겨 일관성을 얻는 대신, 앱 전체가 라우터 플러그인 등록과 history 모드 선택에 의존하게 된다.',
 '## 핵심
- `createRouter({ history, routes })`로 라우터를 만들고, `routes`에 URL 경로(`path`)와 보여 줄 컴포넌트(`component`)를 짝지어 적는다.
- `app.use(router)`는 `mount()`보다 먼저 호출한다. 이때 RouterLink·RouterView가 전역 등록되고 `$router`·`$route`가 생긴다.
- `<RouterLink to="/about">`는 a 태그와 달리 페이지를 다시 불러오지 않고 URL을 바꾸며, URL 만들기와 인코딩도 맡는다.
- `<RouterView />`가 현재 경로에 해당하는 컴포넌트를 그린다. 어디에 두어도 되지만 앱 어딘가에는 꼭 있어야 한다.
- 코드에서 이동할 때는 `useRouter()`로 얻은 라우터의 `push()`를 쓰고, 현재 경로 정보는 `useRoute()`로 읽는다.

## 주의
- RouterView를 빼먹으면 라우트를 정의해도 아무 화면도 그려지지 않는다.
- `createMemoryHistory()`는 브라우저 URL을 무시하므로 실제 앱에서는 보통 `createWebHistory()`나 `createWebHashHistory()`를 쓴다.
- 앱 안 이동은 `<a href>` 대신 RouterLink로 쓰는 편이 좋다. a 태그는 서버에서 페이지를 다시 불러온다.',
 '큰 건물의 엘리베이터를 떠올려 보세요. 버튼(RouterLink)을 누르면 건물 밖으로 나갔다 다시 들어오지 않고 원하는 층(화면)으로 바로 가요. 문이 열리는 자리(RouterView)에 그 층의 모습이 보여요. 보통 웹 링크인 a 태그는 페이지 전체를 서버에서 다시 받아 오지만, RouterLink는 주소만 바꾸고 필요한 화면만 갈아 끼워요.

## 용어
- **라우터(router)**: 주소(URL)에 따라 어떤 화면을 보여 줄지 정하는 안내원이에요.
- **라우트(route)**: "이 주소면 이 화면"이라는 규칙 한 줄이에요.
- **RouterLink**: 화면을 옮기는 링크를 만드는 Vue Router 컴포넌트예요.
- **RouterView**: 지금 주소에 맞는 화면이 그려지는 자리예요.
- **SPA**: 페이지를 새로 불러오지 않고 한 페이지 안에서 화면을 바꾸는 웹앱이에요.

## 언제 보게 되나
AI가 만든 Vue 프로젝트의 `App.vue`에서 메뉴 링크와 `<RouterView />`를 보게 돼요. 로그인 버튼을 누른 뒤 다른 화면으로 보내는 코드에서는 `router.push()`를 만나요.', '## 핵심
- 라우터는 `createRouter({ history, routes })`로 만든다. `routes`의 각 항목은 `path`와 `component`를 가지며, 그 컴포넌트가 RouterView에 그려진다.
- RouterLink·RouterView는 전역 등록되므로 따로 import하지 않아도 되지만, 원하면 `import { RouterLink } from ''vue-router''`로 지역 등록할 수 있다.
- 템플릿에서는 `$route.fullPath`로 현재 경로를, `$router`로 라우터를 쓴다. `<script setup>`에서는 `this`가 없으므로 `useRoute()`·`useRouter()`를 쓴다.
- `to`에는 경로 문자열 외에 `{ name: ''about'' }`처럼 라우트 이름을 담은 객체를 줄 수도 있다. 이름으로 링크를 만들면 경로 문자열을 여러 곳에 흩어 쓰지 않아도 된다.

## 순서
1. `createRouter()`로 라우터 인스턴스를 만든다.
2. `createApp(App).use(router)`로 플러그인을 등록한다. 이때 RouterLink·RouterView 전역 등록, `$router`·`$route` 추가, 컴포저블 사용 준비, 첫 경로 해석이 일어난다.
3. `mount(''#app'')`으로 앱을 띄운다.

문서는 대부분의 Vue 플러그인처럼 `use()`를 `mount()`보다 먼저 호출해야 한다고 적는다. 2단계의 전역 등록과 첫 경로 해석이 앱을 띄우기 전에 끝나 있도록 이 순서를 지키기를 권한다.

## 주의
- 템플릿에서 `$router`(라우터)와 `$route`(현재 경로)는 r 한 글자 차이라 헷갈리기 쉽다.
- in-DOM 템플릿에서는 kebab-case만 쓰고 셀프 클로징이 안 되므로 `<router-view></router-view>`로 쓴다.', '## 설계 의도
Vue Router는 Vue의 컴포넌트 시스템 위에 만들어져서, 라우트 설정은 "URL 경로 → 컴포넌트" 표로 끝나고 화면 전환은 RouterView 한 곳에 모인다. RouterLink가 URL 생성과 인코딩을 맡기 때문에 링크를 문자열로 직접 조립하는 코드를 줄일 수 있다.

## 다른 선택지와 기준
- history 모드는 `createWebHistory()`, `createWebHashHistory()`, `createMemoryHistory()` 중에서 고른다. 메모리 history는 브라우저 URL을 무시하고 자체 URL을 쓰므로 Playground 같은 환경에 맞고, 실제 앱에는 보통 앞의 둘을 쓴다.
- 라우터 접근은 ES 모듈에서 내보낸 인스턴스를 직접 import하는 방법과, 컴포넌트 안에서 `useRouter()`·`this.$router`로 얻는 방법이 있다. 컴포넌트 밖 모듈에서는 직접 import가 맞는 경우도 있다.
- 번들러와 SFC 없이 전역 빌드로도 쓸 수 있으며, 그때는 `VueRouter` 전역 객체에서 `createRouter`를 꺼낸다.

## 위험
RouterView가 어디에도 없으면 라우터는 아무것도 렌더링하지 않는다. 레이아웃을 쪼개며 RouterView를 옮길 때 빠뜨리지 않았는지 확인하는 편이 좋다.',
 '// router/index.js
import { createRouter, createWebHistory } from ''vue-router''
import HomeView from ''../views/HomeView.vue''
import AboutView from ''../views/AboutView.vue''

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: ''/'', name: ''home'', component: HomeView },
    { path: ''/about'', name: ''about'', component: AboutView },
  ],
})

// main.js: use()를 mount()보다 먼저
// createApp(App).use(router).mount(''#app'')

<!-- App.vue -->
<script setup>
import { useRouter } from ''vue-router''

const router = useRouter()

function goAbout() {
  router.push(''/about'')
}
</script>

<template>
  <nav>
    <RouterLink to="/">홈</RouterLink>
    <RouterLink :to="{ name: ''about'' }">소개</RouterLink>
    <button type="button" @click="goAbout">소개로 이동</button>
  </nav>
  <p>현재 경로: {{ $route.fullPath }}</p>
  <main>
    <RouterView />
  </main>
</template>',
 'PUBLISHED', 'SEED', 'https://router.vuejs.org/guide/'),

-- data/seed/concepts/vue/slots.md
('슬롯 (slot)', 'vue', 'JUNIOR',
 '슬롯은 부모가 자식 컴포넌트 안의 정해진 자리에 원하는 템플릿을 끼워 넣게 하는 기능이다. 모달, 카드, 레이아웃처럼 틀은 같고 내용만 다른 컴포넌트를 만들 때 쓴다.',
 '슬롯은 컴포넌트 안에 뚫어 둔 "빈 액자"예요. 액자 틀은 자식 컴포넌트가 만들고, 그 안에 넣을 그림은 부모가 골라 끼워요.', '자식 템플릿의 `<slot>` 아웃렛 자리에 부모가 넘긴 템플릿 조각이 렌더링된다. `name` 속성과 `v-slot`(축약 `#`)으로 여러 자리를 구분하고, 슬롯 props로 자식 데이터를 부모에 넘긴다.', '슬롯은 템플릿을 함수 인자처럼 넘겨 틀과 내용을 나누는 설계다. 스코프드 슬롯은 로직과 시각 출력을 함께 조합하게 해 주지만, 로직만 재사용할 때는 컴포넌트 중첩 비용이 붙는다.',
 '## 핵심
- 기본 슬롯: 자식의 `<slot />` 자리에 부모가 태그 사이에 넣은 내용이 들어간다. `<slot>기본 내용</slot>`으로 대체 내용을 둘 수 있다.
- 이름 있는 슬롯: 자식 `<slot name="footer" />`, 부모 `<template #footer>...</template>`.
- 범위 슬롯: 자식이 `<slot :item="item" />`처럼 데이터를 올려 주면, 부모가 `<template #default="{ item }">`로 받아 그리는 방식을 정한다. 목록 컴포넌트에서 항목 모양을 부모가 정할 때 쓴다.

## 주의
- props로 충분한 단순 텍스트까지 슬롯으로 받으면 사용법이 복잡해진다.
- 슬롯 내용은 부모의 범위에서 컴파일된다. 슬롯 안에서는 부모의 변수만 쓸 수 있고, 자식 데이터는 범위 슬롯으로 받아야 한다.',
 '액자 가게를 떠올려 보세요. 가게(자식 컴포넌트)는 멋진 액자 틀을 만들어 두고, 손님(부모 컴포넌트)은 그 안에 넣을 사진을 가져와요. 같은 틀에 가족사진도, 풍경 사진도 넣을 수 있죠. 슬롯이 바로 이 액자 안쪽 자리예요. 예를 들어 화려한 버튼 컴포넌트는 버튼 모양과 스타일만 맡고, 버튼 안 글자나 아이콘은 쓰는 쪽이 정해요.

손님이 사진을 안 가져오면 가게에서 기본 그림을 넣어 둘 수도 있어요. 이것을 폴백(기본) 콘텐츠라고 해요.

## 용어
- 슬롯 아웃렛: 자식 템플릿의 `<slot>` 태그. 내용이 들어갈 자리
- 슬롯 콘텐츠: 부모가 컴포넌트 태그 사이에 넣은 내용
- 명명된 슬롯: 이름을 붙여 자리를 여러 개 만든 슬롯 (header, footer 등)

## 언제 보게 되나
AI가 만든 모달, 카드, 레이아웃 컴포넌트에서 `<slot />`과 부모 쪽 `<template #header>`를 볼 수 있어요. 틀은 같고 내용만 바뀌는 화면이면 슬롯일 가능성이 높아요.', '## 핵심
- 이름 없는 `<slot>`은 암묵적으로 `default`다. `<slot name="header">`로 이름을 붙이고, 부모는 `<template v-slot:header>`나 `<template #header>`로 채운다.
- `<slot>` 태그 사이에 쓴 내용은 폴백이며, 부모가 아무것도 주지 않을 때만 렌더링된다.
- 기본·명명 슬롯을 함께 받으면 `<template>`이 아닌 최상위 노드는 기본 슬롯 콘텐츠가 된다.
- `$slots`와 `v-if`를 조합해 콘텐츠가 전달됐을 때만 감싸는 요소를 그린다.

## 순서
1. 부모 템플릿에서 슬롯 콘텐츠가 정의되므로 부모 스코프의 데이터로 평가된다.
2. 자식은 `<slot text="hello" :count="1" />`처럼 아웃렛에 속성을 넘기며 렌더링한다.
3. 부모는 `v-slot="{ text, count }"`로 그 슬롯 props를 받아 표현식에 쓴다.

이 순서 때문에 슬롯 콘텐츠는 기본적으로 자식 데이터를 볼 수 없다. 자식 값이 필요하면 2번처럼 자식이 직접 넘겨야 한다.

## 주의
- 명명된 슬롯과 기본 스코프드 슬롯을 섞을 때 컴포넌트 태그에 직접 `v-slot`을 쓰면 컴파일 오류가 난다. 기본 슬롯도 `<template #default="...">`로 명시한다.
- 슬롯의 `name`은 예약어라 슬롯 props에 들어가지 않는다.
- 자식의 `<style scoped>`는 슬롯 콘텐츠에 적용되지 않는다. 부모에서 스타일을 주거나 자식에서 `:deep()`을 쓴다.', '## 설계 의도
슬롯은 함수에 인자를 넘기듯 템플릿 조각을 넘기는 구조다. 자식은 바깥 틀과 스타일을, 부모는 안쪽 내용을 책임진다. 표현식이 정의된 스코프만 보게 한 것은 자바스크립트 렉시컬 스코프와 맞추기 위해서이고, 그래서 자식 데이터는 슬롯 props라는 명시적 통로로만 건넨다. 스코프드 슬롯은 실제로 자식이 props를 인자로 호출하는 슬롯 함수에 가깝게 컴파일된다.

## 다른 선택지와 기준
- 스코프드 슬롯: 목록 컴포넌트가 데이터 로딩·페이지네이션 로직과 시각 출력을 함께 캡슐화하고, 각 항목의 모양만 부모에게 맡길 때 맞다.
- 렌더리스 컴포넌트: 로직만 담고 출력은 전부 슬롯에 위임한다. 문서는 이 경우 대부분을 컴포지션 API(컴포저블)로 더 효율적으로 만들 수 있고 불필요한 컴포넌트 중첩 비용도 피할 수 있다고 본다.
- 단순한 값 전달이라면 props로 충분하다.

## 위험
- 기본 슬롯 props가 다른 명명된 슬롯에서도 보일 것이라 착각하기 쉽다. 기본 슬롯을 명시적 `<template>`으로 쓰면 스코프 경계가 드러난다.
- 동적 슬롯 이름 `#[dynamicSlotName]`은 동적 디렉티브 인자의 문법 제약을 그대로 따른다.',
 '<!-- BaseCard.vue -->
<template>
  <section class="card">
    <header><slot name="header">제목 없음</slot></header>
    <slot />
    <footer v-if="$slots.footer"><slot name="footer" /></footer>
  </section>
</template>

<!-- DataList.vue: 범위 슬롯 -->
<template>
  <ul>
    <li v-for="item in items" :key="item.id"><slot :item="item" /></li>
  </ul>
</template>

<!-- 부모 -->
<BaseCard>
  <template #header>트랜잭션 전파</template>
  <p>REQUIRED와 REQUIRES_NEW의 차이</p>
  <template #footer><button>찜</button></template>
</BaseCard>

<DataList :items="concepts">
  <template #default="{ item }">{{ item.name }} · {{ item.difficulty }}</template>
</DataList>',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/guide/components/slots'),

-- data/seed/concepts/vue/store-to-refs.md
('storeToRefs', 'vue', 'JUNIOR',
 'Pinia 스토어를 구조 분해하면 반응성이 끊긴다. storeToRefs로 state와 getter를 ref로 꺼내면 반응성을 유지한 채 구조 분해할 수 있다.',
 'storeToRefs는 Pinia 스토어에서 값을 꺼내면서도 반응성을 지켜 주는 도구예요. 스토어를 그냥 구조 분해하면 반응성이 끊겨 처음 값에 멈춰 버려요.', '`storeToRefs(store)`는 스토어의 반응형 속성(state·getter)마다 ref를 만들어 돌려준다. 그래서 `const { name } = storeToRefs(store)`로 구조 분해해도 반응성이 유지된다. action은 스토어에서 바로 꺼낸다.', '스토어를 `reactive`로 감싸 getter에 `.value`를 쓰지 않게 한 대신, setup의 props처럼 구조 분해할 수 없게 되었다. `storeToRefs()`는 그 대가를 반응형 속성만 ref로 바꿔 메우고, action·비반응형 속성은 일부러 건너뛴다.',
 '## 핵심
- `const { user } = useAuthStore()`는 그 순간의 값만 복사한다. 이후 변경이 화면에 반영되지 않는다.
- `const { user } = storeToRefs(store)`는 ref를 돌려주므로 반응성이 유지된다.
- action(함수)은 `storeToRefs`로 꺼내지 않고 스토어에서 직접 구조 분해한다.

## 주의
- 스토어를 그대로 구조 분해한 값은 처음 값에 고정되어, 이후 action을 불러 스토어가 바뀌어도 따라 바뀌지 않는다.',
 'Pinia 스토어에서 `const { name } = store`처럼 값을 꺼내면 반응성이 끊겨요. 나중에 스토어 값이 바뀌어도 꺼낸 `name`은 처음 값 그대로예요. 전광판을 사진으로 찍어 두면 골이 들어가도 사진 속 점수는 그대로인 것과 비슷하다고 생각하면 쉬워요.

`storeToRefs(store)`로 꺼내면 반응성이 유지돼서, 스토어 값이 바뀔 때 꺼낸 값도 함께 바뀌어요. 값을 바꾸는 메서드인 action은 `storeToRefs` 없이 스토어에서 바로 꺼내도 돼요.

## 용어
- 구조 분해: `const { name, doubleCount } = store`처럼 스토어에서 여러 속성을 한 번에 꺼내는 것이에요. 스토어에 그대로 쓰면 반응성이 끊겨요.
- ref: `storeToRefs`가 스토어의 반응형 속성마다 만들어 주는 값이에요. 반응성을 유지한 채 꺼낼 수 있게 해 줘요.
- action: 스토어의 메서드예요. 스토어에 바인딩되어 있어서 바로 구조 분해해도 돼요.

## 언제 보게 되나
컴포넌트에서 스토어 값이 화면에 반영되지 않으면, 스토어를 `storeToRefs` 없이 구조 분해했는지부터 확인해 보세요.', '## 핵심
- `useXxxStore()`가 돌려주는 스토어는 `reactive`로 감싼 객체다. setup의 props처럼 바로 구조 분해하면 반응성이 끊긴다.
- `storeToRefs(store)`는 모든 반응형 속성에 대해 ref를 만든다. 플러그인이 추가한 속성도 포함된다.
- action과 비반응형 속성(ref도 reactive도 아닌 값)은 건너뛴다.
- action은 스토어에 바인딩되어 있으므로 `const { increment } = store`처럼 스토어에서 직접 구조 분해해도 된다.

## 순서
1. `const store = useCounterStore()`로 스토어를 먼저 얻는다. 스토어는 컴포넌트 `<script setup>` 안에서 `use...Store()`를 호출해야 만들어진다.
2. `const { name, doubleCount } = storeToRefs(store)`로 state·getter를 ref로 꺼낸다.
3. `const { increment } = store`로 action을 꺼낸다.

state와 action을 따로 꺼내는 이유는 `storeToRefs()`가 action을 반환하지 않기 때문이다.

## 주의
- `const { name, doubleCount } = store`로 꺼내면 `name`은 처음 값, `doubleCount`는 처음 계산값에 고정된다. 이후 `store.increment()`를 불러도 바뀌지 않는다.', '## 설계 의도
Pinia는 스토어를 `reactive` 객체로 감싸 getter에도 `.value`를 붙이지 않게 했다. 그 대가로 Vue의 `reactive()`가 가진 구조 분해 한계를 그대로 물려받았다. `storeToRefs()`는 반응형 속성만 골라 ref로 감싸, 편한 접근과 구조 분해를 함께 쓰게 해 주는 보정 장치다. action을 일부러 빼는 것은 action이 이미 스토어에 바인딩된 함수라 ref로 만들 이유가 없기 때문이다.

## 다른 선택지와 기준
- 구조 분해하지 않고 `store.doubleCount`처럼 스토어에서 직접 읽는다. 쓰는 속성이 몇 개뿐이라면 이쪽이 읽기 쉬운 편이다.
- `computed(() => store.doubleCount)`처럼 computed로 감싸 꺼내도 반응형이 유지된다.
- 문서는 `storeToRefs()`가 스토어에서 state만 쓰고 action은 부르지 않을 때 유용하다고 설명한다.

## 위험
- 구조 분해로 반응성이 끊겨도 오류가 나지 않아 조용히 화면이 멈춘다.
- setup 스토어에서 반환하지 않은 값이나 ref·reactive가 아닌 값은 `storeToRefs()` 결과에 나오지 않는다.',
 '<script setup>
import { storeToRefs } from "pinia";
import { useAuthStore } from "@/stores/auth";

const store = useAuthStore();
const { user, isLoggedIn } = storeToRefs(store); // 반응성 유지
const { logout } = store;                         // 액션은 그대로
</script>

<template>
  <span v-if="isLoggedIn">{{ user.nickname }}</span>
  <button v-if="isLoggedIn" @click="logout">로그아웃</button>
</template>',
 'PUBLISHED', 'SEED', 'https://pinia.vuejs.org/core-concepts/#Destructuring-from-a-Store'),

-- data/seed/concepts/vue/template-ref.md
('템플릿 ref (useTemplateRef)', 'vue', 'JUNIOR',
 '템플릿 ref는 렌더링된 DOM 요소나 자식 컴포넌트 인스턴스에 직접 접근하는 방법이다. 포커스 주기, 스크롤, 차트 라이브러리 연결처럼 DOM을 직접 다뤄야 할 때 쓴다.',
 '템플릿 ref는 화면에 그려진 특정 요소에 붙이는 "이름표"예요. 이름표를 붙여 두면 스크립트에서 그 요소를 직접 찾아 포커스를 주거나 다른 라이브러리에 넘길 수 있어요.', '템플릿 요소에 `ref="my-input"`을 달고 `useTemplateRef(''my-input'')`(3.5+)으로 참조를 얻는다. 값은 마운트 뒤에 채워지므로 `onMounted` 이후에 `.value`로 DOM 요소나 자식 인스턴스를 쓴다.', '선언적 렌더링이 가린 DOM에 직접 닿는 탈출구다. 자식 컴포넌트 ref는 강한 결합을 만들기 쉬워, `<script setup>` 자식은 기본 비공개로 두고 `defineExpose`로 연 것만 보이게 했다.',
 '## 핵심
- 템플릿에 `ref="이름"`을 붙이고, 스크립트에서 `useTemplateRef("이름")`(Vue 3.5+)으로 가져온다.
- DOM은 마운트 뒤에 생기므로 `onMounted` 이후에 `.value`를 쓴다.
- 자식 컴포넌트는 `<script setup>`이 기본으로 닫혀 있어, 자식이 `defineExpose`로 공개한 것만 접근할 수 있다.

## 최신 문법
3.5 이전에는 `const input = ref(null)`처럼 템플릿의 ref 이름과 **같은 이름의 변수**를 선언하는 방식이었다. 지금도 동작하지만 이름이 우연히 같아서 연결되는 구조라 헷갈리기 쉽다.

## 주의
- 상태로 해결할 수 있는 일(보이기·숨기기, 값 바꾸기)을 DOM 직접 조작으로 하지 않는다. 반응성과 어긋난다.
- `v-if`로 사라진 요소의 ref는 `null`이다.',
 '교실에서 선생님이 "철수야" 하고 이름을 부르면 그 학생을 바로 찾을 수 있죠. Vue는 보통 화면을 알아서 그려 주기 때문에 우리가 요소를 하나하나 찾을 일이 적어요. 그래도 가끔은 특정 요소를 직접 불러야 할 때가 있어요. 화면이 열리자마자 검색창에 커서를 깜빡이게 하거나, 차트 같은 외부 라이브러리에 그릴 자리를 알려 줄 때예요. 이때 요소에 `ref`라는 이름표를 붙이고 스크립트에서 그 이름으로 불러요.

단, 학생이 교실에 들어오기 전에는 이름을 불러도 대답이 없겠죠. 요소도 화면에 붙은 뒤에야 찾을 수 있어요.

## 용어
- DOM 요소: 화면에 실제로 그려진 `<input>`, `<div>` 같은 태그
- 마운트: 컴포넌트가 화면에 붙은 상태
- 참조: 그 요소를 가리키는 값

## 언제 보게 되나
AI가 만든 코드에서 `input.value.focus()`, 스크롤 이동, 차트 초기화 코드 옆에 `ref="..."`가 있다면 템플릿 ref예요.', '## 핵심
- `useTemplateRef()`의 첫 인자는 템플릿의 `ref` 값과 같아야 한다. TypeScript에서는 IDE와 `vue-tsc`가 어떤 요소인지 보고 타입을 추론한다.
- 3.5 이전에는 템플릿 `ref` 값과 같은 이름의 `ref(null)` 변수를 선언했다. 옵션 API에서는 `this.$refs.input`으로 읽는다.
- 자식 컴포넌트에 달면 참조는 그 컴포넌트 인스턴스다.
- `v-for` 안에서는 ref 값이 요소 배열이 되고 마운트 뒤에 채워진다.

## 순서
1. 첫 렌더가 일어나는 동안에는 요소가 아직 없어 ref가 `null`(`$refs`는 `undefined`)이다.
2. 마운트가 끝나면 ref에 요소가 들어간다. 그래서 `onMounted` 안에서 `input.value.focus()`를 부른다.
3. `v-if` 등으로 요소가 언마운트되면 다시 `null`이 된다.

이 때문에 `watchEffect`로 ref를 감시한다면 `if (input.value)`로 `null`인 경우를 꼭 처리한다.

## 주의
- 템플릿 표현식에서 ref를 바로 읽으면 첫 렌더에서 비어 있다.
- `v-for` ref 배열은 원본 배열과 같은 순서를 보장하지 않는다. 인덱스로 짝짓지 않는다.
- 자식이 `defineExpose`를 쓴다면 `await` 전에 호출해야 노출된다.', '## 설계 의도
Vue의 선언적 렌더링은 대부분의 DOM 조작을 감추지만, 포커스나 서드파티 라이브러리 초기화처럼 직접 접근이 필요한 경우를 위해 `ref`라는 특별한 속성을 남겼다. 3.5의 `useTemplateRef()`는 변수 이름과 템플릿 문자열이 우연히 같아야 연결되던 방식을 명시적인 인자로 바꿨다.

## 컴포넌트 ref의 결합 문제
옵션 API 자식이나 `<script setup>`이 아닌 자식을 참조하면 부모는 자식의 `this`와 같은 인스턴스를 얻어 모든 속성·메서드에 접근한다. 이것은 구현 세부에 강하게 결합된 코드를 만들기 쉽다. 그래서 문서는 컴포넌트 ref를 꼭 필요할 때만 쓰고, 대부분은 props와 emit 인터페이스로 상호작용하라고 권한다. `<script setup>` 자식은 기본 비공개이고, `defineExpose({ a, b })`로 공개한 것만 보인다. 옵션 API에서는 `expose` 옵션으로 같은 제한을 건다.

## 다른 선택지
함수 ref(`:ref="(el) => { ... }"`)는 컴포넌트가 업데이트될 때마다 호출되어 참조를 어디에 저장할지 직접 정한다. 언마운트 시 인자로 `null`을 받으므로 정리 코드를 함께 둘 수 있다. 동적으로 많은 요소를 다루거나 저장 위치를 직접 정해야 할 때 맞다.',
 '<script setup>
import { useTemplateRef, onMounted } from "vue";

const searchInput = useTemplateRef("search");

onMounted(() => {
  searchInput.value.focus();   // 화면이 열리면 검색창에 포커스
});
</script>

<template>
  <input ref="search" type="search" placeholder="개념 검색" />
</template>',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/guide/essentials/template-refs'),

-- data/seed/concepts/vue/v-html-sanitize.md
('v-html과 XSS (HTML 정화)', 'vue', 'JUNIOR',
 'Vue는 `{{ }}`와 속성 바인딩 값을 자동으로 이스케이프하지만, `v-html`은 문자열을 HTML 그대로 넣는다. 사용자 입력을 v-html에 넣으면 스크립트가 실행될 수 있으므로 정화한 문자열만 넣는다.',
 'Vue는 화면에 글자를 넣을 때 위험한 태그를 "그냥 글자"로 바꿔 줘요. 그런데 v-html은 이 보호막을 끄고 HTML을 그대로 넣기 때문에, 남이 쓴 글은 깨끗이 걸러서 넣어야 해요.', '텍스트 보간과 속성 바인딩은 자동 이스케이프되지만 `v-html`·`innerHTML`은 문자열을 HTML로 렌더링한다. 사용자 제공 HTML은 정화 라이브러리로 거른 뒤 `computed`로 만든 안전한 문자열만 바인딩한다.', 'Vue는 기본 출력을 이스케이프해 실수로 인한 삽입을 막고, HTML 렌더링은 v-html로 명시하게 해 책임을 개발자에게 넘겼다. 정화는 위험을 줄이는 수단이다. 별개로 문서는 샌드박스 iframe 밖의 사용자 HTML을 100% 안전하다고 보지 않는다.',
 '## 핵심
- `{{ userText }}`는 자동 이스케이프되어 `<script>`가 글자로 보인다. 브라우저의 `textContent` 같은 네이티브 API로 처리된다.
- `:title="value"` 같은 동적 속성 바인딩도 `setAttribute` 같은 네이티브 API로 이스케이프된다.
- `v-html`(렌더 함수의 `innerHTML`)은 이스케이프 없이 HTML을 그대로 렌더링한다. HTML이 안전하다고 확신할 때만 쓰는 기능이다.
- 사용자 입력을 그대로 v-html에 넣는 대신, 정화 라이브러리를 거친 문자열만 넣기를 권한다. 글자만 보여 주면 되는 곳은 `{{ }}`를 쓴다.

## 주의
- Markdown을 HTML로 바꾼 결과도 사용자 입력이다. 변환한 뒤 정화하고 나서 v-html에 넣는다.
- 사용자 입력을 컴포넌트 템플릿 문자열에 이어 붙이는 대신, 데이터로 넘겨 `{{ }}`로 출력한다. 신뢰할 수 없는 템플릿은 임의의 JavaScript 실행을 허용하는 것과 같다.
- 사용자 URL을 `:href`에 넣을 때는 `javascript:` 실행을 막도록 정화된 URL만 넣고, 그 정화는 백엔드에서 저장 전에 하는 편이 좋다.',
 '편지를 대신 읽어 주는 비서를 떠올려 보세요. 보통 비서는 편지에 "금고를 열어라"라고 적혀 있어도 그 문장을 소리 내어 읽기만 해요. Vue의 `{{ }}`가 이렇게 동작해서, 사용자 글에 위험한 코드가 있어도 글자로만 보여요. 그런데 `v-html`은 비서에게 "편지에 적힌 대로 해"라고 시키는 것과 같아요. 그래서 남이 쓴 글을 v-html에 넣을 때는 위험한 부분을 먼저 걸러 낸 깨끗한 글만 넣어요. 걸러도 100% 안전하다는 보장은 없어서 조심해야 해요.

## 용어
- **이스케이프**: `<`를 `&lt;`처럼 바꿔서 태그가 아니라 글자로 보이게 하는 일이에요.
- **v-html**: 문자열을 HTML로 해석해 화면에 넣는 Vue 속성(템플릿 태그에 붙이는 특별한 표시)이에요.
- **Markdown**: 글에 `#`·`*` 같은 기호로 제목·굵게를 적는 서식이에요.
- **XSS(교차 사이트 스크립팅)**: 공격자가 넣은 스크립트가 다른 사용자의 브라우저에서 실행되는 공격이에요.
- **정화(sanitize)**: HTML에서 스크립트처럼 위험한 부분을 지우고 안전한 태그만 남기는 일이에요.

## 언제 보게 되나
게시글이나 메모를 Markdown으로 받아 HTML로 바꿔 보여 주는 화면에서 AI가 `v-html`을 쓰는 코드를 보게 돼요. 그때 정화 단계가 있는지 꼭 확인하세요.', '## 핵심
- 자동 이스케이프: `<h1>{{ s }}</h1>`에 `''<script>alert("hi")</script>''`가 들어오면 `&lt;script&gt;...`로 바뀌어 스크립트가 실행되지 않는다. `:title="s"`에 `''" onclick="..."''`를 넣어 속성을 닫고 HTML을 끼워 넣는 시도도 이스케이프로 막힌다.
- 명시적 HTML 렌더링: 템플릿의 `v-html`, 렌더 함수의 `h(''div'', { innerHTML })`, JSX의 `innerHTML`은 이스케이프하지 않는다.
- 사용자 HTML을 보여 줘야 한다면 원본 문자열 대신 정화 라이브러리(예: DOMPurify)를 거친 문자열을 `computed`로 만들어 v-html에 바인딩하기를 권한다 (정화 라이브러리 사용은 MDN XSS 문서가 권한다). Markdown 변환은 `marked` 같은 라이브러리로 한다(예제).

## 순서
1. 사용자 입력(Markdown 등)을 받는다.
2. 필요하면 HTML로 변환한다.
3. 변환된 HTML을 정화한다.
4. 정화된 문자열만 v-html에 넣는다.

실제로 렌더링되는 것은 변환 결과이므로, 정화는 변환 뒤 v-html 바로 앞에 두는 편이 좋다. 변환 전에만 거르면 변환이 만든 HTML은 검사를 받지 않는다.

## 주의
- `:style`에 사용자 값을 통째로 넣는 대신 `{ color: userColor }`처럼 객체 문법으로 안전한 속성만 열어 준다. 투명 박스를 덮어 클릭재킹을 할 수 있기 때문이다.
- `onclick`·`onfocus` 같은 이벤트 속성에 사용자 JavaScript 문자열을 바인딩하지 않는다.', '## 설계 의도
Vue는 템플릿과 렌더 함수의 출력을 기본으로 이스케이프하고, 이스케이프를 브라우저 네이티브 API(`textContent`·`setAttribute`)에 맡긴다. 그래서 브라우저 자체가 취약하지 않은 한 기본 출력은 안전하다. 반대로 v-html은 "이 HTML은 안전하다"는 판단을 개발자에게 넘기는 출구다.

## 다른 선택지와 기준
- 사용자 HTML·CSS·JavaScript 실행이 기능의 핵심이라면(CodePen 같은 서비스) 샌드박스된 iframe 안에서만 허용하는 방식이 있다. 문서는 그 기능의 중요성과 최악의 시나리오를 팀이 저울질하라고 권한다.
- 그 HTML을 쓴 사용자에게만 보이는 화면이면 문서는 안전하다고 볼 수 있는 경우로 든다. 다른 사용자에게 보이면 샌드박스된 iframe 안이 아닌 한 문서는 100% 안전하다고 보지 않는다.

## 위험
- 서버가 렌더링한, 사용자 콘텐츠가 섞인 HTML 위에 Vue를 마운트하면 일반 HTML로는 안전해도 Vue 템플릿으로는 안전하지 않은 내용이 실행될 수 있다. 그런 노드에는 Vue를 마운트하지 않는 것이 모범 사례다.
- DOM에 렌더링되는 내용에 영향을 주는 3rd-party 컴포넌트·의존성도 소스에서 위험한 패턴을 검토하라고 문서는 권한다.',
 '<!-- 사용자가 쓴 Markdown 메모를 보여 주는 컴포넌트 -->
<script setup>
import { computed } from ''vue''
import { marked } from ''marked''
import DOMPurify from ''dompurify''

const props = defineProps({
  source: { type: String, required: true },
})

// 위험: <div v-html="marked.parse(source)"> 처럼 변환 결과를 그대로 넣지 않는다
// 안전: 변환 → 정화 → 정화된 문자열만 v-html에 넣는다
const safeHtml = computed(() => DOMPurify.sanitize(marked.parse(props.source)))
</script>

<template>
  <!-- 글자만 보여 주면 되는 제목은 자동 이스케이프되는 보간으로 -->
  <h2>{{ props.source.split(''\\n'')[0] }}</h2>
  <article v-html="safeHtml"></article>
</template>',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/guide/best-practices/security'),

-- data/seed/concepts/vue/v-if-v-for-key.md
('v-if·v-for와 key', 'vue', 'BEGINNER',
 'v-if는 조건에 따라 요소를 만들거나 없애고, v-for는 배열을 반복해 요소를 그린다. v-for에는 항목을 구분하는 고유한 :key를 붙여야 Vue가 바뀐 부분만 정확히 갱신한다.',
 'v-for는 목록을 한 줄씩 찍어 내는 "도장"이고, key는 줄마다 붙이는 "이름표"예요. 이름표가 있어야 목록 순서가 바뀌어도 Vue가 누가 누구인지 헷갈리지 않아요.', '`v-for="item in items"`로 배열·객체·정수를 반복 렌더링하고, `:key="item.id"`로 각 노드의 정체성을 알려 준다. 같은 요소에 `v-if`를 함께 두면 `v-if`가 먼저 평가된다.', 'key 없는 기본 "제자리 패치"는 DOM을 옮기지 않아 효율적이지만, 자식 상태나 입력 값에 기대는 목록에서는 상태가 엇갈린다. key는 그 효율 일부를 정체성 추적과 맞바꾸는 장치다.',
 '## 핵심
- `v-if` / `v-else-if` / `v-else`: 조건이 거짓이면 DOM에서 제거된다.
- `v-show`: CSS `display`만 바꾼다. 자주 토글하는 요소에 유리하다.
- `v-for="item in items" :key="item.id"`: key는 DB id처럼 바뀌지 않는 고유 값을 쓴다.

## 주의
- **배열 인덱스를 key로 쓰지 않는다.** 항목을 추가·삭제·정렬하면 인덱스가 바뀌어 입력 값이나 상태가 엉뚱한 항목에 붙는다.
- **같은 요소에 v-if와 v-for를 함께 쓰지 않는다.** Vue 3에서는 v-if가 먼저 평가되어 반복 변수를 쓸 수 없다(Vue 2와 반대). 걸러진 목록은 computed로 만들거나 `<template v-for>`로 감싼다.
- 목록이 비었을 때의 화면(빈 상태)을 `v-if`로 따로 보여 준다.',
 '출석부를 떠올려 보세요. 학생들이 자리를 바꿔 앉았는데 선생님이 "첫째 줄, 둘째 줄" 하고 자리 번호로만 기억한다면, 누가 숙제를 냈는지 엉뚱하게 기록할 수 있어요. 학생마다 이름표가 있으면 자리가 바뀌어도 정확히 찾아내죠.

Vue의 `v-for`는 배열을 돌며 같은 모양의 요소를 여러 개 그려 줘요. 이때 `:key`가 학생 이름표 역할을 해요. 항목마다 바뀌지 않는 고유한 값(보통 `id`)을 key로 붙이면, 목록 순서가 바뀌거나 항목이 빠져도 Vue가 각 줄을 제대로 알아봐요.

## 용어
- 디렉티브: `v-for`, `v-if`처럼 `v-`로 시작하는 Vue 전용 속성
- 별칭: `item in items`에서 지금 반복 중인 항목을 부르는 이름(`item`)
- key: 각 줄을 구분하는 고유한 값

## 언제 보게 되나
AI가 만든 목록 화면에는 거의 항상 `<li v-for="item in items" :key="item.id">`가 있어요. key가 빠졌거나 같은 줄에 `v-if`가 함께 붙어 있다면 고쳐야 할 신호예요.', '## 핵심
- 두 번째 별칭으로 인덱스를 받는다: `(item, index) in items`. 객체는 `(value, key, index)`, 정수 `n in 10`은 1부터 시작한다.
- 여러 요소를 묶어 반복하려면 `<template v-for>`를 쓰고, key는 `<template>`에 단다.
- key는 문자열·숫자 같은 원시 값이어야 한다. 객체를 key로 쓰지 않는다.
- 컴포넌트에 `v-for`를 쓰면 데이터가 자동으로 들어가지 않는다. `:item="item"`처럼 props로 넘긴다.

## 순서
1. 같은 노드에 `v-for`와 `v-if`가 있으면 `v-if`가 먼저 평가된다.
2. 그래서 `v-if="!todo.isComplete"`에서 `todo`는 아직 정의되지 않아 오류가 난다.
3. 목록을 거르려면 걸러진 배열을 돌려주는 computed로 바꾸고, 목록 전체를 숨기려면 `v-if`를 `ul` 같은 컨테이너로 옮긴다.

## 주의
- `push`·`splice`·`sort` 같은 변이 메서드는 감지된다. `filter`·`slice`처럼 새 배열을 돌려주는 메서드는 결과로 배열을 교체해야 한다.
- computed getter 안에서 `reverse()`·`sort()`를 부르면 원본이 바뀐다. `[...numbers].reverse()`처럼 복사본에 쓴다.
- 반복 내용이 단순하지 않다면 key를 빠뜨리지 않는다.', '## 설계 의도
key가 없을 때 Vue는 항목 순서가 바뀌어도 DOM 요소를 옮기지 않고, 각 자리에 그 인덱스의 내용을 다시 채우는 제자리 패치를 쓴다. 효율은 좋지만 출력이 자식 컴포넌트 상태나 폼 입력 같은 임시 DOM 상태에 기대면 상태가 다른 항목에 남는다. key를 주면 Vue가 노드 정체성을 추적해 기존 요소를 재사용하고 재정렬한다.

## 언제 key를 생략하나
문서는 가능하면 항상 key를 주라고 하되, 반복 내용이 컴포넌트나 상태를 가진 요소 없이 단순하거나 성능을 위해 기본 동작을 일부러 쓰는 경우를 예외로 둔다.

## 컴포넌트와 데이터 전달
`v-for`가 반복 항목을 컴포넌트에 자동 주입하지 않는 것은 의도다. 자동 주입하면 컴포넌트가 `v-for` 동작에 묶인다. props로 출처를 명시하면 다른 맥락에서도 재사용할 수 있다.

## 위험과 대안
- `v-if`와 `v-for`를 한 요소에 쓰면 암묵적 우선순위 때문에 읽기 어렵고 오류가 난다. `<template v-for>`로 감싸는 편이 더 명확하다.
- 배열을 새로 교체해도 Vue는 겹치는 객체의 DOM을 최대한 재사용하므로 전체가 다시 그려지지 않는다. 중첩 루프처럼 computed를 쓸 수 없으면 메서드로 거른다.',
 '<script setup>
import { computed } from "vue";
const props = defineProps({ concepts: Array });
const published = computed(() => props.concepts.filter((c) => c.status === "PUBLISHED"));
</script>

<template>
  <p v-if="published.length === 0">아직 공개된 카드가 없습니다.</p>
  <ul v-else>
    <li v-for="concept in published" :key="concept.id">
      {{ concept.name }}
      <span v-show="concept.wished">★</span>
    </li>
  </ul>
</template>',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/guide/essentials/list'),

-- data/seed/concepts/vue/v-model.md
('v-model과 defineModel', 'vue', 'BEGINNER',
 'v-model은 입력 값과 상태를 양방향으로 묶는다. Vue 3.4부터 자식 컴포넌트는 defineModel() 한 줄로 부모의 v-model을 받을 수 있다.',
 'v-model은 입력 칸과 변수를 "양쪽으로 이어 붙이는 끈"이에요. 칸에 글자를 쓰면 변수가 바뀌고, 변수를 바꾸면 칸에 보이는 값도 바뀌어요.', '`v-model`은 값 바인딩과 업데이트 이벤트를 합친 문법이다. 컴포넌트에서는 `modelValue` prop과 `update:modelValue` 이벤트로 확장되며, 3.4부터 자식은 `defineModel()`이 돌려주는 ref로 이를 처리한다.', '`defineModel()`은 prop + emit 보일러플레이트를 컴파일러 매크로로 감춘 설계다. 코드는 짧아지지만 내부가 단방향 prop과 이벤트라는 사실이 가려져, 기본값 때문에 부모와 자식이 어긋나는 함정이 생긴다.',
 '## 핵심
- 기본 요소: `<input v-model="keyword">`는 값 표시(`:value`)와 입력 이벤트(`@input`)를 한 번에 처리한다.
- 수식어: `v-model.trim`(앞뒤 공백 제거), `v-model.number`(숫자 변환), `v-model.lazy`(change 시점에 반영).
- 컴포넌트: 자식에서 `const model = defineModel()`을 선언하면, 부모의 `v-model` 값을 읽고 `model.value = ...`로 바꿀 수 있다.
- 여러 값을 묶으려면 이름을 붙인다: 부모 `v-model:title`, 자식 `defineModel("title")`.

## 최신 문법
3.4 이전에는 자식이 `modelValue` prop과 `update:modelValue` 이벤트를 직접 선언해야 했다. AI 코드에서 이 방식이 보이면 예전 문법이다(지금도 동작한다).

## 주의
- 같은 상태를 여러 컴포넌트가 v-model로 고치면 흐름을 추적하기 어렵다. 공유 상태는 스토어로 옮긴다.',
 '무전기 두 대를 떠올려 보세요. 한쪽에서 말하면 다른 쪽에서 들리고, 반대쪽에서 말해도 똑같이 전해지죠. `v-model`은 입력 칸과 변수 사이에 이런 무전기를 놓는 것과 같아요. 사용자가 입력 칸에 글자를 치면 변수가 바뀌고, 코드에서 변수를 바꾸면 입력 칸의 글자도 바뀌어요.

직접 만든 입력 컴포넌트에도 `v-model`을 쓸 수 있어요. 부모가 `<Child v-model="countModel" />`처럼 연결하면, 자식은 `defineModel()` 한 줄로 그 값을 받아 읽고 바꿀 수 있어요.

## 용어
- 양방향 바인딩: 값이 화면에서 변수로, 변수에서 화면으로 두 방향 모두 흐르는 것
- 매크로: 컴파일할 때 더 긴 코드로 바뀌는 특별한 함수 (`defineModel` 등)
- 수식어: `v-model.trim`처럼 점 뒤에 붙여 동작을 조금 바꾸는 표시

## 언제 보게 되나
로그인·검색·글쓰기 폼처럼 입력이 있는 화면에서 거의 항상 봐요. AI가 만든 입력 컴포넌트 안에 `const model = defineModel()`이 있다면 부모의 `v-model`을 받는 컴포넌트예요.', '## 핵심
- 네이티브 `<input v-model="searchText">`는 `:value="searchText"`와 `@input="searchText = $event.target.value"`로 확장된다.
- 컴포넌트에서는 `:model-value`와 `@update:model-value`로 확장된다.
- `defineModel()`이 반환하는 ref의 `.value`는 부모 값과 동기화되고, 자식이 바꾸면 부모 값도 업데이트된다. 이 ref를 다시 네이티브 input의 `v-model`에 넘길 수 있다.
- prop 옵션을 그대로 받는다: `defineModel({ required: true })`, `defineModel({ default: 0 })`.
- 인자: 부모 `v-model:title`, 자식 `defineModel(''title'')`. 여러 개를 묶어 다중 바인딩을 만든다.

## 순서
1. 부모의 `v-model="foo"`는 `:modelValue="foo"`와 `@update:modelValue`로 컴파일된다.
2. 자식의 `defineModel()`은 `modelValue` prop과 `update:modelValue` 이벤트로 확장된다.
3. 자식이 `model.value`를 바꾸면 이벤트가 발생하고, 부모가 `foo`를 새 값으로 바꾼다.

결국 값을 실제로 바꾸는 쪽은 부모다. 자식은 이벤트로 요청할 뿐이라 props의 단방향 원칙이 지켜진다.

## 주의
- 3.4 이전 코드는 `defineProps([''modelValue''])`와 `defineEmits([''update:modelValue''])`를 직접 쓴다. 같은 동작의 장황한 형태다.
- 배열·객체 기본값은 함수로 감싸 지정한다.', '## 설계 의도
컴포넌트 v-model은 결국 prop 하나와 이벤트 하나의 약속이다. 3.4 이전에는 자식이 이를 매번 직접 선언해야 했고, `defineModel()`은 이 패턴을 컴파일러가 대신 만들도록 했다. 그 대가로 내부 확장 결과를 모르면 동작을 오해하기 쉽다.

## 위험
`defineModel({ default: 1 })`처럼 기본값을 두고 부모가 값을 주지 않으면 동기화가 깨질 수 있다. 부모의 `myRef`는 `undefined`인데 자식의 model은 `1`인 상태가 된다. 부모가 항상 값을 넘기는 계약이면 `required: true`가 더 안전하다.

## 다른 선택지와 기준
- 옵션 API에서는 `props: [''modelValue'']`, `emits: [''update:modelValue'']`를 선언하거나, get은 prop을 돌려주고 set은 이벤트를 emit하는 쓰기 가능한 computed로 구현한다.
- 커스텀 수식어는 `const [model, modifiers] = defineModel()`로 받고, `get`·`set` 옵션에서 값을 변환한다. 3.4 이전에는 `modelModifiers` prop(인자가 있으면 `titleModifiers`처럼 arg + "Modifiers")으로 받는다.
- 여러 필드를 한 컴포넌트에서 묶을 때는 `v-model:first-name`, `v-model:last-name`처럼 인자별 바인딩을 쓴다. 컴포넌트에 추가 옵션이 필요 없다.',
 '<!-- SearchInput.vue -->
<script setup>
const keyword = defineModel({ type: String, default: "" });
</script>

<template>
  <input v-model.trim="keyword" placeholder="개념 검색" />
</template>

<!-- 부모 -->
<script setup>
import { ref } from "vue";
const keyword = ref("");
</script>

<template>
  <SearchInput v-model="keyword" />
  <p>검색어: {{ keyword }}</p>
</template>',
 'PUBLISHED', 'SEED', 'https://ko.vuejs.org/guide/components/v-model'),

-- ───────────── database ─────────────

-- data/seed/concepts/database/charset-collation.md
('문자 집합과 콜레이션 (utf8mb4)', 'database', 'JUNIOR',
 '문자 집합은 어떤 글자를 몇 바이트로 담을지, 콜레이션은 담긴 문자열끼리 비교하고 줄 세우는 규칙을 정한다. 같은 데이터라도 콜레이션이 다르면 검색 결과와 중복 판정이 바뀐다.',
 '문자 집합은 "쓸 수 있는 글자 목록", 콜레이션은 "두 글자를 같다고 볼지 정하는 눈"이에요. 콜레이션에 따라 ''A''와 ''a''를 같은 글자로 볼 수도, 다른 글자로 볼 수도 있어요.', '컬럼 정의에 `CHARACTER SET utf8mb4 COLLATE ...`를 적어 저장 방식과 비교 규칙을 정한다. 기본값 `utf8mb4_0900_ai_ci`는 대소문자·악센트를 무시하므로, 정확히 구분해야 하는 컬럼만 `_as_cs`나 `_bin` 콜레이션으로 바꿔 둔다.', '콜레이션 선택은 "어떤 두 문자열을 같은 값으로 볼 것인가"를 스키마에 못 박는 일이다. 느슨한 규칙은 검색을 편하게 하지만 UNIQUE가 서로 다른 값을 막고, 나중에 바꾸면 쌓인 데이터를 새 규칙으로 다시 판정해야 한다.',
 '## 핵심
- MySQL 8의 기본 문자 집합은 `utf8mb4`, 기본 콜레이션은 `utf8mb4_0900_ai_ci`다. `utf8mb4`는 한 글자를 1~4바이트로 담아 한글(3바이트)과 이모지(4바이트)를 모두 저장한다.
- 예전 이름 `utf8`은 지금 3바이트까지만 담는 `utf8mb3`를 가리킨다. `utf8mb3`는 사용 중단 예정이고 `utf8`이 가리키는 대상도 나중에 바뀔 수 있으니, 새 테이블은 `utf8mb4`라고 분명히 적는다.
- 콜레이션 이름 끝의 표시가 비교 방식을 알려 준다. `_ci`·`_cs`는 대소문자를 무시·구분, `_ai`·`_as`는 악센트를 무시·구분, `_bin`은 글자의 코드값을 그대로 비교한다는 뜻이다. 가운데 `0900`은 유니코드 정렬 알고리즘(UCA) 9.0.0을 따른다는 표시다.
- 콜레이션은 등호와 `LIKE` 비교, `ORDER BY` 정렬, `GROUP BY`·`DISTINCT`의 묶음, `UNIQUE` 인덱스의 중복 판정에 모두 쓰인다.

## 주의
- 대소문자를 무시하는 컬럼에 `UNIQUE`를 걸면 ''Vibe''와 ''vibe''는 같은 값이라 두 번째 행이 들어가지 못한다.
- 끝 공백 처리는 콜레이션마다 다르다. `_0900_` 계열은 `NO PAD`라 ''Vibe''와 ''Vibe ''를 다른 값으로 보고, `utf8mb4_general_ci`·`utf8mb4_bin`처럼 `PAD SPACE`인 콜레이션은 끝 공백을 무시하고 같은 값으로 본다.
- 조인하는 두 컬럼의 콜레이션이 서로 다르면 비교 규칙을 정하지 못해 오류가 나거나, 한쪽을 변환하느라 그 쪽 인덱스를 쓰지 못할 수 있다.',
 '출석부를 만든다고 해 볼게요. 먼저 "이름을 어떤 글자로 적을 수 있나"를 정해야 해요. 한글만 되는지, 영어와 이모지도 되는지요. 이것이 문자 집합이에요. 그다음 "이름을 어떤 순서로 줄 세우고, 어떤 두 이름을 같은 사람으로 볼까"를 정해야 해요. 영어 이름 ''Mina''와 ''mina''를 같은 사람으로 볼지 같은 문제요. 이것이 콜레이션이에요.

바이브노트 가입 화면에서 이미 ''Vibe''라는 닉네임이 있는데 누가 ''vibe''로 가입하려 한다고 해 봐요. 대소문자를 무시하는 콜레이션이면 "이미 쓰는 닉네임"이 되고, 구분하는 콜레이션이면 가입이 돼요. 같은 SQL인데 결과가 달라지는 이유가 여기에 있어요.

## 용어
- **문자 집합**: 저장할 수 있는 글자의 범위와, 글자를 바이트로 바꾸는 방법이에요. 예: `utf8mb4`.
- **바이트**: 컴퓨터가 글자를 저장하는 작은 칸이에요. `utf8mb4`에서 영어는 1칸, 한글은 3칸, 이모지는 4칸을 써요.
- **콜레이션**: 문자열을 비교하고 정렬하는 규칙이에요. 예: `utf8mb4_0900_ai_ci`.
- **대소문자 무시(ci)**: ''A''와 ''a''를 같은 글자로 보는 규칙이에요. 구분하면 cs예요.
- **악센트 무시(ai)**: ''é''처럼 글자 위에 붙은 표시를 없는 것처럼 보는 규칙이에요. 구분하면 as예요.

테이블을 만드는 SQL 끝이나 컬럼 옆에 `COLLATE`라는 단어가 보이면, 그 자리에서 비교 규칙을 정한 거예요.', '## 어디서 정해지나
기본값은 서버 → 데이터베이스 → 테이블 → 컬럼 순으로 내려오고, 더 좁은 쪽에 적은 값이 이긴다. 컬럼에 아무것도 적지 않으면 테이블의 기본값을 받는다. 애플리케이션과 DB 사이 연결에도 문자 집합이 있으므로, 컬럼이 `utf8mb4`여도 연결이 3바이트 문자 집합이면 이모지가 깨질 수 있다.

## 컬럼마다 고르기
- 이메일: 대소문자를 가리지 않고 같은 주소로 보는 편이 자연스러워 기본 `utf8mb4_0900_ai_ci`가 맞는다.
- 닉네임: 서비스 정책에 따른다. ''Vibe''와 ''vibe''를 다른 사람으로 허용하려면 `utf8mb4_0900_as_cs`로 둔다.
- 공유 링크 토큰, 외부 서비스 ID, 해시 값: 한 글자라도 다르면 다른 값이어야 하므로 `utf8mb4_0900_bin`으로 둔다.

## 확인하고 바꾸는 순서
1. `SHOW CREATE TABLE users`나 `INFORMATION_SCHEMA.COLUMNS`의 `COLLATION_NAME`으로 컬럼별 규칙을 확인한다.
2. 쿼리 하나에서만 다르게 비교하려면 `nickname = ''vibe'' COLLATE utf8mb4_0900_as_cs`처럼 식 뒤에 `COLLATE`를 붙인다. 컬럼 인덱스와 규칙이 달라져 인덱스를 제대로 쓰지 못할 수 있으니, 자주 쓰는 비교라면 3번을 고른다.
3. 컬럼 규칙 자체를 바꾸려면 `ALTER TABLE ... MODIFY ... COLLATE ...`를 쓴다. 구분하던 컬럼을 무시하는 규칙으로 바꿀 때 ''Vibe''와 ''vibe''가 이미 함께 있으면 UNIQUE 위반으로 변경이 실패한다.

## 주의
- `VARCHAR(30)`의 30은 바이트가 아니라 글자 수다. `LENGTH()`는 바이트 수, `CHAR_LENGTH()`는 글자 수를 돌려주므로 길이 검사에 어느 쪽을 쓰는지 확인한다.
- `LIKE ''%vibe%''` 검색도 컬럼 콜레이션을 따르므로 `_ci` 컬럼에서는 대소문자와 상관없이 찾힌다.', '콜레이션은 "같다"의 정의를 데이터 옆에 저장하는 장치다. DB가 규칙을 지키므로 어느 코드 경로로 들어온 값이든 같은 기준으로 중복이 걸러진다. 대가는 그 정의가 Java의 `String.equals`와 다를 수 있다는 점이다. 애플리케이션에서는 다른 문자열이라 캐시 키나 `Set`에 따로 들어갔는데, DB에서는 같은 값이라 저장 순간 중복 키 예외가 나는 식이다.

## 다른 선택지와 고르는 기준
- `utf8mb4_0900_ai_ci`(기본): UCA 9.0.0 기반이라 여러 언어의 정렬이 자연스럽고, 이전 `utf8mb4_unicode_ci`보다 빠르게 비교하도록 다시 만든 계열이다.
- `utf8mb4_general_ci`: 옛 방식의 단순 비교라 일부 언어에서 정렬이 부정확하고, `PAD SPACE`라 끝 공백 규칙이 `_0900_` 계열과 다르다. 기존 스키마와 맞춰야 할 때만 고른다.
- `_bin` 계열: 가장 엄격하지만 정렬이 코드값 순서라 대문자가 소문자보다 먼저 오는 등 사람 눈의 순서와 다르다.
- 비교용 컬럼 분리: 원래 값은 엄격한 콜레이션으로 저장하고, `LOWER(nickname)` 같은 정규화 값에 UNIQUE를 거는 방법도 있다(생성 컬럼이나 함수 인덱스). 무엇을 같다고 볼지를 코드에 드러낼 수 있지만 컬럼·인덱스가 하나 늘어난다.

## 실제로 생길 위험
- 큰 테이블의 컬럼 콜레이션을 바꾸면 인덱스를 다시 만들어야 해서 시간이 오래 걸리고, 기존 값끼리 새 규칙으로 충돌하면 변경이 중간에 실패한다.
- 테이블마다 기본 콜레이션이 섞여 있으면 조인 조건에서 비교 오류가 나거나 인덱스를 쓰지 못하는 문제가 배포 뒤에야 드러난다. 스키마 전체 기본값을 처음에 한 번 정해 두기를 권한다.',
 '-- 닉네임은 기본 규칙(대소문자·악센트 무시), 공유 토큰은 코드값 그대로 비교
CREATE TABLE users (
  id       BIGINT AUTO_INCREMENT PRIMARY KEY,
  nickname VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  bio      VARCHAR(300) CHARACTER SET utf8mb4 NULL,
  UNIQUE KEY uk_users_nickname (nickname)
);

CREATE TABLE share_links (
  id    BIGINT AUTO_INCREMENT PRIMARY KEY,
  token VARCHAR(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,
  UNIQUE KEY uk_share_links_token (token)
);

INSERT INTO users (nickname, bio) VALUES (''Vibe'', ''바이브노트 학습 중''), (''noël'', NULL);
-- INSERT INTO users (nickname) VALUES (''vibe'');  -- 중복 키 오류: 대소문자만 다르다
-- INSERT INTO users (nickname) VALUES (''noel'');  -- 중복 키 오류: 악센트만 다르다

INSERT INTO share_links (token) VALUES (''aB3x''), (''Ab3X'');  -- 서로 다른 값으로 들어간다

-- 글자 수와 바이트 수는 다르다 (한글 한 글자 = 3바이트)
SELECT nickname, CHAR_LENGTH(bio) AS chars, LENGTH(bio) AS bytes
FROM users WHERE bio IS NOT NULL;

-- 같은 검색어라도 컬럼 규칙에 따라 결과가 갈린다
SELECT nickname FROM users WHERE nickname = ''VIBE'';        -- Vibe
SELECT token FROM share_links WHERE token = ''ab3x'';        -- 없음

-- 이 비교에서만 대소문자를 구분한다
SELECT nickname FROM users WHERE nickname = ''VIBE'' COLLATE utf8mb4_0900_as_cs;  -- 없음

-- NO PAD 콜레이션은 끝 공백이 있으면 다른 값으로 본다
SELECT nickname FROM users WHERE nickname = ''Vibe '';       -- 없음

-- 코드값 순서라 대문자로 시작하는 토큰이 먼저 온다
SELECT token FROM share_links ORDER BY token;

SELECT TABLE_NAME, COLUMN_NAME, COLLATION_NAME
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME IN (''users'', ''share_links'')
ORDER BY TABLE_NAME, ORDINAL_POSITION;',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/charset-unicode-sets.html'),

-- data/seed/concepts/database/constraints-default-check.md
('제약 조건 (NOT NULL·DEFAULT·CHECK)', 'database', 'BEGINNER',
 'NOT NULL·DEFAULT·CHECK는 컬럼에 들어올 수 있는 값을 테이블 정의에 적어 두는 규칙이다. 서비스 코드의 검증을 거치지 않은 값이 들어와도 DB가 같은 기준으로 한 번 더 걸러 준다.',
 '신청서 칸마다 "꼭 적어요", "안 적으면 이 값으로 해요", "1부터 5까지만 돼요" 같은 안내를 붙여 두는 거예요. 안내를 어긴 값은 DB가 받아 주지 않아요.', '`NOT NULL`은 `NULL` 저장을 거부하고, `DEFAULT`는 생략한 컬럼을 채우며, `CHECK`는 `INSERT`·`UPDATE` 때 식이 거짓인 행을 거부한다. 식이 `NULL` 때문에 UNKNOWN이면 통과하므로 `NOT NULL`과 짝지어 쓴다.', '값 규칙을 스키마에 두면 저장 경로가 몇 개든 한 기준으로 지켜진다. 다만 CHECK는 한 행 안에서 언제 계산해도 같은 답이 나오는 식만 받으므로, 다른 행이나 현재 시각을 봐야 하는 규칙은 애플리케이션이 맡아야 한다.',
 '## 핵심
- `NOT NULL`: 그 컬럼은 값이 없는 상태(`NULL`)를 받지 않는다.
- `DEFAULT`: `INSERT`에서 그 컬럼을 빼먹었거나 값 자리에 `DEFAULT`라고 적었을 때 채울 값이다. 리터럴 외에 괄호로 감싼 식도 쓸 수 있다.
- `CHECK (조건식)`: 행이 들어가거나 바뀔 때마다 식을 계산해, 결과가 거짓이면 그 문장을 오류로 끝낸다. MySQL 8.0.16부터 실제로 검사한다.
- 조건식이 다른 컬럼을 함께 봐야 하면(`status`와 `done_at`의 관계 등) 컬럼 옆이 아니라 컬럼 목록 뒤에 테이블 제약으로 쓴다.

## 주의
- 식 안의 컬럼이 `NULL`이라 결과가 참도 거짓도 아니면(UNKNOWN) 통과한다. 빈 값까지 막으려면 `NOT NULL`을 함께 건다.
- `NULL`을 직접 적어 넣으면 `DEFAULT`로 바뀌지 않는다. `NOT NULL` 컬럼이면 그대로 오류다.
- `INSERT IGNORE`는 `CHECK` 위반 행을 오류 대신 경고로 넘기고 저장하지 않는다. 실패를 알아야 하는 저장에는 쓰지 않는다.
- `CHECK` 제약 이름은 스키마 전체에서 겹치면 안 된다. 이름에 테이블 이름을 넣어 두면 충돌을 피한다.',
 '동아리 가입 신청서를 떠올려 보세요. "이름은 꼭 적어요", "학년을 안 적으면 1학년으로 볼게요", "만족도는 1~5 중에서 골라요" 같은 안내가 양식에 인쇄돼 있으면, 누가 내든 같은 기준으로 걸러져요. DB 테이블에도 칸마다 이런 안내를 붙일 수 있어요.

바이브노트의 복습 계획 표를 예로 들면, "어느 카드를 복습할지"는 비어 있으면 안 되고(NOT NULL), 상태를 안 적으면 "할 일"로 시작하고(DEFAULT), 상태는 "할 일"과 "완료" 둘 중 하나만 된다(CHECK)는 규칙을 적어 둘 수 있어요.

## 용어
- **제약 조건**: 칸에 들어갈 수 있는 값을 정하는 규칙이에요.
- **NULL**: "아직 값이 없음"을 뜻하는 표시예요. 0이나 빈 글자와는 달라요.
- **NOT NULL**: 이 칸은 비워 둘 수 없다는 규칙이에요.
- **DEFAULT**: 값을 안 적었을 때 대신 들어가는 기본값이에요.
- **CHECK**: 값이 조건을 지키는지 검사하는 규칙이에요. 예: `rating BETWEEN 1 AND 5`.

화면이나 서버 코드에서 값을 검사해도, 관리 도구로 직접 넣은 값은 그 검사를 거치지 않아요. 그래서 꼭 지켜야 하는 규칙은 테이블에도 적어 두는 편이 좋아요.', '## 만나는 상황
Flyway 마이그레이션의 `CREATE TABLE`에서 `status ... NOT NULL DEFAULT ''TODO''`나 `CONSTRAINT ck_... CHECK (...)`를 만난다. 같은 규칙이 서비스 코드의 검증(`@NotNull`, `@Min` 등)과 일치하는지 맞춰 보며 읽는다.

## 한 행이 저장되는 순서
1. `INSERT`에 없는 컬럼, 값 자리에 `DEFAULT`라고 적은 컬럼에 기본값을 채운다.
2. `NOT NULL` 컬럼에 `NULL`이 남아 있으면 오류다.
3. 완성된 행으로 `CHECK` 식을 모두 계산한다. 하나라도 거짓이면 오류, 참이나 UNKNOWN이면 저장한다.

`UPDATE`도 바뀐 뒤의 행으로 3번을 다시 한다. 그래서 `status`만 `''DONE''`으로 바꾸고 `done_at`을 비워 두면, 두 컬럼을 함께 보는 CHECK에 걸린다. 기본값도 CHECK를 통과해야 하므로 규칙을 바꿀 때 기본값을 같이 확인한다.

## 고르는 기준
- 언제나 있어야 하는 값: `NOT NULL`.
- 처음 상태가 정해진 값(상태, 횟수, 생성 시각): `NOT NULL DEFAULT ...`.
- 범위·허용 목록·컬럼 사이 관계: `CHECK`. 이름은 `ck_<테이블>_<뜻>`처럼 직접 붙이기를 권한다. 위반 오류에 제약 이름이 나와 원인을 바로 찾는다.

## 주의
- 이름 없이 컬럼 옆에 쓴 CHECK는 `<테이블>_chk_1` 같은 이름이 자동으로 붙는다. 나중에 지우거나 바꿀 때 이름을 먼저 조회해야 한다.
- 정의된 제약은 `SHOW CREATE TABLE`이나 `INFORMATION_SCHEMA.CHECK_CONSTRAINTS`로 확인한다.', 'CHECK가 받는 식은 의도적으로 좁다. 리터럴, 연산자, 결정적인 내장 함수, 같은 테이블 컬럼만 쓸 수 있고 `NOW()`·`RAND()` 같은 비결정 함수, 서브쿼리, 변수, 저장 함수, `AUTO_INCREMENT` 컬럼은 쓸 수 없다. 덕분에 한 행만 보고 언제 계산해도 같은 결론이 나지만, "사용자당 진행 중 복습은 하나" 같은 행 사이 규칙은 UNIQUE 인덱스나 서비스 로직의 몫이다.

## 다른 선택지와 고르는 기준
- 상태 목록은 `ENUM`과 `CHECK (status IN (...))` 중 고른다. 바이브노트 스키마는 상태 컬럼에 `ENUM`, 평점 범위에 `CHECK`를 쓴다. `ENUM`은 저장이 작고 목록이 타입에 드러나지만 값 순서가 정렬에 영향을 주고, 목록을 바꾸려면 컬럼 정의를 고쳐야 한다. `CHECK`는 제약만 바꾸면 된다.
- 기존 데이터를 정리하기 전이라 바로 강제할 수 없으면 `NOT ENFORCED`로 정의만 남겨 두고, 정리가 끝난 뒤 `ENFORCED`로 바꾸는 단계적 방법이 있다.

## 실제로 생길 위험
- 외래 키에 `ON DELETE CASCADE`·`SET NULL` 같은 참조 동작이 걸린 컬럼은 CHECK에 쓸 수 없다. 바이브노트 `follows` 테이블이 "자기 자신 팔로우 금지"를 DB가 아니라 서비스에서 검사하는 이유가 이것이다.
- 조건식 결과가 SQL 모드에 따라 달라지는 식이면, 세션 설정이 다른 연결에서 같은 행의 판정이 갈릴 수 있다.
- 일괄 적재에 `IGNORE`를 쓰면 위반 행이 경고만 남기고 빠진다. 적재 건수와 원본 건수를 대조하지 않으면 누락을 알아채기 어렵다.',
 'CREATE TABLE review_plans (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id      BIGINT NOT NULL,
  concept_id   BIGINT NOT NULL,
  plan_date    DATE NOT NULL,
  status       VARCHAR(10) NOT NULL DEFAULT ''TODO'',
  reason       VARCHAR(10) NOT NULL DEFAULT ''MANUAL'',
  repeat_count INT NULL CHECK (repeat_count >= 0),
  done_at      DATETIME NULL,
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT ck_review_plans_status CHECK (status IN (''TODO'', ''DONE'')),
  CONSTRAINT ck_review_plans_done CHECK (status = ''TODO'' OR done_at IS NOT NULL)
);

-- status·reason·created_at은 기본값으로 채워진다
INSERT INTO review_plans (user_id, concept_id, plan_date) VALUES (1, 10, ''2026-12-07'');

-- 완료 상태는 완료 시각과 함께 넣어야 두 컬럼 CHECK를 통과한다
INSERT INTO review_plans (user_id, concept_id, plan_date, status, done_at)
VALUES (1, 11, ''2026-12-06'', ''DONE'', ''2026-12-06 21:30:00'');

-- repeat_count가 NULL이면 식이 UNKNOWN이라 통과, reason은 DEFAULT 키워드로 기본값
INSERT INTO review_plans (user_id, concept_id, plan_date, repeat_count, reason)
VALUES (2, 10, ''2026-12-08'', NULL, DEFAULT);

-- 아래 문장들은 오류로 거부된다
-- INSERT INTO review_plans (user_id, concept_id, plan_date, status) VALUES (2, 12, ''2026-12-09'', ''SKIP'');  -- ck_review_plans_status
-- INSERT INTO review_plans (user_id, concept_id, plan_date, reason) VALUES (2, 12, ''2026-12-09'', NULL);   -- NOT NULL (기본값으로 안 바뀜)
-- UPDATE review_plans SET status = ''DONE'' WHERE id = 1;                                                    -- ck_review_plans_done

-- 관련 컬럼을 함께 바꾸면 통과한다
UPDATE review_plans SET status = ''DONE'', done_at = ''2026-12-07 08:10:00'' WHERE id = 1;

-- IGNORE는 위반 행을 경고로 넘기고 저장하지 않는다
INSERT IGNORE INTO review_plans (user_id, concept_id, plan_date, repeat_count)
VALUES (3, 10, ''2026-12-10'', -1);

SELECT id, user_id, status, reason, repeat_count, done_at FROM review_plans ORDER BY id;

-- 이름 없이 쓴 repeat_count 제약에는 자동 이름이 붙어 있다
SELECT CONSTRAINT_NAME, CHECK_CLAUSE
FROM INFORMATION_SCHEMA.CHECK_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = DATABASE()
ORDER BY CONSTRAINT_NAME;',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/create-table-check-constraints.html'),

-- data/seed/concepts/database/datetime-types.md
('날짜·시간 타입 (DATETIME·TIMESTAMP)', 'database', 'BEGINNER',
 'MySQL에서 날짜와 시각을 함께 저장하는 타입은 DATETIME과 TIMESTAMP다. 담을 수 있는 기간과 시간대를 바꿔 주는지가 달라서, "언제"를 어떤 뜻으로 저장하느냐에 따라 고른다.',
 '달력 날짜와 시계 시각을 함께 적는 칸이에요. DATETIME은 적은 숫자를 그대로 두고, TIMESTAMP는 세계 표준시로 바꿔 두었다가 꺼낼 때 보는 사람의 시간대로 다시 바꿔 보여 줘요.', '`DATETIME`은 시간대 변환 없이 값을 저장하고, `TIMESTAMP`는 세션 `time_zone`을 기준으로 UTC와 오가며 저장·조회한다. 범위(2038년 한계)와 소수 초 자릿수 `(fsp)`를 함께 보고 컬럼 타입을 정한다.', '`TIMESTAMP`는 "한 시점"을 저장해 연결마다 현지 시각으로 보여 주는 대신 2038년 한계와 세션 설정 의존을 떠안는다. `DATETIME`은 넣은 값이 그대로 나와 예측하기 쉽지만, 어느 시간대 값인지는 팀의 약속으로만 남는다.',
 '## 핵심
- 바이브노트 스키마는 `created_at`·`done_at` 같은 시각에 `DATETIME`, 복습 날짜 `review_plans.plan_date`에 `DATE`를 쓴다. Java에서는 각각 `LocalDateTime`·`LocalDate`로 주고받는다.
- 담는 기간이 다르다. `DATETIME`은 1000년부터 9999년까지, `TIMESTAMP`는 1970-01-01 00:00:01 UTC부터 2038-01-19 03:14:07 UTC까지다.
- 시간대 처리가 다르다. `TIMESTAMP`는 넣을 때 연결(세션)의 `time_zone` 기준 시각을 UTC로 바꿔 두고, 꺼낼 때 그 순간 세션의 시간대로 되돌린다. `DATETIME`은 받은 값을 바꾸지 않고 그대로 둔다.
- 1초보다 작은 단위는 괄호 안 자릿수(0~6)로 정한다. 적지 않으면 0자리라 초 단위까지만 남고, 자릿수를 넘는 값은 반올림된다.

## 주의
- `NOW()`와 `DEFAULT CURRENT_TIMESTAMP`는 세션 시간대 기준의 현재 시각이다. 세션이 UTC면 한국 시각보다 9시간 이른 값이 저장된다.
- 하루치 행을 찾을 때 `DATE(started_at) = ''2026-12-24''`처럼 컬럼을 함수로 감싸면 그 컬럼의 인덱스를 쓰기 어렵다. `>= 그날 AND < 다음 날` 범위로 쓴다.
- 2038년을 넘을 수 있는 값(만료일, 장기 예약)을 `TIMESTAMP`에 넣으면 범위 밖이라 저장되지 않는다.',
 '두 타입은 모두 "2026년 12월 24일 20시 0분 0초"처럼 날짜와 시각을 함께 담아요. 다른 점은 보관하는 방법이에요.

DATETIME은 수첩에 "20시"라고 적어 두는 것과 같아요. 서울에서 보든 런던에서 보든 "20시"로 읽혀요. TIMESTAMP는 적을 때 세계 표준시로 바꿔 적어 두었다가, 읽는 사람의 시간대에 맞춰 다시 바꿔 보여 줘요. 그래서 읽는 쪽 시간대 설정이 바뀌면 보이는 숫자도 바뀌어요.

또 TIMESTAMP는 담을 수 있는 기간이 짧아서 2038년 1월 19일까지만 담아요. DATETIME은 9999년까지 담을 수 있어요.

## 용어
- **UTC**: 세계 표준시예요. 나라마다 다른 시각을 하나의 기준으로 맞출 때 써요. 한국 시각은 UTC보다 9시간 빨라요.
- **시간대(time zone)**: 지역마다 다른 시각 기준이에요. MySQL은 연결마다 `time_zone` 값으로 정해요.
- **DATE**: 시각 없이 날짜만 담는 타입이에요. 바이브노트의 복습 날짜가 이 타입이에요.
- **소수 초**: 1초보다 작은 단위예요. `DATETIME(3)`이면 1000분의 1초까지 담아요.

학습 기록 시각, 복습 날짜, 퀴즈를 푼 시각처럼 "언제"를 저장하는 컬럼을 만들 때 이 타입들 중 하나를 고르게 돼요.', '## 값이 오가는 순서
1. 커넥션이 열리면 그 세션의 `time_zone`이 정해진다. 따로 바꾸지 않으면 서버 전역 값을 따른다. 바이브노트는 `application.yml`의 `connection-init-sql`로 연결마다 `SET time_zone = ''+09:00''`을 실행한다.
2. 매퍼가 `#{startedAt}`으로 `LocalDateTime`을 넘기면 `DATETIME` 컬럼은 그 숫자를 그대로 저장하고, `TIMESTAMP` 컬럼은 세션 시간대의 시각으로 해석해 UTC로 바꿔 저장한다.
3. 조회하면 `TIMESTAMP`는 조회하는 세션의 시간대로 다시 바꿔 돌려준다. 넣은 세션과 읽는 세션의 시간대가 같으면 두 타입 결과가 같고, 다르면 `TIMESTAMP`만 시차만큼 움직인다.

## 고르는 기준
- 날짜만 뜻이 있는 값(복습 날짜, 생일): `DATE`.
- 일어난 시각을 기록하고 한 시간대로만 운영하는 값: `DATETIME`에 기준 시간대를 정해 넣는다.
- 2038년을 넘을 수 있는 값: 반드시 `DATETIME`.
- 정렬 순서를 밀리초까지 가려야 하는 기록: `DATETIME(3)`처럼 자릿수를 적는다.

## 주의
- `updated_at ... DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP`는 행의 다른 값이 실제로 바뀔 때만 갱신된다. 같은 값으로 `UPDATE`하면 그대로다.
- 소수 초가 반올림되므로, 저장 전 `LocalDateTime`과 조회한 값을 `equals`로 비교하는 테스트는 자릿수가 다르면 실패한다.', '핵심 질문은 "시점"을 저장하느냐 "벽시계 숫자"를 저장하느냐다. `TIMESTAMP`는 시점을 저장하므로 여러 시간대 사용자에게 각자의 현지 시각을 보여 주기 쉽지만, 같은 행이 세션 설정에 따라 다른 숫자로 읽히고 2038년이라는 끝이 있다. `DATETIME`은 세션과 상관없이 같은 숫자가 나오지만, 그 숫자가 어느 시간대인지는 스키마 어디에도 남지 않는다.

## 다른 선택지
- 모든 시각을 UTC `DATETIME`으로 저장하고 화면에서만 사용자 시간대로 바꾸는 방식: 해외 사용자가 생길 서비스라면 경계가 가장 단순하다.
- 한국 시각 `DATETIME`으로 저장하는 방식: 한 나라만 대상이면 SQL로 바로 읽기 편하다. 바이브노트가 이쪽이고, 그래서 세션 시간대를 연결 초기화에서 고정한다.
- 시각을 만드는 주체를 하나로 정하는 것도 선택이다. DB의 `DEFAULT CURRENT_TIMESTAMP`로 통일하면 애플리케이션 서버 시계 차이를 피하고, 애플리케이션의 `Clock`으로 통일하면 테스트에서 시각을 고정하기 쉽다.

## 실제로 생길 위험
- 시간대 설정은 JVM 기본 시간대, JDBC 드라이버 설정, MySQL 세션 `time_zone` 세 곳에 있다. 하나라도 환경마다 다르면 DB가 만든 시각과 애플리케이션이 만든 시각이 한 테이블에서 9시간 어긋난 채 섞이고, 오류 없이 저장되다가 배포 환경을 바꾼 뒤에야 드러난다.
- JDBC URL의 서버 시간대 옵션은 드라이버의 해석만 바꾸고 세션 `time_zone`은 바꾸지 않는다. 바이브노트 설정 파일에 이 차이가 주석으로 남아 있다.',
 'CREATE TABLE study_logs (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id     BIGINT NOT NULL,
  plan_date   DATE NOT NULL,
  started_at  DATETIME NOT NULL,
  synced_at   TIMESTAMP(3) NOT NULL,
  badge_until DATETIME NULL,
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_study_logs_started (started_at)
);

-- 바이브노트처럼 연결을 한국 시각으로 맞췄다고 가정한다
SET time_zone = ''+09:00'';

INSERT INTO study_logs (user_id, plan_date, started_at, synced_at, badge_until) VALUES
  (1, ''2026-12-24'', ''2026-12-24 20:00:00'', ''2026-12-24 20:00:00.1236'', ''2099-12-31 23:59:59''),
  (1, ''2026-12-25'', ''2026-12-25 09:30:00'', ''2026-12-25 09:30:00.5000'', NULL);

-- 소수 넷째 자리는 TIMESTAMP(3)에 맞춰 반올림된다 (.1236 → .124)
SELECT plan_date, started_at, synced_at FROM study_logs ORDER BY id;

-- 세션 시간대를 UTC로 바꾸면 TIMESTAMP 컬럼만 9시간 앞당겨 보인다
SET time_zone = ''+00:00'';
SELECT started_at, synced_at FROM study_logs ORDER BY id;
SET time_zone = ''+09:00'';

-- 하루치 조회는 함수 대신 범위로 쓴다 (started_at 인덱스를 쓸 수 있다)
SELECT id, started_at FROM study_logs
WHERE started_at >= ''2026-12-24'' AND started_at < ''2026-12-25'';

-- 날짜끼리의 차이 계산
SELECT plan_date, DATEDIFF(badge_until, plan_date) AS days_left
FROM study_logs WHERE badge_until IS NOT NULL;

-- badge_until을 TIMESTAMP로 만들었다면 2099년 값은 범위 밖이라 들어가지 않는다
-- ALTER TABLE study_logs MODIFY badge_until TIMESTAMP NULL;  -- 기존 2099년 값 때문에 실패',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/datetime.html'),

-- data/seed/concepts/database/explain.md
('EXPLAIN 실행 계획', 'database', 'JUNIOR',
 'EXPLAIN은 MySQL이 쿼리를 어떤 순서로, 어떤 인덱스를 써서, 몇 행쯤 읽을 계획인지 실행 전에 보여 준다. 느린 쿼리가 전체 스캔이나 별도 정렬을 하는지 확인하는 첫 도구다.',
 '지도 앱이 "출발" 버튼을 누르기 전에 어느 길로 갈지 미리 보여 주듯, DB가 쿼리를 어떤 길로 처리할지 미리 보여 주는 명령이에요. 찾아보기(인덱스)를 쓰는지가 가장 중요한 단서예요.', '매퍼 SQL의 `#{}`를 실제 값으로 바꾸고 앞에 `EXPLAIN`을 붙여 실행한다. `key`로 어떤 인덱스를 골랐는지, `type`으로 접근 방식을, `rows`로 읽을 양을, `Extra`의 `Using filesort`·`Using temporary`로 추가 작업을 확인한다.', '`EXPLAIN`은 실행하지 않고 옵티마이저의 계획과 추정치만 보여 줘 안전하고 빠르지만, 숫자가 통계에 기댄 예측이라 실제 비용과 어긋날 수 있다. 실제 시간이 필요하면 쿼리를 정말 실행하는 `EXPLAIN ANALYZE`와 구분해 쓴다.',
 '## 핵심
- `SELECT`(그리고 `UPDATE`·`DELETE`·`INSERT`) 앞에 `EXPLAIN`을 붙이면 결과 행 대신 계획표가 나온다. 쿼리가 읽는 테이블마다 한 줄이다.
- 계획표에서 가장 먼저 볼 칸은 셋이다. `key`는 실제로 고른 인덱스, `type`은 테이블에 접근하는 방식, `rows`는 읽게 될 것으로 짐작한 행 수다.
- `type`은 대략 `const`(기본 키나 UNIQUE로 한 행) → `ref`(인덱스로 같은 값 찾기) → `range`(인덱스 구간) → `index`(인덱스 전체 훑기) → `ALL`(테이블 전체) 순으로 읽는 양이 많아진다.
- `Extra` 칸은 덤으로 하는 일을 알려 준다. `Using filesort`는 인덱스 순서로 해결하지 못해 따로 정렬한다는 뜻이고, `Using index`는 테이블 본문을 열지 않고 인덱스만으로 답했다는 뜻이다.

## 주의
- 계획은 데이터 양과 통계로 정해진다. 행이 몇 개뿐인 로컬 DB에서 `ALL`이 나와도 이상한 게 아니고, 운영 데이터에서는 다른 계획이 나올 수 있다.
- `rows`는 짐작한 값이라 실제 읽은 행 수와 다를 수 있다.
- `possible_keys`는 후보 목록일 뿐이다. `key`가 `NULL`이면 후보가 있어도 쓰지 않은 것이다.',
 '지도 앱에 목적지를 넣으면 "이 길로 가면 15분" 하고 경로부터 보여 주지요. `EXPLAIN`도 비슷해요. 쿼리를 정말 돌리기 전에 "이 표를 먼저 읽고, 이 찾아보기를 써서, 대략 이만큼 볼 거예요" 하는 계획을 보여 줘요.

계획에서 제일 먼저 볼 것은 "찾아보기를 쓰는지, 표를 처음부터 끝까지 다 넘기는지"예요. 표가 작을 때는 다 넘겨도 금방 끝나지만, 바이브노트에 분석 기록이 수십만 개 쌓이면 다 넘기는 방법은 느려져요.

## 용어
- **실행 계획**: DB가 쿼리를 처리하려고 세운 작업 순서예요.
- **옵티마이저**: 여러 방법 가운데 가장 빨라 보이는 계획을 고르는 DB 안의 판단 장치예요.
- **인덱스**: 값을 정렬해 둔 찾아보기 목록이에요. 책 뒤의 색인과 비슷해요.
- **전체 스캔**: 인덱스 없이 표의 모든 줄을 하나씩 읽는 방법이에요. 계획표의 `type` 칸에 `ALL`로 나와요.

"내 분석 목록" 화면이 느려졌을 때, 또는 인덱스를 새로 만들자는 제안을 받았을 때 정말 그 인덱스가 쓰이는지 `EXPLAIN`으로 확인해요.', '## 준비
매퍼 XML에서 SQL을 복사하고 `#{userId}` 같은 자리를 실제 값으로 바꾼다. `<if>`가 있는 동적 SQL이면 실제로 만들어지는 조합을 하나 골라 완성된 SQL로 만든다. MySQL 클라이언트에서 앞에 `EXPLAIN`을 붙여 실행한다.

## 읽는 순서
1. `table`과 줄 순서: 조인이면 위쪽 줄 테이블을 먼저 읽고, 그 행마다 아래쪽 테이블을 찾는다.
2. `key`·`key_len`: 고른 인덱스와 그 인덱스를 몇 바이트까지 썼는지다. 복합 인덱스에서 `key_len`이 짧으면 앞쪽 컬럼만 쓴 것이다.
3. `type`·`rows`: 접근 방식과 읽을 양이다. 돌려줄 행이 20개인데 `rows`가 수만이면 많이 읽고 버리는 중이다.
4. `Extra`: `Using filesort`, `Using temporary`, `Using index`, `Using where`를 확인한다.

## 고치는 기준
- `type`이 `ALL`이고 `rows`가 크면 `WHERE`에 쓰는 컬럼으로 인덱스를 검토한다.
- 인덱스로 거른 뒤에도 `Using filesort`가 붙으면, 정렬 컬럼을 같은 복합 인덱스의 뒤쪽에 둘 수 있는지 본다. 예제의 `(user_id, created_at)`가 "사용자별 최신순" 목록에 맞춘 모양이다.
- 복합 인덱스의 첫 컬럼 없이 둘째 컬럼만 조건에 쓰면 그 인덱스로 구간을 좁히지 못한다.
- 고친 뒤 같은 SQL로 다시 `EXPLAIN`을 실행해 전후 계획표를 나란히 비교한다.', '`EXPLAIN`은 옵티마이저가 "무엇을 하려는지"를 보여 주지 "얼마나 걸렸는지"는 보여 주지 않는다. `rows`와 `filtered`는 인덱스 통계로 짐작한 값이라, 값 분포가 한쪽으로 쏠린 컬럼에서는 실제와 크게 어긋날 수 있다.

## 다른 선택지
- `EXPLAIN ANALYZE`: 쿼리를 실제로 실행하고 단계마다 실제 행 수와 걸린 시간을 짐작치 옆에 보여 준다. 차이를 직접 볼 수 있지만 무거운 쿼리는 그만큼 DB를 쓰고, 데이터를 바꾸는 문장에는 쓰지 않는다.
- `FORMAT=TREE`·`FORMAT=JSON`: 기본 표에 없는 단계 구조와 비용 추정을 보여 준다. 조인과 서브쿼리가 섞인 쿼리는 트리 형식이 읽기 쉽다.
- 무엇을 분석할지는 느린 쿼리 로그로 먼저 골라내는 편이 효율적이다. 계획표는 원인을 좁히는 도구이지 대상을 찾는 도구가 아니다.

## 실제로 생길 위험
- 로컬 DB의 계획만 보고 배포하면, 데이터가 쌓인 운영에서 옵티마이저가 다른 계획을 고를 수 있다. 운영과 비슷한 양의 데이터로 확인하기를 권한다.
- `FORCE INDEX`로 계획을 고정하면 당장은 빨라도, 데이터 분포가 바뀐 뒤 옵티마이저가 더 나은 계획으로 옮겨 가지 못한다.
- `Using filesort`나 `Using temporary`가 곧 문제는 아니다. 정렬할 행이 적으면 비용도 작으므로, 결과 건수가 늘 때 비용이 같이 커지는 지점인지로 판단한다.',
 'CREATE TABLE analyses (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT NOT NULL,
  title      VARCHAR(100) NULL,
  status     VARCHAR(20) NOT NULL,
  is_public  BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME NOT NULL,
  KEY idx_analyses_user_created (user_id, created_at)
);

INSERT INTO analyses (user_id, title, status, is_public, created_at) VALUES
  (1, ''할 일 앱'', ''DONE'', TRUE, ''2026-12-01 10:00:00''),
  (1, ''게시판'', ''DONE'', FALSE, ''2026-12-03 14:00:00''),
  (2, ''쇼핑몰'', ''FAILED'', FALSE, ''2026-12-04 09:00:00''),
  (3, ''채팅'', ''EXPLAINING'', TRUE, ''2026-12-05 21:00:00'');

-- 행이 몇 개뿐이라 운영과 계획이 다를 수 있다 (주의 참고)

-- 기본 키 등호: type = const
EXPLAIN SELECT * FROM analyses WHERE id = 3;

-- "내 분석 목록 최신순": 복합 인덱스로 거르고 그 순서대로 읽으면 filesort가 필요 없다
EXPLAIN SELECT id, title FROM analyses
WHERE user_id = 1 ORDER BY created_at DESC LIMIT 20;

-- 필요한 컬럼이 인덱스에 다 있으면 Extra에 Using index (id는 기본 키라 함께 들어 있다)
EXPLAIN SELECT id, created_at FROM analyses WHERE user_id = 1;

-- 인덱스 없는 컬럼 조건 + 정렬: key = NULL, type = ALL, Extra에 Using filesort
EXPLAIN SELECT id, title FROM analyses
WHERE status = ''DONE'' ORDER BY created_at DESC;

-- 단계 구조는 트리 형식으로, 실제 행 수와 시간은 ANALYZE로
EXPLAIN FORMAT=TREE SELECT id, title FROM analyses WHERE user_id = 1;
EXPLAIN ANALYZE SELECT id, title FROM analyses WHERE user_id = 1 ORDER BY created_at DESC;',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/explain-output.html'),

-- data/seed/concepts/database/group-by-aggregate.md
('GROUP BY와 집계 함수', 'database', 'BEGINNER',
 '집계 함수(COUNT·SUM·AVG·MAX·MIN)는 여러 행을 값 하나로 줄인다. GROUP BY로 행을 묶어 두면 "사용자마다 퀴즈 응시 수"처럼 묶음별 숫자를 쿼리 한 번에 구한다.',
 '가계부 내역을 식비·교통비 같은 항목마다 묶어서 "항목별 사용 횟수", "항목별 합계"처럼 한 줄씩으로 줄이는 계산이에요. 무엇으로 묶을지는 GROUP BY에, 묶음마다 할 계산은 COUNT·SUM 같은 함수로 적어요.', '`GROUP BY` 컬럼으로 행을 묶고, 묶음마다 `COUNT()`·`SUM()`·`AVG()`·`MAX()`·`MIN()`을 계산한다. `COUNT(*)`와 `COUNT(컬럼)`은 `NULL`을 세는지가 다르고, 빈 묶음에서 `COUNT`만 0이고 나머지는 `NULL`이다.', '목록에 붙는 숫자를 어디서 만들지가 설계 질문이다. `GROUP BY` 한 번은 N+1 호출을 없애지만 조인 모양에 따라 숫자가 조용히 틀어지고, 미리 저장한 개수 컬럼은 읽기는 빠른 대신 쓰기마다 갱신과 잠금 경합을 부른다.',
 '## 핵심
- `GROUP BY`에 적은 컬럼 값이 같은 행끼리 한 묶음이 되고, 집계 함수는 묶음마다 값 하나를 낸다. `GROUP BY`가 없으면 거른 행 전체가 한 묶음이다.
- `COUNT(*)`는 행 수, `COUNT(컬럼)`은 그 컬럼이 `NULL`이 아닌 행 수, `COUNT(DISTINCT 컬럼)`은 서로 다른 값의 수를 센다. `SUM`·`AVG`·`MAX`·`MIN`도 `NULL`은 빼고 계산한다.
- 묶음에 셀 값이 하나도 없으면 `COUNT`는 0을 돌려주고, `SUM`·`AVG`·`MAX`·`MIN`은 0이 아니라 `NULL`을 돌려준다.
- 행 단위 조건은 `WHERE`(묶기 전), 집계 결과에 대한 조건은 `HAVING`(묶은 뒤)에 쓴다.
- MySQL 8에서 `GROUP BY`는 결과를 정렬해 주지 않는다. 순서가 필요하면 `ORDER BY`를 따로 적는다.

## 주의
- `LEFT JOIN` 뒤 `COUNT(*)`는 짝이 없는 왼쪽 행도 1로 센다. 오른쪽 테이블의 컬럼(`COUNT(a.id)`)을 센다.
- 자식 테이블 두 개를 한 번에 조인하면 행이 곱해져 개수와 합계가 부푼다.
- 기본 설정(`ONLY_FULL_GROUP_BY`)에서는 묶음마다 값이 하나로 정해지지 않는 컬럼을 `SELECT`에 두면 오류다.
- `GROUP_CONCAT()` 결과는 `group_concat_max_len`(기본 1024바이트)에서 잘린다.',
 '가계부에 쓴 돈이 한 건씩 한 줄로 적혀 있다고 해 볼게요. "이번 달 식비로 몇 번 썼지?", "교통비는 모두 얼마지?"를 알고 싶으면 같은 항목끼리 모은 다음, 모은 묶음마다 세거나 더하면 돼요. 모으는 일이 `GROUP BY`, 묶음마다 하는 계산이 집계 함수예요.

바이브노트로 바꿔 보면 "사용자마다 퀴즈를 몇 번 풀었나", "사용자마다 남은 복습이 몇 개인가"를 구할 때 써요. 사용자 수만큼 쿼리를 따로 보내지 않고 쿼리 한 번으로 전부 구할 수 있어요.

한 가지 기억할 점이 있어요. 퀴즈를 한 번도 안 푼 사람의 "푼 횟수"는 0으로 나오지만, "점수 합계"는 0이 아니라 "값 없음(NULL)"으로 나와요. 셀 것이 없을 때 개수는 0이 맞지만, 합계는 낼 재료가 없기 때문이에요.

## 용어
- **집계 함수**: 여러 값을 받아 하나로 줄이는 함수예요. `COUNT`(개수), `SUM`(합), `AVG`(평균), `MAX`(가장 큰 값), `MIN`(가장 작은 값)이 있어요.
- **GROUP BY**: 어떤 컬럼 값이 같은 줄끼리 묶으라는 지시예요.
- **NULL**: 값이 비어 있다는 표시예요. 집계 함수는 이걸 빼고 계산해요.
- **HAVING**: 묶은 다음 "개수가 2개 이상인 묶음만"처럼 묶음을 고르는 조건이에요.', '## 실행 순서
1. `FROM`·`JOIN`으로 행을 만든다.
2. `WHERE`로 행을 거른다.
3. `GROUP BY` 값이 같은 행끼리 묶고 묶음마다 집계 함수를 계산한다.
4. `HAVING`으로 묶음을 거른다.
5. `SELECT` 목록을 만들고 `ORDER BY`·`LIMIT`을 적용한다.

집계 값은 3단계에서 생기므로 `COUNT(*) >= 2` 같은 조건은 `HAVING`에만 쓸 수 있다. 반대로 `status = ''TODO''`처럼 행만 보고 판단할 조건은 `WHERE`에 둬야 묶을 행 자체가 줄어든다.

## ONLY_FULL_GROUP_BY 오류를 만났을 때
- 그 컬럼을 `GROUP BY`에 넣거나 집계 함수로 감싼다.
- 기본 키로 묶었다면 같은 테이블의 다른 컬럼은 그대로 고를 수 있다. 값이 키에 따라 하나로 정해진다는 것을 MySQL이 알기 때문이다.
- 오류를 피하려고 SQL 모드에서 이 옵션을 빼지 않는다. 묶음 안 어느 행의 값이 나올지 정해지지 않는다.

## MyBatis로 받을 때
- 별칭(`AS attempts`)을 결과 DTO 필드 이름과 맞추고 `resultType`으로 받는다.
- `SUM`·`AVG`·`MAX` 결과는 `NULL`일 수 있으므로 기본형 `int`·`long` 필드나 반환 타입으로 받지 않는다. 쿼리에서 `COALESCE(SUM(...), 0)`으로 0을 주거나 래퍼 타입으로 받는다.', '목록 숫자를 만드는 방법은 셋이다. 행마다 `COUNT` 쿼리를 따로 보내면 N+1 호출이 된다. `GROUP BY` 한 번으로 모으면 호출은 하나지만 결과가 조인 모양에 민감해진다. 부모 테이블에 개수를 미리 저장하면(바이브노트 `concepts.wish_count`처럼) 읽기는 빠르지만, 쓰기마다 같은 트랜잭션에서 그 값을 고쳐야 하고 인기 있는 행 하나에 갱신이 몰리면 잠금 대기가 생긴다.

## 조인이 숫자를 틀리게 만드는 방식
사용자에 퀴즈 응시와 복습 계획을 함께 조인하면 사용자 한 명의 행이 (응시 수 × 복습 수)만큼 생겨 두 개수가 모두 부푼다. 오류가 나지 않으므로 테스트 데이터가 작을 때는 놓치기 쉽다. 개수는 `COUNT(DISTINCT ...)`로 되돌릴 수 있지만 합계는 되돌릴 수 없으므로, 자식 테이블마다 파생 테이블에서 먼저 집계하고 그 결과를 붙이는 편이 안전하다.

## 경계에서 정할 것
- "값 없음"과 0을 화면에서 구분해야 하는지 먼저 정한다. 평균 점수는 "아직 기록 없음"과 "0점"이 다른 뜻이라 `NULL`을 그대로 넘기는 편이 맞을 수 있고, 합계 표시는 `COALESCE`로 0을 주는 편이 단순하다.
- 아무 행의 값이어도 괜찮은 컬럼이라면 모드를 끄지 말고 `ANY_VALUE()`로 그 의도를 쿼리에 드러낸다.
- 소계·총계 줄이 필요하면 `WITH ROLLUP`으로 한 번에 받을 수 있다. 합계 줄은 묶음 컬럼이 `NULL`로 나오므로, 원래 `NULL`인 값과 구분하려면 `GROUPING()`을 함께 쓴다.',
 'CREATE TABLE users (id BIGINT PRIMARY KEY, nickname VARCHAR(30) NOT NULL);
CREATE TABLE quiz_attempts (
  id BIGINT PRIMARY KEY, user_id BIGINT NOT NULL,
  score INT NOT NULL, total INT NOT NULL, created_at DATETIME NOT NULL
);
CREATE TABLE review_plans (id BIGINT PRIMARY KEY, user_id BIGINT NOT NULL, status VARCHAR(10) NOT NULL);

INSERT INTO users VALUES (1, ''mina''), (2, ''jun''), (3, ''sora'');
INSERT INTO quiz_attempts VALUES
  (100, 1, 4, 5, ''2026-12-01 10:00:00''), (101, 1, 2, 5, ''2026-12-02 10:00:00''),
  (102, 2, 5, 5, ''2026-12-02 11:00:00'');
INSERT INTO review_plans VALUES (200, 1, ''TODO''), (201, 1, ''DONE''), (202, 1, ''TODO''), (203, 2, ''TODO'');

-- 사용자별 퀴즈 통계: 응시가 없는 sora는 attempts 0, avg_rate·last_attempt는 NULL
SELECT u.id, u.nickname,
       COUNT(a.id) AS attempts,
       COALESCE(SUM(a.score), 0) AS total_score,
       ROUND(AVG(a.score / a.total) * 100, 1) AS avg_rate,
       MAX(a.created_at) AS last_attempt
FROM users u
LEFT JOIN quiz_attempts a ON a.user_id = u.id
GROUP BY u.id          -- 기본 키로 묶어 u.nickname도 고를 수 있다
ORDER BY u.id;

-- WHERE는 묶기 전에 행을, HAVING은 묶은 뒤 묶음을 거른다
SELECT user_id, COUNT(*) AS todo_count
FROM review_plans
WHERE status = ''TODO''
GROUP BY user_id
HAVING COUNT(*) >= 2;

-- 잘못된 예: 자식 두 개를 함께 조인하면 mina는 2 × 3 = 6줄이 되어 두 개수 모두 6
SELECT u.id, COUNT(a.id) AS attempts, COUNT(r.id) AS plans
FROM users u
LEFT JOIN quiz_attempts a ON a.user_id = u.id
LEFT JOIN review_plans r ON r.user_id = u.id
GROUP BY u.id ORDER BY u.id;

-- 바로잡기: 자식마다 먼저 집계한 뒤 붙인다
SELECT u.id, COALESCE(a.cnt, 0) AS attempts, COALESCE(r.cnt, 0) AS plans
FROM users u
LEFT JOIN (SELECT user_id, COUNT(*) AS cnt FROM quiz_attempts GROUP BY user_id) a ON a.user_id = u.id
LEFT JOIN (SELECT user_id, COUNT(*) AS cnt FROM review_plans GROUP BY user_id) r ON r.user_id = u.id
ORDER BY u.id;

-- 빈 입력: COUNT는 0, 나머지 집계는 NULL
SELECT COUNT(*) AS n, SUM(score) AS s, MAX(score) AS m FROM quiz_attempts WHERE user_id = 3;

-- 상태별 개수와 마지막 합계 줄
SELECT status, COUNT(*) AS cnt FROM review_plans GROUP BY status WITH ROLLUP;',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/aggregate-functions.html'),

-- data/seed/concepts/database/index.md
('인덱스와 복합 인덱스', 'database', 'JUNIOR',
 '인덱스는 컬럼 값을 미리 정렬해 두고 조건에 맞는 행으로 곧장 찾아가게 하는 자료 구조다. 컬럼 여러 개를 묶은 복합 인덱스는 첫 컬럼부터 이어진 조건에만 쓰이므로, 자주 보내는 쿼리 모양에 맞춰 컬럼 순서를 정한다.',
 '책 맨 뒤의 찾아보기처럼 값을 미리 가나다순으로 정리해 두고, 원하는 줄을 빨리 찾게 해 주는 목록이에요. 여러 칸을 묶은 찾아보기는 첫 칸부터 차례로 찾을 때만 도움이 돼요.', '`(user_id, status, plan_date)` 인덱스는 `user_id = ?`, `user_id = ? AND status = ?`, 거기에 `plan_date` 범위나 `ORDER BY plan_date`를 더한 쿼리에 쓰인다. `status`나 `plan_date`만 거르는 쿼리에는 이 인덱스로 구간을 좁히지 못한다.', '복합 인덱스는 정렬 순서 하나를 사서 자주 오는 쿼리의 등호·범위·정렬을 한꺼번에 처리하는 결정이다. 그 순서에 맞지 않는 쿼리는 돕지 못하고 쓰기마다 갱신 비용을 내므로, 컬럼 순서는 어떤 쿼리가 자주 오는지에 대한 판단이다.',
 '## 핵심
- 인덱스는 지정한 컬럼 순서대로 값을 정렬해 두고, 값마다 그 행의 위치(InnoDB에서는 기본 키)를 함께 적어 둔 목록이다.
- 복합 인덱스 `(user_id, status, plan_date)`는 먼저 `user_id`로, 같은 `user_id` 안에서는 `status`로, 그 안에서는 `plan_date`로 정렬된다. 그래서 `user_id` → `user_id + status` → 세 컬럼 모두처럼 앞에서부터 이어진 조건에 쓰인다.
- 앞쪽 컬럼을 모두 등호로 고정하면, 다음 컬럼의 범위 조건과 그 컬럼 기준 정렬까지 인덱스 순서로 처리된다.
- 대가도 있다. 행을 넣고 고치고 지울 때마다 인덱스도 같이 고쳐야 하고, 인덱스마다 저장 공간을 차지한다.

## 주의
- 첫 컬럼 조건이 빠지면 그 복합 인덱스로 구간을 바로 찾아가지 못한다. 중간 컬럼이 빠지면 그 앞까지만 쓰인다.
- 컬럼을 함수로 감싼 조건(`DATE(created_at) = ...`)과 `%`로 시작하는 `LIKE`는 인덱스로 범위를 좁히지 못한다.
- 이미 `(user_id, plan_date)`가 있으면 `(user_id)` 단일 인덱스는 같은 일을 하므로 따로 만들 필요가 없다.',
 '도서관 책장을 떠올려 보세요. 책이 먼저 "분야"별로, 같은 분야 안에서는 "저자 이름"순으로 꽂혀 있어요. "소설 분야의 김 작가 책"은 금방 찾을 수 있어요. 소설 칸으로 가서 ㄱ 자리를 보면 되니까요. 그런데 분야와 상관없이 "김 작가 책 전부"를 찾으려면 분야 칸마다 다 들러야 해요.

복합 인덱스가 이 책장 배치와 같아요. `(사용자, 상태, 날짜)` 순서로 만든 인덱스는 "이 사용자의, 아직 안 한, 오늘까지의 복습"을 찾을 때 빨라요. 하지만 사용자를 빼고 "날짜가 오늘인 복습 전부"를 찾을 때는 이 순서가 도움이 안 돼요.

## 용어
- **인덱스**: 컬럼 값을 정렬해 두고 그 값이 있는 행을 바로 찾아가게 해 주는 목록이에요.
- **복합 인덱스**: 컬럼 여러 개를 정해진 순서로 묶어 만든 인덱스예요.
- **왼쪽부터 이어진 조건**: 인덱스의 첫 컬럼부터 빠짐없이 이어서 쓴 조건이에요. `(A, B, C)`라면 `A`, `A와 B`, `A와 B와 C`예요.
- **범위 조건**: `>=`, `<`, `BETWEEN`처럼 값 하나가 아니라 구간을 고르는 조건이에요.

바이브노트의 "오늘의 복습" 화면이나 "내 퀴즈 기록" 목록처럼 사용자별로 걸러 보여 주는 화면이 이런 인덱스 덕분에 빨라져요.', '## 만나는 상황
매퍼의 목록 쿼리가 대표적이다. "오늘의 복습"이라면 `WHERE user_id = #{userId} AND status = ''TODO'' AND plan_date <= #{today} ORDER BY plan_date`가 된다. 마이그레이션에 `CREATE INDEX`가 새로 들어오면 그 인덱스가 실제로 이런 쿼리 모양과 맞는지 확인한다.

## 컬럼 순서 정하기
1. 언제나 등호로 들어오는 컬럼을 앞에 둔다. 위 쿼리에서는 `user_id`, `status`다.
2. 범위로 거르거나 정렬하는 컬럼을 그 뒤에 둔다. 위 쿼리에서는 `plan_date`다.
3. 같은 쿼리에 `EXPLAIN`을 붙여 `key`에 새 인덱스가 나오고 `Extra`에 `Using filesort`가 없는지 본다.

등호 컬럼이 먼저 와야 하는 이유는, 앞 컬럼이 값 하나로 정해져야 뒤 컬럼 값이 정렬된 채로 한 구간에 모이기 때문이다. 범위 컬럼을 앞에 두면 그 뒤 컬럼은 구간 안에서 흩어져 있어 더 좁히지 못한다.

## 인덱스가 쓰이지 않는 모양
- `<if>`로 첫 컬럼 조건이 빠지는 동적 SQL 조합.
- 서로 다른 컬럼을 `OR`로 묶은 조건(`user_id = ? OR status = ?`).
- 컬럼 쪽에 함수나 계산을 씌운 조건. `DATE(done_at) = ?` 대신 `done_at >= ? AND done_at < ?`로 풀어 쓴다.
- 문자열 컬럼을 숫자와 비교하는 것처럼 타입이 어긋나 컬럼 값을 변환해야 하는 조건.', '인덱스 설계는 쓰기 비용을 내고 특정 읽기 경로를 사는 거래다. 테이블 하나에 인덱스가 늘수록 `INSERT` 한 번이 고쳐야 할 정렬 목록도 늘고, 버퍼 풀 메모리를 나눠 쓴다. 그래서 "어떤 쿼리가 얼마나 자주 오는가"가 먼저 정해져야 순서를 고를 수 있다.

## 다른 선택지와 고르는 기준
- 컬럼마다 단일 인덱스: 조건 조합이 자주 바뀌는 검색 화면에서는 유연하다. 늘 함께 오는 조건이라면 복합 인덱스 하나가 읽는 행이 적다.
- 커버링 인덱스: `SELECT`하는 컬럼까지 인덱스에 넣으면 테이블 본문을 다시 읽지 않는다. 인덱스가 넓어지는 만큼 쓰기 비용이 커지므로 호출이 아주 잦은 쿼리에만 고려한다.
- 건너뛰기 스캔(skip scan): MySQL 8은 첫 컬럼의 값 종류가 적으면 첫 컬럼 조건 없이도 복합 인덱스를 쓰는 경우가 있다. 다만 쓸 수 있는 쿼리 조건이 좁아 설계 근거로 삼지 않는 편이 좋다.
- 보이지 않는 인덱스(`ALTER TABLE ... ALTER INDEX ... INVISIBLE`): 인덱스를 지우기 전에 옵티마이저에게서만 숨겨 보고, 문제가 생기면 바로 되돌릴 수 있다.

## 실제로 생길 위험
- 쿼리는 바뀌었는데 인덱스는 예전 마이그레이션 그대로인 경우, 결과는 맞아서 테스트가 통과하고 데이터가 쌓인 뒤에야 느려진다.
- 행이 몇 개뿐인 개발 DB에서는 옵티마이저가 인덱스 대신 전체 스캔을 고르기도 해, 인덱스가 맞는지 판단할 수 없다.
- 쓰이지 않는 인덱스가 쌓이면 읽기 이득 없이 쓰기만 느려진다. 지우기 전 확인에 보이지 않는 인덱스를 쓸 수 있다.',
 'CREATE TABLE review_plans (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT NOT NULL,
  concept_id BIGINT NOT NULL,
  status     VARCHAR(10) NOT NULL,
  plan_date  DATE NOT NULL,
  done_at    DATETIME NULL,
  KEY idx_review_plans_user_status_date (user_id, status, plan_date)
);

INSERT INTO review_plans (user_id, concept_id, status, plan_date, done_at) VALUES
  (1, 10, ''TODO'', ''2026-12-05'', NULL),
  (1, 11, ''TODO'', ''2026-12-08'', NULL),
  (1, 12, ''DONE'', ''2026-12-04'', ''2026-12-04 22:10:00''),
  (2, 10, ''TODO'', ''2026-12-06'', NULL),
  (3, 13, ''DONE'', ''2026-12-06'', ''2026-12-06 08:00:00'');

-- 왼쪽부터 이어진 조건: 인덱스로 구간을 찾고 plan_date 순서도 그대로 쓴다
SELECT concept_id, plan_date FROM review_plans
WHERE user_id = 1 AND status = ''TODO'' AND plan_date <= ''2026-12-07''
ORDER BY plan_date;

-- 첫 컬럼만 써도 인덱스를 쓸 수 있다
SELECT concept_id, status FROM review_plans WHERE user_id = 1;

-- 중간 컬럼(status)이 빠지면 user_id까지만 인덱스로 좁힌다
SELECT concept_id FROM review_plans WHERE user_id = 1 AND plan_date = ''2026-12-08'';

-- 첫 컬럼이 빠지면 이 인덱스로 구간을 찾지 못한다
SELECT user_id, concept_id FROM review_plans WHERE plan_date = ''2026-12-06'';

-- 함수를 씌운 조건 대신 범위로 풀어 쓴다
SELECT id FROM review_plans WHERE user_id = 1 AND status = ''DONE''
  AND plan_date >= ''2026-12-01'' AND plan_date < ''2027-01-01'';

-- 실행 계획의 key·key_len·Extra로 비교한다 (행이 적으면 전체 스캔을 고르기도 한다)
EXPLAIN SELECT concept_id FROM review_plans
WHERE user_id = 1 AND status = ''TODO'' AND plan_date <= ''2026-12-07'' ORDER BY plan_date;
EXPLAIN SELECT user_id, concept_id FROM review_plans WHERE plan_date = ''2026-12-06'';

-- 지우기 전에 옵티마이저에게서만 숨겨 보고 되돌린다
ALTER TABLE review_plans ALTER INDEX idx_review_plans_user_status_date INVISIBLE;
ALTER TABLE review_plans ALTER INDEX idx_review_plans_user_status_date VISIBLE;',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/multiple-column-indexes.html'),

-- data/seed/concepts/database/isolation-level.md
('트랜잭션 격리 수준 (InnoDB)', 'database', 'SENIOR',
 '격리 수준은 동시에 실행되는 트랜잭션이 서로의 변경을 언제, 어디까지 보게 할지 정하는 설정이다. InnoDB는 네 단계를 두고 기본값은 REPEATABLE READ이며, 읽기의 일관성과 잠금 대기 비용 사이에서 고른다.',
 '여럿이 같은 장부를 동시에 고칠 때, 남이 고치는 중인 내용을 언제부터 보이게 할지 정하는 규칙이에요. 규칙이 엄격할수록 헷갈리는 일은 줄지만 서로 기다리는 시간이 늘어요.', '`@Transactional(isolation = Isolation.READ_COMMITTED)`처럼 메서드마다 정하고, 적지 않으면 MySQL 기본 `REPEATABLE READ`를 따른다. 두 단계의 차이는 일반 `SELECT`가 트랜잭션 첫 스냅샷을 계속 쓰는지, 조회마다 새로 만드는지에 있다.', '격리 수준은 "트랜잭션 안에서 읽은 결과가 흔들리지 않음"과 "잠금 범위·대기 비용"을 맞바꾸는 서비스 전체의 손잡이다. 동시성 버그는 보통 이 손잡이보다 문제 구간의 잠금 읽기나 조건부 갱신으로 좁혀 푸는 편이 대가가 작다.',
 '## 핵심
- 네 단계는 느슨한 쪽부터 `READ UNCOMMITTED`, `READ COMMITTED`, `REPEATABLE READ`, `SERIALIZABLE`이다. InnoDB 기본값은 `REPEATABLE READ`이고, 현재 값은 `SELECT @@transaction_isolation`으로 본다.
- 일반 `SELECT`는 잠금 없이 스냅샷(어느 순간의 데이터 사본)을 읽는다. `REPEATABLE READ`는 트랜잭션에서 처음 읽을 때 만든 스냅샷을 끝까지 쓰고, `READ COMMITTED`는 `SELECT`마다 그 순간까지 커밋된 내용으로 새 스냅샷을 만든다.
- `READ UNCOMMITTED`는 예외적으로 스냅샷 규칙을 따르지 않아, 다른 트랜잭션이 아직 커밋하지 않은 값까지 읽을 수 있다.
- `UPDATE`·`DELETE`와 잠금 읽기(`FOR UPDATE`)는 어느 단계에서든 스냅샷이 아니라 최신 커밋 값을 잠그고 다룬다.
- 스프링 `@Transactional`은 `isolation`을 적지 않으면(`Isolation.DEFAULT`) DB 설정을 그대로 쓴다.

## 주의
- 격리 수준을 높여도 "읽은 값으로 자바에서 계산해 다시 쓰는" 흐름의 덮어쓰기는 막히지 않는다. 잠금 읽기를 쓰거나 `SET wish_count = wish_count + 1`처럼 DB에서 계산한다.
- `SERIALIZABLE`은 트랜잭션 안의 일반 조회까지 공유 잠금 읽기로 바꾸므로, 조회가 많은 요청에 걸면 대기와 교착 상태가 늘 수 있다.',
 '모둠 활동 출석표를 여러 친구가 함께 고친다고 해 볼게요. 내가 출석표를 보고 있는 사이 다른 친구가 몇 명을 고치고 있어요. 나는 고친 뒤의 모습을 봐야 할까요, 고치기 전 모습을 봐야 할까요? 아직 다 고치지도 않은 중간 모습을 봐도 될까요? 이걸 정하는 규칙이 격리 수준이에요.

MySQL은 이 규칙을 네 단계로 준비해 뒀어요. 가장 느슨한 단계는 친구가 아직 확정하지 않은 중간 모습까지 보여 주고, 가장 엄격한 단계는 읽기조차 순서를 기다리게 해요. 기본값은 "내가 처음 본 모습을 끝날 때까지 계속 보여 주는" 단계예요.

## 용어
- **트랜잭션**: 여러 작업을 "모두 반영하거나 모두 취소"하는 한 덩어리로 묶은 것이에요.
- **커밋**: 트랜잭션의 변경을 확정하는 것이에요. 커밋 전에는 다른 사람에게 보이지 않는 게 보통이에요.
- **스냅샷**: 어느 순간의 데이터를 찍어 둔 사진이에요. 일반 조회는 이 사진을 보고 답해요.
- **잠금**: "내가 고치는 동안 이 줄은 건드리지 마세요" 하고 걸어 두는 표시예요.

평소에는 기본값 그대로 쓰면 돼요. 같은 데이터를 동시에 고치는 기능(찜 수, 포인트)을 만들 때나 코드에 격리 수준을 바꾸는 설정이 보일 때 이 개념을 떠올리면 돼요.', '## 어디서 만나나
- 스프링 서비스의 `@Transactional` 메서드 하나가 DB 트랜잭션 하나다. `isolation` 속성이 있으면, 트랜잭션 매니저가 커넥션의 격리 수준을 그 값으로 바꿨다가 끝나면 되돌린다.
- SQL로 바꿀 때 `SET SESSION TRANSACTION ISOLATION LEVEL ...`은 그 연결의 이후 트랜잭션 전부, `SESSION` 없이 쓴 `SET TRANSACTION ...`은 바로 다음 트랜잭션 하나에만 적용된다.

## 같은 조회를 두 번 할 때
찜 수를 한 트랜잭션 안에서 두 번 읽는 서비스가 있다고 하자.
1. 첫 `SELECT wish_count`를 실행한다. `REPEATABLE READ`면 이때 스냅샷이 만들어진다.
2. 다른 요청이 같은 행의 찜 수를 올리고 커밋한다.
3. 같은 `SELECT`를 다시 실행한다. `REPEATABLE READ`면 1과 같은 값, `READ COMMITTED`면 2가 반영된 값이다.
4. 이어서 `UPDATE`를 하면 두 단계 모두 스냅샷이 아니라 2가 반영된 최신 행을 잠그고 고친다.

자기 트랜잭션에서 고친 행은 스냅샷과 상관없이 바로 다음 조회에 보인다.

## 주의
- 3에서 읽은 값에 1을 더해 자바에서 `UPDATE ... SET wish_count = #{newCount}`로 쓰면 2의 변경을 덮어쓴다. 증가는 SQL 안에서 계산한다.
- MyBatis는 같은 `SqlSession` 안에서 같은 조회를 같은 인자로 다시 부르면 1차 캐시 결과를 돌려줄 수 있다. 3단계 차이를 테스트로 재현할 때 이 점도 감안한다.
- `@Transactional`이 없으면 문장마다 자동 커밋되어 "한 트랜잭션 안의 두 번 읽기" 자체가 없다.', '격리 수준을 고르는 일은 동시성 문제를 서비스 전체 규칙으로 풀지, 문제 구간 하나로 풀지 정하는 일이다.

## 기본값 REPEATABLE READ의 대가
트랜잭션 안의 일반 조회가 흔들리지 않는 대신, 범위 조건으로 잠금 읽기나 `UPDATE`를 하면 찾은 행 사이의 빈 구간(갭)까지 잠가 그 구간에 새 행이 끼어드는 것을 막는다. 예측 가능한 결과를 얻지만, 쓰기가 몰리는 테이블에서는 잠금 범위가 넓어 대기와 교착 상태가 늘 수 있다.

## 다른 선택지
- `READ COMMITTED`: 갭 잠금을 대부분 쓰지 않아 경합이 줄고, 조건에 맞지 않은 행의 잠금도 일찍 푼다. 대신 같은 조회가 트랜잭션 안에서 달라지고, 범위 조회에 없던 행이 나타날 수 있다. 이 단계에서는 바이너리 로그를 행 기반으로 남겨야 한다.
- `SERIALIZABLE`: 트랜잭션 안의 일반 조회도 공유 잠금을 잡아 가장 엄격하다. 짧은 조회가 많은 웹 요청에서는 대기 비용이 커서 기본 선택이 되기 어렵다.
- 수준은 두고 구간만 보호: 잠금 읽기, `WHERE` 조건을 붙인 `UPDATE`와 영향 행 수 확인, 고유 제약, 버전 컬럼을 쓰는 낙관적 잠금이 있다. 바뀌는 범위가 작고 다른 기능에 영향이 없다.

## 실제로 생길 위험
- 수준을 올렸다고 안심하는 경우다. 어느 단계든 일반 `SELECT`로 읽은 값은 쓰는 순간 이미 낡았을 수 있다. 수준 변경으로 동시성 버그를 고쳤다는 코드는 읽고 쓰는 구간이 실제로 잠금이나 한 문장으로 보호되는지 먼저 확인한다.
- 메서드마다 다른 격리 수준이 섞이면 같은 테이블을 두고 결과 규칙이 기능마다 달라져, 버그 재현 조건을 찾기 어려워진다.',
 'CREATE TABLE concepts (
  id         BIGINT PRIMARY KEY,
  name       VARCHAR(100) NOT NULL,
  wish_count INT NOT NULL DEFAULT 0
);

INSERT INTO concepts VALUES (1, ''트랜잭션'', 12), (2, ''인덱스'', 30);

-- 현재 세션의 격리 수준 (기본 REPEATABLE READ)
SELECT @@transaction_isolation;

-- REPEATABLE READ: 시작 순간 스냅샷을 만들고 끝까지 그 기준으로 읽는다
START TRANSACTION WITH CONSISTENT SNAPSHOT;
SELECT name, wish_count FROM concepts WHERE id = 1;
-- (다른 연결이 여기서 wish_count를 바꾸고 커밋해도 아래 조회는 같은 값을 본다)
SELECT name, wish_count FROM concepts WHERE id = 1;
-- 증가는 최신 행을 잠그고 SQL 안에서 계산한다. 자기 변경은 바로 보인다
UPDATE concepts SET wish_count = wish_count + 1 WHERE id = 1;
SELECT name, wish_count FROM concepts WHERE id = 1;
COMMIT;

-- 이 연결의 이후 트랜잭션을 READ COMMITTED로: SELECT마다 새 스냅샷
SET SESSION TRANSACTION ISOLATION LEVEL READ COMMITTED;
SELECT @@transaction_isolation;
START TRANSACTION;
SELECT id, wish_count FROM concepts ORDER BY id;
-- (다른 연결의 커밋이 다음 조회에는 반영된다)
SELECT id, wish_count FROM concepts ORDER BY id;
COMMIT;

-- 기본값으로 되돌린 뒤, 바로 다음 트랜잭션 하나만 SERIALIZABLE로
SET SESSION TRANSACTION ISOLATION LEVEL REPEATABLE READ;
SET TRANSACTION ISOLATION LEVEL SERIALIZABLE;
START TRANSACTION;
SELECT wish_count FROM concepts WHERE id = 2;  -- 공유 잠금을 잡는 읽기가 된다
COMMIT;

-- 한 번만 적용한 설정은 끝났고 세션 값이 남아 있다
SELECT @@transaction_isolation;',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/innodb-transaction-isolation-levels.html'),

-- data/seed/concepts/database/join.md
('JOIN (INNER·LEFT)', 'database', 'BEGINNER',
 'JOIN은 두 테이블의 행을 조건에 맞춰 짝지어 한 결과로 합친다. INNER JOIN은 짝이 있는 행만 남기고, LEFT JOIN은 왼쪽 테이블 행을 모두 남긴 채 짝이 없으면 오른쪽 값을 NULL로 채운다.',
 '두 표를 공통 번호로 나란히 붙여 한 표처럼 보는 방법이에요. INNER는 양쪽에 모두 있는 줄만, LEFT는 왼쪽 표의 줄을 빠짐없이 보여 주고 짝이 없으면 오른쪽 칸을 비워 둬요.', '`JOIN ... ON`은 조건이 맞는 행 쌍만, `LEFT JOIN ... ON`은 왼쪽 행 전부와 짝(없으면 `NULL`)을 돌려준다. `ON`은 짝을 고르는 조건, `WHERE`는 합친 뒤 결과를 거르는 조건이라 오른쪽 조건을 어디에 두느냐로 결과가 갈린다.', '조인은 왕복 한 번에 여러 테이블을 모으는 대신 1:N 관계에서 행이 불어나 페이지 자르기와 집계를 어렵게 한다. 목록 화면에서는 조인과 "먼저 자르고 따로 가져오기" 중 어느 쪽이 데이터 양에 맞는지 고른다.',
 '## 핵심
- 정규화로 나눠 둔 데이터를 화면 하나에 모을 때 쓴다. 후기 목록에 작성자 닉네임을 붙이거나, 카드 목록에 "내가 찜했는지"를 표시하는 경우다.
- `JOIN`(= `INNER JOIN`)은 `ON` 조건을 만족하는 행 쌍만 결과에 넣는다. 짝이 없는 행은 어느 쪽이든 빠진다.
- `LEFT JOIN`은 `FROM` 쪽(왼쪽) 행을 하나도 빠뜨리지 않는다. 짝이 없으면 오른쪽 컬럼을 모두 `NULL`로 채운 한 줄을 만든다.
- 왼쪽 행 하나에 짝이 여럿이면(카드 하나에 찜 여러 개) 왼쪽 행이 짝 수만큼 반복된다.
- MySQL에는 `FULL OUTER JOIN`이 없다. 양쪽을 모두 남겨야 하면 `LEFT JOIN`과 `RIGHT JOIN` 결과를 `UNION`으로 합친다.

## 주의
- `LEFT JOIN`을 쓰고 오른쪽 테이블 조건을 `WHERE`에 두면 `NULL`로 채운 줄이 걸러져 결과가 INNER JOIN과 같아진다. 짝을 고르는 조건은 `ON`에 둔다.
- 1:N 조인 결과에 `LIMIT`을 걸면 왼쪽 행 수가 아니라 반복된 줄 수로 잘린다.
- 반복된 줄을 `DISTINCT`로 지우면 당장 화면은 맞아 보여도 조인 조건이 틀린 원인이 가려진다.',
 '반 명단과 도서관 대출 명단이 따로 있다고 해 볼게요. 두 명단에 같은 학번이 있으면 한 줄로 이어 붙여 "누가 무슨 책을 빌렸나"를 볼 수 있어요. 이게 JOIN이에요.

INNER JOIN은 두 명단에 모두 나오는 학생만 보여 줘요. 책을 한 권도 안 빌린 학생은 결과에 없어요. LEFT JOIN은 왼쪽 명단(반 명단)의 학생을 모두 보여 주고, 빌린 책이 없으면 책 칸을 비워 둬요. 그래서 "책을 안 빌린 학생"을 찾을 때는 LEFT JOIN을 써요.

한 학생이 책을 세 권 빌렸다면 그 학생 이름은 세 줄에 걸쳐 나와요. 짝 하나마다 한 줄씩 생기기 때문이에요.

## 용어
- **ON**: 두 표를 무엇으로 이어 붙일지 적는 곳이에요. 예: `ON w.concept_id = c.id`.
- **왼쪽·오른쪽 테이블**: `FROM` 바로 뒤에 쓴 표가 왼쪽, `JOIN` 뒤에 쓴 표가 오른쪽이에요.
- **NULL**: "값이 없음"을 뜻하는 표시예요. LEFT JOIN에서 짝이 없을 때 빈 칸에 들어가요.
- **별칭**: `concepts c`처럼 표 이름을 짧게 부르는 이름이에요.

바이브노트 카드 목록에서 내가 찜한 카드에만 하트를 칠할 때, 카드는 모두 보여야 하니까 LEFT JOIN을 써요.', '## 만나는 상황
MyBatis 매퍼에서 후기 목록에 작성자 닉네임을 붙이거나, 카드 목록에 로그인한 사용자의 찜 여부를 붙일 때 만난다. 조인 결과를 객체로 옮길 때는 `<resultMap>`의 `<association>`(1:1)·`<collection>`(1:N)을 쓴다.

## 고르는 순서
1. 결과에서 빠지면 안 되는 쪽을 `FROM` 뒤(왼쪽)에 둔다. "카드 목록"이면 `concepts`다.
2. 오른쪽 짝이 언제나 있으면(후기마다 작성자가 있다) `JOIN`, 없을 수도 있으면(찜하지 않은 카드) `LEFT JOIN`을 고른다.
3. 오른쪽 행 가운데 일부와만 짝지으려면(로그인한 사용자의 찜만) 그 조건을 `ON`에 넣는다. 왼쪽 행 자체를 거르는 조건(특정 카테고리 카드만)은 `WHERE`에 넣는다.

## 왜 ON과 WHERE가 다른가
DB는 먼저 `ON`으로 짝을 짓고, `LEFT JOIN`이면 짝 없는 왼쪽 행에 `NULL` 줄을 붙인다. 그다음 그 결과에 `WHERE`를 적용한다. 그래서 `WHERE w.user_id = 1`은 앞 단계에서 붙인 `NULL` 줄을 모두 지워, 찜하지 않은 카드가 목록에서 사라진다.

## 주의
- 양쪽에 `id`처럼 같은 이름의 컬럼이 있으면 `r.id AS review_id`처럼 별칭을 붙인다. 별칭이 없으면 resultMap이 엉뚱한 속성에 값을 넣을 수 있다.
- 양쪽 컬럼 이름이 같으면 `USING (user_id, concept_id)`로 짧게 쓸 수 있다.', '조인은 "한 번에 다 가져온다"는 선택이다. 왕복이 한 번으로 줄고 짝짓기를 DB가 하지만, 1:N 관계를 여러 개 붙이면 행이 곱으로 불어나 전송량이 커지고, 페이지 자르기와 개수 세기의 기준이 흐려진다.

## 다른 선택지와 고르는 기준
- 나눠 가져오기: 카드 목록을 먼저 `LIMIT`으로 자른 뒤, 그 카드들의 찜·후기를 `IN (...)`으로 한 번 더 가져온다(MyBatis `<foreach>`). 쿼리는 둘이지만 페이지 기준이 정확하고 행이 불어나지 않는다.
- 중첩 select(`<collection select="...">`): 매퍼는 단순해지지만 왼쪽 행마다 쿼리가 하나씩 더 나가는 N+1 문제가 생긴다. 목록 화면에는 맞지 않는다.
- 존재 여부만 필요할 때: 조인 대신 `EXISTS`·`NOT EXISTS`를 쓰면 짝이 여럿이어도 행이 반복되지 않는다.

## 실제로 생길 위험
- `LEFT JOIN`을 써 놓고 오른쪽 조건을 `WHERE`에 둬서 조용히 INNER JOIN이 되는 경우다. 테스트 데이터가 모두 짝을 갖고 있으면 결과가 같아 보여 통과한다. "짝 없는 행"을 테스트 데이터에 일부러 넣어 두기를 권한다.
- 1:N 조인 위에서 `COUNT(*)`·`SUM()`을 하면 반복된 줄까지 세어 숫자가 부푼다.
- `LEFT JOIN`의 `NULL`은 자바 객체 필드에 그대로 들어온다. 기본형 필드에 매핑하거나 서비스 코드가 `null`을 처리하지 않으면 실행 중에 실패한다.',
 'CREATE TABLE users (id BIGINT PRIMARY KEY, nickname VARCHAR(30) NOT NULL);
CREATE TABLE concepts (id BIGINT PRIMARY KEY, name VARCHAR(100) NOT NULL);
CREATE TABLE concept_wishes (
  user_id BIGINT NOT NULL, concept_id BIGINT NOT NULL,
  PRIMARY KEY (user_id, concept_id)
);
CREATE TABLE concept_reviews (
  id BIGINT PRIMARY KEY, concept_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL, rating TINYINT NOT NULL
);

INSERT INTO users VALUES (1, ''mina''), (2, ''jun'');
INSERT INTO concepts VALUES (10, ''JOIN''), (11, ''인덱스''), (12, ''트랜잭션'');
INSERT INTO concept_wishes VALUES (1, 10), (2, 10), (2, 11);
INSERT INTO concept_reviews VALUES (100, 10, 1, 5), (101, 10, 2, 4), (102, 11, 2, 3);

-- INNER: 후기마다 카드 이름과 작성자를 붙인다 (후기 없는 12번 카드는 나오지 않는다)
SELECT c.name, u.nickname, r.rating
FROM concept_reviews r
JOIN concepts c ON c.id = r.concept_id
JOIN users u ON u.id = r.user_id
ORDER BY r.id;

-- LEFT + ON에 사용자 조건: 카드 세 장이 모두 남고 mina가 찜한 카드만 wished = 1
SELECT c.id, c.name, (w.user_id IS NOT NULL) AS wished
FROM concepts c
LEFT JOIN concept_wishes w ON w.concept_id = c.id AND w.user_id = 1
ORDER BY c.id;

-- 같은 조건을 WHERE로 옮기면 NULL 줄이 지워져 10번 카드만 남는다 (사실상 INNER)
SELECT c.id, c.name
FROM concepts c
LEFT JOIN concept_wishes w ON w.concept_id = c.id
WHERE w.user_id = 1;

-- 1:N이면 왼쪽 행이 반복된다: JOIN 카드는 찜이 둘이라 두 줄
SELECT c.name, w.user_id
FROM concepts c
JOIN concept_wishes w ON w.concept_id = c.id
ORDER BY c.id, w.user_id;

-- 아직 아무도 후기를 쓰지 않은 카드
SELECT c.name
FROM concepts c
LEFT JOIN concept_reviews r ON r.concept_id = c.id
WHERE r.id IS NULL;

-- 컬럼 이름이 같으면 USING: jun이 찜도 하고 후기도 쓴 카드
SELECT concept_id, rating
FROM concept_wishes
JOIN concept_reviews USING (user_id, concept_id)
WHERE user_id = 2;',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/join.html'),

-- data/seed/concepts/database/locking-read.md
('잠금 읽기 (SELECT … FOR UPDATE)', 'database', 'SENIOR',
 '잠금 읽기는 SELECT로 행을 읽으면서 그 행에 잠금을 걸어, 내 트랜잭션이 끝날 때까지 다른 트랜잭션이 고치지 못하게 한다. "남은 횟수를 확인하고 바로 차감하기"처럼 읽은 값에 따라 쓰는 흐름에 쓴다.',
 '공용 회의실 예약표에 "지금 제가 쓰는 중이에요" 팻말을 걸어 두는 것처럼, 읽은 줄에 표시를 걸고 내 일이 끝날 때까지 남이 그 줄을 못 고치게 하는 읽기 방법이에요.', '`@Transactional` 메서드 안에서 매퍼로 `SELECT ... FOR UPDATE`를 실행하면 읽은 행이 커밋·롤백까지 잠긴다. 확인용으로 행이 바뀌지만 않으면 될 때는 `FOR SHARE`, 기다리지 않으려면 `NOWAIT`, 잠긴 행을 건너뛰려면 `SKIP LOCKED`를 붙인다.', '잠금 읽기는 "확인한 값이 쓸 때까지 그대로"라는 보장을 사는 비관적 방식이다. 같은 행을 노리는 요청을 한 줄로 세우는 대가로 처리량이 그 행 하나에 묶이고 교착 상태 가능성을 떠안으므로, 조건부 UPDATE 한 문장으로 끝날 일인지 먼저 따진다.',
 '## 핵심
- `SELECT ... FOR UPDATE`는 찾은 행에 배타 잠금을 건다. 다른 트랜잭션은 그 행을 `UPDATE`·`DELETE`하거나 잠금 읽기로 가져가려 하면 기다린다.
- `SELECT ... FOR SHARE`는 공유 잠금이다. 여러 트랜잭션이 함께 공유 잠금을 쥘 수 있지만, 그동안 아무도 그 행을 고치지 못한다.
- 잠금 읽기는 스냅샷이 아니라 가장 최근에 커밋된 값을 읽는다. 그래서 확인한 값과 곧 고칠 값이 같은 기준이다.
- 잠금은 트랜잭션이 `COMMIT`이나 `ROLLBACK`으로 끝날 때 풀린다. 스프링이라면 `@Transactional` 메서드가 끝나는 시점이다.
- 잠긴 행을 만났을 때 기본은 기다리기다. `NOWAIT`는 기다리지 않고 바로 오류를 내고, `SKIP LOCKED`는 잠긴 행을 빼고 나머지만 돌려준다.

## 주의
- 트랜잭션 밖(자동 커밋)에서 실행한 `FOR UPDATE`는 그 문장이 끝나자마자 잠금이 풀려 아무것도 지키지 못한다.
- 잠금을 걸지 않는 일반 `SELECT`는 잠긴 행도 기다리지 않고 스냅샷으로 읽는다. 잠금 읽기는 같은 행을 잠그거나 고치려는 쪽만 줄 세운다.
- `WHERE` 조건이 인덱스를 쓰지 못하면 조건에 맞는 행만이 아니라 훑고 지나간 행까지 잠길 수 있다.',
 '회사 공용 회의실을 예약한다고 해 볼게요. 예약표를 보니 3시가 비어 있어요. 그런데 내가 이름을 적으려는 사이 다른 사람도 같은 칸을 보고 이름을 적으면, 두 사람이 같은 시간에 회의실에 오게 돼요.

그래서 예약표를 보는 순간 "제가 쓰는 중이에요" 팻말을 걸어 두는 거예요. 팻말이 걸린 동안 다른 사람은 그 칸에 이름을 못 적고 기다려요. 내가 이름을 다 적고 팻말을 치우면 그때 다음 사람이 바뀐 예약표를 보고 판단해요. 잠금 읽기가 바로 이 팻말이에요.

보통의 읽기는 팻말 없이 보기만 해서, 내가 보는 사이에 다른 사람이 내용을 바꿀 수 있어요.

## 용어
- **잠금**: 다른 사람이 같은 데이터를 동시에 고치지 못하게 거는 표시예요.
- **트랜잭션**: 여러 작업을 한 덩어리로 묶어 함께 확정하거나 함께 취소하는 단위예요.
- **커밋·롤백**: 트랜잭션을 확정하는 것과 취소하는 것이에요. 이때 팻말(잠금)이 치워져요.
- **교착 상태**: 두 사람이 서로 상대의 팻말이 치워지기를 기다리며 둘 다 멈춰 버린 상태예요.

"하루에 분석은 세 번까지" 같은 제한처럼, 남은 횟수를 확인하고 곧바로 줄이는 기능을 만들 때 이 개념을 써요.', '## 어디서 만나나
"남은 양을 읽고 → 확인하고 → 줄이는" 서비스 메서드다. 하루 분석 횟수 차감, 쿠폰 발급, 좌석 예약이 같은 모양이다. 매퍼 XML의 `<select>` 끝에 `FOR UPDATE`가 붙어 있으면 이 흐름인지 확인한다.

## 실행 순서
1. 서비스 메서드에 `@Transactional`을 붙여 메서드 전체를 트랜잭션 하나로 만든다.
2. 매퍼로 `SELECT used, daily_limit ... FOR UPDATE`를 실행한다. 다른 요청이 먼저 잠갔다면 여기서 기다린다.
3. 자바에서 `used < dailyLimit`인지 확인한다. 넘었으면 예외를 던져 롤백한다.
4. `used`를 올리는 `UPDATE`와 분석 행 `INSERT`를 실행한다.
5. 메서드가 끝나 커밋되면 잠금이 풀리고, 기다리던 요청이 올라간 `used`를 읽는다.

2가 3보다 먼저여야 확인과 쓰기 사이에 값이 바뀌지 않는다. 일반 `SELECT`로 읽으면 두 요청이 똑같이 "한 번 남음"을 보고 둘 다 통과할 수 있다.

## 주의
- 같은 클래스 안에서 `this.register()`처럼 자기 메서드를 부르면 스프링 프록시를 거치지 않아 `@Transactional`이 적용되지 않는다. 잠금이 문장 하나만큼만 유지된다.
- 잠근 상태에서 외부 API 호출이나 LLM 요청처럼 오래 걸리는 일을 하지 않는다. 그동안 같은 행을 노리는 요청이 모두 기다린다.
- 여러 행을 잠글 때는 요청마다 같은 순서(`ORDER BY id`)로 잠그기를 권한다. 순서가 엇갈리면 서로 기다리는 교착 상태가 생긴다.', '잠금 읽기는 충돌이 일어나기 전에 막는 비관적 제어다. 같은 행을 노리는 요청이 그 행에서 차례로 처리되므로 정확성을 얻기 쉽지만, 인기 있는 행 하나에 요청이 몰리면 처리량이 그 행의 잠금 시간으로 제한된다.

## 다른 선택지와 고르는 기준
- 조건부 갱신 한 문장: 확인 내용이 "한도 미만이면 1 올리기" 정도라면 `UPDATE ... SET used = used + 1 WHERE ... AND used < daily_limit`를 실행하고 영향 행 수가 0인지로 판단한다. 잠금 구간이 문장 하나로 줄고 왕복도 한 번이다.
- 낙관적 잠금: 버전 컬럼을 두고 `WHERE version = ?`로 갱신해, 충돌이 드물 때 대기 없이 처리하고 충돌하면 재시도한다.
- 공유 잠금(`FOR SHARE`): 부모 행이 사라지거나 바뀌지만 않으면 되는 확인용이다. 읽은 행을 곧 고칠 거라면 처음부터 `FOR UPDATE`를 쓴다. 두 트랜잭션이 공유 잠금을 쥔 채 서로 배타 잠금으로 올리려 하면 교착 상태가 된다.
- 조인에서는 `FOR UPDATE OF 테이블`로 잠글 테이블을 좁힐 수 있다.

## 대기 정책
- 기본 대기는 `innodb_lock_wait_timeout`(기본 50초)까지 기다리다 오류를 낸다. 웹 요청이 그만큼 붙잡히지 않게 짧은 트랜잭션을 유지한다.
- `NOWAIT`는 혼잡할 때 바로 실패시켜 사용자에게 재시도를 안내할 때, `SKIP LOCKED`는 여러 작업자가 한 일감 테이블에서 겹치지 않게 하나씩 가져갈 때 맞는다. `SKIP LOCKED` 결과는 일관된 목록이 아니므로 화면 조회에는 쓰지 않는다.
- InnoDB는 교착 상태를 찾으면 한쪽 트랜잭션을 롤백시킨다. 롤백된 쪽은 처음부터 다시 시도하도록 만들어 둔다.',
 'CREATE TABLE analysis_quotas (
  user_id     BIGINT NOT NULL,
  quota_date  DATE NOT NULL,
  used        INT NOT NULL,
  daily_limit INT NOT NULL,
  PRIMARY KEY (user_id, quota_date)
);
CREATE TABLE analyses (
  id      BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  status  VARCHAR(20) NOT NULL,
  KEY idx_analyses_status (status, id)
);

INSERT INTO analysis_quotas VALUES (1, ''2026-12-06'', 2, 3);
INSERT INTO analyses (user_id, status) VALUES (2, ''QUEUED''), (3, ''QUEUED''), (4, ''QUEUED'');

-- 남은 횟수를 읽는 순간 잠그고, 확인한 뒤 차감과 등록을 한 트랜잭션에서 한다
START TRANSACTION;
SELECT used, daily_limit FROM analysis_quotas
WHERE user_id = 1 AND quota_date = ''2026-12-06'' FOR UPDATE;
-- (애플리케이션이 used < daily_limit 을 확인했다고 가정)
UPDATE analysis_quotas SET used = used + 1 WHERE user_id = 1 AND quota_date = ''2026-12-06'';
INSERT INTO analyses (user_id, status) VALUES (1, ''QUEUED'');
COMMIT;  -- 여기서 잠금이 풀린다

-- 잠금 없이 한 문장으로: 한도에 닿았으므로 영향 행 0
UPDATE analysis_quotas SET used = used + 1
WHERE user_id = 1 AND quota_date = ''2026-12-06'' AND used < daily_limit;
SELECT ROW_COUNT() AS changed;

-- 작업자가 대기 중인 분석 하나를 집는다: 다른 작업자가 잠근 행은 건너뛴다
START TRANSACTION;
SELECT id INTO @picked FROM analyses
WHERE status = ''QUEUED'' ORDER BY id LIMIT 1 FOR UPDATE SKIP LOCKED;
UPDATE analyses SET status = ''FETCHING'' WHERE id = @picked;
COMMIT;

-- 확인만 할 때는 공유 잠금, 기다리지 않으려면 NOWAIT (잠겨 있으면 바로 오류)
START TRANSACTION;
SELECT status FROM analyses WHERE id = 1 FOR SHARE;
SELECT used FROM analysis_quotas WHERE user_id = 1 AND quota_date = ''2026-12-06'' FOR UPDATE NOWAIT;
COMMIT;

SELECT id, user_id, status FROM analyses ORDER BY id;',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/innodb-locking-reads.html'),

-- data/seed/concepts/database/primary-foreign-key.md
('기본 키와 외래 키', 'database', 'BEGINNER',
 '기본 키는 테이블에서 행 하나를 콕 집어 가리키는 값이고, 외래 키는 다른 테이블의 키를 가리키는 컬럼이다. 외래 키를 걸면 존재하지 않는 부모를 가리키는 행을 DB가 막아 준다.',
 '기본 키는 행마다 붙은 번호표이고, 외래 키는 "이 파일은 몇 번 분석 것"처럼 다른 표의 번호표를 적어 두는 칸이에요. 없는 번호를 적으려 하면 DB가 받아 주지 않아요.', '부모는 `PRIMARY KEY`로 행을 식별하고, 자식은 `CONSTRAINT fk_... FOREIGN KEY (col) REFERENCES 부모 (id)`로 그 키를 가리킨다. 부모가 지워질 때의 동작은 `ON DELETE CASCADE`·`SET NULL`·생략(거부) 중에서 데이터의 성격에 맞춰 고른다.', '외래 키는 "고아 행 없음"을 모든 쓰기 경로에서 DB가 지키게 하는 대신, 쓰기마다 부모 확인 비용과 관련 테이블 사이의 잠금 전파를 받아들이는 선택이다. 삭제 정책을 DB의 참조 동작에 둘지 서비스 코드에 둘지도 함께 정해진다.',
 '## 핵심
- 기본 키(`PRIMARY KEY`)는 값이 겹치지 않고 `NULL`도 될 수 없다. 테이블마다 하나이며, 컬럼 여러 개를 묶은 복합 기본 키도 된다(바이브노트 `analysis_concepts`의 `(analysis_id, concept_id)`).
- 외래 키(`FOREIGN KEY ... REFERENCES 부모 (컬럼)`)가 걸린 자식 컬럼에는 부모 테이블에 실제로 있는 값이나 `NULL`만 들어간다.
- 부모 행을 지우거나 키를 바꿀 때 자식을 어떻게 할지는 `ON DELETE`·`ON UPDATE`로 정한다. `CASCADE`(함께 지움), `SET NULL`(자식 값을 비움), `RESTRICT`(거부) 가운데 고르고, 적지 않으면 거부가 기본이다.
- 자식의 외래 키 컬럼에 인덱스가 없으면 MySQL이 만들어 준다. 부모 확인과 자식 찾기를 빠르게 하려는 것이다.

## 주의
- 자식 컬럼과 부모 키의 타입이 맞아야 한다. 정수는 크기와 부호까지 같아야 해서, `BIGINT`를 `INT`로 가리키면 제약이 만들어지지 않는다.
- 외래 키 위반은 스프링에서 `DataIntegrityViolationException`으로 올라온다. 그대로 500으로 내보내지 말고 "없는 카드" 같은 응답으로 바꾼다.
- `CASCADE`는 여러 단계로 이어진다. 사용자 한 명을 지우면 그 분석, 분석의 파일까지 한 번에 사라질 수 있다.',
 '택배 보관함을 떠올려 보세요. 칸마다 1번, 2번 같은 번호가 붙어 있어 헷갈릴 일이 없어요. 이 번호가 기본 키예요. 그리고 택배 문자에는 "3번 칸에 넣었어요"라고 칸 번호가 적혀 있지요. 이렇게 다른 곳의 번호를 적어 둔 것이 외래 키예요.

외래 키를 걸어 두면 보관함에 없는 99번 칸을 적은 문자는 보낼 수 없어요. 바이브노트에서도 "몇 번 분석에서 나온 파일인지"를 파일 표에 적어 두는데, 외래 키 덕분에 없는 분석 번호를 가진 파일은 생기지 않아요.

반대로 분석을 지울 때는 그 분석의 파일을 어떻게 할지 정해 둬야 해요. 함께 지울 수도 있고, 남은 파일이 있으면 분석 삭제를 거부할 수도 있어요.

## 용어
- **기본 키**: 표에서 행 하나를 가리키는 겹치지 않는 값이에요. 보통 `id` 컬럼이에요.
- **외래 키**: 다른 표의 키 값을 적어 두는 컬럼이에요.
- **부모·자식 테이블**: 가리킴을 받는 쪽(분석)이 부모, 가리키는 쪽(파일)이 자식이에요.
- **고아 행**: 부모가 없는데 부모를 가리키는 자식 행이에요. 외래 키가 이걸 막아 줘요.', '## 만드는 순서
1. Flyway 마이그레이션에서 부모 테이블을 먼저 만들고, 자식 테이블을 만들면서 외래 키를 선언한다. 가리킬 테이블이 아직 없으면 생성이 실패한다.
2. 서비스에서도 부모부터 넣는다. MyBatis `<insert useGeneratedKeys="true" keyProperty="id">`로 두면 실행 뒤 부모 객체의 `id`에 새 `AUTO_INCREMENT` 값이 채워지고, 그 값을 자식 `INSERT`에 넘긴다.
3. 지울 때는 반대다. 참조 동작을 적지 않았다면 자식을 먼저 지워야 부모를 지울 수 있다.

DB는 자식 값을 쓸 때마다 부모에 그 키가 있는지 확인하고, 부모를 지울 때마다 남은 자식을 확인한다. 순서를 어기면 그 확인에서 막힌다. 테스트 데이터를 넣을 때도 같다.

## ON DELETE 고르기
- 부모에 딸려 함께 사라져도 되는 행(분석의 파일 목록): `CASCADE`.
- 부모가 사라져도 의미가 남는 행(퀴즈 문항이 가리키던 카드가 지워진 경우): `SET NULL`. 자식 컬럼이 `NULL`을 허용해야 한다.
- 남아야 하는 기록이거나, 지우기 전에 확인이 필요한 경우: 동작을 적지 않아 삭제를 거부하고 서비스 코드에서 처리한다.

## 주의
- 제약 이름은 `fk_<자식>_<부모>`처럼 직접 붙이기를 권한다. 오류 메시지에 이름이 나오고, 나중에 `ALTER TABLE ... DROP FOREIGN KEY`로 지울 때 이름이 필요하다.
- 걸린 제약과 동작은 `INFORMATION_SCHEMA.REFERENTIAL_CONSTRAINTS`의 `DELETE_RULE`로 확인한다.', '외래 키는 참조 무결성을 애플리케이션 대신 DB에 맡기는 결정이다. 매퍼, 배치, 운영자가 직접 실행한 SQL처럼 쓰기 경로가 여럿이어도 고아 행이 생기지 않는다. 대가로 자식 쓰기마다 부모 인덱스를 확인하고, 그 확인이 부모 행에 공유 잠금을 걸어 부모를 고치는 트랜잭션과 서로 기다리게 할 수 있다.

## 다른 선택지와 고르는 기준
- 외래 키 없이 서비스 코드로 지키기: 대량 적재나 샤딩처럼 DB가 확인하기 어려운 구조에서 고른다. 대신 모든 경로가 규칙을 지킨다는 보장이 사라진다. 바이브노트 `activities.target_id`처럼 대상 테이블이 여럿인 다형 참조는 외래 키로 표현할 수 없어 이 방식을 쓴다.
- 지우는 대신 상태 바꾸기: 사용자 탈퇴처럼 기록을 남겨야 하면 `status`를 바꾸는 논리 삭제를 쓰고 참조 동작은 거부로 둔다. 실수로 지워도 연쇄 삭제가 일어나지 않는다.
- `CASCADE`: 정리 코드가 사라지지만 서비스는 무엇이 함께 지워졌는지 알지 못한다. 연쇄 삭제로 지워진 행에는 트리거도 실행되지 않는다.

## 기본 키 고르기
InnoDB는 기본 키 순서로 행 자체를 저장하고, 보조 인덱스마다 기본 키 값을 함께 담는다. 그래서 `AUTO_INCREMENT` 정수 키는 새 행이 끝에 붙어 쓰기가 고르고 보조 인덱스도 작다. 무작위 UUID 문자열 키는 삽입 위치가 흩어지고 모든 보조 인덱스가 커진다. 외부에 노출할 식별자가 따로 필요하면 기본 키는 정수로 두고 별도 컬럼을 추가하는 편이 낫다.',
 'CREATE TABLE users (id BIGINT AUTO_INCREMENT PRIMARY KEY, nickname VARCHAR(30) NOT NULL);
CREATE TABLE concepts (id BIGINT PRIMARY KEY, name VARCHAR(100) NOT NULL);
CREATE TABLE analyses (
  id      BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  title   VARCHAR(100) NULL,
  CONSTRAINT fk_analyses_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
CREATE TABLE analysis_files (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  analysis_id BIGINT NOT NULL,
  path        VARCHAR(500) NOT NULL,
  CONSTRAINT fk_analysis_files_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE
);
CREATE TABLE analysis_concepts (
  analysis_id BIGINT NOT NULL,
  concept_id  BIGINT NOT NULL,
  file_id     BIGINT NULL,
  PRIMARY KEY (analysis_id, concept_id),
  CONSTRAINT fk_analysis_concepts_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE,
  CONSTRAINT fk_analysis_concepts_concept FOREIGN KEY (concept_id) REFERENCES concepts (id),
  CONSTRAINT fk_analysis_concepts_file FOREIGN KEY (file_id) REFERENCES analysis_files (id) ON DELETE SET NULL
);

-- 부모부터 넣는다. 새로 만든 id는 LAST_INSERT_ID()로 (useGeneratedKeys가 받아 오는 값)
INSERT INTO users (nickname) VALUES (''mina'');
INSERT INTO concepts VALUES (10, ''JOIN''), (11, ''인덱스'');
INSERT INTO analyses (user_id, title) VALUES (LAST_INSERT_ID(), ''게시판 프로젝트'');
INSERT INTO analysis_files (analysis_id, path) VALUES (1, ''src/PostList.vue''), (1, ''src/api/posts.js'');
INSERT INTO analysis_concepts VALUES (1, 10, 1), (1, 11, 2);

-- 아래 문장들은 오류로 거부된다
-- INSERT INTO analysis_concepts VALUES (1, 99, NULL);  -- 없는 카드 99 (외래 키 위반)
-- INSERT INTO analysis_concepts VALUES (1, 10, NULL);  -- 같은 (분석, 카드) 쌍 (기본 키 중복)
-- DELETE FROM concepts WHERE id = 10;                  -- 동작 생략: 쓰이는 카드는 지울 수 없다

-- SET NULL: 파일을 지우면 연결 행은 남고 file_id만 비워진다
DELETE FROM analysis_files WHERE id = 2;
SELECT analysis_id, concept_id, file_id FROM analysis_concepts ORDER BY concept_id;

-- CASCADE가 이어진다: 사용자를 지우면 분석, 파일, 연결 행까지 사라진다
DELETE FROM users WHERE id = 1;
SELECT (SELECT COUNT(*) FROM analyses) AS analyses, (SELECT COUNT(*) FROM analysis_concepts) AS links;

SELECT CONSTRAINT_NAME, TABLE_NAME, REFERENCED_TABLE_NAME, DELETE_RULE
FROM INFORMATION_SCHEMA.REFERENTIAL_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = DATABASE() ORDER BY CONSTRAINT_NAME;',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/create-table-foreign-keys.html'),

-- data/seed/concepts/database/subquery.md
('서브쿼리 (IN·EXISTS·스칼라)', 'database', 'BEGINNER',
 '서브쿼리는 SQL 문장 안에 괄호로 넣은 또 하나의 SELECT다. "퀴즈에 나온 적 있는 카드"처럼 다른 테이블에서 구한 결과를 조건이나 값으로 쓸 때, 질문을 단계별로 나눠 적게 해 준다.',
 '질문 안에 작은 질문을 하나 더 넣는 방법이에요. "퀴즈에 나온 카드 번호 목록"을 먼저 구하고, 그 목록에 든 카드만 고르는 식으로 두 단계를 한 문장에 적어요.', '서브쿼리는 결과 모양에 맞는 자리에 둔다. 값 하나는 `=`나 `SELECT` 목록, 열 하나는 `IN`, 존재 여부는 `EXISTS`·`NOT EXISTS`, 표는 `FROM` 절이다. 안쪽에 `NULL`이 섞일 수 있으면 `NOT IN` 대신 `NOT EXISTS`를 쓴다.', '서브쿼리는 질문을 부분별로 나눠 읽기 쉽게 하고 1:N 조인의 행 불어남을 피하게 해 준다. 대신 같은 결과를 조인·파생 테이블·CTE로도 쓸 수 있어, 읽는 사람의 이해와 옵티마이저가 고를 계획을 함께 보고 형태를 정한다.',
 '## 핵심
- 서브쿼리는 `SELECT`뿐 아니라 `INSERT`·`UPDATE`·`DELETE` 안에도 들어갈 수 있다. 서브쿼리를 품은 쪽을 바깥 쿼리라고 한다.
- 돌려주는 모양이 값 하나(스칼라), 열 하나, 표 전체 중 무엇이냐에 따라 놓을 수 있는 자리가 다르다. 스칼라는 `=` 비교나 `SELECT` 목록에, 열 하나는 `IN` 뒤에, 표는 `FROM` 절(파생 테이블)에 둔다.
- 바깥 행의 값을 안에서 참조하는 서브쿼리를 상관 서브쿼리라고 한다. `EXISTS (SELECT 1 FROM ... WHERE q.concept_id = c.id)`처럼 바깥 행마다 짝이 있는지 물을 때 쓴다.
- `EXISTS`는 안쪽이 한 행이라도 돌려주는지만 본다. 그래서 안쪽 `SELECT` 목록에 무엇을 적든 결과가 같다.

## 주의
- 스칼라 자리에 둔 서브쿼리가 두 행 이상을 돌려주면 실행 중에 오류가 난다.
- `NOT IN (SELECT ...)`은 안쪽 결과에 `NULL`이 하나라도 있으면 어떤 행도 참이 되지 않아 결과가 비어 버린다. 짝이 없는 행을 찾을 때는 `NOT EXISTS`가 안전하다.
- MySQL은 `UPDATE`·`DELETE`하는 테이블을 같은 문장의 서브쿼리에서 읽는 것을 막는다. 대상 id를 먼저 조회하거나 조인 형태의 `UPDATE`로 바꾼다.',
 '학교 도서관에서 "이번 달에 책을 빌린 학생 이름"을 알고 싶다고 해 볼게요. 먼저 대출 기록에서 학생 번호만 모으고, 그다음 학생 명부에서 그 번호를 가진 이름을 찾으면 돼요. 이 두 단계를 한 문장에 담는 것이 서브쿼리예요. 안쪽 질문(번호 모으기)을 괄호 안에 넣고, 바깥 질문(이름 찾기)이 그 결과를 써요.

바이브노트로 바꾸면 "퀴즈 문항에 한 번이라도 나온 개념 카드"를 고를 때 써요. 문항 표에서 카드 번호를 모으고, 카드 표에서 그 번호의 카드를 고르는 거예요.

조심할 점이 하나 있어요. "나온 적 없는 카드"를 찾으려고 `NOT IN`을 쓰면, 문항 표에 카드 번호가 빈 칸(NULL)인 줄이 하나만 있어도 결과가 통째로 비어 버려요. 빈 칸이 "어떤 번호인지 모름"이라서, 그 번호가 아니라고 확신할 수 없기 때문이에요.

## 용어
- **서브쿼리**: SQL 문장 안에 괄호로 넣은 `SELECT`예요.
- **바깥 쿼리**: 서브쿼리를 품고 있는 문장이에요.
- **IN**: "이 목록 안에 있나?"를 묻는 말이에요.
- **EXISTS**: "짝이 하나라도 있나?"를 묻는 말이에요.
- **스칼라**: 값 딱 하나를 뜻해요. 예: 카드마다 문항 수 하나.', '## 만나는 상황
MyBatis 매퍼에서 "이미 찜한 카드인가"처럼 존재 여부를 볼 때 `EXISTS`, 다른 테이블에서 모은 id로 거를 때 `IN`, 목록의 행마다 개수 하나를 붙일 때 스칼라 서브쿼리를 만난다.

## 고르는 기준
- 존재 여부만 필요: `EXISTS`. 짝이 여럿이어도 바깥 행이 한 번만 나온다.
- 짝이 없는 행: `NOT EXISTS`. 바이브노트 `quiz_questions.concept_id`처럼 `NULL`을 허용하는 컬럼을 안쪽에서 고르면 `NOT IN`은 결과가 비므로 쓰지 않는다.
- 오른쪽 테이블 컬럼도 결과에 보여야 함: 서브쿼리가 아니라 JOIN.
- 집계 결과를 다시 거르거나 여러 컬럼을 붙여야 함: `FROM (SELECT ... GROUP BY ...) AS t` 파생 테이블. 파생 테이블에는 별칭이 꼭 있어야 한다.

## 읽는 순서
1. 괄호 안쪽부터 읽고 "무엇을 돌려주는지(값·열·표)"를 먼저 정한다.
2. 안쪽이 바깥 별칭(`c.id`)을 참조하면 상관 서브쿼리다. 바깥 행 하나마다 안쪽 조건이 그 행 값으로 바뀐다고 읽는다.
3. 바깥 쿼리가 그 결과를 어떤 자리에서 쓰는지 본다.

## 주의
- 스칼라 서브쿼리가 늘 한 행이라는 가정은 고유 제약이나 집계 함수로 보장될 때만 믿는다. 테스트 데이터에서 한 행이었다고 운영에서도 한 행인 것은 아니다.
- JOIN으로 바꿔 쓸 때는 두 방식의 결과 행 수가 같은지 확인한다. 1:N이면 JOIN 쪽에서 바깥 행이 반복된다.', '서브쿼리를 고르는 기준은 "사람이 읽기 쉬운 형태"와 "행이 불어나지 않는 형태"다. 존재 여부를 묻는 질문을 조인으로 쓰면 1:N에서 행이 반복되어 `DISTINCT`로 다시 줄여야 하지만, `EXISTS`로 쓰면 질문이 문장 모양 그대로 드러난다.

## 다른 선택지와 고르는 기준
- JOIN: 오른쪽 컬럼이 결과에 필요할 때. MySQL 8 옵티마이저는 `IN`·`EXISTS` 서브쿼리를 세미조인으로 바꿔 처리하기도 하므로, 성능만 보고 조인으로 고쳐 쓸 필요는 줄었다. 계획은 `EXPLAIN`으로 확인한다.
- CTE(`WITH ... AS (...)`): 같은 중간 결과를 한 문장에서 여러 번 쓰거나, 서브쿼리가 겹겹이 중첩되어 읽기 어려울 때 이름을 붙여 위로 꺼낸다.
- 스칼라 서브쿼리 여러 개 vs 파생 테이블 하나: 행마다 개수를 서너 개 붙이면 서브쿼리가 같은 테이블을 여러 번 읽는다. 한 번 집계한 파생 테이블을 조인하는 편이 읽기도 실행도 단순할 수 있다.

## 실제로 생길 위험
- `NOT IN`은 오늘 `NULL`이 없어서 맞게 동작하다가, 참조 동작이 `SET NULL`인 컬럼에 `NULL`이 처음 생기는 날 결과가 조용히 비어 버린다. 오류가 나지 않아 화면이 빈 것으로만 드러난다.
- 바깥 행이 많은 목록에서 상관 서브쿼리를 쓰면 옵티마이저가 바꿔 주지 못하는 형태일 때 행마다 안쪽을 다시 실행할 수 있다. 목록 쿼리는 운영 규모 데이터로 `EXPLAIN`을 확인하기를 권한다.',
 'CREATE TABLE concepts (id BIGINT PRIMARY KEY, name VARCHAR(100) NOT NULL, category VARCHAR(50) NOT NULL);
CREATE TABLE quiz_questions (id BIGINT PRIMARY KEY, concept_id BIGINT NULL, question VARCHAR(200) NOT NULL);
CREATE TABLE concept_wishes (
  user_id BIGINT NOT NULL, concept_id BIGINT NOT NULL,
  PRIMARY KEY (user_id, concept_id)
);

INSERT INTO concepts VALUES
  (10, ''JOIN'', ''database''), (11, ''인덱스'', ''database''), (12, ''Pinia'', ''vue''), (13, ''useState'', ''react'');
INSERT INTO quiz_questions VALUES
  (100, 10, ''LEFT JOIN 결과는?''), (101, 10, ''ON과 WHERE의 차이는?''),
  (102, 12, ''store는 언제 쓰나?''), (103, NULL, ''카드가 지워진 문항'');
INSERT INTO concept_wishes VALUES (1, 11), (1, 12), (2, 10);

-- IN: 퀴즈에 나온 적 있는 카드 (JOIN, Pinia)
SELECT name FROM concepts
WHERE id IN (SELECT concept_id FROM quiz_questions);

-- EXISTS (상관): 1번 사용자가 찜한 카드
SELECT c.name FROM concepts c
WHERE EXISTS (SELECT 1 FROM concept_wishes w WHERE w.concept_id = c.id AND w.user_id = 1);

-- NOT IN 함정: 103번 문항의 NULL 때문에 결과가 비어 버린다
SELECT name FROM concepts
WHERE id NOT IN (SELECT concept_id FROM quiz_questions);

-- NOT EXISTS: 퀴즈에 한 번도 나오지 않은 카드 (인덱스, useState)
SELECT c.name FROM concepts c
WHERE NOT EXISTS (SELECT 1 FROM quiz_questions q WHERE q.concept_id = c.id);

-- 스칼라 서브쿼리: 카드마다 문항 수 하나
SELECT c.name,
       (SELECT COUNT(*) FROM quiz_questions q WHERE q.concept_id = c.id) AS question_count
FROM concepts c ORDER BY c.id;

-- 파생 테이블: 카테고리별 찜 수를 먼저 구하고 다시 거른다
SELECT t.category, t.wishes
FROM (SELECT c.category, COUNT(*) AS wishes
      FROM concept_wishes w JOIN concepts c ON c.id = w.concept_id
      GROUP BY c.category) AS t
WHERE t.wishes >= 2;

-- 스칼라 자리에 여러 행이 오면 오류다
-- SELECT name FROM concepts WHERE id = (SELECT concept_id FROM quiz_questions WHERE concept_id IS NOT NULL);',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/subqueries.html'),

-- data/seed/concepts/database/transaction-commit-rollback.md
('트랜잭션 기본 (START TRANSACTION·COMMIT·ROLLBACK)', 'database', 'BEGINNER',
 '트랜잭션은 SQL 여러 개를 "전부 반영하거나 전부 취소하는" 한 단위로 묶는 방법이다. START TRANSACTION으로 열고, 모두 성공하면 COMMIT으로 확정하고, 중간에 문제가 생기면 ROLLBACK으로 처음 상태로 되돌린다.',
 '여러 작업을 "전부 하거나, 하나도 안 하거나"로 묶는 상자예요. 상자 안에서 작업하다가 다 잘 되면 COMMIT으로 확정하고, 하나라도 틀어지면 ROLLBACK으로 상자 안의 작업을 모두 없던 일로 만들어요.', '`START TRANSACTION`으로 자동 확정을 멈추고, 이어지는 `INSERT`·`UPDATE`를 `COMMIT`으로 한꺼번에 확정하거나 `ROLLBACK`으로 모두 취소한다. 일부만 되돌리려면 `SAVEPOINT`를 쓰고, 스키마 변경 문장은 묵시적으로 커밋하므로 묶음 밖에서 실행한다.', '트랜잭션 경계를 넓게 잡으면 원자성의 범위는 커지지만 잠금을 쥐는 시간도 길어진다. 경계는 "함께 성공하거나 함께 실패해야 하는 최소 범위"로 잡고, 묵시적 커밋 문장과 외부 호출이 그 안에 섞이지 않게 하는 것이 설계의 핵심이다.',
 '## 핵심
- 아무 설정 없이 연결하면 autocommit이 켜진 상태라, 퀴즈 응시 행을 넣는 `INSERT` 하나도 성공하자마자 확정된다. 이미 확정된 것은 뒤에서 `ROLLBACK`을 불러도 돌아오지 않는다.
- 여러 문장을 한 묶음으로 다루려면 먼저 `START TRANSACTION`(같은 뜻의 `BEGIN`)으로 묶음을 연다. 열린 동안에는 문장마다 확정하지 않고, `COMMIT`이나 `ROLLBACK`으로 묶음을 닫으면 그 연결은 다시 이전의 autocommit 설정대로 움직인다.
- `COMMIT`은 묶음 안의 변경을 영구히 남기고 다른 연결에도 보이게 한다. `ROLLBACK`은 묶음 안의 변경을 모두 버린다.
- `SAVEPOINT 이름`으로 묶음 중간에 표시를 남기면, `ROLLBACK TO SAVEPOINT 이름`으로 그 뒤의 변경만 되돌릴 수 있다.
- 스프링에서는 `@Transactional` 메서드가 이 경계가 된다. 메서드가 정상으로 끝나면 커밋, 런타임 예외로 끝나면 롤백한다.

## 주의
- 문장 하나가 오류로 실패하면 보통 그 문장만 취소되고 트랜잭션은 열린 채로 남는다. 앞 문장까지 취소하려면 `ROLLBACK`을 직접 실행해야 한다. 교착 상태로 실패한 경우는 예외로, InnoDB가 트랜잭션 전체를 롤백한다.
- `CREATE TABLE`·`ALTER TABLE` 같은 스키마 변경 문장과, 진행 중에 다시 실행한 `START TRANSACTION`은 그 전에 열린 트랜잭션을 먼저 커밋해 버린다(묵시적 커밋).
- InnoDB처럼 트랜잭션을 지원하는 저장 엔진의 테이블만 롤백된다.',
 '퀴즈를 다 풀고 "제출"을 눌렀다고 해 볼게요. 바이브노트는 이때 세 가지를 저장해요. 몇 점을 받았는지, 문항마다 무엇을 골랐는지, 틀린 카드를 언제 복습할지요. 그런데 점수만 저장되고 답안 저장에서 문제가 생기면, 점수는 있는데 무엇을 틀렸는지 모르는 이상한 기록이 남아요.

그래서 세 가지 저장을 상자 하나에 넣어요. 상자를 열고(START TRANSACTION) 차례로 저장한 뒤, 모두 잘 되면 상자를 닫아 확정해요(COMMIT). 중간에 하나라도 실패하면 상자 안의 저장을 모두 없던 일로 해요(ROLLBACK). 그러면 "전부 저장됨"이나 "아무것도 저장 안 됨" 둘 중 하나만 남아요.

## 용어
- **트랜잭션**: 함께 성공하거나 함께 취소되어야 하는 작업 묶음이에요.
- **COMMIT**: 묶음 안의 변경을 확정해요. 확정한 뒤에는 되돌릴 수 없어요.
- **ROLLBACK**: 묶음 안의 변경을 모두 되돌려요.
- **autocommit**: 문장 하나가 끝날 때마다 바로 확정하는 설정이에요. MySQL은 처음에 켜져 있어요.
- **SAVEPOINT**: 묶음 중간에 꽂아 두는 책갈피예요. 책갈피 뒤의 작업만 되돌릴 수 있어요.', '## 만나는 상황
퀴즈 제출처럼 테이블 여러 개를 함께 바꾸는 서비스 메서드다. `@Transactional`이 붙은 메서드는 시작할 때 트랜잭션을 열고, 끝날 때 커밋이나 롤백을 실행한다. SQL 클라이언트에서 같은 흐름을 직접 재현해 보면 경계를 이해하기 쉽다.

## 실행 순서
1. `START TRANSACTION`으로 묶음을 연다.
2. `quiz_attempts`에 응시 행을 넣고, `LAST_INSERT_ID()`로 받은 id로 `quiz_answers`에 답안을 넣는다. 아직 다른 연결에는 보이지 않는다.
3. 틀린 문항의 카드로 `review_plans` 행을 넣는다.
4. 모두 성공하면 `COMMIT`, 어느 하나라도 실패하면 `ROLLBACK`.

확정이 마지막에 한 번뿐이라 2·3 어디서 실패해도 앞 저장을 함께 버릴 수 있다.

## 고르는 기준
- 함께 바뀌어야 하는 문장이 둘 이상이면 묶는다. 문장 하나는 autocommit으로 충분하다.
- 묶음의 일부가 실패해도 나머지는 살리고 싶으면 `SAVEPOINT`를 쓴다. 예: 추천 복습 계획 추가가 실패해도 채점 결과는 남긴다.
- 읽기만 하는 묶음은 `START TRANSACTION READ ONLY`로 의도를 드러낼 수 있다.

## 주의
- 오류가 난 문장 뒤에 아무 처리 없이 다음 문장을 실행하면, 실패한 문장만 빠진 채 나머지가 커밋될 수 있다. 실패를 만나면 롤백하도록 코드를 짠다.
- `SET autocommit = 0`은 그 연결에만 적용된다. 커넥션 풀이 연결을 재사용하므로, 바꿨다면 돌려놓는다.', 'MySQL은 "기본은 문장마다 확정, 필요할 때만 묶음"으로 설계되어 있다. 짧은 쓰기가 대부분인 웹 서비스에는 편하지만, 어디까지 묶을지는 개발자가 경계를 직접 선언해야 정해진다.

## 경계를 잡는 기준
- 트랜잭션 안에서 바꾼 행의 잠금은 커밋이나 롤백까지 유지된다. 경계 안에서 LLM 호출이나 외부 API 호출을 기다리면, 그 시간만큼 같은 행을 노리는 요청이 모두 멈춘다. 외부 호출은 경계 밖으로 빼고, 결과를 받은 뒤 짧은 트랜잭션으로 저장한다.
- 경계 안에 묵시적 커밋 문장이 섞이면 "원자적"이라는 가정이 소리 없이 깨진다. 데이터 이전 스크립트에서 `ALTER TABLE`과 `UPDATE`를 한 묶음으로 쓰지 않는다.

## 다른 선택지
- `SAVEPOINT`: 실패해도 되는 부분 작업을 표시해 그 부분만 되돌린다. 스프링의 중첩 전파(`NESTED`)가 이 기능을 쓴다.
- `COMMIT AND CHAIN`: 커밋 직후 같은 설정으로 새 트랜잭션을 바로 연다. 큰 일괄 작업을 구간별로 확정할 때 쓸 수 있다.
- `SET autocommit = 0`: 세션 전체를 묶음 모드로 바꾼다. 커밋을 잊으면 잠금과 언두 기록이 계속 쌓이므로, 애플리케이션에서는 명시적 경계가 더 안전하다.

## 실제로 생길 위험
- 답안 `INSERT`가 중복 키 오류로 취소돼도, 그 문장이 실행 중에 건 행 잠금은 묶음을 닫을 때까지 풀리지 않는다. 서비스가 예외를 삼키고 롤백 없이 연결을 오래 쥐고 있으면 같은 행을 노리는 다른 요청이 그 잠금 앞에서 기다린다.
- 오래 열린 트랜잭션은 InnoDB가 옛 버전 행을 지우지 못하게 만들어 언두 기록이 불어나고, 다른 조회도 느려질 수 있다.',
 'CREATE TABLE quiz_attempts (
  id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL,
  score INT NOT NULL, total INT NOT NULL
);
CREATE TABLE quiz_answers (
  id BIGINT AUTO_INCREMENT PRIMARY KEY, attempt_id BIGINT NOT NULL,
  question_id BIGINT NOT NULL, is_correct BOOLEAN NOT NULL,
  UNIQUE KEY uk_quiz_answers_attempt_question (attempt_id, question_id)
);
CREATE TABLE review_plans (
  id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL,
  concept_id BIGINT NOT NULL, plan_date DATE NOT NULL
);

-- 1) 채점 결과: 응시, 답안, 오답 복습을 한 묶음으로 확정한다
START TRANSACTION;
INSERT INTO quiz_attempts (user_id, score, total) VALUES (1, 1, 2);
SET @attempt = LAST_INSERT_ID();
INSERT INTO quiz_answers (attempt_id, question_id, is_correct) VALUES (@attempt, 100, TRUE), (@attempt, 101, FALSE);
INSERT INTO review_plans (user_id, concept_id, plan_date) VALUES (1, 10, ''2026-12-07'');
COMMIT;

-- 2) 중간에 실패했다고 보고 묶음 전체를 버린다
START TRANSACTION;
INSERT INTO quiz_attempts (user_id, score, total) VALUES (2, 2, 2);
-- (여기서 답안 INSERT가 중복 키 오류로 실패했다고 하자. 그 문장만 취소되고 묶음은 열려 있다)
ROLLBACK;
SELECT COUNT(*) AS attempts FROM quiz_attempts;  -- 1

-- 3) SAVEPOINT: 묶음의 뒷부분만 되돌린다
START TRANSACTION;
INSERT INTO review_plans (user_id, concept_id, plan_date) VALUES (1, 11, ''2026-12-08'');
SAVEPOINT extra_plans;
INSERT INTO review_plans (user_id, concept_id, plan_date) VALUES (1, 12, ''2026-12-09'');
ROLLBACK TO SAVEPOINT extra_plans;  -- 12번 카드 계획만 취소
COMMIT;

-- 4) autocommit을 끄면 COMMIT 전까지 확정되지 않는다 (이 연결에만 적용)
SET autocommit = 0;
UPDATE quiz_attempts SET score = 2 WHERE user_id = 1;
ROLLBACK;
SET autocommit = 1;

-- 5) 묵시적 커밋: CREATE TABLE이 앞의 DELETE를 먼저 확정해 ROLLBACK이 소용없다
START TRANSACTION;
DELETE FROM review_plans WHERE concept_id = 11;
CREATE TABLE review_plans_backup (id BIGINT PRIMARY KEY);
ROLLBACK;

SELECT a.user_id, a.score, r.concept_id
FROM quiz_attempts a LEFT JOIN review_plans r ON r.user_id = a.user_id
ORDER BY r.concept_id;  -- score 1, 10번 카드만 남는다',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/commit.html'),

-- data/seed/concepts/database/upsert.md
('중복 키 처리 (UNIQUE·ON DUPLICATE KEY UPDATE)', 'database', 'JUNIOR',
 'INSERT ... ON DUPLICATE KEY UPDATE는 넣으려는 행의 PRIMARY KEY나 UNIQUE 값이 이미 있으면 새 행을 만드는 대신 그 행을 고친다. "없으면 넣고, 있으면 바꾸기"를 조회 없이 문장 하나로 처리한다.',
 '도장 쿠폰 카드에 도장을 찍을 때, 카드가 없으면 새 카드를 만들고 이미 있으면 그 카드에 도장만 하나 더 찍는 방식이에요. "있나 없나 먼저 찾아보기"를 DB가 알아서 해 줘요.', '매퍼 `<insert>`에 `INSERT ... VALUES (...) AS r ON DUPLICATE KEY UPDATE col = r.col`을 쓰면 고유 키가 겹칠 때 기존 행을 고친다. 겹침 기준은 테이블의 `PRIMARY KEY`·`UNIQUE`이고, 반환값은 삽입 1·갱신 2다.', '조회 후 분기하던 두 단계를 고유 인덱스에 맡긴 한 문장으로 합쳐 동시 요청 사이의 틈을 없앤다. 대신 "같은 행"의 기준이 SQL이 아니라 스키마에 숨어 있어, 나중에 붙인 고유 인덱스 하나가 문장의 동작을 바꿀 수 있다.',
 '## 핵심
- 새 행이 기본 키나 `UNIQUE` 인덱스의 기존 값과 부딪히면, MySQL은 삽입을 멈추고 그 기존 행에 `ON DUPLICATE KEY UPDATE` 뒤의 대입을 실행한다.
- 무엇이 "같은 행"인지는 문장이 아니라 테이블의 고유 제약이 정한다. 바이브노트 추천 이유 캐시라면 `PRIMARY KEY (user_id, concept_id)`가 그 기준이다.
- 넣으려던 새 값은 행 별칭으로 부른다: `VALUES (...) AS r ON DUPLICATE KEY UPDATE reason = r.reason`. 이전 표기 `VALUES(reason)` 함수는 사용 중단 예정이다.
- 영향 행 수는 새로 넣으면 1, 기존 행을 바꾸면 2, 기존 값과 똑같아 바뀐 것이 없으면 0이다.

## 주의
- 매퍼 반환값을 `== 1`로 성공 판정하면 갱신 때 2를 받아 실패로 오해한다. 값이 그대로인 경우의 반환값은 JDBC 연결 옵션에 따라 1로 보고되기도 한다.
- `AUTO_INCREMENT` 컬럼이 있는 테이블은 갱신으로 끝나도 자동 증가 번호가 하나 소비될 수 있어 id에 빈 번호가 생긴다.
- 고유 인덱스가 둘 이상인 테이블에서는 서로 다른 기존 행과 동시에 부딪힐 수 있고, 그때는 그중 한 행만 고친다.',
 '카페 도장 쿠폰을 떠올려 보세요. 처음 온 손님이면 새 쿠폰 카드를 만들어 도장 하나를 찍고, 이미 카드가 있는 손님이면 그 카드에 도장을 하나 더 찍어요. 손님마다 카드는 딱 한 장이어야 하지요.

DB에서도 이런 일이 많아요. 바이브노트에서 "사용자마다, 날짜마다 푼 문제 수 한 줄"을 저장한다면, 그날 처음 푼 문제면 새 줄을 만들고 이미 줄이 있으면 숫자만 올려야 해요. ON DUPLICATE KEY UPDATE는 이 판단을 한 문장으로 해 줘요.

DB가 "이미 있다"를 판단하는 기준은 "겹치면 안 된다"고 정해 둔 컬럼이에요. 사용자 번호와 날짜를 묶어 겹치지 않게 정해 두면, 같은 사용자의 같은 날짜 줄이 또 들어오려 할 때 새 줄 대신 기존 줄을 고쳐요.

## 용어
- **UNIQUE**: 이 컬럼(또는 컬럼 묶음)에 같은 값이 두 번 들어갈 수 없다는 규칙이에요.
- **중복 키**: 그 규칙에 걸리는, 이미 있는 값이에요.
- **업서트(upsert)**: update와 insert를 합친 말로, 있으면 고치고 없으면 넣는 동작이에요.
- **영향 행 수**: 문장 하나가 몇 줄을 바꿨는지 DB가 알려 주는 숫자예요.', '## 어디서 만나나
추천 이유 캐시, 날짜별 학습 통계, 사용자 설정처럼 "조합마다 한 줄"인 데이터를 저장하는 서비스다. `selectOne()`으로 있는지 보고 `insert()`나 `update()`로 나누는 코드를 이 문장 하나로 바꿀 수 있다.

## 순서
1. 고유 제약부터 건다: `PRIMARY KEY (user_id, study_date)`. 제약이 없으면 부딪힐 일이 없어 매번 새 행이 쌓인다.
2. 매퍼 `<insert>`에 문장을 쓴다. 누적이면 `VALUES (#{userId}, #{date}, 1) AS n(uid, d, add_solved) ON DUPLICATE KEY UPDATE solved = solved + add_solved`처럼 쓴다.
3. 서비스는 이 매퍼 메서드 하나만 부른다. 처음이면 삽입, 이미 있으면 누적이 DB 안에서 정해진다.
4. 어느 쪽이었는지 알아야 하면 반환값(1 또는 2)을 본다.

판단을 DB에 맡겨야 "있는지 확인"과 "쓰기" 사이에 다른 요청이 끼어들 틈이 사라진다. 조회 후 분기 코드는 두 요청이 동시에 "없음"을 보고 둘 다 삽입을 시도할 수 있다.

## 주의
- `AS n(uid, d, add_solved)`처럼 새 값에 테이블과 다른 컬럼 이름을 붙이면, 대입식에서 `solved`는 기존 값, `add_solved`는 새 값이라는 구분이 분명해진다.
- `UPDATE` 절에 적지 않은 컬럼은 기존 값을 그대로 유지한다. 갱신 시각처럼 같이 바꿔야 할 컬럼은 빠짐없이 적는다.', '이 문장은 "이미 있는가"의 판단을 애플리케이션에서 고유 인덱스로 옮긴다. 판단과 쓰기가 한 문장 안에서 끝나므로 동시 요청 사이에 경쟁이 생기지 않는다. 대가는 기준이 SQL에 드러나지 않는다는 점이다. 나중에 누가 같은 테이블에 고유 인덱스를 하나 더 걸면, 같은 문장이 그 새 키의 충돌에도 갱신으로 반응한다.

## 다른 선택지와 고르는 기준
- `INSERT IGNORE`: 겹치면 아무것도 하지 않으면 될 때(찜 추가) 짧다. 다만 중복 키뿐 아니라 값 잘림 같은 다른 오류도 경고로 바꿔 넘기므로, 데이터 검증을 기대하는 저장에는 쓰지 않는다.
- `REPLACE`: 겹치는 기존 행을 지우고 새로 넣는다. 적지 않은 컬럼이 기본값으로 돌아가고, 자동 증가 id가 바뀌며, 외래 키 참조 동작이 걸린 자식 행이 함께 지워질 수 있다. "고치기"를 원하면 맞지 않는다.
- 조회 후 분기 + 고유 제약: 갱신 전에 복잡한 비즈니스 판단이 필요하면 이 방식을 쓰고, 동시 삽입 때 나는 중복 키 예외를 잡아 다시 조회한다.

## 실제로 생길 위험
- 부딪힌 기존 행에 잠금이 걸리므로, 같은 키로 요청이 몰리면 그 행에서 대기가 생기고 여러 행을 한 번에 업서트할 때는 순서에 따라 교착 상태가 날 수 있다. 여러 행이면 키 순서로 정렬해 보내기를 권한다.
- 자동 증가 번호 소비는 갱신이 대부분인 테이블에서 id를 빠르게 늘린다. 조합 자체가 키인 테이블이라면 별도 `AUTO_INCREMENT` id를 두지 않는 편이 낫다.',
 '-- 추천 이유 캐시: 사용자 × 카드마다 한 줄
CREATE TABLE recommendation_reasons (
  user_id      BIGINT NOT NULL,
  concept_id   BIGINT NOT NULL,
  reason       VARCHAR(300) NOT NULL,
  refreshed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id, concept_id)
);
-- 날짜별 학습 통계: 사용자 × 날짜마다 한 줄
CREATE TABLE study_stats (
  user_id    BIGINT NOT NULL,
  study_date DATE NOT NULL,
  solved     INT NOT NULL,
  correct    INT NOT NULL,
  PRIMARY KEY (user_id, study_date)
);

-- 처음: 행이 없으니 삽입 (영향 행 수 1)
INSERT INTO recommendation_reasons (user_id, concept_id, reason, refreshed_at)
VALUES (1, 10, ''최근 퀴즈에서 JOIN 문항을 틀렸어요'', ''2026-12-05 09:00:00'') AS r
ON DUPLICATE KEY UPDATE reason = r.reason, refreshed_at = r.refreshed_at;

-- 같은 키로 다시: 기존 행의 이유와 시각만 바뀐다 (영향 행 수 2)
INSERT INTO recommendation_reasons (user_id, concept_id, reason, refreshed_at)
VALUES (1, 10, ''찜한 인덱스 카드와 이어지는 개념이에요'', ''2026-12-06 09:00:00'') AS r
ON DUPLICATE KEY UPDATE reason = r.reason, refreshed_at = r.refreshed_at;
SELECT ROW_COUNT() AS affected;

-- 누적: 새 값에 다른 이름을 붙여 기존 값과 구분한다. 여러 행도 한 번에
INSERT INTO study_stats (user_id, study_date, solved, correct)
VALUES (1, ''2026-12-06'', 1, 1), (2, ''2026-12-06'', 3, 2), (1, ''2026-12-06'', 2, 1)
  AS n(uid, d, add_solved, add_correct)
ON DUPLICATE KEY UPDATE solved = solved + add_solved, correct = correct + add_correct;
SELECT user_id, study_date, solved, correct FROM study_stats ORDER BY user_id;  -- 1번: 3, 2

-- REPLACE는 지우고 다시 넣는다: 적지 않은 refreshed_at이 기본값(지금 시각)으로 돌아간다
REPLACE INTO recommendation_reasons (user_id, concept_id, reason)
VALUES (1, 10, ''REPLACE로 덮어쓴 이유'');
SELECT reason, refreshed_at FROM recommendation_reasons;',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/insert-on-duplicate.html'),

-- data/seed/concepts/database/user-privileges.md
('DB 계정과 최소 권한 (GRANT)', 'database', 'JUNIOR',
 'GRANT는 DB 계정이 어떤 범위(서버 전체·DB·테이블·컬럼)에서 무슨 작업을 할 수 있는지 허가하고, REVOKE는 그 허가를 거둔다. 계정마다 꼭 필요한 권한만 주면 비밀번호가 새어도 피해가 그 범위에 머문다.',
 'DB 계정마다 "읽기만", "읽고 쓰기", "표 만들기까지"처럼 할 수 있는 일을 정해 주는 열쇠 꾸러미예요. 필요한 열쇠만 주면 꾸러미를 잃어버려도 열리는 문이 적어요.', '`GRANT SELECT, INSERT, UPDATE, DELETE ON vibenote.* TO ''vn_app''@''10.0.%''`는 DB 하나의 데이터 읽기·쓰기만 허용한다. 범위는 `*.*`·`db.*`·`db.tbl`·컬럼 목록으로 좁히고, 묶음은 역할로 관리하며, `REVOKE ... FROM`으로 거둔다.', '권한을 계정·범위별로 쪼개면 침해 때 피해 범위가 줄어든다. 대신 권한이 범위별로 더해지기만 하는 모델이라 "넓게 주고 일부 막기"가 기본으로는 안 되므로, 좁게 시작하고 역할로 묶어 계정 수가 늘어나는 관리 부담을 줄인다.',
 '## 핵심
- 순서는 계정 먼저, 권한은 그다음이다. `CREATE USER`로 계정을 만들고 `GRANT 권한 ON 범위 TO 계정`으로 허가를 붙인다. MySQL 8에서는 `GRANT`가 없는 계정을 대신 만들어 주지 않는다.
- 계정 이름은 `''이름''@''접속 위치''` 두 부분이다. 같은 이름이라도 접속 위치가 다르면 다른 계정이고, 위치를 생략하면 어디서나 접속하는 `''%''`가 된다.
- 범위는 `ON` 뒤 표기로 정한다. `*.*`는 서버 전체, `vibenote.*`는 DB 하나, `vibenote.users`는 테이블 하나이고, `SELECT (id, nickname)`처럼 권한 뒤에 컬럼을 적으면 컬럼 단위다.
- 역할(role)은 권한 묶음에 이름을 붙인 것이다. 역할에 권한을 주고 계정에 역할을 주면, 역할을 고칠 때 그 역할을 가진 계정 모두에 반영된다.
- 결과는 `SHOW GRANTS FOR 계정`으로 확인한다.

## 주의
- 계정의 실제 권한은 여러 범위에서 받은 권한을 모두 더한 것이다. 서버 전체에 준 권한은 DB 단위에서 빼려 해도 기본 설정으로는 빠지지 않으므로, 앱 계정에는 처음부터 DB 단위로 준다.
- `ALL PRIVILEGES ON vibenote.*`에는 `DROP`도 들어 있다. 필요한 권한을 하나씩 나열하기를 권한다.
- 테이블을 지워도 그 테이블에 준 권한 기록은 남는다. 같은 이름으로 다시 만들면 옛 권한이 그대로 살아난다.',
 '학교 열쇠 꾸러미를 떠올려 보세요. 방과후 강사 선생님은 강의실 열쇠만, 행정실 선생님은 행정실과 창고 열쇠까지, 교장 선생님은 모든 열쇠를 가져요. 모두에게 전체 열쇠를 주면 편하지만, 한 꾸러미만 잃어버려도 학교 전체가 열려요.

DB 계정도 같아요. 바이브노트 서버가 평소 하는 일은 데이터를 읽고 쓰는 것뿐이에요. 그러니 서버가 쓰는 계정에는 읽기·쓰기 열쇠만 주고, 표를 만들거나 지우는 열쇠는 따로 둔 계정에만 주는 거예요. 열쇠를 주는 명령이 `GRANT`, 돌려받는 명령이 `REVOKE`예요.

## 용어
- **계정**: DB에 접속할 때 쓰는 이름이에요. `''이름''@''접속 위치''`처럼 적어요.
- **권한**: `SELECT`(읽기), `INSERT`(추가), `UPDATE`(수정), `DELETE`(삭제), `CREATE`·`DROP`(표 만들기·지우기) 같은 허가예요.
- **역할**: 권한 여러 개를 하나로 묶어 이름 붙인 꾸러미예요.
- **최소 권한**: 맡은 일에 꼭 필요한 권한만 주는 원칙이에요.

혼자 개발할 때는 관리자 계정 하나로 다 하기 쉬워요. 서버에 올릴 때 계정을 나누는 이유가 여기에 있어요.', '## 만나는 상황
배포 환경의 DB를 준비하면서 애플리케이션 계정을 만들 때다. 바이브노트처럼 Flyway가 시작할 때 스키마를 바꾸는 구조라면, 평소 요청 처리(데이터 읽기·쓰기)와 마이그레이션(테이블 생성·변경)에 필요한 권한이 다르다. 스프링 부트는 `spring.flyway.user`로 마이그레이션 전용 계정을 따로 지정할 수 있다.

## 순서
1. 관리 계정으로 역할을 만들고 권한을 붙인다: 읽기·쓰기용, 스키마 변경용, 통계 조회용.
2. 계정을 만들면서 `DEFAULT ROLE`로 기본 역할을 지정한다. 역할은 부여만으로는 켜지지 않고, 기본 역할로 정하거나 접속 뒤 `SET ROLE`로 켜야 쓰인다.
3. `SHOW GRANTS FOR 계정 USING 역할`로 역할까지 펼친 실제 권한을 확인한다.
4. 앱 설정(`spring.datasource.username`)에는 읽기·쓰기 계정만 넣는다.

## 고르는 기준
- 앱 계정: `vibenote.*`의 `SELECT`·`INSERT`·`UPDATE`·`DELETE`.
- 마이그레이션 계정: 거기에 `CREATE`·`ALTER`·`DROP`·`INDEX`·`REFERENCES`.
- 통계·리포트 계정: 필요한 테이블의 `SELECT`, 이메일 같은 민감 컬럼이 있는 테이블은 컬럼 단위 `SELECT`.
- 접속 위치를 알면 `''%''` 대신 `''10.0.%''`처럼 좁힌다.

## 주의
- 권한 관리 스크립트에 비밀번호를 그대로 적지 않는다. `GRANT`·`CREATE USER` 문장은 클라이언트 기록이나 로그에 남을 수 있다.
- 퇴사자나 유출이 의심되는 계정은 지우기 전에 `ALTER USER ... ACCOUNT LOCK`으로 바로 막을 수 있다.', 'MySQL은 권한을 범위별(전역·DB·테이블·컬럼·루틴) 표에 따로 저장하고, 요청마다 이 범위들을 더해 허용 여부를 정한다. 빼기가 없는 모델이므로 처음부터 좁게 주고 필요할 때 더하는 방향이 맞다.

## 다른 선택지와 고르는 기준
- 역할로 묶기: 계정이 늘어도 권한 정의는 역할 몇 개에 모인다. 대신 역할 활성화 규칙(기본 역할, `activate_all_roles_on_login`)을 모르면 "권한을 줬는데 안 된다"는 문제가 생긴다.
- 부분 회수(`partial_revokes`): 켜 두면 전역 권한을 준 뒤 특정 DB만 `REVOKE`할 수 있다. 거의 모든 DB를 다루는 운영 계정에 맞고, 앱 계정은 DB 단위 부여가 더 단순하다.
- 마이그레이션을 배포 파이프라인에서만 실행: 앱 계정은 스키마 권한이 아예 없어지므로, 앱이 뚫려도 테이블을 지울 수 없다. 대신 배포 단계가 하나 늘어난다.

## 실제로 생길 위험
- DB 단위 부여에서 DB 이름의 `_`·`%`는 와일드카드로 해석된다. `vibenote_dev.*`에 준 권한이 `vibenoteXdev` 같은 이름에도 맞을 수 있으므로 `vibenote\\_dev`처럼 이스케이프한다. 바이브노트의 시드 예제 검사도 `seed\\_check\\_%` 패턴으로 검사용 스키마에만 권한을 준다. 다만 MySQL 8.4는 DB 단위 부여의 와일드카드 해석 자체를 사용 중단 예정으로 두었으므로, 새로 짜는 권한은 정확한 DB 이름으로 주는 편이 오래간다.
- 테이블을 지우고 같은 이름으로 다시 만들면 남아 있던 옛 권한이 그대로 적용된다. 정리할 때 권한도 `REVOKE`로 함께 정리한다.',
 '-- 관리 계정으로 한 번 실행한다 (비밀번호 자리는 배포 비밀값으로 채운다)
CREATE ROLE ''vibenote_rw'', ''vibenote_ddl'', ''vibenote_stats'';
GRANT SELECT, INSERT, UPDATE, DELETE ON vibenote.* TO ''vibenote_rw'';
GRANT CREATE, ALTER, DROP, INDEX, REFERENCES ON vibenote.* TO ''vibenote_ddl'';
GRANT SELECT ON vibenote.concepts TO ''vibenote_stats'';
GRANT SELECT (id, nickname, level) ON vibenote.users TO ''vibenote_stats'';

-- 앱 서버는 사설망 대역에서만 접속하도록 접속 위치를 좁힌다
CREATE USER ''vn_app''@''10.0.%'' IDENTIFIED BY ''<APP_DB_PASSWORD>'' DEFAULT ROLE ''vibenote_rw'';
CREATE USER ''vn_flyway''@''10.0.%'' IDENTIFIED BY ''<FLYWAY_DB_PASSWORD>'' DEFAULT ROLE ''vibenote_rw'', ''vibenote_ddl'';
CREATE USER ''vn_stats''@''%'' IDENTIFIED BY ''<STATS_DB_PASSWORD>'' DEFAULT ROLE ''vibenote_stats'';

-- 역할에서 거두면 그 역할을 가진 모든 계정에 반영된다
REVOKE DELETE ON vibenote.* FROM ''vibenote_rw'';

-- 역할까지 펼친 실제 권한 확인
SHOW GRANTS FOR ''vn_app''@''10.0.%'' USING ''vibenote_rw'';

-- 유출이 의심되면 지우기 전에 먼저 막는다
ALTER USER ''vn_stats''@''%'' ACCOUNT LOCK;

-- 지금 접속한 계정, 켜진 역할, 가진 권한 확인 (권한을 바꾸지 않는 문장)
SELECT CURRENT_USER(), CURRENT_ROLE();
SHOW GRANTS;',
 'PUBLISHED', 'SEED', 'https://dev.mysql.com/doc/refman/8.4/en/grant.html'),

-- ───────────── javascript ─────────────

-- data/seed/concepts/javascript/array-methods.md
('배열 메서드 (map·filter·reduce)', 'javascript', 'BEGINNER',
 '배열 메서드는 반복문을 직접 쓰지 않고 요소마다 할 일을 함수로 넘겨 목록을 다루는 방법이다. `map`은 바꾼 값들로, `filter`는 조건을 통과한 요소로 새 배열을 만들고, `reduce`는 요소들을 값 하나로 합친다.',
 '배열 메서드는 줄 선 학생들에게 같은 지시를 한 번에 내리는 선생님 같아요. `map`은 "각자 이름표를 바꿔 달아", `filter`는 "통과한 사람만 남아", `reduce`는 "점수를 다 더해서 하나로 알려 줘"예요.', '`map(fn)`과 `filter(fn)`은 새 배열을 반환해 이어 쓸 수 있고, `reduce(fn, 시작값)`은 콜백이 마지막에 돌려준 누산기를 반환한다. 원본을 바꾸는 `sort`·`reverse`와 사본을 돌려주는 `toSorted`·`toReversed`를 구분해서 쓴다.', '반복 메서드는 "어떻게 도는가"를 숨기고 "요소마다 무엇을 하나"만 드러내 의도를 이름으로 읽히게 한다. 대신 한 객체 안에 원본을 바꾸는 메서드가 섞여 있고, `reduce`는 무엇이든 만들 수 있는 만큼 읽기 어려워지기 쉽다.',
 '## 핵심
- 세 메서드 모두 넘겨받은 함수(콜백)를 요소 순서대로 부른다. 콜백은 요소, 인덱스, 배열 자신을 인자로 받는다.
- `map`의 결과 배열은 원래 배열과 길이가 같다. `filter`의 결과는 같거나 짧다. 둘 다 원래 배열을 바꾸지 않는다.
- `reduce`는 앞 콜백이 돌려준 값을 다음 콜백의 첫 인자(누산기)로 넘긴다. 두 번째 인자로 시작값을 줄 수 있다.
- 시작값을 생략하면 첫 요소가 누산기가 되고 둘째 요소부터 콜백이 불린다. 이때 빈 배열이면 `TypeError`가 난다.
- `forEach`는 콜백을 부르기만 하고 결과로 `undefined`를 돌려준다. 결과 배열이 필요하면 `map`을 쓴다.

## 주의
- 같은 배열 메서드라도 `sort`·`reverse`·`splice`·`push`는 원래 배열을 직접 바꾼다. 원본을 지키려면 `toSorted`·`toReversed`·`toSpliced`처럼 사본을 돌려주는 메서드를 쓴다.
- 비어 있는 칸이 있는 배열(희소 배열)에서는 `map`·`filter`·`forEach`가 빈 칸에 콜백을 부르지 않는다. `map`의 결과에는 그 칸이 빈 채로 남는다.',
 '퀴즈를 푼 기록이 배열에 들어 있다고 해 볼게요. 기록 하나하나에는 개념 이름과 맞았는지 여부가 있어요.

- 틀린 문제만 다시 보고 싶다면 `filter`로 "틀린 것만 남아"라고 지시해요. 결과는 새 배열이라 원래 기록은 그대로예요.
- 남은 기록에서 개념 이름만 뽑아 목록으로 보여 주려면 `map`으로 "이름만 꺼내"라고 지시해요.
- 맞은 개수를 세고 싶다면 `reduce`로 "하나씩 보면서 맞았으면 1씩 더해"라고 지시해요. 처음 숫자로 `0`을 꼭 알려 줘요.

이렇게 쓰면 `for` 반복문과 빈 배열을 직접 만들지 않아도 돼서 "무엇을 하려는지"가 코드에 바로 보여요.

## 용어
- 배열: 값 여러 개를 순서대로 담은 목록이에요. 각 칸의 번호를 인덱스라고 하고 0부터 세요.
- 콜백: 메서드에 넘겨 두면 메서드가 요소마다 대신 불러 주는 함수예요.
- 누산기: `reduce`가 지금까지 모은 중간 결과예요.
- 원본을 바꾼다: 새 배열을 만들지 않고 원래 배열의 내용을 직접 고친다는 뜻이에요.

## 언제 보게 되나
서버에서 받은 목록을 화면에 그리기 직전에 거의 늘 보여요. Vue 화면에서 `v-for`로 돌릴 목록을 `computed` 안에서 `filter`·`map`으로 만들어 두는 식이에요.', '## 핵심
- `find`는 조건에 맞는 첫 요소 하나(없으면 `undefined`), `findIndex`는 그 인덱스(없으면 -1)를 돌려준다. 하나만 필요하면 `filter(...)[0]`보다 의도가 분명하다.
- `some`은 콜백이 한 번이라도 참을 돌려주면, `every`는 모든 요소에서 참이면 `true`다. 둘 다 답이 정해지는 순간 순회를 멈춘다.
- `includes(값)`는 콜백 없이 값이 있는지만 본다. `NaN`도 찾을 수 있다.
- `flatMap(fn)`은 콜백이 돌려준 배열을 한 단계 펼쳐서 이어 붙인다.

## 순서
`reduce((acc, cur) => ..., 0)`이 `[3, 5]`를 돌 때:
1. 첫 호출: `acc`는 시작값 `0`, `cur`는 `3`이다.
2. 콜백이 돌려준 값이 두 번째 호출의 `acc`가 되고 `cur`는 `5`다.
3. 더 볼 요소가 없으면 마지막 반환값이 `reduce`의 결과가 된다.

시작값이 누산기의 모양을 정하므로, 객체 배열에서 숫자 하나를 모을 때는 `0`을, 묶음을 만들 때는 `{}`를 준다. 생략하면 첫 요소인 객체가 누산기가 되어 숫자 덧셈이 문자열 이어 붙이기로 바뀔 수 있다.

## 주의
- 콜백을 `{ }` 블록으로 쓰면 `return`을 적어야 한다. 빠뜨리면 `map`의 결과가 `undefined`로 채워지고, `reduce`의 다음 누산기가 `undefined`가 된다.
- `sort()`는 비교 함수가 없으면 요소를 문자열로 바꿔 비교한다. 숫자는 `(a, b) => a - b`처럼 비교 함수를 준다.', '## 설계 의도
반복을 메서드 안에 넣으면 호출하는 쪽에는 변환·선별·집계라는 의도만 남는다. `map → filter → reduce` 사슬은 단계마다 결과가 새 배열이고 원본을 건드리지 않으므로, 중간값을 따로 떼어 테스트하기 쉽고 원본을 다른 곳에서 함께 쓰고 있어도 안전하다.

## 대가
- 사슬의 단계마다 중간 배열이 하나씩 생긴다. 요소가 아주 많고 단계가 길면 반복문 하나로 합치는 편이 메모리를 덜 쓴다.
- `reduce`는 누산기에 무엇이든 담을 수 있어서, 분기와 변경이 섞이면 한눈에 읽히지 않는다. 합계·최댓값처럼 "하나로 모으기"가 분명할 때 쓰기를 권한다.

## 다른 선택지
- 묶기: `reduce`로 객체를 쌓는 대신 `Object.groupBy(배열, 키함수)`를 쓸 수 있다. 키가 문자열이 아니어도 되면 `Map.groupBy`가 `Map`으로 묶는다.
- 원본 보존: `[...arr].sort()`처럼 복사한 뒤 정렬하던 코드는 `toSorted()`로 바꿀 수 있다.
- 중간에 멈춰야 하는 순회: `forEach`는 `break`가 없으므로 `for...of`나 `some`·`find`를 쓴다.

## 위험
`sort`의 비교 함수는 어떤 순서로 몇 번 불릴지 정해져 있지 않다. 비교 함수 안에서 카운터를 올리거나 외부 상태를 바꾸면 실행 환경마다 결과가 달라질 수 있으니 순수한 비교만 넣는다.',
 'const attempts = [
  { concept: "클로저", correct: false, score: 0 },
  { concept: "이벤트 루프", correct: true, score: 10 },
  { concept: "클로저", correct: true, score: 10 },
  { concept: "JSON", correct: false, score: 0 },
];

// filter + map: 틀린 문제의 개념 이름만
const wrongConcepts = attempts.filter((a) => !a.correct).map((a) => a.concept);
console.log(wrongConcepts); // [ ''클로저'', ''JSON'' ]

// reduce: 맞은 개수 (시작값 0)
const correctCount = attempts.reduce((acc, a) => acc + (a.correct ? 1 : 0), 0);
console.log(correctCount); // 2

// reduce: 개념별 점수 합계 (시작값 {})
const scoreByConcept = attempts.reduce((acc, a) => {
  acc[a.concept] = (acc[a.concept] ?? 0) + a.score;
  return acc; // 빠뜨리면 다음 acc가 undefined
}, {});
console.log(scoreByConcept); // { ''클로저'': 10, ''이벤트 루프'': 10, JSON: 0 }

// find·some·every
console.log(attempts.find((a) => a.concept === "JSON").score); // 0
console.log(attempts.some((a) => a.correct)); // true
console.log(attempts.every((a) => a.correct)); // false

// sort는 원본을 바꾸고, toSorted는 사본을 돌려준다
const scores = [10, 9, 100];
console.log(scores.toSorted()); // [ 10, 100, 9 ] (문자열 비교)
console.log(scores.toSorted((x, y) => x - y)); // [ 9, 10, 100 ]
console.log(scores); // [ 10, 9, 100 ] (그대로)

// 빈 배열 + 시작값 없음은 오류
try {
  [].reduce((x, y) => x + y);
} catch (e) {
  console.log(e.name); // TypeError
}',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Indexed_collections'),

-- data/seed/concepts/javascript/class-syntax.md
('JavaScript 클래스 문법', 'javascript', 'JUNIOR',
 '클래스는 객체가 가질 데이터(필드)와 동작(메서드)을 한 블록에 적어 두고 `new`로 같은 구조의 객체를 찍어 내는 문법이다. 내부적으로는 프로토타입 상속 위에서 동작하며 `#` 비공개 필드, `static` 멤버, `extends` 상속을 함께 제공한다.',
 '클래스는 시험지 양식 같아요. 양식(클래스)을 한 번 만들어 두면 `new`를 쓸 때마다 같은 칸을 가진 새 시험지(객체)가 나오고, 칸에 적는 내용은 시험지마다 달라요.', '`class` 본문에 공개 필드·`#` 비공개 필드·메서드·`get`/`set` 접근자·`static` 멤버를 선언하고, `constructor`로 인스턴스를 초기화한다. `extends`로 물려받으며 파생 `constructor`는 `this`보다 `super()`를 먼저 부른다.', '클래스는 프로토타입 상속을 읽기 쉬운 선언 문법으로 정리한 것이고, `#` 필드는 언어 차원의 진짜 은닉을 준다. 그 대가로 은닉한 값은 테스트·디버깅에서도 공개 메서드로만 볼 수 있고, 상속 계층이 깊어질수록 바꾸기 어려워진다.',
 '## 핵심
- `new 클래스이름(...)`을 실행하면 빈 인스턴스가 만들어지고 필드 초깃값이 채워진 뒤 `constructor`가 돈다. `constructor` 안의 `this`가 그 인스턴스다.
- 클래스 본문에 적은 메서드는 인스턴스마다 복사되지 않고 프로토타입 한 곳에 있어 모든 인스턴스가 함께 쓴다.
- `get 이름()`·`set 이름(v)` 접근자는 메서드를 속성처럼 읽고 쓰게 한다. 계산값이나 대입 검증에 쓴다.
- 이름이 `#`으로 시작하는 필드·메서드는 그 클래스 본문 안에서만 쓸 수 있다. 밖에서 쓰면 코드를 실행하기 전에 문법 오류가 난다.
- `static`이 붙은 멤버는 인스턴스가 아니라 클래스 자신에 붙는다.
- 클래스를 `new` 없이 함수처럼 부르면 `TypeError`가 난다.

## 주의
- 파생 클래스 `constructor`에서는 `super(...)`를 부르기 전에 `this`를 쓸 수 없다. 쓰면 `ReferenceError`다.
- getter만 있는 속성에 값을 넣으면 엄격 모드(모듈과 클래스 본문 포함)에서는 `TypeError`, 엄격 모드가 아니면 조용히 무시된다.',
 '퀴즈 화면을 만든다고 해 볼게요. 퀴즈를 풀 때마다 "어떤 개념인지", "몇 문제 맞혔는지" 같은 같은 칸이 필요해요. 이 칸들과 "답을 기록한다" 같은 동작을 한 번에 적어 둔 양식이 클래스예요.

`new QuizSession("클로저")`라고 쓰면 양식대로 새 퀴즈 기록 하나가 만들어져요. 이때 `constructor`가 먼저 실행돼서 받은 개념 이름을 이 기록에 적어 둬요. 기록을 여러 개 만들어도 서로 섞이지 않아요.

답안 목록처럼 밖에서 함부로 고치면 안 되는 칸은 이름 앞에 `#`을 붙여요. 그러면 클래스 안의 코드만 그 칸을 만질 수 있고, 바깥에서는 `answer()` 같은 정해진 방법으로만 바꿀 수 있어요.

## 용어
- 클래스: 객체를 만드는 양식이에요.
- 인스턴스: 클래스로 만든 객체 하나하나예요.
- 필드: 인스턴스가 가진 값을 담는 칸이에요.
- 메서드: 클래스 안에 적은 함수예요. 인스턴스의 동작이 돼요.
- `constructor`: 인스턴스를 만들 때 맨 처음 한 번 실행되는 준비 함수예요.
- `this`: 지금 다루는 바로 그 인스턴스를 가리키는 말이에요.
- 상속: 이미 있는 클래스를 바탕으로 기능을 더한 새 클래스를 만드는 것이에요.

## 언제 보게 되나
에러 종류를 나누려고 `class ApiError extends Error`처럼 쓰는 코드, API 호출을 한데 묶은 서비스 객체, 프론트엔드 상태를 다루는 객체에서 만나게 돼요.', '## 핵심
- 필드 선언(`status = "READY"`)은 인자와 상관없는 초깃값에 쓰고, 인자로 받는 값은 `constructor`에서 `this`에 넣는다. 비공개 필드는 본문에 먼저 선언해야 쓸 수 있다.
- `#필드 in 값`은 그 값이 이 클래스로 만든 객체인지 오류 없이 확인한다. 다른 객체의 비공개 필드를 읽기 전에 거르는 데 쓴다.
- 같은 클래스 안이라면 다른 인스턴스의 비공개 필드도 읽을 수 있다.
- `static` 메서드 안의 `this`는 호출한 클래스다. `new this(...)`로 만들면 파생 클래스에서 불렀을 때 파생 클래스 인스턴스가 나온다.

## 순서
`new TimedQuizSession("JSON", 30)`을 실행하면:
1. 파생 클래스 `constructor`가 시작된다. 아직 `this`는 준비되지 않았다.
2. `super("JSON")`이 부모 `constructor`를 실행한다. 이때 부모 필드(`#answers`, `status`)가 채워지고 `this`가 생긴다.
3. 이어서 파생 클래스의 필드(`#limitSec`)가 초기화된다.
4. `super` 뒤의 코드가 `this.#limitSec = 30`을 실행하고, 끝나면 그 인스턴스가 `new`의 결과가 된다.

`this`가 부모 쪽에서 만들어지기 때문에, 언어가 `super()` 이전의 `this` 사용을 막는다.

## 주의
- 메서드를 `constructor` 안에서 `this.summary = function () {}`로 만들면 인스턴스마다 함수가 새로 생긴다. 공유할 동작은 본문에 메서드로 둔다.
- 메서드를 이벤트 핸들러로 떼어 넘기면 `this`가 사라진다. 화살표 함수로 감싸거나 `bind`로 묶는다.', '## 설계 의도
클래스는 새 객체 모델이 아니다. 메서드는 여전히 프로토타입에 붙고, 클래스로 쓴 코드는 생성자 함수와 프로토타입으로 바꿔 쓸 수 있다. 문법만 다른 객체지향 언어 사용자에게 익숙하게 맞춰 계층 구조를 선언적으로 읽히게 했다.

`#` 필드는 이름이 문법에 박혀 있어 엔진이 실행 전에 모든 사용처를 확인할 수 있다. 그래서 바깥 접근이 런타임 우회 없이 막히고, 공개 메서드의 동작만 지키면 내부 필드를 바꿔도 사용하는 쪽이 깨지지 않는다.

## 대가
- 은닉이 강한 만큼 테스트에서 내부 상태를 직접 확인할 수 없다. 공개 getter나 결과 메서드로 검증할 수 있게 설계해 둔다.
- `extends` 계층이 깊어지면 부모를 바꿀 때 영향 범위를 가늠하기 어렵다. 공통 기능이 두세 클래스에만 필요하면 상속보다 함수나 객체를 넘겨 조합하는 편이 바꾸기 쉽다.

## 다른 선택지
- 팩토리 함수 + 클로저: `createQuizSession()`이 객체를 돌려주고 비공개 값은 함수 지역 변수로 둔다. `this` 문제가 없지만 메서드를 인스턴스마다 새로 만든다.
- 평범한 객체 + 모듈 함수: 상태가 단순한 데이터라면 클래스 없이 객체와 그것을 받는 함수로도 충분하고, JSON으로 주고받을 때 변환이 필요 없다.

## 위험
AI가 만든 코드에서 `constructor` 끝에 `return { ... }`가 보이면 의심한다. 객체를 돌려주는 순간 `new`는 그 객체를 내놓으므로, 그때까지 `this`에 채운 필드와 프로토타입 메서드가 모두 사라진 엉뚱한 결과가 나온다. 다른 모양의 객체가 필요하면 `static` 팩토리 메서드(예제의 `fromApi`)로 만든다.',
 'class QuizSession {
  static MAX_QUESTIONS = 3; // 클래스 자신에 붙는 값
  #answers = []; // 비공개 필드: 클래스 밖에서 접근 불가
  status = "READY"; // 공개 필드

  constructor(conceptName) {
    this.conceptName = conceptName;
  }

  answer(isCorrect) {
    if (this.#answers.length >= QuizSession.MAX_QUESTIONS) throw new RangeError("문항 수 초과");
    this.#answers.push(isCorrect);
    this.status = "IN_PROGRESS";
  }

  get correctCount() {
    return this.#answers.filter(Boolean).length;
  }

  isAheadOf(other) {
    if (!(#answers in other)) return false; // QuizSession이 아니면 거른다
    return this.#answers.length > other.#answers.length; // 같은 클래스라 읽을 수 있다
  }

  summary() {
    return `${this.conceptName} ${this.correctCount}/${this.#answers.length}`;
  }

  static fromApi(dto) {
    const s = new this(dto.conceptName); // this = 호출한 클래스
    dto.answers.forEach((a) => s.answer(a));
    return s;
  }
}

class TimedQuizSession extends QuizSession {
  #limitSec;
  constructor(conceptName, limitSec) {
    super(conceptName); // this를 쓰기 전에 먼저
    this.#limitSec = limitSec;
  }
  summary() {
    return `${super.summary()} (제한 ${this.#limitSec}초)`;
  }
}

const s = QuizSession.fromApi({ conceptName: "클로저", answers: [true, false, true] });
console.log(s.summary(), s.status); // 클로저 2/3 IN_PROGRESS
const t = new TimedQuizSession("JSON", 30);
t.answer(true);
console.log(t.summary()); // JSON 1/1 (제한 30초)
console.log(s.isAheadOf(t), s.isAheadOf({ conceptName: "가짜" })); // true false
try {
  s.correctCount = 99; // getter만 있는 속성 (모듈은 엄격 모드)
} catch (e) {
  console.log(e.name); // TypeError
}
// QuizSession("JSON") → new 없이 부르면 TypeError
// s.#answers → 클래스 밖에서 쓰면 실행 전 SyntaxError',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Using_classes'),

-- data/seed/concepts/javascript/closure.md
('클로저', 'javascript', 'JUNIOR',
 '클로저는 함수가 자신이 만들어진 자리의 변수들을 계속 참조할 수 있는 성질이다. 함수를 돌려준 바깥 함수가 끝난 뒤에도 그 변수가 살아 있어서, 외부에서 못 건드리는 상태나 미리 정해 둔 설정값을 함수에 담아 둘 수 있다.',
 '클로저는 함수가 자기가 만들어진 곳의 변수를 기억해 두고 계속 쓰는 거예요. 바깥 함수가 일을 마쳐도 안쪽 함수는 그 변수를 꺼내 쓸 수 있어서, 남이 함부로 못 바꾸는 값을 보관할 때 써요.', '안쪽 함수는 정의된 위치의 변수 환경을 참조한 채로 반환된다. `createQuizSession(''클로저'')`를 부를 때마다 독립된 `correct`·`total`이 생기고, 반환된 `answer`·`report`만 그 값에 접근한다. 반복문에서는 `var`가 변수 하나를 공유하므로 `let`을 쓴다.', '클로저는 함수 스코프만으로 캡슐화와 설정 고정을 얻는 수단이다. 클래스 없이 상태를 숨길 수 있지만, 참조하는 동안 변수가 수거되지 않고 값이 아닌 변수를 잡는다는 점이 버그와 메모리 문제의 출발점이 된다.',
 '## 핵심
- 함수가 어떤 변수를 볼 수 있는지는 호출한 자리가 아니라 코드에 함수를 적은 자리로 정해진다.
- 함수는 만들어지는 순간 주변 변수 환경과 연결된다. 그래서 바깥 함수가 반환된 뒤에도 안쪽 함수가 그 변수를 읽고 바꿀 수 있다.
- 연결되는 것은 변수 자체다. 함수를 만든 뒤 변수 값이 바뀌면 함수도 바뀐 값을 본다.
- 바깥 함수를 호출할 때마다 새 환경이 생긴다. 같은 공장 함수로 만든 두 함수는 상태를 나누지 않는다.

## 언제 쓰나
- 바깥에서 직접 바꾸면 안 되는 값(점수, 횟수)을 숨기고 정해진 함수로만 바꾸게 할 때
- 설정값 하나를 정해 둔 함수를 여러 개 찍어 낼 때 (예: 복습 간격 1일용·7일용 계산 함수)

## 주의
- `var`로 선언한 반복 변수는 반복 전체에서 하나뿐이다. 반복 안에서 만든 함수들이 모두 그 하나를 보므로, 나중에 부르면 반복이 끝난 뒤의 값이 나온다. 반복마다 따로 잡으려면 `let`을 쓴다.
- 함수가 참조를 쥐고 있는 동안 그 변수는 메모리에서 치워지지 않는다. 큰 데이터를 잡은 함수를 오래 들고 있지 않는 편이 좋다.',
 '학교 사물함을 떠올려 보세요. 관리실(바깥 함수)이 사물함을 하나 만들고 학생에게 열쇠(안쪽 함수)만 건네준 뒤 문을 닫아요. 관리실이 문을 닫아도 사물함은 그대로 있고, 열쇠를 가진 학생만 안에 든 물건(변수)을 넣고 뺄 수 있어요. 이 "열쇠와 그 열쇠로만 열리는 사물함"을 묶어서 클로저라고 불러요.

예제의 `createQuizSession`이 관리실이에요. 안에서 `correct`(맞힌 수)를 만들고 `answer`와 `report`라는 열쇠 두 개만 돌려줘요. 그래서 바깥에서 `closureQuiz.correct`를 읽으면 `undefined`가 나와요. 점수는 `answer`를 불러야만 바뀌어요.

관리실에 두 번 부탁하면 사물함도 두 개가 생겨요. ''클로저'' 퀴즈와 ''Promise'' 퀴즈의 점수가 섞이지 않는 이유예요.

## 용어
- 스코프: 어떤 변수를 쓸 수 있는 코드 범위
- 바깥 함수·안쪽 함수: 함수 안에서 또 만든 함수가 안쪽 함수, 그것을 감싼 함수가 바깥 함수예요
- 반환: 함수가 일을 마치고 결과를 돌려주는 것
- 반복문: 같은 코드를 여러 번 되풀이하는 `for` 같은 문장

## 이게 왜 필요해요?
값을 아무 데서나 바꿀 수 있으면 "점수가 왜 이렇게 됐지?"를 찾기 어려워요. 클로저로 바꾸는 길을 하나로 정해 두면 값이 바뀐 이유를 그 함수에서만 찾으면 돼요.', '## 핵심
- 변수 이름을 찾을 때는 함수 자신의 스코프에서 시작해 함수가 적힌 위치의 바깥 블록·함수·모듈, 마지막으로 전역 순서로 올라간다. 호출한 쪽의 변수는 보지 않는다.
- 클로저는 함수 객체가 생길 때 만들어진다. 예제의 `reviewAfter(1)`과 `reviewAfter(7)`은 본문은 같지만 각자 다른 `days`를 가진다.
- 잡히는 것은 변수이므로 예제의 `describe`는 만든 뒤 `level`을 바꾸면 바뀐 값을 출력한다. 만든 시점의 값을 남기려면 그때 값을 다른 상수에 복사해 둔다.
- `let`·`const`는 블록마다 새 바인딩을 만든다. `for (let k ...)`는 반복마다 새 `k`가 생겨 각 함수가 자기 회차 값을 본다.

## 순서
1. `createQuizSession(''클로저'')`를 호출하면 `cardName`·`correct`·`total`을 담은 새 환경이 생긴다.
2. 객체 리터럴 안의 `answer`·`report` 함수가 만들어지며 1번 환경을 가리킨다.
3. 바깥 함수가 반환되어도 두 함수가 환경을 가리키고 있어 변수는 남는다.
4. `closureQuiz.answer(true)`를 부르면 1번 환경의 `correct`·`total`이 바뀌고, 다른 세션의 환경은 그대로다.

## 주의
- `for (var n ...)` 안에서 만든 함수들은 그 반복문을 감싼 함수(최상위라면 모듈) 전체에 하나뿐인 `n`을 공유해 예제처럼 모두 `카드 4`를 돌려준다. `let`으로 바꾸거나 `forEach` 콜백 매개변수를 쓴다.
- 이벤트 리스너나 타이머 콜백이 큰 응답 객체를 잡고 있으면 리스너를 지우거나 타이머를 멈출 때까지 그 객체가 남는다.', '## 설계 판단
JavaScript는 스코프를 코드 위치로 정적으로 정하고, 함수 값이 그 환경 참조를 함께 갖게 했다. 접근 제어 문법이 없던 시기에는 이 성질 하나로 즉시 실행 함수 기반 모듈 패턴이 만들어졌고, 지금도 상태와 그 상태를 다루는 함수를 돌려주는 공장 함수 구조의 바탕이 된다.

## 대가
- 메모리: 살아 있는 함수가 참조하는 변수는 수거되지 않는다. 엔진이 실제로 붙드는 범위는 구현마다 다를 수 있으므로, 오래 사는 콜백 안에서는 필요한 값만 꺼내 쓰는 편이 안전하다.
- 생성 비용: 공장 함수를 부를 때마다 메서드 함수도 새로 만들어진다. 인스턴스가 많고 숨길 상태가 없다면 프로토타입에 둔 메서드가 함수 하나를 공유한다.
- 디버깅: 숨긴 상태는 바깥에서 볼 수 없어 로그나 테스트로 확인하려면 읽기 전용 접근 함수를 따로 열어야 한다.

## 다른 선택지
- 클래스 비공개 필드(`#correct`): 상태를 숨기는 목적은 같고, 메서드를 프로토타입에서 공유한다. 인스턴스 여러 개를 만들 때 비교해 볼 만하다.
- 모듈 스코프 변수: 앱 전체에 상태가 하나만 있으면 되는 경우 공장 함수 없이 모듈 최상위 변수와 내보낸 함수로 충분하다. 대신 인스턴스를 여러 개 만들 수 없다.',
 '// 퀴즈 세션: 맞힌 수는 돌려준 함수로만 바뀐다
function createQuizSession(cardName) {
  let correct = 0;
  let total = 0;
  return {
    answer(isRight) {
      total += 1;
      if (isRight) correct += 1;
    },
    report() {
      return `${cardName}: ${correct}/${total}`;
    },
  };
}

const closureQuiz = createQuizSession(''클로저'');
const promiseQuiz = createQuizSession(''Promise'');
closureQuiz.answer(true);
closureQuiz.answer(false);
promiseQuiz.answer(true);
console.log(closureQuiz.report()); // 클로저: 1/2
console.log(promiseQuiz.report()); // Promise: 1/1
console.log(closureQuiz.correct); // undefined : 바깥에서는 보이지 않는다

// 설정값을 기억하는 함수: 복습 간격(일)을 정해 두고 다음 날짜를 계산한다
function reviewAfter(days) {
  return (from) => new Date(from.getTime() + days * 86_400_000).toISOString().slice(0, 10);
}
const tomorrow = reviewAfter(1);
const nextWeek = reviewAfter(7);
const solvedAt = new Date(''2026-12-06T00:00:00Z'');
console.log(tomorrow(solvedAt), nextWeek(solvedAt)); // 2026-12-07 2026-12-13

// 잡히는 것은 값이 아니라 변수다
let level = ''beginner'';
const describe = () => `지금 수준: ${level}`;
level = ''senior'';
console.log(describe()); // 지금 수준: senior

// 반복문: var는 변수 하나, let은 반복마다 새 변수
const viaVar = [];
for (var n = 1; n <= 3; n++) viaVar.push(() => `카드 ${n}`);
const viaLet = [];
for (let k = 1; k <= 3; k++) viaLet.push(() => `카드 ${k}`);
console.log(viaVar.map((f) => f())); // [ ''카드 4'', ''카드 4'', ''카드 4'' ]
console.log(viaLet.map((f) => f())); // [ ''카드 1'', ''카드 2'', ''카드 3'' ]',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/ko/docs/Web/JavaScript/Closures'),

-- data/seed/concepts/javascript/destructuring-spread.md
('구조 분해 할당과 전개 구문', 'javascript', 'BEGINNER',
 '구조 분해 할당은 객체나 배열을 패턴 모양대로 뜯어 여러 변수에 한 번에 담는 문법이고, 전개 구문은 반대로 값을 펼쳐 새 배열·객체 안에 넣는 문법이다. 응답에서 필요한 값만 꺼내거나 원본을 건드리지 않고 고친 복사본을 만들 때 쓴다.',
 '구조 분해 할당은 도시락 통에서 반찬을 칸 이름대로 한 번에 덜어 내는 문법이에요. `const { status } = response`처럼 쓰면 필요한 값만 꺼내 변수로 만들 수 있어요. 전개 구문 `...`은 반대로 통 안의 것을 펼쳐 새 통에 옮겨 담아요.', '`const { data: { cards }, status } = response`, `const [today, ...later] = cards`처럼 객체는 이름, 배열은 위치로 꺼낸다. 이름 바꾸기·기본값(`undefined`일 때만)·나머지 모으기·중첩을 함께 쓸 수 있고, 전개 구문 `{ ...settings, level }`은 얕은 복사본을 만든다.', '구조 분해는 함수가 쓰는 입력 모양을 서명에 드러내고, 전개 구문은 원본을 고치지 않는 갱신을 짧게 쓰게 한다. 다만 기본값이 `null`을 막지 못하고 복사가 한 단계뿐이라, 서버 응답 형태와 중첩 깊이를 함께 보고 써야 한다.',
 '## 핵심
- 객체 패턴은 속성 이름을 기준으로 꺼낸다. `{ nickname: who }`처럼 쓰면 `nickname` 속성을 `who`라는 변수에 담는다.
- 배열 패턴은 위치를 기준으로 꺼낸다. 쉼표만 두고 비운 자리는 그 요소를 건너뛴다.
- 패턴 안에 패턴을 넣어 중첩된 값을 한 번에 꺼낼 수 있다.
- `= 기본값`은 꺼낸 값이 `undefined`일 때만 쓰인다. `null`이 오면 기본값 대신 `null`이 들어간다.
- 패턴 끝의 `...이름`은 남은 요소나 속성을 새 배열·객체로 모은다.
- 전개 구문 `...`은 배열 요소나 객체 속성을 펼쳐 넣는다. 객체에서 같은 키가 겹치면 뒤에 적은 값이 이긴다.

## 주의
- 전개 구문으로 만든 복사본은 한 단계만 새로 만든다. 안쪽 객체는 원본과 같은 객체를 함께 가리킨다.
- 매개변수에서 구조 분해할 때 `= {}`를 붙이지 않으면 인자 없이 부르는 순간 TypeError가 난다.',
 '도시락 통에 밥, 국, 반찬 칸이 있다고 해 볼게요. 하나씩 "이건 밥" 하고 꺼내는 대신, 칸 이름이 적힌 그릇을 대고 한 번에 쏟으면 각 그릇에 맞는 음식이 담겨요. 이게 구조 분해 할당이에요.

예제에서 `const { data: { member: { nickname: who }, cards }, status } = response`는 응답 통에서 별명, 카드 목록, 상태 코드를 한꺼번에 꺼내요. `nickname: who`는 "nickname 칸 음식을 who라는 그릇에 담아"라는 뜻이에요. 배열은 칸 이름 대신 순서로 꺼내서 `const [today, ...later] = cards`라고 쓰면 첫 카드는 `today`, 나머지는 `later`에 모여요.

전개 구문 `...`은 반대 방향이에요. `{ ...settings, level: ''junior'' }`는 원래 설정을 새 통에 펼쳐 옮긴 다음 `level` 칸만 바꿔요. 원래 `settings`는 그대로라서, 바꾸기 전 값과 비교할 수도 있어요.

## 용어
- 객체: `{ 이름: 값 }` 모양으로 여러 값을 이름 붙여 묶은 것
- 배열: `[값, 값]` 모양으로 여러 값을 순서대로 묶은 것
- 변수: 값을 담아 두는 이름
- 패턴: 꺼낼 모양을 적은 왼쪽 부분 (`{ status }`, `[today, ...later]`)
- 기본값: 꺼낸 값이 없을 때(`undefined`) 대신 넣을 값
- 매개변수: 함수가 받는 입력에 붙인 이름

## 이게 왜 필요해요?
`response.data.member.nickname`처럼 긴 경로를 여러 번 쓰면 읽기도 고치기도 힘들어요. 처음에 한 번 꺼내 두면 아래 코드가 짧아지고, 어떤 값을 쓰는지 맨 위에서 바로 보여요.', '## 핵심
- 객체 패턴의 키는 문자열이나 계산된 키 `{ [field]: value }`로도 쓸 수 있다. 식별자로 못 쓰는 키는 `{ ''daily-goal'': dailyGoal }`처럼 따옴표로 적고 새 이름을 준다.
- 이름 바꾸기와 기본값은 함께 쓸 수 있다. `{ goal: target = 3 }`은 `goal`을 꺼내 `target`에 담고, `undefined`면 3을 쓴다.
- 기본값 식은 필요할 때만 평가된다. 값이 있으면 기본값 쪽 함수 호출은 일어나지 않는다.
- 매개변수 자리에서도 같은 패턴을 쓴다. 예제의 `buildReviewQuery({ page = 1, size = 10, level = ''all'' } = {})`는 인자를 빼도, 일부만 줘도 동작한다.
- 객체 rest(`const { password, ...publicInfo } = account`)는 꺼낸 키를 뺀 나머지 자기 소유·열거 가능 속성만 새 객체로 모은다.

## 순서
1. 오른쪽 값을 먼저 평가한다.
2. 왼쪽 패턴의 자리마다 속성(이름) 또는 요소(위치)를 꺼낸다.
3. 꺼낸 값이 `undefined`이면 그 자리의 기본값 식을 평가해 쓴다.
4. 남은 것을 `...` 자리에 모은다. 남은 것을 알려면 앞 자리가 다 정해져야 하므로 `...`는 패턴 맨 끝에만 오고 뒤에 쉼표를 둘 수 없다.

## 주의
- 이미 선언한 변수에 객체 패턴으로 넣을 때는 `({ status } = response);`처럼 문장 전체를 괄호로 감싼다. 줄 첫머리의 `{`는 블록으로 해석되기 때문이다.
- `undefined`나 `null`을 구조 분해하면 TypeError가 난다. 응답이 비어 올 수 있으면 `= {}` 기본값이나 옵셔널 체이닝으로 먼저 막는다.', '## 설계 판단
옵션 객체를 매개변수에서 구조 분해하면 받는 키, 이름, 기본값이 서명 한 곳에 모인다. 호출하는 쪽은 순서를 외울 필요가 없고 필요한 키만 넘긴다. 전개 구문과 객체 rest는 원본을 바꾸지 않고 새 값을 만드는 갱신을 짧게 적게 해, 이전 상태와 비교해야 하는 상태 관리 코드와 잘 맞는다.

## 대가
- 기본값은 `undefined`만 대신한다. 서버가 빈 값을 `null`로 보내는 API라면 기본값이 끼어들지 않으므로 응답 계약을 확인하고 `??`를 따로 쓸지 정한다.
- 전개 복사는 얕다. 중첩 객체를 바꾸면 원본도 바뀌므로, 깊게 고칠 때는 바뀌는 단계마다 다시 펼치거나 깊은 복사(`structuredClone`)를 검토한다.
- 패턴이 깊어지면 값의 출처가 한눈에 안 보인다. 두 단계를 넘으면 중간 변수로 나누는 편이 읽기 좋다.

## 다른 선택지
- 점 표기 그대로 쓰기: 값 하나를 한 번만 쓸 때는 `response.status`가 더 짧고 경로가 바로 보인다.
- `Object.assign({}, a, b)`: 전개 구문과 결과는 비슷하지만, 첫 인자 객체를 직접 바꾸는 방식이라 대상 객체를 실수로 넘기면 원본이 바뀐다.',
 '// 오늘의 복습 화면이 받는 응답이라고 가정한 객체
const response = {
  data: {
    member: { id: 12, nickname: ''해나'' },
    cards: [
      { name: ''클로저'', level: ''junior'' },
      { name: ''Promise'', level: ''beginner'' },
      { name: ''이벤트 루프'', level: ''senior'' },
    ],
  },
  status: 200,
};

// 객체 패턴: 이름으로 꺼내고, 이름을 바꾸고, 중첩도 꺼낸다
const {
  data: { member: { nickname: who }, cards },
  status,
} = response;
console.log(who, status); // 해나 200

// 배열 패턴: 위치로 꺼내고, 건너뛰고, 나머지를 모은다
const [first, , third, fourth = { name: ''없음'' }] = cards;
console.log(first.name, third.name, fourth.name); // 클로저 이벤트 루프 없음
const [today, ...later] = cards;
console.log(today.name, later.length); // 클로저 2

// 기본값은 undefined일 때만 쓰인다
const { goal = 3 } = { goal: undefined };
const { limit = 3 } = { limit: null };
console.log(goal, limit); // 3 null

// 매개변수 구조 분해 + = {} 덕분에 인자 없이도 부를 수 있다
function buildReviewQuery({ page = 1, size = 10, level = ''all'' } = {}) {
  return `/api/review-plans?page=${page}&size=${size}&level=${level}`;
}
console.log(buildReviewQuery()); // /api/review-plans?page=1&size=10&level=all
console.log(buildReviewQuery({ level: ''junior'' })); // /api/review-plans?page=1&size=10&level=junior

// 전개 구문: 펼쳐서 새 객체·배열을 만든다 (원본은 그대로)
const settings = { level: ''beginner'', dailyGoal: 5 };
const updated = { ...settings, level: ''junior'' };
const withNew = [...cards, { name: ''JSON'', level: ''beginner'' }];
console.log(settings.level, updated.level, withNew.length); // beginner junior 4

// 객체 rest: 특정 속성을 뺀 새 객체
const account = { id: 12, email: ''haena@example.com'', password: ''secret'' };
const { password, ...publicInfo } = account;
console.log(publicInfo); // { id: 12, email: ''haena@example.com'' }

// 두 변수 값 맞바꾸기
let left = ''퀴즈'';
let right = ''복습'';
[left, right] = [right, left];
console.log(left, right); // 복습 퀴즈',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/ko/docs/Web/JavaScript/Reference/Operators/Destructuring_assignment'),

-- data/seed/concepts/javascript/equality-truthy.md
('동등 비교 (==·===)와 truthy·falsy', 'javascript', 'BEGINNER',
 '`===`(엄격한 동등)는 타입이 다르면 바로 `false`를 내고, `==`(느슨한 동등)는 타입이 다르면 한쪽을 변환한 뒤 비교한다. 조건문과 `&&`·`||`·`!`는 값을 참·거짓으로 바꿔 보는데, 거짓으로 바뀌는 값(falsy)은 몇 개로 정해져 있다.',
 '`===`는 "모양도 내용도 같아야 같다", `==`는 "모양이 다르면 맞춰 바꿔 본 뒤 비교한다"예요. 그리고 `0`, 빈 글자, `null`처럼 조건문에서 "아니요"로 취급되는 값 목록이 따로 있어요.', '`===`는 타입 변환 없이, `==`는 변환 규칙(문자열·불리언 → 숫자, `null`과 `undefined`끼리만 같음)을 거쳐 비교한다. falsy 8가지 외의 값은 모두 truthy이며, `&&`·`||`는 불리언이 아니라 피연산자 중 하나를 돌려준다.', '`==`의 변환 규칙은 외우기 어려워 코드 검토에서 의도를 확인하는 비용이 크므로 `===`를 기본으로 둔다. truthy 검사는 짧지만 "없음"과 "0·빈 값"을 섞어 버리므로, 데이터 의미에 따라 `== null`이나 `??`로 범위를 좁힐지 정한다.',
 '## 핵심
- `===`·`!==`는 변환 없이 타입과 값을 함께 본다. 타입이 다르면 `===`는 항상 `false`다.
- `==`·`!=`는 타입이 다르면 규칙에 따라 변환한다. 문자열과 숫자는 문자열을 숫자로, 불리언은 숫자(`true`→1, `false`→0)로 바꾼다.
- `null == undefined`는 `true`이고, 이 둘은 `==`로 다른 어떤 값과도 같지 않다. 그래서 `null == 0`은 `false`다.
- 객체끼리는 두 연산자 모두 내용이 아니라 같은 객체인지(참조)를 비교한다.
- falsy 값은 `false`, `0`, `-0`, `0n`, `""`, `null`, `undefined`, `NaN`이다. 나머지는 모두 truthy이고 빈 배열 `[]`, 빈 객체 `{}`, 문자열 `"0"`도 truthy다.
- `NaN`은 자기 자신과도 같지 않다. `Number.isNaN`이나 `Object.is`로 확인한다.

## 주의
- `if (!x)`는 "값이 없다"가 아니라 "falsy다"를 검사한다. `0`점이나 빈 문자열이 정상 값이면 `x == null` 또는 `x === null || x === undefined`로 좁힌다.
- `typeof null`은 `"object"`다. `null`인지는 `typeof`가 아니라 직접 비교로 확인한다.',
 '복습 화면에 "남은 복습 개수"를 보여 준다고 해 볼게요. 서버가 숫자 `0`을 보냈다면 "오늘 복습 끝!"이라고 보여 줘야 하고, 아예 값을 못 받았다면(`null`) "불러오는 중"이라고 해야 해요.

그런데 `if (!remaining)`처럼 쓰면 두 경우가 똑같이 취급돼요. 조건문은 값을 "예/아니요"로 바꿔서 보는데, `0`도 `null`도 "아니요"로 바뀌는 값이거든요. 이런 값을 falsy라고 불러요.

비교도 비슷한 함정이 있어요. 화면에서 고른 카드 번호는 숫자 `3`인데 주소창에서 읽은 번호는 글자 `"3"`일 수 있어요. `===`는 "숫자와 글자는 다르다"고 답하고, `==`는 글자를 숫자로 바꿔 본 뒤 "같다"고 답해요. 결과를 예상하기 쉬운 쪽은 `===`라서, 먼저 타입을 맞춘 뒤 `===`로 비교하는 습관을 권해요.

## 용어
- 타입: 값의 종류예요. 숫자, 문자열(글자), 불리언(참·거짓), 객체 등이 있어요.
- 형 변환: 비교나 계산을 위해 값의 타입을 바꾸는 일이에요.
- falsy: 조건문에서 거짓으로 취급되는 값이에요. `false`, `0`, `""`, `null`, `undefined`, `NaN` 등이에요.
- truthy: falsy가 아닌 모든 값이에요. 빈 배열 `[]`도 여기에 들어가요.
- `NaN`: 숫자로 바꿀 수 없을 때 나오는 "숫자가 아님" 값이에요.

## 언제 보게 되나
로그인 여부를 `if (!token)`으로, 기본 이름을 `name || "손님"`으로 정하는 코드에서 만나요. 점수나 개수처럼 0이 의미 있는 값에 이런 줄이 붙어 있다면 한 번 더 확인해 보세요.', '## 핵심
- `&&`는 왼쪽이 falsy면 왼쪽 값을, 아니면 오른쪽 값을 돌려준다. `||`는 왼쪽이 truthy면 왼쪽 값을, 아니면 오른쪽 값을 돌려준다.
- 두 연산자는 결과가 왼쪽에서 정해지면 오른쪽 식을 실행하지 않는다(단락 평가). `user && user.name`이 오류 없이 동작하는 이유다.
- `??`는 왼쪽이 `null`이나 `undefined`일 때만 오른쪽을 돌려준다. `0 ?? 5`는 `0`이다.
- 문자열끼리 `<`·`>`로 비교하면 숫자 크기가 아니라 글자 코드 순서로 비교한다. `"10" < "9"`는 `true`다.

## 순서
`x == y`를 계산할 때 대략 이렇게 진행된다.
1. 타입이 같으면 `===`와 같은 방식으로 비교한다.
2. 한쪽이 `null`이고 다른 쪽이 `undefined`면 `true`, 둘 중 하나만 `null`·`undefined`면 `false`다.
3. 한쪽이 불리언이면 숫자로 바꾼다.
4. 숫자와 문자열이면 문자열을 숫자로 바꾼다.
5. 한쪽이 객체면 원시값으로 바꾼 뒤 다시 비교한다.

3번 때문에 `"1" == true`는 `true`지만 `"yes" == true`는 `false`다(`"yes"`가 `NaN`이 된다). truthy인 값이라도 `== true`가 참이라는 보장이 없으니, 불리언 비교는 `if (x)`나 `Boolean(x)`로 쓴다.

## 주의
- `x == null`은 `null`과 `undefined`만 걸러 주는 관용 표현이다. 팀에서 `==`를 금지했다면 두 값을 `===`로 따로 비교한다.
- `indexOf`는 `===`로 찾으므로 `NaN`을 찾지 못한다. `includes`는 찾는다.', '## 설계 의도
`==`는 타입이 느슨한 입력(폼 값, 주소창 문자열)을 손쉽게 비교하려는 쪽에 맞춰져 있고, 그 편의가 예외 규칙으로 쌓였다. `===`는 그 규칙을 빼고 "읽은 대로 동작하는" 비교를 따로 제공한 것이다. 같음을 판정하는 방식이 여럿 있어서 `Object.is`는 `NaN`끼리 같고 `+0`과 `-0`을 다르게 보며, `includes`와 `Map` 키 비교는 `NaN`끼리 같게 보면서 `+0`과 `-0`도 같게 본다.

## 대가
- `==`를 허용하면 검토자가 매번 변환 규칙을 떠올려야 한다. 비교 전에 `Number(...)`·`String(...)`으로 타입을 맞추고 `===`를 쓰면 의도가 코드에 남는다.
- truthy 검사는 API 응답 필드의 의미(없음·0·빈 문자열)를 한 덩어리로 만든다. 필드 계약에서 0과 빈 값이 유효한지 먼저 정하고 검사 방식을 고르기를 권한다.

## 다른 선택지
- 기본값: `||` 대신 `??`, 대입은 `??=`를 쓰면 `0`·`""`·`false`가 보존된다.
- 깊은 비교: 객체 내용이 같은지는 연산자로 알 수 없으므로 필드를 직접 비교하거나 비교 함수를 둔다.',
 '// 1) 타입이 다를 때: 먼저 맞추고 ===
const selectedCardId = 3; // 화면에서 고른 값 (숫자)
const idFromQuery = "3"; // 주소창에서 읽은 값 (문자열)
console.log(selectedCardId == idFromQuery); // true  : 문자열이 숫자로 바뀐다
console.log(selectedCardId === idFromQuery); // false : 타입이 다르다
console.log(selectedCardId === Number(idFromQuery)); // true

// 2) null·undefined 규칙
console.log(null == undefined, null == 0, null === undefined); // true false false

// 3) 불리언 변환 함정
console.log("1" == true, "yes" == true, Boolean("yes")); // true false true

// 4) truthy 검사가 0을 삼키는 경우
function reviewBadge(remaining) {
  if (!remaining) return "불러오는 중"; // 0도 여기로 빠진다
  return `복습 ${remaining}개`;
}
function reviewBadgeFixed(remaining) {
  if (remaining == null) return "불러오는 중"; // null·undefined만
  return remaining === 0 ? "오늘 복습 끝" : `복습 ${remaining}개`;
}
console.log(reviewBadge(0), "/", reviewBadgeFixed(0)); // 불러오는 중 / 오늘 복습 끝

// 5) ||는 값을 고른다, ??는 null·undefined만 바꾼다
const quizScore = 0;
console.log(quizScore || "기록 없음", quizScore ?? "기록 없음"); // 기록 없음 0

// 6) 객체·NaN
console.log({ id: 1 } === { id: 1 }); // false : 서로 다른 객체
console.log(NaN === NaN, Object.is(NaN, NaN)); // false true
console.log([NaN].indexOf(NaN), [NaN].includes(NaN)); // -1 true
console.log(Boolean([]), Boolean("0"), Boolean("")); // true true false
console.log("10" < "9"); // true : 글자 순서로 비교',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Expressions_and_operators'),

-- data/seed/concepts/javascript/error-handling.md
('예외 처리 (try·catch·throw)', 'javascript', 'BEGINNER',
 '예외 처리는 정상 흐름을 이어 갈 수 없을 때 `throw`로 신호를 보내고, 그 신호를 `try...catch`로 받아 대신할 동작을 정하는 문법이다. `finally`에는 성공·실패와 관계없이 꼭 해야 하는 정리를 둔다.',
 '예외 처리는 "해 보다가 문제가 생기면 이렇게 하자"를 미리 적어 두는 거예요. 시도는 try, 문제가 생겼을 때 할 일은 catch, 무슨 일이 있어도 마지막에 할 일은 finally에 적어요.', '`throw new Error(msg)`로 던진 예외는 실행 중인 함수들을 거슬러 올라가 가장 가까운 `catch (e)`가 받는다. `instanceof`로 종류를 가려 처리하고 모르는 예외는 다시 던지며, 정리는 `finally`에 둔다.', '예외는 실패를 반환값과 분리된 경로로 보내, 여러 단계 위의 호출자가 한곳에서 처리하게 한다. 그 대신 던질 값의 타입이 강제되지 않아 받는 쪽이 모양을 검사해야 하고, 잘못 둔 catch·finally는 실패 사실 자체를 지울 수 있다.',
 '## 핵심
- 예외가 던져지면 그 자리에서 실행이 멈추고, 호출한 함수들을 거슬러 올라가며 가장 가까운 `catch`를 찾는다. 끝까지 못 찾으면 잡히지 않은 오류로 프로그램 실행이 중단된다.
- `try` 블록 안에서 직접 던진 예외뿐 아니라, 그 안에서 부른 함수가 던진 예외도 같은 `catch`가 받는다.
- `catch (e)`의 `e`는 던진 값 그대로다. 이 이름은 catch 블록 안에서만 쓸 수 있고, 값이 필요 없으면 `catch { ... }`처럼 괄호를 생략할 수 있다.
- `finally`는 try가 정상으로 끝나든, catch가 실행되든, catch가 다시 던지든 try 문을 떠나기 전에 실행된다.
- 문법상 문자열·숫자도 던질 수 있지만, `name`·`message`를 읽을 수 있도록 `Error`(또는 이를 상속한 클래스) 객체를 던지기를 권한다.

## 주의
- `finally` 안에서 `return`하면 앞에서 정한 반환값과 진행 중이던 예외가 모두 사라진다. finally에는 상태 되돌리기 같은 정리만 두는 편이 좋다.
- catch에서 모든 예외를 삼키고 아무 일도 하지 않으면 원인을 찾기 어려워진다. 처리할 수 있는 종류만 처리하고 나머지는 다시 던지기를 권한다.',
 '퀴즈를 푸는 화면을 떠올려 보세요. 사용자가 보기 번호 칸에 "5"를 적어 제출했어요. 보기는 1번부터 4번까지뿐이라 이 답은 처리할 수 없어요. 이럴 때 코드는 `throw`로 "이 값으로는 못 해요!" 하고 손을 들어요. 그러면 하던 일을 멈추고, 그 신호를 받아 줄 catch를 찾아가요.

catch는 신호를 받아서 "보기를 다시 골라 주세요" 같은 안내를 보여 줘요. 그리고 finally는 결과와 상관없이 "제출 중" 표시를 끄는 일을 맡아요. 성공했든 실패했든 버튼이 계속 잠겨 있으면 안 되니까요.

신호를 던질 때는 `new Error("이유")`처럼 이유를 적어 두면, 받는 쪽에서 `e.message`로 그 이유를 읽을 수 있어요.

## 용어
- 예외: 정상적으로 계속할 수 없다는 신호예요
- throw: 그 신호를 직접 보내는 문장이에요
- try 블록: 문제가 생길 수 있는 코드를 넣는 칸이에요
- catch 블록: 신호를 받았을 때 실행할 코드를 넣는 칸이에요
- finally 블록: 성공이든 실패든 마지막에 꼭 실행할 코드를 넣는 칸이에요
- Error 객체: 오류 종류(`name`)와 설명(`message`)을 담은 값이에요

## 언제 보게 되나
서버에서 받은 데이터를 해석하거나 입력값을 검사하는 함수에서 `try { ... } catch (e) { ... }`를 보게 돼요. 로딩 표시를 끄는 코드가 finally에 들어 있는 경우도 있어요.', '## 핵심
- 처리하고 싶은 예외를 구분하려면 `Error`를 상속한 클래스(예제의 `ValidationError`)를 만들고 catch 안에서 `e instanceof ValidationError`로 가른다. 상속할 때 `this.name`을 바꿔 두면 로그에서 종류가 보인다.
- 구분하지 못한 예외는 `throw e;`로 다시 던진다. 그래야 네트워크 오류 같은 다른 문제가 "잘못된 입력"으로 둔갑하지 않는다.
- try 블록에 catch 없이 finally만 붙일 수도 있다. 이때 예외는 finally를 실행한 뒤 바깥으로 그대로 퍼진다.
- async 함수 안에서는 `await`한 Promise가 거부될 때 그 이유가 그 줄에서 던져진 것처럼 동작하므로 같은 try...catch로 받는다.

## 순서
1. try 블록을 위에서부터 실행한다.
2. 예외가 나면 남은 문장을 건너뛰고 catch로 간다. 예외가 없으면 catch를 건너뛴다.
3. catch가 끝나거나 catch에서 다시 던지더라도, try 문을 떠나기 전에 finally가 실행된다.
4. 예외가 남아 있으면 바깥 호출자로 올라가고, 없으면 try 문 다음 문장으로 이어진다.

3번 때문에 예제의 `submitAnswer`는 어떤 경로로 끝나든 `ui.submitting`이 `false`로 돌아온다.

## 주의
- 예제의 `saveDraft`처럼 finally에서 return하면 던져진 예외가 사라지고 호출자는 성공한 줄 안다.
- 오류를 남길 때는 `console.error`를 쓰는 편이 좋다. 개발자 도구와 터미널에서 오류 출력으로 따로 구분된다.', '## 설계 의도
예외는 실패를 처리할 위치를 실패가 난 위치와 떼어 놓는다. 입력 검사 함수(`parseAnswer`)는 "무엇이 잘못됐는지"만 알리고, 화면을 다루는 함수(`submitAnswer`)가 "사용자에게 무엇을 보여 줄지"를 정한다. 반환값으로 오류를 돌려주는 방식이라면 중간의 모든 함수가 결과를 확인하고 넘겨야 한다.

## 대가
JavaScript는 던지는 값의 타입을 제한하지 않으므로 catch 쪽에서는 받은 값이 `Error`라는 보장이 없다. 그래서 `e.message`를 바로 읽기 전에 `instanceof`로 확인하는 편이 안전하다. 또 함수 시그니처만 봐서는 어떤 예외가 나올지 알 수 없어, 던지는 쪽의 문서나 클래스 이름이 계약 역할을 한다.

## 다른 선택지
- 결과 객체 반환: 실패가 흔한 정상 경로(검색 결과 없음 등)라면 `{ ok: false, reason }`처럼 값으로 돌려주는 편이 흐름을 읽기 쉽다.
- 경계에서 한 번만 잡기: 깊은 곳마다 catch를 두는 대신 요청 처리나 화면 단위처럼 바깥 경계에서 한 번 잡아 기록하고 안내한다.

## 위험
finally의 return이나 빈 catch는 실패를 성공처럼 보이게 만든다. 예제의 `saveDraft`는 저장에 실패했는데도 "ok"를 돌려준다. 이런 코드는 테스트에서 실패가 드러나지 않으므로 리뷰할 때 따로 찾아보는 편이 좋다.',
 'class ValidationError extends Error {
  constructor(field, message) {
    super(message);
    this.name = "ValidationError";
    this.field = field;
  }
}

// 퀴즈 보기 번호 검사: 잘못된 값이면 직접 던진다
function parseAnswer(raw) {
  const choice = Number(raw);
  if (!Number.isInteger(choice) || choice < 1 || choice > 4) {
    throw new ValidationError("choice", `보기 번호는 1~4만 됩니다: ${raw}`);
  }
  return choice;
}

const ui = { submitting: false };

function submitAnswer(raw) {
  ui.submitting = true;
  try {
    return `${parseAnswer(raw)}번 제출`;
  } catch (e) {
    if (e instanceof ValidationError) {
      console.error(e.name, e.field, e.message);
      return "보기를 다시 골라 주세요";
    }
    throw e; // 모르는 예외는 호출자에게 넘긴다
  } finally {
    ui.submitting = false; // 어떤 경로든 실행된다
  }
}

console.log(submitAnswer("2"), ui.submitting); // 2번 제출 false
console.log(submitAnswer("5"), ui.submitting); // 보기를 다시 골라 주세요 false

// 위험: finally의 return이 예외를 지운다
function saveDraft() {
  try {
    throw new Error("저장 실패");
  } finally {
    return "ok";
  }
}
console.log(saveDraft()); // ok

// async 함수에서는 await한 Promise의 거부도 catch가 받는다
async function loadReviewCount(fetchPlan) {
  try {
    const plan = await fetchPlan();
    return plan.items.length;
  } catch (e) {
    console.error("복습 계획 불러오기 실패:", e.message);
    return 0;
  }
}
loadReviewCount(() => Promise.reject(new Error("network"))).then(console.log); // 0
loadReviewCount(async () => ({ items: ["클로저", "이벤트 루프"] })).then(console.log); // 2',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Control_flow_and_error_handling'),

-- data/seed/concepts/javascript/es-modules.md
('ES 모듈 (import·export)', 'javascript', 'BEGINNER',
 'ES 모듈은 JavaScript 파일 하나를 독립된 범위로 보고, 파일이 `export`로 공개한 이름만 다른 파일이 `import`로 받아 쓰게 하는 언어 표준이다. 파일 사이의 의존을 코드 첫머리에 드러내고 전역 이름 충돌을 막는다.',
 'ES 모듈은 파일마다 문을 달아 두는 방식이에요. 파일이 문밖에 내놓은 것(export)만 다른 파일이 받아 올(import) 수 있고, 안에 둔 것은 다른 파일에서 보이지 않아요.', '`export`로 공개하고 `import { 이름 } from "상대경로"`(이름 있는 내보내기), `import 아무이름 from`(기본 내보내기), `import * as 객체 from`(전체)로 받는다. 경로는 가져오는 파일 위치 기준이며, `import()`는 실행 중에 모듈을 불러오는 Promise를 준다.', 'ES 모듈은 의존을 실행 전에 알 수 있는 정적 구조로 만들었다. 덕분에 도구가 코드를 돌리지 않고 의존 관계를 분석할 수 있다. 그 대가로 모듈 최상위 상태는 사실상 공유 싱글턴이 되고, 순환 의존에서는 아직 초기화되지 않은 이름을 만날 수 있다.',
 '## 핵심
- 모듈 안에서 선언한 변수·함수는 그 파일 밖에서 보이지 않는다. 공개하려면 선언 앞에 `export`를 붙이거나 `export { a, b }`로 모아 적는다.
- 이름 있는 내보내기는 받는 쪽도 `import { a } from "./x.js"`처럼 같은 이름을 쓴다. 기본 내보내기(`export default`)는 파일마다 하나이고, 받는 쪽이 중괄호 없이 이름을 정한다.
- `as`로 이름을 바꾸어 받을 수 있고, `import * as api from "./x.js"`는 모든 내보내기를 속성으로 가진 객체 하나를 준다.
- 모듈 코드는 자동으로 엄격 모드로 실행된다. 여러 파일이 같은 모듈을 가져와도 그 모듈의 최상위 코드는 한 번만 실행되고, 모두 같은 인스턴스를 공유한다.
- `import("./x.js")`처럼 함수 모양으로 부르면 실행 중 필요한 시점에 모듈을 불러오며, 결과는 모듈 객체로 이행하는 Promise다.

## 주의
- `import`·`export` 선언은 파일 최상위에만 쓸 수 있다. 조건에 따라 불러와야 하면 `import()`를 쓴다.
- 빌드 도구 없이 브라우저에서 모듈을 직접 쓰려면 `<script type="module">`로 넣는다. 이때 HTML을 더블클릭해 `file://` 주소로 열면 크롬 같은 브라우저는 모듈 요청을 출처가 다른 요청으로 보고 CORS 오류로 막으므로, 간단한 로컬 웹 서버로 띄워서 연다.
- 브라우저는 `from` 뒤의 경로를 URL로 그대로 요청한다. 그래서 `./concepts`처럼 확장자를 빼거나 `vue`처럼 패키지 이름만 쓰면 파일을 찾지 못한다. 바이브노트 FE에서 확장자 없이 써도 되는 것은 Vite가 빌드하면서 경로를 풀어 주기 때문이다.',
 '바이브노트 프론트엔드에 개념 카드를 불러오는 코드가 있다고 해 볼게요. 서버 주소를 만드는 함수, 카드를 받아 오는 함수, 몇 번 요청했는지 세는 변수가 한 파일에 모여 있어요. 이 파일에서 다른 파일이 써도 되는 것에만 `export`를 붙여요. 나머지는 파일 안에서만 쓰는 살림살이예요.

예제의 `requestCount` 변수는 `export`가 없어서 다른 파일이 직접 읽거나 바꿀 수 없어요. 대신 이 파일이 공개한 `getRequestCount()` 함수를 통해서만 값을 볼 수 있어요. 그래서 다른 파일에 같은 이름의 변수가 있어도 서로 부딪히지 않아요.

받아 오는 쪽은 `import ... from "../api/concepts.js"`처럼 어느 파일에서 가져올지 경로를 적어요. `../`는 "한 폴더 위로 올라가기"라는 뜻이에요.

## 용어
- 모듈: 자기만의 범위를 가진 JavaScript 파일 하나예요
- export (내보내기): 파일 안의 함수·값을 다른 파일이 쓸 수 있게 공개하는 일이에요
- import (가져오기): 다른 파일이 공개한 것을 이 파일로 불러오는 일이에요
- 기본 내보내기: 그 파일을 대표하는 것 하나를 내보내는 방식이에요. 파일마다 하나만 둘 수 있어요
- 상대 경로: 지금 파일이 있는 폴더를 기준으로 다른 파일 위치를 적는 방법이에요
- 엄격 모드: 실수하기 쉬운 문법을 오류로 바꿔 주는 실행 방식이에요

## 언제 보게 되나
Vue 컴포넌트나 Pinia 스토어 파일을 열면 맨 위에 `import` 줄이 여러 개 있어요. 함수가 어디서 왔는지 궁금할 때 그 줄의 경로를 따라가면 원래 파일을 찾을 수 있어요.', '## 핵심
- 예제는 두 파일이다. `src/api/concepts.js`가 내보내고, `src/views/conceptPage.js`가 `"../api/concepts.js"`로 가져온다. 경로는 가져오는 파일이 있는 `src/views/`에서 한 단계 올라가 `src/api/`로 들어가는 상대 경로다.
- `import fetchConcept, { LEVELS as levelNames, conceptUrl } from ...`은 기본 내보내기 하나와 이름 있는 내보내기 둘을 한 줄로 받으면서 그중 `LEVELS`의 이름을 바꾼 것이다.
- `import * as conceptApi`로 받은 객체와 위에서 받은 이름은 같은 모듈에서 나왔으므로 `conceptApi.LEVELS === levelNames`가 참이다.
- 가져온 이름에는 다시 대입할 수 없다(읽기 전용). 값을 바꾸려면 내보낸 모듈이 함수를 제공해야 한다.
- 다른 모듈 내용을 그대로 다시 내보내려면 `export { conceptUrl } from "./concepts.js"`를 쓴다. 이렇게 다시 내보낸 이름은 그 파일 안에서 직접 쓸 수 없다.

## 순서
1. 정적 `import`는 파일 본문이 실행되기 전에 처리된다. 가져올 모듈이 먼저 불러와지고 그 최상위 코드가 한 번 실행된다.
2. 그다음 가져오는 파일의 본문이 실행된다.
3. `openQuiz`의 `import("./quizPanel.js")`는 그 줄에 도달했을 때 비로소 모듈을 요청하고, `await`로 모듈 객체를 받는다.

이 순서 때문에 처음 화면에 필요 없는 퀴즈 패널 코드를 사용자가 버튼을 누를 때까지 미룰 수 있다.

## 주의
- 두 모듈에서 같은 이름을 가져오면 선언이 겹쳐 SyntaxError가 난다. 한쪽을 `as`로 바꾼다.
- 예제의 `src/views/quizPanel.js`는 설명용으로 이름만 적은 파일이라 이 예제에는 없다.', '## 설계 의도
`import`·`export`를 최상위 선언으로만 허용한 것은 의존 그래프를 실행 전에 확정하려는 선택이다. 조건문 안에서 불러오는 것을 막은 대신, 브라우저와 빌드 도구는 코드를 실행하지 않고도 어떤 파일이 무엇을 쓰는지 알 수 있다. 실행 중에 정해야 하는 경우만 `import()`라는 별도 통로로 열어 두었다.

## 다른 선택지
- 이름 있는 내보내기 위주: 받는 쪽이 같은 이름을 쓰게 되므로 검색과 이름 바꾸기가 쉬워진다. 파일이 여러 기능을 내놓는다면 이쪽을 권한다.
- 기본 내보내기: 파일의 대표 기능이 하나일 때 받는 쪽을 짧게 쓸 수 있지만, 파일마다 다른 이름으로 받아도 막을 방법이 없다.
- 네임스페이스 객체(`import * as`): 가져올 이름이 많거나 다른 모듈과 이름이 겹칠 때 출처를 접두어로 남긴다.

## 위험
- 모듈 최상위 변수는 앱 전체가 공유한다. 예제의 `requestCount`는 어떤 화면에서 불러도 같은 카운터를 올린다. 사용자별·요청별로 달라야 할 상태를 모듈 최상위에 두면 섞일 수 있다.
- 두 모듈이 서로를 가져오는 순환 의존에서는 한쪽 모듈이 아직 실행되지 않은 상태에서 그 이름을 읽어 ReferenceError가 날 수 있다. 공통 부분을 세 번째 모듈로 빼면 순환을 끊을 수 있다.',
 '// src/api/concepts.js : 개념 카드 API를 모은 모듈
// (설명용으로 fetch로 줄인 모습. 실제 바이브노트 파일은 axios 공통 클라이언트를 쓴다)
const BASE = "/api/concepts";
let requestCount = 0; // export하지 않아 이 파일 밖에서 보이지 않는다

export const LEVELS = ["beginner", "junior", "senior"];

export function conceptUrl(id, level = "junior") {
  return `${BASE}/${id}?level=${level}`;
}

export function getRequestCount() {
  return requestCount;
}

export default async function fetchConcept(id, level) {
  requestCount += 1;
  const res = await fetch(conceptUrl(id, level));
  if (!res.ok) throw new Error(`개념 카드 조회 실패: ${res.status}`);
  return res.json();
}

// src/views/conceptPage.js : src/views에서 한 단계 올라가 src/api의 모듈을 가져온다
import fetchConcept, { LEVELS as levelNames, conceptUrl } from "../api/concepts.js";
import * as conceptApi from "../api/concepts.js";

export async function openConcept(id) {
  console.log(conceptUrl(id, levelNames[0])); // /api/concepts/7?level=beginner
  console.log(conceptApi.LEVELS === levelNames); // true : 같은 모듈 인스턴스
  const card = await fetchConcept(id, "beginner");
  console.log(conceptApi.getRequestCount()); // 1
  return card;
}

export async function openQuiz(cardId) {
  // 퀴즈 패널은 버튼을 눌렀을 때만 불러온다 (src/views/quizPanel.js, 이 예제에는 없음)
  const quizPanel = await import("./quizPanel.js");
  return quizPanel.start(cardId);
}',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/ko/docs/Web/JavaScript/Guide/Modules'),

-- data/seed/concepts/javascript/event-loop.md
('이벤트 루프와 마이크로태스크', 'javascript', 'SENIOR',
 'JavaScript는 한 번에 한 작업만 실행하고, 이벤트 루프가 대기 중인 작업을 하나씩 꺼내 실행한다. 큰 단위 작업(태스크) 하나가 끝나 호출 스택이 비면 Promise 콜백 같은 마이크로태스크를 남김없이 먼저 처리한 뒤 다음 태스크로 넘어간다.',
 '이벤트 루프는 할 일 목록을 하나씩 처리하는 담당자예요. 큰 일 하나를 끝낼 때마다 그사이 생긴 짧은 뒷정리(마이크로태스크)를 먼저 다 끝내고 나서 다음 큰 일로 넘어가요.', '호출 스택이 비면 마이크로태스크 큐(Promise 콜백, `await` 이후 코드, `queueMicrotask`)를 끝까지 비우고, 그다음 태스크 큐에서 `setTimeout` 콜백이나 이벤트 처리기를 하나 꺼낸다. 이 규칙으로 로그 순서를 예측할 수 있다.', '마이크로태스크는 현재 작업의 후속 처리를 다른 이벤트가 끼어들기 전에 끝내도록 보장하는 장치다. 상태가 중간에 섞이지 않는 대신 큐가 빌 때까지 렌더링과 입력 처리가 밀리므로, 길거나 반복되는 작업은 태스크 단위로 나누는 편이 좋다.',
 '## 핵심
- 태스크의 예: 스크립트 파일 실행, 클릭 같은 이벤트 처리기 호출, `setTimeout`·`setInterval` 콜백.
- 마이크로태스크의 예: Promise의 `then`·`catch`·`finally` 콜백, `await` 다음 줄부터 이어지는 async 함수의 나머지, `queueMicrotask(fn)`으로 넣은 함수.
- 실행 중인 코드가 모두 끝나 호출 스택이 비면, 다음 태스크를 꺼내기 전에 마이크로태스크 큐가 빌 때까지 처리한다.
- 마이크로태스크를 처리하다가 새로 넣은 마이크로태스크도 같은 차례에 이어서 처리된다. 그래서 대기 중인 타이머보다 먼저 실행된다.

## 주의
- `setTimeout(fn, 0)`은 "지금 바로"가 아니라 "다음 태스크 차례 이후"다. 이미 이행된 Promise의 `then`보다 늦게 실행된다.
- 마이크로태스크가 끝없이 새 마이크로태스크를 넣으면 다음 태스크로 넘어가지 못해, 클릭 처리와 화면 갱신이 멈춘 것처럼 보인다.',
 '식당 주방장 한 명이 주문서를 한 장씩 처리한다고 생각해 보세요. 주문서 한 장이 태스크예요. 요리 하나를 내보낼 때마다 "접시 닦기", "소스 채우기" 같은 짧은 뒷정리 쪽지가 생기는데, 주방장은 다음 주문서를 집기 전에 이 쪽지부터 모두 처리해요. 이 쪽지가 마이크로태스크예요.

뒷정리를 하다가 새 쪽지가 또 생기면 그것도 먼저 해요. 그래서 "타이머 0초 뒤에 해 줘"라고 맡긴 일은, 이미 쌓인 쪽지가 다 끝난 다음에야 차례가 와요.

예제에서 퀴즈를 제출하면 "다음 문제 불러오기" 타이머를 0초로 걸었는데도 맨 마지막에 실행돼요. 저장 완료 표시, 점수 계산, 복습 일정 갱신 같은 마이크로태스크가 먼저 끝나기 때문이에요.

## 용어
- 태스크: 차례를 기다리는 큰 작업이에요. 스크립트 실행, 클릭 처리, 타이머 콜백이 여기에 들어가요
- 마이크로태스크: 지금 작업이 끝나자마자 처리하는 짧은 후속 작업이에요. Promise의 `then` 콜백이 대표적이에요
- 큐: 먼저 들어온 것부터 꺼내는 대기 줄이에요
- 호출 스택: 지금 실행 중인 함수들이 쌓여 있는 곳이에요. 이것이 비어야 다음 일을 꺼내요
- 콜백: 나중에 불러 달라고 넘겨 둔 함수예요

## 언제 보게 되나
`console.log` 순서가 코드에 적힌 순서와 다를 때 이 개념이 필요해요. `await`, `.then()`, `setTimeout`이 섞인 코드에서 각각이 어느 줄에 서는지 나눠 보면 순서가 풀려요.', '## 순서 (예제)
1. 스크립트 전체가 첫 태스크다. `1`을 찍고, 타이머를 등록하고(콜백은 태스크 큐로 간다), `saveAnswer(3)`을 부른다.
2. `saveAnswer`는 `2`를 찍은 뒤 `await`에서 멈춘다. 함수의 나머지는 마이크로태스크로 예약되고 호출한 쪽으로 돌아온다.
3. `then` 콜백과 `queueMicrotask` 콜백이 차례로 마이크로태스크 큐에 들어가고, `3`을 찍으며 스크립트가 끝난다.
4. 호출 스택이 비었으므로 마이크로태스크를 들어온 순서대로 실행한다: `4`(await 이후), `5`(then), `6`(queueMicrotask).
5. `5`를 찍은 콜백이 넣은 마이크로태스크 `7`도 큐가 비기 전에 실행된다.
6. 마이크로태스크 큐가 비었으므로 다음 태스크인 타이머 콜백 `8`이 실행된다.

## 핵심
- `await`는 기다리는 값이 이미 이행된 Promise여도 그 자리에서 바로 이어 가지 않는다. 나머지 코드는 항상 마이크로태스크로 실행된다.
- `queueMicrotask` 콜백은 인자를 받지 않는다. 그 안에서 던진 예외는 거부된 Promise가 아니라 일반 예외로 보고된다.
- 같은 종류의 큐 안에서는 넣은 순서대로 실행된다. 순서가 중요하면 같은 큐에 넣거나 Promise 체인으로 묶는다.

## 주의
- 마이크로태스크 안에서 자기 자신을 다시 `queueMicrotask`로 넣는 반복은 끝날 조건이 확실할 때만 쓴다.', '## 설계 의도
마이크로태스크 큐는 "이 작업의 후속 처리"와 "다른 이벤트"를 구분하려고 태스크 큐와 따로 둔다. Promise 콜백이 항상 현재 태스크 직후에 실행되므로, 비동기 결과를 받아 상태를 고치는 동안 클릭이나 타이머가 끼어들어 중간 상태를 보는 일이 없다.

## 대가
브라우저가 화면을 다시 그릴 수 있는 때는 태스크 하나와 그 뒤의 마이크로태스크가 모두 끝난 사이뿐이다. 마이크로태스크 큐를 비우는 동안에는 그릴 기회가 없으므로, 예제에서 마이크로태스크 체인이 길어질수록 "다음 문제" 화면은 늦게 나타난다. 같은 이유로 무거운 계산을 `await`나 `then`으로 잘게 나눠도 화면이 멈추는 문제는 풀리지 않는다.

## 다른 선택지
- `setTimeout`으로 다음 태스크에 넘기기: 사이에 입력 처리와 화면 갱신이 들어갈 수 있다. 긴 작업을 여러 조각으로 나눌 때 쓴다.
- `queueMicrotask`: 현재 작업이 끝난 직후 순서를 보장해야 할 때 쓴다. 빈 Promise를 만들어 `then`을 거는 방식과 달리 Promise 객체를 만들지 않고 예외도 거부로 감싸지지 않는다.
- 이벤트 루프를 직접 다룰 필요가 없는 앱 코드라면 `await`로 흐름을 읽기 쉽게 쓰는 편이 낫다.

## 위험
마이크로태스크가 조건 없이 다시 마이크로태스크를 넣으면 큐가 비지 않아 이벤트 루프가 다음 태스크로 넘어가지 못한다. 타이머도, 클릭도 처리되지 않는다.',
 'function log(msg) {
  console.log(msg);
}

async function saveAnswer(quizId) {
  log(`2 답안 저장 요청: 퀴즈 ${quizId}`);
  await Promise.resolve(); // 서버 응답 대신 이미 이행된 Promise
  log("4 await 뒤: 저장 완료 표시");
}

log("1 제출 처리 시작");
setTimeout(() => log("8 타이머 태스크: 다음 문제 불러오기"), 0);
saveAnswer(3);
Promise.resolve().then(() => {
  log("5 then: 점수 다시 계산");
  queueMicrotask(() => log("7 then이 넣은 마이크로태스크: 복습 일정 갱신"));
});
queueMicrotask(() => log("6 queueMicrotask: 오답 노트 표시"));
log("3 제출 처리 끝");

// 출력 순서
// 1 제출 처리 시작
// 2 답안 저장 요청: 퀴즈 3
// 3 제출 처리 끝
// 4 await 뒤: 저장 완료 표시
// 5 then: 점수 다시 계산
// 6 queueMicrotask: 오답 노트 표시
// 7 then이 넣은 마이크로태스크: 복습 일정 갱신
// 8 타이머 태스크: 다음 문제 불러오기',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/ko/docs/Web/API/HTML_DOM_API/Microtask_guide'),

-- data/seed/concepts/javascript/json.md
('JSON.parse와 JSON.stringify', 'javascript', 'BEGINNER',
 'JSON은 데이터를 글자로 주고받기 위한 텍스트 형식이고, 내장 객체 `JSON`의 두 메서드가 JavaScript 값과 이 텍스트 사이를 오간다. `JSON.stringify`는 값을 JSON 텍스트로, `JSON.parse`는 JSON 텍스트를 값으로 바꾼다.',
 'JSON은 데이터를 편지처럼 글자로 옮겨 적는 정해진 양식이에요. `JSON.stringify`는 객체를 양식에 맞춰 글자로 받아 적고, `JSON.parse`는 받은 글자를 읽어 다시 객체로 만들어요.', '`JSON.stringify(값, 대체자, 들여쓰기)`는 `toJSON`과 대체자를 거쳐 JSON 텍스트를 만들고, `JSON.parse(텍스트, 복원자)`는 텍스트를 값으로 만든 뒤 복원자로 속성마다 손볼 기회를 준다. 문법 오류는 `SyntaxError`로 알린다.', 'JSON은 표현할 수 있는 타입을 일부러 적게 둔 교환 형식이라 언어와 시스템을 가리지 않는다. 그 대가로 날짜·큰 정수·컬렉션 같은 값은 양쪽이 변환 규칙을 미리 합의해야 하고, 이 합의가 API 계약의 일부가 된다.',
 '## 핵심
- JSON으로 나타낼 수 있는 값은 객체, 배열, 문자열, 유한한 숫자, `true`·`false`, `null` 여섯 가지다.
- 객체 속성 이름과 문자열은 반드시 큰따옴표로 감싼다. 주석, 끝 쉼표, 작은따옴표는 JSON 문법에 없다.
- `JSON.stringify`는 객체 속성 값이 `undefined`·함수·심볼이면 그 속성을 빼고, 배열 안에서는 `null`로 바꾼다. `NaN`과 `Infinity`도 `null`이 된다.
- `Date`처럼 `toJSON` 메서드가 있는 값은 그 메서드의 결과로 직렬화된다. `Date`는 ISO 형식 문자열이 된다.
- `JSON.parse`는 문법이 틀린 텍스트를 받으면 `SyntaxError`를 던진다.
- `JSON` 자체는 생성자가 아니다. `Math`처럼 메서드만 모아 둔 객체라 `new`로 만들 수 없다.

## 주의
- 직렬화한 뒤 다시 파싱해도 원래 값으로 돌아오지 않는 경우가 있다. `Date`는 문자열로, `Map`·`Set`은 빈 객체로 남는다.
- `BigInt` 값은 기본적으로 직렬화할 수 없어 `TypeError`가 난다.',
 '개념 카드 복습 계획을 서버에 저장한다고 해 볼게요. 화면에 있는 계획은 JavaScript 객체인데, 네트워크로는 글자만 보낼 수 있어요. 그래서 보내기 전에 `JSON.stringify`로 객체를 글자로 받아 적어요.

서버가 보내 준 답장도 글자로 와요. 이 글자를 `JSON.parse`로 읽으면 다시 객체가 되어서 `plan.conceptId`처럼 속성을 꺼내 쓸 수 있어요.

다만 이 양식에 적을 수 없는 것들이 있어요.
- 값이 정해지지 않은 `undefined` 속성이나 함수는 받아 적을 때 빠져요.
- 날짜(`Date`)는 `"2026-12-08T00:00:00.000Z"` 같은 글자로 바뀌고, 다시 읽어도 날짜가 아니라 글자로 남아요.
- 따옴표를 빼먹거나 마지막에 쉼표를 남긴 글자는 읽다가 오류가 나요.

## 용어
- JSON: 데이터를 글자로 적는 형식이에요. 이름은 JavaScript 객체 표기법의 영어 머리글자예요.
- 직렬화: 값을 보내거나 저장할 수 있게 글자로 바꾸는 일이에요.
- 파싱: 글자를 읽어 다시 값으로 만드는 일이에요.
- 속성: 객체 안의 `이름: 값` 한 쌍이에요.
- `SyntaxError`: 글자가 정해진 문법에 맞지 않을 때 나는 오류예요.

## 언제 보게 되나
`fetch`로 요청을 보낼 때 `body: JSON.stringify(데이터)`를 쓰는 코드, 응답을 `response.json()`으로 읽는 코드, 브라우저 저장소에 객체를 넣고 꺼낼 때 두 메서드를 짝으로 쓰는 코드에서 보게 돼요.', '## 핵심
- `stringify`의 둘째 인자가 배열이면 그 이름의 속성만 남긴다. 비밀번호 같은 필드를 빼고 보낼 때 쓸 수 있다.
- 둘째 인자가 함수(대체자)면 `(key, value)`를 받아 돌려준 값으로 직렬화한다. `undefined`를 돌려주면 그 속성이 빠진다.
- 셋째 인자에 숫자나 문자열을 주면 들여쓰기한 보기 좋은 텍스트가 나온다. 로그·디버깅용이다.
- `parse`의 둘째 인자(복원자)는 파싱이 끝난 값을 속성마다 받아 바꿀 수 있다. 날짜 문자열을 `Date`로 되돌리는 데 쓴다.

## 순서
`JSON.stringify(plan, 대체자)`는 값마다 이렇게 처리한다.
1. 값에 `toJSON` 메서드가 있으면 먼저 부른다. `Date`는 여기서 문자열이 된다.
2. 대체자 함수가 있으면 그 결과를 넘긴다. 맨 처음 호출은 키가 빈 문자열이고 값이 전체 객체다.
3. 결과가 직렬화할 수 없는 값이면 객체 속성은 빼고 배열 칸은 `null`로 쓴다.

`JSON.parse(text, 복원자)`는 반대로 텍스트 전체를 먼저 값으로 만든 다음, 가장 안쪽 속성부터 바깥쪽으로 복원자를 부르고 마지막에 빈 키와 최상위 값으로 한 번 더 부른다. 그래서 `9007199254740993` 같은 큰 정수는 복원자에 닿기 전에 이미 가까운 다른 숫자로 바뀌어 있다. 큰 정수를 지키는 가장 확실한 방법은 서버가 그 필드를 문자열로 보내게 하는 것이다.

## 주의
- 서버가 오류 페이지(HTML)를 돌려주면 그 텍스트를 파싱하다 `SyntaxError`가 난다. 외부에서 온 텍스트를 파싱할 때는 `try...catch`로 감싸고 실패했을 때의 기본값을 정해 두기를 권한다.
- 순환 참조가 있는 객체를 직렬화하면 `TypeError`가 난다.', '## 설계 의도
JSON은 JavaScript 리터럴 문법에서 출발했지만 타입과 문법을 일부러 좁혔다. 언어마다 다른 날짜·정수·함수 개념을 빼고 어느 시스템이든 해석할 수 있는 최소 공통분모만 남긴 것이다. 그래서 무엇을 어떤 모양으로 보낼지는 형식이 아니라 API 계약이 정한다.

## 대가
- 날짜: 문자열로만 오가므로 형식(ISO 8601 등)과 시간대를 계약에 적고, 받는 쪽에서 복원자나 별도 변환 함수로 바꾼다.
- 큰 정수: JavaScript 숫자는 2의 53제곱을 넘으면 정수를 정확히 나타내지 못한다. 그보다 큰 id를 JSON 숫자로 받으면 파싱 순간에 값이 바뀌므로, 이런 필드는 문자열로 주고받도록 서버와 맞춘다.
- `BigInt`·`Map`·클래스 인스턴스: 기본 직렬화가 없거나 정보가 사라진다. `toJSON`을 두거나 대체자·복원자 한 쌍으로 규칙을 정한다.

## 다른 선택지
- 깊은 복사가 목적이면 `JSON.parse(JSON.stringify(x))` 대신 `structuredClone(x)`를 쓰면 `Date`·`Map`·`Set`을 유지한다.
- 사람이 손으로 고치는 설정 파일처럼 주석이 필요한 곳은 JSON이 아닌 다른 형식을 고르는 편이 낫다.',
 '// 1) 회원가입 요청: 배열 대체자로 보낼 필드만 남긴다
const form = { email: "a@example.com", password: "pw1234!", nickname: "러너" };
console.log(JSON.stringify(form, ["email", "nickname"])); // {"email":"a@example.com","nickname":"러너"}

// 2) 빠지거나 바뀌는 값
const draft = { title: "클로저", memo: undefined, onSave() {}, score: NaN, tags: ["js", undefined] };
console.log(JSON.stringify(draft)); // {"title":"클로저","score":null,"tags":["js",null]}

// 3) Date는 문자열이 되고, 다시 읽어도 문자열이다
const plan = { conceptId: 12, nextReviewAt: new Date("2026-12-08T00:00:00Z") };
const text = JSON.stringify(plan);
console.log(text); // {"conceptId":12,"nextReviewAt":"2026-12-08T00:00:00.000Z"}
console.log(typeof JSON.parse(text).nextReviewAt); // string

// 복원자로 날짜 필드만 Date로 되돌린다
const revived = JSON.parse(text, (key, value) => (key === "nextReviewAt" ? new Date(value) : value));
console.log(revived.nextReviewAt instanceof Date, revived.nextReviewAt.getUTCDate()); // true 8

// 4) 들여쓰기 (디버깅용)
console.log(JSON.stringify({ level: "JUNIOR", ok: true }, null, 2));
// {
//   "level": "JUNIOR",
//   "ok": true
// }

// 5) 외부 텍스트 파싱은 실패를 대비한다
function parseOr(raw, fallback) {
  try {
    return JSON.parse(raw);
  } catch (e) {
    console.log(e.name); // SyntaxError
    return fallback;
  }
}
console.log(parseOr(''{"quizCount":3}'', {})); // { quizCount: 3 }
console.log(parseOr("{quizCount: 3,}", {})); // {} : 따옴표 없는 키·끝 쉼표
console.log(parseOr("<html>502</html>", {})); // {} : 오류 페이지

// 6) 큰 정수와 BigInt
console.log(JSON.parse("9007199254740993")); // 9007199254740992 : 정밀도 손실
try {
  JSON.stringify({ id: 1n });
} catch (e) {
  console.log(e.name); // TypeError
}',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Global_Objects/JSON'),

-- data/seed/concepts/javascript/map-set.md
('Map과 Set', 'javascript', 'BEGINNER',
 '`Set`은 겹치지 않는 값들의 모음이고, `Map`은 키마다 값 하나를 짝지어 두는 모음이다. 키와 값에 어떤 타입이든 쓸 수 있고 넣은 순서를 기억하므로, 중복 제거·소속 확인·실행 중에 생기는 키로 묶기에 알맞다.',
 '`Set`은 이름이 한 번씩만 적히는 출석부예요. 같은 이름을 또 적어도 한 줄로 남아요. `Map`은 번호표마다 물건 하나를 맡겨 두는 보관소예요. 번호표만 보여 주면 맡긴 물건을 바로 찾아 줘요.', '`Set`은 `add`·`has`·`delete`·`size`로 고유한 값을, `Map`은 `set`·`get`·`has`·`delete`·`size`로 타입을 바꾸지 않는 키-값 쌍을 다룬다. 둘 다 삽입 순서로 순회되며, 배열과는 `[...set]`·`new Set(arr)`, 객체와는 `Object.fromEntries`·`Object.entries`로 오간다.', '`Map`·`Set`은 객체와 배열로 흉내 내던 사전·집합을 전용 자료구조로 분리해 키 타입 변환, 상속된 키 충돌, 값 삭제 비용을 없앴다. 다만 JSON처럼 평범한 객체·배열만 다루는 형식과 만나는 경계에서는 변환 비용이 생긴다.',
 '## 핵심
- `Set`은 `add`로 넣고 `has`로 들어 있는지 확인하고 `delete`로 값을 바로 지운다. 같은 값을 다시 넣어도 하나로 남는다.
- `Map`은 `set(키, 값)`으로 넣고 `get(키)`로 꺼낸다. 없는 키는 `undefined`를 돌려준다. `has`·`delete`·`clear`도 있다.
- 두 모음 모두 항목 수를 `size` 속성으로 바로 알 수 있고, `for...of`로 돌면 넣은 순서대로 나온다. `Map`은 `[키, 값]` 쌍으로 나온다.
- 같은 값인지는 `===`와 거의 같게 판단하되, `NaN`은 `NaN`과 같다고 보고 `+0`과 `-0`도 같다고 본다.
- 객체를 키나 값으로 넣으면 내용이 아니라 그 객체 자체로 구별한다.

## 주의
- 일반 객체를 사전처럼 쓰면 키가 문자열(또는 심볼)로 바뀐다. 숫자 `12`를 넣어도 `"12"`가 된다. 키 타입을 지켜야 하면 `Map`을 쓴다.
- `JSON.stringify(map)`은 내용 없이 `{}`를 만든다. 서버로 보낼 때는 `Object.fromEntries(map)`이나 `[...map]`으로 바꾼 뒤 직렬화한다.',
 '복습 기능을 만든다고 해 볼게요. 회원이 퀴즈에서 틀린 개념을 모아 "다시 볼 목록"을 만들려고 해요.

같은 개념을 두 번 틀려도 목록에는 한 번만 있어야 하죠. 이럴 때 `Set`이 딱 맞아요. `Set`에 개념 번호를 넣으면 이미 있는 번호는 다시 들어가지 않아요. 다 본 개념은 번호로 바로 지울 수 있어요.

이번에는 "개념마다 몇 번 틀렸는지"를 세고 싶어요. 개념 번호(키)마다 틀린 횟수(값)를 붙여 두면 되는데, 이게 `Map`이에요. `get(번호)`로 지금까지 센 수를 꺼내고 1을 더해 `set`으로 다시 넣으면 돼요.

일반 객체로도 비슷하게 할 수 있지만, 객체는 숫자 번호를 몰래 글자로 바꿔 버려요. `Map`은 넣은 그대로 숫자로 기억해요.

## 용어
- 모음(컬렉션): 값 여러 개를 담는 자료 묶음이에요.
- 키: 값을 찾을 때 쓰는 번호표예요.
- 값: 키에 붙여 둔 데이터예요.
- 중복: 같은 값이 두 번 이상 있는 것이에요.
- 순회: 모음의 항목을 처음부터 하나씩 꺼내 보는 것이에요.
- 직렬화: 데이터를 서버로 보내거나 저장하려고 글자(JSON)로 바꾸는 일이에요.

## 언제 보게 되나
체크박스로 고른 항목 번호를 모아 두는 코드, 태그 목록의 중복을 지우는 `[...new Set(tags)]`, 서버 응답을 id별로 찾아 쓰려고 미리 `Map`에 담아 두는 코드에서 보게 돼요.', '## 핵심
- `new Set(배열)`·`new Map([[키, 값], ...])`처럼 순회 가능한 값으로 바로 만들 수 있다. `Object.entries(obj)`의 결과도 `Map` 생성자에 넣을 수 있다.
- `map.keys()`·`map.values()`·`map.entries()`는 반복자를 돌려준다. 배열 메서드를 쓰려면 `[...map.values()]`로 펼친다.
- 최근 표준에는 `Set`끼리 비교하는 `union`·`intersection`·`difference` 메서드가 추가되었다. 지원하지 않는 실행 환경이 있을 수 있으니 대상 브라우저를 확인한다.
- 객체 키는 같은 참조여야 찾는다. 서버에서 다시 받은 같은 내용의 객체로는 `get`이 실패하므로, 이런 경우 키로 객체 대신 id를 쓴다.

## 순서
예제에서 오답 수를 세는 흐름이다.
1. 빈 `Map`을 만든다.
2. 결과를 돌며 맞은 문제는 건너뛴다.
3. `get(conceptId)`로 지금 수를 읽고, 처음 보는 키면 `undefined`이므로 `?? 0`으로 바꾼다.
4. 1을 더해 `set`으로 덮어쓴다. 같은 키에 `set`하면 순서는 처음 넣은 자리 그대로다.
5. 다 모은 뒤 `Object.fromEntries`로 객체로 바꿔 API에 보낸다.

`?? 0`을 쓰는 이유는 `get`이 "키 없음"을 `undefined`로 알려 주기 때문이다. `||`를 써도 결과는 같지만 값으로 0을 저장하는 맵에서는 `??`가 의도를 정확히 드러낸다.

## 주의
- `map[키] = 값`처럼 대괄호로 넣으면 `Map` 항목이 아니라 객체 속성이 생긴다. `get`으로 꺼낼 수 없으니 항상 `set`을 쓴다.
- `size`는 메서드가 아니라 속성이다. `map.size()`처럼 부르면 `TypeError`가 난다.', '## 설계 의도
예전 코드는 "id로 찾기"를 `{}`로, "중복 없는 목록"을 배열로 흉내 냈다. 그러면 개념 번호가 몰래 문자열이 되고, `"constructor"` 같은 이름이 물려받은 속성과 부딪히고, 목록에서 하나를 지울 때마다 위치부터 찾아야 했다. `Map`·`Set`은 "찾기용 모음"이라는 역할만 맡는 타입이라, 키를 넣은 그대로 비교하고, 개수를 바로 알려 주고, 넣은 순서대로 돌려준다.

## 대가
- 경계 변환: JSON·`localStorage`·API 본문은 객체·배열만 다루므로 저장·전송할 때마다 변환 코드가 붙는다.
- 키가 미리 정해진 레코드(회원 정보처럼 필드 이름이 고정된 데이터)는 객체가 더 읽기 쉽고 구조 분해와도 잘 맞는다. 항목을 자주 넣고 빼는 사전, 실행 중에 생기는 키에 `Map`을 쓰는 편이 좋다.

## 다른 선택지
- `WeakMap`·`WeakSet`: 화면 요소나 응답 객체처럼 언젠가 버려질 객체에 계산 결과를 붙여 둘 때 쓴다. 키로는 객체(또는 `Symbol.for`로 등록하지 않은 심볼)만 받으며, 그 객체를 아무도 쓰지 않게 되면 붙여 둔 값도 함께 치워질 수 있다. 언제 치워질지 모르므로 순회도 `size`도 없다.
- 클래스 `#` 필드: 인스턴스마다 숨긴 값을 두는 것이 목적이라면 `WeakMap`보다 `#` 필드가 읽기 쉽다.',
 '// 퀴즈 결과에서 개념별 오답 수 세기
const results = [
  { conceptId: 12, correct: false },
  { conceptId: 7, correct: true },
  { conceptId: 12, correct: false },
  { conceptId: 30, correct: false },
];
const wrongByConcept = new Map();
for (const r of results) {
  if (r.correct) continue;
  wrongByConcept.set(r.conceptId, (wrongByConcept.get(r.conceptId) ?? 0) + 1);
}
console.log(wrongByConcept.get(12), wrongByConcept.get(7)); // 2 undefined
console.log([...wrongByConcept.keys()]); // [ 12, 30 ] : 숫자 키 그대로

// 객체는 키를 문자열로 바꾼다
const asObject = {};
asObject[12] = 2;
console.log(Object.keys(asObject)); // [ ''12'' ]

// API로 보낼 때는 객체로 바꾼다
console.log(JSON.stringify(wrongByConcept)); // {}
console.log(JSON.stringify(Object.fromEntries(wrongByConcept))); // {"12":2,"30":1}

// Set: 다시 볼 개념 목록
const reviewQueue = new Set([12, 30]);
reviewQueue.add(12); // 이미 있어서 그대로
reviewQueue.add(7);
reviewQueue.delete(30); // 값으로 바로 지운다
console.log([...reviewQueue], reviewQueue.size); // [ 12, 7 ] 2

// 집합 비교 (최근 표준 메서드)
const bookmarked = new Set([7, 44]);
console.log([...reviewQueue.intersection(bookmarked)]); // [ 7 ]
console.log([...reviewQueue.union(bookmarked)]); // [ 12, 7, 44 ]

// 객체 키는 같은 객체여야 찾는다
const card = { id: 12 };
const openedAt = new Map([[card, "12-06"]]);
console.log(openedAt.get(card), openedAt.get({ id: 12 })); // 12-06 undefined

// NaN도 하나로 본다
console.log(new Set([NaN, NaN, 0, -0]).size); // 2',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Keyed_collections'),

-- data/seed/concepts/javascript/optional-chaining-nullish.md
('옵셔널 체이닝과 널 병합 (?.·??)', 'javascript', 'BEGINNER',
 '`?.`는 왼쪽 값이 `null`이나 `undefined`일 때 속성 읽기·호출을 멈추고 `undefined`를 돌려주는 연산자이고, `??`는 왼쪽이 `null`·`undefined`일 때만 오른쪽 값을 쓰는 연산자다. 응답이 덜 왔거나 일부가 빠진 데이터를 화면에 안전하게 보여 줄 때 함께 쓴다.',
 '`?.`는 "있으면 열어 보고, 없으면 멈춰요"라는 조심스러운 점이에요. 값이 없으면 오류 대신 `undefined`를 줘요. `??`는 그렇게 비어 버린 자리에 넣을 대신할 값을 정해 줘요.', '`a?.b`, `a?.[i]`, `a?.()`는 `a`가 `null`·`undefined`면 나머지를 평가하지 않고 `undefined`가 된다. `x ?? y`는 `x`가 `null`·`undefined`일 때만 `y`를 쓰므로, 퀴즈 점수 `0`처럼 의미 있는 거짓 값을 지킨다.', '`?.`와 `??`는 "없을 수 있음"을 식 안에 적게 해 방어 분기를 줄인다. 대신 반드시 있어야 할 값에 붙이면 오류가 나야 할 자리를 `undefined`로 덮어, 원인과 증상이 멀리 떨어진 버그가 된다.',
 '## 핵심
- `?.`에는 세 모양이 있다. 속성 `analysis?.project`, 대괄호 `concepts?.[0]`, 호출 `onGraded?.(isRight)`.
- 왼쪽이 `null`·`undefined`이면 그 뒤에 이어진 접근·호출 전체를 건너뛰고 결과는 `undefined`다. 대괄호 안 식이나 인자도 평가하지 않는다.
- 왼쪽에 값이 있으면 보통의 `.`과 똑같이 동작한다.
- `??`는 `0`, 빈 문자열, `false`를 그대로 둔다. 이런 값까지 바꾸는 `||`와 다른 점이다.

## 주의
- `?.`는 읽기 전용이다. `analysis?.title = ''새 제목''`처럼 할당 왼쪽에 두면 문법 오류다.
- `plugin.init?.()`는 `init`이 `null`·`undefined`일 때만 멈춘다. 함수가 아닌 다른 값이 들어 있으면 TypeError가 난다.
- `??`를 `||`·`&&`와 괄호 없이 한 식에 섞으면 문법 오류다. 어느 쪽을 먼저 할지 괄호로 적는다.',
 '어두운 복도에서 문을 하나씩 열며 지나간다고 생각해 보세요. 보통의 점(`.`)은 문이 없어도 손잡이를 잡으려다 넘어져요. 프로그램에서는 이게 TypeError라는 오류로 멈추는 거예요. `?.`는 손전등을 비춰 문이 있을 때만 열고, 없으면 거기서 멈춰 "없음(`undefined`)"을 들고 돌아와요.

예제의 `analysis?.project?.owner?.nickname`은 분석 결과, 프로젝트, 주인 정보를 차례로 비춰 봐요. 분석 결과가 아직 안 왔으면(`null`) 첫 칸에서 멈추고, 주인 정보만 빠져 있으면 그 칸에서 멈춰요.

`??`는 빈손으로 돌아왔을 때 대신 내밀 값을 정해 두는 거예요. 뒤에 `?? ''알 수 없음''`을 붙이면 화면에 빈칸 대신 ''알 수 없음''이 보여요. 비슷해 보이는 `||`는 숫자 0도 "없음"으로 봐서, 퀴즈를 0개 맞힌 기록을 ''기록 없음''으로 바꿔 버려요. 0을 살려야 할 때는 `??`를 쓰기를 권해요.

## 용어
- `null`·`undefined`: "값이 없음"을 뜻하는 두 값이에요
- 속성: 객체 안에 이름을 붙여 넣어 둔 값 (`project.name`의 `name`)
- TypeError: 없는 것의 속성을 읽거나 함수가 아닌 것을 부를 때 나는 오류
- 콜백: 다른 함수에 넘겨 두고 나중에 불러 달라고 맡기는 함수
- 연산자: `+`, `.`, `??`처럼 값을 가지고 계산하거나 꺼내는 기호

## 이게 왜 필요해요?
화면은 서버 응답보다 먼저 그려지는 경우가 있어요. 그 잠깐 동안 데이터가 비어 있어도 화면 전체가 멈추지 않게 하려면, 비어 있을 수 있는 자리마다 이렇게 조심스럽게 꺼내야 해요.', '## 핵심
- `a?.b`는 의미상 "`a`가 `null`이나 `undefined`면 `undefined`, 아니면 `a.b`"와 같다. 왼쪽 식은 한 번만 평가된다.
- 건너뛰기는 이어진 체인 끝까지 적용된다. `analysis?.project.owner`에서 `analysis`가 `null`이면 뒤의 `.owner`도 읽지 않는다. 반대로 `analysis`는 있는데 `project`가 비면 `.owner`에서 TypeError가 나므로 비어 있을 수 있는 칸마다 `?.`를 붙인다.
- 선택 콜백은 `if (onGraded) onGraded(isRight)` 대신 `onGraded?.(isRight)`로 쓸 수 있다. 예제의 `submitAnswer`는 콜백 없이 불러도 오류가 없다.
- `?.`가 지켜 주는 것은 값이 비어 있는 경우뿐이다. `let`·`const` 등으로 선언조차 하지 않은 이름에 `notDeclared?.x`를 쓰면 이름을 찾는 단계에서 ReferenceError가 난다.

## 순서
`analysis?.concepts?.[0]?.name ?? ''추출된 개념 없음''`은 이렇게 계산된다.
1. `analysis`를 평가한다. 비어 있으면 체인 전체가 `undefined`가 되고 4번으로 간다.
2. `concepts`를 읽고, 비어 있으면 대괄호 안 식을 평가하지 않고 `undefined`로 4번에 간다.
3. `[0]`, `.name`을 차례로 같은 방식으로 읽는다. 빈 배열이면 `[0]`이 `undefined`라 `.name`에서 멈춘다.
4. `??`가 결과를 받아 `null`·`undefined`면 오른쪽 기본값을 쓴다.

왼쪽 검사 직후에 멈추므로 예제의 `noQuiz?.goTo(nextQuizId())`는 인자인 `nextQuizId()`를 아예 부르지 않는다.

## 주의
- `count || 10`은 `0`도 10으로 바꾼다. 개수·점수처럼 0이 의미 있는 값이면 `count ?? 10`을 쓰기를 권한다.
- `(a || b) ?? c`처럼 괄호를 넣어야 `??`를 `||`와 섞을 수 있다.', '## 설계 판단
`?.`는 확인과 접근을 한 연산자로 묶고, 왼쪽이 비면 체인 나머지를 통째로 건너뛰게 정의되었다. 덕분에 `a && a.b && a.b.c` 같은 반복 확인이 사라지고 왼쪽 식이 한 번만 평가된다. `??`는 `||`가 `0`·빈 문자열을 기본값으로 덮던 문제를 따로 풀기 위해 `null`·`undefined`에만 반응하게 나뉘었고, 둘을 괄호 없이 섞지 못하게 해 우선순위 혼동을 막았다.

## 대가
"없어도 되는 값"과 "없으면 버그인 값"의 구분이 코드에서 사라지기 쉽다. 로그인한 회원 id처럼 반드시 있어야 하는 값에 `?.`를 붙이면 빠진 값이 `undefined`로 계속 흘러가, 엉뚱한 API 경로나 빈 화면으로 한참 뒤에 드러난다.

## 다른 선택지
- 이른 반환·예외(`if (!analysis) throw ...`): 값이 없을 때 할 일이 정해져 있거나 없으면 안 되는 값이면 분기가 의도를 드러낸다.
- 데이터 경계에서 한 번 정규화: 응답을 받는 함수에서 빈 칸을 기본값으로 채워 두면 화면 코드 곳곳에 `?.`를 흩뿌리지 않아도 된다.',
 '// /api/analyses/:id 응답이 오는 단계별 모습을 흉내 낸 값
const loading = null;
const partial = { project: { name: ''vibe-todo'' }, concepts: [] };
const done = {
  project: { name: ''vibe-todo'', owner: { nickname: ''해나'' } },
  concepts: [{ name: ''클로저'', quiz: { total: 4, correct: 0 } }],
};

function headline(analysis) {
  const owner = analysis?.project?.owner?.nickname ?? ''알 수 없음'';
  const top = analysis?.concepts?.[0]?.name ?? ''추출된 개념 없음'';
  return `${owner} · ${top}`;
}
console.log(headline(loading)); // 알 수 없음 · 추출된 개념 없음
console.log(headline(partial)); // 알 수 없음 · 추출된 개념 없음
console.log(headline(done)); // 해나 · 클로저

// 0은 빈 값이 아니다: || 와 ?? 차이
const correct = done.concepts[0].quiz.correct;
console.log(correct || ''기록 없음''); // 기록 없음 : 0을 잃는다
console.log(correct ?? ''기록 없음''); // 0

// 선택 콜백: 넘겨받았을 때만 부른다
function submitAnswer(answer, { onGraded } = {}) {
  const isRight = answer?.trim() === ''렉시컬 스코프'';
  onGraded?.(isRight);
  return isRight;
}
submitAnswer('' 렉시컬 스코프'', { onGraded: (ok) => console.log(''채점:'', ok) }); // 채점: true
console.log(submitAnswer(undefined)); // false : 콜백이 없어도 오류가 없다

// 왼쪽이 비면 뒤에 이어진 호출의 인자도 계산하지 않는다
let issued = 0;
const nextQuizId = () => ++issued;
const noQuiz = undefined;
noQuiz?.goTo(nextQuizId());
console.log(issued); // 0

// 값은 있는데 함수가 아니면 ?.()도 막아 주지 않는다
const plugin = { init: ''준비됨'' };
try {
  plugin.init?.();
} catch (e) {
  console.log(e.constructor.name); // TypeError
}

// ??와 ||를 섞을 때는 괄호가 필요하다
const label = (partial.title || null) ?? ''제목 없음'';
console.log(label); // 제목 없음',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/ko/docs/Web/JavaScript/Reference/Operators/Optional_chaining'),

-- data/seed/concepts/javascript/regex.md
('정규 표현식', 'javascript', 'BEGINNER',
 '정규 표현식은 "어떤 모양의 글자인가"를 기호로 적은 검색 규칙이다. JavaScript에서는 `RegExp` 객체이며, 입력 형식 검사, 문자열에서 필요한 부분 꺼내기, 일정한 모양의 글자 바꾸기에 쓴다.',
 '정규 표현식은 글자 모양을 설명하는 암호 같은 메모예요. "숫자만 4개" 같은 조건을 짧은 기호로 적어 두면, 컴퓨터가 입력이 그 조건에 맞는지 확인하거나 글 속에서 맞는 부분을 찾아 줘요.', '리터럴이나 `new RegExp`로 만든 패턴을 `test`로 검사하고, `match`·`matchAll`·`exec`로 일치와 괄호 그룹을 꺼내고, `replace`로 바꾼다. `g` 플래그가 붙으면 `match`의 결과 모양이 달라지고 정규식 객체가 `lastIndex` 상태를 가진다.', '정규식은 짧게 많은 것을 표현하는 만큼 읽고 고치기 어려운 코드가 되기 쉽다. 이름 붙은 그룹과 작은 패턴 여러 개로 의도를 드러내고, 실행 중에 조립하는 패턴은 입력 이스케이프와 `g` 플래그의 상태를 함께 관리해야 한다.',
 '## 핵심
- 만드는 방법은 두 가지다. 슬래시 사이에 쓰는 리터럴 `/^\\d+$/`은 패턴이 코드에 고정될 때, `new RegExp(문자열, 플래그)`는 패턴 일부를 실행 중에 정할 때 쓴다.
- 패턴은 글자 종류(`\\d` 숫자, `\\w` 영문·숫자·밑줄, `\\s` 공백, `[가-힣]` 같은 범위), 반복 횟수(`?` `*` `+` `{2,12}`), 위치(`^` 시작, `$` 끝), 괄호 묶음으로 짠다.
- 플래그는 검색 방식을 바꾼다. `g`는 모든 일치, `i`는 대소문자 무시, `m`은 `^`·`$`를 줄 단위로, `u`는 유니코드 단위 해석을 켠다.
- 정규식을 받는 메서드는 정규식 쪽(`test`·`exec`)과 문자열 쪽(`match`·`matchAll`·`replace`·`replaceAll`·`search`·`split`)으로 나뉜다.
- `.`·`*`·`+`·`?`·`(`·`[`처럼 문법에 쓰이는 글자를 그대로 찾으려면 앞에 `\\`를 붙인다.

## 주의
- `new RegExp`에 문자열로 패턴을 주면 문자열 안에서 `\\`가 한 번 소비된다. `\\d`를 쓰려면 `"\\\\d"`처럼 두 번 적는다.
- `"feat("`로 시작하는지, `"TODO"`가 들어 있는지처럼 정해진 글자만 확인할 때는 정규식을 꺼내지 않는다. `startsWith`·`includes`는 괄호나 점을 그냥 글자로 받으므로 실수할 곳이 없다.',
 '회원가입 화면에서 닉네임은 "한글·영문·숫자로 2~12자"만 허용한다고 해 볼게요. 이 조건을 글로 쓰면 길지만, 정규 표현식으로는 `/^[가-힣A-Za-z0-9]{2,12}$/` 한 줄이에요.

기호를 하나씩 읽어 볼게요.
- `^`와 `$`: 처음부터 끝까지 전부 검사하라는 표시예요. 빼면 중간에 맞는 부분만 있어도 통과해요.
- `[가-힣A-Za-z0-9]`: 대괄호 안의 글자 중 하나라는 뜻이에요.
- `{2,12}`: 바로 앞 조건이 2번 이상 12번 이하 반복된다는 뜻이에요.

이 규칙에 `test("바이브러너")`처럼 입력을 넣으면 맞는지 `true`·`false`로 알려 줘요. 공백이 들어간 닉네임은 대괄호 목록에 공백이 없으니 `false`가 나와요.

## 용어
- 패턴: 찾고 싶은 글자 모양을 적은 규칙이에요.
- 리터럴: `/abc/`처럼 슬래시 사이에 패턴을 바로 적은 형태예요.
- 플래그: 패턴 끝에 붙이는 설정 글자예요. `i`는 대소문자를 가리지 않게 해요.
- 일치: 문자열 중에서 패턴에 맞은 부분이에요.
- 이스케이프: 특별한 뜻이 있는 기호를 평범한 글자로 쓰려고 앞에 `\\`를 붙이는 일이에요.
- 그룹: 괄호로 묶은 부분이에요. 맞은 글자를 따로 꺼낼 수 있어요.

## 언제 보게 되나
입력 폼 검사, 서버 로그나 응답 문자열에서 숫자·경로만 뽑는 코드, 날짜 표시 형식을 바꾸는 코드, 검색어를 강조하는 코드에서 만나게 돼요.', '## 핵심
- `match`는 `g`가 없으면 첫 일치 하나를 배열로 주고 그 안에 괄호 그룹, `index`, `groups`가 들어 있다. `g`가 있으면 일치한 문자열만 모은 배열을 준다. 없으면 둘 다 `null`이다.
- 모든 일치의 그룹과 위치가 필요하면 `matchAll`을 쓴다. `g` 플래그가 있는 정규식만 받고 반복자를 돌려준다.
- `(?<이름>...)`으로 그룹에 이름을 붙이면 `m.groups.이름`으로 꺼낼 수 있다. `replace`의 바꿀 문자열에서는 `$1`·`$<이름>`으로 그룹을 참조한다.
- 바꿀 문자열 대신 함수를 넘기면 일치마다 그 함수의 반환값으로 바꾼다.

## 순서
`g`(또는 `y`) 플래그가 있는 정규식으로 `test`나 `exec`를 부르면:
1. 정규식 객체의 `lastIndex` 위치부터 찾는다(처음에는 0).
2. 찾으면 `lastIndex`를 일치가 끝난 바로 뒤로 옮긴다.
3. 다음 호출은 옮긴 위치부터 찾는다. 다른 문자열을 넣어도 그 위치에서 시작한다.
4. 못 찾으면 결과가 `false`·`null`이 되고 `lastIndex`는 0으로 돌아간다.

이 상태가 정규식 객체에 남기 때문에, `g`를 붙인 상수 정규식으로 `test`를 반복하면 같은 입력인데도 `true`와 `false`가 번갈아 나온다. 형식 검사용 정규식에는 `g`를 붙이지 않는다.

## 주의
- 리터럴 안에서 `/`를 찾을 때는 `\\/`로 쓴다. 이스케이프하지 않으면 패턴이 거기서 끝난 것으로 읽힌다.
- `replaceAll`에 정규식을 넘길 때는 `g` 플래그가 있어야 한다. 없으면 `TypeError`가 난다.', '## 설계 의도
정규식은 언어 안의 작은 언어다. `/.../` 리터럴로 적은 패턴은 코드의 일부라 ESLint 같은 도구가 미리 살펴볼 수 있고 잘못 쓰면 파일을 불러오는 순간 오류가 난다. 반면 `new RegExp`는 문자열을 받아 실행 중에 패턴을 만들므로, 사용자가 입력한 검색어처럼 미리 알 수 없는 패턴에만 쓴다. 패턴 객체 하나를 여러 문자열 메서드가 공유하는 구조라서, 플래그 하나가 메서드 결과의 모양과 객체 상태를 함께 바꾼다.

## 대가
- 패턴이 길어질수록 검토와 수정이 어렵다. 그룹에 이름을 붙이고, 한 줄에 모든 규칙을 넣기보다 검사를 여러 단계로 나누면 오류 메시지도 구체적으로 줄 수 있다.
- 패턴 문법을 모르는 입력이 들어오면 결과가 엉뚱해지거나 생성 자체가 `SyntaxError`로 실패한다.

## 다른 선택지
- 입력 이스케이프: `RegExp.escape(입력)`으로 문법 글자를 무력화한 뒤 패턴에 넣는다. 최근 표준에 들어온 메서드라 지원하지 않는 환경이 있으면 직접 이스케이프 함수를 둔다.
- 유니코드: 이모지처럼 코드 단위 두 개로 이루어진 글자를 한 글자로 다루거나 `\\p{L}` 같은 속성 이스케이프를 쓰려면 `u` 또는 `v` 플래그를 켠다.
- 파서: 중첩 구조(괄호 짝, HTML)를 다루는 일은 정규식보다 전용 파서가 맞다.

## 위험
여러 군데에서 `g` 정규식 상수를 공유하면 앞 호출이 남긴 `lastIndex`가 다음 호출 결과를 바꾼다. 상태가 필요 없으면 `g`를 빼고, 필요하면 호출 지점마다 새 객체를 만들거나 `matchAll`을 쓴다.',
 '// 1) test: 닉네임 형식 (한글·영문·숫자 2~12자)
const NICKNAME = /^[가-힣A-Za-z0-9]{2,12}$/;
console.log(NICKNAME.test("바이브러너"), NICKNAME.test("a"), NICKNAME.test("공백 있음")); // true false false

// 2) 이름 붙은 그룹: 커밋 메시지 "타입(범위): 요약" 나누기
const COMMIT = /^(?<type>feat|fix|docs|chore)\\((?<scope>[\\w-]+)\\): (?<subject>.+)$/;
const c = "feat(WP-7): 복습 계획 API".match(COMMIT);
console.log(c.groups.type, c.groups.scope, c.groups.subject); // feat WP-7 복습 계획 API
console.log("그냥 고침".match(COMMIT)); // null

// 3) matchAll: 로그에서 API 경로와 상태 코드를 모두 꺼내기
const log = "GET /api/concepts 200 | POST /api/quizzes 201 | GET /api/reviews 404";
for (const hit of log.matchAll(/(GET|POST) (\\/api\\/\\w+) (\\d{3})/g)) {
  console.log(hit[2], hit[3], hit.index); // /api/concepts 200 0, /api/quizzes 201 24, ...
}
console.log(log.match(/\\d{3}/g)); // [ ''200'', ''201'', ''404'' ] : g면 문자열만

// 4) replace: 그룹 참조로 날짜 표시 바꾸기
console.log("2026-12-06".replace(/(\\d{4})-(\\d{2})-(\\d{2})/, "$1년 $2월 $3일")); // 2026년 12월 06일

// 5) g 플래그 + test의 lastIndex 함정
const HAS_TODO = /TODO/g;
console.log(HAS_TODO.test("TODO 채점"), HAS_TODO.lastIndex); // true 4
console.log(HAS_TODO.test("TODO 채점"), HAS_TODO.lastIndex); // false 0

// 6) 생성자: 문자열에서는 \\를 두 번
const DIGITS = new RegExp("^\\\\d{4}$");
console.log(DIGITS.test("2026")); // true

// 7) 검색어 강조: 입력은 이스케이프한 뒤 패턴에 넣는다
function highlight(title, keyword) {
  const re = new RegExp(RegExp.escape(keyword), "gi");
  return title.replace(re, (s) => `[${s}]`);
}
console.log(highlight("C++ 포인터와 c++ 참조", "c++")); // [C++] 포인터와 [c++] 참조
try {
  new RegExp("c++"); // 이스케이프하지 않으면 패턴 문법 오류
} catch (e) {
  console.log(e.name); // SyntaxError
}',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Regular_expressions'),

-- data/seed/concepts/javascript/template-literals.md
('템플릿 리터럴', 'javascript', 'BEGINNER',
 '템플릿 리터럴은 백틱으로 감싼 문자열로, 안에 `${식}`을 두면 그 식의 결과가 문자열에 끼워진다. 줄바꿈도 적은 그대로 들어가서 API 경로, 안내 문구, 여러 줄 메시지를 `+` 없이 만들 때 쓴다.',
 '템플릿 리터럴은 빈칸이 뚫린 문장 도장이에요. 백틱(`)으로 문장을 쓰고 `${solved}`처럼 빈칸을 두면, 찍을 때마다 그 자리에 지금 값이 채워진 문자열이 나와요. 여러 줄도 엔터 친 그대로 들어가요.', '백틱 안의 `${}`에 임의의 식을 넣어 문자열을 조립하고, 줄바꿈·들여쓰기도 그대로 담는다. 태그 함수를 앞에 붙이면 조각 배열과 값들을 받아 결과를 직접 만든다. `String.raw`는 백슬래시를 해석하지 않은 원문을 돌려준다.', '템플릿 리터럴은 고정된 조각과 바뀌는 값을 문법 수준에서 나눈다. 태그 함수로 그 경계에서 인코딩·캐시를 걸 수 있지만, 태그 없는 템플릿은 아무것도 이스케이프하지 않으므로 HTML·쿼리를 조립할 때는 책임이 쓰는 쪽에 남는다.',
 '## 핵심
- `${}` 안에는 변수뿐 아니라 계산, 함수 호출, 삼항 연산자 같은 식이 들어갈 수 있다. 결과는 문자열로 바뀌어 그 자리에 들어간다.
- 백틱 안에서 엔터로 줄을 바꾸면 줄바꿈 문자가, 들여쓰기하면 그 공백까지 문자열에 들어간다.
- 객체를 그대로 넣으면 문자열 변환 결과인 `[object Object]`가 나온다. 내용을 보이려면 `JSON.stringify`처럼 직접 문자열로 만든다.
- 템플릿 바로 앞에 함수 이름을 붙이면 태그드 템플릿이 된다. 그 함수가 문자열 조각과 끼울 값들을 따로 받아 결과를 직접 만든다.

## 주의
- 글자 그대로의 백틱이나 `${`를 쓰려면 앞에 백슬래시를 붙인다.
- 템플릿은 값을 끼워 넣기만 하고 이스케이프하지 않는다. 사용자 입력을 HTML이나 쿼리 문자열에 그대로 끼우면 안 되고, 용도에 맞는 인코딩을 거쳐야 한다.',
 '이름과 날짜 칸이 비어 있는 도장을 떠올려 보세요. 도장 틀은 그대로 두고 칸에 들어갈 글자만 바꿔 찍으면 매번 다른 문장이 나와요. 템플릿 리터럴이 이 도장이에요. 문장 전체를 백틱(`)으로 감싸고, 바뀌는 칸에 `${ }`를 두면 돼요.

예제에서 `` `정답률 ${Math.round((solved / total) * 100)}%` ``는 칸 안에서 계산까지 해요. 10문제 중 7문제를 맞혔으면 "정답률 70%"가 찍혀요. `+`로 `''정답률 '' + 70 + ''%''`처럼 조각을 이어 붙이던 것보다 완성될 문장이 한눈에 보여요.

엔터를 쳐서 여러 줄로 쓰면 줄바꿈이 그대로 들어가요. 예제의 복습 알림처럼 목록 모양 문구를 만들 때 편해요. 대신 줄 앞에 넣은 띄어쓰기도 같이 들어가니 들여쓰기에 주의해요.

## 용어
- 백틱: 키보드 숫자 1 왼쪽에 있는 ` 기호예요
- 문자열: 따옴표나 백틱으로 감싼 글자 값
- 식: 계산하면 값이 하나 나오는 코드 조각 (`solved / total`, `badge(3)`)
- 삼항 연산자: `조건 ? 참일 때 : 거짓일 때` 모양으로 둘 중 하나를 고르는 식
- 이스케이프: 특별한 뜻이 있는 기호 앞에 `\\`를 붙여 글자 그대로 쓰게 하는 것
- 인코딩: 주소 같은 곳에 넣어도 문제가 없게 글자를 안전한 모양으로 바꾸는 일

## 이게 왜 필요해요?
`+`로 이어 붙이면 띄어쓰기 하나를 빠뜨려 "정답률70%"가 되는 실수가 생기기 쉬워요. 템플릿은 결과 모양 그대로 적으니 이런 실수가 눈에 잘 띄어요.', '## 핵심
- 태그드 템플릿 `` query`/concepts?q=${keyword}&level=${level}` ``은 `query(조각 배열, keyword, level)` 호출과 같다. 조각 배열은 `[''/concepts?q='', ''&level='', '''']`이고, 길이는 항상 값 개수보다 하나 많다. `${}`가 맨 끝에 오면 마지막 조각이 빈 문자열이 된다.
- 조각 배열에는 `raw` 속성이 있어 백슬래시를 해석하지 않은 원문이 들어 있다. `String.raw`는 이 원문으로 문자열을 만들어, 예제처럼 정규식 패턴의 `\\d`를 두 번 쓰지 않아도 된다.
- 같은 위치에 적힌 태그드 템플릿은 몇 번을 실행해도 같은 조각 배열 객체를 넘긴다. 이 배열은 얼려 있어 바꿀 수 없다.
- 태그 함수의 반환값이 식 전체의 값이다. 문자열이 아니어도 된다.

## 순서
예제의 `` query`/concepts?q=${keyword}&level=${level}` ``는 이렇게 실행된다.
1. `${}` 안의 `keyword`, `level`을 앞에서부터 평가한다.
2. 템플릿을 `${}` 경계로 나눈 조각 배열을 준비한다.
3. `query`를 조각 배열과 1번 값들로 호출한다.
4. `query`는 조각은 그대로, 값은 `encodeURIComponent`로 바꿔 이어 붙인다. 그래서 `level`에 든 `&`·`=`가 쿼리를 깨뜨리지 못한다.

## 주의
- 태그 없는 템플릿에서 `\\u`처럼 잘못된 이스케이프는 문법 오류다. 태그드 템플릿에서는 그 조각이 해석본에서 `undefined`가 되고 `raw`에는 원문이 남는다.
- `+` 연결은 값을 먼저 원시값으로 바꾸는데 이때 `valueOf`를 먼저 보고, 템플릿은 바로 문자열로 바꿔 `toString`을 먼저 본다. 두 메서드를 다르게 정의한 객체는 결과가 다를 수 있다.', '## 설계 판단
태그드 템플릿은 개발자가 적은 고정 조각과 실행 중에 들어오는 값을 함수 인자로 나눠 준다. 덕분에 "조각은 믿고 값만 이스케이프한다"는 규칙을 태그 함수 한 곳에 둘 수 있고, 같은 위치의 조각 배열이 늘 같은 객체라 그 배열을 키로 파싱 결과를 캐시할 수도 있다.

## 대가
- 태그 없는 템플릿은 보기에는 안전한 조립처럼 보여도 아무것도 이스케이프하지 않는다. 사용자 입력을 HTML이나 쿼리에 그대로 끼우는 코드는 템플릿을 써도 주입 위험이 그대로다.
- 태그드 템플릿의 결과와 규칙은 태그 함수가 정하므로, 읽는 사람은 태그 정의를 열어 봐야 의미를 안다.
- 세미콜론을 생략하는 스타일에서는 백틱으로 시작하는 줄이 앞줄 식의 태그드 템플릿으로 이어져 읽힐 수 있다.

## 다른 선택지
- 쿼리 문자열은 `URLSearchParams`로 만들면 인코딩을 직접 챙기지 않아도 된다.
- 화면에 넣을 사용자 텍스트는 HTML 문자열로 조립하지 않고 텍스트로 넣는 API(`textContent` 등)를 쓰는 편이 안전하다.',
 'const API = ''/api'';

// 경로 조립: 완성될 모양이 그대로 보인다
const fileUrl = (analysisId, fileId) => `${API}/analyses/${analysisId}/files/${fileId}`;
console.log(fileUrl(12, 7)); // /api/analyses/12/files/7

// ${} 안에는 식이 들어간다: 계산, 함수 호출, 삼항 연산자
const solved = 7;
const total = 10;
console.log(`정답률 ${Math.round((solved / total) * 100)}% (${solved}/${total})`); // 정답률 70% (7/10)
const badge = (streak) => `${streak}일 연속${streak >= 7 ? '' · 목표 달성'' : ''''}`;
console.log(badge(3)); // 3일 연속
console.log(badge(8)); // 8일 연속 · 목표 달성

// 여러 줄: 줄바꿈과 들여쓰기 공백이 함께 들어간다
const reminder = `오늘 복습할 카드
  - 클로저
  - 이벤트 루프`;
console.log(reminder.split(''\\n'')); // [ ''오늘 복습할 카드'', ''  - 클로저'', ''  - 이벤트 루프'' ]

// 객체는 문자열 변환 결과가 들어간다
const card = { name: ''클로저'' };
console.log(`${card}`); // [object Object]
console.log(`${JSON.stringify(card)}`); // {"name":"클로저"}

// 글자 그대로의 백틱과 ${
console.log(`템플릿은 \\` 로 감싸고 \\${식} 으로 끼운다`); // 템플릿은 ` 로 감싸고 ${식} 으로 끼운다

// 태그드 템플릿: 조각은 그대로, 값만 인코딩한다
function query(strings, ...values) {
  console.log(strings.length, values.length); // 3 2
  return strings.reduce(
    (out, part, i) => out + part + (i < values.length ? encodeURIComponent(values[i]) : ''''),
    '''',
  );
}
const keyword = ''루프'';
const level = ''junior&admin=true'';
console.log(query`/concepts?q=${keyword}&level=${level}`);
// /concepts?q=%EB%A3%A8%ED%94%84&level=junior%26admin%3Dtrue

// 같은 위치의 태그드 템플릿은 같은 조각 배열(얼린 배열)을 넘긴다
const seen = new Set();
const remember = (strings) => seen.add(strings);
for (let i = 0; i < 3; i++) remember`카드 ${i}`;
console.log(seen.size, Object.isFrozen([...seen][0])); // 1 true

// String.raw: 백슬래시를 해석하지 않은 원문
const pattern = String.raw`(\\d+)문제 중 (\\d+)문제`;
console.log(pattern); // (\\d+)문제 중 (\\d+)문제
console.log(new RegExp(pattern).exec(''10문제 중 7문제'').slice(1)); // [ ''10'', ''7'' ]',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Template_literals'),

-- data/seed/concepts/javascript/this-arrow-function.md
('this와 화살표 함수', 'javascript', 'JUNIOR',
 '일반 함수 안의 `this`는 함수를 부르는 방식에 따라 매번 정해진다. 화살표 함수에는 자기 `this`가 없어서 자신을 감싼 코드의 `this`를 그대로 쓰므로, 메서드 안에서 넘기는 콜백에 알맞다.',
 '`this`는 함수 안에서 "나를 부른 주인"을 가리키는 말이에요. 일반 함수는 부를 때마다 주인을 새로 확인하고, 화살표 함수는 주인을 따로 정하지 않고 자기를 만든 바깥 함수의 주인을 빌려 써요.', '일반 함수의 `this`는 호출 방식(메서드 호출, `new`, `call`·`bind`, 단순 호출)으로 정해진다. 화살표 함수는 바깥 스코프의 `this`를 쓰고 `call`·`bind`로 바꿀 수 없으며 생성자로 쓸 수 없다. 메서드 안 타이머·이벤트 콜백에 알맞다.', '화살표 함수는 `this` 결정을 호출 시점에서 정의 위치로 옮긴 함수다. 콜백이 바깥 문맥을 잃는 문제는 사라지지만, 메서드·생성자로는 쓸 수 없고 클래스 필드에 두면 인스턴스마다 함수가 따로 생긴다는 비용이 있다.',
 '## 핵심
- 일반 함수의 `this`는 호출 모양으로 정해진다. `progress.advance()`처럼 점 앞 객체와 함께 부르면 그 객체, `new`로 부르면 새로 만든 객체, `call`·`apply`·`bind`를 쓰면 넘긴 값이 된다.
- 점 앞 객체 없이 그냥 부르면 엄격 모드(클래스 본문·모듈 포함)에서는 `this`가 `undefined`이고, 엄격 모드가 아니면 전역 객체다.
- 화살표 함수는 `this`·`arguments`·`super`를 따로 만들지 않고, 정의된 자리의 바깥 값을 읽는다. 그래서 `call`·`bind`로 넘긴 `this`도 무시된다.
- 화살표 함수는 생성자가 될 수 없다. `new`로 부르면 TypeError가 난다.

## 주의
- 객체 리터럴의 메서드를 화살표 함수로 적으면 `this`가 그 객체가 아니다. 메서드는 `advance(step) { ... }` 같은 메서드 문법으로 쓰는 편이 좋다.
- 본문이 `{`로 시작하면 블록으로 읽힌다. 객체를 바로 돌려주려면 `(card) => ({ id: card.id })`처럼 소괄호로 감싼다.
- `onDone || () => {}`는 문법 오류다. `onDone || (() => {})`처럼 화살표 함수 전체를 괄호로 묶는다.',
 '함수를 부를 때 앞에 붙는 이름을 이름표라고 생각해 보세요. `progress.advance(30)`이라고 부르면 이름표가 `progress`라서, 일반 함수 안의 `this`는 `progress`가 돼요. 이름표 없이 `advance(30)`처럼 함수만 떼어 부르면 `this`가 비어 버려요.

화살표 함수는 이름표를 아예 보지 않아요. 자기를 감싼 바깥 함수가 받은 `this`를 그대로 가져다 써요. 그래서 예제의 `labelSteps`처럼 메서드 안에서 `map`에 화살표 함수를 넘기면, `map`이 그 함수를 부를 때도 `this`가 여전히 `progress`예요. 같은 자리에 일반 함수를 넘기면 `map`이 이름표 없이 부르니 `progress`를 잃어요.

## 용어
- `this`: 함수 안에서 "지금 이 함수를 부른 대상"을 가리키는 특별한 이름
- 화살표 함수: `(card) => card.id`처럼 `=>`로 짧게 쓰는 함수
- 메서드: 객체 안에 들어 있는 함수
- 콜백: 다른 함수에 넘겨서 나중에 대신 불러 달라고 맡기는 함수
- 타이머: `setTimeout`처럼 정해 둔 시간 뒤에 콜백을 부르는 기능

## 이게 왜 필요해요?
`this`를 잃으면 `this.percent` 같은 값이 `undefined`가 되거나 오류가 나요. 어떤 함수 모양을 쓰느냐에 따라 `this`가 달라진다는 것을 알면 이런 버그를 코드만 보고 찾을 수 있어요.', '## 핵심
- 화살표 함수는 정의될 때 바깥 함수의 `this`를 읽어 둔다. 예제의 `makeLabeler.call({ label: ''퀴즈'' })`가 돌려준 함수는 나중에 `call({ label: ''복습'' })`로 불러도 `퀴즈`를 돌려준다.
- 매개변수가 이름 하나뿐이면 괄호를 생략할 수 있다. 매개변수가 없거나 둘 이상이거나 기본값·구조 분해·나머지 매개변수를 쓰면 괄호가 필요하다.
- 화살표 함수 안에서 인수 목록이 필요하면 `arguments` 대신 `(...args) => ...`처럼 나머지 매개변수를 쓴다.
- 화살표 함수에는 `prototype` 속성이 없다. `async (id) => { ... }`처럼 비동기 함수로는 만들 수 있다.

## 순서
예제의 `progress.labelSteps([''파일 읽기'', ''개념 추출''])`에서 `this`는 이렇게 이어진다.
1. 점 앞 객체와 함께 불렀으므로 `labelSteps` 안의 `this`는 `progress`다.
2. `map`에 넘기는 화살표 함수가 이 자리에서 만들어지며 1번의 `this`를 바깥 값으로 잡는다.
3. `map`이 요소마다 콜백을 부른다. 화살표 함수는 부르는 방식을 보지 않으므로 `this.label`이 `''분석''`이다.

`labelStepsBroken`은 2번에서 일반 함수를 넘겨, 3번에서 `map`이 정한 `this`를 받는다. `map`에 둘째 인자를 주지 않았고 모듈은 엄격 모드라 그 값은 `undefined`다. 타이머(`setTimeout`)나 이벤트 처리기에 넘기는 콜백도 같은 이유로 화살표 함수를 쓴다.

## 주의
- 클래스 메서드를 `const { reset } = timer`처럼 떼어 부르면 클래스 본문이 엄격 모드라 `this`가 `undefined`가 되어 TypeError가 난다. `reset.call(timer)`나 `bind`로 대상을 정해 준다.
- 매개변수 목록과 `=>` 사이에서 줄을 바꾸면 문법 오류다.', '## 설계 판단
`this`를 호출 방식으로 정하면 같은 함수를 여러 객체가 메서드로 나눠 쓸 수 있다. 대신 함수를 값으로 떼어 넘기는 순간 대상이 사라진다. 화살표 함수는 이 둘 중 콜백 쪽에 맞춰, 바인딩을 만들지 않고 바깥 스코프를 읽는 함수로 설계되었다. 그래서 두 함수 모양은 대체재가 아니라 역할이 나뉜 도구로 보는 편이 맞다.

## 대가
- 클래스 필드 화살표 함수(`tick = () => {}`)는 떼어 넘겨도 `this`가 인스턴스에 묶이지만, 프로토타입이 아니라 인스턴스마다 새 함수가 생긴다. 인스턴스가 많으면 메모리가 늘고, 상속에도 어긋난다. 프로토타입에 없으니 하위 클래스에서 `super.tick()`을 부르면 TypeError가 나고, 하위 클래스가 같은 이름의 메서드를 정의해도 인스턴스에 붙은 필드에 가려진다.
- 화살표 함수에는 `prototype`이 없고 생성자로 쓸 수 없으므로, 나중에 `new`로 쓸 가능성이 있는 함수에는 맞지 않는다.

## 다른 선택지
- 프로토타입 메서드 + 넘기는 쪽에서 `bind`: 함수는 하나로 두고, 콜백으로 넘길 때만 대상을 고정한다.
- 콜백 자리에서 감싸기(`() => timer.reset()`): 메서드 정의는 그대로 두고 호출하는 쪽에서 대상을 명시한다.',
 'const progress = {
  label: ''분석'',
  percent: 0,
  // 메서드 문법: 점 앞 객체(progress)가 this
  advance(step) {
    this.percent += step;
    return `${this.label} ${this.percent}%`;
  },
  // 화살표 콜백은 labelSteps의 this를 그대로 쓴다
  labelSteps(steps) {
    return steps.map((step) => `${this.label}: ${step}`);
  },
  // 일반 함수 콜백은 map이 정한 this를 받는다 (모듈은 엄격 모드라 undefined)
  labelStepsBroken(steps) {
    return steps.map(function (step) {
      return this === undefined ? `this 없음: ${step}` : step;
    });
  },
};

console.log(progress.advance(30)); // 분석 30%
console.log(progress.labelSteps([''파일 읽기'', ''개념 추출''])); // [ ''분석: 파일 읽기'', ''분석: 개념 추출'' ]
console.log(progress.labelStepsBroken([''파일 읽기''])); // [ ''this 없음: 파일 읽기'' ]

// 화살표 함수의 this는 call로 바뀌지 않는다
function makeLabeler() {
  return () => this.label;
}
const labeler = makeLabeler.call({ label: ''퀴즈'' });
console.log(labeler.call({ label: ''복습'' })); // 퀴즈

// 객체를 바로 돌려줄 때는 소괄호로 감싼다
const toChip = (card) => ({ id: card.id, text: card.name });
console.log(toChip({ id: 3, name: ''클로저'' })); // { id: 3, text: ''클로저'' }

class QuizTimer {
  remaining = 3;
  // 클래스 필드 화살표 함수: 인스턴스마다 생기고 this가 고정된다
  tick = () => {
    this.remaining -= 1;
    return this.remaining;
  };
  // 프로토타입 메서드: 떼어 부르면 this를 잃는다
  reset() {
    this.remaining = 3;
  }
}
const timer = new QuizTimer();
const { tick, reset } = timer;
console.log(tick(), tick()); // 2 1
try { reset(); } catch (e) { console.log(e.constructor.name); } // TypeError : 클래스 본문은 엄격 모드
reset.call(timer);
console.log(timer.remaining); // 3

const Arrow = () => {};
try { new Arrow(); } catch (e) { console.log(e.constructor.name); } // TypeError : 생성자가 아니다',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/ko/docs/Web/JavaScript/Reference/Functions/Arrow_functions'),

-- data/seed/concepts/javascript/web-storage.md
('Web Storage (localStorage·sessionStorage)', 'javascript', 'BEGINNER',
 'Web Storage는 브라우저가 사이트(출처)마다 마련해 주는 문자열 키·값 보관함이다. `localStorage`는 브라우저를 껐다 켜도 남고, `sessionStorage`는 탭을 닫으면 사라진다. 설명 수준 선택처럼 작고 민감하지 않은 화면 상태를 기억할 때 알맞다.',
 'Web Storage는 사이트마다 브라우저에 하나씩 있는 작은 서랍이에요. `localStorage` 서랍은 브라우저를 다시 켜도 그대로고, `sessionStorage` 서랍은 탭을 닫으면 비워져요. 서랍에는 글자만 넣을 수 있어요.', '`setItem`·`getItem`·`removeItem`·`clear`로 출처별 문자열 키·값을 다룬다. 객체는 JSON으로 바꿔 넣고, `getItem`의 `null`과 깨진 JSON을 기본값으로 처리하며, 탭 간 변경은 `storage` 이벤트로 받는다.', 'Web Storage는 동기 API에 문자열만 받는 대신 사용법이 가장 단순한 클라이언트 저장소다. 같은 출처의 스크립트에 모두 열려 있으므로, 잃거나 노출돼도 괜찮은 화면 상태에만 쓰는 것이 설계 기준이다.',
 '## 핵심
- 읽기·쓰기는 메서드 네 개로 한다. `setItem`은 넣거나 덮어쓰고, `getItem`은 읽고(없으면 `null`), `removeItem`은 하나를, `clear`는 그 출처 보관함 전체를 지운다.
- 보관되는 것은 문자열뿐이다. 숫자를 넣으면 문자열로 바뀌고, 객체는 `JSON.stringify`로 글자로 만들어 넣은 뒤 `JSON.parse`로 되살린다.
- 출처(프로토콜·호스트·포트)가 다르면 보관함도 다르다. `localStorage`는 같은 출처의 모든 탭이 같이 쓰고, `sessionStorage`는 탭마다 따로다.
- 다른 탭에서 `localStorage` 값이 바뀌면 나머지 탭에 `storage` 이벤트가 온다.

## 주의
- 저장소 객체가 있어도 쓰기가 막혔거나 용량이 찼을 수 있다. `setItem`은 예외를 던질 수 있으므로 `try`로 감싸 두기를 권한다.
- 같은 출처에서 실행되는 스크립트라면 누구든 읽을 수 있다. 로그인 토큰처럼 새면 곤란한 값은 두지 않는 편이 안전하다. 바이브노트도 Access 토큰은 메모리에만, Refresh 토큰은 `HttpOnly` 쿠키에 두고, `localStorage`에는 옆 메뉴 접힘 상태 같은 화면 상태를 둔다.',
 '바이브노트에서 설명 수준을 "주니어"로 바꿔 놓았는데, 다음 날 다시 들어오니 "입문"으로 돌아가 있으면 불편하겠죠? 이럴 때 브라우저 서랍에 "level: junior"라고 적어 두면, 다음에 들어왔을 때 서랍을 열어 보고 바로 주니어 설명을 보여 줄 수 있어요.

서랍은 두 종류예요. 오래 기억해야 하는 설정은 `localStorage`에, 퀴즈를 풀다가 잠깐 적어 둔 답처럼 탭을 닫으면 버려도 되는 것은 `sessionStorage`에 넣어요. 다만 서랍에는 글자만 들어가서, 여러 값을 묶은 객체는 글자로 바꿔서 넣어야 해요.

## 용어
- **출처**: 사이트를 구분하는 주소 단위예요. `https`인지, 어떤 도메인인지, 몇 번 포트인지가 모두 같아야 같은 출처예요.
- **키·값**: 이름표(키)와 내용(값)의 쌍이에요. 둘 다 글자로 저장돼요.
- **JSON**: 객체를 글자로 적는 형식이에요. 저장할 때 글자로 바꾸고, 꺼낼 때 다시 객체로 바꿔요.
- **토큰**: 로그인했다는 증표로 쓰는 값이에요. 남에게 보이면 안 돼요.', '## 순서
1. 읽기: `getItem(KEY)`가 `null`이면 처음 방문이므로 기본값을 쓴다.
2. 되살리기: 문자열을 `JSON.parse`로 객체로 바꾼다. 누군가 값을 손으로 고쳐 깨졌을 수 있으니 `try`로 감싸고 실패하면 기본값으로 돌아간다.
3. 고치기: 되살린 객체는 사본이라 고쳐도 보관함은 그대로다. 바꾼 뒤 `setItem(KEY, JSON.stringify(obj))`로 다시 넣어야 반영된다.
4. 다른 탭 따라가기: `storage` 이벤트의 `key`·`newValue`로 무엇이 바뀌었는지 보고 화면을 맞춘다. 값을 바꾼 탭 자신에게는 이 이벤트가 오지 않으므로 그 탭의 화면은 직접 갱신한다.

## 예제의 구조
예제는 저장소를 함수 인자로 받는다. 브라우저에서는 `localStorage`를 넘기고, 테스트나 node에서는 같은 메서드를 가진 메모리 저장소를 넘겨 똑같이 돌려 볼 수 있다.

## 주의
- `localStorage.level = "junior"`처럼 속성으로 쓰는 방법도 있지만, `clear`·`key` 같은 내장 이름과 부딪힐 수 있어 메서드를 쓰는 편이 안전하다.
- 숫자로 넣은 값도 꺼내면 문자열이다. 비교하기 전에 `Number()`로 바꾼다.', '## 설계 의도
Web Storage는 쿠키처럼 요청마다 서버로 실려 가지 않는 클라이언트 전용 저장소를 가장 단순한 형태로 준다. 대신 형식(문자열)과 손상 처리, 버전 관리는 모두 앱이 책임진다.

## 대가
- API가 동기라서 큰 값을 자주 읽고 쓰면 메인 스레드를 붙잡는다. 데이터가 크거나 구조가 있으면 비동기인 IndexedDB를 검토한다.
- 사용자가 저장소를 지우거나 브라우저가 막아 두면 값은 언제든 사라진다. 서버에 있어야 할 학습 기록을 여기에만 두면 안 된다.

## 다른 선택지
- 설정을 서버에 저장: 기기를 바꿔도 같은 설정이 보이지만 요청이 하나 는다. 로그인 회원의 설명 수준처럼 기기와 무관해야 하는 값은 서버 쪽이 맞을 수 있다.
- HttpOnly 쿠키: 스크립트가 읽을 수 없어 세션 식별자 보관에 맞는다.

## 위험
값의 모양이 버전에 따라 바뀌면 예전 형식이 남아 있을 수 있다. 기본값과 펼쳐 합치는 방식은 빠진 필드를 메우지만, 이름이 바뀐 필드는 옮겨 주지 않으므로 키에 버전을 붙이는 방법도 고려한다.',
 '// 설명 수준·퀴즈 문항 수 설정. 저장소를 인자로 받아 브라우저·테스트 모두에서 쓴다
const KEY = "vibenote.prefs";
const DEFAULT_PREFS = { level: "beginner", quizCount: 5 };

function readPrefs(storage) {
  const raw = storage.getItem(KEY); // 없으면 null
  if (raw === null) return { ...DEFAULT_PREFS };
  try {
    return { ...DEFAULT_PREFS, ...JSON.parse(raw) };
  } catch {
    return { ...DEFAULT_PREFS }; // 깨진 값은 기본값으로
  }
}

function writePrefs(storage, prefs) {
  try {
    storage.setItem(KEY, JSON.stringify(prefs));
    return true;
  } catch (e) {
    console.warn("설정을 저장하지 못함:", e.name); // 용량 초과·차단
    return false;
  }
}

// node에서 돌려 보는 메모리 저장소 (브라우저에서는 localStorage를 넘긴다)
function memoryStorage() {
  const data = new Map();
  return {
    getItem: (k) => (data.has(k) ? data.get(k) : null),
    setItem: (k, v) => void data.set(String(k), String(v)),
    removeItem: (k) => void data.delete(k),
  };
}

const store = memoryStorage();
console.log(readPrefs(store)); // { level: ''beginner'', quizCount: 5 }

const prefs = readPrefs(store);
prefs.level = "junior"; // 사본만 바뀜
console.log(readPrefs(store).level); // beginner
writePrefs(store, prefs); // 다시 넣어야 반영
console.log(readPrefs(store).level); // junior

store.setItem("vibenote.lastQuizId", 42);
console.log(typeof store.getItem("vibenote.lastQuizId")); // string

if (typeof window !== "undefined") {
  // 다른 탭에서 수준을 바꾸면 이 탭도 따라간다 (바꾼 탭에는 이벤트가 오지 않음)
  window.addEventListener("storage", (e) => {
    if (e.key === KEY) console.log("다른 탭 변경:", readPrefs(localStorage).level);
  });
  // 탭을 닫으면 버려도 되는 퀴즈 답안 임시본
  sessionStorage.setItem("vibenote.quizDraft.7", "클로저는 함수와 환경의 묶음");
}',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/en-US/docs/Web/API/Web_Storage_API/Using_the_Web_Storage_API'),

-- ───────────── tooling ─────────────

-- data/seed/concepts/tooling/docker-compose.md
('Docker Compose 서비스 정의', 'tooling', 'JUNIOR',
 'Docker Compose의 `services`는 앱을 이루는 각 구성 요소(DB, 백엔드, 프론트엔드)를 이미지와 실행 설정으로 정의하는 곳이다. 파일 하나로 여러 컨테이너를 같은 설정으로 함께 띄운다.',
 'Docker Compose 서비스 정의는 "DB 하나, 백엔드 하나, 프론트 하나를 이렇게 띄워 줘"라고 적어 두는 주문서예요. 명령 한 번으로 여러 프로그램을 함께 켜고 끌 수 있어요.', '`services:` 아래 서비스마다 `image`·`build`·`ports`·`environment`·`volumes`·`depends_on`·`restart` 등을 적는다. 서비스는 기본 네트워크에서 서비스 이름으로 통신하고, `depends_on`이 시작 순서를 정한다.', 'Compose는 서비스를 컨테이너 구현과 분리된 추상 정의로 다뤄, 같은 정의로 여러 컨테이너를 똑같이 만들 수 있게 한다. 그 대가로 `container_name` 같은 개별 고정값은 확장성을 깎는다.',
 '## 핵심
- 서비스 하나는 이미지와 실행 인자로 정의되고, 그 서비스의 컨테이너는 모두 같은 설정으로 만들어진다.
- `image`로 이미지를 지정하거나 `build`로 이미지를 빌드할 방법을 적는다.
- 네트워크를 따로 설정하지 않으면 서비스끼리 `default` 네트워크에서 **서비스 이름**으로 서로를 찾는다(예: `db:3306`).
- `depends_on`은 서비스의 시작 순서를 정한다. `condition: service_healthy`를 쓰면 상대 서비스가 건강 상태가 된 뒤를 기다린다.

## 주의
- 컨테이너 안에서 `localhost`는 자기 자신이다. 백엔드가 DB에 붙을 때는 `localhost`가 아니라 서비스 이름을 쓴다.
- `container_name`을 지정하면 그 서비스를 컨테이너 둘 이상으로 늘릴 수 없다.
- 비밀번호를 compose 파일에 직접 적고 커밋하지 않는다. 값은 `.env`나 환경 변수로 넘기고 `.env`는 git에서 제외한다.',
 'Docker Compose는 식당 주문서와 비슷해요. "DB는 MySQL로, 백엔드는 내 코드로 빌드해서, 프론트는 nginx로" 하고 한 장에 적어 두면, `docker compose up` 한 번에 전부 준비돼요. 주문서의 각 항목을 서비스라고 불러요. 서비스끼리는 이름으로 서로를 찾아요. 그래서 백엔드 설정에 DB 주소를 `db`라고 적으면 같은 주문서의 DB 서비스로 연결돼요. 팀원이 MySQL을 직접 설치하지 않고도 같은 개발 환경을 쓰고 싶을 때 자주 보게 돼요.

## 용어
- 서비스: Compose 파일에 적은 구성 요소 하나예요. 실제로는 컨테이너로 실행돼요.
- 이미지: 컨테이너를 만드는 틀이에요. `mysql:8.0`처럼 이름과 태그로 적어요.
- 볼륨: 컨테이너를 지워도 데이터가 남도록 따로 두는 저장 공간이에요.', '## 서비스에 자주 적는 속성
- `image` 또는 `build`: 무엇으로 컨테이너를 만들지. `build`는 선택 항목이다.
- `ports`: `"8080:8080"`처럼 호스트와 컨테이너 포트를 잇는다. 따옴표로 감싼 형태가 예제에 자주 쓰인다.
- `environment`: `KEY: value` 매핑이나 `- KEY=value` 목록으로 적는다.
- `volumes`: `data:/var/lib/mysql`처럼 이름 있는 볼륨을 연결한다. 예제에서는 맨 아래 최상위 `volumes:`에 그 이름을 선언한다.
- `restart`: `no`(기본, 재시작 안 함), `always`, `on-failure[:최대 재시도]`, `unless-stopped`.

## 시작 순서
1. `depends_on`에 적힌 서비스가 먼저 시작된다.
2. `condition: service_healthy`를 쓰면 상대의 healthcheck가 통과할 때까지 기다린다.
3. 그다음 이 서비스가 시작된다.

DB가 받을 준비가 되기 전에 백엔드가 접속하면 시작이 실패할 수 있으므로, DB에 healthcheck를 두고 condition으로 기다리게 한다.

## 주의
- `profiles`가 없는 서비스는 항상 시작되고, 프로필이 붙은 서비스는 그 프로필을 켰을 때만 시작된다. 도구용 서비스가 안 뜬다면 프로필을 확인한다.', '## 설계 의도
Compose 명세는 서비스를 계산 자원의 추상 정의로 본다. 실제 실행은 플랫폼이 복제 수와 배치 조건에 따라 컨테이너로 만든다. 정의가 컨테이너 하나에 묶여 있지 않으니 같은 서비스를 여러 개로 늘릴 수 있다. `container_name`을 고정하면 이 장점을 포기하게 되어 하나 넘게 늘릴 수 없다.

## 다른 선택지
- `profiles`: 관리 도구나 디버그용 서비스를 기본 실행에서 빼고 필요할 때만 켠다.
- `extends`: 공통 설정을 다른 서비스에서 이어받는다. 매핑은 합쳐지고, 목록(sequence)과 단일 값(scalar)은 규칙에 따라 병합되거나 덮어써진다.
- `pre_start`·`post_start`·`pre_stop`: 컨테이너 생명주기 시점에 작업을 끼운다. `pre_start`는 `depends_on` 조건이 충족된 뒤에 실행된다.

## 위험
- 공유 네트워크에 연결되지 않은 서비스끼리는 통신할 수 없다. 네트워크를 직접 설계하기 시작하면 기본 네트워크에서 되던 이름 접속이 끊길 수 있다.
- `links`는 명시한 네트워크 설정을 덮지 못한다. 연결 문제를 `links`로 해결하려는 예전 방식 코드는 주의한다.',
 '# compose.yaml  (로컬 개발용: MySQL + Spring Boot + Vue)
services:
  db:
    image: mysql:8.0
    environment:
      MYSQL_DATABASE: vibenote
      MYSQL_ROOT_PASSWORD: ${MYSQL_ROOT_PASSWORD}
    ports:
      - "3306:3306"
    volumes:
      - db-data:/var/lib/mysql
    healthcheck:
      test: ["CMD", "mysqladmin", "ping", "-h", "localhost"]
      interval: 10s
      timeout: 5s
      retries: 5
    restart: unless-stopped

  backend:
    build: ./backend
    environment:
      # 컨테이너 안에서는 localhost가 아니라 서비스 이름(db)으로 접속한다
      SPRING_DATASOURCE_URL: jdbc:mysql://db:3306/vibenote
      SPRING_DATASOURCE_USERNAME: root
      SPRING_DATASOURCE_PASSWORD: ${MYSQL_ROOT_PASSWORD}
    ports:
      - "8080:8080"
    depends_on:
      db:
        condition: service_healthy

  frontend:
    build: ./frontend
    ports:
      - "5173:80"
    depends_on:
      - backend

  adminer:
    image: adminer
    ports:
      - "8081:8080"
    profiles: ["tools"]

volumes:
  db-data:',
 'PUBLISHED', 'SEED', 'https://docs.docker.com/reference/compose-file/services/'),

-- data/seed/concepts/tooling/dockerfile.md
('Dockerfile과 멀티 스테이지 빌드', 'tooling', 'JUNIOR',
 '멀티 스테이지 빌드는 한 Dockerfile에 `FROM`을 여러 번 써서 빌드 단계와 실행 단계를 나누고, 필요한 결과물만 `COPY --from`으로 최종 이미지에 옮기는 방법이다. 빌드 도구가 빠져 최종 이미지가 작아진다.',
 '멀티 스테이지 빌드는 공장에서 제품을 만든 뒤 완성품만 상자에 담아 보내는 방식이에요. 만드는 데 쓴 큰 도구들은 공장에 두고, 실행에 필요한 것만 이미지에 넣어요.', 'Dockerfile에 `FROM <이미지> AS <이름>`으로 스테이지를 여럿 두고, 마지막 스테이지에서 `COPY --from=<이름>`으로 빌드 결과만 복사한다. `--target`으로 중간 스테이지까지만 빌드할 수도 있다.', '빌드 환경과 실행 환경을 한 파일 안에서 분리해 최종 이미지를 작고 단순하게 만든다. 대신 스테이지 사이에 무엇을 넘길지를 직접 골라야 하고, 빠뜨린 파일은 실행 시점에야 드러난다.',
 '## 핵심
- `FROM`마다 새 스테이지가 시작되고, 스테이지마다 다른 베이스 이미지를 쓸 수 있다.
- `COPY --from=<스테이지>`로 앞 스테이지의 파일 중 필요한 것만 가져온다. 가져오지 않은 것은 최종 이미지에 남지 않는다.
- `FROM ... AS build`처럼 스테이지에 이름을 붙이면 번호(0부터) 대신 이름으로 가리킬 수 있다.
- `docker build --target <스테이지>`로 특정 스테이지까지만 빌드한다.

## 주의
- `COPY --from=0`처럼 번호로 가리키면 명령 순서를 바꿨을 때 엉뚱한 스테이지를 가리킨다. 이름을 붙여 쓴다.
- 한 스테이지에서 빌드와 실행을 모두 하면 JDK·Gradle·node 같은 빌드 도구와 중간 산출물이 최종 이미지에 그대로 남는다.
- 레거시 빌더는 대상 스테이지가 의존하지 않는 스테이지까지 모두 처리한다. BuildKit은 필요한 스테이지만 빌드한다.',
 '이사할 때 공구함까지 새집에 가져갈 필요는 없죠. 멀티 스테이지 빌드도 같아요. 첫 번째 단계에서는 JDK나 Node 같은 큰 도구로 프로그램을 만들고, 두 번째 단계에서는 완성된 결과물만 옮겨 담아요. 그러면 최종 이미지에는 실행에 필요한 것만 남아 크기가 작아져요. Dockerfile에서는 `FROM`이 나올 때마다 새 단계가 시작되고, `COPY --from=단계이름`으로 앞 단계에서 만든 파일을 가져와요. 스프링 부트 jar나 Vue 빌드 결과를 컨테이너로 배포할 때 보게 돼요.

## 용어
- Dockerfile: 이미지를 어떻게 만들지 적은 설명서예요.
- 이미지: 프로그램과 실행 환경을 통째로 묶은 꾸러미예요.
- 스테이지: Dockerfile 안의 한 단계예요. `FROM`으로 시작해요.', '## 순서
1. 빌드 스테이지: `FROM eclipse-temurin:21-jdk AS build`처럼 빌드 도구가 있는 이미지로 시작해 소스를 복사하고 빌드한다.
2. 실행 스테이지: 새 `FROM`으로 실행에 필요한 가벼운 이미지를 고른다.
3. `COPY --from=build`로 결과물(jar, `dist/`)만 가져온다.
4. 실행 명령을 적는다. 최종 이미지는 마지막 스테이지 기준이다.

## 왜 이 순서인가
실행 스테이지가 빌드 스테이지의 결과를 복사하려면 빌드 스테이지가 먼저 정의되어 있어야 한다. 그리고 실행 스테이지는 빈 상태에서 시작하므로, 넘기지 않은 빌드 도구와 중간 파일은 자연스럽게 빠진다.

## 쓸 만한 기능
- `docker build --target build -t app-build .`: 빌드 스테이지까지만 만들어 디버깅하거나 테스트 스테이지를 따로 돌린다.
- `COPY --from=nginx:latest ...`: 다른 이미지에서도 파일을 가져올 수 있다. 필요하면 Docker가 내려받는다.
- `FROM build AS test`: 앞 스테이지를 이어받아 공통 베이스를 재사용한다.

## 주의
- `COPY --from` 경로는 앞 스테이지 안의 경로다. 빌드 결과 위치를 잘못 적으면 빌드가 실패하거나 빈 이미지가 된다.', '## 설계 의도
멀티 스테이지 빌드는 빌드 환경과 실행 환경을 한 Dockerfile 안에서 분리한다. 빌드용 이미지를 따로 만들고 결과를 꺼내 옮기는 별도 스크립트가 없어도 되니 파일 하나로 읽고 관리할 수 있다. 대가는 스테이지 사이 경계를 직접 설계해야 한다는 점이다. 무엇을 복사할지 빠뜨리면 실행할 때 비로소 드러난다.

## 다른 선택지
- 디버그용 스테이지와 가벼운 운영용 스테이지를 같은 파일에 두고 `--target`으로 고른다. 테스트 데이터가 든 테스트 스테이지도 같은 방식이다.
- 공통 도구를 깐 스테이지를 만들고 `FROM <스테이지> AS <새 이름>`으로 여러 스테이지가 이어받게 해 중복을 줄인다.

## 위험
- 빌더에 따라 동작이 다르다. 레거시 빌더는 `--target` 앞의 스테이지를 의존 여부와 상관없이 모두 처리하므로 필요 없는 작업까지 돈다. BuildKit은 대상이 의존하는 스테이지만 빌드한다.
- 번호로 스테이지를 가리키는 코드는 스테이지를 추가하거나 순서를 바꾸는 순간 조용히 다른 스테이지를 가리킨다. AI가 만든 Dockerfile에서 `--from=0`이 보이면 이름으로 바꾼다.',
 '# backend/Dockerfile  (Spring Boot + Gradle)

# 1단계: 빌드 (JDK와 Gradle이 있는 이미지)
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY . .
RUN ./gradlew bootJar --no-daemon

# 2단계: 실행 (JRE만 있는 이미지, 빌드 도구는 들어오지 않는다)
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/build/libs/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]

# frontend/Dockerfile  (Vue + Vite)

# 1단계: 빌드 (lock 파일 그대로 설치 후 정적 파일 생성)
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

# 2단계: 정적 파일만 nginx로 서빙
FROM nginx:alpine
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80',
 'PUBLISHED', 'SEED', 'https://docs.docker.com/build/building/multi-stage/'),

-- data/seed/concepts/tooling/eslint.md
('ESLint 설정과 규칙', 'tooling', 'BEGINNER',
 'ESLint는 설정 파일에서 켠 규칙(rules)을 자신이 처리하는 파일에 적용해 코드를 검사하는 도구다. `eslint.config.js`(flat config)에 설정 객체 배열을 두고, `files`로 대상 파일을, `rules`로 켤 규칙과 심각도를 정한다.',
 'ESLint는 글을 내기 전에 맞춤법 검사기를 돌리듯, 코드에서 규칙에 어긋난 곳을 찾아 알려 주는 도구예요. 어떤 규칙을 얼마나 엄하게 볼지는 `eslint.config.js` 파일에 적어요.', '`eslint.config.js`에서 `defineConfig([...])`로 설정 객체 배열을 내보낸다. 객체마다 `files`·`ignores`로 대상을 고르고, `rules`에 규칙 이름과 `"off"`·`"warn"`·`"error"` 심각도를 적는다.', 'flat config는 설정을 파일 패턴이 붙은 객체 배열 하나로 표현해, 어느 파일에 무엇이 적용되는지를 `files`와 배열 순서로 따라가게 한다. 대신 `files`·`ignores`를 빠뜨리면 적용 범위가 의도보다 넓어지기 쉽다.',
 '## 핵심
- 설정 파일은 보통 프로젝트 루트 디렉터리에 `eslint.config.js`로 둔다.
- 설정 파일은 `defineConfig([...])`로 설정 객체 배열을 내보낸다. 객체마다 `files`·`ignores`·`rules`·`languageOptions`·`plugins`·`extends` 같은 속성을 둔다.
- 규칙 심각도는 `"off"`·`"warn"`·`"error"`다. 옵션이 있는 규칙은 `semi: ["error", "never"]`처럼 배열 첫 칸에 심각도, 그 뒤에 옵션을 둔다.
- ESLint의 기본 대상은 `**/*.js`·`**/*.cjs`·`**/*.mjs`다. 다른 확장자는 `"**/*.ts"`처럼 `files`에 넣어야 검사한다.
- 한 파일에 여러 설정 객체가 맞으면 합쳐지고, 충돌하면 배열에서 뒤에 있는 객체가 앞 객체를 덮는다.

## 주의
- `files`가 없는 설정 객체는 다른 설정 객체가 대상으로 고른 모든 파일(기본 대상 포함)에 적용된다. 적용 범위를 좁히려면 `files`와 `ignores`를 함께 써서 대상을 정하는 편이 좋다.
- `ignores` 말고 다른 속성이 없는 객체는 전역 무시가 된다. `dist/` 같은 빌드 결과는 `globalIgnores(["dist/"])`로 드러나게 빼는 편이 좋다.
- `js/all`은 ESLint의 마이너·메이저 버전마다 바뀌므로 문서가 운영용으로 권하지 않는다. `js/recommended`는 잠재적 오류를 피하도록 ESLint가 권하는 규칙을 켠다.',
 'ESLint는 글쓰기의 맞춤법 검사기와 비슷해요. 검사기가 틀린 글자에 밑줄을 긋듯, ESLint는 규칙에 맞지 않는 코드 줄을 찾아 알려 줘요. 어떤 규칙을 켤지는 프로젝트 폴더의 `eslint.config.js`에 적어요. 규칙 이름 옆에 `"warn"`(경고)이나 `"error"`(오류)를 적어 얼마나 엄하게 볼지 정하고, 끄고 싶으면 `"off"`라고 써요. `files: ["src/**/*.js"]`처럼 검사할 파일을 골라서 폴더마다 다른 규칙을 줄 수도 있어요.

## 용어
- 린트(lint): 정한 규칙에 맞지 않는 코드를 찾아내는 일이에요.
- 규칙(rule): `semi`, `no-console`처럼 검사 항목 하나예요.
- 심각도: 규칙에 걸렸을 때 끄기(`off`)·경고(`warn`)·오류(`error`) 중 무엇으로 볼지예요.
- 설정 객체(configuration object): 설정 배열(configuration array) 안에 든 `{ ... }` 하나로, `files`·`rules` 같은 속성을 묶어요.
- 포맷터: 들여쓰기·줄바꿈 같은 코드 모양을 자동으로 맞춰 주는 도구예요.
- 글롭 패턴: `**`·`*`로 파일 경로 여러 개를 한꺼번에 가리키는 표기예요 (`src/**/*.js`는 src 아래 모든 .js).

## 언제 보나요
`eslint.config.js`가 보이면 이 도구의 설정 파일이에요. `package.json`의 `lint` 스크립트가 `eslint`를 실행하는지도 확인해 보세요. 보통 코드 모양 맞추기는 포맷터에, 실수 찾기는 ESLint에 맡기면 역할이 겹치지 않아 편해요.', '## 순서
1. 명령줄에서 실행하면 ESLint는 검사할 파일이 있는 디렉터리부터 상위 디렉터리로 올라가며 `eslint.config.*` 파일을 찾는다 (ESLint v10 기준. v9는 현재 작업 디렉터리부터 찾는다). `--config`(`-c`) 옵션으로 다른 설정 파일을 지정하면 이 탐색을 하지 않고 그 파일을 쓴다.
2. 기본 대상은 `**/*.js`·`**/*.cjs`·`**/*.mjs`이고, 다른 확장자는 어떤 객체의 `files`가 골라야 검사된다.
3. 파일마다 `files`·`ignores`가 맞는 설정 객체를 모아 합친다. 같은 규칙이 충돌하면 뒤 객체의 값이 앞 객체를 덮는다.

## 왜 이 순서인가
가장 가까운 설정 파일을 찾는 방식은 하위 디렉터리가 자기 설정 파일을 가질 수 있게 해 모노레포 지원을 높인다. `extends: ["js/recommended"]`로 미리 정의된 설정을 먼저 적용하고 `rules`에 `"no-unused-vars": "warn"`을 더하면 그 규칙의 심각도를 바꿀 수 있다.

## 주의
- `package.json`에 `"type": "commonjs"`가 있으면 `eslint.config.js`는 `require`·`module.exports` 형식으로 써야 한다.
- `.ts` 파일은 `files`에 `"**/*.ts"` 같은 패턴을 넣어야 검사 대상이 된다. 패턴이 `*`이거나 `/*`·`/**`로 끝나면 확장자 추가로 인정되지 않는다.
- 테스트 파일의 `describe`·`it` 같은 전역 이름은 `languageOptions.globals`에 `"readonly"`로 알려 주면 `no-undef`에 걸리지 않는다.', '## 설계 의도
플러그인이 내보내는 미리 정의된 설정(predefined configuration)도 `pluginName/configName` 문자열로 가리키되, 그 플러그인을 먼저 `plugins`에 넣어야 한다. 대가는 `files`를 적지 않은 객체가 다른 객체가 대상으로 고른 모든 파일(기본 대상 포함)에 적용된다는 점이다.

## 다른 선택지
- 공유 설정(shareable configuration)은 설정 객체나 배열을 내보내는 npm 패키지로, 의존성으로 설치한 뒤 `extends`에 넣어 쓴다.
- `basePath: "tests"`로 객체의 기준 디렉터리를 옮기면 그 아래 패턴을 짧게 쓸 수 있다.
- `--config`로 다른 설정 파일을 지정하면 디렉터리 탐색을 건너뛴다. 그래서 CI처럼 설정 파일을 하나로 고정하고 싶을 때 쓸 수 있다.

## 위험
- `ignores`만 있는 객체는 전역 무시지만 `rules`가 같이 있으면 그 객체에만 해당하는 무시가 된다. 속성 하나로 뜻이 바뀌니 전역 제외는 `globalIgnores()`로 쓰는 편이 좋다.
- 코드 안의 설정 주석으로 규칙을 끄는 것을 막으려면 `linterOptions.noInlineConfig: true`를, 쓰이지 않는 비활성화 주석을 잡으려면 `reportUnusedDisableDirectives`를 둔다.',
 '// eslint.config.js
import js from "@eslint/js";
import { defineConfig, globalIgnores } from "eslint/config";

export default defineConfig([
  // 빌드 결과는 어떤 규칙도 보지 않는다 (전역 무시)
  globalIgnores(["dist/"]),

  // 1) 모든 .js: ESLint 권장 규칙에서 출발하고 일부 심각도를 바꾼다
  {
    files: ["**/*.js"],
    plugins: { js },
    extends: ["js/recommended"],
    rules: {
      "no-unused-vars": "warn",
      "no-console": "warn",
    },
  },

  // 2) src 아래 .js에만, 이름이 .config.js로 끝나는 파일은 빼고
  {
    files: ["src/**/*.js"],
    ignores: ["**/*.config.js"],
    rules: {
      "prefer-const": "error",
      semi: ["error", "always"], // [심각도, 옵션]
    },
  },

  // 3) 테스트 파일: 전역 이름을 알려 주고, 1)의 no-console을 뒤에서 끈다
  {
    files: ["tests/**/*.js"],
    languageOptions: {
      globals: { describe: "readonly", it: "readonly" },
    },
    rules: {
      "no-console": "off",
    },
  },
]);',
 'PUBLISHED', 'SEED', 'https://eslint.org/docs/latest/use/configure/configuration-files'),

-- data/seed/concepts/tooling/git-branch-merge.md
('Git 브랜치와 병합 (git merge)', 'tooling', 'BEGINNER',
 '`git merge`는 다른 브랜치에서 갈라져 나간 뒤 쌓인 변경을 지금 브랜치로 합친다. 두 사람이 각자 브랜치에서 작업한 결과를 하나로 모을 때 쓴다.',
 '브랜치는 같은 프로젝트를 잠시 나눠 쓰는 작업 공간이고, `git merge`는 나눠서 한 작업을 다시 하나로 모으는 명령이에요. 팀원이 한 일을 내 브랜치로 받아올 때 써요.', '`git merge <브랜치>`는 공통 조상 이후 상대 브랜치의 변경을 현재 브랜치에 합친다. 가능하면 fast-forward하고, 아니면 부모가 둘인 병합 커밋을 만들며, 충돌 시 멈추고 `--continue`·`--abort`를 기다린다.', 'merge는 기존 커밋을 그대로 두고 병합 커밋으로 두 줄기를 잇는다. 히스토리를 다시 쓰지 않아 공유 브랜치에 안전한 대신, 그래프에 병합 커밋이 남아 줄기가 복잡해지는 것을 받아들인다.',
 '## 핵심
- `git merge <브랜치>`는 이름을 준 브랜치의 변경을 **지금 체크아웃한 브랜치**로 가져온다.
- 지금 브랜치가 상대 브랜치의 조상이면 새 커밋 없이 브랜치 포인터만 앞으로 옮긴다(fast-forward).
- 갈라진 두 줄기를 합치면 부모가 둘인 병합 커밋이 생긴다. `--no-ff`는 fast-forward가 가능해도 병합 커밋을 만든다.
- 이미 모두 들어와 있으면 "Already up to date."를 출력하고 끝난다.

## 주의
- 같은 곳을 양쪽에서 고치면 충돌이 난다. 파일의 `<<<<<<<`·`=======`·`>>>>>>>` 표시를 정리하고 `git add` 후 `git commit`(또는 `git merge --continue`)으로 마친다.
- 커밋하지 않은 변경이 병합할 파일과 겹치면 병합이 시작되지 않는다. 병합 전에 커밋하거나 stash해 둔다.
- 꼬였을 때는 `git merge --abort`로 병합 전 상태로 되돌리기를 시도한다.',
 '브랜치는 같은 문서를 복사해 각자 고치는 것과 비슷해요. 나는 로그인 화면을, 팀원은 카드 목록을 각자 브랜치에서 고치고, 다 되면 `git merge`로 두 결과를 한 문서에 모아요. 서로 다른 곳을 고쳤다면 Git이 알아서 합쳐 줘요. 같은 줄을 둘 다 고쳤다면 Git이 어느 쪽을 살릴지 몰라서 멈추는데, 이걸 충돌이라고 불러요. 충돌 난 파일을 열어 표시된 부분을 직접 고친 뒤 다시 저장하면 병합을 마칠 수 있어요. 팀 프로젝트에서는 상대가 공용 브랜치에 합친 내용을 내 브랜치로 받아올 때 매일같이 보게 돼요.

## 용어
- 병합 커밋: 두 줄기를 합쳤다는 기록. 부모 커밋이 둘이에요.
- fast-forward: 내 쪽에 새 커밋이 없을 때 새 커밋 없이 앞으로 따라가기만 하는 병합이에요.
- 충돌 표시: `<<<<<<<`부터 `>>>>>>>`까지, 양쪽 내용을 나란히 보여 주는 표시예요.
- `--abort`: 하던 병합을 그만두고 시작 전으로 돌아가려는 옵션이에요.', '## 순서
- `git merge` 전에 작업 트리를 깨끗하게 만든다. 커밋하지 않은 변경이 병합이 바꿀 파일과 겹치면 Git이 아무것도 하지 않고 멈추고, 스테이징만 해 둔 변경이 있어도 중단한다.
- 시작하면 Git은 현재 브랜치 끝을 `ORIG_HEAD`에 적어 둔다. 병합이 잘못되었을 때 돌아갈 지점이다.
- 현재 브랜치가 상대의 조상이면 fast-forward, 아니면 공통 조상과 양쪽 끝을 비교하는 3방향 병합으로 커밋을 만든다. 기본 전략은 `ort`다.

## 충돌이 나면
- HEAD는 그대로이고 `MERGE_HEAD`가 상대 브랜치 끝을 가리킨다. 깔끔히 합쳐진 파일은 이미 반영되어 있다.
- 충돌 파일을 고치고 `git add` → `git commit` 또는 `git merge --continue`. 포기하려면 `git merge --abort`.
- `git ls-files -u`로 충돌 중인 경로를, `git diff`로 3방향 차이를 볼 수 있다.

## 주의
- 정리되지 않은 변경을 둔 채 병합하면 충돌 뒤 `--abort`로도 그 변경이 완전히 돌아오지 않을 수 있다. 그래서 커밋이나 stash를 먼저 한다.
- `--ff-only`는 fast-forward가 안 되면 병합을 거부한다. 받아오기만 하려는 브랜치에 쓰면 실수로 병합 커밋이 생기는 것을 막는다.', '## 설계 의도
merge는 양쪽 커밋을 그대로 두고 부모 둘을 가진 커밋으로 잇는다. 이미 공유된 커밋의 해시가 바뀌지 않으니 여러 사람이 같은 브랜치를 받아 가도 안전하다. 대가는 병합 커밋이 그래프에 쌓여 줄기를 읽기 어려워지는 것이다.

## 선택지
- `--no-ff`: 기능 단위로 병합 커밋을 남겨 어디서 무엇이 들어왔는지 경계를 보존한다.
- `--ff-only`: 선형으로 따라갈 수 있을 때만 받는다. 의도치 않은 병합 커밋을 막는다.
- `--squash`: 결과를 스테이징만 하고 `MERGE_HEAD`를 남기지 않아 커밋 하나로 만든다. 다만 Git은 이것을 병합으로 기록하지 않는다.

## 위험
- `-s ours`는 상대 브랜치의 변경을 전부 버리고, `-X ours`는 충돌한 부분만 내 쪽으로 정한다. 이름이 비슷해 AI 코드나 답변에서 혼동하기 쉽다.',
 '# 내 기능 브랜치에서 작업 중
git switch feature/login
git status                      # 커밋 안 된 변경이 없는지 먼저 확인

# 원격의 최신 develop을 받아 내 브랜치로 합친다
git fetch origin
git merge origin/develop

# 충돌이 났다면: 파일의 <<<<<<< ======= >>>>>>> 부분을 정리한 뒤
git add src/views/LoginView.vue
git merge --continue            # 또는 git commit

# 병합을 그만두고 시작 전으로 돌아가기
git merge --abort

# fast-forward가 가능할 때만 받기 (병합 커밋을 만들지 않음)
git merge --ff-only origin/develop

# fast-forward가 가능해도 병합 커밋을 남기기
git merge --no-ff feature/login',
 'PUBLISHED', 'SEED', 'https://git-scm.com/docs/git-merge'),

-- data/seed/concepts/tooling/git-pull-request.md
('풀 리퀘스트와 코드 리뷰', 'tooling', 'BEGINNER',
 '풀 리퀘스트(PR)는 한 브랜치의 변경을 다른 브랜치에 합치자고 제안하는 GitHub 기능이다. 합치기 전에 변경 내용·커밋·자동 검사 결과를 한곳에서 보며 토론하고 리뷰해, 문제를 일찍 잡고 코드 품질을 지킨다.',
 '풀 리퀘스트는 "제가 고친 내용을 팀 코드에 합쳐도 될까요?" 하고 올리는 검토 요청서예요. 팀원이 변경 내용을 읽고 댓글로 의견을 준 뒤, 괜찮으면 합쳐요.', 'head 브랜치를 push한 뒤 base 브랜치를 골라 PR을 연다. Files changed 탭의 diff로 리뷰하고 Checks 탭에서 CI를 확인하며, 병합 상태의 조건이 모두 풀리면 병합한다.', 'PR은 병합 전에 변경·토론·자동 검사·승인을 한 단위로 묶어 기준 브랜치를 보호하는 장치다. 리뷰를 기다리는 시간이 생기는 대신, 문제를 base 브랜치에 들어가기 전에 잡는다.',
 '## 핵심
- 흐름: 작업 브랜치(head)에서 커밋하고 push → 합칠 대상 브랜치(base)를 골라 PR 생성 → 리뷰·수정 → 병합.
- PR 화면은 탭으로 나뉜다. Conversation(설명·타임라인·댓글·리뷰), Commits(브랜치 변화), Checks(자동 테스트·빌드), Files changed(리뷰어가 보는 diff), Findings(코드 스캐닝 같은 자동 리뷰 결과)다.
- 병합 상태(merge status)는 PR 머리 부분과 병합 상자에 막는 요인·빠진 승인 같은 조건을 보여 준다.
- draft PR은 병합할 수 없고 코드 오너에게 리뷰 요청이 자동으로 가지 않는다. ready for review로 바꾸면 코드 오너에게 리뷰가 요청된다.

## 주의
- 완성 전 작업을 공유할 때는 일반 PR 대신 draft PR로 열면 정식 리뷰 요청 없이 진행 상황을 보여 줄 수 있다.
- PR을 연 뒤 base 브랜치가 바뀌면, 같은 두 브랜치라도 PR 화면과 compare 화면의 diff가 다르게 보일 수 있다. PR 화면은 그 PR이 들여온 변경에 집중한다.
- fork는 원본(upstream) 저장소와 Git 데이터를 공유하므로, fork에 올린 내용은 upstream과 다른 fork에서도 접근할 수 있다.',
 '풀 리퀘스트는 회사에서 결재 서류를 올리는 것과 비슷해요. 내 브랜치에서 고친 내용을 서류로 올리면, 팀원이 내용을 읽고 "여기는 이렇게 바꾸면 좋겠어요" 같은 의견을 달아 줘요. 고칠 점을 반영하고 승인을 받으면 팀의 기준 브랜치에 합쳐요. PR 화면에는 바뀐 줄을 보여 주는 탭, 커밋 목록 탭, 자동 테스트 결과 탭이 있어서 리뷰어가 필요한 정보를 한곳에서 볼 수 있어요. 아직 다 만들지 않았다면 draft(초안)로 열어서 "진행 중이에요"라고 보여 줄 수도 있어요.

## 용어
- 브랜치: 원래 코드와 떨어져서 작업하는 갈래예요.
- base 브랜치: 내 변경을 합쳐 넣을 대상 브랜치예요 (예: `develop`).
- head 브랜치: 내 변경이 들어 있는 작업 브랜치예요.
- 병합(merge): 한 브랜치의 변경을 다른 브랜치에 합치는 일이에요.
- 리뷰: 다른 사람이 변경을 읽고 의견이나 승인을 남기는 일이에요.
- diff: 바뀌기 전과 후를 줄 단위로 비교해 보여 주는 화면이에요.

## 언제 보나요
팀 프로젝트에서 내 브랜치 작업을 `develop`이나 `main`에 합치고 싶을 때 처음 만들게 돼요.', '## 순서
1. `feature/login` 같은 topic 브랜치를 만들어 커밋하고 원격에 push한다.
2. base(`develop`)와 head(`feature/login`)를 골라 PR을 연다. 완성 전이면 draft로 연다.
3. GitHub는 PR을 열 때 head 브랜치와, 가능하면 시뮬레이션한 병합 결과를 가리키는 임시 Git 참조를 만든다. CI 같은 연동 도구는 base 브랜치를 바꾸지 않고 이 참조로 PR을 평가한다.
4. 리뷰어는 Files changed 탭에서 diff를 읽고 댓글·리뷰를 남긴다. 작성자는 같은 브랜치에 커밋을 더 push해 반영한다.
5. 병합 상태에 막는 요인과 빠진 승인이 없으면 병합한다.

## 왜 이 순서인가
변경을 base에 넣기 전에 검사와 토론을 끝내려는 순서다. 임시 병합 참조 덕분에 "합치면 어떻게 되는가"를 base를 건드리지 않고 미리 확인할 수 있다.

## 주의
- draft PR은 병합할 수 없다. 리뷰를 받을 준비가 되면 ready for review로 바꾸고, 반대로 언제든 다시 draft로 돌릴 수 있다.
- 오래 열어 둔 PR은 base가 앞서 나가 diff가 compare 화면과 달라 보일 수 있다. 리뷰는 PR 화면 기준으로 본다.', '## 설계 의도
PR은 변경 설명·커밋 이력·자동 검사·diff·자동 리뷰 결과를 한 화면에 모아, 작성자와 리뷰어가 병합 시점을 함께 정하게 한다. 병합 조건(승인·검사)은 병합 상태로 드러나므로 규칙을 사람의 기억이 아니라 화면에서 확인한다. 대가는 리뷰 대기 시간과, 오래 열린 PR일수록 base와 멀어지는 비용이다.

## 다른 선택지
- fork and pull 모델: 읽기 권한만 있어도 upstream을 fork해 PR을 보낼 수 있다. 사전 조율 없이 기여할 수 있어 오픈 소스에서 널리 쓰인다.
- shared repository 모델: 협업자가 한 저장소에 push 권한을 갖고 topic 브랜치를 만들어 PR로 합친다. 작은 팀과 비공개 프로젝트에서 더 일반적이다.
- 진행 중 공유는 draft PR로, 정식 리뷰 요청은 ready for review 전환으로 단계를 나눌 수 있다.

## 위험
- fork는 upstream과 Git 데이터를 공유하므로, fork에 올린 비밀값은 upstream과 다른 fork에서도 보일 수 있다.
- CI가 시뮬레이션한 병합 참조를 기준으로 돌면 head 브랜치 단독 결과와 다를 수 있다. CI 결과가 로컬과 다르면 이 참조를 먼저 의심해 본다.',
 '# 1) develop에서 작업 브랜치(head)를 만든다
git switch develop
git pull
git switch -c feature/login

# 2) 커밋하고 원격에 push
git add src/login
git commit -m "feat(auth): 로그인 폼 추가"
git push -u origin feature/login

# 3) base=develop, head=feature/login으로 draft PR 열기 (GitHub CLI)
gh pr create --base develop --head feature/login --draft \\
  --title "feat(auth): 로그인 폼" --body "진행 중: 검증 메시지 남음"

# 4) 준비되면 ready for review로 바꿔 코드 오너에게 리뷰 요청
gh pr ready

# 5) 리뷰 반영은 같은 브랜치에 커밋을 더 push하면 PR에 붙는다
git commit -am "fix(auth): 리뷰 반영"
git push

# 6) CI(Checks 탭) 결과 확인
gh pr checks',
 'PUBLISHED', 'SEED', 'https://docs.github.com/en/pull-requests/collaborating-with-pull-requests/proposing-changes-to-your-work-with-pull-requests/about-pull-requests'),

-- data/seed/concepts/tooling/git-rebase.md
('git rebase와 merge 고르기', 'tooling', 'JUNIOR',
 '`git rebase`는 내 커밋들을 새 기준점 위에 하나씩 다시 적용해 히스토리를 일직선으로 만든다. 다른 사람과 함께 쓰는 브랜치는 merge로 받고, rebase는 혼자 쓰는 브랜치를 정리할 때 쓰기를 권한다.',
 'rebase는 내가 쌓은 커밋들을 떼어 내서 최신 기준 위에 다시 하나씩 붙이는 명령이에요. 기록이 한 줄로 깔끔해지지만, 커밋이 새로 만들어져서 함께 쓰는 브랜치에는 조심해야 해요.', '`git rebase <upstream>`은 upstream에 없는 커밋을 cherry-pick처럼 upstream 끝에 차례로 다시 적용한다. `-i`로 커밋을 합치거나 고치고, 충돌 시 `--continue`·`--skip`·`--abort`로 진행한다.', 'rebase는 커밋을 새로 만들어 일직선 히스토리를 얻는 대신 기존 커밋의 정체성을 버린다. 기본으로 병합 커밋도 버리므로, 줄기 구조를 지키려면 `--rebase-merges`로 병합 커밋을 다시 만들게 해야 한다.',
 '## 핵심
- `git rebase <upstream>`은 upstream에 없는 내 커밋을 골라 upstream 끝 위에 순서대로 다시 적용한다.
- 다시 적용된 커밋은 내용이 같아도 새 커밋이다. 원래 커밋은 그 브랜치에 남지 않는다.
- `git rebase -i`는 커밋 목록을 편집기로 열어 `pick`·`reword`·`squash`·`fixup`·`drop`으로 정리하게 해 준다.
- 충돌이 나면 해당 커밋에서 멈춘다. 고친 뒤 `git add` → `git rebase --continue`, 건너뛰려면 `--skip`, 취소는 `--abort`.

## 주의
- 다른 사람이 이미 받아 간 브랜치는 rebase하지 말고 merge로 합치기를 권한다.
- rebase 중에는 ours와 theirs가 merge 때와 반대다. ours는 새 기준 위에 쌓인 쪽, theirs는 내 브랜치 커밋이다.
- 잘못 rebase했으면 `ORIG_HEAD`나 reflog(`브랜치@{1}`)로 이전 끝을 찾아 되돌린다.',
 'rebase는 블록을 옮겨 쌓는 일과 비슷해요. 내가 어제 쌓은 블록 세 개를 떼어 내고, 그사이 팀원이 올려 둔 최신 블록 위에 같은 순서로 다시 올려요. 결과만 보면 처음부터 최신 위에서 작업한 것처럼 한 줄로 보여요. 하지만 다시 올린 블록은 새 블록이라 이름(해시)이 바뀌어요. 그래서 이미 다른 사람이 가져간 블록을 이렇게 바꾸면 그 사람의 기록과 어긋나요. 그래서 처음에는 혼자 쓰는 브랜치를 PR 전에 정리할 때만 rebase를 써 보고, 함께 쓰는 브랜치는 merge로 받기를 권해요.

## 용어
- upstream: `git rebase <upstream>`에서 내 커밋을 옮겨 붙일 출발점이에요. 생략하면 브랜치에 설정된 upstream을 써요.
- 대화형 rebase(`-i`): 커밋 순서를 바꾸거나 여러 커밋을 하나로 합칠 때 쓰는 방식이에요. 목록의 `pick`을 `squash`·`fixup`·`edit` 같은 명령으로 바꿔요.
- `ORIG_HEAD`: rebase 시작 전 브랜치 끝을 가리키는 표시예요. 되돌릴 때 써요.', '## 순서
1. Git은 현재 브랜치에서 upstream에 없는 커밋 목록을 만든다.
2. upstream 끝으로 이동한다(분리된 HEAD 상태).
3. 목록의 커밋을 하나씩 다시 적용한다. 충돌이 나면 그 커밋에서 멈춘다.
4. 끝나면 브랜치 이름을 새로 만든 마지막 커밋으로 옮긴다.

이 순서 때문에 충돌을 커밋마다 따로 풀게 된다. merge는 한 번에 풀지만 rebase는 커밋 수만큼 멈출 수 있다.

## 자주 쓰는 형태
- `git rebase -i HEAD~3`: 최근 세 커밋을 정리한다. 목록의 커밋 이름은 고치지 말고 앞의 명령만 바꾼다.
- `git commit --fixup <커밋>` 후 `git rebase -i --autosquash`: fixup 커밋을 대상 바로 뒤로 옮겨 합친다.
- `--autostash`: 커밋 안 한 변경을 잠시 치워 두고 rebase한 뒤 다시 적용한다.

## 주의
- 충돌 해결 중 ours·theirs가 merge와 반대다. ours 전략으로 rebase하면 내 브랜치의 패치가 모두 비워져 의미가 없다.
- 그만두는 방법이 둘이다. 시작 전으로 돌아가려면 `--abort`, 지금 상태를 그대로 두고 rebase만 끝내려면 `--quit`을 쓴다.
- 이미 push해 다른 사람이 받은 브랜치는 rebase하지 말고 merge로 받기를 권한다.', '## 고르는 기준
- rebase는 기본으로 병합 커밋을 할 일 목록에서 빼고, 옮긴 커밋을 하나의 일직선 브랜치로 놓는다.
- 그래서 혼자 쓰는 브랜치를 PR 전에 다듬을 때 쓰고, 여러 사람이 받아 가는 브랜치는 merge로 합치기를 권한다.

## 실제로 생길 위험
- 내 브랜치가 딛고 선 공유 브랜치를 누군가 rebase해 force push하면, 내 브랜치는 사라진 옛 커밋을 끌고 다니게 된다. 다시 맞출 때는 옛 기준 위치를 reflog에서 찾아 `--onto`로 지정한다.
- 잘못된 rebase를 되돌릴 때는 reflog에서 rebase 전 위치를 찾아 그리로 reset한다. `ORIG_HEAD`는 다른 명령이 덮어쓸 수 있어 믿을 만한 복구 지점이 아니다.

## 다른 선택지
- `--rebase-merges`: 병합 커밋을 펴지 않고 다시 만들어 줄기 구조를 지킨다.
- `--onto`: 다른 기준으로 옮기거나 중간 커밋 범위를 빼낸다.
- `--keep-base`: 새 커밋을 만들 출발점을 upstream과 브랜치의 merge base로 둔다.',
 '# 혼자 쓰는 기능 브랜치를 PR 전에 최신 develop 위로 옮기기
git switch feature/quiz
git fetch origin
git rebase origin/develop

# 충돌이 나면 해당 커밋에서 멈춘다
git status
git add src/main/java/com/example/quiz/QuizService.java
git rebase --continue           # 이 커밋 건너뛰기: --skip, 전체 취소: --abort

# 최근 커밋 정리: 오타 수정 커밋을 대상 커밋에 합치기
git commit --fixup HEAD~1
git rebase -i --autosquash HEAD~3

# 잘못 rebase했을 때 이전 끝 찾기
git reflog show feature/quiz
git reset --hard feature/quiz@{1}

# 공유 브랜치(develop 등)는 rebase 대신 merge로 받는다
git switch feature/quiz
git merge origin/develop',
 'PUBLISHED', 'SEED', 'https://git-scm.com/docs/git-rebase'),

-- data/seed/concepts/tooling/github-actions.md
('GitHub Actions CI 워크플로', 'tooling', 'JUNIOR',
 'GitHub Actions는 빌드·테스트·배포를 자동화하는 CI/CD 플랫폼이다. `.github/workflows`의 YAML 파일로 워크플로를 정의해, push나 pull request 같은 이벤트가 일어날 때마다 러너에서 잡과 스텝을 실행한다.',
 'GitHub Actions는 코드를 올릴 때마다 대신 빌드하고 테스트해 주는 로봇 도우미예요. 무엇을 언제 할지는 저장소의 `.github/workflows` 폴더에 YAML 파일로 적어 둬요.', '`.github/workflows/*.yml`에 `on`으로 트리거 이벤트(`push`·`pull_request`)를, `jobs`에 잡을 적는다. 잡마다 `runs-on`으로 러너를 고르고 `steps`에서 `uses`(액션)나 `run`(셸 명령)을 순서대로 실행한다.', '잡을 실행 단위로 나눠 기본은 병렬로 돌리고 필요한 곳에만 의존을 거는 구조다. 실행마다 새 가상 머신을 쓰므로 결과가 이전 실행에 덜 흔들리는 대신, 잡 사이에 상태를 넘기려면 따로 설계해야 한다.',
 '## 핵심
- 워크플로(workflow): 하나 이상의 잡을 실행하는 자동화 과정이다. 저장소의 `.github/workflows` 디렉터리에 YAML 파일로 두고, 저장소 하나에 여러 개를 둘 수 있다.
- 이벤트(event): 워크플로 실행을 일으키는 저장소 활동이다. pull request 생성, 이슈 열기, 커밋 push 외에 일정·REST API 호출·수동 실행으로도 시작할 수 있다.
- 잡(job): 같은 러너에서 실행되는 스텝 묶음이다. 잡끼리는 기본으로 의존이 없어 병렬로 돌고, 의존을 걸면 앞 잡이 끝난 뒤 실행된다.
- 스텝(step): 직접 쓴 셸 스크립트이거나 액션이다. 기본으로 순서대로 실행되고, 같은 러너를 쓰므로 앞 스텝의 결과를 뒤 스텝이 쓸 수 있다.
- 액션(action)은 저장소 체크아웃·툴체인 설정처럼 자주 하는 일을 묶은 재사용 단위이고, 러너(runner)는 워크플로를 실행하는 서버다.

## 주의
- 워크플로 실행마다 새로 준비된 가상 머신에서 돌므로, 저장소 코드를 쓰려면 먼저 체크아웃 액션으로 받아 와야 한다.
- 다른 잡의 결과가 필요한 잡에는 `needs`로 의존을 적는다. 적지 않으면 병렬로 시작되어 순서가 보장되지 않는다.
- 러너 하나는 한 번에 잡 하나만 실행한다. 여러 운영체제나 언어 버전에서 같은 잡을 돌리려면 matrix를 쓴다.',
 'GitHub Actions는 공장의 자동 검사 라인과 비슷해요. 부품(코드)이 들어올 때마다 정해진 순서대로 조립(빌드)하고 검사(테스트)해서 불량이 있으면 알려 줘요. 무엇을 어떤 순서로 할지는 `.github/workflows` 폴더의 YAML 파일에 적어요. 그러면 누군가 pull request를 열거나 코드를 push할 때마다 GitHub가 준비한 컴퓨터에서 그 일을 자동으로 해 줘요. 팀 프로젝트에서는 리뷰어가 코드를 읽기 전에 빌드와 테스트가 통과했는지 먼저 확인할 수 있어서 좋아요.

## 용어
- CI(지속적 통합): 코드를 합칠 때마다 자동으로 빌드·테스트하는 방식이에요.
- 워크플로: 자동으로 실행할 작업 전체를 적은 YAML 파일 하나예요.
- 이벤트: push, pull request 열기처럼 워크플로를 시작하게 하는 일이에요.
- 잡과 스텝: 잡은 한 컴퓨터에서 하는 일 묶음이고, 스텝은 그 안의 한 단계예요.
- 러너: 워크플로를 실제로 실행하는 컴퓨터(서버)예요.

## 언제 보나요
저장소에 `.github/workflows/gradle.yml` 같은 파일이 있거나, pull request 화면에 초록 체크·빨간 X 표시가 보이면 GitHub Actions가 돌고 있는 거예요.', '## 순서
1. 저장소에서 이벤트가 일어나면 그 이벤트를 `on`에 적은 워크플로가 실행된다. CI라면 보통 `push`와 `pull_request`를 함께 건다.
2. `jobs` 아래 잡들이 시작된다. 의존이 없는 잡은 병렬로 돌고, `needs: build`처럼 의존을 건 잡은 `build`가 끝나기를 기다린다.
3. 잡은 자기 러너(가상 머신이나 컨테이너)에서 `steps`를 위에서부터 차례로 실행한다.

## 왜 이 순서인가
스텝들은 같은 러너에서 돌아 파일 시스템을 공유하므로, 체크아웃 → 툴체인 설정 → 빌드 → 테스트 순서로 두면 앞 단계가 만든 결과를 뒤 단계가 그대로 쓴다. 반대로 잡은 서로 다른 러너에서 돌기 때문에 순서가 필요할 때만 `needs`를 건다. 여러 아키텍처 빌드 잡을 병렬로 돌리고, 그 빌드들에 의존하는 패키징 잡을 마지막에 두는 식이다.

## 주의
- `actions/checkout` 스텝을 빼면 러너에는 저장소 코드가 없다. 실행마다 새 가상 머신이기 때문이다.
- 액션은 `uses: 소유자/이름@버전`으로 쓴다. 직접 셸 명령을 쓰려면 `run`을 쓴다.
- 러너 운영체제는 `runs-on`으로 고른다. GitHub는 Ubuntu Linux·Windows·macOS 러너를 제공하고, 직접 운영하는 self-hosted 러너도 쓸 수 있다.', '## 설계 의도
워크플로를 이벤트 → 잡 → 스텝으로 나눠, 병렬로 돌 수 있는 단위(잡)와 순서가 묶인 단위(스텝)를 구분했다. 잡은 기본으로 의존이 없어 병렬로 돌고, 스텝은 같은 러너에서 순서대로 돌며 데이터를 공유한다. 워크플로 실행마다 새로 준비된 가상 머신을 쓰므로 이전 실행이 남긴 상태에 영향을 받지 않는다. 대가는 잡 사이에 결과를 넘기거나 같은 준비 작업을 반복하는 비용이다.

## 다른 선택지
- 운영체제·언어 버전 조합마다 같은 잡을 돌릴 때는 잡을 복사하지 않고 matrix를 쓴다.
- 여러 저장소에서 같은 절차를 쓰면 액션으로 묶거나 다른 워크플로를 참조하는(재사용 워크플로) 방식으로 중복을 줄인다.
- 특정 운영체제나 하드웨어가 필요하면 self-hosted 러너를, 더 큰 사양이 필요하면 GitHub의 larger runners를 고른다.

## 위험
- 러너 하나는 한 번에 잡 하나만 실행하므로, 잡을 잘게 나눌수록 러너 대기와 반복 준비 시간이 늘 수 있다.
- 워크플로는 이슈 생성 같은 CI 밖 이벤트로도 실행될 수 있으니, `on`에 건 이벤트가 의도한 것인지 확인하는 편이 좋다.',
 '# .github/workflows/ci.yml
name: CI

# 이벤트: develop으로 오는 PR과 develop·main push마다 실행
on:
  pull_request:
    branches: [develop]
  push:
    branches: [develop, main]

jobs:
  # 잡 1: 백엔드 빌드·테스트
  backend:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4 # 액션: 저장소 코드 받기
      - uses: actions/setup-java@v4 # 액션: JDK 설치
        with:
          distribution: temurin
          java-version: "21"
      - name: Build and test # 셸 명령 스텝
        working-directory: backend
        run: ./gradlew build

  # 잡 2: 프론트엔드 (backend와 의존이 없어 병렬로 실행)
  frontend:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with:
          node-version: "24"
      - working-directory: frontend
        run: |
          npm ci
          npm run lint
          npm run build

  # 잡 3: 두 잡이 모두 성공한 뒤에만 실행
  report:
    needs: [backend, frontend]
    runs-on: ubuntu-latest
    steps:
      - run: echo "backend와 frontend 검사 통과"',
 'PUBLISHED', 'SEED', 'https://docs.github.com/en/actions/get-started/understand-github-actions'),

-- data/seed/concepts/tooling/gitignore.md
('.gitignore', 'tooling', 'BEGINNER',
 '`.gitignore`는 Git이 추적하지 않을 파일의 패턴을 적는 파일이다. 빌드 결과물, `node_modules`, 비밀값이 든 `.env`가 실수로 커밋되지 않게 막는다.',
 '`.gitignore`는 "이 파일들은 Git에 올리지 마"라고 적어 두는 목록이에요. 비밀번호가 든 파일이나 자동으로 만들어지는 폴더가 실수로 저장소에 올라가지 않게 해 줘요.', '`.gitignore`는 추적하지 않을 경로를 glob 패턴으로 적는다. `/`·`*`·`**`·`!` 규칙으로 범위를 정하고, 이미 추적 중인 파일에는 적용되지 않아 `git rm --cached`로 먼저 추적을 끊어야 한다.', '패턴 출처를 공유용(`.gitignore`)·저장소 전용(`info/exclude`)·개인 전역(`core.excludesFile`)으로 나눠 팀 규칙과 개인 환경을 분리한다. 대신 "추적 전 파일만 막는다"는 한계가 있어 이미 커밋된 비밀값은 지켜 주지 못한다.',
 '## 핵심
- 한 줄에 패턴 하나. `#`으로 시작하면 주석, 빈 줄은 아무것도 맞추지 않는다.
- 끝에 `/`를 붙이면 디렉터리만 맞춘다(`build/`). 앞이나 중간에 `/`가 있으면 그 `.gitignore`가 있는 위치 기준이다.
- `!`로 시작하면 앞에서 제외한 것을 다시 포함한다(`!.env.example`).
- 모두가 공유할 패턴은 `.gitignore`, 나만 쓰는 패턴은 `.git/info/exclude`나 전역 설정 `core.excludesFile`에 둔다.

## 주의
- **이미 추적 중인 파일은 `.gitignore`에 적어도 무시되지 않는다.** `.env`를 한 번 커밋했다면 `git rm --cached .env`로 추적을 끊고 패턴을 추가한다. 이미 올라간 비밀값은 바꿔야 한다.
- 상위 디렉터리를 제외하면 그 안의 파일은 `!`로 다시 포함할 수 없다. Git이 제외된 디렉터리 안을 보지 않기 때문이다.
- `*`는 `/`를 넘지 않는다. 하위 폴더까지 맞추려면 `**`를 쓴다.',
 '`.gitignore`는 택배를 보낼 때 붙이는 "이건 넣지 마세요" 메모 같아요. Git은 폴더 안의 파일을 전부 살펴보는데, 이 메모에 적힌 이름과 맞는 파일은 못 본 척해요. Vue 프로젝트의 `node_modules`처럼 크고 다시 만들 수 있는 폴더, 스프링 빌드 결과물 `build/`, 비밀 키가 들어 있는 `.env`를 보통 여기에 적어요. 프로젝트를 처음 만들 때, 그리고 `git status`에 올리면 안 되는 파일이 보일 때 열어 보게 돼요. 한 가지 꼭 기억할 점은, 이미 한 번 커밋한 파일은 나중에 메모에 적어도 계속 추적된다는 거예요.

## 용어
- 추적(tracked): Git이 이미 기록하고 있는 파일이에요.
- 패턴: `*.log`처럼 여러 파일 이름을 한 번에 가리키는 표현이에요. `*`는 아무 글자나 뜻해요.
- `!`: 앞에서 빼 둔 파일을 다시 넣겠다는 표시예요.', '## 패턴 규칙
- `/`가 앞이나 중간에 있으면 그 `.gitignore` 위치 기준이고, 없으면 그 아래 어느 깊이에서든 맞춘다. `hello.*`는 모든 깊이, `/hello.*`는 맨 위만이다.
- 끝의 `/`는 디렉터리만: `foo/`는 `foo` 폴더와 그 안을 맞추지만 같은 이름의 파일은 맞추지 않는다.
- `*`·`?`는 `/`를 넘지 않는다. `**/foo`는 어느 폴더의 `foo`든, `abc/**`는 `abc` 안 전부, `a/**/b`는 중간 폴더 수와 상관없이 맞춘다.
- `#` 주석, 빈 줄, 끝의 공백은 무시된다. 문자 그대로 쓰려면 `\\`로 이스케이프한다.

## 어느 패턴이 이기나
- 명령줄 패턴 → 경로 쪽 `.gitignore`(하위 폴더 파일이 상위를 덮는다) → `.git/info/exclude` → `core.excludesFile` 순으로 우선한다.
- 같은 단계 안에서는 마지막에 맞은 패턴이 결정한다. 그래서 `*.html` 다음 줄의 `!foo.html`이 살아난다.

## 주의
- `.env`를 이미 커밋했다면 `git rm --cached .env` 후 `.env`를 패턴에 추가한다. 그래야 다음 커밋부터 다시 들어오지 않는다.
- `build/` 전체를 제외해 두고 그 안의 파일 하나를 `!`로 살리려 하면 동작하지 않는다. 부모 폴더 대신 `build/*`처럼 안쪽을 제외한 뒤 다시 포함한다.', '## 설계 의도
패턴 출처를 셋으로 나눈 것은 공유 범위가 달라서다. 팀 전체 규칙은 커밋되는 `.gitignore`, 이 저장소에서만 나에게 필요한 것은 클론에 공유되지 않는 `info/exclude`, 편집기 백업 파일처럼 모든 저장소에 공통인 개인 습관은 `core.excludesFile`에 둔다. 개인 편집기 패턴으로 팀 `.gitignore`를 어지럽히지 않게 하려는 분리다.

## 포기한 것
`.gitignore`는 추적되지 않은 파일에만 작동한다. 이미 인덱스에 들어간 파일은 계속 추적되므로, 비밀값을 한 번 커밋하면 패턴 추가만으로는 막을 수 없다. `git rm --cached`는 앞으로의 추적만 끊을 뿐이니, 노출된 키는 교체하는 것이 맞다.

## 위험
- 제외된 디렉터리 안은 Git이 내려가 보지 않으므로 하위 파일 재포함이 조용히 실패한다. 화이트리스트 방식이 필요하면 `/*`로 내용만 제외하고 `!/폴더`로 단계마다 다시 연다.
- 저장소 밖 출처(`info/exclude`, `core.excludesFile`)의 패턴은 저장소 루트 기준으로 해석된다는 점도 다르다.',
 '# 빌드 결과물 (Spring Boot / Gradle)
build/
.gradle/

# 프론트엔드 의존성과 빌드 결과 (Vue / Vite)
node_modules/
dist/

# 비밀값이 든 환경 파일은 올리지 않고, 예시 파일만 올린다
.env
.env.*
!.env.example

# Vite의 로컬 전용 env 파일
*.local

# 로그
*.log

# 이미 커밋된 .env를 추적에서 빼려면 (터미널에서)
#   git rm --cached .env
#   git commit -m "chore: .env 추적 중지"',
 'PUBLISHED', 'SEED', 'https://git-scm.com/docs/gitignore'),

-- data/seed/concepts/tooling/gradle-dependencies.md
('Gradle 의존성 구성 (implementation·testImplementation)', 'tooling', 'JUNIOR',
 'Gradle은 `dependencies` 블록에 "구성 이름 + 의존성 표기"를 한 줄씩 적어 라이브러리를 선언한다. `implementation`·`runtimeOnly`·`testImplementation` 같은 구성 이름이 그 라이브러리를 어디에서(컴파일·실행·테스트) 쓸지 정한다.',
 'Gradle 의존성 구성은 "이 라이브러리는 앱을 만들 때 쓰고, 저 라이브러리는 테스트할 때만 써"라고 꼬리표를 붙이는 방법이에요. 꼬리표에 따라 Gradle이 필요한 곳에만 라이브러리를 넣어 줘요.', '`dependencies { implementation ''그룹:이름:버전'' }`처럼 구성 이름과 좌표를 적는다. `implementation`은 본 코드, `runtimeOnly`는 실행 때만, `testImplementation`은 테스트 코드용이며 `./gradlew dependencies`로 구성별 트리를 확인한다.', '구성으로 의존성의 쓰임새를 나눠 각 클래스패스에 필요한 것만 싣는다. 각 클래스패스에 실리는 라이브러리가 구성별로 정해지는 대신, 어느 구성에 무엇이 들어가는지를 개발자가 정확히 알아야 한다.',
 '## 핵심
- 외부 라이브러리는 `그룹:이름:버전` 형식으로 적는다. 예: `com.google.guava:guava:23.0`.
- 구성(configuration)은 의존성의 사용 범위다. 컴파일 때, 실행 때, 테스트 때처럼 쓰임새를 나눈다.
- 내가 선언한 라이브러리가 다시 필요로 하는 라이브러리(전이 의존성)도 Gradle이 자동으로 함께 가져온다.
- 멀티 프로젝트에서는 `project(":모듈")`로 다른 모듈을 의존성으로 건다.

## 주의
- 테스트에서만 쓰는 라이브러리(JUnit·Testcontainers 등)를 `implementation`에 넣으면 운영 코드 쪽에도 딸려 간다. 테스트용은 `testImplementation`에 둔다.
- `files(...)`로 jar 파일을 직접 거는 방식은 전이 의존성 같은 메타데이터가 없다. 가능하면 저장소의 모듈 의존성이나 프로젝트 의존성을 쓴다.
- 버전 충돌이 의심되면 추측하지 말고 `./gradlew dependencies`로 실제 트리를 본다.',
 'Gradle 의존성은 이삿짐 상자에 붙이는 꼬리표와 비슷해요. "거실용", "창고용"처럼 꼬리표를 붙이면 짐이 맞는 방으로 가듯, `implementation`은 앱 본체에, `testImplementation`은 테스트에만 라이브러리를 넣어 줘요. 스프링 부트 프로젝트의 `build.gradle`을 열면 `dependencies { ... }` 안에 이런 줄이 여러 개 있어요. 라이브러리 이름은 `그룹:이름:버전`처럼 콜론으로 이어 적어요. 내가 적은 라이브러리가 다른 라이브러리를 필요로 하면 그것도 Gradle이 알아서 가져와요. "이 의존성을 추가하세요"라는 안내를 받으면 어느 꼬리표로 넣는지 먼저 확인해 보세요.

## 용어
- 의존성: 내 프로젝트가 가져다 쓰는 라이브러리예요.
- 구성(configuration): `implementation`처럼 라이브러리를 어디에 쓸지 정하는 꼬리표예요.
- 전이 의존성: 내가 쓰는 라이브러리가 다시 쓰는 라이브러리예요.', '## 선언 형식
- 한 줄 = 구성 이름 + 의존성 표기. Groovy DSL(`build.gradle`)과 Kotlin DSL(`build.gradle.kts`) 모두 같은 구조다.
- 의존성 종류는 셋이다. 저장소에 있는 모듈 의존성(`그룹:이름:버전`), 같은 빌드 안의 프로젝트 의존성(`project(":utils")`), 로컬 파일 의존성(`files(...)`·`fileTree(...)`).
- 어느 저장소에서 찾을지는 빌드 파일에 따로 적는다.

## 구성 고르기
- `implementation`: 본 코드가 직접 쓰는 라이브러리.
- `runtimeOnly`: 컴파일에는 필요 없고 실행할 때만 필요한 것. 예: JDBC 드라이버.
- `compileOnly`: 컴파일할 때만 필요한 것.
- `testImplementation`: 테스트 코드에서만 쓰는 것.

## 확인 순서
1. `./gradlew dependencies`(멀티 프로젝트면 `./gradlew app:dependencies`)를 실행한다.
2. 구성마다 트리가 나온다. 실행 클래스패스에는 `implementation`과 `runtimeOnly`에 적은 것과 그 전이 의존성이 함께 보인다.
3. 같은 라이브러리의 버전이 여러 곳에서 다르게 요구되면 이 트리에서 원인을 찾는다.

## 주의
- 드라이버를 `implementation`에 넣어도 동작은 하지만, 본 코드가 드라이버 클래스에 직접 의존하게 될 여지가 생긴다. 쓰임새에 맞는 구성을 고른다.', '## 설계 의도
Gradle은 의존성을 생산자와 소비자 관계로 본다. 라이브러리나 모듈은 산출물을 만드는 쪽이고, 내 프로젝트의 구성은 그 산출물을 소비하는 쪽이다. 구성을 쓰임새별로 나누면 컴파일·실행·테스트 클래스패스마다 필요한 것만 담을 수 있다. 대가는 선언 위치를 잘못 고르면 테스트 라이브러리가 운영 클래스패스로 새거나, 실행에 필요한 것이 빠지는 실수가 생긴다는 점이다.

## 다른 선택지
- 같은 빌드 안의 코드는 jar를 복사해 `files(...)`로 걸기보다 프로젝트 의존성으로 건다. 파일 의존성에는 메타데이터가 없어 전이 의존성이 따라오지 않는다.
- 사내 jar라도 바이너리 저장소에 올려 모듈 의존성으로 쓰는 편이 관리가 쉽다.

## 위험
- 전이 의존성은 자동으로 들어오므로, 내가 적지 않은 라이브러리가 클래스패스에 있을 수 있다.
- 버전 충돌은 빌드 파일만 봐서는 드러나지 않는다. `dependencies` 작업의 트리로 확인한다.',
 '// build.gradle (Groovy DSL, Spring Boot 백엔드)
plugins {
    id ''java''
    id ''org.springframework.boot'' version ''3.4.0''
    id ''io.spring.dependency-management'' version ''1.1.6''
}

repositories {
    mavenCentral()
}

dependencies {
    // 본 코드가 직접 쓰는 라이브러리
    implementation ''org.springframework.boot:spring-boot-starter-web''
    implementation ''org.mybatis.spring.boot:mybatis-spring-boot-starter:3.0.4''
    implementation ''org.flywaydb:flyway-core''

    // 실행할 때만 필요한 것: JDBC 드라이버
    runtimeOnly ''com.mysql:mysql-connector-j''

    // 테스트 코드에서만 쓰는 것
    testImplementation ''org.springframework.boot:spring-boot-starter-test''
    testImplementation ''org.testcontainers:mysql''

    // 같은 빌드 안의 다른 모듈 (멀티 프로젝트일 때)
    // implementation project('':common'')
}

// 구성별 의존성 트리 보기:  ./gradlew dependencies --configuration runtimeClasspath',
 'PUBLISHED', 'SEED', 'https://docs.gradle.org/current/userguide/declaring_dependencies.html'),

-- data/seed/concepts/tooling/package-json.md
('package.json과 의존성 버전 범위', 'tooling', 'BEGINNER',
 '`package.json`은 배포에 필요한 `name`·`version`, 생명주기마다 실행할 `scripts`, 패키지 이름을 버전 범위에 대응시킨 의존성 목록을 담는 파일이다. 의존성마다 정확한 버전 대신 `^`·`~`·`1.2.x` 같은 범위를 적을 수 있어, 어떤 버전까지 받아들일지 정한다.',
 '`package.json`은 내 프로젝트가 어떤 패키지를 어느 버전 범위로 쓰는지, 그리고 어떤 명령(`scripts`)을 실행하는지 적어 두는 파일이에요.', '`package.json`은 `scripts`·`dependencies`·`devDependencies`·`engines` 등을 담는다. 의존성 값에는 정확한 버전, `^`·`~`·`x` 범위, `||` 조합, git URL, 로컬 경로, dist-tag를 쓸 수 있다.', '`package.json`은 "어떤 범위면 괜찮은가"라는 의도만 적고 실제 설치 버전 고정은 lock 파일에 맡긴다. 범위로 업데이트를 쉽게 받는 대신, 재현성은 lock 파일을 함께 관리해야 얻는다.',
 '## 핵심
- `scripts`는 생명주기 이벤트(키)와 그 시점에 실행할 명령(값)을 짝지은 객체다.
- `dependencies`는 패키지 이름을 버전 범위에 대응시키고, `devDependencies`는 패키지 루트에서 `npm install`이나 `npm link`를 할 때 설치된다.
- 버전 범위는 공백으로 구분한 설명자로 적는다. 예를 들어 모든 1.x 버전과 맞는다면 `^1.0`이나 `1.x`로 표현한다.
- `"private": true`면 npm이 이 패키지의 공개 배포를 거부한다.

## 주의
- `engines`는 기본적으로 권고일 뿐이다. `engine-strict` 설정이 없으면 맞지 않는 Node 버전에서도 설치가 막히지 않는다.
- 범위만 적혀 있으면 설치 시점마다 다른 버전이 깔릴 수 있다. 팀원과 같은 버전을 맞추는 것은 lock 파일의 몫이다.',
 '`package.json`은 요리 레시피의 재료 목록 같은 파일이라고 생각하면 쉬워요. `dependencies`에는 내 프로젝트가 쓰는 패키지 이름과 받아들일 버전 범위를 짝지어 적어요. 버전은 딱 하나가 아니라 범위로 적을 수 있어서, 예를 들어 `1.x`나 `^1.0`은 1.x 버전이면 어느 것이든 맞는다는 뜻이에요. `devDependencies`에 적은 패키지는 프로젝트 폴더에서 `npm install`을 할 때 함께 설치돼요. `scripts`에는 자주 쓰는 명령에 별명을 붙여 두고 `npm run 별명`으로 실행해요. 처음에는 AI가 패키지 설치를 권할 때 그 패키지가 `package.json`의 어느 목록에 추가되는지부터 확인해 보세요.

## 용어
- 의존성: 패키지 이름과 버전 범위를 짝지어 적은 목록이에요. 버전 대신 git URL이나 tarball URL을 적을 수도 있어요.
- 버전 범위: 받아들일 버전을 적은 문자열이에요. 공백으로 나눈 조건을 여러 개 쓸 수 있어요.
- 스크립트: `npm run`으로 부르는 명령 별명이에요.', '## 필드별 역할
- `name`·`version`: 배포하려면 둘 다 필요하다. `version`은 node-semver가 해석할 수 있어야 한다.
- `scripts`: 생명주기 이벤트나 이름에 명령을 연결한다.
- `dependencies`: 패키지 이름 → 버전 범위·tarball URL·git URL.
- `devDependencies`: 패키지 루트에서 `npm install`이나 `npm link`를 할 때 설치된다.
- `peerDependencies`: 호스트 패키지와의 호환성을 밝힌다. npm v7부터 기본으로 설치되고, v3~v6에서는 경고만 냈다.
- `optionalDependencies`: 설치나 빌드에 실패해도 npm이 계속 진행한다. `npm install --omit=optional`로 설치하면 이 의존성들을 빼고 설치한다.

## 범위 읽기
- 호스트 패키지가 semver를 지킨다면 메이저 버전 변경만 호환을 깨므로, 모든 1.x에서 동작하면 `^1.0`이나 `1.x`로 적는다.
- git URL 뒤에 `#semver:^5.0`처럼 붙이면 npm이 원격 저장소에서 그 범위에 맞는 태그·ref를 찾는다.
- `^`·`~`의 정확한 규칙은 문서가 semver 쪽으로 넘긴다. 업그레이드 범위가 헷갈리면 semver 규칙을 직접 확인한다.

## 주의
- AI가 패키지 설치를 권하면, 그 패키지가 `dependencies`와 `devDependencies` 중 어디에 들어가는 게 맞는지 한 번 따져 보는 편이 좋다.
- `type` 필드는 Node.js가 `.js` 파일을 어떻게 해석할지 정하고, npm 자체는 쓰지 않는다.', '## 설계 의도
`package.json`은 정확한 트리 대신 허용 범위를 적어 호환 업데이트를 자연스럽게 받게 한다. 정확한 버전 고정은 lock 파일이 따로 맡는다. 두 역할을 나눈 대가로, 범위만 보고는 실제로 무엇이 깔렸는지 알 수 없다.

## 선택지
- 의존성 출처는 레지스트리 범위만이 아니다. git URL(`#commit-ish`·`#semver:`), GitHub 축약(`user/repo`), tarball URL, 로컬 경로, `npm:` 별칭도 된다. 로컬 경로는 공개 레지스트리에 배포할 패키지에는 쓰지 않는다.
- 호스트 라이브러리와 맞물리는 플러그인이라면 `dependencies` 대신 `peerDependencies`로 호환 범위만 밝힌다. `peerDependenciesMeta`로 선택 사항 표시도 할 수 있다.
- `optionalDependencies`에 같은 이름이 있으면 `dependencies` 항목을 덮는다. 양쪽에 적는 것은 혼란만 만든다.

## 위험
- `engines`는 `engine-strict` 없이는 경고만 낸다. Node 버전을 강제한다고 믿으면 안 된다.
- `private` 없이 두면 실수로 `npm publish`가 될 수 있다. 앱 저장소는 `"private": true`로 막아 두는 편이 안전하다.',
 '{
  "name": "vibenote-frontend",
  "version": "0.1.0",
  "private": true,
  "type": "module",
  "scripts": {
    "dev": "vite",
    "build": "vite build",
    "preview": "vite preview",
    "test": "vitest run"
  },
  "dependencies": {
    "vue": "^3.5.0",
    "vue-router": "^4.4.0",
    "pinia": "~2.2.0"
  },
  "devDependencies": {
    "vite": "^6.0.0",
    "@vitejs/plugin-vue": "^5.2.0",
    "vitest": "2.1.x"
  },
  "engines": {
    "node": ">=20"
  }
}',
 'PUBLISHED', 'SEED', 'https://docs.npmjs.com/cli/v11/configuring-npm/package-json'),

-- data/seed/concepts/tooling/package-lock.md
('package-lock.json과 npm ci', 'tooling', 'JUNIOR',
 '`package-lock.json`은 실제로 설치된 의존성 트리를 정확한 버전까지 기록한 파일이다. 커밋해 두면 팀원·CI·배포 환경이 같은 트리를 설치하고, `npm ci`는 이 파일 그대로 깨끗하게 설치한다.',
 '`package-lock.json`은 "지금 이 정확한 버전들을 설치했어"라는 영수증이에요. 이걸 같이 올려 두면 팀원 컴퓨터와 서버에도 똑같은 버전이 깔려요.', '`package-lock.json`은 `packages` 항목마다 `version`·`resolved`·`integrity`를 기록해 같은 트리를 재현한다. npm v7부터는 lock 파일만으로 패키지 트리 전체를 파악할 수 있어 `package.json`을 덜 읽는다.', 'lock 파일은 생성된 트리를 그대로 기록해, 중간에 의존성이 업데이트되어도 이후 설치가 같은 트리를 만들게 한다. 대가는 lock 파일 diff를 리뷰하고 충돌을 다루는 관리 비용이다.',
 '## 핵심
- npm은 `node_modules` 트리나 `package.json`을 바꿀 때마다 `package-lock.json`을 자동으로 만들거나 고친다.
- `packages` 항목은 패키지 위치마다 `version`(설치된 버전), `resolved`(실제로 받아 온 곳), `integrity`(풀어 놓은 파일의 SRI 해시)를 담는다.
- 이 파일은 저장소에 커밋하도록 만들어졌다. diff로 의존성 트리 변화를 리뷰할 수 있다.
- `npm ci`는 lock 파일이 있어야 동작하고, lock 파일에 적힌 트리 그대로 설치한다.

## 주의
- 의존성을 바꿨다면 `package.json`과 lock 파일을 같은 커밋에 넣기를 권한다.
- 프로젝트 루트에 `npm-shrinkwrap.json`이 함께 있으면 그쪽이 우선하고 `package-lock.json`은 무시된다.',
 '`package.json`이 "밀가루 1kg 정도"라고 적은 장보기 목록이라면, `package-lock.json`은 실제로 산 물건의 영수증이에요. 어느 가게의 어떤 상품을 정확히 몇 g 샀는지까지 적혀 있죠. 영수증을 같이 넘겨주면 다른 사람도 똑같은 물건을 살 수 있어요. 그래서 이 파일은 꼭 Git에 함께 올려요. `npm ci`는 이 영수증대로 처음부터 다시 장을 보는 명령이라고 생각하면 돼요. 이 파일이 Git에 남아 있으면 `node_modules` 폴더를 올리지 않고도 예전 설치 상태로 돌아갈 수 있어요.

## 용어
- lock 파일: 실제 설치된 정확한 버전을 고정해 두는 파일이에요.
- `npm ci`: lock 파일 그대로 처음부터 깨끗하게 설치하는 명령이에요.
- `integrity`: 받은 파일이 바뀌지 않았는지 확인하는 해시 값이에요.', '## 언제 무엇이 바뀌나
- `npm install 패키지`·`npm uninstall` 등으로 트리나 `package.json`이 바뀌면 npm이 lock 파일도 함께 고친다.
- 줄바꿈과 들여쓰기는 `package.json`에서 추론해 두 파일을 맞춘다.
- 루트 프로젝트는 `packages`의 빈 문자열 키(`""`)로 기록된다. `dev`·`optional`·`devOptional` 표시는 그 패키지가 어느 의존성 트리에 속하는지 알려 준다.

## 숨은 lock 파일을 쓰는 순서
1. npm v7 이후는 `node_modules/.package-lock.json`(숨은 lock 파일)을 먼저 확인한다.
2. 그 파일이 가리키는 패키지 폴더가 모두 있고, 목록에 없는 폴더가 없고, 파일 수정 시각이 폴더들보다 늦지 않은지 본다.
3. 조건을 모두 만족하면 `node_modules` 전체를 읽는 대신 이 파일의 트리 정보를 쓴다.
4. 다른 도구가 트리를 바꾼 것이 감지되면 숨은 lock 파일을 무시한다.

이 순서는 `node_modules`를 반복해서 훑지 않으려는 것이라, 숨은 lock 파일은 가장 최근 트리 변경 때 만들어진 경우에만 믿는다.

## 주의
- npm v6 이하가 만든 lock 파일은 설치 중에 빠진 정보를 `node_modules`나 레지스트리에서 채워 자동으로 갱신된다.
- `npm ci`는 lock 파일대로만 설치하므로, 의존성을 바꾼 PR에는 `package.json`과 lock 파일을 같은 커밋에 넣기를 권한다.', '## 설계 의도
범위(`package.json`)와 결과(`package-lock.json`)를 나눠, 업데이트할 때는 범위 안에서 새 버전을 받고 평소에는 기록된 트리를 그대로 재현한다. 사람이 읽을 수 있는 형식이라 의존성 변화가 PR diff에 드러나는 것도 의도다.

## 다른 선택지
- `npm-shrinkwrap.json`: 형식은 같지만 배포 패키지에 함께 실을 수 있다. `package-lock.json`은 배포되지 않고 루트가 아닌 곳에서는 무시된다. 둘 다 있으면 shrinkwrap이 우선한다. 앱 저장소에는 보통 `package-lock.json`이면 된다.
- 숨은 lock 파일 `node_modules/.package-lock.json`(npm v7 이후)은 트리 정보 캐시다. `node_modules`를 손으로 고쳤다면 이 파일을 지워야 한다.

## 위험
- `lockfileVersion`은 npm 버전에 따라 다르다(v5·v6은 1, v7·v8은 2, v9 이후는 3). 팀원끼리 npm 메이저 버전이 다르면 lock 파일 형식이 오가며 큰 diff가 생길 수 있다.
- npm v7은 `packages` 절이 있으면 lockfileVersion 1용 `dependencies` 절을 무시하지만, v6과 오갈 수 있게 그 절도 계속 갱신한다.',
 '# 1) 의존성을 추가하면 package.json과 package-lock.json이 함께 바뀐다
npm install axios
npm install -D vitest
git add package.json package-lock.json
git commit -m "build(fe): axios, vitest 추가"

# 2) 팀원·CI·Docker 빌드에서는 lock 파일 그대로 깨끗하게 설치
npm ci

# 3) package.json만 고치고 lock 파일을 갱신하지 않았다면 npm ci가 실패한다
#    → npm install 로 lock 파일을 맞춘 뒤 두 파일을 같이 커밋한다
npm install
git status

# 4) 운영 이미지처럼 dev 의존성이 필요 없을 때
npm ci --omit=dev',
 'PUBLISHED', 'SEED', 'https://docs.npmjs.com/cli/v11/configuring-npm/package-lock-json'),

-- data/seed/concepts/tooling/vite-dev-proxy.md
('Vite 개발 서버 프록시 (server.proxy)', 'tooling', 'JUNIOR',
 '`server.proxy`는 Vite 개발 서버에 들어온 요청 가운데 경로가 정한 키(예: `/api`)로 시작하는 것을 다른 서버(`target`)로 넘기는 설정이다. 프론트엔드 코드는 `/api/...`처럼 상대 경로로 부르고, 개발 중 백엔드 주소는 설정 파일 한 곳에 둔다.',
 'Vite 프록시는 화면 쪽 개발 서버가 "이 요청은 백엔드 담당이에요" 하고 대신 전달해 주는 안내 데스크예요. 화면 코드는 `/api`로만 부르고, 실제 백엔드 주소는 설정 파일에만 적어요.', '`server.proxy`의 키가 요청 경로의 앞부분과 맞으면 `target`으로 넘긴다. `changeOrigin` 같은 http-proxy-3 옵션을 함께 주고, `rewrite`로 경로 앞부분을 떼며, `ws: true`로 웹소켓도 넘긴다.', '브라우저가 개발 서버 한 곳만 보게 해 프론트엔드 코드에서 백엔드 주소를 빼는 설계다. 대신 개발 서버에만 있는 장치라 배포 환경의 경로 연결은 따로 맞춰야 하고, 웹소켓 출처 검사는 대상 서버 몫으로 남는다.',
 '## 핵심
- `vite.config.js`의 `server.proxy`에 `{ 키: 옵션 }` 쌍을 적는다. 요청 경로가 키로 시작하면 그 규칙의 `target`으로 넘어간다.
- 값을 문자열로 쓰면 짧은 형식(`''/foo'': ''http://localhost:4567''`)이고, 객체로 쓰면 `target`·`changeOrigin`·`rewrite`·`ws` 같은 옵션을 함께 준다.
- 키가 `^`로 시작하면 정규식으로 해석한다.
- `rewrite: (path) => path.replace(/^\\/api/, '''')`처럼 넘기기 전에 경로를 바꿀 수 있다. 쓰지 않으면 경로가 그대로 넘어간다.
- 프록시 규칙에 맞은 요청은 Vite가 변환하지 않고 그대로 넘긴다.

## 주의
- `server.proxy`는 개발 서버 설정이다. `vite build` 결과물에는 프록시가 없으니, 배포 환경에서는 웹 서버나 리버스 프록시에 같은 경로 규칙을 따로 두기를 권한다.
- 웹소켓을 넘기려면 `ws: true`를 준다. Vite는 웹소켓 요청의 출처(Origin)를 확인하지 않고 넘기므로 확인은 대상 서버가 해야 한다.
- `rewriteWsOrigin`은 출처를 대상 출처로 바꿔 출처 검사를 우회하게 만들어 CSRF 공격에 열릴 수 있으니 조심해서 쓴다.',
 'Vite 프록시는 회사 안내 데스크와 비슷해요. 손님(브라우저)은 안내 데스크(Vite 개발 서버, 보통 `localhost:5173`)에만 말을 걸고, 안내 데스크가 "이건 백엔드 부서 일이네요" 하고 `localhost:8080`으로 대신 전달해 줘요. 그래서 화면 코드에는 `fetch(''/api/users'')`처럼 앞부분 경로만 쓰고, 백엔드 주소는 `vite.config.js` 한 곳에만 적어요. 개발 중 다른 출처 요청 때문에 생기는 문제는 `web/cors` 카드에서 따로 다뤄요.

## 용어
- Vite: Vue·React 프로젝트의 개발 서버를 띄우고 빌드해 주는 도구예요.
- localhost:5173: 내 컴퓨터(localhost)의 5173번 출입구(포트)예요. 백엔드는 보통 다른 번호(예: 8080)를 써요.
- fetch: 브라우저에서 주소로 요청을 보내는 JavaScript 함수예요.
- 프록시: 요청을 받아 다른 서버에 대신 전달해 주는 중간 서버예요.
- 개발 서버: `npm run dev`로 띄우는, 코드를 고치면 바로 화면에 반영해 주는 서버예요.
- target: 요청을 넘겨받을 실제 서버 주소예요.
- 경로(path): 주소에서 `/api/users`처럼 도메인 뒤에 오는 부분이에요.

## 언제 보나요
AI가 만든 Vue·React 프로젝트의 `vite.config.js`에 `server: { proxy: { ''/api/'': ... } }`가 있으면 이 기능이에요. `npm run dev`로 실행할 때만 동작한다는 점을 기억해 두세요.', '## 순서
1. 브라우저가 `http://localhost:5173/api/users`로 요청한다.
2. Vite 개발 서버가 경로 `/api/users`를 `server.proxy`의 키와 비교한다. `/api/`로 시작하므로 그 규칙을 고른다.
3. `rewrite`가 있으면 경로를 바꾼다. 없으면 `/api/users` 그대로다.
4. `target`(예: `http://localhost:8080`)으로 요청을 넘기고, 받은 응답을 브라우저에 돌려준다. 이 요청은 Vite가 변환하지 않는다.

## 왜 이 순서인가
경로 앞부분으로 규칙을 고르므로 화면 코드는 상대 경로만 알면 되고, 백엔드가 `/api`로 시작하는 경로를 그대로 쓰면 `rewrite` 없이 넘길 수 있다. 백엔드 경로에 `/api`가 없다면 `rewrite`로 떼어 낸다. 예제의 `/legacy` 규칙이 그 경우다.

## 주의
- `changeOrigin`은 Vite가 확장한 http-proxy-3의 옵션으로, Vite 문서 예제는 객체 형식 규칙에 함께 쓴다.
- 키는 앞부분 일치라서 `''/api''`는 `/apis/...` 경로도 잡는다. 겹치지 않게 `''/api/''`처럼 끝에 슬래시를 붙이거나 `^`로 시작하는 정규식 키를 쓴다.
- 설정한 `server.port`가 이미 쓰이고 있으면 Vite가 다음 빈 포트로 옮겨 가므로, 접속 주소가 바뀌었는지 터미널 출력을 확인한다.', '## 설계 의도
대가는 이 연결이 개발 서버에만 있다는 점이다. 배포 환경에서는 같은 경로 규칙을 다른 곳에서 다시 만들어야 하고, 두 규칙이 어긋나면 개발에서만 되는 코드가 생긴다.

## 다른 선택지
- 규칙이 커지면 `configure: (proxy, options) => { ... }`로 http-proxy-3 인스턴스에 직접 접근할 수 있다.
- 프록시로 부족하고 개발 서버 자체에 미들웨어를 붙여야 하면 플러그인을 만들어 `configureServer`를 쓴다.
- 프록시 대신 `server.cors`로 개발 서버의 CORS를 열 수도 있지만, `true`로 두면 어떤 웹사이트든 개발 서버에 요청해 소스 코드를 받아 갈 수 있다. 문서는 허용 출처를 명시한 목록을 권한다.

## 위험
- `server.allowedHosts`를 `true`로 두면 DNS 리바인딩으로 다른 사이트가 개발 서버의 소스를 내려받을 수 있다. 명시적인 호스트 목록을 쓰기를 권한다.',
 '// vite.config.js
import { defineConfig } from ''vite''
import vue from ''@vitejs/plugin-vue''

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      // 짧은 형식: /health → http://localhost:8080/health
      ''/health'': ''http://localhost:8080'',

      // /api/users → http://localhost:8080/api/users (경로 그대로)
      ''/api/'': {
        target: ''http://localhost:8080'',
        changeOrigin: true,
      },

      // /legacy/items → http://localhost:9000/items (앞부분을 떼고 넘긴다)
      ''/legacy'': {
        target: ''http://localhost:9000'',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\\/legacy/, ''''),
      },

      // 웹소켓: ws://localhost:5173/ws → ws://localhost:8080/ws
      ''/ws'': {
        target: ''ws://localhost:8080'',
        ws: true,
      },
    },
  },
})

// src/api/users.js
// 백엔드 주소 없이 상대 경로로 부른다. 개발 중에는 Vite가 8080으로 넘긴다
export async function fetchUsers() {
  const res = await fetch(''/api/users'')
  if (!res.ok) throw new Error(`HTTP ${res.status}`)
  return res.json()
}',
 'PUBLISHED', 'SEED', 'https://vite.dev/config/server-options'),

-- data/seed/concepts/tooling/vite-env-mode.md
('Vite 환경 변수와 모드 (import.meta.env)', 'tooling', 'JUNIOR',
 'Vite는 `.env` 파일의 값 가운데 `VITE_`로 시작하는 것만 `import.meta.env`로 클라이언트 코드에 넘긴다. 모드(`development`·`production` 등)에 따라 `.env.[mode]` 파일을 골라 읽어 환경별 설정을 나눈다.',
 'Vite 환경 변수는 "개발할 때는 이 주소, 배포할 때는 저 주소"처럼 상황마다 다른 값을 파일로 나눠 두는 방법이에요. 이름이 `VITE_`로 시작하는 값만 화면 코드에서 꺼내 쓸 수 있어요.', 'Vite는 `.env`·`.env.local`·`.env.[mode]`·`.env.[mode].local`을 읽고 `VITE_` 접두사 변수만 `import.meta.env`에 문자열로 넣는다. 모드는 dev가 `development`, build가 `production`이고 `--mode`로 바꾼다.', '접두사 화이트리스트로 서버 전용 값이 번들에 새는 것을 기본으로 막고, 빌드 때 정적으로 치환해 tree-shaking을 얻는다. 대신 런타임에 값을 바꿀 수 없고, 노출된 `VITE_` 값은 비밀이 될 수 없다.',
 '## 핵심
- 기본 상수: `import.meta.env.MODE`(현재 모드), `BASE_URL`, `PROD`, `DEV`, `SSR`.
- `VITE_` 접두사가 붙은 변수만 클라이언트에 노출된다. `DB_PASSWORD` 같은 변수는 클라이언트에서 `undefined`다.
- 값은 모두 **문자열**이다. 숫자·불리언은 직접 변환한다.
- `vite`(dev)는 `development` 모드, `vite build`는 `production` 모드가 기본이고 `--mode`로 바꾼다.

## 주의
- **`VITE_` 변수는 빌드 때 클라이언트 번들에 들어간다.** API 키 같은 비밀값을 `VITE_`로 두면 브라우저에서 누구나 볼 수 있다. 비밀값은 백엔드에 둔다.
- `.env.local`·`.env.[mode].local`처럼 `*.local` 파일은 로컬 전용이므로 git에서 제외한다.
- `.env`를 바꾸면 개발 서버를 다시 시작해야 반영된다.',
 'Vite 환경 변수는 옷장 서랍과 비슷해요. "개발용" 서랍에는 내 컴퓨터의 백엔드 주소를, "배포용" 서랍에는 실제 서버 주소를 넣어 두면, Vite가 지금 상황에 맞는 서랍을 열어 줘요. 서랍은 `.env.development`, `.env.production` 같은 파일이에요. 코드에서는 `import.meta.env.VITE_API_BASE_URL`처럼 꺼내 써요. 다만 이름이 `VITE_`로 시작하는 값만 화면 코드로 넘어와요. 그리고 이 값은 브라우저에 그대로 실리기 때문에 비밀번호나 API 키를 넣으면 안 돼요. 프론트엔드가 백엔드 주소를 알아야 할 때 처음 보게 돼요.

## 용어
- 환경 변수: 코드 밖에서 넣어 주는 설정 값이에요.
- 모드: 지금이 개발(`development`)인지 배포(`production`)인지 같은 상황 이름이에요.
- 번들: 브라우저로 보내기 위해 하나로 묶은 결과 파일이에요.', '## 파일을 읽는 순서
- `.env`와 `.env.local`은 항상 읽고, `.env.[mode]`와 `.env.[mode].local`은 그 모드일 때만 읽는다.
- 같은 이름이면 모드 전용 파일이 공통 파일을 덮는다. 공통 파일에만 있는 변수는 그대로 쓸 수 있다.
- Vite를 실행할 때 이미 설정된 환경 변수가 가장 우선이고 `.env` 파일이 덮어쓰지 않는다.

## 왜 이 순서인가
공통 값은 `.env`에, 환경별 차이는 `.env.[mode]`에, 내 PC에서만 쓸 값은 `.local`에 두면 겹치는 부분만 덮어쓰는 구조가 된다. CI나 배포 환경에서 실제 환경 변수로 넣은 값이 가장 강한 것도 같은 이유다.

## 모드와 NODE_ENV
- 둘은 다른 개념이다. `vite build --mode staging`은 `.env.staging`을 읽지만 `NODE_ENV`는 `production`으로 남는다.
- 반대로 `NODE_ENV=development vite build`는 `NODE_ENV`만 바꾸고 모드는 `production`이다.

## 주의
- `import.meta.env.VITE_TIMEOUT === 3000`은 항상 거짓이다. 값이 문자열이므로 `Number()`로 바꾼다.
- TypeScript에서 자동 완성이 필요하면 `src/vite-env.d.ts`에서 `ImportMetaEnv`를 확장한다. 그 파일에 `import` 문이 있으면 확장이 동작하지 않는다.', '## 설계 의도
`VITE_` 접두사는 노출할 변수를 명시적으로 고르게 하는 장치다. 같은 `.env`에 서버 전용 값이 섞여 있어도 접두사가 없으면 클라이언트에 실리지 않는다. 값은 빌드 때 정적으로 치환되므로 `if (import.meta.env.DEV)` 같은 분기가 운영 번들에서 제거된다. 대가는 빌드 결과에 값이 박힌다는 점이다. 배포 후 값을 바꾸려면 다시 빌드해야 하고, 노출된 값은 비밀로 취급할 수 없다.

## 다른 선택지
- `envPrefix`로 접두사를 바꿀 수 있다. 접두사를 넓히면 그만큼 새어 나갈 범위도 넓어진다.
- HTML에서는 `%VITE_APP_TITLE%` 형식으로 값을 넣을 수 있다. 없는 이름은 JS와 달리 `undefined`가 아니라 그대로 남는다.

## 위험
- 비밀값은 백엔드나 서버리스 함수에 두라는 것이 문서의 권고다. 프론트엔드에서 외부 API를 직접 부르려고 키를 `VITE_`로 두는 AI 코드는 키를 공개하는 것과 같다.
- 변수 확장(dotenv-expand)에서 뒤에 정의된 변수를 먼저 참조하는 방식은 Vite에서는 되지만 셸이나 docker compose에서는 안 된다. 문서도 이 패턴을 피하라고 한다.',
 '# .env  (모든 모드 공통, 커밋해도 되는 값만)
VITE_APP_TITLE=VibeNote

# .env.development  (npm run dev)
VITE_API_BASE_URL=http://localhost:8080
VITE_TIMEOUT_MS=5000

# .env.production  (npm run build)
VITE_API_BASE_URL=https://api.example.com
VITE_TIMEOUT_MS=10000

# 이렇게 쓰면 안 된다: 번들에 그대로 실려 브라우저에서 보인다
# VITE_OPENAI_API_KEY=sk-...

// src/api/config.js
const env = import.meta.env;

export const apiConfig = {
  baseUrl: env.VITE_API_BASE_URL,
  // 값은 항상 문자열이므로 숫자로 바꾼다
  timeoutMs: Number(env.VITE_TIMEOUT_MS ?? ''5000''),
  title: env.VITE_APP_TITLE,
};

if (env.DEV) {
  // 빌드(production) 결과에서는 이 분기가 제거된다
  console.log(''mode:'', env.MODE, ''api:'', apiConfig.baseUrl);
}

// VITE_ 접두사가 없는 변수는 클라이언트에서 undefined다
// console.log(env.DB_PASSWORD); // undefined',
 'PUBLISHED', 'SEED', 'https://vite.dev/guide/env-and-mode'),

-- ───────────── typescript ─────────────

-- data/seed/concepts/typescript/declaration-files.md
('선언 파일 (.d.ts)', 'typescript', 'JUNIOR',
 '선언 파일(`.d.ts`)은 이미 있는 JavaScript 라이브러리의 변수·함수·클래스 모양을 `declare`로 적어 TypeScript가 타입을 알게 하는 파일이다. 구현 없이 타입 정보만 담는다.',
 '선언 파일은 타입 정보가 없는 JavaScript 도구에 붙이는 "사용 설명서"예요. 진짜 코드는 없고 "이런 이름의 함수가 있고, 글자를 받아요" 같은 설명만 적어요.', '`.d.ts`에 `declare var`·`declare function`·`declare class`·`declare namespace`로 이미 있는 값의 모양을 적고, `interface`·`type`으로 옵션 객체 타입을 정의한다. 본문 없는 시그니처를 여러 개 적어 오버로드를 표현한다.', '선언 파일은 구현과 타입을 떼어 기존 JavaScript를 그대로 두고 타입만 덧입히는 방식이다. 대신 선언이 실제 동작과 맞는지는 컴파일러가 확인하지 못해, 정확성은 작성자가 책임진다.',
 '## 핵심
- 전역 변수는 `declare var`로 적는다. 읽기 전용이면 `declare const`, 블록 범위면 `declare let`을 쓴다.
- 전역 함수는 `declare function greet(greeting: string): void;`처럼 본문 없이 시그니처만 적는다. 같은 이름으로 여러 번 적으면 오버로드가 된다.
- `myLib.makeGreeting()`처럼 점으로 접근하는 값·타입은 `declare namespace myLib { ... }`로 묶는다. 타입만 정리할 때도 namespace를 쓰고, `GreetingLib.Options`처럼 중첩할 수 있다.
- 클래스나 클래스 비슷한 객체는 `declare class`로 생성자·속성·메서드를 적는다.
- 여러 곳에서 쓰는 객체 모양은 `interface`로, 여러 타입을 합친 짧은 이름은 `type` 별칭으로 적는다.

## 주의
- 선언은 "이런 값이 있다"는 약속일 뿐 값을 만들지 않는다. 선언과 실제 라이브러리가 어긋나면 타입 검사는 통과해도 실행 중에 오류가 난다.
- 선택 속성은 `duration?: number`처럼 `?`를 붙인다. 필수 속성에 `?`를 붙이면 빠뜨린 호출을 잡지 못한다.
- import로 쓰는 라이브러리의 선언 파일 구조는 같은 문서 묶음의 Library Structures 가이드를 참고하기를 권한다.',
 '선언 파일은 외국 가전제품에 붙이는 한국어 설명서 스티커와 비슷해요. 기계(JavaScript 라이브러리)는 그대로 두고, "이 버튼은 전원, 이 버튼은 온도"라는 설명만 덧붙이는 거죠. `declare function greet(greeting: string): void;`라고 적으면 TypeScript는 "`greet`라는 함수가 있고, 글자 하나를 받는구나" 하고 알게 돼요. 진짜 코드는 라이브러리에 있고, 선언 파일에는 설명만 있어요. 그래서 설명이 틀리면 TypeScript는 속아 넘어가니 정확히 적어야 해요.

## 용어
- 라이브러리: 남이 만들어 둔, 가져다 쓰는 코드 묶음이에요.
- 타입: 값이 글자인지 숫자인지 같은 종류예요.
- 선언 파일: 이름이 `.d.ts`로 끝나고 타입 정보만 담은 파일이에요.
- declare: "이 값은 다른 곳에 이미 있어요"라고 TypeScript에 알리는 키워드예요.
- 전역 변수: 어디서든 이름만으로 쓸 수 있는 변수예요.
- namespace: `myLib.makeGreeting`처럼 점으로 접근하는 이름들을 묶는 상자예요.
- 시그니처: 함수 본문 없이 매개변수와 반환 타입만 적은 줄이에요.

## 언제 보나요
AI가 만든 프로젝트에서 `src/env.d.ts`나 `types/*.d.ts` 파일을 보거나, 타입 없는 스크립트를 쓸 때 "선언을 찾을 수 없다"는 오류를 고치는 코드에서 보게 돼요.', '## 핵심
- 객체와 속성: 문서의 `myLib`처럼 전역 객체에 함수와 속성이 있으면 `declare namespace myLib { function makeGreeting(s: string): string; let numberOfGreetings: number; }`로 적는다.
- 오버로드: `getWidget(43)`은 `Widget`, `getWidget("all of them")`은 `Widget[]`를 돌려주면 `declare function getWidget`을 두 줄 적는다.
- 옵션 객체: `greet({ greeting, duration })`의 인자는 `interface GreetingSettings { greeting: string; duration?: number; color?: string }`로 적는다.
- 여러 형태 허용: 문자열·문자열을 돌려주는 함수·`Greeter` 인스턴스를 모두 받으면 `type GreetingLike = string | (() => string) | Greeter`로 묶는다.

## 작성 순서
1. 라이브러리 문서와 사용 예를 보고 어떤 이름이 전역에 있는지, 어떻게 부르는지 정리한다.
2. 값의 종류에 맞는 선언을 고른다: 변수는 `declare var/const/let`, 함수는 `declare function`, 점 접근 묶음은 `declare namespace`, `new`로 만드는 것은 `declare class`.
3. 인자·옵션 객체의 모양을 `interface`·`type`으로 빼고, 관련 타입은 namespace 안에 모은다.

## 왜 이 순서인가
선언은 실제 사용 코드를 설명해야 하므로, 사용 예에서 출발해야 "이렇게 부르면 이 타입이 나온다"를 빠짐없이 옮길 수 있다.', '## 설계 의도
선언 파일은 구현과 타입 정보를 분리해, 이미 배포된 JavaScript를 고치지 않고 TypeScript 사용자에게 타입을 제공한다. 같은 이름의 `declare function`을 여러 줄 적는 것만으로 오버로드를 표현하고, namespace로 점 접근 구조를 그대로 옮기게 한 것도 기존 라이브러리의 모양을 바꾸지 않기 위해서다.

## 다른 선택지
- 객체 모양은 `interface`로, 여러 타입의 조합은 `type` 별칭으로 적는다. 확장 가능한 설정 객체에는 interface가, 유니언에는 별칭이 맞는다.
- 관련 타입이 많으면 `declare namespace GreetingLib`로 묶어 전역 이름 충돌을 줄이고, `GreetingLib.Options.Log`처럼 중첩해 정리할 수 있다.
- 값이 바뀌지 않는 전역이면 `declare var` 대신 `declare const`로 적어 재대입을 막는다.

## 위험
- 선언 파일이 실제 라이브러리 버전과 맞는지는 컴파일러가 알려 주지 못하니 라이브러리를 올릴 때 확인하는 편이 좋다.',
 '// Adapted from https://www.typescriptlang.org/docs/handbook/declaration-files/by-example.html (CC BY 4.0)
// 보통은 types/greeter-lib.d.ts 같은 파일에 선언만 따로 둔다

/** 현재 위젯 개수 (전역 변수) */
declare var foo: number;

// 전역 함수
declare function greet(greeting: string): void;

// 점으로 접근하는 객체: namespace
declare namespace myLib {
  function makeGreeting(s: string): string;
  let numberOfGreetings: number;
}

// 오버로드: 숫자면 하나, 문자열이면 배열
interface Widget {
  id: number;
}
declare function getWidget(n: number): Widget;
declare function getWidget(s: string): Widget[];

// 옵션 객체: interface와 선택 속성
interface GreetingSettings {
  greeting: string;
  duration?: number;
  color?: string;
}
declare function greet(setting: GreetingSettings): void;

// 클래스
declare class Greeter {
  constructor(greeting: string);
  greeting: string;
  showGreeting(): void;
}
// 여러 형태를 받는 인자: type 별칭
type GreetingLike = string | (() => string) | Greeter;
declare function greet(g: GreetingLike): void;

// 타입 정리용 중첩 namespace
declare namespace GreetingLib.Options {
  interface Log {
    verbose?: boolean;
  }
}

// --- 선언을 쓰는 코드. 이 예제는 한 파일이라 export를 두면 파일 전체가 모듈이 되어 위 declare가 전역이 아니게 된다 ---
function useLibrary(options: GreetingLib.Options.Log) {
  console.log("Half the number of widgets is " + foo / 2);
  greet("hello, world");
  const result = myLib.makeGreeting("hello");
  const one: Widget = getWidget(43);
  const all: Widget[] = getWidget("all of them");
  greet({ greeting: "hello world", duration: 4000 });
  greet(() => "hi");
  const g = new Greeter("hello");
  g.showGreeting();
  return { result, one, all, verbose: options.verbose };
}',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/declaration-files/by-example.html'),

-- data/seed/concepts/typescript/enum-literal-union.md
('enum과 리터럴 유니언', 'typescript', 'JUNIOR',
 'enum은 이름 붙은 상수 묶음을 정의하는 TypeScript 기능으로, 숫자 enum·문자열 enum·`const enum`이 있다. 같은 일을 `as const` 객체와 리터럴 유니언(`"DRAFT" | "PUBLISHED"`)으로도 할 수 있어 둘 중 고르는 기준을 알아 둔다.',
 'enum은 "초안, 공개됨"처럼 정해진 몇 가지 값에 이름을 붙여 묶어 둔 목록이에요. `"DRAFT" | "PUBLISHED"`처럼 글자 값을 나열한 타입으로도 같은 일을 할 수 있어요.', '`enum Status { Draft = "DRAFT" }`는 런타임 객체를 만들고, `type Status = "DRAFT" | "PUBLISHED"`는 타입만 만든다. `const enum`은 사용처에 값을 넣고 객체를 남기지 않으며, `as const` 객체 + `keyof typeof`로 enum을 대신할 수 있다.', 'enum은 이름 공간과 런타임 객체를 함께 주지만 JavaScript에 없는 문법이다. `as const` 객체와 리터럴 유니언은 표준 JavaScript에 맞춰지는 대신, 이름 붙은 멤버 타입 같은 enum 전용 동작을 잃는다.',
 '## 핵심
- 숫자 enum은 초기값이 없으면 첫 멤버가 `0`이고, 뒤 멤버는 앞 값에 1씩 더한다. `Up = 1`로 시작하면 `Down`은 `2`다.
- 문자열 enum은 멤버마다 문자열 리터럴(또는 다른 문자열 enum 멤버)로 초기화해야 하고 자동 증가가 없다. 대신 런타임 값이 읽기 쉽다.
- enum은 런타임에 실제 객체로 남는다. 숫자 enum에는 값 → 이름 역방향 매핑(`Direction[1] === "Up"`)이 생기지만 문자열 enum에는 생기지 않는다.
- `const enum`은 컴파일 때 완전히 지워지고 사용하는 자리에 값이 그대로 들어간다. 그래서 계산된 멤버를 가질 수 없다.
- 문서는 `as const` 객체로 충분하면 enum이 필요 없을 수 있다고 말한다. 이 방식은 코드를 JavaScript 표준에 맞춰 둔다는 장점이 있다.

## 주의
- enum 키 목록 타입이 필요하면 `keyof Direction` 대신 `keyof typeof Direction`을 쓴다.
- 숫자 enum의 런타임 값은 `2`처럼 그 자체로 뜻이 잘 드러나지 않는다. 로그·API 응답에 실릴 값이면 문자열 enum이나 문자열 리터럴 유니언을 쓰는 편이 좋다.
- 선언 파일(`.d.ts`)에 있는 ambient `const enum`을 배포하면 받는 쪽이 `isolatedModules`와 함께 쓸 수 없다.',
 'enum은 자판기 버튼과 비슷해요. 자판기에는 "콜라, 사이다, 물"처럼 정해진 버튼만 있고, 없는 음료는 누를 수 없죠. `enum Status { Draft, Published }`라고 쓰면 상태 값이 그 몇 가지로 정해지고, `Status.Draft`처럼 이름으로 골라 써요. 오타가 나면 TypeScript가 바로 알려 줘요. 요즘은 `type Status = "DRAFT" | "PUBLISHED"`처럼 글자 값을 나열한 타입으로도 같은 효과를 내요. 이건 타입 검사에만 쓰이고 실행되는 코드에는 아무것도 남지 않아요.

## 용어
- enum(열거형): 이름 붙은 상수 값을 묶어 둔 목록이에요.
- 멤버: enum 안의 값 하나(`Draft`, `Published`)예요.
- 리터럴 타입: `"DRAFT"`처럼 딱 그 값 하나만 허용하는 타입이에요.
- 유니언: `|`로 여러 타입 중 하나를 허용하는 타입이에요.
- 런타임: 코드가 실제로 실행되는 때예요. 타입은 이때 사라져요.

## 언제 보나요
AI가 만든 코드에서 주문 상태·권한·방향처럼 값이 몇 가지로 정해진 데이터를 다룰 때 `enum`이나 `"A" | "B"` 타입을 보게 돼요.', '## 핵심
- 숫자 enum: `enum Direction { Up = 1, Down, Left, Right }`이면 `Down`은 `2`, `Right`는 `4`다. 초기값 없는 멤버는 맨 앞이거나, 숫자 상수로 초기화된 멤버 뒤에 와야 한다.
- 문자열 enum: `enum Status { Draft = "DRAFT", Published = "PUBLISHED" }`. 역방향 매핑이 없다.
- 리터럴 유니언: `type CardStatus = "DRAFT" | "PUBLISHED"`. 타입만 있고 런타임 객체가 없다.
- `as const` 객체: `const ODirection = { Up: 0, Down: 1 } as const`와 `typeof ODirection[keyof typeof ODirection]`로 값 유니언 타입을 얻는다.

## 컴파일 결과를 보는 순서
1. 일반 enum은 이름 → 값, (숫자면) 값 → 이름을 모두 담은 객체로 컴파일된다. 다른 멤버 참조는 속성 접근으로 남고 인라인되지 않는다.
2. `const enum`은 객체가 사라지고 `Direction.Up`이 쓰인 자리에 값 `0`이 직접 들어간다. 그래서 상수 멤버만 허용한다.
3. 리터럴 유니언과 `as const`의 타입 부분은 컴파일 뒤 남지 않는다. `as const` 객체 자체는 일반 객체로 남는다.

## 고르는 기준
런타임에 값 목록을 돌거나 이름으로 접근해야 하면 enum이나 `as const` 객체를, 타입 검사만 필요하면 리터럴 유니언을 고르는 편이 좋다.

## 주의
- `keyof Status`는 enum 키 유니언이 아니다. `keyof typeof Status`로 `"Draft" | "Published"`를 얻는다.', '## 설계 의도
enum은 값 공간과 타입 공간에 동시에 이름을 만든다. 멤버가 모두 리터럴이면 각 멤버가 타입이 되고 enum 타입은 멤버의 유니언이 되어, 서로 다른 멤버 비교 같은 버그를 컴파일러가 잡는다. 대가는 JavaScript에 없는 문법이라는 점이다. 문서는 `as const` 객체가 코드를 JavaScript 현재 상태에 맞춰 두고, 나중에 JavaScript에 enum이 생기면 그 문법으로 옮길 수 있다는 점을 가장 큰 장점으로 든다.

## 다른 선택지
- `const enum`은 생성 코드와 간접 참조 비용을 없애지만, 선언 파일의 ambient const enum을 프로젝트 사이에 공유하면 문제가 생긴다.
- 문서가 제시하는 대응은 두 가지다. linter로 `const enum`을 아예 금지하거나, `preserveConstEnums`로 일반 enum과 같은 JavaScript를 내보내 ambient const enum을 배포하지 않는 것이다.

## 위험
- ambient const enum을 배포하면 받는 쪽은 `isolatedModules`와 그 enum 값을 함께 쓸 수 없다.
- ambient const enum은 런타임 `.js` 파일이 있다는 보장이 없어, 값으로 쓴 import가 남으면 런타임에 해석되지 않는 import 오류가 날 수 있다.',
 '// Adapted from https://www.typescriptlang.org/docs/handbook/enums.html (CC BY 4.0)

// 숫자 enum: Up = 1부터 1씩 증가 (Down 2, Left 3, Right 4)
enum Direction {
  Up = 1,
  Down,
  Left,
  Right,
}
const nameOfUp = Direction[Direction.Up]; // 역방향 매핑: "Up"

// 문자열 enum: 런타임 값이 읽기 쉽다. 역방향 매핑은 없다
enum Status {
  Draft = "DRAFT",
  Published = "PUBLISHED",
}
type StatusKey = keyof typeof Status; // "Draft" | "Published"

// const enum: 사용처에 값이 들어가고 객체는 남지 않는다
const enum Level {
  Low,
  High,
}
const level = Level.High; // 컴파일 결과: const level = 1

// as const 객체 + 값 유니언 타입 (enum 대신)
const ODirection = {
  Up: 0,
  Down: 1,
  Left: 2,
  Right: 3,
} as const;
type DirectionValue = (typeof ODirection)[keyof typeof ODirection]; // 0 | 1 | 2 | 3

function walk(dir: DirectionValue) {
  return dir === ODirection.Up ? "위로" : "다른 방향";
}

// 리터럴 유니언: 타입만 있고 런타임 객체가 없다
type CardStatus = "DRAFT" | "PUBLISHED";

function publish(status: CardStatus): CardStatus {
  return status === "DRAFT" ? "PUBLISHED" : status;
}
// publish("draft"); // 이렇게 쓰면 오류: "draft"는 CardStatus가 아니다

const key: StatusKey = "Draft";
console.log(nameOfUp, Status[key], level, walk(ODirection.Down), publish("DRAFT"));',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/enums.html'),

-- data/seed/concepts/typescript/everyday-types.md
('기본 타입과 타입 추론', 'typescript', 'BEGINNER',
 'TypeScript의 기본 타입(`string`·`number`·`boolean`·배열)과 유니언을 쓰는 법, 그리고 표기하지 않아도 초깃값과 호출 위치에서 타입을 알아내는 타입 추론을 다룬다.',
 '타입은 변수에 붙이는 "여기엔 글자만", "여기엔 숫자만" 같은 이름표예요. 이름표를 직접 안 붙여도 처음 넣은 값을 보고 TypeScript가 알아서 붙여 줘요.', '`let age: number`처럼 이름 뒤에 타입을 적고, 초깃값·콜백 호출 위치에서 타입을 추론한다. `number[]`·`string | number`·리터럴 유니언으로 값의 범위를 정한다.', '표기는 함수 매개변수 같은 경계에 두고 나머지는 추론에 맡겨 표기량을 줄인다. 대신 추론이 실패한 자리는 조용히 `any`가 되어 검사에서 빠지는 대가가 있다.',
 '## 핵심
- 원시 타입은 소문자 `string`·`number`·`boolean`을 쓴다. `number` 하나가 모든 숫자를 덮고 `int`·`float`은 없다.
- 배열은 `number[]`와 `Array<number>` 두 표기가 같다. `[number]`는 배열이 아니라 튜플이다.
- 타입 표기는 이름 뒤에 `: 타입`으로 붙인다. 초깃값이 있으면 `let msg = "hi"`처럼 표기 없이도 `string`으로 추론된다.
- 함수는 매개변수마다 타입을 적고, 반환 타입은 보통 추론된다. `names.forEach(s => ...)`처럼 호출 위치에서 매개변수 타입이 정해지기도 한다 (문맥적 타입).
- 유니언 `number | string`은 둘 중 하나를 받고, `"left" | "right"` 같은 리터럴 유니언은 정해진 값만 받는다.

## 주의
- 대문자 `String`·`Number`·`Boolean`은 거의 쓰지 않는 내장 타입을 가리킨다. AI 코드에서 보이면 소문자로 바꾼다.
- 유니언 값에는 모든 멤버에 유효한 연산만 쓸 수 있다. `string | number`에 `toUpperCase()`를 바로 부르면 오류다.
- 추론할 타입이 없는 자리는 `any`가 되어 타입 검사가 꺼진다. `noImplicitAny`가 이를 오류로 알린다.',
 '타입은 서랍에 붙인 이름표 같아요. ''양말'' 서랍에 컵을 넣으려 하면 바로 알아차리듯이, TypeScript는 글자만 넣기로 한 변수에 숫자를 넣으려 하면 코드를 실행하기 전에 알려 줘요. 이름표를 일일이 붙이지 않아도 처음 넣은 값을 보고 TypeScript가 알아서 붙여 주는데, 이것을 타입 추론이라고 해요.

## 용어
- 타입: 값의 종류예요. 글자는 `string`, 숫자는 `number`, 참·거짓은 `boolean`이에요.
- 타입 표기: `let age: number`처럼 이름 뒤에 콜론과 타입을 적는 거예요.
- 타입 추론: `let age = 20`처럼 표기가 없어도 값에서 `number`를 알아내는 거예요.
- 배열 타입: `string[]`는 글자들이 담긴 배열이에요.
- 유니언: `number | string`은 ''숫자 또는 글자''라는 뜻이에요.

## 언제 보나요
AI가 만든 `.ts` 파일에서 `function find(id: number)`처럼 매개변수 뒤에 붙은 `: number`를 가장 먼저 보게 돼요. 정수와 실수를 나누는 타입은 따로 없고 `number` 하나로 써요.', '## 핵심
- 원시 타입은 소문자 `string`·`number`·`boolean`이다. 대문자 `String`·`Number`는 거의 쓰지 않는 내장 타입이다.
- 배열은 `number[]`와 `Array<number>`가 같은 타입이다.
- `const`로 선언한 문자열은 리터럴 타입(`"Hello"`)이 되고, `let` 문자열은 `string`이 된다.

## 순서
1. 변수는 선언할 때 초깃값에서 타입이 정해진다 (`let msg = "hi"` → `string`).
2. 함수를 호출하면 매개변수 표기로 인자를 검사한다. `greet(name: string)`에 `greet(42)`는 오류이고, 표기가 없어도 인자 개수는 검사한다.
3. 반환 타입은 `return` 문에서 추론되고, 값을 돌려주는 `async` 함수는 `Promise<number>`처럼 된다.
4. 콜백은 호출하는 쪽이 매개변수 타입을 정해 준다. `names.forEach(s => ...)`에서 `s`는 `string`이다.

타입이 선언 지점에서 먼저 정해지므로, 그 뒤의 사용을 모두 그 타입에 맞춰 검사할 수 있다.

## 주의
- `string | number` 값에 `id.toUpperCase()`는 오류다. `typeof id === "string"`으로 좁힌 뒤 쓴다. `number[] | string`의 `slice`처럼 모든 멤버에 있는 메서드는 좁히지 않아도 된다.
- 객체 타입에서 타입을 적지 않은 속성은 `any`가 된다.', '## 설계 의도
표기는 이름 뒤에 붙이고, 초깃값이나 호출 위치로 알 수 있는 타입은 추론에 맡긴다. 그래서 생각보다 적은 표기로 검사가 동작한다. 반환 타입은 대개 추론되지만, 문서 역할을 하거나 실수로 반환 타입이 바뀌는 것을 막으려고 명시하기도 한다.

## 다른 선택지
고정된 값 집합은 리터럴 유니언(`"left" | "right" | "center"`)으로 표현할 수 있다. enum도 있지만 타입만이 아니라 언어와 런타임에 값을 더하는 기능이라, 문서는 존재를 알되 조심해서 쓰라고 한다.

## 위험
추론할 타입이 없는 자리는 `any`로 떨어져 검사가 꺼진다. 또 객체 속성은 넓혀서 추론된다. `const req = { method: "GET" }`의 `req.method`는 `"GET"`이 아니라 `string`이라서, `"GET" | "POST"`를 받는 함수에 넘기면 오류가 난다. `const`로 선언했다고 속성까지 리터럴 타입이 되지는 않는다는 점을 기억한다.',
 '// 초깃값에서 추론: userName은 string, count는 number
let userName = "Alice";
let count = 0;

// 배열 두 가지 표기는 같은 타입
const scores: number[] = [90, 85];
const tags: Array<string> = ["ts", "js"];

// 매개변수는 표기, 반환 타입은 명시 (생략해도 string으로 추론된다)
function greet(person: string, times: number): string {
  return `${person}님 안녕하세요 `.repeat(times);
}
// greet(42, 1); // 이렇게 쓰면 오류: number는 string 매개변수에 넣을 수 없다

// 문맥적 타입: s는 string으로 정해진다
tags.forEach((s) => console.log(s.toUpperCase()));

// 유니언: 모든 멤버에 있는 연산만 바로 쓸 수 있다
function printId(id: number | string) {
  // console.log(id.toUpperCase()); // 오류: number에는 toUpperCase가 없다
  if (typeof id === "string") {
    console.log(id.toUpperCase());
  } else {
    console.log(id.toFixed(0));
  }
}

// 리터럴 유니언: 정해진 값만 허용
type Align = "left" | "right" | "center";
function align(text: string, a: Align): string {
  return `${a}:${text}`;
}
align("제목", "center");
// align("제목", "centre"); // 오류: "centre"는 Align이 아니다

// const 문자열은 리터럴 타입, let 문자열은 string
const fixed = "Hello"; // 타입 "Hello"
let changeable = "Hello"; // 타입 string
changeable = "Bye";

count = scores.length;
console.log(greet(userName, count), fixed, changeable);
printId(101);',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/2/everyday-types.html'),

-- data/seed/concepts/typescript/mapped-types.md
('keyof와 매핑된 타입', 'typescript', 'SENIOR',
 '매핑된 타입은 `keyof`로 얻은 키 유니언을 `[P in keyof T]`로 돌며 각 속성을 바꿔 새 객체 타입을 만드는 제네릭 타입이다. 속성 타입·`readonly`·`?`·키 이름을 한꺼번에 변환한다.',
 '매핑된 타입은 객체 타입의 모든 칸에 같은 규칙을 한 번에 적용하는 ''일괄 변환'' 도구예요. "모든 칸을 참·거짓으로", "모든 칸 이름 앞에 get 붙이기" 같은 일을 해요.', '`[P in keyof T]`로 `T`의 키를 돌며 값 타입 `T[P]`를 바꾸고, `-readonly`·`-?`로 수정자를 빼며, `as`로 키 이름을 바꾸거나 `never`로 걸러 낸다.', '매핑된 타입은 속성 목록을 손으로 복제하지 않고 원본에서 계산해 동기화를 보장한다. 대신 `as`·조건부 타입이 겹치면 결과 모양이 코드에 보이지 않아 읽기 어려워진다.',
 '## 핵심
- `{ [P in keyof Type]: boolean }`은 `Type`의 모든 속성을 `boolean`으로 바꾼 타입이다.
- 수정자 앞에 `-`를 붙이면 빼고 `+`를 붙이면 더한다. 생략하면 `+`로 본다. `-readonly`는 읽기 전용을, `-?`는 선택을 없앤다.
- `as` 절(TypeScript 4.1부터)로 키 이름을 바꾼다. 템플릿 리터럴 타입과 `Capitalize`로 `getName` 같은 키를 만든다.
- `as` 절에서 키를 `never`로 보내면 그 속성이 빠진다 (`as Exclude<P, "kind">`).

## 주의
- 키 유니언은 `keyof`가 아니어도 된다. 임의 타입의 유니언을 돌며 키를 만들 수 있다.
- `as` 절과 조건부 타입이 겹치면 결과 모양이 코드에 보이지 않는다. AI가 만든 복잡한 매핑 타입은 결과 타입을 주석으로 적어 두고 읽는다.',
 '매핑된 타입은 스프레드시트에서 한 열 전체에 같은 수식을 채우는 것과 비슷해요. 칸마다 일일이 고치지 않고 ''모든 칸에 이 규칙을 적용해''라고 한 번만 적으면 돼요. 객체 타입의 속성이 몇 개든, 모든 속성에 같은 변환을 해서 새 타입을 만들어 줘요.

## 용어
- `keyof T`: 타입 `T`의 속성 이름들을 모은 유니언이에요.
- `[P in ...]`: 유니언에서 키를 하나씩 꺼내 `P`에 넣으며 도는 문법이에요.
- `T[P]`: `T`에서 속성 `P`의 타입이에요.
- 수정자: 속성에 붙는 `readonly`(고칠 수 없음)와 `?`(없어도 됨)예요.

## 언제 보나요
라이브러리의 타입 정의나 AI가 만든 공통 타입 파일에서 `{ [K in keyof T]: ... }` 모양을 보게 돼요. 처음에는 낯설지만, ''원래 타입의 모든 속성에 무엇을 하는가''만 찾으면 읽을 수 있어요.', '## 핵심
- `type OptionsFlags<Type> = { [Property in keyof Type]: boolean }`은 모든 속성을 `boolean`으로 바꾼다.
- `CreateMutable<Type>`은 `-readonly`로 읽기 전용을 없애고, `Concrete<Type>`은 `-?`로 모든 속성을 필수로 만든다.
- `Getters<Type>`은 `as` 절과 템플릿 리터럴 타입으로 `name`을 `getName` 메서드로 바꾼다. 핸드북 예제는 키를 `Capitalize<string & Property>`처럼 `string`과 교차해 넘긴다.
- `as Exclude<Property, "kind">`는 `kind` 키를 `never`로 보내 결과에서 뺀다.

## 순서
1. `keyof T`로 키 유니언을 만든다.
2. `in`이 키를 하나씩 `P`에 넣는다.
3. `as` 절이 있으면 키를 새 이름으로 바꾸고, `never`가 된 키는 결과에서 빠진다.
4. 수정자(`readonly`, `?`와 앞의 `+`/`-`)와 값 타입(`T[P]` 등)을 적용한다.

읽을 때는 1~3단계로 결과의 키 목록을 먼저 확정하고 4단계로 값을 보면, 결과 객체의 모양을 머릿속에 그리기 쉽다.

## 주의
- 수정자 앞 기호를 생략하면 `+`로 취급된다.
- 키 이름 바꾸기(`as`)는 TypeScript 4.1부터 쓸 수 있다.', '## 설계 의도
매핑된 타입은 인덱스 시그니처 문법을 바탕으로, 정해진 키 유니언을 돌며 새 객체 타입을 계산한다. 원본 타입에서 파생하므로 속성이 추가·삭제되면 결과도 따라간다. 대신 결과 모양이 소스에 펼쳐져 있지 않아, 읽는 사람이 변환 규칙을 머릿속에서 실행해야 한다.

## 다른 선택지
- 키를 걸러야 하면 `as` 절에서 조건부 타입으로 `never`를 만들어 뺀다 (예제의 `RemoveKind`).
- 키 유니언이 꼭 `keyof`일 필요는 없다. `EventConfig`처럼 이벤트 타입들의 유니언을 돌며 각 `kind` 값을 키로 쓰는 핸들러 객체를 만들 수 있다.
- 값 쪽에 조건부 타입을 넣으면 속성 타입에 따라 다른 결과를 낸다. 예를 들어 `pii: true`인 속성만 `true`로 표시하는 타입을 만들 수 있다.

## 위험
`-readonly`로 만든 가변 타입은 원래 잠가 둔 속성을 바꿀 수 있는 경로를 열어 주므로, 쓰는 범위를 좁혀 둔다. 조건부 타입까지 겹친 매핑은 결과 타입을 주석이나 테스트용 대입으로 고정해 두어야 의도와 어긋날 때 알아챌 수 있다.',
 '// 1) 모든 속성의 타입을 boolean으로 바꾸기
type OptionsFlags<T> = {
  [P in keyof T]: boolean;
};
type Features = { darkMode: () => void; newUserProfile: () => void };
type FeatureFlags = OptionsFlags<Features>; // { darkMode: boolean; newUserProfile: boolean }

// 2) 수정자 빼기: -readonly, -?
type CreateMutable<T> = { -readonly [P in keyof T]: T[P] };
type Concrete<T> = { [P in keyof T]-?: T[P] };

type LockedAccount = { readonly id: string; readonly name: string };
type UnlockedAccount = CreateMutable<LockedAccount>;

type MaybeUser = { id: string; name?: string; age?: number };
type User = Concrete<MaybeUser>;

// 3) as로 키 이름 바꾸기 + 템플릿 리터럴 타입
type Getters<T> = {
  [P in keyof T as `get${Capitalize<string & P>}`]: () => T[P];
};
type Person = { name: string; age: number };
type PersonGetters = Getters<Person>; // { getName: () => string; getAge: () => number }

// 4) never로 키 걸러내기
type RemoveKind<T> = { [P in keyof T as Exclude<P, "kind">]: T[P] };
type Circle = { kind: "circle"; radius: number };
type CircleProps = RemoveKind<Circle>; // { radius: number }

// 5) keyof가 아닌 유니언을 돌기: 이벤트 kind마다 핸들러
type SquareEvent = { kind: "square"; x: number };
type CircleEvent = { kind: "circle"; radius: number };
type EventConfig<E extends { kind: string }> = {
  [Ev in E as Ev["kind"]]: (event: Ev) => void;
};
type Handlers = EventConfig<SquareEvent | CircleEvent>;

const flags: FeatureFlags = { darkMode: true, newUserProfile: false };
const acc: UnlockedAccount = { id: "a1", name: "민지" };
acc.name = "준"; // readonly가 빠져서 대입 가능
const user: User = { id: "u1", name: "민지", age: 20 };
// const bad: User = { id: "u2" }; // 이렇게 쓰면 오류: name·age가 필요하다
const getters: PersonGetters = { getName: () => "민지", getAge: () => 20 };
const props: CircleProps = { radius: 3 };
const handlers: Handlers = {
  square: (e) => console.log(e.x),
  circle: (e) => console.log(e.radius),
};
console.log(flags, acc, user, getters.getName(), props.radius, handlers);',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/2/mapped-types.html'),

-- data/seed/concepts/typescript/narrowing.md
('타입 좁히기와 판별 유니언', 'typescript', 'JUNIOR',
 '타입 좁히기는 `typeof`·`in`·`instanceof`·비교 같은 검사를 보고 유니언 값의 타입을 분기 안에서 더 구체적으로 정하는 동작이다. 멤버마다 값이 다른 `kind` 같은 판별 속성을 두면, 그 값을 검사하는 것만으로 멤버가 정해져 `!` 단언 없이 속성을 쓸 수 있다.',
 '타입 좁히기는 "숫자 또는 글자"인 값을 `if`로 확인한 뒤, 그 안에서는 "이제 글자야"라고 TypeScript가 알아듣는 거예요. 확인 없이 숫자만 받는 기능에 넘기면 TypeScript가 오류로 알려 줘요.', '`typeof`·`instanceof`·`in`·`===`·`switch` 검사와 `pet is Fish` 서술어가 분기 안의 유니언 타입을 좁힌다. 공통 판별 속성 `kind`의 값을 검사하면 유니언이 그 값을 가진 멤버로 좁혀진다.', '선택 속성을 모은 한 `Shape` 대신 `kind` 값이 다른 멤버 타입으로 나누면 컴파일러가 `kind`만 보고 속성 존재를 알아 `!`가 필요 없다. 이 인코딩은 `strictNullChecks` 설정과 상관없이 오류를 내고, `never` 대입으로 빠진 경우도 검사한다.',
 '## 핵심
- `typeof x === "string"`, `x instanceof Date`, `"swim" in animal`, `x === null` 같은 검사가 분기 안의 타입을 좁힌다.
- TypeScript는 `return`·대입을 따라 도달 가능한 경로를 분석해(제어 흐름 분석) 지점마다 타입을 다르게 본다.
- 판별 유니언: `Shape`를 `kind` 값이 서로 다른 `Circle`·`Square`의 유니언으로 나누면 `kind`가 판별 속성이 되고, `shape.kind === "circle"` 검사로 `Circle`만 남는다.
- `pet is Fish` 형태의 타입 서술어 함수로 직접 만든 검사도 좁히기에 쓴다.

## 주의
- `typeof null`은 `"object"`라서 `typeof x === "object"`만으로는 `null`이 빠지지 않는다.
- `if (strs)` 같은 참·거짓 검사로 감싸면 빈 문자열을 제대로 처리하지 못하는 실수가 생기기 쉽다.
- 선택 속성(`radius?`)에 붙인 `!` 단언은 코드를 옮기면 틀리기 쉬우니, AI 코드에서 보이면 멤버를 나눈 판별 유니언으로 바꿀 수 있는지 살펴보자.',
 '타입 좁히기는 공항 보안 검색대에 비유해 볼 수 있어요. 검색대를 지나기 전에는 ''누군가의 가방''이지만 지나고 나면 ''확인된 가방''이 된다고 생각하면 쉬워요. `string | number`인 값도 `if (typeof id === "string")`을 통과하면 그 안에서는 `string`으로 다뤄져서 `toUpperCase()` 같은 글자 기능을 쓸 수 있어요.

## 용어
- 유니언: `padding: number | string`처럼 값이 숫자일 수도, 글자일 수도 있다고 적은 타입이에요.
- 타입 가드: `typeof padding === "number"`처럼 TypeScript가 타입을 좁히는 데 쓰는 특별한 검사예요. `typeof`, `instanceof`, `in` 등이 있어요.
- 좁히기: 선언한 타입보다 더 구체적인 타입으로 다듬는 과정이에요.
- 판별 유니언: 멤버마다 공통 속성 `kind`에 서로 다른 값(`"circle"`, `"square"`)을 둬서 그 값으로 어느 타입인지 가리는 유니언이에요.

## 언제 보나요
AI가 만든 코드에서 `switch (shape.kind)`나 `if (typeof value === "string")` 같은 분기가 보이면 좁히기라고 생각하고 읽어 보세요. TypeScript는 이런 분기의 갈래마다 값의 타입을 따로 알아내요.', '## 핵심
- `typeof`가 돌려주는 값은 `"string"`·`"number"`·`"bigint"`·`"boolean"`·`"symbol"`·`"undefined"`·`"object"`·`"function"`이다.
- `x != null`(느슨한 비교)은 `null`과 `undefined`를 함께 걸러 낸다.
- `"swim" in animal`은 `swim` 속성이 있는 멤버로 좁히고, 그 속성이 선택인 타입은 양쪽 분기에 다 남는다.
- `function isFish(pet: Fish | Bird): pet is Fish`가 `true`를 돌려주면 호출한 쪽에서 `Fish`로 좁혀진다.

## 순서
1. `padding: number | string`처럼 선언한 타입에서 출발해, 프로그램이 실행될 수 있는 경로를 따라간다.
2. 검사·`return`·대입을 만날 때마다 그 지점의 타입을 좁힌다. `number` 분기에서 `return`하면 그 아래에는 `string`만 남는다.
3. if/else가 다시 만나는 지점에서는 각 분기의 타입이 다시 합쳐진다.

좁혀진 타입은 경로마다 다르지만, 대입이 맞는지는 언제나 처음 선언한 타입으로 검사한다. 그래서 `string | number` 변수에 `true`를 넣으면 좁히기와 상관없이 오류다.

## 주의
- `typeof strs === "object"`로 배열을 확인해도 `null`이 남는다. `strs && typeof strs === "object"`처럼 함께 검사한다.
- 본문을 `if (strs)`로 감싼 `printAll`은 빈 문자열을 제대로 처리하지 못하니, `null`만 막는 구체적인 비교를 쓴다.', '## 설계 의도
`kind: "circle" | "square"`와 선택 속성 `radius?`·`sideLength?`를 한 타입에 넣으면, `kind`를 확인해도 컴파일러는 `radius`가 있다고 알 수 없다. 멤버를 `Circle { kind: "circle"; radius: number }`와 `Square`로 나누면 `kind` 검사만으로 필요한 속성이 보장된다. 타입 정의가 늘어나는 대신 단언 없이 안전해진다.

## 다른 선택지
- `shape.radius!`로 오류를 없앨 수 있지만, 코드가 바뀌면 깨지기 쉽다.
- 값의 모양을 직접 판별해야 하면 `pet is Fish` 같은 타입 서술어나 단언 함수를 쓴다.

## 위험과 대비
`Shape`를 `Circle | Square | Triangle`로 넓히고 `switch`에 `Triangle` 분기를 넣지 않으면 `default`에 `Triangle`이 남는다. `default`에 `const _exhaustiveCheck: never = shape;`를 두면 처리하지 않은 멤버가 `never`에 대입되지 않아 컴파일 오류로 드러난다. `never`에는 `never` 말고 어떤 타입도 대입할 수 없기 때문이다. 또 `strictNullChecks`가 꺼져 있으면 선택 속성 접근이 오류 없이 통과해서, 첫 번째 설계의 문제가 보이지도 않는다.',
 '// Adapted from TypeScript Handbook "Narrowing" (CC BY 4.0, https://www.typescriptlang.org/docs/handbook/2/narrowing.html)
interface Circle {
  kind: "circle";
  radius: number;
}
interface Square {
  kind: "square";
  sideLength: number;
}
type Shape = Circle | Square;

// 판별 유니언: kind를 검사하면 멤버가 정해진다
function getArea(shape: Shape): number {
  switch (shape.kind) {
    case "circle":
      return Math.PI * shape.radius ** 2; // 여기서 shape는 Circle
    case "square":
      return shape.sideLength ** 2; // 여기서 shape는 Square
    default: {
      // 모든 멤버를 처리하면 shape는 never. 새 멤버를 빠뜨리면 이 줄이 오류가 된다
      const _exhaustiveCheck: never = shape;
      return _exhaustiveCheck;
    }
  }
}

// typeof와 참·거짓 검사: typeof null도 "object"라 함께 걸러야 한다
function printAll(strs: string | string[] | null) {
  if (strs && typeof strs === "object") {
    for (const s of strs) console.log(s);
  } else if (typeof strs === "string") {
    console.log(strs);
  }
}

// in 연산자와 타입 서술어
type Fish = { swim: () => void };
type Bird = { fly: () => void };

function isFish(pet: Fish | Bird): pet is Fish {
  return "swim" in pet;
}

function move(pet: Fish | Bird) {
  if (isFish(pet)) {
    pet.swim(); // Fish
  } else {
    pet.fly(); // Bird
  }
}

// instanceof
function format(x: Date | string): string {
  return x instanceof Date ? x.toISOString() : x.toUpperCase();
}

console.log(getArea({ kind: "circle", radius: 2 }), format(new Date()));
printAll(["a", "b"]);
move({ swim: () => console.log("헤엄") });',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/2/narrowing.html'),

-- data/seed/concepts/typescript/object-types-interface.md
('객체 타입 (interface·type 별칭)', 'typescript', 'BEGINNER',
 '객체 타입은 객체가 가질 속성 이름과 타입을 정한다. `interface`나 `type` 별칭으로 이름을 붙여 재사용하고, `?`·`readonly`로 선택 속성과 읽기 전용 속성을 표시한다.',
 '객체 타입은 "이 객체에는 이름(글자)과 나이(숫자)가 있어야 해요"라고 적어 둔 설계도예요. 설계도에 이름을 붙여 두면 여러 곳에서 다시 쓸 수 있어요.', '`interface User { id: number; email?: string }`나 `type Point = { x: number }`로 객체 모양을 정한다. `extends`·`&`로 합치고 `readonly`로 재대입을 막는다.', 'interface 확장은 같은 이름 속성의 타입 충돌을 오류로 알리고, 교차 타입은 충돌을 오류 없이 합쳐 `never`를 만든다. 어느 쪽으로 합칠지가 문제를 언제 발견하는지를 정한다.',
 '## 핵심
- 객체 타입은 `{ name: string; age: number }`처럼 그 자리에 바로 쓰거나, `interface`·`type` 별칭으로 이름을 붙여 쓴다.
- `?`가 붙은 속성은 생략할 수 있다. 값을 넣으면 선언한 타입과 맞아야 한다.
- `interface B extends A`는 A의 속성을 가져와 새 속성을 더한다. 여러 타입을 한 번에 확장할 수도 있다.
- 교차 타입 `A & B`는 두 타입의 속성을 모두 가진 타입을 만든다.
- 이름을 미리 모르는 키는 인덱스 시그니처 `[key: string]: number`로 표현한다.

## 주의
- `readonly`는 타입 검사에서 그 속성의 재대입만 막고 런타임에는 영향이 없다. 속성 안의 객체까지 불변이 되지는 않는다.
- 객체 리터럴에 타입에 없는 속성(오타 `colour` 등)을 쓰면 초과 속성 오류가 난다. 대부분 진짜 버그이므로 AI 코드처럼 `as`로 덮지 말고 속성 이름부터 확인한다.',
 '객체 타입은 택배 상자에 붙은 내용물 목록 같아요. 목록에 ''책 1권, 펜 1개''라고 적혀 있으면 상자를 열기 전에도 무엇이 들어 있는지 알 수 있죠. TypeScript도 `{ name: string; age: number }`처럼 적어 두면 그 객체에 `name`과 `age`가 있다고 보고 검사해요.

## 용어
- 속성: 객체 안의 `이름: 값` 한 쌍이에요.
- `interface`: 객체 모양에 이름을 붙이는 문법이에요. `interface User { ... }`처럼 써요.
- `type` 별칭: `type Point = { ... }`처럼 타입에 이름을 붙이는 문법이에요. 객체가 아닌 타입에도 쓸 수 있어요.
- 선택 속성: `email?: string`처럼 `?`를 붙이면 없어도 되는 속성이 돼요.
- `readonly`: 다시 대입할 수 없는 속성이에요.

## 언제 보나요
AI가 만든 코드에서 서버 응답 모양을 `interface UserResponse`로 정의하거나, 함수가 받는 옵션을 `type Options`로 적어 둔 곳에서 보게 돼요. 이 정의를 먼저 읽으면 그 객체를 쓰는 코드가 훨씬 잘 읽혀요.', '## 핵심
- 쓰는 법은 세 가지다: 그 자리의 익명 객체 타입, `interface`, `type` 별칭. 객체 모양에는 둘 다 쓸 수 있고, `type`은 객체가 아닌 타입도 표현한다.
- `strictNullChecks`에서 선택 속성을 읽으면 `T | undefined`가 된다. 구조 분해 기본값(`{ xPos = 0 }`)을 주면 함수 안에서는 값이 항상 있다.
- 문자열 인덱스 시그니처가 있으면 이름 붙은 속성도 모두 그 값 타입과 맞아야 한다.

## 순서
1. `interface`·`type`으로 모양을 선언한다.
2. 객체 리터럴을 그 타입의 변수에 넣거나 인자로 넘기면, 타입에 없는 속성이 있을 때 초과 속성 오류가 난다.
3. 속성을 읽을 때 선택 속성이면 `undefined`일 수 있음을 처리한다.

초과 속성 검사는 객체 리터럴에 걸리므로, 리터럴을 먼저 다른 변수에 담았다가 넘기면 피해 간다 (대상 타입과 겹치는 속성이 하나도 없으면 여전히 오류다). 그래서 오타가 통과하는 경로가 생길 수 있다.

## 주의
- `readonly resident` 속성이 있어도 `home.resident.age++`는 허용된다. 읽기 전용은 그 속성 자체의 재대입만 막는다.
- 초과 속성 오류를 `as`로 덮지 말고, 정말 추가 속성이 필요하면 타입 정의를 고친다.', '## 설계 의도
`interface`의 `extends`와 `&` 교차 타입은 둘 다 타입을 합치지만 충돌 처리가 다르다. 같은 이름의 interface는 속성이 호환되면 합쳐지고, 같은 이름 속성의 타입이 다르면 오류가 난다. 교차 타입은 오류 없이 합쳐서, `name`이 한쪽은 `string`이고 다른 쪽은 `number`이면 결과의 `name`이 `never`가 된다. 오류를 선언 시점에 볼지, 값을 만들 때야 볼지의 차이다.

## 다른 선택지
- 같은 모양에 담는 내용만 다르면 제네릭 객체 타입(`interface Box<Type> { contents: Type }`) 하나로 정의한다. 타입마다 따로 만들거나 `any`로 받고 형변환하는 방식을 피할 수 있다.
- 바꾸지 않을 배열은 `ReadonlyArray<T>`(`readonly T[]`)로 받으면 `push` 같은 변경 메서드가 막힌다. 반대로 `readonly string[]`을 일반 `string[]`에 넣을 수는 없다.

## 위험
`readonly`는 타입 호환성 검사에서 무시되므로, 읽기 전용으로 받은 객체도 쓰기 가능한 다른 참조를 통해 바뀔 수 있다. 런타임 효과도 없으므로 실제 불변이 필요하면 타입만 믿지 않는다.',
 '// interface로 이름 붙인 객체 타입
interface User {
  readonly id: number;
  name: string;
  email?: string; // 선택 속성
}

// type 별칭도 객체 모양을 표현할 수 있다
type Point = { x: number; y: number };

// 확장: Admin은 User의 속성을 모두 갖고 role을 더한다
interface Admin extends User {
  role: "owner" | "member";
}

// 교차 타입: 두 타입의 속성을 모두 갖는다
type Labeled = { label: string };
type LabeledPoint = Point & Labeled;

function describe(user: User): string {
  // 선택 속성은 없을 수 있으므로 기본값을 준다
  const email = user.email ?? "(없음)";
  return `${user.id} ${user.name} ${email}`;
}

const admin: Admin = { id: 1, name: "민지", role: "owner" };
// admin.id = 2; // 이렇게 쓰면 오류: id는 readonly
admin.name = "민지2"; // readonly가 아닌 속성은 바꿀 수 있다

// 초과 속성 검사: 객체 리터럴에 타입에 없는 속성을 쓰면 오류
// const u: User = { id: 2, name: "준", emial: "a@b.c" }; // 오류: emial은 User에 없다

const p: LabeledPoint = { x: 1, y: 2, label: "시작점" };

// 인덱스 시그니처: 이름을 미리 모르는 키
interface Scores {
  [subject: string]: number;
}
const scores: Scores = { math: 90, english: 85 };

// 구조 분해 기본값: 호출하는 쪽에는 선택, 함수 안에서는 항상 값이 있다
function move({ x = 0, y = 0 }: Partial<Point>): Point {
  return { x: x + 1, y: y + 1 };
}

console.log(describe(admin), p.label, scores["math"], move({ x: 3 }));',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/2/objects.html'),

-- data/seed/concepts/typescript/strict-mode.md
('strict 모드 (noImplicitAny·strictNullChecks)', 'typescript', 'BEGINNER',
 'strict 모드는 `tsconfig.json`의 `"strict": true` 하나로 `noImplicitAny`·`strictNullChecks` 같은 엄격한 검사를 함께 켜는 설정이다. 기본값은 느슨해서, 켜야 암묵적 any와 null 처리 누락을 잡는다.',
 'strict 모드는 TypeScript 검사를 ''꼼꼼 모드''로 바꾸는 스위치예요. 켜면 "이 값은 비어 있을 수도 있어요" 같은 경고를 더 받아서 실수를 미리 막을 수 있어요.', '`tsconfig.json`의 `"strict": true`가 `noImplicitAny`(암묵적 any 금지)와 `strictNullChecks`(null·undefined 분리) 등을 함께 켠다. 옵션은 하나씩 따로 끌 수도 있다.', '기본값을 느슨하게 둔 덕분에 기존 JS를 바로 옮길 수 있지만, 그만큼 null 누락과 암묵적 any를 놓친다. strict는 이 검사 수준을 다이얼처럼 올리는 장치다.',
 '## 핵심
- TypeScript는 기본적으로 느슨하다. 타입 표기가 선택이고, 가장 느슨한 타입으로 추론하며, `null`·`undefined`를 검사하지 않는다.
- `"strict": true`(CLI는 `--strict`)가 엄격 옵션을 모두 켜고, 필요하면 옵션별로 따로 끌 수 있다.
- `noImplicitAny`: 타입을 추론하지 못해 암묵적으로 `any`가 된 변수·매개변수를 오류로 알린다.
- `strictNullChecks`: 끄면 `null`·`undefined`를 어떤 타입에도 넣을 수 있고, 켜면 쓰기 전에 직접 처리해야 한다.

## 주의
- 기존 JS를 옮길 때는 느슨한 기본값으로 시작해 점점 올린다.
- `tsc`는 타입 오류가 있어도 기본적으로 JS를 내보낸다. 오류가 있을 때 출력을 막으려면 `noEmitOnError`를 쓴다.
- `any`를 쓰면 TypeScript를 쓰는 목적이 무너지기 쉬우니, strict를 켠 뒤 생긴 오류를 AI 코드처럼 `any`로 일괄 덮지 말자.',
 'strict 모드는 맞춤법 검사기의 ''엄격하게'' 설정과 비슷해요. 느슨하게 두면 큰 실수만 알려 주고, 엄격하게 두면 사소한 실수까지 짚어 주죠. TypeScript도 기본은 느슨해서, 엄격하게 바꿔야 비어 있을 수 있는 값이나 타입을 모르는 값을 짚어 줘요.

## 용어
- `tsconfig.json`: 여기에 `"strict": true`를 적으면 엄격한 검사 옵션이 한꺼번에 켜져요.
- `any`: TypeScript가 타입을 추론하지 않을 때 기대는 가장 느슨한 타입으로, 그냥 JavaScript를 쓰는 것과 같은 상태예요.
- `noImplicitAny`: 타입을 알 수 없어서 몰래 `any`가 된 곳을 오류로 알려 주는 옵션이에요.
- `null`·`undefined`: 기본 설정에서는 어떤 타입에도 넣을 수 있는 값이라 처리하는 걸 잊기 쉬워요.
- `strictNullChecks`: 값이 없을 수 있는 경우를 먼저 확인하게 만드는 옵션이에요.

## 언제 보나요
AI가 만든 프로젝트라면 `tsconfig.json`에 `"strict": true`가 있는지 먼저 확인해 보세요. 켜져 있으면 TypeScript가 코드를 실행하기 전에 null 처리를 잊은 곳 같은 실수를 오류로 알려 줘요.', '## 핵심
- `"strict": true`는 엄격 옵션을 한꺼번에 켜는 스위치다. 개별 옵션은 따로 끌 수 있다.
- `noImplicitAny`는 타입을 추론하지 못해 `any`로 떨어진 변수·매개변수를 오류로 만든다. `any`를 쓰면 TypeScript를 쓰는 목적 자체가 무너지기 쉽기 때문이다.
- `strictNullChecks`를 켜면 `string`에 `null`을 넣을 수 없다. `null`·`undefined` 처리를 명시적으로 만들어, 처리를 잊었는지 걱정할 일을 덜어 준다.

## 순서
1. `tsc`가 코드를 읽고 설정된 엄격 옵션으로 타입을 검사한다.
2. 오류가 있어도 기본적으로 JS 파일은 만들어진다. `noEmitOnError`를 켜면 오류가 있을 때 만들지 않는다.
3. 만들어진 JS에서는 타입 표기가 지워져 있어 실행 동작이 바뀌지 않는다.

타입은 검사에만 쓰이고 출력에서 지워지므로, strict 여부는 실행 결과가 아니라 ''어떤 실수를 미리 잡느냐''를 바꾼다.

## 주의
- 예제를 옮겨 올 때는 그 예제가 strict를 가정하는지 먼저 확인하자.
- 핸드북 예제는 따로 적지 않으면 엄격 플래그를 모두 켠 상태로 쓰여 있다.', '## 설계 의도
기본값을 느슨하게 둔 것은 기존 JavaScript를 먼저 TypeScript로 옮길 수 있게 하려는 선택이다. 대신 그 상태에서는 null 처리 누락과 암묵적 `any`가 그대로 통과한다. strict 옵션은 이 검사 수준을 다이얼처럼 올리는 장치이고, 한 번에 다 켜는 `strict`와 개별 플래그를 함께 제공한다.

## 다른 선택지
- 기존 JS 이전: 느슨한 기본값으로 시작해 엄격한 설정을 점차 늘린다. 오류가 있어도 JS를 내보내는 기본 동작이 이 과정을 돕는다.
- 오류가 있는 코드가 출력되면 안 되면 `noEmitOnError`로 출력을 막는다.

## 위험
`strictNullChecks`가 꺼져 있으면 `null`·`undefined`를 어떤 타입에도 넣을 수 있어, 문서가 ''10억 달러짜리 실수''라고 부르는 null 처리 누락을 잡지 못한다. 엄격 플래그는 하나씩 켜고 끌 수 있어 같은 코드도 설정에 따라 오류 여부가 달라지니, AI 코드를 붙여 넣을 때는 이 프로젝트의 tsconfig로 다시 검사하자.',
 '{
  "compilerOptions": {
    "strict": true,
    "noEmitOnError": true
  }
}

// 아래 코드는 strict를 끈 상태에서 통과한다. 주석은 strict를 켰을 때 나오는 오류다.

// noImplicitAny: 매개변수 타입을 적지 않으면 암묵적 any
function upper(s) {
  // strict에서는 오류: 매개변수 ''s''는 암묵적으로 any 타입이다
  return s.toUpperCase();
}
upper(42); // s가 any라서 잘못된 인자도 검사 없이 통과한다

// 고친 모양: 타입을 적으면 잘못된 호출을 미리 막는다
function upperSafe(s: string): string {
  return s.toUpperCase();
}
// upperSafe(42); // 오류: number는 string에 넣을 수 없다

// strictNullChecks: 꺼져 있으면 null을 어떤 타입에도 넣을 수 있다
let title: string = null; // strict에서는 오류: null은 string에 넣을 수 없다

// 켰을 때 쓰는 모양: null 가능성을 타입에 드러내고 확인한 뒤 쓴다
function titleLength(t: string | null): number {
  if (t === null) {
    return 0;
  }
  return t.length;
}

console.log(upperSafe("ts"), titleLength(title));',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/2/basic-types.html'),

-- data/seed/concepts/typescript/ts-functions.md
('함수 타입 (매개변수·반환·선택 인자)', 'typescript', 'BEGINNER',
 'TypeScript는 함수의 매개변수와 반환값에 타입을 붙이고, `(a: string) => void` 같은 함수 타입 표현식으로 콜백의 모양을 적는다. 선택·기본·나머지 매개변수와 오버로드로 여러 방식의 호출을 표현한다.',
 '함수 타입은 "이 함수는 글자 하나를 받고 아무것도 돌려주지 않아요"처럼 함수의 사용 설명서를 적는 거예요. 잘못된 값을 넣으면 실행 전에 TypeScript가 알려 줘요.', '매개변수에 `name: string`, 반환에 `: void`처럼 타입을 붙이고, 콜백은 `(a: string) => void` 함수 타입 표현식으로 적는다. `x?`·`x = 10`·`...rest: T[]`와 오버로드 시그니처로 여러 호출 방식을 표현한다.', '오버로드는 호출 방식별 반환 타입을 정확히 주지만 구현 시그니처가 밖에서 안 보이고 유니언 인자를 받지 못한다. 그래서 문서는 가능하면 유니언 매개변수를 권한다.',
 '## 핵심
- 함수 타입 표현식 `(a: string) => void`는 "string 매개변수 `a` 하나를 받고 반환값이 없는 함수"라는 뜻이다. `type GreetFunction = (a: string) => void`처럼 이름을 붙여 쓸 수 있다.
- `x?: number`는 선택 매개변수이고 타입은 `number | undefined`가 된다. `x = 10`처럼 기본값을 주면 함수 안에서 `x`는 `number`다.
- 나머지 매개변수 `...m: number[]`는 다른 매개변수 뒤에 오고, 타입은 `T[]`·`Array<T>`·튜플 형태로 적는다.
- `void`는 값을 돌려주지 않는 함수의 반환 타입이다. `return`이 없으면 반환 타입이 `void`로 추론된다.
- 오버로드는 시그니처 여러 개 아래에 호환되는 구현 하나를 두는 방식이다.

## 주의
- 함수 타입에서 매개변수 이름은 생략할 수 없다. `(string) => void`는 이름이 `string`이고 타입이 `any`인 매개변수로 읽힌다.
- 콜백 타입에는 그 인자 없이 호출할 생각이 있을 때만 선택 매개변수를 쓴다. `index?`로 적으면 "콜백이 인자 하나로 불릴 수도 있다"는 뜻이 된다.
- 유니언 매개변수로 표현할 수 있으면 오버로드 대신 유니언을 쓰라고 문서가 권한다.',
 '함수 타입은 가전제품 사용 설명서와 비슷해요. "220V 전원을 꽂으면 바람이 나와요"처럼, `(a: string) => void`는 "글자 하나를 넣으면 돌려주는 값 없이 일을 해요"라는 설명이에요. 설명서와 다른 값을 넣으면 TypeScript가 코드를 실행하기 전에 빨간 줄로 알려 줘요. 매개변수 이름 뒤에 `?`를 붙이면 "안 넣어도 돼요"라는 뜻이고, `times = 2`처럼 쓰면 안 넣었을 때 2를 써요. `...numbers: number[]`처럼 점 세 개를 붙이면 숫자를 몇 개든 받을 수 있어요.

## 용어
- 타입: 값이 글자인지 숫자인지 같은 종류예요.
- props: 부모 컴포넌트가 자식에게 넘겨주는 값이에요.
- 매개변수: 함수가 받는 값에 붙인 이름이에요.
- 반환값: 함수가 일을 마치고 돌려주는 값이에요.
- 콜백: 다른 함수에 넘겨서 나중에 불리게 하는 함수예요.
- void: "돌려주는 값이 없어요"를 뜻하는 반환 타입이에요.
- 오버로드: 같은 함수를 여러 방식으로 부를 수 있게 사용법을 여러 개 적는 거예요.

## 언제 보나요
AI가 만든 코드에서 `onClick: (e: MouseEvent) => void` 같은 props 타입이나 `function f(x?: number)` 같은 선언을 보면 함수 타입이에요.', '## 핵심
- 콜백 매개변수: `function greeter(fn: (a: string) => void)`처럼 받는 함수의 모양을 적는다. 이름이 필요하면 `type GreetFunction`으로 뺀다.
- 기본값: `function f(x = 10)`에서 `undefined`로 넘어온 인자는 `10`으로 바뀌므로 함수 안에서 `x`는 `number`다.
- 나머지 매개변수에 타입을 안 적으면 `any`가 아니라 `any[]`로 본다. 반대로 `Math.atan2(...args)`처럼 배열을 펼쳐 넘길 수도 있다.
- 매개변수 구조 분해는 `function sum({ a, b }: { a: number; b: number })`처럼 타입을 구조 분해 뒤에 적는다.

## 오버로드를 읽는 순서
1. 위쪽 시그니처들(`makeDate(timestamp: number): Date`, `makeDate(m, d, y): Date`)이 밖에서 부를 수 있는 사용법이다.
2. 마지막 구현 시그니처는 밖에서 보이지 않고 직접 호출할 수 없다. 그래서 밖에서 부를 모양은 구현 위에 시그니처로 적는다. 시그니처는 보통 두 개 이상 적는다.
3. 구현 시그니처는 모든 오버로드와 호환되어야 한다.

## 주의
- `() => void` 타입 자리에 값을 돌려주는 함수를 넘겨도 오류가 아니고 반환값은 무시된다. `forEach((el) => dst.push(el))`가 되는 이유다.
- 반대로 `function f(): void`처럼 리터럴 함수 정의에 직접 `void`를 적으면 값을 돌려주면 안 된다.', '## 설계 의도
문맥상 `void` 반환 타입이 반환값을 막지 않는 것은 의도된 동작이다. `Array.prototype.push`는 숫자를 돌려주지만 `forEach` 콜백에 그대로 넘길 수 있어야 하기 때문이다.

## 다른 선택지
- 오버로드와 유니언 매개변수: 오버로드는 호출 방식별 반환 타입을 나누지만, `string | any[]` 값을 넘기면 어느 오버로드에도 맞지 않는다. 문서는 가능하면 유니언을 권한다.
- 속성이 있는 호출 가능 값은 함수 타입 표현식으로 못 적으니 객체 타입 안에 호출 시그니처 `(someArg: number): boolean`을 쓴다.
- 임의의 함수를 받기만 하고 호출하지 않으면 `Function`보다 `() => void`가 안전하다. `Function` 값 호출은 `any`를 돌려준다.',
 '// Adapted from https://www.typescriptlang.org/docs/handbook/2/functions.html (CC BY 4.0)

// 1) 함수 타입 표현식: 매개변수 이름이 꼭 필요하다
type GreetFunction = (a: string) => void;

function greeter(fn: GreetFunction) {
  fn("Hello, World");
}
greeter((s) => console.log(s));

// 2) 선택 매개변수와 기본값
function formatPrice(price: number, currency?: string) {
  // currency는 string | undefined
  return `${price}${currency ?? "원"}`;
}
function repeat(text: string, times = 2) {
  // 기본값 덕분에 times는 number
  return text.repeat(times);
}

// 3) 나머지 매개변수와 펼쳐 넘기기
function multiply(n: number, ...m: number[]) {
  return m.map((x) => n * x);
}
const args = [8, 5] as const; // 개수가 정해진 튜플로 고정
const angle = Math.atan2(...args);

// 4) void 반환: 문맥상 void 콜백은 값을 돌려줘도 무시된다
function logAll(items: string[]): void {
  items.forEach((item) => console.log(item));
}
const src = [1, 2, 3];
const dst = [0];
src.forEach((el) => dst.push(el));

// 5) 오버로드: 시그니처 두 개 + 밖에서 보이지 않는 구현 하나
function makeDate(timestamp: number): Date;
function makeDate(m: number, d: number, y: number): Date;
function makeDate(mOrTimestamp: number, d?: number, y?: number): Date {
  if (d !== undefined && y !== undefined) {
    return new Date(y, mOrTimestamp, d);
  }
  return new Date(mOrTimestamp);
}
const d1 = makeDate(12345678);
const d2 = makeDate(5, 5, 5);
// makeDate(1, 3); // 이렇게 쓰면 오류: 인자 2개를 받는 오버로드가 없다

// 유니언 매개변수로 충분하면 오버로드 대신 쓴다
function len(x: any[] | string) {
  return x.length;
}

console.log(formatPrice(1000), repeat("ab"), multiply(10, 1, 2), angle, d1, d2, len("hi"));
logAll(["a", "b"]);',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/2/functions.html'),

-- data/seed/concepts/typescript/ts-generics.md
('TypeScript 제네릭', 'typescript', 'JUNIOR',
 '제네릭은 함수·인터페이스·클래스가 다룰 타입을 `<Type>` 매개변수로 받아, 여러 타입에 쓰면서도 입력과 출력 타입의 연결을 잃지 않게 한다. `any`로 받으면 사라지는 타입 정보를 지킨다.',
 '제네릭은 ''무엇이든 담을 수 있지만, 담은 것이 무엇인지는 기억하는 상자''예요. 숫자를 넣으면 꺼낼 때도 숫자라고 TypeScript가 알고 있어요.', '`<Type>`으로 타입 매개변수를 선언하고 `identity<string>(...)` 또는 인자 추론으로 채운다. `extends`로 제약을 걸고 `Key extends keyof Type`으로 키를 제한한다.', '제네릭은 `any`가 버리는 입력·출력 타입의 연결을 지키는 대신, 제약이 없으면 본문에서 아무 멤버도 쓸 수 없게 한다. 제약(`extends`)으로 그 균형을 맞춘다.',
 '## 핵심
- `function identity<Type>(arg: Type): Type`는 호출한 쪽의 타입을 받아 반환 타입에 그대로 쓴다.
- 호출할 때 `identity<string>("a")`처럼 직접 지정하거나, `identity("a")`처럼 인자에서 추론하게 둔다. 추론이 실패하는 복잡한 경우에만 직접 적는다.
- `extends`로 제약을 건다. `<Type extends Lengthwise>`이면 본문에서 `.length`를 쓸 수 있다.
- `Key extends keyof Type`처럼 한 타입 매개변수로 다른 매개변수를 제약해, 객체에 실제로 있는 키만 받게 한다.

## 주의
- 제약 없는 `Type`은 어떤 타입이든 될 수 있으므로 `arg.length`는 오류다.
- 제네릭 대신 `any`를 쓰면 입력이 숫자였다는 정보가 반환값에서 사라진다. AI 코드의 `any` 매개변수는 제네릭으로 바꿀 수 있는지 본다.
- 클래스의 타입 매개변수는 인스턴스 쪽에만 적용되어 static 멤버에서는 쓸 수 없다.',
 '제네릭은 투명한 보관 상자와 비슷해요. 상자 자체는 무엇이든 담을 수 있지만, 투명해서 안에 든 것이 사과인지 책인지 늘 보이죠. 그냥 `any` 상자를 쓰면 뭐든 담기는 대신 꺼낼 때 무엇이 들었는지 알 수 없어요. 제네릭은 담은 타입을 기억해서 꺼낼 때도 같은 타입이라고 알려 줘요.

## 용어
- 타입 매개변수: `<Type>`처럼 꺾쇠 안에 적는, 나중에 채워질 타입 자리예요.
- 타입 인자: `identity<string>`의 `string`처럼 그 자리에 실제로 넣는 타입이에요.
- 추론: 타입 인자를 안 적어도 넘긴 값을 보고 TypeScript가 채워 주는 거예요.
- 제약: `extends`로 ''이 속성은 꼭 있어야 해''라고 정하는 거예요.

## 언제 보나요
AI가 만든 코드에서 `Promise<User>`, `Array<string>`, `ApiResponse<T>` 같은 꺾쇠 표기를 보게 돼요. 응답 모양은 같고 안의 데이터만 다를 때, 타입을 하나만 만들어 두고 꺾쇠 안만 바꿔 쓰는 거예요.', '## 핵심
- 타입 매개변수는 함수 이름 뒤, 인터페이스·클래스 이름 뒤의 `<Type>`에 선언한다.
- 매개변수를 `Type[]`로 받으면 배열임이 보장되어 `.length`를 쓸 수 있고, 반환도 같은 원소 타입의 배열이 된다.
- 인터페이스에 매개변수를 둔 `GenericIdentityFn<Type>`은 쓸 때 `GenericIdentityFn<number>`처럼 타입을 정해야 한다.
- 기본값 `<T = HTMLDivElement>`를 주면 타입 인자를 생략할 수 있다.

## 순서
1. 호출하면 타입 인자를 정한다. 직접 적었으면 그것을, 아니면 넘긴 인자에서 추론한다. 추론할 후보가 없으면 기본값을 쓴다.
2. 정해진 타입이 `extends` 제약을 만족하는지 검사한다. `loggingIdentity(3)`은 `length`가 없어 오류다.
3. 그 타입으로 매개변수와 반환 타입을 채운다.

타입 인자가 먼저 정해져야 제약을 검사하고 반환 타입을 알 수 있으므로 이 순서로 읽으면 된다.

## 주의
- 본문에서 쓰려는 멤버가 있으면 제약으로 드러낸다. 제약 없이 `arg.length`를 쓰면 오류다.
- 기본값이 있는 타입 매개변수 뒤에 필수 매개변수를 둘 수 없고, 기본값은 제약을 만족해야 한다.', '## 설계 의도
제네릭은 ''여러 타입에 쓰기''와 ''타입 정보 지키기''를 함께 얻으려는 장치다. `any`로도 여러 타입을 받을 수 있지만 반환값이 입력 타입과의 연결을 잃는다. 그 대가로 컴파일러는 제약 없는 타입 매개변수를 어떤 타입이든 될 수 있는 값으로 다뤄, 본문에서 멤버 접근을 막는다.

## 다른 선택지
- 타입 매개변수를 호출 시그니처에 둘지(`<Type>(arg: Type) => Type`), 인터페이스에 둘지(`GenericIdentityFn<Type>`) 고른다. 앞은 호출할 때마다 타입이 정해지고, 뒤는 인터페이스를 쓰는 시점에 고정된다.
- 매개변수끼리 제약(`Key extends keyof Type`)을 걸면 `getProperty(x, "m")`처럼 없는 키를 컴파일 시점에 막는다.
- 인스턴스를 만드는 팩토리는 `create<Type>(c: { new (): Type }): Type`처럼 생성자 타입을 받는다.

## 위험
제네릭 클래스의 static 멤버는 타입 매개변수를 쓸 수 없고, 제네릭 enum·namespace는 만들 수 없다. 기본값은 제약을 만족해야 하므로 제약을 바꿀 때 기본값도 함께 확인한다.',
 '// any는 입력 타입과 출력 타입의 연결을 잃는다
function identityAny(arg: any): any {
  return arg;
}

// 제네릭: 호출한 쪽의 타입을 그대로 돌려준다
function identity<Type>(arg: Type): Type {
  return arg;
}
const a = identity<string>("hello"); // 직접 지정: string
const b = identity(42); // 인자에서 추론: number

// 제약: length가 있는 타입만 받는다
interface Lengthwise {
  length: number;
}
function loggingIdentity<Type extends Lengthwise>(arg: Type): Type {
  console.log(arg.length); // 제약 덕분에 쓸 수 있다
  return arg;
}
loggingIdentity("abc");
loggingIdentity({ length: 10, value: 3 });
// loggingIdentity(3); // 이렇게 쓰면 오류: number에는 length가 없다

// 타입 매개변수끼리 제약: 실제로 있는 키만 받는다
function getProperty<Type, Key extends keyof Type>(obj: Type, key: Key) {
  return obj[key];
}
const x = { a: 1, b: 2, c: 3 };
getProperty(x, "a");
// getProperty(x, "m"); // 오류: "m"은 x의 키가 아니다

// 제네릭 인터페이스: 응답 모양은 같고 데이터 타입만 다르다
interface ApiResponse<T> {
  success: boolean;
  data: T;
}
interface User {
  id: number;
  name: string;
}
const res: ApiResponse<User[]> = { success: true, data: [{ id: 1, name: "민지" }] };

// 제네릭 클래스
class Stack<Item> {
  private items: Item[] = [];
  push(item: Item) {
    this.items.push(item);
  }
  pop(): Item | undefined {
    return this.items.pop();
  }
}
const s = new Stack<number>();
s.push(1);

console.log(identityAny(1), a, b, res.data[0].name, s.pop());',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/2/generics.html'),

-- data/seed/concepts/typescript/tsconfig.md
('tsconfig.json 기본', 'typescript', 'JUNIOR',
 '`tsconfig.json`은 그 디렉터리가 TypeScript 프로젝트의 루트(root)임을 나타내고, 컴파일할 파일(`files`·`include`·`exclude`)과 컴파일러 옵션(`compilerOptions`)을 정하는 파일이다. `extends`에 다른 설정 파일 경로를 적으면 그 기반 설정(base)을 먼저 읽고 현재 파일의 값으로 덮어쓴다.',
 '`tsconfig.json`은 TypeScript에게 "이 폴더가 프로젝트예요, 이 파일들을 이런 규칙으로 변환해 주세요"라고 알려 주는 설정표예요. 프로젝트 맨 위 폴더에 둬요.', '`files`는 파일 허용 목록(allowlist), `include`는 포함할 파일 패턴, `exclude`는 `include`를 해석할 때 건너뛸 패턴이다. `compilerOptions`에 `outDir`·`noEmit` 같은 옵션을 적고, `extends`는 기반 설정 파일을 먼저 읽은 뒤 현재 값으로 덮는다.', '설정을 파일 하나로 모으고 `extends`로 공통 기반을 물려받게 해, 프로젝트 설정은 자기만의 선택에 집중하게 한다. 대신 상속 규칙(경로 기준·배열 덮어쓰기)을 모르면 의도와 다른 파일 목록이 만들어지기 쉽다.',
 '## 핵심
- `files`는 프로그램에 포함할 파일의 허용 목록(allowlist)이다. 목록의 파일을 하나라도 찾지 못하면 오류가 난다.
- `include`는 프로그램에 포함할 파일 이름·패턴 배열이고, `tsconfig.json`이 있는 디렉터리 기준으로 해석한다. `include`와 `exclude`는 와일드카드 문자로 glob 패턴을 만들 수 있다.
- `exclude`는 `include`를 해석할 때 건너뛸 패턴이다. 기본값은 `node_modules`·`bower_components`·`jspm_packages`와 `outDir`이다.
- `extends`는 상속할 다른 설정 파일 경로를 받아, 그 기반 파일(base)의 설정을 먼저 읽고 현재 파일의 값으로 덮는다.
- `compilerOptions`에는 `outDir`·`rootDir`·`sourceMap`·`noEmit` 같은 컴파일러 옵션을 적는다. `strict` 계열은 `typescript/strict-mode` 카드에서 다룬다.

## 주의
- `exclude`는 `include`가 찾는 파일만 바꾼다. 제외한 파일도 `import`·`types`·`/// <reference`·`files`로 들어오면 컴파일에 포함된다.
- `extends`로 상속하는 쪽에 `files`·`include`·`exclude`를 적으면 기반 설정의 값을 덮어쓴다.',
 '`tsconfig.json`은 요리 레시피 카드와 비슷해요. 어떤 재료(파일)를 쓸지, 어떤 방식으로 조리(변환)할지를 적어 두면, 누가 요리하든 같은 결과가 나와요. 이 파일이 있는 폴더가 TypeScript 프로젝트의 맨 위 폴더가 돼요. `include`에는 프로그램에 넣을 파일 패턴을, `exclude`에는 `include`가 찾은 파일 중 건너뛸 패턴을 적어요. `compilerOptions`에는 결과 `.js` 파일을 내보낼 폴더(`outDir`)나 소스맵 파일을 만들지(`sourceMap`) 같은 규칙을 적어요. `extends`에 다른 설정 파일 경로를 적으면 그 설정을 먼저 불러오고, 이 파일에 적은 값으로 덮어써요.

## 용어
- 컴파일: TypeScript 코드를 JavaScript 코드로 바꾸는 일이에요.
- tsc: TypeScript 컴파일러를 실행하는 명령이에요.
- 컴파일러 옵션: 어떻게 바꿀지 정하는 세부 규칙이에요.
- 패턴: `src/**/*`처럼 여러 파일을 한 번에 가리키는 표기예요.
- 상속: `extends`로 기반 설정(base)을 물려받고, 바꿀 값만 이 파일에 다시 적는 방식이에요.

## 언제 보나요
AI가 만든 Vue·React·Node 프로젝트의 맨 위 폴더에서 `tsconfig.json`, `tsconfig.app.json`, `tsconfig.node.json` 같은 파일을 보게 돼요.', '## 순서
1. `extends`가 있으면 기반 파일(base)의 설정을 먼저 읽고, 상속하는 파일의 값으로 덮는다. 설정 파일 안의 상대 경로는 그 경로가 적힌 설정 파일 기준으로 해석한다.
2. `files`와 `include`로 파일 목록을 만들고, `include` 결과에서 `exclude` 패턴을 뺀다.
3. 그 파일들이 `import`하는 파일도 프로그램(program)에 들어간다.

## 왜 이 순서인가
`exclude`가 2단계에서 `include` 결과에만 적용되므로, 3단계의 `import`로 들어온 파일은 막지 못한다. 테스트 파일을 빌드에서 완전히 빼려면 그 파일을 `import`하는 곳이 없는지도 확인한다.

## 자주 쓰는 compilerOptions
- `outDir`: `.js`(그리고 `.d.ts`·`.js.map`)를 내보낼 디렉터리. 원래 소스 파일의 디렉터리 구조는 그대로 유지된다.
- `rootDir`: 출력 디렉터리 구조의 기준. 어떤 파일이 컴파일되는지에는 영향을 주지 않는다.
- `noEmit`: JavaScript 소스 코드·소스맵·선언 파일 같은 컴파일러 결과물을 만들지 않는다. Babel·swc 같은 다른 도구가 변환을 맡고 TypeScript는 타입 검사와 에디터 지원만 할 때 쓴다.
- `module`: 모듈 시스템. 문서는 번들링할 코드에 `preserve`나 `esnext`를 권한다.', '## 설계 의도
플랫폼과 버전별 기준 설정(baseline)은 커뮤니티가 모은 `tsconfig/bases`에 있으니, 이를 물려받고 프로젝트 설정에는 자기만의 선택만 적는 편이 좋다. 대가는 상속 규칙을 알아야 결과를 예측할 수 있다는 점이다. 상속하는 쪽의 `files`·`include`·`exclude`는 기반 설정 값을 덮어쓰고, 최상위 속성 중 `references`만 상속에서 빠진다.

## 다른 선택지
- 파일 수가 적고 고정이면 `files` 허용 목록이, 디렉터리 단위로 늘어나면 `include` 패턴이 맞는다.
- Babel·swc 같은 다른 도구가 변환을 맡으면 `noEmit`을 켜고, TypeScript는 에디터 통합과 타입 검사 도구로만 쓸 수 있다.

## 위험
- 설정 파일끼리 순환하는 `extends`는 허용되지 않는다.
- `rootDir`는 `include`·`exclude`·`files`와 상호작용하지 않아서, 바꿔도 컴파일 대상은 줄지 않는다. 대상은 `include`·`exclude`·`files`로 정하는 편이 좋다.',
 '# 프로젝트 루트: tsconfig.base.json(공통) + tsconfig.json(이 프로젝트)
npx tsc                          # 입력 파일 없이: tsconfig.json을 찾아 쓴다
npx tsc -p tsconfig.build.json   # 다른 설정 파일을 직접 지정
npx tsc src/index.ts             # 입력 파일을 주면 tsconfig.json은 무시된다

{
  "compilerOptions": {
    "target": "ES2022",
    "module": "esnext",
    "sourceMap": true,
    "removeComments": true,
    "skipLibCheck": true
  }
}

{
  "extends": "./tsconfig.base.json",
  "compilerOptions": {
    "outDir": "dist",
    "rootDir": "src"
  },
  "include": ["src/**/*"],
  "exclude": ["**/*.spec.ts"]
}',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/tsconfig/'),

-- data/seed/concepts/typescript/type-assertion.md
('타입 단언과 non-null 단언 (as·!)', 'typescript', 'JUNIOR',
 '타입 단언(`as`)은 개발자가 컴파일러보다 값의 타입을 더 잘 알 때 그 타입으로 다루라고 알리는 문법이고, `!`는 값이 null·undefined가 아니라고 알린다. 둘 다 실행 중 검사가 없다.',
 '타입 단언은 TypeScript에게 "이건 내가 확인했으니 이 타입이라고 믿어 줘"라고 말하는 거예요. 실제로 다시 확인하는 장치는 없어서, 틀리게 말해도 경고 없이 넘어가요.', '`value as Type`(또는 `<Type>value`)으로 값을 특정 타입으로 다루게 하고, `x!`로 `null`·`undefined`를 타입에서 뺀다. `as const`는 속성을 리터럴 타입으로 고정한다.', '단언은 컴파일러가 알 수 없는 사실(DOM 요소의 실제 종류 등)을 개발자가 보증하는 탈출구다. 실행 중 검사가 없으므로 그 보증이 틀리면 타입 안전성도 함께 잃는다.',
 '## 핵심
- `document.getElementById("main_canvas") as HTMLCanvasElement`처럼 더 구체적인 타입으로 다루게 한다.
- 꺾쇠 형식 `<HTMLCanvasElement>expr`도 같지만 `.tsx` 파일에서는 쓸 수 없다.
- 단언은 더 구체적이거나 덜 구체적인 타입으로만 가능하다. `"hello" as number`는 오류다.
- 후위 `x!`는 확인 없이 `null`·`undefined`를 타입에서 빼는 non-null 단언이다.
- `as const`는 객체 속성들을 리터럴 타입으로 고정한다.

## 주의
- 단언은 컴파일할 때 지워지고 실행 중 검사가 없다. 틀린 단언이어도 예외나 `null`이 생기지 않는다.
- `as any as T`처럼 두 번 단언하면 단언 규칙까지 우회하게 된다. 이런 코드를 보면 정말 필요한 곳인지 확인한다.
- `!`도 실행 중 효과가 없으므로, 값이 null일 수 없다고 확실할 때만 쓴다.',
 '타입 단언은 상자의 이름표를 손으로 고쳐 붙이는 것과 같아요. 상자에 ''물건''이라고만 적혀 있을 때, 열어 본 사람이 ''이건 컵''이라고 고쳐 적으면 다들 컵으로 믿죠. 하지만 아무도 다시 열어 보지 않아서, 잘못 적으면 그 실수가 그대로 남아요.

## 용어
- 타입 단언(`as`): ''이 값을 이 타입으로 봐 줘''라고 알리는 문법이에요. `값 as 타입`으로 써요.
- non-null 단언(`!`): 값 뒤에 붙여 ''이건 `null`·`undefined`가 아니야''라고 알리는 표시예요.
- `as const`: 값을 ''그 값 그대로''의 타입으로 고정해요.
- 런타임: 코드가 실제로 실행되는 때예요. 단언은 이때 아무 일도 하지 않아요.

## 언제 보나요
AI가 만든 코드에서 `document.getElementById("app") as HTMLDivElement`나 `user!.name`처럼 쓴 곳을 보게 돼요. 빨간 줄(타입 오류)을 빨리 없애려고 붙인 경우도 있으니, 정말 그 타입이 맞는지 한 번 더 확인해요.', '## 핵심
- `expr as T`는 `T`가 원래 타입보다 더 구체적이거나 덜 구체적일 때만 허용된다. 관계없는 타입(`"hello" as number`)은 오류다.
- 이 규칙이 너무 엄격하면 `expr as any as T` 또는 `expr as unknown as T`로 두 번 단언할 수 있다.
- `x!`는 `null`·`undefined`를 확인 없이 타입에서 뺀다.
- 리터럴 추론: `const req = { method: "GET" }`의 `req.method`는 `string`이라 `"GET" | "POST"` 매개변수에 넘기면 오류다. 객체에 `as const`를 붙이거나 `req.method as "GET"`으로 고친다.

## 순서
1. 컴파일러가 값의 타입을 정한다 (`getElementById`는 어떤 `HTMLElement`라는 것까지만 안다).
2. 단언이 그 타입을 개발자가 적은 타입으로 바꾼다. 이때 더 구체적이거나 덜 구체적인 관계인지만 본다.
3. JS로 내보낼 때 단언은 지워진다. 실행 중에는 아무 검사도 하지 않는다.

검사가 2단계에서 끝나고 3단계에서 사라지므로, 단언이 틀려도 예외가 나지 않고 잘못된 값이 다음 코드로 흘러간다.

## 주의
- `as any`는 그 값의 타입 검사를 꺼 버린다. 오류를 없애려고 붙였다면 원래 타입 문제를 먼저 본다.
- `!`는 `strictNullChecks`가 켜진 코드에서 null 확인을 생략하는 용도다. `if (x === null)` 같은 확인으로 좁힐 수 있으면 그쪽이 안전하다.', '## 설계 의도
단언은 컴파일러가 알 수 없는 정보를 개발자가 보증하게 하는 탈출구다. id로 찾은 DOM 요소처럼 TypeScript는 `HTMLElement`까지만 알지만 개발자는 `HTMLCanvasElement`임을 아는 경우를 위해 있다. 실행 중 검사를 넣지 않고 컴파일 때 지우는 방식이므로, 보증이 틀리면 그 책임은 전부 코드에 남는다.

## 다른 선택지
- null 가능성은 `!` 대신 `if (x === null)` 같은 좁히기로 처리할 수 있다. 확인 코드가 실제로 실행되므로 틀린 가정이 드러난다.
- 리터럴 타입이 필요하면 `as const`로 객체 전체를 고정하거나, 속성 하나만 `"GET" as "GET"`으로 단언한다.
- 관계없는 타입 사이의 단언 금지 규칙은 명백한 실수를 막는 장치다. `as unknown as T`로 이를 넘으면 그 장치도 사라진다.

## 위험
`as`와 `!`가 쌓인 코드는 타입 검사를 통과해도 실제 값과 타입이 어긋나 있을 수 있다. 특히 `strictNullChecks`를 켠 뒤 생긴 오류를 `!`로 일괄 처리하면, 켜서 얻으려던 null 검사가 사라진다.',
 '// 1) as: 컴파일러는 어떤 HTMLElement라는 것까지만 안다
const canvas = document.getElementById("main_canvas") as HTMLCanvasElement;
// 꺾쇠 형식도 같다 (.tsx 파일에서는 쓸 수 없다)
const canvas2 = <HTMLCanvasElement>document.getElementById("main_canvas");

// 단언은 실행 중에 검사하지 않는다. 요소가 없거나 다른 종류여도 예외가 나지 않는다
console.log(canvas, canvas2);

// 관계없는 타입으로는 단언할 수 없다
// const n = "hello" as number; // 이렇게 쓰면 오류
// 이중 단언은 이 규칙을 넘는다 (꼭 필요한지 먼저 의심한다)
const forced = "hello" as unknown as number;

// 2) non-null 단언 !: 확인 없이 null·undefined를 타입에서 뺀다
function riskyLength(x?: string | null) {
  return x!.length;
}

// 더 안전한 모양: 확인한 뒤 쓴다
function safeLength(x?: string | null) {
  if (x === null || x === undefined) {
    return 0;
  }
  return x.length;
}

// 3) as const: 리터럴 타입으로 고정
declare function handleRequest(url: string, method: "GET" | "POST"): void;

const req = { url: "https://example.com", method: "GET" } as const;
handleRequest(req.url, req.method);

const req2 = { url: "https://example.com", method: "GET" };
// handleRequest(req2.url, req2.method); // 오류: string은 "GET" | "POST"에 넣을 수 없다
handleRequest(req2.url, req2.method as "GET");

console.log(forced, riskyLength("ab"), safeLength(null));',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/2/everyday-types.html'),

-- data/seed/concepts/typescript/unknown-never.md
('any·unknown·never', 'typescript', 'JUNIOR',
 '`unknown`은 `any`처럼 어떤 값이든 나타내지만 그 값으로 아무것도 할 수 없게 해 더 안전하고, `never`는 예외를 던지거나 프로그램을 끝내는 함수, 또는 유니언에 남은 타입이 없는 상태를 나타낸다.',
 '`unknown`은 무엇이든 담기지만 확인하기 전엔 꺼내 쓸 수 없는 상자, `never`는 절대 값이 나오지 않는 자리라고 생각하면 쉬워요. 그래서 `unknown`은 `any`보다 안전해요.', '`any`는 모든 연산을 허용하고, `unknown`은 `typeof` 등으로 좁혀야 쓸 수 있으며, `never`는 `throw`만 하는 함수의 반환 타입이나 좁히기로 남은 경우가 없을 때의 타입이다.', '`unknown`은 `any`처럼 무엇이든 받으면서 사용 지점에 확인을 강제해, 검사가 꺼지는 범위를 경계 안에 가둔다. `never`는 ''도달할 수 없음''을 타입으로 표현한다.',
 '## 핵심
- `any`: 매개변수 타입을 적지 않으면 암묵적으로 `any`가 된다. `firstElement(arr: any[])`처럼 쓰면 반환 타입도 `any`라, 배열 요소의 타입을 돌려주는 편보다 못하다.
- `unknown`: `any`처럼 어떤 값이든 담을 수 있지만, 좁히기 전에는 그 값으로 아무것도 할 수 없다.
- `never`: 항상 예외를 던지는 함수처럼 정상적으로 반환하지 않는 함수의 반환 타입이다. 좁히기로 유니언에 남은 타입이 없을 때도 나타난다.
- `void`는 반환값이 없는 함수의 추론된 반환 타입이고, TypeScript에서 `undefined`와 다른 타입이다.

## 주의
- 파싱 결과처럼 타입을 알 수 없는 값은 `safeParse(s: string): unknown`처럼 `unknown`으로 돌려주는 편이 `any`보다 안전하다.
- AI 코드에서 `unknown` 값을 `as any`로 바꿔 쓴 곳이 보이면, 값을 먼저 확인하는 코드로 고쳐 보자.
- 전역 `Function` 타입은 호출 결과가 `any`라 피하는 것이 좋다. 함수를 받기만 한다면 `() => void`가 더 안전하다.',
 '세 타입은 택배를 받는 태도에 비유해 볼 수 있어요. `any`는 상자를 열어 보지 않고 바로 쓰는 태도, `unknown`은 열어서 확인한 뒤 쓰는 태도에 가깝다고 생각하면 쉬워요. `never`는 ''이 주소로는 택배가 오지 않는다''는 표시쯤으로 떠올리면 돼요.

## 용어
- `any`: 매개변수 타입을 적지 않으면 저절로 붙는 타입이에요. `unknown`보다 덜 안전해요.
- `unknown`: 무엇이든 담을 수 있지만, 확인하기 전에는 쓸 수 없는 타입이에요.
- `never`: 값이 있을 수 없는 자리의 타입이에요. 항상 에러를 던지는 함수가 대표적이에요.
- `void`: 돌려주는 값이 없는 함수의 반환 타입이에요.

## 언제 보나요
AI가 만든 코드에서 `data: any`, `function parse(s: string): unknown`, `function fail(msg: string): never` 같은 표기가 보이면 각 타입이 무엇을 뜻하는지 떠올려 보세요. `fail`처럼 `never`를 돌려주는 함수는 예외를 던지거나 프로그램을 끝내요.', '## 핵심
- `f1(a: any)`와 `f2(a: unknown)`은 둘 다 어떤 값이든 받지만, `unknown`인 `a`로는 아무 연산도 할 수 없다.
- `unknown`을 돌려주는 함수(`safeParse(s: string): unknown`)는 호출한 쪽이 값을 확인하게 만든다.
- `never`를 반환하는 `fail(msg)`는 항상 `throw`한다.
- 특수 타입 `object`는 원시 타입(`string`·`number`·`null` 등)이 아닌 모든 값을 가리킨다. 빈 객체 타입 `{}`와도, 전역 `Object`와도 다르며 `Object`는 쓸 일이 거의 없다.

## 순서
1. `safeParse(s: string): unknown`처럼 `unknown`을 돌려주는 함수를 호출한다.
2. 돌려받은 값으로는 확인하기 전에 아무 연산도 할 수 없다.
3. `string | number`를 둘 다 처리한 뒤의 마지막 `else`처럼 남은 경우가 없으면 값의 타입은 `never`가 된다.

확인을 먼저 하게 만드는 것이 `unknown`의 목적이라, 검사 없이 연산부터 쓰는 순서는 컴파일 단계에서 막힌다.

## 주의
- `void`와 `undefined`는 다른 타입으로 취급된다.
- 콜백을 `Function` 타입으로 받으면 호출 결과가 `any`가 된다. 호출 없이 받기만 하면 `() => void`를 쓴다.', '## 설계 의도
`any`와 `unknown`은 둘 다 무엇이든 받는 타입이지만, `any`는 검사를 끄고 `unknown`은 검사를 사용 지점으로 미룬다. 그래서 `unknown`은 아무 값이나 받는 함수 타입을 표현할 때 쓸모가 있다.

## 다른 선택지
- 함수 값을 받을 때 전역 `Function`은 호출 결과가 `any`라 타입이 없다. 받기만 한다면 `() => void`가 더 안전하다.
- 반환값이 없는 함수는 `void`, 정상적으로 끝나지 않는 함수는 `never`로 구분한다.

## 위험
`firstElement2<Type extends any[]>(arr: Type)`처럼 쓰면 `arr[0]`을 제약 타입으로 풀어 추론된 반환 타입이 `any`가 되므로, 반환 타입이 `Type`으로 추론되는 `firstElement1` 방식이 낫다. `never`가 예상하지 못한 곳에 나타나면 좁히기 과정에서 모든 경우가 이미 제거됐다는 뜻이므로 분기 조건을 다시 본다.',
 '// any: 무엇이든 허용 → 없는 메서드 호출도 검사하지 않는다
function f1(a: any) {
  a.b(); // 통과
}

// unknown: 무엇이든 받지만, 좁히기 전에는 아무것도 못 한다
function f2(a: unknown) {
  // a.b(); // 이렇게 쓰면 오류: ''a''는 unknown 타입이다
  if (typeof a === "string") {
    console.log(a.toUpperCase());
  }
}

// 외부 입력을 unknown으로 돌려주면 호출하는 쪽이 확인하게 된다
function safeParse(s: string): unknown {
  return JSON.parse(s);
}

interface User {
  id: number;
  name: string;
}

// 속성이 있는지만 보면 {"id":"x","name":null}도 통과하므로 각 속성의 타입까지 확인한다
function isUser(v: unknown): v is User {
  if (typeof v !== "object" || v === null) return false;
  return "id" in v && typeof v.id === "number" && "name" in v && typeof v.name === "string";
}

const data = safeParse(''{"id":1,"name":"민지"}'');
if (isUser(data)) {
  console.log(data.name);
}

// never: 정상적으로 끝나지 않는 함수의 반환 타입
function fail(msg: string): never {
  throw new Error(msg);
}

// never: 좁히기로 남은 경우가 없을 때
function show(x: string | number) {
  if (typeof x === "string") {
    return x.length;
  } else if (typeof x === "number") {
    return x.toFixed(1);
  } else {
    return fail(`예상 못 한 값: ${x}`); // 여기서 x는 never
  }
}

// void: 반환값이 없는 함수. 함수를 받기만 할 때는 Function 대신 () => void
function runLater(cb: () => void): void {
  setTimeout(cb, 0);
}

f1({ b: () => {} });
f2("ts");
runLater(() => console.log(show("abc")));',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/2/functions.html'),

-- data/seed/concepts/typescript/utility-types.md
('유틸리티 타입 (Partial·Pick·Omit)', 'typescript', 'JUNIOR',
 '유틸리티 타입은 기존 타입을 변환해 새 타입을 만드는 TypeScript 내장 제네릭 타입이다. `Partial<Todo>`는 모든 속성을 선택으로 바꾸고, `Pick<Todo, "title" | "completed">`는 고른 속성만 남긴 미리보기 타입을 만든다.',
 '유틸리티 타입은 이미 있는 타입을 복사해 조금 고친 새 타입을 만들어 주는 도구예요. `Partial`은 모든 칸을 선택 사항으로, `Omit`은 고른 칸을 뺀 나머지로 바꿔 줘요.', '`Partial<Todo>`·`Required`·`Pick<Todo, "title">`·`Omit<Todo, "description">`·`Readonly`·`Record<K, V>`·`ReturnType` 같은 내장 제네릭으로 기존 타입에서 새 타입을 만든다.', '흔한 타입 변환을 전역에서 바로 쓸 수 있는 내장 제네릭으로 제공한다. `Readonly<Type>`처럼 얼린 객체에 재대입하는 실행 시점 실패를 타입으로 표현하는 데도 쓴다.',
 '## 핵심
- `Partial<T>`: 모든 속성을 선택으로 만든다. `updateTodo`의 `fieldsToUpdate: Partial<Todo>`처럼 주어진 타입의 모든 부분 집합을 받는 인자에 쓴다.
- `Required<T>`: 모든 속성을 필수로 만든다 (`Partial`의 반대).
- `Pick<T, K>`는 고른 키만 남기고, `Omit<T, K>`는 고른 키를 뺀 나머지를 남긴다.
- `Readonly<T>`는 모든 속성을 읽기 전용으로, `Record<K, V>`는 키 `K`와 값 `V`로 된 객체 타입을 만든다.
- 함수 타입에서 `ReturnType<F>`는 반환 타입을, `Parameters<F>`는 매개변수 타입 튜플을 꺼낸다.

## 주의
- `Partial<T>`는 필수 필드가 빠진 객체도 통과시킨다. AI 코드에서 새 객체를 만드는 입력에 `Partial`이 쓰였다면 필수 필드가 빠져도 되는지 확인하자.
- 오버로드된 함수에 `ReturnType`·`Parameters`를 쓰면 마지막 시그니처 기준으로 계산된다.',
 '유틸리티 타입은 문서 양식의 ''복사해서 고치기''에 비유해 볼 수 있어요. 회원 정보 양식이 있을 때 수정 화면용 양식을 처음부터 새로 만들지 않고, 원래 양식을 복사해 ''모든 칸을 비워 둬도 됨''으로 설정만 바꾸는 것과 비슷하다고 생각하면 돼요.

## 용어
- `Partial<T>`: 모든 칸을 ''안 채워도 됨''으로 바꾼 타입이에요.
- `Pick<T, 키>`: 고른 칸만 남긴 타입이에요.
- `Omit<T, 키>`: 고른 칸만 뺀 타입이에요.
- `Readonly<T>`: 모든 칸을 ''고칠 수 없음''으로 바꾼 타입이에요.
- 꺾쇠 `< >`: `Partial<Type>`의 `Type`처럼 바탕이 될 원래 타입을 넣는 자리예요.

## 언제 보나요
AI가 만든 코드에서 `Partial<Todo>`나 `Pick<Todo, "title" | "completed">` 같은 표기가 보이면, 꺾쇠 안의 원래 타입부터 찾아 읽어 보세요. 예를 들어 `Pick<Todo, "title" | "completed">`는 `Todo`에서 `title`과 `completed`만 남긴 타입이에요.', '## 핵심
- `updateTodo(todo: Todo, fieldsToUpdate: Partial<Todo>)`는 `{ ...todo, ...fieldsToUpdate }`로 두 객체를 펼쳐 합친다. 그래서 `updateTodo(todo1, { description: "throw out trash" })`처럼 `description`만 넘겨도 된다.
- `Pick<Todo, "title" | "completed">`는 두 키만, `Omit<Todo, "description">`은 그 키를 뺀 나머지를 남긴다.
- `Record<CatName, CatInfo>`는 `CatName` 유니언의 키마다 `CatInfo` 값을 갖는 객체 타입이다.
- 유니언에서 `Exclude<"a" | "b" | "c", "a">`는 `"a"`를 빼 `"b" | "c"`가 되고, `Extract`는 대입 가능한 멤버만 남기며, `NonNullable`은 `null`·`undefined`를 뺀다.
- `Awaited<Promise<Promise<number>>>`는 Promise를 재귀로 벗겨 `number`가 된다.

## 순서
1. `interface Todo { title; description; completed }`처럼 바탕 타입을 정의한다.
2. `type TodoPreview = Pick<Todo, "title" | "completed">;`처럼 유틸리티 타입에 바탕 타입과 키를 넘겨 새 타입을 만든다.
3. `const todo: TodoPreview`에는 고른 속성 `title`·`completed`만 적으면 된다.

같은 필드 목록을 여러 타입에 손으로 다시 적기보다, 바탕 타입 하나에서 만들어 쓰는 편이 고치기 쉽다.

## 주의
- `Readonly<Todo>`의 `title`에 다시 대입하면 컴파일 오류(2540)가 난다.
- `ReturnType`·`Parameters`는 오버로드된 함수에서 마지막 시그니처를 쓴다.', '## 설계 의도
유틸리티 타입은 흔한 타입 변환을 이름 붙은 제네릭으로 묶어 둔 것이다. 이 타입들은 전역에서 바로 쓸 수 있게 제공된다. `ThisType<Type>`처럼 변환된 타입을 돌려주지 않고 `this` 타입의 표시로만 쓰이는 것도 있으며, 이것은 `noImplicitThis`를 켜야 쓸 수 있다.

## 다른 선택지
- `Pick`은 남길 키를, `Omit`은 뺄 키를 적으며 문서도 둘을 서로 반대라고 설명한다. 키는 문자열 리터럴이나 그 유니언으로 준다.
- `Readonly<T>`는 대입을 컴파일 단계에서 막는다. 문서는 `Object.freeze`의 시그니처를 `freeze<Type>(obj: Type): Readonly<Type>`로 보여 주며, 얼린 객체에 재대입하는 실행 시점 실패를 타입으로 표현한다고 설명한다.
- 판별 유니언에서 멤버를 고를 때는 `Extract<Shape, { kind: "circle" }>`, 뺄 때는 `Exclude`를 쓴다.

## 위험
`Partial<T>`는 모든 속성을 선택으로 만들어 필수 필드가 빠진 객체도 통과시킨다. 필수 여부를 되돌려 검사하려면 `Required<T>`를 쓰고, 이때 빠진 속성은 필수인데 없다는 오류(2741)로 드러난다.',
 'interface Todo {
  id: number;
  title: string;
  description: string;
  completed: boolean;
}

// Partial: 바꿀 필드만 받는다
function updateTodo(todo: Todo, fieldsToUpdate: Partial<Todo>): Todo {
  return { ...todo, ...fieldsToUpdate };
}

// Pick: 목록 화면에 필요한 필드만
type TodoPreview = Pick<Todo, "id" | "title" | "completed">;

// Omit: 서버가 정하는 id를 뺀 생성 입력
type TodoCreate = Omit<Todo, "id">;

// Readonly: 재대입을 막는다
const saved: Readonly<Todo> = {
  id: 1,
  title: "타입 공부",
  description: "유틸리티 타입 정리",
  completed: false,
};
// saved.title = "다른 제목"; // 이렇게 쓰면 오류: 읽기 전용 속성

// Record: 정해진 키마다 같은 모양의 값
type Status = "todo" | "doing" | "done";
const labels: Record<Status, string> = { todo: "할 일", doing: "진행 중", done: "완료" };

// ReturnType·Parameters: 함수 타입에서 꺼내기
function createTodo(input: TodoCreate): Todo {
  return { id: Date.now(), ...input };
}
type Created = ReturnType<typeof createTodo>; // Todo
type CreateArgs = Parameters<typeof createTodo>; // [input: TodoCreate]

const draft: TodoCreate = { title: "복습", description: "퀴즈 풀기", completed: false };
const args: CreateArgs = [draft];
const created: Created = createTodo(...args);
const updated = updateTodo(created, { completed: true });
const preview: TodoPreview = { id: updated.id, title: updated.title, completed: updated.completed };
console.log(saved.title, labels.done, preview);',
 'PUBLISHED', 'SEED', 'https://www.typescriptlang.org/docs/handbook/utility-types.html'),

-- ───────────── react ─────────────

-- data/seed/concepts/react/conditional-rendering.md
('조건부 렌더링', 'react', 'BEGINNER',
 '조건부 렌더링은 조건에 따라 다른 JSX를 보여 주거나 빼는 방법이다. React는 따로 문법을 두지 않고 `if`, 삼항 연산자 `? :`, 논리 AND `&&` 같은 JavaScript 문법으로 분기한다.',
 '조건부 렌더링은 "챙긴 물건에는 체크 표시, 안 챙긴 물건은 그냥 이름만"처럼 조건에 따라 화면에 보여 줄 것을 바꾸는 방법이에요. 평소 쓰는 JavaScript의 if나 연산자로 골라요.', '`if`와 `return`, `cond ? <A /> : <B />`, `cond && <A />`, `null` 반환으로 조건에 따라 JSX를 고르거나 뺀다. `&&` 왼쪽이 숫자 0이면 0이 그대로 화면에 그려진다.', 'React는 조건 분기를 JavaScript 제어 흐름에 맡겨, 변수와 함수로 마크업을 정리할 수 있게 했다. 대신 쓰는 방법이 여러 가지라 짧은 연산자를 겹쳐 쓰면 마크업이 지저분해지기 쉽다.',
 '## 핵심
- `if`문과 `return`으로 조건마다 다른 JSX 트리를 돌려줄 수 있다.
- 아무것도 그리지 않으려면 컴포넌트에서 `null`을 반환한다. 다만 이 컴포넌트를 쓰는 개발자를 놀라게 할 수 있어서, 보통은 부모 JSX에서 그 컴포넌트를 넣거나 빼는 편을 고른다.
- `{cond ? <A /> : <B />}`는 조건이 참이면 `<A />`, 거짓이면 `<B />`를 그린다.
- `{cond && <A />}`는 조건이 참이면 `<A />`, 거짓이면 아무것도 그리지 않는다. React는 `false`를 `null`·`undefined`처럼 JSX 트리의 빈자리로 본다.
- 분기가 길어지면 `let` 변수에 JSX를 먼저 담고 `{content}`처럼 중괄호로 넣는다.

## 주의
- `&&` 왼쪽에 숫자를 그대로 두면 안 된다. 왼쪽이 `0`이면 식 전체가 `0`이 되어 화면에 0이 그려진다. `count > 0 && ...`처럼 왼쪽을 불리언으로 만들어 쓴다.
- 삼항을 겹겹이 중첩하면 읽기 어려워진다. 자식 컴포넌트로 빼거나 `if`와 변수로 바꾸기를 권한다.',
 '여행 짐 목록을 떠올려 보세요. 이미 챙긴 물건 옆에는 ✅를 붙이고, 아직 안 챙긴 물건은 이름만 적어요. 이렇게 상황에 따라 화면에 다른 내용을 보여 주는 것이 조건부 렌더링이에요.

React에는 조건 분기를 위한 특별한 문법이 없어요. 컴포넌트는 JavaScript 함수이기 때문에 `if`문, `? :`, `&&`를 그대로 써서 어떤 JSX를 돌려줄지 골라요. 아무것도 보여 주고 싶지 않으면 `null`을 돌려주면 돼요.

한 가지 조심할 점이 있어요. `{count && <p>새 메시지</p>}`에서 `count`가 0이면 화면에 숫자 0이 나타나요. `{count > 0 && ...}`처럼 참·거짓으로 바꿔서 쓰면 안전해요.

## 용어
- JSX: JavaScript 안에서 HTML처럼 화면 구조를 적는 문법이에요.
- 삼항 연산자: `조건 ? 참일 때 : 거짓일 때` 모양의 짧은 if/else예요.
- `&&`(논리 AND): 왼쪽이 참이면 오른쪽 값을, 아니면 왼쪽 값을 그대로 돌려주는 연산자예요.
- `null`: "아무것도 없음"을 뜻하는 값이에요. 컴포넌트가 돌려주면 그 자리에 아무것도 그려지지 않아요.

로그인했는지에 따라 버튼을 바꾸거나, 목록이 비었을 때 안내 문구를 보여 주는 코드에서 만나게 돼요.', '## 핵심
- `if (isPacked) { return <li>{name} ✅</li>; } return <li>{name}</li>;`처럼 `if`와 `return`으로 컴포넌트 전체를 분기할 수 있다.
- 일부만 다르면 `{isPacked ? name + '' ✅'' : name}`처럼 JSX 안에 삼항을 넣는다. `className`을 두 곳에서 고쳐야 하는 중복이 줄어든다.
- `let content = name;`으로 기본값을 두고 `if`에서 다시 대입한 뒤 `{content}`로 넣는 방식은 글자뿐 아니라 임의의 JSX에도 쓸 수 있다.

## 순서
- `&&` 식은 먼저 왼쪽을 불리언으로 바꿔 조건을 검사한다.
- 왼쪽이 참이면 식의 값은 오른쪽 JSX가 된다. 왼쪽이 `false`이면 식 전체가 `false`가 되고(왼쪽이 `0`이면 아래처럼 `0` 그대로), React는 `false`를 `null`·`undefined`와 같은 빈자리로 보고 아무것도 그리지 않는다.
- 왼쪽이 `0`이면 식의 값이 `0` 자체가 된다. `0`은 빈자리가 아니라 숫자라서 React는 0을 그린다. 그래서 `messageCount > 0 && ...`처럼 왼쪽을 불리언으로 만든다.

## 주의
- `if`로 다른 `<li>`를 돌려주는 코드와 삼항을 쓰는 코드는 서로 다른 "인스턴스"를 만들지 않는다. JSX 요소는 상태를 가지지 않는 가벼운 설명(청사진)이라 두 코드는 완전히 같다.
- 중첩된 조건 마크업이 많아지면 자식 컴포넌트로 추출하기를 권한다.', 'React는 조건 분기를 템플릿 전용 문법 대신 JavaScript의 `if`·`return`·연산자에 맡겼다. 마크업도 코드의 일부이므로 복잡한 표현식은 변수와 함수로 정리할 수 있다는 것이 문서의 설명이다.

방법을 고르는 기준은 이렇다. 컴포넌트 전체가 달라지면 `if`와 `return`, 작은 차이는 삼항, 보이거나 안 보이기만 하면 `&&`가 어울린다. 짧은 연산자가 오히려 코드를 읽기 어렵게 만들면 `if`와 `let` 변수로 돌아간다. 문서도 이런 단축 표현은 흔하지만 반드시 써야 하는 것은 아니라고 말한다.

분기 방식에 따라 상태가 어떻게 유지되는지는 문서의 "Preserving and Resetting State"가 다룬다.',
 '// Adapted from https://react.dev/learn/conditional-rendering (CC BY 4.0)
function Item({ name, isPacked, isHidden }) {
  // 1) 아무것도 그리지 않을 때는 null을 반환한다
  if (isHidden) {
    return null;
  }
  // 2) 기본값을 변수에 두고 조건에 맞으면 다른 JSX로 바꾼다
  let content = name;
  if (isPacked) {
    content = <del>{name + '' ✅''}</del>;
  }
  return <li className="item">{content}</li>;
}

function Inbox({ messageCount }) {
  return (
    <div>
      {/* 이렇게 쓰면 0일 때 화면에 0이 보인다: {messageCount && <p>새 메시지</p>} */}
      {messageCount > 0 && <p>새 메시지 {messageCount}개</p>}
      {/* 3) 삼항: 참이면 앞, 거짓이면 뒤를 그린다 */}
      {messageCount > 0 ? <button>모두 읽기</button> : <span>새 메시지 없음</span>}
    </div>
  );
}

export default function PackingList() {
  return (
    <section>
      <Inbox messageCount={0} />
      <ul>
        <Item name="우주복" isPacked={true} isHidden={false} />
        <Item name="헬멧" isPacked={false} isHidden={false} />
        <Item name="지난 메모" isPacked={true} isHidden={true} />
      </ul>
    </section>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/learn/conditional-rendering'),

-- data/seed/concepts/react/controlled-input.md
('이벤트 처리와 제어 입력', 'react', 'BEGINNER',
 '제어 입력은 `<input>`의 값을 state가 정하고 `onChange`에서 그 state를 고치는 방식이다. 입력값을 화면 어디서나 쓰고 검증하기 쉬워지며, 폼 제출은 `onSubmit`에서 처리한다.',
 '입력창의 글자를 React state가 붙잡고 있는 방식을 제어 입력이라고 해요. 사용자가 한 글자 칠 때마다 `onChange`가 state를 고치고, 화면은 그 state를 그대로 보여 줘요.', '`value`(또는 `checked`)로 state를 넘기고 `onChange`에서 `e.target.value`(또는 `e.target.checked`)로 동기 갱신한다. 비제어 입력은 `defaultValue`를 쓰고, 한 입력이 두 방식을 오가면 안 된다.', '제어 입력은 입력값의 주인을 state 하나로 모아 검증과 표시를 일관되게 한다. 대신 키를 누를 때마다 다시 렌더링되므로, 큰 트리 아래에 두면 타이핑이 느려질 수 있다.',
 '## 핵심
- 텍스트 입력은 `value={text}`와 `onChange={e => setText(e.target.value)}`를 짝으로 쓴다.
- 체크박스·라디오는 `checked`와 `e.target.checked`를 쓴다. `value`가 아니다.
- 초기값만 주고 브라우저에 맡기려면(비제어 입력) `defaultValue`·`defaultChecked`를 쓴다.
- `<form onSubmit>`에서 `e.preventDefault()`로 새로고침을 막고, `new FormData(e.target)`로 `name`별 값을 읽을 수 있다.

## 주의
- `value`만 주고 `onChange`를 빼면 입력이 읽기 전용이 되어 글자를 칠 수 없다. 콘솔에도 경고가 뜬다. 의도한 것이면 `readOnly`를 붙인다.
- API 응답처럼 처음에 `null`·`undefined`일 수 있는 값을 `value`에 넣지 않는다. 비제어에서 제어로 바뀐다는 경고가 난다. `useState('''')`로 시작하거나 `value={v ?? ''''}`로 넘긴다.
- `onChange`에서 `toUpperCase()`로 바꾸거나 `setTimeout`으로 늦게 갱신하면 커서가 맨 앞으로 튄다. `e.target.value`를 그대로 동기적으로 넣는다.
- 컴포넌트 함수 안에 다른 컴포넌트를 정의하면 입력이 매번 새로 만들어져 커서가 튄다.',
 '입력창을 받아쓰기에 비유해 볼게요. 사용자가 글자를 치면 React가 그 글자를 공책(state)에 받아 적고, 입력창은 공책에 적힌 내용만 보여 줘요. 공책에 안 적으면 입력창도 바뀌지 않아요. 그래서 `value`만 주고 받아 적는 `onChange`를 빼면 글자가 안 쳐져요.

이렇게 state가 입력값을 정하는 입력을 제어 입력이라고 해요. 반대로 처음 값만 정해 주고 이후는 브라우저에 맡기는 입력은 비제어 입력이에요.

Vue의 `v-model`이 하던 일을 React에서는 `value`와 `onChange` 두 개로 직접 연결한다고 보면 돼요.

## 용어
- 이벤트 핸들러: 클릭이나 입력 같은 사용자 행동이 일어날 때 실행되는 함수예요. `onChange`, `onSubmit`처럼 `on`으로 시작해요.
- `e.target.value`: 이벤트가 일어난 입력창에 지금 들어 있는 글자예요.
- 제어 입력: `value`를 state로 넘겨, React가 값을 정하는 입력창이에요.

로그인 폼, 검색창, 글쓰기 화면처럼 사용자가 무언가를 입력하는 곳이면 AI가 만든 코드에서 거의 항상 보게 돼요.', '## 핵심
- 문자열 `value`를 받은 텍스트 입력, 불리언 `checked`를 받은 체크박스는 제어 입력으로 취급된다. React는 입력이 항상 그 값을 보여 주도록 강제한다.
- `onChange`는 키 입력마다 바로 실행되며 브라우저의 `input` 이벤트처럼 동작한다. React에서는 `onInput`보다 `onChange`가 관용적이다.
- 폼의 `<button>`은 `type`이 없으면 제출 버튼이 된다. 제출하지 않을 버튼은 `type="button"`을 단다.

## 순서
- 키 입력 → `onChange(e)` → `setText(e.target.value)` → 다시 렌더링 → 입력이 새 `value`를 표시한다.
- 갱신은 핸들러 안에서 동기적으로 해야 한다. state를 고치지 않으면 React가 키 입력마다 입력을 원래 `value`로 되돌리고, 늦게 고치면 커서가 맨 앞으로 튄다.
- 제출은 `onSubmit` → `e.preventDefault()`(기본은 현재 URL로 보내고 새로고침) → state나 `FormData`로 값 사용 순이다.

## 주의
- 한 입력이 생명주기 동안 제어와 비제어를 오가면 안 된다. `value`는 처음부터 끝까지 문자열이어야 한다.
- `type="number"`라도 state는 문자열로 받고, 계산할 때 `Number(age)`로 바꾼다.
- 입력마다 key가 바뀌거나 렌더링마다 state가 초기화되면 입력이 다시 마운트되어 커서가 튄다.', '제어 입력과 비제어 입력은 값의 주인이 누구냐의 선택이다. 제어 입력은 state가 주인이라 즉시 검증·다른 화면 반영이 쉽다. 비제어 입력은 브라우저가 주인이라 `defaultValue`로 시작해 제출 시점에 `FormData`로 한꺼번에 읽는다. 각 입력에 `name`을 주면 그것이 폼 데이터의 키가 되고, `Object.fromEntries(formData.entries())`로 평범한 객체로 바꾸거나 `fetch` 본문으로 바로 보낼 수 있다.

제어 입력의 대가는 렌더링 빈도다. 키 입력마다 state가 바뀌므로 그 state를 가진 컴포넌트가 큰 트리를 다시 그리면 타이핑이 느려진다. 문서가 권하는 첫 대안은 state를 입력과 관련된 작은 컴포넌트로 내리는 것이다. 바깥 화면이 입력값에 의존해 다시 그리기를 피할 수 없다면 `useDeferredValue`로 입력 반응성을 지킨다.

또 하나의 위험은 값 형태가 흔들리는 것이다. 처음 `undefined`였다가 문자열이 되면 React가 제어 여부를 판단할 수 없어 경고한다. 서버 데이터를 기다리는 폼은 빈 문자열을 기본값으로 둔다.',
 'import { useState } from ''react'';

export default function SignupForm() {
  const [name, setName] = useState('''');
  const [agree, setAgree] = useState(false);
  const [age, setAge] = useState(''20'');

  function handleSubmit(e) {
    e.preventDefault();
    const data = Object.fromEntries(new FormData(e.target).entries());
    console.log(data, Number(age) + 1);
  }

  return (
    <form onSubmit={handleSubmit}>
      <label>
        이름
        <input name="name" value={name} onChange={(e) => setName(e.target.value)} />
      </label>
      <label>
        나이
        <input name="age" type="number" value={age} onChange={(e) => setAge(e.target.value)} />
      </label>
      <label>
        <input
          type="checkbox"
          name="agree"
          checked={agree}
          onChange={(e) => setAgree(e.target.checked)}
        />
        약관 동의
      </label>
      <input name="memo" defaultValue="비제어 입력" />
      <button type="button" onClick={() => setName('''')}>지우기</button>
      <button type="submit" disabled={!agree}>가입</button>
    </form>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/reference/react-dom/components/input'),

-- data/seed/concepts/react/custom-hook.md
('커스텀 훅과 Hook 규칙', 'react', 'JUNIOR',
 '커스텀 훅은 이름이 `use`로 시작하고 안에서 다른 Hook을 부르는 함수로, 여러 컴포넌트가 쓰는 상태 로직을 재사용하게 한다. 공유되는 것은 로직이지 state 자체가 아니다.',
 '커스텀 훅은 여러 컴포넌트에서 똑같이 쓰는 동작을 하나로 묶어 둔 "나만의 Hook"이에요. 이름을 `use`로 시작하게 지어서 React와 도구가 Hook임을 알아보게 해요.', '커스텀 훅은 `useState`·`useEffect` 같은 Hook을 부르는 `useXxx` 함수다. 반환값은 불리언이나 객체 등 무엇이든 되고, 호출할 때마다 state와 Effect가 독립적으로 생긴다.', '커스텀 훅은 Effect 같은 구현 세부를 숨기고 컴포넌트가 의도만 드러내게 한다. 대신 생명주기를 흉내 내는 훅은 린터가 의존성을 검사하지 못하게 해 더 큰 문제를 만든다.',
 '## 핵심
- 이름은 `use` 다음에 대문자로 짓는다(`useOnlineStatus`). React 린트는 이 이름을 보고 Hook 호출 규칙을 검사한다.
- Hook과 컴포넌트만 다른 Hook을 부를 수 있다. Hook을 하나도 부르지 않는 함수는 `use`를 붙이지 않고 일반 함수(`getSorted`)로 둔다.
- 같은 커스텀 훅을 두 컴포넌트에서 부르면 각자 독립된 state와 Effect를 갖는다.
- 커스텀 훅 코드는 호출한 컴포넌트가 다시 렌더링될 때마다 다시 실행되므로 항상 최신 props·state를 받는다.

## 주의
- 중복된 코드마다 훅을 만들지 않는다. `useState` 하나를 감싸는 정도의 훅은 대개 불필요하다.
- `useMount`, `useEffectOnce` 같은 생명주기 래퍼 훅을 만들지 않는다. 의존성 변화를 무시하게 되고, 린트는 직접 쓴 `useEffect`만 검사하므로 잡지 못한다.
- 커스텀 훅도 컴포넌트처럼 순수해야 한다. 컴포넌트 본문의 일부로 보고 쓴다.
- 훅에 콜백을 받아 Effect 의존성에 그대로 넣으면 렌더링마다 Effect가 다시 연결된다.',
 '요리에 비유하면 커스텀 훅은 자주 쓰는 소스 레시피예요. 여러 요리(컴포넌트)에서 같은 소스를 쓴다면 레시피를 한 번 적어 두고 필요할 때마다 그대로 만들면 되죠. 다만 레시피를 공유할 뿐 소스 냄비를 같이 쓰는 건 아니에요. 각 요리가 자기 냄비에 소스를 따로 만들어요.

React에서도 같아요. 두 컴포넌트가 `useOnlineStatus()`를 부르면 같은 계산 방법을 쓰지만, 각자 자기 state를 따로 가져요.

Vue의 컴포저블(`useXxx` 함수)과 거의 같은 생각이라 Vue를 배웠다면 금방 익숙해질 거예요.

## 용어
- Hook: `useState`, `useEffect`처럼 `use`로 시작하는 React 함수예요.
- 커스텀 훅: 내가 직접 만든, 안에서 다른 Hook을 부르는 `use` 함수예요.
- 린트: 코드 규칙을 자동으로 검사해 주는 도구예요. React용 린트는 Hook 이름 규칙도 확인해요.

AI가 만든 코드에서 `hooks/` 폴더나 `useFetch`, `useAuth` 같은 이름을 보면 커스텀 훅이에요.', '## 핵심
- 커스텀 훅은 원하는 값을 돌려준다. `useOnlineStatus()`는 불리언을, `useFormInput(''Mary'')`는 `{ value, onChange }` 같은 props 객체를 돌려줄 수 있다.
- 한 훅의 반환값을 다른 훅의 입력으로 넘길 수 있다. 렌더링마다 최신 값이 넘어가므로 안쪽 Effect는 입력이 바뀔 때 다시 동기화한다.
- state를 실제로 공유하려면 커스텀 훅이 아니라 state를 부모로 끌어올려 props로 내려야 한다.

## 순서
- 컴포넌트가 렌더링 → 컴포넌트 본문이 위에서부터 실행 → 커스텀 훅 본문도 그 자리에서 실행 → 안의 `useState`·`useEffect`가 그 컴포넌트에 속하게 된다.
- 그래서 이름 규칙이 중요하다. `getColor()`는 state를 가질 수 없다고 읽히지만 `useOnlineStatus()`는 안에 state나 Effect가 있을 수 있다고 읽힌다.
- 나중에 Hook 호출이 들어갈 함수에 `use`를 붙여 두면, 그 순간부터 조건문 안에서 부를 수 없다는 점도 같이 지켜진다.

## 주의
- 훅이 받은 이벤트 콜백을 Effect 의존성에 넣으면 매번 재연결된다. `useEffectEvent`로 감싸면 의존성에서 빠지고 `roomId` 같은 진짜 의존성이 바뀔 때만 다시 실행된다.
- 거의 같은 데이터 요청 Effect 두 개는 `useData(url)` 하나로 정리할 수 있지만, 서로 다른 것을 동기화한다면 Effect를 따로 두는 것이 맞다.', '커스텀 훅의 설계 의도는 컴포넌트가 "어떻게"가 아니라 "무엇을"을 말하게 하는 것이다. 브라우저 이벤트 구독 같은 구현은 훅 안에 숨기고, 컴포넌트는 `useOnlineStatus()`처럼 의도만 남긴다. 이 경계는 업그레이드에도 유리하다. 같은 훅을 `useState`+`useEffect` 대신 `useSyncExternalStore`로 바꿔 서버·클라이언트 초기값 같은 경계 상황을 처리해도 호출하는 컴포넌트는 고칠 필요가 없었다.

포기하지 말아야 할 것은 구체성이다. 좋은 훅은 `useData(url)`, `useChatRoom(options)`, `useMediaQuery(query)`처럼 고수준의 구체적 용도에 맞춰 이름 짓고 할 수 있는 일을 제한한다. 지나치게 추상적인 API는 해결하는 것보다 많은 문제를 만든다. `useMount`처럼 `useEffect` 자체를 감싸는 생명주기 훅은 React의 패러다임에 맞지 않고, 의존성 변화를 무시해도 린트가 잡지 못한다.

Effect를 쓸 때마다 훅으로 감쌀지 검토하는 습관도 권장된다. Effect는 외부 시스템과의 동기화를 위한 탈출구라, 감싸 두면 데이터 흐름이 명시되고 다른 사람이 불필요한 의존성을 더하는 것을 막는다.',
 '// Adapted from react.dev (CC BY 4.0, https://react.dev/learn/reusing-logic-with-custom-hooks)
import { useEffect, useState } from ''react'';

function useOnlineStatus() {
  const [isOnline, setIsOnline] = useState(true);
  useEffect(() => {
    function handleOnline() {
      setIsOnline(true);
    }
    function handleOffline() {
      setIsOnline(false);
    }
    window.addEventListener(''online'', handleOnline);
    window.addEventListener(''offline'', handleOffline);
    return () => {
      window.removeEventListener(''online'', handleOnline);
      window.removeEventListener(''offline'', handleOffline);
    };
  }, []);
  return isOnline;
}

function useFormInput(initialValue) {
  const [value, setValue] = useState(initialValue);
  return { value, onChange: (e) => setValue(e.target.value) };
}

// Hook을 부르지 않으므로 use를 붙이지 않는다
function getInitials(first, last) {
  return first.charAt(0) + last.charAt(0);
}

export default function ProfileForm() {
  const isOnline = useOnlineStatus();
  const firstName = useFormInput(''Mary''); // 두 호출은 state가 각각 따로다
  const lastName = useFormInput(''Poppins'');

  return (
    <form>
      <input {...firstName} />
      <input {...lastName} />
      <p>{getInitials(firstName.value, lastName.value)}</p>
      <button disabled={!isOnline}>{isOnline ? ''저장'' : ''연결 끊김''}</button>
    </form>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/learn/reusing-logic-with-custom-hooks'),

-- data/seed/concepts/react/jsx-component.md
('컴포넌트와 JSX', 'react', 'BEGINNER',
 'React 컴포넌트는 화면 조각을 돌려주는 자바스크립트 함수이고, JSX는 그 함수 안에 HTML처럼 생긴 마크업을 쓰게 해 주는 문법 확장이다. 마크업과 렌더링 로직을 한곳에 두어 함께 고치기 쉽다.',
 '컴포넌트는 화면을 만드는 레고 블록 하나이고, JSX는 그 블록 안에 HTML처럼 생긴 모양을 그리는 문법이에요. 자바스크립트 파일 안에 바로 화면 모양을 적을 수 있어요.', 'React 컴포넌트는 JSX를 반환하는 자바스크립트 함수다. JSX는 자바스크립트 객체로 변환되고, 속성은 그 객체의 키가 되므로 `className`·`strokeWidth` 같은 camelCase 이름을 쓴다.', 'JSX는 HTML·CSS·JS를 파일로 나누던 방식 대신 렌더링 로직과 마크업을 컴포넌트 단위로 묶는다. 수정할 때 둘이 어긋나지 않는 대신, HTML보다 엄격한 규칙(닫힌 태그, camelCase)을 지켜야 한다.',
 '## 핵심
- 컴포넌트 하나는 자바스크립트 함수이고, 브라우저에 그릴 마크업을 JSX로 돌려준다.
- 여러 요소를 돌려주려면 부모 태그 하나나 Fragment(`<>` `</>`)로 감싼다. Fragment는 실제 HTML에 흔적을 남기지 않는다.
- 모든 태그를 닫는다. `<img>`는 `<img />`, `<li>`는 `</li>`까지 쓴다.
- 속성은 대부분 camelCase로 쓴다. `class`는 `className`, `stroke-width`는 `strokeWidth`가 된다. `aria-*`·`data-*`만 하이픈을 그대로 둔다.

## 주의
- HTML을 그대로 붙여 넣으면 닫지 않은 태그나 `class` 속성 때문에 JSX로 동작하지 않는다. 변환기를 쓰더라도 규칙을 알고 고칠 수 있어야 한다.
- JSX는 결국 자바스크립트 객체로 바뀌므로, 감싸지 않은 태그 두 개를 나란히 돌려줄 수 없다.
- 속성 이름이 틀리면 React가 브라우저 콘솔에 고칠 이름을 알려 주니, AI가 만든 코드를 실행했을 때 콘솔 경고를 먼저 확인한다.',
 '웹 페이지를 레고로 만든다고 생각해 보세요. 버튼, 목록, 프로필 사진 같은 블록을 하나씩 만들어 두고 조립하면 페이지가 돼요. React에서 이 블록 하나를 컴포넌트라고 불러요.

컴포넌트는 자바스크립트 함수인데, 함수가 돌려주는 값이 HTML처럼 생겼어요. 이 모양을 JSX라고 해요. HTML과 비슷하지만 조금 더 엄격해서, 태그를 꼭 닫아야 하고 `class` 대신 `className`이라고 써야 해요.

Vue를 배웠다면 `<template>`에 쓰던 마크업이 함수의 `return` 안으로 들어왔다고 보면 이해가 쉬워요.

## 용어
- 컴포넌트: 화면 한 조각을 만드는 함수. 다른 컴포넌트 안에서 태그처럼 다시 쓸 수 있어요.
- JSX: 자바스크립트 안에 HTML 같은 마크업을 쓰게 해 주는 문법 확장이에요. React와 따로 쓸 수도 있어요.
- Fragment: `<>`와 `</>`로 여러 요소를 묶는 빈 태그예요. 실제 화면 HTML에는 나타나지 않아요.

AI가 만든 React 코드를 열면 거의 모든 파일에서 `return (...)` 안의 JSX를 보게 돼요.', '## 핵심
- 컴포넌트는 함수이고 `return`에 JSX를 둔다. JSX는 내부적으로 평범한 자바스크립트 객체로 변환된다.
- JSX 속성은 객체의 키가 되므로 자바스크립트 변수 이름 규칙을 따른다. 하이픈을 쓸 수 없고 `class` 같은 예약어도 안 된다. 그래서 `className`, `strokeWidth`처럼 쓴다.
- 예외로 `aria-*`, `data-*` 속성은 HTML처럼 하이픈을 그대로 쓴다.

## 순서
- HTML을 JSX로 옮길 때는 루트 요소를 하나로 묶고, 모든 태그를 닫고, 속성을 camelCase로 바꾼다.
- 루트를 먼저 묶는 이유는 함수가 배열로 감싸지 않고서는 객체 두 개를 한꺼번에 돌려줄 수 없기 때문이다. 불필요한 `<div>`를 피하려면 Fragment를 쓴다.

## 주의
- `<img>`·`<input>`·`<br>`처럼 HTML에서 닫지 않던 태그도 `/>`로 닫아야 한다.
- 속성 이름을 잘못 쓰면 React가 콘솔에 올바른 이름을 제안하는 메시지를 출력한다. 화면에 뜨는 오류 메시지도 대부분 문제 위치를 알려 준다.
- HTML·SVG 변환기는 실무에서 편하지만, 결과를 검토하려면 위 규칙을 직접 알아야 한다.', 'JSX의 출발점은 관심사 분리 방식의 변화다. 예전에는 내용은 HTML, 디자인은 CSS, 로직은 JS 파일로 나눴지만, 페이지가 상호작용을 많이 하게 되면서 로직이 내용을 결정하는 일이 늘었다. React는 그래서 파일 종류가 아니라 컴포넌트 단위로 마크업과 렌더링 로직을 묶는다.

얻는 것은 동기화다. 한 컴포넌트를 고칠 때 마크업과 로직이 같은 곳에 있어 함께 바뀌고, 버튼과 사이드바처럼 관계없는 부분은 서로 격리되어 안전하게 바꿀 수 있다. 포기하는 것은 HTML의 관대함이다. JSX는 자바스크립트 객체로 변환되므로 객체 키 규칙을 따라야 하고, 루트 하나·닫힌 태그 같은 제약이 생긴다.

JSX와 React는 별개라는 점도 알아 둔다. JSX는 문법 확장이고 React는 라이브러리라 각각 따로 쓸 수 있으며, 컴포넌트를 JSX 없이 작성하는 방법도 있다. 다만 대부분의 코드베이스가 간결함 때문에 JSX를 택한다.',
 '// Adapted from react.dev (CC BY 4.0, https://react.dev/learn/writing-markup-with-jsx)
// HTML: <img src="/hedy.jpg" alt="Hedy" class="photo"> 는 JSX에서 오류
function ProfileCard() {
  return (
    <>
      <h1>오늘 할 일</h1>
      <img src="/hedy.jpg" alt="Hedy" className="photo" />
      <ul data-testid="todo-list" aria-label="할 일 목록">
        <li>신호등 설계</li>
        <li>영화 대본 연습</li>
      </ul>
      <svg width="24" height="24">
        <circle cx="12" cy="12" r="10" stroke="black" strokeWidth="2" fill="none" />
      </svg>
    </>
  );
}

export default function App() {
  return (
    <main className="page">
      <ProfileCard />
      <ProfileCard />
    </main>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/learn/writing-markup-with-jsx'),

-- data/seed/concepts/react/lazy-suspense.md
('lazy와 Suspense 코드 분할', 'react', 'JUNIOR',
 '`lazy`는 컴포넌트 코드를 처음 렌더링할 때까지 불러오지 않고 미루는 React API다. `lazy(() => import(''./X.js''))`로 선언하고, 불러오는 동안 보여 줄 화면은 `<Suspense fallback>`으로 정한다.',
 'lazy는 "필요할 때 가져오기" 기능이에요. 화면에 처음 나올 때가 되어서야 그 컴포넌트 코드를 불러오고, 기다리는 동안에는 Suspense가 로딩 화면을 대신 보여 줘요.', '`lazy(load)`는 `load`가 돌려준 Promise가 이행된 값의 `.default`를 첫 렌더링 시점에 불러와 그리는 컴포넌트를 만든다. 불러오는 동안은 suspend되므로 `<Suspense fallback>`으로 로딩 UI를 정한다.', '`lazy`는 컴포넌트 코드를 처음 렌더링할 때까지 미뤄 필요할 때만 불러오게 하는 대신, 로딩 상태를 `<Suspense>`로, 실패를 Error Boundary로 따로 다뤄야 하고 default export와 동적 `import()` 지원이 필요하다.',
 '## 핵심
- `const MarkdownPreview = lazy(() => import(''./MarkdownPreview.js''));`처럼 컴포넌트 밖, 모듈 최상위에서 선언한다.
- `load` 함수는 Promise(또는 `then`이 있는 thenable)를 반환해야 하고, 그 결과의 `.default`가 React 컴포넌트여야 한다. 그래서 불러올 컴포넌트는 default export로 내보낸다.
- 코드를 아직 불러오는 중에 렌더링하면 그 컴포넌트는 중단(suspend)된다. lazy 컴포넌트나 그 부모를 `<Suspense fallback={<Loading />}>`로 감싸면 그동안 `fallback`이 대신 보인다.
- Promise와 그 결과는 캐시되므로 React는 `load`를 두 번 이상 부르지 않는다.

## 주의
- 컴포넌트 안에서 `lazy`를 선언하면 다시 렌더링할 때마다 state가 모두 초기화된다. 선언은 언제나 모듈 최상위에 둔다.
- 불러오기에 실패해 Promise가 거부되면 React는 그 이유를 throw하고, 가장 가까운 Error Boundary가 처리한다.
- 동적 `import()`는 번들러나 프레임워크의 지원이 필요할 수 있다.',
 '도서관에서 책을 빌린다고 생각해 보세요. 읽을 책을 모두 한꺼번에 빌리지 않고, 지금 읽을 책만 빌린 뒤 다른 책은 필요할 때 가지러 가요. 기다리는 동안에는 "가져오는 중" 안내판을 세워 두고요.

`lazy`가 이 역할을 해요. 평소에는 `import MarkdownPreview from ''./MarkdownPreview.js''`처럼 미리 불러오지만, `lazy(() => import(''./MarkdownPreview.js''))`로 바꾸면 그 컴포넌트가 화면에 처음 나올 때 코드를 불러와요. 이때 `<Suspense fallback={<Loading />}>`로 감싸 두면 불러오는 동안 `Loading`이 대신 보여요.

한 번 불러온 코드는 기억해 두기 때문에, 다음에 다시 보여 줄 때는 로딩 화면 없이 바로 나와요.

## 용어
- 코드 분할: 앱 코드를 한 덩어리로 내려받지 않고 필요한 부분을 나눠 나중에 불러오는 방식이에요.
- 동적 `import()`: 실행 중에 필요한 순간 파일을 불러오는 JavaScript 문법이에요. Promise를 돌려줘요.
- Promise: "나중에 결과가 올 것"을 나타내는 JavaScript 값이에요.
- Suspense: 안쪽 컴포넌트가 아직 준비되지 않았을 때 대신 보여 줄 화면(fallback)을 정해 주는 React 컴포넌트예요.
- fallback: 진짜 내용이 준비되기 전까지 대신 보여 주는 화면이에요.
- default export: 파일에서 `export default`로 내보낸 대표 값이에요.

미리보기 창, 큰 차트, 관리자 화면처럼 처음부터 보이지 않는 화면을 나중에 불러오는 코드에서 보게 돼요.', '## 순서
- 1단계: 모듈 최상위에서 `lazy(() => import(''./MarkdownPreview.js''))`로 선언한다. 이때는 아직 `load`를 부르지 않는다.
- 2단계: 그 컴포넌트를 처음 렌더링하려 할 때 React가 `load`를 부르고 Promise가 끝나기를 기다린다. 그동안 컴포넌트는 suspend된다.
- 3단계: 가장 가까운 `<Suspense>`의 `fallback`이 그 자리에 보인다.
- 4단계: Promise가 이행되면 React가 결과의 `.default`를 컴포넌트로 렌더링한다. 거부되면 가장 가까운 Error Boundary로 넘어간다.
- 왜 이 순서인가: `load`를 처음 렌더링할 때까지 부르지 않아야 화면에 나오지 않는 컴포넌트의 코드를 내려받지 않는다.

## 핵심
- `load`는 인자를 받지 않는다. 반환한 Promise와 그 결과가 캐시되어 `load`는 한 번만 호출된다.
- `.default`에는 함수 컴포넌트, `memo`, `forwardRef` 컴포넌트 같은 유효한 컴포넌트 타입이 와야 한다.
- `<Suspense>`는 lazy 컴포넌트 자체를 감싸도 되고 그 부모를 감싸도 된다.

## 주의
- `function Editor() { const Preview = lazy(...); }`처럼 컴포넌트 안에서 선언하면 다시 렌더링할 때마다 state가 초기화된다. 선언을 모듈 최상위로 옮긴다.
- 불러올 컴포넌트를 named export로만 내보냈다면 `.default`가 없다. default export로 내보낸다.', '`lazy`는 정적 `import` 대신 동적 `import()`를 감싸 컴포넌트 코드를 처음 렌더링할 때까지 미룬다. 로딩은 컴포넌트가 suspend되는 방식으로 표현되어, 로딩 표시는 `<Suspense>` 경계가, 실패 처리는 Error Boundary가 맡는다. 컴포넌트 자신이 로딩·오류 분기를 들고 있지 않아도 되는 대신, 두 경계를 트리 어디에 둘지 정해야 한다.

`<Suspense>` 경계는 lazy 컴포넌트 하나만 감쌀 수도, 그 부모를 넓게 감쌀 수도 있다. 어느 범위를 로딩 표시로 묶을지는 화면 설계에 따라 고르는 편이 좋다. 로딩 상태를 다루는 자세한 방법은 `<Suspense>` 문서가 따로 설명한다.',
 '// Adapted from https://react.dev/reference/react/lazy (CC BY 4.0)
import { useState, Suspense, lazy } from ''react'';
import Loading from ''./Loading.js'';

// 모듈 최상위에서 선언한다. MarkdownPreview.js는 컴포넌트를 default export로 내보낸다
const MarkdownPreview = lazy(() => import(''./MarkdownPreview.js''));

export default function MarkdownEditor() {
  // 이렇게 쓰면 안 됨: 여기서 lazy(...)를 선언하면 렌더링마다 state가 초기화된다
  const [showPreview, setShowPreview] = useState(false);
  const [markdown, setMarkdown] = useState(''Hello, **world**!'');

  return (
    <>
      <textarea value={markdown} onChange={(e) => setMarkdown(e.target.value)} />
      <label>
        <input
          type="checkbox"
          checked={showPreview}
          onChange={(e) => setShowPreview(e.target.checked)}
        />
        미리보기
      </label>
      <hr />
      {showPreview && (
        // 처음 체크할 때 코드를 불러오고, 그동안 Loading이 보인다
        <Suspense fallback={<Loading />}>
          <h2>미리보기</h2>
          <MarkdownPreview markdown={markdown} />
        </Suspense>
      )}
    </>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/reference/react/lazy'),

-- data/seed/concepts/react/lifting-state-up.md
('상태 끌어올리기 (컴포넌트 간 상태 공유)', 'react', 'BEGINNER',
 '두 컴포넌트의 state가 언제나 함께 바뀌어야 할 때, 각자의 state를 지우고 가장 가까운 공통 부모로 옮긴 뒤 props로 내려 주는 방법이다. 이를 상태 끌어올리기(lifting state up)라고 한다.',
 '형제 컴포넌트가 같은 값을 함께 써야 할 때, 그 값을 둘의 부모에게 맡기고 부모가 나눠 주게 하는 방법이에요. 아이들이 각자 메모하지 않고 부모 한 사람이 기록을 들고 있는 셈이에요.', '자식의 `useState`를 지우고 공통 부모에 state를 둔 뒤, 값은 `isActive={activeIndex === 0}`처럼, 바꾸는 방법은 `onShow={() => setActiveIndex(0)}`처럼 props로 내려 준다.', 'state를 공통 부모로 올려 여러 자식을 조율할 수 있게 하는 대신, 자식은 제어 컴포넌트가 되어 부모가 props로 모든 것을 설정해야 한다. 비제어는 쓰기 쉽지만 함께 조율하기 어렵다.',
 '## 핵심
- 세 단계로 한다. 자식에서 state를 지우고, 공통 부모에서 하드코딩한 값을 props로 넘겨 보고, 마지막으로 부모에 state를 두고 이벤트 핸들러와 함께 내려 준다.
- 자식은 부모의 state를 직접 바꿀 수 없다. 부모가 `onShow={() => setActiveIndex(0)}`처럼 바꾸는 함수를 prop으로 내려 줘야 자식이 부모 state를 바꿀 수 있다.
- 끌어올리면 저장하는 값의 모양이 바뀌기도 한다. 패널마다 `isActive` 불리언을 두는 대신 부모가 `activeIndex` 숫자 하나로 "어느 패널이 열렸나"를 기억하면 한 번에 하나만 열리게 된다.
- state 조각마다 그것을 "소유"하는 컴포넌트를 하나 정한다. 이를 단일 진실 공급원(single source of truth)이라고 한다.

## 주의
- 공유해야 하는 state를 여러 컴포넌트에 복제하지 말고, 공통 부모로 끌어올려 필요한 자식에게 내려 준다.
- 단일 진실 공급원은 모든 state를 한곳에 모으라는 뜻이 아니다. state 조각마다 담당 컴포넌트가 정해져 있다는 뜻이다.',
 '교실의 두 모둠이 각자 "지금 발표하는 모둠" 메모를 들고 있다고 해 봐요. 두 메모가 어긋나면 두 모둠이 동시에 발표하겠죠. 선생님 한 사람이 "지금은 1모둠"이라고 기록하고 알려 주면 어긋날 일이 없어요. 상태 끌어올리기가 바로 이 방법이에요.

React에서는 각 컴포넌트가 자기 state를 가지고, 서로의 state는 모르는 독립적인 상태예요. 그래서 패널 두 개 중 하나만 열리게 하고 싶으면, 각 패널의 state를 지우고 둘을 감싸는 부모 컴포넌트에 state를 하나 둬요. 부모는 "열려 있는지"를 props로 내려 주고, 버튼을 눌렀을 때 부를 함수도 함께 내려 줘요.

## 용어
- state: 컴포넌트가 기억하는 값이에요. 바뀌면 화면이 다시 그려져요.
- props: 부모가 자식에게 넘겨주는 값이에요. 자식은 받기만 해요.
- 공통 부모: 함께 움직여야 하는 두 컴포넌트를 모두 감싸는 가장 가까운 위쪽 컴포넌트예요.
- 이벤트 핸들러: 클릭 같은 일이 생겼을 때 실행되는 함수예요.
- 형제 컴포넌트: 같은 부모 아래에 나란히 놓인 컴포넌트예요.
- 아코디언: 제목을 누르면 내용(패널)이 펼쳐지고 접히는 메뉴예요.

아코디언 메뉴, 서로 맞춰 바뀌는 입력창 두 개, 검색어로 목록 걸러 내기처럼 여러 컴포넌트가 같은 값을 봐야 하는 화면에서 만나게 돼요.', '## 순서
- 1단계: 자식(`Panel`)에서 `const [isActive, setIsActive] = useState(false);`를 지우고 `isActive`를 props 목록에 추가한다. 이제 `Panel`은 `isActive`를 스스로 정하지 못한다.
- 2단계: 두 자식의 가장 가까운 공통 부모(`Accordion`)를 찾아 `isActive={true}`처럼 하드코딩한 값을 넘겨 화면이 props대로 바뀌는지 확인한다.
- 3단계: 부모에 `const [activeIndex, setActiveIndex] = useState(0);`를 두고 `isActive={activeIndex === 0}`, `onShow={() => setActiveIndex(0)}`를 내려 준다. 자식의 버튼은 `onClick={onShow}`를 쓴다.
- 왜 이 순서인가: 하드코딩한 값을 먼저 내려 보면 `Accordion`이 두 패널의 props를 정하는 진실의 근원이 된다는 점이 보인다.

## 핵심
- `Accordion`의 `activeIndex`가 0이면 첫 패널이 `isActive = true`를 받고, 1로 바뀌면 두 번째 패널이 받는다.
- 이벤트 핸들러를 내려 주면 자식이 부모 state를 바꿀 수 있다. 자식은 `setActiveIndex`를 직접 볼 수 없다.

## 주의
- `Panel`에서 `useState`를 지웠다면 `setIsActive(true)` 같은 호출도 `onShow` prop으로 바꾼다.', '이 문서는 컴포넌트를 제어(controlled)와 비제어(uncontrolled)로 나눠 보는 관점을 준다. 자기 state를 가진 컴포넌트는 부모가 그 값에 영향을 줄 수 없어 비제어라고 부르고, 중요한 정보가 props로 정해지면 제어라고 부른다.

비제어 컴포넌트는 부모가 설정할 것이 적어 쓰기 쉽지만, 여러 개를 서로 맞춰 움직이게 하기는 어렵다. 제어 컴포넌트는 가장 유연한 대신 부모가 props로 동작을 모두 정해야 한다. 실제 컴포넌트는 보통 state와 props가 섞여 있으므로, 이 둘은 엄격한 기술 용어라기보다 설계를 말할 때 쓰는 구분이다.

컴포넌트를 쓸 때 어떤 정보를 props로 제어하고 어떤 정보를 state로 둘지 정해야 하지만, 나중에 리팩터링으로 바꿀 수 있다. 앱을 만드는 동안 state를 아래로 내리거나 다시 위로 올리는 일은 자연스러운 과정이다.

state가 사는 위치도 다양하다. 입력창처럼 트리 아래쪽 컴포넌트 가까이에 사는 state가 있고, 앱 위쪽에 사는 state도 있다. 클라이언트 라우팅 라이브러리도 보통 현재 경로를 React state에 두고 props로 내려 주는 방식으로 구현된다.',
 '// Adapted from https://react.dev/learn/sharing-state-between-components (CC BY 4.0)
import { useState } from ''react'';

export default function Accordion() {
  // 공통 부모가 "어느 패널이 열렸나"를 소유한다 (단일 진실 공급원)
  const [activeIndex, setActiveIndex] = useState(0);
  return (
    <>
      <h2>알마티</h2>
      <Panel
        title="소개"
        isActive={activeIndex === 0}
        onShow={() => setActiveIndex(0)}
      >
        카자흐스탄에서 가장 큰 도시다.
      </Panel>
      <Panel
        title="이름의 유래"
        isActive={activeIndex === 1}
        onShow={() => setActiveIndex(1)}
      >
        카자흐어로 사과를 뜻하는 말에서 왔다.
      </Panel>
    </>
  );
}

// 제어 컴포넌트: 열림 여부를 자기 state가 아니라 props로 받는다
function Panel({ title, children, isActive, onShow }) {
  // 이전 비제어 버전: const [isActive, setIsActive] = useState(false);
  return (
    <section className="panel">
      <h3>{title}</h3>
      {isActive ? <p>{children}</p> : <button onClick={onShow}>보기</button>}
    </section>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/learn/sharing-state-between-components'),

-- data/seed/concepts/react/list-key.md
('React 리스트 렌더링과 key', 'react', 'BEGINNER',
 'React에서 배열을 `map()`으로 요소 목록으로 바꿀 때 각 요소에 붙이는 `key`는 "이 항목이 지난번 화면의 어느 항목인가"를 알려 주는 신분증이다. 같은 목록 안에서 겹치지 않고, 다시 그려도 바뀌지 않는 값이어야 한다.',
 '목록을 화면에 그릴 때 항목마다 붙이는 이름표가 key예요. 이름표가 있어야 항목이 새로 들어오거나 순서가 바뀌어도 React가 누가 누구인지 헷갈리지 않아요.', '배열을 `filter()`로 거르고 `map()`으로 요소를 만든 뒤, `map()` 바로 안의 요소에 DB id처럼 데이터에서 온 key를 준다. key는 React만 읽는 값이라 자식 컴포넌트가 id를 쓰려면 다른 prop으로 따로 넘긴다.', 'key는 렌더링 사이에 항목의 정체성을 정하는 값이다. 위치 대신 데이터의 id로 짝을 지으면 삽입·삭제·재정렬을 "이동"으로 처리할 수 있고, key를 일부러 바꿔 컴포넌트 상태를 초기화하는 데도 쓸 수 있다.',
 '## 핵심
- React는 화면을 다시 그릴 때 이전 목록과 새 목록을 key로 짝짓는다. key가 같으면 같은 항목으로 보고, 그 항목의 상태(입력 중인 답, 펼침 여부)와 DOM을 그대로 이어 쓴다.
- 구별은 한 목록 안에서만 되면 된다. 퀴즈 목록과 개념 목록이 둘 다 7을 key로 써도 부딪히지 않는다. 대신 한 항목의 key는 몇 번을 다시 그려도 같은 값이어야 짝짓기가 성립한다.
- 그런 값은 대개 데이터에 이미 있다. 서버에서 받은 개념 카드·퀴즈 문항은 DB id가 그 역할을 한다. 저장 전 메모처럼 화면에서 새로 생기는 항목은 id가 없으므로, 그 항목을 배열에 넣는 시점에 `crypto.randomUUID()` 같은 값을 한 번 붙여 함께 보관한다.
- 일부만 보여 줄 때는 `filter()`로 거른 배열을 `map()`한다. 걸러도 key는 원래 id라서 짝이 흐트러지지 않는다.

## 주의
- 배열 위치(index)를 key로 쓰면 맨 앞에 항목 하나가 끼는 순간 모든 key가 한 칸씩 밀려, 상태가 엉뚱한 항목에 붙는다. key를 빼먹어도 React는 위치를 쓰므로 결과가 같다.
- `key={Math.random()}`처럼 그리는 도중에 key를 만들면 매번 새 key라 모든 항목을 버리고 새로 만든다. 느려지고 입력하던 값도 사라진다.
- `quiz => { <li>...</li> }`처럼 화살표 뒤에 중괄호를 쓰면 함수 본문이 되어 아무것도 돌려주지 않는다. 소괄호로 감싸거나 `return`을 적는다.',
 '반 단체 사진에 이름을 붙인다고 해 볼게요. "왼쪽에서 세 번째"라고 적어 두면, 다음 날 한 명이 결석하고 다시 찍었을 때 그 자리에 선 다른 친구가 엉뚱한 이름으로 불려요. 사람마다 이름표를 달아 두면 줄이 바뀌어도 누가 누구인지 정확히 알 수 있어요. React 목록의 key가 이 이름표예요.

바이브노트에서 퀴즈 문항 목록을 보여 준다면, 문항 배열을 `map()`으로 하나씩 돌면서 `<li>`를 만들고 각 `<li>`에 문항 번호(id)를 key로 붙여요. key를 빠뜨리면 브라우저 콘솔에 아래처럼 시작하는 경고가 떠요.

```text
Each child in a list should have a unique "key" prop.
```

Vue에서 `v-for`에 `:key`를 붙이는 것도 같은 이유예요.

## 용어
- **key**: 같은 목록 안에서 항목 하나하나를 구별하는 문자열이나 숫자예요.
- `map()`: 배열의 항목을 하나씩 다른 값으로 바꿔 새 배열을 만드는 함수예요.
- `filter()`: 조건에 맞는 항목만 남긴 새 배열을 만드는 함수예요.
- **id**: DB가 행마다 붙여 주는, 겹치지 않는 번호예요.

코드에서 `key={index}`나 `key={i}`를 보면, 그 목록에 항목이 추가되거나 순서가 바뀌는 일이 있는지 먼저 확인해 보세요.', '## 순서
오답 노트에 문항 B·C가 있고, C 입력칸에 답을 쓰다가 새 문항 A가 맨 위에 추가되는 상황을 보자.
1. key가 index면: 전에는 B=0, C=1이었는데 이제 A=0, B=1, C=2다. React는 key 1번 컴포넌트를 그대로 두므로, C에 쓰던 답이 B 자리에 남는다.
2. key가 id면: B·C의 key가 그대로라 React는 둘을 한 칸씩 옮기고 A만 새로 만든다. 입력한 답이 C에 그대로 남는다.

## 핵심
- key는 `map()` 바로 안에서 돌려주는 요소에 둔다. 항목을 컴포넌트로 뽑았다면 `<QuizItem key={q.id} quiz={q} />`처럼 부르는 쪽에 두고, `QuizItem` 안의 최상위 `<li>`에 두지 않는다.
- key는 props로 전달되지 않는다. 자식이 id가 필요하면 `quizId={q.id}`처럼 이름을 따로 붙여 넘긴다.
- 항목 하나가 `<dt>`와 `<dd>`처럼 요소 여러 개를 그리면 `<Fragment key={term.id}>`로 묶는다. 짧은 `<>` 문법에는 key를 줄 수 없다.
- 한 화면에서 여러 분석의 개념을 합쳐 보여 주면 같은 개념 id가 두 번 나올 수 있다. 이때는 `analysisId + ''-'' + conceptId`처럼 겹치지 않는 조합을 key로 쓴다.

## 주의
- index key가 괜찮은 경우는 중간 삽입·삭제·재정렬이 일어나지 않는 목록이다. 예: 입문·주니어·시니어 수준 탭 3개.
- 형제끼리 key가 겹치면 콘솔 경고가 뜨고, 다시 그릴 때 항목이 두 번 나오거나 빠질 수 있다.', '## 설계 관점
위치로만 비교하는 방식은 단순하지만, 맨 앞 삽입을 "모든 항목의 내용이 바뀜"으로 오해한다. key를 주면 React는 같은 key끼리 짝을 지어 삽입·삭제·재정렬을 노드 이동으로 처리하고, 각 항목의 상태도 함께 옮긴다. 정체성을 데이터가 갖게 하는 설계다.

## 다른 선택지
- **key로 상태 초기화**: 목록이 아니어도 `<QuizForm key={quizId} />`처럼 key를 바꾸면 React는 이전 컴포넌트를 버리고 새로 만든다. 문항이 바뀔 때 입력 상태를 비우고 싶을 때 쓴다.
- **임시 id와 서버 id**: 저장 전 항목에 임시 id를 주고 저장 후 서버 id로 바꾸면 key가 바뀌어 그 항목이 다시 만들어진다. 입력 포커스를 지켜야 하면 클라이언트 id를 계속 key로 쓰고 서버 id는 다른 필드에 둔다.

## 대가
- index key의 버그는 오류 없이 조용히 나타난다. 상태를 가진 항목(입력칸·펼침·애니메이션)이 있는 목록에서만 드러나서 테스트에서 놓치기 쉽다.
- 그릴 때마다 만드는 무작위 key는 반대 방향의 실패다. 정확성은 지키지만 모든 항목이 매번 새로 만들어져 성능과 입력 상태를 잃는다.',
 'import { Fragment, useState } from ''react'';

const quizzes = [
  { id: 101, concept: ''JWT'', question: ''Access 토큰을 어디에 두나요?'' },
  { id: 102, concept: ''BCrypt'', question: ''같은 비밀번호의 해시가 왜 매번 다른가요?'' },
  { id: 103, concept: ''JWT'', question: ''Refresh 토큰은 어떤 쿠키에 담나요?'' },
];

// key는 부르는 쪽에서 준다. 컴포넌트가 id를 쓰려면 따로 받는다
function QuizItem({ quizId, question }) {
  const [answer, setAnswer] = useState('''');
  return (
    <li data-quiz-id={quizId}>
      <p>{question}</p>
      <input value={answer} onChange={(e) => setAnswer(e.target.value)} />
    </li>
  );
}

export default function WrongAnswerNote({ concept }) {
  const visible = quizzes.filter((q) => q.concept === concept);

  return (
    <>
      <ul>
        {visible.map((q) => (
          <QuizItem key={q.id} quizId={q.id} question={q.question} />
        ))}
      </ul>
      <dl>
        {quizzes.map((q) => (
          <Fragment key={q.id}>
            <dt>{q.concept}</dt>
            <dd>{q.question}</dd>
          </Fragment>
        ))}
      </dl>
    </>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/learn/rendering-lists'),

-- data/seed/concepts/react/react-props.md
('React props와 children', 'react', 'BEGINNER',
 'props는 부모 컴포넌트가 자식에게 값을 넘기는 통로이고, 태그 사이에 넣은 JSX는 `children` prop으로 전달된다. 자식은 props를 읽기만 하며 바꾸지 않는다.',
 'props는 부모 컴포넌트가 자식에게 건네는 쪽지예요. 자식은 쪽지를 읽기만 하고 고치지 않아요. 태그 사이에 넣은 내용은 `children`이라는 이름의 쪽지로 전달돼요.', '부모는 JSX 속성으로 값을 넘기고, 자식 함수는 단일 인자인 props 객체를 `{ person, size = 100 }`처럼 구조 분해해 읽는다. 중첩한 JSX는 `children` prop으로 들어온다.', 'props는 함수 인자와 같은 역할을 해서 부모와 자식을 서로 몰라도 되게 만든다. 대신 값이 불변이라, 상호작용으로 바뀌는 데이터는 state로 따로 다뤄야 한다.',
 '## 핵심
- 부모는 HTML 속성처럼 `<Avatar person={user} size={100} />`로 넘기고, 자식은 `function Avatar({ person, size })`처럼 구조 분해로 읽는다.
- props에는 객체·배열·함수를 포함한 어떤 자바스크립트 값이든 넣을 수 있다.
- 기본값은 `{ size = 100 }`처럼 구조 분해에서 준다. prop이 없거나 `undefined`일 때만 적용되고 `null`·`0`이면 적용되지 않는다.
- `<Card><Avatar /></Card>`처럼 태그 안에 넣은 JSX는 `Card`의 `children` prop이 된다.

## 주의
- props는 읽기 전용 스냅숏이다. 자식이 props를 바꾸려 하지 말고, 사용자 입력에 반응해야 하면 state를 쓴다.
- `{...props}` 전개는 편하지만 아껴 쓴다. 여러 컴포넌트에서 반복된다면 컴포넌트를 나누고 `children`으로 내용을 넘기는 편이 낫다.
- 구조 분해할 때 괄호 안의 `{ }`를 빠뜨리면 의미가 달라진다. `function Avatar(person)`은 props 객체 전체를 `person`이라는 이름으로 받는다.',
 'props는 함수에 넘기는 인자와 비슷해요. 리모컨의 손잡이(knob)를 돌려 소리를 조절하듯, 부모가 넘기는 값에 따라 자식 컴포넌트의 모습이 달라져요.

넘길 때는 HTML 속성을 쓰듯 `<Avatar size={100} />`라고 적고, 받을 때는 함수 괄호 안에 `{ size }`처럼 이름을 적어 꺼내요. 숫자, 글자, 객체, 배열, 함수까지 무엇이든 넘길 수 있어요.

Vue의 props와 거의 같은 역할이고, 태그 사이에 내용을 끼워 넣는 `children`은 Vue의 기본 슬롯과 비슷하게 생각하면 돼요.

## 용어
- props: 부모가 자식 컴포넌트에 넘기는 값들을 담은 객체예요.
- 구조 분해: `{ person, size }`처럼 객체에서 필요한 값만 이름으로 꺼내는 자바스크립트 문법이에요.
- JSX: 자바스크립트 안에 `<Avatar />`처럼 HTML과 비슷한 모양으로 화면을 적는 문법이에요.
- children: 컴포넌트 태그 사이에 넣은 JSX예요. 카드·패널처럼 틀만 정하고 내용은 부모가 채우는 컴포넌트에서 자주 봐요.

AI가 만든 코드에서 `function Something({ ... })`처럼 함수 괄호 안에 중괄호가 있으면 props를 받는 부분이에요.', '## 핵심
- 전달은 두 단계다. 부모 JSX에 `person={{ name: ''Lin'' }}`처럼 적고, 자식에서 `function Avatar({ person, size })`로 읽는다. 이중 중괄호는 JSX 중괄호 안에 객체 리터럴을 넣은 것이다.
- 컴포넌트 함수는 인자를 하나(props 객체)만 받는다. 구조 분해는 `props.person`, `props.size`를 읽는 것과 같다.
- 기본값 `size = 100`은 prop이 빠졌거나 `size={undefined}`일 때 쓰인다. `null`이나 `0`은 그대로 전달된다.

## 순서
- 부모가 다시 렌더링되면 자식은 새 props를 받는다. 예를 들어 `time` prop이 매초 바뀌면 자식은 매번 그 시점의 값을 본다.
- 자식이 다른 값을 원하면 부모에게 새 props를 달라고 해야 한다. 부모가 새 객체를 넘기면 이전 props는 버려진다.

## 주의
- 자식에서 props를 직접 바꾸지 않는다. 입력에 따라 바뀌는 값은 state로 만든다.
- `<Avatar {...props} />` 전개는 받은 props를 쓰지 않고 그대로 넘기는 컴포넌트에 알맞다. 남용하면 어떤 값이 흐르는지 읽기 어렵고, 명시적으로 반복해 넘기는 쪽이 더 읽기 쉬울 때도 있다.
- `awards.length`로 계산할 수 있는 개수를 `awardCount` prop으로 따로 넘기지 않는다.', 'props가 주는 것은 독립성이다. 부모는 자식이 값을 어떻게 쓰는지 몰라도 넘기는 값을 바꿀 수 있고, 자식은 부모를 보지 않고도 쓰는 방식을 바꿀 수 있다. 함수 인자와 같은 계약이기 때문이다.

설계 선택지는 두 가지가 자주 부딪친다. 값을 하나씩 나눠 넘길지, `person` 같은 객체 하나로 묶어 넘길지는 문서도 대체로 동등하다고 본다. 더 중요한 갈림길은 `{...props}` 전개와 `children`이다. 전개가 곳곳에 퍼졌다면 컴포넌트 경계가 잘못 잡힌 신호이고, 내용을 JSX `children`으로 넘기도록 나누면 중간 컴포넌트가 몰라도 되는 값을 줄일 수 있다.

`children`은 컴포넌트에 구멍을 하나 뚫어 두고 부모가 임의의 JSX로 채우게 하는 방식이다. 패널·그리드 같은 시각적 래퍼에 잘 맞는다.',
 '// Adapted from react.dev (CC BY 4.0, https://react.dev/learn/passing-props-to-a-component)
function Avatar({ person, size = 100 }) {
  return (
    <img
      className="avatar"
      src={person.imageUrl}
      alt={person.name}
      width={size}
      height={size}
    />
  );
}

function Card({ title, children }) {
  return (
    <section className="card">
      <h2>{title}</h2>
      <div className="card-body">{children}</div>
    </section>
  );
}

export default function Profile() {
  const user = { name: ''Lin Lanying'', imageUrl: ''/lin.jpg'' };
  return (
    <Card title="작성자">
      <Avatar person={user} size={80} />
      <p>{user.name}</p>
    </Card>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/learn/passing-props-to-a-component'),

-- data/seed/concepts/react/use-context.md
('Context로 깊이 전달 (useContext)', 'react', 'JUNIOR',
 'Context는 부모가 아래 트리 전체에 값을 제공하고, 깊이 있는 자식이 `useContext`로 바로 읽게 하는 기능이다. 여러 단계로 props를 넘기는 prop drilling을 줄일 때 쓴다.',
 'Context는 집 안 어디서나 들리는 방송 같은 거예요. 위에서 한 번 방송하면 중간 방을 거치지 않고도 아래에 있는 컴포넌트가 바로 들을 수 있어요.', '`createContext(default)`로 Context를 만들고 `<MyContext value={v}>`로 하위 트리에 제공하며, 하위 컴포넌트는 `useContext(MyContext)`로 가장 가까운 제공자의 값을 읽는다.', 'Context는 중간 컴포넌트를 건너뛰는 암묵적 전달을 얻는 대신, 어떤 컴포넌트가 어떤 데이터를 쓰는지 props만큼 분명하지 않게 된다. 그래서 props와 children 분리를 먼저 시도한다.',
 '## 핵심
- `createContext(기본값)`으로 만들고 파일에서 export한다. 유일한 인자가 기본값이다.
- 제공은 `<ThemeContext value={theme}>...</ThemeContext>`처럼 감싸고, 읽기는 `const theme = useContext(ThemeContext)`로 한다.
- 이 제공 문법은 React 19부터다. React 18 이하 프로젝트나 기존 코드에서는 같은 자리에 `<ThemeContext.Provider value={theme}>`를 쓰며, 하는 일은 같다.
- 읽는 컴포넌트는 UI 트리에서 가장 가까운 위쪽 제공자의 값을 쓴다. 제공자가 없으면 기본값을 쓴다.
- 제공하는 쪽과 읽는 쪽 사이에 컴포넌트나 `<div>`가 몇 개 있어도 상관없다.

## 주의
- 몇 단계 넘긴다고 바로 Context로 옮기지 않는다. 먼저 props로 넘기고, 다음으로 컴포넌트를 나눠 JSX를 `children`으로 넘겨 본다.
- `useContext`도 Hook이라 컴포넌트 최상위에서만 부른다. 반복문·조건문 안에서 부르지 않는다.
- 서로 다른 Context는 서로 덮어쓰지 않는다. 값을 바꾸려면 같은 Context의 제공자를 더 안쪽에 둔다.',
 '학교 방송실을 떠올려 보세요. 교장 선생님이 전달할 말이 있을 때 반장 → 부반장 → 학생 순서로 쪽지를 돌리면 번거롭죠. 방송실에서 한 번 말하면 모든 교실이 바로 들어요. Context가 이 방송 역할을 해요.

React에서 값을 아래로 내릴 때는 보통 props를 써요. 그런데 아주 깊은 곳의 컴포넌트가 값을 필요로 하면, 중간 컴포넌트들은 쓰지도 않는 값을 계속 넘겨야 해요. 이럴 때 위쪽에서 Context로 값을 제공하고, 필요한 컴포넌트만 `useContext`로 꺼내 쓰면 돼요.

Vue의 `provide`/`inject`와 거의 같은 역할이에요.

## 용어
- prop drilling: 값을 깊은 곳까지 보내려고 여러 단계의 컴포넌트에 props를 계속 넘기는 상황이에요.
- 제공자: `<MyContext value={...}>`처럼 값을 아래 트리에 내려 주는 컴포넌트예요.
- 기본값: 위에 제공자가 없을 때 대신 쓰이는 값이에요.

AI가 만든 코드에서 다크 모드 테마, 로그인한 사용자 정보를 다루는 곳에서 보게 돼요.', '## 순서
- 1단계: `export const LevelContext = createContext(1);`로 만든다.
- 2단계: 값이 필요한 컴포넌트에서 `useContext(LevelContext)`로 읽는다.
- 3단계: 값을 정하는 컴포넌트가 `<LevelContext value={level}>{children}</LevelContext>`로 자식을 감싼다.
- React 18 이하나 AI가 만든 기존 코드에서는 3단계가 `<LevelContext.Provider value={level}>`로 보인다. 같은 제공자이고, `.Provider` 없이 쓰는 형태는 React 19부터다.
- 3단계가 빠지면 읽는 쪽은 1단계의 기본값을 받는다. 제공자를 감쌌다면 가장 가까운 제공자의 값이 이긴다.

## 핵심
- 한 컴포넌트가 같은 Context를 읽고 다시 제공할 수 있다. `Section`이 위의 `level`을 읽어 `value={level + 1}`로 제공하면 중첩될수록 값이 커진다.
- 값은 고정된 것이 아니다. 다음 렌더링에 다른 값을 넘기면 그 Context를 읽는 아래 컴포넌트가 모두 갱신된다. 그래서 state와 함께 자주 쓴다.
- 기본값에는 객체를 포함해 어떤 값이든 줄 수 있다.

## 주의
- 쓰지 않는 값을 넘기는 중간 컴포넌트가 있다면 먼저 `<Layout><Posts posts={posts} /></Layout>`처럼 `children`으로 구조를 바꿔 본다.
- 한 컴포넌트가 여러 Context를 동시에 읽거나 제공해도 된다. 각 Context는 완전히 분리되어 있다.', 'Context는 CSS 상속과 닮은 방식이다. 위에서 정한 값이 아래로 흘러가고, 덮어쓰는 유일한 방법은 더 안쪽에 같은 Context 제공자를 두는 것이다. 덕분에 중간 컴포넌트를 바꾸지 않고 트리 깊은 곳에 값을 전달할 수 있다.

포기하는 것은 명시성이다. props는 어떤 컴포넌트가 어떤 데이터를 쓰는지 드러내지만 Context는 숨긴다. 그래서 문서는 순서를 권한다. 먼저 props로 넘기고, 다음으로 컴포넌트를 나눠 JSX를 `children`으로 넘겨 데이터를 정하는 곳과 쓰는 곳 사이 층을 줄인다. 둘 다 맞지 않을 때 Context를 고려한다. 몇 단계 깊다는 사실만으로 Context를 택할 이유는 되지 않는다.

잘 맞는 경우는 트리 곳곳의 먼 컴포넌트가 같은 정보를 필요로 할 때다. 테마, 현재 로그인 계정, 현재 라우트가 대표적이다. 대부분의 라우팅 라이브러리가 내부적으로 Context로 현재 경로를 들고 있어 링크가 자신이 활성인지 안다. 복잡한 상태는 reducer와 Context를 함께 써서 먼 컴포넌트까지 내리는 방식이 흔하다.',
 'import { createContext, useContext, useState } from ''react'';

const ThemeContext = createContext(''light'');

function ThemedButton({ children }) {
  const theme = useContext(ThemeContext);
  return <button className={''btn-'' + theme}>{children}</button>;
}

function Toolbar() {
  // 중간 컴포넌트는 theme을 몰라도 된다
  return (
    <div className="toolbar">
      <ThemedButton>저장</ThemedButton>
    </div>
  );
}

export default function App() {
  const [theme, setTheme] = useState(''dark'');
  return (
    <>
      <ThemeContext value={theme}>
        <Toolbar />
        <button onClick={() => setTheme(theme === ''dark'' ? ''light'' : ''dark'')}>
          테마 바꾸기
        </button>
      </ThemeContext>
      {/* 제공자 밖이라 기본값 ''light''를 읽는다 */}
      <ThemedButton>도움말</ThemedButton>
    </>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/learn/passing-data-deeply-with-context'),

-- data/seed/concepts/react/use-effect.md
('useEffect와 정리 함수', 'react', 'JUNIOR',
 '`useEffect`는 컴포넌트를 타이머·네트워크 연결·브라우저 이벤트 같은 React 밖의 외부 시스템과 동기화하는 Hook이다. setup 함수가 돌려준 정리(cleanup) 함수로 연결을 끊는다.',
 'useEffect는 화면이 그려진 뒤 바깥 세상과 연결하는 일을 맡기는 곳이에요. 연결했으면 끊는 방법(정리 함수)도 함께 적어 두면, React가 알맞은 때에 끊어 줘요.', '`useEffect(setup, deps)`는 커밋 뒤 setup을 실행하고, deps 중 하나라도 `Object.is`로 달라지면 이전 cleanup을 먼저 부른 뒤 setup을 다시 부른다. 언마운트 때도 cleanup을 부른다.', 'Effect를 생명주기가 아닌 "외부 시스템과의 동기화" 단위로 정의해, 의존성 변화마다 끊고 다시 잇는 대칭 구조를 강제한다. 대신 의존성을 마음대로 고를 수 없고 불필요한 Effect가 성능 문제의 원인이 되기 쉽다.',
 '## 핵심
- `useEffect(setup, dependencies?)`의 setup은 마운트 때 실행되고, 의존성이 바뀐 커밋마다 이전 값으로 cleanup → 새 값으로 setup 순으로 다시 실행되며, 언마운트 때 cleanup이 한 번 더 실행된다.
- 의존성 배열 `[a, b]`는 처음과 값이 바뀐 뒤에만, `[]`는 처음에만, 배열이 없으면 매 커밋 뒤에 실행된다. 비교는 `Object.is`다.
- Effect 안에서 읽는 props·state·컴포넌트 본문의 변수와 함수는 모두 의존성에 넣어야 한다. 의존성은 고르는 것이 아니다.
- 개발 모드 Strict Mode에서는 첫 setup 전에 setup+cleanup을 한 번 더 실행한다. cleanup이 setup을 정확히 되돌리면 차이가 없다.

## 주의
- 외부 시스템과 동기화하는 일이 아니면 Effect가 필요 없을 가능성이 크다. props로 계산할 수 있는 값을 Effect에서 state로 옮기는 코드가 그런 예다.
- `react-hooks/exhaustive-deps` 린트 경고를 주석으로 끄지 않는다. React가 틀린 의존성으로 동작하게 된다.
- Effect에서 state를 바꾸고 그 state가 다시 의존성이면 무한 루프가 된다. `setCount(c => c + 1)` 같은 업데이터로 의존성을 없앤다.
- 데이터를 가져올 때는 cleanup에서 `ignore = true`로 바꿔 늦게 도착한 응답을 버린다. 응답 순서는 보장되지 않는다.',
 '방에 들어가면 불을 켜고, 나갈 때는 끄는 것과 비슷해요. 컴포넌트가 화면에 나타나면 채팅 서버에 연결하고, 사라지면 연결을 끊어야 하죠. `useEffect` 안에 "켜는 일"을 쓰고, 그 함수가 돌려주는 함수에 "끄는 일"을 쓰면 돼요.

두 번째 인자인 배열에는 Effect가 쓰는 값을 적어요. 그 값이 바뀌면 React가 먼저 불을 끄고 새 값으로 다시 켜 줘요. 채팅방 번호가 바뀌면 이전 방 연결을 끊고 새 방에 연결하는 식이에요.

Vue를 배웠다면 `onMounted`·`onUnmounted`와 `watch`를 합친 것처럼 보일 수 있어요. "언제 실행할까"보다 "무엇과 맞춰 둘까"로 생각하면 더 이해하기 쉬워요.

## 용어
- Effect: 렌더링과 별개로, 타이머·네트워크·브라우저 이벤트처럼 React 밖의 것과 맞추는 코드예요.
- 정리 함수(cleanup): setup이 한 일을 되돌리는 함수예요. 연결을 끊거나 타이머를 지워요.
- 의존성 배열: Effect가 읽는 값의 목록이에요. 이 값이 바뀌면 Effect가 다시 실행돼요.

AI가 만든 코드에서 데이터를 불러오거나 `window`에 이벤트를 다는 곳에서 보게 돼요.', '## 순서
- 마운트: setup 실행.
- 다시 렌더링 후 의존성이 바뀐 커밋: 이전 렌더의 cleanup → 새 렌더의 setup.
- 언마운트: 마지막 cleanup.
- cleanup이 먼저 도는 이유는 이전 값으로 맺은 연결(예: 이전 `roomId`)을 끊어야 새 값으로 다시 맺을 수 있기 때문이다.

## 핵심
- 의존성 배열은 항목 수가 고정되어야 하고 `[roomId, serverUrl]`처럼 인라인으로 쓴다.
- 렌더링 중에 만든 객체·함수는 매번 새 값이라 의존성에 넣으면 매 커밋마다 Effect가 다시 돈다. 그 객체를 Effect 안에서 만들어 원시값만 의존성에 남긴다.
- set 함수는 식별자가 안정적이라 의존성에서 빼도 된다.
- 상호작용이 아닌 Effect는 보통 브라우저가 그린 뒤 실행된다. 화면 깜빡임을 막아야 하면 `useLayoutEffect`를 쓴다.

## 주의
- `async` 함수를 쓰더라도 경쟁 상태를 막는 cleanup이 필요하다. `let ignore = false`를 두고 cleanup에서 `ignore = true`로 바꾼 뒤, 응답을 받으면 `ignore`를 확인한다.
- Effect는 클라이언트에서만 실행되고 서버 렌더링 중에는 실행되지 않는다.
- setup 없이 cleanup만 있는 코드는 문제 신호다.', '`useEffect`의 설계 의도는 Effect를 "외부 시스템과의 동기화"로 좁히는 것이다. 마운트·업데이트를 따로 다루지 않고, 의존성이 바뀔 때마다 끊고 다시 잇게 만들어 cleanup과 setup의 대칭을 강제한다. 개발 모드의 추가 setup+cleanup 사이클은 이 대칭이 깨진 코드를 드러내기 위한 장치다.

포기한 것은 자유로운 의존성 선택이다. 읽는 반응형 값은 모두 의존성이 되며, 빼려면 값이 반응형이 아님을 보여야 한다(컴포넌트 밖으로 옮기기, Effect 안에서 만들기, 업데이터 함수). 최신 값을 읽되 다시 실행하고 싶지 않으면 `useEffectEvent`로 Effect 이벤트를 분리한다.

데이터 가져오기는 대안을 먼저 본다. Effect로 가져오면 서버 렌더링이 안 되고, 네트워크 폭포와 캐시 부재, 보일러플레이트가 따른다. 문서는 프레임워크의 데이터 로딩이나 TanStack Query·useSWR·React Router 같은 클라이언트 캐시를 권한다.

반복되는 Effect는 `useChatRoom`처럼 커스텀 Hook으로 감싸 의도를 드러낸다. `useMemo`·`useCallback`으로 의존성을 고정하는 것은 마지막 수단이다.',
 '// Adapted from react.dev (CC BY 4.0, https://react.dev/reference/react/useEffect)
import { useEffect, useState } from ''react'';

function fetchBio(person) {
  return new Promise((resolve) => {
    setTimeout(() => resolve(person + ''의 소개''), 300);
  });
}

export default function Page({ person }) {
  const [bio, setBio] = useState(null);
  const [seconds, setSeconds] = useState(0);

  useEffect(() => {
    let ignore = false;
    setBio(null);
    fetchBio(person).then((result) => {
      if (!ignore) setBio(result);
    });
    return () => {
      ignore = true; // 늦게 온 이전 person 응답은 버린다
    };
  }, [person]);

  useEffect(() => {
    const id = setInterval(() => {
      setSeconds((s) => s + 1); // 업데이터라 seconds를 의존성에 넣지 않아도 된다
    }, 1000);
    return () => clearInterval(id);
  }, []);

  return (
    <section>
      <p>{bio ?? ''불러오는 중...''}</p>
      <p>{seconds}초 지남</p>
    </section>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/reference/react/useEffect'),

-- data/seed/concepts/react/use-memo-callback.md
('useMemo·useCallback 메모이제이션', 'react', 'SENIOR',
 '`useMemo`는 계산 결과를, `useCallback`은 함수 자체를 다시 렌더링 사이에 캐시해 의존성이 바뀔 때만 새로 만든다. 성능 최적화 용도로만 쓰고, 없어도 올바르게 동작하는 코드여야 한다.',
 'useMemo와 useCallback은 한 번 계산한 결과나 만든 함수를 기억해 두었다가, 재료가 그대로면 다시 만들지 않고 꺼내 쓰는 기능이에요. 화면이 느릴 때 쓰는 속도 개선 도구예요.', '`useMemo(calculateValue, deps)`는 값을, `useCallback(fn, deps)`는 함수를 캐시한다. deps를 `Object.is`로 이전과 비교해 같으면 이전 결과를 돌려주며, Strict Mode 개발 환경에서는 계산을 두 번 부른다.', '메모이제이션은 재계산·재렌더링을 건너뛰는 대신 의존성 관리와 가독성 비용을 낸다. 캐시는 의미 보장이 아니라 React가 버릴 수 있으므로, 동작이 캐시에 의존하면 state나 ref를 써야 한다.',
 '## 핵심
- `useMemo(calculateValue, deps)`는 첫 렌더링에 계산하고, 이후 deps가 `Object.is`로 모두 같으면 저장한 값을 돌려준다.
- `useCallback(fn, deps)`는 `useMemo(() => fn, deps)`와 같다. 함수를 돌려주는 계산을 감싸는 번거로움을 없앤 것이다.
- 쓸모가 있는 경우는 세 가지다. 눈에 띄게 느린 계산이면서 deps가 드물게 바뀔 때, `memo`로 감싼 자식에 props로 넘길 때, 다른 Hook의 의존성일 때.
- `console.time`으로 재서 1ms 이상이면 메모이제이션을 고려한다. 수천 개 객체를 만들거나 돌지 않는다면 대개 비싸지 않다.

## 주의
- 의존성 배열을 빠뜨리면 매 렌더링마다 다시 계산한다. AI 코드에서 `useMemo(() => ...)`만 쓰고 두 번째 인자가 없는 경우를 확인한다.
- 렌더링마다 새로 만드는 객체를 deps에 넣으면 메모이제이션이 매번 깨진다. 그 객체를 계산 안으로 옮긴다.
- 모든 값을 감싸지 않는다. 대부분은 이득도 해도 크지 않지만 읽기 어려워진다.
- 반복문 안에서 `useMemo`를 부를 수 없다. 항목을 컴포넌트로 뽑아 그 최상위에서 부르거나 그 컴포넌트를 `memo`로 감싼다.',
 '수학 숙제에서 긴 계산을 한 번 하고 답을 메모해 두는 것과 비슷해요. 문제의 숫자가 그대로면 메모를 보고 답을 쓰고, 숫자가 바뀌었을 때만 다시 계산하죠.

React 컴포넌트는 다시 렌더링될 때마다 본문 전체가 다시 실행돼요. 그래서 큰 목록을 거르는 계산도 관계없는 값이 바뀔 때마다 다시 돌아요. `useMemo`로 감싸면 재료(의존성)가 그대로일 때 이전 결과를 꺼내 써요. `useCallback`은 계산 결과 대신 함수를 기억해 두는 버전이에요.

Vue의 `computed`가 자동으로 하던 캐시를, React에서는 의존성을 직접 적어 가며 한다고 생각하면 돼요.

## 용어
- 메모이제이션: 계산 결과를 저장해 두고 같은 입력이면 다시 쓰는 기법이에요.
- 의존성 배열: 계산에 쓰는 값의 목록이에요. 이 중 하나라도 바뀌면 다시 계산해요.
- `memo`: props가 그대로면 자식 컴포넌트를 다시 그리지 않게 감싸는 함수예요.

AI가 만든 코드에 `useMemo`·`useCallback`이 아주 많다면, 정말 필요한 곳인지 한 번 따져 볼 만해요.', '## 순서
- 첫 렌더링: 인자 없이 `calculateValue()`를 호출해 결과를 저장하고 돌려준다.
- 다음 렌더링: deps의 각 항목을 이전 값과 `Object.is`로 비교한다. 모두 같으면 저장한 값을, 하나라도 다르면 다시 계산해 저장하고 돌려준다.
- 그래서 `useMemo`는 첫 렌더링을 빠르게 하지 못하고, 업데이트 때 일을 건너뛸 뿐이다.

## 핵심
- 부모가 다시 렌더링되면 자식도 기본적으로 모두 다시 렌더링된다. 자식을 `memo`로 감싸면 props가 같을 때 건너뛰지만, 매번 새 배열·객체·함수를 넘기면 props가 늘 달라 효과가 없다.
- 이때 넘기는 값은 `useMemo`, 넘기는 함수는 `useCallback`으로 같은 참조를 유지한다.
- deps는 계산 안에서 읽는 모든 반응형 값(props, state, 본문의 변수·함수)이고, React 린트가 빠진 것을 검사한다.

## 주의
- `useMemo(() => { matchMode: ''whole'' }, deps)`는 객체가 아니라 함수 본문으로 해석되어 `undefined`를 돌려준다. 명시적으로 `return`을 쓴다.
- 계산 함수는 순수해야 한다. Strict Mode에서 두 번 불려도 결과가 같아야 하며, props를 바꾸는 것은 버그다.
- Effect 의존성으로 쓰는 객체는 `useMemo`보다 Effect 안에서 만드는 것이 낫다.', '설계상 `useMemo`는 성능 최적화일 뿐 의미 보장이 아니다. React는 개발 중 파일 수정, 첫 마운트 중 일시 중단 같은 이유로 캐시를 버릴 수 있고, 앞으로 가상화 목록처럼 화면 밖 항목의 캐시를 버리는 기능도 생길 수 있다. 그래서 값이 유지되어야 동작이 맞는다면 state나 ref를 써야 한다. 코드는 메모이제이션 없이 먼저 올바르게 동작해야 한다.

다른 선택지가 먼저다. 문서는 메모이제이션이 필요 없게 만드는 원칙을 든다. 래퍼가 JSX를 `children`으로 받게 하기, state를 필요한 만큼만 끌어올리기, 렌더링 로직을 순수하게 두기, state를 고치는 불필요한 Effect 없애기, 객체·함수를 Effect 안이나 컴포넌트 밖으로 옮겨 의존성 줄이기다. 그래도 느리면 React DevTools Profiler로 이득을 볼 컴포넌트를 찾는다. React Compiler는 값과 함수를 자동으로 메모이제이션해 수동 `useMemo`의 필요를 줄인다.

위험은 과잉 적용이다. 모든 것을 감싸면 가독성이 떨어지고, 늘 새로 만들어지는 값 하나가 컴포넌트 전체의 메모이제이션을 깨뜨린다. 페이지 일부를 통째로 바꾸는 정도의 거친 상호작용 앱에는 대개 필요 없고, 도형을 움직이는 편집기처럼 세밀한 상호작용에서 효과가 있다.',
 '// Adapted from react.dev (CC BY 4.0, https://react.dev/reference/react/useMemo)
import { memo, useCallback, useMemo, useState } from ''react'';

function filterTodos(todos, tab) {
  return todos.filter((t) => (tab === ''done'' ? t.done : tab === ''active'' ? !t.done : true));
}

const TodoList = memo(function TodoList({ items, onToggle }) {
  return (
    <ul>
      {items.map((t) => (
        <li key={t.id} onClick={() => onToggle(t.id)}>
          {t.done ? ''✔ '' : ''''}{t.text}
        </li>
      ))}
    </ul>
  );
});

export default function TodoPage({ todos, setTodos }) {
  const [tab, setTab] = useState(''all'');
  const [dark, setDark] = useState(false);

  // dark만 바뀔 때는 다시 거르지 않고, TodoList도 같은 items를 받아 건너뛴다
  const visible = useMemo(() => filterTodos(todos, tab), [todos, tab]);

  const handleToggle = useCallback(
    (id) => {
      setTodos((prev) => prev.map((t) => (t.id === id ? { ...t, done: !t.done } : t)));
    },
    [setTodos]
  );

  return (
    <div className={dark ? ''dark'' : ''light''}>
      <button onClick={() => setDark(!dark)}>테마</button>
      <button onClick={() => setTab(''all'')}>전체</button>
      <button onClick={() => setTab(''active'')}>진행 중</button>
      <button onClick={() => setTab(''done'')}>완료</button>
      <TodoList items={visible} onToggle={handleToggle} />
    </div>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/reference/react/useMemo'),

-- data/seed/concepts/react/use-reducer.md
('useReducer 상태 관리', 'react', 'JUNIOR',
 '`useReducer`는 컴포넌트에 reducer를 더하는 React Hook이다. state를 바꾸는 로직을 이벤트 핸들러에서 컴포넌트 밖의 함수 하나로 옮기고, `dispatch(action)`으로 무슨 일이 일어났는지만 알린다.',
 'useReducer는 "무엇을 했는지" 적힌 주문서를 받아 다음 상태를 계산해 주는 계산 담당자를 컴포넌트에 붙이는 Hook이에요. 상태를 바꾸는 규칙을 한곳에 모아 둘 수 있어요.', '`useReducer(reducer, initialArg, init?)`는 `[state, dispatch]`를 돌려준다. `dispatch({ type })`를 부르면 React가 `reducer(state, action)`의 반환값을 다음 state로 저장하고 다시 렌더링한다.', '업데이트 로직을 이벤트 핸들러에서 떼어 순수한 reducer 하나로 모은 설계다. 무슨 일이 일어났는지와 state가 어떻게 바뀌는지를 나눠 얻는 대신, action과 `switch`를 따로 써야 하고 state는 언제나 새 객체로 바꿔야 한다.',
 '## 핵심
- `const [state, dispatch] = useReducer(reducer, initialArg, init?)`는 현재 state와 `dispatch` 함수를 돌려준다.
- `reducer(state, action)`은 순수해야 하고, 현재 state와 action을 받아 다음 state를 반환한다.
- action은 어떤 값이든 되지만, 보통 `{ type: ''added_todo'', text }`처럼 `type`으로 무엇이 일어났는지 표시하고 reducer에 필요한 최소 정보만 담는다.
- `useState`와 매우 비슷하지만 업데이트 로직을 한 함수로 모을 수 있다.

## 주의
- reducer에서 state를 직접 고치지 않는다. `state.age = 43; return state;` 대신 `return { ...state, age: state.age + 1 };`처럼 언제나 새 객체를 반환한다.
- 새 객체를 만들 때 다른 필드를 빠뜨리면 그 필드가 `undefined`가 된다. `...state`로 기존 필드를 복사한다.
- `case`에서 `return`을 빠뜨리거나 action type이 어느 `case`와도 맞지 않으면 state 전체가 `undefined`가 될 수 있다. `switch` 밖에서 `throw Error(''Unknown action: '' + action.type)`으로 알아차린다.',
 '식당을 떠올려 보세요. 손님(이벤트 핸들러)은 주방에 "김밥 하나 추가" 같은 주문서만 건네고, 주방장(reducer)이 정해진 규칙대로 음식을 만들어요. 손님이 직접 주방에 들어가 요리하지 않으니 규칙이 한곳에 모여 있어요.

useReducer도 같아요. 버튼을 누르면 `dispatch({ type: ''added_todo'' })`처럼 "무엇을 했는지"만 알려요. 그러면 React가 reducer 함수에 지금 상태와 그 주문서를 넘기고, reducer가 다음 상태를 계산해 돌려줘요. React는 그 값으로 화면을 다시 그려요.

`useState`와 하는 일은 매우 비슷해요. 상태를 바꾸는 방법이 여러 가지로 늘어나서 이벤트 핸들러마다 흩어지기 시작하면 useReducer로 한곳에 모아 볼 만해요.

## 용어
- reducer: 지금 상태와 action을 받아 다음 상태를 돌려주는 함수예요.
- action: 사용자가 한 일을 설명하는 값이에요. 보통 `type`이 들어 있는 객체예요.
- dispatch: action을 React에 보내는 함수예요.
- 순수 함수: 같은 입력이면 언제나 같은 결과를 내고, 바깥 값을 바꾸지 않는 함수예요.
- Hook: `use`로 시작하는, 컴포넌트에 기능을 붙이는 React 함수예요.
- 이벤트 핸들러: 클릭 같은 일이 생겼을 때 실행되는 함수예요.

할 일 목록, 장바구니, 여러 칸짜리 입력 폼처럼 상태가 바뀌는 경우가 많은 화면에서 보게 돼요.', '## 순서
- 1단계: 컴포넌트 최상위에서 `useReducer(reducer, initialArg)`를 부른다. 초기 state는 `initialArg`이고, 세 번째 인자 `init`를 주면 `init(initialArg)`의 결과가 된다.
- 2단계: 이벤트 핸들러에서 `dispatch({ type: ''changed_draft'', nextDraft })`처럼 action 하나만 넘긴다. `dispatch`는 반환값이 없다.
- 3단계: React가 현재 state와 action을 reducer에 넘기고, 반환값을 다음 state로 저장한 뒤 그 state로 다시 렌더링한다.
- 그래서 `dispatch` 직후에 `state`를 읽으면 여전히 이전 값이다. 다음 값이 필요하면 `reducer(state, action)`을 직접 불러 계산한다.

## 핵심
- `useReducer(reducer, createInitialState(username))`는 매 렌더링 함수를 호출한다. `useReducer(reducer, username, createInitialState)`처럼 초기화 함수를 세 번째 인자로 넘기면 초기화 때만 부른다.
- 새 state가 현재 state와 `Object.is`로 같으면 React는 그 컴포넌트와 자식의 다시 렌더링을 건너뛴다.
- `dispatch`는 식별자가 안정적이라 Effect 의존성에서 빠져 있는 경우가 있다. 넣어도 Effect가 다시 실행되지는 않는다.

## 주의
- 렌더링 중에 조건 없이 dispatch하면 "Too many re-renders" 오류가 난다. 이벤트 핸들러 자리에 `onClick={handleClick()}`처럼 호출 결과를 넘기지 말고 `onClick={handleClick}`처럼 함수를 넘긴다.
- Strict Mode 개발 환경에서는 reducer와 초기화 함수를 두 번 부르고 한 결과를 버린다. 배열에 `push`하는 reducer라면 항목이 두 번 들어가 실수가 드러난다.', '`useReducer`는 state 업데이트 로직을 이벤트 핸들러에서 꺼내 컴포넌트 밖의 함수 하나로 옮긴다. action은 사용자가 한 상호작용 하나를 설명하고, 데이터가 여러 군데 바뀌더라도 action은 하나다. action type 이름은 그 컴포넌트 안에서만 쓰인다.

이 분리를 위해 reducer는 순수해야 한다. 순수해야 하는 것은 컴포넌트·초기화 함수·reducer뿐이고, 이벤트 핸들러는 순수할 필요가 없어 React가 두 번 부르지 않는다.

state를 직접 바꾸지 못하는 것이 대가다. 객체와 배열을 고칠 때마다 새로 만들어야 하므로 코드가 길어진다. 변경 없이 갱신하는 코드가 번거롭다면 문서는 Immer 같은 라이브러리로 줄이는 방법을 예제로 보여 준다.

`useState`와 비교하면 두 Hook은 매우 비슷하다. 업데이트 로직을 한곳에서 읽고 싶을 때 `useReducer`를 고르는 편이 좋다. 자세한 비교는 문서의 "choosing between useState and useReducer" 글이 다룬다.',
 '// Adapted from https://react.dev/reference/react/useReducer (CC BY 4.0)
import { useReducer } from ''react'';

function createInitialState(username) {
  return { draft: '''', nextId: 1, todos: [{ id: 0, text: username + ''의 첫 할 일'' }] };
}

function reducer(state, action) {
  switch (action.type) {
    case ''changed_draft'': {
      return { ...state, draft: action.nextDraft };
    }
    case ''added_todo'': {
      // 이렇게 쓰면 안 됨: state.todos.push(...); return state;
      return {
        draft: '''',
        nextId: state.nextId + 1,
        todos: [...state.todos, { id: state.nextId, text: state.draft }],
      };
    }
    case ''removed_todo'': {
      return { ...state, todos: state.todos.filter((t) => t.id !== action.id) };
    }
  }
  throw Error(''Unknown action: '' + action.type);
}

export default function TodoList({ username }) {
  // 초기화 함수는 세 번째 인자로 넘겨 첫 렌더링에만 부른다
  const [state, dispatch] = useReducer(reducer, username, createInitialState);

  function handleAdd() {
    dispatch({ type: ''added_todo'' });
    // 여기서 state.todos는 아직 이전 값이다
  }

  return (
    <>
      <input
        value={state.draft}
        onChange={(e) => dispatch({ type: ''changed_draft'', nextDraft: e.target.value })}
      />
      <button onClick={handleAdd}>추가</button>
      <ul>
        {state.todos.map((t) => (
          <li key={t.id}>
            {t.text}
            <button onClick={() => dispatch({ type: ''removed_todo'', id: t.id })}>삭제</button>
          </li>
        ))}
      </ul>
    </>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/reference/react/useReducer'),

-- data/seed/concepts/react/use-ref.md
('useRef (값 기억·DOM 접근)', 'react', 'JUNIOR',
 '`useRef`는 렌더링에 필요하지 않은 값을 기억하는 React Hook이다. `current` 속성 하나를 가진 객체를 돌려주며, 값을 바꿔도 다시 렌더링하지 않아 interval ID 저장이나 DOM 노드 접근에 쓴다.',
 'useRef는 컴포넌트가 들고 다니는 작은 주머니예요. 안에 넣은 값은 화면을 다시 그려도 남아 있지만, 값을 바꿔도 화면은 다시 그려지지 않아요.', '`useRef(initialValue)`는 `{ current }` 객체를 돌려주고 매 렌더링 같은 객체를 준다. `ref.current`를 바꿔도 다시 렌더링하지 않으며, JSX의 `ref` 속성에 넘기면 React가 DOM 노드를 채운다.', 'ref는 다시 렌더링을 일으키지 않는 변경 가능한 값을 얻는 대신, React가 그 변화를 모른다. 그래서 렌더링 중에 읽고 쓰면 컴포넌트가 순수 함수라는 React의 기대가 깨진다.',
 '## 핵심
- `const ref = useRef(initialValue)`는 `current`가 초기값인 객체를 돌려주고, 다음 렌더링부터는 같은 객체를 돌려준다. 초기값 인자는 첫 렌더링 뒤 무시된다.
- `ref.current`는 state와 달리 직접 바꿀 수 있다. 바꿔도 React는 컴포넌트를 다시 렌더링하지 않는다. ref는 평범한 JavaScript 객체라서 React가 바뀐 때를 알지 못하기 때문이다.
- `<input ref={inputRef} />`처럼 JSX에 넘기면 React가 DOM 노드를 만들어 화면에 넣은 뒤 `current`에 그 노드를 넣고, 노드가 화면에서 빠지면 `null`로 되돌린다.
- 화면에 보여 줄 값은 ref 대신 state에 둔다.

## 주의
- 렌더링 중에 `ref.current`를 읽거나 쓰지 않는다. 초기화만 예외이고, 그 밖에는 이벤트 핸들러나 Effect에서 읽고 쓴다.
- 직접 만든 컴포넌트는 기본적으로 안쪽 DOM 노드의 ref를 내보내지 않는다. React 19 기준으로는 `ref`를 props로 받아 안쪽 `<input ref={ref} />`에 넘긴다.
- `useRef(new VideoPlayer())`는 첫 렌더링에만 결과를 쓰지만 함수는 매 렌더링 호출된다. 비싼 객체라면 `null`로 시작해 `if (ref.current === null)`일 때만 만든다.',
 'useRef를 컴포넌트 옆에 달린 주머니라고 생각해 보세요. 주머니 안의 쪽지(`ref.current`)는 언제든 꺼내 고쳐 쓸 수 있고, 컴포넌트가 다시 그려져도 사라지지 않아요. 대신 쪽지를 고쳐도 React는 눈치채지 못해서 화면은 그대로예요.

그래서 화면에 보여 줄 필요는 없지만 기억해 둘 값에 잘 맞아요. 예를 들어 스톱워치의 `setInterval`이 돌려준 번호를 넣어 두었다가 멈출 때 꺼내 쓸 수 있어요. 또 `<input ref={inputRef} />`처럼 연결하면 그 입력창 요소를 직접 잡아서 `inputRef.current.focus()`로 커서를 옮길 수 있어요.

화면에 숫자를 보여 줘야 한다면 ref가 아니라 state를 써야 해요. ref 값을 바꿔도 화면이 다시 그려지지 않으니까요.

## 용어
- state: 컴포넌트가 기억하는, 바뀌면 화면이 다시 그려지는 값이에요.
- ref: `current` 속성 하나를 가진 객체예요. 다시 그려져도 같은 객체가 유지돼요.
- 렌더링: React가 컴포넌트 함수를 실행해 화면에 그릴 내용을 계산하는 일이에요.
- DOM 노드: 브라우저 화면에 실제로 만들어진 `<input>` 같은 요소예요.
- interval ID: `setInterval`이 돌려주는 번호예요. `clearInterval`에 넘겨 멈출 때 써요.

입력창에 자동으로 커서를 두거나, 타이머를 멈추는 코드에서 보게 돼요.', '## 순서
- 1단계: 컴포넌트 최상위에서 `const inputRef = useRef(null);`로 선언한다.
- 2단계: `<input ref={inputRef} />`로 연결한다. 첫 렌더링 중에는 아직 DOM 노드가 없으므로 `current`는 초기값 `null`이다.
- 3단계: React가 DOM 노드를 만들어 화면에 넣은 뒤 `current`를 그 노드로 채운다. 그래서 `inputRef.current.focus()`는 이벤트 핸들러나 Effect에서 부른다.
- 노드가 화면에서 빠지면 React가 `current`를 다시 `null`로 바꾼다.

## 핵심
- ref를 쓰면 일반 변수와 달리 다시 렌더링해도 값이 유지되고, state와 달리 바꿔도 다시 렌더링하지 않으며, 컴포넌트 밖 변수와 달리 컴포넌트 복사본마다 따로 저장된다.
- `intervalRef.current = setInterval(...)`로 저장하고 `clearInterval(intervalRef.current)`로 멈춘다.
- 클릭 수처럼 이벤트 핸들러 안에서만 읽고 쓰는 값은 ref에 둬도 된다.

## 주의
- JSX에 `{ref.current}`를 그리면 클릭해도 숫자가 바뀌지 않는다. 렌더링에 쓰는 정보는 state로 옮긴다.
- 자기 컴포넌트 `<MyInput ref={inputRef} />`에 ref를 넘기면 `TypeError: Cannot read properties of null`이 날 수 있다. React 19 문서 기준 해법은 `MyInput`이 `ref`를 props로 받아 안쪽 `<input>`에 넘기는 것이다. React 18 이하 코드에서는 같은 목적으로 `forwardRef`로 감싼 형태를 보게 된다.
- Strict Mode 개발 환경에서는 컴포넌트 함수를 두 번 불러 ref 객체도 두 번 만들고 하나는 버린다. 컴포넌트가 순수하면 동작에 영향이 없다.', 'ref는 다시 렌더링을 일으키지 않는 변경 가능한 저장소이고, React는 `current`가 언제 바뀌었는지 알지 못한다. 문서는 렌더링 중 `ref.current` 읽기·쓰기를 금지한다. React는 컴포넌트 본문이 순수 함수처럼 동작하기를, 즉 props·state·context가 같으면 같은 JSX를 돌려주고 호출 순서와 인자가 다른 호출 결과에 영향을 주지 않기를 기대하는데 렌더링 중 ref 접근이 이 기대를 깨기 때문이다.

규칙을 어겨도 당장은 동작할 수 있다. 문서는 React에 새로 추가되는 기능 대부분이 이 기대에 기댈 것이라고 경고한다. 렌더링 중 무언가를 읽거나 써야 한다면 ref 대신 state를 쓴다.

예외는 초기화다. 결과가 항상 같고 초기화 때만 실행돼서 예외로 허용된다. 타입 검사기에서 매번 null 검사를 피하고 싶으면 `getPlayer()` 같은 함수 안에서 처음 한 번만 만들어 반환하는 패턴도 문서에 있다.',
 '// Adapted from https://react.dev/reference/react/useRef (CC BY 4.0)
import { useRef, useState } from ''react'';

// React 19 문법: ref를 일반 prop처럼 받아 안쪽 <input>에 넘긴다
function MyInput({ value, onChange, ref }) {
  return <input value={value} onChange={onChange} ref={ref} />;
}

export default function Stopwatch() {
  const [startTime, setStartTime] = useState(null);
  const [now, setNow] = useState(null);
  const [memo, setMemo] = useState('''');
  const intervalRef = useRef(null); // 화면에 안 보이는 값: interval ID
  const inputRef = useRef(null); // DOM 노드: 화면에 들어간 뒤 React가 채운다

  function handleStart() {
    setStartTime(Date.now());
    setNow(Date.now());
    clearInterval(intervalRef.current);
    intervalRef.current = setInterval(() => {
      setNow(Date.now());
    }, 10);
  }

  function handleStop() {
    // 이벤트 핸들러에서는 ref를 읽고 써도 된다
    clearInterval(intervalRef.current);
    inputRef.current.focus();
  }

  let secondsPassed = 0;
  if (startTime != null && now != null) {
    secondsPassed = (now - startTime) / 1000;
  }

  return (
    <>
      {/* 화면에 보이는 시간은 state로 계산한다. {intervalRef.current}를 그리지 않는다 */}
      <h1>지난 시간: {secondsPassed.toFixed(3)}초</h1>
      <button onClick={handleStart}>시작</button>
      <button onClick={handleStop}>멈추고 메모하기</button>
      <MyInput value={memo} onChange={(e) => setMemo(e.target.value)} ref={inputRef} />
    </>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/reference/react/useRef'),

-- data/seed/concepts/react/use-state.md
('useState 상태', 'react', 'BEGINNER',
 '`useState`는 컴포넌트에 기억할 값(state)을 추가하는 Hook이다. `[값, set함수]` 쌍을 돌려주고, set 함수를 부르면 다음 렌더링에서 새 값으로 화면을 다시 그린다.',
 'useState는 컴포넌트에 기억할 값(state 변수)을 하나 더해 주는 React Hook이에요. 함께 받은 set 함수로 값을 바꾸면 React가 컴포넌트를 다시 렌더링해요.', '`useState(initialState)`는 현재 state와 set 함수를 돌려준다. set 함수는 다음 값이나 업데이터 함수를 받고, 다음 렌더링을 예약하며, 이벤트 핸들러 안의 여러 호출은 한 번에 묶어 처리된다.', 'state를 읽기 전용 스냅숏으로 두고 교체만 허용해, React가 `Object.is` 비교만으로 다시 그릴지 정할 수 있게 했다. 대신 객체·배열 state는 직접 고치지 못하고 언제나 새 객체로 바꿔 넣어야 한다.',
 '## 핵심
- `const [count, setCount] = useState(0)`처럼 배열 구조 분해로 받고, 이름은 `[something, setSomething]`으로 짓는다.
- 초기값은 첫 렌더링에만 쓰인다. 계산이 무거우면 `useState(createTodos)`처럼 함수 자체를 넘긴다.
- set 함수는 다음 렌더링의 값만 바꾼다. 호출 직후에 변수를 읽으면 여전히 이전 값이다.
- 이전 값을 기준으로 여러 번 바꿀 때는 `setCount(c => c + 1)` 같은 업데이터 함수를 쓴다.

## 주의
- 객체·배열 state를 직접 바꾸지 않는다. `form.name = ''x''; setForm(form)`은 같은 참조라 `Object.is`로 같다고 보고 다시 그리지 않는다. `setForm({ ...form, name: ''x'' })`처럼 새 객체로 바꾼다.
- `onClick={handleClick()}`처럼 렌더링 중에 set을 부르는 핸들러를 호출하면 "Too many re-renders" 오류가 난다. `onClick={handleClick}`으로 함수를 넘긴다.
- `useState`는 컴포넌트나 커스텀 Hook의 최상위에서만 부른다. 반복문·조건문 안에서 부르지 않는다.',
 '`useState`는 컴포넌트에 state 변수를 하나 더해 주는 Hook이에요. `const [count, setCount] = useState(0)`처럼 쓰면 처음 값은 0이 되고, 돌려받은 `setCount`로 값을 바꿀 수 있어요.

값이 적힌 메모장과 그 값을 고치는 펜을 한 쌍으로 받는다고 생각하면 이해하기 쉬워요. set 함수에 새 값을 넘기면 React가 컴포넌트를 다시 렌더링해서 화면이 바뀌어요.

React에서 state는 읽기 전용으로 다뤄요. 그래서 객체를 직접 고치지 말고 `{ ...form }`처럼 새 객체를 만들어 set 함수에 넘겨야 해요.

## 용어
- state 변수: `useState`가 컴포넌트에 더해 주는 값이에요. set 함수로 바꿔요.
- Hook: `useState` 같은 React 함수예요. 컴포넌트나 직접 만든 Hook의 최상위에서만 부를 수 있고, 반복문·조건문 안에서는 부를 수 없어요.
- 다시 렌더링: set 함수가 일으키는 일로, 컴포넌트를 새 state로 다시 그리는 거예요.

처음에는 입력창에 적은 글자나 버튼을 누른 횟수를 state에 담는 예제부터 따라 해 보세요.', '## 핵심
- `useState(initialState)`는 두 값을 가진 배열을 돌려준다. 첫 렌더링의 state는 초기값과 같고, 이후 초기값 인자는 무시된다.
- 함수를 넘기면 초기화 함수로 보고 초기화 때 한 번만 부른다. `useState(createTodos())`처럼 호출 결과를 넘기면 매 렌더링마다 함수가 실행된다.
- 이름은 `[something, setSomething]`처럼 배열 구조 분해로 짓는 것이 관례다.

## 순서
- set을 부르면 값이 즉시 바뀌지 않는다. React는 이벤트 핸들러가 모두 끝난 뒤 쌓인 업데이트를 한 번에 처리해 다시 그린다(배칭).
- 그래서 42에서 `setAge(age + 1)`을 세 번 불러도 43이 된다. 세 번 모두 같은 스냅숏 `age`를 읽기 때문이다.
- `setAge(a => a + 1)`을 세 번 부르면 React가 업데이터를 큐에 넣고 다음 렌더링에서 차례로 적용해 45가 된다.

## 주의
- set 직후 `console.log(count)`는 이전 값을 찍는다. 다음 state 값을 써야 하면 set 함수에 넘기기 전에 `const next = count + 1`처럼 변수에 저장해 둔다.
- 객체·배열을 직접 고친 뒤 같은 참조를 넘기면 `Object.is`로 같다고 보아 업데이트가 무시된다. `{ ...form }`처럼 새 객체로 바꿔 넣는다.
- 개발 모드 Strict Mode에서는 초기화 함수와 업데이터를 두 번 부른다. 함수가 순수하면 동작에 영향이 없고, 두 호출 중 한 결과는 버려진다.', 'state를 불변 스냅숏으로 다루는 설계 덕분에 React는 새 값과 현재 값을 `Object.is`로만 비교해 같으면 그 컴포넌트와 자식의 다시 그리기를 건너뛸 수 있다. 대신 객체와 배열은 직접 고치면 업데이트가 무시되므로, 언제나 새 객체로 바꿔 넣어야 한다.

현재 props·state로 계산할 수 있는 값은 state로 두지 않고 렌더링 중에 계산하며, 비싸면 `useMemo`를 쓴다. 하위 트리 전체를 초기화해야 하면 `<Form key={version} />`처럼 `key`를 바꿔 컴포넌트를 새로 만든다.

이전 렌더링 정보를 담으려 렌더링 중에 set을 부르는 패턴은 조건문 안에서, 현재 렌더링 중인 컴포넌트의 state에만 허용된다. 조건이 빠지면 무한히 다시 그리다 멈춘다. 문서는 이 패턴이 이해하기 어려워 보통 피하는 편이 낫지만 Effect 안에서 state를 갱신하는 것보다는 낫다고 설명한다. 렌더링 중 set을 부르면 React는 그 컴포넌트가 return한 직후, 자식을 그리기 전에 다시 렌더링하므로 자식이 두 번 렌더링되지 않는다.',
 '// Adapted from react.dev (CC BY 4.0, https://react.dev/reference/react/useState)
import { useState } from ''react'';

function createInitialTodos() {
  return [{ id: 1, text: ''문서 읽기'', done: false }];
}

export default function TodoApp() {
  const [todos, setTodos] = useState(createInitialTodos);
  const [text, setText] = useState('''');
  const [count, setCount] = useState(0);

  function handleAdd() {
    const next = { id: Date.now(), text, done: false };
    setTodos([...todos, next]);
    setText('''');
  }

  function handleToggle(id) {
    // 이렇게 쓰면 갱신 안 됨: todo.done = !todo.done; setTodos(todos)
    setTodos(todos.map((t) => (t.id === id ? { ...t, done: !t.done } : t)));
  }

  function handleTriple() {
    setCount((c) => c + 1);
    setCount((c) => c + 1);
    setCount((c) => c + 1);
  }

  return (
    <div>
      <input value={text} onChange={(e) => setText(e.target.value)} />
      <button onClick={handleAdd}>추가</button>
      <ul>
        {todos.map((t) => (
          <li key={t.id} onClick={() => handleToggle(t.id)}>
            {t.done ? ''✔ '' : ''''}{t.text}
          </li>
        ))}
      </ul>
      <button onClick={handleTriple}>+3 ({count})</button>
    </div>
  );
}',
 'PUBLISHED', 'SEED', 'https://react.dev/reference/react/useState'),

-- ───────────── cs ─────────────

-- data/seed/concepts/cs/base64.md
('Base64 인코딩', 'cs', 'BEGINNER',
 'Base64는 바이트 3개를 글자 4개로 옮겨 적어, JSON 문자열·HTTP 헤더·URL처럼 글자만 안전하게 오가는 자리에 이미지나 난수 같은 바이너리를 싣는 표기법이다. 열쇠 없이 누구나 원래 바이트로 되돌릴 수 있어서 보안 수단은 아니다.',
 'Base64는 사진 같은 데이터를 정해진 글자 64가지만으로 다시 받아 적는 방법이에요. 덕분에 글자만 받는 곳에도 실어 보낼 수 있지만, 규칙만 알면 누구나 원래대로 읽을 수 있어서 비밀을 지켜 주지는 않아요.', '바이트 3개를 6비트 4조각으로 나눠 글자 4개로 적고, 모자란 끝은 `=`로 채운다. 자바에서는 용도에 따라 `Base64.getEncoder()`(표준형), `getUrlEncoder()`(URL용), `getMimeEncoder()`(76자마다 줄바꿈)를 골라 쓴다.', 'Base64는 크기를 약 33% 늘리는 대가로 텍스트 전용 통로에 바이너리를 통과시킨다. 글자 표·패딩·줄바꿈·잘못된 글자 처리가 변형마다 달라서, 경계마다 어떤 변형인지 정해 두지 않으면 디코딩 실패나 같은 값의 여러 표현이 생긴다.',
 '## 핵심
- 비트를 6개씩 끊으면 값이 0~63이라 글자 64개짜리 표 하나로 모두 적을 수 있다. 바이트 3개(24비트)가 글자 4개로 딱 떨어지므로, 결과는 원본보다 약 3분의 1 길어진다.
- 입력 길이가 3의 배수가 아니면 끝을 `=`로 채워 4글자 단위를 맞춘다. 바이트가 1개 남으면 `==`, 2개 남으면 `=` 하나가 붙는다. `"VN"`은 `Vk4=`가 된다.
- 표준 표의 `+`·`/`는 URL에서 따로 뜻이 있는 글자다. 그래서 주소·파일 이름에 넣는 변형(base64url)은 그 두 자리에 `-`·`_`를 쓰고, 길이를 따로 알 수 있으면 `=`도 뺀다. JWT의 점으로 나뉜 세 조각이 이 형식이다.

## 주의
- 되돌리는 데 비밀이 필요 없다. 바이브노트의 Access JWT 가운데 조각도 base64url로 풀기만 하면 회원 번호(`sub`)와 역할이 그대로 보인다. 비밀은 HTTPS와 서명·암호화로 지키고, 토큰에는 보여도 되는 값만 넣는다.
- 표준형으로 만든 문자열을 URL용 디코더로 읽거나 그 반대로 읽으면, 문자열에 `+`·`/` 또는 `-`·`_`가 섞여 있는 순간 실패한다. 그런 글자가 없는 값으로 시험하면 통과해서 늦게 발견된다. 주고받는 두 쪽이 같은 변형을 쓰는지 먼저 정한다.
- 엄격한 디코더는 표에 없는 글자(공백·줄바꿈 포함)를 만나면 거부한다. 그런 글자를 건너뛰는 너그러운 디코더를 쓰면 서로 다른 문자열이 같은 바이트로 풀릴 수 있다.',
 '택배 회사가 "글자가 적힌 종이"만 받아 준다고 생각해 보세요. 사진을 보내고 싶으면 사진의 점 하나하나를 약속된 글자로 옮겨 적은 종이를 보내고, 받는 사람은 같은 약속표를 보고 사진을 다시 그려요. 이 약속표가 대문자 26개, 소문자 26개, 숫자 10개, `+`, `/`로 된 64칸짜리 표라서 Base64라고 불러요.

이 약속표는 누구나 알고 있어요. 그래서 Base64로 바꾼 글은 잠긴 상자가 아니라 다른 글씨체로 쓴 편지에 가까워요. 비밀번호를 Base64로 바꿔 보여 주면 비밀번호를 그대로 보여 준 것과 같아요.

바이브노트에 로그인하면 `eyJ`로 시작하는 긴 토큰을 받는데, 이것도 Base64 계열이에요. `{"`로 시작하는 JSON을 바꾸면 거의 언제나 `eyJ`로 시작하거든요.

## 용어
- **인코딩**: 정해진 규칙으로 데이터의 모양을 바꾸는 일이에요. 열쇠가 없어서 누구나 되돌릴 수 있어요.
- **바이너리**: 사진·파일처럼 사람이 읽는 글자가 아닌 바이트 묶음이에요.
- **패딩**: 글자 수를 4의 배수로 맞추려고 끝에 붙이는 `=`예요.

설정 파일이나 요청 헤더에서 영문·숫자가 뒤섞이고 `=`로 끝나는 긴 글자를 보면, 먼저 Base64로 풀어 보세요. 생각보다 많은 정보가 그대로 들어 있을 수 있어요.', '## 순서
`"VN"`(바이트 `0x56 0x4E`)을 직접 바꿔 보면 규칙이 보인다.
1. 바이트를 비트로 펼친다: `01010110 01001110` (16비트).
2. 앞에서부터 6비트씩 자른다: `010101`, `100100`, `1110`. 마지막 조각이 6비트가 안 되면 뒤에 0을 채워 `111000`으로 만든다.
3. 값 21·36·56을 표에서 찾는다. 0~25는 `A-Z`, 26~51은 `a-z`, 52~61은 `0-9`, 62는 `+`, 63은 `/`라서 `V`·`k`·`4`가 된다.
4. 글자가 3개뿐이므로 `=`를 하나 붙여 `Vk4=`로 끝낸다.

## 자바에서 고르기
- `Base64.getEncoder()`·`getDecoder()`: 표준 표, 패딩 있음, 줄바꿈 없음. 디코더는 표 밖 글자가 있으면 `IllegalArgumentException`을 던진다.
- `Base64.getUrlEncoder().withoutPadding()`: `-`·`_`를 쓰고 `=`를 뺀다. JWT 조각이나 쿼리 파라미터에 넣는 값에 쓴다.
- `Base64.getMimeEncoder()`: 76자마다 `\\r\\n`을 넣는다. 짝인 `getMimeDecoder()`는 표 밖 글자를 무시한다.

## 주의
- 줄바꿈은 이메일 첨부(MIME, 76자)나 PEM 인증서 파일(64자)처럼 그 형식이 요구할 때만 넣는다. MIME 인코더 결과를 JSON 응답에 담으면 상대가 기본 디코더로 읽다가 실패한다.
- 문자열과 바이트를 오갈 때는 `StandardCharsets.UTF_8`을 명시한다. 한글 닉네임은 글자당 3바이트라 기본 문자셋이 다르면 깨진다.
- 비밀번호를 Base64로 바꿔 저장하지 않는다. 비밀번호는 BCrypt 같은 단방향 해시로 저장한다.', '## 설계 관점
64라는 숫자는 6비트에서 나왔고, 표의 글자는 오래된 메일 서버나 터미널처럼 7비트 ASCII만 믿을 수 있는 시스템이 건드리지 않는 글자로 골랐다. 그 대가가 4/3배 크기다. 지금도 쓰이는 이유는 같다. JSON·헤더·URL은 여전히 글자만 안전하게 통과시킨다.

## 다른 선택지
- **Base16(hex)**: 바이트당 2글자라 2배로 커지지만 사람이 눈으로 비교하기 쉽다. 해시값을 로그에 남길 때 어울린다.
- **Base32**: 대소문자를 구분하지 않는 곳에 맞고, 5바이트가 8글자가 되어 1.6배로 커진다. OTP 앱에 입력하는 비밀 키가 이 형식이다.
- **Base64를 쓰지 않기**: 파일 업로드처럼 큰 바이너리는 JSON 안에 Base64로 넣기보다 `multipart/form-data`로 그대로 보내는 편이 크기와 메모리 면에서 낫다.

## 위험
- **같은 값의 여러 표현**: 마지막 글자의 남는 비트는 0이어야 정규형인데, 이것을 확인하지 않는 디코더에서는 `Vg==`와 `Vh==`가 같은 바이트로 풀린다. 자바의 `Base64.getDecoder()`도 둘 다 `V` 한 글자로 푼다. 표 밖 글자를 건너뛰는 디코더도 마찬가지다. 인코딩된 문자열끼리 비교하지 말고 디코딩한 바이트를 비교하거나, 처음부터 정규형만 받는다.
- **숨은 데이터**: 무시되는 글자나 비트에 정보를 끼워 넣으면 검사를 통과한 값에 다른 내용이 실릴 수 있다. 기본은 거부로 둔다.
- **크기**: 디코딩 결과는 입력의 약 4분의 3이다. 요청에서 받은 Base64는 디코딩 전에 길이 상한부터 확인한다.',
 'import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class Base64Tour {

    public static void main(String[] args) {
        // 1. 패딩: 2바이트가 남으면 ''='' 하나
        String vn = Base64.getEncoder().encodeToString("VN".getBytes(StandardCharsets.UTF_8));
        System.out.println(vn); // Vk4=

        // 2. 같은 바이트, 다른 변형
        byte[] raw = {(byte) 0xFB, (byte) 0xEF, (byte) 0xBE};
        System.out.println(Base64.getEncoder().encodeToString(raw));    // ++++
        System.out.println(Base64.getUrlEncoder().encodeToString(raw)); // ----

        // 3. JWT 가운데 조각처럼: 열쇠 없이 그대로 읽힌다
        String payload = "{\\"sub\\":\\"42\\",\\"role\\":\\"USER\\"}";
        String part = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        System.out.println(part); // eyJzdWIiOiI0MiIsInJvbGUiOiJVU0VSIn0
        byte[] back = Base64.getUrlDecoder().decode(part);
        System.out.println(new String(back, StandardCharsets.UTF_8)); // {"sub":"42","role":"USER"}

        // 4. 한글은 UTF-8로 명시한다 ("퀴즈" = 6바이트 → 8글자)
        System.out.println(Base64.getEncoder().encodeToString("퀴즈".getBytes(StandardCharsets.UTF_8))); // 7YC07KaI

        // 5. 줄바꿈이 섞이면 기본 디코더는 거부, MIME 디코더는 무시
        String wrapped = "7YC0\\r\\n7KaI";
        try {
            Base64.getDecoder().decode(wrapped);
        } catch (IllegalArgumentException e) {
            System.out.println("기본 디코더: 거부");
        }
        byte[] lenient = Base64.getMimeDecoder().decode(wrapped);
        System.out.println(new String(lenient, StandardCharsets.UTF_8)); // 퀴즈
    }
}',
 'PUBLISHED', 'SEED', 'https://www.rfc-editor.org/rfc/rfc4648'),

-- data/seed/concepts/cs/browser-rendering.md
('브라우저 렌더링 과정', 'cs', 'JUNIOR',
 '브라우저가 받은 HTML·CSS를 픽셀로 바꾸는 과정이다. 문서 구조(DOM)와 스타일 규칙(CSSOM)을 합쳐 보일 요소를 고르고, 위치·크기를 잰 뒤 칠하고 겹친다. 첫 화면이 늦거나 화면이 덜컹거리는 원인을 찾을 때 이 단계를 따라간다.',
 '브라우저는 HTML로 "무엇이 있는지", CSS로 "어떻게 생겼는지"를 알아낸 뒤, 자리를 재고 색을 칠해 화면을 만들어요. 중간에 크기가 바뀌면 자리 재기부터 다시 해요.', '파싱으로 DOM·CSSOM을 만들고, 둘을 합친 렌더 트리로 레이아웃을 계산한 뒤 페인트·합성한다. 일반 `<script>`는 파싱을 멈추고, 크기 변화는 리플로우를 부른다.', '파싱·스크립트 실행·레이아웃이 대부분 메인 스레드 하나에서 차례로 돌기 때문에 한 단계가 길어지면 나머지가 기다린다. 성능 작업은 이 대기 구간을 찾아 메인 스레드에서 일을 덜어내는 것이다.',
 '## 핵심
- 화면이 나오기까지 단계는 크게 넷이다. 파싱(HTML → DOM, CSS → CSSOM), 렌더 트리 구성, 레이아웃, 페인트이며, 레이어가 나뉘어 있으면 마지막에 합성이 붙는다.
- 렌더 트리에는 실제로 화면에 자리를 차지하는 것만 들어간다. `display: none`인 요소는 빠지지만, `visibility: hidden`인 요소는 보이지 않아도 공간을 쓰므로 남는다.
- HTML을 받기 전에도 이름 조회(DNS)와 연결 수립(TCP, HTTPS라면 TLS)이 먼저 끝나야 한다.
- 파서와 별도로 문서를 앞질러 훑는 스캐너가 있어, HTML에 적힌 스타일시트·스크립트·폰트를 일찍 요청해 둔다.

## 주의
- 일반 `<script>` 태그는 내려받고 실행할 때까지 HTML 파싱을 세운다. DOM을 다 만든 뒤 실행해도 되는 스크립트라면 `defer`를, 다른 코드와 순서가 상관없으면 `async`를 검토한다.
- 요소의 크기나 위치가 바뀌면 레이아웃부터 다시 계산한다(리플로우). 이미지처럼 늦게 도착하는 자원은 `width`·`height`로 자리를 먼저 잡아 두는 편이 좋다.
- 첫 화면이 그려진 뒤에도 무거운 스크립트가 돌고 있으면 클릭·입력이 늦게 반응한다.',
 '교실 게시판에 공지를 붙이는 과정을 떠올려 보세요. 먼저 붙일 종이 목록(HTML)을 정리하고, 글씨 색과 크기 같은 꾸미기 규칙(CSS)을 확인해요. 그다음 게시판에서 종이마다 자리를 정하고(레이아웃), 실제로 붙이고 칠해요(페인트).

그런데 사진 한 장이 늦게 도착했는데 크기를 몰라 자리를 안 비워 뒀다면 어떻게 될까요? 사진을 넣느라 이미 붙인 종이를 아래로 밀고 자리를 다시 정해야 해요. 바이브노트 분석 화면에서 결과가 뜨는 순간 아래 글이 툭 밀린다면, 그것도 같은 일이 일어난 거예요.

## 용어
- **파싱**: 글자로 된 코드를 읽어 브라우저가 다룰 수 있는 구조로 바꾸는 일이에요.
- **DOM**: HTML 태그들을 부모·자식 관계의 나무 모양으로 정리한 구조예요. 자바스크립트는 DOM을 바꿔서 화면을 바꿔요.
- **CSSOM**: CSS 규칙을 같은 방식으로 나무 모양으로 정리한 구조예요.
- **레이아웃**: 요소마다 화면 어디에 얼마나 크게 놓일지 계산하는 단계예요. 다시 계산하는 걸 리플로우라고 불러요.
- **페인트**: 계산이 끝난 상자를 글자·색·테두리 같은 실제 픽셀로 칠하는 단계예요.', '## 순서
1. 연결: 도메인을 IP 주소로 바꾸고(DNS), TCP 연결을 맺고, HTTPS라면 TLS로 암호화를 맞춘 뒤 HTML을 요청한다.
2. 파싱: HTML을 앞에서부터 읽어 DOM을 만든다. 일반 `<script>`를 만나면 파싱을 멈추고 스크립트를 받아 실행한다. `defer` 스크립트는 파싱이 끝난 뒤 문서 순서대로, `async` 스크립트는 도착하는 대로 실행된다.
3. 스타일: CSS로 CSSOM을 만들고 DOM과 합쳐 렌더 트리를 만든다.
4. 레이아웃: 뷰포트 너비를 기준으로 각 상자의 크기와 위치를 정한다.
5. 페인트·합성: 상자를 픽셀로 그리고, 별도 레이어로 나뉜 부분을 순서대로 겹친다.

## 왜 이 순서인가
스크립트는 DOM을 고치거나 계산된 스타일을 읽을 수 있다. 그래서 브라우저는 스크립트를 실행하기 전에 앞서 나온 스타일시트를 기다리고, 레이아웃은 각 요소의 스타일이 확정된 다음에야 계산한다. 스타일시트는 HTML 파싱 자체를 막지 않지만, 그 뒤 스크립트 실행을 늦춰 결과적으로 파싱을 늦출 수 있다.

## 주의
- 레이아웃이 바뀌면 그 뒤 페인트와 합성도 다시 한다. 분석 결과 영역처럼 나중에 채워지는 곳은 최소 높이를 잡아 두기를 권한다.
- Vue 같은 SPA는 HTML이 거의 빈 상태로 오고 JS가 실행되어야 DOM이 채워진다. 번들이 크면 첫 화면도, 클릭에 반응하는 시점도 함께 늦어진다.', '## 설계 의도
브라우저는 DOM 조작·스타일 계산·레이아웃·대부분의 스크립트를 메인 스레드 하나에서 처리한다. 스크립트가 DOM을 언제든 바꿀 수 있으니 한 스레드에서 차례로 처리하면 일관성을 지키기 쉽지만, 긴 작업 하나가 입력 처리와 다음 프레임을 모두 붙잡는다.

## 다른 선택지
- 스크립트 로딩 방식: 문서 순서가 중요하면 `defer`, 독립 스크립트면 `async`, 지금 화면에 필요 없는 화면 코드는 라우트 단위로 나눠 나중에 받는다.
- 합성 레이어: `transform`·`opacity` 애니메이션은 레이아웃·페인트를 다시 하지 않고 합성 단계에서 처리될 수 있다. 레이어마다 메모리를 쓰므로 `will-change`는 실제로 움직이는 요소에만 붙인다.
- 서버 렌더링: 첫 HTML에 내용을 담아 보내면 JS 실행 전에 화면이 보이지만, 그 뒤 상호작용을 붙이는 비용은 그대로 남는다.

## 위험
- 레이아웃 값을 읽는 코드(`offsetHeight` 등)와 스타일을 쓰는 코드를 반복문 안에서 번갈아 부르면, 읽을 때마다 브라우저가 레이아웃을 강제로 다시 계산한다.
- DOM 노드 수가 많으면 스타일 계산과 레이아웃 범위가 함께 커진다. 긴 목록은 보이는 부분만 그리는 방식을 검토한다.',
 '# 바이브노트 분석 결과 페이지(/analyses/42)를 처음 열 때

[연결]    DNS로 IP 찾기 → TCP 연결 → TLS → GET /analyses/42
[파싱]    index.html
            <link rel="stylesheet" href="/assets/app.css">   → 미리 요청, 파싱은 계속
            <script src="/assets/legacy-banner.js"></script> → 파싱 멈춤 → 받아 실행 → 재개
            <script type="module" src="/assets/main.js">     → 모듈 스크립트는 defer처럼 동작
          <div id="app"></div>                               → 아직 비어 있음
[스타일]  DOM + CSSOM → 렌더 트리
[레이아웃·페인트] 빈 껍데기 화면
[JS 실행] main.js가 Vue 앱을 띄움 → GET /api/analyses/42
[응답]    카드 목록 DOM 추가
          → 높이를 안 잡은 영역: 아래 내용이 밀림 (레이아웃 → 페인트 → 합성 다시)
          → min-height로 자리를 잡은 영역: 주변 요소는 밀리지 않음
[애니메이션] 카드 펼치기에 transform 사용 → 합성 단계에서 처리 가능',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/ko/docs/Web/Performance/Guides/How_browsers_work'),

-- data/seed/concepts/cs/dns.md
('DNS 이름 해석', 'cs', 'BEGINNER',
 'DNS(도메인 이름 시스템)는 `vibenote.example` 같은 이름을 실제 접속에 필요한 IP 주소로 바꿔 준다. 서버 주소가 바뀌어도 이름은 그대로 두고 레코드만 고치면 되므로, 사용자는 숫자 주소를 몰라도 서비스를 찾는다.',
 'DNS는 가게 이름을 말하면 주소를 알려 주는 안내 데스크예요. 사람은 `vibenote.example`이라는 이름만 기억하고, 컴퓨터는 DNS에게 물어 접속할 숫자 주소(IP 주소)를 받아요.', '조회는 로컬 캐시 → DNS 서버 순서로 간다. `A` 레코드는 이름에 IPv4 주소를, `CNAME`은 이름에 다른 정식 이름을 연결한다. 모든 답에는 TTL이 붙어 그 초 동안만 캐시된다.', 'DNS는 권한 네임 서버를 원본으로 두고 나머지 서버가 답을 TTL 동안 캐시하는 분산 구조다. 질의 부하를 나누는 대가로 변경이 즉시 퍼지지 않으므로, TTL을 운영 도구로 다뤄야 한다.',
 '## 핵심
- 도메인 이름은 점으로 구분한 라벨의 묶음이고, 계층은 오른쪽이 위다. `api.vibenote.example`에서 `example`이 최상위 도메인(TLD), `vibenote`가 그 아래 2단계 도메인, `api`가 서브도메인이다.
- 웹 주소로 쓰는 이름은 `Vibenote.Example`처럼 대문자를 섞어 적어도 같은 이름으로 본다. 라벨 하나는 63자를 넘을 수 없고, 보통 영문자·숫자·하이픈으로 짓되 하이픈을 맨 앞이나 맨 뒤에 두지 않는다.
- 도메인을 등록한 쪽은 그 아래에 `api`·`docs` 같은 서브도메인을 원하는 만큼 만들어 서로 다른 서버로 보낼 수 있다.
- 이름을 찾을 때는 가까운 캐시부터 본다. 내 컴퓨터에 남은 답이 없을 때에만 DNS 서버에 질의가 나간다.

## 주의
- 답은 정해진 시간 동안 여러 곳에 캐시되므로, 레코드를 바꿔도 모든 사용자에게 새 주소가 보이기까지 시간이 걸린다.
- 도메인 비용은 영구 소유가 아니라 1년 같은 기간 단위의 사용료다. 서비스 주소로 쓰는 동안에는 만료일을 일정표에 올려 두고 그 전에 연장한다.',
 '친구에게 "바이브노트 들어가 봐"라고 말하면 친구는 이름만 입력해요. 하지만 컴퓨터끼리는 `203.0.113.10` 같은 숫자 주소로만 서로를 찾아요. 그래서 브라우저는 접속하기 전에 "이 이름의 주소가 뭐예요?"라고 DNS에게 물어봐요.

매번 멀리 물어보면 느리니까, 한 번 받은 답은 잠깐 메모해 둬요. 다음에 같은 이름을 찾으면 메모(캐시)를 먼저 보고, 메모가 없거나 오래되었을 때만 다시 물어요. 그래서 서버 주소를 바꾼 직후에는 예전 메모를 가진 사람이 잠시 옛 주소로 갈 수 있어요.

## 용어
- **IP 주소**: 인터넷에 연결된 기계를 찾아가는 숫자 주소예요. 짧은 IPv4와 더 긴 IPv6가 있어요.
- **도메인 이름**: 사람이 읽기 쉽게 붙인 이름이에요. 점으로 나눈 조각(라벨)으로 이뤄져요.
- **TLD(최상위 도메인)**: 이름의 맨 오른쪽 조각이에요. `.com`, `.kr` 같은 것이에요.
- **서브도메인**: 이름 왼쪽에 조각을 더 붙여 만든 이름이에요. `api.vibenote.example`처럼요.
- **캐시**: 한 번 받은 답을 다시 쓰려고 잠깐 보관해 두는 곳이에요.', '## 레코드
- `A`: 이름 → IPv4 주소. IPv6 주소는 `AAAA`로 따로 둔다.
- `CNAME`: 이름 → 다른 이름. 받은 쪽은 그 정식 이름으로 다시 주소를 찾는다.
- `NS`: 그 도메인의 정보를 최종적으로 책임지는 권한 네임 서버.
- 조회 결과 한 줄은 이름, TTL(초), 클래스(`IN`), 타입, 값의 순서로 읽는다.

## 순서
1. 브라우저가 `api.vibenote.example`을 찾는다. 내 컴퓨터 캐시에 TTL이 남은 답이 있으면 그대로 쓴다.
2. 없으면 설정된 DNS 서버(보통 통신사나 사내 서버)에 묻는다.
3. 답이 `CNAME`이면 가리키는 이름으로 한 번 더 찾아 `A` 레코드에 닿는다.
4. 최종 IP 주소로 연결하고, 받은 답은 TTL만큼 캐시한다.

## 왜 TTL이 중요한가
캐시된 답의 TTL은 남은 시간이라 시간이 지나며 줄어든다. 0이 되면 캐시는 답을 버리고 다시 묻는다. 그래서 주소를 바꾼 뒤 옛 답이 언제 사라질지는 옛 레코드의 TTL로 가늠한다.

## 주의
- 배포 뒤 "어떤 PC에선 되고 어떤 PC에선 안 된다"면 캐시된 옛 답을 의심한다. 질의 결과의 값과 남은 TTL로 확인한다.
- 등록자·만료일 같은 등록 정보는 DNS 레코드가 아니라 `whois` 조회로 본다.', '## 설계 의도
모든 이름을 한 서버가 답하면 그 서버가 병목이자 단일 장애점이 된다. DNS는 도메인마다 권한 서버를 나눠 두고 나머지는 캐시로 답하게 해 부하를 흩는다. 대신 "지금 이 순간의 정답"을 모두가 같이 보지는 못한다.

## 고르는 기준
- TTL: 길게 두면 질의 비용과 지연이 줄고, 짧게 두면 전환이 빠르다. 서버 이전을 앞두고 있다면 적어도 지금 TTL만큼 먼저(하루짜리 TTL이면 하루 이상 앞서) TTL을 낮춰 옛 캐시가 짧은 값으로 바뀌게 하고, 이전이 끝난 뒤 다시 늘리는 순서를 권한다.
- `CNAME`과 `A`: 여러 서브도메인을 한 정식 이름에 묶으면 주소를 한 곳에서만 고치면 되지만, 조회가 한 단계 늘어난다. `CNAME`을 둔 이름에는 다른 레코드를 함께 둘 수 없어서, `NS`·`SOA`가 있어야 하는 도메인 꼭대기(`vibenote.example`)에는 보통 `A`를 쓴다.

## 위험
- 레코드 변경이 몇 시간에 걸쳐 퍼질 수 있으니 시연·발표 직전에 DNS를 바꾸는 일정은 피하는 편이 좋다.
- 갱신 기한을 놓치면 이름 자체를 잃을 수 있고, 그 이름에 걸린 메일·API 주소도 함께 끊긴다.',
 '# 바이브노트 도메인 조회 (주소·TTL 값은 출력 예시)

# 1) 서브도메인이 CNAME으로 정식 이름을 가리키는 경우
dig api.vibenote.example A +noall +answer
# api.vibenote.example.  300   IN  CNAME  vibenote.example.
# vibenote.example.      1800  IN  A      203.0.113.10

# 2) 같은 질의를 1분 뒤 다시 하면 캐시된 답의 남은 TTL이 줄어 있다
dig vibenote.example A +noall +answer
# vibenote.example.      1740  IN  A      203.0.113.10

# 3) IPv6 주소는 AAAA로 따로 묻는다
dig vibenote.example AAAA +short

# 4) 이 도메인의 권한 네임 서버 목록
dig vibenote.example NS +short

# 5) 특정 DNS 서버에 직접 물어 캐시 차이를 비교
dig @1.1.1.1 vibenote.example A +short

# 6) 등록자·만료일은 whois
whois vibenote.example',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/en-US/docs/Learn_web_development/Howto/Web_mechanics/What_is_a_domain_name'),

-- data/seed/concepts/cs/hash-table.md
('해시 테이블과 equals·hashCode', 'cs', 'JUNIOR',
 '해시 테이블은 키에서 계산한 해시 값으로 저장 칸(버킷)을 곧바로 골라, 평균적으로 상수 시간에 넣고 찾는 자료구조다. 자바 `HashMap`에서는 키의 `hashCode()`가 칸을 고르고 `equals()`가 같은 키인지 가린다.',
 '해시 테이블은 공연장 물품 보관소와 비슷해요. 맡긴 물건의 번호표 숫자로 걸어 둘 자리를 바로 정하니, 찾을 때도 모든 자리를 뒤지지 않고 그 자리만 보면 돼요.', '`HashMap`은 `hashCode()`로 버킷을 고르고 `equals()`로 키를 확정한다. 두 메서드는 같은 필드로 함께 재정의하고, 해시 계산에 쓰는 필드는 맵에 넣은 뒤 바꾸지 않는다. 항목이 용량 × load factor를 넘으면 버킷을 늘려 다시 나눈다.', '해시 테이블은 순서와 최악의 경우 성능을 내주고 평균 상수 시간 조회를 얻는다. 그 평균은 키의 해시가 고르게 퍼지고 키가 바뀌지 않는다는 가정 위에 서 있으므로, 키 타입 설계가 곧 성능 설계다.',
 '## 핵심
- 찾기는 두 단계로 나뉜다. `hashCode()`로 후보 버킷을 하나로 좁히고, 그 안에서 `equals()`로 정말 같은 키를 고른다.
- 그래서 `equals()`가 같다고 보는 두 객체는 `hashCode()`도 같아야 한다. 둘 중 하나만 재정의한 클래스를 키로 쓰면 같은 내용의 키로 값을 다시 꺼내지 못한다.
- 항목 수가 "용량 × load factor"를 넘으면 버킷 배열을 키우고 항목을 다시 나눈다. 기본 생성자로 만들면 용량 16, load factor 0.75에서 시작한다.
- `HashMap`은 `null` 키 하나와 `null` 값을 받아 주고, 순회 순서는 약속하지 않는다.

## 주의
- 맵에 넣은 뒤 키 객체의 필드를 바꾸면, 그 필드가 `hashCode()` 계산에 쓰이는 한 그 항목을 다시 찾지 못한다. 키는 record처럼 값이 바뀌지 않는 타입으로 두는 편이 좋다.
- `HashMap`은 스스로 동기화하지 않는다. 여러 스레드가 항목을 넣고 빼는 맵이라면 `ConcurrentHashMap`이나 `Collections.synchronizedMap`을 검토하기를 권한다.',
 '공연장 물품 보관소를 떠올려 보세요. 직원은 가방을 받으면 번호표 숫자를 보고 "37번 걸이"처럼 자리를 바로 정해요. 나중에 번호표를 내밀면 37번 걸이만 확인하면 되니 금방 찾아요. 해시 테이블도 키에서 숫자(해시 값)를 계산해 넣을 칸을 정하고, 꺼낼 때도 같은 계산으로 그 칸만 열어 봐요.

한 걸이에 가방이 여러 개 걸릴 때도 있어요. 그러면 그 걸이에 있는 가방의 이름표를 하나씩 대조해 주인 것을 골라요. 자바에서는 칸 번호를 계산하는 일을 `hashCode()`가, 이름표를 대조하는 일을 `equals()`가 맡아요.

예제의 `TagOnly`는 이 두 메서드를 만들지 않은 클래스예요. 그래서 글자가 똑같은 "트랜잭션" 키를 새로 만들어 찾으면, 자바는 다른 물건으로 보고 `null`을 돌려줘요. `ConceptKey` record는 두 메서드를 자동으로 만들어 주니 같은 내용이면 같은 키로 찾아져요.

## 용어
- **키와 값**: 맵에 넣는 짝이에요. 키로 값을 찾아요. 예제에서는 개념(`ConceptKey`)이 키, 틀린 횟수가 값이에요.
- **해시 값**: 키에서 계산한 정수예요. 어느 칸에 넣을지 정하는 데 써요.
- **버킷**: 해시 테이블 안의 저장 칸이에요.
- **충돌**: 서로 다른 키가 같은 칸으로 가는 일이에요. 이때 `equals()`로 하나씩 비교해요.
- **record**: 값을 담는 클래스를 짧게 만드는 자바 문법이에요. `equals()`와 `hashCode()`를 알아서 만들어 줘요.

## 언제 보게 되나
- 개념별 오답 수나 회원별 점수를 `Map`에 모으는 코드에서 만나요.
- 직접 만든 클래스를 `Map` 키나 `Set` 원소로 넣었는데 다시 찾으면 `null`이나 `false`가 나올 때 이 개념이 필요해요.', '## 예제로 보는 규칙
1. `TagOnly`는 `Object`의 기본 `equals()`·`hashCode()`를 그대로 쓴다. 기본 구현은 객체의 동일성을 보므로, 내용이 같아도 새로 만든 키로는 값을 찾지 못한다.
2. `ConceptKey` record는 구성 요소(`category`, `name`)로 두 메서드를 만든다. `merge(key, 1, Integer::sum)`을 두 번 부르면 같은 항목의 값이 1, 2로 쌓인다.
3. `MutableTag`는 두 메서드를 바르게 재정의했지만 `name`이 바뀔 수 있다. `put` 뒤에 `name`을 고치면 `get`은 새 해시로 다른 자리를 찾아 `null`을 돌려주고, 옛 항목은 맵 안에 남아 `size()`에 그대로 잡힌다.
4. `memo.put("record", null)`처럼 값이 `null`인 항목은 `get`만으로 "키 없음"과 구분되지 않는다. `containsKey`로 확인하거나 `getOrDefault`로 기본값을 정한다.

## 용량과 재해싱
- 항목 수가 용량 × load factor를 넘을 때마다 버킷 배열을 대략 두 배로 늘리고 모든 항목을 다시 나눈다. 넣을 개수를 미리 안다면 `new HashMap<>(64)`처럼 처음 용량을 넉넉히 주어 이 작업을 줄일 수 있다.
- 다만 용량을 키우는 것이 공짜는 아니다. `keySet()`이나 `entrySet()`으로 맵을 돌 때는 비어 있는 버킷까지 훑으므로, 항목은 몇 개인데 용량만 수천인 맵은 순회가 쓸데없이 길어진다. 넣을 개수에 맞춰 용량을 정한다.

## 주의
- `equals()`를 재정의할 때는 같은 필드로 `hashCode()`도 만든다. `Objects.hash(...)`나 record를 쓰면 실수가 줄어든다.
- for-each로 키를 도는 중에 `map.remove(...)`를 부르면 `ConcurrentModificationException`이 날 수 있다. 조건 삭제는 `map.keySet().removeIf(...)`나 반복자의 `remove()`로 한다.', '## 설계 판단
해시 테이블은 "키를 숫자로 바꿔 자리를 계산한다"는 한 가지 아이디어로 평균 상수 시간을 얻는다. 대신 그 숫자가 고르게 퍼진다는 가정에 성능을 통째로 건다. 예제의 `MutableTag`처럼 키가 바뀌거나, 모든 키가 몇 안 되는 해시 값으로 몰리면 같은 버킷의 비교가 길어져 상수 시간이라는 전제가 무너진다. `HashMap`은 충돌한 키가 `Comparable`이면 비교 순서를 이용해 피해를 줄일 수 있지만, 이것은 보험이지 해시 품질을 대신하지 않는다.

## 다른 선택지
- **순서가 필요할 때**: 넣은 순서를 지켜야 하면 `LinkedHashMap`, 키 정렬 순서가 필요하면 `TreeMap`을 고른다. `TreeMap`은 조회가 로그 시간으로 느려지는 대신 범위 조회를 얻는다.
- **동시성**: 공유 맵에서 "읽고 고치기"가 섞인다면 맵을 바깥에서 잠그는 것보다 `ConcurrentHashMap`의 `merge`·`compute` 같은 원자적 메서드를 쓰는 편이 경계가 분명하다.
- **load factor 조정**: 값을 낮추면 버킷이 늘어 충돌이 줄지만 메모리를 더 쓰고, 높이면 그 반대다. 측정 근거 없이 기본값 0.75를 바꾸지 않기를 권한다.

## 위험
- 외부 입력(요청 파라미터, 업로드된 파일 이름 등)을 그대로 키로 쓰면, 일부러 같은 해시를 내는 입력을 대량으로 보내 조회를 느리게 만드는 공격 여지가 생긴다. 입력 개수에 상한을 두는 편이 안전하다.
- 응답 JSON 순서나 테스트 기대값을 `HashMap` 순회 순서에 기대면, 용량이 바뀌거나 JDK가 바뀔 때 결과가 달라질 수 있다.',
 'import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class ConceptCounter {

    // 1) equals·hashCode를 재정의하지 않은 키: 같은 내용이라도 다른 키로 본다
    static final class TagOnly {
        final String name;
        TagOnly(String name) { this.name = name; }
    }

    // 2) 바뀔 수 있는 필드로 hashCode를 만든 키
    static final class MutableTag {
        String name;
        MutableTag(String name) { this.name = name; }

        @Override
        public boolean equals(Object o) {
            return o instanceof MutableTag t && Objects.equals(name, t.name);
        }

        @Override
        public int hashCode() { return Objects.hashCode(name); }
    }

    // 3) record는 구성 요소로 equals·hashCode를 만들고 필드가 final이다
    record ConceptKey(String category, String name) { }

    public static void main(String[] args) {
        Map<TagOnly, Integer> broken = new HashMap<>();
        broken.put(new TagOnly("트랜잭션"), 3);
        System.out.println(broken.get(new TagOnly("트랜잭션")));        // null

        Map<ConceptKey, Integer> wrong = new HashMap<>(64);             // 처음 용량을 넉넉히
        wrong.merge(new ConceptKey("spring", "트랜잭션"), 1, Integer::sum);
        wrong.merge(new ConceptKey("spring", "트랜잭션"), 1, Integer::sum);
        System.out.println(wrong.get(new ConceptKey("spring", "트랜잭션"))); // 2

        MutableTag tag = new MutableTag("인덱스");
        Map<MutableTag, String> notes = new HashMap<>();
        notes.put(tag, "복습 필요");
        tag.name = "조인";                                               // 넣은 뒤 키를 바꿈
        System.out.println(notes.get(tag));                             // null: 다른 해시로 찾는다
        System.out.println(notes.size());                               // 1: 항목은 남아 있다

        // 값이 null인 항목과 없는 키는 get만으로 구분되지 않는다
        Map<String, String> memo = new HashMap<>();
        memo.put("record", null);
        System.out.println(memo.get("record") + " " + memo.containsKey("record")); // null true
        System.out.println(memo.getOrDefault("enum", "메모 없음"));                 // 메모 없음
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/HashMap.html'),

-- data/seed/concepts/cs/http-caching.md
('HTTP 캐싱 (Cache-Control·ETag)', 'cs', 'JUNIOR',
 'HTTP 캐싱은 받은 응답의 복사본을 두고 같은 요청에 다시 쓰는 방식이다. 서버는 응답 헤더 `Cache-Control`로 보관 규칙을 알리고, `ETag` 같은 검증 값으로 "아직 같은 내용인지"를 싸게 확인하게 해 왕복과 전송량을 줄인다.',
 '캐싱은 한 번 받은 파일을 브라우저가 보관함에 넣어 두었다가 다시 꺼내 쓰는 거예요. 서버는 "며칠 써도 된다", "쓸 때마다 물어봐라" 같은 보관 규칙을 함께 보내 줘요.', '`max-age` 동안은 캐시에서 바로 쓰고, 지나면 `If-None-Match`(또는 `If-Modified-Since`)로 재검증해 `304`면 복사본을 다시 쓴다. 저장 범위는 `private`·`public`, 저장 여부는 `no-store`로 정한다.', '캐시 정책은 응답마다 "변경을 얼마나 늦게 알아도 되는가"를 정하는 일이다. 내용이 바뀌면 주소도 바뀌는 자원은 길게, 같은 주소에서 내용이 바뀌는 자원은 재검증으로, 민감한 응답은 저장 금지로 나눠 고른다.',
 '## 핵심
- 복사본이 쓸 수 있는 상태(신선)인 동안에는 서버에 묻지 않고 쓴다. 신선한 기간은 `Cache-Control: max-age=<초>`로 주며, 함께 온 `Expires`보다 우선한다.
- 기간이 지난(낡은) 복사본은 바로 버리지 않는다. 검증 값을 실어 서버에 확인하고, 그대로라면 서버가 본문 없는 `304 Not Modified`로 답해 복사본을 다시 쓰게 한다.
- 검증 값은 두 가지다. 응답의 `ETag`를 요청의 `If-None-Match`로, `Last-Modified`를 `If-Modified-Since`로 돌려보낸다.
- 보관 장소는 그 사용자의 브라우저(사설 캐시)일 수도, 여러 사용자가 거치는 프록시·CDN(공유 캐시)일 수도 있다.

## 주의
- `no-cache`는 저장 금지가 아니다. 저장은 하되 쓸 때마다 서버 확인을 거치라는 뜻이고, 아예 남기지 말라는 지시는 `no-store`다.
- 응답에 캐시 헤더가 없어도 브라우저는 `Last-Modified`를 근거로 신선한 기간을 스스로 추정할 수 있다. 원하는 동작이 있다면 헤더로 분명히 적어 두기를 권한다.',
 '도서관 책을 빌려 집 책장에 꽂아 둔다고 생각해 보세요. 반납일 전까지는 도서관에 가지 않고 집에서 바로 펴 봐요. 반납일이 지나면 도서관에 전화해서 "개정판 나왔나요?" 하고 물어요. 안 나왔다면 "계속 보셔도 돼요"라는 말만 들으면 되니, 책을 다시 들고 올 필요가 없어요.

브라우저도 같아요. 바이브노트 화면의 CSS·JS·이미지를 한 번 받으면 보관해 두고, 기간이 남아 있으면 그대로 써요. 기간이 지나면 서버에 짧게 확인만 하고, 바뀐 게 없으면 파일 전체를 다시 받지 않아요.

## 용어
- **캐시**: 다시 쓰려고 보관해 둔 응답 복사본이에요.
- **헤더**: 요청과 응답에 붙는 설명 줄이에요. 본문 앞에 와요.
- **Cache-Control**: 응답을 얼마나, 어디에 보관할지 알려 주는 헤더예요.
- **ETag**: 응답 내용에 붙는 버전 표시예요. 내용이 바뀌면 값도 달라져요.
- **304**: "바뀐 것 없으니 가지고 있는 걸 쓰세요"라는 짧은 응답 코드예요.', '## 순서
1. 첫 요청에 서버가 `200` 본문과 함께 `Cache-Control: private, max-age=30`, `ETag: "rv-7"`을 보낸다. 브라우저가 저장한다.
2. 30초 안에 같은 요청이 오면 네트워크를 쓰지 않고 저장본으로 답한다.
3. 30초가 지나면 같은 요청에 `If-None-Match: "rv-7"`을 붙여 보낸다.
4. 서버의 현재 값도 `"rv-7"`이면 `304`를 돌려주고, 브라우저는 저장본의 신선한 기간을 새로 시작한다. 값이 다르면 새 `200` 본문이 온다.

## 왜 두 단계인가
신선한 기간에는 요청 자체가 없어 가장 빠르고, 기간이 지난 뒤에도 본문을 다시 받는 대신 짧은 확인으로 끝낼 수 있다. 두 검증 값 중 `ETag`는 내용 단위로 비교하고, `Last-Modified`는 초 단위 시각이라 1초 안의 여러 변경을 구분하지 못한다.

## 주의
- `Vary` 헤더에 적힌 요청 헤더 값이 다르면 다른 응답으로 취급해 따로 저장한다. 값이 다양한 헤더를 넣으면 저장본이 잘게 나뉜다.
- `must-revalidate`가 붙으면 낡은 복사본을 확인 없이 쓰지 못한다.
- 빌드가 파일 이름에 해시를 붙이면 `index.html` 속 링크도 새 이름으로 바뀌어야 한다. 그래서 `index.html` 자체는 오래 캐시하지 않는다.', '## 설계 의도
HTTP 캐시는 정확성과 속도 사이의 손잡이를 응답마다 서버가 쥐게 한다. 클라이언트 코드를 고치지 않고 헤더만으로 정책을 바꿀 수 있다는 점이 장점이고, 그만큼 헤더 실수가 곧 데이터 노출이나 늦은 반영으로 이어진다.

## 고르는 기준
- 주소에 내용 해시를 넣은 정적 파일: 주소가 같으면 내용도 같으므로 1년 같은 긴 `max-age`를 줄 수 있다. 배포는 새 주소를 가리키는 HTML만 바꾸면 끝난다.
- 같은 주소에서 내용이 바뀌는 HTML·API: `no-cache`와 `ETag`로 저장은 하되 매번 확인한다. 왕복은 남지만 본문 전송은 줄일 수 있다.
- 로그인 사용자 전용 응답: `private`로 공유 캐시를 막는다. 토큰·개인정보가 담긴 응답은 `no-store`.

## 위험
- 사용자별 응답에 `public`을 붙이거나 범위를 빠뜨리면, 중간 공유 캐시가 한 사람의 응답을 다른 사람에게 돌려줄 위험이 생긴다.
- 캐시 저장본은 공간이 차면 밀려날 수 있다. 캐시를 오프라인 저장소처럼 믿는 설계는 피하는 편이 좋다.',
 '### 1) 빌드 해시가 붙은 JS: 주소가 바뀌면 새 파일이므로 길게 보관
GET /assets/review-plan-8c21d0.js HTTP/1.1
Host: vibenote.example

HTTP/1.1 200 OK
Content-Type: text/javascript
Cache-Control: public, max-age=31536000, immutable

### 2) 앱 진입 HTML: 저장하되 매번 확인
GET / HTTP/1.1
Host: vibenote.example

HTTP/1.1 200 OK
Content-Type: text/html; charset=UTF-8
Cache-Control: no-cache
ETag: "build-1206"

### 3) 오늘 복습 계획 API(정책 예시): 이 사용자 브라우저에만 30초
###    스프링 시큐리티는 따로 정하지 않으면 API 응답에 no-store 계열 헤더를 붙이므로, 이렇게 하려면 직접 설정한다
GET /api/review-plans/today HTTP/1.1
Host: vibenote.example
Authorization: Bearer <Access JWT>

HTTP/1.1 200 OK
Content-Type: application/json
Cache-Control: private, max-age=30
ETag: "rv-7"

### 4) 30초 뒤: 검증 값만 보내 확인, 변화 없으면 본문 없이 304
GET /api/review-plans/today HTTP/1.1
Host: vibenote.example
Authorization: Bearer <Access JWT>
If-None-Match: "rv-7"

HTTP/1.1 304 Not Modified
ETag: "rv-7"

### 5) 로그인 응답(토큰 포함): 어디에도 남기지 않음
POST /api/auth/login HTTP/1.1
Host: vibenote.example

HTTP/1.1 200 OK
Content-Type: application/json
Cache-Control: no-store',
 'PUBLISHED', 'SEED', 'https://developer.mozilla.org/ko/docs/Web/HTTP/Guides/Caching'),

-- data/seed/concepts/cs/http-message.md
('HTTP 메시지 구조 (요청 줄·헤더·본문)', 'cs', 'JUNIOR',
 'HTTP/1.1 메시지는 시작 줄(요청 줄이나 상태 줄), 헤더 필드 줄들, 빈 줄, 선택적인 본문 순서로 이루어진다. 본문 끝은 `Content-Length`나 `Transfer-Encoding: chunked`로 알려야 한 연결에서 다음 메시지를 이어 읽을 수 있다.',
 'HTTP 메시지는 택배 상자와 같아요. 맨 위 한 줄에 무엇을 원하는지(또는 결과가 어떤지) 적고, 그 아래 메모(헤더)를 붙인 뒤, 한 줄을 비우고 내용물(본문)을 넣어요.', '요청은 `GET /path HTTP/1.1` 요청 줄, 응답은 `HTTP/1.1 200 OK` 상태 줄로 시작하고 `이름: 값` 헤더 줄과 빈 줄 뒤에 본문이 온다. 본문 길이는 `Content-Length` 또는 `Transfer-Encoding: chunked`로 정한다.', 'HTTP/1.1은 텍스트 기반 문법을 유지하면서 본문 경계를 길이나 chunked로 명시해 연결을 재사용한다. 이 경계를 중간 서버마다 다르게 해석하면 request smuggling 같은 공격 통로가 된다.',
 '## 핵심
- 요청 줄은 `메서드 SP 요청 대상 SP HTTP 버전`이다. 서버에 직접 보낼 때 요청 대상은 경로와 쿼리만 쓰고(`GET /where?q=now HTTP/1.1`), 호스트는 `Host` 헤더로 보낸다.
- 상태 줄은 `HTTP 버전 SP 상태 코드 SP [이유 문구]`다. 이유 문구는 번역되거나 중간에서 덮어써질 수 있어 클라이언트는 무시해야 한다.
- 헤더 필드 줄은 `이름: 값` 모양이고 이름은 대소문자를 구분하지 않는다. 이름과 콜론 사이에는 공백을 둘 수 없다.
- 줄 끝은 CRLF이며, CRLF만 있는 빈 줄이 헤더 부분의 끝을 알린다.
- HTTP/1.1은 기본으로 지속 연결을 써서 한 연결로 여러 요청과 응답을 주고받는다. `Connection: close`가 있으면 그 응답 뒤에 연결이 닫힌다.

## 주의
- `Content-Length`와 `Transfer-Encoding`을 한 메시지에 함께 보내지 않는다. 둘 다 오면 `Transfer-Encoding`이 우선하고, request smuggling 시도일 수 있어 오류로 다루는 편이 좋다.
- `Content-Length`보다 적은 바이트를 받은 채 연결이 끊기면 받는 쪽은 메시지를 불완전한 것으로 보고 연결을 닫아야 한다. 길이는 손으로 계산하기보다 라이브러리가 계산하게 두기를 권한다.
- 메시지는 유니코드 문자열이 아니라 US-ASCII 상위 집합 인코딩의 바이트로 파싱해야 한다. 문자열로 먼저 바꾸면 잘못된 멀티바이트 처리 때문에 보안 취약점이 생길 수 있다.',
 'HTTP 메시지를 택배 상자로 생각해 보세요. 상자 맨 위에 송장이 있어요. 요청이면 "이 주소의 물건을 가져다주세요"처럼 무엇을 원하는지, 응답이면 "잘 처리했어요"처럼 결과를 적어요. 그 아래에는 "내용물은 JSON이에요", "크기는 18바이트예요" 같은 메모(헤더)를 여러 장 붙여요. 메모가 끝났다는 표시로 한 줄을 비우고, 그 뒤에 내용물(본문)을 넣어요.

받는 쪽은 상자가 어디서 끝나는지 알아야 다음 상자를 열 수 있어요. 그래서 메모에 크기를 적거나(`Content-Length`), 크기를 미리 모르면 작은 상자 여러 개에 나눠 담고 각각 크기를 적은 뒤 빈 상자(크기 0)로 끝을 알려요(chunked).

## 용어
- **요청 줄**: 요청 메시지의 첫 줄이에요. `GET /api/posts HTTP/1.1`처럼 생겼어요.
- **상태 줄**: 응답 메시지의 첫 줄이에요. `HTTP/1.1 200 OK`처럼 생겼어요.
- **헤더**: `이름: 값` 모양의 메모 줄들이에요.
- **본문**: 실제로 주고받는 내용물이에요. 없을 수도 있어요.
- **CRLF**: 줄을 끝내는 두 글자(캐리지 리턴과 줄바꿈)예요.
- **지속 연결**: 연결 하나로 요청과 응답을 여러 번 주고받는 방식이에요.

개발자 도구 네트워크 탭의 Headers 화면, 스프링 컨트롤러에서 `@RequestHeader`로 헤더 값을, `@RequestBody`로 본문을 받을 때 이 구조를 보게 돼요.', '## 순서
받는 쪽은 메시지를 다음 순서로 읽는다.
1. 시작 줄을 읽어 메서드·요청 대상·버전(응답이면 버전·상태 코드)을 얻는다.
2. 빈 줄이 나올 때까지 헤더 필드 줄을 이름별로 읽는다.
3. 헤더를 보고 본문이 있는지, 길이가 얼마인지 정한다.
4. 정한 길이만큼(또는 연결이 닫힐 때까지) 본문을 스트림으로 읽는다.

## 왜 이 순서인가
본문 길이를 알려 주는 정보가 헤더에 있으므로, 헤더를 다 읽기 전에는 본문이 어디서 끝나는지 알 수 없다.

## 본문 길이를 정하는 규칙
- HEAD 요청에 대한 응답과 1xx·204·304 응답은 헤더 뒤 빈 줄에서 끝나며 본문이 없다.
- `Transfer-Encoding`의 마지막 코딩이 chunked면 크기가 0인 청크가 올 때까지 읽는다. 청크 크기는 16진수다.
- 그렇지 않고 유효한 `Content-Length`가 있으면 그 바이트 수만큼 읽는다.
- 요청에 둘 다 없으면 본문 길이는 0이다. 응답에 둘 다 없으면 서버가 연결을 닫을 때까지 읽는다.

## 주의
- 지속 연결에서 서버는 요청 본문을 끝까지 읽거나 응답 뒤에 연결을 닫아야 한다. 남은 바이트가 다음 요청으로 잘못 해석되기 때문이다.
- 헤더 이름과 콜론 사이에 공백이 있는 요청은 서버가 400으로 거부해야 한다. `Content-Type : x`가 아니라 `Content-Type: x`로 쓴다.', 'RFC 9112는 HTTP/1.1의 문법과 연결 관리만 다루고, 의미는 RFC 9110에 따로 둔다. HTTP/1.1은 기존 텍스트 문법을 유지하면서 고정 길이와 chunked라는 길이 기반 구분자, 기본 지속 연결을 더했다. chunked는 크기를 모르는 스트림을 길이가 정해진 버퍼 여러 개로 보내, 연결을 유지한 채 받는 쪽이 끝을 알게 한다. 연결을 닫아 끝을 알리는 응답은 HTTP/1.0 호환용으로 남았지만, 정상 종료와 네트워크 끊김을 구분할 수 없어 서버는 가능하면 길이나 인코딩으로 끝을 알려야 한다.

## 다른 선택지
- **`Content-Length` vs chunked**: 길이를 미리 알면 요청에는 `Content-Length`를 쓰는 편이 낫다. 게이트웨이가 길이를 먼저 요구해 chunked 요청에 411(Length Required)을 돌려주는 서비스가 있기 때문이다. 클라이언트는 서버가 HTTP/1.1 이상을 처리한다고 알 때만 chunked를 써야 한다.
- **파이프라이닝**: 응답을 기다리지 않고 요청을 이어 보낼 수 있지만, 서버는 받은 순서대로 응답해야 한다.

## 위험
- request smuggling은 수신자들 사이의 파싱 차이를 이용해 무해해 보이는 요청 안에 다른 요청을 숨기는 기법이다. 공백을 너그럽게 받아 주는 파싱이나 `Content-Length`와 `Transfer-Encoding`이 함께 온 요청이 통로가 된다. 서버는 둘 다 있는 요청을 거부하거나 `Transfer-Encoding`만으로 처리할 수 있지만, 어느 쪽이든 응답 뒤에 연결을 닫아야 한다.',
 '# 요청: 요청 줄 / 헤더 줄 / 빈 줄 / 본문 (모든 줄 끝은 CRLF)
POST /api/posts HTTP/1.1
Host: localhost:8080
Content-Type: application/json
Content-Length: 18

{"title":"hello!"}
# ↑ 빈 줄이 헤더의 끝. 본문은 정확히 18바이트만 읽는다

# 응답 1: 길이를 미리 모를 때 chunked (크기는 16진수, 0 청크가 끝)
HTTP/1.1 200 OK
Content-Type: text/plain
Transfer-Encoding: chunked

5
Hello
7
, world
0

# ↑ 받는 쪽이 합친 본문: "Hello, world"

# 응답 2: 204는 빈 줄에서 끝난다 (본문 없음)
HTTP/1.1 204 No Content

# 응답 3: 이 응답 뒤에 연결을 닫는다 (지속 연결 끝)
HTTP/1.1 200 OK
Content-Length: 2
Connection: close

ok

# 잘못된 요청: 둘 다 있으면 Transfer-Encoding이 우선 → 거부하거나 처리 후 연결을 닫는다
POST /api/posts HTTP/1.1
Host: localhost:8080
Content-Length: 4
Transfer-Encoding: chunked',
 'PUBLISHED', 'SEED', 'https://www.rfc-editor.org/rfc/rfc9112'),

-- data/seed/concepts/cs/http-status-codes.md
('HTTP 상태 코드 (2xx·4xx·5xx)', 'cs', 'BEGINNER',
 'HTTP 상태 코드(status code)는 요청의 결과를 알려 주는 세 자리 정수다. 첫 자리가 응답의 분류(class)를 정하고 클라이언트는 이 분류를 반드시 이해해야 하므로, API가 결과에 맞는 코드를 고르면 클라이언트는 숫자만 보고 성공과 실패를 나눠 처리할 수 있다.',
 '상태 코드(status code)는 서버가 요청의 결과를 알려 주는 세 자리 숫자예요. 2로 시작하면 성공, 4로 시작하면 요청한 쪽의 문제, 5로 시작하면 서버 쪽의 문제라는 뜻이에요.', '상태 코드는 응답 상태 줄의 세 자리 숫자이고 첫 자리가 분류를 정한다. 생성은 201과 `Location`, 본문 없는 성공은 204, 인증 정보 없음은 401, 수행 거부는 403, 상태 충돌은 409를 쓴다.', '상태 코드는 확장 가능하게 설계되어 클라이언트가 등록된 코드를 모두 몰라도 첫 자리 분류(class)만 이해하면 되고, 모르는 코드는 그 분류의 x00으로 다룬다.',
 '## 핵심
- 유효한 상태 코드는 100~599 범위의 세 자리 정수이고, 첫 자리가 분류(class)다: 1xx 정보(Informational), 2xx 성공(Successful), 3xx 리다이렉션, 4xx 클라이언트 오류(Client Error), 5xx 서버 오류(Server Error). 뒤 두 자리는 분류 역할이 없다.
- 클라이언트는 모르는 코드를 받으면 같은 분류의 x00으로 취급해야 한다. 예를 들어 471을 받으면 400(`Bad Request`)처럼 처리한다.
- 성공: 200(`OK`)은 요청 성공(본문의 뜻은 요청 메서드에 따라 다름), 201(`Created`)은 새 리소스 생성(`Location` 헤더가 있으면 그 URI, 없으면 대상 URI가 새 리소스), 204(`No Content`)는 성공했지만 더 보낼 본문이 없음.
- 클라이언트 오류 4xx는 요청에 잘못된 문법이 있거나 요청을 수행할 수 없다는 뜻이다.
- 서버 오류 5xx는 겉보기에 올바른 요청을 서버가 처리하지 못했다는 뜻이다.

## 주의
- 401과 403을 헷갈리기 쉽다. 유효한 인증 정보가 없으면 `WWW-Authenticate` 헤더와 함께 401, 인증 정보를 보냈어도 접근에 부족하면 403을 쓴다.
- 204 응답은 헤더 섹션 끝에서 끝나 본문(content)을 담을 수 없다. 200 응답은 본문을 담는다고 기대되므로 돌려줄 본문이 있으면 200을 쓴다.
- 모든 오류를 200 본문에 담거나 500으로 뭉뚱그리기보다, 원인에 맞는 4xx·5xx를 고르는 편이 좋다. 응답 메시지에는 보통 상태를 설명하는 표현(representation)이 담긴다.',
 '택배를 보내면 "배송 완료", "주소를 찾을 수 없음", "물류센터 사정으로 실패" 같은 알림이 오죠. HTTP 상태 코드도 비슷해요. 클라이언트가 요청을 보내면 서버는 응답에 세 자리 상태 코드를 담아 요청의 결과를 알려 줘요.

첫 자리가 응답의 분류(class)를 정해서, 첫 자리만 봐도 큰 뜻을 알 수 있어요. 2로 시작하면 요청을 잘 받아 처리했다는 뜻이고, 4로 시작하면 요청에 잘못된 문법이 있거나 들어줄 수 없는 요청이라는 뜻이에요. 5로 시작하면 겉보기에 올바른 요청을 서버가 처리하지 못했다는 뜻이에요. 471처럼 처음 보는 번호라도 4로 시작하면 400처럼 다루면 돼요.

## 용어
- **분류**: 상태 코드 첫 자리가 정하는 다섯 묶음(1xx~5xx)이에요.
- **클라이언트**: 브라우저나 앱처럼 서버에 요청을 보내는 쪽이에요.
- **리소스**: 요청이 가리키는 대상이에요. 게시글 하나, 회원 한 명처럼 생각하면 돼요.

개발자 도구의 네트워크 탭이나 API 응답에서 오류를 만나면 이 숫자의 첫 자리부터 확인해 보기를 권해요.', '## 핵심
- `201 Created`에서 `201`이 상태 코드이고 `Created`는 이유 문구(reason phrase)다. 이유 문구는 권장 사항일 뿐 바꾸거나 빼도 프로토콜에 영향이 없으니, 판단은 숫자로 한다.
- 한 요청에는 1xx 중간 응답(interim response)이 0개 이상 오고, 그 뒤 최종 응답(final response)이 정확히 하나 온다.

## 순서
API 오류 코드는 보통 다음 순서로 고른다.
1. 요청 자체를 본다. 문법이 틀렸으면 400(`Bad Request`), 문법은 맞는데 담긴 내용을 처리할 수 없으면 422다.
2. 인증·권한을 본다: 유효한 인증 정보가 없으면 401(`WWW-Authenticate` 헤더 필수), 요청을 이해했지만 수행을 거부하면 403이다.
3. 대상을 본다: 대상이 없으면 404, 대상의 현재 상태와 충돌하면(예: 버전 충돌) 409다.
4. 성공이면 새 리소스를 만들었을 때 201, 더 보낼 본문이 없을 때 204(`No Content`), 그 밖에는 200(`OK`)이다.
5. 겉보기에 올바른 요청을 서버가 처리하지 못했으면 5xx다.

## 왜 이 순서인가
요청을 읽어야 보낸 사람을 확인할 수 있고 보낸 사람을 알아야 권한을 판단할 수 있으니, 이 순서로 검사하기를 권한다. 권한 검사를 대상 조회보다 앞에 두면 권한 없는 사용자에게 대상이 있는지 없는지를 덜 드러내게 된다.

## 주의
- 409 같은 오류 응답 메시지에도 보통 상태를 설명하는 표현(representation)이 담긴다. 충돌 원인을 알 수 있는 정보를 본문에 담는 편이 좋다.
- 201을 보낼 때는 새 리소스 주소를 `Location` 헤더에 담는 편이 좋다. 없으면 요청 URI가 새 리소스를 가리키는 것으로 해석된다.', '상태 코드는 확장 가능하게 설계됐다. 클라이언트가 등록된 모든 코드를 알 필요는 없지만 첫 자리 분류(class)는 반드시 이해해야 하고, 모르는 코드는 그 분류의 x00으로 처리한다. 이 RFC 밖에서 정의된 상태 코드도 HTTP 상태 코드 레지스트리(Status Code Registry)에 등록해 쓴다. 100~599 밖의 값은 무효이고 클라이언트는 이를 5xx처럼 다뤄야 하므로, 라이브러리 내부 오류용 범위 밖 번호는 범위 안의 코드로 바꿔 보내는 편이 좋다.

## 다른 선택지
- **403 대신 404**: 금지된 리소스의 존재 자체를 숨기고 싶으면 404로 응답할 수 있다. 다른 사람의 비공개 글처럼 존재 여부가 정보가 되는 경우에 고려한다.
- **200 대신 202**: 요청을 받아들였지만 처리가 끝나지 않았으면 202(`Accepted`)로 답하고, 요청의 현재 상태와 상태 모니터(status monitor)를 알려 주는 표현을 함께 보낼 수 있다.
- **200 대신 204**: 요청이 성공 시 본문을 원하지 않는다는 선호를 나타내면 원 서버는 200 대신 204를 보내는 편이 좋다.

## 위험
- 200·204·404·405·410 같은 코드는 휴리스틱 캐시 대상(heuristically cacheable)이라 명시적 캐시 제어가 없으면 캐시가 재사용할 수 있다. 일시적인 "없음"을 404로 보낼 때는 명시적 캐시 제어를 함께 정하는 편이 좋다.
- 서버가 처리하기 싫을 만큼 큰 헤더를 받으면 적절한 4xx로 응답해야 한다. 무시하고 넘기면 request smuggling 공격에 취약해진다.',
 '# 1) 글 생성 성공 → 201 + 새 리소스 주소
POST /api/posts HTTP/1.1
{"title": "첫 글"}

HTTP/1.1 201 Created
Location: /api/posts/42

# 2) 글 삭제 성공, 돌려줄 본문 없음 → 204 (본문을 담을 수 없다)
DELETE /api/posts/42 HTTP/1.1

HTTP/1.1 204 No Content

# 3) 토큰 없이 요청 → 401 + WWW-Authenticate 헤더는 필수
GET /api/me HTTP/1.1

HTTP/1.1 401 Unauthorized
WWW-Authenticate: Bearer

# 4) 로그인했지만 남의 글 수정 → 403 (존재를 숨기려면 404)
PUT /api/posts/7 HTTP/1.1

HTTP/1.1 403 Forbidden

# 5) 없는 글 조회 → 404
GET /api/posts/9999 HTTP/1.1

HTTP/1.1 404 Not Found

# 6) 오래된 버전으로 수정 → 409 + 충돌 원인을 본문에
PUT /api/posts/42 HTTP/1.1
{"title": "수정", "version": 3}

HTTP/1.1 409 Conflict
{"code": "VERSION_CONFLICT", "currentVersion": 5}

# 7) JSON 문법 오류 → 400 / 문법은 맞지만 처리할 수 없는 내용 → 422
{"title": "글"           → 400 Bad Request
{"title": ""}           → 422 Unprocessable Content (예: 빈 제목을 처리할 수 없음)

# 8) 처리 중 예상하지 못한 예외 → 500
HTTP/1.1 500 Internal Server Error',
 'PUBLISHED', 'SEED', 'https://www.rfc-editor.org/rfc/rfc9110.html#section-15'),

-- data/seed/concepts/cs/process-thread.md
('프로세스와 스레드', 'cs', 'JUNIOR',
 '프로세스는 운영체제가 메모리 공간을 따로 내준 실행 중인 프로그램이고, 스레드는 그 프로세스 안에서 코드를 실행하는 흐름이다. 한 프로세스의 스레드들은 힙의 객체를 함께 보고, 다른 프로세스와는 스트림 같은 통로로만 데이터를 주고받는다.',
 '프로세스는 따로 떨어진 주방 하나이고, 스레드는 그 주방에서 같은 냉장고를 함께 쓰는 요리사들이에요. 같은 주방 요리사끼리는 재료를 바로 건넬 수 있지만, 옆 주방 냉장고는 열 수 없어서 배달로 주고받아야 해요.', '`new Thread(작업, 이름).start()`로 같은 프로세스 안에 실행 흐름을 더하고 `join()`으로 끝나기를 기다린다. 스레드들은 힙 객체를 공유하고 지역 변수는 각자 가지며, `ProcessBuilder`로 띄운 자식 프로세스와는 스트림으로만 데이터를 주고받는다.', '스레드로 나누면 객체를 복사 없이 함께 쓰는 대신 공유 상태를 지키는 책임을 지고, 프로세스로 나누면 한쪽 장애와 메모리 오염이 번지지 않는 대신 데이터를 직렬화해 건네야 한다. 무엇을 공유할지가 둘을 고르는 기준이다.',
 '## 핵심
- JVM 하나가 프로세스 하나다. 자바 프로그램은 `main` 스레드에서 시작하고, 필요하면 같은 프로세스 안에 스레드를 더 만든다.
- 같은 프로세스의 스레드는 힙에 있는 객체를 함께 쓴다. 지역 변수와 매개변수는 스레드마다 따로 가진 스택에 있어 서로 섞이지 않는다.
- 다른 프로세스의 객체는 볼 수 없다. `ProcessBuilder`로 띄운 자식 프로세스와는 입출력 스트림, 파일, 네트워크 같은 통로로 바이트를 주고받는다.

## 주의
- 여러 스레드가 같은 객체를 고치면 결과가 꼬일 수 있다. 공유 객체는 동기화된 컬렉션이나 `synchronized`로 보호하거나, 아예 공유하지 않는 구조를 고르는 편이 좋다 (cs/race-condition 카드).
- 새 스레드는 `start()`로 시작한다. `run()`을 직접 부르면 새 흐름이 생기지 않고 부른 스레드에서 그대로 실행된다.',
 '식당 건물에 주방이 두 개 있다고 생각해 보세요. 주방마다 냉장고와 조리대가 따로 있어서, 1번 주방 요리사는 2번 주방 냉장고를 열 수 없어요. 이 주방 하나하나가 프로세스예요. 한 주방 안에서 일하는 요리사들은 스레드예요. 같은 냉장고를 쓰니 재료를 바로 꺼내 건넬 수 있어요.

다만 두 요리사가 같은 냄비에 동시에 소금을 넣으면 너무 짜질 수 있어요. 그래서 함께 쓰는 재료는 한 번에 한 사람만 만지도록 순서를 정해요. 예제에서는 `log` 목록이 함께 쓰는 냄비이고, 그래서 동기화된 목록으로 만들었어요. 반대로 각 요리사가 손에 든 메모(`done` 같은 지역 변수)는 자기만 봐요.

옆 주방에 무언가를 부탁하려면 주문서를 보내고 결과를 받아야 해요. 예제에서 자식 프로세스의 결과를 출력 스트림으로 읽는 부분이 이것이에요.

## 용어
- **프로세스**: 실행 중인 프로그램 하나예요. 자기만의 메모리 공간을 가져요.
- **스레드**: 프로세스 안에서 코드를 실행하는 흐름이에요. 한 프로세스에 여러 개 있을 수 있어요.
- **pid**: 운영체제가 프로세스마다 붙이는 번호예요. 예제의 두 스레드는 같은 pid를 출력해요.
- **힙과 스택**: 힙은 객체가 놓이는 공용 공간이고, 스택은 스레드마다 따로 있는 지역 변수 공간이에요.
- **동기화**: 함께 쓰는 데이터를 한 번에 한 스레드만 고치도록 차례를 정하는 일이에요.
- **JVM**: 자바 프로그램을 실행하는 프로그램이에요. 자바 프로그램 하나는 보통 JVM 프로세스 하나로 돌아요.

## 언제 보게 되나
- 분석 작업을 다른 스레드에 맡기는 코드나 `new Thread(...)`, `ExecutorService`가 보이면 이 개념이 바탕이 돼요.
- 자바 코드가 `ProcessBuilder`로 `git` 같은 외부 프로그램을 실행하는 부분을 읽을 때도 필요해요.', '## 예제 흐름
1. `ProcessHandle.current().pid()`로 지금 JVM 프로세스의 번호를 읽는다.
2. `explain` 작업을 두 스레드(`explain-1`, `explain-2`)에 맡기고 `start()`로 실행한다. 두 스레드는 같은 `log` 객체에 결과를 넣는다.
3. `join()`으로 두 스레드가 끝나기를 기다린 뒤 `log`를 출력한다. 두 줄 모두 같은 pid가 찍히고, 각자 센 `done`은 2로 서로 영향을 주지 않는다.
4. `ProcessBuilder`로 자식 JVM을 띄우면 다른 pid를 받는다. 자식은 `log`를 볼 수 없으므로 결과는 `getInputStream()`으로 읽고 `waitFor()`로 종료 코드를 받는다.

## 왜 이렇게 나누는가
- `log`는 힙에 있는 객체 하나를 두 스레드가 함께 고치므로 `Collections.synchronizedList`로 감쌌다. 그냥 `ArrayList`였다면 항목이 빠지거나 예외가 날 수 있다.
- `done`은 람다 안의 지역 변수라 스레드마다 스택에 따로 생긴다. 공유하지 않는 값에는 동기화가 필요 없다.
- `join()` 없이 바로 `log`를 읽으면 스레드가 아직 일하는 중일 수 있다.

## 주의
- 싱글턴 객체의 필드에 요청마다 다른 값을 담으면 여러 스레드의 값이 섞인다. 요청별 값은 지역 변수나 매개변수로 넘기기를 권한다.
- 자식 프로세스의 출력을 읽지 않고 `waitFor()`만 기다리면, 출력 버퍼가 차서 자식이 멈출 수 있다. 출력을 끝까지 읽은 뒤 `waitFor()`를 부르고, 표준 에러는 `redirectErrorStream(true)`로 같은 스트림에 모아 함께 읽는 편이 좋다. 모으기만 하고 읽지 않으면 여전히 멈출 수 있다.
- 데몬이 아닌 스레드가 하나라도 남아 있으면 `main`이 끝나도 JVM은 종료되지 않는다.', '## 공유냐 격리냐
스레드와 프로세스의 차이는 결국 메모리를 공유하느냐다. 스레드는 만들고 전환하는 비용이 프로세스보다 작고 객체를 그대로 넘길 수 있어, 한 요청 안에서 일을 나누거나 같은 캐시를 함께 보는 작업에 맞다. 대가는 공유 상태다. 어느 객체를 누가 언제 고치는지를 코드로 지켜야 하고, 한 스레드의 잘못된 쓰기가 같은 프로세스의 모든 스레드에 퍼진다.

프로세스는 그 반대다. 자식 프로세스가 메모리를 망가뜨리거나 비정상 종료해도 부모의 힙은 안전하다. 대신 데이터를 바이트로 바꿔 보내고 받아야 하며, 띄우는 비용도 크다.

## 고르는 기준
- 같은 객체를 자주 함께 봐야 하고 한 배포 단위로 움직이는 일은 스레드로 나누는 편이 좋다. 공유하는 객체 수를 줄이고, 남은 것은 불변 객체나 동시성 컬렉션으로 두기를 권한다.
- 신뢰하기 어려운 입력을 처리하거나 외부 프로그램(`git`, 빌드 도구)을 실행하는 일은 별도 프로세스로 분리하는 편이 안전하다. 이때 시간 제한과 출력 크기 상한을 함께 정해 두기를 권한다.

## 위험
- 스레드 경쟁 버그는 실행할 때마다 나타나지 않을 수 있어, 테스트 한 번의 통과로 안전을 판단하기 어렵다. 공유 지점을 코드 리뷰에서 먼저 찾는 편이 좋다.
- 자식 프로세스 명령을 사용자 입력으로 조립하면 의도하지 않은 명령이 실행될 수 있다. `ProcessBuilder`에 인자를 목록으로 나눠 넘기고 셸을 거치지 않게 두기를 권한다.',
 'import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AnalysisWorkers {

    public static void main(String[] args) throws Exception {
        long pid = ProcessHandle.current().pid();               // 이 JVM 프로세스의 번호
        List<String> log = Collections.synchronizedList(new ArrayList<>()); // 두 스레드가 함께 보는 힙 객체

        Runnable explain = () -> {
            int done = 0;                                        // 지역 변수: 스레드마다 따로
            for (String file : List.of("Member.java", "Quiz.java")) {
                done += file.isEmpty() ? 0 : 1;
            }
            log.add(Thread.currentThread().getName() + " pid=" + pid + " 처리=" + done);
        };

        Thread first = new Thread(explain, "explain-1");
        Thread second = new Thread(explain, "explain-2");
        first.start();                                           // run()이 아니라 start()로 새 흐름을 연다
        second.start();
        first.join();                                            // 끝날 때까지 기다린 뒤 읽는다
        second.join();
        log.forEach(System.out::println);                        // 두 줄 모두 같은 pid, 처리=2

        // 자식 프로세스: 다른 pid, 메모리를 공유하지 않으므로 출력 스트림으로만 결과를 받는다
        String javaCmd = ProcessHandle.current().info().command().orElse("java");
        Process child = new ProcessBuilder(javaCmd, "--version")
                .redirectErrorStream(true)
                .start();
        String text = new String(child.getInputStream().readAllBytes());
        int exit = child.waitFor();
        System.out.println("자식 pid=" + child.pid() + ", 종료 코드=" + exit);
        System.out.println(text.lines().findFirst().orElse(""));
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/javase/tutorial/essential/concurrency/procthread.html'),

-- data/seed/concepts/cs/race-condition.md
('경쟁 상태와 동기화', 'cs', 'SENIOR',
 '경쟁 상태는 여러 스레드의 실행 순서가 어떻게 엇갈리느냐에 따라 결과가 달라지는 버그다. 자바 메모리 모델은 같은 변수에 대한 쓰기가 낀 두 접근이 happens-before로 순서가 정해지지 않은 경우를 데이터 경쟁이라 부르고, `synchronized`·`volatile`·원자 클래스로 그 순서를 만든다.',
 '경쟁 상태는 두 사람이 같은 공유 문서의 숫자를 동시에 보고 각자 1을 더해 저장하는 바람에, 2가 늘어야 할 숫자가 1만 느는 일이에요. 한 번에 한 사람만 고치게 차례를 정하는 것이 동기화예요.', '`count++`는 읽기·더하기·쓰기 세 단계라 스레드끼리 섞이면 증가분이 사라진다. `synchronized` 메서드나 블록으로 한 번에 한 스레드만 들어가게 하거나, `AtomicInteger.incrementAndGet()`, `ConcurrentHashMap.merge()`처럼 원자적인 연산으로 바꾼다.', '자바 메모리 모델은 데이터 경쟁이 없는 프로그램에만 "한 줄씩 차례로 실행한 것 같은" 결과를 약속하고, 나머지에는 컴파일러와 CPU의 재배치를 허용해 성능을 얻는다. 그래서 어느 상태를 어느 잠금이 지키는지는 개발자가 설계해야 한다.',
 '## 핵심
- 경쟁 상태는 두 모양으로 나타나기 쉽다. `count++`처럼 읽고 고쳐 쓰는 연산이 쪼개지는 경우, 그리고 "없으면 넣는다"처럼 확인한 뒤 행동하는 사이에 다른 스레드가 끼어드는 경우다.
- 같은 변수에 두 스레드가 접근하고 그중 하나라도 쓰기인데 둘 사이에 happens-before 순서가 없으면 데이터 경쟁이다. 이때 한 스레드가 쓴 값이 다른 스레드에 언제 보일지 보장되지 않는다.
- 같은 객체의 모니터로 `synchronized`를 걸면, 앞 스레드가 블록을 빠져나간 일이 다음 스레드가 들어가는 일보다 먼저 일어난 것으로 보장된다. 그래서 원자성과 가시성을 함께 얻는다.

## 주의
- 숫자 하나를 세는 일은 `AtomicInteger`·`AtomicLong`, 맵에서 "읽고 고치기"는 `ConcurrentHashMap`의 `merge`·`compute`처럼 한 번에 끝나는 연산을 쓰기를 권한다.
- 동기화한 메서드와 동기화하지 않은 메서드가 같은 필드를 함께 건드리면 보호가 깨진다. 한 필드를 지키는 잠금은 하나로 정해 두는 편이 좋다.
- DB에 있는 값이라면 자바 쪽 잠금보다 `UPDATE ... SET n = n + 1` 같은 한 문장 갱신으로 처리하는 편이 안전하다. 서버가 여러 대면 자바 잠금은 다른 서버를 막지 못한다.',
 '팀원 두 명이 같은 온라인 문서에 "퀴즈 제출 수: 10"을 함께 관리한다고 생각해 보세요. 둘이 거의 동시에 문서를 열어 10을 보고, 각자 11로 고쳐 저장해요. 제출은 두 번 늘었는데 숫자는 11이에요. 누가 먼저 저장하느냐에 따라 결과가 바뀌는 이 상황이 경쟁 상태예요.

해결은 문서에 "편집 중" 표시를 걸어 한 번에 한 명만 고치게 하는 거예요. 앞사람이 저장하고 표시를 풀어야 다음 사람이 최신 숫자를 보고 고쳐요. 예제의 `submitLocked()`에 붙은 `synchronized`가 이 표시 역할을 해요. `AtomicInteger`는 "읽고 더하고 저장"을 한 동작으로 끝내 주는 특별한 숫자 상자예요.

예제를 실행하면 아무 보호도 없는 `unsafeSubmits`만 20000보다 작게 나올 수 있어요. 매번 다르게 나올 수도 있고, 운 좋게 맞을 때도 있어요. 그래서 한 번 실행해 보고 괜찮다고 믿으면 안 돼요.

## 용어
- **스레드**: 프로그램 안에서 동시에 일하는 작업자 한 명이에요. 서버는 여러 요청을 여러 스레드가 나눠 처리해요.
- **경쟁 상태**: 스레드가 일하는 순서에 따라 결과가 달라지는 상황이에요.
- **동기화**: 함께 쓰는 값을 한 번에 한 스레드만 고치도록 차례를 정하는 일이에요.
- **원자적(atomic)**: 중간에 끊기지 않고 한 번에 끝나는 동작이라는 뜻이에요.
- **스레드 풀**: 미리 만들어 둔 스레드 여러 개에게 작업을 나눠 주는 도구예요. 예제의 `Executors.newFixedThreadPool(8)`이에요.

## 언제 보게 되나
- 조회수, 좋아요 수, 제출 수가 동시에 요청이 몰릴 때만 가끔 덜 올라간다면 경쟁 상태를 먼저 의심해 보세요.
- 여러 요청이 함께 쓰는 객체의 필드나 `static` 필드를 고치는 코드를 읽을 때도 떠올려 보세요.', '## 예제에서 무슨 일이 일어나나
1. 작업 20000개를 스레드 8개가 나눠 실행한다. 작업마다 `Stats`의 네 가지 기록 방법을 한 번씩 부른다.
2. `submitUnsafe()`의 `unsafeSubmits++`는 필드를 읽고 1을 더해 다시 쓴다. 두 스레드가 같은 값을 읽고 둘 다 쓰면 하나가 사라진다.
3. `submitLocked()`는 `synchronized` 인스턴스 메서드라 `stats` 객체의 모니터를 잡은 스레드만 들어간다. 세 단계가 다른 스레드와 섞이지 않는다.
4. `atomicSubmits.incrementAndGet()`은 잠금 없이 한 번의 원자 연산으로 1을 더한다.
5. `record()`는 회원별 최고 점수를 남긴다. "지금 값을 읽고, 더 크면 바꾼다"를 `merge(memberId, score, Math::max)` 한 번으로 처리하므로 중간에 끼어들 틈이 없다.

## 잠금이 지켜 주는 것
- 같은 모니터를 쓰는 블록끼리만 서로를 막는다. 인스턴스 `synchronized` 메서드는 `this`를, `static synchronized` 메서드는 클래스 객체를 잠그므로 둘은 서로를 막지 않는다.
- 블록 안에서 예외가 나도 빠져나갈 때 잠금이 풀린다.
- 잠금을 풀고 다시 잡는 순서 덕분에 다음 스레드는 앞 스레드가 남긴 값을 본다. 잠금 없이 읽으면 이 보장이 없다.

## 주의
- `if (!map.containsKey(k)) map.put(k, v)`처럼 두 호출로 나뉜 "확인 후 행동"은 동시성 맵을 써도 원자적이지 않다. `putIfAbsent`, `computeIfAbsent`, `merge`를 쓴다.
- 다른 스레드가 바꾸는 종료 플래그는 `volatile`로 선언한다. 그렇지 않으면 반복문이 바뀐 값을 끝내 보지 못할 수 있다.
- 잠금을 두 개 이상 잡아야 하면 모든 코드에서 같은 순서로 잡아 교착 상태를 피한다.', '## 메모리 모델이 약속하는 것
JLS 17장의 메모리 모델은 "올바르게 동기화된 프로그램"에만 강한 약속을 한다. 데이터 경쟁이 없다면 실행 결과는 모든 동작을 어떤 한 줄 순서로 늘어놓은 것처럼 보인다. 경쟁이 있으면 그 약속이 사라져, 컴파일러가 필드 읽기를 반복문 밖으로 끌어내거나 CPU가 쓰기 순서를 바꾼 결과가 보일 수 있다. 성능을 위해 재배치를 허용하고, 그 대가로 어디가 공유 지점인지 표시하는 일을 개발자에게 맡긴 설계다.

## 순서를 만드는 도구
- **모니터**: 여러 필드가 함께 맞아야 하는 불변식(예: 합계와 개수)을 한 단위로 바꿀 때 고른다. 잠금 범위가 넓을수록 안전하지만 처리량이 줄어든다.
- **`volatile`**: 변수 하나의 쓰기를 다른 스레드가 바로 보게 한다. 읽고 고쳐 쓰는 연산까지 원자적으로 만들지는 않으므로 플래그나 한 번만 바뀌는 참조에 맞다.
- **`final` 필드와 불변 객체**: 생성자가 끝난 뒤에만 참조가 다른 스레드로 넘어가면 `final` 필드 값은 동기화 없이도 바르게 보인다. 공유 자체를 위험하지 않게 만드는 길이다.
- **스레드 시작과 `join`**: `start()`를 부르기 전의 동작은 새 스레드에 보이고, 끝난 스레드의 동작은 `join()`이 돌아온 뒤에 보인다.

## 위험
- `volatile`이 아닌 `long`·`double`은 한 번의 쓰기가 32비트씩 둘로 나뉘어 보일 수 있어, 다른 스레드가 반쯤 바뀐 값을 읽을 수 있다.
- 경쟁 버그는 부하, 코어 수, JIT 최적화 시점에 따라 나타났다 사라진다. 재현이 안 된다는 사실이 안전하다는 근거가 되지 않으므로, 공유 상태 목록과 그것을 지키는 잠금을 설계 문서나 주석에 남기기를 권한다.',
 'import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class QuizSubmitRace {

    static class Stats {
        int unsafeSubmits;                                       // 읽기·더하기·쓰기가 쪼개진다
        int lockedSubmits;
        final AtomicInteger atomicSubmits = new AtomicInteger();
        final Map<Long, Integer> bestScore = new ConcurrentHashMap<>();

        void submitUnsafe() { unsafeSubmits++; }

        synchronized void submitLocked() { lockedSubmits++; }    // this의 모니터: 한 번에 한 스레드

        void record(long memberId, int score) {
            bestScore.merge(memberId, score, Math::max);         // 확인 후 행동을 한 번의 원자 연산으로
        }
    }

    public static void main(String[] args) {
        Stats stats = new Stats();
        try (ExecutorService pool = Executors.newFixedThreadPool(8)) {
            for (int i = 0; i < 20_000; i++) {
                long memberId = i % 3;
                int score = i % 100;
                pool.submit(() -> {
                    stats.submitUnsafe();
                    stats.submitLocked();
                    stats.atomicSubmits.incrementAndGet();
                    stats.record(memberId, score);
                });
            }
        } // close()가 제출한 작업이 모두 끝나기를 기다린다

        System.out.println("unsafe = " + stats.unsafeSubmits);         // 20000보다 작을 수 있다
        System.out.println("locked = " + stats.lockedSubmits);         // 20000
        System.out.println("atomic = " + stats.atomicSubmits.get());   // 20000
        System.out.println("회원 1 최고 점수 = " + stats.bestScore.get(1L)); // 99
    }
}',
 'PUBLISHED', 'SEED', 'https://docs.oracle.com/javase/specs/jls/se21/html/jls-17.html'),

-- data/seed/concepts/cs/tcp-udp.md
('TCP와 UDP', 'cs', 'BEGINNER',
 'TCP는 연결을 맺은 뒤 바이트를 순서대로, 빠짐없이 전달하는 전송 프로토콜이다. UDP는 연결 없이 데이터그램을 하나씩 보내는 가벼운 프로토콜로, 전달·순서 보장은 애플리케이션이 맡는다.',
 'TCP는 받는 사람이 하나하나 받았다고 확인해 주는 등기 우편처럼 순서대로 빠짐없이 전달해요. UDP는 확인 없이 바로 부치는 엽서처럼 가볍지만, 잃어버려도 알아서 다시 보내 주지 않아요.', 'TCP는 SYN·SYN-ACK·ACK로 연결을 맺고 sequence number·누적 ACK·재전송으로 바이트 스트림의 순서와 전달을 보장한다. UDP는 연결 없이 데이터그램을 따로따로 보낸다.', 'TCP는 연결마다 상태(TCB)를 유지하고 재전송·혼잡 제어를 반드시 수행하는 대가로 신뢰성 있는 순서 보장 스트림을 준다. 그 대신 연결 수립 왕복이 들고 메시지 경계는 애플리케이션이 직접 만들어야 한다.',
 '## 핵심
- TCP(RFC 9293)는 연결 지향이며 애플리케이션에 신뢰성 있고 순서가 지켜지는 바이트 스트림을 제공한다.
- 연결은 3-way handshake(SYN → SYN-ACK → ACK)로 맺고, FIN으로 "더 보낼 데이터가 없다"를 알려 닫는다.
- 보내는 바이트마다 순서 번호(sequence number)가 붙고, 받는 쪽은 누적 ACK로 어디까지 받았는지 알린다. 잃어버린 세그먼트는 재전송한다.
- 포트 번호로 한 호스트 안의 여러 애플리케이션과 흐름을 구분한다. 백엔드 서버가 `8080` 포트에서 기다리는 것이 그 예다.
- UDP는 연결 수립·재전송·순서 보장 없이 데이터그램 단위로 보낸다. QUIC처럼 UDP 위에 필요한 기능을 직접 얹는 프로토콜도 있다.

## 주의
- TCP는 메시지 경계를 지키지 않는다. 한 번 쓴(write) 데이터가 한 번에 읽히(read)리라 가정하지 말고, 길이 접두어나 구분자로 메시지를 나눈다.
- 연결을 먼저 닫은 쪽은 TIME-WAIT 상태로 2×MSL 동안 남는다. 짧은 연결을 계속 새로 열기보다 커넥션 풀·keep-alive로 재사용하는 편이 낫다.',
 '컴퓨터끼리 데이터를 주고받을 때는 데이터를 작은 조각으로 나눠 보내요. TCP는 등기 우편과 비슷해요. 보내기 전에 "보낼게요", "네, 받을게요", "그럼 시작할게요" 하고 세 번 인사를 나눈 뒤, 조각마다 번호를 붙여 보내고 받는 쪽은 "여기까지 받았어요"라고 답해요. 답이 없으면 그 조각을 다시 보내요.

UDP는 엽서처럼 인사 없이 바로 보내요. 준비 과정이 없어 가볍지만, 중간에 하나가 사라지거나 순서가 바뀌어도 UDP가 챙겨 주지 않아요.

## 용어
- **세그먼트**: TCP가 데이터를 나눠 보내는 한 조각이에요.
- **핸드셰이크**: 연결을 시작하기 전에 주고받는 인사(SYN, SYN-ACK, ACK)예요.
- **ACK**: "여기까지 받았어요"라는 확인 신호예요.
- **포트**: 한 컴퓨터 안에서 어느 프로그램에게 가는 데이터인지 가리키는 번호예요.

브라우저가 우리 백엔드 서버에 접속할 때, 서버가 꺼져 있어 `Connection refused`가 뜰 때 바로 이 TCP 연결을 보고 있는 거예요.', '## 순서
1. **연결 수립**: 클라이언트가 SYN을 보내고, 서버가 SYN과 ACK를 한 세그먼트에 담아 답하고, 클라이언트가 ACK를 보내면 연결이 열린다.
2. **데이터 전송**: 모든 바이트에 순서 번호가 있고, ACK 번호 X는 "X 바로 앞 바이트까지 다 받았다"는 뜻이다. 받는 쪽은 Window 필드로 지금 더 받을 수 있는 바이트 수를 알려 보내는 속도를 맞춘다.
3. **종료**: 각 방향이 FIN으로 "더 보낼 데이터 없음"을 알리고 상대가 ACK한다.

## 왜 이 순서인가
양쪽이 각자 시작 순서 번호를 정해 상대에게 알리고 확인받아야 이후 바이트를 빠짐없이 셀 수 있다. 그래서 SYN과 ACK가 양방향으로 필요하고, 서버 쪽 SYN과 ACK를 합쳐 세 번이 된다.

## 주의
- 세그먼트 경계와 애플리케이션의 읽기·쓰기 버퍼 경계는 아무 관계가 없다. 소켓을 직접 다루면 메시지 길이를 먼저 보내는 식으로 나눈다.
- 헤더 체크섬은 TCP에서 생략할 수 없다. 손상된 세그먼트는 버려지고 재전송으로 메워진다.
- keep-alive 탐침에 응답이 한 번 없다고 연결이 죽었다고 판단하면 안 된다. 데이터 없는 ACK는 TCP가 신뢰성 있게 전달하지 않기 때문이다.', 'TCP는 신뢰성·순서·흐름 제어를 전송 계층에서 해결해 애플리케이션을 단순하게 만들었다. 그 대가로 연결마다 TCB라는 상태를 유지하고, slow start·congestion avoidance·RTO 지수 백오프 같은 기본 혼잡 제어를 반드시 구현해야 한다.

설계상 생기는 위험은 세 가지를 기억해 둔다.
- **프레이밍**: TCP는 보낸 세그먼트 경계와 사용자 버퍼 경계 사이에 아무 대응을 보장하지 않는다. 메시지 단위 프로토콜은 반드시 길이나 구분자를 직접 정의한다.
- **TIME-WAIT**: 능동적으로 닫은 쪽은 2×MSL 동안 TIME-WAIT에 머문다. 연결을 자주 열고 닫는 쪽(보통 클라이언트)에 소켓이 쌓인다.
- **작은 쓰기**: Nagle 알고리즘은 데이터가 조금씩 늘 때 작은 세그먼트를 보내지 않도록 억제한다. 작은 요청·응답을 주고받는 프로토콜은 이 동작이 지연에 주는 영향을 측정해 본다.

다른 선택지로는 UDP 위에서 필요한 기능만 직접 구현하는 방식이 있다. RFC 9293이 참고 문헌으로 드는 QUIC(RFC 9000)이 UDP 기반의 다중화·보안 전송 프로토콜로 그 예다. 고르는 기준은 "모든 바이트가 순서대로 와야 하는가"이며, 그렇다면 TCP를 직접 쓰는 편이 단순하다.',
 '# TCP: 연결 수립 → 데이터 → 종료 (RFC 9293)
클라이언트                                  서버 :8080
  | --- SYN (seq=100) ---------------------> |  ① 연결 요청
  | <-- SYN, ACK (seq=300, ack=101) -------- |  ② 수락 + 확인
  | --- ACK (seq=101, ack=301) ------------> |  ③ ESTABLISHED
  | --- "GET /api/posts ..." (seq=101) ----> |  요청 바이트
  | <-- ACK + 응답 바이트 (seq=301) --------- |  받은 만큼 누적 ACK
  | --- FIN -------------------------------> |  더 보낼 데이터 없음
  | <-- ACK -------------------------------- |
  | <-- FIN -------------------------------- |
  | --- ACK -------------------------------> |
  (먼저 닫은 클라이언트는 TIME-WAIT 2×MSL 대기)

# TCP는 메시지 경계를 지키지 않는다
보낸 쪽: write("HELLO") write("WORLD")
받는 쪽: read() → "HELLOWO"  read() → "RLD"   (나뉘는 위치는 매번 다를 수 있다)

# UDP: 연결 없이 데이터그램 하나씩
클라이언트                                  서버
  | --- 데이터그램 1 ----------------------> |
  | --- 데이터그램 2 ----X (손실)             |
  | <-- 데이터그램 (응답) ------------------ |  잃어버린 2는 앱이 알아서 다시 보낸다',
 'PUBLISHED', 'SEED', 'https://www.rfc-editor.org/rfc/rfc9293'),

-- data/seed/concepts/cs/tls-https.md
('HTTPS와 TLS 핸드셰이크', 'cs', 'SENIOR',
 'HTTPS는 HTTP를 TLS 위에서 보내는 방식이다. TLS 1.3(RFC 8446)은 핸드셰이크로 서버를 인증하고 키를 합의한 뒤, 그 키로 레코드를 암호화해 도청·변조를 막는다.',
 'HTTPS는 편지를 자물쇠 달린 상자에 넣어 보내는 것과 같아요. 처음에 서로 확인하고 열쇠를 정하는 인사(핸드셰이크)를 한 뒤, 그 열쇠로 잠근 내용만 주고받아요.', 'TLS 1.3 핸드셰이크는 `ClientHello`(`key_share`) → `ServerHello` → `EncryptedExtensions` → `Certificate` → `CertificateVerify` → `Finished` 순으로 서버를 인증하고 트래픽 키를 만든다.', 'TLS 1.3은 정적 RSA·압축·재협상을 없애고 AEAD만 남겨 선택지를 줄이는 대신 안전한 기본값을 얻었다. 0-RTT는 왕복을 줄이는 대가로 재전송 방어와 전방 비밀성을 포기한다.',
 '## 핵심
- TLS는 두 끝점 사이에 **인증**(서버는 항상, 클라이언트는 선택), **기밀성**(끝점만 데이터를 볼 수 있음), **무결성**(변조하면 들킴)을 제공한다.
- 핸드셰이크는 키 교환 → 서버 매개변수 → 인증의 세 단계다. 클라이언트가 `ClientHello`에 `key_share`를 담아 보내고, 서버가 `ServerHello`로 답한 뒤 `EncryptedExtensions`, `Certificate`, `CertificateVerify`, `Finished`를 보낸다.
- TLS 1.3에서는 `ServerHello` 이후의 핸드셰이크 메시지가 모두 암호화된다.
- 키 교환 방식은 (EC)DHE, PSK 단독, PSK + (EC)DHE 세 가지다. 공개키 기반 교환은 전방 비밀성을 준다.
- TLS는 응용 프로토콜과 독립적이라 HTTP 같은 상위 프로토콜이 그대로 얹힌다.

## 주의
- `Secure` 쿠키, OAuth2 리다이렉트처럼 HTTPS를 전제로 한 기능은 HTTP로 띄운 개발 환경과 동작이 다를 수 있다.
- 0-RTT 조기 데이터는 연결 사이의 재전송(replay)을 막아 주지 않는다. 상태를 바꾸는 요청에 쓰지 않는다.
- 인증서 검증을 끄는 코드(모든 인증서 신뢰)는 TLS의 인증을 통째로 없앤다. AI가 "SSL 오류 해결"로 제안하는 경우가 있으니 받아들이지 않는다.',
 '친구에게 비밀 편지를 보낸다고 해 볼게요. 우체국 직원이 열어 볼 수 있으니 자물쇠 달린 상자에 넣고 싶어요. 그런데 열쇠를 어떻게 나눠 갖죠? HTTPS는 처음에 서로 몇 번 메시지를 주고받으며, 상대가 진짜 그 사이트인지 확인하고 둘만 아는 열쇠를 만들어요. 그 뒤로는 그 열쇠로 잠근 내용만 오가요.

그래서 중간에서 누군가 데이터를 엿봐도 내용을 읽을 수 없고, 몰래 바꾸면 받는 쪽이 알아채요.

## 용어
- **HTTPS**: HTTP 통신을 TLS로 보호한 것이에요. 주소가 `https://`로 시작해요.
- **TLS**: 통신을 암호화하고 상대를 확인하는 약속(프로토콜)이에요.
- **핸드셰이크**: 본격적인 대화 전에 인증하고 열쇠를 정하는 인사 과정이에요.
- **인증서**: "이 서버가 진짜 이 사이트예요"를 증명하는 전자 신분증이에요.

로그인 폼을 만들 때, 배포한 사이트에 자물쇠 표시가 없거나 "안전하지 않음" 경고가 뜰 때 만나게 돼요.', '## 순서
1. **키 교환**: 클라이언트가 `ClientHello`에 지원 버전(`supported_versions`), 암호 스위트, `key_share`를 담아 보낸다. 서버가 고른 매개변수와 자신의 `key_share`를 `ServerHello`로 돌려준다. 이 시점부터 양쪽이 핸드셰이크 트래픽 키를 계산할 수 있다.
2. **서버 매개변수**: 서버가 `EncryptedExtensions`(암호화됨)로 나머지 확장을 알린다. 클라이언트 인증이 필요하면 `CertificateRequest`도 보낸다.
3. **인증**: 서버가 `Certificate`, 개인키로 서명한 `CertificateVerify`, 핸드셰이크 전체에 대한 MAC인 `Finished`를 보낸다. 클라이언트도 `Finished`로 마무리한다.
4. 이후 애플리케이션 데이터(HTTP 요청·응답)는 레코드 프로토콜이 핸드셰이크로 만든 키로 보호한다.

## 왜 이 순서인가
키를 먼저 합의해야 그 뒤 메시지(인증서 포함)를 암호화할 수 있고, `Finished`는 앞의 모든 메시지를 묶어 확인하므로 맨 끝에 와야 중간에 바뀐 메시지를 잡아낸다.

## 주의
- 클라이언트의 `key_share`가 서버가 받아들일 그룹과 맞지 않으면 서버는 `HelloRetryRequest`로 다시 보내라고 한다. 왕복이 한 번 늘어난다.
- 프로토콜 오류는 경고(alert)와 함께 연결을 끊는다. 순서가 어긋난 메시지는 `unexpected_message` 경고가 된다.', '## 설계 의도와 대가
TLS 1.3은 정적 RSA·정적 Diffie-Hellman 암호 스위트, 압축, 재협상을 없애고 대칭 알고리즘을 AEAD로 한정했다. 협상할 선택지를 줄여 잘못된 설정의 여지를 없애는 쪽을 택한 것이다. `ServerHello` 뒤 메시지를 모두 암호화해 인증서 같은 정보도 노출을 줄였다.

## 다른 선택지와 기준
- **(EC)DHE**: 공개키 기반 교환으로 전방 비밀성을 준다. 기본값으로 둔다.
- **PSK 재개**: 이전 핸드셰이크에서 만든 키로 다음 연결을 빠르게 연다. PSK 단독 모드는 애플리케이션 데이터의 전방 비밀성을 잃으므로, 필요하면 PSK + (EC)DHE를 쓴다.
- **0-RTT**: 클라이언트가 첫 비행(first flight)에 데이터를 보낼 수 있어 지연이 준다. 대신 연결 간 재전송을 막는 보장이 없고 전방 비밀성도 없다. 멱등한 읽기 요청처럼 다시 실행돼도 괜찮은 것만 허용한다.

## 위험
- 서버 인증은 인증서와 `CertificateVerify` 서명에 기댄다. 검증을 끄면 기밀성이 있어도 상대가 누구인지 모르는 연결이 된다.
- 클라이언트 인증은 선택이므로, 사용자 식별은 여전히 애플리케이션(세션·JWT)이 맡는다.',
 '# TLS 1.3 전체 핸드셰이크 (RFC 8446 2절 흐름을 단순화)
#   {} = 핸드셰이크 트래픽 키로 보호   [] = 애플리케이션 트래픽 키로 보호

클라이언트                                         서버
ClientHello
  + key_share
  + supported_versions
  + server_name (SNI)        -------->
                                                  ServerHello
                                                    + key_share
                                                  {EncryptedExtensions}
                                                  {CertificateRequest*}
                                                  {Certificate}
                                                  {CertificateVerify}
                             <--------            {Finished}
{Certificate*}
{CertificateVerify*}
{Finished}                   -------->
[GET /api/me HTTP/1.1]       <------->            [HTTP/1.1 200 OK]

# * 는 서버가 클라이언트 인증을 요구할 때만
# key_share가 맞지 않으면: ClientHello → HelloRetryRequest → ClientHello(다시) → ...
# 0-RTT: 이전 연결의 PSK로 ClientHello와 함께 (early data)를 보낸다 → 재전송 방어 없음',
 'PUBLISHED', 'SEED', 'https://www.rfc-editor.org/rfc/rfc8446'),

-- data/seed/concepts/cs/uri-url.md
('URI 구조 (스킴·호스트·경로·쿼리)', 'cs', 'BEGINNER',
 'URI는 리소스를 가리키는 문자열로, 스킴·authority(호스트·포트)·경로·쿼리·프래그먼트로 나뉜다. 각 부분은 `:`·`/`·`?`·`#` 같은 예약 문자(`reserved`)로 구분되므로, 데이터에 이런 문자가 들어가면 퍼센트 인코딩(`percent-encoding`)한다.',
 'URI는 인터넷에서 무언가를 가리키는 주소예요. 집 주소가 도시·건물·호수로 나뉘듯 URI도 스킴, 호스트, 경로, 쿼리 같은 칸으로 나뉘고, 칸을 나누는 기호는 내용 안에 그대로 쓸 수 없어요.', 'URI는 `scheme://host:port/path?query#fragment` 순서로 읽는다. 경로(`/posts/42`의 세그먼트 `42`)와 쿼리(`?page=2&size=10`)는 각각 3.3절·3.4절의 구성 요소다. 한글 같은 문자는 UTF-8 옥텟으로 바꾼 뒤 unreserved가 아닌 옥텟만 `%XX`로 인코딩하는 방식을 RFC가 쓴다.', 'URI 일반 문법(`generic URI syntax`)은 스킴·authority·경로·쿼리·프래그먼트의 경계를 예약 문자(`reserved`)로 고정해 구성 요소를 나눌 수 있게 했다. 그 대가로 구분자와 겹치는 데이터는 반드시 퍼센트 인코딩해야 하고, 인코딩 여부만 다른 동등한 URI가 생겨, 비교 전에 정규화(`normalization`)하면 같은 URI로 판단할 수 있다.',
 '## 핵심
- 일반 문법은 `scheme ":" hier-part [ "?" query ] [ "#" fragment ]`이다. `foo://example.com:8042/over/there?name=ferret#nose`에서 스킴은 `foo`, authority는 `example.com:8042`, 경로는 `/over/there`, 쿼리는 `name=ferret`, 프래그먼트는 `nose`다.
- 경로(`path`)는 보통 계층형으로 구성된 데이터이고, 쿼리(`query`)는 비계층형 데이터다. 둘이 함께 스킴과 명명 권한(`naming authority`) 범위 안에서 리소스를 식별한다. 쿼리는 첫 물음표 `?`로 시작해 샵 `#`이나 URI 끝에서 끝나므로, 경로는 첫 `?`나 `#`, 또는 URI 끝에서 끝난다.
- 퍼센트 인코딩은 `%` 뒤에 16진수 두 자리를 붙인 세 글자로 한 옥텟(`octet`)을 나타낸다. 예를 들어 공백은 `%20`이다.
- unreserved 문자(영문자, 숫자, `-` `.` `_` `~`)는 인코딩하든 안 하든 같은 리소스를 가리키는 동등한 URI다. 반면 예약 문자는 구성 요소를 나누는 구분자로 쓰일 수 있으므로, 데이터가 구분자와 겹치면 URI를 만들기 전에 퍼센트 인코딩해야 한다.
- URL(`Uniform Resource Locator`)은 리소스를 식별하면서 주된 접근 방법(예: 네트워크 위치)으로 찾아가는 방법까지 알려 주는 URI의 부분집합이다.

## 주의
- 퍼센트 인코딩은 구성 요소로 URI를 만들 때 하고, 디코딩은 구성 요소를 나눈 뒤에 하며, 같은 문자열을 두 번 이상 인코딩·디코딩하지 않는다. 이미 인코딩된 문자열을 다시 인코딩하면 `%20`이 `%2520`이 되어 뜻이 바뀐다.
- `%`는 퍼센트 인코딩의 표시라서, `%` 자체를 데이터로 쓰려면 `%25`로 인코딩해야 한다.
- 비밀번호·토큰 같은 비밀 값은 화면·기록·로그에 남을 수 있는 URI 대신 헤더나 본문으로 보내기를 권한다.',
 'URI를 아파트 주소에 빗대 볼게요. "어떤 방법으로 갈지"(스킴), "어느 건물인지"(호스트), "몇 번 출입문인지"(포트), "몇 층 몇 호인지"(경로)를 차례로 적고, 필요하면 "이런 조건으로 찾아 주세요"(쿼리)를 덧붙여요. 마지막 `#` 뒤는 책갈피처럼 페이지 안의 특정 위치를 가리켜요.

각 칸은 `:`, `/`, `?`, `#` 같은 기호로 나뉘어요. 그래서 검색어에 `/`나 `?`가 들어 있으면 칸을 나누는 기호로 오해받지 않게 `%2F`, `%3F`처럼 퍼센트 인코딩(`percent-encoding`)으로 바꿔 적어요. 한글도 UTF-8 바이트로 바꾼 뒤 이렇게 적을 수 있어서, 주소창에 `%EA%B0%80` 같은 글자가 보이기도 해요.

## 용어
- **리소스**: URI가 가리키는 글·그림·데이터 같은 자료예요.
- **URI**: 리소스를 가리키는 문자열 전체를 부르는 이름이에요.
- **URL**(`Uniform Resource Locator`): URI 중에서 리소스를 찾아갈 방법까지 알려 주는 것이에요.
- **스킴**(`scheme`): `https`처럼 URI 맨 앞, 첫 `:` 앞에 오는 구성 요소예요.
- **호스트**: 어느 컴퓨터(서버)인지 가리키는 이름이에요. 예: `example.com`
- **경로**: 그 컴퓨터 안에서 어느 자료인지 가리키는 부분이에요. 예: `/api/posts/3`
- **쿼리**: `?` 뒤에 붙는 조건 부분이에요.
- **퍼센트 인코딩**: 특별한 기호나 한글을 `%`와 16진수 두 자리로 바꿔 적는 방법이에요.

API 주소 `/api/posts/3?sort=latest`를 만들 때, 브라우저 주소창에서 한글 검색어가 이상한 글자로 바뀐 것을 볼 때 만나게 돼요.', '## 순서
URI를 나눌 때는 다음 순서로 읽기를 권한다.
1. 첫 `:` 앞이 스킴이다.
2. `//`가 오면 그다음 경로 앞까지가 authority다. `userinfo@host:port` 모양이며, 포트가 스킴의 기본값(`http`는 80)과 같으면 생략하는 편이 좋다.
3. 경로는 첫 `?`나 `#`, 또는 끝에서 끝난다. authority가 있으면 경로는 비어 있거나 `/`로 시작해야 한다.
4. `?` 다음부터 `#` 전까지가 쿼리, `#` 다음부터 끝까지가 프래그먼트다.

## 왜 이 순서인가
구성 요소를 먼저 나눈 뒤에 각 부분의 퍼센트 인코딩을 풀어야 한다. 먼저 풀면 `%2F`가 `/`로 바뀌어 데이터가 구분자로 오해될 수 있기 때문이다.

## 핵심
- 백엔드의 경로 변수 `/posts/{id}`는 경로 세그먼트 하나에서, 쿼리 파라미터는 쿼리의 `key=value` 쌍에서 값을 꺼낸다. 쿼리를 `key=value` 쌍으로 쓰는 것은 보통 따르는 관례다.
- 비ASCII 문자는 UTF-8 옥텟으로 바꾼 뒤 unreserved가 아닌 옥텟만 `%XX`로 인코딩한다.
- 퍼센트 인코딩의 16진수는 대소문자가 같은 뜻이지만, RFC는 일관성을 위해 대문자(예: `%3A`)로 만들기를 권한다.
- 프래그먼트(`fragment`)는 역참조 전에 떼어 내 사용자 에이전트(브라우저)가 처리한다. 그래서 서버 코드에서 `#` 뒤 값을 읽으려 하지 말고, 필요한 값은 경로나 쿼리로 보낸다.

## 주의
- 이미 인코딩된 문자열을 다시 인코딩하거나 두 번 디코딩하지 말고, 만들 때 한 번 인코딩하고 나눈 뒤 한 번 디코딩한다.', 'RFC 3986의 일반 문법(`generic URI syntax`)은 구성 요소의 경계를 예약 문자(`reserved`)로 정해 두고, 일반 문법뿐 아니라 각 스킴 문법이나 역참조 알고리즘의 구현별 문법도 그 문자를 구분자로 쓸 수 있게 남겨 둔다. 그 결과 표현의 유일성은 보장되지 않아, 인코딩 여부만 다른 동등한 URI가 생긴다. 스킴·호스트의 대소문자, unreserved 문자의 퍼센트 인코딩, 기본 포트 표기 때문에 같은 리소스를 여러 문자열로 쓸 수 있고, 비교 구현이 비교 전에 항상 정규화하는 것도 아니다.

## 다른 선택지
- **경로 vs 쿼리**: 경로는 계층형, 쿼리는 비계층형 데이터를 담는다. 게시판 → 글처럼 계층이 있는 식별자는 경로에, 필터·정렬처럼 계층 없는 조건은 쿼리에 두는 편이 읽기 쉽다.
- **세그먼트 매개변수**: `name;v=1.1`처럼 세미콜론·등호로 세그먼트 안에 매개변수를 두는 방식도 RFC가 예로 든다. 다만 그 문법은 대개 역참조 알고리즘의 구현마다 다르다.

## 위험
- URI는 화면·북마크·방문 기록·프록시 로그에 평문으로 남으므로 비밀 값을 담으면 새어 나간다. userinfo에 `user:password` 형식으로 비밀번호를 넣는 것은 폐기(deprecated)되었다.
- userinfo(`@` 앞)는 신뢰하는 도메인처럼 보이게 꾸밀 수 있다. `ftp://cnn.example.com&story=breaking_news@10.0.0.1/top_story.htm`의 실제 호스트는 `10.0.0.1`이다. 리다이렉트 주소를 검증할 때는 문자열 포함 여부를 보기보다 URI를 파싱해 얻은 호스트를 비교하기를 권한다.',
 '# 구성 요소 나누기 (RFC 3986 3절)
https://api.example.com:8443/api/posts/42/comments?page=2&sort=latest#c7
\\___/   \\__________________/\\____________________/ \\________________/ \\/
스킴          authority              경로                  쿼리         프래그먼트
        (호스트 api.example.com, 포트 8443)

# 서버가 받는 부분: 프래그먼트(#c7)는 브라우저가 떼고 보낸다
GET /api/posts/42/comments?page=2&sort=latest HTTP/1.1
Host: api.example.com:8443

경로 변수   /api/posts/{postId}/comments   → postId = "42"   (경로 세그먼트)
쿼리 값     page=2, sort=latest                              (쿼리의 key=value 관례)

# 퍼센트 인코딩
공백                 → %20
한글 "가"             → UTF-8 바이트 EA B0 80 → %EA%B0%80
데이터 속 "/"         → %2F   (그대로 두면 경로 구분자가 된다)
"%" 자체              → %25
"%20"을 또 인코딩      → %2520 (이중 인코딩: 뜻이 바뀐다)

# 같은 URI로 정규화되는 예
HTTP://www.EXAMPLE.com/   = http://www.example.com/    (스킴·호스트는 대소문자 무시)
http://example.com/%7Euser = http://example.com/~user  (unreserved 문자 인코딩)
http://example.com:80/    = http://example.com/        (기본 포트 생략)
http://example.com/a%2Fb  ≠ http://example.com/a/b     (예약 문자는 인코딩하면 다른 URI)',
 'PUBLISHED', 'SEED', 'https://www.rfc-editor.org/rfc/rfc3986'),

-- data/seed/concepts/cs/utf8-unicode.md
('문자 인코딩 (유니코드·UTF-8)', 'cs', 'BEGINNER',
 '유니코드는 세상의 글자마다 번호(코드 포인트)를 붙인 표이고, UTF-8은 그 번호를 1~4바이트로 바꿔 저장·전송하는 인코딩이다. 쓰는 쪽과 읽는 쪽의 인코딩이 다르면 글자가 깨진다.',
 '컴퓨터는 글자를 숫자로만 저장해요. 유니코드는 모든 글자에 번호를 붙인 큰 표이고, UTF-8은 그 번호를 바이트로 바꾸는 약속이에요. 영어는 1바이트, 한글은 3바이트를 써요.', 'UTF-8은 코드 포인트를 1~4바이트로 인코딩하며 ASCII와 호환된다. 자바에서는 `String.getBytes(StandardCharsets.UTF_8)`와 `new String(bytes, StandardCharsets.UTF_8)`로 charset을 명시해 변환한다.', 'UTF-8은 글자마다 길이가 달라지는 대가로 ASCII 호환과 바이트 순서 문제가 없는 형식을 얻었다. 그래서 n번째 글자를 바로 찾을 수 없고, 디코더는 잘못된 바이트열을 반드시 걸러야 한다.',
 '## 핵심
- UTF-8(RFC 3629)은 U+0000부터 U+10FFFF까지의 문자를 1~4옥텟으로 표현한다.
- US-ASCII 문자는 원래 값 그대로 1바이트이므로, ASCII만 담긴 문자열은 그대로 올바른 UTF-8이다.
- 첫 바이트의 비트 모양이 길이를 알려 준다: `0xxxxxxx`(1바이트), `110xxxxx`(2), `1110xxxx`(3), `11110xxx`(4). 이어지는 바이트는 모두 `10xxxxxx`다.
- 한글 음절은 3바이트다. RFC 3629의 예시에서 "한국어" 세 글자는 `ED 95 9C EA B5 AD EC 96 B4` 9바이트다.
- 자바에서는 `getBytes(StandardCharsets.UTF_8)`·`new String(bytes, StandardCharsets.UTF_8)`처럼 charset을 명시하기를 권한다.

## 주의
- MySQL의 `utf8`(utf8mb3)은 3바이트까지만 담아 이모지 같은 4바이트 문자를 저장하지 못한다. 테이블·연결 모두 `utf8mb4`로 맞추기를 권한다.
- 인코딩할 때와 다른 charset으로 디코딩하면 글자가 깨진다. 파일·DB·HTTP 응답(`Content-Type: ...; charset=UTF-8`)의 인코딩을 한 가지로 통일한다.
- 바이트 수와 글자 수는 다르다. DB 컬럼 길이나 입력 제한을 정할 때 어느 단위인지 확인한다.',
 '컴퓨터는 글자를 그대로 저장하지 못하고 숫자로 바꿔 저장해요. 글자와 번호를 짝지은 표를 떠올려 보세요. 보내는 사람과 받는 사람이 같은 표를 써야 글을 제대로 읽을 수 있어요. 서로 다른 표를 쓰면 `ì•ˆë…•` 같은 알 수 없는 글자가 나오는데, 이걸 "글자가 깨졌다"고 해요.

유니코드는 세상의 거의 모든 글자에 번호를 붙인 표예요. UTF-8은 그 번호를 실제 바이트로 바꾸는 방법이에요. 영어 알파벳은 1바이트, 한글은 3바이트, 이모지는 대부분 4바이트처럼 글자마다 쓰는 바이트 수가 달라요.

## 용어
- **인코딩**: 글자를 바이트로 바꾸는 일이에요. 반대로 바이트를 글자로 되돌리는 건 디코딩이에요.
- **코드 포인트**: 유니코드 표에서 글자의 번호예요. `U+AC00`처럼 써요.
- **바이트**: 0~255 사이의 숫자 하나예요. 파일과 네트워크는 모두 바이트로 이뤄져요.
- **charset**: 어떤 인코딩을 쓰는지 가리키는 이름이에요. `UTF-8`이 대표적이에요.

한글이 `???`나 이상한 기호로 보일 때, 이모지를 DB에 저장하다 오류가 날 때 인코딩 문제를 만나게 돼요.', '## 순서
1. 자바 `String`의 글자를 `getBytes(StandardCharsets.UTF_8)`로 UTF-8 바이트로 바꾼다.
2. 바이트가 파일·소켓·DB 연결을 지나간다.
3. 받는 쪽이 같은 charset으로 `new String(bytes, StandardCharsets.UTF_8)`처럼 디코딩한다.

## 왜 이 순서인가
바이트에는 "어떤 인코딩으로 만들었는지"가 들어 있지 않다. 그래서 인코딩 정보는 `Content-Type`의 `charset`, DB 컬럼의 문자 집합처럼 바깥에서 함께 전달해야 한다.

## 핵심
- 첫 바이트가 `0`으로 시작하면 1바이트, `110`이면 2바이트, `1110`이면 3바이트, `11110`이면 4바이트 문자다.
- `C0`, `C1`, `F5`~`FF` 값은 UTF-8에 절대 나오지 않는다.
- U+D800~U+DFFF는 UTF-16의 서로게이트 쌍에 예약된 범위라 UTF-8로 인코딩하지 않는다.
- U+FEFF(BOM)는 UTF-8에서 `EF BB BF`이며, 파일 맨 앞에 붙어 있으면 읽는 쪽이 첫 글자로 다뤄 처리에 영향을 줄 수 있다. RFC는 서명으로 쓰인 맨 앞 U+FEFF를 이유 없이 지우지 말고 무시하기를 권한다.

## 주의
- charset 없이 `getBytes()`·`new String(bytes)`를 쓰면 JVM의 기본 charset에 기대게 된다 (JDK 18부터 UTF-8이 기본이지만 설정으로 바뀔 수 있다).
- 한글 3바이트를 기준으로 바이트 단위 길이를 계산해 글자 중간을 자르면 깨진 바이트열이 된다.', 'UTF-8은 인코딩 단위가 1옥텟이라 바이트 순서(엔디언)를 따질 필요가 없어, BOM이 바이트 순서를 알려 주는 구실은 필요 없다. 이어지는 바이트가 항상 `10`으로 시작하므로 스트림 중간에서 읽기 시작해도 다음 글자의 시작을 찾을 수 있다. 대가는 가변 길이라는 점이다. 글자 수 세기나 n번째 글자 접근에는 앞에서부터 훑는 비용이 든다고 보고 설계한다.

## 위험
- RFC 3629는 디코더가 잘못된 바이트열을 거부해야 한다고 강조한다. `C0 80` 같은 과도하게 긴 표현을 U+0000으로 받아들이면, 문자열 검사(예: 경로 구분자·NUL 필터)를 통과한 뒤 다른 의미로 해석되는 보안 문제가 생긴다.
- 서로게이트 범위를 따로 인코딩한 바이트열도 올바른 UTF-8이 아니다.
- 파일 맨 앞의 BOM은 서명으로 쓰일 수 있지만, 문자열 중간의 U+FEFF는 폭 없는 공백 문자로 다뤄야 한다. 이유 없이 지우는 것도 RFC가 권하지 않는다.

## 고르는 기준
외부 입력은 대체 문자로 조용히 바꾸기보다 `CodingErrorAction.REPORT`로 오류를 내게 해 경계에서 막는 편이 안전하다. 저장소는 4바이트 문자까지 담을 수 있게 처음부터 맞추기를 권한다.',
 'import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

public class Utf8Demo {

    public static void main(String[] args) {
        String word = "한국어";
        byte[] utf8 = word.getBytes(StandardCharsets.UTF_8);
        System.out.println(word.length() + "글자, " + utf8.length + "바이트"); // 3글자, 9바이트
        System.out.println(hex(utf8)); // ED 95 9C EA B5 AD EC 96 B4

        System.out.println("A".getBytes(StandardCharsets.UTF_8).length); // 1 (ASCII는 1바이트)

        String emoji = new String(Character.toChars(0x1F600)); // U+1F600 이모지
        System.out.println(emoji.length());                             // 2 (String은 UTF-16 단위)
        System.out.println(emoji.codePointCount(0, emoji.length()));    // 1 (코드 포인트 1개)
        System.out.println(emoji.getBytes(StandardCharsets.UTF_8).length); // 4 → MySQL은 utf8mb4

        // 인코딩과 다른 charset으로 디코딩하면 글자가 깨진다
        String broken = new String(utf8, StandardCharsets.ISO_8859_1);
        System.out.println(broken.equals(word)); // false

        // 잘못된 바이트열(C0 80: 과도하게 긴 표현)은 거부한다
        CharsetDecoder strict = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            strict.decode(ByteBuffer.wrap(new byte[] {(byte) 0xC0, (byte) 0x80}));
        } catch (CharacterCodingException e) {
            System.out.println("거부됨: " + e.getClass().getSimpleName());
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            if (sb.length() > 0) {
                sb.append('' '');
            }
            sb.append(String.format("%02X", b & 0xFF));
        }
        return sb.toString();
    }
}',
 'PUBLISHED', 'SEED', 'https://www.rfc-editor.org/rfc/rfc3629'),

-- data/seed/concepts/cs/websocket.md
('WebSocket 양방향 통신', 'cs', 'JUNIOR',
 'WebSocket은 HTTP 업그레이드 요청(`HTTP Upgrade request`)으로 핸드셰이크한 뒤, 양쪽이 각자 원할 때 데이터를 보내는 양방향 채널을 여는 프로토콜이다. 메시지는 하나 이상의 프레임(`frame`)으로 이루어지고, Close 프레임을 주고받아 닫는다.',
 'WebSocket은 서버와 전화를 연결해 두는 것과 같아요. 한 번 연결하면 끊을 때까지 브라우저와 서버가 서로 원할 때 바로 말을 걸 수 있어서, 채팅이나 게임처럼 실시간으로 주고받는 기능에 써요.', '`Upgrade: websocket` 요청에 서버가 `101 Switching Protocols`와 `Sec-WebSocket-Accept`로 답하면 연결이 열린다. 이후 텍스트·바이너리 데이터 프레임과 Close·Ping·Pong 같은 제어 프레임(`control frame`)을 주고받는다.', 'WebSocket은 HTTP 서버 소프트웨어·중간 장치와 호환되게 HTTP Upgrade로 시작해 한 포트를 HTTP와 함께 쓰고, 그 뒤에는 최소한의 프레이밍(`minimal framing`)만 둔다. 메타데이터는 애플리케이션이 그 위에 얹는다.',
 '## 핵심
- 클라이언트는 `Upgrade: websocket`, `Connection: Upgrade`, `Sec-WebSocket-Key`, `Sec-WebSocket-Version: 13`을 담은 GET을 보내고, 서버는 `101 Switching Protocols`와 `Sec-WebSocket-Accept`로 답한다. 101이 아닌 응답은 핸드셰이크가 끝나지 않았다는 뜻이고 HTTP 의미가 그대로 적용된다.
- 프로토콜은 핸드셰이크와 데이터 전송 두 부분으로 되어 있어, 핸드셰이크가 성공하면 데이터 전송이 시작되고, 양쪽이 상대와 상관없이 원할 때 데이터를 보낸다.
- 메시지(`message`)는 하나 이상의 프레임(`frame`)으로 이루어진다. 프레임은 UTF-8 텍스트, 바이너리, 연결 종료 같은 프로토콜 수준 신호를 담는 제어 프레임(`control frame`)으로 나뉜다.
- 닫을 때는 한쪽이 Close 프레임으로 종료 핸드셰이크(`closing handshake`)를 시작하고, 상대가 Close로 답하면 처음 보낸 쪽이 닫힘으로 처리한다. 실제 TCP 연결은 보통 서버가 먼저 닫는다.

## 주의
- 클라이언트는 서버로 보내는 프레임을 모두 마스킹해야 하고, 서버는 마스킹되지 않은 프레임을 받으면 연결을 닫아야 한다. 서버는 클라이언트로 보내는 프레임을 마스킹하지 않는다.
- 조각난 메시지는 중간 장치(`intermediary`)가 합치거나 나눌 수 있으므로, 프레임 경계에 기대기보다 메시지 단위로 처리하기를 권한다.
- 특정 사이트에서만 쓰는 서버는 `Origin` 헤더가 기대한 출처인지 확인하고, 아니면 403으로 핸드셰이크를 거절하기를 권한다.',
 '보통의 HTTP는 문자 메시지와 비슷해요. 물어볼 때마다 새로 보내고, 답을 받으면 대화가 끝나요. 서버에 새 소식이 생겼는지 알려면 브라우저가 "새 소식 있어요?"를 계속 물어봐야 해요. 이렇게 계속 물어보는 방식을 폴링이라고 해요.

WebSocket은 전화와 비슷해요. 처음에 "전화로 바꿔도 될까요?"라고 HTTP로 물어보고, 서버가 "좋아요"(101)라고 답하면 그때부터 끊을 때까지 양쪽이 아무 때나 말할 수 있어요. 끊을 때도 "이제 끊을게요", "네, 끊어요" 하고 인사를 주고받아요.

## 용어
- **HTTP**: 브라우저가 서버에 요청을 보내고 답을 받는 약속이에요.
- **클라이언트·서버**: 요청하는 쪽(브라우저)과 답하는 쪽이에요.
- **양방향**: 클라이언트와 서버가 서로에게 먼저 보낼 수 있다는 뜻이에요.
- **폴링**: 새 데이터가 있는지 클라이언트가 반복해서 물어보는 방식이에요.
- **핸드셰이크**: 연결을 시작하거나 끝낼 때 주고받는 약속된 인사예요.
- **업그레이드**(`Upgrade`): HTTP로 시작한 연결을 다른 프로토콜로 바꾸자고 요청하는 일로, WebSocket의 여는 핸드셰이크가 이 HTTP 업그레이드 요청 모양이에요.
- **프레임**(`frame`): 개념상 단위인 메시지를 이루는 한 덩어리로, 메시지 하나는 프레임 하나 이상으로 이루어져요.

채팅처럼 실시간으로 주고받는 화면을 만들 때 만나게 되고, 서버의 핸드셰이크 응답 첫 줄이 `HTTP/1.1 101 Switching Protocols`라서 개발자 도구 네트워크 탭에서 상태가 101인 요청으로 보여요.', '## 순서
1. 클라이언트가 `GET /chat HTTP/1.1`에 `Upgrade: websocket`, `Connection: Upgrade`, `Sec-WebSocket-Key`, `Sec-WebSocket-Version: 13`을 담아 HTTP 업그레이드 요청을 보낸다. 브라우저 클라이언트는 `Origin`도 보낸다.
2. 서버는 키 뒤에 정해진 GUID `258EAFA5-E914-47DA-95CA-C5AB0DC85B11`을 붙여 SHA-1 해시를 구하고, base64로 인코딩해 `Sec-WebSocket-Accept`로 돌려준다. 상태 코드는 101이다.
3. 핸드셰이크가 성공하면 데이터 전송이 시작되고 양쪽이 프레임을 보낸다. 클라이언트는 TLS 위에서도 보내는 프레임을 모두 마스킹한다.
4. 닫을 때는 한쪽이 Close 프레임을 보내고, 받은 쪽이 아직 보내지 않았다면 Close로 답하며, 그 응답을 받은 처음 쪽이 닫힘으로 처리한다. 실제 TCP 연결은 보통 서버가 먼저 닫는다.

## 왜 이 순서인가
핸드셰이크가 HTTP Upgrade 요청 모양이라 HTTP 서버와 같은 포트를 쓸 수 있다. 서버가 키로 계산한 Accept 값은 핸드셰이크를 실제로 읽었다는 증명이라, HTML 폼처럼 WebSocket 클라이언트가 아닌 곳에서 온 요청으로는 연결이 맺어지지 않는다. Close 프레임을 따로 주고받는 것은 TCP 종료 핸드셰이크(`FIN/ACK`)가 가로채는 프록시(`intercepting proxy`) 같은 중간 장치가 있으면 종단 간에 늘 믿을 만하지 않기 때문이다.

## 주의
- Close 프레임을 보낸 쪽은 더 이상 데이터를 보내지 않고, Close를 받은 쪽은 그 뒤에 오는 데이터를 버린다.
- Ping을 받으면 같은 데이터를 담은 Pong으로 답해야 하고, Ping은 keepalive 용도로도 쓸 수 있다.', 'RFC 6455는 WebSocket을 최소한의 프레이밍(`minimal framing`) 원칙으로 설계했다고 설명한다. 프레이밍은 스트림 기반을 프레임 기반으로 바꾸고 유니코드 텍스트와 바이너리 프레임을 구분하는 것뿐이고, 메타데이터와 인증·메시지 형식·재연결 같은 것은 애플리케이션이 위에 얹는다.

## 고르는 기준
- 서버에서 클라이언트로 한 방향 푸시만 필요하면 일반 HTTP 응답을 쓰는 SSE(web/sse 카드)를 먼저 검토하는 편이 좋다. 클라이언트도 같은 연결로 수시로 보내야 하는 채팅·게임·동시 편집처럼 양방향이 필요할 때 WebSocket을 고른다.

## 위험
- 클라이언트 프레임 마스킹은 가로채는 프록시 같은 네트워크 중간 장치를 혼란시키지 않고 보안상 이유를 지키려는 규칙이라, 서버는 마스킹 안 된 프레임을 받으면 1002(protocol error) 상태 코드로 Close 프레임을 보낼 수 있다.
- 브라우저가 아닌 클라이언트는 `Origin`을 마음대로 보낼 수 있다. `Origin`은 웹 브라우저의 스크립트가 권한 없이 교차 출처로 서버를 쓰는 것을 막는 용도라, 클라이언트 인증은 따로 준비해야 한다.',
 '# 1) 여는 핸드셰이크: HTTP Upgrade 요청 (RFC 6455 1.2절 예시 값)
GET /chat HTTP/1.1
Host: server.example.com
Upgrade: websocket
Connection: Upgrade
Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==
Origin: http://example.com
Sec-WebSocket-Version: 13

HTTP/1.1 101 Switching Protocols
Upgrade: websocket
Connection: Upgrade
Sec-WebSocket-Accept: s3pPLMBiTxaQ9kYGzzhZRbK+xOo=
# Accept = base64( SHA-1( Key + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11" ) )

# 2) 데이터 전송: 양쪽이 아무 때나 프레임을 보낸다
클라이언트                                    서버
  | --- Text "안녕" (마스킹됨) -------------> |
  | <-- Text "새 메시지 도착" (마스킹 없음) -- |   서버가 먼저 보낼 수 있다
  | <-- Ping --------------------------------- |
  | --- Pong (Ping과 같은 데이터) -----------> |

# 3) 닫는 핸드셰이크
  | --- Close 1000 (정상 종료) --------------> |   이후 데이터 프레임을 보내지 않는다
  | <-- Close 1000 --------------------------- |
  (서버가 TCP 연결을 닫는다)

# 101이 아닌 응답(예: Origin이 허용되지 않음 → 403)이면 WebSocket 연결은 열리지 않는다',
 'PUBLISHED', 'SEED', 'https://www.rfc-editor.org/rfc/rfc6455')

AS seed
ON DUPLICATE KEY UPDATE
    status        = IF(concepts.status = 'DRAFT', seed.status, concepts.status),
    category      = seed.category,
    difficulty    = seed.difficulty,
    summary       = seed.summary,
    summary_beginner = seed.summary_beginner,
    summary_junior   = seed.summary_junior,
    summary_senior   = seed.summary_senior,
    body          = seed.body,
    body_beginner = seed.body_beginner,
    body_junior   = seed.body_junior,
    body_senior   = seed.body_senior,
    example_code  = seed.example_code,
    source        = seed.source,
    reference_url = seed.reference_url;
