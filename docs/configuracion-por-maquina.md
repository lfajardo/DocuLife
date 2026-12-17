# Configuracion por maquina (PC / Debian Live / Android-Termux)

Hay UN UNICO fichero de configuracion: `doculife.conf` en la raiz del
repositorio. Configúralo una vez con `./configura.sh` (interactivo) o editándolo
a mano; `instala.sh` lo copia a cada maquina y todos los comandos lo leen desde
ahí. No hay variables sueltas en ningun script.

El fichero es **portátil y no contiene secrets**: se puede copiar tal cual
entre PC, Debian Live y Termux. Los secrets (contraseña de aplicación) viven
solo en el `rclone.conf` de cada máquina (ver `configura-nube`), así que cada
máquina puede tener su propia contraseña de app.

## 1. `doculife.conf` del repositorio (configúralo antes de instalar)

```sh
DOCULIFE_BASE_PC="/datos"              # raiz en PC y Debian Live
DOCULIFE_BASE_MOVIL="$HOME/datos"    # raiz en Termux
DOCULIFE_REMOTE="nextcloud"          # nombre del remote rclone (WebDAV)
DOCULIFE_REMOTE_SYNC="DocuLife/sincronizado"   # ruta remota de sincronizado/
DOCULIFE_REMOTE_ARCHIVO="DocuLife/archivado"  # ruta remota de archivado/
```

Si tu Nextcloud cuelga las carpetas en otra ruta, cambia `DOCULIFE_REMOTE_SYNC`
y `DOCULIFE_REMOTE_ARCHIVO` aqui.

## 2. `doculife.conf` instalado en cada maquina (copia automatica)

- PC / Debian Live: `/etc/doculife.conf`
- Termux: `~/.config/doculife/doculife.conf`

El instalador lo genera a partir del `doculife.conf` del repo eligiendo el
`DOCULIFE_BASE` segun la máquina (PC o móvil). Como el fichero del repo es
portátil, basta copiarlo de una máquina a otra y re-ejecutar `instala.sh`.
No lo edites a mano salvo que sepas lo que haces; si cambias el del repo,
vuelve a ejecutar `instala.sh`. Se puede apuntar a otro fichero con la
variable de entorno `DOCULIFE_CONF`.

**Secrets por máquina**: `doculife.conf` no guarda ninguna contraseña. Cada
máquina crea su remote con `configura-nube` y su propia contraseña de
aplicación, que queda cifrada solo en `~/.config/rclone/rclone.conf` de esa
máquina.

## 3. Alta del remote WebDAV (una vez por maquina, nombre garantizado)

En vez de `rclone config` manual, usa:

```sh
configura-nube
```

El comando lee `DOCULIFE_REMOTE` del `doculife.conf` instalado y crea/actualiza
ese remote en rclone (pide solo URL WebDAV, usuario y contrasena de aplicacion,
que se guarda cifrada con `rclone obscure`). Como el nombre sale del mismo
fichero que usan todos los comandos, no puede haber discrepancias. La contrasena
de aplicacion se crea en Nextcloud -> Ajustes -> Seguridad -> Nueva contrasena
de app, una vez, y se reutiliza en todas las maquinas.

Comprueba con `rclone lsd nextcloud:` (sustituye por tu `DOCULIFE_REMOTE`).

## 4. PC de escritorio (Debian)

```sh
# antes: edita doculife.conf en la raiz del repo (una sola vez para todas)
sudo apt install rclone mergerfs        # y 'user_allow_other' en /etc/fuse.conf
sudo ./instala.sh pc
configura-nube                          # crea el remote con el nombre de doculife.conf
sincro --resync                          # primera vez en esta maquina
```

El instalador crea `/datos/{local,sincronizado,archivado}`, escribe
`/etc/doculife.conf`, instala los comandos en `/usr/local/bin` y habilita
las unidades systemd `docu-life-unificado.mount` y `docu-life-todo.mount`
(se montan solos tras reiniciar en `/datos/unificado` y `/datos/todo`).

## 5. Debian Live (pendrive 25 GB)

Igual que el PC, con dos salvedades:

- Si la persistencia no guarda `~/.config/rclone/rclone.conf`, recrea el
  remote al arrancar o guarda el fichero en `/datos` y exporta
  `RCLONE_CONFIG=/datos/rclone.conf` en `~/.bashrc`.
- `/datos` vive en el propio pendrive, asi que `arch` + `sube` son la forma
  de liberar espacio con seguridad: `sube` solo borra ficheros confirmados
  en la nube.

## 6. Android (Termux, sin root)

```sh
pkg install rclone
termux-setup-storage                     # si vas a compartir desde otras apps
./instala.sh movil
configura-nube                           # mismo remote WebDAV que en el PC
sincro --resync                          # primera vez
```

- Los comandos quedan en `~/bin` (el instalador anade el PATH a `~/.bashrc`).
- Configura el destino "Compartir con" de Android hacia el script
  `~/.shortcuts/recibir-compartido.sh`: los ficheros compartidos caen en
  `~/datos/local/_compartido/`.
- Crea dos widgets con Termux:Widget apuntando a `~/.shortcuts/boton-promo.sh`
  y `~/.shortcuts/boton-arch.sh`.
- `sube` y `sincro` se ejecutan a mano desde la terminal con red adecuada.
- No hay vista fusionada en el movil (sin root no hay FUSE); se trabaja sobre
  las ramas reales con los mismos comandos.

## 7. Personalizacion avanzada

- Toda la personalizacion vive en el `doculife.conf` del repositorio
  (recuerda regenerarlo con `./configura.sh` o editarlo a mano): cambias
  `DOCULIFE_BASE_PC` / `DOCULIFE_BASE_MOVIL`, `DOCULIFE_REMOTE`,
  `DOCULIFE_REMOTE_SYNC` o `DOCULIFE_REMOTE_ARCHIVO` alli, copias el fichero
  a cada maquina, vuelves a ejecutar `instala.sh` y relanzas `configura-nube`
  si cambio el remote (cada maquina con su propia contraseña de app).
- Timer automatico de `sube` (solo PC, desactivado por defecto):
  `sudo systemctl enable --now docu-life-sube.timer`.
