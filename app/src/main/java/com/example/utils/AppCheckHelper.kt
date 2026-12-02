package com.example.utils

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val LOGCAT_APPCHECK_TAG = "AppCheck"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

/**
 * Initialise Firebase App Check avec le fournisseur Debug ou reCAPTCHA selon le type de build.
 *
 * En mode debug :
 * - Si un jeton `FIREBASE_APPCHECK_DEBUG_TOKEN` est transmis par l'Intent (cas AI Studio),
 *   il est persisté de manière synchrone avant l'installation de `DebugAppCheckProviderFactory`.
 * - Sinon (cas Android Studio sur poste local), `DebugAppCheckProviderFactory` est installé
 *   et le jeton debug généré est affiché dans Logcat sous le tag `"AppCheck"`.
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val prefs = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            val appCheck = FirebaseAppCheck.getInstance()

            if (!debugToken.isNullOrEmpty()) {
                // Écriture synchrone (.commit) requise avant l'initialisation du fournisseur debug
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
                Log.d(TAG, "App Check debug secret configured from Intent extra.")
            } else {
                appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
                val storedSecret = prefs.getString(DEBUG_SECRET_KEY, null)
                if (!storedSecret.isNullOrBlank()) {
                    Log.i(
                        LOGCAT_APPCHECK_TAG,
                        "Jeton debug App Check à enregistrer dans la console Firebase : $storedSecret"
                    )
                } else {
                    // Déclenche la génération du secret debug si absent puis l'affiche sous le tag "AppCheck"
                    appCheck.getAppCheckToken(false).addOnCompleteListener {
                        val generatedSecret = prefs.getString(DEBUG_SECRET_KEY, null)
                        if (!generatedSecret.isNullOrBlank()) {
                            Log.i(
                                LOGCAT_APPCHECK_TAG,
                                "Jeton debug App Check à enregistrer dans la console Firebase : $generatedSecret"
                            )
                        } else {
                            Log.i(
                                LOGCAT_APPCHECK_TAG,
                                "DebugAppCheckProviderFactory actif. Consultez Logcat (DebugAppCheckProvider) pour copier le jeton debug dans la console Firebase."
                            )
                        }
                    }
                }
            }
        } else {
            val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
