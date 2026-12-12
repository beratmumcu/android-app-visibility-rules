package dev.samples.visibility

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {
    private val rules = AppVisibilityRules("dev.samples.visibility")
    private val hidden = setOf("demo.game")
    private val pinned = setOf("demo.video")
    private var timeMs = 1_000_000L
    private var access = true
    private lateinit var status: TextView
    private lateinit var pet: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(16))
        }
        val scroll = ScrollView(this).apply { addView(content) }
        applySystemInsets(scroll)

        content.addView(TextView(this).apply {
            text = getString(R.string.app_name)
            textSize = 26f
        })
        content.addView(TextView(this).apply {
            text = getString(R.string.intro)
            textSize = 15f
            setPadding(0, dp(8), 0, dp(12))
        })
        val stage = FrameLayout(this).apply {
            background = rounded(0xffe8eef5.toInt(), 14)
        }
        pet = TextView(this).apply {
            text = getString(R.string.sprite)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = rounded(0xff294675.toInt(), 12)
        }
        stage.addView(pet, FrameLayout.LayoutParams(dp(92), dp(52), Gravity.CENTER))
        content.addView(stage, LinearLayout.LayoutParams(-1, dp(150)))

        status = TextView(this).apply {
            setPadding(0, dp(12), 0, dp(8))
            textSize = 16f
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        content.addView(status)
        for ((label, owner) in listOf(
            R.string.choose_home to "demo.home",
            R.string.choose_game to "demo.game",
            R.string.choose_video to "demo.video"
        )) {
            addButton(content, getString(label)) { showOwner(owner) }
        }
        addButton(content, getString(R.string.advance_time)) {
            timeMs += 300_000L
            render(advance(null))
        }
        content.addView(Switch(this).apply {
            text = getString(R.string.simulate_access)
            isChecked = access
            setOnCheckedChangeListener { _, checked ->
                access = checked
                render(advance(null))
            }
        })
        setContentView(scroll)
        showOwner("demo.home")
    }

    private fun showOwner(owner: String) {
        timeMs += 100L
        render(advance(ForegroundResume(owner, timeMs - 1L)))
    }

    private fun advance(resume: ForegroundResume?): OverlayDecision =
        rules.poll(timeMs, true, access, hidden, pinned) { _, _ -> Result.success(resume) }

    private fun render(decision: OverlayDecision) {
        pet.visibility = if (decision.action == OverlayAction.HIDE) View.INVISIBLE else View.VISIBLE
        val layout = (pet.layoutParams as FrameLayout.LayoutParams)
        val pinned = decision.action == OverlayAction.PIN_TO_CORNER
        layout.gravity = if (pinned) Gravity.BOTTOM or Gravity.END else Gravity.CENTER
        layout.setMargins(dp(10), dp(10), dp(10), dp(10))
        pet.layoutParams = layout

        status.text = if (!access) {
            getString(R.string.no_access)
        } else {
            val owner = decision.foregroundPackage ?: getString(R.string.waiting)
            val action = when (decision.action) {
                OverlayAction.SHOW -> getString(R.string.sprite_visible)
                OverlayAction.HIDE -> getString(R.string.sprite_hidden)
                OverlayAction.PIN_TO_CORNER -> getString(R.string.sprite_pinned)
            }
            getString(R.string.rule_status, owner, action)
        }
    }

    private fun addButton(parent: LinearLayout, label: String, action: () -> Unit) {
        parent.addView(Button(this).apply {
            text = label
            isAllCaps = false
            minHeight = dp(48)
            setOnClickListener { action() }
        })
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + .5f).toInt()

    @Suppress("DEPRECATION")
    private fun applySystemInsets(view: View) {
        view.setOnApplyWindowInsetsListener { target, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val safe = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                target.setPadding(safe.left, safe.top, safe.right, safe.bottom)
            } else {
                target.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            }
            insets
        }
    }
}
