<script setup>
// 시안(12-23) News: 개발 뉴스
import { computed, onMounted, ref } from 'vue'
import { fetchNews } from '@/api/news'
import { errorMessage } from '@/api/http'
import { formatRelativeTime } from '@/utils/relativeTime'
import DcShell from '../../chrome/DcShell.vue'
import DcSeg from '../../chrome/DcSeg.vue'

const view = ref('all')
const items = ref([])
const loading = ref(true)
const failed = ref('')
const shown = computed(() =>
  view.value === 'mine' ? items.value.filter((n) => n.related) : items.value,
)

async function load() {
  loading.value = true
  failed.value = ''
  try {
    items.value = await fetchNews({ limit: 30 })
  } catch (e) {
    failed.value = errorMessage(e)
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>

<template>
  <DcShell current="explore" tab="개발 뉴스">
    <div class="pg">
      <div class="r">
        <h1 class="g">개발 뉴스</h1>
        <DcSeg
          v-model="view"
          label="보기 바꾸기"
          :options="[
            ['all', '전체'],
            ['mine', '내 프로젝트 개념'],
          ]"
        />
      </div>
      <p>제목과 짧은 발췌만 보여 주고, 읽을 때는 원문으로 가요.</p>
      <section class="w g">
        <p v-if="loading" role="status">불러오는 중</p>
        <p v-else-if="failed" class="er" role="alert">
          {{ failed }} <button type="button" class="lk" @click="load">다시 시도</button>
        </p>
        <template v-else>
          <ul>
            <li
              v-for="n in shown"
              :key="n.id"
              class="li"
              style="flex-wrap: wrap; min-height: 112px"
            >
              <span class="g" style="flex: 1 1 340px"
                ><span class="s mu"
                  >{{ n.source
                  }}<template v-if="n.publishedAt">
                    · {{ formatRelativeTime(n.publishedAt) }}</template
                  ></span
                ><br /><strong style="font-size: 21px; letter-spacing: -0.03em">{{
                  n.title
                }}</strong
                ><br /><span class="s">{{ n.excerpt }}</span></span
              >
              <span v-if="n.related" class="t o">내 프로젝트 개념</span>
              <a class="b" :href="n.url" target="_blank" rel="noopener noreferrer">원문 읽기</a>
            </li>
          </ul>
          <p v-if="!shown.length" style="padding: 24px 0">보여 줄 뉴스가 없어요.</p>
        </template>
      </section>
    </div>
  </DcShell>
</template>
