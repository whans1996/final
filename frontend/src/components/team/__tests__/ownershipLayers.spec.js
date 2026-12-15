import { describe, expect, it } from 'vitest'
import { folderLayer, folderTileLabel, ownershipLayers } from '../ownershipLayers'

describe('담당 지도 층 나누기 (NU-1g AC-T4)', () => {
  it('NU1g AC-T4 폴더 경로를 층 라벨에 놓는다 (뒤쪽 조각이 우선)', () => {
    expect(folderLayer('frontend/src/views')).toBe('화면 (Vue)')
    expect(folderLayer('frontend/src/components')).toBe('화면 (Vue)')
    expect(folderLayer('src/main/java/app/controller')).toBe('컨트롤러·보안')
    expect(folderLayer('security')).toBe('컨트롤러·보안')
    expect(folderLayer('service')).toBe('서비스')
    expect(folderLayer('resources/mapper')).toBe('저장소·DB')
    expect(folderLayer('backend/team')).toBe('기타')
  })

  it('NU1g AC-T4 타일 글은 마지막 폴더 이름과 담당자, 폴더가 있는 층만 순서대로 만든다', () => {
    const folders = [
      { path: 'service', owners: [{ userId: 1, nickname: 'sprout' }] },
      { path: 'frontend/src/views', owners: [] },
    ]
    expect(folderTileLabel(folders[0])).toBe('service/ · sprout')
    expect(folderTileLabel(folders[1])).toBe('views/ · 담당 없음')
    expect(ownershipLayers(folders)).toEqual([
      { name: '화면 (Vue)', files: ['views/ · 담당 없음'] },
      { name: '서비스', files: ['service/ · sprout'] },
    ])
  })
})
