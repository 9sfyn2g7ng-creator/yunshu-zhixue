<script setup lang="ts">
import LightRibbon from '@/components/brand/LightRibbon.vue'

const emit = defineEmits<{ complete: [] }>()

const cloudOutlinePath = 'M328.192 831.872a256 256 0 0 1-34.496-510.528A352 352 0 1 1 598.4 831.872H328.192Z'

function onStageAnimationEnd(event: AnimationEvent): void {
  if (event.target === event.currentTarget) {
    emit('complete')
  }
}
</script>

<template>
  <div class="brand-stage" role="status" aria-live="polite" @animationend="onStageAnimationEnd">
    <div class="brand-stage-glow" aria-hidden="true" />
    <div class="brand-reveal-logo">
      <LightRibbon
        class="brand-cloud-ribbon"
        :path="cloudOutlinePath"
        view-box="0 0 1024 1024"
        id-prefix="success-cloud"
        mode="trace"
      />
      <div class="brand-reveal-copy">
        <span class="brand-reveal-learning">学习</span>
        <span class="brand-reveal-tagline">有迹可循</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.brand-stage {
  position: fixed;
  z-index: 10000;
  inset: 0;
  display: grid;
  place-items: center;
  overflow: hidden;
  isolation: isolate;
  background:
    radial-gradient(ellipse at 24% 30%, rgb(166 224 255 / 34%), transparent 42%),
    radial-gradient(ellipse at 75% 68%, rgb(177 244 235 / 32%), transparent 44%),
    radial-gradient(ellipse at 53% 12%, rgb(255 255 255 / 78%), transparent 38%),
    linear-gradient(132deg, #e9f6ff 0%, #f5fbff 52%, #eafaf7 100%);
  opacity: 0;
  animation: brand-stage 4s linear forwards;
}
.brand-stage-glow {
  position: absolute;
  z-index: -1;
  inset: -18%;
  background:
    radial-gradient(ellipse at 36% 50%, rgb(255 255 255 / 55%), transparent 34%),
    radial-gradient(ellipse at 66% 58%, rgb(196 240 255 / 32%), transparent 42%);
  filter: blur(30px);
  animation: stage-glow-drift 8s ease-in-out infinite alternate;
}
.brand-reveal-logo { position: relative; width: min(520px, 82vw); aspect-ratio: 1; }
.brand-cloud-ribbon { position: absolute; inset: 0; width: 100%; height: 100%; }
.brand-reveal-copy { position: absolute; top: 51%; left: 51%; display: flex; flex-direction: column; align-items: center; gap: 12px; width: 60%; text-align: center; transform: translate(-50%, -50%); }
.brand-reveal-copy span { display: block; opacity: 0; filter: blur(8px); transform: translateY(12px); animation: brand-word 560ms cubic-bezier(.2,.72,.24,1) forwards; }
.brand-reveal-learning { color: #173451; font-size: clamp(36px, 5vw, 48px); font-weight: 600; letter-spacing: .1em; animation-delay: 500ms !important; }
.brand-reveal-tagline { color: #173451; font-size: clamp(25px, 3.5vw, 33px); font-weight: 500; letter-spacing: .08em; animation-delay: 820ms !important; }
@keyframes brand-stage {
  0% { opacity: 0; }
  12.5% { opacity: 1; }
  83.75% { opacity: 1; }
  100% { opacity: 0; visibility: hidden; }
}
@keyframes brand-word { to { opacity: 1; filter: blur(0); transform: translateY(0); } }
@keyframes stage-glow-drift { from { transform: translate3d(-1%, 1%, 0) scale(1); } to { transform: translate3d(1%, -1%, 0) scale(1.04); } }
@media (prefers-reduced-motion: reduce) {
  .brand-stage { animation-duration: 650ms; }
  .brand-stage-glow { animation: none; }
  .brand-reveal-copy span { opacity: 1; filter: none; transform: none; animation: none; }
}
</style>
