package com.measureapp.ui.viewmodel

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.measureapp.data.Measure
import com.measureapp.data.MeasureDatabase
import com.measureapp.data.Measurement
import com.measureapp.data.MeasureType
import com.measureapp.service.ImageAnalysisService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class MeasureViewModel(
    private val database: MeasureDatabase,
    private val projectId: Long
) : ViewModel() {
    private val measureDao = database.measureDao()
    private val measurementDao = database.measurementDao()
    private val imageAnalysisService = ImageAnalysisService()
    
    val measures = measureDao.getMeasuresByProject(projectId)
    
    private val _uiState = MutableStateFlow<MeasureUiState>(MeasureUiState.Idle)
    val uiState: StateFlow<MeasureUiState> = _uiState.asStateFlow()
    
    private val _selectedMeasure = MutableStateFlow<Long?>(null)
    val selectedMeasure: StateFlow<Long?> = _selectedMeasure.asStateFlow()

    fun createMeasure(name: String, type: MeasureType) {
        if (name.isBlank()) {
            _uiState.value = MeasureUiState.Error("Measure name cannot be empty")
            return
        }
        
        viewModelScope.launch {
            try {
                val measure = Measure(
                    projectId = projectId,
                    name = name.trim(),
                    measureType = type
                )
                measureDao.insertMeasure(measure)
                _uiState.value = MeasureUiState.Success
            } catch (e: Exception) {
                _uiState.value = MeasureUiState.Error(e.message ?: "Failed to create measure")
            }
        }
    }

    fun deleteMeasure(measure: Measure) {
        viewModelScope.launch {
            try {
                measureDao.deleteMeasure(measure)
                _uiState.value = MeasureUiState.Success
            } catch (e: Exception) {
                _uiState.value = MeasureUiState.Error(e.message ?: "Failed to delete measure")
            }
        }
    }

    fun selectMeasure(measureId: Long) {
        _selectedMeasure.value = measureId
    }

    suspend fun analyzeImage(imagePath: String, measureId: Long, isFollowUp: Boolean = false) {
        viewModelScope.launch {
            try {
                _uiState.value = MeasureUiState.Analyzing
                
                val measure = measureDao.getMeasureById(measureId) ?: run {
                    _uiState.value = MeasureUiState.Error("Measure not found")
                    return@launch
                }
                
                val bitmap = BitmapFactory.decodeFile(imagePath)
                val values = mutableMapOf<String, Float>()
                
                when (measure.measureType) {
                    MeasureType.WATER_CONSUMPTION -> {
                        val reading = imageAnalysisService.extractWaterMeterReading(bitmap)
                        if (reading != null) {
                            values["consumption"] = reading
                        } else {
                            _uiState.value = MeasureUiState.Error("Could not extract water meter reading")
                            return@launch
                        }
                    }
                    MeasureType.ROOM_HUMIDITY_TEMP -> {
                        val (temp, humidity) = imageAnalysisService.extractTemperatureAndHumidity(bitmap)
                        temp?.let { values["temperature"] = it }
                        humidity?.let { values["humidity"] = it }
                        
                        if (values.isEmpty()) {
                            _uiState.value = MeasureUiState.Error("Could not extract temperature or humidity")
                            return@launch
                        }
                    }
                }
                
                val measurement = Measurement(
                    measureId = measureId,
                    imagePath = imagePath,
                    values = values,
                    isFollowUp = isFollowUp
                )
                measurementDao.insertMeasurement(measurement)
                
                // Update measure to mark reminder as scheduled if needed
                if (measure.measureType == MeasureType.ROOM_HUMIDITY_TEMP && !isFollowUp && !measure.reminderScheduled) {
                    val updatedMeasure = measure.copy(reminderScheduled = true)
                    measureDao.updateMeasure(updatedMeasure)
                }
                
                _uiState.value = MeasureUiState.Success
            } catch (e: Exception) {
                _uiState.value = MeasureUiState.Error(e.message ?: "Failed to analyze image")
            }
        }
    }

    fun getMeasurements(measureId: Long) = measurementDao.getMeasurementsByMeasure(measureId)

    fun resetUiState() {
        _uiState.value = MeasureUiState.Idle
    }
}

sealed class MeasureUiState {
    object Idle : MeasureUiState()
    object Analyzing : MeasureUiState()
    object Success : MeasureUiState()
    data class Error(val message: String) : MeasureUiState()
}

class MeasureViewModelFactory(
    private val database: MeasureDatabase,
    private val projectId: Long
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MeasureViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MeasureViewModel(database, projectId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

