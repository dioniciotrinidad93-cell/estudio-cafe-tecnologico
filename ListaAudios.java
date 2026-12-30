package com.cafetecnologico.estudio;

import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;

import java.util.ArrayList;
import java.util.List;

/**
 * Lee la lista de los audios del teléfono (versión 1.3, sugerencia de Castañeda Music), con su
 * carpeta y su duración, del más reciente al más antiguo. Desde la versión 2.4 también lee la lista
 * de videos.
 */
final class ListaAudios {

    private ListaAudios() {}

    static final class Pieza {
        Uri uri;
        String nombre = "";
        String carpeta = "";
        long durMs;
        long fecha; // cuándo llegó al teléfono, en milisegundos
    }

    static List<Pieza> leer(Context c, boolean video) throws Exception {
        List<Pieza> r = new ArrayList<>();
        Uri base = video ? MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                : MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL);
        String[] cols = {MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.RELATIVE_PATH, "duration",
            MediaStore.MediaColumns.DATE_ADDED};
        try (Cursor q = c.getContentResolver().query(base, cols, null, null,
                MediaStore.MediaColumns.DATE_ADDED + " DESC")) {
            if (q == null) throw new Exception("No pude leer la lista de archivos del teléfono.");
            while (q.moveToNext()) {
                Pieza p = new Pieza();
                p.uri = ContentUris.withAppendedId(base, q.getLong(0));
                String n = q.getString(1);
                p.nombre = n == null || n.isEmpty() ? (video ? "Video sin nombre" : "Audio sin nombre") : n;
                String ruta = q.getString(2);
                if (ruta != null) {
                    while (ruta.endsWith("/")) ruta = ruta.substring(0, ruta.length() - 1);
                    p.carpeta = ruta;
                }
                if (p.carpeta.isEmpty()) p.carpeta = "Carpeta principal";
                p.durMs = q.getLong(3);
                p.fecha = q.getLong(4) * 1000;
                r.add(p);
            }
        }
        return r;
    }

    /** Las imágenes del teléfono, de la más reciente a la más antigua (versión 2.18). */
    static List<Pieza> imagenes(Context c) throws Exception {
        List<Pieza> r = new ArrayList<>();
        Uri base = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL);
        String[] cols = {MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.DATE_ADDED};
        try (Cursor q = c.getContentResolver().query(base, cols, null, null,
                MediaStore.MediaColumns.DATE_ADDED + " DESC")) {
            if (q == null) throw new Exception("No pude leer la lista de imágenes del teléfono.");
            while (q.moveToNext()) {
                Pieza p = new Pieza();
                p.uri = ContentUris.withAppendedId(base, q.getLong(0));
                String n = q.getString(1);
                p.nombre = n == null || n.isEmpty() ? "Imagen sin nombre" : n;
                p.fecha = q.getLong(2) * 1000;
                r.add(p);
            }
        }
        return r;
    }
}
