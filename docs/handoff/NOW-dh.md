# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-30 12:15 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-3c-seed-batch1

## 현재 기능

**K-3c 시드 1차: 판정 보완 + 145장 수준별 절 + 플래그 목록** · spec `docs/specs/K-3c-seed-batch1.md` APPROVED (11-30) · 브랜치 `feature/K-3c-seed-batch1` · 로드맵 K-3c 12/01~12/03 (넘겨주기 A→B 12/03 → SF-1)

## 진행

- ✅ 코드 AC 완료 (BE seedsource·llm 113 통과, Node seed 테스트 통과): AC1 ADVICE(`SourceJudge.VERDICTS`·`judge.md`·스키마 enum·mock fixture) · AC2 분모 = 전체 − ADVICE · AC3 `seed-source-v2`, Node v1 낡음 경고·문장 분포(ADVICE 칸)·"③ ADVICE 50% 이상" 절 · AC4 `open.chars`, `③ 본문 짧음` (<3000, reference 바뀐 결과도 봄) · AC8 `① 수준별 절 없음` 경고(format.mjs) · AC9 `dockerfile` 검사 안 함 · AC12 `scripts/lib/seed/sample.mjs` 이해도 표본(report.md·report.json `sample`)
- ✅ AC6 DS-01 9곳 등록 (datasets.json·산출물 09). 라이선스: React·TypeScript·npm CC BY 4.0, Vite MIT, Docker Apache-2.0, Git 매뉴얼 GPL-2.0(직접 작성), Gradle·Pro Git CC BY-NC-SA·MySQL Oracle(링크만), RFC IETF TLP 5.0. 호스트: react.dev·www.typescriptlang.org·vite.dev·docs.docker.com·git-scm.com·docs.gradle.org·docs.npmjs.com·dev.mysql.com·www.rfc-editor.org
- ✅ AC5 reference 15장 교체 → judge=none 실측 모두 ≥3,000자 (예외 없음, spec 9절). source-check.json에 chars 85장 기록, R__seed_concepts.sql 재생성
- 실제 85장: 판정 낡음 85(v1), 수준별 절 없음 85, 표본 21장 — 예상대로

## 바로 다음 할 일

1. AC7·AC8 원고: 새 6종 각 9장 + mybatis +2·security +4, 145장 6칸 (카테고리별 서브에이전트). 먼저 후보 표: dev 저장소 DS-02-01~03의 import·어노테이션·설정 키 빈도 + 새 카테고리 공식 문서 목차 (eval DS-02-05~10·DS-03·DS-04 읽지 않음), 카드 형식은 기존 카드(예: data/seed/concepts/spring/aop.md) 참고

## 막힌 점 / 결정 필요
- 위험: 수준별 절 870개 + 새 60장을 3일 안에 → 12/02 저녁에 원고가 늦으면 사용자에게 알림 (spec 9절)
- GMS 약 9,000 크레딧 (잔여 27,302, 11-29 기준) — 실행은 사람 요청으로만

## 주의
- `verify.mjs be --tests` 요약이 실패 수를 잘못 셈 (11-30 red: 실제 9개, 요약 1개) → 하네스 follow-up 이슈 후보
- 후속 #278 (느린 PC 시간 기준 테스트 2개), #266 (Gradle 러너 한글 출력 → `iconv`)
- pre-push 전체 검증이 이 PC에서 7~22분
