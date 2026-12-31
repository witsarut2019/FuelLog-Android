package com.fuellog.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fuellog.app.car.WearQuickLogManager
import com.fuellog.app.ui.FuelLogApp
import com.fuellog.app.ui.FuelLogViewModel
import com.fuellog.app.widget.FuelLogWidgetProvider

class MainActivity : FragmentActivity() {
    private var openAddFuelTrigger by mutableIntStateOf(0)
    private var openCarModeTrigger by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeLaunchIntent(intent)
        val app = application as FuelLogApplication
        setContent {
            val viewModel: FuelLogViewModel = viewModel(
                factory = FuelLogViewModel.factory(app.repository, app.userPreferences)
            )
            FuelLogApp(
                viewModel = viewModel,
                openAddFuelTrigger = openAddFuelTrigger,
                openCarModeTrigger = openCarModeTrigger
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeLaunchIntent(intent)
    }

    private fun consumeLaunchIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(FuelLogWidgetProvider.EXTRA_OPEN_ADD_FUEL, false) == true) {
            openAddFuelTrigger++
            intent.removeExtra(FuelLogWidgetProvider.EXTRA_OPEN_ADD_FUEL)
        }
        if (intent?.getBooleanExtra(WearQuickLogManager.EXTRA_OPEN_CAR_MODE, false) == true) {
            openCarModeTrigger++
            intent.removeExtra(WearQuickLogManager.EXTRA_OPEN_CAR_MODE)
        }
    }
}
