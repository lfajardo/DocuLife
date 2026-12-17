# Recuperacion si bisync queda inconsistente

`sincro` usa `rclone bisync` entre `sincronizado/` y el remote
`nextcloud:DocuLife/sincronizado`. bisync guarda su estado en la cache local
de rclone; si se pierde o se corrompe, no fuerces nada a mano.

Procedimiento (la nube manda por defecto):

1. Revisa primero en seco que va a pasar:

   ```sh
   rclone bisync nextcloud:DocuLife/sincronizado "$DOCULIFE_BASE/sincronizado" \
     --resync --dry-run
   ```

2. Aplica el resync con la nube como fuente de verdad:

   ```sh
   sincro --resync
   ```

   En modo `--resync`, `sincro` ejecuta
   `rclone bisync <remoto> <local> --resync`, es decir, el remoto (Path1)
   queda authoritative y el arbol local se reconstruye desde la nube.

3. Si el problema persiste, borra la cache de bisync de esa maquina y
   repite el paso 2:

   ```sh
   rclone cache ... # no aplica; usa:
   rm -rf "$(rclone config cache dir)"   # solo la cache, nunca los datos
   sincro --resync
   ```

Nunca resuelvas una inconsistencia borrando a mano en la nube: el archivo
remoto (`archivado/`) es la memoria a largo plazo.
