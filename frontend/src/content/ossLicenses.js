// 사용한 소프트웨어·글꼴과 라이선스 (WP-3 AC11, R27). /licenses "사용한 소프트웨어·글꼴" 절이 보인다.
// frontend/package.json dependencies의 모든 패키지가 여기 있어야 한다 (LicensesView.spec.js가 대조한다).
// 의존성을 더하면 이 목록에도 더하고 지우면 뺀다. 글꼴은 저장소 루트 NOTICE에도 적는다.

/** @type {{ name: string, license: string, url: string, group: 'frontend' | 'font' | 'backend' }[]} */
export const OSS_LICENSES = [
  // ── 프런트엔드 (frontend/package.json dependencies) ──
  { name: 'vue', license: 'MIT', url: 'https://vuejs.org/', group: 'frontend' },
  { name: 'vue-router', license: 'MIT', url: 'https://router.vuejs.org/', group: 'frontend' },
  { name: 'pinia', license: 'MIT', url: 'https://pinia.vuejs.org/', group: 'frontend' },
  { name: 'axios', license: 'MIT', url: 'https://axios-http.com/', group: 'frontend' },
  { name: 'tailwindcss', license: 'MIT', url: 'https://tailwindcss.com/', group: 'frontend' },
  {
    name: '@tailwindcss/vite',
    license: 'MIT',
    url: 'https://tailwindcss.com/',
    group: 'frontend',
  },
  { name: 'reka-ui', license: 'MIT', url: 'https://github.com/unovue/reka-ui', group: 'frontend' },
  { name: 'lucide-vue-next', license: 'ISC', url: 'https://lucide.dev/', group: 'frontend' },
  { name: 'shiki', license: 'MIT', url: 'https://github.com/shikijs/shiki', group: 'frontend' },
  { name: '@vue-flow/core', license: 'MIT', url: 'https://vueflow.dev/', group: 'frontend' },
  {
    name: '@vue-flow/background',
    license: 'MIT',
    url: 'https://github.com/bcakmakoglu/vue-flow',
    group: 'frontend',
  },
  {
    name: '@vue-flow/minimap',
    license: 'MIT',
    url: 'https://github.com/bcakmakoglu/vue-flow',
    group: 'frontend',
  },
  // ── 글꼴 (npm으로 받아 빌드 결과물에 들어간다) ──
  {
    name: '@fontsource/noto-sans-kr',
    license:
      "SIL Open Font License 1.1 (Noto Sans KR, Copyright 2014-2021 Adobe (http://www.adobe.com/), with Reserved Font Name 'Source')",
    url: 'https://github.com/notofonts/noto-cjk',
    group: 'font',
  },
  {
    name: '@fontsource/space-grotesk',
    license:
      'SIL Open Font License 1.1 (Space Grotesk, Copyright 2020 The Space Grotesk Project Authors)',
    url: 'https://github.com/floriankarsten/space-grotesk',
    group: 'font',
  },
  {
    name: '@fontsource/jetbrains-mono',
    license:
      'SIL Open Font License 1.1 (JetBrains Mono, Copyright 2020 The JetBrains Mono Project Authors)',
    url: 'https://github.com/JetBrains/JetBrainsMono',
    group: 'font',
  },
  // ── 백엔드 주요 의존성 (backend/build.gradle) ──
  {
    name: 'Spring Boot (Web MVC·Security·Validation·Actuator)',
    license: 'Apache License 2.0',
    url: 'https://spring.io/projects/spring-boot',
    group: 'backend',
  },
  {
    name: 'MyBatis Spring Boot Starter',
    license: 'Apache License 2.0',
    url: 'https://github.com/mybatis/spring-boot-starter',
    group: 'backend',
  },
  {
    name: 'JJWT (io.jsonwebtoken)',
    license: 'Apache License 2.0',
    url: 'https://github.com/jwtk/jjwt',
    group: 'backend',
  },
  {
    name: 'MySQL Connector/J',
    license: 'GPL 2.0 with Universal FOSS Exception',
    url: 'https://github.com/mysql/mysql-connector-j',
    group: 'backend',
  },
  {
    name: 'springdoc-openapi',
    license: 'Apache License 2.0',
    url: 'https://springdoc.org/',
    group: 'backend',
  },
  {
    name: 'Flyway',
    license: 'Apache License 2.0',
    url: 'https://github.com/flyway/flyway',
    group: 'backend',
  },
  {
    // WP-11 K3 바뀐 부분 줄 차이
    name: 'java-diff-utils',
    license: 'Apache License 2.0',
    url: 'https://github.com/java-diff-utils/java-diff-utils',
    group: 'backend',
  },
]

export const OSS_GROUP_LABELS = { frontend: '프런트엔드', font: '글꼴', backend: '백엔드' }
