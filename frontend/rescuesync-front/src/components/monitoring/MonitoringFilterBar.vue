<script setup>
import { useMonitoringStore } from '@/stores/monitoringStore.js'

const store = useMonitoringStore()

const estadosDisponibles = [
	{ value: 'TODOS', label: 'Todos los estados' },
	{ value: 'REGISTRADA', label: 'Registrada' },
	{ value: 'CON_LOTES', label: 'Con lotes' },
	{ value: 'CONVOCATORIA_ABIERTA', label: 'Convocatoria abierta' },
	{ value: 'EVALUANDO', label: 'Evaluando' },
	{ value: 'ADJUDICADA', label: 'Adjudicada' },
	{ value: 'FINALIZADA', label: 'Finalizada' }
]
</script>

<template>
	<section class="filter-card" aria-label="Filtros analíticos y exportación">
		<div class="filter-top">
			<div>
				<p class="section-kicker">02 · Inteligencia de Negocio (BI)</p>
				<h2>Indicadores Clave de Desempeño (KPIs 1 a 6)</h2>
			</div>

			<div class="export-actions">
				<button
					type="button"
					class="export-btn export-csv"
					:disabled="store.exporting || store.loadingBi"
					@click="store.downloadReport('csv')"
				>
					{{ store.exporting ? 'Generando...' : '↓ Exportar CSV (Excel)' }}
				</button>

				<button
					type="button"
					class="export-btn export-json"
					:disabled="store.exporting || store.loadingBi"
					@click="store.downloadReport('json')"
				>
					↓ Exportar JSON
				</button>
			</div>
		</div>

		<form class="filter-grid" @submit.prevent="store.fetchBi(true)">
			<div class="field">
				<label for="f-desde">Desde</label>
				<input id="f-desde" v-model="store.filters.fechaDesde" type="date" />
			</div>

			<div class="field">
				<label for="f-hasta">Hasta</label>
				<input id="f-hasta" v-model="store.filters.fechaHasta" type="date" />
			</div>

			<div class="field">
				<label for="f-gravedad">Nivel de gravedad</label>
				<select id="f-gravedad" v-model="store.filters.gravedad">
					<option value="TODAS">Todas las gravedades</option>
					<option value="ALTA">Alta</option>
					<option value="MEDIA">Media</option>
					<option value="BAJA">Baja</option>
				</select>
			</div>

			<div class="field">
				<label for="f-estado">Estado del proceso</label>
				<select id="f-estado" v-model="store.filters.estado">
					<option
						v-for="est in estadosDisponibles"
						:key="est.value"
						:value="est.value"
					>
						{{ est.label }}
					</option>
				</select>
			</div>

			<div class="filter-buttons">
				<button type="submit" class="apply-btn" :disabled="store.loadingBi">
					{{ store.loadingBi ? 'Calculando...' : 'Aplicar filtros' }}
				</button>
				<button
					type="button"
					class="clear-btn"
					:disabled="store.loadingBi"
					@click="store.resetFilters()"
				>
					Limpiar
				</button>
			</div>
		</form>

		<div v-if="store.biData?.modoHibridoActivo" class="hybrid-banner">
			<span class="hybrid-badge">MODO HÍBRIDO ACTIVO</span>
			<p>
				Se combinan los casos reales actuales con registros históricos simulados para etapas de cierre/adjudicación aún en integración.
			</p>
		</div>

		<p v-if="store.exportError" class="export-error">
			{{ store.exportError }}
		</p>
	</section>
</template>

<style scoped>
.filter-card {
	margin-bottom: 20px;
	padding: 26px 28px;
	background: #fffefa;
	border-left: 4px solid #173b32;
	box-shadow: 0 12px 36px #23352b12;
}

.filter-top {
	display: flex;
	align-items: flex-end;
	justify-content: space-between;
	gap: 18px;
	padding-bottom: 18px;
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
	color: #1b2b26;
}

.export-actions {
	display: flex;
	gap: 10px;
	flex-wrap: wrap;
}

.export-btn {
	padding: 10px 14px;
	border-radius: 3px;
	font-family: inherit;
	font-size: 11px;
	font-weight: 700;
	cursor: pointer;
	transition: background-color 0.15s ease;
}

.export-btn:disabled {
	opacity: 0.55;
	cursor: not-allowed;
}

.export-csv {
	border: 1px solid #173b32;
	background: #173b32;
	color: #fffefa;
}

.export-csv:hover:not(:disabled) {
	background: #245343;
}

.export-json {
	border: 1px solid #cbd5cd;
	background: #f4f6f3;
	color: #24382f;
}

.export-json:hover:not(:disabled) {
	background: #e7ede7;
}

.filter-grid {
	margin-top: 18px;
	display: grid;
	grid-template-columns: repeat(4, minmax(0, 1fr)) auto;
	gap: 14px;
	align-items: end;
}

.field {
	display: flex;
	flex-direction: column;
	gap: 6px;
}

.field label {
	color: #52615a;
	font-size: 11px;
	font-weight: 700;
}

.field input,
.field select {
	width: 100%;
	box-sizing: border-box;
	padding: 9px 11px;
	border: 1px solid #d8e0d9;
	border-radius: 3px;
	background: #fff;
	color: #26372f;
	font-family: inherit;
	font-size: 12px;
	outline: none;
}

.field input:focus,
.field select:focus {
	border-color: #477565;
	box-shadow: 0 0 0 3px #4775651a;
}

.filter-buttons {
	display: flex;
	gap: 8px;
}

.apply-btn,
.clear-btn {
	padding: 10px 14px;
	border-radius: 3px;
	font-family: inherit;
	font-size: 12px;
	font-weight: 700;
	cursor: pointer;
}

.apply-btn {
	border: 0;
	background: #4b8564;
	color: #fff;
}

.apply-btn:hover:not(:disabled) {
	background: #3d7053;
}

.clear-btn {
	border: 1px solid #d8e0d9;
	background: #fffefa;
	color: #5f7067;
}

.clear-btn:hover:not(:disabled) {
	background: #f2f5f2;
}

.hybrid-banner {
	margin-top: 16px;
	padding: 10px 14px;
	display: flex;
	align-items: center;
	gap: 10px;
	background: #fbf5e8;
	border: 1px solid #edd9b4;
	border-radius: 3px;
}

.hybrid-badge {
	padding: 3px 7px;
	background: #dfa04a;
	color: #172522;
	font-size: 9px;
	font-weight: 800;
	letter-spacing: 0.06em;
	white-space: nowrap;
}

.hybrid-banner p {
	margin: 0;
	color: #6b5327;
	font-size: 11px;
}

.export-error {
	margin: 12px 0 0;
	color: #9a4a3e;
	font-size: 12px;
}

@media (max-width: 960px) {
	.filter-top {
		flex-direction: column;
		align-items: flex-start;
	}

	.filter-grid {
		grid-template-columns: 1fr 1fr;
	}

	.filter-buttons {
		grid-column: span 2;
	}
}

@media (max-width: 560px) {
	.filter-grid {
		grid-template-columns: 1fr;
	}

	.filter-buttons {
		grid-column: auto;
	}
}
</style>