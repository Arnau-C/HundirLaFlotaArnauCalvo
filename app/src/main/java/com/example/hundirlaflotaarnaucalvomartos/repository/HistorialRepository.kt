package com.example.hundirlaflotaarnaucalvomartos.repository

import com.example.hundirlaflotaarnaucalvomartos.model.db.PartidaDao
import com.example.hundirlaflotaarnaucalvomartos.model.db.PartidaEntitat
import kotlinx.coroutines.flow.Flow

// Classe responsable de gestionar el transit de dades entre la base de dades i el cervell del joc
class HistorialRepository(private val partidaDao: PartidaDao) {

    // Exposem l historial complet de forma reactiva per poder dibuixar ho a la pantalla
    val totesLesPartides: Flow<List<PartidaEntitat>> = partidaDao.obtenirTotesLesPartides()

    // Funcio que prepara i envia les dades cap a la taula de Room
    suspend fun afegirPartida(tempsSegons: Int, data: Long, resultat: String, nom: String) {
        val novaPartida = PartidaEntitat(
            tempsSegons = tempsSegons,
            dataPartida = data,
            resultat = resultat,
            nom = nom
        )
        partidaDao.inserirPartida(novaPartida)
    }
}