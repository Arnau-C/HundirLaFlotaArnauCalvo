package com.example.hundirlaflotaarnaucalvomartos.model.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// Pugem la versio a 2 perque hem modificat l'estructura de les dades
@Database(entities = [PartidaEntitat::class], version = 2, exportSchema = false)
abstract class FlotaDatabase : RoomDatabase() {

    abstract fun partidaDao(): PartidaDao

    companion object {
        @Volatile
        private var instancia: FlotaDatabase? = null

        fun obtenirBaseDades(context: Context): FlotaDatabase {
            return instancia ?: synchronized(this) {
                val novaInstancia = Room.databaseBuilder(
                    context.applicationContext,
                    FlotaDatabase::class.java,
                    "base_dades_flota"
                )
                    .fallbackToDestructiveMigration() // Esborra l'historial antic per evitar errors de compatibilitat
                    .build()

                instancia = novaInstancia
                novaInstancia
            }
        }
    }
}