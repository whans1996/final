// scripts/demo.mjs 인자 (V-3 AC4·AC15). 화면을 열지 않는 순수 함수라 하네스 테스트가 그대로 부른다.
//   --ci            headless로 장면 1~6을 검사 (V-3)
//   --demo          headed·PageDown 장면 넘김 시연 (WP-14에서 만든다)
//   --scene <n>     장면 하나만 (앞 장면이 만드는 상태는 준비 단계로 만든다)
//   --base <url>    FE 주소 (기본: 이 작업 트리의 FE 포트, 메인 5173)
//   --api <url>     BE 주소 (기본: 이 작업 트리의 BE 포트, 메인 8080)

/** @returns {{ mode: 'ci'|'demo'|null, scene: number|null, base: string, api: string, help: boolean, error: string|null }} */
export function parseDemoArgs(argv, ports = { fe: 5173, be: 8080 }) {
  const out = {
    mode: null,
    scene: null,
    base: `http://localhost:${ports.fe}`,
    api: `http://localhost:${ports.be}`,
    help: false,
    error: null,
  };
  for (let i = 0; i < argv.length; i++) {
    const [flag, inline] = argv[i].split(/=(.*)/s, 2);
    const value = () => (inline !== undefined ? inline : argv[++i]);
    if (flag === '--ci' || flag === '--demo') {
      const mode = flag.slice(2);
      if (out.mode && out.mode !== mode) out.error = '--ci와 --demo는 함께 쓸 수 없습니다';
      out.mode = mode;
    } else if (flag === '--scene') {
      const n = Number(value());
      if (!Number.isInteger(n) || n < 1 || n > 6) out.error = '--scene은 1~6입니다';
      else out.scene = n;
    } else if (flag === '--base' || flag === '--api') {
      const v = value();
      if (!/^https?:\/\//.test(v || '')) out.error = `${flag}에는 http(s) 주소를 줍니다`;
      else out[flag.slice(2)] = v.replace(/\/+$/, '');
    } else if (flag === '--help' || flag === '-h') {
      out.help = true;
    } else {
      out.error = `알 수 없는 인자: ${argv[i]}`;
    }
  }
  if (!out.mode && !out.help && !out.error) out.error = '--ci(검사) 또는 --demo(시연)를 줍니다';
  return out;
}

export const USAGE = `사용법: node scripts/demo.mjs --ci [--scene <1~6>] [--base <FE 주소>] [--api <BE 주소>]
  사전 조건: BE를 local,demo 프로필(mock LLM, demo 전용 DB)로, FE dev 서버를 띄운다 (docs/환경설정.md "E2E 스모크")
  --demo(시연, PageDown)는 WP-14에서 만든다`;
