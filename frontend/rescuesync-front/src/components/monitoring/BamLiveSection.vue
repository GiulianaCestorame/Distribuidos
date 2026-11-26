<script setup>
import { computed } from 'vue'
import BaseChart from './BaseChart.vue'
import { useMonitoringStore } from '@/stores/monitoringStore.js'

const store = useMonitoringStore()

const activityChartData = computed(() => {
	const list = store.bamData?.rendimientoActividadesActivas || []
	return {
		labels: list.map((a) => a.nombreActividad),
		datasets: [
			{
				label: 'Tiempo promedio de ejecución (min)',
				data: list.map((a) => a.tiempoPromedioMinutos),
				backgroundColor: '#173b32',
				borderRadius: 3,
				barThickness: 20
			}
		]
	}
})

const activityChartOptions = {
	indexAxis: 'y',
	responsive: true,
	maintainAspectRatio: false,
	plugins: {
		legend: { display: false },
		tooltip: {
			callbacks: {
				label: (ctx) => ` ${ctx.parsed.x} min promedio`
			}
		}
	},
	scales: {
		x: {
			beginAtZero: true,
			grid: { color: '#eef1ee' },
			ticks: { color: '#6d7b73', font: { size: 11 } }
		},
		y: {
			grid: { display: false },
			ticks: { color: '#26372f', font: { size: 11, weight: '600' } }
		}
	}
}

function formatearMinutos(minutos) {
	if (!minutos || minutos <= 0) return '0 seg'
	if (minutos < 1) return `${Math.round(minutos * 60)} seg`
	if (minutos < 60) return `${Number(minutos.toFixed(1))} min`
	const horas = Math.floor(minutos / 60)
	const resto = Math.round(minutos % 60)
	return `${horas}h ${resto}m`
}

function formatearEstado(estado) {
	const map = {
		REGISTRADA: 'Registrada',
		CON_LOTES: 'Con lotes',
		CONVOCATORIA_ABIERTA: 'Convocatoria abierta',
		EVALUANDO: 'Evaluando',
		ADJUDICADA: 'Adjudicada',
		FINALIZADA: 'Finalizada'
	}
	return map[estado] || estado
}
</script>

<template>
	<section class="panel-card bam-card">
		<div class="section-heading">
			<div>
				<p class="section-kicker">01 · Tiempo Real (BAM)</p>
				<h2>Actividad Operativa en Curso</h2>
			</div>

			<div class="bam-actions">
				<span v-if="store.bamData" class="timestamp-note">
					Sincronizado: {{ new Date(store.bamData.timestampConsulta).toLocaleTimeString('es-AR') }}
				</span>
				<button
					type="button"
					class="sync-btn"
					:disabled="store.refreshingBam"
					@click="store.fetchBam(true)"
				>
					{{ store.refreshingBam ? 'Sincronizando...' : '↻ Refrescar BAM' }}
				</button>
			</div>
		</div>

		<div v-if="store.loadingBam" class="state-box">
			Consultando instancias activas en Bonita BPM y base local...
		</div>

		<div v-else-if="store.errorBam" class="state-box error-box">
			{{ store.errorBam }}
		</div>

		<template v-else-if="store.bamData">
			<div class="kpi-pulse-grid">
				<article class="pulse-item">
					<span class="pulse-label">Emergencias activas</span>
					<strong class="pulse-value">{{ store.bamData.resumen.emergenciasActivas }}</strong>
					<small>Instancias no finalizadas</small>
				</article>

				<article class="pulse-item">
					<span class="pulse-label">Tareas pendientes</span>
					<strong class="pulse-value pulse-blue">{{ store.bamData.resumen.tareasPendientes }}</strong>
					<small>En cola humana Bonita</small>
				</article>

				<article class="pulse-item">
					<span class="pulse-label">Cuellos de botella</span>
					<strong
						class="pulse-value"
						:class="store.bamData.resumen.cuellosDeBotella > 0 ? 'pulse-alert' : 'pulse-ok'"
					>
						{{ store.bamData.resumen.cuellosDeBotella }}
					</strong>
					<small>Superan umbral de espera</small>
				</article>

				<article class="pulse-item">
					<span class="pulse-label">Tiempo medio actividad</span>
					<strong class="pulse-value pulse-amber">
						{{ formatearMinutos(store.bamData.resumen.tiempoMedioActividadActivaMinutos) }}
					</strong>
					<small>Promedio ejecución BAM</small>
				</article>
			</div>

			<div class="bam-split">
				<div>
					<h3 class="sub-heading">Instancias Activas y Estado en Motor BPM</h3>

					<div v-if="store.bamData.casosActivos.length === 0" class="empty-box">
						No hay emergencias activas en curso en este momento.
					</div>

					<div v-else class="table-wrapper">
						<table class="bam-table">
							<thead>
								<tr>
									<th>Emergencia</th>
									<th>Case ID</th>
									<th>Gravedad</th>
									<th>Estado</th>
									<th>Actividad Actual (Bonita)</th>
									<th>Responsable</th>
									<th>Cobertura</th>
									<th>Espera</th>
								</tr>
							</thead>
							<tbody>
								<tr
									v-for="caso in store.bamData.casosActivos"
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
				</div>

				<div v-if="store.bamData.rendimientoActividadesActivas.length" class="bam-chart-box">
					<h3 class="sub-heading">Promedio por Actividad (Bonita)</h3>
					<div class="chart-container">
						<BaseChart type="bar" :data="activityChartData" :options="activityChartOptions" />
					</div>
				</div>
			</div>
		</template>
	</section>
</template>

<style scoped>
.panel-card {
	margin-bottom: 22px;
	padding: 28px;
	background: #fffefa;
	box-shadow: 0 12px 36px #23352b12;
}

.bam-card {
	border-left: 4px solid #dfa04a;
}

.section-heading {
	display: flex;
	justify-content: space-between;
	align-items: flex-end;
	gap: 16px;
	padding-bottom: 16px;
	border-bottom: 1px solid #e7ece7;
}

.section-kicker {
	margin: 0;
	color: #718078;
	font-size: 10px;
	font-weight: 750;
	letter-spacing: 0.12em;
	text-transform: uppercase;
}

h2 {
	margin: 6px 0 0;
	font-family: Georgia, serif;
	font-size: 24px;
	font-weight: 400;
}

.bam-actions {
	display: flex;
	align-items: center;
	gap: 12px;
}

.timestamp-note {
	color: #89958d;
	font-size: 11px;
}

.sync-btn {
	padding: 8px 13px;
	border: 1px solid #173b32;
	border-radius: 3px;
	background: #fffefa;
	color: #173b32;
	font-family: inherit;
	font-size: 11px;
	font-weight: 700;
	cursor: pointer;
}

.sync-btn:hover:not(:disabled) {
	background: #eff3ee;
}

.kpi-pulse-grid {
	display: grid;
	grid-template-columns: repeat(4, 1fr);
	gap: 14px;
	margin: 22px 0 26px;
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
	color: #173b32;
}

.pulse-blue { color: #54788c; }
.pulse-amber { color: #bb7c2f; }
.pulse-alert { color: #aa6252; }
.pulse-ok { color: #4b8564; }

.pulse-item small {
	color: #89958d;
	font-size: 10px;
}

.bam-split {
	display: grid;
	grid-template-columns: 1fr;
	gap: 24px;
}

.sub-heading {
	margin: 0 0 12px;
	font-size: 13px;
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
	padding: 10px 12px;
	background: #f5f7f4;
	color: #66766d;
	font-size: 10px;
	text-transform: uppercase;
	letter-spacing: 0.06em;
	border-bottom: 1px solid #e4e9e3;
}

.bam-table td {
	padding: 11px 12px;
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
	width: 58px;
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

.bam-chart-box {
	padding-top: 18px;
	border-top: 1px solid #e7ece7;
}

.chart-container {
	position: relative;
	height: 190px;
	width: 100%;
}

.state-box, .empty-box {
	margin-top: 16px;
	padding: 16px;
	background: #f5f7f4;
	color: #718078;
	font-size: 12px;
}

.error-box {
	background: #f9eeee;
	color: #8b4d4d;
}

@media (max-width: 860px) {
	.kpi-pulse-grid {
		grid-template-columns: repeat(2, 1fr);
	}
}
</style>