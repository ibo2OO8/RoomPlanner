package com.ibrohimapk3.roomplanner.data.local

import android.content.Context
import android.content.SharedPreferences

class LastOpenedProjectStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("room_planner_prefs", Context.MODE_PRIVATE)

    fun getLastActiveRoomId(): String? = prefs.getString(KEY_LAST_ACTIVE_ROOM_ID, null)

    fun setLastActiveRoomId(roomId: String?) {
        prefs.edit().apply {
            if (roomId == null) remove(KEY_LAST_ACTIVE_ROOM_ID)
            else putString(KEY_LAST_ACTIVE_ROOM_ID, roomId)
        }.apply()
    }

    companion object {
        private const val KEY_LAST_ACTIVE_ROOM_ID = "last_active_room_id"
    }
}
