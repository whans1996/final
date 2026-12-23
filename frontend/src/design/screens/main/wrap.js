// 코드 줄을 창 폭(lim 글자)에 맞춰 나눈다. 한글처럼 넓은 글자는 1.62칸으로 센다
export const wid = (q) => [...q].reduce((a, ch) => a + (ch > '\u2E80' ? 1.62 : 1), 0)

export const wrap = (rows, lim) =>
  rows.flatMap(([n, s]) => {
    const out = []
    let r = s
    // 들여쓰기가 창 절반을 넘으면 줄여야 다음 줄에 글자가 들어갈 자리가 남는다
    const pad = Math.max(0, Math.min(s.match(/^ */)[0].length + 4, Math.floor(lim / 2)))
    let first = true
    while (wid(r) > lim && r.length > pad + 1) {
      let max = r.length
      // 폭이 0 이하면 한 글자도 안 맞으므로 0에서 멈춘다
      while (max > 0 && wid(r.slice(0, max)) > lim) max--
      let k = -1
      for (let i = max; i > max * 0.45; i--)
        if (' (,.'.includes(r[i])) {
          k = ' .'.includes(r[i]) ? i : i + 1
          break
        }
      // 매번 들여쓰기보다 많이 잘라야 줄이 짧아진다
      if (k <= pad) k = Math.max(max, pad + 1)
      out.push([first ? n : '', r.slice(0, k), n])
      r = ' '.repeat(pad) + r.slice(k).trimStart()
      first = false
    }
    out.push([first ? n : '', r, n])
    return out
  })
