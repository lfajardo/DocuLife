# DocuLife

Kit de directorio unificado (PC + Termux): una misma estructura y los mismos
comandos en todas las máquinas (escritorio Debian, Debian Live en pendrive y
móvil Android con Termux), con ciclo de vida local/ → sincronizado/ → archivado
contra un Nextcloud propio por WebDAV.

## Uso rápido

```sh
./configura.sh             # configura doculife.conf (interactivo, una vez)
sudo ./instala.sh pc       # en PC (requiere sudo)
./instala.sh movil         # en Termux
```

Consulta `LEEME.txt` (se copia a la raíz de datos durante la instalación) y la
carpeta `docs/` para los detalles.

## App Android (alternativa a Termux en el móvil)

En `android/` hay una app nativa Kotlin (solo AOSP, sin Play Services) con
login por Login Flow v2 de tu Nextcloud. Comparte la misma carpeta raíz y el
mismo `doculife.conf` que la instalación de Termux si coexisten. Ver
[docs/app-android.md](docs/app-android.md).

## Licencias

Todas las dependencias son software libre (MIT/ISC/GPL/Apache-2.0) y ninguna
llama a servicios de terceros: ver [docs/licencias.md](docs/licencias.md).
