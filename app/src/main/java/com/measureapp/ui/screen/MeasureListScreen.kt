package com.measureapp.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.measureapp.data.Measure
import com.measureapp.data.MeasureDatabase
import com.measureapp.data.MeasureType
import com.measureapp.ui.viewmodel.MeasureViewModel
import com.measureapp.ui.viewmodel.MeasureUiState
import com.measureapp.ui.viewmodel.MeasureViewModelFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasureListScreen(
    database: MeasureDatabase,
    projectId: Long,
    projectName: String,
    onMeasureClick: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: MeasureViewModel = viewModel(
        factory = MeasureViewModelFactory(database, projectId)
    )
    
    val measures by viewModel.measures.collectAsState(initial = emptyList())
    val uiState by viewModel.uiState.collectAsState()
    
    var showDialog by remember { mutableStateOf(false) }
    var measureName by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<MeasureType?>(null) }

    LaunchedEffect(uiState) {
        if (uiState is MeasureUiState.Success) {
            showDialog = false
            measureName = ""
            selectedType = null
            viewModel.resetUiState()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(projectName) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Measure")
            }
        }
    ) { padding ->
        if (measures.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("No measures yet. Create one to get started!")
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                items(measures, key = { it.id }) { measure ->
                    MeasureItem(
                        measure = measure,
                        onClick = { onMeasureClick(measure.id) },
                        onDelete = { viewModel.deleteMeasure(measure) }
                    )
                }
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Create Measure") },
            text = {
                Column {
                    OutlinedTextField(
                        value = measureName,
                        onValueChange = { measureName = it },
                        label = { Text("Measure Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Measure Type:", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    MeasureType.values().forEach { type ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedType = type }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedType == type,
                                onClick = { selectedType = type }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                when (type) {
                                    MeasureType.WATER_CONSUMPTION -> "Water Consumption"
                                    MeasureType.ROOM_HUMIDITY_TEMP -> "Room Humidity & Temperature"
                                }
                            )
                        }
                    }
                    if (uiState is MeasureUiState.Error) {
                        Text(
                            text = (uiState as MeasureUiState.Error).message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedType?.let { viewModel.createMeasure(measureName, it) }
                    },
                    enabled = selectedType != null
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun MeasureItem(
    measure: Measure,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = measure.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when (measure.measureType) {
                        MeasureType.WATER_CONSUMPTION -> "Water Consumption"
                        MeasureType.ROOM_HUMIDITY_TEMP -> "Room Humidity & Temperature"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete")
            }
        }
    }
}
