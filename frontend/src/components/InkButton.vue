<template>
  <button class="ink-button" :class="[`ink-button--${variant}`, { 'is-loading': loading }]" :disabled="disabled || loading" :type="type">
    <span class="ink-button__wash"></span><span class="ink-button__content"><slot name="icon" />{{ loading ? '落墨中…' : '' }}<slot v-if="!loading" /></span>
  </button>
</template>
<script setup lang="ts">
withDefaults(defineProps<{ variant?: 'primary'|'ghost'|'danger'|'text'; loading?: boolean; disabled?: boolean; type?: 'button'|'submit' }>(), { variant: 'primary', type: 'button' })
</script>
