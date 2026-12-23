// 랜딩의 가입 버튼이 모두 쓰는 주소 (LP-1 AC3·AC10·AC12). 가입하면 SignupView가 redirect로 분석 요청(SC-05)에 보낸다
export const SIGNUP_TO = '/signup?redirect=/analyses/new'

/**
 * AU-1 AC64: 초대제 안내 한 줄. 랜딩 "무료로 시작하기" 아래와 가입 화면 초대 코드 칸이 같은 말을 쓴다.
 * 기본은 누구나 가입이라, 서버가 초대 코드를 요구하도록 켰을 때만 보인다 (WP-3)
 */
export const INVITE_NOTE = '지금은 초대 코드로 가입해요. 코드는 팀장·강사에게 받아요.'
