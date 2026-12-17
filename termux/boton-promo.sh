#!/bin/sh
set -u

DOCULIFE_LIB="${DOCULIFE_LIB:-$HOME/lib/doculife/common.sh}"
. "$DOCULIFE_LIB"
dl_load_conf || exit 1

SRC="$LOCAL/_compartido"
if [ -d "$SRC" ]; then
  find "$SRC" -mindepth 1 -maxdepth 1 -exec promo {} +
else
  promo
fi
