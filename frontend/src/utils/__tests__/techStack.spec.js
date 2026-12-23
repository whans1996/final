import { describe, expect, it } from 'vitest'
import { uniqueTech } from '../techStack'

describe('uniqueTech (UX-17 AC25)', () => {
  it('AC25 같은 기술을 다르게 적은 이름은 더 자세한 쪽 하나만 남긴다', () => {
    expect(
      uniqueTech(['Spring Boot', 'Vue', 'H2', 'JWT', 'JWT (jjwt)', 'H2 Database', 'Vue 3']),
    ).toEqual(['Spring Boot', 'Vue 3', 'H2 Database', 'JWT (jjwt)'])
  })
  it('AC25 이름이 비슷해도 다른 기술은 합치지 않는다', () => {
    const names = ['Vue', 'Vue Router', 'JPA', 'Spring Data JPA', 'Java', 'JavaScript']
    expect(uniqueTech(names)).toEqual(names)
    expect(uniqueTech(null)).toEqual([])
  })
})
