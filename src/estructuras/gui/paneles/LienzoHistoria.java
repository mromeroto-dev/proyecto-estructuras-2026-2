package estructuras.gui.paneles;

import estructuras.gui.Tema;
import estructuras.gui.componentes.PanelLienzo;
import estructuras.modelo.Grupo;
import estructuras.simulacion.Historia;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.Historia.Final;
import estructuras.simulacion.Jornada;
import estructuras.simulacion.ModuloAbordaje;
import estructuras.simulacion.ModuloAsientos;
import estructuras.simulacion.Simulador;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.time.format.DateTimeFormatter;

/**
 * Dibujo del modo historia. Sin historia, explica cómo se juega. Con una
 * historia en curso muestra, de arriba hacia abajo: la jornada y su fecha;
 * las cuatro etapas (las terminadas en verde y la actual en azul), cada una
 * con su avance; qué hay que hacer ahora; la tabla de la jornada por zonas
 * (asientos, muestra, aprobados, rechazados, cuántos viajan y cuántos asientos
 * van vacíos); y las jornadas anteriores. Al terminar, el final.
 */
class LienzoHistoria extends PanelLienzo {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final int MARGEN = 20;
    private static final int ANCHO_ETAPA = 150;
    private static final int ALTO_ETAPA = 40;
    private static final int SEPARACION_ETAPAS = 40;  // con la flecha en medio
    private static final int ALTO_FILA = 26;          // de la tabla
    private static final int ANCHO_ZONA = 180;        // primera columna de la tabla
    private static final int ANCHO_COLUMNA = 96;      // las demás

    /** Las etapas de una jornada, en orden (el final no es una etapa de la jornada). */
    private static final Etapa[] ETAPAS = {Etapa.ASIENTOS, Etapa.MIGRACION, Etapa.ABORDAJE, Etapa.BALANCE};
    private static final String[] COLUMNAS = {"Asientos", "Muestra", "Aprobados", "Rechazados", "Viajan", "Vacíos"};

    private final Historia historia;
    private final ModuloAsientos asientos;
    private final ModuloAbordaje abordaje;

    LienzoHistoria(Simulador simulador) {
        super("");
        historia = simulador.getHistoria();
        asientos = simulador.getAsientos();
        abordaje = simulador.getAbordaje();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(MARGEN * 2 + ANCHO_ZONA + COLUMNAS.length * ANCHO_COLUMNA, 640);
    }

    @Override
    protected void dibujar(Graphics2D g2) {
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
                "Trabajas " + Historia.JORNADAS + " jornadas en la aerolínea. Cada jornada es un vuelo completo, en cuatro pasos:");

        String[] que = {"eliges el avión", "atiendes una muestra", "suben los que viajan", "el resumen del día"};
        int x = MARGEN;
        for (int i = 0; i < ETAPAS.length; i++) {
            dibujarEtapa(g2, x, y + 8, (i + 1) + ". " + ETAPAS[i], 0);
            g2.setFont(Tema.PEQUENA);
            g2.setColor(Tema.TEXTO_SUAVE);
            dibujarTextoCentrado(g2, que[i], x + ANCHO_ETAPA / 2, y + 8 + ALTO_ETAPA + 14);
            if (i < ETAPAS.length - 1) {
                dibujarFlecha(g2, x + ANCHO_ETAPA + 8, y + 8 + ALTO_ETAPA / 2,
                        x + ANCHO_ETAPA + SEPARACION_ETAPAS - 8, y + 8 + ALTO_ETAPA / 2);
            }
            x += ANCHO_ETAPA + SEPARACION_ETAPAS;
        }

        y = escribir(g2, y + ALTO_ETAPA + 64, Tema.TEXTO_SUAVE,
                "Migración no atiende a todo el avión, sino a una muestra: del 5 % de los asientos el primer día",
                "al 10 % el último, repartida entre las zonas. Lo que decides con ella se extiende a toda su zona:",
                "si de 10 pasajeros de económica apruebas a 9, viaja el 90 % de los asientos de económica. Los",
                "asientos de los que rechazas van vacíos.",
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
        g2.drawString(Simulador.AEROLINEA, getWidth() - MARGEN - fm.stringWidth(Simulador.AEROLINEA), 36);
        g2.drawString("Hoy pasa por migración el " + historia.porcentajeMuestra() + " % de los asientos.", MARGEN, 60);
        return 76;
    }

    private int dibujarEtapas(Graphics2D g2, int y) {
        Etapa actual = historia.getEtapa();
        Jornada j = historia.getJornada();
        int x = MARGEN;
        for (int i = 0; i < ETAPAS.length; i++) {
            Etapa e = ETAPAS[i];
            // 2: terminada, 1: la actual, 0: por hacer
            int estado = actual == Etapa.FINAL || e.ordinal() < actual.ordinal() ? 2 : e == actual ? 1 : 0;
            dibujarEtapa(g2, x, y, (i + 1) + ". " + e, estado);
            String[] avance = avance(e, j);
            g2.setFont(Tema.PEQUENA);
            g2.setColor(estado == 0 ? Tema.TEXTO_SUAVE : Tema.TEXTO);
            for (int k = 0; k < avance.length; k++) {
                dibujarTextoCentrado(g2, avance[k], x + ANCHO_ETAPA / 2, y + ALTO_ETAPA + 14 + k * 16);
            }
            if (i < ETAPAS.length - 1) {
                dibujarFlecha(g2, x + ANCHO_ETAPA + 8, y + ALTO_ETAPA / 2, x + ANCHO_ETAPA + SEPARACION_ETAPAS - 8,
                        y + ALTO_ETAPA / 2);
            }
            x += ANCHO_ETAPA + SEPARACION_ETAPAS;
        }
        return y + ALTO_ETAPA + 58;
    }

    /** Una etapa: en verde si terminó (2), en azul si es la actual (1) y en blanco si falta (0). */
    private void dibujarEtapa(Graphics2D g2, int x, int y, String texto, int estado) {
        if (estado > 0) {
            dibujarCaja(g2, x, y, ANCHO_ETAPA, ALTO_ETAPA, texto, estado == 2 ? Tema.EXITO : Tema.PRIMARIO);
            return;
        }
        g2.setColor(Tema.PANEL);
        g2.fillRoundRect(x, y, ANCHO_ETAPA, ALTO_ETAPA, 10, 10);
        g2.setColor(Tema.BORDE);
        g2.drawRoundRect(x, y, ANCHO_ETAPA, ALTO_ETAPA, 10, 10);
        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.TEXTO_SUAVE);
        dibujarTextoCentrado(g2, texto, x + ANCHO_ETAPA / 2, y + ALTO_ETAPA / 2);
    }

    /** Las líneas que van debajo de cada etapa: cómo va. */
    private String[] avance(Etapa e, Jornada j) {
        return switch (e) {
            case ASIENTOS -> j != null
                    ? new String[] {j.getModelo(), j.capacidad() + " asientos"}
                    : asientos.hayModelo()
                            ? new String[] {asientos.getModelo().nombre(), asientos.capacidad() + " asientos, sin confirmar"}
                            : new String[] {"sin elegir"};
            case MIGRACION -> {
                if (j == null) {
                    yield new String[] {"muestra del " + historia.porcentajeMuestra() + " %"};
                }
                if (!j.migracionCerrada()) {
                    yield new String[] {"faltan " + historia.faltanEnMigracion() + " de " + j.tamanoMuestra()};
                }
                yield new String[] {"aprobaste a " + j.totalAprobados() + " de " + j.tamanoMuestra()};
            }
            case ABORDAJE -> {
                if (j == null || !j.migracionCerrada()) {
                    yield new String[0];
                }
                if (historia.getEtapa() == Etapa.ABORDAJE && abordaje.hayPasajeros()) {
                    yield new String[] {"a bordo " + abordaje.cantidadAbordados() + " de " + abordaje.total()};
                }
                yield new String[] {"viajan " + j.totalABordo() + " de " + j.capacidad()};
            }
            case BALANCE -> j != null && j.isTerminada()
                    ? new String[] {"ocupación del " + j.ocupacion() + " %"}
                    : new String[0];
            case FINAL -> new String[0];
        };
    }

    private int dibujarAhora(Graphics2D g2, int y) {
        dibujarCaja(g2, MARGEN, y, getWidth() - 2 * MARGEN, 34, "Ahora: " + historia.pendiente(), Tema.MENU_FONDO);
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
            int[] valores = {j.asientos(g), j.enMuestra(g), j.aprobados(g), j.rechazados(g), j.aBordo(g),
                j.asientos(g) - j.aBordo(g)};
            for (int c = 0; c < valores.length; c++) {
                // Lo que sale de las decisiones se sabe al terminar la migración
                g2.drawString(c < 2 || cerrada ? String.valueOf(valores[c]) : "–", xColumna(c), y);
            }
        }

        y += ALTO_FILA;
        g2.setColor(Tema.BORDE);
        g2.drawLine(MARGEN, y - 18, xColumna(COLUMNAS.length - 1) + ANCHO_COLUMNA, y - 18);
        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.TEXTO);
        g2.drawString("Total", MARGEN + 20, y);
        int[] totales = {j.capacidad(), j.tamanoMuestra(), j.totalAprobados(), j.tamanoMuestra() - j.totalAprobados(),
            j.totalABordo(), j.capacidad() - j.totalABordo()};
        for (int c = 0; c < totales.length; c++) {
            g2.drawString(c < 2 || cerrada ? String.valueOf(totales[c]) : "–", xColumna(c), y);
        }

        if (!cerrada) {
            return escribir(g2, y + 28, Tema.TEXTO_SUAVE,
                    "Cuando decidas sobre toda la muestra, en cada zona viaja la misma proporción de aprobados.") + 12;
        }
        y = escribir(g2, y + 28, Tema.TEXTO, String.format("Migración: %d aciertos y %d errores · decomisos: %d"
                + " · ocupación del vuelo: %d %%", j.getAciertos(), j.getErrores(), j.getDecomisados(), j.ocupacion()));
        return escribir(g2, y, Tema.TEXTO_SUAVE,
                "En cada zona, viajan = asientos × aprobados ÷ muestra (redondeado).",
                "Los asientos de los rechazados van vacíos.") + 12;
    }

    private static int xColumna(int c) {
        return MARGEN + ANCHO_ZONA + c * ANCHO_COLUMNA;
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
            y = escribir(g2, y, Tema.TEXTO, String.format("Jornada %d · %s · viajaron %d de %d (%d %%) · %d de %d"
                    + " aciertos en migración", j.getNumero(), j.getModelo(), j.totalABordo(), j.capacidad(),
                    j.ocupacion(), j.getAciertos(), j.getAciertos() + j.getErrores()));
        }
    }

    private int dibujarFinal(Graphics2D g2, int y) {
        Final f = historia.getFinal();
        Color color = colorDe(f);
        int ancho = getWidth() - 2 * MARGEN;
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
