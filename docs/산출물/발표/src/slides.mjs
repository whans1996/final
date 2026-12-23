// 발표 19장의 글과 자리. 글을 고치면 `node build.mjs`로 HTML을 다시 만든다.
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
const card = (d, em, num, dec, tone, p, small) =>
  `<article class="card r" style="--d:${d}s"><em>${em}</em><strong class="${tone}"><span data-count="${num}" data-dec="${dec}">${num}</span>%</strong><p>${p}</p><small>${small}</small></article>`
const row = (name, marks, last) =>
  `<div class="l">${name}</div>${marks
    .split('')
    .map((m, i) => `<div class="${i === 3 ? 'us' : ''}${last && i === 3 ? ' last' : ''}">${mark[m]}</div>`)
    .join('')}`
const use = (d, tone, em, rows) =>
  `<article class="card use r" style="--d:${d}s"><em class="${tone}">${em}</em><ul>${rows.map(([a, b]) => `<li><b>${a}</b><span>${b}</span></li>`).join('')}</ul></article>`
const trouble = (d, a, small, b, c) =>
  `<div class="tr r" style="--d:${d}s"><div class="card"><span>${a}</span><small>${small}</small></div><div class="card"><span>${b}</span></div><div class="card to"><span>${c}</span></div></div>`
const bar = (name, v, unit, w, on, big = '') =>
  `<div class="hbar ${big}"><span>${name}</span><div class="bar ${on ? 'on' : ''}" style="width:${w}%"></div><b>${v}${unit}</b></div>`
const chip = (names) => `<div class="row">${names.map((n) => `<div class="ci">${ic(n)}<span>${n}</span></div>`).join('')}</div>`
const node = (list) => `<div class="row">${list.map(([n, s]) => `<div class="ci">${ic(n)}<span>${n}<small>${s}</small></span></div>`).join('')}</div>`
const stack = (d, em, names) =>
  `<article class="card r" style="--d:${d}s"><em>${em}</em>${names.map((n) => `<div>${ic(n)}<span>${n}</span></div>`).join('')}</article>`

/** sky: night(문제) · day(해결). notes: 발표자만 보는 메모 (PPT 발표자 노트) */
export const slides = [
  {
    sky: 'night', cls: 'cover', buddy: 'x=430 h=640 mood=idle act=right', title: '표지',
    html: `<div class="txt"><h1 class="r" style="--d:.3s">왜이코드</h1><p class="en r" style="--d:.5s"><span class="o">Way</span>Code</p>
<p class="sub r" style="--d:.8s">AI로 만든 프로젝트를,<br>설명할 수 있는 나의 지식으로</p><p class="names r" style="--d:1s"><span>김동환</span><span>김준섭</span></p></div>`,
    notes: '왜이코드입니다. "왜 이 코드인가?"라는 물음표를, 코드의 길(Way)로 펴 주는 서비스입니다.',
  },
  {
    sky: 'night', cls: 'hero', buddy: 'x=1500 h=480 mood=think pose=tilt', title: '저도 AI를 씁니다',
    html: `<p class="sub r">회사도, 개인도 AI와 함께 개발합니다.</p><h2 class="xl r" style="--d:.3s">저도 AI를 씁니다.</h2>
<h2 class="r" style="--d:1s;margin-top:70px;font-size:96px">내 프로젝트,<br><span class="o">설명할 수 있나요?</span></h2>`,
    notes: '회사도, 개인도 AI와 함께 개발합니다. 저희도 그랬습니다. 그런데 한 가지를 물어보겠습니다. 내 프로젝트를 설명할 수 있나요?',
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
<p class="src">자사 서비스 코드 · 퀴즈 오답 시 복습 계획 저장</p>`,
    notes: '실제로 저희 서비스에 있는 코드입니다. 퀴즈를 틀리면 복습 계획을 저장합니다. 왜 그냥 INSERT가 아니라 INSERT IGNORE일까요? 만들고 나서 이 질문에 바로 답하지 못했습니다.',
  },
  {
    sky: 'night', buddy: 'x=1640 h=132 mood=sad', title: '만들 수는 있는데, 설명하지 못합니다',
    html: `<h2 class="r">만들 수는 있는데, <span class="o">설명하지 못합니다.</span></h2><div class="body"><div class="cards nums">
${card(0.35, 'AI 확산', 90.5, 1, 'b', 'SW 기업의<br>에이전틱 AI 활용률', 'AI를 쓰거나 쓸 계획인 개발자 84%')}
${card(0.5, '코드 이해', 26, 0, '', 'AI 코드를 충분히<br>이해한다고 확신', '개발자·리더 377명 설문')}
${card(0.65, '채용 평가', 43.2, 1, '', 'AI 없이 치른<br>신입 시험의 0점 비율', '패션 기업 지원자 1,300여 명')}
${card(0.8, '코드 수정', 77, 0, 'o', 'AI에 맡긴 그룹의<br>수정 실패율', '코드를 설명하게 한 그룹은 39%')}</div>
<div class="card ask r" style="--d:1.1s"><span class="who">면접의 질문</span><div><p>“이 코드는 어떤 기능을 하고, <span class="o">왜 이렇게</span> 구현했나요?”</p><small>넥슨 기술 면접 담당 오윤호 실장 · NDC 26</small></div></div></div>
<p class="src">SPRi 2026.12 · Stack Overflow 2025 · LeadDev 2026 (CodeRabbit 후원) · 서울신문 2026.12.6 · arXiv 2602.20206 (심사 전) · 천지일보 2026.6.17</p>`,
    notes: '저희만 그런 게 아니었습니다. AI는 거의 모두가 쓰지만, AI 코드를 충분히 이해한다고 확신하는 사람은 26%입니다. AI에 맡긴 그룹은 77%가 수정에 실패했습니다. 그리고 면접관은 "왜"를 묻습니다.',
  },
  {
    sky: 'night', id: 'way', buddy: 'none=1', title: 'Way + Code',
    html: `<div class="t1"><h2 class="r">Why this code?</h2><p class="sub r" style="--d:.3s">“왜 이 코드인가”</p></div>
<div class="t2"><h2><span class="b">Way</span> + <span class="o">Code</span></h2><p class="sub">물음표를 펴면, 길이 됩니다.</p></div>
<svg id="curl" viewBox="0 0 1920 1080" width="1920" height="1080"><path fill="none" stroke-linecap="round" stroke-linejoin="round"/><circle/></svg>
${sign(280, '화면', '버튼 클릭', 1.1)}${sign(700, 'API', '요청 수신', 1.25)}${sign(1120, '업무 처리', '규칙 적용', 1.4)}${sign(1540, 'DB', '데이터 저장', 1.55)}
<span class="step"></span>`,
    notes: '(한 번 누르면 물음표가 펴집니다) "왜 이 코드인가"에서 출발했습니다. 물음표를 펴면 길이 됩니다. 화면에서 누른 버튼이 API로, 업무 처리로, DB로 이어지는 코드의 길입니다. 그래서 Way + Code, 왜이코드입니다.',
  },
  {
    sky: 'day', buddy: 'x=1760 h=128 mood=smile', title: '다른 서비스와 뭐가 다를까요?',
    html: `<h2 class="r">다른 서비스와 뭐가 다를까요?</h2><div class="body r" style="--d:.35s"><div class="cmp">
<div class="h"></div><div class="h"><span>코드 위키 · AI 채팅</span><small>DeepWiki · Copilot</small></div><div class="h"><span>학습 플랫폼</span><small>인프런 · 코드잇</small></div><div class="h"><span>면접 준비</span><small>사람인 · Final Round AI</small></div><div class="h us"><span>왜이코드</span></div>
${row('내 코드가 교재', 'ynny')}${row('근거 파일·줄 표시', 'ynny')}${row('내 수준에 맞춘 설명', 'npny')}${row('퀴즈 · 복습', 'npny')}${row('면접 답을 코드와 대조', 'nnny', true)}</div></div>
<div class="legend r" style="--d:.7s">${mark.y}<span>있음</span>${mark.p}<span>일부</span>${mark.n}<span>없음</span></div>
<p class="src">자체 조사: 유사 서비스 68개 (2026.12.11), 유형별 대표 기능 기준</p>`,
    notes: '비슷한 서비스 68개를 조사했습니다. 코드를 설명해 주는 곳, 가르쳐 주는 곳, 면접을 돕는 곳은 따로 있었습니다. 내 코드로 배우고, 내 코드로 면접 답까지 확인하는 곳은 없었습니다.',
  },
  {
    sky: 'day', cls: 'many', buddy: 'x=90 h=230 mood=happy tour=1 prop=bag', title: '내 코드로 읽고, 풀고, 설명합니다',
    html: `<h2 class="r">내 코드로 읽고, 풀고, 설명합니다.</h2><p class="sub r" style="--d:.25s;margin-top:18px"><span class="o">입문 · 주니어 · 숙련</span> 수준에 맞춘 설명</p>
${[['올리기', '저장소 주소<br>또는 ZIP'], ['분석', 'AI 분석<br>코드 검증'], ['지도', '구조와 흐름<br>파악'], ['배우기', '흐름별 학습<br>퀴즈'], ['복습', '틀린 개념<br>다음 날 복습'], ['말하기', '면접 답을<br>코드와 대조']].map(([a, b], i) => sign(175 + i * 268, a, b, 0.4 + i * 0.12)).join('')}`,
    notes: '저장소 주소만 넣으면 AI가 분석하고, 코드로 한 번 더 검증합니다. 지도로 전체를 보고, 흐름을 따라 읽고, 퀴즈를 풀고, 틀린 것은 다음 날 복습합니다. 마지막에는 면접 답을 말하고 코드와 맞춰 봅니다.',
  },
  {
    sky: 'day', cls: 'demo center', buddy: 'x=170 h=300 mood=happy act=right', title: 'DEMO',
    html: `<h2 class="r"><span class="o">D</span><span class="b">E</span><span class="o">M</span><span class="b">O</span></h2><p class="sub r" style="--d:.3s">직접 걸어 보겠습니다.</p>
${['왜? 문제', '분석 요청', '지도', '읽기', '개념 카드', '확인', '면접', '복습'].map((n, i) => sign(420 + i * 192, n, '', 0.5 + i * 0.08)).join('')}`,
    notes: '시연 약 4분. 왜? 문제 → 로그인·분석 요청 → 지도 → 읽기 → 개념 카드 → 확인 → 면접 답을 말로 → 복습과 내 길.',
  },
  {
    sky: 'day', buddy: 'x=1760 h=128 mood=focus prop=helmet', title: '우리는 AI를 이렇게 썼습니다',
    html: `<h2 class="r">우리는 AI를 이렇게 썼습니다.</h2><div class="body cards two">
${use(0.35, 'b', '서비스 안에서', [['설명', '수준별로 제공'], ['퀴즈', '내 코드로 출제'], ['코드 질문', '근거를 들어 답변'], ['면접', '답을 코드와 대조']])}
${use(0.55, 'o', '만드는 동안', [['구현', 'Claude Code'], ['리뷰', '에이전트 + Codex'], ['개념 카드', '공식 문서와 대조'], ['안전장치', '위험한 명령 차단']])}</div>`,
    notes: '서비스 안에서는 설명, 퀴즈, 코드 질문, 면접에 AI를 씁니다. 만드는 동안에는 구현과 리뷰에 쓰되, 개념 카드는 공식 문서와 대조하고, 위험한 명령은 자동으로 막았습니다.',
  },
  {
    sky: 'day', buddy: 'x=1760 h=128 mood=think prop=helmet', title: 'AI 관련 트러블슈팅이 있었습니다',
    html: `<h2 class="r">AI 관련 트러블슈팅이 있었습니다.</h2><div class="body">
<div class="tr hd r" style="--d:.3s"><span>문제</span><span>원인</span><span class="o">해결</span></div>
${trouble(0.45, '퀴즈 정답이 틀렸습니다', '코드는 200, 해설은 201', '코드를 확인하지 않은<br>AI의 추측', '근거 줄 인용 필수<br>+ 2차 검수')}
${trouble(0.7, '한 계층에서만 출제했습니다', '개념·퀴즈가 컨트롤러에 집중', '모델이 아닌 입력 순서<br>글자 한도 초과분 누락', '계층별 순환 배치<br>(라운드로빈)')}
${trouble(0.95, '동시 요청에 데이터가 어긋났습니다', 'AI와 작성한 코드 · 탈퇴 중 생성된 팀 누락', '잠금 이전의<br>스냅샷 조회', '행 잠금 후 조회<br>(FOR UPDATE)')}</div>
<p class="src">왜이코드 개발 기록 (작업로그 · 생성형 AI 활용 문서, 2026.12)</p>`,
    notes: '첫째, 코드는 200인데 해설은 201이라고 했습니다. 근거 줄을 반드시 인용하게 하고 두 번 검수했습니다. 둘째, 문제가 컨트롤러에만 몰렸습니다. 모델이 아니라 입력 순서 탓이라 계층별로 돌아가며 넣었습니다. 셋째, 동시에 요청하면 데이터가 어긋났습니다. 행을 잠근 뒤에 읽도록 바꿨습니다.',
  },
  {
    sky: 'day', buddy: 'x=1760 h=128 mood=wow', title: '결국 필요한 건, 지식입니다',
    html: `<h2 class="r">결국 필요한 건, <span class="o">지식</span>입니다.</h2><div class="body"><div class="cards two">
<article class="card know r" style="--d:.35s"><em>AI 코딩 점수 차이를 설명하는 정도</em><div style="height:26px"></div>${bar('전공 지식 (CS)', '12.5', '%', 100, true, 'big')}${bar('글쓰기', '5.9', '%', 47, false, 'big')}<p style="margin-top:34px">전공 지식의 영향이 글쓰기의 <span class="o">약 2배</span></p></article>
<article class="card know r" style="--d:.6s"><em>AI 시대에 가장 중요해질 역량</em>${bar('AI 코드 검증', 47, '%', 100, true)}${bar('프롬프트', 42, '%', 89)}${bar('도메인 지식', 27, '%', 57)}${bar('설계', 25, '%', 53)}${bar('보안', 24, '%', 51)}</article></div>
<div class="chips r" style="--d:.9s"><span>CS</span><span>AI</span><span class="on">검증</span><span>보안</span><span>설계</span></div></div>
<p class="src">ETH Zürich, CHI 2026 (대학생 100명, 상관 연구) · Sonar State of Code 2026 (개발자 1,149명, 복수 선택)</p>`,
    notes: 'AI를 잘 쓰는 데도 기본기가 필요합니다. 전공 지식이 AI 코딩 점수에 미치는 영향은 글쓰기의 약 2배였고, 개발자들은 앞으로 가장 중요한 역량으로 AI 코드 검증을 꼽았습니다. 결국 필요한 건 지식입니다.',
  },
  {
    sky: 'day', buddy: 'x=90 h=230 mood=happy tour=1', title: '그래서, 왜이코드가 필요합니다',
    html: `<h2 class="xl r">그래서,</h2><h2 class="xl r" style="--d:.3s"><span class="o">왜이코드</span>가 필요합니다.</h2><p class="sub r" style="--d:.55s;margin-top:22px">개념 카드 350장 · CS · DB · 웹 · 보안 · 언어와 프레임워크 · 도구</p>
${[['내 코드', 'AI와 함께 작성'], ['필요한 지식', '개념 카드'], ['내 것으로', '설명 · 퀴즈 · 복습'], ['내 말로', '직접 고치고 설명']].map(([a, b], i) => sign(330 + i * 400, a, b, 0.7 + i * 0.15)).join('')}`,
    notes: 'AI와 함께 작성한 내 코드에서 필요한 지식을 찾고, 설명과 퀴즈와 복습으로 내 것으로 만들어, 직접 고치고 내 말로 설명합니다. 개념 카드는 350장입니다.',
  },
  {
    sky: 'day', cls: 'hero', buddy: 'x=1560 h=560 mood=star act=done', title: '코드는 AI가 써도, 설명은 내가 합니다',
    html: `<h2 class="xl r">코드는 AI가 써도,</h2><h2 class="xl r" style="--d:.7s"><span class="o">설명은 내가</span> 합니다.</h2><p class="sub r" style="--d:1.3s;margin-top:40px">이제, “왜 이 코드인가?”에 답할 수 있습니다.</p>`,
    notes: '코드는 AI가 써도, 설명은 내가 합니다. 이제 "왜 이 코드인가?"에 답할 수 있습니다.',
  },
  {
    sky: 'day', cls: 'center', buddy: 'x=960 h=470 mood=happy act=right paved=1', title: '감사합니다',
    html: `<h1 class="r" style="margin-top:20px">감사합니다.</h1><p class="names r" style="--d:.4s;justify-content:center;margin-top:16px"><span>김동환</span><span>김준섭</span></p>`,
    notes: '감사합니다.',
  },
  {
    sky: 'day', id: 'qa', cls: 'qa', buddy: 'x=440 h=470 mood=curious pose=tilt paved=1', title: 'Q&A',
    html: `<div class="credits"><div class="roll"><h4>이렇게 만들었습니다</h4>
<em>화면</em>${chip(['Vue 3', 'Pinia', 'Vite', 'Tailwind CSS'])}<em>서버</em>${chip(['Java 21', 'Spring Boot 4', 'MyBatis', 'MySQL 8'])}<em>AI</em>${chip(['OpenAI API', 'Spring AI', 'SSAFY GMS'])}
<em>개발</em>${chip(['Claude Code', 'Codex', 'GitHub Actions', 'Testcontainers'])}<em>배포</em>${chip(['Docker', 'Caddy', 'Google Cloud', 'GitHub'])}
<h4>요청은 이렇게 흐릅니다</h4>${node([['브라우저', 'Vue 3 · Pinia'], ['Caddy', 'TLS · 화면 파일'], ['Spring Boot', 'Java 21 · 인증 · 분석'], ['MySQL 8', 'MyBatis · Flyway']])}
<em>서버가 부르는 곳</em>${node([['GitHub API', '저장소 가져오기'], ['OpenAI API', '분석 · 퀴즈 · 설명'], ['SSAFY GMS', '장애 시 전환']])}
<em>배포</em>${node([['GitHub Actions', '이미지 빌드'], ['GHCR', '이미지 저장소'], ['Google Cloud VM', 'Docker Compose 3개']])}
<h4>만든 사람</h4><div class="row"><div class="ci"><span>김동환</span></div><div class="ci"><span>김준섭</span></div></div></div></div><h1>Q&amp;A</h1>`,
    notes: '질문을 받습니다. 예비 장: 1 기술 구성 · 2 근거가 붙는 설명 · 3 AI 코딩과 이해도 · 4 출처 (화면 파일에서는 숫자 키, PPT에서는 장 번호 + Enter)',
  },
  {
    sky: 'day', id: 'x1', cls: 'backup', buddy: 'x=1760 h=128 prop=helmet', title: '이렇게 만들었습니다',
    html: `<p class="tag">예비 1 / 4</p><h2 class="r">이렇게 만들었습니다.</h2><div class="body"><div class="cards stack">
${stack(0.2, '화면', ['Vue 3', 'Pinia', 'Vite', 'Tailwind CSS'])}${stack(0.3, '서버', ['Java 21', 'Spring Boot 4', 'MyBatis', 'MySQL 8'])}${stack(0.4, 'AI', ['OpenAI API', 'Spring AI', 'SSAFY GMS'])}${stack(0.5, '개발', ['Claude Code', 'Codex', 'GitHub Actions', 'Testcontainers'])}${stack(0.6, '배포', ['Docker', 'Caddy', 'Google Cloud', 'GitHub'])}</div>
<div class="card arch r" style="--d:.8s">${[['브라우저', 'Vue 3 · Pinia'], ['Caddy', 'TLS · 화면 파일'], ['Spring Boot', '인증 · 분석'], ['MySQL 8', 'Flyway']].map(([a, b]) => `<div><b>${a}</b><small>${b}</small></div>`).join('<i>→</i>')}</div></div>`,
    notes: '예비 장입니다. 질문이 나오면 씁니다.',
  },
  {
    sky: 'day', id: 'x2', cls: 'backup', buddy: 'x=1760 h=128 mood=smile', title: '설명에는 근거가 붙습니다',
    html: `<p class="tag">예비 2 / 4</p><h2 class="r">설명에는 근거가 붙습니다.</h2><div class="body"><div class="ev">
<div class="r" style="--d:.3s">${code(['<span class="a">@Transactional</span>', '<span class="k">public</span> Token login(LoginRequest req) {', '  User user = users.findByEmail(req.email());', '  passwords.verify(req.password(), user.hash());', '  <span class="k">return</span> tokens.issue(user);', '}'], 12)}</div>
<div class="r" style="--d:.5s"><article class="card claim"><b class="b">코드에서 확인</b><span>비밀번호 확인<br>AuthService.java:14-15</span></article><article class="card claim"><b class="o">추정</b><span>코드에 없는 이름이 나오면<br>‘AI의 해석’으로 표시</span></article></div></div>
<p class="sub r" style="--d:.7s;font-size:28px">예시 화면</p></div>`,
    notes: '예비 장입니다. AI가 어떻게 근거를 대는지 물으면 씁니다.',
  },
  {
    sky: 'day', id: 'x3', cls: 'backup', buddy: 'x=1760 h=128 mood=wow', title: 'AI로 짜면, 덜 이해합니다',
    html: `<p class="tag">예비 3 / 4</p><h2 class="r">AI로 짜면, 덜 이해합니다.</h2><div class="body"><div class="card know r" style="--d:.3s;height:330px"><em>과제 직후 퀴즈 평균</em><div style="height:16px"></div>${bar('직접 코딩', 67, '점', 100, false, 'big')}${bar('AI와 코딩', 50, '점', 75, true, 'big')}</div>
<p class="sub r" style="--d:.7s;margin-top:44px;color:var(--ink);font-weight:800">다만, AI에게 <span class="o">되묻고 설명을 요청하면</span> 이해도가 올라갑니다.</p></div>
<p class="src">Anthropic, 2026.1 · 주니어 중심 개발자 52명 무작위 실험, 과제 직후 퀴즈 평균 · 되묻기 효과는 소집단 관찰</p>`,
    notes: '예비 장입니다. AI를 쓰면 정말 이해도가 떨어지냐고 물으면 씁니다.',
  },
  {
    sky: 'day', id: 'x4', cls: 'backup', buddy: 'x=1800 h=110', title: '출처',
    html: `<p class="tag">예비 4 / 4</p><h2 class="r">출처</h2><div class="body" style="top:236px"><ul class="refs r" style="--d:.2s">${[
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
