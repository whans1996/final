# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-29 11:20 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-3b-seed-source

## 현재 기능

**K-3b 시드 검수 ③출처 대조 (GMS 판정)** `docs/specs/K-3b-seed-source.md` (**APPROVED** 11-29, AC1~AC11 구현 끝) · 브랜치 `feature/K-3b-seed-source` · PR 없음 · 로드맵 K-3b 11/28~12/02

## 진행

- ✅ AC1~AC11 구현·테스트·문서, verify all·하네스 352 통과
- 🟡 reviewer 실행 중 (결과 대기). 미커밋: SourceJudge.PROMPT_VERSION 주석(판정 방식 버전), spec ⓗ
- 사용자 지시: 머지 직전까지 진행. AC12는 "5장 시범 후 전체" 승인 (11-29, 예상 1,500 크레딧 넘으면 멈추고 묻기)

## 바로 다음 할 일

1. reviewer 지적 반영 → 커밋 `fix(K-3b): …`. 문장 나누기·단락 고르기를 바꾸면 `SourceJudge.PROMPT_VERSION` 확인
2. prompt-evaluator로 `cd backend && LLM_PROVIDER=gms ./gradlew seedSource -Plimit=5` → key-info 잔여 차이로 크레딧 보고 → 전체 85장 → `data/seed/source-check.json` 커밋, `node scripts/seed-check.mjs` ③ 줄
3. 09 DS-05 "85장 판정 결과: (AC12 실행 뒤 기록)" 채우기, 08 1.5에 크레딧 실측
4. `/pr-review` (완료 표시: 로드맵·WBS·간트 K-3b 끝 날짜) → PR 생성 → CI·Codex COMPLETE까지

## 막힌 점 / 결정 필요
- 위험: 영어 문서 약 60장은 단락 고르기가 약할 수 있음 → 85장 판정 뒤 NOT_FOUND 원인 보고 (spec 9절)
- 사람: 노션 초대, F-05b liveTest + #226 실제 LLM 점검(12/08 전), #251 js PC `--move-env`

## 주의
- 공통 파일: backend/build.gradle·application.yml·.github/CODEOWNERS → PR에서 @JoonseobKim
