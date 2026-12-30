package com.cafetecnologico.estudio;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.DataInputStream;

/**
 * Marca de agua sonora (versión 2.18, sugerencia de Karime): un sonido corto o una frase que se oye
 * sobre el sonido del video en los momentos elegidos.
 */
final class MarcaSonora {

    private MarcaSonora() {}

    static final int MAX_SEG = 15;
    /** Lo que queda del sonido del video mientras suena la marca, si se pide bajarlo. */
    private static final double BAJADO = 0.35;
    private static final int RAMPA = Audio.HZ / 10;

    /**
     * Escribe en destino el sonido del video (video puede ser null si no tiene) con la marca en cada
     * inicio (en marcos). El resultado dura exactamente total marcos.
     */
    static void mezclar(File video, long total, File marca, long[] inicios, int volumen,
            boolean bajar, File destino, Audio.Progreso prog, Audio.Cancelado can)
            throws Exception {
        final int largo = (int) Math.min(marca.length() / Audio.BYTES_MARCO,
                (long) MAX_SEG * Audio.HZ);
        if (largo <= 0) throw new Exception("La marca de agua no tiene sonido.");
        byte[] m = new byte[largo * Audio.BYTES_MARCO];
        try (DataInputStream in = new DataInputStream(new FileInputStream(marca))) {
            in.readFully(m);
        }
        final double gm = volumen / 100.0;
        byte[] b = new byte[8192 * Audio.BYTES_MARCO];
        destino.delete();
        InputStream in = video == null ? null
                : new BufferedInputStream(new FileInputStream(video), 1 << 16);
        try (OutputStream os = new BufferedOutputStream(new FileOutputStream(destino), 1 << 16)) {
            int i = 0; // el último inicio que ya empezó
            int ultimoPct = -1;
            for (long p = 0; p < total; ) {
                if (can != null && can.si()) throw new Audio.Cancelacion();
                int n = (int) Math.min(8192, total - p);
                int leidos = 0;
                while (in != null && leidos < n * Audio.BYTES_MARCO) {
                    int k = in.read(b, leidos, n * Audio.BYTES_MARCO - leidos);
                    if (k < 0) break;
                    leidos += k;
                }
                java.util.Arrays.fill(b, leidos, n * Audio.BYTES_MARCO, (byte) 0);
                for (int j = 0; j < n; j++) {
                    long q = p + j;
                    while (i + 1 < inicios.length && inicios[i + 1] <= q) i++;
                    long dentro = inicios.length == 0 ? -1 : q - inicios[i];
                    if (dentro < 0 && (inicios.length == 0 || inicios[i] - q >= RAMPA)) continue;
                    double gv = 1;
                    if (bajar) {
                        // Baja y vuelve a subir poco a poco, para que no se sienta un salto.
                        double cerca = dentro < 0 ? 1 + (double) dentro / RAMPA
                                : dentro < largo ? 1 : 1 - (double) (dentro - largo) / RAMPA;
                        if (i + 1 < inicios.length) {
                            cerca = Math.max(cerca, 1 - (double) (inicios[i + 1] - q) / RAMPA);
                        }
                        gv = 1 - (1 - BAJADO) * Math.max(0, Math.min(1, cerca));
                    }
                    for (int ch = 0; ch < 2; ch++) {
                        int o = j * Audio.BYTES_MARCO + ch * 2;
                        double v = (short) ((b[o] & 0xFF) | (b[o + 1] << 8)) * gv;
                        if (dentro >= 0 && dentro < largo) {
                            int om = (int) dentro * Audio.BYTES_MARCO + ch * 2;
                            v += (short) ((m[om] & 0xFF) | (m[om + 1] << 8)) * gm;
                        }
                        long s = Math.max(-32768, Math.min(32767, Math.round(v)));
                        b[o] = (byte) s;
                        b[o + 1] = (byte) (s >> 8);
                    }
                }
                os.write(b, 0, n * Audio.BYTES_MARCO);
                p += n;
                int pct = (int) (p * 100 / total);
                if (prog != null && pct != ultimoPct) {
                    ultimoPct = pct;
                    prog.porcentaje(pct);
                }
            }
        } finally {
            if (in != null) in.close();
        }
    }
}
