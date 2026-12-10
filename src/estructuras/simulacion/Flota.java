package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.simulacion.Historia.Final;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;

/**
 * Los aviones que se pueden elegir. En la vista de consola están todos; en el
 * juego, algunos se desbloquean al llegar a un final (ver llaveDe), y quedan
 * desbloqueados para todas las partidas (ver Progreso).
 */
public final class Flota {

    private Progreso progreso;   // null: todos están disponibles

    /** Crea la flota con todos los aviones disponibles. */
    public Flota() {
    }

    /**
     * Deja disponibles solo los aviones de siempre y los que se han desbloqueado.
     *
     * @param progreso lo que se ha desbloqueado, o null para que estén todos
     */
    public void setProgreso(Progreso progreso) {
        this.progreso = progreso;
    }

    /**
     * Devuelve el final que desbloquea un avión.
     *
     * @param modelo el avión
     * @return el final, o null si está disponible desde el principio
     */
    public static Final llaveDe(ModeloAvion modelo) {
        return switch (modelo.nombre()) {
            case "Airbus A350-900" -> Final.SOCIO;
            case "Boeing 777-300ER" -> Final.ASCENSO;
            case "Airbus A380-800" -> Final.GERENCIA;
            case "Gulfstream G650ER" -> Final.DIAN; // el jet que le incautan a Atigrardo
            default -> null;
        };
    }

    /**
     * Devuelve los aviones que desbloquea un final.
     *
     * @param f el final
     * @return sus aviones (vacío si no desbloquea ninguno)
     */
    public static Arreglo<ModeloAvion> desbloquea(Final f) {
        Arreglo<ModeloAvion> suyos = new Arreglo<>();
        for (ModeloAvion m : ModuloAsientos.MODELOS) {
            if (llaveDe(m) == f && f != null) {
                suyos.agregar(m);
            }
        }
        return suyos;
    }

    /**
     * Indica si un avión se puede elegir.
     *
     * @param modelo el avión
     * @return true si está disponible
     */
    public boolean disponible(ModeloAvion modelo) {
        Final llave = llaveDe(modelo);
        return progreso == null || llave == null || progreso.hay(llave);
    }

    /**
     * Devuelve los aviones que se pueden elegir.
     *
     * @return los disponibles, en el orden de ModuloAsientos.MODELOS
     */
    public Arreglo<ModeloAvion> disponibles() {
        Arreglo<ModeloAvion> lista = new Arreglo<>();
        for (ModeloAvion m : ModuloAsientos.MODELOS) {
            if (disponible(m)) {
                lista.agregar(m);
            }
        }
        return lista;
    }
}
