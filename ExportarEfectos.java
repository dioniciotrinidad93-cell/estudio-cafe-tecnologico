package com.cafetecnologico.estudio;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Exporta efectos de Mis efectos a un archivo ZIP (versión 2.4). Cada efecto va como WAV con su
 * mismo nombre, así se puede abrir en cualquier aplicación o volver a agregar en Mis efectos.
 */
final class ExportarEfectos {

    private ExportarEfectos() {}

    /** Arma el ZIP en un archivo de trabajo. */
    static void comprimir(List<File> efectos, File destino, File temporal, Audio.Progreso prog,
            Audio.Cancelado can) throws Exception {
        byte[] buf = new byte[1 << 16];
        try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(destino))) {
            int hechos = 0;
            for (File pcm : efectos) {
                if (can != null && can.si()) throw new Audio.Cancelacion();
                String nombre = pcm.getName();
                if (nombre.endsWith(".pcm")) nombre = nombre.substring(0, nombre.length() - 4);
                temporal.delete();
                Audio.pcmAWav(pcm, temporal, null, can);
                zip.putNextEntry(new ZipEntry(nombre + ".wav"));
                try (InputStream in = new FileInputStream(temporal)) {
                    int n;
                    while ((n = in.read(buf)) > 0) zip.write(buf, 0, n);
                }
                zip.closeEntry();
                hechos++;
                if (prog != null) prog.porcentaje(hechos * 95 / efectos.size());
            }
        } finally {
            temporal.delete();
        }
    }

    /** Copia el ZIP a la carpeta Descargas y devuelve su dirección. */
    static Uri guardar(Context c, File origen, String nombre) throws Exception {
        ContentResolver cr = c.getContentResolver();
        ContentValues v = new ContentValues();
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, nombre);
        v.put(MediaStore.MediaColumns.MIME_TYPE, "application/zip");
        v.put(MediaStore.MediaColumns.RELATIVE_PATH,
                Environment.DIRECTORY_DOWNLOADS + "/" + Audio.CARPETA);
        v.put(MediaStore.MediaColumns.IS_PENDING, 1);
        Uri uri = cr.insert(MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), v);
        if (uri == null) {
            throw new Exception("No pude crear el archivo en el almacenamiento del teléfono.");
        }
        try {
            OutputStream os = cr.openOutputStream(uri);
            if (os == null) throw new Exception("No pude abrir el archivo para guardarlo.");
            try (InputStream in = new FileInputStream(origen); OutputStream o = os) {
                byte[] buf = new byte[1 << 16];
                int n;
                while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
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
