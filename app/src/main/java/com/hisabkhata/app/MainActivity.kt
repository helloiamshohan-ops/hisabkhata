package com.hisabkhata.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hisabkhata.app.data.ReminderWorker
import com.hisabkhata.app.ui.AppViewModel
import com.hisabkhata.app.ui.HisabApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderWorker.ensureChannel(this)
        setContent {
            val vm: AppViewModel = viewModel()
            HisabApp(vm)
        }
    }
}
