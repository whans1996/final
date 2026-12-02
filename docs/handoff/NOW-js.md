# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-02 18:46 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/SF-2-seed-review-batch2

## 현재 기능

**SF-2 시드 2차 플래그 확인·이해도 표본** · 브랜치 `feature/SF-2-seed-review-batch2` (push함) · spec `docs/specs/SF-2-seed-review-batch2.md` **APPROVED** (12-02) · 로드맵 SF-2 12/10~12/11 (K-3d 의존) · Sonnet/medium. ST-1 B 산출물 PR #326은 12/02 18:13 머지 (ST-1 12/15~ 그대로)

## 진행

- ✅ SF-2 spec 초안 AC1~AC12 (SF-1 형식 재사용). 12-02 사용자 선택: 범위 = 2차 새 카드 + K-3d 재플래그된 SF-1 고친 카드 + SF-1 ✕ 4장 / ✕는 B가 DS-01 근거로 다시 씀 / ③ 없는 카드는 직접 읽고 표본 30%
- ✅ EV-3 사전 분석 `.harness/ev3-prep.md`(커밋 안 함, 크레딧 0): D 하락은 junior↔senior 겹침(H1)·판정기가 whyThisWay 안 봄(H2), 금지 사실 senior 2→9(H3 '다른 선택지 하나 이상'). 채점기가 혼동 행렬·hits 단계·비유일 문항을 안 남김 → EV-3 전 도구 보강 필요(A 파일)
- ✅ 결정로그 12-02 행, 로드맵·WBS SF-2 행, SF-1 spec 9절 "SF-2는 2차 카드만" 주석 (승인 커밋에 포함)

## 바로 다음 할 일

1. (끝남) spec 승인 커밋·push
2. 동환님께 알림(사람이): K-3d ③ 판정 크레딧 위험(약 6,000 필요 vs 잔여 ~400·12/09 만료) + v2 점수 공유(08 1.3절) + EV-3 채점 도구 보강(ev3-prep.md 1절) 누가 할지
3. 12/10 K-3d 머지 뒤 `/implement SF-2`: `git merge origin/develop` → `node scripts/seed-check.mjs --be` → 부록 A 머리 (AC1·AC2)
4. 그 뒤: EV-3 12/15 (새 GMS 키 필요). `../final-v1` worktree는 EV-3 뒤 `git worktree remove --force ../final-v1`

## 막힌 점 / 결정 필요

- SF-2 시작은 K-3d 머지(12/10) 대기

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- Gemini 과금 키는 사용자 명시 승인 없이 쓰지 않는다 (`~/.vibenote/.env`에 지금 김동환 키)
