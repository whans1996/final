---
name: 배열 메서드 (map·filter·reduce)
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Indexed_collections
prereq: this와 화살표 함수
---

## summary

배열 메서드는 반복문을 직접 쓰지 않고 요소마다 할 일을 함수로 넘겨 목록을 다루는 방법이다. `map`은 바꾼 값들로, `filter`는 조건을 통과한 요소로 새 배열을 만들고, `reduce`는 요소들을 값 하나로 합친다.

## body

## 핵심
- 세 메서드 모두 넘겨받은 함수(콜백)를 요소 순서대로 부른다. 콜백은 요소, 인덱스, 배열 자신을 인자로 받는다.
- `map`의 결과 배열은 원래 배열과 길이가 같다. `filter`의 결과는 같거나 짧다. 둘 다 원래 배열을 바꾸지 않는다.
- `reduce`는 앞 콜백이 돌려준 값을 다음 콜백의 첫 인자(누산기)로 넘긴다. 두 번째 인자로 시작값을 줄 수 있다.
- 시작값을 생략하면 첫 요소가 누산기가 되고 둘째 요소부터 콜백이 불린다. 이때 빈 배열이면 `TypeError`가 난다.
- `forEach`는 콜백을 부르기만 하고 결과로 `undefined`를 돌려준다. 결과 배열이 필요하면 `map`을 쓴다.

## 주의
- 같은 배열 메서드라도 `sort`·`reverse`·`splice`·`push`는 원래 배열을 직접 바꾼다. 원본을 지키려면 `toSorted`·`toReversed`·`toSpliced`처럼 사본을 돌려주는 메서드를 쓴다.
- 비어 있는 칸이 있는 배열(희소 배열)에서는 `map`·`filter`·`forEach`가 빈 칸에 콜백을 부르지 않는다. `map`의 결과에는 그 칸이 빈 채로 남는다.

## summary-beginner

배열 메서드는 줄 선 학생들에게 같은 지시를 한 번에 내리는 선생님 같아요. `map`은 "각자 이름표를 바꿔 달아", `filter`는 "통과한 사람만 남아", `reduce`는 "점수를 다 더해서 하나로 알려 줘"예요.

## summary-junior

`map(fn)`과 `filter(fn)`은 새 배열을 반환해 이어 쓸 수 있고, `reduce(fn, 시작값)`은 콜백이 마지막에 돌려준 누산기를 반환한다. 원본을 바꾸는 `sort`·`reverse`와 사본을 돌려주는 `toSorted`·`toReversed`를 구분해서 쓴다.

## summary-senior

반복 메서드는 "어떻게 도는가"를 숨기고 "요소마다 무엇을 하나"만 드러내 의도를 이름으로 읽히게 한다. 대신 한 객체 안에 원본을 바꾸는 메서드가 섞여 있고, `reduce`는 무엇이든 만들 수 있는 만큼 읽기 어려워지기 쉽다.

## body-beginner

퀴즈를 푼 기록이 배열에 들어 있다고 해 볼게요. 기록 하나하나에는 개념 이름과 맞았는지 여부가 있어요.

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
서버에서 받은 목록을 화면에 그리기 직전에 거의 늘 보여요. Vue 화면에서 `v-for`로 돌릴 목록을 `computed` 안에서 `filter`·`map`으로 만들어 두는 식이에요.

## body-junior

## 핵심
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
- `sort()`는 비교 함수가 없으면 요소를 문자열로 바꿔 비교한다. 숫자는 `(a, b) => a - b`처럼 비교 함수를 준다.

## body-senior

## 설계 의도
반복을 메서드 안에 넣으면 호출하는 쪽에는 변환·선별·집계라는 의도만 남는다. `map → filter → reduce` 사슬은 단계마다 결과가 새 배열이고 원본을 건드리지 않으므로, 중간값을 따로 떼어 테스트하기 쉽고 원본을 다른 곳에서 함께 쓰고 있어도 안전하다.

## 대가
- 사슬의 단계마다 중간 배열이 하나씩 생긴다. 요소가 아주 많고 단계가 길면 반복문 하나로 합치는 편이 메모리를 덜 쓴다.
- `reduce`는 누산기에 무엇이든 담을 수 있어서, 분기와 변경이 섞이면 한눈에 읽히지 않는다. 합계·최댓값처럼 "하나로 모으기"가 분명할 때 쓰기를 권한다.

## 다른 선택지
- 묶기: `reduce`로 객체를 쌓는 대신 `Object.groupBy(배열, 키함수)`를 쓸 수 있다. 키가 문자열이 아니어도 되면 `Map.groupBy`가 `Map`으로 묶는다.
- 원본 보존: `[...arr].sort()`처럼 복사한 뒤 정렬하던 코드는 `toSorted()`로 바꿀 수 있다.
- 중간에 멈춰야 하는 순회: `forEach`는 `break`가 없으므로 `for...of`나 `some`·`find`를 쓴다.

## 위험
`sort`의 비교 함수는 어떤 순서로 몇 번 불릴지 정해져 있지 않다. 비교 함수 안에서 카운터를 올리거나 외부 상태를 바꾸면 실행 환경마다 결과가 달라질 수 있으니 순수한 비교만 넣는다.

## example

```js
const attempts = [
  { concept: "클로저", correct: false, score: 0 },
  { concept: "이벤트 루프", correct: true, score: 10 },
  { concept: "클로저", correct: true, score: 10 },
  { concept: "JSON", correct: false, score: 0 },
];

// filter + map: 틀린 문제의 개념 이름만
const wrongConcepts = attempts.filter((a) => !a.correct).map((a) => a.concept);
console.log(wrongConcepts); // [ '클로저', 'JSON' ]

// reduce: 맞은 개수 (시작값 0)
const correctCount = attempts.reduce((acc, a) => acc + (a.correct ? 1 : 0), 0);
console.log(correctCount); // 2

// reduce: 개념별 점수 합계 (시작값 {})
const scoreByConcept = attempts.reduce((acc, a) => {
  acc[a.concept] = (acc[a.concept] ?? 0) + a.score;
  return acc; // 빠뜨리면 다음 acc가 undefined
}, {});
console.log(scoreByConcept); // { '클로저': 10, '이벤트 루프': 10, JSON: 0 }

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
}
```
