package com.example.proyecto;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EnlaceDao enlaceDao;
    private RecyclerView recyclerView;
    private EnlaceAdapter adaptador;
    private Spinner spinnerFiltroHorizontal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        AppDatabase db = AppDatabase.getDatabase(this);
        enlaceDao = db.enlaceDao();

        recyclerView = findViewById(R.id.recyclerViewEnlaces);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Verificar si venimos desde el menú "Compartir" de otra app
        Intent intent = getIntent();
        String action = intent.getAction();
        String type = intent.getType();

        if (Intent.ACTION_SEND.equals(action) && type != null) {
            if ("text/plain".equals(type)) {
                procesarDialogoCompartir(intent);
                return;
            }
        }

        // Si se abre normal, inicializar el sistema de clasificación dentro de la app
        configurarFiltrosUi();
        cargarEnlacesEnPantalla("Todos");
    }

    private void procesarDialogoCompartir(Intent intent) {
        String textoCompartido = intent.getStringExtra(Intent.EXTRA_TEXT);
        if (textoCompartido == null) {
            finish();
            return;
        }

        // LÓGICA INTELIGENTE: Extraer el título sugerido de forma automatizada
        String urlDetectada = "";
        String tituloDetectado = "";

        String[] palabras = textoCompartido.split("\\s+");
        for (String palabra : palabras) {
            if (palabra.startsWith("http://") || palabra.startsWith("https://") || palabra.contains("www.")) {
                urlDetectada = palabra;
                break;
            }
        }

        if (!urlDetectada.isEmpty() && textoCompartido.contains(urlDetectada)) {
            tituloDetectado = textoCompartido.replace(urlDetectada, "").trim();
        }

        if (tituloDetectado.isEmpty()) {
            tituloDetectado = "Enlace Web Guardado";
        }

        // Inflar la vista personalizada
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_captura, null);

        // Mapeamos los componentes incluyendo el nuevo campo de título editable
        EditText etTituloCaptura = dialogView.findViewById(R.id.etTituloCaptura);
        Spinner spinnerEtiquetas = dialogView.findViewById(R.id.spinnerEtiquetas);
        EditText etNuevaEtiqueta = dialogView.findViewById(R.id.etNuevaEtiqueta);
        EditText etNotaCaptura = dialogView.findViewById(R.id.etNotaCaptura);
        Button btnCancelar = dialogView.findViewById(R.id.btnCancelar);
        Button btnGuardar = dialogView.findViewById(R.id.btnGuardar);

        // RELLENAR AUTOMÁTICAMENTE: Ponemos el título extraído para que puedas editarlo libremente
        etTituloCaptura.setText(tituloDetectado);

        // Cargar etiquetas existentes en el Spinner
        List<String> etiquetasExistentes = enlaceDao.obtenerEtiquetasUnicas();
        if (etiquetasExistentes.isEmpty()) {
            etiquetasExistentes.add("#Inbox");
        }
        ArrayAdapter<String> adapterSpinner = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, etiquetasExistentes);
        adapterSpinner.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerEtiquetas.setAdapter(adapterSpinner);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(false)
                .create();

        String finalUrlDetectada = urlDetectada;

        btnGuardar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // CAPTURAR EL TÍTULO FINAL: Si lo modificaste, guardamos tu cambio
                String tituloFinal = etTituloCaptura.getText().toString().trim();
                if (tituloFinal.isEmpty()) tituloFinal = "Enlace Sin Título";

                String nota = etNotaCaptura.getText().toString().trim();
                if (nota.isEmpty()) nota = "Sin anotaciones adicionales.";

                String etiquetaFinal = etNuevaEtiqueta.getText().toString().trim();
                if (etiquetaFinal.isEmpty()) {
                    etiquetaFinal = spinnerEtiquetas.getSelectedItem().toString();
                } else {
                    if (!etiquetaFinal.startsWith("#")) {
                        etiquetaFinal = "#" + etiquetaFinal;
                    }
                }

                // Guardamos en Room con el título final modificado a tu gusto
                EnlaceEntity nuevoEnlace = new EnlaceEntity(
                        tituloFinal,
                        finalUrlDetectada,
                        "",
                        nota,
                        etiquetaFinal
                );
                enlaceDao.insertar(nuevoEnlace);

                // Forzar la actualización del Widget del escritorio en caliente
                EnlaceWidget.actualizarWidget(MainActivity.this);

                Toast.makeText(MainActivity.this, "¡Guardado con éxito!", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                finish(); // Cerramos la app para volver a Chrome/YouTube de inmediato
            }
        });

        btnCancelar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                finish();
            }
        });

        dialog.show();
    }

    private void configurarFiltrosUi() {
        spinnerFiltroHorizontal = findViewById(R.id.spinnerFiltroApp);
        if (spinnerFiltroHorizontal == null) return;

        List<String> opcionesFiltro = new ArrayList<>();
        opcionesFiltro.add("Todos");
        opcionesFiltro.addAll(enlaceDao.obtenerEtiquetasUnicas());

        ArrayAdapter<String> adapterFiltro = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, opcionesFiltro);
        adapterFiltro.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFiltroHorizontal.setAdapter(adapterFiltro);

        // Filtrado en tiempo real dentro de la app al cambiar la opción del Spinner
        spinnerFiltroHorizontal.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                String seleccion = opcionesFiltro.get(position);
                cargarEnlacesEnPantalla(seleccion);
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
    }

    private void cargarEnlacesEnPantalla(String criterioFiltro) {
        List<String> checarVacio = enlaceDao.obtenerEtiquetasUnicas();
        if (checarVacio.isEmpty()) {
            // Registro inicial preventivo por si la base está limpia
            enlaceDao.insertar(new EnlaceEntity("Mi Primer Repositorio", "https://github.com", "", "Nota técnica de prueba.", "#Programacion"));
        }

        List<EnlaceEntity> listaFiltrada;
        if (criterioFiltro.equals("Todos")) {
            listaFiltrada = enlaceDao.obtenerTodos();
        } else {
            listaFiltrada = enlaceDao.filtrarPorEtiqueta(criterioFiltro);
        }

        adaptador = new EnlaceAdapter(listaFiltrada);
        recyclerView.setAdapter(adaptador);
    }

    @Override
    protected void onResume() {
        super.onResume();
        configurarFiltrosUi();
        if (spinnerFiltroHorizontal != null) {
            cargarEnlacesEnPantalla(spinnerFiltroHorizontal.getSelectedItem().toString());
        }
    }
}