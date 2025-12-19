package com.measureapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.measureapp.data.MeasureDatabase
import com.measureapp.data.MeasureType
import com.measureapp.ui.screen.*
import com.measureapp.ui.theme.MeasureAppTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var database: MeasureDatabase
    private lateinit var reminderManager: com.measureapp.util.ReminderManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        database = MeasureDatabase.getDatabase(this)
        reminderManager = com.measureapp.util.ReminderManager(this)
        
        enableEdgeToEdge()
        setContent {
            MeasureAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MeasureAppNavigation(database = database, reminderManager = reminderManager)
                }
            }
        }
        
        // Handle deep link from notification
        val measureId = intent.getLongExtra("measureId", -1L)
        if (measureId != -1L) {
            // Navigate to measure detail - handled in navigation
        }
    }
}

@androidx.compose.runtime.Composable
fun MeasureAppNavigation(
    database: MeasureDatabase,
    reminderManager: com.measureapp.util.ReminderManager
) {
    val navController = rememberNavController()
    
    NavHost(
        navController = navController,
        startDestination = "projects"
    ) {
        composable("projects") {
            ProjectListScreen(
                database = database,
                onProjectClick = { projectId ->
                    val project = CoroutineScope(Dispatchers.IO).run {
                        kotlinx.coroutines.runBlocking {
                            database.projectDao().getProjectById(projectId)
                        }
                    }
                    navController.navigate("measures/$projectId/${project?.name ?: "Project"}")
                }
            )
        }
        
        composable("measures/{projectId}/{projectName}") { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId")?.toLongOrNull() ?: 0L
            val projectName = backStackEntry.arguments?.getString("projectName") ?: "Project"
            
            MeasureListScreen(
                database = database,
                projectId = projectId,
                projectName = projectName,
                onMeasureClick = { measureId ->
                    val measure = CoroutineScope(Dispatchers.IO).run {
                        kotlinx.coroutines.runBlocking {
                            database.measureDao().getMeasureById(measureId)
                        }
                    }
                    measure?.let {
                        navController.navigate("measureDetail/$measureId/${it.name}/${it.measureType.name}")
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }
        
        composable("measureDetail/{measureId}/{measureName}/{measureType}") { backStackEntry ->
            val measureId = backStackEntry.arguments?.getString("measureId")?.toLongOrNull() ?: 0L
            val measureName = backStackEntry.arguments?.getString("measureName") ?: "Measure"
            val measureType = try {
                MeasureType.valueOf(backStackEntry.arguments?.getString("measureType") ?: "WATER_CONSUMPTION")
            } catch (e: Exception) {
                MeasureType.WATER_CONSUMPTION
            }
            
            MeasureDetailScreen(
                database = database,
                measureId = measureId,
                measureName = measureName,
                measureType = measureType,
                onBack = { navController.popBackStack() },
                onTakePhoto = { isFollowUp ->
                    navController.navigate("camera/$measureId/$isFollowUp")
                }
            )
        }
        
        composable("camera/{measureId}/{isFollowUp}") { backStackEntry ->
            val measureId = backStackEntry.arguments?.getString("measureId")?.toLongOrNull() ?: 0L
            val isFollowUp = backStackEntry.arguments?.getString("isFollowUp")?.toBoolean() ?: false
            
            CameraScreen(
                measureId = measureId,
                isFollowUp = isFollowUp,
                onImageCaptured = { imagePath ->
                    CoroutineScope(Dispatchers.IO).launch {
                        // Get projectId from measure
                        val measure = database.measureDao().getMeasureById(measureId)
                        if (measure != null) {
                            val viewModel = com.measureapp.ui.viewmodel.MeasureViewModel(
                                database = database,
                                projectId = measure.projectId
                            )
                            viewModel.analyzeImage(imagePath, measureId, isFollowUp)
                            
                            // Schedule reminder if this is first photo of room measurement
                            if (measure.measureType == com.measureapp.data.MeasureType.ROOM_HUMIDITY_TEMP && 
                                !isFollowUp && !measure.reminderScheduled) {
                                reminderManager.scheduleReminder(measureId, measure.name)
                            }
                        }
                    }
                    navController.popBackStack()
                },
                onBack = { navController.popBackStack() }
            )
        }
    }
}
