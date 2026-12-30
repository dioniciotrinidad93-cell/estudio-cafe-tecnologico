package com.cafetecnologico.estudio;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.net.Uri;

/**
 * Stickers y marca de agua sobre un video (versión 2.15, sugerencia de Ralbert, de Colombia). Los
 * stickers son los emojis del teléfono, así que no añaden peso a la aplicación.
 */
final class Marca {

    static final String[] TIPOS = {"un sticker", "un texto como marca de agua",
        "una imagen propia, por ejemplo tu logo"};
    static final String[] STICKERS = {"corazón rojo", "estrella", "carita feliz", "carita que ríe",
        "aplausos", "pulgar arriba", "fuego", "café", "micrófono", "notas musicales",
        "fiesta", "regalo", "flor", "sol", "campana", "flecha hacia abajo"};
    private static final String[] EMOJIS = {"❤️", "⭐", "😊", "😂", "👏", "👍", "🔥", "☕", "🎤",
        "🎶", "🎉", "🎁", "🌹", "☀️", "🔔", "⬇️"};
    static final String[] POSICIONES = {"arriba a la izquierda", "arriba en el centro",
        "arriba a la derecha", "en medio a la izquierda", "en el centro", "en medio a la derecha",
        "abajo a la izquierda", "abajo en el centro", "abajo a la derecha"};
    static final String[] TAMANOS = {"pequeño", "mediano", "grande"};
    static final String[] OPACIDADES = {"sólido", "medio transparente", "muy suave"};
    private static final float[] PARTE = {0.14f, 0.24f, 0.40f};
    private static final int[] ALFA = {255, 165, 95};

    int tipo = 0;
    int sticker = 0;
    String texto = "";
    Uri imagen;
    String imagenNombre = "";
    int posicion = 8;
    int tamano = 0;
    int opacidad = 0;

    /** El emoji de un sticker, para usarlo también en la marca de agua de fotos (versión 2.17). */
    static String emoji(int i) {
        return EMOJIS[i];
    }

    /** En la marca dinámica: la primera vez en el lugar elegido y después recorre las esquinas. */
    static int lugarDeAparicion(int elegido, int vez) {
        int[] orden = new int[5];
        int n = 0;
        orden[n++] = elegido;
        for (int esquina : new int[] {0, 8, 2, 6}) {
            if (esquina != elegido) orden[n++] = esquina;
        }
        return orden[vez % n];
    }

    Marca copia() {
        Marca m = new Marca();
        m.tipo = tipo;
        m.sticker = sticker;
        m.texto = texto;
        m.imagen = imagen;
        m.imagenNombre = imagenNombre;
        m.posicion = posicion;
        m.tamano = tamano;
        m.opacidad = opacidad;
        return m;
    }

    /** Qué falta para poder ponerla, o null si está completa. */
    String falta() {
        if (tipo == 1 && texto.trim().isEmpty()) return "Escribe el texto de la marca de agua.";
        if (tipo == 2 && imagen == null) return "Elige primero la imagen.";
        return null;
    }

    String enPalabras() {
        String que = tipo == 0 ? "El sticker de " + STICKERS[sticker]
                : tipo == 1 ? "El texto " + texto.trim() : "La imagen " + imagenNombre;
        return que + " va " + POSICIONES[posicion] + ", en tamaño " + TAMANOS[tamano] + " y "
                + OPACIDADES[opacidad] + ".";
    }

    /** Un cuadro transparente de ancho w y alto h, como se ve el video, con la marca puesta. */
    Bitmap capa(Context c, int w, int h) throws Exception {
        Bitmap dibujo = dibujo(c, Math.min(w, h));
        float lado = Math.min(w, h) * PARTE[tamano];
        // Un texto se mide por su alto; un sticker o una imagen, por su lado mayor.
        float escala = tipo == 1
                ? Math.min(lado * 0.45f / dibujo.getHeight(), w * 0.9f / dibujo.getWidth())
                : lado / Math.max(dibujo.getWidth(), dibujo.getHeight());
        float an = dibujo.getWidth() * escala;
        float al = dibujo.getHeight() * escala;
        float margen = Math.min(w, h) * 0.04f;
        float x = posicion % 3 == 0 ? margen : posicion % 3 == 1 ? (w - an) / 2 : w - an - margen;
        float y = posicion / 3 == 0 ? margen : posicion / 3 == 1 ? (h - al) / 2 : h - al - margen;
        Bitmap r = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        p.setAlpha(ALFA[opacidad]);
        new Canvas(r).drawBitmap(dibujo, null, new RectF(x, y, x + an, y + al), p);
        dibujo.recycle();
        return r;
    }

    private Bitmap dibujo(Context c, int lado) throws Exception {
        if (tipo == 2) {
            Bitmap b = null;
            try (java.io.InputStream in = c.getContentResolver().openInputStream(imagen)) {
                android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                android.graphics.BitmapFactory.decodeStream(in, null, o);
                int menos = 1;
                while (Math.max(o.outWidth, o.outHeight) / menos > 1600) menos *= 2;
                o = new android.graphics.BitmapFactory.Options();
                o.inSampleSize = menos;
                try (java.io.InputStream otra = c.getContentResolver().openInputStream(imagen)) {
                    b = android.graphics.BitmapFactory.decodeStream(otra, null, o);
                }
            }
            if (b == null) throw new Exception("No pude leer esa imagen. Elige otra.");
            return b;
        }
        String s = tipo == 0 ? EMOJIS[sticker] : texto.trim();
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(Math.max(64, lado / 4f));
        p.setColor(0xFFFFFFFF);
        p.setFakeBoldText(true);
        // Sombra oscura: el texto blanco se lee también sobre fondos claros.
        if (tipo == 1) p.setShadowLayer(p.getTextSize() / 12f, 0, 0, 0xFF000000);
        Rect m = new Rect();
        p.getTextBounds(s, 0, s.length(), m);
        int borde = Math.round(p.getTextSize() / 8f);
        Bitmap b = Bitmap.createBitmap(Math.max(1, m.width() + 2 * borde),
                Math.max(1, m.height() + 2 * borde), Bitmap.Config.ARGB_8888);
        new Canvas(b).drawText(s, borde - m.left, borde - m.top, p);
        return b;
    }
}
