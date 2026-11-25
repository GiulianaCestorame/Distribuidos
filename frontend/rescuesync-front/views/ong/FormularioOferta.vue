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
				Portal de organizaciones <span>/</span> Publicar ayuda
			</p>

			<h1>Cargar oferta</h1>
			<p class="intro">
				Completá los datos de los recursos que tu organización puede ofrecer.
			</p>

			<form @submit.prevent="registrarOferta">
				<div class="form-group">
					<label for="emergencia">Emergencia</label>

					<select
						id="emergencia"
						v-model="emergenciaSeleccionada"
						@change="seleccionarEmergencia"
						required
					>
						<option value="" disabled>
							Seleccioná una emergencia
						</option>

						<option
							v-for="emergencia in emergencias"
							:key="emergencia.id"
							:value="emergencia.id"
						>
							{{ emergencia.zonaAfectada }} -
							{{ emergencia.descripcion }}
						</option>
					</select>
				</div>

				<div v-if="emergenciaActual" class="emergencia-info">
					<div>
						<span>Zona afectada</span>
						<strong>{{ emergenciaActual.zonaAfectada }}</strong>
					</div>

					<div>
						<span>Gravedad</span>
						<strong>{{ emergenciaActual.nivelGravedad }}</strong>
					</div>

					<div>
						<span>Estado</span>
						<strong>{{ formatearEstado(emergenciaActual.estado) }}</strong>
					</div>
				</div>

				<div v-if="emergenciaActual" class="form-group">
					<label for="lote">Necesidad / Lote</label>

					<select
						id="lote"
						v-model="loteSeleccionado"
						@change="seleccionarLote"
						required
					>
						<option value="" disabled>
							Seleccioná un lote
						</option>

						<option
							v-for="lote in emergenciaActual.lotes"
							:key="lote.id"
							:value="lote.id"
						>
							{{ lote.nombre }} -
							{{ lote.cantidadRequerida }}
							{{ lote.unidadMedida }}
						</option>
					</select>
				</div>

				<div v-if="loteActual" class="lote-info">
					<div>
						<span>Necesidad</span>
						<strong>{{ loteActual.nombre }}</strong>
					</div>

					<div>
						<span>Cantidad requerida</span>
						<strong>
							{{ loteActual.cantidadRequerida }}
							{{ loteActual.unidadMedida }}
						</strong>
					</div>

					<div>
						<span>Cantidad cubierta</span>
						<strong>
							{{ loteActual.cantidadCubierta || 0 }}
							{{ loteActual.unidadMedida }}
						</strong>
					</div>
				</div>

				<div v-if="loteActual" class="form-group">
					<label for="ongNombre">Organización oferente</label>

					<input
						v-if="miOng"
						id="ongNombre"
						:value="miOng"
						type="text"
						readonly
					/>

					<select
						v-else-if="ongsDisponibles.length > 0"
						id="ongNombre"
						v-model="form.ongNombre"
						required
					>
						<option value="" disabled>
							Seleccioná tu organización
						</option>
						<option
							v-for="ong in ongsDisponibles"
							:key="ong.id"
							:value="ong.nombre"
						>
							{{ ong.nombre }} ({{ ong.nivelCertificacion }})
						</option>
					</select>

					<input
						v-else
						id="ongNombre"
						v-model="form.ongNombre"
						type="text"
						placeholder="Ej. Cruz Roja Argentina"
						required
					/>

					<small v-if="miOng">
						Organización vinculada a tu cuenta autenticada.
					</small>
				</div>

				<div v-if="loteActual" class="form-group">
					<label for="recursoOfrecido">Recurso ofrecido</label>

					<input
						id="recursoOfrecido"
						:value="loteActual.nombre"
						type="text"
						readonly
					/>

					<small>
						Este recurso corresponde a la necesidad seleccionada.
					</small>
				</div>

				<div v-if="loteActual" class="form-group">
					<label for="recursoNacional">
						Recurso del Catálogo Nacional (Sistema Nacional)
					</label>

					<select
						id="recursoNacional"
						v-model="form.recursoNacionalId"
						@change="onSeleccionarRecursoNacional"
					>
						<option :value="null">
							Sin vinculación nacional (recurso local)
						</option>

						<option
							v-for="rec in catalogoNacional"
							:key="rec.id"
							:value="rec.id"
						>
							{{ rec.tipoRecurso }} — {{ rec.ongNombre }} (Disponible: {{ rec.cantidadDisponible }})
						</option>
					</select>

					<small v-if="recursoNacionalActual">
						Stock disponible en el Sistema Nacional:
						<strong>{{ recursoNacionalActual.cantidadDisponible }}</strong> unidades.
					</small>
					<small v-else>
						Vinculá un recurso del inventario nacional para habilitar su bloqueo y liberación automática.
					</small>
				</div>

				<div v-if="loteActual && form.recursoNacionalId" class="form-group checkbox-group">
					<label class="checkbox-label" for="esConsumible">
						<input
							id="esConsumible"
							v-model="form.esConsumible"
							type="checkbox"
						/>
						<span>
							Es un insumo consumible (al finalizar la emergencia se descuenta del stock total en lugar de liberarse)
						</span>
					</label>
				</div>

				<div v-if="loteActual" class="form-group">
					<label for="cantidadOfrecida">Cantidad ofrecida</label>

					<div class="quantity-input">
						<input
							id="cantidadOfrecida"
							v-model.number="form.cantidadOfrecida"
							type="number"
							min="1"
							:max="maximoOfrecible"
							:placeholder="`Máximo ${maximoOfrecible}`"
							required
						/>

						<span>{{ loteActual.unidadMedida }}</span>
					</div>

					<small>
						Podés ofrecer entre 1 y
						{{ maximoOfrecible }}
						{{ loteActual.unidadMedida }}.
					</small>
				</div>

				<div v-if="loteActual" class="form-group">
					<label for="observaciones">Observaciones</label>

					<textarea
						id="observaciones"
						v-model="form.observaciones"
						rows="4"
						maxlength="1000"
						placeholder="Agregá información adicional sobre la oferta..."
					></textarea>
				</div>

				<p v-if="error" class="message error">
					{{ error }}
				</p>

				<p v-if="exito" class="message success">
					{{ exito }}
				</p>

				<div v-if="loteActual" class="actions">
					<RouterLink to="/ong" class="secondary-button">
						Cancelar
					</RouterLink>

					<button
						type="submit"
						class="primary-button"
						:disabled="cargando"
					>
						{{ cargando ? "Registrando..." : "Publicar oferta" }}
					</button>
				</div>
			</form>

			<RouterLink to="/ong" class="back-link">
				← Volver al panel principal
			</RouterLink>
		</div>
	</main>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import { getConvocatorias } from "@/api/emergenciaService.js";
import { getRecursosDisponibles, getOngsDisponibles } from "@/api/inventarioService.js";
import { crearOferta } from "@/api/ofertaService.js";

const API_BASE_URL = import.meta.env.VITE_API_URL || "http://localhost:8081";

const emergencias = ref([]);
const catalogoNacional = ref([]);
const emergenciaSeleccionada = ref("");
const loteSeleccionado = ref("");
const ongsDisponibles = ref([]);
const miOng = ref("");

const cargando = ref(false);
const error = ref("");
const exito = ref("");

const form = reactive({
	ongNombre: "",
	recursoOfrecido: "",
	cantidadOfrecida: null,
	observaciones: "",
	recursoNacionalId: null,
	esConsumible: false,
});

const emergenciaActual = computed(() => {
	return emergencias.value.find(
		(emergencia) =>
			emergencia.id === Number(emergenciaSeleccionada.value)
	);
});

const loteActual = computed(() => {
	if (!emergenciaActual.value) {
		return null;
	}

	return (
		emergenciaActual.value.lotes?.find(
			(lote) => lote.id === Number(loteSeleccionado.value)
		) || null
	);
});

const recursoNacionalActual = computed(() => {
	if (!form.recursoNacionalId) return null;
	return (
		catalogoNacional.value.find(
			(rec) => rec.id === Number(form.recursoNacionalId)
		) || null
	);
});

const maximoOfrecible = computed(() => {
	if (!loteActual.value) return 0;
	if (!recursoNacionalActual.value) {
		return loteActual.value.cantidadRequerida;
	}
	return Math.min(
		loteActual.value.cantidadRequerida,
		recursoNacionalActual.value.cantidadDisponible
	);
});

function obtenerUsuarioDesdeJwt() {
	const token = localStorage.getItem("auth_token");
	if (!token) return "";
	try {
		const payload = JSON.parse(atob(token.split(".")[1]));
		return payload.sub || "";
	} catch {
		return "";
	}
}

async function cargarMiOng() {
	const token = localStorage.getItem("auth_token");
	if (!token) return;

	try {
		const res = await fetch(`${API_BASE_URL}/ongs/mi-ong`, {
			headers: {
				Authorization: `Bearer ${token}`,
			},
		});
		if (res.ok) {
			const nombre = (await res.text()).trim();
			if (nombre) {
				miOng.value = nombre;
				form.ongNombre = nombre;
			}
		}
	} catch (err) {
		console.warn("No se pudo obtener la ONG vinculada al usuario:", err.message);
	}
}

async function cargarEmergencias() {
	error.value = "";

	try {
		emergencias.value = await getConvocatorias();

		if (emergencias.value.length === 0) {
			error.value =
				"No hay convocatorias abiertas disponibles para realizar una oferta.";
		}
	} catch (err) {
		console.error(err);
		error.value =
			err.message ||
			"No se pudieron cargar las convocatorias abiertas.";
	}
}

async function cargarCatalogoNacional() {
	try {
		const [recursos, ongs] = await Promise.all([
			getRecursosDisponibles(),
			getOngsDisponibles(),
		]);

		const listaRecursos = Array.isArray(recursos) ? recursos : [];
		if (miOng.value) {
			const nombreBuscado = miOng.value.toLowerCase();
			catalogoNacional.value = listaRecursos.filter(
				(r) => (r.ongNombre || "").trim().toLowerCase() === nombreBuscado
			);
		} else {
			catalogoNacional.value = listaRecursos;
		}

		ongsDisponibles.value = Array.isArray(ongs) ? ongs : [];
	} catch (err) {
		console.warn("No se pudo cargar el catálogo nacional:", err.message);
	}
}

function seleccionarEmergencia() {
	loteSeleccionado.value = "";
	exito.value = "";
	error.value = "";
}

function seleccionarLote() {
	exito.value = "";
	error.value = "";

	if (loteActual.value) {
		form.recursoOfrecido = loteActual.value.nombre;
		form.cantidadOfrecida = null;
		form.recursoNacionalId = null;
		form.esConsumible = false;
	}
}

function onSeleccionarRecursoNacional() {
	error.value = "";
	const rec = recursoNacionalActual.value;
	if (!rec) {
		form.esConsumible = false;
		return;
	}

	if (!miOng.value && rec.ongNombre) {
		form.ongNombre = rec.ongNombre;
	}

	const tipo = (rec.tipoRecurso || "").toLowerCase();
	form.esConsumible =
		tipo.includes("alimento") ||
		tipo.includes("agua") ||
		tipo.includes("botiqu") ||
		tipo.includes("racion") ||
		tipo.includes("medicamento");
}

function formatearEstado(estado) {
	const estados = {
		REGISTRADA: "Registrada",
		CON_LOTES: "Con lotes",
		CONVOCATORIA_ABIERTA: "Convocatoria abierta",
		EVALUANDO: "Evaluando",
		ADJUDICADA: "Adjudicada",
		FINALIZADA: "Finalizada",
	};

	return estados[estado] || estado;
}

async function registrarOferta() {
	error.value = "";
	exito.value = "";

	if (!loteActual.value) {
		error.value = "Seleccioná un lote antes de publicar la oferta.";
		return;
	}

	const ongFinal = (miOng.value || form.ongNombre).trim();
	if (!ongFinal) {
		error.value = "El nombre de la ONG es obligatorio.";
		return;
	}

	if (!form.recursoOfrecido.trim()) {
		error.value =
			"El detalle del recurso o personal ofrecido es obligatorio.";
		return;
	}

	if (
		form.cantidadOfrecida === null ||
		form.cantidadOfrecida === "" ||
		form.cantidadOfrecida < 1
	) {
		error.value = "La cantidad ofrecida debe ser al menos 1.";
		return;
	}

	if (form.cantidadOfrecida > loteActual.value.cantidadRequerida) {
		error.value =
			`La cantidad ofrecida no puede superar los ` +
			`${loteActual.value.cantidadRequerida} ` +
			`${loteActual.value.unidadMedida}.`;
		return;
	}

	if (
		recursoNacionalActual.value &&
		form.cantidadOfrecida > recursoNacionalActual.value.cantidadDisponible
	) {
		error.value =
			`La cantidad ofrecida supera el stock disponible en el Sistema Nacional ` +
			`(${recursoNacionalActual.value.cantidadDisponible}).`;
		return;
	}

	cargando.value = true;

	try {
		await crearOferta(loteActual.value.id, {
			ongNombre: ongFinal,
			recursoOfrecido: form.recursoOfrecido.trim(),
			cantidadOfrecida: form.cantidadOfrecida,
			observaciones: form.observaciones.trim(),
			recursoNacionalId: form.recursoNacionalId,
			esConsumible: form.esConsumible,
		});

		exito.value = "La oferta fue registrada correctamente.";

		const loteActualId = loteActual.value.id;
		form.ongNombre = miOng.value || obtenerUsuarioDesdeJwt();
		form.recursoOfrecido = "";
		form.cantidadOfrecida = null;
		form.observaciones = "";
		form.recursoNacionalId = null;
		form.esConsumible = false;

		await Promise.all([cargarEmergencias(), cargarCatalogoNacional()]);

		const emergencia = emergencias.value.find(
			(item) =>
				item.id === Number(emergenciaSeleccionada.value)
		);

		if (emergencia) {
			emergenciaSeleccionada.value = emergencia.id;
			loteSeleccionado.value = loteActualId || "";
		}
	} catch (err) {
		console.error(err);
		error.value =
			err.message || "Ocurrió un error al registrar la oferta.";
	} finally {
		cargando.value = false;
	}
}

onMounted(async () => {
	await cargarMiOng();
	await Promise.all([cargarEmergencias(), cargarCatalogoNacional()]);
});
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
	letter-spacing: 0.12em;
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
	margin-bottom: 32px;
	color: #718078;
	font-size: 13px;
	line-height: 1.6;
}

.form-group {
	margin-bottom: 22px;
}

.form-group label {
	display: block;
	margin-bottom: 8px;
	color: #34443d;
	font-size: 12px;
	font-weight: 700;
}

.checkbox-group {
	padding: 12px 14px;
	background: #f3f5f2;
	border: 1px solid #e1e6e2;
	border-radius: 4px;
}

.form-group .checkbox-label {
	display: flex;
	align-items: flex-start;
	gap: 10px;
	margin-bottom: 0;
	font-weight: 600;
	line-height: 1.45;
	cursor: pointer;
}

.checkbox-label input[type="checkbox"] {
	width: 16px;
	height: 16px;
	margin-top: 2px;
	accent-color: #52785f;
	flex-shrink: 0;
}

input,
select,
textarea {
	width: 100%;
	box-sizing: border-box;
	border: 1px solid #d4dbd6;
	border-radius: 4px;
	padding: 12px 13px;
	background: #fff;
	color: #26352f;
	font-family: inherit;
	font-size: 13px;
	outline: none;
	transition: border-color 0.2s, box-shadow 0.2s;
}

input:focus,
select:focus,
textarea:focus {
	border-color: #52785f;
	box-shadow: 0 0 0 3px #52785f14;
}

textarea {
	resize: vertical;
	min-height: 100px;
}

.quantity-input {
	display: flex;
	align-items: center;
	gap: 10px;
}

.quantity-input input {
	flex: 1;
}

.quantity-input span {
	min-width: 70px;
	color: #718078;
	font-size: 12px;
}

small {
	display: block;
	margin-top: 7px;
	color: #89948e;
	font-size: 11px;
}

.emergencia-info,
.lote-info {
	display: grid;
	grid-template-columns: repeat(3, 1fr);
	gap: 12px;
	margin: -4px 0 24px;
	padding: 16px;
	background: #f3f5f2;
	border: 1px solid #e1e6e2;
}

.emergencia-info div,
.lote-info div {
	display: flex;
	flex-direction: column;
	gap: 5px;
}

.emergencia-info span,
.lote-info span {
	color: #89948e;
	font-size: 10px;
	font-weight: 700;
	letter-spacing: 0.06em;
	text-transform: uppercase;
}

.emergencia-info strong,
.lote-info strong {
	color: #34443d;
	font-size: 12px;
	font-weight: 600;
}

.message {
	margin: 20px 0;
	padding: 13px 15px;
	border-radius: 4px;
	font-size: 12px;
	line-height: 1.5;
}

.message.error {
	background: #f9eeee;
	border: 1px solid #ead1d1;
	color: #8b4d4d;
}

.message.success {
	background: #edf5ef;
	border: 1px solid #d1e2d5;
	color: #52785f;
}

.actions {
	display: flex;
	justify-content: flex-end;
	gap: 10px;
	margin-top: 28px;
}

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

.secondary-button {
	border: 1px solid #d4dbd6;
	background: #fff;
	color: #52785f;
}

.secondary-button:hover {
	background: #f4f6f3;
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

@media (max-width: 640px) {
	.topbar {
		padding: 0 18px;
	}

	.ong-view {
		padding: 0 14px 30px;
	}

	.ong-view-inner {
		padding: 26px 20px;
	}

	h1 {
		font-size: 30px;
	}

	.emergencia-info,
	.lote-info {
		grid-template-columns: 1fr;
	}

	.actions {
		flex-direction: column-reverse;
	}

	.primary-button,
	.secondary-button {
		width: 100%;
	}
}
</style>