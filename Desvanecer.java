package com.cafetecnologico.estudio;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;

/**
 * Desvanecimiento del audio: el sonido entra poco a poco al principio y se apaga poco a poco al
 * final (versión 2.4, sugerencia de Ednita Castillo). Trabaja sobre el PCM de trabajo: estéreo de
 * 16 bits a Audio.HZ.
 */
final class Desvanecer {

    private Desvanecer() {}

    /** La fuerza del sonido (de 0 a 1) en un marco, con una curva suave para el oído. */
    static double fuerza(long marco, long total, long entrada, long salida) {
        double f = 1;
        if (entrada > 0 && marco < entrada) {
            double x = marco / (double) entrada;
            f = x * x;
        }
        if (salida > 0 && marco >= total - salida) {
            double x = Math.max(0, total - 1 - marco) / (double) salida;
            f *= x * x;
        }
        return f;
    }

    /** Aplica el desvanecimiento a un tramo estéreo que empieza en el marco desde. */
    static void aplicar(short[] datos, long desde, long total, long entrada, long salida) {
        for (int i = 0; i < datos.length / 2; i++) {
            double f = fuerza(desde + i, total, entrada, salida);
            if (f >= 1) continue;
            datos[2 * i] = (short) Math.round(datos[2 * i] * f);
            datos[2 * i + 1] = (short) Math.round(datos[2 * i + 1] * f);
        }
    }

    /** Escribe una copia del audio con el desvanecimiento puesto. */
    static void aArchivo(File pcm, File destino, long entrada, long salida, Audio.Progreso prog,
            Audio.Cancelado can) throws Exception {
        long total = pcm.length() / Audio.BYTES_MARCO;
        try (FileInputStream in = new FileInputStream(pcm);
                OutputStream os = new BufferedOutputStream(new FileOutputStream(destino), 1 << 16)) {
            byte[] buf = new byte[1 << 16];
            long marco = 0;
            int resto = 0;
            int leidos;
            int ultimo = -1;
            while ((leidos = in.read(buf, resto, buf.length - resto)) > 0) {
                if (can != null && can.si()) throw new Audio.Cancelacion();
                int hay = resto + leidos;
                int n = hay - hay % Audio.BYTES_MARCO;
                for (int p = 0; p < n; p += Audio.BYTES_MARCO) {
                    double f = fuerza(marco++, total, entrada, salida);
                    if (f >= 1) continue;
                    for (int c = 0; c < Audio.BYTES_MARCO; c += 2) {
                        int v = (short) ((buf[p + c] & 0xff) | (buf[p + c + 1] << 8));
                        v = (int) Math.round(v * f);
                        buf[p + c] = (byte) v;
                        buf[p + c + 1] = (byte) (v >> 8);
                    }
                }
                os.write(buf, 0, n);
                resto = hay - n;
                System.arraycopy(buf, n, buf, 0, resto);
                if (prog != null && total > 0) {
                    int pct = (int) Math.min(99, marco * 100 / total);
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
