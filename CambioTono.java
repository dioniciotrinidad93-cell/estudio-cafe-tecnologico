package com.cafetecnologico.estudio;

import java.util.Locale;

/**
 * Textos y lectura de lo que escribe la persona para cambiar el tono de un audio o del sonido de un
 * video (versión 1.8, sugerencia de Daniela, de Colombia). El tono se mide en semitonos, como las
 * teclas de un piano: 12 semitonos son una octava. El procesamiento está en Edicion.tono.
 */
final class CambioTono {

    private CambioTono() {}

    /** El cambio de tono que se pone al empezar: dos semitonos más agudo. */
    static final double INICIAL = 2.0;

    /** Atajos con nombre: lo que dice el botón y cuántos semitonos son. */
    static final String[] NOMBRES_ATAJOS = {
        "Una octava más grave, muy profundo",
        "Más grave, como una voz de gigante, menos 5 semitonos",
        "Un poco más grave, menos 2 semitonos",
        "Un poco más agudo, más 2 semitonos",
        "Más agudo, como una voz de ardilla, más 5 semitonos",
        "Una octava más agudo, muy agudo"
    };
    static final double[] VALORES_ATAJOS = {-12, -5, -2, 2, 5, 12};

    /** Un número con coma decimal y sin ceros de más, por ejemplo 2,5 o 3. */
    static String num(double v) {
        String s = String.format(Locale.US, "%.2f", v);
        while (s.endsWith("0")) s = s.substring(0, s.length() - 1);
        if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        if (s.equals("-0")) s = "0";
        return s.replace('.', ',');
    }

    /** Lo que se escribe en el cuadro: con signo, por ejemplo +2, -3 o +2,5. */
    static String campo(double st) {
        String t = num(st);
        return (st > 0 ? "+" : "") + t + " semitonos";
    }

    private static String semitonos(double v) {
        double a = Math.abs(v);
        return num(a) + (Math.abs(a - 1.0) < 0.001 ? " semitono" : " semitonos");
    }

    /** El cambio dicho con palabras, para que el lector de pantalla lo lea bien. */
    static String describir(double st) {
        if (Math.abs(st) < 0.005) return "Sin cambio: el tono queda igual.";
        StringBuilder t = new StringBuilder(st > 0 ? "Sube el tono " : "Baja el tono ");
        t.append(semitonos(st)).append(": suena más ").append(st > 0 ? "agudo" : "grave");
        double a = Math.abs(st);
        if (Math.abs(a - 12.0) < 0.001) {
            t.append(", justo una octava");
        } else if (Math.abs(a - 6.0) < 0.001) {
            t.append(", media octava");
        } else if (a >= 7.0) {
            t.append(", un cambio muy grande");
        } else if (a <= 1.0) {
            t.append(", un cambio muy suave");
        }
        t.append(". La duración y la velocidad no cambian.");
        if (a > 6.0) {
            t.append(" Con cambios tan grandes la voz puede sonar menos natural.");
        }
        return t.toString();
    }

    /**
     * Entiende lo que escribió la persona y lo pasa a semitonos. Acepta, por ejemplo, +2, -3, 2,5,
     * 2 semitonos, bajar 3, subir 2, una octava arriba, una octava abajo y media octava. Un número
     * sin signo sube el tono, salvo que diga bajar, grave o menos. Devuelve NaN si no lo entiende.
     */
    static double leer(String s) {
        if (s == null) return Double.NaN;
        String t = s.toLowerCase(Locale.forLanguageTag("es")).trim();
        t = java.text.Normalizer.normalize(t, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        if (t.isEmpty()) return Double.NaN;
        boolean baja = t.contains("baja") || t.contains("grave") || t.contains("abajo")
                || t.contains("menos") || t.startsWith("-");
        boolean octava = t.contains("octava");
        if (octava) {
            double v = t.contains("media") ? 6.0 : 12.0;
            return baja ? -v : v;
        }
        t = t.replace(',', '.');
        // Se queda con el primer número que aparezca, con su signo.
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("([+-]?)\\s*(\\d+(?:\\.\\d+)?)")
                .matcher(t);
        if (!m.find()) return Double.NaN;
        double v;
        try {
            v = Double.parseDouble(m.group(2));
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
        if (Double.isNaN(v) || Double.isInfinite(v)) return Double.NaN;
        if ("-".equals(m.group(1))) baja = true;
        if ("+".equals(m.group(1)) && !t.contains("baja") && !t.contains("grave")
                && !t.contains("abajo") && !t.contains("menos")) {
            baja = false;
        }
        return baja ? -v : v;
    }

    /** Dice si el valor cabe en lo que permite la aplicación. */
    static boolean cabe(double st) {
        return st >= Edicion.TONO_MIN - 0.001 && st <= Edicion.TONO_MAX + 0.001;
    }
}
