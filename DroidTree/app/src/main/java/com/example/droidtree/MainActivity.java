package com.example.droidtree;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private FileNode rootNode;
    private FileNode currentNode;
    private ListView fileListView;
    private TextView statusText;

    private final List<String> protectedPaths = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        fileListView = findViewById(R.id.fileListView);
        statusText = findViewById(R.id.statusText);

        initProtectedPaths();

        // 1. Clic Normal: Entrar a carpetas
        fileListView.setOnItemClickListener((parent, view, position, id) -> {
            if (currentNode != null && !currentNode.children.isEmpty()) {
                FileNode selectedNode = currentNode.children.get(position);
                if (selectedNode.isDirectory) {
                    currentNode = selectedNode;
                    updateUIWithResults();
                } else {
                    Toast.makeText(MainActivity.this, "Archivo: " + selectedNode.name, Toast.LENGTH_SHORT).show();
                }
            }
        });

        // 2. Clic Largo (CRUD - Delete Seguro)
        fileListView.setOnItemLongClickListener((parent, view, position, id) -> {
            if (currentNode != null) {
                FileNode selectedNode = currentNode.children.get(position);
                if (isPathProtected(selectedNode.path)) {
                    showProtectedWarningDialog(selectedNode.name);
                } else {
                    showDeleteDialog(selectedNode, position);
                }
            }
            return true;
        });

        // Manejo del botón atrás físico
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (currentNode != null && currentNode != rootNode) {
                    currentNode = findParent(rootNode, currentNode);
                    updateUIWithResults();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        // FLUJO REVISADO DE PERMISOS
        if (checkPermission()) {
            startScanning();
        } else {
            showPermissionExplanationDialog();
        }
    }

    // CUADRO DE DIÁLOGO EXPLICATIVO (La viñeta que querías)
    private void showPermissionExplanationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("🔑 Permiso Requerido");
        builder.setMessage("Para que DroidTree pueda mapear qué archivos ocupan espacio (tipo WizTree), Android necesita que autorices el 'Acceso a todos los archivos'.\n\nA continuación, serás redirigido a la pestaña de configuración del sistema para activar el interruptor.");
        builder.setCancelable(false); // Obliga a responder al diálogo

        builder.setPositiveButton("Conceder Permiso", (dialog, which) -> {
            requestPermission();
        });

        builder.setNegativeButton("Salir de la App", (dialog, which) -> {
            finish();
        });

        builder.show();
    }

    // Se ejecuta si el usuario regresa de la pantalla de ajustes
    @Override
    protected void onResume() {
        super.onResume();
        // Si no había arrancado el nodo raíz y el usuario ya dio el permiso en ajustes, inicia automáticamente
        if (rootNode == null && checkPermission()) {
            startScanning();
        }
    }

    private void initProtectedPaths() {
        String baseStorage = Environment.getExternalStorageDirectory().getAbsolutePath();
        protectedPaths.add(baseStorage + "/Android");
        protectedPaths.add(baseStorage + "/Android/data");
        protectedPaths.add(baseStorage + "/Android/obb");
        protectedPaths.add(baseStorage + "/Android/media");
        protectedPaths.add(baseStorage + "/LostDIR");
        protectedPaths.add(baseStorage + "/.android_secure");
    }

    private boolean isPathProtected(String path) {
        for (String protectedPath : protectedPaths) {
            if (path.equalsIgnoreCase(protectedPath) || path.toLowerCase().startsWith(protectedPath.toLowerCase() + "/")) {
                return true;
            }
        }
        return false;
    }

    private void showProtectedWarningDialog(String itemName) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("⚠️ Elemento Protegido");
        builder.setMessage("El elemento '" + itemName + "' pertenece a archivos base de Android.\n\nPuedes ver su tamaño, pero no borrarlo para evitar daños en tus aplicaciones.");
        builder.setPositiveButton("Entendido", null);
        builder.show();
    }

    private void startScanning() {
        statusText.setText("Analizando almacenamiento de forma segura...");
        File rootDir = Environment.getExternalStorageDirectory();
        rootNode = new FileNode(rootDir);

        executor.execute(() -> {
            scanFiles(rootDir, rootNode);
            runOnUiThread(() -> {
                currentNode = rootNode;
                updateUIWithResults();
            });
        });
    }

    private void scanFiles(File directory, FileNode parentNode) {
        File[] files = directory.listFiles();
        if (files == null) return;

        for (File file : files) {
            FileNode node = new FileNode(file);
            parentNode.children.add(node);

            if (file.isDirectory()) {
                scanFiles(file, node);
            } else {
                node.size = file.length();
            }
            parentNode.size += node.size;
        }
    }

    private void updateUIWithResults() {
        if (currentNode == null) return;

        statusText.setText("Directorio: " + currentNode.name + "\nTamaño Total: " + (currentNode.size / 1024 / 1024) + " MB");

        Collections.sort(currentNode.children, (n1, n2) -> Long.compare(n2.size, n1.size));

        FileAdapter adapter = new FileAdapter(this, currentNode.children, currentNode.size);
        fileListView.setAdapter(adapter);
    }

    private void showDeleteDialog(FileNode node, int position) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("🗑️ Confirmar Eliminación");
        builder.setMessage("¿Deseas borrar definitivamente: " + node.name + "?\n\nLiberarás " + (node.size / 1024 / 1024) + " MB.");

        builder.setPositiveButton("Eliminar", (dialog, which) -> {
            File fileToDelete = new File(node.path);
            if (deleteFileRecursive(fileToDelete)) {
                long deletedSize = node.size;
                currentNode.children.remove(position);
                subtractSizeFromParents(rootNode, node.path, deletedSize);

                Toast.makeText(this, "Eliminado con éxito", Toast.LENGTH_SHORT).show();
                updateUIWithResults();
            } else {
                Toast.makeText(this, "Error de escritura en disco.", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancelar", null);
        builder.show();
    }

    private boolean deleteFileRecursive(File fileOrDirectory) {
        if (fileOrDirectory.isDirectory()) {
            File[] children = fileOrDirectory.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteFileRecursive(child);
                }
            }
        }
        return fileOrDirectory.delete();
    }

    private void subtractSizeFromParents(FileNode current, String targetPath, long sizeToSubtract) {
        if (targetPath.startsWith(current.path)) {
            current.size -= sizeToSubtract;
            if (current.size < 0) current.size = 0;

            for (FileNode child : current.children) {
                subtractSizeFromParents(child, targetPath, sizeToSubtract);
            }
        }
    }

    private FileNode findParent(FileNode root, FileNode target) {
        for (FileNode child : root.children) {
            if (child == target) return root;
            if (child.isDirectory) {
                FileNode parent = findParent(child, target);
                if (parent != null) return parent;
            }
        }
        return null;
    }

    private boolean checkPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager();
        }
        return true;
    }

    private void requestPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } catch (Exception e) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                startActivity(intent);
            }
        }
    }
}