package com.example.hundirlaflotaarnaucalvomartos.model

// Interficie segellada que conte totes les accions que l usuari pot enviar des de la vista
sealed interface EventJoc {

    // Es dispara quan l usuari toca una cella del radar de l enemic
    class DispararRadar(val index: Int) : EventJoc

    // Es dispara quan l usuari esta posicionant la seva flota
    class PosarVaixell(val index: Int) : EventJoc

    // Es dispara per canviar la fase i comencar a jugar
    class IniciarPartida() : EventJoc

    // Es dispara quan el sistema operatiu avisa que l app va a segon pla
    class PausarPartida() : EventJoc

    // Es dispara quan l usuari torna a l app
    class ReprendrePartida() : EventJoc

    // Es dispara quan l accelerometre detecta moviment brusc
    class SacsejarDispositiu() : EventJoc

    class VeureHistorial() : EventJoc

    class TancarHistorial() : EventJoc

    class SeleccionarModo(val costat: Int, val vaixells: Int, val iaAvançada: Boolean) : EventJoc
}