package com.google.firebase.storage

import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class FirebaseStorage {
    companion object {
        fun getInstance(): FirebaseStorage = FirebaseStorage()
    }

    fun getReference(): StorageReference = StorageReference("")
}

class StorageReference(private val path: String) {
    fun child(childPath: String): StorageReference {
        return StorageReference(if (path.isEmpty()) childPath else "$path/$childPath")
    }

    fun putFile(fileUri: Uri): UploadTask {
        return UploadTask(fileUri)
    }
}

class UploadTask(private val fileUri: Uri) {
    private var progressListener: ((UploadTaskState) -> Unit)? = null
    private var successListener: ((UploadTaskState) -> Unit)? = null

    init {
        // Automatically simulate upload on IO Dispatcher
        CoroutineScope(Dispatchers.IO).launch {
            for (step in 1..10) {
                delay(120)
                val bytesTransferred = step * 240000L
                val totalBytes = 2400000L
                progressListener?.invoke(UploadTaskState(bytesTransferred, totalBytes))
            }
            successListener?.invoke(UploadTaskState(2400000L, 2400000L))
        }
    }

    fun addOnProgressListener(listener: (UploadTaskState) -> Unit): UploadTask {
        this.progressListener = listener
        return this
    }

    fun addOnSuccessListener(listener: (UploadTaskState) -> Unit): UploadTask {
        this.successListener = listener
        return this
    }
}

data class UploadTaskState(
    val bytesTransferred: Long,
    val totalByteCount: Long
) {
    val progress: Float
        get() = if (totalByteCount > 0) bytesTransferred.toFloat() / totalByteCount else 0f
}
