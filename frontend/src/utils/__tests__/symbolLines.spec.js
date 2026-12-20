import { describe, expect, it } from 'vitest'
import { codeSymbols, splitSymbols } from '@/utils/symbolLines'

const java = [
  'package todo;',
  '',
  'public class TodoController {',
  '  public List<Todo> list() {',
  '    return todoService.findAll();',
  '  }',
  '',
  '  public Todo create(TodoRequest req) {',
  '    return todoService.saveTodo(new Todo(req));',
  '  }',
  '}',
].join('\n')

const js = [
  "import { ref } from 'vue'",
  'const items = ref([])',
  'async function load() {',
  '  items.value = await fetchTodos()',
  '}',
  'const remove = async (id) => {',
  '  await deleteTodo(id)',
  '  load()',
  '}',
  'export default {',
  '  setup() {',
  '    load()',
  '  },',
  '}',
].join('\n')

describe('symbolLines (UX-7 AC57)', () => {
  it('UX-7 AC57 Java: 선언 줄이 있으면 그 줄, 부르기만 하면 처음 부른 줄을 준다', () => {
    const s = codeSymbols(java)
    expect(s.get('list')).toBe(4)
    expect(s.get('create')).toBe(8)
    expect(s.get('findAll')).toBe(5)
    expect(s.get('saveTodo')).toBe(9)
    // 클래스 이름(생성자 호출)과 키워드는 빼고
    expect(s.has('Todo')).toBe(false)
    expect(s.has('return')).toBe(false)
  })

  it('UX-7 AC57 JS: 함수 선언·화살표 함수·메서드 축약을 선언 줄로 본다', () => {
    const s = codeSymbols(js)
    // 8·12줄에서 부르지만 3줄 선언이 먼저다
    expect(s.get('load')).toBe(3)
    expect(s.get('remove')).toBe(6)
    expect(s.get('setup')).toBe(11)
    expect(s.get('fetchTodos')).toBe(4)
    expect(s.get('ref')).toBe(2)
    expect(s.has('function')).toBe(false)
  })

  it('UX-7 AC57 빈 코드는 빈 맵', () => {
    expect(codeSymbols('').size).toBe(0)
    expect(codeSymbols(null).size).toBe(0)
  })

  it('UX-7 AC57 글을 코드 이름 조각으로 나누고 같은 이름은 처음 한 번만', () => {
    const s = codeSymbols(java)
    const parts = splitSymbols('findAll()로 목록을 읽고 saveTodo로 저장해요. findAll은 한 번만', s)
    expect(parts).toEqual([
      { text: 'findAll()', symbol: 'findAll', line: 5 },
      { text: '로 목록을 읽고 ' },
      { text: 'saveTodo', symbol: 'saveTodo', line: 9 },
      { text: '로 저장해요. findAll은 한 번만' },
    ])
    expect(parts.map((p) => p.text).join('')).toBe(
      'findAll()로 목록을 읽고 saveTodo로 저장해요. findAll은 한 번만',
    )
  })

  it('UX-7 AC57 점 뒤 이름(todoService.findAll)도 잡고, 코드에 없는 말은 그대로 둔다', () => {
    const s = codeSymbols(java)
    expect(splitSymbols('todoService.findAll 호출', s)).toEqual([
      { text: 'todoService.' },
      { text: 'findAll', symbol: 'findAll', line: 5 },
      { text: ' 호출' },
    ])
    expect(splitSymbols('그냥 글이에요', s)).toEqual([{ text: '그냥 글이에요' }])
    expect(splitSymbols('글', null)).toEqual([{ text: '글' }])
  })

  it('UX-7 AC57 seen을 넘기면 여러 조각에 걸쳐 처음 한 번만', () => {
    const s = codeSymbols(java)
    const seen = new Set()
    splitSymbols('findAll', s, seen)
    expect(splitSymbols('다시 findAll', s, seen)).toEqual([{ text: '다시 findAll' }])
  })
})
