import api from './api.js'

function limpiarParams(filtros = {}) {
	const params = {}
	if (filtros.fechaDesde) params.fechaDesde = filtros.fechaDesde
	if (filtros.fechaHasta) params.fechaHasta = filtros.fechaHasta
	if (filtros.gravedad && filtros.gravedad !== 'TODAS') params.gravedad = filtros.gravedad
	if (filtros.estado && filtros.estado !== 'TODOS') params.estado = filtros.estado
	return params
}

export async function getBamMetrics(forceRefresh = false) {
	const response = await api.get('/monitoring/bam', {
		params: { forceRefresh }
	})
	return response.data
}

export async function getBiMetrics(filtros = {}, forceRefresh = false) {
	const response = await api.get('/monitoring/bi', {
		params: {
			...limpiarParams(filtros),
			forceRefresh
		}
	})
	return response.data
}

export async function exportBiReport(formato = 'csv', filtros = {}) {
	const response = await api.get('/monitoring/export', {
		params: {
			formato,
			...limpiarParams(filtros)
		},
		responseType: 'blob'
	})
	return response.data
}