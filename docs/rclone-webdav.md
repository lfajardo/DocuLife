# Alta del remote WebDAV (Nextcloud) en rclone

La forma recomendada es el comando del kit, que toma el nombre del remote del
`doculife.conf` instalado (unico punto de configuracion):

```sh
configura-nube
# URL WebDAV: https://TU_HOST/remote.php/dav/files/TU_USUARIO/
# Usuario: TU_USUARIO
# Contrasena de aplicacion: (se crea en Nextcloud -> Ajustes -> Seguridad)
```

El comando ejecuta internamente algo equivalente a:

```sh
rclone config create "$DOCULIFE_REMOTE" webdav \
  url="https://TU_HOST/remote.php/dav/files/TU_USUARIO/" \
  vendor=nextcloud user="TU_USUARIO" pass="$(rclone obscure CONTRASENA)"
```

y verifica el acceso con `rclone lsd "$DOCULIFE_REMOTE:"`.

Si prefieres hacerlo a mano, el requisito es que el nombre del remote en
`rclone config` sea exactamente el `DOCULIFE_REMOTE` del `doculife.conf`
(por defecto `nextcloud`):

```sh
rclone config
# n -> nombre: el mismo que DOCULIFE_REMOTE
# tipo: webdav
# url: https://TU_HOST/remote.php/dav/files/TU_USUARIO/
# vendor: nextcloud
# user: TU_USUARIO
# pass: CONTRASENA_DE_APLICACION
```

Las rutas remotas por defecto son `DocuLife/sincronizado` y
`DocuLife/archivado` bajo esa raiz WebDAV; cambialas solo en el `doculife.conf`
del repositorio y reinstala.

Primera sincronizacion en una maquina nueva:

```sh
sincro --resync
```
