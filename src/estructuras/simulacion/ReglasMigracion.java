package estructuras.simulacion;

import estructuras.datos.Pila;
import estructuras.modelo.Expediente;
import estructuras.modelo.ObjetoMaleta;
import estructuras.modelo.Pasaporte;
import java.time.LocalDate;

/**
 * Las reglas de migración: con ellas se calcula la respuesta correcta para
 * cada pasajero. Las listas son también el "manual del oficial" que se
 * muestra en pantalla.
 */
public final class ReglasMigracion {

    /** Nacionalidades que necesitan visa para entrar al destino. */
    public static final String[] NECESITAN_VISA = {"Ecuador"};
    /** Objetos prohibidos leves: se decomisan y el pasajero puede pasar. */
    public static final String[] OBJETOS_LEVES = {
        "botella de agua grande", "tijeras", "encendedor", "fruta fresca", "queso"
    };
    /** Objetos prohibidos graves: el pasajero debe ser rechazado. */
    public static final String[] OBJETOS_GRAVES = {
        "fuegos artificiales", "navaja grande", "gas pimienta", "bengala"
    };

    /**
     * La respuesta correcta para un pasajero y por qué.
     *
     * @param aprobar true si el pasajero debe pasar
     * @param motivo  la razón, para explicársela al jugador
     */
    public record Evaluacion(boolean aprobar, String motivo) {
    }

    private ReglasMigracion() {
    }

    /**
     * Indica si una nacionalidad necesita visa.
     *
     * @param nacionalidad el país de nacionalidad
     * @return true si esa nacionalidad necesita visa (está en NECESITAN_VISA)
     */
    public static boolean necesitaVisa(String nacionalidad) {
        for (String n : NECESITAN_VISA) {
            if (n.equals(nacionalidad)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Calcula si el pasajero debe pasar. Se llama antes de desempacar,
     * con la maleta completa. Los objetos leves no son motivo de rechazo
     * (se decomisan); eso lo revisa ModuloMigracion al decidir.
     *
     * @param e     el expediente del pasajero, con la maleta completa
     * @param fecha la fecha del simulador
     * @return si debe aprobarse o rechazarse, y por qué
     */
    public static Evaluacion evaluar(Expediente e, LocalDate fecha) {
        Pasaporte p = e.getPasaporte();
        if (p.getVencimiento().isBefore(fecha)) {
            return new Evaluacion(false, "el pasaporte estaba vencido");
        }
        if (!p.getNombre().equals(e.getPasajero().getNombre())) {
            return new Evaluacion(false, "el nombre del pasaporte no coincidía con el del tiquete");
        }
        if (necesitaVisa(p.getNacionalidad()) && !p.isTieneVisa()) {
            return new Evaluacion(false, "necesitaba visa y no la tenía");
        }
        if (e.tieneMaleta()) {
            Pila<ObjetoMaleta> maleta = e.getMaleta();
            for (int k = 0; k < maleta.longitud(); k++) {
                ObjetoMaleta objeto = maleta.obtener(k);
                if (objeto.getTipo() == ObjetoMaleta.Tipo.PROHIBIDO_GRAVE) {
                    return new Evaluacion(false, "llevaba un objeto prohibido grave: " + objeto);
                }
            }
        }
        return new Evaluacion(true, "estaba todo en regla");
    }
}
