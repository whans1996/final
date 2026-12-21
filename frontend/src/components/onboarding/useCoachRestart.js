// FR-1b AC23 "도움말 다시 보기": 본 말풍선 기록을 지우고 대시보드에서 핵심 4개부터 다시 (메뉴·도움말 화면이 함께 쓴다).
import { useRouter } from 'vue-router'
import { useCoachMarks } from './useCoachMarks'

export function useCoachRestart() {
  const router = useRouter()
  const coach = useCoachMarks()
  return async function restartCoach() {
    try {
      await coach.restart()
    } catch {
      return
    }
    await router.push({ name: 'dashboard' })
  }
}
