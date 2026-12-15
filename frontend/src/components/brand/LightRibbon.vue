<script setup lang="ts">
withDefaults(defineProps<{
  path: string
  viewBox?: string
  idPrefix: string
  mode?: 'ambient' | 'trace'
  duration?: string
}>(), {
  viewBox: '0 0 1000 800',
  mode: 'ambient',
  duration: '12s',
})
</script>

<template>
  <svg class="light-ribbon" :class="`light-ribbon--${mode}`" :viewBox="viewBox" preserveAspectRatio="none" aria-hidden="true" focusable="false">
    <defs>
      <linearGradient :id="`${idPrefix}-halo`" x1="0" y1="1" x2="1" y2="0">
        <stop offset="0" stop-color="#b9e8ff" stop-opacity="0" />
        <stop offset=".28" stop-color="#a9e4ff" stop-opacity=".42" />
        <stop offset=".58" stop-color="#c8f8f5" stop-opacity=".54" />
        <stop offset="1" stop-color="#d9f3ff" stop-opacity="0" />
      </linearGradient>
      <linearGradient :id="`${idPrefix}-core`" x1="0" y1="1" x2="1" y2="0">
        <stop offset="0" stop-color="#fff" stop-opacity="0" />
        <stop offset=".28" stop-color="#eaf8ff" stop-opacity=".72" />
        <stop offset=".54" stop-color="#fff" stop-opacity=".96" />
        <stop offset=".78" stop-color="#d8f8ff" stop-opacity=".76" />
        <stop offset="1" stop-color="#fff" stop-opacity="0" />
      </linearGradient>
      <linearGradient :id="`${idPrefix}-trail-gradient`" x1="0" y1="0" x2="1" y2="0">
        <stop offset="0" stop-color="#fff" stop-opacity="0" />
        <stop offset=".35" stop-color="#b8e8ff" stop-opacity=".28" />
        <stop offset=".72" stop-color="#fff" stop-opacity=".9" />
        <stop offset="1" stop-color="#d7f8f5" stop-opacity="0" />
      </linearGradient>
      <filter :id="`${idPrefix}-blur-wide`" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="18" /></filter>
      <filter :id="`${idPrefix}-blur-soft`" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="6" /></filter>
      <filter :id="`${idPrefix}-blur-core`" x="-80%" y="-80%" width="260%" height="260%"><feGaussianBlur stdDeviation="2" /></filter>
      <path :id="`${idPrefix}-path`" :d="path" fill="none" />
    </defs>

    <template v-if="mode === 'ambient'">
      <use :href="`#${idPrefix}-path`" fill="none" :stroke="`url(#${idPrefix}-halo)`" stroke-width="58" stroke-linecap="round" opacity=".32" :filter="`url(#${idPrefix}-blur-wide)`" />
      <use :href="`#${idPrefix}-path`" fill="none" :stroke="`url(#${idPrefix}-halo)`" stroke-width="18" stroke-linecap="round" opacity=".5" :filter="`url(#${idPrefix}-blur-soft)`" />
      <use :href="`#${idPrefix}-path`" fill="none" :stroke="`url(#${idPrefix}-core)`" stroke-width="7" stroke-linecap="round" opacity=".62" :filter="`url(#${idPrefix}-blur-core)`" />
      <use :href="`#${idPrefix}-path`" fill="none" :stroke="`url(#${idPrefix}-core)`" stroke-width="2.5" stroke-linecap="round" opacity=".75" />
      <path class="ribbon-trail" :d="path" fill="none" :stroke="`url(#${idPrefix}-trail-gradient)`" stroke-width="34" stroke-linecap="round" pathLength="1000" stroke-dasharray="230 770" :filter="`url(#${idPrefix}-blur-soft)`" />
      <g class="ribbon-highlight" opacity=".9">
        <circle r="24" fill="#bcecff" opacity=".5" :filter="`url(#${idPrefix}-blur-wide)`" />
        <circle r="9" fill="#e8f9ff" opacity=".84" :filter="`url(#${idPrefix}-blur-soft)`" />
        <circle r="3.5" fill="#fff" />
        <animateMotion :dur="duration" repeatCount="indefinite" rotate="auto"><mpath :href="`#${idPrefix}-path`" /></animateMotion>
        <animate attributeName="opacity" values="0;.9;.9;0" keyTimes="0;.08;.92;1" :dur="duration" repeatCount="indefinite" />
      </g>
    </template>

    <template v-else>
      <defs>
        <linearGradient :id="`${idPrefix}-glass`" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stop-color="#fff" stop-opacity=".85" />
          <stop offset=".22" stop-color="#a9e4ff" stop-opacity=".32" />
          <stop offset=".52" stop-color="#e2faff" stop-opacity=".08" />
          <stop offset=".78" stop-color="#b9efed" stop-opacity=".4" />
          <stop offset="1" stop-color="#fff" stop-opacity=".72" />
        </linearGradient>
      </defs>
      <path class="trace-glass" :d="path" fill="none" :stroke="`url(#${idPrefix}-glass)`" stroke-width="22" stroke-linecap="round" pathLength="1000" stroke-dasharray="155 845" />
      <path class="trace-tail" :d="path" fill="none" stroke="#bcecff" stroke-width="40" stroke-linecap="round" pathLength="1000" stroke-dasharray="210 790" :filter="`url(#${idPrefix}-blur-soft)`" />
      <path class="trace-outer" :d="path" fill="none" :stroke="`url(#${idPrefix}-halo)`" stroke-width="58" stroke-linecap="round" pathLength="1000" :filter="`url(#${idPrefix}-blur-wide)`" />
      <path class="trace-inner" :d="path" fill="none" :stroke="`url(#${idPrefix}-halo)`" stroke-width="18" stroke-linecap="round" pathLength="1000" :filter="`url(#${idPrefix}-blur-soft)`" />
      <path class="trace-glow" :d="path" fill="none" :stroke="`url(#${idPrefix}-core)`" stroke-width="8" stroke-linecap="round" pathLength="1000" :filter="`url(#${idPrefix}-blur-core)`" />
      <path class="trace-brand" :d="path" fill="none" stroke="#246dcb" stroke-width="3.5" stroke-linecap="round" stroke-linejoin="round" pathLength="1000" />
      <path class="trace-sweep" :d="path" fill="none" :stroke="`url(#${idPrefix}-trail-gradient)`" stroke-width="32" stroke-linecap="round" pathLength="1000" stroke-dasharray="220 780" :filter="`url(#${idPrefix}-blur-soft)`" />
      <g class="trace-highlight" opacity=".9">
        <circle r="24" fill="#bcecff" opacity=".5" :filter="`url(#${idPrefix}-blur-wide)`" />
        <circle r="9" fill="#e8f9ff" opacity=".84" :filter="`url(#${idPrefix}-blur-soft)`" />
        <circle r="3.5" fill="#fff" />
        <animateMotion begin="1.1s" dur="1.7s" repeatCount="1" rotate="auto"><mpath :href="`#${idPrefix}-path`" /></animateMotion>
        <animate attributeName="opacity" values="0;.9;.9;0" keyTimes="0;.08;.92;1" begin="1.1s" dur="1.7s" repeatCount="1" />
      </g>
    </template>
  </svg>
</template>

<style scoped>
.light-ribbon { display: block; width: 100%; height: 100%; overflow: visible; pointer-events: none; }
.ribbon-trail { opacity: .68; animation: ribbon-flow 12s linear infinite; }
.trace-outer,.trace-inner,.trace-glow,.trace-brand { stroke-dasharray: 1000; stroke-dashoffset: 1000; }
.trace-outer { opacity: .28; animation: trace-draw 1.7s cubic-bezier(.25,.72,.25,1) 1.1s both, trace-outer-settle 500ms ease 2.8s forwards; }
.trace-inner { opacity: .44; animation: trace-draw 1.7s cubic-bezier(.25,.72,.25,1) 1.14s both, trace-inner-settle 500ms ease 2.8s forwards; }
.trace-glow { opacity: .68; animation: trace-draw 1.7s cubic-bezier(.25,.72,.25,1) 1.18s both, trace-glow-settle 500ms ease 2.8s forwards; }
.trace-brand { opacity: .92; animation: trace-draw 1.7s cubic-bezier(.25,.72,.25,1) 1.22s both; }
.trace-sweep { stroke-dashoffset: 1000; opacity: 0; animation: trace-sweep 550ms ease-in-out 2.8s both; }
.trace-glass,.trace-tail { opacity: 0; stroke-dashoffset: 155; animation: glass-travel 1.7s linear 1.1s both; }
.trace-tail { animation-name: tail-travel; }
.trace-highlight { opacity: 0; }
@keyframes glass-travel { 0% { stroke-dashoffset: 155; opacity: 0; } 12% { opacity: .85; } 86% { opacity: .75; } 100% { stroke-dashoffset: -845; opacity: 0; } }
@keyframes tail-travel { 0% { stroke-dashoffset: 210; opacity: 0; } 15% { opacity: .24; } 85% { opacity: .18; } 100% { stroke-dashoffset: -790; opacity: 0; } }
@keyframes ribbon-flow { 0% { stroke-dashoffset: 1000; opacity: 0; } 8% { opacity: .66; } 92% { opacity: .66; } 100% { stroke-dashoffset: 0; opacity: 0; } }
@keyframes trace-draw { to { stroke-dashoffset: 0; } }
@keyframes trace-outer-settle { to { opacity: .015; } }
@keyframes trace-inner-settle { to { opacity: .035; } }
@keyframes trace-glow-settle { to { opacity: .08; } }
@keyframes trace-sweep { 0% { stroke-dashoffset: 1000; opacity: 0; } 28% { opacity: .8; } 100% { stroke-dashoffset: 0; opacity: 0; } }
@media (prefers-reduced-motion: reduce) {
  .ribbon-trail { animation: none; }
  .trace-outer,.trace-inner,.trace-glow,.trace-brand { stroke-dashoffset: 0; animation: none; }
  .trace-outer { opacity: .015; }
  .trace-inner { opacity: .035; }
  .trace-glow { opacity: .08; }
  .trace-sweep,.ribbon-highlight,.trace-highlight,.trace-glass,.trace-tail { display: none; }
}
</style>
