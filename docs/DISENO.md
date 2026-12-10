# Diseño del simulador de aerolínea

El simulador sigue el recorrido de un pasajero por el aeropuerto. Cada etapa
es un módulo, y cada módulo usa una estructura de datos distinta de las vistas en clase.

```
  Destinos e índice   →       Rutas        →       Pista        →     Asientos      →  Control de migración  →  Abordaje            →  Vuelo
(árbol n-ario + AVL)   (grafo ponderado)    (árbol de segmentos)   (arreglo dinámico)      (cola + pila)       (cola con prioridad)   (cola circular)
```

La aerolínea se llama **奇迹祖国 Airlines** (`Simulador.AEROLINEA`). El programa arranca en el
**juego**, que encadena los módulos en cinco ciclos con historia, tutorial y partidas guardadas
(ver [El juego](#el-juego)), y desde su menú se pasa a la **vista de consola**, en la que cada
módulo funciona por su cuenta, con todos sus controles, y está la configuración.

## Módulos

| Módulo | Estructura | Lógica | Panel | Responsable |
|---|---|---|---|---|
| Destinos | `ArbolNario` | `simulacion/ModuloDestinos` | `gui/paneles/PanelDestinos` | mromeroto |
| Índice de destinos | `ArbolAVL` (hereda de `ArbolBinarioBusqueda`) | `simulacion/ModuloDestinos` | `gui/paneles/PanelIndice` | mromeroto |
| Rutas | `Grafo` (ponderado, con listas de adyacencia) | `simulacion/ModuloRutas` | `gui/paneles/PanelRutas` | mromeroto |
| Pista | `ArbolSegmentos` (de máximos) | `simulacion/ModuloPista` | `gui/paneles/PanelPista` | mromeroto |
| Asientos | `Matriz` (sobre `Arreglo`) | `simulacion/ModuloAsientos` | `gui/paneles/PanelAsientos` | HannaMesa |
| Control de migración | `Cola` + `Pila` | `simulacion/ModuloMigracion` | `gui/paneles/PanelMigracion` | mromeroto |
| Abordaje | `ColaPrioridad` | `simulacion/ModuloAbordaje` | `gui/paneles/PanelAbordaje` | mromeroto |
| Vuelo (minijuego) | `ColaCircular` | `simulacion/ModuloVuelo` | `gui/paneles/PanelVuelo` | mromeroto |

- **Destinos:** el catálogo es un **árbol n-ario** de tres niveles: la raíz es «Destinos»
  (`modelo/Catalogo`), sus hijos son los 13 países disponibles (`modelo/Pais`) y los hijos de cada país son sus
  aeropuertos (`modelo/Destino`), 27 en total: cada país tiene los que necesite (Colombia 5,
  Panamá 1). Se ve sobre un **mapa del mundo** (`gui/paneles/Mapa` tiene los contornos): cada
  país es un nodo con cuántos aeropuertos tiene; al hacer clic en uno, el mapa se acerca con zoom
  y aparecen sus aeropuertos colgando de él, y al hacer clic en un aeropuerto se ven sus datos
  (dónde está en el árbol, su distancia y cómo se llega en el grafo de rutas). A la derecha está
  el mismo árbol como lista con sangría. «Buscar destino» busca por el nombre de la ciudad, sin
  tildes ni mayúsculas, en el **índice** (ver el punto siguiente), que encuentra la ciudad en
  O(log n) en vez de recorrer todo el árbol n-ario. Destinos es el **catálogo**: aquí se agregan
  aeropuertos a un país y se borran (en la consola; las partidas del juego usan el catálogo de
  siempre), y el destino del vuelo se elige en **Rutas**. Un aeropuerto nuevo pide la distancia
  desde Bogotá o sus coordenadas (con ellas se calcula la distancia); no se aceptan Bogotá (de ahí
  salen los vuelos), un código repetido ni una distancia de más de media vuelta a la Tierra
  (20.040 km). Uno que se borra se lleva sus rutas, salvo que sin él el destino del vuelo se quede
  sin camino.
- **Índice de destinos:** es un **árbol AVL** por nombre de ciudad (`datos/ArbolAVL`). Es el mismo
  árbol binario de búsqueda de antes, pero al volver de la recursión de insertar y borrar cada
  nodo del camino recalcula su altura y, si quedó con factor de equilibrio 2 o −2, se arregla con
  una rotación simple o doble. Por eso los 27 destinos se cargan en orden alfabético (el peor caso
  de un ABB, que quedaría como una lista de altura 27) y el índice queda con altura 5. La sección
  **Índice** dibuja el árbol con cada nodo en la columna de su lugar en el orden alfabético y en
  la fila de su nivel, con su factor de equilibrio al lado (en rojo, los desequilibrados): como
  una rotación no cambia el inorden, al rotar los nodos solo suben o bajan. Una **cámara** decide
  qué parte se ve: cuando el índice se avería, primero se ve todo el árbol y luego se acerca a la
  rama dañada (con los nombres de las ciudades), y solo entonces se puede rotar; «Ver todo el
  índice» y «Acercar al problema» la mueven a mano. Se elige un nodo con un clic y se rota a la
  izquierda (sube su hijo derecho) o a la derecha (sube el izquierdo); la columna dice, en
  palabras, hacia dónde conviene rotar el nodo elegido (y si es un zigzag, que primero va su
  hijo). El **técnico** (`ArbolAVL.equilibrarUnPaso`) arregla de a una rotación lo que falte:
  busca el nodo desequilibrado más profundo y le aplica la rotación del AVL que toque, y cada paso
  se anima. La **avería** (`ModuloDestinos.averiarIndice`) vuelve a cargar una sola rama de 5 a 9
  destinos (un subárbol) con el equilibrio apagado y en un mal orden: en orden alfabético, al
  revés, en zigzag, saltando de punta a punta al azar o en desorden (`ModuloDestinos.Averia`). El
  resto del índice queda igual: se arma insertando en preorden, con los de la rama, que en el
  preorden van seguidos, en el mal orden. En el modo libre, «Desordenar una rama» la avería al azar.
- **Rutas:** un **grafo ponderado no dirigido** (`datos/Grafo`, con **listas de adyacencia**: los
  vértices en un `Arreglo` y, en la misma posición de otro, la `Lista` de las aristas que tocan a
  cada uno). Los vértices son Bogotá (`ModuloRutas.ORIGEN`, de donde salen todos los vuelos) y los
  aeropuertos del catálogo; las aristas son las **rutas directas** de la aerolínea (66, en
  `recursos/textos/rutas.txt`, que se edita sin tocar el código), y cada una **pesa sus horas de
  vuelo** a 850 km/h: las de Bogotá, con la distancia del catálogo; las demás, con la del círculo
  máximo entre los dos aeropuertos (`Destino.kmHasta`, con la fórmula del haversine). La **ruta**
  del vuelo (`modelo/Ruta`) es el camino más corto en horas de Bogotá al destino, con
  **Dijkstra** (`Grafo.dijkstra`): cada vuelta deja listo, de los que faltan, el de menor
  distancia (recorriendo el arreglo: O(V² + A); con un montículo sería O((V + A) log V)) y relaja
  sus aristas abiertas, y el camino se arma de atrás hacia adelante con los previos, en una `Pila`.
  Cada **escala** suma una hora en tierra (`Ruta.HORAS_DE_ESCALA`): Dijkstra la cuenta como un
  costo por cada vértice intermedio, así que entre dos caminos de casi las mismas horas gana el de
  menos escalas. Una ruta se puede **cerrar** (una tormenta, una huelga...): sigue en el grafo,
  pero los recorridos no pasan por ella y Dijkstra busca otro camino. Nunca se deja al destino del
  vuelo sin camino: antes de cerrar una ruta o de borrar un aeropuerto se revisa con un
  **recorrido en anchura** (BFS, con una `Cola`) que se siga llegando a él. En el juego,
  cada ciclo amanece con algunas rutas cerradas (de 1 a 4 por defecto, con su motivo), elegidas
  al azar entre las que usan los caminos más cortos desde Bogotá, y sin dejar a ningún aeropuerto
  sin camino; en el modo libre se cierran y abren con un clic en la ruta o con los botones. El
  mapa (`gui/paneles/LienzoRutas`) dibuja cada ruta como el arco de círculo máximo (en el mapa
  plano se ve curvo, por la forma de la Tierra), las cerradas en rojo con una ×, y la ruta del
  vuelo en naranja con las horas de cada tramo; se acerca con la rueda del mouse y se arrastra. Al
  elegir un destino se anima Dijkstra: los aeropuertos van quedando listos del más cercano al más
  lejano, con la arista por la que se llegó a cada uno, y a la derecha está la **tabla de
  Dijkstra** en ese orden (horas desde Bogotá y de dónde se llega). Un aeropuerto nuevo del
  catálogo se une con sus rutas del archivo o, si no tiene, con los tres más cercanos.
- **Pista:** el día de la pista de El Dorado, de 6:00 a 22:00 en **32 franjas de media hora**. En
  cada franja hay operaciones de otras aerolíneas (más en las horas pico y más cada ciclo) y la
  pista aguanta 6 por franja (3 si llueve). Se pide una hora de salida con un clic en la gráfica:
  si esa franja está llena, el avión sale en la primera que tenga cupo. Un **árbol de segmentos
  de máximos** (`datos/ArbolSegmentos`, guardado en un arreglo como el montículo: los hijos del
  nodo k están en 2k y 2k + 1) lleva los cupos libres de cada franja: si el máximo de un rango es
  0, el rango está lleno, y con eso se halla la primera franja con cupo bajando de la raíz, sin
  revisarlas una por una. La gráfica tiene una raya en cada hora, y debajo se dibuja el árbol
  alineado con las barras (cada nodo es una caja tan ancha como su rango), con lo que cubre cada
  fila a la izquierda: 16 h la raíz, 8 h, 4 h, 2 h, 1 h y media hora las hojas. Arrastrando sobre
  la gráfica se consulta un rango y se marcan los pocos nodos que lo cubren; «Quitar la marca»
  vuelve a mostrar el camino hasta la franja de salida. En el modo libre también se agregan y
  quitan vuelos, se hace llover y se despega.
- **Asientos:** mientras no se ha elegido avión, se ve una portada animada en pixel art
  (`gui/paneles/PortadaAsientos`: un avión que vuela sobre las nubes, dibujado en una imagen
  pequeña que se agranda sin suavizar). Se elige uno de cinco modelos de avión y con eso se arma su mapa de asientos,
  una matriz dinámica (filas x columnas, con un pasillo cada tres asientos). El avión se divide
  en zonas por rangos de filas: adelante clase de lujo, luego asistencia y el resto económica.
  Cada modelo viene ya con todas las filas que le caben (`ModeloAvion.filas`), y en «Filas por
  clase» se quitan con − o se pasan de una clase a otra (− en una y + en la otra), con el total de
  filas y de asientos debajo. Nunca hay más filas que las del modelo, y cada clase tiene además su
  máximo (`ModeloAvion.filasMaximas`): un tercio de las filas en lujo y un quinto en asistencia, así
  que no se puede llenar un avión de puestos de lujo. La matriz siempre crece o se achica por el final; lo que
  se corre es el límite de las zonas, así que la clase gana o pierde una fila y las otras quedan
  igual. Cada zona tiene el **precio de su tiquete**, y de él depende cuántos se venden (ver
  [Dinero y combustible](#dinero-y-combustible)). También se carga el **combustible**, que cuesta
  $3.500 el litro. Junto al avión, la ficha del vuelo muestra la ruta (con escalas, los códigos de
  sus paradas), los tiquetes vendidos por clase, el tanque (con lo mínimo a cargar: lo del avión solo más
  lo de cada pasajero) y las cuentas si viajan todos, con la
  base de cada costo (horas × costo por hora, litros × precio del litro, contando las recargas de
  las escalas). Con escalas, lo justo es lo del tramo más largo. La sobreventa quedó como idea para
  más adelante (ver [IDEAS.md](IDEAS.md)).
- **Migración:** los pasajeros hacen fila (cola, en orden de llegada), cada uno con el color de
  su prioridad (la misma del abordaje, aunque aquí no cambia el orden) y una frase al llegar a la
  ventanilla (de `recursos/textos/pasajeros.txt`, que se edita sin tocar el código; las lee
  `simulacion/FrasesPasajero`). El jugador, como oficial, revisa el pasaporte y, si hay maleta, la desempaca objeto
  por objeto (pila). Después aprueba o rechaza. La pantalla simula la mesa del oficial: los
  papeles y el manual a un lado, la maleta abierta en el medio y lo que se va sacando al otro. La
  maleta y la mesa son cuadrículas de 2 × 5 casillas que se llenan desde abajo (la cima es la de
  más arriba), con el dibujo de cada objeto grande y su nombre debajo. Los objetos de las maletas
  están en `recursos/textos/objetos.txt` (permitidos, leves y graves), que se edita sin tocar el
  código, y cada uno puede tener su sprite. Detalle en [MIGRACION.md](MIGRACION.md).
- **Abordaje:** se llena el avión elegido en Asientos con un pasajero por asiento, y el grupo
  de cada uno es la zona de su asiento. Después los pasajeros llegan a la sala en desorden (el
  orden se sortea y se guarda en una `Cola`), y cada uno entra a la `ColaPrioridad`, que tiene
  una cola por grupo. Suben por prioridad: primero asistencia, luego lujo y por último
  económica; dentro de cada grupo, en orden de llegada. Una `Matriz` guarda qué pasajero va en
  cada asiento. El lienzo dibuja la cola con prioridad junto al avión y anima cada llegada (el
  pasajero sube hasta su puesto) y cada abordaje (el del frente cruza la pasarela y camina
  hasta su asiento).
- **Vuelo (el minijuego):** el vuelo se ve desde la cabina en falso 3D y dura de 30 a 60 segundos,
  según la distancia de toda la ruta. Si la ruta tiene escalas, la barra de progreso las marca y,
  al llegar a cada una, el avión vuelve a llenar el tanque y el copiloto lo dice; la cuenta del
  combustible (y la del tramo que se puede vaciar) es la de la próxima parada. El **radar** detecta los obstáculos que vienen (por defecto aves, tormentas,
  turbulencia, otro avión y un globo; la lista, con cómo los nombra el copiloto, su sprite y qué tan
  seguido sale cada uno, está en `recursos/textos/obstaculos.txt`, que lee
  `simulacion/ObstaculosDelVuelo`) y los guarda en una **cola circular** de 6 casillas (`datos/ColaCircular`:
  un arreglo fijo en el que el frente y el final dan la vuelta): el primero que se detecta es el
  primero en llegar, así que sale por el frente, y el nuevo entra por el final, en una casilla que
  dejó libre otro. Si el radar está lleno, el siguiente no aparece hasta que pase el del frente. En
  el tablero, el radar se dibuja como un anillo con sus casillas, el frente y el final. Cada
  obstáculo viene por un carril y se esquiva con la **maniobra contraria** (si viene por la
  izquierda, girar a la derecha; de frente, subir), con las flechas del teclado, con A, W y D o
  con un clic. Solo se puede maniobrar cuando el del frente entra en la **distancia de reacción**:
  ahí se encienden las flechas y corre una barra con el tiempo que queda. Si se acaba, o la
  maniobra es la equivocada, **interviene el copiloto** y esquiva él, pero **cobra** por cada
  intervención (de $0,5 a $3 millones, según el ciclo). Maniobrar cuando no hay alerta es una
  **maniobra sin alerta** y **gasta combustible** (lo de 80 a 120 km de vuelo; así no sirve
  apretar las flechas a lo loco, y con varias se va la reserva); solo no cuenta en los 0,3 s
  después de resolver un obstáculo (`ModuloVuelo.GRACIA`), para no cobrar un doble clic, y dejar
  una tecla apretada es una sola maniobra. Si el tanque se vacía antes de llegar (se cargó de
  menos, o las maniobras sin alerta se lo comieron), el vuelo termina ahí con un **aterrizaje de
  emergencia** (`ModuloVuelo.isEmergencia`): el copiloto baja en el aeropuerto más cercano, lo que
  quedaba en el radar se descarta y un cartel en rojo dice a cuántos km de la próxima parada quedó
  y lo que cuesta. El combustible nunca baja de cero, ni se carga más de lo que le cabe al tanque
  (en el modo libre, sin avión elegido, despega el primero que llega). El tablero tiene además la barra de progreso, la del
  combustible con la reserva marcada, las alertas (obstáculo, radar lleno, reserva, sin
  combustible) y la cuenta de esquivados, intervenciones (con lo cobrado) y maniobras sin alerta. El
  **copiloto** tiene su retrato (cuatro sprites, uno por gesto; mientras no existan, se dibuja) y
  sus líneas de diálogo en `recursos/textos/copiloto.txt`, que se editan sin tocar el código (ver
  [recursos/LEEME.md](../recursos/LEEME.md)); las lee `simulacion/DialogosCopiloto`. El vuelo
  solo corre mientras se ve la sección: al salir de ella queda en pausa. `ModuloVuelo` no sabe de
  pantallas: avanza con el tiempo que le pasa el lienzo, y con la misma semilla salen los mismos
  obstáculos.
- **Grupos:** `modelo/Grupo` (asistencia, lujo y económica, con su prioridad) es la zona del
  asiento, el grupo de abordaje y la prioridad que muestra el tiquete en migración.
- **Retratos:** cada pasajero tiene una `modelo/Figura` (su `Sexo` y un número de 1 a 30), que
  coincide con el sexo de su nombre. `gui/Retratos` carga los sprites de
  `recursos/sprites/pasajeros/` y, mientras no existan, se dibuja el ícono de siempre.

## El juego

Está en `gui/juego/` y tiene el aspecto de un videojuego de atender puestos (como los de *Papa's*).
`Juego` muestra una pantalla a la vez y decide cuál sigue:

- **El menú inicial** (`PantallaMenu`): tres **casillas de guardado** (`simulacion/Partidas`), los
  créditos, la consola y salir. Una casilla vacía pide el nombre del jugador; una ocupada muestra por
  dónde va (ciclo, caja y aciertos) y se puede borrar.
- **Los diálogos** (`PantallaDialogo`): las escenas de `recursos/textos/historia.txt`
  (`simulacion/Guion`), con fondo, personajes de cuerpo entero y el texto que se escribe solo. La
  historia: en plena clase de Estructuras de Datos con el profe Jonatan, entre bostezo y bostezo, llama
  **Atigrardo**, un conocido millonario que compró una aerolínea y no sabe manejarla. Los personajes
  (`Personajes`) se apoyan en el piso y nunca se deforman: en una escena todos se agrandan lo mismo,
  así que el sprite de Atigrardo puede ser bien alto. Los fondos (`Escenarios`) y los personajes sin
  sprite se dibujan.
- **La partida** (`PantallaJuego`): arriba, la cabecera (`Cabecera`: pausa, negativos, el ciclo y la
  caja); en el medio, el puesto; y abajo, la línea de mensajes y la **barra de puestos**
  (`BarraPuestos`): el puesto en el que se está se ve grande y con su nombre, y los demás, chiquitos
  con su ícono. En gris y con candado, los que faltan; en verde, los hechos; y de su color, el que toca
  (late si se está viendo otro). Un puesto hecho se puede volver a mirar, pero no cambiar. A la derecha
  está el botón grande que confirma y pasa al siguiente.
- **El minimenú de negativos** (`CajonNegativos`): sale por la izquierda y lista, por puesto, lo malo
  que va pasando en el ciclo con lo que costó (`Historia.negativos`, `simulacion/Negativo`): el técnico,
  el desvío por las rutas cerradas (contra la ruta con todo abierto, `ModuloRutas.rutaSinCierres`), la
  hora floja y el retraso, las sillas sin vender, la mala prensa y el combustible de más, los errores de
  migración, los tiquetes devueltos, el copiloto, las maniobras sin alerta y cómo llegó. Al lado va
  cuántos lleva cada puesto en la partida, y abajo, los totales del ciclo y de la partida.
- **El balance** (`PantallaBalance`): las cuentas del ciclo, los negativos por puesto, lo que dice
  Atigrardo y el **árbol de la historia** (`ArbolHistoria`), con los ciclos y los finales.
- **El menú de pausa** (`MenuPausa`, también con Esc): continuar, reiniciar el ciclo, la apariencia y
  volver al menú. El vuelo, el abordaje y las llegadas de migración se detienen.
- **Los créditos** (`PantallaCreditos`): de `recursos/textos/creditos.txt`.

Cada puesto es una `Estacion`: el **mismo lienzo** de la consola (`LienzoIndice`, `LienzoRutas`...),
a casi toda la pantalla, y a la derecha el mostrador con los pocos controles que hacen falta. Abordaje
y Vuelo no tienen mostrador. El de la Pista no muestra el árbol de segmentos ni las consultas de
rangos, que solo están en la consola: la gráfica ocupa su lugar.

**El tutorial** es el primer ciclo, con la dificultad más suave: en cada puesto, **el técnico** (el mismo
que se puede llamar para equilibrar el índice) explica paso
por paso (`CapaTutorial`, con los textos de `recursos/textos/tutorial.txt`, donde también se elige quién
explica). Se oscurece todo menos lo
que se señala, con un aro que late y una flecha que salta; los pasos que esperan siguen cuando el
jugador hace lo que piden. Mientras explica, el juego está en pausa, y se puede saltar.

**Las partidas guardadas.** `simulacion/Partida` tiene su propio `Simulador` (los módulos de la
consola no se tocan) y, al empezar o retomarse, copia los ajustes de Configuración
(`AjustesGuardados.copiarDe`). Se guarda en `partidas/casillaN.txt` al empezar cada ciclo y al
terminarlo: lo que se guarda es un `ResumenCiclo` por ciclo terminado (destino, ganancia, aciertos,
negativos por puesto y si hubo emergencia), la semilla, el primer día y el avión. Al retomarla se
empieza otra vez el ciclo que seguía, **con los mismos eventos**: el azar de cada ciclo sale de la
semilla de la partida y del número del ciclo (`Historia.continuar`), así que no sirve salir para que
toquen otros. La carpeta está en `.gitignore`.

**El tamaño.** El juego está pensado para 1300 × 780. En una ventana más grande se amplía entero
(`componentes/Zoom`): se acomoda como si la pantalla fuera más chica y se dibuja ampliado, y los
eventos del mouse se pasan al componente que se ve debajo.

### Los cinco ciclos

Cinco ciclos seguidos (`simulacion/Historia`), cada uno con su vuelo (`simulacion/Jornada`) y siete
puestos. Los números de dificultad que siguen (la rama del índice y el técnico, la lluvia y el
tráfico, la muestra, el vuelo) son los de por defecto: se ajustan en **Configuración** (ver
[Configuración](#configuración)).

0. **Índice:** «anoche reinstalaron el sistema» y una rama del índice de destinos se cargó con el
   equilibrio automático apagado y en un mal orden: en el ciclo 1 (el tutorial), 3 destinos en orden
   alfabético (basta una rotación); en el 2, de 5 a 7 en orden alfabético o al revés (bastan rotaciones
   simples); en el 3, de 5 a 7 en zigzag, y en el 4 y el 5, de 6 a 9 en zigzag, saltando o en desorden
   (hacen falta rotaciones dobles). No se puede elegir el destino hasta que el índice vuelva a
   estar equilibrado. Rotar a mano es gratis; el **técnico** cobra por cada nivel de altura que le
   sobre al índice cuando se le llama (altura actual − 5): $2,5 millones el nivel en el ciclo 1, $5 en
   el 2 y el 3 y $10 en los dos últimos. Lo que ya se rotó a mano se ahorra.
1. **Rutas:** se elige a dónde va el vuelo en el mapa (con un clic en el aeropuerto,
   o buscándolo por su nombre), y la ruta es la más corta en horas desde Bogotá (Dijkstra). El
   ciclo amanece con rutas cerradas (1, 2, 3, 3 y 4, cada una con su
   motivo: una tormenta, una huelga de controladores...), elegidas entre las que usan los caminos
   más cortos, así que a algunos destinos hay que llegar con escalas o por más kilómetros. Nunca
   queda un destino sin camino. Al confirmarlo, los precios quedan en los de referencia de ese
   destino (el precio depende de a dónde se va, no de por dónde).
2. **Pista:** se elige la hora de salida. En las horas pico se venden más tiquetes (hasta un 15 %
   más), pero la pista está más llena y, si la franja no tiene cupo, el avión espera en tierra. El
   pronóstico avisa si puede llover: en el ciclo 1 no llueve; en el 2 y el 3, un 40 y un 50 % durante
   hora y media por la tarde; en el 4, un 60 % durante dos horas, y en el 5, un 70 % a cualquier hora.
3. **Asientos:** se elige el avión (modelo y cuántas de sus filas van en cada clase), el precio de cada clase y el
   combustible, y se confirma. No se puede confirmar un avión que no llega con los tiquetes
   vendidos (por ejemplo, el 737 a Madrid; con escalas cuenta el tramo más largo), uno sin
   combustible ni uno con precios a los que no se vende ni un tiquete. Desde ahí hasta el final del
   abordaje, nada de esto se puede cambiar.
4. **Migración:** llega a la fila una **muestra** de los que compraron: el 4, 5, 7, 8 y 10 % en cada
   ciclo. Se reparte entre las zonas en proporción a lo vendido (método del
   mayor residuo), con al menos un pasajero por zona. Cada pasajero trae su asiento (sale en el
   tiquete) y un tiquete de la clase de su zona. Al abrir el puesto llegan solos, de a uno, mientras se
   va atendiendo.
5. **Abordaje:** lo que se decidió con la muestra se extiende a todo el vuelo: si se aprobó a 9 de
   10, viaja el 90 % de los que compraron (redondeado), sin mirar la clase. Los aprobados van en sus
   asientos y el resto de los que viajan en asientos vendidos al azar, de cualquier clase (así,
   rechazar al único de lujo de la muestra no deja vacía la clase de lujo). Los asientos de los
   rechazados y los no vendidos quedan vacíos. El avión se llena con ese **manifiesto**
   (`ModuloAbordaje.llenarAvion(asientos, manifiesto)`). Aquí no hay que pulsar nada: al abrir el
   puesto, los pasajeros llegan a la sala y suben por prioridad solos, en unos 13 segundos sea
   cual sea el avión, y «Saltar el abordaje» lo termina de una vez si no se quiere esperar. Cuando
   suben todos, el avión **despega**: si el pronóstico lo dice, llueve, y sale en la primera franja
   con cupo desde la hora pedida (`ModuloPista.despegar`).
6. **Vuelo:** el minijuego, con el avión, la ruta, los pasajeros y el combustible del ciclo.
   Cada ciclo es más difícil (`ModuloVuelo.Dificultad.porDefecto`; se ajusta en `ConfiguracionVuelo`):

   | | Ciclo 1 | Ciclo 2 | Ciclo 3 | Ciclo 4 | Ciclo 5 |
   |---|---|---|---|---|---|
   | Tiempo para reaccionar | 2,0 s | 1,6 s | 1,3 s | 1,1 s | 0,9 s |
   | Entre un obstáculo y otro | 3,6 a 5,2 s | 3,2 a 4,8 s | 2,7 a 3,8 s | 2,2 a 3,2 s | 1,7 a 2,6 s |
   | Se ve venir desde | 5,0 s antes | 4,5 s | 4,1 s | 3,8 s | 3,5 s |
   | El copiloto avisa | siempre | 90 % | 60 % | 45 % | 30 % |
   | El copiloto cobra por intervención | $500.000 | $1.000.000 | $1.500.000 | $2.000.000 | $3.000.000 |
   | Maniobra sin alerta | 60 km de combustible | 80 km | 100 km | 110 km | 120 km |

   El intervalo más corto siempre es mayor que
   la ventana más la gracia, así que nunca hay dos obstáculos en reacción a la vez. «Dejar al
   copiloto» termina el vuelo de una vez: él esquiva todo lo que falta y cobra cada obstáculo. Al
   aterrizar se vuelven a hacer las cuentas del combustible con lo que gastaron las maniobras sin
   alerta (`Jornada.aterrizar`): con unas tres a cinco (menos en cada ciclo) se va la reserva, y
   con más el tanque se vacía antes de llegar (aterrizaje de emergencia). Lo que cobró el copiloto
   se resta en el balance.
7. **Balance:** el dinero del ciclo, cómo llegó el vuelo con su combustible, los aciertos, la
   ocupación, los negativos por puesto y el árbol de la historia.

Después del quinto ciclo viene el **final**, que elige un árbol de decisión (`simulacion/ArbolFinales`,
guardado en un `ArbolNario` con dos hijos por pregunta). Mira, en este orden: si la sospecha de la DIAN
llegó al 100 %, el de la DIAN; con los favores que pide Atigrardo, el del socio; con menos del 60 % de
aciertos en migración, el despido; con los libros en rojo, la quiebra; con 85 % o más y más plata que al
empezar, la gerencia; y si no, el ascenso (85 % o más) o seguir en el puesto. La consola lo dibuja en
**Historia**.

### Copilotos, encargos, la DIAN, logros y aviones desbloqueables

- **Copilotos** (`simulacion/Copilotos`, `DialogosCopiloto`): cada ciclo se contrata uno distinto
  (Mayari, Don Luis, Juan Pablo, CoPilot-IA y el profe Jonatan), con su habilidad y sus diálogos.
- **Encargos** (`simulacion/Encargos`, `Encargo`): entre los pasajeros de migración vienen los de
  Atigrardo, que piden pasar con algo prohibido. Cada favor paga, pero sube la sospecha de la DIAN
  (`Encargos.LIMITE` = 100). La DIAN aparece de vez en cuando a interrogar (`Interrogatorio`), y lo
  que se responde sube o baja la sospecha. Los de los encargos y la DIAN se ven como siluetas negras.
- **Logros** (`simulacion/Logro`, `VigiaLogros`): 53, que se ganan jugando; se guardan en el progreso
  (`simulacion/Progreso`), que comparten las tres casillas.
- **Aviones desbloqueables** (`simulacion/Flota`): el final de la DIAN desbloquea el **Gulfstream G650ER**,
  el del socio el A350-900, la gerencia el A380-800 y el ascenso el 777-300ER. El jet
  (`ModeloAvion.privado()`) tiene 8 puestos, todos de lujo, vuela 1,25 veces más rápido (menos
  combustible y menos tiempo de vuelo), su precio de referencia es 4 veces el normal y en migración se
  revisa a todos sus pasajeros (la muestra de uno solo representaría a todo el avión). Trae su propia
  portada animada en Asientos.

## Dinero y combustible

Todas las cuentas están en `simulacion/Economia`, para ajustarlas en un solo lugar. Son
aproximadas, en pesos colombianos, y sirven para el juego.

- **Precio de referencia** (lo que la gente espera pagar): económica, 120.000 más 400 por
  kilómetro; lujo, 3,5 veces eso; asistencia, lo mismo que económica.
- **Venta:** al precio de referencia se vende el 75 % de la zona. Cada vez que el precio sube la
  mitad de la referencia se vende un 25 % menos, y al bajar, más (entre el 0 % y el 100 %: a dos
  veces y media la referencia ya no compra nadie). Los dos números se ajustan en Configuración
  (`ConfiguracionVentas`, de `ModuloAsientos`), pero nadie paga más del triple de la referencia
  (`Economia.TOPE_DE_PRECIO`), se configure como se configure. Antes había un piso del 10 %, y con
  el precio máximo ($60 millones) un vuelo a Medellín vendía 17 tiquetes y dejaba más de $1.000
  millones.
- **Hora de salida:** lo vendido se multiplica por el factor de la hora (`Economia.factorHorario`):
  1,15 de 7 a 9 y a las 18 (un 15 % más), 1 a las 10 y a las 16, 0,85 a las 13 (sin pasar del 100 %
  de la zona). Cuánto pesa la hora también se ajusta (`ConfiguracionPista.getEfectoHora`: con 0 %
  todas las horas venden igual). La hora se pide en la Pista (`ModuloAsientos.setFactorDemanda`,
  que conecta `Historia`).
- **Mala prensa:** si un ciclo termina en aterrizaje de emergencia, en el siguiente lo vendido
  se multiplica además por 0,8 (`Economia.MALA_PRENSA`, un 20 % menos; `Historia.factorConfianza`,
  conectado con `ModuloAsientos.setFactorConfianza`). Asientos lo muestra junto a los tiquetes.
- **Combustible:** cada modelo gasta unos litros por kilómetro vacío (`ModeloAvion.consumo`) y
  con todos los puestos que le caben ocupados gasta un 25 % más: cada pasajero suma lo mismo
  (`Economia.litrosPorPasajero`), así que **lo mínimo a cargar depende de cuántos compraron**. Vender
  menos (subiendo precios o quitando filas) baja lo mínimo, y vender más lo sube: si al cambiar un
  precio o una fila lo cargado deja de alcanzar, el puesto avisa. Antes se contaba la proporción de
  sillas ocupadas de las que había puestas, y quitar puestos no cambiaba nada. Hay que llegar con la
  reserva de media hora de vuelo. Lo que cabe en
  el tanque define el alcance: los de un pasillo no llegan a Europa. «Cargar lo justo» carga lo
  necesario si viajan todos los que compraron.
- **Escalas** (`modelo/Ruta`): en cada una el avión vuelve a llenar el tanque con lo que se cargó
  en Bogotá (la recarga, lo que gastó el tramo, también se paga), así que lo justo es lo del
  **tramo más largo** con su reserva, y un avión que no llega directo puede llegar por una ruta de
  tramos cortos. Cada escala es una hora en tierra, que cuesta la mitad de una hora de vuelo del
  avión (`Economia.costoEscala`, como el retraso). Las horas de operación son las de todos los
  tramos. El combustible se revisa tramo por tramo (`Jornada.calcularVuelo`): si en uno no
  alcanza, el avión no llega a la parada siguiente.
- **Dinero del ciclo:**
  - **Tiquetes:** solo pagan los que viajan; a los rechazados se les devuelve.
  - **Combustible:** todo lo que se cargó, aunque sobre, más lo que se recargó en las escalas, a
    $3.500 el litro (`Economia.PRECIO_LITRO`).
  - **Operación:** tripulación, mantenimiento y tasas, por hora de vuelo (`ModeloAvion.costoHora`),
    más el tiempo en tierra de cada escala.
  - **Multas de migración:** por cada uno de la muestra que no debía pasar, dos tiquetes suyos por
    cada pasajero que representa en el vuelo; por cada error de procedimiento, 300.000.
  - **Llegada:** si gastó parte de la reserva, una multa; si el tanque se vació antes de llegar,
    aterrizaje de emergencia (lo fijo más lo que se le paga a cada pasajero) y mala prensa en el
    ciclo siguiente. Lo gastado nunca pasa de lo cargado: el balance dice a cuántos km bajó y
    cuántos litros faltaban.
  - **Espera en la pista:** cada minuto de retraso cuesta la mitad de un minuto de vuelo del avión
    y, desde la hora, a cada pasajero se le dan 150.000 de compensación (`Economia.costoRetraso`).
  - **Técnico del índice:** lo que cobró, si se le llamó (`Economia.costoTecnicoConTarifa`).
  - **El copiloto:** cobra cada intervención, de $0,5 a $3 millones según el ciclo.
  - **Maniobras sin alerta:** no se cobran aparte, pero gastan combustible (lo de 60 a 120 km
    cada una, según el ciclo): si se comen la reserva o no alcanza, se paga en la llegada.
- **Caja:** la aerolínea empieza con 300 millones y cada ciclo le suma lo que ganó o perdió.

Cada ciclo vacía la migración (`ModuloMigracion.reiniciar`, con la fecha un día después) y el
abordaje (`ModuloAbordaje.vaciar`), arma un día nuevo en la pista (`ModuloPista.nuevoDia`, con
más tráfico cada ciclo) y cierra sus rutas (`ModuloRutas.cerrarAlAzar`). Cada cosa tiene su propio
`Random`, sembrado al empezar el ciclo.

**El árbol de la historia** (`gui/juego/ArbolHistoria`, en el balance) se dibuja con los datos de
`Historia` (`JORNADAS` y los valores de `Historia.Final`, cada uno con su mínimo de aciertos), así
que al agregar ciclos o finales cambia solo. Marca el camino: lo jugado en verde y, con borde
punteado, el final al que va el jugador.

## La consola

`gui/Consola`: el menú de la izquierda con las secciones y, abajo, «Menú del juego» para volver. Cada
sección es un `PanelModulo` (encabezado, columna de controles, lienzo y línea de mensajes) con el
módulo completo: aquí se agregan y se borran aeropuertos, se desordena el índice, se cierran rutas a
mano, se cambia el tráfico... Nada de esto toca las partidas del juego. **Inicio**
(`gui/paneles/LienzoInicio`) es una infografía animada de las ocho secciones (dos filas de cuatro
tarjetas; la de Rutas corre Dijkstra con el `Grafo` de verdad, cierra la ruta directa y lo vuelve a
correr).

## Configuración

La sección **Configuración** (`gui/paneles/PanelConfiguracion`) tiene dos tarjetas, lado a lado
si caben y si no, una debajo de la otra:

- **La dificultad.** Cada módulo tiene su clase de configuración, con los valores por defecto,
  `restaurar()` y métodos `cambiar...` que ajustan el valor para que tenga sentido y devuelven el
  que quedó. Lo que cambia de un ciclo a otro se elige con un selector de ciclo
  (`gui/componentes/Selector`). Cada módulo dice desde cuándo aplica; las partidas del juego toman
  los ajustes al empezar o al retomarse.

  | Módulo | Clase (de quién es) | Qué se ajusta | Desde cuándo |
  |---|---|---|---|
  | Migración | `ConfiguracionMigracion` (`ModuloMigracion`) | problemas del pasaporte, la maleta y sus objetos, los reclamos | los pasajeros que lleguen después |
  | Los ciclos del juego | `ConfiguracionHistoria` (`Historia`) | por ciclo: la muestra de migración; cuántas rutas amanecen cerradas (de 0 a 10); la rama averiada del índice (mínimo y máximo de destinos) y lo que cobra el técnico | el próximo ciclo |
  | Venta de tiquetes | `ConfiguracionVentas` (`ModuloAsientos`) | cuánto se vende al precio de referencia y cuánto cae cada vez que sube la mitad; el peso de la hora de salida (`ConfiguracionPista`) | enseguida |
  | Pista | `ConfiguracionPista` (`ModuloPista`) | por ciclo: el tráfico de las demás aerolíneas y la lluvia (probabilidad, entre qué horas puede empezar y cuánto dura) | el próximo día de la pista |
  | Vuelo | `ConfiguracionVuelo` (`ModuloVuelo`) | por ciclo: todo lo de la tabla de la etapa Vuelo | el próximo despegue |

  Los ajustes se guardan al cerrar el programa y se cargan al abrirlo (`simulacion/AjustesGuardados`,
  que llama `Main`), en `ajustes-guardados.txt`: un renglón «clave = valor» por ajuste. Ese archivo
  es de cada quien y está en `.gitignore`; si se borra, todo vuelve a los valores por defecto.
- **Personalizar sin programar.** Qué archivos de `recursos/` se pueden cambiar, la ruta completa
  de esa carpeta en el computador (`Recursos.carpeta()`), la ruta de cada archivo o carpeta dentro de
  ella, qué son y cuántos hay ahora (se vuelven a contar cada vez que se abre la sección): los
  diálogos de la historia (`textos/historia.txt`), el tutorial y los créditos (`textos/tutorial.txt` y
  `creditos.txt`), los personajes y los escenarios del juego, las líneas del
  copiloto (`textos/copiloto.txt`), las frases de los pasajeros (`textos/pasajeros.txt`), los
  objetos de las maletas (`textos/objetos.txt`), los obstáculos del vuelo (`textos/obstaculos.txt`),
  las rutas directas y los motivos de cierre (`textos/rutas.txt`), los retratos de los pasajeros y del copiloto, la
  portada de Asientos, la letra, los sprites de la interfaz
  y `apariencia.txt` (ver [Apariencia y pixel art](#apariencia-y-pixel-art)). Tiene botones para
  abrir la carpeta, exportar las plantillas de los sprites y volver a cargarlos. Los textos los lee
  `simulacion/ArchivoDeTextos` (secciones entre corchetes y una línea por renglón), y si falta un
  archivo se usan los de respaldo del código.

## Apariencia y pixel art

Toda la interfaz se puede pasar a pixel art sin tocar el código (los detalles y la lista de
archivos están en [recursos/LEEME.md](../recursos/LEEME.md#la-interfaz-en-pixel-art)):

- **`gui/Sprites`** tiene el catálogo de todo lo que se puede reemplazar (150 elementos con los
  `objetos.txt` y `obstaculos.txt` de ahora: el juego con sus personajes, escenarios, puestos e
  íconos, botones, menú e íconos, fondos, tarjetas, barras, cajas
  por color, nodos, asientos (uno por clase, que también va en la leyenda de la ficha), el fuselaje,
  la portada de Asientos, el mapa, la mesa de migración con sus casillas y un dibujo por cada objeto
  de las maletas, la pista, la historia, el vuelo con un dibujo por cada obstáculo y el copiloto),
  cada uno con su tamaño sugerido.
  Los dibuja de cuatro maneras: como imagen estirada, como marco en nueve trozos (las esquinas fijas
  y el resto estirado, para tamaños variables), en mosaico o como **fondo** (`Sprites.fondo`, para
  los de las pantallas, el menú, los lienzos y el tablero del vuelo). Un fondo se mide por el
  tamaño real del dibujo (`Sprites.real`: si el PNG se exportó agrandado, con cada píxel hecho un
  cuadrito de 2 × 2, 6 × 6..., lo reduce); hasta 128 px de lado se repite en mosaico, y más
  grande es una escena que cubre el área: se agranda al menor múltiplo entero de píxeles de
  pantalla que la cubra (contando la escala de Windows), centrada y recortada, así que sirve para
  cualquier tamaño de ventana. En los lienzos cubre la parte visible y no se mueve al desplazar
  (`PanelModulo` redibuja toda la vista). Si el PNG no está, el que dibuja usa su respaldo (lo de
  siempre). Lee cada archivo una vez, y «Volver a cargar» los vuelve a leer.
- **Los componentes** usan sus sprites: `BotonRedondeado` (con estados), `BotonMenu` (con ícono
  por sección), `Deslizador`, `Selector`, `Fondo` (paneles con fondo en mosaico o escena), `BordeSprite`
  (el borde de las tarjetas) y `BarraDesplazamiento` (las barras de toda la ventana, que
  `VentanaPrincipal` registra en Swing junto con los colores de los mensajes emergentes).
  `PanelLienzo` los usa en el fondo de los dibujos, `dibujarCaja` (una caja por color de `Tema`),
  `dibujarNodo` y `dibujarAvatar`.
- **`Tema`** lee `recursos/apariencia.txt` al abrir el programa: el estilo (pixel o suave), la
  escala de los marcos y mosaicos, el **velo**, el tamaño de las letras y cada color. La letra de los títulos
  puede ser otra (`fuentes/titulos.ttf`). El velo (`Tema.VELO`, 75 % por defecto) es una capa del
  color PANEL que va sobre el fondo de los dibujos (`ui/fondo_lienzo`) y detrás del título y de la
  línea de mensajes de cada pantalla (`Encabezado` y `LineaMensaje`, sobre `ui/fondo`): así el texto oscuro se lee aunque el fondo sea oscuro.
  Con 0 el fondo se ve tal cual.
- **Las dos apariencias.** En Configuración, arriba a la derecha, se elige entre **Pixel art** y
  **Clásica** (`Tema.setPixelArt`). En la clásica, `Sprites.de` no da los sprites de la interfaz
  (todo se dibuja con su respaldo) y el dibujo va suavizado; el arte de contenido (`personajes/`,
  `copiloto/`, `objetos/`, `obstaculos/` y los retratos de `Retratos`) se sigue usando. Cambia enseguida (se
  repintan las ventanas) y se guarda con los demás ajustes (`apariencia.pixelArt`, que `Main`
  registra en `AjustesGuardados`).
- **El arte en el repositorio:** los dibujos de los objetos de las maletas y los primeros 10 retratos
  de los pasajeros. Los sprites de prueba (dibujos de programador para probar el catálogo) no se
  suben.

## Estructuras de datos (`src/estructuras/datos/`)

| Estructura | Estado | La implementa |
|---|---|---|
| `Arreglo` | ✅ lista (traducción del código de clase) | — |
| `Lista` | ✅ lista (traducción del código de clase) | — |
| `Matriz` | ✅ lista (un `Arreglo` de `Arreglo`) | módulo de asientos |
| `Pila` | ✅ lista (sobre `Lista`) | módulo de migración |
| `Cola` | ✅ lista (sobre `Lista`) | módulo de migración |
| `ColaPrioridad` | ✅ lista (una `Cola` por nivel de prioridad: encolar O(1), desencolar O(k)) | módulo de abordaje |
| `ColaCircular` | ✅ lista (un arreglo fijo con el frente y el final que dan la vuelta: encolar y desencolar O(1), sin pedir memoria) | radar del vuelo |
| `ArbolNario` | ✅ lista (cada nodo con un `Arreglo` de hijos; agregar, borrar con su subárbol, camino, niveles y recorridos) | módulo de destinos (el catálogo) |
| `ArbolBinarioBusqueda` | ✅ lista (nodos con dos hijos y su altura; insertar, buscar y borrar en O(h); cuatro recorridos; factor de equilibrio) | la base del AVL |
| `ArbolAVL` | ✅ lista (el ABB, equilibrando al volver de la recursión con rotaciones simples y dobles; se puede apagar el equilibrio, rotar a mano y equilibrar de a un paso) | índice de destinos |
| `ArbolSegmentos` | ✅ lista (en un arreglo, como el montículo; con la operación que se quiera: suma, máximo o mínimo; consultar un rango y cambiar un valor en O(log n); primera posición que cumple algo) | pista (el de máximos) |
| `Grafo` | ✅ lista (no dirigido y ponderado, con listas de adyacencia; agregar y borrar vértices y aristas, cerrar y abrir aristas, vecinos y grado; recorrido en anchura con una `Cola`; Dijkstra en O(V² + A), con un costo opcional por parada, y el camino armado con una `Pila`) | rutas |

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
   (`dibujarSprite`, `dibujarCaja`...). Cada cosa que tenga forma propia (un objeto, un botón, un
   fondo) se dibuja con su sprite si existe (`Sprites.imagen`, `marco`, `mosaico` o `fondo`, que devuelven
   false si no hay PNG) y, si no, con el dibujo de siempre; su ranura va en el catálogo de
   `Sprites` (ver [Apariencia y pixel art](#apariencia-y-pixel-art)).
5. **Para agregar botones,** en un panel de la consola se usan `agregarTitulo` y `agregarBoton` de
   `PanelModulo`; en un puesto del juego, `titulo`, `boton` y `contador` de `Estacion`.
6. **Los ajustes de cada módulo** (probabilidades, cantidades...) van en la sección
   **Configuración** (`PanelConfiguracion`), con su clase `Configuracion...` en `simulacion/`
   (ver [Configuración](#configuración)): las de migración, los ciclos, las ventas, la pista y el
   vuelo sirven de ejemplo.

## Ideas para más adelante

Están en [IDEAS.md](IDEAS.md).
