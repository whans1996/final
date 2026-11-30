---
name: package-lock.json과 npm ci
category: tooling
difficulty: JUNIOR
reference: https://docs.npmjs.com/cli/v11/configuring-npm/package-lock-json
---

## summary

`package-lock.json`은 실제로 설치된 의존성 트리를 정확한 버전까지 기록한 파일이다. 커밋해 두면 팀원·CI·배포 환경이 같은 트리를 설치하고, `npm ci`는 이 파일 그대로 깨끗하게 설치한다.

## body

## 핵심
- npm은 `node_modules` 트리나 `package.json`을 바꿀 때마다 `package-lock.json`을 자동으로 만들거나 고친다.
- 각 패키지의 정확한 `version`, 받아 온 위치 `resolved`, 내용 검증용 해시 `integrity`가 `packages` 아래에 기록된다.
- 이 파일은 저장소에 커밋하도록 만들어졌다. diff로 의존성 트리 변화를 리뷰할 수 있다.
- `npm ci`는 lock 파일이 있어야 동작하고, 기존 `node_modules`를 지운 뒤 lock 파일대로 설치한다.

## 주의
- **lock 파일을 커밋하지 않으면** `package.json`의 범위만 남아 사람마다, CI마다 다른 버전이 깔릴 수 있다.
- `npm ci`는 `package.json`과 lock 파일이 어긋나면 lock 파일을 고치지 않고 오류로 멈춘다. 의존성을 바꿨다면 `npm install`로 lock 파일을 갱신해 함께 커밋한다.
- lock 파일을 손으로 고치지 않는다. 바꿀 일이 있으면 npm 명령으로 바꾼다.

## summary-beginner

`package-lock.json`은 "지금 이 정확한 버전들을 설치했어"라는 영수증이에요. 이걸 같이 올려 두면 팀원 컴퓨터와 서버에도 똑같은 버전이 깔려요.

## summary-junior

`package-lock.json`은 `packages` 항목마다 `version`·`resolved`·`integrity`를 기록해 같은 트리를 재현한다. `npm ci`는 이 파일만 보고 `node_modules`를 새로 설치하며, `package.json`과 어긋나면 실패한다.

## summary-senior

`package.json`의 범위와 실제 설치 결과를 분리해, 범위로 유연성을 얻으면서도 lock 파일로 재현성을 얻는다. 대가는 lock 파일 diff를 리뷰하고 충돌을 다루는 관리 비용이다.

## body-beginner

`package.json`이 "밀가루 1kg 정도"라고 적은 장보기 목록이라면, `package-lock.json`은 실제로 산 물건의 영수증이에요. 어느 가게의 어떤 상품을 정확히 몇 g 샀는지까지 적혀 있죠. 영수증을 같이 넘겨주면 다른 사람도 똑같은 물건을 살 수 있어요. 그래서 이 파일은 꼭 Git에 함께 올려요. `npm ci`는 영수증만 보고 그대로 장을 다시 보는 명령이라, 서버나 CI처럼 매번 같은 결과가 필요한 곳에서 써요. `npm install`을 하고 나서 이 파일이 크게 바뀌어 있는 걸 보게 되는데, 그건 정상이에요.

## 용어
- lock 파일: 실제 설치된 정확한 버전을 고정해 두는 파일이에요.
- `npm ci`: lock 파일 그대로 처음부터 깨끗하게 설치하는 명령이에요.
- `integrity`: 받은 파일이 바뀌지 않았는지 확인하는 해시 값이에요.

## body-junior

## 언제 무엇이 바뀌나
- `npm install 패키지`·`npm uninstall` 등으로 트리나 `package.json`이 바뀌면 npm이 lock 파일도 함께 고친다.
- 줄바꿈과 들여쓰기는 `package.json`에서 추론해 두 파일을 맞춘다.
- 루트 프로젝트는 `packages`의 빈 문자열 키(`""`)로 기록된다. `dev`·`optional`·`devOptional` 표시는 그 패키지가 어느 의존성 트리에 속하는지 알려 준다.

## npm ci 순서
1. lock 파일(`package-lock.json` 또는 `npm-shrinkwrap.json`)이 있는지 본다. 없으면 실패한다.
2. `package.json`과 lock 파일이 맞는지 본다. 어긋나면 고치지 않고 오류로 멈춘다.
3. 기존 `node_modules`를 지운다.
4. lock 파일대로 설치한다. `package.json`과 lock 파일은 건드리지 않는다.

이 순서라서 CI에서는 "lock 파일이 낡았다"는 사실이 바로 실패로 드러난다. 개별 패키지를 추가하는 용도로는 쓸 수 없다.

## 주의
- 의존성을 바꾼 PR에 `package.json`만 있고 lock 파일이 빠지면 CI의 `npm ci`가 실패한다. 두 파일을 같은 커밋에 넣는다.
- `npm ci --omit=dev`는 dev 의존성을 lock 파일에는 둔 채 설치만 건너뛴다.

## body-senior

## 설계 의도
범위(`package.json`)와 결과(`package-lock.json`)를 나눠, 업데이트할 때는 범위 안에서 새 버전을 받고 평소에는 기록된 트리를 그대로 재현한다. 사람이 읽을 수 있는 형식이라 의존성 변화가 PR diff에 드러나는 것도 의도다.

## 다른 선택지
- `npm-shrinkwrap.json`: 형식은 같지만 배포 패키지에 함께 실을 수 있다. `package-lock.json`은 배포되지 않고 루트가 아닌 곳에서는 무시된다. 둘 다 있으면 shrinkwrap이 우선한다. 앱 저장소에는 보통 `package-lock.json`이면 된다.
- 숨은 lock 파일 `node_modules/.package-lock.json`(npm v7 이후)은 트리 정보 캐시다. `node_modules`를 손으로 고쳤다면 이 파일을 지워야 한다.

## 위험
- `lockfileVersion`은 npm 버전에 따라 다르다(v5·v6은 1, v7·v8은 2, v9 이후는 3). 팀원끼리 npm 메이저 버전이 다르면 lock 파일 형식이 오가며 큰 diff가 생길 수 있다.
- `npm ci`는 `NODE_ENV=production`이면 기본으로 dev 의존성을 빼고 설치한다. 빌드에 dev 도구가 필요한 단계에서는 이 환경 변수를 확인한다.

## example

```bash
# 1) 의존성을 추가하면 package.json과 package-lock.json이 함께 바뀐다
npm install axios
npm install -D vitest
git add package.json package-lock.json
git commit -m "build(fe): axios, vitest 추가"

# 2) 팀원·CI·Docker 빌드에서는 lock 파일 그대로 깨끗하게 설치
npm ci

# 3) package.json만 고치고 lock 파일을 갱신하지 않았다면 npm ci가 실패한다
#    → npm install 로 lock 파일을 맞춘 뒤 두 파일을 같이 커밋한다
npm install
git status

# 4) 운영 이미지처럼 dev 의존성이 필요 없을 때
npm ci --omit=dev
```
