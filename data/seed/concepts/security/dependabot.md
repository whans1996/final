---
name: Dependabot 경고와 업데이트 PR
category: security
difficulty: JUNIOR
reference: https://docs.github.com/en/code-security/dependabot/dependabot-alerts/about-dependabot-alerts
prereq: package.json과 의존성 버전 범위, 풀 리퀘스트와 코드 리뷰
---

## summary

Dependabot은 저장소가 쓰는 라이브러리에 알려진 취약점이 있으면 경고를 띄우고, 고쳐진 버전으로 올리는 PR을 자동으로 만들어 주는 GitHub 기능이다. 경고(alerts)와 버전 업데이트(version updates)는 따로 설정한다.

## body

## 핵심
- **Dependabot 경고**는 의존성 그래프에서 알려진 취약점(권고 데이터베이스)과 일치하는 라이브러리를 찾아 알린다.
- **보안 업데이트**는 취약점이 있는 의존성을 고친 버전으로 올리는 PR을 자동으로 연다.
- **버전 업데이트**는 취약점과 무관하게 정해진 주기로 새 버전 PR을 만든다. 저장소의 `dependabot.yml` 파일로 설정한다.
- PR이 열리면 CI가 돌아 기존 테스트가 통과하는지 확인할 수 있다.

## 주의
- 경고가 곧 "내 코드가 공격받는다"는 뜻은 아니다. 취약한 기능을 실제로 쓰는지, 개발 도구에서만 쓰는지 판단해야 한다.
- 업데이트 PR을 테스트 없이 합치면 호환성 문제가 생길 수 있다. 특히 주 버전(major) 변경은 동작이 달라질 수 있다.
- PR이 너무 많이 열리면 묶음 설정(그룹)이나 주기로 줄인다.

## diagram

flowchart LR
  A[취약점 권고 공개] --> B[Dependabot 경고]
  B --> C[업데이트 PR 자동 생성]
  C --> D[CI 테스트]
  D --> E{통과?}
  E -->|예| F[리뷰 후 머지]
  E -->|아니오| G[호환 문제 수정]

## practice

- 경고가 오면 심각도·사용 여부를 보고 우선순위를 정하고, 보안 PR은 가능하면 빨리 처리한다.
- 업데이트 PR은 변경 내역(릴리스 노트)과 CI 결과를 확인한 뒤 사람이 머지한다.
- `dependabot.yml`로 주기(주 1회 등)와 묶음을 정해 PR 소음을 줄인다.
- 개발 도구에서만 쓰는 라이브러리 경고는 위험이 낮아도 기록해 두고 정기 업데이트에 포함한다.

## interview

- **Q. Dependabot 경고와 버전 업데이트의 차이는?**
  - 경고·보안 업데이트는 알려진 취약점 때문에, 버전 업데이트는 정해진 주기로 새 버전을 따라가기 위해 PR을 만든다.
- **Q. 경고가 뜨면 바로 올려도 되나요?**
  - 테스트로 호환성을 확인하고, 주 버전 변경이면 변경 내역을 읽는다. 취약 기능 사용 여부도 평가한다.
- **Q. 의존성 취약점에 대응하는 다른 수단은?**
  - `npm audit` 같은 도구를 CI에서 돌리고, 락 파일로 설치 버전을 고정해 재현성을 확보한다.

## summary-beginner

Dependabot은 가게의 유통기한 점검원 같아요. 쓰고 있는 재료(라이브러리)에 문제가 알려지면 알려 주고, 새 재료로 바꾸는 주문서(PR)까지 만들어 줘요.

## summary-junior

취약점이 알려진 의존성을 경고하고 보안 업데이트 PR을 만든다. 버전 업데이트는 `dependabot.yml`로 주기를 정한다. CI 결과와 변경 내역을 보고 사람이 머지하며, 실제 영향 여부를 판단한다.

## summary-senior

Dependabot은 의존성 위험 관리를 자동화하지만 판단은 사람 몫이다. 도달 가능성 평가, 주 버전 변경의 호환성 검증, PR 소음 관리, 우선순위 정책을 갖춰야 의미 있는 신호가 된다.

## body-beginner

우리 프로젝트는 남이 만든 부품(라이브러리)을 많이 써요. 어느 날 그 부품에 "이 버전은 위험해요"라는 소식이 나올 수 있어요. Dependabot이 그 소식을 알려 주고, 안전한 버전으로 바꾸는 요청서(PR)를 만들어요.

요청서는 자동 승인이 아니에요. 테스트가 통과하는지 보고 사람이 합쳐요.

## 용어
- **의존성**: 내 프로젝트가 가져다 쓰는 외부 라이브러리예요.
- **취약점**: 공격에 이용될 수 있는 약점이에요.
- **PR**: 코드 변경을 합쳐 달라는 요청이에요.
- **주 버전(major)**: 버전 숫자의 첫째 자리예요. 바뀌면 동작이 달라질 수 있어요.

## 언제 보게 되나
- GitHub 저장소 Security 탭이나 메일에 경고가 올 때 만나요.
- `dependabot/npm_and_yarn/...` 이름의 PR이 열려 있을 때 보게 돼요.

## body-junior

## 예제로 보는 쓰임
1. 예제의 `advisories`는 취약점 권고를 흉내 낸 목록이다. "버전 4.17.21 미만"처럼 영향 범위가 있다.
2. `isVulnerable`은 설치 버전이 그 범위 안인지 비교한다. 실제 도구가 하는 핵심 비교다.
3. `dependabot.yml`은 주기·생태계를 정한다(예제의 주석 참고).
4. 처리 순서: 경고 확인 → 업데이트 PR의 CI 확인 → 변경 내역 읽기 → 머지.

## 주의
- 버전 비교를 문자열로 하면 `10.0.0`이 `9.0.0`보다 작게 나온다. 숫자로 나눠 비교해야 한다.
- 락 파일(`package-lock.json`)이 PR에서 함께 바뀌는지 확인한다. 설치 버전을 정하는 것은 락 파일이다.

## body-senior

## 신호 대 잡음
경고를 모두 같은 우선순위로 다루면 피로가 쌓인다. 심각도, 취약 기능의 도달 가능성, 운영 노출 여부로 분류하고, 개발 전용 의존성은 낮은 우선순위로 모아 처리한다.

## 호환성 방어선
업데이트 PR의 신뢰는 테스트가 만든다. 커버리지가 낮은 영역의 라이브러리는 올리기 전에 테스트를 보강하거나 단계적으로 올린다. 그룹 업데이트로 연관 패키지를 함께 올리면 중간 불일치를 줄인다.

## 공급망 관점
의존성 자동 업데이트는 새 코드를 저장소로 가져오는 경로이기도 하다. 변경 내역을 읽고, 전이 의존성의 갑작스러운 변화에 주의하며, 권한이 큰 CI 비밀을 PR 검증에 노출하지 않는다.

## 피할 것
- 경고 무시나 일괄 자동 머지.
- 락 파일 없이 버전 범위만 믿는 것.

## example

```js
// 취약점 권고와 설치 버전을 비교하는 흉내
const advisories = [
  { name: "lodash", below: "4.17.21", severity: "high" },
  { name: "axios", below: "1.6.0", severity: "moderate" },
];
const installed = { lodash: "4.17.15", axios: "1.7.2" };

function parse(v) {
  return v.split(".").map(Number);
}
function isLess(a, b) {          // 문자열이 아니라 숫자로 비교한다
  const [x, y] = [parse(a), parse(b)];
  for (let i = 0; i < 3; i++) {
    if (x[i] !== y[i]) return x[i] < y[i];
  }
  return false;
}
function isVulnerable(adv) {
  return isLess(installed[adv.name], adv.below);
}

for (const adv of advisories) {
  if (isVulnerable(adv)) console.log(`경고: ${adv.name} ${installed[adv.name]} (${adv.severity})`);
}
// 경고: lodash 4.17.15 (high)

// dependabot.yml (참고)
// version: 2
// updates:
//   - package-ecosystem: "npm"
//     directory: "/"
//     schedule: { interval: "weekly" }
```
