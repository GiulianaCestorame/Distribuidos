<script setup>
import { computed, onMounted, ref } from 'vue'

const ofertas = ref([])
const ofertaSeleccionadaId = ref(null)
const cargando = ref(true)
const error = ref(false)

const ofertaSeleccionada = computed(() =>
	ofertas.value.find(oferta => oferta.id === ofertaSeleccionadaId.value)
)

const seleccionarOferta = (oferta) => {
	ofertaSeleccionadaId.value = oferta.id
}

onMounted(async () => {
	try {
		const response = await fetch('http://localhost:8082/api/ofertas')

		if (!response.ok) {
			throw new Error('Error al obtener las ofertas')
		}

		ofertas.value = await response.json()
	} catch (err) {
		console.error('Error al cargar ofertas:', err)
		error.value = true
	} finally {
		cargando.value = false
	}
})
</script>

<template>
	<main class="ong-view">
		<div class="ong-view-inner">
			<p class="eyebrow">Portal de organizaciones <span>/</span> Seguimiento</p>

			<h1>Editar ofertas</h1>

			<p>
				Revisá el estado de tus ofertas y seleccioná una para consultar o modificar sus datos.
			</p>

			<div v-if="cargando" class="message">
				Cargando ofertas...
			</div>

			<div v-else-if="error" class="message error-message">
				No se pudieron cargar las ofertas.
			</div>

			<div v-else-if="ofertas.length === 0" class="message">
				No hay ofertas registradas.
			</div>

			<div v-else class="offers-layout">
				<section class="offers-list">
					<h2>Ofertas registradas</h2>

					<button
						v-for="oferta in ofertas"
						:key="oferta.id"
						class="offer-item"
						:class="{ selected: oferta.id === ofertaSeleccionadaId }"
						@click="seleccionarOferta(oferta)"
					>
						<strong>{{ oferta.recursoOfrecido }}</strong>

						<span>
							Cantidad ofrecida: {{ oferta.cantidadOfrecida }}
						</span>

						<small>
							{{ oferta.ongNombre }}
						</small>
					</button>
				</section>

				<section v-if="ofertaSeleccionada" class="offer-edit">
					<h2>Detalle de la oferta</h2>

					<label>
						ONG
						<input
							v-model="ofertaSeleccionada.ongNombre"
							type="text"
						>
					</label>

					<label>
						Recurso ofrecido
						<input
							v-model="ofertaSeleccionada.recursoOfrecido"
							type="text"
						>
					</label>

					<label>
						Cantidad ofrecida
						<input
							v-model="ofertaSeleccionada.cantidadOfrecida"
							type="number"
							min="0"
						>
					</label>

					<label>
						Observaciones
						<textarea
							v-model="ofertaSeleccionada.observaciones"
							rows="4"
						></textarea>
					</label>

					<p class="pending-message">
						⚠️ No se puede cambiar realmente (No hay donde enganchar en el back).⚠️
					</p>

					<button
						type="button"
						class="primary-button"
						disabled
					>
						Guardar cambios
					</button>
				</section>
			</div>

			<RouterLink to="/ong" class="back-link">
				← Volver al panel principal
			</RouterLink>
		</div>
	</main>
</template>

<style scoped>

.primary-button,
.secondary-button {
	display: inline-flex;
	align-items: center;
	justify-content: center;
	min-height: 40px;
	padding: 0 18px;
	border-radius: 4px;
	font-family: inherit;
	font-size: 12px;
	font-weight: 700;
	text-decoration: none;
	cursor: pointer;
	box-sizing: border-box;
}

.primary-button {
	border: 1px solid #52785f;
	background: #52785f;
	color: #fff;
}

.primary-button:hover:not(:disabled) {
	background: #44694f;
}

.primary-button:disabled {
	opacity: 0.6;
	cursor: not-allowed;
}

.ong-view {
	min-height: 100vh;
	padding: 48px 24px;
	color: #1b2b26;
	background: #f0f2ee;
	font-family: "Aptos", "Segoe UI", sans-serif;
}

.ong-view-inner {
	width: min(760px, 100%);
	margin: 0 auto;
	padding: 40px;
	background: #fffefa;
	box-shadow: 0 12px 36px #23352b12;
}

.eyebrow {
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

p {
	color: #718078;
	font-size: 13px;
}

.back-link {
	display: inline-block;
	margin-top: 22px;
	color: #52785f;
	font-size: 12px;
	text-decoration: none;
}

.offers-layout {
	margin-top: 30px;
	display: grid;
	grid-template-columns: 280px 1fr;
	gap: 24px;
}

.offers-list,
.offer-edit {
	padding: 22px;
	border: 1px solid #e4e9e3;
	background: #fffefa;
}

.offers-list h2,
.offer-edit h2 {
	margin: 0 0 18px;
	color: #2d4439;
	font-family: Georgia, serif;
	font-size: 20px;
	font-weight: 400;
}

.offer-item {
	width: 100%;
	margin-bottom: 10px;
	padding: 14px;
	display: flex;
	flex-direction: column;
	align-items: flex-start;
	gap: 4px;
	border: 1px solid #e4e9e3;
	background: #fffefa;
	color: #2d4439;
	text-align: left;
	cursor: pointer;
}

.offer-item:hover,
.offer-item.selected {
	border-color: #b8c9bc;
	background: #f2f6f2;
}

.offer-item strong {
	font-size: 12px;
}

.offer-item span {
	color: #537b62;
	font-size: 11px;
}

.offer-item small {
	color: #8a958d;
	font-size: 9px;
}

.offer-edit {
	display: flex;
	flex-direction: column;
	gap: 16px;
}

.offer-edit label {
	display: flex;
	flex-direction: column;
	gap: 6px;
	color: #718078;
	font-size: 10px;
	font-weight: 700;
}

.offer-edit input,
.offer-edit textarea {
	padding: 10px;
	border: 1px solid #d8e0d9;
	background: #fffefa;
	color: #2d4439;
	font: inherit;
}

.message {
	margin-top: 25px;
	padding: 16px;
	color: #718078;
	font-size: 12px;
	border: 1px solid #e4e9e3;
	background: #fffefa;
}

.error-message {
	color: #9a5d50;
}

.pending-message {
	margin: 0;
	padding-top: 4px;
	color: #a66e2f;
	font-size: 10px;
	line-height: 1.5;
}

@media (max-width: 700px) {
	.offers-layout {
		grid-template-columns: 1fr;
	}
}
</style>