---
name: Optional
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Optional.html
prereq: 람다와 함수형 인터페이스
---

## summary

`Optional<T>`는 값이 하나 들어 있거나 비어 있는 상자로, "결과가 없을 수도 있다"는 사실을 메서드의 반환 타입에 드러낸다. 받는 쪽은 비어 있는 경우의 처리를 `orElse`·`orElseThrow` 같은 메서드로 정해야 값을 꺼낼 수 있다.

## body

## 핵심
- 조회 메서드가 `Optional<Member>`를 돌려주면, 부르는 쪽은 회원이 없을 수 있다는 것을 시그니처만 보고 안다.
- 만들기: null일 수 있는 값은 `Optional.ofNullable(v)`, 반드시 있는 값은 `Optional.of(v)`, 빈 상자는 `Optional.empty()`.
- 이어 붙이기: `map`은 값이 있을 때만 바꾸고, `filter`는 조건에 맞을 때만 남기고, `or`는 비었을 때 다른 Optional을 시도한다. 중간에 비면 빈 상자가 끝까지 흘러간다.
- 꺼내기: `orElse(기본값)`, `orElseGet(만드는 함수)`, `orElseThrow()`, `orElseThrow(예외 만드는 함수)`.

## 주의
- `isPresent()`로 확인하지 않고 `get()`을 부르면 null 확인을 건너뛴 것과 같다. 꺼낼 때는 비었을 때의 처리를 함께 적는 `orElse` 계열을 쓰는 편이 좋다.
- Optional은 반환 타입을 위해 만들어졌다. 필드나 메서드 매개변수 타입으로 쓰기를 권하지 않는다.

## summary-beginner

Optional은 "선물이 들어 있을 수도, 비어 있을 수도 있는 포장 상자"예요. 상자를 받은 사람은 비어 있을 때 어떻게 할지 정해야 열 수 있어서, 빈 값 때문에 프로그램이 갑자기 멈추는 일을 줄여 줘요.

## summary-junior

`findByEmail`처럼 결과가 없을 수 있는 조회는 `Optional.ofNullable(...)`로 감싸 돌려준다. 받는 쪽은 `map`·`filter`·`or`로 이어 붙이고 마지막에 `orElse`·`orElseGet`·`orElseThrow`로 한 번 꺼낸다. 비싼 기본값은 `orElseGet`으로 미룬다.

## summary-senior

Optional은 "결과 없음"을 반환 타입의 일부로 만들어 호출자가 무시하지 못하게 한다. 대신 객체 하나를 더 감싸는 비용과, Optional 참조 자체는 절대 null이면 안 된다는 새 규칙을 팀 전체가 지켜야 한다.

## body-beginner

친구에게 포장된 상자를 받았는데, 흔들어 봐도 안에 무언가 있는지 모른다고 해 볼게요. 그냥 손을 넣었다가 비어 있으면 당황하겠죠. Optional은 상자에 "비어 있을 수 있음"이라고 적혀 있는 것과 같아요. 그래서 받는 사람은 미리 "비어 있으면 이렇게 하자"를 정하고 열어요.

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
- 스트림의 `findFirst()`, `max()`도 결과를 Optional로 돌려줘요.

## body-junior

## 예제 흐름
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
- Optional 타입 변수에 null을 대입하지 않는다. 값이 없으면 `Optional.empty()`를 쓴다.

## body-senior

## 반환 타입에 머무는 이유
Optional의 목적은 "결과가 없을 수 있음"을 API 경계에서 강제로 드러내는 것이다. 반환 타입에서는 이 목적이 잘 맞는다. 필드나 매개변수로 넓히면 이야기가 달라진다. 매개변수가 `Optional<String>`이면 호출자는 값, 빈 Optional, null Optional 세 가지를 넘길 수 있어 오히려 경우가 늘어난다. 필드라면 직렬화나 프레임워크 매핑과 어울리지 않을 수 있다. 선택 인자는 오버로딩으로 나누고, null을 허용하는 필드는 getter에서만 `Optional.ofNullable(field)`로 감싸 돌려주는 방식이 경계를 지키기 쉽다.

## 동일성에 기대지 않기
Optional은 값 기반 클래스로 문서화되어 있다. 같은 값을 담은 두 Optional이 같은 객체라는 보장도, 다른 객체라는 보장도 없다. 그래서 `==` 비교, 잠금 대상(`synchronized`)으로 쓰기, 식별 해시에 기대는 코드는 JDK가 바뀌면 동작이 달라질 수 있다.

## 비었을 때의 의도를 이름으로 고르기
- 없으면 오류인 상황: `orElseThrow(() -> new 도메인예외(...))`로 무엇이 없는지 드러낸다.
- 대체 출처가 있는 상황: `or(다른 조회)`로 Optional을 유지한 채 넘긴다.
- 기본값이 싼 상황: `orElse`, 비싼 상황: `orElseGet`.
- 컬렉션을 돌려주는 메서드는 Optional로 감싸지 말고 빈 컬렉션을 돌려주는 편이 단순하다.

## 비용
Optional은 객체 하나를 더 만든다. 아주 많은 원소를 다루는 반복문 안이라면 할당 비용이 보일 수 있고, 기본형에는 박싱을 피하는 `OptionalInt`·`OptionalLong`·`OptionalDouble`이 있다.

## example

```java
import java.util.List;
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
}
```
