# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-22 09:16 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-13-ux-research

## 현재 기능

**UX-13 학습 UX 레퍼런스 조사 → FR-1 시안·정본 보강** · 브랜치 `feature/UX-13-ux-research` (develop f710f2ce 위, 커밋 3개 a6d34652·777a5600·efd343c6, push·PR 전) · Opus/medium

## 진행
- ✅ 조사 문서 `docs/specs/FR-1-ui-research.md`: 레퍼런스 22개(학습 연구·엘리스·구름·코드잇·Yoodli·Exponent·Python Tutor·explainshell·jwt.io 등), 원칙 8, 화면별 개선안(필수/있으면 좋음/발표 뒤), 안티패턴, 출처
- ✅ 발표 전 필수 7가지 반영: 정본 9.3절 표 + 4.3(힌트 사다리)·4.8(단계 목적 이름·줄 범위·"왜?" 질문 먼저)·5.3("다음 답에서 하나만"·지표 접기)·5.6(다음 할 일 하나)·13절 ⑤(확신 3단계) / 시안 ④⑤⑥⑨⑫⑯
- ✅ 시안에 정본 움직임 재생 추가(화면별 "▶ 움직임 다시 보기"·"동작 줄이기", ④⑫ 스텝퍼 1~4단계 넘기기). `file://`은 스크립트가 막혀 `cd docs/specs && python3 -m http.server 8765`로 연다. 앞으로 시안을 바꾸면 움직임도 같이(사용자 12-22)
- ✅ 시안 넘침 검사(JS, 6화면 0건) + ④⑥ 눈 확인
- ✅ 로드맵·WBS·간트 UX-13 행, 결정로그 행

## 바로 다음 할 일
1. 사용자 승인 뒤 push + PR (`Roadmap: UX-13`, A(@whans1996) 멘션: FR-1d 스텝퍼·1c 서랍·1e 말하기·1g 대시보드에 해당). CI·Codex COMPLETE → 사람 머지
2. 머지 뒤 WBS 행 🔄→✅·간트 :active→:done, PR 번호 기입
3. 원본 캔버스(https://claude.ai/artifact/7CQXgGSAGTnzAS7LkJDNzG)는 이번에 안 고침 — 정본·HTML이 우선

## 막힌 점 / 결정 필요
- 없음 (PR 열지 여부만 사용자 확인)
- 로컬: BE `local,demo`를 develop 코드로 재시작(12-22 09:16), FE 5173, 시안 서버 8765

## 주의
- 수준 이름은 입문·주니어·숙련. 과금 LLM 금지. "왜?" 질문 문장은 응답 데이터에 있을 때만(없으면 바로 보임) — A 구현 판단
