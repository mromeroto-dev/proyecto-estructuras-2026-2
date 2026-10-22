#!/usr/bin/env sh
# Genera la documentación del código (Javadoc) en docs/javadoc.
# Para verla, abrir docs/javadoc/index.html en el navegador.
set -e
cd "$(dirname "$0")"
rm -rf docs/javadoc
javadoc -quiet -encoding UTF-8 -docencoding UTF-8 -charset UTF-8 \
    -windowtitle "Simulador de Aerolínea" \
    -doctitle "Simulador de Aerolínea: documentación del código" \
    -d docs/javadoc -sourcepath src -subpackages estructuras
echo "Listo: abre docs/javadoc/index.html"
