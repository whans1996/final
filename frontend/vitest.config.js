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
            // reka-ui 배럴은 파일 600여 개를 하나씩 읽어 느린 디스크(OneDrive)에서 첫 import가 9초를 넘었다 (#267).
            // 테스트에서만 미리 한 파일로 묶는다 (dev·build는 그대로). 라우터·스토어·마운트 도구도 같이 묶어
            // 묶인 파일들이 모두 바깥의 같은 `vue` 하나를 import하게 한다 (reka-ui만 묶었을 때 메뉴 테스트가 깨졌다는 보고, #267).
            enabled: true,
            include: ['reka-ui', 'vue-router', 'pinia', '@vue/test-utils'],
          },
        },
      },
    },
  }),
)
