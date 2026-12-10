@file:Suppress("DEPRECATION", "DEPRECATION_ERROR", "unused", "NAME_SHADOWING")

// ! Bu araç @keyiflerolsun tarafından | @KekikAkademi için yazılmıştır.
// ! Güncelleme 2026-12: site teması değişti (article.post-box-grid), bölüm bazlı liste.

package com.keyiflerolsun

import android.util.Base64
import com.lagradost.cloudstream3.Actor
import com.lagradost.cloudstream3.HomePageResponse
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.LoadResponse.Companion.addActors
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageData
import com.lagradost.cloudstream3.MainPageRequest
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.extractors.helper.CryptoJS
import com.lagradost.cloudstream3.fixUrl
import com.lagradost.cloudstream3.fixUrlNull
import com.lagradost.cloudstream3.network.CloudflareKiller
import com.lagradost.cloudstream3.newHomePageResponse
import com.lagradost.cloudstream3.newMovieLoadResponse
import com.lagradost.cloudstream3.newMovieSearchResponse
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.INFER_TYPE
import com.lagradost.cloudstream3.utils.Qualities
import com.lagradost.cloudstream3.utils.loadExtractor
import com.lagradost.cloudstream3.utils.newExtractorLink
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

class DiziBox : MainAPI() {
    override var mainUrl              = "https://www.dizibox.live"
    override var name                 = "DiziBox"
    override val hasMainPage          = true
    override var lang                 = "tr"
    override val hasQuickSearch       = true
    override val supportedTypes       = setOf(TvType.Movie)

    // ! CloudFlare bypass
    override var sequentialMainPage            = true
    override var sequentialMainPageDelay       = 50L
    override var sequentialMainPageScrollDelay = 50L

    private val cloudflareKiller by lazy { CloudflareKiller() }

    private val cookies = mapOf(
        "LockUser"      to "true",
        "isTrustedUser" to "true",
        "dbxu"          to "1722403730363"
    )

    private suspend fun getDoc(url: String, referer: String? = null): Document =
        app.get(url, referer = referer, cookies = cookies, interceptor = cloudflareKiller).document

    override val mainPage = listOf(
        MainPageData("Son Bölümler", mainUrl, false)
    )

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        val url = when {
            page <= 1 -> request.data
            request.data == mainUrl -> "$mainUrl/page/$page/"
            else -> request.data
        }

        val document = try {
            getDoc(url)
        } catch (_: Exception) {
            return newHomePageResponse(request.name, emptyList(), false)
        }

        val home = document.select("article.post-box-grid").mapNotNull { it.toSearchResult() }
        return newHomePageResponse(request.name, home, home.isNotEmpty())
    }

    private fun Element.toSearchResult(): SearchResponse? {
        val href = fixUrlNull(
            this.selectFirst("a.tv-title[href]")?.attr("href")
                ?: this.selectFirst("div.box-details a[href]")?.attr("href")
        ) ?: return null

        val baseTitle = this.selectFirst("strong.archive")?.attr("title")?.trim()?.ifEmpty { null }
            ?: this.selectFirst("strong.archive")?.text()?.trim()
            ?: this.selectFirst("a.tv-title")?.text()?.trim()
            ?: return null

        val seasonInfo = this.selectFirst("span.season")?.text()?.trim().orEmpty()
        val title = listOf(baseTitle, seasonInfo).filter { it.isNotEmpty() }.joinToString(" ")

        val posterUrl = fixUrlNull(
            this.selectFirst("img.afis")?.attr("data-src")
                ?: this.selectFirst("div.box-image")?.attr("data-src")
                ?: this.selectFirst("img")?.attr("src")
        )

        return newMovieSearchResponse(title, href, TvType.Movie) { this.posterUrl = posterUrl }
    }

    override suspend fun search(query: String): List<SearchResponse> {
        return try {
            val document = getDoc("$mainUrl/?s=${query}")
            document.select("article.post-box-grid").mapNotNull { it.toSearchResult() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    override suspend fun quickSearch(query: String): List<SearchResponse> = search(query)

    override suspend fun load(url: String): LoadResponse? {
        val document = try {
            getDoc(url)
        } catch (_: Exception) {
            return null
        }

        val title = document.selectFirst("h1")?.text()?.trim() ?: return null
        val poster = fixUrlNull(
            document.selectFirst("div.box-image")?.attr("data-src")
                ?: document.selectFirst("img.afis")?.attr("data-src")
        )
        val description = document.selectFirst("div.tv-story p")?.text()?.trim()
            ?: document.selectFirst("meta[name=description]")?.attr("content")?.trim()
        val tags = document.select("a[href*='/tur/']").map { it.text().trim() }
            .filter { it.isNotEmpty() }.distinct()
        val actors = document.select("a[href*='/oyuncu/']").map { Actor(it.text().trim()) }

        return newMovieLoadResponse(title, url, TvType.Movie, url) {
            this.posterUrl = poster
            this.plot      = description
            this.tags      = tags
            addActors(actors)
        }
    }

    private suspend fun iframeDecode(
        data: String,
        rawIframe: String,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        var iframe = rawIframe
        try {
            if (iframe.contains("/player/king/king.php")) {
                iframe = iframe.replace("king.php?v=", "king.php?wmode=opaque&v=")
                val subDoc = getDoc(iframe, referer = data)
                val subFrame = subDoc.selectFirst("div#Player iframe")?.attr("src") ?: return false

                val iDoc = app.get(subFrame, referer = mainUrl).text
                val cryptData = Regex("""CryptoJS\.AES\.decrypt\("(.*?)",""").find(iDoc)?.groupValues?.get(1)
                    ?: return false
                val cryptPass = Regex("""","(.*?)"\);""").find(iDoc)?.groupValues?.get(1)
                    ?: return false

                val decrypted = CryptoJS.decrypt(cryptPass, cryptData)
                val vidUrl = Regex("""file:\s*'(.*?)',""").find(decrypted)?.groupValues?.get(1)
                    ?: return false

                val link = newExtractorLink(name, name, vidUrl, INFER_TYPE) {
                    this.referer = vidUrl
                    this.quality = Qualities.P2160.value
                }
                callback.invoke(link)
                return true
            }

            if (iframe.contains("/player/moly/moly.php") || iframe.contains("/player/haydi.php")) {
                iframe = iframe
                    .replace("moly.php?h=", "moly.php?wmode=opaque&h=")
                    .replace("haydi.php?v=", "haydi.php?wmode=opaque&v=")

                var subDoc = getDoc(iframe, referer = data)

                val atobData = Regex("""unescape\("(.*?)"\)""").find(subDoc.html())?.groupValues?.get(1)
                if (atobData != null) {
                    val decoded = unescapeJs(atobData)
                    val html = runCatching {
                        String(Base64.decode(decoded, Base64.DEFAULT), Charsets.UTF_8)
                    }.getOrNull()
                    if (!html.isNullOrBlank()) subDoc = Jsoup.parse(html)
                }

                val subFrame = subDoc.selectFirst("div#Player iframe")?.attr("src") ?: return false
                return runCatching {
                    loadExtractor(fixUrl(subFrame), mainUrl, subtitleCallback, callback)
                }.getOrDefault(false)
            }

            return runCatching {
                loadExtractor(fixUrl(iframe), mainUrl, subtitleCallback, callback)
            }.getOrDefault(false)
        } catch (_: Exception) {
            return false
        }
    }

    private fun unescapeJs(input: String): String {
        var s = input
        s = Regex("""%u([0-9a-fA-F]{4})""").replace(s) { m -> m.groupValues[1].toInt(16).toChar().toString() }
        s = Regex("""%([0-9a-fA-F]{2})""").replace(s) { m -> m.groupValues[1].toInt(16).toChar().toString() }
        return s
    }

    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        var found = false
        try {
            val document = getDoc(data)
            val iframe = document.selectFirst("div#video-area iframe")?.attr("src")
            if (!iframe.isNullOrBlank()) {
                found = iframeDecode(data, iframe, subtitleCallback, callback) || found
            }

            document.select("div.video-toolbar option[value]").forEach { opt ->
                val altUrl = opt.attr("value").trim()
                if (altUrl.isEmpty()) return@forEach
                try {
                    val altDoc = getDoc(fixUrl(altUrl), referer = data)
                    val altIframe = altDoc.selectFirst("div#video-area iframe")?.attr("src") ?: return@forEach
                    found = iframeDecode(data, altIframe, subtitleCallback, callback) || found
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
            return found
        }
        return found
    }
}
