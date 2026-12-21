package com.cafetecnologico.estudio;

import java.util.List;
import java.util.Locale;

/** Arma el texto de una transcripción a partir de las palabras con tiempo y hablante. */
final class Palabras {

    private Palabras() {}

    static String marca(long seg, boolean conHoras) {
        return conHoras
                ? String.format(Locale.ROOT, "[%d:%02d:%02d]", seg / 3600, (seg / 60) % 60, seg % 60)
                : String.format(Locale.ROOT, "[%02d:%02d]", seg / 60, seg % 60);
    }

    /** «spk_1» pasa a «Hablante 1»; si no trae número se deja como viene. */
    static String hablante(String etiqueta) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)").matcher(etiqueta);
        return m.find() ? "Hablante " + m.group(1) : etiqueta;
    }

    private static boolean finDeFrase(String p) {
        return p.endsWith(".") || p.endsWith("?") || p.endsWith("!") || p.endsWith("…");
    }

    /**
     * Junta las palabras. Con hablantes, empieza un párrafo cuando cambia la voz; con tiempos, un
     * tramo cada 15 a 25 segundos, cortando donde termina una frase. desdeSeg es dónde empieza
     * esta parte dentro de toda la grabación.
     */
    static String armar(List<String> palabras, List<Double> inicios, List<String> voces,
            boolean conHablantes, boolean conTiempos, long desdeSeg, boolean conHoras) {
        StringBuilder sb = new StringBuilder();
        String vozActual = null;
        double inicioTramo = -1e9;
        String anterior = "";
        int enParrafo = 0;
        for (int i = 0; i < palabras.size(); i++) {
            String p = palabras.get(i);
            double t = inicios.get(i);
            String v = voces.get(i);
            boolean cambio = conHablantes && v != null && !v.equals(vozActual);
            boolean tramo = conTiempos && (inicioTramo < -1e8
                    || (t - inicioTramo >= 15 && finDeFrase(anterior)) || t - inicioTramo >= 25);
            if (cambio || tramo || (!conHablantes && !conTiempos && enParrafo >= 120
                    && finDeFrase(anterior))) {
                if (sb.length() > 0) sb.append("\n\n");
                if (conTiempos) {
                    sb.append(marca(desdeSeg + (long) t, conHoras)).append(' ');
                    inicioTramo = t;
                }
                if (cambio) {
                    sb.append(hablante(v)).append(": ");
                    vozActual = v;
                }
                enParrafo = 0;
            } else if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(p);
            anterior = p;
            enParrafo++;
        }
        return sb.toString().trim();
    }
}
