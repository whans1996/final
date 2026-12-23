---
name: 예외 처리 (try·catch·throw)
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Control_flow_and_error_handling
---

## summary

예외 처리는 정상 흐름을 이어 갈 수 없을 때 `throw`로 신호를 보내고, 그 신호를 `try...catch`로 받아 대신할 동작을 정하는 문법이다. `finally`에는 성공·실패와 관계없이 꼭 해야 하는 정리를 둔다.

## body

## 핵심
- 예외가 던져지면 그 자리에서 실행이 멈추고, 호출한 함수들을 거슬러 올라가며 가장 가까운 `catch`를 찾는다. 끝까지 못 찾으면 잡히지 않은 오류로 프로그램 실행이 중단된다.
- `try` 블록 안에서 직접 던진 예외뿐 아니라, 그 안에서 부른 함수가 던진 예외도 같은 `catch`가 받는다.
- `catch (e)`의 `e`는 던진 값 그대로다. 이 이름은 catch 블록 안에서만 쓸 수 있고, 값이 필요 없으면 `catch { ... }`처럼 괄호를 생략할 수 있다.
- `finally`는 try가 정상으로 끝나든, catch가 실행되든, catch가 다시 던지든 try 문을 떠나기 전에 실행된다.
- 문법상 문자열·숫자도 던질 수 있지만, `name`·`message`를 읽을 수 있도록 `Error`(또는 이를 상속한 클래스) 객체를 던지기를 권한다.

## 주의
- `finally` 안에서 `return`하면 앞에서 정한 반환값과 진행 중이던 예외가 모두 사라진다. finally에는 상태 되돌리기 같은 정리만 두는 편이 좋다.
- catch에서 모든 예외를 삼키고 아무 일도 하지 않으면 원인을 찾기 어려워진다. 처리할 수 있는 종류만 처리하고 나머지는 다시 던지기를 권한다.

## summary-beginner

예외 처리는 "해 보다가 문제가 생기면 이렇게 하자"를 미리 적어 두는 거예요. 시도는 try, 문제가 생겼을 때 할 일은 catch, 무슨 일이 있어도 마지막에 할 일은 finally에 적어요.

## summary-junior

`throw new Error(msg)`로 던진 예외는 실행 중인 함수들을 거슬러 올라가 가장 가까운 `catch (e)`가 받는다. `instanceof`로 종류를 가려 처리하고 모르는 예외는 다시 던지며, 정리는 `finally`에 둔다.

## summary-senior

예외는 실패를 반환값과 분리된 경로로 보내, 여러 단계 위의 호출자가 한곳에서 처리하게 한다. 그 대신 던질 값의 타입이 강제되지 않아 받는 쪽이 모양을 검사해야 하고, 잘못 둔 catch·finally는 실패 사실 자체를 지울 수 있다.

## body-beginner

퀴즈를 푸는 화면을 떠올려 보세요. 사용자가 보기 번호 칸에 "5"를 적어 제출했어요. 보기는 1번부터 4번까지뿐이라 이 답은 처리할 수 없어요. 이럴 때 코드는 `throw`로 "이 값으로는 못 해요!" 하고 손을 들어요. 그러면 하던 일을 멈추고, 그 신호를 받아 줄 catch를 찾아가요.

catch는 신호를 받아서 "보기를 다시 골라 주세요" 같은 안내를 보여 줘요. 그리고 finally는 결과와 상관없이 "제출 중" 표시를 끄는 일을 맡아요. 성공했든 실패했든 버튼이 계속 잠겨 있으면 안 되니까요.

신호를 던질 때는 `new Error("이유")`처럼 이유를 적어 두면, 받는 쪽에서 `e.message`로 그 이유를 읽을 수 있어요.

## 용어
- 예외: 정상적으로 계속할 수 없다는 신호예요
- throw: 그 신호를 직접 보내는 문장이에요
- try 블록: 문제가 생길 수 있는 코드를 넣는 칸이에요
- catch 블록: 신호를 받았을 때 실행할 코드를 넣는 칸이에요
- finally 블록: 성공이든 실패든 마지막에 꼭 실행할 코드를 넣는 칸이에요
- Error 객체: 오류 종류(`name`)와 설명(`message`)을 담은 값이에요

## 언제 보게 되나
서버에서 받은 데이터를 해석하거나 입력값을 검사하는 함수에서 `try { ... } catch (e) { ... }`를 보게 돼요. 로딩 표시를 끄는 코드가 finally에 들어 있는 경우도 있어요.

## body-junior

## 핵심
- 처리하고 싶은 예외를 구분하려면 `Error`를 상속한 클래스(예제의 `ValidationError`)를 만들고 catch 안에서 `e instanceof ValidationError`로 가른다. 상속할 때 `this.name`을 바꿔 두면 로그에서 종류가 보인다.
- 구분하지 못한 예외는 `throw e;`로 다시 던진다. 그래야 네트워크 오류 같은 다른 문제가 "잘못된 입력"으로 둔갑하지 않는다.
- try 블록에 catch 없이 finally만 붙일 수도 있다. 이때 예외는 finally를 실행한 뒤 바깥으로 그대로 퍼진다.
- async 함수 안에서는 `await`한 Promise가 거부될 때 그 이유가 그 줄에서 던져진 것처럼 동작하므로 같은 try...catch로 받는다.

## 순서
1. try 블록을 위에서부터 실행한다.
2. 예외가 나면 남은 문장을 건너뛰고 catch로 간다. 예외가 없으면 catch를 건너뛴다.
3. catch가 끝나거나 catch에서 다시 던지더라도, try 문을 떠나기 전에 finally가 실행된다.
4. 예외가 남아 있으면 바깥 호출자로 올라가고, 없으면 try 문 다음 문장으로 이어진다.

3번 때문에 예제의 `submitAnswer`는 어떤 경로로 끝나든 `ui.submitting`이 `false`로 돌아온다.

## 주의
- 예제의 `saveDraft`처럼 finally에서 return하면 던져진 예외가 사라지고 호출자는 성공한 줄 안다.
- 오류를 남길 때는 `console.error`를 쓰는 편이 좋다. 개발자 도구와 터미널에서 오류 출력으로 따로 구분된다.

## body-senior

## 설계 의도
예외는 실패를 처리할 위치를 실패가 난 위치와 떼어 놓는다. 입력 검사 함수(`parseAnswer`)는 "무엇이 잘못됐는지"만 알리고, 화면을 다루는 함수(`submitAnswer`)가 "사용자에게 무엇을 보여 줄지"를 정한다. 반환값으로 오류를 돌려주는 방식이라면 중간의 모든 함수가 결과를 확인하고 넘겨야 한다.

## 대가
JavaScript는 던지는 값의 타입을 제한하지 않으므로 catch 쪽에서는 받은 값이 `Error`라는 보장이 없다. 그래서 `e.message`를 바로 읽기 전에 `instanceof`로 확인하는 편이 안전하다. 또 함수 시그니처만 봐서는 어떤 예외가 나올지 알 수 없어, 던지는 쪽의 문서나 클래스 이름이 계약 역할을 한다.

## 다른 선택지
- 결과 객체 반환: 실패가 흔한 정상 경로(검색 결과 없음 등)라면 `{ ok: false, reason }`처럼 값으로 돌려주는 편이 흐름을 읽기 쉽다.
- 경계에서 한 번만 잡기: 깊은 곳마다 catch를 두는 대신 요청 처리나 화면 단위처럼 바깥 경계에서 한 번 잡아 기록하고 안내한다.

## 위험
finally의 return이나 빈 catch는 실패를 성공처럼 보이게 만든다. 예제의 `saveDraft`는 저장에 실패했는데도 "ok"를 돌려준다. 이런 코드는 테스트에서 실패가 드러나지 않으므로 리뷰할 때 따로 찾아보는 편이 좋다.

## example

```js
class ValidationError extends Error {
  constructor(field, message) {
    super(message);
    this.name = "ValidationError";
    this.field = field;
  }
}

// 퀴즈 보기 번호 검사: 잘못된 값이면 직접 던진다
function parseAnswer(raw) {
  const choice = Number(raw);
  if (!Number.isInteger(choice) || choice < 1 || choice > 4) {
    throw new ValidationError("choice", `보기 번호는 1~4만 됩니다: ${raw}`);
  }
  return choice;
}

const ui = { submitting: false };

function submitAnswer(raw) {
  ui.submitting = true;
  try {
    return `${parseAnswer(raw)}번 제출`;
  } catch (e) {
    if (e instanceof ValidationError) {
      console.error(e.name, e.field, e.message);
      return "보기를 다시 골라 주세요";
    }
    throw e; // 모르는 예외는 호출자에게 넘긴다
  } finally {
    ui.submitting = false; // 어떤 경로든 실행된다
  }
}

console.log(submitAnswer("2"), ui.submitting); // 2번 제출 false
console.log(submitAnswer("5"), ui.submitting); // 보기를 다시 골라 주세요 false

// 위험: finally의 return이 예외를 지운다
function saveDraft() {
  try {
    throw new Error("저장 실패");
  } finally {
    return "ok";
  }
}
console.log(saveDraft()); // ok

// async 함수에서는 await한 Promise의 거부도 catch가 받는다
async function loadReviewCount(fetchPlan) {
  try {
    const plan = await fetchPlan();
    return plan.items.length;
  } catch (e) {
    console.error("복습 계획 불러오기 실패:", e.message);
    return 0;
  }
}
loadReviewCount(() => Promise.reject(new Error("network"))).then(console.log); // 0
loadReviewCount(async () => ({ items: ["클로저", "이벤트 루프"] })).then(console.log); // 2
```
