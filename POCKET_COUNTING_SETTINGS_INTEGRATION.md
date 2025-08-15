# Pocket Counting Settings Integration

## Overview

The "Enable Pocket Counting" feature has been moved from the WorkoutFragment to a centralized Settings system that integrates with the User Profile system. This provides better organization and allows each user profile to have their own preferences.

## What Changed

### 1. **New Settings Fragment**
- **Location**: `app/src/main/java/com/miamo/core5/ui/SettingsFragment.kt`
- **Layout**: `app/src/main/res/layout/fragment_settings.xml`
- **Purpose**: Centralized app settings management

### 2. **Profile-Based Settings**
- **Pocket Counting**: Now controlled by `UserProfile.enableAutoCounting`
- **Voice Commands**: Now controlled by `UserProfile.enableVoiceCommands`
- **Progress Photos**: Now controlled by `UserProfile.enableProgressPhotos`
- **Achievements**: Now controlled by `UserProfile.enableAchievements`

### 3. **Navigation Updates**
- **New Tab**: Settings tab added to bottom navigation
- **Icon**: Custom settings icon (`ic_settings.xml`)
- **Replacement**: Photos tab replaced with Settings tab (due to 5-item limit)

## How It Works

### **Settings Fragment**
- Displays current profile name
- Shows switches for all feature toggles
- Automatically saves changes to the active profile
- Provides immediate feedback via Snackbar messages

### **Profile Integration**
- Each user profile stores their own preferences
- Settings are automatically applied when switching profiles
- Changes are persisted in the Room database

### **WorkoutFragment Updates**
- Now checks profile settings before enabling features
- Shows helpful messages when features are disabled
- Automatically disables features if they're turned off in profile
- Provides guidance to go to Settings to enable features

## User Experience

### **Before**
- Pocket counting toggle was in WorkoutFragment
- Settings were not persistent across app sessions
- No way to manage multiple users' preferences

### **After**
- **Settings Tab**: Dedicated settings page accessible from bottom navigation
- **Profile-Based**: Each user can have their own preferences
- **Persistent**: Settings are saved and restored automatically
- **Centralized**: All app settings in one place
- **Intuitive**: Clear feedback when features are disabled

## File Changes

### **New Files**
- `SettingsFragment.kt` - Main settings logic
- `fragment_settings.xml` - Settings UI layout
- `ic_settings.xml` - Settings icon

### **Modified Files**
- `UserProfile.kt` - Added settings fields
- `UserProfileViewModel.kt` - Added settings management
- `UserProfileRepository.kt` - Added settings persistence
- `WorkoutFragment.kt` - Integrated with profile settings
- `nav_graph.xml` - Added settings navigation
- `bottom_nav_menu.xml` - Added settings tab

## Usage Instructions

### **Accessing Settings**
1. Tap the **Settings** tab in bottom navigation
2. View current profile name at the top
3. Toggle features on/off using switches
4. Changes are automatically saved

### **Managing Pocket Counting**
1. Go to **Settings** tab
2. Toggle **"Pocket Counting"** switch
3. Return to **Workout** tab
4. Feature will be enabled/disabled based on setting

### **Profile-Specific Settings**
1. Go to **Profiles** tab
2. Switch to different user profile
3. Go to **Settings** tab
4. Configure settings for that specific profile

## Benefits

### **For Users**
- **Better Organization**: Settings are logically grouped
- **Profile Management**: Each family member can have their own preferences
- **Persistent Settings**: No need to reconfigure after app restart
- **Clear Feedback**: Know exactly where to enable/disable features

### **For Developers**
- **Cleaner Code**: Settings logic separated from workout logic
- **Scalable**: Easy to add new settings
- **Maintainable**: Centralized settings management
- **Consistent**: Uniform settings UI across the app

## Technical Implementation

### **Database Schema**
```kotlin
data class UserProfile(
    // ... existing fields ...
    val enableVoiceCommands: Boolean = true,
    val enableAutoCounting: Boolean = true,
    val enableProgressPhotos: Boolean = true,
    val enableAchievements: Boolean = true
)
```

### **Settings Observer Pattern**
```kotlin
userProfileViewModel.activeProfile.collectLatest { profile ->
    profile?.let { userProfile ->
        // Update UI based on profile settings
        buttonAutomaticCounting.isEnabled = userProfile.enableAutoCounting
        buttonVoiceCommands.isEnabled = userProfile.enableVoiceCommands
    }
}
```

### **Feature Validation**
```kotlin
buttonAutomaticCounting.setOnClickListener {
    // Check profile setting before enabling
    userProfileViewModel.activeProfile.value?.let { profile ->
        if (!profile.enableAutoCounting) {
            showSnackbar("Pocket counting is disabled in profile settings")
            return@setOnClickListener
        }
    }
    // ... enable feature logic
}
```

## Future Enhancements

### **Potential Additions**
- **Calibration Settings**: Move calibration to settings
- **Sound Preferences**: Volume, sound types, etc.
- **Workout Preferences**: Default durations, rest times
- **Privacy Settings**: Data sharing, analytics opt-out

### **Advanced Features**
- **Settings Import/Export**: Share settings between devices
- **Default Profiles**: Pre-configured profiles for common use cases
- **Settings Sync**: Cloud backup of user preferences
- **Accessibility**: Voice control for settings navigation

## Troubleshooting

### **Common Issues**
1. **Feature Not Working**: Check if it's enabled in Settings
2. **Settings Not Saving**: Ensure you're in the correct profile
3. **UI Not Updating**: Try switching profiles and back

### **Reset Settings**
1. Go to **Profiles** tab
2. Edit the profile
3. Reset individual settings or create new profile

## Conclusion

The pocket counting feature is now properly integrated into a comprehensive settings system that provides:

- **Better User Experience**: Centralized, intuitive settings management
- **Profile Flexibility**: Individual preferences for each user
- **Persistent Configuration**: Settings that survive app restarts
- **Scalable Architecture**: Easy to add new features and settings

This change makes the app more professional and user-friendly while maintaining all existing functionality.
