package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.RelayApp
import com.example.ui.RelayViewModel
import com.example.ui.theme.RelayTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as RelayApplication).container
        setContent {
            RelayTheme {
                val vm: RelayViewModel = viewModel(factory = RelayViewModel.factory(container))
                RelayApp(viewModel = vm)
            }
        }
    }
}
