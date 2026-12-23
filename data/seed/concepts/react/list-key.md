---
name: React 리스트 렌더링과 key
category: react
difficulty: BEGINNER
reference: https://react.dev/learn/rendering-lists
prereq: 컴포넌트와 JSX, 배열 메서드 (map·filter·reduce)
---

## summary

React에서 배열을 `map()`으로 요소 목록으로 바꿀 때 각 요소에 붙이는 `key`는 "이 항목이 지난번 화면의 어느 항목인가"를 알려 주는 신분증이다. 같은 목록 안에서 겹치지 않고, 다시 그려도 바뀌지 않는 값이어야 한다.

## body

## 핵심
- React는 화면을 다시 그릴 때 이전 목록과 새 목록을 key로 짝짓는다. key가 같으면 같은 항목으로 보고, 그 항목의 상태(입력 중인 답, 펼침 여부)와 DOM을 그대로 이어 쓴다.
- 구별은 한 목록 안에서만 되면 된다. 퀴즈 목록과 개념 목록이 둘 다 7을 key로 써도 부딪히지 않는다. 대신 한 항목의 key는 몇 번을 다시 그려도 같은 값이어야 짝짓기가 성립한다.
- 그런 값은 대개 데이터에 이미 있다. 서버에서 받은 개념 카드·퀴즈 문항은 DB id가 그 역할을 한다. 저장 전 메모처럼 화면에서 새로 생기는 항목은 id가 없으므로, 그 항목을 배열에 넣는 시점에 `crypto.randomUUID()` 같은 값을 한 번 붙여 함께 보관한다.
- 일부만 보여 줄 때는 `filter()`로 거른 배열을 `map()`한다. 걸러도 key는 원래 id라서 짝이 흐트러지지 않는다.

## 주의
- 배열 위치(index)를 key로 쓰면 맨 앞에 항목 하나가 끼는 순간 모든 key가 한 칸씩 밀려, 상태가 엉뚱한 항목에 붙는다. key를 빼먹어도 React는 위치를 쓰므로 결과가 같다.
- `key={Math.random()}`처럼 그리는 도중에 key를 만들면 매번 새 key라 모든 항목을 버리고 새로 만든다. 느려지고 입력하던 값도 사라진다.
- `quiz => { <li>...</li> }`처럼 화살표 뒤에 중괄호를 쓰면 함수 본문이 되어 아무것도 돌려주지 않는다. 소괄호로 감싸거나 `return`을 적는다.

## summary-beginner

목록을 화면에 그릴 때 항목마다 붙이는 이름표가 key예요. 이름표가 있어야 항목이 새로 들어오거나 순서가 바뀌어도 React가 누가 누구인지 헷갈리지 않아요.

## summary-junior

배열을 `filter()`로 거르고 `map()`으로 요소를 만든 뒤, `map()` 바로 안의 요소에 DB id처럼 데이터에서 온 key를 준다. key는 React만 읽는 값이라 자식 컴포넌트가 id를 쓰려면 다른 prop으로 따로 넘긴다.

## summary-senior

key는 렌더링 사이에 항목의 정체성을 정하는 값이다. 위치 대신 데이터의 id로 짝을 지으면 삽입·삭제·재정렬을 "이동"으로 처리할 수 있고, key를 일부러 바꿔 컴포넌트 상태를 초기화하는 데도 쓸 수 있다.

## body-beginner

반 단체 사진에 이름을 붙인다고 해 볼게요. "왼쪽에서 세 번째"라고 적어 두면, 다음 날 한 명이 결석하고 다시 찍었을 때 그 자리에 선 다른 친구가 엉뚱한 이름으로 불려요. 사람마다 이름표를 달아 두면 줄이 바뀌어도 누가 누구인지 정확히 알 수 있어요. React 목록의 key가 이 이름표예요.

왜이코드에서 퀴즈 문항 목록을 보여 준다면, 문항 배열을 `map()`으로 하나씩 돌면서 `<li>`를 만들고 각 `<li>`에 문항 번호(id)를 key로 붙여요. key를 빠뜨리면 브라우저 콘솔에 아래처럼 시작하는 경고가 떠요.

```text
Each child in a list should have a unique "key" prop.
```

Vue에서 `v-for`에 `:key`를 붙이는 것도 같은 이유예요.

## 용어
- **key**: 같은 목록 안에서 항목 하나하나를 구별하는 문자열이나 숫자예요.
- `map()`: 배열의 항목을 하나씩 다른 값으로 바꿔 새 배열을 만드는 함수예요.
- `filter()`: 조건에 맞는 항목만 남긴 새 배열을 만드는 함수예요.
- **id**: DB가 행마다 붙여 주는, 겹치지 않는 번호예요.

코드에서 `key={index}`나 `key={i}`를 보면, 그 목록에 항목이 추가되거나 순서가 바뀌는 일이 있는지 먼저 확인해 보세요.

## body-junior

## 순서
오답 노트에 문항 B·C가 있고, C 입력칸에 답을 쓰다가 새 문항 A가 맨 위에 추가되는 상황을 보자.
1. key가 index면: 전에는 B=0, C=1이었는데 이제 A=0, B=1, C=2다. React는 key 1번 컴포넌트를 그대로 두므로, C에 쓰던 답이 B 자리에 남는다.
2. key가 id면: B·C의 key가 그대로라 React는 둘을 한 칸씩 옮기고 A만 새로 만든다. 입력한 답이 C에 그대로 남는다.

## 핵심
- key는 `map()` 바로 안에서 돌려주는 요소에 둔다. 항목을 컴포넌트로 뽑았다면 `<QuizItem key={q.id} quiz={q} />`처럼 부르는 쪽에 두고, `QuizItem` 안의 최상위 `<li>`에 두지 않는다.
- key는 props로 전달되지 않는다. 자식이 id가 필요하면 `quizId={q.id}`처럼 이름을 따로 붙여 넘긴다.
- 항목 하나가 `<dt>`와 `<dd>`처럼 요소 여러 개를 그리면 `<Fragment key={term.id}>`로 묶는다. 짧은 `<>` 문법에는 key를 줄 수 없다.
- 한 화면에서 여러 분석의 개념을 합쳐 보여 주면 같은 개념 id가 두 번 나올 수 있다. 이때는 `analysisId + '-' + conceptId`처럼 겹치지 않는 조합을 key로 쓴다.

## 주의
- index key가 괜찮은 경우는 중간 삽입·삭제·재정렬이 일어나지 않는 목록이다. 예: 입문·주니어·시니어 수준 탭 3개.
- 형제끼리 key가 겹치면 콘솔 경고가 뜨고, 다시 그릴 때 항목이 두 번 나오거나 빠질 수 있다.

## body-senior

## 설계 관점
위치로만 비교하는 방식은 단순하지만, 맨 앞 삽입을 "모든 항목의 내용이 바뀜"으로 오해한다. key를 주면 React는 같은 key끼리 짝을 지어 삽입·삭제·재정렬을 노드 이동으로 처리하고, 각 항목의 상태도 함께 옮긴다. 정체성을 데이터가 갖게 하는 설계다.

## 다른 선택지
- **key로 상태 초기화**: 목록이 아니어도 `<QuizForm key={quizId} />`처럼 key를 바꾸면 React는 이전 컴포넌트를 버리고 새로 만든다. 문항이 바뀔 때 입력 상태를 비우고 싶을 때 쓴다.
- **임시 id와 서버 id**: 저장 전 항목에 임시 id를 주고 저장 후 서버 id로 바꾸면 key가 바뀌어 그 항목이 다시 만들어진다. 입력 포커스를 지켜야 하면 클라이언트 id를 계속 key로 쓰고 서버 id는 다른 필드에 둔다.

## 대가
- index key의 버그는 오류 없이 조용히 나타난다. 상태를 가진 항목(입력칸·펼침·애니메이션)이 있는 목록에서만 드러나서 테스트에서 놓치기 쉽다.
- 그릴 때마다 만드는 무작위 key는 반대 방향의 실패다. 정확성은 지키지만 모든 항목이 매번 새로 만들어져 성능과 입력 상태를 잃는다.

## example

```jsx
import { Fragment, useState } from 'react';

const quizzes = [
  { id: 101, concept: 'JWT', question: 'Access 토큰을 어디에 두나요?' },
  { id: 102, concept: 'BCrypt', question: '같은 비밀번호의 해시가 왜 매번 다른가요?' },
  { id: 103, concept: 'JWT', question: 'Refresh 토큰은 어떤 쿠키에 담나요?' },
];

// key는 부르는 쪽에서 준다. 컴포넌트가 id를 쓰려면 따로 받는다
function QuizItem({ quizId, question }) {
  const [answer, setAnswer] = useState('');
  return (
    <li data-quiz-id={quizId}>
      <p>{question}</p>
      <input value={answer} onChange={(e) => setAnswer(e.target.value)} />
    </li>
  );
}

export default function WrongAnswerNote({ concept }) {
  const visible = quizzes.filter((q) => q.concept === concept);

  return (
    <>
      <ul>
        {visible.map((q) => (
          <QuizItem key={q.id} quizId={q.id} question={q.question} />
        ))}
      </ul>
      <dl>
        {quizzes.map((q) => (
          <Fragment key={q.id}>
            <dt>{q.concept}</dt>
            <dd>{q.question}</dd>
          </Fragment>
        ))}
      </dl>
    </>
  );
}
```
