@echo off
rem Compila los documentos LaTeX del proyecto a PDF (necesita MiKTeX o TeX Live).
rem Se compila dos veces para que el indice y las referencias queden bien.
cd /d "%~dp0"
for %%d in (manual-usuario documento-explicativo) do (
    pushd %%d
    pdflatex -interaction=nonstopmode -halt-on-error %%d.tex >nul && pdflatex -interaction=nonstopmode -halt-on-error %%d.tex >nul
    if errorlevel 1 (
        echo Error compilando %%d: revisa %%d\%%d.log
    ) else (
        echo Listo: %%d\%%d.pdf
    )
    popd
)
