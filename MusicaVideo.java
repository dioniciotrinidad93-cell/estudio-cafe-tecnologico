package com.cafetecnologico.estudio;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/**
 * Pone música de fondo debajo del audio de un video con imágenes, al crearlo (versión 2.5,
 * sugerencia de Camila, de Argentina). La mezcla es la misma de Mezclar audio con música de fondo
 * (volúmenes, bajada automática de la música cuando se oye la voz, repetir la música si es más
 * corta y desvanecerla al empezar y al terminar), pero el resultado queda como PCM de trabajo, para
 * que el resto de la creación del video siga igual. La mezcla dura lo mismo que el audio principal.
 */
final class MusicaVideo {

    private MusicaVideo() {}

    /** Los ajustes de la mezcla: la voz al 100 por ciento y la música al volumen elegido. */
    static Audio.Ajustes ajustes(int volumenMusica, boolean bajarConVoz) {
        Audio.Ajustes a = new Audio.Ajustes();
        a.volVoz = 100;
        a.volMus = volumenMusica;
        a.repetir = true;
        a.desvanecer = true;
        a.introSeg = 0;
        a.outroSeg = 0;
        a.duck = bajarConVoz;
        a.duckNivel = 30;
        a.duckSens = 3;
        return a;
    }

    /**
     * Mezcla la voz con la música y escribe el resultado como PCM de trabajo. Primero mide el pico
     * de la mezcla y, si pasaría de 32000, la baja para que no se distorsione.
     */
    static void mezclarAPcm(File voz, File musica, Audio.Ajustes a, File destino,
            Audio.Progreso prog, Audio.Cancelado can) throws Exception {
        long total = Audio.totalMezcla(voz, a);
        if (total <= 0) throw new Exception("No hay audio al que ponerle música.");
        int pico = Audio.mezclar(voz, musica, a, 0, total, 1.0, null, prog, can, 0, 40);
        double escala = pico > 32000 ? 32000.0 / pico : 1.0;
        final byte[] bytes = new byte[8192 * Audio.BYTES_MARCO];
        try (OutputStream os = new BufferedOutputStream(new FileOutputStream(destino), 1 << 16)) {
            Audio.mezclar(voz, musica, a, 0, total, escala, (st, n) -> {
                for (int i = 0; i < n * 2; i++) {
                    bytes[2 * i] = (byte) (st[i] & 0xFF);
                    bytes[2 * i + 1] = (byte) ((st[i] >> 8) & 0xFF);
                }
                os.write(bytes, 0, n * Audio.BYTES_MARCO);
            }, prog, can, 40, 100);
        }
        if (prog != null) prog.porcentaje(100);
    }
}
