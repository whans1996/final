/**
 * 제출 전 퀴즈 답을 sessionStorage에 둔다. "한 문항씩"(QuizOneByOne)과 "한 번에 보기"(QuizView)가 같은 키를 써서
 * 풀이 화면을 바꿔도 이어 푼다 (강사 리뷰 16). 같은 브라우저를 다른 계정이 쓰면 섞이지 않게 회원 id로 나누고,
 * `scope`는 흐름 확인 문항처럼 따로 둘 묶음이다.
 *
 * 상태는 `{ answers, confident }`(문항 id → 저장된 선택지 위치 / 확신)이고, 한 문항씩은 `index`·`onlyIds`를 더 둔다.
 */
export function quizDraft(userId, quizId, scope = '') {
  const key = `vibenote.quiz.${userId ?? 0}.${quizId}${scope ? `.${scope}` : ''}`

  function clear() {
    try {
      sessionStorage.removeItem(key)
    } catch {
      // 무시
    }
  }

  return {
    /** 고른 답이 하나도 없으면 지운다 */
    save(state) {
      if (Object.keys(state.answers).length === 0) {
        clear()
        return
      }
      try {
        sessionStorage.setItem(key, JSON.stringify(state))
      } catch {
        // 저장소를 못 쓰면 보존만 빠진다
      }
    },
    /** 지금 퀴즈에 있는 문항(`questionIds`)의 답만 남겨 돌려준다. 없거나 깨졌으면 null */
    load(questionIds) {
      try {
        const saved = JSON.parse(sessionStorage.getItem(key) ?? 'null')
        if (!saved) return null
        const ids = new Set(questionIds)
        const keep = (map) =>
          Object.fromEntries(Object.entries(map ?? {}).filter(([id]) => ids.has(Number(id))))
        return { ...saved, answers: keep(saved.answers), confident: keep(saved.confident) }
      } catch {
        return null
      }
    },
    clear,
  }
}

/** 제출이 QUIZ_400으로 막혀 문항을 다시 불러온 뒤의 안내 (한 문항씩 풀기) */
export const QUIZ_RELOADED =
  '푸는 사이 문항이 바뀌어 다시 불러왔어요. 고른 답은 그대로 두었으니 확인하고 이어서 제출해 주세요.'

/** 풀던 답이 있는 채 떠날 때의 확인창 문구 (두 풀이 화면 공용). 답은 위 초안으로 남으므로 "없어진다"고 하지 않는다 */
export const LEAVE_QUIZ = Object.freeze({
  title: '푼 답이 사라질 수 있어요',
  message: '제출하지 않고 떠나면 고른 답은 이 브라우저 탭에만 잠시 남아요.',
  confirmLabel: '떠나기',
  cancelLabel: '머물기',
  initialFocus: 'cancel',
})
