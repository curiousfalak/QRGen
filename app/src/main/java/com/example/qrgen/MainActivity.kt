package com.example.qrgen



import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import com.example.qrgen.view.QrScreen
import com.example.qrgen.viewmodel.QrViewModel

class MainActivity : ComponentActivity() {


    private val viewModel: QrViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme { QrScreen(viewModel) }
        }
    }
}
