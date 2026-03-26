# Backup Troubleshooting Guide

## Issue: No Backup Data Found After Reinstallation

If you're experiencing issues with backup data not being found after reinstalling the Core5 app, follow this troubleshooting guide.

## Quick Solutions

### 1. Manual Force Restore
1. Open the Core5 app
2. Go to the **Statistics** tab
3. Look for the **"Force Restore (After Reinstall)"** button
4. If visible, tap it to manually restore your backup data
5. Wait for the restoration to complete

### 2. Create a New Backup
If you still have your old data:
1. Go to the **Statistics** tab
2. Tap **"Create Backup"** to create a new backup
3. This will save your data to persistent storage locations

## Detailed Troubleshooting

### Check Backup Locations
The app searches for backups in these locations (in order of priority):

1. **MediaStore** - Most persistent across reinstalls
2. **Downloads/Core5Backups** - Persistent storage
3. **Documents/Core5Backups** - Persistent storage  
4. **App External Storage** - May not persist across reinstalls
5. **Root External Storage** - Persistent storage

### Common Issues and Solutions

#### Issue 1: Backup Files Exist But Not Found
**Symptoms:** You know you have backup files but the app can't find them

**Solutions:**
- Check file permissions on your device
- Ensure backup files have the correct naming pattern: `core5_backup_YYYY-MM-DD_HH-mm-ss.json`
- Try moving backup files to the Downloads folder manually

#### Issue 2: No Backup Files Found
**Symptoms:** No backup files exist in any location

**Solutions:**
- Check if you created backups before uninstalling
- Look in your device's file manager for any `.json` files with "core5_backup" in the name
- If you have old backup files, copy them to the Downloads folder

#### Issue 3: Permission Issues
**Symptoms:** App shows permission errors when trying to access backups

**Solutions:**
- Grant storage permissions to the app
- Go to Settings > Apps > Core5 > Permissions > Storage
- Enable "Allow all the time" for storage access

#### Issue 4: App Crashes During Restore
**Symptoms:** App crashes when trying to restore backup

**Solutions:**
- Restart the app
- Try the force restore option in Statistics
- Check if the backup file is corrupted (try a different backup file)

## Prevention Tips

### Before Reinstalling:
1. **Create a Manual Backup:**
   - Go to Statistics tab
   - Tap "Create Backup"
   - Note the backup location shown in the success message

2. **Verify Backup Creation:**
   - Check that backup files exist in Downloads/Core5Backups
   - Note the backup file name and location

3. **Test Backup Restoration:**
   - Try restoring the backup before uninstalling
   - Ensure the restoration works correctly

### After Reinstalling:
1. **Wait for Auto-Restore:**
   - The app automatically attempts to restore backups on first launch
   - Wait for the restoration process to complete

2. **Check Statistics Tab:**
   - Look for the "Force Restore" button
   - Use it if auto-restore didn't work

3. **Manual File Check:**
   - Use your device's file manager
   - Look in Downloads/Core5Backups for backup files

## Debug Information

### Enable Debug Logging
To help diagnose issues, enable debug logging:

1. Go to your device's Developer Options
2. Enable "USB Debugging"
3. Use ADB to view logs: `adb logcat | grep BackupService`

### Common Log Messages
- `"Found latest backup using MediaStore"` - Backup found in MediaStore
- `"Found latest backup in Downloads"` - Backup found in Downloads folder
- `"No backup files found in any location"` - No backups found anywhere
- `"Backup restored successfully"` - Restoration completed successfully

## Getting Help

If you're still experiencing issues:

1. **Check the logs** using the debug method above
2. **Note the exact error messages** shown in the app
3. **Document your steps** - what you did before and after reinstallation
4. **Contact support** with the following information:
   - Device model and Android version
   - App version
   - Error messages from logs
   - Steps you've already tried

## Backup File Format

Backup files are JSON files containing:
- Exercise definitions
- Workout session data
- User profile information
- Backup metadata (date, app version)

Example backup filename: `core5_backup_2024-01-15_14-30-25.json`

## Storage Locations Explained

### Persistent Locations (Survive Reinstall):
- **Downloads/Core5Backups** - Public downloads folder
- **Documents/Core5Backups** - Public documents folder
- **Root External Storage** - Device's main storage

### Non-Persistent Locations (Deleted on Uninstall):
- **App External Storage** - App-specific storage
- **App Internal Storage** - Private app storage

## Best Practices

1. **Regular Backups:** Create backups regularly, not just before reinstalling
2. **Multiple Locations:** The app automatically saves to multiple locations
3. **Verify Backups:** Test restoration before relying on backups
4. **Keep Backup Files:** Don't delete backup files manually unless necessary
5. **Update App:** Keep the app updated for the latest backup improvements

---

*This guide covers the most common backup issues. If your specific issue isn't covered, please contact support with detailed information about your situation.*

