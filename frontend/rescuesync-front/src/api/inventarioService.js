import api from './api.js'

export async function getRecursos() {
	const response = await api.get('/inventario/recursos')
	return response.data
}
