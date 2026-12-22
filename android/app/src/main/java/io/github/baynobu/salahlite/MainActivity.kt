package io.github.baynobu.salahlite

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.baynobu.salahlite.data.IndonesianCity
import io.github.baynobu.salahlite.data.ThemeMode
import io.github.baynobu.salahlite.data.UserPreferences
import io.github.baynobu.salahlite.notifications.PrayerAlarmScheduler
import io.github.baynobu.salahlite.sensor.CompassAccuracy
import io.github.baynobu.salahlite.sensor.CompassReading
import io.github.baynobu.salahlite.ui.MainViewModel
import io.github.baynobu.salahlite.ui.SalahUiState
import io.github.baynobu.salahlite.ui.theme.SalahLiteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PrayerAlarmScheduler.scheduleNext(applicationContext)
        setContent {
            val vm: MainViewModel = viewModel()
            val prefs by vm.preferences.collectAsState()
            val uiState by vm.uiState.collectAsState()
            val compass by vm.compass.collectAsState()

            SalahLiteTheme(themeMode = prefs.themeMode) {
                SalahLiteApp(
                    prefs = prefs,
                    uiState = uiState,
                    compass = compass,
                    vm = vm,
                )
            }
        }
    }
}

@Composable
private fun SalahLiteApp(
    prefs: UserPreferences,
    uiState: SalahUiState,
    compass: CompassReading,
    vm: MainViewModel,
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.AccessTime, contentDescription = "Sholat") },
                    label = { Text("Sholat") },
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Explore, contentDescription = "Kiblat") },
                    label = { Text("Kiblat") },
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Pengaturan") },
                    label = { Text("Pengaturan") },
                )
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
        ) {
            when (selectedTab) {
                0 -> PrayerTimesScreen(prefs = prefs, uiState = uiState)
                1 -> QiblaScreen(prefs = prefs, uiState = uiState, compass = compass)
                2 -> SettingsScreen(prefs = prefs, vm = vm)
            }
        }
    }
}

@Composable
private fun PrayerTimesScreen(prefs: UserPreferences, uiState: SalahUiState) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "salah-lite",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "${prefs.locationName} • Kemenag RI",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = uiState.currentTimeText,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = uiState.currentDateText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                uiState.nextPrayer?.let { next ->
                    val hours = next.minutesUntilPrayer / 60
                    val mins = next.minutesUntilPrayer % 60
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Berikutnya: ${next.name} (${next.timeHhmm}) • ${hours}j ${mins}m lagi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        if (uiState.coreError != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = uiState.coreError,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        } else {
            val rows = uiState.prayerTimes?.rows().orEmpty()
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    rows.forEachIndexed { index, (name, time) ->
                        val isNext = uiState.nextPrayer?.name == name
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                                color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = time,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                                color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (index < rows.lastIndex) HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun QiblaScreen(
    prefs: UserPreferences,
    uiState: SalahUiState,
    compass: CompassReading,
) {
    val qiblaBearing = uiState.qibla?.bearingDegrees?.toFloat() ?: 0f
    val relativeAngle = (qiblaBearing - compass.azimuthDegrees + 360f) % 360f
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val ringColor = MaterialTheme.colorScheme.outline

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = "Kompas Kiblat (Offline)",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = prefs.locationName,
            style = MaterialTheme.typography.bodyMedium,
        )

        Box(modifier = Modifier.size(240.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2.2f
                drawCircle(
                    color = ringColor,
                    radius = radius,
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 6f),
                )
                rotate(degrees = -compass.azimuthDegrees, pivot = center) {
                    drawLine(
                        color = Color.Red,
                        start = center,
                        end = Offset(center.x, center.y - radius * 0.85f),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round,
                    )
                }
                rotate(degrees = relativeAngle, pivot = center) {
                    drawLine(
                        color = primaryColor,
                        start = center,
                        end = Offset(center.x, center.y - radius * 0.92f),
                        strokeWidth = 14f,
                        cap = StrokeCap.Round,
                    )
                    drawCircle(
                        color = secondaryColor,
                        radius = 12f,
                        center = Offset(center.x, center.y - radius * 0.92f),
                    )
                }
            }
        }

        uiState.qibla?.let { q ->
            Text(
                text = "Sudut Kiblat: ${"%.1f".format(q.bearingDegrees)}° dari Utara",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Jarak ke Ka'bah: ${"%.0f".format(q.distanceKm)} km",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        val accuracyLabel = when (compass.accuracy) {
            CompassAccuracy.HIGH -> "Akurasi sensor: Tinggi"
            CompassAccuracy.MEDIUM -> "Akurasi sensor: Sedang"
            CompassAccuracy.LOW -> "Akurasi rendah — gerakkan HP membentuk angka 8"
            CompassAccuracy.UNRELIABLE -> "Sensor terganggu magnet — jauhkan dari logam & kalibrasi"
            CompassAccuracy.UNAVAILABLE -> "Sensor kompas tidak tersedia pada perangkat ini"
        }
        Text(
            text = accuracyLabel,
            style = MaterialTheme.typography.bodySmall,
            color = if (compass.accuracy == CompassAccuracy.LOW || compass.accuracy == CompassAccuracy.UNRELIABLE) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun SettingsScreen(prefs: UserPreferences, vm: MainViewModel) {
    var showCityDialog by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            vm.setAutoLocation(true)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        vm.setNotificationsEnabled(granted)
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "Pengaturan",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Lokasi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Aktif: ${prefs.locationName}", style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Lokasi otomatis (GPS)")
                    Switch(
                        checked = prefs.autoLocation,
                        onCheckedChange = { enable ->
                            if (enable && !vm.hasLocationPermission()) {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            } else {
                                vm.setAutoLocation(enable)
                            }
                        },
                    )
                }
                Button(onClick = { showCityDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Pilih Kota/Kabupaten Indonesia")
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Notifikasi (Lokal, Tanpa Firebase)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Aktifkan notifikasi sholat")
                    Switch(
                        checked = prefs.notificationsEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                vm.setNotificationsEnabled(enable)
                            }
                        },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Pengingat 15 menit sebelumnya")
                    Switch(
                        checked = prefs.reminder15MinEnabled,
                        enabled = prefs.notificationsEnabled,
                        onCheckedChange = vm::setReminder15MinEnabled,
                    )
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Tema Aplikasi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                listOf(
                    ThemeMode.SYSTEM to "Ikuti Sistem",
                    ThemeMode.LIGHT to "Terang",
                    ThemeMode.DARK to "Gelap",
                ).forEach { (mode, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.setThemeMode(mode) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = prefs.themeMode == mode, onClick = { vm.setThemeMode(mode) })
                        Text(label)
                    }
                }
            }
        }
    }

    if (showCityDialog) {
        CityPickerDialog(
            onDismiss = { showCityDialog = false },
            onSelect = { city ->
                vm.selectManualCity(city)
                showCityDialog = false
            },
            search = vm::searchCities,
        )
    }
}

@Composable
private fun CityPickerDialog(
    onDismiss: () -> Unit,
    onSelect: (IndonesianCity) -> Unit,
    search: (String) -> List<IndonesianCity>,
) {
    var query by remember { mutableStateOf("") }
    val results = remember(query) { search(query) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pilih Kota/Kabupaten") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Cari kota atau provinsi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(modifier = Modifier.height(280.dp)) {
                    items(results) { city ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(city) }
                                .padding(vertical = 8.dp),
                        ) {
                            Text(city.name, fontWeight = FontWeight.Medium)
                            Text(
                                city.province,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        },
    )
}
