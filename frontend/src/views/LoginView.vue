<script setup>
// SC-02 로그인 (F-02). 성공하면 redirect 쿼리 또는 대시보드(F-16)로 이동한다.
import { reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import BaseButton from '@/components/common/BaseButton.vue'
import FormField from '@/components/common/FormField.vue'
import { errorDetails, errorMessage } from '@/api/http'
import { redirectTarget } from '@/router'
import { validateLogin } from '@/utils/authValidation'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const form = reactive({ email: '', password: '' })
const fieldErrors = ref({})
const formError = ref('')
const submitting = ref(false)

async function onSubmit() {
  formError.value = ''
  fieldErrors.value = validateLogin(form)
  if (Object.keys(fieldErrors.value).length > 0) return

  submitting.value = true
  try {
    await auth.login({ email: form.email, password: form.password })
    await router.push(redirectTarget(route.query))
  } catch (error) {
    fieldErrors.value = errorDetails(error)
    formError.value = errorMessage(error)
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <section class="mx-auto max-w-[420px] py-8">
    <h1>로그인</h1>
    <form class="mt-6 flex flex-col gap-4" novalidate @submit.prevent="onSubmit">
      <p v-if="formError" class="m-0 text-danger" role="alert">{{ formError }}</p>
      <p v-else-if="route.query.joined" class="m-0 text-primary" role="status">
        가입되었습니다. 로그인해 주세요.
      </p>

      <FormField
        v-slot="{ id, describedBy, invalid }"
        label="이메일"
        :error="fieldErrors.email"
        data-field="email"
      >
        <input
          :id="id"
          v-model="form.email"
          name="email"
          type="email"
          autocomplete="email"
          :aria-describedby="describedBy"
          :aria-invalid="invalid"
          class="rounded-sm border border-border bg-surface px-3 py-2 text-text aria-invalid:border-danger"
        />
      </FormField>

      <FormField
        v-slot="{ id, describedBy, invalid }"
        label="비밀번호"
        :error="fieldErrors.password"
        data-field="password"
      >
        <input
          :id="id"
          v-model="form.password"
          name="password"
          type="password"
          autocomplete="current-password"
          :aria-describedby="describedBy"
          :aria-invalid="invalid"
          class="rounded-sm border border-border bg-surface px-3 py-2 text-text aria-invalid:border-danger"
        />
      </FormField>

      <BaseButton type="submit" :disabled="submitting">
        {{ submitting ? '로그인 중…' : '로그인' }}
      </BaseButton>
    </form>
    <p class="mt-6 text-center text-text-muted">
      계정이 없나요?
      <RouterLink :to="{ name: 'signup', query: route.query }">회원가입</RouterLink>
    </p>
  </section>
</template>
