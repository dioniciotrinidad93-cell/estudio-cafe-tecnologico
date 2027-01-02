package com.cafetecnologico.estudio;

import org.json.JSONArray;

/** La guía de la aplicación (versión 2.19): preguntas sobre sus funciones, contestadas por Gemini. */
final class GuiaApp {

    private GuiaApp() {}

    private static final String FUNCIONES = ""
            + "Todo se abre con un botón del menú principal, con este nombre:\n"
            + "Grabar un audio con el micrófono (hasta 60 minutos).\n"
            + "Mezclar audio con música de fondo.\n"
            + "Crear video con audio e imágenes: el audio es opcional; las imágenes se pueden "
            + "traer de una carpeta; dentro está el botón Sincronizar automáticamente con Gemini, "
            + "que decide en qué momento entra cada foto sin cambiar su orden.\n"
            + "Describir una imagen y hacerle preguntas.\n"
            + "Cámara con guía: foto, video o documento.\n"
            + "Encontrar un objeto con Gemini en vivo (experimental).\n"
            + "Poner un sticker o marca de agua en un video. Marca de agua en una o varias fotos. "
            + "Marca de agua sonora en un video.\n"
            + "Cambiar el fondo de una foto de perfil. Juntar a dos personas en una foto.\n"
            + "Agregar un audio a un video del teléfono. Poner un audio antes o después de un "
            + "video, sin mezclarlos.\n"
            + "Convertir un video en audio. Recortar un video. Dividir un video en partes. "
            + "Duplicar un fragmento de un video.\n"
            + "Taller de video: varios cambios seguidos a un video (recortar, silencios, ruido, "
            + "volumen, velocidad, tono, desvanecer, efectos de sonido y subtítulos).\n"
            + "Poner una foto en un tramo de un video. Describir un video y hacerle preguntas.\n"
            + "Cambiar el fondo detrás de la persona en un video. Pasar un video de horizontal a "
            + "vertical, o de vertical a horizontal.\n"
            + "Poner texto sobre un video. Subtítulos automáticos para un video.\n"
            + "Cambiar la velocidad de un video. Subir el volumen de un video. Cambiar el tono del "
            + "sonido de un video. Reducir el ruido de fondo de un video.\n"
            + "Poner una imagen al final de un video. Logo al final de un video, con sonido y "
            + "brillo. Revisar un video para Instagram y Facebook.\n"
            + "Agregar efectos de sonido a un video. Grabar la pantalla (graba con el micrófono "
            + "o sin sonido, no graba el sonido interno).\n"
            + "Reproducir un audio o un video. Afinador de guitarra. Convertir un audio a otro "
            + "formato (MP3, M4A, WAV u OGG). Reducir el ruido de fondo de un audio.\n"
            + "Lista de audios del teléfono. Lista de videos del teléfono.\n"
            + "Desvanecer el inicio y el final de un audio. Quitar los silencios largos de un "
            + "audio. Agregar efectos de sonido propios a un audio (Mis efectos). Crear un efecto "
            + "de sonido con ElevenLabs.\n"
            + "Unir videos del teléfono. Poner un video dentro de otro.\n"
            + "Cambiar la voz de un audio con efectos y ecualizador. Taller de audio. Recortar un "
            + "audio. Insertar pausas en un audio. Unir audios en uno solo. Cambiar la velocidad "
            + "de un audio. Subir el volumen de un audio. Nivelar el volumen de una carpeta de "
            + "audios. Cambiar el tono de un audio.\n"
            + "Transcribir un audio a texto. Separar voz e instrumentos (hasta 6 minutos, dentro "
            + "del teléfono).\n"
            + "Proyectos de video guardados. Comando de voz. Clave de Gemini. Asistente y voz. "
            + "Nuestros canales. Buscar actualizaciones. Acerca de.\n";

    static String preguntar(String clave, String[] modelos, String pregunta, Audio.Cancelado can)
            throws Exception {
        String p = "Eres la guía de la aplicación Estudio Café Tecnológico, hecha para personas "
                + "ciegas o con baja visión que usan lector de pantalla. Contesta en el idioma de "
                + "la pregunta, en frases cortas, sin asteriscos ni otros signos de formato, y "
                + "nombra los botones tal como se llaman. No hables de colores ni de posiciones en "
                + "la pantalla. Usa solo esta lista de funciones. Si algo no está, di que la "
                + "aplicación todavía no lo tiene; si no sabes un paso interno, dilo en lugar de "
                + "inventarlo.\n\n" + FUNCIONES + "\nPregunta: " + pregunta;
        return Gemini.generarContenidos(clave, modelos,
                new JSONArray().put(Gemini.turno("user",
                        new JSONArray().put(Gemini.texto(p)))), 90, can);
    }
}
