---
name: npm audit으로 의존성 취약점 확인
category: tooling
difficulty: BEGINNER
reference: https://docs.npmjs.com/cli/commands/npm-audit
prereq: package-lock.json과 npm ci, package.json과 의존성 버전 범위
---

## summary

`npm audit`은 프로젝트가 설치한 패키지(전이 의존성 포함)에 알려진 취약점이 있는지 npm 권고 데이터와 대조해 보여 주는 명령이다. 심각도별로 목록을 주고, `npm audit fix`로 안전한 버전으로 올려 볼 수 있다.

## body

## 핵심
- `npm audit`은 `package-lock.json`에 적힌 설치 버전을 기준으로 취약한 패키지와 심각도(low·moderate·high·critical)를 출력한다.
- `npm audit fix`는 의존성 범위 안에서 고쳐진 버전으로 올린다. 범위를 넘는 큰 변경이 필요하면 `--force`가 따로 필요한데, 호환이 깨질 수 있어 신중히 쓴다.
- `--omit=dev`로 개발 전용 의존성을 빼고 운영에 들어가는 것만 점검할 수 있다. `--audit-level=high`와 함께 쓰면 그 수준 이상일 때만 실패 코드를 돌려줘 CI에 쓰기 좋다.
- `--json`으로 결과를 기계가 읽는 형태로 받는다.

## 주의
- 결과가 곧 실제 위험도는 아니다. 취약한 기능을 내 코드가 쓰는지, 도구 전용인지 따져야 한다.
- `npm audit fix --force`는 주 버전을 올릴 수 있어 빌드·동작이 달라질 수 있다. 테스트를 돌린다.
- 락 파일이 없거나 오래되면 현재 상태를 정확히 반영하지 못한다.

## diagram

flowchart LR
  A[package-lock.json] --> B[npm audit]
  B --> C[권고 데이터 대조]
  C --> D{취약점 있음?}
  D -->|없음| E[통과]
  D -->|있음| F[audit fix·수동 업그레이드]
  F --> G[테스트 재실행]

## practice

- CI에서 `npm audit --omit=dev --audit-level=high`를 돌려 운영 의존성의 높은 위험만 실패로 삼는다.
- `audit fix` 뒤에는 `package-lock.json` 변경을 확인하고 테스트·빌드를 돌린다.
- 고칠 수 없는 경고(고쳐진 버전이 아직 없음)는 이슈로 기록하고 대체 패키지나 완화책을 검토한다.
- AI가 추가한 패키지가 있으면 이름이 실제 패키지인지, 주간 사용량이 정상인지도 같이 본다.

## interview

- **Q. `npm audit`은 무엇을 보고 판단하나요?**
  - 락 파일의 설치 버전을 npm 권고 데이터에 대조해 알려진 취약점이 있는 패키지를 찾는다.
- **Q. `npm audit fix --force`가 위험한 이유는?**
  - 의존성 범위를 넘어 주 버전을 올릴 수 있어 동작이 깨질 수 있다.
- **Q. CI에는 어떻게 넣나요?**
  - `--audit-level`로 기준을 정하고 `--omit=dev`로 운영 의존성만 점검해, 기준 이상이면 빌드를 실패시킨다.

## summary-beginner

npm audit은 건강검진 같아요. 내 프로젝트가 쓰는 부품들을 쭉 검사해서 "이 부품에 문제가 알려졌어요" 하고 알려 줘요.

## summary-junior

락 파일 기준으로 취약 패키지를 심각도별로 보여 준다. `audit fix`로 안전 범위 업그레이드, CI에서는 `--audit-level`·`--omit=dev`로 기준을 정한다. 강제 수정은 테스트와 함께 쓴다.

## summary-senior

audit은 알려진 취약점의 존재를 알리는 신호이지 위험도 판정이 아니다. 도달 가능성, 운영 노출, 고쳐진 버전 유무로 우선순위를 정하고, CI 기준과 예외 관리 절차를 정해야 경고 피로 없이 쓸 수 있다.

## body-beginner

요리하다 보면 재료에 "리콜" 소식이 올 때가 있죠. `npm audit`은 내 프로젝트의 재료 목록(락 파일)을 리콜 목록과 맞춰 보는 명령이에요.

터미널에 `npm audit`이라고 치면 "high 1개, moderate 2개"처럼 결과가 나와요. `npm audit fix`를 치면 자동으로 안전한 버전으로 바꿔 보려고 해요.

## 용어
- **취약점**: 공격에 이용될 수 있는 약점이에요.
- **심각도**: 위험한 정도예요. low부터 critical까지 있어요.
- **전이 의존성**: 내가 직접 설치하지 않았지만 설치한 패키지가 필요로 하는 패키지예요.
- **락 파일**: 설치된 정확한 버전을 적은 `package-lock.json`이에요.

## 언제 보게 되나
- `npm install` 끝에 "N vulnerabilities" 문구가 보일 때 만나요.
- CI에서 audit 단계가 실패했을 때 보게 돼요.

## body-junior

## 예제로 보는 쓰임
1. 예제는 `npm audit --json` 결과를 흉내 낸 객체에서 심각도별 개수를 센다.
2. `failOn`이 `high`이면 high·critical이 하나라도 있을 때 실패로 본다. CI가 `--audit-level=high`로 하는 일과 같다.
3. 실제 CI 명령 예: `npm ci && npm audit --omit=dev --audit-level=high`.
4. 실패하면 `npm audit`의 "fix available" 항목을 보고 `npm audit fix`를 시도하고, 안 되면 직접 버전을 올린다.

## 주의
- 개발 도구(`devDependencies`)의 취약점은 운영에 배포되지 않을 수 있다. 그래도 개발자 PC·CI는 영향을 받을 수 있어 방치하지 않는다.
- `fix` 후 락 파일 변경 범위가 큰지 확인한다.

## body-senior

## 신호의 해석
audit 결과는 "버전이 권고와 일치한다"는 사실이다. 취약 코드 경로를 내 앱이 실제로 타는지는 별도 분석이다. 입력이 신뢰되지 않는 경계(파싱·정규식·요청 처리)의 패키지는 높게, 빌드 도구 내부는 낮게 본다.

## 정책으로 만든다
기준 수준, 예외 허용(만료일 있는 억제 목록), 처리 기한을 팀 규칙으로 둔다. 기준 없이 모두 막으면 개발이 멈추고, 모두 무시하면 신호가 사라진다.

## 한계
고쳐진 버전이 없거나 유지보수가 끊긴 패키지는 audit만으로 해결되지 않는다. 대체 패키지, 벤더링, 사용 범위 축소 같은 설계적 대응이 필요하다. 락 파일 고정과 정기 갱신으로 재현성과 최신성을 균형 있게 유지한다.

## 피할 것
- 경고를 줄이려고 `--force`를 습관적으로 쓰는 것.
- 락 파일을 커밋하지 않아 환경마다 다른 결과가 나오는 것.

## example

```js
// npm audit --json 결과를 흉내 낸 데이터로 CI 기준을 판정한다
const report = {
  vulnerabilities: {
    lodash: { severity: "high", fixAvailable: true },
    minimist: { severity: "moderate", fixAvailable: true },
    "old-lib": { severity: "critical", fixAvailable: false },
  },
};

const order = ["low", "moderate", "high", "critical"];

function summarize(r) {
  const counts = { low: 0, moderate: 0, high: 0, critical: 0 };
  for (const v of Object.values(r.vulnerabilities)) counts[v.severity] += 1;
  return counts;
}

function shouldFail(r, failOn) {
  const min = order.indexOf(failOn);
  return Object.values(r.vulnerabilities).some((v) => order.indexOf(v.severity) >= min);
}

console.log(summarize(report));              // { low: 0, moderate: 1, high: 1, critical: 1 }
console.log(shouldFail(report, "high"));     // true  (CI 실패)
console.log(shouldFail({ vulnerabilities: {} }, "high")); // false
```
