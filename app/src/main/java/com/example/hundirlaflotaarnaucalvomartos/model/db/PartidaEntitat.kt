package com.example.hundirlaflotaarnaucalvomartos.model.db

import androidx.room.Entity
import androidx.room.PrimaryKey

// Definim la taula on es guardara l historial de totes les partides jugades
@Entity(tableName = "historial_partides")
data class PartidaEntitat(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val tempsSegons: Int,
    val dataPartida: Long,
    val resultat: String,
    val nom: String
)