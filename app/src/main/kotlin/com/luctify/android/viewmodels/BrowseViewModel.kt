package com.luctify.android.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.luctify.shared.viewmodels.BrowseViewModel as SharedBrowseViewModel

class BrowseViewModel(
    browseId: String,
    params: String?,
    title: String?,
) : ViewModel() {
    val shared = SharedBrowseViewModel(browseId, params, title, viewModelScope)
}
