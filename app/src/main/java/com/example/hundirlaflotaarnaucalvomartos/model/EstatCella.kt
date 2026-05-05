package com.example.hundirlaflotaarnaucalvomartos.model

// Defineix els estats possibles d'una casella a les graelles del joc.
enum class EstatCella {
    AIGUA,             // Casella buida, sense explorar.
    VAIXELL,           // Casella que conté una part d'un vaixell propi.
    TOCAT,             // Casella on s'ha encertat un vaixell.
    AIGUA_DISPARADA    // Casella on s'ha disparat però no hi havia res.
}