# Proyecto Estructuras de Datos 2026-2

Proyecto de la asignatura Estructuras de Datos, Universidad Nacional de Colombia.
Aplicación en Java con interfaz gráfica en Swing.

## Requisitos

- JDK 17 o superior (`java -version` para comprobarlo).
- No hace falta Maven ni Gradle.

## Cómo ejecutar

Windows (desde la carpeta del proyecto):

```
run.bat
```

Linux / macOS / Git Bash:

```
sh run.sh
```

El script compila todo `src/` en la carpeta `out/` y abre la ventana.

## Estructura

```
src/estructuras/
├── Main.java                 punto de entrada
├── datos/                    implementaciones propias de las estructuras
└── gui/
    ├── VentanaPrincipal.java ventana principal
    ├── Tema.java             colores y fuentes
    └── componentes/          componentes dibujados a mano
        ├── BotonRedondeado.java
        └── PanelLienzo.java  área donde se dibujan las estructuras
```

## Integrantes

- mromeroto
