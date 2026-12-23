<template>
  <div class="wc" style="display: contents">
    <div
      :ref="d.root"
      @keydown="d.onKey($event)"
      style="
        position: relative;
        height: 100vh;
        min-height: 620px;
        overflow: hidden;
        background: #edf2f1;
        color: #10262e;
        font-family: 'Noto Sans KR Variable', 'Apple SD Gothic Neo', sans-serif;
        font-size: 16px;
        line-height: 1.5;
      "
    >
      <div
        v-if="!ready"
        style="
          position: absolute;
          inset: 64px 0 0 0;
          z-index: 4;
          background: #edf2f1;
          display: flex;
          flex-direction: column;
          align-items: center;
          justify-content: center;
          gap: 16px;
          padding: 24px 24px 24px 120px;
        "
      >
        <template v-if="data.error">
          <p class="er" role="alert">{{ data.error }}</p>
          <button type="button" class="b wt" data-action="retry" @click="load">다시 시도</button>
        </template>
        <p v-else role="status">불러오는 중</p>
      </div>
      <header
        :style="`position:absolute;inset:0 0 auto 0;height:64px;display:flex;align-items:center;gap:${d.hg}px;padding:0 ${d.padX}px;background:#fff;z-index:5`"
      >
        <RouterLink
          :to="d.home"
          aria-label="왜이코드, 처음으로"
          style="
            display: flex;
            align-items: center;
            gap: 10px;
            min-height: 44px;
            text-decoration: none;
            font-weight: 900;
            font-size: 20px;
            letter-spacing: -0.03em;
          "
          ><svg
            aria-hidden="true"
            width="32"
            height="32"
            viewBox="8 -8 156 132"
            fill="none"
            stroke-width="20"
            stroke-linecap="round"
            stroke-linejoin="round"
          >
            <path
              d="M24 38C24 18 40 6 60 6C80 6 94 20 94 37C94 54 80 58 70 64C62 69 60 74 60 80"
              stroke="#1F46F0"
            ></path>
            <path d="M60 98Q60 110 72 110H116" stroke="#FF5C1A"></path>
            <circle cx="148" cy="110" r="12" fill="#FF5C1A"></circle></svg
          ><template v-if="d.desk"><span>왜이코드</span></template></RouterLink
        ><template v-if="d.showChip"
          ><button
            type="button"
            @click="d.toMap($event)"
            style="
              border: 0;
              background: none;
              min-height: 44px;
              padding: 0 6px;
              font-weight: 800;
              font-size: 18px;
              letter-spacing: -0.02em;
            "
          >
            {{ d.chip }}
          </button></template
        >
        <nav
          aria-label="보기"
          :data-coach="d.inMap ? 'map-room' : 'learn-room'"
          style="
            display: flex;
            gap: 2px;
            margin: 0 auto;
            background: #edf2f1;
            border-radius: 24px;
            padding: 4px;
          "
        >
          <template v-for="(g, gIndex) in d.tabs" :key="gIndex"
            ><button
              type="button"
              @click="g.go($event)"
              :data-tab="gIndex"
              :aria-current="g.cur"
              :style="`border:0;border-radius:20px;min-height:44px;padding:0 ${g.px}px;background:${g.bg};color:${g.fg};font-weight:700;font-size:${g.fs}px;white-space:nowrap`"
            >
              {{ g.t }}
            </button></template
          >
        </nav>
        <div style="display: flex; gap: 8px; align-items: center">
          <template v-if="d.showLv"
            ><button
              type="button"
              @click="d.setLevel($event)"
              title="설명 수준 바꾸기"
              style="
                border: 0;
                background: #edf2f1;
                border-radius: 22px;
                min-height: 44px;
                padding: 0 18px;
                font-weight: 700;
                white-space: nowrap;
              "
            >
              {{ d.level }} 설명
            </button></template
          ><template v-if="d.member"
            ><RouterLink
              :to="L['Menu']"
              aria-label="찾기 (Ctrl K)"
              style="
                display: grid;
                place-items: center;
                width: 44px;
                height: 44px;
                flex: none;
                border-radius: 22px;
                background: #edf2f1;
              "
              ><svg
                aria-hidden="true"
                width="20"
                height="20"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="2.4"
                stroke-linecap="round"
                stroke-linejoin="round"
              >
                <path d="M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM16 16l5 5"></path></svg></RouterLink
            ><button
              type="button"
              @click="d.app.bellGo($event)"
              :aria-label="d.app.bellL"
              :aria-expanded="d.app.bell"
              style="
                border: 0;
                position: relative;
                display: grid;
                place-items: center;
                width: 44px;
                height: 44px;
                flex: none;
                border-radius: 22px;
                background: #edf2f1;
              "
            >
              <svg
                aria-hidden="true"
                width="20"
                height="20"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="2.4"
                stroke-linecap="round"
                stroke-linejoin="round"
              >
                <path d="M6 16V11a6 6 0 0 1 12 0v5l2 2H4zM10 21h4"></path></svg
              ><template v-if="d.app.unread"
                ><span
                  style="
                    position: absolute;
                    right: 9px;
                    top: 8px;
                    width: 11px;
                    height: 11px;
                    border-radius: 6px;
                    background: #ff5c1a;
                    border: 2px solid #fff;
                  "
                ></span
              ></template></button
            ><button
              type="button"
              class="wm"
              @click="d.app.menuGo($event)"
              :aria-label="`${d.app.me} 메뉴`"
              :aria-expanded="d.app.menu"
              style="
                border: 0;
                display: grid;
                place-items: center;
                width: 44px;
                height: 44px;
                flex: none;
                border-radius: 22px;
                background: #dce4ff;
                color: #14308f;
                font-weight: 800;
              "
            >
              {{ d.app.ini }}
            </button></template
          >
        </div>
      </header>
      <template v-if="d.showRail"
        ><nav
          aria-label="주 메뉴"
          style="
            position: absolute;
            left: 0;
            top: 64px;
            bottom: 0;
            width: 84px;
            background: #fff;
            display: flex;
            flex-direction: column;
            gap: 4px;
            padding: 12px 6px;
            z-index: 4;
          "
        >
          <template v-for="(r, rIndex) in d.rail" :key="rIndex"
            ><RouterLink
              :to="r.href"
              :aria-current="r.cur"
              :style="`display:flex;flex-direction:column;align-items:center;justify-content:center;gap:4px;height:68px;border-radius:14px;text-decoration:none;color:#10262E;background:${r.bg};font-size:13px;font-weight:700;white-space:nowrap`"
              ><svg
                aria-hidden="true"
                width="24"
                height="24"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="2"
                stroke-linecap="round"
                stroke-linejoin="round"
              >
                <path :d="r.d"></path></svg
              >{{ r.t }}</RouterLink
            ></template
          >
        </nav></template
      >
      <main :style="`position:absolute;left:${d.x0}px;top:64px;right:0;bottom:0`">
        <h1 class="sr">{{ d.srTitle }}</h1>
        <template v-if="d.inMap"
          ><template v-for="(b, bIndex) in d.bands" :key="bIndex"
            ><div
              :style="`position:absolute;box-sizing:border-box;left:${b.x}px;top:${b.y}px;width:${b.w}px;height:${b.h}px;border-radius:28px;background:${b.c};border:${b.bd};opacity:${d.mapO}`"
            ></div></template></template
        ><svg
          aria-hidden="true"
          :width="d.w"
          :height="d.h"
          style="position: absolute; inset: 0; pointer-events: none"
          fill="none"
          stroke-linecap="round"
          stroke-linejoin="round"
        >
          <template v-for="(l, lIndex) in d.links" :key="lIndex">
            <path :d="l.d" stroke="#A9BBBE" stroke-width="3" :opacity="l.o"></path>
          </template>
          <template v-for="(l, lIndex) in d.lines" :key="lIndex">
            <path :d="l.d" :stroke="l.c" :stroke-width="l.sw" :opacity="l.o"></path>
          </template>
          <path
            v-for="(l, lIndex) in d.qp"
            :key="`q${lIndex}`"
            :d="l.d"
            :stroke="l.s"
            :stroke-width="l.sw"
            :stroke-dasharray="l.da"
          ></path>
          <path
            v-if="d.qe"
            :d="d.qe"
            stroke="#10262E"
            stroke-width="11"
            :stroke-dasharray="`${d.fin} 2`"
            pathLength="1"
          ></path>
          <template v-if="d.inMap">
            <circle
              class="run"
              r="9"
              fill="#10262E"
              stroke="#fff"
              stroke-width="4"
              :style="`offset-path:path('${d.runD}');opacity:${d.runO}`"
            ></circle>
          </template></svg
        ><template v-if="d.inMap"
          ><template v-for="(n, nIndex) in d.lanes" :key="nIndex"
            ><div
              :style="`position:absolute;left:${n.x}px;top:${n.y}px;transform:translateX(-50%);font-size:${n.fs}px;font-weight:700;color:#4C6470;white-space:nowrap;opacity:${d.mapO}`"
            >
              {{ n.t }}
            </div></template
          ><template v-for="(f, fIndex) in d.flows" :key="fIndex"
            ><button
              type="button"
              @click="f.go($event)"
              @mouseenter="f.on($event)"
              @focus="f.on($event)"
              :aria-label="f.aria"
              :style="`position:absolute;left:${f.x}px;top:${f.y}px;transform:translateY(-50%);width:${f.w}px;min-height:60px;padding:${f.pd};border:0;border-radius:22px;background:${f.bg};text-align:left;opacity:${d.mapO};display:flex;flex-direction:column;justify-content:center;gap:4px;z-index:1`"
            >
              <span
                :style="`font-weight:800;font-size:${f.fs}px;letter-spacing:-.02em;line-height:1.2;white-space:nowrap`"
                >{{ f.t }}</span><span
                class="mono"
                :style="`display:${f.subO};font-size:12px;color:#4C6470;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;max-width:100%`"
                >{{ f.sub }}</span
              ><span style="display: flex; align-items: center; gap: 4px"
                ><template v-for="(d, dIndex) in f.dots" :key="dIndex"
                  ><span
                    :style="`width:18px;height:5px;border-radius:3px;background:${d.c}`"
                  ></span></template
                ><strong
                  aria-hidden="true"
                  style="
                    margin-left: auto;
                    font-size: 14px;
                    line-height: 8px;
                    font-weight: 900;
                    color: #1f46f0;
                  "
                  >{{ f.q }}</strong
                ></span
              >
            </button></template
          ></template
        >
        <div
          v-if="d.pull"
          aria-hidden="true"
          class="pull"
          :style="`position:absolute;left:${d.pull.x}px;top:${d.pull.y}px;width:${d.pull.w}px;height:${d.pull.h}px;z-index:3;cursor:grab;touch-action:none`"
          @pointerdown="d.grab($event)"
        ></div>
        <template v-for="(n, nIndex) in d.nodes" :key="nIndex"
          ><button
            type="button"
            @click="n.go($event)"
            :aria-label="n.aria"
            :style="`position:absolute;left:${n.x}px;top:${n.y}px;width:${n.w}px;height:${n.h}px;transform:translate(-50%,-50%);border-radius:30px;border:${n.bd};background:${n.bg};color:${n.fg};opacity:${n.o};padding:0;font-weight:700;font-size:${n.fs}px;letter-spacing:-.01em;white-space:nowrap;display:flex;align-items:center;justify-content:center`"
          >
            {{ n.t }}
          </button></template
        ><template v-for="(b, bIndex) in d.badges" :key="bIndex"
          ><span
            class="drop"
            :style="`position:absolute;left:${b.x}px;top:${b.y}px;transform:translateX(-50%);height:26px;padding:0 10px;border-radius:13px;display:grid;place-items:center;font-size:13px;font-weight:700;background:${b.bg};color:${b.fg};white-space:nowrap`"
            >{{ b.t }}</span
          ></template
        ><template v-for="(n, nIndex) in d.names" :key="nIndex"
          ><div
            :style="`position:absolute;left:${n.x}px;top:${n.y}px;transform:translateX(${n.tx});font-size:15px;font-weight:${n.fw};color:${n.c};opacity:${n.o};white-space:nowrap`"
          >
            {{ n.t }}
          </div></template
        ><svg
          aria-hidden="true"
          :width="d.w"
          :height="d.h"
          style="position: absolute; inset: 0; pointer-events: none; z-index: 2"
        >
          <circle
            :cx="d.dotX"
            :cy="d.dotY"
            r="14"
            :fill="d.dotC"
            stroke="#fff"
            stroke-width="5"
            :opacity="d.dotO"
          ></circle></svg
        ><template v-if="d.peek"
          ><section
            class="drop"
            :aria-label="d.peekT"
            :style="`position:absolute;left:${d.peekX}px;top:${d.peekY}px;width:320px;background:#fff;border-radius:22px;padding:20px;box-shadow:0 18px 44px -14px rgba(16,38,46,.38);z-index:3`"
          >
            <p style="margin: 0; font-size: 14px; font-weight: 700; color: #4c6470">
              {{ d.peekL }}
            </p>
            <h2 style="margin: 0 0 6px; font-size: 20px; font-weight: 800; letter-spacing: -0.02em">
              {{ d.peekT }}
            </h2>
            <p style="margin: 0 0 10px; font-size: 17px">{{ d.peekD }}</p>
            <p style="margin: 0 0 6px; font-size: 15px">
              <strong>이 파일이 부르는 곳</strong><br />{{ d.peekA }}
            </p>
            <p style="margin: 0 0 16px; font-size: 15px">
              <strong>이 파일을 부르는 곳</strong><br />{{ d.peekB }}
            </p>
            <div style="display: flex; gap: 8px">
              <button
                type="button"
                class="b"
                @click="d.closePeek($event)"
                style="flex: 1; padding: 0 12px"
              >
                닫기</button
              ><button
                type="button"
                class="b"
                @click="d.peekCode($event)"
                style="flex: 1; padding: 0 12px"
              >
                코드 보기</button
              ><template v-if="d.peekCan"
                ><button
                  type="button"
                  class="b or"
                  @click="d.peekGo($event)"
                  style="flex: 1; padding: 0 12px"
                >
                  배우기
                </button></template
              >
            </div>
          </section></template
        ><template v-if="d.mapFoot"
          ><div
            :style="`position:absolute;left:${d.gut}px;right:${d.gut}px;bottom:${d.footB}px;display:flex;flex-wrap:wrap;align-items:center;gap:12px 24px;opacity:${d.mapO}`"
          >
            <template v-if="d.running"
              ><p
                role="status"
                style="
                  margin: 0;
                  display: flex;
                  flex-wrap: wrap;
                  align-items: center;
                  gap: 4px 14px;
                  min-width: 0;
                  min-height: 58px;
                "
              >
                <strong
                  :style="`font-size:${d.runFs}px;line-height:1.2;font-weight:900;letter-spacing:-.04em`"
                  >{{ d.runMsg }}</strong><span
                  style="font-size: 14px; font-weight: 700; color: #4c6470"
                  >실제 실행 아님</span
                >
              </p></template
            ><template v-if="d.still"
              ><p style="margin: 0; display: flex; align-items: baseline; gap: 12px">
                <strong
                  :style="`font-size:${d.bigFs}px;line-height:1;font-weight:900;letter-spacing:-.04em`"
                  >{{ d.scoreN }}</strong><span style="font-size: 17px; font-weight: 700">{{
                  d.scoreT
                }}</span>
              </p></template
            >
            <div
              role="group"
              aria-label="지도에 겹쳐 볼 것"
              style="display: flex; gap: 4px; background: #fff; border-radius: 26px; padding: 4px"
            >
              <template v-for="(g, gIndex) in d.seg" :key="gIndex"
                ><button
                  type="button"
                  @click="g.go($event)"
                  :aria-pressed="g.on"
                  :style="`border:0;border-radius:22px;min-height:44px;padding:0 18px;font-weight:700;background:${g.bg};color:${g.fg};white-space:nowrap`"
                >
                  {{ g.t }}
                </button></template
              >
            </div>
            <button
              type="button"
              class="b ik"
              @click="d.play($event)"
              data-action="replay"
              :style="`margin-left:auto;flex:${d.btnFlex}`"
            >
              <svg
                aria-hidden="true"
                width="20"
                height="20"
                viewBox="0 0 24 24"
                :fill="d.playF"
                stroke="currentColor"
                stroke-width="2.6"
                stroke-linecap="round"
                stroke-linejoin="round"
              >
                <path :d="d.playD"></path></svg
              >{{ d.playT }}</button
            ><button
              type="button"
              class="b or"
              @click="d.start($event)"
              :style="`flex:${d.ctaFlex};min-height:64px;padding:0 32px;font-size:19px`"
            >
              {{ d.startT
              }}<svg
                aria-hidden="true"
                width="24"
                height="24"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="3"
                stroke-linecap="round"
                stroke-linejoin="round"
              >
                <path d="M4 12H20M14 6l6 6-6 6"></path>
              </svg>
            </button></div></template
        ><template v-if="d.ending"
          ><section
            aria-label="기능을 마쳤어요"
            class="drop"
            :style="`position:absolute;left:${d.gut}px;right:${d.gut}px;bottom:${d.footB}px;background:#fff;border-radius:28px;padding:${d.endPad};display:flex;flex-wrap:wrap;align-items:center;gap:12px 20px`"
          >
            <div style="flex: 1 1 300px; min-width: 0">
              <h2 :style="`margin:0;font-size:${d.endFs}px;font-weight:900;letter-spacing:-.04em`">
                {{ d.endT }}
              </h2>
              <p style="margin: 4px 0 0; color: #4c6470">{{ d.endMine }}</p>
            </div>
            <button type="button" class="b" @click="d.allQ($event)" :style="`flex:${d.btnFlex}`">
              모든 면접 질문 보기</button
            ><button
              type="button"
              class="b or"
              @click="d.endGo($event)"
              :style="`flex:${d.ctaFlex};min-width:0;max-width:100%;box-sizing:border-box;min-height:62px;padding:0 ${d.npx}px;font-size:${d.nfs}px`"
            >
              {{ d.endNext
              }}<svg
                aria-hidden="true"
                width="24"
                height="24"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="3"
                stroke-linecap="round"
                stroke-linejoin="round"
              >
                <path d="M4 12H20M14 6l6 6-6 6"></path>
              </svg>
            </button></section></template
        ><template v-if="d.showCode"
          ><section
            aria-label="코드"
            :style="`position:absolute;left:${d.cx}px;top:${d.cy}px;width:${d.cw}px;height:${d.ch}px;background:#10262E;color:#E9F0F1;border-radius:22px;overflow:hidden;opacity:${d.paneO}`"
          >
            <p
              class="mono"
              :style="`margin:0;height:${d.off}px;padding:0 20px 0 ${d.codePad}px;display:flex;align-items:center;gap:12px;font-size:14px;color:#C4D2D6`"
            >
              <span>{{ d.file }}</span><span style="flex: 1; color: #8fa5ad; white-space: nowrap">{{
                d.range
              }}</span
              ><span
                style="
                  display: inline-flex;
                  align-items: center;
                  gap: 6px;
                  height: 28px;
                  padding: 0 11px;
                  border-radius: 14px;
                  font-size: 14px;
                  font-weight: 700;
                  white-space: nowrap;
                  background: #24424d;
                  font-family: 'Noto Sans KR Variable', sans-serif;
                "
                ><svg
                  aria-hidden="true"
                  width="14"
                  height="14"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="3.4"
                  stroke-linecap="round"
                  stroke-linejoin="round"
                >
                  <path d="M4 12l6 6L20 6"></path></svg
                ><template v-if="d.wide">코드에서 확인</template></span
              >
            </p>
            <div
              data-scroll
              tabindex="0"
              aria-label="코드 줄"
              :style="`overflow-x:auto;overflow-y:${d.ovy};height:${d.codeH}px`"
            >
              <div style="min-width: max-content">
                <template v-for="(c, cIndex) in d.code" :key="cIndex"
                  ><div
                    class="mono"
                    :style="`display:flex;align-items:center;height:${d.rowH}px;padding:0 20px 0 ${d.codePad}px;font-size:${d.codeFs}px;white-space:pre;opacity:${c.o}`"
                  >
                    <span style="width: 46px; color: #8fa5ad">{{ c.n }}</span><template
                      v-for="(k, kIndex) in c.tk"
                      :key="kIndex"
                      ><span :style="`color:${k.c}`">{{ k.t }}</span></template
                    >
                  </div></template
                >
              </div>
            </div>
          </section>
          <svg
            aria-hidden="true"
            :width="d.w"
            :height="d.h"
            :style="`position:absolute;inset:0;pointer-events:none;opacity:${d.plugO}`"
            fill="none"
            stroke="#FF5C1A"
            stroke-width="7"
            stroke-linecap="round"
            stroke-linejoin="round"
          >
            <path :d="d.plug"></path>
            <path :d="d.tip"></path>
            <path
              :d="d.guess"
              :stroke="d.guessC"
              :opacity="d.guessO"
              :pathLength="d.guessLen"
              :stroke-dasharray="d.guessDash"
              :stroke-dashoffset="d.guessOff"
            ></path></svg></template
        ><template v-if="d.isRead"
          ><section
            aria-live="polite"
            :style="`position:absolute;left:${d.rx}px;top:${d.ry}px;width:${d.rw}px;max-height:${d.rh}px;overflow:auto;opacity:${d.paneO}`"
          >
            <h2
              :style="`margin:0;font-size:${d.sayFs}px;line-height:1.32;font-weight:800;letter-spacing:-.04em;text-wrap:balance`"
            >
              {{ d.say }}
            </h2>
            <p style="margin: 10px 0 0; display: flex; gap: 8px; align-items: center">
              <span class="ai">AI 설명</span>
              <span v-if="d.unsure" class="t" data-badge="guess">추정</span>
            </p>
            <div v-if="d.table" class="legacy" style="margin-top: 10px">
              <TableNote :table="d.table" />
            </div>
            <template v-if="d.whyOn"
              ><div
                class="drop"
                style="position: relative; margin-top: 24px; padding: 0 0 4px 42px"
              >
                <svg
                  aria-hidden="true"
                  width="20"
                  height="100%"
                  style="position: absolute; left: 4px; top: 0; overflow: visible"
                >
                  <line x1="10" y1="0" x2="10" y2="100%" stroke="#1F46F0" stroke-width="6"></line>
                  <circle
                    cx="10"
                    cy="15"
                    r="9"
                    fill="#fff"
                    stroke="#1F46F0"
                    stroke-width="5"
                  ></circle>
                </svg>
                <p style="margin: 0; font-size: 20px; line-height: 1.55; font-weight: 500">
                  {{ d.whyT2 }}
                </p>
                <div style="display: flex; flex-wrap: wrap; gap: 8px; margin-top: 18px">
                  <button type="button" class="b wt" @click="d.openCard($event)">
                    <svg
                      aria-hidden="true"
                      width="20"
                      height="20"
                      viewBox="0 0 24 24"
                      fill="none"
                      stroke="currentColor"
                      stroke-width="2.4"
                      stroke-linecap="round"
                      stroke-linejoin="round"
                    >
                      <path d="M4 5h12v14H4zM8 5V3h12v14h-2"></path></svg
                    >{{ d.cardN }}</button
                  ><button type="button" class="b wt" @click="d.openAsk($event)">
                    <svg
                      aria-hidden="true"
                      width="20"
                      height="20"
                      viewBox="0 0 24 24"
                      fill="none"
                      stroke="currentColor"
                      stroke-width="2.4"
                      stroke-linecap="round"
                      stroke-linejoin="round"
                    >
                      <path d="M4 5h16v11H10l-5 4v-4H4z"></path></svg
                    >AI에게 묻기
                  </button>
                </div>
              </div></template
            >
          </section></template
        ><template v-if="d.drawer"
          ><aside
            aria-label="도움말"
            class="drop"
            :style="`position:absolute;left:${d.dX}px;top:${d.dY}px;width:${d.dW}px;bottom:0;background:#DFE8E7;padding:18px 20px 20px;display:flex;flex-direction:column;gap:16px;z-index:4;overflow:auto`"
          >
            <div style="display: flex; gap: 4px; align-items: center">
              <template v-for="(g, gIndex) in d.dT" :key="gIndex"
                ><button
                  type="button"
                  @click="g.go($event)"
                  :aria-pressed="g.on"
                  :style="`border:0;border-radius:22px;min-height:44px;padding:0 18px;font-weight:700;background:${g.bg};color:${g.fg}`"
                >
                  {{ g.t }}
                </button></template
              ><button
                type="button"
                @click="d.close($event)"
                aria-label="닫고 기능으로 돌아가기"
                style="
                  margin-left: auto;
                  width: 44px;
                  height: 44px;
                  border: 0;
                  border-radius: 22px;
                  background: #fff;
                  display: grid;
                  place-items: center;
                "
              >
                <svg
                  aria-hidden="true"
                  width="20"
                  height="20"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="3"
                  stroke-linecap="round"
                  stroke-linejoin="round"
                >
                  <path d="M6 6l12 12M18 6L6 18"></path>
                </svg>
              </button>
            </div>
            <template v-if="d.isCard"
              ><h2
                style="
                  margin: 0;
                  font-size: 32px;
                  line-height: 1.2;
                  font-weight: 900;
                  letter-spacing: -0.045em;
                "
              >
                {{ d.cT
                }}<span
                  style="
                    display: block;
                    margin-top: 4px;
                    font-size: 16px;
                    font-weight: 700;
                    letter-spacing: 0;
                    color: #4c6470;
                  "
                  >{{ d.cS }}</span
                >
              </h2>
              <p style="margin: 0; font-size: 19px; line-height: 1.6; font-weight: 500">
                {{ d.cD }}
              </p>
              <pre
                class="mono"
                style="
                  margin: 0;
                  background: #10262e;
                  color: #e9f0f1;
                  border-radius: 18px;
                  padding: 18px 20px;
                  font-size: 14.5px;
                  line-height: 1.75;
                  white-space: pre-wrap;
                  flex: 0 1 auto;
                  min-height: 180px;
                  overflow: auto;
                "
                tabindex="0"
                >{{ d.cX }}</pre>
              <div style="margin-top: auto; display: flex; flex-wrap: wrap; gap: 8px">
                <button type="button" class="b wt" @click="d.cardFull($event)" style="flex: 1">
                  카드 화면으로</button
                ><button type="button" class="b or" @click="d.keep($event)" style="flex: 1">
                  {{ d.keepT }}
                </button>
              </div></template
            ><template v-if="d.isAsk"
              ><p class="mono" style="margin: 0; font-size: 14px; font-weight: 700">
                <span
                  style="
                    display: inline-flex;
                    align-items: center;
                    min-height: 32px;
                    padding: 0 12px;
                    border-radius: 16px;
                    background: #ffd9c7;
                  "
                  >{{ d.ctx }}</span
                >
              </p>
              <div style="display: flex; flex-direction: column; gap: 8px">
                <template v-for="(a, aIndex) in d.asks" :key="aIndex"
                  ><button
                    type="button"
                    @click="a.go($event)"
                    :style="`border:0;border-radius:20px;min-height:56px;padding:10px 20px;text-align:left;font-weight:700;font-size:18px;background:${a.bg};color:${a.fg}`"
                  >
                    {{ a.q }}
                  </button></template
                >
              </div>
              <template v-if="d.aiWait"
                ><p role="status" style="margin: 0; font-weight: 700">
                  코드에서 근거를 찾고 있어요
                </p></template
              ><template v-if="d.aiOn"
                ><div class="drop" style="background: #fff; border-radius: 20px; padding: 20px">
                  <p style="margin: 0 0 12px; font-size: 19px; line-height: 1.6; font-weight: 500">
                    {{ d.aiA }}
                  </p>
                  <RouterLink
                    v-if="d.aiTo"
                    class="mono"
                    :to="d.aiTo"
                    style="font-size: 14px; font-weight: 700; text-underline-offset: 4px"
                    >{{ d.aiS }}</RouterLink
                  >
                </div></template
              >
              <form @submit="d.asked($event)" style="margin-top: auto">
                <label for="ask" class="sr">직접 묻기</label
                ><input
                  id="ask"
                  :value="d.askQ"
                  @input="d.onAsk($event)"
                  placeholder="직접 물어보세요"
                  style="
                    width: 100%;
                    height: 56px;
                    border: 2px solid #1f46f0;
                    border-radius: 28px;
                    padding: 0 22px;
                    font: inherit;
                    background: #fff;
                    color: #10262e;
                  "
                />
                <p style="margin: 10px 4px 0; font-size: 13px; color: #4c6470">
                  {{ d.askL }}. 관련 코드를 찾으려고 질문과 코드 조각을 Google Gemini에 보내요.
                </p>
              </form></template
            >
          </aside></template
        ><template v-if="d.isCheck"
          ><section
            :style="`position:absolute;left:${d.rx}px;top:${d.ry}px;width:${d.rw}px;max-height:${d.rh}px;overflow:auto;opacity:${d.paneO}`"
          >
            <div :style="`min-height:${d.qh}px`">
              <h2
                :style="`margin:0;font-size:${d.sayFs}px;line-height:1.32;font-weight:800;letter-spacing:-.04em;text-wrap:balance`"
              >
                {{ d.q }}
              </h2>
            </div>
            <div :style="`display:flex;flex-direction:column;gap:${d.oG}px`">
              <template v-for="(o, oIndex) in d.opts" :key="oIndex"
                ><button
                  type="button"
                  data-choice
                  @click="o.go($event)"
                  :aria-pressed="o.on"
                  :style="`min-height:${o.h}px;padding:6px 22px;border-radius:22px;border:4px solid ${o.bd};background:#fff;text-align:left;display:flex;align-items:center;gap:12px`"
                >
                  <span
                    style="
                      flex: 1;
                      min-width: 0;
                      font-weight: 700;
                      font-size: 18px;
                      line-height: 1.35;
                      letter-spacing: -0.01em;
                    "
                    >{{ o.t
                    }}<template v-if="o.two"
                      ><span
                        class="mono"
                        style="display: block; font-size: 14px; font-weight: 400; color: #4c6470"
                        >{{ o.s }}</span
                      ></template
                    ></span
                  ><template v-if="o.two"
                    ><span
                      style="font-size: 14px; font-weight: 700; color: #4c6470; white-space: nowrap"
                      >{{ o.l }}</span
                    ></template
                  >
                </button></template
              >
            </div>
          </section></template
        ><template v-if="d.isRes"
          ><section
            data-section="check-result"
            aria-live="polite"
            :style="`position:absolute;left:${d.rx}px;top:${d.ry}px;width:${d.rw}px;max-height:${d.rh}px;overflow:auto;opacity:${d.paneO}`"
          >
            <h2
              :style="`margin:0 0 20px;font-size:${d.sayFs}px;line-height:1.32;font-weight:900;letter-spacing:-.04em`"
            >
              {{ d.resT }}
            </h2>
            <ul
              style="
                list-style: none;
                margin: 0;
                padding: 0;
                display: flex;
                flex-direction: column;
                gap: 12px;
              "
            >
              <template v-for="(r, rIndex) in d.resL" :key="rIndex"
                ><li
                  :style="`display:flex;gap:14px;background:${r.bg};border-radius:22px;padding:16px 20px`"
                >
                  <span style="flex: none; padding-top: 3px"
                    ><svg
                      aria-hidden="true"
                      width="22"
                      height="22"
                      viewBox="0 0 24 24"
                      fill="none"
                      stroke="currentColor"
                      stroke-width="3.4"
                      stroke-linecap="round"
                      stroke-linejoin="round"
                    >
                      <path :d="r.d"></path></svg
                  ></span>
                  <div style="min-width: 0">
                    <p style="margin: 0; font-weight: 800; font-size: 17px">{{ r.q }}</p>
                    <p style="margin: 2px 0 0; font-size: 16px">{{ r.a }}</p>
                    <template v-if="r.bad"
                      ><button
                        type="button"
                        class="b bl"
                        @click="r.go($event)"
                        style="min-height: 44px; margin-top: 12px; font-size: 16px"
                      >
                        {{ r.bk }}
                      </button></template
                    >
                  </div>
                </li></template
              >
            </ul>
          </section></template
        ><template v-if="d.isOwn"
          ><section
            :style="`position:absolute;left:${d.ox}px;top:${d.oy}px;width:${d.ow}px;height:${d.oh}px;display:flex;flex-direction:column;gap:18px;overflow:${d.ownOv};opacity:${d.paneO}`"
          >
            <h2
              :style="`margin:0;font-size:${d.sayFs2}px;line-height:1.3;font-weight:800;letter-spacing:-.04em;text-align:center`"
            >
              {{ d.ownQ }}
            </h2>
            <template v-if="d.notFixed"
              ><div style="position: relative; flex: 1; min-height: 0">
                <label for="own" class="sr">직접 설명하기</label
                ><textarea
                  id="own"
                  maxlength="1000"
                  :value="d.text"
                  @input="d.onText($event)"
                  placeholder="친구에게 말하듯이 적어 보세요."
                  style="
                    width: 100%;
                    height: 100%;
                    resize: none;
                    border: 0;
                    border-radius: 28px;
                    background: #fff;
                    color: #10262e;
                    padding: 28px 32px 84px;
                    font: inherit;
                    font-size: 21px;
                    line-height: 1.75;
                  "
                ></textarea>
                <div
                  style="
                    position: absolute;
                    left: 32px;
                    right: 20px;
                    bottom: 18px;
                    display: flex;
                    align-items: center;
                    gap: 12px;
                  "
                >
                  <strong>{{ d.cnt }}</strong><span
                    style="flex: 1; font-size: 14px; color: #4c6470"
                    >{{ d.cntT }}</span
                  >
                </div>
              </div></template
            ><template v-if="d.fixed"
              ><p
                data-section="flow-explain-result"
                style="
                  margin: 0;
                  background: #fff;
                  border-radius: 24px;
                  padding: 20px 26px;
                  font-size: 18px;
                  line-height: 1.7;
                "
              >
                {{ d.mine }}
              </p>
              <div
                :style="`flex:${d.gridF};min-height:0;display:grid;grid-template-columns:repeat(auto-fit,minmax(min(200px,100%),1fr));gap:12px;align-content:start;overflow:auto`"
              >
                <template v-for="(f, fIndex) in d.fix" :key="fIndex"
                  ><div
                    class="drop"
                    :style="`background:${f.bg};border-radius:24px;padding:18px 22px`"
                  >
                    <h3
                      style="
                        margin: 0 0 8px;
                        font-size: 19px;
                        font-weight: 900;
                        display: flex;
                        align-items: center;
                        gap: 8px;
                      "
                    >
                      <svg
                        aria-hidden="true"
                        width="20"
                        height="20"
                        viewBox="0 0 24 24"
                        fill="none"
                        stroke="currentColor"
                        stroke-width="3.4"
                        stroke-linecap="round"
                        stroke-linejoin="round"
                      >
                        <path :d="f.d"></path></svg
                      ><span style="flex: 1">{{ f.t }}</span
                      >{{ f.n }}
                    </h3>
                    <template v-for="(i, iIndex) in f.items" :key="iIndex"
                      ><p style="margin: 0 0 4px; font-size: 17px; line-height: 1.5">
                        {{ i.t }}
                      </p></template
                    >
                  </div></template
                >
              </div>
              <div style="display: flex; flex-wrap: wrap; align-items: center; gap: 8px 20px">
                <strong style="font-size: 21px; font-weight: 900">{{ d.passT }}</strong><span
                  style="flex: 1 1 200px; font-size: 14px; color: #4c6470"
                  >AI 피드백은 틀릴 수 있어요. 근거 코드로 확인하세요.</span
                ><button type="button" class="b wt" @click="d.refix($event)">고쳐 쓰기</button>
              </div></template
            >
          </section></template
        ><template v-if="d.guestOwn"
          ><section
            :style="`position:absolute;left:${d.ox}px;top:${d.oy}px;width:${d.ow}px;height:${d.oh}px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:18px;text-align:center`"
          >
            <h2
              style="
                margin: 0;
                font-size: 46px;
                line-height: 1.25;
                font-weight: 900;
                letter-spacing: -0.045em;
                text-wrap: balance;
              "
            >
              이제 직접 설명할 차례예요
            </h2>
            <p style="margin: 0; font-size: 19px">
              체험은 저장되지 않아요. 가입하면 이 자리부터 이어서 할 수 있어요.
            </p>
            <div
              style="
                display: flex;
                flex-wrap: wrap;
                justify-content: center;
                gap: 10px;
                margin-top: 14px;
              "
            >
              <RouterLink class="b wt" :to="L['Landing']" style="min-height: 64px"
                >처음으로</RouterLink
              ><RouterLink
                class="b or"
                :to="L['Join']"
                style="min-height: 64px; padding: 0 34px; font-size: 19px"
                >가입하고 이어 하기</RouterLink
              >
            </div>
          </section></template
        ><template v-if="d.isTalk"
          ><section
            :style="`position:absolute;left:${d.ox}px;top:${d.oy}px;width:${d.ow}px;height:${d.oh}px;display:flex;flex-direction:column;align-items:center;justify-content:${d.talkAl};gap:${d.talkGap}px;opacity:${d.paneO};overflow:auto`"
          >
            <h2
              :style="`margin:0;font-size:${d.talkFs}px;line-height:1.25;font-weight:900;letter-spacing:-.045em;text-align:center;color:#1F46F0;text-wrap:balance`"
            >
              {{ d.iq }}
            </h2>
            <template v-if="d.talkIdle"
              ><div style="position: relative; width: 100%; flex: 1; min-height: 180px">
                <label for="ans" class="sr">내 답</label
                ><textarea
                  id="ans"
                  maxlength="1000"
                  :value="d.ans"
                  @input="d.onAns($event)"
                  placeholder="면접관에게 말하듯 답해 보세요."
                  style="
                    width: 100%;
                    height: 100%;
                    resize: none;
                    border: 0;
                    border-radius: 28px;
                    background: #fff;
                    color: #10262e;
                    padding: 26px 30px 90px;
                    font: inherit;
                    font-size: 20px;
                    line-height: 1.7;
                  "
                ></textarea
                ><button
                  type="button"
                  class="b"
                  @click="d.speak($event)"
                  style="position: absolute; left: 20px; bottom: 18px"
                >
                  <svg
                    aria-hidden="true"
                    width="22"
                    height="22"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    stroke-width="2.4"
                    stroke-linecap="round"
                    stroke-linejoin="round"
                  >
                    <path
                      d="M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3zM5 11a7 7 0 0 0 14 0M12 18v3"
                    ></path></svg
                  >음성으로 답하기
                </button>
              </div></template
            ><template v-if="d.talkRec"
              ><div
                role="status"
                aria-label="듣는 중"
                style="
                  margin-top: 16px;
                  height: 148px;
                  display: flex;
                  align-items: center;
                  gap: 8px;
                "
              >
                <template v-for="(v, vIndex) in d.wave" :key="vIndex"
                  ><span
                    class="bar"
                    :style="`width:10px;height:${v.h}px;border-radius:5px;background:#FF5C1A;animation-delay:${v.d}s`"
                  ></span
                ></template>
              </div>
              <p style="margin: 0; font-size: 28px; font-weight: 900">{{ d.sec }}</p>
              <button type="button" class="b ik" @click="d.hush($event)">
                녹음 마치기
              </button></template
            ><template v-if="d.talkDone"
              ><div
                class="drop"
                style="width: 100%; display: flex; flex-direction: column; gap: 14px"
              >
                <div
                  :style="`display:grid;grid-template-columns:${d.pcol};font-weight:800;font-size:17px`"
                >
                  <template v-if="d.desk"
                    ><span>내 설명</span><span></span><span>내 코드</span></template
                  >
                </div>
                <template v-for="(p, pIndex) in d.pairs" :key="pIndex"
                  ><div
                    :style="`display:grid;grid-template-columns:${d.pcol};align-items:center;gap:6px 0`"
                  >
                    <p
                      style="
                        margin: 0;
                        background: #fff;
                        border-radius: 22px;
                        padding: 16px 22px;
                        font-size: 18px;
                        font-weight: 700;
                        line-height: 1.45;
                      "
                    >
                      {{ p.a }}
                    </p>
                    <template v-if="d.desk"
                      ><svg
                        aria-hidden="true"
                        width="90"
                        height="14"
                        fill="none"
                        stroke-width="8"
                        stroke-linecap="round"
                      >
                        <path d="M4 7H86" :stroke="p.lc" :stroke-dasharray="p.ds"></path></svg
                    ></template>
                    <p
                      class="mono"
                      :style="`margin:0;border-radius:22px;padding:14px 20px;border:2px dashed ${p.bd};background:${p.bg};color:${p.fg};font-size:14px;line-height:1.6;overflow-wrap:anywhere`"
                    >
                      <template v-if="p.ok"
                        ><span style="display: flex; gap: 10px; color: #a9bcc3"
                          ><span style="flex: 1">{{ p.f }}</span
                          ><span
                            style="
                              font-family: 'Noto Sans KR Variable', sans-serif;
                              font-weight: 700;
                              color: #ffc7a3;
                            "
                            >{{ p.t }}</span
                          ></span
                        ></template
                      >{{ p.c }}
                    </p>
                  </div></template
                >
                <div
                  style="
                    display: flex;
                    flex-wrap: wrap;
                    align-items: center;
                    gap: 8px 16px;
                    margin-top: 6px;
                  "
                >
                  <span style="flex: 1 1 260px; font-size: 14px; color: #4c6470"
                    >AI 피드백은 틀릴 수 있어요. 근거 코드로 확인하세요.</span
                  ><button type="button" class="b wt" @click="d.allQ($event)">
                    모든 면접 질문 보기</button
                  ><template v-if="d.hasF"
                    ><button type="button" class="b bl" @click="d.foll($event)">
                      꼬리 질문 답하기
                    </button></template
                  >
                </div>
              </div></template
            >
          </section></template
        ><template v-if="d.inFlow"
          ><div
            :style="`position:absolute;left:${d.gut}px;right:${d.gut}px;bottom:${d.barB}px;display:flex;align-items:center;gap:12px;opacity:${d.paneO};z-index:3`"
          >
            <template v-if="d.showMap"
              ><button
                type="button"
                class="b wt"
                @click="d.toMap($event)"
                style="min-height: 64px; padding: 0 26px; font-weight: 700"
              >
                지도
              </button></template
            ><button
              type="button"
              @click="d.prev($event)"
              aria-label="이전"
              style="
                width: 64px;
                height: 64px;
                flex: none;
                border: 0;
                border-radius: 32px;
                background: #fff;
                display: grid;
                place-items: center;
              "
            >
              <svg
                aria-hidden="true"
                width="24"
                height="24"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="3"
                stroke-linecap="round"
                stroke-linejoin="round"
              >
                <path d="M20 12H4M10 6l-6 6 6 6"></path>
              </svg></button
            ><span style="flex: 1"></span
            ><template v-if="d.hasWhy"
              ><button
                type="button"
                class="b bl"
                @click="d.askWhy($event)"
                :style="`flex:${d.btnFlex};min-width:${d.btnW}px;min-height:64px;padding:0 ${d.npx}px;font-size:${d.nfs}px`"
              >
                왜?<svg
                  aria-hidden="true"
                  width="22"
                  height="22"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="3"
                  stroke-linecap="round"
                  stroke-linejoin="round"
                >
                  <path d="M12 4v16M6 14l6 6 6-6"></path>
                </svg></button></template
            ><template v-if="d.showNext"
              ><button
                type="button"
                class="b"
                @click="d.next($event)"
                data-action="next"
                :disabled="d.nextOff"
                :style="`flex:${d.btnFlex};min-width:${d.btnW}px;min-height:64px;padding:0 ${d.npx}px;background:${d.nextBg};color:${d.nextFg};font-size:${d.nfs}px`"
              >
                {{ d.nextT
                }}<svg
                  class="wm"
                  style="flex: none"
                  aria-hidden="true"
                  width="22"
                  height="22"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="3"
                  stroke-linecap="round"
                  stroke-linejoin="round"
                >
                  <path d="M4 12H20M14 6l6 6-6 6"></path>
                </svg></button
            ></template></div
        ></template>
      </main>
      <template v-if="d.mobTabs"
        ><nav
          aria-label="주 메뉴"
          style="
            position: absolute;
            left: 0;
            right: 0;
            bottom: 0;
            height: 68px;
            background: #fff;
            display: flex;
            z-index: 4;
          "
        >
          <template v-for="(r, rIndex) in d.rail" :key="rIndex"
            ><RouterLink
              :to="r.href"
              :aria-current="r.cur"
              :style="`flex:1;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:2px;text-decoration:none;color:#10262E;background:${r.bg};font-size:13px;font-weight:700;white-space:nowrap`"
              ><svg
                aria-hidden="true"
                width="22"
                height="22"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="2"
                stroke-linecap="round"
                stroke-linejoin="round"
              >
                <path :d="r.d"></path></svg
              >{{ r.t }}</RouterLink
            ></template
          >
        </nav></template
      >
    </div>
    <template v-if="d.app.bell"
      ><section class="drop pop" aria-label="알림" style="width: 380px">
        <div class="r" style="padding: 6px 10px">
          <strong class="g" style="font-size: 19px">알림</strong
          ><button type="button" class="lk" @click="d.app.readAll($event)">모두 읽음</button>
        </div>
        <template v-for="(a, aIndex) in d.app.al" :key="aIndex"
          ><button type="button" class="mi" @click="a.go($event)">
            <span
              :style="`flex:none;width:12px;height:12px;border-radius:6px;background:${a.c}`"
            ></span
            ><span class="g"
              >{{ a.t }}<br /><span class="s mu">{{ a.s }}</span></span
            >
          </button></template
        ><RouterLink class="mi" :to="L['Alerts']" style="font-weight: 800"
          >모든 알림 보기</RouterLink
        >
      </section></template
    ><template v-if="d.app.menu"
      ><nav class="drop pop" aria-label="내 메뉴" style="width: 240px">
        <strong style="padding: 8px 12px; font-size: 19px">{{ d.app.me }}</strong><RouterLink
          class="mi"
          :to="L['Me']"
          >내 프로필</RouterLink
        ><RouterLink class="mi" :to="L['Settings']">설정</RouterLink
        ><RouterLink class="mi" :to="L['Help']">도움말</RouterLink
        ><button type="button" class="mi" @click="d.app.out($event)">로그아웃</button>
      </nav></template
    ><template v-if="d.app.ask"
      ><div class="dim">
        <section
          class="drop"
          role="alertdialog"
          aria-modal="true"
          :aria-label="d.app.askT"
          style="
            background: #fff;
            color: #10262e;
            border-radius: 28px;
            padding: 30px;
            width: min(460px, calc(100vw - 32px));
            font-size: 17px;
            line-height: 1.55;
          "
        >
          <h2 style="margin: 0; font-size: 25px; font-weight: 900; letter-spacing: -0.035em">
            {{ d.app.askT }}
          </h2>
          <p style="margin: 10px 0 24px">{{ d.app.askD }}</p>
          <div style="display: flex; gap: 10px; justify-content: flex-end">
            <button type="button" class="b" @click="d.app.askX($event)">
              {{ d.app.askNo }}</button><button
              type="button"
              class="b ik"
              @click="d.app.askGo($event)"
            >
              {{ d.app.askOk }}
            </button>
          </div>
        </section>
      </div></template
    ><template v-if="d.app.toast"
      ><p role="status" class="drop tst">{{ d.app.toast }}</p></template
    >
  </div>
</template>

<script setup>
// 코드 지도와 배우기 (UX-16 시안 12-23 Main): 지도 → 따라 읽기 → 확인 → 내 말로 → 면접.
// 동작(움직임·배치 계산)은 시안 코드 그대로이고, 예시 데이터 자리에 분석 결과를 넣는다.
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import {
  askQuestion,
  fetchAnalysis,
  fetchAnalysisConcepts,
  fetchAnalysisFile,
  fetchFlowSelfExplanations,
  fetchFlowUnit,
  fetchFlowUnits,
  markFlowUnitRead,
  requestFlowSelfExplanation,
} from '@/api/analyses'
import { fetchAnalysisMap } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { fetchAnswer, submitAnswer, transcribeAnswer } from '@/api/interviews'
import { submitQuizAttempt } from '@/api/quizzes'
import { addReviewPlan, fetchReviewPlans } from '@/api/reviewPlans'
import { askConfirm } from '@/composables/useConfirmDialog'
import { useAiUsageStore } from '@/stores/aiUsage'
import { useAuthStore } from '@/stores/auth'
import { markMapSeen } from '@/utils/firstJourney'
import { LEVELS } from '@/utils/authValidation'
import { curlAt } from '../chrome/curl'
import { useCurls } from '../chrome/useCurls'
import { useDcApp } from '../chrome/useDcApp'
import { L } from '../links'
import '../design.css'
import TableNote from '@/components/analysis/TableNote.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { isMakingFlows } from '@/utils/analysisStatus'
import { codeLink } from '@/utils/codeLink'
import { LAYER_NAMES, buildMap, buildQuestions, buildSteps, stageOf } from './main/data'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const aiUsage = useAiUsageStore()
const dc = useDcApp()

const analysisId = computed(() => Number(route.params.id))
const guest = computed(() => !auth.isLoggedIn)

// ── 데이터 ──
const data = reactive({
  analysis: null,
  units: [],
  details: {},
  files: {},
  concepts: [],
  map: null,
  kept: [],
  error: '',
})
const ready = ref(false)
const D = computed(() => buildMap(data.units, data.details, data.map))
const stepsOf = (u) => buildSteps(data.details[u], data.files, data.concepts)
const unitOf = (u) => data.units.find((x) => x.id === u)
const flowOf = (u) => stageOf(unitOf(u)?.progress)

const MODES = ['read', 'check', 'own', 'talk']
const KEYS = ['r', 'c', 'o', 't']
const ST = ['읽기', '확인', '직접 설명', '면접']
const stageIndex = (u) => {
  const f = flowOf(u)
  return KEYS.findIndex((k) => !f[k])
}

const z = reactive({
  W: 1440,
  H: 900,
  mode: 'map',
  t: 0,
  u: null,
  s: 0,
  step: 0,
  why: false,
  pane: 1,
  hot: 0,
  wait: 0,
  ans: '',
  turn: 0,
  only: null,
  askQ: '',
  askR: null,
  peek: null,
  rp: 0,
  run: false,
  path: 'ok',
  draw: '',
  ai: -1,
  end: false,
  fin: 1,
  qi: 0,
  picks: [],
  graded: false,
  line: 0,
  text: '',
  fixed: false,
  talk: 0,
  sec: 0,
  answers: {},
  result: {},
  selfResult: null,
  answer: null,
  voice: null,
})
const set = (patch) => Object.assign(z, patch)
const still = useReducedMotion()

async function loadUnits() {
  const res = await fetchFlowUnits(analysisId.value)
  data.units = res.units
}
async function load() {
  ready.value = false
  data.error = ''
  try {
    const id = analysisId.value
    const [analysis, list] = await Promise.all([fetchAnalysis(id), fetchFlowUnits(id)])
    data.analysis = analysis
    data.units = list.units
    const details = await Promise.all(list.units.map((u) => fetchFlowUnit(id, u.id)))
    data.details = Object.fromEntries(details.map((d) => [d.id, d]))
    const [concepts, map] = await Promise.all([
      fetchAnalysisConcepts(id).catch(() => ({ items: [] })),
      fetchAnalysisMap(id).catch(() => null),
    ])
    data.concepts = concepts.items ?? []
    data.map = map
    if (!guest.value) {
      aiUsage.refresh?.()
      fetchReviewPlans()
        .then((res) => {
          const items = res.items ?? res.plans ?? res
          data.kept = Array.isArray(items) ? items.map((x) => x.conceptId ?? x.concept?.id) : []
        })
        .catch(() => {})
    }
    ready.value = true
    applyRoute()
    pollMaking(list)
  } catch (e) {
    data.error = errorMessage(e)
  }
}
// 고르는 중이거나 만드는 중인 단원(학습 묶음)은 끝날 때까지 3초마다 목록과 상세를 다시 읽는다
let making = null
function pollMaking(list) {
  clearTimeout(making)
  if (alive && isMakingFlows(list)) making = setTimeout(() => refreshFlows(list), 3000)
}
async function refreshFlows(last) {
  const id = analysisId.value
  try {
    const list = await fetchFlowUnits(id)
    const details = await Promise.all(list.units.map((u) => fetchFlowUnit(id, u.id)))
    if (!alive || id !== analysisId.value) return
    data.units = list.units
    data.details = Object.fromEntries(details.map((d) => [d.id, d]))
    pollMaking(list)
  } catch {
    pollMaking(last)
  }
}
async function loadFiles(u) {
  const ids = (data.details[u]?.steps ?? []).map((q) => q.fileId).filter((f) => !data.files[f])
  await Promise.all(
    [...new Set(ids)].map((f) =>
      fetchAnalysisFile(analysisId.value, f)
        .then((file) => (data.files[f] = file))
        .catch(() => {}),
    ),
  )
}

// ── 주소 ↔ 화면: /map 지도, /learn[/unitId] 흐름, /talk 면접 ──
function applyRoute() {
  if (!ready.value) return
  dropRecording()
  const room = route.meta.room
  const unitId = Number(route.params.unitId)
  if (room === 'MAP') {
    if (z.mode !== 'map') back()
    return
  }
  const target = unitId || data.units.find((u) => u.nextStage !== 'DONE')?.id || data.units[0]?.id
  const index = data.units.findIndex((u) => u.id === target)
  if (index < 0) return
  if (z.u === target && z.mode !== 'map') return
  const stage = String(route.query.stage ?? '').toUpperCase()
  const wanted =
    room === 'TALK'
      ? 'talk'
      : { READ: 'read', CHECK: 'check', EXPLAIN: 'own', INTERVIEW: 'talk' }[stage]
  open(index, wanted)
}

// ── 움직임 (시안 코드) ──
let raf = 0
const clamp = (x, a, b) => Math.max(a, Math.min(b, x))
const ease = (x) => 1 - Math.pow(1 - x, 4)
const mix = (a, b, t) => a + (b - a) * t
const smooth = (x) => {
  x = clamp(x, 0, 1)
  return x * x * (3 - 2 * x)
}
function go(to, ms, then, linear) {
  cancelAnimationFrame(raf)
  if (still.value) {
    set(to)
    return then?.()
  }
  const from = Object.fromEntries(Object.keys(to).map((k) => [k, z[k]]))
  const t0 = performance.now()
  const frame = (now) => {
    const p = clamp((now - t0) / ms, 0, 1)
    const e = linear ? p : ease(p)
    set(Object.fromEntries(Object.keys(to).map((k) => [k, mix(from[k], to[k], e)])))
    if (p < 1) raf = requestAnimationFrame(frame)
    else then?.()
  }
  raf = requestAnimationFrame(frame)
}

async function open(i, m, st) {
  const u = data.units[i]?.id
  if (u == null) return
  await loadFiles(u)
  const f = flowOf(u)
  const mode = m ?? MODES[Math.max(0, stageIndex(u))]
  const length = data.details[u]?.steps.length ?? 1
  const step = st ?? (mode === 'read' && !f.r ? 0 : 0)
  set({
    u,
    hot: i,
    mode,
    step,
    why: false,
    draw: '',
    peek: null,
    s: length - 1,
    pane: 0,
    run: false,
    end: false,
    text: '',
    fixed: false,
    picks: [],
    graded: false,
    qi: 0,
    only: null,
    talk: 0,
    ans: '',
    turn: 0,
    askR: null,
    ai: -1,
    result: {},
    selfResult: null,
    answer: null,
  })
  const questions = buildQuestions(data.details[u])
  go({ t: 1 }, 900, () =>
    go(
      {
        s: mode === 'read' ? step : mode === 'check' ? (questions[0]?.at ?? 0) : length - 1,
        pane: 1,
      },
      600,
    ),
  )
}
function back() {
  dropRecording()
  set({ mode: 'map', peek: null, run: false, draw: '' })
  go({ t: 0 }, 800)
}
function toMap() {
  if (z.mode === 'map') return set({ run: false, peek: null })
  back()
  router.push(`/analyses/${analysisId.value}/map`)
}
function stage(m) {
  const questions = buildQuestions(data.details[z.u])
  const length = data.details[z.u]?.steps.length ?? 1
  dropRecording()
  set({
    mode: m,
    draw: '',
    why: false,
    voice: null,
    ...{
      map: {},
      read: { step: 0 },
      check: { qi: 0, picks: [], graded: false, line: 0, only: null, result: {} },
      own: { fixed: false },
      talk: { talk: 0, sec: 0, turn: 0, ans: '', answer: null },
    }[m],
  })
  go({ s: m === 'read' ? 0 : m === 'check' ? (questions[0]?.at ?? 0) : length - 1 }, 500)
}
function finish() {
  set({ mode: 'map', fin: 0, draw: '' })
  router.push(`/analyses/${analysisId.value}/map`)
  go({ t: 0 }, 900, () => go({ fin: 1 }, 1100, () => set({ end: true })))
}
function play(p) {
  const path = p === 'no' ? 'no' : 'ok'
  const n = (D.value.flows[z.hot]?.[2].length ?? 1) * 2 - 2
  set({ run: true, rp: 0, path, peek: null, end: false })
  go({ rp: n }, n * 1200, null, true)
}
function gotoStep(n) {
  set({ step: n, why: false, draw: '' })
  go({ s: n }, 600)
}

// ── 제출 ──
async function finishRead() {
  if (!guest.value && !flowOf(z.u).r) {
    try {
      await markFlowUnitRead(analysisId.value, z.u)
      await loadUnits()
    } catch (e) {
      dc.say(errorMessage(e))
    }
  }
  stage('check')
}
async function gradeCheck(indexes) {
  const detail = data.details[z.u]
  const questions = buildQuestions(detail)
  if (guest.value) return router.push({ path: '/signup', query: { redirect: route.fullPath } })
  set({ wait: 'check' })
  try {
    const res = await submitQuizAttempt(
      detail.checks.quizId,
      indexes.map((i) => ({ questionId: questions[i].id, selectedIndex: z.picks[i] })),
      { partial: true },
    )
    const result = { ...z.result }
    for (const item of res.results) result[item.questionId] = item
    set({ result, graded: true, wait: 0 })
    go({ s: (detail.steps.length ?? 1) - 1 }, 600)
    loadUnits().catch(() => {})
    if (res.results.some((x) => !x.correct)) dc.say('틀린 개념을 복습에 추가했어요')
  } catch (e) {
    set({ wait: 0 })
    dc.say(errorMessage(e))
  }
}
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))
let alive = true
async function review() {
  const u = z.u
  set({ wait: 'own' })
  try {
    const { id } = await requestFlowSelfExplanation(analysisId.value, u, z.text)
    for (let i = 0; i < 80 && alive; i++) {
      await sleep(1500)
      // 다른 묶음으로 옮겼으면 그만 읽는다 (결과는 그 묶음 기록에 남는다)
      if (z.u !== u) return set({ wait: 0 })
      const { items } = await fetchFlowSelfExplanations(analysisId.value, u)
      const found = items.find((x) => x.id === id)
      if (found && found.status !== 'PENDING') {
        if (found.status === 'FAILED') throw new Error('피드백을 받지 못했어요. 다시 시도해 주세요')
        set({ selfResult: found, fixed: true, wait: 0 })
        await loadUnits()
        return
      }
    }
    set({ wait: 0 })
  } catch (e) {
    set({ wait: 0 })
    dc.say(e.response ? errorMessage(e) : e.message)
  }
}
const interviewQuestion = () => data.details[z.u]?.interview?.questions?.[0] ?? null
async function send() {
  const question = interviewQuestion()
  if (!question) return finish()
  const u = z.u
  set({ wait: 'talk' })
  try {
    let answer = await submitAnswer(question.id, z.ans.trim(), {
      source: z.voice ? 'VOICE' : 'TEXT',
      delivery: z.voice?.delivery,
      followUpOf: z.turn && z.answer ? z.answer.id : null,
    })
    for (let i = 0; i < 80 && alive && answer.status === 'PENDING'; i++) {
      await sleep(1500)
      answer = await fetchAnswer(answer.id)
    }
    if (z.u !== u) return set({ wait: 0 })
    if (answer.status === 'FAILED') throw new Error(answer.errorMessage ?? '읽지 못했어요')
    set({ answer, talk: 2, wait: 0 })
    loadUnits().catch(() => {})
  } catch (e) {
    set({ wait: 0 })
    dc.say(e.response ? errorMessage(e) : e.message)
  }
}

// ── 녹음 ──
let recorder = null
let ticker = null
let consented = false
let asking = false
async function speak() {
  if (asking || recorder?.state === 'recording') return
  asking = true
  try {
    await record()
  } finally {
    asking = false
  }
}
async function record() {
  if (!consented) {
    consented = await askConfirm(
      '녹음하기 전에 확인해 주세요. 음성은 받아쓰기를 위해 OpenAI로 보내져요. 왜이코드 서버에는 음성을 저장하지 않고 받아쓴 글만 저장해요. OpenAI는 자체 정책에 따라 남용 감시를 위해 최대 30일 보관할 수 있어요.',
      { confirmLabel: '동의하고 녹음', danger: false },
    )
    if (!consented) return
  }
  try {
    const stream = await navigator.mediaDevices.getUserMedia({ audio: true })
    // 권한 창이 떠 있는 동안 화면이나 단계를 떠났으면 켜지 않는다
    if (!alive || z.mode !== 'talk') {
      stream.getTracks().forEach((track) => track.stop())
      return
    }
    const chunks = []
    recorder = new MediaRecorder(stream)
    recorder.ondataavailable = (event) => chunks.push(event.data)
    recorder.onstop = async () => {
      stream.getTracks().forEach((track) => track.stop())
      if (!alive) return
      const blob = new Blob(chunks, { type: recorder.mimeType })
      try {
        const res = await transcribeAnswer(interviewQuestion().id, blob, Math.max(0.1, z.sec))
        set({ ans: `${z.ans} ${res.text}`.trim(), voice: { delivery: res.delivery }, talk: 0 })
        dc.say('받아썼어요. 고친 뒤 보내세요')
      } catch (e) {
        set({ talk: 0 })
        dc.say(errorMessage(e))
      }
    }
    recorder.start()
    set({ talk: 1, sec: 0 })
    ticker = setInterval(() => {
      if (z.sec >= 179) hush()
      else set({ sec: z.sec + 1 })
    }, 1000)
  } catch {
    dc.say('마이크를 쓸 수 없어요. 글로 답해 주세요')
  }
}
function hush() {
  clearInterval(ticker)
  if (recorder?.state === 'recording') recorder.stop()
}
/** 녹음을 받아쓰지 않고 마이크만 끈다 */
function dropRecording() {
  clearInterval(ticker)
  if (recorder?.state !== 'recording') return
  const { stream } = recorder
  recorder.onstop = () => stream.getTracks().forEach((track) => track.stop())
  recorder.stop()
}

// ── 묻기·복습 담기 ──
async function ask(question) {
  const current = stepsOf(z.u)[z.step]
  if (!current || z.wait) return
  if (guest.value) return dc.say('가입하면 물어볼 수 있어요')
  set({ askR: null, wait: 'ask', askQ: '' })
  try {
    const res = await askQuestion(analysisId.value, {
      question,
      fileId: current.fileId,
      startLine: current.a,
      endLine: current.z,
      room: 'LEARN',
    })
    const cite = res.citations?.find((c) => c.path)
    set({
      askR: [
        question,
        res.answer,
        cite ? `${cite.path.split('/').pop()} ${cite.startLine}행` : '',
        codeLink(analysisId.value, cite),
      ],
      wait: 0,
    })
    aiUsage.refresh?.()
  } catch (e) {
    set({ wait: 0 })
    dc.say(errorMessage(e))
  }
}
const ASKS = ['이 코드는 왜 이렇게 짰어요?', '이 단계가 실패하면 어떻게 되나요?']

// ── 시안 renderVals ──
const curve = (points) =>
  points
    .map(([x, y], i) => {
      if (!i) return `M${x.toFixed(1)} ${y.toFixed(1)}`
      const [a, b] = points[i - 1]
      const k = Math.min(70, Math.abs(x - a) / 2)
      return `C${(a + k).toFixed(1)} ${b.toFixed(1)} ${(x - k).toFixed(1)} ${y.toFixed(1)} ${x.toFixed(1)} ${y.toFixed(1)}`
    })
    .join('')
const wid = (q) => [...q].reduce((a, ch) => a + (ch > '\u2E80' ? 1.62 : 1), 0)
const wrap = (rows, lim) =>
  rows.flatMap(([n, s]) => {
    const out = []
    let r = s
    const pad = s.match(/^ */)[0].length + 4
    let first = true
    while (wid(r) > lim && r.length > pad) {
      let max = r.length
      while (wid(r.slice(0, max)) > lim) max--
      let k = -1
      for (let i = max; i > max * 0.45; i--)
        if (' (,.'.includes(r[i])) {
          k = ' .'.includes(r[i]) ? i : i + 1
          break
        }
      if (k <= pad) k = max
      out.push([first ? n : '', r.slice(0, k), n])
      r = ' '.repeat(pad) + r.slice(k).trimStart()
      first = false
    }
    out.push([first ? n : '', r, n])
    return out
  })
const tok = (s) =>
  s
    .split(
      /(\/\*\*.*|\/\/.*|'[^']*'|"[^"]*"|\b(?:public|return|if|new|throw|function|const|interface|extends|boolean|String|null)\b|@\w+)/,
    )
    .filter(Boolean)
    .map((t) => ({
      t,
      c: /^(\/\/|\/\*)/.test(t)
        ? '#8FA5AD'
        : /^['"@]/.test(t)
          ? '#FFC7A3'
          : /^(public|return|if|new|throw|function|const|interface|extends|boolean|String|null)$/.test(
                t,
              )
            ? '#9DB4FF'
            : '#E9F0F1',
    }))
const O = '#FF5C1A'
const INK = '#10262E'
const G = '#C0CDCF'
const W_ = '#FFFFFF'
const B = '#1F46F0'
const MUT = '#4C6470'
const RAIL = [
  ['대시보드', '/dashboard', 'M4 5h16v15H4zM4 10h16M8 3v4M16 3v4M9 15l2 2 4-4'],
  ['내 프로젝트', '/analyses', 'M5 6h9a4 4 0 0 1 0 8H9a3 3 0 0 0 0 6h10M5 6v.01M19 20v.01'],
  ['복습', '/review', 'M4 12a8 8 0 1 0 3-6.2M4 4v5h5'],
  [
    '면접 준비',
    '/interview',
    'M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3zM5 11a7 7 0 0 0 14 0M12 18v3',
  ],
  ['둘러보기', '/community', 'M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM15.5 8.5l-2 5-5 2 2-5z'],
]
const subject = (word) => {
  const last = word.charCodeAt(word.length - 1)
  return last >= 44032 && last <= 55203 && (last - 44032) % 28 ? '이' : '가'
}

function view() {
  const M = D.value
  const m = z.W < 760
  const t = z.t
  const inMap = z.mode === 'map'
  const x0 = m || guest.value ? 0 : 84
  const w = z.W - x0
  const h = z.H - 64
  const gut = m ? 16 : 32
  const scr = !m && w > 1150
  const F = M.flows
  const hot = Math.min(z.hot, Math.max(0, F.length - 1))
  const level = data.analysis?.level ?? 'BEGINNER'
  const lv = Math.max(
    0,
    LEVELS.findIndex((x) => x.value === level),
  )
  const project = data.analysis?.project?.name ?? data.analysis?.title ?? ''
  const uid = z.u ?? F[hot]?.[5]
  const S = stepsOf(uid)
  const L = Math.max(2, S.length)
  const QS = buildQuestions(data.details[uid]).map((q) => {
    const r = z.result[q.id]
    return { ...q, ok: r?.answerIndex, x: r?.explanation ?? '' }
  })
  const nw = m ? 26 : 0
  const learned = (i) => !!flowOf(F[i][5]).o
  const c1 = m ? 172 : scr ? 556 : 336
  const c4 = m ? w - 34 : w - 112
  const st = (c4 - c1) / 3
  const lx = (c) => (c === 0 ? 96 : c1 + (c - 1) * st)
  const bw = m ? nw : Math.min(188, Math.max(st - 56, Math.min(150, st - 20)))
  const labX = m ? 10 : scr ? 200 : 16
  const labW = m ? 124 : 186
  const lab = labX + labW
  const top = m ? 84 : 92
  const bot = h - (m ? (z.end ? 330 : 338) : z.end ? 236 : w < 1100 ? 246 : 168)
  const my = (f) => top + (bot - top) * f
  const pad = m ? 46 : 130
  const sx = (i) => pad + i * ((w - pad * 2) / (L - 1))
  const sy = m ? 60 : 72
  const nodeOf = (id) => M.nodes[id]
  const pts = (f) => {
    const y = my(f[3])
    const screen = f[2].filter((id) => nodeOf(id)[1] === 0)
    const head =
      screen.length && !m
        ? [
            [lx(0), y],
            [lab, y],
          ]
        : [[lab, y]]
    return head.concat(
      f[2]
        .filter((id) => nodeOf(id)[1] !== 0)
        .map((id) => [lx(nodeOf(id)[1]), my(nodeOf(id)[2]) + f[4]]),
    )
  }
  const uf = Math.max(
    0,
    F.findIndex((f) => f[5] === uid),
  )
  const un = F[uf] ?? ['', '', [], 0.4, 0, null]
  const mapAt = (i) => {
    const n = nodeOf(S[i].id)
    if (!n) return [lx(1), my(0.4)]
    if (n[1] === 0) return m ? [labX + 20, my(un[3])] : [lx(0), my(un[3])]
    return [lx(n[1]), my(n[2])]
  }
  const wp = S.map((_, i) => {
    const a = mapAt(i)
    return [mix(a[0], sx(i), t), mix(a[1], sy, t)]
  })
  const mapO = inMap ? Math.max(0, 1 - t * 2.2) : 0
  const running = inMap && z.run && t < 0.01
  // 물음표가 선 길
  const qu = roadUnit.value
  const qS = stepsOf(qu)
  const qf = F.find((f) => f[5] === qu)
  const road = !(inMap && z.run && t < 0.01) && !!qf && qS.length > 0
  const lines = F.map((f, i) => ({
    d: curve(pts(f)),
    c: i === hot && !(z.end && z.fin < 1) ? O : learned(i) ? INK : G,
    sw: i === hot ? 11 : 8,
    o:
      road && f === qf
        ? 0
        : (i === uf ? mapO : Math.max(0, 1 - t * 1.8)) * (running && i !== hot ? 0.3 : 1),
    i,
  })).sort((a, b) => (a.i === hot) - (b.i === hot))
  const links = M.links.map(([a, b]) => ({
    d: curve([a, b].map((id) => [lx(nodeOf(id)[1]), my(nodeOf(id)[2])])),
    o: Math.max(0, 1 - t * 2),
  }))

  // 흐름 재생: 요청이 갔다가 같은 길로 돌아온다
  const hotSteps = stepsOf(F[hot]?.[5])
  const pp = F[hot]
    ? pts(F[hot])
    : [
        [0, 0],
        [0, 0],
      ]
  const seq = [...pp.keys()]
  const backPath = [...seq, ...seq.slice(0, -1).reverse()]
  const last = backPath.length - 1
  const leg = Math.max(
    0,
    Math.min(last - 1, Math.floor((z.rp / Math.max(1, (hotSteps.length || 1) * 2 - 2)) * last)),
  )
  const frac = (z.rp / Math.max(1, (hotSteps.length || 1) * 2 - 2)) * last
  const lp = frac >= last ? 1 : smooth((frac - leg) * 1.5)
  const at = running ? (lp >= 1 ? leg + 1 : leg) : 0
  const a0 = pp[backPath[leg]] ?? pp[0]
  const a1 = pp[backPath[leg + 1]] ?? a0
  const failAt = Math.max(1, pp.length - 2)
  const bad = z.path === 'no' && at >= failAt
  const runMsg = () => {
    if (at >= last) return z.path === 'no' ? '요청이 실패로 돌아왔어요' : '응답이 돌아왔어요'
    if (at >= pp.length - 1) return bad ? '오류를 돌려줘요' : '결과를 돌려줘요'
    if (bad) return '여기서 막히면 오류를 던져요'
    return at ? (hotSteps[at - 1]?.say[lv] ?? '다음 단계로 넘겨요') : '요청이 출발해요'
  }

  // 코드
  const count = QS.length
  const Q = QS[z.qi] ?? { at: 0, q: '', o: [], map: 0 }
  const res = z.mode === 'check' && z.graded
  const wrongs = QS.map((q, i) => (z.picks[i] === q.ok ? -1 : i)).filter((i) => i >= 0)
  const at2 = z.mode === 'check' ? (res ? (QS[wrongs[0] ?? 0]?.at ?? 0) : Q.at) : z.step
  const empty = { a: 1, z: 1, c: [[1, '']], f: '', say: ['', '', ''], why: '', card: null, l: '' }
  const cur = S[at2] ?? S[0] ?? empty
  const cx = gut
  const cy = m ? 104 : 156
  const cw = m ? w - 32 : Math.min(860, Math.round((w - 64) * 0.58))
  const cfs = m ? 13 : w > 1200 ? 15.5 : 14
  const codePad = m ? 38 : 56
  const all = m
    ? cur.c.map(([n, s]) => [n, s, n])
    : wrap(cur.c, Math.floor((cw - codePad - 46 - 22) / (cfs * 0.602)))
  const ch = m
    ? Math.min(z.mode === 'check' ? 206 : 290, 48 + 30 * Math.min(8, all.length) + 10)
    : h - cy - 112
  const rowH = m ? 30 : Math.max(20, Math.min(46, Math.floor((ch - 72) / Math.max(1, all.length))))
  const inR = (n) => n >= cur.a && n <= cur.z
  const i0 = Math.max(
    0,
    all.findIndex((r) => r[2] === cur.a),
  )
  const i1 = Math.max(i0, all.length - 1 - [...all].reverse().findIndex((r) => r[2] === cur.z))
  const mstart = m ? Math.max(0, Math.min(i0 - 1, all.length - 8)) : 0
  const rows = m ? all.slice(mstart) : all
  const off = m ? 48 : 56
  const re = Math.min(cy + ch - 12, cy + off + rowH * (i1 - mstart) + rowH / 2)
  const showCode = z.mode === 'read' || z.mode === 'check'
  const s0 = Math.max(0, Math.min(L - 1, z.s))
  const px = res ? sx(at2) : mix(sx(Math.floor(s0)), sx(Math.min(L - 1, Math.ceil(s0))), s0 % 1)
  const jy = cy - (m ? 12 : 20)
  const gx = cx + (m ? 14 : 24)
  const r = 14
  const py = sy + (m ? 18 : 27)
  const dir = px > gx + r * 2 ? -1 : 1
  const plug =
    Math.abs(px - gx) < r * 2
      ? `M${px} ${py}V${jy}L${gx} ${jy + 10}V${re}`
      : `M${px} ${py}V${jy - r}Q${px} ${jy} ${px + dir * r} ${jy}H${gx - dir * r}Q${gx} ${jy} ${gx} ${jy + r}V${re}`
  const rx = m ? 16 : cx + cw + 44
  const rw = m ? w - 32 : w - cx - cw - 44 - gut
  const ryy = m ? cy + ch + 18 : cy + 6
  const pr = z.mode === 'check' && !res && !!Q.map
  const oG = m ? 8 : 12
  const qh = m ? 46 : h < 760 ? 66 : 112
  const oH = Math.min(m ? 60 : 84, Math.floor((h - (m ? 88 : 104) - ryy - qh - oG * 3) / 4))
  const pk = z.picks[z.qi]
  const oy0 = ryy + qh
  const eY = m ? cy + ch : re
  const tY = pk == null ? 0 : oy0 + pk * (oH + oG) + oH / 2
  const guess =
    !pr || m
      ? 'M0 0'
      : pk == null
        ? `M${cx + cw} ${eY}h22`
        : curve([
            [cx + cw, eY],
            [rx - 4, tY],
          ])
  const hole = pr ? Q.at + 1 : -1
  const hide = z.mode === 'own' || z.mode === 'talk'

  const qp = []
  let pull = null
  if (road) {
    const add = (path, stroke, sw, da = 'none') => qp.push({ d: path, s: stroke, sw, da })
    const y0 = my(qf[3])
    const column = (i) => nodeOf(qS[i].id)?.[1]
    const station = (i) => {
      const n = nodeOf(qS[i].id)
      if (!n) return [lx(1), y0]
      if (n[1] === 0) return m ? [labX + 20, y0] : [lx(0), y0]
      return [lx(n[1]), my(n[2]) + qf[4]]
    }
    const at = qS.map((_, i) => {
      const a = station(i)
      return [mix(a[0], sx(i), t), mix(a[1], sy, t)]
    })
    const fromScreen = column(0) === 0
    const rail = t > 0.5
    const gk = mix(
      m ? 0.25 : 0.36,
      m ? Math.min(0.37, ((w - 134) / (L - 1) - 34) / 150) : h < 620 ? 0.46 : 0.58,
      t,
    )
    const half = (i) =>
      (m
        ? showCode && !res && i === z.step
          ? 40
          : 32
        : i === z.step && z.mode === 'read'
          ? 56
          : 46) / 2
    if (!m && t < 0.4 && qf[2].some((id) => nodeOf(id)?.[1] === 0))
      add(
        curve([
          [lx(0), y0],
          [lab, y0],
        ]),
        O,
        9,
      )
    qS.forEach((_, i) => {
      if (fromScreen && !i && !rail) return
      const N = at[i]
      const A0 =
        i > (fromScreen ? 1 : 0)
          ? at[i - 1]
          : i
            ? [mix(lab, at[0][0], t), mix(y0, at[0][1], t)]
            : [mix(lab, -12, t), mix(y0, sy, t)]
      const sw = m ? 8 : 9
      const full = curve([A0, N])
      if (rail && z.mode === 'check' && !res && Q.map && Q.at + 1 === i)
        return add(full, G, 4, '1 12')
      const c = curls.values.value[i] ?? 0
      const past = !rail || z.mode === 'own' || z.mode === 'talk' || z.graded || i <= z.s + 0.01
      const ex = N[0] - mix(bw / 2, half(i), t) + 1
      const span = ex - A0[0]
      if (c < 0.004 || span < 24) {
        add(full, past ? O : G, sw)
        if (rail && !past && z.s > i - 1)
          add(`M${A0[0]} ${A0[1]}H${mix(A0[0], N[0], z.s - i + 1)}`, O, sw)
        return
      }
      const [loop, base] = curlAt(c, ex, N[1], span, gk)
      const dim = !past && c > 0.5
      add(full, G, 4, '1 12')
      add(base, dim ? G : O, sw - (m ? 2 : 1))
      add(loop, dim ? G : c < 0.4 ? O : B, sw - (m ? 2 : 1))
      if (t === 1 && z.mode === 'read' && i === z.step && !z.why) {
        pullDistance = Math.min(220, span)
        pull = {
          x: ex - 138 * gk - 6,
          y: sy - 118 * gk - 4,
          w: 138 * gk + 8,
          h: 118 * gk + 16,
        }
      }
    })
  }

  const nodes = Object.entries(M.nodes)
    .filter(([id, n]) => (n[1] || scr) && !S.some((q) => q.id === id))
    .map(([id, n]) => ({ id, i: -1, n, x: lx(n[1]), y: my(n[2]) }))
    .concat(
      S.map((q, i) => ({ id: q.id, i, n: nodeOf(q.id), x: wp[i]?.[0], y: wp[i]?.[1] })).reverse(),
    )
    .filter((k) => k.n && (k.i < 0 ? t < 0.7 : true))
    .map((k) => {
      const on = t > 0.5 && k.i >= 0
      const now = showCode && !res && k.i === at2
      const flowNodes = F[hot]?.[2].filter((q) => nodeOf(q)[1] !== 0) ?? []
      const hit = running && at > 0 && at < last && flowNodes[backPath[at] - 1] === k.id
      const gone = hide || res || k.i <= z.s + 0.01
      const view = k.n[1] === 0 && !M.flowFiles.has(k.id)
      const cs = m ? (now ? 40 : 32) : now ? 56 : 46
      const hotN = !!F[hot]?.[2].includes(k.id)
      const w0 = k.n[1] === 0 ? 148 : bw
      const h0 = m ? nw : view ? 40 : 46
      return {
        x: k.x,
        y: k.y,
        w: k.i < 0 ? w0 : mix(w0, cs, t),
        h: k.i < 0 ? h0 : mix(h0, cs, t),
        t: on ? (k.i === hole ? '?' : String(k.i + 1)) : m ? '' : k.n[0],
        fs: on
          ? m
            ? 15
            : 19
          : view
            ? 14
            : k.n[0].length > 18 && bw < 184
              ? 12.5
              : k.n[0].length > 18
                ? 14
                : 15,
        bg: on
          ? k.i === hole
            ? W_
            : gone
              ? O
              : W_
          : hit
            ? bad
              ? INK
              : O
            : view
              ? 'transparent'
              : W_,
        fg: k.i === hole && on ? B : hit && bad ? W_ : view ? MUT : INK,
        bd:
          k.i === hole && on
            ? `4px dashed ${B}`
            : on
              ? `4px solid ${gone ? O : G}`
              : `${m ? 4 : 2}px solid ${hotN ? O : view ? G : m ? G : 'transparent'}`,
        o: k.i < 0 ? Math.max(0, 1 - t * 1.8) * (running && !hotN ? 0.4 : 1) : 1,
        aria: on ? `${k.i + 1}단계${k.i === hole ? '' : ' ' + S[k.i].l}` : `${k.n[0]} 살펴보기`,
        go: () => {
          if (inMap) set({ peek: k.id, run: false })
          else if (z.mode === 'read') gotoStep(k.i)
        },
      }
    })
  const names =
    t < 0.55
      ? []
      : S.map((q, i) => ({
          x: sx(i),
          tx: '-50%',
          y: m ? 12 : 14,
          t: q.l,
          fw: showCode && i === at2 && !res ? 900 : 500,
          c: showCode && i === at2 ? INK : MUT,
          o: ((i === hole ? 0 : 1) * (t - 0.55)) / 0.45,
        }))
  const peek = z.peek && nodeOf(z.peek)
  const pf = peek ? F.map((f, i) => [f, i]).filter(([f]) => f[2].includes(z.peek)) : []
  const pStep = pf[0] ? pf[0][0][2].indexOf(z.peek) : 0
  const n30 = z.text.length
  const sset = z.only ?? QS.map((_, i) => i)
  const qk = sset.indexOf(z.qi)
  const items = z.selfResult?.result?.items ?? []
  const passed = !!z.selfResult?.passed
  const pick = (verdicts) => items.filter((x) => verdicts.includes(x.verdict)).map((x) => x.comment)
  const question = data.details[uid]?.interview?.questions?.[0]
  const feedback = z.answer?.feedback
  const claims = (z.answer?.claims ?? []).map((c) => [
    c.text,
    c.evidence ? `${c.evidence.path.split('/').pop()}:${c.evidence.startLine}` : '',
    c.reason ?? (c.evidence ? '' : '코드에서 못 찾음'),
    c.verdict === 'SUPPORTED',
  ])
  const nextT =
    z.wait === 'own'
      ? '피드백을 만들고 있어요'
      : z.wait === 'talk'
        ? '읽고 있어요'
        : z.wait === 'check'
          ? '채점하고 있어요'
          : ({
              read: z.step < S.length - 1 ? '다음 단계' : '다 읽었어요',
              check: res
                ? wrongs.length
                  ? `틀린 ${wrongs.length}문제만 다시 풀기`
                  : '직접 써 보기'
                : qk < sset.length - 1
                  ? '다음'
                  : guest.value
                    ? '가입하고 채점 받기'
                    : '제출하고 정답 보기',
              own: !z.fixed ? '피드백 받기' : passed ? '면접 질문으로' : '다시 써 보기',
              talk: z.talk === 2 ? '기능 목록으로' : '답 보내기',
            }[z.mode] ?? '')
  const nextOff =
    !!z.wait ||
    (z.mode === 'check' && !res && count > 0 && pk == null) ||
    (z.mode === 'own' && !z.fixed && n30 < 30) ||
    (z.mode === 'talk' && z.talk < 2 && !!question && (z.talk === 1 || z.ans.trim().length < 10))
  const guestOwn = guest.value && (z.mode === 'own' || z.mode === 'talk')
  const nxIndex = F.findIndex((f) => !flowOf(f[5]).o)
  const tabs = inMap
    ? [
        ['요약', `/analyses/${analysisId.value}`],
        ['지도', ''],
        ['배우기', `/analyses/${analysisId.value}/learn`],
        ['말하기', `/analyses/${analysisId.value}/talk`],
      ].map(([l, to]) => ({ t: l, on: !to, go: () => to && router.push(to) }))
    : MODES.map((k, i) => ({
        t: (flowOf(uid)[KEYS[i]] && !guest.value ? '✓ ' : '') + ST[i],
        on: k === z.mode,
        go: () => stage(k),
      }))
  const cardNow = (S[z.step] ?? S[0])?.card
  const kept = cardNow && data.kept.includes(cardNow.id)
  const right = count - wrongs.length
  const dot = (i) => KEYS.map((k) => !!flowOf(F[i][5])[k])
  const hs = F[hot] ? stageIndex(F[hot][5]) : -1
  const any = F[hot] ? dot(hot).some(Boolean) : false
  const near = (id, b) =>
    [
      ...new Set(
        F.flatMap((f) => {
          const l = f[2]
          const i = l.indexOf(id)
          return i < 0 ? [] : [l[i + (b ? -1 : 1)]]
        })
          .concat(M.links.filter((l) => l[b ? 1 : 0] === id).map((l) => l[b ? 0 : 1]))
          .filter(Boolean),
      ),
    ]
      .map((q) => nodeOf(q)[0])
      .join(', ') || '없어요'
  const qa = aiUsage.item('QA')
  const reply = z.askR
  const done = F.filter((_, i) => learned(i)).length
  return {
    root: setRoot,
    onKey,
    noop: (e) => e.preventDefault(),
    desk: !m,
    hg: m ? 6 : 16,
    padX: m ? 10 : 20,
    x0,
    w,
    h,
    gut,
    inMap,
    inFlow: !inMap,
    srTitle: inMap ? `${project} 코드 지도` : `${un[0]} 기능 배우기`,
    toMap,
    level: LEVELS[lv].label,
    showLv: !m && inMap && !guest.value,
    setLevel: () => router.push(`/analyses/${analysisId.value}`),
    showRail: !m && !guest.value,
    member: !guest.value,
    home: guest.value ? '/' : '/dashboard',
    chip: inMap ? project : un[0],
    showChip: !m,
    tabs: tabs.map((g) => ({
      ...g,
      cur: g.on ? 'step' : 'false',
      bg: g.on ? INK : 'transparent',
      fg: g.on ? W_ : INK,
      px: m ? 10 : 22,
      fs: m ? 13 : 16,
    })),
    rail: RAIL.map(([l, href, d], i) => ({
      t: m && i === 4 ? '더보기' : l,
      href,
      d,
      cur: i === 1 ? 'page' : 'false',
      bg: i === 1 ? '#FFD9C7' : 'transparent',
    })),
    bands: [0, 1, 2, 3, 4]
      .filter((c) => c || scr)
      .map((c) => ({
        x: lx(c) - (m ? 24 : c ? bw / 2 + 10 : 84),
        w: m ? 48 : c ? bw + 20 : 168,
        y: m ? 8 : 10,
        h: bot - (m ? -44 : -52),
        c: c ? '#DFE8E7' : 'transparent',
        bd: c ? '0 solid' : `2px dashed ${G}`,
      })),
    lanes: [0, 1, 2, 3, 4]
      .filter((c) => c || scr)
      .map((c) => ({
        t: m ? ['', '입구', '처리', '접근', '모양'][c] : c ? LAYER_NAMES[c] : `화면 ${M.screens}개`,
        x: lx(c),
        y: m ? 14 : 20,
        fs: m ? 13 : 15,
      })),
    mapO,
    links,
    lines,
    qp,
    qe: (z.fin < 1 || z.end) && !t && qf && flowOf(qu).o ? curve(pts(qf)) : '',
    fin: z.fin,
    pull: inMap ? null : pull,
    grab,
    runD: F[hot] ? curve(pts(F[hot])) : 'M0 0',
    runO: t === 0 && !z.run && !z.end && !m && F[hot] ? 1 : 0,
    flows: F.map((f, i) => {
      const on = i === hot
      return {
        t: f[0],
        sub: f[1],
        subO: m || !scr ? 'none' : 'block',
        x: labX,
        y: my(f[3]),
        w: labW,
        fs: m ? 15 : 19,
        bg: on ? W_ : '#EDF2F1',
        pd: m ? '4px 10px' : '6px 16px',
        aria:
          `${f[0]}, 네 단계 중 ${dot(i).filter(Boolean).length}단계 마침` +
          (unknownCount(f[5]) ? `, 물음표 ${unknownCount(f[5])}개` : ''),
        dots: dot(i).map((k) => ({ c: k ? INK : G })),
        q: m || !unknownCount(f[5]) ? '' : `?${unknownCount(f[5])}`,
        on: () => z.hot !== i && inMap && !m && !z.run && set({ hot: i }),
        go: () => {
          if (z.hot === i && !m) openFlow(i)
          else set({ hot: i, peek: null, run: false })
        },
      }
    }),
    nodes,
    names,
    badges: [],
    peek: !!peek && inMap && t === 0,
    peekT: peek?.[0],
    peekD: peek?.[3],
    peekL: peek ? LAYER_NAMES[peek[1]] : '',
    peekA: z.peek ? near(z.peek, 0) : '',
    peekB: z.peek ? near(z.peek, 1) : '',
    peekCode: () =>
      router.push({
        path: `/analyses/${analysisId.value}/map`,
        query: { tab: 'files', file: peek[4] },
      }),
    peekX: peek ? clamp(lx(peek[1]) - 160, 12, Math.max(12, w - 332)) : 0,
    peekY: peek
      ? my(peek[2]) + 270 > h - 100
        ? Math.max(70, my(peek[2]) - 260)
        : my(peek[2]) + 34
      : 0,
    closePeek: () => set({ peek: null }),
    peekGo: () => openFlow(pf[0][1], 'read', pStep),
    peekCan: pf.length > 0,
    dotX: running ? mix(a0[0], a1[0], lp) : 0,
    dotY: running ? mix(a0[1], a1[1], lp) - (m ? 0 : 34 * (1 - Math.sin(Math.PI * lp))) : 0,
    dotO: running ? 1 : 0,
    dotC: bad ? B : INK,
    mapFoot: inMap && !z.end && F.length > 0,
    footB: m ? 80 : 26,
    still: !running,
    running,
    runMsg: running ? runMsg() : '',
    runFs: m ? 20 : 30,
    bigFs: m ? 38 : 58,
    scoreN: `${done} / ${F.length}`,
    scoreT: '설명할 수 있는 기능',
    seg: (running
      ? [
          ['정상 경로', z.path === 'ok', () => play('ok')],
          ['실패 경로', z.path === 'no', () => play('no')],
        ]
      : [
          ['코드 지도', true, () => set({ peek: null })],
          ['파일', false, () => router.push(`/analyses/${analysisId.value}/map?tab=files`)],
        ]
    ).map(([l, on, fn]) => ({ t: l, on, go: fn, bg: on ? INK : 'transparent', fg: on ? W_ : INK })),
    playT: running ? '닫기' : '실행 과정 재생',
    playD: running ? 'M6 6l12 12M18 6L6 18' : 'M8 5v14l11-7z',
    playF: running ? 'none' : 'currentColor',
    play: () => (running ? set({ run: false }) : play('ok')),
    btnFlex: m ? '1 1 0' : 'none',
    ctaFlex: m ? '1 1 100%' : 'none',
    startT: F[hot]
      ? `${F[hot][0]} ${hs < 0 ? '다시 보기' : any ? '이어서 · ' + ST[hs] : '시작하기'}`
      : '',
    start: () => openFlow(hot),
    ending: inMap && z.end,
    endFs: m ? 22 : 30,
    endPad: m ? '16px' : '20px 22px 20px 30px',
    endT: F[hot]
      ? flowOf(F[hot][5]).o
        ? `${F[hot][0]}, 설명할 수 있음`
        : `${F[hot][0]} 면접 답을 남겼어요`
      : '',
    endMine: `${done} / ${F.length} 기능을 설명할 수 있어요`,
    endNext: nxIndex >= 0 ? `${F[nxIndex][0]} 이어서` : '오늘 복습하기',
    endGo: () => (nxIndex >= 0 ? openFlow(nxIndex) : router.push('/review')),
    showCode: showCode && t > 0.9,
    paneO: t < 1 ? 0 : z.pane,
    cx,
    cy,
    cw,
    ch,
    rowH,
    codeFs: cfs,
    codePad,
    off,
    file: cur.f,
    range: cur.a === cur.z ? `${cur.a}행` : `${cur.a}-${cur.z}행`,
    ovy: all.length * rowH > ch - off ? 'auto' : 'hidden',
    codeH: ch - off,
    code: rows.map(([n, s, q]) => ({ n, tk: tok(s), o: inR(q) ? 1 : 0.45 })),
    plug,
    tip: `M${gx - 8} ${re - 10}l8 10l8 -10`,
    plugO: showCode && t === 1 ? z.pane : 0,
    rx,
    ry: ryy,
    rw,
    rh: h - ryy - (m ? 88 : 104),
    wide: !m,
    nfs: m ? 18 : 20,
    npx: m ? 10 : 22,
    ownOv: m ? 'auto' : 'visible',
    gridF: m ? 'none' : '1',
    sayFs: m ? 23 : 34,
    isRead: z.mode === 'read' && S.length > 0,
    say: S[z.step]?.say[lv],
    table: S[z.step]?.table,
    // 코드에서 확인하지 못한 설명 (TR-1)
    unsure: S[z.step]?.grounded === false || unitOf(z.u)?.grounded === false,
    whyOn: z.why,
    whyT2: S[z.step]?.why,
    cardN: cardNow?.n.replace(/ \(.*/, '') ?? '개념',
    openCard: () =>
      cardNow ? set({ draw: 'card' }) : dc.say('이 파일에 연결된 개념이 아직 없어요'),
    openAsk: () => set({ draw: 'ask', ai: -1, askR: null }),
    drawer: !!z.draw && z.mode === 'read',
    dT: [
      ['card', '개념 카드'],
      ['ask', 'AI에게 묻기'],
    ].map(([k, l]) => ({
      t: l,
      on: k === z.draw,
      go: () => set({ draw: k }),
      bg: k === z.draw ? INK : 'transparent',
      fg: k === z.draw ? W_ : INK,
    })),
    dX: m ? 0 : rx - 14,
    dW: m ? w : w - rx + 14,
    dY: m ? 92 : 0,
    close: () => set({ draw: '' }),
    isCard: z.draw === 'card' && !!cardNow,
    isAsk: z.draw === 'ask',
    cT: cardNow?.n,
    cS: cardNow?.c,
    cD: cardNow?.s[lv],
    cX: cardNow?.x,
    keepT: kept ? '복습에 들어 있어요' : '복습에 추가',
    keep: async () => {
      if (kept || !cardNow) return
      if (guest.value) return dc.say('가입하면 복습에 추가할 수 있어요')
      try {
        await addReviewPlan({ conceptId: cardNow.id })
        data.kept = [...data.kept, cardNow.id]
        dc.say('복습에 추가했어요')
      } catch (e) {
        dc.say(errorMessage(e))
      }
    },
    cardFull: () => router.push(`/concepts/${cardNow.id}`),
    ctx: `${cur.f} ${cur.a}-${cur.z}행`,
    asks: ASKS.map((q, i) => ({
      q,
      go: () => {
        set({ ai: i })
        ask(q)
      },
      bg: i === z.ai ? B : W_,
      fg: i === z.ai ? W_ : INK,
    })),
    aiWait: z.wait === 'ask',
    aiOn: !!reply,
    aiA: reply?.[1],
    aiS: reply?.[2],
    aiTo: reply?.[3],
    askQ: z.askQ,
    onAsk: (e) => set({ askQ: e.target.value }),
    asked: (e) => {
      e.preventDefault()
      const q = z.askQ.trim()
      if (!q) return
      set({ ai: -1 })
      ask(q)
    },
    askL: qa ? `오늘 AI에게 묻기 ${qa.remaining}회 남음` : '',
    isCheck: z.mode === 'check' && !res,
    q: count ? Q.q : '이 기능에는 확인 문제가 아직 없어요',
    qn: count ? `${z.qi + 1} / ${count}` : '',
    qh,
    opts: Q.o.map((o, i) => ({
      t: Q.map ? o[0] : o,
      s: Q.map ? o[1] : '',
      l: '',
      two: !!Q.map,
      on: pk === i,
      bd: pk === i ? B : 'transparent',
      h: Q.map ? oH : Math.min(oH, 72),
      go: () => pickOption(i),
    })),
    oG,
    guess,
    guessC: B,
    guessO: pr ? z.pane : 0,
    guessDash: pk == null ? '2 12' : '1',
    guessLen: pk == null ? null : '1',
    guessOff: pk == null ? 0 : 1 - z.line,
    isRes: res,
    guestOwn,
    ownQ: `${un[0]}${subject(un[0] || ' ')} 어떻게 되는지 설명해 보세요`,
    resT: wrongs.length ? `${count}문제 중 ${right}개 맞았어요` : `${count}문제 모두 맞았어요`,
    resL: QS.map((q, i) => {
      const ok = z.picks[i] === q.ok
      return {
        q: q.q,
        a: q.x,
        bad: !ok,
        d: ok ? 'M4 12l6 6L20 6' : 'M6 6l12 12M18 6L6 18',
        bg: ok ? '#FFD9C7' : W_,
        bk: `${q.at + 1}단계 다시 보기`,
        go: () => {
          set({ mode: 'read', draw: '', why: true, step: q.at })
          go({ s: q.at }, 500)
        },
      }
    }),
    isOwn: z.mode === 'own' && !guestOwn,
    ox: m ? 16 : Math.max(32, (w - 980) / 2),
    oy: m ? 112 : 142,
    ow: m ? w - 32 : Math.min(980, w - 64),
    oh: h - (m ? 112 : 142) - (m ? 92 : 112),
    sayFs2: m ? 24 : 38,
    text: z.text,
    onText: (e) => set({ text: e.target.value, fixed: false }),
    notFixed: !z.fixed,
    fixed: z.fixed,
    cnt: `${n30}자`,
    cntT: n30 < 30 ? '30자부터 피드백을 받을 수 있어요' : '1000자까지 쓸 수 있어요',
    refix: () => set({ fixed: false }),
    mine: z.text,
    passT: passed ? '설명할 수 있음' : '조금만 더 채우면 돼요',
    fix: [
      ['잘 말한 점', pick(['CORRECT']), '#FFD9C7', 'M4 12l6 6L20 6'],
      ['빠진 점', pick(['PARTIAL', 'MISSING']), '#DCE4FF', 'M12 5v14M5 12h14'],
      ['잘못 말한 점', pick(['WRONG']), W_, 'M6 6l12 12M18 6L6 18'],
    ].map(([l, list, bg, d]) => ({
      t: l,
      n: list.length,
      items: list.map((q) => ({ t: q })),
      bg,
      d,
    })),
    isTalk: z.mode === 'talk' && !guestOwn,
    iq: (z.turn ? feedback?.followUp : question?.question) ?? '이 기능에는 면접 질문이 아직 없어요',
    ans: z.ans,
    onAns: (e) => set({ ans: e.target.value }),
    hush,
    hasF: !z.turn && !!feedback?.followUp,
    allQ: () => router.push(`/analyses/${analysisId.value}/interview`),
    talkFs: m ? 25 : 38,
    talkIdle: z.talk === 0,
    talkRec: z.talk === 1,
    talkDone: z.talk === 2,
    speak,
    sec: `${Math.floor(z.sec / 60)}:${String(z.sec % 60).padStart(2, '0')}`,
    wave: [40, 74, 110, 62, 130, 90, 148, 84, 120, 58, 100, 70, 44].map((q, i) => ({
      h: q,
      d: (i * -0.13).toFixed(2),
    })),
    talkAl: 'flex-start',
    talkGap: m ? 16 : 26,
    pairs: claims.map(([a, f, c, ok]) => ({
      a,
      f,
      c,
      ok,
      no: !ok,
      t: ok ? '근거 있음' : '',
      lc: ok ? O : G,
      ds: ok ? 'none' : '2 14',
      bd: ok ? 'transparent' : G,
      bg: ok ? INK : 'transparent',
      fg: ok ? '#E9F0F1' : MUT,
    })),
    pcol: m ? 'minmax(0,1fr)' : 'minmax(0,1fr) 90px minmax(0,1.1fr)',
    foll: () => set({ talk: 0, turn: 1, ans: '' }),
    barB: m ? 12 : 24,
    prev,
    next,
    nextT,
    nextOff,
    nextBg: nextOff ? '#D5DEDF' : O,
    nextFg: nextOff ? MUT : INK,
    hasWhy: z.mode === 'read' && !z.why,
    askWhy: () => set({ why: true }),
    btnW: m ? 124 : 184,
    showNext: !guestOwn,
    mobTabs: m && inMap && !guest.value,
    showMap: !m && !guest.value,
  }
}

function openFlow(i, m, st) {
  const u = data.units[i]?.id
  if (u == null) return
  open(i, m, st)
  router.push(`/analyses/${analysisId.value}/learn/${u}`)
}
function pickOption(i) {
  const picks = [...z.picks]
  picks[z.qi] = i
  set({ picks, line: 0 })
  go({ line: 1 }, 450)
}
function next() {
  if (z.wait) return
  const S = stepsOf(z.u)
  const QS = buildQuestions(data.details[z.u])
  if (z.mode === 'read') {
    if (z.step < S.length - 1) gotoStep(z.step + 1)
    else finishRead()
  } else if (z.mode === 'check') {
    if (!QS.length) return stage('own')
    const order = z.only ?? QS.map((_, i) => i)
    const k = order.indexOf(z.qi)
    if (z.graded) {
      const bad = QS.map((q, i) => (z.picks[i] === z.result[q.id]?.answerIndex ? -1 : i)).filter(
        (i) => i >= 0,
      )
      if (!bad.length) return stage('own')
      const picks = [...z.picks]
      bad.forEach((i) => (picks[i] = null))
      set({ picks, graded: false, only: bad, qi: bad[0], line: 0 })
      return go({ s: QS[bad[0]].at }, 500)
    }
    if (z.picks[z.qi] == null) return
    if (k < order.length - 1) {
      set({ qi: order[k + 1], line: 0 })
      go({ s: QS[order[k + 1]].at }, 500)
    } else gradeCheck(order)
  } else if (z.mode === 'own') {
    if (z.fixed) return z.selfResult?.passed ? stage('talk') : set({ fixed: false })
    if (z.text.length >= 30) review()
  } else if (z.mode === 'talk') {
    if (z.talk === 2 || !interviewQuestion()) return finish()
    if (z.ans.trim().length >= 10) send()
  }
}
function prev() {
  if (z.mode === 'read') return z.step ? gotoStep(z.step - 1) : toMap()
  const order = z.only ?? buildQuestions(data.details[z.u]).map((_, i) => i)
  const k = order.indexOf(z.qi)
  if (z.mode === 'check' && k > 0 && !z.graded) return set({ qi: order[k - 1], line: 1 })
  if (z.mode === 'own' && z.fixed) return set({ fixed: false })
  stage({ check: 'read', own: 'check', talk: 'own' }[z.mode])
}
function onKey(event) {
  if (/INPUT|TEXTAREA/.test(event.target.tagName) || z.mode === 'map') return
  const run = {
    ArrowRight: next,
    ArrowLeft: prev,
    ArrowDown: () => z.mode === 'read' && set({ why: true }),
    Escape: z.draw ? () => set({ draw: '' }) : toMap,
  }[event.key]
  if (run) {
    event.preventDefault()
    run()
  }
}

let observer = null
let element = null
function setRoot(el) {
  if (el === element) return
  observer?.disconnect()
  element = el
  if (!el || !window.ResizeObserver) return
  observer = new ResizeObserver(() => {
    const W = el.clientWidth
    const H = el.clientHeight
    if (W && (W !== z.W || H !== z.H)) set({ W, H })
  })
  observer.observe(el)
}

onMounted(load)
onBeforeUnmount(() => {
  alive = false
  clearTimeout(making)
  cancelAnimationFrame(raf)
  dropRecording()
  observer?.disconnect()
})
watch(analysisId, (id) => id && load())
watch(() => [route.meta.room, route.params.unitId], applyRoute)

// 지도의 고른 흐름과 배우기 진행선은 같은 선이다. 아직 모르는 단계 앞에는 물음표가 서 있다
const opened = reactive(new Set()) // "왜?"를 열어 본 단계
watch(
  () => [z.why, z.step, z.u],
  ([why, step, u]) => why && opened.add(`${u}:${step}`),
)
const roadUnit = computed(() => {
  const flows = D.value.flows
  const hot = Math.min(z.hot, Math.max(0, flows.length - 1))
  return (z.t > 0 ? z.u : null) ?? flows[hot]?.[5]
})
// 확인 문제를 다 맞혔거나 "왜?"를 열었으면 아는 단계다
function unknown(u, i) {
  const f = flowOf(u)
  if (opened.has(`${u}:${i}`) || f.o || f.c) return 0
  const checks = (data.details[u]?.checks?.questions ?? []).filter(
    (q) => (q.stepOrder ?? 1) - 1 === i,
  )
  return checks.length && checks.every((q) => q.lastResult === 'CORRECT') ? 0 : 1
}
function rolled(u, i) {
  if (!z.graded || z.mode !== 'check' || u !== z.u) return unknown(u, i)
  return buildQuestions(data.details[u]).some(
    (q, k) => q.at === i && z.picks[k] !== z.result[q.id]?.answerIndex,
  )
    ? 1
    : 0
}
const unknownCount = (u) => stepsOf(u).reduce((sum, _, i) => sum + unknown(u, i), 0)
const curls = useCurls(() => stepsOf(roadUnit.value).map((_, i) => rolled(roadUnit.value, i)), {
  key: () => String(roadUnit.value),
})
// 지금 단계의 물음표는 손으로 당겨 펼 수도 있다
let pullDistance = 90
function grab(event) {
  if (event.button) return
  const el = event.currentTarget
  const i = z.step
  const { clientX: x, clientY: y, pointerId } = event
  let pulled = 0
  el.setPointerCapture?.(pointerId)
  const move = (e) => {
    pulled = clamp(Math.hypot(e.clientX - x, e.clientY - y) / pullDistance, 0, 1)
    curls.put(i, 1 - pulled)
  }
  const end = (cancelled) => {
    el.removeEventListener('pointermove', move)
    el.removeEventListener('pointerup', up)
    el.removeEventListener('pointercancel', cancel)
    // 살짝 당기다 놓으면 다시 말리고, 누르거나 충분히 당기면 "왜?"가 열린다
    if (!cancelled && (pulled < 0.05 || pulled > 0.3)) set({ why: true })
    else curls.put(i, 1)
  }
  const up = () => end(false)
  const cancel = () => end(true)
  el.addEventListener('pointermove', move)
  el.addEventListener('pointerup', up)
  el.addEventListener('pointercancel', cancel)
}

const d = computed(() => ({ ...view(), app: dc.app() }))
// 첫 여정 "지도 보기"는 서버 기록이 없어 이 브라우저에 남긴다 (FR-1g)
watch(
  () => (z.mode === 'map' && data.analysis?.mine ? (auth.user?.id ?? null) : null),
  (userId) => {
    if (userId) markMapSeen(userId)
  },
  { immediate: true },
)
</script>
