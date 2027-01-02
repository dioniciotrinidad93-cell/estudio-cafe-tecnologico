package com.cafetecnologico.estudio;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.MediaRecorder;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.WindowManager;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Grabadora de pantalla (versión 2.19). Graba lo que se ve y, si se quiere, el micrófono. */
public class ServicioPantalla extends Service {

    private static final String CANAL = "pantalla";
    private static final int ID_AVISO = 2190;
    private static final String DETENER = "com.cafetecnologico.estudio.DETENER_PANTALLA";

    /** Lo que mira la pantalla de la aplicación. */
    static volatile boolean grabando = false;
    static volatile boolean guardando = false;
    static volatile Uri resultado;
    static volatile String nombre;
    static volatile String error;
    /** Se llama en el hilo principal cuando la grabación termina. */
    static Runnable alTerminar;

    private MediaProjection proyeccion;
    private MediaRecorder grabador;
    private VirtualDisplay pantalla;
    private File archivo;

    static void iniciar(Context c, int codigo, Intent permiso, boolean microfono) {
        resultado = null;
        error = null;
        Intent i = new Intent(c, ServicioPantalla.class);
        i.putExtra("codigo", codigo);
        i.putExtra("permiso", permiso);
        i.putExtra("microfono", microfono);
        c.startForegroundService(i);
    }

    static void detener(Context c) {
        if (!grabando) return;
        c.startService(new Intent(c, ServicioPantalla.class).setAction(DETENER));
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @SuppressWarnings("deprecation")
    @Override
    public int onStartCommand(Intent intent, int flags, int id) {
        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (DETENER.equals(intent.getAction())) {
            terminar();
            return START_NOT_STICKY;
        }
        if (grabando) return START_NOT_STICKY;
        boolean microfono = intent.getBooleanExtra("microfono", false);
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel(CANAL, "Grabación de pantalla",
                    NotificationManager.IMPORTANCE_LOW));
            PendingIntent parar = PendingIntent.getService(this, 0,
                    new Intent(this, ServicioPantalla.class).setAction(DETENER),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Notification n = new Notification.Builder(this, CANAL)
                    .setSmallIcon(android.R.drawable.presence_video_online)
                    .setContentTitle("Grabando la pantalla")
                    .setContentText("Toca para detener y guardar.")
                    .setContentIntent(parar)
                    .addAction(new Notification.Action.Builder(null, "Detener y guardar", parar)
                            .build())
                    .setOngoing(true)
                    .build();
            int tipo = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION;
            if (microfono && Build.VERSION.SDK_INT >= 30) {
                tipo |= ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
            }
            startForeground(ID_AVISO, n, tipo);

            MediaProjectionManager mpm =
                    (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
            Intent permiso = intent.getParcelableExtra("permiso");
            proyeccion = mpm.getMediaProjection(
                    intent.getIntExtra("codigo", Activity.RESULT_CANCELED), permiso);
            proyeccion.registerCallback(new MediaProjection.Callback() {
                @Override
                public void onStop() {
                    terminar();
                }
            }, new Handler(Looper.getMainLooper()));

            DisplayMetrics m = new DisplayMetrics();
            ((WindowManager) getSystemService(WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(m);
            double f = Math.min(1.0, 1280.0 / Math.max(m.widthPixels, m.heightPixels));
            int w = Math.max(16, (int) (m.widthPixels * f) & ~15);
            int h = Math.max(16, (int) (m.heightPixels * f) & ~15);

            archivo = new File(getCacheDir(), "grabacion_pantalla.mp4");
            archivo.delete();
            grabador = Build.VERSION.SDK_INT >= 31 ? new MediaRecorder(this) : new MediaRecorder();
            if (microfono) grabador.setAudioSource(MediaRecorder.AudioSource.MIC);
            grabador.setVideoSource(MediaRecorder.VideoSource.SURFACE);
            grabador.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            grabador.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
            grabador.setVideoSize(w, h);
            grabador.setVideoFrameRate(30);
            grabador.setVideoEncodingBitRate(5000000);
            if (microfono) {
                grabador.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
                grabador.setAudioSamplingRate(44100);
                grabador.setAudioEncodingBitRate(128000);
            }
            grabador.setOutputFile(archivo.getAbsolutePath());
            grabador.prepare();
            pantalla = proyeccion.createVirtualDisplay("estudio", w, h, m.densityDpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, grabador.getSurface(), null,
                    null);
            grabador.start();
            grabando = true;
        } catch (Exception e) {
            Registro.error("empezar a grabar la pantalla", e);
            error = "No pude empezar a grabar la pantalla en este teléfono.";
            soltar();
            avisar();
            stopForeground(true);
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    private void terminar() {
        if (!grabando) return;
        grabando = false;
        guardando = true;
        boolean bien = true;
        try {
            grabador.stop();
        } catch (Exception e) {
            bien = false;
            Registro.error("detener la grabación de pantalla", e);
        }
        soltar();
        final boolean sirve = bien;
        final Context app = getApplicationContext();
        final File hecho = archivo;
        final Handler principal = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            try {
                if (!sirve) throw new Exception("La grabación fue demasiado corta.");
                String n = "Grabación de pantalla "
                        + new SimpleDateFormat("yyyy-MM-dd HH-mm-ss", Locale.US).format(new Date())
                        + ".mp4";
                resultado = Audio.guardar(app, hecho, n, "video/mp4", true);
                nombre = n;
            } catch (Exception e) {
                Registro.error("guardar la grabación de pantalla", e);
                error = "No pude guardar la grabación. Puede que haya sido demasiado corta.";
            } finally {
                hecho.delete();
            }
            principal.post(() -> {
                guardando = false;
                avisar();
                stopForeground(true);
                stopSelf();
            });
        }).start();
    }

    private static void avisar() {
        if (alTerminar != null) alTerminar.run();
    }

    private void soltar() {
        try {
            if (pantalla != null) pantalla.release();
            if (grabador != null) grabador.release();
            if (proyeccion != null) proyeccion.stop();
        } catch (Exception ignorada) {
            // ya estaba libre
        }
        pantalla = null;
        grabador = null;
        proyeccion = null;
    }

    @Override
    public void onDestroy() {
        terminar();
        super.onDestroy();
    }
}
