<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
	adjudicarOfertas,
	getEmergencias,
	getOfertasValidadas,
} from '@/api/emergenciaService.js'

const router = useRouter()

// PROVISORIO: limpia los datos de sesión (auth_token, user_role)
function logout() {
	localStorage.clear()
	router.push('/')
}

const emergencias = ref([])
const emergenciaId = ref('')
const ofertas = ref([])
const seleccionadas = ref([])

const cargandoEmergencias = ref(true)
const cargandoOfertas = ref(false)
const adjudicando = ref(false)
const confirmando = ref(false)
const feedback = ref({ type: '', message: '' })

const emergenciaActual = computed(() =>
	emergencias.value.find((e) => String(e.id) === String(emergenciaId.value)) || null
)

const lotes = computed(() => emergenciaActual.value?.lotes || [])

function ofertasDelLote(loteId) {
	return ofertas.value.filter((o) => o.loteId === loteId)
}

function cantidadSeleccionada(loteId) {
	return ofertasDelLote(loteId)
		.filter((o) => seleccionadas.value.includes(o.id))
		.reduce((total, o) => total + (Number(o.cantidadOfrecida) || 0), 0)
}

function porcentaje(lote) {
	if (!lote.cantidadRequerida) return 0
	return Math.min(100, Math.round((cantidadSeleccionada(lote.id) / lote.cantidadRequerida) * 100))
}

const lotesSinCubrir = computed(() =>
	lotes.value.filter((l) => cantidadSeleccionada(l.id) < l.cantidadRequerida)
)

function limpiarFeedback() {
	feedback.value = { type: '', message: '' }
}

async function cargarEmergencias() {
	cargandoEmergencias.value = true
	limpiarFeedback()

	try {
		const data = await getEmergencias()
		emergencias.value = (Array.isArray(data) ? data : []).filter((e) =>
			['REGISTRADA', 'CON_LOTES', 'CONVOCATORIA_ABIERTA', 'EVALUANDO'].includes(e.estado)
		)
	} catch (err) {
		feedback.value = {
			type: 'error',
			message: err.message || 'No se pudieron cargar las emergencias.',
		}
	} finally {
		cargandoEmergencias.value = false
	}
}

async function seleccionarEmergencia() {
	ofertas.value = []
	seleccionadas.value = []
	confirmando.value = false
	cargandoOfertas.value = false
	limpiarFeedback()

	if (!emergenciaActual.value) return
	if (['REGISTRADA', 'CON_LOTES', 'CONVOCATORIA_ABIERTA'].includes(emergenciaActual.value.estado)) return

	const idPedido = emergenciaId.value
	cargandoOfertas.value = true

	try {
		const data = await getOfertasValidadas(emergenciaActual.value.id)
		if (idPedido === emergenciaId.value) {
			ofertas.value = Array.isArray(data) ? data : []
		}
	} catch (err) {
		if (idPedido === emergenciaId.value) {
			feedback.value = {
				type: 'error',
				message: err.message || 'No se pudieron cargar las ofertas validadas.',
			}
		}
	} finally {
		if (idPedido === emergenciaId.value) cargandoOfertas.value = false
	}
}

async function confirmarAdjudicacion() {
	if (!emergenciaActual.value || seleccionadas.value.length === 0) return

	adjudicando.value = true
	limpiarFeedback()

	try {
		await adjudicarOfertas(emergenciaActual.value.id, seleccionadas.value)

		const zona = emergenciaActual.value.zonaAfectada
		emergencias.value = emergencias.value.filter((e) => e.id !== emergenciaActual.value.id)
		emergenciaId.value = ''
		ofertas.value = []
		seleccionadas.value = []
		confirmando.value = false

		feedback.value = {
			type: 'success',
			message: `Adjudicación registrada para ${zona}. Se notificará a las ONG seleccionadas.`,
		}
	} catch (err) {
		feedback.value = {
			type: 'error',
			message: err.message || 'No se pudo registrar la adjudicación.',
		}
		confirmando.value = false
	} finally {
		adjudicando.value = false
	}
}

function formatearGravedad(g) {
	return { BAJA: 'Baja', MEDIA: 'Media', ALTA: 'Alta' }[g] || g
}

function estadoSinOfertas(e) {
	if (e.estado === 'REGISTRADA') return 'Convocatoria no abierta'
	if (e.estado === 'CON_LOTES') return 'Aún no hay ofertas: falta publicar la convocatoria'
	if (e.estado === 'CONVOCATORIA_ABIERTA') return 'La convocatoria sigue en curso'
	return ''
}

onMounted(cargarEmergencias)
</script>

<template>
	<main class="adj-page">
		<header class="topbar">
			<RouterLink class="brand-lockup" to="/municipalidad">
				<span class="brand-mark" aria-hidden="true">R</span>
				<span>RescueSync</span>
			</RouterLink>
			<button class="logout-button" @click="logout">Cerrar sesión</button>
		</header>

		<div class="page-content">
			<header class="page-heading">
				<div>
					<p class="eyebrow">Municipio <span>/</span> Adjudicación</p>
					<h1>Evaluar ofertas de ayuda</h1>
					<p class="page-intro">
						Ofertas que pasaron la validación nacional.
					</p>
				</div>
			</header>

			<p v-if="feedback.message" class="feedback" :class="feedback.type" role="status">
				{{ feedback.message }}
			</p>

			<section class="picker-section" aria-labelledby="picker-title">
				<div class="section-heading">
					<div>
						<p class="section-kicker">Emergencia</p>
						<h2 id="picker-title">Seleccioná qué emergencia evaluar</h2>
					</div>
				</div>

				<div v-if="cargandoEmergencias" class="empty-state">Cargando emergencias...</div>

				<div v-else-if="emergencias.length === 0" class="empty-state">
					<strong>No hay emergencias con ofertas para adjudicar</strong>
					Cuando termine la ventana de ofertas y se validen, vas a poder elegirlas desde acá.
				</div>

				<div v-else class="picker-row">
					<label for="emergencia">Emergencia en evaluación</label>
					<select id="emergencia" v-model="emergenciaId" @change="seleccionarEmergencia">
						<option value="" disabled>Elegí una emergencia</option>
						<option v-for="e in emergencias" :key="e.id" :value="e.id">
							#{{ e.id }} - {{ e.zonaAfectada }} (gravedad {{ formatearGravedad(e.nivelGravedad).toLowerCase() }})
							{{ estadoSinOfertas(e) ? ` - ${estadoSinOfertas(e)}` : ' - Ofertas listas para evaluar' }}
						</option>
					</select>
					<p v-if="emergenciaActual" class="emergency-meta">{{ emergenciaActual.descripcion }}</p>
				</div>
			</section>

			<template v-if="emergenciaActual">
				<section
					v-if="['REGISTRADA', 'CON_LOTES', 'CONVOCATORIA_ABIERTA'].includes(emergenciaActual.estado)"
					class="availability-state"
					aria-live="polite"
				>
					<p class="availability-title">{{ estadoSinOfertas(emergenciaActual) }}</p>
					<p v-if="emergenciaActual.estado === 'REGISTRADA'" class="availability-description">
						Esta emergencia está registrada y todavía no tiene lotes ni convocatoria abierta.
					</p>
					<p v-else-if="emergenciaActual.estado === 'CON_LOTES'" class="availability-description">
						Los lotes fueron cargados, pero falta publicar la convocatoria para recibir ofertas.
					</p>
					<p v-else class="availability-description">
						Las ofertas aparecerán cuando finalice la convocatoria y las ofertas estén validadas.
					</p>
				</section>

				<div v-else-if="cargandoOfertas" class="empty-state">Cargando ofertas validadas...</div>

				<template v-else>
					<section v-for="lote in lotes" :key="lote.id" class="lote-section">
						<div class="lote-head">
							<div>
								<p class="section-kicker">{{ lote.categoria }}</p>
								<h3>{{ lote.nombre }}</h3>
							</div>
							<span class="lote-need">Necesidad: {{ lote.cantidadRequerida }} {{ lote.unidadMedida }}</span>
						</div>

						<div class="coverage">
							<div class="coverage-label">
								<span>Cobertura con tu selección</span>
								<span>{{ cantidadSeleccionada(lote.id) }} / {{ lote.cantidadRequerida }} {{ lote.unidadMedida }}</span>
							</div>
							<div
								class="coverage-bar"
								:class="{ partial: porcentaje(lote) < 100 }"
								role="progressbar"
								:aria-valuenow="porcentaje(lote)"
								aria-valuemin="0"
								aria-valuemax="100"
							>
								<span :style="{ width: porcentaje(lote) + '%' }"></span>
							</div>
							<p v-if="seleccionadas.length && porcentaje(lote) < 100" class="coverage-note">
								Faltan {{ lote.cantidadRequerida - cantidadSeleccionada(lote.id) }} {{ lote.unidadMedida }} por cubrir.
							</p>
						</div>

						<p v-if="ofertasDelLote(lote.id).length === 0" class="empty-state">
							No hay ofertas validadas para este lote.
						</p>

						<ul v-else class="offer-list">
							<li v-for="oferta in ofertasDelLote(lote.id)" :key="oferta.id">
								<label class="offer-row" :class="{ selected: seleccionadas.includes(oferta.id) }">
									<input v-model="seleccionadas" type="checkbox" :value="oferta.id" @change="confirmando = false" />
									<span class="offer-body">
										<span class="offer-title">{{ oferta.ongNombre }}</span>
										<span class="offer-detail">
											{{ oferta.detalleRecursosConsorcio || oferta.recursoOfrecido }}
										</span>
										<span v-if="oferta.observaciones" class="offer-detail">{{ oferta.observaciones }}</span>
										<span v-if="oferta.observaciones" class="offer-detail">{{ oferta.observaciones }}</span>
										<span class="badges">
											<span v-if="oferta.esConsorcio" class="badge apoyo">
												Consorcio
											</span>
											<span v-if="oferta.nivelCompetencia" class="badge">
												Nivel {{ oferta.nivelCompetencia }}
											</span>
											<span v-if="oferta.nivelRiesgo" class="badge">
												Riesgo: {{ oferta.nivelRiesgo }}
											</span>
											<span v-if="oferta.tipoLote" class="badge" :class="{ apoyo: oferta.tipoLote === 'APOYO' }">
												{{ oferta.tipoLote === 'APOYO' ? 'Lote de apoyo' : 'Lote principal' }}
											</span>
											<span v-if="oferta.nivelHabilitacion" class="badge">
												Habilitación: {{ oferta.nivelHabilitacion }}
											</span>
										</span>
									</span>
									<span class="offer-qty">{{ oferta.cantidadOfrecida }} {{ lote.unidadMedida }}</span>
								</label>
							</li>
						</ul>
					</section>

					<div v-if="ofertas.length > 0" class="confirm-bar">
						<p v-if="!confirmando">
							{{ seleccionadas.length }}
							{{ seleccionadas.length === 1 ? 'oferta seleccionada' : 'ofertas seleccionadas' }}.
							<template v-if="seleccionadas.length && lotesSinCubrir.length">
								{{ lotesSinCubrir.length }} {{ lotesSinCubrir.length === 1 ? 'lote queda' : 'lotes quedan' }} con cobertura parcial.
							</template>
						</p>
						<p v-else>
							Vas a adjudicar {{ seleccionadas.length }}
							{{ seleccionadas.length === 1 ? 'oferta' : 'ofertas' }}. Se notificará a las ONG y esta acción no se puede deshacer.
						</p>

						<button v-if="!confirmando" type="button" class="btn btn-primary"
							:disabled="seleccionadas.length === 0" @click="confirmando = true">
							Revisar adjudicación
						</button>
						<template v-else>
							<button type="button" class="btn btn-secondary" :disabled="adjudicando" @click="confirmando = false">
								Volver
							</button>
							<button type="button" class="btn btn-primary" :disabled="adjudicando" @click="confirmarAdjudicacion">
								{{ adjudicando ? 'Adjudicando...' : 'Confirmar adjudicación' }}
							</button>
						</template>
					</div>

					<p v-else class="empty-state">
						<strong>Todavía no hay ofertas validadas para esta emergencia</strong>
						Si la validación sigue en curso, volvé a consultar en unos minutos.
					</p>
				</template>
			</template>
			<footer class="page-footer">
				<RouterLink class="back-link" to="/municipalidad">← Panel principal</RouterLink>
			</footer>
		</div>
	</main>
</template>

<style scoped>
:global(body) { margin: 0; }

.logout-button {
  margin-left: auto; /* Empuja el botón hacia la derecha */
  background: none;
  border: 1px solid #ccd6cd;
  padding: 8px 12px;
  border-radius: 4px;
  color: var(--forest);
  font-size: 12px;
  font-weight: 650;
  cursor: pointer;
}

.logout-button:hover {
  background: #eff3ee;
}
.adj-page, .adj-page * { box-sizing: border-box; }
.adj-page {
	--ink: #1b2b26;
	--muted: #718078;
	--forest: #173b32;
	--signal: #dfa04a;
	min-height: 100vh;
	color: var(--ink);
	background-color: #f0f2ee;
	background-image: radial-gradient(#c5cdc6 .65px, transparent .65px);
	background-size: 14px 14px;
	font-family: "Aptos", "Segoe UI", sans-serif;
}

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
	color: var(--forest);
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

.topbar-context {
	margin-left: auto;
	color: #66766d;
	font-size: 11px;
	font-weight: 650;
}

.status-dot {
	width: 7px;
	height: 7px;
	display: inline-block;
	border-radius: 50%;
	background: #4b956b;
	box-shadow: 0 0 0 4px #4b956b1c;
}

.avatar-button {
	width: 31px;
	height: 31px;
	border: 1px solid #ccd6cd;
	border-radius: 50%;
	color: var(--forest);
	background: #eff3ee;
	font-size: 9px;
	font-weight: 750;
}

.page-content {
	width: min(1050px, calc(100% - 48px));
	margin: 0 auto;
	padding: 42px 0 24px;
	animation: enter 420ms ease-out both;
}

.page-heading {
	margin-bottom: 25px;
	display: flex;
	align-items: end;
	justify-content: space-between;
	gap: 18px;
}

.eyebrow, .section-kicker {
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

.page-heading h1 {
	margin: 10px 0 6px;
	color: #24382f;
	font-family: Georgia, "Times New Roman", serif;
	font-size: 38px;
	font-weight: 400;
	line-height: 1.12;
}

.page-intro {
	margin: 0;
	color: var(--muted);
	font-size: 13px;
	line-height: 1.55;
}

.organization-status {
	display: flex;
	align-items: center;
	gap: 10px;
	padding-bottom: 4px;
}

.organization-status strong,
.organization-status small {
	display: block;
}

.organization-status strong {
	color: #47755a;
	font-size: 11px;
}

.organization-status small {
	margin-top: 3px;
	color: #87938a;
	font-size: 10px;
}

.alert-banner {
	margin-bottom: 30px;
	padding: 16px 20px;
	display: flex;
	align-items: center;
	gap: 13px;
	border-left: 3px solid var(--signal);
	background: #fffefa;
	box-shadow: 0 9px 28px #23352b0d;
}

.alert-icon {
	width: 25px;
	height: 25px;
	display: grid;
	place-items: center;
	border-radius: 50%;
	color: #a66e2f;
	background: #f7e8d0;
	font-family: Georgia, serif;
	font-weight: 700;
}

.alert-banner strong {
	color: #3c5045;
	font-size: 12px;
}

.alert-banner p {
	margin: 3px 0 0;
	color: #7b877f;
	font-size: 10px;
}

.alert-link {
	margin-left: auto;
	color: #537b62;
	font-size: 10px;
	font-weight: 700;
	text-decoration: none;
	white-space: nowrap;
}

.alert-link span,
.text-link span {
	margin-left: 5px;
	color: #b27a37;
}

.actions-section,
.activity-section {
	padding: 25px;
	background: #fffefa;
	box-shadow: 0 10px 30px #23352b0b;
}

.section-heading {
	padding-bottom: 17px;
	display: flex;
	justify-content: space-between;
	align-items: end;
	border-bottom: 1px solid #e7ece7;
}

.section-heading h2 {
	margin: 6px 0 0;
	color: #263b32;
	font-size: 17px;
	font-weight: 650;
}

.section-index {
	color: #a4aea6;
	font-family: Georgia, serif;
	font-size: 24px;
}

.action-grid {
	padding-top: 19px;
	display: grid;
	grid-template-columns: 1fr 1fr;
	gap: 12px;
}

.action-card {
	min-height: 145px;
	padding: 19px;
	position: relative;
	display: flex;
	align-items: flex-start;
	gap: 14px;
	border: 1px solid #e4e9e3;
	color: var(--ink);
	text-decoration: none;
	transition: transform .18s ease, box-shadow .18s ease, border-color .18s ease;
}

.action-card:hover {
	transform: translateY(-2px);
	border-color: #bacabd;
	box-shadow: 0 9px 18px #23352b10;
}

.action-icon {
	width: 35px;
	height: 35px;
	flex: 0 0 auto;
	display: grid;
	place-items: center;
	font-family: Georgia, serif;
	font-size: 20px;
}

.tone-amber .action-icon {
	color: #b7782f;
	background: #f8ecd8;
}

.tone-blue .action-icon {
	color: #54788c;
	background: #e4eef1;
}

.tone-green .action-icon {
	color: #4b8564;
	background: #e3efe6;
}

.tone-coral .action-icon {
	color: #aa6252;
	background: #f5e3de;
}

.action-copy {
	min-width: 0;
	display: grid;
	gap: 6px;
}

.action-eyebrow {
	color: #89958d;
	font-size: 9px;
	font-weight: 750;
	letter-spacing: .1em;
	text-transform: uppercase;
}

.action-copy strong {
	color: #2d4439;
	font-family: Georgia, serif;
	font-size: 20px;
	font-weight: 400;
}

.action-copy > span:last-child {
	max-width: 290px;
	color: #7a877f;
	font-size: 11px;
	line-height: 1.5;
}

.action-arrow {
	margin: 0 0 0 auto;
	color: #b27a37;
	font-size: 18px;
}

.activity-section {
	margin-top: 18px;
}

.text-link {
	color: #577a63;
	font-size: 10px;
	font-weight: 700;
	text-decoration: none;
}

.activity-grid {
	display: grid;
	grid-template-columns: repeat(3, 1fr);
}

.activity-item {
	padding: 22px 18px 4px 0;
	display: flex;
	align-items: center;
	gap: 12px;
	border-right: 1px solid #e7ece7;
}

.activity-item + .activity-item {
	padding-left: 22px;
}

.activity-item:last-child {
	border-right: 0;
}

.activity-number {
	color: #bb7c2f;
	font-family: Georgia, serif;
	font-size: 29px;
}

.activity-number-blue {
	color: #5b7e91;
}

.activity-number-coral {
	color: #aa6252;
}

.activity-item strong,
.activity-item small {
	display: block;
}

.activity-item strong {
	color: #41564b;
	font-size: 11px;
}

.activity-item small {
	margin-top: 4px;
	color: #8a958d;
	font-size: 9px;
}

.summary-loading {
	padding-top: 22px;
	color: #8a958d;
	font-size: 10px;
}

.page-footer {
	margin-top: 32px;
	display: flex;
	justify-content: space-between;
	color: #89958c;
	font-size: 10px;
}

.back-link {
	color: #60776a;
	text-decoration: none;
}

.back-link span {
	margin-right: 5px;
	color: #b27a37;
}

.page-footer > span {
	color: #a0aaa2;
}

@keyframes enter {
	from {
		opacity: 0;
		transform: translateY(8px);
	}
	to {
		opacity: 1;
		transform: translateY(0);
	}
}

@media (max-width: 680px) {
	.topbar {
		padding: 0 18px;
	}

	.topbar-context {
		display: none;
	}

	.page-content {
		width: min(100% - 28px, 560px);
		padding-top: 29px;
	}

	.page-heading {
		align-items: start;
		flex-direction: column;
	}

	.page-heading h1 {
		font-size: 32px;
	}

	.organization-status {
		padding-bottom: 0;
	}

	.action-grid {
		grid-template-columns: 1fr;
	}

	.activity-grid {
		grid-template-columns: 1fr;
	}

	.activity-item,
	.activity-item + .activity-item {
		padding: 16px 0;
		border-right: 0;
		border-bottom: 1px solid #e7ece7;
	}

	.activity-item:last-child {
		border-bottom: 0;
	}

	.alert-banner {
		align-items: start;
		flex-wrap: wrap;
	}

	.alert-link {
		width: 100%;
		margin-left: 38px;
	}
}

/* ===== Adjudicación de ofertas ===== */
.back-nav { margin-left: auto; }
.picker-section, .lote-section {
	margin-bottom: 18px;
	padding: 25px;
	background: #fffefa;
	box-shadow: 0 10px 30px #23352b0b;
}
.picker-row { padding-top: 19px; display: grid; gap: 8px; }
.picker-row label { color: #41564b; font-size: 11px; font-weight: 650; }
.picker-row select {
	width: 100%;
	min-height: 42px;
	padding: 0 12px;
	border: 1px solid #ccd6cd;
	color: var(--ink);
	background: #fff;
	font: inherit;
	font-size: 12px;
}
.picker-row select:focus-visible, .btn:focus-visible, .offer-row:focus-within {
	outline: 2px solid #dfa04a; outline-offset: 2px;
}
.emergency-meta { margin: 14px 0 0; color: var(--muted); font-size: 11px; line-height: 1.55; }
.feedback { margin-bottom: 18px; padding: 13px 18px; font-size: 12px; border-left: 3px solid; background: #fffefa; }
.feedback.error { color: #8a3f31; border-color: #aa6252; }
.feedback.success { color: #2f6a47; border-color: #4b956b; }
.empty-state { padding: 26px 0 6px; color: #7b877f; font-size: 12px; line-height: 1.6; }
.empty-state strong { display: block; color: #3c5045; margin-bottom: 4px; }
.availability-state {
	margin-bottom: 18px;
	padding: 20px 24px;
	border: 1px solid #dfe6df;
	border-left: 3px solid #dfa04a;
	background: #fffefa;
	box-shadow: 0 10px 30px #23352b0b;
}
.availability-title {
	margin: 0;
	color: #3c5045;
	font-size: 13px;
	font-weight: 750;
	line-height: 1.45;
}
.availability-description {
	margin: 6px 0 0;
	color: #7b877f;
	font-size: 12px;
	line-height: 1.6;
}

.lote-head { padding-bottom: 14px; display: flex; flex-wrap: wrap; justify-content: space-between; align-items: end; gap: 12px; border-bottom: 1px solid #e7ece7; }
.lote-head h3 { margin: 5px 0 0; color: #263b32; font-size: 16px; font-weight: 650; }
.lote-need { color: #6c7b72; font-size: 11px; }
.coverage { padding: 14px 0 4px; }
.coverage-label { display: flex; justify-content: space-between; color: #5c6e63; font-size: 10px; font-weight: 650; }
.coverage-bar { margin-top: 6px; height: 6px; background: #e7ece7; overflow: hidden; }
.coverage-bar span { display: block; height: 100%; background: #4b956b; transition: width .2s ease; }
.coverage-bar.partial span { background: #dfa04a; }
.coverage-note { margin: 6px 0 0; color: #a66e2f; font-size: 10px; }

.offer-list { margin: 12px 0 0; padding: 0; list-style: none; display: grid; gap: 8px; }
.offer-row {
	display: flex; align-items: flex-start; gap: 12px;
	padding: 14px; border: 1px solid #e4e9e3; cursor: pointer;
	transition: border-color .15s ease, background .15s ease;
}
.offer-row:hover { border-color: #bacabd; }
.offer-row.selected { border-color: #4b956b; background: #f1f7f2; }
.offer-row input { margin-top: 3px; width: 17px; height: 17px; accent-color: #2f6a47; }
.offer-body { min-width: 0; flex: 1; display: grid; gap: 4px; }
.offer-title { color: #2d4439; font-size: 13px; font-weight: 650; }
.offer-detail { color: #6c7b72; font-size: 11px; line-height: 1.5; }
.offer-qty { color: #bb7c2f; font-family: Georgia, serif; font-size: 20px; white-space: nowrap; }
.badges { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 2px; }
.badge { padding: 2px 8px; font-size: 9px; font-weight: 700; background: #e4eef1; color: #3f6478; }
.badge.apoyo { background: #f8ecd8; color: #8a5a1f; }

.confirm-bar {
	position: sticky; bottom: 0; margin-top: 18px; padding: 16px 20px;
	display: flex; flex-wrap: wrap; align-items: center; gap: 14px;
	background: #fffefa; border-top: 3px solid var(--signal); box-shadow: 0 -8px 24px #23352b12;
}
.confirm-bar p { margin: 0; flex: 1; min-width: 200px; color: #3c5045; font-size: 12px; line-height: 1.5; }
.btn { min-height: 40px; padding: 0 18px; border: 1px solid var(--forest); font: inherit; font-size: 12px; font-weight: 700; cursor: pointer; }
.btn-primary { color: #fff; background: var(--forest); }
.btn-primary:hover:not(:disabled) { background: #0f2c25; }
.btn-secondary { color: var(--forest); background: transparent; border-color: #ccd6cd; }
.btn:disabled { opacity: .55; cursor: not-allowed; }

@media (max-width: 680px) {
	.offer-row { flex-wrap: wrap; }
	.offer-qty { margin-left: 29px; }
	.confirm-bar .btn { flex: 1; }
}
@media (prefers-reduced-motion: reduce) {
	.page-content { animation: none; }
	.coverage-bar span, .offer-row { transition: none; }
}
</style>
