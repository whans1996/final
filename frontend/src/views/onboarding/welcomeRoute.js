// FR-1b AC17·AC18 막 가입한 회원이 갈 곳: 3질문(/welcome). 가입 전에 가던 곳(redirect)은 3질문을 마친 뒤 가도록 넘긴다.
import { redirectTarget } from '@/router'

/** @param {Record<string, any>} query 가입·로그인 화면의 쿼리 */
export function welcomeRoute(query) {
  return typeof query?.redirect === 'string'
    ? { name: 'welcome', query: { redirect: redirectTarget(query) } }
    : { name: 'welcome' }
}
