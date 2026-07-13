package com.example.tvlauncherdemo.apps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.os.Build
import com.example.tvlauncherdemo.R

class InstalledAppRepository(
    private val packageManager: PackageManager,
    private val fallbackIcon: Drawable,
) {
    constructor(context: Context) : this(
        packageManager = context.packageManager,
        fallbackIcon = requireNotNull(context.getDrawable(R.drawable.ic_default_app)),
    )

    fun loadLaunchableApps(): List<InstalledApp> {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = try {
            queryLauncherActivities(launcherIntent)
        } catch (_: SecurityException) {
            return emptyList()
        } catch (_: RuntimeException) {
            return emptyList()
        }

        val descriptors = mutableListOf<AppDescriptor>()
        val firstResolveInfoByComponent = linkedMapOf<String, ResolveInfo>()
        resolveInfos.forEach { resolveInfo ->
            val descriptor = try {
                val activityInfo = resolveInfo.activityInfo
                AppDescriptor(
                    label = resolveInfo.loadLabel(packageManager)?.toString().orEmpty(),
                    packageName = activityInfo.packageName.orEmpty(),
                    activityName = activityInfo.name.orEmpty(),
                )
            } catch (_: SecurityException) {
                return@forEach
            } catch (_: RuntimeException) {
                return@forEach
            }

            descriptors += descriptor
            firstResolveInfoByComponent.putIfAbsent(descriptor.componentKey, resolveInfo)
        }

        return AppOrdering.normalize(descriptors).map { descriptor ->
            val icon = try {
                firstResolveInfoByComponent[descriptor.componentKey]
                    ?.loadIcon(packageManager)
                    ?: fallbackIcon
            } catch (_: SecurityException) {
                fallbackIcon
            } catch (_: RuntimeException) {
                fallbackIcon
            }
            InstalledApp(descriptor, icon)
        }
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
}
