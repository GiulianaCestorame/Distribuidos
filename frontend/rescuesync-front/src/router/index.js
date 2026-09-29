import { createRouter, createWebHistory } from 'vue-router'
import Login from '../../views/Login.vue'
import AltaEmergenciaView from '../../views/municipalidad/AltaEmergenciaView.vue'
import PublicacionLotesView from '../../views/centro-coordinador/PublicacionLotesView.vue'
import PanelPrincipalONG from '../../views/ong/PanelPrincipalONG.vue'
import Notificaciones from '../../views/ong/Notificaciones.vue'
import GestionInventario from '../../views/ong/GestionInventario.vue'
import FormularioOferta from '../../views/ong/FormularioOferta.vue'
import EdicionOfertas from '../../views/ong/EdicionOfertas.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/', name: 'login', component: Login },
    {
      path: '/municipalidad/emergencias/nueva',
      name: 'alta-emergencia',
      component: AltaEmergenciaView,
    },
    {
      path: '/centro-coordinador/lotes',
      name: 'publicacion-lotes',
      component: PublicacionLotesView,
    },
    {
      path: '/ong',
      name: 'panel-ong',
      component: PanelPrincipalONG,
    },
    {
      path: '/ong/notificaciones',
      name: 'notificaciones-ong',
      component: Notificaciones,
    },
    {
      path: '/ong/inventario',
      name: 'inventario-ong',
      component: GestionInventario,
    },
    {
      path: '/ong/ofertas/nueva',
      name: 'nueva-oferta-ong',
      component: FormularioOferta,
    },
    {
      path: '/ong/ofertas',
      name: 'edicion-ofertas-ong',
      component: EdicionOfertas,
    },
  ],
})

export default router
