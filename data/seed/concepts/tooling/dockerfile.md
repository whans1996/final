---
name: Dockerfile과 멀티 스테이지 빌드
category: tooling
difficulty: JUNIOR
reference: https://docs.docker.com/build/building/multi-stage/
ncs: 2001020209_23v6, 2001020214_23v6
---

## summary

멀티 스테이지 빌드는 한 Dockerfile에 `FROM`을 여러 번 써서 빌드 단계와 실행 단계를 나누고, 필요한 결과물만 `COPY --from`으로 최종 이미지에 옮기는 방법이다. 빌드 도구가 빠져 최종 이미지가 작아진다.

## body

## 핵심
- `FROM`마다 새 스테이지가 시작되고, 스테이지마다 다른 베이스 이미지를 쓸 수 있다.
- `COPY --from=<스테이지>`로 앞 스테이지의 파일 중 필요한 것만 가져온다. 가져오지 않은 것은 최종 이미지에 남지 않는다.
- `FROM ... AS build`처럼 스테이지에 이름을 붙이면 번호(0부터) 대신 이름으로 가리킬 수 있다.
- `docker build --target <스테이지>`로 특정 스테이지까지만 빌드한다.

## 주의
- `COPY --from=0`처럼 번호로 가리키면 명령 순서를 바꿨을 때 엉뚱한 스테이지를 가리킨다. 이름을 붙여 쓴다.
- 한 스테이지에서 빌드와 실행을 모두 하면 JDK·Gradle·node 같은 빌드 도구와 중간 산출물이 최종 이미지에 그대로 남는다.
- 레거시 빌더는 대상 스테이지가 의존하지 않는 스테이지까지 모두 처리한다. BuildKit은 필요한 스테이지만 빌드한다.

## summary-beginner

멀티 스테이지 빌드는 공장에서 제품을 만든 뒤 완성품만 상자에 담아 보내는 방식이에요. 만드는 데 쓴 큰 도구들은 공장에 두고, 실행에 필요한 것만 이미지에 넣어요.

## summary-junior

Dockerfile에 `FROM <이미지> AS <이름>`으로 스테이지를 여럿 두고, 마지막 스테이지에서 `COPY --from=<이름>`으로 빌드 결과만 복사한다. `--target`으로 중간 스테이지까지만 빌드할 수도 있다.

## summary-senior

빌드 환경과 실행 환경을 한 파일 안에서 분리해 최종 이미지를 작고 단순하게 만든다. 대신 스테이지 사이에 무엇을 넘길지를 직접 골라야 하고, 빠뜨린 파일은 실행 시점에야 드러난다.

## body-beginner

이사할 때 공구함까지 새집에 가져갈 필요는 없죠. 멀티 스테이지 빌드도 같아요. 첫 번째 단계에서는 JDK나 Node 같은 큰 도구로 프로그램을 만들고, 두 번째 단계에서는 완성된 결과물만 옮겨 담아요. 그러면 최종 이미지에는 실행에 필요한 것만 남아 크기가 작아져요. Dockerfile에서는 `FROM`이 나올 때마다 새 단계가 시작되고, `COPY --from=단계이름`으로 앞 단계에서 만든 파일을 가져와요. 스프링 부트 jar나 Vue 빌드 결과를 컨테이너로 배포할 때 보게 돼요.

## 용어
- Dockerfile: 이미지를 어떻게 만들지 적은 설명서예요.
- 이미지: 프로그램과 실행 환경을 통째로 묶은 꾸러미예요.
- 스테이지: Dockerfile 안의 한 단계예요. `FROM`으로 시작해요.

## body-junior

## 순서
1. 빌드 스테이지: `FROM eclipse-temurin:21-jdk AS build`처럼 빌드 도구가 있는 이미지로 시작해 소스를 복사하고 빌드한다.
2. 실행 스테이지: 새 `FROM`으로 실행에 필요한 가벼운 이미지를 고른다.
3. `COPY --from=build`로 결과물(jar, `dist/`)만 가져온다.
4. 실행 명령을 적는다. 최종 이미지는 마지막 스테이지 기준이다.

## 왜 이 순서인가
실행 스테이지가 빌드 스테이지의 결과를 복사하려면 빌드 스테이지가 먼저 정의되어 있어야 한다. 그리고 실행 스테이지는 빈 상태에서 시작하므로, 넘기지 않은 빌드 도구와 중간 파일은 자연스럽게 빠진다.

## 쓸 만한 기능
- `docker build --target build -t app-build .`: 빌드 스테이지까지만 만들어 디버깅하거나 테스트 스테이지를 따로 돌린다.
- `COPY --from=nginx:latest ...`: 다른 이미지에서도 파일을 가져올 수 있다. 필요하면 Docker가 내려받는다.
- `FROM build AS test`: 앞 스테이지를 이어받아 공통 베이스를 재사용한다.

## 주의
- `COPY --from` 경로는 앞 스테이지 안의 경로다. 빌드 결과 위치를 잘못 적으면 빌드가 실패하거나 빈 이미지가 된다.

## body-senior

## 설계 의도
멀티 스테이지 빌드는 빌드 환경과 실행 환경을 한 Dockerfile 안에서 분리한다. 빌드용 이미지를 따로 만들고 결과를 꺼내 옮기는 별도 스크립트가 없어도 되니 파일 하나로 읽고 관리할 수 있다. 대가는 스테이지 사이 경계를 직접 설계해야 한다는 점이다. 무엇을 복사할지 빠뜨리면 실행할 때 비로소 드러난다.

## 다른 선택지
- 디버그용 스테이지와 가벼운 운영용 스테이지를 같은 파일에 두고 `--target`으로 고른다. 테스트 데이터가 든 테스트 스테이지도 같은 방식이다.
- 공통 도구를 깐 스테이지를 만들고 `FROM <스테이지> AS <새 이름>`으로 여러 스테이지가 이어받게 해 중복을 줄인다.

## 위험
- 빌더에 따라 동작이 다르다. 레거시 빌더는 `--target` 앞의 스테이지를 의존 여부와 상관없이 모두 처리하므로 필요 없는 작업까지 돈다. BuildKit은 대상이 의존하는 스테이지만 빌드한다.
- 번호로 스테이지를 가리키는 코드는 스테이지를 추가하거나 순서를 바꾸는 순간 조용히 다른 스테이지를 가리킨다. AI가 만든 Dockerfile에서 `--from=0`이 보이면 이름으로 바꾼다.

## diagram
flowchart LR
  D[Dockerfile] -->|docker build| I[이미지]
  I -->|docker run| C1[컨테이너 1]
  I -->|docker run| C2[컨테이너 2]
  subgraph 이미지 층
    L1[기반 이미지]
    L2[의존성 설치]
    L3[앱 코드 복사]
  end

## practice
- 자주 안 바뀌는 단계(의존성 설치)를 위에, 자주 바뀌는 단계(코드 복사)를 아래에 둬 빌드 캐시를 살린다.
- 멀티 스테이지로 빌드 도구는 빼고 실행에 필요한 것만 최종 이미지에 담는다.
- .dockerignore로 불필요한 파일과 비밀 파일이 이미지에 들어가지 않게 한다.
- 기반 이미지 버전을 고정해 같은 결과가 나오게 하고, 루트가 아닌 사용자로 실행한다.

## interview
- **Q. 이미지와 컨테이너의 차이는요?**
  - 이미지는 실행에 필요한 것을 담은 읽기 전용 틀이고, 컨테이너는 그 이미지를 실행한 프로세스다.
- **Q. Dockerfile 명령 순서가 왜 중요하죠?**
  - 각 줄이 층으로 캐시되어, 위쪽이 바뀌면 아래 층을 모두 다시 만들기 때문이다.
- **Q. 멀티 스테이지 빌드의 이점은요?**
  - 빌드용 도구를 최종 이미지에서 빼서 크기와 공격 면을 줄인다.

## example

```dockerfile
# backend/Dockerfile  (Spring Boot + Gradle)

# 1단계: 빌드 (JDK와 Gradle이 있는 이미지)
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY . .
RUN ./gradlew bootJar --no-daemon

# 2단계: 실행 (JRE만 있는 이미지, 빌드 도구는 들어오지 않는다)
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/build/libs/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

```dockerfile
# frontend/Dockerfile  (Vue + Vite)

# 1단계: 빌드 (lock 파일 그대로 설치 후 정적 파일 생성)
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

# 2단계: 정적 파일만 nginx로 서빙
FROM nginx:alpine
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
```
