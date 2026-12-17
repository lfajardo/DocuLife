#!/bin/sh
set -eu

SRC_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
CONF_SRC="$SRC_DIR/doculife.conf"

if [ ! -f "$CONF_SRC" ]; then
  echo "instala: falta $CONF_SRC (fichero de configuracion unico del repo)" >&2
  exit 1
fi
. "$CONF_SRC"

: "${DOCULIFE_BASE_PC:?DOCULIFE_BASE_PC no definido en doculife.conf}"
: "${DOCULIFE_BASE_MOVIL:?DOCULIFE_BASE_MOVIL no definido en doculife.conf}"
: "${DOCULIFE_REMOTE:?DOCULIFE_REMOTE no definido en doculife.conf}"
: "${DOCULIFE_REMOTE_SYNC:?DOCULIFE_REMOTE_SYNC no definido en doculife.conf}"
: "${DOCULIFE_REMOTE_ARCHIVO:?DOCULIFE_REMOTE_ARCHIVO no definido en doculife.conf}"

uso() {
  echo "uso: $0 pc | movil" >&2
  exit 2
}

escribe_conf() {
  conf="$1"
  mkdir -p "$(dirname "$conf")"
  cat > "$conf" <<EOF
DOCULIFE_BASE="$BASE"
DOCULIFE_REMOTE="$DOCULIFE_REMOTE"
DOCULIFE_REMOTE_SYNC="$DOCULIFE_REMOTE_SYNC"
DOCULIFE_REMOTE_ARCHIVO="$DOCULIFE_REMOTE_ARCHIVO"
EOF
  echo "instala: configuracion escrita en $conf (desde doculife.conf del repo)"
}

crea_arbol() {
  for d in local sincronizado archivado; do
    if [ -e "$BASE/$d" ]; then
      echo "instala: $BASE/$d ya existe, se respeta"
    else
      mkdir -p "$BASE/$d"
      echo "instala: creada $BASE/$d"
    fi
  done
  if [ ! -e "$BASE/LEEME.txt" ]; then
    cp "$SRC_DIR/LEEME.txt" "$BASE/LEEME.txt"
    echo "instala: copiado LEEME.txt a $BASE"
  fi
}

instala_bin() {
  bindir="$1"; libdir="$2"
  mkdir -p "$bindir" "$libdir"
  for c in promo arch sube sincro lista-archivo configura-nube; do
    cp "$SRC_DIR/bin/$c" "$bindir/$c"
    chmod 755 "$bindir/$c"
  done
  cp "$SRC_DIR/bin/doculife-common.sh" "$libdir/common.sh"
  chmod 644 "$libdir/common.sh"
  echo "instala: comandos instalados en $bindir"
}

instala_pc() {
  [ "$(id -u)" = "0" ] || { echo "instala pc: requiere sudo/root" >&2; exit 1; }
  BASE="$DOCULIFE_BASE_PC"
  BINDIR="/usr/local/bin"
  LIBDIR="/usr/local/lib/doculife"
  CONF="/etc/doculife.conf"
  SYSTEMD="/etc/systemd/system"

  crea_arbol
  escribe_conf "$CONF"
  instala_bin "$BINDIR" "$LIBDIR"

  cat > "$SYSTEMD/docu-life-unificado.mount" <<EOF
[Unit]
Description=DocuLife vista unificada (sincronizado + local)
After=local-fs.target

[Mount]
What=$BASE/sincronizado:$BASE/local
Where=$BASE/unificado
Type=fuse.mergerfs
Options=allow_other,use_ino,category.create=ff,func.getattr=ff,func.open=ff

[Install]
WantedBy=multi-user.target
EOF

  cat > "$SYSTEMD/docu-life-todo.mount" <<EOF
[Unit]
Description=DocuLife vista todo (sincronizado + local + archivado, solo lectura)
After=local-fs.target

[Mount]
What=$BASE/sincronizado:$BASE/local:$BASE/archivado
Where=$BASE/todo
Type=fuse.mergerfs
Options=ro,allow_other,use_ino,category.create=ff,func.getattr=ff,func.open=ff

[Install]
WantedBy=multi-user.target
EOF

  cat > "$SYSTEMD/docu-life-sube.service" <<EOF
[Unit]
Description=DocuLife: subida del archivo local a la nube

[Service]
Type=oneshot
ExecStart=$BINDIR/sube
EOF

  cat > "$SYSTEMD/docu-life-sube.timer" <<EOF
[Unit]
Description=DocuLife: temporizador opcional de sube (desactivado por defecto)

[Timer]
OnCalendar=daily
Persistent=true

[Install]
WantedBy=timers.target
EOF

  systemctl daemon-reload
  systemctl enable docu-life-unificado.mount docu-life-todo.mount
  echo "instala: unidades systemd creadas y habilitadas (unificado, todo); timer de sube instalado SIN habilitar"
  echo "instala: falta mergerfs (apt install mergerfs) y 'user_allow_other' en /etc/fuse.conf"
  echo "instala: PC listo. Lee $BASE/LEEME.txt y ejecuta 'configura-nube'"
}

instala_movil() {
  BASE="$DOCULIFE_BASE_MOVIL"
  PREFIX="$HOME"
  BINDIR="$PREFIX/bin"
  LIBDIR="$PREFIX/lib/doculife"
  CONFDIR="$PREFIX/.config/doculife"
  CONF="$CONFDIR/doculife.conf"
  SHORTCUTS="$PREFIX/.shortcuts"

  crea_arbol
  escribe_conf "$CONF"
  instala_bin "$BINDIR" "$LIBDIR"

  mkdir -p "$SHORTCUTS"
  for s in recibir-compartido.sh boton-promo.sh boton-arch.sh; do
    cp "$SRC_DIR/termux/$s" "$SHORTCUTS/$s"
    chmod 755 "$SHORTCUTS/$s"
  done

  if ! grep -q "$BINDIR" "$PREFIX/.bashrc" 2>/dev/null; then
    echo "export PATH=\"$BINDIR:\$PATH\"" >> "$PREFIX/.bashrc"
    echo "instala: anadido $BINDIR al PATH en ~/.bashrc"
  fi

  echo "instala: Termux listo. Lee $BASE/LEEME.txt y ejecuta 'configura-nube'"
  echo "instala: crea los widgets en Termux:Widget apuntando a ~/.shortcuts/boton-promo.sh y boton-arch.sh"
}

case "${1:-}" in
  pc) instala_pc ;;
  movil) instala_movil ;;
  *) uso ;;
esac
