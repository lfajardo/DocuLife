# Configuracion por maquina (PC / Debian Live / Android-Termux)

Hay dos niveles de personalizacion:

1. **Antes de instalar**: variables al inicio de `instala.sh`.
2. **Despues de instalar**: el fichero `doculife.conf` que define cada maquina.

## 1. Variables de `instala.sh` (antes de ejecutar)

```sh
BASE_PC="/datos"                 # raiz en PC y Debian Live
BASE_MOVIL="$HOME/datos"        # raiz en Termux
REMOTE="nextcloud"              # nombre del remote rclone (WebDAV)
REMOTE_SYNC="DocuLife/sincronizado"   # ruta remota de sincronizado/
REMOTE_ARCHIVO="DocuLife/archivado"  # ruta remota de archivado/
```

Si tu Nextcloud cuelga las carpetas en otra ruta, cambia `REMOTE_SYNC` y
`REMOTE_ARCHIVO` aqui (o luego en `doculife.conf`).

## 2. `doculife.conf` (despues de instalar)

- PC / Debian Live: `/etc/doculife.conf`
- Termux: `~/.config/doculife/doculife.conf`

Contenido (ejemplo):

```sh
DOCULIFE_BASE="/datos"
DOCULIFE_REMOTE="nextcloud"
DOCULIFE_REMOTE_SYNC="DocuLife/sincronizado"
DOCULIFE_REMOTE_ARCHIVO="DocuLife/archivado"
```

`DOCULIFE_REMOTE` debe coincidir con el nombre que le diste al remote en
`rclone config`. Se puede saltar el fichero con la variable de entorno
`DOCULIFE_CONF` apuntando a otro path.

## 3. Alta del remote WebDAV (igual en las tres maquinas)

```sh
rclone config
# n -> nombre: nextcloud
# tipo: webdav
# url: https://TU_HOST/remote.php/dav/files/TU_USUARIO/
# vendor: nextcloud
# user: TU_USUARIO
# pass: CONTRASENA_DE_APLICACION   (Nextcloud -> Ajustes -> Seguridad -> Nueva contrasena de app)
```

Comprueba con `rclone lsd nextcloud:`. La contrasena de aplicacion se crea una
vez en Nextcloud y se reutiliza en todas las maquinas.

## 4. PC de escritorio (Debian)

```sh
sudo apt install rclone mergerfs        # y 'user_allow_other' en /etc/fuse.conf
sudo ./instala.sh pc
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
rclone config                           # mismo remote WebDAV que en el PC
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

- Otra raiz por maquina: edita `DOCULIFE_BASE` en `doculife.conf`.
- Otro nombre de remote: edita `DOCULIFE_REMOTE` (y el nombre en `rclone config`).
- Timer automatico de `sube` (solo PC, desactivado por defecto):
  `sudo systemctl enable --now docu-life-sube.timer`.
