# Voice Commands Feature

## Overview
The Voice Commands feature allows you to control your workout hands-free using voice commands. This is especially useful when your phone is in your pocket during exercises or when you want to keep your hands free for the workout.

## Features
- **Hands-free workout control** - Control timers, counting, and workout flow without touching your phone
- **Natural language commands** - Use everyday phrases like "start counting" or "stop timer"
- **Continuous listening** - The system automatically restarts listening after each command
- **Smart error handling** - Automatically recovers from temporary recognition errors
- **Visual feedback** - Clear status indicators and snackbar notifications

## Available Voice Commands

### Timer Control
- **"start timer"** or **"begin timer"** - Starts the workout timer
- **"stop timer"** or **"end timer"** - Stops the workout timer
- **"start workout"** or **"begin workout"** - Alternative phrases for starting
- **"stop workout"** or **"end workout"** or **"finish workout"** - Alternative phrases for stopping

### Automatic Counting Control
- **"start counting"** or **"begin counting"** - Enables automatic rep counting
- **"stop counting"** or **"end counting"** - Disables automatic rep counting
- **"start reps"** or **"begin reps"** - Alternative phrases for counting
- **"stop reps"** or **"end reps"** - Alternative phrases for stopping

### Workout Flow Control
- **"pause"** or **"pause workout"** - Pauses the current workout
- **"resume"** or **"resume workout"** - Resumes a paused workout
- **"next"** or **"next exercise"** - Moves to the next exercise
- **"previous"** or **"previous exercise"** - Moves to the previous exercise

### Manual Rep Control
- **"add rep"** or **"plus one"** - Manually increments the rep counter
- **"remove rep"** or **"minus one"** - Manually decrements the rep counter

## How to Use

### 1. Enable Voice Commands
1. Select an exercise that supports automatic counting (squats, push-ups, or pull-ups)
2. Tap the **"Enable Voice Commands"** button
3. The button will turn red and show "Disable Voice Commands"
4. The status text will show "Voice commands active - Say 'start counting' or 'stop timer'!"

### 2. Speak Commands
- Speak clearly and naturally
- Use any of the supported command phrases
- The system will provide visual feedback via snackbar messages
- Commands are processed automatically and the system continues listening

### 3. Disable Voice Commands
- Tap the **"Disable Voice Commands"** button
- The button will turn blue and show "Enable Voice Commands"
- The status text will show "Voice commands disabled"

## Technical Implementation

### Speech Recognition
- Uses Android's built-in `SpeechRecognizer` API
- Supports multiple languages based on device settings
- Automatically handles different accents and speech patterns
- Continuous listening with automatic restart on errors

### Error Handling
- **No speech detected** - Automatically restarts listening after 1 second
- **Speech timeout** - Automatically restarts listening after 1 second
- **Network errors** - Automatically restarts listening after 1 second
- **Other errors** - Logs error and shows user-friendly message

### Performance Optimizations
- Efficient command parsing using keyword matching
- Minimal memory footprint
- Automatic cleanup on fragment destruction
- Wake lock management for continuous operation

## Supported Exercises
Voice commands are only available for exercises that support automatic counting:
- **Squats** - Full voice command support
- **Push-ups** - Full voice command support  
- **Pull-ups** - Full voice command support

## Permissions Required
- `RECORD_AUDIO` - For speech recognition
- `WAKE_LOCK` - For continuous operation during workouts

## Troubleshooting

### Voice Commands Not Working
1. Check that microphone permission is granted
2. Ensure you're using a supported exercise (squats, push-ups, pull-ups)
3. Speak clearly and use supported command phrases
4. Check that voice commands are enabled (button should be red)

### Commands Not Recognized
1. Use the exact phrases listed above
2. Speak clearly and at normal volume
3. Avoid background noise
4. Try alternative phrases (e.g., "start counting" instead of "begin counting")

### Continuous Listening Issues
1. Check device microphone functionality
2. Ensure stable internet connection (for cloud speech recognition)
3. Restart the app if issues persist
4. Check device speech recognition settings

## Best Practices

### For Best Recognition
- Speak in a clear, normal voice
- Use supported command phrases
- Minimize background noise
- Keep phone microphone unobstructed

### During Workouts
- Enable voice commands before starting exercises
- Use simple, direct commands
- Wait for confirmation before continuing
- Keep phone accessible for visual feedback

### Battery Optimization
- Voice commands use minimal battery
- Automatic cleanup prevents memory leaks
- Efficient speech recognition processing

## Future Enhancements
- **Custom command phrases** - Allow users to define their own commands
- **Voice feedback** - Audio confirmation of recognized commands
- **Multi-language support** - Explicit language selection
- **Command history** - Log of recent voice commands
- **Voice training** - Improve recognition for individual users

## Technical Architecture

### Components
- `VoiceCommandManager` - Core speech recognition and command processing
- `WorkoutFragment` - UI integration and command execution
- Android Speech Recognition API - Native speech processing

### Data Flow
1. User speaks command → Speech Recognition API
2. Recognized text → VoiceCommandManager.parseVoiceCommand()
3. Parsed command → WorkoutFragment.handleVoiceCommand()
4. Command execution → UI update and feedback

### Error Recovery
- Automatic restart on temporary errors
- Graceful degradation on permanent errors
- User-friendly error messages
- Fallback to manual controls

## Integration with Existing Features
- **Automatic Counting** - Voice commands can start/stop automatic rep detection
- **Workout Timer** - Voice control for workout start/stop
- **Manual Counting** - Voice commands for manual rep increments/decrements
- **Exercise Navigation** - Voice control for moving between exercises

This voice command system provides a seamless, hands-free workout experience that integrates perfectly with your existing Core5 app features!

