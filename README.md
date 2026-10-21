# Simulador de Aerolínea

Proyecto de la asignatura Estructuras de Datos (2026-2), Universidad Nacional de Colombia.
Aplicación en Java con interfaz gráfica en Swing que simula el recorrido de un pasajero:
asientos y sobreventa, control de migración y abordaje.

El diseño, los módulos, el responsable de cada uno y las reglas del proyecto están en
**[docs/DISENO.md](docs/DISENO.md)**. Léelo antes de empezar.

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

## Editor recomendado: VS Code

Instalen la extensión **Extension Pack for Java** (de Microsoft). Al abrir la carpeta,
detecta `src/` sola y aparece un botón **Run** encima del `main` en `Main.java`.

**¿Por qué no NetBeans?** Sí funciona (*New Project → Java with Existing Sources*, carpeta
`src`, clase principal `estructuras.Main`). Pero su diseñador visual no puede abrir nuestras
ventanas, porque están escritas a mano, y lo que él genera (archivos `.form` y bloques de
código automático) produce muchos conflictos al trabajar en grupo. Por eso la interfaz se
escribe en código.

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
├── Main.java              punto de entrada
├── datos/                 estructuras de datos propias (Arreglo, Lista, Pila, Cola...)
├── modelo/                Pasajero, Asiento, Clase, Vuelo
├── simulacion/            lógica: Simulador y un módulo por etapa
└── gui/
    ├── VentanaPrincipal   menú lateral + secciones
    ├── Tema               colores, fuentes y estilo (incluye el interruptor de pixel art)
    ├── Recursos           carga de sprites y fuentes
    ├── componentes/       componentes dibujados a mano (botones, lienzo, encabezado)
    └── paneles/           una pantalla por módulo
recursos/                  sprites PNG y fuente (ver recursos/LEEME.md)
docs/DISENO.md             diseño del proyecto y reglas
docs/IDEAS.md              banco de ideas para más adelante
```

## Integrantes

- mromeroto: control de migración
- erick18-sr-k: abordaje
