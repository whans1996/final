// 게시글 본문의 ``` 울타리 코드 블록 (WP-13b J1 AC13·AC14). 순수 함수만 둔다.
// 울타리만 코드로 본다: 줄 맨 앞의 ```(뒤에 언어 이름 하나까지)로 열고 ``` 만 있는 줄로 닫는다. 닫히지 않으면 글 끝까지 코드다.
// 나머지는 평문 그대로다 (Markdown 해석 없음, 서버 저장 형식도 그대로).
import { shikiLang } from '@/utils/shikiLang'

const OPEN = /^```\s*([\w#+.-]*)\s*$/
const CLOSE = /^```\s*$/
const FENCE = '```'

/**
 * @param {string} text 글 본문
 * @returns {Array<{ type: 'text', text: string } | { type: 'code', lang: string|null, code: string }>}
 */
export function splitPostBlocks(text) {
  const blocks = []
  let textLines = []
  let code = null // { lang, lines }

  const flushText = () => {
    if (textLines.length > 0) blocks.push({ type: 'text', text: textLines.join('\n') })
    textLines = []
  }

  for (const line of (text ?? '').split('\n')) {
    if (code) {
      if (CLOSE.test(line)) {
        blocks.push({ type: 'code', lang: code.lang, code: code.lines.join('\n') })
        code = null
      } else {
        code.lines.push(line)
      }
      continue
    }
    const open = OPEN.exec(line)
    if (open) {
      flushText()
      code = { lang: open[1] || null, lines: [] }
    } else {
      textLines.push(line)
    }
  }
  if (code) blocks.push({ type: 'code', lang: code.lang, code: code.lines.join('\n') })
  else flushText()
  return blocks.filter((b) => b.type === 'code' || b.text !== '')
}

// 확장자와 다른 흔한 울타리 이름 (나머지는 확장자 표 utils/shikiLang.js를 그대로 쓴다)
const NAMES = { javascript: 'javascript', typescript: 'typescript', yaml: 'yaml' }

/** 울타리 언어 이름 → Shiki 언어. 모르면 null (색 없이 그린다). */
export function fenceLang(label) {
  if (typeof label !== 'string' || !label) return null
  const name = label.toLowerCase()
  return NAMES[name] ?? shikiLang(`code.${name}`)
}

/**
 * 커서 자리(선택이 있으면 그 글을 감싸)에 울타리를 넣는다. 울타리가 줄 맨 앞에 오도록 앞뒤 줄바꿈을 맞춘다.
 * @returns {{ value: string, caret: number }} caret은 감싼 글 끝(없으면 안쪽 빈 줄)
 */
export function insertCodeFence(value, start, end) {
  const before = value.slice(0, start)
  const selected = value.slice(start, end)
  const after = value.slice(end)
  const head = `${before && !before.endsWith('\n') ? '\n' : ''}${FENCE}\n`
  const tail = `\n${FENCE}${after && !after.startsWith('\n') ? '\n' : ''}`
  return {
    value: before + head + selected + tail + after,
    caret: before.length + head.length + selected.length,
  }
}
