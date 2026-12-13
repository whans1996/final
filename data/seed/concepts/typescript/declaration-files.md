---
name: 선언 파일 (.d.ts)
category: typescript
difficulty: JUNIOR
reference: https://www.typescriptlang.org/docs/handbook/declaration-files/by-example.html
prereq: 객체 타입 (interface·type 별칭), ES 모듈 (import·export)
---

## summary

선언 파일(`.d.ts`)은 이미 있는 JavaScript 라이브러리의 변수·함수·클래스 모양을 `declare`로 적어 TypeScript가 타입을 알게 하는 파일이다. 구현 없이 타입 정보만 담는다.

## body

## 핵심
- 전역 변수는 `declare var`로 적는다. 읽기 전용이면 `declare const`, 블록 범위면 `declare let`을 쓴다.
- 전역 함수는 `declare function greet(greeting: string): void;`처럼 본문 없이 시그니처만 적는다. 같은 이름으로 여러 번 적으면 오버로드가 된다.
- `myLib.makeGreeting()`처럼 점으로 접근하는 값·타입은 `declare namespace myLib { ... }`로 묶는다. 타입만 정리할 때도 namespace를 쓰고, `GreetingLib.Options`처럼 중첩할 수 있다.
- 클래스나 클래스 비슷한 객체는 `declare class`로 생성자·속성·메서드를 적는다.
- 여러 곳에서 쓰는 객체 모양은 `interface`로, 여러 타입을 합친 짧은 이름은 `type` 별칭으로 적는다.

## 주의
- 선언은 "이런 값이 있다"는 약속일 뿐 값을 만들지 않는다. 선언과 실제 라이브러리가 어긋나면 타입 검사는 통과해도 실행 중에 오류가 난다.
- 선택 속성은 `duration?: number`처럼 `?`를 붙인다. 필수 속성에 `?`를 붙이면 빠뜨린 호출을 잡지 못한다.
- import로 쓰는 라이브러리의 선언 파일 구조는 같은 문서 묶음의 Library Structures 가이드를 참고하기를 권한다.

## summary-beginner

선언 파일은 타입 정보가 없는 JavaScript 도구에 붙이는 "사용 설명서"예요. 진짜 코드는 없고 "이런 이름의 함수가 있고, 글자를 받아요" 같은 설명만 적어요.

## summary-junior

`.d.ts`에 `declare var`·`declare function`·`declare class`·`declare namespace`로 이미 있는 값의 모양을 적고, `interface`·`type`으로 옵션 객체 타입을 정의한다. 본문 없는 시그니처를 여러 개 적어 오버로드를 표현한다.

## summary-senior

선언 파일은 구현과 타입을 떼어 기존 JavaScript를 그대로 두고 타입만 덧입히는 방식이다. 대신 선언이 실제 동작과 맞는지는 컴파일러가 확인하지 못해, 정확성은 작성자가 책임진다.

## body-beginner

선언 파일은 외국 가전제품에 붙이는 한국어 설명서 스티커와 비슷해요. 기계(JavaScript 라이브러리)는 그대로 두고, "이 버튼은 전원, 이 버튼은 온도"라는 설명만 덧붙이는 거죠. `declare function greet(greeting: string): void;`라고 적으면 TypeScript는 "`greet`라는 함수가 있고, 글자 하나를 받는구나" 하고 알게 돼요. 진짜 코드는 라이브러리에 있고, 선언 파일에는 설명만 있어요. 그래서 설명이 틀리면 TypeScript는 속아 넘어가니 정확히 적어야 해요.

## 용어
- 라이브러리: 남이 만들어 둔, 가져다 쓰는 코드 묶음이에요.
- 타입: 값이 글자인지 숫자인지 같은 종류예요.
- 선언 파일: 이름이 `.d.ts`로 끝나고 타입 정보만 담은 파일이에요.
- declare: "이 값은 다른 곳에 이미 있어요"라고 TypeScript에 알리는 키워드예요.
- 전역 변수: 어디서든 이름만으로 쓸 수 있는 변수예요.
- namespace: `myLib.makeGreeting`처럼 점으로 접근하는 이름들을 묶는 상자예요.
- 시그니처: 함수 본문 없이 매개변수와 반환 타입만 적은 줄이에요.

## 언제 보나요
AI가 만든 프로젝트에서 `src/env.d.ts`나 `types/*.d.ts` 파일을 보거나, 타입 없는 스크립트를 쓸 때 "선언을 찾을 수 없다"는 오류를 고치는 코드에서 보게 돼요.

## body-junior

## 핵심
- 객체와 속성: 문서의 `myLib`처럼 전역 객체에 함수와 속성이 있으면 `declare namespace myLib { function makeGreeting(s: string): string; let numberOfGreetings: number; }`로 적는다.
- 오버로드: `getWidget(43)`은 `Widget`, `getWidget("all of them")`은 `Widget[]`를 돌려주면 `declare function getWidget`을 두 줄 적는다.
- 옵션 객체: `greet({ greeting, duration })`의 인자는 `interface GreetingSettings { greeting: string; duration?: number; color?: string }`로 적는다.
- 여러 형태 허용: 문자열·문자열을 돌려주는 함수·`Greeter` 인스턴스를 모두 받으면 `type GreetingLike = string | (() => string) | Greeter`로 묶는다.

## 작성 순서
1. 라이브러리 문서와 사용 예를 보고 어떤 이름이 전역에 있는지, 어떻게 부르는지 정리한다.
2. 값의 종류에 맞는 선언을 고른다: 변수는 `declare var/const/let`, 함수는 `declare function`, 점 접근 묶음은 `declare namespace`, `new`로 만드는 것은 `declare class`.
3. 인자·옵션 객체의 모양을 `interface`·`type`으로 빼고, 관련 타입은 namespace 안에 모은다.

## 왜 이 순서인가
선언은 실제 사용 코드를 설명해야 하므로, 사용 예에서 출발해야 "이렇게 부르면 이 타입이 나온다"를 빠짐없이 옮길 수 있다.

## body-senior

## 설계 의도
선언 파일은 구현과 타입 정보를 분리해, 이미 배포된 JavaScript를 고치지 않고 TypeScript 사용자에게 타입을 제공한다. 같은 이름의 `declare function`을 여러 줄 적는 것만으로 오버로드를 표현하고, namespace로 점 접근 구조를 그대로 옮기게 한 것도 기존 라이브러리의 모양을 바꾸지 않기 위해서다.

## 다른 선택지
- 객체 모양은 `interface`로, 여러 타입의 조합은 `type` 별칭으로 적는다. 확장 가능한 설정 객체에는 interface가, 유니언에는 별칭이 맞는다.
- 관련 타입이 많으면 `declare namespace GreetingLib`로 묶어 전역 이름 충돌을 줄이고, `GreetingLib.Options.Log`처럼 중첩해 정리할 수 있다.
- 값이 바뀌지 않는 전역이면 `declare var` 대신 `declare const`로 적어 재대입을 막는다.

## 위험
- 선언 파일이 실제 라이브러리 버전과 맞는지는 컴파일러가 알려 주지 못하니 라이브러리를 올릴 때 확인하는 편이 좋다.

## example

```ts
// Adapted from https://www.typescriptlang.org/docs/handbook/declaration-files/by-example.html (CC BY 4.0)
// 보통은 types/greeter-lib.d.ts 같은 파일에 선언만 따로 둔다

/** 현재 위젯 개수 (전역 변수) */
declare var foo: number;

// 전역 함수
declare function greet(greeting: string): void;

// 점으로 접근하는 객체: namespace
declare namespace myLib {
  function makeGreeting(s: string): string;
  let numberOfGreetings: number;
}

// 오버로드: 숫자면 하나, 문자열이면 배열
interface Widget {
  id: number;
}
declare function getWidget(n: number): Widget;
declare function getWidget(s: string): Widget[];

// 옵션 객체: interface와 선택 속성
interface GreetingSettings {
  greeting: string;
  duration?: number;
  color?: string;
}
declare function greet(setting: GreetingSettings): void;

// 클래스
declare class Greeter {
  constructor(greeting: string);
  greeting: string;
  showGreeting(): void;
}
// 여러 형태를 받는 인자: type 별칭
type GreetingLike = string | (() => string) | Greeter;
declare function greet(g: GreetingLike): void;

// 타입 정리용 중첩 namespace
declare namespace GreetingLib.Options {
  interface Log {
    verbose?: boolean;
  }
}

// --- 선언을 쓰는 코드. 이 예제는 한 파일이라 export를 두면 파일 전체가 모듈이 되어 위 declare가 전역이 아니게 된다 ---
function useLibrary(options: GreetingLib.Options.Log) {
  console.log("Half the number of widgets is " + foo / 2);
  greet("hello, world");
  const result = myLib.makeGreeting("hello");
  const one: Widget = getWidget(43);
  const all: Widget[] = getWidget("all of them");
  greet({ greeting: "hello world", duration: 4000 });
  greet(() => "hi");
  const g = new Greeter("hello");
  g.showGreeting();
  return { result, one, all, verbose: options.verbose };
}
```
