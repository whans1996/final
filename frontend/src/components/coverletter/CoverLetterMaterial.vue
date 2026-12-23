<script setup>
// 쓸 거리 찾기 결과 (WP-9 AC38, L7). 자소서를 대신 쓰지 않는다: 코드 근거가 있는 소재 카드, 소재마다 스스로 답해 볼 빈칸 질문
// (입력 칸은 화면에만 있고 저장하지 않는다), STAR 뼈대(상황·과제만 채우고 행동·결과는 직접 쓴다).
import { ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import EvidenceLinks from '@/components/interview/EvidenceLinks.vue'

const props = defineProps({
  check: { type: Object, required: true },
})

// 빈칸 답: 화면에만 둔다 (서버로 보내지 않음)
const notes = ref({})
watch(
  () => props.check.id,
  () => {
    notes.value = {}
  },
)

function materialTitle(no) {
  return props.check.materials.find((m) => m.no === no)?.title ?? `소재 ${no}`
}
</script>

<template>
  <div class="flex flex-col gap-6" data-state="done" data-mode="material">
    <section class="flex flex-col gap-2 rounded-md bg-surface p-5 sm:p-7" data-section="materials">
      <h3 class="m-0 text-lg font-bold">코드에서 찾은 쓸 거리</h3>
      <ul class="m-0 flex list-none flex-col p-0">
        <li
          v-for="m in check.materials"
          :key="m.no"
          class="flex flex-col gap-2 border-b border-border py-4 last:border-b-0 last:pb-0"
          data-material
        >
          <span class="font-semibold wrap-anywhere">{{ m.no }}. {{ m.title }}</span>
          <span class="text-sm wrap-anywhere">{{ m.detail }}</span>
          <EvidenceLinks :evidence="m.evidence" :analysis-id="check.analysisId" short />
          <div v-if="m.concepts.length" class="flex flex-wrap items-center gap-2">
            <span class="text-sm text-text-muted">관련 카드</span>
            <RouterLink
              v-for="concept in m.concepts"
              :key="concept.id"
              :to="{ name: 'concept-detail', params: { id: concept.id } }"
              class="inline-flex min-h-11 items-center rounded-full bg-primary-soft px-4 text-sm font-semibold text-primary no-underline transition-colors hover:bg-primary hover:text-on-solid focus-visible:outline-2 focus-visible:outline-primary"
              :data-concept="concept.id"
              >{{ concept.name }}</RouterLink
            >
          </div>
        </li>
      </ul>
    </section>

    <section class="flex flex-col gap-3 rounded-md bg-surface p-5 sm:p-7" data-section="blanks">
      <h3 class="m-0 text-lg font-bold">스스로 답해 보기</h3>
      <p class="m-0 text-sm text-text-muted" data-message="not-saved">
        여기 쓴 글은 저장되지 않아요. 자소서를 쓸 때 옮겨 적으세요.
      </p>
      <div v-for="(b, index) in check.blanks" :key="index" class="flex flex-col gap-1" data-blank>
        <label :for="`blank-${check.id}-${index}`" class="text-sm font-semibold wrap-anywhere">
          {{ materialTitle(b.materialNo) }} — {{ b.question }}
        </label>
        <textarea
          :id="`blank-${check.id}-${index}`"
          v-model="notes[index]"
          rows="3"
          class="block w-full resize-y rounded-sm border-0 bg-field px-5 py-4 text-base leading-relaxed focus-visible:outline-3 focus-visible:outline-primary"
        />
      </div>
    </section>

    <section class="flex flex-col gap-2 rounded-md bg-surface p-5 sm:p-7" data-section="star">
      <h3 class="m-0 text-lg font-bold">STAR 뼈대</h3>
      <div class="overflow-x-auto">
        <table class="w-full border-collapse text-sm">
          <thead>
            <tr class="border-b border-border text-left">
              <th scope="col" class="py-2 pr-3">소재</th>
              <th scope="col" class="py-2 pr-3">상황 (S)</th>
              <th scope="col" class="py-2 pr-3">과제 (T)</th>
              <th scope="col" class="py-2 pr-3">행동 (A)</th>
              <th scope="col" class="py-2">결과 (R)</th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="row in check.star"
              :key="row.materialNo"
              class="border-b border-border align-top"
              data-star
            >
              <th scope="row" class="py-2 pr-3 text-left font-semibold">
                {{ materialTitle(row.materialNo) }}
              </th>
              <td class="py-2 pr-3 wrap-anywhere">{{ row.situation }}</td>
              <td class="py-2 pr-3 wrap-anywhere">{{ row.task }}</td>
              <td class="py-2 pr-3 text-text-muted" data-cell="action">직접 써 보세요</td>
              <td class="py-2 text-text-muted" data-cell="result">직접 써 보세요</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>
