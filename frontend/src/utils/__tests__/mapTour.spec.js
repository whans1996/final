import { describe, expect, it } from 'vitest'
import { defaultTour, flowTour, layerList } from '@/utils/mapTour'
import { EDGE_CONCEPT, edgeLabelFromLine, whySentence } from '@/utils/mapEdges'

const structure = {
  nodes: [
    { fileId: 1, name: 'StudyList.vue', layer: 'vue' },
    { fileId: 2, name: 'study.js', layer: 'js' },
    { fileId: 3, name: 'StudyController.java', layer: 'controller' },
    { fileId: 4, name: 'StudyService.java', layer: 'service' },
    { fileId: 5, name: 'StudyMapper.xml', layer: 'mapper' },
    { fileId: 6, name: 'Lonely.java', layer: 'config' },
  ],
  edges: [
    { from: 1, to: 2, type: 'IMPORT', line: 3 },
    { from: 2, to: 3, type: 'HTTP', line: 8 },
    { from: 3, to: 4, type: 'IMPORT', line: 2 },
    { from: 4, to: 5, type: 'MYBATIS', line: 20 },
  ],
}

describe('mapTour (UX-7 AC39·AC40·AC42)', () => {
  it('AC39 기본 투어는 화면 → 화면 도우미 → API 입구 → 업무 처리 → 데이터 접근 순서로 노드와 선 하나씩 밝힌다', () => {
    const tour = defaultTour(structure)
    expect(tour.map((s) => s.fileId)).toEqual([1, 2, 3, 4, 5])
    expect(tour[0].edgeKey).toBeNull()
    expect(tour[2].edgeKey).toBe('2-3')
    expect(tour[2].title).toBe('API 입구 · StudyController.java')
    expect(tour[2].text).toContain('HTTP 호출')
  })

  it('AC39 선이 없으면 첫 파일 한 단계만', () => {
    expect(defaultTour({ nodes: [structure.nodes[5]], edges: [] })).toHaveLength(1)
    expect(defaultTour({ nodes: [], edges: [] })).toEqual([])
  })

  it('AC40 흐름 투어는 단계 순서이고 파일이 바뀔 때만 선을 밝힌다', () => {
    const tour = flowTour(
      {
        steps: [
          { no: 1, fileId: 3, title: '요청 받기' },
          { no: 2, fileId: 3, title: '검증' },
          { no: 3, fileId: 4, title: '저장' },
          { no: 4, fileId: null },
        ],
      },
      structure,
    )
    expect(tour.map((s) => [s.fileId, s.edgeKey])).toEqual([
      [3, null],
      [3, null],
      [4, '3-4'],
    ])
    expect(tour[2].title).toBe('3단계 · StudyService.java')
  })

  it('AC42 목록 보기는 층별로 묶고 연결을 글로 적는다 (이름표가 있으면 이름표)', () => {
    const list = layerList(structure, { '2-3': 'GET /api/studies' })
    expect(list.map((g) => g.label)).toEqual([
      '화면',
      '화면 도우미',
      'API 입구',
      '업무 처리',
      '데이터 접근',
      '설정·보안',
    ])
    expect(list[1].files[0].links[0].text).toBe(
      'study.js → StudyController.java (GET /api/studies)',
    )
    expect(list[0].files[0].links[0].text).toBe('StudyList.vue → study.js (불러 씀)')
  })
})

describe('mapEdges (UX-7 AC35·AC36)', () => {
  it('AC35 근거 줄에서 HTTP 메서드·경로, import 이름, 호출 이름을 뽑는다', () => {
    expect(edgeLabelFromLine("  return http.get('/api/studies')", 'HTTP', 8)).toBe(
      'GET /api/studies',
    )
    expect(edgeLabelFromLine("import { fetchStudies } from '@/api/study'", 'IMPORT')).toBe(
      'fetchStudies 가져옴',
    )
    expect(edgeLabelFromLine('import com.app.StudyService;', 'IMPORT')).toBe('StudyService 가져옴')
    expect(edgeLabelFromLine('    if (ok) studyService.create(dto);', 'IMPORT')).toBe(
      'create() 호출',
    )
    expect(edgeLabelFromLine('<select id="findAll" resultType="x">', 'MYBATIS')).toBe(
      'findAll (SELECT)',
    )
    expect(edgeLabelFromLine(null, 'IMPORT', 4)).toBe('L4')
  })

  it('AC36 종류마다 쉬운 문장과 관련 개념이 다르다', () => {
    expect(whySentence({ type: 'HTTP', line: 8 }, 'study.js', 'StudyController.java')).toContain(
      'study.js의 8번째 줄에서 HTTP 요청',
    )
    expect(whySentence({ type: 'MYBATIS' }, 'A', 'B.xml')).toContain('SQL')
    expect(whySentence({ type: 'IMPORT', line: 1 }, 'A', 'B')).toContain('import')
    expect(EDGE_CONCEPT.HTTP.keyword).toBe('REST')
  })

  it('지도에 그린 파일만 따라가고, 그 사이에 선이 없으면 선을 밝히지 않는다 (PR #561 Codex)', () => {
    const structure = {
      nodes: [
        { fileId: 1, name: 'A.vue', layer: 'vue' },
        { fileId: 2, name: 'b.js', layer: 'js' },
        { fileId: 3, name: 'C.java', layer: 'controller' },
      ],
      edges: [
        { from: 1, to: 2, type: 'IMPORT' },
        { from: 2, to: 3, type: 'HTTP' },
      ],
    }
    const flow = {
      steps: [
        { no: 1, fileId: 1 },
        { no: 2, fileId: 2 },
        { no: 3, fileId: 3 },
      ],
    }
    const steps = flowTour(flow, structure, new Set([1, 3]))
    expect(steps.map((s) => s.fileId)).toEqual([1, 3])
    expect(steps[1].edgeKey).toBeNull()
    expect(defaultTour(structure, new Set([2, 3])).map((s) => s.fileId)).toEqual([2, 3])
  })
})
