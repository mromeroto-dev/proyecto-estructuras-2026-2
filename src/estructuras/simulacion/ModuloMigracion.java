package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.datos.Cola;
import estructuras.datos.Pila;
import estructuras.modelo.Especial;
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
 *   mesa vuelve solo a la maleta (reempacar), y a veces el pasajero reclama
 *   por ello (la probabilidad está en ConfiguracionMigracion).
 *
 * El jugador decide; el módulo sabe la respuesta correcta (ReglasMigracion)
 * y lleva la cuenta de aciertos y errores. Cada pasajero dice una frase al
 * llegar a la ventanilla (FrasesPasajero).
 *
 * En el modo libre funciona solo: los aprobados se quedan aquí. En el modo
 * historia (ver Historia), la fila es una muestra de los pasajeros del avión y
 * lo que se decide con ella define quién aborda.
 */
public class ModuloMigracion {

    /**
     * Cómo le fue al jugador con un pasajero.
     *
     * @param expediente  el pasajero sobre el que se decidió
     * @param aprobado    true si el jugador lo aprobó, false si lo rechazó
     * @param acierto     true si la decisión fue correcta
     * @param explicacion el motivo, para mostrarlo en pantalla
     * @param reclamo     lo que dijo el pasajero por un objeto que quedó en la mesa, o null si no reclamó
     * @param debiaPasar  true si el pasajero tenía todo en regla (o solo objetos leves que había que decomisar)
     */
    public record ResultadoDecision(Expediente expediente, boolean aprobado, boolean acierto, String explicacion,
            String reclamo, boolean debiaPasar) {
    }

    /**
     * Lo que se hizo con alguien especial (ver Especial).
     *
     * @param expediente quién era
     * @param aprobado   true si se dejó pasar
     * @param completo   true si no se le decomisó nada
     */
    public record EspecialAtendido(Expediente expediente, boolean aprobado, boolean completo) {
    }

    private final GeneradorExpedientes generador;
    private final Visados visados = new Visados();
    private LocalDate fecha;

    private Cola<Expediente> fila = new Cola<>();
    private Pila<ObjetoMaleta> mesa = new Pila<>();
    private Arreglo<ObjetoMaleta> decomisados = new Arreglo<>();
    private Arreglo<Expediente> aprobados = new Arreglo<>();
    private Arreglo<Expediente> rechazados = new Arreglo<>();
    private Arreglo<ResultadoDecision> decisiones = new Arreglo<>(); // todas, en orden
    private Cola<EspecialAtendido> especiales = new Cola<>();        // los atendidos que la historia no ha visto

    private Expediente enVentanilla;      // null si la ventanilla está libre
    private String frase;                 // lo que dijo el pasajero en ventanilla al llegar
    private Evaluacion respuestaCorrecta; // se calcula al llamar al pasajero, con la maleta completa
    private int levesEnMaleta;            // objetos leves que traía el pasajero actual
    private int permitidosDecomisados;    // objetos permitidos que el jugador le quitó por error
    private int decomisadosAqui;          // lo que se le ha decomisado al pasajero actual
    private boolean maletaVaciada;        // true si la maleta llegó a quedar vacía (se revisó entera)

    private int aciertos;
    private int errores;

    /** Crea el módulo con pasajeros aleatorios y la fecha de hoy. */
    public ModuloMigracion() {
        this(new GeneradorExpedientes(), LocalDate.now());
    }

    /**
     * Crea el módulo con un generador y una fecha dados (útil para pruebas).
     *
     * @param generador de dónde salen los pasajeros nuevos
     * @param fecha     la fecha del simulador (define qué pasaportes están vencidos)
     */
    public ModuloMigracion(GeneradorExpedientes generador, LocalDate fecha) {
        this.generador = generador;
        this.fecha = fecha;
        generador.setVisados(visados);
    }

    /**
     * Devuelve las visas: a quiénes se les pide en el vuelo que se atiende.
     *
     * @return las visas de este módulo
     */
    public Visados getVisados() {
        return visados;
    }

    /**
     * Vuelve a empezar la serie de pasajeros, frases y reclamos desde una semilla.
     *
     * @param semilla la semilla
     */
    public void sembrar(long semilla) {
        generador.sembrar(semilla);
    }

    /**
     * Empieza de cero con otra fecha: vacía la fila, la ventanilla y la mesa, y
     * borra los decomisos, las decisiones y la cuenta de aciertos y errores.
     * Lo usa el modo historia al empezar cada jornada.
     *
     * @param fecha la fecha del nuevo día (define qué pasaportes están vencidos)
     */
    public void reiniciar(LocalDate fecha) {
        this.fecha = fecha;
        fila = new Cola<>();
        mesa = new Pila<>();
        decomisados = new Arreglo<>();
        aprobados = new Arreglo<>();
        rechazados = new Arreglo<>();
        decisiones = new Arreglo<>();
        especiales = new Cola<>();
        enVentanilla = null;
        frase = null;
        respuestaCorrecta = null;
        aciertos = 0;
        errores = 0;
    }

    /**
     * Llega un pasajero nuevo (aleatorio) y se forma al final de la fila.
     *
     * @return el expediente del pasajero que llegó
     */
    public Expediente llegaPasajero() {
        Expediente e = generador.generar(fecha);
        llegarAFila(e);
        return e;
    }

    /**
     * Cambia de qué ciclo es la dificultad de los pasajeros que lleguen por fuera de la historia.
     *
     * @param ciclo de 1 a ConfiguracionMigracion.JORNADAS
     */
    public void setCiclo(int ciclo) {
        generador.setCiclo(ciclo);
    }

    /**
     * Forma a un expediente dado al final de la fila (para pruebas o para conectar otros módulos).
     *
     * @param e el expediente que llega
     */
    public void llegarAFila(Expediente e) {
        fila.encolar(e);
    }

    /**
     * Pasa el primero de la fila a la ventanilla y calcula la respuesta correcta para él.
     *
     * @return el expediente que pasó a la ventanilla
     * @throws IllegalStateException si la ventanilla está ocupada o la fila está vacía
     */
    public Expediente llamarSiguiente() {
        if (enVentanilla != null) {
            throw new IllegalStateException("La ventanilla está ocupada: primero decide sobre " + enVentanilla);
        }
        if (fila.esVacia()) {
            throw new IllegalStateException("No hay nadie en la fila");
        }
        enVentanilla = fila.desencolar();
        frase = enVentanilla.getEspecial() == null ? generador.frase() : enVentanilla.getEspecial().frase();
        respuestaCorrecta = ReglasMigracion.evaluar(enVentanilla, fecha, visados);
        levesEnMaleta = contarLeves(enVentanilla);
        permitidosDecomisados = 0;
        decomisadosAqui = 0;
        maletaVaciada = !enVentanilla.tieneMaleta() || enVentanilla.getMaleta().esVacia();
        return enVentanilla;
    }

    /**
     * Saca el objeto de encima de la maleta y lo pone sobre la mesa.
     *
     * @return el objeto sacado
     * @throws IllegalStateException si no hay nadie en ventanilla, no lleva maleta o la maleta está vacía
     */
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
     *
     * @return el objeto guardado
     * @throws IllegalStateException si no hay nadie en ventanilla, no lleva maleta o la mesa está vacía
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

    /**
     * Decomisa el objeto de encima de la mesa (el último que se sacó).
     *
     * @return el objeto decomisado
     * @throws IllegalStateException si no hay nadie en ventanilla o la mesa está vacía
     */
    public ObjetoMaleta decomisar() {
        verificarVentanillaOcupada();
        if (mesa.esVacia()) {
            throw new IllegalStateException("No hay objetos en la mesa para decomisar");
        }
        ObjetoMaleta objeto = mesa.desapilar();
        decomisados.agregar(objeto);
        decomisadosAqui++;
        if (objeto.getTipo() == ObjetoMaleta.Tipo.PERMITIDO) {
            permitidosDecomisados++;
        }
        return objeto;
    }

    /**
     * El jugador aprueba o rechaza al pasajero en ventanilla. Aprobar exige
     * haber revisado la maleta completa; rechazar se puede en cualquier momento.
     * Después de decidir, lo que quedó en la mesa vuelve a la maleta (a veces
     * el pasajero reclama por el objeto de encima) y la ventanilla queda libre.
     *
     * @param aprobar true para aprobar, false para rechazar
     * @return si fue acierto o error, y por qué
     * @throws IllegalStateException si no hay nadie en ventanilla, o si se quiere aprobar sin revisar la maleta
     */
    public ResultadoDecision decidir(boolean aprobar) {
        verificarVentanillaOcupada();
        if (enVentanilla.getEspecial() != null) {
            return decidirEspecial(aprobar);
        }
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

        String reclamo = mesa.esVacia() ? null : generador.reclamo(mesa.cima().getNombre());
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

        ResultadoDecision resultado = new ResultadoDecision(enVentanilla, aprobar, acierto, explicacion, reclamo,
                respuestaCorrecta.aprobar());
        decisiones.agregar(resultado);
        enVentanilla = null;
        frase = null;
        respuestaCorrecta = null;
        return resultado;
    }

    /**
     * Decide sobre alguien especial: no cuenta como acierto ni como error, y se
     * puede aprobar sin revisarle la maleta. Lo que pasa después lo sabe la
     * historia (ver siguienteEspecial).
     */
    private ResultadoDecision decidirEspecial(boolean aprobar) {
        if (enVentanilla.getEspecial().tipo() == Especial.Tipo.DIAN) {
            throw new IllegalStateException("A la DIAN no se le pone el sello: hay que responderle");
        }
        Expediente e = enVentanilla;
        reempacar();
        especiales.encolar(new EspecialAtendido(e, aprobar, decomisadosAqui == 0));
        enVentanilla = null;
        frase = null;
        respuestaCorrecta = null;
        return new ResultadoDecision(e, aprobar, true, "venía de parte de Atigrardo", null, aprobar);
    }

    /**
     * La visita de la DIAN terminó: se va de la ventanilla.
     *
     * @return el expediente de quien vino
     * @throws IllegalStateException si en la ventanilla no está la DIAN
     */
    public Expediente despedirVisita() {
        verificarVentanillaOcupada();
        if (enVentanilla.getEspecial() == null || enVentanilla.getEspecial().tipo() != Especial.Tipo.DIAN) {
            throw new IllegalStateException("En la ventanilla no está la DIAN");
        }
        Expediente e = enVentanilla;
        especiales.encolar(new EspecialAtendido(e, true, true));
        enVentanilla = null;
        frase = null;
        respuestaCorrecta = null;
        return e;
    }

    /**
     * Saca al primero de los especiales ya atendidos (los recoge la historia).
     *
     * @return lo que se hizo con él, o null si no queda ninguno
     */
    EspecialAtendido siguienteEspecial() {
        return especiales.esVacia() ? null : especiales.desencolar();
    }

    /**
     * Indica si la maleta del pasajero en ventanilla ya se revisó entera.
     *
     * @return true si no hay maleta o si ya se sacaron todos sus objetos (aunque después se hayan guardado)
     * @throws IllegalStateException si no hay nadie en ventanilla
     */
    public boolean maletaRevisada() {
        verificarVentanillaOcupada();
        return maletaVaciada;
    }

    /**
     * Devuelve las probabilidades del generador; se pueden cambiar desde la pantalla de configuración.
     *
     * @return las probabilidades del generador; se pueden cambiar desde la pantalla de configuración
     */
    public ConfiguracionMigracion getConfiguracion() {
        return generador.getConfiguracion();
    }

    // --- Consultas para la GUI (solo lectura) ---

    /**
     * Devuelve la fecha del simulador.
     *
     * @return la fecha del simulador
     */
    public LocalDate getFecha() {
        return fecha;
    }

    /**
     * Devuelve el expediente que está en ventanilla, o null si está libre.
     *
     * @return el expediente que está en ventanilla, o null si está libre
     */
    public Expediente getEnVentanilla() {
        return enVentanilla;
    }

    /**
     * Devuelve lo que dijo el pasajero en ventanilla al llegar, o null si la ventanilla está libre.
     *
     * @return lo que dijo el pasajero en ventanilla al llegar, o null si la ventanilla está libre
     */
    public String getFrase() {
        return frase;
    }

    /**
     * Devuelve cuántas personas hay en la fila.
     *
     * @return cuántas personas hay en la fila
     */
    public int personasEnFila() {
        return fila.longitud();
    }

    /**
     * Devuelve un pasajero de la fila sin sacarlo.
     *
     * @param k la posición en la fila (k = 0 es el primero)
     * @return el expediente en esa posición
     */
    public Expediente enFila(int k) {
        return fila.obtener(k);
    }

    /**
     * Devuelve cuántos objetos quedan en la maleta del pasajero en ventanilla (0 si no hay nadie o no lleva).
     *
     * @return cuántos objetos quedan en la maleta del pasajero en ventanilla (0 si no hay nadie o no lleva)
     */
    public int objetosEnMaleta() {
        return enVentanilla != null && enVentanilla.tieneMaleta() ? enVentanilla.getMaleta().longitud() : 0;
    }

    /**
     * Devuelve un objeto de la maleta sin sacarlo.
     *
     * @param k la posición en la maleta (k = 0 es el objeto de encima)
     * @return el objeto en esa posición
     * @throws IllegalStateException si no hay nadie en ventanilla
     */
    public ObjetoMaleta enMaleta(int k) {
        verificarVentanillaOcupada();
        return enVentanilla.getMaleta().obtener(k);
    }

    /**
     * Devuelve cuántos objetos hay sobre la mesa.
     *
     * @return cuántos objetos hay sobre la mesa
     */
    public int objetosEnMesa() {
        return mesa.longitud();
    }

    /**
     * Devuelve un objeto de la mesa sin sacarlo.
     *
     * @param k la posición en la mesa (k = 0 es el objeto de encima)
     * @return el objeto en esa posición
     */
    public ObjetoMaleta enMesa(int k) {
        return mesa.obtener(k);
    }

    /**
     * Devuelve cuántos objetos se han decomisado en total.
     *
     * @return cuántos objetos se han decomisado en total
     */
    public int cantidadDecomisados() {
        return decomisados.longitud();
    }

    /**
     * Devuelve cuántos pasajeros se han aprobado.
     *
     * @return cuántos pasajeros se han aprobado
     */
    public int cantidadAprobados() {
        return aprobados.longitud();
    }

    /**
     * Devuelve cuántos pasajeros se han rechazado.
     *
     * @return cuántos pasajeros se han rechazado
     */
    public int cantidadRechazados() {
        return rechazados.longitud();
    }

    /**
     * Devuelve un pasajero aprobado.
     *
     * @param k la posición, desde 0, en el orden en que se aprobaron
     * @return el expediente de ese pasajero
     */
    public Expediente aprobado(int k) {
        return aprobados.obtener(k);
    }

    /**
     * Devuelve un pasajero rechazado.
     *
     * @param k la posición, desde 0, en el orden en que se rechazaron
     * @return el expediente de ese pasajero
     */
    public Expediente rechazado(int k) {
        return rechazados.obtener(k);
    }

    /**
     * Devuelve cuántas decisiones se han tomado (aprobados más rechazados).
     *
     * @return cuántas decisiones se han tomado
     */
    public int cantidadDecisiones() {
        return decisiones.longitud();
    }

    /**
     * Devuelve una de las decisiones, con si fue acierto y si el pasajero debía pasar.
     *
     * @param k la posición, desde 0, en el orden en que se tomaron
     * @return esa decisión
     */
    public ResultadoDecision decision(int k) {
        return decisiones.obtener(k);
    }

    /**
     * Devuelve cuántas decisiones correctas lleva el jugador.
     *
     * @return cuántas decisiones correctas lleva el jugador
     */
    public int getAciertos() {
        return aciertos;
    }

    /**
     * Devuelve cuántas decisiones incorrectas lleva el jugador.
     *
     * @return cuántas decisiones incorrectas lleva el jugador
     */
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
