package com.cafetecnologico.estudio;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;

import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.segmentation.Segmentation;
import com.google.mlkit.vision.segmentation.SegmentationMask;
import com.google.mlkit.vision.segmentation.Segmenter;
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions;

import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.TimeUnit;

/**
 * Cambiar el fondo de una foto de perfil (versión 2.2). La persona se separa del fondo dentro del
 * teléfono, con el separador de selfies de Google (ML Kit), sin gastar cuota de Gemini. El fondo es
 * otra foto de la galería.
 */
final class FondoPerfil {

    private FondoPerfil() {}

    /** El lado más largo de la foto que se guarda. */
    static final int LADO_MAX = 2048;

    static final class Resultado {
        Bitmap imagen;
        /** Cómo quedó, con palabras, para revisarlo sin verlo. */
        String explicacion;
    }

    static Resultado componer(Context c, Uri persona, Uri fondo) throws Exception {
        return componer(c, Video.cargar(c, persona, LADO_MAX), fondo);
    }

    /** Igual, con la imagen de la persona ya cargada (versión 2.8: un cuadro de un video). */
    static Resultado componer(Context c, Bitmap p, Uri fondo) throws Exception {
        int w = p.getWidth();
        int h = p.getHeight();
        if (Math.max(w, h) > LADO_MAX) {
            double f = (double) LADO_MAX / Math.max(w, h);
            w = Math.max(1, (int) Math.round(w * f));
            h = Math.max(1, (int) Math.round(h * f));
            p = Bitmap.createScaledBitmap(p, w, h, true);
        }
        float[] m;
        int mw;
        int mh;
        Segmenter separador = Segmentation.getClient(new SelfieSegmenterOptions.Builder()
                .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                .build());
        try {
            SegmentationMask mascara = Tasks.await(
                    separador.process(InputImage.fromBitmap(p, 0)), 60, TimeUnit.SECONDS);
            mw = mascara.getWidth();
            mh = mascara.getHeight();
            ByteBuffer b = mascara.getBuffer().duplicate().order(ByteOrder.nativeOrder());
            b.rewind();
            m = new float[mw * mh];
            for (int i = 0; i < m.length; i++) m[i] = b.getFloat();
        } catch (Exception e) {
            throw new Exception("El teléfono no pudo separar a la persona del fondo. Prueba con otra "
                    + "foto.");
        } finally {
            separador.close();
        }

        Bitmap f = Video.cargar(c, fondo, LADO_MAX);
        Bitmap dest = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(dest);
        float s = Math.max((float) w / f.getWidth(), (float) h / f.getHeight());
        float fw = f.getWidth() * s;
        float fh = f.getHeight() * s;
        cv.drawBitmap(f, null, new RectF((w - fw) / 2, (h - fh) / 2, (w + fw) / 2, (h + fh) / 2),
                new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
        f.recycle();

        int[] filaPersona = new int[w];
        int[] filaFondo = new int[w];
        long puntos = 0;
        long sumaX = 0;
        long arriba = 0;
        long izquierda = 0;
        long derecha = 0;
        for (int y = 0; y < h; y++) {
            p.getPixels(filaPersona, 0, w, 0, y, w, 1);
            dest.getPixels(filaFondo, 0, w, 0, y, w, 1);
            float my = h == 1 ? 0 : (float) y * (mh - 1) / (h - 1);
            for (int x = 0; x < w; x++) {
                float mx = w == 1 ? 0 : (float) x * (mw - 1) / (w - 1);
                float a = opacidad(valor(m, mw, mh, mx, my));
                if (a >= 0.5f) {
                    puntos++;
                    sumaX += x;
                    if (y < 2) arriba++;
                    if (x < 2) izquierda++;
                    if (x >= w - 2) derecha++;
                }
                filaFondo[x] = mezclar(filaPersona[x], filaFondo[x], a);
            }
            dest.setPixels(filaFondo, 0, w, 0, y, w, 1);
        }
        p.recycle();

        int porciento = (int) Math.round(100.0 * puntos / ((double) w * h));
        if (porciento < 3) {
            dest.recycle();
            throw new Exception("No encontré a una persona en esta imagen. Elige una donde se "
                    + "vea de frente y cerca, como una selfie.");
        }
        Resultado r = new Resultado();
        r.imagen = dest;
        r.explicacion = explicar(porciento, (double) sumaX / puntos / w, arriba > w / 10,
                izquierda > h / 5, derecha > h / 5);
        return r;
    }

    /** El valor de la máscara entre sus puntos, para que el borde no salga escalonado. */
    static float valor(float[] m, int w, int h, float x, float y) {
        int x0 = (int) x;
        int y0 = (int) y;
        int x1 = Math.min(w - 1, x0 + 1);
        int y1 = Math.min(h - 1, y0 + 1);
        float dx = x - x0;
        float dy = y - y0;
        float a = m[y0 * w + x0] * (1 - dx) + m[y0 * w + x1] * dx;
        float b = m[y1 * w + x0] * (1 - dx) + m[y1 * w + x1] * dx;
        return a * (1 - dy) + b * dy;
    }

    /** Menos de 0.3 es fondo, más de 0.7 es persona y en medio se funden suavemente. */
    static float opacidad(float confianza) {
        float t = Math.max(0, Math.min(1, (confianza - 0.3f) / 0.4f));
        return t * t * (3 - 2 * t);
    }

    private static int mezclar(int persona, int fondo, float a) {
        int r = Math.round(((persona >> 16) & 255) * a + ((fondo >> 16) & 255) * (1 - a));
        int g = Math.round(((persona >> 8) & 255) * a + ((fondo >> 8) & 255) * (1 - a));
        int b = Math.round((persona & 255) * a + (fondo & 255) * (1 - a));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    static String explicar(int porciento, double centroX, boolean tocaArriba, boolean tocaIzquierda,
            boolean tocaDerecha) {
        StringBuilder s = new StringBuilder("La persona ocupa cerca del " + porciento
                + " por ciento de la foto y está ");
        s.append(centroX < 0.4 ? "hacia la izquierda" : centroX > 0.6 ? "hacia la derecha"
                : "en el centro");
        s.append(".");
        if (tocaArriba) s.append(" Su parte de arriba toca el borde: puede que la cabeza esté cortada.");
        if (tocaIzquierda) s.append(" También llega al borde izquierdo.");
        if (tocaDerecha) s.append(" También llega al borde derecho.");
        if (porciento < 12) s.append(" La persona se ve pequeña para una foto de perfil.");
        return s.toString();
    }

    /** Guarda la foto como JPG en Imágenes. */
    static Uri guardar(Context c, Bitmap b, String nombre) throws Exception {
        ContentResolver cr = c.getContentResolver();
        ContentValues v = new ContentValues();
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, nombre);
        v.put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg");
        v.put(MediaStore.MediaColumns.RELATIVE_PATH,
                Environment.DIRECTORY_PICTURES + "/" + Audio.CARPETA);
        v.put(MediaStore.MediaColumns.IS_PENDING, 1);
        Uri uri = cr.insert(MediaStore.Images.Media.getContentUri(
                MediaStore.VOLUME_EXTERNAL_PRIMARY), v);
        if (uri == null) {
            throw new Exception("No pude crear el archivo en el almacenamiento del teléfono.");
        }
        try {
            try (OutputStream os = cr.openOutputStream(uri)) {
                if (os == null || !b.compress(Bitmap.CompressFormat.JPEG, 94, os)) {
                    throw new Exception("No pude guardar la foto.");
                }
            }
            ContentValues fin = new ContentValues();
            fin.put(MediaStore.MediaColumns.IS_PENDING, 0);
            cr.update(uri, fin, null, null);
        } catch (Exception e) {
            try {
                cr.delete(uri, null, null);
            } catch (Exception ignorada) {
                // nada
            }
            throw e;
        }
        return uri;
    }
}
