#!/bin/sh
set -u

DOCULIFE_LIB="${DOCULIFE_LIB:-$HOME/lib/doculife/common.sh}"
. "$DOCULIFE_LIB"
dl_load_conf || exit 1

DEST="$LOCAL/_compartido"
mkdir -p "$DEST"

if [ $# -eq 0 ]; then
  echo "recibir-compartido: sin ficheros recibidos" >&2
  exit 0
fi

for f in "$@"; do
  if [ -e "$f" ]; then
    cp -a -- "$f" "$DEST/"
    echo "recibir-compartido: $f -> local/_compartido/"
  else
    echo "recibir-compartido: no existe, se omite: $f" >&2
  fi
done
