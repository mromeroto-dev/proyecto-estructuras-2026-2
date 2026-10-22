package estructuras.gui.paneles;

import estructuras.gui.Tema;
import estructuras.gui.componentes.PanelLienzo;
import estructuras.modelo.Expediente;
import estructuras.modelo.ObjetoMaleta;
import estructuras.modelo.Pasaporte;
import estructuras.simulacion.ModuloMigracion;
import estructuras.simulacion.ReglasMigracion;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.time.format.DateTimeFormatter;

/**
 * Dibujo del módulo de migración: la fila (cola) arriba, la ventanilla
 * con el pasaporte y el tiquete a la izquierda, la maleta y la mesa
 * (pilas) a la derecha y el manual del oficial abajo.
 */
class LienzoMigracion extends PanelLienzo {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final int MARGEN = 16;
    private static final int ANCHO_TARJETA = 236;
    private static final int ANCHO_FICHA = 72;
    private static final int ALTO_FICHA = 28;
    private static final int ALTO_OBJETO = 26;
    private static final int SEPARACION_OBJETO = 4;
    private static final int Y_SECCIONES = 104;
    private static final int ALTO_MANUAL = 136;

    private final ModuloMigracion migracion;

    LienzoMigracion(ModuloMigracion migracion) {
        super("");
        this.migracion = migracion;
    }

    @Override
    protected void dibujar(Graphics2D g2) {
        dibujarFila(g2);
        dibujarVentanilla(g2, MARGEN, Y_SECCIONES);

        int xPilas = MARGEN + ANCHO_TARJETA + 24;
        int anchoColumna = Math.min(180, (getWidth() - xPilas - MARGEN - 16) / 2);
        int yBase = getHeight() - ALTO_MANUAL - 26;
        dibujarMaleta(g2, xPilas, anchoColumna, yBase);
        dibujarMesa(g2, xPilas + anchoColumna + 16, anchoColumna, yBase);

        dibujarManual(g2, getHeight() - ALTO_MANUAL);
    }

    // --- Fila (cola) y marcador ---

    private void dibujarFila(Graphics2D g2) {
        int n = migracion.personasEnFila();
        dibujarEtiqueta(g2, "FILA (" + n + ")", MARGEN, 24);
        dibujarMarcador(g2, 24);

        int y = 34;
        if (n == 0) {
            g2.setFont(Tema.NORMAL);
            g2.setColor(Tema.TEXTO_SUAVE);
            g2.drawString("La fila está vacía", MARGEN, y + 19);
            return;
        }
        int caben = Math.max(1, (getWidth() - 2 * MARGEN + 6) / (ANCHO_FICHA + 6));
        int mostrar = n <= caben ? n : caben - 1;
        for (int i = 0; i < mostrar; i++) {
            int x = MARGEN + i * (ANCHO_FICHA + 6);
            Color color = i == 0 ? Tema.PRIMARIO_PRESIONADO : Tema.PRIMARIO;
            dibujarCaja(g2, x, y, ANCHO_FICHA, ALTO_FICHA, primerNombre(migracion.enFila(i)), color, Tema.PEQUENA);
        }
        if (mostrar < n) {
            int x = MARGEN + mostrar * (ANCHO_FICHA + 6);
            dibujarCaja(g2, x, y, ANCHO_FICHA, ALTO_FICHA, "+" + (n - mostrar), Tema.TEXTO_SUAVE);
        }
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        dibujarTextoCentrado(g2, "siguiente", MARGEN + ANCHO_FICHA / 2, y + ALTO_FICHA + 12);
    }

    private void dibujarMarcador(Graphics2D g2, int y) {
        String aciertos = "Aciertos " + migracion.getAciertos();
        String separador = "   ·   ";
        String errores = "Errores " + migracion.getErrores();
        g2.setFont(Tema.NEGRITA);
        FontMetrics fm = g2.getFontMetrics();
        int x = getWidth() - MARGEN - fm.stringWidth(aciertos + separador + errores);
        g2.setColor(Tema.EXITO);
        g2.drawString(aciertos, x, y);
        x += fm.stringWidth(aciertos);
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawString(separador, x, y);
        x += fm.stringWidth(separador);
        g2.setColor(migracion.getErrores() > 0 ? Tema.PELIGRO : Tema.TEXTO_SUAVE);
        g2.drawString(errores, x, y);
    }

    // --- Ventanilla: pasaporte y tiquete ---

    private void dibujarVentanilla(Graphics2D g2, int x, int y) {
        dibujarEtiqueta(g2, "VENTANILLA · hoy " + migracion.getFecha().format(FORMATO_FECHA), x, y);
        int yTarjeta = y + 10;
        Expediente e = migracion.getEnVentanilla();

        if (e == null) {
            g2.setColor(Tema.BORDE);
            g2.drawRoundRect(x, yTarjeta, ANCHO_TARJETA, 222, 10, 10);
            g2.setFont(Tema.NEGRITA);
            g2.setColor(Tema.TEXTO_SUAVE);
            dibujarTextoCentrado(g2, "Ventanilla libre", x + ANCHO_TARJETA / 2, yTarjeta + 100);
            g2.setFont(Tema.PEQUENA);
            dibujarTextoCentrado(g2, "Llama al siguiente de la fila", x + ANCHO_TARJETA / 2, yTarjeta + 122);
        } else {
            Pasaporte p = e.getPasaporte();
            int alto = dibujarTarjeta(g2, x, yTarjeta, "PASAPORTE", Tema.PRIMARIO_PRESIONADO, new String[] {
                "Nombre: " + p.getNombre(),
                "Número: " + p.getNumero(),
                "Nacionalidad: " + p.getNacionalidad(),
                "Vence: " + p.getVencimiento().format(FORMATO_FECHA),
                "Visa: " + (p.isTieneVisa() ? "Sí" : "No")
            });
            dibujarTarjeta(g2, x, yTarjeta + alto + 10, "TIQUETE", Tema.ADVERTENCIA, new String[] {
                "Nombre: " + e.getPasajero().getNombre(),
                "Clase: " + e.getPasajero().getClase()
            });
        }
    }

    /** Tarjeta con encabezado de color y líneas de texto. Devuelve su alto. */
    private int dibujarTarjeta(Graphics2D g2, int x, int y, String titulo, Color color, String[] lineas) {
        int alto = 26 + lineas.length * 20 + 10;
        g2.setColor(Tema.PANEL);
        g2.fillRoundRect(x, y, ANCHO_TARJETA, alto, 10, 10);
        g2.setColor(Tema.BORDE);
        g2.drawRoundRect(x, y, ANCHO_TARJETA, alto, 10, 10);
        dibujarCaja(g2, x, y, ANCHO_TARJETA, 26, titulo, color);

        g2.setFont(Tema.NORMAL);
        g2.setColor(Tema.TEXTO);
        for (int i = 0; i < lineas.length; i++) {
            g2.drawString(lineas[i], x + 10, y + 26 + 18 + i * 20);
        }
        return alto;
    }

    // --- Maleta y mesa (pilas) ---

    private void dibujarMaleta(Graphics2D g2, int x, int ancho, int yBase) {
        int n = migracion.objetosEnMaleta();
        dibujarEtiqueta(g2, "MALETA (" + n + ")", x, Y_SECCIONES);
        dibujarBase(g2, x, ancho, yBase);

        Expediente e = migracion.getEnVentanilla();
        if (e == null) {
            return;
        }
        if (!e.tieneMaleta()) {
            g2.setFont(Tema.PEQUENA);
            g2.setColor(Tema.TEXTO_SUAVE);
            dibujarTextoCentrado(g2, "Sin maleta", x + ancho / 2, yBase - 20);
            return;
        }
        if (migracion.maletaRevisada()) {
            g2.setFont(Tema.PEQUENA);
            g2.setColor(Tema.EXITO);
            g2.drawString("revisada", x, Y_SECCIONES + 16);
        }
        // Lo que no se ha sacado no se ve (en una pila solo se alcanza la cima);
        // lo que se revisó y se guardó de nuevo sí muestra su nombre
        for (int k = 0; k < n; k++) {
            ObjetoMaleta objeto = migracion.enMaleta(k);
            int y = yObjeto(yBase, n, k);
            if (objeto.isRevisado()) {
                Color color = k == 0 ? Tema.PRIMARIO_PRESIONADO : Tema.PRIMARIO;
                dibujarCaja(g2, x, y, ancho, altoObjeto(yBase, n), objeto.getNombre(), color, Tema.PEQUENA);
            } else {
                dibujarCaja(g2, x, y, ancho, altoObjeto(yBase, n), "?", Tema.TEXTO_SUAVE);
            }
        }
        dibujarCima(g2, x, ancho, yBase, n);
    }

    private void dibujarMesa(Graphics2D g2, int x, int ancho, int yBase) {
        int n = migracion.objetosEnMesa();
        dibujarEtiqueta(g2, "MESA (" + n + ")", x, Y_SECCIONES);
        dibujarBase(g2, x, ancho, yBase);
        for (int k = 0; k < n; k++) {
            Color color = k == 0 ? Tema.PRIMARIO_PRESIONADO : Tema.PRIMARIO;
            dibujarCaja(g2, x, yObjeto(yBase, n, k), ancho, altoObjeto(yBase, n), migracion.enMesa(k).getNombre(), color, Tema.PEQUENA);
        }
        dibujarCima(g2, x, ancho, yBase, n);
    }

    /** y del objeto k (k = 0 es la cima) en una pila de n objetos que se apoya en yBase. */
    private int yObjeto(int yBase, int n, int k) {
        return yBase - SEPARACION_OBJETO - (n - k) * (altoObjeto(yBase, n) + SEPARACION_OBJETO);
    }

    /** Alto de cada objeto: ALTO_OBJETO, o menos si son tantos que la pila no cabe. */
    private int altoObjeto(int yBase, int n) {
        int disponible = yBase - Y_SECCIONES - 30;
        return Math.max(12, Math.min(ALTO_OBJETO, disponible / Math.max(1, n) - SEPARACION_OBJETO));
    }

    private void dibujarBase(Graphics2D g2, int x, int ancho, int yBase) {
        g2.setColor(Tema.BORDE);
        g2.fillRect(x - 4, yBase, ancho + 8, 3);
    }

    private void dibujarCima(Graphics2D g2, int x, int ancho, int yBase, int n) {
        if (n > 0) {
            g2.setFont(Tema.PEQUENA);
            g2.setColor(Tema.TEXTO_SUAVE);
            dibujarTextoCentrado(g2, "cima", x + ancho / 2, yObjeto(yBase, n, 0) - 10);
        }
    }

    // --- Manual del oficial ---

    private void dibujarManual(Graphics2D g2, int y) {
        int x = MARGEN;
        int ancho = getWidth() - 2 * MARGEN;
        int alto = getHeight() - y - MARGEN;
        g2.setColor(Tema.FONDO);
        g2.fillRoundRect(x, y, ancho, alto, 10, 10);
        g2.setColor(Tema.BORDE);
        g2.drawRoundRect(x, y, ancho, alto, 10, 10);

        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.TEXTO);
        g2.drawString("MANUAL DEL OFICIAL", x + 10, y + 20);

        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        String conteo = "Aprobados " + migracion.cantidadAprobados() + " · Rechazados " + migracion.cantidadRechazados()
                + " · Decomisados " + migracion.cantidadDecomisados();
        g2.drawString(conteo, x + ancho - 10 - g2.getFontMetrics().stringWidth(conteo), y + 20);

        g2.setColor(Tema.TEXTO);
        int anchoTexto = ancho - 20;
        int yTexto = y + 38;
        yTexto = dibujarParrafo(g2, "Rechazar si: el pasaporte está vencido, el nombre no coincide con el del tiquete, "
                + "falta la visa (la necesitan: " + String.join(", ", ReglasMigracion.NECESITAN_VISA)
                + ") o lleva un objeto grave.", x + 10, yTexto, anchoTexto);
        yTexto = dibujarParrafo(g2, "Graves (rechazar): " + String.join(", ", ReglasMigracion.OBJETOS_GRAVES) + ".",
                x + 10, yTexto, anchoTexto);
        dibujarParrafo(g2, "Leves (decomisar y dejar pasar): " + String.join(", ", ReglasMigracion.OBJETOS_LEVES) + ".",
                x + 10, yTexto, anchoTexto);
    }

    /** Escribe el texto partiéndolo en líneas que quepan en anchoMax. Devuelve la y de la línea siguiente. */
    private int dibujarParrafo(Graphics2D g2, String texto, int x, int y, int anchoMax) {
        FontMetrics fm = g2.getFontMetrics();
        int interlineado = fm.getHeight() + 1;
        String linea = "";
        for (String palabra : texto.split(" ")) {
            String prueba = linea.isEmpty() ? palabra : linea + " " + palabra;
            if (fm.stringWidth(prueba) > anchoMax && !linea.isEmpty()) {
                g2.drawString(linea, x, y);
                y += interlineado;
                linea = palabra;
            } else {
                linea = prueba;
            }
        }
        g2.drawString(linea, x, y);
        return y + interlineado;
    }

    // --- Ayudantes ---

    private void dibujarEtiqueta(Graphics2D g2, String texto, int x, int y) {
        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawString(texto, x, y);
    }

    private static String primerNombre(Expediente e) {
        return e.getPasajero().getNombre().split(" ")[0];
    }
}
