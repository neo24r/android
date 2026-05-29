package com.example.proyecto;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class EnlaceAdapter extends RecyclerView.Adapter<EnlaceAdapter.EnlaceViewHolder> {

    private final List<EnlaceEntity> listaEnlaces;

    public EnlaceAdapter(List<EnlaceEntity> listaEnlaces) {
        this.listaEnlaces = listaEnlaces;
    }

    @NonNull
    @Override
    public EnlaceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vista = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_enlace, parent, false);
        return new EnlaceViewHolder(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull EnlaceViewHolder holder, int position) {
        EnlaceEntity enlace = listaEnlaces.get(position);
        Context context = holder.itemView.getContext();

        holder.tvTitulo.setText(enlace.titulo);
        holder.tvUrl.setText(enlace.url);
        holder.tvEtiqueta.setText(enlace.etiqueta);
        holder.tvNotas.setText(enlace.notasMarkdown != null ? enlace.notasMarkdown : "Sin anotaciones adicionales.");

        // 1. [READ] Clic normal: Abrir en el navegador
        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String url = enlace.url;
                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                    url = "https://" + url;
                }
                try {
                    Intent navegador = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    context.startActivity(navegador);
                } catch (Exception e) {
                    Toast.makeText(context, "No se pudo abrir el enlace", Toast.LENGTH_SHORT).show();
                }
            }
        });

        // 2. [UPDATE / DELETE] Clic largo: Menú de gestión RUD
        holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                mostrarDialogoEdicionBorrado(context, enlace, holder.getAdapterPosition());
                return true; // Indica que consumimos el clic largo
            }
        });
    }

    private void mostrarDialogoEdicionBorrado(Context context, EnlaceEntity enlace, int posicion) {
        // Reutilizamos el diseño del diálogo de captura para mantener consistencia visual
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_captura, null);

        TextView tvTituloDialogo = dialogView.findViewById(R.id.spinnerEtiquetas).getRootView().findViewById(android.R.id.text1);
        // Para no complicarnos con el Spinner en edición, ocultamos el spinner y usamos el EditText libre
        dialogView.findViewById(R.id.spinnerEtiquetas).setVisibility(View.GONE);

        EditText etEtiqueta = dialogView.findViewById(R.id.etNuevaEtiqueta);
        EditText etNota = dialogView.findViewById(R.id.etNotaCaptura);
        Button btnEliminar = dialogView.findViewById(R.id.btnCancelar); // Reutilizamos el botón izquierdo como Eliminar
        Button btnGuardar = dialogView.findViewById(R.id.btnGuardar);

        // Cambiamos los textos del diálogo para que se entienda que es edición
        btnEliminar.setText("ELIMINAR");
        btnEliminar.setTextColor(android.graphics.Color.RED);
        btnGuardar.setText("ACTUALIZAR");

        // Rellenamos los campos con los datos actuales de la tarjeta
        etEtiqueta.setText(enlace.etiqueta);
        etNota.setText(enlace.notasMarkdown);

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(dialogView)
                .create();

        EnlaceDao enlaceDao = AppDatabase.getDatabase(context).enlaceDao();

        // [UPDATE] Acción del botón Actualizar
        btnGuardar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String nuevaEtiqueta = etEtiqueta.getText().toString().trim();
                String nuevaNota = etNota.getText().toString().trim();

                if (!nuevaEtiqueta.isEmpty() && !nuevaEtiqueta.startsWith("#")) {
                    nuevaEtiqueta = "#" + nuevaEtiqueta;
                }

                // Modificamos el objeto con los datos del formulario
                enlace.etiqueta = nuevaEtiqueta.isEmpty() ? "#Inbox" : nuevaEtiqueta;
                enlace.notasMarkdown = nuevaNota;

                // Guardamos cambios en la base de datos (Room)
                enlaceDao.actualizar(enlace);
                notifyItemChanged(posicion); // Refresca la tarjeta visualmente

                Toast.makeText(context, "Enlace actualizado", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            }
        });

        // [DELETE] Acción del botón Eliminar
        btnEliminar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(context)
                        .setTitle("¿Eliminar apunte?")
                        .setMessage("Esta acción no se puede deshacer.")
                        .setPositiveButton("Sí, borrar", (dialogInterface, i) -> {
                            // Borramos de Room
                            enlaceDao.eliminar(enlace);
                            listaEnlaces.remove(posicion);
                            notifyItemRemoved(posicion); // Animación de borrado en la lista

                            Toast.makeText(context, "Eliminado con éxito", Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
            }
        });

        dialog.show();
    }

    @Override
    public int getItemCount() {
        return listaEnlaces.size();
    }

    public static class EnlaceViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitulo, tvUrl, tvEtiqueta, tvNotas;

        public EnlaceViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitulo = itemView.findViewById(R.id.tvTitulo);
            tvUrl = itemView.findViewById(R.id.tvUrl);
            tvEtiqueta = itemView.findViewById(R.id.tvEtiqueta);
            tvNotas = itemView.findViewById(R.id.tvNotas);
        }
    }
}