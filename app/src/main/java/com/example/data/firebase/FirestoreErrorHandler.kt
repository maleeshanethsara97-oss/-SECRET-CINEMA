package com.example.data.firebase

import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException

object FirestoreErrorHandler {
    private const val TAG = "SecretCinemaFirestore"

    fun userMessage(error: Throwable, context: String = "operation"): String {
        Log.e(TAG, "Firestore failure during $context", error)
        return when (error) {
            is FirebaseFirestoreException -> when (error.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "You do not have permission to perform this action."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "Cloud database is temporarily unavailable. Check your connection."
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                    "Request timed out. Please try again."
                FirebaseFirestoreException.Code.NOT_FOUND ->
                    "The requested item could not be found."
                FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                    "Please sign in with Google to continue."
                else -> "Database error during $context. Please try again."
            }
            is FirebaseNetworkException -> "No internet connection. Please check your network."
            else -> error.message?.take(120)?.ifBlank { null }
                ?: "Unable to complete $context. Please try again."
        }
    }
}
