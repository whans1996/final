// 음성으로 답하기: 동의 → 녹음 → 받아쓰기에 넘길 조각
import { onBeforeUnmount, ref } from 'vue'
import { askConfirm } from '@/composables/useConfirmDialog'

export function useRecorder({ onBlob, onError }) {
  const recording = ref(false)
  const seconds = ref(0)
  let recorder = null
  let ticker = null
  let consented = false
  let alive = true
  let asking = false
  let dropped = 0

  function stop() {
    clearInterval(ticker)
    if (recorder?.state === 'recording') recorder.stop()
  }

  /** 녹음을 버린다 (다른 질문으로 옮길 때). onBlob을 부르지 않는다 */
  function cancel() {
    dropped += 1
    stop()
  }

  async function start() {
    if (asking || recorder?.state === 'recording') return
    asking = true
    try {
      await record()
    } finally {
      asking = false
    }
  }

  async function record() {
    const turn = dropped
    if (!consented) {
      consented = await askConfirm(
        '녹음하기 전에 확인해 주세요. 음성은 받아쓰기를 위해 OpenAI로 보내져요. 왜이코드 서버에는 음성을 저장하지 않고 받아쓴 글만 저장해요. OpenAI는 자체 정책에 따라 남용 감시를 위해 최대 30일 보관할 수 있어요.',
        { confirmLabel: '동의하고 녹음', danger: false },
      )
      if (!consented) return
    }
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true })
      // 권한 창이 떠 있는 동안 화면을 떠났으면 켜지 않는다
      if (!alive || turn !== dropped) {
        stream.getTracks().forEach((track) => track.stop())
        return
      }
      const chunks = []
      recorder = new MediaRecorder(stream)
      recorder.ondataavailable = (event) => chunks.push(event.data)
      recorder.onstop = () => {
        stream.getTracks().forEach((track) => track.stop())
        recording.value = false
        if (alive && turn === dropped)
          onBlob(new Blob(chunks, { type: recorder.mimeType }), Math.max(0.1, seconds.value))
      }
      recorder.start()
      recording.value = true
      seconds.value = 0
      ticker = setInterval(() => {
        seconds.value += 1
        if (seconds.value >= 179) stop()
      }, 1000)
    } catch {
      onError('마이크를 쓸 수 없어요. 글로 답해 주세요')
    }
  }

  onBeforeUnmount(() => {
    alive = false
    stop()
  })

  return { recording, seconds, start, stop, cancel }
}
