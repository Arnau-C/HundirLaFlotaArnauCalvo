package com.example.hundirlaflotaarnaucalvomartos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.example.hundirlaflotaarnaucalvomartos.view.PantallaJoc
import com.example.hundirlaflotaarnaucalvomartos.viewmodel.JocViewModel

class MainActivity : ComponentActivity() {

    // Instanciem el ViewModel a nivell de l'Activity.
    // L'ús de 'by viewModels()' assegura que el sistema operatiu el mantingui viu
    // encara que es tanqui i s'obri la pantalla per un canvi de configuració.
    private val jocViewModel: JocViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // setContent és el pont entre el món d'Android i el món de Jetpack Compose
        setContent {
            // Cridem la nostra funció visual i li passem el cervell (ViewModel)
            PantallaJoc(viewModel = jocViewModel)
        }
    }
}