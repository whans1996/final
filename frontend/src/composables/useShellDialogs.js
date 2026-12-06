// 셸 대화상자 열림 상태 (WP-12b AC9·AC12). 명령창·단축키 도움말은 App.vue가 셸 밖에 한 번 마운트하고(랜딩에서도 동작),
// 헤더 버튼·명령창 "단축키 보기"·도움말 화면 링크는 여기 함수로 연다
import { ref } from 'vue'

export const paletteOpen = ref(false)
export const hotkeyHelpOpen = ref(false)

export function openPalette() {
  hotkeyHelpOpen.value = false
  paletteOpen.value = true
}

export function openHotkeyHelp() {
  paletteOpen.value = false
  hotkeyHelpOpen.value = true
}
