// 발표 21장과 예비 4장의 글과 자리. 쪽 순서와 글은 발표 초안(24장)과 같게 두고, 시연 뒤에 결과와 한계 장 하나를 더했다 (12-24). 글을 고치면 `node build.mjs`로 HTML을 다시 만든다.
// data-buddy: x(발이 서는 가로 자리) h(키) mood pose prop act(도착한 뒤 동작) tour(표지판을 지나 끝까지 걷기) none(없음)
import { readFileSync } from 'node:fs'
const icons = JSON.parse(readFileSync(new URL('./icons.json', import.meta.url), 'utf8'))
const badge = { MyBatis: ['Mb', '#E5484D'], 'SSAFY GMS': ['G', '#5B7BFF'], Testcontainers: ['Tc', '#17B8C8'] }
const ic = (n) =>
  badge[n] ? `<span class="ic badge" style="color:${badge[n][1]}">${badge[n][0]}</span>` : icons[n]
const code = (lines, from = 1) =>
  `<div class="code" data-code>${lines.map((l, i) => `<div><i>${i + from}</i>${l}</div>`).join('')}</div>`
const sign = (x, name, small = '', d = 0) =>
  `<div class="sign" data-x="${x}" style="left:${x}px;--d:${d}s"><div class="board"><b>${name}</b>${small ? `<small>${small}</small>` : ''}</div><div class="post"></div></div>`
const mark = {
  y: '<svg class="mk" viewBox="0 0 48 48"><circle cx="24" cy="24" r="20" fill="#ff6a2b"/><path d="M15 24.500l6.500 6.500L33 18" fill="none" stroke="#fff" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"/></svg>',
  p: '<svg class="mk" viewBox="0 0 48 48"><circle cx="24" cy="24" r="17.500" fill="none" stroke="#8d9aa0" stroke-width="5"/><path d="M24 6.500a17.500 17.500 0 0 1 0 35z" fill="#8d9aa0"/></svg>',
  n: '<svg class="mk" viewBox="0 0 48 48"><path d="M15 24h18" stroke="#a6b5bb" stroke-width="6" stroke-linecap="round"/></svg>',
}
const stat = (d, tone, num, dec, p, small) =>
  `<article class="card stat r" style="--d:${d}s"><strong class="${tone}"><span data-count="${num}" data-dec="${dec}">${num}</span>%</strong><p>${p}</p><small>${small}</small></article>`
const col = (num, dec, unit, h, name, on) =>
  `<div class="col${on ? ' on' : ''}"><b><span data-count="${num}" data-dec="${dec}">${num}</span>${unit}</b><div class="pillar" style="height:${h}px"></div><span>${name}</span></div>`
const know = (d, tone, name, text) => `<article class="card kn r" style="--d:${d}s"><h3 class="${tone}">${name}</h3><p>${text}</p></article>`
const row = (name, marks, last) =>
  `<div class="l">${name}</div>${marks
    .split('')
    .map((m, i) => `<div class="${i === 3 ? 'us' : ''}${last && i === 3 ? ' last' : ''}">${mark[m]}</div>`)
    .join('')}`
const use = (d, tone, em, rows) =>
  `<article class="card use r" style="--d:${d}s"><em class="${tone}">${em}</em><ul>${rows.map(([a, b]) => `<li><b>${a}</b><span>${b}</span></li>`).join('')}</ul></article>`
const trouble = (d, a, small, b, c) =>
  `<div class="tr r" style="--d:${d}s"><div class="card"><span>${a}</span><small>${small}</small></div><div class="card"><span>${b}</span></div><div class="card to"><span>${c}</span></div></div>`
const chip = (names) => `<div class="row">${names.map((n) => `<div class="ci">${ic(n)}<span>${n}</span></div>`).join('')}</div>`
const wire = (s) => `<div class="wire"><small>${s}</small><b>→</b></div>`
const node = (list) => `<div class="row">${list.map(([n, s]) => !s ? wire(n) : `<div class="ci">${ic(n)}<span>${n}<small>${s}</small></span></div>`).join('')}</div>`
const stack = (d, em, names) =>
  `<article class="card r" style="--d:${d}s"><em>${em}</em>${names.map((n) => `<div>${ic(n)}<span>${n}</span></div>`).join('')}</article>`

/** sky: night(문제) · day(해결). notes: 발표자만 보는 메모 (PPT 발표자 노트) */
export const slides = [
  {
    sky: 'night', cls: 'cover', buddy: 'x=430 h=640 mood=idle act=right', title: '표지',
    html: `<div class="txt"><h1 class="r" style="--d:.3s">왜이코드</h1><p class="en r" style="--d:.5s"><span class="o">Way</span>Code</p>
<p class="sub r" style="--d:.8s">AI가 만든 내 프로젝트, 면접에서 설명할 수 있게</p><p class="names r" style="--d:1s"><span>김동환</span><span>김준섭</span></p></div>`,
    notes: '안녕하세요, 왜이코드입니다.',
  },
  {
    sky: 'night', buddy: 'x=1690 h=330 mood=wow', title: '회사도, 개인도 AI를 씁니다',
    html: `<h2 class="r">회사도, 개인도 AI를 씁니다.</h2><div class="body pair">
${stat(0.4, 'b', 90.5, 1, 'SW 기업의<br>에이전틱 AI 활용률', 'SW 공급기업 137곳 · 수요기업 50곳은 90.0%')}
${stat(0.65, 'o', 84, 0, 'AI를 쓰고 있거나<br>쓸 계획인 개발자', '33,662명 응답 · 현업 개발자 50.6%는 매일')}</div>
<p class="src">SW정책연구소(SPRi) 「AI토큰 경제가 촉발하는 SW산업의 변화」 2026.12 · Stack Overflow Developer Survey 2025</p>`,
    notes: '회사도, 개인도 AI를 씁니다. 소프트웨어 기업 열 곳 중 아홉 곳이 쓰고 있습니다.',
  },
  {
    sky: 'night', cls: 'hero', buddy: 'x=1540 h=520 mood=think pose=tilt', title: '내 프로젝트, 설명할 수 있나요?',
    html: `<p class="sub r">저도 AI를 씁니다.</p><h2 class="r" style="--d:.5s;font-size:100px;margin-top:26px">내 프로젝트,</h2>
<h2 class="xl r o" style="--d:.9s">설명할 수 있나요?</h2>`,
    notes: '저도 AI를 씁니다. 그런데 하나만 묻겠습니다. 내 프로젝트, 설명할 수 있나요?',
  },
  {
    sky: 'night', buddy: 'x=1660 h=300 mood=worry act=wrong delay=1700', title: '저는, 답하지 못했습니다',
    html: `<h2 class="r">저는, 답하지 못했습니다.</h2><div class="body"><div class="r" style="--d:.4s;width:1400px">${code([
      '<span class="a">&lt;insert id="insertIgnoringDuplicate"&gt;</span>',
      '  <span class="k">INSERT IGNORE INTO</span> review_plans',
      '    (user_id, concept_id, plan_date, status, reason, created_at)',
      '  <span class="k">VALUES</span>',
      "    (#{userId}, #{conceptId}, #{planDate}, 'TODO', #{reason}, #{createdAt})",
      '<span class="a">&lt;/insert&gt;</span>',
    ])}</div><p class="type" style="margin-top:34px" data-type="“왜, 이 코드지?”">“왜, 이 코드지?”</p></div>
<p class="src">우리 서비스의 코드 · 퀴즈를 틀리면 복습 계획을 저장하는 부분</p>`,
    notes: '저는, 답하지 못했습니다. 저희 서비스에 실제로 있는 코드입니다. 퀴즈를 틀리면 복습 계획을 저장합니다. 그런데 왜 그냥 INSERT가 아니라 INSERT IGNORE일까요? 만들어 놓고도 이 질문에 바로 답하지 못했습니다.',
  },
  {
    sky: 'night', buddy: 'x=1690 h=330 mood=worry', title: '저만 그런 게 아니었습니다',
    html: `<h2 class="r">저만 그런 게 아니었습니다.</h2><div class="body pair">
${stat(0.4, 'b', 26, 0, 'AI 코드를 충분히 이해한다고<br>확신한 개발자', '개발자·리더 377명 설문')}
${stat(0.65, 'o', 43.2, 1, 'AI를 못 쓰게 하자<br>신입 지원자 10명 중 4명이 0점', '한 패션 기업의 개발자 채용 시험 · 1,300여 명')}</div>
<p class="src">LeadDev AI Code Review Report 2026 (CodeRabbit 후원) · 서울신문 2026.12.6</p>`,
    notes: '저만 그런 게 아니었습니다. 채용 시험에서 AI를 못 쓰게 하자, 신입 지원자 열 명 중 네 명이 0점이었습니다.',
  },
  {
    sky: 'night', buddy: 'x=1600 h=330 mood=sad pose=droop', title: '이해하지 못하면, 고치지 못합니다',
    html: `<h2 class="r">이해하지 못하면, 고치지 못합니다.</h2><p class="sub r" style="--d:.3s;margin-top:14px">AI 없이 고치게 하자, 실패한 비율</p>
<div class="cols r" style="--d:.5s">${col(77, 0, '%', 255, 'AI에 맡긴 그룹', true)}${col(39, 0, '%', 129, '설명하게 한 그룹')}</div>
<p class="step line">코드를 설명하게 했더니, 실패가 <span class="o">절반</span>으로 줄었습니다</p>
<p class="src">Sankaranarayanan, arXiv 2602.20206 (2026, 동료 심사 전) · 초보 개발자 78명, 30분 수정 과제</p>`,
    notes: '이해하지 못하면, 고치지 못합니다. AI에 맡긴 그룹은 AI 없이 고치게 하자 77%가 실패했습니다. (한 번 누르면 아래 문장이 나옵니다) 코드를 설명하게 한 그룹은 실패가 절반으로 줄었습니다.',
  },
  {
    sky: 'night', buddy: 'x=1640 h=300 mood=worry pose=tilt', title: '면접관은 “왜”를 묻습니다',
    html: `<h2 class="r">면접관은 “왜”를 묻습니다.</h2><div class="body"><div class="card asked r" style="--d:.4s">“이 코드는 어떤 기능을 하고,<br><span class="o">왜 이렇게</span> 구현했나요?”</div>
<p class="reply r" style="--d:.9s">“복사해왔거나 <b>AI가 짜준 코드</b>는<br>답을 못하는 경우가 너무 많다”</p>
<p class="sub r" style="--d:1.2s;font-size:30px;margin-top:30px">넥슨에서 10년 넘게 기술 면접을 맡아온 오윤호 실장 · NDC 26</p></div>
<p class="src">천지일보 2026.6.17</p>`,
    notes: '그리고 면접관은 "왜"를 묻습니다. AI가 짜 준 코드는 답을 못 하는 경우가 너무 많다고 합니다.',
  },
  {
    sky: 'night', cls: 'hero', buddy: 'x=1560 h=520 mood=sad pose=droop', title: '만들 수는 있는데, 설명하지 못합니다',
    html: `<h2 class="xl r" style="--d:.2s;margin-top:40px">만들 수는 있는데,</h2><h2 class="xl r o" style="--d:.9s">설명하지 못합니다.</h2>`,
    notes: '만들 수는 있는데, 설명하지 못합니다. 저희가 풀려는 문제입니다.',
  },
  {
    sky: 'night', id: 'way', buddy: 'none=1', title: 'Way + Code',
    html: `<div class="t1"><h2 class="r">Why this code?</h2><p class="sub r" style="--d:.3s">왜 이 코드일까? 왜이코드의 첫 질문입니다</p></div>
<div class="t2"><h2><span class="b">Way</span> + <span class="o">Code</span></h2><p class="sub">왜이코드 · 물음표를 펴면, 길이 됩니다</p></div>
<svg id="curl" viewBox="0 0 1920 1080" width="1920" height="1080"><path fill="none" stroke-linecap="round" stroke-linejoin="round"/><circle/></svg>
${sign(280, '화면', '버튼을 누르면', 1.1)}${sign(700, 'API', '요청이 들어와', 1.25)}${sign(1120, '업무 처리', '규칙을 거쳐', 1.4)}${sign(1540, 'DB', '저장됩니다', 1.55)}
<span class="step"></span>`,
    notes: '"왜 이 코드일까?"에서 출발했습니다. (한 번 누르면 물음표가 펴집니다) 물음표를 펴면 길이 됩니다. 왜이코드는 저장소를 올리면 AI가 쓴 내 코드를 설명하고, 퀴즈로 확인하고, 면접 답까지 코드와 맞춰 보는 학습 플랫폼입니다.',
  },
  {
    sky: 'day', buddy: 'x=1760 h=128 mood=smile', title: '다른 서비스와 뭐가 다를까요?',
    html: `<h2 class="r">다른 서비스와 뭐가 다를까요?</h2><div class="body r" style="--d:.35s"><div class="cmp">
<div class="h"></div><div class="h"><span>코드 위키 · AI 채팅</span><small>DeepWiki · Copilot</small></div><div class="h"><span>학습 플랫폼</span><small>인프런 · 코드잇</small></div><div class="h"><span>면접 준비</span><small>사람인 · Final Round AI</small></div><div class="h us"><span>왜이코드</span><small>WayCode</small></div>
${row('내 코드가 교재', 'ynny')}${row('근거 파일·줄 표시', 'ynny')}${row('내 수준에 맞춘 설명', 'npny')}${row('퀴즈 · 복습', 'npny')}${row('면접 답을 코드와 대조', 'nnny', true)}</div></div>
<div class="legend r" style="--d:.7s">${mark.y}<span>있음</span>${mark.p}<span>일부</span>${mark.n}<span>없음</span></div>
<p class="src">자체 조사: 유사 서비스 68개 (2026.12.11), 유형별 대표 기능 기준</p>`,
    notes: '비슷한 서비스 68개를 조사했습니다. 설명, 강의, 면접은 따로 있었고, 내 코드 하나로 이 셋을 잇는 곳은 없었습니다.',
  },
  {
    sky: 'day', cls: 'many', buddy: 'x=90 h=230 mood=happy tour=1 prop=bag', title: '내 코드로 읽고, 풀고, 설명합니다',
    html: `<h2 class="r">내 코드로 읽고, 풀고, 설명합니다.</h2><p class="sub r" style="--d:.25s;margin-top:18px">설명은 <span class="o">입문 · 주니어 · 숙련</span>, 내 수준에 맞춰</p>
${[['올리기', '저장소 주소<br>또는 ZIP'], ['분석', 'AI가 읽고<br>코드로 확인'], ['한눈에·지도', '구조와 흐름<br>파악'], ['배우기', '흐름 따라 읽고<br>퀴즈'], ['복습', '틀린 개념은<br>내일 다시'], ['말하기', '면접 답을<br>코드와 대조']].map(([a, b], i) => sign(175 + i * 268, a, b, 0.4 + i * 0.12)).join('')}`,
    notes: '쓰는 순서입니다. 올리고, 지도로 보고, 읽고, 풀고, 복습하고, 말로 설명합니다. 직접 보여 드리겠습니다.',
  },
  {
    sky: 'day', cls: 'demo center', buddy: 'x=960 h=360 mood=happy act=right', title: 'DEMO',
    html: `<h2 class="r"><span class="o">D</span><span class="b">E</span><span class="o">M</span><span class="b">O</span></h2>`,
    notes: '시연 약 4분. 장면마다 할 말은 대본(왜이코드-발표-대본.md)에 있습니다. 왜? 문제 → 로그인·분석 요청 → 지도 → 읽기 → 개념 카드 → 확인 → 면접 답을 말로 → 복습과 내 길.',
  },
  {
    sky: 'day', buddy: 'x=1760 h=128 mood=smile', title: '여기까지 왔고, 갈 길이 남았습니다',
    html: `<h2 class="r">여기까지 왔고, 갈 길이 남았습니다.</h2><div class="body cards two">
${use(0.35, 'b', '만든 것', [['필수 기능', '13개 모두 구현'], ['자동 테스트', '7,780개 · 커버리지 95.3%'], ['분석 정확도', 'API 263개 · 지어낸 것 0'], ['협업', 'PR 331개 · 둘이서 5주']])}
${use(0.55, 'o', '남은 것 → 다음', [['학습 효과', '외부 사용자로 재기'], ['퀴즈 정답', '하나뿐인 정답 100%까지'], ['지원 언어', 'Python · Kotlin 등으로']])}</div>
<p class="src">왜이코드 최종 보고서 2026.12 · 테스트는 선언한 수, 커버리지는 서버 줄 기준 · 분석 정확도는 우리 저장소를 분석해 정답과 대조</p>`,
    notes: '여기까지 왔습니다. 필수 기능 13개를 모두 구현했고, 자동 테스트 7,780개를 두었습니다. 저희 저장소를 직접 분석해 API 263개를 모두 찾았고, 지어낸 것은 없었습니다. 남은 것도 있습니다. 외부 사용자의 학습 효과는 아직 재지 못했고, 퀴즈에는 정답이 하나뿐이 아닌 문항이 남아 있으며, Java와 JavaScript 계열만 읽습니다. 다음에는 효과를 재고, 언어를 넓히겠습니다.',
  },
  {
    sky: 'day', buddy: 'x=1760 h=128 mood=focus prop=helmet', title: '우리는 AI를 이렇게 썼습니다',
    html: `<h2 class="r">우리는 AI를 이렇게 썼습니다.</h2><div class="body cards two">
${use(0.35, 'b', '서비스 안에서', [['설명', '내 수준에 맞게'], ['퀴즈', '내 코드로 출제'], ['코드 질문', '근거 있는 답만'], ['면접', '답을 코드와 대조']])}
${use(0.55, 'o', '만들 때', [['구현', 'Claude Code'], ['리뷰', '에이전트 + Codex'], ['개념 카드', '공식 문서와 대조'], ['안전장치', '명령 가드']])}</div>`,
    notes: 'AI는 서비스 안에서 설명, 퀴즈, 질문, 면접에 쓰고, 만들 때는 구현과 리뷰에 썼습니다. 위험한 명령은 가드가 막았습니다.',
  },
  {
    sky: 'day', buddy: 'x=1760 h=128 mood=think prop=helmet', title: 'AI 관련 트러블슈팅이 있었습니다',
    html: `<h2 class="r">AI 관련 트러블슈팅이 있었습니다.</h2><div class="body">
<div class="tr hd r" style="--d:.3s"><span>문제</span><span>원인</span><span class="o">해결</span></div>
${trouble(0.45, '퀴즈 정답이 틀림', '코드는 200, 해설은 201', 'AI가 코드 대신 짐작으로 씀', '근거 줄 인용 필수<br>+ 2차 검수')}
${trouble(0.7, '문제가 한곳에 몰림', '개념·퀴즈가 컨트롤러에 집중', '모델이 아니라 넣는 순서<br>글자 한도에서 뒤가 잘림', '계층별로 돌아가며 넣기<br>(라운드로빈)')}
${trouble(0.95, '동시 요청에 데이터가 어긋남', 'AI와 짠 코드 · 탈퇴 중 생긴 팀을 못 봄', 'DB가 잠금 전의<br>옛 화면(스냅샷)을 읽음', '행을 먼저 잠그고 읽기<br>(FOR UPDATE)')}</div>
<p class="src">왜이코드 개발 기록 (작업로그 · 생성형 AI 활용 문서, 2026.12)</p>`,
    notes: '그런데 AI에 맡기자 문제가 생겼습니다. 하나만 말씀드리면, 퀴즈 정답이 틀렸습니다. 코드는 200을 돌려주는데 해설은 201이라고 했습니다. AI가 코드를 보지 않고 짐작으로 쓴 것입니다. 그래서 근거가 되는 코드 줄을 반드시 인용하게 하고, 한 번 더 검수하게 했습니다. 나머지 둘의 원인은 입력 한도와 DB 잠금이었습니다. 맡겼더니 틀렸고, 틀린 것을 알아채고 고치는 데는 지식이 필요했습니다.',
  },
  {
    sky: 'day', buddy: 'x=1600 h=330 mood=focus', title: 'AI를 잘 쓰는 데도, 기본기가 필요합니다',
    html: `<h2 class="r">AI를 잘 쓰는 데도, 기본기가 필요합니다.</h2><p class="sub r" style="--d:.3s;margin-top:14px">AI 코딩 점수 차이 가운데, 그것만으로 설명되는 몫</p>
<div class="cols r" style="--d:.5s">${col(12.5, 1, '%', 260, '전공 지식 (CS)', true)}${col(5.9, 1, '%', 123, '글쓰기')}</div>
<p class="line r" style="--d:.9s">전공 지식의 몫이 글쓰기의 <span class="o">약 2배</span>였습니다</p>
<p class="src">ETH Zürich, CHI 2026 (arXiv 2603.14133) · 대학생 100명, AI에게 말로만 시켜 만드는 과제 · 상관 연구</p>`,
    notes: 'AI를 잘 쓰는 데도 기본기가 필요합니다. 한 연구에서 전공 지식의 몫이 글쓰기의 약 두 배였습니다.',
  },
  {
    sky: 'day', buddy: 'x=1760 h=128 mood=wow', title: '결국 필요한 건, 지식입니다',
    html: `<h2 class="r">결국 필요한 건, 지식입니다.</h2><div class="body"><div class="cards five">
${know(0.3, 'b', 'CS', 'DB · 네트워크<br>알고리즘')}${know(0.42, '', 'AI', '프롬프트 · 환각<br>입력 한도')}${know(0.54, 'o', '검증', '테스트<br>코드 리뷰')}${know(0.66, '', '보안', '인코딩 · 권한<br>비밀값')}${know(0.78, 'b', '설계', '요구사항 · 도메인<br>시스템 구조')}</div>
<div class="card poll r" style="--d:1s"><small>AI 시대에 가장 중요해질 역량 · 개발자 1,149명</small><div>${[['AI 코드 검증', 47, 'o'], ['프롬프트', 42], ['도메인 지식', 27], ['설계', 25], ['보안', 24]].map(([a, b, c = '']) => `<span>${a} <b class="${c}">${b}%</b></span>`).join('')}</div></div></div>
<p class="src">Sonar, State of Code Developer Survey 2026 (2025년 10월 조사, 복수 선택)</p>`,
    notes: '결국 필요한 건 지식입니다. 개발자들이 가장 중요해질 역량으로 꼽은 것도 AI 코드 검증이었습니다.',
  },
  {
    sky: 'day', cls: 'wide', buddy: 'x=90 h=230 mood=happy tour=1', title: '그래서, 왜이코드가 필요합니다',
    html: `<h2 class="xl r">그래서, 왜이코드가</h2><h2 class="xl r o" style="--d:.5s">필요합니다.</h2><p class="sub r" style="--d:.9s;margin-top:22px">개념 카드 350장 · CS · DB · 웹 · 보안 · 언어와 프레임워크 · 도구</p>
${['AI와 짠 내 코드', '필요한 지식', '설명 · 퀴즈 · 복습', '내가 고치고 설명'].map((a, i) => sign(330 + i * 400, a, '', 1 + i * 0.15)).join('')}`,
    notes: '그래서 왜이코드가 필요합니다. 내 코드에서 필요한 지식을 찾아, 내가 고치고 설명하게 합니다.',
  },
  {
    sky: 'day', cls: 'hero', buddy: 'x=1560 h=560 mood=star act=done', title: '코드는 AI가 써도, 설명은 내가 합니다',
    html: `<h2 class="xl r">코드는 AI가 써도,</h2><h2 class="xl r" style="--d:.7s"><span class="o">설명은 내가</span> 합니다.</h2><p class="sub r" style="--d:1.3s;margin-top:40px;font-size:48px">“왜, 이 코드인가요?”</p>`,
    notes: '코드는 AI가 써도, 설명은 내가 합니다. 처음의 질문에 이제 답하겠습니다. 왜 INSERT IGNORE였을까요? 같은 날 같은 개념의 복습 계획이 두 번 생기지 않게, 중복이면 조용히 넘기기 위해서입니다. 먼저 있는지 확인하고 넣는 방법은, 동시에 제출하면 데드락이 났습니다.',
  },
  {
    sky: 'day', cls: 'center', buddy: 'x=960 h=470 mood=happy act=right paved=1', title: '감사합니다',
    html: `<h1 class="r" style="margin-top:20px">감사합니다.</h1><p class="names r" style="--d:.4s;justify-content:center;margin-top:16px"><span>김동환</span><span>김준섭</span></p>`,
    notes: '왜이코드였습니다. 감사합니다.',
  },
  {
    sky: 'day', id: 'qa', cls: 'qa', buddy: 'x=440 h=470 mood=curious pose=tilt paved=1', title: 'Q&A',
    html: `<div class="credits"><div class="roll"><h4>TECH STACK</h4>
<em>화면</em>${chip(['Vue 3', 'Pinia', 'Vite', 'Tailwind CSS'])}<em>서버</em>${chip(['Java 21', 'Spring Boot 4', 'MyBatis', 'MySQL 8'])}<em>AI</em>${chip(['OpenAI API', 'Spring AI', 'SSAFY GMS'])}
<em>개발</em>${chip(['Claude Code', 'Codex', 'GitHub Actions', 'Testcontainers'])}<em>배포</em>${chip(['Docker', 'Caddy', 'Google Cloud', 'GitHub'])}
<h4>ARCHITECTURE</h4><em>요청 흐름</em>${node([['브라우저', 'Vue 3 · Pinia'], ['HTTPS'], ['Caddy', 'TLS · 화면 파일'], ['/api'], ['Spring Boot', 'Java 21 · 인증 · 분석'], ['MyBatis'], ['MySQL 8', 'Flyway']])}
<em>서버가 부르는 곳</em>${node([['GitHub API', '저장소 가져오기'], ['OpenAI API', '분석 · 퀴즈 · 설명'], ['SSAFY GMS', '장애 시 전환']])}
<em>배포</em>${node([['GitHub Actions', '이미지 빌드'], ['push'], ['GHCR', '이미지 저장소'], ['pull'], ['Google Cloud VM', 'Docker Compose 3개']])}
<h4>만든 사람</h4><p class="names">김동환 · 김준섭</p></div></div><h1>Q&amp;A</h1>`,
    notes: '질문을 받습니다. 예비 장: 1 기술 구성 · 2 근거가 붙는 설명 · 3 AI 코딩과 이해도 · 4 출처 (화면 파일에서는 숫자 키, PPT에서는 장 번호 + Enter)',
  },
  {
    sky: 'day', id: 'x1', cls: 'backup', buddy: 'x=1760 h=128 prop=helmet', title: '이렇게 만들었습니다',
    html: `<p class="tag">예비 1 / 4 · Q 질의응답</p><h2 class="r">이렇게 만들었습니다.</h2><div class="body"><div class="cards stack">
${stack(0.2, '화면', ['Vue 3', 'Pinia', 'Vite', 'Tailwind CSS'])}${stack(0.3, '서버', ['Java 21', 'Spring Boot 4', 'MyBatis', 'MySQL 8'])}${stack(0.4, 'AI', ['OpenAI API', 'Spring AI', 'SSAFY GMS'])}${stack(0.5, '개발', ['Claude Code', 'Codex', 'GitHub Actions', 'Testcontainers'])}${stack(0.6, '배포', ['Docker', 'Caddy', 'Google Cloud', 'GitHub'])}</div></div>`,
    notes: '예비 장입니다. 질문이 나오면 씁니다.',
  },
  {
    sky: 'day', id: 'x2', cls: 'backup', buddy: 'x=1760 h=128 mood=smile', title: '설명에는 근거가 붙습니다',
    html: `<p class="tag">예비 2 / 4 · Q 질의응답</p><h2 class="r">설명에는 근거가 붙습니다.</h2><div class="body"><div class="ev">
<div class="r" style="--d:.3s">${code(['<span class="a">@Transactional</span>', '<span class="k">public</span> Token login(LoginRequest req) {', '  User user = users.findByEmail(req.email());', '  passwords.verify(req.password(), user.hash());', '  <span class="k">return</span> tokens.issue(user);', '}'], 12)}</div>
<div class="r" style="--d:.5s"><article class="card claim"><b class="b">코드에서 확인</b><span>비밀번호를 확인합니다<br>AuthService.java:14-15</span></article><article class="card claim"><b class="o">추정</b><span>코드에 없는 이름을 말하면<br>AI의 해석이라고 표시합니다</span></article></div></div>
<p class="sub r" style="--d:.7s;font-size:28px">예시 화면</p></div>`,
    notes: '예비 장입니다. AI가 어떻게 근거를 대는지 물으면 씁니다.',
  },
  {
    sky: 'day', id: 'x3', cls: 'backup', buddy: 'x=1600 h=330 mood=wow', title: 'AI로 짜면, 덜 이해합니다',
    html: `<p class="tag">예비 3 / 4 · Q 질의응답</p><h2 class="r">AI로 짜면, 덜 이해합니다.</h2>
<div class="cols r" style="--d:.3s">${col(67, 0, '점', 300, '직접 코딩')}${col(50, 0, '점', 224, 'AI와 코딩', true)}</div>
<p class="step line">단, AI에게 <span class="o">되묻고 설명을 요청한</span> 사람은 더 잘 이해했습니다</p>
<p class="src">Anthropic, 2026.1 · 주니어 중심 개발자 52명 무작위 실험, 과제 직후 퀴즈 평균 · 되묻기 효과는 소집단 관찰</p>`,
    notes: '예비 장입니다. AI를 쓰면 정말 이해도가 떨어지냐고 물으면 씁니다. 한 번 누르면 아래 문장이 나옵니다.',
  },
  {
    sky: 'day', id: 'x4', cls: 'backup', buddy: 'x=1800 h=110', title: '출처',
    html: `<p class="tag">예비 4 / 4 · Q 질의응답</p><h2 class="r">출처</h2><div class="body" style="top:236px"><ul class="refs r" style="--d:.2s">${[
      ['SPRi', 'AI토큰 경제가 촉발하는 SW산업의 변화 (2026.12, 설문 2026.9~10) spri.kr/posts/view/24047'],
      ['Stack Overflow', 'Developer Survey 2025'],
      ['LeadDev', 'AI Code Review Report 2026 · VentureBeat 2026.11.24'],
      ['서울신문', "「AI 막았더니 43%가 '0점'」 2026.12.6"],
      ['arXiv 2602.20206', 'Mitigating “Epistemic Debt” … (2026, 심사 전)'],
      ['천지일보', '넥슨 오윤호 실장 NDC 26 2026.6.17'],
      ['arXiv 2603.14133', "CS Achievement and Writing Skills Predict Vibe Coding (CHI '26)"],
      ['Sonar', 'State of Code Developer Survey 2026'],
      ['Anthropic', 'How AI assistance impacts the formation of coding skills 2026.1.29'],
      ['왜이코드', '최종 보고서 2026.12.22~23'],
    ].map(([a, b]) => `<li><b>${a}</b><span>${b}</span></li>`).join('')}</ul></div>`,
    notes: '예비 장입니다.',
  },
]
