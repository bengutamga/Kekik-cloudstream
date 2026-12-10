@file:Suppress("DEPRECATION", "DEPRECATION_ERROR", "unused", "NAME_SHADOWING")
package com.keyiflerolsun.entities

data class EpisodesData(
    val episodes: List<Episode>?,
    val nextPage: Int,
    val nextPageSeason: String,
    val nextPageShow: Int,
)
