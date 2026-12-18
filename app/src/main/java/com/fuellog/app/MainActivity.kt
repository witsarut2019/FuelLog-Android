package com.fuellog.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fuellog.app.ui.FuelLogApp
import com.fuellog.app.ui.FuelLogViewModel

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as FuelLogApplication
        setContent {
            val viewModel: FuelLogViewModel = viewModel(
                factory = FuelLogViewModel.factory(app.repository, app.userPreferences)
            )
            FuelLogApp(viewModel = viewModel)
        }
    }
}
