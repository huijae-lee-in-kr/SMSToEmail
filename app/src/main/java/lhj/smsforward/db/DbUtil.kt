package lhj.smsforward.db

import android.content.Context

object DbUtil {
    suspend fun setSetting(context: Context, key: String, value: String) {
        val db = AppDatabase.getDatabase(context)
        db.appDao().setSetting(GlobalSetting(key, value))
    }

    suspend fun setSetting(context: Context, key: String, value: Boolean) {
        val db = AppDatabase.getDatabase(context)
        db.appDao().setSetting(GlobalSetting(key, value.toString()))
    }

    suspend fun setSetting(context: Context, key: String, value: Int) {
        val db = AppDatabase.getDatabase(context)
        db.appDao().setSetting(GlobalSetting(key, value.toString()))
    }

    suspend fun getStringSetting(context: Context, key: String): String? {
        val db = AppDatabase.getDatabase(context)
        return db.appDao().getSetting(key)
    }

    suspend fun getBooleanSetting(context: Context, key: String): Boolean {
        val db = AppDatabase.getDatabase(context)
        return db.appDao().getSetting(key) == "true"
    }

    suspend fun getIntSetting(context: Context, key: String, default: Int = 0): Int {
        val db = AppDatabase.getDatabase(context)
        return try {
            val tempVal = db.appDao().getSetting(key) ?: return default
            Integer.parseInt(tempVal)
        } catch (_: Exception) {
            default
        }
    }
}
