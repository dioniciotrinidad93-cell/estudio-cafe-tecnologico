package com.cafetecnologico.estudio;

import android.graphics.Shader;
import android.graphics.LinearGradient;
import android.graphics.PorterDuffXfermode;
import android.graphics.PorterDuff;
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

import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.segmentation.Segmentation;
import com.google.mlkit.vision.segmentation.SegmentationMask;
import com.google.mlkit.vision.segmentation.Segmenter;
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions;

import java.io.File;
import java.util.ArrayList;
import java.io.RandomAccessFile;
import java.io.OutputStream;
import java.io.FileOutputStream;
import java.io.BufferedOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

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

    /** Los tamaños de la foto cuando va encima del video, como parte del ancho del cuadro. */
    static final String[] NOMBRES_TAMANO = {"Pequeña, una cuarta parte del ancho del video",
        "Mediana, un tercio del ancho", "Grande, la mitad del ancho",
        "Muy grande, tres cuartas partes del ancho"};
    static final int[] PORCIENTO_TAMANO = {25, 33, 50, 75};

    /** Dónde se pone la foto encima del video: una cuadrícula de tres por tres. */
    static final String[] NOMBRES_POSICION = {"Arriba a la izquierda", "Arriba en el centro",
        "Arriba a la derecha", "En el centro a la izquierda", "En el centro",
        "En el centro a la derecha", "Abajo a la izquierda", "Abajo en el centro",
        "Abajo a la derecha"};

    static final String[] NOMBRES_MODO = {
        "La foto tapa toda la imagen del video durante el tramo",
        "La foto va encima de la imagen del video, que se sigue viendo alrededor",
        "La foto va a un lado del video, que se reduce para dejarle sitio"};

    /** Versión 2.1 (sugerencia de Ralbert): de qué lado del cuadro va la foto. */
    static final String[] NOMBRES_LADO = {"A la izquierda del video", "A la derecha del video",
        "Arriba del video", "Abajo del video"};
    /** Cuánto del cuadro ocupa la foto cuando va a un lado. */
    static final String[] NOMBRES_TAMANO_LADO = {"Pequeña, una cuarta parte del cuadro",
        "Mediana, un tercio del cuadro", "Grande, la mitad del cuadro",
        "Muy grande, tres cuartas partes del cuadro"};

    /** Cómo se acomoda la foto en el cuadro. */
    static final class Ajuste {
        int encuadre = 1; // ver Video.NOMBRES_ENCUADRE
        int parte = 0; // al rellenar, qué parte de la foto se conserva
        int giro = 0; // cuartos de vuelta a la derecha
        boolean encima = false; // versión 1.8: la foto va encima del video, sin taparlo todo
        int tamano = 1; // con encima: ver PORCIENTO_TAMANO
        int posicion = 8; // con encima: ver NOMBRES_POSICION
        boolean aLado = false; // versión 2.1: la foto va a un lado y el video se reduce
        int lado = 1; // con aLado: ver NOMBRES_LADO (con tamano para cuánto ocupa)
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

    // ---------- La foto encima del video (versión 1.8) ----------

    /**
     * El lugar de la foto encima del video, en el cuadro tal como se ve (ancho vw, alto vh), para una
     * foto de proporción fw por fh. Devuelve {x, y, ancho, alto}, todo en números pares porque los
     * colores del video se guardan de dos en dos píxeles.
     */
    static int[] lugarEncima(Ajuste a, int vw, int vh, int fw, int fh) {
        int pct = PORCIENTO_TAMANO[Math.max(0, Math.min(PORCIENTO_TAMANO.length - 1, a.tamano))];
        int bw = Math.round(vw * pct / 100f);
        int bh = Math.round(bw * (float) fh / Math.max(1, fw));
        int tope = Math.round(vh * 0.9f);
        if (bh > tope) {
            bh = tope;
            bw = Math.round(bh * (float) fw / Math.max(1, fh));
        }
        bw = Math.max(16, Math.min(vw & ~1, bw & ~1));
        bh = Math.max(16, Math.min(vh & ~1, bh & ~1));
        int margen = Math.max(4, Math.round(Math.min(vw, vh) * 0.04f)) & ~1;
        int col = Math.max(0, Math.min(8, a.posicion)) % 3;
        int fila = Math.max(0, Math.min(8, a.posicion)) / 3;
        int x = col == 0 ? margen : col == 1 ? (vw - bw) / 2 : vw - bw - margen;
        int y = fila == 0 ? margen : fila == 1 ? (vh - bh) / 2 : vh - bh - margen;
        x = Math.max(0, Math.min(vw - bw, x)) & ~1;
        y = Math.max(0, Math.min(vh - bh, y)) & ~1;
        return new int[] {x, y, bw, bh};
    }

    private static int[] tamanoFoto(Context c, Uri foto, Ajuste a, int vw, int vh) throws Exception {
        Bitmap f = cargarFoto(c, foto, a, vw, vh);
        int[] t = {f.getWidth(), f.getHeight()};
        f.recycle();
        return t;
    }

    /** La foto ya reducida al tamaño exacto que ocupa encima del video. */
    private static Bitmap fotoEncima(Context c, Uri foto, Ajuste a, int vw, int vh, int[] r)
            throws Exception {
        Bitmap f = cargarFoto(c, foto, a, vw, vh);
        Bitmap b = Bitmap.createBitmap(r[2], r[3], Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        cv.drawColor(Color.WHITE);
        Paint pt = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        cv.drawBitmap(f, null, new RectF(0, 0, r[2], r[3]), pt);
        f.recycle();
        return b;
    }

    // ---------- La foto a un lado del video (versión 2.1) ----------

    /**
     * El reparto del cuadro tal como se ve (ancho vw, alto vh), todo en números pares. Devuelve
     * {x, y, ancho, alto} de la foto y {x, y, ancho, alto} del video ya reducido.
     */
    static int[] lugarLado(Ajuste a, int vw, int vh) {
        int pct = PORCIENTO_TAMANO[Math.max(0, Math.min(PORCIENTO_TAMANO.length - 1, a.tamano))];
        int lado = Math.max(0, Math.min(3, a.lado));
        boolean horizontal = lado < 2;
        int fx = 0;
        int fy = 0;
        int fw = vw;
        int fh = vh;
        int rx = 0;
        int ry = 0;
        int rw = vw;
        int rh = vh;
        if (horizontal) {
            fw = Math.max(16, Math.min(vw - 16, Math.round(vw * pct / 100f))) & ~1;
            rw = vw - fw;
            if (lado == 0) {
                rx = fw;
            } else {
                fx = rw;
            }
        } else {
            fh = Math.max(16, Math.min(vh - 16, Math.round(vh * pct / 100f))) & ~1;
            rh = vh - fh;
            if (lado == 2) {
                ry = fh;
            } else {
                fy = rh;
            }
        }
        float s = Math.min((float) rw / vw, (float) rh / vh);
        int tw = Math.max(16, Math.min(rw, Math.round(vw * s))) & ~1;
        int th = Math.max(16, Math.min(rh, Math.round(vh * s))) & ~1;
        int ox = (rx + ((rw - tw) / 2)) & ~1;
        int oy = (ry + ((rh - th) / 2)) & ~1;
        return new int[] {fx, fy, fw, fh, ox, oy, tw, th};
    }

    /** La foto ya puesta en su lado sobre un fondo negro; el video, si se da, va en el suyo. */
    private static Bitmap lienzoLado(Context c, Uri foto, Ajuste a, int vw, int vh,
            Bitmap cuadroVideo) throws Exception {
        int[] l = lugarLado(a, vw, vh);
        Bitmap dest = Bitmap.createBitmap(vw, vh, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(dest);
        cv.drawColor(Color.BLACK);
        Paint pt = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        Bitmap f = componer(c, foto, a, l[2], l[3]);
        cv.drawBitmap(f, l[0], l[1], null);
        f.recycle();
        if (cuadroVideo != null) {
            cv.drawBitmap(cuadroVideo, null, new RectF(l[4], l[5], l[4] + l[6], l[5] + l[7]), pt);
        }
        return dest;
    }

    /** Dice con palabras cómo queda la foto a un lado del video. */
    static String comoQuedaALado(Video.Info info, Ajuste a) throws Exception {
        int[] t = tamanoVisto(info);
        int[] l = lugarLado(a, t[0], t[1]);
        int areaFoto = Math.round(100f * l[2] * l[3] / ((float) t[0] * t[1]));
        int videoPct = Math.round(100f * l[6] / t[0]);
        return "La foto va " + NOMBRES_LADO[Math.max(0, Math.min(3, a.lado))].toLowerCase(
                java.util.Locale.ROOT) + " y ocupa cerca de " + areaFoto + " por ciento del cuadro. "
                + "El video se reduce a cerca del " + videoPct + " por ciento de su tamaño para "
                + "caber en el resto, y el sonido no cambia. Las franjas que sobran quedan en negro.";
    }

    private static int[] aOrigenDesdeVisto(int giro, int sx, int sy, int w, int h) {
        switch (giro) {
            case 90:
                return new int[] {sy, h - 1 - sx};
            case 180:
                return new int[] {w - 1 - sx, h - 1 - sy};
            case 270:
                return new int[] {w - 1 - sy, sx};
            default:
                return new int[] {sx, sy};
        }
    }

    private static int[] aVistoDesdeOrigen(int giro, int cx, int cy, int w, int h) {
        switch (giro) {
            case 90:
                return new int[] {h - 1 - cy, cx};
            case 180:
                return new int[] {w - 1 - cx, h - 1 - cy};
            case 270:
                return new int[] {cy, w - 1 - cx};
            default:
                return new int[] {cx, cy};
        }
    }

    /**
     * De dónde sale cada punto del video reducido: pares destino/origen en un plano de w por h
     * (orientación de guardado). vw y vh son el tamaño visto del cuadro; r, {x, y, ancho, alto} del
     * video reducido en ese tamaño visto, ya dividido entre el factor del plano.
     */
    private static int[][] mapaPlano(int giro, int w, int h, int vw, int vh, int ox, int oy,
            int tw, int th) {
        int[] dst = new int[w * h];
        int[] org = new int[w * h];
        int n = 0;
        for (int cy = 0; cy < h; cy++) {
            for (int cx = 0; cx < w; cx++) {
                int[] d = aVistoDesdeOrigen(giro, cx, cy, w, h);
                if (d[0] < ox || d[0] >= ox + tw || d[1] < oy || d[1] >= oy + th) continue;
                int sx = Math.min(vw - 1, (int) ((long) (d[0] - ox) * vw / tw));
                int sy = Math.min(vh - 1, (int) ((long) (d[1] - oy) * vh / th));
                int[] o = aOrigenDesdeVisto(giro, sx, sy, w, h);
                dst[n] = cy * w + cx;
                org[n] = o[1] * w + o[0];
                n++;
            }
        }
        return new int[][] {java.util.Arrays.copyOf(dst, n), java.util.Arrays.copyOf(org, n)};
    }

    /** Un cuadro del video, a los microsegundos pedidos, del tamaño pedido. Null si no se puede. */
    static Bitmap cuadroDelVideo(Context c, Uri video, long us, int w, int h) {
        MediaMetadataRetriever mr = new MediaMetadataRetriever();
        try {
            mr.setDataSource(c, video);
            Bitmap b = mr.getFrameAtTime(Math.max(0, us), MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
            if (b == null) return null;
            Bitmap e = Bitmap.createScaledBitmap(b, w, h, true);
            if (e != b) b.recycle();
            return e;
        } catch (Exception e) {
            return null;
        } finally {
            try {
                mr.release();
            } catch (Exception ignorada) {
                // nada
            }
        }
    }

    /**
     * La imagen para revisar y describir, de ancho w y alto h: o la foto acomodada ocupando todo el
     * cuadro, o un cuadro del video con la foto encima.
     */
    static Bitmap vista(Context c, Uri foto, Video.Info info, Uri video, long iniMs, Ajuste a,
            int w, int h) throws Exception {
        if (a.aLado) {
            int[] l = lugarLado(a, w, h);
            Bitmap cv = cuadroDelVideo(c, video, iniMs * 1000, l[6], l[7]);
            Bitmap r = lienzoLado(c, foto, a, w, h, cv);
            if (cv != null) cv.recycle();
            return r;
        }
        if (!a.encima) return componer(c, foto, a, w, h);
        Bitmap fondo = cuadroDelVideo(c, video, iniMs * 1000, w, h);
        Bitmap dest = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(dest);
        if (fondo != null) {
            cv.drawBitmap(fondo, 0, 0, null);
            fondo.recycle();
        } else {
            cv.drawColor(Color.DKGRAY);
        }
        int[] tf = tamanoFoto(c, foto, a, w, h);
        int[] r = lugarEncima(a, w, h, tf[0], tf[1]);
        Bitmap f = fotoEncima(c, foto, a, w, h, r);
        cv.drawBitmap(f, r[0], r[1], null);
        f.recycle();
        return dest;
    }

    /** Dice con palabras dónde y de qué tamaño queda la foto encima del video. */
    static String comoQuedaEncima(Context c, Uri foto, Video.Info info, Ajuste a) throws Exception {
        int[] t = tamanoVisto(info);
        int[] tf = tamanoFoto(c, foto, a, t[0], t[1]);
        int[] r = lugarEncima(a, t[0], t[1], tf[0], tf[1]);
        int ancho = Math.round(100f * r[2] / t[0]);
        int alto = Math.round(100f * r[3] / t[1]);
        int area = Math.round(100f * r[2] * r[3] / ((float) t[0] * t[1]));
        StringBuilder s = new StringBuilder("La foto va encima del video, ")
                .append(NOMBRES_POSICION[Math.max(0, Math.min(8, a.posicion))].toLowerCase(
                        java.util.Locale.ROOT))
                .append(". Ocupa cerca del ").append(ancho).append(" por ciento del ancho y del ")
                .append(alto).append(" por ciento del alto, en total cerca de ").append(area)
                .append(" por ciento del cuadro. La imagen del video se sigue viendo alrededor y "
                        + "detrás de la foto, y el sonido no cambia.");
        if (area >= 45) {
            s.append(" La foto tapa casi la mitad de la imagen del video; si quieres ver más del "
                    + "video, elige un tamaño menor.");
        }
        if (Math.max(tf[0], tf[1]) < Math.max(r[2], r[3]) * 2 / 3) {
            s.append(" La foto es pequeña para este tamaño y puede verse borrosa.");
        }
        return s.toString();
    }

    /** La foto ya lista, en los planos de color del video, y el lugar donde se pega. */
    private static final class Superpuesta {
        final int x;
        final int y;
        final int ancho;
        final int alto;
        final byte[] py;
        final byte[] pu;
        final byte[] pv;
        /** Opacidad de cada punto (0 a 255); null si la capa tapa por completo (versión 2.0). */
        final byte[] alfa;

        /** Una capa de texto: un cuadro transparente, tal como se ve el video. */
        Superpuesta(Bitmap capaVista, Video.Info info, int w, int h) throws Exception {
            Bitmap capa = girar(capaVista, (360 - info.giro) % 360);
            int[] px = new int[w * h];
            capa.getPixels(px, 0, w, 0, 0, w, h);
            capa.recycle();
            int x0 = w;
            int y0 = h;
            int x1 = -1;
            int y1 = -1;
            for (int j = 0; j < h; j++) {
                for (int i = 0; i < w; i++) {
                    if ((px[j * w + i] >>> 24) == 0) continue;
                    x0 = Math.min(x0, i);
                    x1 = Math.max(x1, i);
                    y0 = Math.min(y0, j);
                    y1 = Math.max(y1, j);
                }
            }
            if (x1 < 0) throw new Exception("El texto no dejó nada que mostrar. Escribe otro.");
            x = x0 & ~1;
            y = y0 & ~1;
            ancho = Math.min(w - x, ((x1 - x + 2) & ~1));
            alto = Math.min(h - y, ((y1 - y + 2) & ~1));
            py = new byte[ancho * alto];
            pu = new byte[ancho * alto / 4];
            pv = new byte[ancho * alto / 4];
            alfa = new byte[ancho * alto];
            for (int j = 0; j < alto; j++) {
                for (int i = 0; i < ancho; i++) {
                    int p = px[(y + j) * w + x + i];
                    alfa[j * ancho + i] = (byte) (p >>> 24);
                    py[j * ancho + i] = (byte) (((47 * ((p >> 16) & 255) + 157 * ((p >> 8) & 255)
                            + 16 * (p & 255) + 128) >> 8) + 16);
                }
            }
            for (int j = 0; j < alto / 2; j++) {
                for (int i = 0; i < ancho / 2; i++) {
                    // El color de cada grupo de cuatro puntos pesa según lo opaco que es cada uno.
                    int r = 0;
                    int g = 0;
                    int b = 0;
                    int peso = 0;
                    for (int k = 0; k < 4; k++) {
                        int p = px[(y + 2 * j + k / 2) * w + x + 2 * i + k % 2];
                        int a = p >>> 24;
                        r += a * ((p >> 16) & 255);
                        g += a * ((p >> 8) & 255);
                        b += a * (p & 255);
                        peso += a;
                    }
                    if (peso > 0) {
                        r /= peso;
                        g /= peso;
                        b /= peso;
                    }
                    pu[j * ancho / 2 + i] = (byte) Math.max(16, Math.min(240,
                            ((-26 * r - 87 * g + 112 * b + 128) >> 8) + 128));
                    pv[j * ancho / 2 + i] = (byte) Math.max(16, Math.min(240,
                            ((112 * r - 102 * g - 10 * b + 128) >> 8) + 128));
                }
            }
        }

        private static void mezclar(byte[] origen, int o, byte[] destino, int d, int a) {
            int v = destino[d] & 255;
            destino[d] = (byte) ((v * (255 - a) + (origen[o] & 255) * a + 127) / 255);
        }

        Superpuesta(Context c, Uri foto, Ajuste a, Video.Info info, int w, int h) throws Exception {
            // Se acomoda como se ve el video y después se gira como está grabado por dentro.
            final boolean echado = acostado(info.giro);
            final int vw = echado ? h : w;
            final int vh = echado ? w : h;
            int[] tf = tamanoFoto(c, foto, a, vw, vh);
            int[] r = lugarEncima(a, vw, vh, tf[0], tf[1]);
            Bitmap visto = fotoEncima(c, foto, a, vw, vh, r);
            int vuelta = ((360 - info.giro) % 360) / 90; // cuartos de vuelta a la derecha
            int rx = r[0];
            int ry = r[1];
            int rw = r[2];
            int rh = r[3];
            if (vuelta == 1) {
                int nx = vh - ry - rh;
                int ny = rx;
                rx = nx;
                ry = ny;
                rw = r[3];
                rh = r[2];
            } else if (vuelta == 2) {
                rx = vw - r[0] - rw;
                ry = vh - r[1] - rh;
            } else if (vuelta == 3) {
                int nx = ry;
                int ny = vw - rx - rw;
                rx = nx;
                ry = ny;
                rw = r[3];
                rh = r[2];
            }
            Bitmap dentro = girar(visto, vuelta * 90);
            alfa = null;
            x = rx;
            y = ry;
            ancho = rw;
            alto = rh;
            py = new byte[ancho * alto];
            pu = new byte[ancho * alto / 4];
            pv = new byte[ancho * alto / 4];
            Video.aYuv(dentro, ancho, alto, new int[ancho * alto], py, pu, pv);
            dentro.recycle();
        }

        /** Copia base en trabajo y le pega la foto encima. Devuelve trabajo. */
        Cuadro sobre(Cuadro base, Cuadro trabajo, int w, int h) {
            System.arraycopy(base.y, 0, trabajo.y, 0, w * h);
            System.arraycopy(base.u, 0, trabajo.u, 0, w * h / 4);
            System.arraycopy(base.v, 0, trabajo.v, 0, w * h / 4);
            if (alfa != null) {
                for (int j = 0; j < alto; j++) {
                    for (int i = 0; i < ancho; i++) {
                        int a = alfa[j * ancho + i] & 255;
                        if (a > 0) mezclar(py, j * ancho + i, trabajo.y, (y + j) * w + x + i, a);
                    }
                }
                for (int j = 0; j < alto / 2; j++) {
                    for (int i = 0; i < ancho / 2; i++) {
                        int k = 2 * j * ancho + 2 * i;
                        int a = ((alfa[k] & 255) + (alfa[k + 1] & 255) + (alfa[k + ancho] & 255)
                                + (alfa[k + ancho + 1] & 255) + 2) / 4;
                        if (a == 0) continue;
                        int d = (y / 2 + j) * (w / 2) + x / 2 + i;
                        mezclar(pu, j * ancho / 2 + i, trabajo.u, d, a);
                        mezclar(pv, j * ancho / 2 + i, trabajo.v, d, a);
                    }
                }
                return trabajo;
            }
            for (int j = 0; j < alto; j++) {
                System.arraycopy(py, j * ancho, trabajo.y, (y + j) * w + x, ancho);
            }
            int cw = w / 2;
            int bw = ancho / 2;
            for (int j = 0; j < alto / 2; j++) {
                int origen = j * bw;
                int destino = (y / 2 + j) * cw + x / 2;
                System.arraycopy(pu, origen, trabajo.u, destino, bw);
                System.arraycopy(pv, origen, trabajo.v, destino, bw);
            }
            return trabajo;
        }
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

    /** Qué se pinta en cada momento del video. */
    private interface Pintor {
        /** El tramo que corresponde a ese momento, o -1 si el cuadro va como está. */
        int tramo(long pts);

        /** El cuadro que se guarda en ese tramo. */
        Cuadro pintar(int tramo, Cuadro base);

        /**
         * Versión 2.12: en qué momento se guarda el cuadro que en el original está en pts, o -1 para
         * no guardarlo.
         */
        default long reloj(long pts) {
            return pts;
        }

        /** Versión 2.7: un cuadro fijo que se muestra después del último cuadro del video. */
        default Cuadro cuadroFinal() {
            return null;
        }

        /** Versión 2.7: cuánto dura ese cuadro final, en microsegundos. */
        default long extraFinalUs() {
            return 0;
        }

        /** Versión 2.14: el cuadro fijo del final, cuando sale del último cuadro del video. */
        default Cuadro cuadroFinal(Cuadro ultimo) {
            return cuadroFinal();
        }

        /** Versión 2.14: cuánto dura un cuadro fijo antes de que empiece el video. */
        default long extraInicialUs() {
            return 0;
        }

        /** Versión 2.14: el cuadro fijo que se muestra antes del video. */
        default Cuadro cuadroInicial(Cuadro primero) {
            return primero;
        }

        /** Versión 2.19: el cuadro del final en el momento t, para un final con movimiento. */
        default Cuadro cuadroFinalEn(Cuadro fijo, long t) {
            return fijo;
        }

        /** Versión 2.19: cada cuánto se escribe un cuadro del final. */
        default long pasoFinalUs() {
            return 100000;
        }
    }

    /** Prepara el pintor cuando ya se sabe el tamaño en que se guardará el video. */
    private interface Preparar {
        Pintor para(int w, int h) throws Exception;
    }

    /**
     * Escribe en temporal la imagen del video con la foto puesta entre iniUs y finUs (microsegundos
     * desde el principio; Long.MAX_VALUE para llegar hasta el final). No escribe el sonido.
     */
    static void cambiarImagen(Context c, Uri video, Video.Info info, Uri foto, Ajuste ajuste,
            long iniUs, long finUs, File temporal, Audio.Progreso prog, Audio.Cancelado can)
            throws Exception {
        recodificar(c, video, info, new long[] {iniUs, finUs}, (w, h) -> {
            if (ajuste.aLado) return pintorALado(c, video, info, foto, ajuste, iniUs, finUs, w, h);
            // La foto se acomoda como se ve el video y después se gira como está grabado por dentro.
            final boolean encima = ajuste.encima;
            final Cuadro cuadroFoto;
            final Superpuesta superpuesta;
            final Cuadro trabajo = encima ? new Cuadro(w, h) : null;
            if (encima) {
                superpuesta = new Superpuesta(c, foto, ajuste, info, w, h);
                cuadroFoto = null;
            } else {
                superpuesta = null;
                boolean acostado = acostado(info.giro);
                Bitmap visto = componer(c, foto, ajuste, acostado ? h : w, acostado ? w : h);
                Bitmap dentro = girar(visto, (360 - info.giro) % 360);
                cuadroFoto = new Cuadro(w, h);
                Video.aYuv(dentro, w, h, new int[w * h], cuadroFoto.y, cuadroFoto.u, cuadroFoto.v);
                dentro.recycle();
            }
            return new Pintor() {
                @Override
                public int tramo(long pts) {
                    return pts >= iniUs && pts < finUs ? 0 : -1;
                }

                @Override
                public Cuadro pintar(int tramo, Cuadro base) {
                    return encima ? superpuesta.sobre(base, trabajo, w, h) : cuadroFoto;
                }
            };
        }, temporal, prog, can);
    }

    /**
     * Versión 2.7 (sugerencia de Ralbert, de Colombia): escribe en temporal el video completo y,
     * después de su último cuadro, la foto fija durante segFinal segundos. No escribe el sonido.
     */
    static void imagenAlFinal(Context c, Uri video, Video.Info info, Uri foto, Ajuste ajuste,
            double segFinal, File temporal, Audio.Progreso prog, Audio.Cancelado can)
            throws Exception {
        final long extraUs = Math.round(segFinal * 1000000);
        recodificar(c, video, info, new long[0], (w, h) -> {
            boolean acostado = acostado(info.giro);
            Bitmap visto = componer(c, foto, ajuste, acostado ? h : w, acostado ? w : h);
            Bitmap dentro = girar(visto, (360 - info.giro) % 360);
            final Cuadro cuadroFoto = new Cuadro(w, h);
            Video.aYuv(dentro, w, h, new int[w * h], cuadroFoto.y, cuadroFoto.u, cuadroFoto.v);
            dentro.recycle();
            return new Pintor() {
                @Override
                public int tramo(long pts) {
                    return -1;
                }

                @Override
                public Cuadro pintar(int tramo, Cuadro base) {
                    return base;
                }

                @Override
                public Cuadro cuadroFinal() {
                    return cuadroFoto;
                }

                @Override
                public long extraFinalUs() {
                    return extraUs;
                }
            };
        }, temporal, prog, can);
    }

    /**
     * Versión 2.19 (sugerencia de Arcángel Fredes, de Argentina): el video completo y, al final, el
     * logo sobre un lienzo de color. El logo aparece, crece un poco y un brillo lo cruza. No
     * escribe el sonido.
     */
    static void logoAlFinal(Context c, Uri video, Video.Info info, Bitmap logo, int color,
            double segFinal, File temporal, Audio.Progreso prog, Audio.Cancelado can)
            throws Exception {
        final long extraUs = Math.round(segFinal * 1000000);
        recodificar(c, video, info, new long[0], (w, h) -> {
            boolean acostado = acostado(info.giro);
            final int an = acostado ? h : w;
            final int al = acostado ? w : h;
            final Bitmap visto = Bitmap.createBitmap(an, al, Bitmap.Config.ARGB_8888);
            final Bitmap capa = Bitmap.createBitmap(an, al, Bitmap.Config.ARGB_8888);
            final int[] px = new int[w * h];
            final Cuadro cuadro = new Cuadro(w, h);
            return new Pintor() {
                @Override
                public int tramo(long pts) {
                    return -1;
                }

                @Override
                public Cuadro pintar(int tramo, Cuadro base) {
                    return base;
                }

                @Override
                public Cuadro cuadroFinal() {
                    return cuadro;
                }

                @Override
                public long extraFinalUs() {
                    return extraUs;
                }

                @Override
                public long pasoFinalUs() {
                    return 40000;
                }

                private boolean quieto = false;

                @Override
                public Cuadro cuadroFinalEn(Cuadro fijo, long t) {
                    double seg = t / 1000000.0;
                    // Después del brillo el cuadro ya no cambia: se reutiliza.
                    if (quieto) return fijo;
                    if (seg > 2.3) quieto = true;
                    float escala = (float) (Math.min(an * 0.75 / logo.getWidth(),
                            al * 0.55 / logo.getHeight())
                            * (0.9 + 0.1 * Math.min(1.0, seg)));
                    float ancho = logo.getWidth() * escala;
                    float alto = logo.getHeight() * escala;
                    RectF donde = new RectF((an - ancho) / 2, (al - alto) / 2,
                            (an + ancho) / 2, (al + alto) / 2);
                    capa.eraseColor(Color.TRANSPARENT);
                    Canvas sobre = new Canvas(capa);
                    sobre.drawBitmap(logo, null, donde, new Paint(Paint.FILTER_BITMAP_FLAG));
                    if (seg > 1.0 && seg < 2.2) {
                        float x = donde.left + (float) ((seg - 1.0) / 1.2) * (ancho * 1.8f)
                                - ancho * 0.4f;
                        float medio = ancho * 0.18f;
                        Paint brillo = new Paint();
                        brillo.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
                        brillo.setShader(new LinearGradient(x - medio, donde.top, x + medio,
                                donde.top + medio,
                                new int[] {0x00FFFFFF, 0xE6FFFFFF, 0x00FFFFFF}, null,
                                Shader.TileMode.CLAMP));
                        sobre.drawRect(donde, brillo);
                    }
                    Canvas lienzo = new Canvas(visto);
                    lienzo.drawColor(color);
                    Paint aparece = new Paint();
                    aparece.setAlpha((int) (255 * Math.min(1.0, seg / 0.6)));
                    lienzo.drawBitmap(capa, 0, 0, aparece);
                    // Sin usar girar(): ese libera la imagen original y aquí se reutiliza.
                    Bitmap dentro = visto;
                    if (info.giro % 360 != 0) {
                        Matrix vuelta = new Matrix();
                        vuelta.postRotate((360 - info.giro) % 360);
                        dentro = Bitmap.createBitmap(visto, 0, 0, an, al, vuelta, true);
                    }
                    Video.aYuv(dentro, w, h, px, fijo.y, fijo.u, fijo.v);
                    if (dentro != visto) dentro.recycle();
                    return fijo;
                }
            };
        }, temporal, prog, can);
    }

    /**
     * Versión 2.14 (sugerencia de Ángel Castillo): escribe en temporal el video alargado con extraUs
     * microsegundos de imagen quieta, antes de que empiece o después de que termine. La imagen quieta
     * es el primer o el último cuadro, o una pantalla negra. No escribe el sonido.
     */
    static void alargar(Context c, Uri video, Video.Info info, boolean antes, boolean negro,
            long extraUs, File temporal, Audio.Progreso prog, Audio.Cancelado can) throws Exception {
        recodificar(c, video, info, new long[0], (w, h) -> {
            final Cuadro oscuro = new Cuadro(w, h);
            Arrays.fill(oscuro.y, (byte) 16);
            Arrays.fill(oscuro.u, (byte) 128);
            Arrays.fill(oscuro.v, (byte) 128);
            return new Pintor() {
                @Override
                public int tramo(long pts) {
                    return -1;
                }

                @Override
                public Cuadro pintar(int tramo, Cuadro base) {
                    return base;
                }

                @Override
                public long reloj(long pts) {
                    return antes ? pts + extraUs : pts;
                }

                @Override
                public long extraInicialUs() {
                    return antes ? extraUs : 0;
                }

                @Override
                public Cuadro cuadroInicial(Cuadro primero) {
                    return negro ? oscuro : primero;
                }

                @Override
                public Cuadro cuadroFinal(Cuadro ultimo) {
                    if (antes) return null;
                    return negro ? oscuro : ultimo;
                }

                @Override
                public long extraFinalUs() {
                    return antes ? 0 : extraUs;
                }
            };
        }, temporal, prog, can);
    }

    /**
     * Versión 2.14: escribe en salida el sonido del video y el audio nuevo uno detrás de otro, sin
     * mezclarlos. El sonido del video se ajusta a marcosVideo; si el video no tiene sonido
     * (delVideo es null) queda en silencio.
     */
    static void juntarEnExtremo(File delVideo, long marcosVideo, File nuevo, boolean antes,
            File salida, Audio.Cancelado can) throws Exception {
        try (OutputStream os = new BufferedOutputStream(new FileOutputStream(salida), 1 << 16)) {
            long marcosNuevo = nuevo.length() / Audio.BYTES_MARCO;
            if (antes) copiarMarcos(os, nuevo, marcosNuevo, can);
            copiarMarcos(os, delVideo, marcosVideo, can);
            if (!antes) copiarMarcos(os, nuevo, marcosNuevo, can);
        }
    }

    /** Copia exactamente los marcos pedidos, con silencio si faltan y bordes sin chasquido. */
    private static void copiarMarcos(OutputStream os, File pcm, long marcos, Audio.Cancelado can)
            throws Exception {
        final int bm = Audio.BYTES_MARCO;
        final long borde = Audio.HZ / 200;
        long hay = pcm == null ? 0 : Math.min(marcos, pcm.length() / bm);
        byte[] buf = new byte[4096 * bm];
        RandomAccessFile in = hay > 0 ? new RandomAccessFile(pcm, "r") : null;
        try {
            long hecho = 0;
            while (hecho < marcos) {
                if (can != null && can.si()) throw new Audio.Cancelacion();
                int n = (int) Math.min(4096, marcos - hecho);
                Arrays.fill(buf, (byte) 0);
                if (hecho < hay) in.readFully(buf, 0, (int) Math.min(n, hay - hecho) * bm);
                for (int j = 0; j < n; j++) {
                    long pos = hecho + j;
                    long cerca = Math.min(pos, marcos - 1 - pos);
                    if (cerca >= borde) continue;
                    for (int b = j * bm; b < (j + 1) * bm; b += 2) {
                        short v = (short) ((buf[b] & 255) | (buf[b + 1] << 8));
                        v = (short) (v * cerca / borde);
                        buf[b] = (byte) v;
                        buf[b + 1] = (byte) (v >> 8);
                    }
                }
                os.write(buf, 0, n * bm);
                hecho += n;
            }
        } finally {
            if (in != null) in.close();
        }
    }

    /** El pintor de la foto a un lado: el video se reduce y la foto ocupa el resto del cuadro. */
    private static Pintor pintorALado(Context c, Uri video, Video.Info info, Uri foto, Ajuste a,
            final long iniUs, final long finUs, int w, int h) throws Exception {
        final boolean acostado = acostado(info.giro);
        final int vw = acostado ? h : w;
        final int vh = acostado ? w : h;
        int[] l = lugarLado(a, vw, vh);
        Bitmap visto = lienzoLado(c, foto, a, vw, vh, null);
        Bitmap dentro = girar(visto, (360 - info.giro) % 360);
        final Cuadro trabajo = new Cuadro(w, h);
        Video.aYuv(dentro, w, h, new int[w * h], trabajo.y, trabajo.u, trabajo.v);
        dentro.recycle();
        final int[][] my = mapaPlano(info.giro, w, h, vw, vh, l[4], l[5], l[6], l[7]);
        final int[][] mc = mapaPlano(info.giro, w / 2, h / 2, vw / 2, vh / 2, l[4] / 2, l[5] / 2,
                l[6] / 2, l[7] / 2);
        return new Pintor() {
            @Override
            public int tramo(long pts) {
                return pts >= iniUs && pts < finUs ? 0 : -1;
            }

            @Override
            public Cuadro pintar(int tramo, Cuadro base) {
                for (int i = 0; i < my[0].length; i++) trabajo.y[my[0][i]] = base.y[my[1][i]];
                for (int i = 0; i < mc[0].length; i++) {
                    trabajo.u[mc[0][i]] = base.u[mc[1][i]];
                    trabajo.v[mc[0][i]] = base.v[mc[1][i]];
                }
                return trabajo;
            }
        };
    }

    // ---------- Texto sobre un video ya terminado (versión 2.0, sugerencia de Alexander) ----------

    /** Un texto con su estilo y el tramo del video en que se ve. */
    static final class Letrero {
        long iniMs;
        long finMs;
        Video.Imagen estilo = new Video.Imagen();

        Letrero copia() {
            Letrero l = new Letrero();
            l.iniMs = iniMs;
            l.finMs = finMs;
            l.estilo.rotulo = estilo.rotulo;
            l.estilo.rotuloPos = estilo.rotuloPos;
            l.estilo.rotuloTam = estilo.rotuloTam;
            l.estilo.rotuloFondo = estilo.rotuloFondo;
            l.estilo.rotuloFuente = estilo.rotuloFuente;
            l.estilo.rotuloColor = estilo.rotuloColor;
            l.estilo.rotuloFondoColor = estilo.rotuloFondoColor;
            return l;
        }
    }

    /** La capa transparente con el texto ya completo, o null si no hay texto. */
    private static Bitmap capaTexto(Video.Imagen estilo, int w, int h) {
        Video.Rotulo r = Video.rotulo(estilo, w, h);
        if (r == null) return null;
        r.dibujar(-1);
        return r.bmp;
    }

    /** Un cuadro del video con el texto puesto, para revisarlo y describirlo. */
    static Bitmap vistaTexto(Context c, Uri video, long iniMs, Video.Imagen estilo, int w, int h) {
        Bitmap fondo = cuadroDelVideo(c, video, iniMs * 1000, w, h);
        Bitmap dest = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(dest);
        if (fondo != null) {
            cv.drawBitmap(fondo, 0, 0, null);
            fondo.recycle();
        } else {
            cv.drawColor(Color.DKGRAY);
        }
        Bitmap capa = capaTexto(estilo, w, h);
        if (capa != null) {
            cv.drawBitmap(capa, 0, 0, null);
            capa.recycle();
        }
        return dest;
    }

    /** Escribe en temporal la imagen del video con cada texto en su tramo. No escribe el sonido. */
    static void ponerTextos(Context c, Uri video, Video.Info info, List<Letrero> letreros,
            File temporal, Audio.Progreso prog, Audio.Cancelado can) throws Exception {
        final int n = letreros.size();
        final long[] ini = new long[n];
        final long[] fin = new long[n];
        final long total = (long) (info.seg * 1000);
        long[] bordes = new long[2 * n];
        for (int i = 0; i < n; i++) {
            Letrero l = letreros.get(i);
            ini[i] = l.iniMs < 100 ? 0 : l.iniMs * 1000;
            fin[i] = l.finMs >= total - 100 ? Long.MAX_VALUE : l.finMs * 1000;
            bordes[2 * i] = ini[i];
            bordes[2 * i + 1] = fin[i];
        }
        Arrays.sort(bordes);
        recodificar(c, video, info, bordes, (w, h) -> {
            final boolean acostado = acostado(info.giro);
            for (int i = 0; i < n; i++) {
                if (letreros.get(i).estilo.rotulo.trim().isEmpty()) {
                    throw new Exception("Hay un texto vacío.");
                }
            }
            // Cada capa se prepara cuando le toca y solo se guarda la última: con cientos de
            // subtítulos no cabrían todas en la memoria.
            final Superpuesta[] capa = new Superpuesta[1];
            final int[] cual = {-1};
            final Cuadro trabajo = new Cuadro(w, h);
            return new Pintor() {
                @Override
                public int tramo(long pts) {
                    for (int i = 0; i < n; i++) {
                        if (pts >= ini[i] && pts < fin[i]) return i;
                    }
                    return -1;
                }

                @Override
                public Cuadro pintar(int tramo, Cuadro base) {
                    if (cual[0] != tramo) {
                        Bitmap b = capaTexto(letreros.get(tramo).estilo, acostado ? h : w,
                                acostado ? w : h);
                        try {
                            capa[0] = b == null ? null : new Superpuesta(b, info, w, h);
                        } catch (Exception e) {
                            capa[0] = null; // un texto sin nada visible se deja pasar
                        }
                        cual[0] = tramo;
                    }
                    return capa[0] == null ? base : capa[0].sobre(base, trabajo, w, h);
                }
            };
        }, temporal, prog, can);
    }

    // ---------- Stickers y marca de agua (versión 2.15, sugerencia de Ralbert) ----------

    /** Un cuadro del video con la capa encima; la capa se libera. */
    static Bitmap vistaCapa(Context c, Uri video, long iniMs, Bitmap capa, int w, int h) {
        Bitmap fondo = cuadroDelVideo(c, video, iniMs * 1000, w, h);
        Bitmap dest = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(dest);
        if (fondo != null) {
            cv.drawBitmap(fondo, 0, 0, null);
            fondo.recycle();
        } else {
            cv.drawColor(Color.DKGRAY);
        }
        cv.drawBitmap(capa, 0, 0, null);
        capa.recycle();
        return dest;
    }

    /**
     * Escribe en temporal la imagen del video con la marca en sus tramos, cada uno en su lugar
     * (versión 2.18). Los tramos van en orden y no se enciman. No escribe el sonido.
     */
    static void ponerMarca(Context c, Uri video, Video.Info info, Marca marca, long[] inis,
            long[] fins, int[] lugares, File temporal, Audio.Progreso prog, Audio.Cancelado can)
            throws Exception {
        long[] bordes = new long[inis.length * 2];
        for (int i = 0; i < inis.length; i++) {
            bordes[2 * i] = inis[i];
            bordes[2 * i + 1] = fins[i];
        }
        recodificar(c, video, info, bordes, (w, h) -> {
            final boolean acostado = acostado(info.giro);
            // Una capa por cada lugar distinto: la marca se dibuja una sola vez en cada uno.
            final Superpuesta[] capas = new Superpuesta[Marca.POSICIONES.length];
            for (int lugar : lugares) {
                if (capas[lugar] != null) continue;
                Marca m = marca.copia();
                m.posicion = lugar;
                capas[lugar] = new Superpuesta(
                        m.capa(c, acostado ? h : w, acostado ? w : h), info, w, h);
            }
            final Cuadro trabajo = new Cuadro(w, h);
            return new Pintor() {
                @Override
                public int tramo(long pts) {
                    for (int i = 0; i < inis.length; i++) {
                        if (pts >= inis[i] && pts < fins[i]) return i;
                    }
                    return -1;
                }

                @Override
                public Cuadro pintar(int tramo, Cuadro base) {
                    return capas[lugares[tramo]].sobre(base, trabajo, w, h);
                }
            };
        }, temporal, prog, can);
    }

    // ---------- Transiciones al unir videos (versión 2.2) ----------

    /**
     * Cuánto se tapa la imagen en un momento, de 0 (nada) a 255 (todo): sube al acercarse a la unión
     * de dos videos y baja al alejarse. medioUs es la mitad de lo que dura la transición.
     */
    static int nivelFundido(long pts, long[] uniones, long medioUs) {
        long d = Long.MAX_VALUE;
        for (long u : uniones) d = Math.min(d, Math.abs(pts - u));
        if (d >= medioUs) return 0;
        return (int) Math.round(255.0 * (medioUs - d) / medioUs);
    }

    /** Escribe en temporal la imagen con un fundido en cada unión. No escribe el sonido. */
    static void fundir(Context c, Uri video, Video.Info info, long[] uniones, long medioUs,
            boolean blanco, File temporal, Audio.Progreso prog, Audio.Cancelado can)
            throws Exception {
        recodificar(c, video, info, new long[0], (w, h) -> {
            final Cuadro trabajo = new Cuadro(w, h);
            final int claro = blanco ? 235 : 16;
            return new Pintor() {
                @Override
                public int tramo(long pts) {
                    return nivelFundido(pts, uniones, medioUs) - 1;
                }

                @Override
                public Cuadro pintar(int tramo, Cuadro base) {
                    int a = tramo + 1;
                    int q = 255 - a;
                    for (int i = 0; i < trabajo.y.length; i++) {
                        trabajo.y[i] = (byte) (((base.y[i] & 255) * q + claro * a) / 255);
                    }
                    for (int i = 0; i < trabajo.u.length; i++) {
                        trabajo.u[i] = (byte) (((base.u[i] & 255) * q + 128 * a) / 255);
                        trabajo.v[i] = (byte) (((base.v[i] & 255) * q + 128 * a) / 255);
                    }
                    return trabajo;
                }
            };
        }, temporal, prog, can);
    }

    /**
     * Versión 2.12 (taller de video): escribe en temporal solo los cuadros de los tramos pedidos,
     * cada uno {desde, hasta} en microsegundos y en orden, seguidos y a la velocidad pedida. No
     * escribe el sonido.
     */
    static void conservarTramos(Context c, Uri video, Video.Info info, List<long[]> tramos,
            double velocidad, File temporal, Audio.Progreso prog, Audio.Cancelado can)
            throws Exception {
        recodificar(c, video, info, new long[0], (w, h) -> new Pintor() {
            private boolean primero = true;

            @Override
            public int tramo(long pts) {
                return 0;
            }

            @Override
            public Cuadro pintar(int tramo, Cuadro base) {
                return base;
            }

            @Override
            public long reloj(long pts) {
                long antes = 0;
                for (long[] t : tramos) {
                    if (pts < t[0]) return -1;
                    if (pts < t[1]) {
                        if (primero) {
                            primero = false;
                            return 0;
                        }
                        return Math.round((antes + pts - t[0]) / velocidad);
                    }
                    antes += t[1] - t[0];
                }
                return -1;
            }
        }, temporal, prog, can);
    }

    /** Lee cada cuadro del video, deja que el pintor lo cambie y lo vuelve a codificar. */
    private static void recodificar(Context c, Uri video, Video.Info info, long[] bordes,
            Preparar preparar, File temporal, Audio.Progreso prog, Audio.Cancelado can)
            throws Exception {
        recodificar(c, video, info, bordes, preparar, null, temporal, prog, can);
    }

    /**
     * Igual, pero si salida no es null el video se guarda con ese tamaño {ancho, alto}; el pintor
     * recibe los cuadros del tamaño original y devuelve los del tamaño de salida.
     */
    private static void recodificar(Context c, Uri video, Video.Info info, long[] bordes,
            Preparar preparar, int[] salida, File temporal, Audio.Progreso prog,
            Audio.Cancelado can) throws Exception {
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
            int[] ts = null; // el tamaño con el que se guarda
            for (int lado : new int[] {LADO_MAX, 1280, 854}) {
                t = tamanoBase(info, lado);
                if (salida != null) {
                    double f = Math.min(1.0, (double) lado / Math.max(salida[0], salida[1]));
                    ts = new int[] {((int) Math.round(salida[0] * f)) & ~1,
                        ((int) Math.round(salida[1] * f)) & ~1};
                } else {
                    ts = t;
                }
                s.enc = crearCodificador(c, video, fv, ts[0], ts[1]);
                if (s.enc == null) {
                    // Muchos codificadores piden medidas múltiplos de 16.
                    ts = new int[] {Math.max(16, ts[0] & ~15), Math.max(16, ts[1] & ~15)};
                    s.enc = crearCodificador(c, video, fv, ts[0], ts[1]);
                    if (salida == null) t = ts;
                }
                if (s.enc != null) break;
            }
            if (s.enc == null) {
                throw new Exception("El codificador de video del teléfono no aceptó el tamaño de "
                        + "este video.");
            }
            final int w = t[0];
            final int h = t[1];
            s.w = ts[0];
            s.h = ts[1];

            final Pintor pintor = salida == null ? preparar.para(w, h) : preparar.para(s.w, s.h);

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
                        // Versión 2.14: un cuadro quieto antes de que empiece el video.
                        if (antes < 0 && pintor.extraInicialUs() > 0) {
                            Cuadro quieto = pintor.cuadroInicial(actual);
                            for (long t1 = 0; t1 < pintor.extraInicialUs(); t1 += 100000) {
                                if (can != null && can.si()) throw new Audio.Cancelacion();
                                s.poner(quieto, t1, can);
                                conFoto++;
                            }
                        }
                        // En videos con pocos cuadros, cada cambio se pone justo en su momento.
                        for (long borde : bordes) {
                            if (antes >= 0 && antes < borde && borde < pts) {
                                int t0 = pintor.tramo(borde);
                                s.poner(t0 < 0 ? anterior : pintor.pintar(t0, anterior), borde, can);
                                if (t0 >= 0) conFoto++;
                            }
                        }
                        int ahora = pintor.tramo(pts);
                        long momento = pintor.reloj(pts);
                        if (momento >= 0) {
                            s.poner(ahora < 0 ? actual : pintor.pintar(ahora, actual), momento, can);
                            if (ahora >= 0) conFoto++;
                        }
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
            // Un tramo que empieza después del último cuadro: se pone en ese momento.
            for (long borde : bordes) {
                if (antes < borde && borde < durUs && pintor.tramo(borde) >= 0) {
                    s.poner(pintor.pintar(pintor.tramo(borde), anterior), borde, can);
                    conFoto++;
                }
            }
            // Versión 2.7: una imagen fija al final del video, a diez cuadros por segundo.
            final Cuadro cuadroFinal = pintor.cuadroFinal(anterior);
            final long extraFinal = pintor.extraFinalUs();
            if (cuadroFinal != null && extraFinal > 0) {
                final long inicioFinal = Math.max(durUs, antes + 1000);
                final long paso = pintor.pasoFinalUs();
                for (long t1 = inicioFinal; t1 < inicioFinal + extraFinal; t1 += paso) {
                    if (can != null && can.si()) throw new Audio.Cancelacion();
                    s.poner(pintor.cuadroFinalEn(cuadroFinal, t1 - inicioFinal), t1, can);
                    conFoto++;
                }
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

    // ---------- Fondo nuevo detrás de la persona (versión 2.8) ----------

    /**
     * Separa a la persona del fondo en cada cuadro, dentro del teléfono (ML Kit), y la pone encima
     * del fondo elegido. Trabaja en los planos de color del video: la máscara se calcula con una
     * versión pequeña del cuadro, ya derecha, y después se aplica al cuadro completo.
     */
    private static final class SeparadorFondo {
        private static final int LADO_MASCARA = 320;
        final int giro;
        final int w;
        final int h;
        final int vw;
        final int vh;
        final int sw;
        final int sh;
        final Segmenter segmentador;
        final Bitmap pequeno;
        final int[] px;
        final byte[] alfa;
        float[] mascara;
        int mw;
        int mh;
        boolean hayMascara;
        int cuadros;
        int conPersona;

        SeparadorFondo(int giro, int w, int h) {
            this.giro = giro;
            this.w = w;
            this.h = h;
            boolean echado = acostado(giro);
            vw = echado ? h : w;
            vh = echado ? w : h;
            double f = Math.min(1.0, (double) LADO_MASCARA / Math.max(vw, vh));
            sw = Math.max(16, (int) Math.round(vw * f));
            sh = Math.max(16, (int) Math.round(vh * f));
            segmentador = Segmentation.getClient(new SelfieSegmenterOptions.Builder()
                    .setDetectorMode(SelfieSegmenterOptions.STREAM_MODE)
                    .build());
            pequeno = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888);
            px = new int[sw * sh];
            alfa = new byte[w * h];
        }

        void cerrar() {
            try {
                segmentador.close();
            } catch (Exception ignorada) {
                // nada
            }
            pequeno.recycle();
        }

        /** Pasa el cuadro a una imagen pequeña y derecha, y le pide la máscara al separador. */
        private void calcularMascara(Cuadro base) throws Exception {
            for (int j = 0; j < sh; j++) {
                int uy = Math.min(vh - 1, (int) ((j + 0.5f) * vh / sh));
                for (int i = 0; i < sw; i++) {
                    int ux = Math.min(vw - 1, (int) ((i + 0.5f) * vw / sw));
                    int cx;
                    int cy;
                    switch (giro) {
                        case 90:
                            cx = uy;
                            cy = h - 1 - ux;
                            break;
                        case 180:
                            cx = w - 1 - ux;
                            cy = h - 1 - uy;
                            break;
                        case 270:
                            cx = w - 1 - uy;
                            cy = ux;
                            break;
                        default:
                            cx = ux;
                            cy = uy;
                            break;
                    }
                    int yy = (base.y[cy * w + cx] & 255) - 16;
                    int ci = (cy >> 1) * (w >> 1) + (cx >> 1);
                    int uu = (base.u[ci] & 255) - 128;
                    int vv = (base.v[ci] & 255) - 128;
                    int r = (298 * yy + 409 * vv + 128) >> 8;
                    int g = (298 * yy - 100 * uu - 208 * vv + 128) >> 8;
                    int b = (298 * yy + 516 * uu + 128) >> 8;
                    r = r < 0 ? 0 : Math.min(r, 255);
                    g = g < 0 ? 0 : Math.min(g, 255);
                    b = b < 0 ? 0 : Math.min(b, 255);
                    px[j * sw + i] = 0xFF000000 | (r << 16) | (g << 8) | b;
                }
            }
            pequeno.setPixels(px, 0, sw, 0, 0, sw, sh);
            try {
                SegmentationMask m = Tasks.await(
                        segmentador.process(InputImage.fromBitmap(pequeno, 0)), 20,
                        TimeUnit.SECONDS);
                mw = m.getWidth();
                mh = m.getHeight();
                ByteBuffer b = m.getBuffer().duplicate().order(ByteOrder.nativeOrder());
                b.rewind();
                if (mascara == null || mascara.length != mw * mh) mascara = new float[mw * mh];
                for (int i = 0; i < mascara.length; i++) mascara[i] = b.getFloat();
                hayMascara = true;
            } catch (Exception e) {
                // Si falla un cuadro se usa la máscara del anterior; si falla el primero, no hay.
                if (!hayMascara) {
                    throw new Exception("El teléfono no pudo separar a la persona del fondo en "
                            + "este video.");
                }
            }
        }

        /** Copia en trabajo la persona del cuadro base sobre el fondo ya preparado. */
        Cuadro componer(Cuadro base, Cuadro fondo, Cuadro trabajo) throws Exception {
            calcularMascara(base);
            final float fx = vw <= 1 ? 0 : (float) (mw - 1) / (vw - 1);
            final float fy = vh <= 1 ? 0 : (float) (mh - 1) / (vh - 1);
            long dentro = 0;
            long muestras = 0;
            for (int cy = 0; cy < h; cy++) {
                for (int cx = 0; cx < w; cx++) {
                    int ux;
                    int uy;
                    switch (giro) {
                        case 90:
                            ux = h - 1 - cy;
                            uy = cx;
                            break;
                        case 180:
                            ux = w - 1 - cx;
                            uy = h - 1 - cy;
                            break;
                        case 270:
                            ux = cy;
                            uy = w - 1 - cx;
                            break;
                        default:
                            ux = cx;
                            uy = cy;
                            break;
                    }
                    float a = FondoPerfil.opacidad(FondoPerfil.valor(mascara, mw, mh, ux * fx,
                            uy * fy));
                    int a8 = Math.round(a * 255);
                    alfa[cy * w + cx] = (byte) a8;
                    if (((cx | cy) & 7) == 0) {
                        muestras++;
                        if (a8 >= 128) dentro++;
                    }
                }
            }
            for (int i = 0; i < w * h; i++) {
                int a = alfa[i] & 255;
                trabajo.y[i] = a == 255 ? base.y[i] : a == 0 ? fondo.y[i]
                        : (byte) (((base.y[i] & 255) * a + (fondo.y[i] & 255) * (255 - a) + 127)
                        / 255);
            }
            int cw = w / 2;
            for (int j = 0; j < h / 2; j++) {
                for (int i = 0; i < cw; i++) {
                    int k = 2 * j * w + 2 * i;
                    int a = ((alfa[k] & 255) + (alfa[k + 1] & 255) + (alfa[k + w] & 255)
                            + (alfa[k + w + 1] & 255) + 2) / 4;
                    int d = j * cw + i;
                    if (a == 255) {
                        trabajo.u[d] = base.u[d];
                        trabajo.v[d] = base.v[d];
                    } else if (a == 0) {
                        trabajo.u[d] = fondo.u[d];
                        trabajo.v[d] = fondo.v[d];
                    } else {
                        trabajo.u[d] = (byte) (((base.u[d] & 255) * a + (fondo.u[d] & 255)
                                * (255 - a) + 127) / 255);
                        trabajo.v[d] = (byte) (((base.v[d] & 255) * a + (fondo.v[d] & 255)
                                * (255 - a) + 127) / 255);
                    }
                }
            }
            cuadros++;
            if (muestras > 0 && dentro * 100 >= muestras * 3) conPersona++;
            return trabajo;
        }
    }

    /**
     * Escribe en temporal la imagen del video con el fondo nuevo detrás de la persona. No escribe el
     * sonido. Devuelve en cuántos de cada cien cuadros encontró a una persona.
     */
    static int cambiarFondo(Context c, Uri video, Video.Info info, Uri fondo, File temporal,
            Audio.Progreso prog, Audio.Cancelado can) throws Exception {
        final SeparadorFondo[] sep = new SeparadorFondo[1];
        try {
            recodificar(c, video, info, new long[0], (w, h) -> {
                final boolean echado = acostado(info.giro);
                final int vw = echado ? h : w;
                final int vh = echado ? w : h;
                Bitmap f = Video.cargar(c, fondo, Math.max(vw, vh));
                Bitmap visto = Bitmap.createBitmap(vw, vh, Bitmap.Config.ARGB_8888);
                float s = Math.max((float) vw / f.getWidth(), (float) vh / f.getHeight());
                float fw = f.getWidth() * s;
                float fh = f.getHeight() * s;
                new Canvas(visto).drawBitmap(f, null, new RectF((vw - fw) / 2, (vh - fh) / 2,
                        (vw + fw) / 2, (vh + fh) / 2),
                        new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
                f.recycle();
                Bitmap dentro = girar(visto, (360 - info.giro) % 360);
                final Cuadro cuadroFondo = new Cuadro(w, h);
                Video.aYuv(dentro, w, h, new int[w * h], cuadroFondo.y, cuadroFondo.u,
                        cuadroFondo.v);
                dentro.recycle();
                final SeparadorFondo sf = new SeparadorFondo(info.giro, w, h);
                sep[0] = sf;
                final Cuadro trabajo = new Cuadro(w, h);
                return new Pintor() {
                    @Override
                    public int tramo(long pts) {
                        return 0;
                    }

                    @Override
                    public Cuadro pintar(int tramo, Cuadro base) {
                        try {
                            return sf.componer(base, cuadroFondo, trabajo);
                        } catch (Exception e) {
                            throw new IllegalStateException(e.getMessage(), e);
                        }
                    }
                };
            }, temporal, prog, can);
            SeparadorFondo sf = sep[0];
            int porciento = sf == null || sf.cuadros == 0 ? 0
                    : (int) Math.round(100.0 * sf.conPersona / sf.cuadros);
            if (porciento < 15) {
                temporal.delete();
                throw new Exception("No encontré a una persona en casi ningún momento del video. "
                        + "Funciona mejor con una sola persona, de frente, cerca de la cámara y con "
                        + "buena luz.");
            }
            return porciento;
        } catch (IllegalStateException e) {
            temporal.delete();
            throw new Exception(e.getMessage() == null ? "No pude cambiar el fondo." : e.getMessage());
        } finally {
            if (sep[0] != null) sep[0].cerrar();
        }
    }

    /** Un cuadro del video con el fondo nuevo, y con palabras cómo quedó; sirve para revisarlo. */
    static FondoPerfil.Resultado vistaFondo(Context c, Uri video, Video.Info info, Uri fondo,
            long us) throws Exception {
        int[] t = tamanoVisto(info);
        Bitmap cuadro = cuadroDelVideo(c, video, us, t[0], t[1]);
        if (cuadro == null) throw new Exception("No pude leer un cuadro del video.");
        return FondoPerfil.componer(c, cuadro, fondo);
    }

    // ---------- Video horizontal a vertical (versión 2.3) ----------

    /**
     * Escribe en temporal el video en vertical (9 por 16), ya derecho. modo 0: el video completo, al
     * centro, con barras negras; 1: llena la pantalla con el centro; 2: con la izquierda; 3: con la
     * derecha. No escribe el sonido.
     */
    static void aVertical(Context c, Uri video, Video.Info info, int modo, File temporal,
            Audio.Progreso prog, Audio.Cancelado can) throws Exception {
        final boolean acostado = acostado(info.giro);
        final int[] base = tamanoBase(info, LADO_MAX);
        final int vw = acostado ? base[1] : base[0];
        final int vh = acostado ? base[0] : base[1];
        if (vw <= vh) throw new Exception("Este video ya es vertical o cuadrado.");
        final int[] salida = Math.max(vw, vh) >= 1600
                ? new int[] {1080, 1920} : new int[] {720, 1280};
        recodificar(c, video, info, new long[0], (ow, oh) -> {
            // El pintor trabaja con los planos tal como están grabados (sw por sh).
            final int sw = base[0];
            final int sh = base[1];
            final int[] mapaY = mapaVertical(info.giro, sw, sh, vw, vh, ow, oh, modo);
            final int[] mapaC = mapaVertical(info.giro, sw / 2, sh / 2, vw / 2, vh / 2,
                    ow / 2, oh / 2, modo);
            final Cuadro trabajo = new Cuadro(ow, oh);
            return new Pintor() {
                @Override
                public int tramo(long pts) {
                    return 0;
                }

                @Override
                public Cuadro pintar(int tramo, Cuadro cuadro) {
                    for (int i = 0; i < mapaY.length; i++) {
                        trabajo.y[i] = mapaY[i] < 0 ? 16 : cuadro.y[mapaY[i]];
                    }
                    for (int i = 0; i < mapaC.length; i++) {
                        trabajo.u[i] = mapaC[i] < 0 ? (byte) 128 : cuadro.u[mapaC[i]];
                        trabajo.v[i] = mapaC[i] < 0 ? (byte) 128 : cuadro.v[mapaC[i]];
                    }
                    return trabajo;
                }
            };
        }, salida, temporal, prog, can);
    }

    /** Para cada punto de la salida vertical, de qué punto del plano grabado sale; -1 es barra negra. */
    private static int[] mapaVertical(int giro, int sw, int sh, int vw, int vh, int ow, int oh,
            int modo) {
        double f = modo == 0 ? Math.min((double) ow / vw, (double) oh / vh)
                : Math.max((double) ow / vw, (double) oh / vh);
        double anchoVisto = vw * f;
        double altoVisto = vh * f;
        double x0 = (ow - anchoVisto) / 2;
        if (modo == 2) x0 = 0;
        if (modo == 3) x0 = ow - anchoVisto;
        double y0 = (oh - altoVisto) / 2;
        int[] m = new int[ow * oh];
        for (int y = 0; y < oh; y++) {
            for (int x = 0; x < ow; x++) {
                double px = (x + 0.5 - x0) / f;
                double py = (y + 0.5 - y0) / f;
                if (px < 0 || py < 0 || px >= vw || py >= vh) {
                    m[y * ow + x] = -1;
                    continue;
                }
                int[] o = aOrigenDesdeVisto(giro, (int) px, (int) py, sw, sh);
                m[y * ow + x] = Math.max(0, Math.min(sh - 1, o[1])) * sw
                        + Math.max(0, Math.min(sw - 1, o[0]));
            }
        }
        return m;
    }

    // ---------- Video vertical a horizontal (versión 2.10, sugerencia de Val, de Venezuela) ----------

    /**
     * Escribe en temporal el video en horizontal (16 por 9), ya derecho. modo 0: el video completo, al
     * centro, con barras negras a los lados; 1: llena la pantalla con el centro; 2: con la parte de
     * arriba; 3: con la parte de abajo. No escribe el sonido.
     */
    static void aHorizontal(Context c, Uri video, Video.Info info, int modo, File temporal,
            Audio.Progreso prog, Audio.Cancelado can) throws Exception {
        final boolean acostado = acostado(info.giro);
        final int[] base = tamanoBase(info, LADO_MAX);
        final int vw = acostado ? base[1] : base[0];
        final int vh = acostado ? base[0] : base[1];
        if (vw >= vh) throw new Exception("Este video ya es horizontal o cuadrado.");
        final int[] salida = Math.max(vw, vh) >= 1600
                ? new int[] {1920, 1080} : new int[] {1280, 720};
        recodificar(c, video, info, new long[0], (ow, oh) -> {
            // El pintor trabaja con los planos tal como están grabados (sw por sh).
            final int sw = base[0];
            final int sh = base[1];
            final int[] mapaY = mapaHorizontal(info.giro, sw, sh, vw, vh, ow, oh, modo);
            final int[] mapaC = mapaHorizontal(info.giro, sw / 2, sh / 2, vw / 2, vh / 2,
                    ow / 2, oh / 2, modo);
            final Cuadro trabajo = new Cuadro(ow, oh);
            return new Pintor() {
                @Override
                public int tramo(long pts) {
                    return 0;
                }

                @Override
                public Cuadro pintar(int tramo, Cuadro cuadro) {
                    for (int i = 0; i < mapaY.length; i++) {
                        trabajo.y[i] = mapaY[i] < 0 ? 16 : cuadro.y[mapaY[i]];
                    }
                    for (int i = 0; i < mapaC.length; i++) {
                        trabajo.u[i] = mapaC[i] < 0 ? (byte) 128 : cuadro.u[mapaC[i]];
                        trabajo.v[i] = mapaC[i] < 0 ? (byte) 128 : cuadro.v[mapaC[i]];
                    }
                    return trabajo;
                }
            };
        }, salida, temporal, prog, can);
    }

    /**
     * Para cada punto de la salida horizontal, de qué punto del plano grabado sale; -1 es barra negra.
     * Igual que mapaVertical, pero lo que se mueve en los modos 2 y 3 es el lado de arriba o de abajo.
     */
    private static int[] mapaHorizontal(int giro, int sw, int sh, int vw, int vh, int ow, int oh,
            int modo) {
        double f = modo == 0 ? Math.min((double) ow / vw, (double) oh / vh)
                : Math.max((double) ow / vw, (double) oh / vh);
        double anchoVisto = vw * f;
        double altoVisto = vh * f;
        double x0 = (ow - anchoVisto) / 2;
        double y0 = (oh - altoVisto) / 2;
        if (modo == 2) y0 = 0;
        if (modo == 3) y0 = oh - altoVisto;
        int[] m = new int[ow * oh];
        for (int y = 0; y < oh; y++) {
            for (int x = 0; x < ow; x++) {
                double px = (x + 0.5 - x0) / f;
                double py = (y + 0.5 - y0) / f;
                if (px < 0 || py < 0 || px >= vw || py >= vh) {
                    m[y * ow + x] = -1;
                    continue;
                }
                int[] o = aOrigenDesdeVisto(giro, (int) px, (int) py, sw, sh);
                m[y * ow + x] = Math.max(0, Math.min(sh - 1, o[1])) * sw
                        + Math.max(0, Math.min(sw - 1, o[0]));
            }
        }
        return m;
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

    // ---------- Unir videos de formatos distintos (versión 2.13) ----------

    /** Un trozo de un video, de desdeUs a hastaUs (Long.MAX_VALUE: hasta el final). */
    static final class Pieza {
        final Uri uri;
        final long desdeUs;
        final long hastaUs;

        Pieza(Uri uri, long desdeUs, long hastaUs) {
            this.uri = uri;
            this.desdeUs = desdeUs;
            this.hastaUs = hastaUs;
        }
    }

    /**
     * Une las piezas volviendo a codificar la imagen en una sola pasada, al tamaño de la pieza base,
     * con barras negras cuando la forma no coincide. El sonido se junta aparte, ajustado a lo que
     * dura cada pieza. Devuelve en qué microsegundo empieza cada pieza a partir de la segunda.
     */
    static long[] unirConvirtiendo(Context c, List<Pieza> piezas, int base, File imagen, File pcm,
            File m4a, File salida, Audio.Progreso prog, Audio.Cancelado can) throws Exception {
        List<Video.Info> infos = new ArrayList<>();
        long estimado = 0;
        boolean conSonido = false;
        for (Pieza p : piezas) {
            Video.Info i = Video.info(c, p.uri);
            infos.add(i);
            estimado += Math.max(1, Math.min(p.hastaUs, Math.round(i.seg * 1000000)) - p.desdeUs);
            if (i.audio) conSonido = true;
        }
        final long[] largos = new long[piezas.size()];
        Salida s = new Salida();
        try {
            // El tamaño y el formato de salida salen de la pieza base.
            Video.Info ib = infos.get(base);
            int[] tb = tamanoBase(ib, LADO_MAX);
            int bw = acostado(ib.giro) ? tb[1] : tb[0];
            int bh = acostado(ib.giro) ? tb[0] : tb[1];
            MediaExtractor eb = new MediaExtractor();
            try {
                eb.setDataSource(c, piezas.get(base).uri, null);
                int p = pista(eb, "video/");
                if (p < 0) throw new Exception("No pude leer la imagen del video.");
                MediaFormat fv = eb.getTrackFormat(p);
                for (int lado : new int[] {LADO_MAX, 1280, 854}) {
                    double f = Math.min(1.0, (double) lado / Math.max(bw, bh));
                    s.w = Math.max(16, (int) Math.round(bw * f) & ~15);
                    s.h = Math.max(16, (int) Math.round(bh * f) & ~15);
                    s.enc = crearCodificador(c, piezas.get(base).uri, fv, s.w, s.h);
                    if (s.enc != null) break;
                }
            } finally {
                cerrar(eb);
            }
            if (s.enc == null) {
                throw new Exception("El codificador de video del teléfono no aceptó el tamaño.");
            }
            s.enc.start();
            imagen.delete();
            s.mx = new MediaMuxer(imagen.getAbsolutePath(),
                    MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            long inicio = 0;
            for (int k = 0; k < piezas.size(); k++) {
                largos[k] = ponerPieza(c, piezas.get(k), infos.get(k), s, inicio, estimado, prog, can);
                inicio += largos[k];
            }
            s.terminar(can);
        } finally {
            s.cerrar();
        }

        long total = 0;
        long[] uniones = new long[piezas.size() - 1];
        for (int k = 0; k < piezas.size(); k++) {
            if (k > 0) uniones[k - 1] = total;
            total += largos[k];
        }
        if (conSonido) {
            juntarSonido(c, piezas, infos, largos, pcm, can);
            Audio.pcmAM4a(pcm, m4a, null, can);
        }
        ponerSonido(c, imagen, piezas.get(base).uri, conSonido ? m4a : null, false, 0,
                total / 1e6, salida, can);
        if (prog != null) prog.porcentaje(100);
        return uniones;
    }

    /** Decodifica una pieza y entrega sus cuadros al codificador. Devuelve cuánto duró. */
    private static long ponerPieza(Context c, Pieza pieza, Video.Info info, Salida s, long inicio,
            long estimado, Audio.Progreso prog, Audio.Cancelado can) throws Exception {
        MediaExtractor ex = new MediaExtractor();
        MediaCodec dec = null;
        try {
            ex.setDataSource(c, pieza.uri, null);
            int p = pista(ex, "video/");
            if (p < 0) throw new Exception("No pude leer la imagen de uno de los videos.");
            ex.selectTrack(p);
            MediaFormat fv = ex.getTrackFormat(p);
            int transferencia = entero(fv, MediaFormat.KEY_COLOR_TRANSFER, 0);
            if (transferencia == MediaFormat.COLOR_TRANSFER_ST2084
                    || transferencia == MediaFormat.COLOR_TRANSFER_HLG) {
                throw new Exception("Uno de los videos está grabado en HDR y todavía no puedo "
                        + "convertirlo.");
            }
            final long origen = Math.max(0, ex.getSampleTime());
            if (pieza.desdeUs > 0) {
                ex.seekTo(origen + pieza.desdeUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
            }
            int[] t = tamanoBase(info, LADO_MAX);
            final int w = t[0];
            final int h = t[1];
            final int vw = acostado(info.giro) ? h : w;
            final int vh = acostado(info.giro) ? w : h;
            // El mismo mapa de las barras negras de la versión 2.10 sirve para cualquier forma.
            final int[] mapaY = mapaHorizontal(info.giro, w, h, vw, vh, s.w, s.h, 0);
            final int[] mapaC = mapaHorizontal(info.giro, w / 2, h / 2, vw / 2, vh / 2,
                    s.w / 2, s.h / 2, 0);
            Cuadro leido = new Cuadro(w, h);
            Cuadro listo = new Cuadro(s.w, s.h);
            fv.setInteger(MediaFormat.KEY_COLOR_FORMAT,
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
            try {
                dec = MediaCodec.createDecoderByType(fv.getString(MediaFormat.KEY_MIME));
                dec.configure(fv, null, null, 0);
            } catch (Exception e) {
                throw new Exception("Este teléfono no puede leer la imagen de uno de los videos.");
            }
            dec.start();
            boolean finEntrada = false;
            boolean finSalida = false;
            long ultimo = -1;
            long paso = 33333;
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
                    long pts = bi.presentationTimeUs - origen;
                    if (bi.size > 0 && pts >= pieza.hastaUs) {
                        finSalida = true;
                    } else if (bi.size > 0 && pts >= pieza.desdeUs) {
                        Image im = dec.getOutputImage(o);
                        if (im == null) {
                            throw new Exception("Este teléfono no permite leer los cuadros de uno de "
                                    + "los videos.");
                        }
                        try {
                            leerCuadro(im, leido, w, h);
                        } finally {
                            im.close();
                        }
                        for (int i = 0; i < mapaY.length; i++) {
                            listo.y[i] = mapaY[i] < 0 ? 16 : leido.y[mapaY[i]];
                        }
                        for (int i = 0; i < mapaC.length; i++) {
                            listo.u[i] = mapaC[i] < 0 ? (byte) 128 : leido.u[mapaC[i]];
                            listo.v[i] = mapaC[i] < 0 ? (byte) 128 : leido.v[mapaC[i]];
                        }
                        long rel = pts - pieza.desdeUs;
                        if (ultimo >= 0 && rel > ultimo) paso = Math.min(rel - ultimo, 200000);
                        ultimo = rel;
                        s.poner(listo, inicio + rel, can);
                        if (prog != null && estimado > 0) {
                            int pct = (int) Math.min(95, (inicio + rel) * 95 / estimado);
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
                    throw new Exception("El teléfono dejó de leer uno de los videos.");
                }
            }
            if (ultimo < 0) throw new Exception("No pude leer ningún cuadro de uno de los videos.");
            long hastaCuadros = ultimo + paso;
            long hastaPedido = Math.min(pieza.hastaUs, Math.round(info.seg * 1000000)) - pieza.desdeUs;
            return Math.max(hastaCuadros, hastaPedido);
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
            cerrar(ex);
        }
    }

    /**
     * Escribe en pcm el sonido de las piezas, una tras otra, cada una exactamente de su largo: lo que
     * falta queda en silencio. En cada borde hay un desvanecido de 5 milésimas para que no chasquee.
     */
    private static void juntarSonido(Context c, List<Pieza> piezas, List<Video.Info> infos,
            long[] largos, File pcm, Audio.Cancelado can) throws Exception {
        final int bm = Audio.BYTES_MARCO;
        final long borde = Audio.HZ / 200;
        File entero = new File(pcm.getPath() + ".pieza");
        Uri leido = null;
        long hechosUs = 0;
        long escritos = 0;
        try (OutputStream os = new BufferedOutputStream(new FileOutputStream(pcm), 1 << 16)) {
            for (int k = 0; k < piezas.size(); k++) {
                Pieza p = piezas.get(k);
                hechosUs += largos[k];
                long marcos = Math.round(hechosUs * (double) Audio.HZ / 1e6) - escritos;
                escritos += marcos;
                long hay = 0;
                long desde = Math.round(p.desdeUs * (double) Audio.HZ / 1e6);
                if (infos.get(k).audio) {
                    if (!p.uri.equals(leido)) {
                        entero.delete();
                        Audio.decodificar(c, p.uri, entero, null, can);
                        leido = p.uri;
                    }
                    hay = Math.max(0, Math.min(marcos, entero.length() / bm - desde));
                }
                byte[] buf = new byte[4096 * bm];
                RandomAccessFile in = hay > 0 ? new RandomAccessFile(entero, "r") : null;
                try {
                    if (in != null) in.seek(desde * bm);
                    long hecho = 0;
                    while (hecho < marcos) {
                        if (can != null && can.si()) throw new Audio.Cancelacion();
                        int n = (int) Math.min(4096, marcos - hecho);
                        Arrays.fill(buf, (byte) 0);
                        if (hecho < hay) in.readFully(buf, 0, (int) Math.min(n, hay - hecho) * bm);
                        for (int j = 0; j < n; j++) {
                            long pos = hecho + j;
                            long cerca = Math.min(pos, marcos - 1 - pos);
                            if (cerca >= borde) continue;
                            for (int b = j * bm; b < (j + 1) * bm; b += 2) {
                                short v = (short) ((buf[b] & 255) | (buf[b + 1] << 8));
                                v = (short) (v * cerca / borde);
                                buf[b] = (byte) v;
                                buf[b + 1] = (byte) (v >> 8);
                            }
                        }
                        os.write(buf, 0, n * bm);
                        hecho += n;
                    }
                } finally {
                    if (in != null) in.close();
                }
            }
        } finally {
            entero.delete();
        }
    }
}
