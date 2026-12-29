package com.cafetecnologico.estudio;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Marca de agua propia sobre fotos (versión 2.17, sugerencia de Karime). La persona escribe su
 * nombre, elige letra, color y emoji, guarda la marca y la pone en una o varias fotos. Todo se
 * dibuja dentro del teléfono, con las letras y los emojis que ya trae.
 */
final class MarcaFoto {

    static final String[] LETRAS = {"gruesa y sencilla", "clásica, con remates", "manuscrita",
        "informal", "estrecha", "de máquina de escribir"};
    private static final String[] FAMILIAS = {"sans-serif", "serif", "cursive", "casual",
        "sans-serif-condensed", "monospace"};

    static final String[] COLORES = {"blanco", "negro", "amarillo", "dorado", "naranja", "rojo",
        "rosa", "morado", "azul", "verde"};
    private static final int[] TONOS = {0xFFFFFFFF, 0xFF000000, 0xFFFFEB3B, 0xFFD4AF37,
        0xFFFF9800, 0xFFE53935, 0xFFF06292, 0xFF7B1FA2, 0xFF1565C0, 0xFF2E7D32};

    static final String[] LADOS_EMOJI = {"antes del nombre", "después del nombre"};

    /** "sin emoji" y los mismos nombres que los stickers de video. */
    static final String[] EMOJIS = nombresEmojis();

    static final String[] POSICIONES = Marca.POSICIONES;
    static final String[] TAMANOS = Marca.TAMANOS;
    static final String[] OPACIDADES = Marca.OPACIDADES;
    private static final float[] PARTE = {0.07f, 0.11f, 0.17f};
    private static final int[] ALFA = {255, 165, 95};

    /** Cuántas marcas se pueden tener guardadas. */
    static final int MAXIMO = 20;

    /** El lado más largo de la foto que se guarda. */
    private static final int LADO_FOTO = 3000;

    // Cómo es la marca.
    String texto = "";
    int letra = 0;
    int color = 0;
    int emoji = 0; // 0: sin emoji
    int ladoEmoji = 0;

    // Dónde va. Se recuerda junto con la marca.
    int posicion = 8;
    int tamano = 1;
    int opacidad = 0;

    private static String[] nombresEmojis() {
        String[] n = new String[Marca.STICKERS.length + 1];
        n[0] = "sin emoji";
        System.arraycopy(Marca.STICKERS, 0, n, 1, Marca.STICKERS.length);
        return n;
    }

    MarcaFoto copia() {
        MarcaFoto m = new MarcaFoto();
        m.texto = texto;
        m.letra = letra;
        m.color = color;
        m.emoji = emoji;
        m.ladoEmoji = ladoEmoji;
        m.posicion = posicion;
        m.tamano = tamano;
        m.opacidad = opacidad;
        return m;
    }

    boolean vacia() {
        return texto.trim().isEmpty();
    }

    /** Si dos marcas se ven igual, sin contar el lugar donde van. */
    boolean igual(MarcaFoto o) {
        return texto.trim().equals(o.texto.trim()) && letra == o.letra && color == o.color
                && emoji == o.emoji && (emoji == 0 || ladoEmoji == o.ladoEmoji);
    }

    /** Cómo es la marca, con palabras. */
    String comoEs() {
        String s = texto.trim() + ", letra " + LETRAS[letra] + ", color " + COLORES[color];
        if (emoji > 0) s += ", con el emoji de " + EMOJIS[emoji] + " " + LADOS_EMOJI[ladoEmoji];
        return s;
    }

    String enPalabras() {
        return "Tu marca: " + comoEs() + ". Va " + POSICIONES[posicion] + ", en tamaño "
                + TAMANOS[tamano] + " y " + OPACIDADES[opacidad] + ".";
    }

    // ---------- Guardar las marcas ----------

    JSONObject aJson() throws Exception {
        return new JSONObject().put("texto", texto).put("letra", letra).put("color", color)
                .put("emoji", emoji).put("ladoEmoji", ladoEmoji).put("posicion", posicion)
                .put("tamano", tamano).put("opacidad", opacidad);
    }

    private static MarcaFoto deJson(JSONObject o) {
        MarcaFoto m = new MarcaFoto();
        m.texto = o.optString("texto", "");
        m.letra = dentro(o.optInt("letra", 0), LETRAS.length);
        m.color = dentro(o.optInt("color", 0), COLORES.length);
        m.emoji = dentro(o.optInt("emoji", 0), EMOJIS.length);
        m.ladoEmoji = dentro(o.optInt("ladoEmoji", 0), LADOS_EMOJI.length);
        m.posicion = dentro(o.optInt("posicion", 8), POSICIONES.length);
        m.tamano = dentro(o.optInt("tamano", 1), TAMANOS.length);
        m.opacidad = dentro(o.optInt("opacidad", 0), OPACIDADES.length);
        return m;
    }

    private static int dentro(int v, int n) {
        return v < 0 || v >= n ? 0 : v;
    }

    static List<MarcaFoto> leer(String json) {
        List<MarcaFoto> l = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(json);
            for (int i = 0; i < a.length(); i++) {
                MarcaFoto m = deJson(a.getJSONObject(i));
                if (!m.vacia()) l.add(m);
            }
        } catch (Exception ignorada) {
            // sin marcas guardadas
        }
        return l;
    }

    static String escribir(List<MarcaFoto> l) {
        JSONArray a = new JSONArray();
        try {
            for (MarcaFoto m : l) a.put(m.aJson());
        } catch (Exception ignorada) {
            // no puede fallar con textos y números
        }
        return a.toString();
    }

    // ---------- Dibujar ----------

    /** La foto, derecha y sobre fondo blanco, con la marca puesta. */
    static Bitmap poner(Context c, Uri foto, MarcaFoto m) throws Exception {
        Bitmap o = Video.cargar(c, foto, LADO_FOTO);
        double f = Math.min(1.0, 4096.0 / Math.max(o.getWidth(), o.getHeight()));
        int w = Math.max(1, (int) Math.round(o.getWidth() * f));
        int h = Math.max(1, (int) Math.round(o.getHeight() * f));
        Bitmap r = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas lienzo = new Canvas(r);
        // El JPG no tiene transparencia: sin esto, lo transparente quedaría negro.
        lienzo.drawColor(Color.WHITE);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        lienzo.drawBitmap(o, null, new android.graphics.RectF(0, 0, w, h), p);
        o.recycle();
        dibujar(lienzo, w, h, m);
        return r;
    }

    private static void dibujar(Canvas lienzo, int w, int h, MarcaFoto m) {
        int lado = Math.min(w, h);
        String nombre = m.texto.trim().replace('\n', ' ');
        String e = m.emoji == 0 ? "" : Marca.emoji(m.emoji - 1);

        Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        pt.setTypeface(Typeface.create(FAMILIAS[m.letra], Typeface.BOLD));
        Paint pe = new Paint(Paint.ANTI_ALIAS_FLAG);

        float alto = lado * PARTE[m.tamano];
        pt.setTextSize(alto);
        pe.setTextSize(alto);
        float anTexto = pt.measureText(nombre);
        float anEmoji = e.isEmpty() ? 0 : pe.measureText(e);
        float hueco = e.isEmpty() ? 0 : alto * 0.25f;
        float margen = lado * 0.04f;

        // Un nombre largo se achica hasta caber a lo ancho.
        float total = anTexto + anEmoji + hueco;
        float cabe = w - 2 * margen;
        if (total > cabe) {
            float k = cabe / total;
            alto *= k;
            pt.setTextSize(alto);
            pe.setTextSize(alto);
            anTexto = pt.measureText(nombre);
            anEmoji = e.isEmpty() ? 0 : pe.measureText(e);
            hueco *= k;
            total = anTexto + anEmoji + hueco;
        }

        Paint.FontMetrics fm = pt.getFontMetrics();
        float altoLinea = fm.descent - fm.ascent;
        float x = m.posicion % 3 == 0 ? margen
                : m.posicion % 3 == 1 ? (w - total) / 2 : w - total - margen;
        float arriba = m.posicion / 3 == 0 ? margen
                : m.posicion / 3 == 1 ? (h - altoLinea) / 2 : h - altoLinea - margen;
        float base = arriba - fm.ascent;

        pt.setColor(TONOS[m.color]);
        pt.setAlpha(ALFA[m.opacidad]);
        // Contorno suave contrario al color: la marca se lee sobre fondos claros y oscuros.
        boolean oscuro = m.color == 1 || m.color == 7 || m.color == 8 || m.color == 9;
        int sombra = oscuro ? 0xFFFFFF : 0x000000;
        pt.setShadowLayer(alto / 10f, 0, 0, (ALFA[m.opacidad] << 24) | sombra);
        pe.setAlpha(ALFA[m.opacidad]);

        float xTexto = x;
        float xEmoji = x + anTexto + hueco;
        if (!e.isEmpty() && m.ladoEmoji == 0) {
            xEmoji = x;
            xTexto = x + anEmoji + hueco;
        }
        lienzo.drawText(nombre, xTexto, base, pt);
        if (!e.isEmpty()) lienzo.drawText(e, xEmoji, base, pe);
    }
}
