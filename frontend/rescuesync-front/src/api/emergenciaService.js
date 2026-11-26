import api from './api.js'

export async function getEmergencias() {
	const response = await api.get('/emergencias')
	return response.data
}

export async function getConvocatorias() {
	const response = await api.get('/emergencias/convocatorias')
	return response.data
}

export async function registrarEmergencia(emergencia) {
	const response = await api.post('/emergencias/registrar', emergencia)
	return response.data
}

export async function generarLotes(emergenciaId, lotes) {
	const response = await api.post(
		`/emergencias/${emergenciaId}/lotes`,
		lotes
	)

	return response.data
}

export async function getMiOng() {
	const response = await api.get('/ongs/mi-ong')
	return response.data
}

export async function publicarConvocatoria(emergenciaId) {
	const response = await api.post(
		`/emergencias/${emergenciaId}/publicar-convocatoria`
	)

	return response.data
}

export async function getEstadoCaminoAlternativo(emergenciaId) {
	const response = await api.get(`/emergencias/${emergenciaId}/estado-camino-alternativo`)
	return response.data
}

export async function enviarDecisionCoordinador(emergenciaId, decision) {
	const response = await api.post(`/emergencias/${emergenciaId}/decision-coordinador`, {
		decision
	})
	return response.data
}
// NOTA: los dos servicios siguientes necesitan endpoints que todavía faltan en el back
// Contrato esperado:
//   GET  /emergencias/{id}/ofertas-validadas
//        -> [{ id, loteId, ongNombre, recursoOfrecido, cantidadOfrecida, observaciones,
//              nivelHabilitacion, tipoLote }]   (tipoLote: 'PRINCIPAL' | 'APOYO')
//   POST /emergencias/{id}/adjudicar   body: { ofertaIds: [1, 2, 3] }
//        -> EmergenciaDetalleDto actualizado (estado ADJUDICADA)
export const getOfertasValidadas = async (emergenciaId) => {
  const url = emergenciaId
    ? `/emergencias/${emergenciaId}/ofertas-validadas`
    : '/ofertas/validadas';
  const response = await api.get(url);
  return response.data;
};

export async function adjudicarOfertas(emergenciaId, ofertaIds) {
	const response = await api.post(`/emergencias/${emergenciaId}/adjudicar`, { ofertaIds })
	return response.data
}

export async function finalizarEmergencia(emergenciaId) {
	const response = await api.patch(`/emergencias/${emergenciaId}/finalizar`)
	return response.data
}

export async function getEstadoMonitoreo(emergenciaId) {
	const response = await api.get(`/emergencias/${emergenciaId}/estado-monitoreo`)
	return response.data
}

export async function completarMonitoreo(emergenciaId) {
	const response = await api.post(`/emergencias/${emergenciaId}/completar-monitoreo`)
	return response.data
}

export const getTodasLasOfertas = async () => {
    const response = await api.get('/ofertas')
    return response.data
}