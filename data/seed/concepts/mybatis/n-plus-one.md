---
name: N+1 쿼리 문제
category: mybatis
difficulty: SENIOR
reference: https://mybatis.org/mybatis-3/ko/sqlmap-xml.html
---

## summary

N+1 문제는 목록 1번 조회 후 각 항목의 연관 데이터를 항목마다 따로 조회해 쿼리가 N+1번 실행되는 성능 문제다. 데이터가 적을 땐 안 보이다가 늘어나면 급격히 느려진다.

## body

## 핵심
- MyBatis에서는 `<association select="...">`·`<collection select="...">`(중첩 select)나, 반복문 안에서 Mapper를 호출할 때 생긴다.
- 해결: 조인 한 번 + resultMap 중첩 매핑, 또는 ID 목록을 모아 `IN (...)`으로 한 번에 조회한 뒤 메모리에서 합친다.
- 지연 로딩은 쿼리 시점을 미룰 뿐 횟수를 줄이지 않는다.

## AI 코드에서 보이는 모습
"게시글 목록 + 작성자 닉네임"을 만들 때 for문 안에서 `userMapper.findById()`를 부르는 코드가 흔하다.

## 주의
조인으로 1:N을 가져오면 행이 부모 × 자식 수만큼 늘어나고 페이지네이션(LIMIT)이 자식 행 기준으로 잘린다. 목록 페이지에서는 IN 조회 방식이 안전하다.

## summary-beginner

반 학생 30명의 명단을 한 번 받아 온 다음, 학생마다 담임 선생님 정보를 따로따로 30번 더 물어보는 상황이에요. 한 번에 물어볼 수 있는 걸 31번 묻느라 느려져요.

## summary-junior

`<association select="...">`·`<collection select="...">`처럼 중첩 select로 연관 객체를 채우면, 목록 조회 1번 뒤 레코드마다 select가 N번 더 실행된다. 조인 + 중첩 resultMap으로 한 번에 매핑하면 피할 수 있다.

## summary-senior

중첩 select는 매핑을 단순하게 유지하는 대신 쿼리 수를 결과 행 수에 묶어 버린다. 조인 기반 중첩 결과 매핑은 쿼리 수를 줄이는 대신 resultMap의 id 설계와 중복 행 처리를 떠안는다.

## body-beginner

도서관에서 "이 반 학생들이 빌린 책 목록"을 알고 싶다고 해 볼게요. 사서에게 학생 명단을 받고(1번), 다시 학생 한 명씩 "이 학생이 빌린 책은요?" 하고 묻는다면(N번) 학생이 많을수록 줄이 길어지겠죠. 처음부터 "이 반 학생과 빌린 책을 같이 주세요"라고 한 번에 부탁하면 훨씬 빨라요.

## 용어
- **N+1**: 목록을 가져오는 1번 + 목록 항목 수(N)만큼 더 실행되는 조회를 합친 횟수예요.
- **연관 데이터**: 게시글의 작성자, 주문의 상품처럼 다른 테이블에 있는 짝 정보예요.
- **조인(JOIN)**: 두 테이블을 한 쿼리로 엮어서 함께 가져오는 SQL이에요.

데이터가 몇 개 없을 때는 티가 안 나서, 개발 중에는 잘 모르다가 데이터가 쌓이면 갑자기 화면이 느려지는 원인으로 자주 발견돼요. AI가 만든 목록 기능의 실행 로그에 비슷한 SELECT가 줄줄이 찍히면 이 문제를 의심해 보세요.

## body-junior

## 핵심
- `<association>`·`<collection>`의 `select` 속성은 다른 매핑 구문의 ID다. `column`의 값이 그 select의 파라미터로 넘어간다.
- 이 방식은 간단하지만 큰 데이터나 목록에서는 잘 동작하지 않는다. 이것이 MyBatis 문서가 말하는 "N+1 Selects 문제"다.
- 대안은 중첩 결과(Nested Results)다. 테이블을 조인한 하나의 ResultSet을 `resultMap` 속성으로 연결한 결과맵에 매핑한다.

## 순서
1. 목록을 가져오는 SQL 하나가 실행된다 ("+1").
2. 돌아온 레코드마다 상세 데이터를 위한 select가 실행된다 ("N").
3. 결과적으로 수백, 수천 번의 SQL이 실행될 수 있다.

중첩 결과 매핑은 조인 결과를 한 번 받아 행을 돌며 부모·자식 객체를 조립하므로 2단계가 사라진다. 이때 MyBatis는 `<id>` 값으로 같은 부모 행을 알아보기 때문에 `<id>`를 빠뜨리면 안 된다.

## 주의
- 지연 로딩을 켜도 목록을 받자마자 반복하며 연관 데이터에 접근하면 성능이 오히려 많이 나빠진다.
- `<id>`에는 결과 중 유일한 것을 가려낼 수 있는 프로퍼티를 고른다. 기본키가 가장 좋다.

## body-senior

## 설계 의도
MyBatis는 연관 관계를 두 방식으로 열어 둔다. 중첩 select는 구문을 작고 재사용 가능하게 두지만 실행 횟수가 결과 행 수에 비례한다. 중첩 결과는 조인 한 번으로 끝나지만 resultMap이 커지고, 조인 결과의 중복 행을 `<id>`로 묶어 객체로 접어야 한다. 문서는 `<id>`가 캐시와 중첩 결과 매핑에서 특히 성능에 영향을 준다고 설명한다.

## 고르는 기준
- 목록 화면처럼 부모가 많으면 중첩 결과 쪽이 낫다.
- 문서도 association·collection의 중첩 단계와 조합에는 제한이 없지만, 매핑할 때 성능을 생각하고 단위 테스트와 성능 테스트로 가장 좋은 방법을 찾으라고 권한다.

## 위험
- 조인 결과에 자동 매핑을 FULL로 쓰면, Blog와 Author가 모두 `id` 칼럼을 가질 때 Author의 id가 Blog의 id로 채워지는 문제가 생긴다. 기본값 PARTIAL을 유지하고 칼럼 별칭을 나눈다.
- `notNullColumn`을 지정하지 않으면 자식 객체는 칼럼 중 하나라도 null이 아니면 만들어진다. 외부 조인에서 빈 자식 객체가 생기지 않는지 확인한다.
- 내포된 결과가 큰 구문에서는 `resultOrdered`가 메모리 사용과 관련된 선택지가 된다.

## example

```java
// 문제: 게시글 20개면 쿼리 21번
List<Post> posts = postMapper.findPage(page);
for (Post post : posts) {
    post.setAuthor(userMapper.findById(post.getUserId()));
}
```

```java
// 개선: 쿼리 2번
List<Post> posts = postMapper.findPage(page);
List<Long> userIds = posts.stream().map(Post::getUserId).distinct().toList();
Map<Long, User> users = userMapper.findByIds(userIds).stream()
        .collect(Collectors.toMap(User::getId, u -> u));
posts.forEach(p -> p.setAuthor(users.get(p.getUserId())));
```
