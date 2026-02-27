package com.example.pa.ui.select

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.pa.MyApplication
import com.example.pa.data.FileRepository

class PhotoSelectViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: FileRepository = MyApplication.getInstance().getFileRepository()!!
    private val photos = MutableLiveData<List<Uri>>()
    private val selectedCount = MutableLiveData(0)
    private val selectedUris: MutableSet<Uri> = HashSet()

    fun loadPhotos(albumName: String) {
        val existPhotos = repository.getAlbumImages(albumName)
        photos.value = existPhotos
    }

    fun toggleSelection(uri: Uri) {
        if (selectedUris.contains(uri)) {
            selectedUris.remove(uri)
        } else {
            selectedUris.add(uri)
        }
        selectedCount.postValue(selectedUris.size)
    }

    fun getPhotos(): LiveData<List<Uri>> = photos

    fun updateSelectionCount(count: Int) {
        selectedCount.postValue(count)
    }

    fun getSelectedCount(): LiveData<Int> = selectedCount

    fun getSelectedUris(): List<Uri> = ArrayList(selectedUris)
}
