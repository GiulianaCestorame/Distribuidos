import api from './api.js'

export async function crearOferta(loteId, oferta) {
	const payload = {
		ongNombre: oferta.ongNombre,
		recursoOfrecido: oferta.recursoOfrecido,
		cantidadOfrecida: Number(oferta.cantidadOfrecida),
		observaciones: oferta.observaciones || '',
		recursoNacionalId: oferta.recursoNacionalId ? Number(oferta.recursoNacionalId) : null,
		esConsumible: Boolean(oferta.esConsumible)
	}
	const response = await api.post(`/lotes/${loteId}/ofertas`, payload)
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
	const payload = {
		recursoOfrecido: oferta.recursoOfrecido,
		cantidadOfrecida: Number(oferta.cantidadOfrecida),
		observaciones: oferta.observaciones || '',
		recursoNacionalId: oferta.recursoNacionalId ? Number(oferta.recursoNacionalId) : null,
		esConsumible: Boolean(oferta.esConsumible)
	}
	const response = await api.put(`/ofertas/${ofertaId}`, payload)
	return response.data
}

export async function finalizarOferta(ofertaId) {
	const response = await api.patch(`/ofertas/${ofertaId}/finalizar`)
	return response.data
}

export async function invitarConsorcio(ofertaId, { ongUsuario, ongNombre }) {
	const response = await api.post(`/ofertas/${ofertaId}/invitar`, {
		ongUsuario,
		ongNombre
	})
	return response.data
}

export async function getMisInvitaciones() {
	const response = await api.get('/ofertas/invitaciones/mias')
	return response.data
}

export async function responderInvitacion(participanteId, respuesta) {
	const payload = {
		aceptada: Boolean(respuesta.aceptada),
		recursoOfrecido: respuesta.recursoOfrecido || null,
		cantidadOfrecida: respuesta.cantidadOfrecida ? Number(respuesta.cantidadOfrecida) : null,
		recursoNacionalId: respuesta.recursoNacionalId ? Number(respuesta.recursoNacionalId) : null,
		esConsumible: Boolean(respuesta.esConsumible)
	}
	const response = await api.post(`/ofertas/invitaciones/${participanteId}/responder`, payload)
	return response.data
}

export async function getMisOfertasAdjudicadas() {
	const response = await api.get('/ofertas/mias/adjudicadas')
	return response.data
}