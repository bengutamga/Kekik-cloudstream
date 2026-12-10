@file:Suppress("DEPRECATION", "DEPRECATION_ERROR", "unused", "NAME_SHADOWING")
package com.keyiflerolsun.entities

data class SearchData(
    val head: String,
    val searchResult: List<SearchResult>,
    val type: Int
)
