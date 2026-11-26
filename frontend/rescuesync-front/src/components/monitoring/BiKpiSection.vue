<script setup>
import { computed } from 'vue'
import BaseChart from './BaseChart.vue'
import { useMonitoringStore } from '@/stores/monitoringStore.js'

const store = useMonitoringStore()

// KPI 1: Barras verticales (Cantidad de emergencias finalizadas por gravedad)
const kpi1ChartData = computed(() => {
	const items = store.biData?.kpi1ResolucionPorGravedad || []
	return {
		labels: items.map((i) => i.gravedad),
		datasets: [
			{
				label: 'Emergencias finalizadas',
				data: items.map((i) => i.totalCerradas),
				backgroundColor: ['#aa6252', '#dfa04a', '#4b8564'],
				borderRadius: 3
			}
		]
	}
})

// KPI 2: Dona (Primera convocatoria vs Con reapertura)
const kpi2ChartData = computed(() => {
	const k = store.biData?.kpi2ReaperturasConvocatoria
	return {
		labels: ['Sin reapertura', 'Con reapertura / reformulación'],
		datasets: [
			{
				data: k ? [k.sinReapertura, k.conReapertura] : [0, 0],
				backgroundColor: ['#4b8564', '#aa6252'],
				borderWidth: 2,
				borderColor: '#fffefa'
			}
		]
	}
})

// KPI 3: Barras horizontales (Ranking de ONGs por volumen asignado)
const kpi3ChartData = computed(() => {
	const top = (store.biData?.kpi3RankingOngs || []).slice(0, 6)
	return {
		labels: top.map((o) => o.ongNombre),
		datasets: [
			{
				label: 'Unidades asignadas',
				data: top.map((o) => o.volumenRecursosAsignados),
				backgroundColor: '#54788c',
				borderRadius: 3
			}
		]
	}
})

// KPI 4: Torta (Cobertura Total vs Cobertura Parcial)
const kpi4ChartData = computed(() => {
	const k = store.biData?.kpi4CoberturaEmergencias
	return {
		labels: ['Cobertura Total (100%)', 'Cobertura Parcial (<100%)'],
		datasets: [
			{
				data: k ? [k.coberturaTotalCount, k.coberturaParcialCount] : [0, 0],
				backgroundColor: ['#173b32', '#dfa04a'],
				borderWidth: 2,
				borderColor: '#fffefa'
			}
		]
	}
})

// KPI 5: Barras verticales (Demanda por rubro/categoría)
const kpi5ChartData = computed(() => {
	const rubros = store.biData?.kpi5RubrosYRestricciones?.demandaPorRubro || []
	return {
		labels: rubros.map((r) => r.categoria),
		datasets: [
			{
				label: 'Cantidad requerida',
				data: rubros.map((r) => r.cantidadTotalRequerida),
				backgroundColor: ['#173b32', '#4b8564', '#54788c', '#dfa04a', '#aa6252'],
				borderRadius: 3
			}
		]
	}
})

// KPI 6: Línea de tendencia (Tiempo medio alerta -> adjudicación)
const kpi6ChartData = computed(() => {
	const puntos = store.biData?.kpi6TiempoAlertaAdjudicacion?.serieTemporal ?? []
	return {
		labels: puntos.map((p) => p.casoLabel),
		datasets: [
			{
				label: 'Tiempo real (hs)',
				data: puntos.map((p) => p.tiempoRealHoras),
				borderColor: '#173b32',
				backgroundColor: '#173b32',
				tension: 0.25,
				pointRadius: 4
			},
			{
				label: 'SLA máximo adjudicación (hs)',
				data: puntos.map((p) => p.slaObjetivoHoras),
				borderColor: '#aa6252',
				backgroundColor: '#aa6252',
				borderDash: [5, 5],
				tension: 0,
				pointRadius: 3
			}
		]
	}
})

const baseCartesianOptions = {
	responsive: true,
	maintainAspectRatio: false,
	plugins: {
		legend: {
			position: 'bottom',
			labels: { boxWidth: 12, font: { size: 11 }, color: '#34443d' }
		}
	},
	scales: {
		x: { grid: { display: false }, ticks: { color: '#52615a', font: { size: 11 } } },
		y: { beginAtZero: true, grid: { color: '#eef1ee' }, ticks: { color: '#6d7b73', font: { size: 11 } } }
	}
}

const kpi1ChartOptions = {
	...baseCartesianOptions,
	plugins: { legend: { display: false } },
	scales: {
		...baseCartesianOptions.scales,
		y: {
			...baseCartesianOptions.scales.y,
			ticks: { color: '#6d7b73', font: { size: 11 }, precision: 0 }
		}
	}
}

const horizontalBarOptions = {
	...baseCartesianOptions,
	indexAxis: 'y',
	plugins: { legend: { display: false } }
}

const circularOptions = {
	responsive: true,
	maintainAspectRatio: false,
	plugins: {
		legend: {
			position: 'bottom',
			labels: { boxWidth: 12, font: { size: 11 }, color: '#34443d' }
		}
	}
}
</script>

<template>
	<div v-if="store.loadingBi" class="state-box">
		Calculando indicadores históricos y cruzando datos con Bonita BPM y API-Cloud...
	</div>

	<div v-else-if="store.errorBi" class="state-box error-box">
		{{ store.errorBi }}
	</div>

	<section v-else-if="store.biData" class="bi-grid" aria-label="Indicadores analíticos BI">
		<!-- KPI 1 -->
		<article class="kpi-card">
			<header class="kpi-header">
				<div>
					<span class="kpi-tag">KPI 01 · Emergencias Finalizadas</span>
					<h3>Emergencias Finalizadas por Gravedad</h3>
				</div>
			</header>

			<div class="mini-stats-row">
				<div
					v-for="item in store.biData.kpi1ResolucionPorGravedad"
					:key="item.gravedad"
					class="mini-pill"
				>
					<span>{{ item.gravedad }}</span>
					<strong>{{ item.totalCerradas }}</strong>
					<small>{{ item.totalCerradas === 1 ? 'finalizada' : 'finalizadas' }}</small>
				</div>
			</div>

			<div class="chart-wrapper">
				<BaseChart :data="kpi1ChartData" :options="kpi1ChartOptions" type="bar"/>
			</div>
		</article>

		<!-- KPI 2 -->
		<article class="kpi-card">
			<header class="kpi-header">
				<div>
					<span class="kpi-tag">KPI 02 · Temporizadores BPM</span>
					<h3>Reaperturas y Reformulación de Convocatorias</h3>
				</div>
				<div class="kpi-highlight">
					<strong>{{ store.biData.kpi2ReaperturasConvocatoria.tasaReaperturaPct }}%</strong>
					<small>Tasa reapertura</small>
				</div>
			</header>

			<p class="kpi-note">
				Sobre <strong>{{ store.biData.kpi2ReaperturasConvocatoria.totalEvaluadas }}</strong> convocatorias evaluadas,
				<strong>{{ store.biData.kpi2ReaperturasConvocatoria.conReapertura }}</strong> requirieron reapertura tras vencer el plazo.
			</p>

			<div class="chart-wrapper">
				<BaseChart :data="kpi2ChartData" :options="circularOptions" type="doughnut"/>
			</div>
		</article>

		<!-- KPI 3 -->
		<article class="kpi-card">
			<header class="kpi-header">
				<div>
					<span class="kpi-tag">KPI 03 · Desempeño de Organizaciones</span>
					<h3>Ranking de ONGs por Recursos y Tiempos</h3>
				</div>
			</header>

			<div class="chart-wrapper chart-short">
				<BaseChart :data="kpi3ChartData" :options="horizontalBarOptions" type="bar"/>
			</div>

			<div v-if="store.biData.kpi3RankingOngs.length" class="mini-table-wrap">
				<table class="mini-table">
					<thead>
						<tr>
							<th>#</th>
							<th>ONG</th>
							<th>Unidades</th>
							<th>Resp. Media</th>
							<th>En Tiempo</th>
						</tr>
					</thead>
					<tbody>
						<tr v-for="ong in store.biData.kpi3RankingOngs.slice(0, 5)" :key="ong.ongNombre">
							<td>{{ ong.posicion }}</td>
							<td><strong>{{ ong.ongNombre }}</strong></td>
							<td>{{ ong.volumenRecursosAsignados }}</td>
							<td>{{ ong.tiempoMedioRespuestaMinutos }} min</td>
							<td>{{ ong.cumplimientoTiemposPct }}%</td>
						</tr>
					</tbody>
				</table>
			</div>
		</article>

		<!-- KPI 4 -->
		<article class="kpi-card">
			<header class="kpi-header">
				<div>
					<span class="kpi-tag">KPI 04 · Eficacia de Abastecimiento</span>
					<h3>Cobertura Total vs. Cobertura Parcial</h3>
				</div>
				<div class="kpi-highlight">
					<strong>{{ store.biData.kpi4CoberturaEmergencias.porcentajeCoberturaPromedioGlobal }}%</strong>
					<small>Cobertura media</small>
				</div>
			</header>

			<p class="kpi-note">
				De <strong>{{ store.biData.kpi4CoberturaEmergencias.totalCerradas }}</strong> emergencias cerradas/adjudicadas:
				<strong>{{ store.biData.kpi4CoberturaEmergencias.coberturaTotalCount }}</strong> lograron cobertura total (100%) y
				<strong>{{ store.biData.kpi4CoberturaEmergencias.coberturaParcialCount }}</strong> cobertura parcial.
			</p>

			<div class="chart-wrapper">
				<BaseChart :data="kpi4ChartData" :options="circularOptions" type="pie"/>
			</div>
		</article>

		<!-- KPI 5 -->
		<article class="kpi-card">
			<header class="kpi-header">
				<div>
					<span class="kpi-tag">KPI 05 · Demanda vs. Sistema Nacional</span>
					<h3>Rubros Demandados y Restricciones Cloud</h3>
				</div>
			</header>

			<div class="cloud-metrics-strip">
				<div>
					<span>ONGs auditadas</span>
					<strong>{{ store.biData.kpi5RubrosYRestricciones.totalOngsEvaluadasCloud }}</strong>
				</div>
				<div>
					<span>Tasa inhabilitación</span>
					<strong class="text-alert">{{ store.biData.kpi5RubrosYRestricciones.tasaInhabilitacionPct }}%</strong>
				</div>
				<div>
					<span>Restricción total / riesgo</span>
					<strong class="text-amber">{{ store.biData.kpi5RubrosYRestricciones.tasaRestriccionTotalPct }}%</strong>
				</div>
			</div>

			<div class="chart-wrapper">
				<BaseChart :data="kpi5ChartData" :options="{ ...baseCartesianOptions, plugins: { legend: { display: false } } }" type="bar"/>
			</div>
		</article>

		<!-- KPI 6 -->
		<article class="kpi-card">
			<header class="kpi-header">
				<div>
					<span class="kpi-tag">KPI 06 · Velocidad de Respuesta</span>
					<h3>Tiempo Medio: Alerta Inicial a Adjudicación</h3>
				</div>
				<div class="kpi-highlight">
					<strong>{{ store.biData.kpi6TiempoAlertaAdjudicacion.tiempoMedioGlobalHoras }} hs</strong>
					<small>Promedio global</small>
				</div>
			</header>

			<p class="kpi-note">
				Evolución temporal del tiempo transcurrido desde el registro de la emergencia hasta su adjudicación efectiva.
			</p>

			<div class="chart-wrapper">
				<BaseChart :data="kpi6ChartData" :options="baseCartesianOptions" type="line"/>
			</div>
		</article>
	</section>
</template>

<style scoped>
.bi-grid {
	display: grid;
	grid-template-columns: repeat(2, minmax(0, 1fr));
	gap: 20px;
}

.kpi-card {
	padding: 24px 26px;
	background: #fffefa;
	border: 1px solid #e4e9e3;
	box-shadow: 0 10px 30px #23352b0d;
	display: flex;
	flex-direction: column;
	gap: 14px;
}

.kpi-header {
	display: flex;
	justify-content: space-between;
	align-items: flex-start;
	gap: 12px;
	padding-bottom: 12px;
	border-bottom: 1px solid #eef1ee;
}

.kpi-tag {
	display: block;
	color: #718078;
	font-size: 9px;
	font-weight: 750;
	letter-spacing: 0.11em;
	text-transform: uppercase;
}

h3 {
	margin: 5px 0 0;
	font-family: Georgia, serif;
	font-size: 19px;
	font-weight: 400;
	color: #1b2b26;
}

.kpi-highlight {
	text-align: right;
	flex-shrink: 0;
}

.kpi-highlight strong {
	display: block;
	font-family: Georgia, serif;
	font-size: 24px;
	font-weight: 400;
	color: #173b32;
}

.kpi-highlight small {
	color: #89958d;
	font-size: 10px;
}

.kpi-note {
	margin: 0;
	color: #6d7b73;
	font-size: 12px;
	line-height: 1.5;
}

.mini-stats-row {
	display: grid;
	grid-template-columns: repeat(3, 1fr);
	gap: 8px;
}

.mini-pill {
	padding: 9px 10px;
	background: #f5f7f4;
	border: 1px solid #e7ece7;
	display: flex;
	flex-direction: column;
}

.mini-pill span {
	font-size: 10px;
	font-weight: 700;
	color: #66766d;
}

.mini-pill strong {
	font-family: Georgia, serif;
	font-size: 18px;
	font-weight: 400;
	color: #173b32;
}

.mini-pill small {
	font-size: 9px;
	color: #89958d;
}

.cloud-metrics-strip {
	display: grid;
	grid-template-columns: repeat(3, 1fr);
	gap: 10px;
	padding: 10px 12px;
	background: #f5f7f4;
	border: 1px solid #e7ece7;
}

.cloud-metrics-strip span {
	display: block;
	font-size: 10px;
	color: #6d7b73;
}

.cloud-metrics-strip strong {
	font-family: Georgia, serif;
	font-size: 19px;
	font-weight: 400;
	color: #173b32;
}

.text-alert { color: #aa6252 !important; }
.text-amber { color: #bb7c2f !important; }

.chart-wrapper {
	position: relative;
	height: 230px;
	width: 100%;
	margin-top: auto;
}

.chart-wrapper.chart-short {
	height: 165px;
}

.mini-table-wrap {
	overflow-x: auto;
	border: 1px solid #e7ece7;
}

.mini-table {
	width: 100%;
	border-collapse: collapse;
	font-size: 11px;
}

.mini-table th {
	padding: 7px 9px;
	background: #f5f7f4;
	color: #66766d;
	text-align: left;
	font-size: 9px;
	text-transform: uppercase;
}

.mini-table td {
	padding: 7px 9px;
	border-top: 1px solid #eef1ee;
}

.state-box {
	padding: 22px;
	background: #fffefa;
	color: #718078;
	font-size: 13px;
}

.error-box {
	background: #f9eeee;
	color: #8b4d4d;
}

@media (max-width: 920px) {
	.bi-grid {
		grid-template-columns: 1fr;
	}
}
</style>