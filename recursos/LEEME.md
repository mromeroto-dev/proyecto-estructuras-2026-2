# Recursos gráficos

Aquí va el arte del simulador: con estos archivos, **toda la interfaz se puede pasar a pixel art sin
tocar el código**. La aplicación funciona aunque esta carpeta esté vacía: lo que falte se dibuja
como siempre, y si falta la fuente se usa SansSerif.

```
recursos/
├── sprites/   pixel art en PNG (los personajes del juego, en sprites/personajes/; sus escenarios, en
│              sprites/escenas/; los pasajeros, en sprites/pasajeros/; el copiloto, en sprites/copiloto/)
├── imagenes/  fotos e ilustraciones que no son pixel art (avion.png, de Hanna, era la portada de Asientos)
├── fuentes/   la letra de todo (principal.ttf) y la de los títulos (titulos.ttf)
├── apariencia.txt  los colores, el tamaño de las letras y el estilo (pixel o suave)
├── plantillas/     un PNG de muestra de cada sprite (lo crea Configuración; no se sube a GitHub)
└── textos/    textos que se pueden cambiar sin tocar el código (historia.txt: los diálogos del juego;
               tutorial.txt: lo que explica el primer ciclo; creditos.txt: los créditos;
               copiloto.txt: lo que dice el copiloto;
               pasajeros.txt: lo que dicen los pasajeros en migración; objetos.txt: lo que traen
               en las maletas; obstaculos.txt: lo que puede venir en el vuelo; rutas.txt: las
               rutas directas de la aerolínea y por qué se cierran)
```

En el programa, la sección **Configuración** tiene una tarjeta, «Personalizar sin programar», con
todo lo que se puede cambiar aquí, dónde va cada archivo y cuántos hay ahora, y un botón para
abrir esta carpeta.

Las imágenes de `imagenes/` se cargan con `Recursos.cargarImagen("archivo.png")` y se dibujan
suavizadas, a diferencia de los sprites. Ahora ninguna pantalla usa una: la portada de Asientos,
que antes era la foto `avion.png`, es una animación en pixel art (ver
[La portada de Asientos](#la-portada-de-asientos)).

## La historia (`textos/historia.txt`, `sprites/personajes/` y `sprites/escenas/`)

**Los diálogos** están en `textos/historia.txt` (bloc de notas, UTF-8). Cada sección es una escena y
el archivo se vuelve a leer al entrar a una partida, así que se puede probar sin cerrar el programa:

| Sección | Cuándo sale |
|---|---|
| `[personajes]` | no es una escena: dice qué dibujo usa cada uno («Atigrardo = millonario») |
| `[intro]` | al crear una partida, antes del primer ciclo |
| `[ciclo 2]` a `[ciclo 5]` | al empezar ese ciclo (si existe `[ciclo 1]`, también sale, después de la introducción) |
| `[ganancia]`, `[perdida]`, `[emergencia]` | en el balance de cada ciclo: una línea al azar |
| `[final ascenso]`, `[final sigues]`, `[final despido]` | al terminar la partida |

Adentro, cada renglón es `Personaje: texto`, `Personaje (gesto): texto`, `@escena nombre` (cambia el
fondo) o `@efecto nombre` (`zzz`, `celular`, `colgar`, `temblor` o `destello`). Los comodines
(`{jugador}`, `{aerolinea}`, `{caja}`...) están explicados al principio del archivo. Una escena vacía
se salta, y si el archivo falta queda una introducción corta.

**Los personajes** son PNG de cuerpo entero, con fondo transparente y los pies tocando el borde de
abajo, en `sprites/personajes/`:

- `millonario_normal.png` (Atigrardo), y sus gestos `millonario_contento`, `_enojado` y `_telefono`.
- `tecnico_normal.png` y `tecnico_contento.png`: explica el tutorial y arregla el índice de destinos.
- `profesor_normal.png`.
- `jugador_normal.png` y `jugador_dormido.png`.

Pueden tener **cualquier proporción**: el de Atigrardo puede ser bien alto y angosto (por ejemplo,
64 × 192). Nunca se deforman: se apoyan en el piso y se agrandan lo mismo a lo ancho que a lo alto,
a un múltiplo entero siempre que quepa. Los de una misma escena se agrandan igual, así que si uno se
dibujó más alto, se ve más alto que los demás; solo si alguno queda muy chiquito al lado del otro se
agranda por su cuenta. Da igual si el PNG se exportó agrandado. En los globos del tutorial y del
balance se ve solo la cara: el cuadrado de arriba del sprite (tan alto como ancho es). Si falta el
de un gesto se usa el normal, y si no hay ninguno, se dibuja uno.

**Los escenarios** son `escenas/salon.png`, `pasillo.png`, `oficina.png`, `aeropuerto.png` y `menu.png`
(este también es el fondo de los créditos y del balance). Son escenas que llenan la pantalla (ver
[La interfaz en pixel art](#la-interfaz-en-pixel-art)): 320 × 180 es un buen tamaño. El cuadro de
diálogo tapa más o menos el cuarto de abajo.

## El tutorial (`textos/tutorial.txt`) y los créditos (`textos/creditos.txt`)

`tutorial.txt` es lo que explica el técnico en el primer ciclo (en `[quien explica]` se puede poner a
otro personaje): una sección por puesto y un paso por
renglón, `lugar: texto`. El lugar es lo que se señala (los nombres están al principio del archivo) y,
si el renglón empieza con `>`, el paso espera a que el jugador lo haga. Sin el archivo, no hay tutorial.

`creditos.txt` son los créditos: una sección por título, con sus renglones. Las que empiezan con un
porcentaje («50 % Nosotros») arman, además, la barra de arriba.

## La portada de Asientos

Mientras no se ha elegido un modelo, Asientos muestra un avión que vuela sobre un mar de nubes:
sube y baja, sus luces parpadean, deja una estela y las nubes pasan a distintas velocidades. Está
dibujada en una imagen pequeña que se agranda sin suavizar, así que todos sus píxeles miden lo
mismo (el programa elige el tamaño según la ventana). Cada parte se puede cambiar por un PNG, que
se dibuja **a su tamaño**, en píxeles de la escena (unos 175 × 112):

- `sprites/asientos/portada_avion.png`: el avión de perfil, mirando a la derecha (60 × 21).
- `sprites/asientos/portada_avion_luces.png`: el mismo con las luces encendidas; se alterna con el
  anterior para que parpadeen.
- `sprites/asientos/portada_nubes.png`: el mar de nubes de abajo (64 × 24), que se repite a lo ancho
  y se corre; el borde izquierdo tiene que empatar con el derecho.
- El cielo y las nubes sueltas son los de Vuelo: `sprites/vuelo/cielo.png` (se estira) y
  `sprites/vuelo/nube.png`.

## Sprites (`sprites/`)

- **Formato:** PNG con fondo transparente.
- **Tamaño base: 32 × 32 px** (`Tema.TAM_SPRITE`). Los que sean más grandes, como el avión
  o un mostrador, deben medir múltiplos de 32. Si el grupo decide otro tamaño, se cambia
  aquí y en `Tema`.
- **Una sola paleta para todos** (por ejemplo, una de lospec.com/palette-list). Si cada quien
  usa sus propios colores, no va a combinar.
- **Nombres:** en minúsculas, sin tildes ni espacios, en la carpeta de su sección:
  `obstaculos/aves.png`, `asientos/lujo.png`, `migracion/ventanilla.png`... Los de la interfaz tienen
  nombre fijo: están todos en la tabla de [La interfaz en pixel art](#la-interfaz-en-pixel-art).
- **Animaciones:** un archivo por cuadro, numerado: `pasajero_caminar_1.png`, `pasajero_caminar_2.png`...
- **Programas:** Aseprite, LibreSprite (gratis) o Piskel (gratis, en el navegador).

En el código, cada dibujo pide su sprite a `gui/Sprites` y, si no existe, dibuja lo de siempre:

```java
// En dibujar(g2): el sprite estirado a su rectángulo; si no hay PNG, el respaldo
if (!Sprites.imagen(g2, "asientos/lujo", x, y, ancho, alto)) {
    dibujarCaja(g2, x, y, ancho, alto, codigo, Tema.PRIMARIO, Tema.PEQUENA);
}
```

Para agregar un elemento nuevo: se le pone su ranura en `Sprites` (nombre, tipo, tamaño sugerido y
qué es) y se dibuja así. La prueba de los sprites revisa que el catálogo y el código coincidan.

Hay que escalar siempre a múltiplos enteros (×2, ×3, ×4). Con escalas como ×1.5 los píxeles
quedan de tamaños distintos y el dibujo se ve deformado.

## Retratos de los pasajeros (`sprites/pasajeros/`)

Los usan migración (la fila y la ventanilla) y abordaje (el pasajero ya sentado). Cada
pasajero tiene una figura fija, así que se ve con el mismo retrato en todas partes, y el
retrato coincide con el sexo de su nombre.

- **Cuántos:** 30 de mujer y 30 de hombre, con estos nombres: `mujer_01.png` a `mujer_30.png`
  y `hombre_01.png` a `hombre_30.png`. El número va con dos cifras: `_01`, no `_1`.
- **Tamaño:** 32 × 32 px, con fondo transparente.
- **Encuadre:** de frente, cabeza y hombros, con los hombros tocando el borde de abajo. El
  programa los recorta en un círculo, así que las esquinas no se ven: la cara tiene que
  quedar dentro del círculo.
- **El fondo y el aro los pone el programa,** con el color de la prioridad del pasajero
  (naranja, azul o gris).
- **En pantalla** se ven a ×1 (32 px) en la fila, a ×2 (64 px) en la ventanilla y reducidos
  a 24 px en el asiento del avión.
- **Se pueden agregar de a poco.** Si faltan algunos, las figuras se reparten entre los que
  hay; si no hay ninguno de un sexo, se dibuja el ícono de siempre.

En el código, `Retratos.de(pasajero.getFigura())` da el sprite (o null), y
`dibujarPasajero` de `PanelLienzo` lo dibuja en el círculo.

## El copiloto (`sprites/copiloto/` y `textos/copiloto.txt`)

Sale en el tablero del minijuego de vuelo (sección Vuelo), con un globo de texto al lado.

**Su retrato.** Cuatro sprites, uno por gesto. Mientras no existan, el programa dibuja un
copiloto sencillo (gorra, audífonos y uniforme):

| Archivo | Cuándo se ve |
|---|---|
| `copiloto_normal.png` | callado |
| `copiloto_habla.png` | diciendo algo (el saludo, un comentario, la llegada) |
| `copiloto_alerta.png` | avisando de un obstáculo, del radar lleno o del combustible, o regañando por una maniobra sin alerta |
| `copiloto_interviene.png` | cuando toma el control porque el capitán no esquivó, o para el aterrizaje de emergencia |

- **Tamaño:** 32 × 32 px, con fondo transparente. En pantalla se ve a ×3 (96 px), dentro de un
  cuadro con las esquinas redondeadas: lo importante tiene que quedar lejos de las esquinas.
- **Encuadre:** de frente, cabeza y hombros, como los retratos de los pasajeros.
- **El aro lo pone el programa,** con un color por gesto (gris, azul, naranja o rojo).
- **Se pueden agregar de a poco.** Si falta el de un gesto, se usa `copiloto_normal.png`.

**Lo que dice.** Está en `textos/copiloto.txt`, que se edita con el bloc de notas y no hay que
recompilar: basta volver a abrir la aplicación. Cada sección (`[saludo]`, `[al azar]`,
`[aviso]`, `[interviene tarde]`, `[aterrizaje de emergencia]`...) es un momento del vuelo y cada
renglón, una línea posible; el juego elige una al azar. Las instrucciones y los comodines
(`{destino}`, `{obstaculo}`, `{litros}`, `{km}`...) están al principio del mismo archivo. Si el archivo falta, o una sección queda
vacía, se usan las líneas de respaldo de `simulacion/DialogosCopiloto`.

## Lo que dicen los pasajeros (`textos/pasajeros.txt`)

En la ventanilla de migración, cada pasajero dice algo al llegar y, a veces, reclama si se va y
dejó algo en la mesa. Se edita igual que el del copiloto (bloc de notas, UTF-8, sin recompilar):

- `[al llegar]`: una frase por renglón. Mejor que no digan el género de quien habla (nada de
  «estoy nervioso»), porque cualquiera le puede tocar a cualquier pasajero.
- `[reclamos]`: un reclamo por renglón; `{objeto}` se cambia por lo que quedó en la mesa.

Si el archivo falta, o una sección queda vacía, se usan las de respaldo de
`simulacion/FrasesPasajero`.

## Los objetos de las maletas (`textos/objetos.txt` y `sprites/objetos/`)

Lo que puede traer un pasajero en la maleta, en tres secciones, con un objeto por renglón:

- `[permitidos]`: pasan sin problema.
- `[leves]`: no son motivo de rechazo, pero hay que decomisarlos.
- `[graves]`: si la maleta trae uno, hay que rechazar al pasajero.

Las maletas solo traen objetos de esta lista, y el manual del oficial (sobre la mesa de
migración) se arma con las de leves y graves, así que agregar, quitar o cambiar un objeto de
sección cambia el juego sin recompilar. Si el archivo falta, o una sección queda vacía, se usa la
lista de respaldo de `simulacion/ReglasMigracion`.

Cada objeto puede tener su **sprite**. La maleta y la mesa son cuadrículas de 2 × 5 casillas que
se llenan desde abajo (la cima es la de más arriba), y en cada casilla va el dibujo del objeto,
grande, con su nombre debajo. Lo que todavía no se ha sacado de la maleta se ve como «?», así que
el dibujo aparece al sacarlo.

- **Tamaño:** lo ideal es 32 × 32, pero sirve cualquier tamaño cuadrado. El programa lo agranda a
  un múltiplo exacto (16 → 32 → 64) o lo achica a una fracción exacta (256 → 64 → 32), para que se
  vea nítido; si ninguna cabe bien, lo achica suavizado. En la ventana más pequeña las casillas no
  dan para el nombre: va solo el dibujo, y el nombre sale al pasar el mouse.
- **Nombre:** el del objeto, en minúsculas, sin tildes y con `_` en vez de los espacios y los
  signos: «navaja grande» → `sprites/objetos/navaja_grande.png`, «portátil» →
  `sprites/objetos/portatil.png`. Si el nombre no coincide, no se usa.
- Mientras un objeto no tenga sprite, se dibuja un paquete amarrado, igual para todos.

Los de la lista que viene con el proyecto están en la tabla de abajo (**objetos/**); para uno
nuevo, «Exportar plantillas» también crea su plantilla. Las casillas también se pueden cambiar:
`migracion/objeto` (un objeto visto), `migracion/objeto_oculto` (uno sin sacar) y
`migracion/casilla` (una libre).

## Los obstáculos del vuelo (`textos/obstaculos.txt` y `sprites/obstaculos/`)

Lo que puede venir en el minijuego de vuelo. En la sección `[obstaculos]`, un obstáculo por
renglón, con hasta tres partes separadas por `|`:

```
una bandada de aves | aves | 2
un dron | dron
```

1. **Cómo lo nombra el copiloto**, con su artículo: es lo que cambia `{obstaculo}` en
   `copiloto.txt` («¡Atención! una bandada de aves a la izquierda»).
2. **Su dibujo:** el nombre de su sprite, `sprites/obstaculos/aves.png` (32 × 32 sugerido; se
   estira al tamaño con que se acerca), en minúsculas, sin tildes y con `_`. Si se deja vacío, se
   saca del nombre sin el artículo («un dron» → `obstaculos/dron.png`). Sin sprite, el vuelo dibuja
   solos `aves`, `tormenta`, `turbulencia`, `otro_avion` y `globo`; uno nuevo se ve como una señal
   de peligro mientras no tenga el suyo.
3. **Qué tan seguido sale**, de 0 a 100 (si no se pone, 1): uno con 2 sale el doble que uno con 1,
   y uno con 0 no sale. Con los cinco de siempre en 1, salen igual que antes.

Todos se esquivan igual: depende del carril por donde vienen, no de qué son. Si el archivo falta,
o no deja ningún obstáculo que salga, se usan los cinco de respaldo de
`simulacion/ObstaculosDelVuelo`. Como los demás textos, se lee al abrir el programa.

## Las rutas (`textos/rutas.txt`)

Las rutas directas de la aerolínea: las aristas del grafo de la sección **Rutas**. En la sección
`[rutas]`, una ruta por renglón, con las dos ciudades separadas por un guion con espacios:

```
Bogotá - Madrid
Miami - Madrid
```

- Las ciudades son las del catálogo de **Destinos** (con o sin tildes), más Bogotá, de donde salen
  todos los vuelos. Un renglón con una ciudad que no está en el catálogo no cuenta.
- Cada ruta sirve en los dos sentidos.
- Las horas salen solas de la distancia, a 850 km/h: si una punta es Bogotá, la del catálogo; si
  no, la distancia en línea recta sobre la Tierra (el círculo máximo).
- Un aeropuerto que se agregue en Destinos sin rutas en este archivo queda unido con los tres más
  cercanos.
- En `[motivos de cierre]` van las razones por las que amanece cerrada una ruta en el juego («por
  una tormenta»); se elige una al azar.

Si la sección `[rutas]` queda vacía o el archivo falta, se usan las de siempre (las 66 que trae el
archivo, también escritas en `simulacion/ModuloRutas`). Se lee al abrir el programa.

## Fuente (`fuentes/`)

- Si existe `fuentes/principal.ttf`, toda la aplicación la usa automáticamente; si además existe
  `fuentes/titulos.ttf`, los títulos y subtítulos usan esa.
- Opciones gratuitas con licencia libre (OFL): *Press Start 2P*, *Pixelify Sans*, *VT323*
  (en fonts.google.com). Al agregarla, incluyan también su archivo de licencia.
- Las fuentes pixeladas se ven bien solo en ciertos tamaños, múltiplos de su tamaño de
  diseño (*Press Start 2P*, por ejemplo, en 8, 16 o 24). Los tamaños se ajustan en `apariencia.txt`.

## La apariencia (`apariencia.txt`)

Un renglón `CLAVE = valor` por cosa (los que empiezan con `#` son comentarios). Lo que no esté
queda como viene en el programa, y los cambios se ven al volver a abrirlo.

- `estilo = pixel` quita el suavizado de toda la interfaz (bordes y letras nítidos); `suave` lo deja.
  Los sprites nunca se suavizan, sea cual sea el estilo.
- `escala`: cuántos píxeles de pantalla ocupa cada píxel de los marcos y de los fondos en mosaico
  (de 1 a 8; por defecto, 2).
- `velo`: qué tan tapado queda un fondo de sprite detrás de los textos, de 0 a 100 (por defecto,
  75). Sobre el fondo de las áreas de dibujo (`ui/fondo_lienzo`) y detrás del título y de la
  línea de mensajes de cada pantalla (sobre `ui/fondo`) va una capa del color `PANEL` con esa opacidad, para que el texto
  oscuro se lea aunque el fondo sea oscuro. Con 0, el fondo se ve tal cual (y con un fondo oscuro
  conviene aclarar los colores `TEXTO` y `TEXTO_SUAVE`).
- `letra_titulo`, `letra_subtitulo`, `letra_normal`, `letra_pequena` y `letra_diminuta`: el
  tamaño de cada letra, en puntos.
- Cada color de la interfaz en `#RRGGBB`: `FONDO`, `PANEL`, `TEXTO`, `PRIMARIO`, `MENU_FONDO`,
  `CIELO_ALTO`... (la lista completa, con los valores de siempre, está en el mismo archivo).
  `TEXTO_SOBRE_COLOR` es el del texto que va encima de los botones, las cajas y los sprites.

## La interfaz en pixel art

Cada parte de la interfaz tiene su archivo en `sprites/`. Si el PNG existe se usa; si no, se
dibuja como siempre, así que se puede ir agregando de a poco.

**Las dos apariencias.** En **Configuración**, arriba a la derecha, se elige la **Apariencia**:

- **Pixel art:** la interfaz con los sprites de `sprites/` (y, si `apariencia.txt` dice
  `estilo = pixel`, sin suavizar).
- **Clásica:** la interfaz dibujada de siempre, suavizada, aunque los sprites estén en la carpeta.
  El arte de contenido se sigue viendo: los personajes (`personajes/`), los retratos (`pasajeros/` y
  `copiloto/`), los objetos (`objetos/`) y los obstáculos (`obstaculos/`).

En el juego también se cambia, en el menú de pausa. Cambia enseguida, y la elección se guarda al cerrar en `ajustes-guardados.txt` (que no se sube).

**Qué arte está en el repositorio.** Por ahora, los dibujos de los objetos de las maletas
(`objetos/`), los primeros retratos de los pasajeros (`pasajeros/`, 5 de mujer y 5 de hombre) y
dos fondos: el de las pantallas (`ui/fondo.png`, que se repite) y el de las áreas de dibujo
(`ui/fondo_lienzo.png`, una escena). El resto de la interfaz todavía no tiene arte: se dibuja
como siempre. Los sprites de prueba (dibujos de programador para probar que todo se puede
cambiar) no se suben.

Hay cuatro maneras de usar un sprite:

- **Imagen:** se estira al rectángulo que le toca, sin suavizar (un ave, un asiento, un ícono).
  Para que se vea nítido, lo mejor es que ese rectángulo mida un múltiplo del PNG.
- **Marco en 9 trozos:** el PNG se parte en 3 × 3. Las cuatro esquinas no se estiran (se ven a
  la `escala` de `apariencia.txt`), los bordes se estiran a lo largo y el centro en las dos
  direcciones. Así un PNG de 12 × 12 sirve para un botón o una tarjeta de cualquier tamaño. Lo que
  va encima (el texto de un botón, el nombre de un objeto) lo pone el programa, en el color
  `TEXTO_SOBRE_COLOR`.
- **Mosaico:** el PNG se repite para cubrir un fondo, a la `escala`.
- **Mosaico o escena** (los fondos: `ui/fondo.png`, `ui/fondo_menu.png`, `ui/fondo_lienzo.png`,
  `vuelo/tablero.png`, los de `escenas/` y los del juego): si el dibujo es pequeño, hasta 128 píxeles de lado, se repite como un
  mosaico. Si es más grande, es una **escena** que llena todo, sea cual sea el tamaño de la ventana
  o la pantalla:
  - Se agranda al menor múltiplo exacto que cubra el área (× 3, × 4...), así que todos los píxeles
    quedan del mismo tamaño, también con la escala de Windows al 125 % o al 150 %.
  - Lo que sobra se recorta por los bordes, con la escena centrada: lo importante va en el medio, y
    conviene dejar margen arriba, abajo y a los lados.
  - No importa a qué tamaño se exportó: si cada píxel del dibujo quedó hecho un cuadrito (de 2 × 2,
    de 6 × 6...), el programa lo reduce a su tamaño real. Un dibujo de 256 × 180 exportado a
    1536 × 1080 se ve igual que el original.
  - Un buen tamaño es 256 × 180 o 320 × 180. Las áreas de dibujo que se desplazan (por ejemplo, un
    avión con muchas filas) dejan la escena quieta detrás.

En **Configuración → Personalizar sin programar**:

- **«Exportar plantillas»** escribe en `plantillas/` un PNG transparente de cada uno, con su nombre
  y su tamaño sugerido (en los marcos, con las líneas de los nueve trozos): se dibuja encima y se
  copia a `sprites/` con el mismo nombre.
- **«Volver a cargar los sprites»** los lee otra vez, para ver los que se agregaron con el programa
  abierto.
- Al lado dice cuántos hay de los que se pueden poner.

Los tamaños son sugeridos: cualquier tamaño funciona, pero los marcos necesitan al menos 3 × 3 y
el mapa tiene que ser equirectangular (de −180° a 180° de longitud y de 90° a −90° de latitud),
para que quede alineado con los países.

**ui/**

| Archivo | Cómo se usa | Tamaño sugerido | Qué es |
|---|---|---|---|
| `fondo.png` | mosaico o escena | 32 × 32 | El fondo de todas las pantallas. Pequeño, se repite; grande (más de 128 px de lado), es una escena que lo llena todo a cualquier tamaño de ventana. |
| `fondo_menu.png` | mosaico o escena | 32 × 32 | El fondo del menú de la izquierda. Pequeño, se repite; grande (más de 128 px de lado), es una escena que lo llena todo a cualquier tamaño de ventana. |
| `fondo_lienzo.png` | mosaico o escena | 24 × 24 | El fondo de las áreas de dibujo (en vez de la cuadrícula). Pequeño, se repite; grande (más de 128 px de lado), es una escena que lo llena todo a cualquier tamaño de ventana. |
| `tarjeta.png` | marco en 9 trozos | 12 × 12 | El marco de las tarjetas: la columna de botones, el área de dibujo y las de Configuración. |
| `boton.png` | marco en 9 trozos | 12 × 12 | Los botones azules. |
| `boton_encima.png` | marco en 9 trozos | 12 × 12 | Un botón azul con el mouse encima. |
| `boton_presionado.png` | marco en 9 trozos | 12 × 12 | Un botón azul mientras se presiona. |
| `boton_historia.png` | marco en 9 trozos | 12 × 12 | Los botones naranjas del juego (el de seguir). |
| `boton_historia_encima.png` | marco en 9 trozos | 12 × 12 | Un botón naranja con el mouse encima. |
| `boton_historia_presionado.png` | marco en 9 trozos | 12 × 12 | Un botón naranja mientras se presiona. |
| `menu_elegido.png` | marco en 9 trozos | 12 × 12 | En el menú, la sección abierta. |
| `menu_encima.png` | marco en 9 trozos | 12 × 12 | En el menú, una sección con el mouse encima. |
| `deslizador_riel.png` | marco en 9 trozos | 12 × 6 | El riel de los deslizadores de Configuración. |
| `deslizador_lleno.png` | marco en 9 trozos | 12 × 6 | La parte llena del riel (hasta la perilla). |
| `deslizador_perilla.png` | imagen | 9 × 9 | La perilla de los deslizadores. |
| `selector.png` | marco en 9 trozos | 12 × 12 | El fondo del selector de ciclo. |
| `selector_elegido.png` | marco en 9 trozos | 12 × 12 | La opción elegida del selector. |
| `barra.png` | marco en 9 trozos | 6 × 6 | El riel de las barras de desplazamiento. |
| `barra_perilla.png` | marco en 9 trozos | 6 × 6 | La parte que se arrastra de las barras de desplazamiento. |

**iconos/**

| Archivo | Cómo se usa | Tamaño sugerido | Qué es |
|---|---|---|---|
| `inicio.png` | imagen | 12 × 12 | El ícono de la sección en el menú de la consola (se ve a 24 × 24). |
| `indice.png` | imagen | 12 × 12 | El ícono de la sección en el menú de la consola (se ve a 24 × 24). |
| `destinos.png` | imagen | 12 × 12 | El ícono de la sección en el menú de la consola (se ve a 24 × 24). |
| `rutas.png` | imagen | 12 × 12 | El ícono de la sección en el menú de la consola (se ve a 24 × 24). |
| `pista.png` | imagen | 12 × 12 | El ícono de la sección en el menú de la consola (se ve a 24 × 24). |
| `asientos.png` | imagen | 12 × 12 | El ícono de la sección en el menú de la consola (se ve a 24 × 24). |
| `migracion.png` | imagen | 12 × 12 | El ícono de la sección en el menú de la consola (se ve a 24 × 24). |
| `abordaje.png` | imagen | 12 × 12 | El ícono de la sección en el menú de la consola (se ve a 24 × 24). |
| `vuelo.png` | imagen | 12 × 12 | El ícono de la sección en el menú de la consola (se ve a 24 × 24). |
| `configuracion.png` | imagen | 12 × 12 | El ícono de la sección en el menú de la consola (se ve a 24 × 24). |
| `menu_del_juego.png` | imagen | 12 × 12 | El ícono de la sección en el menú de la consola (se ve a 24 × 24). |

**cajas/**

| Archivo | Cómo se usa | Tamaño sugerido | Qué es |
|---|---|---|---|
| `azul.png` | marco en 9 trozos | 12 × 12 | Las etiquetas y cajas azules de los dibujos (el texto va encima). |
| `verde.png` | marco en 9 trozos | 12 × 12 | Las etiquetas y cajas verdes de los dibujos (el texto va encima). |
| `naranja.png` | marco en 9 trozos | 12 × 12 | Las etiquetas y cajas naranjas de los dibujos (el texto va encima). |
| `rojo.png` | marco en 9 trozos | 12 × 12 | Las etiquetas y cajas rojas de los dibujos (el texto va encima). |
| `oscuro.png` | marco en 9 trozos | 12 × 12 | Las etiquetas y cajas oscuras de los dibujos (el texto va encima). |
| `gris.png` | marco en 9 trozos | 12 × 12 | Las etiquetas y cajas grises de los dibujos (el texto va encima). |

**comun/**

| Archivo | Cómo se usa | Tamaño sugerido | Qué es |
|---|---|---|---|
| `nodo.png` | imagen | 16 × 16 | Un nodo redondo (el valor va encima). |
| `persona.png` | imagen | 16 × 16 | La silueta blanca de los pasajeros sin retrato (va sobre el círculo de su color). |

**personajes/**

| Archivo | Cómo se usa | Tamaño sugerido | Qué es |
|---|---|---|---|
| `millonario_normal.png` | imagen | 64 × 192 | La historia: Atigrardo, el millonario: puede ser bien alto y angosto. De cuerpo entero y con los pies abajo: no se deforma, se agranda lo mismo a lo ancho que a lo alto. Los de una escena se agrandan igual, así que el más alto se ve más alto. |
| `millonario_contento.png` | imagen | 64 × 192 | La historia: Atigrardo, el millonario: puede ser bien alto y angosto (contento; si falta, se usa el normal). De cuerpo entero y con los pies abajo: no se deforma, se agranda lo mismo a lo ancho que a lo alto. Los de una escena se agrandan igual, así que el más alto se ve más alto. |
| `millonario_enojado.png` | imagen | 64 × 192 | La historia: Atigrardo, el millonario: puede ser bien alto y angosto (enojado; si falta, se usa el normal). De cuerpo entero y con los pies abajo: no se deforma, se agranda lo mismo a lo ancho que a lo alto. Los de una escena se agrandan igual, así que el más alto se ve más alto. |
| `millonario_telefono.png` | imagen | 64 × 192 | La historia: Atigrardo, el millonario: puede ser bien alto y angosto (telefono; si falta, se usa el normal). De cuerpo entero y con los pies abajo: no se deforma, se agranda lo mismo a lo ancho que a lo alto. Los de una escena se agrandan igual, así que el más alto se ve más alto. |
| `tecnico_normal.png` | imagen | 64 × 128 | La historia: el técnico (explica el tutorial y arregla el índice). De cuerpo entero y con los pies abajo: no se deforma, se agranda lo mismo a lo ancho que a lo alto. Los de una escena se agrandan igual, así que el más alto se ve más alto. |
| `tecnico_contento.png` | imagen | 64 × 128 | La historia: el técnico (explica el tutorial y arregla el índice) (contento; si falta, se usa el normal). De cuerpo entero y con los pies abajo: no se deforma, se agranda lo mismo a lo ancho que a lo alto. Los de una escena se agrandan igual, así que el más alto se ve más alto. |
| `profesor_normal.png` | imagen | 64 × 128 | La historia: el profesor. De cuerpo entero y con los pies abajo: no se deforma, se agranda lo mismo a lo ancho que a lo alto. Los de una escena se agrandan igual, así que el más alto se ve más alto. |
| `jugador_normal.png` | imagen | 64 × 120 | La historia: el jugador. De cuerpo entero y con los pies abajo: no se deforma, se agranda lo mismo a lo ancho que a lo alto. Los de una escena se agrandan igual, así que el más alto se ve más alto. |
| `jugador_dormido.png` | imagen | 64 × 120 | La historia: el jugador (dormido; si falta, se usa el normal). De cuerpo entero y con los pies abajo: no se deforma, se agranda lo mismo a lo ancho que a lo alto. Los de una escena se agrandan igual, así que el más alto se ve más alto. |

**escenas/**

| Archivo | Cómo se usa | Tamaño sugerido | Qué es |
|---|---|---|---|
| `menu.png` | mosaico o escena | 320 × 180 | El menú inicial, los créditos y el balance. Pequeño, se repite; grande (más de 128 px de lado), es una escena que lo llena todo a cualquier tamaño de ventana. |
| `salon.png` | mosaico o escena | 320 × 180 | La historia: el salón de clase. Pequeño, se repite; grande (más de 128 px de lado), es una escena que lo llena todo a cualquier tamaño de ventana. |
| `pasillo.png` | mosaico o escena | 320 × 180 | La historia: el pasillo de la universidad. Pequeño, se repite; grande (más de 128 px de lado), es una escena que lo llena todo a cualquier tamaño de ventana. |
| `oficina.png` | mosaico o escena | 320 × 180 | La historia: la oficina de la aerolínea. Pequeño, se repite; grande (más de 128 px de lado), es una escena que lo llena todo a cualquier tamaño de ventana. |
| `aeropuerto.png` | mosaico o escena | 320 × 180 | La historia: el aeropuerto. Pequeño, se repite; grande (más de 128 px de lado), es una escena que lo llena todo a cualquier tamaño de ventana. |

**juego/**

| Archivo | Cómo se usa | Tamaño sugerido | Qué es |
|---|---|---|---|
| `titulo.png` | imagen | 240 × 80 | El título del menú inicial (se ve a 480 × 160). |
| `casilla.png` | marco en 9 trozos | 24 × 24 | Una casilla de guardado del menú inicial. |
| `dialogo.png` | marco en 9 trozos | 24 × 24 | El papel de los diálogos, del tutorial, de la pausa y del balance. |
| `nombre.png` | marco en 9 trozos | 12 × 12 | El letrero con el nombre del que habla. |
| `fondo.png` | mosaico o escena | 32 × 32 | Lo que se ve detrás de los puestos. Pequeño, se repite; grande (más de 128 px de lado), es una escena que lo llena todo a cualquier tamaño de ventana. |
| `cabecera.png` | mosaico o escena | 32 × 32 | La franja de arriba del juego. Pequeño, se repite; grande (más de 128 px de lado), es una escena que lo llena todo a cualquier tamaño de ventana. |
| `barra.png` | mosaico o escena | 32 × 32 | La barra de puestos. Pequeño, se repite; grande (más de 128 px de lado), es una escena que lo llena todo a cualquier tamaño de ventana. |
| `moneda.png` | imagen | 16 × 16 | La moneda de la caja. |
| `pantalla.png` | marco en 9 trozos | 24 × 24 | El marco del dibujo de cada puesto. |
| `mostrador.png` | marco en 9 trozos | 24 × 24 | El mostrador, a la derecha de cada puesto. |
| `cajon.png` | marco en 9 trozos | 24 × 24 | El cajón de los negativos. |
| `puesto.png` | marco en 9 trozos | 24 × 24 | La barra: el puesto que toca, chiquito (se está viendo otro). |
| `puesto_actual.png` | marco en 9 trozos | 24 × 24 | La barra: el puesto que toca, con su nombre. |
| `puesto_hecho.png` | marco en 9 trozos | 24 × 24 | La barra: un puesto ya hecho. |
| `puesto_bloqueado.png` | marco en 9 trozos | 24 × 24 | La barra: un puesto al que todavía no se llega. |
| `icono_indice.png` | imagen | 16 × 16 | El ícono del puesto, en la barra, en los negativos y en el balance. |
| `icono_rutas.png` | imagen | 16 × 16 | El ícono del puesto, en la barra, en los negativos y en el balance. |
| `icono_pista.png` | imagen | 16 × 16 | El ícono del puesto, en la barra, en los negativos y en el balance. |
| `icono_asientos.png` | imagen | 16 × 16 | El ícono del puesto, en la barra, en los negativos y en el balance. |
| `icono_migracion.png` | imagen | 16 × 16 | El ícono del puesto, en la barra, en los negativos y en el balance. |
| `icono_abordaje.png` | imagen | 16 × 16 | El ícono del puesto, en la barra, en los negativos y en el balance. |
| `icono_vuelo.png` | imagen | 16 × 16 | El ícono del puesto, en la barra, en los negativos y en el balance. |
| `icono_candado.png` | imagen | 16 × 16 | El juego: un puesto bloqueado. |
| `icono_chulo.png` | imagen | 16 × 16 | El juego: un puesto hecho. |
| `icono_pausa.png` | imagen | 16 × 16 | El juego: el botón de pausa. |
| `icono_negativos.png` | imagen | 16 × 16 | El juego: el botón de los negativos. |
| `icono_basura.png` | imagen | 16 × 16 | El juego: borrar una partida. |
| `icono_celular.png` | imagen | 16 × 16 | El juego: el celular que suena en la historia (se ve a 120 × 120). |

**historia/**

| Archivo | Cómo se usa | Tamaño sugerido | Qué es |
|---|---|---|---|
| `final.png` | marco en 9 trozos | 12 × 12 | El balance: un final que todavía no se alcanza (la raya de su color va encima). |

**destinos/**

| Archivo | Cómo se usa | Tamaño sugerido | Qué es |
|---|---|---|---|
| `mapa.png` | imagen | 720 × 360 | El mapa del mundo, de −180° a 180° de longitud y de 90° a −90° de latitud (proyección equirectangular). |
| `pais.png` | imagen | 16 × 16 | Un país en el mapa (el número de aeropuertos va encima). |
| `aeropuerto.png` | imagen | 16 × 16 | Un aeropuerto en el mapa (el código va encima). |
| `aeropuerto_elegido.png` | imagen | 16 × 16 | El aeropuerto al que va el vuelo. |

**indice/**

| Archivo | Cómo se usa | Tamaño sugerido | Qué es |
|---|---|---|---|
| `nodo.png` | imagen | 16 × 16 | Un destino del índice, equilibrado (el código va encima). |
| `nodo_rojo.png` | imagen | 16 × 16 | Un destino del índice, desequilibrado. |
| `nodo_camino.png` | imagen | 16 × 16 | Un destino del índice en el camino de una búsqueda. |
| `nodo_elegido.png` | imagen | 16 × 16 | En el índice, el destino del vuelo. |

**pista/**

| Archivo | Cómo se usa | Tamaño sugerido | Qué es |
|---|---|---|---|
| `lluvia.png` | mosaico | 16 × 16 | La lluvia sobre las franjas de la pista. |
| `barra.png` | marco en 9 trozos | 6 × 6 | Pista: la barra de una franja con cupo. |
| `barra_casi_llena.png` | marco en 9 trozos | 6 × 6 | Pista: la barra de una franja a la que le queda un cupo. |
| `barra_llena.png` | marco en 9 trozos | 6 × 6 | Pista: la barra de una franja llena. |
| `celda.png` | marco en 9 trozos | 6 × 6 | Pista: un nodo del árbol de segmentos (los de color usan las cajas). |

**asientos/**

| Archivo | Cómo se usa | Tamaño sugerido | Qué es |
|---|---|---|---|
| `lujo.png` | imagen | 16 × 16 | Un asiento de lujo, en el mapa y en la leyenda de la ficha; lleva encima su código en blanco. Que se distinga de los otros dos (sin sprite, cada clase tiene su color: este es azul). |
| `asistencia.png` | imagen | 16 × 16 | Un asiento de asistencia (sin sprite, naranja). |
| `economica.png` | imagen | 16 × 16 | Un asiento de económica (sin sprite, gris). |
| `fuselaje.png` | marco en 9 trozos | 24 × 24 | El fuselaje del avión, alrededor de los asientos (Asientos y Abordaje). |
| `portada_avion.png` | imagen | 60 × 21 | La portada de Asientos (antes de elegir modelo): el avión de perfil, mirando a la derecha. Va a su tamaño, con los píxeles del mismo tamaño que los de la escena; sube y baja solo. |
| `portada_avion_luces.png` | imagen | 60 × 21 | El mismo avión con las luces encendidas: se alterna con el anterior para que parpadeen. |
| `portada_nubes.png` | imagen | 64 × 24 | La portada de Asientos: el mar de nubes de abajo, que se repite a lo ancho y se corre (que el borde izquierdo empate con el derecho). |

**abordaje/**

| Archivo | Cómo se usa | Tamaño sugerido | Qué es |
|---|---|---|---|
| `asiento.png` | imagen | 16 × 16 | Abordaje: un asiento que espera a su pasajero. |
| `asiento_vacio.png` | imagen | 16 × 16 | Abordaje: un asiento en el que nadie viaja. |
| `asiento_ocupado.png` | imagen | 16 × 16 | Abordaje: un asiento con su pasajero ya sentado (el retrato va encima). |

**migracion/**

| Archivo | Cómo se usa | Tamaño sugerido | Qué es |
|---|---|---|---|
| `ventanilla.png` | marco en 9 trozos | 12 × 12 | Migración: la ventanilla, arriba de la mesa (el pasajero y lo que dice van encima). |
| `documento.png` | marco en 9 trozos | 12 × 12 | Migración: el pasaporte y el tiquete (el encabezado de color va encima). |
| `mesa.png` | marco en 9 trozos | 24 × 24 | Migración: la mesa del oficial, a todo lo ancho (los papeles, la maleta y los objetos van encima). |
| `maleta.png` | marco en 9 trozos | 24 × 24 | Migración: la maleta abierta sobre la mesa (la pila de lo que trae va adentro). |
| `bandeja.png` | marco en 9 trozos | 12 × 12 | Migración: el sitio de la mesa donde se ponen los objetos que se sacan (la pila va encima). |
| `objeto.png` | marco en 9 trozos | 12 × 12 | Migración: la casilla de un objeto ya visto, en la cuadrícula de la maleta o de la mesa (su dibujo y su nombre van encima). |
| `objeto_oculto.png` | marco en 9 trozos | 12 × 12 | Migración: la casilla de un objeto que todavía no se ha sacado de la maleta. |
| `casilla.png` | marco en 9 trozos | 12 × 12 | Migración: una casilla libre de la cuadrícula (2 × 5) de la maleta o de la mesa. |
| `globo.png` | marco en 9 trozos | 12 × 12 | Migración: el globo de lo que dice el pasajero. |
| `manual.png` | marco en 9 trozos | 12 × 12 | Migración: la hoja del manual del oficial, sobre la mesa. |
| `sello_aprobado.png` | imagen | 32 × 16 | Migración: el sello de aprobado. |
| `sello_rechazado.png` | imagen | 32 × 16 | Migración: el sello de rechazado. |

**vuelo/**

| Archivo | Cómo se usa | Tamaño sugerido | Qué es |
|---|---|---|---|
| `cielo.png` | imagen | 160 × 60 | Vuelo: el cielo (se estira hasta el horizonte). También es el cielo de la portada de Asientos. |
| `suelo.png` | imagen | 160 × 60 | Vuelo: la tierra (se estira del horizonte para abajo). |
| `nube.png` | imagen | 48 × 16 | Vuelo: una nube. También las nubes de la portada de Asientos, a su tamaño. |
| `cabina.png` | imagen | 320 × 180 | Vuelo: el marco de la cabina, encima de todo (con el centro transparente). |
| `tablero.png` | mosaico o escena | 32 × 32 | Vuelo: el fondo del tablero de abajo. Pequeño, se repite; grande (más de 128 px de lado), es una escena que lo llena todo a cualquier tamaño de ventana. |
| `flecha.png` | marco en 9 trozos | 12 × 12 | Vuelo: una flecha de maniobra apagada. |
| `flecha_activa.png` | marco en 9 trozos | 12 × 12 | Vuelo: una flecha de maniobra encendida (hay que esquivar). |

**obstaculos/**

| Archivo | Cómo se usa | Tamaño sugerido | Qué es |
|---|---|---|---|
| `aves.png` | imagen | 32 × 32 | Vuelo: «una bandada de aves», un obstáculo. |
| `tormenta.png` | imagen | 32 × 32 | Vuelo: «una tormenta», un obstáculo. |
| `turbulencia.png` | imagen | 32 × 32 | Vuelo: «turbulencia», un obstáculo. |
| `otro_avion.png` | imagen | 32 × 32 | Vuelo: «otro avión», un obstáculo. |
| `globo.png` | imagen | 32 × 32 | Vuelo: «un globo», un obstáculo. |

**objetos/**

| Archivo | Cómo se usa | Tamaño sugerido | Qué es |
|---|---|---|---|
| `ropa.png` | imagen | 32 × 32 | Migración: «ropa», un objeto permitido de las maletas. Se ve en su casilla, con el nombre debajo, agrandado a un múltiplo de su tamaño (también sirve de 16 × 16). |
| `zapatos.png` | imagen | 32 × 32 | Migración: «zapatos», un objeto permitido de las maletas. Se ve en su casilla, con el nombre debajo, agrandado a un múltiplo de su tamaño (también sirve de 16 × 16). |
| `cepillo_de_dientes.png` | imagen | 32 × 32 | Migración: «cepillo de dientes», un objeto permitido de las maletas. Se ve en su casilla, con el nombre debajo, agrandado a un múltiplo de su tamaño (también sirve de 16 × 16). |
| `libro.png` | imagen | 32 × 32 | Migración: «libro», un objeto permitido de las maletas. Se ve en su casilla, con el nombre debajo, agrandado a un múltiplo de su tamaño (también sirve de 16 × 16). |
| `cargador.png` | imagen | 32 × 32 | Migración: «cargador», un objeto permitido de las maletas. Se ve en su casilla, con el nombre debajo, agrandado a un múltiplo de su tamaño (también sirve de 16 × 16). |
| `portatil.png` | imagen | 32 × 32 | Migración: «portátil», un objeto permitido de las maletas. Se ve en su casilla, con el nombre debajo, agrandado a un múltiplo de su tamaño (también sirve de 16 × 16). |
| `sombrero_vueltiao.png` | imagen | 32 × 32 | Migración: «sombrero vueltiao», un objeto permitido de las maletas. Se ve en su casilla, con el nombre debajo, agrandado a un múltiplo de su tamaño (también sirve de 16 × 16). |
| `gafas_de_sol.png` | imagen | 32 × 32 | Migración: «gafas de sol», un objeto permitido de las maletas. Se ve en su casilla, con el nombre debajo, agrandado a un múltiplo de su tamaño (también sirve de 16 × 16). |
| `botella_de_agua_grande.png` | imagen | 32 × 32 | Migración: «botella de agua grande», un objeto prohibido leve de las maletas. Se ve en su casilla, con el nombre debajo, agrandado a un múltiplo de su tamaño (también sirve de 16 × 16). |
| `tijeras.png` | imagen | 32 × 32 | Migración: «tijeras», un objeto prohibido leve de las maletas. Se ve en su casilla, con el nombre debajo, agrandado a un múltiplo de su tamaño (también sirve de 16 × 16). |
| `encendedor.png` | imagen | 32 × 32 | Migración: «encendedor», un objeto prohibido leve de las maletas. Se ve en su casilla, con el nombre debajo, agrandado a un múltiplo de su tamaño (también sirve de 16 × 16). |
| `fruta_fresca.png` | imagen | 32 × 32 | Migración: «fruta fresca», un objeto prohibido leve de las maletas. Se ve en su casilla, con el nombre debajo, agrandado a un múltiplo de su tamaño (también sirve de 16 × 16). |
| `queso.png` | imagen | 32 × 32 | Migración: «queso», un objeto prohibido leve de las maletas. Se ve en su casilla, con el nombre debajo, agrandado a un múltiplo de su tamaño (también sirve de 16 × 16). |
| `vino.png` | imagen | 32 × 32 | Migración: «vino», un objeto prohibido leve de las maletas. Se ve en su casilla, con el nombre debajo, agrandado a un múltiplo de su tamaño (también sirve de 16 × 16). |
| `fuegos_artificiales.png` | imagen | 32 × 32 | Migración: «fuegos artificiales», un objeto prohibido grave de las maletas. Se ve en su casilla, con el nombre debajo, agrandado a un múltiplo de su tamaño (también sirve de 16 × 16). |
| `navaja_grande.png` | imagen | 32 × 32 | Migración: «navaja grande», un objeto prohibido grave de las maletas. Se ve en su casilla, con el nombre debajo, agrandado a un múltiplo de su tamaño (también sirve de 16 × 16). |
| `gas_pimienta.png` | imagen | 32 × 32 | Migración: «gas pimienta», un objeto prohibido grave de las maletas. Se ve en su casilla, con el nombre debajo, agrandado a un múltiplo de su tamaño (también sirve de 16 × 16). |
| `bengala.png` | imagen | 32 × 32 | Migración: «bengala», un objeto prohibido grave de las maletas. Se ve en su casilla, con el nombre debajo, agrandado a un múltiplo de su tamaño (también sirve de 16 × 16). |

**copiloto/**

| Archivo | Cómo se usa | Tamaño sugerido | Qué es |
|---|---|---|---|
| `copiloto_normal.png` | imagen | 32 × 32 | El copiloto callado (se ve a × 3). |
| `copiloto_habla.png` | imagen | 32 × 32 | El copiloto diciendo algo. |
| `copiloto_alerta.png` | imagen | 32 × 32 | El copiloto avisando de algo. |
| `copiloto_interviene.png` | imagen | 32 × 32 | El copiloto con el control del avión. |
