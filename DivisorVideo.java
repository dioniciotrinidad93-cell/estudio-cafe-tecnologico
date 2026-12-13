package com.cafetecnologico.estudio;

import android.content.Context;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.net.Uri;

import java.util.ArrayList;
import java.util.List;

/**
 * Divide un video largo en partes que no pasan de la duración elegida (versión 2.3, sugerencia de
 * Zuleika). No vuelve a codificar la imagen, así que cada parte solo puede empezar en un cuadro
 * completo del video: los cortes se hacen en el último que cabe antes del límite.
 */
final class DivisorVideo {

    private DivisorVideo() {}

    /** Margen para que ninguna parte pase del límite por un cuadro. */
    private static final long MARGEN_US = 100000;

    /**
     * Devuelve los cortes en microsegundos desde el principio: {0, corte 1, ..., duración}. Cada par
     * seguido es una parte.
     */
    static long[] cortes(Context c, Uri video, long durUs, long maximoUs, Audio.Cancelado can)
            throws Exception {
        List<Long> claves = new ArrayList<>();
        MediaExtractor e = new MediaExtractor();
        try {
            e.setDataSource(c, video, null);
            int pista = -1;
            for (int i = 0; i < e.getTrackCount(); i++) {
                String m = e.getTrackFormat(i).getString(MediaFormat.KEY_MIME);
                if (m != null && m.startsWith("video/")) {
                    pista = i;
                    break;
                }
            }
            if (pista < 0) throw new Exception("No pude leer la imagen del video.");
            e.selectTrack(pista);
            long origen = Math.max(0, e.getSampleTime());
            int n = 0;
            while (true) {
                long t = e.getSampleTime();
                if (t < 0) break;
                if ((e.getSampleFlags() & MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    claves.add(Math.max(0, t - origen));
                }
                if ((++n & 511) == 0 && can != null && can.si()) throw new Audio.Cancelacion();
                if (!e.advance()) break;
            }
        } finally {
            try {
                e.release();
            } catch (Exception ignorada) {
                // nada
            }
        }
        List<Long> r = new ArrayList<>();
        r.add(0L);
        long inicio = 0;
        while (durUs - inicio > maximoUs) {
            long mejor = -1;
            for (long k : claves) {
                if (k > inicio + 500000 && k - inicio <= maximoUs - MARGEN_US && k > mejor) mejor = k;
            }
            if (mejor < 0) {
                throw new Exception("Este video no tiene un punto de corte que permita partes tan "
                        + "cortas. Elige una duración más larga.");
            }
            r.add(mejor);
            inicio = mejor;
        }
        r.add(durUs);
        long[] a = new long[r.size()];
        for (int i = 0; i < a.length; i++) a[i] = r.get(i);
        return a;
    }
}
