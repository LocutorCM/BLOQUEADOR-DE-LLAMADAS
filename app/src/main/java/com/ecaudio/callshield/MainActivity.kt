package com.ecaudio.callshield

import android.app.Activity
import android.app.AlertDialog
import android.app.role.RoleManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val bg = Color.rgb(244, 246, 251)
    private val cardColor = Color.WHITE
    private val ink = Color.rgb(17, 24, 39)
    private val muted = Color.rgb(107, 114, 128)
    private val primary = Color.rgb(37, 99, 235)
    private val primaryDark = Color.rgb(29, 78, 216)
    private val danger = Color.rgb(239, 68, 68)
    private val success = Color.rgb(22, 163, 74)
    private val border = Color.rgb(229, 231, 235)
    private lateinit var content: LinearLayout
    private lateinit var phoneInput: EditText
    private lateinit var protectionStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        render()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int, stroke: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != null) setStroke(dp(1), stroke)
        }

    private fun label(value: String, size: Float = 14f, color: Int = ink, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setLineSpacing(dp(2).toFloat(), 1f)
        }

    private fun params(width: Int = LinearLayout.LayoutParams.MATCH_PARENT, height: Int = LinearLayout.LayoutParams.WRAP_CONTENT,
                       top: Int = 0, bottom: Int = 0): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(width, height).apply {
            topMargin = dp(top)
            bottomMargin = dp(bottom)
        }

    private fun makeButton(title: String, color: Int, textColor: Int = Color.WHITE,
                           outline: Int? = null, action: () -> Unit): Button =
        Button(this).apply {
            text = title
            textSize = 14f
            isAllCaps = false
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(textColor)
            background = rounded(color, 14, outline)
            stateListAnimator = null
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setOnClickListener { action() }
        }

    private fun card(title: String): LinearLayout {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(cardColor, 20, border)
            setPadding(dp(20), dp(18), dp(20), dp(18))
            elevation = dp(3).toFloat()
        }
        panel.addView(label(title, 18f, ink, true), params(bottom = 8))
        content.addView(panel, params(top = 14))
        return panel
    }

    private fun divider(parent: LinearLayout) {
        parent.addView(View(this).apply { setBackgroundColor(border) }, params(height = dp(1), top = 3, bottom = 3))
    }

    private fun switchRow(parent: LinearLayout, title: String, description: String, checked: Boolean,
                          changed: (Boolean) -> Unit) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, dp(10))
        }
        val words = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        words.addView(label(title, 15f, ink, true))
        words.addView(label(description, 13f, muted), params(top = 3))
        row.addView(words, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val toggle = Switch(this).apply {
            isChecked = checked
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
            setOnCheckedChangeListener { button, value ->
                changed(value)
            }
        }
        row.addView(toggle)
        parent.addView(row, params())
    }

    private fun render() {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(bg)
            isFillViewport = true
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(30))
        }
        scroll.addView(content)
        setContentView(scroll)

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, dp(10), 0, dp(12))
        }
        val logo = TextView(this).apply {
            text = "BC"
            textSize = 27f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(primary, Color.rgb(124, 58, 237))).apply { cornerRadius = dp(22).toFloat() }
            elevation = dp(9).toFloat()
        }
        header.addView(logo, LinearLayout.LayoutParams(dp(72), dp(72)))
        header.addView(label("BC Call", 31f, ink, true).apply { gravity = Gravity.CENTER }, params(top = 12))
        header.addView(label("Bloquea llamadas no deseadas", 14f, muted).apply { gravity = Gravity.CENTER }, params(top = 2))
        content.addView(header)

        val protection = card("Protección")
        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(10))
        }
        val statusWords = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        protectionStatus = label("", 15f, success, true)
        statusWords.addView(protectionStatus)
        statusWords.addView(label("Estado de protección", 13f, muted), params(top = 3))
        statusRow.addView(statusWords, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val protectionSwitch = Switch(this).apply {
            isChecked = ShieldStore.enabled(this@MainActivity)
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
            setOnCheckedChangeListener { button, value ->
                ShieldStore.setEnabled(this@MainActivity, value)
                protectionStatus.text = if (value) "Protección activada" else "Protección desactivada"
                protectionStatus.setTextColor(if (value) success else danger)
            }
        }
        statusRow.addView(protectionSwitch)
        protection.addView(statusRow)
        protectionStatus.text = if (ShieldStore.enabled(this)) "Protección activada" else "Protección desactivada"
        protectionStatus.setTextColor(if (ShieldStore.enabled(this)) success else danger)

        protection.addView(makeButton("Convertir en filtro de llamadas de Android", Color.rgb(243, 244, 246), ink) {
            requestScreeningRole()
        }, params(top = 5, bottom = 5))
        divider(protection)
        switchRow(protection, "Bloquear números parecidos",
            "Bloquear números con 1 o 2 dígitos diferentes", ShieldStore.autoSimilar(this)) {
            ShieldStore.setAutoSimilar(this, it)
        }
        divider(protection)
        switchRow(protection, "Aprendizaje local", "Aprendizaje local de patrones", ShieldStore.learning(this)) {
            ShieldStore.setLearning(this, it)
        }
        divider(protection)
        switchRow(protection, "Proteger números de Baja California",
            "Permitir llamadas con LADA 616, 646, 658, 661, 663, 664, 665 y 686, aunque coincidan con patrones bloqueados.",
            ShieldStore.protectBajaCalifornia(this)) {
            ShieldStore.setProtectBajaCalifornia(this@MainActivity, it)
        }
        divider(protection)
        switchRow(protection, "Proteger números gubernamentales",
            "Permitir conmutadores oficiales del Gobierno de Baja California y C5. Puedes agregar otros números federales a la lista blanca.",
            ShieldStore.protectGovernment(this)) {
            ShieldStore.setProtectGovernment(this@MainActivity, it)
        }

        val add = card("Agregar número")
        phoneInput = EditText(this).apply {
            hint = "Ej. 646 123 4567"
            textSize = 16f
            setTextColor(ink)
            setHintTextColor(muted)
            inputType = InputType.TYPE_CLASS_PHONE
            isSingleLine = true
            background = rounded(Color.WHITE, 14, border)
            setPadding(dp(15), dp(13), dp(15), dp(13))
        }
        add.addView(phoneInput, params(top = 5, bottom = 5))
        add.addView(makeButton("Bloquear número y sus variantes", primary) { addNumber(false) }, params(top = 5))
        add.addView(makeButton("Permitir este número (lista blanca)", Color.WHITE, success, success) { addNumber(true) }, params(top = 7))

        val patternsCard = card("Patrones registrados")
        val seeds = ShieldStore.seeds(this).sorted()
        val allowed = ShieldStore.allowed(this).sorted()
        if (seeds.isEmpty() && allowed.isEmpty()) {
            patternsCard.addView(label("No hay patrones registrados", 14f, muted).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(14), 0, dp(14))
            })
        } else {
            seeds.forEach { addPatternRow(patternsCard, it, false) }
            allowed.forEach { addPatternRow(patternsCard, it, true) }
        }
        patternsCard.addView(makeButton("Eliminar todos los patrones", Color.rgb(254, 242, 242), danger) {
            AlertDialog.Builder(this)
                .setTitle("¿Eliminar todos los patrones?")
                .setMessage("Se eliminarán los números bloqueados, los de la lista blanca y los patrones aprendidos.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar") { _, _ ->
                    ShieldStore.clearSeeds(this)
                    Toast.makeText(this, "Patrones eliminados", Toast.LENGTH_SHORT).show()
                    render()
                }.show()
        }, params(top = 12))

        val activityCard = card("Actividad reciente")
        val history = ShieldStore.history(this)
        if (history.length() == 0) {
            activityCard.addView(label("Sin actividad reciente", 14f, muted).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(14), 0, dp(14))
            })
        } else {
            for (i in 0 until minOf(history.length(), 20)) {
                val item = history.optJSONObject(i) ?: continue
                val number = item.optString("number")
                val reason = item.optString("reason")
                val blocked = item.optBoolean("blocked")
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(10), 0, dp(10))
                }
                val details = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
                details.addView(label(number, 14f, ink, true))
                details.addView(label(reason, 12f, muted), params(top = 3))
                row.addView(details, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(chip(if (blocked) "Bloqueado" else "Permitido",
                    if (blocked) Color.rgb(254, 226, 226) else Color.rgb(220, 252, 231),
                    if (blocked) Color.rgb(185, 28, 28) else Color.rgb(21, 128, 61)))
                activityCard.addView(row)
                if (i < minOf(history.length(), 20) - 1) divider(activityCard)
            }
        }
        activityCard.addView(makeButton("Borrar historial", Color.rgb(243, 244, 246), ink) {
            AlertDialog.Builder(this)
                .setTitle("Borrar historial")
                .setMessage("¿Quieres borrar toda la actividad reciente?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Borrar") { _, _ ->
                    ShieldStore.clearHistory(this)
                    render()
                }.show()
        }, params(top = 8))

        val privacy = card("Privacidad")
        privacy.addView(label("Los patrones y el historial se guardan localmente en tu dispositivo. BC Call no envía tus números ni tus llamadas a ningún servidor.", 13f, muted))
    }

    private fun chip(title: String, backgroundColor: Int, foreground: Int): TextView =
        TextView(this).apply {
            text = title
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(foreground)
            background = rounded(backgroundColor, 20)
            setPadding(dp(9), dp(5), dp(9), dp(5))
        }

    private fun addPatternRow(parent: LinearLayout, number: String, whitelist: Boolean) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, dp(10))
        }
        val details = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        details.addView(label(number, 14f, ink, true))
        details.addView(chip(if (whitelist) "Lista blanca" else "Bloqueado",
            if (whitelist) Color.rgb(219, 234, 254) else Color.rgb(254, 226, 226),
            if (whitelist) primaryDark else Color.rgb(185, 28, 28)), params(top = 5))
        row.addView(details, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(makeButton("Eliminar", Color.rgb(254, 242, 242), danger) {
            AlertDialog.Builder(this)
                .setTitle("Eliminar número")
                .setMessage("¿Quieres eliminar $number de tus patrones?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar") { _, _ ->
                    if (whitelist) ShieldStore.removeAllowed(this, number)
                    else ShieldStore.removeSeed(this, number)
                    render()
                }.show()
        })
        parent.addView(row)
        divider(parent)
    }

    private fun addNumber(whitelist: Boolean) {
        val raw = phoneInput.text.toString()
        val number = ShieldStore.normalize(raw)
        if (number.length < 7) {
            Toast.makeText(this, "Escribe un número válido de al menos 7 dígitos", Toast.LENGTH_SHORT).show()
            return
        }
        if (whitelist) {
            ShieldStore.addAllowed(this, number)
            Toast.makeText(this, "Número agregado a la lista blanca", Toast.LENGTH_SHORT).show()
        } else {
            ShieldStore.addSeed(this, number)
            Toast.makeText(this, "Patrón de bloqueo agregado", Toast.LENGTH_SHORT).show()
        }
        render()
    }

    private fun requestScreeningRole() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            val manager = getSystemService(RoleManager::class.java)
            if (manager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) &&
                !manager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
                startActivityForResult(manager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING), 77)
            } else {
                Toast.makeText(this,
                    if (manager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) "BC Call ya es tu filtro de llamadas" else "El filtro de llamadas no está disponible",
                    Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(this, "La asignación del filtro depende de la versión de Android y del fabricante.", Toast.LENGTH_LONG).show()
        }
    }
}
