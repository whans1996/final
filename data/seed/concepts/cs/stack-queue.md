---
name: 스택과 큐
category: cs
difficulty: BEGINNER
reference: https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/ArrayDeque.html
prereq: 배열과 리스트 (ArrayList·LinkedList)
---

## summary

스택은 가장 나중에 넣은 것을 가장 먼저 꺼내는 구조(LIFO)이고, 큐는 가장 먼저 넣은 것을 가장 먼저 꺼내는 구조(FIFO)다. 둘 다 넣고 빼는 위치가 정해져 있어 규칙이 단순하다.

## body

## 핵심
- 스택은 한쪽 끝에서만 넣고(push) 뺀다(pop). 함수 호출, 되돌리기, 괄호 짝 검사에 쓴다.
- 큐는 한쪽 끝으로 넣고(enqueue) 반대쪽 끝에서 뺀다(dequeue). 작업 대기열과 너비 우선 탐색에 쓴다.
- 자바에서는 스택·큐 모두 `ArrayDeque`가 권장된다. 오래된 `Stack` 클래스는 쓰지 않는다.
- 두 구조의 넣기·빼기는 모두 상수 시간이다.

## 주의
- 자바스크립트 배열의 `shift()`는 맨 앞을 빼고 나머지를 당기므로 큐로 쓰면 원소가 많을 때 느려질 수 있다. 큰 큐는 머리 위치를 따로 기억한다.
- 빈 구조에서 꺼내면 오류나 `null`이 나온다. 꺼내기 전에 비었는지 본다.

## summary-beginner

스택은 접시 더미예요. 맨 위에 올리고 맨 위부터 집어요. 큐는 줄서기예요. 먼저 선 사람이 먼저 들어가요.

## summary-junior

스택은 `push`·`pop`으로 마지막 원소를, 큐는 `offer`·`poll`로 첫 원소를 다룬다. 자바에서는 둘 다 `ArrayDeque`로 만든다. 자바스크립트에서 큐는 `shift`가 느릴 수 있어 큰 입력에는 인덱스로 머리를 옮긴다.

## summary-senior

스택은 재귀와 되돌리기를, 큐는 순서 보장과 작업 흐름 제어를 표현한다. 선택은 처리 순서 요구에서 정해지며, 메시지 큐처럼 경계를 넘으면 순서·중복·유실 보장까지 함께 설계해야 한다.

## body-beginner

접시 더미를 떠올려 보세요. 새 접시는 맨 위에 올리고, 꺼낼 때도 맨 위 접시를 집어요. 그래서 나중에 올린 접시가 먼저 나와요. 이게 스택이에요.

식당 대기 줄은 달라요. 먼저 온 손님이 먼저 입장해요. 이게 큐예요.

예제는 괄호가 제대로 짝지어졌는지 스택으로 확인해요. 여는 괄호는 올려 두고, 닫는 괄호가 나오면 맨 위와 짝이 맞는지 봐요. 그다음 큐로 작업을 들어온 순서대로 꺼내 봐요.

## 용어
- **LIFO**: 마지막에 들어간 것이 먼저 나온다는 뜻이에요.
- **FIFO**: 먼저 들어간 것이 먼저 나온다는 뜻이에요.
- **push·pop**: 스택에 넣고 빼는 동작이에요.
- **enqueue·dequeue**: 큐에 넣고 빼는 동작이에요.

## 언제 보게 되나
- 괄호 검사, 계산기, 되돌리기 기능에서 스택을 만나요.
- 작업 대기열이나 너비 우선 탐색에서 큐를 만나요.

## body-junior

## 예제로 보는 쓰임
1. `isBalanced`는 여는 괄호를 스택에 쌓고 닫는 괄호가 오면 맨 위와 짝을 비교한다. 끝났을 때 스택이 비어야 참이다.
2. 배열의 `push`·`pop`은 끝에서 일어나므로 스택으로 충분하다.
3. 큐는 `queue`와 머리 위치 `head`로 만든다. `shift` 대신 `head`를 올리면 원소를 당기지 않는다.
4. 처리가 끝난 칸이 쌓이므로, 오래 도는 큐라면 가끔 앞부분을 잘라 낸다.

## 주의
- 닫는 괄호가 먼저 오는 경우(`)(`)도 빈 스택에서 꺼내려 하므로 먼저 비었는지 본다.
- 자바에서 `Deque`를 스택으로 쓸 때 `push`는 앞에 넣고 `pop`은 앞에서 뺀다. 방향을 섞어 쓰지 않는다.

## body-senior

## 설계 판단
스택과 큐는 접근 지점이 정해져 있다는 제약을 드러내서 코드를 읽기 쉽게 만든다. 호출 스택은 재귀를 스택으로 바꿀 수 있다는 뜻이기도 해서, 깊은 재귀를 반복문과 명시적 스택으로 옮기면 스택 오버플로를 피한다.

## 다른 선택지
- **우선순위 큐**: 순서가 도착 순이 아니라 우선순위라면 힙 기반 `PriorityQueue`를 쓴다. 넣기·빼기가 로그 시간이다.
- **덱**: 양쪽 끝이 모두 필요하면 `Deque`가 스택과 큐를 모두 대신한다.
- **경계를 넘는 큐**: 프로세스 간 큐는 순서·재시도·중복 처리 정책이 필요하다.

## 위험
- 무한히 자라는 큐는 메모리 문제로 이어진다. 상한과 거절 정책을 정한다.
- 공유 큐를 여러 스레드가 쓰면 동기화된 구현(`BlockingQueue`)을 쓴다.

## diagram

flowchart LR
  subgraph 스택
    S1[push] --> S2[맨 위] --> S3[pop]
  end
  subgraph 큐
    Q1[enqueue] --> Q2[줄] --> Q3[dequeue]
  end

## practice

- 되돌리기 기능은 변경 내역을 스택에 쌓고 뒤에서부터 꺼내 되돌린다.
- 비동기 작업 대기열은 큐로 두고 처리 속도와 최대 길이를 제한한다.
- 리뷰에서 자바 `Stack`·`Vector` 사용이 보이면 `ArrayDeque`로 바꾸자고 제안한다.

## interview

- **Q. 스택과 큐의 차이는 무엇인가요?**
  - 스택은 마지막에 넣은 것이 먼저 나오고(LIFO), 큐는 먼저 넣은 것이 먼저 나온다(FIFO).
- **Q. 스택 두 개로 큐를 만들 수 있나요?**
  - 입력용·출력용 스택을 두고, 출력용이 비면 입력용을 모두 옮겨 담는다. 평균 상수 시간에 동작한다.
- **Q. 괄호 검사를 어떻게 푸나요?**
  - 여는 괄호를 쌓고 닫는 괄호에서 맨 위와 짝을 비교한다. 끝에 스택이 비어야 한다.

## example

```js
function isBalanced(text) {
  const pairs = { ')': '(', ']': '[', '}': '{' };
  const stack = [];
  for (const ch of text) {
    if ('([{'.includes(ch)) {
      stack.push(ch);                       // 여는 괄호는 쌓는다
    } else if (ch in pairs) {
      if (stack.length === 0) return false; // 짝이 없다
      if (stack.pop() !== pairs[ch]) return false;
    }
  }
  return stack.length === 0;
}

class Queue {
  constructor() {
    this.items = [];
    this.head = 0;                          // shift 대신 머리 위치를 옮긴다
  }
  enqueue(x) { this.items.push(x); }
  dequeue() {
    if (this.head >= this.items.length) return undefined;
    return this.items[this.head++];
  }
  get size() { return this.items.length - this.head; }
}

console.log(isBalanced('{[()]}'));          // true
console.log(isBalanced('([)]'));            // false
console.log(isBalanced(')('));              // false

const jobs = new Queue();
['분석', '카드', '퀴즈'].forEach((j) => jobs.enqueue(j));
console.log(jobs.dequeue(), jobs.size);     // 분석 2
console.log(jobs.dequeue(), jobs.dequeue(), jobs.dequeue()); // 카드 퀴즈 undefined
```
