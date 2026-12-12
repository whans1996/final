import { describe, expect, it } from 'vitest'
import { isRepositoryUrl } from '@/utils/repositoryUrl'

// WP-4 AC13. 예시는 BE RepositoryUrlTest와 같다

describe('isRepositoryUrl', () => {
  it.each([
    'https://github.com/octo/todo-app',
    'https://github.com/octo/todo-app.git/',
    '  HTTP://WWW.GitHub.com/Octo-Cat/My.Repo_1/  ',
    'https://github.com/octo/todo-app/',
    'https://gitlab.com/group/sub/my-app',
    'https://GITLAB.com/group/my-app.git',
    'https://gitlab.com' + '/a'.repeat(20),
    'https://github.com/octo/' + 'r'.repeat(100),
  ])('AC13 허용: %s', (url) => {
    expect(isRepositoryUrl(url)).toBe(true)
  })

  it.each([
    null,
    '   ',
    'https://github.com/octo/' + 'r'.repeat(477),
    'ftp://github.com/octo/todo-app',
    'github.com/octo/todo-app',
    'git@github.com:octo/todo-app.git',
    'https://lab.ssafy.com/octo/todo-app',
    'https://octo.github.io/todo-app',
    'https://api.github.com/octo/todo-app',
    'https://github.com.evil.example/octo/todo-app',
    'https://user@github.com/octo/todo-app',
    'https://github.com@evil.example/octo/todo-app',
    'https://github.com:443/octo/todo-app',
    'https:///octo/todo-app',
    'https://github.com/octo/todo-app/tree/dev',
    'https://github.com/octo/todo-app/blob/main/a.java',
    'https://gitlab.com/group/my-app/-/tree/dev',
    'https://github.com/octo/todo-app?tab=readme',
    'https://github.com/octo/todo-app#readme',
    'https://github.com',
    'https://github.com/',
    'https://github.com/octo',
    'https://gitlab.com/my-app',
    'https://github.com/octo//todo-app',
    'https://github.com/octo/..',
    'https://github.com/octo/.',
    'https://github.com/octo_cat/todo-app',
    'https://github.com/' + 'o'.repeat(40) + '/r',
    'https://github.com/octo/' + 'r'.repeat(101),
    'https://github.com/octo/todo%2Fapp',
    'https://github.com/octo/todo app',
    'https://gitlab.com/group/../my-app',
    'https://gitlab.com/group/' + 'p'.repeat(256),
    'https://gitlab.com' + '/a'.repeat(21),
  ])('AC13 거부: %s', (url) => {
    expect(isRepositoryUrl(url)).toBe(false)
  })
})
