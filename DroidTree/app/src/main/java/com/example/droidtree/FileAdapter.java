package com.example.droidtree;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ProgressBar;
import android.widget.TextView;
import java.util.List;

public class FileAdapter extends BaseAdapter {
    private Context context;
    private List<FileNode> files;
    private long totalParentSize;

    public FileAdapter(Context context, List<FileNode> files, long totalParentSize) {
        this.context = context;
        this.files = files;
        this.totalParentSize = totalParentSize;
    }

    @Override
    public int getCount() {
        return files.size();
    }

    @Override
    public Object getItem(int position) {
        return files.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.file_item, parent, false);
        }

        FileNode node = files.get(position);

        // Vinculación de las nuevas vistas estilizadas del archivo XML
        TextView itemName = convertView.findViewById(R.id.itemName);
        TextView itemSize = convertView.findViewById(R.id.itemSize);
        TextView itemIcon = convertView.findViewById(R.id.itemIcon);
        ProgressBar itemProgress = convertView.findViewById(R.id.itemProgress);

        // Ahora el nombre va limpio y el icono se dibuja de forma independiente
        itemName.setText(node.name);
        itemIcon.setText(node.isDirectory ? "📁" : "📄");
        itemSize.setText((node.size / 1024 / 1024) + " MB");

        // Cálculo dinámico del porcentaje de espacio ocupado
        if (totalParentSize > 0) {
            int percentage = (int) ((node.size * 100) / totalParentSize);
            itemProgress.setProgress(percentage);
        } else {
            itemProgress.setProgress(0);
        }

        return convertView;
    }
}