package estructuras.simulacion;

import estructuras.simulacion.Historia.Etapa;

/**
 * Algo malo que pasó en un puesto durante un ciclo de la historia: un error de
 * migración, el retraso en la pista, una intervención del copiloto... Salen
 * en el minimenú de negativos del juego, por puesto (ver Historia.negativos).
 *
 * @param etapa   el puesto donde pasó
 * @param texto   qué pasó, por ejemplo "El copiloto intervino 2 veces"
 * @param costo   lo que costó, en pesos (0 si no tiene un costo directo)
 * @param cuantos cuántas veces pasó (para el contador del puesto)
 */
public record Negativo(Etapa etapa, String texto, long costo, int cuantos) {
}
