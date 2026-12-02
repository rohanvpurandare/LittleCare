package com.littlecare.babytracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.littlecare.babytracker.data.LittleCareDatabase
import com.littlecare.babytracker.data.BabyPreferences
import com.littlecare.babytracker.ui.BabyViewModel
import com.littlecare.babytracker.ui.components.ExportReportsBottomSheet
import com.littlecare.babytracker.ui.screens.GrowthScreen
import com.littlecare.babytracker.ui.screens.HomeScreen
import com.littlecare.babytracker.ui.screens.OnboardingScreen
import com.littlecare.babytracker.ui.screens.VaccineScreen
import com.littlecare.babytracker.ui.theme.AccentGold
import com.littlecare.babytracker.ui.theme.LittleCareTheme
import com.littlecare.babytracker.ui.theme.OledBlack
import com.littlecare.babytracker.ui.theme.OledSurface
import com.littlecare.babytracker.ui.theme.TextSecondary

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(OledBlack.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(OledSurface.toArgb())
        )
        super.onCreate(savedInstanceState)

        val preferences = BabyPreferences(applicationContext)
        val database = LittleCareDatabase.getDatabase(applicationContext)
        val dao = database.babyDao()
        val viewModelFactory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(BabyViewModel::class.java)) {
                    @Suppress("UNCHECKED_CAST")
                    return BabyViewModel(
                        preferences,
                        dao,
                        dao,
                        dao
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class")
            }
        }

        setContent {
            val babyViewModel: BabyViewModel = viewModel(factory = viewModelFactory)
            LittleCareTheme {
                LittleCareApp(viewModel = babyViewModel)
            }
        }
    }
}

@Composable
private fun LittleCareApp(viewModel: BabyViewModel) {
    val profile by viewModel.babyProfile.collectAsState()

    if (profile == null) {
        OnboardingScreen(
            onComplete = { name, dob, gender, weight, height ->
                viewModel.createBabyProfile(name, dob, gender, weight, height)
            }
        )
    } else {
        var selectedTab by rememberSaveable { mutableIntStateOf(0) }
        val logsForSelectedDate by viewModel.logsForSelectedDate.collectAsState()
        val growthEntries by viewModel.allGrowthEntries.collectAsState()
        val vaccineRecords by viewModel.allVaccineRecords.collectAsState()
        val exportResult by viewModel.exportResult.collectAsState()

        Scaffold(
            bottomBar = {
                NavigationBar(containerColor = OledSurface) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.ChildCare, contentDescription = "Daily Log") },
                        label = { Text("Daily Log", color = if (selectedTab == 0) AccentGold else TextSecondary) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.ShowChart, contentDescription = "Growth") },
                        label = { Text("Growth", color = if (selectedTab == 1) AccentGold else TextSecondary) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.Vaccines, contentDescription = "Vaccines") },
                        label = { Text("Vaccines", color = if (selectedTab == 2) AccentGold else TextSecondary) }
                    )
                }
            }
        ) { innerPadding ->
            when (selectedTab) {
                0 -> HomeScreen(
                    viewModel = viewModel,
                    modifier = Modifier.padding(innerPadding)
                )
                1 -> GrowthScreen(
                    growthEntries = growthEntries,
                    onAddGrowthEntry = { weight, height, head -> viewModel.addGrowthEntry(weight, height, head) },
                    modifier = Modifier.padding(innerPadding)
                )
                2 -> VaccineScreen(
                    vaccines = vaccineRecords,
                    babyBirthEpochDay = profile?.birthDateEpochDay,
                    onToggleVaccine = { id, done -> viewModel.toggleVaccine(id, done) },
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}
