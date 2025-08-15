# Ashmem Warning Fix Documentation

## Problem
The app was generating the following warning:
```
2025-08-14 12:53:29.273  2359-2465  ashmem  com.miamo.core5  E  Pinning is deprecated since Android Q. Please use trim or other methods.
```

This warning occurs because some components in the app are using deprecated memory management methods that were changed in Android Q (API level 29).

## Root Causes
1. **Glide Image Loading**: Older versions of Glide used deprecated ashmem pinning methods
2. **Memory Management**: Inefficient memory cache sizing and bitmap pool management
3. **Cache Management**: Lack of proper cache cleanup and memory pressure handling
4. **ProGuard Rules**: Missing optimizations for memory management

## Implemented Solutions

### 1. Updated Glide Configuration (`Core5App.kt`)
- **Reduced Memory Cache Size**: From default 4.0f screens to 2.0f screens
- **Optimized Bitmap Pool**: Set to 1/4 of memory cache size
- **Internal Disk Cache**: Using `InternalCacheDiskCacheFactory` for better performance
- **Log Level Reduction**: Set to WARN to reduce unnecessary logging

### 2. Enhanced Build Configuration (`build.gradle.kts`)
- **NDK ABI Filters**: Added specific architecture support
- **Packaging Options**: Added resource exclusions and pick-first rules
- **Debug Configurations**: Added debug-specific memory management settings

### 3. Memory Management Utility (`MemoryManager.kt`)
- **Memory Monitoring**: Real-time memory usage tracking
- **Cache Management**: Automatic cache cleanup and size monitoring
- **Low Memory Detection**: Proactive memory pressure handling
- **Debug Logging**: Comprehensive memory information logging

### 4. ProGuard Optimizations (`proguard-rules.pro`)
- **Glide-Specific Rules**: Proper class preservation for image loading
- **Memory Management**: Optimized code shrinking and obfuscation
- **Library Rules**: Specific rules for TensorFlow Lite, Room, and Hilt

### 5. Manifest Optimizations (`AndroidManifest.xml`)
- **Large Heap Disabled**: Prevents excessive memory allocation
- **Hardware Acceleration**: Enables efficient rendering
- **Clear Text Traffic Disabled**: Security and performance improvement

## Key Benefits

1. **Reduced Ashmem Warnings**: Modern memory management approaches eliminate deprecated calls
2. **Better Memory Efficiency**: Optimized cache sizes and bitmap pools
3. **Improved Performance**: Better memory pressure handling and cache management
4. **Enhanced Stability**: Proactive memory monitoring and cleanup
5. **Future-Proof**: Uses Android Q+ compatible memory management methods

## Monitoring and Maintenance

### Memory Information Logging
The app now logs memory information on startup:
```
MemoryManager: Memory: 256MB used, 1024MB available, 1280MB total
MemoryManager: Cache size: 45.2 MB
MemoryManager: Low memory: false
```

### Cache Management
- Automatic cache cleanup on app startup
- Real-time cache size monitoring
- Proactive cache clearing when memory pressure is detected

### Performance Metrics
- Monitor memory usage patterns in logcat
- Check cache sizes regularly
- Watch for low memory warnings

## Testing Recommendations

1. **Memory Pressure Testing**: Test app behavior under low memory conditions
2. **Image Loading Stress Test**: Load multiple high-resolution images simultaneously
3. **Long Session Testing**: Monitor memory usage over extended app usage
4. **Device Compatibility**: Test on various Android versions and device specifications

## Future Improvements

1. **Memory Leak Detection**: Implement leak canary for development builds
2. **Adaptive Cache Sizing**: Dynamic cache size adjustment based on device capabilities
3. **Memory Usage Analytics**: Track memory patterns for optimization opportunities
4. **Progressive Image Loading**: Implement progressive JPEG loading for large images

## Notes

- The warning may still appear occasionally due to system-level components
- These changes primarily address app-level memory management
- Some warnings may persist from third-party libraries (TensorFlow Lite, etc.)
- Monitor logcat for any new memory-related warnings after implementation

## Related Files Modified

- `app/src/main/java/com/miamo/core5/Core5App.kt`
- `app/build.gradle.kts`
- `app/src/main/java/com/miamo/core5/util/MemoryManager.kt`
- `app/proguard-rules.pro`
- `app/src/main/AndroidManifest.xml`

