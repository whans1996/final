---
name: Docker Compose 서비스 정의
category: tooling
difficulty: JUNIOR
reference: https://docs.docker.com/reference/compose-file/services/
prereq: Dockerfile과 멀티 스테이지 빌드
---

## summary

Docker Compose의 `services`는 앱을 이루는 각 구성 요소(DB, 백엔드, 프론트엔드)를 이미지와 실행 설정으로 정의하는 곳이다. 파일 하나로 여러 컨테이너를 같은 설정으로 함께 띄운다.

## body

## 핵심
- 서비스 하나는 이미지와 실행 인자로 정의되고, 그 서비스의 컨테이너는 모두 같은 설정으로 만들어진다.
- `image`로 이미지를 지정하거나 `build`로 이미지를 빌드할 방법을 적는다.
- 네트워크를 따로 설정하지 않으면 서비스끼리 `default` 네트워크에서 **서비스 이름**으로 서로를 찾는다(예: `db:3306`).
- `depends_on`은 서비스의 시작 순서를 정한다. `condition: service_healthy`를 쓰면 상대 서비스가 건강 상태가 된 뒤를 기다린다.

## 주의
- 컨테이너 안에서 `localhost`는 자기 자신이다. 백엔드가 DB에 붙을 때는 `localhost`가 아니라 서비스 이름을 쓴다.
- `container_name`을 지정하면 그 서비스를 컨테이너 둘 이상으로 늘릴 수 없다.
- 비밀번호를 compose 파일에 직접 적고 커밋하지 않는다. 값은 `.env`나 환경 변수로 넘기고 `.env`는 git에서 제외한다.

## summary-beginner

Docker Compose 서비스 정의는 "DB 하나, 백엔드 하나, 프론트 하나를 이렇게 띄워 줘"라고 적어 두는 주문서예요. 명령 한 번으로 여러 프로그램을 함께 켜고 끌 수 있어요.

## summary-junior

`services:` 아래 서비스마다 `image`·`build`·`ports`·`environment`·`volumes`·`depends_on`·`restart` 등을 적는다. 서비스는 기본 네트워크에서 서비스 이름으로 통신하고, `depends_on`이 시작 순서를 정한다.

## summary-senior

Compose는 서비스를 컨테이너 구현과 분리된 추상 정의로 다뤄, 같은 정의로 여러 컨테이너를 똑같이 만들 수 있게 한다. 그 대가로 `container_name` 같은 개별 고정값은 확장성을 깎는다.

## body-beginner

Docker Compose는 식당 주문서와 비슷해요. "DB는 MySQL로, 백엔드는 내 코드로 빌드해서, 프론트는 nginx로" 하고 한 장에 적어 두면, `docker compose up` 한 번에 전부 준비돼요. 주문서의 각 항목을 서비스라고 불러요. 서비스끼리는 이름으로 서로를 찾아요. 그래서 백엔드 설정에 DB 주소를 `db`라고 적으면 같은 주문서의 DB 서비스로 연결돼요. 팀원이 MySQL을 직접 설치하지 않고도 같은 개발 환경을 쓰고 싶을 때 자주 보게 돼요.

## 용어
- 서비스: Compose 파일에 적은 구성 요소 하나예요. 실제로는 컨테이너로 실행돼요.
- 이미지: 컨테이너를 만드는 틀이에요. `mysql:8.0`처럼 이름과 태그로 적어요.
- 볼륨: 컨테이너를 지워도 데이터가 남도록 따로 두는 저장 공간이에요.

## body-junior

## 서비스에 자주 적는 속성
- `image` 또는 `build`: 무엇으로 컨테이너를 만들지. `build`는 선택 항목이다.
- `ports`: `"8080:8080"`처럼 호스트와 컨테이너 포트를 잇는다. 따옴표로 감싼 형태가 예제에 자주 쓰인다.
- `environment`: `KEY: value` 매핑이나 `- KEY=value` 목록으로 적는다.
- `volumes`: `data:/var/lib/mysql`처럼 이름 있는 볼륨을 연결한다. 예제에서는 맨 아래 최상위 `volumes:`에 그 이름을 선언한다.
- `restart`: `no`(기본, 재시작 안 함), `always`, `on-failure[:최대 재시도]`, `unless-stopped`.

## 시작 순서
1. `depends_on`에 적힌 서비스가 먼저 시작된다.
2. `condition: service_healthy`를 쓰면 상대의 healthcheck가 통과할 때까지 기다린다.
3. 그다음 이 서비스가 시작된다.

DB가 받을 준비가 되기 전에 백엔드가 접속하면 시작이 실패할 수 있으므로, DB에 healthcheck를 두고 condition으로 기다리게 한다.

## 주의
- `profiles`가 없는 서비스는 항상 시작되고, 프로필이 붙은 서비스는 그 프로필을 켰을 때만 시작된다. 도구용 서비스가 안 뜬다면 프로필을 확인한다.

## body-senior

## 설계 의도
Compose 명세는 서비스를 계산 자원의 추상 정의로 본다. 실제 실행은 플랫폼이 복제 수와 배치 조건에 따라 컨테이너로 만든다. 정의가 컨테이너 하나에 묶여 있지 않으니 같은 서비스를 여러 개로 늘릴 수 있다. `container_name`을 고정하면 이 장점을 포기하게 되어 하나 넘게 늘릴 수 없다.

## 다른 선택지
- `profiles`: 관리 도구나 디버그용 서비스를 기본 실행에서 빼고 필요할 때만 켠다.
- `extends`: 공통 설정을 다른 서비스에서 이어받는다. 매핑은 합쳐지고, 목록(sequence)과 단일 값(scalar)은 규칙에 따라 병합되거나 덮어써진다.
- `pre_start`·`post_start`·`pre_stop`: 컨테이너 생명주기 시점에 작업을 끼운다. `pre_start`는 `depends_on` 조건이 충족된 뒤에 실행된다.

## 위험
- 공유 네트워크에 연결되지 않은 서비스끼리는 통신할 수 없다. 네트워크를 직접 설계하기 시작하면 기본 네트워크에서 되던 이름 접속이 끊길 수 있다.
- `links`는 명시한 네트워크 설정을 덮지 못한다. 연결 문제를 `links`로 해결하려는 예전 방식 코드는 주의한다.

## example

```yaml
# compose.yaml  (로컬 개발용: MySQL + Spring Boot + Vue)
services:
  db:
    image: mysql:8.0
    environment:
      MYSQL_DATABASE: vibenote
      MYSQL_ROOT_PASSWORD: ${MYSQL_ROOT_PASSWORD}
    ports:
      - "3306:3306"
    volumes:
      - db-data:/var/lib/mysql
    healthcheck:
      test: ["CMD", "mysqladmin", "ping", "-h", "localhost"]
      interval: 10s
      timeout: 5s
      retries: 5
    restart: unless-stopped

  backend:
    build: ./backend
    environment:
      # 컨테이너 안에서는 localhost가 아니라 서비스 이름(db)으로 접속한다
      SPRING_DATASOURCE_URL: jdbc:mysql://db:3306/vibenote
      SPRING_DATASOURCE_USERNAME: root
      SPRING_DATASOURCE_PASSWORD: ${MYSQL_ROOT_PASSWORD}
    ports:
      - "8080:8080"
    depends_on:
      db:
        condition: service_healthy

  frontend:
    build: ./frontend
    ports:
      - "5173:80"
    depends_on:
      - backend

  adminer:
    image: adminer
    ports:
      - "8081:8080"
    profiles: ["tools"]

volumes:
  db-data:
```
