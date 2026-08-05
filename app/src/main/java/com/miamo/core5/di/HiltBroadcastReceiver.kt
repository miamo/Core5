package com.miamo.core5.di

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.EntryPoints
import java.lang.reflect.Field
import javax.inject.Inject

/**
 * A Hilt-ready BroadcastReceiver that can be used for receivers registered in the AndroidManifest.
 * This class should be extended by your BroadcastReceiver.
 * 
 * This class handles dependency injection automatically in onReceive().
 * Subclasses should override onReceiveAfterInjection() instead of onReceive().
 * 
 * Subclasses must provide their EntryPoint class by overriding getEntryPointClass().
 * The EntryPoint should provide methods to get the dependencies that match the @Inject fields.
 */
abstract class HiltBroadcastReceiver : BroadcastReceiver() {
    
    /**
     * Subclasses must override this to provide their EntryPoint class.
     * The EntryPoint should provide methods to get dependencies.
     */
    protected abstract fun getEntryPointClass(): Class<*>
    
    override fun onReceive(context: Context, intent: Intent) {
        // Inject dependencies using the EntryPoint
        val entryPoint = EntryPoints.get(context.applicationContext, getEntryPointClass())
        injectDependencies(entryPoint)
        
        // Call the subclass's implementation
        onReceiveAfterInjection(context, intent)
    }
    
    /**
     * Uses reflection to find @Inject fields and inject them from the EntryPoint.
     */
    private fun injectDependencies(entryPoint: Any) {
        val receiverClass = this::class.java
        val entryPointClass = entryPoint.javaClass
        
        // Find all fields annotated with @Inject
        var currentClass: Class<*>? = receiverClass
        while (currentClass != null && currentClass != BroadcastReceiver::class.java) {
            for (field in currentClass.declaredFields) {
                if (field.isAnnotationPresent(Inject::class.java) && !field.isSynthetic) {
                    field.isAccessible = true
                    
                    // Try to find a method in the EntryPoint that returns this type
                    val fieldType = field.type
                    val methodName = getMethodNameForType(fieldType)
                    
                    try {
                        val method = entryPointClass.getMethod(methodName)
                        val dependency = method.invoke(entryPoint)
                        field.set(this, dependency)
                    } catch (e: Exception) {
                        throw RuntimeException(
                            "Failed to inject ${field.name} of type ${fieldType.simpleName} into ${receiverClass.simpleName}. " +
                            "Make sure your EntryPoint has a method named '$methodName' that returns ${fieldType.name}",
                            e
                        )
                    }
                }
            }
            currentClass = currentClass.superclass
        }
    }
    
    /**
     * Converts a type to a method name following JavaBean conventions.
     * Example: WorkoutSessionRepository -> workoutSessionRepository()
     */
    private fun getMethodNameForType(type: Class<*>): String {
        val simpleName = type.simpleName
        return simpleName[0].lowercaseChar() + simpleName.substring(1)
    }
    
    /**
     * Subclasses should override this method instead of onReceive().
     * This is called after dependencies have been injected.
     */
    protected abstract fun onReceiveAfterInjection(context: Context, intent: Intent)
}

