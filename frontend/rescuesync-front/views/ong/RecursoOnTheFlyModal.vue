<template>
  <div v-if="visible" class="modal-backdrop">
    <div class="modal-card">
      <h3>Cargar Nuevo Recurso en Mi Inventario</h3>
      <p class="subtitle">El recurso se registrará en el Inventario Nacional asociado a tu ONG.</p>

      <form @submit.prevent="guardarRecurso">
        <div class="form-group">
          <label>Tipo de Recurso *</label>
          <input
            v-model="form.tipoRecurso"
            type="text"
            placeholder="Ej: Generador Eléctrico 5kVA, Kit Potabilizador..."
            required
          />
        </div>

        <div class="form-group">
          <label>Cantidad Total Disponible *</label>
          <input v-model.number="form.cantidadTotal" type="number" min="1" required />
        </div>

        <div class="form-group checkbox-row">
          <input id="chk-consumible" v-model="form.esConsumible" type="checkbox" />
          <label for="chk-consumible">Es consumible (se descuenta definitivamente al finalizar)</label>
        </div>

        <p v-if="error" class="error-text">{{ error }}</p>

        <div class="actions">
          <button type="button" class="btn-secondary" @click="$emit('close')" :disabled="saving">
            Cancelar
          </button>
          <button type="submit" class="btn-primary" :disabled="saving">
            {{ saving ? 'Guardando...' : 'Guardar y Seleccionar' }}
          </button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue';
import { inventarioService } from '../../api/inventarioService';

defineProps({ visible: Boolean });
const emit = defineEmits(['close', 'created']);

const saving = ref(false);
const error = ref('');
const form = reactive({
  tipoRecurso: '',
  cantidadTotal: 1,
  esConsumible: false
});

const guardarRecurso = async () => {
  error.value = '';
  saving.value = true;
  try {
    const nuevoRecurso = await inventarioService.crearRecursoPropio(form);
    emit('created', { ...nuevoRecurso, esConsumible: form.esConsumible });
    form.tipoRecurso = '';
    form.cantidadTotal = 1;
    form.esConsumible = false;
    emit('close');
  } catch (err) {
    error.value = err.response?.data?.error || 'No se pudo registrar el recurso.';
  } finally {
    saving.value = false;
  }
};
</script>