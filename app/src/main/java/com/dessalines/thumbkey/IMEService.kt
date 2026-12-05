package com.dessalines.thumbkey

import android.inputmethodservice.InputMethodService
import android.inputmethodservice.InputMethodService.Insets
import android.os.Build
import android.view.KeyEvent
import android.view.Window
import android.view.inputmethod.CursorAnchorInfo
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.IntRect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import com.dessalines.thumbkey.db.DEFAULT_CLIPBOARD_HISTORY_ENABLED
import com.dessalines.thumbkey.db.DEFAULT_DISABLE_FULLSCREEN_EDITOR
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

    var backFromSearch: (() -> Unit)? = null
    private var backLeavesSearch = false
    private val searchBackCallback by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) OnBackInvokedCallback { backFromSearch?.invoke() } else null
    }

    fun setBackLeavesSearch(searchOpen: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val dispatcher = window?.window?.onBackInvokedDispatcher ?: return
        val callback = searchBackCallback as OnBackInvokedCallback
        if (searchOpen) {
            dispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback)
        } else {
            dispatcher.unregisterOnBackInvokedCallback(callback)
        }
    }

    override fun onKeyDown(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK && searchState.target != null && backFromSearch != null) {
            backLeavesSearch = true
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK && backLeavesSearch) {
            backLeavesSearch = false
            if (!event.isCanceled) backFromSearch?.invoke()
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    var suggestionContext by mutableStateOf(EMPTY_SUGGESTION_CONTEXT)
        private set
    var acceptBestSuggestion: (() -> Unit)? = null
    private val cursorAnchorTracker = CursorAnchorTracker()

    // Sketch mode's drawing, kept while the keyboard is closed and opened again
    val searchState = KeyboardSearchState()
    val sketchState = SketchState()
    private var clipboardManager: ThumbKeyClipboardManager? = null
    private val floatingImeWindow = FloatingImeWindow(this) { isFullscreenMode }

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
    private var lifecycleRegistry: LifecycleRegistry = LifecycleRegistry(this)

    private fun handleLifecycleEvent(event: Lifecycle.Event) = lifecycleRegistry.handleLifecycleEvent(event)

    override val lifecycle = lifecycleRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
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
        handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    }

    override fun onConfigureWindow(
        win: Window,
        isFullscreen: Boolean,
        isCandidatesOnly: Boolean,
    ) {
        super.onConfigureWindow(win, isFullscreen, isCandidatesOnly)
        floatingImeWindow.applyWindowLayout(win, isFullscreen, isCandidatesOnly)
    }

    override fun onEvaluateFullscreenMode(): Boolean = floatingImeWindow.shouldEvaluateFullscreenMode(super.onEvaluateFullscreenMode())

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

    // Disable the fullscreen text editor if set by the user
    override fun onUpdateExtractingVisibility(ei: EditorInfo) {
        val settingsRepo = (application as ThumbkeyApplication).appSettingsRepository
        val settings = settingsRepo.appSettings.getValue()
        if ((settings?.disableFullscreenEditor ?: DEFAULT_DISABLE_FULLSCREEN_EDITOR).toBool()) {
            ei.imeOptions =
                ei.imeOptions or EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_FLAG_NO_FULLSCREEN
        }
        super.onUpdateExtractingVisibility(ei)
    }

    fun didCursorMove(): Boolean = cursorAnchorTracker.cursorMoved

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

    // ViewModelStore Methods
    override val viewModelStore = ViewModelStore()

    // SaveStateRegistry Methods
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry =
        savedStateRegistryController.savedStateRegistry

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
