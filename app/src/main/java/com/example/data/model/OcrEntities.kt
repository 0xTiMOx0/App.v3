package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.io.Serializable

enum class JobStatus {
    PENDING,
    PROCESSING,
    SUCCESS,
    FAILED
}

@Entity(
    tableName = "ocr_jobs",
    indices = [Index(value = ["createdAt"])]
)
data class OcrJob(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val fileUri: String,
    val fileSize: Long,
    val fileType: String,
    val status: JobStatus = JobStatus.PENDING,
    val progress: Float = 0f,
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long = 0L,
    val modelUsed: String = "ocr-latest"
) : Serializable

@Entity(
    tableName = "ocr_pages",
    foreignKeys = [
        ForeignKey(
            entity = OcrJob::class,
            parentColumns = ["id"],
            childColumns = ["jobId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["jobId"])]
)
data class OcrPage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jobId: Long,
    val pageNo: Int,
    val markdownText: String,
    val wordCount: Int,
    val confidenceScore: Float = 0.95f // Default high confidence for Mistral OCR
) : Serializable

data class OcrStats(
    val totalDocuments: Int = 0,
    val successfulRuns: Int = 0,
    val failedRuns: Int = 0,
    val totalPagesProcessed: Int = 0,
    val overallWordsRecognized: Int = 0
) : Serializable
