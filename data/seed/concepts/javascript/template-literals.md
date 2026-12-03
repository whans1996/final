---
name: 템플릿 리터럴
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Template_literals
---

## summary

템플릿 리터럴은 백틱(`)으로 감싼 문자열로, `${식}` 자리에 값을 끼워 넣고 여러 줄을 그대로 쓸 수 있다. API 경로나 화면 문구를 `+` 연결 없이 읽기 쉽게 조립할 때 쓴다.

## body

## 핵심
- 백틱으로 감싸고, `${expression}` 자리에는 식을 계산해 문자열로 바꾼 값이 들어간다.
- 소스에 적은 줄바꿈이 그대로 문자열 값에 들어가서 `\n` 없이 여러 줄 문자열을 만들 수 있다. 줄 끝에 백슬래시를 두면 줄바꿈 없이 다음 줄과 이어진다.
- `${}` 안에 템플릿을 다시 넣을 수 있다. 조건에 따라 달라지는 클래스 이름처럼 삼항 연산자와 `+`를 섞던 코드를 읽기 쉽게 바꾼다.
- 템플릿 앞에 함수를 붙이면 태그드 템플릿이다. 태그 함수는 첫 인자로 문자열 조각 배열을, 나머지 인자로 `${}`의 값들을 받고, 문자열이 아닌 값을 돌려줘도 된다.

## 주의
- 백틱 자체는 `` \` ``로, `${`를 글자 그대로 쓰려면 `\${`로 이스케이프한다.
- 태그 없는 템플릿에서 `\unicode`처럼 잘못된 이스케이프는 SyntaxError다. 백슬래시가 든 경로 같은 글자는 `String.raw` 태그를 붙여 원문 그대로 쓴다.
- `+`는 피연산자를 먼저 원시값으로 바꾸고, 템플릿은 식을 바로 문자열로 바꾼다. 대부분 결과가 같지만 완전히 같은 동작은 아니다.

## summary-beginner

템플릿 리터럴은 빈칸이 있는 문장 틀이에요. 백틱(`)으로 문장을 쓰고 `${이름}`처럼 빈칸을 두면, 그 자리에 값이 채워진 문자열이 만들어져요.

## summary-junior

`` `${base}/projects/${id}` ``처럼 백틱 안의 `${}`에 식을 넣어 문자열을 조립하고, 줄바꿈도 그대로 담는다. 함수를 앞에 붙인 태그드 템플릿은 조각 배열과 값들을 그 함수에 넘긴다.

## summary-senior

템플릿 리터럴은 문자열 조립을 문법으로 끌어올리고, 태그 함수로 조립 방식 자체를 바꿀 수 있게 했다. 대신 태그드 템플릿의 결과는 태그 함수가 정하므로, 읽는 쪽이 그 태그가 무엇을 돌려주는지 알아야 한다.

## body-beginner

편지 양식을 떠올려 보세요. "___님, 주문하신 ___이(가) 도착했어요."처럼 빈칸이 있는 틀에 이름과 물건만 바꿔 넣으면 편지가 완성돼요. 템플릿 리터럴이 바로 이 틀이에요. 백틱(`)으로 문장을 감싸고, 빈칸 자리에 `${name}`처럼 적으면 그 값이 채워져요.

예전에는 `"/api/projects/" + id + "/cards"`처럼 `+`로 조각을 이어 붙였어요. 템플릿으로 쓰면 `` `/api/projects/${id}/cards` ``가 되어, 완성될 모양이 한눈에 보여요. 엔터를 쳐서 여러 줄로 쓰면 줄바꿈도 그대로 들어가요.

## 용어
- 백틱: 키보드 숫자 1 왼쪽에 있는 ` 기호
- 리터럴: 코드에 값을 직접 적어 넣은 것
- 치환: `${}` 자리를 계산한 값으로 바꾸는 일
- 이스케이프: 특별한 뜻이 있는 기호 앞에 `\`를 붙여 글자 그대로 쓰게 하는 것
- 태그 함수: 템플릿 바로 앞에 붙여 조립 방법을 정하는 함수

## 언제 보게 되나
API를 부르는 코드에서 주소에 id나 쿼리를 끼워 넣을 때, 화면에 "총 3개"처럼 숫자가 들어간 문구를 만들 때 보게 돼요.

## body-junior

## 핵심
- 모양은 네 가지다: 한 줄 문자열, 여러 줄 문자열, `${}`가 있는 문자열, 태그드 템플릿.
- 태그 함수의 첫 인자(문자열 조각 배열)는 치환 개수보다 항상 하나 많다. 그래서 `${}`로 시작하거나 끝나도 앞뒤에 빈 문자열 조각이 있다.
- 조각 배열의 `raw` 속성에는 이스케이프를 처리하지 않은 원문이 들어 있다. `String.raw`는 이 원문으로 문자열을 만든다.

## 순서
태그드 템플릿 `` highlight`${user}님, 오늘 ${count}문제` ``는 이렇게 실행된다.
1. `${}` 안의 식 `user`, `count`를 계산한다.
2. 템플릿을 `${}` 기준으로 나눈 조각 배열 `["", "님, 오늘 ", "문제"]`를 만든다.
3. `highlight(조각 배열, user값, count값)`을 호출한다.
4. 태그 함수가 돌려준 값이 식 전체의 결과가 된다.

조각과 값을 따로 받기 때문에, 태그 함수는 값만 골라 강조하거나 바꾸는 식으로 조립 규칙을 정할 수 있다.

## 주의
- 태그 없는 템플릿은 잘못된 이스케이프를 허용하지 않는다. 태그드 템플릿에서는 그런 조각이 조각 배열에 `undefined`로, `raw`에는 원문으로 들어간다.
- 태그드 템플릿에는 옵셔널 체이닝을 쓸 수 없다. `` console?.log`hi` ``는 SyntaxError다.

## body-senior

## 설계 의도
태그드 템플릿은 문자열 조각과 치환 값을 나눠 함수에 넘긴다. 같은 위치의 태그드 템플릿은 평가할 때마다 똑같은 조각 배열을 넘기고, 이 배열과 `raw`는 얼려 있어 바꿀 수 없다. 그래서 태그 함수는 조각을 안전하게 기준으로 삼을 수 있고, 결과가 꼭 문자열이 아니어도 된다.

## 다른 선택지
- `+` 연결: 식이 많아지면 읽기 어렵다. 템플릿은 식을 바로 문자열로 바꾸고 `+`는 먼저 원시값으로 바꾼다는 작은 차이도 있다.
- `String.raw`: 이스케이프를 처리하지 않은 원문이 필요할 때 쓴다. 태그드 템플릿은 잘못된 이스케이프 제한이 없어 LaTeX 같은 다른 문법을 담을 수 있다.
- 항등 태그 `(strings, ...values) => String.raw({ raw: strings }, ...values)`: 태그 없는 템플릿처럼 동작하지만, 도구가 특정 태그 이름(예: HTML 포매터의 `html`)을 알아보게 할 수 있다.

## 위험
템플릿은 태그 뒤에 붙는 문법이라, 앞줄 식 바로 뒤에 템플릿으로 시작하는 줄이 오면 자동 세미콜론이 들어가지 않는다. `const a = console?.log` 다음 줄이 템플릿으로 시작하면 두 줄이 하나의 태그드 템플릿으로 읽혀 SyntaxError가 난다. 줄 끝 세미콜론을 생략하는 스타일이라면 이 경우를 조심해서 본다.

## example

```js
const BASE = "/api/v1";

// API 경로 조립: + 연결보다 완성될 모양이 잘 보인다
function conceptsUrl(projectId, page = 0) {
  return `${BASE}/projects/${projectId}/concepts?page=${page}`;
}
console.log(conceptsUrl(42)); // /api/v1/projects/42/concepts?page=0
const viaPlus = BASE + "/projects/" + 42 + "/concepts?page=" + 0;
console.log(viaPlus === conceptsUrl(42)); // true

// 여러 줄: 소스의 줄바꿈이 그대로 들어간다
const count = 3;
const message = `안녕하세요.
오늘 복습할 카드는 ${count}장입니다.`;
console.log(message);

// 중첩 템플릿: 조건에 따라 달라지는 클래스 이름
function cardClass(isLarge, isCollapsed) {
  return `card ${isLarge ? "" : `icon-${isCollapsed ? "expander" : "collapser"}`}`;
}
console.log(cardClass(false, true)); // card icon-expander

// 이스케이프
console.log(`\` 와 \${count}`); // ` 와 ${count}

// 태그드 템플릿: 조각 배열은 치환보다 항상 1개 많다
function highlight(strings, ...values) {
  console.log(strings.length, values.length); // 3 2
  return strings.reduce(
    (out, str, i) => out + str + (i < values.length ? `[${values[i]}]` : ""),
    "",
  );
}
const user = "민지";
console.log(highlight`${user}님, 오늘 ${count}문제`); // [민지]님, 오늘 [3]문제

// String.raw: 이스케이프를 처리하지 않은 원문
console.log(String.raw`C:\users\dev`); // C:\users\dev
// 태그 없이 `C:\users\dev`라고 쓰면 \u 때문에 SyntaxError
```
