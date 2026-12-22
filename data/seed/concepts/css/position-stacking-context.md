---
name: position과 쌓임 맥락 (z-index)
category: css
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Web/CSS/CSS_positioned_layout/Stacking_context
prereq: 박스 모델과 box-sizing
---

## summary

`position`은 요소를 원래 흐름에서 어떻게 옮길지 정하고, `z-index`는 겹친 요소 중 무엇이 위에 보일지 정한다. `z-index`는 같은 쌓임 맥락 안의 형제끼리만 비교되므로, 부모가 낮은 층에 있으면 자식의 `z-index`를 아무리 키워도 부모 바깥 요소 위로 올라가지 못한다.

## body

## 핵심
- `static`(기본값): 문서 흐름대로 놓인다. `top`·`left` 같은 위치 속성과 `z-index`가 효과가 없다.
- `relative`: 자리는 원래대로 차지한 채 보이는 위치만 옮긴다. 다른 요소는 움직이지 않는다.
- `absolute`: 흐름에서 빠져 자리를 차지하지 않고, `static`이 아닌 가장 가까운 조상을 기준으로 놓인다. 그런 조상이 없으면 문서 시작 영역이 기준이다.
- `fixed`: 흐름에서 빠져 화면(뷰포트)에 고정된다. 단, 조상에 `transform`·`perspective`·`filter`가 있으면 그 조상이 기준이 된다.
- `sticky`: 평소에는 `relative`처럼 있다가, 스크롤 기준선(`top: 0` 등)에 닿으면 가장 가까운 스크롤 조상 안에서 붙어 있는다.
- 쌓임 맥락: 겹침 순서를 계산하는 독립된 묶음이다. 그 안의 자식은 자기들끼리만 순서를 겨루고, 묶음 전체는 바깥에서 한 덩어리로 취급된다.

## 주의
- `position: relative`나 `absolute`에 `z-index`를 숫자로 주면 새 쌓임 맥락이 생긴다. `fixed`·`sticky`는 `z-index` 없이도 항상 만든다.
- `opacity`가 1보다 작거나, `transform`·`filter`가 `none`이 아니거나, `isolation: isolate`인 요소도 쌓임 맥락을 만든다. 효과를 주려고 넣은 속성 때문에 모달이 다른 요소 밑에 깔릴 수 있다.

## summary-beginner

`position`은 요소를 어디에 놓을지, `z-index`는 겹쳤을 때 누가 위에 올지 정해요. 단, `z-index`는 같은 상자 안 형제끼리만 겨뤄요. 아래층 상자 안의 아이는 숫자를 아무리 크게 줘도 위층 상자 위로 못 올라가요.

## summary-junior

`relative`·`absolute`에 `z-index`를 주거나 `fixed`·`sticky`, `opacity < 1`, `transform`을 쓰면 쌓임 맥락이 생긴다. 맥락 안의 `z-index`는 버전 번호처럼 부모 순서 다음 자리로만 비교되므로, 모달이 깔리면 숫자보다 조상의 맥락부터 찾는다.

## summary-senior

쌓임 맥락은 겹침 계산을 지역화해 컴포넌트 안의 `z-index`가 바깥과 섞이지 않게 한다. 대신 시각 효과 속성이 의도치 않게 맥락을 만들므로, 층 값은 토큰으로 관리하고 맥락 경계는 `isolation: isolate`로 명시하는 편이 예측 가능하다.

## body-beginner

종이 여러 장을 책상 위에 겹쳐 놓았다고 생각해 보세요. `position`은 종이를 어디에 놓을지 정하는 규칙이고, `z-index`는 겹친 종이 중 무엇을 위에 둘지 정하는 번호예요. 번호가 클수록 위에 보여요.

그런데 종이가 클리어 파일(쌓임 맥락) 안에 들어 있으면 이야기가 달라져요. 파일 안의 종이들은 자기들끼리만 순서를 정하고, 파일 자체는 한 덩어리로 다른 파일과 순서를 겨뤄요. 아래쪽 파일 안의 종이에 아무리 큰 번호를 써도, 위에 놓인 다른 파일보다 위로 올라올 수 없어요.

## 용어
- 문서 흐름: 요소가 특별한 지시 없이 위에서 아래로 차례대로 놓이는 기본 배치예요.
- 위치 속성: `top`, `right`, `bottom`, `left`처럼 요소를 얼마나 옮길지 정하는 속성이에요.
- 뷰포트: 브라우저에서 지금 보이는 화면 영역이에요.
- 쌓임 맥락: 겹침 순서를 따로 계산하는 묶음이에요. 클리어 파일에 비유했어요.

## 언제 보게 되나
드롭다운이나 모달이 다른 요소 밑에 깔려서 `z-index: 9999`를 줬는데도 안 올라올 때, 대부분 부모 쪽에 쌓임 맥락이 생겨 있는 경우예요.

## body-junior

## 핵심
- 쌓임 맥락을 만드는 대표 조건: 루트 `<html>`, `position: relative|absolute` + `z-index`가 `auto`가 아님, `position: fixed|sticky`, 플렉스·그리드 아이템 + `z-index`가 `auto`가 아님, `opacity` < 1, `transform`·`filter`·`backdrop-filter`·`clip-path`·`mask` 등이 `none`이 아님, `isolation: isolate`, `will-change`에 그런 속성을 적은 경우, `contain: layout|paint`.
- 비교 규칙: `z-index`는 같은 맥락 안의 형제끼리만 비교된다. 부모 4 안의 자식 6은 `4-6`처럼 읽고, 바깥 형제 5(`5-0`)보다 아래다.
- 쌓임 맥락을 만들지 않는 요소는 가장 가까운 맥락을 만드는 조상에 흡수되어 그 안에서 순서가 정해진다.

## 순서 (모달이 깔렸을 때 찾는 법)
1. 모달 요소에서 시작해 조상을 하나씩 올라가며 위의 조건에 해당하는 요소를 찾는다.
2. 처음 만나는 그 조상이 모달의 `z-index`가 비교되는 범위다.
3. 그 조상의 `z-index`(또는 순서)가 덮고 있는 요소보다 낮으면, 모달 숫자를 키우지 말고 조상의 층을 올리거나 모달을 `body` 바로 아래로 옮긴다.

## 주의
- `fixed` 요소의 조상에 `transform`이 있으면 화면 고정이 깨지고 그 조상 기준으로 놓인다. 애니메이션용 `transform`을 넣은 뒤 고정 헤더가 이상해지면 이것부터 본다.
- `sticky`는 `top` 같은 기준값이 하나는 있어야 붙는다. 조상 중 `overflow`가 `hidden`·`auto`·`scroll`인 요소가 있으면 실제로 스크롤되지 않더라도 그 조상을 기준으로 삼아서, 페이지를 스크롤할 때 붙지 않는 것처럼 보일 수 있다.

## body-senior

## 설계 의도
쌓임 맥락은 겹침 계산을 지역화한다. 컴포넌트 안에서 쓴 `z-index`가 페이지 전체 숫자와 경쟁하지 않게 묶어 주므로, 큰 화면을 조각 단위로 조립할 수 있다. 문서는 이 비교를 버전 번호에 빗대어, 자식의 순서는 부모 순서 아래의 작은 자리로만 의미가 있다고 설명한다.

## 위험
- 맥락은 `z-index`뿐 아니라 `opacity`, `transform`, `filter`, `will-change` 같은 시각·성능 속성으로도 생긴다. 이 속성을 추가하는 변경이 겹침 순서를 바꾸는 부작용을 낳고, 원인이 겹침과 무관해 보여서 찾기 어렵다.
- 숫자 경쟁(`9999`, `99999`)은 맥락 문제를 해결하지 못하고 다음 사람에게 더 큰 숫자를 쓰게 만든다.

## 운영 기준
- 층 값을 드롭다운·헤더·모달·토스트 같은 몇 단계로 정한 디자인 토큰(CSS 변수)으로 관리한다.
- 컴포넌트 루트에 `isolation: isolate`를 주면 다른 시각 효과 없이 맥락 경계만 명시할 수 있다.
- 모달·팝오버처럼 항상 맨 위여야 하는 요소는 DOM 위치를 루트 가까이로 옮겨 조상의 맥락에서 벗어나게 한다. 최상위 레이어에 올라가는 요소(전체 화면, 팝오버)는 그 자체로 맥락을 만든다.

## diagram
flowchart TD
  R[html 루트 맥락] --> A1[article 1: z-index 5]
  R --> A2[article 2: z-index 2]
  R --> A3[article 3: z-index 4 맥락]
  A3 --> S4[section: z-index 6, 실제 순서 4-6]
  A3 --> S5[section: z-index 1, 실제 순서 4-1]

## practice
- 겹침 문제가 생기면 `z-index` 숫자를 올리기 전에 개발자 도구로 조상 중 맥락을 만드는 요소부터 찾는다.
- 층 값은 `--z-dropdown`, `--z-modal`처럼 이름 있는 변수로 정해 두고 임의 숫자를 쓰지 않는다.
- 카드에 호버 효과로 `transform`을 넣을 때, 카드 안 툴팁이 옆 카드 밑에 깔리지 않는지 확인한다.
- 고정 헤더는 `position: sticky; top: 0`으로 만들고, 스크롤 조상의 `overflow` 설정을 함께 확인한다.

## interview
- **Q. `z-index: 9999`를 줬는데 위로 안 올라오는 이유는요?**
  - `z-index`는 같은 쌓임 맥락의 형제끼리만 비교된다. 조상이 낮은 층의 맥락을 만들고 있으면 그 안에서만 순서가 정해져 바깥 요소를 넘을 수 없다.
- **Q. 쌓임 맥락은 언제 생기나요?**
  - `relative`·`absolute`에 `z-index`를 숫자로 줄 때, `fixed`·`sticky`일 때, `opacity`가 1 미만이거나 `transform`·`filter`가 있을 때, `isolation: isolate`일 때 등이다.
- **Q. `absolute`는 무엇을 기준으로 놓이나요?**
  - `position`이 `static`이 아닌 가장 가까운 조상을 기준으로 놓이고, 흐름에서 빠져 자리를 차지하지 않는다.

## example

```css
/* 카드 목록: 호버 때 살짝 키우는 transform이 쌓임 맥락을 만든다 */
.card {
  position: relative; /* 안쪽 absolute 배지의 기준 */
}
.card:hover {
  transform: scale(1.02); /* 이 순간 .card가 쌓임 맥락이 된다 */
}
.card .badge {
  position: absolute;
  top: 8px;
  right: 8px;
}
.card .tooltip {
  position: absolute;
  z-index: 100; /* .card 맥락 안에서만 의미가 있다 */
}

/* 경계를 명시하고 싶을 때: 시각 효과 없이 맥락만 만든다 */
.card-list {
  isolation: isolate;
}

/* 층 값은 이름 있는 변수로 관리한다 */
:root {
  --z-header: 10;
  --z-dropdown: 20;
  --z-modal: 30;
}
.site-header {
  position: sticky; /* 항상 쌓임 맥락을 만든다 */
  top: 0;
  z-index: var(--z-header);
}
.modal-backdrop {
  position: fixed; /* 조상에 transform이 있으면 화면 고정이 깨진다 */
  inset: 0;
  z-index: var(--z-modal);
}
```
