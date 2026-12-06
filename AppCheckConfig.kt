package com.example.data.remote

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Log
import android.widget.Toast
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

private const val TAG = "AppCheckInit"

/**
 * Debug builds use Firebase's debug provider and expose its generated token
 * in a local-only dialog for registration in Firebase Console.
 * Release builds always use Play Integrity; debug tokens are never accepted.
 */
fun configureAppCheck(context: Context) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        val appCheck = FirebaseAppCheck.getInstance()
        if (com.example.BuildConfig.DEBUG) {
            appCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.i(TAG, "Firebase App Check debug provider installed.")

            // This dialog is compiled into debug builds only. It is never shown
            // in the production APK and does not weaken release App Check.
            if (context is Activity) {
                appCheck.getAppCheckToken(false)
                    .addOnSuccessListener { appCheckToken ->
                        if (!context.isFinishing && !context.isDestroyed) {
                            val token = appCheckToken.token
                            AlertDialog.Builder(context)
                                .setTitle("Velocity Studio — Firebase Debug Token")
                                .setMessage(token)
                                .setPositiveButton("Copy token") { _, _ ->
                                    val clipboard = context.getSystemService(
                                        Context.CLIPBOARD_SERVICE
                                    ) as ClipboardManager
                                    clipboard.setPrimaryClip(
                                        ClipData.newPlainText("Firebase App Check debug token", token)
                                    )
                                    Toast.makeText(context, "Debug token copied", Toast.LENGTH_SHORT).show()
                                }
                                .setNegativeButton("Close", null)
                                .show()
                        }
                    }
                    .addOnFailureListener { error ->
                        Log.e(TAG, "Could not retrieve Firebase App Check debug token", error)
                    }
            }
        } else {
            appCheck.installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance()
            )
            Log.i(TAG, "Firebase App Check Play Integrity provider installed for release.")
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
