// 켜고 끄는 스위치 모양 (UX-17 시안). <input type="checkbox" role="switch" :class="SWITCH_CLASS">에 쓴다.
// 색(파랑)과 함께 동그라미 자리로도 켜짐을 알린다.
export const SWITCH_CLASS =
  "relative h-7.5 w-13 shrink-0 cursor-pointer appearance-none rounded-full bg-border-input transition-colors after:absolute after:top-1 after:left-1 after:size-5.5 after:rounded-full after:bg-on-solid after:transition-[left] after:content-[''] checked:bg-primary checked:after:left-6.5 focus-visible:outline-3 focus-visible:outline-offset-2 focus-visible:outline-primary disabled:cursor-not-allowed disabled:opacity-50 motion-reduce:after:transition-none"
