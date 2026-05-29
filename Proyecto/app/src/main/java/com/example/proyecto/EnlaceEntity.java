package com.example.proyecto;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "enlaces")
public class EnlaceEntity {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public String titulo;
    public String url;
    public String contenidoHtmlLimpio;
    public String notasMarkdown;
    public String etiqueta;
    public long fechaCreacion;

    public EnlaceEntity() {
    }

    public EnlaceEntity(String titulo, String url, String contenidoHtmlLimpio, String notasMarkdown, String etiqueta) {
        this.titulo = titulo;
        this.url = url;
        this.contenidoHtmlLimpio = contenidoHtmlLimpio;
        this.notasMarkdown = notasMarkdown;
        this.etiqueta = etiqueta;
        this.fechaCreacion = System.currentTimeMillis();
    }
}