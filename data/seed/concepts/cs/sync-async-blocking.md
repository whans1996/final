---
name: 동기·비동기와 블로킹·논블로킹
category: cs
difficulty: JUNIOR
reference: https://nodejs.org/learn/asynchronous-work/overview-of-blocking-vs-non-blocking
ncs: 2001020232_23v5
prereq: 프로세스와 스레드, async/await와 Promise
---

## summary

블로킹은 파일·네트워크 같은 작업이 끝날 때까지 호출한 실행 흐름이 멈춰 다른 일을 못 하는 것이고, 논블로킹은 작업을 맡겨 두고 바로 다음 코드로 넘어가는 것이다. 동기 API는 결과를 반환값으로 받고, 비동기 API는 결과를 콜백·Promise로 나중에 받는다.

## body

## 핵심
- 두 쌍의 말은 보는 곳이 다르다. 동기·비동기는 결과를 언제 어떻게 받느냐, 블로킹·논블로킹은 기다리는 동안 호출한 쪽이 멈춰 있느냐를 말한다.
- Node.js 문서는 블로킹을 JavaScript가 아닌 작업(I/O 등)이 끝날 때까지 Node.js 프로세스의 나머지 JavaScript 실행이 기다려야 하는 상황으로 설명한다. 이벤트 루프가 그동안 다른 JavaScript를 돌리지 못하기 때문이다.
- Node.js 표준 라이브러리에서 이름이 `Sync`로 끝나는 메서드(`fs.readFileSync`)는 동기·블로킹이고, 콜백이나 Promise를 받는 메서드(`fs.readFile`)는 비동기·논블로킹이다.
- 계산이 무거워 느린 JavaScript는 보통 블로킹이라 부르지 않는다. 다만 그 계산이 도는 동안에도 같은 스레드의 다른 코드는 실행되지 못한다.

## 주의
- 비동기 함수를 부른 뒤 결과를 기다리지 않고 바로 다음 동기 코드가 그 결과에 기대면 순서가 어긋난다. 결과에 의존하는 일은 콜백 안이나 `await` 뒤에 둔다.
- 요청을 처리하는 서버에서 동기·블로킹 API를 쓰면 그동안 다른 요청을 처리할 수 없다.

## summary-beginner

블로킹은 라면 물이 끓을 때까지 냄비 앞에서 아무것도 안 하고 서 있는 것이고, 논블로킹은 불을 켜 두고 그동안 다른 재료를 써는 거예요. 끓었다는 소리(콜백)를 듣고 돌아오면 비동기 방식이에요.

## summary-junior

`fs.readFileSync`는 결과를 반환값으로 주며 끝날 때까지 스레드를 붙잡고, `fs.readFile(path, cb)`·`await fs.promises.readFile`은 I/O를 맡기고 바로 반환한 뒤 결과를 콜백·Promise로 준다. 그동안 이벤트 루프는 다른 요청을 처리한다.

## summary-senior

논블로킹 I/O의 이득은 대기 시간 동안 같은 스레드가 다른 일을 하는 데서 나온다. 그래서 처리량은 늘지만 결과 순서를 코드가 직접 이어야 하고, CPU를 오래 쓰는 계산은 이 모델의 이득을 받지 못한다.

## body-beginner

라면을 끓인다고 해 봐요. 물을 올리고 끓을 때까지 냄비만 바라보고 서 있으면 그동안 아무것도 못 해요. 이게 **블로킹**이에요. 불을 켜 두고 그사이 파를 썰다가 끓는 소리가 나면 돌아오는 건 **논블로킹**이에요.

프로그램도 같아요. 파일을 읽거나 다른 서버에 요청을 보내면 결과가 올 때까지 시간이 걸려요. 그 시간에 멈춰 있으면 다른 사용자의 요청까지 같이 밀려요. 그래서 "다 되면 알려 줘"라고 맡겨 두고 다른 일을 하는 방식을 써요.

## 용어
- **동기**: 함수를 부르면 결과가 나올 때까지 기다렸다가 결과를 바로 돌려받는 방식이에요.
- **비동기**: 함수를 부르면 바로 돌아오고, 결과는 나중에 따로 받는 방식이에요.
- **콜백**: "다 끝나면 이걸 실행해 줘"라고 넘겨주는 함수예요.
- **I/O**: 파일 읽기·쓰기, 네트워크 요청처럼 프로그램 바깥과 데이터를 주고받는 일이에요.

## 언제 보게 되나
JavaScript의 `async`/`await`, Promise를 쓸 때, 그리고 서버가 "요청이 몰리면 느려진다"는 문제를 볼 때 만나요.

## body-junior

## 순서 비교
1. **동기·블로킹**: `const data = fs.readFileSync('/notes.md')` → 파일을 다 읽을 때까지 다음 줄로 가지 않는다 → `console.log(data)` → `moreWork()`.
2. **비동기·논블로킹**: `fs.readFile('/notes.md', cb)` → 바로 반환 → `moreWork()`가 먼저 실행 → 파일을 다 읽으면 이벤트 루프가 `cb`를 실행한다.

## 왜 이 방식인가
JavaScript는 한 스레드에서 실행된다. Node.js 문서의 예처럼 요청 하나가 50ms 걸리고 그중 45ms가 데이터베이스 I/O라면, 비동기로 처리하는 동안 그 45ms를 다른 요청에 쓸 수 있다. 블로킹 메서드를 쓰면 그 시간 내내 프로세스가 다른 JavaScript를 실행하지 못한다.

## 주의
- 블로킹과 논블로킹을 섞으면 순서가 깨진다. `fs.readFile`을 부른 뒤 바로 `fs.unlinkSync`로 같은 파일을 지우면, 읽기가 끝나기 전에 파일이 지워질 수 있다. 지우는 일을 읽기 콜백 안으로 옮긴다.
- 동기 API에서 난 오류는 `try`/`catch`로 잡지 않으면 프로세스가 죽는다. 비동기 API는 콜백의 첫 인자나 Promise 거절로 오류를 받는다.
- 자바 서블릿 서버는 보통 요청마다 스레드 하나가 블로킹으로 처리한다. 같은 말이라도 런타임의 스레드 모델에 따라 비용이 다르다.

## body-senior

## 설계 의도
Node.js는 I/O를 libuv에 맡기고 결과를 이벤트 루프 콜백으로 받는다. JavaScript를 실행하는 스레드를 늘리지 않고 대기 시간을 다른 콜백 실행으로 메우므로, 요청마다 스레드를 두지 않고도 많은 동시 요청을 다룬다. 대신 모든 코드가 이벤트 루프를 오래 붙잡지 않아야 한다는 규율이 따라온다.

## 다른 선택지와 기준
- **스레드를 늘려 블로킹 코드 유지**: 요청마다 스레드를 주는 모델은 코드가 위에서 아래로 읽혀 단순하지만, 동시 요청 수만큼 스레드와 메모리가 필요하다.
- **논블로킹·비동기 모델**: 스레드 수는 적게 유지되지만 순서를 콜백·Promise로 이어야 하고, 블로킹 호출 하나가 전체를 멈출 수 있다.
- 기준은 작업 성격이다. 대기가 대부분인 I/O 작업은 논블로킹의 이득이 크고, CPU 계산이 대부분이면 이벤트 루프 밖(워커 스레드·별도 프로세스)으로 빼는 방법을 검토한다.

## 위험
- 논블로킹 서버에 동기 메서드 하나(`readFileSync`, 무거운 반복문)가 섞이면 그동안 모든 요청이 멈춘다. 요청 처리 경로에서는 `Sync` 메서드를 쓰지 않는 편이 좋다.

## diagram
sequenceDiagram
participant J as 자바스크립트 코드
participant L as 이벤트 루프
participant U as I/O 처리(libuv)
J->>U: readFile 요청 후 바로 반환
J->>J: moreWork 실행
U-->>L: 읽기 끝남
L->>J: 콜백 실행 (결과 전달)

## practice
- Express·Nest 같은 Node 서버의 요청 처리 코드에서는 `fs.promises`나 콜백 API를 쓰고 `Sync` 메서드는 시작 시 설정 읽기 정도로만 쓴다.
- 결과에 의존하는 다음 작업은 `await` 뒤나 콜백 안에 둔다.
- 프런트엔드에서 API를 부를 때도 결과를 기다리는 동안 화면이 멈추지 않게 비동기로 부르고, 로딩 상태를 보여 준다.

## interview
- **Q. 동기·비동기와 블로킹·논블로킹은 무엇이 다른가요?**
  - 동기·비동기는 결과를 받는 방식(바로 반환 대 나중에 콜백·Promise), 블로킹·논블로킹은 기다리는 동안 호출한 쪽이 멈추느냐를 말한다.
- **Q. Node.js는 스레드 하나로 어떻게 여러 요청을 처리하나요?**
  - I/O를 논블로킹으로 맡기고 기다리는 동안 다른 요청의 JavaScript를 실행한다. 끝난 I/O는 이벤트 루프가 콜백으로 이어 준다.
- **Q. 이벤트 루프를 막는 코드는 어떤 것인가요?**
  - `readFileSync` 같은 동기 I/O와 오래 걸리는 계산이다. 그동안 다른 JavaScript가 실행되지 못한다.

## example

```js
import fs from 'node:fs';

// 1) 동기·블로킹: 다 읽을 때까지 다음 줄로 가지 않는다
const text = fs.readFileSync('notes.md', 'utf8');
console.log('동기 결과 길이', text.length);
console.log('A');                       // 읽기가 끝난 뒤 출력

// 2) 비동기·논블로킹(콜백): 맡겨 두고 바로 다음 줄로
fs.readFile('notes.md', 'utf8', (err, data) => {
  if (err) return console.error(err);
  console.log('콜백 결과 길이', data.length);   // 나중에 출력
});
console.log('B');                       // 콜백보다 먼저 출력

// 3) 비동기(Promise + await): 이 함수 안에서는 기다리지만 이벤트 루프는 멈추지 않는다
async function readThenDelete() {
  const data = await fs.promises.readFile('copy.md', 'utf8');
  console.log('await 결과 길이', data.length);
  await fs.promises.unlink('copy.md');  // 읽기가 끝난 뒤에 지운다
}
readThenDelete();
console.log('C');                       // readThenDelete의 결과보다 먼저 출력
```
