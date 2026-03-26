# Modern Android Storage Implementation

## Overview

This document explains the modern Android storage implementation for the Core5 app, which properly handles storage permissions and uses appropriate APIs for different Android versions.

## Storage Permission Strategy

### Android Version-Specific Permissions

#### Android 13+ (API 33+)
- **Primary**: `READ_MEDIA_IMAGES` and `READ_MEDIA_VIDEO`
- **Purpose**: Access to media files (images, videos)
- **Implementation**: Use MediaStore APIs for file access

#### Android 11+ (API 30+)
- **Primary**: `MANAGE_EXTERNAL_STORAGE`
- **Purpose**: Full file system access
- **Implementation**: Use `Environment.isExternalStorageManager()` to check permission

#### Android 10 (API 29)
- **Primary**: No special permissions needed for app-specific directories
- **Purpose**: Access to app's own directories
- **Implementation**: Use app-specific external storage directories

#### Android 9 and below (API 28-)
- **Primary**: `READ_EXTERNAL_STORAGE` and `WRITE_EXTERNAL_STORAGE`
- **Purpose**: General file system access
- **Implementation**: Traditional file system APIs

## Implementation Details

### StoragePermissionManager

The `StoragePermissionManager` class provides centralized permission checking:

```kotlin
// Check if app has appropriate storage permissions
StoragePermissionManager.hasStoragePermission(context)

// Check if storage permissions are needed for current Android version
StoragePermissionManager.needsStoragePermission()

// Check if app can access external storage
StoragePermissionManager.canAccessExternalStorage(context)

// Get the required permission for current Android version
StoragePermissionManager.getRequiredStoragePermission()

// Check if app can write to external storage
StoragePermissionManager.canWriteToExternalStorage(context)
```

### BackupService Updates

The `BackupService` now uses modern storage APIs:

1. **Context-Aware Directory Selection**: Uses `getBackupDirectory(context)` to select appropriate storage location
2. **Permission Checking**: Verifies storage permissions before attempting file operations
3. **Fallback Strategy**: Multiple fallback locations if primary location is unavailable
4. **MediaStore Integration**: Uses MediaStore for persistent storage across app reinstalls

### Storage Locations Priority

1. **MediaStore** (most persistent across reinstalls)
2. **App-specific external directory** (Android 10+)
3. **Downloads directory** (if permissions allow)
4. **Documents directory** (if permissions allow)
5. **App internal directory** (last resort, deleted on uninstall)

## Permission Request Flow

### MainActivity Integration

```kotlin
// Storage permission launcher
private val storagePermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestPermission()
) { isGranted ->
    if (isGranted) {
        Log.d("MainActivity", "Storage permission granted")
    } else {
        // Show user message about storage permission
    }
}

// Check and request storage permission
private fun checkStoragePermission() {
    if (!StoragePermissionManager.hasStoragePermission(this)) {
        val permission = StoragePermissionManager.getRequiredStoragePermission()
        storagePermissionLauncher.launch(permission)
    }
}
```

### AndroidManifest.xml Permissions

```xml
<!-- Storage permissions for different Android versions -->
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" 
    android:maxSdkVersion="32" />
<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" 
    android:maxSdkVersion="28" />

<!-- Android 13+ media permissions -->
<uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
<uses-permission android:name="android.permission.READ_MEDIA_VIDEO" />

<!-- Android 11+ all files access -->
<uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE" 
    tools:ignore="ScopedStorage" />
```

## Benefits of Modern Implementation

### 1. **Android Version Compatibility**
- Properly handles different permission models across Android versions
- Uses appropriate APIs for each Android version
- Avoids deprecated permission usage

### 2. **Improved User Experience**
- Clear permission requests with proper rationale
- Graceful fallback when permissions are denied
- Better error handling and user feedback

### 3. **Enhanced Backup Reliability**
- Multiple storage locations for redundancy
- Persistent storage across app reinstalls
- Better file access reliability

### 4. **Future-Proof Design**
- Ready for future Android versions
- Uses modern Android storage APIs
- Follows Android best practices

## Testing Considerations

### Permission Testing
- Test on different Android versions (API 23-33+)
- Verify permission requests appear correctly
- Test permission denial scenarios
- Verify fallback behavior when permissions denied

### Storage Testing
- Test backup creation with different permission states
- Verify backup restoration works across app reinstalls
- Test storage location fallback behavior
- Verify MediaStore integration works correctly

### Edge Cases
- Test on devices with limited storage
- Test on devices with different storage configurations
- Verify behavior when storage is full
- Test with different file system types

## Migration Notes

### From Legacy Implementation
- Removed direct file system access without permission checks
- Added proper permission request handling
- Updated to use context-aware directory selection
- Enhanced error handling and user feedback

### Breaking Changes
- `getBackupDirectory()` now requires `Context` parameter
- `listAllBackups()` now requires `Context` parameter
- `getBackupStorageLocations()` now requires `Context` parameter

## Best Practices

### 1. **Always Check Permissions**
```kotlin
if (!StoragePermissionManager.hasStoragePermission(context)) {
    // Request permission or use fallback
}
```

### 2. **Use Context-Aware Methods**
```kotlin
// Always pass context to storage methods
val backupDir = getBackupDirectory(context)
val locations = getBackupStorageLocations(context)
```

### 3. **Handle Permission Denial Gracefully**
```kotlin
// Provide fallback options when permissions denied
if (!hasStoragePermission) {
    // Use app-specific storage or show user guidance
}
```

### 4. **Test Across Android Versions**
- Test on multiple Android versions
- Verify permission behavior on each version
- Test storage access patterns

## Troubleshooting

### Common Issues

#### Permission Not Granted
- **Symptom**: Backup operations fail with permission errors
- **Solution**: Check if appropriate permission is requested and granted
- **Debug**: Use `StoragePermissionManager.hasStoragePermission(context)`

#### Storage Location Not Accessible
- **Symptom**: Cannot write to selected storage location
- **Solution**: Check fallback locations and permissions
- **Debug**: Log storage directory accessibility and permissions

#### MediaStore Integration Issues
- **Symptom**: MediaStore backups not found after reinstall
- **Solution**: Verify MediaStore file creation and query logic
- **Debug**: Check MediaStore file listing and access

### Debug Information

Enable detailed logging to troubleshoot storage issues:

```kotlin
Log.d("BackupService", "Storage permission: ${StoragePermissionManager.hasStoragePermission(context)}")
Log.d("BackupService", "Can access external storage: ${StoragePermissionManager.canAccessExternalStorage(context)}")
Log.d("BackupService", "Backup directory: ${getBackupDirectory(context).absolutePath}")
```

---

*This implementation ensures reliable backup functionality across all Android versions while following modern Android development best practices.*

