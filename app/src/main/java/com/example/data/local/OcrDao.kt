package com.example.data.local

import androidx.room.*
import com.example.data.model.OcrJob
import com.example.data.model.OcrPage
import kotlinx.coroutines.flow.Flow

@Dao
interface OcrDao {
    @Query("SELECT * FROM ocr_jobs ORDER BY createdAt DESC")
    fun getAllJobsFlow(): Flow<List<OcrJob>>

    @Query("SELECT * FROM ocr_jobs WHERE id = :jobId")
    suspend fun getJobById(jobId: Long): OcrJob?

    @Query("SELECT * FROM ocr_jobs WHERE id = :jobId")
    fun getJobFlowById(jobId: Long): Flow<OcrJob?>

    @Query("SELECT * FROM ocr_pages WHERE jobId = :jobId ORDER BY pageNo ASC")
    fun getPagesForJobFlow(jobId: Long): Flow<List<OcrPage>>

    @Query("SELECT * FROM ocr_pages WHERE jobId = :jobId ORDER BY pageNo ASC")
    suspend fun getPagesForJob(jobId: Long): List<OcrPage>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJob(job: OcrJob): Long

    @Update
    suspend fun updateJob(job: OcrJob)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPages(pages: List<OcrPage>)

    @Delete
    suspend fun deleteJob(job: OcrJob)

    @Query("DELETE FROM ocr_jobs")
    suspend fun deleteAllJobs()

    @Query("SELECT COUNT(*) FROM ocr_jobs")
    fun getTotalJobsCountFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM ocr_jobs WHERE status = 'SUCCESS'")
    fun getSuccessfulJobsCountFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM ocr_jobs WHERE status = 'FAILED'")
    fun getFailedJobsCountFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM ocr_pages")
    fun getTotalPagesCountFlow(): Flow<Int>

    @Query("SELECT SUM(wordCount) FROM ocr_pages")
    fun getTotalWordCountFlow(): Flow<Int?>
}
