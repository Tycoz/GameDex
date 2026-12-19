package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import com.example.data.model.EditionType
import com.example.data.model.GameItem
import com.example.data.model.maxTargetPrice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WishlistExportOptions(
    val includeMaxPrices: Boolean = true,
    val includeEstimatedValues: Boolean = false
)

/**
 * Lightweight Wishlist sharing & export engine (zero external dependencies):
 * - Formatted Markdown / messaging text grouped by console.
 * - Self-contained responsive HTML page with embedded live JavaScript search and totals.
 */
object WishlistShareExportUtil {

    private const val TAG = "WishlistShareExportUtil"
    private const val EXPORT_SUBDIR = "exports"
    private const val HTML_FILE_PREFIX = "GameDex_Wishlist_"

    /**
     * Strictly filters to Wishlist games and groups them alphabetically by console,
     * with titles sorted A–Z inside each console group.
     */
    fun groupWishlistByConsole(games: List<GameItem>): Map<String, List<GameItem>> {
        val wishlistOnly = games.filter { it.isWishlist }
        if (wishlistOnly.isEmpty()) return emptyMap()

        val grouped = wishlistOnly.groupBy { game ->
            game.platform.trim().ifBlank { "Autre" }
        }
        val sortedResult = LinkedHashMap<String, List<GameItem>>(grouped.size)
        grouped.keys
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
            .forEach { consoleName ->
                val sortedGames = grouped[consoleName]
                    .orEmpty()
                    .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
                sortedResult[consoleName] = sortedGames
            }
        return sortedResult
    }

    /**
     * Escapes HTML special characters to prevent markup/script injection in generated HTML.
     */
    fun escapeHtml(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length + 16)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&#39;")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Builds the default filename: `GameDex_Wishlist_YYYY-MM-DD.html`.
     */
    fun generateHtmlFileName(nowMillis: Long = System.currentTimeMillis()): String {
        val dateSuffix = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))
        return "${HTML_FILE_PREFIX}${dateSuffix}.html"
    }

    /**
     * Generates a clean Markdown / messaging text list grouped by console.
     */
    fun generateFormattedText(
        games: List<GameItem>,
        options: WishlistExportOptions = WishlistExportOptions()
    ): String {
        val grouped = groupWishlistByConsole(games)
        if (grouped.isEmpty()) {
            return "Ma Wishlist GameDex est actuellement vide."
        }

        val allWishlist = grouped.values.flatten()
        val totalCount = allWishlist.size
        val countLabel = if (totalCount <= 1) "$totalCount jeu recherché" else "$totalCount jeux recherchés"
        val consoleCount = grouped.size
        val consoleLabel = if (consoleCount <= 1) "$consoleCount console" else "$consoleCount consoles"

        return buildString {
            appendLine("🎮 Ma Wishlist GameDex — $countLabel ($consoleLabel)")
            if (options.includeMaxPrices) {
                val totalMax = allWishlist.sumOf { safeAmount(it.maxTargetPrice) }
                if (totalMax > 0.0) {
                    appendLine("🎯 Budget max cumulé : ${CurrencyFormatUtil.formatEuro(totalMax)}")
                }
            }
            if (options.includeEstimatedValues) {
                val totalEst = allWishlist.sumOf { safeAmount(it.estimatedValue) }
                if (totalEst > 0.0) {
                    appendLine("💶 Cote estimée totale : ${CurrencyFormatUtil.formatEuro(totalEst)}")
                }
            }
            appendLine()

            grouped.forEach { (console, items) ->
                appendLine("### $console (${items.size})")
                items.forEach { game ->
                    val title = game.title.trim().ifBlank { "Jeu sans titre" }
                    val completeness = game.completeness.trim().ifBlank { "CIB" }
                    val edition = game.resolvedEditionType
                    val editionSuffix = if (edition != EditionType.STANDARD) " • ${edition.label}" else ""

                    val priceParts = mutableListOf<String>()
                    if (options.includeMaxPrices) {
                        val maxPrice = safeAmount(game.maxTargetPrice)
                        if (maxPrice > 0.0) {
                            priceParts += "Prix max : ${CurrencyFormatUtil.formatEuro(maxPrice)}"
                        }
                    }
                    if (options.includeEstimatedValues) {
                        val estValue = safeAmount(game.estimatedValue)
                        if (estValue > 0.0) {
                            priceParts += "Cote : ${CurrencyFormatUtil.formatEuro(estValue)}"
                        }
                    }
                    val priceSuffix = if (priceParts.isNotEmpty()) " (${priceParts.joinToString(" | ")})" else ""
                    appendLine("- **$title** — $completeness$editionSuffix$priceSuffix")
                }
                appendLine()
            }
            append("Partagé depuis GameDex")
        }.trimEnd()
    }

    /**
     * Generates a self-contained, responsive HTML/CSS/JS wishlist page (zero external dependencies)
     * with console grouping, live JavaScript filtering, and summary totals.
     */
    fun generateStandaloneHtml(
        games: List<GameItem>,
        options: WishlistExportOptions = WishlistExportOptions(),
        generatedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val grouped = groupWishlistByConsole(games)
        val allWishlist = grouped.values.flatten()
        val totalGames = allWishlist.size
        val totalConsoles = grouped.size
        val totalMaxBudget = allWishlist.sumOf { safeAmount(it.maxTargetPrice) }
        val totalEstimated = allWishlist.sumOf { safeAmount(it.estimatedValue) }
        val formattedDate = SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(Date(generatedAtMillis))
        val showAnyPrice = options.includeMaxPrices || options.includeEstimatedValues

        val sectionsHtml = buildString {
            if (grouped.isEmpty()) {
                appendLine("""<div class="empty">Votre Wishlist est actuellement vide.</div>""")
            } else {
                grouped.forEach { (console, items) ->
                    val escConsole = escapeHtml(console)
                    val escConsoleKey = escapeHtml(console.lowercase(Locale.ROOT))
                    appendLine("""<section class="console-group" data-console="$escConsoleKey">""")
                    appendLine("""  <div class="console-header">""")
                    appendLine("""    <h2>$escConsole</h2>""")
                    appendLine("""    <span class="badge count-badge">${items.size}</span>""")
                    appendLine("""  </div>""")
                    appendLine("""  <ul class="game-list">""")
                    items.forEach { game ->
                        val title = game.title.trim().ifBlank { "Jeu sans titre" }
                        val completeness = game.completeness.trim().ifBlank { "CIB" }
                        val edition = game.resolvedEditionType
                        val metaBits = buildList {
                            add(completeness)
                            if (edition != EditionType.STANDARD) add(edition.label)
                            if (game.region.isNotBlank()) add(game.region.trim())
                            if (game.releaseYear > 1950) add(game.releaseYear.toString())
                        }
                        val searchTokens = buildString {
                            append(title)
                            append(' ')
                            append(console)
                            append(' ')
                            append(completeness)
                            if (game.publisher.isNotBlank()) {
                                append(' ')
                                append(game.publisher.trim())
                            }
                        }.lowercase(Locale.ROOT)

                        val escTitle = escapeHtml(title)
                        val escSearch = escapeHtml(searchTokens)
                        val maxPrice = safeAmount(game.maxTargetPrice)
                        val estValue = safeAmount(game.estimatedValue)

                        appendLine("""    <li class="game-row" data-search="$escSearch">""")
                        appendLine("""      <div class="game-main">""")
                        appendLine("""        <div class="game-title">$escTitle</div>""")
                        appendLine("""        <div class="game-meta">""")
                        metaBits.forEach { bit ->
                            appendLine("""          <span class="pill">${escapeHtml(bit)}</span>""")
                        }
                        appendLine("""        </div>""")
                        appendLine("""      </div>""")

                        if (showAnyPrice) {
                            appendLine("""      <div class="game-prices">""")
                            if (options.includeMaxPrices && maxPrice > 0.0) {
                                appendLine("""        <span class="price-max">Max : ${escapeHtml(CurrencyFormatUtil.formatEuro(maxPrice))}</span>""")
                            }
                            if (options.includeEstimatedValues && estValue > 0.0) {
                                appendLine("""        <span class="price-est">Cote : ${escapeHtml(CurrencyFormatUtil.formatEuro(estValue))}</span>""")
                            }
                            appendLine("""      </div>""")
                        }
                        appendLine("""    </li>""")
                    }
                    appendLine("""  </ul>""")
                    appendLine("""</section>""")
                }
            }
        }

        val consoleChipsHtml = buildString {
            appendLine("""<button type="button" class="chip active" data-filter="all">Toutes ($totalGames)</button>""")
            grouped.forEach { (console, items) ->
                val escConsole = escapeHtml(console)
                val escConsoleKey = escapeHtml(console.lowercase(Locale.ROOT))
                appendLine("""<button type="button" class="chip" data-filter="$escConsoleKey">$escConsole (${items.size})</button>""")
            }
        }

        val summaryTotalsHtml = buildString {
            appendLine("""<div class="stat"><span class="stat-label">Jeux recherchés</span><span class="stat-value" id="visible-count">$totalGames</span></div>""")
            appendLine("""<div class="stat"><span class="stat-label">Consoles</span><span class="stat-value">$totalConsoles</span></div>""")
            if (options.includeMaxPrices && totalMaxBudget > 0.0) {
                appendLine("""<div class="stat"><span class="stat-label">Budget max cumulé</span><span class="stat-value accent-amber">${escapeHtml(CurrencyFormatUtil.formatEuro(totalMaxBudget))}</span></div>""")
            }
            if (options.includeEstimatedValues && totalEstimated > 0.0) {
                appendLine("""<div class="stat"><span class="stat-label">Cote estimée totale</span><span class="stat-value accent-green">${escapeHtml(CurrencyFormatUtil.formatEuro(totalEstimated))}</span></div>""")
            }
        }

        return """<!DOCTYPE html>
<html lang="fr">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Wishlist GameDex — $formattedDate</title>
  <style>
    :root {
      --bg: #f4f6fa;
      --surface: #ffffff;
      --surface-alt: #eef2f7;
      --text: #0f172a;
      --muted: #475569;
      --border: #dbe3ee;
      --primary: #4f46e5;
      --amber: #d97706;
      --green: #059669;
    }
    @media (prefers-color-scheme: dark) {
      :root {
        --bg: #0b0e18;
        --surface: #151926;
        --surface-alt: #1f2538;
        --text: #f8fafc;
        --muted: #94a3b8;
        --border: #2b324a;
        --primary: #818cf8;
        --amber: #fbbf24;
        --green: #34d399;
      }
    }
    * { box-sizing: border-box; }
    body {
      margin: 0;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
      background: var(--bg);
      color: var(--text);
      line-height: 1.45;
    }
    .container {
      max-width: 900px;
      margin: 0 auto;
      padding: 24px 16px 48px;
    }
    header {
      background: var(--surface);
      border: 1px solid var(--border);
      border-radius: 18px;
      padding: 20px;
      margin-bottom: 18px;
    }
    h1 {
      margin: 0 0 4px;
      font-size: 1.45rem;
      letter-spacing: -0.01em;
    }
    .subtitle {
      margin: 0 0 16px;
      color: var(--muted);
      font-size: 0.9rem;
    }
    .stats {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(145px, 1fr));
      gap: 10px;
    }
    .stat {
      background: var(--surface-alt);
      border-radius: 12px;
      padding: 10px 12px;
      display: flex;
      flex-direction: column;
    }
    .stat-label { font-size: 0.75rem; color: var(--muted); font-weight: 600; }
    .stat-value { font-size: 1.15rem; font-weight: 800; color: var(--primary); margin-top: 2px; }
    .accent-amber { color: var(--amber); }
    .accent-green { color: var(--green); }
    .controls {
      display: flex;
      flex-direction: column;
      gap: 10px;
      margin-bottom: 18px;
    }
    .search-input {
      width: 100%;
      padding: 12px 14px;
      border-radius: 12px;
      border: 1px solid var(--border);
      background: var(--surface);
      color: var(--text);
      font-size: 0.95rem;
      outline: none;
    }
    .search-input:focus { border-color: var(--primary); }
    .chips {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
    }
    .chip {
      border: 1px solid var(--border);
      background: var(--surface);
      color: var(--text);
      padding: 7px 12px;
      border-radius: 999px;
      font-size: 0.82rem;
      font-weight: 600;
      cursor: pointer;
    }
    .chip.active {
      background: var(--primary);
      border-color: var(--primary);
      color: #ffffff;
    }
    .console-group {
      background: var(--surface);
      border: 1px solid var(--border);
      border-radius: 16px;
      margin-bottom: 14px;
      overflow: hidden;
    }
    .console-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 12px 16px;
      background: var(--surface-alt);
      border-bottom: 1px solid var(--border);
    }
    .console-header h2 {
      margin: 0;
      font-size: 1rem;
    }
    .badge {
      background: var(--primary);
      color: #ffffff;
      font-size: 0.78rem;
      font-weight: 700;
      padding: 2px 10px;
      border-radius: 999px;
    }
    .game-list {
      list-style: none;
      margin: 0;
      padding: 0;
    }
    .game-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 12px;
      padding: 12px 16px;
      border-bottom: 1px solid var(--border);
    }
    .game-row:last-child { border-bottom: none; }
    .game-title { font-weight: 700; font-size: 0.96rem; margin-bottom: 4px; }
    .game-meta { display: flex; flex-wrap: wrap; gap: 6px; }
    .pill {
      font-size: 0.74rem;
      font-weight: 600;
      padding: 2px 8px;
      border-radius: 6px;
      background: var(--surface-alt);
      color: var(--muted);
    }
    .game-prices {
      display: flex;
      flex-direction: column;
      align-items: flex-end;
      gap: 4px;
      white-space: nowrap;
      font-size: 0.84rem;
      font-weight: 700;
    }
    .price-max { color: var(--amber); }
    .price-est { color: var(--green); }
    .empty {
      text-align: center;
      padding: 32px 16px;
      color: var(--muted);
      background: var(--surface);
      border: 1px solid var(--border);
      border-radius: 16px;
    }
    footer {
      text-align: center;
      color: var(--muted);
      font-size: 0.8rem;
      margin-top: 24px;
    }
    @media (max-width: 560px) {
      .game-row { flex-direction: column; align-items: flex-start; }
      .game-prices { flex-direction: row; gap: 10px; }
    }
  </style>
</head>
<body>
  <div class="container">
    <header>
      <h1>Wishlist GameDex</h1>
      <p class="subtitle">Liste exportée le $formattedDate</p>
      <div class="stats">
        $summaryTotalsHtml
      </div>
    </header>

    <div class="controls">
      <input id="search-input" class="search-input" type="search" placeholder="Rechercher un jeu, une console ou un éditeur..." aria-label="Rechercher dans la wishlist" />
      <div class="chips" id="console-chips">
        $consoleChipsHtml
      </div>
    </div>

    <main id="wishlist-sections">
      $sectionsHtml
    </main>
    <div id="no-results" class="empty" style="display: none;">Aucun jeu ne correspond à votre recherche.</div>

    <footer>Généré par GameDex — Page autonome hors ligne</footer>
  </div>

  <script>
    (function () {
      var searchInput = document.getElementById("search-input");
      var chips = Array.prototype.slice.call(document.querySelectorAll("#console-chips .chip"));
      var sections = Array.prototype.slice.call(document.querySelectorAll(".console-group"));
      var visibleCountEl = document.getElementById("visible-count");
      var noResultsEl = document.getElementById("no-results");
      var activeConsole = "all";

      function applyFilters() {
        var query = (searchInput && searchInput.value ? searchInput.value : "").trim().toLowerCase();
        var totalVisible = 0;

        sections.forEach(function (section) {
          var consoleKey = section.getAttribute("data-console") || "";
          var consoleMatch = activeConsole === "all" || consoleKey === activeConsole;
          var rows = Array.prototype.slice.call(section.querySelectorAll(".game-row"));
          var sectionVisible = 0;

          rows.forEach(function (row) {
            var tokens = row.getAttribute("data-search") || "";
            var match = consoleMatch && (query.length === 0 || tokens.indexOf(query) !== -1);
            row.style.display = match ? "" : "none";
            if (match) {
              sectionVisible++;
              totalVisible++;
            }
          });

          section.style.display = sectionVisible > 0 ? "" : "none";
          var badge = section.querySelector(".count-badge");
          if (badge) {
            badge.textContent = String(sectionVisible);
          }
        });

        if (visibleCountEl) {
          visibleCountEl.textContent = String(totalVisible);
        }
        if (noResultsEl) {
          noResultsEl.style.display = (sections.length > 0 && totalVisible === 0) ? "" : "none";
        }
      }

      if (searchInput) {
        searchInput.addEventListener("input", applyFilters);
      }
      chips.forEach(function (chip) {
        chip.addEventListener("click", function () {
          activeConsole = chip.getAttribute("data-filter") || "all";
          chips.forEach(function (c) { c.classList.remove("active"); });
          chip.classList.add("active");
          applyFilters();
        });
      });
    })();
  </script>
</body>
</html>
"""
    }

    /**
     * Writes the standalone HTML wishlist directly to a user-selected SAF Uri on [Dispatchers.IO].
     */
    suspend fun writeHtmlToUri(
        context: Context,
        uri: Uri,
        games: List<GameItem>,
        options: WishlistExportOptions = WishlistExportOptions()
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val html = generateStandaloneHtml(games, options)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(html.toByteArray(Charsets.UTF_8))
                out.flush()
                true
            } ?: false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write standalone wishlist HTML to Uri", e)
            false
        }
    }

    /**
     * Writes a temporary HTML file into `cacheDir/exports/`, cleans up previous wishlist HTML files,
     * and returns a [FileProvider] content URI ready for sharing.
     */
    suspend fun createCacheHtmlUri(
        context: Context,
        games: List<GameItem>,
        options: WishlistExportOptions = WishlistExportOptions()
    ): Uri? = withContext(Dispatchers.IO) {
        try {
            val appContext = context.applicationContext
            val exportDir = File(appContext.cacheDir, EXPORT_SUBDIR)
            if (!exportDir.exists()) {
                exportDir.mkdirs()
            }
            cleanupPreviousWishlistHtmlFiles(exportDir)

            val html = generateStandaloneHtml(games, options)
            val outFile = File(exportDir, generateHtmlFileName())
            FileOutputStream(outFile).use { stream ->
                stream.write(html.toByteArray(Charsets.UTF_8))
                stream.flush()
            }
            FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                outFile
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create cached wishlist HTML", e)
            null
        }
    }

    fun shareFormattedText(context: Context, text: String): Boolean {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Ma Wishlist GameDex")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(shareIntent, "Partager ma Wishlist (Texte)").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to share wishlist text", e)
            false
        }
    }

    fun shareHtmlFile(context: Context, fileUri: Uri): Boolean {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/html"
            putExtra(Intent.EXTRA_STREAM, fileUri)
            putExtra(Intent.EXTRA_SUBJECT, "Ma Wishlist GameDex (Page Web)")
            putExtra(Intent.EXTRA_TEXT, "Voici ma Wishlist GameDex au format page HTML autonome.")
            clipData = ClipData.newRawUri("GameDex Wishlist HTML", fileUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Partager ma Wishlist (HTML)").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to share wishlist HTML", e)
            false
        }
    }

    private fun cleanupPreviousWishlistHtmlFiles(exportDir: File) {
        exportDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.startsWith(HTML_FILE_PREFIX) && file.name.endsWith(".html", ignoreCase = true)) {
                runCatching { file.delete() }
            }
        }
    }

    private fun safeAmount(value: Double): Double {
        return if (value.isFinite() && value > 0.0) value else 0.0
    }
}
