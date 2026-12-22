// FR-1b AC23 "도움말 다시 보기": 본 말풍선 기록을 지우고 대시보드에서 핵심 4개부터 다시 (닉네임 메뉴·모바일 서랍이 함께 쓴다).
// 이미 대시보드에 있어도 CoachHost가 useCoachMarks.epoch를 보고 다시 찾는다.
import { useRouter } from 'vue-router'
import { useCoachMarks } from './useCoachMarks'

export function useCoachRestart() {
  const router = useRouter()
  const coach = useCoachMarks()
  return async function restartCoach() {
    try {
      await coach.restart()
    } catch {
      // 지우지 못하면 그대로 둔다 (다시 누르면 된다)
      return
    }
    await router.push({ name: 'dashboard' })
  }
}
