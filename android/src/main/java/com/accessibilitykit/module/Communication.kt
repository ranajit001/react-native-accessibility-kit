package com.accessibilitykit.module

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Phone
import com.accessibilitykit.KitAccessibilityService
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.WritableArray

internal object Communication {

    /** One person, with every matching number once. */
    private class Contact(val name: String?) {
        val phoneNumbers = linkedSetOf<String>()
    }

    fun searchContacts(
        service: KitAccessibilityService,
        query: String
    ): WritableArray {

        require(query.isNotBlank()) {
            "Search query cannot be empty."
        }

        // Check contacts permission.
        if (service.checkSelfPermission(Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            throw KitException(
                "PERMISSION_REQUIRED",
                "Add READ_CONTACTS to the app's manifest and let the user allow access to contacts."
            )
        }

        // Keeps the order of the rows, which are sorted by name.
        val contacts = linkedMapOf<String, Contact>()

        // Android contact search URI.
        val address = Uri.withAppendedPath(
            Phone.CONTENT_FILTER_URI,
            Uri.encode(query)
        )

        val columns = arrayOf(
            Phone.CONTACT_ID,
            Phone.DISPLAY_NAME,
            Phone.NUMBER
        )

        // Search existing contacts.
        service.contentResolver.query(
            address, columns, null, null, Phone.DISPLAY_NAME
        )?.use { rows ->

            while (rows.moveToNext()) {
                // Android gives one row per number. The same id means the same person.
                val contact = contacts.getOrPut(rows.getString(0)) { Contact(rows.getString(1)) }
                rows.getString(2)?.let { contact.phoneNumbers.add(it) }
            }
        }

        // These names must match IContact in types.ts.
        return contacts.entries.toJsArray { (id, contact) ->
            putString("id", id)
            putString("name", contact.name)
            putArray("phoneNumbers", Arguments.fromList(contact.phoneNumbers.toList()))
        }
    }
}