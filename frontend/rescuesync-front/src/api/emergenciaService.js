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
