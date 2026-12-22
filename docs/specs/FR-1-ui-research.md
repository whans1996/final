# FR-1 학습 UX 레퍼런스 조사 (12-22)

| 항목 | 값 |
|---|---|
| 상태 | 조사 결과 (UX-13, B 김준섭). "발표 전 필수"는 정본 `FR-1-ui.md` 9.3절·해당 부품 절과 시안 `FR-1-ui-mockup-1.html`에 반영 |
| 범위 | 12-21에 조사한 레퍼런스(9.1·9.2절: Codemaps·AppMap·Sourcetrail·CodeViz·CodeBoarding·GitDiagram·CodeTour·Swimm·Brilliant·Execute Program·Duolingo·Scrimba·Mayer)는 반복하지 않는다 |
| 근거 표시 | **연구** = 논문·메타분석 / **벤더** = 회사 자기 서술 / **후기** = 사용자 리뷰·언론 / **미확인** = 2차 출처끼리 엇갈리거나 원문 미확인. 수치는 출처 그대로, 원문을 열지 못한 것은 "미확인" |
| 제약 | 12/23 리허설·12/24 발표. 방 네 개·잠금 없음·순위표/XP 없음·3D 없음·움직임은 순서·상태만·사실/AI 구분·WCAG AA·375·유료 이미지 생성 없음 |

## A. 레퍼런스 표

| # | 이름 + 링크 | 분야 | 확인한 핵심 화면·기능 | 우리가 빌릴 것 | 시안 | 근거 |
|---|---|---|---|---|---|---|
| 1 | [PRIMM](https://static.raspberrypi.org/files/curriculum/quickreads/11-Pedagogy_Summary_PRIMM_V4_2023.pdf) (Sentance·Waite·Kallia 2019) | 프로그래밍 교수법 | Predict → Run → Investigate → Modify → Make. "쓰기 전에 읽기", 남의 동작하는 코드부터 | 우리 흐름 8걸음이 P·R·I에 해당함을 정본에 명시. Investigate = 추적·주석 달기 → ④ "왜?"를 먼저 생각하게 | ②④ | 연구 (교사 면담 중심) |
| 2 | [Subgoal labels](https://par.nsf.gov/servlets/purl/10171483) (Morrison·Margulieux·Guzdial 2015 외) | 학습 연구 | 풀이 예제의 단계마다 "무엇을 이루는 단계인지" 이름을 붙이면 문제 풀이 전이가 좋아짐(조건에 따라 엇갈림) | 스텝퍼 단계 이름을 층 이름("서비스")이 아니라 **목적**("두 저장을 한 묶음으로")으로 | ④⑫⑮ | 연구 |
| 3 | [Bisra et al. 2018 자기 설명 메타분석](https://doi.org/10.1007/s10648-018-9434-x) | 학습 연구 | 64개 연구, 평균 g = 0.55. 질문형 프롬프트 g = 0.56, 미리 방향을 준 프롬프트 g = 0.70 ([요약표](https://www.clearinghouse.edu.tum.de/wp-content/uploads/2023/09/KR_25_ENG_Table.pdf)) | ④ "왜?" 설명을 바로 보이지 않고 **질문 + 방향 한 줄**("두 저장 중 하나만 성공하면?")을 먼저, 누르면 AI 설명 | ④⑫⑥ | 연구 |
| 4 | [Richland·Kornell·Kao 2009 사전 시험 효과](https://pubmed.ncbi.nlm.nih.gov/19751074/) | 학습 연구 | 읽기 전에 문제를 풀게 하면(틀려도) 나중 성적이 오름. 문제를 본 것 때문이 아니라 **답하려 한 것** 때문 | ② 예측 질문·4.6 예측 카드 유지 근거. "보기만" 하는 미리 보기로 바꾸지 않는다 | ②④ | 연구 |
| 5 | [Butterfield·Metcalfe 과잉 교정 효과](https://pmc.ncbi.nlm.nih.gov/articles/PMC3079415/) | 학습 연구 | **확신하고 틀린** 답이 피드백 뒤 더 잘 고쳐짐(놀람이 주의를 끈다). 고쳐지지 않으면 [1주 뒤 다시 나옴](https://pubmed.ncbi.nlm.nih.gov/21989771/) | ⑯ 답 고르기 전에 **확신 3단계**, 확신+오답이면 "확신했는데 틀린 문제는 오래 기억돼요" + 복습 큐 우선 | ⑯ | 연구 |
| 6 | [Roediger·Karpicke 2006](https://pubmed.ncbi.nlm.nih.gov/16507066/) · [Dunlosky 2013](https://www.psychologicalscience.org/publications/journals/pspi/learning-techniques.html) | 학습 연구 | 시험 보기·분산 연습 = 효용 "높음", 다시 읽기·밑줄 = "낮음". 2일·1주 뒤에는 시험 본 쪽이 더 기억 | 복습 정거장·n/5 유지. 설명을 다시 읽게 하는 "요약 보기" 대신 짧은 인출 | ⑮⑯⑨ | 연구 |
| 7 | [Backward fading](https://typeset.io/pdf/from-example-study-to-problem-solving-smooth-transitions-15tfd8h0l4.pdf) (Renkl·Atkinson 2002) · [적응형 fading](https://repositories.cdlib.org/content/qt27j4x4r8/qt27j4x4r8.pdf?t=op2jmj) (Salden) | 학습 연구 | 완성 예제 → 마지막 단계부터 하나씩 비움. 성적에 맞춰 비우면 더 좋음 | 수준별 설명(12절 규칙 5) 근거 보강. 맞힌 흐름이 늘면 마지막 단계 빈칸을 늘림 [발표 뒤] | ④⑱ | 연구 |
| 8 | [Parsons problems](https://arxiv.org/html/2311.18115v1) (Hou·Ericson·Wang 2023) | 학습 연구 | 섞인 코드 줄을 순서대로 놓기. 89명 수업 실험에서 같은 사후 점수, 더 빠른 풀이, 자기 효능감 낮은 학생에게 효과 큼 | 확인 문제 유형 하나: "요청이 지나는 층 순서 맞추기"(화면→API→서비스→DB 4칸 끌기, 키보드로도) | ⑯ | 연구 (소규모) |
| 9 | [EiPE + LLM 피드백](https://arxiv.org/html/2403.06050v1) (Denny·Smith 외) · [학생 반응](https://research.aalto.fi/en/publications/exploring-student-reactions-to-llm-generated-feedback-on-explain-/) · [줄 읽기 vs 목적 구분](https://arxiv.org/html/2503.12216v1) | 코드 설명 연습 | "이 코드를 쉬운 말로 설명" 답을 LLM으로 채점. **목적 수준(관계형) 설명**이 줄 단위 설명보다 잘 통과. 틀린 학생 일부는 줄을 그대로 읽는 쪽으로 도망감 | 말하기·내 말로 피드백에 **"줄을 읽고 있어요 → 한 문장으로 목적부터"** 신호. 우리 핵심 문장("설명하게 만드는 곳")의 직접 근거 | ⑥ 13절⑥ | 연구 |
| 10 | [Khanmigo](https://www.kqed.org/mindshift/66662/students-didnt-get-answers-from-khanmigo-they-didnt-want-its-questions-either) · [만든 방식](https://blog.khanacademy.org/how-we-built-ai-tutoring-tools) | AI 튜터 | 정답 대신 되묻는 소크라테스식. 2023 연구에서 답을 안 주자 학생 다수가 **사용을 멈춤**, 답을 뽑으려 시도 | ⑤ 힌트 모드에 **출구**: "힌트 1/2 · 힌트 더 · 답 바로 보기(복습에 넣어요)" | ⑤ | 후기 (언론 보도된 연구) |
| 11 | [엘리스 AI 헬피](https://ditoday.com/?p=72086) | 국내 코딩 교육 | 실습 화면에서 **코드를 드래그해 바로 질문**, 질문 선택지 5개 제공, 에러 메시지 실시간 해석 | ⑤ 빈 상태 예시 질문 칩을 고정 5종으로(이 줄이 하는 일 / 왜 여기 / 없으면? / 관련 카드 / 면접에서 물으면?), 코드 줄 선택 → 맥락 칩 | ⑤④ | 벤더·언론 |
| 12 | [구름EDU 실습 화면](https://help.goorm.io/ko/edu-student/learing-process/interface-practice/grade-submit-run) | 국내 코딩 교육 | 왼쪽 설명, 오른쪽 에디터, 실행·제출·채점 모드를 나눔 | 설명과 코드를 한 화면 좌우로(④ 유지). 모드 이름을 행동 동사로 | ④ | 벤더 문서 |
| 13 | [코드잇 학습 화면](https://www.oppadu.com/tools/design-systems-site/brand/codeit.html) | 국내 코딩 교육 | 도식 옆에 코드 실행·채점 결과, 힌트로 다음 풀이를 잇는다(2차 출처). 토픽·챕터 단위 진도율 80% 수료([2021 매뉴얼](https://ui.skuniv.ac.kr/wp-content/uploads/2021/05/붙임1-수강-매뉴얼.pdf)) | 도식과 코드를 붙이는 배치만. **진도율(본 양) 지표는 빌리지 않는다**(D절) | ④⑨ | 미확인 (2차 출처) |
| 14 | [Python Tutor](https://pg.ucsd.edu/publications/Online-Python-Tutor-web-based-program-visualization_SIGCSE-2013.pdf) | 코드 시각화 | 실행을 한 단계씩 앞뒤로, 그 순간의 변수·스택·객체 그림. "보이지 않는 실행을 보이게" | 스텝퍼 단계마다 **"이 단계에서 생기는 값"** 한 줄(`study.id: 없음 → 42`). 정적 분석으로는 확인 못 하므로 AI 설명 표시 [발표 뒤] | ④ | 연구 (SIGCSE 2013) |
| 15 | [explainshell](https://www.linux-magazine.com/Online/Features/Parsing-man-pages-for-modern-users/(tagID)/591) | 코드 설명 시각화 | 명령어 조각마다 설명 상자를 **선으로 이음**, 마우스를 올리면 짝이 함께 강조 | ④ "무엇" 문장 끝에 줄 범위 `:57–61` 링크, 포커스·호버하면 그 줄 띠가 진해짐(색 + 굵기) | ④⑫ | 벤더 (도구 소개 글) |
| 16 | [CodeSee Maps·Tours](https://learn.codesee.io/divide-and-conquer-developer-onboarding-with-tours/) | 코드 온보딩 | 자동 지도 위에 **대상별 투어**(사람·팀마다 따로), 코드가 바뀌어도 투어 유지 | 흐름 = 지도 위 투어(이미 같은 생각). 대상별 투어는 우리 "수준"과 겹쳐 빌리지 않음 | ③⑭ | 벤더 (제품 상태 미확인) |
| 17 | [Yoodli](https://yoodli.ai/use-cases/interview-preparation) · [G2 후기](https://www.g2.com/products/yoodli-inc-yoodli/reviews) | 말하기·면접 연습 | 구조·명료성·속도·군말 피드백. 후기: **말의 내용·전략은 잘 평가하지 않음** | 말하기 지표(속도·침묵·군말)는 **보조로 접어 둠**, 첫눈에는 근거 대조와 "다음 한 가지" | ⑥ | 벤더 + 후기 |
| 18 | [Exponent 루브릭](https://www.tryexponent.com/courses/pm/pm-intro/using-interview-rubrics) | 기술 면접 연습 | 1~5 루브릭. **내가 먼저 매긴 뒤** 코치 점수·메모와 비교 | 말하기 답 뒤 "내가 생각한 점수"를 먼저 고르고 판정과 비교 [있으면 좋음] | ⑥ | 벤더 |
| 19 | [interviewing.io](https://interviewing.io/blog/people-cant-gauge-their-own-interview-performance-and-that-makes-them-harder-to-hire) | 기술 면접 연습 | 지원자는 자기 면접 성적을 잘 못 맞힌다는 자체 데이터 | 18번과 같은 이유. 점수는 "지난번 나"와만(원칙 5 유지) | ⑥⑰ | 벤더 데이터 |
| 20 | [jwt.io 디버거](https://jwt.io/) | 개념 시각화 | 토큰을 점 기준 3조각으로 색을 나눠, 오른쪽 해석 칸에 같은 색으로 대응. 정확한 색은 2차 출처끼리 엇갈림 | `ConceptPicto` JWT 카드: 토큰 3조각을 파스텔 3색 + 조각 이름(색만으로 말하지 않게) | ⑦ | 미확인 (색) |
| 21 | [Distill: 인터랙티브 글](https://distill.pub/2020/communicating-with-interactive-articles/) · [Josh Comeau](https://kentcdodds.com/chats/04/20/josh-comeau-chats-about-effective-learning) | 개념 설명 콘텐츠 | 글 속에서 바로 만져 보는 작은 위젯, 초보와 숙련자 모두에게 맞게 | 개념 카드 그림은 **하나의 손잡이**(예: 트랜잭션 "addMember 실패시키기" 토글)만 [발표 뒤] | ⑦ | 연구 리뷰 + 벤더 |
| 22 | [NN/g 점진적 공개](https://www.nngroup.com/videos/progressive-disclosure/) | UX | 드물게 쓰는 것은 두 번째 층으로. 2단계를 넘기면 길을 잃음([2차 출처](https://www.shopify.com/partners/blog/progressive-disclosure)) | 접기는 한 번만(요약 → 상세). 말하기 지표·"왜?" 설명이 그 한 번 | ④⑥⑨ | 미확인 (원문 미확인) |

## B. 학습 효율 UI 원칙

| # | 원칙 | 근거 | 좋은 사례 | 우리 시안 지금 |
|---|---|---|---|---|
| 1 | **답하려 해 본 뒤 보여 준다** (예측·사전 질문) | 사전 시험 효과(A4), PRIMM Predict(A1) | Brilliant 레슨 첫 문제, PRIMM 수업 | **있음** ②·4.6 예측 카드. ④ 단계 안 "왜?"는 바로 보여 → **부족** |
| 2 | **다시 읽기 대신 꺼내기·나눠서** | 시험 효과·분산 효용 높음(A6) | Execute Program 다음 날 복습 | **있음** ⑮ 복습 정거장, ⑯, 대시보드 복습 |
| 3 | **질문형 자기 설명** | g = 0.55, 질문형·방향 준 프롬프트(A3) | EiPE 문항(A9) | **있음** ⑥ 내 말로. ④ 단계 설명은 읽기만 → **부족** |
| 4 | **확신을 먼저 묻고, 확신한 오답을 크게 다룬다** | 과잉 교정 효과(A5) | — (연구 설계 그대로) | 정본 13절 "확신 고르기 유지"는 있으나 시안 ⑯에 **없음** |
| 5 | **단계 이름은 목적으로** (하위 목표) | Subgoal labels(A2) | 하위 목표 이름 붙은 예제 | ④ 단계 이름이 층 이름뿐 → **부족** |
| 6 | **설명을 근거 줄 옆에, 짝을 눈으로 잇기** | 주의 분산 효과([Chandler·Sweller 1991](https://en.wikipedia.org/wiki/Split-attention_effect), 프로그래밍 직접 증거는 약함) | explainshell(A15), jwt.io(A20) | 같은 색 띠는 **있음**. "무엇" 문장 ↔ 줄 범위 연결 **부족** |
| 7 | **피드백은 "다음에 할 한 가지"** | [Hattie·Timperley 2007](https://doi.org/10.3102/003465430298487) "Where to next?", 루브릭 비교(A18) | Exponent 코치 메모 | ⑥ 점수 4줄 + 지표 3개가 같은 무게, 다음 행동 없음 → **부족** |
| 8 | **힌트는 사다리, 끝에는 출구** | Khanmigo 이탈(A10), Execute Program "포기"(9.2) | Execute Program | ⑯ "모르겠어요 · 정답 보기" **있음**. ⑤ 서랍 힌트 모드에 출구 **없음** |

## C. 시안 개선안

| 화면 | 지금 문제 (사용자 관점) | 바꿀 것 | 참고 | 우선순위 · 크기 |
|---|---|---|---|---|
| ⑨ 대시보드 | 맨 위는 "다음: 03 참여 신청", 아래 "이어 하기"와 헤더(⑰)는 "02 확인 문제 2/3" — **다음 할 일이 두 개**라 무엇을 누를지 모름 | 큰 카드의 다음 = `journeyNext` 하나("studymate · 02 스터디 만들기 · 확인 문제 2/3" + "이어 하기 →"). 아래 "이어 하기" 카드는 **"그다음 추천"**(03 참여 신청 · 흐름 길에서 보기)으로 | 원칙 1절-1, Duolingo 큰 시작 하나 | **발표 전 필수 · 소** |
| ④ 배우기 | 단계가 "서비스"라서 이 단계로 **무엇을 알게 되는지** 모름. "왜?"가 바로 보여 읽고 넘김. 설명 문장이 어느 줄 얘기인지 눈으로 찾아야 함 | ① 코드 머리에 **목적 이름** "단계 3 · 두 저장을 한 묶음으로" ② "무엇" 끝에 줄 범위 링크 `:57–61`(포커스·호버 시 그 줄 띠 강조) ③ "왜?" 줄을 **질문 + 방향**("두 저장 중 하나만 성공하면 어떻게 될까요?") + 흰 알약 "생각했어요 · 설명 보기"로 접고, 펼치면 지금의 AI 설명 | A2·A3·A15 | **발표 전 필수 · 소** |
| ⑫ 375 배우기 | ④와 같음 | ④의 ①~③을 같은 문구로 | A2·A3 | **발표 전 필수 · 소** |
| ⑯ 확인 문제 | 정본엔 확신 고르기가 있는데 화면엔 없어, 확신한 오답과 찍은 오답을 같게 다룸 | 보기 아래 **"얼마나 확신해요? 확실해요 · 반반 · 모르겠어요"**(라디오, 답과 함께 제출). ① 오답 + 확실해요 → 피드백 첫 줄 "확신했는데 달랐어요. 이런 문제가 가장 오래 기억돼요" + 복습 큐 맨 앞 | A5 | **발표 전 필수 · 소** |
| ⑤ 서랍 힌트 모드 | 되묻기만 하고 답으로 가는 길이 없어 막히면 서랍을 닫고 떠남 | 답 아래 **힌트 사다리** "힌트 1 / 2 · [힌트 더] · 답 바로 보기"(글자 링크, "답을 보면 복습에 넣어요" 흐린 한 줄). 벌점 없음 | A10, Execute Program | **발표 전 필수 · 소** |
| ⑥ 말하기 | 점수 4줄 + 말하기 지표 3개가 같은 무게라 **다음 답에서 뭘 고칠지** 모름 | 점수 아래 **"다음 답에서 하나만"** 카드(노랑 테두리): "② Redis 캐싱은 코드에 없어요. 빼거나 '하고 싶었던 개선'으로 말해 보세요". 말하기 지표는 한 줄 접기 "말하기 지표 3개 보기 ▸" | 원칙 B7, A17 | **발표 전 필수 · 소** |
| ⑥ 말하기 | 답을 줄 읽듯 말해도 신호가 없음 | 근거 대조 위 한 줄 신호 "줄을 따라 읽고 있어요 → 한 문장으로 목적부터"(AI 설명 표시). 판정은 FR-1e LLM 응답 필드가 필요 | A9 | 있으면 좋음 · 중 (BE 필드) |
| ⑥ 말하기 | 내 실력을 내가 가늠하는 연습이 없음 | 제출 전 "내가 생각한 점수 1~5" → 판정과 나란히 | A18·A19 | 있으면 좋음 · 소 |
| ⑤ 서랍 빈 상태 | 무엇을 물어야 할지 모름 | 예시 질문 칩 3개 → 고정 5종(이 줄이 하는 일 / 왜 여기 / 없으면? / 관련 카드 / 면접에서 물으면?) | A11 | 있으면 좋음 · 소 |
| ⑯ 확인 문제 | 객관식만이라 흐름 순서를 꺼내 보는 연습이 약함 | 문항 유형 "층 순서 맞추기"(4칸, 끌기 + ↑↓ 키) | A8 | 있으면 좋음 · 중 |
| ⑦ 개념 그림 | JWT 카드가 글 | 토큰 3조각 색 + 조각 이름 그림(`ConceptPicto` 한 장 추가) | A20 | 있으면 좋음 · 중 |
| ④ 배우기 | 실행 중 값이 보이지 않음 | 단계마다 "이 단계에서 생기는 값" 한 줄(AI 설명 표시) | A14 | 발표 뒤 · 중 |
| ④·⑱ 수준 | 수준이 고정이라 익숙해져도 설명 양이 같음 | 맞힌 흐름 수에 따라 마지막 단계부터 빈칸(적응형 fading) | A7 | 발표 뒤 · 대 |
| ⑦ 개념 그림 | 그림을 보기만 함 | 손잡이 하나(트랜잭션 "addMember 실패시키기" 토글) | A21 | 발표 뒤 · 중 |

## D. 하지 말아야 할 것

| 안티패턴 | 본 곳 | 이유 |
|---|---|---|
| 답을 끝까지 주지 않는 튜터 | Khanmigo 2023 연구 보도(A10) | 학생이 도구를 떠남. 힌트 모드에는 항상 출구와 "복습에 넣기" |
| 말 속도·군말 숫자를 점수의 얼굴로 | Yoodli 후기(A17) | 내용·근거를 평가하지 않는 숫자가 먼저 보이면 "말 잘하기" 연습이 됨. 우리 핵심은 근거 대조 |
| 본 양(진도율)을 학습으로 셈 | 진도율 수료 기준(A13) | 다시 읽기·훑기는 효용 낮음(A6). n/5는 "설명 통과"만 센다(유지) |
| 설명을 먼저 다 보여 주기 | Dunlosky 다시 읽기·밑줄 "낮음"(A6) | 읽고 넘기는 화면이 됨. 질문 → 펼치기 |
| 확신을 묻지 않는 객관식 | (A5 반대) | 찍어서 맞힌 것과 아는 것을 구분 못 하고, 확신한 오답을 고칠 기회를 놓침 |
| 접기 안의 접기 | NN/g 2차 출처(A22) | 2층을 넘으면 길을 잃음. 요약 → 상세 한 번만 |
| 그럴듯한 AI 그림 | (12절에 이미 결정) | 반복하지 않음 — 도식은 분석 데이터로만 |

## E. 출처

연구: [PRIMM 요약(Raspberry Pi)](https://static.raspberrypi.org/files/curriculum/quickreads/11-Pedagogy_Summary_PRIMM_V4_2023.pdf) · [PRIMM 논문 기록](https://eprints.gla.ac.uk/229013) · [Subgoal labels](https://par.nsf.gov/servlets/purl/10171483) · [Bisra 2018](https://doi.org/10.1007/s10648-018-9434-x) · [Bisra 요약표](https://www.clearinghouse.edu.tum.de/wp-content/uploads/2023/09/KR_25_ENG_Table.pdf) · [Richland 2009](https://pubmed.ncbi.nlm.nih.gov/19751074/) · [과잉 교정](https://pmc.ncbi.nlm.nih.gov/articles/PMC3079415/) · [과잉 교정 1주](https://pubmed.ncbi.nlm.nih.gov/21989771/) · [Roediger·Karpicke 2006](https://pubmed.ncbi.nlm.nih.gov/16507066/) · [Dunlosky 2013](https://www.psychologicalscience.org/publications/journals/pspi/learning-techniques.html) · [Renkl 2002](https://typeset.io/pdf/from-example-study-to-problem-solving-smooth-transitions-15tfd8h0l4.pdf) · [Salden 적응형](https://repositories.cdlib.org/content/qt27j4x4r8/qt27j4x4r8.pdf?t=op2jmj) · [Parsons 2023](https://arxiv.org/html/2311.18115v1) · [EiPE LLM](https://arxiv.org/html/2403.06050v1) · [EiPE 학생 반응](https://research.aalto.fi/en/publications/exploring-student-reactions-to-llm-generated-feedback-on-explain-/) · [EiPE 줄/목적 구분](https://arxiv.org/html/2503.12216v1) · [Python Tutor SIGCSE 2013](https://pg.ucsd.edu/publications/Online-Python-Tutor-web-based-program-visualization_SIGCSE-2013.pdf) · [Hattie·Timperley 2007](https://doi.org/10.3102/003465430298487) · [주의 분산 효과](https://en.wikipedia.org/wiki/Split-attention_effect) · [Distill 인터랙티브 글](https://distill.pub/2020/communicating-with-interactive-articles/)

제품·언론: [Khanmigo 보도](https://www.kqed.org/mindshift/66662/students-didnt-get-answers-from-khanmigo-they-didnt-want-its-questions-either) · [Khan Academy 블로그](https://blog.khanacademy.org/how-we-built-ai-tutoring-tools) · [엘리스 AI 헬피](https://ditoday.com/?p=72086) · [구름EDU 도움말](https://help.goorm.io/ko/edu-student/learing-process/interface-practice/grade-submit-run) · [코드잇 룩북(2차)](https://www.oppadu.com/tools/design-systems-site/brand/codeit.html) · [코드잇 수강 매뉴얼 2021](https://ui.skuniv.ac.kr/wp-content/uploads/2021/05/붙임1-수강-매뉴얼.pdf) · [explainshell 소개](https://www.linux-magazine.com/Online/Features/Parsing-man-pages-for-modern-users/(tagID)/591) · [CodeSee 투어](https://learn.codesee.io/divide-and-conquer-developer-onboarding-with-tours/) · [Yoodli](https://yoodli.ai/use-cases/interview-preparation) · [Yoodli G2](https://www.g2.com/products/yoodli-inc-yoodli/reviews) · [Exponent 루브릭](https://www.tryexponent.com/courses/pm/pm-intro/using-interview-rubrics) · [interviewing.io](https://interviewing.io/blog/people-cant-gauge-their-own-interview-performance-and-that-makes-them-harder-to-hire) · [jwt.io](https://jwt.io/) · [Josh Comeau 대담](https://kentcdodds.com/chats/04/20/josh-comeau-chats-about-effective-learning) · [NN/g 점진적 공개](https://www.nngroup.com/videos/progressive-disclosure/) · [점진적 공개 2차(Shopify)](https://www.shopify.com/partners/blog/progressive-disclosure)

미확인으로 남긴 것: jwt.io 조각별 정확한 색, 코드잇 학습 화면 세부(2차 출처), NN/g "2단계 넘으면" 원문, CodeSee 현재 서비스 상태, 우테코 프롤로그 학습 로그 화면(검색으로 공식 자료를 찾지 못해 표에서 뺌), 프로그래머스 스쿨 실습 화면(공식 도움말 미확인, 표에서 뺌).
