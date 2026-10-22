# Distribuidos

## Cuentas de demostración (backend)

El backend crea estas cuentas de ejemplo al iniciar con el perfil `dev`. La
creación es idempotente: no reemplaza ni cambia usuarios que ya existan.

| Email | Rol |
| --- | --- |
| `municipal@mun.com` | `OPERADOR_MUNICIPAL` |
| `coordinador@coo.com` | `CENTRO_COORDINADOR` |
| `ong@ong.com` | `REPRESENTANTE_ONG` |
| `directivo@admin.com` | `DIRECTIVO` |

La contraseña de demostración para las cuatro cuentas es `Demo2026!`. Se puede
sobrescribir definiendo la variable de entorno `DEMO_USERS_PASSWORD` antes de
iniciar el backend. Usá estas cuentas únicamente en desarrollo.

Desde PowerShell, en la carpeta `backend`, iniciá la aplicación así:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

El dominio del email selecciona además la cuenta técnica correspondiente de
Bonita.