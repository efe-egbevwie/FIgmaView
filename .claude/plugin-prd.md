# CLAUDE.md — Figma IntelliJ Plugin Context

## What we are building

An IntelliJ plugin for Android/Kotlin developers that links `@Composable`
functions to their corresponding Figma frames. The goal is to let developers
view and inspect Figma designs without leaving the IDE.

---

## Core features

### 1. Local mapping file
- File: `.figma-links.json` at project root
- **Git-ignored** — no code pollution, no commit noise
- Maps fully qualified function names to Figma references
- The `FigmaMappingStore` project-level service owns reading/writing it

```json
{
  "com.example.ui.components.UserCardKt.UserCard": {
    "fileKey": "AbCdEf123",
    "nodeId": "4:12"
  }
}
```

- Optionally support a `.figma-links.shared.json` (committed) for team-wide
  mappings, with the personal file taking precedence

### 2. Inlay hints
- `InlayHintsProvider` renders a subtle `🎨 Figma` hint next to linked
  `@Composable` functions
- Clicking the hint opens the JCEF tool window deep-linked to the frame
- No code modification required — hints are derived from the mapping file

### 3. Gutter icons
- `LineMarkerProvider` places a gutter icon on every `@Composable`
- **Unlinked** functions: grey/dimmed icon → clicking opens an input popup
  asking the user to paste a Figma URL
- **Linked** functions: coloured icon → clicking opens the tool window
- Right-click on a linked function: "Edit Figma link" / "Remove Figma link"

### 4. JCEF tool window
- `JBCefBrowser` loads `www.figma.com` as the **top-level page** (not an
  iframe) — this avoids all CSP/frame-ancestors issues entirely
- Deep-links directly to the specific frame on load
- User logs into Figma once inside JCEF; session cookie persists across
  IDE restarts
- Must guard with `JBCefApp.isSupported()` — Android Studio ships without
  JCEF in some JBR builds; fall back to `BrowserUtil.browse(url)`

### 5. Refactoring listener
- `RefactoringElementListenerProvider` hooks into IntelliJ's rename/move
  pipeline
- Automatically updates the mapping file when a function is renamed or
  moved via IntelliJ refactoring tools
- Manual edits (vim, OS file manager, git mv) are NOT covered — surface
  dangling references as warnings in a tool window panel

---

## Figma identifiers

### The two stable identifiers
Every Figma node is uniquely and stably identified by:
- **File key** — assigned at file creation, survives renaming and workspace
  moves, only changes if the file is duplicated
- **Node ID** — assigned at node creation, stable under all canvas moves,
  renames, and reparenting within the same file; breaks only on cross-file
  cut-and-paste

### ID formats
| Context | Format | Example |
|---|---|---|
| Internal storage | colon-separated | `4:12` |
| Figma URLs | hyphen-separated | `4-12` |
| REST API | colon-separated | `4:12` |

### URL anatomy
```
https://www.figma.com/design/AbCdEf123/My-File-Name?node-id=4-12
                              ^^^^^^^^^               ^^^^
                              file key                node ID
```
The file name slug is **cosmetic** — Figma ignores it when routing. Strip
it and reconstruct a canonical URL from just the two IDs.

### URL parsing
Accept a full Figma URL paste (from "Copy link" in Figma) and extract both
IDs. Also accept the compact `figma:<fileKey>:<nodeId>` format as a
fallback.

```kotlin
val urlRegex = Regex(
    """figma\.com/(?:file|design)/([\w]+)/[^?]*\?node-id=([\w-]+)"""
)
// fileKey = groupValues[1]
// nodeId  = groupValues[2].replace("-", ":")  // normalise to 4:12
```

### Deep link construction
```kotlin
fun FigmaRef.toDeepLink() =
    "https://www.figma.com/design/$fileKey/file?node-id=${nodeId.replace(":", "-")}"

fun FigmaRef.toApiUrl() =
    "https://api.figma.com/v1/files/$fileKey/nodes?ids=$nodeId"
```

### Stability table
| Operation | Node ID | File Key |
|---|---|---|
| Move on canvas | ✅ Stable | ✅ Stable |
| Rename node/file | ✅ Stable | ✅ Stable |
| Move file to another workspace | ✅ Stable | ✅ Stable |
| Cut + paste to another file | ❌ New ID | ✅ Same |
| Duplicate the file | ✅ Same IDs | ❌ New key |

---

## Authentication

### What each approach needs

| Use case | What is needed |
|---|---|
| JCEF tool window (view Figma) | Nothing — user logs in once inside JCEF |
| REST API (validate nodes, fetch thumbnails) | Personal Access Token in `PasswordSafe` |
| Embed API (`embed.figma.com`) | OAuth app + `client_id` (even for read-only) |
| Full OAuth on behalf of users | OAuth app + callback server |

### Chosen approach
- **JCEF viewer**: no auth setup at all — Figma handles login in the browser
- **REST API calls**: Personal Access Token (PAT) stored in `PasswordSafe`,
  user pastes it once in plugin settings
- **No Embed API**: requires OAuth app registration and adds no benefit over
  the full editor
- **No OAuth server**: PAT covers all needed REST API use cases

### PAT settings UI
```kotlin
class FigmaSettingsConfigurable : Configurable {
    override fun createComponent() = panel {
        row("Figma Access Token:") {
            passwordField().bindText(
                { PasswordSafe.instance.getPassword(PAT_KEY) ?: "" },
                { PasswordSafe.instance.setPassword(PAT_KEY, it) }
            )
        }
        row {
            comment("Generate at figma.com → Account Settings → Personal access tokens")
        }
    }
}
```

---

## Figma API overview

### REST API endpoints used
| Purpose | Endpoint |
|---|---|
| Fetch node tree | `GET /v1/files/:key/nodes?ids=:nodeId` |
| Export frame as PNG | `GET /v1/images/:key?ids=:nodeId&format=png&scale=2` |
| Fetch full document | `GET /v1/files/:key` |

### Embed API
- Lives at `embed.figma.com` (separate subdomain, permissive CSP)
- Supports `node-id` param for deep linking
- Can control pan/zoom, page selection, Dev Mode, full screen
- Requires OAuth app `client_id` even for read-only embeds
- Private files still require the user to be logged in
- **Not used in this plugin** — full editor gives richer inspect experience

### VS Code extension comparison
The Figma VS Code extension works by loading `www.figma.com` inside a
WebView (Electron iframe). It works because Figma explicitly whitelisted
`vscode-webview:` in their CSP `frame-ancestors` directive. Our plugin
avoids this entirely by loading Figma as a top-level JCEF page.

---

## JCEF in IntelliJ vs VS Code WebView

| | VS Code | IntelliJ IDEA | Android Studio |
|---|---|---|---|
| Web engine | Electron (always present) | JBR with JCEF (bundled) | JBR may lack JCEF |
| End user setup needed | None | None | Possibly manual JBR switch |
| Guard required | No | Recommended | Required |

```kotlin
// Always check before using JCEF
if (!JBCefApp.isSupported()) {
    // Show notification guiding user to switch JBR, or fall back:
    BrowserUtil.browse(figmaDeepLink)
    return
}
```

---

## Mapping file — git ignore automation

On first use, automatically append to `.gitignore`:

```kotlin
fun ensureGitIgnored(project: Project) {
    val gitignore = Path(project.basePath!!, ".gitignore")
    if (!gitignore.exists()) return
    val content = gitignore.readText()
    if (".figma-links.json" !in content) {
        gitignore.appendText("\n# Figma plugin local mappings\n.figma-links.json\n")
    }
}
```

---

## Refactoring listener

```kotlin
class FigmaRefactoringListenerProvider : RefactoringElementListenerProvider {
    override fun getListener(element: PsiElement): RefactoringElementListener? {
        val function = element as? KtNamedFunction ?: return null
        val fqName = function.fqName?.asString() ?: return null
        FigmaMappingStore.getInstance(element.project)
            .getRef(fqName) ?: return null  // only register if mapped
        return FigmaRefactoringListener(element.project, fqName)
    }
}

class FigmaRefactoringListener(
    private val project: Project,
    private val oldFqName: String
) : RefactoringElementListener {
    override fun elementMoved(newElement: PsiElement) = updateMapping(newElement)
    override fun elementRenamed(newElement: PsiElement) = updateMapping(newElement)

    private fun updateMapping(newElement: PsiElement) {
        val newFqName = (newElement as? KtNamedFunction)
            ?.fqName?.asString() ?: return
        val store = FigmaMappingStore.getInstance(project)
        val ref = store.getRef(oldFqName) ?: return
        store.removeRef(oldFqName)
        store.setRef(newFqName, ref)
    }
}
```

Register in `plugin.xml`:
```xml
<refactoring.elementListenerProvider
    implementationClass="com.yourplugin.FigmaRefactoringListenerProvider"/>
```

---

## Key files to create

```
plugin/
├── src/main/kotlin/
│   ├── figma/
│   │   ├── model/
│   │   │   └── FigmaRef.kt                  // data class FigmaRef(fileKey, nodeId)
│   │   ├── store/
│   │   │   └── FigmaMappingStore.kt          // project service, reads/writes JSON
│   │   ├── ui/
│   │   │   ├── FigmaToolWindowFactory.kt     // registers tool window
│   │   │   ├── FigmaBrowserPanel.kt          // JBCefBrowser wrapper
│   │   │   └── FigmaSettingsConfigurable.kt  // PAT settings panel
│   │   ├── editor/
│   │   │   ├── FigmaInlayHintsProvider.kt    // inlay hints
│   │   │   └── FigmaLineMarkerProvider.kt    // gutter icons
│   │   ├── refactoring/
│   │   │   └── FigmaRefactoringListenerProvider.kt
│   │   └── actions/
│   │       ├── LinkToFigmaAction.kt          // right-click "Link to Figma"
│   │       └── EditFigmaLinkAction.kt        // right-click "Edit Figma link"
```

---

## Existing plugin context

- Already has a Bitbucket PR plugin with:
    - OAuth 2.0 (Authorization Code Grant, `BuiltInServerManager` callback)
    - `PasswordSafe` for token storage
    - Jewel/Compose UI (`bundledModule` for IntelliJ Platform 2025.1+)
    - `git4idea` integration (`GitRepositoryManager`, `GitFetchSupport`)
    - Block Inlay API for inline diff comments
- Target: IntelliJ Platform 2025.1+, Kotlin, Android Studio + IntelliJ IDEA