package com.cafetecnologico.estudio;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.media.Image;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaMuxer;
import android.net.Uri;

import java.io.File;
import java.nio.ByteBuffer;

/**
 * Cambia la imagen de un tramo de un video por una foto del teléfono, conservando el sonido
 * (versión 1.5, sugerencia de Carlos, de Colombia). A diferencia del recorte, aquí la imagen sí se
 * vuelve a codificar: cada cuadro del video se lee y, dentro del tramo, se pone la foto. Así el
 * cambio ocurre en el momento marcado, sin depender de los puntos de corte del video.
 */
final class FotoEnVideo {

    private FotoEnVideo() {}

    static final String[] NOMBRES_PARTE = {"el centro", "la parte de arriba o la izquierda",
        "la parte de abajo o la derecha"};
    static final String[] NOMBRES_GIRO = {"Sin girar", "Girada un cuarto de vuelta a la derecha",
        "Girada media vuelta, de cabeza", "Girada un cuarto de vuelta a la izquierda"};

    /** El lado más largo que se guarda; los videos más grandes se reducen. */
    private static final int LADO_MAX = 1920;

    /** Cómo se acomoda la foto en el cuadro. */
    static final class Ajuste {
        int encuadre = 1; // ver Video.NOMBRES_ENCUADRE
        int parte = 0; // al rellenar, qué parte de la foto se conserva
        int giro = 0; // cuartos de vuelta a la derecha
    }

    /** El tamaño de guardado, en la orientación en que el video está grabado por dentro. */
    private static int[] tamanoBase(Video.Info info, int ladoMax) throws Exception {
        if (info.ancho <= 0 || info.alto <= 0) {
            throw new Exception("No pude saber el tamaño de este video.");
        }
        double f = Math.min(1.0, (double) ladoMax / Math.max(info.ancho, info.alto));
        int w = Math.max(16, (int) Math.round(info.ancho * f)) & ~1;
        int h = Math.max(16, (int) Math.round(info.alto * f)) & ~1;
        return new int[] {w, h};
    }

    private static boolean acostado(int giro) {
        return giro == 90 || giro == 270;
    }

    /** El tamaño del cuadro tal como se ve al reproducirlo. */
    static int[] tamanoVisto(Video.Info info) throws Exception {
        int[] t = tamanoBase(info, LADO_MAX);
        return acostado(info.giro) ? new int[] {t[1], t[0]} : t;
    }

    private static Bitmap girar(Bitmap b, int grados) {
        if (grados % 360 == 0) return b;
        Matrix m = new Matrix();
        m.postRotate(grados);
        Bitmap r = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
        if (r != b) b.recycle();
        return r;
    }

    private static Bitmap cargarFoto(Context c, Uri foto, Ajuste a, int w, int h) throws Exception {
        return girar(Video.cargar(c, foto, Math.max(w, h)), a.giro * 90);
    }

    /** El cuadro con la foto ya acomodada, de ancho w y alto h. */
    static Bitmap componer(Context c, Uri foto, Ajuste a, int w, int h) throws Exception {
        Bitmap src = cargarFoto(c, foto, a, w, h);
        Bitmap dest = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(dest);
        Paint pt = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        cv.drawColor(Color.BLACK);
        int sw = src.getWidth();
        int sh = src.getHeight();
        if (a.encuadre == 1) {
            // Fondo borroso: la misma foto muy reducida y vuelta a agrandar.
            int pw = Math.max(8, w / 24);
            int ph = Math.max(8, h / 24);
            Bitmap peq = Bitmap.createBitmap(pw, ph, Bitmap.Config.ARGB_8888);
            float s = Math.max((float) pw / sw, (float) ph / sh);
            new Canvas(peq).drawBitmap(src, null, new RectF((pw - sw * s) / 2, (ph - sh * s) / 2,
                    (pw + sw * s) / 2, (ph + sh * s) / 2), pt);
            cv.drawBitmap(peq, null, new RectF(0, 0, w, h), pt);
            peq.recycle();
            cv.drawColor(Color.argb(110, 0, 0, 0));
        }
        float s = a.encuadre == 0 ? Math.max((float) w / sw, (float) h / sh)
                : Math.min((float) w / sw, (float) h / sh);
        float dw = sw * s;
        float dh = sh * s;
        float x = (w - dw) / 2;
        float y = (h - dh) / 2;
        if (a.encuadre == 0 && a.parte != 0) {
            x = a.parte == 1 ? 0 : w - dw;
            y = a.parte == 1 ? 0 : h - dh;
        }
        cv.drawBitmap(src, null, new RectF(x, y, x + dw, y + dh), pt);
        src.recycle();
        return dest;
    }

    private static String forma(int w, int h) {
        if (Math.abs(w - h) <= Math.max(w, h) / 20) return "cuadrado";
        return w > h ? "horizontal" : "vertical";
    }

    /** Dice con palabras cómo queda la foto dentro del video, para revisarlo sin verlo. */
    static String comoQueda(Context c, Uri foto, Video.Info info, Ajuste a) throws Exception {
        int[] t = tamanoVisto(info);
        int w = t[0];
        int h = t[1];
        Bitmap src = cargarFoto(c, foto, a, w, h);
        int sw = src.getWidth();
        int sh = src.getHeight();
        src.recycle();
        String f = forma(sw, sh);
        StringBuilder r = new StringBuilder("El video es " + forma(w, h) + " y la foto es "
                + ("cuadrado".equals(f) ? "cuadrada" : f) + ". ");
        double rf = (double) sw / sh;
        double rv = (double) w / h;
        // Qué parte de la dimensión que no coincide queda ocupada.
        int sobra = (int) Math.round(100 * (1 - Math.min(rf, rv) / Math.max(rf, rv)));
        boolean fotoMasAncha = rf > rv;
        if (sobra < 2) {
            r.append("La foto llena el cuadro completo, prácticamente sin recortes ni franjas.");
        } else if (a.encuadre == 0) {
            r.append("La foto llena todo el cuadro y se recorta cerca del ").append(sobra)
                    .append(" por ciento de su ").append(fotoMasAncha ? "ancho" : "alto").append(": ");
            if (a.parte == 0) {
                r.append(fotoMasAncha ? "la mitad por cada lado." : "la mitad arriba y la mitad abajo.");
            } else if (a.parte == 1) {
                r.append(fotoMasAncha ? "todo por la derecha." : "todo por abajo.");
            } else {
                r.append(fotoMasAncha ? "todo por la izquierda." : "todo por arriba.");
            }
        } else {
            r.append("La foto se ve completa y quedan franjas ")
                    .append(a.encuadre == 1 ? "con fondo borroso " : "negras ")
                    .append(fotoMasAncha ? "arriba y abajo" : "a la izquierda y a la derecha")
                    .append(", que ocupan en total cerca del ").append(sobra)
                    .append(" por ciento del cuadro.");
        }
        if (Math.max(sw, sh) < Math.max(w, h) * 2 / 3) {
            r.append(" La foto es pequeña para este video y puede verse borrosa.");
        }
        return r.toString();
    }

    // ---------- Guardar el video ----------

    private static void cerrar(MediaExtractor e) {
        try {
            if (e != null) e.release();
        } catch (Exception ignorada) {
            // nada
        }
    }

    private static int pista(MediaExtractor e, String prefijo) {
        for (int i = 0; i < e.getTrackCount(); i++) {
            String m = e.getTrackFormat(i).getString(MediaFormat.KEY_MIME);
            if (m != null && m.startsWith(prefijo)) return i;
        }
        return -1;
    }

    private static int entero(MediaFormat f, String clave, int porDefecto) {
        try {
            return f.containsKey(clave) ? f.getInteger(clave) : porDefecto;
        } catch (Exception e) {
            return porDefecto;
        }
    }

    private static int bitsPorSegundo(Context c, Uri video, int w, int h, int fps) {
        int calculado = (int) Math.min(14000000L, Math.max(1500000L, (long) (w * (double) h * fps * 0.12)));
        MediaMetadataRetriever mr = new MediaMetadataRetriever();
        try {
            mr.setDataSource(c, video);
            String s = mr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE);
            long original = s == null ? 0 : Long.parseLong(s.trim());
            // No hace falta gastar mucho más que el original, pero volver a codificar pide margen.
            if (original > 0) {
                return (int) Math.min(calculado, Math.max(1500000L, original * 3 / 2));
            }
        } catch (Exception ignorada) {
            // se usa el valor calculado
        } finally {
            try {
                mr.release();
            } catch (Exception ignorada) {
                // nada
            }
        }
        return calculado;
    }

    private static MediaCodec crearCodificador(Context c, Uri video, MediaFormat origen,
            int w, int h) throws Exception {
        int fps = Math.max(1, Math.min(60, entero(origen, MediaFormat.KEY_FRAME_RATE, 30)));
        MediaFormat f = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h);
        f.setInteger(MediaFormat.KEY_COLOR_FORMAT,
                MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
        f.setInteger(MediaFormat.KEY_BIT_RATE, bitsPorSegundo(c, video, w, h, fps));
        f.setInteger(MediaFormat.KEY_FRAME_RATE, fps);
        f.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2);
        f.setInteger(MediaFormat.KEY_COLOR_STANDARD,
                entero(origen, MediaFormat.KEY_COLOR_STANDARD, MediaFormat.COLOR_STANDARD_BT709));
        f.setInteger(MediaFormat.KEY_COLOR_RANGE,
                entero(origen, MediaFormat.KEY_COLOR_RANGE, MediaFormat.COLOR_RANGE_LIMITED));
        for (int intento = 0; intento < 2; intento++) {
            MediaCodec enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
            try {
                enc.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
                return enc;
            } catch (Exception e) {
                enc.release();
                // Segundo intento sin los datos de color, que algunos teléfonos no aceptan.
                f.removeKey(MediaFormat.KEY_COLOR_STANDARD);
                f.removeKey(MediaFormat.KEY_COLOR_RANGE);
            }
        }
        return null;
    }

    /** Un cuadro en tres planos, del tamaño de guardado. */
    private static final class Cuadro {
        final byte[] y;
        final byte[] u;
        final byte[] v;

        Cuadro(int w, int h) {
            y = new byte[w * h];
            u = new byte[w * h / 4];
            v = new byte[w * h / 4];
        }
    }

    /** Copia un plano del cuadro leído, reduciéndolo si hace falta. */
    private static void leerPlano(Image.Plane pl, int x0, int y0, int sw, int sh, byte[] dst,
            int dw, int dh) {
        ByteBuffer b = pl.getBuffer().duplicate();
        int rs = pl.getRowStride();
        int ps = pl.getPixelStride();
        int base = b.position();
        byte[] fila = new byte[(sw - 1) * ps + 1];
        int[] mapa = new int[dw];
        for (int i = 0; i < dw; i++) mapa[i] = (int) ((long) i * sw / dw) * ps;
        for (int j = 0; j < dh; j++) {
            int origen = y0 + (int) ((long) j * sh / dh);
            b.position(base + origen * rs + x0 * ps);
            if (ps == 1 && sw == dw) {
                b.get(dst, j * dw, dw);
            } else {
                b.get(fila, 0, fila.length);
                int d = j * dw;
                for (int i = 0; i < dw; i++) dst[d + i] = fila[mapa[i]];
            }
        }
    }

    private static void leerCuadro(Image im, Cuadro q, int w, int h) throws Exception {
        if (im.getFormat() != ImageFormat.YUV_420_888) {
            throw new Exception("Este video usa un tipo de color que todavía no puedo editar, por "
                    + "ejemplo HDR. Prueba con otro video.");
        }
        Rect r = im.getCropRect();
        Image.Plane[] p = im.getPlanes();
        leerPlano(p[0], r.left, r.top, r.width(), r.height(), q.y, w, h);
        leerPlano(p[1], r.left / 2, r.top / 2, r.width() / 2, r.height() / 2, q.u, w / 2, h / 2);
        leerPlano(p[2], r.left / 2, r.top / 2, r.width() / 2, r.height() / 2, q.v, w / 2, h / 2);
    }

    /** El codificador y el archivo temporal donde se va escribiendo la imagen nueva. */
    private static final class Salida {
        MediaCodec enc;
        MediaMuxer mx;
        final int[] est = {-1, 0};
        final MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
        boolean fin = false;
        int w;
        int h;
        long ultimoPts = -1;
        long cuadros = 0;

        private int esperarEntrada(Audio.Cancelado can) throws Exception {
            long limite = System.currentTimeMillis() + 20000;
            while (true) {
                if (can != null && can.si()) throw new Audio.Cancelacion();
                int i = enc.dequeueInputBuffer(5000);
                if (i >= 0) return i;
                if (Video.drenar(enc, mx, est, bi, 0)) fin = true;
                if (System.currentTimeMillis() > limite) {
                    throw new Exception("El codificador de video del teléfono dejó de responder.");
                }
            }
        }

        void poner(Cuadro q, long pts, Audio.Cancelado can) throws Exception {
            if (pts <= ultimoPts) return;
            int i = esperarEntrada(can);
            Image im = enc.getInputImage(i);
            if (im == null) {
                throw new Exception("El codificador de video de este teléfono no permite editar "
                        + "la imagen.");
            }
            Image.Plane[] p = im.getPlanes();
            Video.copiarPlano(p[0], q.y, w, h);
            Video.copiarPlano(p[1], q.u, w / 2, h / 2);
            Video.copiarPlano(p[2], q.v, w / 2, h / 2);
            enc.queueInputBuffer(i, 0, w * h * 3 / 2, pts, 0);
            ultimoPts = pts;
            cuadros++;
            if (Video.drenar(enc, mx, est, bi, 0)) fin = true;
        }

        void terminar(Audio.Cancelado can) throws Exception {
            int i = esperarEntrada(can);
            enc.queueInputBuffer(i, 0, 0, ultimoPts + 1, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
            long limite = System.currentTimeMillis() + 30000;
            while (!fin) {
                if (can != null && can.si()) throw new Audio.Cancelacion();
                if (Video.drenar(enc, mx, est, bi, 10000)) fin = true;
                if (System.currentTimeMillis() > limite) {
                    throw new Exception("El codificador de video del teléfono no terminó.");
                }
            }
            mx.stop();
            est[1] = 0;
        }

        void cerrar() {
            if (enc != null) {
                try {
                    enc.stop();
                } catch (Exception ignorada) {
                    // nada
                }
                try {
                    enc.release();
                } catch (Exception ignorada) {
                    // nada
                }
            }
            if (mx != null) {
                try {
                    if (est[1] == 1) mx.stop();
                } catch (Exception ignorada) {
                    // nada
                }
                try {
                    mx.release();
                } catch (Exception ignorada) {
                    // nada
                }
            }
        }
    }

    /**
     * Escribe en temporal la imagen del video con la foto puesta entre iniUs y finUs (microsegundos
     * desde el principio; Long.MAX_VALUE para llegar hasta el final). No escribe el sonido.
     */
    static void cambiarImagen(Context c, Uri video, Video.Info info, Uri foto, Ajuste ajuste,
            long iniUs, long finUs, File temporal, Audio.Progreso prog, Audio.Cancelado can)
            throws Exception {
        MediaExtractor ex = new MediaExtractor();
        MediaCodec dec = null;
        Salida s = new Salida();
        try {
            ex.setDataSource(c, video, null);
            int p = pista(ex, "video/");
            if (p < 0) throw new Exception("No pude leer la imagen del video.");
            ex.selectTrack(p);
            MediaFormat fv = ex.getTrackFormat(p);
            int transferencia = entero(fv, MediaFormat.KEY_COLOR_TRANSFER, 0);
            if (transferencia == MediaFormat.COLOR_TRANSFER_ST2084
                    || transferencia == MediaFormat.COLOR_TRANSFER_HLG) {
                throw new Exception("Este video está grabado en HDR y todavía no puedo cambiar su "
                        + "imagen. Prueba con otro video, o graba con el HDR apagado.");
            }
            final long origen = Math.max(0, ex.getSampleTime());
            final long durUs = Math.max(1, Math.round(info.seg * 1000000));

            // El tamaño original, o uno más pequeño si el codificador del teléfono no lo acepta.
            int[] t = null;
            for (int lado : new int[] {LADO_MAX, 1280, 854}) {
                t = tamanoBase(info, lado);
                s.enc = crearCodificador(c, video, fv, t[0], t[1]);
                if (s.enc == null) {
                    // Muchos codificadores piden medidas múltiplos de 16.
                    t = new int[] {Math.max(16, t[0] & ~15), Math.max(16, t[1] & ~15)};
                    s.enc = crearCodificador(c, video, fv, t[0], t[1]);
                }
                if (s.enc != null) break;
            }
            if (s.enc == null) {
                throw new Exception("El codificador de video del teléfono no aceptó el tamaño de "
                        + "este video.");
            }
            final int w = t[0];
            final int h = t[1];
            s.w = w;
            s.h = h;

            // La foto se acomoda como se ve el video y después se gira como está grabado por dentro.
            boolean acostado = acostado(info.giro);
            Bitmap visto = componer(c, foto, ajuste, acostado ? h : w, acostado ? w : h);
            Bitmap dentro = girar(visto, (360 - info.giro) % 360);
            Cuadro cuadroFoto = new Cuadro(w, h);
            Video.aYuv(dentro, w, h, new int[w * h], cuadroFoto.y, cuadroFoto.u, cuadroFoto.v);
            dentro.recycle();

            s.enc.start();
            temporal.delete();
            s.mx = new MediaMuxer(temporal.getAbsolutePath(),
                    MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);

            MediaFormat entrada = ex.getTrackFormat(p);
            entrada.setInteger(MediaFormat.KEY_COLOR_FORMAT,
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
            try {
                dec = MediaCodec.createDecoderByType(fv.getString(MediaFormat.KEY_MIME));
                dec.configure(entrada, null, null, 0);
            } catch (Exception e) {
                throw new Exception("Este teléfono no puede leer la imagen de este video para "
                        + "editarla.");
            }
            dec.start();

            Cuadro actual = new Cuadro(w, h);
            Cuadro anterior = new Cuadro(w, h);
            long antes = -1; // momento del cuadro anterior
            long conFoto = 0;
            boolean finEntrada = false;
            boolean finSalida = false;
            int ultimoPct = -1;
            long limite = System.currentTimeMillis() + 30000;
            MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
            while (!finSalida) {
                if (can != null && can.si()) throw new Audio.Cancelacion();
                if (!finEntrada) {
                    int i = dec.dequeueInputBuffer(5000);
                    if (i >= 0) {
                        ByteBuffer b = dec.getInputBuffer(i);
                        int n = ex.readSampleData(b, 0);
                        if (n < 0) {
                            dec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                            finEntrada = true;
                        } else {
                            dec.queueInputBuffer(i, 0, n, ex.getSampleTime(), 0);
                            ex.advance();
                        }
                        limite = System.currentTimeMillis() + 30000;
                    }
                }
                int o = dec.dequeueOutputBuffer(bi, 5000);
                if (o >= 0) {
                    limite = System.currentTimeMillis() + 30000;
                    if (bi.size > 0) {
                        long pts = Math.max(0, bi.presentationTimeUs - origen);
                        boolean dentroDelTramo = pts >= iniUs && pts < finUs;
                        Image im = dec.getOutputImage(o);
                        if (im == null) {
                            throw new Exception("Este teléfono no permite leer los cuadros de este "
                                    + "video.");
                        }
                        try {
                            leerCuadro(im, actual, w, h);
                        } finally {
                            im.close();
                        }
                        // En videos con pocos cuadros, el cambio se pone justo en el momento marcado.
                        if (antes >= 0 && antes < iniUs && pts > iniUs && iniUs < finUs) {
                            s.poner(cuadroFoto, iniUs, can);
                            conFoto++;
                        }
                        if (antes >= 0 && finUs < pts && antes < finUs) {
                            // La imagen que correspondía al terminar el tramo.
                            s.poner(anterior, finUs, can);
                        }
                        s.poner(dentroDelTramo ? cuadroFoto : actual, pts, can);
                        if (dentroDelTramo) conFoto++;
                        Cuadro cambio = anterior;
                        anterior = actual;
                        actual = cambio;
                        antes = pts;
                        if (prog != null) {
                            int pct = (int) Math.min(99, pts * 100 / durUs);
                            if (pct != ultimoPct) {
                                ultimoPct = pct;
                                prog.porcentaje(pct);
                            }
                        }
                    }
                    dec.releaseOutputBuffer(o, false);
                    if ((bi.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) finSalida = true;
                }
                if (System.currentTimeMillis() > limite) {
                    throw new Exception("El teléfono dejó de leer el video.");
                }
            }
            if (antes < 0) throw new Exception("No pude leer ningún cuadro del video.");
            // El tramo empieza después del último cuadro: se pone la foto en ese momento.
            if (antes < iniUs && iniUs < durUs) {
                s.poner(cuadroFoto, iniUs, can);
                conFoto++;
            }
            if (conFoto == 0) {
                throw new Exception("En el tramo marcado no quedó ningún cuadro. Alarga la "
                        + "selección.");
            }
            s.terminar(can);
        } catch (Exception e) {
            temporal.delete();
            throw e;
        } finally {
            if (dec != null) {
                try {
                    dec.stop();
                } catch (Exception ignorada) {
                    // nada
                }
                try {
                    dec.release();
                } catch (Exception ignorada) {
                    // nada
                }
            }
            s.cerrar();
            cerrar(ex);
        }
    }

    /**
     * Junta la imagen nueva con el sonido. Si audioM4a es null, copia el sonido AAC del propio video
     * original (si copiarOriginal), sin volver a comprimirlo; si no, usa ese archivo.
     */
    static void ponerSonido(Context c, File imagen, Uri original, File audioM4a,
            boolean copiarOriginal, int giro, double seg, File salida, Audio.Cancelado can)
            throws Exception {
        MediaExtractor ev = new MediaExtractor();
        MediaExtractor ea = null;
        MediaMuxer mx = null;
        boolean iniciado = false;
        boolean bien = false;
        try {
            ev.setDataSource(imagen.getAbsolutePath());
            int pv = pista(ev, "video/");
            if (pv < 0) throw new Exception("No pude leer la imagen nueva.");
            ev.selectTrack(pv);
            long origen = 0;
            MediaFormat fa = null;
            if (audioM4a != null || copiarOriginal) {
                ea = new MediaExtractor();
                if (audioM4a != null) {
                    ea.setDataSource(audioM4a.getAbsolutePath());
                } else {
                    MediaExtractor o = new MediaExtractor();
                    try {
                        o.setDataSource(c, original, null);
                        int p = pista(o, "video/");
                        if (p >= 0) {
                            o.selectTrack(p);
                            origen = Math.max(0, o.getSampleTime());
                        }
                    } finally {
                        cerrar(o);
                    }
                    ea.setDataSource(c, original, null);
                }
                int pa = pista(ea, "audio/");
                if (pa < 0) throw new Exception("No pude leer el sonido del video.");
                ea.selectTrack(pa);
                fa = ea.getTrackFormat(pa);
            }
            salida.delete();
            mx = new MediaMuxer(salida.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            if (giro != 0) mx.setOrientationHint(giro);
            int tv = mx.addTrack(ev.getTrackFormat(pv));
            int ta = fa == null ? -1 : mx.addTrack(fa);
            mx.start();
            iniciado = true;
            ByteBuffer buf = ByteBuffer.allocate(8 << 20);
            MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
            long tope = Math.round(seg * 1000000) + 100000;
            boolean finV = false;
            boolean finA = ea == null;
            while (!finV || !finA) {
                if (can != null && can.si()) throw new Audio.Cancelacion();
                long sv = Long.MAX_VALUE;
                long sa = Long.MAX_VALUE;
                if (!finV) {
                    long t = ev.getSampleTime();
                    if (t < 0) finV = true;
                    else sv = t;
                }
                if (!finA) {
                    long t = ea.getSampleTime();
                    if (t < 0 || t - origen > tope) {
                        finA = true;
                    } else if (t < origen) {
                        ea.advance();
                        continue;
                    } else {
                        sa = t - origen;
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
                e.advance();
            }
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
    }
}
