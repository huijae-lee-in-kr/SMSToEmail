package lhj.smsforward.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Transaction
    @Query("SELECT * FROM rule_sets")
    suspend fun getAllRuleSetsWithDetails(): List<RuleSetWithDetails>

    @Insert
    suspend fun insertRuleSet(ruleSet: RuleSet): Long

    @Delete
    suspend fun deleteRuleSet(ruleSet: RuleSet)

    @Query("SELECT * FROM recipients WHERE ruleSetId = :ruleSetId")
    suspend fun getRecipientsForRuleSet(ruleSetId: Int): List<Recipient>

    @Insert
    suspend fun insertRecipient(recipient: Recipient)

    @Delete
    suspend fun deleteRecipient(recipient: Recipient)

    @Query("SELECT * FROM keywords WHERE ruleSetId = :ruleSetId")
    suspend fun getKeywordsForRuleSet(ruleSetId: Int): List<Keyword>

    @Insert
    suspend fun insertKeyword(keyword: Keyword)

    @Delete
    suspend fun deleteKeyword(keyword: Keyword)
    
    @Update
    suspend fun updateRuleSet(ruleSet: RuleSet)

    @Query("SELECT * FROM rule_sets WHERE id = :id")
    suspend fun getRuleSetById(id: Int): RuleSetWithDetails?

    @Insert
    suspend fun insertHistory(history: History)

    @Query("SELECT * FROM history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<History>>

    @Query("DELETE FROM history")
    suspend fun deleteAllHistory()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setSetting(setting: GlobalSetting)

    @Query("SELECT value FROM global_settings WHERE `key` = :key")
    suspend fun getSetting(key: String): String?

    @Insert
    suspend fun insertDebugLog(log: DebugLog)

    @Query("SELECT * FROM debug_logs ORDER BY timestamp DESC")
    fun getAllDebugLogs(): Flow<List<DebugLog>>

    @Query("DELETE FROM debug_logs")
    suspend fun deleteAllDebugLogs()
}
