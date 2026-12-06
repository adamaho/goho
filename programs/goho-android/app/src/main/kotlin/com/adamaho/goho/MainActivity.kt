package com.adamaho.goho

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.adamaho.goho.api.apiConverterFactories
import com.adamaho.goho.api.generated.BookUploadsApi
import com.adamaho.goho.api.generated.BooksApi
import com.adamaho.goho.api.generated.ReceiptUploadsApi
import com.adamaho.goho.api.generated.ReceiptsApi
import com.adamaho.goho.api.generated.RecipeUploadsApi
import com.adamaho.goho.api.generated.RecipesApi
import com.adamaho.goho.api.generated.infrastructure.ApiClient
import com.adamaho.goho.api.generated.model.Book
import com.adamaho.goho.api.generated.model.Receipt
import com.adamaho.goho.api.generated.model.ReceiptImageNotFound
import com.adamaho.goho.api.generated.model.ReceiptNotFound
import com.adamaho.goho.api.generated.model.ReceiptUploadNotFound
import com.adamaho.goho.api.generated.model.ReceiptUploadStatus
import com.adamaho.goho.api.generated.model.Recipe
import com.adamaho.goho.api.isNotFound
import com.adamaho.goho.theme.GohoSpacing
import com.adamaho.goho.theme.GohoTheme
import com.adamaho.goho.ui.components.FeedbackSnackbar
import com.adamaho.goho.ui.main.AddRecipeSheet
import com.adamaho.goho.ui.main.BookListController
import com.adamaho.goho.ui.main.BookListEntry
import com.adamaho.goho.ui.main.BookOptions
import com.adamaho.goho.ui.main.BookOverlayHost
import com.adamaho.goho.ui.main.BookOverview
import com.adamaho.goho.ui.main.DeletionKey
import com.adamaho.goho.ui.main.DeletionKind
import com.adamaho.goho.ui.main.Feedback
import com.adamaho.goho.ui.main.FeedbackMessage
import com.adamaho.goho.ui.main.HomeOverview
import com.adamaho.goho.ui.main.PendingDeletions
import com.adamaho.goho.ui.main.RECIPE_PDF_DIRECTORY
import com.adamaho.goho.ui.main.ReceiptDetailScreen
import com.adamaho.goho.ui.main.ReceiptListEntry
import com.adamaho.goho.ui.main.ReceiptListStatus
import com.adamaho.goho.ui.main.ReceiptOverview
import com.adamaho.goho.ui.main.ReceiptOverviewState
import com.adamaho.goho.ui.main.RecipeActionProblem
import com.adamaho.goho.ui.main.RecipeDetailScreen
import com.adamaho.goho.ui.main.RecipeListController
import com.adamaho.goho.ui.main.RecipeLoad
import com.adamaho.goho.ui.main.RecipeOverview
import com.adamaho.goho.ui.main.RecipePdfApi
import com.adamaho.goho.ui.main.RecipePdfLoad
import com.adamaho.goho.ui.main.ScanKind
import com.adamaho.goho.ui.main.ScanPreviewScreen
import com.adamaho.goho.ui.main.Section
import com.adamaho.goho.ui.main.SectionScreen
import com.adamaho.goho.ui.main.ThumbnailCache
import com.adamaho.goho.ui.main.UploadStatus
import com.adamaho.goho.ui.main.deleteAndConfirm
import com.adamaho.goho.ui.main.filePart
import com.adamaho.goho.ui.main.recipePageUrl
import com.adamaho.goho.ui.main.recipePlainText
import com.adamaho.goho.ui.main.rememberClock
import com.adamaho.goho.ui.main.rememberSectionSearch
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions.RESULT_FORMAT_JPEG
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions.SCANNER_MODE_FULL
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import java.io.File
import java.time.ZoneId
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import okhttp3.MultipartBody
import okhttp3.OkHttpClient

/** The section root; the selected section is activity state, so Back does not switch sections. */
@Serializable private data object SectionRoute : NavKey

@Serializable private data class ReceiptDetailRoute(val receiptId: String) : NavKey

@Serializable private data class RecipeDetailRoute(val recipeId: String) : NavKey

/** A scanned image waiting in the preview, with the kind of scan that decides its upload. */
private data class Capture(val kind: ScanKind, val imageUri: Uri)

/** The Add author form opened on its own, from the book overlay or a snackbar's Edit. */
private data class AuthorRequest(val book: Book, val draft: String)

class MainActivity : ComponentActivity() {
    private var capture by mutableStateOf<Capture?>(null)
    /** The kind of the open scanner, saved in case this activity is recreated behind it. */
    private var scannerKind: ScanKind? = null
    /** The recipe the open photo picker is choosing for, saved like [scannerKind]. */
    private var photoPickerRecipeId: String? = null
    private var isOpeningScanner by mutableStateOf(false)
    private var uploadStatus by mutableStateOf(UploadStatus.Ready)
    private var overviewState by mutableStateOf(ReceiptOverviewState())
    private var receiptUploadToReveal by mutableStateOf<String?>(null)
    private var bookUploadToReveal by mutableStateOf<UUID?>(null)
    private var section by mutableStateOf(Section.Home)
    private var authorRequest by mutableStateOf<AuthorRequest?>(null)
    private var addRecipeOpen by mutableStateOf(false)
    /** Shows the new link's row at the top of Recipes, after Add recipe or Try again sends it. */
    private var revealRecipes by mutableStateOf(false)
    /** The open book overlay's fixed actions, which the snackbar clears while Add is hidden. */
    private var overlayActionsHeight by mutableStateOf(0.dp)
    private var pollingJob: Job? = null
    private var refreshAfterCurrent = false
    private var historyRevision = 0L

    private val receiptUploadsApi by lazy { service<ReceiptUploadsApi>() }
    private val receiptsApi by lazy { service<ReceiptsApi>() }
    private val receiptThumbnails =
        ThumbnailCache(DpSize(GohoSpacing.thumbWidth, GohoSpacing.thumbHeight)) {
            loadReceiptImage(it)
        }
    private val feedback = Feedback()
    private val deletions by lazy { PendingDeletions(lifecycleScope, feedback) }
    private val books by lazy {
        BookListController(
            lifecycleScope,
            service<BooksApi>(),
            service<BookUploadsApi>(),
            deletions,
            feedback,
            ::isOffline,
        )
    }
    private val recipes by lazy {
        RecipeListController(
            lifecycleScope,
            service<RecipesApi>(),
            service<RecipePdfApi>(),
            File(cacheDir, RECIPE_PDF_DIRECTORY),
            service<RecipeUploadsApi>(),
            deletions,
            feedback,
            ::isOffline,
            contentResolver,
        )
    }

    private inline fun <reified T> service(): T =
        ApiClient(
                baseUrl = BuildConfig.GOHO_SERVER_URL,
                okHttpClientBuilder = OkHttpClient.Builder().callTimeout(60, TimeUnit.SECONDS),
                converterFactories = apiConverterFactories,
            )
            .createService(T::class.java)

    private val scannerLauncher =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            val kind = scannerKind
            scannerKind = null
            if (result.resultCode == RESULT_OK && kind != null) {
                val imageUri =
                    GmsDocumentScanningResult.fromActivityResultIntent(result.data)
                        ?.pages
                        ?.firstOrNull()
                        ?.imageUri
                if (imageUri != null) {
                    capture = Capture(kind, imageUri)
                    uploadStatus = UploadStatus.Ready
                }
            }
        }

    /** The system photo picker, which needs no storage permission; cancelling changes nothing. */
    private val photoPicker =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            val recipeId = photoPickerRecipeId
            photoPickerRecipeId = null
            if (uri != null && recipeId != null) recipes.addPhoto(recipeId, uri)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        scannerKind = savedInstanceState?.getString(SCANNER_KIND_KEY)?.let(ScanKind::valueOf)
        photoPickerRecipeId = savedInstanceState?.getString(PHOTO_PICKER_RECIPE_KEY)
        // Every launch lands on Home; only a recreated activity returns to its section.
        section =
            savedInstanceState?.getString(SECTION_KEY)?.let { saved ->
                Section.entries.find { it.name == saved }
            } ?: Section.Home
        setContent {
            val backStack = rememberNavBackStack(SectionRoute)
            GohoTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    val captured = capture
                    if (captured == null) {
                        NavDisplay(
                            backStack = backStack,
                            onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
                            transitionSpec = {
                                slideInHorizontally(initialOffsetX = { it }) togetherWith
                                    slideOutHorizontally(targetOffsetX = { -it })
                            },
                            popTransitionSpec = {
                                slideInHorizontally(initialOffsetX = { -it }) togetherWith
                                    slideOutHorizontally(targetOffsetX = { it })
                            },
                            predictivePopTransitionSpec = {
                                slideInHorizontally(initialOffsetX = { -it }) togetherWith
                                    slideOutHorizontally(targetOffsetX = { it })
                            },
                            entryProvider = { route ->
                                when (route) {
                                    SectionRoute ->
                                        NavEntry(route) {
                                            val receiptState = visibleReceiptState
                                            val bookState = books.visibleState
                                            val recipeState = recipes.visibleState
                                            val receiptSearch =
                                                rememberSectionSearch(
                                                    R.string.receipts_search,
                                                    R.string.receipts_search_placeholder,
                                                    R.string.receipts_search_empty_title,
                                                    R.string.receipts_search_empty_body,
                                                )
                                            val bookSearch =
                                                rememberSectionSearch(
                                                    R.string.books_search,
                                                    R.string.books_search_placeholder,
                                                    R.string.books_search_empty_title,
                                                    R.string.books_search_empty_body,
                                                )
                                            val recipeSearch =
                                                rememberSectionSearch(
                                                    R.string.recipes_search,
                                                    R.string.recipes_search_placeholder,
                                                    R.string.recipes_search_empty_title,
                                                    R.string.recipes_search_empty_body,
                                                )
                                            BookOverlayHost(
                                                covers = books.covers,
                                                loadFullCover = books::loadFullCover,
                                                deleteBook = { books.delete(it.id) },
                                                current = books::current,
                                                onAddAuthor = ::openAuthorForm,
                                                onActionsHeight = { overlayActionsHeight = it },
                                            ) { openBook, actionAlpha ->
                                                SectionScreen(
                                                    section = section,
                                                    onSectionChange = ::selectSection,
                                                    isOpeningScanner = isOpeningScanner,
                                                    onAddRecipe = { addRecipeOpen = true },
                                                    onScanBook = { openScanner(ScanKind.Book) },
                                                    onScanReceipt = {
                                                        openScanner(ScanKind.Receipt)
                                                    },
                                                    titleCount =
                                                        when (section) {
                                                            // Saved receipts only, without scans.
                                                            Section.Receipts ->
                                                                receiptState.receipts.size.takeIf {
                                                                    receiptState.hasLoaded &&
                                                                        !receiptState.error
                                                                }
                                                            Section.Books ->
                                                                bookState.books.size.takeIf {
                                                                    bookState.hasLoaded &&
                                                                        !bookState.error
                                                                }
                                                            // Saved recipes only, without
                                                            // imports or links being sent.
                                                            Section.Recipes ->
                                                                recipeState.recipes.size.takeIf {
                                                                    recipeState.hasLoaded &&
                                                                        !recipeState.error
                                                                }
                                                            else -> null
                                                        },
                                                    addAlpha = actionAlpha,
                                                    search =
                                                        when (section) {
                                                            Section.Receipts -> receiptSearch
                                                            Section.Books -> bookSearch
                                                            Section.Recipes -> recipeSearch
                                                            else -> null
                                                        },
                                                    canSearch =
                                                        when (section) {
                                                            Section.Receipts ->
                                                                receiptState.hasLoaded &&
                                                                    receiptState.receipts
                                                                        .isNotEmpty()
                                                            Section.Books ->
                                                                bookState.hasLoaded &&
                                                                    bookState.books.isNotEmpty()
                                                            Section.Recipes ->
                                                                recipeState.hasLoaded &&
                                                                    recipeState.recipes.isNotEmpty()
                                                            else -> false
                                                        },
                                                ) { menuOpen ->
                                                    when (section) {
                                                        Section.Home -> HomeOverview()
                                                        Section.Receipts ->
                                                            ReceiptOverview(
                                                                state = receiptState,
                                                                menuOpen = menuOpen,
                                                                uploadToReveal =
                                                                    receiptUploadToReveal,
                                                                onUploadRevealed = {
                                                                    receiptUploadToReveal = null
                                                                },
                                                                deleteReceipt = ::deleteReceipt,
                                                                thumbnails = receiptThumbnails,
                                                                search = receiptSearch,
                                                                onRetryClick = { refreshHistory() },
                                                                onRefresh = {
                                                                    refreshHistory(
                                                                        userInitiated = true,
                                                                    )
                                                                },
                                                                onReceiptClick = {
                                                                    backStack.add(
                                                                        ReceiptDetailRoute(it),
                                                                    )
                                                                },
                                                            )
                                                        Section.Books ->
                                                            BookOverview(
                                                                state = bookState,
                                                                menuOpen = menuOpen,
                                                                covers = books.covers,
                                                                onRetryClick = { books.refresh() },
                                                                onRefresh = {
                                                                    books.refresh(
                                                                        userInitiated = true,
                                                                    )
                                                                },
                                                                onBookClick = openBook,
                                                                deleteEntry = books::delete,
                                                                addAuthor = { id, author ->
                                                                    books.addAuthor(id, author)
                                                                },
                                                                search = bookSearch,
                                                                uploadToReveal = bookUploadToReveal,
                                                                onUploadRevealed = {
                                                                    bookUploadToReveal = null
                                                                },
                                                            )
                                                        Section.Recipes ->
                                                            RecipeOverview(
                                                                state = recipeState,
                                                                adding = recipes.adding,
                                                                menuOpen = menuOpen,
                                                                thumbnails = recipes.thumbnails,
                                                                onRetryClick = {
                                                                    recipes.refresh()
                                                                },
                                                                onRefresh = {
                                                                    recipes.refresh(
                                                                        userInitiated = true,
                                                                    )
                                                                },
                                                                onRecipeClick = {
                                                                    backStack.add(
                                                                        RecipeDetailRoute(it),
                                                                    )
                                                                },
                                                                deleteEntry = recipes::delete,
                                                                shareRecipe = ::shareRecipe,
                                                                copyRecipe = {
                                                                    copyRecipe(it, null)
                                                                },
                                                                search = recipeSearch,
                                                                reveal = revealRecipes,
                                                                onRevealed = {
                                                                    revealRecipes = false
                                                                },
                                                            )
                                                    }
                                                }
                                            }
                                        }
                                    is ReceiptDetailRoute ->
                                        NavEntry(route) {
                                            ReceiptDetailScreen(
                                                hasUpload =
                                                    if (
                                                        overviewState.hasLoaded &&
                                                            !overviewState.error
                                                    )
                                                        overviewState.uploads.any {
                                                            it.receiptId == route.receiptId
                                                        }
                                                    else null,
                                                receiptId = route.receiptId,
                                                loadReceipt = ::loadReceipt,
                                                loadReceiptImage = ::loadReceiptImage,
                                                onBack = { backStack.removeLastOrNull() },
                                                deleteReceipt = ::deleteReceipt,
                                            )
                                        }
                                    is RecipeDetailRoute ->
                                        NavEntry(route) {
                                            RecipeDetailScreen(
                                                recipeId = route.recipeId,
                                                loadRecipe = recipes::load,
                                                loadRecipeImage = recipes::loadImage,
                                                thumbnails = recipes.thumbnails,
                                                addingPhoto =
                                                    route.recipeId in recipes.photoUploads,
                                                photoPreview = recipes.photoUploads[route.recipeId],
                                                photoAdded = route.recipeId in recipes.photosAdded,
                                                onAddPhoto = { pickRecipePhoto(route.recipeId) },
                                                deleteRecipe = { recipes.deleteRecipe(it) },
                                                shareRecipe = ::shareRecipe,
                                                copyRecipe = { copyRecipe(it.id, it) },
                                                onBack = { backStack.removeLastOrNull() },
                                                // Leave once, even if Back already left.
                                                onDeleted = {
                                                    if (backStack.lastOrNull() == route)
                                                        backStack.removeLastOrNull()
                                                },
                                                onOpenSource = ::openRecipePage,
                                                // A recipe gone since it was listed leaves the
                                                // list.
                                                onMissing = { recipes.refresh() },
                                            )
                                        }
                                    else -> error("Unknown route: $route")
                                }
                            },
                        )
                    } else {
                        ScanPreviewScreen(
                            kind = captured.kind,
                            scannedImageUri = captured.imageUri,
                            uploadStatus = uploadStatus,
                            onUploadClick = ::upload,
                            onCancelClick = {
                                if (uploadStatus != UploadStatus.Uploading) {
                                    capture = null
                                    uploadStatus = UploadStatus.Ready
                                }
                            },
                        )
                    }
                    authorRequest?.let { request -> key(request) { AuthorSheet(request) } }
                    if (addRecipeOpen)
                        AddRecipeSheet(onAdd = ::addRecipe, onDismiss = { addRecipeOpen = false })
                    FeedbackSnackbar(
                        feedback,
                        onAction = ::onFeedbackAction,
                        modifier =
                            Modifier.fillMaxSize()
                                .navigationBarsPadding()
                                .imePadding()
                                .padding(
                                    bottom =
                                        if (
                                            captured == null &&
                                                backStack.lastOrNull() == SectionRoute
                                        )
                                            maxOf(
                                                GohoSpacing.navBarBottom + GohoSpacing.addButton,
                                                overlayActionsHeight,
                                            ) + GohoSpacing.contentGap
                                        else GohoSpacing.screenMargin,
                                )
                                .wrapContentSize(Alignment.BottomCenter),
                    )
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(SCANNER_KIND_KEY, scannerKind?.name)
        outState.putString(PHOTO_PICKER_RECIPE_KEY, photoPickerRecipeId)
        outState.putString(SECTION_KEY, section.name)
    }

    override fun onStart() {
        super.onStart()
        refreshHistory()
        books.refresh()
        recipes.refresh()
        pollingJob = lifecycleScope.launch {
            launch { books.pollPendingUploads() }
            launch { recipes.pollPendingUploads() }
            snapshotFlow {
                overviewState.uploads.any {
                    it.status == ReceiptUploadStatus.queued ||
                        it.status == ReceiptUploadStatus.processing
                }
            }
                .collectLatest { hasPendingUploads ->
                    if (hasPendingUploads) {
                        while (true) {
                            delay(5_000)
                            if (!overviewState.loading) refreshHistory()
                        }
                    }
                }
        }
    }

    override fun onStop() {
        pollingJob?.cancel()
        pollingJob = null
        super.onStop()
    }

    /** The options sheet opened straight at the Add author form, keeping [AuthorRequest.draft]. */
    @Composable
    private fun AuthorSheet(request: AuthorRequest) {
        val clock by rememberClock()
        val bookId = request.book.id
        BookOptions(
            entry = BookListEntry.Saved(request.book),
            now = clock,
            zone = ZoneId.systemDefault(),
            locale = LocalConfiguration.current.locales[0],
            covers = books.covers,
            onDelete = { books.delete(bookId) },
            onDismiss = { authorRequest = null },
            onAddAuthor = { books.addAuthor(bookId, it) },
            openAuthorForm = true,
            authorDraft = request.draft,
        )
    }

    /** Opens the Add author form for the live book, if it can still take an author. */
    private fun openAuthorForm(book: Book) {
        books.authorless(book.id)?.let { authorRequest = AuthorRequest(it, "") }
    }

    /**
     * Edit reopens the form with the rejected author, and Try again resends it, but only for a book
     * still listed without an author and not being deleted. A recipe link's Try again sends it
     * again as a new import.
     */
    private fun onFeedbackAction(message: FeedbackMessage) {
        when (message) {
            is FeedbackMessage.AuthorConflict ->
                books.authorless(message.bookId)?.let {
                    authorRequest = AuthorRequest(it, message.author)
                }
            is FeedbackMessage.AuthorFailed ->
                books.addAuthor(message.bookId, message.author, retry = true)
            is FeedbackMessage.RecipeImportFailed -> addRecipe(message.url)
            is FeedbackMessage.DeletionFailed,
            is FeedbackMessage.RecipePhotoFailed,
            is FeedbackMessage.RecipeCopyFailed,
            is FeedbackMessage.RecipeShareFailed -> Unit
        }
    }

    /**
     * Sends a checked recipe link, then shows the top of Recipes, where the link is already
     * reading, without waiting for the server.
     */
    private fun addRecipe(url: String) {
        recipes.add(url)
        selectSection(Section.Recipes)
        revealRecipes = true
    }

    /**
     * Only a device without a usable network counts as offline, not a server that didn't answer.
     */
    private fun isOffline(): Boolean {
        val connectivity = getSystemService(ConnectivityManager::class.java)
        return connectivity
            ?.getNetworkCapabilities(connectivity.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) != true
    }

    /** Opens a recipe's http or https source page in the browser; other addresses are ignored. */
    private fun openRecipePage(url: String) {
        val page = recipePageUrl(url) ?: return
        try {
            startActivity(
                Intent(Intent.ACTION_VIEW, page.toUri()).addCategory(Intent.CATEGORY_BROWSABLE),
            )
        } catch (error: ActivityNotFoundException) {
            Log.w("GohoRecipes", "No app can open the recipe page", error)
        }
    }

    /**
     * Copy recipe: puts one saved recipe on the clipboard as plain text ([recipePlainText]), for
     * the system's own copied confirmation. Details passes its [loaded] recipe; the list's summary
     * has no ingredients or steps, so it's fetched once through [RecipeListController.load]. It
     * runs in the options sheet's scope, so a sheet closed while it loads cancels it. The clipboard
     * is only written while the sheet's request is still wanted, the app is in the foreground and
     * the recipe isn't being deleted (otherwise it ends quietly, as a cancellation, not a failure),
     * so leaving the app never copies later; a recipe that's gone, a failed load or a refused write
     * leaves it as it was and shows the shared snackbar, and a gone recipe also refreshes the list.
     * Neither the recipe's text nor the clipboard is read back or logged.
     */
    private suspend fun copyRecipe(recipeId: String, loaded: Recipe?) {
        val recipe =
            loaded
                ?: when (val load = recipes.load(recipeId)) {
                    is RecipeLoad.Loaded -> load.recipe
                    RecipeLoad.Missing -> {
                        recipes.refresh()
                        feedback.send(FeedbackMessage.RecipeCopyFailed(RecipeActionProblem.Missing))
                        return
                    }
                    RecipeLoad.Failed -> {
                        feedback.send(
                            FeedbackMessage.RecipeCopyFailed(
                                if (isOffline()) RecipeActionProblem.Offline
                                else RecipeActionProblem.Failed,
                            ),
                        )
                        return
                    }
                }
        currentCoroutineContext().ensureActive()
        if (
            !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) ||
                deletions.contains(DeletionKey(DeletionKind.Recipe, recipeId))
        )
            return
        try {
            val clip =
                ClipData.newPlainText(
                    getString(R.string.recipe_copy_clip_label),
                    recipePlainText(recipe, resources),
                )
            getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            // The error only, never the recipe's text.
            Log.w("GohoRecipes", "Recipe couldn't be copied: ${error.javaClass.simpleName}")
            feedback.send(FeedbackMessage.RecipeCopyFailed(RecipeActionProblem.Failed))
        }
    }

    /**
     * Share recipe: downloads one saved recipe's PDF ([RecipeListController.loadPdf]) and opens
     * Android's share sheet with it, through this app's [FileProvider] and a one-off read grant.
     * Details and the list both download it, so it always needs the network. It runs in the options
     * sheet's scope, so a sheet closed while it downloads cancels it. The share sheet only opens
     * while that request is still wanted, the app is in the foreground and the recipe isn't being
     * deleted (otherwise it ends quietly), so leaving the app never shares later; a recipe that's
     * gone, a failed download or a share sheet that can't open shows the shared snackbar, and a
     * gone recipe also refreshes the list. Nothing from the recipe is logged.
     */
    private suspend fun shareRecipe(recipeId: String, title: String) {
        val file =
            when (val load = recipes.loadPdf(recipeId, title)) {
                is RecipePdfLoad.Loaded -> load.file
                RecipePdfLoad.Missing -> {
                    recipes.refresh()
                    feedback.send(FeedbackMessage.RecipeShareFailed(RecipeActionProblem.Missing))
                    return
                }
                RecipePdfLoad.Failed -> {
                    feedback.send(
                        FeedbackMessage.RecipeShareFailed(
                            if (isOffline()) RecipeActionProblem.Offline
                            else RecipeActionProblem.Failed,
                        ),
                    )
                    return
                }
            }
        currentCoroutineContext().ensureActive()
        if (
            !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) ||
                deletions.contains(DeletionKey(DeletionKind.Recipe, recipeId))
        )
            return
        try {
            val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
            val send =
                Intent(Intent.ACTION_SEND)
                    .setType("application/pdf")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .putExtra(Intent.EXTRA_SUBJECT, title)
                    .putExtra(Intent.EXTRA_TITLE, title)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            // Lets the chooser itself read the file for its preview.
            send.clipData = ClipData.newRawUri(null, uri)
            startActivity(Intent.createChooser(send, null))
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            // The error only, never the recipe's title.
            Log.w("GohoRecipes", "Recipe couldn't be shared: ${error.javaClass.simpleName}")
            feedback.send(FeedbackMessage.RecipeShareFailed(RecipeActionProblem.Failed))
        }
    }

    /** Opens the photo picker for one recipe at a time; its result goes to that recipe only. */
    private fun pickRecipePhoto(recipeId: String) {
        if (photoPickerRecipeId != null) return
        photoPickerRecipeId = recipeId
        photoPicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    private fun selectSection(next: Section) {
        section = next
    }

    private suspend fun loadReceipt(receiptId: String): Receipt? =
        try {
            val response = receiptsApi.receiptsGet(receiptId)
            if (response.isSuccessful) response.body()?.data else null
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            Log.w("GohoReceipts", "Receipt detail failed to load", error)
            null
        }

    private suspend fun loadReceiptImage(receiptId: String): ByteArray? =
        try {
            val response = receiptsApi.receiptsGetImage(receiptId)
            when {
                response.isSuccessful ->
                    withContext(Dispatchers.IO) { response.body()?.use { it.bytes() } }
                response.isNotFound(ReceiptImageNotFound.serializer()) -> null
                else -> {
                    Log.w("GohoReceipts", "Receipt image request failed: ${response.code()}")
                    null
                }
            }
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            Log.w("GohoReceipts", "Receipt image failed to load", error)
            null
        }

    /** Pending IDs are removed only from presentation, including counts and related scan rows. */
    private val visibleReceiptState: ReceiptOverviewState
        get() =
            overviewState.copy(
                receipts =
                    overviewState.receipts.filterNot {
                        deletions.contains(DeletionKey(DeletionKind.Receipt, it.id))
                    },
                uploads =
                    overviewState.uploads.filterNot {
                        deletions.contains(
                            DeletionKey(DeletionKind.ReceiptUpload, it.id.toString()),
                        ) ||
                            (it.receiptId?.let { id ->
                                deletions.contains(DeletionKey(DeletionKind.Receipt, id))
                            } == true)
                    },
            )

    /** Accepts confirmation immediately; network work belongs to the activity, not the sheet. */
    private suspend fun deleteReceipt(entry: ReceiptListEntry): Boolean {
        if (entry.status == ReceiptListStatus.Processing) return false
        val key =
            when {
                entry.receiptId != null -> DeletionKey(DeletionKind.Receipt, entry.receiptId)
                entry.status == ReceiptListStatus.NotProcessed && entry.uploadId != null ->
                    DeletionKey(DeletionKind.ReceiptUpload, entry.uploadId.toString())
                else -> return false
            }
        return deletions.start(key) {
            val absent =
                if (key.kind == DeletionKind.Receipt)
                    deleteAndConfirm(
                        delete = { receiptsApi.receiptsDelete(key.id) },
                        lookup = { receiptsApi.receiptsGet(key.id) },
                        notFound = ReceiptNotFound.serializer(),
                    )
                else {
                    val uploadId = UUID.fromString(key.id)
                    deleteAndConfirm(
                        delete = { receiptUploadsApi.receiptUploadsDelete(uploadId) },
                        lookup = { receiptUploadsApi.receiptUploadsGet(uploadId) },
                        notFound = ReceiptUploadNotFound.serializer(),
                    )
                }
            if (absent) {
                historyRevision++
                overviewState =
                    overviewState.copy(
                        receipts = overviewState.receipts.filterNot { it.id == entry.receiptId },
                        uploads =
                            overviewState.uploads.filterNot {
                                it.id == entry.uploadId ||
                                    (entry.receiptId != null && it.receiptId == entry.receiptId)
                            },
                    )
            } else refreshHistory()
            absent
        }
    }

    private fun refreshHistory(userInitiated: Boolean = false) {
        if (overviewState.loading) {
            if (userInitiated) {
                // Join the in-flight request instead of scheduling a duplicate pull refresh.
                overviewState = overviewState.copy(refreshing = true, refreshError = false)
            } else refreshAfterCurrent = true
            return
        }

        val revision = historyRevision
        overviewState =
            overviewState.copy(loading = true, refreshing = userInitiated, refreshError = false)
        lifecycleScope.launch {
            try {
                val uploadsResponse = receiptUploadsApi.receiptUploadsList()
                val receiptsResponse = receiptsApi.receiptsList()
                val uploads = uploadsResponse.body()?.data
                val receipts = receiptsResponse.body()?.data
                if (revision != historyRevision) {
                    // A refresh started before a deletion must not bring the removed row back.
                    overviewState = overviewState.copy(loading = false)
                    refreshAfterCurrent = true
                    return@launch
                }
                overviewState =
                    if (
                        uploadsResponse.isSuccessful &&
                            receiptsResponse.isSuccessful &&
                            uploads != null &&
                            receipts != null
                    ) {
                        ReceiptOverviewState(
                            uploads = uploads,
                            receipts = receipts,
                            hasLoaded = true,
                        )
                    } else {
                        overviewState.copy(
                            loading = false,
                            refreshing = false,
                            error = !overviewState.hasLoaded,
                            refreshError = overviewState.hasLoaded,
                        )
                    }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                Log.w("GohoReceipts", "Receipt listing failed", error)
                overviewState =
                    overviewState.copy(
                        loading = false,
                        refreshing = false,
                        error = !overviewState.hasLoaded,
                        refreshError = overviewState.hasLoaded,
                    )
            } finally {
                if (refreshAfterCurrent) {
                    refreshAfterCurrent = false
                    refreshHistory(userInitiated = overviewState.refreshing)
                }
            }
        }
    }

    private fun openScanner(kind: ScanKind) {
        if (isOpeningScanner || uploadStatus == UploadStatus.Uploading) return

        isOpeningScanner = true
        val options =
            GmsDocumentScannerOptions.Builder()
                .setGalleryImportAllowed(true)
                .setPageLimit(1)
                .setResultFormats(RESULT_FORMAT_JPEG)
                .setScannerMode(SCANNER_MODE_FULL)
                .build()

        GmsDocumentScanning.getClient(options)
            .getStartScanIntent(this)
            .addOnSuccessListener { intentSender ->
                isOpeningScanner = false
                scannerKind = kind
                scannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            }
            .addOnFailureListener { error ->
                isOpeningScanner = false
                Log.e("GohoScanner", "Could not open document scanner", error)
            }
    }

    private fun upload() {
        val captured = capture ?: return
        if (
            isOpeningScanner ||
                uploadStatus == UploadStatus.Uploading ||
                uploadStatus == UploadStatus.Submitted
        )
            return

        uploadStatus = UploadStatus.Uploading
        lifecycleScope.launch {
            val accepted =
                when (captured.kind) {
                    ScanKind.Receipt -> uploadReceipt(captured.imageUri)
                    ScanKind.Book -> uploadBook(captured.imageUri)
                }
            uploadStatus =
                if (accepted) {
                    capture = null
                    UploadStatus.Submitted
                } else UploadStatus.Failed
        }
    }

    private suspend fun uploadReceipt(imageUri: Uri): Boolean =
        try {
            val response = receiptUploadsApi.receiptUploadsCreate(jpegPart(imageUri, "receipt.jpg"))
            val upload = response.body()?.data
            if (
                response.code() == 202 &&
                    upload != null &&
                    upload.status != ReceiptUploadStatus.failed
            ) {
                receiptUploadToReveal = upload.id.toString()
                selectSection(Section.Receipts)
                refreshHistory()
                true
            } else false
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            Log.w("GohoUpload", "Receipt upload failed", error)
            false
        }

    /** Books lists an accepted scan right away, then reveals it at the top of the Books list. */
    private suspend fun uploadBook(imageUri: Uri): Boolean {
        val uploadId = books.upload(jpegPart(imageUri, "book.jpg")) ?: return false
        bookUploadToReveal = uploadId
        selectSection(Section.Books)
        return true
    }

    /** Streams the scanned JPEG as the single multipart file part both upload endpoints expect. */
    private fun jpegPart(imageUri: Uri, fileName: String): MultipartBody.Part =
        contentResolver.filePart(imageUri, fileName, "image/jpeg")

    private companion object {
        const val SECTION_KEY = "section"
        const val SCANNER_KIND_KEY = "scannerKind"
        const val PHOTO_PICKER_RECIPE_KEY = "photoPickerRecipeId"
    }
}
