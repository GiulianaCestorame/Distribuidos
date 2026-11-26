<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
	getEmergencias,
	getOfertasValidadas,
	getTodasLasOfertas
} from '@/api/emergenciaService.js'

const router = useRouter()

function logout() {
	localStorage.clear()
	router.push('/')
}

const actions = [
	{
		to: '/municipalidad/emergencias/nueva',
		eyebrow: 'Nueva alerta',
		title: 'Registrar emergencia',
		description: 'Informá un evento crítico, zona afectada y gravedad para iniciar la respuesta.',
		icon: '+',
		tone: 'amber',
	},
	{
		to: '/municipalidad/adjudicacion',
		eyebrow: 'Decisión municipal',
		title: 'Evaluar y adjudicar ofertas',
		description: 'Seleccioná las ofertas validadas por lote y confirmá la adjudicación de la emergencia.',
		icon: '★',
		tone: 'blue',
	},
	{
		to: '/municipalidad/ofertas',
		eyebrow: 'Consulta y filtros',
		title: 'Ofertas validadas',
		description: 'Consultá el detalle completo de competencia y riesgo de todas las ofertas habilitadas.',
		icon: '✓',
		tone: 'green',
	},
]

const emergencias = ref([])
const ofertasValidadas = ref([])
const todasLasOfertas = ref([])
const cargando = ref(true)
const errorCarga = ref(false)

const cantidadEmergencias = computed(() => emergencias.value.length)

const cantidadActivas = computed(() =>
	emergencias.value.filter(
		(e) => e.estado !== 'FINALIZADA'
	).length
)

const cantidadParaAdjudicar = computed(() =>
	emergencias.value.filter((e) => e.estado === 'EVALUANDO').length
)

const cantidadOfertasValidadas = computed(() => ofertasValidadas.value.length)

const todasLasOfertasValidadas = computed(() =>
	todasLasOfertas.value.length > 0 &&
	todasLasOfertas.value.length === ofertasValidadas.value.length
)

const cargarDatos = async () => {
	cargando.value = true
	errorCarga.value = false

	try {
		const [
			dataEmergencias,
			dataOfertasValidadas,
			dataTodasLasOfertas
		] = await Promise.all([
			getEmergencias(),
			getOfertasValidadas(),
			getTodasLasOfertas()
		])

		emergencias.value = Array.isArray(dataEmergencias)
			? dataEmergencias
			: (dataEmergencias?.content || [])

		ofertasValidadas.value = Array.isArray(dataOfertasValidadas)
			? dataOfertasValidadas
			: (dataOfertasValidadas?.content || [])

		todasLasOfertas.value = Array.isArray(dataTodasLasOfertas)
			? dataTodasLasOfertas
			: (dataTodasLasOfertas?.content || [])

	} catch (error) {
		console.error('Error al cargar datos del panel municipal:', error)
		errorCarga.value = true
	} finally {
		cargando.value = false
	}
}

onMounted(cargarDatos)
</script>

<template>
	<main class="muni-dashboard">
		<header class="topbar">
			<RouterLink class="brand-lockup" to="/municipalidad" aria-label="RescueSync, panel municipal">
				<span class="brand-mark" aria-hidden="true">R</span>
				<span>RescueSync</span>
			</RouterLink>

			<button class="logout-button" @click="logout" aria-label="Cerrar sesión">
				Cerrar sesión
			</button>
		</header>

		<div class="page-content">
			<header class="page-heading">
				<div>
					<p class="eyebrow">Municipalidad <span>/</span> Panel principal</p>
					<h1>¿Qué necesitás gestionar hoy?</h1>
					<p class="page-intro">
						Registrá nuevas emergencias y supervisá las ofertas habilitadas para la respuesta.
					</p>
				</div>

				<div class="organization-status">
					<span class="status-dot" aria-hidden="true"></span>
					<div>
						<strong>Municipalidad</strong>
						<small>Operador activo</small>
					</div>
				</div>
			</header>

			<section class="alert-banner" aria-label="Resumen operativo">
				<span class="alert-icon" aria-hidden="true">!</span>

				<div v-if="cargando">
					<strong>Cargando estado operativo...</strong>
					<p>Consultando emergencias registradas y ofertas habilitadas.</p>
				</div>

				<div v-else-if="errorCarga">
					<strong>No se pudo conectar con el servidor</strong>
					<p>Verificá que el backend esté activo y volvé a intentar.</p>
				</div>

				<div v-else-if="cantidadParaAdjudicar > 0">
					<strong>
						{{ cantidadParaAdjudicar }}
						{{ cantidadParaAdjudicar === 1 ? 'emergencia lista para adjudicar' : 'emergencias listas para adjudicar' }}
					</strong>
					<p>
						Hay {{ cantidadOfertasValidadas }}
						{{ cantidadOfertasValidadas === 1 ? 'oferta validada disponible' : 'ofertas validadas disponibles' }}
						para selección.
					</p>
				</div>

				<div v-else>
					<strong>
						{{ cantidadActivas }}
						{{ cantidadActivas === 1 ? 'emergencia en curso' : 'emergencias en curso' }}
					</strong>

					<p v-if="todasLasOfertasValidadas">
						Hay {{ cantidadOfertasValidadas }}
						{{ cantidadOfertasValidadas === 1 ? 'oferta validada disponible' : 'ofertas validadas disponibles' }}
						para revisión.
					</p>

					<p v-else-if="cantidadOfertasValidadas > 0">
						Hay {{ cantidadOfertasValidadas }}
						{{ cantidadOfertasValidadas === 1 ? 'oferta validada disponible' : 'ofertas validadas disponibles' }}
						para revisión, pero todavía hay ofertas pendientes de validación.
					</p>

					<p v-else>
						No hay ofertas validadas disponibles para revisión.
					</p>
				</div>

				<RouterLink
					:to="cantidadParaAdjudicar > 0 ? '/municipalidad/adjudicacion' : '/municipalidad/emergencias/nueva'"
					class="alert-link"
				>
					{{ cantidadParaAdjudicar > 0 ? 'Ir a adjudicar ofertas' : 'Registrar emergencia' }}
					<span aria-hidden="true">→</span>
				</RouterLink>
			</section>

			<section class="actions-section" aria-labelledby="actions-title">
				<div class="section-heading">
					<div>
						<p class="section-kicker">Accesos rápidos</p>
						<h2 id="actions-title">Gestión municipal</h2>
					</div>
					<span class="section-index">01</span>
				</div>

				<div class="action-grid">
					<RouterLink
						v-for="action in actions"
						:key="action.to"
						:to="action.to"
						class="action-card"
						:class="`tone-${action.tone}`"
					>
						<span class="action-icon" aria-hidden="true">{{ action.icon }}</span>

						<span class="action-copy">
							<span class="action-eyebrow">{{ action.eyebrow }}</span>
							<strong>{{ action.title }}</strong>
							<span>{{ action.description }}</span>
						</span>

						<span class="action-arrow" aria-hidden="true">→</span>
					</RouterLink>
				</div>
			</section>

			<section class="activity-section" aria-labelledby="summary-title">
				<div class="section-heading">
					<div>
						<p class="section-kicker">Situación actual</p>
						<h2 id="summary-title">Resumen operativo</h2>
					</div>
					<span class="section-index">02</span>
				</div>

				<div v-if="cargando" class="summary-loading">
					Cargando información...
				</div>

				<div v-else class="activity-grid">
					<div class="activity-item">
						<span class="activity-number">
							{{ cantidadEmergencias }}
						</span>

						<div>
							<strong>Emergencias registradas</strong>
							<small>Total histórico en el sistema</small>
						</div>
					</div>

					<div class="activity-item">
						<span class="activity-number activity-number-blue">
							{{ cantidadActivas }}
						</span>

						<div>
							<strong>Emergencias activas</strong>
							<small>En proceso de coordinación</small>
						</div>
					</div>

					<div class="activity-item">
						<span class="activity-number activity-number-green">
							{{ cantidadOfertasValidadas }}
						</span>

						<div>
							<strong>Ofertas validadas</strong>
							<small>Habilitadas con perfil evaluado</small>
						</div>
					</div>
				</div>
			</section>

			<footer class="page-footer">
				<RouterLink to="/" class="back-link">
					<span aria-hidden="true">←</span> Volver al acceso
				</RouterLink>

				<span>
					RescueSync <span aria-hidden="true">·</span> Coordinación de ayuda
				</span>
			</footer>
		</div>
	</main>
</template>

<style scoped>
:global(body) { margin: 0; }

.muni-dashboard, .muni-dashboard * { box-sizing: border-box; }
.muni-dashboard {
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

.logout-button {
	margin-left: auto;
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

.status-dot {
	width: 7px;
	height: 7px;
	display: inline-block;
	border-radius: 50%;
	background: #4b956b;
	box-shadow: 0 0 0 4px #4b956b1c;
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

.alert-link span {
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
	grid-template-columns: repeat(3, 1fr);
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

.tone-green .action-icon {
	color: #4b8564;
	background: #e3efe6;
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

.activity-number-green {
	color: #4b8564;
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

	.action-grid,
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
</style>