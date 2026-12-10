package com.luctify.shared.api

class PlaylistNotFoundException(
    val playlistId: String,
) : Exception()
