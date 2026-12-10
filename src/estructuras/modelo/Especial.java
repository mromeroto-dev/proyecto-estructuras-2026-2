package estructuras.modelo;

/**
 * Lo que distingue en la ventanilla a alguien que no es un pasajero
 * cualquiera. Solo aparecen en la historia (ver Encargos): no son de la
 * muestra del vuelo, así que no cuentan como aciertos ni como errores.
 *
 * @param tipo   por qué es especial
 * @param nombre cómo le dicen, por ejemplo "El primo Wílmer"
 * @param dibujo el nombre de su sprite, en sprites/especiales/
 * @param frase  lo que dice al llegar a la ventanilla
 */
public record Especial(Tipo tipo, String nombre, String dibujo, String frase) {

    /** Por qué es especial. */
    public enum Tipo {
        /** Atigrardo pidió que lo dejaran pasar, con todo lo que lleva. */
        RECOMENDADO,
        /** Viene de la DIAN a hacer preguntas: no se aprueba ni se rechaza, se le responde. */
        DIAN
    }
}
