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

## Cómo trabajamos (leer antes de programar)

`main` es siempre la versión que funciona: **nadie sube cambios directo a `main`**.

1. Traer lo último: `git switch main` y `git pull`
2. Crear una rama para la tarea: `git switch -c nombre-de-la-tarea`
3. Programar y hacer commits pequeños: `git add -A` y `git commit -m "qué hice"`
4. Antes de subir, ejecutar `run.bat` y comprobar que compila y abre
5. Subir la rama: `git push -u origin nombre-de-la-tarea`
6. Abrir un pull request en GitHub y esperar el ✅ de la compilación automática
7. Otro integrante lo revisa y lo mezcla a `main`

Consejos: repartirse el trabajo por archivos o paquetes, mantener las ramas cortas
(horas o pocos días) y avisar al grupo si cambian un método que otros usan.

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
