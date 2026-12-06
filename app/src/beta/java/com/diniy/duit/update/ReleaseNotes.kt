package com.diniy.duit.update

/**
 * Release notes come from GitHub and are untrusted. They are reduced to plain text (no HTML, no
 * links, no images) and shown with Text only, so nothing in them can run or open anything.
 */
internal data class NotesSection(val icon: String, val title: String, val items: List<NoteItem>)

internal data class NoteItem(val text: String, val bullet: Boolean)

internal fun parseReleaseNotes(raw: String): List<NotesSection> {
    val sections = mutableListOf<NotesSection>()
    var heading: String? = null
    var items = mutableListOf<NoteItem>()
    fun flush() {
        if (items.isNotEmpty()) sections += sectionFor(heading, items.toList())
        items = mutableListOf()
    }
    raw.take(12_000).replace("\r\n", "\n").lines().forEach { line ->
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return@forEach
        // Checksums belong to the release page and the updater's verification, not the welcome screen.
        if (CHECKSUM.containsMatchIn(trimmed)) return@forEach
        HEADING.matchEntire(trimmed)?.let {
            flush()
            heading = plainText(it.groupValues[1])
            return@forEach
        }
        val bullet = BULLET.matchEntire(trimmed)
        val text = plainText(bullet?.groupValues?.get(1) ?: trimmed)
        if (text.isNotBlank()) items += NoteItem(text, bullet != null)
    }
    flush()
    // An untitled intro before titled sections is just a lead-in: show it without a heading.
    if (sections.size > 1 && sections.first().title == "What's New" && sections.first().icon == "✨" && !startsWithHeading(raw)) {
        sections[0] = sections[0].copy(icon = "", title = "")
    }
    // Two headings that map to the same category (e.g. "New Features" and "What's New") become one section.
    val merged = mutableListOf<NotesSection>()
    for (section in sections) {
        val previous = merged.lastOrNull()
        if (previous != null && previous.title == section.title) {
            merged[merged.lastIndex] = previous.copy(items = previous.items + section.items)
        } else {
            merged += section
        }
    }
    sections.clear()
    sections += merged
    return sections
}

/**
 * The 3-5 points a person actually needs in the update dialogs, taken only from the release's own
 * notes (never invented). New features first, then improvements, then fixes. Lines that read like
 * development detail (commit hashes, PR numbers, refactor/chore/ci prefixes) are left out.
 */
internal fun releaseHighlights(raw: String, max: Int = 5, malay: Boolean = false): List<String> {
    val all = parseReleaseNotes(raw)
    val malaySections = all.filter { isMalaySection(it.title) }
    // A "## Bahasa Melayu" section is the BM copy of the highlights: shown alone in BM, never in English.
    if (malay && malaySections.isNotEmpty()) {
        return malaySections.flatMap { s -> s.items.filter { it.bullet } }.map { it.text.shorten(110) }.distinct().take(max)
    }
    // An untitled lead-in before titled sections is the headline, not a highlight.
    val sections = (all - malaySections.toSet()).let { rest -> if (rest.size > 1) rest.filter { it.title.isNotBlank() } else rest }
    fun rank(title: String) = when (title) {
        "What's New", "" -> 0
        "Improvements" -> 1
        "Bug Fixes" -> 2
        else -> 3
    }
    return sections
        .sortedBy { rank(it.title) }
        .flatMap { section -> section.items.filter { it.bullet }.ifEmpty { section.items } }
        .map { CONVENTIONAL_PREFIX.replace(it.text, "").trim() }
        .filter { it.isNotBlank() && !TECHNICAL.containsMatchIn(it) }
        .map { it.replaceFirstChar(Char::uppercaseChar).shorten(110) }
        .distinct()
        .take(max)
}

/** A short lead-in line written before the first bullet, if the author gave one. */
internal fun releaseHeadline(raw: String, malay: Boolean = false): String? {
    if (malay) {
        parseReleaseNotes(raw).firstOrNull { isMalaySection(it.title) }?.items?.firstOrNull { !it.bullet }
            ?.text?.takeIf { it.length in 4..90 && !TECHNICAL.containsMatchIn(it) }?.let { return it }
    }
    return englishHeadline(raw)
}

private fun isMalaySection(title: String) = "bahasa melayu" in title.lowercase()

private fun englishHeadline(raw: String): String? = raw.take(12_000).lineSequence()
    .map { it.trim() }
    .filter { it.isNotEmpty() && !CHECKSUM.containsMatchIn(it) }
    .firstOrNull()
    ?.takeIf { !HEADING.matches(it) && !BULLET.matches(it) }
    ?.let(::plainText)
    ?.takeIf { it.length in 4..90 && !TECHNICAL.containsMatchIn(it) }

private fun String.shorten(limit: Int): String =
    if (length <= limit) this else take(limit).substringBeforeLast(' ').trimEnd(',', ';', ':', '-') + "…"

/** Only headings the author wrote are categorised; untitled notes stay together under "What's New". */
private fun sectionFor(heading: String?, items: List<NoteItem>): NotesSection {
    val h = heading?.lowercase().orEmpty()
    return when {
        heading == null -> NotesSection("✨", "What's New", items)
        listOf("fix", "bug", "pembetulan", "baiki").any { it in h } -> NotesSection("🛠", "Bug Fixes", items)
        listOf("improve", "enhance", "performance", "penambahbaikan", "prestasi").any { it in h } ->
            NotesSection("🚀", "Improvements", items)
        listOf("new", "feature", "baru", "ciri").any { it in h } -> NotesSection("✨", "What's New", items)
        else -> NotesSection("📝", heading, items)
    }
}

internal fun plainText(input: String): String = input
    .replace(IMAGE, "")
    .replace(LINK) { it.groupValues[1] }
    .replace(HTML_TAG, "")
    .replace(EMPHASIS, "")
    .filter { it == '\t' || !it.isISOControl() }
    .trim()
    .take(500)

private fun startsWithHeading(raw: String): Boolean =
    raw.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() && !CHECKSUM.containsMatchIn(it) }
        ?.let { HEADING.matches(it) } == true

private val CHECKSUM = Regex("sha-?256", RegexOption.IGNORE_CASE)
private val CONVENTIONAL_PREFIX = Regex("""^(feat|fix|perf|docs|style)(\([^)]*\))?!?:\s*""", RegexOption.IGNORE_CASE)
private val TECHNICAL = Regex(
    """\b[0-9a-f]{7,40}\b|(?:^|\s)#\d+\b|\bPR\b|\bcommit\b|^(refactor|chore|ci|build|test|merge)\b|\bbump\b|versionCode|\bgradle\b|\bkotlin\b""",
    RegexOption.IGNORE_CASE
)
private val HEADING = Regex("""#{1,6}\s+(.+?)\s*#*""")
private val BULLET = Regex("""(?:[-*+•]|\d+[.)])\s+(.+)""")
private val IMAGE = Regex("""!\[[^\]]*]\([^)]*\)""")
private val LINK = Regex("""\[([^\]]*)]\([^)]*\)""")
private val HTML_TAG = Regex("""<[^>]*>""")
private val EMPHASIS = Regex("""\*\*|__|~~|`""")
