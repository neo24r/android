package com.example.proyecto;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.RemoteViews;
import android.widget.Toast;

public class EnlaceWidget extends AppWidgetProvider {

    private static final String ACCION_REFRESCAR = "com.example.proyecto.ACCION_REFRESCAR";
    private static final String ACCION_ABRIR_LINK = "com.example.proyecto.ACCION_ABRIR_LINK";

    static void updateAppWidget(Context context, AppWidgetManager appWidgetManager, int appWidgetId) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_layout);

        // 1. Vincular el servicio de datos a la lista remota
        Intent intentService = new Intent(context, WidgetService.class);
        intentService.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        intentService.setData(Uri.parse(intentService.toUri(Intent.URI_INTENT_SCHEME)));
        views.setRemoteAdapter(R.id.widgetListView, intentService);

        // 2. CONFIGURAR INTERACCIÓN DE LÍNEA: Plantilla para abrir links directos
        Intent clicIntent = new Intent(context, EnlaceWidget.class);
        clicIntent.setAction(ACCION_ABRIR_LINK);
        PendingIntent plantillaIntent = PendingIntent.getBroadcast(
                context, 0, clicIntent, PendingIntent.FLAG_MUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );
        views.setPendingIntentTemplate(R.id.widgetListView, plantillaIntent);

        // 3. CONFIGURAR BOTÓN DE REFRESCAR: Mandar señal al presionar las flechitas
        Intent refreshIntent = new Intent(context, EnlaceWidget.class);
        refreshIntent.setAction(ACCION_REFRESCAR);
        PendingIntent refreshPendingIntent = PendingIntent.getBroadcast(
                context, 1, refreshIntent, PendingIntent.FLAG_MUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );
        views.setOnClickPendingIntent(R.id.btnWidgetRefresh, refreshPendingIntent);

        appWidgetManager.updateAppWidget(appWidgetId, views);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId);
        }
    }

    // Aquí se reciben los clics del Widget del escritorio antes de que lleguen a las actividades
    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);

        if (ACCION_REFRESCAR.equals(intent.getAction())) {
            // El usuario presionó el botón de actualizar manual
            actualizarWidget(context);
            Toast.makeText(context, "Widget actualizado 🔄", Toast.LENGTH_SHORT).show();

        } else if (ACCION_ABRIR_LINK.equals(intent.getAction())) {
            // El usuario tocó una tarjeta de la lista del widget
            String url = intent.getStringExtra("url_enlace");
            if (url != null && !url.isEmpty()) {
                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                    url = "https://" + url;
                }
                try {
                    // Lanzamos Chrome directo sin pasar por nuestra app
                    Intent navegador = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    navegador.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); // Obligatorio al abrir desde fuera de una actividad
                    context.startActivity(navegador);
                } catch (Exception e) {
                    Toast.makeText(context, "No se pudo abrir el enlace", Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    public static void actualizarWidget(Context context) {
        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(context);
        int[] ids = appWidgetManager.getAppWidgetIds(new ComponentName(context, EnlaceWidget.class));

        // Le avisa a la lista remota que los datos de Room cambiaron para que vuelva a leerlos
        appWidgetManager.notifyAppWidgetViewDataChanged(ids, R.id.widgetListView);

        // Vuelve a pintar el widget
        for (int id : ids) {
            updateAppWidget(context, appWidgetManager, id);
        }
    }
}