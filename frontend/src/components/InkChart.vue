<template><div ref="chartEl" class="ink-chart"></div></template>
<script setup lang="ts">
import { onMounted, onBeforeUnmount, ref, watch } from 'vue'
import * as echarts from 'echarts'
const props = defineProps<{ option: Record<string, any> }>()
const chartEl = ref<HTMLDivElement>(); let chart: echarts.ECharts | undefined
const render = () => { if (chart) chart.setOption(props.option, true) }
const resize = () => chart?.resize()
onMounted(() => { chart = echarts.init(chartEl.value!); render(); window.addEventListener('resize', resize) })
watch(() => props.option, render, { deep: true })
onBeforeUnmount(() => { window.removeEventListener('resize', resize); chart?.dispose() })
</script>
