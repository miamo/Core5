# Automatic Exercise Counting Feature

## Overview
The Core5 app now includes **automatic exercise counting** that works when your phone is in your pocket! This hybrid system combines sensor data and audio analysis to accurately detect and count your exercise repetitions.

## How It Works

### 🎯 **Hybrid Detection System**
- **Accelerometer**: Detects up/down movement patterns
- **Gyroscope**: Monitors body rotation and orientation
- **Microphone**: Listens for movement sounds to confirm detection
- **Kalman Filter**: Reduces false positives using advanced algorithms

### 📱 **Phone in Pocket Mode**
- Works with phone in front/back pocket
- Detects characteristic squat patterns (down-up movement)
- Provides audio feedback for each counted rep
- Visual feedback shows when reps are detected

## Supported Exercises

✅ **Squats** - Primary target for automatic counting  
✅ **Push-ups** - Works with phone in pocket  
✅ **Pull-ups** - Automatic detection supported  

## How to Use

### 1. **Enable Automatic Counting**
1. Select a supported exercise (e.g., Squats)
2. Tap **"Enable Pocket Counting"** button
3. Button turns red and shows "Disable Pocket Counting"
4. Status shows "Pocket counting active - Phone in pocket mode!"

### 2. **Start Your Workout**
1. Place phone in your pocket (front or back)
2. Start your exercise routine
3. The app will automatically detect and count each rep
4. You'll hear a beep sound for each counted rep
5. The counter area will flash briefly to confirm detection

### 3. **Disable When Done**
1. Tap **"Disable Pocket Counting"** button
2. Button returns to blue and shows "Enable Pocket Counting"
3. Status shows "Pocket counting disabled"

## Features

### 🎵 **Audio Feedback**
- Beep sound for each detected rep
- Different sounds for different exercises
- Fallback to system notification sound if needed

### 👁️ **Visual Feedback**
- Counter area flashes when rep is detected
- Status text shows current counting mode
- Button color changes to indicate state

### 🧠 **Smart Detection**
- Minimum 800ms between reps to prevent double-counting
- Confidence scoring reduces false positives
- Automatic fallback to manual counting if sensors fail

### 📊 **Real-time Monitoring**
- Live confidence scoring
- Sensor data analysis
- Pattern recognition for exercise types

## Technical Details

### **Detection Thresholds**
- **Acceleration**: Minimum 2.0 m/s² change
- **Rotation**: Minimum 0.5 rad/s change  
- **Audio**: Minimum 0.1 amplitude change
- **Timing**: Minimum 800ms between reps

### **Sensor Fusion**
- Combines multiple sensor inputs for accuracy
- Kalman filtering reduces noise and false positives
- Adaptive thresholds based on movement patterns

### **Performance Optimization**
- Efficient sensor sampling (50Hz)
- Background audio processing
- Minimal battery impact with wake lock management

## Troubleshooting

### **Not Counting Reps?**
1. Ensure phone is securely in pocket
2. Check that automatic counting is enabled
3. Verify exercise is supported (Squats, Push-ups, Pull-ups)
4. Try adjusting phone position in pocket

### **Too Many False Positives?**
1. Reduce movement while not exercising
2. Ensure phone is stable in pocket
3. Check for loose clothing that might cause movement

### **Battery Drain?**
1. Disable automatic counting when not needed
2. Close other apps using sensors
3. Check phone's sensor usage in settings

## Privacy & Permissions

### **Required Permissions**
- **Microphone**: For movement sound detection
- **Sensors**: Accelerometer and gyroscope access
- **Audio Settings**: For optimal microphone configuration

### **Data Handling**
- All sensor data is processed locally on your device
- No movement data is sent to external servers
- Audio is only used for movement detection, not recording

## Future Enhancements

🚀 **Planned Features**
- Machine learning for better pattern recognition
- Support for more exercise types
- Customizable detection sensitivity
- Workout form analysis and feedback

---

**Enjoy hands-free workout counting with Core5!** 🏋️‍♂️📱
