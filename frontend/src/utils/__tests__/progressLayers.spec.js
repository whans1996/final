import { describe, expect, it } from 'vitest'
import { PROGRESS_LAYERS, baseName, guessLayer } from '../progressLayers'

describe('progressLayers (AU-1 AC57)', () => {
  it.each([
    ['src/main/java/com/x/user/UserController.java', '컨트롤러'],
    ['backend/routes/users.js', '컨트롤러'],
    ['src/main/java/com/x/user/UserService.java', '서비스'],
    ['app/services/billing.py', '서비스'],
    ['src/main/resources/mapper/UserMapper.xml', '저장소·DB'],
    ['src/main/java/com/x/user/domain/User.java', '저장소·DB'],
    ['db/V1__init.sql', '저장소·DB'],
    ['frontend/src/views/HomeView.vue', '화면·설정'],
    ['src/main/resources/application.yml', '화면·설정'],
    ['frontend/src/api/users.js', '화면·설정'],
  ])('AU1 AC57 %s → %s', (path, layer) => {
    expect(PROGRESS_LAYERS[guessLayer(path)]).toBe(layer)
  })

  it('AU1 AC57 파일 이름은 경로의 마지막 조각이다', () => {
    expect(baseName('a/b/UserService.java')).toBe('UserService.java')
    expect(baseName('README.md')).toBe('README.md')
  })
})
