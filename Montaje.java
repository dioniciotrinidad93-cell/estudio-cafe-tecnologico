package com.cafetecnologico.estudio;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.Uri;

import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.segmentation.Segmentation;
import com.google.mlkit.vision.segmentation.SegmentationMask;
import com.google.mlkit.vision.segmentation.Segmenter;
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.TimeUnit;

/**
 * Juntar a dos personas en una sola foto (versión 2.9, sugerencia del Lunático Oficial).
 *
 * <p>Cada persona se recorta de su foto dentro del teléfono, con el separador de selfies de Google
 * (ML Kit, sin gastar cuota de Gemini), y las dos se colocan lado a lado sobre un fondo. No es
 * inteligencia artificial que invente nada: es un montaje de recortes. Pensado para aparecer junto a
 * una persona que no está presente, siempre con su consentimiento.
 */
final class Montaje {

    private Montaje() {}

    /** Tamaño de la foto final: horizontal, 3 por 2. */
    static final int ANCHO = 1800;
    static final int ALTO = 1200;
    /** El lado más largo con el que se leen las fotos de las personas. */
    private static final int LADO_LECTURA = 1600;

    static final String[] NOMBRES_LADO = {
        "La primera persona va a la izquierda",
        "La primera persona va a la derecha"
    };

    static final String[] NOMBRES_TAMANO = {
        "La segunda persona, bastante más pequeña",
        "La segunda persona, un poco más pequeña",
        "Las dos del mismo tamaño",
        "La segunda persona, un poco más grande",
        "La segunda persona, bastante más grande"
    };
    private static final float[] FACTOR_TAMANO = {0.7f, 0.85f, 1f, 1.15f, 1.3f};

    static final String[] NOMBRES_FONDO_BORROSO = {
        "Fondo borroso con los colores de la primera foto",
        "Fondo borroso con los colores de la segunda foto"
    };

    static final class Resultado {
        Bitmap imagen;
        /** Cómo quedó, con palabras, para revisarlo sin verlo. */
        String explicacion;
    }

    /** Una persona recortada: su imagen con transparencia y datos para describirla. */
    private static final class Recorte {
        Bitmap imagen;
        int porciento;
        boolean tocaArriba;
        boolean tocaAbajo;
    }

    /**
     * Arma el montaje.
     *
     * @param tamano índice de NOMBRES_TAMANO (cómo se ve la segunda persona respecto de la primera)
     * @param primeraIzquierda si la primera persona va a la izquierda
     * @param fondoFoto foto de fondo aparte, o null para usar un fondo borroso
     * @param fondoBorroso 0 colores de la primera foto, 1 de la segunda (solo sin fondoFoto)
     */
    static Resultado componer(Context c, Uri primera, Uri segunda, int tamano,
            boolean primeraIzquierda, Uri fondoFoto, int fondoBorroso) throws Exception {
        Bitmap fa = Video.cargar(c, primera, LADO_LECTURA);
        Bitmap fb = null;
        Recorte ra = null;
        Recorte rb = null;
        Bitmap fondo = null;
        try {
            ra = recortar(fa, "la primera foto");
            fb = Video.cargar(c, segunda, LADO_LECTURA);
            rb = recortar(fb, "la segunda foto");

            Bitmap dest = Bitmap.createBitmap(ANCHO, ALTO, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(dest);
            Paint pt = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
            if (fondoFoto != null) {
                fondo = Video.cargar(c, fondoFoto, LADO_LECTURA);
                cubrir(cv, fondo, pt);
            } else {
                Bitmap base = fondoBorroso == 1 ? fb : fa;
                Bitmap chico = Bitmap.createScaledBitmap(base, Math.max(1, base.getWidth() / 24),
                        Math.max(1, base.getHeight() / 24), true);
                try {
                    cubrir(cv, chico, pt);
                } finally {
                    chico.recycle();
                }
            }

            Recorte izq = primeraIzquierda ? ra : rb;
            Recorte der = primeraIzquierda ? rb : ra;
            float factor = FACTOR_TAMANO[Math.max(0, Math.min(FACTOR_TAMANO.length - 1, tamano))];
            float objetivo = 0.88f * ALTO;
            float sa = objetivo / ra.imagen.getHeight();
            float sb = objetivo * factor / rb.imagen.getHeight();
            float wa = ra.imagen.getWidth() * sa;
            float wb = rb.imagen.getWidth() * sb;
            float hueco = 0.03f * ANCHO;
            float maxAncho = 0.96f * ANCHO;
            if (wa + wb + hueco > maxAncho) {
                float k = (maxAncho - hueco) / (wa + wb);
                sa *= k;
                sb *= k;
                wa *= k;
                wb *= k;
            }
            float wIzq = primeraIzquierda ? wa : wb;
            float sIzq = primeraIzquierda ? sa : sb;
            float wDer = primeraIzquierda ? wb : wa;
            float sDer = primeraIzquierda ? sb : sa;
            float x0 = (ANCHO - (wIzq + wDer + hueco)) / 2f;
            colocar(cv, izq, x0, sIzq, pt);
            colocar(cv, der, x0 + wIzq + hueco, sDer, pt);

            int alturaA = Math.round(100f * ra.imagen.getHeight() * sa / ALTO);
            int alturaB = Math.round(100f * rb.imagen.getHeight() * sb / ALTO);
            Resultado r = new Resultado();
            r.imagen = dest;
            r.explicacion = explicar(primeraIzquierda, alturaA, alturaB, ra, rb, fondoFoto != null);
            return r;
        } finally {
            fa.recycle();
            if (fb != null) fb.recycle();
            if (ra != null && ra.imagen != null) ra.imagen.recycle();
            if (rb != null && rb.imagen != null) rb.imagen.recycle();
            if (fondo != null) fondo.recycle();
        }
    }

    /** Dibuja una imagen llenando todo el cuadro, centrada y sin deformarla. */
    private static void cubrir(Canvas cv, Bitmap b, Paint pt) {
        float s = Math.max((float) ANCHO / b.getWidth(), (float) ALTO / b.getHeight());
        float w = b.getWidth() * s;
        float h = b.getHeight() * s;
        cv.drawBitmap(b, null, new RectF((ANCHO - w) / 2, (ALTO - h) / 2, (ANCHO + w) / 2,
                (ALTO + h) / 2), pt);
    }

    /** Pone a una persona con su borde izquierdo en x y sus pies (o el corte de la foto) abajo. */
    private static void colocar(Canvas cv, Recorte r, float x, float escala, Paint pt) {
        float w = r.imagen.getWidth() * escala;
        float h = r.imagen.getHeight() * escala;
        float abajo = r.tocaAbajo ? ALTO : 0.97f * ALTO;
        cv.drawBitmap(r.imagen, null, new RectF(x, abajo - h, x + w, abajo), pt);
    }

    /** Separa a la persona del fondo y la recorta por su contorno, con borde suave. */
    private static Recorte recortar(Bitmap p, String donde) throws Exception {
        int w = p.getWidth();
        int h = p.getHeight();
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
            throw new Exception("El teléfono no pudo separar a la persona de " + donde
                    + ". Prueba con otra foto.");
        } finally {
            separador.close();
        }

        float[] alfa = new float[w * h];
        int[] columnas = new int[w];
        int[] filas = new int[h];
        long puntos = 0;
        for (int y = 0; y < h; y++) {
            float my = h == 1 ? 0 : (float) y * (mh - 1) / (h - 1);
            for (int x = 0; x < w; x++) {
                float mx = w == 1 ? 0 : (float) x * (mw - 1) / (w - 1);
                float a = FondoPerfil.opacidad(FondoPerfil.valor(m, mw, mh, mx, my));
                alfa[y * w + x] = a;
                if (a >= 0.5f) {
                    puntos++;
                    columnas[x]++;
                    filas[y]++;
                }
            }
        }
        int porciento = (int) Math.round(100.0 * puntos / ((double) w * h));
        if (porciento < 3) {
            throw new Exception("No encontré a una persona en " + donde + ". Elige una donde se "
                    + "vea de frente y cerca, como una selfie.");
        }
        // Los límites ignoran manchas sueltas: se cuentan solo columnas y filas con varios puntos.
        int minC = Math.max(2, h / 200);
        int minF = Math.max(2, w / 200);
        int x0 = 0;
        while (x0 < w - 1 && columnas[x0] < minC) x0++;
        int x1 = w - 1;
        while (x1 > x0 && columnas[x1] < minC) x1--;
        int y0 = 0;
        while (y0 < h - 1 && filas[y0] < minF) y0++;
        int y1 = h - 1;
        while (y1 > y0 && filas[y1] < minF) y1--;
        int bw = x1 - x0 + 1;
        int bh = y1 - y0 + 1;

        int[] px = new int[bw * bh];
        int[] fila = new int[w];
        for (int y = 0; y < bh; y++) {
            p.getPixels(fila, 0, w, 0, y0 + y, w, 1);
            for (int x = 0; x < bw; x++) {
                int a = Math.round(255f * alfa[(y0 + y) * w + (x0 + x)]);
                px[y * bw + x] = (a << 24) | (fila[x0 + x] & 0x00FFFFFF);
            }
        }
        Recorte r = new Recorte();
        r.imagen = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        r.imagen.setPixels(px, 0, bw, 0, 0, bw, bh);
        r.porciento = porciento;
        r.tocaArriba = y0 <= 2;
        r.tocaAbajo = y1 >= h - 3;
        return r;
    }

    private static String explicar(boolean primeraIzquierda, int alturaA, int alturaB, Recorte ra,
            Recorte rb, boolean fondoAparte) {
        StringBuilder s = new StringBuilder("Quedó una foto horizontal con dos personas, una al lado de la otra. ");
        s.append("La primera está a la ").append(primeraIzquierda ? "izquierda" : "derecha")
                .append(" y ocupa cerca del ").append(alturaA).append(" por ciento del alto de la foto. ");
        s.append("La segunda está a la ").append(primeraIzquierda ? "derecha" : "izquierda")
                .append(" y ocupa cerca del ").append(alturaB).append(" por ciento. ");
        if (ra.tocaAbajo || rb.tocaAbajo) {
            s.append("Si una persona estaba cortada por abajo, por ejemplo hasta el pecho, se ve "
                    + "así, apoyada en el borde de abajo. ");
        }
        if (ra.tocaArriba) s.append("La cabeza de la primera puede estar cortada arriba. ");
        if (rb.tocaArriba) s.append("La cabeza de la segunda puede estar cortada arriba. ");
        s.append(fondoAparte ? "El fondo es la foto que elegiste."
                : "El fondo es borroso, con los colores de una de las fotos.");
        return s.toString();
    }
}
