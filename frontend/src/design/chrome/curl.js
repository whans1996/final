// 물음표는 말린 길이다. 로고의 획을 각도의 나열로 바꿔 두면, 각도를 0으로 줄이는 것만으로 풀려서 길이 된다.
// (12-23 시안 두 번째 판의 CURL 그대로)
const M = 60
const C = [
  [24, 38, 24, 18, 40, 6, 60, 6],
  [60, 6, 80, 6, 94, 20, 94, 37],
  [94, 37, 94, 54, 80, 58, 70, 64],
  [70, 64, 62, 69, 60, 74, 60, 84],
  [60, 84, 60, 90, 60, 94, 60, 98],
  [60, 98, 60, 106, 64, 110, 72, 110],
  [72, 110, 95, 110, 115, 110, 138, 110],
]

const P = []
C.forEach((c) => {
  for (let i = 0; i < 40; i++) {
    const t = i / 40
    const u = 1 - t
    P.push(
      [0, 1].map(
        (k) =>
          u * u * u * c[k] +
          3 * u * u * t * c[k + 2] +
          3 * u * t * t * c[k + 4] +
          t * t * t * c[k + 6],
      ),
    )
  }
})
P.push([138, 110])

const L = [0]
for (let i = 1; i < P.length; i++) {
  L.push(L[i - 1] + Math.hypot(P[i][0] - P[i - 1][0], P[i][1] - P[i - 1][1]))
}
const T = L[L.length - 1]

const A = []
let j = 1
let a0 = -Math.PI / 2
for (let s = 0; s < M; s++) {
  while (L[j] < ((s + 0.5) / M) * T) j++
  let a = Math.atan2(P[j][1] - P[j - 1][1], P[j][0] - P[j - 1][0])
  while (a - a0 > Math.PI) a -= 2 * Math.PI
  while (a - a0 < -Math.PI) a += 2 * Math.PI
  A.push((a0 = a))
}

const d = (points) => 'M' + points.map((q) => q[0].toFixed(1) + ' ' + q[1].toFixed(1)).join('L')

// c 1 = 물음표, 0 = 곧은 길. (x, y)는 다음 역, D는 앞 역까지 거리, k는 크기. [파란 고리, 주황 밑동]
export function curlAt(c, x, y, D, k) {
  const ds = (T * k + (D - T * k) * Math.pow(1 - c, 2.6)) / M
  const p = [[x, y]]
  for (let i = M - 1; i >= 0; i--) {
    p.unshift([p[0][0] - ds * Math.cos(A[i] * c), p[0][1] - ds * Math.sin(A[i] * c)])
  }
  const n = Math.round(M * 0.7)
  return [d(p.slice(0, n + 1)), d(p.slice(n))]
}

// 첫 화면의 큰 물음표: 밑동(x, y)에 서 있고, 당기면 손이 있는 쪽(th)으로 펴진다
const N = Math.round(M * 0.6)
export function curlUp(c, x, y, k, th = Math.PI / 2) {
  const ds = (T * k) / M
  const b = Math.PI / 2 + (th - Math.PI / 2) * (1 - c)
  const p = [[x, y]]
  for (let i = N - 1; i >= 0; i--) {
    const a = b + (A[i] - Math.PI / 2) * c
    p.unshift([p[0][0] - ds * Math.cos(a), p[0][1] - ds * Math.sin(a)])
  }
  return d(p)
}
export const CURL_UP_LENGTH = (T * N) / M
