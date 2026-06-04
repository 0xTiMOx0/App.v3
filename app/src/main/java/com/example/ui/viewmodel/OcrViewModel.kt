package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.OcrDatabase
import com.example.data.model.JobStatus
import com.example.data.model.OcrJob
import com.example.data.model.OcrPage
import com.example.data.model.OcrStats
import com.example.data.repository.OcrRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class OcrViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "OcrViewModel"
    private val repository: OcrRepository

    // History flows
    val jobs: StateFlow<List<OcrJob>>
    val stats: StateFlow<OcrStats>

    // Active selection flows
    private val _selectedJobId = MutableStateFlow<Long?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeJob: StateFlow<OcrJob?> = _selectedJobId
        .flatMapLatest { id ->
            if (id == null) flowOf(null)
            else repository.getJobFlow(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val activePages: StateFlow<List<OcrPage>> = _selectedJobId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else repository.getPagesFlow(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Processing Flow tracking active task progress
    private val _currentProcessingJobId = MutableStateFlow<Long?>(null)
    val processingJob: StateFlow<OcrJob?> = _currentProcessingJobId
        .flatMapLatest { id ->
            if (id == null) flowOf(null)
            else repository.getJobFlow(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        val ocrDao = OcrDatabase.getDatabase(application).ocrDao()
        repository = OcrRepository(application, ocrDao)

        jobs = repository.allJobs.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        stats = repository.statisticsFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = OcrStats()
        )
    }

    fun selectJob(jobId: Long?) {
        _selectedJobId.value = jobId
    }

    fun startOcr(uri: Uri, model: String) {
        viewModelScope.launch {
            try {
                // 1. Create a database record for tracking progress
                val jobId = repository.createPendingJob(uri, model)
                _currentProcessingJobId.value = jobId
                selectJob(jobId)

                // 2. Perform background network OCR service towards Mistral API
                repository.performOcr(jobId)

                Log.d(TAG, "Successfully processed OCR for Job #$jobId")
            } catch (e: Exception) {
                Log.e(TAG, "Failed executing ocr service flow", e)
            } finally {
                // We keep current processing open or clear if successful
                val job = _currentProcessingJobId.value?.let { repository.getJobFlow(it).first() }
                if (job?.status == JobStatus.SUCCESS) {
                    _currentProcessingJobId.value = null
                }
            }
        }
    }

    fun deleteDoc(jobId: Long) {
        viewModelScope.launch {
            repository.deleteJob(jobId)
            if (_selectedJobId.value == jobId) {
                _selectedJobId.value = null
            }
            if (_currentProcessingJobId.value == jobId) {
                _currentProcessingJobId.value = null
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            _selectedJobId.value = null
            _currentProcessingJobId.value = null
        }
    }

    // Factory Class
    companion object {
        fun provideFactory(application: Application): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return OcrViewModel(application) as T
                }
            }
        }
    }
}
