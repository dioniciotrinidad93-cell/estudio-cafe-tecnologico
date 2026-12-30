package com.cafetecnologico.estudio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;

/**
 * Los momentos de un video en que aparece la marca de agua sonora o la dinámica (versión 2.18). Se
 * guardan en milisegundos; AL_FINAL se calcula al exportar, cuando se sabe cuánto dura la marca.
 */
final class Momentos {

    static final long AL_FINAL = -1;
    static final int MAXIMO = 60;

    final List<Long> lista = new ArrayList<>();

    boolean vacio() {
        return lista.isEmpty();
    }

    /** Agrega un momento si no está repetido. Devuelve falso si ya estaba o no cabe. */
    boolean agregar(long ms) {
        if (lista.contains(ms) || lista.size() >= MAXIMO) return false;
        lista.add(ms);
        // En orden, con "al final" en último lugar.
        Collections.sort(lista, (a, b) -> Long.compare(a < 0 ? Long.MAX_VALUE : a,
                b < 0 ? Long.MAX_VALUE : b));
        return true;
    }

    /** En qué milisegundo empieza cada aparición de una marca que dura largoMs, sin repetir. */
    long[] inicios(long durMs, long largoMs) {
        TreeSet<Long> s = new TreeSet<>();
        for (long m : lista) {
            long v = m < 0 ? Math.max(0, durMs - largoMs) : m;
            if (v < durMs) s.add(v);
        }
        long[] r = new long[s.size()];
        int i = 0;
        for (long v : s) r[i++] = v;
        return r;
    }
}
