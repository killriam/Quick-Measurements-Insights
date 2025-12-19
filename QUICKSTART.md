# Quick Start Guide

## Building and Running the App

### Prerequisites
- Android Studio Hedgehog (2023.1.1) or later
- Android SDK with API 24 (minimum) and API 34 (target)
- JDK 17 or later

### Steps

1. **Open the Project**
   - Open Android Studio
   - Select "Open an Existing Project"
   - Navigate to this directory and select it

2. **Sync Gradle**
   - Android Studio should automatically sync Gradle
   - If not, click "Sync Now" when prompted
   - Wait for all dependencies to download

3. **Set up Device/Emulator**
   - Connect an Android device with USB debugging enabled, OR
   - Create an Android Virtual Device (AVD) with API 24 or higher

4. **Run the App**
   - Click the green "Run" button in Android Studio
   - Select your device/emulator
   - The app will build and install automatically

## First Time Setup

When you first run the app:

1. **Grant Permissions**
   - The app will request camera permission
   - Grant the permission to proceed
   - On Android 13+, also grant notification permission when prompted

2. **Create Your First Project**
   - Tap the "+" button (Floating Action Button)
   - Enter a project name (e.g., "Home Monitoring")
   - Tap "Create"

3. **Create a Measure**
   - Open your project
   - Tap "+" to create a measure
   - Choose a measure type:
     - **Water Consumption**: For tracking water meter readings
     - **Room Humidity & Temperature**: For monitoring room conditions
   - Enter a name and create

4. **Take Your First Measurement**
   - Open the measure
   - Tap the camera button
   - Point camera at:
     - Water meter display (for water consumption)
     - Temperature/humidity sensor display (for room measurements)
   - Tap the capture button
   - Wait for analysis to complete

## Troubleshooting

### Build Errors
- **Gradle sync failed**: Check internet connection, try "File > Invalidate Caches / Restart"
- **SDK not found**: Install required SDK versions via Android Studio SDK Manager
- **Kotlin version mismatch**: Update Kotlin plugin in Android Studio

### Runtime Issues
- **Camera not working**: Check if camera permission is granted in device settings
- **OCR not extracting values**: Ensure the photo is clear and numbers are visible
- **App crashes**: Check Logcat in Android Studio for error messages

### Image Analysis Tips
- **Water Meter**: Ensure the meter display is clearly visible and in focus
- **Temperature/Humidity**: Make sure the sensor display shows readable numbers
- **Lighting**: Good lighting improves OCR accuracy
- **Distance**: Don't stand too close or too far from the display

## Next Steps

- Explore different measurement types
- Set up multiple projects for different purposes
- Use the reminder feature for follow-up measurements
- View insights and charts for your data

## Support

For issues or questions, check the main README.md file for more detailed information.


