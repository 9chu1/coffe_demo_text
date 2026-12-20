<template>
  <div class="auth-page">
    <section class="auth-visual">
      <div class="visual-ring ring-one"></div>
      <div class="visual-ring ring-two"></div>
      <div class="bean bean-a"></div>
      <div class="bean bean-b"></div>
      <div class="bean bean-c"></div>

      <div class="visual-top">
        <div class="visual-brand">
          <span class="visual-logo"><img src="/images/coffee.svg" alt="拾光咖啡" /></span>
          <div>
            <div class="visual-name">拾光咖啡</div>
            <div class="visual-en">BEAN &amp; BREW</div>
          </div>
        </div>
      </div>

      <div class="visual-copy">
        <div class="visual-kicker">SINCE 2026 · HANDCRAFTED DAILY</div>
        <h1>把时光，<br />泡进一杯咖啡里。</h1>
        <p>精选当季咖啡豆，现点现磨。从在线下单到门店取餐，<br class="desktop-br" />让每一杯都恰到好处。</p>
        <div class="visual-tags">
          <span>现磨咖啡</span>
          <span>在线点单</span>
          <span>到店自取</span>
        </div>
      </div>

      <div class="visual-cup">
        <div class="cup-glow"></div>
        <div class="cup-saucer"></div>
        <div class="cup-body">
          <div class="cup-coffee"></div>
          <div class="cup-icon"><img src="/images/coffee.svg" alt="" /></div>
        </div>
        <div class="cup-handle"></div>
        <div class="steam s1"></div>
        <div class="steam s2"></div>
        <div class="steam s3"></div>
      </div>

      <div class="visual-foot">每一杯，都为你认真制作 · 拾光咖啡</div>
    </section>

    <section class="auth-panel">
      <div class="panel-inner">
        <slot />
      </div>
      <div class="panel-foot">© {{ year }} 拾光咖啡 · 连锁咖啡点单系统</div>
    </section>
  </div>
</template>

<script setup>
const year = new Date().getFullYear()
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(0, 1.05fr) minmax(0, 0.95fr);
  background: var(--cream-100);
}

.auth-visual {
  position: relative;
  overflow: hidden;
  padding: 46px 54px;
  display: flex;
  flex-direction: column;
  color: #f7ead9;
  background:
    radial-gradient(540px 420px at 82% 16%, rgba(224, 166, 106, 0.3), transparent 65%),
    radial-gradient(600px 500px at 6% 96%, rgba(180, 117, 61, 0.35), transparent 65%),
    linear-gradient(150deg, #35200f 0%, #24150c 55%, #170d07 100%);
}
.visual-ring { position: absolute; border-radius: 50%; border: 1px solid rgba(240, 199, 149, 0.13); pointer-events: none; }
.ring-one { width: 540px; height: 540px; right: -200px; top: -160px; }
.ring-two { width: 760px; height: 760px; right: -310px; top: -270px; }
.bean {
  position: absolute;
  width: 34px; height: 22px;
  border-radius: 50%;
  background: rgba(240, 199, 149, 0.13);
  transform: rotate(-32deg);
  pointer-events: none;
}
.bean::after {
  content: ''; position: absolute; left: 48%; top: 12%;
  width: 1.5px; height: 76%; background: rgba(43, 26, 18, 0.55); border-radius: 99px; transform: rotate(12deg);
}
.bean-a { left: 9%; bottom: 29%; transform: rotate(28deg); }
.bean-b { right: 12%; top: 23%; width: 46px; height: 30px; transform: rotate(-52deg); }
.bean-c { right: 24%; bottom: 21%; width: 26px; height: 17px; transform: rotate(20deg); }

.visual-top { position: relative; z-index: 2; }
.visual-brand { display: inline-flex; align-items: center; gap: 12px; }
.visual-logo {
  width: 46px; height: 46px; border-radius: 50%;
  display: grid; place-items: center;
  border: 1px solid rgba(240, 199, 149, 0.35);
  background: rgba(255, 255, 255, 0.06);
}
.visual-logo img { width: 27px; height: 27px; filter: brightness(0) invert(1); opacity: 0.92; }
.visual-name { font-family: var(--font-display); font-size: 22px; font-weight: 700; letter-spacing: 2px; color: #fff6e9; line-height: 1.15; }
.visual-en { margin-top: 3px; font-size: 9.5px; font-weight: 700; letter-spacing: 0.25em; color: var(--caramel-300); opacity: 0.85; }

.visual-copy { position: relative; z-index: 3; margin-top: auto; padding-top: 40px; max-width: 520px; }
.visual-kicker { font-size: 11px; font-weight: 700; letter-spacing: 0.22em; color: var(--caramel-300); opacity: 0.8; margin-bottom: 18px; }
.visual-copy h1 {
  margin: 0 0 22px;
  font-family: var(--font-display);
  font-weight: 700;
  font-size: clamp(38px, 4.4vw, 60px);
  line-height: 1.22;
  letter-spacing: 2px;
  color: #fff8ee;
}
.visual-copy p { margin: 0 0 26px; font-size: 14.5px; line-height: 1.9; color: rgba(247, 234, 217, 0.62); }
.visual-tags { display: flex; gap: 10px; flex-wrap: wrap; }
.visual-tags span {
  font-size: 12px; letter-spacing: 0.06em;
  padding: 6px 15px;
  border-radius: 99px;
  border: 1px solid rgba(240, 199, 149, 0.25);
  color: rgba(250, 236, 217, 0.85);
  background: rgba(255, 255, 255, 0.035);
}

.visual-cup { position: absolute; right: 9%; top: 21%; width: 210px; height: 210px; z-index: 2; }
.cup-glow { position: absolute; inset: -40px; border-radius: 50%; background: radial-gradient(circle, rgba(224, 166, 106, 0.32), transparent 68%); filter: blur(6px); }
.cup-saucer {
  position: absolute; left: -22px; right: -22px; bottom: 20px; height: 34px;
  border-radius: 50%;
  background: linear-gradient(180deg, rgba(240, 199, 149, 0.34), rgba(180, 117, 61, 0.18));
  border: 1px solid rgba(240, 199, 149, 0.24);
}
.cup-body {
  position: absolute; left: 24px; bottom: 37px; width: 152px; height: 118px;
  border-radius: 12px 12px 62px 62px / 12px 12px 86px 86px;
  background: linear-gradient(115deg, #f8e4ca 0%, #ddb07e 46%, #a76b3e 100%);
  box-shadow: inset -16px 0 26px rgba(78, 42, 19, 0.3), 0 18px 34px rgba(13, 6, 2, 0.35);
  overflow: hidden;
}
.cup-coffee {
  position: absolute; left: -8px; right: -8px; top: -4px; height: 26px;
  border-radius: 50%;
  background: radial-gradient(ellipse at center, #3d2112 0%, #2a160c 58%, #6d4225 70%, #c4915e 100%);
  border: 3px solid #f3d9b8;
}
.cup-icon { position: absolute; inset: 0; display: grid; place-items: center; padding-top: 16px; }
.cup-icon img { width: 52px; height: 52px; opacity: 0.28; filter: brightness(0); }
.cup-handle {
  position: absolute; right: 6px; bottom: 72px; width: 46px; height: 56px;
  border: 11px solid #d5a270; border-left-color: transparent;
  border-radius: 50%;
  transform: rotate(-8deg);
  filter: drop-shadow(2px 4px 4px rgba(13, 6, 2, 0.25));
}
.steam {
  position: absolute; bottom: 156px; width: 5px; height: 48px; border-radius: 99px;
  background: linear-gradient(180deg, transparent, rgba(250, 236, 217, 0.45));
  filter: blur(1.2px);
  animation: steam 3.6s ease-in-out infinite;
}
.steam.s1 { left: 70px; animation-delay: 0s; }
.steam.s2 { left: 98px; height: 60px; animation-delay: 0.9s; }
.steam.s3 { left: 126px; animation-delay: 1.7s; }
@keyframes steam {
  0% { transform: translateY(8px) scaleY(0.75); opacity: 0; }
  45% { opacity: 0.8; }
  100% { transform: translateY(-26px) scaleY(1.1); opacity: 0; }
}
.visual-foot { position: relative; z-index: 2; margin-top: 26px; font-size: 11.5px; letter-spacing: 0.08em; color: rgba(247, 234, 217, 0.36); }

.auth-panel {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px 36px 26px;
  position: relative;
  background:
    radial-gradient(700px 400px at 100% 0%, rgba(224, 166, 106, 0.15), transparent 60%),
    var(--cream-50);
}
.panel-inner { width: 100%; max-width: 420px; margin: auto; }
.panel-foot { margin-top: 28px; font-size: 11.5px; color: var(--muted-light); text-align: center; letter-spacing: 0.03em; }

@media (max-width: 980px) {
  .auth-page { grid-template-columns: 1fr; }
  .auth-visual { display: none; }
  .auth-panel { padding: 32px 22px 22px; min-height: 100vh; justify-content: flex-start; }
  .panel-inner { margin: auto; }
}
</style>
