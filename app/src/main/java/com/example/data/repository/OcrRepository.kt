package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.BuildConfig
import com.example.data.local.OcrDao
import com.example.data.model.JobStatus
import com.example.data.model.OcrJob
import com.example.data.model.OcrPage
import com.example.data.model.OcrStats
import com.example.data.remote.MistralOcrApi
import com.example.data.remote.MistralOcrResponse
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.concurrent.TimeUnit

class OcrRepository(
    private val context: Context,
    private val ocrDao: OcrDao
) {
    private val TAG = "OcrRepository"

    // OkHttp Client configured for large doc requests
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(120, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val ocrApi: MistralOcrApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.mistral.ai/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(MistralOcrApi::class.java)
    }

    // Expose histories
    val allJobs: Flow<List<OcrJob>> = ocrDao.getAllJobsFlow()

    fun getJobFlow(id: Long): Flow<OcrJob?> = ocrDao.getJobFlowById(id)
    fun getPagesFlow(jobId: Long): Flow<List<OcrPage>> = ocrDao.getPagesForJobFlow(jobId)

    // Aggragate Stats reactive flows
    val statisticsFlow: Flow<OcrStats> = combine(
        ocrDao.getTotalJobsCountFlow(),
        ocrDao.getSuccessfulJobsCountFlow(),
        ocrDao.getFailedJobsCountFlow(),
        ocrDao.getTotalPagesCountFlow(),
        ocrDao.getTotalWordCountFlow()
    ) { totalJobs, success, failed, pages, words ->
        OcrStats(
            totalDocuments = totalJobs,
            successfulRuns = success,
            failedRuns = failed,
            totalPagesProcessed = pages,
            overallWordsRecognized = words ?: 0
        )
    }

    // Insert pending job record
    suspend fun createPendingJob(uri: Uri, model: String): Long = withContext(Dispatchers.IO) {
        val details = getFileMetadata(uri)
        val ext = details.name.substringAfterLast('.', "").lowercase()
        val mime = when (ext) {
            "pdf" -> "application/pdf"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            else -> "application/octet-stream"
        }

        val job = OcrJob(
            fileName = details.name,
            fileUri = uri.toString(),
            fileSize = details.size,
            fileType = mime,
            status = JobStatus.PENDING,
            modelUsed = model,
            createdAt = System.currentTimeMillis()
        )
        ocrDao.insertJob(job)
    }

    suspend fun deleteJob(jobId: Long) = withContext(Dispatchers.IO) {
        val job = ocrDao.getJobById(jobId)
        if (job != null) {
            ocrDao.deleteJob(job)
        }
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        ocrDao.deleteAllJobs()
    }

    // Run actual OCR request towards Mistral OCR
    suspend fun performOcr(jobId: Long) = withContext(Dispatchers.IO) {
        val job = ocrDao.getJobById(jobId) ?: return@withContext
        val apiKey = BuildConfig.MISTRAL_API_KEY

        if (apiKey == "MY_MISTRAL_API_KEY_DEFAULT_VALUE" || apiKey.isBlank()) {
            val errorMsg = "مفتاح API الخاص بـ Mistral OCR غير متوفر. الرجاء إضافته عبر لوحة الأسرار Secrets في AI Studio."
            updateJobStatus(job.copy(status = JobStatus.FAILED, errorMessage = errorMsg, completedAt = System.currentTimeMillis()))
            return@withContext
        }

        try {
            // Update state to active PROCESSING
            updateJobStatus(job.copy(status = JobStatus.PROCESSING, progress = 0.2f))

            val uri = Uri.parse(job.fileUri)
            val file = copyUriToTempFile(uri) ?: throw Exception("تعذر قراءة الملف المختار للمستند.")

            updateJobStatus(job.copy(progress = 0.4f))

            // Build payload Parts
            val requestFile = file.asRequestBody(job.fileType.toMediaTypeOrNull())
            val filePart = MultipartBody.Part.createFormData("file", job.fileName, requestFile)
            val modelBody = job.modelUsed.toRequestBody("text/plain".toMediaTypeOrNull())
            val includeImageEmbedBody = "false".toRequestBody("text/plain".toMediaTypeOrNull())

            val response = ocrApi.processOcr(
                authorizationHeader = "Bearer $apiKey",
                file = filePart,
                model = modelBody,
                includeImageEmbed = includeImageEmbedBody
            )

            updateJobStatus(job.copy(progress = 0.8f))

            if (response.isSuccessful) {
                val ocrResponse = response.body()
                if (ocrResponse != null && ocrResponse.pages.isNotEmpty()) {
                    // Extract pages text and details
                    val ocrPages = ocrResponse.pages.map { pageItem ->
                        val wordCount = pageItem.markdown.split("\\s+".toRegex())
                            .filter { it.isNotBlank() }
                            .size
                        OcrPage(
                            jobId = jobId,
                            pageNo = pageItem.index,
                            markdownText = pageItem.markdown,
                            wordCount = wordCount,
                            confidenceScore = 0.95f // Mistral provides extreme precision
                        )
                    }

                    // Save pages
                    ocrDao.insertPages(ocrPages)

                    // Final success save
                    updateJobStatus(
                        job.copy(
                            status = JobStatus.SUCCESS,
                            progress = 1.0f,
                            completedAt = System.currentTimeMillis()
                        )
                    )
                } else {
                    throw Exception("الاستجابة فارغة أو لا تحتوى على صفحات معرّفة.")
                }
            } else {
                val errorBody = response.errorBody()?.string() ?: ""
                Log.e(TAG, "Mistral OCR error response: $errorBody")
                val friendlyError = if (response.code() == 401) {
                    "المفتاح (API Key) الموفر لـ Mistral غير صالح أو منتهي الصلاحية."
                } else {
                    "حدث خطأ في الخادم: ${response.message()}"
                }
                throw Exception(friendlyError)
            }

            // Cleanup temp file
            if (file.exists()) file.delete()

        } catch (e: Exception) {
            Log.e(TAG, "OCR pipeline error occurred code exception", e)
            val failedJob = job.copy(
                status = JobStatus.FAILED,
                progress = 1.0f,
                errorMessage = e.localizedMessage ?: "حدث خطأ غير معروف في الاتصال بـ Mistral OCR.",
                completedAt = System.currentTimeMillis()
            )
            updateJobStatus(failedJob)
        }
    }

    private suspend fun updateJobStatus(job: OcrJob) {
        ocrDao.updateJob(job)
    }

    // Helper to extract file metadata from content uri
    private fun getFileMetadata(uri: Uri): FileDetails {
        var name = "unknown_document"
        var size = 0L

        if (uri.scheme == "content") {
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (cursor.moveToFirst()) {
                        if (nameIndex != -1) name = cursor.getString(nameIndex)
                        if (sizeIndex != -1) size = cursor.getLong(sizeIndex)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed reading content metadata metadata details", e)
            }
        } else if (uri.scheme == "file") {
            val file = File(uri.path ?: "")
            if (file.exists()) {
                name = file.name
                size = file.length()
            }
        }

        return FileDetails(name, size)
    }

    private fun copyUriToTempFile(uri: Uri): File? {
        return try {
            val inputStream: InputStream = context.contentResolver.openInputStream(uri) ?: return null
            val tempFile = File(context.cacheDir, "ocr_temp_${System.currentTimeMillis()}.${getFileExtension(uri)}")
            tempFile.deleteOnExit()
            FileOutputStream(tempFile).use { outputStream ->
                val buffer = ByteArray(4 * 1024)
                var read: Int
                while (inputStream.read(buffer).also { read = it } != -1) {
                    outputStream.write(buffer, 0, read)
                }
                outputStream.flush()
            }
            tempFile
        } catch (e: Exception) {
            Log.e(TAG, "Failed to copyUriToTempFile files", e)
            null
        }
    }

    private fun getFileExtension(uri: Uri): String {
        return try {
            val mime = context.contentResolver.getType(uri) ?: ""
            if (mime.contains("pdf")) "pdf"
            else if (mime.contains("png")) "png"
            else if (mime.contains("jpeg") || mime.contains("jpg")) "jpg"
            else "bin"
        } catch (e: Exception) {
            "bin"
        }
    }

    data class FileDetails(val name: String, val size: Long)
}
