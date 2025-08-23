package com.miamo.core5.examples

import android.content.Context
import android.net.Uri
import androidx.recyclerview.widget.RecyclerView
import com.miamo.core5.adapters.PhotoAdapterExample
import com.miamo.core5.model.ProgressPhoto
import java.util.*

/**
 * Beispiel für die Verwendung des Photo-Adapters mit benutzerfreundlicher Datumsformatierung
 */
class PhotoUsageExample(private val context: Context) {

    /**
     * Beispiel-Fotos mit verschiedenen Datumsformaten
     */
    fun createSamplePhotos(): List<ProgressPhoto> {
        val calendar = Calendar.getInstance()
        
        return listOf(
            // Heute
            ProgressPhoto(
                id = 1,
                filePath = "content://media/external/images/media/1",
                date = calendar.timeInMillis,
                tag = "Heute",
                notes = "Heute aufgenommen"
            ),
            
            // Gestern
            ProgressPhoto(
                id = 2,
                filePath = "content://media/external/images/media/2",
                date = calendar.apply { add(Calendar.DAY_OF_YEAR, -1) }.timeInMillis,
                tag = "Gestern",
                notes = "Gestern aufgenommen"
            ),
            
            // Diese Woche
            ProgressPhoto(
                id = 3,
                filePath = "content://media/external/images/media/3",
                date = calendar.apply { add(Calendar.DAY_OF_YEAR, -3) }.timeInMillis,
                tag = "Diese Woche",
                notes = "Vor 3 Tagen"
            ),
            
            // Dieses Jahr
            ProgressPhoto(
                id = 4,
                filePath = "content://media/external/images/media/4",
                date = calendar.apply { 
                    set(Calendar.MONTH, Calendar.JANUARY)
                    set(Calendar.DAY_OF_MONTH, 15)
                }.timeInMillis,
                tag = "Januar",
                notes = "15. Januar"
            ),
            
            // Voriges Jahr
            ProgressPhoto(
                id = 5,
                filePath = "content://media/external/images/media/5",
                date = calendar.apply { 
                    add(Calendar.YEAR, -1)
                    set(Calendar.MONTH, Calendar.DECEMBER)
                    set(Calendar.DAY_OF_MONTH, 25)
                }.timeInMillis,
                tag = "Dezember 2023",
                notes = "25. Dezember 2023"
            )
        )
    }

    /**
     * Richtet den RecyclerView mit dem Photo-Adapter ein
     */
    fun setupRecyclerView(recyclerView: RecyclerView, useFlatDesign: Boolean = false) {
        val photos = createSamplePhotos()
        
        val adapter = PhotoAdapterExample(
            context = context,
            photos = photos,
            onPhotoClick = { photo ->
                handlePhotoClick(photo)
            },
            useFlatDesign = useFlatDesign
        )
        
        recyclerView.adapter = adapter
    }

    /**
     * Behandelt Klicks auf Fotos
     */
    private fun handlePhotoClick(photo: ProgressPhoto) {
        // Hier können Sie die Foto-Details anzeigen
        // z.B. einen Dialog öffnen oder zu einer Detail-Ansicht navigieren
        
        println("Foto geklickt: ID=${photo.id}, Datum=${Date(photo.date)}")
    }

    /**
     * Beispiel für die Aktualisierung der Fotos
     */
    fun updatePhotos(recyclerView: RecyclerView, newPhotos: List<ProgressPhoto>) {
        val adapter = recyclerView.adapter as? PhotoAdapterExample
        adapter?.let {
            // In einer echten App würden Sie hier DiffUtil verwenden
            // für bessere Performance bei Updates
            // TODO: Implementiere die tatsächliche Aktualisierung der Fotos
            println("Updating photos: ${newPhotos.size} new photos")
            it.notifyDataSetChanged()
        }
    }

    /**
     * Beispiel für das Hinzufügen eines neuen Fotos
     */
    fun addNewPhoto(recyclerView: RecyclerView, photoUri: Uri) {
        val adapter = recyclerView.adapter as? PhotoAdapterExample
        adapter?.let {
            val newPhoto = ProgressPhoto(
                id = System.currentTimeMillis().toInt(),
                filePath = photoUri.toString(),
                date = System.currentTimeMillis(),
                tag = "Neu",
                notes = "Neues Foto"
            )
            
            // In einer echten App würden Sie hier die Liste aktualisieren
            // und DiffUtil verwenden
            println("Adding new photo: ${newPhoto.filePath}")
            it.notifyItemInserted(0)
        }
    }
}

/**
 * Beispiel für die Verwendung in einem Fragment
 */
/*
class PhotosFragment : Fragment() {
    
    private lateinit var photoUsageExample: PhotoUsageExample
    private lateinit var recyclerView: RecyclerView
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        recyclerView = view.findViewById(R.id.recycler_photos)
        photoUsageExample = PhotoUsageExample(requireContext())
        
        // RecyclerView einrichten
        photoUsageExample.setupRecyclerView(recyclerView)
        
        // Layout-Manager setzen
        recyclerView.layoutManager = GridLayoutManager(context, 3)
    }
    
    // Weitere Fragment-Logik...
}
*/
