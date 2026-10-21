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

    public static final String[] NECESITAN_VISA = {"Ecuador"};
    public static final String[] OBJETOS_LEVES = {
        "botella de agua grande", "tijeras", "encendedor", "fruta fresca", "queso"
    };
    public static final String[] OBJETOS_GRAVES = {
        "fuegos artificiales", "navaja grande", "gas pimienta", "bengala"
    };

    /** La respuesta correcta para un pasajero y por qué. */
    public record Evaluacion(boolean aprobar, String motivo) {
    }

    private ReglasMigracion() {
    }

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
