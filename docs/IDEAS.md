# Banco de ideas

Ideas sueltas para meter al simulador a medida que veamos más temas. Nada de esto está
decidido: se discute en grupo antes de implementarlo. Cualquiera puede agregar ideas aquí.

Inspiración para el módulo de migración: **Papers, Please** (2013), un juego indie de pixel art
en el que eres oficial de migración.

## Migración

- **Reglas del día** (al estilo *Papers, Please*): cada ronda sale una regla nueva
  ("hoy no entran pasaportes vencidos", "los de X necesitan visa"). Se lleva la cuenta de
  los errores del oficial.
- **Contrabando absurdo:** al desempacar una maleta salen objetos aleatorios: una llama,
  40 kilos de queso, un loro que habla, un mapa del tesoro...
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
- **Clases en el mapa:** las primeras filas de primera clase y ejecutiva, con otro color.

## Abordaje

- **Llegadas en desorden:** que los pasajeros no lleguen a la sala en el orden de sus asientos,
  sino al azar (y alguno que llegue tarde, cuando ya empezó el abordaje).
- **Abordaje por zonas:** dentro de económica, que suban primero las filas de atrás.
- **Conectar con migración:** que solo aborden los pasajeros que migración aprobó.

## Por estructura (cuando veamos el tema)

- **Cola circular:** la banda de rayos X con un número fijo de bandejas (las maletas
  sospechosas pasan a revisión), o el carrusel de equipaje al llegar.
- **Pila:** la bodega del avión. La última maleta que se carga es la primera que se saca.
- **Lista:** lista de espera (standby) para los que se quedan sin asiento por la sobreventa.
- **Ordenamiento** (burbuja, fusión, cajitas): el manifiesto de pasajeros ordenado.
