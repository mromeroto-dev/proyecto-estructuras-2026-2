package estructuras.gui;

import java.util.Locale;

/**
 * Formatos de plata para la pantalla, en pesos colombianos: completo
 * ("$3.330.000") o corto, en millones ("$1.006,3 M"), para los totales grandes.
 */
public final class Dinero {

    private static final Locale COLOMBIA = Locale.forLanguageTag("es-CO");

    private Dinero() {
    }

    /**
     * Formatea un valor completo, por ejemplo "$250.000" o "$99,50".
     *
     * @param valor el valor
     * @return el texto con el signo de pesos y los separadores de miles
     */
    public static String pesos(double valor) {
        boolean entero = valor == Math.rint(valor);
        String texto = String.format(COLOMBIA, entero ? "$%,.0f" : "$%,.2f", Math.abs(valor));
        return valor < 0 ? "−" + texto : texto;
    }

    /**
     * Formatea un valor en millones si pasa del millón, por ejemplo "$1.006,3 M";
     * si no, completo.
     *
     * @param valor el valor
     * @return el texto corto
     */
    public static String corto(double valor) {
        if (Math.abs(valor) < 1_000_000) {
            return pesos(valor);
        }
        String texto = String.format(COLOMBIA, "$%,.1f M", Math.abs(valor) / 1_000_000);
        return valor < 0 ? "−" + texto : texto;
    }

    /**
     * Formatea una cantidad de litros, por ejemplo "75.400 L".
     *
     * @param litros la cantidad
     * @return el texto con los separadores de miles
     */
    public static String litros(long litros) {
        return numero(litros) + " L";
    }

    /**
     * Escribe un número entero con puntos de miles, por ejemplo "8.030".
     *
     * @param n el número
     * @return el texto con los separadores de miles
     */
    public static String numero(long n) {
        return String.format(COLOMBIA, "%,d", n);
    }

    /**
     * Escribe un número con un decimal y coma decimal, por ejemplo "9,4".
     *
     * @param x el número
     * @return el texto con un decimal
     */
    public static String decimal(double x) {
        return String.format(COLOMBIA, "%,.1f", x);
    }
}
