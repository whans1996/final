<script setup>
// 시안(12-23) Terms: 이용 안내 전문 (글은 content/terms 그대로)
import { TERMS_SECTIONS, TERMS_VERSION } from '@/content/terms'
import DcShell from '../../chrome/DcShell.vue'
</script>

<template>
  <DcShell current="">
    <div class="pg">
      <h1>내 코드와 정보를 이렇게 다뤄요</h1>
      <section class="w g">
        <ul>
          <li
            v-for="section in TERMS_SECTIONS"
            :id="section.id"
            :key="section.id"
            class="li"
            style="flex-wrap: wrap; min-height: 92px; max-height: none; align-items: flex-start"
          >
            <strong style="flex: 0 1 220px; font-size: 21px">{{ section.title }}</strong>
            <div class="g" style="flex: 1 1 320px; font-size: 18px">
              <p v-for="p in section.paragraphs ?? []" :key="p">{{ p }}</p>
              <ul v-if="section.items?.length">
                <li v-for="item in section.items" :key="item">{{ item }}</li>
              </ul>
            </div>
          </li>
        </ul>
      </section>
      <p class="s mu">안내 버전 {{ TERMS_VERSION }}</p>
    </div>
  </DcShell>
</template>
