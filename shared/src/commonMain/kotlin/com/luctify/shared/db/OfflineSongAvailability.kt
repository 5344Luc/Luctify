package com.luctify.shared.db

fun interface OfflineSongAvailability {
    suspend fun songIds(): Set<String>
}
