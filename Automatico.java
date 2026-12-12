package com.cafetecnologico.estudio;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Lo automático con Gemini (versión 2.2): los subtítulos de un video y la sincronización de las
 * fotos con el audio. Gemini solo propone; la persona revisa escuchando antes de guardar.
 */
final class Automatico {

    private Automatico() {}

    /** El video más largo que se subtitula. */
    static final int MAX_SEG_SUBTITULOS = 30 * 60;
    /** Partes cortas: los momentos salen más exactos que con audios largos. */
    private static final int PARTE_SEG = 180;
    /** Lo más largo de un subtítulo en pantalla, en letras. */
    static final int MAX_LETRAS = 80;
    /** El audio más largo para sincronizar fotos, y cuántas fotos como máximo. */
    static final int MAX_SEG_SINCRONIA = 15 * 60;
    static final int MAX_FOTOS = 30;

    /** Una frase y el tramo en que se dice, en milisegundos. */
    static final class Frase {
        long ini;
        long fin;
        String texto;

        Frase(long ini, long fin, String texto) {
            this.ini = ini;
            this.fin = fin;
            this.texto = texto;
        }
    }

    // ---------- Subtítulos ----------

    static ArrayList<Frase> subtitular(File pcm44, File mono, String clave, int idioma,
            Audio.Progreso prog, Audio.Cancelado can, Consumer<String> aviso) throws Exception {
        Transcribir.aMono16k(pcm44, mono, v -> prog.porcentaje(v / 10), can);
        long total = mono.length() / 2;
        if (total < Transcribir.HZ / 2) throw new Exception("El sonido es demasiado corto.");
        boolean aac = Transcribir.probarAac();
        long[] lim = Transcribir.cortes(mono, total, PARTE_SEG);
        int m = lim.length - 1;
        String[] modelos = Gemini.orden(clave, false);
        ArrayList<Frase> todas = new ArrayList<>();
        for (int i = 0; i < m; i++) {
            if (can != null && can.si()) throw new Audio.Cancelacion();
            short[] datos = leer(mono, lim[i], lim[i + 1]);
            byte[] bytes = aac ? Transcribir.codificarAac(datos) : Transcribir.aWav(datos);
            double dur = (lim[i + 1] - lim[i]) / (double) Transcribir.HZ;
            JSONArray partes = new JSONArray();
            partes.put(Gemini.texto(pedidoSubtitulos(idioma, dur)));
            partes.put(Gemini.datos(aac ? "audio/aac" : "audio/wav", bytes));
            String r = Gemini.generarContenidos(clave, modelos,
                    new JSONArray().put(Gemini.turno("user", partes)), 240, can, aviso);
            long base = lim[i] * 1000 / Transcribir.HZ;
            for (Frase f : leerFrases(r, Math.round(dur * 1000))) {
                todas.add(new Frase(base + f.ini, base + f.fin, f.texto));
            }
            prog.porcentaje(10 + (i + 1) * 90 / m);
        }
        ArrayList<Frase> listas = ordenar(todas, total * 1000 / Transcribir.HZ);
        if (listas.isEmpty()) {
            throw new Exception("Gemini no encontró palabras en el sonido de este video.");
        }
        return listas;
    }

    private static String pedidoSubtitulos(int idioma, double dur) {
        String lengua = idioma <= 0 ? "en el idioma en que se habla"
                : "en " + Transcribir.IDIOMAS[idioma].toLowerCase(Locale.ROOT);
        return "Haz los subtítulos de este audio, " + lengua + ". El audio dura "
                + String.format(Locale.US, "%.1f", dur) + " segundos. Responde solo con un arreglo "
                + "JSON, sin texto alrededor, con un objeto por subtítulo: {\"inicio\":segundos,"
                + "\"fin\":segundos,\"texto\":\"lo que se dice\"}. Los tiempos son números en segundos "
                + "con un decimal, contados desde el principio de este audio, y deben coincidir con el "
                + "momento en que se oyen las palabras. Cada subtítulo es corto, de no más de "
                + MAX_LETRAS + " letras, y corta en una pausa o al final de una frase. No resumas, no "
                + "inventes y no escribas subtítulos para la música ni para los silencios. Si no hay "
                + "voz, responde [].";
    }

    /** Quita lo que Gemini pueda poner alrededor del arreglo JSON. */
    static String soloArreglo(String r) {
        int a = r.indexOf('[');
        int b = r.lastIndexOf(']');
        return a >= 0 && b > a ? r.substring(a, b + 1) : "";
    }

    /** Segundos escritos como número, como 1:05.5 o como 01:02:03. Devuelve -1 si no se entiende. */
    static double segundos(String s) {
        if (s == null) return -1;
        String[] p = s.trim().replace(',', '.').split(":");
        if (p.length > 3) return -1;
        double t = 0;
        try {
            for (String x : p) t = t * 60 + Double.parseDouble(x.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
        return t >= 0 && !Double.isNaN(t) && !Double.isInfinite(t) ? t : -1;
    }

    private static ArrayList<Frase> leerFrases(String r, long durMs) throws Exception {
        String j = soloArreglo(r);
        JSONArray a;
        try {
            a = new JSONArray(j);
        } catch (Exception e) {
            throw new Exception("Gemini respondió de una forma que no pude leer. Inténtalo de nuevo.");
        }
        ArrayList<Frase> l = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            double ini = segundos(o.optString("inicio", ""));
            double fin = segundos(o.optString("fin", ""));
            String t = o.optString("texto", "").trim();
            if (ini < 0 || t.isEmpty() || ini * 1000 >= durMs) continue;
            long i0 = Math.round(ini * 1000);
            long f0 = fin > ini ? Math.min(durMs, Math.round(fin * 1000)) : Math.min(durMs, i0 + 2000);
            l.add(new Frase(i0, f0, t));
        }
        return l;
    }

    /** Corta un texto largo en trozos de no más de max letras, sin partir palabras. */
    static List<String> trozos(String t, int max) {
        ArrayList<String> r = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        for (String palabra : t.trim().split("\\s+")) {
            if (actual.length() > 0 && actual.length() + 1 + palabra.length() > max) {
                r.add(actual.toString());
                actual.setLength(0);
            }
            if (actual.length() > 0) actual.append(' ');
            actual.append(palabra);
        }
        if (actual.length() > 0) r.add(actual.toString());
        return r;
    }

    /** Ordena, parte las frases largas y evita que dos subtítulos se pisen. */
    static ArrayList<Frase> ordenar(List<Frase> entrada, long totalMs) {
        ArrayList<Frase> l = new ArrayList<>();
        for (Frase f : entrada) {
            List<String> p = trozos(f.texto, MAX_LETRAS);
            int letras = 0;
            for (String s : p) letras += s.length();
            long desde = f.ini;
            int hechas = 0;
            for (String s : p) {
                hechas += s.length();
                long hasta = f.ini + (f.fin - f.ini) * hechas / Math.max(1, letras);
                l.add(new Frase(desde, hasta, s));
                desde = hasta;
            }
        }
        Collections.sort(l, (a, b) -> Long.compare(a.ini, b.ini));
        ArrayList<Frase> r = new ArrayList<>();
        for (int i = 0; i < l.size(); i++) {
            Frase f = l.get(i);
            Frase antes = r.isEmpty() ? null : r.get(r.size() - 1);
            long ini = Math.max(0, f.ini);
            if (antes != null) ini = Math.max(ini, antes.ini + 400);
            long fin = Math.max(f.fin, ini + 700);
            if (i + 1 < l.size()) fin = Math.min(fin, Math.max(l.get(i + 1).ini, ini + 400));
            fin = Math.min(fin, totalMs);
            if (fin - ini < 100) continue;
            if (antes != null && antes.fin > ini) antes.fin = ini;
            r.add(new Frase(ini, fin, f.texto));
        }
        return r;
    }

    private static short[] leer(File mono, long ini, long fin) throws Exception {
        int n = (int) (fin - ini);
        byte[] b = new byte[n * 2];
        try (RandomAccessFile raf = new RandomAccessFile(mono, "r")) {
            raf.seek(ini * 2);
            raf.readFully(b);
        }
        short[] r = new short[n];
        for (int i = 0; i < n; i++) r[i] = (short) ((b[2 * i] & 0xFF) | (b[2 * i + 1] << 8));
        return r;
    }

    // ---------- Sincronizar fotos ----------

    /** Lo que propone Gemini: en qué segundo empieza cada foto desde la segunda, y por qué. */
    static final class Propuesta {
        final ArrayList<Double> cambios = new ArrayList<>();
        final ArrayList<String> motivos = new ArrayList<>();
    }

    static Propuesta sincronizar(Context c, File pcm44, File mono, List<Video.Imagen> fotos,
            double totalSeg, String clave, Audio.Progreso prog, Audio.Cancelado can,
            Consumer<String> aviso) throws Exception {
        int n = fotos.size();
        Transcribir.aMono16k(pcm44, mono, v -> prog.porcentaje(v / 5), can);
        short[] datos = leer(mono, 0, mono.length() / 2);
        boolean aac = Transcribir.probarAac();
        if (!aac && totalSeg > Transcribir.PARTE_WAV_SEG) {
            throw new Exception("Este teléfono no puede comprimir un audio tan largo para enviarlo. "
                    + "Sincroniza escuchando.");
        }
        byte[] audio = aac ? Transcribir.codificarAac(datos) : Transcribir.aWav(datos);
        JSONArray partes = new JSONArray();
        partes.put(Gemini.texto("Voy a hacer un video con este audio y " + n + " fotos, que se ven "
                + "en el orden en que te las doy, sin repetir ni saltar ninguna. Decide en qué "
                + "segundo del audio debe empezar cada foto desde la segunda, según lo que se dice o "
                + "se oye y lo que muestra cada foto. La foto 1 empieza en 0. El audio dura "
                + String.format(Locale.US, "%.1f", totalSeg) + " segundos. Responde solo con un "
                + "objeto JSON, sin texto alrededor: {\"cambios\":[{\"segundo\":número,\"motivo\":"
                + "\"frase corta en español que dice qué se oye ahí y qué muestra la foto\"}]}. Deben "
                + "ser exactamente " + (n - 1) + " cambios, en orden creciente. Si lo que se oye no "
                + "tiene relación con las fotos, repártelas en pausas naturales y dilo en el motivo."));
        partes.put(Gemini.datos(aac ? "audio/aac" : "audio/wav", audio));
        for (int i = 0; i < n; i++) {
            if (can != null && can.si()) throw new Audio.Cancelacion();
            partes.put(Gemini.texto("Foto " + (i + 1) + ":"));
            partes.put(Gemini.datos("image/jpeg", Video.jpeg(c, fotos.get(i).uri, 640)));
            prog.porcentaje(20 + (i + 1) * 20 / n);
        }
        String r = Gemini.generarContenidos(clave, Gemini.orden(clave, false),
                new JSONArray().put(Gemini.turno("user", partes)), 240, can, aviso);
        Propuesta p = new Propuesta();
        try {
            int a = r.indexOf('{');
            int b = r.lastIndexOf('}');
            JSONArray l = new JSONObject(r.substring(a, b + 1)).getJSONArray("cambios");
            for (int i = 0; i < l.length(); i++) {
                JSONObject o = l.getJSONObject(i);
                p.cambios.add(segundos(o.optString("segundo", "")));
                p.motivos.add(o.optString("motivo", "").trim());
            }
        } catch (Exception e) {
            throw new Exception("Gemini respondió de una forma que no pude leer. Inténtalo de nuevo.");
        }
        if (p.cambios.size() != n - 1 || !acomodar(p.cambios, totalSeg)) {
            throw new Exception("Gemini no dio un momento válido para cada foto. Inténtalo de nuevo "
                    + "o sincroniza escuchando.");
        }
        prog.porcentaje(100);
        return p;
    }

    /**
     * Deja los cambios en orden, con al menos medio segundo entre ellos y antes del final. Devuelve
     * falso si algún momento no sirve o si no caben.
     */
    static boolean acomodar(List<Double> cambios, double total) {
        int k = cambios.size();
        if ((k + 1) * 0.5 > total) return false;
        double antes = 0;
        for (int i = 0; i < k; i++) {
            double v = cambios.get(i);
            if (v < 0 || v >= total) return false;
            double maximo = total - 0.5 * (k - i);
            v = Math.min(maximo, Math.max(antes + 0.5, Math.round(v * 100) / 100.0));
            cambios.set(i, v);
            antes = v;
        }
        return true;
    }
}
