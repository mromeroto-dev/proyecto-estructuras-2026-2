# Diseño del simulador de aerolínea

El simulador sigue el recorrido de un pasajero por el aeropuerto. Cada etapa
es un módulo, y cada módulo usa una estructura de datos distinta de las vistas en clase.

```
  Destinos e índice   →       Rutas        →       Pista        →     Asientos      →  Control de migración  →  Abordaje            →  Vuelo
(árbol n-ario + AVL)   (grafo ponderado)    (árbol de segmentos)   (arreglo dinámico)      (cola + pila)       (cola con prioridad)   (cola circular)
```

La aerolínea se llama **奇迹祖国 Airlines** (`Simulador.AEROLINEA`). Hay dos formas de usar el
simulador: el **modo libre**, en el que cada sección funciona por su cuenta, y el **modo
historia**, que encadena los módulos (ver [Modo historia](#modo-historia)).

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
  aeropuertos a un país y se borran (en el modo historia, solo mientras se elige el destino de la
  jornada), y el destino del vuelo se elige en **Rutas**. Un aeropuerto nuevo pide la distancia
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
  **recorrido en anchura** (BFS, con una `Cola`) que se siga llegando a él. En el modo historia,
  cada jornada amanece con algunas rutas cerradas (2, 3 y 4 por defecto, con su motivo), elegidas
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
  cada franja hay operaciones de otras aerolíneas (más en las horas pico y más cada jornada) y la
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
  Cada modelo trae sus filas por defecto, y en «Filas por clase» se cambian con − y +, con el
  total de filas y de asientos debajo. La matriz siempre crece o se achica por el final; lo que
  se corre es el límite de las zonas, así que la clase gana o pierde una fila y las otras quedan
  igual. Cada zona tiene el **precio de su tiquete**, y de él depende cuántos se venden (ver
  [Dinero y combustible](#dinero-y-combustible)). También se carga el **combustible**, que cuesta
  $3.500 el litro. Junto al avión, la ficha del vuelo muestra la ruta (con escalas, los códigos de
  sus paradas), los tiquetes vendidos por clase, el tanque y las cuentas si viajan todos, con la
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
  intervención (de $1 a $3 millones, según la jornada). Maniobrar cuando no hay alerta es una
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

## Modo historia

Tres jornadas seguidas (`simulacion/Historia`), cada una con su vuelo (`simulacion/Jornada`) y
siete etapas (ocho desde la segunda jornada). La sección **Historia** (`gui/paneles/PanelHistoria`)
muestra la etapa actual, qué hay que hacer, el balance y la caja de la aerolínea, y el menú marca
con un punto la sección donde sigue la jornada. Para no tener que ir al menú, cada sección tiene
arriba, en naranja y solo en el modo historia, el botón que lleva a la siguiente etapa
(`PanelModulo.agregarBotonHistoria`): «Llamar al técnico» y «Seguir a Destinos» en Índice,
«Ir a Rutas» en Destinos, «Elegir y seguir» en Rutas, «Confirmar y seguir» en Pista y en Asientos, «Pasar a abordaje» en
Migración, «Despegar» en Abordaje, «Dejar al copiloto» y «Ver el balance» en Vuelo y «Siguiente jornada»
en Historia. Los botones que en la
historia sobran se esconden mientras se juega (`PanelModulo.soloEnModoLibre`): volver a cargar el
índice y el técnico gratis en Índice, cerrar y abrir rutas a mano en Rutas, el tráfico de la
Pista, las llegadas de Migración, todos los de Abordaje y el vuelo libre de Vuelo. Agregar y
borrar aeropuertos en Destinos se puede solo mientras se elige el destino (`Historia.catalogoBloqueado`).

Los números de dificultad que siguen (la rama del índice y el técnico, la lluvia y el tráfico, la
muestra, el vuelo) son los de por defecto: se ajustan en **Configuración** (ver
[Configuración](#configuración)).

0. **Índice** (solo en la segunda y la tercera jornada): «anoche reinstalaron el sistema» y una
   rama del índice de destinos se cargó con el equilibrio automático apagado y en un mal orden: en
   la jornada 2, de 5 a 7 destinos en orden alfabético o al revés (bastan rotaciones simples); en
   la 3, de 6 a 9 en zigzag, saltando o en desorden (más difícil: hacen falta rotaciones dobles).
   Quedan unos 5 a 7 nodos en rojo. No se puede elegir el destino hasta que el índice vuelva a
   estar equilibrado. Rotar a mano es gratis; el **técnico** cobra por cada nivel de altura que le
   sobre al índice cuando se le llama (altura actual − 5, a $5 millones el nivel, y el doble en la
   jornada 3), así que lo que ya se rotó a mano se ahorra.
1. **Destino:** se elige a dónde va el vuelo en el mapa de **Rutas** (con un clic en el aeropuerto,
   o buscándolo por su nombre), y la ruta es la más corta en horas desde Bogotá (Dijkstra). La
   jornada amanece con rutas cerradas (2 en la jornada 1, 3 en la 2 y 4 en la 3, cada una con su
   motivo: una tormenta, una huelga de controladores...), elegidas entre las que usan los caminos
   más cortos, así que a algunos destinos hay que llegar con escalas o por más kilómetros. Nunca
   queda un destino sin camino. Al confirmarlo, los precios quedan en los de referencia de ese
   destino (el precio depende de a dónde se va, no de por dónde).
2. **Pista:** se elige la hora de salida. En las horas pico se venden más tiquetes (hasta un 15 %
   más), pero la pista está más llena y, si la franja no tiene cupo, el avión espera en tierra. El
   pronóstico avisa si puede llover: en la jornada 2, un 50 % durante hora y media por la tarde; en
   la 3, un 70 % durante dos horas a cualquier hora.
3. **Asientos:** se elige el avión (modelo, filas y zonas), el precio de cada clase y el
   combustible, y se confirma. No se puede confirmar un avión que no llega con los tiquetes
   vendidos (por ejemplo, el 737 a Madrid; con escalas cuenta el tramo más largo), uno sin
   combustible ni uno con precios a los que no se vende ni un tiquete. Desde ahí hasta el final del
   abordaje, nada de esto se puede cambiar.
4. **Migración:** llega a la fila una **muestra** de los que compraron: el 5 % en la jornada 1, el
   7 % en la 2 y el 10 % en la 3. Se reparte entre las zonas en proporción a lo vendido (método del
   mayor residuo), con al menos un pasajero por zona. Cada pasajero trae su asiento (sale en el
   tiquete) y un tiquete de la clase de su zona. Al abrir la sección llegan solos, de a uno; si se
   llama al siguiente antes, los que faltan llegan de una vez.
5. **Abordaje:** lo que se decidió con la muestra se extiende a todo el vuelo: si se aprobó a 9 de
   10, viaja el 90 % de los que compraron (redondeado), sin mirar la clase. Los aprobados van en sus
   asientos y el resto de los que viajan en asientos vendidos al azar, de cualquier clase (así,
   rechazar al único de lujo de la muestra no deja vacía la clase de lujo). Los asientos de los
   rechazados y los no vendidos quedan vacíos. El avión se llena con ese **manifiesto**
   (`ModuloAbordaje.llenarAvion(asientos, manifiesto)`). Aquí no hay que pulsar nada: al abrir la
   sección, los pasajeros llegan a la sala y suben por prioridad solos, en unos 13 segundos sea
   cual sea el avión, y «Despegar» lo termina de una vez si no se quiere esperar. Cuando
   suben todos, el avión **despega**: si el pronóstico lo dice, llueve, y sale en la primera franja
   con cupo desde la hora pedida (`ModuloPista.despegar`).
6. **Vuelo:** el minijuego, con el avión, la ruta, los pasajeros y el combustible de la jornada.
   Cada jornada es más difícil (`ModuloVuelo.Dificultad.porDefecto`; se ajusta en `ConfiguracionVuelo`):

   | | Jornada 1 | Jornada 2 | Jornada 3 |
   |---|---|---|---|
   | Tiempo para reaccionar | 1,6 s | 1,2 s | 0,9 s |
   | Entre un obstáculo y otro | 3,2 a 4,8 s | 2,5 a 3,6 s | 1,7 a 2,6 s |
   | Se ve venir desde | 4,5 s antes | 4,0 s | 3,5 s |
   | El copiloto avisa | siempre | 60 % | 30 % |
   | El copiloto cobra por intervención | $1.000.000 | $2.000.000 | $3.000.000 |
   | Maniobra sin alerta | 80 km de combustible | 100 km | 120 km |

   Con un vuelo a Miami salen, en promedio, 7, 9 y 13 obstáculos. El intervalo más corto siempre es mayor que
   la ventana más la gracia, así que nunca hay dos obstáculos en reacción a la vez. «Dejar al
   copiloto» termina el vuelo de una vez: él esquiva todo lo que falta y cobra cada obstáculo. Al
   aterrizar se vuelven a hacer las cuentas del combustible con lo que gastaron las maniobras sin
   alerta (`Jornada.aterrizar`): con unas tres a cinco (menos en cada jornada) se va la reserva, y
   con más el tanque se vacía antes de llegar (aterrizaje de emergencia). Lo que cobró el copiloto
   se resta en el balance.
7. **Balance:** por zona, cuántos asientos hay, cuántos se vendieron, cuántos pasaron por
   migración, cuántos se aprobaron, cuántos viajan y cuántos asientos van vacíos; el dinero de la
   jornada, cómo llegó el vuelo con su combustible, a qué hora salió y cómo se arregló el índice.

Después de la tercera jornada viene el **final**. Por ahora depende solo del porcentaje de
aciertos en migración (85 % o más: ascenso; del 60 % al 84 %: sigues en tu puesto; menos del
60 %: despido). Cuando lleguen los eventos, contará también el dinero.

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
- **Mala prensa:** si una jornada termina en aterrizaje de emergencia, en la siguiente lo vendido
  se multiplica además por 0,8 (`Economia.MALA_PRENSA`, un 20 % menos; `Historia.factorConfianza`,
  conectado con `ModuloAsientos.setFactorConfianza`). Asientos lo muestra junto a los tiquetes.
- **Combustible:** cada modelo gasta unos litros por kilómetro vacío (`ModeloAvion.consumo`) y
  lleno gasta un 25 % más. Hay que llegar con la reserva de media hora de vuelo. Lo que cabe en
  el tanque define el alcance: los de un pasillo no llegan a Europa. «Cargar lo justo» carga lo
  necesario si viajan todos los que compraron.
- **Escalas** (`modelo/Ruta`): en cada una el avión vuelve a llenar el tanque con lo que se cargó
  en Bogotá (la recarga, lo que gastó el tramo, también se paga), así que lo justo es lo del
  **tramo más largo** con su reserva, y un avión que no llega directo puede llegar por una ruta de
  tramos cortos. Cada escala es una hora en tierra, que cuesta la mitad de una hora de vuelo del
  avión (`Economia.costoEscala`, como el retraso). Las horas de operación son las de todos los
  tramos. El combustible se revisa tramo por tramo (`Jornada.calcularVuelo`): si en uno no
  alcanza, el avión no llega a la parada siguiente.
- **Dinero de la jornada:**
  - **Tiquetes:** solo pagan los que viajan; a los rechazados se les devuelve.
  - **Combustible:** todo lo que se cargó, aunque sobre, más lo que se recargó en las escalas, a
    $3.500 el litro (`Economia.PRECIO_LITRO`).
  - **Operación:** tripulación, mantenimiento y tasas, por hora de vuelo (`ModeloAvion.costoHora`),
    más el tiempo en tierra de cada escala.
  - **Multas de migración:** por cada uno de la muestra que no debía pasar, dos tiquetes suyos por
    cada pasajero que representa en el vuelo; por cada error de procedimiento, 300.000.
  - **Llegada:** si gastó parte de la reserva, una multa; si el tanque se vació antes de llegar,
    aterrizaje de emergencia (lo fijo más lo que se le paga a cada pasajero) y mala prensa en la
    jornada siguiente. Lo gastado nunca pasa de lo cargado: el balance dice a cuántos km bajó y
    cuántos litros faltaban.
  - **Espera en la pista:** cada minuto de retraso cuesta la mitad de un minuto de vuelo del avión
    y, desde la hora, a cada pasajero se le dan 150.000 de compensación (`Economia.costoRetraso`).
  - **Técnico del índice:** lo que cobró, si se le llamó (`Economia.costoTecnico`).
  - **El copiloto:** cobra cada intervención, de $1 a $3 millones según la jornada.
  - **Maniobras sin alerta:** no se cobran aparte, pero gastan combustible (lo de 80 a 120 km
    cada una, según la jornada): si se comen la reserva o no alcanza, se paga en la llegada.
- **Caja:** la aerolínea empieza con 300 millones y cada jornada le suma lo que ganó o perdió.

Cada jornada vacía la migración (`ModuloMigracion.reiniciar`, con la fecha un día después) y el
abordaje (`ModuloAbordaje.vaciar`) y arma un día nuevo en la pista (`ModuloPista.nuevoDia`, con
más tráfico cada jornada y su propio `Random`, para que con la misma semilla todo lo demás salga
igual) y cierra sus rutas (`ModuloRutas.cerrarAlAzar`, también con su propio `Random`). Al salir
de la historia, la pista vuelve al día del modo libre, todas las rutas se abren y el índice queda
equilibrado. Las demás secciones siguen funcionando igual en el modo libre.

**El árbol de la historia** está en la pantalla de **Inicio** (`gui/paneles/LienzoInicio`), debajo de
la infografía animada de las ocho secciones (dos filas de cuatro tarjetas: Destinos, Índice, Rutas,
Pista, Asientos, Migración, Abordaje y Vuelo; la de Rutas corre Dijkstra con el `Grafo` de verdad,
cierra la ruta directa y lo vuelve a correr). Se dibuja con los datos de `Historia` (`JORNADAS`,
`porcentajeMuestra(k)` y los valores de `Historia.Final`, cada uno con su mínimo de aciertos), así
que al agregar jornadas o finales el árbol cambia solo. Mientras se juega marca el camino: lo
jugado en verde, la jornada actual en azul y, con borde punteado, el final al que va el jugador.

## Configuración

La sección **Configuración** (`gui/paneles/PanelConfiguracion`) tiene dos tarjetas, lado a lado
si caben y si no, una debajo de la otra:

- **La dificultad.** Cada módulo tiene su clase de configuración, con los valores por defecto,
  `restaurar()` y métodos `cambiar...` que ajustan el valor para que tenga sentido y devuelven el
  que quedó. Lo que cambia de una jornada a otra se elige con un selector de jornada
  (`gui/componentes/Selector`). Cada módulo dice desde cuándo aplica.

  | Módulo | Clase (de quién es) | Qué se ajusta | Desde cuándo |
  |---|---|---|---|
  | Migración | `ConfiguracionMigracion` (`ModuloMigracion`) | problemas del pasaporte, la maleta y sus objetos, los reclamos | los pasajeros que lleguen después |
  | Modo historia | `ConfiguracionHistoria` (`Historia`) | la muestra de cada jornada; cuántas rutas amanecen cerradas (de 0 a 10); la rama averiada del índice (mínimo y máximo de destinos) y lo que cobra el técnico, en las jornadas 2 y 3 | la próxima jornada |
  | Venta de tiquetes | `ConfiguracionVentas` (`ModuloAsientos`) | cuánto se vende al precio de referencia y cuánto cae cada vez que sube la mitad; el peso de la hora de salida (`ConfiguracionPista`) | enseguida |
  | Pista | `ConfiguracionPista` (`ModuloPista`) | por jornada: el tráfico de las demás aerolíneas y la lluvia (probabilidad, entre qué horas puede empezar y cuánto dura) | el próximo día de la pista |
  | Vuelo | `ConfiguracionVuelo` (`ModuloVuelo`) | por jornada: todo lo de la tabla de la etapa Vuelo | el próximo despegue |

  Los ajustes se guardan al cerrar el programa y se cargan al abrirlo (`simulacion/AjustesGuardados`,
  que llama `Main`), en `ajustes-guardados.txt`: un renglón «clave = valor» por ajuste. Ese archivo
  es de cada quien y está en `.gitignore`; si se borra, todo vuelve a los valores por defecto.
- **Personalizar sin programar.** Qué archivos de `recursos/` se pueden cambiar, la ruta completa
  de esa carpeta en el computador (`Recursos.carpeta()`), la ruta de cada archivo o carpeta dentro de
  ella, qué son y cuántos hay ahora (se vuelven a contar cada vez que se abre la sección): las líneas del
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

- **`gui/Sprites`** tiene el catálogo de todo lo que se puede reemplazar (112 elementos con los
  `objetos.txt` y `obstaculos.txt` de ahora: botones, menú e íconos, fondos, tarjetas, barras, cajas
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
  (todo se dibuja con su respaldo) y el dibujo va suavizado; el arte de contenido (`copiloto/`,
  `objetos/`, `obstaculos/` y los retratos de `Retratos`) se sigue usando. Cambia enseguida (se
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
5. **Para agregar botones a un panel,** se usan `agregarTitulo` y `agregarBoton` de `PanelModulo`.
6. **Los ajustes de cada módulo** (probabilidades, cantidades...) van en la sección
   **Configuración** (`PanelConfiguracion`), con su clase `Configuracion...` en `simulacion/`
   (ver [Configuración](#configuración)): las de migración, la historia, las ventas, la pista y el
   vuelo sirven de ejemplo.

## Ideas para más adelante

Están en [IDEAS.md](IDEAS.md).
