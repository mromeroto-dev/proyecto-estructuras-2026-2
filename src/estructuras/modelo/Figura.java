package estructuras.modelo;

/**
 * Cuál de los dibujos representa a un pasajero. Hay POR_SEXO figuras de mujer
 * y otras tantas de hombre; la interfaz busca el sprite que le corresponde
 * (ver gui/Retratos).
 *
 * @param sexo   el sexo del pasajero
 * @param numero el número de la figura, de 1 a POR_SEXO
 */
public record Figura(Sexo sexo, int numero) {

    /** Cuántas figuras hay de cada sexo. */
    public static final int POR_SEXO = 30;

    /**
     * Crea la figura y revisa que el número esté en rango.
     *
     * @param sexo   el sexo del pasajero
     * @param numero el número de la figura, de 1 a POR_SEXO
     * @throws IllegalArgumentException si falta el sexo o el número está fuera de rango
     */
    public Figura {
        if (sexo == null) {
            throw new IllegalArgumentException("La figura necesita el sexo del pasajero");
        }
        if (numero < 1 || numero > POR_SEXO) {
            throw new IllegalArgumentException("Figura " + numero + " fuera de rango: va de 1 a " + POR_SEXO);
        }
    }
}
