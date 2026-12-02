# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-02 18:05 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/ST-1-b-deliverables-sync

## 현재 기능

**ST-1 B 산출물 미리 맞추기 (03·09·Schema.sql)** · 브랜치 `feature/ST-1-b-deliverables-sync` · 로드맵 ST-1(12/15~12/20)의 B 몫 중 지금 어긋난 것만. EV-1r·EV-2는 PR #325 머지(12/02 18:01 KST, 로드맵 날짜와 같아 재조정 없음)

## 진행

- ✅ `907bd4e0` 03 ERD 머리말 V1~V24·테이블 34개, 이력 표 V23 위치·V24 추가 / `Schema.sql` 재생성(34개, 재적용 검증 통과) / 09 12-02 EV-1r·EV-2 이력·남은 것 EV-3 / 04 WBS "이 PR" → #325
- 확인함: 06 화면설계서 SC-01~31 모두 스크린샷 있음, 09 DS-01~09 = `datasets.json`
- #267: PR #270 머지 뒤 김동환 dh-home 확인 대기 (댓글 답 없음) → 손댈 것 없음

## 바로 다음 할 일

1. push → PR (본문 `Roadmap: ST-1`, 산출물만 바뀜) → CI·Codex 루프 → 머지
2. 동환님께 v2 점수 공유 (08 1.3절 "4차 프롬프트 평가" 표)
3. 다음: SF-2 12/10 (K-3d 넘겨받기), EV-3 12/15 (새 GMS 키 필요). K-2a가 V25를 머지하면 ERD·Schema.sql은 A PR이 고친다. `../final-v1` worktree는 EV-3 뒤 `git worktree remove --force ../final-v1`

## 막힌 점 / 결정 필요

- 없음

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- Gemini 과금 키는 사용자 명시 승인 없이 쓰지 않는다 (`~/.vibenote/.env`에 지금 김동환 키)
