package com.bhimanijay.sevenanime.data.model

import com.google.gson.annotations.SerializedName

data class LibraryEntryDto(
    val id: String,
    val userId: String,
    val anilistId: Int,
    val status: String,
    val createdAt: String?,
    val updatedAt: String?
)

data class LibraryResponseData(
    val library: List<LibraryEntryDto>?
)

data class LibrarySingleResponseData(
    val entry: LibraryEntryDto?
)

data class AddLibraryRequest(
    val anilistId: Int,
    val status: String
)

enum class WatchStatus(
    val apiValue: String,
    val displayLabel: String,
    val pillLabel: String
) {
    WATCHING("watching", "Watching", "Watching"),
    PLAN_TO_WATCH("plan_to_watch", "Plan to Watch", "Planned"),
    COMPLETED("completed", "Completed", "Completed"),
    ON_HOLD("on_hold", "On Hold", "On Hold"),
    DROPPED("dropped", "Dropped", "Dropped");

    companion object {
        fun fromApi(raw: String?): WatchStatus {
            return when (raw?.trim()?.lowercase()) {
                "watching" -> WATCHING
                "plan_to_watch", "plan", "planning" -> PLAN_TO_WATCH
                "completed" -> COMPLETED
                "on_hold", "onhold" -> ON_HOLD
                "dropped" -> DROPPED
                else -> PLAN_TO_WATCH
            }
        }
    }
}

data class LibraryItem(
    val id: String,
    val anilistId: Int,
    val status: String,
    val anime: Anime?,
    val updatedAt: String? = null
)

data class LibraryFolderDto(
    @SerializedName(value = "folderId", alternate = ["folder_id", "id"])
    val folderId: String,
    val userId: String? = null,
    val name: String,
    @SerializedName(value = "itemIds", alternate = ["item_ids"])
    val itemIds: List<String> = emptyList(),
    @SerializedName(value = "createdAt", alternate = ["created_at"])
    val createdAt: String? = null,
    @SerializedName(value = "updatedAt", alternate = ["updated_at"])
    val updatedAt: String? = null
)

data class UpsertLibraryFolderRequest(
    val folderId: String,
    val name: String,
    val itemIds: List<String>
)

data class LibraryFoldersResponse(
    val success: Boolean = false,
    val data: List<LibraryFolderDto>? = null,
    val tableMissing: Boolean? = null,
    val error: String? = null,
    val errorCode: String? = null
)
