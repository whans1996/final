<script setup>
// K-2a AC13 카드 목록 "능력단위로 찾기": NCS 세분류 탭 + 능력단위 칩(연결된 공개 카드 수).
// UC-6: 같은 이름 단위는 수준을 붙이고(C5), 코드로 다루지 않는 단위는 "코드 밖"을 붙인다(C3).
// 고른 능력단위 코드가 v-model이고 정본은 화면의 라우트 쿼리(?ncsUnit=)다. 목록은 한 번에 받아(91건) 세분류로 나눈다.
import { computed, onMounted, ref, watch } from 'vue'
import { fetchNcsUnits } from '@/api/ncsUnits'
import { isNonCodeUnit, ncsUnitName, ncsUnitTitle } from '@/utils/ncsUnitLabel'

const props = defineProps({
  /** 고른 능력단위 코드. 없으면 빈 문자열 */
  modelValue: { type: String, default: '' },
  /** 절 제목 (K-2b 복습 계획 "능력단위로 담기"는 "능력단위 고르기") */
  title: { type: String, default: '능력단위로 찾기' },
})

const emit = defineEmits(['update:modelValue'])

// spec AC1의 세분류 6종 순서. 응답에 있는 세분류만 탭으로 보인다
const SUB_CLASS_ORDER = [
  '응용SW엔지니어링',
  'DB엔지니어링',
  '보안엔지니어링',
  'UI/UX엔지니어링',
  'SW아키텍처',
  'IT테스트',
]

const units = ref([])
const loadFailed = ref(false)
const activeSubClass = ref('')

const subClasses = computed(() => {
  const present = new Set(units.value.map((u) => u.subClass))
  const known = SUB_CLASS_ORDER.filter((s) => present.has(s))
  const others = [...present].filter((s) => !SUB_CLASS_ORDER.includes(s))
  return [...known, ...others]
})

const visibleUnits = computed(() => units.value.filter((u) => u.subClass === activeSubClass.value))
// UC-9 C4: 카드가 없는 단위는 골라도 빈 목록이라 흐리게 하고 접기 안에 둔다 (고른 단위면 앞에 그대로 둔다)
const coveredUnits = computed(() =>
  visibleUnits.value.filter((u) => u.conceptCount > 0 || u.code === props.modelValue),
)
const uncoveredUnits = computed(() =>
  visibleUnits.value.filter((u) => !(u.conceptCount > 0) && u.code !== props.modelValue),
)

/** 고른 능력단위가 있으면 그 세분류를, 없으면 첫 세분류를 연다 (새로 고침·뒤로 가기) */
function syncActiveTab() {
  const selected = units.value.find((u) => u.code === props.modelValue)
  if (selected) {
    activeSubClass.value = selected.subClass
  } else if (!subClasses.value.includes(activeSubClass.value)) {
    activeSubClass.value = subClasses.value[0] ?? ''
  }
}

onMounted(async () => {
  try {
    units.value = (await fetchNcsUnits()) ?? []
  } catch {
    loadFailed.value = true
  }
  syncActiveTab()
})

watch(() => props.modelValue, syncActiveTab)

function toggle(code) {
  emit('update:modelValue', code === props.modelValue ? '' : code)
}

const TAB = 'rounded-full px-3 py-1 text-sm whitespace-nowrap'
const CHIP = 'inline-flex items-center gap-1 rounded-full border px-3 py-1 text-sm'
</script>

<template>
  <section
    class="mt-4 rounded-md border border-border bg-surface p-4"
    aria-labelledby="ncs-picker-title"
  >
    <h2 id="ncs-picker-title" class="m-0 text-base font-semibold">{{ title }}</h2>
    <p v-if="loadFailed" class="mt-2 text-sm text-text-muted" data-role="ncs-error">
      능력단위를 불러오지 못했어요
    </p>
    <template v-else-if="units.length > 0">
      <div class="mt-3 flex gap-1 overflow-x-auto" role="group" aria-label="NCS 세분류">
        <button
          v-for="subClass in subClasses"
          :key="subClass"
          type="button"
          data-role="ncs-subclass"
          :aria-pressed="subClass === activeSubClass ? 'true' : 'false'"
          :class="[
            TAB,
            subClass === activeSubClass
              ? 'bg-primary text-on-solid'
              : 'bg-transparent text-text-muted hover:bg-primary-soft',
          ]"
          @click="activeSubClass = subClass"
        >
          {{ subClass }}
        </button>
      </div>
      <ul
        class="mt-3 flex list-none flex-wrap gap-2 p-0"
        :aria-label="`${activeSubClass} 능력단위`"
      >
        <li v-for="unit in coveredUnits" :key="unit.code">
          <button
            type="button"
            data-role="ncs-unit"
            :aria-pressed="unit.code === modelValue ? 'true' : 'false'"
            :title="ncsUnitTitle(unit)"
            :class="[
              CHIP,
              unit.code === modelValue
                ? 'border-primary bg-primary-soft text-text'
                : 'border-border bg-surface text-text hover:border-primary',
            ]"
            @click="toggle(unit.code)"
          >
            {{ ncsUnitName(unit, visibleUnits) }}
            <span v-if="isNonCodeUnit(unit)" class="text-xs text-text-muted" data-role="non-code">
              코드 밖
            </span>
            <span class="text-xs text-text-muted">{{ unit.conceptCount }}</span>
          </button>
        </li>
      </ul>
      <details v-if="uncoveredUnits.length > 0" class="mt-3 text-sm" data-role="ncs-uncovered">
        <summary class="cursor-pointer text-text-muted">
          카드가 아직 없는 단위 {{ uncoveredUnits.length }}개
        </summary>
        <ul class="mt-2 flex list-none flex-wrap gap-2 p-0">
          <li v-for="unit in uncoveredUnits" :key="unit.code">
            <button
              type="button"
              data-role="ncs-unit"
              data-empty="true"
              aria-pressed="false"
              :title="`${ncsUnitTitle(unit)} · 연결된 카드 없음`"
              :class="[
                CHIP,
                'border-border bg-surface text-text-muted opacity-60 hover:opacity-100',
              ]"
              @click="toggle(unit.code)"
            >
              {{ ncsUnitName(unit, visibleUnits) }}
              <span v-if="isNonCodeUnit(unit)" class="text-xs" data-role="non-code"> 코드 밖 </span>
              <span class="text-xs">0</span>
            </button>
          </li>
        </ul>
      </details>
    </template>
  </section>
</template>
