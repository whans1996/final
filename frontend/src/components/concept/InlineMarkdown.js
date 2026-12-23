// 한 줄 글(카드 요약 등)의 인라인 Markdown(`코드`·**굵게**)만 그린다 (ST-1).
// 카드 요약 절반쯤에 `@Transactional` 같은 백틱이 있어 그대로 보이던 것을 코드 글꼴로 바꾼다.
// 감싸는 요소 없이 노드만 돌려주므로 <p>·<span>·line-clamp 안에 그대로 넣는다. v-html을 쓰지 않는다.
import { h } from 'vue'
import { renderInline } from './markdown'

export const INLINE_CODE_CLASS =
  'rounded-[6px] bg-code-bg px-1.5 py-0.5 box-decoration-clone text-[0.92em] text-code-text'

/** 인라인 토큰(text·code·strong) 하나를 VNode나 문자열(텍스트 노드)로 */
export function renderInlineToken(token) {
  if (token.type === 'code') return h('code', { class: INLINE_CODE_CLASS }, token.text)
  if (token.type === 'strong') return h('strong', token.children.map(renderInlineToken))
  return token.text
}

export default function InlineMarkdown(props) {
  return renderInline(props.source ?? '').map(renderInlineToken)
}

InlineMarkdown.props = { source: { type: String, default: '' } }
