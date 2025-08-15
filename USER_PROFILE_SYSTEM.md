# User Profile System

## Overview
The Core5 app now supports multiple user profiles, allowing different people to exercise with personalized settings, workout preferences, and progress tracking. This is perfect for families, gym buddies, or personal trainers managing multiple clients.

## Features

### 🏃‍♂️ **Multiple User Profiles**
- Create unlimited user profiles
- Switch between profiles seamlessly
- Each profile maintains separate data and settings

### 📊 **Personalized Settings**
- **Basic Info**: Name, age, weight, height
- **Workout Level**: Beginner, Intermediate, Advanced, Expert
- **Memory Profile**: Performance, Balanced, Memory Saver, Custom
- **Preferences**: Workout duration, rest time, weekly goals

### 🎯 **Individual Progress Tracking**
- Personal records for each exercise
- Individual workout streaks
- Separate statistics and achievements
- Profile-specific workout history

### ⚙️ **Customizable Features**
- Voice command preferences per profile
- Auto-counting settings
- Progress photo preferences
- Achievement tracking settings

## How to Use

### 1. **Access Profiles**
- Navigate to the **Profiles** tab in bottom navigation
- View all existing user profiles
- See which profile is currently active

### 2. **Create New Profile**
- Tap **"Add New Profile"** button
- Enter profile information:
  - **Name**: Profile identifier
  - **Age**: For age-appropriate recommendations
  - **Weight**: In kilograms (for progress tracking)
  - **Height**: In centimeters (for BMI calculations)
  - **Workout Level**: Experience and fitness level
  - **Memory Profile**: Device performance optimization

### 3. **Switch Between Profiles**
- Tap on any profile card to make it active
- Active profile is highlighted with a blue indicator
- All workout data and settings switch to selected profile

### 4. **Edit Profile**
- Tap **"Edit"** button on any profile
- Modify profile information
- Changes are saved immediately

### 5. **Delete Profile**
- Tap **"Delete"** button on any profile
- Confirm deletion in dialog
- **Warning**: This action cannot be undone

## Profile Information

### **Basic Information**
```kotlin
data class UserProfile(
    val name: String,           // Profile name
    val age: Int,               // Age in years
    val weight: Float,          // Weight in kg
    val height: Float,          // Height in cm
    // ... other fields
)
```

### **Workout Levels**
- **BEGINNER**: New to exercise, basic movements
- **INTERMEDIATE**: Regular exercise routine
- **ADVANCED**: Experienced with complex movements
- **EXPERT**: Elite fitness level, advanced techniques

### **Memory Profiles**
- **Performance**: Optimized for speed and responsiveness
- **Balanced**: Good balance of performance and memory usage
- **Memory Saver**: Minimizes memory usage for older devices
- **Custom**: User-defined memory settings

### **Workout Preferences**
- **Preferred Duration**: Target workout length in minutes
- **Rest Time**: Seconds between exercises
- **Weekly Goal**: Target workouts per week
- **Favorite Exercises**: Preferred exercise list
- **Avoid Exercises**: Exercises to skip

## Technical Implementation

### **Database Schema**
- **Table**: `user_profiles`
- **Version**: Database updated to version 3
- **Migration**: Automatic migration from version 2 to 3

### **Architecture Components**
1. **UserProfile Model**: Data class with all profile information
2. **UserProfileDao**: Database access interface
3. **UserProfileRepository**: Business logic and data management
4. **UserProfileViewModel**: UI state management
5. **UserProfileFragment**: User interface

### **Data Flow**
```
Fragment → ViewModel → Repository → DAO → Database
    ↑                                    ↓
    ←────────── State Updates ←───────────
```

### **Dependency Injection**
- **Hilt**: Automatic dependency injection
- **DatabaseModule**: Provides database and repository instances
- **Singleton**: Repository instances shared across app

## Integration with Existing Features

### **Workout Sessions**
- Each workout session is associated with the active profile
- Profile-specific workout history
- Individual progress tracking

### **Statistics**
- Personal records per profile
- Individual workout streaks
- Profile-specific achievements

### **Voice Commands**
- Profile-specific voice command preferences
- Personalized workout instructions
- Individual command recognition

### **Progress Photos**
- Profile-specific photo collections
- Individual progress tracking
- Separate photo management

## Use Cases

### **Family Workouts**
- **Parent Profile**: Advanced level, 45 min workouts
- **Teen Profile**: Intermediate level, 30 min workouts
- **Child Profile**: Beginner level, 20 min workouts

### **Gym Buddies**
- **Profile A**: Focus on strength training
- **Profile B**: Focus on cardio and flexibility
- **Profile C**: Mixed workout routine

### **Personal Training**
- **Client 1**: Beginner, weight loss focus
- **Client 2**: Intermediate, muscle building
- **Client 3**: Advanced, sports performance

### **Multiple Devices**
- **Phone Profile**: Full feature set
- **Tablet Profile**: Memory-optimized settings
- **Old Device Profile**: Minimal memory usage

## Benefits

### **Personalization**
- Tailored workout recommendations
- Individual progress tracking
- Customized settings per user

### **Data Separation**
- Clean separation of workout data
- Individual statistics and achievements
- No data mixing between users

### **Flexibility**
- Easy profile switching
- Customizable preferences
- Scalable for multiple users

### **Progress Tracking**
- Individual personal records
- Separate workout streaks
- Profile-specific achievements

## Future Enhancements

### **Profile Templates**
- Pre-defined profile types
- Quick profile creation
- Industry-standard profiles

### **Profile Sharing**
- Export/import profiles
- Share profiles between devices
- Backup and restore functionality

### **Advanced Analytics**
- Profile comparison
- Progress visualization
- Performance insights

### **Social Features**
- Profile achievements
- Leaderboards
- Community challenges

## Troubleshooting

### **Profile Not Switching**
1. Check if profile is properly selected
2. Verify database migration completed
3. Restart app if issues persist

### **Data Not Saving**
1. Ensure profile is active
2. Check database permissions
3. Verify storage space available

### **Profile Creation Failed**
1. Check required fields are filled
2. Verify input format (numbers, text)
3. Ensure unique profile name

### **Performance Issues**
1. Check memory profile settings
2. Reduce number of profiles if needed
3. Clear app cache if necessary

## Summary

The User Profile System transforms Core5 from a single-user app to a multi-user fitness platform:

✅ **Multiple Profiles**: Unlimited user profiles with individual settings
✅ **Personalized Experience**: Custom workout preferences and progress tracking
✅ **Data Separation**: Clean separation of workout data between users
✅ **Easy Management**: Simple profile creation, editing, and switching
✅ **Flexible Integration**: Works seamlessly with all existing app features

This system makes Core5 perfect for families, gyms, personal trainers, and anyone who wants to manage multiple fitness profiles in one app!
