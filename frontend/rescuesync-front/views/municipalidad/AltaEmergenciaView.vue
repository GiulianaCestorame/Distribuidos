<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()

// PROVISORIO: Esta función limpia todo dato que se tenga del usuario (auth_token, user_role)
function logout() {
	localStorage.clear()
	router.push("/")
}

const apiBaseUrl = import.meta.env.VITE_API_URL || 'http://localhost:8082/api'
const severityOptions = [
	{ value: 'BAJA', label: 'Baja' },
	{ value: 'MEDIA', label: 'Media' },
	{ value: 'ALTA', label: 'Alta' },
]

const emergency = reactive({
	nivelGravedad: '',
	zonaAfectada: '',
	descripcion: '',
})
const isSubmitting = ref(false)
const feedback = ref({ type: '', message: '' })

async function registerEmergency() {
	isSubmitting.value = true
	feedback.value = { type: '', message: '' }

	try {
		const response = await fetch(`${apiBaseUrl}/emergencias/registrar`, {
			method: 'POST',
			headers: { 'Content-Type': 'application/json', 'Authorization': `Bearer ${localStorage.getItem('auth_token')}` },
			body: JSON.stringify({
				nivelGravedad: emergency.nivelGravedad,
				zonaAfectada: emergency.zonaAfectada.trim(),
				descripcion: emergency.descripcion.trim(),
			}),
		})

		if (!response.ok) {
			throw new Error('El sistema no pudo completar el registro. Revisa los datos e inténtalo de nuevo.')
		}

		const confirmation = await response.text()
		feedback.value = {
			type: 'success',
			message: confirmation || 'Emergencia registrada correctamente.',
		}
		emergency.nivelGravedad = ''
		emergency.zonaAfectada = ''
		emergency.descripcion = ''
	} catch (error) {
		feedback.value = {
			type: 'error',
			message: error instanceof TypeError
				? 'No se pudo conectar con el sistema. Verifica que el servicio esté disponible e inténtalo de nuevo.'
				: error.message,
		}
	} finally {
		isSubmitting.value = false
	}
}
</script>

<template>
	<main class="emergency-page">
		<header class="topbar">
			<RouterLink class="brand-lockup" to="/" aria-label="RescueSync, volver al acceso">
				<span class="brand-mark" aria-hidden="true">R</span>
				<span>RescueSync</span>
			</RouterLink>
			<span class="role-label">Portal municipal</span>
		</header>

		<div class="page-content">
			<div class="page-heading">
				<div>
					<p class="eyebrow">Gestión de emergencias <span>/</span> Nuevo registro</p>
					<h1>Registrar emergencia</h1>
					<p class="page-intro">Informa la situación inicial para activar la coordinación de respuesta.</p>
				</div>
				<div class="required-note"><span aria-hidden="true">*</span> Campos obligatorios</div>
			</div>

			<div class="content-grid">
				<section class="form-section" aria-labelledby="form-title">
					<div class="section-heading">
						<div>
							<p class="section-kicker">Información inicial</p>
							<h2 id="form-title">Datos de la emergencia</h2>
						</div>
						<span class="section-index">01</span>
					</div>

					<form class="emergency-form" @submit.prevent="registerEmergency">
						<fieldset class="field-group severity-group">
							<legend>Nivel de gravedad <span class="required-mark">*</span></legend>
							<div class="severity-options">
								<label
									v-for="option in severityOptions"
									:key="option.value"
									class="severity-option"
									:class="[`severity-${option.value.toLowerCase()}`, { selected: emergency.nivelGravedad === option.value }]"
								>
									<input
										v-model="emergency.nivelGravedad"
										type="radio"
										name="nivelGravedad"
										:value="option.value"
										required
									>
									<span class="severity-indicator" aria-hidden="true"></span>
									<span class="severity-copy">
										<span class="severity-label">{{ option.label }}</span>
										<span class="severity-description">{{ option.description }}</span>
									</span>
								</label>
							</div>
						</fieldset>

						<div class="field-group">
							<label for="zonaAfectada">Zona afectada <span class="required-mark">*</span></label>
							<input
								id="zonaAfectada"
								v-model="emergency.zonaAfectada"
								name="zonaAfectada"
								type="text"
								maxlength="180"
								autocomplete="address-level2"
								placeholder="Localidad, barrio o referencia geográfica"
								required
							>
						</div>

						<div class="field-group">
							<div class="label-row">
								<label for="descripcion">Descripción inicial <span class="required-mark">*</span></label>
								<span class="field-hint">{{ emergency.descripcion.length }}/1200</span>
							</div>
							<textarea
								id="descripcion"
								v-model="emergency.descripcion"
								name="descripcion"
								rows="5"
								maxlength="1200"
								placeholder="Describe qué ocurrió, cuándo se detectó y qué necesidades se conocen hasta el momento."
								required
							></textarea>
							<p class="helper-text">Incluye solo información confirmada.</p>
						</div>

						<div v-if="feedback.message" class="feedback" :class="`feedback-${feedback.type}`" :role="feedback.type === 'error' ? 'alert' : 'status'" aria-live="polite">
							<span class="feedback-mark" aria-hidden="true">{{ feedback.type === 'success' ? '✓' : '!' }}</span>
							<p>{{ feedback.message }}</p>
						</div>

						<div class="form-actions">
							<button class="submit-button" type="submit" :disabled="isSubmitting">
								<span>{{ isSubmitting ? 'Registrando…' : 'Registrar emergencia' }}</span>
								<span v-if="!isSubmitting" aria-hidden="true">→</span>
							</button>
							<p class="submit-note">Al registrar, la emergencia se enviará al sistema de coordinación.</p>
						</div>
					</form>
				</section>

				<aside class="guidance-panel" aria-labelledby="guidance-title">
					<div class="guidance-symbol" aria-hidden="true">i</div>
					<p class="section-kicker">Registro responsable</p>
					<h2 id="guidance-title">Una descripción clara ayuda a coordinar mejor.</h2>
					<div class="guidance-divider"></div>
					<p class="guidance-copy">Registra los datos conocidos en este momento. No retrases la comunicación de una emergencia.</p>
					<div class="guidance-footer">
						<span class="guidance-dot"></span>
						<span>El registro inicia la derivación al coordinador regional.</span>
					</div>
				</aside>
			</div>

			<footer class="page-footer">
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

.logout-button {
  margin-left: auto; /* Empuja el botón hacia la derecha */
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

.emergency-page,
.emergency-page * {
	box-sizing: border-box;
}

.emergency-page {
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

.required-note {
	flex: 0 0 auto;
	padding-bottom: 4px;
	color: #758178;
	font-size: 11px;
}

.required-note span,
.required-mark {
	color: #b14d3e;
	font-weight: 750;
}

.content-grid {
	display: grid;
	grid-template-columns: minmax(0, 1fr) 265px;
	align-items: stretch;
	background: #fffefa;
	box-shadow: 0 12px 36px #23352b12;
}

.form-section {
	min-width: 0;
	padding: 29px 34px 30px;
}

.section-heading {
	padding-bottom: 20px;
	display: flex;
	align-items: center;
	justify-content: space-between;
	border-bottom: 1px solid #e8ece7;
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

.emergency-form {
	display: grid;
	gap: 22px;
	padding-top: 22px;
}

.field-group {
	min-width: 0;
	margin: 0;
	padding: 0;
	display: grid;
	gap: 9px;
	border: 0;
}

.field-group > label,
.field-group legend {
	padding: 0;
	color: #34443d;
	font-size: 12px;
	font-weight: 700;
}

.severity-options {
	display: grid;
	grid-template-columns: repeat(3, minmax(0, 1fr));
	gap: 9px;
}

.severity-option {
	position: relative;
	min-height: 68px;
	padding: 12px 10px;
	display: flex;
	align-items: flex-start;
	gap: 9px;
	border: 1px solid #dce2dc;
	border-radius: 3px;
	background: #fff;
	cursor: pointer;
	transition: border-color 150ms ease, background-color 150ms ease, box-shadow 150ms ease;
}

.severity-option:has(input:checked) {
	border-color: #718b7d;
	background: #f5f8f4;
	box-shadow: inset 0 0 0 1px #718b7d;
}

.severity-option:has(input:focus-visible) {
	outline: 3px solid #dfa04a88;
	outline-offset: 2px;
}

.severity-option input {
	position: absolute;
	width: 1px;
	height: 1px;
	opacity: 0;
}

.severity-indicator {
	width: 9px;
	height: 9px;
	flex: 0 0 auto;
	margin-top: 4px;
	border-radius: 50%;
	background: #72a27b;
	box-shadow: 0 0 0 3px #72a27b20;
}

.severity-media .severity-indicator {
	background: #dfa04a;
	box-shadow: 0 0 0 3px #dfa04a24;
}

.severity-alta .severity-indicator {
	background: #c75f4c;
	box-shadow: 0 0 0 3px #c75f4c20;
}

.severity-copy {
	min-width: 0;
	display: grid;
	gap: 4px;
}

.severity-label {
	color: #273831;
	font-size: 12px;
	font-weight: 750;
}

.severity-description {
	color: #77837b;
	font-size: 9px;
	line-height: 1.35;
}

.field-group > input,
.field-group textarea {
	width: 100%;
	border: 1px solid #d9e0d9;
	border-radius: 3px;
	outline: none;
	color: var(--ink);
	background: #fff;
	font: inherit;
	font-size: 12px;
	transition: border-color 150ms ease, box-shadow 150ms ease;
}

.field-group > input {
	min-height: 45px;
	padding: 0 12px;
}

.field-group textarea {
	min-height: 120px;
	padding: 11px 12px;
	resize: vertical;
	line-height: 1.55;
}

.field-group > input::placeholder,
.field-group textarea::placeholder {
	color: #a1aaa3;
}

.field-group > input:focus-visible,
.field-group textarea:focus-visible {
	border-color: #477565;
	box-shadow: 0 0 0 3px #47756520;
}

.label-row {
	display: flex;
	align-items: center;
	justify-content: space-between;
	gap: 12px;
}

.label-row label {
	color: #34443d;
	font-size: 12px;
	font-weight: 700;
}

.field-hint,
.helper-text {
	color: #829087;
	font-size: 10px;
}

.helper-text {
	margin: -3px 0 0;
	line-height: 1.45;
}

.feedback {
	padding: 11px 13px;
	display: flex;
	align-items: flex-start;
	gap: 9px;
	border: 1px solid;
	border-radius: 3px;
}

.feedback-success {
	border-color: #b9d3bd;
	color: #285b38;
	background: #f0f7f0;
}

.feedback-error {
	border-color: #e6c2b9;
	color: #8e3d32;
	background: #fff5f2;
}

.feedback-mark {
	width: 17px;
	height: 17px;
	flex: 0 0 auto;
	display: grid;
	place-items: center;
	border: 1px solid currentColor;
	border-radius: 50%;
	font-size: 10px;
	font-weight: 750;
}

.feedback p {
	margin: 1px 0 0;
	font-size: 11px;
	line-height: 1.45;
}

.form-actions {
	display: grid;
	justify-items: start;
	gap: 9px;
}

.submit-button {
	width: min(100%, 260px);
	min-height: 47px;
	padding: 0 15px;
	display: flex;
	align-items: center;
	justify-content: space-between;
	border: 0;
	border-radius: 3px;
	color: #fffefa;
	background: var(--forest);
	font: inherit;
	font-size: 12px;
	font-weight: 700;
	cursor: pointer;
	transition: background-color 150ms ease, opacity 150ms ease;
}

.submit-button:hover:not(:disabled) {
	background: #245343;
}

.submit-button:focus-visible {
	outline: 3px solid #dfa04a;
	outline-offset: 3px;
}

.submit-button:disabled {
	cursor: wait;
	opacity: 0.68;
}

.submit-button span:last-child {
	color: #f0bd69;
	font-size: 18px;
}

.submit-note {
	margin: 0;
	color: #7b877f;
	font-size: 10px;
	line-height: 1.45;
}

.guidance-panel {
	position: relative;
	overflow: hidden;
	padding: 31px 25px 23px;
	display: flex;
	flex-direction: column;
	align-items: flex-start;
	color: #edf2eb;
	background:
		radial-gradient(ellipse at 90% 10%, #42695a 0, transparent 47%),
		linear-gradient(150deg, #1c4438, #112e27);
}

.guidance-panel::after {
	position: absolute;
	right: -123px;
	bottom: -165px;
	width: 300px;
	height: 300px;
	border: 1px solid #ffffff1a;
	border-radius: 50%;
	box-shadow: 0 0 0 25px #ffffff08, 0 0 0 50px #ffffff05;
	content: "";
	pointer-events: none;
}

.guidance-symbol {
	width: 27px;
	height: 27px;
	margin-bottom: 36px;
	display: grid;
	place-items: center;
	border: 1px solid #e5a34a99;
	border-radius: 50%;
	color: #efbd71;
	font-family: Georgia, serif;
	font-size: 16px;
	font-style: italic;
}

.guidance-panel .section-kicker {
	color: #bdcfc3;
}

.guidance-panel h2 {
	margin: 12px 0 0;
	font-family: Georgia, "Times New Roman", serif;
	font-size: 25px;
	font-weight: 400;
	line-height: 1.22;
}

.guidance-divider {
	width: 32px;
	height: 2px;
	margin: 22px 0 17px;
	background: var(--signal);
}

.guidance-copy {
	margin: 0;
	color: #c2d0c6;
	font-size: 11px;
	line-height: 1.7;
}

.guidance-footer {
	position: relative;
	z-index: 1;
	margin-top: auto;
	padding-top: 35px;
	display: flex;
	align-items: flex-start;
	gap: 9px;
	color: #dce6dd;
	font-size: 10px;
	line-height: 1.5;
}

.guidance-dot {
	width: 7px;
	height: 7px;
	flex: 0 0 auto;
	margin-top: 3px;
	border-radius: 50%;
	background: var(--signal);
}

.page-footer {
	padding-top: 17px;
	display: flex;
	align-items: center;
	justify-content: space-between;
	gap: 12px;
	color: #7a867e;
	font-size: 10px;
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

.back-link:focus-visible,
.brand-lockup:focus-visible {
	outline: 2px solid #dfa04a;
	outline-offset: 4px;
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
		gap: 10px;
	}

	.page-heading h1 {
		font-size: 32px;
	}

	.required-note {
		padding: 0;
	}

	.content-grid {
		grid-template-columns: minmax(0, 1fr);
	}

	.form-section {
		padding: 23px 20px 25px;
	}

	.severity-options {
		grid-template-columns: 1fr;
	}

	.severity-option {
		min-height: 56px;
		align-items: center;
	}

	.severity-indicator {
		margin-top: 0;
	}

	.guidance-panel {
		min-height: 0;
		padding: 21px 20px;
	}

	.guidance-symbol {
		margin-bottom: 20px;
	}

	.guidance-panel h2 {
		max-width: 380px;
		font-size: 22px;
	}

	.guidance-footer {
		margin-top: 20px;
		padding-top: 0;
	}

	.page-footer {
		align-items: flex-start;
		flex-direction: column;
	}
}

@media (prefers-reduced-motion: reduce) {
	*,
	*::before,
	*::after {
		animation-duration: 0.01ms !important;
		animation-iteration-count: 1 !important;
		scroll-behavior: auto !important;
		transition-duration: 0.01ms !important;
	}
}
</style>
