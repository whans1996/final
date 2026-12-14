// UC-4 M8 코드 지도 "확인하지 못한 연결"에서 생성 코드 때문에 못 찾은 것을 따로 묶는다 (순수 함수).
// 생성 코드: 파일 경로에 generated·/build/·/target/이 들었거나, 찾지 못한 대상이 GraphQL 생성 코드(DgsConstants, types.*)인 것.
// 사용자가 고칠 수 있는 연결이 잡음에 묻히지 않게 하려는 것이라 판정은 보수적으로(확실한 패턴만) 한다.

const GENERATED_PATH = /(^|\/)(generated|build|target)\//i
// types.X는 BE가 detail로 주는 전체 패키지 이름(io.spring.graphql.types.Article)도 받는다 (Codex #497).
// 저장소에서 못 찾은 types 패키지 타입은 DGS 코드 생성 결과일 가능성이 높다
const GENERATED_DETAIL = /\bDgsConstants\b|(^|[\s(<,.])types\.[A-Z]/

/** 생성 코드 때문에 확인하지 못한 연결인가 */
export function isGeneratedUnresolved(item, path = '') {
  return GENERATED_PATH.test(path ?? '') || GENERATED_DETAIL.test(item?.detail ?? '')
}

/**
 * @param {{ fileId: number, line: number, reason: string, detail?: string }[]} items
 * @param {(fileId: number) => string | undefined} pathOf 파일 경로 찾기
 * @returns {{ generated: object[], others: object[] }} 순서는 그대로
 */
export function splitGenerated(items = [], pathOf = () => '') {
  const generated = []
  const others = []
  for (const item of items) {
    ;(isGeneratedUnresolved(item, pathOf(item.fileId)) ? generated : others).push(item)
  }
  return { generated, others }
}
