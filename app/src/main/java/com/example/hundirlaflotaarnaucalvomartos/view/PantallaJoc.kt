package com.example.hundirlaflotaarnaucalvomartos.view

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.hundirlaflotaarnaucalvomartos.model.EstatCella
import com.example.hundirlaflotaarnaucalvomartos.model.EventJoc
import com.example.hundirlaflotaarnaucalvomartos.model.FasePartida
import com.example.hundirlaflotaarnaucalvomartos.model.db.PartidaEntitat
import com.example.hundirlaflotaarnaucalvomartos.viewmodel.JocViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Component principal que gestiona la navegació entre les diferents pantalles del joc
@Composable
fun PantallaJoc(viewModel: JocViewModel) {
    val estat by viewModel.estat.collectAsState()
    val historial by viewModel.historialPartides.collectAsState(initial = emptyList())
    val nomJugador by viewModel.nomJugador.collectAsState()

    var mostrarTutorial by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current

    // Detectem quan l'aplicació passa a segon pla per pausar la partida automàticament
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.processarEvent(EventJoc.PausarPartida())
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Si no hi ha cap nom guardat, mostrem el tutorial d'inici
    LaunchedEffect(nomJugador) {
        mostrarTutorial = nomJugador.isEmpty()
    }

    if (mostrarTutorial) {
        PantallaTutorial(alFinalitzar = { nom ->
            viewModel.guardarNomJugador(nom)
            mostrarTutorial = false
        })
    } else {
        when (estat.faseActual) {
            FasePartida.SELECCIO_MODO -> {
                PantallaSeleccioModo(onModoSeleccionat = { costat, vaixells, ia ->
                    viewModel.processarEvent(EventJoc.SeleccionarModo(costat, vaixells, ia))
                })
            }
            FasePartida.PAUSAT -> {
                PantallaPausa(alReprendre = { viewModel.processarEvent(EventJoc.ReprendrePartida()) })
            }
            FasePartida.HISTORIAL -> {
                PantallaHistorial(historial = historial, alTornar = { viewModel.processarEvent(EventJoc.TancarHistorial()) })
            }
            else -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Cabçalera amb l'estat de la xarxa i el nom del capità
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = estat.estatXarxa, fontSize = 10.sp, color = if (estat.estatXarxa.contains("Offline")) Color.Red else Color(0xFF006400))
                        Text(text = "Capità: $nomJugador", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    // Graella superior: Radar per atacar l'enemic
                    Text(text = "Radar (Enemic)", modifier = Modifier.padding(vertical = 2.dp), fontSize = 14.sp)
                    TaulerGraella(
                        celdas = estat.graellaRadar,
                        mida = estat.midaCostat,
                        modifier = Modifier.weight(1f),
                        alFerClic = { viewModel.processarEvent(EventJoc.DispararRadar(it)) }
                    )

                    // Graella inferior: Flota pròpia de l'usuari
                    Text(text = "La meva flota (${estat.graellaPropia.count { it == EstatCella.VAIXELL }}/${estat.vaixellsTotals})", modifier = Modifier.padding(vertical = 2.dp), fontSize = 14.sp)
                    TaulerGraella(
                        celdas = estat.graellaPropia,
                        mida = estat.midaCostat,
                        modifier = Modifier.weight(1f),
                        alFerClic = { viewModel.processarEvent(EventJoc.PosarVaixell(it)) }
                    )

                    // Zona de missatges de sistema (errors o victòria/derrota)
                    if (estat.missatgeGuanyador.isNotEmpty()) {
                        Text(
                            text = estat.missatgeGuanyador,
                            fontSize = 16.sp,
                            color = Color.Red,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 4.dp).background(Color.Yellow.copy(alpha = 0.2f))
                        )
                    }

                    // Botó per compartir el resultat a les xarxes socials
                    if (estat.faseActual == FasePartida.FINALITZADA) {
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    val textACompartir = "He jugat en mode ${estat.midaCostat}x${estat.midaCostat} i el resultat ha estat: ${estat.missatgeGuanyador}! 🚢 #DAM2Calamot"
                                    putExtra(Intent.EXTRA_TEXT, textACompartir)
                                }
                                context.startActivity(Intent.createChooser(intent, "Comparteix"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                            modifier = Modifier.height(40.dp)
                        ) { Text("Compartir", color = Color.White) }
                    }

                    // Botons d'acció principals (Començar, Reiniciar i Historial)
                    Row(modifier = Modifier.padding(top = 8.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Button(
                            onClick = {
                                if (estat.faseActual == FasePartida.FINALITZADA) viewModel.processarEvent(EventJoc.SacsejarDispositiu())
                                else viewModel.processarEvent(EventJoc.IniciarPartida())
                            },
                            enabled = estat.faseActual == FasePartida.PREPARACIO || estat.faseActual == FasePartida.FINALITZADA
                        ) {
                            Text(if (estat.faseActual == FasePartida.PREPARACIO) "Començar" else "Reiniciar")
                        }
                        Button(onClick = { viewModel.processarEvent(EventJoc.VeureHistorial()) }) { Text("Historial") }
                    }
                }
            }
        }
    }
}

// Pantalla on l'usuari tria la dificultat i la mida del tauler
@Composable
fun PantallaSeleccioModo(onModoSeleccionat: (Int, Int, Boolean) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFFBBDEFB)).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("TRIA EL TEU DESTÍ", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0D47A1))
        Spacer(modifier = Modifier.height(32.dp))

        BotoModo(titol = "🚤 PARTIDA RÀPIDA", desc = "6x6 | 3 vaixells | IA Fàcil", color = Color(0xFF4CAF50)) {
            onModoSeleccionat(6, 3, false)
        }
        BotoModo(titol = "🚢 PARTIDA CLÀSSICA", desc = "8x8 | 5 vaixells | IA Normal", color = Color(0xFF2196F3)) {
            onModoSeleccionat(8, 5, false)
        }
        BotoModo(titol = "⚓ GUERRA TOTAL", desc = "10x10 | 7 vaixells | IA Avançada", color = Color(0xFFF44336)) {
            onModoSeleccionat(10, 7, true)
        }
    }
}

// Botó personalitzat per als modes de joc
@Composable
fun BotoModo(titol: String, desc: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).height(80.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(titol, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(desc, fontSize = 12.sp)
        }
    }
}

// Pantalla explicativa que es mostra la primera vegada que s'obre l'app
@Composable
fun PantallaTutorial(alFinalitzar: (String) -> Unit) {
    var pasActual by remember { mutableIntStateOf(1) }
    var textEntrada by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFE3F2FD)) // Fons blau mariner claret
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Contingut depenent de la pàgina del tutorial
                when (pasActual) {
                    1 -> {
                        Text(text = "🚢 BENVINGUT AL JOC 🚢", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))
                        Text(text = "El teu objectiu és enfonsar la flota enemiga abans que la intel·ligència artificial destrueixi la teva.", textAlign = TextAlign.Center)
                    }
                    2 -> {
                        Text(text = "🎮 COM ES JUGA? 🎮", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))
                        Text(text = "1. Toca la teva graella inferior per col·locar 5 vaixells.\n\n2. Prem 'Començar Partida'.\n\n3. Toca la graella superior (Radar) per buscar i destruir els vaixells enemics.\n\n4. Truc: Si vols reiniciar el tauler de cop, sacseja el mòbil amb força!", textAlign = TextAlign.Start)
                    }
                    3 -> {
                        Text(text = "🏆 REGISTRE DE RÈCORDS 🏆", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))
                        Text(text = "Per guardar les teves victòries a l'historial i demostrar qui mana, necessitem saber com et dius:", textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 16.dp))
                        OutlinedTextField(
                            value = textEntrada,
                            onValueChange = { textEntrada = it },
                            label = { Text("Nom del capità") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Botons de navegació del tutorial
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (pasActual > 1) {
                        OutlinedButton(onClick = { pasActual-- }) {
                            Text("Enrere")
                        }
                    } else {
                        Spacer(modifier = Modifier.width(8.dp)) // Espai buit per mantenir els botons alineats
                    }

                    if (pasActual < 3) {
                        Button(onClick = { pasActual++ }) {
                            Text("Següent")
                        }
                    } else {
                        Button(
                            onClick = {
                                if (textEntrada.isNotBlank()) {
                                    alFinalitzar(textEntrada.trim())
                                }
                            },
                            enabled = textEntrada.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF006400)) // Verd fosc
                        ) {
                            Text("Jugar!")
                        }
                    }
                }
            }
        }
    }
}

// Pantalla que mostra la llista de partides anteriors guardades a Room
@Composable
fun PantallaHistorial(historial: List<PartidaEntitat>, alTornar: () -> Unit) {
    val formatadorData = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Historial de Partides", fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(historial) { partida ->
                Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Resultat: ${partida.resultat}",
                            fontWeight = FontWeight.Bold,
                            color = if (partida.resultat == "Victoria") Color(0xFF006400) else Color.Red
                        )
                        Text(text = "Jugador: ${partida.nom}")
                        Text(text = "Temps: ${partida.tempsSegons} segons")
                        Text(text = "Data: ${formatadorData.format(Date(partida.dataPartida))}")
                    }
                }
            }
        }

        Button(onClick = { alTornar() }, modifier = Modifier.padding(top = 16.dp)) {
            Text(text = "Tornar enrere")
        }
    }
}

// Pantalla que es mostra quan el joc està en pausa
@Composable
fun PantallaPausa(alReprendre: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(Color.DarkGray),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("JOC PAUSAT", fontSize = 32.sp, color = Color.White, modifier = Modifier.padding(bottom = 32.dp))
        Button(onClick = { alReprendre() }) { Text("RESUME (Tornar al Joc)") }
    }
}

// Component que dibuixa una graella de cel·les (tauler)
@Composable
fun TaulerGraella(celdas: List<EstatCella>, mida: Int, modifier: Modifier = Modifier, alFerClic: (Int) -> Unit) {
    if (celdas.isEmpty()) return
    LazyVerticalGrid(
        columns = GridCells.Fixed(mida),
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items(celdas.size) { index ->
            CellaJoc(estat = celdas[index], alFerClic = { alFerClic(index) })
        }
    }
}

// Component que dibuixa una cel·la individual amb un color segons el seu estat
@Composable
fun CellaJoc(estat: EstatCella, alFerClic: () -> Unit) {
    val colorObjectiu = when (estat) {
        EstatCella.AIGUA -> Color.Blue
        EstatCella.VAIXELL -> Color.Gray
        EstatCella.TOCAT -> Color.Red
        EstatCella.AIGUA_DISPARADA -> Color.Cyan
    }
    val colorAnimat by animateColorAsState(targetValue = colorObjectiu, label = "AnimacioColorCella")
    Box(
        modifier = Modifier.aspectRatio(1f).background(colorAnimat).border(1.dp, Color.Black).clickable { alFerClic() }
    )
}