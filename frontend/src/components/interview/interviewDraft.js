/**
 * 보내지 않은 면접 답 초안 (UC-5 P1). 질문별로 sessionStorage `vibenote.interviewDraft.{질문 id}`에 `{ text, followUp, voice }`로 둔다.
 * 답 칸(InterviewAnswerBox)이 읽고 쓰고, 리허설(RehearsalMode)은 보내지 않고 넘어간 답을 같은 자리에 남긴다.
 * `followUp`은 꼬리 질문에 답하던 맥락 `{ of: 원래 답 id, question, no? }`이고, `no`는 저장한 꼬리 질문의 번호다.
 */
export const interviewDraftKey = (questionId) => `vibenote.interviewDraft.${questionId}`

/** 저장한 초안. 글이 없거나 깨졌으면 null */
export function readInterviewDraft(questionId) {
  try {
    const saved = JSON.parse(sessionStorage.getItem(interviewDraftKey(questionId)) ?? 'null')
    return typeof saved?.text === 'string' && saved.text.trim() ? saved : null
  } catch {
    return null
  }
}

/** 글이 비었으면 지운다 */
export function writeInterviewDraft(questionId, draft) {
  try {
    if (draft.text.trim())
      sessionStorage.setItem(interviewDraftKey(questionId), JSON.stringify(draft))
    else sessionStorage.removeItem(interviewDraftKey(questionId))
  } catch {
    // 저장소를 못 쓰면(사생활 보호 모드 등) 화면 안에서만 둔다
  }
}

/** 초안에 글을 더한다. 카드에 쓰던 글이 있으면 덮어쓰지 않고 아래에 붙인다 */
export function appendInterviewDraft(questionId, text, followUp = null) {
  const before = readInterviewDraft(questionId)
  if (!before) {
    writeInterviewDraft(questionId, { text, followUp })
    return
  }
  if (before.text.includes(text)) return
  const sameContext = (before.followUp?.question ?? null) === (followUp?.question ?? null)
  const label = sameContext ? '' : `[${followUp ? `꼬리 질문: ${followUp.question}` : '내 답'}]\n`
  writeInterviewDraft(questionId, { ...before, text: `${before.text}\n\n${label}${text}` })
}
