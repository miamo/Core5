# Photo Item Design Optionen

## Übersicht
Die Core5-App bietet zwei verschiedene Design-Varianten für Photo-Items, die je nach gewünschtem Look und Feel gewählt werden können.

## Design-Varianten

### 1. Standard Design (`item_photo.xml`)
**Datei**: `app/src/main/res/layout/item_photo.xml`

**Eigenschaften**:
- **Elevation**: 3dp (deutlicher Schatten)
- **Corner Radius**: 12dp (abgerundete Ecken)
- **Stroke**: 1dp mit `@color/surface_medium`
- **Padding**: 8dp (kompakter)
- **Bildgröße**: 96dp x 96dp
- **Textgröße**: 14sp

**Verwendung**:
```kotlin
val adapter = PhotoAdapterExample(
    context = context,
    photos = photos,
    onPhotoClick = { photo -> /* ... */ },
    useFlatDesign = false // Standard
)
```

**Vorteile**:
- Klare visuelle Trennung
- Professionelles Aussehen
- Gute Lesbarkeit

### 2. Flat Design (`item_photo_flat.xml`)
**Datei**: `app/src/main/res/layout/item_photo_flat.xml`

**Eigenschaften**:
- **Elevation**: 1dp (subtiler Schatten)
- **Corner Radius**: 16dp (stärker abgerundet)
- **Stroke**: 1dp mit `@color/surface_light`
- **Padding**: 12dp (luftiger)
- **Bildgröße**: 100dp x 100dp
- **Textgröße**: 13sp mit `sans-serif-medium`

**Verwendung**:
```kotlin
val adapter = PhotoAdapterExample(
    context = context,
    photos = photos,
    onPhotoClick = { photo -> /* ... */ },
    useFlatDesign = true // Flat Design
)
```

**Vorteile**:
- Modernes, minimalistisches Design
- Bessere Touch-Bedienung (größere Bilder)
- Konsistent mit Material Design 3

## Gemeinsame Features

Beide Designs bieten:
- **Clickable Cards**: `android:clickable="true"`
- **Ripple Effect**: `android:foreground="?android:attr/selectableItemBackground"`
- **Placeholder Support**: `@drawable/photo_placeholder`
- **Responsive Text**: `android:maxLines="2"` mit Ellipsis
- **Konsistente Farben**: Verwendet die App-Farbpalette

## Design-Entscheidungen

### Wann Standard Design verwenden?
- **Hauptlisten**: Wo klare Trennung wichtig ist
- **Dunkle Themes**: Höhere Elevation für bessere Sichtbarkeit
- **Kompakte Layouts**: Weniger Padding für mehr Items

### Wann Flat Design verwenden?
- **Moderne UI**: Material Design 3 Stil
- **Touch-fokusierte Apps**: Größere Bilder für bessere Bedienung
- **Helle Themes**: Subtile Schatten für elegantes Aussehen

## Anpassung

### Eigene Designs erstellen:
1. Neue Layout-Datei erstellen (z.B. `item_photo_custom.xml`)
2. Adapter erweitern um neue ViewType
3. `onCreateViewHolder` entsprechend anpassen

### Beispiel für Custom Design:
```kotlin
class CustomPhotoAdapter(
    private val context: Context,
    private val photos: List<PhotoItem>,
    private val onPhotoClick: (PhotoItem) -> Unit,
    private val designType: PhotoDesignType = PhotoDesignType.STANDARD
) : RecyclerView.Adapter<CustomPhotoAdapter.PhotoViewHolder>() {

    enum class PhotoDesignType {
        STANDARD, FLAT, CUSTOM
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PhotoViewHolder {
        val layoutRes = when (designType) {
            PhotoDesignType.STANDARD -> R.layout.item_photo
            PhotoDesignType.FLAT -> R.layout.item_photo_flat
            PhotoDesignType.CUSTOM -> R.layout.item_photo_custom
        }
        
        val view = LayoutInflater.from(context).inflate(layoutRes, parent, false)
        return PhotoViewHolder(view)
    }
}
```

## Performance-Optimierungen

### ViewHolder-Pattern:
```kotlin
class PhotoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    val imageView: ImageView = itemView.findViewById(R.id.image_photo)
    val dateText: TextView = itemView.findViewById(R.id.photoDateText)
    
    // Einmalige Bindung der Views
    init {
        // Zusätzliche Setup-Logik hier
    }
}
```

### DiffUtil für Updates:
```kotlin
class PhotoDiffCallback : DiffUtil.ItemCallback<PhotoItem>() {
    override fun areItemsTheSame(oldItem: PhotoItem, newItem: PhotoItem): Boolean {
        return oldItem.id == newItem.id
    }
    
    override fun areContentsTheSame(oldItem: PhotoItem, newItem: PhotoItem): Boolean {
        return oldItem == newItem
    }
}

// Verwendung:
val diffCallback = PhotoDiffCallback()
val diffResult = DiffUtil.calculateDiff(diffCallback)
diffResult.dispatchUpdatesTo(adapter)
```

## Best Practices

1. **Konsistenz**: Verwenden Sie das gleiche Design in der gesamten App
2. **Performance**: Verwenden Sie ViewHolder-Pattern und DiffUtil
3. **Accessibility**: Stellen Sie sicher, dass alle Elemente zugänglich sind
4. **Testing**: Testen Sie beide Designs auf verschiedenen Geräten
5. **User Preferences**: Erwägen Sie, Benutzern die Wahl zu lassen

## Troubleshooting

### Häufige Probleme:

1. **Layout nicht gefunden**: Überprüfen Sie die Layout-Ressourcen-IDs
2. **Performance-Probleme**: Verwenden Sie ViewHolder und DiffUtil
3. **Design-Inkonsistenzen**: Stellen Sie sicher, dass alle Farben definiert sind
4. **Touch-Probleme**: Überprüfen Sie `android:clickable` und `android:focusable`

### Debug-Tipps:
```kotlin
// Debug-Logging aktivieren
if (BuildConfig.DEBUG) {
    Log.d("PhotoAdapter", "Design: ${if (useFlatDesign) "Flat" else "Standard"}")
    Log.d("PhotoAdapter", "Photos count: ${photos.size}")
}
```
