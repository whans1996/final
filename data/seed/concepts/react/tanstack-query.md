---
name: 서버 상태 관리 (TanStack Query 캐시·무효화)
category: react
difficulty: JUNIOR
reference: https://github.com/TanStack/query/blob/main/docs/framework/react/overview.md
prereq: useEffect와 정리 함수, async/await와 Promise
---

## summary

서버 상태는 서버에 있고 다른 사람이 언제든 바꿀 수 있어서, 내 화면의 사본이 오래될 수 있는 데이터다. TanStack Query는 이런 데이터를 쿼리 키별로 캐시하고, 오래된 데이터를 알맞은 때 다시 가져오며, 데이터를 바꾼 뒤에는 관련 쿼리를 무효화해 새로 받게 해 준다.

## body

## 핵심
- 서버 상태와 클라이언트 상태는 다르다. 서버 상태는 비동기로 읽고 써야 하고, 내가 모르는 사이 다른 곳에서 바뀌어 내 사본이 낡을 수 있다.
- 서버 상태를 다루려면 캐싱, 같은 데이터 중복 요청 합치기, 낡은 데이터 다시 가져오기, 쓰지 않는 데이터 메모리 정리 같은 일을 해야 한다. TanStack Query가 이 일을 맡는다.
- 기본 구성: 앱에 `QueryClient`를 하나 만들어 `QueryClientProvider`로 감싸고, 컴포넌트에서 `useQuery({ queryKey, queryFn })`로 읽는다.
- 쿼리 키는 최상위가 배열이고, 쿼리 함수가 쓰는 변수를 모두 넣는다. 변수가 바뀌면 다른 캐시 항목이 되어 다시 가져온다.
- 데이터를 바꾸는 요청은 `useMutation`으로 보내고, 성공하면 `queryClient.invalidateQueries({ queryKey })`로 관련 쿼리를 낡은 것으로 표시해 다시 받게 한다.

## 주의
- 기본값에서 캐시된 데이터는 바로 낡은 것으로 취급된다. 그래서 같은 쿼리를 쓰는 컴포넌트가 새로 붙거나, 창에 다시 포커스가 오거나, 네트워크가 다시 연결되면 뒤에서 다시 가져온다. 자주 안 바뀌는 데이터는 `staleTime`을 늘린다.
- 실패한 쿼리는 화면에 오류를 보여 주기 전에 기본으로 3번 다시 시도한다. 실패를 바로 보여야 하는 곳은 `retry`를 조정한다.
- 쿼리 함수가 쓰는 값을 키에 빼먹으면 값이 바뀌어도 이전 캐시를 보여 준다.

## summary-beginner

서버에서 받은 데이터는 다른 사람이 언제든 바꿀 수 있어서, 내 화면에 있는 건 사진처럼 옛날 모습일 수 있어요. TanStack Query는 받은 데이터를 이름표(키)를 붙여 보관하고, 필요할 때 알아서 새로 받아 오는 도우미예요.

## summary-junior

`useQuery({ queryKey: ['cards', level], queryFn })`가 키별로 캐시하고 `isPending`·`error`·`data`를 돌려준다. 변경은 `useMutation`으로 보내고 `onSuccess`에서 `invalidateQueries({ queryKey: ['cards'] })`로 접두사가 맞는 쿼리를 낡음으로 표시해 다시 받는다.

## summary-senior

서버 상태를 전역 상태 저장소에 복사해 두면 동기화 책임을 직접 지게 된다. TanStack Query는 키를 캐시 주소로 삼아 신선도(`staleTime`)·수거(`gcTime`)·재시도·무효화를 선언적으로 맡기는 대신, 키 설계와 무효화 범위가 곧 정합성 설계가 된다.

## body-beginner

친구에게 받은 시간표 사진을 떠올려 보세요. 사진을 찍은 뒤 선생님이 시간표를 바꾸면 내 사진은 틀린 정보가 돼요. 서버에서 받은 데이터도 같아요. 내 화면에 있는 건 받아 온 순간의 사진이고, 서버의 진짜 데이터는 다른 사람이 바꿀 수 있어요. 이런 데이터를 서버 상태라고 불러요.

TanStack Query는 받은 데이터에 `['cards']` 같은 이름표(쿼리 키)를 붙여 보관해요. 같은 이름표를 쓰는 화면이 여러 개여도 요청은 한 번만 보내고 결과를 나눠 써요. 그리고 창을 다시 보거나 인터넷이 다시 연결되면 사진이 낡았을 수 있으니 뒤에서 새로 받아 와요. 내가 카드를 추가했다면 "카드 목록 사진은 이제 낡았어"라고 알려서(무효화) 바로 새로 받게 해요.

## 용어
- 서버 상태: 서버에 저장되어 있고 요청해야 받을 수 있는 데이터예요.
- 캐시: 받은 데이터를 다시 쓰려고 잠시 보관해 두는 곳이에요.
- 쿼리 키: 캐시에 보관할 때 붙이는 이름표예요. 배열로 써요.
- 무효화: 보관한 데이터가 낡았다고 표시해서 다시 받게 하는 거예요.

## 언제 보게 되나
React 프로젝트에서 `useEffect` 안에 직접 요청을 보내는 대신 `useQuery`를 쓰는 코드를 보면, 서버 데이터를 TanStack Query로 관리하는 프로젝트예요.

## body-junior

## 핵심
- `status`는 데이터가 있는지(`pending`·`error`·`success`), `fetchStatus`는 쿼리 함수가 지금 도는지(`fetching`·`paused`·`idle`)를 나타낸다. `isPending`은 아직 데이터가 없다는 뜻이고, `isFetching`은 뒤에서 다시 가져오는 중에도 참이다.
- 낡은 쿼리는 새 인스턴스가 마운트될 때, 창에 다시 포커스가 올 때, 네트워크가 다시 연결될 때 뒤에서 다시 가져온다. `refetchOnMount`·`refetchOnWindowFocus`·`refetchOnReconnect`로 바꿀 수 있다.
- 화면에서 쓰는 곳이 없어진 쿼리는 비활성이 되어 캐시에 남았다가 기본 5분 뒤 수거된다(`gcTime`).
- 다시 가져온 데이터가 이전과 같으면 같은 참조를 유지한다(구조적 공유, JSON 호환 값만).

## 순서 (예제의 카드 추가)
1. `CardList`가 `['cards', level]` 키로 목록을 읽는다. 처음에는 `isPending`이다.
2. `addCard.mutate(...)`가 POST 요청을 보낸다.
3. 성공하면 `onSuccess`가 `invalidateQueries({ queryKey: ['cards'] })`를 부른다. 접두사가 같은 `['cards', 'BEGINNER']`, `['cards', 'JUNIOR']`가 모두 낡음으로 표시된다.
4. 지금 화면에 쓰이는 쿼리는 뒤에서 바로 다시 가져온다. `onSuccess`가 Promise를 돌려주면 다시 가져오기가 끝날 때까지 변경 요청은 진행 중으로 남는다.

## 주의
- 키 비교에서 객체 속성 순서는 상관없지만 배열 요소 순서는 다른 키로 본다. `['cards', level, page]`처럼 순서를 정해 두고 지킨다.
- `exact: true`를 주면 정확히 같은 키만 무효화한다. 범위가 넓으면 필요 없는 요청이 늘고, 좁으면 낡은 화면이 남는다.

## body-senior

## 왜 따로 다루는가
일반 상태 관리 도구는 클라이언트 상태에 맞춰져 있다. 서버 데이터를 그곳에 복사하면 언제 낡았는지 판단, 중복 요청 합치기, 백그라운드 갱신, 메모리 정리를 모두 직접 짜야 한다. TanStack Query는 이 일을 캐시 정책으로 바꿔, 컴포넌트는 "이 키의 데이터가 필요하다"만 선언하게 한다.

## 설계에서 정할 것
- 신선도: 기본값은 받자마자 낡은 것으로 보는 쪽이라 정확성에 유리하지만 요청이 많다. 데이터 성격에 따라 `staleTime`을 늘리고, `Infinity`면 수동 무효화 전까지 다시 가져오지 않는다.
- 키 설계: 키는 캐시 주소이자 무효화 단위다. 리소스 이름을 맨 앞에 두고 필터·페이지를 뒤에 붙이면 접두사 무효화로 범위를 조절하기 쉽다.
- 무효화 범위: 변경이 어느 쿼리에 영향을 주는지 명시적으로 정해야 한다. `predicate`로 조건을 걸 수 있지만, 규칙이 코드 곳곳에 흩어지면 정합성을 추적하기 어렵다.
- 재시도: 기본 3번 지수 백오프 재시도는 일시 장애에 강하지만, 권한 오류처럼 다시 해도 같은 실패는 오류 표시만 늦춘다.

## 위험
- 키에 빠진 변수는 다른 조건의 결과를 같은 캐시로 섞는다. 컴파일 오류 없이 엉뚱한 데이터가 보이는 종류의 버그다.
- 같은 서버 데이터를 TanStack Query 캐시와 별도 전역 저장소에 이중으로 두면 둘 중 어느 쪽이 최신인지 맞추는 문제가 되돌아온다.

## diagram
sequenceDiagram
  participant C as 컴포넌트
  participant Q as 쿼리 캐시
  participant S as 서버
  C->>Q: useQuery cards 키로 요청
  Q->>S: 캐시 없음, 가져오기
  S-->>Q: 카드 목록
  Q-->>C: data 전달
  C->>S: useMutation 카드 추가
  S-->>C: 성공
  C->>Q: invalidateQueries cards
  Q->>S: 낡음 표시 후 다시 가져오기

## practice
- 쿼리 키는 리소스 이름을 맨 앞에 두는 규칙을 정하고, 키를 만드는 함수를 한곳에 모아 오타를 막는다.
- 변경 요청이 성공하면 영향받는 목록·상세 쿼리를 함께 무효화한다.
- 거의 바뀌지 않는 설정·코드표 데이터는 `staleTime`을 길게 줘서 창 포커스마다 요청이 가지 않게 한다.
- 첫 로딩은 `isPending`, 뒤에서 다시 가져오는 중은 `isFetching`으로 구분해 화면 전체를 다시 로딩 상태로 바꾸지 않는다.

## interview
- **Q. 서버 상태와 클라이언트 상태는 어떻게 다른가요?**
  - 서버 상태는 서버에 있어 비동기로 읽고 써야 하고, 다른 곳에서 바뀔 수 있어 내 사본이 낡을 수 있다. 클라이언트 상태는 화면 안에서만 쓰는 값이라 이런 동기화 문제가 없다.
- **Q. 쿼리 키는 왜 중요한가요?**
  - 캐시를 찾는 주소이자 무효화 단위다. 쿼리 함수가 쓰는 변수를 키에 넣어야 조건마다 다른 캐시를 쓰고 값이 바뀌면 다시 가져온다.
- **Q. 데이터를 추가한 뒤 목록을 어떻게 최신으로 만드나요?**
  - `useMutation`의 `onSuccess`에서 `invalidateQueries`로 목록 쿼리를 낡음으로 표시한다. 화면에 쓰이는 쿼리는 바로 다시 가져온다.

## example

```jsx
import { QueryClient, QueryClientProvider, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';

const queryClient = new QueryClient();

async function fetchCards(level) {
  const res = await fetch(`/api/cards?level=${level}`);
  if (!res.ok) throw new Error(`카드 목록 요청 실패: ${res.status}`);
  return res.json();
}

function CardList({ level }) {
  const client = useQueryClient();
  // 쿼리 함수가 쓰는 level을 키에 넣는다
  const { isPending, isFetching, error, data } = useQuery({
    queryKey: ['cards', level],
    queryFn: () => fetchCards(level),
    staleTime: 60 * 1000, // 1분 동안은 신선한 것으로 본다
  });

  const addCard = useMutation({
    mutationFn: (title) =>
      fetch('/api/cards', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ title, level }),
      }),
    // Promise를 돌려주면 다시 가져오기가 끝날 때까지 변경이 진행 중으로 남는다
    onSuccess: () => client.invalidateQueries({ queryKey: ['cards'] }),
  });

  if (isPending) return <p>카드를 불러오는 중이에요</p>;
  if (error) return <p>불러오지 못했어요: {error.message}</p>;

  return (
    <section>
      {isFetching && <small>최신 목록 확인 중</small>}
      <ul>
        {data.map((card) => (
          <li key={card.id}>{card.title}</li>
        ))}
      </ul>
      <button disabled={addCard.isPending} onClick={() => addCard.mutate('새 카드')}>
        카드 추가
      </button>
    </section>
  );
}

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <CardList level="BEGINNER" />
    </QueryClientProvider>
  );
}
```
