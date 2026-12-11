package com.barao.copilotouniversal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import com.barao.copilotouniversal.data.StorageRepository
import com.barao.copilotouniversal.ui.CopilotoAppRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val storage = StorageRepository(applicationContext)
        setContent {
            MaterialTheme {
                CopilotoAppRoot(storage = storage)
            }
        }
    }
}
