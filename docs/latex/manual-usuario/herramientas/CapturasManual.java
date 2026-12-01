// Genera las capturas del manual de usuario (a doble resolución) en la carpeta que se le pase.
//
// Está en el paquete de los paneles para poder mover los lienzos como lo haría un clic (marcar un
// rango en la pista, acercarse a un país). Uso, desde la carpeta del proyecto:
//   javac -encoding UTF-8 -d out @<lista de src/**/*.java>   (o ejecutar run.bat una vez)
//   javac -encoding UTF-8 -cp out -d out docs/latex/manual-usuario/herramientas/CapturasManual.java
//   java -cp out estructuras.gui.paneles.CapturasManual docs/latex/manual-usuario/img
//
// Usa lo que haya en recursos/: para que salga la apariencia de siempre, conviene correrlo desde
// una copia del proyecto sin sprites propios en recursos/sprites/. Abre la ventana, la recorre sola
// (también una jornada entera del modo historia) y la cierra; tarda cerca de un minuto, porque
// espera a que las animaciones vayan por la mitad para capturarlas.

package estructuras.gui.paneles;

import estructuras.datos.Arreglo;
import estructuras.datos.Pila;
import estructuras.gui.Tema;
import estructuras.gui.VentanaPrincipal;
import estructuras.modelo.Clase;
import estructuras.modelo.Destino;
import estructuras.modelo.Expediente;
import estructuras.modelo.Figura;
import estructuras.modelo.Grupo;
import estructuras.modelo.ObjetoMaleta;
import estructuras.modelo.Pasajero;
import estructuras.modelo.Pasaporte;
import estructuras.modelo.Sexo;
import estructuras.simulacion.Historia;
import estructuras.simulacion.ModuloAbordaje;
import estructuras.simulacion.ModuloAsientos;
import estructuras.simulacion.ModuloDestinos;
import estructuras.simulacion.ModuloMigracion;
import estructuras.simulacion.ModuloVuelo;
import estructuras.simulacion.ReglasMigracion;
import estructuras.simulacion.Simulador;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.Random;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/** Genera las capturas del manual de usuario (a doble resolución). */
public class CapturasManual {

    static final int ESCALA = 2;
    static String dir;
    static Simulador s;
    static VentanaPrincipal v;
    static JComponent raiz;

    interface Accion {
        void correr() throws Exception;
    }

    /** Ejecuta la acción en el hilo de Swing y espera a que termine. */
    static void enSwing(Accion accion) throws Exception {
        Exception[] error = {null};
        SwingUtilities.invokeAndWait(() -> {
            try {
                accion.correr();
            } catch (Exception e) {
                error[0] = e;
            }
        });
        if (error[0] != null) {
            throw error[0];
        }
    }

    /** Espera (fuera del hilo de Swing) hasta que se cumpla la condición, como mucho unos segundos. */
    static void esperar(BooleanSupplier condicion, int maximoMs) throws Exception {
        long fin = System.currentTimeMillis() + maximoMs;
        boolean[] listo = {false};
        while (System.currentTimeMillis() < fin) {
            enSwing(() -> listo[0] = condicion.getAsBoolean());
            if (listo[0]) {
                return;
            }
            Thread.sleep(40);
        }
        throw new IllegalStateException("se acabó la espera");
    }

    static AbstractButton buscar(Container c, String texto) {
        for (Component h : c.getComponents()) {
            if (h instanceof AbstractButton b && texto.equals(b.getText()) && b.isShowing()) return b;
            if (h instanceof Container hc) {
                AbstractButton r = buscar(hc, texto);
                if (r != null) return r;
            }
        }
        return null;
    }

    /** Pulsa un botón que se esté viendo (del menú o de la sección abierta). */
    static void clic(String texto) {
        AbstractButton b = buscar(raiz, texto);
        if (b == null) throw new IllegalStateException("no encuentro el botón " + texto);
        b.doClick(0);
    }

    static JComponent buscarClase(Container c, String nombre) {
        for (Component h : c.getComponents()) {
            if (h.getClass().getSimpleName().equals(nombre) && h.isShowing()) return (JComponent) h;
            if (h instanceof Container hc) {
                JComponent r = buscarClase(hc, nombre);
                if (r != null) return r;
            }
        }
        return null;
    }

    static BufferedImage capturar(JComponent c) {
        c.validate();
        BufferedImage img = new BufferedImage(c.getWidth() * ESCALA, c.getHeight() * ESCALA, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.scale(ESCALA, ESCALA);
        c.printAll(g);
        g.dispose();
        return img;
    }

    /** La parte de un lienzo que se ve en su barra de desplazamiento. */
    static BufferedImage capturarVisible(JComponent lienzo) {
        Rectangle r = lienzo.getVisibleRect();
        BufferedImage img = capturar(lienzo);
        return img.getSubimage(r.x * ESCALA, r.y * ESCALA, r.width * ESCALA, r.height * ESCALA);
    }

    static void guardar(BufferedImage img, String nombre) throws Exception {
        ImageIO.write(img, "png", new File(dir, nombre + ".png"));
    }

    static void guardarVentana(String nombre) throws Exception {
        guardar(capturar(raiz), nombre);
    }

    /** Dibuja un círculo rojo numerado en (x, y), en coordenadas sin escalar. */
    static void marca(BufferedImage img, int numero, int x, int y) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.scale(ESCALA, ESCALA);
        int r = 12;
        g.setColor(Tema.PELIGRO);
        g.fillOval(x - r, y - r, 2 * r, 2 * r);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2f));
        g.drawOval(x - r, y - r, 2 * r, 2 * r);
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        FontMetrics fm = g.getFontMetrics();
        String t = String.valueOf(numero);
        g.drawString(t, x - fm.stringWidth(t) / 2, y - fm.getHeight() / 2 + fm.getAscent());
        g.dispose();
    }

    static Rectangle en(Component c, JComponent base) {
        return SwingUtilities.convertRectangle(c.getParent(), c.getBounds(), base);
    }

    /** Llama a un método privado de un panel o un lienzo (lo que haría un clic o un cuadro de diálogo). */
    static Object llamar(Object objeto, String metodo, Class<?>[] tipos, Object... argumentos) throws Exception {
        Method m = objeto.getClass().getDeclaredMethod(metodo, tipos);
        m.setAccessible(true);
        return m.invoke(objeto, argumentos);
    }

    static Object campo(Object objeto, String nombre) throws Exception {
        Field f = objeto.getClass().getDeclaredField(nombre);
        f.setAccessible(true);
        return f.get(objeto);
    }

    /** Expediente armado a mano; los objetos van del fondo a la cima. "tijeras" es leve, el resto permitidos. */
    static Expediente expediente(String nombre, Figura figura, String numero, String pais, Clase clase, LocalDate vence,
            String... objetos) {
        Pasajero p = new Pasajero(nombre, numero, pais, clase, false, figura);
        Pila<ObjetoMaleta> maleta = new Pila<>();
        for (String o : objetos) {
            maleta.apilar(new ObjetoMaleta(o, o.equals("tijeras") ? ObjetoMaleta.Tipo.PROHIBIDO_LEVE : ObjetoMaleta.Tipo.PERMITIDO));
        }
        return new Expediente(p, new Pasaporte(numero, nombre, pais, vence, false), maleta);
    }

    /** true si el pasajero en ventanilla debe ser aprobado (mismas reglas del manual). */
    static boolean debeAprobar(ModuloMigracion m, Expediente e, boolean hayGrave) {
        Pasaporte p = e.getPasaporte();
        return !(p.getVencimiento().isBefore(m.getFecha())
                || !p.getNombre().equals(e.getPasajero().getNombre())
                || (ReglasMigracion.necesitaVisa(p.getNacionalidad()) && !p.isTieneVisa())
                || hayGrave);
    }

    /** Vacía la maleta del de la ventanilla, decomisando los leves; dice si había uno grave. */
    static boolean revisarMaleta(ModuloMigracion m) {
        boolean grave = false;
        while (m.objetosEnMaleta() > 0) {
            ObjetoMaleta o = m.sacarObjeto();
            if (o.getTipo() == ObjetoMaleta.Tipo.PROHIBIDO_LEVE) {
                m.decomisar();
            }
            grave |= o.getTipo() == ObjetoMaleta.Tipo.PROHIBIDO_GRAVE;
        }
        return grave;
    }

    // --- Cada sección ---

    static void capturasInicio() throws Exception {
        Thread.sleep(1500); // la infografía arranca con su animación
        guardarVentana("inicio");
    }

    /** Índice: una rama averiada, de cerca, con un nodo en rojo elegido (salen sus botones para rotar). */
    static void capturasIndice() throws Exception {
        ModuloDestinos destinos = s.getDestinos();
        enSwing(() -> {
            clic("Índice");
            // Con una semilla fija, la rama averiada sale igual cada vez que se generan las capturas
            JComponent panel = buscarClase(raiz, "PanelIndice");
            Field azar = panel.getClass().getDeclaredField("azar");
            azar.setAccessible(true);
            azar.set(panel, new Random(7));
            clic("Desordenar una rama");
        });
        Thread.sleep(3200); // se ve todo el árbol y luego la cámara se acerca a la rama
        enSwing(() -> {
            LienzoIndice lienzo = (LienzoIndice) buscarClase(raiz, "LienzoIndice");
            var indice = destinos.getIndice();
            Arreglo<Destino> rama = destinos.getZonaAveriada();
            Destino elegido = null;
            for (int k = 0; k < rama.longitud(); k++) {
                Destino d = rama.obtener(k);
                if (Math.abs(indice.factorEquilibrio(d)) < 2) continue;
                Destino izq = indice.izquierdo(d), der = indice.derecho(d);
                boolean hijoRojo = (izq != null && Math.abs(indice.factorEquilibrio(izq)) >= 2)
                        || (der != null && Math.abs(indice.factorEquilibrio(der)) >= 2);
                if (!hijoRojo) {
                    elegido = d; // el rojo más profundo: el que se arregla primero
                    break;
                }
            }
            Field f = LienzoIndice.class.getDeclaredField("elegido");
            f.setAccessible(true);
            f.set(lienzo, elegido);
            @SuppressWarnings("unchecked")
            Consumer<Destino> alElegir = (Consumer<Destino>) campo(lienzo, "alElegir");
            alElegir.accept(elegido);
            lienzo.repaint();
        });
        Thread.sleep(300);
        enSwing(() -> {
            guardarVentana("indice");
            clic("Dejarlo equilibrado");
        });
    }

    /** Destinos: se busca Cartagena y el mapa se acerca a Colombia, con sus aeropuertos colgando. */
    static void capturasDestinos() throws Exception {
        enSwing(() -> {
            clic("Destinos");
            JComponent panel = buscarClase(raiz, "PanelDestinos");
            llamar(panel, "buscar", new Class<?>[] {String.class}, "Cartagena");
        });
        Thread.sleep(2200); // el zoom y el camino resaltado
        enSwing(() -> guardarVentana("destinos"));
        // De vuelta a Madrid, el destino de siempre
        enSwing(() -> {
            JComponent panel = buscarClase(raiz, "PanelDestinos");
            llamar(panel, "buscar", new Class<?>[] {String.class}, "Madrid");
        });
        Thread.sleep(1500);
    }

    /** Rutas: con Bogotá–Madrid y Bogotá–Lima cerradas, Dijkstra lleva a Madrid por Barcelona. */
    static void capturasRutas() throws Exception {
        enSwing(() -> {
            clic("Rutas");
            s.getRutas().cerrar("Bogotá", "Madrid", "por una tormenta");
            s.getRutas().cerrar("Bogotá", "Lima", "por una huelga de controladores aéreos");
            JComponent panel = buscarClase(raiz, "PanelRutas");
            llamar(panel, "elegir", new Class<?>[] {Destino.class}, s.getDestinos().buscar("Madrid"));
        });
        Thread.sleep(4800); // la animación de Dijkstra (un aeropuerto cada 0,11 s) y la ruta
        enSwing(() -> {
            guardarVentana("rutas");
            s.getRutas().abrirTodas();
        });
    }

    /** Pista: se pide salir a las 8:00 (está llena) y se consulta un rango de la tarde. */
    static void capturasPista() throws Exception {
        enSwing(() -> {
            clic("Pista");
            JComponent panel = buscarClase(raiz, "PanelPista");
            llamar(panel, "pedir", new Class<?>[] {int.class}, 4); // 8:00
        });
        Thread.sleep(800);
        enSwing(() -> {
            JComponent panel = buscarClase(raiz, "PanelPista");
            LienzoPista lienzo = (LienzoPista) buscarClase(raiz, "LienzoPista");
            lienzo.marcar(16, 23); // de 14:00 a 18:00
            llamar(panel, "consultar", new Class<?>[] {int.class, int.class}, 16, 23);
        });
        Thread.sleep(500);
        enSwing(() -> {
            guardarVentana("pista");
            ((LienzoPista) buscarClase(raiz, "LienzoPista")).quitarMarca();
        });
    }

    /** Asientos: la portada (sin modelo) y el Airbus A350-900 con su ficha. */
    static void capturasAsientos() throws Exception {
        enSwing(() -> clic("Asientos"));
        Thread.sleep(2600); // la portada es una animación: el avión a medio subir y la estela larga
        enSwing(() -> {
            guardarVentana("asientos-portada");
            clic("Airbus A350-900");
            clic("Cargar lo justo");
        });
        Thread.sleep(300);
        enSwing(() -> {
            guardarVentana("asientos-mapa");
            // Solo el lienzo, con sus partes marcadas (medidas tomadas de la captura, sin escalar)
            BufferedImage img = capturarVisible(buscarClase(raiz, "LienzoAsientos"));
            marca(img, 1, 280, 57);   // el modelo y la ruta
            marca(img, 2, 125, 109);  // los tiquetes por clase
            marca(img, 3, 520, 43);   // el combustible
            marca(img, 4, 485, 149);  // las cuentas
            marca(img, 5, 630, 340);  // las letras de las columnas
            marca(img, 6, 122, 457);  // los números de fila
            marca(img, 7, 311, 487);  // el pasillo
            guardar(img, "asientos-zonas");
        });
    }

    /** Abordaje con el Boeing 737-800, en el modo libre. */
    static void capturasAbordaje() throws Exception {
        ModuloAbordaje ab = s.getAbordaje();

        // Llegan 20 de una vez; después, hasta que el próximo necesite asistencia, y ese se anima
        enSwing(() -> {
            clic("Asientos");
            clic("Boeing 737-800");
            clic("Abordaje");
            clic("Llenar el avión");
            ab.llegar(20);
            while (ab.porLlegar() > 1 && ab.siguienteEnLlegar().getGrupo() != Grupo.ASISTENCIA) {
                ab.llegar(1);
            }
            clic("Llega 1 pasajero");
        });
        Thread.sleep(430); // 300 ms quieto en la entrada y luego sube: va por la mitad
        enSwing(() -> guardarVentana("abordaje-llegada"));

        // Subir 10: a mitad de camino hay varios caminando hacia su asiento
        Thread.sleep(800);
        enSwing(() -> clic("Subir 10 pasajeros"));
        Thread.sleep(1700);
        enSwing(() -> guardarVentana("abordaje-subiendo"));

        // El lienzo quieto: suben pasajeros hasta que esté abordando económica, y llegan más hasta
        // que al frente queden dos de mayor prioridad (el que llega tarde no va al final)
        Thread.sleep(7000);
        enSwing(() -> {
            while (ab.enEspera() > 1 && ab.getGrupoAbordando() != Grupo.ECONOMICA) {
                ab.abordar(1);
            }
            int llegaron = 0;
            while (ab.porLlegar() > 0
                    && (llegaron < 8 || ab.enEspera() < 2 || ab.enCola(1).getGrupo() == Grupo.ECONOMICA)) {
                ab.llegar(1);
                llegaron++;
            }
            JComponent lienzo = buscarClase(raiz, "LienzoAbordaje");
            lienzo.repaint();
        });
        Thread.sleep(200);
        enSwing(() -> {
            BufferedImage img = capturarVisible(buscarClase(raiz, "LienzoAbordaje"));
            marca(img, 1, 270, 47);   // clase abordando
            marca(img, 2, 340, 69);   // el avance
            marca(img, 3, 636, 95);   // la leyenda
            marca(img, 4, 200, 150);  // la cola con prioridad
            marca(img, 5, 252, 175);  // la pasarela y la puerta
            marca(img, 6, 240, 585);  // cuántos más hay
            marca(img, 7, 240, 620);  // la entrada a la sala
            // Un asiento por llegar, uno esperando y uno a bordo, cada uno en su fila y junto al
            // pasillo o la pared (columnas C y F), para que la marca no tape al vecino
            int[][] dondeCaso = new int[3][];
            boolean[] filaUsada = new boolean[ab.filas()];
            for (int i = 0; i < Math.min(ab.filas(), 14); i++) {
                for (int j : new int[] {2, 5}) {
                    ModuloAbordaje.PasajeroAbordaje p = ab.pasajeroEn(i, j);
                    int c = !p.haLlegado() ? 0 : p.isABordo() ? 2 : 1;
                    if (dondeCaso[c] == null && !filaUsada[i]) {
                        dondeCaso[c] = new int[] {i, j};
                        filaUsada[i] = true;
                    }
                }
            }
            for (int c = 0; c < 3; c++) {
                if (dondeCaso[c] != null) {
                    int i = dondeCaso[c][0], j = dondeCaso[c][1];
                    // Mismas medidas de LienzoAvion: columnas cada 46 (26 más tras el pasillo), filas cada 30
                    marca(img, 8 + c, 319 + 40 + j * 46 + (j >= 3 ? 26 : 0), 208 + i * 30);
                }
            }
            guardar(img, "abordaje-zonas");
        });
    }

    static void capturasMigracion() throws Exception {
        ModuloMigracion m = s.getMigracion();
        enSwing(() -> {
            clic("Migración");
            // Dos pasajeros armados a mano (para que las capturas se entiendan) y otros al azar
            LocalDate hoy = m.getFecha();
            m.llegarAFila(expediente("Isabella Jiménez", new Figura(Sexo.FEMENINO, 4), "PA5925427", "Francia",
                    Clase.EJECUTIVA, hoy.plusYears(5), "cepillo de dientes", "zapatos", "tijeras", "libro", "ropa"));
            m.llegarAFila(expediente("Mateo Rojas", new Figura(Sexo.MASCULINO, 7), "PA3017782", "Colombia",
                    Clase.ECONOMICA, hoy.minusMonths(7), "portátil", "gafas de sol", "cargador"));
            for (int i = 0; i < 6; i++) m.llegaPasajero();
            clic("Llamar siguiente");
        });
        Thread.sleep(700); // Isabella baja a la ventanilla y la fila avanza
        enSwing(() -> {
            clic("Sacar objeto");
            clic("Sacar objeto");
            clic("Sacar objeto");
            clic("Guardar objeto");
        });
        Thread.sleep(300);
        enSwing(() -> {
            guardarVentana("migracion-revisando");

            // La misma, con las partes de la ventana marcadas
            JPanel panel = (JPanel) buscarClase(raiz, "PanelMigracion");
            BorderLayout bl = (BorderLayout) panel.getLayout();
            Rectangle menu = en(buscarClase(raiz, "BotonMenu").getParent(), raiz);
            Rectangle controles = en(bl.getLayoutComponent(BorderLayout.WEST), raiz);
            Rectangle lienzoR = en(bl.getLayoutComponent(BorderLayout.CENTER), raiz);
            Rectangle mensaje = en(bl.getLayoutComponent(BorderLayout.SOUTH), raiz);
            Rectangle encabezado = en(bl.getLayoutComponent(BorderLayout.NORTH), raiz);
            BufferedImage partes = capturar(raiz);
            marca(partes, 1, menu.x + menu.width - 22, menu.y + 300);
            int anchoTitulo = raiz.getFontMetrics(Tema.TITULO).stringWidth("Control de migración");
            marca(partes, 2, encabezado.x + anchoTitulo + 22, encabezado.y + 14);
            marca(partes, 3, controles.x + controles.width - 4, controles.y + 4);
            marca(partes, 4, lienzoR.x + lienzoR.width - 4, lienzoR.y + lienzoR.height / 2);
            marca(partes, 5, mensaje.x + 340, mensaje.y + mensaje.height / 2);
            guardar(partes, "ventana-partes");

            // Solo el lienzo, con sus zonas marcadas (medidas tomadas de la captura, sin escalar)
            BufferedImage zonas = capturarVisible(buscarClase(raiz, "LienzoMigracion"));
            marca(zonas, 1, 83, 19);    // la fila
            marca(zonas, 2, 585, 19);   // el marcador
            marca(zonas, 3, 545, 148);  // el pasajero en ventanilla y lo que dice
            marca(zonas, 4, 276, 304);  // pasaporte y tiquete
            marca(zonas, 5, 276, 406);  // el manual del oficial
            marca(zonas, 6, 385, 215);  // la maleta
            marca(zonas, 7, 682, 215);  // la mesa
            marca(zonas, 8, 495, 99);   // aprobados, rechazados y decomisados
            guardar(zonas, "migracion-zonas");

            // Decisión correcta (acierto). Al irse, Isabella reclama por lo que quedó en la mesa
            boolean grave = false;
            while (m.objetosEnMaleta() > 0) {
                ObjetoMaleta o = m.sacarObjeto();
                if (o.getTipo() == ObjetoMaleta.Tipo.PROHIBIDO_LEVE) m.decomisar();
                grave |= o.getTipo() == ObjetoMaleta.Tipo.PROHIBIDO_GRAVE;
            }
            m.getConfiguracion().cambiarProbReclamo(100);
            clic(debeAprobar(m, m.getEnVentanilla(), grave) ? "Aprobar" : "Rechazar");
        });
        Thread.sleep(500); // el sello cae grande y se asienta
        enSwing(() -> {
            guardarVentana("migracion-acierto");

            // Aviso: aprobar sin revisar la maleta (Mateo, que trae el pasaporte vencido)
            clic("Llamar siguiente");
        });
        Thread.sleep(700);
        enSwing(() -> {
            try {
                clic("Aprobar");
            } catch (RuntimeException e) {
                // el panel muestra el aviso en la línea de mensajes
            }
        });
        Thread.sleep(200);
        enSwing(() -> {
            guardarVentana("migracion-aviso");

            // Decisión equivocada: revisar la maleta y aprobarlo aunque el pasaporte está vencido (sin reclamo)
            while (m.objetosEnMaleta() > 0) m.sacarObjeto();
            m.getConfiguracion().cambiarProbReclamo(0);
            clic("Aprobar");
        });
        Thread.sleep(500);
        enSwing(() -> {
            guardarVentana("migracion-error");
            m.getConfiguracion().restaurar();
        });
    }

    /** Vuelo (modo libre): un obstáculo en la distancia de reacción, con las flechas encendidas. */
    static void capturasVuelo() throws Exception {
        ModuloVuelo vuelo = s.getModuloVuelo();
        enSwing(() -> {
            clic("Vuelo");
            vuelo.empezar(1, s.getDestinos().buscar("Lima"), ModuloAsientos.MODELOS[1], 135, 180, 9245, new Random(5));
        });
        esperar(vuelo::enReaccion, 20000);
        Thread.sleep(500);
        enSwing(() -> {
            guardarVentana("vuelo");
            // Solo el lienzo, con sus partes marcadas (medidas tomadas de la captura, sin escalar)
            BufferedImage img = capturarVisible(buscarClase(raiz, "LienzoVuelo"));
            marca(img, 1, 332, 198);  // el obstáculo, con su aro
            marca(img, 2, 212, 385);  // ¡esquiva! y el tiempo que queda
            marca(img, 3, 563, 421);  // las flechas de la ventana
            marca(img, 4, 113, 479);  // el copiloto y lo que dice
            marca(img, 5, 348, 597);  // el radar: la cola circular
            marca(img, 6, 490, 481);  // el progreso
            marca(img, 7, 490, 525);  // el combustible y la reserva
            marca(img, 8, 490, 585);  // las alertas
            marca(img, 9, 700, 618);  // la cuenta
            guardar(img, "vuelo-zonas");
            vuelo.cancelar();
        });
    }

    /** Cambia un pedazo de texto en las etiquetas de un panel (y de lo que tenga adentro). */
    static void cambiarTexto(Container c, String antes, String despues) {
        for (Component h : c.getComponents()) {
            if (h instanceof javax.swing.JLabel l && l.getText() != null && l.getText().contains(antes)) {
                l.setText(l.getText().replace(antes, despues));
            }
            if (h instanceof Container hc) {
                cambiarTexto(hc, antes, despues);
            }
        }
    }

    /** Dónde empieza, dentro de una tarjeta, el título con ese texto. */
    static int yDe(Container tarjeta, String texto) {
        for (Component h : tarjeta.getComponents()) {
            if (h instanceof javax.swing.JLabel l && texto.equals(l.getText())) return h.getY();
        }
        throw new IllegalStateException("no encuentro el título " + texto);
    }

    /** Configuración: la ventana, el vuelo (con su selector de jornada) y la tarjeta de personalizar en dos mitades. */
    static void capturasConfiguracion() throws Exception {
        enSwing(() -> {
            clic("Configuración");
            // La tarjeta de personalizar dice dónde está recursos/ en este computador: en el manual va una de ejemplo
            JComponent panelConfiguracion = buscarClase(raiz, "PanelConfiguracion");
            cambiarTexto((Container) campo(panelConfiguracion, "personalizar"), estructuras.gui.Recursos.carpeta().getPath(),
                    "C:\\Users\\...\\proyecto-estructuras-2026-2\\recursos");
            v.validate();
            guardarVentana("configuracion");
            JComponent panel = buscarClase(raiz, "PanelConfiguracion");
            JComponent tarjeta = (JComponent) campo(panel, "tarjeta");
            BufferedImage dificultad = capturar(tarjeta);
            int desde = (yDe(tarjeta, "Vuelo") - 16) * ESCALA;
            guardar(dificultad.getSubimage(0, desde, dificultad.getWidth(), dificultad.getHeight() - desde),
                    "configuracion-vuelo");
            JComponent personalizar = (JComponent) campo(panel, "personalizar");
            BufferedImage todo = capturar(personalizar);
            int corte = (yDe(personalizar, "Retratos del copiloto") - 8) * ESCALA; // dos mitades parejas
            guardar(todo.getSubimage(0, 0, todo.getWidth(), corte), "personalizar-1");
            guardar(todo.getSubimage(0, corte, todo.getWidth(), todo.getHeight() - corte), "personalizar-2");
        });
    }

    /**
     * Una jornada entera del modo historia, con los botones naranjas: a Miami en un A320neo, la
     * migración casi sin errores, el abordaje y el vuelo de una vez, y el balance.
     */
    static void capturasHistoria() throws Exception {
        Historia h = s.getHistoria();
        ModuloMigracion m = s.getMigracion();
        enSwing(() -> {
            clic("Historia");
            clic("Empezar historia");
        });
        Thread.sleep(400);
        enSwing(() -> {
            clic("Historia");
            guardarVentana("historia");
            clic("Rutas");
            JComponent panel = buscarClase(raiz, "PanelRutas");
            llamar(panel, "elegir", new Class<?>[] {Destino.class}, s.getDestinos().buscar("Miami"));
        });
        Thread.sleep(1500);
        enSwing(() -> {
            clic("Elegir y seguir →");
            JComponent panel = buscarClase(raiz, "PanelPista");
            llamar(panel, "pedir", new Class<?>[] {int.class}, 6); // 9:00
            clic("Confirmar y seguir →");
            clic("Airbus A320neo");
            clic("Cargar lo justo");
            clic("Confirmar y seguir →");
        });
        Thread.sleep(800);
        // La muestra: se atiende a todos, bien salvo el segundo (se aprueba aunque no debía, o al revés)
        int[] atendidos = {0};
        while (true) {
            boolean[] falta = {false};
            enSwing(() -> falta[0] = h.getEtapa() == Historia.Etapa.MIGRACION);
            if (!falta[0]) break;
            enSwing(() -> {
                clic("Llamar siguiente");
                boolean grave = revisarMaleta(m);
                boolean correcto = debeAprobar(m, m.getEnVentanilla(), grave);
                atendidos[0]++;
                clic((atendidos[0] == 2) != correcto ? "Aprobar" : "Rechazar");
            });
            Thread.sleep(150);
        }
        enSwing(() -> clic("Pasar a abordaje →"));
        Thread.sleep(2500); // el abordaje empieza solo
        enSwing(() -> clic("Despegar →"));
        Thread.sleep(2500); // el vuelo despega
        enSwing(() -> {
            clic("Dejar al copiloto");
            clic("Ver el balance →");
        });
        Thread.sleep(400);
        // El lienzo entero (más alto que la ventana), con el balance completo y sin el blanco de abajo
        enSwing(() -> guardar(hastaElTexto(capturar(buscarClase(raiz, "LienzoHistoria"))), "historia-balance"));
    }

    /** Recorta lo que sobra abajo: deja hasta la última fila con algo oscuro (texto), más un margen. */
    static BufferedImage hastaElTexto(BufferedImage img) {
        for (int y = img.getHeight() - 1; y > 0; y--) {
            for (int x = 0; x < img.getWidth(); x++) {
                Color c = new Color(img.getRGB(x, y));
                if (c.getRed() < 140 && c.getGreen() < 140 && c.getBlue() < 140) {
                    int alto = Math.min(img.getHeight(), y + 20 * ESCALA);
                    return img.getSubimage(0, 0, img.getWidth(), alto);
                }
            }
        }
        return img;
    }

    public static void main(String[] args) throws Exception {
        dir = args[0];
        new File(dir).mkdirs();
        enSwing(() -> {
            s = new Simulador();
            v = new VentanaPrincipal(s);
            v.pack();
            v.setSize(1320, 820); // el tamaño con que abre en una pantalla de 1920 × 1080
            v.setVisible(true);
            v.validate();
            raiz = (JComponent) v.getContentPane();
        });
        try {
            capturasInicio();
            capturasIndice();
            capturasPista();
            capturasAsientos();
            capturasAbordaje();
            capturasMigracion();
            capturasVuelo();
            capturasDestinos();
            capturasRutas();
            capturasConfiguracion();
            capturasHistoria();
            System.out.println("capturas del manual listas");
        } finally {
            SwingUtilities.invokeLater(v::dispose);
            Thread.sleep(300);
            System.exit(0);
        }
    }
}
