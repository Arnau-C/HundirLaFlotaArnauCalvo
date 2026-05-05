package com.example.hundirlaflotaarnaucalvomartos.model.api

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

// Definim quines dades ens interessa llegir del JSON
data class DadesServidor(
    val login: String,
    val public_repos: Int
)

// Interfície que actua com a pont de comunicació
interface FlotaApi {

    // Consultem un JSON real de l'API de GitHub per simular el servidor del joc
    @GET("users/Arnau-C")
    suspend fun obtenirEstatServidor(): DadesServidor

    companion object {
        val instancia: FlotaApi by lazy {
            Retrofit.Builder()
                .baseUrl("https://api.github.com/")
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(FlotaApi::class.java)
        }
    }
}