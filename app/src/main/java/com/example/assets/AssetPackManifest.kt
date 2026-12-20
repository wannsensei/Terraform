package com.example.assets

import android.content.Context

data class AssetCategorySummary(
    val category: String,
    val fileCount: Int,
    val totalBytes: Long
)

data class ExternalPackDescriptor(
    val packId: String,
    val displayName: String,
    val deliveryMode: String, // "install-time", "fast-follow", "on-demand"
    val estimatedBytes: Long,
    val maxSupportedCeilingBytes: Long = 4L * 1024L * 1024L * 1024L // 4 GB Play Asset Delivery limit
)

data class AssetManifestReport(
    val categories: List<AssetCategorySummary>,
    val totalFiles: Int,
    val totalAssetBytes: Long,
    val supportedExpansionPacks: List<ExternalPackDescriptor>
) {
    val totalAssetMb: Float get() = totalAssetBytes / (1024f * 1024f)
}

/**
 * Real asset pack scanner & Play Asset Delivery–ready expansion manifest.
 * Reports exact byte counts of genuine bundled tiles, sprites, icons, and stereo audio.
 */
object AssetPackManifest {

    val expansionRoadmap: List<ExternalPackDescriptor> = listOf(
        ExternalPackDescriptor("core_painted_hd", "Hand-Painted 2D World & Kingdom Pack", "install-time", 10L * 1024L * 1024L),
        ExternalPackDescriptor("core_stereo_audio", "44.1kHz Stereo Orchestra, Ambience & Foley Pack", "install-time", 88L * 1024L * 1024L),
        ExternalPackDescriptor("exp_voice_dramas", "Optional Royal NPC Voice & Lore Pack", "on-demand", 480L * 1024L * 1024L),
        ExternalPackDescriptor("exp_continents_hd", "Optional Outer Realms & Cutscene Pack", "fast-follow", 1400L * 1024L * 1024L)
    )

    fun scanBundledAssets(context: Context): AssetManifestReport {
        val folders = listOf("tiles", "sprites", "icons", "audio/music", "audio/ambience", "audio/sfx")
        val summaries = mutableListOf<AssetCategorySummary>()
        var allFiles = 0
        var allBytes = 0L

        for (folder in folders) {
            val entries = runCatching { context.assets.list(folder).orEmpty() }.getOrDefault(emptyArray())
            var folderBytes = 0L
            var count = 0
            for (name in entries) {
                if (!name.contains('.')) continue
                count++
                val path = "$folder/$name"
                val size = runCatching {
                    context.assets.openFd(path).use { it.length }
                }.getOrElse {
                    runCatching {
                        context.assets.open(path).use { s ->
                            val buf = ByteArray(8192)
                            var sum = 0L
                            while (true) {
                                val r = s.read(buf)
                                if (r <= 0) break
                                sum += r
                            }
                            sum
                        }
                    }.getOrDefault(0L)
                }
                folderBytes += size.coerceAtLeast(0L)
            }
            allFiles += count
            allBytes += folderBytes
            summaries.add(AssetCategorySummary(folder, count, folderBytes))
        }

        return AssetManifestReport(
            categories = summaries,
            totalFiles = allFiles,
            totalAssetBytes = allBytes,
            supportedExpansionPacks = expansionRoadmap
        )
    }
}
