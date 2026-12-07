---
name: 옵셔널 체이닝과 널 병합 (?.·??)
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/ko/docs/Web/JavaScript/Reference/Operators/Optional_chaining
prereq: 동등 비교 (==·===)와 truthy·falsy
---

## summary

`?.`는 왼쪽 값이 `null`이나 `undefined`일 때 속성 읽기·호출을 멈추고 `undefined`를 돌려주는 연산자이고, `??`는 왼쪽이 `null`·`undefined`일 때만 오른쪽 값을 쓰는 연산자다. 응답이 덜 왔거나 일부가 빠진 데이터를 화면에 안전하게 보여 줄 때 함께 쓴다.

## body

## 핵심
- `?.`에는 세 모양이 있다. 속성 `analysis?.project`, 대괄호 `concepts?.[0]`, 호출 `onGraded?.(isRight)`.
- 왼쪽이 `null`·`undefined`이면 그 뒤에 이어진 접근·호출 전체를 건너뛰고 결과는 `undefined`다. 대괄호 안 식이나 인자도 평가하지 않는다.
- 왼쪽에 값이 있으면 보통의 `.`과 똑같이 동작한다.
- `??`는 `0`, 빈 문자열, `false`를 그대로 둔다. 이런 값까지 바꾸는 `||`와 다른 점이다.

## 주의
- `?.`는 읽기 전용이다. `analysis?.title = '새 제목'`처럼 할당 왼쪽에 두면 문법 오류다.
- `plugin.init?.()`는 `init`이 `null`·`undefined`일 때만 멈춘다. 함수가 아닌 다른 값이 들어 있으면 TypeError가 난다.
- `??`를 `||`·`&&`와 괄호 없이 한 식에 섞으면 문법 오류다. 어느 쪽을 먼저 할지 괄호로 적는다.

## summary-beginner

`?.`는 "있으면 열어 보고, 없으면 멈춰요"라는 조심스러운 점이에요. 값이 없으면 오류 대신 `undefined`를 줘요. `??`는 그렇게 비어 버린 자리에 넣을 대신할 값을 정해 줘요.

## summary-junior

`a?.b`, `a?.[i]`, `a?.()`는 `a`가 `null`·`undefined`면 나머지를 평가하지 않고 `undefined`가 된다. `x ?? y`는 `x`가 `null`·`undefined`일 때만 `y`를 쓰므로, 퀴즈 점수 `0`처럼 의미 있는 거짓 값을 지킨다.

## summary-senior

`?.`와 `??`는 "없을 수 있음"을 식 안에 적게 해 방어 분기를 줄인다. 대신 반드시 있어야 할 값에 붙이면 오류가 나야 할 자리를 `undefined`로 덮어, 원인과 증상이 멀리 떨어진 버그가 된다.

## body-beginner

어두운 복도에서 문을 하나씩 열며 지나간다고 생각해 보세요. 보통의 점(`.`)은 문이 없어도 손잡이를 잡으려다 넘어져요. 프로그램에서는 이게 TypeError라는 오류로 멈추는 거예요. `?.`는 손전등을 비춰 문이 있을 때만 열고, 없으면 거기서 멈춰 "없음(`undefined`)"을 들고 돌아와요.

예제의 `analysis?.project?.owner?.nickname`은 분석 결과, 프로젝트, 주인 정보를 차례로 비춰 봐요. 분석 결과가 아직 안 왔으면(`null`) 첫 칸에서 멈추고, 주인 정보만 빠져 있으면 그 칸에서 멈춰요.

`??`는 빈손으로 돌아왔을 때 대신 내밀 값을 정해 두는 거예요. 뒤에 `?? '알 수 없음'`을 붙이면 화면에 빈칸 대신 '알 수 없음'이 보여요. 비슷해 보이는 `||`는 숫자 0도 "없음"으로 봐서, 퀴즈를 0개 맞힌 기록을 '기록 없음'으로 바꿔 버려요. 0을 살려야 할 때는 `??`를 쓰기를 권해요.

## 용어
- `null`·`undefined`: "값이 없음"을 뜻하는 두 값이에요
- 속성: 객체 안에 이름을 붙여 넣어 둔 값 (`project.name`의 `name`)
- TypeError: 없는 것의 속성을 읽거나 함수가 아닌 것을 부를 때 나는 오류
- 콜백: 다른 함수에 넘겨 두고 나중에 불러 달라고 맡기는 함수
- 연산자: `+`, `.`, `??`처럼 값을 가지고 계산하거나 꺼내는 기호

## 이게 왜 필요해요?
화면은 서버 응답보다 먼저 그려지는 경우가 있어요. 그 잠깐 동안 데이터가 비어 있어도 화면 전체가 멈추지 않게 하려면, 비어 있을 수 있는 자리마다 이렇게 조심스럽게 꺼내야 해요.

## body-junior

## 핵심
- `a?.b`는 의미상 "`a`가 `null`이나 `undefined`면 `undefined`, 아니면 `a.b`"와 같다. 왼쪽 식은 한 번만 평가된다.
- 건너뛰기는 이어진 체인 끝까지 적용된다. `analysis?.project.owner`에서 `analysis`가 `null`이면 뒤의 `.owner`도 읽지 않는다. 반대로 `analysis`는 있는데 `project`가 비면 `.owner`에서 TypeError가 나므로 비어 있을 수 있는 칸마다 `?.`를 붙인다.
- 선택 콜백은 `if (onGraded) onGraded(isRight)` 대신 `onGraded?.(isRight)`로 쓸 수 있다. 예제의 `submitAnswer`는 콜백 없이 불러도 오류가 없다.
- `?.`가 지켜 주는 것은 값이 비어 있는 경우뿐이다. `let`·`const` 등으로 선언조차 하지 않은 이름에 `notDeclared?.x`를 쓰면 이름을 찾는 단계에서 ReferenceError가 난다.

## 순서
`analysis?.concepts?.[0]?.name ?? '추출된 개념 없음'`은 이렇게 계산된다.
1. `analysis`를 평가한다. 비어 있으면 체인 전체가 `undefined`가 되고 4번으로 간다.
2. `concepts`를 읽고, 비어 있으면 대괄호 안 식을 평가하지 않고 `undefined`로 4번에 간다.
3. `[0]`, `.name`을 차례로 같은 방식으로 읽는다. 빈 배열이면 `[0]`이 `undefined`라 `.name`에서 멈춘다.
4. `??`가 결과를 받아 `null`·`undefined`면 오른쪽 기본값을 쓴다.

왼쪽 검사 직후에 멈추므로 예제의 `noQuiz?.goTo(nextQuizId())`는 인자인 `nextQuizId()`를 아예 부르지 않는다.

## 주의
- `count || 10`은 `0`도 10으로 바꾼다. 개수·점수처럼 0이 의미 있는 값이면 `count ?? 10`을 쓰기를 권한다.
- `(a || b) ?? c`처럼 괄호를 넣어야 `??`를 `||`와 섞을 수 있다.

## body-senior

## 설계 판단
`?.`는 확인과 접근을 한 연산자로 묶고, 왼쪽이 비면 체인 나머지를 통째로 건너뛰게 정의되었다. 덕분에 `a && a.b && a.b.c` 같은 반복 확인이 사라지고 왼쪽 식이 한 번만 평가된다. `??`는 `||`가 `0`·빈 문자열을 기본값으로 덮던 문제를 따로 풀기 위해 `null`·`undefined`에만 반응하게 나뉘었고, 둘을 괄호 없이 섞지 못하게 해 우선순위 혼동을 막았다.

## 대가
"없어도 되는 값"과 "없으면 버그인 값"의 구분이 코드에서 사라지기 쉽다. 로그인한 회원 id처럼 반드시 있어야 하는 값에 `?.`를 붙이면 빠진 값이 `undefined`로 계속 흘러가, 엉뚱한 API 경로나 빈 화면으로 한참 뒤에 드러난다.

## 다른 선택지
- 이른 반환·예외(`if (!analysis) throw ...`): 값이 없을 때 할 일이 정해져 있거나 없으면 안 되는 값이면 분기가 의도를 드러낸다.
- 데이터 경계에서 한 번 정규화: 응답을 받는 함수에서 빈 칸을 기본값으로 채워 두면 화면 코드 곳곳에 `?.`를 흩뿌리지 않아도 된다.

## example

```js
// /api/analyses/:id 응답이 오는 단계별 모습을 흉내 낸 값
const loading = null;
const partial = { project: { name: 'vibe-todo' }, concepts: [] };
const done = {
  project: { name: 'vibe-todo', owner: { nickname: '해나' } },
  concepts: [{ name: '클로저', quiz: { total: 4, correct: 0 } }],
};

function headline(analysis) {
  const owner = analysis?.project?.owner?.nickname ?? '알 수 없음';
  const top = analysis?.concepts?.[0]?.name ?? '추출된 개념 없음';
  return `${owner} · ${top}`;
}
console.log(headline(loading)); // 알 수 없음 · 추출된 개념 없음
console.log(headline(partial)); // 알 수 없음 · 추출된 개념 없음
console.log(headline(done)); // 해나 · 클로저

// 0은 빈 값이 아니다: || 와 ?? 차이
const correct = done.concepts[0].quiz.correct;
console.log(correct || '기록 없음'); // 기록 없음 : 0을 잃는다
console.log(correct ?? '기록 없음'); // 0

// 선택 콜백: 넘겨받았을 때만 부른다
function submitAnswer(answer, { onGraded } = {}) {
  const isRight = answer?.trim() === '렉시컬 스코프';
  onGraded?.(isRight);
  return isRight;
}
submitAnswer(' 렉시컬 스코프', { onGraded: (ok) => console.log('채점:', ok) }); // 채점: true
console.log(submitAnswer(undefined)); // false : 콜백이 없어도 오류가 없다

// 왼쪽이 비면 뒤에 이어진 호출의 인자도 계산하지 않는다
let issued = 0;
const nextQuizId = () => ++issued;
const noQuiz = undefined;
noQuiz?.goTo(nextQuizId());
console.log(issued); // 0

// 값은 있는데 함수가 아니면 ?.()도 막아 주지 않는다
const plugin = { init: '준비됨' };
try {
  plugin.init?.();
} catch (e) {
  console.log(e.constructor.name); // TypeError
}

// ??와 ||를 섞을 때는 괄호가 필요하다
const label = (partial.title || null) ?? '제목 없음';
console.log(label); // 제목 없음
```
