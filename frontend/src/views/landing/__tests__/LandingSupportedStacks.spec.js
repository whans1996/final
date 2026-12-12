import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import LandingSupportedStacks from '../LandingSupportedStacks.vue'
import {
  MAX_ZIP_MB,
  PRIVATE_REPO_NOTE,
  REPO_HOSTS,
  STRUCTURE_STACKS,
  SUMMARY_ONLY,
  UNREAD_NOTE,
} from '@/utils/supportedStacks'

const mountStacks = () => mount(LandingSupportedStacks)

describe('LandingSupportedStacks (WP-12b AC7)', () => {
  it('AC7 "분석할 수 있는 코드" 절이 h2 제목과 RowList 행으로 그려진다', () => {
    const w = mountStacks()

    const section = w.get('section')
    const title = section.get('h2')
    expect(title.text()).toBe('분석할 수 있는 코드')
    expect(section.attributes('aria-labelledby')).toBe(title.attributes('id'))
    expect(section.findAll('li [data-row]').length).toBeGreaterThanOrEqual(
      STRUCTURE_STACKS.length + 3,
    )
  })

  it('AC7 구조·흐름까지 보는 스택이 상수 그대로 한 행씩, 확장자는 고정폭으로 나온다', () => {
    const w = mountStacks()

    const rows = w.findAll('[data-stack]')
    expect(rows.map((r) => r.attributes('data-stack'))).toEqual(STRUCTURE_STACKS.map((s) => s.name))
    rows.forEach((row, i) => {
      expect(row.text()).toContain(STRUCTURE_STACKS[i].name)
      const mono = row.findAll('.font-mono').map((m) => m.text())
      expect(mono.join(' ')).toBe(STRUCTURE_STACKS[i].files.join(' '))
      expect(row.text()).toContain('구조·흐름')
    })
  })

  it('AC7 요약만 하는 파일과 읽지 않는 언어 안내가 있다', () => {
    const w = mountStacks()

    const summary = w.get('[data-role="summary-only"]')
    expect(summary.text()).toContain('요약')
    expect(
      summary
        .findAll('.font-mono')
        .map((m) => m.text())
        .join(' '),
    ).toBe(SUMMARY_ONLY.join(' '))
    expect(summary.text()).toContain(UNREAD_NOTE)
  })

  it('AC7 받는 방법(공개 GitHub·GitLab 주소 또는 ZIP 10MB)과 비공개 저장소 불가가 있다', () => {
    const w = mountStacks()

    const how = w.get('[data-role="sources"]')
    for (const host of REPO_HOSTS) expect(how.text()).toContain(host)
    expect(how.text()).toContain(`ZIP ${MAX_ZIP_MB}MB`)
    expect(w.get('[data-role="private"]').text()).toContain(PRIVATE_REPO_NOTE)
  })

  it('AC7 상수는 분석기(ZipArchiveReader·RepositoryUrl·업로드 한도)와 같다', () => {
    expect(STRUCTURE_STACKS.flatMap((s) => s.files).sort()).toEqual(
      ['.java', '.xml', '.vue', '.js', '.mjs', '.ts', '.tsx', '.jsx'].sort(),
    )
    expect(SUMMARY_ONLY).toEqual(
      expect.arrayContaining([
        '.yml',
        '.properties',
        '.sql',
        '.md',
        'build.gradle',
        'package.json',
      ]),
    )
    expect(REPO_HOSTS).toEqual(['github.com', 'gitlab.com'])
    expect(MAX_ZIP_MB).toBe(10)
  })
})
