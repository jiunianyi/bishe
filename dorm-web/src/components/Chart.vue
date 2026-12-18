<template>
  <div ref="chartRef" class="my-chart" :style="{ height: height }"></div>
</template>

<script setup>
import { ref, watch, onMounted, onBeforeUnmount } from 'vue'
import * as echarts from 'echarts'

const props = defineProps({
  option: {
    type: Object,
    default: () => ({})
  },
  height: {
    type: String,
    default: '300px'
  }
})

const chartRef = ref(null)
let chart = null

function onResize() {
  if (chart) chart.resize()
}

onMounted(() => {
  chart = echarts.init(chartRef.value)
  if (props.option) {
    chart.setOption(props.option, true)
  }
  window.addEventListener('resize', onResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  if (chart) {
    chart.dispose()
    chart = null
  }
})

watch(
  () => props.option,
  val => {
    if (chart && val) {
      chart.setOption(val, true)
    }
  },
  { deep: true }
)
</script>

<style scoped>
.my-chart {
  width: 100%;
}
</style>
