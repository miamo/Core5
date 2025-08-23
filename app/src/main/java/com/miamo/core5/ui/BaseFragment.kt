package com.miamo.core5.ui

import android.content.Context
import androidx.fragment.app.Fragment
import com.miamo.core5.util.LanguageManager

open class BaseFragment : Fragment() {
    
    override fun onAttach(context: Context) {
        super.onAttach(context)
        
        // Apply current language to fragment context
        val languageCode = LanguageManager.getCurrentLanguage(context)
        LanguageManager.applyLocaleToResources(context, languageCode)
    }
    
    override fun onResume() {
        super.onResume()
        
        // Check if language has changed and update if necessary
        val currentLanguage = LanguageManager.getCurrentLanguage(requireContext())
        if (currentLanguage != resources.configuration.locales[0].language) {
            LanguageManager.applyLocaleToResources(requireContext(), currentLanguage)
        }
    }
}
