// UX-17 AC34 따라가는 도움말: 코드 한 벌이 "내 지식"이 되기까지의 길 하나를 실제 화면을 옮겨 다니며 보여 준다.
// 글은 화면마다 두 문장 안에서 "무엇을 하는 곳인지"와 "무엇을 누르는지"만 적는다.
import { roomLink } from '@/utils/codeLink'

const unitStep = (ctx, stage) =>
  ctx.own
    ? {
        name: 'analysis-learn-unit',
        params: { id: String(ctx.analysisId), unitId: String(ctx.unitId) },
        query: { stage },
      }
    : { path: '/try', query: { analysis: ctx.analysisId, unit: ctx.unitId, stage } }

/**
 * @param {{ member: boolean, own: boolean, analysisId: number|null, unitId: number|null }} ctx
 *   own: 내 분석으로 보여 주는가 (아니면 공개 샘플)
 * @returns {{ key: string, to: object|string, target: string, title: string, text: string }[]}
 */
export function guideSteps(ctx) {
  const steps = []
  if (ctx.member) {
    steps.push(
      {
        key: 'today',
        to: { name: 'dashboard' },
        target:
          '[data-section="choose-project"], [data-section="continue-card"], [data-section="today-panel"]',
        title: '매일 여기서 시작해요',
        text: '공부할 프로젝트를 고르면 지금 할 일이 하나만 나와요. 그 버튼만 따라가면 돼요.',
      },
      {
        key: 'request',
        to: { name: 'analysis-new' },
        target: '[data-section="request-input"], #main form',
        title: '내 코드를 넣어요',
        text: 'GitHub 저장소 주소를 붙여 넣거나 ZIP을 올리면 AI가 코드를 읽고 길을 그려요.',
      },
    )
  }
  if (ctx.analysisId != null) {
    steps.push(
      {
        key: 'overview',
        to: roomLink(ctx.analysisId),
        target: '[data-section="top-flows"], [data-section="overview-room"]',
        title: '한눈에: 어떤 프로젝트인지 봐요',
        text: '무엇을 하는 프로젝트인지 한 줄로 보고, 대표 흐름 가운데 하나를 골라요.',
      },
      {
        key: 'map',
        to: { name: 'analysis-map', params: { id: String(ctx.analysisId) } },
        target: '[data-section="feature-chips"], [data-coach="map-room"]',
        title: '지도: 기능이 지나는 길을 봐요',
        text: '기능을 고르면 화면에서 DB까지 어떤 파일을 지나는지 이어서 보여 줘요. 파일을 누르면 코드가 열려요.',
      },
    )
  }
  if (ctx.unitId != null) {
    steps.push(
      {
        key: 'read',
        to: unitStep(ctx, 'read'),
        target: '[data-role="step-code"], [data-stage-panel]',
        title: '1단계 읽기: 코드를 한 줄씩 따라가요',
        text: '설명과 그 설명이 가리키는 줄이 함께 보여요. "왜?"를 누르면 이렇게 짠 까닭이 펼쳐져요.',
      },
      {
        key: 'check',
        to: unitStep(ctx, 'check'),
        target: '[data-stage-panel]',
        title: '2단계 확인: 이해했는지 풀어 봐요',
        text: '방금 읽은 코드로 만든 문제예요. 틀린 문제는 복습에 다시 나와요.',
      },
      {
        key: 'explain',
        to: unitStep(ctx, 'explain'),
        target: '[data-stage-panel]',
        title: '3단계 내 말로: 쓰거나 말해 봐요',
        text: '흐름을 내 말로 설명하면 AI가 맞은 곳과 빠진 곳을 짚어 줘요.',
      },
      {
        key: 'interview',
        to: unitStep(ctx, 'interview'),
        target: '[data-stage-panel]',
        title: '4단계 면접: 질문에 답해요',
        text: '내 코드로 만든 면접 질문이에요. 글이나 음성으로 답하면 근거 줄과 함께 피드백이 와요.',
      },
    )
  }
  if (ctx.member) {
    steps.push({
      key: 'review',
      to: '/review',
      target: '[data-coach="review-today"]',
      title: '복습: 잊을 때쯤 다시 만나요',
      text: '배운 개념과 틀린 문제가 날짜에 맞춰 나와요. 매일 몇 장이면 충분해요.',
    })
  }
  return steps
}
