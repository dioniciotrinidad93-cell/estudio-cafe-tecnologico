package com.cafetecnologico.estudio;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.Random;

/** El sonido de brillo para el logo final (versión 2.19), hecho dentro de la aplicación. */
final class Campanas {

    private Campanas() {}

    /** Escribe seg segundos en estéreo de 16 bits: cuatro campanas que suben y un destello. */
    static void escribir(File destino, double seg) throws Exception {
        final int total = (int) Math.round(seg * Audio.HZ);
        final double[] notas = {1046.5, 1318.5, 1568.0, 2093.0};
        Random azar = new Random(7);
        double antes = 0;
        try (OutputStream os = new BufferedOutputStream(new FileOutputStream(destino))) {
            for (int i = 0; i < total; i++) {
                double t = i / (double) Audio.HZ;
                double v = 0;
                for (int k = 0; k < notas.length; k++) {
                    double d = t - 0.15 - k * 0.14;
                    if (d < 0) continue;
                    double fuerza = Math.exp(-d * 2.6) * Math.min(1, d * 200);
                    v += fuerza * (Math.sin(2 * Math.PI * notas[k] * d)
                            + 0.35 * Math.sin(2 * Math.PI * notas[k] * 2.76 * d));
                }
                // El destello acompaña al brillo que cruza el logo, entre el segundo 1 y el 2,2.
                double ruido = azar.nextDouble() * 2 - 1;
                double agudo = ruido - antes;
                antes = ruido;
                if (t > 1.0 && t < 2.2) {
                    double s = Math.sin(Math.PI * (t - 1.0) / 1.2);
                    v += agudo * s * s * 0.25;
                }
                double cola = Math.min(1, (total - i) / (Audio.HZ * 0.3));
                int m = (int) Math.max(-32767, Math.min(32767, v * cola * 6500));
                for (int c = 0; c < 2; c++) {
                    os.write(m & 255);
                    os.write((m >> 8) & 255);
                }
            }
        }
    }
}
