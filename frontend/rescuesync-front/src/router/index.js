import { createRouter, createWebHistory } from 'vue-router'

import Login from '../../views/AppLogin.vue'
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
    path: '/centro-coordinador/lotes',
    name: 'publicacion-lotes',
    component: PublicacionLotesView,
    meta: { requiresAuth: true, isHome: true, rolesPermitidos: ['CENTRO_COORDINADOR'] }
  },
  {
    path: '/ong',
    name: 'panel-ong',
    component: PanelPrincipalONG,
    meta: { requiresAuth: true, isHome: true, rolesPermitidos: ['REPRESENTANTE_ONG'] },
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
    meta: { requiresAuth: true, isHome: true, rolesPermitidos: ['DIRECTIVO'] }
  },
  {
    path: '/municipalidad',
    name: 'panel-municipalidad',
    component: PanelPrincipalMunicipalidad,
    meta: { requiresAuth: true, isHome: true, rolesPermitidos: ['OPERADOR_MUNICIPAL'] }
  },
  {
    path: '/municipalidad/ofertas',
    name: 'ofertas-validadas-municipalidad',
    component: OfertasValidadasView,
    meta: { requiresAuth: true, rolesPermitidos: ['OPERADOR_MUNICIPAL'] }
  },
  {
    path: '/municipalidad/adjudicacion',
    name: 'adjudicacion-ofertas-municipalidad',
    component: AdjudicacionOfertasView,
    meta: { requiresAuth: true, rolesPermitidos: ['OPERADOR_MUNICIPAL'] }
  },
  {
    path: '/municipalidad/emergencias/nueva',
    name: 'alta-emergencia',
    component: AltaEmergenciaView,
    meta: { requiresAuth: true, rolesPermitidos: ['OPERADOR_MUNICIPAL'] }
  },
]

export const router = createRouter({
  history: createWebHistory(baseUrl),
  routes
})

function obtenerRutaInicio(rol) {
  if (!rol) return null
  const ruta = routes.find((r) => r.meta?.isHome && r.meta?.rolesPermitidos?.includes(rol))
    || routes.find((r) => r.meta?.rolesPermitidos?.includes(rol))
  return ruta?.name || null
}

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('auth_token')
  const userRole = localStorage.getItem('user_role')
  const rutaInicio = obtenerRutaInicio(userRole)

  if (to.meta.requiresAuth && !token) {
    return next({ name: 'login' })
  }

  if (to.name === 'login' && token) {
    if (rutaInicio) return next({ name: rutaInicio })
    localStorage.clear()
    return next()
  }

  if (to.meta.rolesPermitidos && !to.meta.rolesPermitidos.includes(userRole)) {
    if (rutaInicio) return next({ name: rutaInicio })
    localStorage.clear()
    return next({ name: 'login' })
  }

  next()
})

export default router