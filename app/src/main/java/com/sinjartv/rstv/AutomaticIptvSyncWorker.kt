package com.sinjartv.rstv

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Refreshes every enabled remote IPTV feed even when the app UI is not open.
 * It only stores playlist data; RAMI TV playback and its server catalog are untouched.
 */
internal class AutomaticIptvSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val catalog = RemoteIptvCatalog.loadOrCached(applicationContext)
        val automaticSources = catalog.sources.filter { it.autoSync }
        if (automaticSources.isEmpty()) return@withContext Result.success()

        val preferences = applicationContext.getSharedPreferences(
            "rs_tv_remote_iptv_sync",
            Context.MODE_PRIVATE
        )
        val now = System.currentTimeMillis()
        var failures = 0

        // Catalogue feeds use their own interval; downloaded country packages refresh every 6 hours.
        val catalogIds = automaticSources.map { it.source.id }.toSet()
        val jobs = automaticSources.map { it.source to it.refreshIntervalMinutes } +
            savedPackageSources(applicationContext, catalog.iptvOrgCountryCodes, catalog.douboCountryCodes)
                .filter { it.id !in catalogIds }
                .map { it to 360 }

        jobs.forEach { (source, intervalMinutes) ->
            val lastRefresh = preferences.getLong("last_refresh_${source.id}", 0L)
            if (now - lastRefresh < intervalMinutes * 60_000L) {
                return@forEach
            }

            try {
                val content = RemotePlaylistDownloader.download(source)
                val parsed = M3uPlaylistParser.parse(content)
                check(parsed.isValidPlaylist && parsed.channels.isNotEmpty()) {
                    "Remote IPTV source returned no valid channels: ${source.id}"
                }
                LocalLibraryStore.saveRemoteSource(
                    applicationContext,
                    RemoteSourceSnapshot(
                        id = source.id,
                        name = source.name,
                        provider = source.provider,
                        attribution = source.attribution,
                        content = content
                    )
                )
                preferences.edit()
                    .putLong("last_refresh_${source.id}", now)
                    .commit()
            } catch (_: Exception) {
                failures++
            }
        }

        if (failures > 0) Result.retry() else Result.success()
    }

    /** Country packages the user has downloaded, rebuilt from their known definitions. */
    private fun savedPackageSources(
        context: Context,
        catalogIptvOrgCodes: List<String>?,
        catalogDouboCodes: List<String>?
    ): List<RemotePlaylistSource> {
        val savedIds = LocalLibraryStore.loadRemoteSources(context).map { it.id }.toSet()
        val savedIptvOrgCodes = savedIds.filter { it.startsWith("iptv-org-") }
            .map { it.removePrefix("iptv-org-").uppercase(Locale.ROOT) }
        return (RemotePlaylistSources.playlists +
            RemotePlaylistSources.douboCountryPackages(catalogDouboCodes) +
            RemotePlaylistSources.countryPackages(savedIptvOrgCodes + catalogIptvOrgCodes.orEmpty()))
            .filter { it.id in savedIds }
            .distinctBy { it.id }
    }
}

internal object AutomaticIptvSyncScheduler {
    private const val PERIODIC_WORK = "rs-tv-automatic-iptv-sync"
    private const val IMMEDIATE_WORK = "rs-tv-automatic-iptv-sync-once"

    fun enqueue(context: Context) {
        val manager = WorkManager.getInstance(context.applicationContext)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val periodic = PeriodicWorkRequestBuilder<AutomaticIptvSyncWorker>(
            6,
            TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .build()

        manager.enqueueUniquePeriodicWork(
            PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            periodic
        )

        val immediate = OneTimeWorkRequestBuilder<AutomaticIptvSyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        manager.enqueueUniqueWork(
            IMMEDIATE_WORK,
            ExistingWorkPolicy.KEEP,
            immediate
        )
    }
}
