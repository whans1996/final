# 스터디메이트 (StudyMate)

함께 공부할 사람을 찾는 **스터디 모임 모집** 서비스입니다. 회원 가입 후 로그인하면 스터디 모집글을 올리고, 다른 사람의 스터디에 참여 신청을 할 수 있습니다.

## 기술 스택

| 영역 | 기술 |
|---|---|
| 백엔드 | Java 21, Spring Boot 3.3, Spring Security, Spring Data JPA, H2, JWT(jjwt) |
| 프론트엔드 | Vue 3, Vite, Vue Router, Pinia, axios |

## 폴더와 담당자

| 폴더 | 내용 | 담당 |
|---|---|---|
| `backend/src/main/java/com/studymate/auth/` | 회원 가입, 로그인, JWT 발급·검증 필터 | 민준_백엔드 (minjun@example.com) |
| `backend/src/main/java/com/studymate/config/` | Spring Security 설정 | 민준_백엔드 (minjun@example.com) |
| `backend/src/main/java/com/studymate/study/` | 스터디 모집글 CRUD, 참여 신청, 모집 마감 | 서연_스터디 (seoyeon@example.com) |
| `frontend/` | 로그인·회원 가입·스터디 화면 | 지호_프론트 (jiho@example.com) |

## 실행

백엔드 (JDK 21, Gradle 8.10 이상. JWT 서명 키는 환경변수로만 받습니다. 32자 이상 아무 문자열):

```bash
cd backend
export JWT_SECRET=<32자 이상 임의 문자열>
gradle bootRun
```

프론트엔드 (`/api` 요청은 개발 서버가 8080으로 넘깁니다):

```bash
cd frontend
npm install
npm run dev
```

## API

| 메서드 | 경로 | 설명 | 인증 |
|---|---|---|---|
| POST | `/api/auth/signup` | 회원 가입 | - |
| POST | `/api/auth/login` | 로그인 (Access 토큰 발급) | - |
| GET | `/api/studies?category=` | 스터디 목록 | - |
| GET | `/api/studies/{id}` | 스터디 상세 | - |
| POST | `/api/studies` | 스터디 모집글 작성 | 필요 |
| PUT·DELETE | `/api/studies/{id}` | 수정·삭제 (모집자만) | 필요 |
| POST | `/api/studies/{id}/members` | 참여 신청 | 필요 |
| PATCH | `/api/studies/{id}/close` | 모집 마감 (모집자만) | 필요 |

---

바이브노트(VibeNote) 시연용으로 만든 예제 저장소입니다. 등장하는 인물과 이메일은 가상입니다.
