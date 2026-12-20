---
name: 정렬 알고리즘 (버블·삽입·병합·퀵)
category: cs
difficulty: JUNIOR
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Global_Objects/Array/sort
prereq: 시간 복잡도 (Big-O)
---

## summary

정렬은 원소를 정해진 기준의 순서로 늘어놓는 일이다. 버블·삽입 정렬은 구현이 쉽지만 원소 수의 제곱에 비례해 느리고, 병합·퀵 정렬은 평균적으로 n log n 시간에 끝난다. 실무에서는 언어가 제공하는 정렬을 쓴다.

## body

## 핵심
- 버블·선택·삽입 정렬은 평균과 최악이 O(n²)이다. 삽입 정렬은 이미 거의 정렬된 입력에서 빠르다.
- 병합 정렬은 반으로 나눠 각각 정렬한 뒤 합친다. 항상 O(n log n)이고 추가 공간이 필요하다. 같은 값의 순서를 유지한다(안정 정렬).
- 퀵 정렬은 기준값(피벗)으로 작은 쪽과 큰 쪽을 나눈다. 평균 O(n log n)이지만 나쁜 피벗이 반복되면 O(n²)이다.
- 비교만으로 정렬하는 방식은 O(n log n)보다 빠를 수 없다.

## 주의
- 자바스크립트 `Array.prototype.sort`는 비교 함수를 안 주면 원소를 문자열로 바꿔 비교한다. 숫자는 `(a, b) => a - b`를 준다.
- `sort`는 원본 배열을 바꾼다. 원본을 지키려면 먼저 복사한다.

## summary-beginner

정렬은 카드를 순서대로 늘어놓는 일이에요. 손으로 한 장씩 제자리에 끼우는 방법도 있고, 반으로 나눠 각자 정렬한 뒤 합치는 방법도 있어요. 카드가 많을수록 영리한 방법이 훨씬 빨라요.

## summary-junior

버블·삽입은 O(n²), 병합은 항상 O(n log n)에 추가 공간이 들고 안정적이며, 퀵은 평균 O(n log n)이고 최악 O(n²)다. 실무는 내장 정렬을 쓰고, 숫자는 비교 함수를 반드시 준다. 직접 구현은 원리를 이해하려고 한다.

## summary-senior

정렬 선택은 입력 크기, 거의 정렬된 정도, 안정성, 추가 공간을 따져 정한다. 내장 정렬은 이런 상황에 맞춘 하이브리드이므로 직접 구현할 이유가 드물다. 대신 비교 기준의 일관성과 안정성에 기대는 코드를 점검한다.

## body-beginner

트럼프 카드를 손에 들고 정렬한다고 해 보세요. 한 장씩 뽑아 이미 정렬된 카드 사이 알맞은 자리에 끼워요. 이게 삽입 정렬이에요. 쉽지만 카드가 많으면 끼울 자리를 찾느라 오래 걸려요.

병합 정렬은 카드를 반으로 나눠 각자 정렬하고, 두 줄을 앞에서부터 비교하며 합쳐요. 퀵 정렬은 기준 카드 하나를 정해 작은 카드는 왼쪽, 큰 카드는 오른쪽으로 보내요.

예제는 삽입·병합·퀵을 직접 만들어 같은 결과가 나오는지 보여 주고, 내장 `sort`의 숫자 함정도 보여 줘요.

## 용어
- **안정 정렬**: 값이 같은 원소의 원래 순서를 지키는 정렬이에요.
- **피벗**: 퀵 정렬에서 기준으로 삼는 값이에요.
- **제자리 정렬**: 입력 배열 안에서 정렬해 추가 공간이 거의 없는 정렬이에요.
- **비교 함수**: 두 값 중 무엇이 앞인지 알려 주는 함수예요.

## 언제 보게 되나
- 목록을 점수나 날짜순으로 보여 줄 때 만나요.
- 코딩 테스트에서 정렬 후 푸는 문제를 자주 만나요.

## body-junior

## 예제로 보는 쓰임
1. `insertionSort`는 각 원소를 앞쪽의 정렬된 부분 안에서 알맞은 자리까지 민다. 이중 반복이라 O(n²)다.
2. `mergeSort`는 반으로 나눠 재귀로 정렬하고 `merge`가 두 정렬된 배열을 하나로 합친다. `<=`로 비교하면 안정적이다.
3. `quickSort`는 피벗보다 작은 것, 같은 것, 큰 것으로 나눠 재귀한다. 읽기 쉬운 대신 추가 배열을 쓴다.
4. 마지막 두 줄은 내장 `sort`를 비교 함수 없이 쓰면 `[1, 10, 2]`가 문자열 순서 그대로 남고, 숫자 비교 함수를 주면 `[1, 2, 10]`이 되는 차이를 보여 준다.

## 주의
- 이미 정렬된 입력에 맨 앞을 피벗으로 쓰면 퀵 정렬이 최악이 된다. 가운데나 무작위 값을 쓴다.
- 비교 함수에서 `a - b`는 값이 아주 크면 넘칠 수 있다. 안전하게 `a < b ? -1 : 1`로도 쓴다.

## body-senior

## 설계 판단
O(n log n) 정렬은 많고, 차이는 상수와 부수 성질에서 난다. 병합 정렬은 최악이 안정적이고 안정 정렬이라 다단계 정렬(이름순 후 점수순)에 맞다. 퀵 정렬은 제자리에 가까워 캐시에 유리하다. 현대 언어의 내장 정렬은 병합과 삽입을 섞은 방식 등으로 두 장점을 취한다.

## 다른 선택지
- **계수·기수 정렬**: 값의 범위가 작은 정수라면 비교 없이 선형에 가깝게 정렬할 수 있다.
- **부분 정렬**: 상위 k개만 필요하면 전체 정렬 대신 힙이나 선택 알고리즘이 낫다.
- **DB에서 정렬**: 데이터가 DB에 있으면 `ORDER BY`와 인덱스에 맡기는 편이 전송량이 적다.

## 위험
- 비교 함수가 일관되지 않으면(a < b, b < a가 동시에) 결과가 구현마다 달라진다.
- 정렬 키가 `null`일 때의 위치를 정하지 않으면 화면마다 순서가 달라진다.

## diagram

flowchart TD
  A[배열 나누기] --> B[왼쪽 정렬]
  A --> C[오른쪽 정렬]
  B --> D[두 줄 합치기]
  C --> D
  D --> E[정렬 완료]

## practice

- 목록 정렬은 먼저 DB의 `ORDER BY`로 해결할 수 있는지 본다. 앱에서는 내장 `sort`를 쓴다.
- 숫자 배열을 정렬할 때 비교 함수가 빠진 코드를 리뷰에서 잡는다.
- 정렬 기준이 여러 개면 비교 함수에서 차례로 비교하고, 같은 값의 순서 보장이 필요한지 확인한다.

## interview

- **Q. 퀵 정렬과 병합 정렬을 비교해 보세요.**
  - 둘 다 평균 O(n log n)이다. 병합은 항상 그렇고 안정적이지만 추가 공간이 든다. 퀵은 제자리에 가깝지만 최악이 O(n²)다.
- **Q. 안정 정렬이란 무엇인가요?**
  - 값이 같은 원소의 원래 순서를 지키는 정렬이다. 여러 기준으로 차례로 정렬할 때 필요하다.
- **Q. 이미 거의 정렬된 데이터에는 무엇이 좋나요?**
  - 삽입 정렬이 거의 선형 시간에 끝난다.

## example

```js
function insertionSort(input) {
  const arr = [...input];
  for (let i = 1; i < arr.length; i++) {
    const cur = arr[i];
    let j = i - 1;
    while (j >= 0 && arr[j] > cur) {
      arr[j + 1] = arr[j];                  // 큰 값을 한 칸 민다
      j--;
    }
    arr[j + 1] = cur;
  }
  return arr;
}

function merge(left, right) {
  const out = [];
  let i = 0;
  let j = 0;
  while (i < left.length && j < right.length) {
    out.push(left[i] <= right[j] ? left[i++] : right[j++]); // <= 로 안정성 유지
  }
  return out.concat(left.slice(i), right.slice(j));
}

function mergeSort(arr) {
  if (arr.length <= 1) return arr;
  const mid = Math.floor(arr.length / 2);
  return merge(mergeSort(arr.slice(0, mid)), mergeSort(arr.slice(mid)));
}

function quickSort(arr) {
  if (arr.length <= 1) return arr;
  const pivot = arr[Math.floor(arr.length / 2)];
  const less = arr.filter((x) => x < pivot);
  const same = arr.filter((x) => x === pivot);
  const more = arr.filter((x) => x > pivot);
  return [...quickSort(less), ...same, ...quickSort(more)];
}

const data = [5, 2, 9, 1, 5, 6, 3];
console.log(insertionSort(data)); // [1, 2, 3, 5, 5, 6, 9]
console.log(mergeSort(data));     // [1, 2, 3, 5, 5, 6, 9]
console.log(quickSort(data));     // [1, 2, 3, 5, 5, 6, 9]

console.log([1, 10, 2].sort());                 // [ 1, 10, 2 ]: 문자열 순서
console.log([1, 10, 2].sort((a, b) => a - b));  // [ 1, 2, 10 ]
```
