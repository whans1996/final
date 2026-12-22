<script setup>
// 시안(12-23) CardDetail: 개념 카드 한 장
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchConcept, fetchConceptCheck, unwishConcept, wishConcept } from '@/api/concepts'
import { bulkAddReviewPlans } from '@/api/reviewPlans'
import { errorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { categoryLabel } from '@/utils/conceptCategories'
import { availableLevels, initialLevel, levelContent } from '@/utils/conceptLevels'
import { levelLabel } from '@/components/team/teamLabels'
import MarkdownBody from '@/components/concept/MarkdownBody.vue'
import ConceptAppearances from '@/components/concept/ConceptAppearances.vue'
import ConceptCard from '@/components/concept/ConceptCard.vue'
import ConceptDiagram from '@/components/concept/ConceptDiagram.vue'
import ConceptFlowLine from '@/components/concept/ConceptFlowLine.vue'
import ConceptNcsUnits from '@/components/concept/ConceptNcsUnits.vue'
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'
import ConceptNoteSection from '@/components/concept/ConceptNoteSection.vue'
import ConceptReviews from '@/components/concept/ConceptReviews.vue'
import MyQuestionsPanel from '@/components/concept/MyQuestionsPanel.vue'
import SelfExplainPanel from '@/components/concept/SelfExplainPanel.vue'
import ReviewPlanAddButton from '@/components/reviewplan/ReviewPlanAddButton.vue'
import { monthDay } from '../review/dates'
import DcShell from '../../chrome/DcShell.vue'
import DcSeg from '../../chrome/DcSeg.vue'
import { useToast } from '../../chrome/useToast'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const { toast, say } = useToast()
const id = computed(() => Number(route.params.id))

const card = ref(null)
const check = ref(null)
const picked = ref(null)
const level = ref(null)
const failed = ref('')
const busy = ref(false)

const levels = computed(() => availableLevels(card.value?.levels))
const content = computed(() => {
  if (!card.value) return { summary: null, body: null }
  return levelContent(card.value.levels, level.value, card.value.body)
})
const where = computed(() => card.value?.appearances?.[0] ?? null)
// 진한 바탕 위라 마크다운 기호만 떼고 글로 보인다
const plain = (text) =>
  (text ?? '')
    .replace(/^\s*[-*#]+\s*/gm, '')
    .replaceAll('`', '')
    .replaceAll('**', '')

async function load() {
  failed.value = ''
  card.value = null
  check.value = null
  picked.value = null
  try {
    const result = await fetchConcept(id.value)
    card.value = result
    level.value = initialLevel(
      availableLevels(result.levels),
      result.viewerLevel ?? auth.user?.level ?? null,
    )
    fetchConceptCheck(id.value)
      .then((data) => (check.value = data))
      .catch(() => {})
  } catch (e) {
    failed.value = errorMessage(e)
  }
}
watch(id, load, { immediate: true })

const needLogin = () => router.push({ path: '/login', query: { redirect: route.fullPath } })

const referenceIsLink = computed(() => /^https?:\/\//i.test(card.value?.referenceUrl ?? ''))
function writePost() {
  if (!auth.user) return needLogin()
  router.push({ path: '/community/write', query: { conceptId: id.value } })
}

async function toggleWish() {
  if (!auth.user) return needLogin()
  try {
    const result = card.value.wished ? await unwishConcept(id.value) : await wishConcept(id.value)
    card.value.wished = result.wished
    say(
      result.wished && result.reviewPlanDate
        ? `저장했어요. ${monthDay(result.reviewPlanDate)}에 복습해요`
        : result.wished
          ? '저장했어요'
          : '저장을 해제했어요',
    )
  } catch (e) {
    say(errorMessage(e))
  }
}

async function addPlan() {
  if (!auth.user) return needLogin()
  busy.value = true
  try {
    // 이미 있는 카드는 오류 대신 있다고 알려 준다
    const [added] = (await bulkAddReviewPlans([id.value])).results
    const day = added?.planDate ? `${monthDay(added.planDate)} ` : ''
    say(
      added?.action === 'ALREADY_PLANNED'
        ? `이미 ${day}복습에 들어 있어요`
        : `${day}복습에 추가했어요`,
    )
  } catch (e) {
    say(errorMessage(e))
  } finally {
    busy.value = false
  }
}

const optionStyle = (choice) => {
  if (picked.value === null)
    return 'min-height:52px;font-size:17px;background:#EDF2F1;border-color:transparent'
  const right = choice.conceptId === check.value.conceptId
  const chosen = choice.conceptId === picked.value
  const bg = right ? '#D4F0DA' : chosen ? '#FFD9C7' : '#EDF2F1'
  const border = chosen ? '#10262E' : 'transparent'
  return `min-height:52px;font-size:17px;background:${bg};border-color:${border}`
}
const checkResult = computed(() => {
  if (picked.value === null) return ''
  return picked.value === check.value.conceptId ? '맞았어요' : '다시 읽어 볼까요?'
})
</script>

<template>
  <DcShell current="projects" tab="개념 카드">
    <div class="pg">
      <p v-if="failed" class="er" role="alert">
        {{ failed }} <RouterLink class="lk" to="/concepts">카드 목록</RouterLink>
      </p>
      <p v-else-if="!card" role="status">불러오는 중</p>
      <template v-else>
        <div class="r">
          <div class="g" style="flex: 1 1 340px">
            <h1 style="overflow-wrap: anywhere">{{ card.name }}</h1>
            <p class="s mu">
              {{ categoryLabel(card.category) }} · {{ levelLabel(card.difficulty) }}
            </p>
          </div>
          <DcSeg
            v-if="levels.length > 1"
            v-model="level"
            label="설명 수준"
            :options="levels.map((l) => [l, levelLabel(l)])"
          />
          <button type="button" class="b wt" :aria-pressed="!!card.wished" @click="toggleWish">
            {{ card.wished ? '저장한 카드' : '저장하기' }}
          </button>
          <button
            type="button"
            class="b or"
            data-action="add-review-plan"
            :disabled="busy"
            @click="addPlan"
          >
            복습에 추가
          </button>
        </div>
        <div
          class="cols"
          style="display: grid; grid-template-columns: minmax(0, 1.45fr) minmax(0, 1fr); gap: 20px"
        >
          <section class="w c">
            <p
              aria-live="polite"
              style="font-size: clamp(19px, 1.55vw, 23px); line-height: 1.7; font-weight: 500"
            >
              {{ content.summary || card.summary }}
            </p>
            <MarkdownBody v-if="content.body" :source="content.body" />
            <div v-if="card.exampleCode" class="n mono" style="padding: 16px 0">
              <p style="padding: 0 24px 8px; font-size: 14px; color: #a9bcc3">예제</p>
              <pre
                data-scroll
                style="padding: 0 24px; font-size: 15px; line-height: 1.8; overflow: auto"
                >{{ card.exampleCode }}</pre>
            </div>
          </section>
          <div class="c" style="gap: 16px">
            <RouterLink
              v-if="where"
              :to="`/analyses/${where.analysisId}/map?tab=files&file=${where.fileId}${where.startLine ? `&line=${where.startLine}` : ''}`"
              style="
                text-decoration: none;
                border-radius: 28px;
                padding: 22px 28px;
                background: #ffd9c7;
              "
            >
              <strong style="font-size: 19px">내 코드 위치</strong><br />
              <span class="mono" style="font-weight: 700; overflow-wrap: anywhere"
                >{{ where.filePath
                }}<template v-if="where.startLine">:{{ where.startLine }}</template></span
              >
            </RouterLink>
            <section v-if="check" class="w c">
              <h3>확인 문제</h3>
              <p style="font-size: 19px; font-weight: 700">{{ plain(check.question) }}</p>
              <button
                v-for="o in check.choices"
                :key="o.conceptId"
                type="button"
                class="op"
                :aria-pressed="picked === o.conceptId"
                :style="optionStyle(o)"
                @click="picked = o.conceptId"
              >
                <strong>{{ o.name }}</strong><br /><span class="s">{{ plain(o.text) }}</span>
              </button>
              <p role="status" style="font-weight: 700; min-height: 1.5em">{{ checkResult }}</p>
            </section>
            <section v-if="card.practiceNote" class="w">
              <h3>실무에서는</h3>
              <MarkdownBody :source="card.practiceNote" />
            </section>
            <section
              v-if="card.interviewNote"
              style="background: #1f46f0; color: #fff; border-radius: 28px; padding: 22px 28px"
            >
              <h3>면접에서 이렇게 물어요</h3>
              <p style="font-size: 20px; font-weight: 700; white-space: pre-wrap">
                {{ plain(card.interviewNote) }}
              </p>
            </section>
          </div>
        </div>
        <section class="w legacy">
          <BaseDisclosure label="그림·관련 카드·출처">
            <div class="flex flex-col gap-6">
              <ConceptFlowLine
                :key="`flow-${id}`"
                :name="card.name"
                :prerequisites="card.prerequisites ?? []"
                :next-concepts="card.nextConcepts ?? []"
              />
              <div v-if="card.diagram" data-section="diagram">
                <h3>그림으로 보기</h3>
                <ConceptDiagram :source="card.diagram" :title="`${card.name} 그림`" />
              </div>
              <div v-if="card.appearances?.length" data-section="appearances">
                <h3>내 코드에서 등장한 위치</h3>
                <ConceptAppearances :items="card.appearances" />
              </div>
              <ConceptNcsUnits v-if="card.ncsUnits?.length" :units="card.ncsUnits" />
              <div v-if="card.related?.length" data-section="related">
                <h3>관련 카드</h3>
                <ul class="m-0 flex list-none flex-col gap-2.5 p-0">
                  <li v-for="item in card.related" :key="item.id">
                    <ConceptCard :concept="item" />
                  </li>
                </ul>
              </div>
              <div v-if="card.referenceUrl" data-section="reference">
                <h3>출처</h3>
                <a
                  v-if="referenceIsLink"
                  :href="card.referenceUrl"
                  target="_blank"
                  rel="noopener noreferrer"
                  class="text-sm [overflow-wrap:anywhere]"
                  >{{ card.referenceUrl }}</a
                >
                <span v-else class="text-sm [overflow-wrap:anywhere]">{{ card.referenceUrl }}</span>
                <p class="mt-2 mb-0 text-sm text-text-muted">
                  카드가 참고한 문서 전체와 라이선스는
                  <RouterLink to="/licenses">참고 문서와 라이선스</RouterLink>에 있어요.
                </p>
              </div>
              <button
                type="button"
                class="b self-start"
                data-action="write-post"
                @click="writePost"
              >
                이 카드로 글쓰기
              </button>
            </div>
          </BaseDisclosure>
        </section>
        <section v-if="auth.user" class="w legacy">
          <BaseDisclosure label="복습 날짜·내 메모·내 질문·직접 설명">
            <div class="flex flex-col gap-6">
              <ReviewPlanAddButton
                :key="`plan-${id}`"
                :concept-id="id"
                :my-learning="card.myLearning ?? null"
              />
              <ConceptNoteSection :key="`note-${id}`" :concept-id="id" />
              <MyQuestionsPanel :key="`mine-${id}`" :concept-id="id" />
              <SelfExplainPanel :key="`self-${id}`" :concept-id="id" />
            </div>
          </BaseDisclosure>
        </section>
        <section class="w legacy">
          <ConceptReviews :key="`review-${id}`" :concept-id="id" />
        </section>
      </template>
    </div>
    <p v-if="toast" role="status" class="drop tst">{{ toast }}</p>
  </DcShell>
</template>
