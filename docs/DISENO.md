# Diseño del simulador de aerolínea

El simulador sigue el recorrido de un pasajero por el aeropuerto. Cada etapa
es un módulo, y cada módulo usa una estructura de datos distinta de las vistas en clase.

```
     Destinos      →     Asientos       →  Control de migración  →  Abordaje
  (árbol n-ario)     (arreglo dinámico)        (cola + pila)        (cola con prioridad)
```

La aerolínea se llama **奇迹祖国 Airlines** (`Simulador.AEROLINEA`). Hay dos formas de usar el
simulador: el **modo libre**, en el que cada sección funciona por su cuenta, y el **modo
historia**, que encadena los módulos (ver [Modo historia](#modo-historia)).

## Módulos

| Módulo | Estructura | Lógica | Panel | Responsable |
|---|---|---|---|---|
| Destinos | `ArbolNario` (y un `ArbolBinarioBusqueda` como índice) | `simulacion/ModuloDestinos` | `gui/paneles/PanelDestinos` | mromeroto |
| Asientos | `Matriz` (sobre `Arreglo`) | `simulacion/ModuloAsientos` | `gui/paneles/PanelAsientos` | HannaMesa |
| Control de migración | `Cola` + `Pila` | `simulacion/ModuloMigracion` | `gui/paneles/PanelMigracion` | mromeroto |
| Abordaje | `ColaPrioridad` | `simulacion/ModuloAbordaje` | `gui/paneles/PanelAbordaje` | mromeroto |

- **Destinos:** el catálogo es un **árbol n-ario** de tres niveles: la raíz es el mundo
  (`modelo/Mundo`), sus hijos son 13 países (`modelo/Pais`) y los hijos de cada país son sus
  aeropuertos (`modelo/Destino`), 27 en total: cada país tiene los que necesite (Colombia 5,
  Panamá 1). Se ve sobre un **mapa del mundo** (`gui/paneles/Mapa` tiene los contornos): cada
  país es un nodo con cuántos aeropuertos tiene; al hacer clic en uno, el mapa se acerca con zoom
  y aparecen sus aeropuertos colgando de él, y al hacer clic en un aeropuerto, ese es el destino
  del vuelo. A la derecha está el mismo árbol como lista con sangría. «Buscar destino» busca por
  el nombre de la ciudad, sin tildes ni mayúsculas, en un **índice**: un árbol binario de
  búsqueda (insertado por medianas, así que queda equilibrado, con altura 5), que encuentra la
  ciudad en O(log n) en vez de recorrer todo el árbol n-ario. En el modo libre también se
  agregan aeropuertos a un país y se borran.
- **Asientos:** se elige uno de cinco modelos de avión y con eso se arma su mapa de asientos,
  una matriz dinámica (filas x columnas, con un pasillo cada tres asientos). El avión se divide
  en zonas por rangos de filas: adelante clase de lujo, luego asistencia y el resto económica.
  Cada modelo trae sus filas por defecto, y en «Filas por clase» se cambian con − y +, con el
  total de filas y de asientos debajo. La matriz siempre crece o se achica por el final; lo que
  se corre es el límite de las zonas, así que la clase gana o pierde una fila y las otras quedan
  igual. Cada zona tiene el **precio de su tiquete**, y de él depende cuántos se venden (ver
  [Dinero y combustible](#dinero-y-combustible)). También se carga el **combustible**, que cuesta
  $3.500 el litro. Junto al avión, la ficha del vuelo muestra los tiquetes vendidos por clase, el
  tanque y las cuentas si viajan todos, con la base de cada costo (horas × costo por hora, litros
  × precio del litro). La sobreventa quedó como idea para más adelante (ver [IDEAS.md](IDEAS.md)).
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
cinco etapas. La sección **Historia** (`gui/paneles/PanelHistoria`) muestra la etapa actual, qué
hay que hacer, el balance y la caja de la aerolínea, y el menú marca con un punto la sección
donde sigue la jornada. Para no tener que ir al menú, cada sección tiene arriba, en naranja y
solo en el modo historia, el botón que lleva a la siguiente etapa
(`PanelModulo.agregarBotonHistoria`): «Elegir y seguir» en Destinos, «Confirmar y seguir» en
Asientos, «Pasar a abordaje» en Migración, «Ver el balance» en Abordaje y «Siguiente jornada» en
Historia. Los botones que en la historia sobran se esconden mientras se juega
(`PanelModulo.soloEnModoLibre`): agregar y borrar aeropuertos en Destinos, las llegadas de
Migración y todos los de Abordaje.

1. **Destino:** se elige a dónde va el vuelo en el mapa (un país y luego su aeropuerto) o se busca
   por su nombre. Al confirmarlo, los precios quedan en los de referencia de ese destino.
2. **Asientos:** se elige el avión (modelo, filas y zonas), el precio de cada clase y el
   combustible, y se confirma. No se puede confirmar un avión que no llega con los tiquetes
   vendidos (por ejemplo, el 737 a Madrid) ni uno sin combustible. Desde ahí hasta el final del
   abordaje, nada de esto se puede cambiar.
3. **Migración:** llega a la fila una **muestra** de los que compraron: el 5 % en la jornada 1, el
   7 % en la 2 y el 10 % en la 3. Se reparte entre las zonas en proporción a lo vendido (método del
   mayor residuo), con al menos un pasajero por zona. Cada pasajero trae su asiento (sale en el
   tiquete) y un tiquete de la clase de su zona. Al abrir la sección llegan solos, de a uno; si se
   llama al siguiente antes, los que faltan llegan de una vez.
4. **Abordaje:** lo que se decidió con la muestra se extiende a todo el vuelo: si se aprobó a 9 de
   10, viaja el 90 % de los que compraron (redondeado), sin mirar la clase. Los aprobados van en sus
   asientos y el resto de los que viajan en asientos vendidos al azar, de cualquier clase (así,
   rechazar al único de lujo de la muestra no deja vacía la clase de lujo). Los asientos de los
   rechazados y los no vendidos quedan vacíos. El avión se llena con ese **manifiesto**
   (`ModuloAbordaje.llenarAvion(asientos, manifiesto)`). Aquí no hay que pulsar nada: al abrir la
   sección, los pasajeros llegan a la sala y suben por prioridad solos, en unos 13 segundos sea
   cual sea el avión, y «Ver el balance» lo termina de una vez si no se quiere esperar.
5. **Balance:** por zona, cuántos asientos hay, cuántos se vendieron, cuántos pasaron por
   migración, cuántos se aprobaron, cuántos viajan y cuántos asientos van vacíos; el dinero de la
   jornada y cómo llegó el vuelo con su combustible.

Después de la tercera jornada viene el **final**. Por ahora depende solo del porcentaje de
aciertos en migración (85 % o más: ascenso; del 60 % al 84 %: sigues en tu puesto; menos del
60 %: despido). Cuando lleguen los eventos, contará también el dinero.

## Dinero y combustible

Todas las cuentas están en `simulacion/Economia`, para ajustarlas en un solo lugar. Son
aproximadas, en pesos colombianos, y sirven para el juego.

- **Precio de referencia** (lo que la gente espera pagar): económica, 120.000 más 400 por
  kilómetro; lujo, 3,5 veces eso; asistencia, lo mismo que económica.
- **Venta:** al precio de referencia se vende el 75 % de la zona. Cada vez que el precio sube la
  mitad de la referencia se vende un 25 % menos, y al bajar, más (entre el 10 % y el 100 %).
- **Combustible:** cada modelo gasta unos litros por kilómetro vacío (`ModeloAvion.consumo`) y
  lleno gasta un 25 % más. Hay que llegar con la reserva de media hora de vuelo. Lo que cabe en
  el tanque define el alcance: los de un pasillo no llegan a Europa. «Cargar lo justo» carga lo
  necesario si viajan todos los que compraron.
- **Dinero de la jornada:**
  - **Tiquetes:** solo pagan los que viajan; a los rechazados se les devuelve.
  - **Combustible:** todo lo que se cargó, aunque sobre, a $3.500 el litro (`Economia.PRECIO_LITRO`).
  - **Operación:** tripulación, mantenimiento y tasas, por hora de vuelo (`ModeloAvion.costoHora`).
  - **Multas de migración:** por cada uno de la muestra que no debía pasar, dos tiquetes suyos por
    cada pasajero que representa en el vuelo; por cada error de procedimiento, 300.000.
  - **Llegada:** si gastó parte de la reserva, una multa; si no alcanzó, aterrizaje de emergencia
    (lo fijo más lo que se le paga a cada pasajero).
- **Caja:** la aerolínea empieza con 300 millones y cada jornada le suma lo que ganó o perdió.

Cada jornada vacía la migración (`ModuloMigracion.reiniciar`, con la fecha un día después) y el
abordaje (`ModuloAbordaje.vaciar`). Las demás secciones siguen funcionando igual en el modo libre.

**El árbol de la historia** está en la pantalla de **Inicio** (`gui/paneles/LienzoInicio`), debajo de
la infografía animada de los cuatro módulos. Se dibuja con los datos de `Historia` (`JORNADAS`,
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
| `ArbolNario` | ✅ lista (cada nodo con un `Arreglo` de hijos; agregar, borrar con su subárbol, camino, niveles y recorridos) | módulo de destinos (el catálogo) |
| `ArbolBinarioBusqueda` | ✅ lista (nodos con dos hijos; insertar, buscar y borrar en O(h); cuatro recorridos) | módulo de destinos (el índice por nombre) |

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
