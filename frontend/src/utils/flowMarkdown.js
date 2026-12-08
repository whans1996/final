// WP-5 AC28 실행 흐름 "글로 복사": 흐름 하나를 Markdown 글로 바꾼다 (서버를 부르지 않는다).
// `## POST /api/todos (정상)` / 요약 / `1. 요청 받기 — TodoController.java:L20-L35 ■` + 다음 줄 설명.
// ■는 근거 등급 CODE, □는 AI(AC2). 줄 범위가 없으면 파일 이름만, 파일이 없으면 생략한다.
// 웹 바깥 층 단계(W-1)는 코드에서 찾은 근거로 만든 고정 글이라 "(웹)"과 ■를 붙여 내 코드 단계 앞뒤에 넣는다.
import { scenarioLabel, scenarioOf } from '@/utils/flowScenario'
import { webStepText } from '@/utils/webLayerTemplates'

const GRADE_MARKS = { CODE: '■', AI: '□' }

function fileName(path) {
  return path ? path.split('/').pop() : ''
}

function lineRange(startLine, endLine) {
  if (startLine == null) return ''
  return endLine == null || endLine === startLine ? `:L${startLine}` : `:L${startLine}-L${endLine}`
}

function headLine(prefix, title, where, mark) {
  let line = `${prefix} ${title}`
  if (where) line += ` — ${where}`
  if (mark) line += ` ${mark}`
  return line
}

function codeStep(step) {
  const name = fileName(step.path)
  const where = name ? `${name}${lineRange(step.startLine, step.endLine)}` : ''
  const lines = [headLine(`${step.no}.`, step.title, where, GRADE_MARKS[step.grade])]
  if (step.description) lines.push(`   ${step.description}`)
  return lines
}

function webStep(step, level) {
  const text = webStepText(step.key, level)
  if (!text) return []
  const evidence = step.evidence?.[0]
  const where = evidence?.path
    ? `${fileName(evidence.path)}${evidence.line != null ? `:L${evidence.line}` : ''}`
    : ''
  return [headLine('- (웹)', text.title, where, GRADE_MARKS.CODE), `  ${text.description}`]
}

/**
 * @param {object} flow `GET /api/analyses/{id}/flows` 항목 (화면에 보이는 수준 글로 바꾼 것도 된다)
 * @param {string} [level] 웹 바깥 층 고정 글의 수준 (모르면 주니어)
 * @returns {string} 끝에 줄바꿈이 붙은 Markdown
 */
export function flowMarkdown(flow, level = 'JUNIOR') {
  const scenario = scenarioOf(flow)
  const lines = [`## ${flow.method} ${flow.path} (${scenarioLabel(scenario)})`, '']
  if (flow.summary) lines.push(flow.summary, '')
  const steps = flow.steps ?? []
  if (scenario === 'FAILURE' && steps.length === 0) {
    lines.push('코드에서 실패 경로를 찾지 못했어요', '')
    return lines.join('\n')
  }
  for (const web of flow.webLayer?.before ?? []) lines.push(...webStep(web, level))
  for (const step of steps) lines.push(...codeStep(step))
  for (const web of flow.webLayer?.after ?? []) lines.push(...webStep(web, level))
  lines.push('')
  return lines.join('\n')
}
