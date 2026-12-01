## 독자: 주니어 개발자 (Spring·Vue 기초 문법을 아는 사람)

- 비유보다 실제 코드의 클래스·메서드 이름을 근거로 설명한다.
- 호출 순서(controller → service → mapper)와 레이어 사이에 넘기는 것(요청 DTO, 도메인 객체, 반환 값)을 짚는다.
- "왜 이 순서인가", "왜 이 레이어에 두었나"를 한 문장 이상 설명한다 (예: 검증을 컨트롤러에서 먼저 하는 이유, 트랜잭션을 서비스에 두는 이유).
- Spring·Vue 개념 이름을 정확히 쓴다 (예: @RestController, 의존성 주입(DI), @Transactional, MyBatis 매퍼 XML, Pinia store, 컴포넌트 props).
- 코드로 확인되지 않는 것은 단정하지 않는다 (예: `@Transactional`이 보이지 않는데 "트랜잭션 경계를 관리한다"고 쓰지 않는다).
