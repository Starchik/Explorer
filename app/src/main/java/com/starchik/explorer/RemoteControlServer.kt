package com.starchik.explorer

import fi.iki.elonen.NanoHTTPD
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.net.NetworkInterface
import java.net.URLEncoder
import java.net.URLConnection
import java.nio.charset.StandardCharsets
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ln

private const val REMOTE_CONTROL_PORT_START = 8080
private const val REMOTE_CONTROL_PORT_END = 8090
private const val REMOTE_SEARCH_LIMIT = 500
private const val REMOTE_COLLECTION_LIMIT = 800
private const val REMOTE_RECENT_LIMIT = 200

internal data class RemoteControlStartResult(
    val url: String?,
    val message: String
)

private enum class RemoteHomeMode {
    Recent,
    Root
}

private enum class RemoteSearchScope {
    Current,
    Everywhere
}

private enum class RemoteCollection(
    val slug: String,
    val title: String,
    val icon: String
) {
    Videos("videos", "Видео", "🎬"),
    Images("images", "Изображения", "🖼️"),
    Music("music", "Музыка", "🎵"),
    Apk("apk", "APK", "🤖"),
    Archives("archives", "Архивы", "🗜️"),
    Documents("documents", "Документы", "📄"),
    Trash("trash", "Корзина", "🗑️");

    companion object {
        fun fromSlug(value: String?): RemoteCollection? =
            entries.firstOrNull { it.slug == value }
    }
}

private data class RemoteContext(
    val path: String?,
    val homeMode: RemoteHomeMode,
    val collection: RemoteCollection?,
    val query: String,
    val scope: RemoteSearchScope,
    val message: String?
)

private data class RemoteCrumb(
    val label: String,
    val href: String?
)

private data class RemoteQuickFolder(
    val label: String,
    val relativePath: String
)

private data class RemoteStorageRoot(
    val file: File,
    val label: String,
    val isPrimary: Boolean
)

private data class RemotePageModel(
    val title: String,
    val subtitle: String,
    val items: List<File>,
    val breadcrumbs: List<RemoteCrumb>,
    val context: RemoteContext,
    val currentDirectory: File?,
    val currentStorageRoot: RemoteStorageRoot,
    val storageRoots: List<RemoteStorageRoot>,
    val emptyTitle: String,
    val emptyText: String
)

internal class RemoteControlController(
    private val rootDirs: List<File>
) {
    private var server: ExplorerWebServer? = null

    val isRunning: Boolean
        get() = server != null

    val url: String?
        get() = server?.let { currentUrl(it.listeningPort) }

    fun start(): RemoteControlStartResult {
        if (server != null) {
            val current = url
            return RemoteControlStartResult(
                url = current,
                message = current ?: "Remote control is already running."
            )
        }

        var lastError: IOException? = null
        for (port in REMOTE_CONTROL_PORT_START..REMOTE_CONTROL_PORT_END) {
            try {
                val candidate = ExplorerWebServer(rootDirs = rootDirs, port = port)
                candidate.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
                server = candidate
                val address = currentUrl(port)
                return RemoteControlStartResult(
                    url = address,
                    message = address ?: "Remote control started, but local IP address was not detected."
                )
            } catch (error: IOException) {
                lastError = error
            }
        }

        return RemoteControlStartResult(
            url = null,
            message = lastError?.message ?: "Cannot start remote control server."
        )
    }

    fun stop() {
        server?.stop()
        server = null
    }

    private fun currentUrl(port: Int): String? {
        val ipAddress = findLocalIpAddress() ?: return null
        return "http://$ipAddress:$port/"
    }
}

private class ExplorerWebServer(
    rootDirs: List<File>,
    port: Int
) : NanoHTTPD(port) {
    private val storageRoots = rootDirs
        .mapNotNull { runCatching { it.canonicalFile }.getOrNull() }
        .distinctBy { it.absolutePath }
        .mapIndexed { index, file ->
            RemoteStorageRoot(
                file = file,
                label = remoteStorageRootLabel(file, index == 0),
                isPrimary = index == 0
            )
        }
    private val primaryRoot = storageRoots.first().file

    override fun serve(session: IHTTPSession): Response {
        return try {
            when {
                session.uri == "/favicon.ico" ->
                    newFixedLengthResponse(Response.Status.NO_CONTENT, MIME_PLAINTEXT, "")

                session.uri == "/download" ->
                    serveDownload(session)

                session.uri == "/delete" && session.method == Method.POST ->
                    serveDelete(session)

                session.uri == "/rename" && session.method == Method.POST ->
                    serveRename(session)

                session.uri == "/move" && session.method == Method.POST ->
                    serveMove(session)

                else ->
                    servePage(session)
            }
        } catch (error: Exception) {
            newFixedLengthResponse(
                Response.Status.INTERNAL_ERROR,
                "text/plain; charset=utf-8",
                error.message ?: "Internal error"
            )
        }
    }

    private fun servePage(session: IHTTPSession): Response {
        val context = readContext(session.parameters)
        val model = buildPageModel(context)
        return htmlResponse(buildPageHtml(model))
    }

    private fun serveDownload(session: IHTTPSession): Response {
        val path = session.parameters["path"]?.firstOrNull()
        val target = resolvePath(path) ?: return forbiddenResponse()
        if (!target.exists() || target.isDirectory) {
            return textResponse(Response.Status.NOT_FOUND, "File not found.")
        }

        val mimeType = URLConnection.guessContentTypeFromName(target.name) ?: "application/octet-stream"
        val response = newChunkedResponse(
            Response.Status.OK,
            mimeType,
            FileInputStream(target)
        )
        response.addHeader("Content-Disposition", "attachment; filename=\"${safeHeaderFileName(target.name)}\"")
        return response
    }

    private fun serveDelete(session: IHTTPSession): Response {
        parseRequestBody(session)
        val context = readContext(session.parameters)
        val targets = resolveTargets(session.parameters)
        if (targets.isEmpty()) {
            return redirect(buildContextUrl(context, message = "Nothing selected for deletion."))
        }
        if (targets.any { target -> storageRoots.any { it.file == target } }) {
            return redirect(buildContextUrl(context, message = "Root folder cannot be deleted."))
        }

        targets.forEach { target ->
            val success = if (target.isDirectory) target.deleteRecursively() else target.delete()
            if (!success) {
                return redirect(buildContextUrl(context, message = "Delete failed for ${target.name}."))
            }
        }

        val message = if (targets.size == 1) {
            "Deleted ${targets.first().name}."
        } else {
            "Deleted ${targets.size} items."
        }
        return redirect(buildContextUrl(cleanContextAfterMutation(context, targets), message = message))
    }

    private fun serveRename(session: IHTTPSession): Response {
        parseRequestBody(session)
        val context = readContext(session.parameters)
        val target = resolvePath(session.parameters["path"]?.firstOrNull()) ?: return forbiddenResponse()
        val newName = session.parameters["newName"]?.firstOrNull().orEmpty().trim()

        val error = renameFileRemote(target, newName)
        return redirect(buildContextUrl(context, message = error ?: "Renamed ${target.name}."))
    }

    private fun serveMove(session: IHTTPSession): Response {
        parseRequestBody(session)
        val context = readContext(session.parameters)
        val targets = resolveTargets(session.parameters)
        val destinationPath = session.parameters["destinationPath"]?.firstOrNull().orEmpty().trim()
        if (targets.isEmpty()) {
            return redirect(buildContextUrl(context, message = "Nothing selected for move."))
        }

        val error = moveFilesRemote(targets, destinationPath)
        return redirect(
            buildContextUrl(
                cleanContextAfterMutation(context, targets),
                message = error ?: if (targets.size == 1) {
                    "Moved ${targets.first().name}."
                } else {
                    "Moved ${targets.size} items."
                }
            )
        )
    }

    private fun buildPageModel(context: RemoteContext): RemotePageModel {
        val query = context.query.trim()
        val requestedRoot = resolveStorageRoot(context.path)
        val activeRoot = requestedRoot ?: storageRoots.first()

        if (query.isNotBlank()) {
            if (context.scope == RemoteSearchScope.Everywhere) {
                val items = searchEverywhereRemote(storageRoots.map { it.file }, query)
                return RemotePageModel(
                    title = "Search",
                    subtitle = "Across all storage: \"$query\"",
                    items = items,
                    breadcrumbs = listOf(
                        RemoteCrumb("Remote", buildContextUrl(context.copy(query = "", scope = RemoteSearchScope.Current, collection = null, path = null, homeMode = RemoteHomeMode.Recent, message = null))),
                        RemoteCrumb("Search everywhere", null)
                    ),
                    context = context,
                    currentDirectory = null,
                    currentStorageRoot = activeRoot,
                    storageRoots = storageRoots,
                    emptyTitle = "No matches",
                    emptyText = "Nothing found across shared storage for \"$query\"."
                )
            }

            val currentDirectory = resolvePath(context.path) ?: activeRoot.file
            val items = if (currentDirectory.exists() && currentDirectory.isDirectory) {
                currentDirectory.listFiles()
                    ?.filter { it.name.contains(query, ignoreCase = true) }
                    ?.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase(Locale.getDefault()) })
                    .orEmpty()
            } else {
                emptyList()
            }
            return RemotePageModel(
                title = "Search",
                subtitle = "Inside ${currentDirectory.absolutePath}: \"$query\"",
                items = items,
                breadcrumbs = buildDirectoryCrumbs(currentDirectory) + RemoteCrumb("Search", null),
                context = context,
                currentDirectory = currentDirectory,
                currentStorageRoot = containingStorageRoot(currentDirectory) ?: activeRoot,
                storageRoots = storageRoots,
                emptyTitle = "No matches",
                emptyText = "Nothing found in this folder for \"$query\"."
            )
        }

        context.collection?.let { collection ->
            return RemotePageModel(
                title = collection.title,
                subtitle = "Across shared storage",
                items = loadCollectionRemote(storageRoots.map { it.file }, collection),
                breadcrumbs = listOf(
                    RemoteCrumb("Remote", buildContextUrl(context.copy(collection = null, homeMode = RemoteHomeMode.Recent, message = null))),
                    RemoteCrumb(collection.title, null)
                ),
                context = context,
                currentDirectory = null,
                currentStorageRoot = activeRoot,
                storageRoots = storageRoots,
                emptyTitle = "Collection is empty",
                emptyText = "No items were found in ${collection.title.lowercase(Locale.getDefault())}."
            )
        }

        if (context.path == null && context.homeMode == RemoteHomeMode.Recent) {
            return RemotePageModel(
                title = "Recent files",
                subtitle = "Newest items across shared storage",
                items = loadRecentFilesRemote(storageRoots.map { it.file }),
                breadcrumbs = listOf(
                    RemoteCrumb("Remote", buildContextUrl(context.copy(message = null))),
                    RemoteCrumb("Recent", null)
                ),
                context = context,
                currentDirectory = null,
                currentStorageRoot = activeRoot,
                storageRoots = storageRoots,
                emptyTitle = "No recent files",
                emptyText = "Nothing readable was found in shared storage."
            )
        }

        val target = resolvePath(context.path) ?: activeRoot.file
        val targetRoot = containingStorageRoot(target) ?: activeRoot
        if (!target.exists()) {
            return RemotePageModel(
                title = "Folder unavailable",
                subtitle = target.absolutePath,
                items = emptyList(),
                breadcrumbs = listOf(RemoteCrumb("Remote", buildContextUrl(context.copy(path = null, message = null)))),
                context = context,
                currentDirectory = targetRoot.file,
                currentStorageRoot = targetRoot,
                storageRoots = storageRoots,
                emptyTitle = "Folder unavailable",
                emptyText = "This path no longer exists."
            )
        }
        if (!target.isDirectory) {
            return RemotePageModel(
                title = target.name,
                subtitle = target.absolutePath,
                items = listOf(target),
                breadcrumbs = buildDirectoryCrumbs(target.parentFile ?: targetRoot.file),
                context = context,
                currentDirectory = target.parentFile ?: targetRoot.file,
                currentStorageRoot = targetRoot,
                storageRoots = storageRoots,
                emptyTitle = "File view",
                emptyText = "Open or download this file."
            )
        }

        val items = target.listFiles()
            ?.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase(Locale.getDefault()) })
            .orEmpty()

        return RemotePageModel(
            title = if (target == targetRoot.file) "${targetRoot.label} root" else target.name.ifBlank { target.absolutePath },
            subtitle = target.absolutePath,
            items = items,
            breadcrumbs = buildDirectoryCrumbs(target),
            context = context,
            currentDirectory = target,
            currentStorageRoot = targetRoot,
            storageRoots = storageRoots,
            emptyTitle = "Folder is empty",
            emptyText = "There are no visible items in this folder."
        )
    }

    private fun buildPageHtml(model: RemotePageModel): String {
        val builder = StringBuilder()
        val currentDirectory = model.currentDirectory
        val currentDirectoryPath = currentDirectory?.absolutePath.orEmpty()
        val contextInputs = buildContextHiddenInputs(model.context)
        val currentRoot = model.currentStorageRoot
        val quickFolders = buildQuickFolders(currentRoot.file)
        val searchPlaceholder = if (model.context.scope == RemoteSearchScope.Everywhere) {
            "Search across all storage"
        } else {
            "Search inside current folder"
        }
        val folderCount = model.items.count { it.isDirectory }
        val fileCount = model.items.count { !it.isDirectory }
        val visibleBytes = model.items.filterNot { it.isDirectory }.sumOf { it.length().coerceAtLeast(0L) }
        val refreshHref = buildContextUrl(model.context.copy(message = null))
        val parentHref = currentDirectory
            ?.takeIf { it != currentRoot.file }
            ?.parentFile
            ?.takeIf { parent -> containingStorageRoot(parent)?.file == currentRoot.file }
            ?.let {
                buildContextUrl(
                    model.context.copy(
                        path = it.absolutePath,
                        collection = null,
                        query = "",
                        homeMode = RemoteHomeMode.Root,
                        scope = RemoteSearchScope.Current,
                        message = null
                    )
                )
            }
        val bulkDestination = currentDirectory?.absolutePath ?: currentRoot.file.absolutePath

        builder.append(
            """
            <!doctype html>
            <html lang="en">
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width, initial-scale=1">
              <title>${escapeHtml(model.title)}</title>
              <style>
                :root {
                  --bg: #f3eee4;
                  --card: #fffaf0;
                  --card-2: #ffffff;
                  --ink: #1f2a2e;
                  --muted: #667579;
                  --line: #e6dcc8;
                  --accent: #0d6b63;
                  --accent-soft: #dff1eb;
                  --warn: #d95f43;
                  --gold: #b8860b;
                  --shadow: 0 12px 30px rgba(0,0,0,.08);
                }
                * { box-sizing: border-box; }
                body { margin: 0; background: linear-gradient(180deg, #f6f1e8 0%, var(--bg) 100%); color: var(--ink); font-family: "Segoe UI", sans-serif; }
                a { color: inherit; }
                .wrap { max-width: 1180px; margin: 0 auto; padding: 20px 14px 36px; }
                .hero { background: linear-gradient(145deg, #fffaf0 0%, #fff 100%); border-radius: 28px; padding: 20px; box-shadow: var(--shadow); }
                .title { font-size: 32px; font-weight: 700; margin: 0 0 8px; }
                .subtitle { color: var(--muted); word-break: break-all; margin-bottom: 14px; }
                .note { color: #6f5c22; background: #fff1c8; border: 1px solid #f1df9b; border-radius: 18px; padding: 12px 14px; }
                .section-title { margin: 18px 0 10px; font-size: 14px; font-weight: 700; letter-spacing: .08em; text-transform: uppercase; color: var(--muted); }
                .toolbar, .stats, .tabs, .collections, .quick, .crumbs, .searchbar, .bulk { display: flex; gap: 10px; flex-wrap: wrap; }
                .toolbar, .tabs, .collections, .quick, .stats { margin-top: 16px; }
                .toolbar { justify-content: space-between; align-items: center; }
                .toolbar-group { display: flex; gap: 10px; flex-wrap: wrap; }
                .stats { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); }
                .stat { background: rgba(255,255,255,.74); border: 1px solid rgba(0,0,0,.05); border-radius: 20px; padding: 12px 14px; min-height: 74px; }
                .stat span { display: block; color: var(--muted); font-size: 13px; margin-bottom: 6px; }
                .stat strong { display: block; font-size: 22px; line-height: 1.15; }
                .crumbs { margin-top: 16px; align-items: center; }
                .crumb { color: var(--muted); text-decoration: none; }
                .crumb.current { color: var(--ink); font-weight: 600; }
                .crumb-sep { color: #9aa8aa; }
                .tab, .chip, .btn, button, input, select { border-radius: 14px; }
                .tab, .chip, .btn { display: inline-flex; align-items: center; gap: 8px; text-decoration: none; }
                .tab { padding: 10px 14px; background: #ebe3d1; color: #38474a; }
                .tab.active { background: var(--accent); color: #fff; }
                .chip { padding: 10px 12px; background: var(--accent-soft); color: var(--accent); }
                .chip.folder { background: #ece5d6; color: #735d21; }
                .searchbar { margin-top: 18px; align-items: stretch; }
                .searchbar input[type=text] { flex: 1; min-width: 220px; border: 1px solid var(--line); padding: 12px 14px; background: #fff; }
                .searchbar select { border: 1px solid var(--line); padding: 12px 14px; background: #fff; }
                .btn, button { border: 0; padding: 11px 15px; cursor: pointer; }
                .btn.primary, button.primary { background: var(--accent); color: #fff; }
                .btn.secondary, button.secondary { background: #ece5d6; color: #334144; }
                .btn.warn, button.warn { background: var(--warn); color: #fff; }
                .message { margin-top: 16px; padding: 12px 14px; border-radius: 18px; background: var(--accent-soft); color: var(--accent); }
                .bulk { position: sticky; bottom: 12px; z-index: 6; margin-top: 20px; padding: 14px; background: rgba(255,255,255,.92); backdrop-filter: blur(8px); border: 1px solid rgba(0,0,0,.05); border-radius: 22px; align-items: center; box-shadow: var(--shadow); }
                .bulk strong { min-width: 110px; }
                .bulk input[type=text] { flex: 1; min-width: 220px; border: 1px solid var(--line); padding: 11px 13px; background: #fff; }
                .bulk .hint { color: var(--muted); font-size: 14px; }
                .list { display: grid; gap: 14px; margin-top: 18px; }
                .item { background: var(--card-2); border-radius: 24px; padding: 16px; box-shadow: 0 10px 24px rgba(0,0,0,.06); }
                .item-head { display: grid; gap: 12px; grid-template-columns: auto 1fr auto; align-items: start; }
                .check { margin-top: 6px; }
                .main { min-width: 0; }
                .item-main { display: grid; grid-template-columns: 56px minmax(0, 1fr); gap: 14px; align-items: start; }
                .icon { width: 56px; height: 56px; display: grid; place-items: center; border-radius: 20px; background: #efe7d9; font-size: 26px; }
                .name { font-size: 20px; font-weight: 650; margin: 2px 0 0; word-break: break-word; }
                .name a { text-decoration: none; }
                .meta { color: var(--muted); margin-top: 6px; line-height: 1.45; word-break: break-word; }
                .pathline { margin-top: 8px; color: #5c6d70; font-size: 14px; word-break: break-all; }
                .mini-actions { margin-top: 10px; display: flex; flex-wrap: wrap; gap: 10px; }
                .actions { display: flex; gap: 8px; flex-wrap: wrap; justify-content: flex-end; }
                .actions form { margin: 0; }
                .details { margin-top: 12px; padding-top: 12px; border-top: 1px solid var(--line); display: grid; gap: 10px; }
                .inline-form { display: flex; gap: 10px; flex-wrap: wrap; }
                .inline-form input[type=text] { flex: 1; min-width: 220px; border: 1px solid var(--line); padding: 10px 12px; background: #fff; }
                .mini-link { color: var(--gold); text-decoration: none; font-weight: 600; }
                .empty { margin-top: 18px; padding: 28px; border-radius: 24px; background: rgba(255,255,255,.72); color: var(--muted); text-align: center; }
                .toast { position: fixed; left: 50%; bottom: 24px; transform: translateX(-50%) translateY(12px); background: #203436; color: #fff; padding: 12px 16px; border-radius: 16px; opacity: 0; pointer-events: none; transition: .18s ease; z-index: 20; }
                .toast.show { opacity: 1; transform: translateX(-50%) translateY(0); }
                @media (max-width: 820px) {
                  .stats { grid-template-columns: repeat(2, minmax(0, 1fr)); }
                  .item-head { grid-template-columns: auto 1fr; }
                  .actions { grid-column: 1 / -1; justify-content: flex-start; }
                  .bulk strong { min-width: auto; width: 100%; }
                }
                @media (max-width: 560px) {
                  .wrap { padding-left: 10px; padding-right: 10px; }
                  .hero { border-radius: 24px; padding: 16px; }
                  .title { font-size: 27px; }
                  .stats { grid-template-columns: 1fr; }
                  .item-main { grid-template-columns: 48px minmax(0, 1fr); gap: 12px; }
                  .icon { width: 48px; height: 48px; border-radius: 16px; font-size: 22px; }
                  .bulk { bottom: 8px; }
                }
              </style>
            </head>
            <body>
              <div class="wrap">
                <div class="hero">
                  <div class="title">${escapeHtml(model.title)}</div>
                  <div class="subtitle">${escapeHtml(model.subtitle)}</div>
                  <div class="note">Remote control works inside your local network. Keep the app open and use this page from a browser on the same Wi-Fi.</div>
            """.trimIndent()
        )

        builder.append(
            """
                  <div class="toolbar">
                    <div class="toolbar-group">
                      <a class="btn secondary" href="${escapeHtmlAttribute(refreshHref)}">Refresh</a>
                      ${parentHref?.let { "<a class=\"btn secondary\" href=\"${escapeHtmlAttribute(it)}\">Parent</a>" }.orEmpty()}
                      <a class="btn secondary" href="${escapeHtmlAttribute(buildContextUrl(model.context.copy(path = currentRoot.file.absolutePath, collection = null, query = "", homeMode = RemoteHomeMode.Root, scope = RemoteSearchScope.Current, message = null)))}">Storage root</a>
                    </div>
                    <div class="toolbar-group">
                      ${if (currentDirectoryPath.isNotBlank()) "<button class=\"secondary\" type=\"button\" onclick=\"copyTextValue('${escapeHtmlJs(currentDirectoryPath)}', 'Path copied.')\">Copy path</button>" else ""}
                    </div>
                  </div>

                  <div class="stats">
                    ${renderStat("Visible items", model.items.size.toString())}
                    ${renderStat("Folders", folderCount.toString())}
                    ${renderStat("Files", fileCount.toString())}
                    ${renderStat("Visible size", formatServerBytes(visibleBytes))}
                  </div>

                  <div class="section-title">Modes</div>
                  <div class="tabs">
                    ${renderTab("Recent", buildContextUrl(model.context.copy(path = null, collection = null, query = "", homeMode = RemoteHomeMode.Recent, scope = RemoteSearchScope.Current, message = null)), model.context.path == null && model.context.collection == null && model.context.homeMode == RemoteHomeMode.Recent && model.context.query.isBlank())}
                    ${renderTab("Root", buildContextUrl(model.context.copy(path = currentRoot.file.absolutePath, collection = null, query = "", homeMode = RemoteHomeMode.Root, scope = RemoteSearchScope.Current, message = null)), model.context.collection == null && model.context.query.isBlank() && model.currentDirectory?.canonicalPath == currentRoot.file.canonicalPath)}
                  </div>

                  <div class="section-title">Storage</div>
                  <div class="quick">
                    ${model.storageRoots.joinToString(separator = "") { storageRoot ->
                        renderChip(
                            storageRoot.label,
                            buildContextUrl(model.context.copy(path = storageRoot.file.absolutePath, collection = null, query = "", homeMode = RemoteHomeMode.Root, scope = RemoteSearchScope.Current, message = null)),
                            if (storageRoot.file == currentRoot.file) "folder" else ""
                        )
                    }}
                  </div>

                  <div class="section-title">Collections</div>
                  <div class="collections">
                    ${RemoteCollection.entries.joinToString(separator = "") { collection ->
                        renderTab(
                            "${collection.icon} ${collection.title}",
                            buildContextUrl(model.context.copy(path = null, collection = collection, query = "", homeMode = RemoteHomeMode.Root, scope = RemoteSearchScope.Current, message = null)),
                            model.context.collection == collection && model.context.query.isBlank()
                        )
                    }}
                  </div>

                  <div class="section-title">Quick folders</div>
                  <div class="quick">
                    ${quickFolders.joinToString(separator = "") { folder ->
                        val folderFile = File(currentRoot.file, folder.relativePath)
                        if (folderFile.exists()) {
                            renderChip(
                                folder.label,
                                buildContextUrl(model.context.copy(path = folderFile.absolutePath, collection = null, query = "", homeMode = RemoteHomeMode.Root, scope = RemoteSearchScope.Current, message = null)),
                                "folder"
                            )
                        } else {
                            ""
                        }
                    }}
                  </div>

                  <form class="searchbar" method="get" action="/">
                    <input type="hidden" name="path" value="${escapeHtmlAttribute(currentDirectoryPath.takeIf { it.isNotBlank() } ?: currentRoot.file.absolutePath)}">
                    <input type="hidden" name="home" value="${escapeHtmlAttribute(model.context.homeMode.name.lowercase(Locale.getDefault()))}">
                    ${model.context.collection?.let { "<input type=\"hidden\" name=\"collection\" value=\"${escapeHtmlAttribute(it.slug)}\">" }.orEmpty()}
                    <input type="text" name="q" value="${escapeHtmlAttribute(model.context.query)}" placeholder="${escapeHtmlAttribute(searchPlaceholder)}">
                    <select name="scope">
                      <option value="current"${selectedIf(model.context.scope == RemoteSearchScope.Current)}>Here</option>
                      <option value="everywhere"${selectedIf(model.context.scope == RemoteSearchScope.Everywhere)}>Everywhere</option>
                    </select>
                    <button class="primary" type="submit">Search</button>
                    ${if (model.context.query.isNotBlank()) "<a class=\"btn secondary\" href=\"${buildContextUrl(model.context.copy(query = "", message = null))}\">Clear</a>" else ""}
                  </form>

                  <div class="crumbs">
                    ${model.breadcrumbs.joinToString(separator = "<span class=\"crumb-sep\">/</span>") { crumb ->
                        if (crumb.href == null) {
                            "<span class=\"crumb current\">${escapeHtml(crumb.label)}</span>"
                        } else {
                            "<a class=\"crumb\" href=\"${escapeHtmlAttribute(crumb.href)}\">${escapeHtml(crumb.label)}</a>"
                        }
                    }}
                  </div>

                  ${model.context.message?.takeIf { it.isNotBlank() }?.let { "<div class=\"message\">${escapeHtml(it)}</div>" }.orEmpty()}
                </div>

                <form id="bulk-form" class="bulk" method="post" action="/move">
                  $contextInputs
                  <strong><span id="selected-count">0</span> selected</strong>
                  <input id="bulk-destination" type="text" name="destinationPath" placeholder="Destination path" value="${escapeHtmlAttribute(bulkDestination)}">
                  <button class="secondary" type="button" onclick="fillDestination('${escapeHtmlJs(bulkDestination)}')">Use current</button>
                  <button class="secondary" type="button" onclick="toggleAll(true)">Select all</button>
                  <button class="secondary" type="button" onclick="toggleAll(false)">Clear</button>
                  <button class="primary" type="submit">Move selected</button>
                  <button class="warn" type="submit" formaction="/delete" onclick="return confirmBulkDelete()">Delete selected</button>
                  <span class="hint">Move and delete work with the checked items below.</span>
                </form>
            """.trimIndent()
        )

        if (model.items.isEmpty()) {
            builder.append(
                """
                <div class="empty">
                  <h3>${escapeHtml(model.emptyTitle)}</h3>
                  <p>${escapeHtml(model.emptyText)}</p>
                </div>
                """.trimIndent()
            )
        } else {
            builder.append("<div class=\"list\">")
            model.items.forEachIndexed { index, item ->
                val itemId = "item-$index"
                val renamePanelId = "rename-$index"
                val movePanelId = "move-$index"
                val openHref = if (item.isDirectory) {
                    buildContextUrl(
                        model.context.copy(
                            path = item.absolutePath,
                            collection = null,
                            query = "",
                            homeMode = RemoteHomeMode.Root,
                            scope = RemoteSearchScope.Current,
                            message = null
                        )
                    )
                } else {
                    "/download?path=${encode(item.absolutePath)}"
                }
                val folderHref = item.parentFile?.let {
                    buildContextUrl(
                        model.context.copy(
                            path = it.absolutePath,
                            collection = null,
                            query = "",
                            homeMode = RemoteHomeMode.Root,
                            scope = RemoteSearchScope.Current,
                            message = null
                        )
                    )
                }

                builder.append(
                    """
                    <div class="item">
                      <div class="item-head">
                        <div class="check">
                          <input form="bulk-form" class="item-check" type="checkbox" id="${escapeHtmlAttribute(itemId)}" name="selected" value="${escapeHtmlAttribute(item.absolutePath)}" onchange="updateSelectedCount()">
                        </div>
                        <div class="main">
                          <div class="item-main">
                            <div class="icon">${itemIcon(item)}</div>
                            <div>
                              <h3 class="name"><a href="${escapeHtmlAttribute(openHref)}">${escapeHtml(item.name.ifBlank { item.absolutePath })}</a></h3>
                              <div class="meta">${escapeHtml(itemMeta(item))}</div>
                              <div class="pathline">${escapeHtml(item.absolutePath)}</div>
                              <div class="mini-actions">
                                ${if (folderHref != null && model.currentDirectory?.absolutePath != item.parentFile?.absolutePath) {
                                    "<a class=\"mini-link\" href=\"${escapeHtmlAttribute(folderHref)}\">Open parent folder</a>"
                                } else {
                                    ""
                                }}
                                <button class="secondary" type="button" onclick="copyTextValue('${escapeHtmlJs(item.absolutePath)}', 'Path copied.')">Copy path</button>
                                ${if (!item.isDirectory) {
                                    "<button class=\"secondary\" type=\"button\" onclick=\"copyTextValue('${escapeHtmlJs("/download?path=${encode(item.absolutePath)}")}', 'Download link copied.')\">Copy link</button>"
                                } else {
                                    ""
                                }}
                              </div>
                            </div>
                          </div>
                          ${if (folderHref != null && model.currentDirectory?.absolutePath != item.parentFile?.absolutePath) {
                                ""
                            } else {
                                ""
                            }}
                        </div>
                        <div class="actions">
                          ${if (item.isDirectory) {
                                "<a class=\"btn primary\" href=\"${escapeHtmlAttribute(openHref)}\">Open</a>"
                            } else {
                                "<a class=\"btn primary\" href=\"${escapeHtmlAttribute(openHref)}\">Download</a>"
                            }}
                          <button class="secondary" type="button" onclick="togglePanel('${escapeHtmlJs(renamePanelId)}')">Rename</button>
                          <button class="secondary" type="button" onclick="togglePanel('${escapeHtmlJs(movePanelId)}')">Move</button>
                          <form method="post" action="/delete" onsubmit="return confirm('Delete ${escapeHtmlJs(item.name.ifBlank { item.absolutePath })}?')">
                            $contextInputs
                            <input type="hidden" name="path" value="${escapeHtmlAttribute(item.absolutePath)}">
                            <button class="warn" type="submit">Delete</button>
                          </form>
                        </div>
                      </div>

                      <div class="details" id="${escapeHtmlAttribute(renamePanelId)}" style="display:none;">
                        <form class="inline-form" method="post" action="/rename">
                          $contextInputs
                          <input type="hidden" name="path" value="${escapeHtmlAttribute(item.absolutePath)}">
                          <input type="text" name="newName" value="${escapeHtmlAttribute(item.name)}" placeholder="New name">
                          <button class="primary" type="submit">Save name</button>
                        </form>
                      </div>

                      <div class="details" id="${escapeHtmlAttribute(movePanelId)}" style="display:none;">
                        <form class="inline-form" method="post" action="/move">
                          $contextInputs
                          <input type="hidden" name="path" value="${escapeHtmlAttribute(item.absolutePath)}">
                          <input type="text" name="destinationPath" value="${escapeHtmlAttribute(model.currentDirectory?.absolutePath ?: currentRoot.file.absolutePath)}" placeholder="Destination path">
                          <button class="secondary" type="button" onclick="this.previousElementSibling.value='${escapeHtmlJs(bulkDestination)}'">Current</button>
                          <button class="primary" type="submit">Move here</button>
                        </form>
                      </div>
                    </div>
                    """.trimIndent()
                )
            }
            builder.append("</div>")
        }

        builder.append(
            """
              </div>
              <script>
                function togglePanel(id) {
                  const node = document.getElementById(id);
                  if (!node) return;
                  node.style.display = node.style.display === 'none' ? 'grid' : 'none';
                }
                function showToast(message) {
                  const node = document.getElementById('toast');
                  if (!node) return;
                  node.textContent = message;
                  node.classList.add('show');
                  window.clearTimeout(window.__toastTimer);
                  window.__toastTimer = window.setTimeout(function() {
                    node.classList.remove('show');
                  }, 1800);
                }
                function copyTextValue(value, successMessage) {
                  if (navigator.clipboard && navigator.clipboard.writeText) {
                    navigator.clipboard.writeText(value).then(function() {
                      showToast(successMessage || 'Copied.');
                    }).catch(function() {
                      window.prompt('Copy this value:', value);
                    });
                  } else {
                    window.prompt('Copy this value:', value);
                  }
                }
                function selectedItems() {
                  return Array.from(document.querySelectorAll('.item-check')).filter(function(box) { return box.checked; });
                }
                function updateSelectedCount() {
                  const count = selectedItems().length;
                  const target = document.getElementById('selected-count');
                  if (target) target.textContent = String(count);
                }
                function fillDestination(path) {
                  const input = document.getElementById('bulk-destination');
                  if (!input) return;
                  input.value = path;
                  input.focus();
                  showToast('Destination updated.');
                }
                function toggleAll(state) {
                  document.querySelectorAll('.item-check').forEach(function(box) { box.checked = state; });
                  updateSelectedCount();
                }
                function confirmBulkDelete() {
                  const count = selectedItems().length;
                  if (count === 0) {
                    alert('Nothing selected.');
                    return false;
                  }
                  return confirm('Delete ' + count + ' selected item(s)?');
                }
                updateSelectedCount();
              </script>
              <div id="toast" class="toast" aria-live="polite"></div>
            </body>
            </html>
            """.trimIndent()
        )

        return builder.toString()
    }

    private fun buildDirectoryCrumbs(directory: File): List<RemoteCrumb> {
        val rootEntry = containingStorageRoot(directory) ?: storageRoots.first()
        if (directory == rootEntry.file) {
            return listOf(
                RemoteCrumb("Remote", buildContextUrl(defaultContext())),
                RemoteCrumb(rootEntry.label, null)
            )
        }

        val crumbs = mutableListOf(
            RemoteCrumb("Remote", buildContextUrl(defaultContext())),
            RemoteCrumb(
                rootEntry.label,
                buildContextUrl(defaultContext().copy(path = rootEntry.file.absolutePath, homeMode = RemoteHomeMode.Root))
            )
        )

        val relative = directory.absolutePath.removePrefix(rootEntry.file.absolutePath).trimStart(File.separatorChar)
        var accumulated = rootEntry.file.absolutePath
        val segments = relative.split(File.separatorChar).filter { it.isNotBlank() }
        segments.forEachIndexed { index, segment ->
            accumulated = File(accumulated, segment).absolutePath
            crumbs += RemoteCrumb(
                label = segment,
                href = if (index == segments.lastIndex) {
                    null
                } else {
                    buildContextUrl(defaultContext().copy(path = accumulated, homeMode = RemoteHomeMode.Root))
                }
            )
        }
        return crumbs
    }

    private fun buildQuickFolders(root: File): List<RemoteQuickFolder> = listOf(
        RemoteQuickFolder("Download", "Download"),
        RemoteQuickFolder("Documents", "Documents"),
        RemoteQuickFolder("Pictures", "Pictures"),
        RemoteQuickFolder("DCIM", "DCIM")
    ).filter { File(root, it.relativePath).exists() }

    private fun buildContextHiddenInputs(context: RemoteContext): String = buildString {
        context.path?.let {
            append("<input type=\"hidden\" name=\"path\" value=\"${escapeHtmlAttribute(it)}\">")
        }
        append("<input type=\"hidden\" name=\"home\" value=\"${escapeHtmlAttribute(context.homeMode.name.lowercase(Locale.getDefault()))}\">")
        context.collection?.let {
            append("<input type=\"hidden\" name=\"collection\" value=\"${escapeHtmlAttribute(it.slug)}\">")
        }
        if (context.query.isNotBlank()) {
            append("<input type=\"hidden\" name=\"q\" value=\"${escapeHtmlAttribute(context.query)}\">")
        }
        append("<input type=\"hidden\" name=\"scope\" value=\"${escapeHtmlAttribute(context.scope.name.lowercase(Locale.getDefault()))}\">")
    }

    private fun buildContextUrl(
        context: RemoteContext,
        message: String? = context.message
    ): String {
        val parts = mutableListOf<String>()
        context.path?.takeIf { it.isNotBlank() }?.let { parts += "path=${encode(it)}" }
        if (context.homeMode != RemoteHomeMode.Root) {
            parts += "home=${encode(context.homeMode.name.lowercase(Locale.getDefault()))}"
        }
        context.collection?.let { parts += "collection=${encode(it.slug)}" }
        if (context.query.isNotBlank()) {
            parts += "q=${encode(context.query)}"
        }
        if (context.scope != RemoteSearchScope.Current) {
            parts += "scope=${encode(context.scope.name.lowercase(Locale.getDefault()))}"
        }
        if (!message.isNullOrBlank()) {
            parts += "msg=${encode(message)}"
        }
        return if (parts.isEmpty()) "/" else "/?${parts.joinToString("&")}"
    }

    private fun readContext(parameters: Map<String, List<String>>): RemoteContext {
        val path = parameters["path"]?.firstOrNull()?.takeIf { it.isNotBlank() }
        val homeMode = when (parameters["home"]?.firstOrNull()) {
            "root" -> RemoteHomeMode.Root
            else -> RemoteHomeMode.Recent
        }
        val scope = when (parameters["scope"]?.firstOrNull()) {
            "everywhere" -> RemoteSearchScope.Everywhere
            else -> RemoteSearchScope.Current
        }
        return RemoteContext(
            path = path,
            homeMode = homeMode,
            collection = RemoteCollection.fromSlug(parameters["collection"]?.firstOrNull()),
            query = parameters["q"]?.firstOrNull().orEmpty().trim(),
            scope = scope,
            message = parameters["msg"]?.firstOrNull()
        )
    }

    private fun defaultContext(): RemoteContext =
        RemoteContext(
            path = null,
            homeMode = RemoteHomeMode.Recent,
            collection = null,
            query = "",
            scope = RemoteSearchScope.Current,
            message = null
        )

    private fun cleanContextAfterMutation(context: RemoteContext, targets: List<File>): RemoteContext {
        if (context.collection != null || context.query.isNotBlank() || (context.path == null && context.homeMode == RemoteHomeMode.Recent)) {
            return context.copy(message = null)
        }

        val current = resolvePath(context.path)
        val validCurrent = current?.takeIf { it.exists() && it.isDirectory } ?: resolveStorageRoot(context.path)?.file ?: primaryRoot
        val deletedCurrent = targets.any { it == current }
        val currentRoot = containingStorageRoot(validCurrent)?.file ?: primaryRoot
        return context.copy(
            path = if (deletedCurrent) {
                validCurrent.parentFile
                    ?.takeIf { parent -> containingStorageRoot(parent)?.file == currentRoot }
                    ?.absolutePath
                    ?: currentRoot.absolutePath
            } else {
                validCurrent.absolutePath
            },
            homeMode = RemoteHomeMode.Root,
            message = null
        )
    }

    private fun resolveTargets(parameters: Map<String, List<String>>): List<File> {
        val raw = buildList {
            addAll(parameters["selected"].orEmpty())
            parameters["path"]?.firstOrNull()?.let { add(it) }
        }
        return raw
            .mapNotNull { resolvePath(it) }
            .filter { it.exists() }
            .distinctBy { it.absolutePath }
    }

    private fun resolvePath(rawPath: String?): File? {
        val candidate = if (rawPath.isNullOrBlank()) primaryRoot else File(rawPath)
        val resolved = try {
            candidate.canonicalFile
        } catch (_: IOException) {
            return null
        }

        return containingStorageRoot(resolved)?.let { resolved }
    }

    private fun resolveStorageRoot(rawPath: String?): RemoteStorageRoot? {
        val resolved = resolvePath(rawPath) ?: return null
        return containingStorageRoot(resolved)
    }

    private fun containingStorageRoot(file: File): RemoteStorageRoot? {
        val canonical = runCatching { file.canonicalFile }.getOrElse { file.absoluteFile }
        return storageRoots
            .sortedByDescending { it.file.absolutePath.length }
            .firstOrNull { rootEntry ->
                canonical == rootEntry.file || canonical.absolutePath.startsWith(rootEntry.file.absolutePath + File.separator)
            }
    }

    private fun parseRequestBody(session: IHTTPSession) {
        session.parseBody(mutableMapOf())
    }

    private fun redirect(target: String): Response =
        newFixedLengthResponse(Response.Status.REDIRECT, MIME_HTML, "").apply {
            addHeader("Location", target)
        }

    private fun forbiddenResponse(): Response =
        textResponse(Response.Status.FORBIDDEN, "Path is outside the allowed root.")

    private fun textResponse(status: Response.Status, text: String): Response =
        newFixedLengthResponse(status, "text/plain; charset=utf-8", text)

    private fun htmlResponse(html: String): Response =
        newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", html)
}

private fun renameFileRemote(file: File, newName: String): String? {
    if (newName.isBlank()) return "Name cannot be empty."
    val parent = file.parentFile ?: return "Parent folder is unavailable."
    val destination = File(parent, newName)
    if (destination.exists()) return "A file with this name already exists."
    return if (file.renameTo(destination)) null else "Rename failed."
}

private fun moveFilesRemote(files: List<File>, destinationPath: String): String? {
    validateMoveRemote(files, destinationPath)?.let { return it }
    val destinationDir = File(destinationPath)
    files.forEach { file ->
        val destination = File(destinationDir, file.name)
        if (!file.renameTo(destination)) {
            return "Move failed for ${file.name}."
        }
    }
    return null
}

private fun validateMoveRemote(files: List<File>, destinationPath: String): String? {
    if (files.isEmpty()) return "Nothing selected."
    if (destinationPath.isBlank()) return "Destination path cannot be empty."

    val destinationDir = File(destinationPath)
    if (!destinationDir.exists() || !destinationDir.isDirectory) {
        return "Destination folder does not exist."
    }

    files.forEach { file ->
        val sourcePath = file.absolutePath
        val destinationFile = File(destinationDir, file.name)
        if (file.parentFile?.absolutePath == destinationDir.absolutePath) {
            return "${file.name} is already here."
        }
        if (destinationDir.absolutePath == sourcePath) {
            return "Cannot move ${file.name} into itself."
        }
        if (file.isDirectory && destinationDir.absolutePath.startsWith(sourcePath + File.separator)) {
            return "Cannot move ${file.name} into its own subfolder."
        }
        if (destinationFile.exists()) {
            return "Destination already contains ${file.name}."
        }
    }

    return null
}

private fun loadRecentFilesRemote(roots: List<File>): List<File> {
    val files = mutableListOf<File>()
    roots.forEach { root ->
        for (file in root.walkTopDown().onEnter { it.canRead() }) {
            if (file == root || file.isDirectory) continue
            files += file
        }
    }
    return files.sortedByDescending { it.lastModified() }.take(REMOTE_RECENT_LIMIT)
}

private fun loadCollectionRemote(roots: List<File>, collection: RemoteCollection): List<File> {
    val items = mutableListOf<File>()
    roots.forEach { root ->
        for (file in root.walkTopDown().onEnter { it.canRead() }) {
            if (items.size >= REMOTE_COLLECTION_LIMIT) break
            if (file == root) continue
            if (!matchesRemoteCollection(file, collection)) continue
            items += file
        }
        if (items.size >= REMOTE_COLLECTION_LIMIT) return@forEach
    }
    return items.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase(Locale.getDefault()) })
}

private fun searchEverywhereRemote(roots: List<File>, query: String): List<File> {
    val results = mutableListOf<File>()
    roots.forEach { root ->
        for (file in root.walkTopDown().onEnter { it.canRead() }) {
            if (results.size >= REMOTE_SEARCH_LIMIT) break
            if (file == root) continue
            if (!file.name.contains(query, ignoreCase = true)) continue
            results += file
        }
        if (results.size >= REMOTE_SEARCH_LIMIT) return@forEach
    }
    return results.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase(Locale.getDefault()) })
}

private fun matchesRemoteCollection(file: File, collection: RemoteCollection): Boolean {
    val extension = file.extension.lowercase(Locale.getDefault())
    val name = file.name.lowercase(Locale.getDefault())
    return when (collection) {
        RemoteCollection.Videos -> extension in setOf("mp4", "mkv", "avi", "mov", "webm", "3gp", "m4v")
        RemoteCollection.Images -> extension in setOf("jpg", "jpeg", "png", "gif", "webp", "heic", "bmp")
        RemoteCollection.Music -> extension in setOf("mp3", "wav", "flac", "aac", "ogg", "m4a")
        RemoteCollection.Apk -> extension in setOf("apk", "apks", "xapk")
        RemoteCollection.Archives -> extension in setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz")
        RemoteCollection.Documents -> extension in setOf(
            "pdf", "txt", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "csv", "rtf", "odt"
        )
        RemoteCollection.Trash -> file.isDirectory && (
            name == "trash" ||
                name == ".trash" ||
                name == "recycle bin" ||
                name == ".recycle"
            ) || file.absolutePath.contains("${File.separator}.Trash", ignoreCase = true)
    }
}

private fun itemMeta(file: File): String = buildString {
    append(if (file.isDirectory) "Folder" else fileTypeLabel(file))
    if (!file.isDirectory) {
        append(" | ")
        append(formatServerBytes(file.length()))
    }
    if (file.lastModified() > 0L) {
        append(" | ")
        append(formatServerDate(file.lastModified()))
    }
}

private fun fileTypeLabel(file: File): String {
    if (file.isDirectory) return "Folder"
    return when {
        matchesRemoteCollection(file, RemoteCollection.Videos) -> "Video"
        matchesRemoteCollection(file, RemoteCollection.Images) -> "Image"
        matchesRemoteCollection(file, RemoteCollection.Music) -> "Music"
        matchesRemoteCollection(file, RemoteCollection.Apk) -> "APK"
        matchesRemoteCollection(file, RemoteCollection.Archives) -> "Archive"
        matchesRemoteCollection(file, RemoteCollection.Documents) -> "Document"
        else -> "File"
    }
}

private fun itemIcon(file: File): String {
    val name = file.name.lowercase(Locale.getDefault())
    return when {
        file.isDirectory && name == "download" -> "⬇️"
        file.isDirectory && name == "documents" -> "📄"
        file.isDirectory && (name == "dcim" || name == "pictures") -> "🖼️"
        file.isDirectory && name == "music" -> "🎵"
        file.isDirectory && name == "movies" -> "🎬"
        file.isDirectory && name.contains("android") -> "🤖"
        file.isDirectory -> "📁"
        matchesRemoteCollection(file, RemoteCollection.Videos) -> "🎬"
        matchesRemoteCollection(file, RemoteCollection.Images) -> "🖼️"
        matchesRemoteCollection(file, RemoteCollection.Music) -> "🎵"
        matchesRemoteCollection(file, RemoteCollection.Apk) -> "🤖"
        matchesRemoteCollection(file, RemoteCollection.Archives) -> "🗜️"
        matchesRemoteCollection(file, RemoteCollection.Documents) -> "📄"
        else -> "📦"
    }
}

private fun renderTab(label: String, href: String, active: Boolean): String =
    "<a class=\"tab${if (active) " active" else ""}\" href=\"${escapeHtmlAttribute(href)}\">${escapeHtml(label)}</a>"

private fun renderChip(label: String, href: String, extraClass: String = ""): String =
    "<a class=\"chip $extraClass\" href=\"${escapeHtmlAttribute(href)}\">${escapeHtml(label)}</a>"

private fun renderStat(label: String, value: String): String =
    "<div class=\"stat\"><span>${escapeHtml(label)}</span><strong>${escapeHtml(value)}</strong></div>"

private fun remoteStorageRootLabel(root: File, isPrimary: Boolean): String {
    if (isPrimary) return "Internal"
    val name = root.name.ifBlank { "drive" }
    return when {
        name.contains("usb", ignoreCase = true) || name.contains("otg", ignoreCase = true) -> "USB drive"
        name.contains('-') -> "Drive $name"
        else -> "External drive"
    }
}

private fun selectedIf(value: Boolean): String =
    if (value) " selected" else ""

private fun findLocalIpAddress(): String? {
    val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
    for (networkInterface in interfaces) {
        if (!networkInterface.isUp || networkInterface.isLoopback) continue
        val addresses = networkInterface.inetAddresses?.toList().orEmpty()
        for (address in addresses) {
            if (!address.isLoopbackAddress && address.hostAddress?.contains(':') == false) {
                return address.hostAddress
            }
        }
    }
    return null
}

private fun encode(value: String): String =
    URLEncoder.encode(value, StandardCharsets.UTF_8.name())

private fun escapeHtml(value: String): String = buildString(value.length) {
    value.forEach { char ->
        append(
            when (char) {
                '&' -> "&amp;"
                '<' -> "&lt;"
                '>' -> "&gt;"
                '"' -> "&quot;"
                '\'' -> "&#39;"
                else -> char
            }
        )
    }
}

private fun escapeHtmlAttribute(value: String): String =
    escapeHtml(value)

private fun escapeHtmlJs(value: String): String =
    value.replace("\\", "\\\\").replace("'", "\\'")

private fun safeHeaderFileName(value: String): String =
    value.replace("\"", "")

private fun formatServerBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (ln(bytes.toDouble()) / ln(1024.0)).toInt().coerceIn(0, units.lastIndex)
    val size = bytes / Math.pow(1024.0, digitGroups.toDouble())
    return String.format(Locale.US, "%.1f %s", size, units[digitGroups])
}

private fun formatServerDate(timestamp: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(timestamp))
