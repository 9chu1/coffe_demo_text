<template>
  <div class="drink" :class="[size, 'tone-' + tone.key]" :style="tone.style">
    <template v-if="custom">
      <img :src="resolveImage(imageUrl)" alt="" class="custom-img" />
    </template>
    <template v-else>
      <span class="halo"></span>
      <span class="ring"></span>
      <span class="bean b1"></span>
      <span class="bean b2"></span>
      <div class="cup-wrap">
        <span class="steam st1"></span>
        <span class="steam st2"></span>
        <span class="steam st3"></span>
        <div class="cup-body">
          <span class="liquid"></span>
          <span class="liquid-shine"></span>
          <span class="foam"></span>
        </div>
        <span class="cup-handle"></span>
        <span class="saucer"></span>
        <span class="cup-shadow"></span>
      </div>
      <span class="mini-tag">{{ tone.tag }}</span>
    </template>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { resolveImage } from '@/utils/helpers'

const props = defineProps({
  name: { type: String, default: '' },
  imageUrl: { type: String, default: '' },
  size: { type: String, default: 'md' } // sm | md | lg
})

const custom = computed(() => {
  const url = props.imageUrl || ''
  return !!url && url !== '/images/coffee.svg' && !url.endsWith('/coffee.svg')
})

const TONES = [
  { key: 'americano', match: ['美式'], bg: 'linear-gradient(135deg, #3a2216 0%, #6b4127 58%, #8a5a3b 100%)', liquid: '#26140a', foam: '#d8a774', cup: '#f5e8d6', tag: 'AMERICANO', bean: 'rgba(240,199,149,.22)' },
  { key: 'latte', match: ['拿铁', '香草'], bg: 'linear-gradient(135deg, #caa079 0%, #e7c9a4 52%, #f4e2c8 100%)', liquid: '#b57a4a', foam: '#fff4e4', cup: '#fffaf3', tag: 'LATTE', bean: 'rgba(128,78,43,.14)' },
  { key: 'cappuccino', match: ['卡布'], bg: 'linear-gradient(135deg, #a36e48 0%, #d3aa82 55%, #eed9bf 100%)', liquid: '#8f5c38', foam: '#fff0dd', cup: '#fffaf3', tag: 'CAPPUCCINO', bean: 'rgba(255,240,220,.18)' },
  { key: 'mocha', match: ['摩卡'], bg: 'linear-gradient(135deg, #3e2418 0%, #6f422c 55%, #a06a44 100%)', liquid: '#4e2a17', foam: '#efcda5', cup: '#f8ecdd', tag: 'MOCHA', bean: 'rgba(240,199,149,.2)' },
  { key: 'coconut', match: ['生椰'], bg: 'linear-gradient(135deg, #5d9194 0%, #a3c8c1 52%, #efe4d1 100%)', liquid: '#a87b58', foam: '#fffaf2', cup: '#fffdf9', tag: 'COCONUT', bean: 'rgba(255,255,255,.22)' },
  { key: 'caramel', match: ['焦糖'], bg: 'linear-gradient(135deg, #b46b33 0%, #dd9c5a 55%, #f3cfa4 100%)', liquid: '#9a5b2e', foam: '#ffe7c4', cup: '#fff8ee', tag: 'CARAMEL', bean: 'rgba(255,240,220,.22)' },
  { key: 'matcha', match: ['抹茶'], bg: 'linear-gradient(135deg, #5d7c4b 0%, #93ad6f 55%, #dce3bd 100%)', liquid: '#71904f', foam: '#f7f2d9', cup: '#fffdf6', tag: 'MATCHA', bean: 'rgba(255,255,235,.18)' },
  { key: 'tea', match: ['茉莉', '茶'], bg: 'linear-gradient(135deg, #829260 0%, #bfca94 55%, #eef0d4 100%)', liquid: '#c7a765', foam: '#fffbe9', cup: '#fffefa', tag: 'TEA', bean: 'rgba(255,255,240,.22)' },
  { key: 'cocoa', match: ['可可', '巧克力'], bg: 'linear-gradient(135deg, #4a2c20 0%, #7d4f37 55%, #b98a68 100%)', liquid: '#40200f', foam: '#e7bd96', cup: '#f9ebdb', tag: 'COCOA', bean: 'rgba(240,200,160,.2)' }
]

const tone = computed(() => {
  const found = TONES.find(t => t.match.some(k => (props.name || '').includes(k)))
  const t = found || { key: 'classic', bg: 'linear-gradient(135deg, #6b452e 0%, #a97850 55%, #e3c09b 100%)', liquid: '#7a4a2a', foam: '#f5ddc2', cup: '#fff7ed', tag: 'COFFEE', bean: 'rgba(255,240,220,.18)' }
  return {
    ...t,
    style: {
      '--drink-bg': t.bg,
      '--drink-liquid': t.liquid,
      '--drink-foam': t.foam,
      '--drink-cup': t.cup,
      '--drink-bean': t.bean
    }
  }
})
</script>

<style scoped>
.drink {
  position: relative;
  width: 100%;
  aspect-ratio: 4 / 3;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--drink-bg);
  isolation: isolate;
}
.drink::after {
  content: '';
  position: absolute; inset: 0;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.06), rgba(0, 0, 0, 0.14));
  pointer-events: none;
}
.custom-img { width: 100%; height: 100%; object-fit: cover; display: block; }

.halo {
  position: absolute;
  width: 64%; aspect-ratio: 1;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.26), transparent 68%);
  z-index: 0;
}
.ring {
  position: absolute;
  width: 82%; aspect-ratio: 1;
  border-radius: 50%;
  border: 1px solid rgba(255, 255, 255, 0.14);
  z-index: 0;
}
.bean {
  position: absolute;
  width: 26px; height: 17px;
  border-radius: 50%;
  background: var(--drink-bean);
  z-index: 1;
}
.bean::after {
  content: '';
  position: absolute; left: 48%; top: 14%;
  width: 1.4px; height: 72%;
  background: rgba(40, 22, 8, 0.28);
  border-radius: 99px;
  transform: rotate(14deg);
}
.bean.b1 { left: 10%; top: 22%; transform: rotate(-32deg); }
.bean.b2 { right: 9%; bottom: 20%; transform: rotate(28deg) scale(1.15); }

.cup-wrap {
  position: relative;
  z-index: 2;
  width: 46%;
  max-width: 168px;
  aspect-ratio: 1 / 1.05;
  transform: translateY(5%);
  transition: transform 0.35s ease;
}
.drink:hover .cup-wrap { transform: translateY(2%) scale(1.03); }

.cup-body {
  position: absolute;
  left: 12%; top: 26%;
  width: 68%; height: 52%;
  border-radius: 10% 10% 46% 46% / 9% 9% 70% 70%;
  background: linear-gradient(110deg, var(--drink-cup) 0%, #ffffff 42%, var(--drink-cup) 100%);
  box-shadow: inset -12px -4px 18px rgba(65, 36, 15, 0.18), 0 12px 22px rgba(35, 18, 6, 0.25);
  overflow: hidden;
}
.liquid {
  position: absolute;
  left: -6%; right: -6%; top: -8%;
  height: 30%;
  border-radius: 50%;
  background: radial-gradient(ellipse at 42% 40%, var(--drink-foam) 0%, var(--drink-foam) 22%, var(--drink-liquid) 46%, #2a160c 100%);
  box-shadow: inset 0 2px 4px rgba(255, 255, 255, 0.2);
}
.liquid-shine {
  position: absolute; left: 22%; top: 7%; width: 22%; height: 6%;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.32);
  filter: blur(1px);
}
.foam {
  position: absolute; left: 28%; top: 4%; width: 18%; height: 7%;
  border-radius: 50%;
  background: rgba(255, 248, 236, 0.75);
  filter: blur(0.6px);
}
.cup-handle {
  position: absolute;
  right: 3%; top: 39%;
  width: 22%; height: 26%;
  border: 6px solid var(--drink-cup);
  border-left-color: transparent;
  border-radius: 50%;
  transform: rotate(-6deg);
  box-shadow: 3px 5px 8px rgba(35, 18, 6, 0.16);
}
.saucer {
  position: absolute;
  left: 3%; right: 3%; bottom: 3%;
  height: 15%;
  border-radius: 50%;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.4), rgba(255, 245, 232, 0.16));
  border: 1px solid rgba(255, 255, 255, 0.3);
  box-shadow: 0 8px 18px rgba(30, 15, 5, 0.22);
}
.cup-shadow {
  position: absolute;
  left: 14%; right: 14%; bottom: 0.5%;
  height: 9%;
  border-radius: 50%;
  background: rgba(25, 12, 4, 0.26);
  filter: blur(4px);
}
.steam {
  position: absolute;
  width: 4px;
  height: 26%;
  bottom: 82%;
  border-radius: 99px;
  background: linear-gradient(180deg, transparent, rgba(255, 250, 244, 0.5));
  filter: blur(1px);
  opacity: 0.65;
  animation: steam-rise 4s ease-in-out infinite;
}
.st1 { left: 32%; animation-delay: 0s; }
.st2 { left: 48%; height: 32%; animation-delay: 0.8s; }
.st3 { left: 63%; animation-delay: 1.5s; }
@keyframes steam-rise {
  0% { transform: translateY(6px) scaleY(0.75); opacity: 0; }
  40% { opacity: 0.7; }
  100% { transform: translateY(-14px) scaleY(1.08); opacity: 0; }
}

.mini-tag {
  position: absolute;
  left: 14px;
  bottom: 12px;
  z-index: 2;
  font-size: 9px;
  font-weight: 700;
  letter-spacing: 0.2em;
  color: rgba(255, 250, 243, 0.82);
  text-shadow: 0 1px 4px rgba(0, 0, 0, 0.25);
}

.drink.sm .cup-wrap { width: 64%; max-width: none; transform: translateY(4%); }
.drink.sm .steam { display: none; }
.drink.sm .mini-tag { display: none; }
.drink.sm .bean { width: 14px; height: 9px; }
.drink.lg .cup-wrap { width: 50%; max-width: 220px; }

@media (prefers-reduced-motion: reduce) {
  .steam { animation: none; }
}
</style>
