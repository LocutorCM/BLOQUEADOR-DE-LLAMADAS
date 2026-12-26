package com.ecaudio.callshield

import android.app.Activity
import android.app.role.RoleManager
import android.graphics.Color
import android.os.Bundle
import android.widget.*

class MainActivity : Activity() {
    private val bg = Color.rgb(8, 17, 34)
    private val cyan = Color.rgb(52, 190, 255)
    private lateinit var content: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
    }
    private fun text(value: String, size: Float = 15f, color: Int = Color.WHITE): TextView =
        TextView(this).apply { text = value; textSize = size; setTextColor(color); setPadding(0, 6, 0, 6) }
    private fun button(label: String, action: () -> Unit): Button =
        Button(this).apply { text = label; setOnClickListener { action() } }
    private fun section(title: String) {
        content.addView(text(title, 18f, cyan).apply { setPadding(0, 18, 0, 8) })
    }
    private fun render() {
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 26, 22, 28); setBackgroundColor(bg)
        }
        scroll.addView(content)
        setContentView(scroll)

        content.addView(text("EC CALL SHIELD", 27f, cyan))
        content.addView(text("Protección inteligente de llamadas · v1.0.0", 13f, Color.LTGRAY))
        val active = ShieldStore.enabled(this)
        content.addView(text(if (active) "● PROTECCIÓN ACTIVADA" else "○ PROTECCIÓN DESACTIVADA",
            17f, if (active) Color.rgb(80, 230, 170) else Color.LTGRAY))
        content.addView(button("Activar / desactivar protección") {
            ShieldStore.setEnabled(this, !ShieldStore.enabled(this)); render()
        })
        content.addView(button("Convertir en filtro de llamadas de Android") { requestScreeningRole() })

        section("BLOQUEO AGRESIVO")
        content.addView(text("Rechaza automáticamente números que coincidan con tus patrones. La comparación se realiza entre números de igual longitud.", 13f, Color.LTGRAY))
        content.addView(Switch(this).apply {
            text = "Bloquear números con 1 o 2 dígitos diferentes"
            setTextColor(Color.WHITE); isChecked = ShieldStore.autoSimilar(this@MainActivity)
            setOnCheckedChangeListener { _, v -> ShieldStore.setAutoSimilar(this@MainActivity, v) }
        })
        content.addView(Switch(this).apply {
            text = "Aprendizaje local de patrones"
            setTextColor(Color.WHITE); isChecked = ShieldStore.learning(this@MainActivity)
            setOnCheckedChangeListener { _, v -> ShieldStore.setLearning(this@MainActivity, v) }
        })

        section("AGREGAR NÚMERO / PATRÓN")
        val number = EditText(this).apply {
            hint = "Ej. 6461234580"; setHintTextColor(Color.GRAY); setTextColor(Color.WHITE)
            setSingleLine(true); inputType = android.text.InputType.TYPE_CLASS_PHONE
        }
        content.addView(number)
        content.addView(button("Bloquear número y sus variantes") {
            val n = number.text.toString()
            if (ShieldStore.normalize(n).length >= 7) {
                ShieldStore.addSeed(this, n)
                Toast.makeText(this, "Patrón agregado", Toast.LENGTH_SHORT).show()
                number.setText(""); render()
            } else Toast.makeText(this, "Introduce al menos 7 dígitos", Toast.LENGTH_SHORT).show()
        })
        content.addView(button("Permitir este número (lista blanca)") {
            val n = number.text.toString()
            if (ShieldStore.normalize(n).length >= 7) {
                ShieldStore.addAllowed(this, n)
                Toast.makeText(this, "Número permitido", Toast.LENGTH_SHORT).show()
                number.setText(""); render()
            }
        })

        section("PATRONES REGISTRADOS")
        val seeds = ShieldStore.seeds(this).sorted()
        if (seeds.isEmpty()) {
            content.addView(text("Todavía no has agregado patrones.", 14f, Color.LTGRAY))
        } else {
            seeds.forEach { pattern ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = android.view.Gravity.CENTER_VERTICAL
                    setPadding(0, 4, 0, 4)
                }
                val value = text(pattern, 15f, Color.WHITE)
                row.addView(value, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(button("Eliminar") {
                    android.app.AlertDialog.Builder(this)
                        .setTitle("Eliminar patrón")
                        .setMessage("¿Quieres eliminar el patrón $pattern y sus datos de aprendizaje?")
                        .setNegativeButton("Cancelar", null)
                        .setPositiveButton("Eliminar") { _, _ ->
                            ShieldStore.removeSeed(this, pattern)
                            Toast.makeText(this, "Patrón eliminado", Toast.LENGTH_SHORT).show()
                            render()
                        }
                        .show()
                })
                content.addView(row)
            }
            content.addView(button("Eliminar todos los patrones") {
                android.app.AlertDialog.Builder(this)
                    .setTitle("Eliminar todos los patrones")
                    .setMessage("Se eliminarán todos los patrones manuales y aprendidos, además de los bloqueos manuales asociados. Esta acción no se puede deshacer.")
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Eliminar todo") { _, _ ->
                        ShieldStore.clearSeeds(this)
                        Toast.makeText(this, "Todos los patrones fueron eliminados", Toast.LENGTH_SHORT).show()
                        render()
                    }
                    .show()
            })
        }
        section("ACTIVIDAD RECIENTE")
        val hist = ShieldStore.history(this)
        if (hist.length() == 0) content.addView(text("Todavía no hay llamadas registradas.", 14f, Color.LTGRAY))
        for (i in 0 until minOf(hist.length(), 20)) {
            val item = hist.optJSONObject(i) ?: continue
            val state = if (item.optBoolean("blocked")) "BLOQUEADA" else "PERMITIDA"
            content.addView(text("${item.optString("number")} · $state\n${item.optString("reason")}", 13f))
        }
        content.addView(button("Borrar historial") { ShieldStore.clearHistory(this); render() })
        section("PRIVACIDAD")
        content.addView(text("Los patrones y el historial se guardan localmente. Esta versión no consulta una base global de spam ni sube tus contactos. El aprendizaje se basa en números que agregues manualmente; no identifica por sí solo todos los números fraudulentos.", 12f, Color.LTGRAY))
    }

    private fun requestScreeningRole() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            val rm = getSystemService(RoleManager::class.java)
            if (rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) &&
                !rm.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
                startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING), 77)
            } else Toast.makeText(this, "El rol de filtro ya está asignado o no está disponible.", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(this, "En Android 9 o anterior, la activación depende del fabricante.", Toast.LENGTH_LONG).show()
        }
    }
}
