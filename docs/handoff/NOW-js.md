# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 18:43 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/CD-1b-tailwind-rest

## 현재 기능

**CD-1b B 나머지 화면 Tailwind 이전·다크 확인** `docs/specs/CD-1b-tailwind-rest.md` (**APPROVED** 11-29, /pr-review 중) · 브랜치 `feature/CD-1b-tailwind-rest` · 로드맵 CD-1b 11/30~12/02 · PR 아직 없음

## 진행

- ✅ AC1~AC9 구현·ui-verifier·스크린샷 23장 (bc4cac6·e6db7f1·5e1cc41)
- ✅ /pr-review 2단계: verify all 통과, reviewer 반드시 수정 0, 권장 5건 반영 중
- ✅ 권장 1~4 6b62b49 (16진 색 정규식 4·8자리 + 테스트, th text-start 제거, 탭·480px 이유 주석)
- ⏳ 권장 5: 다크 데스크톱 7장(SC-02·03·14·16·17·18·20 편집) ui-verifier 촬영 중 → `docs/산출물/screens/CD-1b-SC-xx-*-dark-desktop.png`
- PR 설명 초안 `.harness/pr-CD-1b.md` (## 스크린샷은 SCREENSHOTS 자리표시)
- ⏳ AC10·AC11 #205: A 답 없음 → 구현 안 함

## 바로 다음 할 일

1. 7장이 있으면 `docs/산출물/06-화면설계서.md` 해당 SC 표(175·192·621·695·731·755·984줄 근처)를 3칸(라이트 데스크톱 | 다크 데스크톱 | 다크 모바일)으로 바꾸고 `docs(CD-1b): 다크 데스크톱 스크린샷 7장` 커밋
2. `git push -u origin feature/CD-1b-tailwind-rest` (timeout 600000) → `node scripts/pr-screens.mjs SC-02 SC-03 SC-14 SC-15 SC-16 SC-17 SC-18 SC-19 SC-20` 출력으로 SCREENSHOTS 교체 → 사용자 확인 후 `gh pr create --base develop --title "feat(CD-1b): B 나머지 화면 Tailwind 이전·다크 확인" --body-file .harness/pr-CD-1b.md`
3. Codex 루프 (`node scripts/codex-review.mjs <PR> --request --wait --status` 백그라운드)
4. 머지 뒤 로컬 테스트 데이터 정리: 회원 `cd1b-a@example.com`(id 20, ADMIN)·`cd1b-b@example.com`(id 21) 탈퇴, 글 7 삭제 (비번 `Passw0rd!`)

## 막힌 점 / 결정 필요
- #205 흡수 합의 대기 (A)
- 관리 메뉴 "개념 카드"가 /admin/concepts/new·edit에서 활성 표시 안 됨 (이전 전에도 같음, 범위 밖)

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다.**
- 공통 파일 변경 → PR에서 @whans1996 멘션 (초안에 있음). 로컬에 BE·FE dev·preview(4173) 떠 있음
