<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getBamMetrics } from '@/api/monitoringService.js'

const router = useRouter()

const bamData = ref(null)
const cargando = ref(true)
const refrescando = ref(false)
const error = ref('')
let pollingTimer = null

function logout() {
	localStorage.clear()
	router.push('/')
}

async function cargarBam(forceRefresh = false) {
	if (forceRefresh) {
		refrescando.value = true
	} else if (!bamData.value) {
		cargando.value = true
	}
	error.value = ''

	try {
		bamData.value = await getBamMetrics(forceRefresh)
	} catch (err) {
		error.value = err.message || 'No se pudieron obtener las métricas BAM.'
	} finally {
		cargando.value = false
		refrescando.value = false
	}
}

function formatearMinutos(minutos) {
	if (minutos < 60) return `${minutos} min`
	const horas = Math.floor(minutos / 60)
	const resto = minutos % 60
	return `${horas}h ${resto}m`
}

function formatearEstado(estado) {
	const map = {
		REGISTRADA: 'Registrada',
		CON_LOTES: 'Con lotes',
		CONVOCATORIA_ABIERTA: 'Convocatoria abierta',
		EVALUANDO: 'Evaluando',
		ADJUDICADA: 'Adjudicada',
		FINALIZADA: 'Finalizada',
	}
	return map[estado] || estado
}

onMounted(() => {
	cargarBam(false)
	pollingTimer = setInterval(() => cargarBam(false), 30000)
})

onUnmounted(() => {
	if (pollingTimer) clearInterval(pollingTimer)
})
</script>

<template>
	<main class="directivo-page">
		<header class="topbar">
			<RouterLink class="brand-lockup" to="/">
				<span class="brand-mark" aria-hidden="true">R</span>
				<span>RescueSync</span>
			</RouterLink>

			<div class="topbar-right">
				<span
					v-if="bamData"
					class="engine-pill"
					:class="bamData.bonitaConectado ? 'pill-online' : 'pill-offline'"
					:title="bamData.mensajeEstadoBonita"
				>
					<span class="dot"></span>
					{{ bamData.bonitaConectado ? 'Bonita BPM Conectado' : 'Bonita BPM Offline' }}
				</span>

				<span class="role-label">Dirección y Auditoría</span>

				<button class="logout-button" @click="logout">
					Cerrar sesión
				</button>
			</div>
		</header>

		<div class="page-content">
			<header class="page-heading">
				<div>
					<p class="eyebrow">Control de gestión <span>/</span> Monitoreo &amp; BI</p>
					<h1>Tablero Ejecutivo de Procesos</h1>
					<p class="page-intro">
						Supervisión operativa en tiempo real (BAM) e indicadores históricos de desempeño (BI).
					</p>
				</div>

				<button
					class="refresh-button"
					:disabled="refrescando"
					@click="cargarBam(true)"
				>
					{{ refrescando ? 'Sincronizando...' : 'Actualizar en vivo' }}
				</button>
			</header>

			<div v-if="cargando" class="status-card">
				Sincronizando instancias activas con Bonita BPM y base local...
			</div>

			<div v-else-if="error" class="status-card error-card">
				{{ error }}
			</div>

			<template v-else-if="bamData">
				<!-- SECCIÓN 01: BAM EN TIEMPO REAL -->
				<section class="panel-card bam-card">
					<div class="section-heading">
						<div>
							<p class="section-kicker">01 · Tiempo Real (BAM)</p>
							<h2>Actividad Operativa en Curso</h2>
						</div>
						<span class="timestamp-note">
							Actualizado: {{ new Date(bamData.timestampConsulta).toLocaleTimeString('es-AR') }}
						</span>
					</div>

					<div class="kpi-pulse-grid">
						<article class="pulse-item">
							<span class="pulse-label">Emergencias activas</span>
							<strong class="pulse-value">{{ bamData.resumen.emergenciasActivas }}</strong>
							<small>Instancias no finalizadas</small>
						</article>

						<article class="pulse-item">
							<span class="pulse-label">Tareas pendientes</span>
							<strong class="pulse-value pulse-blue">{{ bamData.resumen.tareasPendientes }}</strong>
							<small>En cola humana Bonita</small>
						</article>

						<article class="pulse-item">
							<span class="pulse-label">Cuellos de botella</span>
							<strong
								class="pulse-value"
								:class="bamData.resumen.cuellosDeBotella > 0 ? 'pulse-alert' : 'pulse-ok'"
							>
								{{ bamData.resumen.cuellosDeBotella }}
							</strong>
							<small>Superan umbral de espera</small>
						</article>

						<article class="pulse-item">
							<span class="pulse-label">Tiempo medio actividad</span>
							<strong class="pulse-value pulse-amber">
								{{ bamData.resumen.tiempoMedioActividadActivaMinutos }} min
							</strong>
							<small>Promedio ejecución BAM</small>
						</article>
					</div>

					<h3 class="sub-heading">Instancias Activas y Estado en Motor BPM</h3>

					<div v-if="bamData.casosActivos.length === 0" class="empty-box">
						No hay emergencias activas en curso en este momento.
					</div>

					<div v-else class="table-wrapper">
						<table class="bam-table">
							<thead>
								<tr>
									<th>Emergencia</th>
									<th>Case ID</th>
									<th>Gravedad</th>
									<th>Estado Negocio</th>
									<th>Actividad Actual (Bonita)</th>
									<th>Responsable</th>
									<th>Cobertura</th>
									<th>Espera</th>
								</tr>
							</thead>
							<tbody>
								<tr
									v-for="caso in bamData.casosActivos"
									:key="caso.emergenciaId"
									:class="{ 'row-bottleneck': caso.alertaCuelloBotella }"
								>
									<td>
										<strong>#{{ caso.emergenciaId }}</strong> · {{ caso.zonaAfectada }}
									</td>
									<td><code>{{ caso.caseId || '-' }}</code></td>
									<td>
										<span class="badge" :class="`grav-${caso.nivelGravedad.toLowerCase()}`">
											{{ caso.nivelGravedad }}
										</span>
									</td>
									<td>{{ formatearEstado(caso.estadoNegocio) }}</td>
									<td>{{ caso.tareaActualBonita }}</td>
									<td>{{ caso.rolResponsable }}</td>
									<td>
										<div class="coverage-cell">
											<div class="coverage-bar">
												<div
													class="coverage-fill"
													:style="{ width: `${Math.min(100, caso.porcentajeCoberturaActual)}%` }"
												></div>
											</div>
											<span>{{ caso.porcentajeCoberturaActual }}%</span>
										</div>
									</td>
									<td>
										<span
											class="wait-badge"
											:class="caso.alertaCuelloBotella ? 'wait-alert' : 'wait-ok'"
										>
											{{ formatearMinutos(caso.minutosEnEstadoActual) }}
										</span>
									</td>
								</tr>
							</tbody>
						</table>
					</div>

					<div v-if="bamData.rendimientoActividadesActivas.length" class="activities-block">
						<h3 class="sub-heading">Promedio de Ejecución por Actividad Activa (Bonita)</h3>
						<div class="activity-bars">
							<div
								v-for="act in bamData.rendimientoActividadesActivas"
								:key="act.nombreActividad"
								class="activity-bar-row"
							>
								<div class="activity-bar-label">
									<span>{{ act.nombreActividad }}</span>
									<small>{{ act.instanciasCompletadas }} ejecuciones · {{ act.tiempoPromedioMinutos }} min</small>
								</div>
								<div class="activity-track">
									<div
										class="activity-fill"
										:style="{ width: `${Math.min(100, act.tiempoPromedioMinutos * 4)}%` }"
									></div>
								</div>
							</div>
						</div>
					</div>
				</section>

				<!-- PLACEHOLDER FASE 2 Y 3: SECCIÓN 02 BI -->
				<section class="panel-card bi-placeholder">
					<p class="section-kicker">02 · Histórico y Analítico (BI)</p>
					<h2>Indicadores Clave de Desempeño (KPIs 1 a 6)</h2>
					<p>Listo para conectar en la Fase 2 (cálculo histórico + API-Cloud) y Fase 3 (gráficos Chart.js y exportación CSV/JSON).</p>
				</section>
			</template>
		</div>
	</main>
</template>

<style scoped>
:global(body) { margin: 0; }

.directivo-page {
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
	padding: 0 max(28px, calc((100vw - 1160px) / 2));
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

.topbar-right {
	display: flex;
	align-items: center;
	gap: 16px;
}

.engine-pill {
	display: inline-flex;
	align-items: center;
	gap: 7px;
	padding: 5px 10px;
	border-radius: 999px;
	font-size: 11px;
	font-weight: 650;
}

.pill-online {
	background: #e9f3eb;
	color: #2d5e3e;
}

.pill-offline {
	background: #f8e9e7;
	color: #8b4d4d;
}

.dot {
	width: 7px;
	height: 7px;
	border-radius: 50%;
	background: currentColor;
}

.role-label {
	padding: 6px 10px;
	border-left: 2px solid var(--signal);
	color: #5f7067;
	font-size: 11px;
	font-weight: 650;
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

.page-content {
	width: min(1160px, calc(100% - 48px));
	margin: 0 auto;
	padding: 38px 0 48px;
}

.page-heading {
	display: flex;
	align-items: flex-end;
	justify-content: space-between;
	gap: 20px;
	margin-bottom: 26px;
}

.eyebrow, .section-kicker {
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
	font-family: Georgia, serif;
	font-size: 36px;
	font-weight: 400;
}

.page-intro {
	margin: 0;
	color: var(--muted);
	font-size: 13px;
}

.refresh-button {
	padding: 11px 18px;
	border: 0;
	border-radius: 3px;
	background: var(--forest);
	color: #fffefa;
	font-family: inherit;
	font-size: 12px;
	font-weight: 700;
	cursor: pointer;
}

.refresh-button:hover:not(:disabled) {
	background: #245343;
}

.refresh-button:disabled {
	opacity: 0.6;
	cursor: wait;
}

.panel-card, .status-card {
	margin-bottom: 22px;
	padding: 28px;
	background: #fffefa;
	box-shadow: 0 12px 36px #23352b12;
}

.bam-card {
	border-left: 4px solid var(--signal);
}

.error-card {
	color: #8b4d4d;
	background: #f9eeee;
}

.section-heading {
	display: flex;
	justify-content: space-between;
	align-items: flex-end;
	padding-bottom: 16px;
	border-bottom: 1px solid #e7ece7;
}

.section-heading h2, .bi-placeholder h2 {
	margin: 6px 0 0;
	font-family: Georgia, serif;
	font-size: 24px;
	font-weight: 400;
}

.timestamp-note {
	color: #89958d;
	font-size: 11px;
}

.kpi-pulse-grid {
	display: grid;
	grid-template-columns: repeat(4, 1fr);
	gap: 14px;
	margin: 22px 0 28px;
}

.pulse-item {
	padding: 16px 18px;
	border: 1px solid #e4e9e3;
	background: #f8f9f6;
	display: flex;
	flex-direction: column;
	gap: 4px;
}

.pulse-label {
	color: #6d7b73;
	font-size: 11px;
	font-weight: 700;
}

.pulse-value {
	font-family: Georgia, serif;
	font-size: 30px;
	font-weight: 400;
	color: var(--forest);
}

.pulse-blue { color: #54788c; }
.pulse-amber { color: #bb7c2f; }
.pulse-alert { color: #aa6252; }
.pulse-ok { color: #4b8564; }

.pulse-item small {
	color: #89958d;
	font-size: 10px;
}

.sub-heading {
	margin: 0 0 14px;
	font-size: 14px;
	font-weight: 700;
	color: #2d4439;
}

.table-wrapper {
	overflow-x: auto;
	border: 1px solid #e4e9e3;
}

.bam-table {
	width: 100%;
	border-collapse: collapse;
	font-size: 12px;
}

.bam-table th {
	text-align: left;
	padding: 11px 12px;
	background: #f5f7f4;
	color: #66766d;
	font-size: 10px;
	text-transform: uppercase;
	letter-spacing: 0.06em;
	border-bottom: 1px solid #e4e9e3;
}

.bam-table td {
	padding: 12px;
	border-bottom: 1px solid #eef1ee;
}

.row-bottleneck {
	background: #fff9f7;
}

.badge {
	padding: 3px 8px;
	border-radius: 999px;
	font-size: 10px;
	font-weight: 700;
}

.grav-alta { background: #f8e9e7; color: #9c473b; }
.grav-media { background: #fbf1dc; color: #8a6524; }
.grav-baja { background: #edf4ee; color: #47755a; }

.coverage-cell {
	display: flex;
	align-items: center;
	gap: 8px;
}

.coverage-bar {
	width: 64px;
	height: 6px;
	background: #e4e9e3;
	border-radius: 3px;
	overflow: hidden;
}

.coverage-fill {
	height: 100%;
	background: #4b8564;
}

.wait-badge {
	padding: 4px 8px;
	border-radius: 3px;
	font-size: 11px;
	font-weight: 700;
}

.wait-ok { background: #edf4ee; color: #3d6b50; }
.wait-alert { background: #f8e9e7; color: #9c473b; }

.activities-block {
	margin-top: 26px;
	padding-top: 20px;
	border-top: 1px solid #e7ece7;
}

.activity-bars {
	display: grid;
	gap: 12px;
}

.activity-bar-label {
	display: flex;
	justify-content: space-between;
	font-size: 12px;
	margin-bottom: 5px;
}

.activity-bar-label small {
	color: #718078;
}

.activity-track {
	height: 8px;
	background: #eef1ee;
	border-radius: 4px;
	overflow: hidden;
}

.activity-fill {
	height: 100%;
	background: var(--forest);
}

.empty-box, .bi-placeholder p {
	color: #718078;
	font-size: 13px;
}

@media (max-width: 860px) {
	.kpi-pulse-grid {
		grid-template-columns: repeat(2, 1fr);
	}
}
</style>