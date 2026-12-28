package com.accessibilitykit.module

/** An error with its own code, so that the app can react to it. TypeScript gets both. */
internal class KitException(val code: String, message: String) : Exception(message)
