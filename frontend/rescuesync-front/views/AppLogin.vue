<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { login } from '@/api/authService.js'

const router = useRouter()

const email = ref('')
const password = ref('')
const isLoading = ref(false)
const errorMessage = ref('')

const ROLES_VALIDOS = [
  'OPERADOR_MUNICIPAL',
  'CENTRO_COORDINADOR',
  'REPRESENTANTE_ONG',
  'DIRECTIVO',
]

function normalizarRol(rawRole) {
  const limpio = String(rawRole || '')
    .trim()
    .toUpperCase()
    .replace(/^ROLE_/, '')
    .replace(/\s+/g, '_')

  if (ROLES_VALIDOS.includes(limpio)) return limpio
  if (limpio.includes('ONG')) return 'REPRESENTANTE_ONG'
  if (limpio.includes('OPERADOR') || limpio.includes('MUNICIP')) return 'OPERADOR_MUNICIPAL'
  if (limpio.includes('COORDINADOR')) return 'CENTRO_COORDINADOR'
  if (limpio.includes('DIRECTIVO') || limpio.includes('ADMIN')) return 'DIRECTIVO'
  return ''
}

function obtenerRolDesdeRespuesta(data) {
  let roles = Array.isArray(data?.roles) ? data.roles : []

  if (roles.length === 0 && data?.token) {
    try {
      const payload = JSON.parse(atob(data.token.split('.')[1]))
      const claimRoles = payload.roles || payload.role || payload.authorities || []
      roles = Array.isArray(claimRoles) ? claimRoles : [claimRoles]
    } catch {
      roles = []
    }
  }

  for (const rol of roles) {
    const rolMapeado = normalizarRol(rol)
    if (rolMapeado) return rolMapeado
  }

  return ''
}

const handleLogin = async () => {
  isLoading.value = true
  errorMessage.value = ''

  try {
    const data = await login(email.value, password.value)
    const rolUsuario = obtenerRolDesdeRespuesta(data)

    if (!rolUsuario) {
      errorMessage.value = 'El usuario autenticado no tiene un rol válido asignado en Bonita BPM.'
      return
    }

    localStorage.setItem('auth_token', data.token)
    localStorage.setItem('user_role', rolUsuario)

    const rutasPorRol = {
      REPRESENTANTE_ONG: 'panel-ong',
      OPERADOR_MUNICIPAL: 'panel-municipalidad',
      CENTRO_COORDINADOR: 'publicacion-lotes',
      DIRECTIVO: 'dashboard-directivo',
    }

    await router.push({ name: rutasPorRol[rolUsuario] })
  } catch (error) {
    if (error.response?.status === 401 || error.response?.status === 403) {
      errorMessage.value = 'Usuario o contraseña inválidos.'
    } else {
      errorMessage.value = error.message
    }
  } finally {
    isLoading.value = false
  }
}
</script>

<template>
  <main class="login-shell">
    <section class="login-layout" aria-label="Acceso a RescueSync">
      <aside class="mission-panel">
        <div class="brand-lockup" aria-label="RescueSync">
          <span class="brand-mark" aria-hidden="true">R</span>
          <span class="brand-name">RescueSync</span>
        </div>

        <div class="mission-copy">
          <p class="eyebrow"><span class="live-dot"></span> Red de respuesta coordinada</p>
          <h1>Cuando cada minuto cuenta, actuamos en equipo.</h1>
          <p class="mission-description">
            Plataforma orientada a coordinar la respuesta ante desastres naturales a nivel regional.
          </p>
        </div>

        <div class="coordination-graphic" aria-hidden="true">
          <div class="map-grid"></div>
          <div class="map-route route-one"></div>
          <div class="map-route route-two"></div>
          <span class="map-node node-one"></span>
          <span class="map-node node-two"></span>
          <span class="map-node node-three"></span>
          <span class="map-label label-one">CENTRO COORDINADOR REGIONAL</span>
          <span class="map-label label-two">ZONA ACTIVA</span>
          <div class="response-stat">
            <span class="stat-value">24/7</span>
            <span class="stat-caption">coordinación de respuesta</span>
          </div>
        </div>

        <p class="panel-footer">Preparación, coordinación y ayuda en un mismo lugar.</p>
      </aside>

      <section class="form-panel" aria-labelledby="login-title">
        <div class="form-content">
          <p class="form-kicker">Portal de colaboradores</p>
          <h2 id="login-title">Inicia sesión</h2>
          <p class="form-intro">Accede para continuar con la coordinación de ayuda.</p>

          <form class="login-form" @submit.prevent="handleLogin">

            <div class="form-group">
              <label for="email">Correo electrónico</label>
              <input
                id="email"
                v-model="email"
                name="email"
                type="email"
                autocomplete="username"
                placeholder="nombre@organizacion.org"
                required
                :disabled="isLoading"
              >
            </div>

            <div class="form-group">
              <label for="password">Contraseña</label>
              <input
                id="password"
                v-model="password"
                name="password"
                type="password"
                autocomplete="current-password"
                placeholder="Introduce tu contraseña"
                required
                :disabled="isLoading"
              >
            </div>

            <p v-if="errorMessage" style="color: #8e3d32; font-size: 12px; margin: 0;">
              {{ errorMessage }}
            </p>

            <button class="login-button" type="submit" :disabled="isLoading">
              {{ isLoading ? 'Autenticando...' : 'Entrar al portal' }}
              <span v-if="!isLoading" aria-hidden="true">→</span>
            </button>
          </form>

          <div class="security-note">
            <span class="security-mark" aria-hidden="true">✓</span>
            <p>Acceso reservado para personal y organizaciones colaboradoras.</p>
          </div>
        </div>

        <footer class="form-footer">
          <span>RescueSync <span aria-hidden="true">·</span> Apoyo coordinado</span>
        </footer>
      </section>
    </section>
  </main>
</template>

<style scoped>
  .login-shell {
    --ink: #172522;
    --muted: #6e7b76;
    --forest: #173b32;
    --forest-deep: #102c26;
    --signal: #e5a34a;
    min-height: 100vh;
    padding: 32px;
    display: grid;
    place-items: center;
    color: var(--ink);
    background-color: #edf0eb;
    background-image: radial-gradient(#bbc5bd 0.65px, transparent 0.65px);
    background-size: 13px 13px;
    font-family: "Aptos", "Segoe UI", sans-serif;
  }

  .login-layout {
    width: min(1120px, 100%);
    min-height: 680px;
    display: grid;
    grid-template-columns: 1.04fr 0.96fr;
    overflow: hidden;
    background: #fffefa;
    box-shadow: 0 24px 70px #20342c20;
    animation: appear 550ms ease-out both;
  }

  .mission-panel {
    position: relative;
    isolation: isolate;
    overflow: hidden;
    min-height: 680px;
    padding: 38px 44px 30px;
    display: flex;
    flex-direction: column;
    color: #f6f3e9;
    background:
      radial-gradient(ellipse at 82% 68%, #41685a 0, transparent 48%),
      linear-gradient(145deg, var(--forest), var(--forest-deep));
  }

  .mission-panel::before,
  .mission-panel::after {
    position: absolute;
    z-index: -1;
    width: 440px;
    height: 440px;
    border: 1px solid #ffffff13;
    border-radius: 50%;
    content: "";
    pointer-events: none;
  }

  .mission-panel::before {
    right: -170px;
    bottom: -92px;
    box-shadow: 0 0 0 26px #ffffff08, 0 0 0 54px #ffffff06, 0 0 0 82px #ffffff04;
  }

  .mission-panel::after {
    top: 220px;
    left: -330px;
    width: 390px;
    height: 390px;
    box-shadow: 0 0 0 32px #ffffff08, 0 0 0 65px #ffffff05;
  }

  .brand-lockup {
    display: inline-flex;
    align-items: center;
    gap: 11px;
    width: fit-content;
  }

  .brand-mark {
    width: 36px;
    height: 36px;
    display: grid;
    place-items: center;
    border: 1px solid #e5a34a99;
    color: var(--signal);
    font-family: Georgia, serif;
    font-size: 23px;
    font-weight: 700;
  }

  .brand-name {
    font-size: 17px;
    font-weight: 700;
    letter-spacing: 0.035em;
  }

  .mission-copy {
    position: relative;
    z-index: 1;
    margin-top: 66px;
    max-width: 440px;
  }

  .eyebrow,
  .form-kicker {
    margin: 0;
    text-transform: uppercase;
    letter-spacing: 0.13em;
    font-size: 10px;
    font-weight: 700;
  }

  .eyebrow {
    display: flex;
    align-items: center;
    gap: 9px;
    color: #c4d2c8;
  }

  .live-dot {
    width: 7px;
    height: 7px;
    border-radius: 50%;
    background: var(--signal);
    box-shadow: 0 0 0 4px #e5a34a20;
  }

  .mission-copy h1 {
    max-width: 430px;
    margin: 21px 0 14px;
    font-family: Georgia, "Times New Roman", serif;
    font-size: clamp(35px, 4vw, 48px);
    font-weight: 400;
    line-height: 1.08;
  }

  .mission-description {
    max-width: 370px;
    margin: 0;
    color: #c1cec5;
    font-size: 14px;
    line-height: 1.7;
  }

  .coordination-graphic {
    position: relative;
    min-height: 178px;
    margin: auto -8px 17px;
    overflow: hidden;
    border: 1px solid #ffffff1c;
    background: #0d28225c;
  }

  .map-grid {
    position: absolute;
    inset: 0;
    opacity: 0.5;
    background-image:
      linear-gradient(#a7b9ab19 1px, transparent 1px),
      linear-gradient(90deg, #a7b9ab19 1px, transparent 1px);
    background-size: 27px 27px;
  }

  .map-route {
    position: absolute;
    height: 2px;
    transform-origin: left center;
    background: var(--signal);
    box-shadow: 0 0 9px #e5a34a80;
  }

  .route-one {
    top: 63%;
    left: 17%;
    width: 45%;
    transform: rotate(-23deg);
  }

  .route-two {
    top: 43%;
    left: 55%;
    width: 32%;
    transform: rotate(31deg);
    opacity: 0.65;
  }

  .map-node {
    position: absolute;
    width: 10px;
    height: 10px;
    border: 2px solid #f4c478;
    border-radius: 50%;
    background: var(--forest-deep);
    box-shadow: 0 0 0 5px #e5a34a22;
  }

  .node-one { top: 57%; left: 15%; }
  .node-two { top: 34%; left: 57%; }
  .node-three { top: 60%; right: 12%; }

  .map-label {
    position: absolute;
    color: #d3dfd5;
    font-size: 8px;
    font-weight: 700;
    letter-spacing: 0.11em;
  }

  .label-one { top: 25%; left: 10%; }
  .label-two { right: 8%; bottom: 19%; color: #f2c578; }

  .response-stat {
    position: absolute;
    right: 17px;
    bottom: 14px;
    display: flex;
    align-items: baseline;
    gap: 8px;
  }

  .stat-value {
    color: #f0bd69;
    font-family: Georgia, serif;
    font-size: 22px;
  }

  .stat-caption {
    color: #c4d2c8;
    font-size: 9px;
  }

  .panel-footer {
    margin: 0;
    color: #a9bbb0;
    font-size: 11px;
  }

  .form-panel {
    min-width: 0;
    padding: 48px clamp(32px, 6vw, 76px) 27px;
    display: flex;
    flex-direction: column;
    justify-content: center;
  }

  .form-content {
    width: 100%;
    max-width: 370px;
    margin: auto;
  }

  .form-kicker {
    color: #78837d;
  }

  .form-content h2 {
    margin: 13px 0 8px;
    color: var(--ink);
    font-family: Georgia, "Times New Roman", serif;
    font-size: 39px;
    font-weight: 400;
    line-height: 1.15;
  }

  .form-intro {
    margin: 0 0 34px;
    color: var(--muted);
    font-size: 13px;
    line-height: 1.6;
  }

  .login-form {
    display: grid;
    gap: 21px;
  }

  .form-group {
    display: grid;
    gap: 8px;
  }

  .form-group label {
    color: #34443d;
    font-size: 12px;
    font-weight: 650;
  }

  .form-group input {
    width: 100%;
    min-height: 49px;
    padding: 0 14px;
    border: 1px solid #d9dfd9;
    border-radius: 3px;
    outline: none;
    color: var(--ink);
    background: #fff;
    font: inherit;
    font-size: 13px;
    transition: border-color 160ms ease, box-shadow 160ms ease;
  }

  .form-group input::placeholder {
    color: #a0aaa3;
  }

  .form-group input:focus-visible {
    border-color: #477565;
    box-shadow: 0 0 0 3px #47756520;
  }

  .login-button {
    min-height: 50px;
    margin-top: 4px;
    padding: 0 17px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    border: 0;
    border-radius: 3px;
    color: #fffefa;
    background: var(--forest);
    font: inherit;
    font-size: 13px;
    font-weight: 700;
    cursor: pointer;
    transition: background-color 160ms ease, transform 160ms ease;
  }

  .login-button:hover {
    background: #245343;
  }

  .login-button:active {
    transform: translateY(1px);
  }

  .login-button:focus-visible {
    outline: 3px solid #e5a34a;
    outline-offset: 3px;
  }

  .login-button span {
    color: #f0bd69;
    font-size: 19px;
  }

  .security-note {
    margin-top: 29px;
    padding-top: 19px;
    display: flex;
    align-items: flex-start;
    gap: 10px;
    border-top: 1px solid #e8ebe6;
  }

  .security-mark {
    width: 18px;
    height: 18px;
    flex: 0 0 auto;
    display: grid;
    place-items: center;
    border-radius: 50%;
    color: #315d4b;
    background: #e6eee8;
    font-size: 11px;
    font-weight: 700;
  }

  .security-note p {
    margin: 1px 0 0;
    color: var(--muted);
    font-size: 11px;
    line-height: 1.55;
  }

  .form-footer {
    display: flex;
    flex-wrap: wrap;
    justify-content: space-between;
    gap: 7px 15px;
    color: #7c8780;
    font-size: 9px;
    line-height: 1.5;
  }

  .form-footer > span:first-child {
    color: #53635a;
    font-weight: 650;
  }

  .emergency-note {
    text-align: right;
  }

  @keyframes appear {
    from { opacity: 0; transform: translateY(10px); }
    to { opacity: 1; transform: translateY(0); }
  }

  @media (max-width: 760px) {
    .login-shell {
      min-height: 100svh;
      padding: 16px;
      place-items: start center;
    }

    .login-layout {
      grid-template-columns: 1fr;
      min-height: 0;
      max-width: 500px;
    }

    .mission-panel {
      min-height: 0;
      padding: 25px 25px 18px;
    }

    .mission-copy {
      margin-top: 37px;
    }

    .mission-copy h1 {
      max-width: 390px;
      margin-top: 15px;
      font-size: 36px;
    }

    .mission-description {
      font-size: 12px;
    }

    .coordination-graphic {
      min-height: 130px;
      margin-top: 25px;
    }

    .panel-footer {
      font-size: 10px;
    }

    .form-panel {
      padding: 35px 25px 20px;
    }

    .form-content h2 {
      font-size: 34px;
    }

    .form-intro {
      margin-bottom: 25px;
    }

    .form-footer {
      margin-top: 28px;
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