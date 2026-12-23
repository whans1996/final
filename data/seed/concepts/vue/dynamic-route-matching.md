---
name: 라우트와 동적 매칭 (Vue Router)
category: vue
difficulty: BEGINNER
reference: https://router.vuejs.org/guide/essentials/dynamic-matching.html
prereq: URI 구조 (스킴·호스트·경로·쿼리)
---

## summary

Vue Router는 URL 경로와 화면 컴포넌트를 연결한다. /users/:id처럼 경로 일부를 파라미터로 받아 같은 화면에서 다른 데이터를 보여 주고, 화면 코드를 필요할 때 불러오도록(lazy loading) 나눈다.

## body

## 핵심
- 라우트 정의: `{ path: "/concepts/:id", name: "concept-detail", component: ... }`.
- 컴포넌트에서 `useRoute().params.id`로 값을 읽는다. **값은 문자열**이다.
- 이동: `<RouterLink :to="{ name: 'concept-detail', params: { id } }">` 또는 `router.push(...)`. 이름으로 이동하면 경로가 바뀌어도 코드를 고치지 않는다.
- 지연 로딩: `component: () => import("@/views/ConceptDetailView.vue")`. 첫 화면 로딩이 가벼워진다.
- 없는 경로: `{ path: "/:pathMatch(.*)*", component: NotFoundView }`.

## 주의
- `/concepts/1`에서 `/concepts/2`로 이동하면 **같은 컴포넌트가 재사용**되어 `onMounted`가 다시 실행되지 않는다. `watch(() => route.params.id, load)`로 다시 불러온다.
- 숫자로 쓸 때는 `Number(route.params.id)`로 바꾸고, 잘못된 값이면 404 화면으로 보낸다.

## summary-beginner

동적 라우트는 `/users/:id`처럼 주소의 한 칸을 빈칸으로 남겨 두는 방식이에요. 빈칸에 무엇이 들어와도 같은 화면을 보여 주고, 들어온 값만 바꿔 써요.

## summary-junior

라우트 `path`에 `:id` 같은 동적 세그먼트(param)를 두면 매칭된 값이 `route.params`로 노출된다. 컴포지션 API에서는 `useRoute()`로 route 객체를 얻는다.

## summary-senior

같은 패턴의 URL을 한 컴포넌트 인스턴스로 재사용해 생성·파괴 비용을 아낀다. 대가로 일부 생명주기 훅이 다시 불리지 않아, param 변화에 직접 반응하는 코드가 필요하다.

## body-beginner

호텔 객실 안내판을 떠올려 보세요. 모든 방이 같은 구조라면 "객실 ___호" 안내판 하나만 만들어 두고 번호만 바꿔 붙이면 돼요. Vue Router의 동적 라우트도 같아요. `/users/johnny`와 `/users/jolyne`은 주소가 다르지만, `/users/:id`라는 라우트 하나에 함께 걸려 같은 User 화면을 보여 줘요. 화면은 빈칸에 들어온 값(`johnny`, `jolyne`)을 꺼내 사용자마다 다른 내용을 그려요.

## 용어
- 라우트: 주소(경로)와 보여 줄 컴포넌트를 짝지어 둔 규칙
- param(파라미터): 경로에서 콜론(`:`)으로 시작하는 빈칸. 실제 주소의 그 자리 값이 담긴다
- `route.params`: 지금 주소에서 꺼낸 param 값이 모인 객체

## 언제 보게 되나
게시글 상세, 사용자 프로필처럼 "목록에서 하나를 눌러 들어가는 화면"에서 거의 항상 봐요. AI가 만든 라우터 설정에 `path: '/posts/:id'` 같은 줄이 있다면 이 기능이에요. 존재하지 않는 주소를 잡는 404 화면 라우트도 같은 문법으로 만들어요.

## body-junior

## 핵심
- 라우트 배열(`createRouter`에 넘김)에 `{ path: '/users/:id', component: User }`처럼 콜론으로 동적 세그먼트를 정의한다.
- 매칭되면 모든 컴포넌트에서 `route.params`로 값을 읽는다. 템플릿에서는 `$route.params.id`, `<script setup>`에서는 `useRoute()`.
- 한 경로에 param을 여러 개 둘 수 있다. `/users/:username/posts/:postId`는 `{ username, postId }`가 된다. `postId: '123'`처럼 값은 문자열이다.
- route 객체에는 `route.query`, `route.hash`도 있다.

## 순서
1. `/users/johnny`에서 `/users/jolyne`으로 이동한다.
2. 두 경로가 같은 컴포넌트를 그리므로 기존 인스턴스를 재사용한다.
3. 그래서 일부 생명주기 훅이 다시 호출되지 않고, 처음 불러온 데이터가 그대로 남는다.
4. `watch(() => route.params.id, (newId, oldId) => { ... })`로 param 변화를 지켜보거나, `onBeforeRouteUpdate(async (to, from) => { ... })`에서 `to.params.id`로 다시 불러온다.

## 주의
- 일반 param은 `/` 사이의 글자만 맞춘다. 슬래시까지 포함해 모두 잡으려면 `/:pathMatch(.*)*`처럼 param 뒤 괄호에 정규식을 둔다.
- 이름 붙인 catch-all 라우트로 `router.push`할 때는 경로를 문자열 하나가 아닌 세그먼트 배열로 넘긴다. 그렇지 않으면 슬래시가 퍼센트 인코딩된다.

## body-senior

## 설계 의도
같은 컴포넌트를 그리는 두 경로 사이에서는 인스턴스를 없애고 새로 만드는 대신 재사용한다. 효율은 얻지만, 생성 시점에 한 번 데이터를 불러오는 코드는 param이 바뀌어도 다시 돌지 않는다는 대가가 있다.

## 다른 선택지와 기준
- `watch`로 `route.params`를 감시: 바뀐 뒤에 반응하면 충분할 때 쓴다. 옵션 API에서는 `created`에서 `this.$watch`로 같은 일을 한다.
- `beforeRouteUpdate`(컴포지션 API는 `onBeforeRouteUpdate`) 내비게이션 가드: 이동이 확정되기 전에 실행되고 이동을 취소할 수도 있다. 새 데이터를 받기 전에 이동을 막아야 할 수 있다면 이쪽이 맞다.

## catch-all의 세부
`(.*)` 정규식이 슬래시까지 맞추고, 뒤의 `*`는 정규식이 아니라 반복 param 수식어다. 이 수식어가 있으면 매칭 경로를 세그먼트 배열로 저장하고 루트(`/`)면 빈 문자열이 된다. 이름 붙인 라우트로 URL을 다시 만들 때 이 배열을 쓰므로, 수식어를 빼면 슬래시가 인코딩된 단일 문자열이 된다. `pathMatch`라는 이름은 관례일 뿐이다.

## 위험
History 모드를 쓰면 서버 설정도 문서 지침대로 맞춰야 한다. 경로 문법은 express에서 영감을 받은 자체 문법이라, 선택 param이나 사용자 정규식 같은 고급 패턴은 별도 문서를 확인한다.

## diagram
sequenceDiagram
  participant U as 사용자
  participant R as 라우터
  participant V as 화면 컴포넌트
  U->>R: /users/42 주소 이동
  R->>R: /users/:id 규칙과 맞춤
  R->>V: params.id = 42 전달
  V-->>U: 42번 사용자 화면 표시
  U->>R: /users/43 이동
  R->>V: 같은 컴포넌트에 params만 바뀜

## practice
- 목록과 상세는 /posts, /posts/:id처럼 경로를 나누고 상세는 params로 대상을 구분한다.
- params가 바뀌어도 컴포넌트는 재사용되므로 watch나 가드로 데이터를 다시 불러온다.
- params 값은 문자열이라 숫자로 쓰려면 변환하고, 잘못된 값은 오류 화면으로 보낸다.
- 정의되지 않은 주소는 catch-all 경로로 404 화면을 보여 준다.

## interview
- **Q. 동적 라우트 매칭이 무엇인가요?**
  - 경로 일부를 :id 같은 자리표시자로 두고 실제 주소의 값을 params로 받는 방식이다.
- **Q. 같은 경로에서 id만 바뀌면 화면이 갱신되지 않아요. 왜죠?**
  - 컴포넌트가 재사용되어 생성 훅이 다시 안 돌기 때문이다. params를 watch해서 다시 불러온다.
- **Q. params와 query는 어떻게 구분하나요?**
  - params는 경로의 일부로 대상을 정하고, query는 정렬·검색 같은 선택 조건에 쓴다.

## example

```js
// router/index.js
const routes = [
  { path: "/", name: "home", component: HomeView },
  {
    path: "/concepts/:id",
    name: "concept-detail",
    component: () => import("@/views/ConceptDetailView.vue"),   // 지연 로딩
  },
  { path: "/:pathMatch(.*)*", name: "not-found", component: NotFoundView },
];
```

```vue
<!-- ConceptDetailView.vue -->
<script setup>
import { ref, watch } from "vue";
import { useRoute } from "vue-router";

const route = useRoute();
const concept = ref(null);

watch(
  () => route.params.id,
  async (id) => { concept.value = await fetchConcept(Number(id)); },
  { immediate: true },
);
</script>
```
