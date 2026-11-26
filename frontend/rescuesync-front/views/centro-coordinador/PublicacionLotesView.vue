<template>
  <main class="coordinator-view">
    <header class="topbar">
      <RouterLink class="brand-lockup" to="/" aria-label="RescueSync, volver al acceso">
        <span class="brand-mark" aria-hidden="true">R</span>
        <span>RescueSync</span>
      </RouterLink>
    </header>

    <div class="page-shell">
      <header class="page-header">
        <div>
          <p class="eyebrow">
            Centro coordinador <span>/</span> Gestión de necesidades
          </p>

          <h1>Publicar lotes de ayuda</h1>

          <p class="intro">
            Seleccioná una emergencia y definí los recursos necesarios para
            organizar la convocatoria de ayuda.
          </p>
        </div>

				<button class="logout-button" @click="logout" aria-label="Cerrar sesión">
					Cerrar sesión
				</button>
      </header>

      <section class="content-card">
        <div class="section-heading">
          <div>
            <p class="section-eyebrow">01</p>
            <h2>Seleccionar emergencia</h2>
          </div>

          <span v-if="emergencies.length" class="count">
            {{ emergencies.length }} registrada{{ emergencies.length === 1 ? '' : 's' }}
          </span>
        </div>

        <div v-if="isLoadingEmergencies" class="status-message">
          Cargando emergencias...
        </div>

        <div v-else-if="emergencies.length === 0" class="empty-state">
          <strong>No hay emergencias registradas.</strong>
          <p>
            Primero debe registrarse una emergencia para poder generar sus
            lotes de necesidades.
          </p>
        </div>

        <div v-else class="field">
          <label for="emergency">Emergencia</label>

          <select
            id="emergency"
            v-model="selectedEmergencyId"
            @change="selectEmergency"
          >
            <option value="" disabled>
              Seleccioná una emergencia
            </option>

            <option
              v-for="emergency in emergencies"
              :key="emergency.id"
              :value="String(emergency.id)"
            >
              #{{ emergency.id }} · {{ emergency.zonaAfectada }} ·
              {{ emergency.nivelGravedad }}
            </option>
          </select>
        </div>
      </section>

      <section
        v-if="selectedEmergency"
        class="content-card"
      >
        <div class="emergency-summary">
          <div>
            <p class="section-eyebrow">Emergencia #{{ selectedEmergency.id }}</p>
            <h2>{{ selectedEmergency.zonaAfectada }}</h2>
          </div>

          <span
            class="state-badge"
            :class="stateClass(selectedEmergency.estado)"
          >
            {{ formatState(selectedEmergency.estado) }}
          </span>
        </div>

        <p class="emergency-description">
          {{ selectedEmergency.descripcion || 'Sin descripción registrada.' }}
        </p>

        <div class="emergency-data">
          <div>
            <span>Gravedad</span>
            <strong>{{ selectedEmergency.nivelGravedad }}</strong>
          </div>

          <div>
            <span>Estado</span>
            <strong>{{ formatState(selectedEmergency.estado) }}</strong>
          </div>

          <div>
            <span>Lotes</span>
            <strong>{{ lots.length }}</strong>
          </div>
        </div>
      </section>

      <section
        v-if="selectedEmergency"
        class="content-card"
      >
        <div class="section-heading">
          <div>
            <p class="section-eyebrow">02</p>
            <h2>Necesidades</h2>
          </div>
        </div>

        <div
          v-if="selectedEmergency.estado === 'REGISTRADA'"
          class="lot-form"
        >
          <div class="form-grid">
            <div class="field field-wide">
              <label for="lot-name">Nombre del recurso</label>
              <input
                id="lot-name"
                v-model="newLot.nombre"
                type="text"
                placeholder="Ej. Agua potable"
              />
            </div>

            <div class="field">
              <label for="lot-category">Categoría</label>
              <input
                id="lot-category"
                v-model="newLot.categoria"
                type="text"
                placeholder="Ej. Alimentos"
              />
            </div>

            <div class="field">
              <label for="lot-quantity">Cantidad requerida</label>
              <input
                id="lot-quantity"
                v-model.number="newLot.cantidadRequerida"
                type="number"
                min="1"
                placeholder="Ej. 500"
              />
            </div>

            <div class="field">
              <label for="lot-unit">Unidad de medida</label>
              <input
                id="lot-unit"
                v-model="newLot.unidadMedida"
                type="text"
                placeholder="Ej. Litros"
              />
            </div>
          </div>

          <button
            type="button"
            class="secondary-button"
            @click="addLot"
          >
            Agregar necesidad
          </button>
        </div>

        <div v-if="lots.length" class="lots-list">
          <div
            v-for="(lot, index) in lots"
            :key="lot.id || `new-${index}`"
            class="lot-item"
          >
            <div class="lot-number">
              {{ String(index + 1).padStart(2, '0') }}
            </div>

            <div class="lot-info">
              <strong>{{ lot.nombre }}</strong>

              <span>
                {{ lot.categoria }} ·
                <template v-if="selectedEmergency.estado === 'REGISTRADA'">
                  <input
                    v-model.number="lot.cantidadRequerida"
                    type="number"
                    :min="lot.cantidadCubierta || 1"
                    class="inline-qty-input"
                  />
                </template>
                <template v-else>
                  {{ lot.cantidadRequerida }}
                </template>
                {{ lot.unidadMedida }}
              </span>
            </div>

            <div v-if="lot.id" class="lot-covered">
              {{ lot.cantidadCubierta || 0 }} unidades ofrecidas
            </div>

            <div
              v-if="selectedEmergency.estado === 'REGISTRADA' && (!lot.cantidadCubierta || lot.cantidadCubierta === 0)"
              class="lot-actions"
            >
              <button
                type="button"
                class="remove-button"
                @click="removeLot(index)"
              >
                Quitar
              </button>
            </div>
          </div>
        </div>

        <div v-else class="empty-state compact">
          <strong>Todavía no hay necesidades cargadas.</strong>
          <p>
            Agregá al menos una necesidad para poder generar los lotes.
          </p>
        </div>

        <div
          v-if="selectedEmergency.estado === 'REGISTRADA'"
          class="action-row"
        >
          <button
            type="button"
            class="primary-button"
            :disabled="isSubmitting || lots.length === 0"
            @click="generateLots"
          >
            {{ isSubmitting ? 'Generando lotes...' : 'Generar lotes' }}
          </button>
        </div>
      </section>

      <section
        v-if="selectedEmergency && selectedEmergency.estado === 'CON_LOTES'"
        class="publish-card"
      >
        <div>
          <p class="section-eyebrow">03</p>
          <h2>Convocatoria</h2>

          <p>
            Los lotes ya fueron generados. Cuando estén listos para recibir
            ofertas de las organizaciones, podés publicar la convocatoria.
          </p>
        </div>

        <button
          type="button"
          class="primary-button"
          :disabled="isPublishing"
          @click="publishCall"
        >
          {{ isPublishing ? 'Publicando...' : 'Publicar convocatoria' }}
        </button>
      </section>

      <section
      v-if="selectedEmergency && requiereDecisionAlternativa"
      class="alternative-card"
      >
        <div class="section-heading">
          <div>
            <p class="section-eyebrow">03 · Camino Alternativo BPM</p>
            <h2>Cobertura incompleta tras cierre de convocatoria</h2>
          </div>
          <span class="state-badge state-convocatoria_abierta">
            Requiere decisión
          </span>
        </div>

        <p class="alternative-intro">
          La ventana temporal de ofertas finalizó sin cubrir el 100% de las necesidades definidas.
          Seleccioná el curso de acción para continuar la orquestación en Bonita BPM:
        </p>

        <div class="alternative-summary">
          <div
            v-for="lot in lots"
            :key="lot.id"
            class="alt-lot-row"
          >
            <span><strong>{{ lot.nombre }}</strong> ({{ lot.categoria }})</span>
            <span>
              Cubierto: <strong>{{ lot.cantidadCubierta || 0 }}</strong> / {{ lot.cantidadRequerida }} {{ lot.unidadMedida }}
            </span>
          </div>
        </div>

        <div class="decision-actions">
          <button
            type="button"
            class="decision-btn btn-reabrir"
            :disabled="isSendingDecision"
            @click="takeAlternativeDecision('reabrir')"
          >
            <strong>1. Reabrir convocatoria</strong>
            <span>Abre una nueva ventana temporal con los mismos lotes</span>
          </button>

          <button
            type="button"
            class="decision-btn btn-reformular"
            :disabled="isSendingDecision"
            @click="takeAlternativeDecision('reformular')"
          >
            <strong>2. Reformular lotes</strong>
            <span>Vuelve al paso 02 para redefinir necesidades y cantidades</span>
          </button>

          <button
            type="button"
            class="decision-btn btn-continuar"
            :disabled="isSendingDecision"
            @click="takeAlternativeDecision('continuar')"
          >
            <strong>3. Continuar cobertura parcial</strong>
            <span>Avanza a validación nacional y adjudicación con lo recibido</span>
          </button>
        </div>
      </section>

      <section
        v-if="selectedEmergency && (selectedEmergency.estado === 'ADJUDICADA' || selectedEmergency.estado === 'FINALIZADA')"
        class="content-card execution-card"
      >
        <div class="section-heading">
          <div>
            <p class="section-eyebrow">04 · Ejecución y Cierre</p>
            <h2>
              {{ selectedEmergency.estado === 'FINALIZADA'
                ? 'Resumen de ejecución finalizada'
                : 'Monitoreo de actividades adjudicadas' }}
            </h2>
          </div>

          <div class="execution-header-actions">
            <button
              v-if="selectedEmergency.estado === 'ADJUDICADA'"
              type="button"
              class="refresh-button"
              :disabled="isRefreshing"
              @click="refreshSelectedEmergency"
            >
              {{ isRefreshing ? 'Actualizando...' : 'Actualizar estado' }}
            </button>

            <span
              class="state-badge"
              :class="stateClass(selectedEmergency.estado)"
            >
              {{ formatState(selectedEmergency.estado) }}
            </span>
          </div>
        </div>

        <div v-if="ofertasAdjudicadas.length === 0" class="empty-state compact">
          <strong>No hay ofertas adjudicadas registradas en esta emergencia.</strong>
          <p>Podés cerrar operativamente la emergencia si ya no quedan acciones pendientes.</p>
        </div>

        <div v-else class="lots-list">
          <div
            v-for="item in ofertasAdjudicadas"
            :key="item.id"
            class="lot-item"
          >
            <div class="lot-info">
              <strong>{{ item.ongNombre }} — {{ item.recursoOfrecido }}</strong>
              <span>
                Lote: {{ item.loteNombre }} · Aporte: {{ item.cantidadOfrecida }} {{ item.unidadMedida }}
              </span>
            </div>

            <span
              class="state-badge"
              :class="item.estado === 'FINALIZADA' ? 'state-finalizada' : 'state-convocatoria_abierta'"
            >
              {{ item.estado === 'FINALIZADA' ? 'Finalizada' : (item.estado === 'EN_EJECUCION' ? 'En ejecución' : 'Adjudicada') }}
            </span>
          </div>
        </div>

        <!-- PASO A: Confirmar monitoreo en terreno (Bonita BPM) -->
        <div
          v-if="selectedEmergency.estado === 'ADJUDICADA' && (monitoreoPendiente || hayOfertasSinMonitorear)"
          class="monitoring-banner"
        >
          <div class="monitoring-banner-text">
            <strong>Paso pendiente en Bonita BPM: Monitoreo en terreno</strong>
            <p>
              Confirmá el monitoreo de ejecución en terreno para habilitar que las ONGs marquen sus actividades como finalizadas.
            </p>
          </div>

          <button
            type="button"
            class="primary-button"
            :disabled="isCompletingMonitoring"
            @click="confirmMonitoring"
          >
            {{ isCompletingMonitoring ? 'Confirmando...' : 'Confirmar monitoreo en terreno' }}
          </button>
        </div>

        <!-- PASO B: Monitoreo confirmado -> Esperando cierre de la ONG o cierre manual -->
        <div
          v-else-if="selectedEmergency.estado === 'ADJUDICADA'"
          class="closure-footer"
        >
          <p class="closure-hint">
            {{ hayOfertasPendientes
              ? 'Monitoreo confirmado. Esperando que las ONGs marquen sus actividades como finalizadas para cerrar la emergencia.'
              : 'Todas las actividades concluyeron. Ya podés registrar el cierre operativo de la emergencia.' }}
          </p>

          <button
            type="button"
            class="primary-button"
            :disabled="isClosingEmergency || hayOfertasPendientes"
            @click="closeEmergency"
          >
            {{ isClosingEmergency ? 'Cerrando emergencia...' : 'Cerrar emergencia' }}
          </button>
        </div>

        <!-- PASO C: Emergencia cerrada -->
        <div
          v-else-if="selectedEmergency.estado === 'FINALIZADA'"
          class="closed-banner"
        >
          <strong>Emergencia finalizada</strong>
          <p>
            Todas las actividades adjudicadas fueron completadas y los recursos comprometidos fueron liberados.
          </p>
        </div>
      </section>

      <div
        v-if="feedback.message"
        class="feedback"
        :class="`feedback-${feedback.type}`"
      >
        {{ feedback.message }}
      </div>
    </div>
  </main>
</template>

<script setup>
import { onMounted, reactive, ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { getEstadoCaminoAlternativo, enviarDecisionCoordinador, getEstadoMonitoreo, completarMonitoreo } from '@/api/emergenciaService.js'
import {
  generarLotes as generarLotesApi,
  getEmergencias,
  publicarConvocatoria,
  finalizarEmergencia,
} from '@/api/emergenciaService.js'


const router = useRouter()

const emergencies = ref([])
const selectedEmergencyId = ref('')
const selectedEmergency = ref(null)
const lots = ref([])
const requiereDecisionAlternativa = ref(false)
const isSendingDecision = ref(false)

const isLoadingEmergencies = ref(false)
const isSubmitting = ref(false)
const isPublishing = ref(false)

const isClosingEmergency = ref(false)
const monitoreoPendiente = ref(false)
const isCompletingMonitoring = ref(false)
const isRefreshing = ref(false)

const ofertasAdjudicadas = computed(() => {
  if (!selectedEmergency.value?.lotes) return []
  return selectedEmergency.value.lotes.flatMap((lote) =>
    (lote.ofertas || [])
      .filter((o) => ['ADJUDICADA', 'EN_EJECUCION', 'FINALIZADA'].includes(o.estado))
      .map((o) => ({
        ...o,
        loteNombre: lote.nombre,
        unidadMedida: lote.unidadMedida,
      }))
  )
})

const hayOfertasSinMonitorear = computed(() =>
  ofertasAdjudicadas.value.some((o) => o.estado === 'ADJUDICADA')
)

const hayOfertasPendientes = computed(() =>
  ofertasAdjudicadas.value.some((o) => o.estado !== 'FINALIZADA')
)

const feedback = ref({
  type: '',
  message: '',
})

const newLot = reactive({
  nombre: '',
  categoria: '',
  cantidadRequerida: null,
  unidadMedida: '',
})

// PROVISORIO: Esta función limpia todo dato que se tenga del usuario (auth_token, user_role)
function logout() {
	localStorage.clear()
	router.push("/")
}

async function loadEmergencies() {
  isLoadingEmergencies.value = true
  feedback.value = {
    type: '',
    message: '',
  }

  try {
    emergencies.value = await getEmergencias()
  } catch (error) {
    feedback.value = {
      type: 'error',
      message: error.message || 'No se pudieron cargar las emergencias.',
    }
  } finally {
    isLoadingEmergencies.value = false
  }
}

async function selectEmergency() {
  const emergency = emergencies.value.find(
    (item) => String(item.id) === selectedEmergencyId.value
  )

  selectedEmergency.value = emergency || null
  lots.value = emergency?.lotes ? [...emergency.lotes] : []
  requiereDecisionAlternativa.value = false
  resetNewLot()
  feedback.value = { type: '', message: '' }

  if (emergency && (emergency.estado === 'EVALUANDO' || emergency.estado === 'CONVOCATORIA_ABIERTA')) {
    try {
      const statusAlt = await getEstadoCaminoAlternativo(emergency.id)
      requiereDecisionAlternativa.value = Boolean(statusAlt.requiereDecisionAlternativa)
    } catch {
      requiereDecisionAlternativa.value = false
    }
  }

  monitoreoPendiente.value = false
  if (emergency && emergency.estado === 'ADJUDICADA') {
    try {
      const statusMon = await getEstadoMonitoreo(emergency.id)
      monitoreoPendiente.value = Boolean(statusMon.monitoreoPendiente)
    } catch {
      monitoreoPendiente.value = false
    }
  }

}

async function refreshSelectedEmergency() {
  if (!selectedEmergency.value) return
  const currentId = String(selectedEmergency.value.id)
  isRefreshing.value = true
  try {
    emergencies.value = await getEmergencias()
    selectedEmergencyId.value = currentId
    await selectEmergency()
  } catch (error) {
    feedback.value = {
      type: 'error',
      message: error.message || 'No se pudo actualizar el estado de la emergencia.',
    }
  } finally {
    isRefreshing.value = false
  }
}

async function confirmMonitoring() {
  if (!selectedEmergency.value) return

  isCompletingMonitoring.value = true
  feedback.value = { type: '', message: '' }

  try {
    const updatedEmergency = await completarMonitoreo(selectedEmergency.value.id)
    selectedEmergency.value = updatedEmergency
    lots.value = updatedEmergency.lotes ? [...updatedEmergency.lotes] : []
    monitoreoPendiente.value = false

    const idx = emergencies.value.findIndex((item) => item.id === updatedEmergency.id)
    if (idx !== -1) {
      emergencies.value[idx] = updatedEmergency
    }

    feedback.value = {
      type: 'success',
      message: 'Monitoreo en terreno confirmado en Bonita BPM. La ONG ya puede finalizar sus actividades.',
    }
  } catch (error) {
    feedback.value = {
      type: 'error',
      message: error.message || 'No se pudo confirmar el monitoreo en terreno.',
    }
  } finally {
    isCompletingMonitoring.value = false
  }
}

async function takeAlternativeDecision(decision) {
  if (!selectedEmergency.value) return

  isSendingDecision.value = true
  feedback.value = { type: '', message: '' }

  try {
    const updatedEmergency = await enviarDecisionCoordinador(
      selectedEmergency.value.id,
      decision
    )

    if (updatedEmergency) {
      selectedEmergency.value = updatedEmergency
      lots.value = updatedEmergency.lotes ? [...updatedEmergency.lotes] : []

      const idx = emergencies.value.findIndex((item) => item.id === updatedEmergency.id)
      if (idx !== -1) {
        emergencies.value[idx] = updatedEmergency
      }
    }

    requiereDecisionAlternativa.value = false

    selectedEmergency.value = updatedEmergency
    lots.value = updatedEmergency.lotes ? [...updatedEmergency.lotes] : []
    requiereDecisionAlternativa.value = false

    const idx = emergencies.value.findIndex((item) => item.id === updatedEmergency.id)
    if (idx !== -1) {
      emergencies.value[idx] = updatedEmergency
    }

    const mensajes = {
      reabrir: 'Convocatoria lista para reapertura. Confirmá la publicación para iniciar una nueva ventana de ofertas.',
      reformular: 'La emergencia volvió a etapa de planificación. Modificá o agregá lotes y volvé a generar la convocatoria.',
      continuar: 'Se aprobó continuar con cobertura parcial. El caso avanzó a validación en Sistema Nacional y adjudicación municipal.'
    }

    feedback.value = {
      type: 'success',
      message: mensajes[decision] || 'Decisión registrada correctamente.'
    }
  } catch (error) {
    feedback.value = {
      type: 'error',
      message: error.message || 'No se pudo registrar la decisión en Bonita BPM.'
    }
  } finally {
    isSendingDecision.value = false
  }
}

function addLot() {
  feedback.value = {
    type: '',
    message: '',
  }

  if (
    !newLot.nombre.trim() ||
    !newLot.categoria.trim() ||
    !newLot.cantidadRequerida ||
    newLot.cantidadRequerida < 1 ||
    !newLot.unidadMedida.trim()
  ) {
    feedback.value = {
      type: 'error',
      message: 'Completá todos los datos de la necesidad.',
    }

    return
  }

  lots.value.push({
    nombre: newLot.nombre.trim(),
    categoria: newLot.categoria.trim(),
    cantidadRequerida: newLot.cantidadRequerida,
    unidadMedida: newLot.unidadMedida.trim(),
  })

  resetNewLot()
}

function removeLot(index) {
  lots.value.splice(index, 1)
}

function resetNewLot() {
  newLot.nombre = ''
  newLot.categoria = ''
  newLot.cantidadRequerida = null
  newLot.unidadMedida = ''
}

async function generateLots() {
  if (!selectedEmergency.value || lots.value.length === 0) {
    return
  }

  isSubmitting.value = true
  feedback.value = {
    type: '',
    message: '',
  }

  try {
    const payload = lots.value.map((lot) => ({
      nombre: lot.nombre,
      categoria: lot.categoria,
      cantidadRequerida: lot.cantidadRequerida,
      unidadMedida: lot.unidadMedida,
    }))

    const createdLots = await generarLotesApi(
      selectedEmergency.value.id,
      payload
    )

    lots.value = createdLots

    selectedEmergency.value = {
      ...selectedEmergency.value,
      estado: 'CON_LOTES',
      lotes: createdLots,
    }

    const emergencyIndex = emergencies.value.findIndex(
      (item) => item.id === selectedEmergency.value.id
    )

    if (emergencyIndex !== -1) {
      emergencies.value[emergencyIndex] = {
        ...emergencies.value[emergencyIndex],
        estado: 'CON_LOTES',
        lotes: createdLots,
      }
    }

    feedback.value = {
      type: 'success',
      message: 'Los lotes fueron generados correctamente.',
    }
  } catch (error) {
    feedback.value = {
      type: 'error',
      message: error.message || 'No se pudieron generar los lotes.',
    }
  } finally {
    isSubmitting.value = false
  }
}

async function publishCall() {
  if (!selectedEmergency.value) {
    return
  }

  isPublishing.value = true
  feedback.value = {
    type: '',
    message: '',
  }

  try {
    const updatedEmergency = await publicarConvocatoria(
      selectedEmergency.value.id
    )

    selectedEmergency.value = updatedEmergency
    lots.value = updatedEmergency.lotes || []

    const emergencyIndex = emergencies.value.findIndex(
      (item) => item.id === updatedEmergency.id
    )

    if (emergencyIndex !== -1) {
      emergencies.value[emergencyIndex] = updatedEmergency
    }

    feedback.value = {
      type: 'success',
      message: 'La convocatoria fue publicada correctamente.',
    }
  } catch (error) {
    feedback.value = {
      type: 'error',
      message: error.message || 'No se pudo publicar la convocatoria.',
    }
  } finally {
    isPublishing.value = false
  }
}

async function closeEmergency() {
  if (!selectedEmergency.value) return

  isClosingEmergency.value = true
  feedback.value = { type: '', message: '' }

  try {
    const res = await finalizarEmergencia(selectedEmergency.value.id)

    selectedEmergency.value = {
      ...selectedEmergency.value,
      estado: res.estado || 'FINALIZADA',
    }

    const idx = emergencies.value.findIndex((item) => item.id === selectedEmergency.value.id)
    if (idx !== -1) {
      emergencies.value[idx] = {
        ...emergencies.value[idx],
        estado: res.estado || 'FINALIZADA',
      }
    }

    feedback.value = {
      type: 'success',
      message: res.mensaje || 'Emergencia marcada como FINALIZADA correctamente.',
    }
  } catch (error) {
    feedback.value = {
      type: 'error',
      message: error.message || 'No se pudo cerrar la emergencia.',
    }
  } finally {
    isClosingEmergency.value = false
  }
}

function formatState(state) {
  const states = {
    REGISTRADA: 'Registrada',
    CON_LOTES: 'Con lotes',
    CONVOCATORIA_ABIERTA: 'Convocatoria abierta',
    EVALUANDO: 'Evaluando',
    ADJUDICADA: 'Adjudicada',
    FINALIZADA: 'Finalizada',
  }

  return states[state] || state || 'Sin estado'
}

function stateClass(state) {
  return `state-${String(state || '').toLowerCase()}`
}

onMounted(loadEmergencies)
</script>

<style scoped>
.alternative-card {
  margin-bottom: 18px;
  padding: 30px;
  background: #fffefa;
  border-left: 4px solid #aa6252;
  box-shadow: 0 12px 36px #23352b12;
}

.alternative-intro {
  margin: 0 0 18px;
  color: #5c6b63;
  font-size: 13px;
  line-height: 1.6;
}

.alternative-summary {
  margin-bottom: 22px;
  padding: 14px 16px;
  background: #f4f6f3;
  border: 1px solid #e2e8e2;
  display: grid;
  gap: 8px;
}

.alt-lot-row {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #34443c;
}

.decision-actions {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.decision-btn {
  padding: 14px 16px;
  border: 1px solid #d4ddd5;
  border-radius: 3px;
  background: #fff;
  text-align: left;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 6px;
  transition: border-color 0.15s ease, background-color 0.15s ease;
}

.decision-btn strong {
  font-size: 12px;
  color: #173b32;
}

.decision-btn span {
  font-size: 11px;
  color: #6d7b73;
  line-height: 1.4;
}

.decision-btn:hover:not(:disabled) {
  border-color: #173b32;
  background: #f4f7f4;
}

.btn-continuar {
  background: #173b32;
  border-color: #173b32;
}

.btn-continuar strong {
  color: #fffefa;
}

.btn-continuar span {
  color: #c8d6cf;
}

.btn-continuar:hover:not(:disabled) {
  background: #245145;
}

.decision-btn:disabled {
  opacity: 0.5;
  cursor: wait;
}

@media (max-width: 720px) {
  .decision-actions {
    grid-template-columns: 1fr;
  }
}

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

.coordinator-view {
  min-height: 100vh;
  padding: 0 24px 72px;
  color: #1b2b26;
  background:
    radial-gradient(circle at 15% 10%, #ffffff 0, transparent 28%),
    radial-gradient(circle at 85% 80%, #e3e9e2 0, transparent 30%),
    #f0f2ee;
  font-family: "Aptos", "Segoe UI", sans-serif;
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

.page-shell {
  width: min(900px, 100%);
  margin: 0 auto;
  padding-top: 48px;
}

.page-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 32px;
  margin-bottom: 28px;
}

.eyebrow,
.section-eyebrow {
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
  font-size: 38px;
  font-weight: 400;
  line-height: 1.1;
}

.intro {
  max-width: 600px;
  margin: 0;
  color: #718078;
  font-size: 13px;
  line-height: 1.7;
}

.back-link {
  flex-shrink: 0;
  color: #52785f;
  font-size: 12px;
  text-decoration: none;
}

.content-card,
.publish-card {
  margin-bottom: 18px;
  padding: 30px;
  background: #fffefa;
  box-shadow: 0 12px 36px #23352b12;
}

.section-heading,
.emergency-summary {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 24px;
}

h2 {
  margin: 7px 0 0;
  font-family: Georgia, serif;
  font-size: 25px;
  font-weight: 400;
}

.count {
  color: #718078;
  font-size: 11px;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 8px;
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
  border: 1px solid #dce2dc;
  border-radius: 2px;
  padding: 12px 13px;
  color: #26372f;
  background: #fff;
  font: inherit;
  font-size: 13px;
  outline: none;
}

.field input:focus,
.field select:focus {
  border-color: #789783;
  box-shadow: 0 0 0 3px #52785f14;
}

.status-message {
  padding: 18px;
  color: #718078;
  background: #f4f6f3;
  font-size: 13px;
}

.empty-state {
  padding: 24px;
  background: #f4f6f3;
}

.empty-state.compact {
  margin-top: 18px;
}

.empty-state strong {
  display: block;
  margin-bottom: 5px;
  color: #34443c;
  font-size: 13px;
}

.empty-state p {
  margin: 0;
  color: #718078;
  font-size: 12px;
  line-height: 1.6;
}

.emergency-description {
  margin: 0 0 24px;
  color: #66756d;
  font-size: 13px;
  line-height: 1.7;
}

.state-badge {
  display: inline-flex;
  padding: 7px 10px;
  border-radius: 999px;
  color: #52785f;
  background: #edf4ee;
  font-size: 10px;
  font-weight: 750;
  letter-spacing: .04em;
  text-transform: uppercase;
}

.state-convocatoria_abierta {
  color: #8a6524;
  background: #fbf1dc;
}

.state-finalizada {
  color: #68736e;
  background: #edf0ee;
}

.emergency-data {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  border-top: 1px solid #e8ece8;
  padding-top: 20px;
}

.emergency-data div {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.emergency-data span {
  color: #8a958f;
  font-size: 10px;
  text-transform: uppercase;
  letter-spacing: .08em;
}

.emergency-data strong {
  color: #34443c;
  font-size: 13px;
}

.lot-form {
  padding: 22px;
  background: #f4f6f3;
}

.form-grid {
  display: grid;
  grid-template-columns: 1.5fr 1fr 1fr;
  gap: 16px;
}

.field-wide {
  grid-column: span 2;
}

.secondary-button,
.primary-button,
.remove-button {
  border: 0;
  font: inherit;
  cursor: pointer;
}

.secondary-button {
  margin-top: 18px;
  padding: 11px 17px;
  color: #355b43;
  background: #e3ece5;
  font-size: 11px;
  font-weight: 700;
}

.primary-button {
  padding: 13px 20px;
  color: #fffefa;
  background: #173b32;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: .03em;
}

.primary-button:hover:not(:disabled) {
  background: #245145;
}

.primary-button:disabled {
  cursor: not-allowed;
  opacity: .45;
}

.lots-list {
  margin-top: 22px;
  border-top: 1px solid #e4e9e4;
}

.lot-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 17px 0;
  border-bottom: 1px solid #e4e9e4;
}

.lot-number {
  width: 30px;
  color: #a1aaa4;
  font-family: Georgia, serif;
  font-size: 13px;
}

.lot-info {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 4px;
}

.lot-info strong {
  color: #34443c;
  font-size: 13px;
}

.lot-info span {
  color: #7b8780;
  font-size: 11px;
}

.remove-button {
  padding: 6px 9px;
  color: #98625c;
  background: transparent;
  font-size: 10px;
}

.lot-covered {
  color: #718078;
  font-size: 10px;
}

.action-row {
  display: flex;
  justify-content: flex-end;
  margin-top: 22px;
}

.publish-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 30px;
  border-left: 4px solid #dfa04a;
}

.publish-card p:not(.section-eyebrow) {
  max-width: 580px;
  margin: 10px 0 0;
  color: #718078;
  font-size: 12px;
  line-height: 1.7;
}

.feedback {
  margin-bottom: 18px;
  padding: 14px 16px;
  font-size: 12px;
  line-height: 1.5;
}

.feedback-success {
  color: #315b40;
  background: #e9f3eb;
}

.feedback-error {
  color: #8b514a;
  background: #f8e9e7;
}

@media (max-width: 720px) {
  .topbar {
    padding: 0 18px;
  }

  .coordinator-view {
    padding: 0 16px 50px;
  }

  .page-shell {
    padding-top: 28px;
  }

  .page-header {
    flex-direction: column;
  }

  .content-card,
  .publish-card {
    padding: 22px;
  }

  .form-grid {
    grid-template-columns: 1fr;
  }

  .field-wide {
    grid-column: auto;
  }

  .emergency-data {
    grid-template-columns: 1fr;
    gap: 16px;
  }

  .publish-card {
    align-items: flex-start;
    flex-direction: column;
  }

  .lot-item {
    align-items: flex-start;
  }
}

.inline-qty-input {
  width: 78px;
  margin: 0 4px;
  padding: 3px 6px;
  border: 1px solid #cdd6ce;
  border-radius: 2px;
  font: inherit;
  font-size: 11px;
  color: #1b2b26;
}

.execution-header-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.refresh-button {
  padding: 7px 12px;
  border: 1px solid #cdd6ce;
  border-radius: 3px;
  background: #fff;
  color: #173b32;
  font: inherit;
  font-size: 11px;
  font-weight: 650;
  cursor: pointer;
}

.refresh-button:hover:not(:disabled) {
  background: #f4f6f3;
}

.refresh-button:disabled {
  opacity: 0.55;
  cursor: wait;
}

.monitoring-banner {
  margin-top: 20px;
  padding: 18px 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  background: #fbf1dc;
  border-left: 4px solid #dfa04a;
}

.monitoring-banner-text strong {
  display: block;
  color: #7c5718;
  font-size: 12px;
}

.monitoring-banner-text p {
  margin: 5px 0 0;
  color: #7c5718;
  font-size: 11px;
  line-height: 1.5;
}

.monitoring-banner .primary-button {
  flex-shrink: 0;
}

.closure-footer {
  margin-top: 20px;
  padding-top: 18px;
  border-top: 1px solid #e4e9e4;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
}

.closure-hint {
  margin: 0;
  color: #718078;
  font-size: 12px;
  line-height: 1.5;
}

.closure-footer .primary-button {
  flex-shrink: 0;
}

.closed-banner {
  margin-top: 20px;
  padding: 16px 18px;
  background: #e9f3eb;
  border-left: 4px solid #52785f;
}

.closed-banner strong {
  display: block;
  color: #315b40;
  font-size: 12px;
}

.closed-banner p {
  margin: 4px 0 0;
  color: #3f6b4e;
  font-size: 11px;
  line-height: 1.5;
}

@media (max-width: 720px) {
  .monitoring-banner,
  .closure-footer {
    flex-direction: column;
    align-items: flex-start;
  }
}

</style>
