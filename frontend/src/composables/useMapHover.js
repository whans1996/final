// UX-7 AC48: 코드 지도 탭의 해설(프로젝트 요약·읽는 순서)에서 파일 이름에 마우스·포커스를 두면
// 같은 탭의 공부용 지도가 그 노드를 밝힌다. 분석 상세는 한 번에 하나라 모듈 하나의 ref를 함께 쓴다.
import { ref } from 'vue'

const hoveredFileId = ref(null)

export function useMapHover() {
  return {
    hoveredFileId,
    hoverFile(id) {
      hoveredFileId.value = id ?? null
    },
    clearHover() {
      hoveredFileId.value = null
    },
  }
}
