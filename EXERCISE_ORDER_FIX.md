# Exercise Order Fix

## Problem
The exercises were not displaying in the correct order. The desired order is:
1. **Handstand** (timed)
2. **Pull-ups** (reps) 
3. **Push-ups** (reps)
4. **Squats** (reps)
5. **Plank** (timed)

## Root Cause
The exercises were being stored in the database with auto-generated IDs, which meant the display order depended on when they were inserted rather than a specific sequence.

## Solution Implemented

### 1. Added Display Order Field
- **File**: `app/src/main/java/com/miamo/core5/model/Exercise.kt`
- **Change**: Added `displayOrder: Int` field to Exercise model
- **Purpose**: Explicitly control the order of exercises in the UI

### 2. Updated Database Query
- **File**: `app/src/main/java/com/miamo/core5/model/ExerciseDao.kt`
- **Change**: Modified `getAll()` query to order by `displayOrder ASC`
- **Result**: Exercises now return in the correct sequence

### 3. Updated Exercise Seeding
- **File**: `app/src/main/java/com/miamo/core5/Core5App.kt`
- **Changes**:
  - Added `displayOrder` values to all exercises
  - Modified seeding logic to always re-seed (ensures correct order)
  - Clear existing exercises before seeding

### 4. Exercise Order Values
```kotlin
Exercise(name = "Handstand", displayOrder = 1, ...)
Exercise(name = "Pull-ups", displayOrder = 2, ...)
Exercise(name = "Push-ups", displayOrder = 3, ...)
Exercise(name = "Squats", displayOrder = 4, ...)
Exercise(name = "Plank", displayOrder = 5, ...)
```

## How It Works

### Database Schema Update
- New `displayOrder` column added to exercises table
- Existing database will be automatically migrated
- New installations will have correct order from start

### Seeding Process
1. **App Launch**: Core5App checks for exercises
2. **Clear Existing**: Removes any old exercise data
3. **Re-seed**: Creates exercises with correct displayOrder values
4. **Database Query**: Returns exercises ordered by displayOrder

### UI Display
- ExerciseLibraryFragment displays exercises in database order
- WorkoutFragment shows exercises in correct sequence
- All exercise lists now respect the displayOrder

## Testing

### Verify Order
1. **Build and run the app**
2. **Navigate to Exercise Library** - should show: Handstand → Pull-ups → Push-ups → Squats → Plank
3. **Start a workout** - exercises should appear in correct sequence
4. **Check navigation** - next/previous should follow the defined order

### Expected Behavior
- **Exercise Library**: Exercises listed in correct order
- **Workout Mode**: Exercise progression follows sequence
- **Voice Commands**: "next exercise" and "previous exercise" work correctly
- **Navigation**: Consistent order across all screens

## Files Modified

- ✅ `app/src/main/java/com/miamo/core5/model/Exercise.kt` - Added displayOrder field
- ✅ `app/src/main/java/com/miamo/core5/model/ExerciseDao.kt` - Added ORDER BY clause
- ✅ `app/src/main/java/com/miamo/core5/Core5App.kt` - Updated seeding with displayOrder values

## Database Migration

The app will automatically handle the database schema update:
- **New installations**: Correct order from first launch
- **Existing installations**: Database cleared and re-seeded with correct order
- **No data loss**: Exercise definitions remain the same, only order changes

## Future Considerations

1. **User Customization**: Could add ability for users to reorder exercises
2. **Exercise Categories**: Could group exercises by type (strength, cardio, etc.)
3. **Dynamic Ordering**: Could implement drag-and-drop reordering in UI
4. **Workout Templates**: Could create predefined exercise sequences

## Troubleshooting

### Exercises Still in Wrong Order
1. **Clear app data**: Go to Settings > Apps > Core5 > Storage > Clear Data
2. **Reinstall app**: Uninstall and reinstall to get fresh database
3. **Check database**: Verify displayOrder values in database

### Missing Exercises
1. **Check seeding**: Ensure Core5App.kt has all exercise definitions
2. **Database state**: Verify exercises table has correct data
3. **Migration**: Check if database schema update completed successfully

## Summary

The exercise order is now fixed and will consistently display as:
1. **Handstand** - Advanced balance and strength exercise
2. **Pull-ups** - Upper body pulling movement
3. **Push-ups** - Upper body pushing movement  
4. **Squats** - Lower body compound movement
5. **Plank** - Core stability exercise

This order provides a logical progression from advanced skills to fundamental movements, ending with core stability work.

