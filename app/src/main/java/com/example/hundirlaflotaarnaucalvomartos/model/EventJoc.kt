package com.example.hundirlaflotaarnaucalvomartos.model

// Interfície segellada que conté totes les accions que l'usuari pot enviar des de la vista
sealed interface EventJoc {

    // Es dispara quan l'usuari toca una cella del radar de l'enemic
    class DispararRadar(val index: Int) : EventJoc

    // Es dispara quan l'usuari està posicionant la seva flota
    class PosarVaixell(val index: Int) : EventJoc

    // Es dispara per canviar la fase i començar a jugar
    class IniciarPartida() : EventJoc

    // Es dispara quan el sistema operatiu avisa que l'app va a segon pla
    class PausarPartida() : EventJoc

    // Es dispara quan l'usuari torna a l'app
    class ReprendrePartida() : EventJoc

    // Es dispara quan l'acceleròmetre detecta moviment brusc
    class SacsejarDispositiu() : EventJoc

    // Es dispara per obrir la pantalla de l'historial de partides
    class VeureHistorial() : EventJoc

    // Es dispara per tancar l'historial i tornar al joc
    class TancarHistorial() : EventJoc

    // Es dispara quan l'usuari tria la configuració inicial del joc
    class SeleccionarModo(val costat: Int, val vaixells: Int, val iaAvançada: Boolean) : EventJoc
}