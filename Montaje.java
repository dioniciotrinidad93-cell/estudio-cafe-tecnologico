package com.cafetecnologico.estudio;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.PointF;
import android.media.FaceDetector;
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
 *
 * <p>Desde la versión 2.14 el montaje puede igualar el tamaño de las caras (con el detector de rostro
 * de Android), igualar la luz y el color, poner una sombra suave y acercar a las dos personas, para
 * que se note menos que son dos fotos.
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

    static final String[] NOMBRES_CERCANIA = {
        "Las dos separadas",
        "Las dos juntas, casi tocándose",
        "Muy juntas, la primera un poco por delante"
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
        /** Distancia entre los ojos en puntos de la foto; 0 si no se encontró el rostro. */
        float ojos;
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
            boolean primeraIzquierda, Uri fondoFoto, int fondoBorroso, boolean igualarCaras,
            boolean igualarColor, boolean sombra, int cercania) throws Exception {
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

            float factor = FACTOR_TAMANO[Math.max(0, Math.min(FACTOR_TAMANO.length - 1, tamano))];
            float altoA = ra.imagen.getHeight();
            float altoB = rb.imagen.getHeight();
            // Cuánto hay que escalar la segunda respecto de la primera.
            float relacion = altoA / altoB;
            boolean porCaras = igualarCaras && ra.ojos > 0 && rb.ojos > 0;
            if (porCaras) {
                // Sin alejarse demasiado, por si el detector se equivoca.
                relacion = Math.max(0.5f * relacion, Math.min(2f * relacion, ra.ojos / rb.ojos));
            }
            relacion *= factor;
            float sa = 0.88f * ALTO / Math.max(altoA, altoB * relacion);
            float sb = sa * relacion;
            float wa = ra.imagen.getWidth() * sa;
            float wb = rb.imagen.getWidth() * sb;
            float hueco = cercania == 0 ? 0.03f * ANCHO
                    : -(cercania == 1 ? 0.05f : 0.2f) * Math.min(wa, wb);
            float maxAncho = 0.96f * ANCHO;
            if (wa + wb + hueco > maxAncho) {
                float k = maxAncho / (wa + wb + hueco);
                sa *= k;
                sb *= k;
                wa *= k;
                wb *= k;
                hueco *= k;
            }
            float total = wa + wb + hueco;
            float x0 = (ANCHO - total) / 2f;
            float xa = primeraIzquierda ? x0 : x0 + wb + hueco;
            float xb = primeraIzquierda ? x0 + wa + hueco : x0;

            float[] gananciaA = {1f, 1f, 1f};
            float[] gananciaB = {1f, 1f, 1f};
            if (igualarColor) {
                float[] ca = promedio(ra.imagen);
                float[] cb = promedio(rb.imagen);
                float[] cf = promedio(dest);
                float la = luz(ca);
                float lb = luz(cb);
                float meta = (la + lb) / 2f;
                if (fondoFoto != null) meta = 0.75f * meta + 0.25f * luz(cf);
                gananciaA = ganancias(ca, cf, meta);
                gananciaB = ganancias(cb, cf, meta);
            }
            // La segunda se dibuja primero: si se enciman, la primera queda por delante.
            colocar(cv, rb, xb, sb, gananciaB, sombra, pt);
            colocar(cv, ra, xa, sa, gananciaA, sombra, pt);

            int alturaA = Math.round(100f * altoA * sa / ALTO);
            int alturaB = Math.round(100f * altoB * sb / ALTO);
            Resultado r = new Resultado();
            r.imagen = dest;
            StringBuilder mas = new StringBuilder();
            mas.append(' ').append(NOMBRES_CERCANIA[cercania]).append('.');
            if (porCaras) {
                mas.append(factor == 1f ? " Las dos caras quedaron del mismo tamaño."
                        : " El tamaño se calculó a partir de las caras y de tu ajuste.");
            } else if (igualarCaras) {
                mas.append(" No pude medir bien las dos caras, así que igualé las alturas. Puedes "
                        + "corregirlo con la opción de tamaño.");
            }
            if (igualarColor) {
                mas.append(" Ajusté la luz y el color: ").append(cambioLuz("la primera", gananciaA))
                        .append(" y ").append(cambioLuz("la segunda", gananciaB)).append('.');
            }
            if (sombra) mas.append(" Cada persona tiene una sombra suave detrás.");
            r.explicacion = explicar(primeraIzquierda, alturaA, alturaB, ra, rb, fondoFoto != null)
                    + mas;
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
    private static void colocar(Canvas cv, Recorte r, float x, float escala, float[] ganancia,
            boolean sombra, Paint pt) {
        float w = r.imagen.getWidth() * escala;
        float h = r.imagen.getHeight() * escala;
        float abajo = r.tocaAbajo ? ALTO : 0.97f * ALTO;
        RectF lugar = new RectF(x, abajo - h, x + w, abajo);
        if (sombra) {
            // La silueta se achica y al agrandarla de nuevo queda difuminada.
            Bitmap chica = Bitmap.createScaledBitmap(r.imagen,
                    Math.max(1, r.imagen.getWidth() / 16), Math.max(1, r.imagen.getHeight() / 16), true);
            Bitmap silueta = chica.extractAlpha();
            Paint ps = new Paint(Paint.FILTER_BITMAP_FLAG);
            ps.setColor(Color.argb(90, 0, 0, 0));
            RectF corrida = new RectF(lugar);
            corrida.offset(0.012f * ANCHO, 0.008f * ALTO);
            cv.drawBitmap(silueta, null, corrida, ps);
            silueta.recycle();
            if (chica != r.imagen) chica.recycle();
        }
        ColorMatrix m = new ColorMatrix();
        m.setScale(ganancia[0], ganancia[1], ganancia[2], 1f);
        pt.setColorFilter(new ColorMatrixColorFilter(m));
        cv.drawBitmap(r.imagen, null, lugar, pt);
        pt.setColorFilter(null);
    }

    /** El color promedio {rojo, verde, azul} de las partes que no son transparentes. */
    private static float[] promedio(Bitmap b) {
        int w = b.getWidth();
        int h = b.getHeight();
        int paso = Math.max(1, Math.max(w, h) / 200);
        long r = 0;
        long g = 0;
        long a = 0;
        long n = 0;
        int[] fila = new int[w];
        for (int y = 0; y < h; y += paso) {
            b.getPixels(fila, 0, w, 0, y, w, 1);
            for (int x = 0; x < w; x += paso) {
                int p = fila[x];
                if ((p >>> 24) < 230) continue;
                r += (p >> 16) & 255;
                g += (p >> 8) & 255;
                a += p & 255;
                n++;
            }
        }
        if (n == 0) return new float[] {128, 128, 128};
        return new float[] {(float) r / n, (float) g / n, (float) a / n};
    }

    private static float luz(float[] c) {
        return Math.max(1f, 0.299f * c[0] + 0.587f * c[1] + 0.114f * c[2]);
    }

    /** Cuánto multiplicar cada color de una persona: cambios suaves, para no estropear la piel. */
    private static float[] ganancias(float[] persona, float[] fondo, float meta) {
        float lp = luz(persona);
        float lf = luz(fondo);
        float brillo = 1f + 0.7f * (meta / lp - 1f);
        brillo = Math.max(0.8f, Math.min(1.25f, brillo));
        float[] g = new float[3];
        for (int i = 0; i < 3; i++) {
            float tinte = 1f + 0.2f * (fondo[i] / lf - persona[i] / lp);
            g[i] = brillo * Math.max(0.9f, Math.min(1.1f, tinte));
        }
        return g;
    }

    private static String cambioLuz(String quien, float[] g) {
        float l = luz(g);
        if (l > 1.05f) return quien + " quedó un poco más clara";
        if (l < 0.95f) return quien + " quedó un poco más oscura";
        return quien + " casi no cambió";
    }

    /** Distancia entre los ojos del rostro principal, en puntos de la foto; 0 si no lo encuentra. */
    private static float medirOjos(Bitmap p) {
        Bitmap chica = null;
        Bitmap b = null;
        try {
            float f = Math.min(1f, 800f / Math.max(p.getWidth(), p.getHeight()));
            // El detector de Android pide un ancho par y colores de 16 bits.
            int w = Math.max(2, Math.round(p.getWidth() * f)) & ~1;
            int h = Math.max(2, Math.round(p.getHeight() * f));
            chica = Bitmap.createScaledBitmap(p, w, h, true);
            b = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565);
            new Canvas(b).drawBitmap(chica, 0, 0, null);
            FaceDetector.Face[] caras = new FaceDetector.Face[3];
            int n = new FaceDetector(w, h, caras.length).findFaces(b, caras);
            float mayor = 0;
            for (int i = 0; i < n; i++) {
                if (caras[i] == null || caras[i].confidence() < 0.4f) continue;
                PointF medio = new PointF();
                caras[i].getMidPoint(medio);
                mayor = Math.max(mayor, caras[i].eyesDistance());
            }
            return mayor * p.getWidth() / w;
        } catch (Exception e) {
            return 0;
        } finally {
            if (b != null) b.recycle();
            if (chica != null && chica != p) chica.recycle();
        }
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
                // Versión 2.14: se come un poco el borde para que no se vea el halo de la otra foto.
                a = Math.max(0f, Math.min(1f, (a - 0.2f) / 0.75f));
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
        r.ojos = medirOjos(p);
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
