package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val filePath: String,
    val thumbnailPath: String? = null,
    val pageCount: Int = 1,
    val fileSizeBytes: Long = 0L,
    val isLocked: Boolean = false,
    val isFavorite: Boolean = false,
    val hasForms: Boolean = false,
    val hasAnnotations: Boolean = false,
    val folderTag: String = "General",
    val lastReadPage: Int = 0,
    val lastOpenedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "annotations",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("documentId"), Index(value = ["documentId", "pageIndex"])],
)
data class AnnotationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentId: Long,
    val pageIndex: Int,
    val type: String,
    val colorHex: Long,
    val strokeWidth: Float = 4f,
    val pointsJson: String = "[]",
    val rectJson: String = "{}",
    val text: String = "",
    val imagePath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "signatures")
data class SignatureEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val isInitials: Boolean = false,
    val imagePath: String,
    val colorHex: Long = 0xFF1F1617,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "bookmarks",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["documentId", "pageIndex"], unique = true)],
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentId: Long,
    val pageIndex: Int,
    val label: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "form_values",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["documentId", "fieldName"], unique = true)],
)
data class FormValueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentId: Long,
    val fieldName: String,
    val value: String,
    val updatedAt: Long = System.currentTimeMillis(),
)
