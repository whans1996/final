// FR-1b AC23 "도움말 다시 보기": 본 말풍선 기록을 지우고 대시보드에서 따라가는 도움말부터 다시 (닉네임 메뉴·모바일 서랍이 함께 쓴다).
// 이미 대시보드에 있어도 CoachHost가 useCoachMarks.epoch를 보고 다시 찾는다.
import { useRouter } from 'vue-router'
import { useCoachMarks } from './useCoachMarks'
import { useGuideTour } from './useGuideTour'

export function useCoachRestart() {
  const router = useRouter()
  const coach = useCoachMarks()
  const guide = useGuideTour()
  return async function restartCoach() {
    // 보던 것이 있으면 처음부터. 기록을 지우면 CoachHost가 바로 시작하므로 그보다 먼저 끝낸다
    guide.finish()
    try {
      await coach.restart()
    } catch {
      // 지우지 못하면 그대로 둔다 (다시 누르면 된다)
      return
    }
    await router.push({ name: 'dashboard' })
  }
}
