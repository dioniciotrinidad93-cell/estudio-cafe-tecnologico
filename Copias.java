package com.cafetecnologico.estudio;

import android.content.Context;
import android.content.UriPermission;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.webkit.MimeTypeMap;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Copias propias de las fotos que Android solo presta un rato (versión 2.16). Algunas galerías y
 * administradores de archivos dan un permiso que se pierde al cerrarse la aplicación, y entonces el
 * trabajo recuperado aparecía con el audio pero sin las fotos.
 */
final class Copias {

    private Copias() {}

    private static File carpeta(Context c) {
        File d = new File(c.getFilesDir(), "fotos");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    /** Dice si la aplicación podrá abrir esta dirección también después de cerrarse. */
    private static boolean permanente(Context c, Uri u) {
        if ("file".equals(u.getScheme())) return true;
        for (UriPermission p : c.getContentResolver().getPersistedUriPermissions()) {
            if (!p.isReadPermission()) continue;
            Uri dado = p.getUri();
            if (dado.equals(u)) return true;
            // Las imágenes de una carpeta elegida entera quedan cubiertas por el permiso de la carpeta.
            try {
                if (u.getAuthority() != null && u.getAuthority().equals(dado.getAuthority())
                        && DocumentsContract.getTreeDocumentId(u)
                                .equals(DocumentsContract.getTreeDocumentId(dado))) {
                    return true;
                }
            } catch (Exception ignorada) {
                // alguna de las dos no es de una carpeta
            }
        }
        return false;
    }

    /**
     * Devuelve la misma dirección si es permanente; si no, la de una copia dentro de la aplicación.
     * Si no se puede copiar, devuelve la original: el trabajo sigue como antes.
     */
    static Uri asegurar(Context c, Uri u) {
        File destino = null;
        try {
            if (permanente(c, u)) return u;
            String ext = MimeTypeMap.getSingleton()
                    .getExtensionFromMimeType(c.getContentResolver().getType(u));
            destino = File.createTempFile("foto_", "." + (ext == null ? "jpg" : ext), carpeta(c));
            try (InputStream in = c.getContentResolver().openInputStream(u);
                    OutputStream os = new FileOutputStream(destino)) {
                byte[] b = new byte[1 << 16];
                int n;
                while ((n = in.read(b)) > 0) os.write(b, 0, n);
            }
            if (destino.length() == 0) {
                destino.delete();
                return u;
            }
            return Uri.fromFile(destino);
        } catch (Exception e) {
            if (destino != null) destino.delete();
            Registro.error("copiar una foto", e);
            return u;
        }
    }

    /** Borra las copias de más de dos días que ya no usa ningún proyecto. */
    static void limpiar(Context c) {
        try {
            File[] fotos = carpeta(c).listFiles();
            if (fotos == null || fotos.length == 0) return;
            StringBuilder usados = new StringBuilder();
            File[] proyectos = new File(c.getFilesDir(), "proyectos").listFiles();
            if (proyectos != null) {
                for (File f : proyectos) {
                    ByteArrayOutputStream bo = new ByteArrayOutputStream();
                    try (FileInputStream in = new FileInputStream(f)) {
                        byte[] b = new byte[8192];
                        int n;
                        while ((n = in.read(b)) > 0) bo.write(b, 0, n);
                    }
                    usados.append(new String(bo.toByteArray(), StandardCharsets.UTF_8));
                }
            }
            String s = usados.toString();
            long limite = System.currentTimeMillis() - 2L * 24 * 60 * 60 * 1000;
            for (File f : fotos) {
                if (f.lastModified() < limite && !s.contains(f.getName())) f.delete();
            }
        } catch (Exception e) {
            // si no se pudo leer algún proyecto, no se borra nada
        }
    }
}
