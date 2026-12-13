---
name: strict 모드 (noImplicitAny·strictNullChecks)
category: typescript
difficulty: BEGINNER
reference: https://www.typescriptlang.org/docs/handbook/2/basic-types.html
prereq: 기본 타입과 타입 추론
---

## summary

strict 모드는 `tsconfig.json`의 `"strict": true` 하나로 `noImplicitAny`·`strictNullChecks` 같은 엄격한 검사를 함께 켜는 설정이다. 기본값은 느슨해서, 켜야 암묵적 any와 null 처리 누락을 잡는다.

## body

## 핵심
- TypeScript는 기본적으로 느슨하다. 타입 표기가 선택이고, 가장 느슨한 타입으로 추론하며, `null`·`undefined`를 검사하지 않는다.
- `"strict": true`(CLI는 `--strict`)가 엄격 옵션을 모두 켜고, 필요하면 옵션별로 따로 끌 수 있다.
- `noImplicitAny`: 타입을 추론하지 못해 암묵적으로 `any`가 된 변수·매개변수를 오류로 알린다.
- `strictNullChecks`: 끄면 `null`·`undefined`를 어떤 타입에도 넣을 수 있고, 켜면 쓰기 전에 직접 처리해야 한다.

## 주의
- 기존 JS를 옮길 때는 느슨한 기본값으로 시작해 점점 올린다.
- `tsc`는 타입 오류가 있어도 기본적으로 JS를 내보낸다. 오류가 있을 때 출력을 막으려면 `noEmitOnError`를 쓴다.
- `any`를 쓰면 TypeScript를 쓰는 목적이 무너지기 쉬우니, strict를 켠 뒤 생긴 오류를 AI 코드처럼 `any`로 일괄 덮지 말자.

## summary-beginner

strict 모드는 TypeScript 검사를 '꼼꼼 모드'로 바꾸는 스위치예요. 켜면 "이 값은 비어 있을 수도 있어요" 같은 경고를 더 받아서 실수를 미리 막을 수 있어요.

## summary-junior

`tsconfig.json`의 `"strict": true`가 `noImplicitAny`(암묵적 any 금지)와 `strictNullChecks`(null·undefined 분리) 등을 함께 켠다. 옵션은 하나씩 따로 끌 수도 있다.

## summary-senior

기본값을 느슨하게 둔 덕분에 기존 JS를 바로 옮길 수 있지만, 그만큼 null 누락과 암묵적 any를 놓친다. strict는 이 검사 수준을 다이얼처럼 올리는 장치다.

## body-beginner

strict 모드는 맞춤법 검사기의 '엄격하게' 설정과 비슷해요. 느슨하게 두면 큰 실수만 알려 주고, 엄격하게 두면 사소한 실수까지 짚어 주죠. TypeScript도 기본은 느슨해서, 엄격하게 바꿔야 비어 있을 수 있는 값이나 타입을 모르는 값을 짚어 줘요.

## 용어
- `tsconfig.json`: 여기에 `"strict": true`를 적으면 엄격한 검사 옵션이 한꺼번에 켜져요.
- `any`: TypeScript가 타입을 추론하지 않을 때 기대는 가장 느슨한 타입으로, 그냥 JavaScript를 쓰는 것과 같은 상태예요.
- `noImplicitAny`: 타입을 알 수 없어서 몰래 `any`가 된 곳을 오류로 알려 주는 옵션이에요.
- `null`·`undefined`: 기본 설정에서는 어떤 타입에도 넣을 수 있는 값이라 처리하는 걸 잊기 쉬워요.
- `strictNullChecks`: 값이 없을 수 있는 경우를 먼저 확인하게 만드는 옵션이에요.

## 언제 보나요
AI가 만든 프로젝트라면 `tsconfig.json`에 `"strict": true`가 있는지 먼저 확인해 보세요. 켜져 있으면 TypeScript가 코드를 실행하기 전에 null 처리를 잊은 곳 같은 실수를 오류로 알려 줘요.

## body-junior

## 핵심
- `"strict": true`는 엄격 옵션을 한꺼번에 켜는 스위치다. 개별 옵션은 따로 끌 수 있다.
- `noImplicitAny`는 타입을 추론하지 못해 `any`로 떨어진 변수·매개변수를 오류로 만든다. `any`를 쓰면 TypeScript를 쓰는 목적 자체가 무너지기 쉽기 때문이다.
- `strictNullChecks`를 켜면 `string`에 `null`을 넣을 수 없다. `null`·`undefined` 처리를 명시적으로 만들어, 처리를 잊었는지 걱정할 일을 덜어 준다.

## 순서
1. `tsc`가 코드를 읽고 설정된 엄격 옵션으로 타입을 검사한다.
2. 오류가 있어도 기본적으로 JS 파일은 만들어진다. `noEmitOnError`를 켜면 오류가 있을 때 만들지 않는다.
3. 만들어진 JS에서는 타입 표기가 지워져 있어 실행 동작이 바뀌지 않는다.

타입은 검사에만 쓰이고 출력에서 지워지므로, strict 여부는 실행 결과가 아니라 '어떤 실수를 미리 잡느냐'를 바꾼다.

## 주의
- 예제를 옮겨 올 때는 그 예제가 strict를 가정하는지 먼저 확인하자.
- 핸드북 예제는 따로 적지 않으면 엄격 플래그를 모두 켠 상태로 쓰여 있다.

## body-senior

## 설계 의도
기본값을 느슨하게 둔 것은 기존 JavaScript를 먼저 TypeScript로 옮길 수 있게 하려는 선택이다. 대신 그 상태에서는 null 처리 누락과 암묵적 `any`가 그대로 통과한다. strict 옵션은 이 검사 수준을 다이얼처럼 올리는 장치이고, 한 번에 다 켜는 `strict`와 개별 플래그를 함께 제공한다.

## 다른 선택지
- 기존 JS 이전: 느슨한 기본값으로 시작해 엄격한 설정을 점차 늘린다. 오류가 있어도 JS를 내보내는 기본 동작이 이 과정을 돕는다.
- 오류가 있는 코드가 출력되면 안 되면 `noEmitOnError`로 출력을 막는다.

## 위험
`strictNullChecks`가 꺼져 있으면 `null`·`undefined`를 어떤 타입에도 넣을 수 있어, 문서가 '10억 달러짜리 실수'라고 부르는 null 처리 누락을 잡지 못한다. 엄격 플래그는 하나씩 켜고 끌 수 있어 같은 코드도 설정에 따라 오류 여부가 달라지니, AI 코드를 붙여 넣을 때는 이 프로젝트의 tsconfig로 다시 검사하자.

## example

```json
{
  "compilerOptions": {
    "strict": true,
    "noEmitOnError": true
  }
}
```

```ts
// 아래 코드는 strict를 끈 상태에서 통과한다. 주석은 strict를 켰을 때 나오는 오류다.

// noImplicitAny: 매개변수 타입을 적지 않으면 암묵적 any
function upper(s) {
  // strict에서는 오류: 매개변수 's'는 암묵적으로 any 타입이다
  return s.toUpperCase();
}
upper(42); // s가 any라서 잘못된 인자도 검사 없이 통과한다

// 고친 모양: 타입을 적으면 잘못된 호출을 미리 막는다
function upperSafe(s: string): string {
  return s.toUpperCase();
}
// upperSafe(42); // 오류: number는 string에 넣을 수 없다

// strictNullChecks: 꺼져 있으면 null을 어떤 타입에도 넣을 수 있다
let title: string = null; // strict에서는 오류: null은 string에 넣을 수 없다

// 켰을 때 쓰는 모양: null 가능성을 타입에 드러내고 확인한 뒤 쓴다
function titleLength(t: string | null): number {
  if (t === null) {
    return 0;
  }
  return t.length;
}

console.log(upperSafe("ts"), titleLength(title));
```
