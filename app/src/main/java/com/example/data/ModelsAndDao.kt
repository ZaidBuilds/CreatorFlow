package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.io.Serializable

// ======================== ENTITIES ========================

@Entity(tableName = "user_profiles")
data class UserProfile(
    @PrimaryKey val email: String,
    val name: String,
    val niche: String = "",
    val targetAudience: String = "",
    val platforms: String = "" // Comma-separated: "LinkedIn,X,Instagram"
) : Serializable

@Entity(tableName = "content_posts")
data class ContentPost(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val platform: String, // "LinkedIn", "X", "Instagram", "Other"
    val status: String,   // "Idea", "Draft", "Scheduled", "Posted"
    val scheduledFor: Long? = null,
    val tags: String = "", // Comma-separated tags
    val workspace: String = "Personal Solo",
    val createdAt: Long = System.currentTimeMillis()
) : Serializable

@Entity(tableName = "leads")
data class Lead(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val platform: String, // "LinkedIn", "X", "Email", "WhatsApp", "Other"
    val profileLink: String,
    val status: String,   // "New", "Contacted", "Warm", "Call Booked", "Closed-Won", "Closed-Lost"
    val source: String = "", // "Inbound", "Outbound", "Referral", etc.
    val notes: String = "",
    val workspace: String = "Personal Solo",
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "last_contacted_date") val lastContactedDate: Long? = null
) : Serializable

@Entity(
    tableName = "lead_messages",
    foreignKeys = [
        ForeignKey(
            entity = Lead::class,
            parentColumns = ["id"],
            childColumns = ["leadId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("leadId")]
)
data class LeadMessage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val leadId: Long,
    val direction: String, // "Inbound", "Outbound"
    val channel: String,   // "DM", "Email", "WhatsApp", "Comment", "Other"
    val content: String,
    val sentAt: Long = System.currentTimeMillis()
) : Serializable

@Entity(
    tableName = "outreach_steps",
    foreignKeys = [
        ForeignKey(
            entity = Lead::class,
            parentColumns = ["id"],
            childColumns = ["leadId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("leadId")]
)
data class OutreachStep(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val leadId: Long,
    val stepOrder: Int,
    val stepType: String, // "DM", "Email", "Comment Reply", "WhatsApp"
    val templateText: String,
    val delayDays: Int,
    val status: String,   // "Pending", "Done", "Skipped"
    val dueDate: Long,    // System.currentTimeMillis() + delayDays in millis
    val completedAt: Long? = null
) : Serializable


// ======================== DAOS ========================

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles LIMIT 1")
    fun getUserProfileFlow(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profiles WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProfile(profile: UserProfile)

    @Query("DELETE FROM user_profiles")
    suspend fun clearProfile()
}

@Dao
interface ContentPostDao {
    @Query("SELECT * FROM content_posts ORDER BY createdAt DESC")
    fun getAllPostsFlow(): Flow<List<ContentPost>>

    @Query("SELECT * FROM content_posts WHERE id = :id LIMIT 1")
    suspend fun getPostById(id: Long): ContentPost?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: ContentPost): Long

    @Update
    suspend fun updatePost(post: ContentPost)

    @Delete
    suspend fun deletePost(post: ContentPost)
}

@Dao
interface LeadDao {
    @Query("SELECT * FROM leads ORDER BY createdAt DESC")
    fun getAllLeadsFlow(): Flow<List<Lead>>

    @Query("SELECT * FROM leads WHERE id = :id LIMIT 1")
    suspend fun getLeadById(id: Long): Lead?

    @Query("SELECT * FROM leads WHERE id = :id LIMIT 1")
    fun getLeadFlowById(id: Long): Flow<Lead?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLead(lead: Lead): Long

    @Update
    suspend fun updateLead(lead: Lead)

    @Delete
    suspend fun deleteLead(lead: Lead)
}

@Dao
interface LeadMessageDao {
    @Query("SELECT * FROM lead_messages WHERE leadId = :leadId ORDER BY sentAt ASC")
    fun getMessagesForLeadFlow(leadId: Long): Flow<List<LeadMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: LeadMessage): Long

    @Delete
    suspend fun deleteMessage(message: LeadMessage)
}

@Dao
interface OutreachStepDao {
    @Query("SELECT * FROM outreach_steps ORDER BY leadId, stepOrder ASC")
    fun getAllStepsFlow(): Flow<List<OutreachStep>>

    @Query("SELECT * FROM outreach_steps WHERE leadId = :leadId ORDER BY stepOrder ASC")
    fun getStepsForLeadFlow(leadId: Long): Flow<List<OutreachStep>>

    @Query("SELECT * FROM outreach_steps WHERE dueDate <= :today AND status = 'Pending' ORDER BY dueDate ASC")
    fun getDueStepsFlow(today: Long): Flow<List<OutreachStep>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStep(step: OutreachStep): Long

    @Update
    suspend fun updateStep(step: OutreachStep)

    @Query("DELETE FROM outreach_steps WHERE leadId = :leadId")
    suspend fun deleteStepsForLead(leadId: Long)
}


// ======================== ROOM DATABASE ========================

@Database(
    entities = [
        UserProfile::class,
        ContentPost::class,
        Lead::class,
        LeadMessage::class,
        OutreachStep::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun contentPostDao(): ContentPostDao
    abstract fun leadDao(): LeadDao
    abstract fun leadMessageDao(): LeadMessageDao
    abstract fun outreachStepDao(): OutreachStepDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: android.content.Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "creatorflow_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

// ======================== APP-GRADE DATA SYSTEM HELPERS ========================

sealed class UnifiedTask : java.io.Serializable {
    data class Outreach(val step: OutreachStep, val lead: Lead) : UnifiedTask()
    data class ContentDraft(val post: ContentPost) : UnifiedTask()
}

data class WinTemplate(
    val id: Long,
    val text: String,
    val leadName: String,
    val platform: String,
    val winType: String = "Call Booked"
) : java.io.Serializable

object LeadUtils {
    /**
     * Determines if a lead is considered 'cold' based on its 'last_contacted_date' (lastContactedDate) 
     * or 'createdAt' if it has never been contacted.
     *
     * @param lead The Lead instance to evaluate.
     * @param thresholdDays The threshold in days. If the lead has not been contacted for >= thresholdDays, it is cold.
     * @return True if cold, false otherwise.
     */
    fun isLeadCold(lead: Lead, thresholdDays: Int): Boolean {
        // Exclude closed-won or closed-lost leads from being marked cold/requiring follow-ups
        if (lead.status == "Closed-Won" || lead.status == "Closed-Lost") {
            return false
        }
        val referenceTime = lead.lastContactedDate ?: lead.createdAt
        val elapsedMillis = System.currentTimeMillis() - referenceTime
        val elapsedDays = elapsedMillis / (1000 * 60 * 60 * 24)
        return elapsedDays >= thresholdDays
    }
}
