<script setup>
// SC-20 관리자 카드 편집 폼 (F-13 AC14·AC15). 값은 부모가 갖고, 입력하면 바뀐 값 전체를 update:modelValue로 올린다.
// 본문은 오른쪽에 MarkdownBody 미리보기, 640px 이하에서는 "편집/미리보기" 탭으로 한쪽만 보인다.
// 버튼(저장·공개·숨김·삭제)은 카드 상태에 따라 달라서 편집 화면(AdminConceptEditView)이 둔다.
import { ref } from 'vue'
import FormField from '@/components/common/FormField.vue'
import MarkdownBody from '@/components/concept/MarkdownBody.vue'
import { LEVELS } from '@/utils/authValidation'
import { CONCEPT_CATEGORIES } from '@/utils/conceptCategories'

const props = defineProps({
  /** { name, category, difficulty, summary, body, exampleCode, referenceUrl } (빈 값은 '') */
  modelValue: { type: Object, required: true },
  /** 서버 details: { 필드: 사유 } */
  errors: { type: Object, default: () => ({}) },
  /** 시드 카드는 이름을 바꿀 수 없다 (AC9) */
  nameReadonly: { type: Boolean, default: false },
})

const emit = defineEmits(['update:modelValue'])

const PANE_TABS = [
  { value: 'edit', label: '편집' },
  { value: 'preview', label: '미리보기' },
]
const pane = ref('edit')

function set(name, value) {
  emit('update:modelValue', { ...props.modelValue, [name]: value })
}

const invalid = (name) => (props.errors[name] ? 'true' : undefined)
</script>

<template>
  <div class="flex flex-col gap-4">
    <div class="flex flex-wrap gap-4">
      <FormField
        v-slot="{ id, describedBy }"
        label="이름"
        :error="errors.name"
        data-field="name"
        class="min-w-0 flex-[1_1_240px]"
      >
        <input
          :id="id"
          name="name"
          type="text"
          maxlength="100"
          :readonly="nameReadonly"
          :value="modelValue.name"
          :aria-describedby="describedBy"
          :aria-invalid="invalid('name')"
          class="rounded-sm border border-border bg-surface px-3 py-2 text-text aria-invalid:border-danger read-only:bg-bg read-only:text-text-muted"
          @input="set('name', $event.target.value)"
        />
      </FormField>
      <FormField
        v-slot="{ id, describedBy }"
        label="카테고리"
        :error="errors.category"
        data-field="category"
        class="min-w-0"
      >
        <select
          :id="id"
          name="category"
          :value="modelValue.category"
          :aria-describedby="describedBy"
          :aria-invalid="invalid('category')"
          class="rounded-sm border border-border bg-surface px-3 py-2 text-text aria-invalid:border-danger read-only:bg-bg read-only:text-text-muted"
          @change="set('category', $event.target.value)"
        >
          <option value="">선택</option>
          <option v-for="c in CONCEPT_CATEGORIES" :key="c.value" :value="c.value">
            {{ c.label }}
          </option>
        </select>
      </FormField>
      <FormField
        v-slot="{ id, describedBy }"
        label="난이도"
        :error="errors.difficulty"
        data-field="difficulty"
        class="min-w-0"
      >
        <select
          :id="id"
          name="difficulty"
          :value="modelValue.difficulty"
          :aria-describedby="describedBy"
          :aria-invalid="invalid('difficulty')"
          class="rounded-sm border border-border bg-surface px-3 py-2 text-text aria-invalid:border-danger read-only:bg-bg read-only:text-text-muted"
          @change="set('difficulty', $event.target.value)"
        >
          <option value="">선택</option>
          <option v-for="l in LEVELS" :key="l.value" :value="l.value">{{ l.label }}</option>
        </select>
      </FormField>
    </div>
    <FormField
      v-slot="{ id, describedBy }"
      label="요약"
      :error="errors.summary"
      hint="500자 이하"
      data-field="summary"
    >
      <textarea
        :id="id"
        name="summary"
        rows="2"
        maxlength="500"
        :value="modelValue.summary"
        :aria-describedby="describedBy"
        :aria-invalid="invalid('summary')"
        class="resize-y rounded-sm border border-border bg-surface px-3 py-2 text-text aria-invalid:border-danger read-only:bg-bg read-only:text-text-muted"
        @input="set('summary', $event.target.value)"
      />
    </FormField>
    <!-- 본문은 편집·미리보기 두 칸(좁은 화면은 탭)이 하나의 입력이라 FormField 대신 같은 모양으로 직접 둔다 (CD-1b AC8) -->
    <div class="flex min-w-0 flex-col gap-1" data-field="body">
      <span class="text-sm font-semibold"
        >본문 <small class="font-normal text-text-muted">(Markdown, 10,000자 이하)</small></span
      >
      <!-- 패널을 따로 두지 않고 data-pane으로 한 grid의 칸만 숨기는 탭이라 BaseTabs 대신 토큰 클래스로 둔다 (CD-1b AC8) -->
      <div class="flex gap-1 sm:hidden" role="tablist" aria-label="본문 보기">
        <button
          v-for="tab in PANE_TABS"
          :key="tab.value"
          type="button"
          role="tab"
          :data-pane-tab="tab.value"
          :aria-selected="pane === tab.value ? 'true' : 'false'"
          class="cursor-pointer rounded-sm border border-border bg-surface px-3 py-1 text-text aria-selected:border-primary aria-selected:bg-primary aria-selected:text-on-solid"
          @click="pane = tab.value"
        >
          {{ tab.label }}
        </button>
      </div>
      <div class="group grid grid-cols-1 gap-4 sm:grid-cols-2" data-role="editor" :data-pane="pane">
        <textarea
          name="body"
          rows="14"
          maxlength="10000"
          aria-label="본문"
          :value="modelValue.body"
          :aria-invalid="invalid('body')"
          class="resize-y font-mono text-sm max-sm:group-data-[pane=preview]:hidden rounded-sm border border-border bg-surface px-3 py-2 text-text aria-invalid:border-danger read-only:bg-bg read-only:text-text-muted"
          @input="set('body', $event.target.value)"
        />
        <div
          class="min-h-full overflow-auto rounded-sm border border-border bg-bg px-4 py-3 max-sm:group-data-[pane=edit]:hidden"
          data-testid="body-preview"
          aria-label="본문 미리보기"
        >
          <MarkdownBody v-if="modelValue.body.trim()" :source="modelValue.body" />
          <p v-else class="m-0 text-text-muted">본문을 입력하면 여기에 미리 보입니다.</p>
        </div>
      </div>
      <p v-if="errors.body" class="m-0 text-sm text-danger" data-error>{{ errors.body }}</p>
    </div>

    <FormField
      v-slot="{ id, describedBy }"
      label="예제 코드"
      :error="errors.exampleCode"
      hint="선택"
      data-field="exampleCode"
    >
      <textarea
        :id="id"
        name="exampleCode"
        rows="6"
        maxlength="10000"
        spellcheck="false"
        :value="modelValue.exampleCode"
        :aria-describedby="describedBy"
        :aria-invalid="invalid('exampleCode')"
        class="resize-y font-mono text-sm rounded-sm border border-border bg-surface px-3 py-2 text-text aria-invalid:border-danger read-only:bg-bg read-only:text-text-muted"
        @input="set('exampleCode', $event.target.value)"
      />
    </FormField>
    <FormField
      v-slot="{ id, describedBy }"
      label="참고 링크"
      :error="errors.referenceUrl"
      hint="선택, http:// 또는 https://"
      data-field="referenceUrl"
    >
      <input
        :id="id"
        name="referenceUrl"
        type="url"
        maxlength="500"
        placeholder="https://"
        :value="modelValue.referenceUrl"
        :aria-describedby="describedBy"
        :aria-invalid="invalid('referenceUrl')"
        class="rounded-sm border border-border bg-surface px-3 py-2 text-text aria-invalid:border-danger read-only:bg-bg read-only:text-text-muted"
        @input="set('referenceUrl', $event.target.value)"
      />
    </FormField>
  </div>
</template>
