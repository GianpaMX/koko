package io.github.gianpamx.koko.firebase

import android.content.Context

internal actual val firebaseTarget = FirebaseTarget.Android

internal actual fun platformFirebaseContext(context: Any?): Any? =
  requireNotNull(context as? Context) { "Pass the application context to initializeFirebase" }.applicationContext
