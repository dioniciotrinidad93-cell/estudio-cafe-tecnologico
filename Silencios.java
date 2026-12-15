package com.cafetecnologico.estudio;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Quita los silencios largos de un audio (versión 2.5, sugerencia de DJ Cobra, de Bolivia), como al
 * editar un tutorial. Mide el volumen cada 10 milisegundos sobre el PCM de trabajo (estéreo de 16
 * bits a Audio.HZ) y llama silencio a un tramo seguido en que el volumen queda muy por debajo del de
 * la voz. De cada silencio largo se conserva una pausa corta, mitad al principio y mitad al final,
 * para que el audio no suene atropellado, y en cada corte el sonido baja y sube en 5 milisegundos
 * para que no se oiga un chasquido. No distingue la voz de la música ni del ruido: con mucho ruido
 * de fondo conviene la sensibilidad fuerte.
 */
final class Silencios {

    private Silencios() {}

    /** Cada ventana de análisis dura 10 milisegundos. */
    static final int VENTANA = Audio.HZ / 100;
    /** Lo que dura el descenso y la subida del sonido en cada corte: 5 milisegundos. */
    private static final int DESVANECE = Audio.HZ / 200;
    /** Un corte más corto que esto no vale la pena: 50 milisegundos. */
    private static final int CORTE_MINIMO = Audio.HZ / 20;

    // Para cada sensibilidad (suave, normal, fuerte): cuántas veces el ruido de fondo, qué parte de la
    // voz fuerte, y el tope de esa parte, para decidir hasta qué volumen se considera silencio.
    private static final float[] MUL_FONDO = {1.5f, 2.5f, 4.0f};
    private static final float[] MUL_VOZ = {0.015f, 0.03f, 0.06f};
    private static final float[] TOPE_VOZ = {0.06f, 0.12f, 0.20f};

    /** El volumen de cada ventana de 10 milisegundos, de 0 a 32768. Es lo que más tarda: se hace una vez. */
    static float[] niveles(File pcm, Audio.Progreso prog, Audio.Cancelado can) throws Exception {
        long marcos = pcm.length() / Audio.BYTES_MARCO;
        int n = (int) (marcos / VENTANA);
        float[] nivel = new float[n];
        short[] b = new short[VENTANA * 2];
        int ultimo = -1;
        try (Audio.Lector l = new Audio.Lector(pcm)) {
            for (int v = 0; v < n; v++) {
                if ((v & 1023) == 0) {
                    if (can != null && can.si()) throw new Audio.Cancelacion();
                    if (prog != null) {
                        int pct = (int) Math.min(99, (long) v * 100 / Math.max(1, n));
                        if (pct != ultimo) {
                            ultimo = pct;
                            prog.porcentaje(pct);
                        }
                    }
                }
                int leidos = l.leer(b, 0, VENTANA);
                if (leidos < VENTANA) {
                    return Arrays.copyOf(nivel, v);
                }
                double suma = 0;
                for (int i = 0; i < b.length; i++) {
                    double s = b[i];
                    suma += s * s;
                }
                nivel[v] = (float) Math.sqrt(suma / b.length);
            }
        }
        if (prog != null) prog.porcentaje(100);
        return nivel;
    }

    /**
     * Los tramos que se quitan, cada uno {desde, hasta} en marcos, de menor a mayor y sin cruzarse.
     * sensibilidad: 0 suave, 1 normal, 2 fuerte. minimoSeg: lo que debe durar un silencio para
     * recortarlo. dejarSeg: la pausa que se conserva en cada silencio recortado.
     */
    static List<long[]> cortes(float[] nivel, long marcosTotal, int sensibilidad, double minimoSeg,
            double dejarSeg) {
        List<long[]> r = new ArrayList<>();
        int n = nivel.length;
        int minVentanas = Math.max(10, (int) Math.round(minimoSeg * 100));
        if (n < minVentanas) return r;
        float[] orden = nivel.clone();
        Arrays.sort(orden);
        float fondo = orden[n / 20]; // lo más callado
        float voz = orden[(int) (n * 0.9)]; // lo que suena fuerte
        if (voz < 100) return r; // casi todo es silencio: no hay nada que respetar
        int s = Math.max(0, Math.min(2, sensibilidad));
        float base = Math.max(fondo * MUL_FONDO[s], voz * MUL_VOZ[s]);
        float umbral = Math.min(base, voz * TOPE_VOZ[s]);
        long mitad = Math.round(dejarSeg * Audio.HZ) / 2;
        int desde = -1;
        for (int v = 0; v <= n; v++) {
            boolean callado = v < n && nivel[v] <= umbral;
            if (callado) {
                if (desde < 0) desde = v;
            } else if (desde >= 0) {
                if (v - desde >= minVentanas) {
                    long ini = (long) desde * VENTANA;
                    boolean alFinal = v == n;
                    long fin = alFinal ? marcosTotal : (long) v * VENTANA;
                    // Al principio del audio no hay nada antes que cuidar, y al final nada después.
                    long quitarDesde = desde == 0 ? ini : ini + mitad;
                    long quitarHasta = alFinal ? fin : fin - mitad;
                    if (quitarHasta - quitarDesde >= CORTE_MINIMO) {
                        r.add(new long[] {quitarDesde, quitarHasta});
                    }
                }
                desde = -1;
            }
        }
        return r;
    }

    /** Cuántos marcos se quitan en total. */
    static long quitados(List<long[]> cortes) {
        long q = 0;
        for (long[] c : cortes) q += c[1] - c[0];
        return q;
    }

    /** Cuántos marcos tendrá el audio sin esos tramos. */
    static long marcosResultado(long total, List<long[]> cortes) {
        return total - quitados(cortes);
    }

    /** En qué marco del audio ya recortado cae el corte número i. */
    static long posicionResultado(List<long[]> cortes, int i) {
        long q = 0;
        for (int j = 0; j < i; j++) q += cortes.get(j)[1] - cortes.get(j)[0];
        return cortes.get(i)[0] - q;
    }

    /** Los tramos que se conservan, cada uno {desde, hasta} en marcos del audio original. */
    private static List<long[]> conservar(long total, List<long[]> cortes) {
        List<long[]> k = new ArrayList<>();
        long pos = 0;
        for (long[] c : cortes) {
            if (c[0] > pos) k.add(new long[] {pos, c[0]});
            pos = c[1];
        }
        if (pos < total) k.add(new long[] {pos, total});
        return k;
    }

    /**
     * Entrega el tramo [desdeRes, hastaRes) del audio ya recortado, medido en marcos del resultado.
     * Si salida no es null recibe los marcos en bloques. prog y can pueden ser null.
     */
    static void recorrer(File pcm, List<long[]> cortes, long desdeRes, long hastaRes,
            Audio.Salida salida, Audio.Progreso prog, Audio.Cancelado can) throws Exception {
        long total = pcm.length() / Audio.BYTES_MARCO;
        List<long[]> conservados = conservar(total, cortes);
        final int bloque = 8192;
        short[] buf = new short[bloque * 2];
        long antes = 0; // marcos del resultado que quedan antes del tramo que se lee
        long pedido = Math.max(1, hastaRes - desdeRes);
        long entregados = 0;
        int ultimo = -1;
        try (Audio.Lector l = new Audio.Lector(pcm)) {
            for (long[] t : conservados) {
                if (antes >= hastaRes) break;
                long a = t[0];
                long b = t[1];
                long largo = b - a;
                long ini = Math.max(desdeRes, antes);
                long fin = Math.min(hastaRes, antes + largo);
                if (fin > ini) {
                    l.buscar(a + (ini - antes));
                    long p = ini;
                    while (p < fin) {
                        if (can != null && can.si()) throw new Audio.Cancelacion();
                        int n = (int) Math.min(bloque, fin - p);
                        int leidos = l.leer(buf, 0, n);
                        if (leidos <= 0) break;
                        long desplaza = p - antes; // dónde empieza este bloque dentro del tramo
                        boolean cercaDelPrincipio = a > 0 && desplaza < DESVANECE;
                        boolean cercaDelFinal = b < total && desplaza + leidos > largo - DESVANECE;
                        if (cercaDelPrincipio || cercaDelFinal) {
                            for (int i = 0; i < leidos; i++) {
                                long off = desplaza + i;
                                double g = 1.0;
                                if (a > 0 && off < DESVANECE) g = off / (double) DESVANECE;
                                if (b < total) {
                                    long falta = largo - 1 - off;
                                    if (falta < DESVANECE) g = Math.min(g, falta / (double) DESVANECE);
                                }
                                if (g < 1.0) {
                                    buf[2 * i] = (short) Math.round(buf[2 * i] * g);
                                    buf[2 * i + 1] = (short) Math.round(buf[2 * i + 1] * g);
                                }
                            }
                        }
                        if (salida != null) salida.marcos(buf, leidos);
                        p += leidos;
                        entregados += leidos;
                        if (prog != null) {
                            int pct = (int) Math.min(99, entregados * 100 / pedido);
                            if (pct != ultimo) {
                                ultimo = pct;
                                prog.porcentaje(pct);
                            }
                        }
                    }
                }
                antes += largo;
            }
        }
    }

    /** Escribe el audio sin los tramos quitados, como PCM de trabajo. */
    static void aArchivo(File pcm, File destino, List<long[]> cortes, Audio.Progreso prog,
            Audio.Cancelado can) throws Exception {
        long total = pcm.length() / Audio.BYTES_MARCO;
        long resultado = marcosResultado(total, cortes);
        final byte[] bytes = new byte[8192 * Audio.BYTES_MARCO];
        try (OutputStream os = new BufferedOutputStream(new FileOutputStream(destino), 1 << 16)) {
            recorrer(pcm, cortes, 0, resultado, (st, n) -> {
                for (int i = 0; i < n * 2; i++) {
                    bytes[2 * i] = (byte) (st[i] & 0xFF);
                    bytes[2 * i + 1] = (byte) ((st[i] >> 8) & 0xFF);
                }
                os.write(bytes, 0, n * Audio.BYTES_MARCO);
            }, prog, can);
        }
        if (prog != null) prog.porcentaje(100);
    }

    /** Hasta segundos segundos del audio ya recortado, desde el marco desdeRes del resultado. */
    static short[] vista(File pcm, List<long[]> cortes, long desdeRes, int segundos) throws Exception {
        long total = pcm.length() / Audio.BYTES_MARCO;
        long resultado = marcosResultado(total, cortes);
        long desde = Math.max(0, Math.min(desdeRes, resultado));
        long hasta = Math.min(resultado, desde + (long) segundos * Audio.HZ);
        int n = (int) Math.max(0, hasta - desde);
        final short[] datos = new short[n * 2];
        final int[] fila = {0};
        recorrer(pcm, cortes, desde, hasta, (st, k) -> {
            System.arraycopy(st, 0, datos, fila[0] * 2, k * 2);
            fila[0] += k;
        }, null, null);
        return datos;
    }
}
