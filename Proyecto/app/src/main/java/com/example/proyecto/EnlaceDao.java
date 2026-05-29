package com.example.proyecto;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

@Dao
public interface EnlaceDao {

    // Cambiado 'fechaCreacion' por 'id'
    @Query("SELECT * FROM enlaces ORDER BY id DESC")
    List<EnlaceEntity> obtenerTodos();

    @Query("SELECT * FROM enlaces WHERE titulo LIKE :busqueda OR contenidoHtmlLimpio LIKE :busqueda OR notasMarkdown LIKE :busqueda")
    List<EnlaceEntity> buscarContenido(String busqueda);

    // Cambiado 'fechaCreacion' por 'id'
    @Query("SELECT * FROM enlaces WHERE etiqueta = :etiqueta ORDER BY id DESC")
    List<EnlaceEntity> filtrarPorEtiqueta(String etiqueta);

    @Query("SELECT DISTINCT etiqueta FROM enlaces ORDER BY etiqueta ASC")
    List<String> obtenerEtiquetasUnicas();

    @Insert
    void insertar(EnlaceEntity enlace);

    @Update
    void actualizar(EnlaceEntity enlace);

    @Delete
    void eliminar(EnlaceEntity enlace);


}