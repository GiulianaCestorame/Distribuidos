<template>
	<main class="ong-view">
		<header class="topbar">
			<RouterLink class="brand-lockup" to="/" aria-label="RescueSync, volver al acceso">
				<span class="brand-mark" aria-hidden="true">R</span>
				<span>RescueSync</span>
			</RouterLink>
		</header>

		<div class="ong-view-inner">
			<p class="eyebrow">
				Portal de organizaciones <span>/</span> Novedades
			</p>

			<h1>Notificaciones</h1>

			<p class="intro">
				Consultá las convocatorias disponibles, respondé invitaciones
				a consorcios y cerrá tus actividades adjudicadas al finalizarlas.
			</p>

			<!-- SECCIÓN 01: CONVOCATORIAS ABIERTAS -->
			<section class="notifications-section">
				<div class="section-header">
					<div>
						<p class="section-kicker">Actividad reciente</p>
						<h2>Convocatorias abiertas</h2>
					</div>

					<span class="section-index">01</span>
				</div>

				<div v-if="cargando" class="status-message">
					Cargando convocatorias...
				</div>

				<div v-else-if="error" class="status-message error-message">
					<strong>No se pudieron cargar las convocatorias.</strong>
					<p>{{ error }}</p>

					<button
						type="button"
						class="primary-button"
						@click="cargarConvocatorias"
					>
						Reintentar
					</button>
				</div>

				<div
					v-else-if="convocatorias.length === 0"
					class="empty-state"
				>
					<strong>No hay convocatorias abiertas.</strong>
					<p>
						Cuando una emergencia tenga su convocatoria abierta,
						aparecerá acá para que puedas consultar las necesidades
						y preparar una oferta.
					</p>
				</div>

				<div v-else class="notification-list">
					<article
						v-for="emergencia in convocatorias"
						:key="emergencia.id"
						class="notification-item"
					>
						<span
							class="notification-icon notification-icon-amber"
							aria-hidden="true"
						>
							!
						</span>

						<div class="notification-content">
							<strong>Convocatoria disponible</strong>

							<p>
								Hay una convocatoria abierta para la emergencia
								en {{ emergencia.zonaAfectada }}.
							</p>

							<p v-if="emergencia.descripcion">
								{{ emergencia.descripcion }}
							</p>

							<div class="notification-details">
								<span>
									Emergencia #{{ emergencia.id }}
								</span>

								<span>
									Gravedad:
									{{ emergencia.nivelGravedad || 'No especificada' }}
								</span>

								<span>
									{{ emergencia.lotes?.length ?? 0 }}
									{{ emergencia.lotes?.length === 1 ? 'lote' : 'lotes' }}
								</span>
							</div>
						</div>

						<span class="notification-status">
							Abierta
						</span>
					</article>
				</div>
			</section>

			<!-- SECCIÓN 02: INVITACIONES A CONSORCIOS -->
			<section class="notifications-section">
				<div class="section-header">
					<div>
						<p class="section-kicker">Trabajo colaborativo</p>
						<h2>Invitaciones a consorcios</h2>
					</div>

					<span class="section-index">02</span>
				</div>

				<p v-if="mensajeConsorcio" class="status-message success-message">
					{{ mensajeConsorcio }}
				</p>

				<p v-if="errorConsorcio" class="status-message error-message">
					{{ errorConsorcio }}
				</p>

				<div v-if="cargandoInvitaciones" class="status-message">
					Consultando invitaciones pendientes...
				</div>

				<div
					v-else-if="invitaciones.length === 0"
					class="empty-state"
				>
					<strong>No tenés invitaciones pendientes a consorcios.</strong>
					<p>
						Cuando otra ONG te invite a presentar una oferta conjunta
						para un lote de emergencia, podrás aceptarla o rechazarla desde acá.
					</p>
				</div>

				<div v-else class="notification-list">
					<article
						v-for="inv in invitaciones"
						:key="inv.id"
						class="consortium-card"
						:class="{ 'consortium-card-expired': esInvitacionVencida(inv) }"
					>
						<div class="notification-item consortium-header">
							<span
								class="notification-icon"
								:class="esInvitacionVencida(inv) ? 'notification-icon-red' : 'notification-icon-green'"
								aria-hidden="true"
							>
								{{ esInvitacionVencida(inv) ? '!' : '+' }}
							</span>

							<div class="notification-content">
								<strong>
									Invitación de {{ inv.ongTitularNombre }} ({{ inv.ongTitularUsuario }})
								</strong>

								<p>
									Te invitaron a conformar un consorcio para cubrir el lote
									<strong>{{ inv.loteNombre }}</strong> en la emergencia de
									<strong>{{ inv.emergenciaZona }}</strong>.
								</p>

								<div class="notification-details">
									<span>Oferta #{{ inv.ofertaId }}</span>
									<span>Recurso base: {{ inv.ofertaRecursoPrincipal }}</span>
									<span>Aporte actual: {{ inv.ofertaCantidadTotal }} {{ inv.loteUnidadMedida }}</span>
								</div>
							</div>

							<span
								class="notification-status"
								:class="{ 'status-expired': esInvitacionVencida(inv) }"
							>
								{{ esInvitacionVencida(inv) ? 'Vencida' : 'Pendiente' }}
							</span>
						</div>

						<div v-if="esInvitacionVencida(inv)" class="expired-box">
							<p class="expired-notice">
								<strong>La invitación venció:</strong>
								No se pueden aceptar invitaciones porque la convocatoria no está abierta.
							</p>

							<div class="consortium-actions">
								<button
									type="button"
									class="danger-button"
									:disabled="procesandoId === inv.id"
									@click="rechazar(inv)"
								>
									{{ procesandoId === inv.id ? 'Descartando...' : 'Descartar invitación' }}
								</button>
							</div>
						</div>

						<div v-else-if="invitacionActivaId === inv.id" class="accept-form">
							<h4>Definí el aporte de tu organización al consorcio</h4>

							<div class="accept-grid">
								<label>
									Recurso a aportar
									<input
										v-model="formRespuesta.recursoOfrecido"
										type="text"
										:placeholder="inv.loteNombre"
										required
									/>
								</label>

								<label>
									Cantidad ({{ inv.loteUnidadMedida }})
									<input
										v-model.number="formRespuesta.cantidadOfrecida"
										type="number"
										min="1"
										required
									/>
								</label>
							</div>

							<label class="full-field">
								Recurso del Catálogo Nacional (opcional)
								<select
									v-model="formRespuesta.recursoNacionalId"
									@change="onSeleccionarRecursoNacional"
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

							<label v-if="formRespuesta.recursoNacionalId" class="checkbox-inline">
								<input
									v-model="formRespuesta.esConsumible"
									type="checkbox"
								/>
								<span>Es insumo consumible (descuenta stock total al finalizar)</span>
							</label>

							<div class="consortium-actions">
								<button
									type="button"
									class="secondary-button"
									:disabled="procesandoId === inv.id"
									@click="cancelarAceptacion"
								>
									Cancelar
								</button>

								<button
									type="button"
									class="primary-button no-margin"
									:disabled="procesandoId === inv.id"
									@click="confirmarAceptacion(inv)"
								>
									{{ procesandoId === inv.id ? 'Confirmando...' : 'Confirmar y unirse al consorcio' }}
								</button>
							</div>
						</div>

						<div v-else class="consortium-actions">
							<button
								type="button"
								class="danger-button"
								:disabled="procesandoId === inv.id"
								@click="rechazar(inv)"
							>
								{{ procesandoId === inv.id ? 'Procesando...' : 'Rechazar' }}
							</button>

							<button
								type="button"
								class="primary-button no-margin"
								:disabled="procesandoId === inv.id"
								@click="abrirFormularioAceptar(inv)"
							>
								Aceptar invitación
							</button>
						</div>
					</article>
				</div>
			</section>

			<!-- SECCIÓN 03: ADJUDICACIONES Y CIERRE DE ACTIVIDAD -->
			<section class="notifications-section">
				<div class="section-header">
					<div>
						<p class="section-kicker">Adjudicaciones y cierre</p>
						<h2>Estado de tus ofertas</h2>
					</div>

					<span class="section-index">03</span>
				</div>

				<p v-if="mensajeAdjudicacion" class="status-message success-message">
					{{ mensajeAdjudicacion }}
				</p>

				<p v-if="errorAdjudicacion" class="status-message error-message">
					{{ errorAdjudicacion }}
				</p>

				<div v-if="cargandoOfertas" class="status-message">
					Consultando estado de tus ofertas...
				</div>

				<div v-else-if="errorOfertas" class="status-message error-message">
					<strong>No se pudo consultar el estado de tus ofertas.</strong>
					<p>{{ errorOfertas }}</p>
				</div>

				<div v-else-if="ofertasVisibles.length === 0" class="empty-state">
					<strong>Todavía no presentaste ofertas.</strong>
					<p>
						Cuando envíes propuestas para cubrir lotes de una emergencia,
						vas a recibir acá la notificación si resultan adjudicadas.
					</p>
				</div>

				<div v-else class="notification-list">
					<article
						v-for="oferta in ofertasVisibles"
						:key="oferta.id"
						class="notification-item"
						:class="{ 'offer-adjudicated-row': esAdjudicada(oferta) }"
					>
						<span
							class="notification-icon"
							:class="iconoClaseOferta(oferta)"
							aria-hidden="true"
						>
							{{ esAdjudicada(oferta) ? '✓' : '•' }}
						</span>

						<div class="notification-content">
							<strong>
								{{ tituloNotificacionOferta(oferta) }}
							</strong>

							<p>
								{{ descripcionNotificacionOferta(oferta) }}
							</p>

							<div class="notification-details">
								<span v-if="oferta.emergenciaId">
									Emergencia #{{ oferta.emergenciaId }} · {{ oferta.zonaAfectada }}
								</span>
								<span v-if="oferta.loteNombre">
									Lote: {{ oferta.loteNombre }}
								</span>
								<span>
									Aporte: {{ oferta.cantidadOfrecida }} {{ oferta.unidadMedida || 'unidades' }} ({{ oferta.recursoOfrecido }})
								</span>
								<span v-if="oferta.esConsorcio">
									Modalidad: Consorcio
								</span>
							</div>

							<div
								v-if="oferta.estado === 'ADJUDICADA' || oferta.estado === 'EN_EJECUCION'"
								class="offer-cta"
							>
								<button
									v-if="esTitularOferta(oferta)"
									type="button"
									class="finish-button"
									:disabled="finalizandoOfertaId === oferta.id"
									@click="cerrarActividadAdjudicada(oferta)"
								>
									{{ finalizandoOfertaId === oferta.id ? 'Finalizando actividad...' : 'Marcar actividad como finalizada' }}
								</button>

								<span v-else class="consortium-owner-note">
									Actividad en curso · El cierre lo confirma la ONG titular.
								</span>
							</div>
						</div>

						<span
							class="notification-status"
							:class="badgeClaseOferta(oferta)"
						>
							{{ etiquetaEstadoOferta(oferta) }}
						</span>
					</article>
				</div>
			</section>

			<RouterLink to="/ong" class="back-link">
				← Volver al panel principal
			</RouterLink>
		</div>
	</main>
</template>


<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { getConvocatorias } from '@/api/emergenciaService.js'
import { getRecursosDisponibles } from '@/api/inventarioService.js'
import {
	finalizarOferta,
	getMisInvitaciones,
	getOfertas,
	responderInvitacion,
} from '@/api/ofertaService.js'

const API_BASE_URL = import.meta.env.VITE_API_URL || 'http://localhost:8082/api'

const miOng = ref('')

const convocatorias = ref([])
const cargando = ref(false)
const error = ref('')

const invitaciones = ref([])
const catalogoNacional = ref([])
const cargandoInvitaciones = ref(false)
const procesandoId = ref(null)
const invitacionActivaId = ref(null)
const mensajeConsorcio = ref('')
const errorConsorcio = ref('')

const misOfertas = ref([])
const cargandoOfertas = ref(false)
const errorOfertas = ref('')
const finalizandoOfertaId = ref(null)
const mensajeAdjudicacion = ref('')
const errorAdjudicacion = ref('')

const usuarioActual = computed(() => {
	const token = localStorage.getItem('auth_token')
	if (!token) return ''

	try {
		return JSON.parse(atob(token.split('.')[1])).sub || ''
	} catch {
		return ''
	}
})

const formRespuesta = reactive({
	recursoOfrecido: '',
	cantidadOfrecida: 1,
	recursoNacionalId: null,
	esConsumible: false,
})

const ofertasVisibles = computed(() =>
	misOfertas.value.filter(
		(oferta) =>
			!(
				oferta.emergenciaEstado === 'FINALIZADA' &&
				(oferta.estado === 'RECHAZADA' || oferta.estado === 'REGISTRADA')
			)
	)
)

function esTitularOferta(oferta) {
	return Boolean(oferta.ongUsuario && oferta.ongUsuario === usuarioActual.value)
}

function esInvitacionVencida(inv) {
	return Boolean(
		inv.emergenciaEstado &&
		inv.emergenciaEstado !== 'CONVOCATORIA_ABIERTA'
	)
}

function esAdjudicada(oferta) {
	return ['ADJUDICADA', 'EN_EJECUCION', 'FINALIZADA'].includes(oferta.estado)
}

function esNoSeleccionada(oferta) {
	return (
		oferta.estado === 'RECHAZADA' ||
		(oferta.estado === 'REGISTRADA' && oferta.emergenciaEstado === 'ADJUDICADA')
	)
}

function tituloNotificacionOferta(oferta) {
	if (oferta.estado === 'ADJUDICADA') return '¡Tu oferta fue adjudicada por el Municipio!'
	if (oferta.estado === 'EN_EJECUCION') return 'Oferta adjudicada en ejecución'
	if (oferta.estado === 'FINALIZADA') return 'Actividad adjudicada finalizada'
	if (esNoSeleccionada(oferta)) return 'Oferta no seleccionada en la adjudicación'
	return 'Oferta registrada en evaluación'
}

function descripcionNotificacionOferta(oferta) {
	if (oferta.estado === 'ADJUDICADA') {
		return `El Municipio seleccionó la propuesta de ${oferta.ongNombre} para cubrir el lote "${oferta.loteNombre || '#' + oferta.loteId}". Marcá la actividad como finalizada cuando concluyas la entrega.`
	}
	if (oferta.estado === 'EN_EJECUCION') {
		return `La propuesta de ${oferta.ongNombre} se encuentra actualmente en ejecución.`
	}
	if (oferta.estado === 'FINALIZADA') {
		return 'La actividad fue marcada como completada y los recursos comprometidos fueron liberados.'
	}
	if (esNoSeleccionada(oferta)) {
		return `La emergencia en ${oferta.zonaAfectada || 'la zona'} ya fue adjudicada a otras propuestas.`
	}
	return `Tu propuesta para "${oferta.loteNombre || 'Lote #' + oferta.loteId}" está registrada y pendiente de adjudicación.`
}

function etiquetaEstadoOferta(oferta) {
	if (oferta.estado === 'ADJUDICADA') return 'Adjudicada'
	if (oferta.estado === 'EN_EJECUCION') return 'En ejecución'
	if (oferta.estado === 'FINALIZADA') return 'Finalizada'
	if (esNoSeleccionada(oferta)) return 'No seleccionada'
	return 'En evaluación'
}

function iconoClaseOferta(oferta) {
	if (esAdjudicada(oferta)) return 'notification-icon-green'
	if (esNoSeleccionada(oferta)) return 'notification-icon-red'
	return 'notification-icon-amber'
}

function badgeClaseOferta(oferta) {
	if (esAdjudicada(oferta)) return 'status-adjudicated'
	if (esNoSeleccionada(oferta)) return 'status-expired'
	return ''
}

function extraerMensajeError(err, fallback) {
	if (typeof err?.response?.data === 'string' && err.response.data.trim()) {
		return err.response.data
	}
	if (err?.response?.data?.message) {
		return err.response.data.message
	}
	return err?.message || fallback
}

// Obtiene la ONG vinculada al usuario autenticado.
async function cargarMiOng() {
	const token = localStorage.getItem('auth_token')
	if (!token) return

	try {
		const res = await fetch(`${API_BASE_URL}/ongs/mi-ong`, {
			headers: {
				Authorization: `Bearer ${token}`,
			},
		})

		if (!res.ok) {
			throw new Error('No se pudo obtener la ONG vinculada al usuario.')
		}

		const nombre = (await res.text()).trim()

		if (nombre) {
			miOng.value = nombre
		}
	} catch (err) {
		console.warn('No se pudo obtener la ONG vinculada al usuario:', err.message)
	}
}

async function cargarConvocatorias() {
	cargando.value = true
	error.value = ''

	try {
		const data = await getConvocatorias()

		if (!Array.isArray(data)) {
			throw new Error('La respuesta del backend no tiene el formato esperado.')
		}

		convocatorias.value = data
	} catch (err) {
		console.error('Error al cargar convocatorias:', err)

		error.value = extraerMensajeError(
			err,
			'No se pudo establecer conexión con el backend local.'
		)
	} finally {
		cargando.value = false
	}
}

// Carga las invitaciones y únicamente los recursos de la ONG autenticada.
async function cargarInvitaciones() {
	cargandoInvitaciones.value = true
	errorConsorcio.value = ''

	try {
		const [dataInv, dataRec] = await Promise.all([
			getMisInvitaciones(),
			getRecursosDisponibles()
		])

		invitaciones.value = Array.isArray(dataInv) ? dataInv : []

		const listaRecursos = Array.isArray(dataRec) ? dataRec : []

		if (!miOng.value.trim()) {
			catalogoNacional.value = []
			throw new Error(
				'No se pudo identificar la ONG vinculada a tu usuario. No se pueden mostrar los recursos.'
			)
		}

		const nombreBuscado = miOng.value.trim().toLowerCase()

		catalogoNacional.value = listaRecursos.filter(
			(recurso) =>
				(recurso.ongNombre || '').trim().toLowerCase() === nombreBuscado
		)
	} catch (err) {
		console.error('Error al cargar invitaciones:', err)

		errorConsorcio.value = extraerMensajeError(
			err,
			'No se pudieron consultar las invitaciones a consorcios.'
		)
	} finally {
		cargandoInvitaciones.value = false
	}
}

async function cargarMisOfertas() {
	cargandoOfertas.value = true
	errorOfertas.value = ''

	try {
		const data = await getOfertas()
		misOfertas.value = Array.isArray(data) ? data : []
	} catch (err) {
		errorOfertas.value = extraerMensajeError(
			err,
			'No se pudieron consultar tus ofertas.'
		)
	} finally {
		cargandoOfertas.value = false
	}
}

async function cerrarActividadAdjudicada(oferta) {
	finalizandoOfertaId.value = oferta.id
	mensajeAdjudicacion.value = ''
	errorAdjudicacion.value = ''

	try {
		const res = await finalizarOferta(oferta.id)

		const idx = misOfertas.value.findIndex((o) => o.id === oferta.id)

		if (idx !== -1) {
			misOfertas.value[idx] = {
				...misOfertas.value[idx],
				estado: res.estado || 'FINALIZADA',
				emergenciaEstado: res.emergenciaEstado || misOfertas.value[idx].emergenciaEstado,
				fechaFinalizacion: res.fechaFinalizacion,
			}
		}

		mensajeAdjudicacion.value =
			res.mensaje || 'Actividad marcada como finalizada y recursos liberados correctamente.'
	} catch (err) {
		errorAdjudicacion.value = extraerMensajeError(
			err,
			'No se pudo marcar la actividad como finalizada.'
		)
	} finally {
		finalizandoOfertaId.value = null
	}
}

function abrirFormularioAceptar(inv) {
	if (esInvitacionVencida(inv)) {
		errorConsorcio.value =
			'La invitación venció: No se pueden aceptar invitaciones porque la convocatoria no está abierta.'
		return
	}

	mensajeConsorcio.value = ''
	errorConsorcio.value = ''
	invitacionActivaId.value = inv.id

	formRespuesta.recursoOfrecido = inv.loteNombre || inv.ofertaRecursoPrincipal || ''
	formRespuesta.cantidadOfrecida = 1
	formRespuesta.recursoNacionalId = null
	formRespuesta.esConsumible = false
}

function cancelarAceptacion() {
	invitacionActivaId.value = null
	errorConsorcio.value = ''
}

function onSeleccionarRecursoNacional() {
	const rec = catalogoNacional.value.find(
		(recurso) => recurso.id === Number(formRespuesta.recursoNacionalId)
	)

	if (!rec) {
		formRespuesta.esConsumible = false
		return
	}

	formRespuesta.recursoOfrecido = rec.tipoRecurso

	const tipo = (rec.tipoRecurso || '').toLowerCase()

	formRespuesta.esConsumible =
		tipo.includes('alimento') ||
		tipo.includes('agua') ||
		tipo.includes('botiqu') ||
		tipo.includes('racion') ||
		tipo.includes('medicamento')
}

async function confirmarAceptacion(inv) {
	errorConsorcio.value = ''
	mensajeConsorcio.value = ''

	if (!formRespuesta.recursoOfrecido.trim()) {
		errorConsorcio.value = 'Indicá el recurso que tu organización va a aportar.'
		return
	}

	if (!formRespuesta.cantidadOfrecida || formRespuesta.cantidadOfrecida < 1) {
		errorConsorcio.value = 'La cantidad aportada debe ser al menos 1.'
		return
	}

	if (formRespuesta.recursoNacionalId) {
		const recursoSeleccionado = catalogoNacional.value.find(
			(recurso) => recurso.id === Number(formRespuesta.recursoNacionalId)
		)

		if (!recursoSeleccionado) {
			errorConsorcio.value = 'El recurso seleccionado no pertenece a tu inventario.'
			return
		}

		if (formRespuesta.cantidadOfrecida > recursoSeleccionado.cantidadDisponible) {
			errorConsorcio.value = `La cantidad supera tu stock disponible (${recursoSeleccionado.cantidadDisponible}).`
			return
		}
	}

	procesandoId.value = inv.id

	try {
		await responderInvitacion(inv.id, {
			aceptada: true,
			recursoOfrecido: formRespuesta.recursoOfrecido.trim(),
			cantidadOfrecida: formRespuesta.cantidadOfrecida,
			recursoNacionalId: formRespuesta.recursoNacionalId,
			esConsumible: formRespuesta.esConsumible,
		})

		invitaciones.value = invitaciones.value.filter(
			(item) => item.id !== inv.id
		)

		invitacionActivaId.value = null

		mensajeConsorcio.value =
			`Te uniste correctamente al consorcio de ${inv.ongTitularNombre} para el lote "${inv.loteNombre}".`

		await Promise.all([
			cargarMisOfertas(),
			cargarInvitaciones()
		])
	} catch (err) {
		const msg = extraerMensajeError(
			err,
			'No se pudo aceptar la invitación al consorcio.'
		)

		if (msg.toLowerCase().includes('convocatoria no está abierta')) {
			inv.emergenciaEstado = 'EVALUANDO'
			invitacionActivaId.value = null
			errorConsorcio.value = `La invitación venció: ${msg}`
		} else {
			errorConsorcio.value = msg
		}
	} finally {
		procesandoId.value = null
	}
}

async function rechazar(inv) {
	errorConsorcio.value = ''
	mensajeConsorcio.value = ''
	procesandoId.value = inv.id

	try {
		await responderInvitacion(inv.id, { aceptada: false })

		invitaciones.value = invitaciones.value.filter(
			(item) => item.id !== inv.id
		)

		if (invitacionActivaId.value === inv.id) {
			invitacionActivaId.value = null
		}

		mensajeConsorcio.value = esInvitacionVencida(inv)
			? `Invitación vencida de ${inv.ongTitularNombre} descartada.`
			: `Invitación de ${inv.ongTitularNombre} rechazada.`
	} catch (err) {
		errorConsorcio.value = extraerMensajeError(
			err,
			'No se pudo rechazar la invitación.'
		)
	} finally {
		procesandoId.value = null
	}
}

onMounted(async () => {
	// Primero identifica la ONG, luego carga y filtra sus recursos.
	await cargarMiOng()

	await Promise.all([
		cargarConvocatorias(),
		cargarInvitaciones(),
		cargarMisOfertas()
	])
})
</script>

<style scoped>
.topbar {
	height: 68px;
	padding: 0 max(28px, calc((100vw - 1120px) / 2));
	display: flex;
	align-items: center;
	gap: 24px;
	border-bottom: 1px solid #dce2dc;
	background: #fffefa;
}

.brand-lockup {
	display: inline-flex;
	align-items: center;
	gap: 10px;
	color: #173b32;
	font-size: 15px;
	font-weight: 750;
	text-decoration: none;
}

.brand-mark {
	width: 30px;
	height: 30px;
	display: grid;
	place-items: center;
	border: 1px solid #dfa04a99;
	color: #bb7c2f;
	font-family: Georgia, serif;
	font-size: 20px;
}

.ong-view {
	min-height: 100vh;
	padding: 0 24px 48px;
	color: #1b2b26;
	background: #f0f2ee;
	font-family: "Aptos", "Segoe UI", sans-serif;
}

.ong-view-inner {
	width: min(900px, 100%);
	margin: 0 auto;
	padding: 40px;
	background: #fffefa;
	box-shadow: 0 12px 36px #23352b12;
}

.eyebrow {
	margin: 0;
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

.intro {
	color: #718078;
	font-size: 13px;
	line-height: 1.55;
}

.notifications-section {
	margin-top: 30px;
	padding: 24px;
	border: 1px solid #e4e9e3;
	background: #fffefa;
}

.section-header {
	display: flex;
	justify-content: space-between;
	align-items: end;
	padding-bottom: 16px;
	border-bottom: 1px solid #e7ece7;
}

.section-kicker {
	margin: 0;
	color: #718078;
	font-size: 9px;
	font-weight: 750;
	letter-spacing: .12em;
	text-transform: uppercase;
}

.section-header h2 {
	margin: 6px 0 0;
	color: #2d4439;
	font-family: Georgia, serif;
	font-size: 20px;
	font-weight: 400;
}

.section-index {
	color: #a4aea6;
	font-family: Georgia, serif;
	font-size: 24px;
}

.notification-list {
	margin-top: 18px;
}

.notification-item {
	padding: 18px 0;
	display: flex;
	align-items: center;
	gap: 14px;
	border-bottom: 1px solid #e7ece7;
}

.notification-item:last-child {
	border-bottom: 0;
}

.offer-adjudicated-row {
	padding-left: 14px;
	padding-right: 14px;
	border-left: 3px solid #52785f;
	background: #f4f9f5;
}

.consortium-card {
	padding: 16px;
	margin-bottom: 14px;
	border: 1px solid #e4e9e3;
	background: #f8f9f6;
}

.consortium-card-expired {
	border-color: #ead1d1;
	background: #fbf7f7;
}

.consortium-header {
	padding: 0 0 14px;
	border-bottom: 1px solid #e4e9e3;
}

.expired-box {
	margin-top: 12px;
	display: flex;
	flex-wrap: wrap;
	align-items: center;
	justify-content: space-between;
	gap: 12px;
}

.expired-notice {
	margin: 0;
	padding: 8px 12px;
	border: 1px solid #ead1d1;
	border-radius: 4px;
	background: #f9eeee;
	color: #8b4d4d;
	font-size: 11px;
	line-height: 1.45;
}

.expired-box .consortium-actions {
	margin-top: 0;
	margin-left: auto;
}

.accept-form {
	margin-top: 14px;
	padding: 14px;
	border: 1px solid #dce2dc;
	background: #fffefa;
	display: flex;
	flex-direction: column;
	gap: 12px;
}

.accept-form h4 {
	margin: 0;
	color: #2d4439;
	font-family: Georgia, serif;
	font-size: 15px;
	font-weight: 400;
}

.accept-grid {
	display: grid;
	grid-template-columns: 1fr 160px;
	gap: 12px;
}

.accept-form label {
	display: flex;
	flex-direction: column;
	gap: 5px;
	color: #34443d;
	font-size: 11px;
	font-weight: 700;
}

.accept-form input,
.accept-form select {
	width: 100%;
	padding: 9px 11px;
	border: 1px solid #d4dbd6;
	border-radius: 4px;
	background: #fff;
	color: #26352f;
	font: inherit;
	font-size: 12px;
	box-sizing: border-box;
}

.accept-form .checkbox-inline {
	flex-direction: row;
	align-items: center;
	gap: 8px;
	font-weight: 600;
	cursor: pointer;
}

.accept-form .checkbox-inline input[type="checkbox"] {
	width: 15px;
	height: 15px;
	accent-color: #52785f;
}

.consortium-actions {
	margin-top: 14px;
	display: flex;
	justify-content: flex-end;
	gap: 10px;
}

.notification-icon {
	width: 35px;
	height: 35px;
	flex: 0 0 auto;
	display: grid;
	place-items: center;
	border-radius: 50%;
	font-family: Georgia, serif;
	font-weight: 700;
}

.notification-icon-amber {
	color: #a66e2f;
	background: #f7e8d0;
}

.notification-icon-green {
	color: #426c4e;
	background: #e3efe6;
}

.notification-icon-red {
	color: #8b4d4d;
	background: #f9eeee;
}

.notification-content {
	min-width: 0;
	flex: 1;
}

.notification-content strong {
	display: block;
	color: #2d4439;
	font-size: 12px;
}

.notification-content p {
	margin: 5px 0;
	color: #7b877f;
	font-size: 11px;
	line-height: 1.5;
}

.notification-details {
	margin-top: 10px;
	display: flex;
	flex-wrap: wrap;
	gap: 7px 14px;
	color: #718078;
	font-size: 10px;
}

.notification-status {
	padding: 5px 8px;
	color: #a66e2f;
	background: #f7e8d0;
	font-size: 9px;
	font-weight: 700;
	white-space: nowrap;
}

.status-adjudicated {
	color: #2f6a47;
	background: #dff0e4;
}

.status-expired {
	color: #8b4d4d;
	background: #f9eeee;
}

.offer-cta {
	margin-top: 12px;
}

.finish-button {
	padding: 10px 16px;
	border: 1px solid #173b32;
	border-radius: 4px;
	background: #173b32;
	color: #fffefa;
	font-family: inherit;
	font-size: 11px;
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

.consortium-owner-note {
	color: #6d7b73;
	font-size: 11px;
	font-style: italic;
}

.status-message,
.empty-state {
	padding: 20px;
	border: 1px solid #e4e9e3;
	background: #f5f7f4;
	color: #718078;
	font-size: 12px;
	line-height: 1.6;
}

.status-message {
	margin-top: 18px;
}

.status-message strong,
.empty-state strong {
	display: block;
	margin-bottom: 5px;
	color: #34443c;
	font-size: 12px;
}

.status-message p,
.empty-state p {
	margin: 5px 0 0;
}

.error-message {
	border-color: #ead1d1;
	background: #f9eeee;
	color: #8b4d4d;
}

.success-message {
	border-color: #d1e2d5;
	background: #edf5ef;
	color: #426c4e;
}

.primary-button,
.secondary-button,
.danger-button {
	margin-top: 14px;
	padding: 10px 16px;
	border-radius: 4px;
	font-family: inherit;
	font-size: 11px;
	font-weight: 700;
	cursor: pointer;
}

.no-margin {
	margin-top: 0;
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
	margin-top: 0;
	border: 1px solid #d4dbd6;
	background: #fff;
	color: #52785f;
}

.danger-button {
	margin-top: 0;
	border: 1px solid #dfc3be;
	background: #fff;
	color: #8b4d4d;
}

.danger-button:hover:not(:disabled) {
	background: #f9eeee;
}

.primary-button:disabled,
.secondary-button:disabled,
.danger-button:disabled {
	opacity: 0.6;
	cursor: not-allowed;
}

.back-link {
	display: inline-block;
	margin-top: 28px;
	color: #52785f;
	font-size: 12px;
	text-decoration: none;
}

.back-link:hover {
	text-decoration: underline;
}

@media (max-width: 700px) {
	.topbar {
		padding: 0 18px;
	}

	.ong-view {
		padding: 0 14px 30px;
	}

	.ong-view-inner {
		padding: 28px;
	}

	.notification-item {
		align-items: flex-start;
	}

	.notification-status {
		display: none;
	}

	.accept-grid {
		grid-template-columns: 1fr;
	}
}
</style>