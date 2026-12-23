// 면접 질문 근거의 층 (NU-3 AC28). 질문 응답의 근거는 경로·줄만 있어 층을 경로로 정한다.
// 규칙은 BE `FileSelector.layer(path, null)`(경로만 볼 때)의 이름 규칙을 줄여 옮긴 것이다 (어노테이션·라우트 판정은 원문이 없어 뺀다).
import { layerLabel, sortByLayer } from '@/utils/layers'

const TEST_DIRS = new Set(['test', 'tests', '__tests__', 'spec', 'specs'])
const DOMAIN_DIRS = new Set(['domain', 'dto', 'entity', 'entities', 'model', 'models', 'vo'])

const baseName = (path) => (path ?? '').split('/').pop()

/** 경로 → 층 키 (`utils/layers` LAYER_ORDER 값) */
export function layerOfPath(path) {
  const value = String(path ?? '')
  const slash = value.lastIndexOf('/')
  const name = value.slice(slash + 1)
  const lower = name.toLowerCase()
  const dirs = slash < 0 ? [] : value.slice(0, slash).split('/')

  if (lower.endsWith('.md')) return 'doc'
  if (
    dirs.some((d) => TEST_DIRS.has(d)) ||
    /\.(test|spec)\.[cm]?[jt]sx?$/.test(lower) ||
    /Tests?\.java$/.test(name)
  )
    return 'test'
  if (/^v\d+(_\d+)*__.+\.sql$/i.test(name)) return 'migration'
  if (name.endsWith('Controller.java')) return 'controller'
  if (name.endsWith('Service.java') || name.endsWith('ServiceImpl.java')) return 'service'
  if (
    /(Mapper\.(java|xml)|Dao\.java|Repository\.java)$/.test(name) ||
    (lower.endsWith('.xml') && dirs.includes('mapper'))
  )
    return 'mapper'
  if (lower.endsWith('.vue')) return 'vue'
  if (
    name.endsWith('Config.java') ||
    /^application(-[\w-]+)?\.(ya?ml|properties)$/.test(lower) ||
    lower.startsWith('build.gradle') ||
    lower === 'package.json' ||
    lower === 'pom.xml' ||
    /^(vite|vitest|webpack|tsconfig|eslint|next)\.config\.[\w.]+$/.test(lower)
  )
    return 'config'
  if (/\.[cm]?[jt]sx?$/.test(lower)) return 'js'
  if (lower.endsWith('.java') && dirs.some((d) => DOMAIN_DIRS.has(d))) return 'domain'
  return 'other'
}

/** 근거 칩의 짧은 이름 `TodoService.java:7`·`TodoController.java:12–30` */
export function shortEvidenceLabel({ path, startLine, endLine }) {
  const lines = startLine === endLine ? `${startLine}` : `${startLine}–${endLine}`
  return `${baseName(path)}:${lines}`
}

/**
 * 근거 목록 → LayerStack steps(층·경로)와 범례 한 줄.
 * 한 층이면 "근거 2곳 모두 서비스 층에 있어요", 여러 층이면 "근거 3곳: 컨트롤러 1 · 서비스 2".
 */
export function evidenceLayers(evidence = []) {
  const steps = sortByLayer(evidence.map((e) => ({ layer: layerOfPath(e.path), path: e.path })))
  const counts = new Map()
  for (const step of steps) counts.set(step.layer, (counts.get(step.layer) ?? 0) + 1)
  const total = steps.length
  let legend = ''
  if (counts.size === 1) {
    const label = layerLabel(steps[0].layer)
    legend =
      total === 1 ? `근거 1곳이 ${label} 층에 있어요` : `근거 ${total}곳 모두 ${label} 층에 있어요`
  } else if (counts.size > 1) {
    const parts = [...counts].map(([layer, n]) => `${layerLabel(layer)} ${n}`)
    legend = `근거 ${total}곳: ${parts.join(' · ')}`
  }
  return { steps, legend }
}
