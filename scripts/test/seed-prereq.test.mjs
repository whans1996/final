// 시드 선수 개념 (WP-7 AC12, G9). 카드 frontmatter `prereq:`(쉼표로 나눈 카드 이름) → R__seed_prereqs.sql
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { CATEGORY_ORDER, parseCard, renderCard } from '../lib/seed/card.mjs';
import { checkFormat } from '../lib/seed/format.mjs';
import { PREREQ_OUT, buildPrereqSql, parsePrereqNames, prereqProblems } from '../lib/seed/prereq.mjs';

const RULES = { src: 'data/seed/concepts', categories: new Set(CATEGORY_ORDER), hosts: new Set(['docs.oracle.com']) };

const card = (name, prereq, category = 'java') => {
  const c = parseCard(
    renderCard(
      { name, category, difficulty: 'BEGINNER', summary: `${name} 요약`, body: '본문', example_code: '', reference_url: 'https://docs.oracle.com/javase/' },
      [{ lang: 'java', code: 'int a = 1;' }],
    ),
    `${name}.md`,
  );
  if (prereq !== undefined) c.front.prereq = prereq;
  return c;
};

test('WP7_AC12 prereq 값은 쉼표로 나눈 카드 이름이고 빈칸·중복은 버린다', () => {
  assert.deepEqual(parsePrereqNames('HTTP 헤더, JWT ,HTTP 헤더,,'), ['HTTP 헤더', 'JWT']);
  assert.deepEqual(parsePrereqNames(undefined), []);
});

test('WP7_AC12 없는 이름·자기 자신·순환을 문제로 낸다', () => {
  const cards = [
    card('A', 'B'),
    card('B', 'C'),
    card('C', 'A'),
    card('D', 'D'),
    card('E', '없는 카드'),
    card('F', 'A'),
  ];
  const problems = prereqProblems(cards);
  const of = (file) => problems.filter((p) => p.file === file).map((p) => p.message);

  assert.ok(of('D.md').some((m) => m.includes('자기 자신')));
  assert.ok(of('E.md').some((m) => m.includes('없는 카드')));
  const cycle = problems.filter((p) => p.message.includes('순환'));
  assert.equal(cycle.length, 1, '순환 하나는 한 번만 알린다');
  assert.ok(cycle[0].message.includes('A → B → C → A'));
  assert.deepEqual(of('F.md'), []);
});

test('WP7_AC12 문제가 없으면 빈 목록이고 checkFormat이 같은 문제를 오류로 낸다', () => {
  assert.deepEqual(prereqProblems([card('A', 'B'), card('B'), card('C', 'A, B')]), []);

  const issues = checkFormat([card('A', '없는 카드'), card('B')], RULES).filter((i) => i.item === 'prereq');
  assert.equal(issues.length, 1);
  assert.equal(issues[0].severity, 'error');
  assert.equal(issues[0].file, 'A.md');
});

test('WP7_AC12 SQL은 시드 카드의 선수 연결을 지우고 이름으로 다시 넣는다', () => {
  const sql = buildPrereqSql([card('JWT', "HTTP 헤더, 서명 'RS256'"), card('HTTP 헤더'), card("서명 'RS256'")]);

  assert.match(sql, /^-- 생성 파일, 직접 고치지 말 것\./);
  assert.match(sql, /DELETE cp FROM concept_prerequisites cp JOIN concepts c ON c\.id = cp\.concept_id WHERE c\.source = 'SEED';/);
  assert.match(sql, /INSERT INTO concept_prerequisites \(concept_id, prereq_id\)/);
  assert.match(sql, /SELECT 'JWT' AS name, 'HTTP 헤더' AS prereq/);
  assert.match(sql, /UNION ALL SELECT 'JWT', '서명 ''RS256'''/);
  assert.match(sql, /JOIN concepts p ON p\.name = l\.prereq/);
  assert.ok(PREREQ_OUT.endsWith('R__seed_prereqs.sql'), '카드 시드(R__seed_concepts) 뒤에 실행되는 이름');
  assert.ok('seed_prereqs' > 'seed_concepts' && 'seed_prereqs' > 'seed_ncs_units');
});

test('WP7_AC12 연결이 없으면 지우기만 한다', () => {
  const sql = buildPrereqSql([card('A'), card('B')]);
  assert.match(sql, /DELETE cp FROM concept_prerequisites/);
  assert.doesNotMatch(sql, /INSERT INTO/);
});
