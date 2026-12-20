---
name: DFS와 BFS (깊이·너비 우선 탐색)
category: cs
difficulty: JUNIOR
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Global_Objects/Set
prereq: 그래프 (정점·간선·인접 리스트), 스택과 큐
---

## summary

DFS는 한 방향으로 갈 수 있는 데까지 깊이 들어갔다가 돌아오는 탐색이고, BFS는 가까운 정점부터 한 층씩 넓게 퍼지는 탐색이다. DFS는 스택(또는 재귀), BFS는 큐를 쓰며 둘 다 시간은 정점 수 + 간선 수에 비례한다.

## body

## 핵심
- DFS는 이웃 하나를 골라 끝까지 내려간 뒤 막히면 되돌아온다. 경로 존재, 사이클 검사, 연결 요소 세기에 쓴다.
- BFS는 시작점에서 가까운 순서(간선 수 기준)로 방문한다. 가중치가 없는 그래프의 최단 거리에 쓴다.
- 둘 다 방문한 정점을 기록해 같은 정점을 두 번 다루지 않는다. 그래야 사이클에서 무한 반복하지 않는다.
- 시간은 O(V + E)이고, 공간은 방문 기록과 스택·큐 크기만큼 든다.

## 주의
- BFS는 정점을 큐에 넣을 때 방문 표시를 해야 같은 정점이 큐에 여러 번 들어가지 않는다.
- 깊은 그래프를 재귀 DFS로 돌면 호출 스택이 넘칠 수 있다.

## summary-beginner

미로 찾기와 비슷해요. DFS는 한 길을 끝까지 가 보고 막다른 길이면 되돌아와 다른 길을 가요. BFS는 입구에서 가까운 길부터 한 칸씩 같이 넓혀 가요. 가장 짧은 길을 찾을 때는 BFS가 맞아요.

## summary-junior

DFS는 스택이나 재귀로, BFS는 큐로 구현하고 둘 다 방문 집합이 필요하다. 가중치 없는 최단 거리는 BFS, 경로 존재·사이클·위상 정렬은 DFS가 자연스럽다. 복잡도는 O(V + E)다.

## summary-senior

두 탐색은 방문 순서 정책만 다르고 뼈대는 같다. 최단 거리 보장이 필요하면 BFS, 메모리가 부담이면 DFS를 고른다. 그래프가 깊거나 클 때는 재귀 깊이와 큐 크기를 먼저 살핀다.

## body-beginner

미로에 들어갔다고 해 보세요. DFS는 한쪽 길로 쭉 가요. 막히면 갈림길까지 돌아와서 다른 길을 가요. 한 길을 깊게 파고드는 방식이에요.

BFS는 입구에서 한 칸 거리의 모든 곳을 먼저 보고, 그다음 두 칸 거리를 봐요. 물에 돌을 던지면 동그라미가 퍼지는 모양이에요. 그래서 도착점에 처음 닿았을 때가 가장 짧은 길이에요.

둘 다 이미 와 본 곳을 표시해 둬야 해요. 안 그러면 빙빙 돌아요. 예제는 친구 관계에서 두 방식으로 방문 순서를 보고, BFS로 두 사람 사이의 최소 단계를 구해요.

## 용어
- **방문 집합**: 이미 가 본 정점을 기억하는 `Set`이에요.
- **깊이 우선**: 깊이 들어가는 걸 먼저 하는 방식이에요.
- **너비 우선**: 가까운 곳을 먼저 도는 방식이에요.
- **최단 거리**: 간선 수가 가장 적은 길이에요.

## 언제 보게 되나
- 길 찾기, 친구 소개 단계, 섬 개수 세기 같은 코딩 테스트 문제에서 만나요.
- 의존성 순서를 정하거나 순환 의존을 찾는 곳에서 만나요.

## body-junior

## 예제로 보는 쓰임
1. `dfs`는 스택에 시작점을 넣고, 꺼낸 정점이 처음이면 방문 순서에 적고 이웃을 스택에 넣는다.
2. `bfs`는 큐를 쓰고, 큐에 넣는 순간 방문 표시를 한다. 그래서 한 정점이 여러 번 들어가지 않는다.
3. `shortest`는 BFS 중에 각 정점의 거리를 이전 정점 거리 + 1로 기록한다. 도착점이 나오면 그 거리가 최소 간선 수다.
4. 연결되지 않은 정점은 -1을 돌려준다.

## 주의
- 이웃을 스택에 넣는 순서에 따라 DFS 방문 순서가 달라진다. 순서가 중요하면 문제의 규칙을 따른다.
- 격자 문제에서는 상하좌우 이동과 범위 검사를 빠뜨리기 쉽다.

## body-senior

## 설계 판단
BFS는 큐에 한 층 전체가 들어가 메모리가 넓게 퍼지는 그래프에서 부담이 되고, DFS는 깊이가 깊을 때 재귀가 부담이다. 최단 거리가 필요하면 BFS이고 가중치가 있으면 다익스트라로 넘어간다. 위상 정렬과 강한 연결 요소는 DFS의 종료 순서를 활용한다.

## 다른 선택지
- **양방향 BFS**: 시작과 끝에서 동시에 퍼지면 탐색 범위가 크게 준다.
- **반복 깊이 DFS**: 메모리는 DFS 수준으로 쓰면서 BFS와 같은 최단 깊이를 찾는다.
- **다익스트라·A\***: 간선 비용이 다르거나 목표 방향 힌트가 있을 때 쓴다.

## 위험
- 방문 표시를 큐에서 꺼낼 때 하면 같은 정점이 중복 적재되어 큐가 크게 늘 수 있다.
- 입력이 사용자 데이터면 그래프 크기와 깊이에 상한을 둔다.

## diagram

flowchart LR
  S((시작)) --> A((A))
  S --> B((B))
  A --> C((C))
  B --> D((D))
  C --> E((E))
  D --> E

## practice

- 최소 단계 수(환승, 촌수)는 BFS, 모든 경로 존재나 순환 검사는 DFS로 푼다.
- 큰 그래프에서는 재귀 DFS 대신 명시적 스택을 써서 스택 오버플로를 피한다.
- 리뷰에서 방문 집합과 입력 범위 검사가 있는지 확인한다.

## interview

- **Q. DFS와 BFS의 차이를 설명해 보세요.**
  - DFS는 스택으로 깊이 들어가고, BFS는 큐로 가까운 정점부터 넓게 간다. BFS는 간선 수 기준 최단 거리를 준다.
- **Q. 시간 복잡도는요?**
  - 둘 다 정점 수 + 간선 수에 비례하는 O(V + E)다.
- **Q. 사이클이 있으면 어떻게 하나요?**
  - 방문 집합에 기록해 이미 본 정점은 다시 다루지 않는다.

## example

```js
const graph = new Map([
  ['A', ['B', 'C']],
  ['B', ['A', 'D']],
  ['C', ['A', 'D', 'E']],
  ['D', ['B', 'C', 'F']],
  ['E', ['C']],
  ['F', ['D']],
  ['G', []],                                // 따로 떨어진 정점
]);

function dfs(start) {
  const seen = new Set();
  const order = [];
  const stack = [start];
  while (stack.length > 0) {
    const v = stack.pop();
    if (seen.has(v)) continue;
    seen.add(v);
    order.push(v);
    for (const next of [...graph.get(v)].reverse()) stack.push(next);
  }
  return order;
}

function bfs(start) {
  const seen = new Set([start]);            // 큐에 넣을 때 표시한다
  const order = [];
  const queue = [start];
  for (let head = 0; head < queue.length; head++) {
    const v = queue[head];
    order.push(v);
    for (const next of graph.get(v)) {
      if (!seen.has(next)) {
        seen.add(next);
        queue.push(next);
      }
    }
  }
  return order;
}

function shortest(from, to) {
  const dist = new Map([[from, 0]]);
  const queue = [from];
  for (let head = 0; head < queue.length; head++) {
    const v = queue[head];
    if (v === to) return dist.get(v);
    for (const next of graph.get(v)) {
      if (!dist.has(next)) {
        dist.set(next, dist.get(v) + 1);
        queue.push(next);
      }
    }
  }
  return -1;
}

console.log(dfs('A').join(''));             // ABDCEF
console.log(bfs('A').join(''));             // ABCDEF
console.log(shortest('A', 'F'));            // 3
console.log(shortest('A', 'G'));            // -1
```
