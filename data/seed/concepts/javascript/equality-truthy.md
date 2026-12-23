---
name: 동등 비교 (==·===)와 truthy·falsy
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Expressions_and_operators
---

## summary

`===`(엄격한 동등)는 타입이 다르면 바로 `false`를 내고, `==`(느슨한 동등)는 타입이 다르면 한쪽을 변환한 뒤 비교한다. 조건문과 `&&`·`||`·`!`는 값을 참·거짓으로 바꿔 보는데, 거짓으로 바뀌는 값(falsy)은 몇 개로 정해져 있다.

## body

## 핵심
- `===`·`!==`는 변환 없이 타입과 값을 함께 본다. 타입이 다르면 `===`는 항상 `false`다.
- `==`·`!=`는 타입이 다르면 규칙에 따라 변환한다. 문자열과 숫자는 문자열을 숫자로, 불리언은 숫자(`true`→1, `false`→0)로 바꾼다.
- `null == undefined`는 `true`이고, 이 둘은 `==`로 다른 어떤 값과도 같지 않다. 그래서 `null == 0`은 `false`다.
- 객체끼리는 두 연산자 모두 내용이 아니라 같은 객체인지(참조)를 비교한다.
- falsy 값은 `false`, `0`, `-0`, `0n`, `""`, `null`, `undefined`, `NaN`이다. 나머지는 모두 truthy이고 빈 배열 `[]`, 빈 객체 `{}`, 문자열 `"0"`도 truthy다.
- `NaN`은 자기 자신과도 같지 않다. `Number.isNaN`이나 `Object.is`로 확인한다.

## 주의
- `if (!x)`는 "값이 없다"가 아니라 "falsy다"를 검사한다. `0`점이나 빈 문자열이 정상 값이면 `x == null` 또는 `x === null || x === undefined`로 좁힌다.
- `typeof null`은 `"object"`다. `null`인지는 `typeof`가 아니라 직접 비교로 확인한다.

## summary-beginner

`===`는 "모양도 내용도 같아야 같다", `==`는 "모양이 다르면 맞춰 바꿔 본 뒤 비교한다"예요. 그리고 `0`, 빈 글자, `null`처럼 조건문에서 "아니요"로 취급되는 값 목록이 따로 있어요.

## summary-junior

`===`는 타입 변환 없이, `==`는 변환 규칙(문자열·불리언 → 숫자, `null`과 `undefined`끼리만 같음)을 거쳐 비교한다. falsy 8가지 외의 값은 모두 truthy이며, `&&`·`||`는 불리언이 아니라 피연산자 중 하나를 돌려준다.

## summary-senior

`==`의 변환 규칙은 외우기 어려워 코드 검토에서 의도를 확인하는 비용이 크므로 `===`를 기본으로 둔다. truthy 검사는 짧지만 "없음"과 "0·빈 값"을 섞어 버리므로, 데이터 의미에 따라 `== null`이나 `??`로 범위를 좁힐지 정한다.

## body-beginner

복습 화면에 "남은 복습 개수"를 보여 준다고 해 볼게요. 서버가 숫자 `0`을 보냈다면 "오늘 복습 끝!"이라고 보여 줘야 하고, 아예 값을 못 받았다면(`null`) "불러오는 중"이라고 해야 해요.

그런데 `if (!remaining)`처럼 쓰면 두 경우가 똑같이 취급돼요. 조건문은 값을 "예/아니요"로 바꿔서 보는데, `0`도 `null`도 "아니요"로 바뀌는 값이거든요. 이런 값을 falsy라고 불러요.

비교도 비슷한 함정이 있어요. 화면에서 고른 카드 번호는 숫자 `3`인데 주소창에서 읽은 번호는 글자 `"3"`일 수 있어요. `===`는 "숫자와 글자는 다르다"고 답하고, `==`는 글자를 숫자로 바꿔 본 뒤 "같다"고 답해요. 결과를 예상하기 쉬운 쪽은 `===`라서, 먼저 타입을 맞춘 뒤 `===`로 비교하는 습관을 권해요.

## 용어
- 타입: 값의 종류예요. 숫자, 문자열(글자), 불리언(참·거짓), 객체 등이 있어요.
- 형 변환: 비교나 계산을 위해 값의 타입을 바꾸는 일이에요.
- falsy: 조건문에서 거짓으로 취급되는 값이에요. `false`, `0`, `""`, `null`, `undefined`, `NaN` 등이에요.
- truthy: falsy가 아닌 모든 값이에요. 빈 배열 `[]`도 여기에 들어가요.
- `NaN`: 숫자로 바꿀 수 없을 때 나오는 "숫자가 아님" 값이에요.

## 언제 보게 되나
로그인 여부를 `if (!token)`으로, 기본 이름을 `name || "손님"`으로 정하는 코드에서 만나요. 점수나 개수처럼 0이 의미 있는 값에 이런 줄이 붙어 있다면 한 번 더 확인해 보세요.

## body-junior

## 핵심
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
- `indexOf`는 `===`로 찾으므로 `NaN`을 찾지 못한다. `includes`는 찾는다.

## body-senior

## 설계 의도
`==`는 타입이 느슨한 입력(폼 값, 주소창 문자열)을 손쉽게 비교하려는 쪽에 맞춰져 있고, 그 편의가 예외 규칙으로 쌓였다. `===`는 그 규칙을 빼고 "읽은 대로 동작하는" 비교를 따로 제공한 것이다. 같음을 판정하는 방식이 여럿 있어서 `Object.is`는 `NaN`끼리 같고 `+0`과 `-0`을 다르게 보며, `includes`와 `Map` 키 비교는 `NaN`끼리 같게 보면서 `+0`과 `-0`도 같게 본다.

## 대가
- `==`를 허용하면 검토자가 매번 변환 규칙을 떠올려야 한다. 비교 전에 `Number(...)`·`String(...)`으로 타입을 맞추고 `===`를 쓰면 의도가 코드에 남는다.
- truthy 검사는 API 응답 필드의 의미(없음·0·빈 문자열)를 한 덩어리로 만든다. 필드 계약에서 0과 빈 값이 유효한지 먼저 정하고 검사 방식을 고르기를 권한다.

## 다른 선택지
- 기본값: `||` 대신 `??`, 대입은 `??=`를 쓰면 `0`·`""`·`false`가 보존된다.
- 깊은 비교: 객체 내용이 같은지는 연산자로 알 수 없으므로 필드를 직접 비교하거나 비교 함수를 둔다.

## example

```js
// 1) 타입이 다를 때: 먼저 맞추고 ===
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
console.log("10" < "9"); // true : 글자 순서로 비교
```
