package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.datos.Cola;
import estructuras.datos.Pila;
import estructuras.modelo.Expediente;
import estructuras.modelo.ObjetoMaleta;
import estructuras.simulacion.ReglasMigracion.Evaluacion;
import java.time.LocalDate;

/**
 * Módulo 2: control de migración (ver docs/MIGRACION.md).
 *
 * - Cola: la fila de pasajeros, atendidos en orden de llegada.
 * - Pila: la maleta del pasajero en ventanilla y la mesa de revisión.
 *   Al sacar un objeto pasa de la cima de la maleta a la cima de la mesa;
 *   al guardarlo hace el camino inverso. Al decidir, lo que quedó en la
 *   mesa vuelve solo a la maleta (reempacar).
 *
 * El jugador decide; el módulo sabe la respuesta correcta (ReglasMigracion)
 * y lleva la cuenta de aciertos y errores.
 *
 * Por ahora funciona solo: los aprobados se guardan aquí en vez de pasar
 * al módulo de abordaje.
 */
public class ModuloMigracion {

    /** Cómo le fue al jugador con un pasajero. */
    public record ResultadoDecision(Expediente expediente, boolean aprobado, boolean acierto, String explicacion) {
    }

    private final GeneradorExpedientes generador;
    private final LocalDate fecha;

    private final Cola<Expediente> fila = new Cola<>();
    private final Pila<ObjetoMaleta> mesa = new Pila<>();
    private final Arreglo<ObjetoMaleta> decomisados = new Arreglo<>();
    private final Arreglo<Expediente> aprobados = new Arreglo<>();
    private final Arreglo<Expediente> rechazados = new Arreglo<>();

    private Expediente enVentanilla;      // null si la ventanilla está libre
    private Evaluacion respuestaCorrecta; // se calcula al llamar al pasajero, con la maleta completa
    private int levesEnMaleta;            // objetos leves que traía el pasajero actual
    private int permitidosDecomisados;    // objetos permitidos que el jugador le quitó por error
    private boolean maletaVaciada;        // true si la maleta llegó a quedar vacía (se revisó entera)

    private int aciertos;
    private int errores;

    public ModuloMigracion() {
        this(new GeneradorExpedientes(), LocalDate.now());
    }

    /** fecha: la fecha del simulador (define qué pasaportes están vencidos). */
    public ModuloMigracion(GeneradorExpedientes generador, LocalDate fecha) {
        this.generador = generador;
        this.fecha = fecha;
    }

    /** Llega un pasajero nuevo (aleatorio) y se forma al final de la fila. */
    public Expediente llegaPasajero() {
        Expediente e = generador.generar(fecha);
        llegarAFila(e);
        return e;
    }

    /** Forma a un expediente dado al final de la fila (para pruebas o para conectar otros módulos). */
    public void llegarAFila(Expediente e) {
        fila.encolar(e);
    }

    /** Pasa el primero de la fila a la ventanilla. */
    public Expediente llamarSiguiente() {
        if (enVentanilla != null) {
            throw new IllegalStateException("La ventanilla está ocupada: primero decide sobre " + enVentanilla);
        }
        if (fila.esVacia()) {
            throw new IllegalStateException("No hay nadie en la fila");
        }
        enVentanilla = fila.desencolar();
        respuestaCorrecta = ReglasMigracion.evaluar(enVentanilla, fecha);
        levesEnMaleta = contarLeves(enVentanilla);
        permitidosDecomisados = 0;
        maletaVaciada = !enVentanilla.tieneMaleta() || enVentanilla.getMaleta().esVacia();
        return enVentanilla;
    }

    /** Saca el objeto de encima de la maleta y lo pone sobre la mesa. */
    public ObjetoMaleta sacarObjeto() {
        verificarVentanillaOcupada();
        if (!enVentanilla.tieneMaleta()) {
            throw new IllegalStateException("Este pasajero no lleva maleta");
        }
        Pila<ObjetoMaleta> maleta = enVentanilla.getMaleta();
        if (maleta.esVacia()) {
            throw new IllegalStateException("La maleta ya está vacía");
        }
        ObjetoMaleta objeto = maleta.desapilar();
        objeto.marcarRevisado();
        mesa.apilar(objeto);
        if (maleta.esVacia()) {
            maletaVaciada = true;
        }
        return objeto;
    }

    /**
     * Devuelve a la maleta el objeto de encima de la mesa. Como las dos son
     * pilas, al guardar uno por uno los objetos vuelven en orden inverso al
     * que tienen en la mesa.
     */
    public ObjetoMaleta guardarObjeto() {
        verificarVentanillaOcupada();
        if (!enVentanilla.tieneMaleta()) {
            throw new IllegalStateException("Este pasajero no lleva maleta");
        }
        if (mesa.esVacia()) {
            throw new IllegalStateException("No hay objetos en la mesa para guardar");
        }
        ObjetoMaleta objeto = mesa.desapilar();
        enVentanilla.getMaleta().apilar(objeto);
        return objeto;
    }

    /** Decomisa el objeto de encima de la mesa (el último que se sacó). */
    public ObjetoMaleta decomisar() {
        verificarVentanillaOcupada();
        if (mesa.esVacia()) {
            throw new IllegalStateException("No hay objetos en la mesa para decomisar");
        }
        ObjetoMaleta objeto = mesa.desapilar();
        decomisados.agregar(objeto);
        if (objeto.getTipo() == ObjetoMaleta.Tipo.PERMITIDO) {
            permitidosDecomisados++;
        }
        return objeto;
    }

    /**
     * El jugador aprueba o rechaza al pasajero en ventanilla. Aprobar exige
     * haber revisado la maleta completa; rechazar se puede en cualquier momento.
     */
    public ResultadoDecision decidir(boolean aprobar) {
        verificarVentanillaOcupada();
        if (aprobar && !maletaRevisada()) {
            throw new IllegalStateException("Termina de revisar la maleta antes de aprobar");
        }

        boolean acierto;
        String explicacion;
        if (aprobar != respuestaCorrecta.aprobar()) {
            acierto = false;
            if (aprobar) {
                explicacion = "no debía pasar: " + respuestaCorrecta.motivo();
            } else if (levesEnMaleta > 0) {
                explicacion = "solo traía objetos leves; había que decomisarlos y dejarlo pasar";
            } else {
                explicacion = respuestaCorrecta.motivo();
            }
        } else if (aprobar) {
            ObjetoMaleta leve = buscarLeveSinDecomisar();
            if (leve != null) {
                acierto = false;
                explicacion = "faltó decomisar: " + leve;
            } else if (permitidosDecomisados > 0) {
                acierto = false;
                explicacion = "decomisaste algo que estaba permitido";
            } else {
                acierto = true;
                explicacion = levesEnMaleta > 0 ? "lo leve quedó decomisado" : respuestaCorrecta.motivo();
            }
        } else {
            acierto = true;
            explicacion = respuestaCorrecta.motivo();
        }

        reempacar();
        if (aprobar) {
            aprobados.agregar(enVentanilla);
        } else {
            rechazados.agregar(enVentanilla);
        }
        if (acierto) {
            aciertos++;
        } else {
            errores++;
        }

        ResultadoDecision resultado = new ResultadoDecision(enVentanilla, aprobar, acierto, explicacion);
        enVentanilla = null;
        respuestaCorrecta = null;
        return resultado;
    }

    /** true si no hay maleta o si ya se sacaron todos sus objetos (aunque después se hayan guardado). */
    public boolean maletaRevisada() {
        verificarVentanillaOcupada();
        return maletaVaciada;
    }

    /** Las probabilidades del generador; se pueden cambiar desde la pantalla de configuración. */
    public ConfiguracionMigracion getConfiguracion() {
        return generador.getConfiguracion();
    }

    // --- Consultas para la GUI (solo lectura) ---

    public LocalDate getFecha() {
        return fecha;
    }

    public Expediente getEnVentanilla() {
        return enVentanilla;
    }

    public int personasEnFila() {
        return fila.longitud();
    }

    /** k = 0 es el primero de la fila. */
    public Expediente enFila(int k) {
        return fila.obtener(k);
    }

    public int objetosEnMaleta() {
        return enVentanilla != null && enVentanilla.tieneMaleta() ? enVentanilla.getMaleta().longitud() : 0;
    }

    /** k = 0 es el objeto de encima de la maleta. */
    public ObjetoMaleta enMaleta(int k) {
        verificarVentanillaOcupada();
        return enVentanilla.getMaleta().obtener(k);
    }

    public int objetosEnMesa() {
        return mesa.longitud();
    }

    /** k = 0 es el objeto de encima de la mesa. */
    public ObjetoMaleta enMesa(int k) {
        return mesa.obtener(k);
    }

    public int cantidadDecomisados() {
        return decomisados.longitud();
    }

    public int cantidadAprobados() {
        return aprobados.longitud();
    }

    public int cantidadRechazados() {
        return rechazados.longitud();
    }

    public int getAciertos() {
        return aciertos;
    }

    public int getErrores() {
        return errores;
    }

    // --- Ayudantes ---

    /** Devuelve a la maleta lo que quedó en la mesa. Pasar de pila a pila otra vez restaura el orden original. */
    private void reempacar() {
        while (!mesa.esVacia()) {
            enVentanilla.getMaleta().apilar(mesa.desapilar());
        }
    }

    /** Busca un objeto leve que siga con el pasajero: en la mesa o guardado otra vez en la maleta. */
    private ObjetoMaleta buscarLeveSinDecomisar() {
        ObjetoMaleta leve = buscarLeve(mesa);
        if (leve == null && enVentanilla.tieneMaleta()) {
            leve = buscarLeve(enVentanilla.getMaleta());
        }
        return leve;
    }

    private static ObjetoMaleta buscarLeve(Pila<ObjetoMaleta> pila) {
        for (int k = 0; k < pila.longitud(); k++) {
            if (pila.obtener(k).getTipo() == ObjetoMaleta.Tipo.PROHIBIDO_LEVE) {
                return pila.obtener(k);
            }
        }
        return null;
    }

    private static int contarLeves(Expediente e) {
        int c = 0;
        if (e.tieneMaleta()) {
            for (int k = 0; k < e.getMaleta().longitud(); k++) {
                if (e.getMaleta().obtener(k).getTipo() == ObjetoMaleta.Tipo.PROHIBIDO_LEVE) {
                    c++;
                }
            }
        }
        return c;
    }

    private void verificarVentanillaOcupada() {
        if (enVentanilla == null) {
            throw new IllegalStateException("No hay nadie en la ventanilla: llama al siguiente");
        }
    }
}
