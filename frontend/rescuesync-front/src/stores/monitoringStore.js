import { reactive, ref } from 'vue'
import { defineStore } from 'pinia'
import { exportBiReport, getBamMetrics, getBiMetrics } from '@/api/monitoringService.js'

export const useMonitoringStore = defineStore('monitoring', () => {
	const bamData = ref(null)
	const biData = ref(null)

	const loadingBam = ref(false)
	const refreshingBam = ref(false)
	const loadingBi = ref(false)
	const exporting = ref(false)

	const errorBam = ref('')
	const errorBi = ref('')
	const exportError = ref('')

	const viewMode = ref('ALL') // 'ALL' | 'BAM' | 'BI'

	const filters = reactive({
		fechaDesde: '',
		fechaHasta: '',
		gravedad: 'TODAS',
		estado: 'TODOS'
	})

	async function fetchBam(forceRefresh = false) {
		if (forceRefresh) {
			refreshingBam.value = true
		} else if (!bamData.value) {
			loadingBam.value = true
		}
		errorBam.value = ''

		try {
			bamData.value = await getBamMetrics(forceRefresh)
		} catch (err) {
			errorBam.value = err.message || 'No se pudieron obtener las métricas BAM en tiempo real.'
		} finally {
			loadingBam.value = false
			refreshingBam.value = false
		}
	}

	async function fetchBi(forceRefresh = false) {
		loadingBi.value = true
		errorBi.value = ''

		try {
			biData.value = await getBiMetrics(filters, forceRefresh)
		} catch (err) {
			errorBi.value = err.message || 'No se pudieron calcular los indicadores históricos BI.'
		} finally {
			loadingBi.value = false
		}
	}

	async function resetFilters() {
		filters.fechaDesde = ''
		filters.fechaHasta = ''
		filters.gravedad = 'TODAS'
		filters.estado = 'TODOS'
		await fetchBi(false)
	}

	async function downloadReport(formato = 'csv') {
		exporting.value = true
		exportError.value = ''

		try {
			const blob = await exportBiReport(formato, filters)
			const fechaTag = new Date().toISOString().slice(0, 10)
			const extension = formato.toLowerCase() === 'json' ? 'json' : 'csv'
			const filename = `rescuesync-bi-${fechaTag}.${extension}`

			const url = window.URL.createObjectURL(blob)
			const link = document.createElement('a')
			link.href = url
			link.setAttribute('download', filename)
			document.body.appendChild(link)
			link.click()
			link.remove()
			window.URL.revokeObjectURL(url)
		} catch (err) {
			exportError.value = err.message || `No se pudo exportar el reporte en formato ${formato.toUpperCase()}.`
		} finally {
			exporting.value = false
		}
	}

	return {
		bamData,
		biData,
		loadingBam,
		refreshingBam,
		loadingBi,
		exporting,
		errorBam,
		errorBi,
		exportError,
		viewMode,
		filters,
		fetchBam,
		fetchBi,
		resetFilters,
		downloadReport
	}
})