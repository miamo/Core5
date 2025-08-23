# Glide Integration für Core5

## Übersicht
Glide ist eine effiziente Bildverwaltungsbibliothek für Android, die für das Laden von Fotos in der Core5-App verwendet wird.

## Abhängigkeiten hinzufügen

Fügen Sie folgende Abhängigkeiten zu Ihrer `app/build.gradle` Datei hinzu:

```gradle
dependencies {
    // Glide für Bildverwaltung
    implementation 'com.github.bumptech.glide:glide:4.16.0'
    annotationProcessor 'com.github.bumptech.glide:compiler:4.16.0'
    
    // Optional: Glide Module für erweiterte Funktionen
    implementation 'com.github.bumptech.glide:annotations:4.16.0'
}
```

## Verwendung

### 1. Grundlegende Bildverwaltung

```kotlin
// Einfaches Bild laden
Glide.with(context)
    .load(imageUri)
    .into(imageView)

// Mit Placeholder und Fehlerbehandlung
Glide.with(context)
    .load(imageUri)
    .placeholder(R.drawable.photo_placeholder)
    .error(R.drawable.photo_placeholder)
    .into(imageView)
```

### 2. Erweiterte Optionen

```kotlin
val requestOptions = RequestOptions()
    .diskCacheStrategy(DiskCacheStrategy.ALL)
    .placeholder(R.drawable.photo_placeholder)
    .error(R.drawable.photo_placeholder)
    .centerCrop()
    .override(300, 300)

Glide.with(context)
    .load(imageUri)
    .apply(requestOptions)
    .into(imageView)
```

### 3. Callback-Behandlung

```kotlin
Glide.with(context)
    .load(imageUri)
    .listener(object : RequestListener<Drawable> {
        override fun onLoadFailed(
            e: GlideException?,
            model: Any?,
            target: Target<Drawable>?,
            isFirstResource: Boolean
        ): Boolean {
            // Fehlerbehandlung
            return false
        }

        override fun onResourceReady(
            resource: Drawable?,
            model: Any?,
            target: Target<Drawable>?,
            dataSource: DataSource?,
            isFirstResource: Boolean
        ): Boolean {
            // Erfolgreich geladen
            return false
        }
    })
    .into(imageView)
```

## Performance-Optimierungen

### 1. Caching
```kotlin
// Alle Bilder cachen
.diskCacheStrategy(DiskCacheStrategy.ALL)

// Nur Originale cachen
.diskCacheStrategy(DiskCacheStrategy.DATA)

// Kein Caching
.diskCacheStrategy(DiskCacheStrategy.NONE)
```

### 2. Bildgröße optimieren
```kotlin
// Bild auf bestimmte Größe skalieren
.override(300, 300)

// Nur Breite anpassen, Höhe proportional
.override(300, Target.SIZE_ORIGINAL)
```

### 3. Memory Management
```kotlin
// Memory-Cache deaktivieren (nur für große Bilder)
.skipMemoryCache(true)

// Speicher freigeben
Glide.get(context).clearMemory()
```

## Fehlerbehandlung

### 1. Placeholder-Bilder
```kotlin
.placeholder(R.drawable.loading_placeholder)
.error(R.drawable.error_placeholder)
.fallback(R.drawable.fallback_placeholder)
```

### 2. Timeout-Einstellungen
```kotlin
val requestOptions = RequestOptions()
    .timeout(10000) // 10 Sekunden Timeout

Glide.with(context)
    .load(imageUri)
    .apply(requestOptions)
    .into(imageView)
```

## RecyclerView Integration

### 1. ViewHolder-Optimierung
```kotlin
override fun onViewRecycled(holder: PhotoViewHolder) {
    super.onViewRecycled(holder)
    // Glide-Requests abbrechen, wenn View recycelt wird
    Glide.with(context).clear(holder.imageView)
}
```

### 2. Scroll-Performance
```kotlin
// Scroll-Performance verbessern
recyclerView.setHasFixedSize(true)
recyclerView.setItemViewCacheSize(20)
```

## Troubleshooting

### Häufige Probleme:

1. **OutOfMemoryError**: Reduzieren Sie die Bildgröße mit `.override()`
2. **Bilder werden nicht angezeigt**: Überprüfen Sie URI-Berechtigungen
3. **Langsame Ladezeiten**: Aktivieren Sie Caching und optimieren Sie Bildgrößen

### Debug-Modus aktivieren:
```kotlin
if (BuildConfig.DEBUG) {
    Glide.with(context).setLogLevel(Log.DEBUG)
}
```

## Alternative Bibliotheken

Falls Glide nicht Ihren Anforderungen entspricht:

- **Coil**: Moderne Kotlin-First Bildverwaltungsbibliothek
- **Picasso**: Einfache, aber effektive Bildverwaltung
- **Fresco**: Facebook's Bildverwaltungsbibliothek

## Weitere Ressourcen

- [Glide GitHub](https://github.com/bumptech/glide)
- [Glide Dokumentation](https://bumptech.github.io/glide/)
- [Android Developer Guide - Bilder laden](https://developer.android.com/topic/performance/graphics/load-bitmap)
