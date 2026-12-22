---
name: 이벤트 전파와 이벤트 위임 (버블링·캡처링)
category: javascript
difficulty: JUNIOR
reference: https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Scripting/Event_bubbling
---

## summary

중첩된 요소에서 이벤트가 일어나면 먼저 그 요소의 핸들러가 돌고, 이어서 부모·조상 요소의 핸들러가 차례로 돈다(버블링). 이 성질을 이용해 자식마다 리스너를 달지 않고 부모 하나에 달아 `event.target`으로 어느 자식인지 가려내는 방법이 이벤트 위임이다.

## body

## 핵심
- 버블링: 이벤트가 시작된 요소에서 바깥 조상 쪽으로 올라가며 핸들러를 실행한다. 리스너는 기본으로 이 단계에서 돈다.
- 캡처링: 반대로 가장 바깥 조상에서 시작해 대상 요소 쪽으로 내려온다. `addEventListener(type, handler, { capture: true })`로 이 단계에 리스너를 단다.
- `event.target`은 이벤트가 처음 일어난 요소로, 올라가는 동안 바뀌지 않는다. `event.currentTarget`은 지금 실행 중인 핸들러가 달린 요소로, 단계마다 바뀐다.
- `event.stopPropagation()`을 부르면 이벤트가 조상 요소로 더 올라가지 않는다.
- 이벤트 위임: 목록의 항목마다 리스너를 다는 대신 목록 컨테이너 하나에 달고, `event.target`에서 실제로 눌린 항목을 찾는다. 나중에 추가된 항목에도 따로 리스너를 달 필요가 없다.

## 주의
- 위임에서 `event.target`은 항목 안쪽의 아이콘이나 글자 요소일 수 있다. `event.target.closest('선택자')`로 원하는 항목까지 올라가 찾는다.
- `stopPropagation()`은 위쪽에서 같은 이벤트를 기다리는 다른 코드(위임 리스너, 바깥 클릭으로 닫히는 메뉴)까지 막는다. 꼭 필요한 곳에서만 쓴다.

## summary-beginner

버튼을 누르면 그 클릭 소식이 버튼에서 끝나지 않고 버튼을 감싼 상자, 그 바깥 상자로 차례로 전해져요. 이걸 이용하면 버튼마다 따로 듣지 않고 바깥 상자 하나에서 "어느 버튼이 눌렸지?"만 확인해도 돼요.

## summary-junior

리스너는 기본으로 버블링 단계에서 돌고, `{ capture: true }`로 캡처링 단계에 달 수 있다. 위임은 컨테이너 리스너에서 `event.target.closest('[data-card-id]')`로 항목을 찾는 방식이며, `currentTarget`은 컨테이너, `target`은 실제로 눌린 요소다.

## summary-senior

위임은 리스너 수를 항목 수와 분리하고 동적으로 추가되는 항목을 자동으로 덮는다. 대신 핸들러가 DOM 구조와 선택자에 결합되고, 중간에서 전파를 끊는 코드가 있으면 조용히 동작하지 않는다.

## body-beginner

학교 방송을 떠올려 보세요. 교실에서 손을 든 학생(버튼)이 있으면, 그 소식이 담임 선생님(버튼을 감싼 상자)에게, 다시 학년 부장 선생님(더 바깥 상자)에게 차례로 전해져요. 웹 페이지에서 클릭도 이렇게 안쪽 요소에서 바깥 요소로 올라가며 전달돼요. 이것을 버블링이라고 해요. 물속 거품이 위로 올라가는 모습에서 따온 이름이에요.

그래서 버튼이 열 개 있어도 버튼마다 "눌리면 알려 줘"를 걸 필요가 없어요. 바깥 상자 하나에만 걸어 두고, 소식이 올라왔을 때 "처음 누른 게 누구지?"를 확인하면 돼요. 이 방법을 이벤트 위임이라고 불러요.

## 용어
- 이벤트: 클릭, 키 입력처럼 페이지에서 일어나는 일이에요.
- 리스너(핸들러): 이벤트가 일어났을 때 실행할 함수예요. `addEventListener`로 등록해요.
- 버블링: 이벤트가 안쪽 요소에서 바깥 요소로 올라가며 전해지는 것이에요.
- 캡처링: 반대로 바깥에서 안쪽으로 내려오는 단계예요. 따로 켜야 써요.
- `event.target`: 이벤트가 처음 일어난 요소예요.

## 언제 보게 되나
목록 화면에서 항목이 계속 늘어나는데 클릭이 모두 잘 처리될 때, 대개 목록 전체에 리스너 하나를 둔 이벤트 위임이에요.

## body-junior

## 핵심
- 리스너 등록: `el.addEventListener('click', handler)`는 버블링 단계, 세 번째 인자 `{ capture: true }`는 캡처링 단계다.
- 같은 클릭에 대해 바깥 요소의 캡처 리스너가 먼저, 대상의 리스너, 그다음 바깥 요소의 버블 리스너 순서로 돈다.
- `target`과 `currentTarget`을 구분해 쓴다. 위임 핸들러에서 `currentTarget`은 항상 컨테이너다.

## 순서 (예제의 위임)
1. 사용자가 카드 안의 `<span>`을 누른다. `target`은 `<span>`이다.
2. 이벤트가 `<li>`를 거쳐 `<ul>`로 올라온다. `<ul>`의 리스너가 실행되고 `currentTarget`은 `<ul>`이다.
3. `event.target.closest('[data-card-id]')`로 `<li>`를 찾는다. 컨테이너 밖 요소를 잘못 잡지 않게 `list.contains(item)`도 확인한다.
4. `item.dataset.cardId`로 어느 카드인지 알아내 처리한다.

## 주의
- 모달 안쪽 클릭이 바깥 배경의 닫기 핸들러까지 올라가 모달이 닫히는 문제는 버블링 때문이다. 안쪽에서 `stopPropagation()`을 부르거나, 배경 핸들러에서 `event.target === event.currentTarget`일 때만 닫는다.
- `target`이 텍스트를 감싼 작은 요소일 수 있으므로 `target.dataset`을 바로 읽지 않는다.

## body-senior

## 설계 판단
- 버블링과 캡처링이 둘 다 있는 이유는 역사적이다. 초기 브라우저들이 서로 다른 방향을 썼고 표준이 두 단계를 모두 정의했다. 실무 핸들러 대부분은 기본값인 버블링 단계를 쓴다.
- 위임의 이점은 리스너 개수가 항목 수와 무관해진다는 것, 그리고 나중에 렌더링된 항목도 등록 없이 처리된다는 것이다. 목록을 자주 다시 그리는 화면에서 리스너를 붙였다 떼는 관리 코드가 사라진다.

## 대가
- 핸들러가 선택자와 DOM 구조에 묶인다. 마크업에서 `data-` 속성이나 중첩 구조가 바뀌면 컴파일 오류 없이 조용히 동작이 멈춘다. 선택자를 상수로 두고 이 동작을 확인하는 테스트를 둔다.
- 중간 요소의 `stopPropagation()`은 위임 리스너를 무력화한다. 공용 컴포넌트에서 전파를 끊으면 그 컴포넌트를 쓰는 모든 화면의 위임이 영향을 받는다.
- 캡처링 리스너는 자식보다 먼저 실행되므로 전역 단축키나 바깥 클릭 감지처럼 자식이 전파를 끊어도 먼저 봐야 하는 경우에 쓸 수 있다. 대신 실행 순서가 코드에서 잘 안 보인다.


## diagram
flowchart TD
  D[document] -->|캡처링: 위에서 아래로| U[ul 목록]
  U -->|캡처링| L[li 카드]
  L -->|캡처링| S[span 클릭한 곳 = target]
  S -.->|버블링: 아래에서 위로| L
  L -.->|버블링| U
  U -.->|위임 리스너 실행, currentTarget = ul| D

## practice
- 항목이 많거나 동적으로 늘어나는 목록은 컨테이너 하나에 리스너를 두고 `closest`로 항목을 찾는다.
- 항목에 `data-` 속성으로 식별자를 넣어 두면 위임 핸들러가 어떤 데이터를 다룰지 바로 알 수 있다.
- 모달·드롭다운의 바깥 클릭 닫기가 이상하게 동작하면 안쪽 클릭이 버블링으로 올라오는지부터 본다.
- `stopPropagation()`을 추가하는 변경은 리뷰에서 위쪽 리스너에 미치는 영향을 함께 확인한다.

## interview
- **Q. 이벤트 버블링이 무엇인가요?**
  - 이벤트가 일어난 요소의 핸들러가 먼저 돌고, 그다음 부모·조상 요소의 핸들러가 차례로 도는 전파 방식이다.
- **Q. `target`과 `currentTarget`의 차이는요?**
  - `target`은 이벤트가 처음 일어난 요소로 전파 중에 바뀌지 않고, `currentTarget`은 지금 실행 중인 핸들러가 달린 요소다.
- **Q. 이벤트 위임을 왜 쓰나요?**
  - 자식마다 리스너를 다는 대신 부모 하나로 처리해 리스너 수를 줄이고, 나중에 추가된 자식도 따로 등록하지 않고 처리할 수 있어서다.

## example

```js
// <ul id="card-list">
//   <li data-card-id="1"><span>클로저</span> <button data-action="remove">삭제</button></li>
//   <li data-card-id="2"><span>호이스팅</span> <button data-action="remove">삭제</button></li>
// </ul>
const list = document.getElementById('card-list');

// 이벤트 위임: 항목마다가 아니라 목록 하나에 리스너를 둔다
list.addEventListener('click', (event) => {
  const item = event.target.closest('[data-card-id]');
  if (!item || !list.contains(item)) return;

  const id = item.dataset.cardId;
  console.log('target:', event.target.tagName, '/ currentTarget:', event.currentTarget.id);

  if (event.target.closest('[data-action="remove"]')) {
    item.remove();
    console.log(`카드 ${id} 삭제`);
    return;
  }
  console.log(`카드 ${id} 열기`);
});

// 나중에 추가한 항목도 따로 등록하지 않아도 처리된다
const added = document.createElement('li');
added.dataset.cardId = '3';
added.innerHTML = '<span>이벤트 위임</span>';
list.append(added);

// 캡처링 단계 리스너는 자식보다 먼저 실행된다
document.addEventListener('click', () => console.log('먼저: document 캡처 단계'), { capture: true });
list.addEventListener('click', () => console.log('나중: ul 버블 단계 (위임 리스너 다음, 등록 순서대로)'));

// 모달 배경: 안쪽 클릭이 올라와도 배경을 직접 눌렀을 때만 닫는다
const backdrop = document.getElementById('modal-backdrop');
backdrop?.addEventListener('click', (event) => {
  if (event.target === event.currentTarget) backdrop.hidden = true;
});
```
