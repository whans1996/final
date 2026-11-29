import { fileURLToPath } from 'node:url'
import { mergeConfig, defineConfig, configDefaults } from 'vitest/config'
import viteConfig from './vite.config.js'

export default mergeConfig(
  viteConfig,
  defineConfig({
    test: {
      environment: 'jsdom',
      exclude: [...configDefaults.exclude, 'e2e/**'],
      root: fileURLToPath(new URL('./', import.meta.url)),
      deps: {
        optimizer: {
          client: {
            // reka-ui 배럴(dist/index.js)은 파일 588개를 하나씩 import해서, 느린 디스크(OneDrive Windows)에서
            // 개념 탭 컴포넌트의 첫 import가 9.6s 걸려 테스트가 타임아웃됐다 (#267). 테스트에서만 한 파일로 묶는다 (dev·build는 그대로).
            // vitest는 `vue`를 항상 번들에서 빼므로 묶인 파일도 바깥의 같은 vue를 쓴다.
            // @vue/test-utils는 넣지 않는다 (@vue/server-renderer가 끌고 온 Vue 런타임 복사본이 번들 안에 생긴다).
            enabled: true,
            include: ['reka-ui'],
          },
        },
      },
    },
  }),
)
