@file:Suppress("DEPRECATION", "DEPRECATION_ERROR", "unused", "NAME_SHADOWING")
package com.keyiflerolsun.entities

data class PlayListItem(
    val image: String,
    val sources: List<Source>,
    val tracks: List<Tracks>?,
    val title: String
)
