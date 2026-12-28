package com.cafetecnologico.estudio;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Lee las imágenes (y desde la versión 2.14 los videos) de una carpeta elegida con el selector de
 * carpetas del teléfono (versión 1.2,
 * idea inspirada en Alexander Martínez, de Colombia). Solo mira la carpeta elegida, no las
 * subcarpetas, y devuelve las imágenes ordenadas por nombre, con los números en su orden natural
 * (IMG_2 antes que IMG_10).
 */
final class Carpeta {

    private Carpeta() {}

    /** Máximo de imágenes que se toman de una carpeta. */
    static final int MAX_IMAGENES = 300;

    /** Máximo de videos que se toman de una carpeta (versión 2.14). */
    static final int MAX_VIDEOS = 60;

    static final class Resultado {
        final List<Uri> archivos = new ArrayList<>();
        String nombre = "";
        int subcarpetas = 0;
        int total = 0; // archivos que tiene la carpeta, aunque solo se tomen las primeras
        boolean recortado = false;
    }

    private static final class Entrada {
        String nombre;
        Uri uri;
    }

    private static boolean esImagen(String mime, String nombre) {
        if (mime != null && mime.startsWith("image/")) return !mime.contains("svg");
        String n = nombre == null ? "" : nombre.toLowerCase(Locale.ROOT);
        if (mime == null || mime.isEmpty() || "application/octet-stream".equals(mime)) {
            return n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png")
                    || n.endsWith(".webp") || n.endsWith(".heic") || n.endsWith(".heif")
                    || n.endsWith(".bmp") || n.endsWith(".gif");
        }
        return false;
    }

    private static boolean esVideo(String mime, String nombre) {
        if (mime != null && mime.startsWith("video/")) return true;
        String n = nombre == null ? "" : nombre.toLowerCase(Locale.ROOT);
        if (mime == null || mime.isEmpty() || "application/octet-stream".equals(mime)) {
            return n.endsWith(".mp4") || n.endsWith(".m4v") || n.endsWith(".mov")
                    || n.endsWith(".3gp") || n.endsWith(".mkv") || n.endsWith(".webm");
        }
        return false;
    }

    /**
     * Busca las imágenes (o los videos) de la carpeta. cancelar[0] en verdadero detiene la búsqueda.
     */
    static Resultado leer(Context c, Uri arbol, boolean videos, boolean[] cancelar) throws Exception {
        Resultado r = new Resultado();
        String raiz = DocumentsContract.getTreeDocumentId(arbol);
        r.nombre = nombreDe(c, DocumentsContract.buildDocumentUriUsingTree(arbol, raiz));
        Uri hijos = DocumentsContract.buildChildDocumentsUriUsingTree(arbol, raiz);
        List<Entrada> lista = new ArrayList<>();
        String[] cols = {DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE};
        try (Cursor q = c.getContentResolver().query(hijos, cols, null, null, null)) {
            if (q == null) throw new Exception("No pude leer esa carpeta.");
            while (q.moveToNext()) {
                if (cancelar != null && cancelar[0]) return r;
                String id = q.getString(0);
                String nombre = q.getString(1);
                String mime = q.getString(2);
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    r.subcarpetas++;
                } else if (videos ? esVideo(mime, nombre) : esImagen(mime, nombre)) {
                    Entrada e = new Entrada();
                    e.nombre = nombre == null ? "" : nombre;
                    e.uri = DocumentsContract.buildDocumentUriUsingTree(arbol, id);
                    lista.add(e);
                }
            }
        }
        Collections.sort(lista, new Comparator<Entrada>() {
            @Override
            public int compare(Entrada a, Entrada b) {
                return natural(a.nombre, b.nombre);
            }
        });
        r.total = lista.size();
        for (Entrada e : lista) {
            if (r.archivos.size() >= (videos ? MAX_VIDEOS : MAX_IMAGENES)) {
                r.recortado = true;
                break;
            }
            r.archivos.add(e.uri);
        }
        return r;
    }

    /** Máximo de audios que se toman de una carpeta (versión 2.16). */
    static final int MAX_AUDIOS = 100;

    /** Los audios de la carpeta elegida, en orden de nombre. */
    static Resultado leerAudios(Context c, Uri arbol) throws Exception {
        Resultado r = new Resultado();
        String raiz = DocumentsContract.getTreeDocumentId(arbol);
        r.nombre = nombreDe(c, DocumentsContract.buildDocumentUriUsingTree(arbol, raiz));
        List<Entrada> lista = new ArrayList<>();
        String[] cols = {DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE};
        try (Cursor q = c.getContentResolver().query(
                DocumentsContract.buildChildDocumentsUriUsingTree(arbol, raiz), cols, null, null,
                null)) {
            if (q == null) throw new Exception("No pude leer esa carpeta.");
            while (q.moveToNext()) {
                String nombre = q.getString(1) == null ? "" : q.getString(1);
                String mime = q.getString(2);
                String n = nombre.toLowerCase(Locale.ROOT);
                if ((mime != null && mime.startsWith("audio/")) || n.endsWith(".mp3")
                        || n.endsWith(".m4a") || n.endsWith(".wav") || n.endsWith(".ogg")
                        || n.endsWith(".opus") || n.endsWith(".aac") || n.endsWith(".flac")) {
                    Entrada e = new Entrada();
                    e.nombre = nombre;
                    e.uri = DocumentsContract.buildDocumentUriUsingTree(arbol, q.getString(0));
                    lista.add(e);
                }
            }
        }
        Collections.sort(lista, (a, b) -> natural(a.nombre, b.nombre));
        r.total = lista.size();
        r.recortado = lista.size() > MAX_AUDIOS;
        for (int i = 0; i < Math.min(lista.size(), MAX_AUDIOS); i++) r.archivos.add(lista.get(i).uri);
        return r;
    }

    private static String nombreDe(Context c, Uri doc) {
        try (Cursor q = c.getContentResolver().query(doc,
                new String[] {DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
            if (q != null && q.moveToFirst()) {
                String n = q.getString(0);
                if (n != null) return n;
            }
        } catch (Exception ignorada) {
            // se sigue sin nombre
        }
        return "";
    }

    /** Compara nombres sin distinguir mayúsculas y tratando los números como números. */
    static int natural(String a, String b) {
        String x = a.toLowerCase(Locale.ROOT);
        String y = b.toLowerCase(Locale.ROOT);
        int i = 0;
        int j = 0;
        while (i < x.length() && j < y.length()) {
            char cx = x.charAt(i);
            char cy = y.charAt(j);
            if (Character.isDigit(cx) && Character.isDigit(cy)) {
                int i2 = i;
                while (i2 < x.length() && Character.isDigit(x.charAt(i2))) i2++;
                int j2 = j;
                while (j2 < y.length() && Character.isDigit(y.charAt(j2))) j2++;
                String nx = x.substring(i, i2).replaceFirst("^0+(?=.)", "");
                String ny = y.substring(j, j2).replaceFirst("^0+(?=.)", "");
                if (nx.length() != ny.length()) return nx.length() - ny.length();
                int d = nx.compareTo(ny);
                if (d != 0) return d;
                i = i2;
                j = j2;
            } else {
                if (cx != cy) return cx - cy;
                i++;
                j++;
            }
        }
        return (x.length() - i) - (y.length() - j);
    }
}
