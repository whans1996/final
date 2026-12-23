---
name: 유틸리티 타입 (Partial·Pick·Omit)
category: typescript
difficulty: JUNIOR
reference: https://www.typescriptlang.org/docs/handbook/utility-types.html
prereq: TypeScript 제네릭, 객체 타입 (interface·type 별칭)
---

## summary

유틸리티 타입은 기존 타입을 변환해 새 타입을 만드는 TypeScript 내장 제네릭 타입이다. `Partial<Todo>`는 모든 속성을 선택으로 바꾸고, `Pick<Todo, "title" | "completed">`는 고른 속성만 남긴 미리보기 타입을 만든다.

## body

## 핵심
- `Partial<T>`: 모든 속성을 선택으로 만든다. `updateTodo`의 `fieldsToUpdate: Partial<Todo>`처럼 주어진 타입의 모든 부분 집합을 받는 인자에 쓴다.
- `Required<T>`: 모든 속성을 필수로 만든다 (`Partial`의 반대).
- `Pick<T, K>`는 고른 키만 남기고, `Omit<T, K>`는 고른 키를 뺀 나머지를 남긴다.
- `Readonly<T>`는 모든 속성을 읽기 전용으로, `Record<K, V>`는 키 `K`와 값 `V`로 된 객체 타입을 만든다.
- 함수 타입에서 `ReturnType<F>`는 반환 타입을, `Parameters<F>`는 매개변수 타입 튜플을 꺼낸다.

## 주의
- `Partial<T>`는 필수 필드가 빠진 객체도 통과시킨다. AI 코드에서 새 객체를 만드는 입력에 `Partial`이 쓰였다면 필수 필드가 빠져도 되는지 확인하자.
- 오버로드된 함수에 `ReturnType`·`Parameters`를 쓰면 마지막 시그니처 기준으로 계산된다.

## summary-beginner

유틸리티 타입은 이미 있는 타입을 복사해 조금 고친 새 타입을 만들어 주는 도구예요. `Partial`은 모든 칸을 선택 사항으로, `Omit`은 고른 칸을 뺀 나머지로 바꿔 줘요.

## summary-junior

`Partial<Todo>`·`Required`·`Pick<Todo, "title">`·`Omit<Todo, "description">`·`Readonly`·`Record<K, V>`·`ReturnType` 같은 내장 제네릭으로 기존 타입에서 새 타입을 만든다.

## summary-senior

흔한 타입 변환을 전역에서 바로 쓸 수 있는 내장 제네릭으로 제공한다. `Readonly<Type>`처럼 얼린 객체에 재대입하는 실행 시점 실패를 타입으로 표현하는 데도 쓴다.

## body-beginner

유틸리티 타입은 문서 양식의 '복사해서 고치기'에 비유해 볼 수 있어요. 회원 정보 양식이 있을 때 수정 화면용 양식을 처음부터 새로 만들지 않고, 원래 양식을 복사해 '모든 칸을 비워 둬도 됨'으로 설정만 바꾸는 것과 비슷하다고 생각하면 돼요.

## 용어
- `Partial<T>`: 모든 칸을 '안 채워도 됨'으로 바꾼 타입이에요.
- `Pick<T, 키>`: 고른 칸만 남긴 타입이에요.
- `Omit<T, 키>`: 고른 칸만 뺀 타입이에요.
- `Readonly<T>`: 모든 칸을 '고칠 수 없음'으로 바꾼 타입이에요.
- 꺾쇠 `< >`: `Partial<Type>`의 `Type`처럼 바탕이 될 원래 타입을 넣는 자리예요.

## 언제 보나요
AI가 만든 코드에서 `Partial<Todo>`나 `Pick<Todo, "title" | "completed">` 같은 표기가 보이면, 꺾쇠 안의 원래 타입부터 찾아 읽어 보세요. 예를 들어 `Pick<Todo, "title" | "completed">`는 `Todo`에서 `title`과 `completed`만 남긴 타입이에요.

## body-junior

## 핵심
- `updateTodo(todo: Todo, fieldsToUpdate: Partial<Todo>)`는 `{ ...todo, ...fieldsToUpdate }`로 두 객체를 펼쳐 합친다. 그래서 `updateTodo(todo1, { description: "throw out trash" })`처럼 `description`만 넘겨도 된다.
- `Pick<Todo, "title" | "completed">`는 두 키만, `Omit<Todo, "description">`은 그 키를 뺀 나머지를 남긴다.
- `Record<CatName, CatInfo>`는 `CatName` 유니언의 키마다 `CatInfo` 값을 갖는 객체 타입이다.
- 유니언에서 `Exclude<"a" | "b" | "c", "a">`는 `"a"`를 빼 `"b" | "c"`가 되고, `Extract`는 대입 가능한 멤버만 남기며, `NonNullable`은 `null`·`undefined`를 뺀다.
- `Awaited<Promise<Promise<number>>>`는 Promise를 재귀로 벗겨 `number`가 된다.

## 순서
1. `interface Todo { title; description; completed }`처럼 바탕 타입을 정의한다.
2. `type TodoPreview = Pick<Todo, "title" | "completed">;`처럼 유틸리티 타입에 바탕 타입과 키를 넘겨 새 타입을 만든다.
3. `const todo: TodoPreview`에는 고른 속성 `title`·`completed`만 적으면 된다.

같은 필드 목록을 여러 타입에 손으로 다시 적기보다, 바탕 타입 하나에서 만들어 쓰는 편이 고치기 쉽다.

## 주의
- `Readonly<Todo>`의 `title`에 다시 대입하면 컴파일 오류(2540)가 난다.
- `ReturnType`·`Parameters`는 오버로드된 함수에서 마지막 시그니처를 쓴다.

## body-senior

## 설계 의도
유틸리티 타입은 흔한 타입 변환을 이름 붙은 제네릭으로 묶어 둔 것이다. 이 타입들은 전역에서 바로 쓸 수 있게 제공된다. `ThisType<Type>`처럼 변환된 타입을 돌려주지 않고 `this` 타입의 표시로만 쓰이는 것도 있으며, 이것은 `noImplicitThis`를 켜야 쓸 수 있다.

## 다른 선택지
- `Pick`은 남길 키를, `Omit`은 뺄 키를 적으며 문서도 둘을 서로 반대라고 설명한다. 키는 문자열 리터럴이나 그 유니언으로 준다.
- `Readonly<T>`는 대입을 컴파일 단계에서 막는다. 문서는 `Object.freeze`의 시그니처를 `freeze<Type>(obj: Type): Readonly<Type>`로 보여 주며, 얼린 객체에 재대입하는 실행 시점 실패를 타입으로 표현한다고 설명한다.
- 판별 유니언에서 멤버를 고를 때는 `Extract<Shape, { kind: "circle" }>`, 뺄 때는 `Exclude`를 쓴다.

## 위험
`Partial<T>`는 모든 속성을 선택으로 만들어 필수 필드가 빠진 객체도 통과시킨다. 필수 여부를 되돌려 검사하려면 `Required<T>`를 쓰고, 이때 빠진 속성은 필수인데 없다는 오류(2741)로 드러난다.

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
