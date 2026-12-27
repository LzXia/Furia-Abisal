package com.example.data

import android.util.Log
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val displayName: String = "Cazador",
    val coins: Long = 0L,
    val gems: Long = 0L,
    val highScore: Long = 0L,
    val totalKills: Long = 0L,
    val selectedSharkId: String = "reef_hunter",
    val unlockedSharkIds: List<String> = listOf("reef_hunter"),
    val sharkLevels: Map<String, Long> = mapOf(
        "reef_hunter_bite" to 1L,
        "reef_hunter_speed" to 1L,
        "reef_hunter_boost" to 1L
    ),
    val selectedMapId: String = "coral_reef",
    val unlockedMapIds: List<String> = listOf("coral_reef", "volcanic_bay"),
    val streakDays: Long = 0L,
    val lastRewardDay: Long = 0L,
    val nameChangesUsed: Long = 0L,
    val playerTag: String = "",
    val playerRank: String = "NOVATO",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val seasonId: String = "s1",
    val playerName: String = "Cazador",
    val highScore: Long = 0L,
    val bestKills: Long = 0L,
    val sharkId: String = "reef_hunter",
    val sharkRarity: String = "COMUN",
    val playerTag: String = "",
    val playerRank: String = "NOVATO",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OnlineHunter(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val roomId: String = "reef_global",
    val playerName: String = "Cazador",
    val sharkId: String = "reef_hunter",
    val sharkRarity: String = "COMUN",
    val worldX: Double = 1800.0,
    val worldY: Double = 660.0,
    val heading: Double = 0.0,
    val score: Long = 0L,
    val activeState: String = "LOBBY",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PromoCodeRecord(
    @DocumentId val docId: String = "",
    val displayCode: String = "",
    val rewardType: String = "COINS",
    val amount: Long = 0L,
    val creatorUid: String = "",
    val maxUses: Long = 1000L,
    val activeStatus: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminGrant(
    @DocumentId val docId: String = "",
    val targetUserId: String = "",
    val targetName: String = "",
    val coins: Long = 0L,
    val gems: Long = 0L,
    val creatorUid: String = "",
    val claimStatus: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequestRecord(
    @DocumentId val docId: String = "",
    val users: List<String> = emptyList(),
    val fromUserId: String = "",
    val fromName: String = "Cazador",
    val toUserId: String = "",
    val toName: String = "Cazador",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomMapRecord(
    @DocumentId val docId: String = "",
    val name: String = "Mi Mapa",
    val themePreset: String = "coral_reef",
    val cityDensity: String = "MEDIA",
    val goldMultiplier: Double = 1.5,
    val dangerBoost: Double = 1.15,
    val creatorUid: String = "",
    val creatorName: String = "Cazador",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OnlineRoomRecord(
    @DocumentId val docId: String = "",
    val roomName: String = "Océano Global",
    val gameMode: String = "CLASICO",
    val maxPlayers: Long = 12L,
    val mapId: String = "coral_reef",
    val hostUserId: String = "",
    val hostName: String = "Cazador",
    val roomStatus: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModeratorRecord(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val playerName: String = "Moderador",
    val canBan: Boolean = false,
    val canKick: Boolean = false,
    val canMute: Boolean = false,
    val canWarn: Boolean = false,
    val canCloseRooms: Boolean = false,
    val canManageMaps: Boolean = false,
    val active: Boolean = true,
    val grantedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationActionRecord(
    @DocumentId val docId: String = "",
    val actionType: String = "WARN",
    val targetUserId: String = "",
    val targetName: String = "Cazador",
    val reason: String = "",
    val actorUserId: String = "",
    val actorName: String = "Admin",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VoiceStreamRecord(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val roomId: String = "reef_global",
    val playerName: String = "Cazador",
    val seq: Long = 0L,
    val audioB64: String = "",
    val micEnabled: Boolean = false,
    val talking: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = try { FirebaseAuth.getInstance() } catch (_: Exception) { null }
    val currentUser = auth?.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}
