---
name: 예외 처리 (try·catch·throw)
category: javascript
difficulty: BEGINNER
reference: https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Control_flow_and_error_handling
---

## summary

`try...catch`는 실패할 수 있는 코드를 시도하고, 예외가 던져지면 catch 블록에서 처리하게 하는 문법이다. `throw`로 예외를 직접 던지고, `finally`로 성공·실패와 상관없이 정리 코드를 실행한다.

## body

## 핵심
- `throw 식;`으로 예외를 던진다. 문자열·숫자·객체 등 거의 어떤 값이든 던질 수 있지만, 보통은 `throw new Error("메시지")`처럼 Error 객체를 던지는 편이 좋다.
- try 블록 안의 문장(또는 그 안에서 부른 함수)이 예외를 던지면 남은 문장은 건너뛰고 곧바로 catch 블록으로 넘어간다. 예외가 없으면 catch 블록은 실행되지 않는다.
- `catch (e)`의 `e`에는 throw로 던진 값이 담기고, 이 식별자는 catch 블록이 실행되는 동안에만 존재한다.
- finally 블록은 예외가 났든 안 났든 try·catch 다음, try 문 뒤의 코드보다 먼저 실행된다. 열어 둔 자원을 닫는 데 쓴다.
- Error 객체의 `name`은 오류의 종류(`Error` 등)를, `message`는 짧은 설명을 준다.

## 주의
- finally 블록에서 `return`하면 그 값이 try·catch의 return을 덮어쓰고, catch에서 다시 던진 예외도 사라진다. finally에는 정리 코드만 두기를 권한다.
- catch에서 오류를 기록할 때는 `console.log` 대신 `console.error`를 쓰는 편이 디버깅에 좋다. 오류 형식으로 표시되고 페이지의 오류 메시지 목록에 들어간다.
- async 함수에서 `await`한 작업의 실패를 try...catch로 받는 방법(예제의 `loadNickname`)은 async/await와 Promise 카드에서 자세히 다룬다.

## summary-beginner

예외 처리는 "일단 해 보고, 안 되면 이렇게 하자"를 미리 정해 두는 방법이에요. 위험한 일은 try에, 실패했을 때 할 일은 catch에, 어떤 경우든 마지막에 할 정리는 finally에 써요.

## summary-junior

`throw new Error(msg)`로 던진 예외는 감싸고 있는 `try...catch`의 catch 블록이 `catch (e)`로 받는다. `finally`는 예외 여부와 상관없이 try·catch 뒤, 다음 문장 전에 실행된다.

## summary-senior

예외는 오류를 반환값이 아닌 별도 흐름으로 보내, 호출한 함수를 거슬러 올라가 한곳에서 처리하게 한다. 대신 어떤 값이든 던질 수 있어 catch가 받을 값의 모양이 정해져 있지 않고, finally의 return은 결과와 예외를 덮어쓸 수 있다.

## body-beginner

요리를 한다고 생각해 보세요. "레시피대로 볶아 본다(try). 태우면 배달을 시킨다(catch). 성공하든 실패하든 가스 불은 끈다(finally)." 예외 처리는 이렇게 실패했을 때의 계획을 코드에 미리 적어 두는 거예요.

`throw`는 "더 못 하겠어요!" 하고 손을 드는 일이에요. 함수가 잘못된 값을 받았을 때 `throw new Error("잘못된 월 번호")`처럼 이유를 적어 던지면, 바깥의 catch가 그 쪽지를 받아 `e.message`로 읽을 수 있어요.

## 용어
- 예외: 프로그램이 정상적으로 이어 갈 수 없을 때 던져지는 신호
- throw: 예외를 직접 던지는 문장
- try 블록: 실패할 수도 있는 코드를 넣는 곳
- catch 블록: 예외가 났을 때 실행할 코드를 넣는 곳
- finally 블록: 성공·실패와 상관없이 마지막에 실행할 코드를 넣는 곳
- Error 객체: 오류의 종류(`name`)와 설명(`message`)을 담는 객체

## 언제 보게 되나
서버 응답을 해석하거나 값을 저장하는 코드가 `try { ... } catch (e) { ... }`로 감싸여 있는 것을 보게 돼요. 입력이 잘못됐을 때 `throw`로 바로 멈추는 함수도 자주 만나요.

## body-junior

## 핵심
- `throw`는 어떤 식이든 던질 수 있다. 다만 catch가 내가 던진 예외와 시스템 예외를 구분하지 않고 받는다면, `name`·`message`를 쓸 수 있게 `Error` 생성자로 만들어 던지기를 권한다.
- catch 블록 하나가 try 블록에서 나는 모든 예외를 받는다.
- try...catch는 중첩할 수 있다. 안쪽 try에 catch가 없으면 finally가 반드시 있어야 하고, 그 예외는 바깥 try...catch의 catch가 받는다.

## 순서
1. try 블록의 문장을 차례로 실행한다.
2. 어느 문장이 예외를 던지면 그 뒤 문장은 건너뛰고 catch 블록으로 간다.
3. catch 블록은 던진 값을 식별자로 받아 처리한다. 예외가 없었다면 catch는 건너뛴다.
4. finally 블록이 실행된다. 예외를 처리한 catch가 없어도 실행된다.
5. 그다음 try 문 뒤의 코드가 실행된다.

finally가 try 문 뒤 코드보다 먼저 실행되기 때문에, 예외 때문에 스크립트가 실패하기 직전에도 파일 닫기 같은 정리를 끝낼 수 있다.

## 주의
- finally에서 `return false`를 하면 catch의 `return true`나 catch에서 다시 던진 예외가 덮어써진다. 결과는 try·catch에서 정하고 finally에는 정리만 둔다.
- catch에서 로그를 남길 때는 `console.error`를 쓰는 편이 좋다.

## body-senior

## 설계 의도
JavaScript는 던질 값의 타입을 제한하지 않는다. 그래서 문자열이나 숫자를 던지는 것도 문법상 가능하지만, 받는 쪽은 무엇이 올지 알 수 없다. 문서가 이 용도로 만든 예외 타입(ECMAScript 예외, `DOMException`)이나 `Error` 생성자를 쓰라고 하는 이유다. Error 객체라면 catch에서 `name`으로 종류를, `message`로 설명을 꺼낼 수 있다.

## 다른 선택지
- 중첩 try: 안쪽 try에는 catch 없이 finally만 두어 자원 정리를 가까이 하고, 처리는 바깥 catch 한곳에 맡길 수 있다.
- finally를 이용한 정리: 예외가 나도 열어 둔 자원이 남지 않게 해서 스크립트가 덜 망가진 상태로 실패하게 한다.

## 위험
finally 블록의 return은 try·catch의 return뿐 아니라 catch에서 다시 던진 예외까지 덮어쓴다. 그러면 바깥의 catch는 아예 실행되지 않고, 오류가 났다는 사실이 호출한 쪽에 전달되지 않는다. finally 안에서는 값을 반환하지 않는 편이 안전하다.

## example

```js
function getMonthName(mo) {
  const months = ["Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
  const name = months[mo - 1];
  if (!name) {
    throw new Error("Invalid month code"); // 잘못된 값이면 직접 던진다
  }
  return name;
}

function monthLabel(mo) {
  try {
    return getMonthName(mo);
  } catch (e) {
    console.error(e.name, e.message); // Error Invalid month code
    return "unknown";
  } finally {
    console.log("monthLabel 끝:", mo); // 성공해도 실패해도 실행된다
  }
}

console.log(monthLabel(3)); // Mar
console.log(monthLabel(13)); // unknown

// finally의 return은 catch의 return을 덮어쓴다
function f() {
  try {
    throw new Error("bogus");
  } catch (e) {
    return true;
  } finally {
    return false;
  }
}
console.log(f()); // false

// async 함수에서는 await의 실패도 catch가 받는다
async function loadNickname(fetchUser) {
  try {
    const user = await fetchUser();
    return user.nickname;
  } catch (e) {
    console.error("불러오기 실패:", e.message);
    return "손님";
  }
}

loadNickname(() => Promise.reject(new Error("network"))).then(console.log); // 손님
loadNickname(async () => ({ nickname: "민지" })).then(console.log); // 민지
```
