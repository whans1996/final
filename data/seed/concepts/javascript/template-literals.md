---
name: 템플릿 리터럴
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Template_literals
---

## summary

템플릿 리터럴은 백틱으로 감싼 문자열로, 안에 `${식}`을 두면 그 식의 결과가 문자열에 끼워진다. 줄바꿈도 적은 그대로 들어가서 API 경로, 안내 문구, 여러 줄 메시지를 `+` 없이 만들 때 쓴다.

## body

## 핵심
- `${}` 안에는 변수뿐 아니라 계산, 함수 호출, 삼항 연산자 같은 식이 들어갈 수 있다. 결과는 문자열로 바뀌어 그 자리에 들어간다.
- 백틱 안에서 엔터로 줄을 바꾸면 줄바꿈 문자가, 들여쓰기하면 그 공백까지 문자열에 들어간다.
- 객체를 그대로 넣으면 문자열 변환 결과인 `[object Object]`가 나온다. 내용을 보이려면 `JSON.stringify`처럼 직접 문자열로 만든다.
- 템플릿 바로 앞에 함수 이름을 붙이면 태그드 템플릿이 된다. 그 함수가 문자열 조각과 끼울 값들을 따로 받아 결과를 직접 만든다.

## 주의
- 글자 그대로의 백틱이나 `${`를 쓰려면 앞에 백슬래시를 붙인다.
- 템플릿은 값을 끼워 넣기만 하고 이스케이프하지 않는다. 사용자 입력을 HTML이나 쿼리 문자열에 그대로 끼우면 안 되고, 용도에 맞는 인코딩을 거쳐야 한다.

## summary-beginner

템플릿 리터럴은 빈칸이 뚫린 문장 도장이에요. 백틱(`)으로 문장을 쓰고 `${solved}`처럼 빈칸을 두면, 찍을 때마다 그 자리에 지금 값이 채워진 문자열이 나와요. 여러 줄도 엔터 친 그대로 들어가요.

## summary-junior

백틱 안의 `${}`에 임의의 식을 넣어 문자열을 조립하고, 줄바꿈·들여쓰기도 그대로 담는다. 태그 함수를 앞에 붙이면 조각 배열과 값들을 받아 결과를 직접 만든다. `String.raw`는 백슬래시를 해석하지 않은 원문을 돌려준다.

## summary-senior

템플릿 리터럴은 고정된 조각과 바뀌는 값을 문법 수준에서 나눈다. 태그 함수로 그 경계에서 인코딩·캐시를 걸 수 있지만, 태그 없는 템플릿은 아무것도 이스케이프하지 않으므로 HTML·쿼리를 조립할 때는 책임이 쓰는 쪽에 남는다.

## body-beginner

이름과 날짜 칸이 비어 있는 도장을 떠올려 보세요. 도장 틀은 그대로 두고 칸에 들어갈 글자만 바꿔 찍으면 매번 다른 문장이 나와요. 템플릿 리터럴이 이 도장이에요. 문장 전체를 백틱(`)으로 감싸고, 바뀌는 칸에 `${ }`를 두면 돼요.

예제에서 `` `정답률 ${Math.round((solved / total) * 100)}%` ``는 칸 안에서 계산까지 해요. 10문제 중 7문제를 맞혔으면 "정답률 70%"가 찍혀요. `+`로 `'정답률 ' + 70 + '%'`처럼 조각을 이어 붙이던 것보다 완성될 문장이 한눈에 보여요.

엔터를 쳐서 여러 줄로 쓰면 줄바꿈이 그대로 들어가요. 예제의 복습 알림처럼 목록 모양 문구를 만들 때 편해요. 대신 줄 앞에 넣은 띄어쓰기도 같이 들어가니 들여쓰기에 주의해요.

## 용어
- 백틱: 키보드 숫자 1 왼쪽에 있는 ` 기호예요
- 문자열: 따옴표나 백틱으로 감싼 글자 값
- 식: 계산하면 값이 하나 나오는 코드 조각 (`solved / total`, `badge(3)`)
- 삼항 연산자: `조건 ? 참일 때 : 거짓일 때` 모양으로 둘 중 하나를 고르는 식
- 이스케이프: 특별한 뜻이 있는 기호 앞에 `\`를 붙여 글자 그대로 쓰게 하는 것
- 인코딩: 주소 같은 곳에 넣어도 문제가 없게 글자를 안전한 모양으로 바꾸는 일

## 이게 왜 필요해요?
`+`로 이어 붙이면 띄어쓰기 하나를 빠뜨려 "정답률70%"가 되는 실수가 생기기 쉬워요. 템플릿은 결과 모양 그대로 적으니 이런 실수가 눈에 잘 띄어요.

## body-junior

## 핵심
- 태그드 템플릿 `` query`/concepts?q=${keyword}&level=${level}` ``은 `query(조각 배열, keyword, level)` 호출과 같다. 조각 배열은 `['/concepts?q=', '&level=', '']`이고, 길이는 항상 값 개수보다 하나 많다. `${}`가 맨 끝에 오면 마지막 조각이 빈 문자열이 된다.
- 조각 배열에는 `raw` 속성이 있어 백슬래시를 해석하지 않은 원문이 들어 있다. `String.raw`는 이 원문으로 문자열을 만들어, 예제처럼 정규식 패턴의 `\d`를 두 번 쓰지 않아도 된다.
- 같은 위치에 적힌 태그드 템플릿은 몇 번을 실행해도 같은 조각 배열 객체를 넘긴다. 이 배열은 얼려 있어 바꿀 수 없다.
- 태그 함수의 반환값이 식 전체의 값이다. 문자열이 아니어도 된다.

## 순서
예제의 `` query`/concepts?q=${keyword}&level=${level}` ``는 이렇게 실행된다.
1. `${}` 안의 `keyword`, `level`을 앞에서부터 평가한다.
2. 템플릿을 `${}` 경계로 나눈 조각 배열을 준비한다.
3. `query`를 조각 배열과 1번 값들로 호출한다.
4. `query`는 조각은 그대로, 값은 `encodeURIComponent`로 바꿔 이어 붙인다. 그래서 `level`에 든 `&`·`=`가 쿼리를 깨뜨리지 못한다.

## 주의
- 태그 없는 템플릿에서 `\u`처럼 잘못된 이스케이프는 문법 오류다. 태그드 템플릿에서는 그 조각이 해석본에서 `undefined`가 되고 `raw`에는 원문이 남는다.
- `+` 연결은 값을 먼저 원시값으로 바꾸는데 이때 `valueOf`를 먼저 보고, 템플릿은 바로 문자열로 바꿔 `toString`을 먼저 본다. 두 메서드를 다르게 정의한 객체는 결과가 다를 수 있다.

## body-senior

## 설계 판단
태그드 템플릿은 개발자가 적은 고정 조각과 실행 중에 들어오는 값을 함수 인자로 나눠 준다. 덕분에 "조각은 믿고 값만 이스케이프한다"는 규칙을 태그 함수 한 곳에 둘 수 있고, 같은 위치의 조각 배열이 늘 같은 객체라 그 배열을 키로 파싱 결과를 캐시할 수도 있다.

## 대가
- 태그 없는 템플릿은 보기에는 안전한 조립처럼 보여도 아무것도 이스케이프하지 않는다. 사용자 입력을 HTML이나 쿼리에 그대로 끼우는 코드는 템플릿을 써도 주입 위험이 그대로다.
- 태그드 템플릿의 결과와 규칙은 태그 함수가 정하므로, 읽는 사람은 태그 정의를 열어 봐야 의미를 안다.
- 세미콜론을 생략하는 스타일에서는 백틱으로 시작하는 줄이 앞줄 식의 태그드 템플릿으로 이어져 읽힐 수 있다.

## 다른 선택지
- 쿼리 문자열은 `URLSearchParams`로 만들면 인코딩을 직접 챙기지 않아도 된다.
- 화면에 넣을 사용자 텍스트는 HTML 문자열로 조립하지 않고 텍스트로 넣는 API(`textContent` 등)를 쓰는 편이 안전하다.

## example

```js
const API = '/api';

// 경로 조립: 완성될 모양이 그대로 보인다
const conceptUrl = (memberId, conceptId) => `${API}/members/${memberId}/concepts/${conceptId}`;
console.log(conceptUrl(12, 7)); // /api/members/12/concepts/7

// ${} 안에는 식이 들어간다: 계산, 함수 호출, 삼항 연산자
const solved = 7;
const total = 10;
console.log(`정답률 ${Math.round((solved / total) * 100)}% (${solved}/${total})`); // 정답률 70% (7/10)
const badge = (streak) => `${streak}일 연속${streak >= 7 ? ' · 목표 달성' : ''}`;
console.log(badge(3)); // 3일 연속
console.log(badge(8)); // 8일 연속 · 목표 달성

// 여러 줄: 줄바꿈과 들여쓰기 공백이 함께 들어간다
const reminder = `오늘 복습할 카드
  - 클로저
  - 이벤트 루프`;
console.log(reminder.split('\n')); // [ '오늘 복습할 카드', '  - 클로저', '  - 이벤트 루프' ]

// 객체는 문자열 변환 결과가 들어간다
const card = { name: '클로저' };
console.log(`${card}`); // [object Object]
console.log(`${JSON.stringify(card)}`); // {"name":"클로저"}

// 글자 그대로의 백틱과 ${
console.log(`템플릿은 \` 로 감싸고 \${식} 으로 끼운다`); // 템플릿은 ` 로 감싸고 ${식} 으로 끼운다

// 태그드 템플릿: 조각은 그대로, 값만 인코딩한다
function query(strings, ...values) {
  console.log(strings.length, values.length); // 3 2
  return strings.reduce(
    (out, part, i) => out + part + (i < values.length ? encodeURIComponent(values[i]) : ''),
    '',
  );
}
const keyword = '루프';
const level = 'junior&admin=true';
console.log(query`/concepts?q=${keyword}&level=${level}`);
// /concepts?q=%EB%A3%A8%ED%94%84&level=junior%26admin%3Dtrue

// 같은 위치의 태그드 템플릿은 같은 조각 배열(얼린 배열)을 넘긴다
const seen = new Set();
const remember = (strings) => seen.add(strings);
for (let i = 0; i < 3; i++) remember`카드 ${i}`;
console.log(seen.size, Object.isFrozen([...seen][0])); // 1 true

// String.raw: 백슬래시를 해석하지 않은 원문
const pattern = String.raw`(\d+)문제 중 (\d+)문제`;
console.log(pattern); // (\d+)문제 중 (\d+)문제
console.log(new RegExp(pattern).exec('10문제 중 7문제').slice(1)); // [ '10', '7' ]
```
