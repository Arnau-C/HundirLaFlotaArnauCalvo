package com.example.hundirlaflotaarnaucalvomartos.viewmodel

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.hundirlaflotaarnaucalvomartos.R
import com.example.hundirlaflotaarnaucalvomartos.model.EstatCella
import com.example.hundirlaflotaarnaucalvomartos.model.EstatFlota
import com.example.hundirlaflotaarnaucalvomartos.model.EventJoc
import com.example.hundirlaflotaarnaucalvomartos.model.FasePartida
import com.example.hundirlaflotaarnaucalvomartos.model.db.FlotaDatabase
import com.example.hundirlaflotaarnaucalvomartos.repository.HistorialRepository
import com.example.hundirlaflotaarnaucalvomartos.repository.PreferenciesRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.sqrt
import kotlin.random.Random

// Classe que gestiona tota la logica de negoci del joc i manté l'estat de la UI
class JocViewModel(application: Application) : AndroidViewModel(application) {

    private val baseDades = FlotaDatabase.obtenirBaseDades(application)
    private val repositori = HistorialRepository(baseDades.partidaDao())
    private val preferencies = PreferenciesRepository(application)

    // Flow que emet la llista de partides guardades a la base de dades
    val historialPartides = repositori.totesLesPartides

    private val _nomJugador = MutableStateFlow("")
    // Nom del jugador obtingut de les preferencies
    val nomJugador: StateFlow<String> = _nomJugador.asStateFlow()

    private var faseAbansDePausar: FasePartida = FasePartida.SELECCIO_MODO
    private var vaixellsOcultsCpu: MutableList<EstatCella> = mutableListOf()

    // Memòria de la IA per al mode avançat
    private var ultimImpacteIndex: Int? = null
    private var direccionsPerProvar = mutableListOf<Int>()

    // Objectes per gestionar la música i els efectes de so
    private var reproductorMusica: MediaPlayer? = null
    private var gestorSonsCurts: SoundPool? = null
    private var idSoTocat: Int = 0
    private var idSoAigua: Int = 0
    private var gestorAudio: AudioManager? = null

    // Configuració dels sensors per detectar el moviment del dispositiu
    private val gestorSensors = application.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensorAccelerometre = gestorSensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private var ultimTempsSacsejada: Long = 0

    // Escoltador que detecta quan l'usuari sacseja el mòbil per reiniciar la partida
    private val escoltadorSensor = object : SensorEventListener {
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        override fun onSensorChanged(event: SensorEvent?) {
            if (event != null) {
                val eixX = event.values[0]
                val eixY = event.values[1]
                val eixZ = event.values[2]
                val acceleracio = sqrt((eixX * eixX + eixY * eixY + eixZ * eixZ).toDouble()).toFloat()
                val forcaG = acceleracio / SensorManager.GRAVITY_EARTH

                if (forcaG > 2.7f) {
                    val tempsActual = System.currentTimeMillis()
                    if (tempsActual - ultimTempsSacsejada > 1000) {
                        ultimTempsSacsejada = tempsActual
                        reiniciarPartida()
                    }
                }
            }
        }
    }

    // Iniciem buit i esperem que l'usuari triï el mode
    private val _estat = MutableStateFlow(
        EstatFlota(
            graellaRadar = emptyList(),
            graellaPropia = emptyList(),
            faseActual = FasePartida.SELECCIO_MODO,
            tempsSegons = 0,
            missatgeGuanyador = "",
            estatXarxa = "Connectant al servidor..."
        )
    )

    // Estat públic que la vista observa per redibuixar-se
    val estat: StateFlow<EstatFlota> = _estat.asStateFlow()

    init {
        inicialitzarAudio()
        iniciarCronometre()
        activarSensor()
        comprovarConnexioServidor()

        // Carreguem el nom del jugador des de DataStore en iniciar
        viewModelScope.launch {
            preferencies.nomJugadorFlow.collect { nom ->
                _nomJugador.value = nom
            }
        }
    }

    // Guarda el nom del capità de forma persistent
    fun guardarNomJugador(nom: String) {
        viewModelScope.launch {
            preferencies.guardarNom(nom)
        }
    }

    // Verifica si hi ha internet consultant una API externa
    private fun comprovarConnexioServidor() {
        viewModelScope.launch {
            try {
                val resposta = com.example.hundirlaflotaarnaucalvomartos.model.api.FlotaApi.instancia.obtenirEstatServidor()
                val estatActual = _estat.value
                _estat.value = estatActual.copy(
                    estatXarxa = "Servidor connectat: ${resposta.login} (Repositoris: ${resposta.public_repos})"
                )
            } catch (e: Exception) {
                val estatActual = _estat.value
                _estat.value = estatActual.copy(
                    estatXarxa = "Mode Offline activat: No hi ha connexió a internet"
                )
            }
        }
    }

    // Prepara el MediaPlayer i el SoundPool per als sons del joc
    private fun inicialitzarAudio() {
        reproductorMusica = MediaPlayer.create(getApplication(), R.raw.musica_fons)
        reproductorMusica?.isLooping = true
        val atributsAudio = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        gestorSonsCurts = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(atributsAudio)
            .build()
        gestorSonsCurts?.let { gestor ->
            idSoTocat = gestor.load(getApplication(), R.raw.so_tocat, 1)
            idSoAigua = gestor.load(getApplication(), R.raw.so_aigua, 1)
        }
        gestorAudio = getApplication<Application>().getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(atributsAudio)
                .build()
            gestorAudio?.requestAudioFocus(focusRequest)
        } else {
            @Suppress("DEPRECATION")
            gestorAudio?.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        }
    }

    // Activa la vibració del dispositiu durant un temps determinat
    private fun ferVibrar(duradaMillis: Long) {
        val vibrador = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val gestorVibracio = getApplication<Application>().getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            gestorVibracio.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getApplication<Application>().getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrador.vibrate(VibrationEffect.createOneShot(duradaMillis, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrador.vibrate(duradaMillis)
        }
    }

    // Punt d'entrada únic per a totes les interaccions de l'usuari
    fun processarEvent(event: EventJoc) {
        when (event) {
            is EventJoc.SeleccionarModo -> configurarModo(event.costat, event.vaixells, event.iaAvançada)
            is EventJoc.DispararRadar -> gestionarTretRadar(event.index)
            is EventJoc.PosarVaixell -> collocarVaixell(event.index)
            is EventJoc.IniciarPartida -> iniciarSiValid()
            is EventJoc.PausarPartida -> {
                if (_estat.value.faseActual != FasePartida.PAUSAT && _estat.value.faseActual != FasePartida.HISTORIAL) {
                    faseAbansDePausar = _estat.value.faseActual
                    canviarPausa(FasePartida.PAUSAT)
                }
            }
            is EventJoc.ReprendrePartida -> canviarPausa(faseAbansDePausar)
            is EventJoc.SacsejarDispositiu -> reiniciarPartida()
            is EventJoc.VeureHistorial -> canviarPausa(FasePartida.HISTORIAL)
            is EventJoc.TancarHistorial -> reiniciarPartida()
        }
    }

    // Aquesta funció genera el tauler en funció del que triï el jugador
    private fun configurarModo(costat: Int, vaixells: Int, iaAvançada: Boolean) {
        val totalCaselles = costat * costat
        val llistaBuida = List(totalCaselles) { EstatCella.AIGUA }

        val estatActual = _estat.value
        _estat.value = estatActual.copy(
            midaCostat = costat,
            vaixellsTotals = vaixells,
            iaAvançada = iaAvançada,
            graellaRadar = llistaBuida,
            graellaPropia = llistaBuida,
            faseActual = FasePartida.PREPARACIO,
            tempsSegons = 0,
            missatgeGuanyador = ""
        )
        generarVaixellsCpu(totalCaselles, vaixells)
    }

    // Comprova que l'usuari hagi posat tots els vaixells abans de començar
    private fun iniciarSiValid() {
        val estatActual = _estat.value
        val vaixellsActuals = estatActual.graellaPropia.count { it == EstatCella.VAIXELL }

        if (vaixellsActuals == estatActual.vaixellsTotals) {
            // Tot correcte, amaguem missatges i comencem
            _estat.value = estatActual.copy(missatgeGuanyador = "")
            canviarPausa(FasePartida.TORN_JUGADOR)
        } else {
            // Llança l'error si falten vaixells
            _estat.value = estatActual.copy(
                missatgeGuanyador = "ERROR: Has de col·locar els ${estatActual.vaixellsTotals} vaixells!"
            )
        }
    }

    // Activa el sensor d'acceleració per detectar sacsejades
    private fun activarSensor() {
        sensorAccelerometre?.let { sensor ->
            gestorSensors.registerListener(escoltadorSensor, sensor, SensorManager.SENSOR_DELAY_UI)
        }
    }

    // Desactiva els sensors per estalviar bateria
    private fun desactivarSensor() {
        gestorSensors.unregisterListener(escoltadorSensor)
    }

    // Distribueix aleatòriament els vaixells de l'enemic (CPU)
    private fun generarVaixellsCpu(totalCaselles: Int, totalVaixells: Int) {
        vaixellsOcultsCpu = MutableList(totalCaselles) { EstatCella.AIGUA }
        var vaixellsCollocats = 0

        while (vaixellsCollocats < totalVaixells) {
            val posicioAleatoria = Random.nextInt(0, totalCaselles)
            if (vaixellsOcultsCpu[posicioAleatoria] == EstatCella.AIGUA) {
                vaixellsOcultsCpu[posicioAleatoria] = EstatCella.VAIXELL
                vaixellsCollocats++
            }
        }
    }

    // Fil que incrementa el comptador de temps cada segon si la partida està activa
    private fun iniciarCronometre() {
        viewModelScope.launch {
            while (true) {
                delay(1000)
                val estatActual = _estat.value
                if (estatActual.faseActual == FasePartida.TORN_JUGADOR || estatActual.faseActual == FasePartida.TORN_CPU) {
                    val nouTemps = estatActual.tempsSegons + 1
                    _estat.value = estatActual.copy(tempsSegons = nouTemps)
                }
            }
        }
    }

    // Resol el tret del jugador sobre el radar enemic
    private fun gestionarTretRadar(index: Int) {
        val estatActual = _estat.value
        if (estatActual.faseActual == FasePartida.TORN_JUGADOR) {
            val graellaModificable = estatActual.graellaRadar.toMutableList()
            if (graellaModificable[index] != EstatCella.AIGUA) return

            if (vaixellsOcultsCpu[index] == EstatCella.VAIXELL) {
                graellaModificable[index] = EstatCella.TOCAT
                vaixellsOcultsCpu[index] = EstatCella.TOCAT
                gestorSonsCurts?.play(idSoTocat, 1f, 1f, 0, 0, 1f)
                ferVibrar(100)
            } else {
                graellaModificable[index] = EstatCella.AIGUA_DISPARADA
                gestorSonsCurts?.play(idSoAigua, 1f, 1f, 0, 0, 1f)
            }

            val quedenVaixellsEnemics = vaixellsOcultsCpu.any { it == EstatCella.VAIXELL }

            if (!quedenVaixellsEnemics) {
                ferVibrar(500)
                _estat.value = estatActual.copy(
                    graellaRadar = graellaModificable.toList(),
                    faseActual = FasePartida.FINALITZADA,
                    missatgeGuanyador = "VICTÒRIA! Has enfonsat la flota"
                )
                viewModelScope.launch {
                    repositori.afegirPartida(estatActual.tempsSegons, System.currentTimeMillis(), "Victòria", nom = _nomJugador.value)
                }
            } else {
                _estat.value = estatActual.copy(
                    graellaRadar = graellaModificable.toList(),
                    faseActual = FasePartida.TORN_CPU
                )
                executarTornCpu()
            }
        }
    }

    // Gestiona la IA de l'enemic segons el mode de dificultat seleccionat
    private fun executarTornCpu() {
        viewModelScope.launch {
            delay(1000)
            val estatActual = _estat.value
            val graellaModificable = estatActual.graellaPropia.toMutableList()
            val costat = estatActual.midaCostat
            val totalCaselles = costat * costat

            var indexObjectiu: Int

            // LÒGICA DE SELECCIÓ D'OBJECTIU
            if (estatActual.iaAvançada && ultimImpacteIndex != null) {
                // Si tenim un impacte recent, intentem disparar al voltant
                if (direccionsPerProvar.isEmpty()) {
                    // Generem les 4 direccions possibles (Dalt, Baix, Esquerra, Dreta)
                    val idx = ultimImpacteIndex!!
                    val veins = mutableListOf<Int>()
                    if (idx >= costat) veins.add(idx - costat) // Dalt
                    if (idx < totalCaselles - costat) veins.add(idx + costat) // Baix
                    if (idx % costat > 0) veins.add(idx - 1) // Esquerra
                    if (idx % costat < costat - 1) veins.add(idx + 1) // Dreta

                    // Només afegim els veïns que no hagin estat disparats encara
                    direccionsPerProvar.addAll(veins.filter {
                        graellaModificable[it] == EstatCella.AIGUA || graellaModificable[it] == EstatCella.VAIXELL
                    })
                }

                if (direccionsPerProvar.isNotEmpty()) {
                    indexObjectiu = direccionsPerProvar.removeAt(0)
                } else {
                    // Si no queden direccions vàlides, tornem al mode aleatori
                    ultimImpacteIndex = null
                    indexObjectiu = generarDisparAleatori(graellaModificable, totalCaselles)
                }
            } else {
                // Mode Fàcil o sense impactes recents
                indexObjectiu = generarDisparAleatori(graellaModificable, totalCaselles)
            }

            // EXECUTAR EL DISPAR
            if (graellaModificable[indexObjectiu] == EstatCella.VAIXELL) {
                graellaModificable[indexObjectiu] = EstatCella.TOCAT
                gestorSonsCurts?.play(idSoTocat, 1f, 1f, 0, 0, 1f)
                ferVibrar(300)

                // Si és IA Avançada, guardem l'impacte per "perseguir-lo" al següent torn
                if (estatActual.iaAvançada) {
                    ultimImpacteIndex = indexObjectiu
                    direccionsPerProvar.clear() // Netegem per recalcular veïns des del nou punt
                }
            } else {
                graellaModificable[indexObjectiu] = EstatCella.AIGUA_DISPARADA
                gestorSonsCurts?.play(idSoAigua, 1f, 1f, 0, 0, 1f)

                // Si hem fallat en mode persecució, el següent torn provarem la següent direcció de la llista
            }

            // COMPROVAR FINAL DE PARTIDA
            val quedenVaixellsJugador = graellaModificable.any { it == EstatCella.VAIXELL }

            if (!quedenVaixellsJugador) {
                ferVibrar(1000)
                _estat.value = estatActual.copy(
                    graellaPropia = graellaModificable.toList(),
                    faseActual = FasePartida.FINALITZADA,
                    missatgeGuanyador = "DERROTA! La CPU t'ha guanyat"
                )
                repositori.afegirPartida(estatActual.tempsSegons, System.currentTimeMillis(), "Derrota", nom = _nomJugador.value)
            } else {
                _estat.value = estatActual.copy(
                    graellaPropia = graellaModificable.toList(),
                    faseActual = FasePartida.TORN_JUGADOR
                )
            }
        }
    }

    // Funció auxiliar per no repetir codi
    private fun generarDisparAleatori(graella: List<EstatCella>, total: Int): Int {
        var idx = Random.nextInt(0, total)
        while (graella[idx] == EstatCella.TOCAT || graella[idx] == EstatCella.AIGUA_DISPARADA) {
            idx = Random.nextInt(0, total)
        }
        return idx
    }

    // Permet posar o treure un vaixell de la graella pròpia durant la preparació
    private fun collocarVaixell(index: Int) {
        val estatActual = _estat.value
        if (estatActual.faseActual == FasePartida.PREPARACIO) {
            val graellaModificable = estatActual.graellaPropia.toMutableList()
            val vaixellsActuals = graellaModificable.count { it == EstatCella.VAIXELL }

            // Permet desfer: Si toques un vaixell, el treus
            if (graellaModificable[index] == EstatCella.VAIXELL) {
                graellaModificable[index] = EstatCella.AIGUA
                _estat.value = estatActual.copy(graellaPropia = graellaModificable.toList(), missatgeGuanyador = "")
            }
            // Permet col·locar: Només si és aigua i encara no hem arribat al límit
            else if (graellaModificable[index] == EstatCella.AIGUA && vaixellsActuals < estatActual.vaixellsTotals) {
                graellaModificable[index] = EstatCella.VAIXELL
                _estat.value = estatActual.copy(graellaPropia = graellaModificable.toList(), missatgeGuanyador = "")
            }
        }
    }

    // Gestiona el canvi d'estat i atura o reprèn la música i els sensors
    private fun canviarPausa(novaFase: FasePartida) {
        val estatActual = _estat.value
        _estat.value = estatActual.copy(faseActual = novaFase)

        if (novaFase == FasePartida.PAUSAT) {
            if (reproductorMusica?.isPlaying == true) {
                reproductorMusica?.pause()
            }
            desactivarSensor()
        } else if (novaFase != FasePartida.HISTORIAL) {
            if (reproductorMusica?.isPlaying == false) {
                reproductorMusica?.start()
            }
            activarSensor()
        }
    }

    // Reseteja tots els valors per tornar a triar el mode de joc
    private fun reiniciarPartida() {
        val estatActual = _estat.value
        // En lloc de saltar a la preparació, tornem al menú de selecció de mode!
        _estat.value = estatActual.copy(
            graellaRadar = emptyList(),
            graellaPropia = emptyList(),
            faseActual = FasePartida.SELECCIO_MODO,
            tempsSegons = 0,
            missatgeGuanyador = ""
        )
        ultimImpacteIndex = null
        direccionsPerProvar.clear()
    }

    // Alliberem els recursos en tancar el ViewModel per evitar fuites de memòria
    override fun onCleared() {
        super.onCleared()
        reproductorMusica?.release()
        reproductorMusica = null
        gestorSonsCurts?.release()
        gestorSonsCurts = null
        desactivarSensor()
    }
}