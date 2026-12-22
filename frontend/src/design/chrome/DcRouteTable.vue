<script setup>
// 흐름마다 실제로 지나는 파일 (시안 rt 표). 색: 설명함 먹, 지금 주황, 아직 회색
import { RouterLink } from 'vue-router'
import { LAYER_HEADS } from './useFlowRoutes'

defineProps({
  rows: { type: Array, required: true }, // [{ id, title, sub, files, color, state, to }]
  plain: { type: Boolean, default: false }, // 상태 글 없이
})
</script>

<template>
  <div class="rt" :class="{ nb: plain }">
    <p class="rth s mu" aria-hidden="true">
      <span></span>
      <span class="rtp">
        <span v-for="h in LAYER_HEADS" :key="h">{{ h }}</span>
      </span>
      <span v-if="!plain"></span>
    </p>
    <ul>
      <li v-for="f in rows" :key="f.id">
        <component :is="f.to ? RouterLink : 'div'" :to="f.to" class="rtr">
          <span class="rtn">
            <strong>{{ f.title }}</strong>
            <span class="s mu">{{ f.sub }}</span>
          </span>
          <span class="rtp">
            <i aria-hidden="true" class="rtl" :style="`background:${f.color}`"></i>
            <span v-for="(name, i) in f.files" :key="i" class="rts">
              <i aria-hidden="true" :style="`border-color:${f.color}`"></i>
              <span class="mono">{{ name }}</span>
            </span>
          </span>
          <span v-if="!plain" class="rtb s" style="font-weight: 800">{{ f.state }}</span>
        </component>
      </li>
    </ul>
  </div>
</template>
