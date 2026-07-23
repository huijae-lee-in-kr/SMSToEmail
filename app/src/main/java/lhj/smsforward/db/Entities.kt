package lhj.smsforward.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "rule_sets")
data class RuleSet(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String
)

@Entity(tableName = "recipients")
data class Recipient(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val ruleSetId: Int,
    val name: String,
    val email: String
)

@Entity(tableName = "keywords")
data class Keyword(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val ruleSetId: Int,
    val word: String
)

@Entity(tableName = "history")
data class History(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type:String,
    val ruleName: String,
    val timestamp: Long,
    val sender: String,
    val body: String,
    val recipientEmail: String? = null,
    val isSuccess: Boolean = false,
    val errorMessage: String? = null
)

@Entity(tableName = "global_settings")
data class GlobalSetting(
    @PrimaryKey val key: String,
    val value: String?
)

@Entity(tableName = "debug_logs")
data class DebugLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long,
    val tag: String,
    val message: String,
    val details: String? = null
)

data class RuleSetWithDetails(
    @Embedded val ruleSet: RuleSet,
    @Relation(
        parentColumn = "id",
        entityColumn = "ruleSetId"
    )
    val recipients: List<Recipient>,
    @Relation(
        parentColumn = "id",
        entityColumn = "ruleSetId"
    )
    val keywords: List<Keyword>
)
