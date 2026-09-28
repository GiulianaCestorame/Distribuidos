<template>
	<main class="ong-view">
		<div class="ong-view-inner">
			<p class="eyebrow">Portal de organizaciones <span>/</span> Novedades</p>
			<h1>Notificaciones</h1>
			<p>Consultá las solicitudes y actualizaciones relacionadas con tus ofertas.</p>
			<RouterLink to="/ong" class="back-link">← Volver al panel principal</RouterLink>
		</div>
	</main>
</template>

<style scoped>
.ong-view { min-height: 100vh; padding: 48px 24px; color: #1b2b26; background: #f0f2ee; font-family: "Aptos", "Segoe UI", sans-serif; }
.ong-view-inner { width: min(760px, 100%); margin: 0 auto; padding: 40px; background: #fffefa; box-shadow: 0 12px 36px #23352b12; }
.eyebrow { color: #718078; font-size: 10px; font-weight: 750; letter-spacing: .12em; text-transform: uppercase; }.eyebrow span { margin: 0 5px; color: #b1bab3; }
h1 { margin: 12px 0 8px; font-family: Georgia, serif; font-size: 36px; font-weight: 400; }p { color: #718078; font-size: 13px; }.back-link { display: inline-block; margin-top: 22px; color: #52785f; font-size: 12px; text-decoration: none; }
</style>
