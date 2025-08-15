# Database Migration Fix

## Problem
After adding the `displayOrder` field to the Exercise model, the app crashed with a Room database schema mismatch error:

```
Room cannot verify the data integrity. Looks like you've changed schema but forgot to update the version number.
Expected identity hash: 21b6d01927439f8e10f05cc0c37004d2, found: 9cfc60d4488df39083e13837d50a3953
```

## Root Cause
Room detected that the database schema had changed (new `displayOrder` column added) but the database version number wasn't updated. Room requires explicit version management and migration strategies for schema changes.

**Additional Issue**: The app uses Hilt dependency injection with `DatabaseModule.kt`, which creates its own database builder. The migration was defined in `Core5Database.kt` but not applied to the Hilt-managed database builder.

## Solution Implemented

### 1. Updated Database Version
- **File**: `app/src/main/java/com/miamo/core5/model/Core5Database.kt`
- **Change**: Increased version from 1 to 2
- **Purpose**: Inform Room that the schema has changed

### 2. Added Migration Strategy
- **Migration**: `MIGRATION_1_2` from version 1 to 2
- **Actions**:
  - Add `displayOrder` column to exercises table
  - Set default value to 0 for existing records
  - Update existing exercises with correct displayOrder values

### 3. Migration Details
```kotlin
private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Add displayOrder column with default value 0
        database.execSQL("ALTER TABLE exercises ADD COLUMN displayOrder INTEGER NOT NULL DEFAULT 0")
        
        // Update existing exercises with correct displayOrder values
        database.execSQL("UPDATE exercises SET displayOrder = 1 WHERE name = 'Handstand'")
        database.execSQL("UPDATE exercises SET displayOrder = 2 WHERE name = 'Pull-ups'")
        database.execSQL("UPDATE exercises SET displayOrder = 3 WHERE name = 'Push-ups'")
        database.execSQL("UPDATE exercises SET displayOrder = 4 WHERE name = 'Squats'")
        database.execSQL("UPDATE exercises SET displayOrder = 5 WHERE name = 'Plank'")
    }
}
```

### 4. Applied Migration to Database Builder
```kotlin
// In DatabaseModule.kt
Room.databaseBuilder(appContext, Core5Database::class.java, "core5_database")
    .addCallback(callback)
    .addMigrations(Core5Database.MIGRATION_1_2)  // Add migration strategy
    .build()
```

### 5. Reverted Seeding Logic
- **File**: `app/src/main/java/com/miamo/core5/Core5App.kt`
- **Change**: Removed forced re-seeding (deleteAllExercises)
- **Reason**: Migration now handles existing data properly

## How It Works

### Migration Process
1. **App Launch**: Room detects database version mismatch
2. **Migration Trigger**: Room automatically runs MIGRATION_1_2
3. **Schema Update**: New `displayOrder` column added to exercises table
4. **Data Migration**: Existing exercises updated with correct displayOrder values
5. **Version Update**: Database version updated to 2
6. **Normal Operation**: App continues with updated schema

### Data Preservation
- **Existing exercises**: Kept with updated displayOrder values
- **User data**: Workout sessions, progress photos, etc. preserved
- **No data loss**: All existing information maintained

## Testing

### Verify Migration
1. **Build and run the app** - should not crash
2. **Check database**: Verify displayOrder column exists
3. **Exercise order**: Should display in correct sequence
4. **Existing data**: Should be preserved

### Expected Behavior
- **No crashes**: App launches normally
- **Correct order**: Exercises display as: Handstand → Pull-ups → Push-ups → Squats → Plank
- **Data intact**: All existing workout data preserved
- **Performance**: No noticeable delay from migration

## Files Modified

- ✅ `app/src/main/java/com/miamo/core5/model/Core5Database.kt` - Version update and migration definition
- ✅ `app/src/main/java/com/miamo/core5/di/DatabaseModule.kt` - Applied migration to database builder
- ✅ `app/src/main/java/com/miamo/core5/Core5App.kt` - Reverted seeding logic

## Database Schema Changes

### Before (Version 1)
```sql
CREATE TABLE exercises (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT,
    type TEXT,
    description TEXT,
    gifResName TEXT,
    tips TEXT,
    mistakes TEXT
);
```

### After (Version 2)
```sql
CREATE TABLE exercises (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT,
    type TEXT,
    description TEXT,
    gifResName TEXT,
    tips TEXT,
    mistakes TEXT,
    displayOrder INTEGER NOT NULL DEFAULT 0
);
```

## Future Schema Changes

When making future database schema changes:

1. **Increase version number** in `@Database` annotation
2. **Create migration strategy** for the version change
3. **Add migration** to database builder
4. **Test thoroughly** with existing data

### Example Pattern
```kotlin
@Database(
    entities = [...],
    version = NEW_VERSION,
    exportSchema = false
)

private val MIGRATION_OLD_NEW = object : Migration(OLD_VERSION, NEW_VERSION) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Migration logic here
    }
}

.addMigrations(MIGRATION_OLD_NEW)
```

## Troubleshooting

### Migration Still Failing
1. **Check version numbers**: Ensure migration covers correct version range
2. **Verify SQL syntax**: Test migration SQL statements
3. **Clear app data**: As last resort, clear app data to start fresh
4. **Check logs**: Look for specific migration error messages

### Data Issues After Migration
1. **Verify migration**: Check if migration completed successfully
2. **Check displayOrder values**: Ensure exercises have correct order values
3. **Database inspection**: Use database inspector to verify schema
4. **Re-run migration**: May need to handle edge cases

## Summary

The database migration fix ensures that:
- ✅ **Schema changes are handled properly** without crashes
- ✅ **Existing data is preserved** during updates
- ✅ **Exercise order is maintained** across app updates
- ✅ **Future schema changes** follow proper Room patterns

The app will now handle the `displayOrder` field addition gracefully and maintain the correct exercise sequence without data loss.
