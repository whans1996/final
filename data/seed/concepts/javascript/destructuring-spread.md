---
name: 구조 분해 할당과 전개 구문
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/ko/docs/Web/JavaScript/Reference/Operators/Destructuring_assignment
---

## summary

구조 분해 할당은 배열의 요소나 객체의 속성을 한 줄로 꺼내 여러 변수에 담는 문법이다. API 응답이나 함수 옵션 객체에서 필요한 값만 골라 쓸 때 쓴다.

## body

## 핵심
- 배열은 순서대로 꺼낸다: `const [first, second] = arr`. 빈 자리(`[a, , b]`)로 요소를 건너뛸 수 있다.
- 객체는 속성 이름으로 꺼낸다: `const { id, name } = user`. `{ name: userName }`처럼 다른 변수 이름으로 받을 수 있다.
- 꺼낸 값이 `undefined`일 때만 기본값이 쓰인다: `const { size = 20 } = options`.
- `...rest`는 꺼내고 남은 요소(배열)나 속성(객체)을 새 배열·객체로 모은다.
- 함수 매개변수 자리에서도 쓸 수 있다: `function load({ page = 1 } = {})`.

## 주의
- 나머지 요소 `...rest` 뒤에 쉼표를 붙이면 SyntaxError가 난다.
- 선언 없이 객체를 구조 분해해 기존 변수에 넣을 때는 문장 전체를 괄호로 감싼다: `({ a, b } = obj)`. 괄호가 없으면 왼쪽 중괄호가 블록으로 해석된다.
- 매개변수 구조 분해에 `= {}`를 붙이지 않으면 인자 없이 호출할 수 없다.

## summary-beginner

구조 분해 할당은 택배 상자를 열어 안에 든 물건을 이름표 붙은 칸에 한 번에 옮겨 담는 문법이에요. `const { name } = user`처럼 필요한 것만 꺼내요.

## summary-junior

`const [a, b] = arr`, `const { id, name: userName = "익명" } = obj`처럼 배열·객체에서 값을 꺼내 변수에 담고, 이름 바꾸기·기본값·`...rest`·중첩 패턴을 함께 쓸 수 있다.

## summary-senior

여러 줄의 속성 접근을 패턴 하나로 줄여 함수가 어떤 입력을 쓰는지 서명에 드러낸다. 대신 기본값은 `undefined`일 때만 적용되는 규칙과 괄호·쉼표 같은 문법 함정을 알고 써야 한다.

## body-beginner

택배 상자에 물건이 여러 개 들어 있다고 해 볼게요. 하나씩 꺼내 "이건 책, 이건 펜" 하고 따로 놓는 대신, 상자를 열자마자 이름표가 붙은 칸에 한 번에 옮겨 담는 것이 구조 분해 할당이에요.

`const { name, email } = user`라고 쓰면 `user` 객체에서 `name`과 `email`을 꺼내 같은 이름의 변수 두 개를 만들어요. 배열은 이름 대신 순서로 꺼내서 `const [first, second] = list`처럼 써요.

## 용어
- 구조 분해 할당: 배열이나 객체를 뜯어 여러 변수에 나눠 담는 문법
- 기본값: 꺼낸 값이 없을 때(`undefined`) 대신 넣을 값
- 나머지 요소 (`...rest`): 꺼내고 남은 것을 한데 모은 것
- 전개 구문 (`...`): 배열이나 객체를 펼쳐 다른 배열·객체 안에 넣는 문법. 구조 분해의 `...rest`와 모양은 같지만 방향이 반대예요

## 언제 보게 되나
AI가 쓴 Vue 코드에서 `const { data } = await api.get(url)`처럼 응답에서 `data`만 꺼내는 줄을 볼 수 있어요. 함수 매개변수에 `({ page, size })`처럼 중괄호가 있다면 그것도 구조 분해예요.

## body-junior

## 핵심
- 배열 패턴은 위치로 꺼낸다. `[a, b] = [b, a]`는 두 변수의 값을 한 문장으로 바꾼다.
- 객체 패턴은 속성 이름으로 꺼낸다. `{ p: foo }`는 `p` 속성을 `foo` 변수에 담는다.
- 속성 이름이 식별자로 쓸 수 없는 문자열이면 `{ "fizz-buzz": fizzBuzz }`처럼 따옴표로 적고 새 이름을 붙인다. 계산된 키 `{ [key]: value }`도 된다.
- 이름 바꾸기와 기본값을 같이 쓸 수 있다: `{ a: aa = 10 }`.
- 중첩 패턴으로 깊은 값을 한 번에 꺼낼 수 있고, `for (const { id } of list)`처럼 반복문에서도 쓴다.

## 순서
1. 오른쪽 값(배열·객체)을 먼저 평가한다.
2. 패턴의 각 자리에 맞는 요소나 속성을 꺼낸다.
3. 꺼낸 값이 `undefined`이면 그 자리의 기본값을 쓴다.
4. 남은 요소나 속성은 `...rest`가 모은다. 그래서 `...rest`는 패턴의 맨 끝에만 올 수 있다.

## 주의
- `...rest` 뒤에 쉼표를 두면 SyntaxError다.
- 선언 없이 객체 패턴으로 할당하면 `({ a, b } = obj)`처럼 괄호가 필요하다.
- 옵션 객체를 매개변수에서 구조 분해할 때 `= {}`를 빼면 인자 없이 부를 수 없다.

## body-senior

## 설계 의도
매개변수 자리의 객체 구조 분해는 옵션 객체를 받는 함수에서 `options.a`, `options.b`를 반복하던 코드를 서명 하나로 바꾼다. 함수가 실제로 어떤 키를 쓰는지 서명만 보고 알 수 있고, 기본값도 같은 자리에 적힌다.

## 대가
기본값은 꺼낸 값이 `undefined`일 때만 쓰인다. 그래서 다른 값이 들어오면 기본값이 쓰이지 않는다는 점을 서버 응답 형태와 맞춰 확인해야 한다. 또 `...rest` 뒤 쉼표나 선언 없는 객체 할당의 괄호처럼 문법 함정이 있다.

## 다른 선택지
- 속성 접근을 그대로 쓰기: 값 하나만 한 번 쓸 때는 `user.name`이 더 짧고 출처가 바로 보인다.
- 객체 rest(`const { password, ...safe } = user`): 특정 속성을 뺀 새 객체를 만들 때 쓴다. 남은 열거 가능한 속성만 모인다는 점을 알고 쓴다.

## 위험
AI 코드는 깊은 중첩 패턴을 한 줄에 몰아 쓰는 경우가 있다. 읽는 사람이 어떤 경로의 값인지 놓치기 쉬우므로, 두 단계가 넘으면 중간 변수로 나눠 쓰는 편이 낫다.

## example

```js
// API 응답에서 필요한 값만 꺼내기
function toProfileView(response) {
  const {
    data: { id, nickname: name = "익명", tags = [] },
    meta,
  } = response;
  const [mainTag, ...otherTags] = tags;
  return { id, name, mainTag, otherCount: otherTags.length, total: meta?.total };
}

// 옵션 객체를 매개변수에서 구조 분해 (= {} 덕분에 인자 없이 호출 가능)
function buildQuery({ page = 1, size = 20, sort = "createdAt" } = {}) {
  return `?page=${page}&size=${size}&sort=${sort}`;
}

// 특정 속성을 뺀 새 객체 만들기 (객체 rest)
function withoutPassword(user) {
  const { password, ...safe } = user;
  return safe;
}

// 전개 구문으로 펼쳐서 새 배열·객체 만들기
const base = { theme: "light", lang: "ko" };
const settings = { ...base, theme: "dark" };
const ids = [1, 2];
const moreIds = [...ids, 3];

let a = 1;
let b = 2;
[a, b] = [b, a]; // 값 교환

console.log(buildQuery(), buildQuery({ page: 3 }));
console.log(settings, moreIds, a, b);
console.log(withoutPassword({ id: 1, password: "x", email: "a@b.c" }));
console.log(toProfileView({ data: { id: 7, tags: ["vue", "pinia"] }, meta: { total: 1 } }));
```
