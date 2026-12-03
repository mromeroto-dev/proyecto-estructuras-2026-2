# Banco de ideas

Ideas sueltas para meter al simulador a medida que veamos más temas. Salvo el plan de la
entrega, nada de esto está decidido: se discute en grupo antes de implementarlo. Cualquiera
puede agregar ideas aquí.

Inspiración para el módulo de migración: **Papers, Please** (2013), un juego indie de pixel art
en el que eres oficial de migración.

## Plan para la segunda entrega (alrededor del 15 de noviembre)

En esta entrega se cierran las estructuras del curso (menos grafos, que llegaron después, en la
fase 7). Una rama y un PR por fase:

1. ✅ **Retratos de los pasajeros:** el código está listo; faltan los 60 sprites de Hanna (ver
   [recursos/LEEME.md](../recursos/LEEME.md)).
2. ✅ **Base del modo historia:** tres jornadas que encadenan asientos, migración y abordaje, con
   botones para pasar de una etapa a la otra, abordaje automático, balance y un final provisional.
   (Después pasó a ser el juego: ver la fase 8.)
3. ✅ **Catálogo de destinos (árbol n-ario sobre un mapa: destinos → países → aeropuertos, con un
   árbol binario de búsqueda como índice por nombre), precios por clase, combustible y dinero:**
   cada destino con su distancia y su precio de referencia; el precio de cada clase decide cuántos
   tiquetes se venden; el combustible depende del avión, la distancia y los que viajan; la
   ganancia es tiquetes − combustible − operación − multas (ver
   [DISENO.md](DISENO.md#dinero-y-combustible)). Quedan para después: el peso de las maletas y
   los requisitos de cada destino (visas).
4. ✅ **Minijuego de vuelo** en falso 3D desde la cabina: el radar guarda los obstáculos en una
   cola circular y hay que esquivarlos a tiempo con la maniobra contraria (es de reacción, y cada
   jornada hay menos tiempo y más obstáculos). Si no, interviene el copiloto y cobra, y maniobrar
   sin alerta gasta combustible. El copiloto tiene su retrato y sus líneas en
   `recursos/textos/copiloto.txt`.
5. ✅ **Árbol AVL y árbol de segmentos:** el índice de destinos es un AVL; en la segunda y la
   tercera jornada una rama de 5 a 9 destinos amanece desequilibrada (cinco maneras de
   desordenarla, más difíciles en la tercera) y hay que rotarla a mano, de cerca, o pagarle al
   técnico. La pista de El Dorado lleva sus franjas de media hora en un árbol de segmentos de
   máximos (los cupos libres): la hora de salida cambia cuánto se vende y cuánto se espera (ver
   [DISENO.md](DISENO.md#los-cinco-ciclos)).
6. ⬜ **Eventos fijos y finales** que dependan del dinero y de las decisiones (por ahora el final solo
   mira los aciertos en migración).
7. ✅ **Rutas con un grafo ponderado:** los aeropuertos son vértices y las rutas directas, aristas
   que pesan sus horas de vuelo. El destino se elige en la sección Rutas y la ruta es la más corta
   desde Bogotá (Dijkstra), con escalas en las que se vuelve a cargar combustible. Cada jornada de
   la historia amanece con rutas cerradas que obligan a dar la vuelta, y Destinos pasó a ser el
   catálogo (agregar y borrar aeropuertos) (ver [DISENO.md](DISENO.md#módulos)).
8. ✅ **El juego:** el modo historia salió de la consola y es un videojuego aparte, con menú inicial,
   tres casillas de guardado, diálogos editables, tutorial, cinco ciclos, una barra de puestos como la
   de los *Papa's*, el minimenú de negativos, pausa y créditos (ver [DISENO.md](DISENO.md#el-juego)).

## Migración

- **Reglas del día** (al estilo *Papers, Please*): cada ronda sale una regla nueva
  ("hoy no entran pasaportes vencidos", "los de X necesitan visa"). Se lleva la cuenta de
  los errores del oficial.
- **Contrabando absurdo:** al desempacar una maleta salen objetos aleatorios: una llama,
  40 kilos de queso, un loro que habla, un mapa del tesoro... (Ya se puede a mano: basta
  agregarlos a `recursos/textos/objetos.txt`, con su sprite si se quiere.)
- **La maleta al revés:** un oficial descuidado reempaca en el orden en que fue sacando las
  cosas (como una cola, no como una pila), y la maleta queda al revés. Muestra la diferencia:
  pila → pila → pila deja el orden original, mientras que pila → cola → pila lo invierte.
- **El colado:** alguien se mete en mitad de la fila. Como una cola no permite insertar en
  medio, el sistema lo detecta y lo manda al final.
- **Perro detector:** de vez en cuando olfatea a un pasajero al azar y lo saca directo a revisión.
- **Historial de decisiones con deshacer** (pila): la última decisión del oficial queda
  encima y se puede revertir.
- **Pasaportes de una familia** (pila): entregan todos juntos y el oficial los revisa de
  arriba hacia abajo.
- **Fila única con varias ventanillas:** como en los aeropuertos reales, porque es más
  justo que una fila por ventanilla.

## Asientos

- **Sobreventa:** vender más tiquetes que asientos (los tiquetes vendidos en un arreglo que
  puede crecer más allá de la capacidad). Los que se quedan sin silla pasan a lista de espera.
  Era parte del plan inicial; la versión integrada de asientos todavía no la tiene.
- **Asientos ocupados:** hacer clic en un asiento para venderlo o asignarlo a un pasajero,
  con otro color para los ocupados.
- ~~**Precio por zona:** que la venta cobre distinto los tiquetes de lujo, asistencia y económica.~~
  Hecho en la fase 3: cada clase tiene su precio y de él depende cuántos se venden.
- **Filas de lujo más anchas:** 4 asientos por fila en lujo y 6 en económica. La matriz quedaría
  irregular (cada fila con su propio largo), algo que permite porque es un arreglo de arreglos.

## Abordaje

- **Abordaje por zonas:** dentro de económica, que suban primero las filas de atrás.
- ~~**Conectar con migración:** que solo aborden los pasajeros que migración aprobó.~~ Hecho en
  el juego (ver [DISENO.md](DISENO.md#el-juego)).

## Por estructura (cuando veamos el tema)

- **Cola circular:** la banda de rayos X con un número fijo de bandejas (las maletas
  sospechosas pasan a revisión), o el carrusel de equipaje al llegar.
- **Pila:** la bodega del avión. La última maleta que se carga es la primera que se saca.
- **Lista:** lista de espera (standby) para los que se quedan sin asiento por la sobreventa.
- **Ordenamiento** (burbuja, fusión, cajitas): el manifiesto de pasajeros ordenado.

## Árboles (para discutir)

- **La historia como árbol (finales múltiples):** cada jornada termina con una decisión
  importante (dejar pasar a alguien sospechoso, aceptar un soborno, denunciar al jefe...). Cada
  decisión baja por una rama y las hojas son los finales. Al terminar, se dibuja el árbol con el
  camino recorrido y los finales que faltan por descubrir.
- **Torre de control (montículo):** aviones en espera para aterrizar, ordenados por el
  combustible que les queda. Una emergencia entra al montículo y se ve cómo sube hasta la raíz.
  Como juego, el jugador asigna las pistas y se compara con lo que habría hecho el montículo.
- **Bodega de carga (árbol B+):** los contenedores de equipaje son hojas con capacidad fija.
  Cuando uno se llena se parte en dos y su etiqueta sube al índice, que es justo lo que hace un
  B+. Sacar las maletas de un rango de etiquetas (por ejemplo, de la 200 a la 299) recorre las
  hojas enlazadas: la búsqueda por rango típica de un B+.
- **El manual del oficial como árbol de decisión:** cada regla es un nodo y cada día agrega
  una. Al decidir sobre un pasajero se ilumina el camino de la raíz a la hoja, para ver por qué
  se aprobaba o se rechazaba.
- **Catálogo de destinos (árbol binario de búsqueda):** el tiquete trae un destino, y cada
  destino tiene sus requisitos (visa, vacunas). El oficial lo busca en el catálogo (se anima la
  búsqueda), y recorrerlo en inorden da el tablero de salidas en orden alfabético.

## Para el videojuego: mecánicas de *Papers, Please* (para discutir)

| Mecánica | Cómo adaptarla | Estructura |
|---|---|---|
| Jornadas con reglas nuevas cada día | el boletín del día se suma al manual | árbol de decisión, o pila de boletines (el más nuevo encima) |
| Sueldo, gastos y familia al cerrar el día | pago por acierto, multas por error, arriendo y comida | arreglo con el historial de jornadas |
| Amonestaciones | papelitos que se apilan en el escritorio; con tres, descuento del sueldo | pila |
| Marcar discrepancias e interrogar | elegir un dato del pasaporte y uno del tiquete; si no coinciden, el pasajero reacciona | (usa las frases de los pasajeros) |
| Varios documentos por pasajero | entrega pasaporte, visa y carné de vacunas juntos; se revisan de a uno y hay que devolverlos todos | pila de documentos (como la maleta) |
| Lista de buscados del día | dos o tres nombres que hay que detener | árbol binario de búsqueda por nombre |
| Personajes que vuelven y sobornos | se reconoce a quien ya pasó (¿con otro pasaporte?) y se decide si aceptar el soborno | registro en un árbol, y el árbol de la historia |
| La fila que no se acaba | la sala tiene capacidad fija: si se llena, los que llegan se van | cola circular |
| Escáner | banda de rayos X con bandejas | cola circular |
| Finales múltiples | según las decisiones de cada jornada | árbol de la historia |
