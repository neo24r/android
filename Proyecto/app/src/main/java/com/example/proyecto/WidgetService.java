package com.example.proyecto;

import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;
import java.util.List;

public class WidgetService extends RemoteViewsService {
    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new EnlacesRemoteViewsFactory(this.getApplicationContext());
    }
}

class EnlacesRemoteViewsFactory implements RemoteViewsService.RemoteViewsFactory {
    private final Context context;
    private List<EnlaceEntity> listaEnlaces;

    public EnlacesRemoteViewsFactory(Context context) {
        this.context = context;
    }

    @Override
    public void onCreate() {
        // Se ejecuta al crear el widget
    }

    @Override
    public void onDataSetChanged() {
        // Carga los datos desde Room en segundo plano
        EnlaceDao dao = AppDatabase.getDatabase(context).enlaceDao();
        listaEnlaces = dao.obtenerTodos();
    }

    @Override
    public void onDestroy() {
        if (listaEnlaces != null) listaEnlaces.clear();
    }

    @Override
    public int getCount() {
        return listaEnlaces != null ? listaEnlaces.size() : 0;
    }

    @Override
    public RemoteViews getViewAt(int position) {
        if (listaEnlaces == null || position >= listaEnlaces.size()) return null;

        EnlaceEntity enlace = listaEnlaces.get(position);
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_item);

        views.setTextViewText(R.id.tvWidgetTitulo, enlace.titulo);
        views.setTextViewText(R.id.tvWidgetEtiqueta, enlace.etiqueta);

        // EXTRA DE INTERACCIÓN: Guardamos la URL de este elemento en el Intent de clic
        Intent fillInIntent = new Intent();
        fillInIntent.putExtra("url_enlace", enlace.url);

        // Se lo asignamos a toda la fila para que responda al toque
        views.setOnClickFillInIntent(R.id.tvWidgetTitulo, fillInIntent);

        return views;
    }

    @Override
    public RemoteViews getLoadingView() { return null; }

    @Override
    public int getViewTypeCount() { return 1; }

    @Override
    public long getItemId(int position) { return position; }

    @Override
    public boolean hasStableIds() { return true; }
}