---
name: 동등 비교 (==·===)와 truthy·falsy
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Expressions_and_operators
---

## summary

`===`는 타입을 바꾸지 않고 값과 타입이 모두 같을 때만 참이고, `==`는 타입이 다르면 비교에 맞는 타입으로 바꿔 본 뒤 비교한다. `&&`·`||`·`!`는 `0`·`""`·`null`처럼 `false`로 바뀌는 값(falsy)을 거짓으로 다룬다.

## body

## 핵심
- `==`·`!=`는 피연산자 타입이 다르면 비교에 맞는 타입으로 바꾸려 하고, 그 결과 대개 숫자로 비교하게 된다.
- `===`·`!==`는 타입을 바꾸지 않는다. `===`는 값과 타입이 모두 같을 때만 `true`이고, `!==`는 타입이 다르기만 해도 `true`다.
- 문자열끼리는 유니코드 값을 기준으로 사전 순으로 비교한다.
- `null`, `0`, `0n`, `NaN`, 빈 문자열 `""`, `undefined`는 `false`로 바뀔 수 있는 값(falsy)이다. `!`는 피연산자가 `true`로 바뀔 수 있으면 `false`를 돌려준다.
- `&&`·`||`·`??`는 불리언이 아니라 피연산자 중 하나를 그대로 돌려준다. `"Cat" || "Dog"`는 `"Cat"`, `"Cat" && "Dog"`는 `"Dog"`다.

## 주의
- `count || 10`처럼 기본값을 주면 falsy인 `0`이나 `""`도 기본값으로 바뀐다. 이런 값이 정상일 때는 `null`·`undefined`일 때만 오른쪽을 고르는 `??`가 낫다.
- `typeof null`은 `"object"`를 돌려준다. 그래서 `null`인지는 `typeof`보다 직접 비교로 확인하는 편이 안전하다.
- `null`·`undefined`일 수 있는 값의 속성을 읽을 때 `?.`를 쓰면 `TypeError` 대신 `undefined`가 나온다.

## summary-beginner

`===`는 "종류까지 똑같아야 같다", `==`는 "종류를 맞춰 바꿔 보고 같으면 같다"는 비교예요. `0`이나 빈 글자처럼 거짓으로 바뀌는 값들도 따로 정해져 있어요.

## summary-junior

`==`·`!=`는 타입이 다르면 변환해 비교하고, `===`·`!==`는 변환 없이 엄격하게 비교한다. `&&`·`||`는 falsy 여부로 피연산자 하나를 골라 돌려주며, `??`는 왼쪽이 `null`·`undefined`일 때만 오른쪽을 고른다.

## summary-senior

비교 연산자는 타입이 다르면 변환을 시도하고 `===`·`!==`만 변환 없는 예외로 남겨 두었다. `&&`·`||`는 값을 고르는 연산자라 기본값 코드에서 `0`·`""`까지 걸러지므로, 이런 값이 유효하면 `??`가 더 나은 대안이다.

## body-beginner

`==`와 `===`를 두 상자를 비교하는 검사원이라고 생각해 보세요. `===` 검사원은 상자 종류(타입)가 다르면 바로 "다르다"고 해요. `==` 검사원은 종류가 다르면 같은 종류로 바꿔 본 다음 내용을 비교해요. 그래서 바뀌는 과정을 모르면 결과가 예상과 다르게 느껴질 수 있어요.

`&&`·`||`·`!` 같은 논리 연산자는 값을 참·거짓으로 바꿔서 봐요. `0`, 빈 글자 `""`, `null`, `undefined`, `NaN`처럼 거짓으로 바뀌는 값이 정해져 있어요.

## 용어
- 형 변환: 비교하려고 값의 타입을 알맞게 바꾸는 것이에요.
- 엄격한 동등 (`===`): 타입을 바꾸지 않고, 값과 타입이 모두 같아야 참이에요.
- falsy: `false`로 바뀔 수 있는 값이에요. `null`, `0`, `NaN`, `""`, `undefined` 등이 있어요.
- truthy: `true`로 바뀔 수 있는 값이에요. `"Cat"` 같은 글자가 그 예예요.

## 언제 보게 되나
AI가 쓴 코드의 `!token`이나 `name || "손님"` 같은 줄이 이 규칙을 이용해요. 개수 `0`이 정상 값인데 `||`로 기본값을 주면 `0`이 기본값으로 바뀌어 버리니 조심하세요.

## body-junior

## 핵심
- 비교 연산자는 비교 결과를 논리 값으로 돌려준다. 피연산자는 숫자·문자열·불리언·객체일 수 있다.
- `===`는 값과 타입이 모두 같을 때, `!==`는 타입은 같은데 값이 다르거나 타입이 다를 때 `true`다.
- `&&`는 왼쪽이 `false`로 바뀔 수 있으면 왼쪽을, 아니면 오른쪽을 돌려준다. `||`는 왼쪽이 `true`로 바뀔 수 있으면 왼쪽을, 아니면 오른쪽을 돌려준다.
- `??`는 왼쪽이 `null`도 `undefined`도 아니면 왼쪽을 돌려준다. `0 ?? 4`는 `0`, `false ?? 3`은 `false`다.

## 순서
1. `a == b`에서 두 타입이 같지 않으면 JavaScript가 비교에 알맞은 타입으로 바꾸려 한다.
2. 이 변환은 대개 두 값을 숫자로 비교하는 결과가 된다.
3. `===`·`!==`는 이 변환 단계 없이 비교한다. 그래서 타입이 다르면 `===`의 결과는 언제나 `false`다.
4. 논리 연산자는 falsy `&&` 나머지, truthy `||` 나머지처럼 결과가 정해지면 오른쪽을 평가하지 않는다(단락 평가).

## 왜 이 순서인가
단락 평가 덕분에 `user && user.name`은 `user`가 falsy면 오른쪽을 아예 평가하지 않고 왼쪽 값을 결과로 낸다.

## 주의
- `||`로 기본값을 주면 `0`·`""`도 기본값으로 바뀐다. 이런 값이 유효하면 `??`를 쓴다.
- `x ||= f()`, `x ??= f()` 같은 논리 할당은 각각 `x || f()`, `x ?? f()`의 값을 결과로 낸다.
- `typeof null`은 `"object"`이므로 `null` 검사에 `typeof`를 쓰지 않는다.

## body-senior

## 설계 의도
비교 연산자 대부분은 타입이 다르면 변환을 시도하고, `===`·`!==`만 변환하지 않는 예외로 남아 있다. 문자열끼리는 유니코드 사전 순으로, 타입이 섞이면 대개 숫자로 비교되므로 같은 연산자라도 피연산자 타입에 따라 비교 방식이 바뀐다. 논리 연산자 `&&`·`||`·`??`는 불리언 대신 피연산자 하나를 고르므로 "값 선택 연산자"라고 부르는 편이 더 정확하다.

## 다른 선택지
- `||` 대 `??`: 기본값을 줄 때 `||`는 모든 falsy를, `??`는 `null`·`undefined`만 거른다. `''`이나 `0`이 유효한 값이면 `??`가 낫다.
- `&&` 대 `?.`: `?.`는 객체가 `null`·`undefined`이면 연산을 건너뛰고 `undefined`를 돌려줘 `TypeError`를 막는다.
- 동등 비교는 `===`를 기본으로 두고, 더 엄밀한 같음 판정이 필요하면 MDN이 함께 안내하는 `Object.is`를 살펴보자.

## 위험
AI 코드가 `value || 기본값`이나 `!value`로 "값이 있는가"를 확인하면 `0`, `0n`, `NaN`, `""`도 함께 걸러진다. 수량·점수처럼 0이 정상 값인 필드는 `??`나 `null`·`undefined` 직접 비교로 바꾼다.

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
