package com.example.proyecto;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {EnlaceEntity.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    private static AppDatabase instancia;

    public abstract EnlaceDao enlaceDao();

    public static synchronized AppDatabase getDatabase(Context context) {
        if (instancia == null) {
            instancia = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "segundo_cerebro_db"
                    )
                    .allowMainThreadQueries()
                    .build();
        }
        return instancia;
    }
}