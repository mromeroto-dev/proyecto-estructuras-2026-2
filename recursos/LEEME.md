# Recursos gráficos

Aquí va el arte del simulador. La aplicación funciona aunque esta carpeta esté vacía:
si falta un sprite se dibuja una caja en su lugar, y si falta la fuente se usa SansSerif.

```
recursos/
├── sprites/   pixel art en PNG (los retratos de los pasajeros, en sprites/pasajeros/)
├── imagenes/  fotos e ilustraciones que no son pixel art (por ejemplo avion.png, de Hanna)
└── fuentes/   fuente principal (principal.ttf)
```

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

## Fuente (`fuentes/`)

- Si existe `fuentes/principal.ttf`, toda la aplicación la usa automáticamente.
- Opciones gratuitas con licencia libre (OFL): *Press Start 2P*, *Pixelify Sans*, *VT323*
  (en fonts.google.com). Al agregarla, incluyan también su archivo de licencia.
- Las fuentes pixeladas se ven bien solo en ciertos tamaños, múltiplos de su tamaño de
  diseño (*Press Start 2P*, por ejemplo, en 8, 16 o 24). Los tamaños se ajustan en `Tema`.

## Activar el estilo pixel

En `Tema.java`, `ESTILO_PIXEL = true` quita el suavizado de toda la interfaz para que los
bordes y los textos queden nítidos. Los sprites nunca se suavizan, sea cual sea el valor.
