---
name: 호이스팅과 TDZ (var·let·const)
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Glossary/Hoisting
---

## summary

호이스팅은 선언이 적힌 줄보다 먼저 효과를 내는 현상을 부르는 비공식 용어다. 함수 선언은 선언 전에도 부를 수 있고, `var`는 선언 전에 읽으면 `undefined`이며, `let`·`const`·`class`는 블록 시작부터 선언 줄까지(TDZ) 읽으면 `ReferenceError`가 난다.

## body

## 핵심
- 언어 명세에는 호이스팅이라는 용어가 없다. 선언이 코드보다 먼저 처리되는 듯 보이는 여러 동작을 묶어 부르는 말이다.
- 함수 선언(`function`, `async function`, 제너레이터 포함): 선언보다 위에서 호출해도 동작한다.
- `var`: 이름은 미리 있지만 값은 대입 줄에 닿을 때까지 `undefined`다. 블록이 아니라 함수 단위로 묶인다.
- `let`·`const`·`class`: 블록 전체에 이름이 걸리지만, 선언 줄을 지나기 전에 접근하면 `ReferenceError`가 난다. 블록 시작부터 선언 줄까지를 TDZ(일시적 사각지대)라고 부른다.
- `import`: 모듈 본문이 실행되기 전에 처리되고, 가져온 모듈의 부수 효과도 먼저 일어난다.

## 주의
- 화살표 함수나 함수 표현식을 `const`에 담으면 함수 선언이 아니라 `const` 규칙을 따른다. 선언 줄보다 위에서 부르면 오류가 난다.
- 블록 안에서 바깥과 같은 이름을 `const`로 선언하면, 선언 줄보다 위에서도 바깥 값이 아니라 아직 준비되지 않은 안쪽 이름을 가리킨다.
- 새 코드에서는 `var` 대신 `let`·`const`를 쓰면 선언 전 사용이 조용한 `undefined` 대신 오류로 드러난다.

## summary-beginner

호이스팅은 변수나 함수를 적은 줄보다 위에서 썼을 때 무슨 일이 생기는지에 대한 규칙이에요. 함수 선언은 위에서 불러도 되고, `var`는 `undefined`가 나오고, `let`·`const`는 오류가 나요.

## summary-junior

함수 선언은 값까지, `var`는 이름만(값은 `undefined`) 미리 준비된다. `let`·`const`·`class`는 블록 전체에 이름이 걸리지만 선언 줄 전까지는 TDZ라 접근하면 `ReferenceError`가 난다. `const` 화살표 함수도 같은 규칙이다.

## summary-senior

`let`·`const`가 블록 전체를 가리면서도 선언 전 접근을 오류로 만드는 설계는, `var`의 조용한 `undefined`가 숨기던 순서 버그를 실행 시점에 드러내려는 선택이다. 호이스팅을 "선언을 위로 옮긴다"로 외우기보다 선언 종류별로 무엇이 미리 준비되는지로 구분한다.

## body-beginner

코드는 위에서 아래로 실행되는데, 어떤 선언은 그 줄에 닿기 전부터 효과가 있어요. 이것을 호이스팅이라고 불러요. 선언 종류마다 결과가 달라서 하나씩 기억하면 돼요.

- 함수 선언(`function 이름() {}`)은 파일 위쪽에서 먼저 불러도 잘 동작해요.
- `var`로 만든 변수는 선언 전에 읽으면 오류 대신 `undefined`(아직 값 없음)가 나와요. 실수를 알아채기 어려워요.
- `let`·`const`로 만든 변수는 선언 전에 읽으면 바로 오류가 나요. 블록이 시작된 곳부터 선언 줄까지를 TDZ라고 부르는데, 이 구간에서는 변수가 있어도 꺼내 쓸 수 없어요.

## 용어
- 선언: `let score`처럼 이름을 새로 만드는 코드예요.
- 블록: `{ }`로 감싼 코드 묶음이에요. `if`나 `for` 뒤의 중괄호도 블록이에요.
- `undefined`: 값이 아직 정해지지 않았다는 뜻의 특별한 값이에요.
- `ReferenceError`: 쓸 수 없는 이름을 썼을 때 나는 오류예요.
- TDZ: Temporal Dead Zone의 줄임말로, 선언 줄에 닿기 전이라 변수를 쓸 수 없는 구간이에요.

## 이게 왜 중요해요?
`let`·`const`를 쓰면 순서를 잘못 적었을 때 바로 오류로 알려 줘서, 엉뚱한 `undefined`가 퍼지는 것을 막을 수 있어요.

## body-junior

## 핵심
- 선언 종류별로 미리 준비되는 것이 다르다. 함수 선언은 함수 값까지, `var`는 이름과 `undefined`, `let`·`const`·`class`는 이름만 걸리고 초기화는 선언 줄에서 된다.
- `var`는 함수 스코프다. `for (var i ...)`의 `i`는 반복문이 끝난 뒤에도 바깥에서 보인다. 이것은 호이스팅이 아니라 단순히 스코프가 넓은 것이다.
- `import`는 모듈 본문보다 먼저 처리된다. 그래서 `import` 문을 파일 아래쪽에 적어도 위쪽 코드에서 가져온 이름을 쓸 수 있다.

## 순서 (예제의 블록)
1. 블록 `{`에 들어가는 순간 안쪽 `const topic`이 블록 전체에 걸린다.
2. `console.log(topic)`은 바깥 `topic`이 아니라 아직 초기화되지 않은 안쪽 `topic`을 찾아 `ReferenceError`가 난다.
3. `const topic = 'TDZ'` 줄을 지나면 초기화되고, 그 뒤로는 읽을 수 있다.

## 주의
- 모듈 최상위에 `const handler = () => {}`를 두고 그보다 위에서 `handler()`를 부르면 TDZ 오류다. 함수 선언으로 바꾸거나 호출을 아래로 옮긴다.
- `typeof`로 감싸도 TDZ 구간의 `let`·`const`는 오류가 난다. 선언되지 않은 이름에 `typeof`를 쓰면 `'undefined'`가 나오는 것과 다르다.

## body-senior

## 용어를 나눠 보기
호이스팅은 서로 다른 네 가지 동작을 한 단어로 부른다. 선언 전에 값까지 쓸 수 있는 경우(함수 선언), 이름은 있지만 값이 `undefined`인 경우(`var`), 선언이 블록 전체 동작에 영향을 주는 경우(`let`·`const`·`class`), 선언의 부수 효과가 나머지 코드보다 먼저 일어나는 경우(`import`)다. 리뷰나 설명에서 "호이스팅 때문"이라고 말할 때 이 중 무엇인지 짚으면 대화가 정확해진다.

## 설계 판단
- `let`·`const`는 블록 전체를 가리면서도 이른 접근을 막는다. 일부에서는 이것을 호이스팅이 아니라고 보는데, 실무적으로는 선언 전 사용이 불가능하므로 호이스팅되지 않는다고 생각하는 편이 안전하다. 다만 블록 전체를 가린다는 효과는 남아 있어서 바깥 같은 이름이 보이지 않는다.
- 함수 선언의 값 호이스팅은 파일 아래쪽에 도우미 함수를 모아 두는 구성을 가능하게 한다. 반대로 `const` 화살표 함수 위주 코드는 정의 순서가 곧 사용 가능 순서가 되어 읽는 순서와 실행 순서가 맞는다. 팀에서 어느 쪽을 쓸지 정해 두면 TDZ 오류가 줄어든다.

## 위험
- `var`의 선언 전 읽기는 오류 없이 `undefined`로 통과해서, 값이 비어 있다는 사실이 한참 뒤 다른 곳에서 드러난다. 오래된 코드를 고칠 때 `let`·`const`로 바꾸면 이런 순서 문제가 실행 시점의 오류로 바뀌어 바로 보인다.
- `import`가 본문보다 먼저 처리되고 가져온 모듈의 부수 효과도 먼저 일어나므로, 모듈 최상위에 부수 효과가 많으면 실행 순서를 파일 위치만으로 읽기 어렵다. `import`는 파일 맨 위에 모아 둔다.

## diagram
flowchart TD
  A[블록 시작] --> B[let·const 이름이 블록 전체에 걸림]
  B --> C{선언 줄 지남?}
  C -- 아니오 --> D[접근하면 ReferenceError: TDZ]
  C -- 예 --> E[정상적으로 읽고 쓰기]
  F[var 선언] --> G[선언 전에는 undefined]
  H[함수 선언] --> I[선언 전에도 호출 가능]

## practice
- 새 코드는 기본 `const`, 다시 대입할 때만 `let`을 쓰고 `var`는 쓰지 않는다.
- 선언 전 사용 오류가 나면 변수가 어느 블록에 선언됐는지, 같은 이름이 안쪽에 또 선언되지 않았는지부터 확인한다.
- 화살표 함수 위주의 파일에서는 함수를 쓰는 코드보다 정의를 위쪽에 둔다.
- 오래된 코드의 `var`를 `let`으로 바꿀 때는 블록 밖에서 그 변수를 쓰는 곳이 없는지 먼저 찾는다.

## interview
- **Q. 호이스팅이란 무엇인가요?**
  - 선언이 적힌 줄보다 먼저 효과를 내는 현상을 부르는 말이다. 함수 선언은 선언 전에 부를 수 있고, `var`는 선언 전에 `undefined`가 된다.
- **Q. `let`과 `const`도 호이스팅되나요?**
  - 이름이 블록 전체에 걸린다는 점에서는 영향이 있지만, 선언 줄 전에는 TDZ라서 접근하면 `ReferenceError`가 난다. 실무에서는 선언 전에 쓸 수 없다고 보면 된다.
- **Q. 화살표 함수를 선언보다 위에서 부르면 어떻게 되나요?**
  - `const`에 담았다면 `const` 규칙을 따라 TDZ 오류가 난다. 함수 선언과 동작이 다르다.

## example

```js
// 1) 함수 선언: 선언보다 위에서 불러도 된다
console.log(formatScore(3, 5)); // 3/5
function formatScore(correct, total) {
  return `${correct}/${total}`;
}

// 2) var: 이름은 미리 있지만 값은 undefined
console.log(legacyCount); // undefined
var legacyCount = 10;
console.log(legacyCount); // 10

// 3) 블록 안의 const는 블록 시작부터 바깥 이름을 가린다 (TDZ)
const topic = '호이스팅';
{
  try {
    console.log(topic); // 바깥 topic이 아니라 아직 준비 안 된 안쪽 topic
  } catch (e) {
    console.log(e.name); // ReferenceError
  }
  const topic = 'TDZ';
  console.log(topic); // TDZ
}
console.log(topic); // 호이스팅

// 4) const에 담은 화살표 함수는 const 규칙을 따른다
try {
  greet('학습자');
} catch (e) {
  console.log(e.name); // ReferenceError
}
const greet = (who) => console.log(`안녕하세요, ${who}`);
greet('학습자'); // 안녕하세요, 학습자

// 5) var는 블록이 아니라 함수 단위라 반복문 밖에서도 보인다
for (var i = 0; i < 3; i++) {
  // 반복 내용 생략
}
console.log(i); // 3
```
