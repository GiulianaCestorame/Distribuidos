import api from './api.js'

export async function crearOferta(loteId, oferta) {
	const response = await api.post(`/lotes/${loteId}/ofertas`, oferta)
	return response.data
}

export async function getOfertas() {
	const response = await api.get('/ofertas/mias')
	return response.data
}

export async function getHistorialOferta(ofertaId) {
	const response = await api.get(`/ofertas/${ofertaId}/historial`)
	return response.data
}

export async function actualizarOferta(ofertaId, oferta) {
	const response = await api.put(`/ofertas/${ofertaId}`, oferta)
	return response.data
}

export async function finalizarOferta(ofertaId) {
	const response = await api.patch(`/ofertas/${ofertaId}/finalizar`)
	return response.data
}