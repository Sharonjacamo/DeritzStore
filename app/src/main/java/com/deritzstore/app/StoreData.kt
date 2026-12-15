package com.deritzstore.app

import android.content.Context
import com.deritzstore.app.data.local.RoomStoreRepository
import com.deritzstore.app.domain.repository.IStoreRepository
import com.deritzstore.app.viewmodel.ClientViewModel

object StoreData {
    private var sharedRepository: IStoreRepository? = null
    fun initialize(context: Context) {
        if (sharedRepository == null) sharedRepository = RoomStoreRepository(context.applicationContext)
    }
    val repository: IStoreRepository get() = checkNotNull(sharedRepository) { "Initialize StoreData first" }
    val clientViewModel: ClientViewModel by lazy { ClientViewModel(repository) }
}
