package dev.cluvex.zedsecure.domain.config

/**
 * Reads the token out of an invitation link.
 *
 * The panel keeps the token in the hash (`https://id.kraltech.ir/#/invite/<token>`)
 * so the site never logs it, and the app also accepts the same token in the path
 * and in the `zedsecure://invite/<token>` form.
 */
object InviteLink {
    private val TOKEN = Regex("[A-Za-z0-9_-]{10,}")

    fun parse(uri: String?): String? {
        val link = uri?.trim().orEmpty()
        if (link.isEmpty()) return null

        val hashPath = link.substringAfter('#', "").trimStart('/')
        val fromHash = if (hashPath.startsWith("invite/")) {
            hashPath.removePrefix("invite/").substringBefore('?').substringBefore('/')
        } else {
            null
        }

        val fromPath = link.substringAfter("/invite/", "")
            .takeIf { it.isNotEmpty() }
            ?.substringBefore('?')
            ?.substringBefore('#')
            ?.substringBefore('/')

        return listOfNotNull(fromHash, fromPath)
            .map { it.trim() }
            .firstOrNull { TOKEN.matches(it) }
    }
}
