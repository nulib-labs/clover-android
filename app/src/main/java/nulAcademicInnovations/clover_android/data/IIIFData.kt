package nulAcademicInnovations.clover_android.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.util.UUID

private const val SEARCH_BASE_URL = "https://api.dc.library.northwestern.edu/api/v2/search/works"

const val DEFAULT_MANIFEST_URL =
    "https://api.dc.library.northwestern.edu/api/v2/works/79dc48e5-1833-43b2-9c6a-d04b5af746be?as=iiif"
const val ROOT_COLLECTION_URL =
    "https://api.dc.library.northwestern.edu/api/v2/collections?as=iiif"

enum class AppAppearance {
    SYSTEM,
    LIGHT,
    DARK,
}

data class ViewerSettingsState(
    val debugOverlayEnabled: Boolean = false,
    val alwaysShowViewerInfo: Boolean = false,
    val appAppearance: AppAppearance = AppAppearance.SYSTEM,
)

data class FavoriteManifest(
    val id: String,
    val title: String,
    val url: String,
    val dateAddedMillis: Long,
)

data class IiifImageInfo(
    val baseUrl: String,
    val width: Int,
    val height: Int,
    val tileWidth: Int,
    val tileHeight: Int,
    val scaleFactors: List<Int>,
) {
    fun fullImageUrl(maxSize: Int = 2000): String {
        val aspectRatio = width.toDouble() / height.toDouble()
        val finalWidth: Int
        val finalHeight: Int

        if (width > height) {
            finalWidth = minOf(maxSize, width)
            finalHeight = (finalWidth / aspectRatio).toInt().coerceAtLeast(1)
        } else {
            finalHeight = minOf(maxSize, height)
            finalWidth = (finalHeight * aspectRatio).toInt().coerceAtLeast(1)
        }

        return "$baseUrl/full/$finalWidth,$finalHeight/0/default.jpg"
    }

    fun thumbnailUrl(maxDimension: Int = 320): String {
        val bounded = maxOf(64, maxDimension)
        return "$baseUrl/full/!$bounded,$bounded/0/default.jpg"
    }

    fun tileUrl(
        regionX: Int,
        regionY: Int,
        regionWidth: Int,
        regionHeight: Int,
        outputWidth: Int,
        outputHeight: Int,
    ): String {
        val safeRegionX = regionX.coerceAtLeast(0)
        val safeRegionY = regionY.coerceAtLeast(0)
        val safeRegionWidth = regionWidth.coerceAtLeast(1)
        val safeRegionHeight = regionHeight.coerceAtLeast(1)
        val safeOutputWidth = outputWidth.coerceAtLeast(1)
        val safeOutputHeight = outputHeight.coerceAtLeast(1)

        val region = "$safeRegionX,$safeRegionY,$safeRegionWidth,$safeRegionHeight"
        val size = "$safeOutputWidth,$safeOutputHeight"
        return "$baseUrl/$region/$size/0/default.jpg"
    }
}

data class IiifMediaInfo(
    val streamUrl: String,
    val format: String?,
    val type: String?,
    val isHls: Boolean,
)

data class IiifPage(
    val index: Int,
    val label: String,
    val imageInfo: IiifImageInfo?,
    val mediaInfo: IiifMediaInfo?,
    val canonicalLink: String?,
    val thumbnailUrl: String?,
    val isRestricted: Boolean,
)

data class ManifestData(
    val id: String?,
    val title: String,
    val metadata: List<Pair<String, String>>,
    val pages: List<IiifPage>,
    val isRestricted: Boolean,
)

data class CollectionItem(
    val id: String?,
    val type: String,
    val title: String,
    val summary: String?,
    val thumbnailUrl: String?,
)

data class CollectionData(
    val title: String,
    val summary: String?,
    val items: List<CollectionItem>,
)

data class SearchResult(
    val id: String,
    val title: String,
    val subtitle: String?,
    val model: String?,
    val thumbnailUrl: String?,
    val manifestUrl: String?,
)

data class FacetBucket(
    val value: String,
    val count: Int,
)

data class FacetSection(
    val id: String,
    val title: String,
    val buckets: List<FacetBucket>,
)

data class SearchResponse(
    val results: List<SearchResult>,
    val totalPages: Int?,
    val facets: List<FacetSection> = emptyList(),
)

class ViewerSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("viewerSettings", Context.MODE_PRIVATE)

    fun load(): ViewerSettingsState {
        val appearance = AppAppearance.entries.find {
            it.name == prefs.getString("viewerSettings.appAppearance", AppAppearance.SYSTEM.name)
        } ?: AppAppearance.SYSTEM

        return ViewerSettingsState(
            debugOverlayEnabled = prefs.getBoolean("viewerSettings.debugOverlayEnabled", false),
            alwaysShowViewerInfo = prefs.getBoolean("viewerSettings.alwaysShowViewerInfo", false),
            appAppearance = appearance,
        )
    }

    fun save(state: ViewerSettingsState) {
        prefs.edit {
            putBoolean("viewerSettings.debugOverlayEnabled", state.debugOverlayEnabled)
            putBoolean("viewerSettings.alwaysShowViewerInfo", state.alwaysShowViewerInfo)
            putString("viewerSettings.appAppearance", state.appAppearance.name)
        }
    }
}

class FavoriteManifestStore(context: Context) {
    private val prefs = context.getSharedPreferences("favoritesStore", Context.MODE_PRIVATE)

    fun load(): List<FavoriteManifest> {
        val raw = prefs.getString("favorites.json", null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    add(
                        FavoriteManifest(
                            id = item.optString("id"),
                            title = item.optString("title"),
                            url = item.optString("url"),
                            dateAddedMillis = item.optLong("dateAddedMillis", System.currentTimeMillis()),
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    fun save(favorites: List<FavoriteManifest>) {
        val array = JSONArray()
        favorites.forEach { favorite ->
            array.put(
                JSONObject()
                    .put("id", favorite.id)
                    .put("title", favorite.title)
                    .put("url", favorite.url)
                    .put("dateAddedMillis", favorite.dateAddedMillis)
            )
        }
        prefs.edit { putString("favorites.json", array.toString()) }
    }
}

class IIIFRepository {
    private data class FacetConfig(
        val id: String,
        val title: String,
        val field: String,
    )

    private val facetConfigs = listOf(
        FacetConfig("collection", "Collection", "collection.title.keyword"),
        FacetConfig("creator", "Creator", "creator.label"),
        FacetConfig("contributor", "Contributor", "contributor.label"),
        FacetConfig("genre", "Genre", "genre.label"),
        FacetConfig("language", "Language", "language.label"),
        FacetConfig("stylePeriod", "Style Period", "style_period.label"),
        FacetConfig("subject", "Subject", "subject.label"),
        FacetConfig("technique", "Technique", "technique.label"),
        FacetConfig("workType", "Work Type", "work_type.label"),
    )

    suspend fun loadManifest(url: String): ManifestData = withContext(Dispatchers.IO) {
        val root = getJson(url)
        val title = parseLabel(root.opt("label")).ifBlank { "IIIF Viewer" }

        val metadata = parseMetadata(root.optJSONArray("metadata"))
        val restrictedFromMetadata = metadata.any {
            it.first.trim().equals("visibility", ignoreCase = true) &&
                setOf("institution", "restricted", "private").contains(it.second.trim().lowercase())
        }
        val restrictedFromManifestFields = isRestrictedVisibility(
            root.optStringOrNull("visibility")
                ?: root.optJSONObject("data")?.optStringOrNull("visibility")
        )
        val restrictedFromWorkLookup = if (restrictedFromMetadata || restrictedFromManifestFields) {
            false
        } else {
            lookupWorkVisibility(url, root)
        }
        val restricted = restrictedFromMetadata || restrictedFromManifestFields || restrictedFromWorkLookup
        val canvasRestrictionCache = mutableMapOf<String, Boolean>()

        val canvases = parseCanvases(root)
        val pages = canvases.mapIndexedNotNull { index, canvas ->
            val pageLabel = parseLabel(canvas.opt("label")).ifBlank { "Page ${index + 1}" }
            val imageInfo = extractImageInfo(canvas)
            val mediaInfo = extractMediaInfo(canvas, root)
            val canvasId = canvas.optStringOrNull("id") ?: canvas.optStringOrNull("@id")
            val pageRestricted = if (canvasId != null) {
                canvasRestrictionCache.getOrPut(canvasId) {
                    lookupCanvasVisibility(canvasId)
                }
            } else {
                false
            }
            val effectiveRestricted = restricted || pageRestricted

            if (imageInfo == null && mediaInfo == null) {
                null
            } else {
                IiifPage(
                    index = index,
                    label = pageLabel,
                    imageInfo = imageInfo,
                    mediaInfo = mediaInfo,
                    canonicalLink = canvas.optStringOrNull("canonical_link"),
                    thumbnailUrl = imageInfo?.thumbnailUrl(256),
                    isRestricted = effectiveRestricted,
                )
            }
        }

        ManifestData(
            id = root.optStringOrNull("id") ?: root.optStringOrNull("@id"),
            title = title,
            metadata = metadata,
            pages = pages,
            isRestricted = restricted,
        )
    }

    suspend fun loadCollection(url: String): CollectionData = withContext(Dispatchers.IO) {
        val root = getJson(url)
        val title = parseLabel(root.opt("label")).ifBlank { "Explore" }
        val summary = parseLabel(root.opt("summary")).ifBlank { null }

        val items = mutableListOf<CollectionItem>()
        val rawItems = root.optJSONArray("items") ?: JSONArray()
        for (i in 0 until rawItems.length()) {
            val raw = rawItems.optJSONObject(i) ?: continue
            val type = raw.optStringOrNull("type") ?: raw.optStringOrNull("@type") ?: "Item"
            val thumbnail = oneOrMany(raw.opt("thumbnail")).firstOrNull()?.idOrNull()
            items.add(
                CollectionItem(
                    id = raw.optStringOrNull("id") ?: raw.optStringOrNull("@id"),
                    type = type,
                    title = parseLabel(raw.opt("label")).ifBlank { "Untitled" },
                    summary = parseLabel(raw.opt("summary")).ifBlank { null },
                    thumbnailUrl = thumbnail,
                )
            )
        }

        CollectionData(title = title, summary = summary, items = items)
    }

    suspend fun searchWorks(
        query: String,
        page: Int,
        size: Int = 25,
        selectedFacets: Map<String, Set<String>> = emptyMap(),
    ): SearchResponse =
        withContext(Dispatchers.IO) {
            val body = JSONObject()
                .put("size", size)
                .put("aggs", buildAggregations(selectedFacets))
                .put(
                    "query",
                    if (query.isBlank()) {
                        JSONObject().put("match_all", JSONObject())
                    } else {
                        JSONObject().put(
                            "query_string",
                            JSONObject()
                                .put("default_operator", "AND")
                                .put("query", query.trim())
                        )
                    }
                )
            val postFilterClauses = buildFacetFilterClauses(selectedFacets, excludingFacetId = null)
            if (postFilterClauses.length() > 0) {
                body.put(
                    "post_filter",
                    JSONObject().put(
                        "bool",
                        JSONObject().put("must", postFilterClauses)
                    )
                )
            }

            val url = "$SEARCH_BASE_URL?as=opensearch&page=$page&size=$size"
            val response = postJson(url, body.toString())
            val data = response.optJSONArray("data") ?: JSONArray()
            val results = mutableListOf<SearchResult>()

            for (i in 0 until data.length()) {
                val doc = data.optJSONObject(i) ?: continue
                val rawId = doc.firstString("id", "uid", "uuid")
                val id = rawId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
                val model = doc.firstString("model", "class_name", "type")

                val explicitManifest = doc.firstString("iiif_manifest", "manifest_url", "manifest")
                val derivedManifest = deriveManifestUrl(rawId, model)
                val manifest = explicitManifest?.takeIf { it.startsWith("http") } ?: derivedManifest
                val normalizedTitle = normalizeDisplayText(
                    doc.firstString("title", "label", "display_title", "source_title")
                ) ?: "Untitled"
                val normalizedSubtitle = normalizeDisplayText(
                    doc.firstString("description", "summary", "creator", "contributor", "alternate_title")
                )

                results.add(
                    SearchResult(
                        id = id,
                        title = normalizedTitle,
                        subtitle = normalizedSubtitle,
                        model = model,
                        thumbnailUrl = doc.firstString(
                            "thumbnail_url",
                            "thumbnail",
                            "representative_image",
                            "image_url"
                        ),
                        manifestUrl = manifest,
                    )
                )
            }

            val totalPages = response
                .optJSONObject("pagination")
                ?.optInt("total_pages")
                ?.takeIf { it > 0 }
            val facets = parseFacetSections(response.optJSONObject("aggregations"), selectedFacets)

            SearchResponse(results = results, totalPages = totalPages, facets = facets)
        }

    private fun buildAggregations(selectedFacets: Map<String, Set<String>>): JSONObject {
        val aggs = JSONObject()
        facetConfigs.forEach { facet ->
            val scopedFilter = buildFacetFilterClauses(selectedFacets, excludingFacetId = facet.id)
            val nestedAggs = JSONObject().put(
                "options",
                JSONObject().put(
                    "terms",
                    JSONObject()
                        .put("field", facet.field)
                        .put("size", 30)
                        .put("order", JSONObject().put("_count", "desc"))
                )
            )

            val selected = selectedFacets[facet.id].orEmpty()
            if (selected.isNotEmpty()) {
                nestedAggs.put(
                    "selected",
                    JSONObject().put(
                        "terms",
                        JSONObject()
                            .put("field", facet.field)
                            .put("size", maxOf(30, selected.size))
                            .put("include", JSONArray(selected.sorted()))
                    )
                )
            }

            aggs.put(
                facet.id,
                JSONObject()
                    .put("filter", JSONObject().put("bool", JSONObject().put("must", scopedFilter)))
                    .put("aggs", nestedAggs)
            )
        }
        return aggs
    }

    private fun buildFacetFilterClauses(
        selectedFacets: Map<String, Set<String>>,
        excludingFacetId: String?,
    ): JSONArray {
        val must = JSONArray()
        facetConfigs.forEach { facet ->
            if (facet.id == excludingFacetId) return@forEach
            val values = selectedFacets[facet.id].orEmpty()
            if (values.isEmpty()) return@forEach

            val should = JSONArray()
            values.sorted().forEach { value ->
                should.put(
                    JSONObject().put(
                        "term",
                        JSONObject().put(facet.field, value)
                    )
                )
            }

            must.put(
                JSONObject().put(
                    "bool",
                    JSONObject()
                        .put("should", should)
                        .put("minimum_should_match", 1)
                )
            )
        }
        return must
    }

    private fun parseFacetSections(
        aggregations: JSONObject?,
        selectedFacets: Map<String, Set<String>>,
    ): List<FacetSection> {
        if (aggregations == null) return emptyList()
        val sections = mutableListOf<FacetSection>()

        facetConfigs.forEach { facet ->
            val facetAgg = aggregations.optJSONObject(facet.id) ?: return@forEach
            val optionBuckets = parseAggregationBuckets(facetAgg, "options")
            val selectedBuckets = parseAggregationBuckets(facetAgg, "selected")
            val activeValues = selectedFacets[facet.id].orEmpty()

            val mergedCounts = mutableMapOf<String, Int>()
            optionBuckets.forEach { mergedCounts[it.value] = it.count }
            selectedBuckets.forEach { mergedCounts[it.value] = it.count }
            activeValues.forEach { selected ->
                if (!mergedCounts.containsKey(selected)) mergedCounts[selected] = 0
            }

            val sorted = mergedCounts
                .map { (value, count) -> FacetBucket(value = value, count = count) }
                .sortedWith(
                    compareByDescending<FacetBucket> { activeValues.contains(it.value) }
                        .thenByDescending { it.count }
                        .thenBy { it.value.lowercase() }
                )

            if (sorted.isNotEmpty()) {
                sections.add(FacetSection(id = facet.id, title = facet.title, buckets = sorted))
            }
        }

        return sections
    }

    private fun parseAggregationBuckets(facetAgg: JSONObject, aggKey: String): List<FacetBucket> {
        val buckets = facetAgg
            .optJSONObject("aggs")
            ?.optJSONObject(aggKey)
            ?.optJSONArray("buckets")
            ?: facetAgg.optJSONObject(aggKey)?.optJSONArray("buckets")
            ?: facetAgg.optJSONArray("buckets")
            ?: return emptyList()

        val out = mutableListOf<FacetBucket>()
        for (i in 0 until buckets.length()) {
            val bucket = buckets.optJSONObject(i) ?: continue
            val key = bucket.opt("key")?.toString()?.trim().orEmpty()
            if (key.isEmpty()) continue
            out.add(FacetBucket(value = key, count = bucket.optInt("doc_count", 0)))
        }
        return out
    }

    private fun normalizeDisplayText(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        if (trimmed == "[]" || trimmed == "[ ]") return null

        if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
            val values = runCatching {
                val array = JSONArray(trimmed)
                buildList {
                    for (i in 0 until array.length()) {
                        val value = array.opt(i)?.toString()?.trim().orEmpty()
                        if (value.isNotEmpty() && value.lowercase() != "null") {
                            add(value)
                        }
                    }
                }
            }.getOrDefault(emptyList())

            if (values.isEmpty()) return null
            return values.joinToString(" • ")
        }

        return trimmed
    }

    private fun deriveManifestUrl(id: String?, model: String?): String? {
        val value = id?.trim().orEmpty()
        if (value.isEmpty()) return null

        if (value.startsWith("http") && value.contains("/works/")) {
            return if (value.contains("?")) "$value&as=iiif" else "$value?as=iiif"
        }

        val looksLikeWork = (model ?: "").contains("work", ignoreCase = true) || isUuid(value)
        return if (looksLikeWork) {
            "https://api.dc.library.northwestern.edu/api/v2/works/$value?as=iiif"
        } else {
            null
        }
    }

    private fun isUuid(value: String): Boolean = runCatching { UUID.fromString(value) }.isSuccess

    private fun lookupWorkVisibility(manifestUrl: String, manifestRoot: JSONObject): Boolean {
        val workId = extractWorkId(manifestUrl, manifestRoot) ?: return false
        return runCatching {
            val workJson = getJsonBlocking("https://api.dc.library.northwestern.edu/api/v2/works/$workId")
            val visibility = workJson.optStringOrNull("visibility")
                ?: workJson.optJSONObject("data")?.optStringOrNull("visibility")
            isRestrictedVisibility(visibility)
        }.getOrDefault(false)
    }

    private fun lookupCanvasVisibility(canvasUrl: String): Boolean {
        return runCatching {
            val canvasJson = getJsonBlocking(canvasUrl)
            val visibility = canvasJson.optStringOrNull("visibility")
                ?: canvasJson.optJSONObject("data")?.optStringOrNull("visibility")
            isRestrictedVisibility(visibility)
        }.getOrDefault(false)
    }

    private fun extractWorkId(manifestUrl: String, manifestRoot: JSONObject): String? {
        val candidates = listOfNotNull(
            manifestRoot.optStringOrNull("id"),
            manifestRoot.optStringOrNull("@id"),
            manifestUrl
        )
        for (candidate in candidates) {
            val id = extractWorkIdFromUrl(candidate)
            if (!id.isNullOrBlank()) return id
        }
        return null
    }

    private fun extractWorkIdFromUrl(rawUrl: String): String? {
        val normalized = rawUrl.trim()
        if (normalized.isEmpty()) return null
        val marker = "/works/"
        val index = normalized.indexOf(marker)
        if (index < 0) return null
        val start = index + marker.length
        if (start >= normalized.length) return null
        val tail = normalized.substring(start)
        val idPart = tail.substringBefore("/").substringBefore("?").trim()
        if (idPart.isEmpty()) return null
        return runCatching { URLDecoder.decode(idPart, "UTF-8") }.getOrDefault(idPart)
    }

    private fun isRestrictedVisibility(value: String?): Boolean {
        val normalized = value?.trim()?.lowercase() ?: return false
        return normalized == "institution" || normalized == "private" || normalized == "restricted"
    }

    private fun parseMetadata(metadata: JSONArray?): List<Pair<String, String>> {
        if (metadata == null) return emptyList()
        val out = mutableListOf<Pair<String, String>>()

        for (i in 0 until metadata.length()) {
            val entry = metadata.optJSONObject(i) ?: continue
            val label = parseTextValue(entry.opt("label")).trim()
            val value = parseTextValue(entry.opt("value")).trim()
            if (label.isNotEmpty() && value.isNotEmpty()) {
                out.add(label to value)
            }
        }

        return out
    }

    private fun parseCanvases(manifest: JSONObject): List<JSONObject> {
        val items = manifest.optJSONArray("items")
        if (items != null && items.length() > 0) {
            return jsonObjects(items)
        }

        val sequences = manifest.optJSONArray("sequences")
        val firstSeq = sequences?.optJSONObject(0)
        val canvases = firstSeq?.optJSONArray("canvases")
        return if (canvases != null) jsonObjects(canvases) else emptyList()
    }

    private fun extractImageInfo(canvas: JSONObject): IiifImageInfo? {
        val bodies = allAnnotations(canvas).flatMap { flattenBodies(it.bodies) }
        val body = bodies.firstOrNull { it.services.isNotEmpty() } ?: return null
        val service = body.services.firstOrNull() ?: return null
        val baseUrl = service.id ?: return null

        val width = service.width ?: body.width ?: canvas.optIntOrNull("width") ?: return null
        val height = service.height ?: body.height ?: canvas.optIntOrNull("height") ?: return null

        val tile = service.tiles.firstOrNull()
        val tileWidth = tile?.width ?: 512
        val tileHeight = tile?.height ?: tileWidth
        val scaleFactors = tile?.scaleFactors?.takeIf { it.isNotEmpty() }
            ?: defaultScaleFactors(width, height, tileWidth, tileHeight)

        return IiifImageInfo(
            baseUrl = baseUrl,
            width = width,
            height = height,
            tileWidth = tileWidth,
            tileHeight = tileHeight,
            scaleFactors = scaleFactors,
        )
    }

    private fun extractMediaInfo(canvas: JSONObject, manifest: JSONObject): IiifMediaInfo? {
        val annotationBodies = allAnnotations(canvas).flatMap { flattenBodies(it.bodies) }
        val canvasRenderings = oneOrMany(canvas.opt("rendering")).map { parseBody(it) }
        val manifestRenderings = oneOrMany(manifest.opt("rendering")).map { parseBody(it) }

        val candidates = annotationBodies + canvasRenderings + manifestRenderings
        val scored = candidates
            .mapNotNull { body ->
                val id = body.id ?: return@mapNotNull null
                val score = mediaScore(body)
                if (score > 0) body to score else null
            }
            .sortedByDescending { it.second }
            .firstOrNull()
            ?.first
            ?: return null

        val stream = scored.id ?: return null
        return IiifMediaInfo(
            streamUrl = stream,
            format = scored.format,
            type = scored.type,
            isHls = isHls(scored),
        )
    }

    private data class ParsedAnnotation(val bodies: List<JSONObject>)

    private fun allAnnotations(canvas: JSONObject): List<ParsedAnnotation> {
        val out = mutableListOf<ParsedAnnotation>()

        val pages = canvas.optJSONArray("items")
        if (pages != null) {
            for (i in 0 until pages.length()) {
                val page = pages.optJSONObject(i) ?: continue
                val annotations = page.optJSONArray("items") ?: continue
                for (j in 0 until annotations.length()) {
                    val annotation = annotations.optJSONObject(j) ?: continue
                    val bodies = oneOrMany(annotation.opt("body")).ifEmpty {
                        oneOrMany(annotation.opt("resource"))
                    }
                    out.add(ParsedAnnotation(bodies = bodies))
                }
            }
        }

        val legacyImages = canvas.optJSONArray("images")
        if (legacyImages != null) {
            for (i in 0 until legacyImages.length()) {
                val annotation = legacyImages.optJSONObject(i) ?: continue
                val bodies = oneOrMany(annotation.opt("body")).ifEmpty {
                    oneOrMany(annotation.opt("resource"))
                }
                out.add(ParsedAnnotation(bodies = bodies))
            }
        }

        return out
    }

    private data class ParsedTile(
        val width: Int,
        val height: Int?,
        val scaleFactors: List<Int>,
    )

    private data class ParsedService(
        val id: String?,
        val width: Int?,
        val height: Int?,
        val tiles: List<ParsedTile>,
    )

    private data class ParsedBody(
        val id: String?,
        val type: String?,
        val format: String?,
        val width: Int?,
        val height: Int?,
        val services: List<ParsedService>,
        val items: List<JSONObject>,
    )

    private fun parseBody(raw: JSONObject): ParsedBody {
        val services = oneOrMany(raw.opt("service")).map { svc ->
            val tiles = oneOrMany(svc.opt("tiles")).map { tile ->
                ParsedTile(
                    width = tile.optIntOrNull("width") ?: 512,
                    height = tile.optIntOrNull("height"),
                    scaleFactors = jsonInts(tile.optJSONArray("scaleFactors")),
                )
            }

            ParsedService(
                id = svc.idOrNull(),
                width = svc.optIntOrNull("width"),
                height = svc.optIntOrNull("height"),
                tiles = tiles,
            )
        }

        return ParsedBody(
            id = raw.idOrNull(),
            type = raw.optStringOrNull("type") ?: raw.optStringOrNull("@type"),
            format = raw.optStringOrNull("format"),
            width = raw.optIntOrNull("width"),
            height = raw.optIntOrNull("height"),
            services = services,
            items = oneOrMany(raw.opt("items")),
        )
    }

    private fun flattenBodies(bodies: List<JSONObject>): List<ParsedBody> {
        val out = mutableListOf<ParsedBody>()
        bodies.forEach { raw ->
            val parsed = parseBody(raw)
            out.add(parsed)
            if (parsed.items.isNotEmpty()) {
                out.addAll(flattenBodies(parsed.items))
            }
        }
        return out
    }

    private fun mediaScore(body: ParsedBody): Int {
        if (isHls(body)) return 4
        if (isAvMime(body.format)) return 3
        if (isAvType(body.type)) return 2
        val id = body.id?.lowercase().orEmpty()
        if (id.endsWith(".m3u8") || id.endsWith(".mp4") || id.endsWith(".mp3")) return 1
        return 0
    }

    private fun isHls(body: ParsedBody): Boolean {
        val format = body.format?.lowercase()
        if (format == null) {
            return body.id?.lowercase()?.endsWith(".m3u8") == true
        }

        return format == "application/vnd.apple.mpegurl" || format == "application/x-mpegurl"
    }

    private fun isAvMime(format: String?): Boolean {
        val value = format?.lowercase() ?: return false
        return value.startsWith("video/") || value.startsWith("audio/")
    }

    private fun isAvType(type: String?): Boolean {
        val value = type?.lowercase() ?: return false
        return value.contains("video") || value.contains("audio") || value.contains("sound")
    }

    private fun defaultScaleFactors(width: Int, height: Int, tileW: Int, tileH: Int): List<Int> {
        val maxDimension = maxOf(width, height)
        val factors = mutableListOf(1)
        var current = 1
        while (current * tileW < maxDimension || current * tileH < maxDimension) {
            current *= 2
            factors.add(current)
        }
        return factors
    }

    private fun parseLabel(raw: Any?): String = parseTextValue(raw)

    private fun parseTextValue(raw: Any?): String {
        return when (raw) {
            null -> ""
            is String -> raw
            is Number -> raw.toString()
            is Boolean -> raw.toString()
            is JSONArray -> {
                buildList {
                    for (i in 0 until raw.length()) {
                        add(parseTextValue(raw.opt(i)))
                    }
                }.firstOrNull { it.isNotBlank() } ?: ""
            }

            is JSONObject -> {
                val langKeys = raw.keys().asSequence().toList()
                langKeys.forEach { key ->
                    val value = raw.opt(key)
                    val parsed = parseTextValue(value)
                    if (parsed.isNotBlank()) return parsed
                }
                ""
            }

            else -> ""
        }
    }

    private fun oneOrMany(raw: Any?): List<JSONObject> {
        return when (raw) {
            is JSONObject -> listOf(raw)
            is JSONArray -> jsonObjects(raw)
            else -> emptyList()
        }
    }

    private fun jsonObjects(array: JSONArray): List<JSONObject> {
        val out = mutableListOf<JSONObject>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i)
            if (obj != null) out.add(obj)
        }
        return out
    }

    private fun jsonInts(array: JSONArray?): List<Int> {
        if (array == null) return emptyList()
        val out = mutableListOf<Int>()
        for (i in 0 until array.length()) {
            val value = array.optInt(i, Int.MIN_VALUE)
            if (value != Int.MIN_VALUE) out.add(value)
        }
        return out
    }

    private suspend fun getJson(url: String): JSONObject = withContext(Dispatchers.IO) {
        getJsonBlocking(url)
    }

    private suspend fun postJson(url: String, body: String): JSONObject = withContext(Dispatchers.IO) {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 20000
            doOutput = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json")
        }

        try {
            connection.outputStream.use { stream ->
                stream.write(body.toByteArray())
            }

            val status = connection.responseCode
            if (status !in 200..299) {
                throw IllegalStateException("Search failed: HTTP $status")
            }

            val text = BufferedReader(InputStreamReader(connection.inputStream)).use { it.readText() }
            JSONObject(text)
        } finally {
            connection.disconnect()
        }
    }

    private fun getJsonBlocking(url: String): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 15000
            setRequestProperty("Accept", "application/json")
        }

        try {
            val status = connection.responseCode
            if (status !in 200..299) {
                throw IllegalStateException("Request failed: HTTP $status")
            }

            val stream = connection.inputStream
            val text = BufferedReader(InputStreamReader(stream)).use { it.readText() }
            return JSONObject(text)
        } finally {
            connection.disconnect()
        }
    }
}

private fun JSONObject.idOrNull(): String? =
    optStringOrNull("id") ?: optStringOrNull("@id")

private fun JSONObject.optStringOrNull(key: String): String? =
    if (has(key) && !isNull(key)) {
        optString(key).trim().takeIf { it.isNotEmpty() }
    } else {
        null
    }

private fun JSONObject.optIntOrNull(key: String): Int? =
    if (has(key) && !isNull(key)) optInt(key) else null

private fun JSONObject.firstString(vararg keys: String): String? {
    for (key in keys) {
        val direct = optStringOrNull(key)
        if (direct != null) return direct

        val candidate = opt(key)
        when (candidate) {
            is JSONArray -> {
                for (i in 0 until candidate.length()) {
                    val value = candidate.opt(i)
                    if (value is String && value.isNotBlank()) return value
                    if (value is JSONObject) {
                        val nested = value.idOrNull() ?: value.optStringOrNull("label")
                        if (nested != null) return nested
                    }
                }
            }

            is JSONObject -> {
                val nested = candidate.idOrNull() ?: candidate.optStringOrNull("label")
                if (nested != null) return nested
            }
        }
    }
    return null
}
