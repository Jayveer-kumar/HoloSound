import { useEffect, useRef, useState } from "react";
import { ArrowRight, Play, Headphones, AudioLines , Upload  } from 'lucide-react'

const clamp = (v) => Math.min(1, Math.max(0, v));
const ease = (v) => v * v * (3 - 2 * v);
const seg = (t, a, b) => ease(clamp((t - a) / (b - a)));
const mix = (a, b, p) => a + (b - a) * p;
const mixP = (a, b, p) => [mix(a[0], b[0], p), mix(a[1], b[1], p)];

// [time, nearElbow, nearHand, farElbow, farHand, handSize]
const POSES = [
  [0, [250, 235], [300, 165], [335, 300], [415, 245], 1],
  [2.2, [250, 235], [300, 165], [335, 300], [415, 245], 1],
  [3.6, [195, 340], [150, 395], [330, 300], [400, 255], 2],
  [4.6, [195, 340], [160, 390], [250, 385], [200, 400], 1.6],
  [5.7, [165, 300], [190, 268], [320, 295], [272, 262], 1],
  [6.6, [205, 405], [258, 385], [335, 385], [290, 385], 1],
  [8.8, [205, 405], [258, 385], [335, 385], [290, 385], 1],
  [10.4, [165, 345], [85, 310], [345, 265], [425, 190], 1],
];

export default function HoloHero({ audioSrc }) {
  const [run, setRun] = useState(0);
  const [ui, setUi] = useState({ phone: false, typed: 0, picked: false, bliss: false });
  const r = useRef({});
  const audio = useRef(null);
  const set = (k) => (el) => (r.current[k] = el);

  useEffect(() => {
    const still = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    let id, start;
    const at = (k, name, v) => r.current[k]?.setAttribute(name, v);
    const frame = (now) => {
      start ??= now;
      const t = still ? 12 : (now - start) / 1000;
      let i = POSES.findIndex((p) => p[0] > t);
      if (i < 0) i = POSES.length;
      const A = POSES[i - 1], B = POSES[i] || A;
      const p = A === B ? 1 : seg(t, A[0], B[0]);
      const sway = Math.sin(t * 1.7) * 7;
      const [ne, nh, fe, fh] = [1, 2, 3, 4].map((n) => {
        const q = mixP(A[n], B[n], p);
        return [q[0], q[1] + (n % 2 ? sway / 2 : sway)];
      });
      at("near", "d", `M262 325 L${ne} L${nh}`);
      at("far", "d", `M272 322 L${fe} L${fh}`);
      at("nh", "transform", `translate(${nh}) scale(${mix(A[5], B[5], p)})`);
      at("fh", "transform", `translate(${fh})`);
      at("legA", "d", `M335 420 L${430 + sway},350 L${505 - sway},${405 + sway}`);
      at("legB", "d", `M325 425 L${405 - sway},450 L${480 + sway},${510 - sway}`);

      // fall in from above, then float forever
      const drop = (1 - seg(t, 0.2, 2.2)) * -700;
      at("body", "transform", `translate(${Math.sin(t * 0.6) * 12} ${drop + Math.sin(t * 1.1) * 14}) rotate(${Math.sin(t * 0.5) * 4} 300 370)`);

      // headphones: fly out of the screen, then onto the ears
      const come = seg(t, 3, 4.5), wear = seg(t, 4.7, 5.7);
      const hp = come < 1 ? mixP([330, 520], [175, 385], come) : mixP([175, 385], [230, 270], wear);
      at("hp", "transform", `translate(${hp}) rotate(${mix(mix(30, 0, come), -18, wear)}) scale(${mix(7, 1, come)})`);
      at("hp", "opacity", seg(t, 3, 3.4));

      const happy = t > 8.8;
      at("eyes", "d", happy ? "M212 270 q7 -8 14 0 M238 264 q7 -8 14 0" : "M217 268 v5 M244 262 v5");
      at("mouth", "d", happy ? "M224 287 q16 18 30 -5 z" : t > 2.2 ? "M232 289 q10 6 18 -3" : "M236 291 a5 6 0 1 0 1 0");

      const next = {
        phone: t > 6.2 && t < 9.2,
        typed: Math.round(clamp((t - 6.5) / 1) * 9),
        picked: t > 8.1,
        bliss: happy,
      };
      setUi((o) => (Object.keys(next).every((k) => o[k] === next[k]) ? o : next));
      if (!still) id = requestAnimationFrame(frame);
    };
    id = requestAnimationFrame(frame);
    return () => cancelAnimationFrame(id);
  }, [run]);

  useEffect(() => () => { audio.current?.el.pause(); audio.current?.ctx.close(); }, []);

  // real 16D-style auto pan (needs a click because browsers block autoplay)
  const play = () => {
    if (!audio.current) {
      const ctx = new AudioContext();
      const el = new Audio(audioSrc);
      el.loop = true;
      const pan = ctx.createStereoPanner(), lfo = ctx.createOscillator();
      lfo.frequency.value = 0.12;
      lfo.connect(pan.pan);
      lfo.start();
      ctx.createMediaElementSource(el).connect(pan).connect(ctx.destination);
      audio.current = { ctx, el };
    }
    const { ctx, el } = audio.current;
    ctx.resume();
    el.paused ? el.play() : el.pause();
  };

  const limb = { fill: "none", strokeLinecap: "round", strokeLinejoin: "round" };

  return (
    <section className={`hh ${ui.bliss ? "bliss" : ""}`}>
      <style>{CSS}</style>
      <div className="copy">
        <p className="tag">Sound beyond limits</p>
        <h1>
          <span><i>Feel Every</i></span>
          <span><i><b>Dimension</b></i></span>
        </h1>
        <p className="sub">Turn your favorite songs into stunning 3D, 8D, and 16D audio experiences. Feel the music move around you like never before.</p>
        <div className="btns">
          <a href="#converter" className="main">  Upload Song</a>          
          <a href="#how" className="btn-line"><Play size={16} /> How it works</a>
          <button onClick={() => setRun(run + 1)}>Replay story</button>
        </div>
        <p className="mt-8 flex items-center gap-3 text-sm text-cream/70">
            <Headphones className="shrink-0 text-gold" /> Headphones recommended for the best audio experience.
          </p>
      </div>

      <div className="stage">
        <div className="aura" />
        {Array.from({ length: 34 }, (_, i) => (
          <em key={i} style={{ left: `${(i * 37) % 100}%`, height: 30 + ((i * 53) % 90), animationDelay: `${-(i * 0.29)}s`, animationDuration: `${1.1 + (i % 5) * 0.35}s` }} />
        ))}
        <svg viewBox="0 0 600 700" role="img" aria-label="A listener falling endlessly while enjoying 16D music">
          <g ref={set("body")}>
            <g className="rings">
              {[110, 165, 225].map((s, i) => (
                <g key={s} transform="translate(235 270) rotate(-14)">
                  <ellipse rx={s} ry={s * 0.34} />
                  <circle r="6">
                    <animateMotion dur={`${3 + i}s`} repeatCount="indefinite" path={`M${s} 0 A${s} ${s * 0.34} 0 1 1 ${-s} 0 A${s} ${s * 0.34} 0 1 1 ${s} 0`} />
                  </circle>
                </g>
              ))}
            </g>
            <path ref={set("far")} {...limb} stroke="#8a5a44" strokeWidth="24" />
            <circle ref={set("fh")} r="15" fill="#b97f62" />
            <path ref={set("legB")} {...limb} stroke="#27222c" strokeWidth="42" />
            <path ref={set("legA")} {...limb} stroke="#3a3342" strokeWidth="44" />
            <path d="M255 318 Q305 345 335 420" {...limb} stroke="#d9b988" strokeWidth="78" />
            {/* hair streams upward because of the fall */}
            <path className="hair" d="M195 265 C175 190 250 185 270 225 C300 190 330 160 385 150 C350 185 360 200 405 205 C340 225 330 275 275 285 Z" fill="#1c1210" />
            <circle cx="232" cy="268" r="44" fill="#d49a7a" />
            <path d="M190 260 Q195 212 245 220 Q275 228 277 262 Q245 235 190 260 Z" fill="#1c1210" />
            <path ref={set("eyes")} {...limb} stroke="#2a1712" strokeWidth="3.5" />
            <path ref={set("mouth")} fill="#6b2a2a" stroke="#6b2a2a" strokeWidth="2.5" strokeLinecap="round" />
            <path ref={set("near")} {...limb} stroke="#c88c6c" strokeWidth="26" />
            <g ref={set("hp")} opacity="0">
              <path d="M-46 0 C-50 -72 50 -72 46 0" {...limb} stroke="#4a423b" strokeWidth="11" />
              {[-46, 46].map((x) => (
                <g key={x} transform={`translate(${x} 4)`}>
                  <ellipse rx="15" ry="24" fill="#201c19" stroke="#d9b988" strokeWidth="2.5" />
                  <path d="M-5 -4v8 M0 -10v20 M5 -4v8" stroke="#e8c896" strokeWidth="2" />
                </g>
              ))}
            </g>
            <g ref={set("nh")}><circle r="16" fill="#d49a7a" /></g>
            {ui.phone && <rect x="250" y="340" width="46" height="78" rx="9" fill="#0b0906" stroke="#f5f0e8" strokeWidth="3" transform="rotate(-12 273 379)" />}
          </g>
        </svg>

        {ui.phone && (
          <div className="screen">
            <div className="search">{"holosound".slice(0, ui.typed)}<u /></div>
            <div className="modes">
              {["3D", "8D", "16D"].map((m) => (
                <span key={m} className={ui.picked && m === "16D" ? "on" : ""}>{m}</span>
              ))}
            </div>
          </div>
        )}
        {ui.bliss && (
          <div className="now">
            {Array.from({ length: 12 }, (_, i) => <s key={i} style={{ animationDelay: `${-i * 0.17}s` }} />)}
            Playing in 16D
          </div>
        )}
      </div>
    </section>
  );
}

const CSS = `
@import url('https://fonts.googleapis.com/css2?family=DM+Sans:wght@300;400;700&display=swap');
.hh{display:grid;grid-template-columns:1fr 1.15fr;min-height:100vh;background:#0b0906;color:#f5f0e8;font-family:'DM Sans',sans-serif;overflow:hidden}
.copy{align-self:center;padding:48px 24px 48px 15%;position:relative;z-index:2}
.tag{color:#d9b988;letter-spacing:.2em;text-transform:uppercase;animation:in 1s both}
h1{font-size:clamp(46px,6vw,104px);line-height:1.08;font-weight:300;margin:16px 0}
h1 span{display:block;overflow:hidden;padding-bottom:.08em}
h1 i{display:block;font-style:normal;animation:rise 1.1s .2s cubic-bezier(.2,.8,.2,1) both}
h1 span+span i{animation-delay:.45s}
.sub{max-width:52ch;line-height:1.7;color:#c9c2b8;animation:in 1s .8s both}
.btns{display:flex;flex-wrap:wrap;gap:12px;margin-top:32px;animation:in 1s 1.1s both}
.btns>*{font:inherit;padding:10px 28px;border-radius:99px;border:1px solid #4a423b;background:none;color:inherit;cursor:pointer;text-decoration:none}
.btns .main{background:#f5f0e8;color:#0b0906}
.stage{position:relative;min-height:560px}
.stage svg{position:absolute;inset:0;width:100%;height:100%;overflow:visible}
.aura{position:absolute;inset:0;background:radial-gradient(circle at 45% 45%,#8a5a2e88,transparent 62%);transition:filter 1s}
.bliss .aura{animation:hue 9s linear infinite}
.stage em{position:absolute;top:100%;width:1.5px;background:linear-gradient(transparent,#d9b98877,transparent);animation:up linear infinite}
.rings{opacity:0;transition:opacity 1.5s}.bliss .rings{opacity:1}
.rings ellipse{fill:none;stroke:#d9b98855}.rings circle{fill:#ffe2ad;filter:drop-shadow(0 0 8px #ffc978)}
.hair{transform-origin:240px 260px;animation:hair .7s ease-in-out infinite alternate}
.screen,.now{position:absolute;bottom:8%;left:50%;translate:-50%;background:#17130fee;border:1px solid #d9b98866;border-radius:18px;padding:16px;animation:in .5s both}
.screen{width:240px}.search{border:1px solid #4a423b;border-radius:99px;padding:8px 14px;height:22px}
.search u{display:inline-block;width:2px;height:16px;background:#d9b988;vertical-align:middle}
.modes{display:flex;gap:8px;margin-top:10px}.modes span{flex:1;text-align:center;padding:8px;border-radius:10px;background:#2a241e;transition:.3s}
.modes .on{background:#d9b988;color:#0b0906;font-weight:700;transform:scale(1.1)}
.now{display:flex;align-items:center;gap:3px;white-space:nowrap}
.now s{width:3px;height:24px;background:#d9b988;animation:eq .5s ease-in-out infinite alternate}
.now s:last-of-type{margin-right:10px}
@keyframes rise{from{transform:translateY(110%) rotate(4deg);filter:blur(8px)}}
@keyframes in{from{opacity:0;transform:translateY(14px)}}
@keyframes up{to{transform:translateY(-900px)}}
@keyframes hue{50%{filter:hue-rotate(280deg) saturate(1.6)}}
@keyframes eq{to{transform:scaleY(.2)}}
@keyframes hair{to{transform:rotate(5deg) scaleX(1.05)}}
@media(max-width:860px){.hh{grid-template-columns:1fr}.copy{padding:40px 24px}}
@media(prefers-reduced-motion:reduce){.hh *{animation:none!important}}
`;