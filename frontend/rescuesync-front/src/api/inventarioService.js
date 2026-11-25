import api from './api.js'

export async function getRecursos() {
	const response = await api.get('/inventario/recursos')
	return response.data
}

export async function getRecursosDisponibles(ongNombre = '') {
	const todos = await getRecursos()
	const disponibles = (todos || []).filter(
		(r) =>
			r.cantidadDisponible > 0 &&
			r.estado !== 'BLOQUEADO' &&
			r.estado !== 'AGOTADO'
	)

	if (!ongNombre) return disponibles

	const propios = disponibles.filter(
		(r) => r.ongNombre?.toLowerCase().includes(ongNombre.toLowerCase())
	)

	return propios.length > 0 ? propios : disponibles
}

export async function getOngsDisponibles() {
	const response = await api.get('/inventario/ongs')
	return response.data
}

export async function getMisRecursos() {
    const { data } = await api.get('/api/inventario/recursos/mios');
    return data;
}

export async function crearRecursoPropio({ tipoRecurso, cantidadTotal, esConsumible }) {
    const { data } = await api.post('/api/inventario/recursos', {
      tipoRecurso,
      cantidadTotal: Number(cantidadTotal),
      esConsumible: Boolean(esConsumible)
    });
    return data;
}

export async function getMiOng() {
    const { data } = await api.get('/api/ongs/mi-ong');
    return data;
}

export async function getOngsHabilitadas() {
    const { data } = await api.get('/api/ongs/habilitadas');
    return data;
}