<template>
	<main class="ong-view">
		<header class="topbar">
			<RouterLink class="brand-lockup" to="/" aria-label="RescueSync, volver al acceso">
				<span class="brand-mark" aria-hidden="true">R</span>
				<span>RescueSync</span>
			</RouterLink>
		</header>

		<div class="ong-view-inner">
			<p class="eyebrow">
				Portal de organizaciones <span>/</span> Novedades
			</p>

			<h1>Notificaciones</h1>

			<p class="intro">
				Consultá las convocatorias disponibles y las novedades
				relacionadas con tus ofertas de ayuda.
			</p>

			<section class="notifications-section">
				<div class="section-header">
					<div>
						<p class="section-kicker">Actividad reciente</p>
						<h2>Convocatorias abiertas</h2>
					</div>

					<span class="section-index">01</span>
				</div>

				<div v-if="cargando" class="status-message">
					Cargando convocatorias...
				</div>

				<div v-else-if="error" class="status-message error-message">
					<strong>No se pudieron cargar las convocatorias.</strong>
					<p>{{ error }}</p>

					<button
						type="button"
						class="primary-button"
						@click="cargarConvocatorias"
					>
						Reintentar
					</button>
				</div>

				<div
					v-else-if="convocatorias.length === 0"
					class="empty-state"
				>
					<strong>No hay convocatorias abiertas.</strong>
					<p>
						Cuando una emergencia tenga su convocatoria abierta,
						aparecerá acá para que puedas consultar las necesidades
						y preparar una oferta.
					</p>
				</div>

				<div v-else class="notification-list">
					<article
						v-for="emergencia in convocatorias"
						:key="emergencia.id"
						class="notification-item"
					>
						<span
							class="notification-icon notification-icon-amber"
							aria-hidden="true"
						>
							!
						</span>

						<div class="notification-content">
							<strong>Convocatoria disponible</strong>

							<p>
								Hay una convocatoria abierta para la emergencia
								en {{ emergencia.zonaAfectada }}.
							</p>

							<p v-if="emergencia.descripcion">
								{{ emergencia.descripcion }}
							</p>

							<div class="notification-details">
								<span>
									Emergencia #{{ emergencia.id }}
								</span>

								<span>
									Gravedad:
									{{ emergencia.nivelGravedad || 'No especificada' }}
								</span>

								<span>
									{{ emergencia.lotes?.length ?? 0 }}
									{{ emergencia.lotes?.length === 1 ? 'lote' : 'lotes' }}
								</span>
							</div>
						</div>

						<span class="notification-status">
							Abierta
						</span>
					</article>
				</div>

				<p class="pending-message">
					Las convocatorias se consultan al backend local cuando
					se abre esta pantalla. Todavía no son notificaciones
					persistentes ni avisos automáticos.
				</p>
			</section>

			<section class="notifications-section">
				<div class="section-header">
					<div>
						<p class="section-kicker">Adjudicaciones</p>
						<h2>Estado de tus ofertas</h2>
					</div>

					<span class="section-index">02</span>
				</div>

				<div class="empty-state">
					<strong>
						Consulta de adjudicaciones pendiente.
					</strong>

					<p>
						El backend local todavía no expone un endpoint que
						permita consultar qué ofertas fueron seleccionadas
						por un municipio. Esta sección se podrá conectar
						cuando esa funcionalidad esté disponible.
					</p>
				</div>
			</section>

			<RouterLink to="/ong" class="back-link">
				← Volver al panel principal
			</RouterLink>
		</div>
	</main>
</template>

<script setup>
import { onMounted, ref } from 'vue'

const apiBaseUrl = 'http://localhost:8082/api'

const convocatorias = ref([])
const cargando = ref(false)
const error = ref('')

async function cargarConvocatorias() {
	cargando.value = true
	error.value = ''

	try {
		const response = await fetch(
			`${apiBaseUrl}/emergencias/convocatorias`,
			{
				headers: {
					Authorization: `Bearer ${localStorage.getItem('auth_token')}`,
				},
			}
		)

		if (!response.ok) {
			throw new Error(
				`El backend respondió con el estado HTTP ${response.status}.`
			)
		}

		const data = await response.json()

		if (!Array.isArray(data)) {
			throw new Error(
				'La respuesta del backend no tiene el formato esperado.'
			)
		}

		convocatorias.value = data
	} catch (err) {
		console.error('Error al cargar convocatorias:', err)

		error.value =
			err.message ||
			'No se pudo establecer conexión con el backend local.'
	} finally {
		cargando.value = false
	}
}

onMounted(cargarConvocatorias)
</script>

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

.notifications-section {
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

.notification-list {
	margin-top: 18px;
}

.notification-item {
	padding: 18px 0;
	display: flex;
	align-items: center;
	gap: 14px;
	border-bottom: 1px solid #e7ece7;
}

.notification-item:last-child {
	border-bottom: 0;
}

.notification-icon {
	width: 35px;
	height: 35px;
	flex: 0 0 auto;
	display: grid;
	place-items: center;
	border-radius: 50%;
	font-family: Georgia, serif;
	font-weight: 700;
}

.notification-icon-amber {
	color: #a66e2f;
	background: #f7e8d0;
}

.notification-content {
	min-width: 0;
	flex: 1;
}

.notification-content strong {
	display: block;
	color: #2d4439;
	font-size: 12px;
}

.notification-content p {
	margin: 5px 0;
	color: #7b877f;
	font-size: 10px;
	line-height: 1.5;
}

.notification-details {
	margin-top: 10px;
	display: flex;
	flex-wrap: wrap;
	gap: 7px 14px;
	color: #718078;
	font-size: 10px;
}

.notification-status {
	padding: 5px 8px;
	color: #a66e2f;
	background: #f7e8d0;
	font-size: 9px;
	font-weight: 700;
	white-space: nowrap;
}

.status-message,
.empty-state {
	padding: 20px;
	border: 1px solid #e4e9e3;
	background: #f5f7f4;
	color: #718078;
	font-size: 12px;
	line-height: 1.6;
}

.status-message {
	margin-top: 18px;
}

.status-message strong,
.empty-state strong {
	display: block;
	margin-bottom: 5px;
	color: #34443c;
	font-size: 12px;
}

.status-message p,
.empty-state p {
	margin: 5px 0 0;
}

.error-message {
	border-color: #ead1d1;
	background: #f9eeee;
	color: #8b4d4d;
}

.pending-message {
	margin: 16px 0 0;
	color: #a66e2f;
	font-size: 10px;
	line-height: 1.5;
}

.primary-button {
	margin-top: 14px;
	padding: 11px 18px;
	border: 1px solid #52785f;
	border-radius: 4px;
	background: #52785f;
	color: #fff;
	font-family: inherit;
	font-size: 11px;
	font-weight: 700;
	cursor: pointer;
}

.primary-button:hover {
	background: #44694f;
}

.back-link {
	display: inline-block;
	margin-top: 28px;
	color: #52785f;
	font-size: 12px;
	text-decoration: none;
}

.back-link:hover {
	text-decoration: underline;
}

@media (max-width: 700px) {
	.topbar {
		padding: 0 18px;
	}

	.ong-view {
		padding: 0 14px 30px;
	}

	.ong-view-inner {
		padding: 28px;
	}

	.notification-item {
		align-items: flex-start;
	}

	.notification-status {
		display: none;
	}
}
</style>