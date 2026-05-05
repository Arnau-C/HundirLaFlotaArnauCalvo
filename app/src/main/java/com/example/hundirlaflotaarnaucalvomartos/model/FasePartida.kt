package com.example.hundirlaflotaarnaucalvomartos.model

// Controla en quin moment exacte es troba l'aplicació per bloquejar o permetre accions.
enum class FasePartida {
    SELECCIO_MODO,
    PREPARACIO,     // L'usuari està col·locant els seus vaixells.
    TORN_JUGADOR,   // L'usuari pot disparar a la graella del radar.
    TORN_CPU,       // La CPU està calculant el seu tret.
    PAUSAT,         // L'aplicació està en segon pla (requisit de la pràctica).
    FINALITZADA, // La partida ha acabat (Victòria o Derrota).
    HISTORIAL
}