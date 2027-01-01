package com.example.core

import android.util.Log
import com.example.BuildConfig

/**
 * Debug-only logger wrapper to avoid leaking user file paths, subtitles, or vocabulary in release builds.
 */
object SafeLogger {
    private const val DEFAULT_TAG = "Wordora"

    fun d(tag: String = DEFAULT_TAG, message: String) {
        if (BuildConfig.DEBUG) {
            Log.d(tag, message)
        }
    }

    fun w(tag: String = DEFAULT_TAG, message: String, throwable: Throwable? = null) {
        if (BuildConfig.DEBUG) {
            Log.w(tag, message, throwable)
        }
    }

    fun e(tag: String = DEFAULT_TAG, message: String, throwable: Throwable? = null) {
        if (BuildConfig.DEBUG) {
            Log.e(tag, message, throwable)
        }
    }
}
