#!/bin/sh
set -eu

SRC_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
CONF="$SRC_DIR/doculife.conf"

if [ -f "$CONF" ]; then
  printf 'Ya existe %s. ¿Sobrescribirlo? [s/N]: ' "$CONF"
  read -r resp
  case "$resp" in
    s|S|y|Y) ;;
    *) echo "configura: cancelado, no se ha cambiado nada"; exit 0 ;;
  esac
fi

pregunta() {
  printf '%s [%s]: ' "$1" "$2" >&2
  read -r valor
  if [ -n "$valor" ]; then printf '%s' "$valor"; else printf '%s' "$2"; fi
}

base_pc=$(pregunta 'Raiz en PC y Debian Live (DOCULIFE_BASE_PC)' '/datos')
base_movil=$(pregunta 'Raiz en movil/Termux (DOCULIFE_BASE_MOVIL)' "$HOME/datos")
remoto=$(pregunta 'Nombre del remote rclone (DOCULIFE_REMOTE)' 'nextcloud')
r_sync=$(pregunta 'Ruta remota de sincronizado/ (DOCULIFE_REMOTE_SYNC)' 'DocuLife/sincronizado')
r_arch=$(pregunta 'Ruta remota de archivado/ (DOCULIFE_REMOTE_ARCHIVO)' 'DocuLife/archivado')

cat > "$CONF" <<EOF
# Configuracion unica de DocuLife. Fichero PORTATIL: no contiene secrets.
# Se puede copiar tal cual de una maquina a otra.
DOCULIFE_BASE_PC="$base_pc"
DOCULIFE_BASE_MOVIL="$base_movil"
DOCULIFE_REMOTE="$remoto"
DOCULIFE_REMOTE_SYNC="$r_sync"
DOCULIFE_REMOTE_ARCHIVO="$r_arch"
EOF

echo "configura: escrito $CONF"
echo "configura: valores elegidos:"
echo "  PC / Debian Live : $base_pc"
echo "  Movil / Termux   : $base_movil"
echo "  Remote rclone    : $remoto"
echo "  Remoto sync      : $r_sync"
echo "  Remoto archivo   : $r_arch"
echo "Siguiente paso en cada maquina: ./instala.sh pc  (o ./instala.sh movil en Termux)"
echo "y despues: configura-nube  (pide URL, usuario y contrasena de app; el secret"
echo "queda solo en el rclone de esa maquina, nunca en este fichero)"
