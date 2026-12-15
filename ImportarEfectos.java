package com.cafetecnologico.estudio;

import android.content.Context;
import android.net.Uri;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Importa efectos de sonido a Mis efectos desde un archivo ZIP (versión 2.5). Sirve para el ZIP que
 * crea Exportar mis efectos, pero también para cualquier ZIP con audios sueltos o dentro de
 * carpetas. Cada audio se guarda con el nombre de su archivo, sin la extensión; si ya existe un
 * efecto con ese nombre, el nuevo lleva un número. Del ZIP solo se toma el nombre del archivo,
 * nunca su ruta, así que nada puede escribirse fuera de Mis efectos.
 */
final class ImportarEfectos {

    private ImportarEfectos() {}

    /** Lo que pasó al importar, para contárselo a la persona. */
    static final class Resultado {
        int guardados;
        /** Archivos del ZIP que no son de audio y se dejaron sin leer. */
        int omitidos;
        boolean truncado;
        final List<String> largos = new ArrayList<>();
        final List<String> fallas = new ArrayList<>();
    }

    private static final int MAX_ARCHIVOS = 300;
    private static final long MAX_ARCHIVO = 40L * 1024 * 1024;
    private static final long MAX_TOTAL = 400L * 1024 * 1024;
    private static final String[] EXTENSIONES = {"wav", "mp3", "m4a", "aac", "ogg", "oga", "opus",
        "flac", "amr", "3gp"};

    private static boolean esAudio(String nombre) {
        int p = nombre.lastIndexOf('.');
        if (p < 0) return false;
        String e = nombre.substring(p + 1).toLowerCase(Locale.ROOT);
        for (String x : EXTENSIONES) {
            if (x.equals(e)) return true;
        }
        return false;
    }

    /** El nombre del efecto: el del archivo, sin carpetas ni extensión y sin signos que dan problemas. */
    private static String nombreEfecto(String ruta) {
        String n = ruta.replace('\\', '/');
        n = n.substring(n.lastIndexOf('/') + 1);
        int p = n.lastIndexOf('.');
        if (p > 0) n = n.substring(0, p);
        n = n.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "-").trim();
        while (n.startsWith(".")) n = n.substring(1).trim();
        if (n.length() > 80) n = n.substring(0, 80).trim();
        return n.isEmpty() ? "Efecto" : n;
    }

    private static File destinoLibre(File carpeta, String base) {
        File d = new File(carpeta, base + ".pcm");
        int n = 2;
        while (d.exists()) d = new File(carpeta, base + " " + (n++) + ".pcm");
        return d;
    }

    /**
     * Lee el ZIP y guarda sus audios en la carpeta de Mis efectos, como PCM de trabajo. Los que duran
     * más de maxMarcos no se guardan. copiaZip y temporal son archivos de trabajo que se borran al
     * terminar. Se llama desde un hilo de fondo.
     */
    static Resultado importar(Context c, Uri zip, File carpeta, File copiaZip, File temporal,
            long maxMarcos, Audio.Progreso prog, Audio.Cancelado can) throws Exception {
        Resultado r = new Resultado();
        try {
            InputStream raw = c.getContentResolver().openInputStream(zip);
            if (raw == null) throw new Exception("No pude abrir el archivo ZIP.");
            byte[] buf = new byte[1 << 16];
            try (InputStream in = new BufferedInputStream(raw);
                    OutputStream os = new FileOutputStream(copiaZip)) {
                int n;
                while ((n = in.read(buf)) > 0) {
                    if (can != null && can.si()) throw new Audio.Cancelacion();
                    os.write(buf, 0, n);
                }
            }
            ZipFile z;
            try {
                z = new ZipFile(copiaZip);
            } catch (Exception e) {
                throw new Exception("Este archivo no parece un ZIP, o está dañado.");
            }
            try (ZipFile zf = z) {
                List<ZipEntry> audios = new ArrayList<>();
                for (ZipEntry e : Collections.list(zf.entries())) {
                    if (e.isDirectory()) continue;
                    String ruta = e.getName().replace('\\', '/');
                    String archivo = ruta.substring(ruta.lastIndexOf('/') + 1);
                    if (ruta.startsWith("__MACOSX/") || archivo.startsWith(".") || !esAudio(archivo)) {
                        r.omitidos++;
                        continue;
                    }
                    if (audios.size() >= MAX_ARCHIVOS) {
                        r.truncado = true;
                        break;
                    }
                    audios.add(e);
                }
                long totalBytes = 0;
                int hechos = 0;
                for (ZipEntry e : audios) {
                    if (can != null && can.si()) throw new Audio.Cancelacion();
                    String ruta = e.getName().replace('\\', '/');
                    String archivo = ruta.substring(ruta.lastIndexOf('/') + 1);
                    hechos++;
                    try {
                        if (e.getSize() > MAX_ARCHIVO) {
                            r.largos.add(archivo);
                            continue;
                        }
                        temporal.delete();
                        long bytes = 0;
                        boolean grande = false;
                        try (InputStream in = zf.getInputStream(e);
                                OutputStream os = new FileOutputStream(temporal)) {
                            int n;
                            while ((n = in.read(buf)) > 0) {
                                bytes += n;
                                if (bytes > MAX_ARCHIVO) {
                                    grande = true;
                                    break;
                                }
                                os.write(buf, 0, n);
                            }
                        }
                        if (grande) {
                            r.largos.add(archivo);
                            continue;
                        }
                        totalBytes += bytes;
                        if (totalBytes > MAX_TOTAL) {
                            r.truncado = true;
                            break;
                        }
                        final File destino = destinoLibre(carpeta, nombreEfecto(archivo));
                        // Si el audio resulta más largo que un efecto, se deja de leer apenas se nota.
                        final long limite = maxMarcos * Audio.BYTES_MARCO + (1 << 20);
                        try {
                            Audio.decodificar(c, Uri.fromFile(temporal), destino, null, () ->
                                    (can != null && can.si()) || destino.length() > limite);
                            if (destino.length() / Audio.BYTES_MARCO > maxMarcos) {
                                destino.delete();
                                r.largos.add(archivo);
                            } else if (destino.length() < Audio.BYTES_MARCO) {
                                destino.delete();
                                r.fallas.add(archivo);
                            } else {
                                r.guardados++;
                            }
                        } catch (Audio.Cancelacion x) {
                            destino.delete();
                            if (can != null && can.si()) throw x;
                            r.largos.add(archivo);
                        } catch (Exception x) {
                            destino.delete();
                            r.fallas.add(archivo);
                        }
                    } catch (Audio.Cancelacion x) {
                        throw x;
                    } catch (Exception x) {
                        r.fallas.add(archivo);
                    } finally {
                        temporal.delete();
                        if (prog != null && !audios.isEmpty()) {
                            prog.porcentaje(Math.min(99, hechos * 100 / audios.size()));
                        }
                    }
                }
            }
        } finally {
            copiaZip.delete();
            temporal.delete();
        }
        if (prog != null) prog.porcentaje(100);
        return r;
    }
}
