import { createRouter, createWebHistory } from 'vue-router'

import Login from '../../views/AppLogin.vue'
import PanelPrincipalMunicipio from '../../views/municipalidad/PanelPrincipalMunicipio.vue'
import AltaEmergenciaView from '../../views/municipalidad/AltaEmergenciaView.vue'
import AdjudicacionOfertasView from '../../views/municipalidad/AdjudicacionOfertasView.vue'
import PublicacionLotesView from '../../views/centro-coordinador/PublicacionLotesView.vue'
import PanelPrincipalONG from '../../views/ong/PanelPrincipalONG.vue'
import Notificaciones from '../../views/ong/Notificaciones.vue'
import GestionInventario from '../../views/ong/GestionInventario.vue'
import FormularioOferta from '../../views/ong/FormularioOferta.vue'
import EdicionOfertas from '../../views/ong/EdicionOfertas.vue'
import DashboardDirectivoView from '../../views/directivo/DashboardDirectivoView.vue'
import OfertasValidadasView from '../../views/municipalidad/OfertasValidadasView.vue'
import PanelPrincipalMunicipalidad from '../../views/municipalidad/PanelPrincipalMunicipalidad.vue'

const baseUrl = import.meta.env.BASE_URL

const routes = [
  { path: '/', name: 'login', component: Login },
  {
    path: '/municipalidad',
    name: 'panel-municipio',
    component: PanelPrincipalMunicipio,
    meta: { requiresAuth: true, rolesPermitidos: ['OPERADOR_MUNICIPAL'] }
  },
  {
    path: '/municipalidad/emergencias/nueva',
    name: 'alta-emergencia',
    component: AltaEmergenciaView,
    meta: { requiresAuth: true, rolesPermitidos: ['OPERADOR_MUNICIPAL'] }
  },
  {
    path: '/municipalidad/adjudicacion',
    name: 'adjudicacion-ofertas',
    component: AdjudicacionOfertasView,
    meta: { requiresAuth: true, rolesPermitidos: ['OPERADOR_MUNICIPAL'] }
  },
  {
    path: '/centro-coordinador/lotes',
    name: 'publicacion-lotes',
    component: PublicacionLotesView,
    meta: { requiresAuth: true, rolesPermitidos: ['CENTRO_COORDINADOR'] }
  },
  {
    path: '/ong',
    name: 'panel-ong',
    component: PanelPrincipalONG,
    meta: { requiresAuth: true, rolesPermitidos: ['REPRESENTANTE_ONG'] },
  },
  {
    path: '/ong/notificaciones',
    name: 'notificaciones-ong',
    component: Notificaciones,
    meta: { requiresAuth: true, rolesPermitidos: ['REPRESENTANTE_ONG'] },
  },
  {
    path: '/ong/inventario',
    name: 'inventario-ong',
    component: GestionInventario,
    meta: { requiresAuth: true, rolesPermitidos: ['REPRESENTANTE_ONG'] },
  },
  {
    path: '/ong/ofertas/nueva',
    name: 'nueva-oferta-ong',
    component: FormularioOferta,
    meta: { requiresAuth: true, rolesPermitidos: ['REPRESENTANTE_ONG'] },
  },
  {
    path: '/ong/ofertas',
    name: 'edicion-ofertas-ong',
    component: EdicionOfertas,
    meta: { requiresAuth: true, rolesPermitidos: ['REPRESENTANTE_ONG'] },
  },
  {
    path: '/directivo/dashboard',
    name: 'dashboard-directivo',
    component: DashboardDirectivoView,
    meta: { requiresAuth: true, rolesPermitidos: ['DIRECTIVO'] }
  },
  {
    path: '/municipalidad',
    name: 'panel-municipalidad',
    component: PanelPrincipalMunicipalidad,
    meta: { requiresAuth: true, rolesPermitidos: ['OPERADOR_MUNICIPAL'] }
  },
  {
    path: '/municipalidad/ofertas',
    name: 'ofertas-validadas-municipalidad',
    component: OfertasValidadasView,
    meta: { requiresAuth: true, rolesPermitidos: ['OPERADOR_MUNICIPAL'] }
  },
]

export const router = createRouter({
  history: createWebHistory(baseUrl),
  routes
})

export default router

// CONTROL DE LAS RUTAS

router.beforeEach((to, from, next) => {
  // PROVISORIO: Leer los datos Mock que se guardan al submittear el Login.
  const token = localStorage.getItem('auth_token') // Indica si el usuario está autenticado
  const userRole = localStorage.getItem('user_role')

  // CASO 1: Si la ruta requiere estar autenticado, y el usuario no lo está...
  if (to.meta.requiresAuth && (!token || token == '')) return next({ name: 'login' }) // Regresarlo a la view de Login.

  // CASO 2: Si el usuario está autenticado, y quiere ir al Login...
  if (to.name == 'login' && token) {
    if (userRole == 'REPRESENTANTE_ONG') { return next({ name: "panel-ong" }) }
    else if (userRole == 'CENTRO_COORDINADOR') { return next({ name: "publicacion-lotes" }) }
    else if (userRole == 'OPERADOR_MUNICIPAL') { return next({ name: 'panel-municipio' }) }
    else if (userRole === 'DIRECTIVO') { return next({ name: 'dashboard-directivo' }) }
  }

  // CASO 3: Si la ruta requiere de un rol en específico...
  if (to.meta.rolesPermitidos && !to.meta.rolesPermitidos.includes(userRole)) {
    if (userRole === 'REPRESENTANTE_ONG') return next({ name: 'panel-ong' }) // Redirigir al usuario con rol ONG a la página que puede ver.
    else if (userRole == 'CENTRO_COORDINADOR') { return next({ name: "publicacion-lotes" }) }
    else if (userRole == 'OPERADOR_MUNICIPAL') { return next({ name: 'panel-municipio' }) }
    else if (userRole === 'DIRECTIVO') { return next({ name: 'dashboard-directivo' }) }

    // Si no se reconoce el rol...
    localStorage.clear()
    return next({ name: 'login' })
  }



  // CASO DEFAULT: Si cumple con todas las reglas, entonces permitirle navegar sin problemas.
  next()
})
