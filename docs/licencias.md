# Politica de licencias y dependencias

Requisito del proyecto: **toda dependencia debe ser software libre** (permite
reutilizar, estudiar, modificar y redistribuir la propia librería) y **no debe
depender de ni llamar a servicios de terceros**, especialmente los de empresas
de vigilancia (Google Play Services, Firebase, Analytics, SDKs de Meta, etc.).

## Licencias aceptadas

Cualquier licencia aprobada por FSF y OSI: MIT, BSD, Apache-2.0, ISC, GPL-2.0+,
LGPL, MPL-2.0, AGPL-3.0+. Se rechazan las licencias privativas y los SDKs que
telefonan a casa aunque tengan licencia libre.

## Auditoria de dependencias actuales (kit PC/Termux)

| Componente | Licencia | Llamadas a terceros | Estado |
|---|---|---|---|
| rclone | MIT | Ninguna (solo habla con tu Nextcloud por WebDAV) | OK |
| mergerfs | ISC | Ninguna | OK |
| Termux (app) | GPLv3 | Ninguna (repositorios propios F-Droid/Termux) | OK |
| Debian / systemd / coreutils | GPL/LGPL/MIT varios | Ninguna | OK |
| Android SDK (AOSP) | Apache-2.0 | Ninguna por si mismo | OK |

Notas:
- rclone solo se comunica con el servidor que configures en `configura-nube`.
- No se usa Google Play Services, Firebase, ML Kit, Analytics ni ningun SDK
  de empresa de vigilancia.

## Si se desarrolla la app Android nativa

Reglas para mantener el requisito:

- Usar solo el **Android SDK de AOSP** (Apache-2.0) y Kotlin stdlib
  (Apache-2.0). Evitar AndroidX de Google si se puede; si se usa, solo
  componentes Apache-2.0 que no hagan llamadas de red (p. ej. AppCompat), nunca
  Play Services.
- Autenticacion: **Login Flow v2 de tu propio Nextcloud** (WebView + poll a tu
  servidor). Nada de OAuth de Google ni login social de terceros.
- Secretos: cifrado con el **Android Keystore** (API de AOSP, javax.crypto),
  sin librerías externas de seguridad.
- Cliente WebDAV: librería libre tipo Apache-2.0 (p. ej. okhttp + cliente
  WebDAV JVM con licencia Apache) que solo hable con tu servidor.
- Sin WorkManager de AndroidX si se puede evitar: las operaciones son bajo
  demanda del usuario (la spec prohibe procesos residentes).
- Sin analytics, sin telemetria, sin crash reporting de terceros.

Cualquier dependencia nueva debe añadirse a la tabla de auditoria con su licencia
y una justificación de por que no llama a servicios externos.
