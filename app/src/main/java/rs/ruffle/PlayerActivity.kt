package rs.ruffle

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.androidgamesdk.GameActivity
import java.io.DataInputStream
import java.io.File
import java.io.IOException

class PlayerActivity : GameActivity() {
    @Suppress("unused")
    // Used by Rust
    private val swfBytes: ByteArray?
        get() {
            val uri = intent.data
            if (uri?.scheme == "content") {
                try {
                    contentResolver.openInputStream(uri).use { inputStream ->
                        if (inputStream == null) {
                            return null
                        }
                        val bytes = ByteArray(inputStream.available())
                        val dataInputStream = DataInputStream(inputStream)
                        dataInputStream.readFully(bytes)
                        return bytes
                    }
                } catch (ignored: IOException) {
                }
            }
            return null
        }

    @Suppress("unused")
    // Used by Rust
    private val swfUri: String?
        get() {
            return intent.dataString
        }

    @Suppress("unused")
    // Used by Rust
    private val traceOutput: String?
        get() {
            return intent.getStringExtra("traceOutput")
        }

    @Suppress("unused")
    // Used by Rust
    private fun navigateToUrl(url: String?) {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    @Suppress("unused")
    // Handle of an EventLoopProxy over in rust-land
    private val eventLoopHandle: Long = 0

    @Suppress("unused")
    // Used by Rust.
    //
    // android-activity's GameActivity already reports MotionEvent pointer coordinates in the
    // SurfaceView's *local* (view-relative) space (it reads AXIS_X/AXIS_Y, which are view
    // relative). The native side then subtracts this offset once. For an inset surface, returning
    // the real on-screen location would double-count the 35dp letterbox and shift every touch
    // (the "cannot click" bug), so we report zero and let the view-relative coordinates pass
    // through unchanged.
    private val locInWindow: IntArray
        get() = ZERO_LOC

    @Suppress("unused")
    // Used by Rust
    private val surfaceWidth: Int
        get() = mSurfaceView.width

    @Suppress("unused")
    // Used by Rust
    private val surfaceHeight: Int
        get() = mSurfaceView.height

    private external fun requestContextMenu()
    private external fun runContextMenuCallback(index: Int)
    private external fun clearContextMenu()

    private var contextMenuDialog: Dialog? = null

    private var clockView: TextView? = null
    private val clockHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val clockTicker = object : Runnable {
        override fun run() {
            updateClock()
            val t = java.time.LocalTime.now()
            val delayMs = (60 - t.second) * 1000L - t.nano / 1_000_000L
            clockHandler.postDelayed(this, delayMs.coerceAtLeast(1L))
        }
    }

    private fun updateClock() {
        val t = java.time.LocalTime.now()
        clockView?.text = CLOCK_FORMAT.format(t)
    }

    private data class MenuEntry(
        val enabled: Boolean,
        val separatorBefore: Boolean,
        val checked: Boolean,
        val caption: String
    )

    @Suppress("unused")
    // Used by Rust
    private fun showContextMenu(items: Array<String>) {
        runOnUiThread {
            val entries = items.map { item ->
                val elements = item.split(" ".toRegex(), limit = 4).toTypedArray()
                MenuEntry(
                    enabled = elements[0].toBoolean(),
                    separatorBefore = elements[1].toBoolean(),
                    checked = elements[2].toBoolean(),
                    caption = elements[3]
                )
            }

            val dialog = Dialog(this)
            val view = layoutInflater.inflate(R.layout.context_menu, null)
            dialog.setContentView(view)
            view.findViewById<TextView>(R.id.context_menu_clock).text =
                CLOCK_FORMAT.format(java.time.LocalTime.now())
            dialog.setCancelable(true)
            dialog.window?.apply {
                setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT
                )
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            }

            view.findViewById<TextView>(R.id.context_menu_title).setText(R.string.menu)
            view.findViewById<Button>(R.id.context_menu_close).apply {
                setText(R.string.close)
                setOnClickListener { dialog.dismiss() }
            }

            val container = view.findViewById<LinearLayout>(R.id.context_menu_items)
            val itemParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )

            entries.forEachIndexed { index, entry ->
                if (entry.separatorBefore) {
                    val divider = View(this).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            1
                        )
                        setBackgroundColor(Color.DKGRAY)
                    }
                    container.addView(divider)
                }
                val button = Button(this).apply {
                    text = if (entry.checked) "✓ ${entry.caption}" else entry.caption
                    isEnabled = entry.enabled
                    setOnClickListener {
                        dialog.dismiss()
                        runContextMenuCallback(index)
                    }
                }
                container.addView(button, itemParams)
            }

            val exitButton = Button(this).apply {
                text = "Exit"
                setOnClickListener {
                    dialog.dismiss()
                    finish()
                }
            }
            container.addView(exitButton, itemParams)

            dialog.setOnDismissListener {
                clearContextMenu()
                contextMenuDialog = null
            }
            contextMenuDialog = dialog
            dialog.show()
        }
    }

    @Suppress("unused")
    // Used by Rust
    private fun getAndroidDataStorageDir(): String {
        // TODO It can also be placed in an external storage path in the future to share archived content
        val storageDirPath = "${filesDir.absolutePath}/ruffle/shared_objects"
        val storageDir = File(storageDirPath)
        if (!storageDir.exists()) {
            storageDir.mkdirs()
        }
        return storageDirPath
    }

    override fun onCreateSurfaceView() {
        val inflater = layoutInflater

        @SuppressLint("InflateParams")
        val layout = inflater.inflate(R.layout.player, null) as ConstraintLayout

        contentViewId = View.generateViewId()
        layout.id = contentViewId
        setContentView(layout)
        mSurfaceView = InputEnabledSurfaceView(this)

        mSurfaceView.contentDescription = "Ruffle Player"
        // Guarantee the inset surface receives and keeps focus/touch input.
        mSurfaceView.isClickable = true
        mSurfaceView.isFocusable = true
        mSurfaceView.isFocusableInTouchMode = true

        val placeholder = findViewById<View>(R.id.placeholder)
        val pars = placeholder.layoutParams as ConstraintLayout.LayoutParams
        val parent = placeholder.parent as ViewGroup
        val index = parent.indexOfChild(placeholder)
        parent.removeView(placeholder)
        parent.addView(mSurfaceView, index)
        mSurfaceView.setLayoutParams(pars)

        layout.findViewById<View>(R.id.button_cm)
            .setOnClickListener { requestContextMenu() }
        clockView = layout.findViewById(R.id.clock)
        updateClock()
        layout.requestLayout()
        layout.requestFocus()
        mSurfaceView.holder.addCallback(this)
        ViewCompat.setOnApplyWindowInsetsListener(mSurfaceView, this)
    }

    private fun hideSystemUI() {
        // This will put the game behind any cutouts and waterfalls on devices which have
        // them, so the corresponding insets will be non-zero.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        // From API 30 onwards, this is the recommended way to hide the system UI, rather than
        // using View.setSystemUiVisibility.
        val decorView = window.decorView
        val controller = WindowInsetsControllerCompat(
            window,
            decorView
        )
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.hide(WindowInsetsCompat.Type.displayCutout())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    /**
     * When the player is launched via "share" (ACTION_SEND), the actual SWF arrives in
     * EXTRA_STREAM rather than as the intent's data. Normalize it so the native side
     * can read it the same way as a regular VIEW intent.
     */
    private fun normalizeSharedIntent() {
        if (Intent.ACTION_SEND != intent.action) {
            return
        }
        val stream: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
        if (stream != null) {
            intent.data = stream
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        normalizeSharedIntent()
        nativeInit { message ->
            Log.e("ruffle", "Handling panic: $message")
            startActivity(
                Intent(this, PanicActivity::class.java).apply {
                    putExtra("message", message)
                }
            )
        }
        // Keep the screen on while playing.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // When true, the app will fit inside any system UI windows.
        // When false, we render behind any system UI windows.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        hideSystemUI()
        // You can set IME fields here or in native code using GameActivity_setImeEditorInfoFields.
        // We set the fields in native_engine.cpp.
        // super.setImeEditorInfoFields(InputType.TYPE_CLASS_TEXT,
        //     IME_ACTION_NONE, IME_FLAG_NO_FULLSCREEN );
        requestNoStatusBarFeature()
        supportActionBar?.hide()
        super.onCreate(savedInstanceState)
    }

    override fun onResume() {
        super.onResume()
        updateClock()
        clockHandler.removeCallbacks(clockTicker)
        clockHandler.post(clockTicker)
    }

    override fun onPause() {
        clockHandler.removeCallbacks(clockTicker)
        super.onPause()
    }

    // Used by Rust
    @Suppress("unused")
    val isGooglePlayGames: Boolean
        get() {
            val pm = packageManager
            return pm.hasSystemFeature("com.google.android.play.feature.HPE_EXPERIENCE")
        }

    private fun requestNoStatusBarFeature() {
        // Hiding the status bar this way makes it see through when pulled down
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        WindowInsetsControllerCompat(
            window,
            mSurfaceView
        ).hide(WindowInsetsCompat.Type.statusBars())
    }

    companion object {
        // Reported to Rust as the surface's window offset; see locInWindow.
        private val ZERO_LOC = IntArray(2)
        private val CLOCK_FORMAT: java.time.format.DateTimeFormatter =
            java.time.format.DateTimeFormatter.ofPattern("HH:mm")

        init {
            // load the native activity
            System.loadLibrary("ruffle_android")
        }

        @JvmStatic
        private external fun nativeInit(crashCallback: CrashCallback)
    }

    fun interface CrashCallback {
        fun onCrash(message: String)
    }
}
