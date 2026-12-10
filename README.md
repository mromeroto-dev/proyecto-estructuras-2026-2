# 奇迹祖国 Airlines

**Simulador de aerolínea.** Proyecto de la asignatura Estructuras de Datos (2026-2),
Universidad Nacional de Colombia. Aplicación en Java con interfaz gráfica en Swing que simula
el recorrido de un pasajero: el catálogo de destinos (con su índice), la ruta (un grafo con
escalas), la hora de salida en la pista, asientos, control de migración, abordaje y el vuelo (un
minijuego de esquivar obstáculos).

El programa abre en el **juego**: un conocido millonario te pone a dirigir su aerolínea durante cinco
ciclos (el primero es el tutorial), puesto por puesto, y lo que decides en migración define quién
viaja. Cada ciclo trae un copiloto distinto, los encargos de un millonario apodado Atigrardo y las
visitas de la DIAN; la partida termina en uno de siete finales, que desbloquean aviones (entre ellos un
jet privado), y hay 53 logros. Tiene tres casillas de guardado. Desde su menú se pasa a la **consola**, donde cada módulo
funciona por su cuenta con todos sus controles.
En **Configuración** (en la consola) se ajusta la dificultad de cada parte (migración, los ciclos, las
ventas, la pista y el vuelo) y se ve qué se puede personalizar sin programar: los diálogos, el tutorial,
los demás textos, los colores y toda la interfaz en pixel art, con un PNG por elemento en `recursos/`
(ver [recursos/LEEME.md](recursos/LEEME.md)). Ahí mismo se elige la apariencia: pixel art o la clásica.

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

## Documentación

- **Manual de usuario:** [docs/latex/manual-usuario/manual-usuario.pdf](docs/latex/manual-usuario/manual-usuario.pdf)
- **Documento explicativo:** [docs/latex/documento-explicativo/documento-explicativo.pdf](docs/latex/documento-explicativo/documento-explicativo.pdf)
- **Documentación del código (Javadoc):** cada clase y método público tiene su comentario.
  Para generar la versión en HTML, ejecuten `generar-javadoc.bat` (o `sh generar-javadoc.sh`)
  y abran `docs/javadoc/index.html`.

Los PDF se generan desde LaTeX con `docs/latex/compilar.bat` (o `sh docs/latex/compilar.sh`);
hace falta MiKTeX o TeX Live. Los datos de la portada (nombres, sede, profesor) se cambian
una sola vez en `docs/latex/preambulo.tex`.

**Al escribir código nuevo, documéntenlo igual:** un comentario `/** ... */` en cada clase y
en cada método público, con `@param`, `@return` y `@throws` cuando apliquen.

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
├── datos/                 estructuras de datos propias (Arreglo, Lista, Pila, Cola, ColaCircular, árboles: n-ario, ABB, AVL y de segmentos; Grafo...)
├── modelo/                Pasajero, Asiento, Clase, Vuelo, Destino, Ruta, País, Grupo, Figura
├── simulacion/            lógica: Simulador, un módulo por etapa, Economia, Historia/Jornada (los ciclos del juego), Partidas (las casillas) y Guion (los diálogos)
└── gui/
    ├── VentanaPrincipal   la ventana: el juego y la consola
    ├── juego/             el juego: menú, diálogos, puestos, tutorial, balance, pausa y créditos
    ├── Consola            la vista de consola: menú lateral + secciones
    ├── Tema               colores, fuentes y estilo (incluye el interruptor de pixel art)
    ├── Recursos           carga de sprites y fuentes
    ├── Retratos           los retratos de los pasajeros
    ├── componentes/       componentes dibujados a mano (botones, lienzo, encabezado)
    └── paneles/           una pantalla de la consola por módulo, y los lienzos (que usa también el juego)
recursos/                  sprites PNG de toda la interfaz, fuentes, apariencia.txt y textos (ver recursos/LEEME.md)
partidas/                  las partidas guardadas (cada quien tiene las suyas; no se sube a GitHub)
docs/DISENO.md             diseño del proyecto y reglas
docs/IDEAS.md              banco de ideas para más adelante
```

## Integrantes

- Hanna Mikael Mesa Cuervo (HannaMesa): asientos
- Marlon Camilo Romero Torres (mromeroto): control de migración y abordaje

Profesor: Jonatan Gómez Perdomo · Universidad Nacional de Colombia, sede Bogotá.
