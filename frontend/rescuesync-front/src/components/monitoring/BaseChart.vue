<script setup>
import { onMounted, onUnmounted, ref, watch } from 'vue'
import Chart from 'chart.js/auto'

const props = defineProps({
	type: { type: String, required: true },
	data: { type: Object, required: true },
	options: { type: Object, default: () => ({}) }
})

const canvasRef = ref(null)
let chartInstance = null

function renderChart() {
	if (!canvasRef.value) return
	if (chartInstance) {
		chartInstance.destroy()
	}
	// Clonamos data para evitar conflictos entre Proxies reactivos de Vue y mutaciones internas de Chart.js
	const plainData = JSON.parse(JSON.stringify(props.data))
	chartInstance = new Chart(canvasRef.value, {
		type: props.type,
		data: plainData,
		options: props.options
	})
}

onMounted(() => {
	renderChart()
})

watch(
	() => props.data,
	() => {
		renderChart()
	},
	{ deep: true }
)

onUnmounted(() => {
	if (chartInstance) {
		chartInstance.destroy()
		chartInstance = null
	}
})
</script>

<template>
	<canvas ref="canvasRef"></canvas>
</template>