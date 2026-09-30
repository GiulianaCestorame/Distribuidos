<template>
	<main class="ong-view">
		<header class="topbar">
			<RouterLink class="brand-lockup" to="/" aria-label="RescueSync, volver al acceso">
				<span class="brand-mark" aria-hidden="true">R</span>
				<span>RescueSync</span>
			</RouterLink>
		</header>

		<div class="ong-view-inner">
			<p class="eyebrow">Portal de organizaciones <span>/</span> Recursos</p>

			<h1>Gestionar inventario</h1>

			<p>
				Consultá los recursos disponibles y aquellos que se encuentran reservados por ofertas aceptadas.
			</p>

			<section class="inventory-section">
				<div class="section-header">
					<div>
						<p class="section-kicker">Estado de los recursos</p>
						<h2>Inventario de la organización</h2>
					</div>
					<span class="section-index">01</span>
				</div>

				<div class="inventory-table">
					<div class="table-row table-header">
						<span>Recurso</span>
						<span>Disponible</span>
						<span>Reservado</span>
						<span>Total</span>
					</div>

					<div class="table-row">
						<span class="resource-name">--</span>
						<span>--</span>
						<span>--</span>
						<span>--</span>
					</div>

					<div class="table-row">
						<span class="resource-name">--</span>
						<span>--</span>
						<span>--</span>
						<span>--</span>
					</div>

					<div class="table-row">
						<span class="resource-name">--</span>
						<span>--</span>
						<span>--</span>
						<span>--</span>
					</div>
				</div>

				<p class="pending-message">
					⚠️Está vacío porque no hay de donde conectar al back por ahora, no porque no ande⚠️
				</p>
			</section>

			<section class="inventory-section">
				<div class="section-header">
					<div>
						<p class="section-kicker">Actualización</p>
						<h2>Modificar cantidades</h2>
					</div>
					<span class="section-index">02</span>
				</div>

				<div class="form-grid">
					<label>
						Recurso
						<select disabled>
							<option>Seleccioná un recurso</option>
						</select>
					</label>

					<label>
						Nueva cantidad
						<input
							type="number"
							min="0"
							placeholder="Cantidad"
							disabled
						>
					</label>
				</div>

				<button
					type="button"
					class="primary-button"
					disabled
				>
					Actualizar inventario
				</button>

				<p class="pending-message">
					⚠️No anda por no haber conexión al back ⚠️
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

.inventory-section {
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
	color: #718078;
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

.inventory-table {
	margin-top: 18px;
	border: 1px solid #e4e9e3;
}

.table-row {
	display: grid;
	grid-template-columns: 2fr 1fr 1fr 1fr;
	padding: 14px 16px;
	border-bottom: 1px solid #e7ece7;
	color: #718078;
	font-size: 11px;
}

.table-row:last-child {
	border-bottom: 0;
}

.table-header {
	color: #66766d;
	background: #f5f7f4;
	font-size: 9px;
	font-weight: 750;
	letter-spacing: .08em;
	text-transform: uppercase;
}

.resource-name {
	color: #2d4439;
	font-weight: 650;
}

.pending-message {
	margin: 16px 0 0;
	color: #a66e2f !important;
	font-size: 10px !important;
	line-height: 1.5;
}

.form-grid {
	margin-top: 20px;
	display: grid;
	grid-template-columns: 1fr 1fr;
	gap: 14px;
}

.form-grid label {
	display: flex;
	flex-direction: column;
	gap: 6px;
	color: #718078;
	font-size: 10px;
	font-weight: 700;
}

.form-grid input,
.form-grid select {
	padding: 11px 12px;
	border: 1px solid #d8e0d9;
	background: #fffefa;
	color: #2d4439;
	font: inherit;
}

.primary-button {
	margin-top: 20px;
	padding: 11px 18px;
	border: 0;
	background: #537b62;
	color: white;
	font-family: "Aptos", "Segoe UI", sans-serif;
	font-size: 11px;
	font-weight: 700;
	cursor: not-allowed;
	opacity: .55;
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

	.ong-view-inner {
		padding: 28px;
	}

	.table-row {
		grid-template-columns: 1.5fr 1fr 1fr 1fr;
		padding: 12px 10px;
		font-size: 10px;
	}

	.form-grid {
		grid-template-columns: 1fr;
	}
}
</style>