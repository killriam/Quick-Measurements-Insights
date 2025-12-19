package com.measureapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.measureapp.data.MeasureDatabase
import com.measureapp.data.Project
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProjectViewModel(private val database: MeasureDatabase) : ViewModel() {
    private val projectDao = database.projectDao()
    
    val projects = projectDao.getAllProjects()
    
    private val _uiState = MutableStateFlow<ProjectUiState>(ProjectUiState.Idle)
    val uiState: StateFlow<ProjectUiState> = _uiState.asStateFlow()

    fun createProject(name: String) {
        if (name.isBlank()) {
            _uiState.value = ProjectUiState.Error("Project name cannot be empty")
            return
        }
        
        viewModelScope.launch {
            try {
                val project = Project(name = name.trim())
                projectDao.insertProject(project)
                _uiState.value = ProjectUiState.Success
            } catch (e: Exception) {
                _uiState.value = ProjectUiState.Error(e.message ?: "Failed to create project")
            }
        }
    }

    fun deleteProject(project: Project) {
        viewModelScope.launch {
            try {
                projectDao.deleteProject(project)
                _uiState.value = ProjectUiState.Success
            } catch (e: Exception) {
                _uiState.value = ProjectUiState.Error(e.message ?: "Failed to delete project")
            }
        }
    }

    fun resetUiState() {
        _uiState.value = ProjectUiState.Idle
    }
}

sealed class ProjectUiState {
    object Idle : ProjectUiState()
    object Success : ProjectUiState()
    data class Error(val message: String) : ProjectUiState()
}

class ProjectViewModelFactory(private val database: MeasureDatabase) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProjectViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ProjectViewModel(database) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}


