package estructuras.simulacion;

import estructuras.datos.Arreglo;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.function.IntSupplier;
import java.util.function.IntUnaryOperator;

/**
 * Guarda los ajustes de Configuración en un archivo de texto y los vuelve a
 * cargar: Main los guarda al cerrar el programa y los carga al abrirlo. Cada
 * quien tiene los suyos, así que el archivo (ARCHIVO) no se sube a GitHub
 * (está en .gitignore).
 *
 * Es un renglón por ajuste, «clave = valor», con los valores como los
 * guardan las configuraciones (porcentajes, décimas de segundo, franjas,
 * pesos...). Las claves que no se conocen y los valores que no son números
 * se saltan, y lo que no esté en el archivo queda con su valor por defecto.
 * Como algunos ajustes limitan a otros (el intervalo mínimo no pasa del
 * máximo, por ejemplo), al cargar se aplican varias veces, para que cada uno
 * quede donde estaba aunque el orden del archivo no ayude.
 */
public final class AjustesGuardados {

    /** Dónde se guardan, desde la carpeta del proyecto. */
    public static final String ARCHIVO = "ajustes-guardados.txt";
    /** Cuántas veces se aplican al cargar (ver la descripción de la clase). */
    private static final int PASADAS = 3;

    /** Un ajuste: su clave en el archivo, cómo leerlo y cómo cambiarlo. */
    private record Ajuste(String clave, IntSupplier valor, IntUnaryOperator cambiar) {
    }

    private final Arreglo<Ajuste> ajustes = new Arreglo<>();

    /**
     * Junta los ajustes de todas las configuraciones.
     *
     * @param migracion la dificultad de migración en cada ciclo
     * @param historia  la muestra y el índice averiado de cada jornada
     * @param ventas    los topes de filas de cada clase y qué tanto se venden los tiquetes
     * @param pista     el tráfico y la lluvia de cada jornada, y el peso de la hora de salida y del pronóstico
     * @param vuelo     la dificultad del vuelo en cada jornada
     */
    public AjustesGuardados(ConfiguracionMigracion migracion, ConfiguracionHistoria historia, ConfiguracionVentas ventas,
            ConfiguracionPista pista, ConfiguracionVuelo vuelo) {
        for (int j = 1; j <= ConfiguracionMigracion.JORNADAS; j++) {
            int c = j;
            agregar(delCiclo(j, "vencido"), () -> migracion.getProbVencido(c), v -> migracion.cambiarProbVencido(c, v));
            agregar(delCiclo(j, "nombreDistinto"), () -> migracion.getProbNombreDistinto(c),
                    v -> migracion.cambiarProbNombreDistinto(c, v));
            agregar(delCiclo(j, "sinVisa"), () -> migracion.getProbSinVisa(c), v -> migracion.cambiarProbSinVisa(c, v));
            agregar(delCiclo(j, "trampaFina"), () -> migracion.getProbTrampaFina(c), v -> migracion.cambiarProbTrampaFina(c, v));
            agregar(delCiclo(j, "maleta"), () -> migracion.getProbMaleta(c), v -> migracion.cambiarProbMaleta(c, v));
            agregar(delCiclo(j, "objetoLeve"), () -> migracion.getProbObjetoLeve(c), v -> migracion.cambiarProbObjetoLeve(c, v));
            agregar(delCiclo(j, "objetoGrave"), () -> migracion.getProbObjetoGrave(c),
                    v -> migracion.cambiarProbObjetoGrave(c, v));
            agregar(delCiclo(j, "minObjetos"), () -> migracion.getMinObjetos(c), v -> migracion.cambiarMinObjetos(c, v));
            agregar(delCiclo(j, "maxObjetos"), () -> migracion.getMaxObjetos(c), v -> migracion.cambiarMaxObjetos(c, v));
            agregar(delCiclo(j, "multa"), () -> migracion.getMulta(c), v -> migracion.cambiarMulta(c, v));
        }
        agregar("migracion.reclamo", migracion::getProbReclamo, migracion::cambiarProbReclamo);

        for (int j = 1; j <= ConfiguracionHistoria.JORNADAS; j++) {
            int jornada = j;
            agregar(delCiclo(j, "muestra"), () -> historia.getMuestra(jornada), v -> historia.cambiarMuestra(jornada, v));
            agregar(delCiclo(j, "tope"), () -> historia.getTope(jornada), v -> historia.cambiarTope(jornada, v));
            agregar(delCiclo(j, "rutasCerradas"), () -> historia.getRutasCerradas(jornada),
                    v -> historia.cambiarRutasCerradas(jornada, v));
        }
        for (int j = ConfiguracionHistoria.PRIMERA_CON_INDICE; j <= ConfiguracionHistoria.JORNADAS; j++) {
            int jornada = j;
            agregar(delCiclo(j, "ramaMinima"), () -> historia.getRamaMinima(jornada),
                    v -> historia.cambiarRamaMinima(jornada, v));
            agregar(delCiclo(j, "ramaMaxima"), () -> historia.getRamaMaxima(jornada),
                    v -> historia.cambiarRamaMaxima(jornada, v));
            agregar(delCiclo(j, "tecnico"), () -> historia.getTecnico(jornada), v -> historia.cambiarTecnico(jornada, v));
        }

        agregar("asientos.topeLujo", ventas::getTopeLujo, ventas::cambiarTopeLujo);
        agregar("asientos.topeAsistencia", ventas::getTopeAsistencia, ventas::cambiarTopeAsistencia);
        agregar("ventas.seVendeAlReferencia", ventas::getAlReferencia, ventas::cambiarAlReferencia);
        agregar("ventas.menosCadaMitad", ventas::getCaidaPorMitad, ventas::cambiarCaidaPorMitad);

        agregar("pista.efectoHora", pista::getEfectoHora, pista::cambiarEfectoHora);
        agregar("pista.efectoLluvia", pista::getEfectoLluvia, pista::cambiarEfectoLluvia);
        agregar("pista.cancelan", pista::getCancelan, pista::cambiarCancelan);
        for (int j = 1; j <= ConfiguracionPista.JORNADAS; j++) {
            int jornada = j;
            agregar(delCiclo(j, "trafico"), () -> pista.getTrafico(jornada), v -> pista.cambiarTrafico(jornada, v));
            agregar(delCiclo(j, "traficoPico"), () -> pista.getTraficoPico(jornada),
                    v -> pista.cambiarTraficoPico(jornada, v));
            agregar(delCiclo(j, "lluvia"), () -> pista.getLluvia(jornada), v -> pista.cambiarLluvia(jornada, v));
            agregar(delCiclo(j, "lluviaDesde"), () -> pista.getLluviaDesde(jornada), v -> pista.cambiarLluviaDesde(jornada, v));
            agregar(delCiclo(j, "lluviaHasta"), () -> pista.getLluviaHasta(jornada), v -> pista.cambiarLluviaHasta(jornada, v));
            agregar(delCiclo(j, "lluviaFranjas"), () -> pista.getLluviaFranjas(jornada),
                    v -> pista.cambiarLluviaFranjas(jornada, v));
        }

        for (int j = 1; j <= ConfiguracionVuelo.JORNADAS; j++) {
            int jornada = j;
            agregar(delCiclo(j, "ventana"), () -> vuelo.getVentana(jornada), v -> vuelo.cambiarVentana(jornada, v));
            agregar(delCiclo(j, "intervaloMinimo"), () -> vuelo.getIntervaloMinimo(jornada),
                    v -> vuelo.cambiarIntervaloMinimo(jornada, v));
            agregar(delCiclo(j, "intervaloMaximo"), () -> vuelo.getIntervaloMaximo(jornada),
                    v -> vuelo.cambiarIntervaloMaximo(jornada, v));
            agregar(delCiclo(j, "aLaVista"), () -> vuelo.getALaVista(jornada), v -> vuelo.cambiarALaVista(jornada, v));
            agregar(delCiclo(j, "aviso"), () -> vuelo.getAviso(jornada), v -> vuelo.cambiarAviso(jornada, v));
            agregar(delCiclo(j, "cobroCopiloto"), () -> vuelo.getCobroCopiloto(jornada),
                    v -> vuelo.cambiarCobroCopiloto(jornada, v));
            agregar(delCiclo(j, "kmSinAlerta"), () -> vuelo.getKmSinAlerta(jornada), v -> vuelo.cambiarKmSinAlerta(jornada, v));
        }
    }

    /**
     * La clave de un ajuste de un ciclo, por ejemplo "ciclo2.trafico". (Cuando
     * la historia tenía tres jornadas se llamaban de otra manera, por ejemplo
     * "pista.trafico.2": esas ya no se leen, porque no son los mismos ciclos.
     * Tampoco las de cuando migración era igual en todos, como "migracion.maleta",
     * ni las de la venta de antes, cuando al precio de referencia se vendía el
     * 75 %: "ventas.alReferencia" y "ventas.caidaPorMitad".)
     */
    private static String delCiclo(int ciclo, String clave) {
        return "ciclo" + ciclo + "." + clave;
    }

    private void agregar(String clave, IntSupplier valor, IntUnaryOperator cambiar) {
        ajustes.agregar(new Ajuste(clave, valor, cambiar));
    }

    /**
     * Agrega un ajuste más, que no es de un módulo (por ejemplo, la apariencia,
     * que vive en la interfaz): se guarda y se carga con los demás. Hay que
     * registrarlo antes de cargar.
     *
     * @param clave   el nombre en el archivo, por ejemplo "apariencia.pixelArt"
     * @param valor   de dónde se lee el valor actual
     * @param cambiar cómo se cambia; devuelve el valor que quedó
     */
    public void registrar(String clave, IntSupplier valor, IntUnaryOperator cambiar) {
        agregar(clave, valor, cambiar);
    }

    /**
     * Devuelve cuántos ajustes se guardan.
     *
     * @return la cantidad de claves
     */
    public int cantidad() {
        return ajustes.longitud();
    }

    /**
     * Escribe todos los ajustes, con sus valores de ahora, en un archivo.
     *
     * @param ruta dónde guardarlos (normalmente ARCHIVO)
     * @return true si se pudo escribir
     */
    public boolean guardar(String ruta) {
        try (Writer escritor = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(ruta), StandardCharsets.UTF_8))) {
            escritor.write("# Ajustes de Configuración. Se guardan solos al cerrar el programa y se cargan al abrirlo.\n");
            escritor.write("# Si se borra este archivo, todo vuelve a los valores por defecto. No se sube a GitHub.\n");
            for (int k = 0; k < ajustes.longitud(); k++) {
                Ajuste a = ajustes.obtener(k);
                escritor.write(a.clave() + " = " + a.valor().getAsInt() + "\n");
            }
            return true;
        } catch (IOException e) {
            System.err.println("No se pudieron guardar los ajustes en " + ruta + ": " + e.getMessage());
            return false;
        }
    }

    /**
     * Carga los ajustes de un archivo. Si no existe, no cambia nada.
     *
     * @param ruta de dónde leerlos (normalmente ARCHIVO)
     * @return cuántos ajustes se encontraron en el archivo (0 si no existe)
     */
    public int cargar(String ruta) {
        File archivo = new File(ruta);
        if (!archivo.isFile()) {
            return 0;
        }
        Arreglo<Ajuste> encontrados = new Arreglo<>();
        Arreglo<Integer> valores = new Arreglo<>();
        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(new FileInputStream(archivo), StandardCharsets.UTF_8))) {
            String renglon = lector.readLine();
            while (renglon != null) {
                String texto = renglon.replace("﻿", "").trim();
                int igual = texto.indexOf('=');
                if (!texto.startsWith("#") && igual > 0) {
                    Ajuste a = buscar(texto.substring(0, igual).trim());
                    try {
                        int valor = Integer.parseInt(texto.substring(igual + 1).trim());
                        if (a != null) {
                            encontrados.agregar(a);
                            valores.agregar(valor);
                        }
                    } catch (NumberFormatException e) {
                        // un valor que no es un número: se salta
                    }
                }
                renglon = lector.readLine();
            }
        } catch (IOException e) {
            System.err.println("No se pudieron leer los ajustes de " + ruta + ": " + e.getMessage());
            return 0;
        }
        aplicar(encontrados, valores);
        return encontrados.longitud();
    }

    /**
     * Deja estos ajustes como los de otra simulación (los que las dos tengan):
     * así, cada partida de la historia empieza con la dificultad que esté
     * puesta en Configuración.
     *
     * @param otros los ajustes que se copian
     */
    public void copiarDe(AjustesGuardados otros) {
        Arreglo<Ajuste> iguales = new Arreglo<>();
        Arreglo<Integer> valores = new Arreglo<>();
        for (int k = 0; k < ajustes.longitud(); k++) {
            Ajuste otro = otros.buscar(ajustes.obtener(k).clave());
            if (otro != null) {
                iguales.agregar(ajustes.obtener(k));
                valores.agregar(otro.valor().getAsInt());
            }
        }
        aplicar(iguales, valores);
    }

    private static void aplicar(Arreglo<Ajuste> cuales, Arreglo<Integer> valores) {
        for (int pasada = 0; pasada < PASADAS; pasada++) {
            for (int k = 0; k < cuales.longitud(); k++) {
                cuales.obtener(k).cambiar().applyAsInt(valores.obtener(k));
            }
        }
    }

    /** El ajuste con esa clave, o null si no hay ninguno. */
    private Ajuste buscar(String clave) {
        for (int k = 0; k < ajustes.longitud(); k++) {
            if (ajustes.obtener(k).clave().equals(clave)) {
                return ajustes.obtener(k);
            }
        }
        return null;
    }
}
