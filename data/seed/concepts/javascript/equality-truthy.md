---
name: 동등 비교 (==·===)와 truthy·falsy
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/ko/docs/Web/JavaScript/Equality_comparisons_and_sameness
---

## summary

`===`는 형 변환 없이 값과 타입을 함께 비교하고, `==`는 타입이 다르면 먼저 변환한 뒤 비교한다. 조건문에서는 값이 참처럼(truthy) 또는 거짓처럼(falsy) 취급되는 규칙도 함께 알아야 한다.

## body

## 핵심
- `===`(엄격한 동등)는 형 변환을 하지 않는다. 결과를 예측하기 쉬워 대부분의 경우 이쪽을 쓴다.
- `==`(느슨한 동등)는 타입이 다르면 변환한다. `0 == "0"`은 `true`, `null == undefined`는 `true`, `null == false`는 `false`다.
- 객체·배열끼리는 내용이 아니라 같은 객체를 가리키는지를 본다. `{} === {}`는 `false`다.
- `NaN`은 `==`, `===` 모두에서 자기 자신과도 같지 않다. `Object.is(NaN, NaN)`은 `true`다.
- `if (값)`은 값을 불리언처럼 본다. `false`, `0`, `""`, `null`, `undefined`, `NaN`은 거짓으로, 빈 배열 `[]`과 빈 객체 `{}`는 참으로 취급된다.

## 주의
- `if (count)`는 `count`가 `0`일 때도 거짓이 된다. "값이 있는지"를 보려면 `count !== undefined`처럼 직접 비교한다.
- `[NaN].indexOf(NaN)`은 `-1`이지만 `[NaN].includes(NaN)`은 `true`다. 두 메서드의 비교 방식이 다르다.
- 서버에서 온 숫자가 문자열일 수 있다. `===`로 비교하기 전에 타입을 맞춘다.

## summary-beginner

`===`는 "모양까지 똑같아야 같다", `==`는 "바꿔 보면 같으면 같다"는 비교예요. 조건문은 0이나 빈 글자처럼 거짓 쪽으로 보는 값들이 따로 정해져 있어요.

## summary-junior

`===`는 타입 변환 없이, `==`는 ToPrimitive·숫자 변환을 거쳐 비교하며, `Object.is`는 `NaN`과 `±0`만 다르게 본다. 배열의 `indexOf`는 `===`, `includes`·`Map`·`Set`은 SameValueZero를 쓴다.

## summary-senior

`==`는 편의를 위해 형 변환 규칙을 숨겼고 그 대가로 결과 예측이 어려워졌다. `===`를 기본으로 두고, `-0`과 `NaN`을 구별해야 하는 드문 경우에만 `Object.is`를 고른다.

## body-beginner

쌍둥이를 비교한다고 생각해 보세요. `===`는 얼굴도, 입은 옷도 똑같아야 "같다"고 해요. `==`는 옷을 갈아입혀 보고 얼굴이 같으면 "같다"고 해요. 그래서 숫자 `0`과 글자 `"0"`은 `==`로는 같고, `===`로는 달라요.

조건문 `if (값)`은 값을 "예/아니오"로 바꿔서 봐요. 어떤 값은 아니오(falsy) 쪽으로, 나머지는 예(truthy) 쪽으로 정해져 있어요.

## 용어
- 형 변환: 비교하려고 값의 타입을 바꾸는 것 (글자 `"5"`를 숫자 `5`로 등)
- 엄격한 동등 (`===`): 타입을 바꾸지 않고 비교
- 느슨한 동등 (`==`): 타입이 다르면 바꿔서 비교
- falsy: 조건문에서 거짓으로 보는 값. `false`, `0`, `""`(빈 글자), `null`, `undefined`, `NaN` 등
- truthy: falsy가 아닌 모든 값. 빈 배열 `[]`도 여기에 들어가요

## 언제 보게 되나
AI가 쓴 Vue 코드의 `v-if="items.length"`나 `if (!token)` 같은 줄이 truthy·falsy를 이용한 코드예요. 개수가 0인지, 값이 아예 없는지를 섞어 쓰면 화면이 엉뚱하게 숨겨질 수 있어요.

## body-junior

## 핵심
- 피연산자 타입이 같으면 `==`와 `===`는 같은 결과를 낸다.
- 타입이 다를 때 `==`는 이렇게 변환한다: 불리언은 숫자(`true`→1, `false`→0)로, 숫자와 문자열이면 문자열을 숫자로, 객체와 원시 값이면 객체를 원시 값으로 바꾼다.
- `null`과 `undefined`는 `==`로 서로에게만 같다.
- 내장 기능마다 비교 방식이 다르다: `indexOf`·`lastIndexOf`·`switch`의 `case`는 `===`, `includes`·`Map`·`Set`의 키는 SameValueZero(`NaN`끼리 같고 `+0`과 `-0`도 같다).

## 순서
`a == b`는 다음 순서로 판단한다.
1. 타입이 같으면 변환 없이 비교한다. 객체면 같은 참조인지 본다.
2. 한쪽이 `null`, 다른 쪽이 `undefined`면 `true`다. 한쪽만 그렇다면 `false`다.
3. 한쪽이 객체면 원시 값으로 바꾼 뒤 다시 비교한다.
4. 불리언은 숫자로 바꾸고, 숫자와 문자열이면 문자열을 숫자로 바꿔 비교한다.

변환이 여러 단계로 이어지기 때문에 결과를 머릿속으로 따라가기 어렵다. 그래서 `===`가 권장된다.

## 주의
- `switch (NaN) { case NaN: }`은 실행되지 않는다. `case`는 `===`로 비교한다.
- `[NaN].indexOf(NaN)`은 `-1`이다. 포함 여부는 `includes`로 본다.
- `if (list)`는 빈 배열도 참이다. 비었는지는 `list.length === 0`으로 본다.

## body-senior

## 설계 의도
동등 비교는 세 가지다. `==`는 타입이 다른 값도 변환해서 비교하는 편의를, `===`는 변환 없는 예측 가능성을, `Object.is`는 `NaN`과 `±0`까지 값 그대로 구분하는 엄밀함을 택했다. 명세에는 넷째인 SameValueZero도 있고, `includes`, `Map`, `Set`이 이를 쓴다.

## 대가
`==`의 변환 규칙은 피연산자 타입 조합마다 갈래가 있어 리뷰에서 의도를 확인하기 어렵다. 반대로 `===`만 쓰면 `NaN`을 찾을 수 없어 `indexOf`가 `-1`을 돌려준다.

## 다른 선택지
- 기본값은 `===`: 강제 변환이 없어 결과가 예측 가능하고 더 빠르게 평가될 수 있다.
- `Object.is`: `-0`과 `+0`을 구별해야 하는 계산이나 메타 프로그래밍에서만 쓴다.
- `NaN` 검사: `Object.is`보다 `isNaN` 계열로 따로 확인하는 편이 의도가 잘 드러난다.

## 위험
AI 코드가 `if (value)`로 "값이 있는가"를 확인하면 `0`과 빈 문자열이 함께 걸러진다. 수량·점수처럼 0이 정상 값인 필드는 `null`·`undefined`를 직접 비교하도록 바꾼다.

## example

```js
console.log(0 == "0"); // true  : 문자열을 숫자로 바꿔 비교
console.log(0 === "0"); // false : 타입이 다르다
console.log(null == undefined); // true
console.log(null == false); // false
console.log({ a: 1 } === { a: 1 }); // false : 서로 다른 객체

console.log(NaN === NaN); // false
console.log(Object.is(NaN, NaN)); // true
console.log([NaN].indexOf(NaN)); // -1  (===로 비교)
console.log([NaN].includes(NaN)); // true (SameValueZero)

// 서버가 준 id가 문자열일 때
const selectedId = 3;
const rows = [{ id: "3", name: "A" }];
const found = rows.find((r) => Number(r.id) === selectedId);
console.log(found?.name); // "A"

// truthy·falsy 함정: 0이 정상 값인 경우
function scoreText(score) {
  if (!score) return "점수 없음"; // 0점도 여기로 빠진다
  return `${score}점`;
}
function scoreTextFixed(score) {
  if (score === null || score === undefined) return "점수 없음";
  return `${score}점`;
}
console.log(scoreText(0), scoreTextFixed(0)); // "점수 없음" "0점"
console.log(Boolean([]), Boolean("")); // true false
```
