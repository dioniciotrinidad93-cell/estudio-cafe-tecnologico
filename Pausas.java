package com.cafetecnologico.estudio;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Busca las pausas de la voz en un audio de trabajo (16 bits, estéreo, 44100 Hz), para colocar
 * efectos de sonido sin taparla (versión 2.0, sugerencia de Fernando, de Argentina). Mide el volumen
 * cada 20 milisegundos y llama pausa a un tramo de al menos tres décimas de segundo en el que el
 * volumen queda muy por debajo del de la voz. No distingue la voz de la música: con música de fondo
 * puede que no encuentre pausas.
 */
final class Pausas {

    private Pausas() {}

    private static final int HZ = 44100;
    private static final int BYTES_MARCO = 4;
    private static final int VENTANA = HZ / 50; // 20 milisegundos
    private static final int MINIMO = 15; // ventanas: 0,3 segundos

    /** Cada pausa es {inicio, fin}, en marcos. cancelado puede ser null. */
    static List<long[]> buscar(File pcm, Audio.Cancelado cancelado) throws Exception {
        long marcos = pcm.length() / BYTES_MARCO;
        int n = (int) (marcos / VENTANA);
        float[] nivel = new float[n];
        byte[] b = new byte[VENTANA * BYTES_MARCO];
        try (InputStream in = new BufferedInputStream(new FileInputStream(pcm), 1 << 16)) {
            for (int v = 0; v < n; v++) {
                if (cancelado != null && (v & 255) == 0 && cancelado.si()) {
                    throw new Audio.Cancelacion();
                }
                int leidos = 0;
                while (leidos < b.length) {
                    int r = in.read(b, leidos, b.length - leidos);
                    if (r < 0) throw new Exception("No pude leer el audio completo.");
                    leidos += r;
                }
                double suma = 0;
                for (int i = 0; i < b.length; i += 2) {
                    int s = (short) ((b[i] & 0xFF) | (b[i + 1] << 8));
                    suma += (double) s * s;
                }
                nivel[v] = (float) Math.sqrt(suma / (b.length / 2));
            }
        }
        List<long[]> l = new ArrayList<>();
        if (n < MINIMO) return l;
        float[] orden = nivel.clone();
        Arrays.sort(orden);
        float fondo = orden[n / 20]; // lo más callado
        float voz = orden[(int) (n * 0.9)]; // lo que suena fuerte
        if (voz < 100) return l; // casi todo es silencio: no hay voz que respetar
        float umbral = Math.min(voz * 0.25f, Math.max(60f, Math.max(fondo * 2.5f, voz * 0.07f)));
        int desde = -1;
        for (int v = 0; v <= n; v++) {
            boolean callado = v < n && nivel[v] <= umbral;
            if (callado) {
                if (desde < 0) desde = v;
            } else if (desde >= 0) {
                if (v - desde >= MINIMO) {
                    l.add(new long[] {(long) desde * VENTANA, (long) v * VENTANA});
                }
                desde = -1;
            }
        }
        return l;
    }
}
