package com.almastock.movil

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import com.almastock.movil.ui.AppAlmaStock
import com.almastock.movil.ui.TemaAlmaStock

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TemaAlmaStock {
                Surface { AppAlmaStock() }
            }
        }
    }
}
