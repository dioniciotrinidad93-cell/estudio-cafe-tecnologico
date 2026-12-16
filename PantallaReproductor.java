package com.cafetecnologico.estudio;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * Reproductor de audio y video dentro de la aplicación (versión 2.6). Al cerrarlo se vuelve a la
 * pantalla donde se estaba. Todos sus controles son botones con nombre, para lector de pantalla.
 */
public class PantallaReproductor extends Activity {

    static final String NOMBRE = "nombre";

    private final Handler reloj = new Handler(Looper.getMainLooper());
    private MediaPlayer mp;
    private boolean preparado;
    private boolean terminado;
    private boolean moviendo;
    private int posicion;
    private int velocidad = 1;
    private static final float[] VELOCIDADES = {0.75f, 1f, 1.25f, 1.5f, 2f};
    private static final String[] VELOCIDADES_TXT = {"0,75", "normal", "1,25", "1,5", "2"};

    private Uri uri;
    private String mime;
    private TextView estado;
    private TextView tiempo;
    private Button botonTocar;
    private Button botonVelocidad;
    private SeekBar barra;
    private SurfaceView imagen;
    private AudioManager audio;
    private AudioFocusRequest foco;

    private final Runnable tic = new Runnable() {
        @Override
        public void run() {
            actualizarTiempo();
            reloj.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle guardado) {
        int tema = getSharedPreferences("estudio", MODE_PRIVATE).getInt("tema", 0);
        if (tema == 1) setTheme(android.R.style.Theme_DeviceDefault_Light);
        else if (tema == 2) setTheme(android.R.style.Theme_DeviceDefault);
        super.onCreate(guardado);
        setTitle("Reproductor");
        uri = getIntent().getData();
        mime = getIntent().getType();
        if (uri == null) {
            finish();
            return;
        }
        if (mime == null) mime = "audio/*";
        boolean video = mime.startsWith("video/");
        String nombre = getIntent().getStringExtra(NOMBRE);
        if (guardado != null) {
            posicion = guardado.getInt("posicion", 0);
            velocidad = guardado.getInt("velocidad", 1);
        }

        ScrollView scroll = new ScrollView(this);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        c.setPadding(p, p, p, p);
        scroll.addView(c);
        setContentView(scroll);

        TextView titulo = texto(c, (video ? "Video: " : "Audio: ")
                + (nombre == null ? "archivo" : nombre));
        titulo.setTextSize(20);
        titulo.setAccessibilityHeading(true);

        if (video) {
            LinearLayout marco = new LinearLayout(this);
            marco.setGravity(Gravity.CENTER);
            imagen = new SurfaceView(this);
            imagen.setContentDescription("Imagen del video");
            marco.addView(imagen, new LinearLayout.LayoutParams(dp(240), dp(180)));
            c.addView(marco, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            imagen.getHolder().addCallback(new SurfaceHolder.Callback() {
                @Override
                public void surfaceCreated(SurfaceHolder h) {
                    if (mp != null) mp.setDisplay(h);
                }

                @Override
                public void surfaceChanged(SurfaceHolder h, int f, int w, int alto) {
                    // nada
                }

                @Override
                public void surfaceDestroyed(SurfaceHolder h) {
                    if (mp != null) mp.setDisplay(null);
                }
            });
        }

        estado = texto(c, "Preparando.");
        estado.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        botonTocar = boton(c, "Reproducir", this::alternar);
        boton(c, "Retroceder 10 segundos", () -> saltar(-10000));
        boton(c, "Avanzar 10 segundos", () -> saltar(10000));
        boton(c, "Volver al principio", () -> ir(0));
        tiempo = texto(c, "");
        barra = new SeekBar(this);
        barra.setContentDescription("Posición de la reproducción");
        barra.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int v, boolean delUsuario) {
                if (delUsuario) ir(v * 1000);
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
                moviendo = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
                moviendo = false;
            }
        });
        c.addView(barra);
        botonVelocidad = boton(c, "", this::cambiarVelocidad);
        botonVelocidad.setText("Velocidad: " + VELOCIDADES_TXT[velocidad]);
        boton(c, "Compartir", this::compartir);
        boton(c, "Abrir con otra aplicación", this::abrirFuera);
        boton(c, "Cerrar el reproductor", this::finish);

        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        preparar();
    }

    private void preparar() {
        AudioAttributes atributos = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
        foco = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(atributos)
                .setOnAudioFocusChangeListener(cambio -> {
                    if (cambio == AudioManager.AUDIOFOCUS_LOSS
                            || cambio == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) pausar();
                })
                .build();
        try {
            mp = new MediaPlayer();
            mp.setAudioAttributes(atributos);
            mp.setDataSource(this, uri);
            if (imagen != null && imagen.getHolder().getSurface().isValid()) {
                mp.setDisplay(imagen.getHolder());
            }
            mp.setOnPreparedListener(m -> {
                preparado = true;
                barra.setMax(Math.max(1, m.getDuration() / 1000));
                if (posicion > 0) m.seekTo(posicion);
                actualizarTiempo();
                estado.setText("Listo. Dura " + hablado(m.getDuration())
                        + ". Toca Reproducir.");
            });
            mp.setOnVideoSizeChangedListener((m, ancho, alto) -> {
                if (imagen == null || ancho <= 0 || alto <= 0) return;
                int maxAncho = getResources().getDisplayMetrics().widthPixels - dp(32);
                double escala = Math.min(maxAncho / (double) ancho, dp(320) / (double) alto);
                ViewGroup.LayoutParams lp = imagen.getLayoutParams();
                lp.width = (int) (ancho * escala);
                lp.height = (int) (alto * escala);
                imagen.setLayoutParams(lp);
            });
            mp.setOnCompletionListener(m -> {
                terminado = true;
                detenido();
                estado.setText("Terminó.");
            });
            mp.setOnErrorListener((m, que, extra) -> {
                fallo(que + ", " + extra);
                return true;
            });
            mp.prepareAsync();
        } catch (Exception e) {
            fallo(String.valueOf(e.getMessage()));
        }
    }

    private void fallo(String detalle) {
        preparado = false;
        Registro.error("el reproductor", "No se pudo reproducir: " + detalle);
        estado.setText("No pude reproducir este archivo aquí. Prueba con Abrir con otra aplicación.");
    }

    private void alternar() {
        if (!preparado) return;
        if (mp.isPlaying()) {
            pausar();
            estado.setText("En pausa en " + hablado(mp.getCurrentPosition()) + ".");
            return;
        }
        if (audio.requestAudioFocus(foco) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return;
        if (terminado) {
            mp.seekTo(0);
            terminado = false;
        }
        try {
            mp.setPlaybackParams(mp.getPlaybackParams().setSpeed(VELOCIDADES[velocidad]));
        } catch (Exception ignorada) {
            // algunos teléfonos no cambian la velocidad
        }
        mp.start();
        botonTocar.setText("Pausar");
        estado.setText("");
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        reloj.removeCallbacks(tic);
        reloj.post(tic);
    }

    private void detenido() {
        botonTocar.setText("Reproducir");
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        reloj.removeCallbacks(tic);
        actualizarTiempo();
    }

    private void pausar() {
        if (preparado && mp.isPlaying()) {
            mp.pause();
            detenido();
        }
    }

    private void saltar(int ms) {
        if (!preparado) return;
        ir(mp.getCurrentPosition() + ms);
    }

    private void ir(int ms) {
        if (!preparado) return;
        int destino = Math.max(0, Math.min(ms, mp.getDuration()));
        terminado = false;
        mp.seekTo(destino, MediaPlayer.SEEK_CLOSEST);
        posicion = destino;
        tiempo.setText("Va en " + hablado(destino) + " de " + hablado(mp.getDuration()) + ".");
        if (!mp.isPlaying()) estado.setText("En " + hablado(destino) + ".");
    }

    private void cambiarVelocidad() {
        velocidad = (velocidad + 1) % VELOCIDADES.length;
        botonVelocidad.setText("Velocidad: " + VELOCIDADES_TXT[velocidad]);
        if (preparado && mp.isPlaying()) {
            try {
                mp.setPlaybackParams(mp.getPlaybackParams().setSpeed(VELOCIDADES[velocidad]));
            } catch (Exception ignorada) {
                // algunos teléfonos no cambian la velocidad
            }
        }
    }

    private void actualizarTiempo() {
        if (!preparado) return;
        int va = terminado ? mp.getDuration() : mp.getCurrentPosition();
        if (!moviendo) barra.setProgress(va / 1000);
        tiempo.setText("Va en " + hablado(va) + " de " + hablado(mp.getDuration()) + ".");
    }

    private static String hablado(int ms) {
        int s = Math.max(0, ms / 1000);
        int h = s / 3600;
        int m = s / 60 % 60;
        int seg = s % 60;
        String t = seg + (seg == 1 ? " segundo" : " segundos");
        if (m > 0) t = m + (m == 1 ? " minuto " : " minutos ") + t;
        if (h > 0) t = h + (h == 1 ? " hora " : " horas ") + t;
        return t;
    }

    private void compartir() {
        pausar();
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType(mime);
        i.putExtra(Intent.EXTRA_STREAM, uri);
        i.setClipData(ClipData.newRawUri("", uri));
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(Intent.createChooser(i, "Compartir"));
        } catch (ActivityNotFoundException e) {
            estado.setText("No encontré una aplicación para compartirlo.");
        }
    }

    private void abrirFuera() {
        pausar();
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(uri, mime);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            estado.setText("No encontré otra aplicación para reproducirlo.");
        }
    }

    @Override
    protected void onPause() {
        if (preparado) posicion = mp.getCurrentPosition();
        pausar();
        super.onPause();
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putInt("posicion", posicion);
        b.putInt("velocidad", velocidad);
    }

    @Override
    protected void onDestroy() {
        reloj.removeCallbacks(tic);
        if (mp != null) {
            mp.release();
            mp = null;
        }
        preparado = false;
        if (audio != null && foco != null) audio.abandonAudioFocusRequest(foco);
        super.onDestroy();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView texto(LinearLayout c, String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(16);
        t.setPadding(0, dp(8), 0, dp(8));
        c.addView(t);
        return t;
    }

    private Button boton(LinearLayout c, String s, Runnable accion) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setOnClickListener(v -> accion.run());
        c.addView(b);
        return b;
    }
}
