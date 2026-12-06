package com.cafetecnologico.estudio;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.Locale;

/**
 * Amplificador de volumen de la versión 1.6 (sugerencia de Ángel Castillo). Sube o baja el volumen de
 * un audio de trabajo (PCM de 16 bits, estéreo, 44100 Hz) y, si se pide, usa un limitador para que
 * las partes más fuertes no se recorten ni se distorsionen. Sin bibliotecas externas. Lee y escribe
 * por trozos, así que un audio largo nunca llena la memoria.
 */
final class Volumen {

    private Volumen() {}

    private static final int B = Audio.BYTES_MARCO;

    /** Lo más que se puede bajar y subir el volumen, en decibelios. */
    static final double DB_MIN = -20.0;
    static final double DB_MAX = 30.0;
    static final double GAN_MIN = Math.pow(10.0, DB_MIN / 20.0);
    static final double GAN_MAX = Math.pow(10.0, DB_MAX / 20.0);

    /** El techo del limitador: 1 dB por debajo del máximo digital, para dejar margen a la compresión AAC. */
    static final double TECHO = 32768.0 * Math.pow(10.0, -1.0 / 20.0);

    /** Nivel al que se lleva el sonido con la subida automática, en decibelios bajo el máximo. */
    private static final double NIVEL_COMODO_DB = -16.0;
    /** Por debajo de este nivel, un tramo de 0,1 segundos se considera silencio al medir. */
    private static final double SILENCIO_DB = -55.0;

    /** Marcos que mira el limitador hacia adelante: 10 milisegundos. */
    private static final int ADELANTO = 441;
    /** Lo que tarda la ganancia en volver a subir del todo después de frenar: 0,25 segundos. */
    private static final double RECUPERA_SEG = 0.25;
    /** Marcos que se procesan de una vez. */
    private static final int TROZO = 16384;

    // ---------- Conversiones y texto ----------

    static double aDb(double f) {
        return 20.0 * Math.log10(f);
    }

    static double deDb(double db) {
        return Math.pow(10.0, db / 20.0);
    }

    /** Un número con coma decimal y sin ceros de más, por ejemplo 1,5 o 6. */
    static String num(double v, int decimales) {
        String s = String.format(Locale.US, "%." + decimales + "f", v);
        if (s.contains(".")) {
            while (s.endsWith("0")) s = s.substring(0, s.length() - 1);
            if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        }
        if (s.equals("-0")) s = "0";
        return s.replace('.', ',');
    }

    /** El cambio de volumen dicho con palabras, por ejemplo: más 6 decibelios, el doble de fuerte. */
    static String describir(double f) {
        double db = aDb(f);
        if (Math.abs(db) < 0.05) return "el mismo volumen, sin cambio";
        String cuanto = (db > 0 ? "más " : "menos ") + num(Math.abs(db), 1) + " decibelios";
        String veces;
        if (Math.abs(f - 2.0) < 0.02) veces = "el doble de fuerte";
        else if (Math.abs(f - 0.5) < 0.01) veces = "la mitad de fuerte";
        else if (f > 1) veces = num(f, 2) + " veces más fuerte";
        else veces = "a " + num(f * 100.0, 0) + " por ciento del volumen";
        return cuanto + ", " + veces;
    }

    /**
     * Entiende lo que escribió la persona y lo pasa a un factor de volumen: 2 es el doble. Se acepta
     * 6 dB o 6 decibelios, 2x o 2 veces, 150% o 150 por ciento, y también el doble, el triple o la
     * mitad. Un número solo hasta 10 son veces, y uno mayor es un porcentaje. Devuelve -1 si no se
     * entiende.
     */
    static double leerGanancia(String s) {
        if (s == null) return -1;
        String t = s.toLowerCase(Locale.ROOT).replace(',', '.').trim();
        if (t.isEmpty()) return -1;
        if (t.contains("doble")) return 2.0;
        if (t.contains("triple")) return 3.0;
        if (t.contains("mitad")) return 0.5;
        boolean veces = t.contains("x") || t.contains("vez") || t.contains("veces");
        boolean pct = t.contains("%") || t.contains("por ciento") || t.contains("porciento");
        // Con un signo delante (+6 o -3) se entiende que son decibelios.
        boolean db = t.contains("db") || t.contains("decibel")
                || ((t.startsWith("+") || t.startsWith("-")) && !veces && !pct);
        t = t.replace("decibelios", "").replace("decibeles", "").replace("decibel", "")
                .replace("db", "").replace("veces", "").replace("vez", "")
                .replace("por ciento", "").replace("porciento", "").replace("%", "")
                .replace("x", "").replace("+", "").replace(" ", "");
        if (t.isEmpty()) return -1;
        double v;
        try {
            v = Double.parseDouble(t);
        } catch (NumberFormatException e) {
            return -1;
        }
        if (Double.isNaN(v) || Double.isInfinite(v)) return -1;
        double f;
        if (db) f = deDb(v);
        else if (veces) f = v;
        else if (pct) f = v / 100.0;
        else f = v <= 10.0 ? v : v / 100.0;
        return f > 0 ? f : -1;
    }

    // ---------- Medir el audio ----------

    /** Lo que se midió de un audio. Los niveles van en decibelios bajo el máximo digital (0 es el máximo). */
    static final class Medida {
        int pico;
        double picoDb = -120.0;
        /** El nivel medio del sonido, sin contar los silencios. */
        double nivelDb = -120.0;
        boolean hayAudio;
        boolean hayNivel;
    }

    /** Recorre el audio de trabajo y mide su pico más alto y su nivel medio sin silencios. */
    static Medida medir(File pcm, Audio.Progreso prog, Audio.Cancelado can) throws Exception {
        final long total = Math.max(1, pcm.length() / B);
        final int vent = 4410; // 0,1 segundos
        final double mx = 32768.0 * 32768.0;
        Medida m = new Medida();
        short[] b = new short[vent * 2];
        double suma = 0;
        long ventanas = 0;
        int pico = 0;
        long hecho = 0;
        int ultimo = -1;
        try (Audio.Lector l = new Audio.Lector(pcm)) {
            int n;
            while ((n = l.leer(b, 0, vent)) > 0) {
                if (can != null && can.si()) throw new Audio.Cancelacion();
                double e = 0;
                for (int i = 0; i < n * 2; i++) {
                    int v = b[i];
                    int a = v < 0 ? -v : v;
                    if (a > pico) pico = a;
                    e += (double) v * v;
                }
                e /= (n * 2.0);
                double db = 10.0 * Math.log10(e / mx + 1e-12);
                if (db > SILENCIO_DB) {
                    suma += e;
                    ventanas++;
                }
                hecho += n;
                if (prog != null) {
                    int pct = (int) Math.min(99, hecho * 100 / total);
                    if (pct != ultimo) {
                        ultimo = pct;
                        prog.porcentaje(pct);
                    }
                }
            }
        }
        m.pico = pico;
        m.hayAudio = pico > 0;
        if (pico > 0) m.picoDb = 20.0 * Math.log10(pico / 32768.0);
        if (ventanas > 0) {
            m.hayNivel = true;
            m.nivelDb = 10.0 * Math.log10(suma / ventanas / mx);
        }
        if (prog != null) prog.porcentaje(100);
        return m;
    }

    /**
     * La subida que lleva el sonido a un volumen cómodo para escuchar, en decibelios. Si ya está
     * fuerte, devuelve 0: la subida automática nunca baja el volumen.
     */
    static double subidaAutomaticaDb(Medida m) {
        if (m == null || !m.hayNivel) return 0.0;
        double db = NIVEL_COMODO_DB - m.nivelDb;
        if (db < 0) return 0.0;
        return Math.min(db, DB_MAX);
    }

    // ---------- Procesar ----------

    /** Lo que pasó al procesar: cuánto frenó el limitador, o cuánto sonido se recortó sin él. */
    static final class Estadistica {
        /** La mayor bajada que aplicó el limitador, en decibelios (0 si no frenó nada). */
        double bajadaMaxDb;
        /** Marcos en que el limitador bajó el volumen más de medio decibelio. */
        long marcosFrenados;
        long marcos;
        /** Muestras que se recortaron, cuando no hay limitador. */
        long recortadas;

        double porcentajeFrenado() {
            return marcos <= 0 ? 0.0 : 100.0 * marcosFrenados / marcos;
        }
    }

    private static short limite(double v) {
        long r = Math.round(v);
        if (r > 32767) return 32767;
        if (r < -32768) return -32768;
        return (short) r;
    }

    /**
     * Cambia el volumen de los marcos [desde, hasta) del audio de trabajo y entrega el resultado por
     * trozos. Con limitar, un limitador con mirada de 10 milisegundos baja el volumen justo antes de
     * cada parte demasiado fuerte y lo devuelve poco a poco, así que nada pasa del techo de 1 dB bajo
     * el máximo y no se oyen cortes. Sin limitar, lo que pase del máximo se recorta. Para decidir la
     * bajada se mira también el audio que rodea al tramo, aunque no se entregue.
     */
    static Estadistica procesar(File pcm, long desde, long hasta, double ganancia, boolean limitar,
            Audio.Salida salida, Audio.Progreso prog, Audio.Cancelado can, int pIni, int pFin)
            throws Exception {
        final long total = pcm.length() / B;
        final long d = Math.max(0, Math.min(desde, total));
        final long h = Math.max(d, Math.min(hasta, total));
        final Estadistica est = new Estadistica();
        est.marcos = h - d;
        if (h <= d) return est;
        final long largoTotal = h - d;
        int ultimoPct = -1;
        short[] sal = new short[TROZO * 2];

        if (!limitar) {
            short[] ent = new short[TROZO * 2];
            try (Audio.Lector l = new Audio.Lector(pcm)) {
                l.buscar(d);
                for (long a = d; a < h; a += TROZO) {
                    if (can != null && can.si()) throw new Audio.Cancelacion();
                    int n = (int) Math.min(TROZO, h - a);
                    int leidos = l.leer(ent, 0, n);
                    for (int i = 0; i < leidos * 2; i++) {
                        double v = ent[i] * ganancia;
                        if (v > 32767.0 || v < -32768.0) est.recortadas++;
                        sal[i] = limite(v);
                    }
                    Arrays.fill(sal, leidos * 2, n * 2, (short) 0);
                    salida.marcos(sal, n);
                    ultimoPct = avance(prog, pIni, pFin, a + n - d, largoTotal, ultimoPct);
                }
            }
            return est;
        }

        final int n0 = ADELANTO;
        final int capacidad = TROZO + 2 * n0;
        final short[] ent = new short[capacidad * 2];
        final double[] rr = new double[capacidad];
        final double[] mm = new double[TROZO + n0];
        final int[] cola = new int[capacidad];
        final double paso = 1.0 / (RECUPERA_SEG * Audio.HZ);
        double previo = 1.0;
        double peor = 1.0;
        try (Audio.Lector l = new Audio.Lector(pcm)) {
            for (long a = d; a < h; a += TROZO) {
                if (can != null && can.si()) throw new Audio.Cancelacion();
                final int n = (int) Math.min(TROZO, h - a);
                final long base = a - n0 + 1;
                final int largo = n + 2 * n0 - 2;

                // Los marcos de base a base + largo, con silencio fuera del audio.
                Arrays.fill(ent, 0, largo * 2, (short) 0);
                long lo = Math.max(0, base);
                long hi = Math.min(total, base + largo);
                if (hi > lo) {
                    l.buscar(lo);
                    l.leer(ent, (int) (lo - base), (int) (hi - lo));
                }

                // Cuánto habría que bajar cada marco para no pasar del techo.
                for (int j = 0; j < largo; j++) {
                    int x = Math.abs((int) ent[2 * j]);
                    int y = Math.abs((int) ent[2 * j + 1]);
                    double pk = (x > y ? x : y) * ganancia;
                    rr[j] = pk > TECHO ? TECHO / pk : 1.0;
                }

                // El mínimo de los próximos n0 marcos, con una cola de candidatos.
                int ini = 0;
                int fin = 0;
                for (int j = 0; j < largo; j++) {
                    while (fin > ini && rr[cola[fin - 1]] >= rr[j]) fin--;
                    cola[fin++] = j;
                    int w = j - n0 + 1;
                    if (w >= 0) {
                        while (cola[ini] < w) ini++;
                        mm[w] = rr[cola[ini]];
                    }
                }

                // La bajada de cada marco es el promedio de esos mínimos, así que baja suave antes de
                // la parte fuerte y nunca queda por encima de lo necesario en ella. Después de frenar,
                // el volumen solo vuelve a subir poco a poco.
                double s = 0;
                for (int k = 0; k < n0; k++) s += mm[k];
                for (int i = 0; i < n; i++) {
                    if (i > 0) s += mm[i + n0 - 1] - mm[i - 1];
                    double g = s / n0;
                    double necesaria = rr[i + n0 - 1];
                    if (g > necesaria) g = necesaria;
                    if (g > 1.0) g = 1.0;
                    double tope = previo + paso;
                    if (g > tope) g = tope;
                    previo = g;
                    if (g < peor) peor = g;
                    if (g < 0.944) est.marcosFrenados++;
                    double k = ganancia * g;
                    sal[2 * i] = limite(ent[2 * (i + n0 - 1)] * k);
                    sal[2 * i + 1] = limite(ent[2 * (i + n0 - 1) + 1] * k);
                }
                salida.marcos(sal, n);
                ultimoPct = avance(prog, pIni, pFin, a + n - d, largoTotal, ultimoPct);
            }
        }
        est.bajadaMaxDb = peor >= 1.0 ? 0.0 : -aDb(peor);
        return est;
    }

    private static int avance(Audio.Progreso prog, int pIni, int pFin, long hecho, long total,
            int ultimo) {
        if (prog == null) return ultimo;
        int pct = pIni + (int) (hecho * (pFin - pIni) / Math.max(1, total));
        if (pct != ultimo) prog.porcentaje(pct);
        return pct;
    }

    private static void aBytes(short[] st, int n, byte[] dst) {
        for (int i = 0; i < n * 2; i++) {
            dst[2 * i] = (byte) (st[i] & 0xFF);
            dst[2 * i + 1] = (byte) ((st[i] >> 8) & 0xFF);
        }
    }

    /** Cambia el volumen de todo el audio de trabajo y lo guarda en otro archivo de trabajo. */
    static Estadistica aArchivo(File entrada, File salida, double ganancia, boolean limitar,
            Audio.Progreso prog, Audio.Cancelado can) throws Exception {
        final long total = entrada.length() / B;
        if (total <= 0) throw new Exception("No hay audio que procesar.");
        if (!(ganancia >= GAN_MIN * 0.999 && ganancia <= GAN_MAX * 1.001)) {
            throw new Exception("El cambio de volumen tiene que estar entre menos 20 y más 30 decibelios.");
        }
        final byte[] bytes = new byte[TROZO * B];
        final Estadistica[] r = new Estadistica[1];
        salida.delete();
        try (OutputStream os = new BufferedOutputStream(new FileOutputStream(salida), 1 << 16)) {
            r[0] = procesar(entrada, 0, total, ganancia, limitar, (st, n) -> {
                aBytes(st, n, bytes);
                os.write(bytes, 0, n * B);
            }, prog, can, 0, 99);
        } catch (Exception e) {
            salida.delete();
            throw e;
        }
        if (prog != null) prog.porcentaje(100);
        return r[0];
    }

    /** Unos segundos del audio con el volumen cambiado, para escucharlos antes de guardar. */
    static short[] vistaPrevia(File pcm, double ganancia, boolean limitar, long desde, int segundos)
            throws Exception {
        final long total = pcm.length() / B;
        final long d = Math.max(0, Math.min(desde, total));
        final long h = Math.min(total, d + (long) segundos * Audio.HZ);
        if (h <= d) throw new Exception("No hay audio en ese punto.");
        final short[] datos = new short[(int) (h - d) * 2];
        final int[] fila = {0};
        procesar(pcm, d, h, ganancia, limitar, (st, n) -> {
            System.arraycopy(st, 0, datos, fila[0] * 2, n * 2);
            fila[0] += n;
        }, null, null, 0, 0);
        return datos;
    }
}
