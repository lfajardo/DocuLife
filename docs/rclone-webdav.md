# Alta del remote WebDAV (Nextcloud) en rclone

1. Crea una contrasena de aplicacion en Nextcloud:
   Settings (personal) -> Security -> Devices & sessions -> New app password.
2. Configura el remote (en cada maquina):

   ```sh
   rclone config
   # n -> nombre: nextcloud
   # tipo: webdav
   # url: https://TU_HOST/remote.php/dav/files/TU_USUARIO/
   # vendor: nextcloud
   # user: TU_USUARIO
   # pass: CONTRASENA_DE_APLICACION (oculta)
   ```

   El nombre del remote debe coincidir con `DOCULIFE_REMOTE` en
   `doculife.conf` (por defecto `nextcloud`). Las rutas remotas por defecto
   son `DocuLife/sincronizado` y `DocuLife/archivado` bajo esa raiz WebDAV;
   cambialas en `doculife.conf` si hace falta.
3. Comprueba la conexion:

   ```sh
   rclone lsd nextcloud:
   ```
4. Primera sincronizacion en una maquina nueva:

   ```sh
   sincro --resync
   ```
