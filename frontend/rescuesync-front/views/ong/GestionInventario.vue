<script setup>
import { onMounted, ref } from 'vue'

const apiBaseUrl = 'http://localhost:8082/api'

const recursos = ref([])
const cargando = ref(true)
const errorCarga = ref('')

async function cargarInventario() {
	cargando.value = true
	errorCarga.value = ''

	try {
		const response = await fetch(`${apiBaseUrl}/inventario/recursos`, {
			headers: {
				Authorization: `Bearer ${localStorage.getItem('auth_token')}`,
			},
		})

		if (!response.ok) {
			throw new Error(
				`No se pudo consultar el inventario (HTTP ${response.status}).`
			)
		}

		const datos = await response.json()

		if (!Array.isArray(datos)) {
			throw new Error('El servidor devolvió un formato de datos inesperado.')
		}

		recursos.value = datos
	} catch (err) {
		console.error('Error al cargar el inventario:', err)
		errorCarga.value =
			err.message || 'No se pudo cargar el inventario.'
	} finally {
		cargando.value = false
	}
}

onMounted(cargarInventario)
</script>

<template>
	<main class="ong-view">
		<header class="topbar">
			<RouterLink
				class="brand-lockup"
				to="/"
				aria-label="RescueSync, volver al acceso"
			>
				<span class="brand-mark" aria-hidden="true">R</span>
				<span>RescueSync</span>
			</RouterLink>
		</header>

		<div class="ong-view-inner">
			<p class="eyebrow">
				Portal de organizaciones <span>/</span> Recursos
			</p>

			<h1>Inventario de recursos</h1>

			<p class="intro">
				Consultá las existencias totales, las cantidades comprometidas
				y los recursos disponibles para nuevas emergencias.
			</p>

			<section class="inventory-section">
				<div class="section-header">
					<div>
						<p class="section-kicker">Estado de los recursos</p>
						<h2>Recursos registrados</h2>
					</div>

					<span class="section-index">01</span>
				</div>

				<div v-if="cargando" class="message">
					Cargando inventario...
				</div>

				<div v-else-if="errorCarga" class="message error-message">
					<p>{{ errorCarga }}</p>

					<button
						type="button"
						class="secondary-button"
						@click="cargarInventario"
					>
						Reintentar
					</button>
				</div>

				<div v-else-if="recursos.length === 0" class="message">
					No hay recursos registrados en el inventario.
				</div>

				<div v-else class="inventory-table">
					<div class="table-row table-header">
						<span>Recurso y organización</span>
						<span>Disponible</span>
						<span>Comprometido</span>
						<span>Total</span>
					</div>

					<div
						v-for="recurso in recursos"
						:key="recurso.id"
						class="table-row"
					>
						<span class="resource-name">
							{{ recurso.tipoRecurso }}

							<small class="resource-owner">
								{{ recurso.ongNombre || 'ONG sin identificar' }}
							</small>
						</span>

						<span>{{ recurso.cantidadDisponible }}</span>
						<span>{{ recurso.cantidadComprometida }}</span>
						<span>{{ recurso.cantidadTotal }}</span>
					</div>
				</div>

				<button
					v-if="!cargando && !errorCarga"
					type="button"
					class="secondary-button refresh-button"
					@click="cargarInventario"
				>
					Actualizar consulta
				</button>
			</section>

			<RouterLink to="/ong" class="back-link">
				Volver al panel principal
			</RouterLink>
		</div>
	</main>
</template>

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

.inventory-section {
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

.inventory-table {
	margin-top: 18px;
	border: 1px solid #e4e9e3;
	overflow-x: auto;
}

.table-row {
	display: grid;
	grid-template-columns: 2fr 1fr 1fr 1fr;
	gap: 8px;
	padding: 14px 16px;
	border-bottom: 1px solid #e7ece7;
	color: #718078;
	font-size: 11px;
	align-items: center;
}

.table-row:last-child {
	border-bottom: 0;
}

.table-header {
	color: #66766d;
	background: #f5f7f4;
	font-size: 9px;
	font-weight: 750;
	letter-spacing: .06em;
	text-transform: uppercase;
}

.resource-name {
	color: #2d4439;
	font-weight: 650;
	overflow-wrap: anywhere;
}

.resource-owner {
	display: block;
	margin-top: 4px;
	color: #8a958d;
	font-size: 10px;
	font-weight: 400;
}

.message {
	margin-top: 18px;
	padding: 16px;
	border: 1px solid #e4e9e3;
	background: #fffefa;
	color: #718078;
	font-size: 12px;
	line-height: 1.5;
	overflow-wrap: anywhere;
}

.message p {
	margin: 0;
}

.error-message {
	color: #9a5d50;
}

.secondary-button {
	padding: 9px 12px;
	border: 1px solid #d8e0d9;
	border-radius: 3px;
	background: #fffefa;
	color: #52785f;
	font-family: inherit;
	font-size: 11px;
	font-weight: 700;
	cursor: pointer;
}

.secondary-button:hover {
	background: #f2f6f2;
}

.refresh-button {
	margin-top: 16px;
}

.back-link {
	display: inline-block;
	margin-top: 28px;
	color: #52785f;
	font-size: 12px;
	text-decoration: none;
}

@media (max-width: 700px) {
	.topbar {
		padding: 0 18px;
	}

	.ong-view-inner {
		padding: 28px 18px;
	}

	.inventory-section {
		padding: 18px 12px;
	}

	.table-row {
		grid-template-columns: 1.5fr 1fr 1fr 1fr;
		gap: 5px;
		padding: 12px 8px;
		font-size: 10px;
	}

	.table-header {
		font-size: 8px;
		letter-spacing: .01em;
	}
}
</style>