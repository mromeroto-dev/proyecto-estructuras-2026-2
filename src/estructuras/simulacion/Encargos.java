package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.modelo.Especial;
import estructuras.modelo.Expediente;
import estructuras.modelo.Pasajero;
import estructuras.modelo.Pasaporte;
import estructuras.modelo.Clase;
import java.time.LocalDate;
import java.util.Random;

/**
 * Lo turbio de la historia: la gente que Atigrardo pide dejar pasar en migración
 * (ver Encargo) y las visitas de la DIAN (ver Interrogatorio). Se mezclan en
 * la fila con la muestra del vuelo, pero no cuentan como aciertos ni errores.
 *
 * - Si un recomendado pasa con todo lo que lleva, Atigrardo paga, cuenta como un
 *   favor y la DIAN sospecha más. Si pasa, pero se le decomisó algo, no hay
 *   plata ni favor, y la sospecha sube la mitad. Si se rechaza, Atigrardo
 *   descuenta una parte de lo que iba a pagar y la sospecha baja.
 * - A la DIAN se le responde: cada respuesta puede subir o bajar la sospecha y
 *   costar plata. Declarar deja limpia la plata de los encargos.
 * - Con la sospecha en LIMITE al terminar la partida, la DIAN cierra la
 *   aerolínea; con casi todos los favores hechos y sin llegar ahí, el final es
 *   el del socio (ver Historia.Final).
 *
 * Los textos, lo que paga cada uno y cuánto sube la sospecha están en
 * recursos/textos/encargos.txt y dian.txt. Si faltan, no llega nadie especial.
 */
public final class Encargos {

    /** Dónde está el archivo de los encargos, desde la carpeta del proyecto. */
    public static final String ARCHIVO = "recursos/textos/encargos.txt";
    /** La sospecha más alta: con ella, la DIAN cierra la aerolínea. */
    public static final int LIMITE = 100;
    /** La sección de encargos.txt que no es una persona, sino los números de los encargos. */
    private static final String REGLAS = "reglas";

    /** Qué pasó con un encargo. */
    public enum Resultado {
        /** Pasó con todo. */
        PASO,
        /** Pasó, pero se le decomisó algo. */
        LE_FALTA,
        /** Se rechazó. */
        NO_PASO
    }

    /**
     * Cómo reaccionó Atigrardo.
     *
     * @param encargo   de quién se trata
     * @param resultado qué se hizo
     * @param plata     lo que pagó (o, si es negativo, lo que descontó)
     * @param sospecha  cuánto cambió la sospecha
     * @param dice      lo que dice, como en el guion («Atigrardo (contento): texto»), o ""
     */
    public record Reaccion(Encargo encargo, Resultado resultado, long plata, int sospecha, String dice) {
    }

    private final Arreglo<Encargo> todos = new Arreglo<>();
    private final Secciones dian;
    private final int paraSocio;
    private final int bajaPorRechazar;
    private final int descuento;     // qué porcentaje de la paga descuenta Atigrardo si se rechaza a su gente

    // El ciclo actual
    private int ciclo;
    private int sospecha;
    private int favores;
    private int rechazados;
    private long sucia;              // la plata de los encargos que no se ha declarado, en toda la partida
    private long ingresos;
    private long descuentos;
    private long pagosDian;
    private boolean soborno;
    private boolean declaro;
    private Interrogatorio interrogatorio;   // la visita de este ciclo, o null
    private Reaccion ultima;
    private Arreglo<Reaccion> reacciones = new Arreglo<>(); // las de este ciclo, en orden

    /** Lee los encargos y las visitas de sus archivos. */
    public Encargos() {
        this(ARCHIVO, Interrogatorio.ARCHIVO);
    }

    /**
     * Lee los encargos y las visitas de otros archivos (útil para probar).
     *
     * @param archivo     el de los encargos
     * @param archivoDian el de las visitas
     */
    public Encargos(String archivo, String archivoDian) {
        Secciones secciones = new Secciones(archivo);
        Arreglo<String> nombres = secciones.getNombres();
        for (int k = 0; k < nombres.longitud(); k++) {
            if (!nombres.obtener(k).equalsIgnoreCase(REGLAS)) {
                todos.agregar(new Encargo(nombres.obtener(k), secciones.lineas(nombres.obtener(k))));
            }
        }
        Arreglo<String> reglas = secciones.lineas(REGLAS);
        paraSocio = (int) Encargo.numero(Encargo.valor(reglas, "favores para ser socio", "4"));
        bajaPorRechazar = (int) Encargo.numero(Encargo.valor(reglas, "baja por rechazar", "10"));
        descuento = (int) Encargo.numero(Encargo.valor(reglas, "descuento por rechazar", "10"));
        dian = new Secciones(archivoDian);
    }

    // --- El ciclo ---

    /** Empieza un ciclo: la sospecha y la plata sin declarar vienen del anterior. */
    void empezarCiclo(int ciclo, Arreglo<ResumenCiclo> pasados) {
        this.ciclo = ciclo;
        ResumenCiclo anterior = pasados.esVacio() ? null : pasados.obtener(pasados.longitud() - 1);
        sospecha = anterior == null ? 0 : anterior.getSospecha();
        sucia = anterior == null ? 0 : anterior.getSucia();
        favores = 0;
        rechazados = 0;
        ingresos = 0;
        descuentos = 0;
        pagosDian = 0;
        soborno = false;
        declaro = false;
        ultima = null;
        reacciones = new Arreglo<>();
        interrogatorio = Interrogatorio.leer(dian, ciclo);
    }

    /** Los que llegan a migración en este ciclo: los recomendados y, si hay visita, la DIAN. */
    Arreglo<Expediente> llegan(LocalDate fecha, Random azar, Visados visados) {
        Arreglo<Expediente> lista = new Arreglo<>();
        Arreglo<Encargo> suyos = deEsteCiclo();
        for (int k = 0; k < suyos.longitud(); k++) {
            lista.agregar(suyos.obtener(k).expediente(fecha, azar, visados));
        }
        if (interrogatorio != null) {
            Especial e = interrogatorio.getQuien();
            lista.agregar(new Expediente(new Pasajero(e.nombre(), "DIAN", "Colombia", Clase.ECONOMICA, false, null),
                    new Pasaporte("DIAN", e.nombre(), "Colombia", fecha.plusYears(1), false), null, e));
        }
        return lista;
    }

    /** Se decidió sobre un recomendado: paga o descuenta, y cambia la sospecha. */
    Reaccion resolver(Expediente e, boolean aprobado, boolean completo) {
        Encargo encargo = null;
        for (int k = 0; k < todos.longitud(); k++) {
            if (todos.obtener(k).getEspecial().equals(e.getEspecial())) {
                encargo = todos.obtener(k);
            }
        }
        if (encargo == null) {
            return null; // la DIAN: lo suyo se aplica al responder
        }
        int antes = sospecha;
        long plata;
        Resultado r;
        if (aprobado && completo) {
            r = Resultado.PASO;
            plata = encargo.getPaga();
            favores++;
            ingresos += plata;
            sucia += plata;
            cambiarSospecha(encargo.getSospecha());
        } else if (aprobado) {
            r = Resultado.LE_FALTA;
            plata = 0;
            cambiarSospecha(encargo.getSospecha() / 2);
        } else {
            r = Resultado.NO_PASO;
            plata = -descuentoPor(encargo);
            rechazados++;
            descuentos -= plata;
            cambiarSospecha(-bajaPorRechazar);
        }
        ultima = new Reaccion(encargo, r, plata, sospecha - antes, r == Resultado.PASO ? encargo.getSiPasa()
                : r == Resultado.LE_FALTA ? encargo.getSiFalta() : encargo.getSiNoPasa());
        reacciones.agregar(ultima);
        return ultima;
    }

    private void cambiarSospecha(long puntos) {
        sospecha = (int) Math.max(0, Math.min(LIMITE, sospecha + puntos));
    }

    /**
     * Le responde a la DIAN: baja por esa rama de la conversación y pasa lo
     * que diga la respuesta.
     *
     * @param respuesta una de las opciones (ver opciones)
     * @throws IllegalStateException si no hay visita o no es una de sus opciones
     */
    public void responder(Interrogatorio.Paso respuesta) {
        if (interrogatorio == null) {
            throw new IllegalStateException("La DIAN no está de visita");
        }
        interrogatorio.bajar(respuesta);
        Arreglo<Interrogatorio.Efecto> efectos = respuesta.getEfectos();
        for (int k = 0; k < efectos.longitud(); k++) {
            long valor = efectos.obtener(k).valor();
            switch (efectos.obtener(k).tipo()) {
                case SOSPECHA -> cambiarSospecha(valor);
                case PAGA -> pagosDian += valor;
                case DECLARA -> {
                    declaro |= sucia > 0;
                    pagosDian += sucia * valor / 100;
                    sucia = 0;
                }
                case SOBORNO -> soborno = true;
            }
        }
    }

    // --- Consultas ---

    /**
     * Devuelve los recomendados que llegan en el ciclo actual.
     *
     * @return sus encargos
     */
    public Arreglo<Encargo> deEsteCiclo() {
        Arreglo<Encargo> suyos = new Arreglo<>();
        for (int k = 0; k < todos.longitud(); k++) {
            if (todos.obtener(k).getCiclo() == ciclo) {
                suyos.agregar(todos.obtener(k));
            }
        }
        return suyos;
    }

    /**
     * Devuelve todos los encargos de la historia.
     *
     * @return los del archivo, en orden
     */
    public Arreglo<Encargo> getTodos() {
        return todos;
    }

    /**
     * Devuelve la visita de la DIAN de este ciclo.
     *
     * @return la conversación, o null si no hay visita
     */
    public Interrogatorio getInterrogatorio() {
        return interrogatorio;
    }

    /**
     * Devuelve la visita de la DIAN de cualquier ciclo, sin empezar (para verla por fuera de una partida).
     *
     * @param ciclo el ciclo, desde 1
     * @return la conversación, o null si en ese ciclo no hay visita
     */
    public Interrogatorio visita(int ciclo) {
        return Interrogatorio.leer(dian, ciclo);
    }

    /**
     * Devuelve cuánto baja la sospecha al rechazar a un recomendado.
     *
     * @return los puntos
     */
    public int getBajaPorRechazar() {
        return bajaPorRechazar;
    }

    /**
     * Devuelve lo que descuenta Atigrardo si se rechaza a un recomendado.
     *
     * @param encargo de quién se trata
     * @return en pesos
     */
    public long descuentoPor(Encargo encargo) {
        return encargo.getPaga() * descuento / 100;
    }

    /**
     * Devuelve lo que se le puede responder ahora a la DIAN.
     *
     * @return las respuestas (vacío si no hay visita o ya terminó)
     */
    public Arreglo<Interrogatorio.Paso> opciones() {
        return interrogatorio == null ? new Arreglo<>() : interrogatorio.opciones(sospecha, sucia > 0);
    }

    /**
     * Devuelve cómo reaccionó Atigrardo a lo último que se decidió sobre su gente.
     *
     * @return la reacción, o null si todavía no hay ninguna en el ciclo
     */
    public Reaccion getUltima() {
        return ultima;
    }

    /**
     * Devuelve cómo reaccionó Atigrardo a cada uno de su gente en este ciclo, en
     * el orden en que se decidió. Lo que dice se muestra al aterrizar: es
     * cuando él se entera de cómo les fue.
     *
     * @return las reacciones del ciclo (vacío si todavía no hay ninguna)
     */
    public Arreglo<Reaccion> getReacciones() {
        return reacciones;
    }

    /**
     * Devuelve cuánto sospecha la DIAN.
     *
     * @return de 0 a LIMITE
     */
    public int getSospecha() {
        return sospecha;
    }

    /**
     * Devuelve cuántos favores se le han hecho a Atigrardo en este ciclo.
     *
     * @return los recomendados que pasaron con todo
     */
    public int getFavores() {
        return favores;
    }

    /**
     * Devuelve cuántos recomendados se han rechazado en este ciclo.
     *
     * @return los rechazados
     */
    public int getRechazados() {
        return rechazados;
    }

    /**
     * Devuelve cuántos favores hacen falta para el final del socio.
     *
     * @return cuántos, en toda la partida
     */
    public int getParaSocio() {
        return paraSocio;
    }

    /**
     * Devuelve la plata de los encargos que no se ha declarado.
     *
     * @return en pesos, en toda la partida
     */
    public long getSucia() {
        return sucia;
    }

    /**
     * Devuelve lo que ha pagado Atigrardo en este ciclo.
     *
     * @return en pesos
     */
    public long getIngresos() {
        return ingresos;
    }

    /**
     * Devuelve lo que ha descontado Atigrardo en este ciclo, por rechazar a su gente.
     *
     * @return en pesos
     */
    public long getDescuentos() {
        return descuentos;
    }

    /**
     * Devuelve lo que se le ha pagado a la DIAN en este ciclo (o a quien vino de ella).
     *
     * @return en pesos
     */
    public long getPagosDian() {
        return pagosDian;
    }

    /**
     * Indica si en este ciclo se intentó sobornar a la DIAN.
     *
     * @return true si se intentó
     */
    public boolean isSoborno() {
        return soborno;
    }

    /**
     * Indica si en este ciclo se declaró la plata de los encargos.
     *
     * @return true si se declaró
     */
    public boolean isDeclaro() {
        return declaro;
    }
}
