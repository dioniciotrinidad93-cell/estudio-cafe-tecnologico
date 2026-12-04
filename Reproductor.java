package com.cafetecnologico.estudio;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Handler;
import android.os.Looper;

import java.io.File;

/**
 * Reproductor de la versión 1.4 para escuchar un audio de trabajo, pausarlo y saber en qué momento
 * va, de modo que se puedan poner marcas mientras se escucha (sugerencia de Guillermo, de
 * Argentina). Lee el audio por trozos, así que sirve igual para uno largo. Se usa solo desde el
 * hilo de la interfaz.
 */
final class Reproductor {

    private static final int TROZO = 4096; // marcos que se entregan cada vez

    private final Handler interfaz = new Handler(Looper.getMainLooper());
    private Sesion sesion;

    /** Una escucha en marcha, desde un marco hasta otro. */
    private static final class Sesion {
        AudioTrack pista;
        long desde;
        long hasta;
        volatile boolean parar = false;
    }

    boolean sonando() {
        return sesion != null;
    }

    /** El marco del audio que está sonando; -1 si no suena nada. */
    long posicion() {
        Sesion s = sesion;
        if (s == null) return -1;
        long oidos;
        synchronized (s) {
            if (s.pista == null) return s.hasta;
            oidos = s.pista.getPlaybackHeadPosition() & 0xFFFFFFFFL;
        }
        return Math.min(s.hasta, s.desde + oidos);
    }

    /** Detiene la escucha y devuelve el marco en que iba; -1 si no sonaba nada. */
    long parar() {
        Sesion s = sesion;
        if (s == null) return -1;
        long p = posicion();
        sesion = null;
        s.parar = true;
        synchronized (s) {
            if (s.pista != null) {
                try {
                    s.pista.pause();
                    s.pista.flush();
                } catch (Exception ignorada) {
                    // nada
                }
            }
        }
        return p;
    }

    /**
     * Reproduce el tramo [desde, hasta). Al llegar al final llama a alTerminar con null; si no se
     * pudo reproducir, lo llama con la explicación. No lo llama si la escucha se detiene antes.
     */
    void reproducir(final File pcm, long desde, long hasta,
            final java.util.function.Consumer<String> alTerminar) throws Exception {
        parar();
        long total = pcm.length() / Audio.BYTES_MARCO;
        final Sesion s = new Sesion();
        s.desde = Math.max(0, Math.min(desde, total));
        s.hasta = Math.max(s.desde, Math.min(hasta, total));
        int minimo = AudioTrack.getMinBufferSize(Audio.HZ, AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT);
        final int bufer = Math.max(minimo, TROZO * Audio.BYTES_MARCO * 2);
        s.pista = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(new AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(Audio.HZ)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build())
                .setBufferSizeInBytes(bufer)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build();
        sesion = s;
        s.pista.play();
        new Thread(() -> {
            String error = null;
            try (Audio.Lector l = new Audio.Lector(pcm)) {
                l.buscar(s.desde);
                short[] b = new short[TROZO * 2];
                long faltan = s.hasta - s.desde;
                while (faltan > 0 && !s.parar) {
                    int n = l.leer(b, 0, (int) Math.min(TROZO, faltan));
                    if (n <= 0) break;
                    escribir(s, b, n * 2);
                    faltan -= n;
                }
                // Un poco de silencio al final, para que los tramos muy cortos también suenen enteros.
                java.util.Arrays.fill(b, (short) 0);
                for (int k = bufer / Audio.BYTES_MARCO; k > 0 && !s.parar; k -= TROZO) {
                    escribir(s, b, b.length);
                }
                long largo = s.hasta - s.desde;
                long antes = -1;
                int quieto = 0;
                while (!s.parar && quieto < 50) {
                    long oidos = s.pista.getPlaybackHeadPosition() & 0xFFFFFFFFL;
                    if (oidos >= largo) break;
                    quieto = oidos == antes ? quieto + 1 : 0;
                    antes = oidos;
                    Thread.sleep(20);
                }
            } catch (Exception e) {
                error = "No pude reproducir el audio.";
            } finally {
                final String falla = error;
                interfaz.post(() -> {
                    boolean vigente = sesion == s;
                    if (vigente) sesion = null;
                    synchronized (s) {
                        try {
                            s.pista.release();
                        } catch (Exception ignorada) {
                            // nada
                        }
                        s.pista = null;
                    }
                    if (vigente) alTerminar.accept(falla);
                });
            }
        }).start();
    }

    private static void escribir(Sesion s, short[] b, int largo) throws Exception {
        int hecho = 0;
        while (hecho < largo && !s.parar) {
            int n = s.pista.write(b, hecho, largo - hecho, AudioTrack.WRITE_NON_BLOCKING);
            if (n < 0) throw new Exception("El teléfono no aceptó el audio.");
            if (n == 0) Thread.sleep(10);
            hecho += n;
        }
    }
}
