<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { coverProxyUrl } from '@/utils/course'

const props = withDefaults(
  defineProps<{
    src?: string | null
    alt?: string | null
    fallbackText?: string | null
  }>(),
  {
    src: null,
    alt: null,
    fallbackText: null,
  },
)

const failed = ref(false)
const resolvedSrc = computed(() => coverProxyUrl(props.src))

watch(
  resolvedSrc,
  () => {
    failed.value = false
  },
)
</script>

<template>
  <img
    v-if="resolvedSrc && !failed"
    :src="resolvedSrc"
    :alt="alt || ''"
    loading="lazy"
    referrerpolicy="no-referrer"
    @error="failed = true"
  />
  <div v-else class="course-cover-fallback">
    {{ fallbackText || (alt || '课').slice(0, 1) }}
  </div>
</template>

<style scoped>
img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.course-cover-fallback {
  display: grid;
  width: 100%;
  height: 100%;
  place-items: center;
  background: linear-gradient(135deg, var(--brand-50), var(--aqua-50));
  color: var(--brand);
  font-size: 26px;
  font-weight: 750;
}
</style>