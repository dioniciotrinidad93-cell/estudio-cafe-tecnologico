package com.cafetecnologico.estudio;

import com.naman14.androidlame.AndroidLame;
import com.naman14.androidlame.LameBuilder;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/**
 * Guarda en MP3 (versión 2.6, pedido por DJ Cobra, de Bolivia, y Mónica, de Colombia) con el
 * codificador LAME, a través de la librería TAndroidLame.
 */
final class Mp3 {

    private Mp3() {}

    /** Las opciones de formato de las herramientas de audio. El orden no debe cambiar. */
    static final String[] FORMATOS = {"M4A, recomendado: pesa poco y suena bien",
        "WAV, sin compresión: pesa mucho", "MP3, compatible con casi todo"};

    static String extension(int formato) {
        return formato == 2 ? ".mp3" : formato == 1 ? ".wav" : ".m4a";
    }

    static String mime(int formato) {
        return formato == 2 ? "audio/mpeg" : formato == 1 ? "audio/x-wav" : "audio/mp4";
    }

    /** Pasa un PCM de trabajo (estéreo de 16 bits a Audio.HZ) a un archivo MP3 de 192 kbps. */
    static void desdePcm(File pcm, long saltar, File destino, Audio.Progreso prog,
            Audio.Cancelado can) throws Exception {
        long total = Math.max(0, (pcm.length() - saltar) / Audio.BYTES_MARCO);
        AndroidLame lame;
        try {
            lame = new LameBuilder()
                    .setInSampleRate(Audio.HZ)
                    .setOutSampleRate(Audio.HZ)
                    .setOutChannels(2)
                    .setOutBitrate(192)
                    .setQuality(5)
                    .build();
        } catch (Throwable e) {
            throw new Exception("Este teléfono no pudo cargar el codificador de MP3. Guarda en M4A "
                    + "o WAV, y envía el informe del error.");
        }
        final int bloque = 8192;
        short[] izq = new short[bloque];
        short[] der = new short[bloque];
        byte[] crudo = new byte[bloque * Audio.BYTES_MARCO];
        byte[] mp3 = new byte[bloque * 5 / 4 + 7200];
        try (java.io.FileInputStream in = new java.io.FileInputStream(pcm);
                OutputStream os = new BufferedOutputStream(new FileOutputStream(destino), 1 << 16)) {
            long porSaltar = saltar;
            while (porSaltar > 0) {
                long s = in.skip(porSaltar);
                if (s <= 0) break;
                porSaltar -= s;
            }
            long hecho = 0;
            int ultimo = -1;
            while (hecho < total) {
                if (can != null && can.si()) throw new Audio.Cancelacion();
                int quiero = (int) Math.min(bloque, total - hecho) * Audio.BYTES_MARCO;
                int tengo = 0;
                while (tengo < quiero) {
                    int k = in.read(crudo, tengo, quiero - tengo);
                    if (k < 0) break;
                    tengo += k;
                }
                int n = tengo / Audio.BYTES_MARCO;
                if (n <= 0) break;
                for (int i = 0; i < n; i++) {
                    izq[i] = (short) ((crudo[4 * i] & 0xFF) | (crudo[4 * i + 1] << 8));
                    der[i] = (short) ((crudo[4 * i + 2] & 0xFF) | (crudo[4 * i + 3] << 8));
                }
                int b = lame.encode(izq, der, n, mp3);
                if (b < 0) throw new Exception("El codificador de MP3 falló (" + b + ").");
                os.write(mp3, 0, b);
                hecho += n;
                if (prog != null && total > 0) {
                    int pct = (int) Math.min(99, hecho * 100 / total);
                    if (pct != ultimo) {
                        ultimo = pct;
                        prog.porcentaje(pct);
                    }
                }
            }
            int fin = lame.flush(mp3);
            if (fin > 0) os.write(mp3, 0, fin);
        } finally {
            lame.close();
        }
        if (prog != null) prog.porcentaje(100);
    }

    /**
     * Pasa a MP3 un WAV hecho por la propia aplicación: estéreo de 16 bits a Audio.HZ, con la
     * cabecera de 44 bytes que escribe Audio.
     */
    static void desdeWav(File wav, File destino, Audio.Cancelado can) throws Exception {
        desdePcm(wav, 44, destino, null, can);
    }
}
