package com.example.hundirlaflotaarnaucalvomartos.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Creem una instància única del DataStore per a tota l'aplicació
val Context.dataStore by preferencesDataStore(name = "configuracio_joc")

class PreferenciesRepository(context: Context) {
    private val dataStore = context.dataStore

    // Definim la clau amb la qual guardarem i buscarem el nom
    private val CLAU_NOM_JUGADOR = stringPreferencesKey("nom_jugador")

    // Llegeix el nom de forma reactiva. Si no n'hi ha cap, retorna un text buit ""
    val nomJugadorFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[CLAU_NOM_JUGADOR] ?: ""
    }

    // Funció asíncrona per guardar el nom
    suspend fun guardarNom(nom: String) {
        dataStore.edit { preferences ->
            preferences[CLAU_NOM_JUGADOR] = nom
        }
    }
}