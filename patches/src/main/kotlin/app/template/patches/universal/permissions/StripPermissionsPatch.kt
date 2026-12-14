// The package must match the folder the file is saved in.
package app.template.patches.universal.permissions

// resourcePatch: a patch type for editing decoded resources, including AndroidManifest.xml.
import app.morphe.patcher.patch.resourcePatch
// stringOption: a text setting the user can fill in before patching.
import app.morphe.patcher.patch.stringOption
// Element: a DOM node that is an XML tag, such as <uses-permission>.
import org.w3c.dom.Element

// Every accepted entry must start with this text.
private const val PERMISSION_PREFIX = "android.permission."

// Turns "a, b,, c," into ["a", "b", "c"].
private fun parsePermissions(input: String?): List<String> =
    input.orEmpty()               // null becomes "", so split() is safe.
        .split(",")               // Cut the text at every comma.
        .map { it.trim() }        // Remove spaces and line breaks around each piece.
        .filter { it.isNotEmpty() } // Drop empty pieces from ",," or a trailing comma.

// "unused": nothing in the code refers to this value, because Morphe finds it by itself.
// "DEPRECATION": patcher 2.3.0+ prefers patch(), but resourcePatch still works (tested on 2.9.0).
@Suppress("unused", "DEPRECATION")
val stripPermissionsPatch = resourcePatch(
    name = "Strip permissions",   // Shown in the patch list. A patch without a name is not listed.
    description = "Removes the permissions you list from AndroidManifest.xml. May cause crashes.",
    default = false,              // Never applied unless the user turns it on.
) {
    // No compatibleWith(...) call here: that is what makes the patch universal.

    // "by" lets us read permissionsToRemove as an ordinary String? value.
    val permissionsToRemove by stringOption(
        key = "permissionsToRemove", // Internal ID, used when saving the setting.
        default = "",                // Blank means "remove nothing".
        title = "Permissions to remove",
        // Keep the words "separated by commas": Morphe Manager looks for them
        // and then shows an editable list instead of a plain text box.
        description = "Full permission names, separated by commas. " +
            "Example: android.permission.CAMERA, android.permission.RECORD_AUDIO",
        // all { } is true for an empty list, so null and blank input are accepted.
        validator = { value ->
            parsePermissions(value).all { it.startsWith(PERMISSION_PREFIX) }
        },
    )

    // execute runs while the APK is being patched.
    execute {
        // A Set gives fast lookups and ignores names typed twice.
        val targets = parsePermissions(permissionsToRemove).toSet()

        // Nothing to do: leave without opening (and rewriting) the manifest.
        if (targets.isEmpty()) {
            println("Strip Permissions: No permissions entered, skipping")
            return@execute // Leaves only the execute block.
        }

        // Open the manifest as a DOM tree. use { } saves and closes it afterwards.
        document("AndroidManifest.xml").use { manifest ->
            // A "live" list: it shrinks as soon as a matching node is removed.
            val nodes = manifest.getElementsByTagName("uses-permission")

            // Keeps track of which requested names were actually found.
            val removed = mutableSetOf<String>()

            // Go from last to first, so a removal never shifts an unvisited node.
            for (i in nodes.length - 1 downTo 0) {
                // item() returns a generic Node; Element gives access to attributes.
                val node = nodes.item(i) as Element

                // Returns "" if the attribute is missing, which never matches.
                val name = node.getAttribute("android:name")

                // Exact, case-sensitive comparison.
                if (name in targets) {
                    // A DOM node can only be removed through its parent.
                    node.parentNode.removeChild(node)
                    removed += name
                    println("Strip Permissions: Removed $name")
                }
            }

            // Point out typos, or permissions this app never requested.
            (targets - removed).forEach {
                println("Strip Permissions: Not found in manifest: $it")
            }
        }
    }
}