package com.cafetecnologico.estudio;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.Arrays;

/**
 * Reduce el ruido de fondo de un audio (versión 2.6, sugerencia de Israel, de Venezuela) con la red
 * de RNNoise. Trabaja sobre el PCM de trabajo (estéreo de 16 bits a Audio.HZ): lo pasa a 48.000,
 * lo limpia, lo devuelve a 44.100 y lo mezcla con el original según la intensidad elegida.
 */
final class LimpiarRuido {

    private LimpiarRuido() {}

    private static final int HZ_RED = 48000;
    /** El retraso de la red (480 muestras a 48.000) medido en muestras a 44.100. */
    private static final int RETRASO = RedRuido.CUADRO * Audio.HZ / HZ_RED;

    /** Un canal que se va limpiando por tramos. Entrega el sonido ya alineado con el original. */
    private static final class Canal {
        final Remuestreo ida = new Remuestreo(Audio.HZ, HZ_RED);
        final Remuestreo vuelta = new Remuestreo(HZ_RED, Audio.HZ);
        final RedRuido red = new RedRuido();
        final float[] cuadro = new float[RedRuido.CUADRO];
        int enCuadro;
        int porSaltar = RETRASO;
        float[] listas = new float[1 << 15];
        int cuantas;

        void agregar(float[] entrada, int n) {
            int m = ida.convertir(entrada, n);
            float[] a = ida.salida();
            for (int i = 0; i < m; i++) {
                cuadro[enCuadro++] = a[i];
                if (enCuadro == RedRuido.CUADRO) {
                    red.procesar(cuadro, cuadro);
                    enCuadro = 0;
                    int k = vuelta.convertir(cuadro, RedRuido.CUADRO);
                    float[] b = vuelta.salida();
                    for (int j = 0; j < k; j++) {
                        if (porSaltar > 0) {
                            porSaltar--;
                            continue;
                        }
                        if (cuantas == listas.length) listas = Arrays.copyOf(listas, cuantas * 2);
                        listas[cuantas++] = b[j];
                    }
                }
            }
        }

        void quitar(int n) {
            System.arraycopy(listas, n, listas, 0, cuantas - n);
            cuantas -= n;
        }
    }

    private static short corto(float v) {
        if (v > 32767f) return 32767;
        if (v < -32768f) return -32768;
        return (short) Math.round(v);
    }

    /** true si los dos canales son iguales (una grabación mono): así se limpia una sola vez. */
    private static boolean esMono(File pcm, long marcos) throws Exception {
        short[] b = new short[8192 * 2];
        try (Audio.Lector l = new Audio.Lector(pcm)) {
            long hecho = 0;
            while (hecho < marcos) {
                int n = l.leer(b, 0, (int) Math.min(8192, marcos - hecho));
                if (n <= 0) break;
                for (int i = 0; i < n; i++) {
                    if (b[2 * i] != b[2 * i + 1]) return false;
                }
                hecho += n;
            }
        }
        return true;
    }

    /**
     * Escribe en destino el audio de pcm (desde el marco desde, hasta el marco hasta) con menos
     * ruido. intensidad va de 0 a 1: cuánto pesa el sonido limpio frente al original.
     */
    static void aArchivo(File pcm, File destino, long desde, long hasta, float intensidad,
            Audio.Progreso prog, Audio.Cancelado can) throws Exception {
        long total = pcm.length() / Audio.BYTES_MARCO;
        desde = Math.max(0, Math.min(desde, total));
        hasta = Math.max(desde, Math.min(hasta, total));
        long pedido = hasta - desde;
        boolean mono = esMono(pcm, total);
        Canal izq = new Canal();
        Canal der = mono ? null : new Canal();
        final int bloque = 4096;
        short[] in = new short[bloque * 2];
        float[] l = new float[bloque];
        float[] r = new float[bloque];
        short[] pendientes = new short[1 << 16]; // el original que espera a su versión limpia
        int enEspera = 0;
        byte[] bytes = new byte[1 << 16];
        long leidosTotal = 0;
        long escritos = 0;
        int ultimo = -1;
        try (Audio.Lector lector = new Audio.Lector(pcm);
                OutputStream os = new BufferedOutputStream(new FileOutputStream(destino), 1 << 16)) {
            lector.buscar(desde);
            while (escritos < pedido) {
                if (can != null && can.si()) throw new Audio.Cancelacion();
                int n = 0;
                if (leidosTotal < pedido) {
                    n = lector.leer(in, 0, (int) Math.min(bloque, pedido - leidosTotal));
                    if (n <= 0) {
                        pedido = leidosTotal;
                        continue;
                    }
                    leidosTotal += n;
                    if ((enEspera + n) * 2 > pendientes.length) {
                        pendientes = Arrays.copyOf(pendientes, (enEspera + n) * 4);
                    }
                    System.arraycopy(in, 0, pendientes, enEspera * 2, n * 2);
                    enEspera += n;
                    for (int i = 0; i < n; i++) {
                        l[i] = in[2 * i];
                        r[i] = in[2 * i + 1];
                    }
                } else {
                    // Ya se leyó todo: se empuja silencio para sacar lo que la red tiene dentro.
                    n = bloque;
                    Arrays.fill(l, 0);
                    Arrays.fill(r, 0);
                }
                izq.agregar(l, n);
                if (der != null) der.agregar(r, n);
                int listas = der == null ? izq.cuantas : Math.min(izq.cuantas, der.cuantas);
                int k = (int) Math.min(Math.min(listas, enEspera), pedido - escritos);
                if (k * 4 > bytes.length) bytes = new byte[k * 8];
                for (int i = 0; i < k; i++) {
                    float ci = izq.listas[i];
                    float cd = der == null ? ci : der.listas[i];
                    short si = corto(intensidad * ci + (1 - intensidad) * pendientes[2 * i]);
                    short sd = corto(intensidad * cd + (1 - intensidad) * pendientes[2 * i + 1]);
                    bytes[4 * i] = (byte) si;
                    bytes[4 * i + 1] = (byte) (si >> 8);
                    bytes[4 * i + 2] = (byte) sd;
                    bytes[4 * i + 3] = (byte) (sd >> 8);
                }
                os.write(bytes, 0, k * 4);
                izq.quitar(k);
                if (der != null) der.quitar(k);
                System.arraycopy(pendientes, k * 2, pendientes, 0, (enEspera - k) * 2);
                enEspera -= k;
                escritos += k;
                if (prog != null && pedido > 0) {
                    int pct = (int) Math.min(99, escritos * 100 / pedido);
                    if (pct != ultimo) {
                        ultimo = pct;
                        prog.porcentaje(pct);
                    }
                }
            }
        }
        if (prog != null) prog.porcentaje(100);
    }
}
