#!/usr/bin/env sh
# Compila los documentos LaTeX del proyecto a PDF (necesita TeX Live o MiKTeX).
# Se compila dos veces para que el índice y las referencias queden bien.
cd "$(dirname "$0")"
for d in manual-usuario documento-explicativo; do
    if (cd "$d" && pdflatex -interaction=nonstopmode -halt-on-error "$d.tex" >/dev/null \
                && pdflatex -interaction=nonstopmode -halt-on-error "$d.tex" >/dev/null); then
        echo "Listo: $d/$d.pdf"
    else
        echo "Error compilando $d: revisa $d/$d.log"
    fi
done
