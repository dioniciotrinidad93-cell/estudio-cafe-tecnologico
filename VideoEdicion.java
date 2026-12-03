package com.cafetecnologico.estudio;

import android.content.Context;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.net.Uri;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;

/**
 * Edición de video de la versión 1.3 sin volver a codificar la imagen: recortar por tiempo y cambiar
 * la velocidad. Los cuadros se copian tal cual, así que es rápido y no pierde calidad. A cambio, un
 * recorte solo puede empezar en un cuadro completo (punto de corte) del video.
 */
final class VideoEdicion {

    private VideoEdicion() {}

    private static int pista(MediaExtractor e, String prefijo) {
        for (int i = 0; i < e.getTrackCount(); i++) {
            String m = e.getTrackFormat(i).getString(MediaFormat.KEY_MIME);
            if (m != null && m.startsWith(prefijo)) return i;
        }
        return -1;
    }

    private static void cerrar(MediaExtractor e) {
        try {
            if (e != null) e.release();
        } catch (Exception ignorada) {
            // nada
        }
    }

    /** Dice si el audio del video es AAC y se puede copiar tal cual a un MP4. */
    static boolean audioCopiable(Context c, Uri video) {
        MediaExtractor e = new MediaExtractor();
        try {
            e.setDataSource(c, video, null);
            int p = pista(e, "audio/");
            return p >= 0 && MediaFormat.MIMETYPE_AUDIO_AAC.equals(
                    e.getTrackFormat(p).getString(MediaFormat.KEY_MIME));
        } catch (Exception ex) {
            return false;
        } finally {
            cerrar(e);
        }
    }

    /**
     * Busca el punto de corte para empezar en iniUs (microsegundos desde el principio del video): el
     * anterior, o el siguiente si siguiente es verdadero. Devuelve su momento desde el principio.
     */
    static long puntoDeCorte(Context c, Uri video, long iniUs, boolean siguiente) throws Exception {
        MediaExtractor e = new MediaExtractor();
        try {
            e.setDataSource(c, video, null);
            int p = pista(e, "video/");
            if (p < 0) throw new Exception("No pude leer la imagen del video.");
            e.selectTrack(p);
            long origen = Math.max(0, e.getSampleTime());
            if (iniUs <= 0) return 0;
            e.seekTo(origen + iniUs, siguiente ? MediaExtractor.SEEK_TO_NEXT_SYNC
                    : MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
            long t = e.getSampleTime();
            if (t < 0) {
                if (siguiente) {
                    throw new Exception("Después de ese momento no hay otro punto de corte. Elige "
                            + "empezar en el punto anterior.");
                }
                throw new Exception("No pude encontrar un punto de corte en ese momento.");
            }
            return Math.max(0, t - origen);
        } finally {
            cerrar(e);
        }
    }

    /** Deja un audio de trabajo exactamente con los marcos pedidos: corta lo que sobra o añade silencio. */
    static void ajustarLargo(File entrada, File salida, long marcos, Audio.Cancelado can)
            throws Exception {
        long faltan = marcos * Audio.BYTES_MARCO;
        byte[] buf = new byte[1 << 16];
        salida.delete();
        try (OutputStream os = new BufferedOutputStream(new FileOutputStream(salida), 1 << 16)) {
            if (entrada != null) {
                try (java.io.FileInputStream in = new java.io.FileInputStream(entrada)) {
                    int n;
                    while (faltan > 0 && (n = in.read(buf, 0, (int) Math.min(buf.length, faltan))) > 0) {
                        if (can != null && can.si()) throw new Audio.Cancelacion();
                        os.write(buf, 0, n);
                        faltan -= n;
                    }
                }
            }
            java.util.Arrays.fill(buf, (byte) 0);
            while (faltan > 0) {
                if (can != null && can.si()) throw new Audio.Cancelacion();
                int n = (int) Math.min(buf.length, faltan);
                os.write(buf, 0, n);
                faltan -= n;
            }
        } catch (Exception ex) {
            salida.delete();
            throw ex;
        }
    }

    /**
     * Copia el video desde iniUs (que debe ser un punto de corte) hasta finUs, con la velocidad
     * factor. El audio sale de audioNuevo (un M4A ya recortado y con su velocidad); si es null y
     * copiarAudio es verdadero, se copia el audio AAC del propio video (solo con factor 1).
     */
    static void copiar(Context c, Uri video, File audioNuevo, boolean copiarAudio, int giro,
            long iniUs, long finUs, double factor, File salida, Audio.Progreso prog,
            Audio.Cancelado can) throws Exception {
        MediaExtractor ev = new MediaExtractor();
        MediaExtractor ea = null;
        MediaMuxer mx = null;
        boolean iniciado = false;
        boolean bien = false;
        try {
            ev.setDataSource(c, video, null);
            int pv = pista(ev, "video/");
            if (pv < 0) throw new Exception("No pude leer la imagen del video.");
            ev.selectTrack(pv);
            MediaFormat fv = ev.getTrackFormat(pv);
            long origen = Math.max(0, ev.getSampleTime());
            long durUs = fv.containsKey(MediaFormat.KEY_DURATION)
                    ? fv.getLong(MediaFormat.KEY_DURATION) : 0;
            if (iniUs > 0) ev.seekTo(origen + iniUs + 500, MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
            final long base = ev.getSampleTime();
            if (base < 0) throw new Exception("No pude leer el video desde ese momento.");
            final long fin = finUs == Long.MAX_VALUE ? Long.MAX_VALUE : origen + finUs;
            if (fin <= base) throw new Exception("El tramo no tiene nada de video.");

            MediaFormat fa = null;
            final boolean propio = audioNuevo == null && copiarAudio;
            if (audioNuevo != null || propio) {
                ea = new MediaExtractor();
                if (propio) ea.setDataSource(c, video, null);
                else ea.setDataSource(audioNuevo.getAbsolutePath());
                int pa = pista(ea, "audio/");
                if (pa < 0) throw new Exception("No pude leer el audio.");
                ea.selectTrack(pa);
                fa = ea.getTrackFormat(pa);
                if (propio) ea.seekTo(base, MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
            }

            int cap = 8 << 20;
            if (fv.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                cap = Math.min(32 << 20, Math.max(cap, fv.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)));
            }
            salida.delete();
            mx = new MediaMuxer(salida.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            if (giro != 0) mx.setOrientationHint(giro);
            int tv;
            int ta = -1;
            try {
                tv = mx.addTrack(fv);
                if (fa != null) ta = mx.addTrack(fa);
            } catch (IllegalArgumentException | IllegalStateException ex) {
                throw new Exception("El video está en un formato que no se puede guardar como MP4 "
                        + "sin volver a codificarlo.");
            }
            mx.start();
            iniciado = true;

            long hasta = fin == Long.MAX_VALUE ? origen + Math.max(durUs, 1) : fin;
            final long largo = Math.max(1, hasta - base);
            final long largoSalida = fin == Long.MAX_VALUE && durUs <= 0 ? Long.MAX_VALUE
                    : (long) (largo / factor);
            ByteBuffer buf = ByteBuffer.allocate(cap);
            MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
            boolean finV = false;
            boolean finA = ea == null;
            long tope = -1; // primer cuadro, en orden de lectura, que llega al final del tramo
            long cuadros = 0;
            int ultimoPct = -1;
            while (!finV || !finA) {
                if (can != null && can.si()) throw new Audio.Cancelacion();
                long sv = Long.MAX_VALUE;
                long sa = Long.MAX_VALUE;
                if (!finV) {
                    long t = ev.getSampleTime();
                    if (t < 0 || (tope >= 0 && t > tope)) {
                        finV = true;
                    } else if (t < base) {
                        ev.advance();
                        continue;
                    } else {
                        sv = Math.round((t - base) / factor);
                    }
                }
                if (!finA) {
                    long t = ea.getSampleTime();
                    if (t < 0) {
                        finA = true;
                    } else if (propio) {
                        if (t >= fin) {
                            finA = true;
                        } else if (t < base) {
                            ea.advance();
                            continue;
                        } else {
                            sa = t - base;
                        }
                    } else if (t > largoSalida) {
                        finA = true;
                    } else {
                        sa = t;
                    }
                }
                if (finV && finA) break;
                boolean usaV = !finV && (finA || sv <= sa);
                MediaExtractor e = usaV ? ev : ea;
                buf.clear();
                int n = e.readSampleData(buf, 0);
                if (n < 0) {
                    if (usaV) finV = true;
                    else finA = true;
                    continue;
                }
                bi.offset = 0;
                bi.size = n;
                bi.presentationTimeUs = usaV ? sv : sa;
                bi.flags = (e.getSampleFlags() & MediaExtractor.SAMPLE_FLAG_SYNC) != 0
                        ? MediaCodec.BUFFER_FLAG_KEY_FRAME : 0;
                mx.writeSampleData(usaV ? tv : ta, buf, bi);
                if (usaV) {
                    cuadros++;
                    long t = ev.getSampleTime();
                    if (tope < 0 && t >= fin) tope = t;
                    if (prog != null) {
                        int pct = (int) Math.max(0, Math.min(99, (t - base) * 100 / largo));
                        if (pct != ultimoPct) {
                            ultimoPct = pct;
                            prog.porcentaje(pct);
                        }
                    }
                }
                e.advance();
            }
            if (cuadros == 0) throw new Exception("El tramo no tiene nada de video.");
            mx.stop();
            iniciado = false;
            bien = true;
        } finally {
            cerrar(ev);
            cerrar(ea);
            if (mx != null) {
                try {
                    if (iniciado) mx.stop();
                } catch (Exception ignorada) {
                    // nada
                }
                try {
                    mx.release();
                } catch (Exception ignorada) {
                    // nada
                }
            }
            if (!bien) salida.delete();
        }
        if (prog != null) prog.porcentaje(100);
    }
}
