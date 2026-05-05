package com.example.hundirlaflotaarnaucalvomartos.model.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

// Interficie que conte les operacions per escriure i llegir la base de dades
@Dao
interface PartidaDao {

    // Funcio asincrona per guardar una partida nova al finalitzar el joc
    @Insert
    suspend fun inserirPartida(partida: PartidaEntitat)

    // Funcio reactiva per obtenir la llista de partides ordenada de mes nova a mes vella
    @Query("SELECT * FROM historial_partides ORDER BY dataPartida DESC")
    fun obtenirTotesLesPartides(): Flow<List<PartidaEntitat>>
}