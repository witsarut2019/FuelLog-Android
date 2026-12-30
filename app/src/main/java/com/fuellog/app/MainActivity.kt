package com.fuellog.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fuellog.app.car.WearQuickLogManager
import com.fuellog.app.ui.FuelLogApp
import com.fuellog.app.ui.FuelLogViewModel
import com.fuellog.app.widget.FuelLogWidgetProvider

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as FuelLogApplication
        val openAddFuel = intent?.getBooleanExtra(FuelLogWidgetProvider.EXTRA_OPEN_ADD_FUEL, false) == true
        val openCarMode = intent?.getBooleanExtra(WearQuickLogManager.EXTRA_OPEN_CAR_MODE, false) == true
        setContent {
            val viewModel: FuelLogViewModel = viewModel(
                factory = FuelLogViewModel.factory(app.repository, app.userPreferences)
            )
            FuelLogApp(
                viewModel = viewModel,
                openAddFuelOnLaunch = openAddFuel,
                openCarModeOnLaunch = openCarMode
            )
        }
    }
}
