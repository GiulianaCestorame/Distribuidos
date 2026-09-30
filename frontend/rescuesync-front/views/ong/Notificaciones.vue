<template>
	<main class="ong-view">
		<header class="topbar">
			<RouterLink class="brand-lockup" to="/" aria-label="RescueSync, volver al acceso">
				<span class="brand-mark" aria-hidden="true">R</span>
				<span>RescueSync</span>
			</RouterLink>
		</header>

		<div class="ong-view-inner">
			<p class="eyebrow">Portal de organizaciones <span>/</span> Novedades</p>

			<h1>Notificaciones</h1>

			<p>
				Consultá las convocatorias disponibles y las novedades sobre tus ofertas de ayuda.
			</p>

			<section class="notifications-section">
				<div class="section-header">
					<div>
						<p class="section-kicker">Actividad reciente</p>
						<h2>Novedades para tu organización</h2>
					</div>
					<span class="section-index">01</span>
				</div>

				<div class="notification-list">
					<div class="notification-item unread">
						<span class="notification-icon notification-icon-amber" aria-hidden="true">!</span>

						<div class="notification-content">
							<strong>Nueva convocatoria disponible</strong>
							<p>
								Se publicó una nueva emergencia con lotes de necesidades a los que tu organización puede ofertar.
							</p>
							<small>Nueva notificación</small>
						</div>

						<span class="notification-status">Nueva</span>
					</div>

					<div class="notification-item">
						<span class="notification-icon notification-icon-green" aria-hidden="true">✓</span>

						<div class="notification-content">
							<strong>Oferta seleccionada</strong>
							<p>
								Una de tus ofertas fue seleccionada por el municipio para cubrir una necesidad de la emergencia.
							</p>
							<small>Adjudicación</small>
						</div>

						<span class="notification-status">Informativa</span>
					</div>
				</div>

				<p class="pending-message">
					⚠️Notificaciones ficticias, serán reales próximamente ⚠️
				</p>
			</section>

			<RouterLink to="/ong" class="back-link">
				← Volver al panel principal
			</RouterLink>
		</div>
	</main>
</template>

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

.ong-view-inner > p {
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
	color: #718078 !important;
	font-size: 9px !important;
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

.notification-item.unread {
	padding-left: 10px;
	border-left: 3px solid #dfa04a;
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

.notification-icon-green {
	color: #4b8564;
	background: #e3efe6;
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
	margin: 4px 0 3px;
	color: #7b877f !important;
	font-size: 10px !important;
	line-height: 1.5;
}

.notification-content small {
	color: #a0aaa2;
	font-size: 9px;
}

.notification-status {
	padding: 5px 8px;
	color: #8a958d;
	background: #f1f3f0;
	font-size: 9px;
	font-weight: 700;
	white-space: nowrap;
}

.unread .notification-status {
	color: #a66e2f;
	background: #f7e8d0;
}

.pending-message {
	margin: 16px 0 0;
	color: #a66e2f !important;
	font-size: 10px !important;
	line-height: 1.5;
}

.back-link {
	display: inline-block;
	margin-top: 28px;
	color: #52785f;
	font-size: 12px;
	text-decoration: none;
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