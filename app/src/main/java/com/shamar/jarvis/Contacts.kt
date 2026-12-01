package com.shamar.jarvis

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat

object Contacts {
    /** Finds a phone number for a contact name (best = shortest matching name). */
    fun findNumber(ctx: Context, name: String): String? {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return null
        val q = name.trim()
        if (q.isEmpty()) return null
        val c = ctx.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " LIKE ?",
            arrayOf("%" + q + "%"),
            null
        ) ?: return null
        c.use {
            var best: String? = null
            var bestName = ""
            while (it.moveToNext()) {
                val n = it.getString(0) ?: ""
                val num = it.getString(1) ?: ""
                if (num.isNotEmpty() && (best == null || n.length < bestName.length)) {
                    best = num
                    bestName = n
                }
            }
            return best
        }
    }
}
