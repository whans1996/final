# NOW — 김동환 동시 세션 레인 `way-ui`

> 레인 `way-ui`(worktree `.claude/worktrees/way-ui`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-23 18:11 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/REL-1-readme

## 현재 기능

**REL-1 + UX-17 출시 전 전수 점검** (AC27~AC41) · 브랜치 `feature/REL-1-readme` · 레인 `way-ui`

## 진행
- 고침: 분석 삭제 단추, 지도 탭, 받아쓰기, 마이크, 칸 경계·글자, 따라가는 도움말, 프로젝트 고르기, 챗봇 화면과 근거 찾기(주제를 바꾼 질문), 검색, 팔로우, 화면 이동, 개념 카드 탭, 비회원 체험의 확인 문항(방금 읽은 흐름의 문제, AC41)
- 점검: 다섯 크기 × 두 테마, 회원 행위 45가지, 비공개 접근 60개 주소, 네 관점 여정(비회원·새 회원·회원), 탈퇴, 긴 닉네임, 배포 사이트 챗봇 질문 9개
- 문서: API 명세 07, 화면 그림 28장, 보고서 수치, AI 활용 08 갱신

## 바로 다음 할 일
1. push → PR(develop) → Codex COMPLETE·CI 초록 → 사람이 머지
2. 태그 `deploy-1223b` push → Actions 이미지 → 사람이 서버 전환
3. 재배포 뒤: studymate-demo·final(develop) 새로 분석 → 공개 → `SAMPLE_ANALYSIS_IDS` 바꾸기 → 챗봇 9문항 다시 확인 → 시연 2회
4. 평가표 재채점과 최종 보고

## 막힌 점 / 결정 필요
- 발표 자료(김준섭), 시연 영상, 제출 zip·GitLab push, 머지·서버 전환은 사람 몫

## 주의
- 되돌릴 태그 `deploy-1221b`, DB 백업 `db-20261223-054425.sql.gz`(서버 `~/vibenote-backups`)
- 기존 배포 분석 1~11 삭제는 목록을 보이고 승인받은 뒤에만
