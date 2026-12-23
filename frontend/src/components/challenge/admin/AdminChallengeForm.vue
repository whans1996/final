<script setup>
// SC-21 관리자 챌린지 편집 폼 (F-24 AC13). 값은 부모가 갖고, 입력하면 바뀐 값 전체를 update:modelValue로 올린다.
// 검증과 저장 버튼은 편집 화면(AdminChallengeEditView)이 둔다. 이미지는 고른 파일을 object URL로 미리 보여 주고,
// 바꾸거나 화면을 떠나면 이전 주소를 해제한다.
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { GOAL_TYPES, LOCK_MESSAGE } from '@/components/challenge/labels'
import {
  DESCRIPTION_MAX,
  GOAL_VALUE_MAX,
  GOAL_VALUE_MIN,
  IMAGE_ACCEPT,
  TITLE_MAX,
} from './validation'

const props = defineProps({
  /** { title, description, startDate, endDate, goalType, goalValue, image: File|null, removeImage: boolean } */
  modelValue: { type: Object, required: true },
  /** 서버·클라이언트 검증 사유: { 필드: 사유 } */
  errors: { type: Object, default: () => ({}) },
  /** 시작한 챌린지는 목표 유형·목표값·시작일을 바꿀 수 없다 (AC7) */
  locked: { type: Boolean, default: false },
  /** 저장된 대표 이미지 주소 (수정 화면) */
  currentImageUrl: { type: String, default: null },
})

const emit = defineEmits(['update:modelValue'])

function set(name, value) {
  emit('update:modelValue', { ...props.modelValue, [name]: value })
}

const invalid = (name) => (props.errors[name] ? 'true' : undefined)

// 새로 고른 파일의 미리보기 주소. 파일이 바뀌거나 화면을 떠나면 해제한다
const objectUrl = ref(null)
watch(
  () => props.modelValue.image,
  (file) => {
    if (objectUrl.value) URL.revokeObjectURL(objectUrl.value)
    objectUrl.value = file ? URL.createObjectURL(file) : null
  },
  { immediate: true },
)
onBeforeUnmount(() => {
  if (objectUrl.value) URL.revokeObjectURL(objectUrl.value)
})

const previewUrl = computed(() => {
  if (objectUrl.value) return objectUrl.value
  return props.modelValue.removeImage ? null : props.currentImageUrl
})

// 같은 파일을 다시 고를 수 있게 제거하면 파일 입력을 새로 만든다
const fileInputKey = ref(0)

function chooseImage(event) {
  const file = event.target.files?.[0]
  if (!file) return
  emit('update:modelValue', { ...props.modelValue, image: file, removeImage: false })
}

function removeImage() {
  fileInputKey.value++
  emit('update:modelValue', {
    ...props.modelValue,
    image: null,
    removeImage: Boolean(props.currentImageUrl),
  })
}
</script>

<template>
  <div class="flex flex-col gap-4">
    <label class="flex min-w-0 flex-col gap-1">
      <span class="font-semibold"
        >제목 <small class="font-normal text-text-muted">({{ TITLE_MAX }}자 이하)</small></span
      >
      <input
        name="title"
        class="rounded-sm border-2 border-border-input bg-bg px-4 py-2 min-h-13 text-text aria-invalid:border-danger disabled:cursor-not-allowed disabled:text-text-muted"
        type="text"
        :maxlength="TITLE_MAX"
        :value="modelValue.title"
        :aria-invalid="invalid('title')"
        @input="set('title', $event.target.value)"
      />
      <p v-if="errors.title" class="m-0 text-sm text-danger" data-error-for="title">
        {{ errors.title }}
      </p>
    </label>

    <label class="flex min-w-0 flex-col gap-1">
      <span class="font-semibold"
        >설명 <small class="font-normal text-text-muted">(선택, 2,000자 이하)</small></span
      >
      <textarea
        name="description"
        class="rounded-sm border-2 border-border-input bg-bg px-4 py-4 text-text aria-invalid:border-danger disabled:cursor-not-allowed disabled:text-text-muted"
        rows="4"
        :maxlength="DESCRIPTION_MAX"
        :value="modelValue.description"
        :aria-invalid="invalid('description')"
        @input="set('description', $event.target.value)"
      />
      <p v-if="errors.description" class="m-0 text-sm text-danger" data-error-for="description">
        {{ errors.description }}
      </p>
    </label>

    <p
      v-if="locked"
      class="m-0 rounded-sm bg-warning-soft px-5 py-3 text-warning"
      role="note"
      data-testid="lock-notice"
    >
      {{ LOCK_MESSAGE }}
    </p>

    <div class="flex flex-wrap gap-4">
      <label class="flex min-w-0 flex-1 basis-50 flex-col gap-1">
        <span class="font-semibold">시작일</span>
        <input
          name="startDate"
          class="rounded-sm border-2 border-border-input bg-bg px-4 py-2 min-h-13 text-text aria-invalid:border-danger disabled:cursor-not-allowed disabled:text-text-muted"
          type="date"
          :value="modelValue.startDate"
          :disabled="locked"
          :aria-invalid="invalid('startDate')"
          @input="set('startDate', $event.target.value)"
        />
        <p v-if="errors.startDate" class="m-0 text-sm text-danger" data-error-for="startDate">
          {{ errors.startDate }}
        </p>
      </label>
      <label class="flex min-w-0 flex-1 basis-50 flex-col gap-1">
        <span class="font-semibold"
          >종료일 <small class="font-normal text-text-muted">(90일 이하)</small></span
        >
        <input
          name="endDate"
          class="rounded-sm border-2 border-border-input bg-bg px-4 py-2 min-h-13 text-text aria-invalid:border-danger disabled:cursor-not-allowed disabled:text-text-muted"
          type="date"
          :value="modelValue.endDate"
          :aria-invalid="invalid('endDate')"
          @input="set('endDate', $event.target.value)"
        />
        <p v-if="errors.endDate" class="m-0 text-sm text-danger" data-error-for="endDate">
          {{ errors.endDate }}
        </p>
      </label>
    </div>

    <div class="flex flex-wrap gap-4">
      <label class="flex min-w-0 flex-1 basis-50 flex-col gap-1">
        <span class="font-semibold">목표 유형</span>
        <select
          name="goalType"
          class="rounded-sm border-2 border-border-input bg-bg px-4 py-2 min-h-13 text-text aria-invalid:border-danger disabled:cursor-not-allowed disabled:text-text-muted"
          :value="modelValue.goalType"
          :disabled="locked"
          :aria-invalid="invalid('goalType')"
          @change="set('goalType', $event.target.value)"
        >
          <option value="">선택</option>
          <option v-for="g in GOAL_TYPES" :key="g.value" :value="g.value">{{ g.label }}</option>
        </select>
        <p v-if="errors.goalType" class="m-0 text-sm text-danger" data-error-for="goalType">
          {{ errors.goalType }}
        </p>
      </label>
      <label class="flex min-w-0 flex-1 basis-50 flex-col gap-1">
        <span class="font-semibold"
          >목표 횟수
          <small class="font-normal text-text-muted"
            >({{ GOAL_VALUE_MIN }}~{{ GOAL_VALUE_MAX.toLocaleString() }})</small
          ></span
        >
        <input
          name="goalValue"
          class="rounded-sm border-2 border-border-input bg-bg px-4 py-2 min-h-13 text-text aria-invalid:border-danger disabled:cursor-not-allowed disabled:text-text-muted"
          type="number"
          inputmode="numeric"
          :min="GOAL_VALUE_MIN"
          :max="GOAL_VALUE_MAX"
          step="1"
          :value="modelValue.goalValue"
          :disabled="locked"
          :aria-invalid="invalid('goalValue')"
          @input="set('goalValue', $event.target.value)"
        />
        <p v-if="errors.goalValue" class="m-0 text-sm text-danger" data-error-for="goalValue">
          {{ errors.goalValue }}
        </p>
      </label>
    </div>

    <div class="flex min-w-0 flex-col gap-1">
      <span class="font-semibold"
        >대표 이미지
        <small class="font-normal text-text-muted">(선택, jpg·png·webp, 2MB 이하)</small></span
      >
      <div class="flex flex-wrap items-end gap-3">
        <img
          v-if="previewUrl"
          class="aspect-[16/10] w-60 max-w-full rounded-sm object-cover"
          :src="previewUrl"
          alt="대표 이미지 미리보기"
          data-testid="image-preview"
        />
        <div class="flex gap-2">
          <label
            class="relative inline-flex min-h-11 cursor-pointer items-center press rounded-sm bg-surface px-5 [--edge:var(--vn-edge)] [--line:var(--vn-edge)] py-2 font-semibold text-text hover:bg-primary-soft focus-within:outline-2 focus-within:outline-primary"
          >
            {{ previewUrl ? '이미지 바꾸기' : '이미지 선택' }}
            <input
              :key="fileInputKey"
              name="image"
              type="file"
              class="absolute size-px opacity-0"
              :accept="IMAGE_ACCEPT"
              :aria-invalid="invalid('image')"
              @change="chooseImage"
            />
          </label>
          <button
            v-if="previewUrl"
            type="button"
            class="min-h-11 press rounded-sm border-0 bg-danger-soft px-5 [--edge:var(--vn-edge)] py-2 cursor-pointer text-danger"
            data-action="remove-image"
            @click="removeImage"
          >
            이미지 제거
          </button>
        </div>
      </div>
      <p v-if="errors.image" class="m-0 text-sm text-danger" data-error-for="image">
        {{ errors.image }}
      </p>
    </div>
  </div>
</template>
