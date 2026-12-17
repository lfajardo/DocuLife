#!/bin/sh

dl_load_conf() {
  conf="${DOCULIFE_CONF:-}"
  if [ -z "$conf" ]; then
    for c in /etc/doculife.conf "$HOME/.config/doculife/doculife.conf"; do
      if [ -f "$c" ]; then
        conf="$c"
        break
      fi
    done
  fi
  if [ -z "$conf" ] || [ ! -f "$conf" ]; then
    echo "error: no se encuentra doculife.conf (instala DocuLife o define DOCULIFE_CONF)" >&2
    return 1
  fi
  . "$conf"
  if [ -z "${DOCULIFE_BASE:-}" ]; then
    echo "error: DOCULIFE_BASE vacio en $conf" >&2
    return 1
  fi
  BASE="$DOCULIFE_BASE"
  REMOTE="${DOCULIFE_REMOTE:?DOCULIFE_REMOTE no definido}"
  REMOTE_SYNC="${DOCULIFE_REMOTE_SYNC:?DOCULIFE_REMOTE_SYNC no definido}"
  REMOTE_ARCHIVO="${DOCULIFE_REMOTE_ARCHIVO:?DOCULIFE_REMOTE_ARCHIVO no definido}"
  LOCAL="$BASE/local"
  SYNC="$BASE/sincronizado"
  ARC="$BASE/archivado"
}

dl_rel() {
  p=$(realpath -m "$1")
  case "$p" in
    "$LOCAL") echo "." ;;
    "$LOCAL"/*) echo "${p#"$LOCAL"/}" ;;
    "$SYNC") echo "." ;;
    "$SYNC"/*) echo "${p#"$SYNC"/}" ;;
    *) return 1 ;;
  esac
}
