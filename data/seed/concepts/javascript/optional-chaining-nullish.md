---
name: 옵셔널 체이닝과 널 병합 (?.·??)
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/ko/docs/Web/JavaScript/Reference/Operators/Optional_chaining
---

## summary

옵셔널 체이닝 `?.`은 앞의 값이 `null`이나 `undefined`이면 오류 대신 `undefined`를 돌려주고, 널 병합 `??`는 그 결과가 비었을 때 기본값을 준다. 아직 안 온 데이터를 다룰 때 쓴다.

## body

## 핵심
- `obj?.prop`은 `obj`가 `null` 또는 `undefined`이면 TypeError 없이 `undefined`가 된다.
- 앞이 비어 있으면 뒤쪽 식은 아예 평가하지 않는다(단락 평가). `obj?.[x++]`에서 `obj`가 없으면 `x`는 늘지 않는다.
- 대괄호 접근 `arr?.[0]`, 함수 호출 `onError?.(msg)`에도 쓸 수 있다.
- `customer?.city ?? "알 수 없음"`처럼 `??`와 함께 써서 값이 없을 때 보여 줄 기본값을 정한다.

## 주의
- 할당문 왼쪽에는 쓸 수 없다. `obj?.name = "a"`는 SyntaxError다.
- `fn?.()`은 속성이 없을 때만 넘어간다. 속성은 있는데 함수가 아니면 여전히 TypeError가 난다.
- 선언되지 않은 변수 앞에는 쓸 수 없다. 선언은 되어 있고 값이 `undefined`인 변수에는 쓸 수 있다.
- `||`는 `0`이나 빈 문자열도 기본값으로 바꾸지만 `??`는 `null`·`undefined`일 때만 바꾼다. 개수 0을 그대로 보여 줘야 하면 `??`를 쓴다.

## summary-beginner

`?.`는 "있으면 열어 보고, 없으면 그냥 넘어가요"라는 뜻의 조심스러운 점(.)이에요. `??`는 결과가 비었을 때 대신 쓸 값을 정해 줘요.

## summary-junior

`a?.b`, `a?.[key]`, `a?.()`는 `a`가 `null`·`undefined`이면 나머지를 평가하지 않고 `undefined`를 반환한다. `??`는 왼쪽이 `null`·`undefined`일 때 오른쪽 값을 쓴다.

## summary-senior

`?.`은 `null` 검사 분기를 식 하나로 줄여 주지만, 값이 없어야 할 곳에서도 조용히 `undefined`를 만들어 오류를 뒤로 미룬다. 어디까지가 정말 없어도 되는 값인지 정하고 써야 한다.

## body-beginner

친구 집에 택배를 가지러 갔다고 생각해 보세요. 보통의 점(`.`)은 집이 없어도 문을 열려다 넘어져서 프로그램이 멈춰요. `?.`는 "집이 있으면 문을 열고, 없으면 그냥 빈손으로 돌아와요"라는 조심스러운 방법이에요. 빈손은 `undefined`라는 값으로 돌아와요.

`??`는 빈손으로 돌아왔을 때 대신 쓸 물건을 정해 두는 거예요. `user?.name ?? "손님"`이라고 쓰면 이름이 없을 때 "손님"이 화면에 나와요.

## 용어
- `null`: "값이 비어 있다"고 일부러 넣어 둔 값
- `undefined`: 아직 값이 정해지지 않았다는 뜻의 값
- 단락 평가: 앞에서 결과가 정해지면 뒤쪽 코드는 실행하지 않는 것
- TypeError: 없는 것의 속성을 읽으려 할 때 나는 대표적인 오류

## 언제 보게 되나
서버에서 데이터를 가져오는 화면은 응답이 오기 전에 먼저 그려질 때가 많아요. 그래서 AI가 쓴 템플릿에 `{{ user?.profile?.nickname ?? "불러오는 중" }}` 같은 코드가 자주 나와요. 데이터가 오기 전 잠깐 비어 있는 순간에도 화면이 깨지지 않게 하려는 거예요.

## body-junior

## 핵심
- 세 가지 모양이 있다: 속성 `a?.b`, 계산된 속성·배열 `a?.[expr]`, 호출 `a?.(args)`.
- `a?.b`는 개념상 `a === null || a === undefined ? undefined : a.b`와 같다. 다만 실제로 임시 변수를 만들지는 않는다.
- 여러 단계를 이어 쓸 수 있다: `order.customer?.address?.city`.
- 콜백이 선택 사항일 때 `if (onError) onError(msg)` 대신 `onError?.(msg)`로 쓸 수 있다.

## 순서
1. `?.` 왼쪽 식을 평가한다.
2. 그 값이 `null`이나 `undefined`이면 거기서 멈추고 전체 결과를 `undefined`로 한다. 오른쪽의 대괄호 안 식이나 함수 인자는 평가하지 않는다.
3. 아니면 평소처럼 속성을 읽거나 함수를 호출한다.
4. 그 결과를 `??`가 받아, `null`·`undefined`이면 오른쪽 기본값으로 바꾼다.

멈추는 지점이 왼쪽 검사 직후이기 때문에 `obj?.[x++]`처럼 부수 효과가 있는 식은 `obj`가 없으면 실행되지 않는다.

## 주의
- `obj?.a = 1`은 SyntaxError다. 쓰기 전에는 `if (obj)`로 확인한다.
- `api.save?.()`는 `save`가 없을 때만 넘어간다. `api` 자체가 비어 있을 수 있으면 `api?.save?.()`로 쓴다.
- `count || 10`은 `count`가 `0`이어도 10이 된다. 0을 살려야 하면 `count ?? 10`을 쓴다.

## body-senior

## 설계 의도
`?.`은 `null`·`undefined` 확인과 접근을 한 연산자로 묶어, 중간 값이 비어 있을 수 있는 경로를 짧게 쓰게 한다. 왼쪽이 비면 나머지 식 전체를 건너뛰므로 확인 코드와 같은 의미를 유지한다.

## 대가
값이 없어서는 안 되는 곳에 `?.`을 붙이면 오류가 나야 할 지점에서 `undefined`가 조용히 흘러간다. 문제는 훨씬 뒤에서 엉뚱한 화면이나 잘못된 요청으로 드러난다. 또 `fn?.()`은 함수가 아닌 값까지 막아 주지는 않는다.

## 다른 선택지
- 명시적 확인(`if (!user) return`): 값이 없을 때 해야 할 일이 따로 있으면 분기가 의도를 더 잘 드러낸다.
- `?.` 뒤에 `??`: 비었을 때 보여 줄 값이 정해져 있으면 둘을 묶어 한 식으로 끝낸다.

## 위험
AI 코드는 모든 점을 `?.`으로 바꾸는 경향이 있다. 로그인한 사용자의 `id`처럼 반드시 있어야 하는 값까지 `?.`로 감싸면, 그 값이 빠진 버그를 테스트에서 놓친다. 비어 있어도 되는 경로에만 쓴다.

## example

```js
function shippingLabel(order) {
  // address가 없으면 city를 읽지 않고 undefined, 그다음 ??가 기본값을 준다
  const city = order.customer?.address?.city ?? "주소 미입력";
  const firstItem = order.items?.[0]?.name ?? "상품 없음";
  return `${city} / ${firstItem}`;
}

function save(data, { onSuccess, onError } = {}) {
  try {
    if (!data?.title) throw new Error("제목이 비었습니다");
    onSuccess?.(data.title); // 콜백이 없으면 호출을 건너뛴다
  } catch (err) {
    onError?.(err.message);
  }
}

const stock = 0;
console.log(stock || 10); // 10 : 0도 비었다고 보고 바꿔 버린다
console.log(stock ?? 10); // 0  : null·undefined일 때만 바꾼다

console.log(shippingLabel({ customer: null, items: [] }));
console.log(shippingLabel({ customer: { address: { city: "서울" } }, items: [{ name: "책" }] }));
save({ title: "메모" }, { onSuccess: (t) => console.log("저장:", t) });
save(null, { onError: (m) => console.log("실패:", m) });
save({ title: "콜백 없음" });
```
