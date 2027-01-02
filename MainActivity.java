package com.cafetecnologico.estudio;

import android.Manifest;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.os.StatFs;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.Menu;
import android.view.MenuItem;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import android.media.projection.MediaProjectionManager;
import java.io.OutputStream;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.text.DateFormat;
import java.text.Normalizer;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.LongConsumer;
import java.util.function.LongSupplier;

/**
 * Estudio Café Tecnológico, versión 1.4.
 * Interfaz hecha por código, pensada para lectores de pantalla (TalkBack, Jieshuo, Prudence):
 * botones y textos claros, sin iconos; las barras de desplazamiento tienen siempre botones que
 * hacen lo mismo.
 *
 * Funciones: grabar audio con el micrófono (que sigue grabando aunque salgas de la aplicación),
 * mezclar audio con música de fondo (con bajada automática de la música y la opción de usar solo un
 * fragmento de la música), crear un video con audio e imágenes (con zoom, texto animado sobre las
 * imágenes, transiciones visuales, descripción de las imágenes, sonido de transición, proyectos
 * guardados y la opción de usar solo un fragmento del audio), agregar un audio a un video del
 * teléfono, convertir un video en audio, cambiar la voz de un audio con efectos y ecualizador, y
 * transcribir audios a texto. Desde la versión 0.8 las imágenes se eligen de Fotos o de Archivos, el
 * foco del lector de pantalla se queda donde estaba al cambiar una opción, el trabajo de video se
 * guarda solo y hay un modo ligero para crear videos en teléfonos con poca memoria. Desde la
 * versión 0.9 el modo ligero puede elegirse solo según la memoria del teléfono, hay armonía (una
 * segunda voz en otro tono), filtros de color, viñeta y más transiciones visuales, un proyecto
 * guardado puede usarse como plantilla para cambiar sus imágenes, y las fotos también se pueden
 * recibir con Compartir. Desde la versión 1.0 se puede describir una imagen con Gemini y hacerle
 * preguntas (escritas o por micrófono), se pueden poner efectos de sonido propios (Mis efectos) en
 * momentos exactos de un audio, se pueden crear efectos de sonido con ElevenLabs, unir videos
 * del teléfono, y hay un comando de voz que abre el administrador de archivos del teléfono. Desde la
 * versión 1.1 se pueden recortar audios por tiempo (conservar un tramo o quitarlo), unir audios y
 * cambiar la velocidad de un audio conservando el tono, y el comando de voz usa Gemini como respaldo
 * cuando no entiende lo que se dice. Desde la versión 1.2, Más opciones trae además un informe de
 * errores que la persona revisa antes de enviar (sugerencia de Alexis Daquiga), el cambio de tema de
 * la aplicación (predeterminado, claro u oscuro; sugerencia de Andrés, de Ecuador) y Optimizar para
 * mi teléfono, y las imágenes de un video también se pueden agregar desde una carpeta entera. Cada una puede usarse con el asistente (pasos guiados y voz del
 * teléfono) o en modo manual. Desde la versión 1.3 se puede recortar un video por tiempo, cambiar su
 * velocidad, ponerle efectos de sonido propios y elegir audios de la lista de audios del teléfono. Desde la versión 1.4 los recortes de audio y
 * video y los efectos de sonido se pueden marcar con un botón mientras se escucha. Desde la versión
 * 1.5 se pueden insertar pausas en un audio escuchando y poner una foto en un tramo de un video
 * conservando el sonido (sugerencia de Carlos, de Colombia). Desde la versión 1.6 se puede subir el
 * volumen de un audio o de un video, con limitador y vista previa (sugerencia de Ángel Castillo).
 * Desde la versión 1.7 las imágenes de un video se pueden sincronizar escuchando el audio y tocando
 * Siguiente foto (sugerencia de Zuleika), con revisión y ajuste de cada cambio, y de un efecto de
 * sonido se puede usar solo una parte.
 * Desde la versión 2.0 se puede poner texto sobre un video ya terminado (sugerencia de Alexander, de
 * Colombia), colocar efectos en las pausas de la voz (sugerencia de Fernando, de Argentina), elegir
 * un fragmento escuchando, y la pantalla de actualizaciones muestra primero la descarga (sugerencia
 * de Zuleika).
 * Desde la versión 2.5 se pueden quitar los silencios largos de un audio (sugerencia de DJ Cobra, de
 * Bolivia), importar efectos a Mis efectos desde un ZIP, poner música de fondo al crear un video con
 * imágenes (sugerencia de Camila, de Argentina) y pedirle a Gemini sugerencias de edición para un
 * video.
 * El botón Más opciones, arriba a la derecha, trae Salir.
 */
public class MainActivity extends Activity {

    // Enlaces de la comunidad.
    private static final String URL_YOUTUBE = "https://youtube.com/@cafetecnologico-m3h";
    private static final String URL_TELEGRAM = "https://t.me/tecnologia_accesible";
    private static final String URL_WHATSAPP = "https://chat.whatsapp.com/K7jF65B2XQjDAemtvxmaxk";

    private static final String URL_REPO =
            "https://github.com/dioniciotrinidad93-cell/estudio-cafe-tecnologico";
    private static final String URL_VERSION =
            URL_REPO + "/releases/latest/download/version.json";
    private static final String URL_APK =
            URL_REPO + "/releases/latest/download/Estudio_Cafe_Tecnologico.apk";

    private static final int PEDIDO_VOZ = 1;
    private static final int PEDIDO_MUSICA = 2;
    private static final int PEDIDO_AUDIO_VIDEO = 3;
    private static final int PEDIDO_IMAGENES = 4;
    private static final int PEDIDO_TRANSCRIPCION = 5;
    private static final int PEDIDO_VIDEO = 6;
    private static final int PEDIDO_AUDIO_NUEVO = 7;
    private static final int PEDIDO_VOZ_EFECTO = 8;
    private static final int PEDIDO_FOTOS = 9;
    private static final int PEDIDO_DICTADO = 10;

    private ScrollView scroll;
    private LinearLayout contenido;
    private SharedPreferences prefs;
    private Runnable volver = null;
    private int pantallaId = 0;

    // Voz del asistente
    private TextToSpeech tts;
    private boolean ttsListo = false;

    // Trabajos largos
    private volatile boolean cancelar = false;
    private TextView estadoTrabajo;
    private PowerManager.WakeLock bloqueo;

    // Vista previa
    private AudioTrack pista;

    // Selección de archivos
    private int pedidoActual = 0;
    private Consumer<List<Uri>> alSeleccionar;

    // Estado de la mezcla
    private String mzVozNombre;
    private File mzVozPcm;
    private long mzVozMarcos;
    private String mzMusNombre;
    private File mzMusPcm;
    private long mzMusMarcos;
    private int mzVolVoz = 100;
    private int mzVolMus = 20;
    private int mzIntro = 0;
    private int mzOutro = 0;
    private int mzFormato = 0;
    private boolean mzRepetir = true;
    private boolean mzDesvanecer = true;
    private String mzNombreSalida = "Mezcla de audio";

    // Estado del video
    private String vdAudioNombre;
    private File vdAudioPcm;
    /** Versión 2.1 (sugerencia de Zuleika): video solo con imágenes, sin audio. */
    private boolean vdSinAudio = false;
    private static final int VD_SEG_SIN_AUDIO = 5;
    private long vdAudioMarcos;
    private final ArrayList<Video.Imagen> vdImagenes = new ArrayList<>();
    private int vdFormato = 0;
    private int vdEncuadre = 1;
    private boolean vdPersonal = false;
    private String vdNombreSalida = "Video con audio";
    private Uri ultimaMezclaUri;
    private String ultimaMezclaNombre;

    // Estado del video, versión 0.3
    private Uri vdAudioUri;
    private boolean vdTrans = false;
    private int vdTransTipo = 0;
    private int vdTransVol = 40;
    /** Volumen del audio del video con imágenes, en por ciento del original (versión 1.9). */
    private int vdVolPct = 100;
    private int vdZoomGlobal = 0;
    /** Versión 2.8: el movimiento de cada imagen, en orden, cuando se elige "Variado". */
    private static final int[] VD_VARIADO = {1, 3, 2, 4, 5, 6};

    /** El movimiento (ver Video.NOMBRES_ZOOM) que le toca a la imagen i según la opción global. */
    private static int vdZoomDe(int global, int i) {
        switch (global) {
            case 1:
                return 1;
            case 2:
                return 2;
            case 3:
                return i % 2 == 0 ? 1 : 2;
            case 4:
                return i % 2 == 0 ? 3 : 4;
            case 5:
                return VD_VARIADO[i % VD_VARIADO.length];
            default:
                return 0;
        }
    }
    private String vdProyecto = "";

    // Estado de la transcripción
    private String trNombre;
    private File trPcm;
    private long trMarcos;
    private int trIdioma = 0;
    private boolean trHablantes = false;
    /** Marcar el tiempo de cada tramo de la transcripción (versión 1.9). */
    private boolean trTiempos = false;
    private boolean trNuevo = false; // modelo nuevo de transcripción (2.11)
    private String trNombreSalida = "Transcripción";
    private final StringBuilder trParcial = new StringBuilder();
    private String trFalla;
    private String trTexto;
    private Uri trArchivo;

    // Estado de agregar audio a un video, versión 0.4
    private Uri avVideoUri;
    private String avVideoNombre;
    private Video.Info avInfo;
    private String avNuevoNombre;
    private File avNuevoPcm;
    private long avNuevoMarcos;
    private File avOrigPcm;
    private int avModo = 0; // 0 reemplazar el audio del video, 1 mezclarlo con el nuevo
    private int avVolOrig = 100;
    private int avVolNuevo = 100;
    private int avVolMezclando = 30; // volumen del audio nuevo guardado para el modo mezclar
    private int avVolReemplazando = 100; // y para el modo reemplazar (versión 2.0)
    private int avInicio = 0;
    private boolean avRepetir = false;
    private boolean avDesvanecer = true;
    private String avNombreSalida = "Video con audio nuevo";

    // Estado del cambio de voz con efectos, versión 0.4
    private String vzNombre;
    private File vzPcm;
    private long vzMarcos;
    private int vzEfecto = 0;
    private int vzIntensidad = 5;
    private int vzFormato = 0;
    private String vzNombreSalida = "Audio con efecto de voz";

    // Estado de la versión 0.5
    private int vdFlash = 0; // destello al cambiar de imagen: 0 sin destello, 1 suave, 2 normal, 3 fuerte

    // Estado de la versión 0.6
    private boolean mzDuck = false; // la música baja sola cuando se oye la voz (Rubicel Ruiz)
    private int mzDuckNivel = 30; // cuánto suena la música mientras se oye la voz, en por ciento
    private int mzDuckSens = 3; // sensibilidad a la voz, de 1 a 5
    private int vdTransVis = 0; // transición visual entre imágenes, ver Video.NOMBRES_TRANSICION_VISUAL
    private int vdTransVisDur = 1; // 0 rápida, 1 normal, 2 lenta

    // Grabar audio dentro de la app (sugerencia de Mónica, de Colombia)
    private static final int PEDIDO_MICROFONO = 40;
    private static final String[] GR_CUENTAS = {"Empezar de inmediato", "Esperar 3 segundos",
        "Esperar 5 segundos", "Esperar 10 segundos"};
    private static final int[] GR_CUENTA_SEG = {0, 3, 5, 10};
    private Runnable alConcederMicrofono;
    private Grabadora grabadora;
    private long grMarcos = 0; // lo que dura la grabación ya terminada
    private int grCuenta = 1;
    private int grFormato = 0;
    private String grNombreSalida = "Grabación";
    private boolean grEmpezando = false; // hay una espera antes de grabar
    private boolean grConfirmaDescartar = false;
    private int grTic = 0;
    private Runnable grRefrescarUi;

    // Estado de la versión 0.7
    private static final int MENU_SALIR = 1;
    private static final int MENU_INFORME = 2;
    private static final int MENU_TEMA = 3;
    private static final int MENU_OPTIMIZAR = 4;
    private static final int PEDIDO_CARPETA = 16;

    /** Un audio del que se puede usar solo un fragmento (sugerencia de Vivi Beliu, de Argentina). */
    private static final class Frag {
        File completo; // el audio entero, tal como se leyó; no se cambia
        long marcos; // lo que dura el audio entero, en marcos
        long ini; // dónde empieza el fragmento, en marcos
        long fin; // dónde termina, en marcos (0: hasta el final)
        String textoIni = ""; // lo que la persona escribió, para volver a mostrarlo
        String textoFin = "";

        void nuevo(File completo, long marcos) {
            this.completo = completo;
            this.marcos = marcos;
            ini = 0;
            fin = 0;
            textoIni = "";
            textoFin = "";
        }

        boolean activo() {
            return ini > 0 || (fin > 0 && fin < marcos);
        }
    }

    private final Frag vdFrag = new Frag(); // audio del video con imágenes
    private final Frag mzFrag = new Frag(); // música de la mezcla
    private final Frag avFrag = new Frag(); // audio nuevo para un video del teléfono

    // Estado de la versión 0.8
    /** Modo de procesamiento del video: 0 normal, 1 ligero, 2 muy ligero. */
    private int vdLigero = 0;
    /** Nombre del proyecto que la aplicación guarda sola (guardado automático). */
    private static final String AUTOGUARDADO = "Autoguardado";
    private String autoUltimo = "";
    // Para que el foco del lector de pantalla se quede donde estaba al cambiar una opción.
    private String tituloActual = "";
    private int ultimoToque = -1; // posición, en la pantalla, del último botón o casilla tocado
    private int ultimoToquePantalla = -1;
    private boolean pantallaTransitoria = false; // la pantalla actual es una de avance
    private boolean entraTransitoria = false; // la próxima pantalla será una de avance
    private boolean enPausa = false; // la aplicación no está a la vista (2.18)
    private boolean callado = false; // un trabajo terminó estando en otra aplicación
    private static final int PEDIDO_AVISOS = 2180;
    private String focoTitulo = null;
    private int focoIndice = -1;
    private int focoScroll = 0;

    // Estado de la versión 0.9
    /** Si es verdadero, la aplicación elige el modo de procesamiento según la memoria del teléfono. */
    private boolean vdLigeroAuto = true;
    private int vdFiltro = 0; // filtro de color de todas las imágenes, ver Video.NOMBRES_FILTRO
    private int vdVineta = 0; // viñeta que oscurece los bordes, ver Video.NOMBRES_VINETA
    /** Versión 2.9 (sugerencia de Val, de Venezuela): una foto de fondo fija para todo el video. */
    private Uri vdFondoFijo = null;
    private String vdFondoFijoNombre = "";

    // Convertir un video en audio (sugerencia de Leo, de México)
    private Uri eaVideoUri;
    private String eaVideoNombre;
    private Video.Info eaInfo;
    private int eaFormato = 0;
    private String eaNombreSalida = "Audio del video";

    // Estado de la versión 1.0: describir una imagen y hacerle preguntas
    private Uri dsUri;
    private String dsNombre;
    private String dsTexto;
    private JSONArray dsConversacion;
    private final ArrayList<String[]> dsPreguntas = new ArrayList<>(); // {pregunta, respuesta}
    private Consumer<String> alDictar;

    // ---------- Ciclo de vida ----------

    @Override
    protected void onCreate(Bundle estado) {
        // El tema se pone antes de crear la pantalla (versión 1.2). Predeterminado (0) no lo cambia.
        int tema = getSharedPreferences("estudio", MODE_PRIVATE).getInt("tema", 0);
        if (tema == 1) setTheme(android.R.style.Theme_DeviceDefault_Light);
        else if (tema == 2) setTheme(android.R.style.Theme_DeviceDefault);
        super.onCreate(estado);
        setTitle("Estudio Café Tecnológico");
        prefs = getSharedPreferences("estudio", MODE_PRIVATE);
        Registro.iniciar(this);
        Registro.evento(estado == null
                ? "Inicio de la aplicación, versión " + versionName() + ", Android "
                + Build.VERSION.RELEASE
                : "La pantalla de la aplicación se volvió a crear.");
        vdLigero = entre(prefs.getInt("vd_ligero", 0), 0, Video.NOMBRES_LIGERO.length - 1);
        // Quien ya eligió un modo a mano en la versión 0.8 lo conserva; los demás empiezan en automático.
        vdLigeroAuto = prefs.getBoolean("vd_ligero_auto", !prefs.contains("vd_ligero"));

        scroll = new ScrollView(this);
        contenido = new LinearLayout(this);
        contenido.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        contenido.setPadding(p, p, p, p);
        scroll.addView(contenido, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);

        limpiarCache();
        new Thread(() -> Copias.limpiar(getApplicationContext())).start();
        // Si una grabación sigue en curso en segundo plano, su archivo no se toca.
        if (ServicioGrabacion.grabadora == null) grArchivo().delete();
        iniciarTts();
        mostrarMenu();
        grRecuperar();
        if (estado == null) recibirCompartido(getIntent());
        final String avisoReinicio = prefs.getString("aviso_reinicio", "");
        if (!avisoReinicio.isEmpty()) {
            prefs.edit().remove("aviso_reinicio").apply();
            contenido.post(() -> aviso(avisoReinicio));
        }
    }

    @Override
    public void onTrimMemory(int nivel) {
        super.onTrimMemory(nivel);
        // 10 y 15: el sistema anda corto de memoria con la aplicación al frente; 40 o más: la cerrará.
        if (nivel == 10 || nivel == 15 || nivel >= 40) {
            Registro.evento("Android avisó que falta memoria (nivel " + nivel + ").");
        }
    }

    // ---------- Menú Más opciones y salir (sugerencia de Guillermo, de Argentina) ----------

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(Menu.NONE, MENU_INFORME, Menu.NONE, "Informe de errores")
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        menu.add(Menu.NONE, MENU_TEMA, Menu.NONE, "Tema de la aplicación")
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        menu.add(Menu.NONE, MENU_OPTIMIZAR, Menu.NONE, "Optimizar para mi teléfono")
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        MenuItem salir = menu.add(Menu.NONE, MENU_SALIR, Menu.NONE, "Salir de la aplicación");
        salir.setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == MENU_SALIR) {
            pedirSalir();
            return true;
        }
        if (item.getItemId() == MENU_INFORME) {
            abrirDesdeMenu(this::mostrarInforme);
            return true;
        }
        if (item.getItemId() == MENU_TEMA) {
            abrirDesdeMenu(this::mostrarTema);
            return true;
        }
        if (item.getItemId() == MENU_OPTIMIZAR) {
            abrirDesdeMenu(this::mostrarOptimizar);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /** Hay un trabajo procesándose o una grabación en curso: no se cambia de pantalla. */
    private boolean ocupado() {
        return bloqueo != null || grGrabando() || grEmpezando;
    }

    private void abrirDesdeMenu(Runnable pantalla) {
        if (ocupado()) {
            aviso("Hay un trabajo o una grabación en curso. Cuando termine, abre esta opción.");
            return;
        }
        pantalla.run();
    }

    /** Sale de la aplicación, avisando antes si hay algo que se perdería. */
    private void pedirSalir() {
        detenerVista();
        if (tts != null) tts.stop();
        if (grGrabando()) {
            new AlertDialog.Builder(this)
                    .setTitle("Hay una grabación en curso")
                    .setMessage("Si sales de la aplicación, ¿qué hago con la grabación?")
                    .setPositiveButton("Seguir grabando", null)
                    .setNeutralButton("Terminar y revisar la grabación", (d, w) ->
                            grTerminar(() -> empezar(this::grPasoRevisar, this::grManual), null))
                    .setNegativeButton("Descartarla y salir", (d, w) -> cerrarAplicacion())
                    .show();
        } else if (grEmpezando) {
            new AlertDialog.Builder(this)
                    .setTitle("Estás por empezar a grabar")
                    .setMessage("Hay una espera antes de empezar la grabación. ¿Qué hago?")
                    .setPositiveButton("Seguir esperando", null)
                    .setNegativeButton("Cancelar la grabación y salir", (d, w) -> cerrarAplicacion())
                    .show();
        } else if (bloqueo != null) {
            new AlertDialog.Builder(this)
                    .setTitle("Hay un trabajo en curso")
                    .setMessage("Estoy procesando un audio o un video. Si sales ahora, el trabajo "
                            + "se cancela.")
                    .setPositiveButton("Esperar a que termine", null)
                    .setNegativeButton("Cancelar el trabajo y salir", (d, w) -> cerrarAplicacion())
                    .show();
        } else if (grMarcos > 0) {
            new AlertDialog.Builder(this)
                    .setTitle("Tienes una grabación sin guardar")
                    .setMessage("Grabaste " + duracion(grMarcos) + " y todavía no la guardaste. Si "
                            + "sales, se pierde.")
                    .setPositiveButton("Volver a la aplicación", null)
                    .setNegativeButton("Salir sin guardarla", (d, w) -> cerrarAplicacion())
                    .show();
        } else {
            cerrarAplicacion();
        }
    }

    private void cerrarAplicacion() {
        cancelar = true;
        grEmpezando = false;
        grTic++;
        if (grabadora != null) {
            grabadora.descartar();
            grabadora = null;
        }
        ServicioGrabacion.soltar(this);
        ServicioTrabajo.terminar();
        grArchivo().delete();
        finishAndRemoveTask();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        recibirCompartido(intent);
    }

    @Override
    protected void onPause() {
        enPausa = true;
        detenerAparatos();
        detenerVista();
        if (tts != null) tts.stop();
        // La grabación no se pausa al salir: sigue en segundo plano con el servicio en primer plano.
        // Android puede cerrar la aplicación en segundo plano, así que el trabajo de video se guarda.
        autoguardar();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        enPausa = false;
        ServicioTrabajo.quitarFin(this);
        // Al volver se pone al día lo que pasó en segundo plano (pausa, tiempo, fin de la grabación).
        if (grRefrescarUi != null && grGrabando()) grRefrescarUi.run();
        // La cámara se soltó al salir: si esa pantalla sigue abierta, se vuelve a encender.
        if (cmPendiente != null) cmGuardarVideo();
        else if (cmVista != null && !camara.abierta()) cmEncender();
        // El afinador se detiene al salir: la pantalla lo dice al volver.
        if ("Afinador de guitarra".equals(tituloActual) && afEstado != null && !afinador.activo()) {
            afEstado.setKeepScreenOn(false);
            afEstado.setText("Detenido. Toca Empezar a escuchar.");
        }
    }

    @Override
    protected void onDestroy() {
        // Si la pantalla se cierra de verdad, la grabación termina. Si solo la cerró Android para
        // liberar memoria, la grabación sigue en el servicio y se recupera al volver.
        if (isFinishing()) {
            if (grabadora != null) {
                grabadora.detener();
                grabadora = null;
            }
            ServicioGrabacion.soltar(this);
            if (bloqueo != null) cancelar = true;
            ServicioTrabajo.terminar();
        }
        detenerVista();
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        soltarBloqueo();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (volver != null) {
            volver.run();
        } else {
            super.onBackPressed();
        }
    }

    // ---------- Ayudas de interfaz ----------

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void nuevaPantalla(final String titulo, Runnable atras) {
        // Al dejar una pantalla normal se recuerda dónde estaba el foco (el último botón o casilla
        // tocado) y cuánto se había bajado. Si la nueva pantalla es la misma con una opción
        // cambiada, el foco vuelve a ese lugar en vez de saltar al principio. Las pantallas de
        // avance no borran lo recordado, para volver al mismo sitio cuando terminan.
        if (!pantallaTransitoria) {
            focoTitulo = tituloActual;
            focoIndice = ultimoToquePantalla == pantallaId ? ultimoToque : -1;
            focoScroll = scroll.getScrollY();
        }
        final boolean entra = entraTransitoria;
        entraTransitoria = false;
        pantallaTransitoria = entra;
        if (!entra) autoguardar();
        final boolean mismaPantalla = !entra && focoTitulo != null && focoTitulo.equals(titulo)
                && focoIndice >= 0;
        final int indice = focoIndice;
        final int desplazamiento = focoScroll;
        if (mismaPantalla) focoTitulo = null;
        tituloActual = titulo;
        Registro.evento("Pantalla: " + titulo);
        pantallaId++;
        volver = atras;
        detenerAparatos();
        detenerVista();
        if (tts != null) tts.stop();
        contenido.removeAllViews();
        TextView t = new TextView(this);
        t.setText(titulo);
        t.setTextSize(24);
        t.setAccessibilityHeading(true);
        t.setPadding(0, 0, 0, dp(12));
        contenido.addView(t);
        if (mismaPantalla) {
            restaurarFoco(indice, desplazamiento);
        } else {
            scroll.scrollTo(0, 0);
            contenido.post(() -> contenido.announceForAccessibility(titulo));
        }
    }

    /** Recuerda cuál fue el último botón o casilla tocado de la pantalla. */
    private void marcarToque(View v) {
        int i = contenido.indexOfChild(v);
        if (i >= 0) {
            ultimoToque = i;
            ultimoToquePantalla = pantallaId;
        }
    }

    /**
     * Vuelve a bajar hasta donde estaba la pantalla y deja el foco en el mismo lugar. TalkBack mueve
     * el foco al principio de la ventana un instante después de que la pantalla cambia, así que el
     * foco se vuelve a poner varias veces, hasta que se quede en su sitio. Si la persona ya movió el
     * foco a otro elemento de la pantalla, no se le quita.
     */
    private void restaurarFoco(final int indice, final int desplazamiento) {
        contenido.getViewTreeObserver().addOnGlobalLayoutListener(
                new ViewTreeObserver.OnGlobalLayoutListener() {
                    @Override
                    public void onGlobalLayout() {
                        ViewTreeObserver vo = contenido.getViewTreeObserver();
                        if (vo.isAlive()) vo.removeOnGlobalLayoutListener(this);
                        scroll.scrollTo(0, desplazamiento);
                    }
                });
        final int id = pantallaId;
        final long[] esperas = {100, 250, 500, 900, 1500};
        final int[] vez = {0};
        final Runnable poner = new Runnable() {
            @Override
            public void run() {
                if (id != pantallaId) return;
                int n = contenido.getChildCount();
                if (n == 0) return;
                int d = Math.min(indice, n - 1);
                View destino = contenido.getChildAt(d);
                for (int i = 1; i < n; i++) {
                    if (i != d && contenido.getChildAt(i).isAccessibilityFocused()) return;
                }
                if (!destino.isAccessibilityFocused()) {
                    destino.requestFocus();
                    destino.performAccessibilityAction(
                            AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null);
                }
                if (++vez[0] < esperas.length) contenido.postDelayed(this, esperas[vez[0]]);
            }
        };
        contenido.postDelayed(poner, esperas[0]);
    }

    private TextView texto(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(18);
        t.setPadding(0, 0, 0, dp(10));
        contenido.addView(t);
        return t;
    }

    private TextView encabezado(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(21);
        t.setAccessibilityHeading(true);
        t.setPadding(0, dp(18), 0, dp(6));
        contenido.addView(t);
        return t;
    }

    private Button boton(String s, final Runnable accion) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(18);
        b.setOnClickListener(v -> {
            marcarToque(v);
            accion.run();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        contenido.addView(b, lp);
        return b;
    }

    private CheckBox casilla(String s, boolean marcada, final Consumer<Boolean> alCambiar) {
        CheckBox c = new CheckBox(this);
        c.setText(s);
        c.setTextSize(18);
        c.setChecked(marcada);
        c.setOnCheckedChangeListener((v, m) -> {
            marcarToque(v);
            alCambiar.accept(m);
        });
        contenido.addView(c);
        return c;
    }

    /** Un valor con dos botones, uno para bajarlo y otro para subirlo. El valor se lee solo al cambiar. */
    private void ajustador(final String nombre, final IntSupplier valor, final String unidad,
            String txtBajar, String txtSubir, final Runnable bajar, final Runnable subir,
            final Runnable alCambiar) {
        final TextView t = texto(nombre + ": " + valor.getAsInt() + unidad + ".");
        t.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton(txtBajar, () -> {
            bajar.run();
            t.setText(nombre + ": " + valor.getAsInt() + unidad + ".");
            if (alCambiar != null) alCambiar.run();
        });
        boton(txtSubir, () -> {
            subir.run();
            t.setText(nombre + ": " + valor.getAsInt() + unidad + ".");
            if (alCambiar != null) alCambiar.run();
        });
    }

    /** Un botón que pasa por varias opciones cada vez que se toca. */
    private void ciclo(final String titulo, final String[] opciones, final IntSupplier actual,
            final IntConsumer cambiar) {
        final Button[] b = new Button[1];
        b[0] = boton(titulo + ": " + opciones[actual.getAsInt()] + ". Toca para cambiar.", () -> {
            cambiar.accept((actual.getAsInt() + 1) % opciones.length);
            b[0].setText(titulo + ": " + opciones[actual.getAsInt()] + ". Toca para cambiar.");
            b[0].announceForAccessibility(opciones[actual.getAsInt()]);
        });
    }

    private EditText campoNombre(String etiqueta, String valor) {
        TextView t = texto(etiqueta);
        EditText e = new EditText(this);
        e.setId(View.generateViewId());
        e.setText(valor);
        e.setTextSize(18);
        e.setSingleLine(true);
        e.setHint(etiqueta);
        t.setLabelFor(e.getId());
        contenido.addView(e, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return e;
    }

    /** Un cuadro de texto de varias líneas. Cada cambio se avisa enseguida, sin botón de guardar. */
    private EditText campoMultilinea(String etiqueta, String valor, int maximo,
            final Consumer<String> alCambiar) {
        TextView t = texto(etiqueta);
        EditText e = new EditText(this);
        e.setId(View.generateViewId());
        e.setText(valor == null ? "" : valor);
        e.setTextSize(18);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        e.setMinLines(2);
        e.setMaxLines(6);
        e.setHint(etiqueta);
        e.setFilters(new InputFilter[] {new InputFilter.LengthFilter(maximo)});
        t.setLabelFor(e.getId());
        e.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
                // no hace falta
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                // no hace falta
            }

            @Override
            public void afterTextChanged(Editable s) {
                alCambiar.accept(s.toString());
            }
        });
        contenido.addView(e, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return e;
    }

    private void aviso(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }

    private void abrir(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            aviso("No encontré una aplicación para abrir este enlace.");
        }
    }

    private File cache(String nombre) {
        return new File(getCacheDir(), nombre);
    }

    private void limpiarCache() {
        File[] l = getCacheDir().listFiles();
        if (l == null) return;
        for (File f : l) {
            String n = f.getName();
            if (n.endsWith(".pcm") || n.endsWith(".m4a") || n.endsWith(".wav") || n.endsWith(".mp4")
                    || n.endsWith(".aac")) {
                f.delete();
            }
        }
    }

    private static String textoDuracion(long s) {
        long h = s / 3600;
        long m = (s % 3600) / 60;
        long r = s % 60;
        List<String> p = new ArrayList<>();
        if (h > 0) p.add(h + (h == 1 ? " hora" : " horas"));
        if (m > 0) p.add(m + (m == 1 ? " minuto" : " minutos"));
        if (r > 0 || p.isEmpty()) p.add(r + (r == 1 ? " segundo" : " segundos"));
        if (p.size() == 1) return p.get(0);
        if (p.size() == 2) return p.get(0) + " y " + p.get(1);
        return p.get(0) + ", " + p.get(1) + " y " + p.get(2);
    }

    private static String duracion(long marcos) {
        return textoDuracion(marcos / Audio.HZ);
    }

    private static String nombreArchivo(String s, String porDefecto) {
        String n = s == null ? "" : s.trim().replaceAll("[\\\\/:*?\"<>|]", "-");
        while (n.endsWith(".")) n = n.substring(0, n.length() - 1).trim();
        return n.isEmpty() ? porDefecto : n;
    }

    private String textoError(Throwable e) {
        String m = e.getMessage();
        if (e instanceof OutOfMemoryError) {
            return "Se acabó la memoria del teléfono. Cierra otras aplicaciones e inténtalo de nuevo.";
        }
        if (m != null && (m.contains("ENOSPC") || m.toLowerCase().contains("no space"))) {
            return "No hay espacio suficiente en el teléfono. Libera espacio e inténtalo de nuevo.";
        }
        return m == null ? e.toString() : m;
    }

    // ---------- Voz del asistente ----------

    private boolean asistente() {
        return prefs.getBoolean("asistente_activo", true);
    }

    private boolean vozAsistente() {
        return prefs.getBoolean("voz_asistente", true);
    }

    private void iniciarTts() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        ttsListo = false;
        final String motor = prefs.getString("tts_motor", "");
        final TextToSpeech[] ref = new TextToSpeech[1];
        final TextToSpeech nuevo = new TextToSpeech(this, status -> {
            TextToSpeech t = ref[0];
            if (t == null || t != tts) return;
            if (status == TextToSpeech.SUCCESS) {
                Voces.aplicar(t, prefs);
                ttsListo = true;
            } else if (!motor.isEmpty()) {
                aviso("El motor de voz elegido no pudo iniciarse. Elige otro en Asistente y voz.");
            }
        }, motor.isEmpty() ? null : motor);
        ref[0] = nuevo;
        tts = nuevo;
    }

    /** Habla con la voz del asistente. Con forzar se oye aunque la voz esté desactivada. */
    private void habla(String frase, boolean forzar) {
        if (!forzar && (callado || !(asistente() && vozAsistente()))) return;
        if (ttsListo && tts != null) {
            tts.speak(frase, TextToSpeech.QUEUE_FLUSH, null, "asistente");
        } else if (forzar) {
            aviso("La voz del teléfono aún no está lista.");
        }
    }

    private void guia(String frase) {
        habla(frase, false);
    }

    // ---------- Selección de archivos ----------

    private void elegirArchivo(final int pedido, final String tipo, final boolean varios,
            final Consumer<List<Uri>> alElegir) {
        final boolean esAudio = "audio/*".equals(tipo);
        final boolean esVideo = "video/*".equals(tipo);
        if (!esAudio && !esVideo) {
            elegirEnArchivos(pedido, tipo, varios, alElegir);
            return;
        }
        // Desde la versión 1.9, lo que la aplicación guardó hace poco se elige sin buscarlo en las
        // carpetas.
        final List<Recientes.Pieza> recientes = Recientes.lista(this, esVideo);
        final List<String> opciones = new ArrayList<>();
        final List<Integer> acciones = new ArrayList<>(); // 0 recientes, 1 lista de audios, 2 archivos
        if (!recientes.isEmpty()) {
            opciones.add(esVideo ? "Videos que guardó esta aplicación hace poco"
                    : "Audios que guardó esta aplicación hace poco");
            acciones.add(0);
        }
        // Desde la versión 1.3 un audio también se puede elegir de la lista de audios del teléfono, y
        // desde la 2.4 un video de la lista de videos.
        opciones.add(esVideo ? "Lista de videos del teléfono: todos o por carpetas"
                : "Lista de audios del teléfono: todos o por carpetas");
        acciones.add(1);
        opciones.add("Por fecha: hoy, ayer o el día que quieras");
        acciones.add(3);
        opciones.add("Archivos: las carpetas del teléfono");
        acciones.add(2);
        if (opciones.size() == 1) {
            elegirEnArchivos(pedido, tipo, varios, alElegir);
            return;
        }
        final Runnable alternativa = () -> elegirEnArchivos(pedido, tipo, varios, alElegir);
        new AlertDialog.Builder(this)
                .setTitle("¿De dónde quieres elegir " + (esVideo ? (varios ? "los videos?" : "el video?")
                        : (varios ? "los audios?" : "el audio?")))
                .setItems(opciones.toArray(new String[0]), (d, cual) -> {
                    int accion = acciones.get(cual);
                    if (accion == 0) {
                        elegirReciente(recientes, esVideo, varios, alElegir, alternativa);
                    } else if (accion == 1) {
                        abrirListaAudios(esVideo, varios, alElegir, alternativa);
                    } else if (accion == 3) {
                        abrirListaAudios(esVideo, varios, alElegir, alternativa, true);
                    } else {
                        alternativa.run();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /** Elige entre los archivos que guardó la aplicación hace poco, del más nuevo al más antiguo. */
    private void elegirReciente(final List<Recientes.Pieza> lista, final boolean video,
            final boolean varios, final Consumer<List<Uri>> alElegir, final Runnable otraForma) {
        final String[] nombres = new String[lista.size()];
        for (int i = 0; i < nombres.length; i++) {
            Recientes.Pieza p = lista.get(i);
            nombres[i] = p.nombre + ", " + Recientes.hace(p.cuando);
        }
        final String titulo = video ? "Videos guardados hace poco" : "Audios guardados hace poco";
        if (!varios) {
            new AlertDialog.Builder(this)
                    .setTitle(titulo)
                    .setItems(nombres, (d, cual) -> {
                        List<Uri> uno = new ArrayList<>();
                        uno.add(lista.get(cual).uri);
                        alElegir.accept(uno);
                    })
                    .setNegativeButton("Cancelar", null)
                    .setNeutralButton("Buscar en archivos", (d, w) -> otraForma.run())
                    .show();
            return;
        }
        final boolean[] marcados = new boolean[nombres.length];
        new AlertDialog.Builder(this)
                .setTitle(titulo + ". Marca los que quieras")
                .setMultiChoiceItems(nombres, marcados, (d, cual, m) -> marcados[cual] = m)
                .setPositiveButton("Listo", (d, w) -> {
                    List<Uri> elegidos = new ArrayList<>();
                    for (int i = 0; i < marcados.length; i++) {
                        if (marcados[i]) elegidos.add(lista.get(i).uri);
                    }
                    if (elegidos.isEmpty()) {
                        aviso("No marcaste ningún archivo.");
                    } else {
                        alElegir.accept(elegidos);
                    }
                })
                .setNegativeButton("Cancelar", null)
                .setNeutralButton("Buscar en archivos", (d, w) -> otraForma.run())
                .show();
    }

    private void elegirEnArchivos(int pedido, String tipo, boolean varios,
            Consumer<List<Uri>> alElegir) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        if ("audio/*".equals(tipo)) {
            // Algunos teléfonos marcan los M4A y otros audios como video, o sin tipo conocido: se
            // muestran también, para que ningún archivo aparezca deshabilitado. De un video se usa
            // solo el sonido, y si un archivo no se puede leer se avisa con un mensaje claro.
            i.setType("*/*");
            i.putExtra(Intent.EXTRA_MIME_TYPES, new String[] {"audio/*", "video/*", "application/ogg",
                "application/octet-stream"});
        } else {
            i.setType(tipo);
        }
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        if (varios) i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        pedidoActual = pedido;
        alSeleccionar = alElegir;
        try {
            startActivityForResult(i, pedido);
        } catch (ActivityNotFoundException e) {
            aviso("No encontré un selector de archivos en el teléfono.");
        }
    }

    /**
     * Pregunta si las imágenes se eligen de Fotos (la galería, que deja marcar varias a la vez) o de
     * Archivos (las carpetas del teléfono). Sugerencia de Karime.
     */
    private void elegirOrigenImagenes(final Consumer<List<Uri>> alElegir) {
        elegirOrigenImagenes(true, alElegir);
    }

    private void elegirOrigenImagenes(final boolean varias, final Consumer<List<Uri>> alElegir) {
        final String[] opciones = varias ? new String[] {
            "Fotos: la galería del teléfono, cómoda para elegir varias a la vez",
            "Archivos: las carpetas del teléfono",
            "Una carpeta entera: se agregan todas sus imágenes, en orden de nombre. En Android 11 o "
                    + "más no deja elegir la carpeta Descargas completa, pero sí una carpeta dentro "
                    + "de ella",
            "Por fecha: hoy, ayer o el día que quieras"} : new String[] {
            "Fotos: la galería del teléfono",
            "Archivos: las carpetas del teléfono",
            "Por fecha: hoy, ayer o el día que quieras"};
        new AlertDialog.Builder(this)
                .setTitle("¿De dónde quieres elegir las imágenes?")
                .setItems(opciones, (d, cual) -> {
                    if (cual == 0) elegirFotos(varias, alElegir);
                    else if (cual == 1) elegirArchivo(PEDIDO_IMAGENES, "image/*", varias, alElegir);
                    else if (varias && cual == 2) elegirCarpeta(false, alElegir);
                    else fotosPorFecha(varias, alElegir);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /** Abre la galería de fotos. Si el teléfono no tiene una, abre las carpetas. */
    private void elegirFotos(final boolean varias, final Consumer<List<Uri>> alElegir) {
        Intent i;
        if (Build.VERSION.SDK_INT >= 33) {
            i = new Intent(MediaStore.ACTION_PICK_IMAGES);
            if (varias) i.putExtra(MediaStore.EXTRA_PICK_IMAGES_MAX, MediaStore.getPickImagesMaxLimit());
        } else {
            i = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            i.setType("image/*");
            if (varias) i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        }
        pedidoActual = PEDIDO_FOTOS;
        alSeleccionar = alElegir;
        try {
            startActivityForResult(i, PEDIDO_FOTOS);
        } catch (ActivityNotFoundException e) {
            aviso("No encontré una galería de fotos en el teléfono. Abro las carpetas.");
            elegirArchivo(PEDIDO_IMAGENES, "image/*", varias, alElegir);
        }
    }

    // ---------- Una carpeta entera de fotos (versión 1.2) ----------

    /** Abre el selector de carpetas y, con la carpeta elegida, ofrece agregar todas sus imágenes. */
    private void elegirCarpeta(final boolean videos, final Consumer<List<Uri>> alElegir) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
        pedidoActual = PEDIDO_CARPETA;
        alSeleccionar = arbol -> leerCarpeta(arbol.get(0), videos, alElegir);
        try {
            startActivityForResult(i, PEDIDO_CARPETA);
        } catch (ActivityNotFoundException e) {
            alSeleccionar = null;
            aviso("No encontré un selector de carpetas en el teléfono. Elige "
                    + (videos ? "los videos" : "las imágenes") + " de otra forma.");
        }
    }

    private void leerCarpeta(final Uri arbol, final boolean videos,
            final Consumer<List<Uri>> alElegir) {
        final boolean[] cancelado = {false};
        final AlertDialog espera = new AlertDialog.Builder(this)
                .setTitle("Leyendo la carpeta")
                .setMessage("Estoy buscando " + (videos ? "los videos" : "las imágenes")
                        + " de la carpeta. Un momento.")
                .setNegativeButton("Cancelar", (d, w) -> cancelado[0] = true)
                .setCancelable(false)
                .create();
        espera.show();
        new Thread(() -> {
            Carpeta.Resultado res = null;
            String error = null;
            try {
                res = Carpeta.leer(this, arbol, videos, cancelado);
            } catch (Throwable e) {
                Registro.error("leer una carpeta", e);
                error = textoError(e);
            }
            final Carpeta.Resultado r = res;
            final String falla = error;
            runOnUiThread(() -> {
                try {
                    espera.dismiss();
                } catch (Exception ignorada) {
                    // la pantalla ya no existe
                }
                if (cancelado[0] || isFinishing() || isDestroyed()) return;
                if (falla != null) {
                    aviso("No pude leer la carpeta. " + falla);
                    return;
                }
                String nombre = r.nombre.isEmpty() ? "" : " «" + r.nombre + "»";
                String uno = videos ? "video" : "imagen";
                String muchos = videos ? "videos" : "imágenes";
                if (r.archivos.isEmpty()) {
                    aviso("No encontré " + muchos + " en la carpeta" + nombre + "."
                            + (r.subcarpetas > 0 ? " Tiene " + r.subcarpetas
                            + (r.subcarpetas == 1 ? " subcarpeta" : " subcarpetas")
                            + ": elige una de ellas." : ""));
                    return;
                }
                int n = r.archivos.size();
                String t = "Encontré " + n + " " + (n == 1 ? uno : muchos) + " en la carpeta"
                        + nombre + ". Se agregan en orden de nombre, y después puedes cambiar su orden.";
                if (r.recortado) {
                    t += " La carpeta tiene " + r.total + ", pero se agregan solo "
                            + (videos ? "los primeros " + Carpeta.MAX_VIDEOS
                            : "las primeras " + Carpeta.MAX_IMAGENES) + ".";
                }
                if (r.subcarpetas > 0) {
                    t += " No se incluye lo que está en sus subcarpetas.";
                }
                String si = n == 1 ? "Agregar " + (videos ? "el video" : "la imagen")
                        : "Agregar " + (videos ? "los " : "las ") + n + " " + muchos;
                new AlertDialog.Builder(this)
                        .setTitle("Agregar " + (videos ? "los videos" : "las imágenes")
                                + " de la carpeta")
                        .setMessage(t)
                        .setPositiveButton(si, (d, w) -> alElegir.accept(r.archivos))
                        .setNegativeButton("Cancelar", null)
                        .show();
            });
        }).start();
    }

    @Override
    protected void onActivityResult(int pedido, int resultado, Intent datos) {
        super.onActivityResult(pedido, resultado, datos);
        if (pedido == PEDIDO_PANTALLA) {
            if (resultado != RESULT_OK || datos == null) {
                aviso("No se empezó a grabar: hace falta que aceptes el aviso de Android.");
                return;
            }
            ServicioPantalla.iniciar(this, resultado, datos, gpSonido == 0
                    && checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED);
            aviso("Grabando la pantalla. Para terminar, vuelve a Estudio o abre las "
                    + "notificaciones y toca Detener y guardar.");
            contenido.postDelayed(this::gpPantalla, 800);
            return;
        }
        if (pedido == PEDIDO_DICTADO) {
            Consumer<String> oir = alDictar;
            alDictar = null;
            if (oir == null || resultado != RESULT_OK || datos == null) return;
            ArrayList<String> oido = datos.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (oido != null && !oido.isEmpty() && oido.get(0) != null
                    && !oido.get(0).trim().isEmpty()) {
                oir.accept(oido.get(0).trim());
            } else {
                aviso("No te escuché. Inténtalo de nuevo.");
            }
            return;
        }
        if (alSeleccionar == null && resultado == RESULT_OK && pedido >= PEDIDO_VOZ
                && (pedido <= PEDIDO_FOTOS
                || pedido == PEDIDO_CARPETA
                || pedido == PEDIDO_PAUSAS
                || pedido == PEDIDO_AMPLIFICAR
                || pedido == PEDIDO_TONO
                || pedido == PEDIDO_DESVANECER
                || pedido == PEDIDO_RUIDO
                || pedido == PEDIDO_CONVERTIR
                || pedido == PEDIDO_REPRODUCIR
                || (pedido >= PEDIDO_RECORTE && pedido <= PEDIDO_VELOCIDAD))) {
            aviso("La aplicación se reinició mientras elegías el archivo. Vuelve a elegirlo, por favor.");
            return;
        }
        if (pedido != pedidoActual || alSeleccionar == null) return;
        if (resultado != RESULT_OK || datos == null) return;
        List<Uri> uris = new ArrayList<>();
        ClipData cd = datos.getClipData();
        if (cd != null) {
            for (int i = 0; i < cd.getItemCount(); i++) {
                Uri u = cd.getItemAt(i).getUri();
                if (u != null) uris.add(u);
            }
        } else if (datos.getData() != null) {
            uris.add(datos.getData());
        }
        if (uris.isEmpty()) return;
        for (Uri u : uris) {
            try {
                getContentResolver().takePersistableUriPermission(u,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignorada) {
                // no todos los proveedores lo permiten; basta con el permiso temporal
            }
        }
        Consumer<List<Uri>> a = alSeleccionar;
        alSeleccionar = null;
        a.accept(uris);
    }

    private String nombreDe(Uri u) {
        try (Cursor q = getContentResolver().query(u, new String[] {OpenableColumns.DISPLAY_NAME},
                null, null, null)) {
            if (q != null && q.moveToFirst()) {
                String n = q.getString(0);
                if (n != null && !n.isEmpty()) return n;
            }
        } catch (Exception ignorada) {
            // se usa un nombre genérico
        }
        String s = u.getLastPathSegment();
        return s == null ? "archivo" : s;
    }

    // ---------- Trabajos largos ----------

    private interface Trabajo {
        void hacer(Audio.Progreso p, Audio.Cancelado c) throws Exception;
    }

    private void soltarBloqueo() {
        try {
            if (bloqueo != null && bloqueo.isHeld()) bloqueo.release();
        } catch (Exception ignorada) {
            // nada
        }
        bloqueo = null;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private static Audio.Progreso escalar(final Audio.Progreso p, final int ini, final int fin) {
        return v -> p.porcentaje(ini + v * (fin - ini) / 100);
    }

    /** Muestra una pantalla de avance, hace el trabajo en segundo plano y sigue con ok, atras o un error. */
    private void trabajar(String titulo, String detalle, final Trabajo t, final Runnable ok,
            final Runnable atras) {
        entraTransitoria = true;
        nuevaPantalla(titulo, null);
        cancelar = false;
        texto(detalle);
        estadoTrabajo = texto("Avance: 0 por ciento.");
        estadoTrabajo.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        final TextView estado = estadoTrabajo;
        final Runnable cancelarYa = () -> {
            cancelar = true;
            estado.setText("Cancelando, un momento.");
        };
        volver = cancelarYa;
        boton("Cancelar", cancelarYa);
        guia(titulo + ". " + detalle);

        try {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            bloqueo = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "estudio:trabajo");
            bloqueo.acquire(4L * 60 * 60 * 1000);
        } catch (Exception ignorada) {
            // se sigue sin el bloqueo
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        // Versión 2.18: el trabajo sigue aunque se usen otras aplicaciones.
        ServicioTrabajo.iniciar(this, titulo);

        final int id = pantallaId;
        final int[] ultimo = {-100};
        new Thread(() -> {
            String error = null;
            boolean cancelado = false;
            try {
                t.hacer(pct -> {
                    if (pct / 10 != ultimo[0] / 10 || pct >= 100) {
                        ultimo[0] = pct;
                        runOnUiThread(() -> {
                            if (bloqueo != null) ServicioTrabajo.avance(pct);
                            if (id == pantallaId && !cancelar) {
                                estado.setText("Avance: " + pct + " por ciento.");
                            }
                        });
                    }
                }, () -> cancelar);
            } catch (Audio.Cancelacion e) {
                cancelado = true;
            } catch (Throwable e) {
                error = textoError(e);
                Registro.error("el trabajo «" + titulo + "»", e);
            }
            final boolean fueCancelado = cancelado;
            final String falla = error;
            runOnUiThread(() -> {
                soltarBloqueo();
                ServicioTrabajo.terminar();
                if (isFinishing() || isDestroyed()) return;
                // Si la persona está en otra aplicación, se avisa con una notificación y la voz del
                // asistente no habla encima de lo que esté haciendo.
                callado = enPausa;
                if (enPausa && !fueCancelado) {
                    ServicioTrabajo.avisarFin(this, (falla == null ? "Terminó: " : "No se pudo completar: ")
                            + titulo + ". Toca para volver.");
                }
                if (fueCancelado) {
                    atras.run();
                } else if (falla != null) {
                    mostrarError(falla, atras);
                } else {
                    ok.run();
                }
                callado = false;
            });
        }).start();
    }

    private void mostrarError(String mensaje, Runnable atras) {
        Registro.error("«" + tituloActual + "»", mensaje);
        pantallaError(mensaje, atras);
    }

    /** La pantalla del error, sin volver a anotarlo: también se usa al regresar del informe. */
    private void pantallaError(final String mensaje, final Runnable atras) {
        nuevaPantalla("No se pudo completar", atras);
        texto(mensaje);
        boton("Volver", atras);
        boton("Ver el informe del error, para revisarlo y enviarlo", () ->
                mostrarVistaInforme(() -> pantallaError(mensaje, atras)));
        guia("No se pudo completar. " + mensaje);
    }

    /** Lee un audio y lo deja listo para trabajar; al terminar avisa con el número de marcos. */
    private void prepararAudio(final Uri u, final String nombre, final File pcm,
            final LongConsumer alListo, final Runnable atras) {
        // Se lee a un archivo aparte: si falla o se cancela, el audio anterior se conserva.
        final File nuevo = new File(pcm.getParentFile(), pcm.getName().replace(".pcm", "_n.pcm"));
        trabajar("Preparando el audio",
                "Estoy leyendo " + nombre + ". Mantén la aplicación abierta hasta que termine.",
                (p, c) -> {
                    nuevo.delete();
                    try {
                        Audio.decodificar(this, u, nuevo, p, c);
                    } catch (Audio.Cancelacion e) {
                        nuevo.delete();
                        throw e;
                    } catch (Exception e) {
                        nuevo.delete();
                        throw new Exception("No pude leer el archivo " + nombre + ". " + textoError(e));
                    }
                },
                () -> {
                    pcm.delete();
                    if (!nuevo.renameTo(pcm)) {
                        mostrarError("No pude guardar el audio preparado. Revisa el espacio del "
                                + "teléfono.", atras);
                        return;
                    }
                    alListo.accept(pcm.length() / Audio.BYTES_MARCO);
                },
                atras);
    }

    // ---------- Vista previa ----------

    private void detenerVista() {
        detenerEscucha();
        if (pista != null) {
            try {
                pista.stop();
            } catch (Exception ignorada) {
                // nada
            }
            try {
                pista.release();
            } catch (Exception ignorada) {
                // nada
            }
            pista = null;
        }
    }

    private void reproducir(short[] datos, final Runnable alTerminar) {
        detenerVista();
        if (datos.length < 2) {
            alTerminar.run();
            return;
        }
        final int marcos = datos.length / 2;
        final AudioTrack t = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(new AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(Audio.HZ)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build())
                .setBufferSizeInBytes(datos.length * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build();
        t.write(datos, 0, datos.length);
        t.setNotificationMarkerPosition(Math.max(1, marcos - 1));
        t.setPlaybackPositionUpdateListener(new AudioTrack.OnPlaybackPositionUpdateListener() {
            @Override
            public void onMarkerReached(AudioTrack a) {
                if (pista == t) alTerminar.run();
            }

            @Override
            public void onPeriodicNotification(AudioTrack a) {
                // no hace falta
            }
        });
        pista = t;
        t.play();
    }

    // ---------- Menú y pantallas generales ----------

    private void mostrarMenu() {
        nuevaPantalla("Estudio Café Tecnológico", null);
        texto("Edita audio y video con un asistente que te guía paso a paso, o por tu cuenta en "
                + "modo manual. Gratuito y de código abierto. Las funciones con Gemini usan tu propia "
                + "clave gratuita de Google.");
        texto("Modo actual: " + (asistente() ? "con asistente" : "manual, sin asistente") + ".");
        boton("Grabar un audio con el micrófono", () -> entrar(this::grInicio, this::grManual));
        boton("Mezclar audio con música de fondo", () -> entrar(this::mzInicio, this::mzManual));
        boton("Crear video con audio e imágenes", () -> entrar(this::vdInicio, this::vdManual));
        botonRecuperar();
        boton("Describir una imagen y hacerle preguntas", () -> entrar(this::dsInicio, this::dsManual));
        boton("Cámara con guía: foto, video o documento", this::cmAbrir);
        boton("Encontrar un objeto con Gemini en vivo (experimental)", this::obAbrir);
        boton("Poner un sticker o marca de agua en un video", this::maInicio);
        boton("Marca de agua en una o varias fotos", this::mfPantalla);
        boton("Marca de agua sonora en un video", this::msPantalla);
        boton("Cambiar el fondo de una foto de perfil", () -> entrar(this::fpInicio, this::fpManual));
        boton("Juntar a dos personas en una foto", () -> entrar(this::mjInicio, this::mjManual));
        boton("Agregar un audio a un video del teléfono", () -> entrar(this::avInicio, this::avManual));
        boton("Poner un audio antes o después de un video, sin mezclarlos", () ->
                entrar(this::axInicio, this::axInicio));
        boton("Convertir un video en audio", () -> entrar(this::eaInicio, this::eaManual));
        boton("Taller de video: varios cambios seguidos a un video", () ->
                entrar(this::twInicio, this::twInicio));
        boton("Recortar un video", () -> entrar(this::rvInicio, this::rvManual));
        boton("Poner una foto en un tramo de un video", () -> entrar(this::fvInicio, this::fvManual));
        boton("Describir un video y hacerle preguntas", () -> entrar(this::dxInicio, this::dxManual));
        boton("Dividir un video en partes", () -> entrar(this::dvInicio, this::dvManual));
        boton("Duplicar un fragmento de un video", () -> entrar(this::dqInicio, this::dqManual));
        boton("Cambiar el fondo detrás de la persona en un video", () ->
                entrar(this::fdvInicio, this::fdvManual));
        boton("Pasar un video de horizontal a vertical, o de vertical a horizontal", () ->
                entrar(this::hvInicio, this::hvManual));
        boton("Poner texto sobre un video", () -> entrar(this::txInicio, this::txManual));
        boton("Subtítulos automáticos para un video", () -> entrar(this::sbInicio, this::sbManual));
        boton("Cambiar la velocidad de un video", () -> entrar(this::svInicio, this::svManual));
        boton("Subir el volumen de un video", () -> entrar(this::voInicio, this::voManual));
        boton("Cambiar el tono del sonido de un video", () -> entrar(this::tvInicio, this::tvManual));
        boton("Reducir el ruido de fondo de un video", () -> entrar(this::nvInicio, this::nvManual));
        boton("Poner una imagen al final de un video", () -> entrar(this::fiInicio, this::fiManual));
        boton("Logo al final de un video, con sonido y brillo", this::lgPantalla);
        boton("Grabar la pantalla", this::gpPantalla);
        boton("Revisar un video para Instagram y Facebook", () -> entrar(this::igInicio, this::igManual));
        boton("Agregar efectos de sonido a un video", () -> entrar(this::evInicio, this::evManual));
        boton("Reproducir un audio o un video", this::menuReproducir);
        boton("Afinador de guitarra", this::afAbrir);
        boton("Convertir un audio a otro formato (MP3, M4A, WAV u OGG)", () ->
                entrar(this::cfInicio, this::cfManual));
        boton("Reducir el ruido de fondo de un audio", () -> entrar(this::rrInicio, this::rrManual));
        boton("Lista de audios del teléfono", this::menuListaAudios);
        boton("Lista de videos del teléfono", this::menuListaVideos);
        boton("Desvanecer el inicio y el final de un audio", () ->
                entrar(this::fdInicio, this::fdManual));
        boton("Quitar los silencios largos de un audio", () ->
                entrar(this::sqInicio, this::sqManual));
        boton("Agregar efectos de sonido propios a un audio (Mis efectos)", () ->
                entrar(this::efInicio, this::efManual));
        boton("Crear un efecto de sonido con ElevenLabs", () -> entrar(this::gsInicio, this::gsManual));
        boton("Unir videos del teléfono", () -> entrar(this::uvInicio, this::uvManual));
        boton("Poner un video dentro de otro", () -> entrar(this::icInicio, this::icInicio));
        boton("Cambiar la voz de un audio con efectos y ecualizador", () ->
                entrar(this::vzInicio, this::vzManual));
        boton("Taller de audio: varios cambios seguidos a un audio", () ->
                entrar(this::tlInicio, this::tlInicio));
        boton("Recortar un audio", () -> entrar(this::rcInicio, this::rcManual));
        boton("Insertar pausas en un audio", () -> entrar(this::ipInicio, this::ipManual));
        boton("Unir audios en uno solo", () -> entrar(this::uaInicio, this::uaManual));
        boton("Cambiar la velocidad de un audio", () -> entrar(this::vvInicio, this::vvManual));
        boton("Subir el volumen de un audio (amplificador)", () ->
                entrar(this::amInicio, this::amManual));
        boton("Nivelar el volumen de una carpeta de audios", this::lvPantalla);
        boton("Cambiar el tono de un audio", () -> entrar(this::taInicio, this::taManual));
        boton("Transcribir un audio a texto", () -> entrar(this::trInicio, this::trManual));
        boton("Separar voz e instrumentos", this::xpInicio);
        boton("Proyectos de video guardados", this::mostrarProyectos);
        boton("Guía de la aplicación: pregúntale a Gemini", this::gaPantalla);
        boton("Comando de voz: abrir archivos y más", this::mostrarComandos);
        boton("Clave de Gemini", () -> mostrarClave(this::mostrarMenu, this::mostrarMenu));
        boton("Asistente y voz", this::mostrarAsistente);
        boton("Nuestros canales", this::mostrarCanales);
        boton("Buscar actualizaciones", this::buscarActualizaciones);
        boton("Acerca de", this::mostrarAcerca);
    }

    // ---------- Separar voz e instrumentos (2.11; hasta 6 minutos desde la 2.17) ----------

    private static final int PEDIDO_SEPARAR = 29;
    private static final int XP_MAX_SEG = 360;

    private File xpCarpeta() {
        return new File(getFilesDir(), "modelos");
    }

    private void xpInicio() {
        nuevaPantalla("Separar voz e instrumentos", this::mostrarMenu);
        String t = "Separa una canción en voz, sin voz, batería, bajo y otros instrumentos, dentro del "
                + "teléfono, sin internet. El máximo es de 6 minutos. Tarda: una canción de 3 minutos "
                + "puede llevar unos 5 minutos, y una de 6, unos 10 o más. Mientras tanto "
                + "puedes usar otras aplicaciones, pero no cierres Estudio. Si puedes, deja el "
                + "teléfono conectado a la corriente. En teléfonos con poca "
                + "memoria puede fallar o cerrar la aplicación.";
        texto(t);
        guia(t);
        if (!Separar.hayModelo(xpCarpeta())) {
            boton("Descargar el modelo, unos 13 MB", this::xpDescargar);
        } else {
            boton("Elegir la canción y separarla", () ->
                    elegirArchivo(PEDIDO_SEPARAR, "audio/*", false, uris -> xpPreparar(uris.get(0))));
            boton("Borrar el modelo descargado", () -> {
                Separar.archivoModelo(xpCarpeta()).delete();
                aviso("Modelo borrado.");
                xpInicio();
            });
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    private void xpDescargar() {
        trabajar("Descargando el modelo", "Son unos 13 megas. Mantén la aplicación abierta.",
                (p, c) -> Separar.descargar(xpCarpeta(), p, c),
                this::xpInicio, this::xpInicio);
    }

    private void xpPreparar(final Uri u) {
        final String nombre = nombreDe(u);
        final File pcm = cache("separar.pcm");
        prepararAudio(u, nombre, pcm, marcos -> {
            if (marcos > (long) XP_MAX_SEG * Audio.HZ) {
                pcm.delete();
                mostrarError("El máximo es de 6 minutos. Elige un audio más corto "
                        + "o recórtalo primero.", this::xpInicio);
                return;
            }
            // Las pistas de trabajo ocupan varias veces el tamaño del audio.
            if (getCacheDir().getUsableSpace() < pcm.length() * 7) {
                long megas = pcm.length() * 7 / 1_000_000;
                pcm.delete();
                mostrarError("No hay espacio suficiente para separar esta canción. Libera al menos "
                        + megas + " megas e inténtalo de nuevo.", this::xpInicio);
                return;
            }
            xpSeparar(pcm, nombre);
        }, this::xpInicio);
    }

    /** Pide una sola vez el permiso para mostrar el avance como notificación (Android 13 o más). */
    private void pedirAvisos() {
        if (Build.VERSION.SDK_INT < 33 || prefs.getBoolean("avisos_pedidos", false)
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) {
            return;
        }
        prefs.edit().putBoolean("avisos_pedidos", true).apply();
        requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, PEDIDO_AVISOS);
    }

    private void xpSeparar(final File pcm, String nombre) {
        pedirAvisos();
        int punto = nombre.lastIndexOf('.');
        final String base = punto > 0 ? nombre.substring(0, punto) : nombre;
        final Uri[] guardados = new Uri[Separar.PISTAS.length];
        final long[] segundos = new long[1];
        trabajar("Separando las pistas",
                "Puedes usar otras aplicaciones; no cierres Estudio. El avance sube a saltos y "
                        + "el primero puede tardar.",
                (p, c) -> {
                    File[] partes = new File[Separar.PISTAS.length];
                    for (int i = 0; i < partes.length; i++) partes[i] = cache("separada_" + i + ".pcm");
                    File m4a = cache("separada.m4a");
                    long antes = System.currentTimeMillis();
                    Registro.evento("Separación: empieza, audio de "
                            + pcm.length() / Audio.BYTES_MARCO / Audio.HZ + " segundos");
                    try {
                        Separar.separar(Separar.archivoModelo(xpCarpeta()), pcm, partes,
                                pct -> p.porcentaje(pct * 9 / 10), c);
                        for (int i = 0; i < partes.length; i++) {
                            m4a.delete();
                            Audio.pcmAM4a(partes[i], m4a, null, c);
                            guardados[i] = Audio.guardar(this, m4a,
                                    Separar.PISTAS[i] + " - " + base + ".m4a", "audio/mp4", false);
                            p.porcentaje(90 + (i + 1) * 2);
                        }
                    } finally {
                        for (File f : partes) f.delete();
                        m4a.delete();
                        pcm.delete();
                    }
                    segundos[0] = (System.currentTimeMillis() - antes) / 1000;
                    Registro.evento("Separación: terminó en " + segundos[0] + " segundos");
                },
                () -> xpResultado(guardados, segundos[0]), this::xpInicio);
    }

    private void xpResultado(final Uri[] guardados, final long segundos) {
        nuevaPantalla("Pistas separadas", this::xpInicio);
        String t = "Listo. Tardó " + segundos + " segundos. Las cinco pistas están en Música, "
                + "carpeta Estudio Cafe Tecnologico.";
        texto(t);
        for (int i = 0; i < guardados.length; i++) {
            final Uri u = guardados[i];
            boton("Escuchar: " + Separar.PISTAS[i], () -> abrirArchivo(u, "audio/mp4"));
        }
        boton("Volver al menú", this::mostrarMenu);
        guia(t);
    }

    /** Abre una función: con advertencia y pasos guiados, o directo en modo manual. */
    private void entrar(Runnable guiado, Runnable manual) {
        if (!asistente()) {
            manual.run();
        } else if (prefs.getBoolean("sin_advertencia", false)) {
            guiado.run();
        } else {
            mostrarAdvertencia(guiado, manual);
        }
    }

    private void empezar(Runnable guiado, Runnable manual) {
        if (asistente()) guiado.run();
        else manual.run();
    }

    private void mostrarAdvertencia(final Runnable guiado, final Runnable manual) {
        nuevaPantalla("Antes de usar el asistente", this::mostrarMenu);
        String t = "El asistente habla con la voz del teléfono. Si usas un lector de pantalla, las "
                + "dos voces pueden hablar a la vez y no entenderse. Para evitarlo, puedes elegir "
                + "una voz distinta a la de tu lector en Asistente y voz, bajar la velocidad, o "
                + "continuar sin que el asistente hable: los pasos se seguirán mostrando en "
                + "pantalla para tu lector. También puedes trabajar en modo manual, con todas las "
                + "opciones en una sola pantalla.";
        texto(t);
        guia(t);
        final boolean[] noMostrar = {false};
        casilla("No volver a mostrar esta advertencia", false, m -> noMostrar[0] = m);
        final Runnable guardar = () -> {
            if (noMostrar[0]) prefs.edit().putBoolean("sin_advertencia", true).apply();
        };
        boton("Entendido, continuar con el asistente", () -> {
            guardar.run();
            guiado.run();
        });
        boton("Continuar con el asistente, pero sin que hable", () -> {
            guardar.run();
            prefs.edit().putBoolean("voz_asistente", false).apply();
            guiado.run();
        });
        boton("Usar el modo manual", () -> {
            guardar.run();
            prefs.edit().putBoolean("asistente_activo", false).apply();
            aviso("Modo manual activado. Puedes volver a activar el asistente en Asistente y voz.");
            manual.run();
        });
        boton("Volver al menú", this::mostrarMenu);
    }

    private void mostrarCanales() {
        nuevaPantalla("Nuestros canales", this::mostrarMenu);
        texto("Únete a la comunidad de Café Tecnológico.");
        boton("Canal de YouTube", () -> abrir(URL_YOUTUBE));
        boton("Canal de Telegram", () -> abrir(URL_TELEGRAM));
        boton("Grupo de WhatsApp", () -> abrir(URL_WHATSAPP));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void mostrarAcerca() {
        nuevaPantalla("Acerca de", this::mostrarMenu);
        texto("Estudio Café Tecnológico, versión " + versionName() + ".");
        texto("Aplicación gratuita y de código abierto, con licencia MIT, creada por "
                + "Café Tecnológico para que editar audio y video sea accesible con lector de pantalla.");
        texto("Consejo: en el administrador de archivos o en la galería de tu teléfono, selecciona "
                + "un audio, un video o varias fotos, toca Compartir y elige Estudio Café Tecnológico "
                + "para abrirlos directo aquí.");
        texto("Consejo: en Comando de voz puedes decir «abrir archivos» para elegir un audio o un "
                + "video sin buscar el botón.");
        texto("Consejo: el botón Más opciones, arriba a la derecha, trae el informe de errores, el "
                + "tema de la aplicación (predeterminado, claro u oscuro), Optimizar para mi teléfono "
                + "y Salir.");
        boton("Licencias y créditos", this::mostrarLicencias);
        boton("Ver el código en GitHub", () -> abrir(URL_REPO));
        boton("Volver al menú", this::mostrarMenu);
    }

    // ---------- Asistente y voz ----------

    private void mostrarAsistente() {
        nuevaPantalla("Asistente y voz", this::mostrarMenu);
        texto("El asistente te guía paso a paso en cada función y habla con la voz del teléfono. "
                + "Aquí eliges si lo usas, si habla, y con qué voz y velocidad.");
        casilla("Usar el asistente con pasos guiados. Si lo desactivas, trabajas en modo manual.",
                asistente(), m -> prefs.edit().putBoolean("asistente_activo", m).apply());
        casilla("Que el asistente hable con la voz elegida", vozAsistente(),
                m -> prefs.edit().putBoolean("voz_asistente", m).apply());
        casilla("Mostrar una advertencia antes de usar el asistente",
                !prefs.getBoolean("sin_advertencia", false),
                m -> prefs.edit().putBoolean("sin_advertencia", !m).apply());

        encabezado("Voz elegida");
        texto("Motor de voz: " + Voces.nombreMotor(this, prefs.getString("tts_motor", "")) + ".");
        String idioma = prefs.getString("tts_idioma_nombre", "");
        texto("Idioma: " + (idioma.isEmpty() ? "español, automático" : idioma) + ".");
        String voz = prefs.getString("tts_voz_nombre", "");
        texto("Voz: " + (voz.isEmpty() ? "la predeterminada del idioma" : voz) + ".");
        boton("Elegir el motor de voz", this::mostrarMotores);
        boton("Elegir el idioma y la voz", this::mostrarIdiomas);

        encabezado("Velocidad");
        ajustador("Velocidad de la voz", () -> prefs.getInt("tts_vel", 100), " por ciento",
                "Hablar más lento", "Hablar más rápido",
                () -> cambiarVelocidad(-Voces.VEL_PASO), () -> cambiarVelocidad(Voces.VEL_PASO),
                () -> habla("Así suena esta velocidad.", true));
        boton("Probar la voz del asistente", () -> habla(
                "Hola, soy el asistente de Estudio Café Tecnológico. Te iré guiando paso a paso.",
                true));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void cambiarVelocidad(int delta) {
        int v = prefs.getInt("tts_vel", 100) + delta;
        v = Math.max(Voces.VEL_MIN, Math.min(Voces.VEL_MAX, v));
        prefs.edit().putInt("tts_vel", v).apply();
        if (tts != null && ttsListo) tts.setSpeechRate(v / 100f);
    }

    private void mostrarMotores() {
        nuevaPantalla("Motor de voz", this::mostrarAsistente);
        texto("Elige qué motor de texto a voz usará el asistente. Cada motor trae sus propias voces.");
        boton("El predeterminado del teléfono", () -> elegirMotor("", ""));
        for (final Voces.Motor m : Voces.motores(this)) {
            boton(m.etiqueta, () -> elegirMotor(m.paquete, m.etiqueta));
        }
        boton("Volver", this::mostrarAsistente);
    }

    private void elegirMotor(String paquete, String etiqueta) {
        prefs.edit().putString("tts_motor", paquete)
                .remove("tts_idioma").remove("tts_voz")
                .remove("tts_idioma_nombre").remove("tts_voz_nombre").apply();
        iniciarTts();
        mostrarAsistente();
    }

    private void mostrarIdiomas() {
        nuevaPantalla("Idioma y voz", this::mostrarAsistente);
        texto("Consultando las voces del motor, un momento.");
        final int id = pantallaId;
        Voces.cargar(this, prefs.getString("tts_motor", ""), (idiomas, error) -> {
            if (id != pantallaId) return;
            if (error != null || idiomas == null) {
                mostrarError(error == null ? "No pude consultar las voces." : error,
                        this::mostrarAsistente);
                return;
            }
            mostrarListaIdiomas(idiomas);
        });
    }

    private void mostrarListaIdiomas(final List<Voces.Idioma> idiomas) {
        nuevaPantalla("Elige el idioma", this::mostrarAsistente);
        texto("Los idiomas en español aparecen primero.");
        for (final Voces.Idioma i : idiomas) {
            boton(i.etiqueta, () -> mostrarVocesDe(i, idiomas));
        }
        boton("Volver", this::mostrarAsistente);
    }

    private void mostrarVocesDe(final Voces.Idioma idioma, final List<Voces.Idioma> idiomas) {
        nuevaPantalla("Voces de " + idioma.etiqueta, () -> mostrarListaIdiomas(idiomas));
        if (idioma.voces.isEmpty()) {
            texto("El motor no listó voces para este idioma. Se usará su voz predeterminada.");
        }
        boton("Voz predeterminada de este idioma", () -> elegirVoz(idioma, null));
        for (final Voces.Voz v : idioma.voces) {
            boton(v.etiqueta, () -> elegirVoz(idioma, v));
        }
        boton("Volver a los idiomas", () -> mostrarListaIdiomas(idiomas));
    }

    private void elegirVoz(Voces.Idioma idioma, Voces.Voz voz) {
        prefs.edit().putString("tts_idioma", idioma.tag)
                .putString("tts_idioma_nombre", idioma.etiqueta)
                .putString("tts_voz", voz == null ? "" : voz.nombre)
                .putString("tts_voz_nombre", voz == null ? "" : voz.etiqueta).apply();
        if (tts != null && ttsListo) Voces.aplicar(tts, prefs);
        mostrarAsistente();
        habla("Así suena la voz elegida.", true);
    }

    // ---------- Recibir archivos con Compartir ----------

    /** Atiende un audio o un video que otra aplicación compartió con Estudio. */
    private void recibirCompartido(Intent in) {
        if (in == null) return;
        String accion = in.getAction();
        boolean uno = Intent.ACTION_SEND.equals(accion);
        boolean varios = Intent.ACTION_SEND_MULTIPLE.equals(accion);
        boolean abrir = Intent.ACTION_VIEW.equals(accion) && in.getData() != null;
        if (!uno && !varios && !abrir) return;
        // Se marca como atendido, para no repetirlo si la pantalla se gira o la aplicación se recrea.
        setIntent(new Intent(Intent.ACTION_MAIN));
        if (grGrabando() || grEmpezando) {
            aviso("Estás grabando. Cuando termines, vuelve a compartir el archivo.");
            return;
        }
        if (bloqueo != null) {
            aviso("Estoy terminando un trabajo. Cuando acabe, vuelve a compartir el archivo.");
            return;
        }
        final List<Uri> uris = new ArrayList<>();
        if (abrir) uris.add(in.getData());
        try {
            if (uno) {
                Uri u = in.getParcelableExtra(Intent.EXTRA_STREAM);
                if (u != null) uris.add(u);
            } else {
                ArrayList<Uri> l = in.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
                if (l != null) uris.addAll(l);
            }
        } catch (Exception ignorada) {
            // se prueba con los datos del portapapeles del intento
        }
        ClipData cd = in.getClipData();
        if (uris.isEmpty() && cd != null) {
            for (int i = 0; i < cd.getItemCount(); i++) {
                Uri u = cd.getItemAt(i).getUri();
                if (u != null) uris.add(u);
            }
        }
        if (uris.isEmpty()) {
            aviso("No recibí ningún archivo. Compártelo de nuevo desde el administrador de archivos.");
            return;
        }
        final Uri u = uris.get(0);
        final boolean muchos = uris.size() > 1;
        final String nombre = nombreDe(u);
        try {
            getContentResolver().takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignorada) {
            // no todos los proveedores lo permiten; basta con el permiso temporal
        }
        String tipo = in.getType();
        try {
            String real = getContentResolver().getType(u);
            if (real != null && !real.isEmpty()) tipo = real;
        } catch (Exception ignorada) {
            // se usa el tipo del intento
        }
        if ((tipo != null && tipo.contains("zip"))
                || nombre.toLowerCase(Locale.ROOT).endsWith(".zip")) {
            zipCompartido(u, nombre);
            return;
        }
        if (tipo != null && tipo.startsWith("image/")) {
            imagenesCompartidas(uris);
            return;
        }
        if (tipo != null && (tipo.startsWith("text/") || "application/pdf".equals(tipo))) {
            nuevaPantalla("Archivo no compatible", this::mostrarMenu);
            String t = "Recibí " + nombre + ", pero no es un audio, un video ni una imagen. Comparte "
                    + "un archivo de audio, de video o una imagen.";
            texto(t);
            guia(t);
            boton("Ir al menú", this::mostrarMenu);
            return;
        }
        // Se comprueba si trae imagen de verdad: algunos teléfonos marcan los audios como video.
        final Video.Info[] info = new Video.Info[1];
        trabajar("Revisando el archivo recibido", "Estoy leyendo los datos de " + nombre + ".",
                (p, c) -> {
                    try {
                        info[0] = Video.info(this, u);
                    } catch (Exception e) {
                        info[0] = null;
                    }
                },
                () -> menuCompartido(u, nombre, info[0], muchos, false), this::mostrarMenu);
    }

    /** Atiende fotos o imágenes que otra aplicación compartió con Estudio: se usan en un video. */
    private void imagenesCompartidas(final List<Uri> uris) {
        for (Uri u : uris) {
            try {
                getContentResolver().takePersistableUriPermission(u,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignorada) {
                // no todos los proveedores lo permiten; basta con el permiso temporal
            }
        }
        // Versión 2.1: primero se elige qué hacer con la imagen (describirla o usarla en un video).
        final int n = uris.size();
        final Uri primera = uris.get(0);
        nuevaPantalla("Imagen recibida", this::mostrarMenu);
        String t = "Recibí " + (n == 1 ? "una imagen" : n + " imágenes") + ". ¿Qué quieres hacer?";
        texto(t);
        guia(t);
        boton("Describir " + (n == 1 ? "esta imagen" : "la primera imagen") + " con Gemini", () -> {
            dsReiniciar();
            dsUri = primera;
            dsNombre = nombreDe(primera);
            aviso("Imagen elegida: " + dsNombre);
            empezar(this::dsPasoOpciones, this::dsManual);
        });
        boton("Usar " + (n == 1 ? "esta imagen" : "estas imágenes") + " en un video",
                () -> imagenesCompartidasVideo(uris));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void imagenesCompartidasVideo(final List<Uri> uris) {
        final Runnable seguir = () -> {
            if (!asistente()) vdManual();
            else if (!vdTieneAudio()) vdPasoAudio();
            else vdPasoImagenes();
        };
        final int antes = vdImagenes.size();
        if (antes == 0) {
            vdAgregar(uris, seguir);
            return;
        }
        final int n = uris.size();
        nuevaPantalla("Imágenes recibidas", this::mostrarMenu);
        String t = "Recibí " + n + (n == 1 ? " imagen" : " imágenes") + ". Ya tienes " + antes
                + (antes == 1 ? " imagen" : " imágenes") + " en el video que estás preparando. "
                + "¿Qué hago con las nuevas?";
        texto(t);
        guia(t);
        boton("Agregarlas a ese video", () -> vdAgregar(uris, seguir));
        boton("Empezar un video nuevo con estas imágenes", () -> {
            vdImagenes.clear();
            vdPersonal = false;
            vdSync = false;
            vdCambios.clear();
            vdProyecto = "";
            vdZoomGlobal = 0;
            vdFondoFijo = null;
            vdFondoFijoNombre = "";
            vdAgregar(uris, seguir);
        });
        boton("Volver al menú", this::mostrarMenu);
    }

    private void menuCompartido(final Uri u, final String nombre, final Video.Info info,
            boolean muchos, boolean elegido) {
        nuevaPantalla("Archivo recibido", this::mostrarMenu);
        String t = (elegido ? "Elegiste " : "Recibí ") + (info != null ? "el video " : "el audio ")
                + nombre + "."
                + (muchos ? " Compartiste varios archivos; por ahora uso solo el primero." : "")
                + " ¿Qué quieres hacer con él?";
        texto(t);
        guia(t);
        boton(info != null ? "Reproducir el video" : "Escuchar el audio",
                () -> abrirArchivo(u, info != null ? "video/*" : "audio/*"));
        if (info != null) {
            encabezado("Con el video");
            boton("Agregarle un audio a este video", () -> {
                avUsarVideo(u, nombre, info);
                aviso("Video elegido: " + nombre);
                empezar(this::avPasoAudio, this::avManual);
            });
            boton("Describir este video con Gemini y hacerle preguntas", () ->
                    dxAbrir(u, nombre, info));
            boton("Dividir este video en partes", () -> dvAbrir(u, nombre, info));
            boton("Pasar este video a vertical", () -> hvAbrir(u, nombre, info));
            boton("Recortar este video", () -> rvCargar(u, nombre, info,
                    () -> empezar(this::rvPasoTramo, this::rvManual), this::mostrarMenu));
            boton("Poner una foto en un tramo de este video", () -> fvCargar(u, nombre, info,
                    () -> empezar(this::fvPasoTramo, this::fvManual), this::mostrarMenu));
            boton("Ponerle texto a este video", () -> txCargar(u, nombre, info,
                    () -> empezar(this::txPasoTextos, this::txManual), this::mostrarMenu));
            boton("Cambiar la velocidad de este video", () -> svCargar(u, nombre, info,
                    () -> empezar(this::svPasoVelocidad, this::svManual), this::mostrarMenu));
            boton("Subirle el volumen a este video", () -> voCargar(u, nombre, info,
                    () -> empezar(this::voPasoVolumen, this::voManual), this::mostrarMenu));
            boton("Reducirle el ruido de fondo a este video", () -> nvCargar(u, nombre, info,
                    () -> empezar(this::nvPasoAjustes, this::nvManual), this::mostrarMenu));
            boton("Ponerle una imagen al final a este video", () -> fiCargar(u, nombre, info,
                    () -> empezar(this::fiPasoImagen, this::fiManual), this::mostrarMenu));
            boton("Revisar este video para Instagram y Facebook", () -> igAbrir(u, nombre, info));
            boton("Cambiarle el tono del sonido a este video", () -> tvCargar(u, nombre, info,
                    () -> empezar(this::tvPasoTono, this::tvManual), this::mostrarMenu));
            boton("Agregarle efectos de sonido a este video", () -> evCargar(u, nombre, info,
                    () -> empezar(this::evPasoBiblioteca, this::evManual), this::mostrarMenu));
            boton("Convertir este video en audio", () -> {
                eaUsarVideo(u, nombre, info);
                aviso("Video elegido: " + nombre);
                empezar(this::eaPasoGuardar, this::eaManual);
            });
            encabezado("Usar solo su sonido");
        } else {
            encabezado("Con este audio");
        }
        boton("Mezclarlo con música de fondo, como audio principal", () ->
                mzCargar(true, u, nombre, this::mzDespuesDeVoz, this::mostrarMenu));
        boton("Usarlo como música de fondo de otro audio", () ->
                mzCargar(false, u, nombre, this::mzDespuesDeMusica, this::mostrarMenu));
        boton("Cambiarle la voz con efectos", () ->
                vzCargar(u, nombre, () -> empezar(this::vzPasoEfecto, this::vzManual),
                        this::mostrarMenu));
        boton("Recortarlo", () ->
                rcCargar(u, nombre, () -> empezar(this::rcPasoTramo, this::rcManual),
                        this::mostrarMenu));
        boton("Insertarle pausas", () ->
                ipCargar(u, nombre, () -> empezar(this::ipPasoPausas, this::ipManual),
                        this::mostrarMenu));
        boton("Cambiarle la velocidad", () ->
                vvCargar(u, nombre, () -> empezar(this::vvPasoVelocidad, this::vvManual),
                        this::mostrarMenu));
        boton("Subirle el volumen", () ->
                amCargar(u, nombre, () -> empezar(this::amPasoVolumen, this::amManual),
                        this::mostrarMenu));
        boton("Cambiarle el tono", () ->
                taCargar(u, nombre, () -> empezar(this::taPasoTono, this::taManual),
                        this::mostrarMenu));
        boton("Desvanecerlo al inicio y al final", () ->
                fdCargar(u, nombre, () -> empezar(this::fdPasoTiempos, this::fdManual),
                        this::mostrarMenu));
        boton("Quitarle los silencios largos", () ->
                sqCargar(u, nombre, () -> empezar(this::sqPasoAjustes, this::sqManual),
                        this::mostrarMenu));
        boton("Reducirle el ruido de fondo", () ->
                rrCargar(u, nombre, () -> empezar(this::rrPasoAjustes, this::rrManual),
                        this::mostrarMenu));
        boton("Convertirlo a otro formato", () ->
                cfCargar(u, nombre, this::cfManual, this::mostrarMenu));
        boton("Escucharlo", () -> abrirReproductor(u));
        boton("Unirlo con otros audios", () ->
                uaAgregar(Collections.singletonList(u),
                        () -> empezar(this::uaPasoAudios, this::uaManual)));
        boton("Transcribirlo a texto", () ->
                trCargar(u, nombre, () -> empezar(this::trPasoOpciones, this::trManual),
                        this::mostrarMenu));
        boton("Crear un video con este audio y con imágenes", () -> vdUsarAudioExistente(u, nombre));
        boton("Usarlo como audio nuevo de un video del teléfono", () ->
                avCargarAudio(u, nombre, this::avDespuesDeAudio, this::mostrarMenu));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void mzDespuesDeVoz() {
        if (!asistente()) mzManual();
        else if (mzMusPcm == null) mzPasoMusica();
        else mzPasoVolumenes();
    }

    private void mzDespuesDeMusica() {
        if (!asistente()) mzManual();
        else if (mzVozPcm == null) mzPasoVoz();
        else mzPasoVolumenes();
    }

    private void avDespuesDeAudio() {
        if (!asistente()) avManual();
        else if (avInfo == null) avPasoVideo();
        else avPasoModo();
    }

    // ---------- Compartir y abrir lo exportado ----------

    /** Los audios y videos se reproducen dentro de la aplicación (versión 2.6). */
    private void abrirArchivo(Uri u, String mime) {
        if (mime != null && (mime.startsWith("audio/") || mime.startsWith("video/"))) {
            detenerVista();
            if (tts != null) tts.stop();
            Intent r = new Intent(this, PantallaReproductor.class);
            r.setDataAndType(u, mime);
            r.putExtra(PantallaReproductor.NOMBRE, nombreDe(u));
            r.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(r);
            return;
        }
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(u, mime);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            aviso("No encontré una aplicación para reproducirlo. Puedes abrirlo desde tu reproductor.");
        }
    }

    private void compartir(Uri u, String mime) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType(mime);
        i.putExtra(Intent.EXTRA_STREAM, u);
        i.setClipData(ClipData.newRawUri("", u));
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(Intent.createChooser(i, "Compartir"));
        } catch (ActivityNotFoundException e) {
            aviso("No encontré una aplicación para compartirlo.");
        }
    }

    // =====================================================================
    // MARCA DE AGUA EN FOTOS (versión 2.17, sugerencia de Karime)
    // =====================================================================

    private final List<Uri> mfFotos = new ArrayList<>();
    private final List<String> mfNombres = new ArrayList<>();
    private MarcaFoto mfMarca;
    private int mfRevisar = 0; // la foto que se revisa con Gemini

    private List<MarcaFoto> mfGuardadas() {
        return MarcaFoto.leer(prefs.getString("mf_marcas", "[]"));
    }

    private void mfRecordar() {
        prefs.edit().putString("mf_actual",
                MarcaFoto.escribir(java.util.Collections.singletonList(mfMarca))).apply();
    }

    private void mfPantalla() {
        if (mfMarca == null) {
            List<MarcaFoto> ultima = MarcaFoto.leer(prefs.getString("mf_actual", "[]"));
            mfMarca = ultima.isEmpty() ? new MarcaFoto() : ultima.get(0);
        }
        final MarcaFoto m = mfMarca;
        final int n = mfFotos.size();
        nuevaPantalla("Marca de agua en fotos", this::mostrarMenu);
        String g = "Elige una o varias fotos, crea tu marca o usa una guardada, decide dónde va y "
                + "guarda. Tus fotos originales no se cambian.";
        texto(g);
        guia(g);

        encabezado("Fotos");
        texto(n == 0 ? "Todavía no elegiste ninguna foto."
                : n == 1 ? "Foto elegida: " + mfNombres.get(0) + "."
                : n + " fotos elegidas. La marca irá igual en todas.");
        boton(n == 0 ? "Elegir una foto o varias" : "Cambiar las fotos", () ->
                elegirOrigenImagenes(uris -> {
                    mfFotos.clear();
                    mfNombres.clear();
                    for (Uri u : uris) {
                        mfFotos.add(u);
                        mfNombres.add(nombreDe(u));
                    }
                    mfRevisar = 0;
                    mfPantalla();
                }));

        encabezado("Tu marca de agua");
        texto(m.vacia() ? "Todavía no tienes una marca. Crea la tuya."
                : "Marca elegida: " + m.comoEs() + ".");
        boton(m.vacia() ? "Crear mi marca de agua" : "Crear otra marca, a partir de esta",
                () -> mfCrear(m.copia()));
        if (!mfGuardadas().isEmpty()) {
            boton("Usar una de mis marcas guardadas", this::mfElegirGuardada);
            boton("Borrar una marca guardada", this::mfBorrarGuardada);
        }
        if (m.vacia() || n == 0) {
            boton("Volver al menú", this::mostrarMenu);
            return;
        }

        encabezado("Dónde va");
        ciclo("Lugar", MarcaFoto.POSICIONES, () -> m.posicion, v -> {
            m.posicion = v;
            mfRecordar();
        });
        ciclo("Tamaño", MarcaFoto.TAMANOS, () -> m.tamano, v -> {
            m.tamano = v;
            mfRecordar();
        });
        ciclo("Intensidad", MarcaFoto.OPACIDADES, () -> m.opacidad, v -> {
            m.opacidad = v;
            mfRecordar();
        });

        encabezado("Revisar");
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Decir cómo queda", () -> estado.setText(m.enPalabras()));
        if (n > 1) {
            final String[] cuales = new String[n];
            for (int i = 0; i < n; i++) cuales[i] = (i + 1) + " de " + n + ", " + mfNombres.get(i);
            ciclo("Foto que revisa Gemini", cuales, () -> mfRevisar, v -> mfRevisar = v);
        }
        boton("Revisar con Gemini cómo queda", () -> conClave(this::mfRevisarGemini,
                this::mfPantalla));

        encabezado("Guardar");
        final EditText nombre;
        if (n == 1) {
            String base = sinExtension(mfNombres.get(0));
            nombre = campoNombre("Nombre de la foto",
                    base.isEmpty() ? "Foto con marca" : base + " con marca");
        } else {
            nombre = null;
            texto("Cada foto se guarda con su nombre y las palabras con marca.");
        }
        boton(n == 1 ? "Guardar la foto con la marca" : "Guardar las " + n + " fotos con la marca",
                () -> mfGuardar(nombre == null ? null : nombre.getText().toString()));
        boton("Volver al menú", this::mostrarMenu);
    }

    /** Crear la marca: se trabaja sobre una copia, así Cancelar no cambia nada. */
    private void mfCrear(final MarcaFoto b) {
        nuevaPantalla("Crear mi marca de agua", this::mfPantalla);
        String g = "Escribe tu nombre o el de tu proyecto, elige la letra, el color y, si quieres, "
                + "un emoji. Después toca Guardar y usar esta marca.";
        texto(g);
        guia(g);
        campoMultilinea("Nombre que se verá en la marca", b.texto, 40, s -> b.texto = s);
        ciclo("Letra", MarcaFoto.LETRAS, () -> b.letra, v -> b.letra = v);
        ciclo("Color", MarcaFoto.COLORES, () -> b.color, v -> b.color = v);
        ciclo("Emoji", MarcaFoto.EMOJIS, () -> b.emoji, v -> b.emoji = v);
        ciclo("Lugar del emoji", MarcaFoto.LADOS_EMOJI, () -> b.ladoEmoji, v -> b.ladoEmoji = v);
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Decir cómo es mi marca", () -> estado.setText(
                b.vacia() ? "Escribe primero el nombre." : b.comoEs() + "."));
        boton("Guardar y usar esta marca", () -> {
            if (b.vacia()) {
                aviso("Escribe primero el nombre.");
                return;
            }
            List<MarcaFoto> l = mfGuardadas();
            for (int i = l.size() - 1; i >= 0; i--) {
                if (l.get(i).igual(b)) l.remove(i);
            }
            if (l.size() >= MarcaFoto.MAXIMO) {
                aviso("Ya tienes " + MarcaFoto.MAXIMO + " marcas. Borra una para guardar otra.");
                return;
            }
            l.add(0, b);
            prefs.edit().putString("mf_marcas", MarcaFoto.escribir(l)).apply();
            mfMarca = b.copia();
            mfRecordar();
            aviso("Marca guardada.");
            mfPantalla();
        });
        if (!mfGuardadas().isEmpty()) {
            boton("Borrar una marca guardada", this::mfBorrarGuardada);
        }
        boton("Cancelar", this::mfPantalla);
    }

    private String[] mfDescripciones(List<MarcaFoto> l) {
        String[] s = new String[l.size()];
        for (int i = 0; i < s.length; i++) s[i] = l.get(i).comoEs();
        return s;
    }

    private void mfElegirGuardada() {
        final List<MarcaFoto> l = mfGuardadas();
        new AlertDialog.Builder(this)
                .setTitle("Mis marcas guardadas")
                .setItems(mfDescripciones(l), (d, cual) -> {
                    mfMarca = l.get(cual).copia();
                    mfRecordar();
                    mfPantalla();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void mfBorrarGuardada() {
        final List<MarcaFoto> l = mfGuardadas();
        new AlertDialog.Builder(this)
                .setTitle("¿Qué marca quieres borrar?")
                .setItems(mfDescripciones(l), (d, cual) -> new AlertDialog.Builder(this)
                        .setTitle("¿Borrar esta marca?")
                        .setMessage(l.get(cual).comoEs())
                        .setPositiveButton("Borrar", (d2, w) -> {
                            MarcaFoto fuera = l.remove(cual);
                            prefs.edit().putString("mf_marcas", MarcaFoto.escribir(l)).apply();
                            if (mfMarca != null && mfMarca.igual(fuera)) {
                                mfMarca = new MarcaFoto();
                                mfRecordar();
                            }
                            aviso("Marca borrada.");
                            mfPantalla();
                        })
                        .setNegativeButton("Cancelar", null)
                        .show())
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void mfRevisarGemini() {
        final Uri foto = mfFotos.get(Math.min(mfRevisar, mfFotos.size() - 1));
        final MarcaFoto m = mfMarca.copia();
        final String clave = claveGemini();
        final String[] resultado = new String[1];
        trabajar("Revisando cómo queda la marca",
                "Estoy enviando a Gemini la foto con la marca puesta. Con la clave gratuita, Google "
                        + "puede usar ese contenido. Mantén la aplicación abierta.",
                (p, c) -> {
                    Bitmap b = MarcaFoto.poner(this, foto, m);
                    double f = Math.min(1.0, 1280.0 / Math.max(b.getWidth(), b.getHeight()));
                    if (f < 1) {
                        Bitmap r = Bitmap.createScaledBitmap(b,
                                Math.max(1, (int) (b.getWidth() * f)),
                                Math.max(1, (int) (b.getHeight() * f)), true);
                        if (r != b) b.recycle();
                        b = r;
                    }
                    java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                    b.compress(Bitmap.CompressFormat.JPEG, 88, bo);
                    b.recycle();
                    p.porcentaje(30);
                    StringBuilder lugares = new StringBuilder();
                    for (String s : MarcaFoto.POSICIONES) lugares.append(s).append("; ");
                    JSONArray partes = new JSONArray();
                    partes.put(Gemini.texto("Esta foto tiene una marca de agua. " + m.enPalabras()
                            + " Responde para una persona ciega, en español y en texto plano, sin "
                            + "Markdown y con frases cortas. Di, en este orden: 1) si la marca se "
                            + "lee con claridad sobre lo que hay detrás; 2) si tapa un rostro, un "
                            + "texto u otra cosa importante; 3) si conviene cambiar el lugar, el "
                            + "color o el tamaño, y cuál recomiendas. Los lugares posibles son: "
                            + lugares + "los colores: "
                            + android.text.TextUtils.join(", ", MarcaFoto.COLORES)
                            + ". No identifiques a nadie por su rostro."));
                    partes.put(Gemini.datos("image/jpeg", bo.toByteArray()));
                    resultado[0] = Gemini.generar(clave, Gemini.orden(clave, true), partes, 90, c);
                    p.porcentaje(100);
                },
                () -> {
                    nuevaPantalla("Así queda tu marca", this::mfPantalla);
                    TextView t = texto(resultado[0]);
                    texto("Es la opinión de la inteligencia artificial y puede equivocarse.");
                    boton("Volver para cambiar algo o guardar", this::mfPantalla);
                    enfocarVista(t);
                }, this::mfPantalla);
    }

    private void mfGuardar(String escrito) {
        final List<Uri> fotos = new ArrayList<>(mfFotos);
        final List<String> nombres = new ArrayList<>(mfNombres);
        final MarcaFoto m = mfMarca.copia();
        final String unico = escrito;
        final ArrayList<Uri> hechas = new ArrayList<>();
        final List<String> fallaron = new ArrayList<>();
        trabajar("Poniendo la marca",
                "Estoy preparando " + (fotos.size() == 1 ? "la foto" : "las fotos")
                        + ". Mantén la aplicación abierta.",
                (p, c) -> {
                    for (int i = 0; i < fotos.size(); i++) {
                        // Al cancelar, las fotos que ya se guardaron se quedan.
                        if (c.si()) throw new Audio.Cancelacion();
                        String base = sinExtension(nombres.get(i));
                        String porDefecto = base.isEmpty() ? "Foto con marca" : base + " con marca";
                        String nombre = nombreArchivo(unico != null ? unico : porDefecto,
                                porDefecto) + ".jpg";
                        try {
                            Bitmap b = MarcaFoto.poner(this, fotos.get(i), m);
                            try {
                                hechas.add(FondoPerfil.guardar(this, b, nombre));
                            } finally {
                                b.recycle();
                            }
                        } catch (Throwable e) {
                            Registro.error("poner la marca en una foto", e);
                            if (fotos.size() == 1) throw new Exception(textoError(e));
                            fallaron.add(nombres.get(i));
                        }
                        p.porcentaje((i + 1) * 100 / fotos.size());
                    }
                    if (hechas.isEmpty()) {
                        throw new Exception("No pude guardar ninguna foto. Revisa el espacio del "
                                + "teléfono y vuelve a elegirlas.");
                    }
                },
                () -> mfResultado(hechas, fallaron), this::mfPantalla);
    }

    private void mfResultado(final ArrayList<Uri> hechas, final List<String> fallaron) {
        nuevaPantalla(hechas.size() == 1 ? "Foto guardada" : "Fotos guardadas", this::mfPantalla);
        String t = (hechas.size() == 1 ? "Listo. La foto con tu marca está"
                : "Listo. Las " + hechas.size() + " fotos con tu marca están")
                + " en Imágenes, carpeta " + Audio.CARPETA + ".";
        if (!fallaron.isEmpty()) {
            t += " No pude con estas: " + android.text.TextUtils.join(", ", fallaron) + ".";
        }
        TextView vista = texto(t);
        if (hechas.size() == 1) {
            boton("Ver la foto", () -> abrirArchivo(hechas.get(0), "image/jpeg"));
            boton("Compartir la foto", () -> compartir(hechas.get(0), "image/jpeg"));
        } else {
            boton("Compartir las " + hechas.size() + " fotos", () -> compartirFotos(hechas));
            boton("Ver la primera", () -> abrirArchivo(hechas.get(0), "image/jpeg"));
        }
        boton("Poner la marca en otras fotos", () -> {
            mfFotos.clear();
            mfNombres.clear();
            mfPantalla();
        });
        boton("Volver al menú", this::mostrarMenu);
        guia(t);
        enfocarVista(vista);
    }

    private void compartirFotos(ArrayList<Uri> fotos) {
        Intent i = new Intent(Intent.ACTION_SEND_MULTIPLE);
        i.setType("image/jpeg");
        i.putParcelableArrayListExtra(Intent.EXTRA_STREAM, fotos);
        ClipData cd = ClipData.newRawUri("", fotos.get(0));
        for (int k = 1; k < fotos.size(); k++) cd.addItem(new ClipData.Item(fotos.get(k)));
        i.setClipData(cd);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(Intent.createChooser(i, "Compartir"));
        } catch (ActivityNotFoundException e) {
            aviso("No encontré una aplicación para compartirlas.");
        }
    }

    // =====================================================================
    // MEZCLAR AUDIO CON MÚSICA DE FONDO
    // =====================================================================

    private Audio.Ajustes ajustesMezcla() {
        Audio.Ajustes a = new Audio.Ajustes();
        a.volVoz = mzVolVoz;
        a.volMus = mzVolMus;
        a.repetir = mzRepetir;
        a.desvanecer = mzDesvanecer;
        a.introSeg = mzIntro;
        a.outroSeg = mzOutro;
        a.duck = mzDuck;
        a.duckNivel = mzDuckNivel;
        a.duckSens = mzDuckSens;
        return a;
    }

    private boolean mzListo() {
        return mzVozPcm != null && mzMusPcm != null;
    }

    private void reiniciarMezcla() {
        mzVozPcm = null;
        mzMusPcm = null;
        mzVozNombre = null;
        mzMusNombre = null;
        mzVolVoz = 100;
        mzVolMus = 20;
        mzIntro = 0;
        mzOutro = 0;
        mzRepetir = true;
        mzDesvanecer = true;
        mzDuck = false;
        mzDuckNivel = 30;
        mzDuckSens = 3;
        limpiarCache();
    }

    private String estadoVolumenes() {
        String t = "Voz al " + mzVolVoz + " por ciento. Música al " + mzVolMus + " por ciento.";
        if (mzDuck) {
            t += " La música baja sola al " + mzDuckNivel + " por ciento de su volumen cuando se oye "
                    + "la voz.";
        }
        return t;
    }

    // ----- Bloques que usan los pasos guiados y el modo manual -----

    private void mzBloqueAudio(final boolean esVoz, final Runnable refrescar) {
        boolean hay = esVoz ? mzVozPcm != null : mzMusPcm != null;
        if (hay) {
            texto((esVoz ? "Audio principal: " : "Música: ")
                    + (esVoz ? mzVozNombre : mzMusNombre) + ". "
                    + (esVoz ? "Dura " + duracion(mzVozMarcos) + "."
                    : textoFragmento(mzFrag, mzMusMarcos)));
        } else {
            texto(esVoz ? "Todavía no elegiste el audio principal." : "Todavía no elegiste la música.");
        }
        String etiqueta = esVoz
                ? (hay ? "Cambiar el audio principal" : "Elegir el audio principal")
                : (hay ? "Cambiar la música" : "Elegir la música");
        boton(etiqueta, () -> mzElegir(esVoz, refrescar));
        if (!esVoz) mzBloqueFragmento(refrescar);
    }

    private void mzElegir(final boolean esVoz, final Runnable refrescar) {
        elegirArchivo(esVoz ? PEDIDO_VOZ : PEDIDO_MUSICA, "audio/*", false, uris ->
                mzCargar(esVoz, uris.get(0), nombreDe(uris.get(0)), refrescar, refrescar));
    }

    /** Lee un audio y lo deja como audio principal (esVoz) o como música de la mezcla. */
    private void mzCargar(final boolean esVoz, final Uri u, final String nombre,
            final Runnable alTerminar, final Runnable atras) {
        final File pcm = cache(esVoz ? "mezcla_voz.pcm" : "mezcla_musica.pcm");
        prepararAudio(u, nombre, pcm, marcos -> {
            if (esVoz) {
                mzVozNombre = nombre;
                mzVozPcm = pcm;
                mzVozMarcos = marcos;
            } else {
                mzMusNombre = nombre;
                mzMusPcm = pcm;
                mzMusMarcos = marcos;
                mzFrag.nuevo(pcm, marcos);
            }
            alTerminar.run();
        }, atras);
    }

    private void mzBloqueVolumenes(Runnable alCambiar) {
        ajustador("Volumen de la voz", () -> mzVolVoz, " por ciento",
                "Bajar el volumen de la voz", "Subir el volumen de la voz",
                () -> mzVolVoz = Math.max(10, mzVolVoz - 10),
                () -> mzVolVoz = Math.min(150, mzVolVoz + 10), alCambiar);
        ajustador("Volumen de la música", () -> mzVolMus, " por ciento",
                "Bajar el volumen de la música", "Subir el volumen de la música",
                () -> mzVolMus = Math.max(0, mzVolMus - 5),
                () -> mzVolMus = Math.min(100, mzVolMus + 5), alCambiar);
    }


    /**
     * La música baja sola cuando se oye la voz y sube cuando la voz hace una pausa, como el Auto
     * Duck de Audacity. Sugerencia de Rubicel Ruiz.
     */
    private void mzBloqueDuck(final Runnable refrescar) {
        texto("Bajada automática de la música: la música baja sola cuando se oye la voz y sube "
                + "cuando la voz se detiene. Así puedes dejar la música más fuerte en las pausas y "
                + "tu voz siempre se entiende. Empieza a bajar un instante antes de que entre la "
                + "voz. Es opcional.");
        casilla("Bajar la música automáticamente cuando se oye la voz", mzDuck, m -> {
            mzDuck = m;
            if (refrescar != null) refrescar.run();
        });
        if (mzDuck) {
            ajustador("Música mientras se oye la voz", () -> mzDuckNivel, " por ciento de su volumen",
                    "Que la música baje más", "Que la música baje menos",
                    () -> mzDuckNivel = Math.max(5, mzDuckNivel - 5),
                    () -> mzDuckNivel = Math.min(80, mzDuckNivel + 5), null);
            ajustador("Sensibilidad a la voz", () -> mzDuckSens, " de 5",
                    "Menos sensible: solo reacciona a la voz fuerte",
                    "Más sensible: reacciona también a la voz muy baja",
                    () -> mzDuckSens = Math.max(1, mzDuckSens - 1),
                    () -> mzDuckSens = Math.min(5, mzDuckSens + 1), null);
            texto("Consejo: con la bajada automática, sube el volumen de la música de arriba, por "
                    + "ejemplo al 40 por ciento, para que se oiga bien en las pausas de la voz.");
        }
    }

    private void mzBloqueDuracion() {
        String d = "Tu audio dura " + duracion(mzVozMarcos) + ". La música dura "
                + duracion(mzMusMarcos) + ".";
        if (mzMusMarcos < mzVozMarcos) {
            d += " La música es más corta que tu audio.";
        } else if (mzMusMarcos > mzVozMarcos) {
            d += " La música es más larga y se cortará donde termine tu audio.";
        }
        texto(d);
        casilla("Repetir la música si es más corta que el audio", mzRepetir,
                m -> mzRepetir = m);
        casilla("Desvanecer la música al empezar y al terminar", mzDesvanecer,
                m -> mzDesvanecer = m);
        mzSolo("Música sola al inicio", () -> mzIntro, v -> mzIntro = v);
        mzSolo("Música sola al final", () -> mzOutro, v -> mzOutro = v);
    }

    private static final int MZ_MAX_SOLO = 120;

    /** Cuántos segundos suena la música sola; desde la 2.18 hasta 2 minutos (Alex, de Guatemala). */
    private void mzSolo(final String nombre, final IntSupplier valor, final IntConsumer poner) {
        final TextView t = texto(nombre + ": " + valor.getAsInt() + " segundos.");
        t.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        final String donde = nombre.endsWith("inicio") ? " al inicio" : " al final";
        final int[] pasos = {-10, -1, 1, 10};
        for (final int paso : pasos) {
            int n = Math.abs(paso);
            boton(n + (n == 1 ? " segundo " : " segundos ") + (paso < 0 ? "menos" : "más") + donde,
                    () -> {
                        poner.accept(Math.max(0, Math.min(MZ_MAX_SOLO, valor.getAsInt() + paso)));
                        t.setText(nombre + ": " + valor.getAsInt() + " segundos.");
                    });
        }
    }

    /** Botón de vista previa. Con preguntas, el asistente pregunta cómo se oyó y ajusta. */
    private void mzBloqueVista(boolean conPreguntas) {
        final TextView estado = texto(estadoVolumenes());
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar la vista previa", () -> mzReproducir(estado, ""));
        if (conPreguntas) {
            encabezado("Según lo que escuchas");
            boton("La música se oye muy fuerte", () -> {
                mzVolMus = Math.max(0, mzVolMus - 5);
                mzReproducir(estado, "Bajé la música.");
            });
            boton("La música casi no se oye", () -> {
                mzVolMus = Math.min(100, mzVolMus + 5);
                mzReproducir(estado, "Subí la música.");
            });
            boton("No entiendo bien la voz", () -> {
                if (mzDuck) {
                    mzDuckNivel = Math.max(5, mzDuckNivel - 10);
                    mzReproducir(estado, "Hice que la música baje más cuando se oye la voz.");
                } else {
                    mzVolMus = Math.max(0, mzVolMus - 10);
                    mzVolVoz = Math.min(150, mzVolVoz + 10);
                    mzReproducir(estado, "Bajé la música y subí la voz.");
                }
            });
            if (mzDuck) {
                boton("La música no baja cuando hablo", () -> {
                    mzDuckSens = Math.min(5, mzDuckSens + 1);
                    mzReproducir(estado, "Hice más sensible la bajada automática.");
                });
                boton("La música baja con ruidos que no son voz", () -> {
                    mzDuckSens = Math.max(1, mzDuckSens - 1);
                    mzReproducir(estado, "Hice menos sensible la bajada automática.");
                });
            }
        }
    }

    private void mzReproducir(final TextView estado, final String antes) {
        detenerVista();
        if (tts != null) tts.stop();
        final int id = pantallaId;
        final Audio.Ajustes a = ajustesMezcla();
        final File voz = mzVozPcm;
        final File mus = mzMusPcm;
        final String prefijo = antes.isEmpty() ? "" : antes + " ";
        estado.setText(prefijo + estadoVolumenes() + " Preparando la vista previa.");
        new Thread(() -> {
            short[] datos = null;
            String error = null;
            try {
                datos = Audio.vistaPrevia(voz, mus, a);
            } catch (Throwable e) {
                error = textoError(e);
            }
            final short[] d = datos;
            final String falla = error;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                if (falla != null) {
                    estado.setText(falla);
                    return;
                }
                estado.setText(prefijo + estadoVolumenes() + " Escuchando la vista previa.");
                reproducir(d, () -> {
                    if (id != pantallaId) return;
                    estado.setText(estadoVolumenes() + " Terminó la vista previa.");
                    guia("Terminó la vista previa. Dime cómo se oyó.");
                });
            });
        }).start();
    }

    private void mzBloqueExportar(final Runnable volverAqui) {
        texto("La mezcla final durará " + textoDuracion(Audio.totalMezcla(mzVozPcm, ajustesMezcla())
                / Audio.HZ) + ".");
        final EditText nombre = campoNombre("Nombre del archivo", mzNombreSalida);
        ciclo("Formato", Mp3.FORMATOS, () -> mzFormato, v -> mzFormato = v);
        boton("Exportar la mezcla", () -> {
            mzNombreSalida = nombre.getText().toString();
            mzExportar(volverAqui);
        });
    }

    private void mzExportar(final Runnable volverAqui) {
        final Audio.Ajustes a = ajustesMezcla();
        final boolean mp3 = mzFormato == 2;
        // Para MP3 primero se hace un WAV de trabajo y después se comprime.
        final boolean wav = mzFormato == 1 || mp3;
        final String nombre = nombreArchivo(mzNombreSalida, "Mezcla de audio") + Mp3.extension(mzFormato);
        final String mime = Mp3.mime(mzFormato);
        final File tmp = cache(wav ? "mezcla_salida.wav" : "mezcla_salida.m4a");
        final File voz = mzVozPcm;
        final File mus = mzMusPcm;
        final Uri[] resultado = new Uri[1];
        trabajar("Exportando la mezcla",
                "Estoy mezclando y guardando tu audio. Puede tardar un poco si es largo. "
                        + "Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        tmp.delete();
                        Audio.exportarMezcla(voz, mus, a, wav, tmp, p, c);
                        resultado[0] = guardarAudio(tmp, nombre, mime, mp3, c);
                    } finally {
                        tmp.delete();
                    }
                },
                () -> mzResultado(resultado[0], nombre, mime), volverAqui);
    }

    private void mzResultado(final Uri uri, String nombre, final String mime) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        ultimaMezclaUri = uri;
        ultimaMezclaNombre = guardado;
        nuevaPantalla("Mezcla guardada", this::mostrarMenu);
        String t = "Tu mezcla se guardó en la carpeta Música, dentro de la carpeta "
                + Audio.CARPETA + ", con el nombre " + guardado + ".";
        texto(t);
        guia("Listo. " + t);
        boton("Reproducir la mezcla", () -> abrirArchivo(uri, mime));
        boton("Compartir la mezcla", () -> compartir(uri, mime));
        botonEliminar(uri, false);
        boton("Crear un video con esta mezcla", () -> vdUsarAudioExistente(uri, guardado));
        boton("Hacer otra mezcla", () -> {
            reiniciarMezcla();
            empezar(this::mzInicio, this::mzManual);
        });
        boton("Volver al menú", this::mostrarMenu);
    }

    // ----- Pasos guiados -----

    private void mzInicio() {
        nuevaPantalla("Mezclar audio con música de fondo", this::mostrarMenu);
        String t = "Vamos a mezclar tu audio con una música de fondo. Te guiaré paso a paso: primero "
                + "tu audio, luego la música, después los volúmenes y la bajada automática de la "
                + "música, una vista previa para que escuches cómo queda, qué hacer si duran distinto, y por último exportar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::mzPasoVoz);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void mzPasoVoz() {
        nuevaPantalla("Paso 1: tu audio principal", this::mzInicio);
        String t = "Elige el archivo de audio con tu voz o tu contenido. Puede ser MP3, M4A, WAV u "
                + "otros formatos.";
        texto(t);
        guia(t);
        mzBloqueAudio(true, this::mzPasoVoz);
        if (mzVozPcm != null) boton("Siguiente: elegir la música", this::mzPasoMusica);
        boton("Atrás", this::mzInicio);
    }

    private void mzPasoMusica() {
        nuevaPantalla("Paso 2: la música de fondo", this::mzPasoVoz);
        String t = "Ahora elige la música de fondo. Funciona mejor una música instrumental, sin voz, "
                + "para que no compita con la tuya.";
        texto(t);
        guia(t);
        mzBloqueAudio(false, this::mzPasoMusica);
        if (mzMusPcm != null) boton("Siguiente: ajustar los volúmenes", this::mzPasoVolumenes);
        boton("Atrás", this::mzPasoVoz);
    }

    private void mzPasoVolumenes() {
        nuevaPantalla("Paso 3: los volúmenes", this::mzPasoMusica);
        String t = "Ajusta cuánto suena cada audio. Lo normal es la voz al 100 por ciento y la música "
                + "entre 10 y 25 por ciento, para que no tape tu voz. Si quieres, activa la bajada "
                + "automática: la música baja sola cuando hablas y sube en las pausas. Lo podrás "
                + "comprobar en la vista previa.";
        texto(t);
        guia(t);
        mzBloqueVolumenes(null);
        mzBloqueDuck(this::mzPasoVolumenes);
        boton("Siguiente: escuchar la vista previa", this::mzPasoVista);
        boton("Atrás", this::mzPasoMusica);
    }

    private void mzPasoVista() {
        nuevaPantalla("Paso 4: vista previa", this::mzPasoVolumenes);
        String t = "Escucharás un fragmento de unos 20 segundos de la mezcla. Después dime cómo se "
                + "oyó y lo ajusto. Puedes repetirlo las veces que quieras.";
        texto(t);
        guia(t);
        mzBloqueVista(true);
        boton("Se oye bien, continuar", this::mzPasoDuracion);
        boton("Atrás", this::mzPasoVolumenes);
    }

    private void mzPasoDuracion() {
        nuevaPantalla("Paso 5: si duran distinto", this::mzPasoVista);
        String t = "Aquí decides qué pasa cuando el audio y la música no duran lo mismo.";
        texto(t);
        guia(t);
        mzBloqueDuracion();
        boton("Siguiente: exportar", this::mzPasoExportar);
        boton("Atrás", this::mzPasoVista);
    }

    private void mzPasoExportar() {
        nuevaPantalla("Paso 6: exportar", this::mzPasoDuracion);
        String t = "Último paso. Elige el nombre y el formato, y exporta tu mezcla.";
        texto(t);
        guia(t);
        mzBloqueExportar(this::mzPasoExportar);
        boton("Atrás", this::mzPasoDuracion);
    }

    // ----- Modo manual -----

    private void mzManual() {
        nuevaPantalla("Mezclar audio, modo manual", this::mostrarMenu);
        texto("En modo manual tienes todas las opciones en esta pantalla, sin pasos guiados.");
        encabezado("Audio principal");
        mzBloqueAudio(true, this::mzManual);
        encabezado("Música de fondo");
        mzBloqueAudio(false, this::mzManual);
        if (!mzListo()) {
            texto("Cuando elijas el audio y la música, aparecerán los demás ajustes.");
            boton("Volver al menú", this::mostrarMenu);
            return;
        }
        encabezado("Volúmenes");
        mzBloqueVolumenes(null);
        encabezado("Bajada automática de la música");
        mzBloqueDuck(this::mzManual);
        encabezado("Duración");
        mzBloqueDuracion();
        encabezado("Vista previa");
        mzBloqueVista(false);
        encabezado("Exportar");
        mzBloqueExportar(this::mzManual);
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // CREAR VIDEO CON AUDIO E IMÁGENES
    // =====================================================================

    private double vdTotalSeg() {
        if (vdSinAudio) {
            double suma = 0;
            for (int i = 0; i < vdImagenes.size(); i++) suma += vdSegDe(i);
            return Math.max(1, suma);
        }
        return vdAudioMarcos / (double) Audio.HZ;
    }

    /** Hay con qué crear el video: un audio elegido o la opción de crearlo sin audio. */
    private boolean vdTieneAudio() {
        return vdSinAudio || vdAudioPcm != null;
    }

    /** Segundos de la imagen i: los que puso la persona, o su parte igual del audio. */
    private int vdSegDe(int i) {
        Video.Imagen im = vdImagenes.get(i);
        if (im.seg > 0) return im.seg;
        if (vdSinAudio) return VD_SEG_SIN_AUDIO;
        return (int) Math.max(1, Math.round(vdTotalSeg() / Math.max(1, vdImagenes.size())));
    }

    private double[] vdDuraciones() {
        int n = vdImagenes.size();
        double[] d = new double[n];
        if (vdSyncValida()) {
            double total = vdTotalSeg();
            for (int i = 0; i < n; i++) {
                double ini = i == 0 ? 0 : vdCambios.get(i - 1);
                double fin = i == n - 1 ? total : vdCambios.get(i);
                d[i] = Math.max(0.1, fin - ini);
            }
            return d;
        }
        for (int i = 0; i < n; i++) {
            d[i] = (vdPersonal || vdSinAudio) ? vdSegDe(i) : vdTotalSeg() / n;
        }
        return d;
    }

    private String vdResumenDuracion() {
        int n = vdImagenes.size();
        if (n == 0) return "Aún no hay imágenes.";
        double total = vdTotalSeg();
        if (vdSinAudio) {
            return "Sin audio, cada imagen dura " + VD_SEG_SIN_AUDIO + " segundos, salvo las que "
                    + "cambies. El video dura " + textoDuracion(Math.round(total)) + ".";
        }
        if (vdSync) {
            if (!vdSyncValida()) {
                return "Elegiste sincronizar escuchando, pero todavía no hay una sincronización "
                        + "completa para estas " + n + " imágenes. Mientras tanto se repartirán en "
                        + "partes iguales.";
            }
            return "Las imágenes cambian en los momentos que marcaste escuchando: " + (n - 1)
                    + (n == 2 ? " cambio." : " cambios.") + " La última imagen dura hasta el final "
                    + "del audio.";
        }
        if (!vdPersonal) {
            double c = total / n;
            String c1 = c >= 10 ? String.valueOf(Math.round(c))
                    : String.format(java.util.Locale.forLanguageTag("es"), "%.1f", c);
            return "Las " + n + " imágenes se reparten en partes iguales: cada una dura unos " + c1
                    + " segundos.";
        }
        long suma = 0;
        for (int i = 0; i < n; i++) suma += vdSegDe(i);
        String s = "Las duraciones suman " + textoDuracion(suma) + " y el audio dura "
                + textoDuracion(Math.round(total)) + ".";
        if (suma < total) s += " La última imagen se alargará hasta el final del audio.";
        else if (suma > total) s += " El video se cortará cuando termine el audio.";
        return s;
    }

    private void vdUsarAudioExistente(final Uri u, final String nombre) {
        vdAudioUri = u;
        vdAudioPcm = null;
        final File pcm = cache("video_audio.pcm");
        prepararAudio(u, nombre, pcm, marcos -> {
            vdFijarAudio(nombre, pcm, marcos);
            empezar(this::vdInicio, this::vdManual);
        }, this::mostrarMenu);
    }

    // ----- Bloques -----

    private void vdBloqueAudio(final Runnable refrescar) {
        casilla("Crear el video sin audio, solo con imágenes", vdSinAudio, m -> {
            vdSinAudio = m;
            if (m) {
                vdSync = false;
                vdTrans = false;
            }
            refrescar.run();
        });
        if (vdSinAudio) {
            texto("El video no tendrá sonido. Cada imagen dura " + VD_SEG_SIN_AUDIO + " segundos y "
                    + "puedes cambiar la duración de cada una en el paso de las imágenes. Quita la "
                    + "casilla si quieres ponerle un audio.");
            return;
        }
        boolean hay = vdAudioPcm != null;
        if (hay) {
            texto("Audio: " + vdAudioNombre + ". " + textoFragmento(vdFrag, vdAudioMarcos));
        } else {
            texto("Todavía no elegiste el audio.");
        }
        boton(hay ? "Cambiar el audio" : "Elegir el audio", () ->
                elegirArchivo(PEDIDO_AUDIO_VIDEO, "audio/*", false, uris -> {
                    final Uri u = uris.get(0);
                    final String nombre = nombreDe(u);
                    final File pcm = cache("video_audio.pcm");
                    vdAudioUri = u;
                    vdAudioPcm = null;
                    prepararAudio(u, nombre, pcm, marcos -> {
                        vdFijarAudio(nombre, pcm, marcos);
                        refrescar.run();
                    }, refrescar);
                }));
        if (ultimaMezclaUri != null) {
            final Uri u = ultimaMezclaUri;
            final String nombre = ultimaMezclaNombre;
            boton("Usar la última mezcla: " + nombre, () -> {
                vdAudioUri = u;
                vdAudioPcm = null;
                final File pcm = cache("video_audio.pcm");
                prepararAudio(u, nombre, pcm, marcos -> {
                    vdFijarAudio(nombre, pcm, marcos);
                    refrescar.run();
                }, refrescar);
            });
        }
        vdBloqueFragmento(refrescar);
        if (hay) vdBloqueMusica(refrescar);
        if (hay) vdBloqueVolumen();
    }

    // ----- Música de fondo al crear el video (versión 2.5, sugerencia de Camila, de Argentina) -----

    private static final int PEDIDO_MUSICA_VIDEO = 24;
    private static final int[] VD_MUS_VOLUMENES = {5, 10, 15, 20, 25, 30, 40, 50};

    private String vdMusNombre;
    private File vdMusPcm;
    private long vdMusMarcos;
    private int vdMusVol = 3; // posición en VD_MUS_VOLUMENES: 20 por ciento
    private boolean vdMusDuck = true;

    private Audio.Ajustes vdAjustesMusica() {
        return MusicaVideo.ajustes(VD_MUS_VOLUMENES[vdMusVol], vdMusDuck);
    }

    private void vdBloqueMusica(final Runnable refrescar) {
        encabezado("Música de fondo");
        final boolean hay = vdMusPcm != null;
        texto("Si quieres, ponle música de fondo al audio. Se mezcla al crear el video, con la "
                + "música más bajita que la voz y bajando sola cuando alguien habla. Funciona mejor "
                + "con una música instrumental. Si el audio ya lleva música, no hace falta.");
        if (hay) {
            texto("Música: " + vdMusNombre + ". Dura " + duracion(vdMusMarcos) + ". Si dura menos "
                    + "que el audio, se repite, y al final se apaga poco a poco.");
        } else {
            texto("Todavía no elegiste música: el video llevará solo el audio.");
        }
        boton(hay ? "Cambiar la música de fondo" : "Elegir la música de fondo", () ->
                elegirArchivo(PEDIDO_MUSICA_VIDEO, "audio/*", false, uris -> {
                    final Uri u = uris.get(0);
                    final String nombre = nombreDe(u);
                    final File pcm = cache("video_musica.pcm");
                    prepararAudio(u, nombre, pcm, marcos -> {
                        vdMusNombre = nombre;
                        vdMusPcm = pcm;
                        vdMusMarcos = marcos;
                        refrescar.run();
                    }, refrescar);
                }));
        if (!hay) return;
        ciclo("Volumen de la música", new String[] {"5 por ciento, casi no se nota",
                "10 por ciento, muy suave", "15 por ciento", "20 por ciento, lo más usado",
                "25 por ciento", "30 por ciento", "40 por ciento, fuerte",
                "50 por ciento, muy fuerte"}, () -> vdMusVol, v -> vdMusVol = v);
        casilla("Que la música baje sola cuando se oye la voz y suba en las pausas", vdMusDuck,
                m -> vdMusDuck = m);
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar 20 segundos con la música", () -> vdEscucharMusica(estado));
        boton("Detener", () -> {
            detenerVista();
            estado.setText("Detenido.");
        });
        boton("Quitar la música de fondo", () -> {
            detenerVista();
            vdMusPcm = null;
            vdMusNombre = null;
            vdMusMarcos = 0;
            refrescar.run();
        });
    }

    private void vdEscucharMusica(final TextView estado) {
        final File voz = vdAudioPcm;
        final File mus = vdMusPcm;
        if (voz == null || mus == null) return;
        detenerVista();
        if (tts != null) tts.stop();
        final int id = pantallaId;
        final Audio.Ajustes a = vdAjustesMusica();
        estado.setText("Preparando la vista previa.");
        new Thread(() -> {
            short[] datos = null;
            String error = null;
            try {
                datos = Audio.vistaPrevia(voz, mus, a);
            } catch (Throwable e) {
                error = textoError(e);
            }
            final short[] d = datos;
            final String falla = error;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                if (falla != null) {
                    estado.setText(falla);
                    return;
                }
                estado.setText("Escuchando con la música.");
                reproducir(d, () -> {
                    if (id == pantallaId) estado.setText("Terminó la vista previa.");
                });
            });
        }).start();
    }

    // ----- Volumen del audio del video con imágenes (versión 1.9, sugerencia de Ralbert) -----

    private String vdTextoVolumen() {
        return "Volumen del audio: " + vdVolPct + " por ciento"
                + (vdVolPct == 100 ? ", sin cambio." : ", " + Volumen.describir(vdVolPct / 100.0) + ".");
    }

    private void vdBloqueVolumen() {
        encabezado("Volumen del audio");
        texto("Si el audio suena bajo o demasiado fuerte en el video, cámbialo aquí antes de crearlo, "
                + "sin tener que crear el video y volver a subirlo. Por encima del 100 por ciento, un "
                + "limitador evita que el sonido se distorsione. Antes de crear el video puedes "
                + "escuchar 20 segundos con el nuevo volumen.");
        final TextView estado = texto(vdTextoVolumen());
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        final int[] pasos = {-50, -10, 10, 50};
        final String[] nombres = {"Bajar el volumen 50 puntos", "Bajar el volumen 10 puntos",
            "Subir el volumen 10 puntos", "Subir el volumen 50 puntos"};
        for (int k = 0; k < pasos.length; k++) {
            final int paso = pasos[k];
            boton(nombres[k], () -> {
                vdVolPct = entre(vdVolPct + paso, 10, 400);
                estado.setText(vdTextoVolumen());
            });
        }
        boton("Volver al volumen original", () -> {
            vdVolPct = 100;
            estado.setText(vdTextoVolumen());
        });
        boton("Escuchar 20 segundos con este volumen", () -> vdEscucharVolumen(true, estado));
        boton("Escuchar 20 segundos con el volumen original", () -> vdEscucharVolumen(false, estado));
    }

    private void vdEscucharVolumen(final boolean conCambio, final TextView estado) {
        final File pcm = vdAudioPcm;
        if (pcm == null) return;
        detenerVista();
        if (tts != null) tts.stop();
        final int id = pantallaId;
        final double g = conCambio ? vdVolPct / 100.0 : 1.0;
        estado.setText("Preparando la vista previa.");
        new Thread(() -> {
            short[] datos = null;
            String error = null;
            try {
                datos = Volumen.vistaPrevia(pcm, g, g > 1.0, 0, 20);
            } catch (Throwable e) {
                error = textoError(e);
            }
            final short[] d = datos;
            final String falla = error;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                if (falla != null) {
                    estado.setText(falla);
                    return;
                }
                estado.setText(conCambio ? vdTextoVolumen() + " Escuchando con este volumen."
                        : "Escuchando con el volumen original.");
                reproducir(d, () -> {
                    if (id != pantallaId) return;
                    estado.setText(vdTextoVolumen() + " Terminó la vista previa.");
                });
            });
        }).start();
    }

    private void vdBloqueImagenes(final Runnable refrescar) {
        int n = vdImagenes.size();
        texto(n == 0 ? "Todavía no elegiste imágenes."
                : "Tienes " + n + (n == 1 ? " imagen." : " imágenes.")
                + " Toca una imagen para moverla, quitarla, describirla, ponerle texto o cambiar su duración y su zoom.");
        boton(n == 0 ? "Elegir imágenes" : "Agregar más imágenes", () ->
                elegirOrigenImagenes(uris -> vdAgregar(uris, refrescar)));
        vdListaImagenes(refrescar);
        if (n > 0) {
            encabezado("Descripción de las imágenes");
            final List<Integer> pendientes = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                String d = vdImagenes.get(i).descripcion;
                if (d == null || d.isEmpty()) pendientes.add(i);
            }
            int sin = pendientes.size();
            texto("Gemini puede describirte cada imagen para que sepas qué fotos agregaste. "
                    + (sin == 0 ? "Todas tienen descripción."
                    : sin + (sin == 1 ? " imagen todavía no tiene descripción."
                    : " imágenes todavía no tienen descripción.")));
            ciclo("Nivel de detalle", new String[] {"Breve, una o dos frases", "Detallada"},
                    () -> prefs.getInt("desc_detalle", 0),
                    v -> prefs.edit().putInt("desc_detalle", v).apply());
            ciclo("Idioma de la descripción", Gemini.NOMBRES_IDIOMA_DESCRIPCION,
                    () -> prefs.getInt("desc_idioma", 0),
                    v -> prefs.edit().putInt("desc_idioma", v).apply());
            if (sin > 0) {
                boton(sin == 1 ? "Describir la imagen sin descripción"
                        : "Describir las " + sin + " imágenes sin descripción",
                        () -> vdDescribir(pendientes, refrescar, refrescar));
            }
        }
    }

    private void vdListaImagenes(final Runnable refrescar) {
        int n = vdImagenes.size();
        for (int i = 0; i < n; i++) {
            final int idx = i;
            Video.Imagen im = vdImagenes.get(i);
            String t = "Imagen " + (i + 1) + " de " + n + ": " + im.nombre + ".";
            if (vdPersonal) {
                int s = vdSegDe(i);
                t += " Dura " + s + (s == 1 ? " segundo." : " segundos.");
            } else if (vdSyncValida()) {
                t += " Empieza en " + vdMomento(i == 0 ? 0 : vdCambios.get(i - 1)) + ".";
            }
            t += Video.textoMovimiento(im.zoom);
            if (im.encuadre >= 0 && im.encuadre < Video.NOMBRES_ENCUADRE.length) {
                t += " Encuadre propio: " + Video.NOMBRES_ENCUADRE[im.encuadre] + ".";
            }
            if (im.descripcion != null && !im.descripcion.isEmpty()) t += " Tiene descripción.";
            if (im.rotulo != null && !im.rotulo.trim().isEmpty()) t += " Tiene texto.";
            String av = im.aviso();
            if (!av.isEmpty()) t += " Aviso: " + av;
            boton(t, () -> vdOpcionesImagen(idx, refrescar));
        }
    }

    // ----- Descripción de imágenes con Gemini -----

    private void vdDescribir(final List<Integer> indices, final Runnable alTerminar,
            final Runnable atras) {
        final List<Video.Imagen> lista = new ArrayList<>();
        for (int i : indices) lista.add(vdImagenes.get(i));
        final Runnable seguir = () -> conClave(
                () -> vdDescribirYa(lista, alTerminar, atras), atras);
        if (prefs.getBoolean("aviso_img_ok", false)) {
            seguir.run();
            return;
        }
        nuevaPantalla("Antes de describir las imágenes", atras);
        String t = "Para describirlas, la aplicación envía cada imagen a Gemini, de Google, con tu "
                + "clave. Cada imagen usa una solicitud del cupo de tu clave. Con el nivel gratuito, "
                + "Google puede usar lo que envías para mejorar sus productos, así que no envíes "
                + "imágenes privadas o confidenciales. La descripción puede tener errores: "
                + "revísala antes de confiar en ella.";
        texto(t);
        guia(t);
        final boolean[] no = {false};
        casilla("No volver a mostrar este aviso", false, m -> no[0] = m);
        boton("Entendido, describir", () -> {
            if (no[0]) prefs.edit().putBoolean("aviso_img_ok", true).apply();
            seguir.run();
        });
        boton("Cancelar", atras);
    }

    private void vdDescribirYa(final List<Video.Imagen> lista, final Runnable alTerminar,
            final Runnable atras) {
        final String clave = claveGemini();
        final int detalle = prefs.getInt("desc_detalle", 0);
        final int idioma = prefs.getInt("desc_idioma", 0);
        final int total = lista.size();
        trabajar("Describiendo las imágenes",
                "Estoy enviando " + (total == 1 ? "la imagen" : "las " + total + " imágenes")
                        + " a Gemini, una por una. Mantén la aplicación abierta.",
                (p, c) -> {
                    String[] modelos = Gemini.orden(clave, true);
                    int k = 0;
                    for (Video.Imagen im : lista) {
                        if (c.si()) throw new Audio.Cancelacion();
                        im.descripcion = Gemini.describirImagen(this, im.uri, clave, modelos,
                                detalle, idioma, c);
                        k++;
                        p.porcentaje(k * 100 / total);
                    }
                },
                () -> {
                    alTerminar.run();
                    guia(total == 1 ? "Listo, la imagen ya tiene descripción."
                            : "Listo, las " + total + " imágenes ya tienen descripción.");
                },
                atras);
    }

    private Runnable vdTareaTexto = null;

    /** Calcula en segundo plano la vista previa de la imagen con su texto y explica cómo queda. */
    private void vdRevisarTexto(final Video.Imagen im, final TextView estado, final ImageView vista) {
        if (estado == null || vista == null) return;
        final int formato = vdFormato;
        final int ligero = Math.max(1, vdModo());
        final int encuadre = vdEncuadre;
        final int filtro = vdFiltro;
        final int vineta = vdVineta;
        final Uri fondoFijo = vdFondoFijo;
        final int id = pantallaId;
        new Thread(() -> {
            String t;
            Bitmap b = null;
            try {
                t = Video.comoQuedaTexto(im, formato, ligero);
                b = Video.vistaImagen(this, im, formato, ligero, encuadre, filtro, vineta,
                        fondoFijo);
            } catch (Throwable e) {
                Registro.error("revisar el texto de una imagen", e);
                t = "No pude preparar la vista previa. " + textoError(e);
            }
            final String s = t;
            final Bitmap listo = b;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                estado.setText(s);
                if (listo != null) {
                    vista.setImageBitmap(listo);
                    vista.setContentDescription("Vista previa de la imagen con su texto. " + s);
                }
            });
        }).start();
    }

    /** Le pide a Gemini que describa la imagen tal como queda con su texto encima. */
    private void vdDescribirTexto(final int idx, final Runnable volverAqui) {
        final Video.Imagen im = vdImagenes.get(idx);
        if (im.rotulo == null || im.rotulo.trim().isEmpty()) {
            aviso("Esta imagen todavía no tiene texto. Escribe uno y vuelve a intentarlo.");
            guia("Esta imagen todavía no tiene texto.");
            return;
        }
        final String clave = claveGemini();
        final int idioma = prefs.getInt("desc_idioma", 0);
        final int formato = vdFormato;
        final int ligero = vdModo();
        final int encuadre = vdEncuadre;
        final int filtro = vdFiltro;
        final int vineta = vdVineta;
        final Uri fondoFijo = vdFondoFijo;
        final File jpg = cache("imagen_texto_vista.jpg");
        final String[] resultado = new String[1];
        trabajar("Describiendo cómo queda el texto",
                "Estoy enviando la vista previa a Gemini. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        Bitmap b = Video.vistaImagen(this, im, formato, ligero, encuadre, filtro,
                                vineta, fondoFijo);
                        try (FileOutputStream os = new FileOutputStream(jpg)) {
                            b.compress(Bitmap.CompressFormat.JPEG, 90, os);
                        }
                        b.recycle();
                        String[] modelos = Gemini.orden(clave, true);
                        resultado[0] = Gemini.describirConTexto(this, Uri.fromFile(jpg), clave,
                                modelos, idioma, c);
                        p.porcentaje(100);
                    } finally {
                        jpg.delete();
                    }
                },
                () -> {
                    nuevaPantalla("Así queda el texto en la imagen", volverAqui);
                    TextView t = texto(resultado[0]);
                    boton("Volver a ajustar el texto", volverAqui);
                    enfocarVista(t);
                }, volverAqui);
    }

    private void vdAgregar(List<Uri> uris, final Runnable refrescar) {
        final List<Video.Imagen> nuevas = new ArrayList<>();
        for (Uri u : uris) {
            Video.Imagen im = new Video.Imagen();
            im.uri = u;
            im.nombre = nombreDe(u);
            nuevas.add(im);
        }
        trabajar("Revisando las imágenes",
                "Estoy comprobando el tamaño y el enfoque de cada imagen. Mantén la aplicación "
                        + "abierta.",
                (p, c) -> {
                    int k = 0;
                    for (Video.Imagen im : nuevas) {
                        if (c.si()) throw new Audio.Cancelacion();
                        im.uri = Copias.asegurar(this, im.uri);
                        Video.analizar(this, im);
                        k++;
                        p.porcentaje(k * 100 / nuevas.size());
                    }
                },
                () -> {
                    vdImagenes.addAll(nuevas);
                    refrescar.run();
                    int conAviso = 0;
                    for (Video.Imagen im : nuevas) {
                        if (!im.aviso().isEmpty()) conAviso++;
                    }
                    String m = "Agregué " + nuevas.size() + (nuevas.size() == 1 ? " imagen." : " imágenes.");
                    if (conAviso > 0) {
                        m += " " + conAviso + (conAviso == 1 ? " tiene un aviso" : " tienen avisos")
                                + " de calidad, revísalos en la lista.";
                    }
                    guia(m);
                },
                refrescar);
    }

    private void vdOpcionesImagen(final int idx, final Runnable regreso) {
        final Video.Imagen im = vdImagenes.get(idx);
        nuevaPantalla("Imagen " + (idx + 1) + " de " + vdImagenes.size(), regreso);
        texto("Archivo: " + im.nombre + ".");
        if (im.ancho > 0) texto("Tamaño: " + im.ancho + " por " + im.alto + " píxeles.");
        String av = im.aviso();
        if (!av.isEmpty()) {
            texto("Aviso: " + av + " Para que el video se vea nítido y las plataformas lo "
                    + "recomienden, usa imágenes enfocadas y grandes.");
        }
        encabezado("Descripción");
        final List<Integer> esta = new ArrayList<>();
        esta.add(idx);
        final Runnable aqui = () -> vdOpcionesImagen(idx, regreso);
        if (im.descripcion != null && !im.descripcion.isEmpty()) {
            texto(im.descripcion);
            texto("Esta descripción es solo de la foto original, sin el texto, el filtro ni el "
                    + "zoom. Para comprobar cómo queda el texto sobre la imagen, usa Revisar cómo "
                    + "queda el texto, más abajo.");
            boton("Describir otra vez", () -> vdDescribir(esta, aqui, aqui));
        } else {
            boton("Describir esta imagen con Gemini", () -> vdDescribir(esta, aqui, aqui));
        }
        encabezado("Texto sobre la imagen");
        texto("Escribe un título, una dedicatoria o cualquier texto corto. Se muestra sobre esta imagen "
                + "mientras dura. Si es largo, el tamaño se reduce solo para que quepa. En videos "
                + "verticales se separa de los bordes para que las plataformas no lo tapen. Déjalo "
                + "vacío si no quieres texto.");
        final TextView[] estadoTexto = new TextView[1];
        final ImageView[] vistaTexto = new ImageView[1];
        final Runnable actualizar = () -> vdRevisarTexto(im, estadoTexto[0], vistaTexto[0]);
        final Runnable programar = () -> {
            // Al escribir, se espera un momento para no recalcular con cada letra.
            contenido.removeCallbacks(vdTareaTexto);
            vdTareaTexto = actualizar;
            contenido.postDelayed(vdTareaTexto, 800);
        };
        campoMultilinea("Texto de esta imagen", im.rotulo, 300, s -> {
            im.rotulo = s;
            programar.run();
        });
        ciclo("Posición del texto", Video.NOMBRES_ROTULO_POS, () -> im.rotuloPos, v -> {
            im.rotuloPos = v;
            actualizar.run();
        });
        ciclo("Tamaño del texto", Video.NOMBRES_ROTULO_TAM, () -> im.rotuloTam, v -> {
            im.rotuloTam = v;
            actualizar.run();
        });
        texto("Elige la fuente y los colores del texto. Te aviso si el texto y la franja se parecen "
                + "demasiado y costaría leerlo. El aspecto exacto de las fuentes puede variar un poco "
                + "según tu teléfono.");
        final TextView[] legible = new TextView[1];
        final Runnable revisar = () -> {
            if (legible[0] == null) return;
            String a = Video.avisoLegibilidad(im);
            if (!legible[0].getText().toString().equals(a)) legible[0].setText(a);
        };
        ciclo("Fuente del texto", Video.NOMBRES_FUENTE, () -> im.rotuloFuente, v -> {
            im.rotuloFuente = v;
            actualizar.run();
        });
        texto("La animación del texto empieza justo cuando empieza esta imagen. Con animación, el "
                + "video se crea con más cuadros y tarda algo más. Si la imagen dura muy poco, la "
                + "animación se acorta sola.");
        ciclo("Animación del texto", Video.NOMBRES_ANIM_TEXTO, () -> im.rotuloAnim, v -> {
            im.rotuloAnim = v;
            actualizar.run();
        });
        ciclo("Color del texto", Video.NOMBRES_COLOR_TEXTO, () -> im.rotuloColor, v -> {
            im.rotuloColor = v;
            revisar.run();
            actualizar.run();
        });
        casilla("Franja de color detrás del texto, para que se lea mejor", im.rotuloFondo, mk -> {
            im.rotuloFondo = mk;
            revisar.run();
            actualizar.run();
        });
        ciclo("Color de la franja", Video.NOMBRES_COLOR_FONDO, () -> im.rotuloFondoColor, v -> {
            im.rotuloFondoColor = v;
            revisar.run();
            actualizar.run();
        });
        legible[0] = texto(Video.avisoLegibilidad(im));
        legible[0].setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Aplicar este estilo de texto a todas las imágenes", () -> {
            for (Video.Imagen otra : vdImagenes) {
                otra.rotuloPos = im.rotuloPos;
                otra.rotuloTam = im.rotuloTam;
                otra.rotuloFondo = im.rotuloFondo;
                otra.rotuloFuente = im.rotuloFuente;
                otra.rotuloColor = im.rotuloColor;
                otra.rotuloFondoColor = im.rotuloFondoColor;
                otra.rotuloAnim = im.rotuloAnim;
            }
            aviso("Listo. Todas las imágenes tienen el mismo estilo de texto. Cada una conserva su "
                    + "propio texto.");
        });
        encabezado("Revisar cómo queda el texto");
        estadoTexto[0] = texto("");
        estadoTexto[0].setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        vistaTexto[0] = new ImageView(this);
        vistaTexto[0].setAdjustViewBounds(true);
        vistaTexto[0].setMaxHeight(dp(280));
        vistaTexto[0].setContentDescription("Vista previa de la imagen con su texto");
        contenido.addView(vistaTexto[0], new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        boton("Revisar cómo queda el texto", actualizar);
        boton("Describir cómo queda con Gemini",
                () -> conClave(() -> vdDescribirTexto(idx, aqui), aqui));
        texto("Al describir con Gemini se envía a Google la imagen de la vista previa, con el texto "
                + "encima, usando tu clave. Usa una solicitud del cupo de tu clave. La explicación de "
                + "arriba se actualiza sola cada vez que cambias el texto o su estilo.");
        actualizar.run();
        encabezado("Encuadre");
        texto("Por defecto esta imagen usa el encuadre general. Si es más vertical u horizontal que "
                + "las demás, elige aquí cómo acomodarla solo a ella.");
        ciclo("Encuadre de esta imagen", Video.NOMBRES_ENCUADRE_FOTO, () -> im.encuadre + 1,
                v -> im.encuadre = v - 1);
        encabezado("Zoom y movimiento");
        texto("Además del zoom, la imagen puede deslizarse hacia la izquierda, la derecha, arriba o "
                + "abajo. Toca el botón varias veces para ir pasando por todas las opciones.");
        ciclo("Zoom o movimiento de esta imagen", Video.NOMBRES_ZOOM, () -> im.zoom,
                v -> im.zoom = v);
        if (vdPersonal) {
            encabezado("Duración");
            final TextView t = texto("Duración de esta imagen: " + vdSegDe(idx) + " segundos.");
            t.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            final int[] pasos = {-10, -1, 1, 10};
            final String[] nombres = {"Menos 10 segundos", "Menos 1 segundo", "Más 1 segundo",
                "Más 10 segundos"};
            for (int k = 0; k < pasos.length; k++) {
                final int paso = pasos[k];
                boton(nombres[k], () -> {
                    im.seg = Math.max(1, Math.min(3600, vdSegDe(idx) + paso));
                    t.setText("Duración de esta imagen: " + im.seg + " segundos.");
                });
            }
        }
        encabezado("Orden");
        if (idx > 0) {
            boton("Mover esta imagen antes, a la posición " + idx, () -> {
                vdImagenes.remove(idx);
                vdImagenes.add(idx - 1, im);
                vdOpcionesImagen(idx - 1, regreso);
            });
        }
        if (idx < vdImagenes.size() - 1) {
            boton("Mover esta imagen después, a la posición " + (idx + 2), () -> {
                vdImagenes.remove(idx);
                vdImagenes.add(idx + 1, im);
                vdOpcionesImagen(idx + 1, regreso);
            });
        }
        boton("Quitar esta imagen", () -> {
            vdImagenes.remove(idx);
            regreso.run();
        });
        boton("Volver a la lista", regreso);
    }

    // ---------- Modo de procesamiento automático (versión 0.9) ----------

    private static final String[] MODOS_CORTOS = {"normal", "ligero", "muy ligero"};

    /** Mide la memoria: {total en MB, libre ahora en MB, memoria por aplicación en MB, poca (0 o 1)}. */
    private long[] memoriaTelefono() {
        long total = 0;
        long libre = 0;
        long app = 0;
        boolean poca = false;
        try {
            ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            total = mi.totalMem >> 20;
            libre = mi.availMem >> 20;
            app = am.getMemoryClass();
            poca = am.isLowRamDevice();
        } catch (Throwable ignorada) {
            // si no se puede medir, se usa el modo normal
        }
        return new long[] {total, libre, app, poca ? 1 : 0};
    }

    /**
     * El modo que conviene a este teléfono: 0 normal, 1 ligero, 2 muy ligero. Un teléfono de 3 GB
     * informa unos 2,7 a 3 GB, y uno de 4 GB unos 3,5 a 3,8, por eso los límites son 2,2 y 3,2.
     */
    private int modoRecomendado() {
        long[] m = memoriaTelefono();
        if (m[0] <= 0) return 0;
        double gb = m[0] / 1024.0;
        if (m[3] == 1 || gb < 2.2 || (m[2] > 0 && m[2] < 96)) return 2;
        if (gb < 3.2 || (m[2] > 0 && m[2] < 160)) return 1;
        return 0;
    }

    /** El modo con el que se crea el video: el elegido, o el recomendado si está en automático. */
    private int vdModo() {
        return vdLigeroAuto ? modoRecomendado() : vdLigero;
    }

    private String textoMemoria() {
        long[] m = memoriaTelefono();
        if (m[0] <= 0) {
            return "No pude medir la memoria de tu teléfono, así que el modo automático usará el "
                    + "modo normal.";
        }
        String gb = String.format(new Locale("es"), "%.1f", m[0] / 1024.0);
        return "Tu teléfono tiene unos " + gb + " gigabytes de memoria. Para él recomiendo el modo "
                + MODOS_CORTOS[modoRecomendado()] + ".";
    }

    private String vdFondoFijoTexto() {
        return vdFondoFijo == null ? "No hay foto de fondo: se usa el fondo del encuadre."
                : "Foto de fondo: " + vdFondoFijoNombre + ". Se queda quieta detrás de todas las "
                + "imágenes.";
    }

    /**
     * Versión 2.9 (sugerencia de Val, de Venezuela): una sola foto de fondo, fija, y las demás fotos
     * pasando por encima.
     */
    private void vdBloqueFondoFijo() {
        encabezado("Foto de fondo fija");
        texto("Opcional. Elige una foto que se quede quieta detrás de todo el video, y las demás "
                + "imágenes pasarán por encima. Para que el fondo se vea, las imágenes que pasan "
                + "encima deben tener el encuadre de imagen completa (con fondo borroso o con "
                + "barras negras); las que rellenan todo el cuadro la tapan.");
        final TextView estado = texto(vdFondoFijoTexto());
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        final Button[] elegir = new Button[1];
        elegir[0] = boton(vdFondoFijo == null ? "Elegir la foto de fondo" : "Cambiar la foto de fondo",
                () -> elegirOrigenImagenes(false, uris -> {
                    Uri u = uris.get(0);
                    vdFondoFijo = Copias.asegurar(this, u);
                    vdFondoFijoNombre = nombreDe(u);
                    estado.setText(vdFondoFijoTexto());
                    elegir[0].setText("Cambiar la foto de fondo");
                    aviso("Foto de fondo elegida: " + vdFondoFijoNombre + ".");
                    guia("Foto de fondo elegida: " + vdFondoFijoNombre + ".");
                }));
        boton("Quitar la foto de fondo", () -> {
            if (vdFondoFijo == null) {
                aviso("No hay foto de fondo que quitar.");
                return;
            }
            vdFondoFijo = null;
            vdFondoFijoNombre = "";
            estado.setText(vdFondoFijoTexto());
            elegir[0].setText("Elegir la foto de fondo");
            aviso("Quité la foto de fondo.");
        });
    }

    private void vdBloqueFormato() {
        ciclo("Tamaño del video", Video.NOMBRES_FORMATO, () -> vdFormato, v -> vdFormato = v);
        ciclo("Encuadre de las imágenes", Video.NOMBRES_ENCUADRE, () -> vdEncuadre,
                v -> vdEncuadre = v);
        texto("El encuadre de arriba vale para todas las imágenes. Si mezclas fotos verticales y "
                + "horizontales, en las opciones de cada imagen puedes darle a una su propio "
                + "encuadre.");
        vdBloqueFondoFijo();
        texto("Si tu teléfono se pone lento, se calienta o la aplicación se cierra al crear el "
                + "video, usa un modo ligero: baja el tamaño del video y los cuadros por "
                + "segundo de los movimientos, así se crea más rápido y gasta menos memoria, a "
                + "cambio de menos calidad. El modo normal da la mejor calidad. En modo automático "
                + "la aplicación mide la memoria de tu teléfono y elige el modo por ti. Lo que "
                + "elijas se queda para los próximos videos.");
        texto(textoMemoria());
        cicloModoProcesamiento();
    }

    /** El botón que cambia el modo de procesamiento del video: automático, normal, ligero o muy ligero. */
    private void cicloModoProcesamiento() {
        final String[] modos = new String[Video.NOMBRES_LIGERO.length + 1];
        modos[0] = "Automático: en tu teléfono usará el modo " + MODOS_CORTOS[modoRecomendado()];
        System.arraycopy(Video.NOMBRES_LIGERO, 0, modos, 1, Video.NOMBRES_LIGERO.length);
        ciclo("Modo de procesamiento", modos, () -> vdLigeroAuto ? 0 : vdLigero + 1, v -> {
            vdLigeroAuto = v == 0;
            if (v > 0) vdLigero = v - 1;
            prefs.edit().putBoolean("vd_ligero_auto", vdLigeroAuto).putInt("vd_ligero", vdLigero)
                    .apply();
        });
    }

    private void vdBloqueDuracion(final Runnable refrescar) {
        if (vdSinAudio) {
            texto(vdResumenDuracion());
            texto("Toca una imagen para cambiar su duración.");
            vdListaImagenes(refrescar);
            boton("Poner todas en " + VD_SEG_SIN_AUDIO + " segundos otra vez", () -> {
                for (Video.Imagen im : vdImagenes) im.seg = 0;
                refrescar.run();
            });
            return;
        }
        ciclo("Duración de las imágenes", new String[] {"Reparto automático en partes iguales",
                "Personalizar la duración de cada imagen",
                "Sincronizar escuchando el audio"}, () -> vdSync ? 2 : (vdPersonal ? 1 : 0), v -> {
                    vdPersonal = v == 1;
                    vdSync = v == 2;
                    refrescar.run();
                });
        texto(vdResumenDuracion());
        if (vdSync) vdBloqueSync(refrescar);
        if (vdPersonal) {
            texto("Toca una imagen para cambiar su duración.");
            vdListaImagenes(refrescar);
            boton("Repartir otra vez en partes iguales", () -> {
                for (Video.Imagen im : vdImagenes) im.seg = 0;
                refrescar.run();
            });
        }
    }

    private void vdBloqueEfectos(final Runnable refrescar) {
        encabezado("Zoom y movimiento");
        texto("Toca el botón varias veces para pasar por todas las opciones: acercar, alejar, "
                + "deslizar hacia un lado o hacia arriba y abajo, o que cada imagen tenga uno distinto. "
                + "El zoom acerca o aleja suavemente la imagen hacia el centro mientras dura. El "
                + "deslizamiento la pasea de un lado a otro, o de arriba abajo, mientras se ve. Se "
                + "crea con la mejor calidad posible, así que el video tarda bastante más en "
                + "exportarse. También puedes dar un movimiento a una sola imagen: tócala en la "
                + "lista de imágenes.");
        ciclo("Movimiento en todas las imágenes", new String[] {"Ninguno",
                "Acercar en todas", "Alejar en todas", "Alternar: acercar, alejar, acercar...",
                "Deslizar alternando izquierda y derecha",
                "Variado: cada imagen con un movimiento distinto"},
                () -> vdZoomGlobal, v -> {
                    vdZoomGlobal = v;
                    for (int i = 0; i < vdImagenes.size(); i++) {
                        vdImagenes.get(i).zoom = vdZoomDe(v, i);
                    }
                });
        if (!vdSinAudio) vdBloqueSonidoTransicion(refrescar);
        vdBloqueEfectosVisuales(refrescar);
    }

    private void vdBloqueSonidoTransicion(final Runnable refrescar) {
        encabezado("Sonido de transición");
        texto("Un sonido corto y suave que suena cada vez que cambia la imagen, para saber el "
                + "momento exacto del cambio. Se mezcla en el audio del video. Es opcional.");
        casilla("Poner un sonido en cada cambio de imagen", vdTrans, m -> {
            vdTrans = m;
            refrescar.run();
        });
        if (vdTrans) {
            ciclo("Sonido", Audio.NOMBRES_TRANSICION, () -> vdTransTipo, v -> vdTransTipo = v);
            ajustador("Volumen del sonido de transición", () -> vdTransVol, " por ciento",
                    "Bajar el volumen del sonido", "Subir el volumen del sonido",
                    () -> vdTransVol = Math.max(10, vdTransVol - 10),
                    () -> vdTransVol = Math.min(100, vdTransVol + 10), null);
            boton("Escuchar el sonido de transición", () -> {
                short[] c = Audio.sonidoTransicion(vdTransTipo);
                double g = vdTransVol / 100.0;
                for (int i = 0; i < c.length; i++) c[i] = (short) Math.round(c[i] * g);
                reproducir(c, () -> { });
            });
            if (vdImagenes.size() < 2) {
                texto("Con una sola imagen no hay cambios, así que el sonido no se oirá.");
            }
        }
    }

    private void vdBloqueEfectosVisuales(final Runnable refrescar) {
        encabezado("Transición visual");
        texto("Un efecto que acompaña el cambio de una imagen a otra: fundido, deslizamiento, "
                + "cortina, persianas, círculo o zoom. Empieza en el momento exacto del cambio, igual que el sonido de "
                + "transición y el destello, y dura como máximo la mitad de lo que dura la imagen "
                + "nueva. Se aplica a todos los cambios. Es opcional. El video tarda más en "
                + "crearse. La duración solo se usa si eliges una transición.");
        ciclo("Transición visual entre imágenes", Video.NOMBRES_TRANSICION_VISUAL, () -> vdTransVis,
                v -> vdTransVis = v);
        ciclo("Duración de la transición", Video.NOMBRES_DURACION_TRANSICION, () -> vdTransVisDur,
                v -> vdTransVisDur = v);
        if (vdImagenes.size() < 2) {
            texto("Con una sola imagen no hay cambios, así que la transición no se verá.");
        }
        encabezado("Filtro de color y viñeta");
        texto("Cambian el aspecto de todas las imágenes: un filtro de color, como blanco y negro, "
                + "sepia, cálido o frío, y una viñeta que oscurece los bordes para centrar la "
                + "mirada. Son opcionales y casi no hacen más lento el video. Se notan sobre todo "
                + "al verlo: si puedes, pide a alguien que lo mire y te diga cómo quedó.");
        ciclo("Filtro de color", Video.NOMBRES_FILTRO, () -> vdFiltro, v -> vdFiltro = v);
        ciclo("Viñeta en los bordes", Video.NOMBRES_VINETA, () -> vdVineta, v -> vdVineta = v);
        encabezado("Destello de luz");
        texto("Un destello blanco muy breve que ilumina la imagen nueva cada vez que cambia, como el "
                + "flash de una cámara. Combina muy bien con el sonido de flash de cámara. Es opcional. "
                + "Aviso: los destellos pueden molestar a personas sensibles a la luz; si dudas, usa el "
                + "suave. El video tarda un poco más en crearse.");
        ciclo("Destello al cambiar de imagen", Video.NOMBRES_FLASH, () -> vdFlash,
                v -> vdFlash = v);
        if (vdImagenes.size() < 2) {
            texto("Con una sola imagen no hay cambios, así que el destello no se verá.");
        }
    }

    private void vdBloqueExportar(final Runnable volverAqui) {
        int n = vdImagenes.size();
        String t = "Se creará un video de " + textoDuracion(Math.round(vdTotalSeg())) + " con " + n
                + (n == 1 ? " imagen" : " imágenes")
                + (vdSinAudio ? ", sin audio" : (vdMusPcm != null ? ", con música de fondo" : ""))
                + ". Puede tardar varios minutos si el video es largo.";
        final int modo = vdModo();
        int[] tam = Video.tamano(vdFormato, modo);
        t += " El video medirá " + tam[0] + " por " + tam[1] + " píxeles"
                + (modo == 1 ? ", en modo ligero" : (modo == 2 ? ", en modo muy ligero" : ""))
                + (vdLigeroAuto && modo > 0
                ? ", elegido por la aplicación según la memoria de tu teléfono" : "")
                + ".";
        if (Video.hayZoom(vdImagenes)) {
            t += " Como hay zoom, el video se crea cuadro por cuadro con la mejor calidad y tarda "
                    + "mucho más: puede tardar tanto como lo que dura el video, o más, según tu "
                    + "teléfono. Conéctalo a la corriente y no cierres la aplicación.";
        } else if (((vdFlash > 0 || vdTransVis > 0) && n > 1) || Video.hayAnimTexto(vdImagenes)) {
            t += " Con el destello, las transiciones o el texto animado, el video se crea con más "
                    + "cuadros y tarda algo más de lo normal.";
        }
        if (vdSyncValida()) {
            t += " Cada imagen cambia en el momento que marcaste escuchando.";
        }
        texto(t);
        final EditText nombre = campoNombre("Nombre del archivo", vdNombreSalida);
        boton("Crear el video", () -> {
            vdNombreSalida = nombre.getText().toString();
            vdExportar(volverAqui);
        });
        vdBloqueProyecto();
    }

    private void vdBloqueProyecto() {
        encabezado("Proyecto");
        texto(vdProyecto.isEmpty()
                ? "Guarda este trabajo como proyecto para seguirlo después sin volver a elegir todo."
                : "Proyecto actual: " + vdProyecto + ".");
        texto("Además, la aplicación guarda sola tu trabajo de video como el proyecto "
                + AUTOGUARDADO + ", cada vez que cambias de pantalla o sales de la aplicación, y "
                + "puedes recuperarlo desde el menú principal. Consejo: las imágenes que eliges "
                + "desde Fotos pueden dejar de estar disponibles cuando se cierra la aplicación; "
                + "para que un proyecto siempre las encuentre, elígelas desde Archivos. Un "
                + "proyecto guardado también sirve de plantilla: en Proyectos de video guardados, "
                + "ábrelo y elige Usar como plantilla para cambiar sus imágenes y conservar todo lo "
                + "demás.");
        final EditText nombre = campoNombre("Nombre del proyecto",
                vdProyecto.isEmpty() ? "Mi proyecto de video" : vdProyecto);
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Guardar el proyecto", () -> guardarProyecto(nombre.getText().toString(), estado));
    }

    /** Los momentos, en segundos, en que cambia la imagen. */
    private static double[] momentosDeCambio(double[] dur, double total) {
        double[] m = new double[Math.max(0, dur.length - 1)];
        double acum = 0;
        int k = 0;
        for (int i = 0; i < dur.length - 1; i++) {
            acum += dur[i];
            if (acum >= total) break;
            m[k++] = acum;
        }
        return Arrays.copyOf(m, k);
    }

    private void vdExportar(final Runnable volverAqui) {
        if (!vdSinAudio && vdMusPcm != null && !vdMusPcm.exists()) {
            vdMusPcm = null;
            mostrarError("La música de fondo ya no está disponible. Elígela otra vez.", volverAqui);
            return;
        }
        final boolean sinAudio = vdSinAudio;
        final File audio = vdAudioPcm;
        final File musica = sinAudio ? null : vdMusPcm; // versión 2.5
        final Audio.Ajustes ajustesMusica = vdAjustesMusica();
        final File conMusica = cache("video_audio_m.pcm");
        final List<Video.Imagen> imagenes = new ArrayList<>(vdImagenes);
        final double total = vdTotalSeg();
        final double[] dur = vdDuraciones();
        final int formato = vdFormato;
        final int encuadre = vdEncuadre;
        final int flash = vdFlash;
        final int transVis = vdTransVis;
        final int transVisDur = vdTransVisDur;
        final int ligero = vdModo();
        final int filtro = vdFiltro;
        final int vineta = vdVineta;
        final Uri fondoFijo = vdFondoFijo;
        final boolean trans = vdTrans && imagenes.size() > 1 && !sinAudio;
        final int tipo = vdTransTipo;
        final int vol = vdTransVol;
        final int volPct = vdVolPct;
        final String nombre = nombreArchivo(vdNombreSalida,
                sinAudio ? "Video sin audio" : "Video con audio") + ".mp4";
        final File conVolumen = cache("video_audio_v.pcm");
        final File conSonido = cache("video_audio_t.pcm");
        final File m4a = cache("video_audio.m4a");
        final File solo = cache("video_solo.mp4");
        final File fin = cache("video_final.mp4");
        final Uri[] resultado = new Uri[1];
        final boolean largo = Video.hayZoom(imagenes);
        trabajar("Creando el video",
                "Estoy creando tu video. Puede tardar " + (largo ? "mucho" : "varios minutos")
                        + ". Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        m4a.delete();
                        solo.delete();
                        fin.delete();
                        if (sinAudio) {
                            Video.crear(this, imagenes, dur, null, total, formato, encuadre, flash,
                                    transVis, transVisDur, ligero, filtro, vineta, fondoFijo, fin,
                                    solo, escalar(p, 0, 98), c);
                            resultado[0] = Audio.guardar(this, fin, nombre, "video/mp4", true);
                            p.porcentaje(100);
                            return;
                        }
                        File base = audio;
                        int ini = 0;
                        if (musica != null) {
                            conMusica.delete();
                            MusicaVideo.mezclarAPcm(audio, musica, ajustesMusica, conMusica,
                                    escalar(p, 0, 10), c);
                            base = conMusica;
                            ini = 10;
                        }
                        if (volPct != 100) {
                            conVolumen.delete();
                            double g = volPct / 100.0;
                            Volumen.aArchivo(base, conVolumen, g, g > 1.0, null, c);
                            base = conVolumen;
                        }
                        File origen = base;
                        if (trans) {
                            conSonido.delete();
                            Audio.agregarTransiciones(base, conSonido,
                                    momentosDeCambio(dur, total), tipo, vol,
                                    escalar(p, ini, ini + 4), c);
                            origen = conSonido;
                        }
                        Audio.pcmAM4a(origen, m4a, escalar(p, ini + (trans ? 4 : 0), ini + 8), c);
                        Video.crear(this, imagenes, dur, m4a, total, formato, encuadre, flash,
                                transVis, transVisDur, ligero, filtro, vineta, fondoFijo, fin, solo,
                                escalar(p, ini + 8, 98), c);
                        resultado[0] = Audio.guardar(this, fin, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        conMusica.delete();
                        conVolumen.delete();
                        conSonido.delete();
                        m4a.delete();
                        solo.delete();
                        fin.delete();
                    }
                },
                () -> vdResultado(resultado[0], nombre), volverAqui);
    }

    private void vdResultado(final Uri uri, String nombre) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        nuevaPantalla("Video guardado", this::mostrarMenu);
        String t = "Tu video se guardó en la carpeta Películas, dentro de la carpeta " + Audio.CARPETA
                + ", con el nombre " + guardado + ".";
        texto(t);
        guia("Listo. " + t);
        boton("Reproducir el video", () -> abrirArchivo(uri, "video/mp4"));
        boton("Compartir el video", () -> compartir(uri, "video/mp4"));
        botonEliminar(uri, true);
        botonesDelVideo(uri, guardado);
        boton("Crear otro video", () -> {
            vdImagenes.clear();
            vdPersonal = false;
            vdSync = false;
            vdCambios.clear();
            vdProyecto = "";
            vdZoomGlobal = 0;
            vdFondoFijo = null;
            vdFondoFijoNombre = "";
            empezar(this::vdInicio, this::vdManual);
        });
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // SINCRONIZAR LAS IMÁGENES ESCUCHANDO EL AUDIO (versión 1.7, sugerencia de Zuleika)
    // =====================================================================

    private boolean vdSync = false; // las duraciones salen de los cambios marcados escuchando
    /** Los segundos en que empieza cada imagen desde la segunda. La primera empieza en 0. */
    private final ArrayList<Double> vdCambios = new ArrayList<>();
    private Marcas vdSyncMarcas;

    private static String vdMomento(double seg) {
        return textoMomento(Math.round(seg * Audio.HZ));
    }

    /** Hay una sincronización completa y todavía sirve para estas imágenes y este audio. */
    private boolean vdSyncValida() {
        if (vdSinAudio) return false;
        int n = vdImagenes.size();
        if (!vdSync || n < 2 || vdCambios.size() != n - 1) return false;
        double total = vdTotalSeg();
        double antes = 0;
        for (double c : vdCambios) {
            if (c <= antes || c >= total) return false;
            antes = c;
        }
        return true;
    }

    private void vdBloqueSync(final Runnable refrescar) {
        if (vdImagenes.size() < 2) {
            texto("Para sincronizar necesitas al menos dos imágenes.");
            return;
        }
        if (vdAudioPcm == null) {
            texto("Para sincronizar, primero elige el audio.");
            return;
        }
        texto("Escuchas el audio y, en el momento en que quieres que cambie la imagen, tocas "
                + "Siguiente foto. Después puedes escuchar cada cambio y ajustarlo.");
        final boolean valida = vdSyncValida();
        boton("Sincronizar automáticamente con Gemini",
                () -> conClave(() -> vdSincronizarGemini(refrescar), refrescar));
        texto("Para la automática se envían a Google el audio y las fotos, con tu clave. No cambia "
                + "nada hasta que aceptes lo que propone.");
        boton(valida ? "Sincronizar de nuevo escuchando el audio"
                : "Sincronizar escuchando el audio", () -> vdSincronizar(refrescar));
        if (valida) {
            boton("Revisar y ajustar los cambios escuchando", () -> vdRevisarCambios(refrescar));
        } else if (!vdCambios.isEmpty()) {
            texto("Cambió el número de imágenes o el audio desde la última sincronización: vuelve "
                    + "a sincronizar.");
        }
    }

    /** Una frase corta para saber qué imagen es, sin leer toda su descripción. */
    private String vdQueImagen(int i) {
        Video.Imagen im = vdImagenes.get(i);
        String t = "imagen " + (i + 1) + ", " + im.nombre;
        String d = im.descripcion == null ? "" : im.descripcion.trim();
        if (!d.isEmpty()) {
            if (d.length() > 60) d = d.substring(0, 60) + "...";
            t += " (" + d + ")";
        }
        return t;
    }

    /** Paso 2: escuchar y tocar Siguiente foto en el momento de cada cambio. */
    private void vdSincronizar(final Runnable regreso) {
        final int n = vdImagenes.size();
        if (n < 2) {
            aviso("Necesitas al menos dos imágenes para sincronizarlas.");
            return;
        }
        if (vdAudioPcm == null) {
            aviso("Primero elige el audio.");
            return;
        }
        if (vdSyncMarcas == null || !vdSyncMarcas.pcm.equals(vdAudioPcm)
                || vdSyncMarcas.total != vdAudioMarcos) {
            vdSyncMarcas = new Marcas(vdAudioPcm, vdAudioMarcos);
        }
        final Marcas m = vdSyncMarcas;
        m.pos = 0;
        final ArrayList<Double> nuevos = new ArrayList<>();
        nuevaPantalla("Sincronizar las imágenes escuchando", regreso);
        String t = "Tienes " + n + " imágenes, así que marcarás " + (n - 1) + " cambios. La imagen 1 "
                + "empieza sola al principio. Toca Reproducir o pausar y escucha. Justo después "
                + "está el botón Siguiente foto: tócalo en el momento en que quieres que cambie la "
                + "imagen. El audio no se detiene y el teléfono vibra al marcar; no se dice nada "
                + "para no tapar el audio. Al marcar el último cambio, el audio se detiene solo. "
                + "Después podrás escuchar cada cambio y ajustarlo.";
        texto(t);
        guia(t);
        StringBuilder orden = new StringBuilder("El orden de las imágenes es: ");
        for (int i = 0; i < n; i++) orden.append(i > 0 ? ". " : "").append(vdQueImagen(i));
        texto(orden.append(".").toString());
        final SeekBar[] posicion = new SeekBar[1];
        final TextView estado = bloqueReproductor(m, posicion, null, est -> boton("Siguiente foto",
                () -> {
                    boolean sonando = reproductor.sonando() && !escuchaPrevia;
                    long p = sonando ? reproductor.posicion() : m.pos;
                    if (p < 0) p = m.pos;
                    double seg = Math.round(p * 100.0 / Audio.HZ) / 100.0;
                    double ultimo = nuevos.isEmpty() ? 0 : nuevos.get(nuevos.size() - 1);
                    if (nuevos.size() >= n - 1) {
                        if (!sonando) {
                            est.setText("Ya marcaste los " + (n - 1) + " cambios. Toca Guardar la "
                                    + "sincronización.");
                        }
                        return;
                    }
                    if (seg > vdTotalSeg() - 0.5) {
                        if (!sonando) {
                            est.setText("Esto está muy cerca del final del audio. No marqué el "
                                    + "cambio.");
                        }
                        return;
                    }
                    if (seg < ultimo + 0.5) {
                        if (!sonando) {
                            est.setText("No marqué el cambio: tiene que estar al menos medio "
                                    + "segundo después del anterior.");
                        }
                        return;
                    }
                    nuevos.add(seg);
                    contenido.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                    if (nuevos.size() >= n - 1) {
                        detenerEscucha();
                        m.pos = Math.max(0, Math.min(m.total, p));
                        ponerBarra(posicion[0], m.pos);
                        est.setText("Marcaste los " + (n - 1) + " cambios. Toca Guardar la "
                                + "sincronización, o empieza de nuevo.");
                    } else if (!sonando) {
                        est.setText("Cambio marcado: la imagen " + (nuevos.size() + 1)
                                + " empieza en " + vdMomento(seg) + ". Llevas " + nuevos.size()
                                + " de " + (n - 1) + " cambios.");
                    }
                }));
        boton("¿Cuántos cambios llevo?", () -> estado.setText("Llevas " + nuevos.size() + " de "
                + (n - 1) + " cambios marcados."
                + (nuevos.isEmpty() ? "" : " El último, la imagen " + (nuevos.size() + 1)
                + ", empieza en " + vdMomento(nuevos.get(nuevos.size() - 1)) + ".")));
        boton("Deshacer el último cambio marcado", () -> {
            if (nuevos.isEmpty()) {
                estado.setText("Todavía no marcaste ningún cambio.");
                return;
            }
            nuevos.remove(nuevos.size() - 1);
            estado.setText("Quité el último cambio. Llevas " + nuevos.size() + " de " + (n - 1)
                    + ".");
        });
        boton("Empezar de nuevo", () -> {
            detenerEscucha();
            nuevos.clear();
            m.pos = 0;
            ponerBarra(posicion[0], 0);
            estado.setText("Empecemos de nuevo. Estás al principio del audio.");
        });
        boton("Guardar la sincronización", () -> {
            detenerEscucha();
            if (nuevos.size() < n - 1) {
                estado.setText("Faltan " + (n - 1 - nuevos.size()) + " cambios por marcar. Llevas "
                        + nuevos.size() + " de " + (n - 1) + ".");
                return;
            }
            vdCambios.clear();
            vdCambios.addAll(nuevos);
            vdSync = true;
            vdPersonal = false;
            regreso.run();
            guia("Listo, las imágenes quedaron sincronizadas. Puedes revisar y ajustar los cambios "
                    + "escuchando.");
        });
        boton("Cancelar", regreso);
    }

    /** Paso 3: la lista de cambios, para escucharlos uno por uno y moverlos. */
    private void vdRevisarCambios(final Runnable regreso) {
        if (!vdSyncValida()) {
            aviso("La sincronización ya no corresponde a estas imágenes y este audio. Sincroniza "
                    + "de nuevo.");
            regreso.run();
            return;
        }
        final int k = vdCambios.size();
        nuevaPantalla("Revisar los cambios de imagen", regreso);
        String t = "Hay " + k + (k == 1 ? " cambio" : " cambios") + " de imagen. Toca uno para "
                + "escucharlo, con un sonido que suena en el momento exacto del cambio, y para "
                + "moverlo si hace falta.";
        texto(t);
        guia(t);
        for (int i = 0; i < k; i++) {
            final int idx = i;
            boton("Cambio " + (i + 1) + ": de la imagen " + (i + 1) + " a la imagen " + (i + 2)
                    + ", en " + vdMomento(vdCambios.get(i)) + ". Toca para escucharlo y ajustarlo.",
                    () -> vdAjustarCambio(idx, regreso));
        }
        encabezado("Mover todos los cambios");
        texto("Si siempre marcaste un poco tarde o un poco temprano, mueve todos los cambios a la "
                + "vez. Después escucha uno para comprobarlo.");
        final String[] nombres = {"Todos medio segundo antes", "Todos una décima antes",
            "Todos una décima después", "Todos medio segundo después"};
        final double[] saltos = {-0.5, -0.1, 0.1, 0.5};
        for (int j = 0; j < nombres.length; j++) {
            final double d = saltos[j];
            final String nombre = nombres[j];
            boton(nombre, () -> {
                ArrayList<Double> prueba = new ArrayList<>();
                double antes = 0;
                for (double c : vdCambios) {
                    double v = Math.round((c + d) * 100.0) / 100.0;
                    if (v < antes + 0.5 || v > vdTotalSeg() - 0.5) {
                        aviso("No se pueden mover todos así: algún cambio quedaría pegado al anterior "
                                + "o al final del audio. Ajusta ese cambio por separado.");
                        return;
                    }
                    prueba.add(v);
                    antes = v;
                }
                vdCambios.clear();
                vdCambios.addAll(prueba);
                vdRevisarCambios(regreso);
                aviso(nombre + ": listo.");
            });
        }
        boton("Sincronizar de nuevo", () -> vdSincronizar(regreso));
        boton("Volver", regreso);
    }

    private String vdTextoCambio(int idx) {
        return "Este cambio ocurre en " + vdMomento(vdCambios.get(idx)) + ".";
    }

    private void vdAjustarCambio(final int idx, final Runnable regreso) {
        if (idx < 0 || idx >= vdCambios.size() || idx + 1 >= vdImagenes.size()) {
            vdRevisarCambios(regreso);
            return;
        }
        final int k = vdCambios.size();
        nuevaPantalla("Cambio " + (idx + 1) + " de " + k, () -> vdRevisarCambios(regreso));
        String t = "Aquí la " + vdQueImagen(idx) + " pasa a la " + vdQueImagen(idx + 1) + ".";
        texto(t);
        final TextView momento = texto(vdTextoCambio(idx));
        momento.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        final TextView estado = texto("Toca Escuchar el cambio: oirás 3 segundos antes y 3 después, "
                + "con un sonido justo cuando cambia la imagen.");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar el cambio, con un sonido en ese momento", () -> vdVistaCambio(idx, estado));
        final LongConsumer poner = marcos -> {
            double antes = idx == 0 ? 0 : vdCambios.get(idx - 1);
            double despues = idx == k - 1 ? vdTotalSeg() : vdCambios.get(idx + 1);
            double v = Math.round(marcos * 100.0 / Audio.HZ) / 100.0;
            double minimo = antes + 0.5;
            double maximo = despues - 0.5;
            String aviso = "";
            if (v < minimo) {
                v = minimo;
                aviso = " No puede quedar antes de medio segundo después del cambio anterior.";
            } else if (v > maximo) {
                v = maximo;
                aviso = " No puede quedar a menos de medio segundo del siguiente cambio o del final.";
            }
            vdCambios.set(idx, v);
            momento.setText(vdTextoCambio(idx) + aviso);
        };
        final String[] nombres = {"Mover un segundo antes", "Mover medio segundo antes",
            "Mover una décima antes", "Mover una décima después", "Mover medio segundo después",
            "Mover un segundo después"};
        final double[] saltos = {-1, -0.5, -0.1, 0.1, 0.5, 1};
        for (int j = 0; j < nombres.length; j++) {
            final double d = saltos[j];
            boton(nombres[j], () -> poner.accept(Math.round((vdCambios.get(idx) + d) * Audio.HZ)));
        }
        barra("Barra del momento del cambio", vdAudioMarcos,
                () -> Math.round(vdCambios.get(idx) * Audio.HZ), poner);
        if (idx > 0) {
            boton("Ir al cambio anterior", () -> vdAjustarCambio(idx - 1, regreso));
        }
        if (idx < k - 1) {
            boton("Ir al cambio siguiente", () -> vdAjustarCambio(idx + 1, regreso));
        }
        boton("Volver a la lista de cambios", () -> vdRevisarCambios(regreso));
    }

    /** Reproduce 3 segundos antes y 3 después del cambio, con el sonido de transición encima. */
    private void vdVistaCambio(final int idx, final TextView estado) {
        final double t = vdCambios.get(idx);
        final File pcm = vdAudioPcm;
        final int tipo = vdTransTipo;
        final double g = Math.max(60, vdTransVol) / 100.0;
        final int id = pantallaId;
        detenerVista();
        estado.setText("Preparando la escucha.");
        new Thread(() -> {
            short[] datos = null;
            String error = null;
            try {
                long cambio = Math.round(t * Audio.HZ);
                long desde = Math.max(0, cambio - 3L * Audio.HZ);
                datos = Audio.tramo(pcm, desde, 6);
                short[] sonido = Audio.sonidoTransicion(tipo);
                int salto = (int) (cambio - desde);
                for (int i = 0; i < sonido.length / 2; i++) {
                    int q = salto + i;
                    if (2 * q + 1 >= datos.length) break;
                    for (int ch = 0; ch < 2; ch++) {
                        int v = Math.round((float) (datos[2 * q + ch] + sonido[2 * i + ch] * g));
                        datos[2 * q + ch] = (short) Math.max(-32768, Math.min(32767, v));
                    }
                }
            } catch (Throwable e) {
                error = textoError(e);
            }
            final short[] d = datos;
            final String falla = error;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                if (falla != null) {
                    estado.setText(falla);
                    return;
                }
                estado.setText("Escuchando el cambio. El sonido marca el momento en que cambia la "
                        + "imagen.");
                reproducir(d, () -> {
                    if (id == pantallaId) estado.setText("Terminó la escucha.");
                });
            });
        }).start();
    }

    // ----- Pasos guiados -----

    private void vdInicio() {
        nuevaPantalla("Crear video con audio e imágenes", this::mostrarMenu);
        String t = "Vamos a crear un video con tu audio y una o varias imágenes. Te guiaré paso a "
                + "paso: elegir el audio, elegir las imágenes (y describirlas si quieres), el tamaño "
                + "y el encuadre, cuánto dura cada imagen (en partes iguales, a mano o sincronizada "
                + "escuchando el audio), el zoom, el sonido y la transición "
                + "visual entre imágenes, el filtro de color, el destello de luz, y exportar el video. El texto sobre "
                + "las imágenes, con su animación, se pone al tocar cada imagen de la lista.";
        texto(t);
        guia(t);
        boton("Comenzar", this::vdPasoAudio);
        botonRecuperar();
        boton("Abrir un proyecto guardado", this::mostrarProyectos);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void vdPasoAudio() {
        nuevaPantalla("Paso 1: el audio del video", this::vdInicio);
        String t = "Elige el audio que sonará en el video. Puede ser un archivo tuyo o la última "
                + "mezcla que hiciste aquí. También puedes marcar la casilla para crear el video "
                + "sin audio, solo con imágenes. Una vez elegido el audio, más abajo puedes "
                + "ponerle música de fondo y cambiar su volumen.";
        texto(t);
        guia(t);
        vdBloqueAudio(this::vdPasoAudio);
        if (vdTieneAudio()) boton("Siguiente: elegir las imágenes", this::vdPasoImagenes);
        boton("Atrás", this::vdInicio);
    }

    private void vdPasoImagenes() {
        nuevaPantalla("Paso 2: las imágenes", this::vdPasoAudio);
        String t = "Elige una o varias imágenes. Aparecerán en el orden de la lista. Reviso el tamaño y "
                + "el enfoque de cada una, porque una imagen borrosa o pequeña hace que el video se "
                + "vea mal y las plataformas lo recomienden menos. Si quieres, Gemini te describe "
                + "cada imagen para que sepas qué fotos agregaste.";
        texto(t);
        guia(t);
        vdBloqueImagenes(this::vdPasoImagenes);
        if (!vdImagenes.isEmpty()) boton("Siguiente: tamaño y encuadre", this::vdPasoFormato);
        boton("Atrás", this::vdPasoAudio);
    }

    private void vdPasoFormato() {
        nuevaPantalla("Paso 3: tamaño y encuadre", this::vdPasoImagenes);
        String t = "Elige el tamaño del video según dónde lo vas a publicar. Para el encuadre, la "
                + "opción de fondo borroso muestra la imagen completa sin recortar nada importante.";
        texto(t);
        guia(t);
        vdBloqueFormato();
        boton("Siguiente: duración de las imágenes", this::vdPasoDuracion);
        boton("Atrás", this::vdPasoImagenes);
    }

    private void vdPasoDuracion() {
        nuevaPantalla("Paso 4: duración de las imágenes", this::vdPasoFormato);
        String t = "Decide cuánto dura cada imagen: repartidas en partes iguales a lo largo del audio, "
                + "con la duración que tú elijas para cada una, o sincronizadas escuchando el audio "
                + "y tocando Siguiente foto en el momento en que quieres que cambie.";
        texto(t);
        guia(t);
        vdBloqueDuracion(this::vdPasoDuracion);
        boton("Siguiente: zoom y movimiento, transiciones, filtros y destello", this::vdPasoEfectos);
        boton("Atrás", this::vdPasoFormato);
    }

    private void vdPasoEfectos() {
        nuevaPantalla("Paso 5: zoom y movimiento, transiciones, filtros y destello", this::vdPasoDuracion);
        String t = "Adornos opcionales. El zoom y el deslizamiento dan movimiento a las imágenes: en "
                + "Movimiento en todas las imágenes toca el botón varias veces para ver todas las "
                + "opciones. El sonido de "
                + "transición marca el momento exacto en que pasa de una imagen a la siguiente. La "
                + "transición visual, como un fundido o un deslizamiento, hace que el cambio se vea "
                + "suave. El filtro de color y la viñeta cambian el aspecto de todas las "
                + "imágenes. El destello ilumina un instante la imagen nueva.";
        texto(t);
        guia(t);
        vdBloqueEfectos(this::vdPasoEfectos);
        boton("Siguiente: crear el video", this::vdPasoExportar);
        boton("Atrás", this::vdPasoDuracion);
    }

    private void vdPasoExportar() {
        nuevaPantalla("Paso 6: crear el video", this::vdPasoEfectos);
        String t = "Último paso. Elige el nombre del archivo y crea el video. También puedes guardar "
                + "el trabajo como proyecto.";
        texto(t);
        guia(t);
        vdBloqueExportar(this::vdPasoExportar);
        boton("Atrás", this::vdPasoEfectos);
    }

    // ----- Modo manual -----

    private void vdManual() {
        nuevaPantalla("Crear video, modo manual", this::mostrarMenu);
        texto("En modo manual tienes todas las opciones en esta pantalla, sin pasos guiados.");
        encabezado("Audio");
        vdBloqueAudio(this::vdManual);
        encabezado("Imágenes");
        vdBloqueImagenes(this::vdManual);
        if (!vdTieneAudio() || vdImagenes.isEmpty()) {
            texto("Cuando elijas el audio (o marques crear el video sin audio) y al menos una imagen, aparecerán los demás ajustes.");
            botonRecuperar();
            boton("Abrir un proyecto guardado", this::mostrarProyectos);
            boton("Volver al menú", this::mostrarMenu);
            return;
        }
        encabezado("Tamaño y encuadre");
        vdBloqueFormato();
        encabezado("Duración de las imágenes");
        vdBloqueDuracion(this::vdManual);
        vdBloqueEfectos(this::vdManual);
        encabezado("Crear el video");
        vdBloqueExportar(this::vdManual);
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // AGREGAR UN AUDIO A UN VIDEO DEL TELÉFONO
    // =====================================================================

    private boolean avMezcla() {
        return avModo == 1 && avInfo != null && avInfo.audio;
    }

    private boolean avListo() {
        return avInfo != null && avNuevoPcm != null;
    }

    private long avTotalMarcos() {
        return Math.max(1, Math.round(avInfo.seg * Audio.HZ));
    }

    private Audio.AjustesAv ajustesAv() {
        Audio.AjustesAv a = new Audio.AjustesAv();
        a.mezclar = avMezcla();
        a.volOrig = avVolOrig;
        a.volNuevo = avVolNuevo;
        a.inicioSeg = avInicio;
        a.repetir = avRepetir;
        a.desvanecer = avDesvanecer;
        return a;
    }

    private String avEstadoVolumenes() {
        String s = "Audio nuevo al " + avVolNuevo + " por ciento.";
        if (avMezcla()) s = "Audio original del video al " + avVolOrig + " por ciento. " + s;
        return s;
    }

    // ----- Bloques -----

    private void avBloqueVideo(final Runnable refrescar) {
        boolean hay = avInfo != null;
        if (hay) {
            texto("Video: " + avVideoNombre + ". Dura " + textoDuracion(Math.round(avInfo.seg))
                    + ". Tamaño: " + avInfo.ancho + " por " + avInfo.alto + " píxeles. "
                    + (avInfo.audio ? "Ya tiene audio." : "No tiene audio."));
        } else {
            texto("Todavía no elegiste el video.");
        }
        boton(hay ? "Cambiar el video" : "Elegir el video", () ->
                elegirArchivo(PEDIDO_VIDEO, "video/*", false, uris -> {
                    final Uri u = uris.get(0);
                    final String nombre = nombreDe(u);
                    final Video.Info[] info = new Video.Info[1];
                    trabajar("Revisando el video", "Estoy leyendo los datos de " + nombre + ".",
                            (p, c) -> info[0] = Video.info(this, u),
                            () -> {
                                avUsarVideo(u, nombre, info[0]);
                                refrescar.run();
                            }, refrescar);
                }));
    }

    private void avBloqueAudio(final Runnable refrescar) {
        boolean hay = avNuevoPcm != null;
        if (hay) {
            texto("Audio nuevo: " + avNuevoNombre + ". " + textoFragmento(avFrag, avNuevoMarcos));
        } else {
            texto("Todavía no elegiste el audio nuevo.");
        }
        boton(hay ? "Cambiar el audio nuevo" : "Elegir el audio nuevo", () ->
                elegirArchivo(PEDIDO_AUDIO_NUEVO, "audio/*", false, uris ->
                        avCargarAudio(uris.get(0), nombreDe(uris.get(0)), refrescar, refrescar)));
        avBloqueFragmento(refrescar);
    }

    private void avUsarVideo(Uri u, String nombre, Video.Info info) {
        avVideoUri = u;
        avVideoNombre = nombre;
        avInfo = info;
        avOrigPcm = null;
        if (!avInfo.audio) avCambiarModo(0);
        avInicio = entre(avInicio, 0, Math.max(0, (int) avInfo.seg - 1));
    }

    private void avCargarAudio(final Uri u, final String nombre, final Runnable alTerminar,
            final Runnable atras) {
        final File pcm = cache("av_nuevo.pcm");
        prepararAudio(u, nombre, pcm, marcos -> {
            avNuevoNombre = nombre;
            avNuevoPcm = pcm;
            avNuevoMarcos = marcos;
            avFrag.nuevo(pcm, marcos);
            alTerminar.run();
        }, atras);
    }

    private void avBloqueModo(final Runnable refrescar) {
        if (avInfo == null) return;
        if (!avInfo.audio) {
            texto("Este video no tiene audio, así que el audio nuevo se agrega tal cual.");
            return;
        }
        texto("Este video ya tiene su propio audio. Elige qué hacer con él.");
        ciclo("Qué hacer con el audio del video", new String[] {
            "Reemplazarlo: solo se oirá el audio nuevo",
            "Conservarlo y mezclar el audio nuevo con él"}, () -> avModo, v -> {
                avCambiarModo(v);
                refrescar.run();
            });
        texto(avEstadoVolumenes());
    }

    /** Cada modo recuerda su propio volumen del audio nuevo, para que no se quede en 30. */
    private void avCambiarModo(int modo) {
        if (modo == avModo) return;
        if (avModo == 1) avVolMezclando = avVolNuevo;
        else avVolReemplazando = avVolNuevo;
        avModo = modo;
        avVolNuevo = modo == 1 ? avVolMezclando : avVolReemplazando;
    }

    private void avBloqueVolumenes(Runnable alCambiar) {
        if (avMezcla()) {
            ajustador("Volumen del audio original del video", () -> avVolOrig, " por ciento",
                    "Bajar el volumen del audio original", "Subir el volumen del audio original",
                    () -> avVolOrig = Math.max(0, avVolOrig - 10),
                    () -> avVolOrig = Math.min(150, avVolOrig + 10), alCambiar);
        }
        ajustador("Volumen del audio nuevo", () -> avVolNuevo, " por ciento",
                "Bajar el volumen del audio nuevo", "Subir el volumen del audio nuevo",
                () -> avVolNuevo = Math.max(0, avVolNuevo - 5),
                () -> avVolNuevo = Math.min(150, avVolNuevo + 5), alCambiar);
    }

    /** Cuánto duran el video y el audio nuevo, y qué pasará con lo que sobre o falte. */
    private String avTextoDuraciones() {
        String d = "El video dura " + textoDuracion(Math.round(avInfo.seg)) + ". El audio nuevo dura "
                + duracion(avNuevoMarcos) + " y empieza en el segundo " + avInicio + ".";
        long fin = avNuevoMarcos + (long) avInicio * Audio.HZ;
        if (fin > avTotalMarcos() + Audio.HZ / 10) {
            d += " El audio nuevo se cortará cuando termine el video.";
        } else if (fin >= avTotalMarcos() - Audio.HZ / 10) {
            d += " El audio nuevo llega justo hasta el final del video.";
        } else if (avRepetir) {
            d += " Como termina antes, se repetirá hasta el final del video.";
        } else {
            d += " Como termina antes, el resto del video quedará sin el audio nuevo"
                    + (avMezcla() ? ", solo con su audio original." : ", en silencio.");
        }
        return d;
    }

    private void avBloqueInicio() {
        if (!avListo()) return;
        final TextView resumen = texto(avTextoDuraciones());
        resumen.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        casilla("Repetir el audio nuevo si es más corto que el video", avRepetir, m -> {
            avRepetir = m;
            resumen.setText(avTextoDuraciones());
        });
        casilla("Desvanecer el audio nuevo al empezar y al terminar", avDesvanecer,
                m -> avDesvanecer = m);
        final int max = Math.max(0, (int) avInfo.seg - 1);
        final int[] pasos = {-10, -1, 1, 10};
        final String[] nombres = {"Empezar 10 segundos antes", "Empezar 1 segundo antes",
            "Empezar 1 segundo después", "Empezar 10 segundos después"};
        for (int k = 0; k < pasos.length; k++) {
            final int paso = pasos[k];
            boton(nombres[k], () -> {
                avInicio = entre(avInicio + paso, 0, max);
                resumen.setText(avTextoDuraciones());
            });
        }
    }

    /** Si hay que conservar el audio del video y aún no se lee, lo lee y sigue con luego. */
    private void avAsegurarOriginal(final Runnable luego, final Runnable atras) {
        if (!avMezcla() || avOrigPcm != null) {
            luego.run();
            return;
        }
        final File pcm = cache("av_original.pcm");
        prepararAudio(avVideoUri, avVideoNombre, pcm, marcos -> {
            avOrigPcm = pcm;
            luego.run();
        }, atras);
    }

    private void avBloqueVista(boolean conPreguntas, final Runnable refrescar) {
        final TextView estado = texto(avEstadoVolumenes());
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar la vista previa", () -> avVista(estado, "", refrescar));
        if (conPreguntas) {
            encabezado("Según lo que escuchas");
            boton("El audio nuevo se oye muy fuerte", () -> {
                avVolNuevo = Math.max(0, avVolNuevo - 5);
                avVista(estado, "Bajé el audio nuevo.", refrescar);
            });
            boton("El audio nuevo casi no se oye", () -> {
                avVolNuevo = Math.min(150, avVolNuevo + 5);
                avVista(estado, "Subí el audio nuevo.", refrescar);
            });
            if (avMezcla()) {
                boton("No entiendo bien el audio original", () -> {
                    avVolNuevo = Math.max(0, avVolNuevo - 10);
                    avVolOrig = Math.min(150, avVolOrig + 10);
                    avVista(estado, "Bajé el audio nuevo y subí el original.", refrescar);
                });
            }
        }
    }

    private void avVista(final TextView estado, final String antes, final Runnable refrescar) {
        if (avMezcla() && avOrigPcm == null) {
            avAsegurarOriginal(() -> {
                refrescar.run();
                aviso("Listo. Ya puedes escuchar la vista previa.");
                guia("Listo. Ya puedes escuchar la vista previa.");
            }, refrescar);
            return;
        }
        detenerVista();
        if (tts != null) tts.stop();
        final int id = pantallaId;
        final Audio.AjustesAv a = ajustesAv();
        final File orig = avMezcla() ? avOrigPcm : null;
        final File nuevo = avNuevoPcm;
        final long total = avTotalMarcos();
        final String prefijo = antes.isEmpty() ? "" : antes + " ";
        estado.setText(prefijo + avEstadoVolumenes() + " Preparando la vista previa.");
        new Thread(() -> {
            short[] datos = null;
            String error = null;
            try {
                datos = Audio.vistaPreviaVideo(orig, nuevo, a, total);
            } catch (Throwable e) {
                error = textoError(e);
            }
            final short[] d = datos;
            final String falla = error;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                if (falla != null) {
                    estado.setText(falla);
                    return;
                }
                estado.setText(prefijo + avEstadoVolumenes() + " Escuchando la vista previa.");
                reproducir(d, () -> {
                    if (id != pantallaId) return;
                    estado.setText(avEstadoVolumenes() + " Terminó la vista previa.");
                    guia("Terminó la vista previa. Dime cómo se oyó.");
                });
            });
        }).start();
    }

    private void avBloqueExportar(final Runnable volverAqui) {
        texto("El video final durará lo mismo que el original: "
                + textoDuracion(Math.round(avInfo.seg)) + ". El video no se vuelve a codificar, así "
                + "que no pierde calidad y el proceso es rápido.");
        final EditText nombre = campoNombre("Nombre del archivo", avNombreSalida);
        boton("Crear el video con el audio nuevo", () -> {
            avNombreSalida = nombre.getText().toString();
            avExportar(volverAqui);
        });
    }

    private void avExportar(final Runnable volverAqui) {
        avAsegurarOriginal(() -> avExportarYa(volverAqui), volverAqui);
    }

    private void avExportarYa(final Runnable volverAqui) {
        final Audio.AjustesAv a = ajustesAv();
        final long total = avTotalMarcos();
        final File orig = avMezcla() ? avOrigPcm : null;
        final File nuevo = avNuevoPcm;
        final Uri video = avVideoUri;
        final int giro = avInfo.giro;
        final double seg = avInfo.seg;
        final String nombre = nombreArchivo(avNombreSalida, "Video con audio nuevo") + ".mp4";
        final File m4a = cache("av_salida.m4a");
        final File fin = cache("av_final.mp4");
        final Uri[] resultado = new Uri[1];
        trabajar("Creando el video",
                "Estoy poniendo el audio nuevo en tu video. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        m4a.delete();
                        fin.delete();
                        Audio.exportarAudioVideo(orig, nuevo, a, total, m4a, escalar(p, 0, 80), c);
                        Video.unirConAudio(this, video, m4a, giro, seg, fin, escalar(p, 80, 98), c);
                        resultado[0] = Audio.guardar(this, fin, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        m4a.delete();
                        fin.delete();
                    }
                },
                () -> avResultado(resultado[0], nombre), volverAqui);
    }

    private void avResultado(final Uri uri, String nombre) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        nuevaPantalla("Video guardado", this::mostrarMenu);
        String t = "Tu video se guardó en la carpeta Películas, dentro de la carpeta " + Audio.CARPETA
                + ", con el nombre " + guardado + ".";
        texto(t);
        guia("Listo. " + t);
        boton("Reproducir el video", () -> abrirArchivo(uri, "video/mp4"));
        boton("Compartir el video", () -> compartir(uri, "video/mp4"));
        botonEliminar(uri, true);
        botonesDelVideo(uri, guardado);
        boton("Probar otro audio con este mismo video", () -> {
            avNuevoPcm = null;
            empezar(this::avPasoAudio, this::avManual);
        });
        boton("Volver al menú", this::mostrarMenu);
    }

    // ----- Pasos guiados -----

    private void avInicio() {
        nuevaPantalla("Agregar un audio a un video", this::mostrarMenu);
        String t = "Vamos a ponerle un audio nuevo a un video que ya tienes en el teléfono: una "
                + "música, una narración o lo que quieras. Puedes reemplazar el audio del video o "
                + "mezclarlo con el nuevo. Te guiaré paso a paso: el video, el audio nuevo, qué hacer "
                + "con el audio original y los volúmenes, cuándo empieza, una vista previa y por "
                + "último crear el video.";
        texto(t);
        guia(t);
        boton("Comenzar", this::avPasoVideo);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void avPasoVideo() {
        nuevaPantalla("Paso 1: el video", this::avInicio);
        String t = "Elige el video del teléfono al que quieres ponerle el audio nuevo.";
        texto(t);
        guia(t);
        avBloqueVideo(this::avPasoVideo);
        if (avInfo != null) boton("Siguiente: elegir el audio nuevo", this::avPasoAudio);
        boton("Atrás", this::avInicio);
    }

    private void avPasoAudio() {
        nuevaPantalla("Paso 2: el audio nuevo", this::avPasoVideo);
        String t = "Elige el audio que quieres poner. Puede ser MP3, M4A, WAV u otros formatos, o un "
                + "video del que quieras usar solo el sonido.";
        texto(t);
        guia(t);
        avBloqueAudio(this::avPasoAudio);
        if (avNuevoPcm != null) boton("Siguiente: audio original y volúmenes", this::avPasoModo);
        boton("Atrás", this::avPasoVideo);
    }

    private void avPasoModo() {
        nuevaPantalla("Paso 3: audio original y volúmenes", this::avPasoAudio);
        String t = "Decide qué pasa con el audio que ya tiene el video y ajusta los volúmenes. Para "
                + "una música de fondo, el audio nuevo suele ir entre 15 y 30 por ciento. Lo "
                + "comprobarás en la vista previa.";
        texto(t);
        guia(t);
        avBloqueModo(this::avPasoModo);
        avBloqueVolumenes(null);
        boton("Siguiente: cuándo empieza el audio nuevo", this::avPasoInicio);
        boton("Atrás", this::avPasoAudio);
    }

    private void avPasoInicio() {
        nuevaPantalla("Paso 4: cuándo empieza", this::avPasoModo);
        String t = "Elige en qué segundo del video empieza el audio nuevo y qué pasa si duran distinto.";
        texto(t);
        guia(t);
        avBloqueInicio();
        boton("Siguiente: escuchar la vista previa", this::avPasoVista);
        boton("Atrás", this::avPasoModo);
    }

    private void avPasoVista() {
        nuevaPantalla("Paso 5: vista previa", this::avPasoInicio);
        String t = "Escucharás un fragmento de unos 20 segundos del audio final del video. Después dime "
                + "cómo se oyó y lo ajusto. Puedes repetirlo las veces que quieras.";
        texto(t);
        guia(t);
        avBloqueVista(true, this::avPasoVista);
        boton("Se oye bien, continuar", this::avPasoExportar);
        boton("Atrás", this::avPasoInicio);
    }

    private void avPasoExportar() {
        nuevaPantalla("Paso 6: crear el video", this::avPasoVista);
        String t = "Último paso. Elige el nombre del archivo y crea el video.";
        texto(t);
        guia(t);
        avBloqueExportar(this::avPasoExportar);
        boton("Atrás", this::avPasoVista);
    }

    // ----- Modo manual -----

    private void avManual() {
        nuevaPantalla("Agregar audio a un video, modo manual", this::mostrarMenu);
        texto("En modo manual tienes todas las opciones en esta pantalla, sin pasos guiados.");
        encabezado("Video");
        avBloqueVideo(this::avManual);
        encabezado("Audio nuevo");
        avBloqueAudio(this::avManual);
        if (!avListo()) {
            texto("Cuando elijas el video y el audio nuevo, aparecerán los demás ajustes.");
            boton("Volver al menú", this::mostrarMenu);
            return;
        }
        encabezado("Audio original y volúmenes");
        avBloqueModo(this::avManual);
        avBloqueVolumenes(null);
        encabezado("Cuándo empieza y duración");
        avBloqueInicio();
        encabezado("Vista previa");
        avBloqueVista(false, this::avManual);
        encabezado("Crear el video");
        avBloqueExportar(this::avManual);
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // CAMBIAR LA VOZ DE UN AUDIO CON EFECTOS
    // =====================================================================

    private String vzEstado() {
        return Efectos.NOMBRES[vzEfecto] + ". " + Efectos.resumen(vzEfecto, vzIntensidad);
    }

    private void vzBloqueAudio(final Runnable refrescar) {
        boolean hay = vzPcm != null;
        if (hay) {
            texto("Audio: " + vzNombre + ". Dura " + duracion(vzMarcos) + ".");
        } else {
            texto("Todavía no elegiste el audio.");
        }
        boton(hay ? "Cambiar el audio" : "Elegir el audio", () ->
                elegirArchivo(PEDIDO_VOZ_EFECTO, "audio/*", false, uris ->
                        vzCargar(uris.get(0), nombreDe(uris.get(0)), refrescar, refrescar)));
    }

    private void vzCargar(final Uri u, final String nombre, final Runnable alTerminar,
            final Runnable atras) {
        final File pcm = cache("voz_efecto.pcm");
        prepararAudio(u, nombre, pcm, marcos -> {
            vzNombre = nombre;
            vzPcm = pcm;
            vzMarcos = marcos;
            alTerminar.run();
        }, atras);
    }

    /** El orden en que se muestran los efectos: la armonía va junto al dúo y antes del ecualizador. */
    private static int[] ordenEfectos() {
        int n = Efectos.NOMBRES.length;
        int[] o = new int[n];
        int k = 0;
        for (int i = 0; i < Efectos.EQ0; i++) o[k++] = i;
        for (int i = Efectos.ARMONIA_AGUDA; i < n; i++) o[k++] = i;
        for (int i = Efectos.EQ0; i < Efectos.ARMONIA_AGUDA; i++) o[k++] = i;
        return o;
    }

    private void vzBloqueEfecto(final Runnable refrescar) {
        texto("Efecto elegido: " + Efectos.NOMBRES[vzEfecto] + ". " + Efectos.DESCRIPCIONES[vzEfecto]);
        final int[] orden = ordenEfectos();
        for (int pos = 0; pos < orden.length; pos++) {
            final int idx = orden[pos];
            final int i = idx;
            if (pos == 0) encabezado("Efectos de voz");
            if (i == Efectos.ARMONIA_AGUDA) encabezado("Armonía: una segunda voz");
            if (i == Efectos.EQ0) encabezado("Ecualizador con presets");
            boton(Efectos.NOMBRES[i] + (i == vzEfecto ? ". Elegido." : ""), () -> {
                vzEfecto = idx;
                refrescar.run();
                guia(Efectos.DESCRIPCIONES[idx]);
            });
        }
    }

    private void vzBloqueIntensidad() {
        final TextView res = texto(Efectos.resumen(vzEfecto, vzIntensidad));
        res.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        ajustador("Intensidad del efecto", () -> vzIntensidad, " de 10",
                "Bajar la intensidad", "Subir la intensidad",
                () -> vzIntensidad = Math.max(1, vzIntensidad - 1),
                () -> vzIntensidad = Math.min(10, vzIntensidad + 1),
                () -> res.setText(Efectos.resumen(vzEfecto, vzIntensidad)));
    }

    private void vzBloqueVista(boolean conPreguntas) {
        final TextView estado = texto(vzEstado());
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar con el efecto", () -> vzReproducir(estado, "", true));
        boton("Escuchar el original, sin efecto", () -> vzReproducir(estado, "", false));
        if (conPreguntas) {
            encabezado("Según lo que escuchas");
            boton("El efecto es demasiado fuerte", () -> {
                vzIntensidad = Math.max(1, vzIntensidad - 2);
                vzReproducir(estado, "Bajé la intensidad.", true);
            });
            boton("Casi no se nota el efecto", () -> {
                vzIntensidad = Math.min(10, vzIntensidad + 2);
                vzReproducir(estado, "Subí la intensidad.", true);
            });
        }
    }

    private void vzReproducir(final TextView estado, final String antes, final boolean conEfecto) {
        detenerVista();
        if (tts != null) tts.stop();
        final int id = pantallaId;
        final File pcm = vzPcm;
        final int efecto = vzEfecto;
        final int intensidad = vzIntensidad;
        final String prefijo = antes.isEmpty() ? "" : antes + " ";
        estado.setText(prefijo + vzEstado() + " Preparando la vista previa.");
        new Thread(() -> {
            short[] datos = null;
            String error = null;
            try {
                datos = Audio.vistaPreviaEfecto(pcm, efecto, intensidad, conEfecto);
            } catch (Throwable e) {
                error = textoError(e);
            }
            final short[] d = datos;
            final String falla = error;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                if (falla != null) {
                    estado.setText(falla);
                    return;
                }
                estado.setText(prefijo + vzEstado()
                        + (conEfecto ? " Escuchando con el efecto." : " Escuchando el original."));
                reproducir(d, () -> {
                    if (id != pantallaId) return;
                    estado.setText(vzEstado() + " Terminó la vista previa.");
                    guia("Terminó la vista previa. Dime cómo se oyó.");
                });
            });
        }).start();
    }

    private void vzBloqueExportar(final Runnable volverAqui) {
        texto("El audio final durará un poco más que el original si el efecto deja una cola, como el "
                + "eco o la cueva.");
        final EditText nombre = campoNombre("Nombre del archivo", vzNombreSalida);
        ciclo("Formato", Mp3.FORMATOS, () -> vzFormato, v -> vzFormato = v);
        boton("Guardar el audio con el efecto", () -> {
            vzNombreSalida = nombre.getText().toString();
            vzExportar(volverAqui);
        });
    }

    private void vzExportar(final Runnable volverAqui) {
        final boolean mp3 = vzFormato == 2;
        // Para MP3 primero se hace un WAV de trabajo y después se comprime.
        final boolean wav = vzFormato == 1 || mp3;
        final String nombre = nombreArchivo(vzNombreSalida, "Audio con efecto de voz")
                + Mp3.extension(vzFormato);
        final String mime = Mp3.mime(vzFormato);
        final File tmp = cache(wav ? "voz_salida.wav" : "voz_salida.m4a");
        final File pcm = vzPcm;
        final int efecto = vzEfecto;
        final int intensidad = vzIntensidad;
        final Uri[] resultado = new Uri[1];
        trabajar("Aplicando el efecto",
                "Estoy cambiando la voz y guardando tu audio. Puede tardar un poco si es largo. "
                        + "Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        tmp.delete();
                        Audio.exportarEfecto(pcm, efecto, intensidad, wav, tmp, p, c);
                        resultado[0] = guardarAudio(tmp, nombre, mime, mp3, c);
                    } finally {
                        tmp.delete();
                    }
                },
                () -> vzResultado(resultado[0], nombre, mime), volverAqui);
    }

    private void vzResultado(final Uri uri, String nombre, final String mime) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        ultimaMezclaUri = uri;
        ultimaMezclaNombre = guardado;
        nuevaPantalla("Audio guardado", this::mostrarMenu);
        String t = "Tu audio se guardó en la carpeta Música, dentro de la carpeta " + Audio.CARPETA
                + ", con el nombre " + guardado + ".";
        texto(t);
        guia("Listo. " + t);
        boton("Reproducir el audio", () -> abrirArchivo(uri, mime));
        boton("Compartir el audio", () -> compartir(uri, mime));
        botonEliminar(uri, false);
        boton("Crear un video con este audio", () -> vdUsarAudioExistente(uri, guardado));
        boton("Probar otro efecto con el mismo audio", () ->
                empezar(this::vzPasoEfecto, this::vzManual));
        boton("Volver al menú", this::mostrarMenu);
    }

    // ----- Pasos guiados -----

    private void vzInicio() {
        nuevaPantalla("Cambiar la voz con efectos", this::mostrarMenu);
        String t = "Vamos a cambiar la voz de un audio con un efecto: ardilla, gigante, robot, eco, "
                + "cueva, teléfono antiguo, dúo, que hace sonar la voz doble, o armonía, que suma "
                + "una segunda voz en otro tono, más aguda o más grave. También hay un "
                + "ecualizador con presets para dar más claridad, más graves, más agudos o quitar el "
                + "retumbo. Te guiaré paso a paso: el audio, el efecto, la intensidad con una vista "
                + "previa, y por último guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::vzPasoAudio);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void vzPasoAudio() {
        nuevaPantalla("Paso 1: el audio", this::vzInicio);
        String t = "Elige el audio al que quieres cambiarle la voz. Puede ser MP3, M4A, WAV u otros "
                + "formatos.";
        texto(t);
        guia(t);
        vzBloqueAudio(this::vzPasoAudio);
        if (vzPcm != null) boton("Siguiente: elegir el efecto", this::vzPasoEfecto);
        boton("Atrás", this::vzInicio);
    }

    private void vzPasoEfecto() {
        nuevaPantalla("Paso 2: el efecto", this::vzPasoAudio);
        String t = "Elige un efecto de voz o un preset del ecualizador. Después podrás ajustar su "
                + "intensidad y escucharlo.";
        texto(t);
        guia(t);
        vzBloqueEfecto(this::vzPasoEfecto);
        boton("Siguiente: intensidad y vista previa", this::vzPasoVista);
        boton("Atrás", this::vzPasoAudio);
    }

    private void vzPasoVista() {
        nuevaPantalla("Paso 3: intensidad y vista previa", this::vzPasoEfecto);
        String t = "Ajusta la intensidad y escucha un fragmento de unos 20 segundos. Después dime cómo "
                + "se oyó y lo ajusto. También puedes escuchar el original para comparar.";
        texto(t);
        guia(t);
        vzBloqueIntensidad();
        vzBloqueVista(true);
        boton("Se oye bien, continuar", this::vzPasoExportar);
        boton("Atrás", this::vzPasoEfecto);
    }

    private void vzPasoExportar() {
        nuevaPantalla("Paso 4: guardar", this::vzPasoVista);
        String t = "Último paso. Elige el nombre y el formato, y guarda el audio con el efecto.";
        texto(t);
        guia(t);
        vzBloqueExportar(this::vzPasoExportar);
        boton("Atrás", this::vzPasoVista);
    }

    // ----- Modo manual -----

    private void vzManual() {
        nuevaPantalla("Cambiar la voz, modo manual", this::mostrarMenu);
        texto("En modo manual tienes todas las opciones en esta pantalla, sin pasos guiados.");
        encabezado("Audio");
        vzBloqueAudio(this::vzManual);
        if (vzPcm == null) {
            texto("Cuando elijas el audio, aparecerán los demás ajustes.");
            boton("Volver al menú", this::mostrarMenu);
            return;
        }
        encabezado("Efecto");
        vzBloqueEfecto(this::vzManual);
        encabezado("Intensidad");
        vzBloqueIntensidad();
        encabezado("Vista previa");
        vzBloqueVista(false);
        encabezado("Guardar");
        vzBloqueExportar(this::vzManual);
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // AFINADOR DE GUITARRA (versión 2.12, sugerencia de la comunidad)
    // =====================================================================

    private final Afinador afinador = new Afinador();
    private int afCuerda = 0; // 0: reconocer sola; 1 a 6: de la sexta a la primera
    private static final String[] AF_OPCIONES = {"reconocer la cuerda sola", "sexta, Mi grave",
        "quinta, La", "cuarta, Re", "tercera, Sol", "segunda, Si", "primera, Mi agudo"};
    private final double[] afLecturas = new double[4];
    private int afCuantas = 0;
    private long afCallarHasta = 0; // mientras habla el teléfono no se escucha, para no oírse a sí mismo
    private long afRepetirDesde = 0;
    private String afUltimo = "";
    private TextView afEstado;

    private void afAbrir() {
        nuevaPantalla("Afinador de guitarra", this::mostrarMenu);
        String t = "Toca Empezar a escuchar, deja el teléfono cerca de la guitarra y pulsa una sola "
                + "cuerda, varias veces si hace falta. Te digo si está baja, alta o afinada; cuando "
                + "está afinada, además suena un aviso y vibra. Afinación estándar. Con audífonos "
                + "funciona mejor.";
        texto(t);
        guia(t);
        ciclo("Cuerda", AF_OPCIONES, () -> afCuerda, v -> {
            afCuerda = v;
            afCuantas = 0;
            afUltimo = "";
        });
        boton("Empezar a escuchar", () -> {
            if (grGrabando() || grEmpezando) {
                aviso("Estás grabando. Termina la grabación antes de afinar.");
                return;
            }
            conMicrofono(this::afEmpezar);
        });
        boton("Detener", () -> {
            afinador.detener();
            afEstado.setKeepScreenOn(false);
            afEstado.setText("Detenido.");
        });
        boton("Escuchar la nota de referencia", () -> {
            if (afCuerda == 0) {
                aviso("Elige primero una cuerda con el botón Cuerda.");
                return;
            }
            afCallarHasta = System.currentTimeMillis() + 2800;
            afCuantas = 0;
            reproducir(afTono(Afinador.FRECUENCIAS[afCuerda - 1], 2.0), () -> {
                // no hace falta
            });
        });
        boton("Repetir lo último", () -> {
            if (afUltimo.isEmpty()) aviso("Todavía no escuché ninguna nota.");
            else afDecir(afUltimo);
        });
        afEstado = texto("Sin escuchar.");
        boton("Volver al menú", this::mostrarMenu);
    }

    private void afEmpezar() {
        final int id = pantallaId;
        if (tts != null) tts.stop();
        detenerVista();
        afCuantas = 0;
        afUltimo = "";
        try {
            afinador.iniciar(new Afinador.Oyente() {
                @Override
                public void nota(double hz) {
                    runOnUiThread(() -> {
                        if (id == pantallaId && afinador.activo()) afLectura(hz);
                    });
                }

                @Override
                public void fallo(String mensaje) {
                    runOnUiThread(() -> {
                        if (id == pantallaId) afEstado.setText(mensaje);
                    });
                }
            });
            afEstado.setKeepScreenOn(true);
            afEstado.setText("Escuchando. Pulsa una cuerda.");
            afCallarHasta = System.currentTimeMillis() + 2000;
            afDecir("Escuchando. Pulsa una cuerda.");
        } catch (Exception e) {
            afEstado.setText(textoError(e));
        }
    }

    /** Junta varias lecturas parecidas antes de decir algo, para no hablar por cualquier ruido. */
    private void afLectura(double hz) {
        long ahora = System.currentTimeMillis();
        if (ahora < afCallarHasta || hz <= 0) {
            afCuantas = 0;
            return;
        }
        if (afCuantas > 0
                && Math.abs(Afinador.centesimas(hz, afLecturas[(afCuantas - 1) % 4])) > 35) {
            afCuantas = 0;
        }
        afLecturas[afCuantas % 4] = hz;
        afCuantas++;
        if (afCuantas < 3) return;
        int n = Math.min(3, afCuantas);
        double suma = 0;
        for (int i = 0; i < n; i++) suma += afLecturas[(afCuantas - 1 - i) % 4];
        double media = suma / n;
        int cuerda = afCuerda == 0 ? Afinador.cuerdaCercana(media) : afCuerda - 1;
        double c = Afinador.centesimas(media, Afinador.FRECUENCIAS[cuerda]);
        String m = Afinador.CUERDAS[cuerda] + ": ";
        boolean afinada = Math.abs(c) <= 6;
        if (afinada) {
            m += "afinada.";
        } else {
            String cuanto = Math.abs(c) < 20 ? "un poco " : Math.abs(c) < 60 ? "" : "muy ";
            m += cuanto + (c < 0 ? "baja, aprieta la cuerda." : "alta, afloja la cuerda.");
        }
        if (m.equals(afUltimo) && ahora < afRepetirDesde) return;
        afUltimo = m;
        afCuantas = 0;
        afRepetirDesde = ahora + 6000;
        afEstado.setText(m + " Suena a " + Math.round(media) + " hercios.");
        if (afinada) {
            afEstado.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
            reproducir(afTono(880, 0.25), () -> {
                // no hace falta
            });
        }
        afCallarHasta = ahora + (afinada ? 2500 : 3000);
        afDecir(m);
    }

    /** Lo dice el lector de pantalla si está encendido; si no, la voz del teléfono. */
    private void afDecir(String s) {
        android.view.accessibility.AccessibilityManager am = (android.view.accessibility.AccessibilityManager)
                getSystemService(ACCESSIBILITY_SERVICE);
        if (am != null && am.isTouchExplorationEnabled()) {
            afEstado.announceForAccessibility(s);
        } else {
            habla(s, true);
        }
    }

    /** Un tono con dos armónicos, en estéreo, con subida y bajada suaves. */
    private static short[] afTono(double hz, double segundos) {
        int n = (int) (Audio.HZ * segundos);
        short[] d = new short[n * 2];
        for (int i = 0; i < n; i++) {
            double t = i / (double) Audio.HZ;
            double f = 2 * Math.PI * hz * t;
            double suave = Math.min(1, Math.min(i, n - i) / (Audio.HZ * 0.03));
            short v = (short) (7000 * suave * (Math.sin(f) + 0.5 * Math.sin(2 * f)
                    + 0.25 * Math.sin(3 * f)));
            d[2 * i] = v;
            d[2 * i + 1] = v;
        }
        return d;
    }

    // =====================================================================
    // CÁMARA CON GUÍA PARA SELFIE (versión 2.12)
    // =====================================================================

    private static final int PEDIDO_CAMARA = 2120;
    private static final int PEDIDO_MARCA = 2150;
    private final Camara camara = new Camara();
    private TextureView cmVista; // no es null solo mientras la pantalla de la cámara está abierta
    private TextView cmEstado;
    private boolean cmFrontal = true;
    private boolean cmGuiar = true;
    private boolean cmSola = false; // tomar la foto sola cuando el rostro esté bien
    private String cmUltimo = "";
    private long cmRepetirDesde = 0;
    private int cmModo = Camara.FOTO; // versión 2.13: foto, grabar video o documento
    private boolean cmLuz = false;
    private boolean cmPreparando = false; // cuenta antes de grabar: la guía calla
    private int cmIntento = 0; // cambia al cancelar la cuenta
    private File cmPendiente; // video grabado que falta guardar
    private Button cmBotonGrabar;
    private int cmCuenta = 0;
    // Versión 2.15: guía con vibraciones mientras se graba.
    private boolean cmVibrar = true;
    private String cmVibAntes = ""; // lo que se vio en la mirada anterior
    private String cmVibDicho = Camara.BIEN; // lo último que se avisó vibrando
    private long cmVibCuando = 0;

    /** Suelta la cámara y el micrófono del afinador al cambiar de pantalla o salir. */
    private void detenerAparatos() {
        obDetener(null);
        afinador.detener();
        cmIntento++;
        cmPreparando = false;
        if (camara.grabando()) cmPendiente = camara.terminarGrabacion();
        camara.cerrar();
        cmBrillo(false);
        // La pantalla que se abandona deja de ser la de la cámara; al pausar se conserva.
        if (cmVista != null && cmVista.getParent() != null && !"Cámara".equals(tituloActual)) {
            cmVista = null;
        }
    }

    private void cmAbrir() {
        if (grGrabando() || grEmpezando) {
            aviso("Estás grabando. Termina la grabación antes de usar la cámara.");
            return;
        }
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            cmPantalla();
        } else {
            requestPermissions(new String[] {Manifest.permission.CAMERA}, PEDIDO_CAMARA);
        }
    }

    private static final String[] CM_MODOS = {"tomar una foto", "grabar un video",
        "fotografiar un documento", "fotografiar un objeto"};
    private static final int CM_OBJETO = 3; // versión 2.16, sugerencia de Camila, de Argentina
    private static final int CM_MAX_MIRADAS = 20; // para no gastar de más la cuota
    private String cmObjeto = "";
    private boolean cmObjGuiando = false;
    private int cmObjMiradas = 0;
    private int cmObjTanda = 0; // cambia al detener: las respuestas viejas se descartan

    private void cmPantalla() {
        nuevaPantalla("Cámara", () -> {
            if (camara.grabando()) {
                cmTerminarGrabacion();
                return;
            }
            cmVista = null;
            mostrarMenu();
        });
        cmUltimo = "";
        cmCuenta = 0;
        cmPreparando = false;
        cmBotonGrabar = null;
        cmObjGuiando = false;
        cmObjTanda++;
        String t;
        if (cmModo == CM_OBJETO) {
            t = "Escribe qué objeto quieres fotografiar, o deja el cuadro vacío para el que tengas "
                    + "delante. Toca Empezar la guía y muévete despacio, esperando cada indicación. La "
                    + "guía usa Gemini: las imágenes de la cámara se envían a Google y gastan tu "
                    + "cuota; con la clave gratuita puede usarlas, así que no muestres cosas privadas.";
        } else if (cmModo == Camara.VIDEO) {
            t = "Graba un video con sonido, de hasta " + Camara.MAX_MINUTOS + " minutos. Antes de "
                    + "grabar te ayudo a colocar el teléfono; mientras grabas la guía se queda "
                    + "callada para que no salga en el video. Para terminar sin que se oiga tu lector "
                    + "de pantalla, presiona una tecla de volumen.";
        } else if (cmModo == Camara.DOCUMENTO) {
            t = "Pon la hoja sobre una superficie oscura. Sostén el teléfono encima, acostado como "
                    + "la mesa, con la pantalla hacia arriba y la parte superior lejos de ti, para que "
                    + "la cámara trasera mire la hoja. Te digo cómo moverlo hasta que se vea completa. "
                    + "La guía se calcula dentro del teléfono.";
        } else {
            t = "Sostén el teléfono en vertical y de frente. Con la guía encendida te digo cómo "
                    + "moverlo para que el rostro quede centrado. El rostro se busca dentro del "
                    + "teléfono.";
        }
        texto(t);
        guia(t);
        cmEstado = texto("Encendiendo la cámara.");
        if (cmModo == Camara.VIDEO) {
            cmBotonGrabar = boton("Empezar a grabar", this::cmGrabarOTerminar);
        } else {
            if (cmModo == CM_OBJETO) {
                final EditText que = campoNombre("Qué objeto, por ejemplo una taza", cmObjeto);
                boton("Empezar la guía", () -> {
                    cmObjeto = que.getText().toString().trim();
                    if (claveGemini().isEmpty()) {
                        mostrarClave(this::cmPantalla, this::cmPantalla);
                    } else {
                        cmObjEmpezar();
                    }
                });
                boton("Detener la guía", () -> {
                    cmObjGuiando = false;
                    cmObjTanda++;
                    cmEstado.setText("Guía detenida.");
                    afDecirCamara("Guía detenida.");
                });
            }
            boton("Tomar la foto", this::cmTomar);
        }
        ciclo("Qué quieres hacer", CM_MODOS, () -> cmModo, v -> {
            if (camara.grabando()) {
                aviso("Primero termina la grabación.");
                return;
            }
            cmModo = v;
            cmFrontal = v != Camara.DOCUMENTO && v != CM_OBJETO;
            cmPantalla();
        });
        if (cmModo != CM_OBJETO) {
            ciclo(cmModo == Camara.DOCUMENTO ? "Guía de la hoja" : "Guía del rostro",
                    new String[] {"encendida", "apagada"}, () -> cmGuiar ? 0 : 1,
                    v -> {
                        cmGuiar = v == 0;
                        cmUltimo = "";
                        cmCuenta = 0;
                    });
        }
        if (cmModo != Camara.VIDEO) {
            ciclo("Disparo", new String[] {"con el botón", "solo, cuando la guía diga que está bien"},
                    () -> cmSola ? 1 : 0, v -> {
                        cmSola = v == 1;
                        cmCuenta = 0;
                    });
        }
        ciclo("Cámara", new String[] {"frontal, para selfie", "trasera"}, () -> cmFrontal ? 0 : 1,
                v -> {
                    if (camara.grabando()) {
                        aviso("Primero termina la grabación.");
                        return;
                    }
                    cmFrontal = v == 0;
                    cmPantalla();
                });
        if (cmModo == Camara.VIDEO) {
            ciclo("Vibraciones al grabar", new String[] {"encendidas", "apagadas"},
                    () -> cmVibrar ? 0 : 1, v -> cmVibrar = v == 0);
            texto("Con las vibraciones encendidas, mientras grabas te aviso sin hablar hacia dónde "
                    + "mover el teléfono para que el rostro siga centrado. El zumbido puede oírse un "
                    + "poco en el video.");
            boton("Conocer y probar las vibraciones", this::cmProbarVibras);
        }
        ciclo("Luz", new String[] {"apagada", "encendida"}, () -> cmLuz ? 1 : 0, v -> {
            if (camara.grabando()) {
                aviso("Cambia la luz antes de grabar.");
                return;
            }
            cmLuz = v == 1;
            cmAplicarLuz(true);
        });
        boton("Repetir cómo estoy", () -> afDecirCamara(cmUltimo.isEmpty()
                ? "Todavía no tengo una indicación." : cmUltimo));
        boton("Volver al menú", () -> {
            if (camara.grabando()) {
                cmTerminarGrabacion();
                return;
            }
            cmVista = null;
            mostrarMenu();
        });
        final TextureView vista = new TextureView(this);
        vista.setContentDescription("Vista de la cámara");
        int ancho = Math.min(getResources().getDisplayMetrics().widthPixels - dp(48), dp(300));
        contenido.addView(vista, new LinearLayout.LayoutParams(ancho,
                Math.round(ancho * Camara.proporcion(cmFrontal, cmModo))));
        cmVista = vista;
        vista.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            @Override
            public void onSurfaceTextureAvailable(android.graphics.SurfaceTexture s, int w, int h) {
                if (cmVista == vista) cmEncender();
            }

            @Override
            public void onSurfaceTextureSizeChanged(android.graphics.SurfaceTexture s, int w, int h) {
                // no hace falta
            }

            @Override
            public boolean onSurfaceTextureDestroyed(android.graphics.SurfaceTexture s) {
                if (cmVista == vista) {
                    if (camara.grabando()) cmPendiente = camara.terminarGrabacion();
                    camara.cerrar();
                }
                return true;
            }

            @Override
            public void onSurfaceTextureUpdated(android.graphics.SurfaceTexture s) {
                // no hace falta
            }
        });
        cmLatido(pantallaId);
    }

    private void cmVibrarPatron(long[] patron) {
        try {
            android.os.Vibrator v = (android.os.Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (v != null && v.hasVibrator()) {
                v.vibrate(android.os.VibrationEffect.createWaveform(patron, -1));
            }
        } catch (Exception e) {
            Registro.error("la vibración", e);
        }
    }

    private void cmProbarVibras() {
        nuevaPantalla("Vibraciones al grabar", this::cmPantalla);
        String t = "Toca cada botón para sentir su vibración. Solo suenan mientras grabas y la guía "
                + "del rostro está encendida.";
        texto(t);
        guia(t);
        for (int i = 0; i < Camara.VIBRAS.length; i++) {
            final long[] patron = Camara.VIBRAS[i];
            boton(Camara.VIBRAS_NOMBRE[i], () -> cmVibrarPatron(patron));
        }
        boton("Volver a la cámara", this::cmPantalla);
    }

    /** Grabando: vibra cuando dos miradas seguidas coinciden, y repite cada seis segundos. */
    private void cmIndicarVibrando(String m) {
        boolean seguro = m.equals(cmVibAntes);
        cmVibAntes = m;
        if (!seguro) return;
        long ahora = System.currentTimeMillis();
        if (m.equals(cmVibDicho) && (Camara.BIEN.equals(m) || ahora - cmVibCuando < 6000)) return;
        cmVibDicho = m;
        cmVibCuando = ahora;
        cmVibrarPatron(Camara.vibracion(m));
    }

    /** La luz de la cámara; en la frontal, que casi nunca tiene, se sube el brillo de la pantalla. */
    private void cmAplicarLuz(boolean decir) {
        if (!camara.abierta()) return;
        boolean flash = camara.luz(cmLuz);
        cmBrillo(cmLuz && !flash);
        if (!decir) return;
        if (!cmLuz) afDecirCamara("Luz apagada.");
        else if (flash) afDecirCamara("Luz encendida.");
        else {
            afDecirCamara("Esta cámara no tiene luz propia: subí el brillo de la pantalla al máximo. "
                    + "Ayuda solo de cerca; si sigue oscuro, ponte frente a una lámpara o ventana.");
        }
    }

    private void cmBrillo(boolean alto) {
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        float nuevo = alto ? 1f : WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
        if (lp.screenBrightness != nuevo) {
            lp.screenBrightness = nuevo;
            getWindow().setAttributes(lp);
        }
    }

    // ----- Grabar video con la cámara (versión 2.13) -----

    private void cmGrabarOTerminar() {
        if (camara.grabando()) {
            cmTerminarGrabacion();
            return;
        }
        if (cmPreparando) {
            cmIntento++;
            cmPreparando = false;
            cmBotonGrabar.setText("Empezar a grabar");
            afDecirCamara("Cancelado.");
            return;
        }
        if (!camara.abierta()) {
            aviso("La cámara todavía no está lista.");
            return;
        }
        final int id = pantallaId;
        conMicrofono(() -> {
            if (id != pantallaId) return;
            cmPreparando = true;
            final int intento = ++cmIntento;
            cmBotonGrabar.setText("Terminar o cancelar la grabación");
            cmEstado.setText("Grabo en cuatro segundos.");
            afDecirCamara("Grabo en cuatro segundos. Para terminar, presiona una tecla de volumen.");
            contenido.postDelayed(() -> {
                if (intento == cmIntento && id == pantallaId) cmEmpezarGrabacion();
            }, 5000);
        });
    }

    private void cmEmpezarGrabacion() {
        cmPreparando = false;
        if (tts != null) tts.stop();
        try {
            final int id = pantallaId;
            int r = getWindowManager().getDefaultDisplay().getRotation();
            camara.grabar(cache("camara_video_" + System.currentTimeMillis() + ".mp4"), r * 90, () -> {
                if (id == pantallaId) cmTerminarGrabacion();
            });
            cmVibAntes = "";
            cmVibDicho = Camara.BIEN;
            cmEstado.setText("Grabando.");
            cmEstado.setKeepScreenOn(true);
        } catch (Exception e) {
            cmBotonGrabar.setText("Empezar a grabar");
            cmEstado.setText(textoError(e));
            afDecirCamara(textoError(e));
        }
    }

    private void cmTerminarGrabacion() {
        cmPendiente = camara.terminarGrabacion();
        cmEstado.setKeepScreenOn(false);
        if (cmPendiente == null) {
            aviso("La grabación fue demasiado corta y no quedó nada.");
            cmPantalla();
            return;
        }
        cmGuardarVideo();
    }

    private void cmGuardarVideo() {
        final File f = cmPendiente;
        cmPendiente = null;
        cmVista = null;
        final String nombre = "Video " + new java.text.SimpleDateFormat("yyyy-MM-dd HH-mm-ss",
                java.util.Locale.US).format(new java.util.Date()) + ".mp4";
        final Uri[] uri = new Uri[1];
        trabajar("Guardando el video", "Estoy guardando tu video.",
                (p, c) -> {
                    uri[0] = Audio.guardar(this, f, nombre, "video/mp4", true);
                    f.delete();
                    p.porcentaje(100);
                },
                () -> cmResultadoVideo(uri[0], nombre), () -> {
                    if (f.exists()) cmPendiente = f;
                    mostrarMenu();
                });
    }

    private void cmResultadoVideo(final Uri uri, String nombre) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        nuevaPantalla("Video grabado", this::mostrarMenu);
        String t = "Tu video se guardó en la carpeta Películas, dentro de la carpeta " + Audio.CARPETA
                + ", con el nombre " + guardado + ".";
        texto(t);
        guia("Listo. " + t);
        boton("Ver el video", () -> abrirArchivo(uri, "video/mp4"));
        texto("Para describirlo o revisarlo, el video se envía a Gemini con tu clave. Con la clave "
                + "gratuita, Google puede usar ese contenido.");
        boton("Describir el video y hacerle preguntas", () ->
                conVideo(uri, info -> dxAbrir(uri, guardado, info)));
        boton("Revisar cómo salí: encuadre, luz y sonido (usa dos solicitudes de tu clave)", () ->
                conVideo(uri, info -> {
                    dxElegir(uri, guardado, info);
                    dxRevisar = true;
                    conClave(this::dxDescribir, this::dxPantalla);
                }));
        boton("Compartir el video", () -> compartir(uri, "video/mp4"));
        botonEliminar(uri, true);
        botonesDelVideo(uri, guardado);
        boton("Grabar otro video", this::cmPantalla);
        boton("Volver al menú", this::mostrarMenu);
    }

    /** Las teclas de volumen disparan la cámara o terminan la grabación, sin que hable el lector. */
    @Override
    public boolean dispatchKeyEvent(android.view.KeyEvent e) {
        int k = e.getKeyCode();
        if (cmVista != null && (k == android.view.KeyEvent.KEYCODE_VOLUME_UP
                || k == android.view.KeyEvent.KEYCODE_VOLUME_DOWN)) {
            if (e.getAction() == android.view.KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
                if (cmModo == Camara.VIDEO) cmGrabarOTerminar();
                else cmTomar();
            }
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    private void cmEncender() {
        if (cmVista == null || !cmVista.isAvailable()) return;
        int r = getWindowManager().getDefaultDisplay().getRotation();
        try {
            camara.abrir(cmVista.getSurfaceTexture(), cmFrontal, r * 90, cmModo);
            cmAplicarLuz(false);
            cmEstado.setText("Cámara lista.");
            if (cmBotonGrabar != null) cmBotonGrabar.setText("Empezar a grabar");
            cmUltimo = "";
            cmCuenta = 0;
        } catch (Exception e) {
            cmEstado.setText(textoError(e));
            afDecirCamara(textoError(e));
        }
    }

    private void afDecirCamara(String s) {
        android.view.accessibility.AccessibilityManager am = (android.view.accessibility.AccessibilityManager)
                getSystemService(ACCESSIBILITY_SERVICE);
        if (am != null && am.isTouchExplorationEnabled()) {
            cmEstado.announceForAccessibility(s);
        } else {
            habla(s, true);
        }
    }

    /** Cada segundo y algo mira la vista previa y dice cómo colocar el teléfono. */
    private void cmLatido(final int id) {
        contenido.postDelayed(() -> {
            if (id != pantallaId || cmVista == null) return;
            if (cmModo == CM_OBJETO || !cmGuiar || !camara.abierta() || camara.ocupada()
                    || (camara.grabando() && !cmVibrar) || cmPreparando || !cmVista.isAvailable() || cmVista.getWidth() <= 0) {
                cmLatido(id);
                return;
            }
            final boolean hoja = cmModo == Camara.DOCUMENTO;
            final boolean sinLuz = !cmLuz;
            final int lado = hoja ? 120 : 320;
            final android.graphics.Bitmap cuadro = cmVista.getBitmap(lado,
                    lado * cmVista.getHeight() / cmVista.getWidth() / 2 * 2);
            new Thread(() -> {
                String m = null;
                try {
                    int w = cuadro.getWidth();
                    int h = cuadro.getHeight();
                    int[] px = new int[w * h];
                    cuadro.getPixels(px, 0, w, 0, 0, w, h);
                    long suma = 0;
                    for (int i = 0; i < px.length; i++) {
                        px[i] = (((px[i] >> 16) & 255) * 30 + ((px[i] >> 8) & 255) * 59
                                + (px[i] & 255) * 11) / 100;
                        suma += px[i];
                    }
                    if (hoja) {
                        m = Documento.consejo(px, w, h);
                    } else {
                        m = Camara.consejo(Camara.buscar(cuadro));
                        if (sinLuz && suma / px.length < 60) {
                            m = "Hay poca luz. Enciende la luz o ponte frente a una ventana.";
                        }
                    }
                } catch (Throwable e) {
                    Registro.error("la guía de la cámara", e);
                } finally {
                    cuadro.recycle();
                }
                final String consejo = m;
                runOnUiThread(() -> {
                    if (id != pantallaId || cmVista == null || !cmGuiar) return;
                    if (consejo != null && !cmPreparando) {
                        if (!camara.grabando()) cmIndicar(consejo);
                        // La poca luz no tiene vibración propia.
                        else if (!consejo.startsWith("Hay poca luz")) cmIndicarVibrando(consejo);
                    }
                    cmLatido(id);
                });
            }).start();
        }, 1200);
    }

    private void cmObjEmpezar() {
        if (!camara.abierta()) {
            aviso("La cámara todavía no está lista.");
            return;
        }
        cmObjGuiando = true;
        cmObjMiradas = 0;
        final int tanda = ++cmObjTanda;
        cmEstado.setText("Mirando. Espera la primera indicación.");
        afDecirCamara("Mirando. Espera la primera indicación.");
        cmObjMirar(pantallaId, tanda);
    }

    /** Manda un cuadro de la vista previa a Gemini, dice la indicación y vuelve a mirar. */
    private void cmObjMirar(final int id, final int tanda) {
        if (id != pantallaId || tanda != cmObjTanda || !cmObjGuiando || cmVista == null) return;
        if (!camara.abierta() || camara.ocupada() || !cmVista.isAvailable()
                || cmVista.getWidth() <= 0) {
            contenido.postDelayed(() -> cmObjMirar(id, tanda), 1500);
            return;
        }
        if (cmObjMiradas >= CM_MAX_MIRADAS) {
            cmObjGuiando = false;
            String m = "Detuve la guía para no gastar tu cuota. Toca Empezar la guía si quieres seguir.";
            cmEstado.setText(m);
            afDecirCamara(m);
            return;
        }
        cmObjMiradas++;
        final Bitmap cuadro = cmVista.getBitmap(384,
                384 * cmVista.getHeight() / cmVista.getWidth() / 2 * 2);
        final String clave = claveGemini();
        final String objeto = cmObjeto.isEmpty() ? "el objeto principal que se ve" : cmObjeto;
        new Thread(() -> {
            String r = null;
            String error = null;
            try {
                java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                cuadro.compress(Bitmap.CompressFormat.JPEG, 70, bo);
                JSONArray partes = new JSONArray();
                partes.put(Gemini.texto("Eres la guía de cámara de una persona ciega que quiere "
                        + "fotografiar " + objeto + " con la cámara trasera, teléfono en vertical. "
                        + "Mira la imagen y responde en español con una sola indicación de menos de "
                        + "quince palabras, en texto plano: hacia dónde mover el teléfono (izquierda, "
                        + "derecha, arriba, abajo), si acercarlo o alejarlo, si hay poca luz, o que no "
                        + "se ve el objeto. Si el objeto ya está completo, centrado, nítido y de buen "
                        + "tamaño, responde solamente: LISTO."));
                partes.put(Gemini.datos("image/jpeg", bo.toByteArray()));
                r = Gemini.generar(clave, Gemini.orden(clave, true), partes, 30,
                        () -> tanda != cmObjTanda);
            } catch (Throwable e) {
                Registro.error("la guía de objetos", e);
                error = textoError(e);
            } finally {
                cuadro.recycle();
            }
            final String dicho = r == null ? "" : r.trim();
            final String falla = error;
            runOnUiThread(() -> {
                if (id != pantallaId || tanda != cmObjTanda || cmVista == null) return;
                if (falla != null) {
                    cmObjGuiando = false;
                    cmEstado.setText(falla);
                    afDecirCamara(falla);
                    return;
                }
                if (dicho.toUpperCase(Locale.ROOT).startsWith("LISTO")) {
                    cmObjGuiando = false;
                    String m = "Bien encuadrado. No te muevas"
                            + (cmSola ? "." : " y toca Tomar la foto.");
                    cmEstado.setText(m);
                    afDecirCamara(m);
                    if (cmSola) {
                        contenido.postDelayed(() -> {
                            if (id == pantallaId && tanda == cmObjTanda) cmTomar();
                        }, 2500);
                    }
                    return;
                }
                cmEstado.setText(dicho);
                afDecirCamara(dicho);
                contenido.postDelayed(() -> cmObjMirar(id, tanda), 4000);
            });
        }).start();
    }

    private void cmIndicar(String m) {
        if (!camara.abierta() || camara.ocupada()) return;
        long ahora = System.currentTimeMillis();
        boolean bien = Camara.BIEN.equals(m) || Documento.BIEN.equals(m);
        if (cmSola && bien && cmModo != Camara.VIDEO) {
            // Tres miradas seguidas en buen lugar: cuenta hablada y foto.
            cmCuenta++;
            cmUltimo = m;
            cmEstado.setText(m);
            if (cmCuenta == 1) afDecirCamara("Muy bien. Quédate así.");
            if (cmCuenta >= 3) {
                cmCuenta = 0;
                cmTomar();
            }
            return;
        }
        cmCuenta = 0;
        if (m.equals(cmUltimo) && ahora < cmRepetirDesde) return;
        cmUltimo = m;
        cmRepetirDesde = ahora + 6000;
        cmEstado.setText(m);
        afDecirCamara(m);
    }

    private void cmTomar() {
        if (!camara.abierta()) {
            aviso("La cámara todavía no está lista.");
            return;
        }
        final int id = pantallaId;
        camara.tomar(foto -> {
            if (id != pantallaId) return;
            if (foto == null) {
                aviso("No pude tomar la foto. Vuelve a intentarlo.");
                cmPantalla();
                return;
            }
            cmGuardar(foto);
        });
    }

    private void cmGuardar(final android.graphics.Bitmap foto) {
        final String nombre = "Foto " + new java.text.SimpleDateFormat("yyyy-MM-dd HH-mm-ss",
                java.util.Locale.US).format(new java.util.Date()) + ".jpg";
        final Uri[] uri = new Uri[1];
        cmVista = null;
        trabajar("Guardando la foto", "Estoy guardando tu foto.",
                (p, c) -> {
                    uri[0] = FondoPerfil.guardar(this, foto, nombre);
                    foto.recycle();
                    p.porcentaje(100);
                },
                () -> cmResultado(uri[0], nombre), this::cmPantalla);
    }

    private void cmResultado(final Uri uri, String nombre) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        nuevaPantalla("Foto tomada", this::mostrarMenu);
        String t = "Tu foto se guardó en la carpeta Imágenes, dentro de la carpeta " + Audio.CARPETA
                + ", con el nombre " + guardado + ".";
        texto(t);
        guia("Listo. " + t);
        texto("Si la describes, la foto se envía a Gemini. Con la clave gratuita, Google puede usar "
                + "ese contenido.");
        if (cmModo == Camara.DOCUMENTO) {
            boton("Leer el texto del documento con Gemini", () -> {
                dsReiniciar();
                dsUri = uri;
                dsNombre = guardado;
                conClave(() -> dsDescribir(() -> cmResultado(uri, nombre), true),
                        () -> cmResultado(uri, nombre));
            });
        }
        boton("Describir la foto y hacerle preguntas", () -> {
            dsReiniciar();
            dsUri = uri;
            dsNombre = guardado;
            empezar(this::dsPasoOpciones, this::dsManual);
        });
        boton("Usar la foto en un video", () ->
                vdAgregar(Collections.singletonList(uri),
                        () -> empezar(this::vdPasoImagenes, this::vdManual)));
        boton("Ver la foto", () -> abrirArchivo(uri, "image/jpeg"));
        boton("Compartir la foto", () -> compartir(uri, "image/jpeg"));
        boton("Borrar esta foto y tomar otra", () -> {
            try {
                getContentResolver().delete(uri, null, null);
            } catch (Exception e) {
                aviso("No pude borrar la foto.");
            }
            cmPantalla();
        });
        boton("Tomar otra foto", this::cmPantalla);
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // GRABAR AUDIO (versión 0.6, sugerencia de Mónica, de Colombia)
    // =====================================================================

    private File grArchivo() {
        return cache("grabacion.grab");
    }

    /** Sigue con siguiente si la aplicación ya tiene el permiso del micrófono; si no, lo pide. */
    private void conMicrofono(Runnable siguiente) {
        boolean microfono = checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
        // El permiso de avisos (Android 13 o más) se pide una sola vez: permite ver el aviso con los
        // botones Pausar y Terminar mientras la grabación sigue en segundo plano.
        boolean avisos = Build.VERSION.SDK_INT < 33
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED
                || prefs.getBoolean("avisos_pedidos", false);
        if (microfono && avisos) {
            siguiente.run();
            return;
        }
        alConcederMicrofono = siguiente;
        List<String> pedir = new ArrayList<>();
        if (!microfono) pedir.add(Manifest.permission.RECORD_AUDIO);
        if (!avisos) pedir.add(Manifest.permission.POST_NOTIFICATIONS);
        prefs.edit().putBoolean("avisos_pedidos", true).apply();
        requestPermissions(pedir.toArray(new String[0]), PEDIDO_MICROFONO);
    }

    @Override
    public void onRequestPermissionsResult(int pedido, String[] permisos, int[] resultados) {
        super.onRequestPermissionsResult(pedido, permisos, resultados);
        if (pedido == PEDIDO_PERMISO_AUDIOS) {
            respuestaPermisoAudios();
            return;
        }
        if (pedido == PEDIDO_CAMARA) {
            boolean paraBuscar = obPidiendo;
            obPidiendo = false;
            if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                if (paraBuscar) obPantalla();
                else cmPantalla();
            } else {
                aviso("Sin el permiso de la cámara no puedo tomar fotos. Puedes dárselo a la "
                        + "aplicación en los ajustes del teléfono, en Permisos.");
            }
            return;
        }
        if (pedido != PEDIDO_MICROFONO) return;
        Runnable r = alConcederMicrofono;
        alConcederMicrofono = null;
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            if (r != null) r.run();
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                aviso("Sin el permiso de notificaciones no verás los botones Pausar y Terminar fuera "
                        + "de la aplicación, pero la grabación seguirá funcionando.");
            }
        } else {
            aviso("Sin el permiso del micrófono no puedo grabar. Puedes dárselo a la aplicación en "
                    + "los ajustes del teléfono, en Permisos.");
        }
    }

    /** Un pitido corto: tipo 2 para avisar que empieza la grabación y tipo 1 para avisar que termina. */
    private void grPitido(int tipo) {
        short[] d = Audio.sonidoTransicion(tipo);
        for (int i = 0; i < d.length; i++) d[i] = (short) (d[i] * 0.6);
        reproducir(d, () -> {
            // no hace falta
        });
    }

    private boolean grGrabando() {
        return grabadora != null && grabadora.estado() != Grabadora.DETENIDA;
    }

    private String grTextoEstado() {
        if (grEmpezando) return "Preparándome para grabar. Deja el teléfono quieto.";
        if (grabadora != null && grabadora.estado() == Grabadora.GRABANDO) return "Grabando.";
        if (grabadora != null && grabadora.estado() == Grabadora.EN_PAUSA) return "Grabación en pausa.";
        return "Listo para grabar.";
    }

    private String grTextoTiempo() {
        long seg = grabadora == null ? 0 : grabadora.segundos();
        return "Llevas " + textoDuracion(seg) + " grabados. El máximo es de 60 minutos.";
    }

    private String grEtiquetaPrincipal() {
        if (grEmpezando) return "Cancelar la espera";
        if (grabadora != null && grabadora.estado() == Grabadora.GRABANDO) return "Pausar la grabación";
        if (grabadora != null && grabadora.estado() == Grabadora.EN_PAUSA) return "Seguir grabando";
        return "Empezar a grabar";
    }

    /** Detiene la grabación, conserva lo grabado y sigue con alTerminar. */
    private void grTerminar(final Runnable alTerminar, String motivo) {
        grEmpezando = false;
        grTic++;
        if (grabadora != null) {
            grMarcos = grabadora.detener();
            grabadora = null;
        }
        ServicioGrabacion.soltar(this);
        if (motivo != null) aviso(motivo);
        if (grMarcos <= 0) {
            aviso("No se grabó nada.");
            if (grRefrescarUi != null) grRefrescarUi.run();
            return;
        }
        grPitido(1);
        // El pitido termina antes de cambiar de pantalla.
        contenido.postDelayed(alTerminar, 300);
    }

    /** Los controles para grabar: estado, tiempo, espera, botón principal, terminar y descartar. */
    private void grBloqueGrabacion(final Runnable alTerminar, final Runnable alSalir) {
        final int id = pantallaId;
        texto("Puedes salir de la aplicación mientras grabas, por ejemplo para grabar un tutorial en "
                + "otra aplicación: la grabación sigue en segundo plano y la barra de "
                + "notificaciones muestra un aviso con los botones Pausar y Terminar. Para volver, "
                + "toca ese aviso.");
        final TextView estado = texto(grTextoEstado());
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        final TextView tiempo = texto(grTextoTiempo());
        ciclo("Espera antes de empezar", GR_CUENTAS, () -> grCuenta, v -> grCuenta = v);
        final Button[] principal = new Button[1];
        final Button[] descartar = new Button[1];
        final Runnable refrescar = () -> {
            if (id != pantallaId) return;
            estado.setText(grTextoEstado());
            tiempo.setText(grTextoTiempo());
            principal[0].setText(grEtiquetaPrincipal());
            grConfirmaDescartar = false;
            descartar[0].setText("Descartar la grabación");
        };
        grRefrescarUi = refrescar;
        principal[0] = boton(grEtiquetaPrincipal(), () -> {
            if (grEmpezando) {
                grEmpezando = false;
                grTic++;
                ServicioGrabacion.soltar(this);
                refrescar.run();
            } else if (grabadora != null && grabadora.estado() == Grabadora.GRABANDO) {
                grabadora.pausar();
                grPitido(1);
                refrescar.run();
            } else if (grabadora != null && grabadora.estado() == Grabadora.EN_PAUSA) {
                try {
                    grabadora.reanudar();
                } catch (Exception e) {
                    aviso(textoError(e));
                }
                refrescar.run();
            } else {
                conMicrofono(() -> grEmpezar(id, refrescar, alTerminar));
            }
        });
        boton("Terminar y revisar la grabación", () -> {
            if (!grGrabando() || grabadora.segundos() < 1) {
                aviso("Todavía no hay nada grabado.");
                return;
            }
            grTerminar(alTerminar, null);
        });
        boton("Cuánto llevo grabado", () -> {
            tiempo.setText(grTextoTiempo());
            tiempo.announceForAccessibility(grTextoTiempo());
        });
        descartar[0] = boton("Descartar la grabación", () -> {
            if (!grGrabando() && !grEmpezando && grMarcos <= 0) {
                aviso("No hay ninguna grabación que descartar.");
                return;
            }
            if (!grConfirmaDescartar) {
                grConfirmaDescartar = true;
                descartar[0].setText("Toca otra vez para descartar la grabación");
                descartar[0].announceForAccessibility("Toca otra vez para descartar la grabación.");
                return;
            }
            grEmpezando = false;
            grTic++;
            if (grabadora != null) {
                grabadora.descartar();
                grabadora = null;
            }
            ServicioGrabacion.soltar(this);
            grArchivo().delete();
            grMarcos = 0;
            grConfirmaDescartar = false;
            aviso("Grabación descartada.");
            alSalir.run();
        });
        // Atrás nunca descarta la grabación en silencio ni la pausa: solo avisa que sigue.
        volver = () -> {
            if (grabadora != null && grabadora.estado() == Grabadora.GRABANDO) {
                aviso("La grabación sigue en curso. Para terminarla, toca Terminar y revisar la "
                        + "grabación. Para grabar en otra aplicación, ve al inicio del teléfono: "
                        + "la grabación continúa en segundo plano.");
            } else if (grGrabando()) {
                aviso("Hay una grabación en pausa. Termínala o descártala antes de salir.");
            } else if (grEmpezando) {
                grEmpezando = false;
                grTic++;
                ServicioGrabacion.soltar(this);
                refrescar.run();
            } else {
                alSalir.run();
            }
        };
    }

    /** Espera la cuenta atrás (si hay), suena el pitido y empieza a grabar. */
    private void grEmpezar(final int id, final Runnable refrescar, final Runnable alTerminar) {
        if (id != pantallaId || grGrabando() || grEmpezando) return;
        final int espera = GR_CUENTA_SEG[Math.max(0, Math.min(GR_CUENTA_SEG.length - 1, grCuenta))];
        grEmpezando = true;
        final int tic = ++grTic;
        // El servicio se arranca ahora, con la aplicación a la vista: así la grabación puede empezar
        // y seguir aunque salgas de la aplicación durante la espera.
        ServicioGrabacion.iniciar(this);
        grAvisarEspacio();
        refrescar.run();
        contenido.postDelayed(() -> {
            if (tic != grTic || !grEmpezando || id != pantallaId) return;
            grPitido(2);
            contenido.postDelayed(() -> {
                if (tic != grTic || !grEmpezando || id != pantallaId) return;
                grEmpezando = false;
                try {
                    Grabadora g = new Grabadora(grArchivo());
                    g.iniciar();
                    grabadora = g;
                    ServicioGrabacion.grabadora = g;
                    grMarcos = 0;
                    grLatido(id, refrescar, alTerminar);
                } catch (Exception e) {
                    grabadora = null;
                    ServicioGrabacion.soltar(this);
                    aviso(textoError(e));
                }
                refrescar.run();
            }, 550);
        }, espera * 1000L);
    }

    /**
     * Una hora ocupa unos 635 MB mientras se graba, y al guardar hace falta sitio para la copia. Si el
     * teléfono tiene poco espacio, se avisa cuántos minutos caben antes de empezar.
     */
    private void grAvisarEspacio() {
        long porMinuto = 60L * Audio.HZ * Audio.BYTES_MARCO;
        long libre = getCacheDir().getUsableSpace() - 200L * 1024 * 1024;
        long minutos = Math.max(0, libre / (porMinuto * 2));
        if (minutos < Grabadora.MAX_SEG / 60) {
            aviso("Queda poco espacio en el teléfono: calcula unos " + minutos
                    + (minutos == 1 ? " minuto" : " minutos") + " de grabación para poder guardarla "
                    + "sin problemas.");
        }
    }

    /**
     * Si la grabación siguió en segundo plano mientras Android cerraba la pantalla, vuelve a la
     * pantalla de grabar (o a la de revisar, si ya terminó).
     */
    private void grRecuperar() {
        Grabadora s = ServicioGrabacion.grabadora;
        if (s == null || grabadora != null) return;
        if (s.estado() == Grabadora.DETENIDA) {
            grMarcos = s.marcos();
            ServicioGrabacion.soltar(this);
            if (grMarcos > 0) {
                aviso("Tu grabación terminó mientras estabas fuera. Está lista para revisarla.");
                empezar(this::grPasoRevisar, this::grManual);
            }
            return;
        }
        grabadora = s;
        aviso("Tu grabación sigue en curso.");
        if (asistente()) {
            grPasoGrabar();
        } else {
            grManual();
        }
        grLatidoRecuperado();
    }

    /** Vuelve a poner en marcha el reloj de la pantalla de grabar tras recuperarla. */
    private void grLatidoRecuperado() {
        final int id = pantallaId;
        final Runnable alTerminar = () -> empezar(this::grPasoRevisar, this::grManual);
        final Runnable refrescar = grRefrescarUi;
        if (refrescar != null) grLatido(id, refrescar, alTerminar);
    }

    /** Cada segundo actualiza el tiempo y revisa si la grabación terminó sola o falló. */
    private void grLatido(final int id, final Runnable refrescar, final Runnable alTerminar) {
        contenido.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (id != pantallaId || grabadora == null) return;
                if (grabadora.error() != null) {
                    grTerminar(alTerminar, grabadora.error());
                    return;
                }
                if (grabadora.llegoAlLimite()) {
                    grTerminar(alTerminar, "Llegaste al máximo de 60 minutos y la grabación se "
                            + "detuvo sola.");
                    return;
                }
                if (grabadora.estado() == Grabadora.DETENIDA) {
                    // Se terminó desde el aviso de la barra de notificaciones.
                    grTerminar(alTerminar, "La grabación terminó.");
                    return;
                }
                refrescar.run();
                contenido.postDelayed(this, 1000);
            }
        }, 1000);
    }

    /** Resumen de la grabación terminada y botones para escuchar tramos. */
    private void grBloqueRevision() {
        final int id = pantallaId;
        final TextView estado = texto("Grabaste " + duracion(grMarcos) + ". Revisando el volumen.");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        final File f = grArchivo();
        new Thread(() -> {
            String nivel;
            try {
                int pico = Audio.picoPcm(f);
                if (pico < 2500) {
                    nivel = "Se grabó muy bajito. Acércate más al micrófono o habla más fuerte y "
                            + "vuelve a grabar. Si no, súbele el volumen después, en la mezcla.";
                } else if (pico >= 32000) {
                    nivel = "El sonido llegó al máximo y puede haberse distorsionado. Aléjate un poco "
                            + "del micrófono o habla más suave y vuelve a grabar.";
                } else {
                    nivel = "El volumen de la grabación es bueno.";
                }
            } catch (Throwable e) {
                nivel = "No pude revisar el volumen.";
            }
            final String texto = "Grabaste " + duracion(grMarcos) + ". " + nivel;
            runOnUiThread(() -> {
                if (id == pantallaId) estado.setText(texto);
            });
        }).start();
        boton("Escuchar el principio", () -> grEscuchar(estado, 0));
        if (grMarcos > 40L * Audio.HZ) {
            boton("Escuchar un tramo del medio", () -> grEscuchar(estado, grMarcos / 2 - 10L * Audio.HZ));
        }
        if (grMarcos > 25L * Audio.HZ) {
            boton("Escuchar el final", () -> grEscuchar(estado, grMarcos - 20L * Audio.HZ));
        }
        texto("Cada botón reproduce unos 20 segundos. Para oír la grabación completa, guárdala y "
                + "reprodúcela desde la pantalla de guardado.");
    }

    private void grEscuchar(final TextView estado, final long desde) {
        detenerVista();
        if (tts != null) tts.stop();
        final int id = pantallaId;
        final File f = grArchivo();
        estado.setText("Preparando el fragmento.");
        new Thread(() -> {
            short[] datos = null;
            String error = null;
            try {
                datos = Audio.tramo(f, desde, 20);
            } catch (Throwable e) {
                error = textoError(e);
            }
            final short[] d = datos;
            final String falla = error;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                if (falla != null) {
                    estado.setText(falla);
                    return;
                }
                estado.setText("Escuchando un fragmento de la grabación.");
                reproducir(d, () -> {
                    if (id != pantallaId) return;
                    estado.setText("Terminó el fragmento. Grabaste " + duracion(grMarcos) + ".");
                });
            });
        }).start();
    }

    private void grBloqueGuardar(final Runnable volverAqui) {
        final EditText nombre = campoNombre("Nombre del archivo", grNombreSalida);
        ciclo("Formato", Mp3.FORMATOS, () -> grFormato, v -> grFormato = v);
        boton("Guardar la grabación", () -> {
            grNombreSalida = nombre.getText().toString();
            grGuardar(volverAqui);
        });
    }

    private void grGuardar(final Runnable volverAqui) {
        final boolean mp3 = grFormato == 2;
        // Para MP3 primero se hace un WAV de trabajo y después se comprime.
        final boolean wav = grFormato == 1 || mp3;
        final String nombre = nombreArchivo(grNombreSalida, "Grabación") + Mp3.extension(grFormato);
        final String mime = Mp3.mime(grFormato);
        final File tmp = cache(wav ? "grab_salida.wav" : "grab_salida.m4a");
        final File pcm = grArchivo();
        final Uri[] resultado = new Uri[1];
        trabajar("Guardando la grabación",
                "Estoy guardando tu grabación. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        tmp.delete();
                        if (wav) Audio.pcmAWav(pcm, tmp, p, c);
                        else Audio.pcmAM4a(pcm, tmp, p, c);
                        resultado[0] = guardarAudio(tmp, nombre, mime, mp3, c);
                    } finally {
                        tmp.delete();
                    }
                },
                () -> grResultado(resultado[0], nombre, mime), volverAqui);
    }

    private void grResultado(final Uri uri, String nombre, final String mime) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        ultimaMezclaUri = uri;
        ultimaMezclaNombre = guardado;
        nuevaPantalla("Grabación guardada", this::mostrarMenu);
        String t = "Tu grabación se guardó en la carpeta Música, dentro de la carpeta " + Audio.CARPETA
                + ", con el nombre " + guardado + ". Ya puedes usarla en las demás funciones.";
        texto(t);
        guia("Listo. " + t);
        boton("Reproducir la grabación", () -> abrirArchivo(uri, mime));
        boton("Compartir la grabación", () -> compartir(uri, mime));
        botonEliminar(uri, false);
        boton("Mezclarla con música de fondo", () ->
                mzCargar(true, uri, guardado,
                        () -> empezar(this::mzPasoMusica, this::mzManual), this::mostrarMenu));
        boton("Crear un video con esta grabación", () -> vdUsarAudioExistente(uri, guardado));
        boton("Cambiarle la voz con efectos", () ->
                vzCargar(uri, guardado, () -> empezar(this::vzPasoEfecto, this::vzManual),
                        this::mostrarMenu));
        boton("Grabar otro audio", () -> {
            grMarcos = 0;
            grArchivo().delete();
            empezar(this::grPasoPreparar, this::grManual);
        });
        boton("Volver al menú", this::mostrarMenu);
    }

    // ----- Pasos guiados -----

    private void grInicio() {
        nuevaPantalla("Grabar un audio", this::mostrarMenu);
        String t = "Vamos a grabar un audio con el micrófono del teléfono. Te guiaré paso a paso: "
                + "preparar la grabación, grabar, revisarla y guardarla. Después podrás mezclarla con "
                + "música, ponerla en un video o cambiarle la voz.";
        texto(t);
        guia(t);
        boton("Comenzar", this::grPasoPreparar);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void grPasoPreparar() {
        nuevaPantalla("Paso 1: preparar la grabación", this::grInicio);
        String t = "Busca un lugar silencioso. Sostén el teléfono a unos veinte centímetros de tu "
                + "boca, sin tapar el micrófono, que suele estar en la parte de abajo. Mientras "
                + "grabas, el teléfono no debe hablar: si usas un lector de pantalla, usa audífonos "
                + "o evita tocar la pantalla, porque su voz podría quedar grabada. Al tocar Empezar "
                + "a grabar hay una espera, que puedes cambiar, y suena un pitido justo cuando "
                + "empieza la grabación. Puedes grabar hasta 60 minutos. Puedes salir de la "
                + "aplicación mientras grabas, por ejemplo para grabar un tutorial en otra "
                + "aplicación: la grabación sigue en segundo plano y verás un aviso en la barra de "
                + "notificaciones con los botones Pausar y Terminar. Con una espera de 10 segundos "
                + "te da tiempo de ir a la otra aplicación. La primera vez, Android te pedirá permiso "
                + "para usar el micrófono y para mostrar avisos.";
        texto(t);
        guia(t);
        boton("Siguiente: grabar", this::grPasoGrabar);
        boton("Atrás", this::grInicio);
    }

    private void grPasoGrabar() {
        nuevaPantalla("Paso 2: grabar", this::grPasoPreparar);
        String t;
        if (grMarcos > 0) {
            t = "Ya tienes una grabación de " + duracion(grMarcos) + ". Si empiezas a grabar de "
                    + "nuevo, se reemplazará.";
            texto(t);
            boton("Seguir con la grabación que ya tengo", this::grPasoRevisar);
        } else {
            t = "Toca Empezar a grabar. Cuando termines, toca Terminar y revisar la grabación.";
            texto(t);
        }
        guia(t);
        grBloqueGrabacion(this::grPasoRevisar, this::grPasoPreparar);
        boton("Atrás", this::grPasoPreparar);
    }

    private void grPasoRevisar() {
        nuevaPantalla("Paso 3: revisar la grabación", this::grPasoGrabar);
        String t = "Escucha tu grabación y dime si te gusta. Si no, puedes grabarla otra vez.";
        texto(t);
        guia(t);
        grBloqueRevision();
        boton("Siguiente: guardar", this::grPasoGuardar);
        boton("Grabar otra vez", this::grPasoGrabar);
        boton("Atrás", this::grPasoGrabar);
    }

    private void grPasoGuardar() {
        nuevaPantalla("Paso 4: guardar", this::grPasoRevisar);
        String t = "Último paso. Elige el nombre y el formato, y guarda la grabación.";
        texto(t);
        guia(t);
        grBloqueGuardar(this::grPasoGuardar);
        boton("Atrás", this::grPasoRevisar);
    }

    // ----- Modo manual -----

    private void grManual() {
        nuevaPantalla("Grabar audio, modo manual", this::mostrarMenu);
        texto("En modo manual tienes todo en esta pantalla, sin pasos guiados. Mientras grabas, el "
                + "teléfono no debe hablar: usa audífonos si tienes lector de pantalla.");
        encabezado("Grabar");
        if (grMarcos > 0 && !grGrabando()) {
            texto("Ya tienes una grabación de " + duracion(grMarcos) + ". Si empiezas a grabar de "
                    + "nuevo, se reemplazará.");
        }
        grBloqueGrabacion(this::grManual, this::mostrarMenu);
        if (grMarcos > 0 && !grGrabando()) {
            encabezado("Revisar");
            grBloqueRevision();
            encabezado("Guardar");
            grBloqueGuardar(this::grManual);
        }
        boton("Volver al menú", () -> volver.run());
    }

    // =====================================================================
    // CONVERTIR UN VIDEO EN AUDIO (versión 0.7, sugerencia de Leo, de México)
    // =====================================================================

    private static String sinExtension(String nombre) {
        String n = nombre == null ? "" : nombre.trim();
        int p = n.lastIndexOf('.');
        if (p > 0 && n.length() - p <= 5) n = n.substring(0, p);
        return n;
    }

    private void eaUsarVideo(Uri u, String nombre, Video.Info info) {
        eaVideoUri = u;
        eaVideoNombre = nombre;
        eaInfo = info;
        String base = sinExtension(nombre);
        eaNombreSalida = base.isEmpty() ? "Audio del video" : "Audio de " + base;
    }

    private void eaBloqueVideo(final Runnable refrescar) {
        boolean hay = eaInfo != null;
        if (hay) {
            texto("Video: " + eaVideoNombre + ". Dura " + textoDuracion(Math.round(eaInfo.seg)) + ". "
                    + (eaInfo.audio ? "Tiene audio."
                    : "No tiene audio, así que no hay nada que convertir. Elige otro video."));
        } else {
            texto("Todavía no elegiste el video.");
        }
        boton(hay ? "Cambiar el video" : "Elegir el video", () ->
                elegirArchivo(PEDIDO_VIDEO, "video/*", false, uris -> {
                    final Uri u = uris.get(0);
                    final String nombre = nombreDe(u);
                    final Video.Info[] info = new Video.Info[1];
                    trabajar("Revisando el video", "Estoy leyendo los datos de " + nombre + ".",
                            (p, c) -> info[0] = Video.info(this, u),
                            () -> {
                                eaUsarVideo(u, nombre, info[0]);
                                refrescar.run();
                            }, refrescar);
                }));
    }

    private boolean eaListo() {
        return eaInfo != null && eaInfo.audio;
    }

    private void eaBloqueExportar(final Runnable volverAqui) {
        if (!eaListo()) return;
        texto("Se guardará solo el sonido del video, sin la imagen. Si el audio del video está en AAC, "
                + "que es lo normal, y eliges M4A, se copia tal cual: es muy rápido y no pierde "
                + "calidad. Con otros audios se lee y se vuelve a codificar.");
        final EditText nombre = campoNombre("Nombre del archivo", eaNombreSalida);
        ciclo("Formato", Mp3.FORMATOS, () -> eaFormato, v -> eaFormato = v);
        boton("Convertir el video en audio", () -> {
            eaNombreSalida = nombre.getText().toString();
            eaExportar(volverAqui);
        });
    }

    private void eaExportar(final Runnable volverAqui) {
        final Uri video = eaVideoUri;
        final boolean mp3 = eaFormato == 2;
        // Para MP3 primero se hace un WAV de trabajo y después se comprime.
        final boolean wav = eaFormato == 1 || mp3;
        final String nombre = nombreArchivo(eaNombreSalida, "Audio del video")
                + Mp3.extension(eaFormato);
        final String mime = Mp3.mime(eaFormato);
        final File tmp = cache(wav ? "ea_salida.wav" : "ea_salida.m4a");
        final File pcm = cache("ea_audio.pcm");
        final Uri[] resultado = new Uri[1];
        final boolean[] directo = {false};
        trabajar("Convirtiendo el video en audio",
                "Estoy sacando el sonido de tu video. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        tmp.delete();
                        directo[0] = Audio.extraerAudio(this, video, wav, pcm, tmp, p, c);
                        resultado[0] = guardarAudio(tmp, nombre, mime, mp3, c);
                        p.porcentaje(100);
                    } finally {
                        tmp.delete();
                        pcm.delete();
                    }
                },
                () -> eaResultado(resultado[0], nombre, mime, directo[0]), volverAqui);
    }

    private void eaResultado(final Uri uri, String nombre, final String mime, boolean directo) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        ultimaMezclaUri = uri;
        ultimaMezclaNombre = guardado;
        nuevaPantalla("Audio guardado", this::mostrarMenu);
        String t = "El audio de tu video se guardó en la carpeta Música, dentro de la carpeta "
                + Audio.CARPETA + ", con el nombre " + guardado + "."
                + (directo ? " Se copió sin volver a codificarlo, así que tiene la misma calidad "
                + "que el original." : "")
                + " Ya puedes usarlo en las demás funciones.";
        texto(t);
        guia("Listo. " + t);
        boton("Reproducir el audio", () -> abrirArchivo(uri, mime));
        boton("Compartir el audio", () -> compartir(uri, mime));
        botonEliminar(uri, false);
        boton("Mezclarlo con música de fondo", () ->
                mzCargar(true, uri, guardado,
                        () -> empezar(this::mzPasoMusica, this::mzManual), this::mostrarMenu));
        boton("Cambiarle la voz con efectos", () ->
                vzCargar(uri, guardado, () -> empezar(this::vzPasoEfecto, this::vzManual),
                        this::mostrarMenu));
        boton("Transcribirlo a texto", () ->
                trCargar(uri, guardado, () -> empezar(this::trPasoOpciones, this::trManual),
                        this::mostrarMenu));
        boton("Crear un video con este audio y con imágenes", () ->
                vdUsarAudioExistente(uri, guardado));
        boton("Convertir otro video", () -> {
            eaInfo = null;
            empezar(this::eaPasoVideo, this::eaManual);
        });
        boton("Volver al menú", this::mostrarMenu);
    }

    // ----- Pasos guiados -----

    private void eaInicio() {
        nuevaPantalla("Convertir un video en audio", this::mostrarMenu);
        String t = "Vamos a sacar el sonido de un video del teléfono y guardarlo como un archivo de "
                + "audio. Te guiaré paso a paso: elegir el video y guardar el audio. Después podrás "
                + "mezclarlo con música, cambiarle la voz, transcribirlo o ponerlo en otro video.";
        texto(t);
        guia(t);
        boton("Comenzar", this::eaPasoVideo);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void eaPasoVideo() {
        nuevaPantalla("Paso 1: el video", this::eaInicio);
        String t = "Elige el video del que quieres sacar el audio.";
        texto(t);
        guia(t);
        eaBloqueVideo(this::eaPasoVideo);
        if (eaListo()) boton("Siguiente: guardar el audio", this::eaPasoGuardar);
        boton("Atrás", this::eaInicio);
    }

    private void eaPasoGuardar() {
        nuevaPantalla("Paso 2: guardar el audio", this::eaPasoVideo);
        String t = "Último paso. Elige el nombre y el formato, y convierte el video en audio.";
        texto(t);
        guia(t);
        eaBloqueExportar(this::eaPasoGuardar);
        boton("Atrás", this::eaPasoVideo);
    }

    // ----- Modo manual -----

    private void eaManual() {
        nuevaPantalla("Convertir video en audio, modo manual", this::mostrarMenu);
        texto("En modo manual tienes todas las opciones en esta pantalla, sin pasos guiados.");
        encabezado("Video");
        eaBloqueVideo(this::eaManual);
        if (!eaListo()) {
            texto("Cuando elijas un video con audio, aparecerán los demás ajustes.");
            boton("Volver al menú", this::mostrarMenu);
            return;
        }
        encabezado("Guardar el audio");
        eaBloqueExportar(this::eaManual);
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // USAR SOLO UN FRAGMENTO DE UN AUDIO (versión 0.7, sugerencia de Vivi Beliu, de Argentina)
    // =====================================================================

    /** Convierte "1:05", "65", "1:02:30" o "0:30,5" en segundos. Devuelve -1 si no se entiende. */
    private static double leerTiempo(String s) {
        if (s == null) return -1;
        String t = s.trim().replace(',', '.');
        if (t.isEmpty()) return -1;
        String[] p = t.split(":", -1);
        if (p.length > 3) return -1;
        double total = 0;
        try {
            for (int i = 0; i < p.length; i++) {
                String x = p[i].trim();
                if (x.isEmpty()) return -1;
                double v = Double.parseDouble(x);
                if (v < 0 || Double.isNaN(v) || Double.isInfinite(v)) return -1;
                if (i > 0 && v >= 60) return -1;
                total = total * 60 + v;
            }
        } catch (NumberFormatException e) {
            return -1;
        }
        return total;
    }

    /** Un tiempo en segundos como minutos y segundos, por ejemplo 1:05. */
    private static String formatoTiempo(long marcos) {
        long seg = marcos / Audio.HZ;
        long h = seg / 3600;
        long m = (seg % 3600) / 60;
        long s = seg % 60;
        if (h > 0) return h + ":" + String.format(Locale.US, "%02d:%02d", m, s);
        return m + ":" + String.format(Locale.US, "%02d", s);
    }

    /** Lo que se dice de la duración de un audio, con o sin fragmento. */
    private static String textoFragmento(Frag f, long usados) {
        if (f.activo()) {
            return "Usas un fragmento de " + duracion(usados) + ", de un audio que dura "
                    + duracion(f.marcos) + ".";
        }
        return "Dura " + duracion(usados) + ".";
    }

    /**
     * Lee los dos cuadros de tiempo. Devuelve {inicio, fin} en marcos, o null si hay algo mal, y en
     * ese caso lo explica en estado.
     */
    private long[] leerFragmento(Frag f, String sDesde, String sHasta, TextView estado) {
        double desde = 0;
        if (sDesde != null && !sDesde.trim().isEmpty()) {
            desde = leerTiempo(sDesde);
            if (desde < 0) {
                estado.setText("No entendí el tiempo " + sDesde.trim() + ". Escríbelo como minutos y "
                        + "segundos, por ejemplo 1:05.");
                return null;
            }
        }
        double total = f.marcos / (double) Audio.HZ;
        double hasta = total;
        if (sHasta != null && !sHasta.trim().isEmpty()) {
            hasta = leerTiempo(sHasta);
            if (hasta < 0) {
                estado.setText("No entendí el tiempo " + sHasta.trim() + ". Escríbelo como minutos y "
                        + "segundos, por ejemplo 1:35, o déjalo vacío para llegar al final.");
                return null;
            }
        }
        if (hasta > total) hasta = total;
        if (desde >= total) {
            estado.setText("El audio dura " + textoDuracion(Math.round(total)) + ", así que no puede "
                    + "empezar en " + sDesde.trim() + ".");
            return null;
        }
        if (hasta - desde < 1) {
            estado.setText("El fragmento tiene que durar al menos un segundo. Revisa que el final "
                    + "sea mayor que el inicio.");
            return null;
        }
        return new long[] {Math.round(desde * Audio.HZ), Math.round(hasta * Audio.HZ)};
    }

    /**
     * Los controles para usar solo un fragmento de un audio, por ejemplo el estribillo de una
     * canción. El audio entero está en f.completo y el fragmento se guarda en destino. Cuando cambia
     * el audio que se usa, se avisa con alCambiar (archivo y marcos) y se vuelve a dibujar la pantalla
     * con refrescar.
     */
    private void bloqueFragmento(final String que, final Frag f, final File destino,
            final BiConsumer<File, Long> alCambiar, final Runnable refrescar) {
        if (f.completo == null || f.marcos <= 0) return;
        encabezado("Usar solo un fragmento");
        texto("Si " + que + " tiene una introducción larga u otras partes que no quieres, puedes usar "
                + "solo un fragmento, por ejemplo el estribillo de una canción. Escribe dónde empieza "
                + "y dónde termina, en minutos y segundos, como 1:05. Si dejas el final vacío, se usa "
                + "hasta el final del audio. Con Escuchar el fragmento compruebas el inicio, y con "
                + "Escuchar el final del fragmento compruebas dónde termina.");
        // Versión 2.0: además de escribir los tiempos, el fragmento se puede elegir escuchando.
        boton("Elegir el fragmento escuchando, sin escribir tiempos", () ->
                fragElegirEscuchando(que, f, destino, alCambiar, refrescar));
        final TextView estado = texto(f.activo()
                ? "Usas el fragmento que va de " + formatoTiempo(f.ini) + " a "
                + formatoTiempo(f.fin > 0 ? f.fin : f.marcos) + ". El audio entero dura "
                + duracion(f.marcos) + "."
                : "Usas el audio entero, que dura " + duracion(f.marcos) + ".");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        final EditText desde = campoNombre("Desde (minutos:segundos, por ejemplo 1:05)",
                f.activo() ? tiempoEscrito(f.ini) : f.textoIni);
        final EditText hasta = campoNombre("Hasta (minutos:segundos, vacío para llegar al final)",
                f.activo() ? (f.fin > 0 && f.fin < f.marcos ? tiempoEscrito(f.fin) : "") : f.textoFin);
        boton("Escuchar el fragmento", () -> {
            long[] r = leerFragmento(f, desde.getText().toString(), hasta.getText().toString(), estado);
            if (r != null) fragEscuchar(f, estado, r[0], r[1], false);
        });
        boton("Escuchar el final del fragmento", () -> {
            long[] r = leerFragmento(f, desde.getText().toString(), hasta.getText().toString(), estado);
            if (r != null) fragEscuchar(f, estado, r[0], r[1], true);
        });
        boton("Usar este fragmento", () -> {
            long[] r = leerFragmento(f, desde.getText().toString(), hasta.getText().toString(), estado);
            if (r == null) return;
            f.textoIni = desde.getText().toString();
            f.textoFin = hasta.getText().toString();
            fragAplicar(f, destino, r[0], r[1], alCambiar, refrescar);
        });
        if (f.activo()) {
            boton("Volver a usar el audio entero", () -> {
                f.ini = 0;
                f.fin = 0;
                f.textoIni = "";
                f.textoFin = "";
                alCambiar.accept(f.completo, f.marcos);
                aviso("Ahora usas el audio entero.");
                refrescar.run();
            });
        }
    }

    /** Como formatoTiempo, pero con la décima de segundo si la hay, para escribirlo en un cuadro. */
    private static String tiempoEscrito(long marcos) {
        long d = Math.round(marcos * 10.0 / Audio.HZ);
        String t = formatoTiempo(d / 10 * Audio.HZ);
        return d % 10 == 0 ? t : t + "," + (d % 10);
    }

    /** Corta el fragmento elegido, o vuelve al audio entero si abarca todo. */
    private void fragAplicar(final Frag f, final File destino, final long ini, final long fin,
            final BiConsumer<File, Long> alCambiar, final Runnable refrescar) {
        if (ini <= 0 && fin >= f.marcos) {
            f.ini = 0;
            f.fin = 0;
            alCambiar.accept(f.completo, f.marcos);
            aviso("Usas el audio entero.");
            refrescar.run();
            return;
        }
        trabajar("Preparando el fragmento",
                "Estoy cortando el fragmento del audio. Mantén la aplicación abierta.",
                (p, c) -> Audio.recortarPcm(f.completo, destino, ini, fin, p, c),
                () -> {
                    f.ini = ini;
                    f.fin = fin;
                    alCambiar.accept(destino, fin - ini);
                    refrescar.run();
                    String m = "Listo. Ahora usas el fragmento de " + formatoTiempo(ini) + " a "
                            + formatoTiempo(fin) + ", que dura " + duracion(fin - ini) + ".";
                    aviso(m);
                    guia(m);
                }, refrescar);
    }

    /** Escuchar el audio, pausar y marcar dónde empieza y dónde termina el fragmento. */
    private void fragElegirEscuchando(final String que, final Frag f, final File destino,
            final BiConsumer<File, Long> alCambiar, final Runnable refrescar) {
        final Marcas m = new Marcas(f.completo, f.marcos);
        if (f.activo()) {
            m.ini = f.ini;
            if (f.fin > 0 && f.fin < f.marcos) m.fin = f.fin;
            m.pos = f.ini;
        }
        nuevaPantalla("Elegir el fragmento escuchando", refrescar);
        String t = "Escucha " + que + ". Donde quieras que empiece el fragmento, toca Marcar inicio "
                + "aquí, y donde quieras que termine, Marcar fin aquí. Después toca Usar este "
                + "fragmento, que está al final de la pantalla.";
        texto(t);
        guia(t);
        bloqueMarcas(m);
        encabezado("Usar lo marcado");
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Usar este fragmento", () -> {
            detenerEscucha();
            long ini = m.desde();
            long fin = m.hasta();
            if (fin - ini < Audio.HZ) {
                estado.setText("El fragmento tiene que durar al menos un segundo.");
                return;
            }
            f.textoIni = "";
            f.textoFin = "";
            fragAplicar(f, destino, ini, fin, alCambiar, refrescar);
        });
        boton("Cancelar", refrescar);
    }

    /** Reproduce hasta 20 segundos del fragmento, desde el principio o los últimos 10 segundos. */
    private void fragEscuchar(final Frag f, final TextView estado, final long ini, final long fin,
            final boolean final10) {
        detenerVista();
        if (tts != null) tts.stop();
        final int id = pantallaId;
        final long largo = fin - ini;
        final long desde = final10 ? Math.max(ini, fin - 10L * Audio.HZ) : ini;
        final long hasta = Math.min(fin, desde + (final10 ? 10L : 20L) * Audio.HZ);
        estado.setText("Preparando el fragmento.");
        new Thread(() -> {
            short[] datos = null;
            String error = null;
            try {
                int seg = (int) Math.max(1, (hasta - desde + Audio.HZ - 1) / Audio.HZ);
                short[] t = Audio.tramo(f.completo, desde, seg);
                int n = (int) Math.min(t.length / 2, hasta - desde);
                datos = Arrays.copyOf(t, 2 * Math.max(0, n));
            } catch (Throwable e) {
                error = textoError(e);
            }
            final short[] d = datos;
            final String falla = error;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                if (falla != null) {
                    estado.setText(falla);
                    return;
                }
                estado.setText(final10 ? "Escuchando el final del fragmento."
                        : "Escuchando el inicio del fragmento. El fragmento dura " + duracion(largo)
                        + (largo > 20L * Audio.HZ ? " y escuchas los primeros 20 segundos." : "."));
                reproducir(d, () -> {
                    if (id != pantallaId) return;
                    estado.setText("Terminó. El fragmento va de " + formatoTiempo(ini) + " a "
                            + formatoTiempo(fin) + " y dura " + duracion(largo) + ".");
                });
            });
        }).start();
    }

    /** Pone el audio del video con imágenes y reinicia su fragmento. */
    private void vdFijarAudio(String nombre, File pcm, long marcos) {
        vdAudioNombre = nombre;
        vdAudioPcm = pcm;
        vdAudioMarcos = marcos;
        vdFrag.nuevo(pcm, marcos);
    }

    private void vdBloqueFragmento(final Runnable refrescar) {
        if (vdAudioPcm == null) return;
        bloqueFragmento("el audio", vdFrag, cache("video_audio_frag.pcm"), (archivo, marcos) -> {
            vdAudioPcm = archivo;
            vdAudioMarcos = marcos;
        }, refrescar);
    }

    private void mzBloqueFragmento(final Runnable refrescar) {
        if (mzMusPcm == null) return;
        bloqueFragmento("la música", mzFrag, cache("mezcla_musica_frag.pcm"), (archivo, marcos) -> {
            mzMusPcm = archivo;
            mzMusMarcos = marcos;
        }, refrescar);
    }

    private void avBloqueFragmento(final Runnable refrescar) {
        if (avNuevoPcm == null) return;
        bloqueFragmento("el audio nuevo", avFrag, cache("av_nuevo_frag.pcm"), (archivo, marcos) -> {
            avNuevoPcm = archivo;
            avNuevoMarcos = marcos;
        }, refrescar);
    }

    /** Aplica a un audio recién abierto el fragmento guardado en un proyecto. */
    private void vdFragmentoDeProyecto(double iniSeg, double finSeg, final Runnable luego) {
        final long total = vdFrag.marcos;
        final long ini = Math.max(0, Math.round(iniSeg * Audio.HZ));
        final long fin = finSeg > 0 ? Math.min(total, Math.round(finSeg * Audio.HZ)) : total;
        if (total <= 0 || ini >= total || fin - ini < Audio.HZ || (ini <= 0 && fin >= total)) {
            luego.run();
            return;
        }
        final File destino = cache("video_audio_frag.pcm");
        trabajar("Preparando el fragmento",
                "Estoy cortando el fragmento del audio del proyecto. Mantén la aplicación abierta.",
                (p, c) -> Audio.recortarPcm(vdFrag.completo, destino, ini, fin, p, c),
                () -> {
                    vdFrag.ini = ini;
                    vdFrag.fin = fin;
                    vdAudioPcm = destino;
                    vdAudioMarcos = fin - ini;
                    luego.run();
                }, luego);
    }

    // =====================================================================
    // CLAVE DE GEMINI
    // =====================================================================

    private String claveGemini() {
        String c = prefs.getString("gm_clave", "");
        return c == null ? "" : c.trim();
    }

    /** Sigue con siguiente si ya hay clave guardada; si no, la pide primero. */
    private void conClave(Runnable siguiente, Runnable atras) {
        if (claveGemini().isEmpty()) mostrarClave(siguiente, atras);
        else siguiente.run();
    }

    private void claveBloque(Runnable refrescar) {
        String c = claveGemini();
        if (c.isEmpty()) {
            texto("Todavía no has puesto tu clave de Gemini.");
        } else {
            texto("Clave de Gemini guardada. Termina en " + c.substring(Math.max(0, c.length() - 4))
                    + ".");
        }
        boton(c.isEmpty() ? "Poner mi clave de Gemini" : "Cambiar mi clave de Gemini",
                () -> mostrarClave(refrescar, refrescar));
    }

    private void mostrarClave(final Runnable alGuardar, final Runnable atras) {
        nuevaPantalla("Clave de Gemini", atras);
        String t = "Para transcribir audios y describir imágenes, la aplicación usa Gemini, de Google, "
                + "con tu propia clave gratuita. La clave se guarda solo en este teléfono y se envía "
                + "únicamente a Google. Puedes conseguirla gratis con tu cuenta de Google.";
        texto(t);
        guia(t);
        final String actual = claveGemini();
        if (!actual.isEmpty()) {
            texto("Ya hay una clave guardada que termina en "
                    + actual.substring(Math.max(0, actual.length() - 4))
                    + ". Si escribes otra, reemplaza a la anterior.");
        }
        final EditText campo = campoNombre("Escribe o pega tu clave de Gemini", "");
        campo.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Guardar la clave", () -> {
            String k = campo.getText().toString().trim();
            if (k.length() < 20 || k.contains(" ")) {
                estado.setText("La clave parece incompleta. Pégala completa, sin espacios.");
                return;
            }
            prefs.edit().putString("gm_clave", k).apply();
            Gemini.olvidar();
            aviso("Clave guardada.");
            alGuardar.run();
        });
        boton("Probar la clave", () -> {
            String escrita = campo.getText().toString().trim();
            final String k = escrita.isEmpty() ? actual : escrita;
            if (k.isEmpty()) {
                estado.setText("Primero escribe tu clave.");
                return;
            }
            estado.setText("Probando la clave, un momento.");
            final int id = pantallaId;
            new Thread(() -> {
                String r;
                try {
                    String[] m = Gemini.modelos(k);
                    r = "La clave funciona. Usaré los modelos " + m[0] + " y " + m[1] + ".";
                } catch (Exception e) {
                    r = textoError(e);
                }
                final String res = r;
                runOnUiThread(() -> {
                    if (id == pantallaId) estado.setText(res);
                });
            }).start();
        });
        if (!actual.isEmpty()) {
            boton("Borrar la clave guardada", () -> {
                prefs.edit().remove("gm_clave").apply();
                Gemini.olvidar();
                mostrarClave(alGuardar, atras);
            });
        }
        boton("Cómo conseguir una clave gratis", () -> abrir(Gemini.URL_CLAVE));
        boton("Volver", atras);
    }

    // =====================================================================
    // TRANSCRIBIR UN AUDIO A TEXTO
    // =====================================================================

    private void trReiniciar() {
        trPcm = null;
        trNombre = null;
        trTexto = null;
        trArchivo = null;
        trFalla = null;
        trParcial.setLength(0);
        trNombreSalida = "Transcripción";
        limpiarCache();
    }

    private void trBloqueAudio(final Runnable refrescar) {
        boolean hay = trPcm != null;
        if (hay) {
            texto("Audio: " + trNombre + ". Dura " + duracion(trMarcos) + ".");
        } else {
            texto("Todavía no elegiste el audio. También puedes elegir un video: se transcribe su "
                    + "audio.");
        }
        boton(hay ? "Cambiar el audio o el video" : "Elegir el audio o el video", () ->
                elegirArchivo(PEDIDO_TRANSCRIPCION, "audio/*", false, uris ->
                        trCargar(uris.get(0), nombreDe(uris.get(0)), refrescar, refrescar)));
    }

    private void trCargar(final Uri u, final String nombre, final Runnable alTerminar,
            final Runnable atras) {
        final File pcm = cache("trans_audio.pcm");
        trPcm = null;
        prepararAudio(u, nombre, pcm, marcos -> {
            trNombre = nombre;
            trPcm = pcm;
            trMarcos = marcos;
            int punto = nombre.lastIndexOf('.');
            String base = punto > 0 ? nombre.substring(0, punto) : nombre;
            trNombreSalida = base + " - transcripción";
            alTerminar.run();
        }, atras);
    }

    private void trBloqueOpciones() {
        ciclo("Idioma del audio", Transcribir.IDIOMAS, () -> trIdioma, v -> trIdioma = v);
        casilla("Marcar quién habla cuando cambie la persona (Hablante 1, Hablante 2...)",
                trHablantes, m -> trHablantes = m);
        casilla("Marcar el tiempo de cada tramo, por ejemplo [01:25], para ubicar lo que se dice en "
                + "el audio o el video", trTiempos, m -> trTiempos = m);
        casilla("Usar el modelo nuevo de transcripción de Gemini", trNuevo, m -> trNuevo = m);
    }

    private String trTextoAviso() {
        long seg = trMarcos / Audio.HZ;
        int partes = Transcribir.partesDe(seg);
        return "Tu audio dura " + textoDuracion(seg) + ". Se enviará a Gemini, de Google, con tu "
                + "clave, en " + partes + (partes == 1 ? " parte" : " partes de unos 10 minutos")
                + ". Cada parte usa una solicitud del cupo de tu clave. Con el nivel gratuito, Google "
                + "puede usar lo que envías para mejorar sus productos, así que no transcribas audios "
                + "privados o confidenciales. La transcripción puede tener errores: revísala. Si "
                + "marcas a los hablantes, los números pueden cambiar de una parte a otra. Si usas el "
                + "modelo nuevo de transcripción, puede tener su propio cupo en "
                + "tu clave.";
    }

    private void trBloqueEjecutar(final Runnable volverAqui) {
        if (trMarcos / Audio.HZ > Transcribir.MAX_SEG) {
            texto("Este audio es demasiado largo. Puedo transcribir hasta "
                    + textoDuracion(Transcribir.MAX_SEG) + ". Elige uno más corto.");
            return;
        }
        final EditText nombre = campoNombre("Nombre del archivo de texto", trNombreSalida);
        boton("Transcribir y guardar", () -> {
            trNombreSalida = nombre.getText().toString();
            conClave(() -> trTranscribir(volverAqui), volverAqui);
        });
    }

    private void trTranscribir(final Runnable volverAqui) {
        final File pcm = trPcm;
        final File mono = cache("trans_16k.pcm");
        final String clave = claveGemini();
        final int idioma = trIdioma;
        final boolean hablantes = trHablantes;
        final boolean tiempos = trTiempos;
        final boolean nuevoModelo = trNuevo;
        final String nombre = nombreArchivo(trNombreSalida, "Transcripción") + ".txt";
        trParcial.setLength(0);
        trFalla = null;
        trTexto = null;
        trArchivo = null;
        final TextView[] avisos = new TextView[1];
        final java.util.function.Consumer<String> alReintentar = m -> {
            Registro.evento("Transcripción: " + m);
            runOnUiThread(() -> {
                if (avisos[0] != null && avisos[0].getParent() != null) avisos[0].setText(m);
            });
        };
        trabajar("Transcribiendo el audio",
                "Estoy enviando tu audio a Gemini por partes. Puede tardar varios minutos. "
                        + "Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        String res;
                        try {
                            res = Transcribir.transcribir(pcm, mono, clave, idioma, hablantes, tiempos,
                                    nuevoModelo, p, c,
                                    trParcial, alReintentar);
                        } catch (Audio.Cancelacion e) {
                            throw e;
                        } catch (Exception e) {
                            if (trParcial.length() == 0) throw e;
                            trFalla = textoError(e);
                            res = trParcial.toString().trim();
                        }
                        trTexto = res;
                        if (trFalla == null) trArchivo = Audio.guardarTexto(this, res, nombre);
                    } finally {
                        mono.delete();
                    }
                },
                () -> trResultado(nombre), volverAqui);
        avisos[0] = texto("");
        avisos[0].setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    }

    private void trResultado(final String nombre) {
        final String texto = trTexto == null ? "" : trTexto;
        nuevaPantalla(trFalla == null ? "Transcripción lista" : "Transcripción incompleta",
                this::mostrarMenu);
        String t;
        if (trFalla != null) {
            t = "No pude terminar la transcripción. " + trFalla + " Esto es lo que alcancé a "
                    + "transcribir. Puedes guardarlo como archivo de texto.";
        } else {
            String guardado = Audio.nombreGuardado(this, trArchivo, nombre);
            String limpio = texto.trim();
            int palabras = limpio.isEmpty() ? 0 : limpio.split("\\s+").length;
            t = "Tu transcripción se guardó en la carpeta Documentos, dentro de la carpeta "
                    + Audio.CARPETA + ", con el nombre " + guardado + ". Tiene " + palabras
                    + " palabras.";
        }
        texto(t);
        guia(trFalla == null ? "Listo. " + t : t);
        final EditText cuerpo;
        if (texto.length() <= 60000) {
            TextView etiqueta = texto("Texto de la transcripción. Puedes corregirlo aquí.");
            cuerpo = new EditText(this);
            cuerpo.setId(View.generateViewId());
            cuerpo.setText(texto);
            cuerpo.setTextSize(18);
            cuerpo.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            cuerpo.setMinLines(5);
            etiqueta.setLabelFor(cuerpo.getId());
            contenido.addView(cuerpo, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        } else {
            cuerpo = null;
            texto("El texto es muy largo para mostrarlo aquí. Ábrelo con tu aplicación de texto.");
        }
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        if (trArchivo != null) {
            if (cuerpo != null) {
                boton("Guardar los cambios", () -> {
                    try {
                        trTexto = cuerpo.getText().toString();
                        Audio.reescribirTexto(this, trArchivo, trTexto);
                        estado.setText("Cambios guardados.");
                    } catch (Exception e) {
                        estado.setText("No pude guardar los cambios. " + textoError(e));
                    }
                });
            }
            boton("Abrir el archivo de texto", () -> abrirArchivo(trArchivo, "text/plain"));
            boton("Compartir el archivo de texto", () -> compartir(trArchivo, "text/plain"));
        } else if (!texto.isEmpty()) {
            boton("Guardar lo transcrito como archivo de texto", () -> {
                try {
                    String contenidoActual = cuerpo != null ? cuerpo.getText().toString() : trTexto;
                    trArchivo = Audio.guardarTexto(this, contenidoActual, nombre);
                    estado.setText("Guardado como " + Audio.nombreGuardado(this, trArchivo, nombre)
                            + " en Documentos.");
                } catch (Exception e) {
                    estado.setText("No pude guardarlo. " + textoError(e));
                }
            });
        }
        if (!texto.isEmpty()) {
            boton("Copiar la transcripción al portapapeles", () ->
                    copiarTexto("Transcripción",
                            cuerpo != null ? cuerpo.getText().toString() : trTexto));
        }
        boton("Transcribir otro audio", () -> {
            trReiniciar();
            empezar(this::trInicio, this::trManual);
        });
        boton("Volver al menú", this::mostrarMenu);
    }

    // ----- Pasos guiados -----

    private void trInicio() {
        nuevaPantalla("Transcribir un audio a texto", this::mostrarMenu);
        String t = "Vamos a convertir un audio en texto con Gemini. Te guiaré paso a paso: elegir el "
                + "audio, elegir el idioma, revisar el aviso y tu clave, y transcribir. El resultado "
                + "es un archivo de texto que puedes corregir.";
        texto(t);
        guia(t);
        boton("Comenzar", this::trPasoAudio);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void trPasoAudio() {
        nuevaPantalla("Paso 1: el audio", this::trInicio);
        String t = "Elige el audio que quieres transcribir. Puede ser una clase, una nota de voz o "
                + "una grabación, en MP3, M4A, WAV u otros formatos.";
        texto(t);
        guia(t);
        trBloqueAudio(this::trPasoAudio);
        if (trPcm != null) boton("Siguiente: idioma y opciones", this::trPasoOpciones);
        boton("Atrás", this::trInicio);
    }

    private void trPasoOpciones() {
        nuevaPantalla("Paso 2: idioma y opciones", this::trPasoAudio);
        String t = "Elige el idioma del audio, o deja que Gemini lo detecte. Si hay varias personas "
                + "hablando, puedes pedir que se marque quién habla.";
        texto(t);
        guia(t);
        trBloqueOpciones();
        boton("Siguiente: aviso y clave", this::trPasoClave);
        boton("Atrás", this::trPasoAudio);
    }

    private void trPasoClave() {
        nuevaPantalla("Paso 3: aviso y clave", this::trPasoOpciones);
        String t = trTextoAviso();
        texto(t);
        guia(t);
        claveBloque(this::trPasoClave);
        boton("Siguiente: transcribir", this::trPasoTranscribir);
        boton("Atrás", this::trPasoOpciones);
    }

    private void trPasoTranscribir() {
        nuevaPantalla("Paso 4: transcribir y guardar", this::trPasoClave);
        String t = "Último paso. Elige el nombre del archivo de texto y empieza. Al terminar podrás "
                + "leer el texto, corregirlo, abrirlo o compartirlo.";
        texto(t);
        guia(t);
        trBloqueEjecutar(this::trPasoTranscribir);
        boton("Atrás", this::trPasoClave);
    }

    // ----- Modo manual -----

    private void trManual() {
        nuevaPantalla("Transcribir audio, modo manual", this::mostrarMenu);
        texto("En modo manual tienes todas las opciones en esta pantalla, sin pasos guiados.");
        encabezado("Audio");
        trBloqueAudio(this::trManual);
        if (trPcm == null) {
            texto("Cuando elijas el audio, aparecerán los demás ajustes.");
            boton("Volver al menú", this::mostrarMenu);
            return;
        }
        encabezado("Idioma y opciones");
        trBloqueOpciones();
        encabezado("Aviso y clave");
        texto(trTextoAviso());
        claveBloque(this::trManual);
        encabezado("Transcribir");
        trBloqueEjecutar(this::trManual);
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // DESCRIBIR UNA IMAGEN Y HACERLE PREGUNTAS (versión 1.0)
    // =====================================================================

    /** Idioma que oye el micrófono al preguntar, según el idioma elegido para la descripción. */
    private static final String[] DS_VOZ = {"es-MX", "en-US", "pt-BR", "fr-FR"};

    private void dsReiniciar() {
        dsUri = null;
        dsNombre = null;
        dsTexto = null;
        dsConversacion = null;
        dsPreguntas.clear();
    }

    private void dsBloqueImagen(final Runnable refrescar) {
        if (dsUri != null) texto("Imagen: " + dsNombre + ".");
        else texto("Todavía no elegiste la imagen.");
        boton(dsUri != null ? "Cambiar la imagen" : "Elegir la imagen", () ->
                elegirOrigenImagenes(false, uris -> {
                    Uri u = uris.get(0);
                    dsReiniciar();
                    dsUri = u;
                    dsNombre = nombreDe(u);
                    aviso("Imagen elegida: " + dsNombre);
                    refrescar.run();
                }));
    }

    private void dsBloqueOpciones() {
        ciclo("Nivel de detalle", new String[] {"Breve, una o dos frases", "Detallada"},
                () -> prefs.getInt("desc_detalle", 0),
                v -> prefs.edit().putInt("desc_detalle", v).apply());
        ciclo("Idioma de la descripción y de las respuestas", Gemini.NOMBRES_IDIOMA_DESCRIPCION,
                () -> prefs.getInt("desc_idioma", 0),
                v -> prefs.edit().putInt("desc_idioma", v).apply());
    }

    private String dsTextoAviso() {
        return "Para describirla, la aplicación envía la imagen a Gemini, de Google, con tu clave. "
                + "La descripción usa una solicitud del cupo de tu clave, y cada pregunta que hagas "
                + "después usa otra. Con el nivel gratuito, Google puede usar lo que envías para "
                + "mejorar sus productos, así que no envíes imágenes privadas o confidenciales. "
                + "Gemini no identifica a las personas por su cara. La descripción y las respuestas "
                + "pueden tener errores: revísalas antes de confiar en ellas.";
    }

    private void dsBloqueEjecutar(final Runnable volverAqui) {
        if (dsUri == null) {
            texto("Primero elige la imagen.");
            return;
        }
        boton("Describir la imagen", () -> conClave(() -> dsDescribir(volverAqui), volverAqui));
    }

    private void dsDescribir(final Runnable volverAqui) {
        dsDescribir(volverAqui, false);
    }

    /** leer: en vez de describir la imagen, transcribe el texto del documento (versión 2.13). */
    private void dsDescribir(final Runnable volverAqui, final boolean leer) {
        final Uri u = dsUri;
        final String clave = claveGemini();
        final int detalle = prefs.getInt("desc_detalle", 0);
        final int idioma = prefs.getInt("desc_idioma", 0);
        final JSONArray conversacion = new JSONArray();
        final String[] resultado = new String[1];
        trabajar("Describiendo la imagen",
                "Estoy enviando la imagen a Gemini. Mantén la aplicación abierta.",
                (p, c) -> {
                    String[] modelos = Gemini.orden(clave, true);
                    resultado[0] = leer
                            ? Gemini.leerDocumento(this, u, clave, modelos, idioma, conversacion, c)
                            : Gemini.describirYConversar(this, u, clave, modelos, detalle, idioma,
                                    conversacion, c);
                    p.porcentaje(100);
                },
                () -> {
                    dsTexto = resultado[0];
                    dsConversacion = conversacion;
                    dsPreguntas.clear();
                    dsResultado(true);
                },
                volverAqui);
    }

    private void dsPreguntar(final String pregunta) {
        if (dsConversacion == null) return;
        final String clave = claveGemini();
        final int idioma = prefs.getInt("desc_idioma", 0);
        final JSONArray conversacion = dsConversacion;
        final String[] respuesta = new String[1];
        trabajar("Preguntándole a Gemini",
                "Estoy enviando tu pregunta a Gemini. Mantén la aplicación abierta.",
                (p, c) -> {
                    String[] modelos = Gemini.orden(clave, true);
                    respuesta[0] = Gemini.preguntarSobreImagen(clave, modelos, conversacion,
                            pregunta, idioma, c);
                    p.porcentaje(100);
                },
                () -> {
                    dsPreguntas.add(new String[] {pregunta, respuesta[0]});
                    dsResultado(true);
                },
                () -> dsResultado(false));
    }

    private void copiarTexto(String etiqueta, String t) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText(etiqueta, t));
            aviso("Copiado.");
        } catch (Exception e) {
            aviso("No pude copiar el texto.");
        }
    }

    private void compartirTexto(String t) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, t);
        try {
            startActivity(Intent.createChooser(i, "Compartir"));
        } catch (ActivityNotFoundException e) {
            aviso("No encontré una aplicación para compartir.");
        }
    }

    /** Deja el foco del lector de pantalla en una vista, esperando a que TalkBack termine de moverlo. */
    private void enfocarVista(final View destino) {
        final int id = pantallaId;
        final long[] esperas = {500, 1000, 1700};
        for (long espera : esperas) {
            contenido.postDelayed(() -> {
                if (id != pantallaId || destino.getParent() == null) return;
                for (int i = 1; i < contenido.getChildCount(); i++) {
                    View v = contenido.getChildAt(i);
                    if (v != destino && v.isAccessibilityFocused()) return;
                }
                if (!destino.isAccessibilityFocused()) {
                    destino.requestFocus();
                    destino.performAccessibilityAction(
                            AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null);
                }
            }, espera);
        }
    }

    private void dsResultado(boolean enfocarNuevo) {
        if (enfocarNuevo) focoTitulo = null;
        nuevaPantalla("Descripción de la imagen", this::mostrarMenu);
        texto("Imagen: " + dsNombre + ".");
        encabezado("Descripción");
        final TextView descripcion = texto(dsTexto == null ? "" : dsTexto);
        View aEnfocar = descripcion;
        boton("Copiar la descripción", () -> copiarTexto("Descripción", dsTexto));
        boton("Compartir la descripción como texto", () -> compartirTexto(dsTexto));
        if (!dsPreguntas.isEmpty()) {
            encabezado("Preguntas y respuestas");
            for (int i = 0; i < dsPreguntas.size(); i++) {
                String[] par = dsPreguntas.get(i);
                texto("Pregunta " + (i + 1) + ": " + par[0]);
                aEnfocar = texto("Respuesta " + (i + 1) + ": " + par[1]);
            }
            boton("Copiar la última respuesta", () ->
                    copiarTexto("Respuesta", dsPreguntas.get(dsPreguntas.size() - 1)[1]));
        }
        encabezado(dsPreguntas.isEmpty() ? "Preguntarle algo a Gemini sobre la imagen"
                : "Hacer otra pregunta");
        final int idioma = Math.max(0, Math.min(DS_VOZ.length - 1, prefs.getInt("desc_idioma", 0)));
        final EditText campo = campoNombre("Escribe tu pregunta sobre la imagen", "");
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Enviar la pregunta escrita", () -> {
            String q = campo.getText().toString().trim();
            if (q.isEmpty()) {
                estado.setText("Primero escribe tu pregunta.");
                return;
            }
            dsPreguntar(q);
        });
        boton("Hacer la pregunta hablando, con el micrófono", () ->
                dictar("Di tu pregunta sobre la imagen", DS_VOZ[idioma], this::dsPreguntar));
        boton("Describir otra imagen", () -> {
            dsReiniciar();
            empezar(this::dsPasoImagen, this::dsManual);
        });
        boton("Volver al menú", this::mostrarMenu);
        guia(dsPreguntas.isEmpty() ? "Listo, la descripción está en pantalla."
                : "Listo, la respuesta está en pantalla.");
        if (enfocarNuevo) enfocarVista(aEnfocar);
    }

    /** Abre el reconocimiento de voz del teléfono y entrega lo que la persona dijo. */
    private void dictar(String indicacion, String idioma, Consumer<String> alOir) {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, idioma);
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, indicacion);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        alDictar = alOir;
        try {
            startActivityForResult(i, PEDIDO_DICTADO);
        } catch (ActivityNotFoundException e) {
            alDictar = null;
            aviso("Este teléfono no tiene reconocimiento de voz. Escribe en su lugar.");
        }
    }

    // ----- Pasos guiados -----

    private void dsInicio() {
        nuevaPantalla("Describir una imagen", this::mostrarMenu);
        String t = "Vamos a describir una imagen con Gemini y, si quieres, a hacerle preguntas, por "
                + "ejemplo qué dice un cartel o de qué color es algo. Te guiaré paso a paso: elegir "
                + "la imagen, elegir el detalle, revisar el aviso y tu clave, y describir.";
        texto(t);
        guia(t);
        boton("Comenzar", this::dsPasoImagen);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void dsPasoImagen() {
        nuevaPantalla("Paso 1: la imagen", this::dsInicio);
        String t = "Elige la imagen que quieres describir, desde Fotos o desde Archivos. Si marcas "
                + "varias, uso solo la primera.";
        texto(t);
        guia(t);
        dsBloqueImagen(this::dsPasoImagen);
        if (dsUri != null) boton("Siguiente: detalle e idioma", this::dsPasoOpciones);
        boton("Atrás", this::dsInicio);
    }

    private void dsPasoOpciones() {
        nuevaPantalla("Paso 2: detalle e idioma", this::dsPasoImagen);
        String t = "Elige si la descripción es breve o detallada, y en qué idioma quieres la "
                + "descripción y las respuestas.";
        texto(t);
        guia(t);
        dsBloqueOpciones();
        boton("Siguiente: aviso y clave", this::dsPasoClave);
        boton("Atrás", this::dsPasoImagen);
    }

    private void dsPasoClave() {
        nuevaPantalla("Paso 3: aviso y clave", this::dsPasoOpciones);
        String t = dsTextoAviso();
        texto(t);
        guia(t);
        claveBloque(this::dsPasoClave);
        boton("Siguiente: describir", this::dsPasoDescribir);
        boton("Atrás", this::dsPasoOpciones);
    }

    private void dsPasoDescribir() {
        nuevaPantalla("Paso 4: describir", this::dsPasoClave);
        String t = "Último paso. Toca el botón para describir la imagen. Al terminar podrás copiar el "
                + "texto y hacerle preguntas a Gemini, escribiendo o hablando.";
        texto(t);
        guia(t);
        dsBloqueEjecutar(this::dsPasoDescribir);
        boton("Atrás", this::dsPasoClave);
    }

    // ----- Modo manual -----

    private void dsManual() {
        nuevaPantalla("Describir imagen, modo manual", this::mostrarMenu);
        texto("En modo manual tienes todas las opciones en esta pantalla, sin pasos guiados.");
        encabezado("Imagen");
        dsBloqueImagen(this::dsManual);
        if (dsUri == null) {
            texto("Cuando elijas la imagen, aparecerán los demás ajustes.");
            boton("Volver al menú", this::mostrarMenu);
            return;
        }
        encabezado("Detalle e idioma");
        dsBloqueOpciones();
        encabezado("Aviso y clave");
        texto(dsTextoAviso());
        claveBloque(this::dsManual);
        encabezado("Describir");
        dsBloqueEjecutar(this::dsManual);
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // COMANDO DE VOZ (versión 1.0, sugerencia de Style)
    // =====================================================================

    /** Lo que hace cada comando, en el mismo orden que CV_CLAVES y que cvEjecutar. */
    private static final String[] CV_AYUDA = {
        "Reducir ruido: baja el ruido de fondo de una grabación de voz.",
        "Convertir a MP3: guarda una copia de un audio en otro formato.",
        "Reproducir: reproduce un audio o un video dentro de la aplicación.",
        "Abrir archivos: abre el administrador de archivos del teléfono para que elijas un audio o "
                + "un video, y después eliges qué hacer con él.",
        "Elegir un video: abre el administrador de archivos para elegir un video.",
        "Describir una imagen: describe una imagen con Gemini y te deja hacerle preguntas.",
        "Grabar: graba un audio con el micrófono.",
        "Mezclar: mezcla un audio con música de fondo.",
        "Convertir un video en audio.",
        "Agregar un audio a un video del teléfono.",
        "Crear un video con audio e imágenes.",
        "Cambiar la voz: efectos de voz y ecualizador.",
        "Transcribir: pasa un audio a texto.",
        "Proyectos: abre tus proyectos de video guardados.",
        "Clave: pone o cambia tu clave de Gemini.",
        "Asistente: ajustes del asistente y de su voz.",
        "Canales: enlaces de la comunidad.",
        "Actualizaciones: busca una versión nueva de la aplicación.",
        "Acerca de: datos de la aplicación.",
        "Menú: vuelve al menú principal.",
        "Salir: cierra la aplicación.",
        "Unir videos: une varios videos del teléfono en uno solo.",
        "ElevenLabs o generar un efecto: crea un efecto de sonido a partir de una descripción.",
        "Mis efectos o efectos de sonido: pone tus efectos de sonido en momentos exactos de un audio.",
        "Recortar un audio: marca un tramo mientras escuchas, y consérvalo o elimínalo.",
        "Unir audios: une dos o más audios en uno solo.",
        "Velocidad: cambia la velocidad de un audio, más rápido o más lento.",
        "Recortar un video: marca un tramo mientras escuchas, y consérvalo o elimínalo.",
        "Velocidad de video: cambia la velocidad de un video, más rápido o más lento.",
        "Efectos en un video: pone tus efectos de sonido en momentos exactos de un video.",
        "Lista de audios: muestra los audios del teléfono, todos o por carpetas.",
        "Insertar pausas: pone silencios en un audio, en los momentos que marques escuchando.",
        "Foto en un video: pone una foto del teléfono en un tramo de un video, conservando el sonido.",
        "Subir el volumen de un audio: lo amplifica con un limitador para que no se distorsione, y "
                + "escuchas antes de guardar una copia.",
        "Subir el volumen de un video: amplifica su sonido sin volver a comprimir la imagen y guarda "
                + "una copia.",
        "Sincronizar fotos: crea un video y cambia cada foto en el momento que marques escuchando el "
                + "audio.",
        "Cambiar el tono de un audio: lo hace más agudo o más grave sin cambiar su velocidad, y "
                + "escuchas antes de guardar una copia.",
        "Cambiar el tono de un video: cambia el tono de su sonido sin volver a comprimir la imagen y "
                + "guarda una copia.",
        "Texto sobre un video: escribe sobre un video ya terminado, en los tramos que marques "
                + "escuchando.",
        "Subtítulos: escribe en un video lo que se dice en él, con Gemini, y lo revisas antes de "
                + "guardar.",
        "Fondo de foto: cambia lo que está detrás de ti en una foto de perfil.",
        "Describir un video: cuenta con Gemini lo que se ve en un video y responde preguntas.",
        "Dividir un video: lo parte en trozos de la duración que elijas.",
        "Video vertical: pasa un video horizontal a vertical, o uno vertical a horizontal.",
        "Desvanecer un audio: el sonido entra poco a poco al inicio y se apaga poco a poco al final.",
        "Lista de videos: muestra los videos del teléfono, todos o por carpetas.",
        "Quitar silencios: recorta las pausas largas de un audio, deja una pausa corta y escuchas "
                + "antes de guardar una copia.",
        "Audio antes o después de un video: pone un audio al principio o al final, sin mezclarlo con "
                + "el sonido del video."
    };

    /** Palabras que activan cada comando, sin acentos ni mayúsculas. El primero que coincide gana. */
    private static final String[][] CV_CLAVES = {
        {"gestor de archivos", "abrir archivo", "abre archivo", "abre el gestor", "abrir el gestor",
            "abrir gestor", "elegir audio", "elegir un audio", "elegir archivo", "elegir un archivo",
            "buscar audio", "buscar un audio", "buscar archivo", "abrir audio", "abrir un audio"},
        {"elegir video", "elegir un video", "buscar video", "buscar un video", "abrir video",
            "abrir un video"},
        {"describ"},
        {"grabar", "grabacion", "grabadora"},
        {"mezcl", "musica de fondo"},
        {"convertir", "video en audio", "extraer el audio", "extraer audio"},
        {"agregar audio", "agregar un audio", "anadir audio", "anadir un audio", "ponerle audio",
            "audio a un video", "audio a este video"},
        {"crear video", "crear un video", "hacer video", "hacer un video", "video con imagenes",
            "video con audio", "video con fotos"},
        {"cambiar la voz", "cambiar voz", "efecto de voz", "efectos de voz", "ecualizador", "ardilla",
            "gigante", "robot",
            "armonia"},
        {"transcrib", "pasar a texto", "audio a texto"},
        {"proyecto"},
        {"clave"},
        {"asistente"},
        {"canales", "comunidad"},
        {"actualiz"},
        {"acerca"},
        {"menu principal", "menu", "pantalla principal", "inicio"},
        {"salir", "cerrar la aplicacion", "cerrar aplicacion"},
        {"unir", "juntar", "combinar"},
        {"elevenlabs", "eleven labs", "generar efecto", "crear efecto", "inventar efecto"},
        {"mis efectos", "efectos de sonido", "poner efecto", "colocar efecto", "agregar efecto"}
    };

    private static String normalizar(String s) {
        String n = Normalizer.normalize(s.toLowerCase(Locale.forLanguageTag("es")),
                Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return n.replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").trim();
    }

    private void mostrarComandos() {
        nuevaPantalla("Comando de voz", this::mostrarMenu);
        String t = "Di o escribe lo que quieres hacer. Por ejemplo: abrir archivos, grabar, mezclar, "
                + "recortar un audio, unir audios, cambiar la velocidad, subir el volumen, cambiar el "
                + "tono, crear un video, transcribir o describir una imagen. Con abrir archivos se abre el "
                + "administrador de archivos del teléfono para que elijas un audio o un video, y "
                + "después eliges qué hacer con "
                + "él. Si no uso las palabras exactas, con tu clave de Gemini puedo interpretar lo "
                + "que dices.";
        texto(t);
        guia(t);
        boton("Hablar un comando", () ->
                dictar("Di un comando, por ejemplo: abrir archivos", "es-MX", this::cvEntender));
        final EditText campo = campoNombre("O escribe el comando", "");
        boton("Ejecutar el comando escrito", () -> cvEntender(campo.getText().toString()));
        casilla("Si no entiendo el comando, interpretarlo con Gemini (se envía a Google el texto "
                + "de lo que dices)", cvGemini() == 1, m ->
                prefs.edit().putInt("cv_gemini", m ? 1 : 2).apply());
        encabezado("Comandos que entiendo");
        for (String a : CV_AYUDA) texto(a);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void cvEntender(String dicho) {
        String texto = dicho == null ? "" : dicho;
        String n = normalizar(texto);
        int i = n.isEmpty() ? -1 : cvBuscar(n);
        if (i >= 0) {
            cvEjecutar(i);
        } else {
            cvNoEntendido(texto, n);
        }
    }

    private void cvEjecutar(int i) {
        switch (i) {
            case 47:
                entrar(this::axInicio, this::axInicio);
                break;
            case 43:
                entrar(this::sqInicio, this::sqManual);
                break;
            case 44:
                entrar(this::rrInicio, this::rrManual);
                break;
            case 45:
                entrar(this::cfInicio, this::cfManual);
                break;
            case 46:
                menuReproducir();
                break;
            case 41:
                entrar(this::fdInicio, this::fdManual);
                break;
            case 42:
                menuListaVideos();
                break;
            case 38:
                entrar(this::dxInicio, this::dxManual);
                break;
            case 39:
                entrar(this::dvInicio, this::dvManual);
                break;
            case 40:
                entrar(this::hvInicio, this::hvManual);
                break;
            case 0:
                cvElegirArchivo(false);
                break;
            case 1:
                cvElegirArchivo(true);
                break;
            case 2:
                entrar(this::dsInicio, this::dsManual);
                break;
            case 3:
                entrar(this::grInicio, this::grManual);
                break;
            case 4:
                entrar(this::mzInicio, this::mzManual);
                break;
            case 5:
                entrar(this::eaInicio, this::eaManual);
                break;
            case 6:
                entrar(this::avInicio, this::avManual);
                break;
            case 7:
                entrar(this::vdInicio, this::vdManual);
                break;
            case 8:
                entrar(this::vzInicio, this::vzManual);
                break;
            case 9:
                entrar(this::trInicio, this::trManual);
                break;
            case 10:
                mostrarProyectos();
                break;
            case 11:
                mostrarClave(this::mostrarMenu, this::mostrarMenu);
                break;
            case 12:
                mostrarAsistente();
                break;
            case 13:
                mostrarCanales();
                break;
            case 14:
                buscarActualizaciones();
                break;
            case 15:
                mostrarAcerca();
                break;
            case 16:
                mostrarMenu();
                break;
            case 18:
                entrar(this::uvInicio, this::uvManual);
                break;
            case 19:
                entrar(this::gsInicio, this::gsManual);
                break;
            case 20:
                entrar(this::efInicio, this::efManual);
                break;
            case 21:
                entrar(this::rcInicio, this::rcManual);
                break;
            case 22:
                entrar(this::uaInicio, this::uaManual);
                break;
            case 23:
                entrar(this::vvInicio, this::vvManual);
                break;
            case 24:
                entrar(this::rvInicio, this::rvManual);
                break;
            case 25:
                entrar(this::svInicio, this::svManual);
                break;
            case 26:
                entrar(this::evInicio, this::evManual);
                break;
            case 27:
                menuListaAudios();
                break;
            case 28:
                entrar(this::ipInicio, this::ipManual);
                break;
            case 29:
                entrar(this::fvInicio, this::fvManual);
                break;
            case 30:
                entrar(this::amInicio, this::amManual);
                break;
            case 31:
                entrar(this::voInicio, this::voManual);
                break;
            case 32:
                entrar(this::vdInicio, this::vdManual);
                break;
            case 33:
                entrar(this::taInicio, this::taManual);
                break;
            case 34:
                entrar(this::tvInicio, this::tvManual);
                break;
            case 35:
                entrar(this::txInicio, this::txManual);
                break;
            case 36:
                entrar(this::sbInicio, this::sbManual);
                break;
            case 37:
                entrar(this::fpInicio, this::fpManual);
                break;
            default:
                pedirSalir();
                break;
        }
    }

    /** Abre el administrador de archivos del teléfono y, con lo elegido, ofrece qué hacer. */
    private void cvElegirArchivo(boolean video) {
        aviso(video ? "Abriendo los archivos del teléfono. Elige un video."
                : "Abriendo los archivos del teléfono. Elige un audio o un video.");
        elegirEnArchivos(video ? PEDIDO_VIDEO : PEDIDO_AUDIO_VIDEO, video ? "video/*" : "audio/*",
                false, uris -> ofrecerArchivo(uris.get(0)));
    }

    /** Mira si el archivo elegido trae imagen (es un video) y muestra lo que se puede hacer con él. */
    private void ofrecerArchivo(final Uri u) {
        final String nombre = nombreDe(u);
        final Video.Info[] info = new Video.Info[1];
        trabajar("Revisando el archivo elegido", "Estoy leyendo los datos de " + nombre + ".",
                (p, c) -> {
                    try {
                        info[0] = Video.info(this, u);
                    } catch (Exception e) {
                        info[0] = null;
                    }
                },
                () -> menuCompartido(u, nombre, info[0], false, true), this::mostrarMenu);
    }

    // =====================================================================
    // MIS EFECTOS: EFECTOS DE SONIDO PROPIOS EN MOMENTOS EXACTOS (versión 1.0)
    // =====================================================================

    private static final int PEDIDO_EFECTO_PROPIO = 11;
    private static final long EF_MAX_MARCOS = 60L * Audio.HZ; // cada efecto dura hasta 60 segundos

    /** Un efecto de la biblioteca puesto en un momento del audio. */
    private static final class Colocado {
        String efecto;
        double seg = 0;
        int vol = 100;
        double ini = 0; // versión 1.7: desde qué segundo del efecto suena (0, el principio)
        double dur = 0; // versión 1.7: cuántos segundos suenan (0, hasta el final del efecto)
    }

    private String efNombre;
    private File efPcm;
    private long efMarcos;
    private final ArrayList<Colocado> efColocados = new ArrayList<>();
    private String efNombreSalida = "Audio con efectos";
    private int efFormato = 0;

    private File efDir() {
        File d = new File(getFilesDir(), "efectos");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    /** Los efectos guardados en Mis efectos, en orden alfabético. */
    private File[] efLista() {
        File[] l = efDir().listFiles((dir, n) -> n.endsWith(".pcm"));
        if (l == null) return new File[0];
        Arrays.sort(l, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        return l;
    }

    private static String efNombreDe(File f) {
        String n = f.getName();
        return n.endsWith(".pcm") ? n.substring(0, n.length() - 4) : n;
    }

    private String[] efNombres() {
        File[] l = efLista();
        String[] r = new String[l.length];
        for (int i = 0; i < l.length; i++) r[i] = efNombreDe(l[i]);
        return r;
    }

    private static String efSegundos(double s) {
        int m = (int) (s / 60);
        double r = s - m * 60;
        return m + ":" + String.format(Locale.US, "%04.1f", r);
    }

    private void efReiniciar() {
        efDelTaller = false;
        efEsVideo = false;
        efPcm = null;
        efNombre = null;
        efMarcos = 0;
        efColocados.clear();
        efMarcas = null;
        stReiniciar();
        efNombreSalida = "Audio con efectos";
    }

    // ----- Audio base -----

    private void efBloqueAudio(final Runnable refrescar) {
        boolean hay = efPcm != null;
        if (hay) texto("Audio: " + efNombre + ". Dura " + duracion(efMarcos) + ".");
        else texto("Todavía no elegiste el audio.");
        boton(hay ? "Cambiar el audio" : "Elegir el audio", () ->
                elegirArchivo(PEDIDO_VOZ_EFECTO, "audio/*", false, uris ->
                        efCargar(uris.get(0), nombreDe(uris.get(0)), refrescar, refrescar)));
    }

    private void efCargar(final Uri u, final String nombre, final Runnable alTerminar,
            final Runnable atras) {
        final File pcm = cache("efectos_audio.pcm");
        prepararAudio(u, nombre, pcm, marcos -> {
            efEsVideo = false;
            efNombre = nombre;
            efPcm = pcm;
            efMarcos = marcos;
            efColocados.clear();
            efMarcas = null;
            stReiniciar();
            int punto = nombre.lastIndexOf('.');
            efNombreSalida = (punto > 0 ? nombre.substring(0, punto) : nombre) + " con efectos";
            alTerminar.run();
        }, atras);
    }

    // ----- Biblioteca: Mis efectos -----

    private void efBloqueBiblioteca(final Runnable refrescar) {
        final String[] nombres = efNombres();
        if (nombres.length == 0) {
            texto("Mis efectos está vacío. Agrega audios cortos, de hasta 60 segundos cada uno: un "
                    + "aplauso, una risa, una campanita. Se guardan dentro de la aplicación.");
        } else {
            texto("En Mis efectos tienes " + nombres.length
                    + (nombres.length == 1 ? " efecto." : " efectos.")
                    + " Toca uno para escucharlo o quitarlo.");
        }
        boton("Agregar efectos desde mi teléfono", () ->
                elegirArchivo(PEDIDO_EFECTO_PROPIO, "audio/*", true, uris ->
                        efAgregar(uris, refrescar)));
        boton("Importar efectos desde un archivo ZIP", () ->
                elegirArchivo(PEDIDO_IMPORTAR_EFECTOS, "*/*", false, uris ->
                        efImportarZip(uris.get(0), refrescar)));
        if (nombres.length > 0) {
            boton("Exportar mis efectos", () -> efExportarMis(refrescar));
        }
        for (final String n : nombres) {
            boton("Efecto: " + n, () -> efOpciones(n, refrescar));
        }
    }

    // ----- Importar efectos desde un ZIP (versión 2.5) -----

    private static final int PEDIDO_IMPORTAR_EFECTOS = 23;

    private void efImportarZip(final Uri zip, final Runnable refrescar) {
        final String nombreZip = nombreDe(zip);
        final File copia = cache("efectos_importar.zip");
        final File temporal = cache("efecto_importado.tmp");
        final ImportarEfectos.Resultado[] resultado = new ImportarEfectos.Resultado[1];
        trabajar("Importando efectos",
                "Estoy leyendo " + nombreZip + " y guardando sus audios en Mis efectos. Mantén la "
                        + "aplicación abierta.",
                (p, c) -> resultado[0] = ImportarEfectos.importar(this, zip, efDir(), copia, temporal,
                        EF_MAX_MARCOS, p, c),
                () -> {
                    refrescar.run();
                    ImportarEfectos.Resultado r = resultado[0];
                    String m;
                    if (r.guardados == 0 && r.largos.isEmpty() && r.fallas.isEmpty()) {
                        m = "No encontré audios en ese ZIP. Debe tener archivos como WAV, MP3 o M4A.";
                    } else {
                        m = "Importé " + r.guardados + (r.guardados == 1 ? " efecto." : " efectos.");
                    }
                    if (!r.largos.isEmpty()) {
                        m += " No importé por durar más de 60 segundos o pesar demasiado: "
                                + String.join(", ", r.largos) + ".";
                    }
                    if (!r.fallas.isEmpty()) {
                        m += " No pude leer: " + String.join(", ", r.fallas) + ".";
                    }
                    if (r.omitidos > 0) {
                        m += " Dejé " + r.omitidos + (r.omitidos == 1 ? " archivo" : " archivos")
                                + " que no eran de audio.";
                    }
                    if (r.truncado) {
                        m += " El ZIP tenía demasiados audios o pesaba demasiado, así que importé "
                                + "solo los primeros.";
                    }
                    aviso(m);
                    guia(m);
                },
                refrescar);
    }

    // ----- Exportar efectos (versión 2.4) -----

    private void efExportarMis(final Runnable regreso) {
        new AlertDialog.Builder(this)
                .setTitle("Exportar mis efectos")
                .setItems(new String[] {"Todos los efectos", "Elegir cuáles"}, (d, cual) -> {
                    if (cual == 0) efComprimir(Arrays.asList(efLista()), regreso);
                    else efElegirExportar(regreso);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void efElegirExportar(final Runnable regreso) {
        final File[] todos = efLista();
        final String[] nombres = efNombres();
        final boolean[] marcados = new boolean[todos.length];
        new AlertDialog.Builder(this)
                .setTitle("Marca los efectos que quieres exportar")
                .setMultiChoiceItems(nombres, marcados, (d, k, m) -> marcados[k] = m)
                .setPositiveButton("Exportar los marcados", (d, w) -> {
                    List<File> elegidos = new ArrayList<>();
                    for (int i = 0; i < todos.length; i++) {
                        if (marcados[i]) elegidos.add(todos[i]);
                    }
                    if (elegidos.isEmpty()) aviso("No marcaste ningún efecto.");
                    else efComprimir(elegidos, regreso);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void efComprimir(final List<File> efectos, final Runnable regreso) {
        final File zip = cache("efectos_exportados.zip");
        final File wav = cache("efecto_exportado.wav");
        final Uri[] resultado = new Uri[1];
        trabajar("Exportando tus efectos",
                "Estoy juntando los efectos en un archivo ZIP. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        zip.delete();
                        ExportarEfectos.comprimir(efectos, zip, wav, p, c);
                        resultado[0] = ExportarEfectos.guardar(this, zip,
                                "Mis efectos Cafe Tecnologico.zip");
                        p.porcentaje(100);
                    } finally {
                        zip.delete();
                    }
                },
                () -> efExportado(resultado[0], efectos.size(), regreso), regreso);
    }

    private void efExportado(final Uri uri, int cuantos, final Runnable regreso) {
        final String guardado = Audio.nombreGuardado(this, uri, "Mis efectos Cafe Tecnologico.zip");
        nuevaPantalla("Efectos exportados", regreso);
        String t = "Exporté " + cuantos + (cuantos == 1 ? " efecto" : " efectos") + " en el archivo "
                + guardado + ". Está en la carpeta Descargas, dentro de la carpeta " + Audio.CARPETA
                + ". Cada efecto va en WAV, con su mismo nombre. Para volver a ponerlos en Mis efectos, "
                + "usa Importar efectos desde un archivo ZIP.";
        texto(t);
        guia("Listo. " + t);
        boton("Compartir el archivo", () -> compartir(uri, "application/zip"));
        boton("Volver", regreso);
    }

    private void efAgregar(final List<Uri> uris, final Runnable refrescar) {
        final List<String> largos = new ArrayList<>();
        final List<String> fallas = new ArrayList<>();
        final int[] buenos = {0};
        trabajar("Guardando los efectos",
                "Estoy leyendo los audios para guardarlos en Mis efectos. Mantén la aplicación abierta.",
                (p, c) -> {
                    int k = 0;
                    for (Uri u : uris) {
                        if (c.si()) throw new Audio.Cancelacion();
                        String original = nombreDe(u);
                        int punto = original.lastIndexOf('.');
                        String base = nombreArchivo(punto > 0 ? original.substring(0, punto)
                                : original, "Efecto");
                        File destino = new File(efDir(), base + ".pcm");
                        int n = 2;
                        while (destino.exists()) destino = new File(efDir(), base + " " + (n++) + ".pcm");
                        try {
                            Audio.decodificar(this, u, destino, null, c);
                            if (destino.length() / Audio.BYTES_MARCO > EF_MAX_MARCOS) {
                                destino.delete();
                                largos.add(original);
                            } else {
                                buenos[0]++;
                            }
                        } catch (Audio.Cancelacion e) {
                            destino.delete();
                            throw e;
                        } catch (Exception e) {
                            destino.delete();
                            fallas.add(original);
                        }
                        k++;
                        p.porcentaje(k * 100 / uris.size());
                    }
                },
                () -> {
                    refrescar.run();
                    String m = "Guardé " + buenos[0] + (buenos[0] == 1 ? " efecto." : " efectos.");
                    if (!largos.isEmpty()) {
                        m += " No guardé por durar más de 60 segundos: " + String.join(", ", largos) + ".";
                    }
                    if (!fallas.isEmpty()) {
                        m += " No pude leer: " + String.join(", ", fallas) + ".";
                    }
                    aviso(m);
                    guia(m);
                },
                refrescar);
    }

    private void efOpciones(final String nombre, final Runnable regreso) {
        final File f = new File(efDir(), nombre + ".pcm");
        nuevaPantalla("Efecto: " + nombre, regreso);
        texto("Dura " + String.format(Locale.US, "%.1f", f.length() / (double) Audio.BYTES_MARCO
                / Audio.HZ).replace('.', ',') + " segundos.");
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar el efecto", () -> {
            try {
                final int id = pantallaId;
                reproducir(Audio.tramo(f, 0, 61), () -> {
                    if (id == pantallaId) estado.setText("Terminó el efecto.");
                });
                estado.setText("Escuchando el efecto.");
            } catch (Exception e) {
                estado.setText("No pude reproducir el efecto. " + textoError(e));
            }
        });
        boton("Quitar este efecto de Mis efectos", () -> new AlertDialog.Builder(this)
                .setTitle("¿Quitar el efecto " + nombre + "?")
                .setMessage("Se borra de Mis efectos. Los efectos ya colocados en un audio con este "
                        + "nombre se quitan también.")
                .setPositiveButton("Quitar", (d, w) -> {
                    f.delete();
                    for (int i = efColocados.size() - 1; i >= 0; i--) {
                        if (efColocados.get(i).efecto.equals(nombre)) efColocados.remove(i);
                    }
                    aviso("Efecto quitado.");
                    regreso.run();
                })
                .setNegativeButton("Cancelar", null)
                .show());
        boton("Volver", regreso);
    }

    // ----- Colocar efectos en el audio -----

    private static final class EfArreglos {
        File[] archivos;
        double[] segundos;
        int[] volumenes;
        double[] parteIni;
        double[] parteDur;
    }

    private EfArreglos efArreglos(List<Colocado> lista) {
        EfArreglos a = new EfArreglos();
        a.archivos = new File[lista.size()];
        a.segundos = new double[lista.size()];
        a.volumenes = new int[lista.size()];
        a.parteIni = new double[lista.size()];
        a.parteDur = new double[lista.size()];
        for (int i = 0; i < lista.size(); i++) {
            Colocado c = lista.get(i);
            a.archivos[i] = new File(efDir(), c.efecto + ".pcm");
            a.segundos[i] = c.seg;
            a.volumenes[i] = c.vol;
            a.parteIni[i] = c.ini;
            a.parteDur[i] = c.dur;
        }
        return a;
    }

    private void efBloqueColocar(final Runnable refrescar) {
        int n = efColocados.size();
        texto(n == 0 ? "Todavía no colocaste ningún efecto en el audio."
                : "Tienes " + n + (n == 1 ? " efecto colocado." : " efectos colocados.")
                + " Toca uno para cambiar el momento, el volumen o quitarlo.");
        boton("Colocar un efecto escuchando", () -> efEscuchar("Poner un efecto aquí", -1,
                p -> {
                    Colocado c = new Colocado();
                    c.efecto = efNombres().length > 0 ? efNombres()[0] : "";
                    c.seg = p;
                    efColocar(-1, refrescar, c);
                }, refrescar));
        boton("Colocar un efecto escribiendo el momento", () -> efColocar(-1, refrescar));
        if (!efEsVideo || evConSonido != null) {
            boton("Colocar efectos sin tapar la voz, buscando las pausas", () -> stPantalla(refrescar));
        }
        for (int i = 0; i < n; i++) {
            final int idx = i;
            Colocado c = efColocados.get(i);
            boton("Efecto " + (i + 1) + ": " + c.efecto + ", en " + efSegundos(c.seg) + ", volumen "
                    + c.vol + " por ciento" + efParteCorta(c), () -> efColocar(idx, refrescar));
        }
    }

    private Marcas efMarcas; // la posición de escucha para colocar efectos

    /** Una pantalla para escuchar el audio, o el sonido del video, y elegir un momento. */
    private void efEscuchar(String textoBoton, double desdeSeg,
            final Consumer<Double> elegido, final Runnable atras) {
        if (efNombres().length == 0) {
            aviso("Primero agrega efectos a Mis efectos.");
            return;
        }
        // Aunque el video se guarde solo con los efectos, para ubicarse se escucha su sonido.
        File pcm = efEsVideo && evConSonido != null ? evConSonido : efPcm;
        if (efEsVideo && evConSonido == null) {
            aviso("Este video no tiene sonido: escribe el momento.");
            return;
        }
        if (efMarcas == null || !efMarcas.pcm.equals(pcm)) {
            efMarcas = new Marcas(pcm, pcm.length() / Audio.BYTES_MARCO);
        }
        final Marcas m = efMarcas;
        if (desdeSeg >= 0) m.pos = Math.min(m.total, Math.round(desdeSeg * Audio.HZ));
        nuevaPantalla("Elegir el momento escuchando", atras);
        String t = "Escucha y, cuando llegues al punto donde quieres el efecto, toca " + textoBoton
                + ".";
        texto(t);
        guia(t);
        final SeekBar[] posicion = new SeekBar[1];
        bloqueReproductor(m, posicion, null);
        boton(textoBoton, () -> {
            long p = momentoActual(m);
            // En décimas, hacia abajo, para no pasar nunca del final.
            elegido.accept(Math.floor(p * 10.0 / Audio.HZ) / 10.0);
        });
        boton("Cancelar", atras);
    }

    private void efColocar(final int idx, final Runnable regreso) {
        efColocar(idx, regreso, null);
    }

    private void efColocar(final int idx, final Runnable regreso, final Colocado inicial) {
        final String[] nombres = efNombres();
        if (nombres.length == 0) {
            aviso("Primero agrega efectos a Mis efectos.");
            return;
        }
        final Colocado c = new Colocado();
        if (inicial != null) {
            c.efecto = inicial.efecto;
            c.seg = inicial.seg;
            c.vol = inicial.vol;
            c.ini = inicial.ini;
            c.dur = inicial.dur;
        } else if (idx >= 0) {
            Colocado o = efColocados.get(idx);
            c.efecto = o.efecto;
            c.seg = o.seg;
            c.vol = o.vol;
            c.ini = o.ini;
            c.dur = o.dur;
        } else {
            c.efecto = nombres[0];
        }
        nuevaPantalla(idx < 0 ? "Colocar un efecto" : "Cambiar un efecto colocado", regreso);
        texto("Elige el efecto, revisa el momento en que debe sonar y ajusta el volumen. El audio "
                + "dura " + formatoTiempo(efMarcos) + ".");
        final TextView etiqueta = texto("Efecto: " + c.efecto + ".");
        etiqueta.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        final TextView parte = texto(efParteLarga(c));
        parte.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Elegir otro efecto", () -> new AlertDialog.Builder(this)
                .setTitle("Elige el efecto")
                .setItems(nombres, (d, k) -> {
                    if (!nombres[k].equals(c.efecto)) {
                        c.ini = 0;
                        c.dur = 0;
                        parte.setText(efParteLarga(c));
                    }
                    c.efecto = nombres[k];
                    etiqueta.setText("Efecto: " + nombres[k] + ".");
                })
                .setNegativeButton("Cancelar", null)
                .show());
        boton("Usar solo una parte del efecto", () -> efElegirParte(c, () -> efColocar(idx, regreso, c)));
        boton("Usar el efecto completo", () -> {
            c.ini = 0;
            c.dur = 0;
            parte.setText(efParteLarga(c));
        });
        final EditText campo = campoNombre("Momento en que suena. Escribe minutos y segundos, por "
                + "ejemplo 0:12 o 1:05,5. También sirve solo segundos: 12,5", efSegundos(c.seg));
        boton("Elegir el momento escuchando", () -> {
            double antes = leerTiempo(campo.getText().toString());
            if (antes >= 0) c.seg = antes;
            efEscuchar("Usar este momento", Math.max(0, c.seg), p -> {
                c.seg = p;
                efColocar(idx, regreso, c);
            }, () -> efColocar(idx, regreso, c));
        });
        ajustador("Volumen del efecto", () -> c.vol, " por ciento", "Bajar el volumen",
                "Subir el volumen", () -> c.vol = Math.max(10, c.vol - 10),
                () -> c.vol = Math.min(200, c.vol + 10), null);
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        final Runnable leer = () -> {
            double s = leerTiempo(campo.getText().toString());
            if (s < 0 || s > efMarcos / (double) Audio.HZ) {
                estado.setText("No entendí el momento, o pasa del final del audio. Escríbelo como "
                        + "0:12 o 12,5, dentro de " + formatoTiempo(efMarcos) + ".");
                c.seg = -1;
            } else {
                c.seg = s;
            }
        };
        boton("Escuchar el efecto en ese momento", () -> {
            leer.run();
            if (c.seg < 0) return;
            List<Colocado> lista = new ArrayList<>(efColocados);
            if (idx >= 0) lista.set(idx, c);
            else lista.add(c);
            final EfArreglos a = efArreglos(lista);
            final int cual = idx >= 0 ? idx : lista.size() - 1;
            final File pcm = efPcm;
            final int id = pantallaId;
            detenerVista();
            estado.setText("Preparando la vista previa.");
            new Thread(() -> {
                short[] datos = null;
                String error = null;
                try {
                    datos = Audio.vistaPreviaEfectos(pcm, a.archivos, a.segundos, a.volumenes,
                            a.parteIni, a.parteDur, cual);
                } catch (Throwable e) {
                    error = textoError(e);
                }
                final short[] d = datos;
                final String falla = error;
                runOnUiThread(() -> {
                    if (id != pantallaId) return;
                    if (falla != null) {
                        estado.setText(falla);
                        return;
                    }
                    estado.setText("Escuchando el efecto en su lugar.");
                    reproducir(d, () -> {
                        if (id == pantallaId) estado.setText("Terminó la vista previa.");
                    });
                });
            }).start();
        });
        boton("Guardar este efecto colocado", () -> {
            leer.run();
            if (c.seg < 0) return;
            if (idx >= 0) efColocados.set(idx, c);
            else efColocados.add(c);
            Collections.sort(efColocados, (a, b) -> Double.compare(a.seg, b.seg));
            regreso.run();
        });
        if (idx >= 0) {
            boton("Quitar este efecto del audio", () -> {
                efColocados.remove(idx);
                regreso.run();
            });
        }
        boton("Cancelar", regreso);
    }

    // ----- Efectos sin tapar la voz (versión 2.0, sugerencia de Fernando, de Argentina) -----

    private static final int ST_POR_PAGINA = 15;
    private List<long[]> stPausas; // {inicio, fin} en marcos, o null si hay que buscarlas
    private File stPausasDe; // el audio en el que se buscaron
    private int stPagina = 0;
    private String stEfecto = "";
    private double stIni = 0; // parte del efecto elegida
    private double stDur = 0;
    private File stOriginal; // el audio antes de alargar pausas, o null si no se alargó ninguna
    private final ArrayList<long[]> stAlargadas = new ArrayList<>(); // {momento, largo}

    private void stReiniciar() {
        stPausas = null;
        stPausasDe = null;
        stPagina = 0;
        stOriginal = null;
        stAlargadas.clear();
    }

    /** Cuántos segundos suena el efecto elegido, o la parte elegida de él. */
    private double stDuracionEfecto() {
        File f = new File(efDir(), stEfecto + ".pcm");
        double total = f.length() / (double) Audio.BYTES_MARCO / Audio.HZ;
        double d = Math.max(0, total - stIni);
        return stDur > 0 ? Math.min(stDur, d) : d;
    }

    private static String stSegundos(double s) {
        return efDec(s) + (efDec(s).equals("1,0") ? " segundo" : " segundos");
    }

    /** El audio donde se buscan las pausas: en un video, su sonido, aunque se guarde sin él. */
    private File stAudio() {
        return efEsVideo && evConSonido != null ? evConSonido : efPcm;
    }

    private void stBuscar(final Runnable regreso) {
        final File pcm = stAudio();
        final List<long[]> halladas = new ArrayList<>();
        trabajar("Buscando las pausas de la voz",
                "Estoy escuchando tu audio para encontrar dónde la voz se calla.",
                (p, c) -> halladas.addAll(Pausas.buscar(pcm, c)),
                () -> {
                    stPausas = halladas;
                    stPausasDe = pcm;
                    stPagina = 0;
                    stPantalla(regreso);
                }, regreso);
    }

    /** La lista de pausas, para elegir en cuáles va un efecto. */
    private void stPantalla(final Runnable regreso) {
        final String[] nombres = efNombres();
        if (nombres.length == 0) {
            aviso("Primero agrega efectos a Mis efectos.");
            return;
        }
        if (stPausas == null || !stAudio().equals(stPausasDe)) {
            stBuscar(regreso);
            return;
        }
        if (!new File(efDir(), stEfecto + ".pcm").exists()) {
            stEfecto = nombres[0];
            stIni = 0;
            stDur = 0;
        }
        final Runnable aqui = () -> stPantalla(regreso);
        nuevaPantalla("Efectos sin tapar la voz", regreso);
        final double largo = stDuracionEfecto();
        texto("Efecto elegido: " + stEfecto + ", que suena " + stSegundos(largo)
                + (stIni > 0 || stDur > 0 ? ", solo una parte" : "") + ".");
        boton("Elegir otro efecto", () -> new AlertDialog.Builder(this)
                .setTitle("Elige el efecto")
                .setItems(nombres, (d, k) -> {
                    stEfecto = nombres[k];
                    stIni = 0;
                    stDur = 0;
                    aqui.run();
                })
                .setNegativeButton("Cancelar", null)
                .show());
        boton("Usar solo una parte del efecto", () -> {
            final Colocado c = new Colocado();
            c.efecto = stEfecto;
            c.ini = stIni;
            c.dur = stDur;
            efElegirParte(c, () -> {
                stIni = c.ini;
                stDur = c.dur;
                aqui.run();
            });
        });

        encabezado("Pausas de la voz");
        int n = stPausas.size();
        int caben = 0;
        for (long[] p : stPausas) {
            if (stCabe(p, largo)) caben++;
        }
        if (n == 0) {
            texto("No encontré pausas de al menos tres décimas de segundo. Puede que la voz sea "
                    + "continua o que el audio tenga música o ruido de fondo. Puedes colocar el "
                    + "efecto escuchando, o poner una pausa con la función Insertar pausas en un "
                    + "audio.");
        } else {
            texto("Encontré " + n + (n == 1 ? " pausa" : " pausas") + ". El efecto elegido cabe en "
                    + caben + ". Toca una pausa donde cabe para escuchar cómo queda y guardar el "
                    + "efecto. " + (efEsVideo ? "Si no cabe, puedo usar solo el principio del "
                    + "efecto, lo que dure la pausa: en un video no se alargan las pausas."
                    : "Si no cabe, puedo alargar esa pausa lo que falte."));
        }
        final int paginas = Math.max(1, (n + ST_POR_PAGINA - 1) / ST_POR_PAGINA);
        stPagina = entre(stPagina, 0, paginas - 1);
        for (int i = stPagina * ST_POR_PAGINA; i < Math.min(n, (stPagina + 1) * ST_POR_PAGINA); i++) {
            final long[] p = stPausas.get(i);
            final double ini = p[0] / (double) Audio.HZ;
            final double fin = p[1] / (double) Audio.HZ;
            String ya = "";
            int puesto = -1;
            for (int k = 0; k < efColocados.size(); k++) {
                Colocado c = efColocados.get(k);
                if (c.seg >= ini - 0.05 && c.seg < fin) {
                    puesto = k;
                    ya = ". Ya tiene el efecto " + c.efecto;
                }
            }
            final int ocupada = puesto;
            final boolean cabe = stCabe(p, largo);
            boton("Pausa " + (i + 1) + ", en " + textoMomento(p[0]) + ", dura " + stSegundos(fin - ini)
                    + (ocupada >= 0 ? ya : cabe ? ". Cabe" : efEsVideo ? ". No cabe, toca para usar solo una parte"
                            : ". No cabe, toca para alargarla"), () -> {
                        if (ocupada >= 0) {
                            efColocar(ocupada, aqui);
                        } else if (cabe) {
                            stColocar(p, aqui);
                        } else if (efEsVideo) {
                            stRecortarEfecto(p, aqui);
                        } else {
                            stAlargar(p, largo, regreso);
                        }
                    });
        }
        if (paginas > 1) {
            texto("Página " + (stPagina + 1) + " de " + paginas + ".");
            if (stPagina < paginas - 1) {
                boton("Ver las pausas siguientes", () -> {
                    stPagina++;
                    aqui.run();
                });
            }
            if (stPagina > 0) {
                boton("Ver las pausas anteriores", () -> {
                    stPagina--;
                    aqui.run();
                });
            }
        }
        if (stOriginal != null) {
            boton("Quitar las pausas que alargué", () -> {
                stDeshacer();
                aviso("El audio volvió a su duración original.");
                aqui.run();
            });
        }
        boton("Terminar y volver a los efectos colocados", regreso);
    }

    /** El efecto cabe si la pausa dura al menos lo mismo y sobra una décima de margen. */
    private boolean stCabe(long[] pausa, double largo) {
        return (pausa[1] - pausa[0]) / (double) Audio.HZ >= largo + 0.1;
    }

    private void stColocar(long[] pausa, Runnable regreso) {
        Colocado c = new Colocado();
        c.efecto = stEfecto;
        c.ini = stIni;
        c.dur = stDur;
        c.seg = pausa[0] / (double) Audio.HZ + 0.05;
        efColocar(-1, regreso, c);
    }

    /** En un video, si el efecto no cabe se usa solo su principio (versión 2.3). */
    private void stRecortarEfecto(long[] pausa, Runnable regreso) {
        double cabe = (pausa[1] - pausa[0]) / (double) Audio.HZ - 0.1;
        if (cabe < 0.2) {
            aviso("Esta pausa es demasiado corta.");
            return;
        }
        Colocado c = new Colocado();
        c.efecto = stEfecto;
        c.ini = stIni;
        c.dur = Math.floor(cabe * 10) / 10;
        c.seg = pausa[0] / (double) Audio.HZ + 0.05;
        efColocar(-1, regreso, c);
    }

    /** Pone silencio en medio de una pausa corta, hasta que quepa el efecto. */
    private void stAlargar(final long[] pausa, final double largo, final Runnable regreso) {
        final long falta = Math.round((largo + 0.15) * Audio.HZ) - (pausa[1] - pausa[0]);
        final Runnable aqui = () -> stPantalla(regreso);
        new AlertDialog.Builder(this)
                .setTitle("Alargar la pausa")
                .setMessage("Se agregan " + stSegundos(falta / (double) Audio.HZ) + " de silencio en "
                        + "esta pausa para que quepa el efecto. El audio quedará un poco más largo y "
                        + "tu archivo original no se cambia.")
                .setPositiveButton("Alargar", (d, w) -> {
                    final File pcm = efPcm;
                    final File nuevo = cache("efectos_pausa_" + (stAlargadas.size() % 2) + ".pcm");
                    final long momento = (pausa[0] + pausa[1]) / 2;
                    trabajar("Alargando la pausa", "Un momento.",
                            (p, c) -> Edicion.insertarSilencio(pcm, nuevo, momento, falta, p, c),
                            () -> {
                                if (stOriginal == null) stOriginal = pcm;
                                else if (!pcm.equals(stOriginal)) pcm.delete();
                                efPcm = nuevo;
                                efMarcos = nuevo.length() / Audio.BYTES_MARCO;
                                efMarcas = null;
                                stAlargadas.add(new long[] {momento, falta});
                                // Los efectos que iban después se corren lo mismo.
                                for (Colocado c : efColocados) {
                                    if (c.seg * Audio.HZ >= momento) c.seg += falta / (double) Audio.HZ;
                                }
                                for (long[] o : stPausas) {
                                    if (o == pausa) {
                                        o[1] += falta;
                                    } else if (o[0] >= momento) {
                                        o[0] += falta;
                                        o[1] += falta;
                                    }
                                }
                                stPausasDe = nuevo;
                                stColocar(pausa, aqui);
                            }, aqui);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /** Vuelve al audio sin las pausas alargadas y corre los efectos a su lugar. */
    private void stDeshacer() {
        for (int i = stAlargadas.size() - 1; i >= 0; i--) {
            double momento = stAlargadas.get(i)[0] / (double) Audio.HZ;
            double largo = stAlargadas.get(i)[1] / (double) Audio.HZ;
            for (Colocado c : efColocados) {
                if (c.seg >= momento + largo) c.seg -= largo;
                else if (c.seg > momento) c.seg = momento;
            }
        }
        if (!efPcm.equals(stOriginal)) efPcm.delete();
        efPcm = stOriginal;
        efMarcos = efPcm.length() / Audio.BYTES_MARCO;
        efMarcas = null;
        stReiniciar();
    }

    // ----- Usar solo una parte de un efecto (versión 1.7) -----

    private static String efDec(double v) {
        return String.format(new Locale("es"), "%.1f", v);
    }

    /** Al final del nombre de un efecto colocado: vacío si suena completo. */
    private static String efParteCorta(Colocado c) {
        if (c.ini <= 0 && c.dur <= 0) return "";
        return ", solo una parte: " + efParteLarga(c).replace("Parte del efecto: ", "")
                .replace("Suena la parte ", "");
    }

    /** Dice con palabras qué parte del efecto suena. */
    private static String efParteLarga(Colocado c) {
        if (c.ini <= 0 && c.dur <= 0) return "Parte del efecto: suena completo.";
        String desde = c.ini <= 0 ? "desde el principio del efecto"
                : "desde el segundo " + efDec(c.ini) + " del efecto";
        String dura = c.dur <= 0 ? "hasta el final del efecto"
                : "durante " + efDec(c.dur) + " segundos";
        return "Parte del efecto: suena " + desde + ", " + dura + ".";
    }

    /**
     * Una pantalla para escuchar el efecto y marcar con botones el inicio y el fin de la parte que
     * se quiere usar, con las marcas de la versión 1.4. Al terminar vuelve con alVolver.
     */
    private void efElegirParte(final Colocado c, final Runnable alVolver) {
        final File ef = new File(efDir(), c.efecto + ".pcm");
        if (!ef.exists() || ef.length() < Audio.BYTES_MARCO) {
            aviso("No encontré ese efecto en Mis efectos.");
            return;
        }
        final long total = ef.length() / Audio.BYTES_MARCO;
        final Marcas m = new Marcas(ef, total);
        if (c.ini > 0) m.ini = Math.min(total - 1, Math.round(c.ini * Audio.HZ));
        if (c.dur > 0) m.fin = Math.min(total, m.desde() + Math.round(c.dur * Audio.HZ));
        nuevaPantalla("Usar solo una parte del efecto " + c.efecto, alVolver);
        String t = "Escucha el efecto, que dura " + textoMomento(total) + ". Cuando llegues a donde "
                + "quieres que empiece, toca Marcar inicio aquí, y donde quieres que termine, "
                + "Marcar fin aquí. Después toca Usar esta parte. Sin marca de inicio empieza desde "
                + "el principio, y sin marca de fin sigue hasta el final.";
        texto(t);
        guia(t);
        bloqueMarcas(m);
        encabezado("Usar la parte marcada");
        boton("Usar esta parte", () -> {
            detenerEscucha();
            double ini = Math.round(m.desde() * 10.0 / Audio.HZ) / 10.0;
            double fin = Math.round(m.hasta() * 10.0 / Audio.HZ) / 10.0;
            if (fin - ini < 0.1) {
                aviso("La parte es demasiado corta. Marca al menos una décima de segundo.");
                return;
            }
            boolean completo = ini <= 0 && m.fin < 0;
            c.ini = completo ? 0 : ini;
            c.dur = (completo || m.fin < 0) ? 0 : Math.round((fin - ini) * 10.0) / 10.0;
            alVolver.run();
        });
        boton("Cancelar", alVolver);
    }

    // ----- Guardar -----

    private void efBloqueExportar(final Runnable volverAqui) {
        if (efColocados.isEmpty()) {
            texto("Coloca al menos un efecto para poder guardar el audio.");
            return;
        }
        texto("Se guarda el audio completo con los " + efColocados.size()
                + (efColocados.size() == 1 ? " efecto" : " efectos")
                + " en sus momentos. Si un efecto se pasa del final, el audio se alarga.");
        final EditText nombre = campoNombre("Nombre del archivo", efNombreSalida);
        ciclo("Formato", Mp3.FORMATOS, () -> efFormato, v -> efFormato = v);
        boton("Guardar el audio con los efectos", () -> {
            efNombreSalida = nombre.getText().toString();
            efExportar(volverAqui);
        });
    }

    private void efExportar(final Runnable volverAqui) {
        final boolean mp3 = efFormato == 2;
        // Para MP3 primero se hace un WAV de trabajo y después se comprime.
        final boolean wav = efFormato == 1 || mp3;
        final String nombre = nombreArchivo(efNombreSalida, "Audio con efectos")
                + Mp3.extension(efFormato);
        final String mime = Mp3.mime(efFormato);
        final File tmp = cache(wav ? "efectos_salida.wav" : "efectos_salida.m4a");
        final File pcm = efPcm;
        final EfArreglos a = efArreglos(efColocados);
        final Uri[] resultado = new Uri[1];
        trabajar("Poniendo los efectos",
                "Estoy colocando los efectos en tu audio y guardándolo. Puede tardar un poco si es "
                        + "largo. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        tmp.delete();
                        Audio.exportarEfectos(pcm, a.archivos, a.segundos, a.volumenes, a.parteIni,
                                a.parteDur, wav, tmp, p, c);
                        resultado[0] = guardarAudio(tmp, nombre, mime, mp3, c);
                    } finally {
                        tmp.delete();
                    }
                },
                () -> efResultado(resultado[0], nombre, mime), volverAqui);
    }

    private void efResultado(final Uri uri, String nombre, final String mime) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        ultimaMezclaUri = uri;
        ultimaMezclaNombre = guardado;
        nuevaPantalla("Audio guardado", this::mostrarMenu);
        String t = "Tu audio se guardó en la carpeta Música, dentro de la carpeta " + Audio.CARPETA
                + ", con el nombre " + guardado + ".";
        texto(t);
        guia("Listo. " + t);
        boton("Reproducir el audio", () -> abrirArchivo(uri, mime));
        boton("Compartir el audio", () -> compartir(uri, mime));
        botonEliminar(uri, false);
        boton("Crear un video con este audio", () -> vdUsarAudioExistente(uri, guardado));
        boton("Ponerlo como audio de un video del teléfono", () ->
                avCargarAudio(uri, guardado, this::avDespuesDeAudio, this::mostrarMenu));
        boton("Cambiar los efectos de este audio", () ->
                empezar(this::efPasoColocar, this::efManual));
        boton("Volver al menú", this::mostrarMenu);
    }

    // ----- Pasos guiados -----

    private void efInicio() {
        if (efEsVideo) efReiniciar();
        nuevaPantalla("Efectos de sonido en un audio", this::mostrarMenu);
        String t = "Vamos a poner tus propios efectos de sonido, como un aplauso, una risa o una "
                + "campanita, en momentos exactos de un audio. Los efectos que subas se guardan en "
                + "Mis efectos y los puedes usar cuando quieras. Te guiaré paso a paso: el audio, "
                + "Mis efectos, colocar los efectos y guardar. Si quieres los efectos en un video, "
                + "usa Agregar efectos de sonido a un video, en el menú principal.";
        texto(t);
        guia(t);
        boton("Comenzar", this::efPasoAudio);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void efPasoAudio() {
        nuevaPantalla("Paso 1: el audio", this::efInicio);
        String t = "Elige el audio al que quieres agregar efectos. Puede ser MP3, M4A, WAV u otros "
                + "formatos.";
        texto(t);
        guia(t);
        efBloqueAudio(this::efPasoAudio);
        if (efPcm != null) boton("Siguiente: Mis efectos", this::efPasoBiblioteca);
        boton("Atrás", this::efInicio);
    }

    private void efPasoBiblioteca() {
        nuevaPantalla("Paso 2: Mis efectos", this::efPasoAudio);
        String t = "Aquí están tus efectos de sonido. Agrega los que quieras desde tu teléfono; cada "
                + "uno puede durar hasta 60 segundos.";
        texto(t);
        guia(t);
        efBloqueBiblioteca(this::efPasoBiblioteca);
        if (efLista().length > 0) boton("Siguiente: colocar los efectos", this::efPasoColocar);
        boton("Atrás", this::efPasoAudio);
    }

    private void efPasoColocar() {
        nuevaPantalla("Paso 3: colocar los efectos", this::efPasoBiblioteca);
        String t = "Coloca cada efecto escuchando: pausas donde lo quieres y lo pones ahí. Puedes "
                + "oír cómo queda antes de guardarlo.";
        texto(t);
        guia(t);
        efBloqueColocar(this::efPasoColocar);
        if (!efColocados.isEmpty()) boton("Siguiente: guardar", this::efPasoGuardar);
        boton("Atrás", this::efPasoBiblioteca);
    }

    private void efPasoGuardar() {
        nuevaPantalla("Paso 4: guardar", this::efPasoColocar);
        String t = "Último paso. Elige el nombre y el formato, y guarda el audio con los efectos.";
        texto(t);
        guia(t);
        efBloqueExportar(this::efPasoGuardar);
        boton("Atrás", this::efPasoColocar);
    }

    // ----- Modo manual -----

    private void efManual() {
        if (efEsVideo) efReiniciar();
        nuevaPantalla("Efectos de sonido, modo manual", this::mostrarMenu);
        texto("En modo manual tienes todas las opciones en esta pantalla, sin pasos guiados.");
        encabezado("Audio");
        efBloqueAudio(this::efManual);
        if (efPcm == null) {
            texto("Cuando elijas el audio, aparecerán los demás ajustes.");
            boton("Volver al menú", this::mostrarMenu);
            return;
        }
        encabezado("Mis efectos");
        efBloqueBiblioteca(this::efManual);
        encabezado("Efectos colocados");
        efBloqueColocar(this::efManual);
        encabezado("Guardar");
        efBloqueExportar(this::efManual);
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // UNIR VIDEOS DEL TELÉFONO (versión 1.0)
    // =====================================================================

    private final ArrayList<Unir.Clip> uvClips = new ArrayList<>();
    private String uvNombreSalida = "Videos unidos";

    private void uvReiniciar() {
        uvClips.clear();
        uvNombreSalida = "Videos unidos";
        uvTransicion = 0;
    }

    // ----- Transiciones entre los videos unidos (versión 2.2) -----

    private static final String[] UV_TRANSICIONES = {"Ninguna: corte directo, rápido y sin perder "
            + "calidad", "Fundido a negro", "Fundido a blanco"};
    private static final double[] UV_DURACIONES = {0.5, 1.0, 1.5};
    private static final String[] UV_NOMBRES_DUR = {"Medio segundo", "Un segundo",
        "Un segundo y medio"};
    private int uvTransicion = 0;
    private int uvTransDur = 1;
    private boolean uvSonido = false;
    private int uvSonidoTipo = 0;

    private boolean uvConAudio() {
        for (Unir.Clip c : uvClips) {
            if (c.conAudio) return true;
        }
        return false;
    }

    private void uvBloqueTransicion(final Runnable refrescar) {
        ciclo("Transición entre videos", UV_TRANSICIONES, () -> uvTransicion, v -> {
            uvTransicion = v;
            refrescar.run();
        });
        if (uvTransicion > 0) {
            ciclo("Cuánto dura la transición", UV_NOMBRES_DUR, () -> uvTransDur, v -> uvTransDur = v);
            texto("En cada unión la imagen se apaga y vuelve a aparecer; el sonido no se corta. Con "
                    + "transición hay que volver a comprimir el video completo, así que tarda bastante "
                    + "más.");
        }
        if (uvConAudio()) {
            casilla("Poner un sonido corto en cada cambio de video, para saber dónde está", uvSonido,
                    m -> {
                        uvSonido = m;
                        refrescar.run();
                    });
            if (uvSonido) {
                ciclo("Sonido", Audio.NOMBRES_TRANSICION, () -> uvSonidoTipo, v -> uvSonidoTipo = v);
                boton("Escuchar el sonido", () ->
                        reproducir(Audio.sonidoTransicion(uvSonidoTipo), () -> { }));
            }
        }
    }

    private double uvTotalSeg() {
        double t = 0;
        for (Unir.Clip c : uvClips) t += c.segundos();
        return t;
    }

    private String uvProblema() {
        String p = Unir.revisar(uvClips);
        if (p.isEmpty()) return "";
        return "Los videos tienen formatos distintos. " + p + " Se pueden unir igual: la aplicación "
                + "los convierte al tamaño del primero, con barras negras si hace falta. Tarda "
                + "bastante más.";
    }

    private void uvBloqueVideos(final Runnable refrescar) {
        int n = uvClips.size();
        if (n == 0) {
            texto("Todavía no elegiste videos. Elige dos o más; se unirán uno detrás de otro, sin "
                    + "volver a comprimirlos, así que es rápido y no pierden calidad.");
        } else {
            texto("Tienes " + n + (n == 1 ? " video" : " videos") + ", que duran juntos "
                    + Unir.texto(uvTotalSeg()) + ". Se unirán en este orden. Toca uno para moverlo o "
                    + "quitarlo.");
        }
        boton(n == 0 ? "Elegir videos" : "Agregar más videos", () ->
                elegirArchivo(PEDIDO_VIDEO, "video/*", true, uris -> uvAgregar(uris, refrescar)));
        boton("Agregar todos los videos de una carpeta", () ->
                elegirCarpeta(true, uris -> uvAgregar(uris, refrescar)));
        for (int i = 0; i < n; i++) {
            final int idx = i;
            Unir.Clip c = uvClips.get(i);
            boton("Video " + (i + 1) + " de " + n + ": " + c.nombre + ", dura "
                    + Unir.texto(c.segundos()), () -> uvOpciones(idx, refrescar));
        }
        String p = uvProblema();
        if (!p.isEmpty()) texto("Aviso: " + p);
    }

    private void uvAgregar(final List<Uri> uris, final Runnable refrescar) {
        final List<Unir.Clip> nuevos = new ArrayList<>();
        final List<String> fallas = new ArrayList<>();
        trabajar("Revisando los videos",
                "Estoy leyendo el formato de cada video. Mantén la aplicación abierta.",
                (p, c) -> {
                    int k = 0;
                    for (Uri u : uris) {
                        if (c.si()) throw new Audio.Cancelacion();
                        String nombre = nombreDe(u);
                        try {
                            nuevos.add(Unir.leer(this, u, nombre));
                        } catch (Exception e) {
                            fallas.add(textoError(e));
                        }
                        k++;
                        p.porcentaje(k * 100 / uris.size());
                    }
                },
                () -> {
                    uvClips.addAll(nuevos);
                    refrescar.run();
                    String m = "Agregué " + nuevos.size() + (nuevos.size() == 1 ? " video." : " videos.");
                    if (!fallas.isEmpty()) m += " " + String.join(" ", fallas);
                    aviso(m);
                    guia(m);
                },
                refrescar);
    }

    private void uvOpciones(final int idx, final Runnable regreso) {
        final Unir.Clip c = uvClips.get(idx);
        nuevaPantalla("Video " + (idx + 1) + " de " + uvClips.size(), regreso);
        texto("Archivo: " + c.nombre + ".");
        texto("Dura " + Unir.texto(c.segundos()) + ". Tamaño: " + c.ancho + " por " + c.alto
                + " píxeles. " + (c.conAudio ? "Tiene audio." : "No tiene audio."));
        if (idx > 0) {
            boton("Moverlo antes, al lugar " + idx, () -> {
                Collections.swap(uvClips, idx, idx - 1);
                uvOpciones(idx - 1, regreso);
            });
        }
        if (idx < uvClips.size() - 1) {
            boton("Moverlo después, al lugar " + (idx + 2), () -> {
                Collections.swap(uvClips, idx, idx + 1);
                uvOpciones(idx + 1, regreso);
            });
        }
        boton("Quitar este video de la lista", () -> {
            uvClips.remove(idx);
            regreso.run();
        });
        boton("Volver", regreso);
    }

    private void uvBloqueExportar(final Runnable volverAqui) {
        if (uvClips.size() < 2) {
            texto("Elige al menos dos videos para poder unirlos.");
            return;
        }
        String p = uvProblema();
        if (!p.isEmpty()) texto(p);
        texto("Se unirán " + uvClips.size() + " videos, que duran juntos " + Unir.texto(uvTotalSeg())
                + ". El video final ocupa casi lo mismo que todos los originales juntos, así que "
                + "revisa que tengas espacio en el teléfono.");
        uvBloqueTransicion(volverAqui);
        final EditText nombre = campoNombre("Nombre del video", uvNombreSalida);
        boton("Unir y guardar el video", () -> {
            uvNombreSalida = nombre.getText().toString();
            uvExportar(volverAqui);
        });
    }

    private void uvExportar(final Runnable volverAqui) {
        final List<Unir.Clip> lista = new ArrayList<>(uvClips);
        final String nombre = nombreArchivo(uvNombreSalida, "Videos unidos") + ".mp4";
        final File tmp = cache("unir_salida.mp4");
        final File pcm = cache("unir_sonido.pcm");
        final File conSonido = cache("unir_sonido_t.pcm");
        final File m4a = cache("unir_audio.m4a");
        final File imagen = cache("unir_imagen.mp4");
        final File fin = cache("unir_final.mp4");
        final int transicion = uvTransicion;
        final long medioUs = Math.round(UV_DURACIONES[uvTransDur] * 500000);
        final boolean sonido = uvSonido && uvConAudio();
        final int tipo = uvSonidoTipo;
        final boolean convertir = !Unir.revisar(lista).isEmpty();
        final boolean rapido = transicion == 0 && !sonido && !convertir;
        final Uri[] resultado = new Uri[1];
        trabajar("Uniendo los videos",
                rapido ? "Estoy copiando los videos uno detrás de otro. No se vuelven a comprimir, así "
                        + "que es rápido. Mantén la aplicación abierta."
                        : "Estoy uniendo los videos y preparando los cambios entre uno y otro. Mantén "
                        + "la aplicación abierta.",
                (p, c) -> {
                    try {
                        tmp.delete();
                        long[] uniones;
                        if (convertir) {
                            List<FotoEnVideo.Pieza> piezas = new ArrayList<>();
                            for (Unir.Clip k : lista) {
                                piezas.add(new FotoEnVideo.Pieza(k.uri, 0, Long.MAX_VALUE));
                            }
                            uniones = FotoEnVideo.unirConvirtiendo(this, piezas, 0, imagen, pcm, m4a,
                                    tmp, escalar(p, 0, transicion > 0 || sonido ? 15 : 90), c);
                        } else {
                            uniones = Unir.unir(this, lista, tmp, escalar(p, 0, rapido ? 90 : 15), c);
                        }
                        File listo = tmp;
                        if (!rapido) {
                            Uri unido = Uri.fromFile(tmp);
                            Video.Info info = Video.info(this, unido);
                            File picture = tmp;
                            if (transicion > 0) {
                                FotoEnVideo.fundir(this, unido, info, uniones, medioUs,
                                        transicion == 2, imagen, escalar(p, 15, 80), c);
                                picture = imagen;
                            }
                            File audio = null;
                            boolean copia = false;
                            if (info.audio) {
                                copia = !sonido && VideoEdicion.audioCopiable(this, unido);
                                if (!copia) {
                                    pcm.delete();
                                    Audio.decodificar(this, unido, pcm, escalar(p, 80, 87), c);
                                    File origen = pcm;
                                    if (sonido) {
                                        double[] momentos = new double[uniones.length];
                                        for (int i = 0; i < momentos.length; i++) {
                                            momentos[i] = uniones[i] / 1e6;
                                        }
                                        conSonido.delete();
                                        Audio.agregarTransiciones(pcm, conSonido, momentos, tipo, 80,
                                                escalar(p, 87, 90), c);
                                        origen = conSonido;
                                    }
                                    Audio.pcmAM4a(origen, m4a, escalar(p, 90, 95), c);
                                    audio = m4a;
                                }
                            }
                            FotoEnVideo.ponerSonido(this, picture, unido, audio, copia, info.giro,
                                    info.seg, fin, c);
                            listo = fin;
                        }
                        p.porcentaje(95);
                        resultado[0] = Audio.guardar(this, listo, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        tmp.delete();
                        pcm.delete();
                        conSonido.delete();
                        m4a.delete();
                        imagen.delete();
                        fin.delete();
                    }
                },
                () -> uvResultado(resultado[0], nombre), volverAqui);
    }

    private void uvResultado(final Uri uri, String nombre) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        nuevaPantalla("Video guardado", this::mostrarMenu);
        String t = "Tu video se guardó en la carpeta Películas, dentro de la carpeta " + Audio.CARPETA
                + ", con el nombre " + guardado + ".";
        texto(t);
        guia("Listo. " + t);
        boton("Ver el video", () -> abrirArchivo(uri, "video/mp4"));
        boton("Compartir el video", () -> compartir(uri, "video/mp4"));
        botonEliminar(uri, true);
        botonesDelVideo(uri, guardado);
        boton("Unir otros videos", () -> {
            uvReiniciar();
            empezar(this::uvPasoVideos, this::uvManual);
        });
        boton("Volver al menú", this::mostrarMenu);
    }

    private void uvInicio() {
        nuevaPantalla("Unir videos", this::mostrarMenu);
        String t = "Vamos a unir varios videos del teléfono en uno solo. Si todos tienen el mismo "
                + "formato se copian tal cual: es rápido y no pierden calidad. Si son distintos, la "
                + "aplicación los convierte al tamaño del primero, y eso tarda más. Te guiaré en dos "
                + "pasos: elegir los videos y guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::uvPasoVideos);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void uvPasoVideos() {
        nuevaPantalla("Paso 1: los videos", this::uvInicio);
        String t = "Elige los videos que quieres unir. Puedes marcar varios a la vez. Después puedes "
                + "cambiar el orden: toca un video y muévelo antes o después.";
        texto(t);
        guia(t);
        uvBloqueVideos(this::uvPasoVideos);
        if (uvClips.size() >= 2) {
            boton("Siguiente: guardar", this::uvPasoGuardar);
        }
        boton("Atrás", this::uvInicio);
    }

    private void uvPasoGuardar() {
        nuevaPantalla("Paso 2: guardar", this::uvPasoVideos);
        String t = "Último paso. Elige el nombre del video y únelos.";
        texto(t);
        guia(t);
        uvBloqueExportar(this::uvPasoGuardar);
        boton("Atrás", this::uvPasoVideos);
    }

    private void uvManual() {
        nuevaPantalla("Unir videos, modo manual", this::mostrarMenu);
        texto("En modo manual tienes todas las opciones en esta pantalla, sin pasos guiados.");
        encabezado("Videos");
        uvBloqueVideos(this::uvManual);
        encabezado("Guardar");
        uvBloqueExportar(this::uvManual);
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // UN AUDIO ANTES O DESPUÉS DE UN VIDEO (versión 2.14, sugerencia de Ángel Castillo)
    // =====================================================================

    private static final String[] AX_LUGARES = {"Antes de que empiece el video",
        "Después de que termine el video"};
    private static final String[] AX_IMAGENES = {"Una imagen quieta del propio video",
        "La pantalla en negro"};

    private Uri axVideo;
    private String axNombreVideo;
    private Video.Info axInfo;
    private String axNombreAudio;
    private long axMarcos; // 0 si todavía no hay audio
    private int axLugar = 0;
    private int axImagen = 0;

    private File axPcm() {
        return cache("extremo_audio.pcm");
    }

    private void axUsarVideo(Uri u, String nombre, Video.Info info) {
        axVideo = u;
        axNombreVideo = nombre;
        axInfo = info;
    }

    private void axInicio() {
        nuevaPantalla("Audio antes o después de un video", this::mostrarMenu);
        String t = "El audio suena solo, antes o después del video, sin mezclarse con su sonido. El "
                + "video se alarga lo que dure el audio y mientras tanto se ve una imagen quieta. Se "
                + "vuelve a comprimir, así que los videos largos tardan.";
        texto(t);
        guia(t);
        texto(axVideo == null ? "Video: todavía no lo elegiste." : "Video: " + axNombreVideo + ".");
        boton(axVideo == null ? "Elegir el video" : "Cambiar el video", () -> elegirVideo((u, i) -> {
            axUsarVideo(u, nombreDe(u), i);
            axInicio();
        }, this::axInicio));
        final boolean hayAudio = axMarcos > 0 && axPcm().exists();
        texto(!hayAudio ? "Audio: todavía no lo elegiste."
                : "Audio: " + axNombreAudio + ", dura " + duracion(axMarcos) + ".");
        boton(hayAudio ? "Cambiar el audio" : "Elegir el audio", () ->
                elegirArchivo(PEDIDO_AUDIO_NUEVO, "audio/*", false, uris -> {
                    final Uri u = uris.get(0);
                    final String nombre = nombreDe(u);
                    axMarcos = 0;
                    prepararAudio(u, nombre, axPcm(), marcos -> {
                        axNombreAudio = nombre;
                        axMarcos = marcos;
                        axInicio();
                    }, this::axInicio);
                }));
        if (axVideo == null || !hayAudio) {
            boton("Volver al menú", this::mostrarMenu);
            return;
        }
        ciclo("Dónde va el audio", AX_LUGARES, () -> axLugar, v -> axLugar = v);
        ciclo("Qué se ve mientras suena", AX_IMAGENES, () -> axImagen, v -> axImagen = v);
        final EditText nombre = campoNombre("Nombre del video",
                sinExtension(axNombreVideo) + " con audio");
        boton("Crear y guardar el video", () ->
                axExportar(nombreArchivo(nombre.getText().toString(), "Video con audio") + ".mp4"));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void axExportar(final String nombre) {
        final Uri video = axVideo;
        final Video.Info info = axInfo;
        final File nuevo = axPcm();
        final boolean antes = axLugar == 0;
        final boolean negro = axImagen == 1;
        final long extraUs = Math.round(axMarcos * 1000000.0 / Audio.HZ);
        final File imagen = cache("extremo_imagen.mp4");
        final File delVideo = cache("extremo_video.pcm");
        final File junto = cache("extremo_junto.pcm");
        final File m4a = cache("extremo.m4a");
        final File fin = cache("extremo_final.mp4");
        final Uri[] resultado = new Uri[1];
        trabajar("Creando el video",
                "Estoy alargando el video y poniendo el audio. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        FotoEnVideo.alargar(this, video, info, antes, negro, extraUs, imagen,
                                escalar(p, 0, 70), c);
                        if (info.audio) {
                            delVideo.delete();
                            Audio.decodificar(this, video, delVideo, escalar(p, 70, 80), c);
                        }
                        FotoEnVideo.juntarEnExtremo(info.audio ? delVideo : null,
                                Math.round(info.seg * Audio.HZ), nuevo, antes, junto, c);
                        Audio.pcmAM4a(junto, m4a, escalar(p, 80, 92), c);
                        FotoEnVideo.ponerSonido(this, imagen, video, m4a, false, info.giro,
                                info.seg + extraUs / 1e6, fin, c);
                        resultado[0] = Audio.guardar(this, fin, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        imagen.delete();
                        delVideo.delete();
                        junto.delete();
                        m4a.delete();
                        fin.delete();
                    }
                },
                () -> axResultado(resultado[0], nombre), this::axInicio);
    }

    private void axResultado(final Uri uri, String nombre) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        nuevaPantalla("Video guardado", this::mostrarMenu);
        String t = "Tu video se guardó en la carpeta Películas, dentro de la carpeta " + Audio.CARPETA
                + ", con el nombre " + guardado + ".";
        texto(t);
        guia("Listo. " + t);
        boton("Ver el video", () -> abrirArchivo(uri, "video/mp4"));
        boton("Compartir el video", () -> compartir(uri, "video/mp4"));
        botonEliminar(uri, true);
        botonesDelVideo(uri, guardado);
        boton("Ponerle otro audio a este video", () -> conVideo(uri, info -> {
            axUsarVideo(uri, guardado, info);
            axMarcos = 0;
            axInicio();
        }));
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // PONER UN VIDEO DENTRO DE OTRO (versión 2.13, sugerencia de Val, de Venezuela)
    // =====================================================================

    private Uri icPrincipal;
    private Uri icClip;
    private String icNombre;
    private String icNombreClip;
    private Video.Info icInfo;
    private Marcas icMarcas; // null si el video principal no tiene sonido
    private long icMomentoMs = -1;

    private void icInicio() {
        nuevaPantalla("Poner un video dentro de otro", this::mostrarMenu);
        String t = "Elige un video principal, por ejemplo uno que creaste con imágenes, y otro para "
                + "ponerlo en el momento que quieras. Pueden tener formatos distintos: el resultado "
                + "usa el tamaño del principal. Se vuelve a comprimir, así que los videos largos "
                + "tardan.";
        texto(t);
        guia(t);
        texto(icPrincipal == null ? "Video principal: todavía no lo elegiste."
                : "Video principal: " + icNombre + ".");
        boton("Elegir el video principal", () -> elegirVideo((u, i) -> {
            icPrincipal = u;
            icInfo = i;
            icNombre = nombreDe(u);
            icMomentoMs = -1;
            icMarcas = null;
            if (!i.audio) {
                icInicio();
                return;
            }
            final File pcm = cache("intercalar_escucha.pcm");
            prepararAudio(u, icNombre, pcm, marcos -> {
                icMarcas = new Marcas(pcm, marcos);
                icInicio();
            }, this::icInicio);
        }, this::icInicio));
        texto(icClip == null ? "Video para poner dentro: todavía no lo elegiste."
                : "Video para poner dentro: " + icNombreClip + ".");
        boton("Elegir el video para poner dentro", () -> elegirVideo((u, i) -> {
            icClip = u;
            icNombreClip = nombreDe(u);
            icInicio();
        }, this::icInicio));
        if (icPrincipal != null && icClip != null) boton("Siguiente: elegir el momento",
                this::icPasoMomento);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void icPasoMomento() {
        nuevaPantalla("Elegir el momento", this::icInicio);
        String t = "¿En qué momento del video principal entra el otro video?";
        texto(t);
        guia(t);
        boton("Al principio", () -> {
            icMomentoMs = 0;
            icPasoGuardar();
        });
        boton("Al final", () -> {
            icMomentoMs = Math.round(icInfo.seg * 1000);
            icPasoGuardar();
        });
        if (icMarcas != null) {
            encabezado("En otro momento, escuchando");
            final SeekBar[] posicion = new SeekBar[1];
            bloqueReproductor(icMarcas, posicion, null);
            boton("Ponerlo en el momento donde voy", () -> {
                icMomentoMs = momentoActual(icMarcas) * 1000 / Audio.HZ;
                icPasoGuardar();
            });
        } else {
            encabezado("En otro momento");
            final EditText campo = campoNombre("Momento, como minutos y segundos, por ejemplo 1:05",
                    "");
            boton("Ponerlo en ese momento", () -> {
                double s = leerTiempo(campo.getText().toString());
                if (s < 0) {
                    aviso("No entendí el tiempo. Escríbelo como 1:05.");
                    return;
                }
                icMomentoMs = Math.round(Math.min(s, icInfo.seg) * 1000);
                icPasoGuardar();
            });
        }
        boton("Atrás", this::icInicio);
    }

    private void icPasoGuardar() {
        nuevaPantalla("Guardar el video", this::icPasoMomento);
        String t = icNombreClip + " entrará en " + rvTiempo(icMomentoMs) + " de " + icNombre + ".";
        texto(t);
        guia(t);
        final EditText nombre = campoNombre("Nombre del video",
                sinExtension(icNombre) + " con video dentro");
        boton("Crear y guardar el video", () ->
                icExportar(nombreArchivo(nombre.getText().toString(), "Video combinado") + ".mp4"));
        boton("Atrás", this::icPasoMomento);
    }

    private void icExportar(final String nombre) {
        final long corte = icMomentoMs * 1000;
        final long total = Math.round(icInfo.seg * 1000000);
        final List<FotoEnVideo.Pieza> piezas = new ArrayList<>();
        // Menos de dos décimas de un extremo cuenta como el extremo.
        final boolean alPrincipio = corte < 200000;
        final boolean alFinal = corte > total - 200000;
        if (!alPrincipio) {
            piezas.add(new FotoEnVideo.Pieza(icPrincipal, 0, alFinal ? Long.MAX_VALUE : corte));
        }
        piezas.add(new FotoEnVideo.Pieza(icClip, 0, Long.MAX_VALUE));
        if (!alFinal) {
            piezas.add(new FotoEnVideo.Pieza(icPrincipal, alPrincipio ? 0 : corte, Long.MAX_VALUE));
        }
        final int base = alPrincipio ? 1 : 0; // la pieza del video principal que da el tamaño
        final File imagen = cache("intercalar_imagen.mp4");
        final File pcm = cache("intercalar.pcm");
        final File m4a = cache("intercalar.m4a");
        final File fin = cache("intercalar_final.mp4");
        final Uri[] resultado = new Uri[1];
        trabajar("Creando el video", "Estoy juntando los videos. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        FotoEnVideo.unirConvirtiendo(this, piezas, base, imagen, pcm, m4a, fin,
                                escalar(p, 0, 95), c);
                        resultado[0] = Audio.guardar(this, fin, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        imagen.delete();
                        pcm.delete();
                        m4a.delete();
                        fin.delete();
                    }
                },
                () -> icResultado(resultado[0], nombre), this::icPasoGuardar);
    }

    private void icResultado(final Uri uri, String nombre) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        nuevaPantalla("Video guardado", this::mostrarMenu);
        String t = "Tu video se guardó en la carpeta Películas, dentro de la carpeta " + Audio.CARPETA
                + ", con el nombre " + guardado + ".";
        texto(t);
        guia("Listo. " + t);
        boton("Ver el video", () -> abrirArchivo(uri, "video/mp4"));
        boton("Compartir el video", () -> compartir(uri, "video/mp4"));
        botonEliminar(uri, true);
        botonesDelVideo(uri, guardado);
        boton("Poner otro video dentro de este", () ->
                conVideo(uri, info -> {
                    icPrincipal = uri;
                    icInfo = info;
                    icNombre = guardado;
                    icClip = null;
                    icMarcas = null;
                    if (!info.audio) {
                        icInicio();
                        return;
                    }
                    final File pcm = cache("intercalar_escucha.pcm");
                    prepararAudio(uri, guardado, pcm, marcos -> {
                        icMarcas = new Marcas(pcm, marcos);
                        icInicio();
                    }, this::icInicio);
                }));
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // CREAR UN EFECTO DE SONIDO CON ELEVENLABS (versión 1.0)
    // =====================================================================

    private static final String[] GS_INFLUENCIAS = {"Libre: más variedad",
        "Equilibrada", "Fiel: sigue la descripción al pie de la letra"};

    private String gsDescripcion = "";
    private int gsDuracion = 0; // posición en ElevenLabs.DURACIONES
    private int gsInfluencia = 0; // posición en ElevenLabs.INFLUENCIAS
    private boolean gsReescribir = true;
    private boolean gsAgregarMis = true; // versión 2.1: guardar también en Mis efectos
    private String gsNombreSalida = "Efecto de sonido";

    private String claveEl() {
        String c = prefs.getString("el_clave", "");
        return c == null ? "" : c.trim();
    }

    private void conClaveEl(Runnable siguiente, Runnable atras) {
        if (claveEl().isEmpty()) mostrarClaveEl(siguiente, atras);
        else siguiente.run();
    }

    private void gsBloqueClave(Runnable refrescar) {
        String c = claveEl();
        if (c.isEmpty()) {
            texto("Todavía no has puesto tu clave de ElevenLabs.");
        } else {
            texto("Clave de ElevenLabs guardada. Termina en " + c.substring(Math.max(0, c.length() - 4))
                    + ".");
        }
        boton(c.isEmpty() ? "Poner mi clave de ElevenLabs" : "Cambiar mi clave de ElevenLabs",
                () -> mostrarClaveEl(refrescar, refrescar));
    }

    private void mostrarClaveEl(final Runnable alGuardar, final Runnable atras) {
        nuevaPantalla("Clave de ElevenLabs", atras);
        String t = "Para crear efectos de sonido, la aplicación usa ElevenLabs con tu propia clave. "
                + "La clave se guarda solo en este teléfono y se envía únicamente a ElevenLabs. Se "
                + "crea gratis en tu cuenta de ElevenLabs, en el apartado de claves de API.";
        texto(t);
        guia(t);
        final String actual = claveEl();
        if (!actual.isEmpty()) {
            texto("Ya hay una clave guardada que termina en "
                    + actual.substring(Math.max(0, actual.length() - 4))
                    + ". Si escribes otra, reemplaza a la anterior.");
        }
        final EditText campo = campoNombre("Escribe o pega tu clave de ElevenLabs", "");
        campo.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Guardar la clave", () -> {
            String k = campo.getText().toString().trim();
            if (k.length() < 20 || k.contains(" ")) {
                estado.setText("La clave parece incompleta. Pégala completa, sin espacios.");
                return;
            }
            prefs.edit().putString("el_clave", k).apply();
            aviso("Clave guardada.");
            alGuardar.run();
        });
        if (!actual.isEmpty()) {
            boton("Borrar la clave guardada", () -> {
                prefs.edit().remove("el_clave").apply();
                mostrarClaveEl(alGuardar, atras);
            });
        }
        boton("Cómo conseguir una clave", () -> abrir(ElevenLabs.URL_CLAVE));
        boton("Volver", atras);
    }

    private String gsTextoAviso() {
        return "El efecto lo crea ElevenLabs con tu propia clave. Cada efecto gasta créditos de tu "
                + "plan de ElevenLabs. El plan gratuito tiene un límite de créditos al mes y no "
                + "permite uso comercial: si vas a publicar el sonido en un video con ingresos o en "
                + "un producto, revisa las condiciones de tu plan. La descripción se envía a "
                + "ElevenLabs y, si activas la opción de reescribirla, también a Gemini. El efecto "
                + "queda como un archivo MP3 en la carpeta Música; si quieres usarlo en un audio, "
                + "súbelo después en Mis efectos.";
    }

    private void gsBloqueDescripcion() {
        texto("Describe el sonido. Funciona mejor en inglés natural y concreto: di qué suena, el "
                + "material y el lugar. Por ejemplo: a single glass bottle breaking on a concrete "
                + "floor. Si escribes en español, Gemini puede reescribirlo en inglés como lo diría un "
                + "hablante nativo, no como una traducción palabra por palabra.");
        campoMultilinea("Describe el sonido que quieres", gsDescripcion, 400, s -> gsDescripcion = s);
        casilla("Si escribo en español, que Gemini la reescriba en inglés", gsReescribir,
                m -> gsReescribir = m);
    }

    private void gsBloqueAjustes() {
        final int[] d = ElevenLabs.DURACIONES;
        final String[] textos = new String[d.length];
        for (int i = 0; i < d.length; i++) {
            textos[i] = d[i] == 0 ? "Automática: ElevenLabs decide"
                    : d[i] + (d[i] == 1 ? " segundo" : " segundos");
        }
        ciclo("Duración del efecto", textos, () -> gsDuracion, v -> gsDuracion = v);
        ciclo("Cuánto sigue tu descripción", GS_INFLUENCIAS, () -> gsInfluencia, v -> gsInfluencia = v);
    }

    private void gsBloqueEjecutar(final Runnable volverAqui) {
        final EditText nombre = campoNombre("Nombre del archivo", gsNombreSalida);
        casilla("Agregar también el efecto a Mis efectos", gsAgregarMis, m -> gsAgregarMis = m);
        boton("Crear y guardar el efecto", () -> {
            gsNombreSalida = nombre.getText().toString();
            if (gsDescripcion.trim().isEmpty()) {
                aviso("Primero escribe la descripción del sonido.");
                return;
            }
            conClaveEl(() -> {
                if (gsReescribir) conClave(() -> gsGenerar(volverAqui), volverAqui);
                else gsGenerar(volverAqui);
            }, volverAqui);
        });
    }

    private void gsGenerar(final Runnable volverAqui) {
        final String claveEl = claveEl();
        final String claveG = claveGemini();
        final String descripcion = gsDescripcion.trim();
        final boolean reescribir = gsReescribir && !claveG.isEmpty();
        final double segundos = ElevenLabs.DURACIONES[gsDuracion];
        final double influencia = ElevenLabs.INFLUENCIAS[gsInfluencia];
        final String nombre = nombreArchivo(gsNombreSalida, "Efecto de sonido") + ".mp3";
        final File tmp = cache("efecto_eleven.mp3");
        final Uri[] resultado = new Uri[1];
        final String[] enviado = new String[1];
        final boolean aMis = gsAgregarMis;
        final String baseMis = nombreArchivo(gsNombreSalida, "Efecto de sonido");
        final boolean[] enMis = new boolean[1];
        trabajar("Creando el efecto de sonido",
                "Estoy pidiendo el efecto a ElevenLabs. Puede tardar unos segundos. Mantén la "
                        + "aplicación abierta.",
                (p, c) -> {
                    try {
                        String texto = descripcion;
                        if (reescribir) {
                            String[] modelos = Gemini.orden(claveG, true);
                            texto = Gemini.efectoEnIngles(claveG, modelos, descripcion, c);
                        }
                        enviado[0] = texto;
                        p.porcentaje(30);
                        tmp.delete();
                        ElevenLabs.generar(claveEl, texto, segundos, influencia, tmp, c);
                        p.porcentaje(85);
                        resultado[0] = Audio.guardar(this, tmp, nombre, "audio/mpeg", false);
                        if (aMis) {
                            p.porcentaje(92);
                            // Si falla, el MP3 ya quedó guardado; solo no entra en Mis efectos.
                            enMis[0] = efGuardarDesde(resultado[0], baseMis, c) != null;
                        }
                    } finally {
                        tmp.delete();
                    }
                },
                () -> gsResultado(resultado[0], nombre, enviado[0], enMis[0], baseMis), volverAqui);
    }

    /** Guarda un audio ya hecho en Mis efectos (hilo de fondo). Devuelve el nombre o null si no se pudo. */
    private String efGuardarDesde(Uri uri, String base, Audio.Cancelado c) throws Audio.Cancelacion {
        File destino = new File(efDir(), base + ".pcm");
        int n = 2;
        while (destino.exists()) destino = new File(efDir(), base + " " + (n++) + ".pcm");
        try {
            Audio.decodificar(this, uri, destino, null, c);
            if (destino.length() / Audio.BYTES_MARCO > EF_MAX_MARCOS) {
                destino.delete();
                return null;
            }
            return efNombreDe(destino);
        } catch (Audio.Cancelacion e) {
            destino.delete();
            throw e;
        } catch (Exception e) {
            destino.delete();
            return null;
        }
    }

    private void gsResultado(final Uri uri, String nombre, String enviado, final boolean enMis,
            final String baseMis) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        nuevaPantalla("Efecto guardado", this::mostrarMenu);
        String t = "Tu efecto se guardó en la carpeta Música, dentro de la carpeta " + Audio.CARPETA
                + ", con el nombre " + guardado + ".";
        texto(t);
        guia("Listo. " + t);
        if (enviado != null && !enviado.isEmpty()) {
            texto("Descripción que se envió a ElevenLabs: " + enviado);
        }
        if (enMis) {
            String m = "El efecto también está en Mis efectos, listo para colocarlo en un audio.";
            texto(m);
            guia(m);
        } else {
            texto("Todavía no está en Mis efectos.");
            boton("Agregar a Mis efectos", () -> trabajar("Guardando en Mis efectos",
                    "Estoy guardando el efecto en Mis efectos.",
                    (p, c) -> {
                        if (efGuardarDesde(uri, baseMis, c) == null) {
                            throw new IllegalStateException("No pude leer el efecto.");
                        }
                    },
                    () -> {
                        aviso("Listo, el efecto está en Mis efectos.");
                        gsResultado(uri, nombre, enviado, true, baseMis);
                    },
                    () -> gsResultado(uri, nombre, enviado, false, baseMis)));
        }
        boton("Escuchar el efecto", () -> abrirArchivo(uri, "audio/mpeg"));
        boton("Compartir el efecto", () -> compartir(uri, "audio/mpeg"));
        boton("Crear otro efecto", () -> empezar(this::gsPasoDescribir, this::gsManual));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void gsInicio() {
        nuevaPantalla("Crear un efecto de sonido", this::mostrarMenu);
        String t = "Vamos a crear un efecto de sonido describiéndolo con palabras, con ElevenLabs y "
                + "tu propia clave. Te guiaré paso a paso: el aviso y tu clave, la descripción, la "
                + "duración, y crear y guardar. El efecto queda como un archivo MP3.";
        texto(t);
        guia(t);
        boton("Comenzar", this::gsPasoClave);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void gsPasoClave() {
        nuevaPantalla("Paso 1: aviso y clave", this::gsInicio);
        String t = gsTextoAviso();
        texto(t);
        guia(t);
        gsBloqueClave(this::gsPasoClave);
        boton("Siguiente: describir el sonido", this::gsPasoDescribir);
        boton("Atrás", this::gsInicio);
    }

    private void gsPasoDescribir() {
        nuevaPantalla("Paso 2: describir el sonido", this::gsPasoClave);
        gsBloqueDescripcion();
        boton("Siguiente: duración", this::gsPasoAjustes);
        boton("Atrás", this::gsPasoClave);
    }

    private void gsPasoAjustes() {
        nuevaPantalla("Paso 3: duración", this::gsPasoDescribir);
        String t = "Elige cuánto dura el efecto, de 1 a 30 segundos, o deja que ElevenLabs decida "
                + "según tu descripción. También eliges si sigue tu descripción al pie de la letra "
                + "o con más variedad.";
        texto(t);
        guia(t);
        gsBloqueAjustes();
        boton("Siguiente: crear y guardar", this::gsPasoGenerar);
        boton("Atrás", this::gsPasoDescribir);
    }

    private void gsPasoGenerar() {
        nuevaPantalla("Paso 4: crear y guardar", this::gsPasoAjustes);
        String t = "Último paso. Elige el nombre del archivo y crea el efecto.";
        texto(t);
        guia(t);
        gsBloqueEjecutar(this::gsPasoGenerar);
        boton("Atrás", this::gsPasoAjustes);
    }

    private void gsManual() {
        nuevaPantalla("Efecto de sonido, modo manual", this::mostrarMenu);
        texto("En modo manual tienes todas las opciones en esta pantalla, sin pasos guiados.");
        encabezado("Aviso y clave");
        texto(gsTextoAviso());
        gsBloqueClave(this::gsManual);
        encabezado("Descripción");
        gsBloqueDescripcion();
        encabezado("Duración");
        gsBloqueAjustes();
        encabezado("Crear");
        gsBloqueEjecutar(this::gsManual);
        boton("Volver al menú", this::mostrarMenu);
    }

    // ---------- Licencias y créditos ----------

    private void mostrarLicencias() {
        nuevaPantalla("Licencias y créditos", this::mostrarAcerca);
        texto("Estudio Café Tecnológico es gratuito y de código abierto, con licencia MIT.");
        texto("Los efectos de sonido que se crean con la función Crear un efecto de sonido los "
                + "genera ElevenLabs, con la clave de cada persona. ElevenLabs es una marca de sus "
                + "dueños y esta aplicación no está afiliada a ElevenLabs.");
        texto("Las funciones de transcribir y describir imágenes usan Gemini, de Google, con la "
                + "clave de cada persona.");
        texto("Para cambiar el fondo de una foto se usa la separación de selfies de ML Kit, de "
                + "Google. La foto se procesa en el teléfono; la biblioteca puede enviar a Google "
                + "datos técnicos de funcionamiento, no la foto.");
        texto("La reducción de ruido usa la red neuronal RNNoise, de Xiph.Org, Mozilla y "
                + "Jean-Marc Valin, con licencia BSD de 3 cláusulas, pasada a Java. Copyright (c) "
                + "2017 Mozilla; 2007-2017 Jean-Marc Valin; 2005-2017 Xiph.Org Foundation; "
                + "2003-2004 Mark Borgerding. El texto completo de la licencia está en el archivo "
                + "RedRuido.java del código.");
        texto("El MP3 se crea con el codificador LAME (licencia LGPL) a través de la librería "
                + "TAndroidLame, de Naman Dwivedi (licencia GPL versión 3). Por esa librería, la "
                + "aplicación ya compilada se distribuye bajo las condiciones de la GPL versión 3; "
                + "el código propio de Estudio sigue disponible con licencia MIT.");
        texto("Las ideas y sugerencias son de la comunidad de Café Tecnológico.");
        boton("Sitio de ElevenLabs", () -> abrir(ElevenLabs.URL_SITIO));
        boton("Volver", this::mostrarAcerca);
    }

    // =====================================================================
    // PROYECTOS DE VIDEO
    // =====================================================================

    private void mostrarProyectos() {
        nuevaPantalla("Proyectos de video guardados", this::mostrarMenu);
        List<Proyectos.Item> lista = Proyectos.listar(this);
        if (lista.isEmpty()) {
            texto("Todavía no tienes proyectos guardados. Para guardar uno, prepara un video y usa "
                    + "el botón Guardar el proyecto, en el último paso.");
        } else {
            texto("Tienes " + lista.size() + (lista.size() == 1 ? " proyecto." : " proyectos.")
                    + " Toca uno para abrirlo o borrarlo.");
            DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT,
                    new Locale("es"));
            for (final Proyectos.Item it : lista) {
                boton(it.nombre + ". Guardado el " + df.format(new Date(it.fecha)) + ".",
                        () -> mostrarProyecto(it.nombre));
            }
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    private void mostrarProyecto(final String nombre) {
        nuevaPantalla("Proyecto " + nombre, this::mostrarProyectos);
        if (AUTOGUARDADO.equals(nombre)) {
            texto("Este es el guardado automático: la aplicación lo actualiza sola con tu último "
                    + "trabajo de video. Si guardas un proyecto con nombre, el automático no lo "
                    + "toca.");
        }
        texto("Abrir el proyecto recupera el audio, las imágenes, el orden, las duraciones, el zoom, "
                + "el sonido de transición, la transición visual, el filtro de color, la viñeta, el "
                + "destello, el texto de cada imagen con su fuente y sus colores, el formato y las "
                + "descripciones.");
        boton("Abrir este proyecto", () -> abrirProyecto(nombre));
        texto("O úsalo como plantilla: cambias las imágenes por otras y se conserva todo lo demás, "
                + "como el orden, las duraciones, el zoom, el texto con su estilo y las transiciones. "
                + "El proyecto original no se modifica.");
        boton("Usar como plantilla: cambiar las imágenes", () -> abrirProyecto(nombre, true));
        boton("Borrar este proyecto", () -> confirmarBorrarProyecto(nombre));
        boton("Volver a la lista", this::mostrarProyectos);
    }

    private void confirmarBorrarProyecto(final String nombre) {
        nuevaPantalla("¿Borrar el proyecto?", () -> mostrarProyecto(nombre));
        String t = "Vas a borrar el proyecto " + nombre + ". Tus imágenes y tu audio no se borran, "
                + "solo el proyecto.";
        texto(t);
        guia(t);
        boton("Sí, borrar el proyecto", () -> {
            Proyectos.borrar(this, nombre);
            if (nombre.equals(vdProyecto)) vdProyecto = "";
            aviso("Proyecto borrado.");
            mostrarProyectos();
        });
        boton("No, volver", () -> mostrarProyecto(nombre));
    }

    /** Todo lo que hace falta para volver a armar el video: lo que se guarda en un proyecto. */
    private JSONObject proyectoJson() throws Exception {
        JSONObject j = new JSONObject();
        j.put("version", 1);
        // La dirección del audio se guarda aunque se esté leyendo de nuevo en este momento.
        j.put("audioUri", vdAudioUri != null ? vdAudioUri.toString() : "");
        j.put("audioNombre", vdAudioNombre == null ? "" : vdAudioNombre);
        j.put("sinAudio", vdSinAudio);
        j.put("fragIni", vdAudioPcm != null && vdFrag.activo() ? vdFrag.ini / (double) Audio.HZ : 0);
        j.put("fragFin", vdAudioPcm != null && vdFrag.activo() ? vdFrag.fin / (double) Audio.HZ : 0);
        j.put("formato", vdFormato);
        j.put("encuadre", vdEncuadre);
        j.put("fondoFijo", vdFondoFijo != null ? vdFondoFijo.toString() : "");
        j.put("fondoFijoNombre", vdFondoFijoNombre == null ? "" : vdFondoFijoNombre);
        j.put("personal", vdPersonal);
        j.put("sync", vdSync);
        JSONArray cambios = new JSONArray();
        for (double c : new ArrayList<>(vdCambios)) cambios.put(c);
        j.put("cambios", cambios);
        j.put("trans", vdTrans);
        j.put("transTipo", vdTransTipo);
        j.put("transVol", vdTransVol);
        j.put("volAudio", vdVolPct);
        j.put("zoomGlobal", vdZoomGlobal);
        j.put("flash", vdFlash);
        j.put("transVis", vdTransVis);
        j.put("transVisDur", vdTransVisDur);
        j.put("ligero", vdLigero);
        j.put("ligeroAuto", vdLigeroAuto);
        j.put("filtro", vdFiltro);
        j.put("vineta", vdVineta);
        j.put("nombreSalida", vdNombreSalida);
        JSONArray a = new JSONArray();
        for (Video.Imagen im : new ArrayList<>(vdImagenes)) {
            JSONObject o = new JSONObject();
            o.put("uri", im.uri.toString());
            o.put("nombre", im.nombre);
            o.put("ancho", im.ancho);
            o.put("alto", im.alto);
            o.put("nitidez", im.nitidez);
            o.put("seg", im.seg);
            o.put("zoom", im.zoom);
            o.put("encuadre", im.encuadre);
            o.put("descripcion", im.descripcion == null ? "" : im.descripcion);
            o.put("rotulo", im.rotulo == null ? "" : im.rotulo);
            o.put("rotuloPos", im.rotuloPos);
            o.put("rotuloTam", im.rotuloTam);
            o.put("rotuloFondo", im.rotuloFondo);
            o.put("rotuloFuente", im.rotuloFuente);
            o.put("rotuloColor", im.rotuloColor);
            o.put("rotuloFondoColor", im.rotuloFondoColor);
            o.put("rotuloAnim", im.rotuloAnim);
            a.put(o);
        }
        j.put("imagenes", a);
        return j;
    }

    private void guardarProyecto(String deseado, TextView estado) {
        String nombre = Proyectos.limpio(deseado);
        if (nombre.isEmpty()) nombre = "Mi proyecto de video";
        // El nombre Autoguardado es del guardado automático: un proyecto con nombre no se mezcla.
        if (AUTOGUARDADO.equalsIgnoreCase(nombre)) nombre = AUTOGUARDADO + " manual";
        try {
            JSONObject j = proyectoJson();
            boolean existia = Proyectos.existe(this, nombre);
            Proyectos.guardar(this, nombre, j);
            vdProyecto = nombre;
            estado.setText((existia ? "Proyecto actualizado: " : "Proyecto guardado: ") + nombre + ".");
        } catch (Exception e) {
            estado.setText("No pude guardar el proyecto. " + textoError(e));
        }
    }

    /**
     * Guarda sola la copia de seguridad del trabajo de video. Se llama al cambiar de pantalla y al
     * salir de la aplicación, y solo escribe si algo cambió. Si falla, no molesta a nadie.
     */
    private void autoguardar() {
        if (vdImagenes.isEmpty()) return;
        try {
            JSONObject j = proyectoJson();
            String s = j.toString();
            if (s.equals(autoUltimo)) return;
            Proyectos.guardar(this, AUTOGUARDADO, j);
            autoUltimo = s;
        } catch (Throwable ignorada) {
            // la copia de seguridad es un extra: si no se puede, el trabajo sigue igual
        }
    }

    private String fechaAutoguardado() {
        for (Proyectos.Item it : Proyectos.listar(this)) {
            if (AUTOGUARDADO.equals(it.nombre)) {
                DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT,
                        new Locale("es"));
                return ". Guardado el " + df.format(new Date(it.fecha)) + ".";
            }
        }
        return "";
    }

    /** Si hay un guardado automático, ofrece recuperarlo. */
    private void botonRecuperar() {
        if (!Proyectos.existe(this, AUTOGUARDADO)) return;
        boton("Recuperar mi último trabajo de video, guardado automáticamente" + fechaAutoguardado(),
                () -> abrirProyecto(AUTOGUARDADO));
    }

    private boolean legible(Uri u) {
        try (java.io.InputStream in = getContentResolver().openInputStream(u)) {
            return in != null;
        } catch (Exception e) {
            return false;
        }
    }

    private static int entre(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private void abrirProyecto(final String nombre) {
        abrirProyecto(nombre, false);
    }

    /**
     * Abre un proyecto guardado. Como plantilla también se conservan las imágenes que ya no están
     * disponibles, para poder cambiarlas por otras, y el video nuevo no sobrescribe el proyecto.
     */
    private void abrirProyecto(final String nombre, final boolean comoPlantilla) {
        final int[] faltan = {0};
        try {
            JSONObject j = Proyectos.cargar(this, nombre);
            List<Video.Imagen> nuevas = new ArrayList<>();
            JSONArray a = j.getJSONArray("imagenes");
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                Uri u = Uri.parse(o.getString("uri"));
                if (!legible(u)) {
                    faltan[0]++;
                    if (!comoPlantilla) continue;
                }
                Video.Imagen im = new Video.Imagen();
                im.uri = u;
                im.nombre = o.optString("nombre", "imagen");
                im.ancho = o.optInt("ancho", 0);
                im.alto = o.optInt("alto", 0);
                im.nitidez = o.optDouble("nitidez", -1);
                im.seg = entre(o.optInt("seg", 0), 0, 3600);
                im.zoom = entre(o.optInt("zoom", 0), 0, Video.ZOOM_ULTIMO);
                im.encuadre = entre(o.optInt("encuadre", -1), -1, Video.NOMBRES_ENCUADRE.length - 1);
                im.descripcion = o.optString("descripcion", "");
                im.rotulo = o.optString("rotulo", "");
                im.rotuloPos = entre(o.optInt("rotuloPos", 2), 0, 2);
                im.rotuloTam = entre(o.optInt("rotuloTam", 1), 0, 2);
                im.rotuloFondo = o.optBoolean("rotuloFondo", true);
                im.rotuloFuente = entre(o.optInt("rotuloFuente", 0), 0, Video.NOMBRES_FUENTE.length - 1);
                im.rotuloColor = entre(o.optInt("rotuloColor", 0), 0, Video.COLORES_TEXTO.length - 1);
                im.rotuloFondoColor = entre(o.optInt("rotuloFondoColor", 0), 0,
                        Video.COLORES_FONDO.length - 1);
                im.rotuloAnim = entre(o.optInt("rotuloAnim", 0), 0,
                        Video.NOMBRES_ANIM_TEXTO.length - 1);
                nuevas.add(im);
            }
            vdImagenes.clear();
            vdImagenes.addAll(nuevas);
            vdFormato = entre(j.optInt("formato", 0), 0, Video.TAMANOS.length - 1);
            vdEncuadre = entre(j.optInt("encuadre", 1), 0, Video.NOMBRES_ENCUADRE.length - 1);
            // La foto de fondo fija (versión 2.9): si ya no se puede abrir, el proyecto sigue sin ella.
            vdFondoFijo = null;
            vdFondoFijoNombre = "";
            final String fondoTxt = j.optString("fondoFijo", "");
            if (!fondoTxt.isEmpty()) {
                Uri fu = Uri.parse(fondoTxt);
                if (legible(fu)) {
                    vdFondoFijo = fu;
                    vdFondoFijoNombre = j.optString("fondoFijoNombre", "foto de fondo");
                } else {
                    faltan[0]++;
                }
            }
            vdPersonal = j.optBoolean("personal", false);
            vdSync = j.optBoolean("sync", false);
            vdCambios.clear();
            JSONArray cambios = j.optJSONArray("cambios");
            if (cambios != null) {
                for (int i = 0; i < cambios.length(); i++) vdCambios.add(cambios.optDouble(i, 0));
            }
            if (vdSync) vdPersonal = false;
            vdTrans = j.optBoolean("trans", false);
            vdTransTipo = entre(j.optInt("transTipo", 0), 0, Audio.NOMBRES_TRANSICION.length - 1);
            vdTransVol = entre(j.optInt("transVol", 40), 10, 100);
            vdVolPct = entre(j.optInt("volAudio", 100), 10, 400);
            vdZoomGlobal = entre(j.optInt("zoomGlobal", 0), 0, 5);
            vdFlash = entre(j.optInt("flash", 0), 0, Video.NOMBRES_FLASH.length - 1);
            vdTransVis = entre(j.optInt("transVis", 0), 0,
                    Video.NOMBRES_TRANSICION_VISUAL.length - 1);
            vdTransVisDur = entre(j.optInt("transVisDur", 1), 0,
                    Video.NOMBRES_DURACION_TRANSICION.length - 1);
            vdLigero = entre(j.optInt("ligero", vdLigero), 0, Video.NOMBRES_LIGERO.length - 1);
            if (j.has("ligeroAuto")) {
                vdLigeroAuto = j.optBoolean("ligeroAuto", vdLigeroAuto);
            } else if (vdLigero > 0) {
                vdLigeroAuto = false; // un proyecto de la versión 0.8 con un modo ligero elegido
            }
            vdFiltro = entre(j.optInt("filtro", 0), 0, Video.NOMBRES_FILTRO.length - 1);
            vdVineta = entre(j.optInt("vineta", 0), 0, Video.NOMBRES_VINETA.length - 1);
            vdNombreSalida = comoPlantilla ? "Video con audio"
                    : j.optString("nombreSalida", "Video con audio");
            vdProyecto = (comoPlantilla || AUTOGUARDADO.equals(nombre)) ? "" : nombre;
            vdAudioPcm = null;
            vdSinAudio = j.optBoolean("sinAudio", false);
            final String audioTxt = j.optString("audioUri", "");
            final String audioNombre = j.optString("audioNombre", "audio");
            final double fragIni = j.optDouble("fragIni", 0);
            final double fragFin = j.optDouble("fragFin", 0);
            Uri audio = (vdSinAudio || audioTxt.isEmpty()) ? null : Uri.parse(audioTxt);
            if (audio != null && legible(audio)) {
                final Uri audioUri = audio;
                final File pcm = cache("video_audio.pcm");
                vdAudioUri = audioUri;
                prepararAudio(audioUri, audioNombre, pcm, marcos -> {
                    vdFijarAudio(audioNombre, pcm, marcos);
                    vdFragmentoDeProyecto(fragIni, fragFin,
                            () -> alAbrirProyecto(nombre, comoPlantilla, faltan[0], false));
                }, this::mostrarMenu);
            } else {
                vdAudioUri = null;
                alAbrirProyecto(nombre, comoPlantilla, faltan[0], !vdSinAudio);
            }
        } catch (Exception e) {
            aviso("No pude abrir el proyecto. " + textoError(e));
        }
    }

    private void alAbrirProyecto(String nombre, boolean comoPlantilla, int faltan, boolean sinAudio) {
        if (comoPlantilla) plantillaPantalla(nombre);
        else proyectoAbierto(nombre, faltan, sinAudio);
    }

    // ----- Plantillas: un proyecto guardado con otras imágenes -----
    // Idea de una persona de la comunidad que se identifica con una carita sonriente.

    private String resumenImagenPlantilla(int i, Video.Imagen im) {
        StringBuilder t = new StringBuilder("Imagen " + (i + 1) + " de " + vdImagenes.size() + ": "
                + im.nombre + ".");
        if (!legible(im.uri)) t.append(" Este archivo ya no está disponible: cámbiala por otra.");
        String r = im.rotulo == null ? "" : im.rotulo.trim();
        if (!r.isEmpty()) {
            if (r.length() > 60) r = r.substring(0, 60) + "...";
            t.append(" Texto: ").append(r).append(".");
        }
        t.append(Video.textoMovimiento(im.zoom));
        if (vdPersonal) {
            int s = vdSegDe(i);
            t.append(" Dura ").append(s).append(s == 1 ? " segundo." : " segundos.");
        } else if (vdSyncValida()) {
            t.append(" Empieza en ").append(vdMomento(i == 0 ? 0 : vdCambios.get(i - 1))).append(".");
        }
        t.append(" Toca para cambiarla por otra.");
        return t.toString();
    }

    private void plantillaPantalla(final String nombre) {
        nuevaPantalla("Plantilla " + nombre, () -> mostrarProyecto(nombre));
        final Runnable aqui = () -> plantillaPantalla(nombre);
        final int n = vdImagenes.size();
        int faltan = 0;
        for (Video.Imagen im : vdImagenes) {
            if (!legible(im.uri)) faltan++;
        }
        String t = "Plantilla " + nombre + ": " + n + (n == 1 ? " imagen." : " imágenes.")
                + " Cambia las imágenes por otras. Se conservan el audio, el orden, las duraciones, "
                + "el zoom, el texto con su estilo y su animación, los sonidos, las transiciones, "
                + "los filtros y el formato. La plantilla original no se modifica.";
        if (vdAudioPcm == null && !vdSinAudio) {
            t += " El audio de la plantilla ya no está disponible: lo elegirás en el siguiente paso.";
        }
        texto(t);
        guia(t);
        if (n == 0) {
            texto("Esta plantilla no tiene imágenes.");
            boton("Volver al proyecto", () -> mostrarProyecto(nombre));
            return;
        }
        boton("Cambiar todas las imágenes, en orden", () ->
                elegirOrigenImagenes(uris -> plantillaReemplazar(0, uris, aqui)));
        texto("O cambia una sola imagen. Si eliges varias, reemplazan también las que siguen.");
        for (int i = 0; i < n; i++) {
            final int idx = i;
            boton(resumenImagenPlantilla(i, vdImagenes.get(i)), () ->
                    elegirOrigenImagenes(uris -> plantillaReemplazar(idx, uris, aqui)));
        }
        if (faltan > 0) {
            texto("Todavía faltan " + faltan + (faltan == 1 ? " imagen" : " imágenes")
                    + " por cambiar: sus archivos ya no están disponibles. Cámbialas para continuar.");
        } else {
            boton("Seguir: revisar el video y crearlo", () ->
                    empezar(this::vdPasoAudio, this::vdManual));
        }
        boton("Volver al proyecto", () -> mostrarProyecto(nombre));
    }

    /** Cambia las imágenes de la plantilla a partir de la posición desde, y conserva sus ajustes. */
    private void plantillaReemplazar(final int desde, List<Uri> uris, final Runnable luego) {
        final int usar = Math.min(vdImagenes.size() - desde, uris.size());
        final int sobran = uris.size() - usar;
        if (usar <= 0) {
            luego.run();
            return;
        }
        final Video.Imagen[] nuevas = new Video.Imagen[usar];
        for (int k = 0; k < usar; k++) {
            Video.Imagen im = new Video.Imagen();
            im.uri = uris.get(k);
            im.nombre = nombreDe(im.uri);
            nuevas[k] = im;
        }
        trabajar("Revisando las imágenes",
                "Estoy comprobando el tamaño y el enfoque de cada imagen. Mantén la aplicación "
                        + "abierta.",
                (p, c) -> {
                    for (int k = 0; k < nuevas.length; k++) {
                        if (c.si()) throw new Audio.Cancelacion();
                        nuevas[k].uri = Copias.asegurar(this, nuevas[k].uri);
                        Video.analizar(this, nuevas[k]);
                        p.porcentaje((k + 1) * 100 / nuevas.length);
                    }
                },
                () -> {
                    for (int k = 0; k < usar; k++) {
                        Video.Imagen viejo = vdImagenes.get(desde + k);
                        Video.Imagen nueva = nuevas[k];
                        viejo.uri = nueva.uri;
                        viejo.nombre = nueva.nombre;
                        viejo.ancho = nueva.ancho;
                        viejo.alto = nueva.alto;
                        viejo.nitidez = nueva.nitidez;
                        viejo.descripcion = "";
                    }
                    luego.run();
                    String m = "Cambié " + usar + (usar == 1 ? " imagen." : " imágenes.");
                    if (sobran > 0) {
                        m += " Elegiste " + sobran + (sobran == 1 ? " imagen de más y no la usé"
                                : " imágenes de más y no las usé")
                                + ", porque la plantilla no tiene más lugares.";
                    }
                    aviso(m);
                    guia(m);
                },
                luego);
    }

    private void proyectoAbierto(String nombre, int imagenesFaltan, boolean sinAudio) {
        StringBuilder m = new StringBuilder(AUTOGUARDADO.equals(nombre)
                ? "Recuperé tu último trabajo de video." : "Proyecto " + nombre + " abierto.");
        if (sinAudio) m.append(" El audio ya no está disponible: elígelo otra vez.");
        if (imagenesFaltan > 0) {
            m.append(" ").append(imagenesFaltan)
                    .append(imagenesFaltan == 1 ? " imagen ya no está disponible y se quitó."
                            : " imágenes ya no están disponibles y se quitaron.");
        }
        final String mensaje = m.toString();
        if (!asistente()) {
            vdManual();
        } else if (sinAudio) {
            vdPasoAudio();
        } else if (vdImagenes.isEmpty()) {
            vdPasoImagenes();
        } else {
            vdPasoExportar();
        }
        aviso(mensaje);
        guia(mensaje);
    }

    // =====================================================================
    // VERSIÓN 1.2: INFORME DE ERRORES, TEMA Y OPTIMIZAR PARA MI TELÉFONO (en Más opciones)
    // =====================================================================

    private static final String[] NOMBRES_TEMA = {"Predeterminado", "Claro", "Oscuro"};

    private long espacioLibre() {
        try {
            return new StatFs(getFilesDir().getPath()).getAvailableBytes();
        } catch (Throwable e) {
            return -1;
        }
    }

    private boolean sinRestriccionDeBateria() {
        try {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            return pm.isIgnoringBatteryOptimizations(getPackageName());
        } catch (Throwable e) {
            return false;
        }
    }

    private static String gigas(double bytes) {
        return String.format(new Locale("es"), "%.1f", bytes / (1024.0 * 1024.0 * 1024.0));
    }

    /** Los datos del teléfono, una frase por línea. Sirven para la pantalla y para el informe. */
    private List<String> datosTelefono() {
        List<String> l = new ArrayList<>();
        l.add("Versión de la aplicación: " + versionName() + " (código " + versionCode() + ").");
        l.add("Teléfono: " + Build.MANUFACTURER + " " + Build.MODEL + ".");
        l.add("Android " + Build.VERSION.RELEASE + " (nivel " + Build.VERSION.SDK_INT + ").");
        long[] m = memoriaTelefono();
        if (m[0] > 0) {
            l.add("Memoria total: " + gigas(m[0] * 1048576.0) + " gigabytes. Libre ahora: " + m[1]
                    + " megabytes. Android le permite a la aplicación unos " + m[2] + " megabytes."
                    + (m[3] == 1 ? " Android lo marca como teléfono de poca memoria." : ""));
        } else {
            l.add("No pude medir la memoria del teléfono.");
        }
        long libre = espacioLibre();
        if (libre >= 0) l.add("Espacio libre para guardar: " + gigas(libre) + " gigabytes.");
        l.add(sinRestriccionDeBateria()
                ? "Batería: la aplicación no tiene restricciones."
                : "Batería: Android puede limitar la aplicación en segundo plano para ahorrar batería.");
        l.add("Modo de procesamiento de video: "
                + (vdLigeroAuto ? "automático, usa el modo " + MODOS_CORTOS[modoRecomendado()]
                : "manual, " + MODOS_CORTOS[Math.max(0, Math.min(2, vdLigero))]) + ".");
        l.add("Tema: " + NOMBRES_TEMA[entre(prefs.getInt("tema", 0), 0, 2)].toLowerCase(Locale.ROOT)
                + ". Asistente: " + (asistente() ? "activado" : "modo manual") + ".");
        return l;
    }

    private String datosTelefonoTexto() {
        StringBuilder sb = new StringBuilder();
        for (String s : datosTelefono()) sb.append(s).append('\n');
        return sb.toString().trim();
    }

    // ---------- Informe de errores (sugerencia de Alexis Daquiga) ----------

    private void mostrarInforme() {
        nuevaPantalla("Informe de errores", this::mostrarMenu);
        texto("La aplicación anota en tu teléfono qué pantallas abres, los errores que salen y por "
                + "qué se cerró la última vez, para poder encontrar fallos. No anota nombres de "
                + "archivos, textos, audios, imágenes ni tu clave de Gemini. Nada se envía solo: "
                + "tú revisas el informe y decides si lo mandas y a quién.");
        int n = Registro.lineas();
        int e = Registro.errores();
        texto(n == 0 ? "Todavía no hay nada anotado."
                : "Hay " + n + (n == 1 ? " línea anotada" : " líneas anotadas") + ", con " + e
                + (e == 1 ? " error." : " errores."));
        casilla("Anotar eventos y errores", Registro.activo(), Registro::activar);
        boton("Revisar el informe", this::mostrarVistaInforme);
        boton("Enviar el informe", () -> enviarInforme(Registro.informe(datosTelefonoTexto())));
        boton("Copiar el informe", () ->
                copiarTexto("Informe de Estudio Café Tecnológico",
                        Registro.informe(datosTelefonoTexto())));
        boton("Borrar lo anotado", () -> new AlertDialog.Builder(this)
                .setTitle("Borrar lo anotado")
                .setMessage("Se borran los eventos y errores anotados. ¿Continuar?")
                .setPositiveButton("Borrar", (d, w) -> {
                    Registro.borrar();
                    aviso("Se borró lo anotado.");
                    mostrarInforme();
                })
                .setNegativeButton("Cancelar", null)
                .show());
        boton("Volver al menú", this::mostrarMenu);
    }

    private void mostrarVistaInforme() {
        mostrarVistaInforme(this::mostrarInforme);
    }

    private void mostrarVistaInforme(final Runnable regreso) {
        nuevaPantalla("Revisar el informe", regreso);
        final String informe = Registro.informe(datosTelefonoTexto());
        texto("Esto es lo que se enviaría. Lo más reciente está primero. Cada anotación está por "
                + "separado, para que el lector de pantalla pueda recorrerlas una por una.");
        boton("Enviar el informe", () -> enviarInforme(informe));
        boton("Copiar el informe", () -> copiarTexto("Informe de Estudio Café Tecnológico", informe));
        boton("Volver", regreso);
        // Un solo texto muy largo no se alcanza a leer con TalkBack: se parte en anotaciones.
        int corte = informe.indexOf("EVENTOS Y ERRORES");
        int fin = informe.indexOf('\n', corte);
        texto(informe.substring(0, fin).trim());
        for (String entrada : informe.substring(fin + 1).split("\n(?! )")) {
            if (!entrada.trim().isEmpty()) texto(entrada);
        }
    }

    private void enviarInforme(String informe) {
        Registro.evento("Informe de errores enviado o compartido por la persona.");
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_SUBJECT, "Informe de Estudio Café Tecnológico " + versionName());
        i.putExtra(Intent.EXTRA_TEXT, informe);
        try {
            startActivity(Intent.createChooser(i, "Enviar el informe con"));
        } catch (ActivityNotFoundException e) {
            aviso("No encontré una aplicación para enviarlo. Puedes copiarlo y pegarlo donde quieras.");
        }
    }

    // ---------- Tema de la aplicación (sugerencia de Andrés, de Ecuador) ----------

    private void mostrarTema() {
        nuevaPantalla("Tema de la aplicación", this::mostrarMenu);
        final int actual = entre(prefs.getInt("tema", 0), 0, 2);
        texto("Elige cómo se ve la aplicación. Tema actual: " + NOMBRES_TEMA[actual].toLowerCase(Locale.ROOT)
                + ". Al cambiarlo, la aplicación vuelve a abrir su pantalla.");
        final String[] descripcion = {
            "Predeterminado: el aspecto de siempre de la aplicación",
            "Claro: fondo claro y letras oscuras",
            "Oscuro: fondo oscuro y letras claras"};
        for (int i = 0; i < descripcion.length; i++) {
            final int t = i;
            boton(descripcion[i] + (i == actual ? ". Elegido." : ""), () -> elegirTema(t));
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    private void elegirTema(final int tema) {
        if (tema == entre(prefs.getInt("tema", 0), 0, 2)) {
            aviso("Ese tema ya está elegido.");
            return;
        }
        if (ocupado()) {
            aviso("Hay un trabajo o una grabación en curso. Cuando termine, cambia el tema.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Cambiar el tema")
                .setMessage("Para aplicar el tema " + NOMBRES_TEMA[tema].toLowerCase(Locale.ROOT)
                        + " la aplicación vuelve a abrir su pantalla. Lo que tengas a medias sin "
                        + "guardar se pierde; el trabajo de video se puede recuperar desde el menú "
                        + "principal. ¿Continuar?")
                .setPositiveButton("Cambiar el tema", (d, w) -> {
                    Registro.evento("Tema elegido: " + NOMBRES_TEMA[tema]);
                    prefs.edit().putInt("tema", tema)
                            .putString("aviso_reinicio", "Tema " + NOMBRES_TEMA[tema].toLowerCase(Locale.ROOT)
                                    + " aplicado.").apply();
                    recreate();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // ---------- Optimizar para mi teléfono ----------

    private long bytesTemporales() {
        long total = 0;
        File[] l = getCacheDir().listFiles();
        if (l == null) return 0;
        for (File f : l) {
            String n = f.getName();
            if (n.endsWith(".pcm") || n.endsWith(".m4a") || n.endsWith(".wav") || n.endsWith(".mp4")
                    || n.endsWith(".aac")) {
                total += f.length();
            }
        }
        return total;
    }

    private void abrirAjustes(Intent principal) {
        try {
            startActivity(principal);
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", getPackageName(), null)));
            } catch (Exception e2) {
                aviso("No pude abrir los ajustes. Búscalos en Ajustes, Aplicaciones.");
            }
        }
    }

    private void mostrarOptimizar() {
        Registro.evento("Se abrió Optimizar para mi teléfono.");
        nuevaPantalla("Optimizar para mi teléfono", this::mostrarMenu);
        texto("Aquí ves cómo está tu teléfono y qué puedes hacer para que la aplicación no se "
                + "cierre ni se ponga lenta al crear videos y procesar audios.");

        encabezado("Cómo está tu teléfono");
        for (String s : datosTelefono()) texto(s);

        encabezado("Qué te recomiendo");
        long[] m = memoriaTelefono();
        int modo = modoRecomendado();
        if (m[0] <= 0) {
            texto("No pude medir la memoria de tu teléfono, así que el modo automático usa el modo normal.");
        } else if (modo == 2) {
            texto("Tu teléfono tiene poca memoria. Para crear videos usa el modo muy ligero (el "
                    + "automático ya lo elige), y haz videos cortos, con pocas imágenes y sin zoom "
                    + "ni filtros.");
        } else if (modo == 1) {
            texto("Tu teléfono tiene la memoria justa. Para crear videos conviene el modo ligero (el "
                    + "automático ya lo elige). Si aun así se cierra, prueba el muy ligero.");
        } else {
            texto("Tu teléfono tiene memoria suficiente: el modo normal da la mejor calidad.");
        }
        if (m[0] > 0 && m[1] < 600) {
            texto("Ahora mismo queda poca memoria libre. Cierra otras aplicaciones, sobre todo "
                    + "navegadores, juegos y redes sociales, antes de crear un video.");
        }
        long libre = espacioLibre();
        if (libre >= 0 && libre < 1536L * 1024 * 1024) {
            texto("Te queda poco espacio para guardar. Un video puede ocupar cientos de megabytes: "
                    + "borra archivos que no uses antes de crear uno.");
        }
        if (!sinRestriccionDeBateria()) {
            texto("Si la aplicación se cierra sola al salir de ella o con la pantalla apagada, "
                    + "quítale las restricciones de batería con el botón de más abajo.");
        }
        String fab = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER.toLowerCase(Locale.ROOT);
        if (fab.contains("xiaomi") || fab.contains("redmi") || fab.contains("poco")) {
            texto("En Xiaomi, Redmi y POCO el sistema cierra las aplicaciones en segundo plano con "
                    + "mucha facilidad. En Ajustes, Aplicaciones, Estudio Café Tecnológico, pon el "
                    + "ahorro de batería en Sin restricciones y activa el inicio automático. Además, "
                    + "en la pantalla de aplicaciones recientes puedes bloquear la aplicación para "
                    + "que no la cierre.");
        }

        encabezado("Modo de procesamiento de video");
        texto(textoMemoria());
        cicloModoProcesamiento();

        encabezado("Batería y ajustes");
        boton("Abrir los ajustes de batería", () -> abrirAjustes(
                new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)));
        boton("Abrir los ajustes de la aplicación", () -> abrirAjustes(
                new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", getPackageName(), null))));

        encabezado("Archivos temporales");
        final long temp = bytesTemporales();
        texto("Archivos temporales de trabajo: " + (temp >> 20) + " megabytes. La aplicación los "
                + "borra sola cada vez que se abre.");
        if (temp > 0) {
            boton("Liberarlos ahora", () -> new AlertDialog.Builder(this)
                    .setTitle("Liberar archivos temporales")
                    .setMessage("Para borrarlos, la aplicación vuelve a abrir su pantalla. Lo que "
                            + "tengas a medias sin guardar se pierde. ¿Continuar?")
                    .setPositiveButton("Liberar", (d, w) -> {
                        Registro.evento("Se liberaron los archivos temporales.");
                        prefs.edit().putString("aviso_reinicio", "Archivos temporales liberados.")
                                .apply();
                        recreate();
                    })
                    .setNegativeButton("Cancelar", null)
                    .show());
        }

        encabezado("Otros consejos");
        texto("Mantén la aplicación abierta mientras procesa un audio o un video: la pantalla se "
                + "queda encendida sola durante el trabajo.");
        texto("Si el teléfono se calienta, déjalo descansar unos minutos antes de seguir.");
        texto("Si algo falla, abre Informe de errores en Más opciones y envíalo para que se pueda "
                + "revisar.");
        boton("Copiar los datos de mi teléfono", () ->
                copiarTexto("Datos del teléfono", datosTelefonoTexto()));
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // ACTUALIZACIONES
    // =====================================================================

    private String versionName() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return pi.versionName;
        } catch (Exception e) {
            return "desconocida";
        }
    }

    private long versionCode() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return pi.getLongVersionCode();
        } catch (Exception e) {
            return 0;
        }
    }

    private void buscarActualizaciones() {
        nuevaPantalla("Buscar actualizaciones", this::mostrarMenu);
        texto("Buscando actualizaciones, un momento.");
        final int id = pantallaId;
        new Thread(() -> {
            // r[0] = error (o null), r[1] = versionCode, r[2] = versionName, r[3] = notas
            final String[] r = new String[4];
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(URL_VERSION).openConnection();
                c.setConnectTimeout(15000);
                c.setReadTimeout(15000);
                c.setInstanceFollowRedirects(true);
                int codigo = c.getResponseCode();
                if (codigo != 200) {
                    r[0] = "No pude consultar las actualizaciones (código " + codigo + "). "
                            + "Revisa tu conexión e inténtalo de nuevo.";
                } else {
                    BufferedReader br = new BufferedReader(
                            new InputStreamReader(c.getInputStream(), "UTF-8"));
                    StringBuilder sb = new StringBuilder();
                    String linea;
                    while ((linea = br.readLine()) != null) {
                        sb.append(linea).append('\n');
                    }
                    br.close();
                    JSONObject j = new JSONObject(sb.toString());
                    r[1] = String.valueOf(j.getLong("versionCode"));
                    r[2] = j.getString("versionName");
                    r[3] = j.optString("notas", "");
                }
                c.disconnect();
            } catch (Exception e) {
                r[0] = "No pude consultar las actualizaciones. "
                        + "Revisa tu conexión e inténtalo de nuevo.";
            }
            runOnUiThread(() -> {
                if (id != pantallaId) {
                    return; // la persona ya cambió de pantalla
                }
                mostrarResultadoActualizacion(r);
            });
        }).start();
    }

    /** Solo las novedades de la versión más nueva, una frase por elemento. */
    private static List<String> novedades(String notas) {
        List<String> l = new ArrayList<>();
        if (notas == null) return l;
        // Si las notas traen versiones anteriores, se cortan donde empieza la siguiente.
        String t = notas.trim().split("\\n\\s*\\n\\s*Versión \\d")[0];
        for (String linea : t.split("\\n|(?<=[.!?])\\s+(?=\\p{Lu})")) {
            if (!linea.trim().isEmpty()) l.add(linea.trim());
        }
        return l;
    }

    private void mostrarResultadoActualizacion(String[] r) {
        nuevaPantalla("Actualizaciones", this::mostrarMenu);
        if (r[0] != null) {
            texto(r[0]);
            boton("Intentar de nuevo", this::buscarActualizaciones);
        } else if (Long.parseLong(r[1]) > versionCode()) {
            // Versión 2.0 (sugerencia de Zuleika): primero el botón de descarga y después las
            // novedades de esa versión, frase por frase.
            texto("Hay una versión nueva: " + r[2] + ". La tuya es la " + versionName() + ".");
            Button descargar = boton("Descargar la versión " + r[2], () -> abrir(URL_APK));
            List<String> frases = novedades(r[3]);
            if (!frases.isEmpty()) {
                encabezado("Novedades de la versión " + r[2]);
                for (String frase : frases) texto(frase);
            }
            enfocarVista(descargar);
        } else {
            texto("Tu aplicación está al día. Versión " + versionName() + ".");
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // VERSIÓN 1.1: RECORTAR AUDIOS, UNIR AUDIOS Y CAMBIAR LA VELOCIDAD
    // =====================================================================

    private static final int PEDIDO_RECORTE = 13;
    private static final int PEDIDO_UNIR_AUDIOS = 14;
    private static final int PEDIDO_VELOCIDAD = 15;

    /** Reproduce unos segundos de un audio de trabajo y avisa en estado cómo va. */
    private void escucharPcm(final File pcm, final long desdeMarco, final int segundos,
            final TextView estado, final String escuchando, final String terminado) {
        detenerVista();
        if (tts != null) tts.stop();
        final int id = pantallaId;
        estado.setText("Preparando el audio para escucharlo.");
        new Thread(() -> {
            short[] datos = null;
            String error = null;
            try {
                datos = Audio.tramo(pcm, desdeMarco, segundos);
            } catch (Throwable e) {
                error = textoError(e);
            }
            final short[] d = datos;
            final String falla = error;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                if (falla != null) {
                    estado.setText(falla);
                    return;
                }
                estado.setText(escuchando);
                reproducir(d, () -> {
                    if (id != pantallaId) return;
                    estado.setText(terminado);
                });
            });
        }).start();
    }

    // =====================================================================
    // ESCUCHAR, PAUSAR Y MARCAR (versión 1.4, sugerencia de Guillermo, de Argentina)
    // =====================================================================

    /** La posición de escucha y las marcas puestas en un audio de trabajo. Todo en marcos. */
    private static final class Marcas {
        File pcm;
        long total;
        long pos = 0;
        long ini = -1; // -1: sin marca
        long fin = -1;

        Marcas(File pcm, long total) {
            this.pcm = pcm;
            this.total = total;
        }

        long desde() {
            return ini < 0 ? 0 : ini;
        }

        long hasta() {
            return fin < 0 ? total : fin;
        }
    }

    private final Reproductor reproductor = new Reproductor();
    private Marcas escuchando; // las marcas del audio que suena
    private boolean escuchaPrevia; // suena una comprobación: no mueve la posición

    private void detenerEscucha() {
        if (!reproductor.sonando()) return;
        long p = reproductor.parar();
        if (escuchando != null && !escuchaPrevia && p >= 0) escuchando.pos = p;
    }

    /** Un momento dicho con palabras, con décimas de segundo. */
    private static String textoMomento(long marcos) {
        long d = Math.round(marcos * 10.0 / Audio.HZ);
        long m = d / 600;
        long s = (d % 600) / 10;
        long x = d % 10;
        String t = m > 0 ? m + (m == 1 ? " minuto, " : " minutos, ") : "";
        return t + s + (x > 0 ? "," + x : "") + (s == 1 && x == 0 ? " segundo" : " segundos");
    }

    private void escuchar(final Marcas m, long desde, long hasta, final boolean previa,
            final TextView estado, final Runnable alLlegar) {
        detenerVista();
        if (tts != null) tts.stop();
        final int id = pantallaId;
        escuchando = m;
        escuchaPrevia = previa;
        // Mientras se escucha no se cambia ningún texto, para que el lector no hable encima.
        estado.setKeepScreenOn(true);
        try {
            reproductor.reproducir(m.pcm, desde, hasta, error -> {
                if (id != pantallaId) return;
                estado.setKeepScreenOn(false);
                if (error != null) {
                    estado.setText(error);
                    return;
                }
                if (!previa) m.pos = hasta;
                if (alLlegar != null) alLlegar.run();
            });
        } catch (Exception e) {
            estado.setText("No pude reproducirlo. " + textoError(e));
        }
    }

    /** Un lugar del audio que se mueve con una barra, de décima en décima de segundo. */
    private SeekBar barra(final String nombre, final long total, final LongSupplier valor,
            final LongConsumer cambiar) {
        final long paso = Audio.HZ / 10;
        texto(nombre);
        final SeekBar b = new SeekBar(this);
        b.setMax((int) Math.min(Integer.MAX_VALUE, total / paso));
        b.setContentDescription(nombre);
        ponerBarra(b, valor.getAsLong());
        b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar v, int p, boolean persona) {
                if (!persona) return;
                cambiar.accept(Math.min(total, p * paso));
                ponerBarra(b, valor.getAsLong());
            }

            @Override
            public void onStartTrackingTouch(SeekBar v) {
                // no hace falta
            }

            @Override
            public void onStopTrackingTouch(SeekBar v) {
                // no hace falta
            }
        });
        // Con el lector de pantalla cada gesto mueve un segundo, también en audios largos.
        b.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public boolean performAccessibilityAction(View v, int accion, Bundle datos) {
                int d = accion == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD ? 10
                        : accion == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD ? -10 : 0;
                if (d == 0) return super.performAccessibilityAction(v, accion, datos);
                int p = Math.max(0, Math.min(b.getMax(), b.getProgress() + d));
                cambiar.accept(Math.min(total, p * paso));
                ponerBarra(b, valor.getAsLong());
                return true;
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        contenido.addView(b, lp);
        return b;
    }

    private void ponerBarra(SeekBar b, long marcos) {
        b.setProgress((int) (marcos / (Audio.HZ / 10)));
        if (Build.VERSION.SDK_INT >= 30) b.setStateDescription(textoMomento(marcos));
    }

    /** Los botones para escuchar: reproducir o pausar, saltar y una barra de posición. */
    private TextView bloqueReproductor(final Marcas m, final SeekBar[] posicion,
            final Runnable alMover) {
        return bloqueReproductor(m, posicion, alMover, null);
    }

    /** Igual, y trasReproducir pone un botón extra justo después de Reproducir o pausar. */
    private TextView bloqueReproductor(final Marcas m, final SeekBar[] posicion,
            final Runnable alMover, final Consumer<TextView> trasReproducir) {
        final TextView estado = texto("Estás en " + textoMomento(m.pos) + ". El audio dura "
                + textoMomento(m.total) + ".");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        final Runnable alFinal = () -> {
            ponerBarra(posicion[0], m.pos);
            estado.setText("Llegaste al final del audio.");
        };
        boton("Reproducir o pausar", () -> {
            if (reproductor.sonando()) {
                detenerEscucha();
                ponerBarra(posicion[0], m.pos);
                estado.setText("En pausa en " + textoMomento(m.pos) + ".");
            } else {
                if (m.pos >= m.total) m.pos = 0;
                escuchar(m, m.pos, m.total, false, estado, alFinal);
            }
        });
        if (trasReproducir != null) trasReproducir.accept(estado);
        final String[] nombres = {"Retroceder 5 segundos", "Adelantar 5 segundos",
            "Retroceder 1 segundo", "Adelantar 1 segundo", "Volver al principio"};
        final int[] saltos = {-5, 5, -1, 1, 0};
        for (int k = 0; k < nombres.length; k++) {
            final int salto = saltos[k];
            boton(nombres[k], () -> {
                boolean sonaba = reproductor.sonando() && !escuchaPrevia;
                detenerEscucha();
                m.pos = salto == 0 ? 0
                        : Math.max(0, Math.min(m.total, m.pos + (long) salto * Audio.HZ));
                ponerBarra(posicion[0], m.pos);
                if (sonaba) escuchar(m, m.pos, m.total, false, estado, alFinal);
                else estado.setText("Estás en " + textoMomento(m.pos) + ".");
                if (alMover != null) alMover.run();
            });
        }
        posicion[0] = barra("Barra de posición", m.total, () -> m.pos, v -> {
            detenerEscucha();
            m.pos = v;
            estado.setText("Estás en " + textoMomento(v) + ".");
        });
        return estado;
    }

    /** Detiene la escucha, si la hay, y devuelve el momento en que va. */
    private long momentoActual(Marcas m) {
        long p = reproductor.sonando() ? reproductor.posicion() : m.pos;
        detenerEscucha();
        m.pos = Math.max(0, Math.min(m.total, p));
        return m.pos;
    }

    private static String textoMarcas(Marcas m) {
        String a = m.ini < 0 ? "Sin marca de inicio: la selección empieza al principio."
                : "Inicio marcado en " + textoMomento(m.ini) + ".";
        String b = m.fin < 0 ? "Sin marca de fin: la selección llega hasta el final."
                : "Fin marcado en " + textoMomento(m.fin) + ".";
        return a + " " + b + " La selección dura " + textoMomento(m.hasta() - m.desde()) + ".";
    }

    /** Pone una marca. Devuelve lo que hay que decirle a la persona. */
    private String marcar(Marcas m, boolean esInicio, long p) {
        long minimo = Audio.HZ / 10;
        if (esInicio) {
            m.ini = Math.max(0, Math.min(p, m.total - minimo));
            if (m.fin >= 0 && m.fin - m.ini < minimo) {
                m.fin = -1;
                return "Inicio marcado en " + textoMomento(m.ini) + ". Borré la marca de fin porque "
                        + "quedaba antes.";
            }
            return "Inicio marcado en " + textoMomento(m.ini) + ".";
        }
        if (p - m.desde() < minimo) {
            return "No puse la marca: el fin tiene que estar después del inicio.";
        }
        m.fin = Math.min(p, m.total);
        return "Fin marcado en " + textoMomento(m.fin) + ".";
    }

    /** Escuchar, marcar el inicio y el fin, ajustar las marcas y comprobar la selección. */
    private void bloqueMarcas(final Marcas m) {
        texto("Toca Reproducir o pausar y escucha. Cuando llegues al punto, toca Marcar inicio aquí "
                + "o Marcar fin aquí: el audio se detiene y queda la marca.");
        final SeekBar[] posicion = new SeekBar[1];
        final SeekBar[] barras = new SeekBar[2];
        final TextView[] resumen = new TextView[1];
        final TextView estado = bloqueReproductor(m, posicion, null);
        final Runnable refrescarMarcas = () -> {
            resumen[0].setText(textoMarcas(m));
            ponerBarra(barras[0], m.desde());
            ponerBarra(barras[1], m.hasta());
        };
        for (int k = 0; k < 2; k++) {
            final boolean esInicio = k == 0;
            boton(esInicio ? "Marcar inicio aquí" : "Marcar fin aquí", () -> {
                String r = marcar(m, esInicio, momentoActual(m));
                ponerBarra(posicion[0], m.pos);
                refrescarMarcas.run();
                estado.setText(r);
            });
        }

        encabezado("Marcas");
        resumen[0] = texto(textoMarcas(m));
        boton("Escuchar la selección", () -> escuchar(m, m.desde(), m.hasta(), true, estado,
                () -> estado.setText("Terminó la selección.")));
        for (int k = 0; k < 2; k++) {
            final boolean esInicio = k == 0;
            final String cual = esInicio ? "inicio" : "fin";
            barras[k] = barra("Barra de la marca de " + cual, m.total,
                    () -> esInicio ? m.desde() : m.hasta(), v -> {
                        detenerEscucha();
                        String r = marcar(m, esInicio, v);
                        resumen[0].setText(textoMarcas(m));
                        ponerBarra(barras[esInicio ? 1 : 0], esInicio ? m.hasta() : m.desde());
                        estado.setText(r);
                    });
            for (int j = 0; j < 2; j++) {
                final int signo = j == 0 ? -1 : 1;
                boton("Mover el " + cual + " medio segundo " + (j == 0 ? "atrás" : "adelante"), () -> {
                    detenerEscucha();
                    long actual = esInicio ? m.desde() : m.hasta();
                    String r = marcar(m, esInicio,
                            Math.max(0, Math.min(m.total, actual + signo * (long) Audio.HZ / 2)));
                    refrescarMarcas.run();
                    estado.setText(r);
                });
            }
            boton(esInicio ? "Escuchar 3 segundos desde el inicio"
                    : "Escuchar los 3 segundos antes del fin", () -> {
                long a = esInicio ? m.desde() : Math.max(m.desde(), m.hasta() - 3L * Audio.HZ);
                long b = esInicio ? Math.min(m.hasta(), m.desde() + 3L * Audio.HZ) : m.hasta();
                escuchar(m, a, b, true, estado, () -> estado.setText("Terminó la escucha."));
            });
            boton("Borrar la marca de " + cual, () -> {
                detenerEscucha();
                if (esInicio) m.ini = -1;
                else m.fin = -1;
                refrescarMarcas.run();
                estado.setText("Borré la marca de " + cual + ".");
            });
        }
    }

    /** Reproduce lo de antes y lo de después de un tramo, como quedaría al quitarlo. */
    private void escucharEmpalme(final File pcm, final long ini, final long fin,
            final TextView estado) {
        detenerVista();
        if (tts != null) tts.stop();
        final int id = pantallaId;
        new Thread(() -> {
            short[] datos = null;
            String error = null;
            try {
                datos = Edicion.vistaEmpalme(pcm, ini, fin, 5);
            } catch (Throwable e) {
                error = textoError(e);
            }
            final short[] d = datos;
            final String falla = error;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                if (falla != null) {
                    estado.setText(falla);
                    return;
                }
                reproducir(d, () -> {
                    if (id == pantallaId) estado.setText("Terminó el empalme.");
                });
            });
        }).start();
    }

    // =====================================================================
    // RECORTAR UN AUDIO POR TIEMPO
    // =====================================================================

    private String rcNombre;
    private File rcOrig; // el audio entero, tal como se leyó; no se cambia
    private long rcOrigMarcos;
    private File rcPcm; // el audio con el corte aplicado
    private long rcMarcos;
    private boolean rcAplicado = false;
    private int rcModo = 0; // 0 conservar solo un tramo, 1 quitar un tramo
    private int rcFormato = 0;
    private String rcNombreSalida = "Audio recortado";
    private final Frag rcFrag = new Frag();
    private Marcas rcMarcas;
    private boolean rcEscribir = false; // verdadero: escribir los tiempos en vez de marcarlos

    private void rcCargar(final Uri u, final String nombre, final Runnable alTerminar,
            final Runnable atras) {
        final File pcm = cache("recorte_orig.pcm");
        prepararAudio(u, nombre, pcm, marcos -> {
            rcNombre = nombre;
            rcOrig = pcm;
            rcOrigMarcos = marcos;
            rcPcm = pcm;
            rcMarcos = marcos;
            rcAplicado = false;
            rcModo = 0;
            rcFrag.nuevo(pcm, marcos);
            rcMarcas = new Marcas(pcm, marcos);
            rcEscribir = false;
            String base = sinExtension(nombre);
            rcNombreSalida = base.isEmpty() ? "Audio recortado" : base + " recortado";
            alTerminar.run();
        }, atras);
    }

    private void rcBloqueAudio(final Runnable refrescar) {
        boolean hay = rcOrig != null;
        if (hay) {
            texto("Audio: " + rcNombre + ". Dura " + duracion(rcOrigMarcos) + ".");
        } else {
            texto("Todavía no elegiste el audio.");
        }
        boton(hay ? "Cambiar el audio" : "Elegir el audio", () ->
                elegirArchivo(PEDIDO_RECORTE, "audio/*", false, uris ->
                        rcCargar(uris.get(0), nombreDe(uris.get(0)), refrescar, refrescar)));
    }

    private String rcTextoModo() {
        if (rcModo == 0) {
            return "Se conserva solo el tramo que marques, entre Desde y Hasta. Se quita lo que hay "
                    + "antes y lo que hay después. Si dejas Hasta vacío, se conserva hasta el final.";
        }
        return "Se quita el tramo que marques, entre Desde y Hasta, y se unen lo que había antes y "
                + "lo que había después. Sirve para quitar una tos, un error o una parte que "
                + "sobra en medio.";
    }

    private String rcEstado() {
        if (!rcAplicado) {
            return "Todavía no aplicaste ningún corte. El audio dura " + duracion(rcOrigMarcos) + ".";
        }
        return "Corte aplicado. El audio ahora dura " + duracion(rcMarcos) + ". El original dura "
                + duracion(rcOrigMarcos) + ".";
    }

    /**
     * Lee los dos cuadros de tiempo del recorte. Devuelve {inicio, fin} en marcos, o null si hay algo
     * mal, y en ese caso lo explica en estado. Acepta decimales, por ejemplo 0:12,5.
     */
    private long[] rcLeerTramo(String sDesde, String sHasta, TextView estado) {
        double total = rcOrigMarcos / (double) Audio.HZ;
        double desde = 0;
        if (sDesde != null && !sDesde.trim().isEmpty()) {
            desde = leerTiempo(sDesde);
            if (desde < 0) {
                estado.setText("No entendí el tiempo " + sDesde.trim() + ". Escríbelo como minutos y "
                        + "segundos, por ejemplo 1:05, o con decimales, por ejemplo 0:12,5.");
                return null;
            }
        }
        double hasta = total;
        if (sHasta != null && !sHasta.trim().isEmpty()) {
            hasta = leerTiempo(sHasta);
            if (hasta < 0) {
                estado.setText("No entendí el tiempo " + sHasta.trim() + ". Escríbelo como minutos y "
                        + "segundos, por ejemplo 1:35, o déjalo vacío para llegar al final.");
                return null;
            }
        }
        if (hasta > total) hasta = total;
        if (desde >= total) {
            estado.setText("El audio dura " + textoDuracion(Math.round(total)) + ", así que el tramo "
                    + "no puede empezar en " + sDesde.trim() + ".");
            return null;
        }
        if (hasta - desde < 0.05) {
            estado.setText("El tramo tiene que durar al menos una veinteava de segundo. Revisa que "
                    + "Hasta sea mayor que Desde.");
            return null;
        }
        return new long[] {Math.round(desde * Audio.HZ), Math.round(hasta * Audio.HZ)};
    }

    private void rcBloqueEscrito(final Runnable refrescar, final Runnable alAplicar) {
        final TextView explica = texto(rcTextoModo());
        ciclo("Qué hacer", new String[] {"Conservar solo un tramo", "Quitar un tramo"},
                () -> rcModo, v -> {
                    rcModo = v;
                    explica.setText(rcTextoModo());
                });
        texto("Escribe los tiempos en minutos y segundos, por ejemplo 1:05. Para más precisión usa "
                + "decimales: 0:12,5 son doce segundos y medio.");
        final TextView estado = texto(rcEstado());
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        final EditText desde = campoNombre("Desde (minutos:segundos, vacío para el principio)",
                rcFrag.textoIni);
        final EditText hasta = campoNombre("Hasta (minutos:segundos, vacío para el final)",
                rcFrag.textoFin);
        boton("Escuchar el tramo marcado", () -> {
            long[] r = rcLeerTramo(desde.getText().toString(), hasta.getText().toString(), estado);
            if (r != null) fragEscuchar(rcFrag, estado, r[0], r[1], false);
        });
        boton("Escuchar el final del tramo marcado", () -> {
            long[] r = rcLeerTramo(desde.getText().toString(), hasta.getText().toString(), estado);
            if (r != null) fragEscuchar(rcFrag, estado, r[0], r[1], true);
        });
        boton("Escuchar cómo queda el empalme si quito el tramo", () -> {
            final long[] r = rcLeerTramo(desde.getText().toString(), hasta.getText().toString(),
                    estado);
            if (r == null) return;
            detenerVista();
            if (tts != null) tts.stop();
            final int id = pantallaId;
            estado.setText("Preparando el empalme.");
            new Thread(() -> {
                short[] datos = null;
                String error = null;
                try {
                    datos = Edicion.vistaEmpalme(rcOrig, r[0], r[1], 5);
                } catch (Throwable e) {
                    error = textoError(e);
                }
                final short[] d = datos;
                final String falla = error;
                runOnUiThread(() -> {
                    if (id != pantallaId) return;
                    if (falla != null) {
                        estado.setText(falla);
                        return;
                    }
                    estado.setText("Escuchando hasta 5 segundos de antes del corte y hasta 5 de "
                            + "después, unidos.");
                    reproducir(d, () -> {
                        if (id != pantallaId) return;
                        estado.setText("Terminó el empalme. Si no suena bien, cambia los tiempos.");
                    });
                });
            }).start();
        });
        boton("Aplicar el corte", () -> {
            long[] r = rcLeerTramo(desde.getText().toString(), hasta.getText().toString(), estado);
            if (r == null) return;
            rcFrag.textoIni = desde.getText().toString();
            rcFrag.textoFin = hasta.getText().toString();
            rcAplicar(r[0], r[1], rcModo == 1, estado, alAplicar);
        });
    }

    /** Corta el audio entero: conserva el tramo [ini, fin) o, con quitar, lo elimina. */
    private void rcAplicar(final long ini, final long fin, final boolean quitar, TextView estado,
            final Runnable alAplicar) {
        if (ini <= 0 && fin >= rcOrigMarcos) {
            estado.setText(quitar ? "La selección es todo el audio: si la elimino no quedaría nada."
                    : "La selección es todo el audio. Pon primero una marca de inicio o de fin.");
            return;
        }
        final File destino = cache("recorte_res.pcm");
        trabajar(quitar ? "Quitando el tramo" : "Recortando el audio",
                "Estoy cortando el audio. Mantén la aplicación abierta.",
                (p, c) -> {
                    if (quitar) Edicion.quitarTramo(rcOrig, destino, ini, fin, p, c);
                    else Audio.recortarPcm(rcOrig, destino, ini, fin, p, c);
                },
                () -> {
                    rcPcm = destino;
                    rcMarcos = destino.length() / Audio.BYTES_MARCO;
                    rcAplicado = true;
                    alAplicar.run();
                    String m = (quitar ? "Listo. Eliminé la selección, de " : "Listo. Me quedé con la "
                            + "selección, de ") + textoMomento(ini) + " a " + textoMomento(fin)
                            + ". El audio ahora dura " + duracion(rcMarcos) + ".";
                    aviso(m);
                    guia(m);
                }, () -> empezar(this::rcPasoTramo, this::rcManual));
    }

    private void rcBloqueTramo(final Runnable refrescar, final Runnable alAplicar) {
        if (rcOrig == null) return;
        if (rcEscribir) {
            boton("Volver a marcar escuchando", () -> {
                rcEscribir = false;
                refrescar.run();
            });
            rcBloqueEscrito(refrescar, alAplicar);
        } else {
            final Marcas m = rcMarcas;
            bloqueMarcas(m);
            encabezado("Qué hacer con la selección");
            final TextView estado = texto(rcEstado());
            estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            boton("Escuchar cómo queda si elimino la selección", () ->
                    escucharEmpalme(rcOrig, m.desde(), m.hasta(), estado));
            boton("Quedarme con la selección, como audio aparte", () -> {
                detenerEscucha();
                rcAplicar(m.desde(), m.hasta(), false, estado, alAplicar);
            });
            boton("Eliminar la selección y unir lo que queda", () -> {
                detenerEscucha();
                rcAplicar(m.desde(), m.hasta(), true, estado, alAplicar);
            });
            boton("Prefiero escribir los tiempos", () -> {
                detenerEscucha();
                rcFrag.textoIni = m.ini < 0 ? "" : rvTiempo(m.ini * 1000 / Audio.HZ);
                rcFrag.textoFin = m.fin < 0 ? "" : rvTiempo(m.fin * 1000 / Audio.HZ);
                rcEscribir = true;
                refrescar.run();
            });
        }
        if (rcAplicado) {
            final TextView estado = texto("");
            estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            boton("Escuchar el principio del resultado", () ->
                    escucharPcm(rcPcm, 0, 20, estado, "Escuchando el principio del resultado.",
                            "Terminó. El resultado dura " + duracion(rcMarcos) + "."));
            boton("Escuchar el final del resultado", () ->
                    escucharPcm(rcPcm, Math.max(0, rcMarcos - 10L * Audio.HZ), 10, estado,
                            "Escuchando el final del resultado.",
                            "Terminó. El resultado dura " + duracion(rcMarcos) + "."));
            boton("Deshacer el corte y volver al audio entero", () -> {
                rcPcm = rcOrig;
                rcMarcos = rcOrigMarcos;
                rcAplicado = false;
                aviso("Volviste al audio entero.");
                refrescar.run();
            });
        }
    }

    private void rcBloqueGuardar(final Runnable volverAqui) {
        if (!rcAplicado) {
            texto("Primero aplica el corte, en el paso anterior o en la sección Tramo.");
            return;
        }
        texto("El audio recortado dura " + duracion(rcMarcos) + ".");
        final EditText nombre = campoNombre("Nombre del archivo", rcNombreSalida);
        ciclo("Formato", Mp3.FORMATOS, () -> rcFormato, v -> rcFormato = v);
        boton("Guardar el audio recortado", () -> {
            rcNombreSalida = nombre.getText().toString();
            rcExportar(volverAqui);
        });
    }

    private void rcExportar(final Runnable volverAqui) {
        final boolean mp3 = rcFormato == 2;
        // Para MP3 primero se hace un WAV de trabajo y después se comprime.
        final boolean wav = rcFormato == 1 || mp3;
        final String nombre = nombreArchivo(rcNombreSalida, "Audio recortado")
                + Mp3.extension(rcFormato);
        final String mime = Mp3.mime(rcFormato);
        final File tmp = cache(wav ? "recorte_salida.wav" : "recorte_salida.m4a");
        final File pcm = rcPcm;
        final Uri[] resultado = new Uri[1];
        trabajar("Guardando el audio recortado",
                "Estoy guardando tu audio. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        tmp.delete();
                        if (wav) Audio.pcmAWav(pcm, tmp, escalar(p, 0, 95), c);
                        else Audio.pcmAM4a(pcm, tmp, escalar(p, 0, 95), c);
                        resultado[0] = guardarAudio(tmp, nombre, mime, mp3, c);
                    } finally {
                        tmp.delete();
                    }
                },
                () -> rcResultado(resultado[0], nombre, mime), volverAqui);
    }

    private void rcResultado(final Uri uri, String nombre, final String mime) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        ultimaMezclaUri = uri;
        ultimaMezclaNombre = guardado;
        nuevaPantalla("Audio guardado", this::mostrarMenu);
        String t = "Tu audio se guardó en la carpeta Música, dentro de la carpeta " + Audio.CARPETA
                + ", con el nombre " + guardado + ".";
        texto(t);
        guia("Listo. " + t);
        boton("Reproducir el audio", () -> abrirArchivo(uri, mime));
        boton("Compartir el audio", () -> compartir(uri, mime));
        botonEliminar(uri, false);
        boton("Crear un video con este audio", () -> vdUsarAudioExistente(uri, guardado));
        boton("Hacer otro corte al mismo audio entero", () -> {
            rcPcm = rcOrig;
            rcMarcos = rcOrigMarcos;
            rcAplicado = false;
            empezar(this::rcPasoTramo, this::rcManual);
        });
        boton("Volver al menú", this::mostrarMenu);
    }

    private void rcInicio() {
        nuevaPantalla("Recortar un audio", this::mostrarMenu);
        String t = "Vamos a recortar un audio por tiempo. Puedes conservar solo un tramo, por ejemplo "
                + "el estribillo de una canción, o quitar un tramo, por ejemplo una tos en medio de "
                + "una grabación. No hace falta saber los tiempos: escuchas el audio y marcas con "
                + "un botón dónde empieza y dónde termina. Te guiaré en tres pasos: el audio, el "
                + "corte y guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::rcPasoAudio);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void rcPasoAudio() {
        nuevaPantalla("Paso 1: el audio", this::rcInicio);
        String t = "Elige el audio que quieres recortar. Puede ser MP3, M4A, WAV u otros formatos, o "
                + "el sonido de un video.";
        texto(t);
        guia(t);
        rcBloqueAudio(this::rcPasoAudio);
        if (rcOrig != null) boton("Siguiente: marcar el corte", this::rcPasoTramo);
        boton("Atrás", this::rcInicio);
    }

    private void rcPasoTramo() {
        nuevaPantalla("Paso 2: el corte", this::rcPasoAudio);
        String t = "Escucha, marca el inicio y el fin, y elige si te quedas con la selección o la "
                + "eliminas.";
        texto(t);
        guia(t);
        rcBloqueTramo(this::rcPasoTramo, this::rcPasoGuardar);
        if (rcAplicado) boton("Siguiente: guardar", this::rcPasoGuardar);
        boton("Atrás", this::rcPasoAudio);
    }

    private void rcPasoGuardar() {
        nuevaPantalla("Paso 3: guardar", this::rcPasoTramo);
        String t = "Último paso. Elige el nombre y el formato, y guarda el audio recortado.";
        texto(t);
        guia(t);
        rcBloqueGuardar(this::rcPasoGuardar);
        boton("Atrás", this::rcPasoTramo);
    }

    private void rcManual() {
        nuevaPantalla("Recortar un audio, modo manual", this::mostrarMenu);
        texto("En modo manual tienes todas las opciones en esta pantalla, sin pasos guiados.");
        encabezado("Audio");
        rcBloqueAudio(this::rcManual);
        if (rcOrig == null) {
            texto("Cuando elijas el audio, aparecerán los demás ajustes.");
            boton("Volver al menú", this::mostrarMenu);
            return;
        }
        encabezado("Tramo");
        rcBloqueTramo(this::rcManual, this::rcManual);
        encabezado("Guardar");
        rcBloqueGuardar(this::rcManual);
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // UNIR AUDIOS
    // =====================================================================

    /** Un audio de la lista para unir, ya leído a un archivo de trabajo. */
    private static final class UaClip {
        String nombre;
        File pcm;
        long marcos;
    }

    private static final int UA_MAX = 30;
    private static final String[] UA_PAUSAS_TXT = {"Sin pausa: uno pegado al otro",
        "Pausa de medio segundo entre audios", "Pausa de 1 segundo entre audios",
        "Pausa de 2 segundos entre audios"};
    private static final double[] UA_PAUSAS = {0, 0.5, 1, 2};

    private final ArrayList<UaClip> uaClips = new ArrayList<>();
    private int uaPausa = 0;
    private int uaFormato = 0;
    private int uaContador = 0;
    private String uaNombreSalida = "Audios unidos";

    private void uaReiniciar() {
        for (UaClip c : uaClips) c.pcm.delete();
        uaClips.clear();
        uaNombreSalida = "Audios unidos";
    }

    private long uaTotalMarcos() {
        long t = 0;
        for (UaClip c : uaClips) t += c.marcos;
        return t;
    }

    private void uaBloqueAudios(final Runnable refrescar) {
        int n = uaClips.size();
        if (n == 0) {
            texto("Todavía no elegiste audios. Elige dos o más; se unirán uno detrás de otro, en el "
                    + "orden que quieras.");
        } else {
            texto("Tienes " + n + (n == 1 ? " audio" : " audios") + ", que duran juntos "
                    + duracion(uaTotalMarcos()) + ". Se unirán en este orden. Toca uno para "
                    + "escucharlo, moverlo o quitarlo.");
        }
        boton(n == 0 ? "Elegir audios" : "Agregar más audios", () -> {
            if (uaClips.size() >= UA_MAX) {
                aviso("Ya tienes " + UA_MAX + " audios, que es el máximo. Quita alguno para agregar más.");
                return;
            }
            elegirArchivo(PEDIDO_UNIR_AUDIOS, "audio/*", true, uris -> uaAgregar(uris, refrescar));
        });
        for (int i = 0; i < n; i++) {
            final int idx = i;
            UaClip c = uaClips.get(i);
            boton("Audio " + (i + 1) + " de " + n + ": " + c.nombre + ", dura " + duracion(c.marcos),
                    () -> uaOpciones(idx, refrescar));
        }
    }

    private void uaAgregar(final List<Uri> uris, final Runnable refrescar) {
        final int hueco = UA_MAX - uaClips.size();
        if (hueco <= 0) {
            aviso("Ya tienes " + UA_MAX + " audios, que es el máximo.");
            refrescar.run();
            return;
        }
        final List<Uri> lista = uris.size() > hueco ? new ArrayList<>(uris.subList(0, hueco)) : uris;
        final List<UaClip> nuevos = new ArrayList<>();
        final List<String> fallas = new ArrayList<>();
        trabajar("Preparando los audios",
                "Estoy leyendo cada audio. Mantén la aplicación abierta hasta que termine.",
                (p, c) -> {
                    int k = 0;
                    for (Uri u : lista) {
                        if (c.si()) {
                            for (UaClip x : nuevos) x.pcm.delete();
                            throw new Audio.Cancelacion();
                        }
                        String nombre = nombreDe(u);
                        File f = cache("unir_audio_" + (uaContador++) + ".pcm");
                        try {
                            Audio.decodificar(this, u, f,
                                    escalar(p, k * 100 / lista.size(), (k + 1) * 100 / lista.size()), c);
                            UaClip a = new UaClip();
                            a.nombre = nombre;
                            a.pcm = f;
                            a.marcos = f.length() / Audio.BYTES_MARCO;
                            if (a.marcos <= 0) {
                                f.delete();
                                fallas.add(nombre + " no tiene audio.");
                            } else {
                                nuevos.add(a);
                            }
                        } catch (Audio.Cancelacion e) {
                            f.delete();
                            for (UaClip x : nuevos) x.pcm.delete();
                            throw e;
                        } catch (Exception e) {
                            f.delete();
                            fallas.add("No pude leer " + nombre + ". " + textoError(e));
                        }
                        k++;
                    }
                },
                () -> {
                    uaClips.addAll(nuevos);
                    refrescar.run();
                    String m = "Agregué " + nuevos.size() + (nuevos.size() == 1 ? " audio." : " audios.");
                    if (uris.size() > lista.size()) {
                        m += " Solo caben " + UA_MAX + " audios, así que los demás no se agregaron.";
                    }
                    if (!fallas.isEmpty()) m += " " + String.join(" ", fallas);
                    aviso(m);
                    guia(m);
                },
                refrescar);
    }

    private void uaOpciones(final int idx, final Runnable regreso) {
        final UaClip c = uaClips.get(idx);
        nuevaPantalla("Audio " + (idx + 1) + " de " + uaClips.size(), regreso);
        texto("Archivo: " + c.nombre + ". Dura " + duracion(c.marcos) + ".");
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar el principio de este audio", () ->
                escucharPcm(c.pcm, 0, 15, estado, "Escuchando los primeros 15 segundos.",
                        "Terminó."));
        if (idx > 0) {
            boton("Moverlo antes, al lugar " + idx, () -> {
                Collections.swap(uaClips, idx, idx - 1);
                uaOpciones(idx - 1, regreso);
            });
        }
        if (idx < uaClips.size() - 1) {
            boton("Moverlo después, al lugar " + (idx + 2), () -> {
                Collections.swap(uaClips, idx, idx + 1);
                uaOpciones(idx + 1, regreso);
            });
        }
        boton("Quitar este audio de la lista", () -> {
            c.pcm.delete();
            uaClips.remove(idx);
            regreso.run();
        });
        boton("Volver", regreso);
    }

    private void uaBloqueGuardar(final Runnable volverAqui) {
        if (uaClips.size() < 2) {
            texto("Elige al menos dos audios para poder unirlos.");
            return;
        }
        texto("Se unirán " + uaClips.size() + " audios, que duran juntos "
                + duracion(uaTotalMarcos() + Math.round(UA_PAUSAS[uaPausa] * (uaClips.size() - 1)
                * Audio.HZ)) + ".");
        ciclo("Pausa", UA_PAUSAS_TXT, () -> uaPausa, v -> uaPausa = v);
        final EditText nombre = campoNombre("Nombre del archivo", uaNombreSalida);
        ciclo("Formato", Mp3.FORMATOS, () -> uaFormato, v -> uaFormato = v);
        boton("Unir y guardar el audio", () -> {
            uaNombreSalida = nombre.getText().toString();
            uaExportar(volverAqui);
        });
    }

    private void uaExportar(final Runnable volverAqui) {
        final boolean mp3 = uaFormato == 2;
        // Para MP3 primero se hace un WAV de trabajo y después se comprime.
        final boolean wav = uaFormato == 1 || mp3;
        final String nombre = nombreArchivo(uaNombreSalida, "Audios unidos") + Mp3.extension(uaFormato);
        final String mime = Mp3.mime(uaFormato);
        final List<File> archivos = new ArrayList<>();
        for (UaClip c : uaClips) archivos.add(c.pcm);
        final double pausa = UA_PAUSAS[uaPausa];
        final File unido = cache("unir_salida.pcm");
        final File tmp = cache(wav ? "unir_salida.wav" : "unir_salida.m4a");
        final Uri[] resultado = new Uri[1];
        trabajar("Uniendo los audios",
                "Estoy poniendo los audios uno detrás de otro y guardándolos. Mantén la aplicación "
                        + "abierta.",
                (p, c) -> {
                    try {
                        unido.delete();
                        tmp.delete();
                        Edicion.unir(archivos, pausa, unido, escalar(p, 0, 40), c);
                        if (wav) Audio.pcmAWav(unido, tmp, escalar(p, 40, 95), c);
                        else Audio.pcmAM4a(unido, tmp, escalar(p, 40, 95), c);
                        resultado[0] = guardarAudio(tmp, nombre, mime, mp3, c);
                    } finally {
                        unido.delete();
                        tmp.delete();
                    }
                },
                () -> uaResultado(resultado[0], nombre, mime), volverAqui);
    }

    private void uaResultado(final Uri uri, String nombre, final String mime) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        ultimaMezclaUri = uri;
        ultimaMezclaNombre = guardado;
        nuevaPantalla("Audio guardado", this::mostrarMenu);
        String t = "Tu audio se guardó en la carpeta Música, dentro de la carpeta " + Audio.CARPETA
                + ", con el nombre " + guardado + ".";
        texto(t);
        guia("Listo. " + t);
        boton("Reproducir el audio", () -> abrirArchivo(uri, mime));
        boton("Compartir el audio", () -> compartir(uri, mime));
        botonEliminar(uri, false);
        boton("Crear un video con este audio", () -> vdUsarAudioExistente(uri, guardado));
        boton("Unir otros audios", () -> {
            uaReiniciar();
            empezar(this::uaPasoAudios, this::uaManual);
        });
        boton("Volver al menú", this::mostrarMenu);
    }

    private void uaInicio() {
        nuevaPantalla("Unir audios", this::mostrarMenu);
        String t = "Vamos a unir dos o más audios en uno solo, uno detrás de otro. Pueden ser de "
                + "distintos formatos: MP3, M4A, WAV y otros. Puedes cambiar el orden, escuchar "
                + "cada uno y poner una pausa entre ellos. Te guiaré en dos pasos: elegir los audios "
                + "y guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::uaPasoAudios);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void uaPasoAudios() {
        nuevaPantalla("Paso 1: los audios", this::uaInicio);
        String t = "Elige los audios que quieres unir. Puedes marcar varios a la vez. Después puedes "
                + "cambiar el orden: toca un audio y muévelo antes o después.";
        texto(t);
        guia(t);
        uaBloqueAudios(this::uaPasoAudios);
        if (uaClips.size() >= 2) boton("Siguiente: guardar", this::uaPasoGuardar);
        boton("Atrás", this::uaInicio);
    }

    private void uaPasoGuardar() {
        nuevaPantalla("Paso 2: guardar", this::uaPasoAudios);
        String t = "Último paso. Elige si quieres una pausa entre los audios, el nombre y el formato, "
                + "y únelos.";
        texto(t);
        guia(t);
        uaBloqueGuardar(this::uaPasoGuardar);
        boton("Atrás", this::uaPasoAudios);
    }

    private void uaManual() {
        nuevaPantalla("Unir audios, modo manual", this::mostrarMenu);
        texto("En modo manual tienes todas las opciones en esta pantalla, sin pasos guiados.");
        encabezado("Audios");
        uaBloqueAudios(this::uaManual);
        encabezado("Guardar");
        uaBloqueGuardar(this::uaManual);
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // CAMBIAR LA VELOCIDAD DE UN AUDIO
    // =====================================================================

    private static final double[] VV_PRESETS = {0.5, 0.75, 1.25, 1.5, 2.0, 3.0};

    private String vvNombre;
    private File vvPcm;
    private long vvMarcos;
    private double vvVel = 1.5;
    private boolean vvTono = true; // conservar el tono
    private String vvDesde = "";
    private int vvFormato = 0;
    private String vvNombreSalida = "Audio con otra velocidad";

    /** Una velocidad como texto corto con coma decimal, por ejemplo 1,5. */
    private static String textoVel(double v) {
        String s = String.format(Locale.US, "%.2f", v);
        if (s.contains(".")) {
            while (s.endsWith("0")) s = s.substring(0, s.length() - 1);
            if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        }
        return s.replace('.', ',');
    }

    /**
     * Entiende la velocidad escrita: 1,5 o 1.5 o 1,5x son una vez y media; un número mayor que 4 se
     * toma como porcentaje (150 es 1,5). Devuelve -1 si no se entiende.
     */
    private static double leerVelocidad(String s) {
        if (s == null) return -1;
        String t = s.toLowerCase(Locale.ROOT).replace(',', '.').replace("veces", "").replace("x", "")
                .replace("%", "").trim();
        if (t.isEmpty()) return -1;
        try {
            double v = Double.parseDouble(t);
            if (Double.isNaN(v) || Double.isInfinite(v) || v <= 0) return -1;
            if (v > Edicion.VEL_MAX) v = v / 100.0;
            return v;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private String vvResumen() {
        String que = vvVel > 1.005 ? "más rápido" : vvVel < 0.995 ? "más lento" : "igual";
        return "Velocidad " + textoVel(vvVel) + ", " + que + ". El audio pasará de "
                + duracion(vvMarcos) + " a " + duracion(Edicion.marcosConVelocidad(vvMarcos, vvVel))
                + ". " + (vvTono ? "El tono de la voz se conserva." : "El tono cambia con la velocidad.");
    }

    private void vvCargar(final Uri u, final String nombre, final Runnable alTerminar,
            final Runnable atras) {
        final File pcm = cache("velocidad.pcm");
        prepararAudio(u, nombre, pcm, marcos -> {
            vvNombre = nombre;
            vvPcm = pcm;
            vvMarcos = marcos;
            vvDesde = "";
            String base = sinExtension(nombre);
            vvNombreSalida = base.isEmpty() ? "Audio con otra velocidad" : base + " con otra velocidad";
            alTerminar.run();
        }, atras);
    }

    private void vvBloqueAudio(final Runnable refrescar) {
        boolean hay = vvPcm != null;
        if (hay) {
            texto("Audio: " + vvNombre + ". Dura " + duracion(vvMarcos) + ".");
        } else {
            texto("Todavía no elegiste el audio.");
        }
        boton(hay ? "Cambiar el audio" : "Elegir el audio", () ->
                elegirArchivo(PEDIDO_VELOCIDAD, "audio/*", false, uris ->
                        vvCargar(uris.get(0), nombreDe(uris.get(0)), refrescar, refrescar)));
    }

    /** Pone la velocidad en el cuadro y la avisa. Devuelve false si no se entiende. */
    private boolean vvLeer(EditText campo, TextView estado) {
        double v = leerVelocidad(campo.getText().toString());
        if (v < 0) {
            estado.setText("No entendí la velocidad. Escribe un número, por ejemplo 1,5 para una "
                    + "vez y media más rápido, o 0,75 para más lento.");
            return false;
        }
        if (v < Edicion.VEL_MIN || v > Edicion.VEL_MAX) {
            estado.setText("La velocidad tiene que estar entre 0,25 y 4. Escribiste "
                    + textoVel(v) + ".");
            return false;
        }
        vvVel = v;
        estado.setText(vvResumen());
        return true;
    }

    private void vvBloqueVelocidad() {
        texto("Escribe la velocidad como un número: 1 es la normal, 1,5 es una vez y media más "
                + "rápido, 2 es el doble de rápido y 0,75 es más lento. Va de 0,25 a 4.");
        final EditText campo = campoNombre("Velocidad (por ejemplo 1,5)", textoVel(vvVel));
        final TextView estado = texto(vvResumen());
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        for (final double v : VV_PRESETS) {
            boton("Poner la velocidad " + textoVel(v) + (v < 1 ? ", más lenta" : ", más rápida"), () -> {
                vvVel = v;
                campo.setText(textoVel(v));
                estado.setText(vvResumen());
            });
        }
        boton("Usar la velocidad escrita", () -> vvLeer(campo, estado));
        ciclo("Tono", new String[] {
            "Conservar el tono: la voz suena igual, solo va más rápido o más lento",
            "Cambiar el tono con la velocidad: al acelerar suena más agudo, como un casete"},
                () -> vvTono ? 0 : 1, v -> {
                    vvTono = v == 0;
                    estado.setText(vvResumen());
                });
        vvCampo = campo;
        vvEstado = estado;
    }

    private EditText vvCampo;
    private TextView vvEstado;

    private void vvBloqueVista(final Runnable refrescar) {
        texto("Escucha 20 segundos con la nueva velocidad para comprobar cómo suena. Puedes elegir "
                + "desde qué minuto escuchar.");
        final EditText desde = campoNombre("Escuchar desde (minutos:segundos, vacío para el principio)",
                vvDesde);
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar 20 segundos con la nueva velocidad", () -> {
            if (vvCampo != null && vvEstado != null && !vvLeer(vvCampo, vvEstado)) {
                estado.setText(vvEstado.getText());
                return;
            }
            vvDesde = desde.getText().toString();
            vvReproducir(estado, true);
        });
        boton("Escuchar esos 20 segundos originales", () -> {
            vvDesde = desde.getText().toString();
            vvReproducir(estado, false);
        });
    }

    private void vvReproducir(final TextView estado, final boolean conCambio) {
        double seg = vvDesde.trim().isEmpty() ? 0 : leerTiempo(vvDesde);
        if (seg < 0) {
            estado.setText("No entendí el tiempo " + vvDesde.trim() + ". Escríbelo como minutos y "
                    + "segundos, por ejemplo 1:05.");
            return;
        }
        final long desdeMarco = Math.round(seg * Audio.HZ);
        if (desdeMarco >= vvMarcos) {
            estado.setText("El audio dura " + duracion(vvMarcos) + ", así que no puedo escuchar "
                    + "desde " + vvDesde.trim() + ".");
            return;
        }
        detenerVista();
        if (tts != null) tts.stop();
        final int id = pantallaId;
        final File pcm = vvPcm;
        final double vel = vvVel;
        final boolean tono = vvTono;
        final File t1 = cache("vel_prev_a.pcm");
        final File t2 = cache("vel_prev_b.pcm");
        estado.setText("Preparando la vista previa.");
        new Thread(() -> {
            short[] datos = null;
            String error = null;
            try {
                if (conCambio) {
                    datos = Edicion.vistaPreviaVelocidad(pcm, vel, tono, desdeMarco, 20, t1, t2);
                } else {
                    datos = Audio.tramo(pcm, desdeMarco, 20);
                }
            } catch (Throwable e) {
                error = textoError(e);
            }
            final short[] d = datos;
            final String falla = error;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                if (falla != null) {
                    estado.setText(falla);
                    return;
                }
                estado.setText(conCambio ? "Escuchando con la velocidad " + textoVel(vel) + "."
                        : "Escuchando el original.");
                reproducir(d, () -> {
                    if (id != pantallaId) return;
                    estado.setText("Terminó la vista previa.");
                    guia("Terminó la vista previa. Dime cómo se oyó.");
                });
            });
        }).start();
    }

    private void vvBloqueGuardar(final Runnable volverAqui) {
        texto(vvResumen());
        final EditText nombre = campoNombre("Nombre del archivo", vvNombreSalida);
        ciclo("Formato", Mp3.FORMATOS, () -> vvFormato, v -> vvFormato = v);
        boton("Guardar el audio con la nueva velocidad", () -> {
            if (vvCampo != null && vvEstado != null && !vvLeer(vvCampo, vvEstado)) {
                aviso(vvEstado.getText().toString());
                return;
            }
            if (Edicion.marcosConVelocidad(vvMarcos, vvVel) < Audio.HZ / 10) {
                aviso("Con esa velocidad el audio quedaría demasiado corto. Prueba con otra.");
                return;
            }
            vvNombreSalida = nombre.getText().toString();
            vvExportar(volverAqui);
        });
    }

    private void vvExportar(final Runnable volverAqui) {
        final boolean mp3 = vvFormato == 2;
        // Para MP3 primero se hace un WAV de trabajo y después se comprime.
        final boolean wav = vvFormato == 1 || mp3;
        final String nombre = nombreArchivo(vvNombreSalida, "Audio con otra velocidad")
                + Mp3.extension(vvFormato);
        final String mime = Mp3.mime(vvFormato);
        final File pcm = vvPcm;
        final double vel = vvVel;
        final boolean tono = vvTono;
        final File tmpPcm = cache("vel_salida.pcm");
        final File tmp = cache(wav ? "vel_salida.wav" : "vel_salida.m4a");
        final Uri[] resultado = new Uri[1];
        trabajar("Cambiando la velocidad",
                "Estoy cambiando la velocidad de tu audio y guardándolo. Puede tardar un poco si es "
                        + "largo. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        tmpPcm.delete();
                        tmp.delete();
                        Edicion.velocidad(pcm, tmpPcm, vel, tono, escalar(p, 0, 70), c);
                        if (wav) Audio.pcmAWav(tmpPcm, tmp, escalar(p, 70, 95), c);
                        else Audio.pcmAM4a(tmpPcm, tmp, escalar(p, 70, 95), c);
                        resultado[0] = guardarAudio(tmp, nombre, mime, mp3, c);
                    } finally {
                        tmpPcm.delete();
                        tmp.delete();
                    }
                },
                () -> vvResultado(resultado[0], nombre, mime), volverAqui);
    }

    private void vvResultado(final Uri uri, String nombre, final String mime) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        ultimaMezclaUri = uri;
        ultimaMezclaNombre = guardado;
        nuevaPantalla("Audio guardado", this::mostrarMenu);
        String t = "Tu audio se guardó en la carpeta Música, dentro de la carpeta " + Audio.CARPETA
                + ", con el nombre " + guardado + ".";
        texto(t);
        guia("Listo. " + t);
        boton("Reproducir el audio", () -> abrirArchivo(uri, mime));
        boton("Compartir el audio", () -> compartir(uri, mime));
        botonEliminar(uri, false);
        boton("Crear un video con este audio", () -> vdUsarAudioExistente(uri, guardado));
        boton("Probar otra velocidad con el mismo audio", () ->
                empezar(this::vvPasoVelocidad, this::vvManual));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void vvInicio() {
        nuevaPantalla("Cambiar la velocidad de un audio", this::mostrarMenu);
        String t = "Vamos a cambiar la velocidad de un audio: más rápido, para escuchar una clase o "
                + "una grabación en menos tiempo, o más lento, para entender mejor cada palabra. "
                + "Puedes conservar el tono de la voz, para que no suene como una ardilla ni como "
                + "un gigante, o dejar que cambie con la velocidad. Te guiaré en tres pasos: el "
                + "audio, la velocidad con una vista previa, y guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::vvPasoAudio);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void vvPasoAudio() {
        nuevaPantalla("Paso 1: el audio", this::vvInicio);
        String t = "Elige el audio al que quieres cambiarle la velocidad. Puede ser MP3, M4A, WAV u "
                + "otros formatos, o el sonido de un video.";
        texto(t);
        guia(t);
        vvBloqueAudio(this::vvPasoAudio);
        if (vvPcm != null) boton("Siguiente: elegir la velocidad", this::vvPasoVelocidad);
        boton("Atrás", this::vvInicio);
    }

    private void vvPasoVelocidad() {
        nuevaPantalla("Paso 2: la velocidad", this::vvPasoAudio);
        String t = "Elige la velocidad y escucha unos segundos para comprobar cómo suena. Puedes "
                + "cambiarla las veces que quieras.";
        texto(t);
        guia(t);
        vvBloqueVelocidad();
        vvBloqueVista(this::vvPasoVelocidad);
        boton("Se oye bien, continuar", () -> {
            if (vvLeer(vvCampo, vvEstado)) vvPasoGuardar();
        });
        boton("Atrás", this::vvPasoAudio);
    }

    private void vvPasoGuardar() {
        nuevaPantalla("Paso 3: guardar", this::vvPasoVelocidad);
        String t = "Último paso. Elige el nombre y el formato, y guarda el audio con la nueva "
                + "velocidad.";
        texto(t);
        guia(t);
        vvCampo = null;
        vvEstado = null;
        vvBloqueGuardar(this::vvPasoGuardar);
        boton("Atrás", this::vvPasoVelocidad);
    }

    private void vvManual() {
        nuevaPantalla("Cambiar la velocidad, modo manual", this::mostrarMenu);
        texto("En modo manual tienes todas las opciones en esta pantalla, sin pasos guiados.");
        encabezado("Audio");
        vvBloqueAudio(this::vvManual);
        if (vvPcm == null) {
            texto("Cuando elijas el audio, aparecerán los demás ajustes.");
            boton("Volver al menú", this::mostrarMenu);
            return;
        }
        encabezado("Velocidad");
        vvBloqueVelocidad();
        encabezado("Vista previa");
        vvBloqueVista(this::vvManual);
        encabezado("Guardar");
        vvBloqueGuardar(this::vvManual);
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // COMANDO DE VOZ: BÚSQUEDA DE LOS COMANDOS NUEVOS Y RESPALDO CON GEMINI (versión 1.1)
    // =====================================================================

    private static final String[] CV_UNIR_AUDIOS = {"unir audio", "unir los audio", "unir mis audio",
        "unir dos audio", "juntar audio", "juntar los audio", "combinar audio", "pegar audio",
        "unir pistas", "unir canciones"};
    private static final String[] CV_RECORTAR = {"recort", "cortar", "corta el", "quitar un tramo",
        "quitar tramo", "quitarle un tramo"};
    private static final String[] CV_VELOCIDAD = {"velocidad", "mas rapido", "mas lento",
        "mas despacio", "acelerar", "ralentizar", "camara lenta", "camara rapida", "apurar"};

    /**
     * Busca el comando entre las palabras que dijo la persona. Devuelve su número o -1 si ninguno
     * coincide. Los comandos de recorte, velocidad y efectos se revisan primero, y la palabra video
     * decide si es la función de audio o la de video.
     */
    private int cvBuscar(String n) {
        boolean video = n.contains("video");
        if (video && n.contains("audio") && !n.contains("imagen") && !n.contains("foto")
                && (n.contains("al principio") || n.contains("al inicio") || n.contains("al final")
                || n.contains("antes") || n.contains("despues") || n.contains("sin mezclar"))) {
            return 47;
        }
        if (!video && n.contains("ruido")) return 44;
        if (!video && (n.contains("convert") || n.contains("formato") || n.contains("mp3"))
                && !n.contains("texto") && !n.contains("transcrib")) {
            return 45;
        }
        if (n.contains("reproduc")) return 46;
        if (!video && n.contains("silencio")
                && (n.contains("quit") || n.contains("elimin") || n.contains("recort")
                || n.contains("cortar") || n.contains("saltar") || n.contains("sin silencio")
                || n.contains("silencios largos"))) {
            return 43;
        }
        if (n.contains("desvanec") || n.contains("fundido")) return 41;
        if (n.contains("lista de video") || n.contains("lista de los video")
                || n.contains("mis videos")) {
            return 42;
        }
        if (n.contains("subtitul")) return 36;
        if (video && n.contains("describ")) return 38;
        if (video && (n.contains("dividir") || n.contains("divide") || n.contains("en partes"))) {
            return 39;
        }
        if (n.contains("vertical")) return 40;
        if (!video && n.contains("fondo") && !n.contains("mezcl") && !n.contains("music")
                && (n.contains("foto") || n.contains("perfil") || n.contains("imagen")
                || n.contains("selfie"))) {
            return 37;
        }
        if (video && !n.contains("transcrib") && !n.contains("pasar") && !n.contains("audio")
                && (n.contains("texto") || n.contains("letrero") || n.contains("titulo"))) {
            return 35;
        }
        if (!video && (n.contains("pausa") || n.contains("silencio"))) return 28;
        if ((n.contains("foto") || n.contains("imagen"))
                && (n.contains("tramo") || (video && (n.contains("reemplaz")
                || n.contains("cambiar") || n.contains("sustitu"))))) {
            return 29;
        }
        for (String k : CV_UNIR_AUDIOS) {
            if (n.contains(k)) return 22;
        }
        if (n.contains("lista de audio") || n.contains("lista de los audio")
                || n.contains("mis audios") || n.contains("audios del telefono")) {
            return 27;
        }
        for (String k : CV_RECORTAR) {
            if (n.contains(k)) return video ? 24 : 21;
        }
        if (!n.contains("asistente")) {
            for (String k : CV_VELOCIDAD) {
                if (n.contains(k)) return video ? 25 : 23;
            }
        }
        if (!n.contains("asistente") && !n.contains("mezcl") && !n.contains("musica de fondo")
                && !n.contains("efecto")
                && (n.contains("amplific") || n.contains("volumen") || n.contains("mas fuerte")
                || n.contains("subir el sonido") || n.contains("subirle el sonido"))) {
            return video ? 31 : 30;
        }
        if (n.contains("sincroniz")) return 32;
        if (!n.contains("asistente") && !n.contains("voz") && !n.contains("efecto")
                && ((" " + n + " ").contains(" tono") || n.contains("semitono")
                || n.contains("mas agudo") || n.contains("mas grave"))) {
            return video ? 34 : 33;
        }
        if (video && n.contains("efecto") && !n.contains("voz")) return 26;
        for (int i = 0; i < CV_CLAVES.length; i++) {
            for (String k : CV_CLAVES[i]) {
                if (n.contains(k)) return i;
            }
        }
        return -1;
    }

    /** El nombre corto de un comando: lo que va antes de los dos puntos o del punto. */
    private static String cvNombre(int i) {
        String a = CV_AYUDA[i];
        int d = a.indexOf(':');
        int p = a.indexOf('.');
        int fin = d >= 0 ? d : p >= 0 ? p : a.length();
        if (d >= 0 && p >= 0) fin = Math.min(d, p);
        return a.substring(0, fin).trim();
    }

    /** 0 sin decidir, 1 interpretar con Gemini cuando no se entienda el comando, 2 no hacerlo. */
    private int cvGemini() {
        return prefs.getInt("cv_gemini", 0);
    }

    private void cvNoEntendido(final String dicho, String n) {
        if (n.isEmpty() || claveGemini().isEmpty() || cvGemini() == 2) {
            cvPantallaNoEntendi(dicho, n);
        } else if (cvGemini() == 0) {
            cvAvisoGemini(dicho, n);
        } else {
            cvInterpretar(dicho, n);
        }
    }

    private void cvPantallaNoEntendi(String dicho, String n) {
        nuevaPantalla("No entendí el comando", this::mostrarComandos);
        String t = n.isEmpty() ? "No escuché ningún comando."
                : "Escuché: " + dicho.trim() + ". No sé qué hacer con eso.";
        t += " Prueba con abrir archivos, grabar, mezclar, recortar un audio, unir audios, cambiar la "
                + "velocidad, crear un video, transcribir o describir una imagen.";
        if (!n.isEmpty() && claveGemini().isEmpty()) {
            t += " Si pones tu clave de Gemini, puedo interpretar lo que dices aunque no uses el "
                    + "comando exacto.";
        }
        texto(t);
        guia(t);
        boton("Hablar otro comando", () ->
                dictar("Di un comando, por ejemplo: abrir archivos", "es-MX", this::cvEntender));
        boton("Ver todos los comandos", this::mostrarComandos);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void cvAvisoGemini(final String dicho, final String n) {
        nuevaPantalla("Interpretar con Gemini", this::mostrarComandos);
        String t = "No reconocí ese comando. Puedo pedirle a Gemini, con tu clave, que entienda lo "
                + "que dijiste y elija uno de los comandos de la aplicación. A Google solo se envía "
                + "el texto de lo que dijiste y la lista de comandos, nunca tus audios ni tus "
                + "archivos. Cada vez gasta una petición de tu clave. Si lo aceptas, lo haré solo "
                + "cuando no entienda un comando; puedes cambiarlo en Comando de voz.";
        texto(t);
        guia(t);
        boton("Sí, interpretar con Gemini cuando no entienda", () -> {
            prefs.edit().putInt("cv_gemini", 1).apply();
            cvInterpretar(dicho, n);
        });
        boton("Solo esta vez", () -> cvInterpretar(dicho, n));
        boton("No, gracias", () -> {
            prefs.edit().putInt("cv_gemini", 2).apply();
            cvPantallaNoEntendi(dicho, n);
        });
    }

    private void cvInterpretar(final String dicho, final String n) {
        final String clave = claveGemini();
        final String[] respuesta = new String[1];
        trabajar("Interpretando lo que dijiste",
                "Le estoy pidiendo a Gemini que entienda: " + dicho.trim() + ". Tarda uno o dos "
                        + "segundos.",
                (p, c) -> {
                    respuesta[0] = Gemini.interpretarComando(clave, Gemini.orden(clave, true), dicho,
                            CV_AYUDA, c);
                    p.porcentaje(100);
                },
                () -> cvRespuestaGemini(dicho, n, respuesta[0]),
                () -> cvPantallaNoEntendi(dicho, n));
    }

    private void cvRespuestaGemini(String dicho, String n, String respuesta) {
        final List<Integer> opciones = new ArrayList<>();
        boolean seguro = false;
        try {
            int a = respuesta.indexOf('{');
            int b = respuesta.lastIndexOf('}');
            JSONObject j = new JSONObject(respuesta.substring(a, b + 1));
            JSONArray o = j.optJSONArray("opciones");
            if (o != null) {
                for (int i = 0; i < o.length() && opciones.size() < 3; i++) {
                    int v = o.optInt(i, -1);
                    if (v >= 0 && v < CV_AYUDA.length && !opciones.contains(v)) opciones.add(v);
                }
            }
            seguro = j.optBoolean("seguro", false);
        } catch (Exception e) {
            opciones.clear();
        }
        if (opciones.isEmpty()) {
            nuevaPantalla("No entendí el comando", this::mostrarComandos);
            String t = "Escuché: " + dicho.trim() + ". Ni con Gemini encontré un comando que "
                    + "coincida. Prueba con otras palabras, por ejemplo abrir archivos, grabar, "
                    + "mezclar, recortar un audio o unir audios.";
            texto(t);
            guia(t);
            boton("Hablar otro comando", () ->
                    dictar("Di un comando, por ejemplo: abrir archivos", "es-MX", this::cvEntender));
            boton("Ver todos los comandos", this::mostrarComandos);
            boton("Volver al menú", this::mostrarMenu);
            return;
        }
        if (seguro) {
            cvEjecutarInterpretado(opciones.get(0));
        } else {
            cvElegirOpcion(dicho, opciones);
        }
    }

    /** Ejecuta un comando que Gemini eligió. Salir se confirma siempre. */
    private void cvEjecutarInterpretado(final int i) {
        if (i == 17) {
            nuevaPantalla("¿Salir de la aplicación?", this::mostrarComandos);
            String t = "Entendí que quieres salir de la aplicación. ¿Salgo?";
            texto(t);
            guia(t);
            boton("Sí, salir", this::pedirSalir);
            boton("No, volver a los comandos", this::mostrarComandos);
            return;
        }
        aviso("Entendí: " + cvNombre(i) + ".");
        cvEjecutar(i);
    }

    private void cvElegirOpcion(String dicho, final List<Integer> opciones) {
        nuevaPantalla("¿Cuál quisiste decir?", this::mostrarComandos);
        String t = "Escuché: " + dicho.trim() + ". No estoy seguro de cuál comando quieres. Elige uno.";
        texto(t);
        guia(t);
        for (final int i : opciones) {
            boton(cvNombre(i), () -> cvEjecutarInterpretado(i));
        }
        boton("Ninguno, hablar otro comando", () ->
                dictar("Di un comando, por ejemplo: abrir archivos", "es-MX", this::cvEntender));
        boton("Volver a los comandos", this::mostrarComandos);
    }

    // =====================================================================
    // LISTA DE AUDIOS DEL TELÉFONO (versión 1.3, sugerencia de Castañeda Music)
    // =====================================================================

    private static final int PEDIDO_PERMISO_AUDIOS = 41;
    private Runnable alConcederAudios;
    private Runnable alNegarAudios;

    /** La lista abierta es de videos (versión 2.4) y no de audios. */
    private boolean laVideo;
    private boolean laImagen; // la lista abierta es de imágenes (2.18)
    private boolean laConFecha; // los nombres se muestran con su fecha (2.18)

    private String permisoLista() {
        if (Build.VERSION.SDK_INT < 33) return Manifest.permission.READ_EXTERNAL_STORAGE;
        if (laImagen) return "android.permission.READ_MEDIA_IMAGES";
        return laVideo ? "android.permission.READ_MEDIA_VIDEO"
                : "android.permission.READ_MEDIA_AUDIO";
    }

    private void respuestaPermisoAudios() {
        Runnable si = alConcederAudios;
        Runnable no = alNegarAudios;
        alConcederAudios = null;
        alNegarAudios = null;
        if (checkSelfPermission(permisoLista()) == PackageManager.PERMISSION_GRANTED) {
            if (si != null) si.run();
        } else {
            aviso("Sin el permiso de " + (laVideo ? "fotos y videos" : "música y audio")
                    + " no puedo mostrar la lista. Puedes dárselo a la aplicación en los ajustes del "
                    + "teléfono, en Permisos.");
            if (no != null) no.run();
        }
    }

    /** El botón del menú principal: se elige un audio y después qué hacer con él. */
    private void menuListaAudios() {
        abrirListaAudios(false, false, uris -> {
            Uri u = uris.get(0);
            menuCompartido(u, nombreDe(u), null, false, true);
        }, null);
    }

    /** El botón del menú principal: se elige un video y después qué hacer con él. */
    private void menuListaVideos() {
        abrirListaAudios(true, false, uris -> {
            final Uri u = uris.get(0);
            final String nombre = nombreDe(u);
            conVideo(u, info -> menuCompartido(u, nombre, info, false, true));
        }, null);
    }

    /** Pide el permiso si hace falta, lee los audios y muestra las formas de verlos. */
    private void abrirListaAudios(final boolean video, final boolean varios,
            final Consumer<List<Uri>> alElegir, final Runnable siNoSePuede) {
        abrirListaAudios(video, varios, alElegir, siNoSePuede, false);
    }

    /** Con porFecha se va directo a los grupos por fecha (versión 2.18). */
    private void abrirListaAudios(final boolean video, final boolean varios,
            final Consumer<List<Uri>> alElegir, final Runnable siNoSePuede,
            final boolean porFecha) {
        laVideo = video;
        laImagen = false;
        laConFecha = false;
        if (checkSelfPermission(permisoLista()) != PackageManager.PERMISSION_GRANTED) {
            alConcederAudios = () -> abrirListaAudios(video, varios, alElegir, siNoSePuede,
                    porFecha);
            alNegarAudios = siNoSePuede;
            requestPermissions(new String[] {permisoLista()}, PEDIDO_PERMISO_AUDIOS);
            return;
        }
        final boolean[] cancelado = {false};
        final AlertDialog espera = new AlertDialog.Builder(this)
                .setTitle("Buscando tus " + laCosas())
                .setMessage("Estoy leyendo la lista de " + laCosas() + " del teléfono. Un momento.")
                .setNegativeButton("Cancelar", (d, w) -> cancelado[0] = true)
                .setCancelable(false)
                .create();
        espera.show();
        final int id = pantallaId;
        new Thread(() -> {
            List<ListaAudios.Pieza> lista = null;
            String error = null;
            try {
                lista = ListaAudios.leer(this, video);
            } catch (Throwable e) {
                Registro.error("leer la lista de " + (video ? "videos" : "audios"), e);
                error = textoError(e);
            }
            final List<ListaAudios.Pieza> r = lista;
            final String falla = error;
            runOnUiThread(() -> {
                try {
                    espera.dismiss();
                } catch (Exception ignorada) {
                    // la pantalla ya no existe
                }
                if (cancelado[0] || id != pantallaId || isFinishing() || isDestroyed()) return;
                if (falla != null) {
                    aviso("No pude leer la lista de " + laCosas() + ". " + falla);
                } else if (r.isEmpty()) {
                    aviso("No encontré " + laCosas() + " en el teléfono.");
                } else {
                    if (porFecha) laFechas(r, varios, alElegir, null);
                    else laFormas(r, varios, alElegir);
                }
            });
        }).start();
    }

    private void laFormas(final List<ListaAudios.Pieza> todos, final boolean varios,
            final Consumer<List<Uri>> alElegir) {
        final Runnable volverAqui = () -> laFormas(todos, varios, alElegir);
        laConFecha = false;
        new AlertDialog.Builder(this)
                .setTitle("Hay " + laCuantos(todos.size()))
                .setItems(new String[] {"Todos, del más reciente al más antiguo", "Todos, por nombre",
                    "Por carpetas", "Buscar por nombre", "Por fecha"}, (d, cual) -> {
                        if (cual == 0) {
                            laElegir(laVideo ? "Videos recientes" : "Audios recientes", todos, true, varios, alElegir, volverAqui);
                        } else if (cual == 1) {
                            laElegir(laVideo ? "Videos por nombre" : "Audios por nombre", laPorNombre(todos), true, varios, alElegir,
                                    volverAqui);
                        } else if (cual == 2) {
                            laCarpetas(todos, varios, alElegir, volverAqui);
                        } else if (cual == 3) {
                            laBuscar(todos, varios, alElegir, volverAqui);
                        } else {
                            laFechas(todos, varios, alElegir, volverAqui);
                        }
                    })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private String laCosas() {
        return laImagen ? "imágenes" : laVideo ? "videos" : "audios";
    }

    private String laCuantos(int n) {
        if (laImagen) return n + (n == 1 ? " imagen" : " imágenes");
        String una = laVideo ? "video" : "audio";
        return n + " " + (n == 1 ? una : una + "s");
    }

    // ---------- Elegir por fecha (versión 2.18) ----------

    private void laFechas(final List<ListaAudios.Pieza> todos, final boolean varios,
            final Consumer<List<Uri>> alElegir, final Runnable atras) {
        laConFecha = true;
        final java.util.Map<String, List<ListaAudios.Pieza>> grupos = Fechas.grupos(todos);
        final List<String> nombres = new ArrayList<>(grupos.keySet());
        String[] etiquetas = new String[nombres.size()];
        for (int i = 0; i < etiquetas.length; i++) {
            etiquetas[i] = nombres.get(i) + ", " + laCuantos(grupos.get(nombres.get(i)).size());
        }
        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle("¿De qué fecha?")
                .setItems(etiquetas, (d, k) -> {
                    final String nombre = nombres.get(k);
                    final List<ListaAudios.Pieza> l = grupos.get(nombre);
                    final Runnable aqui = () -> laFechas(todos, varios, alElegir, atras);
                    // Un mes con muchos archivos se puede ver día por día.
                    if (nombre.startsWith("Todo ") && l.size() > 15) {
                        laDias(nombre, l, varios, alElegir, aqui);
                    } else {
                        laElegir(nombre, l, false, varios, alElegir, aqui);
                    }
                });
        if (atras != null) b.setNegativeButton("Volver", (d, w) -> atras.run());
        else b.setNegativeButton("Cancelar", null);
        b.show();
    }

    private void laDias(final String mes, final List<ListaAudios.Pieza> lista, final boolean varios,
            final Consumer<List<Uri>> alElegir, final Runnable atras) {
        final java.util.Map<String, List<ListaAudios.Pieza>> dias = Fechas.porDia(lista);
        final List<String> nombres = new ArrayList<>(dias.keySet());
        String[] etiquetas = new String[nombres.size() + 1];
        etiquetas[0] = mes + ", " + laCuantos(lista.size());
        for (int i = 0; i < nombres.size(); i++) {
            etiquetas[i + 1] = nombres.get(i) + ", " + laCuantos(dias.get(nombres.get(i)).size());
        }
        new AlertDialog.Builder(this)
                .setTitle("¿Qué día?")
                .setItems(etiquetas, (d, k) -> laElegir(k == 0 ? mes : nombres.get(k - 1),
                        k == 0 ? lista : dias.get(nombres.get(k - 1)), false, varios, alElegir,
                        () -> laDias(mes, lista, varios, alElegir, atras)))
                .setNegativeButton("Volver", (d, w) -> atras.run())
                .show();
    }

    private void fotosPorFecha(final boolean varias, final Consumer<List<Uri>> alElegir) {
        laVideo = false;
        laImagen = true;
        final Runnable otra = () -> elegirArchivo(PEDIDO_IMAGENES, "image/*", varias, alElegir);
        if (checkSelfPermission(permisoLista()) != PackageManager.PERMISSION_GRANTED) {
            alConcederAudios = () -> fotosPorFecha(varias, alElegir);
            alNegarAudios = otra;
            requestPermissions(new String[] {permisoLista()}, PEDIDO_PERMISO_AUDIOS);
            return;
        }
        final boolean[] cancelado = {false};
        final AlertDialog espera = new AlertDialog.Builder(this)
                .setTitle("Buscando tus imágenes")
                .setMessage("Estoy leyendo la lista de imágenes del teléfono. Un momento.")
                .setNegativeButton("Cancelar", (d, w) -> cancelado[0] = true)
                .setCancelable(false)
                .create();
        espera.show();
        final int id = pantallaId;
        new Thread(() -> {
            List<ListaAudios.Pieza> lista = null;
            String error = null;
            try {
                lista = ListaAudios.imagenes(this);
            } catch (Throwable e) {
                Registro.error("leer la lista de imágenes", e);
                error = textoError(e);
            }
            final List<ListaAudios.Pieza> r = lista;
            final String falla = error;
            runOnUiThread(() -> {
                try {
                    espera.dismiss();
                } catch (Exception ignorada) {
                    // la pantalla ya no existe
                }
                if (cancelado[0] || id != pantallaId || isFinishing() || isDestroyed()) return;
                if (falla != null) aviso("No pude leer la lista de imágenes. " + falla);
                else if (r.isEmpty()) aviso("No encontré imágenes en el teléfono.");
                else laFechas(r, varias, alElegir, null);
            });
        }).start();
    }

    private static List<ListaAudios.Pieza> laPorNombre(List<ListaAudios.Pieza> l) {
        List<ListaAudios.Pieza> r = new ArrayList<>(l);
        Collections.sort(r, (a, b) -> Carpeta.natural(a.nombre, b.nombre));
        return r;
    }

    private void laCarpetas(final List<ListaAudios.Pieza> todos, final boolean varios,
            final Consumer<List<Uri>> alElegir, final Runnable atras) {
        final java.util.TreeMap<String, List<ListaAudios.Pieza>> mapa =
                new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (ListaAudios.Pieza p : todos) {
            List<ListaAudios.Pieza> l = mapa.get(p.carpeta);
            if (l == null) {
                l = new ArrayList<>();
                mapa.put(p.carpeta, l);
            }
            l.add(p);
        }
        final List<String> carpetas = new ArrayList<>(mapa.keySet());
        String[] etiquetas = new String[carpetas.size()];
        for (int i = 0; i < etiquetas.length; i++) {
            etiquetas[i] = carpetas.get(i) + ", " + laCuantos(mapa.get(carpetas.get(i)).size());
        }
        new AlertDialog.Builder(this)
                .setTitle("Carpetas con " + laCosas())
                .setItems(etiquetas, (d, k) -> laElegir(carpetas.get(k),
                        laPorNombre(mapa.get(carpetas.get(k))), false, varios, alElegir,
                        () -> laCarpetas(todos, varios, alElegir, atras)))
                .setNegativeButton("Volver", (d, w) -> atras.run())
                .show();
    }

    private void laBuscar(final List<ListaAudios.Pieza> todos, final boolean varios,
            final Consumer<List<Uri>> alElegir, final Runnable atras) {
        final EditText campo = new EditText(this);
        campo.setSingleLine(true);
        campo.setHint("Parte del nombre del " + (laVideo ? "video" : "audio"));
        new AlertDialog.Builder(this)
                .setTitle(laVideo ? "Buscar un video" : "Buscar un audio")
                .setView(campo)
                .setPositiveButton("Buscar", (d, w) -> {
                    String q = normalizar(campo.getText().toString());
                    List<ListaAudios.Pieza> r = new ArrayList<>();
                    for (ListaAudios.Pieza p : todos) {
                        if (!q.isEmpty() && normalizar(p.nombre).contains(q)) r.add(p);
                    }
                    if (r.isEmpty()) {
                        aviso("No encontré " + laCosas() + " con ese nombre.");
                        laBuscar(todos, varios, alElegir, atras);
                    } else {
                        laElegir(r.size() == 1 ? "1 resultado" : r.size() + " resultados", r, true,
                                varios, alElegir, () -> laBuscar(todos, varios, alElegir, atras));
                    }
                })
                .setNegativeButton("Volver", (d, w) -> atras.run())
                .show();
    }

    private void laElegir(String titulo, final List<ListaAudios.Pieza> lista, boolean conCarpeta,
            boolean varios, final Consumer<List<Uri>> alElegir, final Runnable atras) {
        final String[] etiquetas = new String[lista.size()];
        for (int i = 0; i < etiquetas.length; i++) {
            ListaAudios.Pieza p = lista.get(i);
            etiquetas[i] = p.nombre
                    + (laConFecha ? ", " + Fechas.diaYHora(p.fecha) : "")
                    + (p.durMs > 0 ? ", " + textoDuracion(p.durMs / 1000) : "")
                    + (conCarpeta ? ", en " + p.carpeta : "");
        }
        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(titulo)
                .setNegativeButton("Volver", (d, w) -> atras.run());
        if (varios) {
            // Se usan en el orden en que se marcan.
            final java.util.LinkedHashSet<Integer> marcados = new java.util.LinkedHashSet<>();
            b.setMultiChoiceItems(etiquetas, new boolean[etiquetas.length], (d, k, m) -> {
                if (m) marcados.add(k);
                else marcados.remove(k);
            });
            b.setPositiveButton("Usar los marcados", (d, w) -> {
                if (marcados.isEmpty()) {
                    aviso(laImagen ? "No marcaste ninguna imagen."
                            : "No marcaste ningún " + (laVideo ? "video." : "audio."));
                    atras.run();
                    return;
                }
                List<Uri> uris = new ArrayList<>();
                for (int k : marcados) uris.add(lista.get(k).uri);
                alElegir.accept(uris);
            });
        } else {
            b.setItems(etiquetas, (d, k) -> alElegir.accept(Collections.singletonList(lista.get(k).uri)));
        }
        b.show();
    }

    // =====================================================================
    // AYUDAS PARA LAS FUNCIONES DE VIDEO DE LA VERSIÓN 1.3
    // =====================================================================

    /** Pide un video y lee sus datos. */
    private void elegirVideo(final BiConsumer<Uri, Video.Info> alElegir, final Runnable atras) {
        elegirArchivo(PEDIDO_VIDEO, "video/*", false, uris -> {
            final Uri u = uris.get(0);
            final Video.Info[] info = new Video.Info[1];
            trabajar("Revisando el video", "Estoy leyendo los datos del video.",
                    (p, c) -> info[0] = Video.info(this, u),
                    () -> alElegir.accept(u, info[0]), atras);
        });
    }

    /** Lee el sonido de un video a un archivo de trabajo, para escucharlo o editarlo. */
    private void leerSonido(final Uri u, final Video.Info info, final File destino,
            final Runnable alTerminar, final Runnable atras) {
        final File nuevo = new File(destino.getParentFile(), "n_" + destino.getName());
        trabajar("Preparando el video",
                "Estoy leyendo el sonido del video. Mantén la aplicación abierta.",
                (p, c) -> {
                    nuevo.delete();
                    if (!info.audio) return;
                    try {
                        Audio.decodificar(this, u, nuevo, p, c);
                    } catch (Exception e) {
                        nuevo.delete();
                        throw e;
                    }
                },
                () -> {
                    destino.delete();
                    if (info.audio && !nuevo.renameTo(destino)) {
                        mostrarError("No pude guardar el sonido del video. Revisa el espacio del "
                                + "teléfono.", atras);
                        return;
                    }
                    alTerminar.run();
                }, atras);
    }

    private static String textoVideo(String nombre, Video.Info info) {
        return "Video: " + nombre + ". Dura " + textoDuracion(Math.round(info.seg))
                + (info.audio ? "." : " y no tiene sonido.");
    }

    private void videoGuardado(final Uri uri, String nombre, String extra, String textoOtro,
            final Runnable otro) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        nuevaPantalla("Video guardado", this::mostrarMenu);
        String t = "Tu video se guardó en la carpeta Películas, dentro de la carpeta " + Audio.CARPETA
                + ", con el nombre " + guardado + "." + extra;
        texto(t);
        guia("Listo. " + t);
        boton("Reproducir el video", () -> abrirArchivo(uri, "video/mp4"));
        boton("Compartir el video", () -> compartir(uri, "video/mp4"));
        botonEliminar(uri, true);
        botonesDelVideo(uri, guardado);
        boton(textoOtro, otro);
        boton("Volver al menú", this::mostrarMenu);
    }

    /** Reproduce unos segundos de un audio de trabajo y lo avisa en estado. */
    private void oirTramo(final File pcm, long desde, int segundos, final TextView estado,
            String mientras) {
        try {
            final int id = pantallaId;
            if (tts != null) tts.stop();
            reproducir(Audio.tramo(pcm, desde, segundos), () -> {
                if (id == pantallaId) estado.setText("Terminó la escucha.");
            });
            estado.setText(mientras);
        } catch (Exception e) {
            estado.setText("No pude reproducirlo. " + textoError(e));
        }
    }

    // =====================================================================
    // RECORTAR UN VIDEO POR TIEMPO (versión 1.3, sugerencia de Leo, de México)
    // =====================================================================

    private Uri rvUri;
    private String rvNombre;
    private Video.Info rvInfo;
    private File rvPcm;
    private long rvIniMs = 0;
    private long rvFinMs = 0;
    private int rvPunto = 0; // 0 punto de corte anterior, 1 siguiente, 2 corte exacto (2.16)
    private boolean rvDuplicando = false; // duplicar no ofrece el corte exacto
    private int rvPaso = 1;
    private String rvNombreSalida = "Video recortado";
    private Marcas rvMarcas;
    private boolean rvEscribir = false;
    private boolean rvQuitar = false; // eliminar la selección y unir lo que queda
    private static final long[] RV_PASOS = {10000, 1000, 100, 1};

    private void rvCargar(final Uri u, final String nombre, final Video.Info info,
            final Runnable alTerminar, final Runnable atras) {
        final File pcm = cache("recorte_video.pcm");
        leerSonido(u, info, pcm, () -> {
            rvUri = u;
            rvNombre = nombre;
            rvInfo = info;
            rvPcm = info.audio ? pcm : null;
            rvMarcas = info.audio ? new Marcas(pcm, pcm.length() / Audio.BYTES_MARCO) : null;
            rvEscribir = !info.audio;
            rvQuitar = false;
            rvIniMs = 0;
            rvFinMs = (long) (info.seg * 1000);
            String base = sinExtension(nombre);
            rvNombreSalida = base.isEmpty() ? "Video recortado" : base + " recortado";
            alTerminar.run();
        }, atras);
    }

    private void rvBloqueVideo(final Runnable refrescar) {
        texto(rvUri == null ? "Todavía no elegiste el video." : textoVideo(rvNombre, rvInfo));
        boton(rvUri == null ? "Elegir el video" : "Cambiar el video", () ->
                elegirVideo((u, i) -> rvCargar(u, nombreDe(u), i, refrescar, refrescar), refrescar));
    }

    private static String rvTiempo(long ms) {
        long m = ms / 60000;
        long r = ms % 60000;
        String s = String.format(Locale.US, "%d:%02d", m, r / 1000);
        if (r % 1000 != 0) {
            String d = String.format(Locale.US, "%03d", r % 1000);
            while (d.endsWith("0")) d = d.substring(0, d.length() - 1);
            s += "," + d;
        }
        return s;
    }

    private String rvResumen() {
        return "Tramo: desde " + rvTiempo(rvIniMs) + " hasta " + rvTiempo(rvFinMs) + ". Dura "
                + rvTiempo(Math.max(0, rvFinMs - rvIniMs)) + ".";
    }

    private boolean rvLeer(EditText ini, EditText fin, TextView estado) {
        double a = leerTiempo(ini.getText().toString());
        double b = leerTiempo(fin.getText().toString());
        long total = (long) (rvInfo.seg * 1000);
        if (a < 0 || b < 0) {
            estado.setText("No entendí los tiempos. Escríbelos como 1:05 o 1:05,250.");
            return false;
        }
        long x = Math.round(a * 1000);
        long y = Math.min(Math.round(b * 1000), total);
        // Si el final escrito es el último segundo redondeado, se toma el final del video.
        if (Math.round(b * 1000) > total + 1000) {
            estado.setText("El final pasa de la duración del video, que es " + rvTiempo(total) + ".");
            return false;
        }
        if (y - x < 100) {
            estado.setText("El final tiene que estar después del inicio.");
            return false;
        }
        rvIniMs = x;
        rvFinMs = y;
        estado.setText(rvResumen());
        return true;
    }

    /** Busca dónde empezará de verdad el corte y, con ese dato, sigue. */
    private void rvConPunto(final TextView estado, final LongConsumer luego) {
        final Uri u = rvUri;
        final long ini = rvIniMs * 1000;
        if (rvPunto == 2) {
            luego.accept(ini);
            return;
        }
        final boolean siguiente = rvPunto == 1;
        final int id = pantallaId;
        estado.setText("Buscando el punto de corte.");
        new Thread(() -> {
            long punto = -1;
            String error = null;
            try {
                punto = VideoEdicion.puntoDeCorte(this, u, ini, siguiente);
            } catch (Throwable e) {
                error = textoError(e);
            }
            final long r = punto;
            final String falla = error;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                if (falla != null) estado.setText(falla);
                else if (r >= rvFinMs * 1000) {
                    estado.setText("Ese punto de corte queda después del final del tramo. Elige "
                            + "empezar en el punto anterior o alarga el tramo.");
                } else {
                    luego.accept(r);
                }
            });
        }).start();
    }

    private String rvTextoPunto(long us) {
        long ms = us / 1000;
        long dif = ms - rvIniMs;
        if (Math.abs(dif) < 50) return "El corte empezará justo en " + rvTiempo(rvIniMs) + ".";
        if (Math.abs(dif) <= 500) {
            return "El corte empezará en " + rvTiempo(ms) + ", prácticamente donde pediste.";
        }
        return "Atención: el corte empezará en " + rvTiempo(ms) + ", " + rvTiempo(Math.abs(dif))
                + (dif < 0 ? " antes" : " después") + " de lo que pediste, porque ahí está el punto "
                + "de corte del video."
                + (rvDuplicando ? "" : " Si lo quieres justo donde lo marcaste, elige el corte exacto.");
    }

    private void rvBloqueTramo(final Runnable refrescar) {
        rvBloqueTramo(refrescar, false);
    }

    /** Igual; con paraDuplicar (versión 2.8) se quita lo que solo sirve para eliminar un tramo. */
    private void rvBloqueTramo(final Runnable refrescar, final boolean paraDuplicar) {
        rvCampoIni = null;
        rvDuplicando = paraDuplicar;
        if (paraDuplicar && rvPunto == 2) rvPunto = 0;
        final String[] cortes = paraDuplicar ? new String[] {
            "el punto de corte anterior: no se pierde nada, puede sobrar un poco al principio",
            "el punto de corte siguiente: no sobra nada antes, puede faltar un poco al principio"}
                : new String[] {
            "el punto de corte anterior: no se pierde nada, puede sobrar un poco al principio",
            "el punto de corte siguiente: no sobra nada antes, puede faltar un poco al principio",
            "el momento exacto que marqué: vuelve a comprimir la imagen, así que tarda más"};
        if (!rvEscribir) {
            final Marcas m = rvMarcas;
            texto("Escuchas el sonido del video y marcas dónde empieza y dónde termina la selección.");
            bloqueMarcas(m);
            encabezado("Punto de corte");
            texto("Sin volver a comprimir la imagen es más rápido, pero el corte se mueve al punto "
                    + "de corte del video más cercano, a veces unos segundos."
                    + (paraDuplicar ? "" : " El corte exacto respeta lo que marcaste y tarda más."));
            ciclo("Si te quedas con la selección, empieza en", cortes, () -> rvPunto,
                    v -> rvPunto = v);
            final TextView estado = texto("");
            estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            boton("Comprobar dónde empezará el corte", () -> {
                detenerEscucha();
                rvUsarMarcas();
                rvConPunto(estado, r -> estado.setText(rvTextoPunto(r)));
            });
            if (!paraDuplicar) {
                boton("Escuchar cómo queda si elimino la selección", () -> {
                    detenerEscucha();
                    escucharEmpalme(rvPcm, m.desde(), m.hasta(), estado);
                });
            }
            boton("Prefiero escribir los tiempos", () -> {
                rvUsarMarcas();
                rvEscribir = true;
                refrescar.run();
            });
            return;
        }
        if (rvPcm != null) {
            boton("Volver a marcar escuchando", () -> {
                rvEscribir = false;
                refrescar.run();
            });
        }
        texto("Escribe el inicio y el final como minutos y segundos, con milisegundos si quieres, por "
                + "ejemplo 1:05,250. El final se respeta casi exacto; el inicio se mueve al punto de "
                + "corte del video más cercano, a veces unos segundos"
                + (paraDuplicar ? "." : ", salvo que elijas el corte exacto."));
        final EditText ini = campoNombre("Inicio", rvTiempo(rvIniMs));
        final EditText fin = campoNombre("Final", rvTiempo(rvFinMs));
        final TextView estado = texto(rvResumen());
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Usar los tiempos escritos", () -> rvLeer(ini, fin, estado));
        ciclo("Paso de ajuste", new String[] {"10 segundos", "1 segundo", "una décima de segundo",
            "1 milisegundo"}, () -> rvPaso, v -> rvPaso = v);
        final String[] nombres = {"Inicio antes", "Inicio después", "Final antes", "Final después"};
        for (int k = 0; k < 4; k++) {
            final int cual = k;
            boton(nombres[k], () -> {
                if (!rvLeer(ini, fin, estado)) return;
                long total = (long) (rvInfo.seg * 1000);
                long d = (cual % 2 == 0 ? -1 : 1) * RV_PASOS[rvPaso];
                if (cual < 2) rvIniMs = Math.max(0, Math.min(rvIniMs + d, rvFinMs - 100));
                else rvFinMs = Math.min(total, Math.max(rvFinMs + d, rvIniMs + 100));
                ini.setText(rvTiempo(rvIniMs));
                fin.setText(rvTiempo(rvFinMs));
                estado.setText(rvResumen());
            });
        }
        ciclo("El corte empieza en", cortes, () -> rvPunto, v -> rvPunto = v);
        boton("Comprobar dónde empezará el corte", () -> {
            if (rvLeer(ini, fin, estado)) rvConPunto(estado, r -> estado.setText(rvTextoPunto(r)));
        });
        if (rvPcm != null) {
            boton("Escuchar el principio del corte, 5 segundos", () -> {
                if (!rvLeer(ini, fin, estado)) return;
                rvConPunto(estado, r -> {
                    long desde = r * Audio.HZ / 1000000;
                    int s = (int) Math.max(1, Math.min(5, (rvFinMs * 1000 - r) / 1000000));
                    oirTramo(rvPcm, desde, s, estado, rvTextoPunto(r) + " Escuchando el principio.");
                });
            });
            boton("Escuchar el final del tramo, 5 segundos", () -> {
                if (!rvLeer(ini, fin, estado)) return;
                long desdeMs = Math.max(rvIniMs, rvFinMs - 5000);
                int s = (int) Math.max(1, Math.round((rvFinMs - desdeMs) / 1000.0));
                oirTramo(rvPcm, desdeMs * Audio.HZ / 1000, s, estado, "Escuchando el final.");
            });
        } else {
            texto("Este video no tiene sonido, así que no hay nada que escuchar antes de guardar.");
        }
        rvCampoIni = ini;
        rvCampoFin = fin;
        rvEstado = estado;
    }

    private EditText rvCampoIni;
    private EditText rvCampoFin;
    private TextView rvEstado;

    /** Pasa las marcas puestas al escuchar a los tiempos del recorte. */
    private void rvUsarMarcas() {
        long total = (long) (rvInfo.seg * 1000);
        Marcas m = rvMarcas;
        rvIniMs = Math.max(0, Math.min(m.desde() * 1000 / Audio.HZ, total - 100));
        // Sin marca de fin, o marcado en el final del sonido, se toma el final del video.
        rvFinMs = m.fin < 0 || m.fin >= m.total - Audio.HZ / 10 ? total
                : Math.max(rvIniMs + 100, Math.min(m.fin * 1000 / Audio.HZ, total));
    }

    private void rvBloqueGuardar(final Runnable volverAqui) {
        final EditText nombre = campoNombre("Nombre del video", rvNombreSalida);
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        for (int k = 0; k < 2; k++) {
            final boolean quitar = k == 1;
            boton(quitar ? "Eliminar la selección y guardar lo que queda, unido"
                    : "Guardar la selección como video aparte", () -> {
                detenerEscucha();
                if (!rvEscribir) {
                    rvUsarMarcas();
                } else if (rvCampoIni != null && !rvLeer(rvCampoIni, rvCampoFin, rvEstado)) {
                    aviso(rvEstado.getText().toString());
                    return;
                }
                long total = (long) (rvInfo.seg * 1000);
                if (rvIniMs < 100 && rvFinMs >= total - 100) {
                    String m = quitar ? "La selección es todo el video: si la elimino no quedaría "
                            + "nada." : "La selección es todo el video. Pon primero una marca de "
                            + "inicio o de fin.";
                    estado.setText(m);
                    return;
                }
                rvQuitar = quitar;
                rvNombreSalida = nombre.getText().toString();
                if (rvPunto == 2) rvExportarExacto(quitar, volverAqui);
                else if (quitar) rvExportarSinTramo(volverAqui);
                else rvExportar(volverAqui);
            });
        }
    }

    /**
     * Corte exacto (versión 2.16): se vuelve a escribir la imagen cuadro por cuadro, con la imagen y
     * el sonido empezando juntos. Sirve para quedarse con la selección o para quitarla.
     */
    private void rvExportarExacto(final boolean quitar, final Runnable volverAqui) {
        final Uri video = rvUri;
        final Video.Info info = rvInfo;
        final File pcm = rvPcm;
        final long iniMs = rvIniMs;
        final long finMs = rvFinMs;
        final long totalMs = (long) (info.seg * 1000);
        final boolean hayAntes = iniMs >= 100;
        final boolean hayDespues = finMs < totalMs - 100;
        final String nombre = nombreArchivo(rvNombreSalida, "Video recortado") + ".mp4";
        final File imagen = cache("rv_imagen.mp4");
        final File entero = cache("rv_entero.pcm");
        final File tmpPcm = cache("rv_tramo.pcm");
        final File m4a = cache("rv_audio.m4a");
        final File salida = cache("rv_salida.mp4");
        final Uri[] resultado = new Uri[1];
        trabajar(quitar ? "Eliminando la selección" : "Recortando el video",
                "Estoy haciendo el corte exacto. Vuelvo a comprimir la imagen, así que un video largo "
                        + "puede tardar varios minutos. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        List<long[]> tramos = new ArrayList<>();
                        if (!quitar) {
                            tramos.add(new long[] {iniMs * 1000,
                                    hayDespues ? finMs * 1000 : Long.MAX_VALUE});
                        } else {
                            if (hayAntes) tramos.add(new long[] {0, iniMs * 1000});
                            if (hayDespues) tramos.add(new long[] {finMs * 1000, Long.MAX_VALUE});
                        }
                        FotoEnVideo.conservarTramos(this, video, info, tramos, 1.0, imagen,
                                escalar(p, 0, 85), c);
                        File listo = imagen;
                        if (pcm != null) {
                            long marcos = Math.max(1, Math.round(info.seg * Audio.HZ));
                            long a = iniMs * Audio.HZ / 1000;
                            long b = hayDespues ? finMs * Audio.HZ / 1000 : marcos;
                            VideoEdicion.ajustarLargo(pcm, entero, marcos, c);
                            if (!quitar) Audio.recortarPcm(entero, tmpPcm, a, b, null, c);
                            else if (hayAntes && hayDespues) {
                                Edicion.quitarTramo(entero, tmpPcm, a, b, null, c);
                            } else if (hayAntes) Audio.recortarPcm(entero, tmpPcm, 0, a, null, c);
                            else Audio.recortarPcm(entero, tmpPcm, b, marcos, null, c);
                            Audio.pcmAM4a(tmpPcm, m4a, escalar(p, 85, 93), c);
                            double queda = tmpPcm.length() / (double) Audio.BYTES_MARCO / Audio.HZ;
                            FotoEnVideo.ponerSonido(this, imagen, video, m4a, false, info.giro, queda,
                                    salida, c);
                            listo = salida;
                        }
                        resultado[0] = Audio.guardar(this, listo, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        imagen.delete();
                        entero.delete();
                        tmpPcm.delete();
                        m4a.delete();
                        salida.delete();
                    }
                },
                () -> videoGuardado(resultado[0], nombre,
                        " El corte fue exacto: " + (quitar ? "quité" : "conservé") + " desde "
                                + rvTiempo(iniMs) + " hasta " + rvTiempo(finMs) + ".",
                        "Recortar otra vez el mismo video",
                        () -> empezar(this::rvPasoTramo, this::rvManual)),
                volverAqui);
    }

    /** Guarda el video sin la selección: lo de antes unido con lo de después. */
    private void rvExportarSinTramo(final Runnable volverAqui) {
        final Uri video = rvUri;
        final File pcm = rvPcm;
        final int giro = rvInfo.giro;
        final double seg = rvInfo.seg;
        final long iniMs = rvIniMs;
        final long finMs = rvFinMs;
        final long totalMs = (long) (seg * 1000);
        final boolean hayAntes = iniMs >= 100;
        final boolean hayDespues = finMs < totalMs - 100;
        final String nombre = nombreArchivo(rvNombreSalida, "Video recortado") + ".mp4";
        final File antes = cache("rv_antes.mp4");
        final File despues = cache("rv_despues.mp4");
        final File junto = cache("rv_junto.mp4");
        final File salida = cache("rv_salida.mp4");
        final File entero = cache("rv_entero.pcm");
        final File tmpPcm = cache("rv_tramo.pcm");
        final File m4a = cache("rv_audio.m4a");
        final Uri[] resultado = new Uri[1];
        final long[] sigue = {0}; // dónde vuelve a empezar el video, en microsegundos
        trabajar("Eliminando la selección",
                "Estoy quitando el tramo y uniendo lo que queda sin volver a comprimir la imagen. "
                        + "Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        if (hayDespues) {
                            try {
                                sigue[0] = VideoEdicion.puntoDeCorte(this, video, finMs * 1000, true);
                            } catch (Exception e) {
                                throw new Exception("Después del fin marcado el video no tiene otro "
                                        + "punto de corte. Mueve la marca de fin un poco atrás, o "
                                        + "bórrala para eliminar hasta el final.");
                            }
                        }
                        if (hayAntes) {
                            VideoEdicion.copiar(this, video, null, false, giro, 0, iniMs * 1000, 1.0,
                                    antes, escalar(p, 0, 25), c);
                        }
                        if (hayDespues) {
                            VideoEdicion.copiar(this, video, null, false, giro, sigue[0],
                                    Long.MAX_VALUE, 1.0, despues, escalar(p, 25, 45), c);
                        }
                        File imagen = hayAntes ? antes : despues;
                        if (hayAntes && hayDespues) {
                            List<Unir.Clip> partes = new ArrayList<>();
                            partes.add(Unir.leer(this, Uri.fromFile(antes), "la primera parte"));
                            partes.add(Unir.leer(this, Uri.fromFile(despues), "la segunda parte"));
                            Unir.unir(this, partes, junto, escalar(p, 45, 60), c);
                            imagen = junto;
                        }
                        File fin = imagen;
                        if (pcm != null) {
                            long marcos = Math.max(1, Math.round(seg * Audio.HZ));
                            long a = iniMs * Audio.HZ / 1000;
                            long b = sigue[0] * Audio.HZ / 1000000;
                            VideoEdicion.ajustarLargo(pcm, entero, marcos, c);
                            if (hayAntes && hayDespues) {
                                Edicion.quitarTramo(entero, tmpPcm, a, b, null, c);
                            } else if (hayAntes) {
                                Audio.recortarPcm(entero, tmpPcm, 0, a, null, c);
                            } else {
                                Audio.recortarPcm(entero, tmpPcm, b, marcos, null, c);
                            }
                            Audio.pcmAM4a(tmpPcm, m4a, escalar(p, 60, 80), c);
                            double queda = tmpPcm.length() / (double) Audio.BYTES_MARCO / Audio.HZ;
                            Video.unirConAudio(this, Uri.fromFile(imagen), m4a, giro, queda, salida,
                                    escalar(p, 80, 92), c);
                            fin = salida;
                        }
                        resultado[0] = Audio.guardar(this, fin, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        antes.delete();
                        despues.delete();
                        junto.delete();
                        salida.delete();
                        entero.delete();
                        tmpPcm.delete();
                        m4a.delete();
                    }
                },
                () -> {
                    String extra = " Quité la selección.";
                    if (hayDespues) {
                        long ms = sigue[0] / 1000;
                        extra = " Quité desde " + rvTiempo(hayAntes ? iniMs : 0) + " hasta "
                                + rvTiempo(ms) + ".";
                        if (ms - finMs >= 50) {
                            extra += " Son " + rvTiempo(ms - finMs) + " más de lo marcado, porque ahí "
                                    + "está el siguiente punto de corte del video.";
                        }
                    }
                    videoGuardado(resultado[0], nombre, extra, "Recortar otra vez el mismo video",
                            () -> empezar(this::rvPasoTramo, this::rvManual));
                }, volverAqui);
    }

    private void rvExportar(final Runnable volverAqui) {
        final Uri video = rvUri;
        final File pcm = rvPcm;
        final int giro = rvInfo.giro;
        final long ini = rvIniMs * 1000;
        final boolean hastaElFinal = rvFinMs >= (long) (rvInfo.seg * 1000);
        final long fin = hastaElFinal ? Long.MAX_VALUE : rvFinMs * 1000;
        final long finAudioMs = rvFinMs;
        final boolean siguiente = rvPunto == 1;
        final String nombre = nombreArchivo(rvNombreSalida, "Video recortado") + ".mp4";
        final File tmp = cache("rv_salida.mp4");
        final File tmpPcm = cache("rv_tramo.pcm");
        final File m4a = cache("rv_audio.m4a");
        final Uri[] resultado = new Uri[1];
        final long[] real = {0};
        trabajar("Recortando el video",
                "Estoy copiando el tramo que elegiste sin volver a comprimir la imagen. Mantén la "
                        + "aplicación abierta.",
                (p, c) -> {
                    try {
                        real[0] = VideoEdicion.puntoDeCorte(this, video, ini, siguiente);
                        if (real[0] >= finAudioMs * 1000) {
                            throw new Exception("El punto de corte queda después del final del tramo. "
                                    + "Elige empezar en el punto anterior o alarga el tramo.");
                        }
                        boolean copia = pcm != null && VideoEdicion.audioCopiable(this, video);
                        File nuevo = null;
                        if (pcm != null && !copia) {
                            Audio.recortarPcm(pcm, tmpPcm, real[0] * Audio.HZ / 1000000,
                                    finAudioMs * Audio.HZ / 1000, null, c);
                            Audio.pcmAM4a(tmpPcm, m4a, escalar(p, 0, 40), c);
                            nuevo = m4a;
                        }
                        VideoEdicion.copiar(this, video, nuevo, copia, giro, real[0], fin, 1.0, tmp,
                                escalar(p, 40, 92), c);
                        resultado[0] = Audio.guardar(this, tmp, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        tmp.delete();
                        tmpPcm.delete();
                        m4a.delete();
                    }
                },
                () -> videoGuardado(resultado[0], nombre, " " + rvTextoPunto(real[0]),
                        "Recortar otro tramo del mismo video",
                        () -> empezar(this::rvPasoTramo, this::rvManual)),
                volverAqui);
    }

    private void rvInicio() {
        nuevaPantalla("Recortar un video", this::mostrarMenu);
        String t = "Vamos a recortar un video. Escuchas su sonido y marcas con un botón dónde empieza "
                + "y dónde termina la selección; después te quedas con ella o la eliminas. Te guiaré "
                + "en tres pasos: el video, el tramo y guardar. No se vuelve a comprimir la imagen, así que es rápido y no pierde "
                + "calidad, pero el inicio puede moverse un poco hasta el punto de corte del video.";
        texto(t);
        guia(t);
        boton("Comenzar", this::rvPasoVideo);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void rvPasoVideo() {
        nuevaPantalla("Paso 1: el video a recortar", this::rvInicio);
        guia("Elige el video que quieres recortar.");
        rvBloqueVideo(this::rvPasoVideo);
        if (rvUri != null) boton("Siguiente: elegir el tramo", this::rvPasoTramo);
        boton("Atrás", this::rvInicio);
    }

    private void rvPasoTramo() {
        nuevaPantalla("Paso 2: el tramo del video", this::rvPasoVideo);
        guia("Escucha y marca dónde empieza y dónde termina la selección.");
        rvBloqueTramo(this::rvPasoTramo);
        boton("Siguiente: guardar", () -> {
            detenerEscucha();
            if (!rvEscribir) {
                rvUsarMarcas();
                rvPasoGuardar();
            } else if (rvLeer(rvCampoIni, rvCampoFin, rvEstado)) {
                rvPasoGuardar();
            }
        });
        boton("Atrás", this::rvPasoVideo);
    }

    private void rvPasoGuardar() {
        nuevaPantalla("Paso 3: guardar el recorte", this::rvPasoTramo);
        guia("Último paso. Escribe el nombre y guarda el video.");
        texto(rvResumen());
        rvCampoIni = null;
        rvBloqueGuardar(this::rvPasoGuardar);
        boton("Atrás", this::rvPasoTramo);
    }

    private void rvManual() {
        nuevaPantalla("Recortar un video, modo manual", this::mostrarMenu);
        encabezado("Video");
        rvBloqueVideo(this::rvManual);
        if (rvUri != null) {
            encabezado("Tramo");
            rvBloqueTramo(this::rvManual);
            encabezado("Guardar");
            rvBloqueGuardar(this::rvManual);
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // TALLER DE AUDIO: SEGUIR EDITANDO SIN HACER COPIAS (versión 2.8, sugerencia de DJ Cobra,
    // de Bolivia)
    // =====================================================================

    private static final int PEDIDO_TALLER = 28;
    private static final int TL_MUESTRA_SEG = 15;
    private static final double[] TL_DB = {-9, -6, -3, 3, 6, 9, 12};
    private static final String[] TL_DB_TXT = {"bajar 9 decibelios", "bajar 6 decibelios",
        "bajar 3 decibelios", "subir 3 decibelios", "subir 6 decibelios, el doble de fuerte",
        "subir 9 decibelios", "subir 12 decibelios"};
    private static final double[] TL_VEL = {0.75, 0.9, 1.1, 1.25, 1.5, 2.0};
    private static final String[] TL_VEL_TXT = {"más lento, a 0,75", "un poco más lento, a 0,9",
        "un poco más rápido, a 1,1", "más rápido, a 1,25", "bastante más rápido, a 1,5",
        "el doble de rápido"};
    private static final double[] TL_TONO = {-6, -4, -2, -1, 1, 2, 4, 6};
    private static final String[] TL_TONO_TXT = {"6 semitonos más grave", "4 semitonos más grave",
        "2 semitonos más grave", "1 semitono más grave", "1 semitono más agudo",
        "2 semitonos más agudo", "4 semitonos más agudo", "6 semitonos más agudo"};
    private static final int[] TL_DESV = {0, 1, 2, 3, 5, 10};
    private static final String[] TL_DESV_TXT = {"sin desvanecer", "1 segundo", "2 segundos",
        "3 segundos", "5 segundos", "10 segundos"};

    private String tlNombre = "";
    private File tlOrig;
    private File tlAct;
    private File tlAnt; // el audio justo antes del último cambio; sirve para deshacerlo
    private final List<String> tlCambios = new ArrayList<>();
    private String tlUltimoCambio = "";
    private String tlAviso = "";
    private int tlDb = 4;
    private int tlVelOp = 3;
    private int tlTonoOp = 4;
    private int tlDesvIni = 0;
    private int tlDesvFin = 2;
    private int tlRuidoOp = 1;
    private int tlSqMin = 1;
    private int tlSqDejar = 1;
    private int tlSqSens = 1;
    private int tlFormato = 0;
    private String tlNombreSalida = "";
    private Marcas tlMarcas;
    // Taller de video (versión 2.10, sugerencia de Camila, de Argentina): el mismo taller, con un video.
    private Uri tlVideo;
    private Video.Info tlVideoInfo;
    // Los tramos del video original que se conservan, en orden, cada uno {desde, hasta} en
    // microsegundos (versión 2.12). El audio actual es la suma de esos tramos a la velocidad tlVel.
    private List<long[]> tlSegs = new ArrayList<>();
    private double tlVel = 1; // cuántas veces más rápido que el original va el audio actual
    private List<long[]> tlAntSegs = new ArrayList<>();
    private double tlAntVel = 1;
    private volatile List<long[]> tlPendSegs; // los tramos que deja el cambio que se está aplicando
    private double tlPendVel = 1;

    private void tlLimpiar() {
        if (tlAct != null && !tlAct.equals(tlOrig)) tlAct.delete();
        if (tlAnt != null && !tlAnt.equals(tlOrig)) tlAnt.delete();
        if (tlOrig != null) tlOrig.delete();
        tlOrig = null;
        tlAct = null;
        tlAnt = null;
        tlVideo = null;
        tlVideoInfo = null;
        tlSegs = new ArrayList<>();
        tlVel = 1;
        tlAntSegs = new ArrayList<>();
        tlAntVel = 1;
        tlPendSegs = null;
        tlPendVel = 1;
        tlMarcas = null;
        tlCambios.clear();
        tlUltimoCambio = "";
        tlAviso = "";
        tlSubs.clear();
        tlSubsPara = "";
        tlSubsPagina = 0;
    }

    private long tlMarcos() {
        return tlAct == null ? 0 : tlAct.length() / Audio.BYTES_MARCO;
    }

    /** Un nombre de archivo de trabajo que no esté en uso como original, actual ni anterior. */
    private File tlLibre() {
        String[] nombres = {"taller_a.pcm", "taller_b.pcm", "taller_c.pcm"};
        for (String n : nombres) {
            File f = cache(n);
            if (!f.equals(tlAct) && !f.equals(tlAnt) && !f.equals(tlOrig)) return f;
        }
        return cache("taller_d.pcm");
    }

    private void tlBorrar(File f) {
        if (f != null && !f.equals(tlOrig) && !f.equals(tlAct) && !f.equals(tlAnt)) f.delete();
    }

    private void twInicio() {
        nuevaPantalla("Taller de video", this::mostrarMenu);
        if (tlVideo == null) tlLimpiar();
        if (tlAct != null && tlAct.exists()) {
            tlPantalla();
            return;
        }
        String t = "El taller de video te deja aplicar varios cambios seguidos a un mismo video, sin "
                + "guardar una copia después de cada uno: volumen, tono, reducir el ruido, desvanecer, "
                + "quitar los silencios largos, conservar o quitar un fragmento y cambiar la "
                + "velocidad. Eliges el video una sola vez, "
                + "vas aplicando cambios en el orden que quieras, y guardas un solo archivo al final. "
                + "La imagen solo se vuelve a comprimir si quitas partes de en medio, para que el corte "
                + "caiga en el momento exacto; en ese caso guardar tarda más.";
        texto(t);
        guia(t);
        boton("Elegir el video", () -> elegirVideo((u, i) -> twCargar(u, nombreDe(u), i), this::twInicio));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void twCargar(final Uri u, final String nombre, final Video.Info info) {
        if (!info.audio) {
            mostrarError("Este video no tiene sonido, así que no hay nada que cambiar con el taller.",
                    this::twInicio);
            return;
        }
        final File original = cache("taller_orig.pcm");
        leerSonido(u, info, original, () -> {
            tlLimpiar();
            tlOrig = original;
            tlAct = original;
            tlVideo = u;
            tlVideoInfo = info;
            tlSegs.add(new long[] {0, Math.round(original.length() / Audio.BYTES_MARCO
                    * 1000000.0 / Audio.HZ)});
            tlNombre = nombre;
            String base = sinExtension(nombre);
            tlNombreSalida = base.isEmpty() ? "Video editado" : base + " editado";
            tlPantalla();
        }, this::twInicio);
    }

    private void tlInicio() {
        nuevaPantalla("Taller de audio", this::mostrarMenu);
        if (tlVideo != null) tlLimpiar();
        if (tlAct != null && tlAct.exists()) {
            tlPantalla();
            return;
        }
        String t = "El taller te deja aplicar varios cambios seguidos a un mismo audio, por ejemplo "
                + "recortar, quitar silencios, limpiar el ruido, subir el volumen y desvanecer el "
                + "final, sin guardar una copia después de cada uno. Eliges el audio una sola vez, "
                + "vas aplicando cambios en el orden que quieras, y guardas un solo archivo al "
                + "final. Puedes deshacer el último cambio o volver al audio original.";
        texto(t);
        guia(t);
        boton("Elegir el audio", () -> elegirArchivo(PEDIDO_TALLER, "audio/*", false, uris ->
                tlCargar(uris.get(0), nombreDe(uris.get(0)))));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void tlCargar(final Uri u, final String nombre) {
        final File original = cache("taller_orig.pcm");
        prepararAudio(u, nombre, original, marcos -> {
            if (tlAct != null && !tlAct.equals(tlOrig)) tlAct.delete();
            if (tlAnt != null && !tlAnt.equals(tlOrig)) tlAnt.delete();
            tlOrig = original;
            tlAct = original;
            tlAnt = null;
            tlVideo = null;
            tlVideoInfo = null;
            tlSegs = new ArrayList<>();
            tlVel = 1;
            tlCambios.clear();
            tlUltimoCambio = "";
            tlAviso = "";
            tlNombre = nombre;
            String base = sinExtension(nombre);
            tlNombreSalida = base.isEmpty() ? "Audio editado" : base + " editado";
            tlPantalla();
        }, this::tlInicio);
    }

    /** La pantalla central del taller: lo que llevas hecho y todos los cambios posibles. */
    private void tlPantalla() {
        nuevaPantalla(tlVideo != null ? "Taller de video" : "Taller de audio", this::mostrarMenu);
        final StringBuilder t = new StringBuilder((tlVideo != null ? "Video: " : "Audio: ") + tlNombre
                + ". Ahora dura "
                + duracion(tlMarcos()) + ".");
        if (tlCambios.isEmpty()) {
            t.append(" Todavía no le aplicaste ningún cambio.");
        } else {
            t.append(" Cambios aplicados, en orden: ");
            for (int i = 0; i < tlCambios.size(); i++) {
                t.append(i + 1).append(", ").append(tlCambios.get(i)).append(". ");
            }
        }
        if (!tlAviso.isEmpty()) t.append(" ").append(tlAviso);
        final TextView resumen = texto(t.toString());
        resumen.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        guia(t.toString());
        encabezado("Aplicar un cambio");
        boton("Recortar: conservar o quitar un fragmento", this::tlRecorte);
        boton("Quitar los silencios largos", this::tlSilencios);
        boton("Reducir el ruido de fondo", this::tlRuido);
        boton("Cambiar el volumen", this::tlVolumen);
        boton("Cambiar la velocidad, conservando el tono", this::tlVelocidad);
        boton("Cambiar el tono", this::tlTono);
        boton("Desvanecer el inicio y el final", this::tlDesvanecer);
        if (tlVideo != null) {
            boton("Agregar efectos de sonido", this::tlEfectosAbrir);
            boton(tlSubsSirven() ? "Subtítulos: hay " + tlSubs.size() + ", revisar o quitar"
                    : "Poner subtítulos automáticos", this::tlSubtitulos);
            if (!tlSubs.isEmpty() && !tlSubsSirven()) {
                texto("Cambiaste la duración o la velocidad después de crear los subtítulos, así que "
                        + "ya no coinciden y no se guardarán. Vuelve a crearlos al terminar los cambios.");
            }
        }
        encabezado("Escuchar y guardar");
        boton("Escuchar cómo va el audio", this::tlEscucharAvance);
        if (tlAnt != null) {
            boton("Deshacer el último cambio: " + tlUltimoCambio, () -> {
                File quitar = tlAct;
                tlAct = tlAnt;
                tlAnt = null;
                tlSegs = tlAntSegs;
                tlVel = tlAntVel;
                tlBorrar(quitar);
                if (!tlCambios.isEmpty()) tlCambios.remove(tlCambios.size() - 1);
                tlUltimoCambio = "";
                tlAviso = "Deshice el último cambio.";
                tlPantalla();
            });
        }
        if (!tlCambios.isEmpty()) {
            boton("Volver al audio original, sin ningún cambio", () ->
                    new AlertDialog.Builder(this)
                            .setTitle("¿Volver al audio original?")
                            .setMessage("Se pierden los " + tlCambios.size() + " cambios aplicados.")
                            .setPositiveButton("Volver al original", (d, c) -> {
                                if (tlAct != null && !tlAct.equals(tlOrig)) tlAct.delete();
                                if (tlAnt != null && !tlAnt.equals(tlOrig)) tlAnt.delete();
                                tlAct = tlOrig;
                                tlAnt = null;
                                if (tlVideo != null) {
                                    tlSegs = new ArrayList<>();
                                    tlSegs.add(new long[] {0, Math.round(tlMarcos() * 1000000.0
                                            / Audio.HZ)});
                                }
                                tlVel = 1;
                                tlCambios.clear();
                                tlUltimoCambio = "";
                                tlAviso = "Volví al audio original.";
                                tlPantalla();
                            })
                            .setNegativeButton("Cancelar", null)
                            .show());
        }
        if (tlVideo != null) {
            boton("Guardar el video", this::tlGuardarVideo);
            boton("Elegir otro video", () -> elegirVideo((u, i) -> twCargar(u, nombreDe(u), i),
                    this::tlPantalla));
        } else {
            boton("Guardar el audio", this::tlGuardar);
            boton("Elegir otro audio", () -> elegirArchivo(PEDIDO_TALLER, "audio/*", false, uris ->
                    tlCargar(uris.get(0), nombreDe(uris.get(0)))));
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    private void tlEscucharAvance() {
        nuevaPantalla("Escuchar el audio del taller", this::tlPantalla);
        final TextView estado = texto("Toca Escuchar para oír cómo va. Se escuchan los primeros "
                + "30 segundos.");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar", () -> escucharPcm(tlAct, 0, 30, estado, "Escuchando.",
                "Terminó la muestra."));
        boton("Detener", () -> {
            detenerVista();
            estado.setText("Detenido.");
        });
        boton("Atrás", () -> {
            detenerVista();
            tlPantalla();
        });
    }

    /** Una de las operaciones que se aplican a un audio de trabajo: entrada, salida. */
    private interface TlOperacion {
        void hacer(File entrada, File salida, Audio.Progreso p, Audio.Cancelado c) throws Exception;
    }

    private void tlAplicarOp(String descripcion, String titulo, String detalle, final TlOperacion op) {
        final File entrada = tlAct;
        final File salida = tlLibre();
        tlAplicarConSalida(descripcion, titulo, detalle, entrada, salida, op);
    }

    private void tlAplicarConSalida(final String descripcion, String titulo, String detalle,
            final File entrada, final File salida, final TlOperacion op) {
        final double pendVel = tlPendVel;
        tlPendSegs = null;
        tlPendVel = 1;
        trabajar(titulo, detalle, (p, c) -> {
            salida.delete();
            try {
                op.hacer(entrada, salida, p, c);
            } catch (Exception e) {
                salida.delete();
                throw e;
            }
        }, () -> {
            if (!salida.exists() || salida.length() == 0) {
                mostrarError("El cambio no produjo audio. Prueba con otros ajustes.", this::tlPantalla);
                return;
            }
            File viejo = tlAnt;
            tlAntSegs = tlSegs;
            tlAntVel = tlVel;
            if (tlPendSegs != null) tlSegs = tlPendSegs;
            tlPendSegs = null;
            tlVel *= pendVel;
            tlAnt = tlAct;
            tlAct = salida;
            tlBorrar(viejo);
            tlCambios.add(descripcion);
            tlUltimoCambio = descripcion;
            tlAviso = "Apliqué: " + descripcion + ". Ahora el audio dura " + duracion(tlMarcos()) + ".";
            tlPantalla();
        }, this::tlPantalla);
    }

    /** Escucha cómo suena un cambio aplicado a los primeros segundos del audio actual. */
    private void tlMuestra(final TlOperacion op, final TextView estado) {
        detenerVista();
        if (tts != null) tts.stop();
        final int id = pantallaId;
        final File actual = tlAct;
        final File mIn = cache("taller_muestra_in.pcm");
        final File mOut = cache("taller_muestra_out.pcm");
        estado.setText("Preparando el ejemplo.");
        new Thread(() -> {
            String error = null;
            short[] datos = null;
            try {
                long total = actual.length() / Audio.BYTES_MARCO;
                long fin = Math.min(total, (long) TL_MUESTRA_SEG * Audio.HZ);
                Audio.recortarPcm(actual, mIn, 0, fin, null, () -> false);
                op.hacer(mIn, mOut, null, () -> false);
                datos = Audio.tramo(mOut, 0, TL_MUESTRA_SEG * 2);
            } catch (Throwable e) {
                error = textoError(e);
            } finally {
                mIn.delete();
                mOut.delete();
            }
            final short[] d = datos;
            final String falla = error;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                if (falla != null) {
                    estado.setText(falla);
                    return;
                }
                estado.setText("Escuchando el ejemplo.");
                reproducir(d, () -> {
                    if (id != pantallaId) return;
                    estado.setText("Terminó el ejemplo.");
                });
            });
        }).start();
    }

    private void tlVolumen() {
        nuevaPantalla("Taller: cambiar el volumen", this::tlPantalla);
        guia("Elige cuánto cambiar el volumen y toca Aplicar.");
        texto("Al subir el volumen, un limitador frena las partes más fuertes para que no se "
                + "distorsionen.");
        ciclo("Cambio de volumen", TL_DB_TXT, () -> tlDb, v -> tlDb = v);
        // El cambio se lee al tocar, porque el ciclo cambia tlDb después de crear la pantalla.
        final TlOperacion op = (in, out, p, c) -> {
            double db = TL_DB[tlDb];
            Volumen.aArchivo(in, out, Volumen.deDb(db), db > 0, p, c);
        };
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar un ejemplo con los primeros " + TL_MUESTRA_SEG + " segundos",
                () -> tlMuestra(op, estado));
        boton("Aplicar este cambio", () -> {
            detenerVista();
            tlAplicarOp("volumen: " + TL_DB_TXT[tlDb], "Cambiando el volumen",
                    "Estoy cambiando el volumen del audio. Mantén la aplicación abierta.", op);
        });
        boton("Atrás", () -> {
            detenerVista();
            tlPantalla();
        });
    }

    private void tlVelocidad() {
        nuevaPantalla("Taller: cambiar la velocidad", this::tlPantalla);
        guia("Elige la velocidad y toca Aplicar. El tono se conserva.");
        texto("La voz se oye más rápida o más lenta sin volverse más aguda ni más grave.");
        ciclo("Velocidad", TL_VEL_TXT, () -> tlVelOp, v -> tlVelOp = v);
        final TlOperacion op = (in, out, p, c) ->
                Edicion.velocidad(in, out, TL_VEL[tlVelOp], true, p, c);
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar un ejemplo con los primeros " + TL_MUESTRA_SEG + " segundos",
                () -> tlMuestra(op, estado));
        boton("Aplicar este cambio", () -> {
            detenerVista();
            tlPendVel = TL_VEL[tlVelOp];
            tlAplicarOp("velocidad: " + TL_VEL_TXT[tlVelOp], "Cambiando la velocidad",
                    "Estoy cambiando la velocidad del audio. Mantén la aplicación abierta.", op);
        });
        boton("Atrás", () -> {
            detenerVista();
            tlPantalla();
        });
    }

    private void tlTono() {
        nuevaPantalla("Taller: cambiar el tono", this::tlPantalla);
        guia("Elige cuánto cambiar el tono y toca Aplicar. La duración no cambia.");
        texto("Un semitono es un escalón de la escala musical. Doce semitonos son una octava.");
        ciclo("Tono", TL_TONO_TXT, () -> tlTonoOp, v -> tlTonoOp = v);
        final TlOperacion op = (in, out, p, c) -> Edicion.tono(in, out, TL_TONO[tlTonoOp], p, c);
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar un ejemplo con los primeros " + TL_MUESTRA_SEG + " segundos",
                () -> tlMuestra(op, estado));
        boton("Aplicar este cambio", () -> {
            detenerVista();
            tlAplicarOp("tono: " + TL_TONO_TXT[tlTonoOp], "Cambiando el tono",
                    "Estoy cambiando el tono del audio. Mantén la aplicación abierta.", op);
        });
        boton("Atrás", () -> {
            detenerVista();
            tlPantalla();
        });
    }

    private void tlDesvanecer() {
        nuevaPantalla("Taller: desvanecer", this::tlPantalla);
        guia("Elige cuánto dura el desvanecimiento del inicio y del final, y toca Aplicar.");
        texto("Al inicio el sonido sube poco a poco; al final baja poco a poco hasta el silencio.");
        ciclo("Desvanecer el inicio", TL_DESV_TXT, () -> tlDesvIni, v -> tlDesvIni = v);
        ciclo("Desvanecer el final", TL_DESV_TXT, () -> tlDesvFin, v -> tlDesvFin = v);
        boton("Aplicar este cambio", () -> {
            if (tlDesvIni == 0 && tlDesvFin == 0) {
                aviso("Elige desvanecer el inicio, el final o los dos.");
                return;
            }
            final long ini = (long) TL_DESV[tlDesvIni] * Audio.HZ;
            final long fin = (long) TL_DESV[tlDesvFin] * Audio.HZ;
            String d = "desvanecer" + (tlDesvIni > 0 ? " el inicio " + TL_DESV_TXT[tlDesvIni] : "")
                    + (tlDesvIni > 0 && tlDesvFin > 0 ? " y" : "")
                    + (tlDesvFin > 0 ? " el final " + TL_DESV_TXT[tlDesvFin] : "");
            tlAplicarOp(d, "Desvaneciendo el audio",
                    "Estoy aplicando el desvanecimiento. Mantén la aplicación abierta.",
                    (in, out, p, c) -> Desvanecer.aArchivo(in, out, ini, fin, p, c));
        });
        boton("Atrás", this::tlPantalla);
    }

    private void tlSilencios() {
        nuevaPantalla("Taller: quitar los silencios largos", this::tlPantalla);
        guia("Elige qué silencios se recortan y toca Aplicar.");
        texto("Se recortan los silencios que duran más que el mínimo, y en cada uno se deja una "
                + "pausa corta para que el audio no suene atropellado. Después de aplicar te digo "
                + "cuánto se quitó.");
        ciclo("Silencio mínimo para recortar", SQ_MINIMOS_TXT, () -> tlSqMin, v -> tlSqMin = v);
        ciclo("Pausa que se deja", SQ_DEJAR_TXT, () -> tlSqDejar, v -> tlSqDejar = v);
        ciclo("Sensibilidad al silencio", SQ_SENS_TXT, () -> tlSqSens, v -> tlSqSens = v);
        boton("Aplicar este cambio", () -> {
            final long marcos = tlMarcos();
            final int sens = tlSqSens;
            final double minimo = SQ_MINIMOS[tlSqMin];
            final double dejar = SQ_DEJAR[tlSqDejar];
            final long[] quitado = new long[1];
            final File entrada = tlAct;
            final File salida = tlLibre();
            tlAplicarConSalida("quitar silencios largos", "Quitando los silencios",
                    "Estoy midiendo el volumen y recortando los silencios. Mantén la aplicación "
                            + "abierta.", entrada, salida, (in, out, p, c) -> {
                        float[] niveles = Silencios.niveles(in, escalar(p, 0, 50), c);
                        List<long[]> cortes = Silencios.cortes(niveles, marcos, sens, minimo, dejar);
                        if (cortes.isEmpty()) {
                            throw new Exception("Con estos ajustes no encontré silencios que "
                                    + "recortar. Prueba con un silencio mínimo más corto o con una "
                                    + "sensibilidad más fuerte.");
                        }
                        quitado[0] = Silencios.quitados(cortes);
                        Silencios.aArchivo(in, out, cortes, escalar(p, 50, 100), c);
                        if (tlVideo != null) tlPendSegs = tlSinTramos(tlSegs, cortes, tlVel);
                    });
        });
        boton("Atrás", this::tlPantalla);
    }

    private void tlRuido() {
        nuevaPantalla("Taller: reducir el ruido de fondo", this::tlPantalla);
        guia("Elige la intensidad y toca Aplicar.");
        texto("Una intensidad fuerte quita más ruido, pero puede dejar la voz con un sonido más "
                + "apagado. Si dudas, escucha el ejemplo.");
        ciclo("Intensidad", RR_TXT, () -> tlRuidoOp, v -> tlRuidoOp = v);
        final TlOperacion op = (in, out, p, c) -> LimpiarRuido.aArchivo(in, out, 0,
                in.length() / Audio.BYTES_MARCO, RR_VALORES[tlRuidoOp], p, c);
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar un ejemplo con los primeros " + TL_MUESTRA_SEG + " segundos",
                () -> tlMuestra(op, estado));
        boton("Aplicar este cambio", () -> {
            detenerVista();
            tlAplicarOp("reducir el ruido, intensidad " + RR_TXT[tlRuidoOp], "Reduciendo el ruido",
                    "Estoy limpiando el audio. Si es largo puede tardar varios minutos. Mantén la "
                            + "aplicación abierta.", op);
        });
        boton("Atrás", () -> {
            detenerVista();
            tlPantalla();
        });
    }

    private void tlRecorte() {
        nuevaPantalla("Taller: recortar", this::tlPantalla);
        guia("Escucha, marca el inicio y el fin del fragmento, y elige si lo conservas o lo quitas.");
        if (tlMarcas == null || !tlAct.equals(tlMarcas.pcm) || tlMarcas.total != tlMarcos()) {
            tlMarcas = new Marcas(tlAct, tlMarcos());
        }
        final Marcas m = tlMarcas;
        bloqueMarcas(m);
        boton("Conservar solo la selección", () -> {
            detenerEscucha();
            final long a = m.desde();
            final long b = m.hasta();
            if (b - a < Audio.HZ / 10) {
                aviso("La selección es demasiado corta.");
                return;
            }
            tlMarcas = null;
            final long total = m.total;
            tlAplicarOp("conservar de " + textoMomento(a) + " a " + textoMomento(b),
                    "Recortando el audio", "Estoy recortando el audio.", (in, out, p, c) -> {
                        Audio.recortarPcm(in, out, a, b, p, c);
                        if (tlVideo != null) {
                            List<long[]> fuera = new ArrayList<>();
                            if (a > 0) fuera.add(new long[] {0, a});
                            if (b < total) fuera.add(new long[] {b, total});
                            tlPendSegs = tlSinTramos(tlSegs, fuera, tlVel);
                        }
                    });
        });
        boton("Quitar la selección y unir lo que queda", () -> {
            detenerEscucha();
            final long a = m.desde();
            final long b = m.hasta();
            if (b - a < Audio.HZ / 10) {
                aviso("La selección es demasiado corta.");
                return;
            }
            if (a <= 0 && b >= m.total) {
                aviso("La selección es todo el audio: no quedaría nada.");
                return;
            }
            tlMarcas = null;
            tlAplicarOp("quitar de " + textoMomento(a) + " a " + textoMomento(b),
                    "Quitando el fragmento", "Estoy quitando el fragmento y uniendo lo que queda.",
                    (in, out, p, c) -> {
                        Edicion.quitarTramo(in, out, a, b, p, c);
                        if (tlVideo != null) {
                            tlPendSegs = tlSinTramos(tlSegs,
                                    Collections.singletonList(new long[] {a, b}), tlVel);
                        }
                    });
        });
        boton("Atrás", () -> {
            detenerEscucha();
            tlPantalla();
        });
    }

    private void tlGuardar() {
        nuevaPantalla("Taller: guardar el audio", this::tlPantalla);
        guia("Elige el formato, escribe el nombre y guarda el audio.");
        texto("Se guarda una sola copia con todos los cambios aplicados: "
                + (tlCambios.isEmpty() ? "ninguno todavía" : tlCambios.size() + " cambios")
                + ". Dura " + duracion(tlMarcos()) + ".");
        ciclo("Formato", Mp3.FORMATOS, () -> tlFormato, v -> tlFormato = v);
        final EditText nombre = campoNombre("Nombre del audio", tlNombreSalida);
        boton("Guardar el audio", () -> {
            tlNombreSalida = nombre.getText().toString();
            final int formato = tlFormato;
            final String nom = nombreArchivo(tlNombreSalida, "Audio editado") + Mp3.extension(formato);
            final String mime = Mp3.mime(formato);
            final File pcm = tlAct;
            final File tmp = cache("taller_salida" + Mp3.extension(formato));
            final Uri[] resultado = new Uri[1];
            trabajar("Guardando el audio", "Estoy guardando el audio. Mantén la aplicación abierta.",
                    (p, c) -> {
                        try {
                            tmp.delete();
                            if (formato == 2) Mp3.desdePcm(pcm, 0, tmp, escalar(p, 0, 95), c);
                            else if (formato == 1) Audio.pcmAWav(pcm, tmp, escalar(p, 0, 95), c);
                            else Audio.pcmAM4a(pcm, tmp, escalar(p, 0, 95), c);
                            resultado[0] = Audio.guardar(this, tmp, nom, mime, false);
                        } finally {
                            tmp.delete();
                        }
                    }, () -> tlResultado(resultado[0], nom, mime), this::tlGuardar);
        });
        boton("Atrás", this::tlPantalla);
    }

    private void tlGuardarVideo() {
        nuevaPantalla("Taller: guardar el video", this::tlPantalla);
        guia("Escribe el nombre y guarda el video con todos los cambios.");
        texto("Se guarda una sola copia nueva del video con todos los cambios aplicados: "
                + (tlCambios.isEmpty() ? "ninguno todavía" : tlCambios.size() + " cambios")
                + (tlSegs.size() > 1
                ? ". Como quitaste partes de en medio, la imagen se vuelve a comprimir para cortar en "
                + "el momento exacto. Puede tardar varios minutos."
                : (tlSubsSirven() ? "." : ". La imagen no se vuelve a comprimir.")
                + " Si recortaste, el inicio puede moverse un poco hasta el punto de corte del video."));
        if (tlSubsSirven()) {
            texto("Se escribirán " + tlSubs.size() + " subtítulos sobre la imagen. Para eso se vuelve "
                    + "a comprimir el video completo y guardar tarda más.");
        }
        final EditText nombre = campoNombre("Nombre del video", tlNombreSalida);
        boton("Guardar el video", () -> {
            tlNombreSalida = nombre.getText().toString();
            tlExportarVideo();
        });
        boton("Atrás", this::tlPantalla);
    }

    private void tlExportarVideo() {
        final Uri video = tlVideo;
        final int giro = tlVideoInfo.giro;
        final File pcm = tlAct;
        final long marcos = tlMarcos();
        final List<long[]> segs = new ArrayList<>(tlSegs);
        final long off = segs.isEmpty() ? 0 : segs.get(0)[0];
        final double vel = tlVel;
        final Video.Info info = tlVideoInfo;
        final File imagen = cache("taller_imagen.mp4");
        final long origMarcos = tlOrig.length() / Audio.BYTES_MARCO;
        final int cambios = tlCambios.size();
        final String nom = nombreArchivo(tlNombreSalida, "Video editado") + ".mp4";
        final File tmp = cache("taller_video.mp4");
        final File tmpPcm = cache("taller_video_tramo.pcm");
        final File m4a = cache("taller_video_audio.m4a");
        final Uri[] resultado = new Uri[1];
        final long[] inicioReal = {0};
        final List<Automatico.Frase> subs = new ArrayList<>();
        if (tlSubsSirven()) subs.addAll(tlSubs);
        final Video.Imagen estilo = new Video.Imagen();
        estilo.rotuloPos = tlSubsPos;
        estilo.rotuloTam = tlSubsTam;
        trabajar("Guardando el video",
                "Estoy aplicando los cambios y guardando el video. Mantén la aplicación abierta.",
                (p, c) -> {
                    // Con subtítulos, armar el video es la primera mitad del avance.
                    final Audio.Progreso p1 = subs.isEmpty() ? p : escalar(p, 0, 50);
                    final Audio.Progreso p2 = subs.isEmpty() ? p : escalar(p, 50, 99);
                    try {
                        tmp.delete();
                        tmpPcm.delete();
                        m4a.delete();
                        if (segs.size() > 1) {
                            // Versión 2.12: se quitaron partes de en medio. Se vuelve a escribir la
                            // imagen cuadro por cuadro con los mismos tramos que el audio.
                            List<long[]> tramos = new ArrayList<>(segs);
                            long durOrig = Math.round(origMarcos * 1000000.0 / Audio.HZ);
                            long[] ultimo = tramos.get(tramos.size() - 1);
                            if (ultimo[1] >= durOrig - 200000) {
                                tramos.set(tramos.size() - 1,
                                        new long[] {ultimo[0], Long.MAX_VALUE});
                            }
                            FotoEnVideo.conservarTramos(this, video, info, tramos, vel, imagen,
                                    escalar(p1, 0, 80), c);
                            Audio.pcmAM4a(pcm, m4a, escalar(p1, 80, 90), c);
                            FotoEnVideo.ponerSonido(this, imagen, video, m4a, false, info.giro,
                                    marcos / (double) Audio.HZ, tmp, c);
                            resultado[0] = tlGuardarConSubtitulos(tmp, m4a, nom, subs, estilo, 0,
                                    p2, c);
                            p.porcentaje(100);
                            return;
                        }
                        long ini = 0;
                        long saltar = 0;
                        if (off > 0) {
                            ini = VideoEdicion.puntoDeCorte(this, video, off, true);
                            double saltarUs = Math.max(0, ini - off);
                            saltar = Math.round(saltarUs / vel * Audio.HZ / 1000000.0);
                        }
                        inicioReal[0] = ini;
                        if (saltar >= marcos) {
                            throw new Exception("El punto de corte del video queda después del final "
                                    + "del tramo. Deshaz el último recorte y conserva un tramo más largo.");
                        }
                        long finUs = Long.MAX_VALUE;
                        double finOrig = segs.isEmpty() ? off + marcos * 1000000.0 / Audio.HZ * vel
                                : segs.get(0)[1];
                        double durOrig = origMarcos * 1000000.0 / Audio.HZ;
                        if (finOrig < durOrig - 200000) finUs = Math.round(finOrig);
                        File fuente = pcm;
                        if (saltar > 0) {
                            Audio.recortarPcm(pcm, tmpPcm, saltar, marcos, null, c);
                            fuente = tmpPcm;
                        }
                        Audio.pcmAM4a(fuente, m4a, escalar(p1, 0, 50), c);
                        tmpPcm.delete();
                        VideoEdicion.copiar(this, video, m4a, false, giro, ini, finUs, vel, tmp,
                                escalar(p1, 50, 95), c);
                        resultado[0] = tlGuardarConSubtitulos(tmp, m4a, nom, subs, estilo,
                                saltar * 1000 / Audio.HZ, p2, c);
                        p.porcentaje(100);
                    } finally {
                        tmp.delete();
                        tmpPcm.delete();
                        m4a.delete();
                        imagen.delete();
                    }
                },
                () -> videoGuardado(resultado[0], nom,
                        " Llevaba " + cambios + (cambios == 1 ? " cambio." : " cambios.")
                                + (inicioReal[0] > 0 ? " El video empieza en "
                                + textoMomento(inicioReal[0] * Audio.HZ / 1000000) + " del original."
                                : ""),
                        "Seguir editando este video en el taller, sin guardar otra copia",
                        this::tlPantalla),
                this::tlGuardarVideo);
    }

    /**
     * Quita de los tramos conservados del video lo mismo que se quitó del audio. cortes va en marcos
     * del audio actual, de menor a mayor y sin cruzarse; vel es la velocidad que ya tenía.
     */
    private static List<long[]> tlSinTramos(List<long[]> segs, List<long[]> cortes, double vel) {
        List<long[]> r = new ArrayList<>(segs);
        // De atrás hacia adelante, para que un corte no mueva los que faltan.
        for (int k = cortes.size() - 1; k >= 0; k--) {
            double desde = cortes.get(k)[0] * 1000000.0 / Audio.HZ * vel;
            double hasta = cortes.get(k)[1] * 1000000.0 / Audio.HZ * vel;
            List<long[]> nuevos = new ArrayList<>();
            double antes = 0;
            for (long[] s : r) {
                long largo = s[1] - s[0];
                long a = Math.round(Math.max(0, Math.min(largo, desde - antes)));
                long b = Math.round(Math.max(0, Math.min(largo, hasta - antes)));
                // Restos de menos de 20 milisegundos son redondeos: no valen un tramo.
                if (b <= a) {
                    nuevos.add(s);
                } else {
                    if (a > 20000) nuevos.add(new long[] {s[0], s[0] + a});
                    if (largo - b > 20000) nuevos.add(new long[] {s[0] + b, s[1]});
                }
                antes += largo;
            }
            r = nuevos;
        }
        return r;
    }

    private void tlResultado(final Uri uri, String nombre, final String mime) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        ultimaMezclaUri = uri;
        ultimaMezclaNombre = guardado;
        nuevaPantalla("Audio guardado", this::mostrarMenu);
        String t = "Listo: se guardó una copia nueva en la carpeta Música, dentro de la carpeta "
                + Audio.CARPETA + ", con el nombre " + guardado + ". Llevaba " + tlCambios.size()
                + (tlCambios.size() == 1 ? " cambio." : " cambios.");
        texto(t);
        guia(t);
        boton("Reproducir el audio", () -> abrirArchivo(uri, mime));
        boton("Compartir el audio", () -> compartir(uri, mime));
        botonEliminar(uri, false);
        boton("Crear un video con este audio", () -> vdUsarAudioExistente(uri, guardado));
        boton("Seguir editando este audio en el taller, sin guardar otra copia", this::tlPantalla);
        boton("Terminar y empezar con otro audio", () -> {
            if (tlAct != null && !tlAct.equals(tlOrig)) tlAct.delete();
            if (tlAnt != null && !tlAnt.equals(tlOrig)) tlAnt.delete();
            if (tlOrig != null) tlOrig.delete();
            tlOrig = null;
            tlAct = null;
            tlAnt = null;
            tlCambios.clear();
            tlInicio();
        });
        boton("Volver al menú", this::mostrarMenu);
    }

    // ----- Subtítulos dentro del taller de video (versión 2.15, sugerencia de Camila) -----

    private final ArrayList<Automatico.Frase> tlSubs = new ArrayList<>();
    private String tlSubsPara = ""; // los tramos y la velocidad con que se crearon
    private int tlSubsPos = 2;
    private int tlSubsTam = 1;
    private int tlSubsPagina = 0;

    /** Cambia solo cuando cambia lo que dura cada parte: el volumen o el tono no afectan. */
    private String tlTiempos() {
        StringBuilder s = new StringBuilder(String.valueOf(tlVel));
        for (long[] t : tlSegs) s.append(' ').append(t[0]).append('-').append(t[1]);
        return s.toString();
    }

    private boolean tlSubsSirven() {
        return !tlSubs.isEmpty() && tlSubsPara.equals(tlTiempos());
    }

    private void tlSubtitulos() {
        nuevaPantalla("Taller: subtítulos", this::tlPantalla);
        String g = "Gemini escucha el video como va en el taller y crea los subtítulos. Revísalos y "
                + "guarda el video desde el taller.";
        guia(g);
        texto("Para hacerlos se envía a Google el sonido del video, con tu clave de Gemini. Gemini "
                + "puede equivocarse: revísalos antes de guardar. Conviene crearlos después de "
                + "recortar o cambiar la velocidad.");
        claveBloque(this::tlSubtitulos);
        ciclo("Idioma del video", Transcribir.IDIOMAS, () -> sbIdioma, v -> sbIdioma = v);
        boton(tlSubsSirven() ? "Volver a crear los subtítulos" : "Crear los subtítulos",
                () -> conClave(this::tlSubsCrear, this::tlSubtitulos));
        if (tlSubsSirven()) {
            ciclo("Lugar", new String[] {"arriba", "en el centro", "abajo"}, () -> tlSubsPos,
                    v -> tlSubsPos = v);
            ciclo("Tamaño", new String[] {"pequeño", "mediano", "grande"}, () -> tlSubsTam,
                    v -> tlSubsTam = v);
            final int n = tlSubs.size();
            final int paginas = (n + SB_POR_PAGINA - 1) / SB_POR_PAGINA;
            tlSubsPagina = Math.max(0, Math.min(paginas - 1, tlSubsPagina));
            texto("Hay " + n + " subtítulos. Toca uno para corregirlo o quitarlo."
                    + (paginas > 1 ? " Página " + (tlSubsPagina + 1) + " de " + paginas + "." : ""));
            for (int i = tlSubsPagina * SB_POR_PAGINA;
                    i < Math.min(n, (tlSubsPagina + 1) * SB_POR_PAGINA); i++) {
                final int idx = i;
                Automatico.Frase f = tlSubs.get(i);
                boton((i + 1) + ". " + f.texto + " (" + sbTramo(f) + ")", () -> tlSubsEditar(idx));
            }
            if (tlSubsPagina > 0) {
                boton("Ver los anteriores", () -> {
                    tlSubsPagina--;
                    tlSubtitulos();
                });
            }
            if (tlSubsPagina < paginas - 1) {
                boton("Ver los siguientes", () -> {
                    tlSubsPagina++;
                    tlSubtitulos();
                });
            }
            boton("Quitar todos los subtítulos", () -> {
                tlSubs.clear();
                aviso("Quité los subtítulos.");
                tlSubtitulos();
            });
        }
        boton("Volver al taller", this::tlPantalla);
    }

    private void tlSubsEditar(final int idx) {
        final EditText campo = new EditText(this);
        campo.setText(tlSubs.get(idx).texto);
        campo.setContentDescription("Texto del subtítulo");
        new AlertDialog.Builder(this)
                .setTitle("Subtítulo " + (idx + 1))
                .setView(campo)
                .setPositiveButton("Guardar", (d, c) -> {
                    String t = campo.getText().toString().trim();
                    if (!t.isEmpty()) {
                        Automatico.Frase f = tlSubs.get(idx);
                        tlSubs.set(idx, new Automatico.Frase(f.ini, f.fin, t));
                    }
                    tlSubtitulos();
                })
                .setNeutralButton("Quitar", (d, c) -> {
                    tlSubs.remove(idx);
                    tlSubtitulos();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void tlSubsCrear() {
        if (tlMarcos() / Audio.HZ > Automatico.MAX_SEG_SUBTITULOS) {
            mostrarError("Este video dura más de 30 minutos. Para subtitularlo, recórtalo en partes.",
                    this::tlSubtitulos);
            return;
        }
        final File pcm = tlAct;
        final File mono = cache("subtitulos_16k.pcm");
        final String clave = claveGemini();
        final int idioma = sbIdioma;
        final String tiempos = tlTiempos();
        final ArrayList<Automatico.Frase> nuevas = new ArrayList<>();
        final TextView[] linea = new TextView[1];
        final Consumer<String> alReintentar = avisoReintento(linea);
        trabajar("Creando los subtítulos",
                "Estoy enviando el sonido a Gemini. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        nuevas.addAll(Automatico.subtitular(pcm, mono, clave, idioma, p, c,
                                alReintentar));
                    } finally {
                        mono.delete();
                    }
                },
                () -> {
                    tlSubs.clear();
                    tlSubs.addAll(nuevas);
                    tlSubsPara = tiempos;
                    tlSubsPagina = 0;
                    tlSubtitulos();
                    aviso("Listo: " + nuevas.size() + " subtítulos.");
                }, this::tlSubtitulos);
        lineaDeAvisos(linea);
    }

    /**
     * Guarda el video ya armado del taller; si hay subtítulos, antes los escribe sobre la imagen.
     * saltoMs es lo que se quitó del principio para caer en un punto de corte.
     */
    private Uri tlGuardarConSubtitulos(File armado, File m4a, String nombre,
            List<Automatico.Frase> subs, Video.Imagen estilo, long saltoMs, Audio.Progreso p,
            Audio.Cancelado can) throws Exception {
        if (subs.isEmpty()) return Audio.guardar(this, armado, nombre, "video/mp4", true);
        Uri fuente = Uri.fromFile(armado);
        Video.Info info = Video.info(this, fuente);
        long total = (long) (info.seg * 1000);
        List<FotoEnVideo.Letrero> letreros = new ArrayList<>();
        for (Automatico.Frase f : subs) {
            FotoEnVideo.Letrero l = new FotoEnVideo.Letrero();
            l.iniMs = Math.max(0, f.ini - saltoMs);
            l.finMs = Math.min(total, f.fin - saltoMs);
            if (l.finMs - l.iniMs < 100) continue;
            l.estilo = estilo;
            l = l.copia();
            l.estilo.rotulo = f.texto;
            letreros.add(l);
        }
        if (letreros.isEmpty()) return Audio.guardar(this, armado, nombre, "video/mp4", true);
        File imagen = cache("taller_sub_imagen.mp4");
        File salida = cache("taller_sub_salida.mp4");
        try {
            FotoEnVideo.ponerTextos(this, fuente, info, letreros, imagen, p, can);
            FotoEnVideo.ponerSonido(this, imagen, fuente, m4a, false, info.giro, info.seg, salida,
                    can);
            return Audio.guardar(this, salida, nombre, "video/mp4", true);
        } finally {
            imagen.delete();
            salida.delete();
        }
    }

    // =====================================================================
    // STICKERS Y MARCA DE AGUA (versión 2.15, sugerencia de Ralbert, de Colombia)
    // =====================================================================

    private Uri maUri;
    private String maNombre;
    private Video.Info maInfo;
    private File maPcm;
    private long maIniMs = 0;
    private long maFinMs = 0;
    private Marca maMarca = new Marca();
    private String maNombreSalida = "Video con sticker";

    private void maInicio() {
        maPantalla();
    }

    private void maCargar(final Uri u, final String nombre, final Video.Info info,
            final Runnable alTerminar, final Runnable atras) {
        final File pcm = cache("marca_video.pcm");
        leerSonido(u, info, pcm, () -> {
            maUri = u;
            maNombre = nombre;
            maInfo = info;
            maPcm = info.audio ? pcm : null;
            maIniMs = 0;
            maFinMs = (long) (info.seg * 1000);
            maMomentos.lista.clear();
            String base = sinExtension(nombre);
            maNombreSalida = base.isEmpty() ? "Video con sticker" : base + " con sticker";
            alTerminar.run();
        }, atras);
    }

    private void maPantalla() {
        nuevaPantalla("Sticker o marca de agua", this::mostrarMenu);
        String g = "Elige el video, qué quieres ponerle, dónde va y guárdalo. Tu video original no "
                + "se cambia.";
        texto(g);
        guia(g);
        encabezado("Video");
        texto(maUri == null ? "Todavía no elegiste el video." : textoVideo(maNombre, maInfo));
        boton(maUri == null ? "Elegir el video" : "Cambiar el video", () ->
                elegirVideo((u, i) -> maCargar(u, nombreDe(u), i, this::maPantalla, this::maPantalla),
                        this::maPantalla));
        if (maUri == null) {
            boton("Volver al menú", this::mostrarMenu);
            return;
        }
        final Marca m = maMarca;
        encabezado("Qué poner");
        ciclo("Vas a poner", Marca.TIPOS, () -> m.tipo, v -> {
            m.tipo = v;
            maPantalla();
        });
        if (m.tipo == 0) {
            ciclo("Sticker", Marca.STICKERS, () -> m.sticker, v -> m.sticker = v);
        } else if (m.tipo == 1) {
            campoMultilinea("Texto de la marca de agua", m.texto, 40, s -> m.texto = s);
        } else {
            texto(m.imagen == null ? "Todavía no elegiste la imagen. Un PNG con fondo transparente "
                    + "queda mejor." : "Imagen: " + m.imagenNombre + ".");
            boton("Elegir la imagen", () -> elegirArchivo(PEDIDO_MARCA, "image/*", false, uris -> {
                m.imagen = uris.get(0);
                m.imagenNombre = nombreDe(uris.get(0));
                maPantalla();
            }));
        }
        ciclo("Lugar", Marca.POSICIONES, () -> m.posicion, v -> m.posicion = v);
        ciclo("Tamaño", Marca.TAMANOS, () -> m.tamano, v -> m.tamano = v);
        ciclo("Intensidad", Marca.OPACIDADES, () -> m.opacidad, v -> m.opacidad = v);
        encabezado("Cuándo se ve");
        ciclo("Aparece", MA_MODOS, () -> maDinamica ? 1 : 0, v -> {
            maDinamica = v == 1;
            maPantalla();
        });
        final long dura = (long) (maInfo.seg * 1000);
        if (maDinamica) {
            bloqueMomentos(maMomentos, dura, maPcm, "Elegir cuándo aparece", this::maPantalla);
            ajustador("Cada aparición dura", () -> maSegundos, " segundos",
                    "Que cada aparición dure menos", "Que cada aparición dure más",
                    () -> maSegundos = Math.max(1, maSegundos - 1),
                    () -> maSegundos = Math.min(60, maSegundos + 1), null);
            casilla("Cambiar de lugar en cada aparición", maCambiaLugar, v -> maCambiaLugar = v);
        } else {
            texto("Se ve desde " + rvTiempo(maIniMs) + " hasta " + rvTiempo(maFinMs)
                    + ". El video dura " + rvTiempo(dura) + ".");
            if (maPcm != null) {
                boton("Elegir el tramo escuchando", this::maMarcar);
            }
            boton("Que se vea en todo el video", () -> {
                maIniMs = 0;
                maFinMs = dura;
                maPantalla();
            });
        }
        encabezado("Revisar y guardar");
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Decir cómo queda", () -> {
            String que = m.falta() != null ? m.falta() : m.enPalabras();
            if (m.falta() == null && maDinamica) {
                que += maMomentos.vacio() ? " Todavía no elegiste en qué momentos aparece."
                        : " Aparece " + maTramos().length + " veces, " + maSegundos
                        + " segundos cada una" + (maCambiaLugar ? ", cambiando de lugar." : ".");
            }
            estado.setText(que);
        });
        boton("Describir cómo queda con Gemini", () -> {
            if (maFalta() != null) estado.setText(maFalta());
            else conClave(this::maDescribir, this::maPantalla);
        });
        boton("Qué estoy tapando, con Gemini", () -> {
            if (maFalta() != null) estado.setText(maFalta());
            else conClave(this::maTapando, this::maPantalla);
        });
        texto("Para guardar hay que volver a comprimir el video completo: un video largo puede "
                + "llevar varios minutos.");
        final EditText nombre = campoNombre("Nombre del video", maNombreSalida);
        boton("Guardar el video", () -> {
            maNombreSalida = nombre.getText().toString();
            if (maFalta() != null) aviso(maFalta());
            else maExportar();
        });
        boton("Volver al menú", this::mostrarMenu);
    }

    private static final String[] MA_MODOS = {"en un tramo seguido",
        "varias veces, en distintos momentos (marca dinámica)"};
    private boolean maDinamica = false;
    private boolean maCambiaLugar = true;
    private int maSegundos = 4;
    private final Momentos maMomentos = new Momentos();

    private String maFalta() {
        if (maMarca.falta() != null) return maMarca.falta();
        if (maDinamica && maTramos().length == 0) return "Elige en qué momentos aparece la marca.";
        return null;
    }

    /** Cuándo se ve la marca: cada tramo es {inicio en ms, fin en ms, lugar}. */
    private long[][] maTramos() {
        if (!maDinamica) return new long[][] {{maIniMs, maFinMs, maMarca.posicion}};
        long total = (long) (maInfo.seg * 1000);
        long[] ini = maMomentos.inicios(total, maSegundos * 1000L);
        long[][] r = new long[ini.length][];
        for (int i = 0; i < ini.length; i++) {
            long fin = Math.min(total, ini[i] + maSegundos * 1000L);
            if (i + 1 < ini.length) fin = Math.min(fin, ini[i + 1]);
            int lugar = maCambiaLugar ? Marca.lugarDeAparicion(maMarca.posicion, i)
                    : maMarca.posicion;
            r[i] = new long[] {ini[i], fin, lugar};
        }
        return r;
    }

    private void maMarcar() {
        final Marcas marcas = new Marcas(maPcm, maPcm.length() / Audio.BYTES_MARCO);
        final long total = (long) (maInfo.seg * 1000);
        nuevaPantalla("Elegir cuándo se ve", this::maPantalla);
        String t = "Escucha el video. Marca dónde debe aparecer y dónde debe quitarse. Después toca "
                + "Usar este tramo.";
        texto(t);
        guia(t);
        bloqueMarcas(marcas);
        boton("Usar este tramo", () -> {
            detenerEscucha();
            long ini = marcas.desde() * 1000 / Audio.HZ;
            long fin = marcas.fin < 0 || marcas.fin >= marcas.total - Audio.HZ / 10 ? total
                    : Math.min(total, marcas.fin * 1000 / Audio.HZ);
            if (fin - ini < 100) {
                aviso("El tramo es demasiado corto.");
                return;
            }
            maIniMs = ini;
            maFinMs = fin;
            maPantalla();
        });
        boton("Cancelar", this::maPantalla);
    }

    private void maDescribir() {
        final Uri video = maUri;
        final Video.Info info = maInfo;
        final Marca m = maMarca.copia();
        final long[][] tramos = maTramos();
        final long ini = tramos[0][0];
        m.posicion = (int) tramos[0][2];
        final String clave = claveGemini();
        final int idioma = prefs.getInt("desc_idioma", 0);
        final File jpg = cache("marca_vista.jpg");
        final String[] resultado = new String[1];
        trabajar("Describiendo cómo queda",
                "Estoy enviando la vista previa a Gemini. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        int[] tam = FotoEnVideo.tamanoVisto(info);
                        Bitmap b = FotoEnVideo.vistaCapa(this, video, ini,
                                m.capa(this, tam[0], tam[1]), tam[0], tam[1]);
                        try (FileOutputStream os = new FileOutputStream(jpg)) {
                            b.compress(Bitmap.CompressFormat.JPEG, 90, os);
                        }
                        b.recycle();
                        resultado[0] = Gemini.describirYConversar(this, Uri.fromFile(jpg), clave,
                                Gemini.orden(clave, true), 1, idioma, new JSONArray(), c);
                        p.porcentaje(100);
                    } finally {
                        jpg.delete();
                    }
                },
                () -> {
                    nuevaPantalla("Así queda en el video", this::maPantalla);
                    TextView t = texto(resultado[0]);
                    boton("Volver", this::maPantalla);
                    enfocarVista(t);
                }, this::maPantalla);
    }

    /** Avisa si la marca cubre un rostro o un texto y qué lugar queda libre (versión 2.16). */
    private void maTapando() {
        final Uri video = maUri;
        final Video.Info info = maInfo;
        final Marca m = maMarca.copia();
        final long[][] tramos = maTramos();
        final String clave = claveGemini();
        final String[] resultado = new String[1];
        trabajar("Revisando qué tapa la marca",
                "Estoy enviando a Gemini tres momentos del video con la marca puesta. Con la clave "
                        + "gratuita, Google puede usar ese contenido. Mantén la aplicación abierta.",
                (p, c) -> {
                    int[] tam = FotoEnVideo.tamanoVisto(info);
                    double f = Math.min(1.0, 768.0 / Math.max(tam[0], tam[1]));
                    int w = Math.max(2, (int) (tam[0] * f) & ~1);
                    int h = Math.max(2, (int) (tam[1] * f) & ~1);
                    StringBuilder lugares = new StringBuilder();
                    for (String s : Marca.POSICIONES) lugares.append(s).append("; ");
                    JSONArray partes = new JSONArray();
                    partes.put(Gemini.texto("Estas son tres imágenes de un mismo video, al principio, "
                            + "en medio y al final del tiempo en que se ve una marca. " + m.enPalabras()
                            + (tramos.length > 1 ? " La marca aparece varias veces y puede cambiar "
                            + "de lugar entre una imagen y otra." : "")
                            + " Responde para una persona ciega, en español y en texto plano, sin "
                            + "Markdown. Primero di claramente si la marca tapa un rostro, un texto u "
                            + "otra cosa importante, y en cuál de los tres momentos. No adivines lo que "
                            + "queda debajo si no se puede saber: di lo que se ve alrededor. Después "
                            + "di qué lugares de esta lista quedan libres en los tres momentos y cuál "
                            + "recomiendas: " + lugares + "No identifiques a nadie por su rostro."));
                    for (int k = 0; k < 3; k++) {
                        if (c.si()) throw new Audio.Cancelacion();
                        long momento;
                        Marca aqui = m.copia();
                        if (tramos.length == 1) {
                            long largo = Math.max(0, tramos[0][1] - tramos[0][0] - 100);
                            momento = tramos[0][0] + largo * k / 2;
                        } else {
                            long[] tr = tramos[(tramos.length - 1) * k / 2];
                            momento = tr[0];
                            aqui.posicion = (int) tr[2];
                        }
                        Bitmap b = FotoEnVideo.vistaCapa(this, video, momento,
                                aqui.capa(this, w, h), w, h);
                        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                        b.compress(Bitmap.CompressFormat.JPEG, 85, bo);
                        b.recycle();
                        partes.put(Gemini.datos("image/jpeg", bo.toByteArray()));
                        p.porcentaje((k + 1) * 20);
                    }
                    resultado[0] = Gemini.generar(clave, Gemini.orden(clave, true), partes, 120, c);
                    p.porcentaje(100);
                },
                () -> {
                    nuevaPantalla("Qué estoy tapando", this::maPantalla);
                    TextView t = texto(resultado[0]);
                    texto("Es la opinión de la inteligencia artificial y puede equivocarse.");
                    boton("Volver para cambiar el lugar o guardar", this::maPantalla);
                    enfocarVista(t);
                }, this::maPantalla);
    }

    private void maExportar() {
        final Uri video = maUri;
        final Video.Info info = maInfo;
        final File pcm = maPcm;
        final Marca m = maMarca.copia();
        final long total = (long) (info.seg * 1000);
        final long[][] tramos = maTramos();
        final long[] inis = new long[tramos.length];
        final long[] fins = new long[tramos.length];
        final int[] lugares = new int[tramos.length];
        for (int i = 0; i < tramos.length; i++) {
            inis[i] = tramos[i][0] < 100 ? 0 : tramos[i][0] * 1000;
            fins[i] = tramos[i][1] >= total - 100 ? Long.MAX_VALUE : tramos[i][1] * 1000;
            lugares[i] = (int) tramos[i][2];
        }
        final String nombre = nombreArchivo(maNombreSalida, "Video con sticker") + ".mp4";
        final File imagen = cache("ma_imagen.mp4");
        final File m4a = cache("ma_audio.m4a");
        final File salida = cache("ma_salida.mp4");
        final Uri[] resultado = new Uri[1];
        trabajar("Poniendo la marca en el video",
                "Estoy dibujando sobre la imagen. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        FotoEnVideo.ponerMarca(this, video, info, m, inis, fins, lugares, imagen,
                                escalar(p, 0, 85), c);
                        File nuevo = sonidoParaCompartir(video, info, pcm, m4a,
                                escalar(p, 85, 93), c);
                        FotoEnVideo.ponerSonido(this, imagen, video, nuevo, false, info.giro,
                                info.seg, salida, c);
                        resultado[0] = Audio.guardar(this, salida, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        imagen.delete();
                        m4a.delete();
                        salida.delete();
                    }
                },
                () -> videoGuardado(resultado[0], nombre, "",
                        "Cambiar el sticker o la marca de este video", this::maPantalla),
                this::maPantalla);
    }

    // =====================================================================
    // MOMENTOS PARA LAS MARCAS SONORA Y DINÁMICA (versión 2.18)
    // =====================================================================

    private int moCada = 30;

    private String momentosEnPalabras(Momentos m) {
        if (m.vacio()) return "Todavía no elegiste ningún momento.";
        StringBuilder s = new StringBuilder(m.lista.size() == 1 ? "1 momento: "
                : m.lista.size() + " momentos: ");
        for (int i = 0; i < m.lista.size(); i++) {
            long v = m.lista.get(i);
            if (i > 0) s.append("; ");
            s.append(v < 0 ? "al final" : rvTiempo(v));
        }
        return s.append(".").toString();
    }

    /** Elegir momentos escribiendo el tiempo, escuchando el video o cada ciertos segundos. */
    private void bloqueMomentos(final Momentos m, final long durMs, final File pcm,
            final String tituloEscucha, final Runnable volverAqui) {
        texto(momentosEnPalabras(m) + " El video dura " + rvTiempo(durMs) + ".");
        final EditText campo = campoNombre("Tiempos, separados por punto y coma o espacio. "
                + "Ejemplo: 0:05; 1:30", "");
        boton("Agregar los tiempos escritos", () -> {
            List<Long> nuevos = new ArrayList<>();
            for (String parte : campo.getText().toString().trim().split("[;\\s]+")) {
                double seg = leerTiempo(parte);
                if (seg < 0 || seg * 1000 >= durMs) {
                    aviso("No pude usar " + (parte.isEmpty() ? "un tiempo vacío" : parte)
                            + ". Escribe tiempos como 1:05, menores que la duración del video.");
                    return;
                }
                nuevos.add(Math.round(seg * 1000));
            }
            for (long v : nuevos) m.agregar(v);
            volverAqui.run();
        });
        if (pcm != null) {
            boton("Elegir momentos escuchando el video", () ->
                    momentosEscuchando(m, pcm, tituloEscucha, volverAqui));
        }
        boton("Agregar al principio", () -> {
            m.agregar(0);
            volverAqui.run();
        });
        boton("Agregar al final", () -> {
            m.agregar(Momentos.AL_FINAL);
            volverAqui.run();
        });
        ajustador("Repetir cada", () -> moCada, " segundos", "Repetir más seguido",
                "Repetir más separado", () -> moCada = Math.max(5, moCada - 5),
                () -> moCada = Math.min(600, moCada + 5), null);
        boton("Agregar un momento cada ese tiempo, en todo el video", () -> {
            for (long v = 0; v < durMs; v += moCada * 1000L) m.agregar(v);
            if (m.lista.size() >= Momentos.MAXIMO) {
                aviso("Se llegó al máximo de " + Momentos.MAXIMO + " momentos.");
            }
            volverAqui.run();
        });
        if (!m.vacio()) {
            boton("Borrar un momento", () -> {
                String[] n = new String[m.lista.size()];
                for (int i = 0; i < n.length; i++) {
                    long v = m.lista.get(i);
                    n[i] = v < 0 ? "Al final" : rvTiempo(v);
                }
                new AlertDialog.Builder(this)
                        .setTitle("¿Qué momento quieres borrar?")
                        .setItems(n, (d, k) -> {
                            m.lista.remove(k);
                            volverAqui.run();
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
            });
            boton("Borrar todos los momentos", () -> {
                m.lista.clear();
                volverAqui.run();
            });
        }
    }

    private void momentosEscuchando(final Momentos m, final File pcm, String titulo,
            final Runnable volverAqui) {
        final Marcas marcas = new Marcas(pcm, pcm.length() / Audio.BYTES_MARCO);
        nuevaPantalla(titulo, volverAqui);
        String t = "Escucha el video y toca Agregar este momento cada vez que llegues a donde la "
                + "quieres. Puedes agregar varios.";
        texto(t);
        guia(t);
        final SeekBar[] posicion = new SeekBar[1];
        final TextView[] estado = new TextView[1];
        estado[0] = bloqueReproductor(marcas, posicion, null, e -> boton("Agregar este momento",
                () -> {
                    long ms = momentoActual(marcas) * 1000 / Audio.HZ;
                    boolean puesto = m.agregar(ms);
                    ponerBarra(posicion[0], marcas.pos);
                    e.setText(puesto ? "Agregado: " + rvTiempo(ms) + ". Toca Reproducir para seguir."
                            : "Ese momento ya estaba o se llegó al máximo.");
                }));
        boton("Listo", volverAqui);
    }

    // =====================================================================
    // MARCA DE AGUA SONORA (versión 2.18, sugerencia de Karime)
    // =====================================================================

    private static final int PEDIDO_MARCA_SONORA = 2181;
    private Uri msUri;
    private String msNombre;
    private Video.Info msInfo;
    private File msPcm; // el sonido del video, o null
    private String msMarcaNombre; // null: todavía no hay marca
    private final Momentos msMomentos = new Momentos();
    private int msVolumen = 100;
    private boolean msBajar = true;
    private String msNombreSalida = "Video con marca sonora";

    private File msMarca() {
        return new File(getFilesDir(), "marca_sonora.pcm");
    }

    private void msCargar(final Uri u, final String nombre, final Video.Info info) {
        final File pcm = cache("sonora_video.pcm");
        leerSonido(u, info, pcm, () -> {
            msUri = u;
            msNombre = nombre;
            msInfo = info;
            msPcm = info.audio ? pcm : null;
            msMomentos.lista.clear();
            String base = sinExtension(nombre);
            msNombreSalida = base.isEmpty() ? "Video con marca sonora" : base + " con marca sonora";
            msPantalla();
        }, this::msPantalla);
    }

    private void msPantalla() {
        // Si otra herramienta limpió los archivos de trabajo, hay que volver a elegir el video.
        if (msPcm != null && !msPcm.exists()) {
            msUri = null;
            msPcm = null;
        }
        nuevaPantalla("Marca de agua sonora", this::mostrarMenu);
        String g = "Elige el video, crea el sonido de tu marca, di en qué momentos suena y guárdalo. "
                + "Tu video original no se cambia.";
        texto(g);
        guia(g);
        encabezado("Video");
        texto(msUri == null ? "Todavía no elegiste el video." : textoVideo(msNombre, msInfo));
        boton(msUri == null ? "Elegir el video" : "Cambiar el video", () ->
                elegirVideo((u, i) -> msCargar(u, nombreDe(u), i), this::msPantalla));

        encabezado("El sonido de tu marca");
        if (msMarcaNombre == null && msMarca().length() > 0) {
            msMarcaNombre = prefs.getString("ms_nombre", "tu marca anterior");
        }
        texto(msMarcaNombre == null ? "Todavía no tienes una marca." : "Marca: " + msMarcaNombre
                + ". Dura " + duracion(msMarca().length() / Audio.BYTES_MARCO) + ".");
        final EditText frase = campoNombre("Frase que dirá la voz del teléfono, por ejemplo el "
                + "nombre de tu canal", prefs.getString("ms_frase", ""));
        boton("Crear la marca con esa frase", () -> {
            String f = frase.getText().toString().trim();
            if (f.isEmpty()) {
                aviso("Escribe primero la frase.");
                return;
            }
            prefs.edit().putString("ms_frase", f).apply();
            msCrearVoz(f);
        });
        boton("Usar un audio mío como marca, de 15 segundos o menos", () ->
                elegirArchivo(PEDIDO_MARCA_SONORA, "audio/*", false, uris -> msUsarAudio(uris.get(0))));
        if (msMarcaNombre != null) {
            boton("Escuchar la marca", () -> {
                try {
                    if (tts != null) tts.stop();
                    reproducir(Audio.tramo(msMarca(), 0, MarcaSonora.MAX_SEG), () -> {
                        // no hace falta
                    });
                } catch (Exception e) {
                    aviso("No pude reproducirla. " + textoError(e));
                }
            });
        }
        if (msUri == null || msMarcaNombre == null) {
            boton("Volver al menú", this::mostrarMenu);
            return;
        }
        encabezado("Cuándo suena");
        bloqueMomentos(msMomentos, (long) (msInfo.seg * 1000), msPcm, "Elegir cuándo suena",
                this::msPantalla);
        encabezado("Volumen");
        ajustador("Volumen de la marca", () -> msVolumen, " por ciento",
                "Marca más suave", "Marca más fuerte",
                () -> msVolumen = Math.max(10, msVolumen - 10),
                () -> msVolumen = Math.min(200, msVolumen + 10), null);
        casilla("Bajar el sonido del video mientras suena la marca", msBajar, v -> msBajar = v);
        encabezado("Revisar y guardar");
        boton("Escuchar cómo queda, desde un poco antes de la primera marca", this::msEscuchar);
        final EditText nombre = campoNombre("Nombre del video", msNombreSalida);
        boton("Guardar el video", () -> {
            msNombreSalida = nombre.getText().toString();
            msExportar();
        });
        boton("Volver al menú", this::mostrarMenu);
    }

    private void msUsarAudio(final Uri u) {
        final String nombre = nombreDe(u);
        final File tmp = cache("sonora_nueva.pcm");
        prepararAudio(u, nombre, tmp, marcos -> {
            if (marcos > (long) MarcaSonora.MAX_SEG * Audio.HZ) {
                tmp.delete();
                mostrarError("La marca puede durar como máximo 15 segundos. Recorta el audio primero.",
                        this::msPantalla);
                return;
            }
            msMarca().delete();
            if (!tmp.renameTo(msMarca())) {
                mostrarError("No pude guardar la marca. Revisa el espacio del teléfono.",
                        this::msPantalla);
                return;
            }
            msMarcaNombre = "el audio " + nombre;
            prefs.edit().putString("ms_nombre", msMarcaNombre).apply();
            msPantalla();
        }, this::msPantalla);
    }

    /** La voz del teléfono dice la frase dentro de un archivo, sin usar internet. */
    private void msCrearVoz(final String frase) {
        final File wav = cache("sonora_voz.wav");
        final File tmp = cache("sonora_nueva.pcm");
        trabajar("Creando la marca", "La voz del teléfono está grabando tu frase.", (p, c) -> {
            final java.util.concurrent.CountDownLatch listo =
                    new java.util.concurrent.CountDownLatch(1);
            final java.util.concurrent.CountDownLatch hecho =
                    new java.util.concurrent.CountDownLatch(1);
            final int[] estado = {TextToSpeech.ERROR, TextToSpeech.ERROR};
            String motor = prefs.getString("tts_motor", "");
            // Una voz aparte: la del asistente puede interrumpirse al hablar en la pantalla.
            TextToSpeech voz = new TextToSpeech(this, s -> {
                estado[0] = s;
                listo.countDown();
            }, motor.isEmpty() ? null : motor);
            try {
                if (!listo.await(15, java.util.concurrent.TimeUnit.SECONDS)
                        || estado[0] != TextToSpeech.SUCCESS) {
                    throw new Exception("No pude iniciar la voz del teléfono.");
                }
                Voces.aplicar(voz, prefs);
                voz.setOnUtteranceProgressListener(new android.speech.tts.UtteranceProgressListener() {
                    @Override
                    public void onStart(String id) {
                        // no hace falta
                    }

                    @Override
                    public void onDone(String id) {
                        estado[1] = TextToSpeech.SUCCESS;
                        hecho.countDown();
                    }

                    @Override
                    public void onError(String id) {
                        hecho.countDown();
                    }
                });
                wav.delete();
                if (voz.synthesizeToFile(frase, new Bundle(), wav, "marca") != TextToSpeech.SUCCESS
                        || !hecho.await(60, java.util.concurrent.TimeUnit.SECONDS)
                        || estado[1] != TextToSpeech.SUCCESS) {
                    throw new Exception("La voz del teléfono no pudo grabar la frase. Prueba otra voz "
                            + "en Asistente y voz, o usa un audio tuyo.");
                }
                Audio.decodificar(this, Uri.fromFile(wav), tmp, null, c);
                msMarca().delete();
                if (tmp.length() == 0 || !tmp.renameTo(msMarca())) {
                    throw new Exception("No pude guardar la marca.");
                }
            } finally {
                voz.shutdown();
                wav.delete();
            }
        }, () -> {
            msMarcaNombre = "la frase " + frase;
            prefs.edit().putString("ms_nombre", msMarcaNombre).apply();
            msPantalla();
        }, this::msPantalla);
    }

    /** Los momentos en marcos, según lo que dura la marca. */
    private long[] msInicios() {
        long largo = msMarca().length() / Audio.BYTES_MARCO * 1000 / Audio.HZ;
        long[] ms = msMomentos.inicios((long) (msInfo.seg * 1000), largo);
        long[] r = new long[ms.length];
        for (int i = 0; i < r.length; i++) r[i] = ms[i] * Audio.HZ / 1000;
        return r;
    }

    private void msMezclar(long[] inicios, File destino, Audio.Progreso p, Audio.Cancelado c)
            throws Exception {
        MarcaSonora.mezclar(msPcm, Math.round(msInfo.seg * Audio.HZ), msMarca(), inicios, msVolumen,
                msBajar, destino, p, c);
    }

    private void msEscuchar() {
        final long[] inicios = msInicios();
        if (inicios.length == 0) {
            aviso("Elige primero en qué momentos suena.");
            return;
        }
        final File mezcla = cache("sonora_mezcla.pcm");
        trabajar("Preparando la muestra", "Estoy poniendo la marca en el sonido.",
                (p, c) -> msMezclar(inicios, mezcla, p, c),
                () -> {
                    msPantalla();
                    try {
                        if (tts != null) tts.stop();
                        reproducir(Audio.tramo(mezcla, Math.max(0, inicios[0] - 3L * Audio.HZ), 20),
                                () -> {
                                    // no hace falta
                                });
                    } catch (Exception e) {
                        aviso("No pude reproducirla. " + textoError(e));
                    }
                }, this::msPantalla);
    }

    private void msExportar() {
        final long[] inicios = msInicios();
        if (inicios.length == 0) {
            aviso("Elige primero en qué momentos suena.");
            return;
        }
        final Uri video = msUri;
        final Video.Info info = msInfo;
        final String nombre = nombreArchivo(msNombreSalida, "Video con marca sonora") + ".mp4";
        final File mezcla = cache("sonora_mezcla.pcm");
        final File m4a = cache("sonora.m4a");
        final File salida = cache("sonora_salida.mp4");
        final Uri[] resultado = new Uri[1];
        trabajar("Poniendo la marca sonora",
                "La imagen se copia sin volver a comprimirla. Puedes usar otras aplicaciones.",
                (p, c) -> {
                    try {
                        msMezclar(inicios, mezcla, escalar(p, 0, 30), c);
                        Audio.pcmAM4a(mezcla, m4a, escalar(p, 30, 65), c);
                        VideoEdicion.copiar(this, video, m4a, false, info.giro, 0, Long.MAX_VALUE, 1.0,
                                salida, escalar(p, 65, 95), c);
                        resultado[0] = Audio.guardar(this, salida, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        mezcla.delete();
                        m4a.delete();
                        salida.delete();
                    }
                },
                () -> videoGuardado(resultado[0], nombre, "",
                        "Cambiar la marca sonora de este video", this::msPantalla),
                this::msPantalla);
    }

    // =====================================================================
    // ENCONTRAR UN OBJETO CON GEMINI EN VIVO (versión 2.15, experimental)
    // =====================================================================

    private static final int OB_MAX_SEG = 120; // para no gastar de más la cuota
    private Vivo obVivo;
    private TextureView obVista;
    private TextView obEstado;
    private Button obBoton;
    private String obBuscado = "";
    private boolean obPidiendo = false;
    private int obSesion = 0;

    private void obAbrir() {
        if (grGrabando() || grEmpezando) {
            aviso("Estás grabando. Termina la grabación antes de usar la cámara.");
            return;
        }
        conClave(() -> {
            if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                obPantalla();
            } else {
                obPidiendo = true;
                requestPermissions(new String[] {Manifest.permission.CAMERA}, PEDIDO_CAMARA);
            }
        }, this::mostrarMenu);
    }

    private void obPantalla() {
        nuevaPantalla("Encontrar un objeto", this::mostrarMenu);
        String g = "Escribe qué buscas, toca Empezar y mueve el teléfono despacio. Gemini te irá "
                + "diciendo en voz alta si lo ve.";
        texto(g);
        texto("Es una prueba experimental. Mientras buscas, las imágenes de la cámara se envían a "
                + "Google; con la clave gratuita puede usarlas, así que no muestres documentos ni cosas "
                + "privadas. Gasta tu cuota, puede equivocarse y no sirve para orientarte al caminar. "
                + "Cada búsqueda dura como máximo dos minutos.");
        guia(g);
        final EditText campo = campoNombre("¿Qué buscas? Por ejemplo, las llaves", obBuscado);
        obEstado = texto("Detenido.");
        obBoton = boton("Empezar a buscar", () -> {
            if (obVivo != null) {
                obDetener("Búsqueda detenida.");
                return;
            }
            obBuscado = campo.getText().toString().trim();
            if (obBuscado.isEmpty()) {
                aviso("Escribe primero qué buscas.");
                return;
            }
            obEmpezar();
        });
        boton("Volver al menú", this::mostrarMenu);
        obVista = new TextureView(this);
        obVista.setContentDescription("Vista de la cámara");
        int ancho = Math.min(getResources().getDisplayMetrics().widthPixels - dp(48), dp(300));
        contenido.addView(obVista, new LinearLayout.LayoutParams(ancho,
                Math.round(ancho * Camara.proporcion(false, Camara.FOTO))));
    }

    private void obEmpezar() {
        if (obVista == null || !obVista.isAvailable()) {
            aviso("La cámara todavía no está lista.");
            return;
        }
        try {
            int r = getWindowManager().getDefaultDisplay().getRotation();
            camara.abrir(obVista.getSurfaceTexture(), false, r * 90, Camara.FOTO);
        } catch (Exception e) {
            obDecir(textoError(e));
            return;
        }
        final int sesion = ++obSesion;
        obVivo = new Vivo(new Vivo.Oyente() {
            @Override
            public void lista(String modelo) {
                runOnUiThread(() -> {
                    if (sesion != obSesion) return;
                    Registro.evento("Gemini en vivo conectado con " + modelo);
                    obDecir("Conectado. Mueve el teléfono despacio.");
                    contenido.postDelayed(() -> {
                        if (sesion == obSesion) obDetener("Se cumplieron los dos minutos.");
                    }, OB_MAX_SEG * 1000L);
                    obMirar(sesion);
                });
            }

            @Override
            public void dijo(String texto) {
                // Ya se oye con la voz de Gemini: solo se deja escrito, sin anunciarlo.
                runOnUiThread(() -> {
                    if (sesion == obSesion) obEstado.setText(texto);
                });
            }

            @Override
            public void fin(String motivo) {
                runOnUiThread(() -> {
                    if (sesion == obSesion) obDetener(motivo);
                });
            }
        });
        obBoton.setText("Detener la búsqueda");
        obEstado.setKeepScreenOn(true);
        obDecir("Conectando.");
        obVivo.abrir(claveGemini(), obBuscado);
    }

    private void obMirar(final int sesion) {
        if (sesion != obSesion || obVivo == null) return;
        if (obVivo.libre() && obVista != null && obVista.isAvailable() && obVista.getWidth() > 0) {
            final Bitmap cuadro = obVista.getBitmap(480,
                    480 * obVista.getHeight() / obVista.getWidth() / 2 * 2);
            java.io.ByteArrayOutputStream jpg = new java.io.ByteArrayOutputStream();
            cuadro.compress(Bitmap.CompressFormat.JPEG, 70, jpg);
            cuadro.recycle();
            obVivo.mirar(jpg.toByteArray());
        }
        contenido.postDelayed(() -> obMirar(sesion), 700);
    }

    private void obDecir(String s) {
        obEstado.setText(s);
        android.view.accessibility.AccessibilityManager am = (android.view.accessibility.AccessibilityManager)
                getSystemService(ACCESSIBILITY_SERVICE);
        if (am != null && am.isTouchExplorationEnabled()) {
            obEstado.announceForAccessibility(s);
        } else {
            habla(s, true);
        }
    }

    /** Cierra la búsqueda si hay una; motivo es lo que se dice, o null para no decir nada. */
    private void obDetener(String motivo) {
        if (obVivo == null) return;
        obSesion++;
        obVivo.cerrar();
        obVivo = null;
        camara.cerrar();
        obEstado.setKeepScreenOn(false);
        obBoton.setText("Empezar a buscar");
        if (motivo != null) obDecir(motivo);
    }

    // =====================================================================
    // DUPLICAR UN FRAGMENTO DE UN VIDEO (versión 2.8, sugerencia de Ralbert, de Colombia)
    // =====================================================================

    private static final String[] DQ_DONDE = {
        "Justo después del fragmento",
        "Al principio del video",
        "Al final del video",
        "En un momento que elijo"
    };
    private static final String[] DQ_COPIAS = {
        "1 copia: el fragmento se ve dos veces",
        "2 copias: el fragmento se ve tres veces",
        "3 copias: el fragmento se ve cuatro veces",
        "4 copias: el fragmento se ve cinco veces",
        "5 copias: el fragmento se ve seis veces"
    };

    private int dqDonde = 0;
    private int dqCopias = 0;
    private Marcas dqDest; // dónde van las copias, marcado escuchando (solo cuenta el inicio)
    private Uri dqDestVideo;
    private EditText dqCampoDest; // lo mismo, escrito (videos sin sonido y modo manual)
    private String dqDestTexto = "";
    private String dqNombreSalida = "";
    private Uri dqNombreVideo;

    private String dqNombreInicial() {
        if (dqNombreVideo == null || !dqNombreVideo.equals(rvUri) || dqNombreSalida.isEmpty()) {
            String base = sinExtension(rvNombre);
            dqNombreSalida = base.isEmpty() ? "Video con fragmento duplicado"
                    : base + " con fragmento duplicado";
            dqNombreVideo = rvUri;
        }
        return dqNombreSalida;
    }

    /** Dónde van las copias y cuántas. Con escrito, también el cuadro para escribir el momento. */
    private void dqBloqueDonde(boolean escrito) {
        dqCampoDest = null;
        ciclo("Dónde va la copia", DQ_DONDE, () -> dqDonde, v -> dqDonde = v);
        ciclo("Cuántas copias", DQ_COPIAS, () -> dqCopias, v -> dqCopias = v);
        if (escrito) {
            texto("Si elegiste En un momento que elijo, escríbelo aquí en minutos y segundos, por "
                    + "ejemplo 1:05. Las copias se ponen en el punto de corte del video más cercano "
                    + "antes de ese momento.");
            dqCampoDest = campoNombre("Momento de las copias", dqDestTexto);
        }
    }

    /** El momento de las copias en milisegundos, o -1 si falta o no se entiende (y lo dice). */
    private long dqMomentoMs() {
        if (rvPcm != null && dqCampoDest == null) {
            if (dqDest == null || dqDest.ini < 0 || dqDestVideo == null
                    || !dqDestVideo.equals(rvUri)) {
                aviso("Marca primero el momento de las copias con Marcar inicio aquí.");
                return -1;
            }
            return dqDest.ini * 1000 / Audio.HZ;
        }
        String t = dqCampoDest != null ? dqCampoDest.getText().toString() : dqDestTexto;
        double d = leerTiempo(t);
        if (d < 0) {
            aviso("No entendí el momento de las copias. Escríbelo como 1:05 o 1:05,250.");
            return -1;
        }
        long ms = Math.round(d * 1000);
        long total = (long) (rvInfo.seg * 1000);
        if (ms > total + 1000) {
            aviso("Ese momento pasa de la duración del video, que es " + rvTiempo(total) + ".");
            return -1;
        }
        return ms;
    }

    private void dqBloqueGuardar(final Runnable volverAqui) {
        texto("El fragmento se copia sin volver a comprimir la imagen, así que es rápido y no pierde "
                + "calidad. Por eso tanto su inicio como su final se mueven al punto de corte del "
                + "video más cercano, a veces unos segundos, y al terminar te digo desde dónde y hasta "
                + "dónde quedó. Tu video original no se cambia: se guarda una copia nueva.");
        final EditText nombre = campoNombre("Nombre del video", dqNombreInicial());
        boton("Guardar el video con el fragmento duplicado", () -> {
            detenerEscucha();
            dqNombreSalida = nombre.getText().toString();
            if (!rvEscribir) {
                rvUsarMarcas();
            } else if (rvCampoIni != null && !rvLeer(rvCampoIni, rvCampoFin, rvEstado)) {
                aviso(rvEstado.getText().toString());
                return;
            }
            dqExportar(volverAqui);
        });
    }

    private void dqExportar(final Runnable volverAqui) {
        final long totalMs = (long) (rvInfo.seg * 1000);
        long pedido = -1;
        if (dqDonde == 3) {
            pedido = dqMomentoMs();
            if (pedido < 0) return;
        }
        final long destMs = pedido;
        final Uri video = rvUri;
        final Video.Info info = rvInfo;
        final File pcm = rvPcm;
        final int giro = info.giro;
        final double seg = info.seg;
        final long iniMs = rvIniMs;
        final long finMs = rvFinMs;
        final boolean siguiente = rvPunto == 1;
        final int donde = dqDonde;
        final int copias = dqCopias + 1;
        final String nombre = nombreArchivo(dqNombreSalida, "Video con fragmento duplicado") + ".mp4";
        final File fAntes = cache("dq_antes.mp4");
        final File fFrag = cache("dq_frag.mp4");
        final File fDespues = cache("dq_despues.mp4");
        final File fJunto = cache("dq_junto.mp4");
        final File fSalida = cache("dq_salida.mp4");
        final File pEntero = cache("dq_entero.pcm");
        final File pAntes = cache("dq_antes.pcm");
        final File pFrag = cache("dq_frag.pcm");
        final File pDespues = cache("dq_despues.pcm");
        final File pJunto = cache("dq_junto.pcm");
        final File m4a = cache("dq_audio.m4a");
        final Uri[] resultado = new Uri[1];
        // Inicio y final del fragmento y sitio de las copias, en microsegundos; MAX es el final.
        final long[] real = new long[3];
        trabajar("Duplicando el fragmento",
                "Estoy copiando el fragmento sin volver a comprimir la imagen. Mantén la aplicación "
                        + "abierta.",
                (p, c) -> {
                    try {
                        final long ki = VideoEdicion.puntoDeCorte(this, video, iniMs * 1000, siguiente);
                        long k = Long.MAX_VALUE;
                        if (finMs < totalMs - 100) {
                            try {
                                k = VideoEdicion.puntoDeCorte(this, video, finMs * 1000, true);
                            } catch (Exception sinOtro) {
                                k = Long.MAX_VALUE; // no hay otro punto de corte: llega al final
                            }
                        }
                        if (k != Long.MAX_VALUE && k <= ki) {
                            throw new Exception("Entre el inicio y el final que marcaste no hay un "
                                    + "punto de corte del video. Alarga el fragmento o elige empezar "
                                    + "en el punto anterior.");
                        }
                        long x;
                        if (donde == 0) {
                            x = k;
                        } else if (donde == 1) {
                            x = 0;
                        } else if (donde == 2 || destMs >= totalMs - 100) {
                            x = Long.MAX_VALUE;
                        } else {
                            x = VideoEdicion.puntoDeCorte(this, video, destMs * 1000, false);
                        }
                        real[0] = ki;
                        real[1] = k;
                        real[2] = x;
                        final boolean hayAntes = x > 0;
                        final boolean hayDespues = x != Long.MAX_VALUE;

                        // La imagen, en pedazos que se copian tal cual y después se unen.
                        if (hayAntes) {
                            VideoEdicion.copiar(this, video, null, false, giro, 0, x, 1.0, fAntes,
                                    escalar(p, 0, 20), c);
                        }
                        VideoEdicion.copiar(this, video, null, false, giro, ki, k, 1.0, fFrag,
                                escalar(p, 20, 35), c);
                        if (hayDespues) {
                            VideoEdicion.copiar(this, video, null, false, giro, x, Long.MAX_VALUE,
                                    1.0, fDespues, escalar(p, 35, 55), c);
                        }
                        List<Unir.Clip> partes = new ArrayList<>();
                        if (hayAntes) {
                            partes.add(Unir.leer(this, Uri.fromFile(fAntes), "la parte de antes"));
                        }
                        for (int i = 0; i < copias; i++) {
                            partes.add(Unir.leer(this, Uri.fromFile(fFrag), "el fragmento"));
                        }
                        if (hayDespues) {
                            partes.add(Unir.leer(this, Uri.fromFile(fDespues), "la parte de después"));
                        }
                        Unir.unir(this, partes, fJunto, escalar(p, 55, 70), c);

                        File fin = fJunto;
                        if (pcm != null) {
                            // El sonido se corta y se une igual que la imagen.
                            long marcos = Math.max(1, Math.round(seg * Audio.HZ));
                            VideoEdicion.ajustarLargo(pcm, pEntero, marcos, c);
                            long mKi = ki * Audio.HZ / 1000000;
                            long mK = k == Long.MAX_VALUE ? marcos
                                    : Math.min(marcos, k * Audio.HZ / 1000000);
                            long mX = x == Long.MAX_VALUE ? marcos
                                    : Math.min(marcos, x * Audio.HZ / 1000000);
                            List<File> audios = new ArrayList<>();
                            if (hayAntes) {
                                Audio.recortarPcm(pEntero, pAntes, 0, mX, null, c);
                                audios.add(pAntes);
                            }
                            Audio.recortarPcm(pEntero, pFrag, mKi, mK, null, c);
                            for (int i = 0; i < copias; i++) audios.add(pFrag);
                            if (hayDespues) {
                                Audio.recortarPcm(pEntero, pDespues, mX, marcos, null, c);
                                audios.add(pDespues);
                            }
                            Edicion.unir(audios, 0, pJunto, null, c, false);
                            Audio.pcmAM4a(pJunto, m4a, escalar(p, 70, 85), c);
                            double queda = pJunto.length() / (double) Audio.BYTES_MARCO / Audio.HZ;
                            Video.unirConAudio(this, Uri.fromFile(fJunto), m4a, giro, queda, fSalida,
                                    escalar(p, 85, 95), c);
                            fin = fSalida;
                        }
                        resultado[0] = Audio.guardar(this, fin, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        fAntes.delete();
                        fFrag.delete();
                        fDespues.delete();
                        fJunto.delete();
                        fSalida.delete();
                        pEntero.delete();
                        pAntes.delete();
                        pFrag.delete();
                        pDespues.delete();
                        pJunto.delete();
                        m4a.delete();
                    }
                },
                () -> {
                    long ki = real[0];
                    long k = real[1];
                    long x = real[2];
                    String fragmento = "desde " + rvTiempo(ki / 1000) + " hasta "
                            + (k == Long.MAX_VALUE ? "el final del video" : rvTiempo(k / 1000));
                    String lugar;
                    if (donde == 0) {
                        lugar = "Las copias van justo después del fragmento.";
                    } else if (donde == 1) {
                        lugar = "Las copias van al principio del video.";
                    } else if (x == Long.MAX_VALUE) {
                        lugar = "Las copias van al final del video.";
                    } else {
                        lugar = "Las copias van en " + rvTiempo(x / 1000) + ".";
                    }
                    String extra = " Dupliqué el fragmento " + fragmento + ". Se ve " + (copias + 1)
                            + " veces. " + lugar;
                    boolean ajustado = Math.abs(ki / 1000 - iniMs) >= 50
                            || (k == Long.MAX_VALUE ? finMs < totalMs - 100
                            : Math.abs(k / 1000 - finMs) >= 50);
                    if (ajustado) {
                        extra += " El fragmento empieza y termina en los puntos de corte del video "
                                + "más cercanos a lo que marcaste.";
                    }
                    videoGuardado(resultado[0], nombre, extra,
                            "Duplicar otro fragmento del mismo video",
                            () -> empezar(this::dqPasoTramo, this::dqManual));
                }, volverAqui);
    }

    private void dqInicio() {
        nuevaPantalla("Duplicar un fragmento de un video", this::mostrarMenu);
        String t = "Vamos a duplicar un fragmento de un video: escuchas el video, marcas dónde empieza "
                + "y dónde termina el fragmento, y eliges si se repite justo después, al principio, "
                + "al final o en otro momento, y cuántas veces. Te guiaré en tres pasos: el video, el "
                + "fragmento y dónde van las copias. No se vuelve a comprimir la imagen, así que es "
                + "rápido y no pierde calidad.";
        texto(t);
        guia(t);
        boton("Comenzar", this::dqPasoVideo);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void dqPasoVideo() {
        nuevaPantalla("Paso 1: el video", this::dqInicio);
        guia("Elige el video del que quieres duplicar un fragmento.");
        rvBloqueVideo(this::dqPasoVideo);
        if (rvUri != null) boton("Siguiente: elegir el fragmento", this::dqPasoTramo);
        boton("Atrás", this::dqInicio);
    }

    private void dqPasoTramo() {
        nuevaPantalla("Paso 2: el fragmento a duplicar", this::dqPasoVideo);
        guia("Escucha y marca dónde empieza y dónde termina el fragmento que quieres duplicar.");
        rvBloqueTramo(this::dqPasoTramo, true);
        boton("Siguiente: dónde van las copias", () -> {
            detenerEscucha();
            if (!rvEscribir) {
                rvUsarMarcas();
                dqPasoDonde();
            } else if (rvLeer(rvCampoIni, rvCampoFin, rvEstado)) {
                dqPasoDonde();
            }
        });
        boton("Atrás", this::dqPasoVideo);
    }

    private void dqPasoDonde() {
        nuevaPantalla("Paso 3: dónde van las copias", this::dqPasoTramo);
        guia("Elige dónde van las copias y cuántas quieres.");
        texto(rvResumen());
        dqBloqueDonde(false);
        boton("Siguiente", () -> {
            if (dqDonde == 3) dqPasoMomento();
            else dqPasoGuardar();
        });
        boton("Atrás", this::dqPasoTramo);
    }

    private void dqPasoMomento() {
        nuevaPantalla("Paso 4: el momento de las copias", this::dqPasoDonde);
        guia("Marca el momento del video donde quieres las copias.");
        dqCampoDest = null;
        if (rvPcm != null) {
            if (dqDest == null || !rvUri.equals(dqDestVideo)) {
                dqDest = new Marcas(rvPcm, rvPcm.length() / Audio.BYTES_MARCO);
                dqDestVideo = rvUri;
            }
            texto("Escucha el video y, en el momento donde quieres las copias, toca Marcar inicio "
                    + "aquí. Solo cuenta la marca de inicio. Las copias se ponen en el punto de corte "
                    + "del video más cercano antes de ese momento.");
            bloqueMarcas(dqDest);
        } else {
            texto("Este video no tiene sonido para escucharlo. Escribe el momento donde quieres las "
                    + "copias, en minutos y segundos, por ejemplo 1:05.");
            dqCampoDest = campoNombre("Momento de las copias", dqDestTexto);
        }
        boton("Siguiente: guardar", () -> {
            detenerEscucha();
            if (dqCampoDest != null) dqDestTexto = dqCampoDest.getText().toString();
            if (dqMomentoMs() < 0) return;
            dqCampoDest = null;
            dqPasoGuardar();
        });
        boton("Atrás", this::dqPasoDonde);
    }

    private void dqPasoGuardar() {
        final Runnable atras = dqDonde == 3 ? this::dqPasoMomento : this::dqPasoDonde;
        nuevaPantalla("Último paso: guardar el video", atras);
        guia("Último paso. Escribe el nombre y guarda el video.");
        texto(rvResumen() + " " + DQ_DONDE[dqDonde] + ". " + DQ_COPIAS[dqCopias] + ".");
        rvCampoIni = null;
        dqCampoDest = null;
        dqBloqueGuardar(this::dqPasoGuardar);
        boton("Atrás", atras);
    }

    private void dqManual() {
        nuevaPantalla("Duplicar un fragmento de un video, modo manual", this::mostrarMenu);
        encabezado("Video");
        rvBloqueVideo(this::dqManual);
        if (rvUri != null) {
            encabezado("Fragmento");
            rvBloqueTramo(this::dqManual, true);
            encabezado("Dónde van las copias");
            dqBloqueDonde(true);
            encabezado("Guardar");
            dqBloqueGuardar(this::dqManual);
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // CAMBIAR LA VELOCIDAD DE UN VIDEO (versión 1.3)
    // =====================================================================

    private Uri svUri;
    private String svNombre;
    private Video.Info svInfo;
    private File svPcm;
    private double svVel = 1.5;
    private boolean svTono = true;
    private String svDesde = "";
    private String svNombreSalida = "Video con otra velocidad";
    private EditText svCampo;
    private TextView svEstado;

    private void svCargar(final Uri u, final String nombre, final Video.Info info,
            final Runnable alTerminar, final Runnable atras) {
        final File pcm = cache("velocidad_video.pcm");
        leerSonido(u, info, pcm, () -> {
            svUri = u;
            svNombre = nombre;
            svInfo = info;
            svPcm = info.audio ? pcm : null;
            svDesde = "";
            String base = sinExtension(nombre);
            svNombreSalida = base.isEmpty() ? "Video con otra velocidad" : base + " con otra velocidad";
            alTerminar.run();
        }, atras);
    }

    private void svBloqueVideo(final Runnable refrescar) {
        texto(svUri == null ? "Todavía no elegiste el video." : textoVideo(svNombre, svInfo));
        boton(svUri == null ? "Elegir el video" : "Cambiar el video", () ->
                elegirVideo((u, i) -> svCargar(u, nombreDe(u), i, refrescar, refrescar), refrescar));
    }

    private String svResumen() {
        String que = svVel > 1.005 ? "más rápido" : svVel < 0.995 ? "más lento" : "igual";
        String t = "Velocidad " + textoVel(svVel) + ", " + que + ". El video pasará de "
                + textoDuracion(Math.round(svInfo.seg)) + " a "
                + textoDuracion(Math.round(svInfo.seg / svVel)) + ".";
        if (svPcm != null) {
            t += svTono ? " El tono de la voz se conserva." : " El tono cambia con la velocidad.";
        }
        if (svVel < 0.75) t += " Tan lento, la imagen puede verse a saltos.";
        if (svVel > 2) t += " Tan rápido, algunos reproductores pueden saltarse imágenes.";
        return t;
    }

    private boolean svLeer(EditText campo, TextView estado) {
        double v = leerVelocidad(campo.getText().toString());
        if (v < Edicion.VEL_MIN || v > Edicion.VEL_MAX) {
            estado.setText("Escribe una velocidad entre 0,25 y 4, por ejemplo 1,5 o 0,75.");
            return false;
        }
        svVel = v;
        estado.setText(svResumen());
        return true;
    }

    private void svBloqueVelocidad() {
        texto("Escribe la velocidad como un número: 1 es la normal, 2 es el doble de rápido y 0,5 es "
                + "la mitad. Va de 0,25 a 4.");
        final EditText campo = campoNombre("Velocidad del video", textoVel(svVel));
        final TextView estado = texto(svResumen());
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        for (final double v : VV_PRESETS) {
            boton("Poner la velocidad " + textoVel(v) + (v < 1 ? ", más lenta" : ", más rápida"), () -> {
                svVel = v;
                campo.setText(textoVel(v));
                estado.setText(svResumen());
            });
        }
        boton("Usar la velocidad escrita", () -> svLeer(campo, estado));
        if (svPcm != null) {
            ciclo("Tono", new String[] {"Conservar el tono de la voz",
                "Cambiar el tono con la velocidad, como un casete"}, () -> svTono ? 0 : 1, v -> {
                    svTono = v == 0;
                    estado.setText(svResumen());
                });
            final EditText desde = campoNombre("Escuchar desde (minutos:segundos, vacío para el "
                    + "principio)", svDesde);
            final TextView oido = texto("");
            oido.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            boton("Escuchar 20 segundos del sonido con la nueva velocidad", () -> {
                if (!svLeer(campo, estado)) {
                    oido.setText(estado.getText());
                    return;
                }
                svDesde = desde.getText().toString();
                svEscuchar(oido);
            });
        }
        svCampo = campo;
        svEstado = estado;
    }

    private void svEscuchar(final TextView estado) {
        double seg = svDesde.trim().isEmpty() ? 0 : leerTiempo(svDesde);
        final long desde = Math.round(seg * Audio.HZ);
        if (seg < 0 || desde >= svPcm.length() / Audio.BYTES_MARCO) {
            estado.setText("No entendí ese momento, o pasa del final del video.");
            return;
        }
        detenerVista();
        if (tts != null) tts.stop();
        final int id = pantallaId;
        final File pcm = svPcm;
        final double vel = svVel;
        final boolean tono = svTono;
        final File t1 = cache("sv_prev_a.pcm");
        final File t2 = cache("sv_prev_b.pcm");
        estado.setText("Preparando la vista previa.");
        new Thread(() -> {
            short[] datos = null;
            String error = null;
            try {
                datos = Edicion.vistaPreviaVelocidad(pcm, vel, tono, desde, 20, t1, t2);
            } catch (Throwable e) {
                error = textoError(e);
            }
            final short[] d = datos;
            final String falla = error;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                if (falla != null) {
                    estado.setText(falla);
                    return;
                }
                estado.setText("Escuchando con la velocidad " + textoVel(vel) + ".");
                reproducir(d, () -> {
                    if (id == pantallaId) estado.setText("Terminó la vista previa.");
                });
            });
        }).start();
    }

    private void svBloqueGuardar(final Runnable volverAqui) {
        final EditText nombre = campoNombre("Nombre del video", svNombreSalida);
        boton("Guardar el video con la nueva velocidad", () -> {
            if (svCampo != null && !svLeer(svCampo, svEstado)) {
                aviso(svEstado.getText().toString());
                return;
            }
            if (Math.abs(svVel - 1) < 0.005) {
                aviso("Con velocidad 1 el video queda igual. Elige otra velocidad.");
                return;
            }
            svNombreSalida = nombre.getText().toString();
            svExportar(volverAqui);
        });
    }

    private void svExportar(final Runnable volverAqui) {
        final Uri video = svUri;
        final File pcm = svPcm;
        final int giro = svInfo.giro;
        final double vel = svVel;
        final boolean tono = svTono;
        final String nombre = nombreArchivo(svNombreSalida, "Video con otra velocidad") + ".mp4";
        final File tmp = cache("sv_salida.mp4");
        final File tmpPcm = cache("sv_audio.pcm");
        final File m4a = cache("sv_audio.m4a");
        final Uri[] resultado = new Uri[1];
        trabajar("Cambiando la velocidad del video",
                "Estoy cambiando la velocidad y guardando el video. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        File nuevo = null;
                        if (pcm != null) {
                            Edicion.velocidad(pcm, tmpPcm, vel, tono, escalar(p, 0, 45), c);
                            Audio.pcmAM4a(tmpPcm, m4a, escalar(p, 45, 65), c);
                            tmpPcm.delete();
                            nuevo = m4a;
                        }
                        VideoEdicion.copiar(this, video, nuevo, false, giro, 0, Long.MAX_VALUE, vel,
                                tmp, escalar(p, 65, 92), c);
                        resultado[0] = Audio.guardar(this, tmp, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        tmp.delete();
                        tmpPcm.delete();
                        m4a.delete();
                    }
                },
                () -> videoGuardado(resultado[0], nombre, "",
                        "Probar otra velocidad con el mismo video",
                        () -> empezar(this::svPasoVelocidad, this::svManual)),
                volverAqui);
    }

    private void svInicio() {
        nuevaPantalla("Cambiar la velocidad de un video", this::mostrarMenu);
        String t = "Vamos a poner un video más rápido o más lento. Te guiaré en tres pasos: el video, "
                + "la velocidad y guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::svPasoVideo);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void svPasoVideo() {
        nuevaPantalla("Paso 1: el video para la velocidad", this::svInicio);
        guia("Elige el video al que quieres cambiarle la velocidad.");
        svBloqueVideo(this::svPasoVideo);
        if (svUri != null) boton("Siguiente: elegir la velocidad", this::svPasoVelocidad);
        boton("Atrás", this::svInicio);
    }

    private void svPasoVelocidad() {
        nuevaPantalla("Paso 2: la velocidad del video", this::svPasoVideo);
        guia("Elige la velocidad. Si el video tiene sonido, puedes escuchar cómo queda.");
        svBloqueVelocidad();
        boton("Siguiente: guardar", () -> {
            if (svLeer(svCampo, svEstado)) svPasoGuardar();
        });
        boton("Atrás", this::svPasoVideo);
    }

    private void svPasoGuardar() {
        nuevaPantalla("Paso 3: guardar el video", this::svPasoVelocidad);
        guia("Último paso. Escribe el nombre y guarda el video.");
        texto(svResumen());
        svCampo = null;
        svBloqueGuardar(this::svPasoGuardar);
        boton("Atrás", this::svPasoVelocidad);
    }

    private void svManual() {
        nuevaPantalla("Velocidad de un video, modo manual", this::mostrarMenu);
        encabezado("Video");
        svBloqueVideo(this::svManual);
        if (svUri != null) {
            encabezado("Velocidad");
            svBloqueVelocidad();
            encabezado("Guardar");
            svBloqueGuardar(this::svManual);
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // EFECTOS DE SONIDO EN UN VIDEO, CON MIS EFECTOS (versión 1.3)
    // =====================================================================

    private boolean efEsVideo = false; // los efectos colocados son para un video
    private Uri evUri;
    private Video.Info evInfo;
    private File evConSonido;
    private File evSilencio;
    private int evModo = 0; // 0 conservar el sonido del video, 1 solo los efectos

    private void evCargar(final Uri u, final String nombre, final Video.Info info,
            final Runnable alTerminar, final Runnable atras) {
        final File original = cache("ev_original.pcm");
        final File conSonido = cache("ev_sonido_n.pcm");
        final File silencio = cache("ev_silencio_n.pcm");
        final long marcos = Math.max(1, Math.round(info.seg * Audio.HZ));
        trabajar("Preparando el video",
                "Estoy leyendo el sonido del video. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        original.delete();
                        if (info.audio) {
                            Audio.decodificar(this, u, original, escalar(p, 0, 80), c);
                            VideoEdicion.ajustarLargo(original, conSonido, marcos, c);
                        }
                        VideoEdicion.ajustarLargo(null, silencio, marcos, c);
                    } finally {
                        original.delete();
                    }
                },
                () -> {
                    efReiniciar();
                    File a = cache("ev_sonido.pcm");
                    File b = cache("ev_silencio.pcm");
                    a.delete();
                    b.delete();
                    if (!silencio.renameTo(b) || (info.audio && !conSonido.renameTo(a))) {
                        mostrarError("No pude preparar el video. Revisa el espacio del teléfono.", atras);
                        return;
                    }
                    efEsVideo = true;
                    evUri = u;
                    evInfo = info;
                    evConSonido = info.audio ? a : null;
                    evSilencio = b;
                    evModo = info.audio ? 0 : 1;
                    efPcm = info.audio ? a : b;
                    efMarcos = marcos;
                    efNombre = nombre;
                    String base = sinExtension(nombre);
                    efNombreSalida = base.isEmpty() ? "Video con efectos" : base + " con efectos";
                    alTerminar.run();
                }, atras);
    }

    private void evBloqueVideo(final Runnable refrescar) {
        boolean hay = efEsVideo && efPcm != null;
        texto(hay ? textoVideo(efNombre, evInfo) : "Todavía no elegiste el video.");
        boton(hay ? "Cambiar el video" : "Elegir el video", () ->
                elegirVideo((u, i) -> evCargar(u, nombreDe(u), i, refrescar, refrescar), refrescar));
        if (hay && evConSonido != null) {
            ciclo("Sonido del video", new String[] {"conservarlo y sumar los efectos",
                "quitarlo y dejar solo los efectos"}, () -> evModo, v -> {
                    evModo = v;
                    efPcm = v == 0 ? evConSonido : evSilencio;
                });
        }
    }

    private void evBloqueGuardar(final Runnable volverAqui) {
        if (efColocados.isEmpty()) {
            texto("Coloca al menos un efecto para poder guardar el video.");
            return;
        }
        texto("Se guarda el video con " + efColocados.size()
                + (efColocados.size() == 1 ? " efecto" : " efectos") + " en sus momentos. Si un "
                + "efecto pasa del final del video, se corta ahí.");
        final EditText nombre = campoNombre("Nombre del video", efNombreSalida);
        boton("Guardar el video con los efectos", () -> {
            efNombreSalida = nombre.getText().toString();
            evExportar(volverAqui);
        });
    }

    private void evExportar(final Runnable volverAqui) {
        final String nombre = nombreArchivo(efNombreSalida, "Video con efectos") + ".mp4";
        final File pcm = efPcm;
        final EfArreglos a = efArreglos(efColocados);
        final Uri video = evUri;
        final int giro = evInfo.giro;
        final double seg = evInfo.seg;
        final File m4a = cache("ev_salida.m4a");
        final File tmp = cache("ev_salida.mp4");
        final Uri[] resultado = new Uri[1];
        trabajar("Poniendo los efectos en el video",
                "Estoy mezclando los efectos y guardando el video. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        m4a.delete();
                        tmp.delete();
                        Audio.exportarEfectos(pcm, a.archivos, a.segundos, a.volumenes, a.parteIni,
                                a.parteDur, false, m4a, escalar(p, 0, 70), c);
                        Video.unirConAudio(this, video, m4a, giro, seg, tmp, escalar(p, 70, 92), c);
                        resultado[0] = Audio.guardar(this, tmp, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        m4a.delete();
                        tmp.delete();
                    }
                },
                () -> videoGuardado(resultado[0], nombre, "", "Cambiar los efectos de este video",
                        () -> empezar(this::evPasoColocar, this::evManual)),
                volverAqui);
    }

    private void evInicio() {
        if (!efEsVideo || efDelTaller) efReiniciar();
        nuevaPantalla("Efectos de sonido en un video", this::mostrarMenu);
        String t = "Vamos a poner tus efectos de sonido en momentos exactos de un video. Te guiaré en "
                + "cuatro pasos: el video, Mis efectos, colocar los efectos y guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::evPasoVideo);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void evPasoVideo() {
        nuevaPantalla("Paso 1: el video para los efectos", this::evInicio);
        guia("Elige el video y decide si conservas su sonido.");
        evBloqueVideo(this::evPasoVideo);
        if (efEsVideo && efPcm != null) boton("Siguiente: Mis efectos", this::evPasoBiblioteca);
        boton("Atrás", this::evInicio);
    }

    private void evPasoBiblioteca() {
        nuevaPantalla("Paso 2: tus efectos para el video", this::evPasoVideo);
        guia("Aquí están tus efectos de sonido. Agrega los que quieras desde tu teléfono.");
        efBloqueBiblioteca(this::evPasoBiblioteca);
        if (efLista().length > 0) boton("Siguiente: colocar los efectos", this::evPasoColocar);
        boton("Atrás", this::evPasoVideo);
    }

    private void evPasoColocar() {
        nuevaPantalla("Paso 3: colocar los efectos en el video", this::evPasoBiblioteca);
        guia("Coloca cada efecto escuchando: pausas donde lo quieres y lo pones ahí.");
        efBloqueColocar(this::evPasoColocar);
        if (!efColocados.isEmpty()) boton("Siguiente: guardar", this::evPasoGuardar);
        boton("Atrás", this::evPasoBiblioteca);
    }

    private void evPasoGuardar() {
        nuevaPantalla("Paso 4: guardar el video con efectos", this::evPasoColocar);
        guia("Último paso. Escribe el nombre y guarda el video.");
        evBloqueGuardar(this::evPasoGuardar);
        boton("Atrás", this::evPasoColocar);
    }

    private void evManual() {
        if (!efEsVideo || efDelTaller) efReiniciar();
        nuevaPantalla("Efectos en un video, modo manual", this::mostrarMenu);
        encabezado("Video");
        evBloqueVideo(this::evManual);
        if (efEsVideo && efPcm != null) {
            encabezado("Mis efectos");
            efBloqueBiblioteca(this::evManual);
            encabezado("Efectos colocados");
            efBloqueColocar(this::evManual);
            encabezado("Guardar");
            evBloqueGuardar(this::evManual);
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // VERSIÓN 2.19: sonido al compartir, efectos en el taller, logo final,
    // grabadora de pantalla y guía de la aplicación
    // =====================================================================

    /**
     * El sonido de un video con texto, subtítulos o sticker se vuelve a codificar siempre: al
     * copiarlo tal cual, algunos videos quedaban mudos al compartirlos. Devuelve null si el video
     * no tiene sonido.
     */
    private File sonidoParaCompartir(Uri video, Video.Info info, File pcm, File m4a,
            Audio.Progreso p, Audio.Cancelado c) throws Exception {
        if (pcm != null) {
            Audio.pcmAM4a(pcm, m4a, p, c);
            return m4a;
        }
        if (!info.audio) return null;
        File tmp = cache("compartir_sonido.pcm");
        try {
            Audio.decodificar(this, video, tmp, null, c);
            Audio.pcmAM4a(tmp, m4a, p, c);
            return m4a;
        } finally {
            tmp.delete();
        }
    }

    // ----- Efectos de sonido dentro del taller de video (Camila, de Argentina) -----

    private boolean efDelTaller = false;

    private void tlEfectosAbrir() {
        efReiniciar();
        efDelTaller = true;
        efEsVideo = true;
        evConSonido = tlAct;
        efPcm = tlAct;
        efMarcos = tlMarcos();
        efNombre = tlNombre;
        tlEfectos();
    }

    private void tlEfectos() {
        nuevaPantalla("Taller: efectos de sonido", () -> {
            efReiniciar();
            tlPantalla();
        });
        String g = "Primero revisa tus efectos, luego colócalos escuchando y al final aplícalos. "
                + "La duración del video no cambia.";
        guia(g);
        texto(g);
        encabezado("Mis efectos");
        efBloqueBiblioteca(this::tlEfectos);
        encabezado("Efectos colocados");
        efBloqueColocar(this::tlEfectos);
        if (!efColocados.isEmpty()) {
            boton("Aplicar los efectos al video del taller", this::tlEfectosAplicar);
        }
        boton("Atrás, sin aplicar", () -> {
            efReiniciar();
            tlPantalla();
        });
    }

    private void tlEfectosAplicar() {
        final EfArreglos a = efArreglos(efColocados);
        final int n = efColocados.size();
        efReiniciar();
        tlAplicarOp(n == 1 ? "1 efecto de sonido" : n + " efectos de sonido",
                "Poniendo los efectos", "Estoy mezclando los efectos con el sonido.",
                (in, out, p, c) -> {
                    try (OutputStream os = new BufferedOutputStream(new FileOutputStream(out))) {
                        Audio.mezclarEfectos(in, a.archivos, a.segundos, a.volumenes, a.parteIni,
                                a.parteDur, 0, in.length() / Audio.BYTES_MARCO, (d, marcos) -> {
                                    byte[] b = new byte[marcos * Audio.BYTES_MARCO];
                                    for (int i = 0; i < marcos * 2; i++) {
                                        b[2 * i] = (byte) d[i];
                                        b[2 * i + 1] = (byte) (d[i] >> 8);
                                    }
                                    os.write(b);
                                }, p, c, 0, 100);
                    }
                });
    }

    // ----- Logo al final con sonido y brillo (Arcángel Fredes, de Argentina) -----

    private static final String[] LG_FONDOS = {"negro", "blanco", "azul oscuro", "café"};
    private static final int[] LG_COLORES = {0xFF000000, 0xFFFFFFFF, 0xFF0B1F4D, 0xFF3E2418};
    private static final int[] LG_SEG = {3, 4, 5};
    private static final String[] LG_SEG_TXT = {"3 segundos", "4 segundos", "5 segundos"};

    private Uri lgVideo;
    private String lgVideoNombre;
    private Video.Info lgInfo;
    private Uri lgLogo;
    private String lgLogoNombre;
    private int lgFondo = 0;
    private int lgTiempo = 1;
    private int lgSonido = 0; // 0 campanas, 1 sin sonido, 2 o más: un efecto de Mis efectos

    private void lgPantalla() {
        nuevaPantalla("Logo al final de un video", this::mostrarMenu);
        String g = "Elige el video, tu logo, el color del lienzo y el sonido. El logo aparece al "
                + "final, crece un poco y un brillo lo cruza. Queda mejor un logo con fondo "
                + "transparente.";
        guia(g);
        texto(g);
        texto(lgVideo == null ? "Todavía no elegiste el video." : textoVideo(lgVideoNombre, lgInfo));
        boton(lgVideo == null ? "Elegir el video" : "Cambiar el video", () ->
                elegirVideo((u, i) -> {
                    lgVideo = u;
                    lgVideoNombre = nombreDe(u);
                    lgInfo = i;
                    lgPantalla();
                }, this::lgPantalla));
        texto(lgLogo == null ? "Todavía no elegiste el logo." : "Logo: " + lgLogoNombre + ".");
        boton(lgLogo == null ? "Elegir la imagen del logo" : "Cambiar el logo", () ->
                elegirOrigenImagenes(false, uris -> {
                    lgLogo = uris.get(0);
                    lgLogoNombre = nombreDe(lgLogo);
                    lgPantalla();
                }));
        ciclo("Color del lienzo", LG_FONDOS, () -> lgFondo, v -> lgFondo = v);
        ciclo("Cuánto dura", LG_SEG_TXT, () -> lgTiempo, v -> lgTiempo = v);
        final File[] propios = efLista();
        final String[] sonidos = new String[propios.length + 2];
        sonidos[0] = "campanas de brillo";
        sonidos[1] = "sin sonido";
        for (int i = 0; i < propios.length; i++) sonidos[i + 2] = efNombreDe(propios[i]);
        if (lgSonido >= sonidos.length) lgSonido = 0;
        ciclo("Sonido", sonidos, () -> lgSonido, v -> lgSonido = v);
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar el sonido elegido", () -> {
            detenerVista();
            if (lgSonido == 1) {
                estado.setText("Elegiste sin sonido.");
                return;
            }
            try {
                File f = lgSonido == 0 ? cache("lg_muestra.pcm") : propios[lgSonido - 2];
                if (lgSonido == 0) Campanas.escribir(f, LG_SEG[lgTiempo]);
                escucharPcm(f, 0, LG_SEG[lgTiempo], estado, "Escuchando.", "Terminó la muestra.");
            } catch (Exception e) {
                estado.setText("No pude preparar el sonido.");
            }
        });
        if (lgVideo == null || lgLogo == null) {
            texto("Para guardar, elige el video y el logo.");
        } else {
            final EditText nombre = campoNombre("Nombre del video",
                    sinExtension(lgVideoNombre) + " con logo");
            boton("Guardar el video con el logo al final", () -> {
                detenerVista();
                lgExportar(nombre.getText().toString(),
                        lgSonido >= 2 ? propios[lgSonido - 2] : null);
            });
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    private void lgExportar(String escrito, final File propio) {
        final Uri video = lgVideo;
        final Video.Info info = lgInfo;
        final Uri logo = lgLogo;
        final int color = LG_COLORES[lgFondo];
        final int sonido = lgSonido;
        final double seg = LG_SEG[lgTiempo];
        final String nombre = nombreArchivo(escrito, "Video con logo") + ".mp4";
        final File imagen = cache("lg_imagen.mp4");
        final File delVideo = cache("lg_video.pcm");
        final File nuevoSonido = cache("lg_sonido.pcm");
        final File largo = cache("lg_largo.pcm");
        final File todo = cache("lg_todo.pcm");
        final File m4a = cache("lg_audio.m4a");
        final File salida = cache("lg_salida.mp4");
        final Uri[] resultado = new Uri[1];
        trabajar("Poniendo el logo al final",
                "Estoy preparando el logo y volviendo a comprimir el video. Mantén la aplicación "
                        + "abierta.",
                (p, c) -> {
                    try {
                        Bitmap b = Video.cargar(this, logo, 1600);
                        FotoEnVideo.logoAlFinal(this, video, info, b, color, seg, imagen,
                                escalar(p, 0, 80), c);
                        File audio = null;
                        if (info.audio || sonido != 1) {
                            long marcosVideo = Math.max(1, Math.round(info.seg * Audio.HZ));
                            long marcosLogo = Math.round(seg * Audio.HZ);
                            if (info.audio) {
                                Audio.decodificar(this, video, delVideo, escalar(p, 80, 86), c);
                            }
                            File fuente = null;
                            if (sonido == 0) {
                                Campanas.escribir(nuevoSonido, seg);
                                fuente = nuevoSonido;
                            } else if (propio != null) {
                                fuente = propio;
                            }
                            // Con silencio hasta completar lo que dura el logo.
                            VideoEdicion.ajustarLargo(fuente, largo, marcosLogo, c);
                            FotoEnVideo.juntarEnExtremo(info.audio ? delVideo : null, marcosVideo,
                                    largo, false, todo, c);
                            Audio.pcmAM4a(todo, m4a, escalar(p, 86, 94), c);
                            audio = m4a;
                        }
                        FotoEnVideo.ponerSonido(this, imagen, video, audio, false, info.giro,
                                info.seg + seg, salida, c);
                        resultado[0] = Audio.guardar(this, salida, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        imagen.delete();
                        delVideo.delete();
                        nuevoSonido.delete();
                        largo.delete();
                        todo.delete();
                        m4a.delete();
                        salida.delete();
                    }
                },
                () -> videoGuardado(resultado[0], nombre, " Al final aparece tu logo.",
                        "Probar otro logo o sonido", this::lgPantalla),
                this::lgPantalla);
    }

    // ----- Grabadora de pantalla -----

    private static final int PEDIDO_PANTALLA = 2190;
    private int gpSonido = 0;

    private void gpPantalla() {
        nuevaPantalla("Grabar la pantalla", this::mostrarMenu);
        final int aqui = pantallaId;
        // Solo se actualiza sola si sigues en esta pantalla: no te saca de otra herramienta.
        ServicioPantalla.alTerminar = () -> {
            if (!isDestroyed() && pantallaId == aqui) gpPantalla();
        };
        if (ServicioPantalla.grabando) {
            String t = "Se está grabando la pantalla. Puedes ir a otras aplicaciones. Para "
                    + "terminar, toca Detener aquí o en la notificación.";
            texto(t);
            guia(t);
            boton("Detener y guardar la grabación", () -> ServicioPantalla.detener(this));
        } else if (ServicioPantalla.guardando) {
            texto("Guardando la grabación.");
        } else {
            if (ServicioPantalla.resultado != null) {
                texto("Última grabación guardada en Películas: " + ServicioPantalla.nombre + ".");
                final Uri u = ServicioPantalla.resultado;
                boton("Reproducir la grabación", () -> abrirArchivo(u, "video/mp4"));
                boton("Compartir la grabación", () -> compartir(u, "video/mp4"));
                botonesDelVideo(u, ServicioPantalla.nombre);
            } else if (ServicioPantalla.error != null) {
                texto(ServicioPantalla.error);
            }
            String t = "Graba lo que ocurre en tu pantalla. Con micrófono se oye tu voz y lo que "
                    + "suene por el altavoz, incluido el lector de pantalla. El sonido interno del "
                    + "teléfono no se graba. Android te pedirá confirmar cada vez. Cuidado con "
                    + "contraseñas y mensajes: todo lo que se ve queda en el video.";
            texto(t);
            guia(t);
            ciclo("Sonido", new String[] {"con micrófono", "sin sonido"}, () -> gpSonido,
                    v -> gpSonido = v);
            boton("Empezar a grabar", () -> {
                Runnable pedir = () -> {
                    MediaProjectionManager mpm = (MediaProjectionManager)
                            getSystemService(MEDIA_PROJECTION_SERVICE);
                    startActivityForResult(mpm.createScreenCaptureIntent(), PEDIDO_PANTALLA);
                };
                // El mismo permiso de micrófono y de avisos que usa la grabadora de audio.
                if (gpSonido == 0) conMicrofono(pedir);
                else pedir.run();
            });
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    // ----- Guía de la aplicación con Gemini -----

    private String gaPregunta = "";
    private String gaRespuesta = "";

    private void gaPantalla() {
        nuevaPantalla("Guía de la aplicación", this::mostrarMenu);
        String g = "Pregunta cómo se hace algo en Estudio. Contesta Gemini, con tu clave, y puede "
                + "equivocarse.";
        guia(gaRespuesta.isEmpty() ? g : "Listo, la respuesta está en pantalla.");
        texto(g);
        TextView respuesta = null;
        if (!gaRespuesta.isEmpty()) {
            texto("Tu pregunta: " + gaPregunta);
            respuesta = texto(gaRespuesta);
        }
        final EditText campo = campoNombre("Escribe tu pregunta", "");
        boton("Preguntar", () -> {
            String q = campo.getText().toString().trim();
            if (q.isEmpty()) {
                aviso("Primero escribe tu pregunta.");
                return;
            }
            gaPreguntar(q);
        });
        boton("Preguntar hablando, con el micrófono", () ->
                dictar("Di tu pregunta sobre la aplicación", "es-MX", this::gaPreguntar));
        boton("Volver al menú", this::mostrarMenu);
        if (respuesta != null) enfocarVista(respuesta);
    }

    private void gaPreguntar(final String q) {
        conClave(() -> {
            final String clave = claveGemini();
            final String[] r = new String[1];
            trabajar("Preguntando a la guía", "Gemini está preparando la respuesta.",
                    (p, c) -> r[0] = GuiaApp.preguntar(clave, Gemini.orden(clave, true), q, c),
                    () -> {
                        gaPregunta = q;
                        gaRespuesta = r[0];
                        gaPantalla();
                    }, this::gaPantalla);
        }, this::gaPantalla);
    }

    // ---------- Qué hacer con un video recién guardado (versión 2.3) ----------

    private static final String[] OPCIONES_VIDEO = {
        "Describirlo con Gemini y hacerle preguntas",
        "Cambiar la velocidad",
        "Subirle el volumen",
        "Cambiar el tono del sonido",
        "Agregarle efectos de sonido",
        "Agregarle un audio",
        "Ponerle texto",
        "Subtítulos automáticos",
        "Recortarlo",
        "Poner una foto en un tramo",
        "Dividirlo en partes",
        "Pasarlo a vertical",
        "Convertirlo en audio",
        "Ponerle una imagen al final",
        "Reducirle el ruido de fondo",
        "Revisarlo para Instagram y Facebook",
        "Ponerle un audio antes o después, sin mezclarlo",
        "Ponerle un sticker o marca de agua"
    };

    /**
     * Desde la versión 2.4 (sugerencia de Camila), las herramientas de video están junto al video
     * recién creado, en una sola lista para no llenar la pantalla.
     */
    private void botonesDelVideo(final Uri uri, final String nombre) {
        boton("Más opciones para este video", () -> opcionesDelVideo(uri, nombre));
    }

    private void opcionesDelVideo(final Uri u, final String nombre) {
        new AlertDialog.Builder(this)
                .setTitle("¿Qué quieres hacer con " + nombre + "?")
                .setItems(OPCIONES_VIDEO, (d, cual) ->
                        conVideo(u, info -> hacerConVideo(cual, u, nombre, info)))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void hacerConVideo(int cual, Uri u, String nombre, Video.Info info) {
        final Runnable menu = this::mostrarMenu;
        switch (cual) {
            case 17:
                maCargar(u, nombre, info, this::maPantalla, menu);
                break;
            case 16:
                axUsarVideo(u, nombre, info);
                axInicio();
                break;
            case 0:
                dxAbrir(u, nombre, info);
                break;
            case 1:
                svCargar(u, nombre, info,
                        () -> empezar(this::svPasoVelocidad, this::svManual), menu);
                break;
            case 2:
                voCargar(u, nombre, info, () -> empezar(this::voPasoVolumen, this::voManual), menu);
                break;
            case 3:
                tvCargar(u, nombre, info, () -> empezar(this::tvPasoTono, this::tvManual), menu);
                break;
            case 4:
                evCargar(u, nombre, info,
                        () -> empezar(this::evPasoBiblioteca, this::evManual), menu);
                break;
            case 5:
                avUsarVideo(u, nombre, info);
                aviso("Video elegido: " + nombre);
                empezar(this::avPasoAudio, this::avManual);
                break;
            case 6:
                txCargar(u, nombre, info, () -> empezar(this::txPasoTextos, this::txManual), menu);
                break;
            case 7:
                sbCargar(u, nombre, info, () -> empezar(this::sbPasoCrear, this::sbManual), menu);
                break;
            case 8:
                rvCargar(u, nombre, info, () -> empezar(this::rvPasoTramo, this::rvManual), menu);
                break;
            case 9:
                fvCargar(u, nombre, info, () -> empezar(this::fvPasoTramo, this::fvManual), menu);
                break;
            case 10:
                dvAbrir(u, nombre, info);
                break;
            case 11:
                hvAbrir(u, nombre, info);
                break;
            case 12:
                eaUsarVideo(u, nombre, info);
                aviso("Video elegido: " + nombre);
                empezar(this::eaPasoGuardar, this::eaManual);
                break;
            case 13:
                fiCargar(u, nombre, info, () -> empezar(this::fiPasoImagen, this::fiManual), menu);
                break;
            case 14:
                nvCargar(u, nombre, info, () -> empezar(this::nvPasoAjustes, this::nvManual), menu);
                break;
            default:
                igAbrir(u, nombre, info);
        }
    }

    private void conVideo(final Uri u, final Consumer<Video.Info> seguir) {
        final Video.Info[] info = new Video.Info[1];
        trabajar("Revisando el video", "Estoy leyendo los datos del video.",
                (p, c) -> info[0] = Video.info(this, u),
                () -> seguir.accept(info[0]), this::mostrarMenu);
    }

    // =====================================================================
    // DESCRIBIR UN VIDEO Y HACERLE PREGUNTAS (versión 2.3)
    // =====================================================================

    private Uri dxUri;
    private String dxNombre;
    private Video.Info dxInfo;
    private String dxTexto;
    private JSONArray dxContenidos = new JSONArray();
    private final ArrayList<String[]> dxPreguntas = new ArrayList<>();
    private boolean dxRevisar = false; // versión 2.13: revisar un video grabado con la cámara
    private static final String DX_REVISION = "Me grabé yo mismo y no puedo ver el video. Dime si "
            + "salgo completo y centrado, si hay suficiente luz, si la imagen se mueve o se ve "
            + "borrosa, si se me oye claro y qué cambiaría para grabarlo mejor.";

    private void dxElegir(Uri u, String nombre, Video.Info info) {
        dxUri = u;
        dxNombre = nombre;
        dxInfo = info;
        dxTexto = null;
        dxContenidos = new JSONArray();
        dxPreguntas.clear();
        dxRevisar = false;
    }

    private void dxAbrir(Uri u, String nombre, Video.Info info) {
        dxElegir(u, nombre, info);
        dxPantalla();
    }

    private void dxInicio() {
        nuevaPantalla("Describir un video", this::mostrarMenu);
        String t = "Gemini te cuenta qué se ve en un video y después puedes hacerle preguntas. "
                + "También puedes compartir un video a Estudio desde WhatsApp o desde tus archivos.";
        texto(t);
        guia(t);
        boton("Elegir el video", () -> elegirVideo((u, i) -> dxAbrir(u, nombreDe(u), i),
                this::dxInicio));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void dxManual() {
        if (dxUri != null) dxPantalla();
        else dxInicio();
    }

    private void dxPantalla() {
        if (dxTexto != null) {
            dxResultado(false);
            return;
        }
        nuevaPantalla("Describir este video", this::mostrarMenu);
        texto(textoVideo(dxNombre, dxInfo));
        String t = "Para describirlo, la aplicación envía el video completo a Gemini, de Google, con "
                + "tu clave. Google lo guarda hasta dos días y, con el nivel gratuito, puede usarlo "
                + "para mejorar sus productos: no envíes videos privados o confidenciales. Los "
                + "videos largos tardan más, gastan más datos y más cupo de tu clave, así que "
                + "conviene usar Wifi. La descripción puede tener errores.";
        texto(t);
        guia(t);
        dsBloqueOpciones();
        claveBloque(this::dxPantalla);
        boton("Describir el video", () -> conClave(this::dxDescribir, this::dxPantalla));
        boton("Elegir otro video", () -> elegirVideo((u, i) -> dxAbrir(u, nombreDe(u), i),
                this::dxPantalla));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void dxDescribir() {
        final String clave = claveGemini();
        final Uri video = dxUri;
        final int detalle = prefs.getInt("desc_detalle", 0);
        final int idioma = prefs.getInt("desc_idioma", 0);
        final JSONArray contenidos = new JSONArray();
        final String[] r = new String[1];
        String tipo = null;
        try {
            tipo = getContentResolver().getType(video);
        } catch (Exception ignorada) {
            // se usa MP4
        }
        final String mime = tipo != null && tipo.startsWith("video/") ? tipo : "video/mp4";
        final boolean revisar = dxRevisar;
        final String[] revision = new String[1];
        trabajar("Describiendo el video", "Primero envío el video a Google y después Gemini lo "
                + "mira. Puede tardar varios minutos. Mantén la aplicación abierta.",
                (p, c) -> {
                    JSONObject subido = Gemini.subirVideo(this, video, mime, clave, p, c);
                    r[0] = Gemini.describirVideo(subido, clave, Gemini.orden(clave, false),
                            detalle, idioma, contenidos, c);
                    if (revisar) {
                        revision[0] = Gemini.preguntarSobreVideo(clave, Gemini.orden(clave, false),
                                contenidos, DX_REVISION, idioma, c);
                    }
                    p.porcentaje(100);
                },
                () -> {
                    dxTexto = r[0];
                    dxContenidos = contenidos;
                    dxPreguntas.clear();
                    dxRevisar = false;
                    if (revision[0] != null) {
                        dxPreguntas.add(new String[] {"Cómo salí en el video", revision[0]});
                    }
                    dxResultado(true);
                }, this::dxPantalla);
    }

    private void dxPreguntar(final String pregunta) {
        final String clave = claveGemini();
        final int idioma = prefs.getInt("desc_idioma", 0);
        final JSONArray contenidos = dxContenidos;
        final String[] r = new String[1];
        trabajar("Preguntando sobre el video", "Gemini está revisando el video para responder.",
                (p, c) -> {
                    r[0] = Gemini.preguntarSobreVideo(clave, Gemini.orden(clave, false), contenidos,
                            pregunta, idioma, c);
                    p.porcentaje(100);
                },
                () -> {
                    dxPreguntas.add(new String[] {pregunta, r[0]});
                    dxResultado(true);
                }, () -> dxResultado(false));
    }

    private void dxResultado(boolean enfocarNuevo) {
        if (enfocarNuevo) focoTitulo = null;
        nuevaPantalla("Descripción del video", this::mostrarMenu);
        texto("Video: " + dxNombre + ".");
        encabezado("Descripción");
        View aEnfocar = texto(dxTexto);
        boton("Copiar la descripción", () -> copiarTexto("Descripción", dxTexto));
        boton("Compartir la descripción como texto", () -> compartirTexto(dxTexto));
        if (!dxPreguntas.isEmpty()) {
            encabezado("Preguntas y respuestas");
            for (int i = 0; i < dxPreguntas.size(); i++) {
                String[] par = dxPreguntas.get(i);
                texto("Pregunta " + (i + 1) + ": " + par[0]);
                aEnfocar = texto("Respuesta " + (i + 1) + ": " + par[1]);
            }
            boton("Copiar la última respuesta", () ->
                    copiarTexto("Respuesta", dxPreguntas.get(dxPreguntas.size() - 1)[1]));
        }
        encabezado("Preguntarle a Gemini sobre el video");
        final int idioma = Math.max(0, Math.min(DS_VOZ.length - 1, prefs.getInt("desc_idioma", 0)));
        final EditText campo = campoNombre("Escribe tu pregunta sobre el video", "");
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Enviar la pregunta escrita", () -> {
            String q = campo.getText().toString().trim();
            if (q.isEmpty()) {
                estado.setText("Primero escribe tu pregunta.");
                return;
            }
            dxPreguntar(q);
        });
        boton("Hacer la pregunta hablando, con el micrófono", () ->
                dictar("Di tu pregunta sobre el video", DS_VOZ[idioma], this::dxPreguntar));
        encabezado("Sugerencias de edición");
        texto("Gemini puede proponerte mejoras para este video, usando solo las herramientas que "
                + "ya tiene esta aplicación. Son ideas: tú decides si las aplicas.");
        boton("Pedirle a Gemini sugerencias de edición", () ->
                conClave(this::dxSugerir, () -> dxResultado(false)));
        boton("Reproducir el video", () -> abrirArchivo(dxUri, "video/*"));
        boton("Describir otro video", () -> {
            dxElegir(null, null, null);
            dxInicio();
        });
        boton("Volver al menú", this::mostrarMenu);
        guia(dxPreguntas.isEmpty() ? "Listo, la descripción está en pantalla."
                : "Listo, la respuesta está en pantalla.");
        if (enfocarNuevo) enfocarVista(aEnfocar);
    }

    // ----- Sugerencias de edición con Gemini (versión 2.5) -----

    /**
     * Lo que Gemini puede sugerir. La herramienta número i es la opción i + 1 de OPCIONES_VIDEO y
     * la que abre hacerConVideo, así que el orden debe ser el mismo.
     */
    private static final String[] DX_HERRAMIENTAS = {
        "Cambiar la velocidad del video, más rápido o más lento.",
        "Subir el volumen del sonido del video, con un limitador para que no se distorsione.",
        "Cambiar el tono del sonido del video, más agudo o más grave.",
        "Agregar efectos de sonido propios en momentos exactos del video, o en las pausas de la voz.",
        "Agregar un audio al video, por ejemplo música de fondo mezclada con su sonido, o cambiar "
                + "su audio.",
        "Poner texto sobre el video, en los tramos que se marquen escuchando.",
        "Subtítulos automáticos: escribir en el video lo que se dice en él.",
        "Recortar el video: conservar un tramo o quitar uno.",
        "Poner una foto de la galería en un tramo del video, conservando el sonido.",
        "Dividir el video en partes de la duración que se elija, por ejemplo de 90 segundos para "
                + "estados de WhatsApp.",
        "Pasar un video horizontal a vertical, o uno vertical a horizontal.",
        "Convertir el video en solo audio.",
        "Poner una imagen fija al final del video, por ejemplo un logotipo o una despedida.",
        "Reducir el ruido de fondo del sonido del video, útil con voz hablada.",
        "Revisar el video para Instagram y Facebook: duración, formato vertical, resolución y "
                + "sonido, con título, descripción y etiquetas para publicarlo."
    };

    private void dxSugerir() {
        final String clave = claveGemini();
        final int idioma = prefs.getInt("desc_idioma", 0);
        final JSONArray contenidos = dxContenidos;
        final String[] r = new String[1];
        trabajar("Pidiendo sugerencias de edición",
                "Gemini está pensando qué mejoras te propone para este video, con las herramientas "
                        + "de la aplicación. Mantén la aplicación abierta.",
                (p, c) -> {
                    r[0] = Gemini.sugerirEdicion(clave, Gemini.orden(clave, false), contenidos,
                            DX_HERRAMIENTAS, idioma, c);
                    p.porcentaje(100);
                },
                () -> dxSugerencias(r[0]), () -> dxResultado(false));
    }

    private void dxSugerencias(String respuesta) {
        final List<Integer> herramientas = new ArrayList<>();
        final List<String> motivos = new ArrayList<>();
        boolean leido = false;
        try {
            int a = respuesta.indexOf('{');
            int b = respuesta.lastIndexOf('}');
            JSONObject j = new JSONObject(respuesta.substring(a, b + 1));
            JSONArray lista = j.optJSONArray("sugerencias");
            if (lista != null) {
                for (int i = 0; i < lista.length() && herramientas.size() < 4; i++) {
                    JSONObject o = lista.optJSONObject(i);
                    if (o == null) continue;
                    int h = o.optInt("herramienta", -1);
                    if (h < 0 || h >= DX_HERRAMIENTAS.length || herramientas.contains(h)) continue;
                    herramientas.add(h);
                    motivos.add(o.optString("motivo", "").trim());
                }
            }
            leido = true;
        } catch (Exception e) {
            herramientas.clear();
            motivos.clear();
        }
        nuevaPantalla("Sugerencias para el video", () -> dxResultado(false));
        texto("Video: " + dxNombre + ".");
        if (!leido) {
            String t = "No pude entender la respuesta de Gemini. Inténtalo de nuevo.";
            texto(t);
            guia(t);
            boton("Pedir las sugerencias otra vez", () ->
                    conClave(this::dxSugerir, () -> dxResultado(false)));
        } else if (herramientas.isEmpty()) {
            String t = "Gemini no encontró mejoras que proponer para este video con las "
                    + "herramientas de la aplicación.";
            texto(t);
            guia(t);
        } else {
            int n = herramientas.size();
            String t = "Gemini propone " + n + (n == 1 ? " mejora" : " mejoras") + ". Son ideas y "
                    + "puede equivocarse: tú decides. Debajo de cada una hay un botón que abre la "
                    + "herramienta con este video.";
            texto(t);
            guia(t);
            for (int i = 0; i < n; i++) {
                final int cual = herramientas.get(i) + 1;
                String motivo = motivos.get(i);
                if (!motivo.isEmpty() && !motivo.endsWith(".")) motivo += ".";
                texto((i + 1) + ". " + OPCIONES_VIDEO[cual]
                        + (motivo.isEmpty() ? "." : ": " + motivo));
                boton("Abrir: " + OPCIONES_VIDEO[cual], () ->
                        hacerConVideo(cual, dxUri, dxNombre, dxInfo));
            }
        }
        boton("Volver a la descripción", () -> dxResultado(false));
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // DIVIDIR UN VIDEO EN PARTES (versión 2.3, sugerencia de Zuleika)
    // =====================================================================

    private static final String[] DV_NOMBRES = {"30 segundos, para estados",
        "90 segundos, para estados de WhatsApp", "3 minutos", "5 minutos", "Otra duración"};
    private static final int[] DV_SEGUNDOS = {30, 90, 180, 300, 0};

    private Uri dvUri;
    private String dvNombre;
    private Video.Info dvInfo;
    private int dvOpcion = 1;
    private String dvOtra = "60";

    private void dvAbrir(Uri u, String nombre, Video.Info info) {
        dvUri = u;
        dvNombre = nombre;
        dvInfo = info;
        dvPantalla();
    }

    private void dvInicio() {
        nuevaPantalla("Dividir un video en partes", this::mostrarMenu);
        String t = "Vamos a partir un video largo en partes de la duración que elijas. La imagen no "
                + "se vuelve a comprimir: es rápido y no pierde calidad.";
        texto(t);
        guia(t);
        boton("Elegir el video", () -> elegirVideo((u, i) -> dvAbrir(u, nombreDe(u), i),
                this::dvInicio));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void dvManual() {
        if (dvUri != null) dvPantalla();
        else dvInicio();
    }

    private void dvPantalla() {
        nuevaPantalla("Elegir la duración de las partes", this::mostrarMenu);
        texto(textoVideo(dvNombre, dvInfo));
        guia("Elige cuánto puede durar cada parte.");
        ciclo("Duración de cada parte", DV_NOMBRES, () -> dvOpcion, v -> dvOpcion = v);
        texto("Si elegiste Otra duración, escribe abajo cuántos segundos.");
        final EditText otra = campoNombre("Segundos de cada parte, solo para Otra duración", dvOtra);
        otra.setInputType(InputType.TYPE_CLASS_NUMBER);
        boton("Calcular las partes", () -> {
            dvOtra = otra.getText().toString().trim();
            int seg = DV_SEGUNDOS[dvOpcion];
            if (seg == 0) {
                try {
                    seg = Integer.parseInt(dvOtra);
                } catch (NumberFormatException e) {
                    seg = 0;
                }
            }
            if (seg < 5) {
                aviso("Escribe al menos 5 segundos.");
                return;
            }
            if (dvInfo.seg <= seg) {
                aviso("El video ya dura menos que eso: no hace falta dividirlo.");
                return;
            }
            dvCalcular(seg);
        });
        boton("Elegir otro video", () -> elegirVideo((u, i) -> dvAbrir(u, nombreDe(u), i),
                this::dvPantalla));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void dvCalcular(final int segundos) {
        final Uri video = dvUri;
        final long durUs = Math.round(dvInfo.seg * 1000000);
        final long[][] r = new long[1][];
        trabajar("Calculando los cortes", "Estoy buscando dónde se puede cortar el video.",
                (p, c) -> r[0] = DivisorVideo.cortes(this, video, durUs, segundos * 1000000L, c),
                () -> dvConfirmar(r[0]), this::dvPantalla);
    }

    private void dvConfirmar(final long[] cortes) {
        nuevaPantalla("Revisar las partes", this::dvPantalla);
        final int n = cortes.length - 1;
        String t = "Saldrán " + n + " partes. La última dura "
                + textoDuracion(Math.max(1, Math.round((cortes[n] - cortes[n - 1]) / 1e6)))
                + ". Los cortes se hacen un poco antes del límite, donde el video lo permite, así "
                + "que pueden caer a mitad de una palabra.";
        texto(t);
        guia(t);
        for (int i = 0; i < n; i++) {
            texto("Parte " + (i + 1) + " de " + n + ": de " + textoMomento(cortes[i] * Audio.HZ / 1000000)
                    + " a " + textoMomento(cortes[i + 1] * Audio.HZ / 1000000) + ".");
        }
        boton("Guardar las " + n + " partes", () -> dvGuardar(cortes));
        boton("Cambiar la duración", this::dvPantalla);
    }

    private void dvGuardar(final long[] cortes) {
        final Uri video = dvUri;
        final Video.Info info = dvInfo;
        final int n = cortes.length - 1;
        final String base = nombreArchivo(sinExtension(dvNombre), "Video");
        final File pcm = cache("dv_sonido.pcm");
        final File tramo = cache("dv_tramo.pcm");
        final File m4a = cache("dv_tramo.m4a");
        final File tmp = cache("dv_parte.mp4");
        final List<Uri> hechas = new ArrayList<>();
        final List<String> nombres = new ArrayList<>();
        trabajar("Dividiendo el video", "Estoy guardando las partes. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        boolean copia = info.audio && VideoEdicion.audioCopiable(this, video);
                        if (info.audio && !copia) Audio.decodificar(this, video, pcm, escalar(p, 0, 30), c);
                        for (int i = 0; i < n; i++) {
                            File nuevo = null;
                            if (info.audio && !copia) {
                                Audio.recortarPcm(pcm, tramo, cortes[i] * Audio.HZ / 1000000,
                                        cortes[i + 1] * Audio.HZ / 1000000, null, c);
                                Audio.pcmAM4a(tramo, m4a, null, c);
                                nuevo = m4a;
                            }
                            VideoEdicion.copiar(this, video, nuevo, copia, info.giro, cortes[i],
                                    i == n - 1 ? Long.MAX_VALUE : cortes[i + 1] - 1000, 1.0, tmp,
                                    null, c);
                            String nombre = base + " parte " + (i + 1) + " de " + n + ".mp4";
                            Uri u = Audio.guardar(this, tmp, nombre, "video/mp4", true);
                            hechas.add(u);
                            nombres.add(Audio.nombreGuardado(this, u, nombre));
                            p.porcentaje(30 + (i + 1) * 70 / n);
                        }
                    } finally {
                        pcm.delete();
                        tramo.delete();
                        m4a.delete();
                        tmp.delete();
                    }
                },
                () -> dvResultado(hechas, nombres), this::dvPantalla);
    }

    private void dvResultado(final List<Uri> hechas, final List<String> nombres) {
        nuevaPantalla("Video dividido", this::mostrarMenu);
        String t = "Guardé " + hechas.size() + " partes en la carpeta Películas, dentro de la carpeta "
                + Audio.CARPETA + ".";
        texto(t);
        guia("Listo. " + t);
        for (int i = 0; i < hechas.size(); i++) {
            final Uri u = hechas.get(i);
            encabezado(nombres.get(i));
            boton("Reproducir la parte " + (i + 1), () -> abrirArchivo(u, "video/mp4"));
            boton("Compartir la parte " + (i + 1), () -> compartir(u, "video/mp4"));
            final String nombreParte = nombres.get(i);
            boton("Más opciones para la parte " + (i + 1), () -> opcionesDelVideo(u, nombreParte));
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // VIDEO HORIZONTAL A VERTICAL (versión 2.3) Y VERTICAL A HORIZONTAL (versión 2.10)
    // =====================================================================

    private static final String[] HV_MODOS = {
        "Se ve completo, al centro, con barras negras arriba y abajo",
        "Llena la pantalla con la parte del centro; se cortan los lados",
        "Llena la pantalla con la parte izquierda",
        "Llena la pantalla con la parte derecha"};

    /** Versión 2.10: las mismas cuatro formas, para pasar un video vertical a horizontal. */
    private static final String[] HV_MODOS_H = {
        "Se ve completo, al centro, con barras negras a los lados",
        "Llena la pantalla con la parte del centro; se cortan arriba y abajo",
        "Llena la pantalla con la parte de arriba",
        "Llena la pantalla con la parte de abajo"};

    private Uri hvUri;
    private String hvNombre;
    private Video.Info hvInfo;
    private int hvModo = 0;

    private void hvAbrir(Uri u, String nombre, Video.Info info) {
        hvUri = u;
        hvNombre = nombre;
        hvInfo = info;
        hvPantalla();
    }

    private void hvInicio() {
        nuevaPantalla("Video horizontal a vertical, o vertical a horizontal", this::mostrarMenu);
        String t = "Vamos a cambiar la orientación de un video. Si el video es horizontal, lo paso a "
                + "vertical, como se usa en los estados de WhatsApp y en los videos cortos. Si es "
                + "vertical, lo paso a horizontal, para verlo en una pantalla acostada. Yo detecto "
                + "cuál es y te ofrezco la que corresponde.";
        texto(t);
        guia(t);
        boton("Elegir el video", () -> elegirVideo((u, i) -> hvAbrir(u, nombreDe(u), i),
                this::hvInicio));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void hvManual() {
        if (hvUri != null) hvPantalla();
        else hvInicio();
    }

    private void hvPantalla() {
        boolean acostado = hvInfo.giro == 90 || hvInfo.giro == 270;
        final int ancho = acostado ? hvInfo.alto : hvInfo.ancho;
        final int alto = acostado ? hvInfo.ancho : hvInfo.alto;
        final boolean aHorizontal = alto > ancho;
        nuevaPantalla(aHorizontal ? "Cómo quedará en horizontal" : "Cómo quedará en vertical",
                this::mostrarMenu);
        texto(textoVideo(hvNombre, hvInfo));
        if (ancho == alto) {
            String t = "Este video es cuadrado, así que no tiene una orientación que cambiar.";
            texto(t);
            guia(t);
        } else if (!aHorizontal) {
            guia("Este video es horizontal. Elige cómo quieres que quede en vertical.");
            ciclo("Cómo queda", HV_MODOS, () -> hvModo, v -> hvModo = v);
            int queda = (int) Math.round(100.0 * alto * 9 / 16 / ancho);
            texto("Si eliges llenar la pantalla, se conserva cerca del " + Math.min(100, queda)
                    + " por ciento del ancho y lo demás se corta.");
            final EditText nombre = campoNombre("Nombre del video",
                    nombreArchivo(sinExtension(hvNombre), "Video") + " vertical");
            boton("Guardar el video vertical", () -> hvGuardar(nombre.getText().toString()));
        } else {
            guia("Este video es vertical. Elige cómo quieres que quede en horizontal.");
            ciclo("Cómo queda", HV_MODOS_H, () -> hvModo, v -> hvModo = v);
            int queda = (int) Math.round(100.0 * ancho * 9 / 16 / alto);
            texto("Si eliges llenar la pantalla, se conserva cerca del " + Math.min(100, queda)
                    + " por ciento del alto y lo demás se corta. Si prefieres que no se corte nada, "
                    + "elige la primera forma: el video se ve completo, con barras negras a los lados.");
            final EditText nombre = campoNombre("Nombre del video",
                    nombreArchivo(sinExtension(hvNombre), "Video") + " horizontal");
            boton("Guardar el video horizontal", () -> hvGuardar(nombre.getText().toString()));
        }
        boton("Elegir otro video", () -> elegirVideo((u, i) -> hvAbrir(u, nombreDe(u), i),
                this::hvPantalla));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void hvGuardar(String escrito) {
        final Uri video = hvUri;
        final Video.Info info = hvInfo;
        final int modo = hvModo;
        final boolean acostado = info.giro == 90 || info.giro == 270;
        final boolean aHorizontal = (acostado ? info.ancho : info.alto)
                > (acostado ? info.alto : info.ancho);
        final String nombre = nombreArchivo(escrito,
                aHorizontal ? "Video horizontal" : "Video vertical") + ".mp4";
        final File imagen = cache("hv_imagen.mp4");
        final File pcm = cache("hv_sonido.pcm");
        final File m4a = cache("hv_sonido.m4a");
        final File salida = cache("hv_salida.mp4");
        final Uri[] resultado = new Uri[1];
        trabajar(aHorizontal ? "Pasando el video a horizontal" : "Pasando el video a vertical",
                "Estoy rehaciendo la imagen. Con videos largos tarda bastante. Mantén la aplicación "
                        + "abierta.",
                (p, c) -> {
                    try {
                        if (aHorizontal) {
                            FotoEnVideo.aHorizontal(this, video, info, modo, imagen,
                                    escalar(p, 0, 85), c);
                        } else {
                            FotoEnVideo.aVertical(this, video, info, modo, imagen,
                                    escalar(p, 0, 85), c);
                        }
                        boolean copia = info.audio && VideoEdicion.audioCopiable(this, video);
                        File nuevo = null;
                        if (info.audio && !copia) {
                            Audio.decodificar(this, video, pcm, null, c);
                            Audio.pcmAM4a(pcm, m4a, null, c);
                            nuevo = m4a;
                        }
                        // La imagen nueva ya está derecha, sin giro.
                        FotoEnVideo.ponerSonido(this, imagen, video, nuevo, copia, 0, info.seg,
                                salida, c);
                        resultado[0] = Audio.guardar(this, salida, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        imagen.delete();
                        pcm.delete();
                        m4a.delete();
                        salida.delete();
                    }
                },
                () -> videoGuardado(resultado[0], nombre, "", "Probar otra forma con el mismo video",
                        this::hvPantalla),
                this::hvPantalla);
    }

    // =====================================================================
    // INSERTAR PAUSAS EN UN AUDIO ESCUCHANDO (versión 1.5)
    // =====================================================================

    private static final int PEDIDO_PAUSAS = 18;
    private static final String[] IP_DURACIONES_TXT = {"medio segundo", "1 segundo", "2 segundos",
        "3 segundos", "5 segundos", "7 segundos", "10 segundos"};
    private static final double[] IP_DURACIONES = {0.5, 1, 2, 3, 5, 7, 10};

    private String ipNombre;
    private File ipPcm; // el audio con las pausas ya puestas
    private Marcas ipMarcas;
    private final ArrayList<long[]> ipPuestas = new ArrayList<>(); // {momento, largo}, en marcos
    private int ipDuracion = 1;
    private int ipFormato = 0;
    private String ipNombreSalida = "Audio con pausas";

    private void ipCargar(final Uri u, final String nombre, final Runnable alTerminar,
            final Runnable atras) {
        final File pcm = cache("pausas.pcm");
        prepararAudio(u, nombre, pcm, marcos -> {
            ipNombre = nombre;
            ipPcm = pcm;
            ipMarcas = new Marcas(pcm, marcos);
            ipPuestas.clear();
            String base = sinExtension(nombre);
            ipNombreSalida = base.isEmpty() ? "Audio con pausas" : base + " con pausas";
            alTerminar.run();
        }, atras);
    }

    private void ipBloqueAudio(final Runnable refrescar) {
        if (ipPcm != null) {
            texto("Audio: " + ipNombre + ". Dura " + textoMomento(ipMarcas.total) + ".");
        } else {
            texto("Todavía no elegiste el audio.");
        }
        boton(ipPcm != null ? "Cambiar el audio" : "Elegir el audio", () ->
                elegirArchivo(PEDIDO_PAUSAS, "audio/*", false, uris ->
                        ipCargar(uris.get(0), nombreDe(uris.get(0)), refrescar, refrescar)));
    }

    /** Sustituye el audio de trabajo por el que se acaba de calcular. */
    private boolean ipCambiarPor(File nuevo, Runnable refrescar) {
        ipPcm.delete();
        if (!nuevo.renameTo(ipPcm)) {
            ipPcm = null;
            mostrarError("No pude guardar el cambio. Revisa el espacio del teléfono y vuelve a "
                    + "elegir el audio.", refrescar);
            return false;
        }
        ipMarcas.total = ipPcm.length() / Audio.BYTES_MARCO;
        return true;
    }

    private void ipInsertar(final long momento, final Runnable refrescar) {
        final File pcm = ipPcm;
        final File nuevo = cache("pausas_tmp.pcm");
        final long largo = Math.round(IP_DURACIONES[ipDuracion] * Audio.HZ);
        final String cuanto = IP_DURACIONES_TXT[ipDuracion];
        trabajar("Insertando la pausa", "Un momento.",
                (p, c) -> Edicion.insertarSilencio(pcm, nuevo, momento, largo, p, c),
                () -> {
                    if (!ipCambiarPor(nuevo, refrescar)) return;
                    ipPuestas.add(new long[] {momento, largo});
                    // Se queda justo después de la pausa, para seguir escuchando desde ahí.
                    ipMarcas.pos = Math.min(ipMarcas.total, momento + largo);
                    aviso("Puse una pausa de " + cuanto + " en " + textoMomento(momento) + ".");
                    refrescar.run();
                }, refrescar);
    }

    private void ipBloquePausas(final Runnable refrescar) {
        if (ipPcm == null) return;
        final Marcas m = ipMarcas;
        texto("Toca Reproducir o pausar y escucha. Donde quieras el silencio, toca Insertar la pausa "
                + "aquí. Puedes poner todas las que quieras, una por una.");
        final SeekBar[] posicion = new SeekBar[1];
        final TextView estado = bloqueReproductor(m, posicion, null);
        ciclo("Duración de la pausa", IP_DURACIONES_TXT, () -> ipDuracion, v -> ipDuracion = v);
        boton("Insertar la pausa aquí", () -> ipInsertar(momentoActual(m), refrescar));
        encabezado("Pausas puestas");
        if (ipPuestas.isEmpty()) {
            texto("Todavía no pusiste ninguna pausa.");
            return;
        }
        final long[] ultima = ipPuestas.get(ipPuestas.size() - 1);
        texto("Llevas " + ipPuestas.size() + (ipPuestas.size() == 1 ? " pausa" : " pausas")
                + ". La última está en " + textoMomento(ultima[0]) + " y dura "
                + textoMomento(ultima[1]) + ".");
        boton("Escuchar la última pausa, con 3 segundos antes y después", () ->
                escuchar(m, Math.max(0, ultima[0] - 3L * Audio.HZ),
                        Math.min(m.total, ultima[0] + ultima[1] + 3L * Audio.HZ), true, estado,
                        () -> estado.setText("Terminó la escucha.")));
        boton("Quitar la última pausa", () -> {
            detenerEscucha();
            final File pcm = ipPcm;
            final File nuevo = cache("pausas_tmp.pcm");
            trabajar("Quitando la pausa", "Un momento.",
                    (p, c) -> Edicion.quitarTramo(pcm, nuevo, ultima[0], ultima[0] + ultima[1], p, c),
                    () -> {
                        if (!ipCambiarPor(nuevo, refrescar)) return;
                        ipPuestas.remove(ipPuestas.size() - 1);
                        m.pos = Math.min(m.total, ultima[0]);
                        aviso("Quité la última pausa.");
                        refrescar.run();
                    }, refrescar);
        });
    }

    private void ipBloqueGuardar(final Runnable volverAqui) {
        if (ipPcm == null || ipPuestas.isEmpty()) {
            texto("Primero inserta al menos una pausa.");
            return;
        }
        texto("El audio con las pausas dura " + textoMomento(ipMarcas.total) + ".");
        final EditText nombre = campoNombre("Nombre del archivo", ipNombreSalida);
        ciclo("Formato", Mp3.FORMATOS, () -> ipFormato, v -> ipFormato = v);
        boton("Guardar el audio con pausas", () -> {
            detenerEscucha();
            ipNombreSalida = nombre.getText().toString();
            ipExportar(volverAqui);
        });
    }

    private void ipExportar(final Runnable volverAqui) {
        final boolean mp3 = ipFormato == 2;
        // Para MP3 primero se hace un WAV de trabajo y después se comprime.
        final boolean wav = ipFormato == 1 || mp3;
        final String nombre = nombreArchivo(ipNombreSalida, "Audio con pausas")
                + Mp3.extension(ipFormato);
        final String mime = Mp3.mime(ipFormato);
        final File pcm = ipPcm;
        final File tmp = cache(wav ? "pausas_salida.wav" : "pausas_salida.m4a");
        final Uri[] resultado = new Uri[1];
        trabajar("Guardando el audio", "Estoy guardando el audio con las pausas. Mantén la "
                + "aplicación abierta.",
                (p, c) -> {
                    try {
                        tmp.delete();
                        if (wav) Audio.pcmAWav(pcm, tmp, escalar(p, 0, 95), c);
                        else Audio.pcmAM4a(pcm, tmp, escalar(p, 0, 95), c);
                        resultado[0] = guardarAudio(tmp, nombre, mime, mp3, c);
                    } finally {
                        tmp.delete();
                    }
                },
                () -> ipResultado(resultado[0], nombre, mime), volverAqui);
    }

    private void ipResultado(final Uri uri, String nombre, final String mime) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        ultimaMezclaUri = uri;
        ultimaMezclaNombre = guardado;
        nuevaPantalla("Audio guardado", this::mostrarMenu);
        String t = "Tu audio se guardó en la carpeta Música, dentro de la carpeta " + Audio.CARPETA
                + ", con el nombre " + guardado + ".";
        texto(t);
        guia("Listo. " + t);
        boton("Reproducir el audio", () -> abrirArchivo(uri, mime));
        boton("Compartir el audio", () -> compartir(uri, mime));
        botonEliminar(uri, false);
        boton("Crear un video con este audio", () -> vdUsarAudioExistente(uri, guardado));
        boton("Seguir con las pausas del mismo audio", () ->
                empezar(this::ipPasoPausas, this::ipManual));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void ipInicio() {
        nuevaPantalla("Insertar pausas en un audio", this::mostrarMenu);
        String t = "Vamos a poner silencios en un audio, sin tener que saber los tiempos: escuchas y, "
                + "donde quieras la pausa, tocas un botón. Te guiaré en tres pasos: el audio, las "
                + "pausas y guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::ipPasoAudio);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void ipPasoAudio() {
        nuevaPantalla("Paso 1: el audio para las pausas", this::ipInicio);
        guia("Elige el audio al que le quieres poner pausas.");
        ipBloqueAudio(this::ipPasoAudio);
        if (ipPcm != null) boton("Siguiente: poner las pausas", this::ipPasoPausas);
        boton("Atrás", this::ipInicio);
    }

    private void ipPasoPausas() {
        nuevaPantalla("Paso 2: las pausas", this::ipPasoAudio);
        guia("Escucha y toca Insertar la pausa aquí donde la quieras.");
        ipBloquePausas(this::ipPasoPausas);
        if (!ipPuestas.isEmpty()) {
            boton("Siguiente: guardar", () -> {
                detenerEscucha();
                ipPasoGuardar();
            });
        }
        boton("Atrás", this::ipPasoAudio);
    }

    private void ipPasoGuardar() {
        nuevaPantalla("Paso 3: guardar el audio con pausas", this::ipPasoPausas);
        guia("Último paso. Elige el nombre y el formato, y guarda.");
        ipBloqueGuardar(this::ipPasoGuardar);
        boton("Atrás", this::ipPasoPausas);
    }

    private void ipManual() {
        nuevaPantalla("Insertar pausas, modo manual", this::mostrarMenu);
        encabezado("Audio");
        ipBloqueAudio(this::ipManual);
        if (ipPcm != null) {
            encabezado("Pausas");
            ipBloquePausas(this::ipManual);
            encabezado("Guardar");
            ipBloqueGuardar(this::ipManual);
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // UNA FOTO EN UN TRAMO DE UN VIDEO (versión 1.5, sugerencia de Carlos, de Colombia)
    // =====================================================================

    private Uri fvUri;
    private String fvNombre;
    private Video.Info fvInfo;
    private Marcas fvMarcas; // null si el video no tiene sonido
    private File fvPcm;
    private long fvIniMs = 0;
    private long fvFinMs = 0;
    private Uri fvFoto;
    private String fvFotoNombre;
    private final FotoEnVideo.Ajuste fvAjuste = new FotoEnVideo.Ajuste();
    private String fvNombreSalida = "Video con foto";
    private EditText fvCampoIni;
    private EditText fvCampoFin;

    private void fvCargar(final Uri u, final String nombre, final Video.Info info,
            final Runnable alTerminar, final Runnable atras) {
        final File pcm = cache("foto_video.pcm");
        leerSonido(u, info, pcm, () -> {
            fvUri = u;
            fvNombre = nombre;
            fvInfo = info;
            fvPcm = info.audio ? pcm : null;
            fvMarcas = info.audio ? new Marcas(pcm, pcm.length() / Audio.BYTES_MARCO) : null;
            fvIniMs = 0;
            fvFinMs = (long) (info.seg * 1000);
            String base = sinExtension(nombre);
            fvNombreSalida = base.isEmpty() ? "Video con foto" : base + " con foto";
            alTerminar.run();
        }, atras);
    }

    private void fvBloqueVideo(final Runnable refrescar) {
        texto(fvUri == null ? "Todavía no elegiste el video." : textoVideo(fvNombre, fvInfo));
        boton(fvUri == null ? "Elegir el video" : "Cambiar el video", () ->
                elegirVideo((u, i) -> fvCargar(u, nombreDe(u), i, refrescar, refrescar), refrescar));
    }

    private void fvBloqueTramo() {
        fvCampoIni = null;
        fvCampoFin = null;
        if (fvMarcas != null) {
            texto("Escuchas el sonido del video y marcas dónde empieza y dónde termina el tramo que "
                    + "va a mostrar la foto. El sonido no cambia.");
            bloqueMarcas(fvMarcas);
            return;
        }
        texto("Este video no tiene sonido, así que escribe el inicio y el final del tramo como "
                + "minutos y segundos, por ejemplo 1:05.");
        fvCampoIni = campoNombre("Inicio", rvTiempo(fvIniMs));
        fvCampoFin = campoNombre("Final", rvTiempo(fvFinMs));
    }

    /** Toma el tramo de las marcas o de los tiempos escritos. Devuelve null o lo que falta. */
    private String fvTomarTramo() {
        long total = (long) (fvInfo.seg * 1000);
        if (fvMarcas != null) {
            Marcas m = fvMarcas;
            fvIniMs = Math.max(0, Math.min(m.desde() * 1000 / Audio.HZ, total - 100));
            fvFinMs = m.fin < 0 || m.fin >= m.total - Audio.HZ / 10 ? total
                    : Math.max(fvIniMs + 100, Math.min(m.fin * 1000 / Audio.HZ, total));
        } else if (fvCampoIni != null) {
            double a = leerTiempo(fvCampoIni.getText().toString());
            double b = leerTiempo(fvCampoFin.getText().toString());
            if (a < 0 || b < 0) return "No entendí los tiempos. Escríbelos como 1:05.";
            long x = Math.round(a * 1000);
            long y = Math.min(Math.round(b * 1000), total);
            if (y - x < 100) return "El final tiene que estar después del inicio.";
            fvIniMs = x;
            fvFinMs = y;
        }
        if (!fvAjuste.aLado && fvIniMs < 100 && fvFinMs >= total - 100) {
            return "El tramo es todo el video. Pon primero una marca de inicio o de fin.";
        }
        return null;
    }

    private String fvResumen() {
        return "La foto se verá" + (fvAjuste.encima ? " encima del video" : "")
                + (fvAjuste.aLado ? " a un lado del video" : "") + " desde "
                + rvTiempo(fvIniMs) + " hasta " + rvTiempo(fvFinMs) + ", durante "
                + rvTiempo(Math.max(0, fvFinMs - fvIniMs)) + ".";
    }

    private void fvBloqueFoto(final Runnable refrescar) {
        texto(fvFoto == null ? "Todavía no elegiste la foto." : "Foto: " + fvFotoNombre + ".");
        boton(fvFoto == null ? "Elegir la foto" : "Cambiar la foto", () -> {
            // Si los tiempos se escriben en esta misma pantalla, se guardan antes de redibujarla.
            if (fvCampoIni != null) fvTomarTramo();
            elegirOrigenImagenes(false, uris -> {
                fvFoto = uris.get(0);
                fvFotoNombre = nombreDe(fvFoto);
                fvAjuste.giro = 0;
                fvAjuste.parte = 0;
                aviso("Foto elegida: " + fvFotoNombre);
                refrescar.run();
            });
        });
    }

    private void fvBloqueAjuste(final Runnable refrescar) {
        if (fvFoto == null || fvUri == null) return;
        final ImageView[] vista = new ImageView[1];
        final TextView[] estado = new TextView[1];
        final Runnable revisar = () -> fvRevisar(estado[0], vista[0]);
        ciclo("Cómo se muestra la foto", FotoEnVideo.NOMBRES_MODO,
                () -> fvAjuste.aLado ? 2 : (fvAjuste.encima ? 1 : 0), v -> {
                    fvAjuste.encima = v == 1;
                    fvAjuste.aLado = v == 2;
                    refrescar.run();
                });
        if (fvAjuste.aLado) {
            ciclo("De qué lado va la foto", FotoEnVideo.NOMBRES_LADO, () -> fvAjuste.lado, v -> {
                fvAjuste.lado = v;
                revisar.run();
            });
            ciclo("Cuánto ocupa la foto", FotoEnVideo.NOMBRES_TAMANO_LADO, () -> fvAjuste.tamano,
                    v -> {
                        fvAjuste.tamano = v;
                        revisar.run();
                    });
            ciclo("Cómo se acomoda la foto", Video.NOMBRES_ENCUADRE, () -> fvAjuste.encuadre, v -> {
                fvAjuste.encuadre = v;
                revisar.run();
            });
        } else if (fvAjuste.encima) {
            ciclo("Tamaño de la foto", FotoEnVideo.NOMBRES_TAMANO, () -> fvAjuste.tamano, v -> {
                fvAjuste.tamano = v;
                revisar.run();
            });
            ciclo("Dónde va la foto", FotoEnVideo.NOMBRES_POSICION, () -> fvAjuste.posicion, v -> {
                fvAjuste.posicion = v;
                revisar.run();
            });
        } else {
            ciclo("Cómo se acomoda la foto", Video.NOMBRES_ENCUADRE, () -> fvAjuste.encuadre, v -> {
                fvAjuste.encuadre = v;
                revisar.run();
            });
            ciclo("Si rellena el cuadro, se conserva", FotoEnVideo.NOMBRES_PARTE,
                    () -> fvAjuste.parte, v -> {
                        fvAjuste.parte = v;
                        revisar.run();
                    });
        }
        ciclo("Giro de la foto", FotoEnVideo.NOMBRES_GIRO, () -> fvAjuste.giro, v -> {
            fvAjuste.giro = v;
            revisar.run();
        });
        encabezado("Revisar antes de guardar");
        estado[0] = texto("");
        estado[0].setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        vista[0] = new ImageView(this);
        vista[0].setAdjustViewBounds(true);
        vista[0].setMaxHeight(dp(280));
        vista[0].setContentDescription("Vista previa de la foto dentro del video");
        contenido.addView(vista[0], new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        boton("Revisar cómo queda", revisar);
        boton("Describir cómo queda con Gemini", () -> {
            final Runnable volverAqui = asistente() ? this::fvPasoFoto : this::fvManual;
            conClave(() -> fvDescribir(volverAqui), volverAqui);
        });
        texto("Al describir con Gemini se envía a Google la imagen de la vista previa, con tu clave.");
        revisar.run();
    }

    /** Calcula en segundo plano la vista previa y la explicación de cómo queda la foto. */
    private void fvRevisar(final TextView estado, final ImageView vista) {
        final Uri foto = fvFoto;
        final Uri video = fvUri;
        final long iniMs = fvIniMs;
        final Video.Info info = fvInfo;
        final FotoEnVideo.Ajuste a = fvCopiaAjuste();
        final int id = pantallaId;
        new Thread(() -> {
            String t;
            Bitmap b = null;
            try {
                t = a.aLado ? FotoEnVideo.comoQuedaALado(info, a)
                        : a.encima ? FotoEnVideo.comoQuedaEncima(this, foto, info, a)
                        : FotoEnVideo.comoQueda(this, foto, info, a);
                int[] tam = FotoEnVideo.tamanoVisto(info);
                b = FotoEnVideo.vista(this, foto, info, video, iniMs, a,
                        Math.max(16, tam[0] / 2) & ~1, Math.max(16, tam[1] / 2) & ~1);
            } catch (Throwable e) {
                Registro.error("revisar la foto de un video", e);
                t = "No pude preparar la foto. " + textoError(e);
            }
            final String s = t;
            final Bitmap listo = b;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                estado.setText(s);
                if (listo != null) {
                    vista.setImageBitmap(listo);
                    vista.setContentDescription("Vista previa. " + s);
                }
            });
        }).start();
    }

    private FotoEnVideo.Ajuste fvCopiaAjuste() {
        FotoEnVideo.Ajuste a = new FotoEnVideo.Ajuste();
        a.encuadre = fvAjuste.encuadre;
        a.parte = fvAjuste.parte;
        a.giro = fvAjuste.giro;
        a.encima = fvAjuste.encima;
        a.aLado = fvAjuste.aLado;
        a.lado = fvAjuste.lado;
        a.tamano = fvAjuste.tamano;
        a.posicion = fvAjuste.posicion;
        return a;
    }

    private void fvDescribir(final Runnable volverAqui) {
        final Uri foto = fvFoto;
        final Uri video = fvUri;
        final long iniMs = fvIniMs;
        final Video.Info info = fvInfo;
        final FotoEnVideo.Ajuste a = fvCopiaAjuste();
        final String clave = claveGemini();
        final int idioma = prefs.getInt("desc_idioma", 0);
        final File jpg = cache("foto_vista.jpg");
        final String[] resultado = new String[1];
        trabajar("Describiendo cómo queda",
                "Estoy enviando la vista previa a Gemini. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        int[] tam = FotoEnVideo.tamanoVisto(info);
                        Bitmap b = FotoEnVideo.vista(this, foto, info, video, iniMs, a, tam[0],
                                tam[1]);
                        try (FileOutputStream os = new FileOutputStream(jpg)) {
                            b.compress(Bitmap.CompressFormat.JPEG, 90, os);
                        }
                        b.recycle();
                        String[] modelos = Gemini.orden(clave, true);
                        resultado[0] = Gemini.describirYConversar(this, Uri.fromFile(jpg), clave,
                                modelos, 1, idioma, new JSONArray(), c);
                        p.porcentaje(100);
                    } finally {
                        jpg.delete();
                    }
                },
                () -> {
                    nuevaPantalla("Así queda la foto en el video", volverAqui);
                    TextView t = texto(resultado[0]);
                    boton("Volver a ajustar la foto", volverAqui);
                    enfocarVista(t);
                }, volverAqui);
    }

    private void fvBloqueEscuchar() {
        if (fvPcm == null) return;
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar el sonido que acompaña a la foto", () -> {
            String falta = fvTomarTramo();
            if (falta != null) {
                estado.setText(falta);
                return;
            }
            escuchar(fvMarcas, fvIniMs * Audio.HZ / 1000,
                    Math.min(fvMarcas.total, fvFinMs * Audio.HZ / 1000), true, estado,
                    () -> estado.setText("Terminó el tramo."));
        });
    }

    private void fvBloqueGuardar(final Runnable volverAqui) {
        if (fvFoto == null) {
            texto("Primero elige la foto.");
            return;
        }
        texto("Para cambiar la imagen hay que volver a comprimir el video completo, así que tarda "
                + "más que un recorte: un video largo puede llevar varios minutos. El sonido se "
                + "conserva.");
        final EditText nombre = campoNombre("Nombre del video", fvNombreSalida);
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        fvBloqueEscuchar();
        boton("Guardar el video con la foto", () -> {
            detenerEscucha();
            String falta = fvTomarTramo();
            if (falta != null) {
                estado.setText(falta);
                return;
            }
            fvNombreSalida = nombre.getText().toString();
            fvExportar(volverAqui);
        });
    }

    private void fvExportar(final Runnable volverAqui) {
        final Uri video = fvUri;
        final Video.Info info = fvInfo;
        final File pcm = fvPcm;
        final Uri foto = fvFoto;
        final FotoEnVideo.Ajuste a = fvCopiaAjuste();
        final long ini = fvIniMs < 100 ? 0 : fvIniMs * 1000;
        final long fin = fvFinMs >= (long) (info.seg * 1000) - 100 ? Long.MAX_VALUE : fvFinMs * 1000;
        final String resumen = fvResumen();
        final String nombre = nombreArchivo(fvNombreSalida, "Video con foto") + ".mp4";
        final File imagen = cache("fv_imagen.mp4");
        final File m4a = cache("fv_audio.m4a");
        final File salida = cache("fv_salida.mp4");
        final Uri[] resultado = new Uri[1];
        trabajar("Poniendo la foto en el video",
                "Estoy cambiando la imagen en el tramo marcado. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        FotoEnVideo.cambiarImagen(this, video, info, foto, a, ini, fin, imagen,
                                escalar(p, 0, 85), c);
                        boolean copia = info.audio && VideoEdicion.audioCopiable(this, video);
                        File nuevo = null;
                        if (pcm != null && !copia) {
                            Audio.pcmAM4a(pcm, m4a, escalar(p, 85, 93), c);
                            nuevo = m4a;
                        }
                        FotoEnVideo.ponerSonido(this, imagen, video, nuevo, copia, info.giro,
                                info.seg, salida, c);
                        resultado[0] = Audio.guardar(this, salida, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        imagen.delete();
                        m4a.delete();
                        salida.delete();
                    }
                },
                () -> videoGuardado(resultado[0], nombre, " " + resumen,
                        "Poner otra foto en el mismo video original",
                        () -> empezar(this::fvPasoTramo, this::fvManual)),
                volverAqui);
    }

    private void fvInicio() {
        nuevaPantalla("Poner una foto en un tramo de un video", this::mostrarMenu);
        String t = "Vamos a mostrar una foto durante una parte de un video, conservando su sonido. "
                + "La foto puede tapar toda la imagen del video, ir encima de ella en un tamaño y "
                + "un lugar que tú eliges, o ir a un lado del video, que se reduce para dejarle "
                + "sitio. Te guiaré en "
                + "cuatro pasos: el video, el tramo, que marcas escuchando, la foto y su acomodo, y "
                + "guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::fvPasoVideo);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void fvPasoVideo() {
        nuevaPantalla("Paso 1: el video para la foto", this::fvInicio);
        guia("Elige el video.");
        fvBloqueVideo(this::fvPasoVideo);
        if (fvUri != null) boton("Siguiente: marcar el tramo", this::fvPasoTramo);
        boton("Atrás", this::fvInicio);
    }

    private void fvPasoTramo() {
        nuevaPantalla("Paso 2: el tramo para la foto", this::fvPasoVideo);
        guia("Marca dónde empieza y dónde termina el tramo que va a mostrar la foto.");
        fvBloqueTramo();
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Siguiente: elegir la foto", () -> {
            detenerEscucha();
            String falta = fvTomarTramo();
            if (falta != null) estado.setText(falta);
            else fvPasoFoto();
        });
        boton("Atrás", this::fvPasoVideo);
    }

    private void fvPasoFoto() {
        nuevaPantalla("Paso 3: la foto", this::fvPasoTramo);
        guia("Elige la foto, acomódala y revisa cómo queda.");
        texto(fvResumen());
        fvBloqueFoto(this::fvPasoFoto);
        fvBloqueAjuste(this::fvPasoFoto);
        if (fvFoto != null) boton("Siguiente: guardar", this::fvPasoGuardar);
        boton("Atrás", this::fvPasoTramo);
    }

    private void fvPasoGuardar() {
        nuevaPantalla("Paso 4: guardar el video con la foto", this::fvPasoFoto);
        guia("Último paso. Escribe el nombre y guarda el video.");
        texto(fvResumen() + " Foto: " + fvFotoNombre + ".");
        fvCampoIni = null;
        fvBloqueGuardar(this::fvPasoGuardar);
        boton("Atrás", this::fvPasoFoto);
    }

    private void fvManual() {
        nuevaPantalla("Foto en un video, modo manual", this::mostrarMenu);
        encabezado("Video");
        fvBloqueVideo(this::fvManual);
        if (fvUri != null) {
            encabezado("Tramo");
            fvBloqueTramo();
            encabezado("Foto");
            fvBloqueFoto(this::fvManual);
            fvBloqueAjuste(this::fvManual);
            encabezado("Guardar");
            fvBloqueGuardar(this::fvManual);
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // TEXTO SOBRE UN VIDEO YA TERMINADO (versión 2.0, sugerencia de Alexander, de Colombia)
    // =====================================================================

    private Uri txUri;
    private String txNombre;
    private Video.Info txInfo;
    private File txPcm; // el sonido del video, o null si no tiene
    private String txNombreSalida = "Video con texto";
    private final ArrayList<FotoEnVideo.Letrero> txLetreros = new ArrayList<>();

    private void txCargar(final Uri u, final String nombre, final Video.Info info,
            final Runnable alTerminar, final Runnable atras) {
        final File pcm = cache("texto_video.pcm");
        leerSonido(u, info, pcm, () -> {
            txUri = u;
            txNombre = nombre;
            txInfo = info;
            txPcm = info.audio ? pcm : null;
            txLetreros.clear();
            String base = sinExtension(nombre);
            txNombreSalida = base.isEmpty() ? "Video con texto" : base + " con texto";
            alTerminar.run();
        }, atras);
    }

    private void txBloqueVideo(final Runnable refrescar) {
        texto(txUri == null ? "Todavía no elegiste el video." : textoVideo(txNombre, txInfo));
        boton(txUri == null ? "Elegir el video" : "Cambiar el video", () ->
                elegirVideo((u, i) -> txCargar(u, nombreDe(u), i, refrescar, refrescar), refrescar));
    }

    private String txTramo(FotoEnVideo.Letrero l) {
        return "desde " + rvTiempo(l.iniMs) + " hasta " + rvTiempo(l.finMs);
    }

    private void txBloqueLista(final Runnable refrescar) {
        int n = txLetreros.size();
        texto(n == 0 ? "Todavía no pusiste ningún texto."
                : "Tienes " + n + (n == 1 ? " texto puesto." : " textos puestos.")
                + " Toca uno para cambiarlo o quitarlo.");
        boton("Agregar un texto", () -> {
            FotoEnVideo.Letrero l = new FotoEnVideo.Letrero();
            // El estilo del texto anterior se repite, para no elegirlo cada vez.
            if (!txLetreros.isEmpty()) {
                l = txLetreros.get(txLetreros.size() - 1).copia();
                l.estilo.rotulo = "";
            }
            l.iniMs = 0;
            l.finMs = (long) (txInfo.seg * 1000);
            txEditar(-1, refrescar, l);
        });
        for (int i = 0; i < n; i++) {
            final int idx = i;
            FotoEnVideo.Letrero l = txLetreros.get(i);
            String t = l.estilo.rotulo.trim();
            if (t.length() > 40) t = t.substring(0, 40) + "…";
            boton("Texto " + (i + 1) + ": " + t + ", " + txTramo(l),
                    () -> txEditar(idx, refrescar, txLetreros.get(idx).copia()));
        }
    }

    /** Escribir un texto, elegir cuándo se ve y cómo. El borrador conserva lo que se va eligiendo. */
    private void txEditar(final int idx, final Runnable regreso, final FotoEnVideo.Letrero l) {
        final Runnable aqui = () -> txEditar(idx, regreso, l);
        final Video.Imagen e = l.estilo;
        nuevaPantalla(idx < 0 ? "Agregar un texto al video" : "Cambiar un texto del video", regreso);
        campoMultilinea("Texto que se verá sobre el video", e.rotulo, 200, s -> e.rotulo = s);

        encabezado("Cuándo se ve");
        texto("Se ve " + txTramo(l) + ". El video dura " + rvTiempo((long) (txInfo.seg * 1000)) + ".");
        final EditText[] campos = new EditText[2];
        if (txPcm != null) {
            boton("Elegir el tramo escuchando", () -> txMarcar(l, aqui));
        } else {
            texto("Este video no tiene sonido, así que escribe el inicio y el final como minutos y "
                    + "segundos, por ejemplo 1:05.");
            campos[0] = campoNombre("Inicio", rvTiempo(l.iniMs));
            campos[1] = campoNombre("Final", rvTiempo(l.finMs));
        }

        encabezado("Cómo se ve");
        final TextView[] estado = new TextView[1];
        final ImageView[] vista = new ImageView[1];
        ciclo("Lugar del texto", Video.NOMBRES_ROTULO_POS, () -> e.rotuloPos, v -> e.rotuloPos = v);
        ciclo("Tamaño de la letra", Video.NOMBRES_ROTULO_TAM, () -> e.rotuloTam,
                v -> e.rotuloTam = v);
        ciclo("Fuente", Video.NOMBRES_FUENTE, () -> e.rotuloFuente, v -> e.rotuloFuente = v);
        ciclo("Color de la letra", Video.NOMBRES_COLOR_TEXTO, () -> e.rotuloColor,
                v -> e.rotuloColor = v);
        casilla("Poner una franja de color detrás del texto", e.rotuloFondo, m -> e.rotuloFondo = m);
        ciclo("Color de la franja", Video.NOMBRES_COLOR_FONDO, () -> e.rotuloFondoColor,
                v -> e.rotuloFondoColor = v);

        encabezado("Revisar antes de ponerlo");
        boton("Revisar cómo queda", () -> {
            txLeerTiempos(l, campos);
            txRevisar(l, estado[0], vista[0]);
        });
        estado[0] = texto("");
        estado[0].setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        vista[0] = new ImageView(this);
        vista[0].setAdjustViewBounds(true);
        vista[0].setMaxHeight(dp(280));
        vista[0].setContentDescription("Vista previa del texto sobre el video");
        contenido.addView(vista[0], new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        boton("Describir cómo queda con Gemini", () -> {
            txLeerTiempos(l, campos);
            if (e.rotulo.trim().isEmpty()) {
                estado[0].setText("Escribe primero el texto.");
                return;
            }
            conClave(() -> txDescribir(l, aqui), aqui);
        });
        texto("Al describir con Gemini se envía a Google la imagen de la vista previa, con tu clave.");

        boton("Guardar este texto", () -> {
            String falta = txLeerTiempos(l, campos);
            if (falta == null && e.rotulo.trim().isEmpty()) falta = "Escribe el texto.";
            for (int i = 0; falta == null && i < txLetreros.size(); i++) {
                FotoEnVideo.Letrero o = txLetreros.get(i);
                if (i != idx && l.iniMs < o.finMs && o.iniMs < l.finMs) {
                    falta = "Ese tramo se cruza con el del texto " + (i + 1) + ", que va " + txTramo(o)
                            + ". Elige otro tramo o cambia aquel texto.";
                }
            }
            if (falta != null) {
                estado[0].setText(falta);
                aviso(falta);
                return;
            }
            if (idx >= 0) txLetreros.set(idx, l);
            else txLetreros.add(l);
            Collections.sort(txLetreros, (a, b) -> Long.compare(a.iniMs, b.iniMs));
            regreso.run();
        });
        if (idx >= 0) {
            boton("Quitar este texto", () -> {
                txLetreros.remove(idx);
                regreso.run();
            });
        }
        boton("Cancelar", regreso);
    }

    /** Lee los tiempos escritos, si los hay. Devuelve null o lo que está mal. */
    private String txLeerTiempos(FotoEnVideo.Letrero l, EditText[] campos) {
        if (campos[0] == null) return null;
        long total = (long) (txInfo.seg * 1000);
        double a = leerTiempo(campos[0].getText().toString());
        double b = leerTiempo(campos[1].getText().toString());
        if (a < 0 || b < 0) return "No entendí los tiempos. Escríbelos como 1:05.";
        long ini = Math.round(a * 1000);
        long fin = Math.min(Math.round(b * 1000), total);
        if (fin - ini < 100) return "El final tiene que estar después del inicio.";
        l.iniMs = ini;
        l.finMs = fin;
        return null;
    }

    private void txMarcar(final FotoEnVideo.Letrero l, final Runnable regreso) {
        final Marcas m = new Marcas(txPcm, txPcm.length() / Audio.BYTES_MARCO);
        final long total = (long) (txInfo.seg * 1000);
        if (l.iniMs > 0) {
            m.ini = Math.min(m.total, l.iniMs * Audio.HZ / 1000);
            m.pos = m.ini;
        }
        if (l.finMs < total - 100) m.fin = Math.min(m.total, l.finMs * Audio.HZ / 1000);
        nuevaPantalla("Elegir el tramo del texto escuchando", regreso);
        String t = "Escucha el video. Marca dónde debe aparecer el texto y dónde debe quitarse. "
                + "Después toca Usar este tramo, al final de la pantalla.";
        texto(t);
        guia(t);
        bloqueMarcas(m);
        encabezado("Usar lo marcado");
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Usar este tramo", () -> {
            detenerEscucha();
            long ini = m.desde() * 1000 / Audio.HZ;
            long fin = m.fin < 0 || m.fin >= m.total - Audio.HZ / 10 ? total
                    : Math.min(total, m.fin * 1000 / Audio.HZ);
            if (fin - ini < 100) {
                estado.setText("El tramo es demasiado corto.");
                return;
            }
            l.iniMs = ini;
            l.finMs = fin;
            regreso.run();
        });
        boton("Cancelar", regreso);
    }

    private void txRevisar(final FotoEnVideo.Letrero l, final TextView estado, final ImageView vista) {
        if (l.estilo.rotulo.trim().isEmpty()) {
            estado.setText("Escribe primero el texto.");
            return;
        }
        final Uri video = txUri;
        final Video.Info info = txInfo;
        final FotoEnVideo.Letrero copia = l.copia();
        final int id = pantallaId;
        estado.setText("Preparando la vista previa.");
        new Thread(() -> {
            String t;
            Bitmap b = null;
            try {
                int[] tam = FotoEnVideo.tamanoVisto(info);
                t = Video.comoQuedaTextoEn(copia.estilo, tam[0], tam[1]);
                b = FotoEnVideo.vistaTexto(this, video, copia.iniMs, copia.estilo, tam[0], tam[1]);
            } catch (Throwable ex) {
                Registro.error("revisar el texto de un video", ex);
                t = "No pude preparar la vista previa. " + textoError(ex);
            }
            final String s = t;
            final Bitmap listo = b;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                estado.setText(s);
                if (listo != null) {
                    vista.setImageBitmap(listo);
                    vista.setContentDescription("Vista previa. " + s);
                }
            });
        }).start();
    }

    private void txDescribir(final FotoEnVideo.Letrero l, final Runnable volverAqui) {
        final Uri video = txUri;
        final Video.Info info = txInfo;
        final FotoEnVideo.Letrero copia = l.copia();
        final String clave = claveGemini();
        final int idioma = prefs.getInt("desc_idioma", 0);
        final File jpg = cache("texto_vista.jpg");
        final String[] resultado = new String[1];
        trabajar("Describiendo cómo queda",
                "Estoy enviando la vista previa a Gemini. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        int[] tam = FotoEnVideo.tamanoVisto(info);
                        Bitmap b = FotoEnVideo.vistaTexto(this, video, copia.iniMs, copia.estilo,
                                tam[0], tam[1]);
                        try (FileOutputStream os = new FileOutputStream(jpg)) {
                            b.compress(Bitmap.CompressFormat.JPEG, 90, os);
                        }
                        b.recycle();
                        String[] modelos = Gemini.orden(clave, true);
                        resultado[0] = Gemini.describirYConversar(this, Uri.fromFile(jpg), clave,
                                modelos, 1, idioma, new JSONArray(), c);
                        p.porcentaje(100);
                    } finally {
                        jpg.delete();
                    }
                },
                () -> {
                    nuevaPantalla("Así queda el texto en el video", volverAqui);
                    TextView t = texto(resultado[0]);
                    boton("Volver al texto", volverAqui);
                    enfocarVista(t);
                }, volverAqui);
    }

    private void txBloqueGuardar(final Runnable volverAqui) {
        if (txLetreros.isEmpty()) {
            texto("Agrega al menos un texto para poder guardar el video.");
            return;
        }
        texto("Para escribir sobre la imagen hay que volver a comprimir el video completo: un video "
                + "largo puede llevar varios minutos. El sonido se conserva y tu video original no "
                + "se cambia.");
        final EditText nombre = campoNombre("Nombre del video", txNombreSalida);
        boton("Guardar el video con el texto", () -> {
            txNombreSalida = nombre.getText().toString();
            txExportar(volverAqui);
        });
    }

    private void txExportar(final Runnable volverAqui) {
        final Uri video = txUri;
        final Video.Info info = txInfo;
        final File pcm = txPcm;
        final List<FotoEnVideo.Letrero> letreros = new ArrayList<>();
        for (FotoEnVideo.Letrero l : txLetreros) letreros.add(l.copia());
        final String nombre = nombreArchivo(txNombreSalida, "Video con texto") + ".mp4";
        final File imagen = cache("tx_imagen.mp4");
        final File m4a = cache("tx_audio.m4a");
        final File salida = cache("tx_salida.mp4");
        final Uri[] resultado = new Uri[1];
        trabajar("Poniendo el texto en el video",
                "Estoy escribiendo el texto sobre la imagen. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        FotoEnVideo.ponerTextos(this, video, info, letreros, imagen,
                                escalar(p, 0, 85), c);
                        File nuevo = sonidoParaCompartir(video, info, pcm, m4a,
                                escalar(p, 85, 93), c);
                        FotoEnVideo.ponerSonido(this, imagen, video, nuevo, false, info.giro,
                                info.seg, salida, c);
                        resultado[0] = Audio.guardar(this, salida, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        imagen.delete();
                        m4a.delete();
                        salida.delete();
                    }
                },
                () -> videoGuardado(resultado[0], nombre, "", "Cambiar los textos de este video",
                        () -> empezar(this::txPasoTextos, this::txManual)),
                volverAqui);
    }

    private void txInicio() {
        nuevaPantalla("Poner texto sobre un video", this::mostrarMenu);
        String t = "Vamos a escribir sobre un video que ya está terminado: títulos, nombres o frases, "
                + "cada uno en su tramo. Te guiaré en tres pasos: elegir el video, poner los textos "
                + "marcando escuchando cuándo se ven, y guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::txPasoVideo);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void txPasoVideo() {
        nuevaPantalla("Paso 1: el video para el texto", this::txInicio);
        guia("Elige el video.");
        txBloqueVideo(this::txPasoVideo);
        if (txUri != null) boton("Siguiente: poner los textos", this::txPasoTextos);
        boton("Atrás", this::txInicio);
    }

    private void txPasoTextos() {
        nuevaPantalla("Paso 2: los textos", this::txPasoVideo);
        guia("Agrega un texto y elige cuándo se ve.");
        txBloqueLista(this::txPasoTextos);
        if (!txLetreros.isEmpty()) boton("Siguiente: guardar", this::txPasoGuardar);
        boton("Atrás", this::txPasoVideo);
    }

    private void txPasoGuardar() {
        nuevaPantalla("Paso 3: guardar el video con texto", this::txPasoTextos);
        guia("Último paso. Escribe el nombre y guarda el video.");
        txBloqueGuardar(this::txPasoGuardar);
        boton("Atrás", this::txPasoTextos);
    }

    private void txManual() {
        nuevaPantalla("Texto sobre un video, modo manual", this::mostrarMenu);
        encabezado("Video");
        txBloqueVideo(this::txManual);
        if (txUri != null) {
            encabezado("Textos");
            txBloqueLista(this::txManual);
            encabezado("Guardar");
            txBloqueGuardar(this::txManual);
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // AMPLIFICADOR DE VOLUMEN DE UN AUDIO Y DE UN VIDEO (versión 1.6, sugerencia de Ángel Castillo)
    // =====================================================================

    private static final int PEDIDO_AMPLIFICAR = 19;
    private static final double[] AM_PRESETS_DB = {3, 6, 10, 15};
    private static final String[] AM_PRESETS_TXT = {"un poco más fuerte", "más fuerte, el doble",
        "mucho más fuerte", "muchísimo más fuerte"};

    /** Lo que se eligió para cambiar el volumen. El audio y el video usan cada uno el suyo. */
    private static final class AmAjuste {
        double ganancia = Volumen.deDb(6);
        boolean limitador = true;
        String desde = "";
        Volumen.Medida medida;
        EditText campo;
        TextView estado;
    }

    private final AmAjuste amA = new AmAjuste(); // el del audio
    private final AmAjuste amV = new AmAjuste(); // el del video

    /** Un nivel en decibelios dicho con palabras, para que el lector de pantalla lo lea bien. */
    private static String amNivel(double db) {
        return (db < -0.05 ? "menos " : "") + Volumen.num(Math.abs(db), 1);
    }

    private static String amNiveles(Volumen.Medida m, String que) {
        if (m == null) return "";
        if (!m.hayAudio) return "No encontré sonido en este " + que + ": está en silencio.";
        String t = "Lo más fuerte de este " + que + " llega a " + amNivel(m.picoDb)
                + " decibelios; el máximo posible es 0.";
        if (m.hayNivel) {
            t += " Lo que suena normalmente ronda " + amNivel(m.nivelDb) + " decibelios.";
        }
        return t;
    }

    private static String amTextoCampo(double ganancia) {
        return Volumen.num(Volumen.aDb(ganancia), 1) + " dB";
    }

    private static String amResumen(AmAjuste e) {
        double db = Volumen.aDb(e.ganancia);
        StringBuilder t = new StringBuilder("Cambio: " + Volumen.describir(e.ganancia) + ".");
        Volumen.Medida m = e.medida;
        if (m != null && m.hayAudio) {
            double nuevo = m.picoDb + db;
            if (e.limitador) {
                if (nuevo > -1.0) {
                    t.append(" Sus partes más fuertes pasarían del máximo, así que el limitador las "
                            + "frenará para que no se distorsionen.");
                } else {
                    t.append(" Ninguna parte llegaría al máximo, así que el limitador no tendrá que "
                            + "frenar nada.");
                }
            } else if (nuevo > 0.0) {
                t.append(" Atención: sin el limitador, las partes más fuertes se recortarán y se "
                        + "oirán distorsionadas. Conviene activarlo.");
            } else {
                t.append(" Ninguna parte pasaría del máximo, así que no se distorsionará.");
            }
        }
        if (db > 12.0) t.append(" Con tanta subida también sube mucho el ruido de fondo.");
        return t.toString();
    }

    /** Lo que dice el aviso final sobre lo que hizo el limitador, o sobre lo que se recortó. */
    private static String amInforme(Volumen.Estadistica s, boolean limitador) {
        if (s == null) return "";
        if (limitador) {
            if (s.marcosFrenados == 0) return " El limitador no tuvo que frenar nada.";
            return " El limitador frenó las partes más fuertes, hasta " + Volumen.num(s.bajadaMaxDb, 1)
                    + " decibelios, en " + Volumen.num(s.porcentajeFrenado(), 1)
                    + " por ciento del sonido.";
        }
        if (s.recortadas == 0) return " No se recortó nada.";
        return " Atención: se recortaron " + s.recortadas + " muestras del sonido y pueden oírse "
                + "distorsionadas. Prueba con el limitador activado o con menos subida.";
    }

    /** Lee lo escrito en el cuadro y lo deja en el ajuste. Devuelve false si no se entiende. */
    private boolean amLeer(AmAjuste e) {
        if (e.campo == null || e.estado == null) return true;
        double f = Volumen.leerGanancia(e.campo.getText().toString());
        if (f < 0) {
            e.estado.setText("No entendí cuánto cambiar. Escribe, por ejemplo, 2 para el doble, "
                    + "150% o 6 dB.");
            return false;
        }
        double db = Volumen.aDb(f);
        if (db < Volumen.DB_MIN - 0.01 || db > Volumen.DB_MAX + 0.01) {
            e.estado.setText("El cambio tiene que estar entre menos 20 y más 30 decibelios. Escribiste "
                    + Volumen.describir(f) + ".");
            return false;
        }
        e.ganancia = Math.max(Volumen.GAN_MIN, Math.min(Volumen.GAN_MAX, f));
        e.estado.setText(amResumen(e));
        return true;
    }

    /** Cuánto subir el volumen y si se usa el limitador. Sirve para el audio y para el video. */
    private void amBloqueCambio(final AmAjuste e, final String que) {
        texto(amNiveles(e.medida, que));
        texto("Escribe cuánto quieres cambiar el volumen: 2 es el doble, 150% es una vez y media, "
                + "6 dB es seis decibelios más. Con un menos delante baja el volumen. Va de menos 20 "
                + "a más 30 decibelios.");
        final EditText campo = campoNombre("Cuánto cambiar (por ejemplo 2, 150% o 6 dB)",
                amTextoCampo(e.ganancia));
        final TextView estado = texto(amResumen(e));
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        e.campo = campo;
        e.estado = estado;
        for (int k = 0; k < AM_PRESETS_DB.length; k++) {
            final double db = AM_PRESETS_DB[k];
            boton("Poner " + AM_PRESETS_TXT[k] + ": más " + Volumen.num(db, 0) + " decibelios", () -> {
                e.ganancia = Volumen.deDb(db);
                campo.setText(amTextoCampo(e.ganancia));
                estado.setText(amResumen(e));
            });
        }
        if (e.medida != null && e.medida.hayNivel) {
            boton("Subir automáticamente a un volumen cómodo", () -> {
                double auto = Volumen.subidaAutomaticaDb(e.medida);
                if (auto < 0.5) {
                    estado.setText("Este " + que + " ya suena fuerte, así que no hace falta subirlo "
                            + "más. Si quieres, escribe un cambio a mano.");
                    return;
                }
                e.ganancia = Volumen.deDb(auto);
                campo.setText(amTextoCampo(e.ganancia));
                estado.setText("Subida automática. " + amResumen(e));
            });
        }
        boton("Usar el cambio escrito", () -> amLeer(e));
        ciclo("Limitador", new String[] {
            "Activado: frena las partes más fuertes para que no se distorsionen. Recomendado",
            "Desactivado: lo que pase del máximo se recorta y puede sonar distorsionado"},
                () -> e.limitador ? 0 : 1, v -> {
                    e.limitador = v == 0;
                    estado.setText(amResumen(e));
                });
    }

    /** Escuchar unos segundos con el nuevo volumen, o los mismos segundos originales. */
    private void amBloqueVista(final AmAjuste e, final File pcm) {
        final long marcos = pcm.length() / Audio.BYTES_MARCO;
        texto("Antes de guardar, escucha 20 segundos con el nuevo volumen. Baja el volumen de tu "
                + "teléfono o de tus audífonos antes de escuchar: lo amplificado puede sonar mucho más "
                + "fuerte de lo que esperas. Puedes elegir desde qué minuto escuchar.");
        final EditText desde = campoNombre("Escuchar desde (minutos:segundos, vacío para el "
                + "principio)", e.desde);
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar 20 segundos con el nuevo volumen", () -> {
            if (!amLeer(e)) {
                estado.setText(e.estado.getText());
                return;
            }
            e.desde = desde.getText().toString();
            amEscuchar(e, pcm, marcos, estado, true);
        });
        boton("Escuchar esos 20 segundos originales", () -> {
            e.desde = desde.getText().toString();
            amEscuchar(e, pcm, marcos, estado, false);
        });
    }

    private void amEscuchar(final AmAjuste e, final File pcm, final long marcos,
            final TextView estado, final boolean conCambio) {
        double seg = e.desde.trim().isEmpty() ? 0 : leerTiempo(e.desde);
        if (seg < 0) {
            estado.setText("No entendí el tiempo " + e.desde.trim() + ". Escríbelo como minutos y "
                    + "segundos, por ejemplo 1:05.");
            return;
        }
        final long desdeMarco = Math.round(seg * Audio.HZ);
        if (desdeMarco >= marcos) {
            estado.setText("Dura " + duracion(marcos) + ", así que no puedo escuchar desde "
                    + e.desde.trim() + ".");
            return;
        }
        detenerVista();
        if (tts != null) tts.stop();
        final int id = pantallaId;
        final double g = e.ganancia;
        final boolean lim = e.limitador;
        estado.setText("Preparando la vista previa.");
        new Thread(() -> {
            short[] datos = null;
            String error = null;
            try {
                datos = conCambio ? Volumen.vistaPrevia(pcm, g, lim, desdeMarco, 20)
                        : Audio.tramo(pcm, desdeMarco, 20);
            } catch (Throwable ex) {
                error = textoError(ex);
            }
            final short[] d = datos;
            final String falla = error;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                if (falla != null) {
                    estado.setText(falla);
                    return;
                }
                estado.setText(conCambio ? "Escuchando con el nuevo volumen." : "Escuchando el original.");
                reproducir(d, () -> {
                    if (id != pantallaId) return;
                    estado.setText("Terminó la vista previa.");
                    guia("Terminó la vista previa. Dime cómo se oyó.");
                });
            });
        }).start();
    }

    // ---------- Amplificar un audio ----------

    private String amNombre;
    private File amPcm;
    private long amMarcos;
    private int amFormato = 0;
    private String amNombreSalida = "Audio con otro volumen";

    private void amCargar(final Uri u, final String nombre, final Runnable alTerminar,
            final Runnable atras) {
        final File pcm = cache("volumen.pcm");
        prepararAudio(u, nombre, pcm, marcos -> {
            final Volumen.Medida[] med = new Volumen.Medida[1];
            trabajar("Midiendo el volumen",
                    "Estoy midiendo qué tan fuerte suena " + nombre + ". Mantén la aplicación abierta.",
                    (p, c) -> med[0] = Volumen.medir(pcm, p, c),
                    () -> {
                        amNombre = nombre;
                        amPcm = pcm;
                        amMarcos = marcos;
                        amA.medida = med[0];
                        amA.desde = "";
                        String base = sinExtension(nombre);
                        amNombreSalida = base.isEmpty() ? "Audio con otro volumen"
                                : base + " con otro volumen";
                        alTerminar.run();
                    }, atras);
        }, atras);
    }

    private void amBloqueAudio(final Runnable refrescar) {
        boolean hay = amPcm != null;
        texto(hay ? "Audio: " + amNombre + ". Dura " + duracion(amMarcos) + "."
                : "Todavía no elegiste el audio.");
        boton(hay ? "Cambiar el audio" : "Elegir el audio", () ->
                elegirArchivo(PEDIDO_AMPLIFICAR, "audio/*", false, uris ->
                        amCargar(uris.get(0), nombreDe(uris.get(0)), refrescar, refrescar)));
    }

    private void amBloqueGuardar(final Runnable volverAqui) {
        texto(amResumen(amA));
        texto("Se guarda una copia nueva, con otro nombre: tu audio original no se cambia.");
        final EditText nombre = campoNombre("Nombre del archivo", amNombreSalida);
        ciclo("Formato", Mp3.FORMATOS, () -> amFormato, v -> amFormato = v);
        boton("Guardar una copia con el nuevo volumen", () -> {
            if (!amLeer(amA)) {
                aviso(amA.estado.getText().toString());
                return;
            }
            if (amA.medida != null && !amA.medida.hayAudio) {
                aviso("Este audio está en silencio: no hay nada que subir de volumen.");
                return;
            }
            if (Math.abs(Volumen.aDb(amA.ganancia)) < 0.05) {
                aviso("Con ese cambio el volumen queda igual. Elige otro.");
                return;
            }
            amNombreSalida = nombre.getText().toString();
            amExportar(volverAqui);
        });
    }

    private void amExportar(final Runnable volverAqui) {
        final boolean mp3 = amFormato == 2;
        // Para MP3 primero se hace un WAV de trabajo y después se comprime.
        final boolean wav = amFormato == 1 || mp3;
        final String nombre = nombreArchivo(amNombreSalida, "Audio con otro volumen")
                + Mp3.extension(amFormato);
        final String mime = Mp3.mime(amFormato);
        final File pcm = amPcm;
        final double g = amA.ganancia;
        final boolean lim = amA.limitador;
        final File tmpPcm = cache("vol_salida.pcm");
        final File tmp = cache(wav ? "vol_salida.wav" : "vol_salida.m4a");
        final Uri[] resultado = new Uri[1];
        final Volumen.Estadistica[] est = new Volumen.Estadistica[1];
        trabajar("Cambiando el volumen",
                "Estoy cambiando el volumen de tu audio y guardando una copia. Puede tardar un poco "
                        + "si es largo. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        tmpPcm.delete();
                        tmp.delete();
                        est[0] = Volumen.aArchivo(pcm, tmpPcm, g, lim, escalar(p, 0, 70), c);
                        if (wav) Audio.pcmAWav(tmpPcm, tmp, escalar(p, 70, 95), c);
                        else Audio.pcmAM4a(tmpPcm, tmp, escalar(p, 70, 95), c);
                        resultado[0] = guardarAudio(tmp, nombre, mime, mp3, c);
                    } finally {
                        tmpPcm.delete();
                        tmp.delete();
                    }
                },
                () -> amResultado(resultado[0], nombre, mime, amInforme(est[0], lim)), volverAqui);
    }

    private void amResultado(final Uri uri, String nombre, final String mime, String informe) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        ultimaMezclaUri = uri;
        ultimaMezclaNombre = guardado;
        nuevaPantalla("Audio guardado", this::mostrarMenu);
        String t = "Tu audio se guardó como una copia nueva en la carpeta Música, dentro de la carpeta "
                + Audio.CARPETA + ", con el nombre " + guardado + "." + informe;
        texto(t);
        guia("Listo. " + t);
        boton("Reproducir el audio", () -> abrirArchivo(uri, mime));
        boton("Compartir el audio", () -> compartir(uri, mime));
        botonEliminar(uri, false);
        boton("Crear un video con este audio", () -> vdUsarAudioExistente(uri, guardado));
        boton("Probar otro volumen con el mismo audio", () ->
                empezar(this::amPasoVolumen, this::amManual));
        boton("Volver al menú", this::mostrarMenu);
    }

    // ----- Nivelar el volumen de una carpeta de audios (versión 2.16) -----

    private static final double[] LV_DESTINOS = {-16, -20, -13};
    private static final double[] LV_CAMBIOS = {-6, -3, 3, 6, 9, 12};
    private final ArrayList<Uri> lvAudios = new ArrayList<>();
    private String lvCarpeta = "";
    private int lvModo = 0;
    private int lvDestino = 0;
    private int lvCambio = 3;
    private int lvFormato = 0;

    private void lvPantalla() {
        nuevaPantalla("Nivelar una carpeta de audios", this::mostrarMenu);
        String t = "Cambia el volumen de todos los audios de una carpeta de una sola vez. Se guardan "
                + "copias nuevas en la carpeta Música: tus audios originales no se cambian.";
        texto(t);
        guia(t);
        texto(lvAudios.isEmpty() ? "Todavía no elegiste la carpeta."
                : "Carpeta " + lvCarpeta + ": " + lvAudios.size()
                        + (lvAudios.size() == 1 ? " audio." : " audios."));
        boton(lvAudios.isEmpty() ? "Elegir la carpeta" : "Cambiar la carpeta", this::lvElegir);
        if (!lvAudios.isEmpty()) {
            ciclo("Qué hacer", new String[] {"que todos suenen parejos",
                "subir o bajar todos la misma cantidad"}, () -> lvModo, v -> {
                    lvModo = v;
                    lvPantalla();
                });
            if (lvModo == 0) {
                ciclo("Volumen final", new String[] {"cómodo", "más suave", "más fuerte"},
                        () -> lvDestino, v -> lvDestino = v);
                texto("Se iguala el nivel promedio de cada audio. El limitador frena los golpes "
                        + "fuertes, así que alguno puede quedar un poco distinto.");
            } else {
                ciclo("Cambio", new String[] {"bajar 6 decibelios", "bajar 3 decibelios",
                    "subir 3 decibelios", "subir 6 decibelios", "subir 9 decibelios",
                    "subir 12 decibelios"}, () -> lvCambio, v -> lvCambio = v);
            }
            ciclo("Formato", Mp3.FORMATOS, () -> lvFormato, v -> lvFormato = v);
            boton("Guardar las copias", this::lvGuardar);
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    private void lvElegir() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        pedidoActual = PEDIDO_CARPETA;
        alSeleccionar = arboles -> {
            final Carpeta.Resultado[] r = new Carpeta.Resultado[1];
            trabajar("Leyendo la carpeta", "Estoy buscando los audios de la carpeta.",
                    (p, c) -> r[0] = Carpeta.leerAudios(this, arboles.get(0)),
                    () -> {
                        lvAudios.clear();
                        lvAudios.addAll(r[0].archivos);
                        lvCarpeta = r[0].nombre;
                        lvPantalla();
                        if (lvAudios.isEmpty()) aviso("No encontré audios en esa carpeta.");
                        else if (r[0].recortado) {
                            aviso("La carpeta tiene " + r[0].total + " audios; se toman los primeros "
                                    + Carpeta.MAX_AUDIOS + ".");
                        }
                    }, this::lvPantalla);
        };
        try {
            startActivityForResult(i, PEDIDO_CARPETA);
        } catch (ActivityNotFoundException e) {
            alSeleccionar = null;
            aviso("No encontré un selector de carpetas en el teléfono.");
        }
    }

    private void lvGuardar() {
        final List<Uri> lista = new ArrayList<>(lvAudios);
        final int modo = lvModo;
        final double destino = LV_DESTINOS[lvDestino];
        final double cambio = LV_CAMBIOS[lvCambio];
        final int formato = lvFormato;
        final StringBuilder informe = new StringBuilder();
        final int[] hechos = {0};
        trabajar("Nivelando el volumen",
                "Estoy procesando los audios uno por uno. Con muchos audios puede tardar varios "
                        + "minutos. Mantén la aplicación abierta.",
                (p, c) -> {
                    final File pcm = cache("lv_entrada.pcm");
                    final File salida = cache("lv_salida.pcm");
                    final boolean mp3 = formato == 2;
                    final File tmp = cache(formato == 0 ? "lv_salida.m4a" : "lv_salida.wav");
                    final int n = lista.size();
                    for (int i = 0; i < n; i++) {
                        final int ini = i * 100 / n;
                        final int fin = (i + 1) * 100 / n;
                        String nombre = nombreDe(lista.get(i));
                        try {
                            pcm.delete();
                            salida.delete();
                            tmp.delete();
                            Audio.decodificar(this, lista.get(i), pcm,
                                    v -> p.porcentaje(ini + v * (fin - ini) / 300), c);
                            Volumen.Medida m = Volumen.medir(pcm, null, c);
                            if (!m.hayAudio || (modo == 0 && !m.hayNivel)) {
                                informe.append(nombre).append(": está en silencio, no se copió.\n");
                                continue;
                            }
                            double db = modo == 0 ? destino - m.nivelDb : cambio;
                            db = Math.max(Volumen.DB_MIN, Math.min(Volumen.DB_MAX, db));
                            Volumen.aArchivo(pcm, salida, Volumen.deDb(db), true, null, c);
                            if (formato == 0) Audio.pcmAM4a(salida, tmp, null, c);
                            else Audio.pcmAWav(salida, tmp, null, c);
                            String copia = nombreArchivo(sinExtension(nombre) + " nivelado",
                                    "Audio nivelado") + Mp3.extension(formato);
                            guardarAudio(tmp, copia, Mp3.mime(formato), mp3, c);
                            hechos[0]++;
                            informe.append(nombre).append(Math.abs(db) < 0.5 ? ": casi sin cambio."
                                    : (db > 0 ? ": subió " : ": bajó ")
                                            + Volumen.num(Math.abs(db), 1) + " decibelios.")
                                    .append("\n");
                        } catch (Audio.Cancelacion e) {
                            throw e;
                        } catch (Exception e) {
                            Registro.error("nivelar un audio", e);
                            informe.append(nombre).append(": no se pudo. ").append(textoError(e))
                                    .append("\n");
                        } finally {
                            pcm.delete();
                            salida.delete();
                            tmp.delete();
                            p.porcentaje(fin);
                        }
                    }
                },
                () -> {
                    nuevaPantalla("Carpeta nivelada", this::mostrarMenu);
                    String t = "Guardé " + hechos[0] + " de " + lista.size() + " audios en la carpeta "
                            + "Música, dentro de la carpeta " + Audio.CARPETA + ".";
                    texto(t);
                    guia("Listo. " + t);
                    texto(informe.toString().trim());
                    boton("Nivelar otra carpeta", this::lvPantalla);
                    boton("Volver al menú", this::mostrarMenu);
                }, this::lvPantalla);
    }

    private void amInicio() {
        nuevaPantalla("Subir el volumen de un audio", this::mostrarMenu);
        String t = "Vamos a subir el volumen de un audio, por ejemplo una grabación que se oye muy "
                + "bajito. Tú eliges cuánto. Con el limitador activado, las partes más fuertes se "
                + "frenan para que no se distorsionen. Antes de guardar escuchas unos segundos, y "
                + "siempre se guarda una copia nueva: tu audio original no se cambia. Te guiaré en "
                + "tres pasos: el audio, el volumen con una vista previa, y guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::amPasoAudio);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void amPasoAudio() {
        nuevaPantalla("Paso 1: el audio", this::amInicio);
        String t = "Elige el audio al que quieres subirle el volumen. Puede ser MP3, M4A, WAV u otros "
                + "formatos, o el sonido de un video.";
        texto(t);
        guia(t);
        amBloqueAudio(this::amPasoAudio);
        if (amPcm != null) boton("Siguiente: elegir el volumen", this::amPasoVolumen);
        boton("Atrás", this::amInicio);
    }

    private void amPasoVolumen() {
        nuevaPantalla("Paso 2: el volumen", this::amPasoAudio);
        String t = "Elige cuánto subir el volumen y escucha unos segundos para comprobar cómo suena. "
                + "Puedes cambiarlo las veces que quieras.";
        texto(t);
        guia(t);
        amBloqueCambio(amA, "audio");
        amBloqueVista(amA, amPcm);
        boton("Se oye bien, continuar", () -> {
            if (amLeer(amA)) amPasoGuardar();
        });
        boton("Atrás", this::amPasoAudio);
    }

    private void amPasoGuardar() {
        nuevaPantalla("Paso 3: guardar", this::amPasoVolumen);
        String t = "Último paso. Elige el nombre y el formato, y guarda una copia con el nuevo volumen.";
        texto(t);
        guia(t);
        amA.campo = null;
        amA.estado = null;
        amBloqueGuardar(this::amPasoGuardar);
        boton("Atrás", this::amPasoVolumen);
    }

    private void amManual() {
        nuevaPantalla("Subir el volumen de un audio, modo manual", this::mostrarMenu);
        texto("En modo manual tienes todas las opciones en esta pantalla, sin pasos guiados.");
        encabezado("Audio");
        amBloqueAudio(this::amManual);
        if (amPcm == null) {
            texto("Cuando elijas el audio, aparecerán los demás ajustes.");
            boton("Volver al menú", this::mostrarMenu);
            return;
        }
        encabezado("Volumen");
        amBloqueCambio(amA, "audio");
        encabezado("Vista previa");
        amBloqueVista(amA, amPcm);
        encabezado("Guardar");
        amBloqueGuardar(this::amManual);
        boton("Volver al menú", this::mostrarMenu);
    }

    // ---------- Amplificar un video, sin volver a comprimir la imagen ----------

    private Uri voUri;
    private String voNombre;
    private Video.Info voInfo;
    private File voPcm;
    private String voNombreSalida = "Video con otro volumen";

    private void voCargar(final Uri u, final String nombre, final Video.Info info,
            final Runnable alTerminar, final Runnable atras) {
        if (!info.audio) {
            aviso("Este video no tiene sonido, así que no hay nada que subir de volumen.");
            atras.run();
            return;
        }
        final File pcm = cache("volumen_video.pcm");
        leerSonido(u, info, pcm, () -> {
            final Volumen.Medida[] med = new Volumen.Medida[1];
            trabajar("Midiendo el volumen",
                    "Estoy midiendo qué tan fuerte suena el video. Mantén la aplicación abierta.",
                    (p, c) -> med[0] = Volumen.medir(pcm, p, c),
                    () -> {
                        voUri = u;
                        voNombre = nombre;
                        voInfo = info;
                        voPcm = pcm;
                        amV.medida = med[0];
                        amV.desde = "";
                        String base = sinExtension(nombre);
                        voNombreSalida = base.isEmpty() ? "Video con otro volumen"
                                : base + " con otro volumen";
                        alTerminar.run();
                    }, atras);
        }, atras);
    }

    private void voBloqueVideo(final Runnable refrescar) {
        texto(voUri == null ? "Todavía no elegiste el video." : textoVideo(voNombre, voInfo));
        boton(voUri == null ? "Elegir el video" : "Cambiar el video", () ->
                elegirVideo((u, i) -> voCargar(u, nombreDe(u), i, refrescar, refrescar), refrescar));
    }

    private void voBloqueGuardar(final Runnable volverAqui) {
        texto(amResumen(amV));
        texto("Se guarda una copia nueva del video: el original no se cambia. La imagen no se vuelve "
                + "a comprimir, así que conserva su calidad, y solo se cambia el sonido.");
        final EditText nombre = campoNombre("Nombre del video", voNombreSalida);
        boton("Guardar una copia del video con el nuevo volumen", () -> {
            if (!amLeer(amV)) {
                aviso(amV.estado.getText().toString());
                return;
            }
            if (amV.medida != null && !amV.medida.hayAudio) {
                aviso("El sonido de este video está en silencio: no hay nada que subir de volumen.");
                return;
            }
            if (Math.abs(Volumen.aDb(amV.ganancia)) < 0.05) {
                aviso("Con ese cambio el volumen queda igual. Elige otro.");
                return;
            }
            voNombreSalida = nombre.getText().toString();
            voExportar(volverAqui);
        });
    }

    private void voExportar(final Runnable volverAqui) {
        final Uri video = voUri;
        final File pcm = voPcm;
        final int giro = voInfo.giro;
        final double g = amV.ganancia;
        final boolean lim = amV.limitador;
        final String nombre = nombreArchivo(voNombreSalida, "Video con otro volumen") + ".mp4";
        final File tmp = cache("vo_salida.mp4");
        final File tmpPcm = cache("vo_audio.pcm");
        final File m4a = cache("vo_audio.m4a");
        final Uri[] resultado = new Uri[1];
        final Volumen.Estadistica[] est = new Volumen.Estadistica[1];
        trabajar("Cambiando el volumen del video",
                "Estoy cambiando el volumen y guardando una copia del video. La imagen no se vuelve a "
                        + "comprimir. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        tmpPcm.delete();
                        m4a.delete();
                        tmp.delete();
                        est[0] = Volumen.aArchivo(pcm, tmpPcm, g, lim, escalar(p, 0, 40), c);
                        Audio.pcmAM4a(tmpPcm, m4a, escalar(p, 40, 60), c);
                        tmpPcm.delete();
                        VideoEdicion.copiar(this, video, m4a, false, giro, 0, Long.MAX_VALUE, 1.0,
                                tmp, escalar(p, 60, 95), c);
                        resultado[0] = Audio.guardar(this, tmp, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        tmp.delete();
                        tmpPcm.delete();
                        m4a.delete();
                    }
                },
                () -> videoGuardado(resultado[0], nombre,
                        " La imagen no se volvió a comprimir, así que conserva su calidad."
                                + amInforme(est[0], lim),
                        "Probar otro volumen con el mismo video",
                        () -> empezar(this::voPasoVolumen, this::voManual)),
                volverAqui);
    }

    private void voInicio() {
        nuevaPantalla("Subir el volumen de un video", this::mostrarMenu);
        String t = "Vamos a subir el volumen de un video, por ejemplo uno que se oye muy bajito. Tú "
                + "eliges cuánto. Con el limitador activado, las partes más fuertes se frenan para "
                + "que no se distorsionen. La imagen no se vuelve a comprimir, y se guarda una copia "
                + "nueva: tu video original no se cambia. Te guiaré en tres pasos: el video, el "
                + "volumen con una vista previa, y guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::voPasoVideo);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void voPasoVideo() {
        nuevaPantalla("Paso 1: el video para el volumen", this::voInicio);
        guia("Elige el video al que quieres subirle el volumen.");
        voBloqueVideo(this::voPasoVideo);
        if (voUri != null) boton("Siguiente: elegir el volumen", this::voPasoVolumen);
        boton("Atrás", this::voInicio);
    }

    private void voPasoVolumen() {
        nuevaPantalla("Paso 2: el volumen del video", this::voPasoVideo);
        guia("Elige cuánto subir el volumen y escucha unos segundos para comprobar cómo suena.");
        amBloqueCambio(amV, "video");
        amBloqueVista(amV, voPcm);
        boton("Se oye bien, continuar", () -> {
            if (amLeer(amV)) voPasoGuardar();
        });
        boton("Atrás", this::voPasoVideo);
    }

    private void voPasoGuardar() {
        nuevaPantalla("Paso 3: guardar el video", this::voPasoVolumen);
        guia("Último paso. Escribe el nombre y guarda una copia del video con el nuevo volumen.");
        amV.campo = null;
        amV.estado = null;
        voBloqueGuardar(this::voPasoGuardar);
        boton("Atrás", this::voPasoVolumen);
    }

    private void voManual() {
        nuevaPantalla("Subir el volumen de un video, modo manual", this::mostrarMenu);
        encabezado("Video");
        voBloqueVideo(this::voManual);
        if (voUri != null) {
            encabezado("Volumen");
            amBloqueCambio(amV, "video");
            encabezado("Vista previa");
            amBloqueVista(amV, voPcm);
            encabezado("Guardar");
            voBloqueGuardar(this::voManual);
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // CAMBIAR EL TONO DE UN AUDIO Y DEL SONIDO DE UN VIDEO (versión 1.8, sugerencia de Daniela, de Colombia)
    // =====================================================================

    private static final int PEDIDO_TONO = 20;

    /** Lo que se eligió para cambiar el tono. El audio y el video usan cada uno el suyo. */
    private static final class TnAjuste {
        double semitonos = CambioTono.INICIAL;
        String desde = "";
        EditText campo;
        TextView estado;
    }

    private final TnAjuste tnA = new TnAjuste(); // el del audio
    private final TnAjuste tnV = new TnAjuste(); // el del video

    /** Lee lo escrito en el cuadro y lo deja en el ajuste. Devuelve false si no se entiende. */
    private boolean tnLeer(TnAjuste e) {
        if (e.campo == null || e.estado == null) return true;
        double v = CambioTono.leer(e.campo.getText().toString());
        if (Double.isNaN(v)) {
            e.estado.setText("No entendí cuánto cambiar el tono. Escribe, por ejemplo, +2 para dos "
                    + "semitonos más agudo, -3 para tres más grave, o una octava.");
            return false;
        }
        if (!CambioTono.cabe(v)) {
            e.estado.setText("El cambio tiene que estar entre menos 12 y más 12 semitonos. "
                    + "Escribiste " + CambioTono.num(v) + ".");
            return false;
        }
        e.semitonos = Math.max(Edicion.TONO_MIN, Math.min(Edicion.TONO_MAX, v));
        e.estado.setText(CambioTono.describir(e.semitonos));
        return true;
    }

    /** Cuánto cambiar el tono. Sirve para el audio y para el video. */
    private void tnBloqueCambio(final TnAjuste e, final String que) {
        texto("Cambiar el tono es hacer que el " + que + " suene más agudo o más grave sin cambiar "
                + "su velocidad ni su duración. Se mide en semitonos, como las teclas de un piano: "
                + "con un número positivo el tono sube, con uno negativo baja, y 12 es una octava. "
                + "Va de menos 12 a más 12.");
        final EditText campo = campoNombre("Cuánto cambiar el tono (por ejemplo +2, -3 o una octava)",
                CambioTono.campo(e.semitonos));
        final TextView estado = texto(CambioTono.describir(e.semitonos));
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        e.campo = campo;
        e.estado = estado;
        for (int k = 0; k < CambioTono.VALORES_ATAJOS.length; k++) {
            final double v = CambioTono.VALORES_ATAJOS[k];
            boton("Poner: " + CambioTono.NOMBRES_ATAJOS[k], () -> {
                e.semitonos = v;
                campo.setText(CambioTono.campo(v));
                estado.setText(CambioTono.describir(v));
            });
        }
        boton("Subir medio semitono", () -> tnPaso(e, campo, estado, 0.5));
        boton("Bajar medio semitono", () -> tnPaso(e, campo, estado, -0.5));
        boton("Usar el cambio escrito", () -> tnLeer(e));
    }

    private void tnPaso(TnAjuste e, EditText campo, TextView estado, double delta) {
        if (!tnLeer(e)) return;
        double nuevo = e.semitonos + delta;
        if (!CambioTono.cabe(nuevo)) {
            estado.setText("Ya llegaste al límite: el tono va de menos 12 a más 12 semitonos.");
            return;
        }
        e.semitonos = nuevo;
        campo.setText(CambioTono.campo(nuevo));
        estado.setText(CambioTono.describir(nuevo));
    }

    /** Escuchar unos segundos con el nuevo tono, o los mismos segundos originales. */
    private void tnBloqueVista(final TnAjuste e, final File pcm) {
        final long marcos = pcm.length() / Audio.BYTES_MARCO;
        texto("Antes de guardar, escucha 20 segundos con el nuevo tono y esos mismos 20 segundos "
                + "originales para comparar. Puedes elegir desde qué minuto escuchar.");
        final EditText desde = campoNombre("Escuchar desde (minutos:segundos, vacío para el "
                + "principio)", e.desde);
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar 20 segundos con el nuevo tono", () -> {
            if (!tnLeer(e)) {
                estado.setText(e.estado.getText());
                return;
            }
            e.desde = desde.getText().toString();
            tnEscuchar(e, pcm, marcos, estado, true);
        });
        boton("Escuchar esos 20 segundos originales", () -> {
            e.desde = desde.getText().toString();
            tnEscuchar(e, pcm, marcos, estado, false);
        });
    }

    private void tnEscuchar(final TnAjuste e, final File pcm, final long marcos,
            final TextView estado, final boolean conCambio) {
        double seg = e.desde.trim().isEmpty() ? 0 : leerTiempo(e.desde);
        if (seg < 0) {
            estado.setText("No entendí el tiempo " + e.desde.trim() + ". Escríbelo como minutos y "
                    + "segundos, por ejemplo 1:05.");
            return;
        }
        final long desdeMarco = Math.round(seg * Audio.HZ);
        if (desdeMarco >= marcos) {
            estado.setText("Dura " + duracion(marcos) + ", así que no puedo escuchar desde "
                    + e.desde.trim() + ".");
            return;
        }
        detenerVista();
        if (tts != null) tts.stop();
        final int id = pantallaId;
        final double st = e.semitonos;
        final File t1 = cache("tono_prev_a.pcm");
        final File t2 = cache("tono_prev_b.pcm");
        estado.setText("Preparando la vista previa.");
        new Thread(() -> {
            short[] datos = null;
            String error = null;
            try {
                datos = conCambio ? Edicion.vistaPreviaTono(pcm, st, desdeMarco, 20, t1, t2)
                        : Audio.tramo(pcm, desdeMarco, 20);
            } catch (Throwable ex) {
                error = textoError(ex);
            }
            final short[] d = datos;
            final String falla = error;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                if (falla != null) {
                    estado.setText(falla);
                    return;
                }
                estado.setText(conCambio ? "Escuchando con el nuevo tono." : "Escuchando el original.");
                reproducir(d, () -> {
                    if (id != pantallaId) return;
                    estado.setText("Terminó la vista previa.");
                    guia("Terminó la vista previa. Dime cómo se oyó.");
                });
            });
        }).start();
    }

    // ---------- Cambiar el tono de un audio ----------

    private String taNombre;
    private File taPcm;
    private long taMarcos;
    private int taFormato = 0;
    private String taNombreSalida = "Audio con otro tono";

    private void taCargar(final Uri u, final String nombre, final Runnable alTerminar,
            final Runnable atras) {
        final File pcm = cache("tono.pcm");
        prepararAudio(u, nombre, pcm, marcos -> {
            taNombre = nombre;
            taPcm = pcm;
            taMarcos = marcos;
            tnA.desde = "";
            String base = sinExtension(nombre);
            taNombreSalida = base.isEmpty() ? "Audio con otro tono" : base + " con otro tono";
            alTerminar.run();
        }, atras);
    }

    private void taBloqueAudio(final Runnable refrescar) {
        boolean hay = taPcm != null;
        texto(hay ? "Audio: " + taNombre + ". Dura " + duracion(taMarcos) + "."
                : "Todavía no elegiste el audio.");
        boton(hay ? "Cambiar el audio" : "Elegir el audio", () ->
                elegirArchivo(PEDIDO_TONO, "audio/*", false, uris ->
                        taCargar(uris.get(0), nombreDe(uris.get(0)), refrescar, refrescar)));
    }

    private void taBloqueGuardar(final Runnable volverAqui) {
        texto(CambioTono.describir(tnA.semitonos));
        texto("Se guarda una copia nueva, con otro nombre: tu audio original no se cambia.");
        final EditText nombre = campoNombre("Nombre del archivo", taNombreSalida);
        ciclo("Formato", Mp3.FORMATOS, () -> taFormato, v -> taFormato = v);
        boton("Guardar una copia con el nuevo tono", () -> {
            if (!tnLeer(tnA)) {
                aviso(tnA.estado.getText().toString());
                return;
            }
            if (Math.abs(tnA.semitonos) < 0.005) {
                aviso("Con ese cambio el tono queda igual. Elige otro.");
                return;
            }
            taNombreSalida = nombre.getText().toString();
            taExportar(volverAqui);
        });
    }

    private void taExportar(final Runnable volverAqui) {
        final boolean mp3 = taFormato == 2;
        // Para MP3 primero se hace un WAV de trabajo y después se comprime.
        final boolean wav = taFormato == 1 || mp3;
        final String nombre = nombreArchivo(taNombreSalida, "Audio con otro tono")
                + Mp3.extension(taFormato);
        final String mime = Mp3.mime(taFormato);
        final File pcm = taPcm;
        final double st = tnA.semitonos;
        final File tmpPcm = cache("tono_salida.pcm");
        final File tmp = cache(wav ? "tono_salida.wav" : "tono_salida.m4a");
        final Uri[] resultado = new Uri[1];
        trabajar("Cambiando el tono",
                "Estoy cambiando el tono de tu audio y guardando una copia. Puede tardar un poco "
                        + "si es largo. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        tmpPcm.delete();
                        tmp.delete();
                        Edicion.tono(pcm, tmpPcm, st, escalar(p, 0, 75), c);
                        if (wav) Audio.pcmAWav(tmpPcm, tmp, escalar(p, 75, 95), c);
                        else Audio.pcmAM4a(tmpPcm, tmp, escalar(p, 75, 95), c);
                        resultado[0] = guardarAudio(tmp, nombre, mime, mp3, c);
                    } finally {
                        tmpPcm.delete();
                        tmp.delete();
                    }
                },
                () -> taResultado(resultado[0], nombre, mime), volverAqui);
    }

    private void taResultado(final Uri uri, String nombre, final String mime) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        ultimaMezclaUri = uri;
        ultimaMezclaNombre = guardado;
        nuevaPantalla("Audio guardado", this::mostrarMenu);
        String t = "Tu audio se guardó como una copia nueva en la carpeta Música, dentro de la carpeta "
                + Audio.CARPETA + ", con el nombre " + guardado + ". " + CambioTono.describir(tnA.semitonos);
        texto(t);
        guia("Listo. " + t);
        boton("Reproducir el audio", () -> abrirArchivo(uri, mime));
        boton("Compartir el audio", () -> compartir(uri, mime));
        botonEliminar(uri, false);
        boton("Crear un video con este audio", () -> vdUsarAudioExistente(uri, guardado));
        boton("Probar otro tono con el mismo audio", () ->
                empezar(this::taPasoTono, this::taManual));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void taInicio() {
        nuevaPantalla("Cambiar el tono de un audio", this::mostrarMenu);
        String t = "Vamos a cambiar el tono de un audio, para que suene más agudo o más grave sin "
                + "cambiar su velocidad ni su duración. Tú eliges cuántos semitonos. Antes de guardar "
                + "escuchas unos segundos y los comparas con el original, y siempre se guarda una "
                + "copia nueva: tu audio original no se cambia. Te guiaré en tres pasos: el audio, el "
                + "tono con una vista previa, y guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::taPasoAudio);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void taPasoAudio() {
        nuevaPantalla("Paso 1: el audio", this::taInicio);
        String t = "Elige el audio al que quieres cambiarle el tono. Puede ser MP3, M4A, WAV u otros "
                + "formatos, o el sonido de un video.";
        texto(t);
        guia(t);
        taBloqueAudio(this::taPasoAudio);
        if (taPcm != null) boton("Siguiente: elegir el tono", this::taPasoTono);
        boton("Atrás", this::taInicio);
    }

    private void taPasoTono() {
        nuevaPantalla("Paso 2: el tono", this::taPasoAudio);
        String t = "Elige cuánto cambiar el tono y escucha unos segundos para comprobar cómo suena. "
                + "Puedes cambiarlo las veces que quieras.";
        texto(t);
        guia(t);
        tnBloqueCambio(tnA, "audio");
        tnBloqueVista(tnA, taPcm);
        boton("Se oye bien, continuar", () -> {
            if (tnLeer(tnA)) taPasoGuardar();
        });
        boton("Atrás", this::taPasoAudio);
    }

    private void taPasoGuardar() {
        nuevaPantalla("Paso 3: guardar", this::taPasoTono);
        String t = "Último paso. Elige el nombre y el formato, y guarda una copia con el nuevo tono.";
        texto(t);
        guia(t);
        tnA.campo = null;
        tnA.estado = null;
        taBloqueGuardar(this::taPasoGuardar);
        boton("Atrás", this::taPasoTono);
    }

    private void taManual() {
        nuevaPantalla("Cambiar el tono de un audio, modo manual", this::mostrarMenu);
        texto("En modo manual tienes todas las opciones en esta pantalla, sin pasos guiados.");
        encabezado("Audio");
        taBloqueAudio(this::taManual);
        if (taPcm == null) {
            texto("Cuando elijas el audio, aparecerán los demás ajustes.");
            boton("Volver al menú", this::mostrarMenu);
            return;
        }
        encabezado("Tono");
        tnBloqueCambio(tnA, "audio");
        encabezado("Vista previa");
        tnBloqueVista(tnA, taPcm);
        encabezado("Guardar");
        taBloqueGuardar(this::taManual);
        boton("Volver al menú", this::mostrarMenu);
    }

    // ---------- Cambiar el tono del sonido de un video, sin volver a comprimir la imagen ----------

    private Uri tvUri;
    private String tvNombre;
    private Video.Info tvInfo;
    private File tvPcm;
    private String tvNombreSalida = "Video con otro tono";

    private void tvCargar(final Uri u, final String nombre, final Video.Info info,
            final Runnable alTerminar, final Runnable atras) {
        if (!info.audio) {
            aviso("Este video no tiene sonido, así que no hay nada a lo que cambiarle el tono.");
            atras.run();
            return;
        }
        final File pcm = cache("tono_video.pcm");
        leerSonido(u, info, pcm, () -> {
            tvUri = u;
            tvNombre = nombre;
            tvInfo = info;
            tvPcm = pcm;
            tnV.desde = "";
            String base = sinExtension(nombre);
            tvNombreSalida = base.isEmpty() ? "Video con otro tono" : base + " con otro tono";
            alTerminar.run();
        }, atras);
    }

    private void tvBloqueVideo(final Runnable refrescar) {
        texto(tvUri == null ? "Todavía no elegiste el video." : textoVideo(tvNombre, tvInfo));
        boton(tvUri == null ? "Elegir el video" : "Cambiar el video", () ->
                elegirVideo((u, i) -> tvCargar(u, nombreDe(u), i, refrescar, refrescar), refrescar));
    }

    private void tvBloqueGuardar(final Runnable volverAqui) {
        texto(CambioTono.describir(tnV.semitonos));
        texto("Se guarda una copia nueva del video: el original no se cambia. La imagen no se vuelve "
                + "a comprimir, así que conserva su calidad, y solo se cambia el sonido.");
        final EditText nombre = campoNombre("Nombre del video", tvNombreSalida);
        boton("Guardar una copia del video con el nuevo tono", () -> {
            if (!tnLeer(tnV)) {
                aviso(tnV.estado.getText().toString());
                return;
            }
            if (Math.abs(tnV.semitonos) < 0.005) {
                aviso("Con ese cambio el tono queda igual. Elige otro.");
                return;
            }
            tvNombreSalida = nombre.getText().toString();
            tvExportar(volverAqui);
        });
    }

    private void tvExportar(final Runnable volverAqui) {
        final Uri video = tvUri;
        final File pcm = tvPcm;
        final int giro = tvInfo.giro;
        final double st = tnV.semitonos;
        final String nombre = nombreArchivo(tvNombreSalida, "Video con otro tono") + ".mp4";
        final File tmp = cache("tv_salida.mp4");
        final File tmpPcm = cache("tv_audio.pcm");
        final File m4a = cache("tv_audio.m4a");
        final Uri[] resultado = new Uri[1];
        trabajar("Cambiando el tono del video",
                "Estoy cambiando el tono del sonido y guardando una copia del video. La imagen no se "
                        + "vuelve a comprimir. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        tmpPcm.delete();
                        m4a.delete();
                        tmp.delete();
                        Edicion.tono(pcm, tmpPcm, st, escalar(p, 0, 50), c);
                        Audio.pcmAM4a(tmpPcm, m4a, escalar(p, 50, 65), c);
                        tmpPcm.delete();
                        VideoEdicion.copiar(this, video, m4a, false, giro, 0, Long.MAX_VALUE, 1.0,
                                tmp, escalar(p, 65, 95), c);
                        resultado[0] = Audio.guardar(this, tmp, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        tmp.delete();
                        tmpPcm.delete();
                        m4a.delete();
                    }
                },
                () -> videoGuardado(resultado[0], nombre,
                        " La imagen no se volvió a comprimir, así que conserva su calidad. "
                                + CambioTono.describir(st),
                        "Probar otro tono con el mismo video",
                        () -> empezar(this::tvPasoTono, this::tvManual)),
                volverAqui);
    }

    private void tvInicio() {
        nuevaPantalla("Cambiar el tono del sonido de un video", this::mostrarMenu);
        String t = "Vamos a cambiar el tono del sonido de un video, para que suene más agudo o más "
                + "grave sin cambiar su velocidad. Tú eliges cuántos semitonos. La imagen no se vuelve "
                + "a comprimir, y se guarda una copia nueva: tu video original no se cambia. Te "
                + "guiaré en tres pasos: el video, el tono con una vista previa, y guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::tvPasoVideo);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void tvPasoVideo() {
        nuevaPantalla("Paso 1: el video para el tono", this::tvInicio);
        guia("Elige el video al que quieres cambiarle el tono del sonido.");
        tvBloqueVideo(this::tvPasoVideo);
        if (tvUri != null) boton("Siguiente: elegir el tono", this::tvPasoTono);
        boton("Atrás", this::tvInicio);
    }

    private void tvPasoTono() {
        nuevaPantalla("Paso 2: el tono del video", this::tvPasoVideo);
        guia("Elige cuánto cambiar el tono y escucha unos segundos para comprobar cómo suena.");
        tnBloqueCambio(tnV, "video");
        tnBloqueVista(tnV, tvPcm);
        boton("Se oye bien, continuar", () -> {
            if (tnLeer(tnV)) tvPasoGuardar();
        });
        boton("Atrás", this::tvPasoVideo);
    }

    private void tvPasoGuardar() {
        nuevaPantalla("Paso 3: guardar el video", this::tvPasoTono);
        guia("Último paso. Escribe el nombre y guarda una copia del video con el nuevo tono.");
        tnV.campo = null;
        tnV.estado = null;
        tvBloqueGuardar(this::tvPasoGuardar);
        boton("Atrás", this::tvPasoTono);
    }

    private void tvManual() {
        nuevaPantalla("Cambiar el tono del sonido de un video, modo manual", this::mostrarMenu);
        encabezado("Video");
        tvBloqueVideo(this::tvManual);
        if (tvUri != null) {
            encabezado("Tono");
            tnBloqueCambio(tnV, "video");
            encabezado("Vista previa");
            tnBloqueVista(tnV, tvPcm);
            encabezado("Guardar");
            tvBloqueGuardar(this::tvManual);
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // SUBTÍTULOS AUTOMÁTICOS (versión 2.2)
    // =====================================================================

    private static final int SB_POR_PAGINA = 15;

    private Uri sbUri;
    private String sbNombre;
    private Video.Info sbInfo;
    private File sbPcm;
    private String sbNombreSalida = "Video con subtítulos";
    private final ArrayList<Automatico.Frase> sbFrases = new ArrayList<>();
    private final Video.Imagen sbEstilo = new Video.Imagen();
    private int sbIdioma = 0;
    private int sbPagina = 0;

    private void sbCargar(final Uri u, final String nombre, final Video.Info info,
            final Runnable alTerminar, final Runnable atras) {
        if (!info.audio) {
            mostrarError("Este video no tiene sonido, así que no hay nada que subtitular.", atras);
            return;
        }
        if (info.seg > Automatico.MAX_SEG_SUBTITULOS) {
            mostrarError("Este video dura más de 30 minutos. Para subtitularlo, recórtalo en partes.",
                    atras);
            return;
        }
        final File pcm = cache("subtitulos.pcm");
        leerSonido(u, info, pcm, () -> {
            sbUri = u;
            sbNombre = nombre;
            sbInfo = info;
            sbPcm = pcm;
            sbFrases.clear();
            sbPagina = 0;
            String base = sinExtension(nombre);
            sbNombreSalida = base.isEmpty() ? "Video con subtítulos" : base + " con subtítulos";
            alTerminar.run();
        }, atras);
    }

    private void sbBloqueVideo(final Runnable refrescar) {
        texto(sbUri == null ? "Todavía no elegiste el video." : textoVideo(sbNombre, sbInfo));
        boton(sbUri == null ? "Elegir el video" : "Cambiar el video", () ->
                elegirVideo((u, i) -> sbCargar(u, nombreDe(u), i, refrescar, refrescar), refrescar));
    }

    private void sbBloqueGenerar(final Runnable refrescar) {
        texto("Para hacer los subtítulos se envía a Google el sonido del video, con tu clave de "
                + "Gemini. Gemini puede equivocarse en palabras y en momentos: revísalos antes de "
                + "guardar.");
        claveBloque(refrescar);
        ciclo("Idioma del video", Transcribir.IDIOMAS, () -> sbIdioma, v -> sbIdioma = v);
        boton(sbFrases.isEmpty() ? "Crear los subtítulos" : "Volver a crear los subtítulos",
                () -> conClave(() -> sbGenerar(refrescar), refrescar));
    }

    private void sbGenerar(final Runnable volverAqui) {
        final File pcm = sbPcm;
        final File mono = cache("subtitulos_16k.pcm");
        final String clave = claveGemini();
        final int idioma = sbIdioma;
        final ArrayList<Automatico.Frase> nuevas = new ArrayList<>();
        final TextView[] linea = new TextView[1];
        final Consumer<String> alReintentar = avisoReintento(linea);
        trabajar("Creando los subtítulos",
                "Estoy enviando el sonido a Gemini. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        nuevas.addAll(Automatico.subtitular(pcm, mono, clave, idioma, p, c,
                                alReintentar));
                    } finally {
                        mono.delete();
                    }
                },
                () -> {
                    sbFrases.clear();
                    sbFrases.addAll(nuevas);
                    sbPagina = 0;
                    volverAqui.run();
                    String m = "Listo: " + nuevas.size() + " subtítulos. Revísalos antes de guardar.";
                    aviso(m);
                    guia(m);
                }, volverAqui);
        lineaDeAvisos(linea);
    }

    /** Los avisos de reintento de Gemini van a una línea de la pantalla de avance. */
    private Consumer<String> avisoReintento(final TextView[] linea) {
        return m -> {
            Registro.evento("Gemini: " + m);
            runOnUiThread(() -> {
                if (linea[0] != null && linea[0].getParent() != null) linea[0].setText(m);
            });
        };
    }

    private void lineaDeAvisos(final TextView[] linea) {
        linea[0] = texto("");
        linea[0].setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    }

    private String sbTramo(Automatico.Frase f) {
        return "de " + rvTiempo(f.ini) + " a " + rvTiempo(f.fin);
    }

    private void sbBloqueLista(final Runnable refrescar) {
        final int n = sbFrases.size();
        if (n == 0) {
            texto("Todavía no hay subtítulos.");
            return;
        }
        final int paginas = (n + SB_POR_PAGINA - 1) / SB_POR_PAGINA;
        sbPagina = Math.max(0, Math.min(paginas - 1, sbPagina));
        texto("Hay " + n + " subtítulos. Toca uno para escucharlo, corregirlo o quitarlo."
                + (paginas > 1 ? " Página " + (sbPagina + 1) + " de " + paginas + "." : ""));
        final int hasta = Math.min(n, (sbPagina + 1) * SB_POR_PAGINA);
        for (int i = sbPagina * SB_POR_PAGINA; i < hasta; i++) {
            final int idx = i;
            Automatico.Frase f = sbFrases.get(i);
            boton((i + 1) + ". " + f.texto + " (" + sbTramo(f) + ")",
                    () -> sbEditar(idx, refrescar));
        }
        if (sbPagina > 0) {
            boton("Ver los anteriores", () -> {
                sbPagina--;
                refrescar.run();
            });
        }
        if (sbPagina < paginas - 1) {
            boton("Ver los siguientes", () -> {
                sbPagina++;
                refrescar.run();
            });
        }
        boton("Copiar todo el texto de los subtítulos", () -> {
            StringBuilder s = new StringBuilder();
            for (Automatico.Frase f : sbFrases) s.append(f.texto).append('\n');
            copiarTexto("Subtítulos", s.toString().trim());
        });
        encabezado("Si todos salen antes o después de tiempo");
        boton("Mostrar todos medio segundo antes", () -> sbMover(-500, refrescar));
        boton("Mostrar todos medio segundo después", () -> sbMover(500, refrescar));
    }

    private void sbMover(long ms, Runnable refrescar) {
        long total = (long) (sbInfo.seg * 1000);
        for (Automatico.Frase f : sbFrases) {
            if (f.ini + ms < 0 || f.fin + ms > total) {
                // El primero o el último ya está pegado al borde: solo se recorta lo que sobra.
                if (f.fin + ms < 300 || f.ini + ms > total - 300) {
                    aviso("No se pueden mover más: un subtítulo quedaría fuera del video.");
                    return;
                }
            }
        }
        for (Automatico.Frase f : sbFrases) {
            f.ini = Math.max(0, f.ini + ms);
            f.fin = Math.min(total, f.fin + ms);
        }
        refrescar.run();
        aviso(ms < 0 ? "Todos medio segundo antes." : "Todos medio segundo después.");
    }

    private void sbEditar(final int idx, final Runnable regreso) {
        if (idx < 0 || idx >= sbFrases.size()) {
            regreso.run();
            return;
        }
        final Automatico.Frase f = sbFrases.get(idx);
        nuevaPantalla("Subtítulo " + (idx + 1) + " de " + sbFrases.size(), regreso);
        texto("Se ve " + sbTramo(f) + ".");
        final EditText campo = campoMultilinea("Texto del subtítulo", f.texto, 200, s -> {
            if (!s.trim().isEmpty()) f.texto = s.trim();
        });
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar lo que se dice aquí", () -> oirTramo(sbPcm, f.ini * Audio.HZ / 1000,
                (int) Math.max(1, Math.ceil((f.fin - f.ini) / 1000.0)), estado,
                "Escuchando este tramo."));
        if (idx > 0) boton("Ir al subtítulo anterior", () -> sbEditar(idx - 1, regreso));
        if (idx < sbFrases.size() - 1) {
            boton("Ir al subtítulo siguiente", () -> sbEditar(idx + 1, regreso));
        }
        boton("Quitar este subtítulo", () -> {
            sbFrases.remove(idx);
            regreso.run();
        });
        boton("Volver a la lista", regreso);
    }

    private void sbBloqueEstilo() {
        ciclo("Lugar de los subtítulos", Video.NOMBRES_ROTULO_POS, () -> sbEstilo.rotuloPos,
                v -> sbEstilo.rotuloPos = v);
        ciclo("Tamaño de la letra", Video.NOMBRES_ROTULO_TAM, () -> sbEstilo.rotuloTam,
                v -> sbEstilo.rotuloTam = v);
        ciclo("Color de la letra", Video.NOMBRES_COLOR_TEXTO, () -> sbEstilo.rotuloColor,
                v -> sbEstilo.rotuloColor = v);
        casilla("Poner una franja de color detrás del texto", sbEstilo.rotuloFondo,
                m -> sbEstilo.rotuloFondo = m);
        ciclo("Color de la franja", Video.NOMBRES_COLOR_FONDO, () -> sbEstilo.rotuloFondoColor,
                v -> sbEstilo.rotuloFondoColor = v);
    }

    private void sbBloqueGuardar(final Runnable volverAqui) {
        if (sbFrases.isEmpty()) {
            texto("Primero crea los subtítulos.");
            return;
        }
        texto("Para escribir sobre la imagen hay que volver a comprimir el video completo: un video "
                + "largo puede llevar varios minutos. El sonido se conserva y tu video original no "
                + "se cambia.");
        final EditText nombre = campoNombre("Nombre del video", sbNombreSalida);
        boton("Guardar el video con subtítulos", () -> {
            sbNombreSalida = nombre.getText().toString();
            sbExportar(volverAqui);
        });
    }

    private void sbExportar(final Runnable volverAqui) {
        final Uri video = sbUri;
        final Video.Info info = sbInfo;
        final File pcm = sbPcm;
        final List<FotoEnVideo.Letrero> letreros = new ArrayList<>();
        for (Automatico.Frase f : sbFrases) {
            FotoEnVideo.Letrero l = new FotoEnVideo.Letrero();
            l.estilo = sbEstilo;
            l = l.copia();
            l.estilo.rotulo = f.texto;
            l.iniMs = f.ini;
            l.finMs = f.fin;
            letreros.add(l);
        }
        final String nombre = nombreArchivo(sbNombreSalida, "Video con subtítulos") + ".mp4";
        final File imagen = cache("sb_imagen.mp4");
        final File m4a = cache("sb_audio.m4a");
        final File salida = cache("sb_salida.mp4");
        final Uri[] resultado = new Uri[1];
        trabajar("Poniendo los subtítulos",
                "Estoy escribiendo los subtítulos sobre la imagen. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        FotoEnVideo.ponerTextos(this, video, info, letreros, imagen,
                                escalar(p, 0, 85), c);
                        File nuevo = sonidoParaCompartir(video, info, pcm, m4a,
                                escalar(p, 85, 93), c);
                        FotoEnVideo.ponerSonido(this, imagen, video, nuevo, false, info.giro,
                                info.seg, salida, c);
                        resultado[0] = Audio.guardar(this, salida, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        imagen.delete();
                        m4a.delete();
                        salida.delete();
                    }
                },
                () -> videoGuardado(resultado[0], nombre, "", "Cambiar estos subtítulos",
                        () -> empezar(this::sbPasoRevisar, this::sbManual)),
                volverAqui);
    }

    private void sbInicio() {
        nuevaPantalla("Subtítulos automáticos", this::mostrarMenu);
        String t = "Vamos a ponerle subtítulos a un video con voz. Gemini escucha el video y escribe "
                + "lo que se dice. Te guiaré en cuatro pasos: elegir el video, crear los subtítulos, "
                + "revisarlos y guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::sbPasoVideo);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void sbPasoVideo() {
        nuevaPantalla("Paso 1: el video", this::sbInicio);
        guia("Elige el video.");
        sbBloqueVideo(this::sbPasoVideo);
        if (sbUri != null) boton("Siguiente: crear los subtítulos", this::sbPasoCrear);
        boton("Atrás", this::sbInicio);
    }

    private void sbPasoCrear() {
        nuevaPantalla("Paso 2: crear los subtítulos", this::sbPasoVideo);
        guia("Elige el idioma y crea los subtítulos.");
        sbBloqueGenerar(this::sbPasoCrear);
        if (!sbFrases.isEmpty()) boton("Siguiente: revisar", this::sbPasoRevisar);
        boton("Atrás", this::sbPasoVideo);
    }

    private void sbPasoRevisar() {
        nuevaPantalla("Paso 3: revisar los subtítulos", this::sbPasoCrear);
        guia("Revisa los subtítulos.");
        sbBloqueLista(this::sbPasoRevisar);
        if (!sbFrases.isEmpty()) boton("Siguiente: guardar", this::sbPasoGuardar);
        boton("Atrás", this::sbPasoCrear);
    }

    private void sbPasoGuardar() {
        nuevaPantalla("Paso 4: cómo se ven y guardar", this::sbPasoRevisar);
        guia("Último paso. Elige cómo se ven y guarda el video.");
        sbBloqueEstilo();
        sbBloqueGuardar(this::sbPasoGuardar);
        boton("Atrás", this::sbPasoRevisar);
    }

    private void sbManual() {
        nuevaPantalla("Subtítulos automáticos, modo manual", this::mostrarMenu);
        encabezado("Video");
        sbBloqueVideo(this::sbManual);
        if (sbUri != null) {
            encabezado("Crear");
            sbBloqueGenerar(this::sbManual);
            if (!sbFrases.isEmpty()) {
                encabezado("Cómo se ven");
                sbBloqueEstilo();
                encabezado("Guardar");
                sbBloqueGuardar(this::sbManual);
                encabezado("Revisar");
                sbBloqueLista(this::sbManual);
            }
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // SINCRONIZAR LAS FOTOS CON GEMINI (versión 2.2, sugerencia de Zuleika)
    // =====================================================================

    private void vdSincronizarGemini(final Runnable regreso) {
        final int n = vdImagenes.size();
        final double total = vdTotalSeg();
        if (n > Automatico.MAX_FOTOS) {
            aviso("Con Gemini se pueden sincronizar hasta " + Automatico.MAX_FOTOS + " fotos.");
            return;
        }
        if (total > Automatico.MAX_SEG_SINCRONIA) {
            aviso("Con Gemini se puede sincronizar un audio de hasta 15 minutos.");
            return;
        }
        final File pcm = vdAudioPcm;
        final File mono = cache("sincronia_16k.pcm");
        final List<Video.Imagen> fotos = new ArrayList<>(vdImagenes);
        final String clave = claveGemini();
        final Automatico.Propuesta[] r = new Automatico.Propuesta[1];
        final TextView[] linea = new TextView[1];
        final Consumer<String> alReintentar = avisoReintento(linea);
        trabajar("Sincronizando con Gemini",
                "Estoy enviando el audio y las fotos a Gemini. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        r[0] = Automatico.sincronizar(this, pcm, mono, fotos, total, clave, p, c,
                                alReintentar);
                    } finally {
                        mono.delete();
                    }
                },
                () -> vdPropuesta(r[0], regreso), regreso);
        lineaDeAvisos(linea);
    }

    /** Lo que propone Gemini: no cambia nada hasta que la persona lo acepta. */
    private void vdPropuesta(final Automatico.Propuesta p, final Runnable regreso) {
        nuevaPantalla("Momentos que propone Gemini", regreso);
        String t = "Gemini propone estos momentos. Si los usas, después puedes escuchar cada cambio y "
                + "moverlo.";
        texto(t);
        guia(t);
        texto("La " + vdQueImagen(0) + ", empieza al principio.");
        for (int i = 0; i < p.cambios.size() && i + 1 < vdImagenes.size(); i++) {
            texto("La " + vdQueImagen(i + 1) + ", empieza en " + vdMomento(p.cambios.get(i)) + ". "
                    + p.motivos.get(i));
        }
        boton("Usar estos momentos y revisarlos escuchando", () -> {
            vdCambios.clear();
            vdCambios.addAll(p.cambios);
            vdSync = true;
            vdPersonal = false;
            vdRevisarCambios(regreso);
        });
        boton("Descartar", regreso);
    }

    // =====================================================================
    // CAMBIAR EL FONDO DE UNA FOTO DE PERFIL (versión 2.2)
    // =====================================================================

    private Uri fpPersona;
    private Uri fpFondo;
    private String fpNombreSalida = "Foto con fondo nuevo";

    private void fpBloquePersona(final Runnable refrescar) {
        texto(fpPersona == null ? "Todavía no elegiste tu foto."
                : "Tu foto: " + nombreDe(fpPersona) + ".");
        boton(fpPersona == null ? "Elegir tu foto" : "Cambiar tu foto", () ->
                elegirOrigenImagenes(false, uris -> {
                    fpPersona = uris.get(0);
                    refrescar.run();
                }));
    }

    private void fpBloqueFondo(final Runnable refrescar) {
        texto(fpFondo == null ? "Todavía no elegiste el fondo. Puede ser una foto de un parque, un "
                + "paisaje o cualquier lugar de tu galería."
                : "Fondo: " + nombreDe(fpFondo) + ".");
        boton(fpFondo == null ? "Elegir el fondo" : "Cambiar el fondo", () ->
                elegirOrigenImagenes(false, uris -> {
                    fpFondo = uris.get(0);
                    refrescar.run();
                }));
    }

    private void fpBloqueRevisar(final Runnable volverAqui) {
        if (fpPersona == null || fpFondo == null) {
            texto("Elige tu foto y el fondo para poder continuar.");
            return;
        }
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        final ImageView vista = new ImageView(this);
        boton("Revisar cómo queda", () -> fpRevisar(estado, vista));
        vista.setAdjustViewBounds(true);
        vista.setMaxHeight(dp(320));
        vista.setContentDescription("Vista previa de la foto con el fondo nuevo");
        contenido.addView(vista, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        boton("Describir cómo queda con Gemini", () -> conClave(() -> fpDescribir(volverAqui),
                volverAqui));
        texto("La foto se separa del fondo dentro de tu teléfono. Solo si pides la descripción se "
                + "envía el resultado a Google, con tu clave.");
        final EditText nombre = campoNombre("Nombre de la foto", fpNombreSalida);
        boton("Guardar la foto", () -> {
            fpNombreSalida = nombre.getText().toString();
            fpGuardar(volverAqui);
        });
    }

    private void fpRevisar(final TextView estado, final ImageView vista) {
        final Uri persona = fpPersona;
        final Uri fondo = fpFondo;
        final int id = pantallaId;
        estado.setText("Separando a la persona del fondo, un momento.");
        new Thread(() -> {
            String t;
            Bitmap b = null;
            try {
                FondoPerfil.Resultado r = FondoPerfil.componer(this, persona, fondo);
                t = r.explicacion;
                b = r.imagen;
            } catch (Throwable ex) {
                Registro.error("cambiar el fondo de una foto", ex);
                t = textoError(ex);
            }
            final String s = t;
            final Bitmap listo = b;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                estado.setText(s);
                if (listo != null) {
                    vista.setImageBitmap(listo);
                    vista.setContentDescription("Vista previa. " + s);
                }
            });
        }).start();
    }

    private void fpDescribir(final Runnable volverAqui) {
        final Uri persona = fpPersona;
        final Uri fondo = fpFondo;
        final String clave = claveGemini();
        final int idioma = prefs.getInt("desc_idioma", 0);
        final File jpg = cache("fondo_vista.jpg");
        final String[] resultado = new String[2];
        trabajar("Describiendo cómo queda",
                "Estoy preparando la foto y enviándola a Gemini. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        FondoPerfil.Resultado r = FondoPerfil.componer(this, persona, fondo);
                        resultado[1] = r.explicacion;
                        try (FileOutputStream os = new FileOutputStream(jpg)) {
                            r.imagen.compress(Bitmap.CompressFormat.JPEG, 90, os);
                        }
                        r.imagen.recycle();
                        p.porcentaje(40);
                        resultado[0] = Gemini.describirRecorte(this, Uri.fromFile(jpg), clave,
                                Gemini.orden(clave, true), idioma, c);
                        p.porcentaje(100);
                    } finally {
                        jpg.delete();
                    }
                },
                () -> {
                    nuevaPantalla("Así queda la foto", volverAqui);
                    TextView t = texto(resultado[0]);
                    texto(resultado[1]);
                    boton("Guardar la foto", () -> fpGuardar(volverAqui));
                    boton("Cambiar la foto o el fondo", volverAqui);
                    enfocarVista(t);
                }, volverAqui);
    }

    private void fpGuardar(final Runnable volverAqui) {
        final Uri persona = fpPersona;
        final Uri fondo = fpFondo;
        final String nombre = nombreArchivo(fpNombreSalida, "Foto con fondo nuevo") + ".jpg";
        final Uri[] uri = new Uri[1];
        final String[] como = new String[1];
        trabajar("Guardando la foto", "Estoy poniendo el fondo nuevo. Mantén la aplicación abierta.",
                (p, c) -> {
                    FondoPerfil.Resultado r = FondoPerfil.componer(this, persona, fondo);
                    como[0] = r.explicacion;
                    p.porcentaje(60);
                    uri[0] = FondoPerfil.guardar(this, r.imagen, nombre);
                    r.imagen.recycle();
                    p.porcentaje(100);
                },
                () -> {
                    final String guardado = Audio.nombreGuardado(this, uri[0], nombre);
                    nuevaPantalla("Foto guardada", this::mostrarMenu);
                    String t = "Tu foto se guardó en la carpeta Imágenes, dentro de la carpeta "
                            + Audio.CARPETA + ", con el nombre " + guardado + ". " + como[0];
                    texto(t);
                    guia("Listo. " + t);
                    boton("Ver la foto", () -> abrirArchivo(uri[0], "image/jpeg"));
                    boton("Compartir la foto", () -> compartir(uri[0], "image/jpeg"));
                    boton("Probar con otro fondo", () ->
                            empezar(this::fpPasoFondo, this::fpManual));
                    boton("Volver al menú", this::mostrarMenu);
                }, volverAqui);
    }

    private void fpInicio() {
        nuevaPantalla("Cambiar el fondo de una foto", this::mostrarMenu);
        String t = "Vamos a cambiar lo que está detrás de ti en una foto, por ejemplo una foto de "
                + "perfil. Funciona mejor con una sola persona, de frente y con buena luz. Te guiaré "
                + "en tres pasos: tu foto, el fondo, y revisar y guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::fpPasoPersona);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void fpPasoPersona() {
        nuevaPantalla("Paso 1: tu foto", this::fpInicio);
        guia("Elige tu foto.");
        fpBloquePersona(this::fpPasoPersona);
        if (fpPersona != null) boton("Siguiente: el fondo", this::fpPasoFondo);
        boton("Atrás", this::fpInicio);
    }

    private void fpPasoFondo() {
        nuevaPantalla("Paso 2: el fondo", this::fpPasoPersona);
        guia("Elige el fondo.");
        fpBloqueFondo(this::fpPasoFondo);
        if (fpPersona != null && fpFondo != null) {
            boton("Siguiente: revisar y guardar", this::fpPasoGuardar);
        }
        boton("Atrás", this::fpPasoPersona);
    }

    private void fpPasoGuardar() {
        nuevaPantalla("Paso 3: revisar y guardar", this::fpPasoFondo);
        guia("Último paso. Revisa cómo queda y guarda la foto.");
        fpBloqueRevisar(this::fpPasoGuardar);
        boton("Atrás", this::fpPasoFondo);
    }

    private void fpManual() {
        nuevaPantalla("Fondo de una foto, modo manual", this::mostrarMenu);
        encabezado("Tu foto");
        fpBloquePersona(this::fpManual);
        encabezado("Fondo");
        fpBloqueFondo(this::fpManual);
        encabezado("Revisar y guardar");
        fpBloqueRevisar(this::fpManual);
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // JUNTAR A DOS PERSONAS EN UNA FOTO (versión 2.9, sugerencia del Lunático Oficial)
    // =====================================================================

    private Uri mjPrimera;
    private Uri mjSegunda;
    private Uri mjFondo;
    private int mjLado = 0;
    private int mjTamano = 2;
    private int mjBorroso = 0;
    private int mjCercania = 1; // versión 2.14
    private boolean mjCaras = true;
    private boolean mjColor = true;
    private boolean mjSombra = true;
    private String mjNombreSalida = "Foto de dos personas";

    private Montaje.Resultado mjComponer() throws Exception {
        return Montaje.componer(this, mjPrimera, mjSegunda, mjTamano, mjLado == 0, mjFondo,
                mjBorroso, mjCaras, mjColor, mjSombra, mjCercania);
    }

    private void mjBloqueFoto(final boolean primera, final Runnable refrescar) {
        Uri u = primera ? mjPrimera : mjSegunda;
        String cual = primera ? "primera" : "segunda";
        texto(u == null ? "Todavía no elegiste la " + cual + " foto."
                : "La " + cual + " foto: " + nombreDe(u) + ".");
        boton(u == null ? "Elegir la " + cual + " foto" : "Cambiar la " + cual + " foto", () ->
                elegirOrigenImagenes(false, uris -> {
                    if (primera) mjPrimera = uris.get(0);
                    else mjSegunda = uris.get(0);
                    refrescar.run();
                }));
    }

    private void mjBloqueAjustes(final Runnable refrescar) {
        ciclo("Lado", Montaje.NOMBRES_LADO, () -> mjLado, v -> mjLado = v);
        casilla("Igualar el tamaño de las caras", mjCaras, m -> mjCaras = m);
        ciclo("Tamaño", Montaje.NOMBRES_TAMANO, () -> mjTamano, v -> mjTamano = v);
        ciclo("Cercanía", Montaje.NOMBRES_CERCANIA, () -> mjCercania, v -> mjCercania = v);
        casilla("Igualar la luz y el color", mjColor, m -> mjColor = m);
        casilla("Poner una sombra suave", mjSombra, m -> mjSombra = m);
        texto(mjFondo == null ? "Fondo: borroso, con los colores de una de tus fotos. Si quieres, "
                + "elige una foto de fondo."
                : "Foto de fondo: " + nombreDe(mjFondo) + ".");
        if (mjFondo == null) {
            ciclo("Fondo borroso", Montaje.NOMBRES_FONDO_BORROSO, () -> mjBorroso, v -> mjBorroso = v);
        }
        boton(mjFondo == null ? "Elegir una foto de fondo" : "Cambiar la foto de fondo", () ->
                elegirOrigenImagenes(false, uris -> {
                    mjFondo = uris.get(0);
                    refrescar.run();
                }));
        if (mjFondo != null) {
            boton("Quitar la foto de fondo", () -> {
                mjFondo = null;
                refrescar.run();
            });
        }
    }

    private void mjBloqueRevisar(final Runnable volverAqui) {
        if (mjPrimera == null || mjSegunda == null) {
            texto("Elige las dos fotos para poder continuar.");
            return;
        }
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        final ImageView vista = new ImageView(this);
        boton("Revisar cómo queda", () -> mjRevisar(estado, vista));
        vista.setAdjustViewBounds(true);
        vista.setMaxHeight(dp(320));
        vista.setContentDescription("Vista previa de la foto con las dos personas");
        contenido.addView(vista, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        boton("Describir cómo queda con Gemini", () -> conClave(() -> mjDescribir(volverAqui),
                volverAqui));
        texto("Las personas se recortan dentro de tu teléfono. Solo si pides la descripción se envía "
                + "el resultado a Google, con tu clave.");
        final EditText nombre = campoNombre("Nombre de la foto", mjNombreSalida);
        boton("Guardar la foto", () -> {
            mjNombreSalida = nombre.getText().toString();
            mjGuardar(volverAqui);
        });
    }

    private void mjRevisar(final TextView estado, final ImageView vista) {
        final int id = pantallaId;
        estado.setText("Recortando a las dos personas, un momento.");
        new Thread(() -> {
            String t;
            Bitmap b = null;
            try {
                Montaje.Resultado r = mjComponer();
                t = r.explicacion;
                b = r.imagen;
            } catch (Throwable ex) {
                Registro.error("juntar a dos personas", ex);
                t = textoError(ex);
            }
            final String s = t;
            final Bitmap listo = b;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                estado.setText(s);
                if (listo != null) {
                    vista.setImageBitmap(listo);
                    vista.setContentDescription("Vista previa. " + s);
                }
            });
        }).start();
    }

    private void mjDescribir(final Runnable volverAqui) {
        final String clave = claveGemini();
        final int idioma = prefs.getInt("desc_idioma", 0);
        final File jpg = cache("montaje_vista.jpg");
        final String[] resultado = new String[2];
        trabajar("Describiendo cómo queda",
                "Estoy preparando la foto y enviándola a Gemini. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        Montaje.Resultado r = mjComponer();
                        resultado[1] = r.explicacion;
                        try (FileOutputStream os = new FileOutputStream(jpg)) {
                            r.imagen.compress(Bitmap.CompressFormat.JPEG, 90, os);
                        }
                        r.imagen.recycle();
                        p.porcentaje(40);
                        resultado[0] = Gemini.describirRecorte(this, Uri.fromFile(jpg), clave,
                                Gemini.orden(clave, true), idioma, c);
                        p.porcentaje(100);
                    } finally {
                        jpg.delete();
                    }
                },
                () -> {
                    nuevaPantalla("Así queda la foto", volverAqui);
                    TextView t = texto(resultado[0]);
                    texto(resultado[1]);
                    boton("Guardar la foto", () -> mjGuardar(volverAqui));
                    boton("Cambiar las fotos o los ajustes", volverAqui);
                    enfocarVista(t);
                }, volverAqui);
    }

    private void mjGuardar(final Runnable volverAqui) {
        final String nombre = nombreArchivo(mjNombreSalida, "Foto de dos personas") + ".jpg";
        final Uri[] uri = new Uri[1];
        final String[] como = new String[1];
        trabajar("Guardando la foto", "Estoy juntando a las dos personas. Mantén la aplicación abierta.",
                (p, c) -> {
                    Montaje.Resultado r = mjComponer();
                    como[0] = r.explicacion;
                    p.porcentaje(60);
                    uri[0] = FondoPerfil.guardar(this, r.imagen, nombre);
                    r.imagen.recycle();
                    p.porcentaje(100);
                },
                () -> {
                    final String guardado = Audio.nombreGuardado(this, uri[0], nombre);
                    nuevaPantalla("Foto guardada", this::mostrarMenu);
                    String t = "Tu foto se guardó en la carpeta Imágenes, dentro de la carpeta "
                            + Audio.CARPETA + ", con el nombre " + guardado + ". " + como[0]
                            + " Recuerda que es un montaje: si la compartes, avisa que las dos "
                            + "personas no estaban juntas en la foto original.";
                    texto(t);
                    guia("Listo. " + t);
                    boton("Ver la foto", () -> abrirArchivo(uri[0], "image/jpeg"));
                    boton("Compartir la foto", () -> compartir(uri[0], "image/jpeg"));
                    boton("Probar con otros ajustes", () ->
                            empezar(this::mjPasoAjustes, this::mjManual));
                    boton("Volver al menú", this::mostrarMenu);
                }, volverAqui);
    }

    private void mjInicio() {
        nuevaPantalla("Juntar a dos personas en una foto", this::mostrarMenu);
        String t = "Vamos a juntar a dos personas en una sola foto, por ejemplo para aparecer junto a "
                + "alguien que no está contigo. Cada persona se recorta de su propia foto y las dos se "
                + "colocan una al lado de la otra. Es un montaje, no una foto real: hazlo solo con el "
                + "permiso de la otra persona. Funciona mejor con fotos de una sola persona, de frente "
                + "y con buena luz. Te guiaré en cuatro pasos: la primera foto, la segunda, los "
                + "ajustes, y revisar y guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::mjPasoPrimera);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void mjPasoPrimera() {
        nuevaPantalla("Paso 1: la primera foto", this::mjInicio);
        guia("Elige la primera foto, por ejemplo la tuya.");
        mjBloqueFoto(true, this::mjPasoPrimera);
        if (mjPrimera != null) boton("Siguiente: la segunda foto", this::mjPasoSegunda);
        boton("Atrás", this::mjInicio);
    }

    private void mjPasoSegunda() {
        nuevaPantalla("Paso 2: la segunda foto", this::mjPasoPrimera);
        guia("Elige la foto de la otra persona.");
        mjBloqueFoto(false, this::mjPasoSegunda);
        if (mjSegunda != null) boton("Siguiente: ajustes", this::mjPasoAjustes);
        boton("Atrás", this::mjPasoPrimera);
    }

    private void mjPasoAjustes() {
        nuevaPantalla("Paso 3: ajustes", this::mjPasoSegunda);
        guia("Elige de qué lado va cada persona, su tamaño, la cercanía y el fondo. Si no cambias nada, queda bien.");
        mjBloqueAjustes(this::mjPasoAjustes);
        if (mjPrimera != null && mjSegunda != null) {
            boton("Siguiente: revisar y guardar", this::mjPasoGuardar);
        }
        boton("Atrás", this::mjPasoSegunda);
    }

    private void mjPasoGuardar() {
        nuevaPantalla("Paso 4: revisar y guardar", this::mjPasoAjustes);
        guia("Último paso. Revisa cómo queda y guarda la foto.");
        mjBloqueRevisar(this::mjPasoGuardar);
        boton("Atrás", this::mjPasoAjustes);
    }

    private void mjManual() {
        nuevaPantalla("Dos personas en una foto, modo manual", this::mostrarMenu);
        texto("Es un montaje: hazlo solo con el permiso de la otra persona.");
        encabezado("Primera foto");
        mjBloqueFoto(true, this::mjManual);
        encabezado("Segunda foto");
        mjBloqueFoto(false, this::mjManual);
        encabezado("Ajustes");
        mjBloqueAjustes(this::mjManual);
        encabezado("Revisar y guardar");
        mjBloqueRevisar(this::mjManual);
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // DESVANECER EL INICIO Y EL FINAL DE UN AUDIO (versión 2.4, sugerencia de Ednita Castillo)
    // =====================================================================

    private static final int PEDIDO_DESVANECER = 21;
    private static final int[] FD_SEGUNDOS = {0, 1, 2, 3, 5, 8, 10};
    private static final String[] FD_OPCIONES = {"sin desvanecer", "1 segundo", "2 segundos",
        "3 segundos", "5 segundos", "8 segundos", "10 segundos"};

    private String fdNombre;
    private File fdPcm;
    private long fdMarcos;
    private int fdEntrada = 2; // posición en FD_SEGUNDOS
    private int fdSalida = 3;
    private int fdFormato = 0;
    private String fdNombreSalida = "Audio desvanecido";

    private void fdCargar(final Uri u, final String nombre, final Runnable alTerminar,
            final Runnable atras) {
        final File pcm = cache("desvanecer.pcm");
        prepararAudio(u, nombre, pcm, marcos -> {
            fdNombre = nombre;
            fdPcm = pcm;
            fdMarcos = marcos;
            String base = sinExtension(nombre);
            fdNombreSalida = base.isEmpty() ? "Audio desvanecido" : base + " desvanecido";
            alTerminar.run();
        }, atras);
    }

    /** Cuántos marcos dura el desvanecimiento; nunca más de la mitad del audio. */
    private long fdDuracion(int posicion) {
        return Math.min((long) FD_SEGUNDOS[posicion] * Audio.HZ, fdMarcos / 2);
    }

    private void fdBloqueAudio(final Runnable refrescar) {
        boolean hay = fdPcm != null;
        texto(hay ? "Audio: " + fdNombre + ". Dura " + duracion(fdMarcos) + "."
                : "Todavía no elegiste el audio.");
        boton(hay ? "Cambiar el audio" : "Elegir el audio", () ->
                elegirArchivo(PEDIDO_DESVANECER, "audio/*", false, uris ->
                        fdCargar(uris.get(0), nombreDe(uris.get(0)), refrescar, refrescar)));
    }

    private void fdBloqueTiempos() {
        ciclo("Al inicio", FD_OPCIONES, () -> fdEntrada, v -> fdEntrada = v);
        ciclo("Al final", FD_OPCIONES, () -> fdSalida, v -> fdSalida = v);
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar cómo empieza", () -> fdOir(true, estado));
        boton("Escuchar cómo termina", () -> fdOir(false, estado));
        boton("Detener", () -> {
            detenerVista();
            estado.setText("Detenido.");
        });
    }

    private void fdOir(boolean inicio, final TextView estado) {
        try {
            if (tts != null) tts.stop();
            final int id = pantallaId;
            long largo = fdDuracion(inicio ? fdEntrada : fdSalida);
            int segundos = (int) (largo / Audio.HZ) + 5;
            long desde = inicio ? 0 : Math.max(0, fdMarcos - (long) segundos * Audio.HZ);
            short[] datos = Audio.tramo(fdPcm, desde, segundos);
            Desvanecer.aplicar(datos, desde, fdMarcos, fdDuracion(fdEntrada), fdDuracion(fdSalida));
            estado.setText(inicio ? "Escuchando el inicio." : "Escuchando el final.");
            reproducir(datos, () -> {
                if (id == pantallaId) estado.setText("Terminó la vista previa.");
            });
        } catch (Throwable e) {
            estado.setText("No pude reproducir el audio. " + textoError(e));
        }
    }

    private void fdBloqueGuardar(final Runnable volverAqui) {
        texto("Se guarda una copia nueva: tu audio original no se cambia.");
        final EditText nombre = campoNombre("Nombre del archivo", fdNombreSalida);
        ciclo("Formato", Mp3.FORMATOS, () -> fdFormato, v -> fdFormato = v);
        boton("Guardar una copia desvanecida", () -> {
            if (fdEntrada == 0 && fdSalida == 0) {
                aviso("Elige cuánto desvanecer al inicio, al final o en los dos.");
                return;
            }
            fdNombreSalida = nombre.getText().toString();
            fdExportar(volverAqui);
        });
    }

    private void fdExportar(final Runnable volverAqui) {
        detenerVista();
        final boolean mp3 = fdFormato == 2;
        // Para MP3 primero se hace un WAV de trabajo y después se comprime.
        final boolean wav = fdFormato == 1 || mp3;
        final String nombre = nombreArchivo(fdNombreSalida, "Audio desvanecido")
                + Mp3.extension(fdFormato);
        final String mime = Mp3.mime(fdFormato);
        final File pcm = fdPcm;
        final long entrada = fdDuracion(fdEntrada);
        final long salida = fdDuracion(fdSalida);
        final File tmpPcm = cache("desv_salida.pcm");
        final File tmp = cache(wav ? "desv_salida.wav" : "desv_salida.m4a");
        final Uri[] resultado = new Uri[1];
        trabajar("Desvaneciendo el audio",
                "Estoy guardando una copia de tu audio. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        tmpPcm.delete();
                        tmp.delete();
                        Desvanecer.aArchivo(pcm, tmpPcm, entrada, salida, escalar(p, 0, 50), c);
                        if (wav) Audio.pcmAWav(tmpPcm, tmp, escalar(p, 50, 95), c);
                        else Audio.pcmAM4a(tmpPcm, tmp, escalar(p, 50, 95), c);
                        resultado[0] = guardarAudio(tmp, nombre, mime, mp3, c);
                    } finally {
                        tmpPcm.delete();
                        tmp.delete();
                    }
                },
                () -> fdResultado(resultado[0], nombre, mime), volverAqui);
    }

    private void fdResultado(final Uri uri, String nombre, final String mime) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        ultimaMezclaUri = uri;
        ultimaMezclaNombre = guardado;
        nuevaPantalla("Audio guardado", this::mostrarMenu);
        String t = "Tu audio se guardó como una copia nueva en la carpeta Música, dentro de la carpeta "
                + Audio.CARPETA + ", con el nombre " + guardado + ".";
        texto(t);
        guia("Listo. " + t);
        boton("Reproducir el audio", () -> abrirArchivo(uri, mime));
        boton("Compartir el audio", () -> compartir(uri, mime));
        botonEliminar(uri, false);
        boton("Crear un video con este audio", () -> vdUsarAudioExistente(uri, guardado));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void fdInicio() {
        nuevaPantalla("Desvanecer un audio", this::mostrarMenu);
        String t = "Vamos a hacer que un audio empiece y termine suavemente: el sonido entra poco a "
                + "poco y se apaga poco a poco, sin cortes de golpe. Te guiaré en tres pasos: el "
                + "audio, cuántos segundos, y guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::fdPasoAudio);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void fdPasoAudio() {
        nuevaPantalla("Paso 1: el audio", this::fdInicio);
        guia("Elige el audio.");
        fdBloqueAudio(this::fdPasoAudio);
        if (fdPcm != null) boton("Siguiente: elegir los segundos", this::fdPasoTiempos);
        boton("Atrás", this::fdInicio);
    }

    private void fdPasoTiempos() {
        nuevaPantalla("Paso 2: cuántos segundos", this::fdPasoAudio);
        guia("Elige cuántos segundos desvanecer al inicio y al final, y escucha cómo queda.");
        fdBloqueTiempos();
        boton("Se oye bien, continuar", this::fdPasoGuardar);
        boton("Atrás", this::fdPasoAudio);
    }

    private void fdPasoGuardar() {
        nuevaPantalla("Paso 3: guardar", this::fdPasoTiempos);
        guia("Último paso. Elige el nombre y el formato, y guarda.");
        fdBloqueGuardar(this::fdPasoGuardar);
        boton("Atrás", this::fdPasoTiempos);
    }

    private void fdManual() {
        nuevaPantalla("Desvanecer un audio, modo manual", this::mostrarMenu);
        encabezado("Audio");
        fdBloqueAudio(this::fdManual);
        if (fdPcm != null) {
            encabezado("Desvanecimiento");
            fdBloqueTiempos();
            encabezado("Guardar");
            fdBloqueGuardar(this::fdManual);
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // QUITAR LOS SILENCIOS LARGOS DE UN AUDIO (versión 2.5, sugerencia de DJ Cobra, de Bolivia)
    // =====================================================================

    private static final int PEDIDO_SILENCIOS = 22;
    private static final double[] SQ_MINIMOS = {0.5, 1, 1.5, 2, 3, 5};
    private static final String[] SQ_MINIMOS_TXT = {"medio segundo", "1 segundo",
        "1 segundo y medio", "2 segundos", "3 segundos", "5 segundos"};
    private static final double[] SQ_DEJAR = {0.2, 0.3, 0.5, 0.8};
    private static final String[] SQ_DEJAR_TXT = {"2 décimas de segundo, seguido",
        "3 décimas de segundo, natural", "medio segundo, pausado",
        "8 décimas de segundo, muy pausado"};
    private static final String[] SQ_SENS_TXT = {"suave, solo silencios casi totales", "normal",
        "fuerte, también quita ruido de fondo bajo"};

    private String sqNombre;
    private File sqPcm;
    private long sqMarcos;
    private float[] sqNivel;
    private int sqMinimo = 1; // posición en SQ_MINIMOS: 1 segundo
    private int sqDejar = 1; // posición en SQ_DEJAR: 3 décimas de segundo
    private int sqSens = 1; // 0 suave, 1 normal, 2 fuerte
    private List<long[]> sqCortes = new ArrayList<>();
    private int sqSiguiente = 0; // el próximo corte que se escucha
    private int sqUltimo = 0; // el último corte que se escuchó
    private int sqFormato = 0;
    private String sqNombreSalida = "Audio sin silencios";

    /** Lee el audio y mide su volumen para encontrar los silencios; al terminar sigue con alTerminar. */
    private void sqCargar(final Uri u, final String nombre, final Runnable alTerminar,
            final Runnable atras) {
        final File pcm = cache("silencios.pcm");
        prepararAudio(u, nombre, pcm, marcos -> {
            final float[][] niveles = new float[1][];
            trabajar("Buscando los silencios",
                    "Estoy midiendo el volumen de " + nombre + " para encontrar los silencios. "
                            + "Mantén la aplicación abierta.",
                    (p, c) -> niveles[0] = Silencios.niveles(pcm, p, c),
                    () -> {
                        sqNombre = nombre;
                        sqPcm = pcm;
                        sqMarcos = marcos;
                        sqNivel = niveles[0];
                        String base = sinExtension(nombre);
                        sqNombreSalida = base.isEmpty() ? "Audio sin silencios"
                                : base + " sin silencios";
                        sqRecalcular();
                        alTerminar.run();
                    }, atras);
        }, atras);
    }

    private void sqRecalcular() {
        sqCortes = sqNivel == null ? new ArrayList<long[]>()
                : Silencios.cortes(sqNivel, sqMarcos, sqSens, SQ_MINIMOS[sqMinimo], SQ_DEJAR[sqDejar]);
        sqSiguiente = 0;
        sqUltimo = 0;
    }

    /** Una duración corta dicha con palabras: 2,5 segundos, 3 segundos, 1 minuto y 5 segundos. */
    private static String sqSegundos(long marcos) {
        double s = marcos / (double) Audio.HZ;
        double r = Math.round(s * 10) / 10.0;
        if (s >= 60 || r == Math.rint(r)) return textoDuracion(Math.round(r));
        return String.format(Locale.US, "%.1f", r).replace('.', ',') + " segundos";
    }

    private String sqResumen() {
        if (sqPcm == null) return "";
        int n = sqCortes.size();
        if (n == 0) {
            return "Con estos ajustes no encontré silencios que recortar. Prueba con un silencio "
                    + "mínimo más corto o con una sensibilidad más fuerte.";
        }
        long quitado = Silencios.quitados(sqCortes);
        return "Encontré " + n + (n == 1 ? " silencio" : " silencios") + " que se pueden recortar. "
                + "El audio pasaría de durar " + textoDuracion(sqMarcos / Audio.HZ) + " a durar "
                + textoDuracion((sqMarcos - quitado) / Audio.HZ) + ": se quitan "
                + sqSegundos(quitado) + ".";
    }

    private void sqBloqueAudio(final Runnable refrescar) {
        boolean hay = sqPcm != null;
        texto(hay ? "Audio: " + sqNombre + ". Dura " + duracion(sqMarcos) + "."
                : "Todavía no elegiste el audio.");
        boton(hay ? "Cambiar el audio" : "Elegir el audio", () ->
                elegirArchivo(PEDIDO_SILENCIOS, "audio/*", false, uris ->
                        sqCargar(uris.get(0), nombreDe(uris.get(0)), refrescar, refrescar)));
    }

    private void sqBloqueAjustes() {
        texto("Se recortan los silencios que duran más que el mínimo, y en cada uno se deja una "
                + "pausa corta para que el audio no suene atropellado. Solo se recorta lo que dura "
                + "más que la pausa que se deja.");
        final TextView resumen = texto(sqResumen());
        resumen.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        ciclo("Silencio mínimo para recortar", SQ_MINIMOS_TXT, () -> sqMinimo, v -> {
            sqMinimo = v;
            sqRecalcular();
            resumen.setText(sqResumen());
        });
        ciclo("Pausa que se deja", SQ_DEJAR_TXT, () -> sqDejar, v -> {
            sqDejar = v;
            sqRecalcular();
            resumen.setText(sqResumen());
        });
        ciclo("Sensibilidad al silencio", SQ_SENS_TXT, () -> sqSens, v -> {
            sqSens = v;
            sqRecalcular();
            resumen.setText(sqResumen());
        });
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar un corte", () -> sqOirCorte(estado));
        boton("Escuchar ese mismo tramo sin recortar", () -> sqOirOriginal(estado));
        boton("Escuchar el principio del audio ya recortado", () -> sqOirPrincipio(estado));
        boton("Detener", () -> {
            detenerVista();
            estado.setText("Detenido.");
        });
    }

    /** Escucha cómo queda el siguiente corte: 3 segundos antes y 5 después del punto donde se junta. */
    private void sqOirCorte(final TextView estado) {
        if (sqCortes.isEmpty()) {
            estado.setText("Con estos ajustes no hay cortes que escuchar.");
            return;
        }
        try {
            if (tts != null) tts.stop();
            final int id = pantallaId;
            int n = sqCortes.size();
            int i = sqSiguiente % n;
            sqSiguiente = i + 1;
            sqUltimo = i;
            long[] c = sqCortes.get(i);
            long desde = Math.max(0, Silencios.posicionResultado(sqCortes, i) - 3L * Audio.HZ);
            short[] datos = Silencios.vista(sqPcm, sqCortes, desde, 8);
            estado.setText("Corte " + (i + 1) + " de " + n + ": se quitan " + sqSegundos(c[1] - c[0])
                    + " de silencio. Escuchando cómo queda.");
            reproducir(datos, () -> {
                if (id == pantallaId) estado.setText("Terminó la vista previa.");
            });
        } catch (Throwable e) {
            estado.setText("No pude reproducir el audio. " + textoError(e));
        }
    }

    /** Escucha el mismo tramo del último corte, pero sin recortar, para comparar. */
    private void sqOirOriginal(final TextView estado) {
        if (sqCortes.isEmpty()) {
            estado.setText("Con estos ajustes no hay cortes que escuchar.");
            return;
        }
        try {
            if (tts != null) tts.stop();
            final int id = pantallaId;
            int i = Math.min(sqUltimo, sqCortes.size() - 1);
            long[] c = sqCortes.get(i);
            long desde = Math.max(0, c[0] - 3L * Audio.HZ);
            int segundos = (int) Math.min(30, 8 + (c[1] - c[0]) / Audio.HZ + 1);
            short[] datos = Audio.tramo(sqPcm, desde, segundos);
            estado.setText("Escuchando el corte " + (i + 1) + " sin recortar.");
            reproducir(datos, () -> {
                if (id == pantallaId) estado.setText("Terminó la vista previa.");
            });
        } catch (Throwable e) {
            estado.setText("No pude reproducir el audio. " + textoError(e));
        }
    }

    private void sqOirPrincipio(final TextView estado) {
        try {
            if (tts != null) tts.stop();
            final int id = pantallaId;
            short[] datos = Silencios.vista(sqPcm, sqCortes, 0, 20);
            estado.setText("Escuchando el principio del audio ya recortado.");
            reproducir(datos, () -> {
                if (id == pantallaId) estado.setText("Terminó la vista previa.");
            });
        } catch (Throwable e) {
            estado.setText("No pude reproducir el audio. " + textoError(e));
        }
    }

    private void sqBloqueGuardar(final Runnable volverAqui) {
        texto("Se guarda una copia nueva: tu audio original no se cambia.");
        final EditText nombre = campoNombre("Nombre del archivo", sqNombreSalida);
        ciclo("Formato", Mp3.FORMATOS, () -> sqFormato, v -> sqFormato = v);
        boton("Guardar una copia sin los silencios largos", () -> {
            if (sqCortes.isEmpty()) {
                aviso("Con estos ajustes no hay silencios que quitar. Cambia los ajustes.");
                return;
            }
            sqNombreSalida = nombre.getText().toString();
            sqExportar(volverAqui);
        });
    }

    private void sqExportar(final Runnable volverAqui) {
        detenerVista();
        final boolean mp3 = sqFormato == 2;
        // Para MP3 primero se hace un WAV de trabajo y después se comprime.
        final boolean wav = sqFormato == 1 || mp3;
        final String nombre = nombreArchivo(sqNombreSalida, "Audio sin silencios")
                + Mp3.extension(sqFormato);
        final String mime = Mp3.mime(sqFormato);
        final File pcm = sqPcm;
        final List<long[]> cortes = new ArrayList<>(sqCortes);
        final long antes = sqMarcos;
        final long despues = Silencios.marcosResultado(sqMarcos, cortes);
        final File tmpPcm = cache("silencios_salida.pcm");
        final File tmp = cache(wav ? "silencios_salida.wav" : "silencios_salida.m4a");
        final Uri[] resultado = new Uri[1];
        trabajar("Quitando los silencios",
                "Estoy guardando una copia de tu audio sin los silencios largos. Mantén la "
                        + "aplicación abierta.",
                (p, c) -> {
                    try {
                        tmpPcm.delete();
                        tmp.delete();
                        Silencios.aArchivo(pcm, tmpPcm, cortes, escalar(p, 0, 50), c);
                        if (wav) Audio.pcmAWav(tmpPcm, tmp, escalar(p, 50, 95), c);
                        else Audio.pcmAM4a(tmpPcm, tmp, escalar(p, 50, 95), c);
                        resultado[0] = guardarAudio(tmp, nombre, mime, mp3, c);
                    } finally {
                        tmpPcm.delete();
                        tmp.delete();
                    }
                },
                () -> sqResultado(resultado[0], nombre, mime, antes, despues), volverAqui);
    }

    private void sqResultado(final Uri uri, String nombre, final String mime, long antes,
            long despues) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        ultimaMezclaUri = uri;
        ultimaMezclaNombre = guardado;
        nuevaPantalla("Audio guardado", this::mostrarMenu);
        String t = "Tu audio sin los silencios largos se guardó como una copia nueva en la carpeta "
                + "Música, dentro de la carpeta " + Audio.CARPETA + ", con el nombre " + guardado
                + ". Pasó de durar " + textoDuracion(antes / Audio.HZ) + " a durar "
                + textoDuracion(despues / Audio.HZ) + ".";
        texto(t);
        guia("Listo. " + t);
        boton("Reproducir el audio", () -> abrirArchivo(uri, mime));
        boton("Compartir el audio", () -> compartir(uri, mime));
        botonEliminar(uri, false);
        boton("Crear un video con este audio", () -> vdUsarAudioExistente(uri, guardado));
        boton("Volver a los ajustes de silencios", () -> empezar(this::sqPasoAjustes, this::sqManual));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void sqInicio() {
        nuevaPantalla("Quitar los silencios largos de un audio", this::mostrarMenu);
        String t = "Vamos a quitar los silencios largos de un audio, como al editar un tutorial: se "
                + "recortan las pausas que duran demasiado y se deja una pausa corta y natural. "
                + "Te guiaré en tres pasos: el audio, qué silencios quitar escuchando cómo queda, y "
                + "guardar una copia. Tu audio original no se cambia.";
        texto(t);
        guia(t);
        boton("Comenzar", this::sqPasoAudio);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void sqPasoAudio() {
        nuevaPantalla("Paso 1: el audio", this::sqInicio);
        guia("Elige el audio.");
        sqBloqueAudio(this::sqPasoAudio);
        if (sqPcm != null) boton("Siguiente: elegir qué silencios quitar", this::sqPasoAjustes);
        boton("Atrás", this::sqInicio);
    }

    private void sqPasoAjustes() {
        nuevaPantalla("Paso 2: qué silencios quitar", this::sqPasoAudio);
        guia("Elige cuánto debe durar un silencio para recortarlo, y escucha cómo queda.");
        sqBloqueAjustes();
        boton("Se oye bien, continuar", this::sqPasoGuardar);
        boton("Atrás", this::sqPasoAudio);
    }

    private void sqPasoGuardar() {
        nuevaPantalla("Paso 3: guardar", this::sqPasoAjustes);
        guia("Último paso. Elige el nombre y el formato, y guarda.");
        sqBloqueGuardar(this::sqPasoGuardar);
        boton("Atrás", this::sqPasoAjustes);
    }

    private void sqManual() {
        nuevaPantalla("Quitar silencios, modo manual", this::mostrarMenu);
        encabezado("Audio");
        sqBloqueAudio(this::sqManual);
        if (sqPcm != null) {
            encabezado("Qué silencios quitar");
            sqBloqueAjustes();
            encabezado("Guardar");
            sqBloqueGuardar(this::sqManual);
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // EFECTOS EN ZIP COMPARTIDOS DESDE ARCHIVOS (versión 2.6)
    // =====================================================================

    private void zipCompartido(final Uri u, final String nombre) {
        nuevaPantalla("Archivo ZIP recibido", this::mostrarMenu);
        String t = "Recibí " + nombre + ". Puedo importar sus audios a Mis efectos.";
        texto(t);
        guia(t);
        boton("Importar sus audios a Mis efectos", () ->
                efImportarZip(u, this::mostrarEfectosImportados));
        boton("No importar, ir al menú", this::mostrarMenu);
    }

    private void mostrarEfectosImportados() {
        nuevaPantalla("Mis efectos", this::mostrarMenu);
        efBloqueBiblioteca(this::mostrarEfectosImportados);
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // REPRODUCIR UN AUDIO O UN VIDEO (versión 2.6)
    // =====================================================================

    private static final int PEDIDO_REPRODUCIR = 27;

    private void menuReproducir() {
        new AlertDialog.Builder(this)
                .setTitle("¿Qué quieres reproducir?")
                .setItems(new String[] {"Un audio", "Un video"}, (d, cual) ->
                        elegirArchivo(PEDIDO_REPRODUCIR, cual == 0 ? "audio/*" : "video/*", false,
                                uris -> abrirReproductor(uris.get(0))))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void abrirReproductor(Uri u) {
        String mime = null;
        try {
            mime = getContentResolver().getType(u);
        } catch (Exception ignorada) {
            // se usa el tipo de audio
        }
        if (mime == null || !(mime.startsWith("audio/") || mime.startsWith("video/"))) {
            mime = "audio/*";
        }
        abrirArchivo(u, mime);
    }

    /** Guarda un audio; si se pidió MP3, el archivo de trabajo es un WAV que primero se comprime. */
    private Uri guardarAudio(File tmp, String nombre, String mime, boolean mp3,
            Audio.Cancelado can) throws Exception {
        if (!mp3) return Audio.guardar(this, tmp, nombre, mime, false);
        runOnUiThread(() -> {
            if (estadoTrabajo != null) estadoTrabajo.setText("Convirtiendo a MP3.");
        });
        final File comprimido = new File(tmp.getPath() + ".mp3");
        try {
            comprimido.delete();
            Mp3.desdeWav(tmp, comprimido, can);
            return Audio.guardar(this, comprimido, nombre, mime, false);
        } finally {
            comprimido.delete();
        }
    }

    // =====================================================================
    // CONVERTIR UN AUDIO A OTRO FORMATO (versión 2.6)
    // =====================================================================

    private static final int PEDIDO_CONVERTIR = 26;
    private static final String[] CF_FORMATOS = {"MP3, compatible con casi todo",
        "M4A, pesa poco y suena bien", "WAV, sin compresión: pesa mucho",
        "OGG con Opus, como las notas de voz"};
    private static final String[] CF_EXT = {".mp3", ".m4a", ".wav", ".ogg"};
    private static final String[] CF_MIME = {"audio/mpeg", "audio/mp4", "audio/x-wav", "audio/ogg"};

    private File cfPcm;
    private String cfNombre = "";
    private long cfMarcos;
    private int cfFormato = 0;
    private String cfNombreSalida = "Audio convertido";

    private void cfCargar(final Uri u, final String nombre, final Runnable alTerminar,
            final Runnable atras) {
        final File pcm = cache("convertir.pcm");
        prepararAudio(u, nombre, pcm, marcos -> {
            cfNombre = nombre;
            cfPcm = pcm;
            cfMarcos = marcos;
            String base = sinExtension(nombre);
            cfNombreSalida = base.isEmpty() ? "Audio convertido" : base;
            alTerminar.run();
        }, atras);
    }

    private void cfInicio() {
        nuevaPantalla("Convertir un audio a otro formato", this::mostrarMenu);
        String t = "Vamos a guardar una copia de tu audio en otro formato: MP3, M4A, WAV u OGG. "
                + "También sirve el sonido de un video. Tu archivo original no se cambia.";
        texto(t);
        guia(t);
        boton("Comenzar", this::cfManual);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void cfManual() {
        nuevaPantalla("Convertir un audio", this::mostrarMenu);
        boolean hay = cfPcm != null && cfPcm.exists();
        texto(hay ? "Audio: " + cfNombre + ". Dura " + duracion(cfMarcos) + "."
                : "Todavía no elegiste el audio.");
        boton(hay ? "Cambiar el audio" : "Elegir el audio", () ->
                elegirArchivo(PEDIDO_CONVERTIR, "audio/*", false, uris ->
                        cfCargar(uris.get(0), nombreDe(uris.get(0)), this::cfManual,
                                this::cfManual)));
        if (hay) {
            final EditText nombre = campoNombre("Nombre del archivo", cfNombreSalida);
            ciclo("Formato de salida", CF_FORMATOS, () -> cfFormato, v -> cfFormato = v);
            boton("Convertir y guardar", () -> {
                cfNombreSalida = nombre.getText().toString();
                cfExportar();
            });
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    private void cfExportar() {
        detenerVista();
        final int formato = cfFormato;
        final String nombre = nombreArchivo(cfNombreSalida, "Audio convertido") + CF_EXT[formato];
        final String mime = CF_MIME[formato];
        final File pcm = cfPcm;
        final File tmp = cache("convertido" + CF_EXT[formato]);
        final Uri[] resultado = new Uri[1];
        trabajar("Convirtiendo el audio",
                "Estoy guardando una copia en el formato elegido. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        tmp.delete();
                        if (formato == 0) Mp3.desdePcm(pcm, 0, tmp, escalar(p, 0, 95), c);
                        else if (formato == 1) Audio.pcmAM4a(pcm, tmp, escalar(p, 0, 95), c);
                        else if (formato == 2) Audio.pcmAWav(pcm, tmp, escalar(p, 0, 95), c);
                        else Ogg.desdePcm(pcm, tmp, escalar(p, 0, 95), c);
                        resultado[0] = Audio.guardar(this, tmp, nombre, mime, false);
                    } finally {
                        tmp.delete();
                    }
                },
                () -> rrResultado(resultado[0], nombre, mime, "Audio convertido", this::cfManual),
                this::cfManual);
    }

    // =====================================================================
    // REDUCIR EL RUIDO DE FONDO (versión 2.6, sugerencia de Israel, de Venezuela)
    // =====================================================================

    private static final int PEDIDO_RUIDO = 25;
    private static final float[] RR_VALORES = {0.55f, 0.8f, 1f};
    private static final String[] RR_TXT = {"suave", "normal", "fuerte"};

    private File rrPcm;
    private String rrNombre = "";
    private long rrMarcos;
    private int rrIntensidad = 1;
    private int rrFormato = 0;
    private long rrDesde = 0; // dónde empieza la muestra que se escucha
    private boolean rrPreparando = false;
    private String rrNombreSalida = "Audio con menos ruido";

    private void rrCargar(final Uri u, final String nombre, final Runnable alTerminar,
            final Runnable atras) {
        final File pcm = cache("ruido.pcm");
        prepararAudio(u, nombre, pcm, marcos -> {
            rrNombre = nombre;
            rrPcm = pcm;
            rrMarcos = marcos;
            rrDesde = 0;
            String base = sinExtension(nombre);
            rrNombreSalida = base.isEmpty() ? "Audio con menos ruido" : base + " con menos ruido";
            alTerminar.run();
        }, atras);
    }

    private void rrBloqueAudio(final Runnable refrescar) {
        boolean hay = rrPcm != null && rrPcm.exists();
        texto(hay ? "Audio: " + rrNombre + ". Dura " + duracion(rrMarcos) + "."
                : "Todavía no elegiste el audio.");
        boton(hay ? "Cambiar el audio" : "Elegir el audio", () ->
                elegirArchivo(PEDIDO_RUIDO, "audio/*", false, uris ->
                        rrCargar(uris.get(0), nombreDe(uris.get(0)), refrescar, refrescar)));
    }

    private void rrBloqueAjustes() {
        texto("Funciona mejor con voz hablada y con ruidos parejos: ventilador, aire, zumbido o "
                + "calle. No está pensada para música: puede dañarla.");
        ciclo("Intensidad", RR_TXT, () -> rrIntensidad, v -> rrIntensidad = v);
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar 10 segundos con menos ruido", () -> rrOir(estado, true));
        boton("Escuchar esos mismos 10 segundos sin cambios", () -> rrOir(estado, false));
        boton("Pasar a los siguientes 10 segundos", () -> {
            detenerVista();
            rrDesde += 10L * Audio.HZ;
            if (rrDesde >= rrMarcos) rrDesde = 0;
            estado.setText("La muestra empieza ahora en " + textoDuracion(rrDesde / Audio.HZ) + ".");
        });
        boton("Detener", () -> {
            detenerVista();
            estado.setText("Detenido.");
        });
    }

    private void rrOir(final TextView estado, final boolean limpio) {
        if (rrPreparando || rrPcm == null) return;
        if (tts != null) tts.stop();
        detenerVista();
        final int id = pantallaId;
        final File pcm = rrPcm;
        final long desde = rrDesde;
        final float intensidad = RR_VALORES[rrIntensidad];
        rrPreparando = true;
        estado.setText(limpio ? "Preparando la muestra." : "Escuchando sin cambios.");
        new Thread(() -> {
            short[] datos = null;
            String falla = null;
            try {
                if (limpio) {
                    // La red se acostumbra al ruido con los 2 segundos anteriores.
                    long antes = Math.min(desde, 2L * Audio.HZ);
                    File muestra = cache("ruido_muestra.pcm");
                    LimpiarRuido.aArchivo(pcm, muestra, desde - antes, desde + 10L * Audio.HZ,
                            intensidad, null, null);
                    datos = Audio.tramo(muestra, antes, 10);
                    muestra.delete();
                } else {
                    datos = Audio.tramo(pcm, desde, 10);
                }
            } catch (Throwable e) {
                Registro.error("la muestra de reducción de ruido", e);
                falla = textoError(e);
            }
            final short[] d = datos;
            final String f = falla;
            runOnUiThread(() -> {
                rrPreparando = false;
                if (id != pantallaId) return;
                if (f != null) {
                    estado.setText("No pude preparar la muestra. " + f);
                    return;
                }
                estado.setText(limpio ? "Escuchando con menos ruido." : "Escuchando sin cambios.");
                reproducir(d, () -> {
                    if (id == pantallaId) estado.setText("Terminó la muestra.");
                });
            });
        }).start();
    }

    private void rrBloqueGuardar(final Runnable volverAqui) {
        texto("Se guarda una copia nueva: tu audio original no se cambia.");
        final EditText nombre = campoNombre("Nombre del archivo", rrNombreSalida);
        ciclo("Formato", Mp3.FORMATOS, () -> rrFormato, v -> rrFormato = v);
        boton("Guardar una copia con menos ruido", () -> {
            rrNombreSalida = nombre.getText().toString();
            rrExportar(volverAqui);
        });
    }

    private void rrExportar(final Runnable volverAqui) {
        detenerVista();
        final int formato = rrFormato;
        final String nombre = nombreArchivo(rrNombreSalida, "Audio con menos ruido")
                + Mp3.extension(formato);
        final String mime = Mp3.mime(formato);
        final File pcm = rrPcm;
        final long marcos = rrMarcos;
        final float intensidad = RR_VALORES[rrIntensidad];
        final File tmpPcm = cache("ruido_salida.pcm");
        final File tmp = cache("ruido_salida" + Mp3.extension(formato));
        final Uri[] resultado = new Uri[1];
        trabajar("Reduciendo el ruido",
                "Estoy limpiando tu audio. Si es largo puede tardar varios minutos. Mantén la "
                        + "aplicación abierta.",
                (p, c) -> {
                    try {
                        tmpPcm.delete();
                        tmp.delete();
                        LimpiarRuido.aArchivo(pcm, tmpPcm, 0, marcos, intensidad,
                                escalar(p, 0, 70), c);
                        if (formato == 2) Mp3.desdePcm(tmpPcm, 0, tmp, escalar(p, 70, 95), c);
                        else if (formato == 1) Audio.pcmAWav(tmpPcm, tmp, escalar(p, 70, 95), c);
                        else Audio.pcmAM4a(tmpPcm, tmp, escalar(p, 70, 95), c);
                        resultado[0] = Audio.guardar(this, tmp, nombre, mime, false);
                    } finally {
                        tmpPcm.delete();
                        tmp.delete();
                    }
                },
                () -> rrResultado(resultado[0], nombre, mime, "Audio con menos ruido", volverAqui),
                volverAqui);
    }

    /** Pantalla final de reducir ruido y de convertir. */
    private void rrResultado(final Uri uri, String nombre, final String mime, String titulo,
            final Runnable volverAqui) {
        final String guardado = Audio.nombreGuardado(this, uri, nombre);
        ultimaMezclaUri = uri;
        ultimaMezclaNombre = guardado;
        nuevaPantalla("Audio guardado", this::mostrarMenu);
        String t = titulo + ": se guardó una copia nueva en la carpeta Música, dentro de la "
                + "carpeta " + Audio.CARPETA + ", con el nombre " + guardado + ".";
        texto(t);
        guia("Listo. " + t);
        boton("Reproducir el audio", () -> abrirArchivo(uri, mime));
        boton("Compartir el audio", () -> compartir(uri, mime));
        botonEliminar(uri, false);
        boton("Crear un video con este audio", () -> vdUsarAudioExistente(uri, guardado));
        boton("Volver a la herramienta", volverAqui);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void rrInicio() {
        nuevaPantalla("Reducir el ruido de fondo", this::mostrarMenu);
        String t = "Vamos a bajar el ruido de fondo de una grabación de voz. Te guiaré en tres "
                + "pasos: el audio, la intensidad escuchando cómo queda, y guardar una copia. Todo "
                + "se hace en tu teléfono, sin internet.";
        texto(t);
        guia(t);
        boton("Comenzar", this::rrPasoAudio);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void rrPasoAudio() {
        nuevaPantalla("Paso 1: el audio", this::rrInicio);
        guia("Elige el audio.");
        rrBloqueAudio(this::rrPasoAudio);
        if (rrPcm != null) boton("Siguiente: intensidad", this::rrPasoAjustes);
        boton("Atrás", this::rrInicio);
    }

    private void rrPasoAjustes() {
        nuevaPantalla("Paso 2: intensidad", this::rrPasoAudio);
        guia("Elige la intensidad y escucha cómo queda.");
        rrBloqueAjustes();
        boton("Se oye bien, continuar", this::rrPasoGuardar);
        boton("Atrás", this::rrPasoAudio);
    }

    private void rrPasoGuardar() {
        nuevaPantalla("Paso 3: guardar", this::rrPasoAjustes);
        guia("Último paso. Elige el nombre y el formato, y guarda.");
        rrBloqueGuardar(this::rrPasoGuardar);
        boton("Atrás", this::rrPasoAjustes);
    }

    private void rrManual() {
        nuevaPantalla("Reducir ruido, modo manual", this::mostrarMenu);
        encabezado("Audio");
        rrBloqueAudio(this::rrManual);
        if (rrPcm != null && rrPcm.exists()) {
            encabezado("Intensidad");
            rrBloqueAjustes();
            encabezado("Guardar");
            rrBloqueGuardar(this::rrManual);
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // ELIMINAR EL RESULTADO (versión 2.7, sugerencia de DJ Cobra, de Bolivia)
    // =====================================================================

    /** Un botón para borrar el audio o el video que acaba de guardar la aplicación. */
    private void botonEliminar(final Uri uri, final boolean video) {
        if (uri == null) return;
        boton(video ? "Eliminar este video, si no te gustó" : "Eliminar este audio, si no te gustó",
                () -> preguntarEliminar(uri, video));
    }

    private void preguntarEliminar(final Uri uri, final boolean video) {
        new AlertDialog.Builder(this)
                .setTitle(video ? "¿Eliminar este video?" : "¿Eliminar este audio?")
                .setMessage("Se borra de tu teléfono la copia que acabas de guardar. No se puede "
                        + "deshacer. Tu archivo original no se toca.")
                .setPositiveButton("Eliminar", (d, w) -> eliminarResultado(uri, video))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void eliminarResultado(Uri uri, boolean video) {
        int borrados = 0;
        String falla = null;
        try {
            borrados = getContentResolver().delete(uri, null, null);
        } catch (Throwable e) {
            Registro.error("eliminar el resultado", e);
            falla = textoError(e);
        }
        if (falla != null) {
            aviso("No pude eliminarlo. " + falla);
            return;
        }
        if (uri.equals(ultimaMezclaUri)) {
            ultimaMezclaUri = null;
            ultimaMezclaNombre = null;
        }
        aviso(borrados > 0 ? (video ? "Video eliminado." : "Audio eliminado.")
                : "Ese archivo ya no estaba en el teléfono.");
        mostrarMenu();
    }

    // =====================================================================
    // IMAGEN AL FINAL DE UN VIDEO (versión 2.7, sugerencia de Ralbert, de Colombia)
    // =====================================================================

    private static final int[] FI_SEG = {2, 3, 5, 10};
    private static final String[] FI_TXT = {"2 segundos", "3 segundos", "5 segundos", "10 segundos"};

    private Uri fiUri;
    private String fiNombre;
    private Video.Info fiInfo;
    private Uri fiFoto;
    private String fiFotoNombre;
    private int fiTiempo = 1;
    private final FotoEnVideo.Ajuste fiAjuste = new FotoEnVideo.Ajuste();
    private String fiNombreSalida = "Video con imagen al final";

    private void fiCargar(final Uri u, final String nombre, final Video.Info info,
            final Runnable alTerminar, final Runnable atras) {
        fiUri = u;
        fiNombre = nombre;
        fiInfo = info;
        String base = sinExtension(nombre);
        fiNombreSalida = base.isEmpty() ? "Video con imagen al final" : base + " con imagen al final";
        alTerminar.run();
    }

    private void fiBloqueVideo(final Runnable refrescar) {
        texto(fiUri == null ? "Todavía no elegiste el video." : textoVideo(fiNombre, fiInfo));
        boton(fiUri == null ? "Elegir el video" : "Cambiar el video", () ->
                elegirVideo((u, i) -> fiCargar(u, nombreDe(u), i, refrescar, refrescar), refrescar));
    }

    private void fiBloqueImagen(final Runnable refrescar) {
        texto(fiFoto == null ? "Todavía no elegiste la imagen." : "Imagen: " + fiFotoNombre + ".");
        boton(fiFoto == null ? "Elegir la imagen" : "Cambiar la imagen", () ->
                elegirOrigenImagenes(false, uris -> {
                    fiFoto = uris.get(0);
                    fiFotoNombre = nombreDe(fiFoto);
                    fiAjuste.giro = 0;
                    aviso("Imagen elegida: " + fiFotoNombre);
                    refrescar.run();
                }));
        if (fiFoto == null || fiUri == null) return;
        ciclo("Cuánto tiempo se ve al final", FI_TXT, () -> fiTiempo, v -> fiTiempo = v);
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        final Runnable revisar = () -> fiRevisar(estado);
        ciclo("Cómo se acomoda la imagen", Video.NOMBRES_ENCUADRE, () -> fiAjuste.encuadre, v -> {
            fiAjuste.encuadre = v;
            revisar.run();
        });
        ciclo("Si rellena el cuadro, se conserva", FotoEnVideo.NOMBRES_PARTE, () -> fiAjuste.parte,
                v -> {
                    fiAjuste.parte = v;
                    revisar.run();
                });
        ciclo("Giro de la imagen", FotoEnVideo.NOMBRES_GIRO, () -> fiAjuste.giro, v -> {
            fiAjuste.giro = v;
            revisar.run();
        });
        boton("Revisar cómo queda", revisar);
        revisar.run();
    }

    /** Dice con palabras cómo queda la imagen en el cuadro del video. */
    private void fiRevisar(final TextView estado) {
        final Uri foto = fiFoto;
        final Video.Info info = fiInfo;
        final FotoEnVideo.Ajuste a = fiCopiaAjuste();
        final int id = pantallaId;
        estado.setText("Revisando cómo queda.");
        new Thread(() -> {
            String t;
            try {
                t = FotoEnVideo.comoQueda(this, foto, info, a);
            } catch (Throwable e) {
                Registro.error("revisar la imagen final de un video", e);
                t = "No pude preparar la imagen. " + textoError(e);
            }
            final String texto = t;
            runOnUiThread(() -> {
                if (id == pantallaId) estado.setText(texto);
            });
        }).start();
    }

    private FotoEnVideo.Ajuste fiCopiaAjuste() {
        FotoEnVideo.Ajuste a = new FotoEnVideo.Ajuste();
        a.encuadre = fiAjuste.encuadre;
        a.parte = fiAjuste.parte;
        a.giro = fiAjuste.giro;
        return a;
    }

    private void fiBloqueGuardar(final Runnable volverAqui) {
        if (fiFoto == null) {
            texto("Primero elige la imagen.");
            return;
        }
        texto("La imagen se verá al final del video durante " + FI_TXT[fiTiempo] + ". El video "
                + "original no se cambia: se guarda una copia nueva. Para añadir la imagen hay que "
                + "volver a comprimir el video completo, así que tarda más que un recorte. El sonido "
                + "del video se conserva; la imagen final queda sin sonido.");
        final EditText nombre = campoNombre("Nombre del video", fiNombreSalida);
        boton("Guardar el video con la imagen al final", () -> {
            fiNombreSalida = nombre.getText().toString();
            fiExportar(volverAqui);
        });
    }

    private void fiExportar(final Runnable volverAqui) {
        final Uri video = fiUri;
        final Video.Info info = fiInfo;
        final Uri foto = fiFoto;
        final FotoEnVideo.Ajuste a = fiCopiaAjuste();
        final double seg = FI_SEG[fiTiempo];
        final String tiempo = FI_TXT[fiTiempo];
        final String nombre = nombreArchivo(fiNombreSalida, "Video con imagen al final") + ".mp4";
        final File imagen = cache("fi_imagen.mp4");
        final File pcm = cache("fi_audio.pcm");
        final File m4a = cache("fi_audio.m4a");
        final File salida = cache("fi_salida.mp4");
        final Uri[] resultado = new Uri[1];
        trabajar("Poniendo la imagen al final del video",
                "Estoy añadiendo la imagen al final del video. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        pcm.delete();
                        m4a.delete();
                        FotoEnVideo.imagenAlFinal(this, video, info, foto, a, seg, imagen,
                                escalar(p, 0, 85), c);
                        boolean copia = info.audio && VideoEdicion.audioCopiable(this, video);
                        File nuevo = null;
                        if (info.audio && !copia) {
                            Audio.decodificar(this, video, pcm, escalar(p, 85, 90), c);
                            Audio.pcmAM4a(pcm, m4a, escalar(p, 90, 95), c);
                            nuevo = m4a;
                        }
                        FotoEnVideo.ponerSonido(this, imagen, video, nuevo, copia, info.giro,
                                info.seg + seg, salida, c);
                        resultado[0] = Audio.guardar(this, salida, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        imagen.delete();
                        pcm.delete();
                        m4a.delete();
                        salida.delete();
                    }
                },
                () -> videoGuardado(resultado[0], nombre,
                        " Al final del video se ve la imagen " + fiFotoNombre + " durante " + tiempo
                                + ".",
                        "Poner otra imagen al final del mismo video original",
                        () -> empezar(this::fiPasoImagen, this::fiManual)),
                volverAqui);
    }

    private void fiInicio() {
        nuevaPantalla("Poner una imagen al final de un video", this::mostrarMenu);
        String t = "Vamos a agregar una imagen al final de un video, que se queda en pantalla el "
                + "tiempo que elijas: por ejemplo un logotipo, una despedida o tu usuario. La imagen "
                + "no forma parte del video original, y se guarda una copia nueva. Te guiaré en tres "
                + "pasos: el video, la imagen y su tiempo, y guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::fiPasoVideo);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void fiPasoVideo() {
        nuevaPantalla("Paso 1: el video", this::fiInicio);
        guia("Elige el video al que quieres ponerle la imagen al final.");
        fiBloqueVideo(this::fiPasoVideo);
        if (fiUri != null) boton("Siguiente: la imagen", this::fiPasoImagen);
        boton("Atrás", this::fiInicio);
    }

    private void fiPasoImagen() {
        nuevaPantalla("Paso 2: la imagen y el tiempo", this::fiPasoVideo);
        guia("Elige la imagen, cuánto tiempo se ve y cómo se acomoda.");
        fiBloqueImagen(this::fiPasoImagen);
        if (fiFoto != null) boton("Siguiente: guardar", this::fiPasoGuardar);
        boton("Atrás", this::fiPasoVideo);
    }

    private void fiPasoGuardar() {
        nuevaPantalla("Paso 3: guardar el video", this::fiPasoImagen);
        guia("Último paso. Escribe el nombre y guarda el video.");
        fiBloqueGuardar(this::fiPasoGuardar);
        boton("Atrás", this::fiPasoImagen);
    }

    private void fiManual() {
        nuevaPantalla("Imagen al final de un video, modo manual", this::mostrarMenu);
        encabezado("Video");
        fiBloqueVideo(this::fiManual);
        if (fiUri != null) {
            encabezado("Imagen y tiempo");
            fiBloqueImagen(this::fiManual);
            encabezado("Guardar");
            fiBloqueGuardar(this::fiManual);
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // CAMBIAR EL FONDO DETRÁS DE LA PERSONA EN UN VIDEO (versión 2.8, sugerencia de Carlos, de
    // Colombia)
    // =====================================================================

    private Uri fdvUri;
    private String fdvNombre;
    private Video.Info fdvInfo;
    private Uri fdvFondo;
    private String fdvNombreSalida = "Video con fondo nuevo";
    private long fdvMomentoMs = 0;

    private void fdvCargar(final Uri u, final String nombre, final Video.Info info,
            final Runnable alTerminar) {
        fdvUri = u;
        fdvNombre = nombre;
        fdvInfo = info;
        fdvMomentoMs = 0;
        String base = sinExtension(nombre);
        fdvNombreSalida = base.isEmpty() ? "Video con fondo nuevo" : base + " con fondo nuevo";
        alTerminar.run();
    }

    private void fdvBloqueVideo(final Runnable refrescar) {
        texto(fdvUri == null ? "Todavía no elegiste el video." : textoVideo(fdvNombre, fdvInfo));
        boton(fdvUri == null ? "Elegir el video" : "Cambiar el video", () ->
                elegirVideo((u, i) -> fdvCargar(u, nombreDe(u), i, refrescar), refrescar));
    }

    private void fdvBloqueFondo(final Runnable refrescar) {
        texto(fdvFondo == null ? "Todavía no elegiste el fondo. Puede ser una foto de un parque, un "
                + "paisaje o cualquier lugar de tu galería."
                : "Fondo: " + nombreDe(fdvFondo) + ".");
        boton(fdvFondo == null ? "Elegir el fondo" : "Cambiar el fondo", () ->
                elegirOrigenImagenes(false, uris -> {
                    fdvFondo = uris.get(0);
                    refrescar.run();
                }));
    }

    private void fdvBloqueRevisar(final Runnable volverAqui) {
        if (fdvUri == null || fdvFondo == null) {
            texto("Elige el video y el fondo para poder continuar.");
            return;
        }
        texto("Para revisar, tomo un cuadro del video y le pongo el fondo. Elige de qué momento: "
                + "conviene uno donde la persona se vea bien. Ahora está en el segundo "
                + (fdvMomentoMs / 1000) + ".");
        final long total = (long) (fdvInfo.seg * 1000);
        ciclo("Momento para revisar", new String[] {"al principio", "a la cuarta parte",
            "a la mitad", "a las tres cuartas partes"}, () -> {
                if (fdvMomentoMs <= 0) return 0;
                if (fdvMomentoMs < total * 3 / 8) return 1;
                if (fdvMomentoMs < total * 5 / 8) return 2;
                return 3;
            }, v -> fdvMomentoMs = total * v / 4);
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        final ImageView vista = new ImageView(this);
        boton("Revisar cómo queda", () -> fdvRevisar(estado, vista));
        vista.setAdjustViewBounds(true);
        vista.setMaxHeight(dp(320));
        vista.setContentDescription("Vista previa de un cuadro del video con el fondo nuevo");
        contenido.addView(vista, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        boton("Describir cómo queda con Gemini", () -> conClave(() -> fdvDescribir(volverAqui),
                volverAqui));
        texto("La persona se separa del fondo dentro de tu teléfono, cuadro por cuadro, sin gastar "
                + "cuota de Gemini. Solo si pides la descripción se envía un cuadro a Google, con tu "
                + "clave.");
        texto("Para cambiar el fondo hay que volver a comprimir todo el video, y separar a la persona "
                + "en cada cuadro lleva tiempo: un video de un minuto puede tardar varios minutos. "
                + "Funciona mejor con una sola persona, de frente, cerca de la cámara y con buena "
                + "luz. El sonido se conserva y el video original no se cambia.");
        final EditText nombre = campoNombre("Nombre del video", fdvNombreSalida);
        boton("Guardar el video con el fondo nuevo", () -> {
            fdvNombreSalida = nombre.getText().toString();
            fdvExportar(volverAqui);
        });
    }

    private void fdvRevisar(final TextView estado, final ImageView vista) {
        final Uri video = fdvUri;
        final Video.Info info = fdvInfo;
        final Uri fondo = fdvFondo;
        final long us = fdvMomentoMs * 1000;
        final int id = pantallaId;
        estado.setText("Separando a la persona del fondo en un cuadro, un momento.");
        new Thread(() -> {
            String t;
            Bitmap b = null;
            try {
                FondoPerfil.Resultado r = FotoEnVideo.vistaFondo(this, video, info, fondo, us);
                t = r.explicacion;
                b = r.imagen;
            } catch (Throwable ex) {
                Registro.error("revisar el fondo de un video", ex);
                t = textoError(ex);
            }
            final String s = t;
            final Bitmap listo = b;
            runOnUiThread(() -> {
                if (id != pantallaId) return;
                estado.setText(s);
                if (listo != null) {
                    vista.setImageBitmap(listo);
                    vista.setContentDescription("Vista previa. " + s);
                }
            });
        }).start();
    }

    private void fdvDescribir(final Runnable volverAqui) {
        final Uri video = fdvUri;
        final Video.Info info = fdvInfo;
        final Uri fondo = fdvFondo;
        final long us = fdvMomentoMs * 1000;
        final String clave = claveGemini();
        final int idioma = prefs.getInt("desc_idioma", 0);
        final File jpg = cache("fondo_video_vista.jpg");
        final String[] resultado = new String[2];
        trabajar("Describiendo cómo queda",
                "Estoy preparando un cuadro del video y enviándolo a Gemini. Mantén la aplicación "
                        + "abierta.",
                (p, c) -> {
                    try {
                        FondoPerfil.Resultado r = FotoEnVideo.vistaFondo(this, video, info, fondo, us);
                        resultado[1] = r.explicacion;
                        try (FileOutputStream os = new FileOutputStream(jpg)) {
                            r.imagen.compress(Bitmap.CompressFormat.JPEG, 90, os);
                        }
                        r.imagen.recycle();
                        p.porcentaje(40);
                        resultado[0] = Gemini.describirRecorte(this, Uri.fromFile(jpg), clave,
                                Gemini.orden(clave, true), idioma, c);
                        p.porcentaje(100);
                    } finally {
                        jpg.delete();
                    }
                },
                () -> {
                    nuevaPantalla("Así queda el video", volverAqui);
                    TextView t = texto(resultado[0]);
                    texto(resultado[1]);
                    boton("Guardar el video", () -> fdvExportar(volverAqui));
                    boton("Cambiar el video, el fondo o el momento", volverAqui);
                    enfocarVista(t);
                }, volverAqui);
    }

    private void fdvExportar(final Runnable volverAqui) {
        final Uri video = fdvUri;
        final Video.Info info = fdvInfo;
        final Uri fondo = fdvFondo;
        final String fondoNombre = nombreDe(fdvFondo);
        final String nombre = nombreArchivo(fdvNombreSalida, "Video con fondo nuevo") + ".mp4";
        final File imagen = cache("fdv_imagen.mp4");
        final File pcm = cache("fdv_audio.pcm");
        final File m4a = cache("fdv_audio.m4a");
        final File salida = cache("fdv_salida.mp4");
        final Uri[] resultado = new Uri[1];
        final int[] encontrada = new int[1];
        trabajar("Cambiando el fondo del video",
                "Estoy separando a la persona del fondo en cada cuadro y volviendo a comprimir el "
                        + "video. Puede tardar varios minutos. Mantén la aplicación abierta.",
                (p, c) -> {
                    try {
                        pcm.delete();
                        m4a.delete();
                        encontrada[0] = FotoEnVideo.cambiarFondo(this, video, info, fondo, imagen,
                                escalar(p, 0, 88), c);
                        boolean copia = info.audio && VideoEdicion.audioCopiable(this, video);
                        File nuevo = null;
                        if (info.audio && !copia) {
                            Audio.decodificar(this, video, pcm, escalar(p, 88, 92), c);
                            Audio.pcmAM4a(pcm, m4a, escalar(p, 92, 96), c);
                            nuevo = m4a;
                        }
                        FotoEnVideo.ponerSonido(this, imagen, video, nuevo, copia, info.giro,
                                info.seg, salida, c);
                        resultado[0] = Audio.guardar(this, salida, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        imagen.delete();
                        pcm.delete();
                        m4a.delete();
                        salida.delete();
                    }
                },
                () -> videoGuardado(resultado[0], nombre,
                        " Puse el fondo " + fondoNombre + " detrás de la persona. La encontré en "
                                + encontrada[0] + " de cada 100 cuadros; en los demás se ve solo el "
                                + "fondo nuevo.",
                        "Probar con otro fondo en el mismo video",
                        () -> empezar(this::fdvPasoFondo, this::fdvManual)),
                volverAqui);
    }

    private void fdvInicio() {
        nuevaPantalla("Cambiar el fondo detrás de la persona en un video", this::mostrarMenu);
        String t = "Vamos a cambiar lo que está detrás de la persona en un video, por ejemplo poner "
                + "un parque o un paisaje. La persona se separa del fondo dentro de tu teléfono, "
                + "cuadro por cuadro. Funciona mejor con una sola persona, de frente y con buena "
                + "luz, y tarda: puede ser varios minutos por cada minuto de video. Te guiaré en tres "
                + "pasos: el video, el fondo, y revisar y guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::fdvPasoVideo);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void fdvPasoVideo() {
        nuevaPantalla("Paso 1: el video", this::fdvInicio);
        guia("Elige el video.");
        fdvBloqueVideo(this::fdvPasoVideo);
        if (fdvUri != null) boton("Siguiente: el fondo", this::fdvPasoFondo);
        boton("Atrás", this::fdvInicio);
    }

    private void fdvPasoFondo() {
        nuevaPantalla("Paso 2: el fondo", this::fdvPasoVideo);
        guia("Elige el fondo.");
        fdvBloqueFondo(this::fdvPasoFondo);
        if (fdvUri != null && fdvFondo != null) {
            boton("Siguiente: revisar y guardar", this::fdvPasoGuardar);
        }
        boton("Atrás", this::fdvPasoVideo);
    }

    private void fdvPasoGuardar() {
        nuevaPantalla("Paso 3: revisar y guardar", this::fdvPasoFondo);
        guia("Último paso. Revisa cómo queda y guarda el video.");
        fdvBloqueRevisar(this::fdvPasoGuardar);
        boton("Atrás", this::fdvPasoFondo);
    }

    private void fdvManual() {
        nuevaPantalla("Fondo detrás de la persona en un video, modo manual", this::mostrarMenu);
        encabezado("Video");
        fdvBloqueVideo(this::fdvManual);
        encabezado("Fondo");
        fdvBloqueFondo(this::fdvManual);
        encabezado("Revisar y guardar");
        fdvBloqueRevisar(this::fdvManual);
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // REDUCIR EL RUIDO DE FONDO DE UN VIDEO, SIN VOLVER A COMPRIMIR LA IMAGEN (versión 2.7)
    // =====================================================================

    private Uri nvUri;
    private String nvNombre;
    private Video.Info nvInfo;
    private File nvPcm;
    private long nvMarcos;
    private int nvIntensidad = 1;
    private long nvDesde = 0;
    private boolean nvPreparando = false;
    private String nvNombreSalida = "Video con menos ruido";

    private void nvCargar(final Uri u, final String nombre, final Video.Info info,
            final Runnable alTerminar, final Runnable atras) {
        if (!info.audio) {
            aviso("Este video no tiene sonido, así que no hay ruido que reducir.");
            atras.run();
            return;
        }
        final File pcm = cache("ruido_video.pcm");
        leerSonido(u, info, pcm, () -> {
            nvUri = u;
            nvNombre = nombre;
            nvInfo = info;
            nvPcm = pcm;
            nvMarcos = pcm.length() / Audio.BYTES_MARCO;
            nvDesde = 0;
            String base = sinExtension(nombre);
            nvNombreSalida = base.isEmpty() ? "Video con menos ruido" : base + " con menos ruido";
            alTerminar.run();
        }, atras);
    }

    private void nvBloqueVideo(final Runnable refrescar) {
        texto(nvUri == null ? "Todavía no elegiste el video." : textoVideo(nvNombre, nvInfo));
        boton(nvUri == null ? "Elegir el video" : "Cambiar el video", () ->
                elegirVideo((u, i) -> nvCargar(u, nombreDe(u), i, refrescar, refrescar), refrescar));
    }

    private void nvBloqueAjustes() {
        texto("Funciona mejor con voz hablada y con ruidos parejos: ventilador, aire, zumbido o "
                + "calle. No está pensada para música: puede dañarla.");
        ciclo("Intensidad", RR_TXT, () -> nvIntensidad, v -> nvIntensidad = v);
        final TextView estado = texto("");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boton("Escuchar 10 segundos con menos ruido", () -> nvOir(estado, true));
        boton("Escuchar esos mismos 10 segundos sin cambios", () -> nvOir(estado, false));
        boton("Pasar a los siguientes 10 segundos", () -> {
            detenerVista();
            nvDesde += 10L * Audio.HZ;
            if (nvDesde >= nvMarcos) nvDesde = 0;
            estado.setText("La muestra empieza ahora en " + textoDuracion(nvDesde / Audio.HZ) + ".");
        });
        boton("Detener", () -> {
            detenerVista();
            estado.setText("Detenido.");
        });
    }

    private void nvOir(final TextView estado, final boolean limpio) {
        if (nvPreparando || nvPcm == null) return;
        if (tts != null) tts.stop();
        detenerVista();
        final int id = pantallaId;
        final File pcm = nvPcm;
        final long desde = nvDesde;
        final float intensidad = RR_VALORES[nvIntensidad];
        nvPreparando = true;
        estado.setText(limpio ? "Preparando la muestra." : "Escuchando sin cambios.");
        new Thread(() -> {
            short[] datos = null;
            String falla = null;
            try {
                if (limpio) {
                    // La red se acostumbra al ruido con los 2 segundos anteriores.
                    long antes = Math.min(desde, 2L * Audio.HZ);
                    File muestra = cache("ruido_video_muestra.pcm");
                    LimpiarRuido.aArchivo(pcm, muestra, desde - antes, desde + 10L * Audio.HZ,
                            intensidad, null, null);
                    datos = Audio.tramo(muestra, antes, 10);
                    muestra.delete();
                } else {
                    datos = Audio.tramo(pcm, desde, 10);
                }
            } catch (Throwable e) {
                Registro.error("la muestra de reducción de ruido de un video", e);
                falla = textoError(e);
            }
            final short[] d = datos;
            final String f = falla;
            runOnUiThread(() -> {
                nvPreparando = false;
                if (id != pantallaId) return;
                if (f != null) {
                    estado.setText("No pude preparar la muestra. " + f);
                    return;
                }
                estado.setText(limpio ? "Escuchando con menos ruido." : "Escuchando sin cambios.");
                reproducir(d, () -> {
                    if (id == pantallaId) estado.setText("Terminó la muestra.");
                });
            });
        }).start();
    }

    private void nvBloqueGuardar(final Runnable volverAqui) {
        texto("Se guarda una copia nueva del video: el original no se cambia. La imagen no se vuelve "
                + "a comprimir, así que conserva su calidad, y solo se cambia el sonido.");
        final EditText nombre = campoNombre("Nombre del video", nvNombreSalida);
        boton("Guardar una copia del video con menos ruido", () -> {
            nvNombreSalida = nombre.getText().toString();
            nvExportar(volverAqui);
        });
    }

    private void nvExportar(final Runnable volverAqui) {
        detenerVista();
        final Uri video = nvUri;
        final File pcm = nvPcm;
        final long marcos = nvMarcos;
        final int giro = nvInfo.giro;
        final float intensidad = RR_VALORES[nvIntensidad];
        final String nivel = RR_TXT[nvIntensidad];
        final String nombre = nombreArchivo(nvNombreSalida, "Video con menos ruido") + ".mp4";
        final File tmp = cache("nv_salida.mp4");
        final File tmpPcm = cache("nv_audio.pcm");
        final File m4a = cache("nv_audio.m4a");
        final Uri[] resultado = new Uri[1];
        trabajar("Reduciendo el ruido del video",
                "Estoy limpiando el sonido y guardando una copia del video. La imagen no se vuelve "
                        + "a comprimir. Si es largo puede tardar varios minutos. Mantén la "
                        + "aplicación abierta.",
                (p, c) -> {
                    try {
                        tmpPcm.delete();
                        m4a.delete();
                        tmp.delete();
                        LimpiarRuido.aArchivo(pcm, tmpPcm, 0, marcos, intensidad,
                                escalar(p, 0, 60), c);
                        Audio.pcmAM4a(tmpPcm, m4a, escalar(p, 60, 70), c);
                        tmpPcm.delete();
                        VideoEdicion.copiar(this, video, m4a, false, giro, 0, Long.MAX_VALUE, 1.0,
                                tmp, escalar(p, 70, 95), c);
                        resultado[0] = Audio.guardar(this, tmp, nombre, "video/mp4", true);
                        p.porcentaje(100);
                    } finally {
                        tmp.delete();
                        tmpPcm.delete();
                        m4a.delete();
                    }
                },
                () -> videoGuardado(resultado[0], nombre,
                        " Se redujo el ruido con intensidad " + nivel + ". La imagen no se volvió a "
                                + "comprimir, así que conserva su calidad.",
                        "Probar otra intensidad con el mismo video",
                        () -> empezar(this::nvPasoAjustes, this::nvManual)),
                volverAqui);
    }

    private void nvInicio() {
        nuevaPantalla("Reducir el ruido de fondo de un video", this::mostrarMenu);
        String t = "Vamos a bajar el ruido de fondo del sonido de un video. Funciona mejor con voz "
                + "hablada. Todo se hace en tu teléfono, sin internet, la imagen no se vuelve a "
                + "comprimir y se guarda una copia nueva: tu video original no se cambia. Te guiaré "
                + "en tres pasos: el video, la intensidad escuchando cómo queda, y guardar.";
        texto(t);
        guia(t);
        boton("Comenzar", this::nvPasoVideo);
        boton("Volver al menú", this::mostrarMenu);
    }

    private void nvPasoVideo() {
        nuevaPantalla("Paso 1: el video", this::nvInicio);
        guia("Elige el video al que quieres bajarle el ruido.");
        nvBloqueVideo(this::nvPasoVideo);
        if (nvUri != null) boton("Siguiente: intensidad", this::nvPasoAjustes);
        boton("Atrás", this::nvInicio);
    }

    private void nvPasoAjustes() {
        nuevaPantalla("Paso 2: intensidad", this::nvPasoVideo);
        guia("Elige la intensidad y escucha cómo queda.");
        nvBloqueAjustes();
        boton("Se oye bien, continuar", this::nvPasoGuardar);
        boton("Atrás", this::nvPasoVideo);
    }

    private void nvPasoGuardar() {
        nuevaPantalla("Paso 3: guardar", this::nvPasoAjustes);
        guia("Último paso. Escribe el nombre y guarda una copia del video con menos ruido.");
        nvBloqueGuardar(this::nvPasoGuardar);
        boton("Atrás", this::nvPasoAjustes);
    }

    private void nvManual() {
        nuevaPantalla("Reducir el ruido de un video, modo manual", this::mostrarMenu);
        encabezado("Video");
        nvBloqueVideo(this::nvManual);
        if (nvUri != null && nvPcm != null && nvPcm.exists()) {
            encabezado("Intensidad");
            nvBloqueAjustes();
            encabezado("Guardar");
            nvBloqueGuardar(this::nvManual);
        }
        boton("Volver al menú", this::mostrarMenu);
    }

    // =====================================================================
    // REVISAR UN VIDEO PARA INSTAGRAM Y FACEBOOK (versión 2.7, sugerencia de Fernando,
    // de Argentina)
    // =====================================================================

    private Uri igUri;
    private String igNombre;
    private Video.Info igInfo;
    private String igInicioTxt = "";
    private String igMarcas = "";
    private String igTextoPantalla = "";
    private String igBordes = "";
    private String igTitulo = "";
    private String igDescripcion = "";
    private String igEtiquetas = "";
    private boolean igHayGemini = false;

    private void igAbrir(Uri u, String nombre, Video.Info info) {
        igUri = u;
        igNombre = nombre;
        igInfo = info;
        igHayGemini = false;
        igInicioTxt = "";
        igMarcas = "";
        igTextoPantalla = "";
        igBordes = "";
        igTitulo = "";
        igDescripcion = "";
        igEtiquetas = "";
        igPantalla();
    }

    private void igInicio() {
        nuevaPantalla("Revisar un video para Instagram y Facebook", this::mostrarMenu);
        String t = "Revisamos si tu video cumple lo que Instagram y Facebook piden para poder "
                + "recomendarlo a personas que no te siguen: duración, formato vertical, calidad, "
                + "sonido y más. Si algo no cumple, te llevo a la herramienta que lo arregla. Ningún "
                + "ajuste garantiza que lo recomienden.";
        texto(t);
        guia(t);
        boton("Elegir el video", () -> elegirVideo((u, i) -> igAbrir(u, nombreDe(u), i),
                this::igInicio));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void igManual() {
        if (igUri != null) igPantalla();
        else igInicio();
    }

    private void igPantalla() {
        nuevaPantalla("Revisar para Instagram y Facebook", this::mostrarMenu);
        final Uri u = igUri;
        final String nombre = igNombre;
        final Video.Info info = igInfo;
        texto(textoVideo(nombre, info));
        encabezado("Lo que la aplicación revisa sola");
        // Medidas del video tal como se ve (con el giro aplicado).
        final boolean girado = info.giro == 90 || info.giro == 270;
        final int vw = girado ? info.alto : info.ancho;
        final int vh = girado ? info.ancho : info.alto;
        final StringBuilder resumen = new StringBuilder();

        // Duración
        if (info.seg > 180) {
            String t = "Ojo. Dura " + textoDuracion(Math.round(info.seg)) + ". Instagram no recomienda "
                    + "a personas nuevas los Reels de más de 3 minutos.";
            texto(t);
            resumen.append(t).append(' ');
            boton("Dividirlo en partes", () -> dvAbrir(u, nombre, info));
        } else if (info.seg < 3) {
            String t = "Ojo. Dura menos de 3 segundos, y un Reel dura como mínimo 3.";
            texto(t);
            resumen.append(t).append(' ');
        } else {
            String t = "Bien. Dura " + textoDuracion(Math.round(info.seg)) + ", dentro de los 3 "
                    + "minutos que Instagram admite para recomendar a personas nuevas.";
            texto(t);
            resumen.append(t).append(' ');
        }

        // Formato
        if (vw > 0 && vh > 0) {
            if (vh > vw) {
                String t = "Bien. Es vertical, " + vw + " por " + vh + " píxeles. Instagram dice que "
                        + "los Reels verticales, de formato 9 por 16, tienen más probabilidad de ser "
                        + "recomendados.";
                texto(t);
                resumen.append(t).append(' ');
            } else {
                String t = "Ojo. Es " + (vw == vh ? "cuadrado" : "horizontal") + ", " + vw + " por "
                        + vh + " píxeles. Instagram dice que los Reels verticales, de formato 9 por "
                        + "16, tienen más probabilidad de ser recomendados. Al pasarlo a vertical, "
                        + "elige la opción que llena la pantalla: recorta los lados, pero evita las "
                        + "franjas, porque Instagram muestra menos los videos con bordes.";
                texto(t);
                resumen.append(t).append(' ');
                boton("Pasarlo a vertical", () -> hvAbrir(u, nombre, info));
            }
            // Calidad de imagen
            int corto = Math.min(vw, vh);
            if (corto < 720) {
                String t = "Ojo. La imagen es de baja resolución, el lado corto mide " + corto
                        + " píxeles, y Instagram muestra menos los videos de baja resolución. Si "
                        + "puedes, usa el video original, sin pasarlo por WhatsApp ni por otras "
                        + "aplicaciones que lo reducen. Esta aplicación considera baja una imagen "
                        + "de menos de 720 píxeles de lado corto.";
                texto(t);
                resumen.append(t).append(' ');
            } else {
                String t = "Bien. La resolución es suficiente, el lado corto mide " + corto
                        + " píxeles.";
                texto(t);
                resumen.append(t).append(' ');
            }
        }

        // Sonido
        if (info.audio) {
            String t = "Bien. Tiene sonido.";
            texto(t);
            resumen.append(t).append(' ');
        } else {
            String t = "Ojo. No tiene sonido, y Instagram muestra menos los videos sin audio.";
            texto(t);
            resumen.append(t).append(' ');
            boton("Agregarle un audio", () -> {
                avUsarVideo(u, nombre, info);
                aviso("Video elegido: " + nombre);
                empezar(this::avPasoAudio, this::avManual);
            });
        }
        guia("Revisión lista. " + resumen);

        encabezado("Lo que debes cuidar tú");
        texto("Contenido original. Instagram y Facebook dan prioridad a lo que tú grabaste o "
                + "creaste. Si usas clips de otras personas, deben llevar algo nuevo tuyo, como "
                + "información o análisis. Los videos que son casi copia de otro, con cambios "
                + "menores como un borde, subtítulos o un crédito, se recomiendan menos.");
        texto("Sin marcas de agua de otras aplicaciones, como TikTok o CapCut.");
        texto("Los primeros 3 segundos. Es donde la gente decide si sigue viendo: pon ahí lo más "
                + "interesante, y evita las introducciones largas.");
        texto("Antes de publicar en Instagram, abre Estado de la cuenta en la configuración: ahí "
                + "dice si tu cuenta o tu video pueden recomendarse.");

        encabezado("Revisión con Gemini");
        if (!igHayGemini) {
            texto("Gemini mira el video y te dice cómo es el inicio, si se ven marcas de agua, "
                    + "mucho texto o bordes, y propone un título, una descripción y etiquetas. Se "
                    + "envía el video a Google con tu clave, igual que al describirlo: no lo uses "
                    + "con videos privados. Puede equivocarse.");
        } else {
            texto("Primeros 3 segundos: " + igInicioTxt);
            texto("Marcas de agua: " + igMarcas);
            texto("Texto en pantalla: " + igTextoPantalla);
            texto("Bordes: " + igBordes);
            encabezado("Texto para publicar");
            texto("Título: " + igTitulo);
            texto("Descripción: " + igDescripcion);
            texto("Etiquetas: " + igEtiquetas);
            final String publicable = igTitulo + "\n\n" + igDescripcion + "\n\n" + igEtiquetas;
            boton("Copiar el texto para publicar", () -> copiarTexto("Texto para publicar", publicable));
            boton("Compartir el texto para publicar", () -> compartirTexto(publicable));
        }
        claveBloque(this::igPantalla);
        boton(igHayGemini ? "Revisar otra vez con Gemini" : "Revisar con Gemini", () ->
                conClave(this::igGemini, this::igPantalla));
        boton("Reproducir el video", () -> abrirArchivo(u, "video/*"));
        boton("Elegir otro video", () -> elegirVideo((v, i) -> igAbrir(v, nombreDe(v), i),
                this::igPantalla));
        boton("Volver al menú", this::mostrarMenu);
    }

    private void igGemini() {
        final String clave = claveGemini();
        final Uri video = igUri;
        final int idioma = prefs.getInt("desc_idioma", 0);
        // Si el video ya se describió, Gemini ya lo tiene y no hace falta volver a enviarlo.
        final JSONArray previo = dxUri != null && dxUri.equals(video) && dxContenidos.length() > 0
                ? dxContenidos : null;
        String tipo = null;
        try {
            tipo = getContentResolver().getType(video);
        } catch (Exception ignorada) {
            // se usa MP4
        }
        final String mime = tipo != null && tipo.startsWith("video/") ? tipo : "video/mp4";
        final String[] r = new String[1];
        trabajar("Revisando el video para Instagram y Facebook",
                "Primero envío el video a Google, si hace falta, y después Gemini lo mira. Puede "
                        + "tardar varios minutos. Mantén la aplicación abierta.",
                (p, c) -> {
                    JSONObject subido = previo == null
                            ? Gemini.subirVideo(this, video, mime, clave, p, c) : null;
                    r[0] = Gemini.revisarParaRedes(clave, Gemini.orden(clave, false), subido,
                            previo, idioma, c);
                    p.porcentaje(100);
                },
                () -> igLeer(r[0]), this::igPantalla);
    }

    private void igLeer(String respuesta) {
        try {
            int a = respuesta.indexOf('{');
            int b = respuesta.lastIndexOf('}');
            JSONObject j = new JSONObject(respuesta.substring(a, b + 1));
            igInicioTxt = j.optString("inicio", "").trim();
            igMarcas = j.optString("marcas", "").trim();
            igTextoPantalla = j.optString("texto", "").trim();
            igBordes = j.optString("bordes", "").trim();
            igTitulo = j.optString("titulo", "").trim();
            igDescripcion = j.optString("descripcion", "").trim();
            JSONArray et = j.optJSONArray("etiquetas");
            StringBuilder sb = new StringBuilder();
            if (et != null) {
                for (int i = 0; i < et.length(); i++) {
                    String e = et.optString(i, "").trim();
                    if (e.isEmpty()) continue;
                    if (!e.startsWith("#")) e = "#" + e.replace(" ", "");
                    if (sb.length() > 0) sb.append(' ');
                    sb.append(e);
                }
            } else {
                sb.append(j.optString("etiquetas", "").trim());
            }
            igEtiquetas = sb.toString();
            igHayGemini = !igInicioTxt.isEmpty() || !igTitulo.isEmpty();
        } catch (Exception e) {
            igHayGemini = false;
            aviso("No pude entender la respuesta de Gemini. Inténtalo de nuevo.");
        }
        focoTitulo = null;
        igPantalla();
    }
}
