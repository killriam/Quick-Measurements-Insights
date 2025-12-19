package com.measureapp.service

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await
import java.util.regex.Pattern

class ImageAnalysisService {
    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    suspend fun extractWaterMeterReading(bitmap: Bitmap): Float? {
        val image = InputImage.fromBitmap(bitmap, 0)
        val result = textRecognizer.process(image).await()
        
        // Look for numeric patterns that could be water meter readings
        val numberPattern = Pattern.compile("\\d+\\.?\\d*")
        
        for (block in result.textBlocks) {
            for (line in block.lines) {
                val matcher = numberPattern.matcher(line.text)
                while (matcher.find()) {
                    val number = matcher.group().toFloatOrNull()
                    if (number != null && number > 0 && number < 1000000) {
                        // Likely a meter reading
                        return number
                    }
                }
            }
        }
        return null
    }

    suspend fun extractTemperatureAndHumidity(bitmap: Bitmap): Pair<Float?, Float?> {
        val image = InputImage.fromBitmap(bitmap, 0)
        val result = textRecognizer.process(image).await()
        
        var temperature: Float? = null
        var humidity: Float? = null
        
        // Patterns for temperature and humidity
        val tempPattern = Pattern.compile("(\\d+\\.?\\d*)\\s*°?[CF]?", Pattern.CASE_INSENSITIVE)
        val humidityPattern = Pattern.compile("(\\d+\\.?\\d*)\\s*%", Pattern.CASE_INSENSITIVE)
        
        for (block in result.textBlocks) {
            for (line in block.lines) {
                val text = line.text.uppercase()
                
                // Look for temperature
                if (text.contains("TEMP") || text.contains("°C") || text.contains("°F")) {
                    val tempMatcher = tempPattern.matcher(line.text)
                    if (tempMatcher.find()) {
                        temperature = tempMatcher.group(1).toFloatOrNull()
                    }
                }
                
                // Look for humidity
                if (text.contains("HUMIDITY") || text.contains("RH") || text.contains("%")) {
                    val humMatcher = humidityPattern.matcher(line.text)
                    if (humMatcher.find()) {
                        humidity = humMatcher.group(1).toFloatOrNull()
                    }
                }
            }
        }
        
        // If not found with keywords, try to find any numbers that could be temp/humidity
        if (temperature == null || humidity == null) {
            val numberPattern = Pattern.compile("\\d+\\.?\\d*")
            val numbers = mutableListOf<Float>()
            
            for (block in result.textBlocks) {
                for (line in block.lines) {
                    val matcher = numberPattern.matcher(line.text)
                    while (matcher.find()) {
                        matcher.group().toFloatOrNull()?.let { numbers.add(it) }
                    }
                }
            }
            
            // Heuristic: temperature is usually 15-35°C, humidity is 0-100%
            if (temperature == null) {
                temperature = numbers.firstOrNull { it in 15f..35f }
            }
            if (humidity == null) {
                humidity = numbers.firstOrNull { it in 0f..100f }
            }
        }
        
        return Pair(temperature, humidity)
    }
}


