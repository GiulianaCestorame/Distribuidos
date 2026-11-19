import api from './api.js'

export async function getBamMetrics(forceRefresh = false) {
	const response = await api.get('/monitoring/bam', {
		params: { forceRefresh }
	})
	return response.data
}