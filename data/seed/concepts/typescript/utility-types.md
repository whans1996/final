---
name: 유틸리티 타입 (Partial·Pick·Omit)
category: typescript
difficulty: JUNIOR
reference: https://www.typescriptlang.org/docs/handbook/utility-types.html
---

## summary

유틸리티 타입은 기존 타입을 변환해 새 타입을 만드는 TypeScript 내장 제네릭 타입이다. `Partial`·`Pick`·`Omit` 등으로 같은 필드 목록을 다시 쓰지 않고 수정용·미리보기용 타입을 만든다.

## body

## 핵심
- `Partial<T>`: 모든 속성을 선택으로 만든다. 일부 필드만 바꾸는 수정 함수의 인자에 쓴다.
- `Required<T>`: 모든 속성을 필수로 만든다 (`Partial`의 반대).
- `Pick<T, K>`는 고른 키만 남기고, `Omit<T, K>`는 고른 키를 뺀 나머지를 남긴다.
- `Readonly<T>`는 모든 속성을 읽기 전용으로, `Record<K, V>`는 키 `K`와 값 `V`로 된 객체 타입을 만든다.
- 함수 타입에서 `ReturnType<F>`는 반환 타입을, `Parameters<F>`는 매개변수 타입 튜플을 꺼낸다.

## 주의
- `Partial<T>`는 필수 필드가 빠진 객체도 통과시킨다. AI 코드가 생성 입력에까지 `Partial`을 쓰면 누락을 잡지 못한다.
- 오버로드된 함수에 `ReturnType`·`Parameters`를 쓰면 마지막 시그니처 기준으로 계산된다.

## summary-beginner

유틸리티 타입은 이미 있는 타입을 복사해 조금 고친 새 타입을 만들어 주는 도구예요. "전부 선택 사항으로", "이 칸만 빼고" 같은 변경을 한 줄로 할 수 있어요.

## summary-junior

`Partial<Todo>`·`Required`·`Pick<Todo, "title">`·`Omit<Todo, "description">`·`Readonly`·`Record<K, V>`·`ReturnType` 같은 내장 제네릭으로 기존 타입에서 새 타입을 만든다.

## summary-senior

원본 타입 하나에서 파생 타입을 계산하므로 원본이 바뀌면 파생 타입도 따라 바뀐다. 대신 결과 타입이 코드에 펼쳐져 있지 않아 읽는 사람이 변환을 머릿속으로 계산해야 한다.

## body-beginner

유틸리티 타입은 문서 양식의 '복사해서 고치기'와 비슷해요. 회원 정보 양식이 있을 때, 수정 화면용으로 '모든 칸을 비워 둬도 되는 양식'을 처음부터 새로 만들지 않고 원래 양식을 복사해 설정만 바꾸는 거예요.

## 용어
- `Partial<T>`: 모든 칸을 '안 채워도 됨'으로 바꾼 타입이에요.
- `Pick<T, 키>`: 고른 칸만 남긴 타입이에요.
- `Omit<T, 키>`: 고른 칸만 뺀 타입이에요.
- `Readonly<T>`: 모든 칸을 '고칠 수 없음'으로 바꾼 타입이에요.
- 꺾쇠 `< >`: 어떤 타입을 바탕으로 할지 넣는 자리예요.

## 언제 보나요
AI가 만든 코드에서 수정 함수의 입력을 `Partial<Todo>`로, 목록 화면에 보일 요약을 `Pick<Todo, "title" | "completed">`로 적어 둔 모습을 보게 돼요. 꺾쇠 안에 원래 타입 이름이 있으니, 원래 타입을 먼저 찾아 읽으면 이해가 쉬워요.

## body-junior

## 핵심
- `updateTodo(todo: Todo, fieldsToUpdate: Partial<Todo>)`는 일부 필드만 담은 객체를 받아 합친다. `description`만 넘겨도 된다.
- `Pick<Todo, "title" | "completed">`는 두 키만, `Omit<Todo, "description">`은 그 키를 뺀 나머지를 남긴다.
- `Record<CatName, CatInfo>`는 `CatName` 유니언의 키마다 `CatInfo` 값을 갖는 객체 타입이다.
- 유니언에는 `Exclude<"a" | "b" | "c", "a">`(결과 `"b" | "c"`), `Extract`, `NonNullable`(null·undefined 제거)을 쓴다.
- `Awaited<Promise<Promise<number>>>`는 Promise를 재귀로 벗겨 `number`가 된다.

## 순서
1. 원본 타입(`Todo`)을 정의한다.
2. 그 위에 유틸리티 타입을 씌워 파생 타입을 만든다.
3. 원본에 필드가 추가되면 파생 타입에도 반영된다.

파생 타입을 원본에서 계산하게 두면, 같은 필드 목록을 여러 곳에 손으로 적다가 생기는 불일치를 피할 수 있다.

## 주의
- `Readonly<Todo>`의 `title`에 다시 대입하면 컴파일 오류(2540)가 난다.
- `ReturnType`·`Parameters`는 오버로드된 함수에서 마지막 시그니처를 쓴다.

## body-senior

## 설계 의도
유틸리티 타입은 흔한 타입 변환을 이름 붙은 제네릭으로 묶어 둔 것이다. 원본 하나를 기준으로 파생 타입을 계산하므로 필드 목록이 한곳에서 관리된다. 대신 결과 타입이 코드에 펼쳐져 있지 않아, 읽는 사람이 원본과 변환을 함께 따라가야 한다.

## 다른 선택지
- `Pick`은 남길 키를, `Omit`은 뺄 키를 적는다. 원본에 필드가 늘면 `Pick` 결과는 그대로이고 `Omit` 결과에는 새 필드가 들어온다. 외부에 노출할 범위를 엄격히 관리할 타입이면 이 차이로 고른다.
- `Readonly<T>`는 대입을 컴파일 단계에서 막는다. 문서는 `Object.freeze`의 시그니처를 `freeze<Type>(obj: Type): Readonly<Type>`로 보여 주며, 얼린 객체에 재대입하는 실행 시점 실패를 타입으로 표현한다고 설명한다.
- 판별 유니언에서 멤버를 고를 때는 `Extract<Shape, { kind: "circle" }>`, 뺄 때는 `Exclude`를 쓴다.

## 위험
`Partial<T>`는 모든 속성을 선택으로 만들어 필수 필드가 빠진 객체도 통과시킨다. 수정 입력에는 맞지만 생성 입력에 쓰면 누락을 잡지 못한다.

## example

```ts
interface Todo {
  id: number;
  title: string;
  description: string;
  completed: boolean;
}

// Partial: 바꿀 필드만 받는다
function updateTodo(todo: Todo, fieldsToUpdate: Partial<Todo>): Todo {
  return { ...todo, ...fieldsToUpdate };
}

// Pick: 목록 화면에 필요한 필드만
type TodoPreview = Pick<Todo, "id" | "title" | "completed">;

// Omit: 서버가 정하는 id를 뺀 생성 입력
type TodoCreate = Omit<Todo, "id">;

// Readonly: 재대입을 막는다
const saved: Readonly<Todo> = {
  id: 1,
  title: "타입 공부",
  description: "유틸리티 타입 정리",
  completed: false,
};
// saved.title = "다른 제목"; // 이렇게 쓰면 오류: 읽기 전용 속성

// Record: 정해진 키마다 같은 모양의 값
type Status = "todo" | "doing" | "done";
const labels: Record<Status, string> = { todo: "할 일", doing: "진행 중", done: "완료" };

// ReturnType·Parameters: 함수 타입에서 꺼내기
function createTodo(input: TodoCreate): Todo {
  return { id: Date.now(), ...input };
}
type Created = ReturnType<typeof createTodo>; // Todo
type CreateArgs = Parameters<typeof createTodo>; // [input: TodoCreate]

const draft: TodoCreate = { title: "복습", description: "퀴즈 풀기", completed: false };
const args: CreateArgs = [draft];
const created: Created = createTodo(...args);
const updated = updateTodo(created, { completed: true });
const preview: TodoPreview = { id: updated.id, title: updated.title, completed: updated.completed };
console.log(saved.title, labels.done, preview);
```
