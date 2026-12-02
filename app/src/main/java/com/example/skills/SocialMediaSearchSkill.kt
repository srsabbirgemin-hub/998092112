package com.example.skills

import com.example.data.model.PendingFollowApproval
import com.example.data.model.SocialPlatform
import com.example.data.model.SocialProfileResult
import com.example.data.model.SocialVideoResult
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class OpenGraphMetadata(
    val title: String = "",
    val description: String = "",
    val imageUrl: String? = null,
    val extraText: String = "",
    val isLoginWall: Boolean = false
)

data class SocialCommandIntent(
    val cleanedQuery: String,
    val searchVideos: Boolean,
    val searchProfiles: Boolean,
    val prepareFollowApproval: Boolean,
    val platforms: List<SocialPlatform>
)

data class SocialSearchBundle(
    val query: String,
    val videos: List<SocialVideoResult> = emptyList(),
    val profiles: List<SocialProfileResult> = emptyList(),
    val friendOrFollowApprovalCandidate: PendingFollowApproval? = null
) {
    fun toPromptContext(): String = buildString {
        appendLine("[Universal Social Media Search & Authorized Browser Automation Results]")
        appendLine("Query: $query")
        appendLine("Compliance Policy: Only public metadata & user-approved authorized browser links are returned. Follow / Friend Requests strictly require explicit user confirmation.")
        if (videos.isNotEmpty()) {
            appendLine("\nVideo Results (${videos.size}):")
            videos.take(12).forEachIndexed { idx, v ->
                val mode = if (v.isBrowserAutomationLaunch) "Authorized Browser Search" else "Live Public Result"
                appendLine("${idx + 1}. [${v.platform.displayName} • $mode] ${v.title}")
                appendLine("   Creator: ${v.channelName} | URL: ${v.videoUrl}")
                if (v.statsLabel.isNotBlank()) appendLine("   Info: ${v.statsLabel} ${v.publishedLabel}".trim())
            }
        }
        if (profiles.isNotEmpty()) {
            appendLine("\nPublic Profile Results (${profiles.size}):")
            profiles.take(12).forEachIndexed { idx, p ->
                val mode = if (p.isBrowserAutomationLaunch) "Authorized Browser Search" else "Live Public Profile"
                appendLine("${idx + 1}. [${p.platform.displayName} • $mode] ${p.displayName} (${p.handle})")
                appendLine("   URL: ${p.profileUrl} | Action: ${p.actionTypeLabel}")
                if (p.bio.isNotBlank()) appendLine("   Bio: ${p.bio.take(180)}")
                if (p.followerHint.isNotBlank()) appendLine("   Stats: ${p.followerHint}")
            }
        }
        if (friendOrFollowApprovalCandidate != null) {
            appendLine("\nPrepared Approval Request:")
            appendLine("- Action: ${friendOrFollowApprovalCandidate.actionType}")
            appendLine("- Platform: ${friendOrFollowApprovalCandidate.platform.displayName}")
            appendLine("- Account: ${friendOrFollowApprovalCandidate.displayName} (${friendOrFollowApprovalCandidate.handle})")
            appendLine("- URL: ${friendOrFollowApprovalCandidate.profileUrl}")
            appendLine("- Status: WAITING FOR EXPLICIT USER APPROVAL IN DASHBOARD")
        }
    }
}

object SocialMediaSearchSkill {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val moshi: Moshi by lazy { Moshi.Builder().build() }
    private val mapAdapter by lazy {
        val type = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        moshi.adapter<Map<String, Any?>>(type)
    }

    fun detectRequestedPlatforms(prompt: String): List<SocialPlatform> {
        val lower = prompt.lowercase()
        val matched = mutableListOf<SocialPlatform>()
        if (lower.contains("youtube") || lower.contains("youtu.be") || lower.contains("ইউটিউব")) {
            matched.add(SocialPlatform.YOUTUBE)
        }
        if (lower.contains("facebook") || Regex("""\bfb\b""").containsMatchIn(lower) || lower.contains("ফেসবুক")) {
            matched.add(SocialPlatform.FACEBOOK)
        }
        if (lower.contains("tiktok") || lower.contains("tik tok") || lower.contains("টিকটক")) {
            matched.add(SocialPlatform.TIKTOK)
        }
        if (lower.contains("instagram") || lower.contains("insta") || lower.contains("ইনস্টাগ্রাম")) {
            matched.add(SocialPlatform.INSTAGRAM)
        }
        if (lower.contains("telegram") || lower.contains("t.me") || lower.contains("টেলিগ্রাম")) {
            matched.add(SocialPlatform.TELEGRAM)
        }
        if (lower.contains("messenger") || lower.contains("m.me") || lower.contains("মেসেঞ্জার")) {
            matched.add(SocialPlatform.MESSENGER)
        }
        return if (matched.isNotEmpty()) matched else SocialPlatform.entries.toList()
    }

    fun detectSocialCommand(prompt: String): SocialCommandIntent? {
        val trimmed = prompt.trim()
        if (trimmed.length < 3) return null
        val lower = trimmed.lowercase()

        val mentionsPlatform = detectRequestedPlatforms(trimmed).size < SocialPlatform.entries.size ||
            lower.contains("all platform") ||
            lower.contains("supported platform") ||
            lower.contains("social media") ||
            lower.contains("public video") ||
            lower.contains("public profile") ||
            lower.contains("পাবলিক ভিডিও") ||
            lower.contains("পাবলিক প্রোফাইল") ||
            lower.contains("সব প্ল্যাটফর্ম") ||
            lower.contains("সোশ্যাল মিডিয়া") ||
            lower.contains("প্ল্যাটফর্মে")

        val asksFriendOrFollow = lower.contains("friend request") ||
            lower.contains("follow request") ||
            lower.contains("prepare a friend") ||
            lower.contains("prepare friend") ||
            lower.contains("follow ") ||
            lower.contains("ফ্রেন্ড রিকোয়েস্ট") ||
            lower.contains("ফলো")

        val asksProfile = lower.contains("profile") ||
            lower.contains("username") ||
            lower.contains("handle") ||
            lower.contains("page") ||
            lower.contains("pages") ||
            lower.contains("channel") ||
            lower.contains("account") ||
            lower.contains("প্রোফাইল") ||
            lower.contains("ইউজারনেম") ||
            lower.contains("পেইজ") ||
            lower.contains("পেজ") ||
            lower.contains("চ্যানেল") ||
            lower.contains("@")

        val asksVideo = lower.contains("video") ||
            lower.contains("videos") ||
            lower.contains("reel") ||
            lower.contains("reels") ||
            lower.contains("shorts") ||
            lower.contains("ভিডিও")

        val hasActionVerb = lower.contains("search") ||
            lower.contains("find") ||
            lower.contains("show") ||
            lower.contains("look up") ||
            lower.contains("lookup") ||
            lower.contains("prepare") ||
            lower.contains("খোঁজ") ||
            lower.contains("খুঁজ") ||
            lower.contains("দেখাও") ||
            lower.contains("সার্চ")

        val isSocial = (mentionsPlatform && (asksVideo || asksProfile || asksFriendOrFollow || hasActionVerb)) ||
            asksFriendOrFollow ||
            ((asksVideo || asksProfile) && hasActionVerb && mentionsPlatform)

        if (!isSocial) return null

        val cleanedQuery = extractTopicQuery(trimmed)
        val platforms = detectRequestedPlatforms(trimmed)
        return SocialCommandIntent(
            cleanedQuery = cleanedQuery,
            searchVideos = asksVideo || (!asksProfile && !asksFriendOrFollow),
            searchProfiles = asksProfile || asksFriendOrFollow,
            prepareFollowApproval = asksFriendOrFollow,
            platforms = platforms
        )
    }

    internal fun extractTopicQuery(prompt: String): String {
        val handleMatch = Regex("""@([a-zA-Z0-9._-]{2,})""").find(prompt)
        if (handleMatch != null) return handleMatch.groupValues[1]

        var q = prompt.trim()
        val noisePatterns = listOf(
            Regex("""(?i)\b(search|find|show me|show|lookup|look up|prepare|for my approval|across supported platforms|across all platforms|on all platforms)\b"""),
            Regex("""(?i)\b(on|from|in|about|the latest|latest|public|pages|page|videos|video|profiles|profile|account|accounts|friend request|follow request|follow|username)\b"""),
            Regex("""(?i)\b(youtube|facebook|tiktok|tik tok|instagram|telegram|messenger|and|or)\b""")
        )
        noisePatterns.forEach { regex -> q = q.replace(regex, " ") }
        q = q.replace(Regex("""[?.!,:"']"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return q.ifEmpty { prompt.trim().take(80) }
    }

    suspend fun searchVideosSimultaneously(
        query: String,
        platforms: List<SocialPlatform> = SocialPlatform.entries
    ): List<SocialVideoResult> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return@withContext emptyList()
        val targetPlatforms = platforms.ifEmpty { SocialPlatform.entries.toList() }

        coroutineScope {
            targetPlatforms.map { platform ->
                async {
                    when (platform) {
                        SocialPlatform.YOUTUBE -> fetchYouTubeVideos(cleanQuery)
                        SocialPlatform.TELEGRAM -> fetchTelegramPublicVideoPosts(cleanQuery)
                        SocialPlatform.FACEBOOK,
                        SocialPlatform.TIKTOK,
                        SocialPlatform.INSTAGRAM,
                        SocialPlatform.MESSENGER -> buildPlatformVideoAutomationLaunch(platform, cleanQuery)
                    }
                }
            }.awaitAll().flatten()
        }
    }

    suspend fun searchProfilesSimultaneously(
        queryOrHandle: String,
        platforms: List<SocialPlatform> = SocialPlatform.entries
    ): List<SocialProfileResult> = withContext(Dispatchers.IO) {
        val cleanQuery = queryOrHandle.trim()
        if (cleanQuery.isEmpty()) return@withContext emptyList()
        val targetPlatforms = platforms.ifEmpty { SocialPlatform.entries.toList() }

        coroutineScope {
            targetPlatforms.map { platform ->
                async {
                    when (platform) {
                        SocialPlatform.YOUTUBE -> fetchYouTubeProfiles(cleanQuery)
                        SocialPlatform.TELEGRAM -> fetchTelegramProfile(cleanQuery)
                        SocialPlatform.FACEBOOK,
                        SocialPlatform.TIKTOK,
                        SocialPlatform.INSTAGRAM,
                        SocialPlatform.MESSENGER -> fetchPublicOpenGraphOrLaunchProfile(platform, cleanQuery)
                    }
                }
            }.awaitAll().flatten()
        }
    }

    suspend fun executeCommandIntent(intent: SocialCommandIntent): SocialSearchBundle {
        val videos = if (intent.searchVideos) {
            searchVideosSimultaneously(intent.cleanedQuery, intent.platforms)
        } else {
            emptyList()
        }
        val profiles = if (intent.searchProfiles) {
            searchProfilesSimultaneously(intent.cleanedQuery, intent.platforms)
        } else {
            emptyList()
        }
        val candidateProfile = profiles.firstOrNull()
        val approvalCandidate = if (intent.prepareFollowApproval && candidateProfile != null) {
            prepareFollowApproval(
                profile = candidateProfile,
                requestedAction = if (candidateProfile.platform == SocialPlatform.FACEBOOK) {
                    "Friend Request"
                } else {
                    candidateProfile.actionTypeLabel
                }
            )
        } else null

        return SocialSearchBundle(
            query = intent.cleanedQuery,
            videos = videos,
            profiles = profiles,
            friendOrFollowApprovalCandidate = approvalCandidate
        )
    }

    fun prepareFollowApproval(
        profile: SocialProfileResult,
        requestedAction: String = profile.actionTypeLabel
    ): PendingFollowApproval {
        return PendingFollowApproval(
            platform = profile.platform,
            displayName = profile.displayName,
            handle = profile.handle,
            profileUrl = profile.profileUrl,
            actionType = requestedAction,
            bioSummary = profile.bio
        )
    }

    private fun fetchYouTubeVideos(query: String): List<SocialVideoResult> {
        val searchUrl = SocialPlatform.YOUTUBE.videoSearchUrl(query)
        val html = fetchHtml(searchUrl)
        if (!html.isNullOrBlank()) {
            val json = extractYtInitialDataJson(html)
            if (!json.isNullOrBlank()) {
                val parsed = parseYouTubeInitialDataVideos(json)
                if (parsed.isNotEmpty()) return parsed
            }
        }
        return listOf(
            SocialVideoResult(
                id = "yt_launch_${query.hashCode()}",
                platform = SocialPlatform.YOUTUBE,
                title = "YouTube Video Search: \"$query\"",
                channelName = "YouTube Public Search",
                videoUrl = searchUrl,
                thumbnailUrl = null,
                statsLabel = "Authorized Browser Preview",
                publishedLabel = "",
                isBrowserAutomationLaunch = true
            )
        )
    }

    private fun fetchYouTubeProfiles(query: String): List<SocialProfileResult> {
        val searchUrl = SocialPlatform.YOUTUBE.profileSearchUrl(query)
        val results = mutableListOf<SocialProfileResult>()
        val html = fetchHtml(searchUrl)
        if (!html.isNullOrBlank()) {
            val json = extractYtInitialDataJson(html)
            if (!json.isNullOrBlank()) {
                results.addAll(parseYouTubeInitialDataChannels(json))
            }
        }
        if (results.isEmpty() && !query.contains(" ")) {
            val directUrl = SocialPlatform.YOUTUBE.directProfileUrl(query)
            val meta = fetchHtml(directUrl)?.let { parseOpenGraphMeta(it) }
            if (meta != null && meta.title.isNotBlank() && !meta.isLoginWall) {
                results.add(
                    SocialProfileResult(
                        id = "yt_handle_${query.lowercase()}",
                        platform = SocialPlatform.YOUTUBE,
                        displayName = meta.title.removeSuffix(" - YouTube").trim(),
                        handle = "@${SocialPlatform.normalizeHandleSlug(query)}",
                        profileUrl = directUrl,
                        avatarUrl = meta.imageUrl,
                        bio = meta.description,
                        followerHint = "YouTube Channel",
                        actionTypeLabel = SocialPlatform.YOUTUBE.defaultActionLabel,
                        isBrowserAutomationLaunch = false
                    )
                )
            }
        }
        if (results.isEmpty()) {
            results.add(
                SocialProfileResult(
                    id = "yt_search_${query.hashCode()}",
                    platform = SocialPlatform.YOUTUBE,
                    displayName = "YouTube Channels: \"$query\"",
                    handle = "@${SocialPlatform.normalizeHandleSlug(query)}",
                    profileUrl = searchUrl,
                    bio = "Open authorized YouTube channel search in live preview.",
                    actionTypeLabel = SocialPlatform.YOUTUBE.defaultActionLabel,
                    isBrowserAutomationLaunch = true
                )
            )
        }
        return results
    }

    private fun fetchTelegramPublicVideoPosts(query: String): List<SocialVideoResult> {
        val slug = SocialPlatform.normalizeHandleSlug(query)
        val publicUrl = "https://t.me/s/$slug"
        val html = fetchHtml(publicUrl)
        if (!html.isNullOrBlank()) {
            val posts = parseTelegramPublicPosts(html, publicUrl)
            if (posts.isNotEmpty()) return posts
        }
        return buildPlatformVideoAutomationLaunch(SocialPlatform.TELEGRAM, query)
    }

    private fun fetchTelegramProfile(query: String): List<SocialProfileResult> {
        val slug = SocialPlatform.normalizeHandleSlug(query)
        val profileUrl = SocialPlatform.TELEGRAM.directProfileUrl(slug)
        val html = fetchHtml(profileUrl)
        if (!html.isNullOrBlank()) {
            val meta = parseOpenGraphMeta(html)
            if (meta.title.isNotBlank() && !meta.title.startsWith("Telegram: Contact", ignoreCase = true) || meta.extraText.isNotBlank()) {
                return listOf(
                    SocialProfileResult(
                        id = "tg_$slug",
                        platform = SocialPlatform.TELEGRAM,
                        displayName = meta.title.removePrefix("Telegram: Contact @").trim().ifBlank { "@$slug" },
                        handle = "@$slug",
                        profileUrl = profileUrl,
                        avatarUrl = meta.imageUrl,
                        bio = meta.description.ifBlank { "Public Telegram channel or user profile." },
                        followerHint = meta.extraText,
                        actionTypeLabel = SocialPlatform.TELEGRAM.defaultActionLabel,
                        isBrowserAutomationLaunch = false
                    )
                )
            }
        }
        return listOf(
            SocialProfileResult(
                id = "tg_launch_$slug",
                platform = SocialPlatform.TELEGRAM,
                displayName = "Telegram Lookup: @$slug",
                handle = "@$slug",
                profileUrl = profileUrl,
                bio = "Open authorized Telegram web preview for @$slug.",
                actionTypeLabel = SocialPlatform.TELEGRAM.defaultActionLabel,
                isBrowserAutomationLaunch = true
            )
        )
    }

    private fun buildPlatformVideoAutomationLaunch(
        platform: SocialPlatform,
        query: String
    ): List<SocialVideoResult> {
        return listOf(
            SocialVideoResult(
                id = "${platform.name}_video_${query.hashCode()}",
                platform = platform,
                title = "${platform.displayName} Video Search: \"$query\"",
                channelName = "${platform.displayName} • Authorized Browser Automation",
                videoUrl = platform.videoSearchUrl(query),
                thumbnailUrl = null,
                statsLabel = "Open interactive WebView + Stagehand inspect",
                publishedLabel = "",
                isBrowserAutomationLaunch = true
            )
        )
    }

    private fun fetchPublicOpenGraphOrLaunchProfile(
        platform: SocialPlatform,
        queryOrHandle: String
    ): List<SocialProfileResult> {
        val trimmed = queryOrHandle.trim()
        val isHandleLike = trimmed.startsWith("@") || (!trimmed.contains(" ") && trimmed.length >= 2)
        val slug = SocialPlatform.normalizeHandleSlug(trimmed)
        if (isHandleLike) {
            val directUrl = platform.directProfileUrl(slug)
            val html = fetchHtml(directUrl)
            if (!html.isNullOrBlank()) {
                val meta = parseOpenGraphMeta(html)
                if (meta.title.isNotBlank() && !meta.isLoginWall) {
                    return listOf(
                        SocialProfileResult(
                            id = "${platform.name}_$slug",
                            platform = platform,
                            displayName = meta.title.take(90),
                            handle = "@$slug",
                            profileUrl = directUrl,
                            avatarUrl = meta.imageUrl,
                            bio = meta.description.take(240),
                            followerHint = meta.extraText,
                            actionTypeLabel = platform.defaultActionLabel,
                            isBrowserAutomationLaunch = false
                        )
                    )
                }
            }
        }
        val targetUrl = if (isHandleLike) platform.directProfileUrl(slug) else platform.profileSearchUrl(trimmed)
        return listOf(
            SocialProfileResult(
                id = "${platform.name}_launch_${trimmed.hashCode()}",
                platform = platform,
                displayName = if (isHandleLike) "@$slug (${platform.displayName})" else "${platform.displayName} Pages/Profiles: \"$trimmed\"",
                handle = if (isHandleLike) "@$slug" else trimmed.take(40),
                profileUrl = targetUrl,
                bio = "Platform requires interactive sign-in or JS rendering; launch authorized Browser Automation preview safely.",
                actionTypeLabel = platform.defaultActionLabel,
                isBrowserAutomationLaunch = true
            )
        )
    }

    private fun fetchHtml(url: String): String? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                )
                .header("Accept-Language", "en-US,en;q=0.9")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                response.body?.string()?.take(600_000)
            }
        } catch (_: Exception) {
            null
        }
    }

    internal fun extractYtInitialDataJson(html: String): String? {
        val markers = listOf("var ytInitialData = ", "window[\"ytInitialData\"] = ")
        for (marker in markers) {
            val idx = html.indexOf(marker)
            if (idx < 0) continue
            val start = html.indexOf('{', idx + marker.length)
            if (start < 0) continue
            var depth = 0
            var inString = false
            var escaped = false
            for (i in start until html.length) {
                val c = html[i]
                if (escaped) {
                    escaped = false
                    continue
                }
                if (c == '\\' && inString) {
                    escaped = true
                    continue
                }
                if (c == '"') {
                    inString = !inString
                    continue
                }
                if (!inString) {
                    if (c == '{') depth++
                    else if (c == '}') {
                        depth--
                        if (depth == 0) {
                            return html.substring(start, i + 1)
                        }
                    }
                }
            }
        }
        return null
    }

    fun parseYouTubeInitialDataVideos(jsonStr: String, limit: Int = 8): List<SocialVideoResult> {
        val root = try {
            mapAdapter.fromJson(jsonStr)
        } catch (_: Exception) {
            null
        } ?: return emptyList()

        val found = mutableListOf<SocialVideoResult>()
        val seenIds = mutableSetOf<String>()

        fun walk(node: Any?) {
            if (found.size >= limit || node == null) return
            when (node) {
                is Map<*, *> -> {
                    val renderer = node["videoRenderer"] as? Map<*, *>
                    if (renderer != null) {
                        val videoId = renderer["videoId"]?.toString().orEmpty().trim()
                        if (videoId.isNotEmpty() && seenIds.add(videoId)) {
                            val title = extractYouTubeText(renderer["title"])
                            val channel = extractYouTubeText(renderer["ownerText"])
                                .ifBlank { extractYouTubeText(renderer["shortBylineText"]) }
                                .ifBlank { "YouTube" }
                            val views = extractYouTubeText(renderer["shortViewCountText"])
                                .ifBlank { extractYouTubeText(renderer["viewCountText"]) }
                            val published = extractYouTubeText(renderer["publishedTimeText"])
                            val duration = extractYouTubeText(renderer["lengthText"])
                            val stats = listOf(duration, views).filter { it.isNotBlank() }.joinToString(" • ")

                            if (title.isNotBlank()) {
                                found.add(
                                    SocialVideoResult(
                                        id = "yt_$videoId",
                                        platform = SocialPlatform.YOUTUBE,
                                        title = title,
                                        channelName = channel,
                                        videoUrl = "https://www.youtube.com/watch?v=$videoId",
                                        thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                                        statsLabel = stats,
                                        publishedLabel = published,
                                        isBrowserAutomationLaunch = false
                                    )
                                )
                            }
                        }
                    }
                    node.values.forEach { walk(it) }
                }
                is List<*> -> node.forEach { walk(it) }
            }
        }

        walk(root)
        return found
    }

    fun parseYouTubeInitialDataChannels(jsonStr: String, limit: Int = 6): List<SocialProfileResult> {
        val root = try {
            mapAdapter.fromJson(jsonStr)
        } catch (_: Exception) {
            null
        } ?: return emptyList()

        val found = mutableListOf<SocialProfileResult>()
        val seenIds = mutableSetOf<String>()

        fun walk(node: Any?) {
            if (found.size >= limit || node == null) return
            when (node) {
                is Map<*, *> -> {
                    val renderer = node["channelRenderer"] as? Map<*, *>
                    if (renderer != null) {
                        val channelId = renderer["channelId"]?.toString().orEmpty().trim()
                        val title = extractYouTubeText(renderer["title"])
                        val canonical = (renderer["navigationEndpoint"] as? Map<*, *>)
                            ?.get("browseEndpoint")?.let { it as? Map<*, *> }
                            ?.get("canonicalBaseUrl")?.toString().orEmpty().trim()
                        val key = canonical.ifBlank { channelId }
                        if (key.isNotEmpty() && title.isNotBlank() && seenIds.add(key)) {
                            val profileUrl = if (canonical.startsWith("/")) {
                                "https://www.youtube.com$canonical"
                            } else {
                                "https://www.youtube.com/channel/$channelId"
                            }
                            val handle = if (canonical.startsWith("/@")) {
                                canonical.removePrefix("/")
                            } else {
                                "@${SocialPlatform.normalizeHandleSlug(title)}"
                            }
                            val subs = extractYouTubeText(renderer["subscriberCountText"])
                            val bio = extractYouTubeText(renderer["descriptionSnippet"])
                            val thumbs = ((renderer["thumbnail"] as? Map<*, *>)?.get("thumbnails") as? List<*>)
                            val rawThumb = (thumbs?.lastOrNull() as? Map<*, *>)?.get("url")?.toString().orEmpty()
                            val avatarUrl = when {
                                rawThumb.startsWith("//") -> "https:$rawThumb"
                                rawThumb.startsWith("http") -> rawThumb
                                else -> null
                            }

                            found.add(
                                SocialProfileResult(
                                    id = "yt_ch_$key",
                                    platform = SocialPlatform.YOUTUBE,
                                    displayName = title,
                                    handle = handle,
                                    profileUrl = profileUrl,
                                    avatarUrl = avatarUrl,
                                    bio = bio,
                                    followerHint = subs,
                                    actionTypeLabel = SocialPlatform.YOUTUBE.defaultActionLabel,
                                    isBrowserAutomationLaunch = false
                                )
                            )
                        }
                    }
                    node.values.forEach { walk(it) }
                }
                is List<*> -> node.forEach { walk(it) }
            }
        }

        walk(root)
        return found
    }

    private fun extractYouTubeText(node: Any?): String {
        val map = node as? Map<*, *> ?: return ""
        val simple = map["simpleText"]?.toString()?.trim()
        if (!simple.isNullOrEmpty()) return simple
        val runs = map["runs"] as? List<*> ?: return ""
        return runs.mapNotNull { (it as? Map<*, *>)?.get("text")?.toString() }
            .joinToString("")
            .trim()
    }

    fun parseOpenGraphMeta(html: String): OpenGraphMetadata {
        fun metaContent(nameOrProp: String): String {
            val r1 = Regex(
                """<meta[^>]+(?:property|name)=["']$nameOrProp["'][^>]+content=["']([^"']*)["']""",
                RegexOption.IGNORE_CASE
            )
            val r2 = Regex(
                """<meta[^>]+content=["']([^"']*)["'][^>]+(?:property|name)=["']$nameOrProp["']""",
                RegexOption.IGNORE_CASE
            )
            val raw = r1.find(html)?.groupValues?.get(1) ?: r2.find(html)?.groupValues?.get(1).orEmpty()
            return decodeEntities(raw).trim()
        }

        val htmlTitle = Regex("<title[^>]*>([\\s\\S]*?)</title>", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)?.let(::decodeEntities)?.trim().orEmpty()
        val ogTitle = metaContent("og:title").ifBlank { htmlTitle }
        val ogDesc = metaContent("og:description").ifBlank { metaContent("description") }
        val ogImg = metaContent("og:image").takeIf { it.startsWith("http") }
        val extraText = Regex("""class=["'][^"']*tgme_page_extra[^"']*["'][^>]*>([\s\S]*?)</div>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)
            ?.replace(Regex("<[^>]+>"), " ")
            ?.let(::decodeEntities)
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            .orEmpty()

        val lowerTitle = ogTitle.lowercase()
        val isLoginWall = lowerTitle.contains("log in") ||
            lowerTitle.contains("login") ||
            lowerTitle.contains("sign in") ||
            lowerTitle.contains("sign up") ||
            ogTitle.equals("Instagram", ignoreCase = true) ||
            ogTitle.equals("Facebook", ignoreCase = true) ||
            ogTitle.equals("TikTok - Make Your Day", ignoreCase = true)

        return OpenGraphMetadata(
            title = ogTitle,
            description = ogDesc,
            imageUrl = ogImg,
            extraText = extraText,
            isLoginWall = isLoginWall
        )
    }

    fun parseTelegramPublicPosts(html: String, baseUrl: String, limit: Int = 5): List<SocialVideoResult> {
        val channelMeta = parseOpenGraphMeta(html)
        val channelName = channelMeta.title.ifBlank { "Telegram Public Channel" }
        val matches = Regex(
            """data-post=["']([^"']+)["'][\s\S]*?class=["'][^"']*tgme_widget_message_text[^"']*["'][^>]*>([\s\S]*?)</div>""",
            RegexOption.IGNORE_CASE
        ).findAll(html).take(limit)

        val posts = mutableListOf<SocialVideoResult>()
        matches.forEachIndexed { idx, m ->
            val postSlug = m.groupValues[1].trim()
            val text = decodeEntities(m.groupValues[2].replace(Regex("<[^>]+>"), " "))
                .replace(Regex("\\s+"), " ")
                .trim()
            if (text.isNotEmpty()) {
                posts.add(
                    SocialVideoResult(
                        id = "tg_post_${postSlug}_$idx",
                        platform = SocialPlatform.TELEGRAM,
                        title = text.take(110),
                        channelName = channelName,
                        videoUrl = if (postSlug.contains("/")) "https://t.me/$postSlug" else baseUrl,
                        thumbnailUrl = channelMeta.imageUrl,
                        statsLabel = channelMeta.extraText.ifBlank { "Telegram Public Post" },
                        publishedLabel = "",
                        isBrowserAutomationLaunch = false
                    )
                )
            }
        }
        return posts
    }

    private fun decodeEntities(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&#x27;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
    }
}
