package com.cafetecnologico.estudio;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Ordena los archivos del teléfono por fecha, dicha con palabras (versión 2.18). */
final class Fechas {

    private Fechas() {}

    private static final String[] MESES = {"enero", "febrero", "marzo", "abril", "mayo", "junio",
        "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"};
    private static final String[] DIAS = {"domingo", "lunes", "martes", "miércoles", "jueves",
        "viernes", "sábado"};

    private static Calendar de(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        return c;
    }

    /** Días de calendario entre esa fecha y hoy: 0 es hoy, 1 es ayer. */
    private static long hace(long ms) {
        Calendar a = de(ms);
        Calendar h = de(System.currentTimeMillis());
        for (Calendar c : new Calendar[] {a, h}) {
            c.set(Calendar.HOUR_OF_DAY, 12);
            c.set(Calendar.MINUTE, 0);
            c.set(Calendar.SECOND, 0);
            c.set(Calendar.MILLISECOND, 0);
        }
        return Math.round((h.getTimeInMillis() - a.getTimeInMillis()) / 86400000.0);
    }

    static String dia(long ms) {
        Calendar c = de(ms);
        String s = DIAS[c.get(Calendar.DAY_OF_WEEK) - 1] + " " + c.get(Calendar.DAY_OF_MONTH)
                + " de " + MESES[c.get(Calendar.MONTH)];
        if (c.get(Calendar.YEAR) != de(System.currentTimeMillis()).get(Calendar.YEAR)) {
            s += " de " + c.get(Calendar.YEAR);
        }
        return s;
    }

    static String diaYHora(long ms) {
        Calendar c = de(ms);
        long h = hace(ms);
        return (h == 0 ? "hoy" : h == 1 ? "ayer" : dia(ms)) + " a las "
                + String.format(Locale.US, "%d:%02d", c.get(Calendar.HOUR_OF_DAY),
                        c.get(Calendar.MINUTE));
    }

    /**
     * Hoy, ayer, los últimos 7 días (con hoy y ayer incluidos) y después cada mes. La lista llega
     * del más reciente al más antiguo y los grupos salen en ese orden.
     */
    static Map<String, List<ListaAudios.Pieza>> grupos(List<ListaAudios.Pieza> todos) {
        List<ListaAudios.Pieza> hoy = new ArrayList<>();
        List<ListaAudios.Pieza> ayer = new ArrayList<>();
        List<ListaAudios.Pieza> semana = new ArrayList<>();
        Map<String, List<ListaAudios.Pieza>> meses = new LinkedHashMap<>();
        for (ListaAudios.Pieza p : todos) {
            long h = hace(p.fecha);
            if (h <= 0) hoy.add(p);
            if (h == 1) ayer.add(p);
            if (h < 7) semana.add(p);
            Calendar c = de(p.fecha);
            String mes = "Todo " + MESES[c.get(Calendar.MONTH)] + " de " + c.get(Calendar.YEAR);
            meses.computeIfAbsent(mes, k -> new ArrayList<>()).add(p);
        }
        Map<String, List<ListaAudios.Pieza>> r = new LinkedHashMap<>();
        if (!hoy.isEmpty()) r.put("Hoy", hoy);
        if (!ayer.isEmpty()) r.put("Ayer", ayer);
        if (!semana.isEmpty()) r.put("Los últimos 7 días", semana);
        r.putAll(meses);
        return r;
    }

    /** Los archivos de cada día, para elegir un día concreto dentro de un mes. */
    static Map<String, List<ListaAudios.Pieza>> porDia(List<ListaAudios.Pieza> l) {
        Map<String, List<ListaAudios.Pieza>> r = new LinkedHashMap<>();
        for (ListaAudios.Pieza p : l) {
            r.computeIfAbsent(dia(p.fecha), k -> new ArrayList<>()).add(p);
        }
        return r;
    }
}
