<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getEmergencias, getOfertasValidadas } from '@/api/emergenciaService.js'

const router = useRouter()

function logout() {
	localStorage.clear()
	router.push('/')
}

const ofertas = ref([])
const emergencias = ref([])
const cargando = ref(true)
const errorCarga = ref('')

const filtroEmergencia = ref('')
const filtroRiesgo = ref('')
const filtroCompetencia = ref('')

const mapaLotes = computed(() => {
	const map = new Map()
	for (const em of emergencias.value) {
		for (const lote of em.lotes || []) {
			map.set(lote.id, {
				loteNombre: lote.nombre,
				unidadMedida: lote.unidadMedida || 'unidades',
				emergenciaId: em.id,
				zonaAfectada: em.zonaAfectada,
				nivelGravedad: em.nivelGravedad,
			})
		}
	}
	return map
})

const ofertasFiltradas = computed(() => {
	return ofertas.value.filter((oferta) => {
		const infoLote = mapaLotes.value.get(oferta.loteId)

		if (filtroEmergencia.value && String(infoLote?.emergenciaId) !== filtroEmergencia.value) {
			return false
		}
		if (filtroRiesgo.value && (oferta.nivelRiesgo || '').toUpperCase() !== filtroRiesgo.value) {
			return false
		}
		if (filtroCompetencia.value && String(oferta.nivelCompetencia) !== filtroCompetencia.value) {
			return false
		}
		return true
	})
})

function descripcionCompetencia(nivel) {
	const niveles = {
		1: 'Nivel 1 · Lote Principal',
		2: 'Nivel 2 · Apoyo General',
		3: 'Nivel 3 · Apoyo Secundario',
	}
	return niveles[nivel] || `Nivel ${nivel || '-'}`
}

function claseRiesgo(riesgo) {
	const r = String(riesgo || '').toUpperCase()
	if (r === 'BAJO') return 'risk-low'
	if (r === 'MEDIO') return 'risk-medium'
	if (r === 'ALTO' || r === 'CRITICO') return 'risk-high'
	return 'risk-neutral'
}

function limpiarFiltros() {
	filtroEmergencia.value = ''
	filtroRiesgo.value = ''
	filtroCompetencia.value = ''
}

async function cargarDatos() {
	cargando.value = true
	errorCarga.value = ''

	try {
		const [dataOfertas, dataEmergencias] = await Promise.all([
			getOfertasValidadas(),
			getEmergencias().catch(() => []),
		])

		ofertas.value = Array.isArray(dataOfertas)
			? dataOfertas
			: (dataOfertas?.content || [])

		emergencias.value = Array.isArray(dataEmergencias)
			? dataEmergencias
			: (dataEmergencias?.content || [])
	} catch (error) {
		errorCarga.value = error.message || 'No se pudieron cargar las ofertas validadas.'
	} finally {
		cargando.value = false
	}
}

onMounted(cargarDatos)
</script>

<template>
	<main class="validated-offers-page">
		<header class="topbar">
			<RouterLink class="brand-lockup" to="/municipalidad" aria-label="RescueSync, volver al panel municipal">
				<span class="brand-mark" aria-hidden="true">R</span>
				<span>RescueSync</span>
			</RouterLink>
			<span class="role-label">Portal municipal</span>
		</header>

		<div class="page-content">
			<div class="page-heading">
				<div>
					<p class="eyebrow">Municipalidad <span>/</span> Evaluación de ofertas</p>
					<h1>Ofertas validadas</h1>
					<p class="page-intro">
						Consultá las propuestas habilitadas con su nivel de competencia y evaluación de riesgo.
					</p>
				</div>

				<div style="display: flex; align-items: center; gap: 12px;">
					<div class="summary-pill" v-if="!cargando">
						<strong>{{ ofertasFiltradas.length }}</strong>
						<span>{{ ofertasFiltradas.length === 1 ? 'oferta habilitada' : 'ofertas habilitadas' }}</span>
					</div>

					<RouterLink
						to="/municipalidad/adjudicacion"
						style="padding: 10px 16px; background: #173b32; color: #fffefa; text-decoration: none; font-size: 12px; font-weight: 700; border-radius: 3px;"
					>
						Seleccionar y adjudicar →
					</RouterLink>
				</div>
			</div>

			<section class="content-card filters-card" aria-labelledby="filters-title">
				<div class="section-heading">
					<div>
						<p class="section-kicker">Criterios de búsqueda</p>
						<h2 id="filters-title">Filtrar ofertas</h2>
					</div>
					<span class="section-index">01</span>
				</div>

				<div class="filters-grid">
					<div class="field">
						<label for="filtro-emergencia">Emergencia</label>
						<select id="filtro-emergencia" v-model="filtroEmergencia">
							<option value="">Todas las emergencias</option>
							<option
								v-for="em in emergencias"
								:key="em.id"
								:value="String(em.id)"
							>
								#{{ em.id }} · {{ em.zonaAfectada }} ({{ em.nivelGravedad }})
							</option>
						</select>
					</div>

					<div class="field">
						<label for="filtro-competencia">Nivel de competencia</label>
						<select id="filtro-competencia" v-model="filtroCompetencia">
							<option value="">Todos los niveles</option>
							<option value="1">Nivel 1 · Lote Principal (Nacional)</option>
							<option value="2">Nivel 2 · Apoyo General (Regional)</option>
							<option value="3">Nivel 3 · Apoyo Secundario (Local)</option>
						</select>
					</div>

					<div class="field">
						<label for="filtro-riesgo">Nivel de riesgo</label>
						<select id="filtro-riesgo" v-model="filtroRiesgo">
							<option value="">Todos los riesgos</option>
							<option value="BAJO">Riesgo Bajo</option>
							<option value="MEDIO">Riesgo Medio</option>
							<option value="ALTO">Riesgo Alto</option>
						</select>
					</div>
				</div>

				<div
					v-if="filtroEmergencia || filtroRiesgo || filtroCompetencia"
					class="filter-actions"
				>
					<button type="button" class="clear-filters-btn" @click="limpiarFiltros">
						Limpiar filtros
					</button>
				</div>
			</section>

			<section class="content-card" aria-labelledby="offers-list-title">
				<div class="section-heading">
					<div>
						<p class="section-kicker">Propuestas habilitadas</p>
						<h2 id="offers-list-title">Detalle de evaluación</h2>
					</div>
					<span class="section-index">02</span>
				</div>

				<div v-if="cargando" class="status-message">
					Cargando ofertas validadas...
				</div>

				<div v-else-if="errorCarga" class="feedback feedback-error" role="alert">
					<span class="feedback-mark" aria-hidden="true">!</span>
					<p>{{ errorCarga }}</p>
				</div>

				<div v-else-if="ofertasFiltradas.length === 0" class="empty-state">
					<strong>No se encontraron ofertas validadas</strong>
					<p>
						No hay propuestas habilitadas que coincidan con los filtros seleccionados en este momento.
					</p>
				</div>

				<div v-else class="offers-list">
					<article
						v-for="oferta in ofertasFiltradas"
						:key="oferta.id"
						class="offer-card"
					>
						<div class="offer-header">
							<div>
								<div class="offer-context">
									<span v-if="mapaLotes.get(oferta.loteId)">
										Emergencia #{{ mapaLotes.get(oferta.loteId).emergenciaId }} ·
										{{ mapaLotes.get(oferta.loteId).zonaAfectada }}
									</span>
									<span v-else>Lote #{{ oferta.loteId }}</span>
									<span v-if="oferta.esConsorcio" class="consortium-tag">Consorcio</span>
								</div>
								<h3>{{ oferta.ongNombre }}</h3>
							</div>

							<div class="badges-row">
								<span class="competency-badge">
									{{ descripcionCompetencia(oferta.nivelCompetencia) }}
								</span>
								<span class="risk-badge" :class="claseRiesgo(oferta.nivelRiesgo)">
									Riesgo {{ oferta.nivelRiesgo || 'N/A' }}
								</span>
							</div>
						</div>

						<div class="offer-metrics">
							<div>
								<span>Recurso ofrecido</span>
								<strong>{{ oferta.recursoOfrecido }}</strong>
							</div>

							<div>
								<span>Cantidad</span>
								<strong>
									{{ oferta.cantidadOfrecida }}
									{{ mapaLotes.get(oferta.loteId)?.unidadMedida || 'unidades' }}
								</strong>
							</div>

							<div>
								<span>Lote destino</span>
								<strong>
									{{ mapaLotes.get(oferta.loteId)?.loteNombre || `Lote #${oferta.loteId}` }}
								</strong>
							</div>

							<div>
								<span>Estado</span>
								<strong>{{ oferta.estado }}</strong>
							</div>
						</div>

						<div v-if="oferta.observacionesValidacion" class="validation-note">
							<span class="validation-check" aria-hidden="true">✓</span>
							<p>{{ oferta.observacionesValidacion }}</p>
						</div>

						<p v-if="oferta.observaciones" class="offer-notes">
							<strong>Observaciones de la ONG:</strong> {{ oferta.observaciones }}
						</p>
					</article>
				</div>
			</section>

			<footer class="page-footer">
				<RouterLink to="/municipalidad" class="back-link">
					<span aria-hidden="true">←</span> Volver al panel municipal
				</RouterLink>

				<button class="logout-button" @click="logout" aria-label="Cerrar sesión">
					Cerrar sesión
				</button>
			</footer>
		</div>
	</main>
</template>

<style scoped>
:global(body) {
	margin: 0;
}

.validated-offers-page,
.validated-offers-page * {
	box-sizing: border-box;
}

.validated-offers-page {
	--ink: #1b2b26;
	--muted: #6d7b73;
	--forest: #173b32;
	--signal: #dfa04a;
	min-height: 100vh;
	color: var(--ink);
	background-color: #f0f2ee;
	background-image: radial-gradient(#c5cdc6 0.65px, transparent 0.65px);
	background-size: 14px 14px;
	font-family: "Aptos", "Segoe UI", sans-serif;
}

.topbar {
	height: 68px;
	padding: 0 max(28px, calc((100vw - 1120px) / 2));
	display: flex;
	align-items: center;
	justify-content: space-between;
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

.role-label {
	padding: 7px 10px;
	border-left: 2px solid var(--signal);
	color: #5f7067;
	font-size: 11px;
	font-weight: 650;
}

.page-content {
	width: min(1050px, calc(100% - 48px));
	margin: 0 auto;
	padding: 42px 0 32px;
	animation: enter 420ms ease-out both;
}

.page-heading {
	margin-bottom: 25px;
	display: flex;
	align-items: end;
	justify-content: space-between;
	gap: 18px;
}

.eyebrow,
.section-kicker {
	margin: 0;
	color: #718078;
	font-size: 10px;
	font-weight: 750;
	letter-spacing: 0.12em;
	text-transform: uppercase;
}

.eyebrow span {
	margin: 0 5px;
	color: #b1bab3;
}

.page-heading h1 {
	margin: 10px 0 6px;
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

.summary-pill {
	display: flex;
	align-items: baseline;
	gap: 8px;
	padding: 8px 14px;
	background: #fffefa;
	border: 1px solid #dce2dc;
}

.summary-pill strong {
	color: #bb7c2f;
	font-family: Georgia, serif;
	font-size: 22px;
	font-weight: 400;
}

.summary-pill span {
	color: #5f7067;
	font-size: 11px;
	font-weight: 650;
}

.content-card {
	margin-bottom: 18px;
	padding: 28px 32px;
	background: #fffefa;
	box-shadow: 0 12px 36px #23352b12;
}

.section-heading {
	padding-bottom: 18px;
	display: flex;
	align-items: center;
	justify-content: space-between;
	border-bottom: 1px solid #e8ece7;
	margin-bottom: 20px;
}

.section-kicker {
	font-size: 9px;
}

.section-heading h2 {
	margin: 6px 0 0;
	font-size: 17px;
	font-weight: 650;
}

.section-index {
	color: #a4aea6;
	font-family: Georgia, serif;
	font-size: 24px;
}

.filters-grid {
	display: grid;
	grid-template-columns: 1.4fr 1fr 1fr;
	gap: 16px;
}

.field {
	display: flex;
	flex-direction: column;
	gap: 7px;
}

.field label {
	color: #34443d;
	font-size: 11px;
	font-weight: 700;
}

.field select {
	width: 100%;
	min-height: 42px;
	padding: 0 12px;
	border: 1px solid #d9e0d9;
	border-radius: 3px;
	color: var(--ink);
	background: #fff;
	font: inherit;
	font-size: 12px;
	outline: none;
}

.field select:focus {
	border-color: #477565;
	box-shadow: 0 0 0 3px #47756520;
}

.filter-actions {
	margin-top: 14px;
	display: flex;
	justify-content: flex-end;
}

.clear-filters-btn {
	background: none;
	border: 0;
	padding: 4px 0;
	color: #52785f;
	font: inherit;
	font-size: 11px;
	font-weight: 700;
	cursor: pointer;
	text-decoration: underline;
}

.status-message,
.empty-state {
	padding: 24px;
	background: #f4f6f3;
	color: #6d7b73;
	font-size: 13px;
}

.empty-state strong {
	display: block;
	margin-bottom: 5px;
	color: #34443c;
}

.empty-state p {
	margin: 0;
	font-size: 12px;
}

.offers-list {
	display: grid;
	gap: 14px;
}

.offer-card {
	padding: 20px 22px;
	border: 1px solid #e2e8e2;
	background: #fff;
	transition: border-color 0.15s ease;
}

.offer-card:hover {
	border-color: #bacabd;
}

.offer-header {
	display: flex;
	align-items: flex-start;
	justify-content: space-between;
	gap: 16px;
	padding-bottom: 14px;
	border-bottom: 1px solid #eef1ee;
}

.offer-context {
	display: flex;
	align-items: center;
	gap: 8px;
	color: #718078;
	font-size: 11px;
	font-weight: 600;
}

.consortium-tag {
	padding: 2px 7px;
	border-radius: 2px;
	background: #e4eef1;
	color: #3f6377;
	font-size: 9px;
	font-weight: 750;
	text-transform: uppercase;
	letter-spacing: 0.06em;
}

.offer-header h3 {
	margin: 6px 0 0;
	color: #24382f;
	font-family: Georgia, serif;
	font-size: 21px;
	font-weight: 400;
}

.badges-row {
	display: flex;
	flex-wrap: wrap;
	gap: 8px;
}

.competency-badge,
.risk-badge {
	padding: 6px 10px;
	border-radius: 3px;
	font-size: 10px;
	font-weight: 750;
	letter-spacing: 0.04em;
	text-transform: uppercase;
}

.competency-badge {
	background: #eff4f0;
	color: #2d4c3e;
	border: 1px solid #d5e2d8;
}

.risk-low {
	background: #e9f3eb;
	color: #285b38;
	border: 1px solid #c3dec8;
}

.risk-medium {
	background: #fbf1dc;
	color: #8a6524;
	border: 1px solid #ebd5a7;
}

.risk-high {
	background: #f8e9e7;
	color: #8e3d32;
	border: 1px solid #e6c2b9;
}

.risk-neutral {
	background: #edf0ee;
	color: #5f6c66;
}

.offer-metrics {
	padding: 14px 0;
	display: grid;
	grid-template-columns: repeat(4, 1fr);
	gap: 14px;
}

.offer-metrics div {
	display: flex;
	flex-direction: column;
	gap: 4px;
}

.offer-metrics span {
	color: #8a958f;
	font-size: 9px;
	font-weight: 700;
	text-transform: uppercase;
	letter-spacing: 0.08em;
}

.offer-metrics strong {
	color: #2c3e36;
	font-size: 13px;
}

.validation-note {
	padding: 10px 12px;
	display: flex;
	align-items: center;
	gap: 9px;
	background: #f5f8f5;
	border-left: 3px solid #4b8564;
}

.validation-check {
	width: 16px;
	height: 16px;
	flex: 0 0 auto;
	display: grid;
	place-items: center;
	border-radius: 50%;
	background: #4b8564;
	color: #fff;
	font-size: 10px;
	font-weight: 700;
}

.validation-note p {
	margin: 0;
	color: #3a5245;
	font-size: 11px;
}

.offer-notes {
	margin: 10px 0 0;
	color: #6d7b73;
	font-size: 11px;
	line-height: 1.5;
}

.feedback {
	padding: 11px 13px;
	display: flex;
	align-items: flex-start;
	gap: 9px;
	border: 1px solid #e6c2b9;
	color: #8e3d32;
	background: #fff5f2;
	font-size: 12px;
}

.feedback p {
	margin: 0;
}

.page-footer {
	padding-top: 17px;
	display: flex;
	align-items: center;
	justify-content: space-between;
	gap: 12px;
	font-size: 11px;
}

.back-link {
	display: inline-flex;
	align-items: center;
	gap: 7px;
	color: #46584e;
	font-weight: 650;
	text-decoration: none;
}

.back-link:hover,
.brand-lockup:hover {
	color: #a86c28;
}

.logout-button {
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

@keyframes enter {
	from { opacity: 0; transform: translateY(8px); }
	to { opacity: 1; transform: translateY(0); }
}

@media (max-width: 760px) {
	.topbar {
		height: 58px;
		padding: 0 19px;
	}

	.page-content {
		width: min(100% - 30px, 560px);
		padding-top: 30px;
	}

	.page-heading {
		align-items: flex-start;
		flex-direction: column;
	}

	.filters-grid {
		grid-template-columns: 1fr;
	}

	.offer-header {
		flex-direction: column;
	}

	.offer-metrics {
		grid-template-columns: 1fr 1fr;
	}
}
</style>