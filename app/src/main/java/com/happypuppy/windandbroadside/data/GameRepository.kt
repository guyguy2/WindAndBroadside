package com.happypuppy.windandbroadside.data

import com.badlogic.gdx.Gdx
import com.happypuppy.windandbroadside.sim.NavalSaveCodec
import com.happypuppy.windandbroadside.sim.NavalSaveData

class GameRepository {
    private val prefs by lazy { Gdx.app.getPreferences(PREFS_NAME) }

    fun load(): NavalSaveData {
        val raw = prefs.getString(KEY_SAVE_BLOB, "")
        return NavalSaveCodec.decode(raw)
    }

    fun save(data: NavalSaveData) {
        prefs.putString(KEY_SAVE_BLOB, NavalSaveCodec.encode(data))
        prefs.flush()
    }

    fun resetAll(data: NavalSaveData): NavalSaveData {
        val fresh = NavalSaveData(settings = data.settings.copy())
        save(fresh)
        return fresh
    }

    companion object {
        private const val PREFS_NAME = "wind_and_broadside_save_v1"
        private const val KEY_SAVE_BLOB = "save_blob"
    }
}
