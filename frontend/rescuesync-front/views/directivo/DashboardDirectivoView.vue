<script setup>
import { onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { useMonitoringStore } from '@/stores/monitoringStore.js'
import BamLiveSection from '@/components/monitoring/BamLiveSection.vue'
import MonitoringFilterBar from '@/components/monitoring/MonitoringFilterBar.vue'
import BiKpiSection from '@/components/monitoring/BiKpiSection.vue'

const router = useRouter()
const store = useMonitoringStore()
let pollingTimer = null

function logout() {
	localStorage.clear()
	router.push('/')
}

onMounted(() => {
	store.fetchBam(false)
	store.fetchBi(false)
	pollingTimer = setInterval(() => store.fetchBam(false), 30000)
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
					v-if="store.bamData"
					class="engine-pill"
					:class="store.bamData.bonitaConectado ? 'pill-online' : 'pill-offline'"
					:title="store.bamData.mensajeEstadoBonita"
				>
					<span class="dot"></span>
					{{ store.bamData.bonitaConectado ? 'Bonita BPM' : 'Bonita Offline' }}
				</span>

				<span
					v-if="store.biData"
					class="engine-pill"
					:class="store.biData.cloudConectado ? 'pill-online' : 'pill-offline'"
				>
					<span class="dot"></span>
					{{ store.biData.cloudConectado ? 'API Nacional' : 'Cloud Offline' }}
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

				<div class="view-switcher" role="tablist" aria-label="Modo de visualización">
					<button
						type="button"
						:class="{ active: store.viewMode === 'ALL' }"
						@click="store.viewMode = 'ALL'"
					>
						Vista Completa
					</button>
					<button
						type="button"
						:class="{ active: store.viewMode === 'BAM' }"
						@click="store.viewMode = 'BAM'"
					>
						Solo BAM (En vivo)
					</button>
					<button
						type="button"
						:class="{ active: store.viewMode === 'BI' }"
						@click="store.viewMode = 'BI'"
					>
						Solo BI (Histórico)
					</button>
				</div>
			</header>

			<BamLiveSection v-if="store.viewMode === 'ALL' || store.viewMode === 'BAM'" />

			<template v-if="store.viewMode === 'ALL' || store.viewMode === 'BI'">
				<MonitoringFilterBar />
				<BiKpiSection />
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
	padding: 0 max(28px, calc((100vw - 1180px) / 2));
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
	gap: 12px;
}

.engine-pill {
	display: inline-flex;
	align-items: center;
	gap: 6px;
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
	width: min(1180px, calc(100% - 48px));
	margin: 0 auto;
	padding: 36px 0 56px;
}

.page-heading {
	display: flex;
	align-items: flex-end;
	justify-content: space-between;
	gap: 20px;
	margin-bottom: 26px;
}

.eyebrow {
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

.view-switcher {
	display: inline-flex;
	padding: 4px;
	background: #fffefa;
	border: 1px solid #dce2dc;
	border-radius: 4px;
}

.view-switcher button {
	padding: 8px 13px;
	border: 0;
	border-radius: 3px;
	background: transparent;
	color: #5f7067;
	font-family: inherit;
	font-size: 11px;
	font-weight: 700;
	cursor: pointer;
}

.view-switcher button.active {
	background: var(--forest);
	color: #fffefa;
}

@media (max-width: 860px) {
	.page-heading {
		flex-direction: column;
		align-items: flex-start;
	}

	.engine-pill {
		display: none;
	}
}
</style>