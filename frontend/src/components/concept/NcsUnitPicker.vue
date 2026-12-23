<script setup>
// K-2a AC13 카드 목록 "능력단위로 찾기": NCS 세분류 탭 + 능력단위 칩(연결된 공개 카드 수).
// UC-6: 같은 이름 단위는 수준을 붙이고(C5), 코드로 다루지 않는 단위는 "코드 밖"을 붙인다(C3).
// 고른 능력단위 코드가 v-model이고 정본은 화면의 라우트 쿼리(?ncsUnit=)다. 목록은 한 번에 받아(91건) 세분류로 나눈다.
// NU-3 AC24: collapsible이면 절 전체가 <details>로 접힌다(처음엔 접힘, 고른 단위가 있으면 펼친 채 시작). 펼치면 탭·칩은 그대로다.
// 받은 목록은 loaded로 올린다 (카드 목록의 한 줄 필터 "능력단위" 칸이 같은 목록을 다시 부르지 않게).
import { computed, onMounted, ref, watch } from 'vue'
import { fetchNcsUnits } from '@/api/ncsUnits'
import { isNonCodeUnit, ncsUnitName, ncsUnitTitle } from '@/utils/ncsUnitLabel'

const units = ref([])
const loadFailed = ref(false)
const activeSubClass = ref('')

const props = defineProps({
  /** 고른 능력단위 코드. 없으면 빈 문자열 */
  modelValue: { type: String, default: '' },
  /** 절 제목 (K-2b 복습 계획 "능력단위로 담기"는 "능력단위 고르기") */
  // UX-7 AC22: 입문자에게 낯선 "능력단위" 대신 "직무로 찾기" (주소 ?ncsUnit=·칩 이름은 그대로)
  title: { type: String, default: '직무로 찾기' },
  /** 접을 수 있는 절(<details>)로 그린다 (NU-3 AC24 카드 목록) */
  collapsible: { type: Boolean, default: false },
})

const emit = defineEmits(['update:modelValue', 'loaded'])

// 처음 열 때 고른 단위가 있으면 펼친 채 시작한다. 그 뒤로는 사용자가 연 상태를 따른다
const open = ref(Boolean(props.modelValue))
const selectedName = computed(() => {
  const selected = units.value.find((u) => u.code === props.modelValue)
  return selected ? ncsUnitName(selected, units.value) : ''
})

// spec AC1의 세분류 6종 순서. 응답에 있는 세분류만 탭으로 보인다
const SUB_CLASS_ORDER = [
  '응용SW엔지니어링',
  'DB엔지니어링',
  '보안엔지니어링',
  'UI/UX엔지니어링',
  'SW아키텍처',
  'IT테스트',
]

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
    emit('loaded', units.value)
  } catch {
    loadFailed.value = true
  }
  syncActiveTab()
})

watch(() => props.modelValue, syncActiveTab)

function toggle(code) {
  emit('update:modelValue', code === props.modelValue ? '' : code)
}

const TAB =
  'min-h-11 cursor-pointer rounded-sm border-2 px-4 py-1 text-[15px] font-semibold whitespace-nowrap'
const CHIP =
  'inline-flex min-h-11 cursor-pointer items-center gap-1.5 rounded-sm border-2 px-4 py-1 text-[15px] font-semibold'
</script>

<template>
  <!-- collapsible이면 <details>(요약 줄 = 제목), 아니면 제목이 있는 절. 탭·칩 내용은 같다 -->
  <component
    :is="collapsible ? 'details' : 'section'"
    :open="collapsible ? open : undefined"
    :data-role="collapsible ? 'ncs-picker' : undefined"
    :aria-labelledby="collapsible ? undefined : 'ncs-picker-title'"
    :class="[
      'rounded-sm',
      collapsible ? 'border-2 border-border px-5 [&[open]]:basis-full [&[open]]:pb-5' : 'mt-4',
    ]"
    @toggle="collapsible && (open = $event.target.open)"
  >
    <summary
      v-if="collapsible"
      class="-mx-5 flex min-h-11 cursor-pointer list-none items-center gap-2 rounded-sm px-5 text-base font-semibold hover:bg-code-bg text-text focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary [&::-webkit-details-marker]:hidden"
    >
      <span aria-hidden="true" class="font-mono text-text-muted">{{ open ? '▾' : '▸' }}</span>
      {{ title }}
      <span v-if="selectedName" class="font-normal text-text-muted" data-role="ncs-selected">
        · {{ selectedName }}
      </span>
    </summary>
    <h2 v-else id="ncs-picker-title" class="m-0 text-base font-semibold">{{ title }}</h2>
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
              ? 'border-primary bg-primary-soft text-primary'
              : 'border-transparent bg-transparent text-text hover:bg-code-bg',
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
                ? 'border-primary bg-primary-soft text-primary'
                : 'border-border bg-bg text-text hover:bg-code-bg',
            ]"
            @click="toggle(unit.code)"
          >
            {{ ncsUnitName(unit, visibleUnits) }}
            <span v-if="isNonCodeUnit(unit)" class="text-sm text-text-muted" data-role="non-code">
              코드 밖
            </span>
            <span class="text-sm text-text-muted">{{ unit.conceptCount }}</span>
          </button>
        </li>
      </ul>
      <details v-if="uncoveredUnits.length > 0" class="mt-3 text-sm" data-role="ncs-uncovered">
        <summary class="flex min-h-11 cursor-pointer items-center text-text-muted hover:underline">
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
                'border-border bg-bg font-normal! text-text-muted hover:bg-code-bg hover:text-text',
              ]"
              @click="toggle(unit.code)"
            >
              {{ ncsUnitName(unit, visibleUnits) }}
              <span v-if="isNonCodeUnit(unit)" class="text-sm" data-role="non-code"> 코드 밖 </span>
              <span class="text-sm">0</span>
            </button>
          </li>
        </ul>
      </details>
    </template>
  </component>
</template>
