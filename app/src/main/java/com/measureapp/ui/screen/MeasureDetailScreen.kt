package com.measureapp.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import com.measureapp.data.MeasureDatabase
import com.measureapp.data.MeasureType
import com.measureapp.data.Measurement
import com.measureapp.ui.viewmodel.MeasureViewModel
import com.measureapp.ui.viewmodel.MeasureUiState
import com.measureapp.ui.viewmodel.MeasureViewModelFactory
import com.measureapp.util.ReminderManager
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasureDetailScreen(
    database: MeasureDatabase,
    measureId: Long,
    measureName: String,
    measureType: MeasureType,
    onBack: () -> Unit,
    onTakePhoto: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val viewModel: MeasureViewModel = viewModel(
        factory = MeasureViewModelFactory(database, 0) // projectId not needed here
    )
    
    val measurements by viewModel.getMeasurements(measureId).collectAsState(initial = emptyList())
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(measureName) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            Column {
                // Check if we need follow-up photo
                val needsFollowUp = measureType == MeasureType.ROOM_HUMIDITY_TEMP && 
                    measurements.any { !it.isFollowUp } && 
                    measurements.none { it.isFollowUp }
                
                if (needsFollowUp) {
                    FloatingActionButton(
                        onClick = { onTakePhoto(true) },
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Icon(Icons.Default.Camera, contentDescription = "Take Follow-up Photo")
                    }
                }
                FloatingActionButton(onClick = { onTakePhoto(false) }) {
                    Icon(Icons.Default.Camera, contentDescription = "Take Photo")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            if (uiState is MeasureUiState.Analyzing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                Text("Analyzing image...")
            }
            
            if (uiState is MeasureUiState.Error) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = (uiState as MeasureUiState.Error).message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Text(
                text = "Measurements",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            if (measurements.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No measurements yet. Take a photo to get started!")
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(measurements, key = { it.id }) { measurement ->
                        MeasurementItem(measurement = measurement)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Insights",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            when (measureType) {
                MeasureType.WATER_CONSUMPTION -> {
                    WaterConsumptionChart(measurements = measurements)
                }
                MeasureType.ROOM_HUMIDITY_TEMP -> {
                    RoomMapVisualization(measurements = measurements)
                }
            }
        }
    }
}

@Composable
fun MeasurementItem(measurement: Measurement) {
    val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = dateFormat.format(Date(measurement.timestamp)),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (measurement.isFollowUp) {
                Text(
                    text = "Follow-up measurement",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            measurement.values.forEach { (key, value) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = key.replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = String.format("%.2f", value),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun WaterConsumptionChart(measurements: List<Measurement>) {
    if (measurements.size < 2) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Text(
                text = "Need at least 2 measurements to show consumption delta",
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        return
    }

    val sortedMeasurements = measurements.sortedBy { it.timestamp }
    val deltas = mutableListOf<Pair<Long, Float>>()
    
    for (i in 1 until sortedMeasurements.size) {
        val prev = sortedMeasurements[i - 1].values["consumption"] ?: 0f
        val curr = sortedMeasurements[i].values["consumption"] ?: 0f
        val delta = curr - prev
        if (delta >= 0) {
            deltas.add(Pair(sortedMeasurements[i].timestamp, delta))
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Water Consumption Delta",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            if (deltas.isEmpty()) {
                Text("No valid consumption data to display")
            } else {
                // Simple bar chart representation
                val maxDelta = deltas.maxOfOrNull { it.second } ?: 1f
                deltas.forEach { (timestamp, delta) ->
                    val dateFormat = SimpleDateFormat("MMM dd", Locale.getDefault())
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dateFormat.format(Date(timestamp)),
                            modifier = Modifier.width(80.dp),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(24.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = delta / maxDelta,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = String.format("%.2f", delta),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RoomMapVisualization(measurements: List<Measurement>) {
    if (measurements.isEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Text(
                text = "No measurements to display",
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        return
    }

    // Group measurements by room (assuming we can identify rooms from measurement names or timestamps)
    // For simplicity, we'll show all measurements in a grid
    val rooms = measurements.mapIndexed { index, measurement ->
        "Room ${index + 1}" to measurement
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Room Temperature & Humidity Map",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            // Color scheme: Blue (cold) to Red (hot) for temperature
            // Green (dry) to Blue (humid) for humidity
            rooms.forEach { (roomName, measurement) ->
                val temp = measurement.values["temperature"]
                val humidity = measurement.values["humidity"]
                
                if (temp != null || humidity != null) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = getTemperatureColor(temp ?: 20f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = roomName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (temp != null) {
                                Text(
                                    text = "Temperature: ${String.format("%.1f", temp)}°C",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            if (humidity != null) {
                                Text(
                                    text = "Humidity: ${String.format("%.1f", humidity)}%",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun getTemperatureColor(temperature: Float): androidx.compose.ui.graphics.Color {
    // Color gradient from blue (cold) to red (hot)
    val normalized = ((temperature - 15f) / 20f).coerceIn(0f, 1f)
    return androidx.compose.ui.graphics.Color(
        red = normalized,
        green = 0.3f,
        blue = 1f - normalized
    )
}
