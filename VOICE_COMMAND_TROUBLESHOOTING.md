# Voice Command Troubleshooting Guide

## Overview
Voice commands in Core5 allow you to control workouts and navigate the app using voice. This guide helps you troubleshoot common issues.

## How Voice Commands Work
1. **Permission Required**: Microphone access is required
2. **Contextual Activation**: Voice commands only work during specific exercises (Handstand, Plank)
3. **Profile Settings**: Each user profile has its own voice command settings
4. **Available Commands**: See list below

## Available Voice Commands

### Workout Control
- "start workout" / "begin workout"
- "start timer" / "begin timer"
- "pause workout" / "pause timer"
- "stop workout" / "stop timer"
- "next exercise" / "previous exercise"
- "finish workout"

### Counter Control
- "count rep" / "count repetition" / "add rep"
- "increment" / "decrement"
- "reset counter"

### Navigation
- "go to settings" / "go to workout" / "go to library"
- "go to statistics" / "go to photos"

### German Commands
- "workout starten" / "timer starten"
- "übung beenden" / "nächste übung" / "vorherige übung"
- "wiederholung zählen" / "zähler zurücksetzen"

## Common Issues and Solutions

### Issue 1: Voice Commands Not Working
**Symptoms**: Voice commands don't respond to speech
**Solutions**:
1. Check if voice commands are enabled in Settings
2. Ensure microphone permission is granted
3. Verify you're doing a supported exercise (Handstand/Plank)
4. Check if the device supports speech recognition

### Issue 2: Microphone Permission Denied
**Symptoms**: App shows "Microphone permission required" message
**Solutions**:
1. Go to Settings > Apps > Core5 > Permissions
2. Enable "Microphone" permission
3. Or re-enable voice commands in the app settings

### Issue 3: Voice Commands Only Work During Specific Exercises
**Symptoms**: Voice commands work during Handstand/Plank but not other exercises
**Current Limitation**: This is by design for safety reasons
**Workaround**: Use manual controls for other exercises

### Issue 4: Voice Commands Stop Working
**Symptoms**: Voice commands work initially but stop responding
**Solutions**:
1. Restart the workout session
2. Check if the exercise type changed
3. Re-enable voice commands in settings

## Testing Voice Commands

### Method 1: Settings Test
1. Go to Settings
2. Enable Voice Commands for your profile
3. Click "Test Voice Commands" button
4. Say a command like "go to settings"
5. You should see a confirmation message

### Method 2: During Workout
1. Start a workout with Handstand or Plank
2. Voice commands should activate automatically
3. Say commands like "count rep" or "next exercise"
4. Check if the command is executed

## Debug Information

### Logs to Check
- Look for "VoiceCommandManager" tags in Android logs
- Check for permission-related messages
- Verify speech recognition availability

### Device Compatibility
- Requires Android 4.1+ (API level 16+)
- Device must support SpeechRecognizer API
- Internet connection may be required for some features

## Getting Help

If voice commands still don't work:
1. Check the troubleshooting steps above
2. Verify your device supports speech recognition
3. Try the TestFragment for basic functionality testing
4. Check app permissions in system settings
5. Restart the app and try again

## Future Improvements
- Support for more exercises
- Custom voice command training
- Offline voice recognition
- Multi-language support expansion



