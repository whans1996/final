import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { findSymbolRange } from '@/utils/symbolRange'

// 테스트 조각은 직접 쓴 것이다 (eval 데이터를 쓰지 않는다, CLAUDE.md 절대 규칙 11)
const lines = (...rows) => rows.join('\n')

const JAVA_SERVICE = lines(
  'package demo;', // 1
  '', // 2
  '// create(Todo) 를 부르는 곳이 많다 {', // 3
  '/* public Todo create(Todo t) { */', // 4
  'public class TodoService {', // 5
  '  private final String hint = "create(x) {";', // 6
  '  void prepare() {', // 7
  '    repo.create(todo);', // 8
  '    Todo t = create(req, () -> {', // 9
  '    });', // 10
  '  }', // 11
  '', // 12
  '  public Todo create(TodoRequest req) {', // 13
  '    if (req == null) {', // 14
  '      throw new IllegalArgumentException("}");', // 15
  '    }', // 16
  "    char c = '}';", // 17
  '    return repo.save(req);', // 18
  '  }', // 19
  '}', // 20
)

describe('findSymbolRange 위치 찾기 (U-1a AC1)', () => {
  it('AC1 symbol의 메서드 선언 블록을 찾는다 (주석·문자열·호출은 건너뛴다)', () => {
    expect(findSymbolRange(JAVA_SERVICE, 'TodoService.create', 'src/TodoService.java')).toEqual({
      start: 13,
      end: 19,
    })
  })

  it('AC1 구분자 # :: 와 끝의 괄호를 뗀다', () => {
    for (const symbol of [
      'TodoService#create',
      'TodoService::create()',
      'TodoService.create(TodoRequest)',
    ]) {
      expect(findSymbolRange(JAVA_SERVICE, symbol, 'TodoService.java')).toEqual({
        start: 13,
        end: 19,
      })
    }
  })

  it('AC1 Java 선언의 { 가 다음 줄에 있어도 찾는다 (throws 포함)', () => {
    const code = lines(
      'class A {', // 1
      '  public void create(String name)', // 2
      '      throws IOException', // 3
      '  {', // 4
      '    run();', // 5
      '  }', // 6
      '}', // 7
    )
    expect(findSymbolRange(code, 'A.create', 'A.java')).toEqual({ start: 2, end: 6 })
  })

  it('AC1 Java 추상 메서드처럼 { 보다 ; 가 먼저면 선언으로 보지 않는다', () => {
    const code = lines('interface Repo {', '  Todo create(Todo t);', '}')
    expect(findSymbolRange(code, 'Repo.create', 'Repo.java')).toBeNull()
  })

  it.each([
    ['function 선언', lines('// x', 'export async function create(a) {', '  return a', '}'), 2, 4],
    ['메서드 축약', lines('class S {', '  async create(a, b) {', '    go()', '  }', '}'), 2, 4],
    ['create = (', lines('class S {', '  create = (a) => {', '    go()', '  }', '}'), 2, 4],
    ['create = async (', lines('obj.create = async (a) => {', '  go()', '}'), 1, 3],
    [
      'create: function',
      lines('export default {', '  create: function (a) {', '    go()', '  },', '}'),
      2,
      4,
    ],
    ['create: (', lines('const api = {', '  create: (a) => {', '    go()', '  },', '}'), 2, 4],
    ['const create = (', lines('const create = (a = {}) => {', '  go()', '}'), 1, 3],
  ])('AC1 JS %s 를 찾는다', (_, code, start, end) => {
    expect(findSymbolRange(code, 'todo.create', 'src/todo.js')).toEqual({ start, end })
  })

  it('AC1 JS 호출(create(x).then(...) {)은 메서드 축약으로 보지 않는다', () => {
    const code = lines(
      'function run() {', // 1
      '  create(x).then(() => {', // 2
      '    done()', // 3
      '  })', // 4
      '}', // 5
      'function create(x) {', // 6
      '  return x', // 7
      '}', // 8
    )
    expect(findSymbolRange(code, 'create', 'run.mjs')).toEqual({ start: 6, end: 8 })
  })

  it('AC1 .ts 의 반환 타입이 붙은 메서드를 찾는다', () => {
    const code = lines(
      'export class S {',
      '  public create(a: string): Promise<void> {',
      '    return go(a)',
      '  }',
      '}',
    )
    expect(findSymbolRange(code, 'S.create', 'src/s.ts')).toEqual({ start: 2, end: 4 })
  })

  it('AC1 .vue 는 <script> 안만 본다 (template 글의 따옴표·괄호에 흔들리지 않는다)', () => {
    const code = lines(
      '<template>', // 1
      "  <p>Don't create(x) { here</p>", // 2
      '</template>', // 3
      '<script setup>', // 4
      "import { ref } from 'vue'", // 5
      'async function create(form) {', // 6
      '  await save(form)', // 7
      '}', // 8
      '</script>', // 9
    )
    expect(findSymbolRange(code, 'TodoForm.create', 'src/TodoForm.vue')).toEqual({
      start: 6,
      end: 8,
    })
  })

  it('AC1 짝이 맞는 } 가 없으면 end = start', () => {
    const code = lines('class A {', '  void create() {', '    run();')
    expect(findSymbolRange(code, 'A.create', 'A.java')).toEqual({ start: 2, end: 2 })
  })
})

describe('findSymbolRange Java 호출 오탐 (U-1a AC1, reviewer)', () => {
  it.each([
    ['람다 인자', '    create(x, () -> {'],
    ['익명 클래스 인자', '    create(new Callback() {'],
    ['if 조건 안 호출', '    if (n > create(x)) {'],
    ['문장 앞 호출 뒤 블록', '    create(x); {'],
  ])('AC1 %s 로 부르는 줄은 선언으로 보지 않는다', (_, call) => {
    const code = lines(
      'class A {', // 1
      '  void run() {', // 2
      call, // 3
      '    });', // 4
      '  }', // 5
      '  private void create(Object x) {', // 6
      '    go(x);', // 7
      '  }', // 8
      '}', // 9
    )
    expect(findSymbolRange(code, 'A.create', 'A.java')).toEqual({ start: 6, end: 8 })
  })

  it('AC1 throws 절이 여러 개여도 선언으로 본다', () => {
    const code = lines(
      'class A {',
      '  void create() throws IOException, demo.MyError {',
      '  }',
      '}',
    )
    expect(findSymbolRange(code, 'A.create', 'A.java')).toEqual({ start: 2, end: 3 })
  })
})

describe('findSymbolRange 깨진 큰 입력 (U-1a AC4, reviewer)', () => {
  const quick = (content, symbol, path) => {
    const started = performance.now()
    findSymbolRange(content, symbol, path)
    return performance.now() - started
  }

  it.each([
    ['Java 짝 없는 괄호 2만 줄', 'create(a, (b\n'.repeat(20000), 'A.java'],
    ['JS 짝 없는 괄호 2만 줄', 'create = (a, (b\n'.repeat(20000), 'a.js'],
    ['짝 없는 ( 한 줄', 'create' + '('.repeat(200000), 'a.js'],
    ['닫히지 않은 <script 2만 개', '<script\n'.repeat(20000), 'A.vue'],
    ['닫히지 않은 <select 3만 개', '<select \n'.repeat(30000), 'A.xml'],
    ['async 뒤 공백 5만 개', 'async' + ' '.repeat(50000) + 'create', 'a.js'],
    ['닫히지 않은 정규식 /[ 반복 한 줄 (#272)', '(/['.repeat(100000), 'a.js'],
    ['닫히지 않은 반환 타입 { 반복 한 줄 (#272)', 'function create(): {'.repeat(50000), 'a.ts'],
  ])('AC4 %s 도 금방 끝난다 (3초 안)', (_, content, path) => {
    // 이차 이상으로 늘어나면 수십 초가 걸린다. 1초는 같은 PC에서 BE 테스트가 함께 돌 때 1.1초로 흔들려(12-08 pre-push) 3초로 둔다
    expect(quick(content, 'A.create', path)).toBeLessThan(3000)
  })
})

describe('findSymbolRange 오버로드·타입 (U-1a AC2)', () => {
  it('AC2 같은 이름 선언이 여러 개면 첫 번째를 쓴다', () => {
    const code = lines(
      'class A {', // 1
      '  void create(String a) {', // 2
      '  }', // 3
      '  void create(String a, int b) {', // 4
      '  }', // 5
      '}', // 6
    )
    expect(findSymbolRange(code, 'A.create', 'A.java')).toEqual({ start: 2, end: 3 })
  })

  it('AC2 클래스 부분과 같은 이름의 타입이 있으면 그 타입 안에서 찾는다', () => {
    const code = lines(
      'class Other {', // 1
      '  void create() {', // 2
      '  }', // 3
      '}', // 4
      'class TodoService {', // 5
      '  void create() {', // 6
      '  }', // 7
      '}', // 8
    )
    expect(findSymbolRange(code, 'TodoService.create', 'TodoService.java')).toEqual({
      start: 6,
      end: 7,
    })
  })

  it.each([
    ['class', '@RestController\npublic class TodoController {\n}', 2],
    ['interface', '\npublic interface TodoController extends X {\n}', 2],
    ['enum', 'enum TodoController { A, B }', 1],
    ['record', '// r\n\npublic record TodoController(String a) {}', 3],
  ])('AC2 메서드 이름 없는 symbol이면 %s 선언 줄 하나를 돌려준다', (_, code, line) => {
    expect(findSymbolRange(code, 'TodoController', 'TodoController.java')).toEqual({
      start: line,
      end: line,
    })
  })
})

describe('findSymbolRange MyBatis XML (U-1a AC3)', () => {
  const XML = lines(
    '<?xml version="1.0" encoding="UTF-8"?>', // 1
    '<mapper namespace="demo.TodoMapper">', // 2
    '  <!-- <insert id="insert"> 예전 쿼리', // 3
    '  </insert> -->', // 4
    '  <select id="findAll" resultType="Todo">', // 5
    '    SELECT * FROM todo', // 6
    '  </select>', // 7
    '  <insert', // 8
    "      id='insert'", // 9
    '      useGeneratedKeys="true">', // 10
    '    INSERT INTO todo (title) VALUES (#{title})', // 11
    '  </insert>', // 12
    '  <resultMap id="todoMap" type="Todo">', // 13
    '    <id property="id" column="id"/>', // 14
    '  </resultMap>', // 15
    '</mapper>', // 16
  )

  it('AC3 id 속성(작은따옴표 포함)을 가진 태그의 여는 줄부터 닫는 줄까지 (주석 안은 건너뛴다)', () => {
    expect(findSymbolRange(XML, 'TodoMapper.insert', 'mapper/TodoMapper.xml')).toEqual({
      start: 8,
      end: 12,
    })
  })

  it('AC3 select·resultMap 도 찾는다', () => {
    expect(findSymbolRange(XML, 'TodoMapper.findAll', 'TodoMapper.xml')).toEqual({
      start: 5,
      end: 7,
    })
    expect(findSymbolRange(XML, 'TodoMapper#todoMap', 'TodoMapper.xml')).toEqual({
      start: 13,
      end: 15,
    })
  })
})

describe('findSymbolRange 못 찾음·자르기 (U-1a AC4)', () => {
  it.each([
    ['symbol null', JAVA_SERVICE, null, 'A.java'],
    ['symbol 빈 문자열', JAVA_SERVICE, '  ', 'A.java'],
    ['선언 없음', JAVA_SERVICE, 'TodoService.delete', 'A.java'],
    ['yml', 'create: 1\n', 'app.create', 'application.yml'],
    ['sql', 'CREATE TABLE create (id int);', 'create', 'V1__init.sql'],
    ['path 없음', JAVA_SERVICE, 'TodoService.create', null],
    ['content 없음', null, 'TodoService.create', 'A.java'],
  ])('AC4 %s 이면 null', (_, content, symbol, path) => {
    expect(() => findSymbolRange(content, symbol, path)).not.toThrow()
    expect(findSymbolRange(content, symbol, path)).toBeNull()
  })

  it('AC4 블록이 80줄을 넘으면 end = start + 79', () => {
    const body = Array.from({ length: 100 }, (_, i) => `    run${i}();`)
    const code = lines('class A {', '  void create() {', ...body, '  }', '}')
    expect(findSymbolRange(code, 'A.create', 'A.java')).toEqual({ start: 2, end: 81 })
  })
})

describe('findSymbolRange JS 정규식 리터럴·TS 반환 타입 (U-1a AC1, #272)', () => {
  it('AC1 정규식 리터럴 안의 짝 없는 { 는 세지 않는다', () => {
    const code = lines(
      'function create(s) {', // 1
      '  const open = /\\{/g', // 2
      '  return s.replace(open, "")', // 3
      '}', // 4
      'function other() {', // 5
      '  return 1', // 6
      '}', // 7
    )
    expect(findSymbolRange(code, 'create', 'src/a.js')).toEqual({ start: 1, end: 4 })
  })

  it('AC1 정규식 리터럴 안의 } 와 문자 클래스 [/}] 는 본문을 닫지 않는다', () => {
    const code = lines(
      'export function create(s) {', // 1
      '  if (/[/}]/.test(s)) {', // 2
      '    return /\\}$/i.exec(s)', // 3
      '  }', // 4
      '  return null', // 5
      '}', // 6
    )
    expect(findSymbolRange(code, 'create', 'src/a.mjs')).toEqual({ start: 1, end: 6 })
  })

  it('AC1 나눗셈 / 는 정규식으로 지우지 않는다', () => {
    const code = lines(
      'function create(a, b) {', // 1
      '  if (a / b > 1) { return (a + 1) / 2 }', // 2
      '  const c = arr[0] / b', // 3
      '  return c', // 4
      '}', // 5
    )
    expect(findSymbolRange(code, 'create', 'src/a.js')).toEqual({ start: 1, end: 5 })
  })

  it('AC1 문자열·템플릿 뒤 / 는 나눗셈이다', () => {
    const code = lines(
      'function create(x, y) {', // 1
      "  const h = 'ab' / 2; if (x) { return y / 3 }", // 2
      '  const t = `${x}` / 2; if (y) { return x / 3 }', // 3
      '  return h + t', // 4
      '}', // 5
    )
    expect(findSymbolRange(code, 'create', 'src/a.js')).toEqual({ start: 1, end: 5 })
  })

  it('AC1 키워드와 같은 이름의 속성(.in·.delete) 뒤 / 는 나눗셈이다 (Codex)', () => {
    const code = lines(
      'function create(o, n) {', // 1
      '  if (o.in / n > 1) { return o.delete / 2 }', // 2
      '  return o?.of / n', // 3
      '}', // 4
    )
    expect(findSymbolRange(code, 'create', 'src/a.js')).toEqual({ start: 1, end: 4 })
  })

  it('AC1 이름으로 쓴 문맥 키워드(of·await) 뒤 / 는 나눗셈이다 (Codex)', () => {
    const code = lines(
      'function create(of, await) {', // 1
      '  const ratio = of / 2; if (ratio) { return ratio / 3 }', // 2
      '  const half = await / 2; if (half) { return half / 3 }', // 3
      '  return 0', // 4
      '}', // 5
    )
    expect(findSymbolRange(code, 'create', 'src/a.js')).toEqual({ start: 1, end: 5 })
  })

  it('AC1 줄 안에 닫는 / 가 없으면 정규식으로 지우지 않는다', () => {
    const code = lines(
      'function create() {', // 1
      '  let r = ( / {', // 2
      '  })', // 3
      '}', // 4
    )
    expect(findSymbolRange(code, 'create', 'src/a.js')).toEqual({ start: 1, end: 4 })
  })

  it('AC1 .vue <script> 안의 정규식 리터럴도 지운다', () => {
    const code = lines(
      '<template><p>x</p></template>', // 1
      '<script setup>', // 2
      'function create(s) {', // 3
      '  return s.split(/\\{/)', // 4
      '}', // 5
      '</script>', // 6
    )
    expect(findSymbolRange(code, 'Form.create', 'src/Form.vue')).toEqual({ start: 3, end: 5 })
  })

  it('AC1 TS 메서드의 객체 리터럴 반환 타입을 건너뛴다 (오버로드 시그니처는 선언이 아니다)', () => {
    const code = lines(
      'export class S {', // 1
      '  create(a: number): { x: number };', // 2
      '  create(a: string): { x: number; y: Array<{ z: string }> } {', // 3
      '    return { x: 1, y: [] }', // 4
      '  }', // 5
      '}', // 6
    )
    expect(findSymbolRange(code, 'S.create', 'src/s.ts')).toEqual({ start: 3, end: 5 })
  })

  it('AC1 TS 함수·화살표의 객체 반환 타입을 건너뛴다', () => {
    const fn = lines(
      'function create(a: string): { x: number } | null {', // 1
      '  if (!a) {', // 2
      '    return null', // 3
      '  }', // 4
      '  return { x: 1 }', // 5
      '}', // 6
    )
    expect(findSymbolRange(fn, 'create', 'src/a.ts')).toEqual({ start: 1, end: 6 })

    const arrow = lines(
      'export const create = (a: string): { run: () => void } => {', // 1
      '  return { run() {} }', // 2
      '}', // 3
    )
    expect(findSymbolRange(arrow, 'create', 'src/a.ts')).toEqual({ start: 1, end: 3 })
  })

  it('AC1 TS 반환 타입이 문자열·템플릿 리터럴 타입이어도 본문 { 를 찾는다 (Codex)', () => {
    const code = lines(
      'class S {', // 1
      "  mode(): 'light' | 'dark' {", // 2
      "    return 'light'", // 3
      '  }', // 4
      '  key(): `todo-${string}` {', // 5
      "    return 'todo-1'", // 6
      '  }', // 7
      '}', // 8
    )
    expect(findSymbolRange(code, 'S.mode', 'src/s.ts')).toEqual({ start: 2, end: 4 })
    expect(findSymbolRange(code, 'S.key', 'src/s.ts')).toEqual({ start: 5, end: 7 })
  })

  it('AC1 TS 반환 타입이 여러 줄이어도 본문 { 를 찾는다', () => {
    const code = lines(
      'export function useTodo(): {', // 1
      '  items: Ref<Todo[]>', // 2
      '  loading: Ref<boolean>', // 3
      '  error: Ref<string | null>', // 4
      '  reload: () => Promise<void>', // 5
      '} {', // 6
      '  const items = ref([])', // 7
      '  return { items }', // 8
      '}', // 9
    )
    expect(findSymbolRange(code, 'useTodo', 'src/useTodo.ts')).toEqual({ start: 1, end: 9 })
  })

  it('AC1 반환 타입이 붙은 화살표의 식 본문은 한 줄, 블록 본문은 블록 끝까지', () => {
    const expr = 'export const create = (a: string): number => a.length'
    expect(findSymbolRange(expr, 'create', 'src/a.ts')).toEqual({ start: 1, end: 1 })

    const block = lines(
      'const create = async (a: string): Promise<void> => {', // 1
      '  await save(a)', // 2
      '}', // 3
    )
    expect(findSymbolRange(block, 'create', 'src/a.ts')).toEqual({ start: 1, end: 3 })
  })

  it('AC1 TS 메서드 반환 타입이 함수 타입이어도 본문 { 를 찾는다', () => {
    const code = lines(
      'class S {', // 1
      '  create(): () => { ok: boolean } {', // 2
      '    return () => ({ ok: true })', // 3
      '  }', // 4
      '}', // 5
    )
    expect(findSymbolRange(code, 'S.create', 'src/s.ts')).toEqual({ start: 2, end: 4 })
  })
})

// WP-5 AC1: BE SymbolLocator와 같은 입력에 같은 범위를 내는지 공용 fixture로 본다 (BE SymbolLocatorTest가 같은 파일을 읽는다)
describe('findSymbolRange 공용 fixture (WP-5 AC1)', () => {
  const dir = resolve('../backend/src/test/resources/symbols') // vitest root = frontend
  const { cases } = JSON.parse(readFileSync(resolve(dir, 'cases.json'), 'utf8'))

  it.each(cases)('WP5_AC1 $file $symbol', ({ file, symbol, expected }) => {
    const content = readFileSync(resolve(dir, file), 'utf8')
    expect(findSymbolRange(content, symbol, `src/${file}`)).toEqual(expected)
  })
})

describe('findSymbolRange JSX 깊이 (이슈 432 리뷰)', () => {
  it('JSX가 아주 깊게 중첩돼도 스택이 넘치지 않고 뒤 선언을 찾는다', () => {
    const deep =
      'const x = ' +
      '<a>'.repeat(5000) +
      '</a>'.repeat(5000) +
      '\nexport function after() {\n  return 1\n}\n'
    expect(findSymbolRange(deep, 'after', 'src/Deep.tsx')).toEqual({ start: 2, end: 4 })
  })
})
