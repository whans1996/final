---
name: 트리 (이진 트리·이진 탐색 트리)
category: cs
difficulty: JUNIOR
reference: https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/TreeMap.html
prereq: 재귀
---

## summary

트리는 뿌리에서 가지로 뻗는 계층 구조이고, 이진 트리는 노드마다 자식이 최대 둘이다. 이진 탐색 트리는 왼쪽 자손이 더 작고 오른쪽 자손이 더 큰 규칙을 지켜서, 값을 찾을 때 한 번에 절반쯤을 버릴 수 있다.

## body

## 핵심
- 트리에는 뿌리(루트)가 하나 있고, 자식이 없는 노드를 잎이라 한다. 깊이는 뿌리에서 아래로 내려간 단계 수다.
- 이진 탐색 트리(BST)는 모든 노드에서 왼쪽 값 < 노드 값 < 오른쪽 값이어야 한다.
- 탐색·삽입은 높이에 비례한다. 균형이 잡히면 높이가 원소 수의 로그라 빠르다.
- 중위 순회(왼쪽 → 자신 → 오른쪽)를 하면 BST는 정렬된 순서로 나온다.

## 주의
- 정렬된 값을 차례로 넣으면 한쪽으로만 자라 연결 목록처럼 되고 탐색이 원소 수에 비례해진다.
- 자바의 `TreeMap`은 균형을 스스로 유지하는 트리(레드-블랙 트리)를 쓰므로 직접 만들 일은 드물다.

## summary-beginner

트리는 가계도처럼 위에서 아래로 갈라지는 모양이에요. 이진 탐색 트리는 "작으면 왼쪽, 크면 오른쪽"으로 길을 안내하는 안내판 같아서, 찾는 값을 몇 번 만에 만나요.

## summary-junior

BST는 노드마다 왼쪽은 작고 오른쪽은 큰 규칙을 지킨다. 탐색과 삽입이 높이에 비례하고, 중위 순회는 정렬 순서가 된다. 한쪽으로 치우치면 느려지므로 실무에서는 `TreeMap`·`TreeSet`처럼 균형 트리를 쓴다.

## summary-senior

트리는 정렬 순서를 유지하면서 삽입·삭제·범위 조회를 로그 시간에 지원하는 구조다. 균형이 깨지면 이점이 사라지므로 자가 균형 트리나 B-트리 계열(디스크 인덱스)을 상황에 맞게 고른다.

## body-beginner

가계도를 떠올려 보세요. 맨 위 조상에서 아래로 자식이 갈라져요. 이진 트리는 한 사람에게 자식이 둘까지만 있는 가계도예요.

이진 탐색 트리에는 약속이 하나 있어요. 어떤 노드보다 작은 값은 왼쪽에, 큰 값은 오른쪽에 둬요. 그래서 7을 찾을 때 루트가 10이면 "10보다 작으니 왼쪽만 본다"로 절반을 한 번에 버려요.

예제에서는 값 몇 개를 넣고, 찾고, 정렬된 순서로 꺼내 봐요. 마지막에는 일부러 정렬된 값을 넣어 높이가 얼마나 커지는지도 봐요.

## 용어
- **루트**: 가장 위의 노드예요.
- **잎**: 자식이 없는 노드예요.
- **높이**: 가장 깊은 곳까지 내려가는 단계 수예요.
- **순회**: 모든 노드를 정해진 순서로 방문하는 일이에요.

## 언제 보게 되나
- 폴더 구조, 화면 컴포넌트 구조, DOM이 트리예요.
- 코딩 테스트에서 트리 순회와 BST 탐색이 자주 나와요.

## body-junior

## 예제로 보는 쓰임
1. `insert`는 값이 작으면 왼쪽, 크면 오른쪽으로 내려가다 빈 자리에 노드를 만든다. 재귀로 쓰면 코드가 짧다.
2. `contains`도 같은 방향으로 내려가 값을 찾거나 빈 자리를 만나면 끝낸다.
3. `inorder`는 왼쪽 → 자신 → 오른쪽 순으로 방문해 정렬된 배열을 만든다.
4. `height`는 두 자식 중 큰 높이에 1을 더한다. 정렬된 값 5개를 넣으면 높이가 5가 된다.

## 주의
- 같은 값을 넣는 규칙(무시할지, 한쪽으로 보낼지)을 정해 두지 않으면 구현마다 결과가 다르다.
- 노드를 지울 때는 자식이 둘이면 오른쪽 가장 작은 값으로 대체하는 식의 처리가 필요하다.

## body-senior

## 설계 판단
BST의 성능은 높이가 결정한다. 입력 순서에 따라 높이가 로그에서 선형까지 변하므로, 입력을 통제할 수 없는 곳에서는 레드-블랙 트리나 AVL 같은 자가 균형 트리를 써야 한다. 자바 `TreeMap`·`TreeSet`이 그 구현이다.

## 다른 선택지
- **해시 테이블**: 순서와 범위 조회가 필요 없으면 평균 상수 시간인 해시가 더 빠르다.
- **B-트리**: 데이터베이스 인덱스는 디스크 읽기 횟수를 줄이려고 노드를 크게 만든 다진 트리를 쓴다.
- **힙**: 가장 작은 값만 필요하면 힙(`PriorityQueue`)이 더 단순하다.

## 위험
- 깊은 트리를 재귀로 순회하면 호출 스택이 넘칠 수 있다. 높이가 크게 자랄 수 있다면 반복문과 명시적 스택을 쓴다.
- 비교 기준이 `equals`와 어긋난 `Comparator`는 `TreeMap`에서 같은 키를 다르게 취급하는 문제를 만든다.

## diagram

flowchart TD
  A((8)) --> B((3))
  A --> C((10))
  B --> D((1))
  B --> E((6))
  C --> F((14))

## practice

- 정렬된 상태와 범위 조회가 필요하면 `TreeMap`·`TreeSet`을 쓰고, 순서가 필요 없으면 `HashMap`을 쓴다.
- 폴더·메뉴·댓글 같은 계층 데이터는 트리로 모델링하고 깊이 제한을 둔다.
- 코드 리뷰에서 재귀 순회의 깊이 상한과 종료 조건을 확인한다.

## interview

- **Q. 이진 탐색 트리에서 탐색 시간은 어떻게 되나요?**
  - 높이에 비례한다. 균형이 잡히면 로그 시간이고 한쪽으로 치우치면 선형 시간이다.
- **Q. 전위·중위·후위 순회의 차이는요?**
  - 자신을 방문하는 시점이 앞, 가운데, 뒤다. BST의 중위 순회는 정렬 순서가 된다.
- **Q. 균형 트리가 왜 필요한가요?**
  - 입력 순서와 상관없이 높이를 로그로 유지해 최악의 성능을 막기 위해서다.

## example

```js
class Node {
  constructor(value) {
    this.value = value;
    this.left = null;
    this.right = null;
  }
}

class Bst {
  constructor() { this.root = null; }

  insert(value) {
    const insertAt = (node) => {
      if (node === null) return new Node(value);
      if (value < node.value) node.left = insertAt(node.left);
      else if (value > node.value) node.right = insertAt(node.right);
      return node;                          // 같은 값은 무시한다
    };
    this.root = insertAt(this.root);
  }

  contains(value) {
    let node = this.root;
    while (node !== null) {
      if (value === node.value) return true;
      node = value < node.value ? node.left : node.right;
    }
    return false;
  }

  inorder() {
    const out = [];
    const walk = (node) => {
      if (node === null) return;
      walk(node.left);
      out.push(node.value);
      walk(node.right);
    };
    walk(this.root);
    return out;
  }

  height() {
    const h = (node) => (node === null ? 0 : 1 + Math.max(h(node.left), h(node.right)));
    return h(this.root);
  }
}

const tree = new Bst();
[8, 3, 10, 1, 6, 14].forEach((v) => tree.insert(v));
console.log(tree.inorder());                // [1, 3, 6, 8, 10, 14]
console.log(tree.contains(6), tree.contains(7)); // true false
console.log(tree.height());                 // 3

const skewed = new Bst();
[1, 2, 3, 4, 5].forEach((v) => skewed.insert(v));
console.log(skewed.height());               // 5: 한쪽으로만 자란다
```
