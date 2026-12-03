package estructuras.gui.paneles;

import estructuras.gui.Dinero;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.gui.componentes.PanelLienzo;
import estructuras.modelo.Destino;
import estructuras.modelo.Grupo;
import estructuras.modelo.Ruta;
import estructuras.simulacion.Economia;
import estructuras.simulacion.Historia;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.Historia.Final;
import estructuras.simulacion.Jornada;
import estructuras.simulacion.ModuloAbordaje;
import estructuras.simulacion.ModuloAsientos;
import estructuras.simulacion.ModuloDestinos;
import estructuras.simulacion.ModuloPista;
import estructuras.simulacion.ModuloRutas;
import estructuras.simulacion.ModuloVuelo;
import estructuras.simulacion.Simulador;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.time.format.DateTimeFormatter;

/**
 * Dibujo del modo historia. Sin historia, explica cómo se juega. Con una
 * historia en curso muestra, de arriba hacia abajo: la jornada, su fecha y la
 * caja de la aerolínea; las cinco etapas (las terminadas en verde y la actual
 * en azul), cada una con su avance; qué hay que hacer ahora; la tabla de la
 * jornada por zonas (asientos, vendidos, muestra, aprobados,
 * cuántos viajan y cuántos asientos van vacíos); el dinero de la jornada; y
 * las jornadas anteriores. Al terminar, el final.
 */
class LienzoHistoria extends PanelLienzo {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final int MARGEN = 20;
    private static final int ANCHO_ETAPA_MAXIMO = 122;
    private static final int ALTO_ETAPA = 40;
    private static final int SEPARACION_ETAPAS = 16;  // con la flecha en medio
    private static final int ALTO_FILA = 26;          // de la tabla
    private static final int ANCHO_ZONA = 172;        // primera columna de la tabla
    private static final int ANCHO_COLUMNA = 88;      // las demás
    private static final int ANCHO_CUENTA = 520;      // de las líneas de dinero, hasta donde termina la cifra
    private static final int ANCHO_MAXIMO = 960;      // del contenido; si el lienzo es más ancho, se centra

    /** Las etapas de una jornada, en orden (el final no es una etapa de la jornada); el índice, solo desde la segunda. */
    private static final Etapa[] ETAPAS = {Etapa.INDICE, Etapa.DESTINO, Etapa.PISTA, Etapa.ASIENTOS, Etapa.MIGRACION,
        Etapa.ABORDAJE, Etapa.VUELO, Etapa.BALANCE};
    /** Debajo de cada etapa, en la presentación: qué se hace en ella. */
    private static final String[][] QUE = {{"arreglar el AVL", "(días 2 y 3)"}, {"a dónde va", "y por dónde"},
        {"a qué hora sale"}, {"avión, precios", "y combustible"}, {"atiendes", "una muestra"}, {"suben y", "despega"},
        {"esquivas los", "obstáculos"}, {"el resumen", "del día"}};
    private static final String[] COLUMNAS = {"Asientos", "Vendidos", "Muestra", "Aprobados", "Viajan", "Vacíos"};
    /** Las columnas que se saben desde el principio (las demás salen de las decisiones). */
    private static final int COLUMNAS_FIJAS = 3;

    private final Historia historia;
    private final ModuloDestinos destinos;
    private final ModuloRutas rutas;
    private final ModuloPista pista;
    private final ModuloAsientos asientos;
    private final ModuloAbordaje abordaje;
    private final ModuloVuelo vuelo;

    LienzoHistoria(Simulador simulador) {
        super("");
        historia = simulador.getHistoria();
        destinos = simulador.getDestinos();
        rutas = simulador.getRutas();
        pista = simulador.getPista();
        asientos = simulador.getAsientos();
        abordaje = simulador.getAbordaje();
        vuelo = simulador.getModuloVuelo();
    }

    /** Desde dónde se dibujan las etapas: la jornada 1 no tiene la del índice. */
    private int primeraEtapa() {
        return historia.isActiva() && !historia.isIndiceAveriado() ? 1 : 0;
    }

    /** El ancho de cada etapa, para que quepan todas en una fila. */
    private int anchoEtapa(int cuantas) {
        int cabe = (ancho() - 2 * MARGEN - (cuantas - 1) * SEPARACION_ETAPAS) / cuantas;
        return Math.min(ANCHO_ETAPA_MAXIMO, cabe);
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(MARGEN * 2 + ANCHO_ZONA + COLUMNAS.length * ANCHO_COLUMNA, 900);
    }

    /** Ancho del contenido: el del lienzo, sin pasar de ANCHO_MAXIMO (en pantallas anchas se centra). */
    private int ancho() {
        return Math.min(getWidth(), ANCHO_MAXIMO);
    }

    @Override
    protected void dibujar(Graphics2D g2) {
        g2.translate((getWidth() - ancho()) / 2, 0);
        if (!historia.isActiva()) {
            dibujarPresentacion(g2);
            return;
        }
        int y = dibujarEncabezado(g2);
        y = dibujarEtapas(g2, y);
        y = dibujarAhora(g2, y);
        if (historia.getEtapa() == Etapa.FINAL) {
            y = dibujarFinal(g2, y);
            dibujarJornadas(g2, y, historia.cantidadJornadas(), "LAS TRES JORNADAS");
            return;
        }
        Jornada j = historia.getJornada();
        if (j != null) {
            y = dibujarTabla(g2, j, y);
            if (j.isTerminada()) {
                y = dibujarDinero(g2, j, y);
            }
        }
        dibujarJornadas(g2, y, historia.getNumero() - 1, "JORNADAS ANTERIORES");
    }

    // --- Sin historia: cómo se juega ---

    private void dibujarPresentacion(Graphics2D g2) {
        int y = 40;
        g2.setFont(Tema.SUBTITULO);
        g2.setColor(Tema.TEXTO);
        g2.drawString("Bienvenido a " + Simulador.AEROLINEA, MARGEN, y);
        y = escribir(g2, y + 28, Tema.TEXTO_SUAVE,
                "Trabajas " + Historia.JORNADAS + " jornadas en la aerolínea. Cada jornada es un vuelo completo, de principio a fin:");

        int ancho = anchoEtapa(ETAPAS.length);
        int x = MARGEN;
        for (int i = 0; i < ETAPAS.length; i++) {
            dibujarEtapa(g2, x, y + 8, ancho, i + ". " + ETAPAS[i], 0);
            g2.setFont(Tema.PEQUENA);
            g2.setColor(Tema.TEXTO_SUAVE);
            for (int k = 0; k < QUE[i].length; k++) {
                dibujarTextoCentrado(g2, QUE[i][k], x + ancho / 2, y + 8 + ALTO_ETAPA + 14 + k * 16);
            }
            if (i < ETAPAS.length - 1) {
                dibujarFlecha(g2, x + ancho + 5, y + 8 + ALTO_ETAPA / 2, x + ancho + SEPARACION_ETAPAS - 5,
                        y + 8 + ALTO_ETAPA / 2);
            }
            x += ancho + SEPARACION_ETAPAS;
        }

        y = escribir(g2, y + ALTO_ETAPA + 80, Tema.TEXTO_SUAVE,
                "Los precios de cada clase y la hora de salida deciden cuántos tiquetes se venden: en las horas pico se",
                "vende más, pero la pista de El Dorado está llena y el avión puede esperar en tierra (y esperar cuesta).",
                "Con los que viajan se gasta más o menos combustible: si cargas de menos, el tanque se vacía antes de",
                "llegar y toca un aterrizaje de emergencia, que sale caro y espanta a los clientes de la jornada",
                "siguiente; si cargas de más, lo pagas igual.",
                "",
                "Desde la segunda jornada, el índice de destinos amanece desequilibrado: hay que rotarlo hasta que vuelva a",
                "ser un AVL. A mano es gratis; el técnico cobra por cada nivel de altura que le sobre.",
                "",
                "El destino se elige en el mapa de rutas: la ruta es la más corta en horas desde Bogotá (Dijkstra). Cada",
                "jornada amanecen rutas cerradas (tormentas, huelgas...) y hay que dar la vuelta, con escalas: en cada",
                "una se vuelve a llenar el tanque, pero las horas de más y el tiempo en tierra también se pagan.",
                "",
                "Migración no atiende a todos los que compraron, sino a una muestra: del " + historia.porcentajeMuestra(1)
                        + " % el primer día al " + historia.porcentajeMuestra(Historia.JORNADAS) + " % el",
                "último. Lo que decides con ella se extiende a todo el vuelo: si de 10 pasajeros apruebas a 9, viaja",
                "el 90 % de los que compraron, en asientos al azar de cualquier clase. A los rechazados se les devuelve",
                "el tiquete, y por cada uno que dejes pasar sin papeles en regla hay multa.",
                "",
                "Después del abordaje, tú vuelas: el radar avisa lo que viene y hay que esquivarlo a tiempo. Si no, lo",
                "esquiva el copiloto, pero cobra por cada intervención. Y no vale maniobrar a lo loco: cada maniobra",
                "sin alerta gasta combustible: se puede ir la reserva y, si se vacía el tanque, aterrizaje de emergencia.",
                "",
                "Al terminar la tercera jornada, la aerolínea decide tu futuro según tus aciertos.");
        escribir(g2, y + 16, Tema.TEXTO,
                "Pulsa «Empezar historia». Las demás secciones siguen funcionando por su cuenta (modo libre).");
    }

    // --- Arriba: la jornada y sus etapas ---

    private int dibujarEncabezado(Graphics2D g2) {
        int numero = Math.min(historia.getNumero(), Historia.JORNADAS);
        g2.setFont(Tema.SUBTITULO);
        g2.setColor(Tema.TEXTO);
        g2.drawString("Jornada " + numero + " de " + Historia.JORNADAS + " · " + historia.fecha().format(FORMATO_FECHA),
                MARGEN, 36);
        g2.setFont(Tema.NORMAL);
        g2.setColor(Tema.TEXTO_SUAVE);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(Simulador.AEROLINEA, ancho() - MARGEN - fm.stringWidth(Simulador.AEROLINEA), 36);
        String caja = "Caja: " + Dinero.corto(historia.caja());
        g2.setFont(Tema.NEGRITA);
        g2.setColor(historia.caja() < 0 ? Tema.PELIGRO : Tema.TEXTO);
        g2.drawString(caja, ancho() - MARGEN - g2.getFontMetrics().stringWidth(caja), 60);
        g2.setFont(Tema.NORMAL);
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawString("Hoy pasa por migración el " + historia.porcentajeMuestra() + " % de los que compraron.", MARGEN, 60);
        return 76;
    }

    private int dibujarEtapas(Graphics2D g2, int y) {
        Etapa actual = historia.getEtapa();
        Jornada j = historia.getJornada();
        int primera = primeraEtapa();
        int ancho = anchoEtapa(ETAPAS.length - primera);
        int x = MARGEN;
        for (int i = primera; i < ETAPAS.length; i++) {
            Etapa e = ETAPAS[i];
            // 2: terminada, 1: la actual, 0: por hacer
            int estado = actual == Etapa.FINAL || e.ordinal() < actual.ordinal() ? 2 : e == actual ? 1 : 0;
            dibujarEtapa(g2, x, y, ancho, (i - primera + 1) + ". " + e, estado);
            String[] avance = avance(e, j);
            g2.setFont(Tema.PEQUENA);
            g2.setColor(estado == 0 ? Tema.TEXTO_SUAVE : Tema.TEXTO);
            for (int k = 0; k < avance.length; k++) {
                dibujarTextoCentrado(g2, recortar(g2, avance[k], ancho + SEPARACION_ETAPAS - 4), x + ancho / 2,
                        y + ALTO_ETAPA + 14 + k * 16);
            }
            if (i < ETAPAS.length - 1) {
                dibujarFlecha(g2, x + ancho + 5, y + ALTO_ETAPA / 2, x + ancho + SEPARACION_ETAPAS - 5, y + ALTO_ETAPA / 2);
            }
            x += ancho + SEPARACION_ETAPAS;
        }
        return y + ALTO_ETAPA + 58;
    }

    /** Una etapa: en verde si terminó (2), en azul si es la actual (1) y en blanco si falta (0). */
    private void dibujarEtapa(Graphics2D g2, int x, int y, int ancho, String texto, int estado) {
        java.awt.Font fuente = ancho < 112 ? Tema.PEQUENA_NEGRITA : Tema.NEGRITA;
        // Con pixel art: el marco de la etapa según cómo va (por llegar, la actual o hecha)
        String sprite = estado == 2 ? "historia/etapa_hecha" : estado == 1 ? "historia/etapa_actual" : "historia/etapa";
        if (Sprites.marco(g2, sprite, x, y, ancho, ALTO_ETAPA)) {
            g2.setFont(fuente);
            g2.setColor(estado > 0 ? Tema.TEXTO_SOBRE_COLOR : Tema.TEXTO_SUAVE);
            dibujarTextoCentrado(g2, texto, x + ancho / 2, y + ALTO_ETAPA / 2);
            return;
        }
        if (estado > 0) {
            dibujarCaja(g2, x, y, ancho, ALTO_ETAPA, texto, estado == 2 ? Tema.EXITO : Tema.PRIMARIO, fuente);
            return;
        }
        g2.setColor(Tema.PANEL);
        g2.fillRoundRect(x, y, ancho, ALTO_ETAPA, 10, 10);
        g2.setColor(Tema.BORDE);
        g2.drawRoundRect(x, y, ancho, ALTO_ETAPA, 10, 10);
        g2.setFont(fuente);
        g2.setColor(Tema.TEXTO_SUAVE);
        dibujarTextoCentrado(g2, texto, x + ancho / 2, y + ALTO_ETAPA / 2);
    }

    /** El texto, cortado con «…» si no cabe en el ancho. */
    private static String recortar(Graphics2D g2, String texto, int ancho) {
        FontMetrics fm = g2.getFontMetrics();
        if (fm.stringWidth(texto) <= ancho) {
            return texto;
        }
        String corto = texto;
        while (corto.length() > 1 && fm.stringWidth(corto + "…") > ancho) {
            corto = corto.substring(0, corto.length() - 1);
        }
        return corto.trim() + "…";
    }

    /** Las líneas que van debajo de cada etapa: cómo va. */
    private String[] avance(Etapa e, Jornada j) {
        return switch (e) {
            case INDICE -> {
                if (historia.getEtapa() == Etapa.INDICE) {
                    yield new String[] {"altura " + destinos.getIndice().altura(),
                        historia.isTecnicoLlamado() ? "con el técnico"
                                : destinos.getRotacionesAMano() + " a mano"};
                }
                int aMano = j != null ? j.getRotacionesAMano() : destinos.getRotacionesAMano();
                long tecnico = j != null ? j.getCostoIndice() : historia.isTecnicoLlamado() ? historia.costoTecnico() : 0;
                yield new String[] {aMano + " a mano", tecnico > 0 ? "y el técnico" : "sin técnico"};
            }
            case PISTA -> {
                if (j != null) {
                    ModuloPista.Despegue d = j.getDespegue();
                    yield new String[] {"pidió las " + ModuloPista.hora(j.getFranjaPedida()),
                        d == null ? "demanda " + LienzoPista.porcentaje(j.getFactorDemanda())
                                : d.retraso() == 0 ? "salió a tiempo" : d.retraso() + " min tarde"};
                }
                yield new String[] {"salida " + ModuloPista.hora(pista.getPedida())
                    + (historia.getEtapa() == Etapa.PISTA ? ", sin confirmar" : ""),
                    "demanda " + LienzoPista.porcentaje(pista.factorDemanda())};
            }
            case DESTINO -> {
                Destino destino = j != null ? j.getDestino() : destinos.getDestino();
                Ruta ruta = j != null ? j.getRuta() : rutas.getRuta();
                String como = ruta == null ? "sin camino"
                        : ruta.esDirecta() ? Dinero.numero(destino.distanciaKm()) + " km"
                        : ruta.escalas() + (ruta.escalas() == 1 ? " escala, " : " escalas, ") + Dinero.decimal(ruta.horasTotales()) + " h";
                yield new String[] {destino.toString(), como + (historia.getEtapa() == Etapa.DESTINO ? ", sin confirmar" : "")};
            }
            case ASIENTOS -> j != null
                    ? new String[] {j.getModelo(), "vendió " + j.totalVendidos() + "/" + j.capacidad()}
                    : asientos.hayModelo() && historia.getEtapa() == Etapa.ASIENTOS
                            ? new String[] {asientos.getModelo().nombre(), "sin confirmar"}
                            : new String[0];
            case MIGRACION -> {
                if (j == null) {
                    yield new String[] {"muestra del " + historia.porcentajeMuestra() + " %"};
                }
                if (!j.migracionCerrada()) {
                    yield new String[] {"faltan " + historia.faltanEnMigracion() + "/" + j.tamanoMuestra()};
                }
                yield new String[] {"aprobó " + j.totalAprobados() + "/" + j.tamanoMuestra()};
            }
            case ABORDAJE -> {
                if (j == null || !j.migracionCerrada()) {
                    yield new String[0];
                }
                if (historia.getEtapa() == Etapa.ABORDAJE && abordaje.hayPasajeros()) {
                    yield new String[] {"a bordo " + abordaje.cantidadAbordados() + "/" + abordaje.total()};
                }
                yield new String[] {"viajan " + j.totalABordo() + "/" + j.capacidad()};
            }
            case VUELO -> {
                if (j != null && j.yaVolo() && j.getLlegada() == Jornada.Llegada.EMERGENCIA) {
                    yield new String[] {"¡emergencia!", "a " + Dinero.numero(j.getKmQueFaltaron()) + " km"};
                }
                if (j != null && j.yaVolo()) {
                    yield new String[] {"esquivó " + j.getEsquivados() + "/" + j.getObstaculos(),
                        j.getIntervenciones() == 0 ? "sin el copiloto" : "copiloto: " + j.getIntervenciones()};
                }
                if (historia.getEtapa() == Etapa.VUELO) {
                    yield new String[] {"en vuelo: " + Math.round(vuelo.progreso() * 100) + " %",
                        "copiloto: " + vuelo.getIntervenciones()};
                }
                yield new String[0];
            }
            case BALANCE -> j != null && j.isTerminada()
                    ? new String[] {j.ganancia() >= 0 ? "ganó" : "perdió", Dinero.corto(Math.abs(j.ganancia()))}
                    : new String[0];
            case FINAL -> new String[0];
        };
    }

    private int dibujarAhora(Graphics2D g2, int y) {
        dibujarCaja(g2, MARGEN, y, ancho() - 2 * MARGEN, 34, "Ahora: " + historia.pendiente(), Tema.MENU_FONDO);
        return y + 34 + 30;
    }

    // --- La tabla de la jornada ---

    private int dibujarTabla(Graphics2D g2, Jornada j, int y) {
        boolean cerrada = j.migracionCerrada();
        dibujarEtiqueta(g2, j.isTerminada() ? "BALANCE DE LA JORNADA" : "LA JORNADA HASTA AHORA", MARGEN, y);
        y += 22;

        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.TEXTO);
        g2.drawString("Zona", MARGEN, y);
        for (int c = 0; c < COLUMNAS.length; c++) {
            g2.drawString(COLUMNAS[c], xColumna(c), y);
        }
        g2.setColor(Tema.BORDE);
        g2.drawLine(MARGEN, y + 8, xColumna(COLUMNAS.length - 1) + ANCHO_COLUMNA, y + 8);

        for (Grupo g : Grupo.values()) {
            y += ALTO_FILA;
            g2.setColor(LienzoAbordaje.colorDe(g));
            g2.fillOval(MARGEN, y - 11, 12, 12);
            g2.setFont(Tema.NORMAL);
            g2.setColor(Tema.TEXTO);
            g2.drawString(g.toString(), MARGEN + 20, y);
            int[] valores = {j.asientos(g), j.vendidos(g), j.enMuestra(g), j.aprobados(g), j.aBordo(g),
                j.asientos(g) - j.aBordo(g)};
            for (int c = 0; c < valores.length; c++) {
                // Lo que sale de las decisiones se sabe al terminar la migración
                g2.drawString(c < COLUMNAS_FIJAS || cerrada ? String.valueOf(valores[c]) : "–", xColumna(c), y);
            }
        }

        y += ALTO_FILA;
        g2.setColor(Tema.BORDE);
        g2.drawLine(MARGEN, y - 18, xColumna(COLUMNAS.length - 1) + ANCHO_COLUMNA, y - 18);
        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.TEXTO);
        g2.drawString("Total", MARGEN + 20, y);
        int[] totales = {j.capacidad(), j.totalVendidos(), j.tamanoMuestra(), j.totalAprobados(), j.totalABordo(),
            j.capacidad() - j.totalABordo()};
        for (int c = 0; c < totales.length; c++) {
            g2.drawString(c < COLUMNAS_FIJAS || cerrada ? String.valueOf(totales[c]) : "–", xColumna(c), y);
        }

        if (!cerrada) {
            return escribir(g2, y + 28, Tema.TEXTO_SUAVE,
                    "Cuando decidas sobre toda la muestra, en el vuelo viaja la misma proporción de aprobados.") + 12;
        }
        y = escribir(g2, y + 28, Tema.TEXTO, String.format("Migración: rechazaste a %d · %d %s y %d %s"
                + " · decomisos: %d · ocupación del vuelo: %d %%", j.tamanoMuestra() - j.totalAprobados(), j.getAciertos(),
                j.getAciertos() == 1 ? "acierto" : "aciertos", j.getErrores(), j.getErrores() == 1 ? "error" : "errores",
                j.getDecomisados(), j.ocupacion()));
        return escribir(g2, y, Tema.TEXTO_SUAVE,
                "Viajan = vendidos × aprobados ÷ muestra (redondeado): los aprobados en sus asientos y los demás al azar,",
                "de cualquier clase. Los asientos de los rechazados y los que no se vendieron van vacíos.") + 12;
    }

    private static int xColumna(int c) {
        return MARGEN + ANCHO_ZONA + c * ANCHO_COLUMNA;
    }

    // --- El dinero de la jornada ---

    private int dibujarDinero(Graphics2D g2, Jornada j, int y) {
        dibujarEtiqueta(g2, "DINERO DE LA JORNADA", MARGEN, y);
        y += 24;
        y = cuenta(g2, y, "Tiquetes de los " + j.totalABordo() + " que viajaron", j.getIngresos(), false);
        Ruta ruta = j.getRuta();
        y = cuenta(g2, y, "Combustible (" + Dinero.litros(j.getLitros()) + " cargados" + (j.getLitrosRecargados() > 0
                ? " + " + Dinero.litros(j.getLitrosRecargados()) + " en las escalas" : "") + ")", -j.costoCombustible(), false);
        y = cuenta(g2, y, "Operación (" + Dinero.decimal(ruta.horasDeVuelo()) + " h de vuelo" + (ruta.esDirecta() ? ""
                : " + " + ruta.escalas() + (ruta.escalas() == 1 ? " escala" : " escalas")) + ")", -j.costoOperacion(), false);
        ModuloPista.Despegue despegue = j.getDespegue();
        if (despegue != null && despegue.retraso() > 0) {
            y = cuenta(g2, y, "Espera en la pista (" + despegue.retraso() + " min" + (despegue.llovio() ? ", llovió" : "")
                    + (despegue.retraso() >= Economia.RETRASO_CON_COMPENSACION ? ", con compensación" : "") + ")",
                    -j.getCostoRetraso(), false);
        }
        if (j.getCostoIndice() > 0) {
            y = cuenta(g2, y, "Técnico del índice (" + j.getNivelesCobrados() + " niveles de más)", -j.getCostoIndice(), false);
        }
        if (j.getMultas() > 0) {
            String porque = j.totalIndebidos() > 0 && j.getErroresDeProcedimiento() > 0
                    ? j.totalIndebidos() + " no debían pasar y " + j.getErroresDeProcedimiento() + " de procedimiento"
                    : j.totalIndebidos() > 0 ? j.totalIndebidos() + " no debían pasar"
                    : j.getErroresDeProcedimiento() + " de procedimiento";
            y = cuenta(g2, y, "Multas de migración (" + porque + ")", -j.getMultas(), false);
        }
        if (j.getCobroCopiloto() > 0) {
            y = cuenta(g2, y, "El copiloto (" + j.getIntervenciones() + (j.getIntervenciones() == 1 ? " intervención)" : " intervenciones)"),
                    -j.getCobroCopiloto(), false);
        }
        if (j.getLlegada() != Jornada.Llegada.CON_RESERVA) {
            y = cuenta(g2, y, j.getLlegada().toString(), -j.getCostoLlegada(), false);
        }
        g2.setColor(Tema.BORDE);
        g2.drawLine(MARGEN, y - 14, MARGEN + ANCHO_CUENTA, y - 14);
        y = cuenta(g2, y + 4, j.ganancia() >= 0 ? "Ganancia" : "Pérdida", j.ganancia(), true);

        // El combustible, en una línea (si no alcanzó, se gastó todo y el avión bajó antes)
        boolean emergencia = j.getLlegada() == Jornada.Llegada.EMERGENCIA;
        String tramos = ruta.esDirecta() ? "" : " en " + ruta.tramos() + " tramos";
        String combustible;
        if (emergencia) {
            Destino parada = j.getParadaQueNoAlcanzo();
            combustible = "Aterrizaje de emergencia: el tanque (" + Dinero.litros(j.getLitros()) + ") se vació a "
                    + Dinero.numero(j.getKmQueFaltaron()) + " km de " + parada.ciudad()
                    + (parada.equals(j.getDestino()) ? "" : " (una escala)") + "; para llegar faltaban "
                    + Dinero.litros(j.getLitrosFaltantes()) + ".";
        } else if (j.getTramoSinReserva() >= 0) {
            int t = j.getTramoSinReserva();
            combustible = j.getLlegada() + (ruta.esDirecta() ? "" : " en " + ruta.parada(t).codigo() + " → "
                    + ruta.parada(t + 1).codigo()) + ": sobraron " + Dinero.litros(j.getSobraronSinReserva())
                    + " y la reserva era de " + Dinero.litros(j.getReservaSinReserva()) + ".";
        } else {
            combustible = j.getLlegada() + ": se gastaron " + Dinero.litros(j.getLitrosGastados()) + tramos
                    + " y al llegar sobraron " + Dinero.litros(j.getLitrosAlLlegar()) + ".";
        }
        y = escribir(g2, y + 6, j.getLlegada() == Jornada.Llegada.CON_RESERVA ? Tema.TEXTO_SUAVE : Tema.PELIGRO,
                combustible);
        // La mala prensa: la de la jornada anterior (ya se vendió menos) y la que viene
        int prensa = (int) Math.round(Economia.MALA_PRENSA * 100);
        if (j.getConfianza() < 1) {
            y = escribir(g2, y, Tema.PELIGRO, "Por el aterrizaje de emergencia de la jornada anterior, se vendieron un "
                    + Math.round((1 - j.getConfianza()) * 100) + " % menos tiquetes.");
        }
        if (emergencia && j.getNumero() < Historia.JORNADAS) {
            y = escribir(g2, y, Tema.PELIGRO, "La noticia espanta a los clientes: en la próxima jornada se venderá un "
                    + prensa + " % menos.");
        }

        // El vuelo, la pista y el índice, en una línea cada uno
        if (j.yaVolo()) {
            y = escribir(g2, y, j.getIntervenciones() == 0 && j.getManiobrasSinAlerta() == 0 ? Tema.TEXTO_SUAVE : Tema.TEXTO,
                    "Vuelo: esquivaste " + j.getEsquivados() + " de " + j.getObstaculos() + " obstáculos"
                    + (j.getIntervenciones() == 0 ? ", sin ayuda del copiloto"
                            : "; el copiloto intervino " + j.getIntervenciones() + (j.getIntervenciones() == 1 ? " vez" : " veces")
                                    + " (cobró " + Dinero.corto(j.getCobroCopiloto()) + ")")
                    + (j.getManiobrasSinAlerta() == 0 ? "." : "; maniobraste " + j.getManiobrasSinAlerta()
                            + (j.getManiobrasSinAlerta() == 1 ? " vez" : " veces") + " sin alerta y gastaste "
                            + Dinero.litros(j.getLitrosManiobras()) + " (ya contados arriba)."));
        }
        if (despegue != null) {
            y = escribir(g2, y, Tema.TEXTO_SUAVE, "Pista: pidió salir a las " + ModuloPista.hora(despegue.pedida())
                    + " (demanda " + LienzoPista.porcentaje(j.getFactorDemanda()) + ") y salió "
                    + (despegue.salida() >= ModuloPista.FRANJAS ? "al cierre" : "a las " + ModuloPista.hora(despegue.salida()))
                    + (despegue.retraso() == 0 ? ", a tiempo" : "") + (despegue.llovio() ? "; llovió en la pista." : "."));
        }
        if (j.getAveriaIndice() != null) {
            y = escribir(g2, y, Tema.TEXTO_SUAVE, "Índice (una rama cargada " + j.getAveriaIndice() + "): " + j.getRotacionesAMano()
                    + " rotaciones a mano" + (j.getCostoIndice() > 0 || j.getRotacionesDelTecnico() > 0
                            ? " y " + j.getRotacionesDelTecnico() + " del técnico." : ", sin técnico."));
        }
        return y + 12;
    }

    /** Una línea de dinero: el concepto a la izquierda y la cifra (verde si suma, roja si resta) a la derecha. */
    private int cuenta(Graphics2D g2, int y, String concepto, long valor, boolean total) {
        g2.setFont(total ? Tema.NEGRITA : Tema.NORMAL);
        g2.setColor(Tema.TEXTO);
        g2.drawString(concepto, MARGEN, y);
        String cifra = (valor > 0 && !total ? "+" : "") + Dinero.corto(valor);
        g2.setFont(Tema.NEGRITA);
        g2.setColor(valor >= 0 ? Tema.EXITO : Tema.PELIGRO);
        g2.drawString(cifra, MARGEN + ANCHO_CUENTA - g2.getFontMetrics().stringWidth(cifra), y);
        return y + 22;
    }

    // --- Abajo: las jornadas anteriores y el final ---

    /** Una línea por cada una de las primeras {@code cuantas} jornadas. */
    private void dibujarJornadas(Graphics2D g2, int y, int cuantas, String titulo) {
        if (cuantas <= 0) {
            return;
        }
        dibujarEtiqueta(g2, titulo, MARGEN, y);
        y += 22;
        for (int k = 0; k < cuantas; k++) {
            Jornada j = historia.jornada(k);
            y = escribir(g2, y, Tema.TEXTO, String.format("Jornada %d · %s en un %s · viajaron %d de %d · %d de %d"
                    + " aciertos · %s %s", j.getNumero(), j.getDestino().ciudad(), j.getModelo(), j.totalABordo(),
                    j.capacidad(), j.getAciertos(), j.getAciertos() + j.getErrores(),
                    j.ganancia() >= 0 ? "ganó" : "perdió", Dinero.corto(Math.abs(j.ganancia()))));
        }
    }

    private int dibujarFinal(Graphics2D g2, int y) {
        Final f = historia.getFinal();
        Color color = colorDe(f);
        int ancho = ancho() - 2 * MARGEN;
        g2.setColor(color);
        g2.fillRoundRect(MARGEN, y, ancho, 76, 12, 12);
        g2.setColor(Color.WHITE);
        g2.setFont(Tema.SUBTITULO);
        g2.drawString("Final: " + f.getTitulo(), MARGEN + 16, y + 30);
        g2.setFont(Tema.NORMAL);
        g2.drawString(f.getDescripcion(), MARGEN + 16, y + 56);

        int aciertos = historia.aciertos();
        int decisiones = historia.decisiones();
        y = escribir(g2, y + 76 + 26, Tema.TEXTO, String.format("Aciertos en migración: %d de %d (%d %%)", aciertos,
                decisiones, decisiones == 0 ? 0 : Math.round(100f * aciertos / decisiones)));
        y = escribir(g2, y, historia.caja() < 0 ? Tema.PELIGRO : Tema.TEXTO, "Caja de la aerolínea: "
                + Dinero.corto(historia.caja()) + " (empezó con " + Dinero.corto(Economia.CAPITAL_INICIAL) + ")");
        return escribir(g2, y, Tema.TEXTO_SUAVE,
                "Por ahora el final depende solo de los aciertos; más adelante contarán también el dinero y los eventos.") + 16;
    }

    // --- Ayudantes ---

    /** Color de cada final: verde el mejor, naranja el del medio y rojo el peor. */
    static Color colorDe(Final f) {
        return switch (f) {
            case ASCENSO -> Tema.EXITO;
            case SIGUES -> Tema.ADVERTENCIA;
            case DESPIDO -> Tema.PELIGRO;
        };
    }

    /** Escribe una línea debajo de otra desde y (la base de la primera) y devuelve la base de la siguiente. */
    private int escribir(Graphics2D g2, int y, Color color, String... lineas) {
        g2.setFont(Tema.NORMAL);
        g2.setColor(color);
        for (String linea : lineas) {
            g2.drawString(linea, MARGEN, y);
            y += 20;
        }
        return y;
    }

    private void dibujarEtiqueta(Graphics2D g2, String texto, int x, int y) {
        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawString(texto, x, y);
    }
}
