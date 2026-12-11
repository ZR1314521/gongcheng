<template><header class="page-heading"><div><div class="page-heading__eyebrow"><span></span>{{ eyebrow }}</div><h1>{{ title }}</h1><p v-if="description">{{ description }}</p></div><div class="page-heading__actions"><slot /></div></header></template>
<script setup lang="ts">
withDefaults(defineProps<{ title: string; eyebrow?: string; description?: string }>(), {
  eyebrow: 'INKFLOW · 墨衡'
});
</script>
