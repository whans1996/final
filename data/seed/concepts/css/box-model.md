---
name: 박스 모델과 box-sizing
category: css
difficulty: BEGINNER
reference: https://developer.mozilla.org/ko/docs/Web/CSS/Reference/Properties/box-sizing
prereq: 브라우저 렌더링 과정
---

## summary

브라우저는 모든 요소를 안쪽부터 콘텐츠, 안쪽 여백(padding), 테두리(border), 바깥 여백(margin)이 겹겹이 싸인 상자로 그린다. `box-sizing`은 `width`·`height`가 이 중 어디까지를 가리키는지 정하는 속성이다.

## body

## 핵심
- 기본값 `content-box`에서 `width`는 콘텐츠 영역만 가리킨다. 화면에 보이는 너비는 `width + 좌우 padding + 좌우 border`다.
- `border-box`로 바꾸면 `width`가 테두리 바깥선까지의 너비가 된다. padding과 border를 늘리면 그만큼 콘텐츠 영역이 줄어든다.
- margin은 두 값 어느 쪽이든 너비에 들어가지 않는다. 상자 바깥에서 이웃과의 거리를 만든다.
- 일반 흐름에서 위아래로 맞닿은 블록의 세로 margin은 더해지지 않고 큰 쪽 하나로 합쳐진다(마진 상쇄). flex·grid 항목에서는 합쳐지지 않는다.
- `box-sizing`은 상속되지 않는다. 그래서 전체에 적용하려면 `*, *::before, *::after` 선택자에 직접 건다.

## 주의
- `width: 100%`에 padding을 준 입력 칸이 부모 밖으로 삐져나오면 대개 `content-box` 계산 때문이다.
- `span` 같은 인라인 요소에는 `width`·`height`가 먹지 않고, 세로 padding은 줄 높이를 밀어내지 않는다.

## summary-beginner

요소 하나하나는 택배 상자예요. 물건(콘텐츠)을 뽁뽁이(padding)로 감싸고, 상자 벽(border)을 두르고, 옆 상자와 간격(margin)을 둬요. `box-sizing`은 "상자 크기 30cm"가 물건만 잰 건지, 벽까지 잰 건지를 정해요.

## summary-junior

`content-box`는 `width`에 콘텐츠만, `border-box`는 padding과 border까지 넣어 계산한다. margin은 항상 밖이다. 퍼센트 너비와 padding을 같이 쓰는 화면에서는 `border-box`를 전역으로 걸어 두는 편이 계산이 맞는다.

## summary-senior

`border-box`는 "바깥 크기를 정하고 안을 나눈다"는 디자인 쪽 사고와 맞는 모델이라 사실상 표준 초기화가 되었다. 전역 초기화는 `content-box`를 가정한 외부 위젯과 충돌할 수 있으므로 상속 방식으로 빠져나갈 길을 남겨 둔다.

## body-beginner

택배 상자를 떠올려 볼게요. 가운데에 보낼 물건이 있고(콘텐츠), 물건이 다치지 않게 뽁뽁이를 채워요(padding). 그 바깥이 상자 벽이고(border), 다른 상자와 붙지 않게 띄워 두는 간격이 있어요(margin). 웹 화면의 버튼, 카드, 입력 칸도 전부 이렇게 네 겹으로 된 상자예요.

헷갈리는 건 "이 상자 너비가 300px"이라고 할 때 어디를 잰 거냐는 거예요. CSS의 기본 규칙(`content-box`)은 물건만 잰 크기라서, 뽁뽁이와 벽을 더하면 실제 상자는 더 커져요. `border-box`로 바꾸면 벽 바깥까지 잰 크기가 되어서, 적어 둔 숫자와 눈에 보이는 크기가 같아져요. 대신 뽁뽁이를 두껍게 넣으면 물건 자리가 좁아지죠.

간격(margin)은 어느 쪽 규칙이든 상자 크기에 들어가지 않아요. 상자 바깥의 빈 땅이에요.

## 용어
- 콘텐츠: 글자나 이미지처럼 실제 내용이 들어가는 가운데 영역이에요
- padding(안쪽 여백): 콘텐츠와 테두리 사이의 빈 공간이에요. 배경색이 칠해져요
- border(테두리): 상자를 두르는 선이에요
- margin(바깥 여백): 이웃 요소와 띄우는 공간이에요. 배경색이 칠해지지 않아요
- `box-sizing`: 너비·높이를 어디까지 재는지 정하는 속성이에요

## 언제 보게 되나
AI가 만든 CSS 파일 맨 위에 `* { box-sizing: border-box; }` 같은 줄이 있다면 바로 이 이야기예요. 왜이코드 프론트엔드는 Tailwind의 기본 스타일이 같은 일을 해 주어서 이 줄을 직접 쓰지 않아요.

## body-junior

## 순서 (예제 `QuizAnswerBox`)
1. `.quiz-card`는 `width: 360px`이고 기본값 `content-box`라 콘텐츠 영역이 정확히 360px이다. 여기에 padding 16px과 border 1px이 바깥으로 붙는다.
2. 두 입력 칸 모두 `width: 100%`라 부모 콘텐츠 영역 360px을 기준으로 한다.
3. `.answer.old`는 `content-box`라 360px에 좌우 padding 24px과 테두리 2px이 더해져 386px로 보인다. 카드 콘텐츠 영역보다 26px 넓어 오른쪽으로 삐져나온다.
4. 아래 `.answer`는 `border-box`라 테두리까지 합쳐 360px에 맞는다. 글자가 들어갈 자리는 360 - 24 - 2 = 334px로 줄어든다.
5. 입력 칸 사이의 `margin-top`은 어느 쪽에서도 너비 계산에 끼지 않는다.

## 핵심
- `min-width`·`max-width`도 같은 `box-sizing` 기준으로 계산된다.
- `border-box`라도 padding과 border를 합친 값이 `width`를 넘으면, 콘텐츠 영역이 0에서 더 줄지 못해 상자가 적어 둔 `width`보다 커진다.
- 개발자 도구의 요소 패널에 있는 박스 그림에서 네 겹의 실제 값을 바로 확인할 수 있다.

## 주의
- 마진 상쇄 때문에 위 요소의 아래 margin 24px과 아래 요소의 위 margin 16px 사이가 40px이 아니라 24px이 된다. 부모에 padding이나 border가 없으면 자식 margin이 부모 밖으로 새어 나가기도 한다.

## body-senior

## 설계 의도
`content-box`는 초기 CSS 명세가 고른 모델이라 지금도 초기값이다. 하지만 화면을 짜는 사람은 보통 "카드 하나가 화면의 절반"처럼 바깥 크기를 먼저 정하고 안쪽을 나눈다. `border-box`는 이 사고방식과 맞아서, `width: 50%` 같은 퍼센트 너비에 고정 padding을 더해도 합계가 어긋나지 않는다. Tailwind의 기본 스타일, 대부분의 초기화 CSS가 전역 `border-box`를 넣는 이유다.

## 대가
전역으로 바꾸면 콘텐츠 영역 크기가 padding에 따라 달라진다. 정해진 크기의 이미지나 캔버스를 넣는 상자에서는 콘텐츠 크기를 기준으로 생각해야 해서 오히려 계산이 늘 수 있다.

## 다른 선택지
- 초기값을 두고 `calc(100% - 26px)`처럼 매번 빼는 방법도 있지만, padding을 바꿀 때마다 숫자를 같이 고쳐야 한다.
- `html { box-sizing: border-box; }`를 두고 나머지는 `box-sizing: inherit`로 받게 하면, 외부 위젯의 바깥 요소 하나만 `content-box`로 되돌려 그 안 전체를 옛 방식으로 둘 수 있다.

## 위험
`content-box`를 가정하고 픽셀 단위로 맞춘 외부 위젯(지도, 결제 창, 오래된 달력 라이브러리)을 들일 때, 전역 `*` 초기화가 그 안까지 바꿔 버튼이 밀리거나 줄바꿈이 생길 수 있다. 화면이 어긋나면 개발자 도구에서 해당 요소의 `box-sizing` 계산값부터 확인한다.

## example

```vue
<!-- QuizAnswerBox.vue: 퀴즈 화면의 서술형 답 입력 칸 -->
<template>
  <section class="quiz-card">
    <h2 class="question">클로저가 바깥 변수를 기억하는 이유는?</h2>
    <textarea class="answer old" placeholder="content-box: 카드 밖으로 삐져나와요" />
    <textarea class="answer" placeholder="border-box: 카드 안에 딱 맞아요" />
  </section>
</template>

<style scoped>
.quiz-card {
  width: 360px; /* content-box(기본값): 콘텐츠 영역 = 360px */
  padding: 16px;
  border: 1px solid #e5e5e5;
}

.answer {
  display: block;
  width: 100%; /* 부모 콘텐츠 영역 360px 기준 */
  padding: 12px;
  border: 1px solid #111111;
  margin-top: 12px; /* 너비 계산에 들어가지 않는다 */
  box-sizing: border-box; /* 보이는 너비 360px */
}

.answer.old {
  box-sizing: content-box; /* 보이는 너비 360 + 24 + 2 = 386px */
}

/*
 * 앱 전체에 한 번 두는 초기화는 전역 CSS 파일에 쓴다 (scoped 밖)
 * *, *::before, *::after { box-sizing: border-box; }
 */
</style>
```
