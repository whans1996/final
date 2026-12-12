<script setup>
// 이용 안내·개인정보 처리 방침 (WP-3 AC9, 7.8절 35 축소·P6). 공개 화면이고 한 화면에 모두 보인다.
// 본문은 src/content/terms.js. 버전은 서버(signup-options.termsVersion)를 보이고, 못 받으면 본문 파일의 버전을 보인다.
import { onMounted, ref } from 'vue'
import { fetchSignupOptions } from '@/api/auth'
import { TERMS_SECTIONS, TERMS_VERSION } from '@/content/terms'

const version = ref(TERMS_VERSION)

onMounted(async () => {
  try {
    const options = await fetchSignupOptions()
    if (options?.termsVersion) version.value = options.termsVersion
  } catch {
    // 본문 파일의 버전을 그대로 보인다
  }
})
</script>

<template>
  <article class="mx-auto flex max-w-[720px] flex-col gap-6 py-8">
    <header class="flex flex-col gap-2">
      <h1 class="m-0">이용 안내·개인정보 처리 방침</h1>
      <p class="m-0 text-sm text-text-muted" data-role="terms-version">안내 버전 {{ version }}</p>
    </header>

    <section
      v-for="section in TERMS_SECTIONS"
      :key="section.id"
      class="flex flex-col gap-2"
      :data-terms-section="section.id"
    >
      <h2 class="m-0 text-lg">{{ section.title }}</h2>
      <p v-for="(text, i) in section.paragraphs ?? []" :key="`p${i}`" class="m-0">{{ text }}</p>
      <ul v-if="section.items" class="m-0 flex flex-col gap-1 ps-5">
        <li v-for="(text, i) in section.items" :key="`i${i}`">{{ text }}</li>
      </ul>
    </section>
  </article>
</template>
