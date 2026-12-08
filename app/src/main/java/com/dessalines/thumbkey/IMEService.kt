package com.dessalines.thumbkey

import android.inputmethodservice.InputMethodService
import android.inputmethodservice.InputMethodService.Insets
import android.view.KeyEvent
import android.view.Window
import android.view.inputmethod.CursorAnchorInfo
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethod
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.IntRect
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryOwner
import com.dessalines.thumbkey.db.DEFAULT_CLIPBOARD_HISTORY_ENABLED
import com.dessalines.thumbkey.db.DEFAULT_POSITION
import com.dessalines.thumbkey.db.DEFAULT_SHOW_ON_SCREEN_KEYBOARD
import com.dessalines.thumbkey.db.DEFAULT_SWITCH_IME_MODE
import com.dessalines.thumbkey.db.DEFAULT_USE_PRIVATE_CLIPBOARD
import com.dessalines.thumbkey.summera.SummeraDictation
import com.dessalines.thumbkey.ui.components.keyboard.KeyboardSearchState
import com.dessalines.thumbkey.ui.components.keyboard.SketchState
import com.dessalines.thumbkey.utils.AbbreviationManager
import com.dessalines.thumbkey.utils.EMPTY_SUGGESTION_CONTEXT
import com.dessalines.thumbkey.utils.ImeSwitchMode
import com.dessalines.thumbkey.utils.KeyboardDefinition
import com.dessalines.thumbkey.utils.KeyboardPosition
import com.dessalines.thumbkey.utils.ThumbKeyClipboardManager
import com.dessalines.thumbkey.utils.learnTypedWord
import com.dessalines.thumbkey.utils.toBool
import com.dessalines.thumbkey.utils.suggestionContext as extractSuggestionContext

class IMEService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {
    private val serviceLifecycle by lazy { ImeServiceLifecycle(this) }
    private val searchBackHandler = SearchBackHandler(this)

    var currentKeyboardDefinition: KeyboardDefinition? = null

    // While set, the keys type into this field of the keyboard's own, like sketch mode's
    // search, instead of the app's
    private var inputRedirect: InputConnection? = null

    fun setInputRedirect(connection: InputConnection?) {
        inputRedirect = connection
    }

    val isInputRedirected: Boolean get() = inputRedirect != null

    // The framework's connection is null while no text field is bound, and the framework itself
    // calls this. Kotlin would check a platform value returned as non-null and throw, so pass it
    // through unchecked, as the Java method does. Nullable would break every caller.
    override fun getCurrentInputConnection(): InputConnection = inputRedirect ?: unchecked(super.getCurrentInputConnection())

    /** The app's text field, even while the keys type into the keyboard's own field. */
    val appInputConnection: InputConnection get() = super.getCurrentInputConnection()

    var backFromSearch: (() -> Unit)?
        get() = searchBackHandler.backFromSearch
        set(value) {
            searchBackHandler.backFromSearch = value
        }

    fun setBackLeavesSearch(searchOpen: Boolean) = searchBackHandler.setBackLeavesSearch(searchOpen)

    override fun onKeyDown(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean =
        searchBackHandler.onKeyDown(keyCode)
            ?: super.onKeyDown(
                keyCode,
                event,
            )

    override fun onKeyUp(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean =
        searchBackHandler.onKeyUp(
            keyCode,
            event,
        )
            ?: super.onKeyUp(
                keyCode,
                event,
            )

    var suggestionContext by mutableStateOf(EMPTY_SUGGESTION_CONTEXT)
        private set
    var acceptBestSuggestion: (() -> Unit)? = null
    private val cursorAnchorTracker = CursorAnchorTracker()

    // Sketch mode's drawing, kept while the keyboard is closed and opened again
    val searchState = KeyboardSearchState()
    val sketchState = SketchState()
    private var clipboardManager: ThumbKeyClipboardManager? = null
    private val floatingImeWindow = FloatingImeWindow(this) { isFullscreenMode }
    private val watchTextEditor = WatchTextEditor(this)

    private fun isFloatingPosition(position: Int?): Boolean = (position ?: DEFAULT_POSITION) == KeyboardPosition.Floating.ordinal

    fun onFloatingBounds(bounds: IntRect) = floatingImeWindow.onFloatingBounds(bounds)

    fun onNavBarBottomInsetChanged(bottomPx: Int) = floatingImeWindow.onNavBarBottomInsetChanged(bottomPx)

    /**
     * This is called every time the keyboard is brought up.
     * You can't use onCreate, because that can't pick up new numeric inputs
     */
    override fun onStartInput(
        attribute: EditorInfo?,
        restarting: Boolean,
    ) {
        super.onStartInput(attribute, restarting)
        // A new text field must not count old keystrokes.
        AbbreviationManager.getInstance(this).clearBuffer()
        setInputRedirect(null)
        searchState.target = null
        suggestionContext = extractSuggestionContext(appInputConnection.getTextBeforeCursor(128, 0)?.toString().orEmpty())
        // A new keyboard opens on the letters: close sketch mode's search and lists, but keep
        // its drawing
        sketchState.searching = false
        sketchState.list = null
        floatingImeWindow.setFloatingMode(
            isFloatingPosition(
                (application as ThumbkeyApplication)
                    .appSettingsRepository.appSettings.value
                    ?.position,
            ),
        )
        val view = this.setupComposeKeyboardView()
        this.setInputView(view)
        window?.window?.let { floatingImeWindow.applyWindowLayout(it) }
    }

    // Lifecycle Methods
    override val lifecycle get() = serviceLifecycle.lifecycle

    override fun onCreate() {
        super.onCreate()
        serviceLifecycle.onCreate()
        // Initialize clipboard manager
        val app = application as ThumbkeyApplication
        floatingImeWindow.setFloatingMode(
            isFloatingPosition(
                app.appSettingsRepository.appSettings.value
                    ?.position,
            ),
        )
        app.appSettingsRepository.appSettings.observe(this) { settings ->
            if (floatingImeWindow.setFloatingMode(isFloatingPosition(settings?.position))) {
                window?.window?.let { floatingImeWindow.applyWindowLayout(it) }
                updateFullscreenMode()
                window?.window?.decorView?.let { decorView ->
                    decorView.requestApplyInsets()
                    decorView.requestLayout()
                }
            }
        }
        clipboardManager = ThumbKeyClipboardManager(this, app.clipboardRepository)
        clipboardManager?.startListening()
        clipboardManager?.clearExpired()
    }

    override fun onDestroy() {
        clipboardManager?.stopListening()
        clipboardManager = null
        super.onDestroy()
        serviceLifecycle.onDestroy()
    }

    override fun onConfigureWindow(
        win: Window,
        isFullscreen: Boolean,
        isCandidatesOnly: Boolean,
    ) {
        super.onConfigureWindow(win, isFullscreen, isCandidatesOnly)
        floatingImeWindow.applyWindowLayout(win, isFullscreen, isCandidatesOnly)
    }

    override fun onEvaluateFullscreenMode(): Boolean =
        floatingImeWindow.shouldEvaluateFullscreenMode(watchTextEditor.evaluateFullscreenMode(super.onEvaluateFullscreenMode()))

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        floatingImeWindow.computeInsets(outInsets)
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        floatingImeWindow.onConfigurationChanged()
    }

    // Cursor update Methods
    override fun onUpdateCursorAnchorInfo(cursorAnchorInfo: CursorAnchorInfo) {
        super.onUpdateCursorAnchorInfo(cursorAnchorInfo)

        suggestionContext = cursorAnchorTracker.update(this, cursorAnchorInfo)
    }

    override fun onEvaluateInputViewShown(): Boolean {
        val settingsRepo = (application as ThumbkeyApplication).appSettingsRepository
        val settings = settingsRepo.appSettings.getValue()
        val showOnScreenKeyboard =
            (settings?.showOnScreenKeyboard ?: DEFAULT_SHOW_ON_SCREEN_KEYBOARD).toBool()

        // Always call super implementation because Android docs says:
        // "If you override this method you must call through to the superclass implementation."
        // https://developer.android.com/reference/android/inputmethodservice/InputMethodService#onEvaluateInputViewShown()
        return super.onEvaluateInputViewShown() ||
            showOnScreenKeyboard
    }

    // The framework only opens a fullscreen keyboard when the user asks for it. On a watch every
    // request to open counts as the user's, which also lifts the rule against opening by itself
    // while a hardware keyboard is connected. Phones keep both rules. Since API 36 every request
    // already counts as the user's and SHOW_EXPLICIT is deprecated since API 37, but older versions
    // check it.
    @Suppress("DEPRECATION")
    override fun onShowInputRequested(
        flags: Int,
        configChange: Boolean,
    ): Boolean = super.onShowInputRequested(if (watchTextEditor.isWatch) flags or InputMethod.SHOW_EXPLICIT else flags, configChange)

    override fun onStartInputView(
        editorInfo: EditorInfo?,
        restarting: Boolean,
    ) {
        super.onStartInputView(editorInfo, restarting)
        // The framework only checks for fullscreen mode when the keyboard opens, not when it moves
        // to another text field
        if (watchTextEditor.isWatch) updateFullscreenMode()
    }

    override fun onUpdateExtractingVisibility(ei: EditorInfo) {
        if (watchTextEditor.updateExtractingVisibility(ei)) return
        super.onUpdateExtractingVisibility(ei)
    }

    fun didCursorMove(): Boolean = cursorAnchorTracker.cursorMoved

    // Leave out the action button next to the typed text on a round screen, where it takes width
    // the text needs, unless the keyboard's return key can't do the same. Android still shows it
    // when the app gives the action its own label.
    override fun onUpdateExtractingViews(ei: EditorInfo) {
        watchTextEditor.updateExtractingViews(ei, resources.configuration.isScreenRound)
        super.onUpdateExtractingViews(ei)
    }

    fun ignoreNextCursorMove() {
        // This gets reset on the next call to `onUpdateCursorAnchorInfo`
        cursorAnchorTracker.ignoreNextCursorMove()
    }

    override fun onWindowHidden() {
        // Never keep the microphone open behind a hidden keyboard; a running transcription finishes
        // into the transcript history
        SummeraDictation.onKeyboardHidden(this)
        super.onWindowHidden()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        // Must run before super, which commits any composing text as it stands.
        // Running after it would let the processor write its pending text a second time.
        currentKeyboardDefinition?.settings?.textProcessor?.handleFinishInput(this)
        // Apps that hide the keyboard from their own button never send space or enter, so learn
        // the last typed word here. Clearing prevents a later space from counting it twice.
        val connection: InputConnection? = unchecked(super.getCurrentInputConnection())
        learnTypedWord(this, connection?.getTextBeforeCursor(1000, 0)?.toString().orEmpty())
        AbbreviationManager.getInstance(this).clearBuffer()
        super.onFinishInputView(finishingInput)
        setInputRedirect(null)
        searchState.target = null
    }

    // ViewModelStore and SaveStateRegistry Methods
    override val viewModelStore: ViewModelStore get() = serviceLifecycle.viewModelStore
    override val savedStateRegistry: SavedStateRegistry get() = serviceLifecycle.savedStateRegistry

    fun clipboardUsePrivate(): Boolean {
        val settingsRepo = (application as ThumbkeyApplication).appSettingsRepository
        val settings = settingsRepo.appSettings.getValue()
        val clipboardHistoryEnabled = (settings?.clipboardHistoryEnabled ?: DEFAULT_CLIPBOARD_HISTORY_ENABLED).toBool()
        val usePrivateClipboard = (settings?.usePrivateClipboard ?: DEFAULT_USE_PRIVATE_CLIPBOARD).toBool()
        return clipboardHistoryEnabled && usePrivateClipboard
    }

    fun switchImeMode(): ImeSwitchMode {
        val settingsRepo = (application as ThumbkeyApplication).appSettingsRepository
        val settings = settingsRepo.appSettings.getValue()
        return ImeSwitchMode.entries[settings?.switchImeMode ?: DEFAULT_SWITCH_IME_MODE]
    }

    fun clipboardAddPrivateClip(text: String): Unit? = clipboardManager?.addPrivateClip(text)

    fun clipboardWasLastCopyDoneViaSystem(): Boolean = clipboardManager?.wasLastCopyOperationDoneViaSystem() ?: true

    fun clipboardGetLastClip(): String? = clipboardManager?.getLastClip()
}
