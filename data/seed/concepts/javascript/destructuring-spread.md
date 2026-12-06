---
name: 구조 분해 할당과 전개 구문
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/ko/docs/Web/JavaScript/Reference/Operators/Destructuring_assignment
---

## summary

구조 분해 할당은 객체나 배열을 패턴 모양대로 뜯어 여러 변수에 한 번에 담는 문법이고, 전개 구문은 반대로 값을 펼쳐 새 배열·객체 안에 넣는 문법이다. 응답에서 필요한 값만 꺼내거나 원본을 건드리지 않고 고친 복사본을 만들 때 쓴다.

## body

## 핵심
- 객체 패턴은 속성 이름을 기준으로 꺼낸다. `{ nickname: who }`처럼 쓰면 `nickname` 속성을 `who`라는 변수에 담는다.
- 배열 패턴은 위치를 기준으로 꺼낸다. 쉼표만 두고 비운 자리는 그 요소를 건너뛴다.
- 패턴 안에 패턴을 넣어 중첩된 값을 한 번에 꺼낼 수 있다.
- `= 기본값`은 꺼낸 값이 `undefined`일 때만 쓰인다. `null`이 오면 기본값 대신 `null`이 들어간다.
- 패턴 끝의 `...이름`은 남은 요소나 속성을 새 배열·객체로 모은다.
- 전개 구문 `...`은 배열 요소나 객체 속성을 펼쳐 넣는다. 객체에서 같은 키가 겹치면 뒤에 적은 값이 이긴다.

## 주의
- 전개 구문으로 만든 복사본은 한 단계만 새로 만든다. 안쪽 객체는 원본과 같은 객체를 함께 가리킨다.
- 매개변수에서 구조 분해할 때 `= {}`를 붙이지 않으면 인자 없이 부르는 순간 TypeError가 난다.

## summary-beginner

구조 분해 할당은 도시락 통에서 반찬을 칸 이름대로 한 번에 덜어 내는 문법이에요. `const { status } = response`처럼 쓰면 필요한 값만 꺼내 변수로 만들 수 있어요. 전개 구문 `...`은 반대로 통 안의 것을 펼쳐 새 통에 옮겨 담아요.

## summary-junior

`const { data: { cards }, status } = response`, `const [today, ...later] = cards`처럼 객체는 이름, 배열은 위치로 꺼낸다. 이름 바꾸기·기본값(`undefined`일 때만)·나머지 모으기·중첩을 함께 쓸 수 있고, 전개 구문 `{ ...settings, level }`은 얕은 복사본을 만든다.

## summary-senior

구조 분해는 함수가 쓰는 입력 모양을 서명에 드러내고, 전개 구문은 원본을 고치지 않는 갱신을 짧게 쓰게 한다. 다만 기본값이 `null`을 막지 못하고 복사가 한 단계뿐이라, 서버 응답 형태와 중첩 깊이를 함께 보고 써야 한다.

## body-beginner

도시락 통에 밥, 국, 반찬 칸이 있다고 해 볼게요. 하나씩 "이건 밥" 하고 꺼내는 대신, 칸 이름이 적힌 그릇을 대고 한 번에 쏟으면 각 그릇에 맞는 음식이 담겨요. 이게 구조 분해 할당이에요.

예제에서 `const { data: { member: { nickname: who }, cards }, status } = response`는 응답 통에서 별명, 카드 목록, 상태 코드를 한꺼번에 꺼내요. `nickname: who`는 "nickname 칸 음식을 who라는 그릇에 담아"라는 뜻이에요. 배열은 칸 이름 대신 순서로 꺼내서 `const [today, ...later] = cards`라고 쓰면 첫 카드는 `today`, 나머지는 `later`에 모여요.

전개 구문 `...`은 반대 방향이에요. `{ ...settings, level: 'junior' }`는 원래 설정을 새 통에 펼쳐 옮긴 다음 `level` 칸만 바꿔요. 원래 `settings`는 그대로라서, 바꾸기 전 값과 비교할 수도 있어요.

## 용어
- 객체: `{ 이름: 값 }` 모양으로 여러 값을 이름 붙여 묶은 것
- 배열: `[값, 값]` 모양으로 여러 값을 순서대로 묶은 것
- 변수: 값을 담아 두는 이름
- 패턴: 꺼낼 모양을 적은 왼쪽 부분 (`{ status }`, `[today, ...later]`)
- 기본값: 꺼낸 값이 없을 때(`undefined`) 대신 넣을 값
- 매개변수: 함수가 받는 입력에 붙인 이름

## 이게 왜 필요해요?
`response.data.member.nickname`처럼 긴 경로를 여러 번 쓰면 읽기도 고치기도 힘들어요. 처음에 한 번 꺼내 두면 아래 코드가 짧아지고, 어떤 값을 쓰는지 맨 위에서 바로 보여요.

## body-junior

## 핵심
- 객체 패턴의 키는 문자열이나 계산된 키 `{ [field]: value }`로도 쓸 수 있다. 식별자로 못 쓰는 키는 `{ 'daily-goal': dailyGoal }`처럼 따옴표로 적고 새 이름을 준다.
- 이름 바꾸기와 기본값은 함께 쓸 수 있다. `{ goal: target = 3 }`은 `goal`을 꺼내 `target`에 담고, `undefined`면 3을 쓴다.
- 기본값 식은 필요할 때만 평가된다. 값이 있으면 기본값 쪽 함수 호출은 일어나지 않는다.
- 매개변수 자리에서도 같은 패턴을 쓴다. 예제의 `buildReviewQuery({ page = 1, size = 10, level = 'all' } = {})`는 인자를 빼도, 일부만 줘도 동작한다.
- 객체 rest(`const { password, ...publicInfo } = account`)는 꺼낸 키를 뺀 나머지 자기 소유·열거 가능 속성만 새 객체로 모은다.

## 순서
1. 오른쪽 값을 먼저 평가한다.
2. 왼쪽 패턴의 자리마다 속성(이름) 또는 요소(위치)를 꺼낸다.
3. 꺼낸 값이 `undefined`이면 그 자리의 기본값 식을 평가해 쓴다.
4. 남은 것을 `...` 자리에 모은다. 남은 것을 알려면 앞 자리가 다 정해져야 하므로 `...`는 패턴 맨 끝에만 오고 뒤에 쉼표를 둘 수 없다.

## 주의
- 이미 선언한 변수에 객체 패턴으로 넣을 때는 `({ status } = response);`처럼 문장 전체를 괄호로 감싼다. 줄 첫머리의 `{`는 블록으로 해석되기 때문이다.
- `undefined`나 `null`을 구조 분해하면 TypeError가 난다. 응답이 비어 올 수 있으면 `= {}` 기본값이나 옵셔널 체이닝으로 먼저 막는다.

## body-senior

## 설계 판단
옵션 객체를 매개변수에서 구조 분해하면 받는 키, 이름, 기본값이 서명 한 곳에 모인다. 호출하는 쪽은 순서를 외울 필요가 없고 필요한 키만 넘긴다. 전개 구문과 객체 rest는 원본을 바꾸지 않고 새 값을 만드는 갱신을 짧게 적게 해, 이전 상태와 비교해야 하는 상태 관리 코드와 잘 맞는다.

## 대가
- 기본값은 `undefined`만 대신한다. 서버가 빈 값을 `null`로 보내는 API라면 기본값이 끼어들지 않으므로 응답 계약을 확인하고 `??`를 따로 쓸지 정한다.
- 전개 복사는 얕다. 중첩 객체를 바꾸면 원본도 바뀌므로, 깊게 고칠 때는 바뀌는 단계마다 다시 펼치거나 깊은 복사(`structuredClone`)를 검토한다.
- 패턴이 깊어지면 값의 출처가 한눈에 안 보인다. 두 단계를 넘으면 중간 변수로 나누는 편이 읽기 좋다.

## 다른 선택지
- 점 표기 그대로 쓰기: 값 하나를 한 번만 쓸 때는 `response.status`가 더 짧고 경로가 바로 보인다.
- `Object.assign({}, a, b)`: 전개 구문과 결과는 비슷하지만, 첫 인자 객체를 직접 바꾸는 방식이라 대상 객체를 실수로 넘기면 원본이 바뀐다.

## example

```js
// 오늘의 복습 화면이 받는 응답이라고 가정한 객체
const response = {
  data: {
    member: { id: 12, nickname: '해나' },
    cards: [
      { name: '클로저', level: 'junior' },
      { name: 'Promise', level: 'beginner' },
      { name: '이벤트 루프', level: 'senior' },
    ],
  },
  status: 200,
};

// 객체 패턴: 이름으로 꺼내고, 이름을 바꾸고, 중첩도 꺼낸다
const {
  data: { member: { nickname: who }, cards },
  status,
} = response;
console.log(who, status); // 해나 200

// 배열 패턴: 위치로 꺼내고, 건너뛰고, 나머지를 모은다
const [first, , third, fourth = { name: '없음' }] = cards;
console.log(first.name, third.name, fourth.name); // 클로저 이벤트 루프 없음
const [today, ...later] = cards;
console.log(today.name, later.length); // 클로저 2

// 기본값은 undefined일 때만 쓰인다
const { goal = 3 } = { goal: undefined };
const { limit = 3 } = { limit: null };
console.log(goal, limit); // 3 null

// 매개변수 구조 분해 + = {} 덕분에 인자 없이도 부를 수 있다
function buildReviewQuery({ page = 1, size = 10, level = 'all' } = {}) {
  return `/api/review-plans?page=${page}&size=${size}&level=${level}`;
}
console.log(buildReviewQuery()); // /api/review-plans?page=1&size=10&level=all
console.log(buildReviewQuery({ level: 'junior' })); // /api/review-plans?page=1&size=10&level=junior

// 전개 구문: 펼쳐서 새 객체·배열을 만든다 (원본은 그대로)
const settings = { level: 'beginner', dailyGoal: 5 };
const updated = { ...settings, level: 'junior' };
const withNew = [...cards, { name: 'JSON', level: 'beginner' }];
console.log(settings.level, updated.level, withNew.length); // beginner junior 4

// 객체 rest: 특정 속성을 뺀 새 객체
const account = { id: 12, email: 'haena@example.com', password: 'secret' };
const { password, ...publicInfo } = account;
console.log(publicInfo); // { id: 12, email: 'haena@example.com' }

// 두 변수 값 맞바꾸기
let left = '퀴즈';
let right = '복습';
[left, right] = [right, left];
console.log(left, right); // 복습 퀴즈
```
