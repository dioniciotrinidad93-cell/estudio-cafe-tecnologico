package com.cafetecnologico.estudio;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.RandomAccessFile;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Registro de eventos y errores de la aplicación (versión 1.2, sugerencia de Alexis Daquiga). Todo
 * se guarda solo en el teléfono, en un archivo de texto pequeño. Nada se envía solo: la persona
 * revisa el informe y decide si lo manda. No se anotan nombres de archivos, rutas, textos ni la
 * clave de Gemini: solo qué pantalla se abrió, qué error salió y datos del teléfono.
 */
final class Registro {

    private Registro() {}

    private static final String ARCHIVO = "registro.txt";
    private static final long MAXIMO = 120_000; // bytes; al pasarse se conserva lo más reciente
    private static final long CONSERVAR = 60_000;
    /** Cuánto del registro entra en el informe que se envía, en caracteres. */
    static final int MAX_INFORME = 30_000;

    private static File archivo;
    private static SharedPreferences prefs;
    private static Thread.UncaughtExceptionHandler anterior;
    private static final Object CERROJO = new Object();

    /** Prepara el registro y atrapa los fallos no controlados. Se puede llamar varias veces. */
    static void iniciar(Context c) {
        Context app = c.getApplicationContext();
        if (app == null) app = c;
        archivo = new File(app.getFilesDir(), ARCHIVO);
        prefs = app.getSharedPreferences("estudio", Context.MODE_PRIVATE);
        if (anterior == null) {
            anterior = Thread.getDefaultUncaughtExceptionHandler();
            Thread.setDefaultUncaughtExceptionHandler((hilo, e) -> {
                try {
                    escribir("FALLO NO CONTROLADO en el hilo " + hilo.getName() + ": " + pila(e, 25),
                            true);
                } catch (Throwable ignorada) {
                    // si no se puede anotar, el fallo sigue su camino
                }
                if (anterior != null) anterior.uncaughtException(hilo, e);
            });
        }
        anotarSalidasAnteriores(app);
    }

    static boolean activo() {
        return prefs == null || prefs.getBoolean("registro_activo", true);
    }

    static void activar(boolean si) {
        if (prefs != null) prefs.edit().putBoolean("registro_activo", si).apply();
    }

    /** Anota algo que pasó, por ejemplo la pantalla que se abrió. */
    static void evento(String texto) {
        if (!activo()) return;
        escribir(limpiar(texto), false);
    }

    /** Anota un error con su contexto y las primeras líneas de su pila. */
    static void error(String contexto, Throwable e) {
        // Los fallos se anotan aunque el registro de eventos esté apagado, solo si está activo.
        if (!activo()) return;
        escribir("ERROR en " + limpiar(contexto) + ": " + (e == null ? "" : pila(e, 12)), false);
    }

    /** Anota un error que ya viene como mensaje, sin pila. */
    static void error(String contexto, String mensaje) {
        if (!activo()) return;
        escribir("ERROR en " + limpiar(contexto) + ": " + limpiar(mensaje), false);
    }

    // ---------- Lectura y borrado ----------

    /** Lo más reciente del registro, hasta el máximo de caracteres, empezando en una línea completa. */
    static String leer(int maxCaracteres) {
        synchronized (CERROJO) {
            if (archivo == null || !archivo.exists()) return "";
            try (RandomAccessFile f = new RandomAccessFile(archivo, "r")) {
                long largo = f.length();
                long desde = Math.max(0, largo - (long) maxCaracteres * 2);
                f.seek(desde);
                byte[] b = new byte[(int) (largo - desde)];
                f.readFully(b);
                String s = new String(b, StandardCharsets.UTF_8);
                if (desde > 0) {
                    int nl = s.indexOf('\n');
                    if (nl >= 0) s = s.substring(nl + 1);
                }
                if (s.length() > maxCaracteres) {
                    s = s.substring(s.length() - maxCaracteres);
                    int nl = s.indexOf('\n');
                    if (nl >= 0) s = s.substring(nl + 1);
                }
                return s;
            } catch (IOException e) {
                return "";
            }
        }
    }

    static int lineas() {
        String s = leer(MAX_INFORME);
        if (s.isEmpty()) return 0;
        int n = 0;
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) == '\n') n++;
        return n;
    }

    static int errores() {
        String s = leer(MAX_INFORME);
        int n = 0;
        int i = 0;
        while ((i = s.indexOf("ERROR en ", i)) >= 0) {
            n++;
            i += 9;
        }
        int j = 0;
        while ((j = s.indexOf("FALLO NO CONTROLADO", j)) >= 0) {
            n++;
            j += 19;
        }
        return n;
    }

    static void borrar() {
        synchronized (CERROJO) {
            if (archivo != null) archivo.delete();
        }
    }

    /** El informe completo para revisar y enviar: datos del teléfono y los últimos eventos. */
    static String informe(String datosTelefono) {
        String registro = leer(MAX_INFORME);
        StringBuilder sb = new StringBuilder();
        sb.append("INFORME DE ESTUDIO CAFÉ TECNOLÓGICO\n");
        sb.append(datosTelefono).append("\n\n");
        sb.append("EVENTOS Y ERRORES (lo más reciente primero)\n");
        if (registro.isEmpty()) {
            sb.append("Todavía no hay nada anotado.\n");
        } else {
            for (String entrada : recientesPrimero(registro)) sb.append(entrada).append('\n');
        }
        return sb.toString();
    }

    /**
     * Las anotaciones del registro, de la más nueva a la más antigua. Las líneas que empiezan con
     * espacios (la pila de un error) se quedan juntas con su anotación.
     */
    static List<String> recientesPrimero(String registro) {
        List<String> l = new ArrayList<>();
        for (String linea : registro.split("\n")) {
            if (linea.startsWith("    ") && !l.isEmpty()) {
                l.set(l.size() - 1, l.get(l.size() - 1) + "\n" + linea);
            } else if (!linea.isEmpty()) {
                l.add(linea);
            }
        }
        Collections.reverse(l);
        return l;
    }

    // ---------- Piezas internas ----------

    private static String hora() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
    }

    private static void escribir(String texto, boolean fallo) {
        File f = archivo;
        if (f == null) return;
        synchronized (CERROJO) {
            try {
                recortarSiHaceFalta(f);
                try (FileOutputStream os = new FileOutputStream(f, true)) {
                    String linea = hora() + "  " + texto.replace("\r", "") + "\n";
                    os.write(linea.getBytes(StandardCharsets.UTF_8));
                    if (fallo) os.getFD().sync();
                }
            } catch (Throwable ignorada) {
                // el registro nunca debe causar un fallo
            }
        }
    }

    private static void recortarSiHaceFalta(File f) throws IOException {
        if (!f.exists() || f.length() <= MAXIMO) return;
        byte[] resto;
        try (RandomAccessFile r = new RandomAccessFile(f, "r")) {
            long desde = r.length() - CONSERVAR;
            r.seek(desde);
            resto = new byte[(int) CONSERVAR];
            r.readFully(resto);
        }
        int ini = 0;
        while (ini < resto.length && resto[ini] != '\n') ini++;
        ini = Math.min(resto.length, ini + 1);
        try (FileOutputStream os = new FileOutputStream(f, false)) {
            os.write(resto, ini, resto.length - ini);
        }
    }

    /** Quita de un texto las rutas y direcciones de archivos y recorta lo muy largo. */
    static String limpiar(String s) {
        if (s == null) return "";
        String t = s.replaceAll("content://\\S+", "[archivo]")
                .replaceAll("file://\\S+", "[archivo]")
                .replaceAll("(/storage|/sdcard|/data|/mnt)/\\S+", "[ruta]")
                .replaceAll("AIza[0-9A-Za-z_\\-]{20,}", "[clave]")
                .replaceAll("(?i)(key|clave)=\\S+", "$1=[oculta]");
        if (t.length() > 400) t = t.substring(0, 400) + "…";
        return t;
    }

    /** El tipo de error y las primeras líneas de su pila, sin rutas ni datos personales. */
    private static String pila(Throwable e, int maxLineas) {
        StringWriter sw = new StringWriter();
        e.printStackTrace(new PrintWriter(sw));
        String[] l = sw.toString().split("\n");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < l.length && i < maxLineas; i++) {
            if (i > 0) sb.append("\n    ");
            sb.append(limpiar(l[i].trim()));
        }
        return sb.toString();
    }

    /**
     * Android guarda por qué se cerró la aplicación la última vez (memoria baja, cerrada por el
     * sistema, fallo, etc.). Se anota lo nuevo una sola vez; así se ven los cierres que no dejan error.
     */
    private static void anotarSalidasAnteriores(Context c) {
        if (Build.VERSION.SDK_INT < 30 || !activo()) return;
        try {
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            List<ApplicationExitInfo> l = am.getHistoricalProcessExitReasons(null, 0, 5);
            long ultimo = prefs.getLong("registro_salida_ts", 0);
            long mayor = ultimo;
            for (int i = l.size() - 1; i >= 0; i--) {
                ApplicationExitInfo e = l.get(i);
                if (e.getTimestamp() <= ultimo) continue;
                mayor = Math.max(mayor, e.getTimestamp());
                String hora = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                        .format(new Date(e.getTimestamp()));
                escribir("La vez anterior la aplicación terminó (" + hora + "): "
                        + motivoSalida(e.getReason()) + ", importancia " + e.getImportance()
                        + (e.getDescription() == null ? "" : ", " + limpiar(e.getDescription())),
                        false);
            }
            if (mayor > ultimo) prefs.edit().putLong("registro_salida_ts", mayor).apply();
        } catch (Throwable ignorada) {
            // no todos los teléfonos lo permiten
        }
    }

    private static String motivoSalida(int r) {
        if (Build.VERSION.SDK_INT < 30) return "desconocido";
        switch (r) {
            case ApplicationExitInfo.REASON_EXIT_SELF: return "se cerró sola";
            case ApplicationExitInfo.REASON_SIGNALED: return "recibió una señal de cierre";
            case ApplicationExitInfo.REASON_LOW_MEMORY: return "el sistema la cerró por falta de memoria";
            case ApplicationExitInfo.REASON_CRASH: return "fallo de la aplicación (Java)";
            case ApplicationExitInfo.REASON_CRASH_NATIVE: return "fallo nativo";
            case ApplicationExitInfo.REASON_ANR: return "no respondía";
            case ApplicationExitInfo.REASON_INITIALIZATION_FAILURE: return "no pudo iniciar";
            case ApplicationExitInfo.REASON_PERMISSION_CHANGE: return "cambió un permiso";
            case ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE: return "usó demasiados recursos";
            case ApplicationExitInfo.REASON_USER_REQUESTED: return "la cerró la persona";
            case ApplicationExitInfo.REASON_USER_STOPPED: return "la detuvo la persona";
            case ApplicationExitInfo.REASON_DEPENDENCY_DIED: return "murió algo de lo que dependía";
            case ApplicationExitInfo.REASON_OTHER: return "otro motivo del sistema";
            default: return "motivo " + r;
        }
    }
}
