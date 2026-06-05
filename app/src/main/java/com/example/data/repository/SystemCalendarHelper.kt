package com.example.data.repository

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.provider.CalendarContract
import android.util.Log
import androidx.core.content.ContextCompat
import java.util.TimeZone

data class CalendarEvent(
    val id: Long,
    val title: String,
    val description: String,
    val location: String,
    val startTime: Long,
    val endTime: Long
)

object SystemCalendarHelper {
    private const val TAG = "SystemCalendarHelper"

    /**
     * Checks if calendar read/write permissions are granted
     */
    fun checkCalendarPermissions(context: Context): Boolean {
        val readGranted = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

        val writeGranted = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.WRITE_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

        return readGranted && writeGranted
    }

    /**
     * Finds the primary or first available calendar ID on the device.
     * If none exists, returns null.
     */
    fun getCalendarId(context: Context): Long? {
        if (!checkCalendarPermissions(context)) {
            Log.e(TAG, "Permissions not granted for calendar access.")
            return null
        }

        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.IS_PRIMARY
        )

        var cursor: Cursor? = null
        try {
            cursor = context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                null,
                null,
                null
            )

            if (cursor != null && cursor.moveToFirst()) {
                val idIndex = cursor.getColumnIndex(CalendarContract.Calendars._ID)
                val primaryIndex = cursor.getColumnIndex(CalendarContract.Calendars.IS_PRIMARY)

                // Search for primary first
                var fallbackId: Long? = null
                do {
                    val id = cursor.getLong(idIndex)
                    val isPrimary = if (primaryIndex >= 0) cursor.getInt(primaryIndex) else 0
                    if (isPrimary == 1) {
                        return id
                    }
                    if (fallbackId == null) {
                        fallbackId = id
                    }
                } while (cursor.moveToNext())

                return fallbackId
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error querying calendars", e)
        } finally {
            cursor?.close()
        }

        return null
    }

    /**
     * Inserts an event into the device's native calendar provider.
     * Returns the created event row ID or null if failed.
     */
    fun createCalendarEvent(
        context: Context,
        title: String,
        description: String,
        startTimeMs: Long,
        endTimeMs: Long,
        location: String = "Mobile AI Workspace"
    ): Long? {
        if (!checkCalendarPermissions(context)) {
            Log.e(TAG, "Cannot create event: Calendar permissions are missing.")
            return null
        }

        val calendarId = getCalendarId(context) ?: 1L // fallback to 1 if we can't find but database requires CALENDAR_ID
        
        try {
            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                put(CalendarContract.Events.TITLE, title)
                put(CalendarContract.Events.DESCRIPTION, description)
                put(CalendarContract.Events.EVENT_LOCATION, location)
                put(CalendarContract.Events.DTSTART, startTimeMs)
                put(CalendarContract.Events.DTEND, endTimeMs)
                put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
            }

            val uri: Uri? = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            if (uri != null) {
                val eventId = ContentUris.parseId(uri)
                Log.d(TAG, "Successfully created calendar event: ID $eventId")
                return eventId
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error inserting calendar event", e)
        }

        return null
    }

    /**
     * Reads upcoming events from the device calendar.
     */
    fun getUpcomingEvents(context: Context, limit: Int = 10): List<CalendarEvent> {
        val events = mutableListOf<CalendarEvent>()
        if (!checkCalendarPermissions(context)) {
            Log.e(TAG, "Cannot read events: Calendar permissions are missing.")
            return emptyList()
        }

        val projection = arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DESCRIPTION,
            CalendarContract.Events.EVENT_LOCATION,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND
        )

        // Select events starting from now or from a reasonable time
        val selection = "${CalendarContract.Events.DTSTART} >= ?"
        val selectionArgs = arrayOf(System.currentTimeMillis().toString())
        val sortOrder = "${CalendarContract.Events.DTSTART} ASC LIMIT $limit"

        var cursor: Cursor? = null
        try {
            cursor = context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )

            if (cursor != null && cursor.moveToFirst()) {
                val idCol = cursor.getColumnIndex(CalendarContract.Events._ID)
                val titleCol = cursor.getColumnIndex(CalendarContract.Events.TITLE)
                val descCol = cursor.getColumnIndex(CalendarContract.Events.DESCRIPTION)
                val locCol = cursor.getColumnIndex(CalendarContract.Events.EVENT_LOCATION)
                val startCol = cursor.getColumnIndex(CalendarContract.Events.DTSTART)
                val endCol = cursor.getColumnIndex(CalendarContract.Events.DTEND)

                do {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol) ?: "Untitled Event"
                    val desc = cursor.getString(descCol) ?: ""
                    val location = cursor.getString(locCol) ?: ""
                    val start = cursor.getLong(startCol)
                    val end = cursor.getLong(endCol)

                    events.add(CalendarEvent(id, title, desc, location, start, end))
                } while (cursor.moveToNext())
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error querying calendar events", e)
        } finally {
            cursor?.close()
        }

        return events
    }

    /**
     * Deletes a calendar event by its event ID.
     */
    fun deleteCalendarEvent(context: Context, eventId: Long): Boolean {
        if (!checkCalendarPermissions(context)) {
            Log.e(TAG, "Cannot delete event: Calendar permissions missing.")
            return false
        }

        try {
            val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
            val deletedRows = context.contentResolver.delete(uri, null, null)
            return deletedRows > 0
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting calendar event ID $eventId", e)
        }
        return false
    }
}
