package com.cafetecnologico.estudio;

import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;

import java.io.File;
import java.nio.ByteBuffer;

/**
 * Guarda en OGG con el codificador Opus de Android (versión 2.6): el formato de las notas de voz.
 * Opus trabaja a 48.000 muestras por segundo, así que antes se convierte el sonido.
 */
final class Ogg {

    private Ogg() {}

    private static final int HZ = 48000;

    static void desdePcm(File pcm, File destino, Audio.Progreso prog, Audio.Cancelado can)
            throws Exception {
        long total = pcm.length() / Audio.BYTES_MARCO;
        MediaCodec codec = null;
        MediaMuxer mux = null;
        boolean iniciado = false;
        try {
            MediaFormat f = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_OPUS, HZ, 2);
            f.setInteger(MediaFormat.KEY_BIT_RATE, 128000);
            f.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 1 << 15);
            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_OPUS);
            codec.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            codec.start();
            mux = new MediaMuxer(destino.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_OGG);
            Remuestreo ri = new Remuestreo(Audio.HZ, HZ);
            Remuestreo rd = new Remuestreo(Audio.HZ, HZ);
            short[] in = new short[4096 * 2];
            float[] l = new float[4096];
            float[] r = new float[4096];
            byte[] cola = new byte[1 << 16];
            int enCola = 0;
            int usado = 0;
            long leidos = 0;
            long enviados = 0;
            boolean colaLlena = false;
            boolean entradaFin = false;
            boolean salidaFin = false;
            boolean empujado = false;
            int pistaSalida = -1;
            int ultimo = -1;
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            try (Audio.Lector lector = new Audio.Lector(pcm)) {
                while (!salidaFin) {
                    if (can != null && can.si()) throw new Audio.Cancelacion();
                    colaLlena = usado < enCola;
                    if (!colaLlena && !empujado) {
                        int n = leidos < total
                                ? lector.leer(in, 0, (int) Math.min(4096, total - leidos)) : 0;
                        if (n > 0) {
                            leidos += n;
                            for (int i = 0; i < n; i++) {
                                l[i] = in[2 * i];
                                r[i] = in[2 * i + 1];
                            }
                        } else {
                            // Un poco de silencio al final saca las últimas muestras del filtro.
                            n = 64;
                            java.util.Arrays.fill(l, 0, n, 0);
                            java.util.Arrays.fill(r, 0, n, 0);
                            empujado = true;
                        }
                        int m = ri.convertir(l, n);
                        rd.convertir(r, n);
                        if (m * 4 > cola.length) cola = new byte[m * 8];
                        for (int i = 0; i < m; i++) {
                            int a = Math.max(-32768, Math.min(32767, Math.round(ri.salida()[i])));
                            int b = Math.max(-32768, Math.min(32767, Math.round(rd.salida()[i])));
                            cola[4 * i] = (byte) a;
                            cola[4 * i + 1] = (byte) (a >> 8);
                            cola[4 * i + 2] = (byte) b;
                            cola[4 * i + 3] = (byte) (b >> 8);
                        }
                        enCola = m * 4;
                        usado = 0;
                    }
                    if (!entradaFin) {
                        int i = codec.dequeueInputBuffer(10000);
                        if (i >= 0) {
                            ByteBuffer b = codec.getInputBuffer(i);
                            b.clear();
                            int n = Math.min(b.remaining(), enCola - usado);
                            n -= n % 4;
                            long us = enviados * 1000000L / HZ;
                            if (n > 0) {
                                b.put(cola, usado, n);
                                usado += n;
                                enviados += n / 4;
                                codec.queueInputBuffer(i, 0, n, us, 0);
                            } else if (empujado) {
                                codec.queueInputBuffer(i, 0, 0, us,
                                        MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                                entradaFin = true;
                            } else {
                                codec.queueInputBuffer(i, 0, 0, us, 0);
                            }
                        }
                    }
                    int o = codec.dequeueOutputBuffer(info, 10000);
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        pistaSalida = mux.addTrack(codec.getOutputFormat());
                        mux.start();
                        iniciado = true;
                    } else if (o >= 0) {
                        ByteBuffer b = codec.getOutputBuffer(o);
                        boolean config = (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0;
                        if (!config && info.size > 0 && iniciado) {
                            mux.writeSampleData(pistaSalida, b, info);
                        }
                        codec.releaseOutputBuffer(o, false);
                        if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            salidaFin = true;
                        }
                    }
                    if (prog != null && total > 0) {
                        int pct = (int) Math.min(99, leidos * 100 / total);
                        if (pct != ultimo) {
                            ultimo = pct;
                            prog.porcentaje(pct);
                        }
                    }
                }
            }
            if (!iniciado) throw new Exception("No pude crear el archivo OGG.");
            mux.stop();
        } finally {
            if (codec != null) {
                try {
                    codec.stop();
                } catch (Exception ignorada) {
                    // nada
                }
                codec.release();
            }
            if (mux != null) {
                try {
                    mux.release();
                } catch (Exception ignorada) {
                    // nada
                }
            }
        }
        if (prog != null) prog.porcentaje(100);
    }
}
