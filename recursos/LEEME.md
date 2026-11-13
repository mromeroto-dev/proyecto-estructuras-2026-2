# Recursos gráficos

Aquí va el arte del simulador. La aplicación funciona aunque esta carpeta esté vacía:
si falta un sprite se dibuja una caja en su lugar, y si falta la fuente se usa SansSerif.

```
recursos/
├── sprites/   pixel art en PNG (los retratos de los pasajeros, en sprites/pasajeros/; el copiloto, en sprites/copiloto/)
├── imagenes/  fotos e ilustraciones que no son pixel art (por ejemplo avion.png, de Hanna)
├── fuentes/   fuente principal (principal.ttf)
└── textos/    textos que se pueden cambiar sin tocar el código (copiloto.txt: lo que dice el copiloto;
               pasajeros.txt: lo que dicen los pasajeros en migración)
```

En el programa, la sección **Configuración** tiene una tarjeta, «Personalizar sin programar», con
todo lo que se puede cambiar aquí, dónde va cada archivo y cuántos hay ahora, y un botón para
abrir esta carpeta.

Las imágenes de `imagenes/` se cargan con `Recursos.cargarImagen("avion.png")` y se dibujan
suavizadas, a diferencia de los sprites.

## Sprites (`sprites/`)

- **Formato:** PNG con fondo transparente.
- **Tamaño base: 32 × 32 px** (`Tema.TAM_SPRITE`). Los que sean más grandes, como el avión
  o un mostrador, deben medir múltiplos de 32. Si el grupo decide otro tamaño, se cambia
  aquí y en `Tema`.
- **Una sola paleta para todos** (por ejemplo, una de lospec.com/palette-list). Si cada quien
  usa sus propios colores, no va a combinar.
- **Nombres:** en minúsculas, sin tildes ni espacios, con el módulo como prefijo:
  `pasajero.png`, `asiento_libre.png`, `asiento_ocupado.png`, `migracion_ventanilla.png`...
- **Animaciones:** un archivo por cuadro, numerado: `pasajero_caminar_1.png`, `pasajero_caminar_2.png`...
- **Programas:** Aseprite, LibreSprite (gratis) o Piskel (gratis, en el navegador).

En el código:

```java
// En el constructor del lienzo (una sola vez):
BufferedImage pasajero = Recursos.cargarSprite("pasajero");

// En dibujar(g2): a escala x2 (64 x 64 en pantalla)
dibujarSprite(g2, pasajero, x, y, 64, 64, "P", Tema.PRIMARIO);
```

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
| `copiloto_interviene.png` | cuando toma el control porque el capitán no esquivó |

- **Tamaño:** 32 × 32 px, con fondo transparente. En pantalla se ve a ×3 (96 px), dentro de un
  cuadro con las esquinas redondeadas: lo importante tiene que quedar lejos de las esquinas.
- **Encuadre:** de frente, cabeza y hombros, como los retratos de los pasajeros.
- **El aro lo pone el programa,** con un color por gesto (gris, azul, naranja o rojo).
- **Se pueden agregar de a poco.** Si falta el de un gesto, se usa `copiloto_normal.png`.

**Lo que dice.** Está en `textos/copiloto.txt`, que se edita con el bloc de notas y no hay que
recompilar: basta volver a abrir la aplicación. Cada sección (`[saludo]`, `[al azar]`,
`[aviso]`, `[interviene tarde]`...) es un momento del vuelo y cada renglón, una línea posible;
el juego elige una al azar. Las instrucciones y los comodines (`{destino}`, `{obstaculo}`,
`{litros}`...) están al principio del mismo archivo. Si el archivo falta, o una sección queda
vacía, se usan las líneas de respaldo de `simulacion/DialogosCopiloto`.

## Lo que dicen los pasajeros (`textos/pasajeros.txt`)

En la ventanilla de migración, cada pasajero dice algo al llegar y, a veces, reclama si se va y
dejó algo en la mesa. Se edita igual que el del copiloto (bloc de notas, UTF-8, sin recompilar):

- `[al llegar]`: una frase por renglón. Mejor que no digan el género de quien habla (nada de
  «estoy nervioso»), porque cualquiera le puede tocar a cualquier pasajero.
- `[reclamos]`: un reclamo por renglón; `{objeto}` se cambia por lo que quedó en la mesa.

Si el archivo falta, o una sección queda vacía, se usan las de respaldo de
`simulacion/FrasesPasajero`.

## Fuente (`fuentes/`)

- Si existe `fuentes/principal.ttf`, toda la aplicación la usa automáticamente.
- Opciones gratuitas con licencia libre (OFL): *Press Start 2P*, *Pixelify Sans*, *VT323*
  (en fonts.google.com). Al agregarla, incluyan también su archivo de licencia.
- Las fuentes pixeladas se ven bien solo en ciertos tamaños, múltiplos de su tamaño de
  diseño (*Press Start 2P*, por ejemplo, en 8, 16 o 24). Los tamaños se ajustan en `Tema`.

## Activar el estilo pixel

En `Tema.java`, `ESTILO_PIXEL = true` quita el suavizado de toda la interfaz para que los
bordes y los textos queden nítidos. Los sprites nunca se suavizan, sea cual sea el valor.
