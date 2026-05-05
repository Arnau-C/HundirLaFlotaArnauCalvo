package com.example.hundirlaflotaarnaucalvomartos.model

// Representació immutable de tota la pantalla del joc.
data class EstatFlota (
    // Fem servir List en lloc d'Array per facilitar la immutabilitat.
    // Llistes de 100 elements (10x10) per a cada taulell.
    val graellaRadar: List<EstatCella>,
    val graellaPropia: List<EstatCella>,

    val faseActual: FasePartida,
    val tempsSegons: Int,
    val missatgeGuanyador: String = "",
    // variable per controlar l'estat de la connexió a internet
    val estatXarxa: String = "Connectant al servidor...",

    val midaCostat: Int = 10,       // Pot ser 6x6, 8x8 o 10x10
    val vaixellsTotals: Int = 5,    // Poden ser 3, 5 o 7 vaixells
    val iaAvançada: Boolean = false // false = Tir Aleatori, true = Tir Intel·ligent
)