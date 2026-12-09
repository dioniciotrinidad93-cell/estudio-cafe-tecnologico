package com.cafetecnologico.estudio;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Los últimos audios y videos que guardó la aplicación (versión 1.9, sugerencia de Ralbert), para
 * poder elegirlos dentro de cualquier herramienta sin buscarlos en las carpetas. Solo se anota la
 * dirección y el nombre del archivo; si el archivo se borra, deja de aparecer.
 */
final class Recientes {

    private Recientes() {}

    private static final String PREFS = "recientes";
    private static final String CLAVE = "lista";
    private static final int MAXIMO = 20;

    static final class Pieza {
        Uri uri;
        String nombre = "";
        boolean video;
        long cuando;
    }

    /** Anota un archivo recién guardado. Si algo falla, no pasa nada: es un extra. */
    static void anotar(Context c, Uri uri, String nombre, boolean video) {
        try {
            SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray viejo = new JSONArray(sp.getString(CLAVE, "[]"));
            JSONArray nuevo = new JSONArray();
            JSONObject o = new JSONObject();
            o.put("uri", uri.toString());
            o.put("nombre", nombre);
            o.put("video", video);
            o.put("cuando", System.currentTimeMillis());
            nuevo.put(o);
            for (int i = 0; i < viejo.length() && nuevo.length() < MAXIMO; i++) {
                JSONObject v = viejo.getJSONObject(i);
                if (!uri.toString().equals(v.optString("uri"))) nuevo.put(v);
            }
            sp.edit().putString(CLAVE, nuevo.toString()).apply();
        } catch (Throwable ignorada) {
            // la lista de recientes es un extra
        }
    }

    private static boolean existe(Context c, Uri u) {
        try (Cursor q = c.getContentResolver().query(u, new String[] {"_display_name"}, null, null,
                null)) {
            return q != null && q.moveToFirst();
        } catch (Throwable e) {
            return false;
        }
    }

    /** Los archivos recientes del tipo pedido que todavía existen, del más nuevo al más antiguo. */
    static List<Pieza> lista(Context c, boolean video) {
        List<Pieza> r = new ArrayList<>();
        try {
            SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray a = new JSONArray(sp.getString(CLAVE, "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                if (o.optBoolean("video") != video) continue;
                Pieza p = new Pieza();
                p.uri = Uri.parse(o.getString("uri"));
                p.nombre = o.optString("nombre", "Archivo");
                p.video = video;
                p.cuando = o.optLong("cuando", 0);
                if (existe(c, p.uri)) r.add(p);
            }
        } catch (Throwable ignorada) {
            // sin lista
        }
        return r;
    }

    /** Hace cuánto se guardó, dicho con palabras. */
    static String hace(long cuando) {
        long s = Math.max(0, (System.currentTimeMillis() - cuando) / 1000);
        if (s < 90) return "hace un momento";
        long m = s / 60;
        if (m < 60) return "hace " + m + " minutos";
        long h = m / 60;
        if (h < 24) return "hace " + h + (h == 1 ? " hora" : " horas");
        long d = h / 24;
        return "hace " + d + (d == 1 ? " día" : " días");
    }
}
