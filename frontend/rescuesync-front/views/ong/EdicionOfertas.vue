<script setup>
import { computed, onMounted, ref } from 'vue'
import {
	getOngsDisponibles,
	getRecursosDisponibles,
} from '@/api/inventarioService.js'
import {
	actualizarOferta,
	finalizarOferta,
	getHistorialOferta,
	getOfertas,
	invitarConsorcio,
} from '@/api/ofertaService.js'

const API_BASE_URL = import.meta.env.VITE_API_URL || 'http://localhost:8082/api'

const ofertas = ref([])
const catalogoNacional = ref([])
const ongsDisponibles = ref([])
const miOng = ref('')

const ofertaSeleccionadaId = ref(null)
const cargando = ref(true)
const errorCarga = ref('')

const formulario = ref({
	recursoOfrecido: '',
	cantidadOfrecida: 1,
	observaciones: '',
	recursoNacionalId: null,
	esConsumible: false
})

const finalizando = ref(false)
const guardando = ref(false)
const mensajeGuardado = ref('')
const errorGuardar = ref('')

const ongInvitadaNombre = ref('')
const invitando = ref(false)
const mensajeInvitacion = ref('')
const errorInvitacion = ref('')

const historial = ref([])
const cargandoHistorial = ref(false)
const errorHistorial = ref('')

const usuarioActual = computed(() => {
	const token = localStorage.getItem('auth_token')
	if (!token) return ''

	try {
		return JSON.parse(atob(token.split('.')[1])).sub || ''
	} catch {
		return ''
	}
})

const ongsAliadasDisponibles = computed(() => {
	const base = ongsDisponibles.value

	return base.filter((o) => {
		if (o.usernameResponsable && usuarioActual.value) {
			return o.usernameResponsable.toLowerCase() !== usuarioActual.value.toLowerCase()
		}
		return true
	})
})

const ofertasVisibles = computed(() =>
	ofertas.value.filter(
		(oferta) =>
			oferta.estado !== 'RECHAZADA' &&
			!(oferta.emergenciaEstado === 'FINALIZADA' && oferta.estado === 'REGISTRADA')
	)
)

const ofertaSeleccionada = computed(() =>
	ofertasVisibles.value.find(
		oferta => oferta.id === ofertaSeleccionadaId.value
	)
)

const esTitular = computed(() =>
	Boolean(
		ofertaSeleccionada.value &&
		ofertaSeleccionada.value.ongUsuario === usuarioActual.value
	)
)

const miParticipacion = computed(() => {
	if (!ofertaSeleccionada.value || esTitular.value) return null

	return (ofertaSeleccionada.value.participantes || []).find(
		(p) => p.ongUsuario === usuarioActual.value && p.estado === 'ACEPTADA'
	) || null
})

const esEditable = computed(() =>
	Boolean(
		ofertaSeleccionada.value &&
		ofertaSeleccionada.value.estado === 'REGISTRADA'
	)
)

const puedeFinalizar = computed(() =>
	Boolean(
		ofertaSeleccionada.value &&
		esTitular.value &&
		['ADJUDICADA', 'EN_EJECUCION'].includes(ofertaSeleccionada.value.estado)
	)
)

// Obtiene la ONG vinculada al usuario autenticado.
async function cargarMiOng() {
	const token = localStorage.getItem('auth_token')

	if (!token) {
		throw new Error('No se encontró el token de autenticación.')
	}

	const res = await fetch(`${API_BASE_URL}/ongs/mi-ong`, {
		headers: {
			Authorization: `Bearer ${token}`,
		},
	})

	if (!res.ok) {
		throw new Error('No se pudo obtener la ONG vinculada al usuario.')
	}

	const nombre = (await res.text()).trim()

	if (!nombre) {
		throw new Error('El usuario no tiene una ONG vinculada.')
	}

	miOng.value = nombre
}

// Carga el catálogo y filtra exclusivamente los recursos de la ONG actual.
async function cargarCatalogoPropio() {
	if (!miOng.value.trim()) {
		catalogoNacional.value = []
		return
	}

	const recursos = await getRecursosDisponibles()

	const listaRecursos = Array.isArray(recursos) ? recursos : []
	const nombreBuscado = miOng.value.trim().toLowerCase()

	catalogoNacional.value = listaRecursos.filter(
		(recurso) =>
			(recurso.ongNombre || '').trim().toLowerCase() === nombreBuscado
	)
}

function seleccionarOferta(oferta) {
	ofertaSeleccionadaId.value = oferta.id

	const propio = oferta.ongUsuario !== usuarioActual.value
		? (oferta.participantes || []).find(
			(p) => p.ongUsuario === usuarioActual.value && p.estado === 'ACEPTADA'
		)
		: null

	formulario.value = {
		recursoOfrecido: propio ? propio.recursoOfrecido : oferta.recursoOfrecido,
		cantidadOfrecida: propio ? propio.cantidadOfrecida : oferta.cantidadOfrecida,
		observaciones: oferta.observaciones ?? '',
		recursoNacionalId: propio
			? (propio.recursoNacionalId ?? null)
			: (oferta.recursoNacionalId ?? null),
		esConsumible: propio
			? Boolean(propio.esConsumible)
			: Boolean(oferta.esConsumible)
	}

	mensajeGuardado.value = ''
	errorGuardar.value = ''
	mensajeInvitacion.value = ''
	errorInvitacion.value = ''
	ongInvitadaNombre.value = ''

	void cargarHistorial(oferta.id)
}

async function enviarInvitacionConsorcio() {
	if (!ofertaSeleccionada.value) return

	errorInvitacion.value = ''
	mensajeInvitacion.value = ''

	if (!ongInvitadaNombre.value.trim()) {
		errorInvitacion.value = 'Seleccioná una ONG aliada para invitar.'
		return
	}

	invitando.value = true

	try {
		const creada = await invitarConsorcio(ofertaSeleccionada.value.id, {
			ongNombre: ongInvitadaNombre.value.trim()
		})

		const listaActual = ofertaSeleccionada.value.participantes || []

		ofertaSeleccionada.value.participantes = [...listaActual, creada]
		ongInvitadaNombre.value = ''

		mensajeInvitacion.value =
			`Invitación enviada a ${creada.ongNombre} (${creada.ongUsuario}).`
	} catch (err) {
		errorInvitacion.value = err.message || 'No se pudo enviar la invitación.'
	} finally {
		invitando.value = false
	}
}

async function cargarHistorial(ofertaId) {
	cargandoHistorial.value = true
	historial.value = []
	errorHistorial.value = ''

	try {
		const datos = await getHistorialOferta(ofertaId)

		if (ofertaSeleccionadaId.value === ofertaId) {
			historial.value = Array.isArray(datos) ? datos : []
		}
	} catch (err) {
		if (ofertaSeleccionadaId.value === ofertaId) {
			errorHistorial.value =
				err.message || 'Error al consultar el historial.'
		}
	} finally {
		if (ofertaSeleccionadaId.value === ofertaId) {
			cargandoHistorial.value = false
		}
	}
}

function formatearEstadoOferta(estado) {
	const estados = {
		REGISTRADA: 'Registrada',
		ADJUDICADA: 'Adjudicada',
		EN_EJECUCION: 'En ejecución',
		FINALIZADA: 'Finalizada',
		RECHAZADA: 'No seleccionada',
	}

	return estados[estado] || estado || 'Registrada'
}

async function marcarComoFinalizada() {
	if (!ofertaSeleccionada.value) return

	const ofertaId = ofertaSeleccionada.value.id

	finalizando.value = true
	mensajeGuardado.value = ''
	errorGuardar.value = ''

	try {
		const res = await finalizarOferta(ofertaId)

		const indice = ofertas.value.findIndex((o) => o.id === ofertaId)

		if (indice !== -1) {
			ofertas.value[indice] = {
				...ofertas.value[indice],
				estado: res.estado || 'FINALIZADA',
				fechaFinalizacion: res.fechaFinalizacion,
			}
		}

		mensajeGuardado.value =
			res.mensaje || 'Actividad marcada como finalizada en Bonita BPM.'
	} catch (err) {
		errorGuardar.value =
			err.message || 'No se pudo finalizar la actividad.'
	} finally {
		finalizando.value = false
	}
}

async function guardarCambios() {
	if (!ofertaSeleccionada.value) return

	const ofertaId = ofertaSeleccionada.value.id
	const recurso = formulario.value.recursoOfrecido.trim()
	const cantidad = Number(formulario.value.cantidadOfrecida)
	const observaciones = formulario.value.observaciones
	const recursoNacionalId = formulario.value.recursoNacionalId
	const esConsumible = Boolean(formulario.value.esConsumible)

	if (!recurso) {
		errorGuardar.value = 'El recurso ofrecido es obligatorio.'
		return
	}

	if (!Number.isInteger(cantidad) || cantidad < 1) {
		errorGuardar.value =
			'La cantidad debe ser un entero mayor o igual que uno.'
		return
	}

	// Si se seleccionó un recurso, debe pertenecer al catálogo propio.
	if (recursoNacionalId) {
		const recursoPropio = catalogoNacional.value.find(
			(r) => r.id === Number(recursoNacionalId)
		)

		if (!recursoPropio) {
			errorGuardar.value =
				'El recurso seleccionado no pertenece al inventario de tu organización.'
			return
		}

		if (cantidad > recursoPropio.cantidadDisponible) {
			errorGuardar.value =
				`La cantidad supera tu stock disponible (${recursoPropio.cantidadDisponible}).`
			return
		}
	}

	guardando.value = true
	mensajeGuardado.value = ''
	errorGuardar.value = ''

	try {
		const actualizada = await actualizarOferta(ofertaId, {
			recursoOfrecido: recurso,
			cantidadOfrecida: cantidad,
			observaciones,
			recursoNacionalId,
			esConsumible
		})

		if (!actualizada || actualizada.id == null) {
			throw new Error(
				'El servidor no devolvió los datos de la oferta actualizada.'
			)
		}

		const indice = ofertas.value.findIndex(
			oferta => oferta.id === actualizada.id
		)

		if (indice !== -1) {
			ofertas.value[indice] = actualizada
		}

		if (ofertaSeleccionadaId.value === ofertaId) {
			const propioActualizado = actualizada.ongUsuario !== usuarioActual.value
				? (actualizada.participantes || []).find(
					(p) => p.ongUsuario === usuarioActual.value && p.estado === 'ACEPTADA'
				)
				: null

			formulario.value = {
				recursoOfrecido: propioActualizado
					? propioActualizado.recursoOfrecido
					: actualizada.recursoOfrecido,
				cantidadOfrecida: propioActualizado
					? propioActualizado.cantidadOfrecida
					: actualizada.cantidadOfrecida,
				observaciones: actualizada.observaciones ?? '',
				recursoNacionalId: propioActualizado
					? (propioActualizado.recursoNacionalId ?? null)
					: (actualizada.recursoNacionalId ?? null),
				esConsumible: propioActualizado
					? Boolean(propioActualizado.esConsumible)
					: Boolean(actualizada.esConsumible)
			}

			mensajeGuardado.value = 'Cambios guardados correctamente.'

			await cargarHistorial(ofertaId)
		}
	} catch (err) {
		if (ofertaSeleccionadaId.value === ofertaId) {
			errorGuardar.value =
				err.message || 'No se pudieron guardar los cambios.'
		}
	} finally {
		guardando.value = false
	}
}

function formatearFecha(fecha) {
	if (!fecha) return ''

	const fechaConvertida = new Date(fecha)

	if (Number.isNaN(fechaConvertida.getTime())) {
		return fecha
	}

	return fechaConvertida.toLocaleString('es-AR')
}

onMounted(async () => {
	try {
		// Primero identificamos la ONG autenticada.
		await cargarMiOng()

		// Después cargamos el catálogo ya filtrado.
		const [datosOfertas, datosOngs] = await Promise.all([
			getOfertas(),
			getOngsDisponibles().catch(() => [])
		])

		ofertas.value = Array.isArray(datosOfertas) ? datosOfertas : []
		ongsDisponibles.value = Array.isArray(datosOngs) ? datosOngs : []

		await cargarCatalogoPropio()

	} catch (err) {
		console.error('Error al cargar ofertas:', err)
		errorCarga.value = err.message || 'No se pudieron cargar las ofertas.'
	} finally {
		cargando.value = false
	}
})
</script>

<template>
	<main class="ong-view">
		<div class="ong-view-inner">
			<p class="eyebrow">
				Portal de organizaciones <span>/</span> Seguimiento
			</p>

			<h1>Editar ofertas</h1>

			<p>
				Revisá el estado de tus ofertas y seleccioná una para
				consultar o modificar sus datos.
			</p>

			<div v-if="cargando" class="message">
				Cargando ofertas...
			</div>

			<div v-else-if="errorCarga" class="message error-message">
				{{ errorCarga }}
			</div>

			<div v-else-if="ofertasVisibles.length === 0" class="message">
				No hay ofertas registradas.
			</div>

			<div v-else class="offers-layout">
				<section class="offers-list">
					<h2>Ofertas registradas</h2>

					<button
						v-for="oferta in ofertasVisibles"
						:key="oferta.id"
						type="button"
						class="offer-item"
						:class="{
							selected: oferta.id === ofertaSeleccionadaId
						}"
						@click="seleccionarOferta(oferta)"
					>
						<strong>{{ oferta.recursoOfrecido }}</strong>

						<span>
							Cantidad total: {{ oferta.cantidadOfrecida }}
						</span>

						<small>
							{{ oferta.ongNombre }} · {{ formatearEstadoOferta(oferta.estado) }}
							<template v-if="oferta.recursoNacionalId">
								· Nacional #{{ oferta.recursoNacionalId }}
							</template>
						</small>
					</button>
				</section>

				<section
					v-if="ofertaSeleccionada"
					class="offer-edit"
				>
					<h2>
						{{ esTitular ? 'Detalle de la oferta' : 'Tu aporte en el consorcio' }}
					</h2>

					<p v-if="!esTitular && miParticipacion" class="history-message">
						Participás como organización aliada en la oferta de
						<strong>{{ ofertaSeleccionada.ongNombre }}</strong>.
					</p>

					<label>
						Estado actual
						<input
							type="text"
							:value="formatearEstadoOferta(ofertaSeleccionada.estado)"
							readonly
						>
					</label>

					<div
						v-if="!esEditable"
						class="feedback-message warning-message"
					>
						{{
							ofertaSeleccionada.estado === 'RECHAZADA'
								? 'No es posible modificar la oferta porque no fue seleccionada en la adjudicación.'
								: 'No es posible modificar la oferta debido a que ya fue aceptada.'
						}}
					</div>

					<label>
						{{ esTitular ? 'Recurso ofrecido' : 'Recurso que aporta tu organización' }}
						<input
							v-model="formulario.recursoOfrecido"
							type="text"
							:readonly="!esEditable"
							required
						>
					</label>

					<label>
						Recurso del Catálogo Nacional
						<select
							v-model="formulario.recursoNacionalId"
							:disabled="!esEditable"
						>
							<option :value="null">
								Sin vinculación nacional
							</option>
							<option
								v-for="rec in catalogoNacional"
								:key="rec.id"
								:value="rec.id"
							>
								{{ rec.tipoRecurso }} — {{ rec.ongNombre }} (Disp: {{ rec.cantidadDisponible }})
							</option>
						</select>
					</label>

					<label
						v-if="formulario.recursoNacionalId"
						class="checkbox-label"
					>
						<input
							v-model="formulario.esConsumible"
							type="checkbox"
							:disabled="!esEditable"
						>
						<span>
							Recurso consumible (descuenta del stock total al finalizar)
						</span>
					</label>

					<label>
						{{ esTitular ? 'Cantidad ofrecida' : 'Cantidad que aporta tu organización' }}
						<input
							v-model.number="formulario.cantidadOfrecida"
							type="number"
							min="1"
							step="1"
							:readonly="!esEditable"
							required
						>
					</label>

					<label>
						Observaciones
						<textarea
							v-model="formulario.observaciones"
							rows="4"
							:readonly="!esEditable || !esTitular"
						></textarea>
					</label>

					<p
						v-if="mensajeGuardado"
						class="feedback-message success-message"
					>
						{{ mensajeGuardado }}
					</p>

					<p
						v-if="errorGuardar"
						class="feedback-message error-message"
					>
						{{ errorGuardar }}
					</p>

					<div class="offer-actions">
						<button
							v-if="esEditable"
							type="button"
							class="primary-button"
							:disabled="guardando || finalizando"
							@click="guardarCambios"
						>
							{{ guardando ? 'Guardando...' : 'Guardar cambios' }}
						</button>

						<button
							v-if="puedeFinalizar"
							type="button"
							class="finish-button"
							:disabled="guardando || finalizando"
							@click="marcarComoFinalizada"
						>
							{{ finalizando ? 'Finalizando en Bonita...' : 'Marcar actividad como finalizada' }}
						</button>
					</div>

					<section class="history-block">
						<h3>
							Consorcio colaborativo
							<span v-if="ofertaSeleccionada.esConsorcio">· Activo</span>
						</h3>

						<p
							v-if="!ofertaSeleccionada.participantes || ofertaSeleccionada.participantes.length === 0"
							class="history-message"
						>
							Esta oferta aún no tiene otras ONGs invitadas.
						</p>

						<ul v-else class="history-list">
							<li
								v-for="part in ofertaSeleccionada.participantes"
								:key="part.id"
								class="history-item"
							>
								<p>
									<strong>{{ part.ongNombre }}</strong> ({{ part.ongUsuario }}) —
									<strong>{{ part.estado }}</strong>
								</p>
								<p v-if="part.estado === 'ACEPTADA'">
									Aporte: {{ part.cantidadOfrecida }} × {{ part.recursoOfrecido }}
								</p>
							</li>
						</ul>

						<div
							v-if="esTitular && ofertaSeleccionada.estado === 'REGISTRADA'"
							class="invite-box"
						>
							<h4>Invitar ONG aliada</h4>

							<label>
								Organización aliada
								<select v-model="ongInvitadaNombre">
									<option value="" disabled>-- Seleccioná una organización --</option>
									<option
										v-for="ong in ongsAliadasDisponibles"
										:key="ong.id || ong.nombre"
										:value="ong.nombre"
									>
										{{ ong.nombre }}{{ ong.nivelCertificacion ? ` (${ong.nivelCertificacion})` : '' }}
									</option>
								</select>
							</label>

							<p v-if="mensajeInvitacion" class="feedback-message success-message">
								{{ mensajeInvitacion }}
							</p>
							<p v-if="errorInvitacion" class="feedback-message error-message">
								{{ errorInvitacion }}
							</p>

							<button
								type="button"
								class="secondary-button"
								:disabled="invitando || !ongInvitadaNombre"
								@click="enviarInvitacionConsorcio"
							>
								{{ invitando ? 'Enviando invitación...' : '+ Invitar al consorcio' }}
							</button>
						</div>
					</section>

					<section class="history-block">
						<h3>Historial de modificaciones</h3>

						<p
							v-if="cargandoHistorial"
							class="history-message"
						>
							Cargando historial...
						</p>

						<p
							v-else-if="errorHistorial"
							class="history-message error-message"
						>
							{{ errorHistorial }}
						</p>

						<p
							v-else-if="historial.length === 0"
							class="history-message"
						>
							Esta oferta todavía no tiene modificaciones
							registradas.
						</p>

						<ul
							v-else
							class="history-list"
						>
							<li
								v-for="version in historial"
								:key="version.id"
								class="history-item"
							>
								<p>
									<strong>Fecha:</strong>
									{{ formatearFecha(version.fechaModificacion) }}
								</p>

								<p>
									<strong>Recurso:</strong>
									{{ version.recursoOfrecido }}
								</p>

								<p>
									<strong>Cantidad anterior:</strong>
									{{ version.cantidadOfrecida }}
								</p>

								<p>
									<strong>Observaciones anteriores:</strong>
									{{ version.observaciones || 'Sin observaciones' }}
								</p>
							</li>
						</ul>
					</section>
				</section>
			</div>

			<RouterLink to="/ong" class="back-link">
				Volver al panel principal
			</RouterLink>
		</div>
	</main>
</template>

<style scoped>
.primary-button,
.secondary-button {
	display: inline-flex;
	align-items: center;
	justify-content: center;
	min-height: 40px;
	padding: 0 18px;
	border-radius: 4px;
	font-family: inherit;
	font-size: 12px;
	font-weight: 700;
	text-decoration: none;
	cursor: pointer;
	box-sizing: border-box;
}

.primary-button {
	border: 1px solid #52785f;
	background: #52785f;
	color: #fff;
}

.primary-button:hover:not(:disabled) {
	background: #44694f;
}

.secondary-button {
	border: 1px solid #d4dbd6;
	background: #fff;
	color: #52785f;
}

.secondary-button:hover:not(:disabled) {
	background: #f4f6f3;
}

.primary-button:disabled,
.secondary-button:disabled {
	opacity: 0.6;
	cursor: not-allowed;
}

.ong-view {
	min-height: 100vh;
	padding: 48px 24px;
	color: #1b2b26;
	background: #f0f2ee;
	font-family: "Aptos", "Segoe UI", sans-serif;
}

.ong-view-inner {
	width: min(760px, 100%);
	margin: 0 auto;
	padding: 40px;
	background: #fffefa;
	box-shadow: 0 12px 36px #23352b12;
}

.eyebrow {
	color: #718078;
	font-size: 10px;
	font-weight: 750;
	letter-spacing: .12em;
	text-transform: uppercase;
}

.eyebrow span {
	margin: 0 5px;
	color: #b1bab3;
}

h1 {
	margin: 12px 0 8px;
	font-family: Georgia, serif;
	font-size: 36px;
	font-weight: 400;
}

p {
	color: #718078;
	font-size: 13px;
}

.back-link {
	display: inline-block;
	margin-top: 22px;
	color: #52785f;
	font-size: 12px;
	text-decoration: none;
}

.offers-layout {
	margin-top: 30px;
	display: grid;
	grid-template-columns: 280px 1fr;
	gap: 24px;
}

.offers-list,
.offer-edit {
	min-width: 0;
	padding: 22px;
	border: 1px solid #e4e9e3;
	background: #fffefa;
}

.offers-list h2,
.offer-edit h2 {
	margin: 0 0 18px;
	color: #2d4439;
	font-family: Georgia, serif;
	font-size: 20px;
	font-weight: 400;
}

.offer-item {
	width: 100%;
	margin-bottom: 10px;
	padding: 14px;
	display: flex;
	flex-direction: column;
	align-items: flex-start;
	gap: 4px;
	border: 1px solid #e4e9e3;
	background: #fffefa;
	color: #2d4439;
	text-align: left;
	cursor: pointer;
}

.offer-item:hover,
.offer-item.selected {
	border-color: #b8c9bc;
	background: #f2f6f2;
}

.offer-item strong {
	font-size: 12px;
}

.offer-item span {
	color: #537b62;
	font-size: 11px;
}

.offer-item small {
	color: #8a958d;
	font-size: 9px;
}

.offer-edit {
	display: flex;
	flex-direction: column;
	gap: 16px;
}

.offer-edit label {
	display: flex;
	flex-direction: column;
	gap: 6px;
	color: #718078;
	font-size: 10px;
	font-weight: 700;
}

.offer-edit .checkbox-label {
	flex-direction: row;
	align-items: flex-start;
	gap: 8px;
	padding: 10px;
	border: 1px solid #e4e9e3;
	background: #f8f9f6;
	font-size: 11px;
	line-height: 1.4;
	cursor: pointer;
}

.offer-edit .checkbox-label input[type="checkbox"] {
	width: 15px;
	height: 15px;
	margin-top: 1px;
	accent-color: #52785f;
	flex-shrink: 0;
}

.offer-edit input,
.offer-edit select,
.offer-edit textarea {
	width: 100%;
	padding: 10px;
	border: 1px solid #d8e0d9;
	background: #fffefa;
	color: #2d4439;
	font: inherit;
	box-sizing: border-box;
}

.offer-edit input[readonly],
.offer-edit select:disabled {
	background: #f0f2ee;
	color: #718078;
}

.feedback-message {
	margin: 0;
	line-height: 1.5;
}

.success-message {
	color: #426c4e;
}

.error-message {
	color: #9a5d50;
}

.invite-box {
	margin-top: 14px;
	padding: 14px;
	border: 1px solid #d8e0d9;
	background: #f8f9f6;
	display: flex;
	flex-direction: column;
	gap: 10px;
}

.invite-box h4 {
	margin: 0;
	color: #2d4439;
	font-family: Georgia, serif;
	font-size: 14px;
	font-weight: 400;
}

.history-block {
	margin-top: 8px;
	padding-top: 20px;
	border-top: 1px solid #e4e9e3;
}

.history-block h3 {
	margin: 0 0 14px;
	color: #2d4439;
	font-family: Georgia, serif;
	font-size: 17px;
	font-weight: 400;
}

.history-message {
	margin: 0;
	font-size: 12px;
	line-height: 1.5;
}

.history-list {
	margin: 0;
	padding: 0;
	list-style: none;
}

.history-item {
	margin-top: 10px;
	padding: 12px;
	border: 1px solid #e4e9e3;
	background: #f8f9f6;
	overflow-wrap: anywhere;
}

.history-item:first-child {
	margin-top: 0;
}

.history-item p {
	margin: 4px 0;
	font-size: 11px;
	line-height: 1.5;
}

.history-item strong {
	color: #52665a;
}

.message {
	margin-top: 25px;
	padding: 16px;
	color: #718078;
	font-size: 12px;
	border: 1px solid #e4e9e3;
	background: #fffefa;
}

.offer-actions {
	display: flex;
	flex-wrap: wrap;
	gap: 10px;
}

.finish-button {
	display: inline-flex;
	align-items: center;
	justify-content: center;
	min-height: 40px;
	padding: 0 18px;
	border: 1px solid #173b32;
	border-radius: 4px;
	background: #173b32;
	color: #fffefa;
	font-family: inherit;
	font-size: 12px;
	font-weight: 700;
	cursor: pointer;
}

.finish-button:hover:not(:disabled) {
	background: #245145;
}

.finish-button:disabled {
	opacity: 0.6;
	cursor: not-allowed;
}

@media (max-width: 700px) {
	.ong-view {
		padding: 24px 12px;
	}

	.ong-view-inner {
		padding: 24px 18px;
	}

	.offers-layout {
		grid-template-columns: 1fr;
	}
}
</style>