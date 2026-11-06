# Diseño del simulador de aerolínea

El simulador sigue el recorrido de un pasajero por el aeropuerto. Cada etapa
es un módulo, y cada módulo usa una estructura de datos distinta de las vistas en clase.

```
     Asientos       →  Control de migración  →  Abordaje
(arreglo dinámico)        (cola + pila)        (cola con prioridad)
```

La aerolínea se llama **奇迹祖国 Airlines** (`Simulador.AEROLINEA`). Hay dos formas de usar el
simulador: el **modo libre**, en el que cada sección funciona por su cuenta, y el **modo
historia**, que encadena los módulos (ver [Modo historia](#modo-historia)).

## Módulos

| Módulo | Estructura | Lógica | Panel | Responsable |
|---|---|---|---|---|
| Asientos | `Matriz` (sobre `Arreglo`) | `simulacion/ModuloAsientos` | `gui/paneles/PanelAsientos` | HannaMesa |
| Control de migración | `Cola` + `Pila` | `simulacion/ModuloMigracion` | `gui/paneles/PanelMigracion` | mromeroto |
| Abordaje | `ColaPrioridad` | `simulacion/ModuloAbordaje` | `gui/paneles/PanelAbordaje` | mromeroto |

- **Asientos:** se elige uno de cinco modelos de avión y con eso se arma su mapa de asientos,
  una matriz dinámica (filas x columnas, con un pasillo cada tres asientos). Se le pueden
  agregar o quitar filas, y se calcula el valor de vender todos los tiquetes a un precio dado.
  El avión se divide en zonas por rangos de filas: adelante clase de lujo, luego asistencia y el
  resto económica. Cada modelo trae sus rangos por defecto y se cambian con los botones − y +.
  La sobreventa quedó como idea para más adelante (ver [IDEAS.md](IDEAS.md)).
- **Migración:** los pasajeros hacen fila (cola, en orden de llegada), cada uno con el color de
  su prioridad (la misma del abordaje, aunque aquí no cambia el orden) y una frase al llegar a la
  ventanilla. El jugador, como oficial, revisa el pasaporte y, si hay maleta, la desempaca objeto
  por objeto (pila). Después aprueba o rechaza. Detalle en [MIGRACION.md](MIGRACION.md).
- **Abordaje:** se llena el avión elegido en Asientos con un pasajero por asiento, y el grupo
  de cada uno es la zona de su asiento. Después los pasajeros llegan a la sala en desorden (el
  orden se sortea y se guarda en una `Cola`), y cada uno entra a la `ColaPrioridad`, que tiene
  una cola por grupo. Suben por prioridad: primero asistencia, luego lujo y por último
  económica; dentro de cada grupo, en orden de llegada. Una `Matriz` guarda qué pasajero va en
  cada asiento. El lienzo dibuja la cola con prioridad junto al avión y anima cada llegada (el
  pasajero sube hasta su puesto) y cada abordaje (el del frente cruza la pasarela y camina
  hasta su asiento).
- **Grupos:** `modelo/Grupo` (asistencia, lujo y económica, con su prioridad) es la zona del
  asiento, el grupo de abordaje y la prioridad que muestra el tiquete en migración.
- **Retratos:** cada pasajero tiene una `modelo/Figura` (su `Sexo` y un número de 1 a 30), que
  coincide con el sexo de su nombre. `gui/Retratos` carga los sprites de
  `recursos/sprites/pasajeros/` y, mientras no existan, se dibuja el ícono de siempre.

## Modo historia

Tres jornadas seguidas (`simulacion/Historia`), cada una con su vuelo (`simulacion/Jornada`) y
cuatro etapas. La sección **Historia** (`gui/paneles/PanelHistoria`) muestra la etapa actual, qué
hay que hacer y el balance, y el menú marca con un punto la sección donde sigue la jornada. Para
no tener que ir al menú, cada sección tiene arriba, en naranja y solo en el modo historia, el
botón que lleva a la siguiente etapa (`PanelModulo.agregarBotonHistoria`): «Confirmar y seguir»
en Asientos, «Pasar a abordaje» en Migración, «Ver el balance» en Abordaje y «Siguiente jornada»
en Historia. Los botones que en la historia sobran se esconden mientras se juega
(`PanelModulo.soloEnModoLibre`): la venta de Asientos, las llegadas de Migración y todos los de
Abordaje.

1. **Asientos:** se elige el avión (modelo, filas y zonas) y se confirma. Desde ahí hasta el
   final del abordaje, el avión no se puede cambiar.
2. **Migración:** llega a la fila una **muestra** de los pasajeros del avión: el 5 % de los
   asientos en la jornada 1, el 7 % en la 2 y el 10 % en la 3. Se reparte entre las zonas en
   proporción a sus asientos (método del mayor residuo), con al menos un pasajero por zona. Cada
   pasajero trae su asiento (sale en el tiquete) y un tiquete de la clase de su zona. Al abrir la
   sección llegan solos, de a uno; si se llama al siguiente antes, los que faltan llegan de una vez.
3. **Abordaje:** lo que se decidió con la muestra se extiende a toda su zona: si en económica se
   aprobó a 9 de 10, viaja el 90 % de los asientos de económica (redondeado). Los aprobados van
   en sus asientos, el resto de los que viajan en asientos libres al azar, y los asientos de los
   rechazados quedan vacíos. El avión se llena con ese **manifiesto**
   (`ModuloAbordaje.llenarAvion(asientos, manifiesto)`). Aquí no hay que pulsar nada: al abrir la
   sección, los pasajeros llegan a la sala y suben por prioridad solos, en unos 13 segundos sea
   cual sea el avión, y «Ver el balance» lo termina de una vez si no se quiere esperar.
4. **Balance:** por zona, cuántos asientos hay, cuántos pasaron por migración, cuántos se
   aprobaron y rechazaron, cuántos viajan y cuántos asientos van vacíos, más los aciertos del día.

Después de la tercera jornada viene el **final**. Por ahora depende solo del porcentaje de
aciertos en migración (85 % o más: ascenso; del 60 % al 84 %: sigues en tu puesto; menos del
60 %: despido).
Cuando lleguen el dinero, el combustible y los eventos, contarán también.

Cada jornada vacía la migración (`ModuloMigracion.reiniciar`, con la fecha un día después) y el
abordaje (`ModuloAbordaje.vaciar`). Las demás secciones siguen funcionando igual en el modo libre.

**El árbol de la historia** está en la pantalla de **Inicio** (`gui/paneles/LienzoInicio`), debajo de
la infografía animada de los tres módulos. Se dibuja con los datos de `Historia` (`JORNADAS`,
`porcentajeMuestra(k)` y los valores de `Historia.Final`, cada uno con su mínimo de aciertos), así
que al agregar jornadas o finales el árbol cambia solo. Mientras se juega marca el camino: lo
jugado en verde, la jornada actual en azul y, con borde punteado, el final al que va el jugador.

## Estructuras de datos (`src/estructuras/datos/`)

| Estructura | Estado | La implementa |
|---|---|---|
| `Arreglo` | ✅ lista (traducción del código de clase) | — |
| `Lista` | ✅ lista (traducción del código de clase) | — |
| `Matriz` | ✅ lista (un `Arreglo` de `Arreglo`) | módulo de asientos |
| `Pila` | ✅ lista (sobre `Lista`) | módulo de migración |
| `Cola` | ✅ lista (sobre `Lista`) | módulo de migración |
| `ColaPrioridad` | ✅ lista (una `Cola` por nivel de prioridad: encolar O(1), desencolar O(k)) | módulo de abordaje |

Los métodos pendientes lanzan `UnsupportedOperationException`. Al usarlos desde la GUI
sale abajo el mensaje "Pendiente de implementar: Clase.metodo", y así se sabe qué falta.

## Reglas del proyecto

1. **Nada de colecciones de `java.util`** (`ArrayList`, `LinkedList`, `Stack`, `Queue`,
   `PriorityQueue`, ...). Usamos nuestras estructuras de `datos/`, como en clase.
2. **La GUI llama a los módulos, nunca al revés.** `datos/`, `modelo/` y `simulacion/`
   no importan nada de Swing.
3. **Cada quien en sus archivos:** su estructura, su módulo y su panel. Si hay que cambiar
   algo compartido (`modelo/`, `Simulador`, `Tema`, `componentes/`), se avisa al grupo.
4. **Para dibujar,** se crea una subclase de `PanelLienzo` y se sobrescribe `dibujar(g2)`.
   `LienzoInicio` tiene un ejemplo, con animaciones que dependen solo del reloj. Los colores y
   las fuentes salen siempre de `Tema`, y el dibujo se hace con los métodos de `PanelLienzo`
   (`dibujarSprite`, `dibujarCaja`...).
   Así, cuando pasemos a pixel art, el cambio se hace en un solo lugar
   (ver [recursos/LEEME.md](../recursos/LEEME.md)).
5. **Para agregar botones a un panel,** se usan `agregarTitulo` y `agregarBoton` de `PanelModulo`.
6. **Los ajustes de cada módulo** (probabilidades, cantidades...) van en la sección
   **Configuración** (`PanelConfiguracion`), que ya tiene las de migración y abordaje como ejemplo.

## Ideas para más adelante

Están en [IDEAS.md](IDEAS.md).
