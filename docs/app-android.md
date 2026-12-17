# App Android nativa (alternativa a Termux en el movil)

App nativa en Kotlin dentro de `android/`. No requiere Termux ni root. Cumple la
política de licencias (`docs/licencias.md`): solo Android SDK (AOSP,
Apache-2.0) + Kotlin stdlib; sin AndroidX, sin Play Services, sin Firebase, sin
analytics. Toda la red es contra TU Nextcloud.

## Primer uso (autenticación)

1. Abrir la app → "Configurar servidor y carpeta" → URL de tu Nextcloud.
2. Se abre el **Login Flow v2** de Nextcloud en un WebView; inicias sesión en el
   navegador y la app recibe una **contraseña de aplicación única para este
   dispositivo** (poll a `/login/v2/poll`). Se guarda cifrada con el Android
   Keystore (AES-GCM). Cada dispositivo tiene su propio secret, revocable desde
   Nextcloud. Nunca se guarda en `doculife.conf`.
3. Elegir la **carpeta raíz** con el selector de Android (SAF, permiso
   persistente). La app crea ahí `local/`, `sincronizado/`, `archivado/`.

## Coexistencia con Termux

Si en el mismo móvil también está Termux con el kit instalado, **ambos deben
apuntar a la misma carpeta raíz visible por SAF** (p. ej. una carpeta en el
almacenamiento compartido): la app la elige con el selector de documentos y
Termux la define con `DOCULIFE_BASE_MOVIL` en `doculife.conf` apuntando a la
misma carpeta. Ambas usan el mismo `doculife.conf` (la app lo lee de la raíz si
está presente) y las mismas rutas remotas, así que no hay duplicados ni
conflictos de estado.

## Uso

- **Compartir con → DocuLife**: los ficheros caen en `local/_compartido/` y la
  app pregunta: ¿Sincronizar (promo) o Archivar (arch)? Un solo toque.
- Botones en la app: promo (-nube), arch (-arch), sube, sincro, resync desde la
  nube, lista-archivo (búsqueda bajo demanda en el archivo remoto).
- Semántica idéntica a los comandos shell: mismas ramas, mismos sufijos,
  `sube` borra solo ficheros confirmados en la nube, `sincro` es bidireccional
  con política "el más reciente gana" y `--resync` con la nube como autoridad.
- Nada de procesos residentes: todo se dispara desde la UI.

## Compilar e instalar

Necesitas Android SDK y Gradle (solo en tiempo de build; en runtime la app no
usa nada de Google):

```sh
cd android
gradle assembleRelease
# firmar el APK (apksigner) e instalar con adb, o distribuir por F-Droid
```

El paquete mínimo es Android 8.0 (API 26). Sin dependencias externas: el cliente
WebDAV está implementado con `HttpURLConnection` (PROPFIND/PUT/DELETE/MOVE/MKCOL)
y el login con WebView + `org.json`, todo de AOSP.

## Estado

Código fuente completo; no compilado ni probado todavía (no hay SDK de Android
en el entorno de desarrollo). Las operaciones equivalentes a los comandos
shell están en `DocuLife.kt` y el cliente WebDAV en `WebDavClient.kt`.
