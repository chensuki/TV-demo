package com.example.tvlauncherdemo.apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.appcompat.content.res.AppCompatResources
import com.example.tvlauncherdemo.R

class InstalledAppRepository(
    private val packageManager: PackageManager,
    private val fallbackIcon: Drawable,
) {
    constructor(context: Context) : this(
        packageManager = context.packageManager,
        fallbackIcon = requireNotNull(
            AppCompatResources.getDrawable(context, R.drawable.ic_default_app),
        ),
    )

    fun loadLaunchableApps(): List<InstalledApp> {
        val firstCandidateByComponent = linkedMapOf<String, LaunchCandidate>()
        LauncherQueryPolicy.categories.forEach { category ->
            queryCategory(category).forEach resolveInfoLoop@{ resolveInfo ->
                val descriptor = resolveInfo.toDescriptor() ?: return@resolveInfoLoop
                firstCandidateByComponent.putIfAbsent(
                    descriptor.componentKey,
                    LaunchCandidate(descriptor, resolveInfo, category),
                )
            }
        }

        return AppOrdering.normalize(firstCandidateByComponent.values.map { it.descriptor })
            .mapNotNull { descriptor ->
                val candidate = firstCandidateByComponent[descriptor.componentKey] ?: return@mapNotNull null
                InstalledApp(
                    descriptor = descriptor,
                    icon = candidate.loadIcon(),
                    launchIntent = Intent(Intent.ACTION_MAIN)
                        .addCategory(candidate.category)
                        .setComponent(ComponentName(descriptor.packageName, descriptor.activityName)),
                )
            }
    }

    private fun queryCategory(category: String): List<ResolveInfo> = try {
        queryLauncherActivities(Intent(Intent.ACTION_MAIN).addCategory(category))
    } catch (_: SecurityException) {
        emptyList()
    } catch (_: RuntimeException) {
        emptyList()
    }

    private fun ResolveInfo.toDescriptor(): AppDescriptor? = try {
        val info = activityInfo
        AppDescriptor(
            label = loadLabel(packageManager)?.toString().orEmpty(),
            packageName = info.packageName.orEmpty(),
            activityName = info.name.orEmpty(),
        )
    } catch (_: SecurityException) {
        null
    } catch (_: RuntimeException) {
        null
    }

    private fun LaunchCandidate.loadIcon(): Drawable = try {
        resolveInfo.loadIcon(packageManager) ?: fallbackIcon
    } catch (_: SecurityException) {
        fallbackIcon
    } catch (_: RuntimeException) {
        fallbackIcon
    }

    private fun queryLauncherActivities(intent: Intent): List<ResolveInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0L),
            )
        } else {
            queryLauncherActivitiesLegacy(intent)
        }

    @Suppress("DEPRECATION")
    private fun queryLauncherActivitiesLegacy(intent: Intent): List<ResolveInfo> =
        packageManager.queryIntentActivities(intent, 0)

    private data class LaunchCandidate(
        val descriptor: AppDescriptor,
        val resolveInfo: ResolveInfo,
        val category: String,
    )
}
