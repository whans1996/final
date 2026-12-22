// 시안(12-23) 화면들이 같이 쓰는 작은 조각

/** 정거장 n개짜리 노선. done까지 지나옴(주황), done번째가 지금(잉크 테두리) */
export function road(n, done) {
  return Array.from({ length: n }, (_, i) => ({
    l: i ? '1 1 0' : '0 0 0',
    lc: i < done ? '#FF5C1A' : '#C0CDCF',
    bg: i < done ? '#FF5C1A' : '#fff',
    bd: i < done ? '#FF5C1A' : i === done ? '#10262E' : '#C0CDCF',
  }))
}
