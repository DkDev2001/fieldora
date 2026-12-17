package com.id8devhub.fieldora

import android.app.Dialog
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.google.android.material.card.MaterialCardView
import com.google.android.material.snackbar.Snackbar
import com.id8devhub.fieldora.data.VisitEntity
import com.id8devhub.fieldora.databinding.ActivityMainBinding
import com.id8devhub.fieldora.databinding.ScreenAddVisitBinding
import com.id8devhub.fieldora.databinding.ScreenHomeBinding
import com.id8devhub.fieldora.ui.HomeViewModel
import com.id8devhub.fieldora.ui.ThemeSettings
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var home: ScreenHomeBinding
    private lateinit var add: ScreenAddVisitBinding
    private lateinit var viewModel: HomeViewModel
    private var editingVisitId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeSettings.apply(this)
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        configureEdgeToEdge()
        home = binding.homeScreen
        add = binding.addScreen
        viewModel = ViewModelProvider(this)[HomeViewModel::class.java]
        home.dateLabel.text = SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date())
        configureForm()
        configureActions()
        lifecycleScope.launch { viewModel.visits.collectLatest(::renderVisits) }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (add.root.visibility == View.VISIBLE) showHome() else finish()
            }
        })
    }

    private fun configureEdgeToEdge() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val safeInsets = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.setPadding(safeInsets.left, safeInsets.top, safeInsets.right, safeInsets.bottom)
            insets
        }
        val nightMode = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        WindowCompat.getInsetsController(window, binding.root).apply {
            isAppearanceLightStatusBars = !nightMode
            isAppearanceLightNavigationBars = !nightMode
        }
        ViewCompat.requestApplyInsets(binding.root)
    }

    private fun configureActions() {
        home.logVisitButton.setOnClickListener { showAddVisit() }
        add.backButton.setOnClickListener { showHome() }
        home.syncButton.setOnClickListener {
            viewModel.syncNow()
            Snackbar.make(binding.root, "Sync requested for pending visits", Snackbar.LENGTH_SHORT).show()
        }
        val systemIsDark = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        val initialDarkMode = when (ThemeSettings.current(this)) {
            ThemeSettings.DARK -> true
            ThemeSettings.LIGHT -> false
            else -> systemIsDark
        }
        home.themeToggle.setDarkMode(initialDarkMode)
        home.themeToggle.setOnThemeChangedListener { isDark ->
            ThemeSettings.set(this, if (isDark) ThemeSettings.DARK else ThemeSettings.LIGHT)
        }
        add.saveVisitButton.setOnClickListener { saveVisit() }
    }

    private fun configureForm() {
        val outcomes = listOf("Order placed", "Follow-up required", "Interested", "Not interested")
        add.outcomeInput.setAdapter(ArrayAdapter(this, R.layout.dropdown_item, outcomes))
        add.outcomeInput.dropDownHeight = dp(240)
        add.outcomeInput.setOnClickListener { add.outcomeInput.showDropDown() }
        add.outcomeInput.setOnItemClickListener { _, _, _, _ -> add.outcomeLayout.error = null }
        add.shopNameInput.doAfterTextChanged { if (!it.isNullOrBlank()) add.shopNameLayout.error = null }
    }

    private fun saveVisit() {
        val shopName = add.shopNameInput.text?.toString().orEmpty().trim()
        val outcome = add.outcomeInput.text?.toString().orEmpty().trim()
        add.shopNameLayout.error = if (shopName.isBlank()) "Enter a shop name" else null
        add.outcomeLayout.error = if (outcome.isBlank()) "Choose an outcome" else null
        if (shopName.isBlank() || outcome.isBlank()) return

        val wasEditing = editingVisitId != null
        add.saveVisitButton.isEnabled = false
        viewModel.save(shopName, outcome, add.noteInput.text?.toString(), editingVisitId) {
            add.saveVisitButton.isEnabled = true
            resetForm()
            showHome()
            Snackbar.make(binding.root, if (wasEditing) "Visit updated" else "Visit saved on this device", Snackbar.LENGTH_SHORT).show()
        }.invokeOnCompletion { add.saveVisitButton.isEnabled = true }
    }

    private fun resetForm() {
        editingVisitId = null
        add.shopNameInput.text?.clear()
        add.outcomeInput.setText("", false)
        add.noteInput.text?.clear()
        add.shopNameLayout.error = null
        add.outcomeLayout.error = null
        add.formEyebrow.text = "FIELD ENTRY"
        add.formTitle.text = "Log a visit"
        add.saveVisitButton.text = "Save visit"
    }

    private fun showAddVisit() {
        resetForm()
        home.root.visibility = View.GONE
        add.root.visibility = View.VISIBLE
        add.shopNameInput.requestFocus()
    }

    private fun showEditVisit(visit: VisitEntity) {
        editingVisitId = visit.id
        add.formEyebrow.text = "UPDATE FIELD ENTRY"
        add.formTitle.text = "Edit visit"
        add.saveVisitButton.text = "Save changes"
        add.shopNameInput.setText(visit.shopName)
        add.outcomeInput.setText(visit.outcome, false)
        add.noteInput.setText(visit.note.orEmpty())
        add.shopNameLayout.error = null
        add.outcomeLayout.error = null
        home.root.visibility = View.GONE
        add.root.visibility = View.VISIBLE
        add.shopNameInput.requestFocus()
    }

    private fun showHome() {
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(add.root.windowToken, 0)
        add.root.visibility = View.GONE
        home.root.visibility = View.VISIBLE
    }

    private fun renderVisits(visits: List<VisitEntity>) {
        home.visitsContainer.removeAllViews()
        val empty = visits.isEmpty()
        home.emptyCard.visibility = if (empty) View.VISIBLE else View.GONE
        home.visitCount.text = if (visits.size == 1) "1 visit" else "${visits.size} visits"
        val synced = visits.count { it.syncStatus == VisitEntity.STATUS_SYNCED }
        val pending = visits.size - synced
        home.syncSummary.text = "$pending pending · $synced synced"
        home.syncButton.isEnabled = pending > 0
        visits.forEach { visit -> home.visitsContainer.addView(createVisitCard(visit)) }
    }

    private fun createVisitCard(visit: VisitEntity): View {
        val card = MaterialCardView(this, null, com.google.android.material.R.attr.materialCardViewStyle).apply {
            radius = dp(20).toFloat()
            cardElevation = 0f
            strokeWidth = dp(1)
            strokeColor = ContextCompat.getColor(context, R.color.border)
            setCardBackgroundColor(ContextCompat.getColor(context, R.color.surface))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(11) }
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(14), dp(15), dp(13))
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val avatar = TextView(this).apply {
            text = visit.shopName.trim().take(1).uppercase(Locale.getDefault())
            setTextAppearance(R.style.TextAppearance_Fieldora_Avatar); gravity = Gravity.CENTER; setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(ContextCompat.getColor(context, R.color.primary))
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(ContextCompat.getColor(context, R.color.primary_container))
            }
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginEnd = dp(12) }
            contentDescription = "Shop ${visit.shopName.firstOrNull() ?: ' '}"
        }
        val labels = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        labels.addView(TextView(this).apply {
            text = visit.shopName; setTextAppearance(R.style.TextAppearance_Fieldora_VisitShop); maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
            setTextColor(ContextCompat.getColor(context, R.color.text_primary)); setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        labels.addView(TextView(this).apply {
            text = visit.outcome; setTextAppearance(R.style.TextAppearance_Fieldora_VisitOutcome); setTextColor(ContextCompat.getColor(context, R.color.text_secondary)); setPadding(0, dp(3), 0, 0)
        })
        val menuButton = ImageView(this).apply {
            setImageResource(R.drawable.ic_more_vertical)
            imageTintList = android.content.res.ColorStateList.valueOf(ContextCompat.getColor(context, R.color.text_secondary))
            scaleType = ImageView.ScaleType.CENTER
            setPadding(dp(12), dp(12), dp(12), dp(12))
            contentDescription = "More actions for ${visit.shopName}"
            background = selectableBackground()
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginStart = dp(4) }
            isClickable = true
            isFocusable = true
            setOnClickListener { showVisitMenu(visit) }
        }
        top.addView(avatar); top.addView(labels); top.addView(menuButton)
        content.addView(top)

        visit.note?.takeIf { it.isNotBlank() }?.let { note ->
            content.addView(TextView(this).apply {
                text = note; setTextAppearance(R.style.TextAppearance_Fieldora_VisitOutcome); maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END
                setTextColor(ContextCompat.getColor(context, R.color.text_secondary)); setPadding(dp(54), dp(10), dp(4), 0)
            })
        }

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(54), dp(12), 0, 0)
        }
        val status = TextView(this).apply {
            text = if (visit.syncStatus == VisitEntity.STATUS_FAILED) "Retry scheduled" else visit.syncStatus
            setTextAppearance(R.style.TextAppearance_Fieldora_VisitStatus); setTypeface(typeface, android.graphics.Typeface.BOLD)
            val syncedState = visit.syncStatus == VisitEntity.STATUS_SYNCED
            setTextColor(ContextCompat.getColor(context, if (syncedState) R.color.success else R.color.warning))
            setPadding(dp(9), dp(5), dp(9), dp(5))
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = dp(16).toFloat()
                setColor(ContextCompat.getColor(context, if (syncedState) R.color.success_container else R.color.warning_container))
            }
        }
        val time = TextView(this).apply {
            text = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(visit.createdAt)); setTextAppearance(R.style.TextAppearance_Fieldora_Body)
            setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(10) }
        }
        bottom.addView(status); bottom.addView(time); content.addView(bottom)
        if (visit.syncError != null) content.addView(TextView(this).apply {
            text = "Sync issue: ${visit.syncError}"; setTextAppearance(R.style.TextAppearance_Fieldora_Body); setTextColor(ContextCompat.getColor(context, R.color.error)); setPadding(dp(54), dp(8), 0, 0)
        })
        card.addView(content)
        return card
    }

    private fun showVisitMenu(visit: VisitEntity) {
        val dialog = Dialog(this, R.style.Theme_Fieldora)
        dialog.setContentView(R.layout.dialog_visit_actions)
        dialog.window?.apply {
            setBackgroundDrawableResource(R.drawable.bg_dialog_window)
            addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.32f)
            setLayout(android.view.WindowManager.LayoutParams.MATCH_PARENT, android.view.WindowManager.LayoutParams.WRAP_CONTENT)
            setGravity(Gravity.CENTER)
        }
        dialog.findViewById<TextView>(R.id.dialogTitle).text = visit.shopName
        dialog.findViewById<View>(R.id.editVisitAction).setOnClickListener {
            dialog.dismiss()
            showEditVisit(visit)
        }
        dialog.findViewById<View>(R.id.deleteVisitAction).setOnClickListener {
            dialog.dismiss()
            confirmDelete(visit)
        }
        dialog.show()
        dialog.window?.setLayout(android.view.WindowManager.LayoutParams.MATCH_PARENT, android.view.WindowManager.LayoutParams.WRAP_CONTENT)
    }

    private fun confirmDelete(visit: VisitEntity) {
        val dialog = Dialog(this, R.style.Theme_Fieldora)
        dialog.setContentView(R.layout.dialog_delete_visit)
        dialog.window?.apply {
            setBackgroundDrawableResource(R.drawable.bg_dialog_window)
            addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.32f)
            setLayout(android.view.WindowManager.LayoutParams.MATCH_PARENT, android.view.WindowManager.LayoutParams.WRAP_CONTENT)
            setGravity(Gravity.CENTER)
        }
        dialog.findViewById<TextView>(R.id.dialogMessage).text = "${visit.shopName} will be removed from this device."
        dialog.findViewById<View>(R.id.cancelDelete).setOnClickListener { dialog.dismiss() }
        dialog.findViewById<View>(R.id.confirmDelete).setOnClickListener {
            viewModel.delete(visit.id)
            dialog.dismiss()
            Snackbar.make(binding.root, "Visit deleted", Snackbar.LENGTH_SHORT).show()
        }
        dialog.show()
        dialog.window?.setLayout(android.view.WindowManager.LayoutParams.MATCH_PARENT, android.view.WindowManager.LayoutParams.WRAP_CONTENT)
    }

    private fun selectableBackground(): android.graphics.drawable.Drawable? =
        ContextCompat.getDrawable(this, R.drawable.bg_icon_action_ripple)

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
