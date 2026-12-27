package app.template.patches.universal.permissions

import app.morphe.patcher.patch.resourcePatch
import app.morphe.patcher.patch.stringListOption
import app.morphe.patcher.patch.OptionPreset
import org.w3c.dom.Element

@Suppress("unused", "DEPRECATION")
val stripPermissionsPatch = resourcePatch(
    name = "Strip permissions",
    description = "Removes the permissions you select from AndroidManifest.xml. " +
        "May cause crashes.",
    default = false,
) {
    val internetAndAdsPresets = listOf(
        OptionPreset(
            label = "Internet (full network access)",
            value = listOf("android.permission.INTERNET"),
        ),
        OptionPreset(
            label = "Access network state",
            value = listOf("android.permission.ACCESS_NETWORK_STATE"),
        ),
        OptionPreset(
            label = "Access Wi-Fi state",
            value = listOf("android.permission.ACCESS_WIFI_STATE"),
        ),
        OptionPreset(
            label = "Change network state",
            value = listOf("android.permission.CHANGE_NETWORK_STATE"),
        ),
        OptionPreset(
            label = "Change Wi-Fi state",
            value = listOf("android.permission.CHANGE_WIFI_STATE"),
        ),
        OptionPreset(
            label = "Access local network",
            value = listOf("android.permission.ACCESS_LOCAL_NETWORK"),
        ),
        OptionPreset(
            label = "Change Wi-Fi multicast state",
            value = listOf("android.permission.CHANGE_WIFI_MULTICAST_STATE"),
        ),
        OptionPreset(
            label = "Advertising ID (Android 13+)",
            value = listOf("com.google.android.gms.permission.AD_ID"),
        ),
    )

    val permissionsToRemove by stringListOption(
        key = "permissionsToRemove",
        title = "Permissions to remove",
        description = "Select one or more internet / advertising permissions " +
            "to strip from the manifest, or type additional permission names " +
            "manually.",
        default = emptyList(),
        presets = internetAndAdsPresets,
        allowCustom = true,
    )

    execute {
        val targets = permissionsToRemove
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        if (targets.isEmpty()) {
            println("Strip Permissions: No permissions selected, skipping")
            return@execute
        }

        document("AndroidManifest.xml").use { manifest ->
            val nodes = manifest.getElementsByTagName("uses-permission")
            val removed = mutableSetOf<String>()

            for (i in nodes.length - 1 downTo 0) {
                val node = nodes.item(i) as Element
                val name = node.getAttribute("android:name")

                if (name in targets) {
                    node.parentNode.removeChild(node)
                    removed += name
                    println("Strip Permissions: Removed $name")
                }
            }

            (targets - removed).forEach {
                println("Strip Permissions: Not found in manifest: $it")
            }
        }
    }
}