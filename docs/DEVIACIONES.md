# Desviaciones respecto a la especificacion y su motivo

1. **Politica "newest" en la vista unificada (PC).**
   La especificacion pide que, ante la misma ruta relativa en varias ramas, gane
   el fichero de mtime mas reciente. mergerfs no ofrece politica por mtime. Se
   usa `sincronizado` como primera rama con politicas `ff`/`epff`, de modo que en
   un conflicto gana la copia respaldada en la nube y los ficheros nuevos creados
   dentro de `unificado/` se materializan en `sincronizado/` (criterio de
   aceptacion). Justificacion: `promo`/`arch` mueven (no copian) ficheros, asi que
   un duplicado real no deberia existir; si apareciera, prima la rama con respaldo.

2. **`sube` usa copy + verificacion por fichero + borrado selectivo.**
   La especificacion permite `move` solo si garantiza conservar directorios. Como
   ese comportamiento no esta garantizado, se sube con `rclone copy` y se borra
   en local solo cada fichero cuya existencia remota queda confirmada
   (`rclone lsjson` por fichero). Nunca se borran directorios. El resultado es
   idempotente y re-ejecutable con la red cortada a mitad.

3. **Entrada de compartidos en Termux.**
   Android solo permite un destino "compartir con" en Termux, así que los dos
   comportamientos (promo y arch) son scripts separados en `~/.shortcuts`
   (`boton-promo.sh`, `boton-arch.sh`), como decide la especificacion. La recepcion
   de ficheros compartidos se resuelve con `recibir-compartido.sh`, que copia lo
   recibido a `local/_compartido/`.

4. **Timer de `sube` opcional y desactivado.**
   `instala.sh pc` instala `docu-life-sube.timer` pero no si habilita; se
   habilita a mano con `systemctl enable --now docu-life-sube.timer`. Ningun
   otro proceso residente existe.
