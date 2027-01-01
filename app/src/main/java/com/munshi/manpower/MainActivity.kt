package com.munshi.manpower

import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private val prefsName = "munshi_manpower_prefs"
    private val keyEntries = "entries_json"

    private lateinit var spDate: Spinner
    private lateinit var spTrade: Spinner
    private lateinit var spInTime: Spinner
    private lateinit var spOutTime: Spinner
    private lateinit var etForeman: EditText
    private lateinit var etMobile: EditText
    private lateinit var etArea: EditText
    private lateinit var etSkilled: EditText
    private lateinit var etUnskilled: EditText
    private lateinit var tvCount: TextView
    private lateinit var tvRecentList: TextView
    private lateinit var tvWaPreview: TextView

    private lateinit var tabEntry: LinearLayout
    private lateinit var tabWhatsapp: LinearLayout
    private lateinit var tabFiles: LinearLayout
    private lateinit var navEntry: Button
    private lateinit var navWhatsapp: Button
    private lateinit var navFiles: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        spDate = findViewById(R.id.spDate)
        spTrade = findViewById(R.id.spTrade)
        spInTime = findViewById(R.id.spInTime)
        spOutTime = findViewById(R.id.spOutTime)
        etForeman = findViewById(R.id.etForeman)
        etMobile = findViewById(R.id.etMobile)
        etArea = findViewById(R.id.etArea)
        etSkilled = findViewById(R.id.etSkilled)
        etUnskilled = findViewById(R.id.etUnskilled)
        tvCount = findViewById(R.id.tvCount)
        tvRecentList = findViewById(R.id.tvRecentList)
        tvWaPreview = findViewById(R.id.tvWaPreview)

        tabEntry = findViewById(R.id.tabEntry)
        tabWhatsapp = findViewById(R.id.tabWhatsapp)
        tabFiles = findViewById(R.id.tabFiles)
        navEntry = findViewById(R.id.navEntry)
        navWhatsapp = findViewById(R.id.navWhatsapp)
        navFiles = findViewById(R.id.navFiles)

        setupSpinners()
        renderEntries()

        findViewById<Button>(R.id.btnSave).setOnClickListener { saveEntry() }
        findViewById<Button>(R.id.btnShareWa).setOnClickListener { shareOnWhatsApp() }
        findViewById<Button>(R.id.btnExportTxt).setOnClickListener {
            exportFile("munshi-report.txt", buildReportText())
        }
        findViewById<Button>(R.id.btnExportCsv).setOnClickListener {
            exportFile("munshi-manpower.csv", buildCsvText())
        }
        findViewById<Button>(R.id.btnExportJson).setOnClickListener {
            exportFile("munshi-backup.json", loadEntriesArray().toString(2))
        }

        navEntry.setOnClickListener { switchTab(0) }
        navWhatsapp.setOnClickListener { switchTab(1) }
        navFiles.setOnClickListener { switchTab(2) }
    }

    private fun setupSpinners() {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val dates = mutableListOf<String>()
        val cal = Calendar.getInstance()
        for (i in 0 until 15) {
            dates.add(sdf.format(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        spDate.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, dates)

        val trades = listOf("Fitter", "Electrician", "Carpenter", "Begari", "Helper", "Mason", "Welder")
        spTrade.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, trades)

        val times = mutableListOf("")
        for (h in 6..22) {
            times.add(String.format("%02d:00", h))
            times.add(String.format("%02d:30", h))
        }
        val timeAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, times)
        spInTime.adapter = timeAdapter
        spOutTime.adapter = timeAdapter
    }

    private fun loadEntriesArray(): JSONArray {
        val raw = getSharedPreferences(prefsName, MODE_PRIVATE).getString(keyEntries, "[]")
        return try { JSONArray(raw) } catch (e: Exception) { JSONArray() }
    }

    private fun saveEntriesArray(arr: JSONArray) {
        getSharedPreferences(prefsName, MODE_PRIVATE).edit().putString(keyEntries, arr.toString()).apply()
    }

    private fun saveEntry() {
        val foreman = etForeman.text.toString().trim()
        if (foreman.isEmpty()) {
            toast("Foreman name zaroori hai")
            return
        }
        val obj = JSONObject().apply {
            put("date", spDate.selectedItem.toString())
            put("foreman", foreman)
            put("mobile", etMobile.text.toString().trim())
            put("trade", spTrade.selectedItem.toString())
            put("area", etArea.text.toString().trim())
            put("skilled", etSkilled.text.toString().toIntOrNull() ?: 0)
            put("unskilled", etUnskilled.text.toString().toIntOrNull() ?: 0)
            put("inTime", spInTime.selectedItem.toString())
            put("outTime", spOutTime.selectedItem.toString())
        }
        val arr = loadEntriesArray()
        arr.put(obj)
        saveEntriesArray(arr)

        etForeman.text.clear()
        etMobile.text.clear()
        etArea.text.clear()
        etSkilled.setText("0")
        etUnskilled.setText("0")

        renderEntries()
        toast("Saved offline!")
    }

    private fun renderEntries() {
        val arr = loadEntriesArray()
        tvCount.text = "${arr.length()} entries"
        if (arr.length() == 0) {
            tvRecentList.text = "Abhi koi entry nahi hai."
        } else {
            val sb = StringBuilder()
            for (i in arr.length() - 1 downTo 0) {
                val e = arr.getJSONObject(i)
                val s = e.optInt("skilled", 0)
                val u = e.optInt("unskilled", 0)
                sb.append("• ${e.optString("foreman")} (${e.optString("trade")}) - ")
                sb.append("S:$s U:$u = ${s + u} | ${e.optString("date")}\n")
                if (e.optString("area").isNotEmpty()) {
                    sb.append("   Area: ${e.optString("area")}\n")
                }
            }
            tvRecentList.text = sb.toString().trim()
        }
        tvWaPreview.text = buildReportText()
    }

    private fun toIsoDate(ddMmYyyy: String): String {
        val parts = ddMmYyyy.split("/")
        return if (parts.size == 3) "${parts[2]}-${parts[1]}-${parts[0]}" else ddMmYyyy
    }

    private fun buildReportText(): String {
        val arr = loadEntriesArray()
        val selectedDate = spDate.selectedItem?.toString() ?: ""
        val isoDate = toIsoDate(selectedDate)

        val sb = StringBuilder()
        sb.append("Daily Manpower Report\n")
        sb.append("Date: $isoDate\n\n")

        var grandSkilled = 0
        var grandUnskilled = 0
        var matchCount = 0

        for (i in 0 until arr.length()) {
            val e = arr.getJSONObject(i)
            if (e.optString("date") == selectedDate) {
                matchCount++
                val foreman = e.optString("foreman").trim()
                val trade = e.optString("trade").trim()
                val skilled = e.optInt("skilled", 0)
                val unskilled = e.optInt("unskilled", 0)
                val area = e.optString("area").trim()
                val rowTotal = skilled + unskilled

                grandSkilled += skilled
                grandUnskilled += unskilled

                sb.append("Foreman: *$foreman*\n")
                if (trade.isNotEmpty()) sb.append("_${trade}_\n")
                sb.append("• Skilled: $skilled, Unskilled: $unskilled = *$rowTotal*\n")
                if (area.isNotEmpty()) sb.append("Area: $area\n")
                sb.append("\n")
            }
        }

        if (matchCount == 0) {
            sb.append("Koi entry nahi mili.\n\n")
        }

        val grandTotal = grandSkilled + grandUnskilled
        sb.append("*Grand Total: $grandTotal* (Skilled: $grandSkilled | Unskilled: $grandUnskilled)")
        return sb.toString().trim()
    }

    private fun buildCsvText(): String {
        val arr = loadEntriesArray()
        val sb = StringBuilder("Date,Foreman,Mobile,Trade,Area,Skilled,Unskilled,Total,InTime,OutTime\n")
        for (i in 0 until arr.length()) {
            val e = arr.getJSONObject(i)
            val s = e.optInt("skilled", 0)
            val u = e.optInt("unskilled", 0)
            sb.append("${e.optString("date")},\"${e.optString("foreman")}\",${e.optString("mobile")},")
            sb.append("${e.optString("trade")},\"${e.optString("area")}\",$s,$u,${s + u},")
            sb.append("${e.optString("inTime")},${e.optString("outTime")}\n")
        }
        return sb.toString()
    }

    private fun shareOnWhatsApp() {
        val report = buildReportText()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, report)
            setPackage("com.whatsapp")
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, report)
            }
            startActivity(Intent.createChooser(fallback, "Share Report"))
        }
    }

    private fun exportFile(fileName: String, content: String) {
        try {
            val dir = getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: filesDir
            val file = File(dir, fileName)
            file.writeText(content)
            toast("Saved: ${file.name}")
        } catch (e: Exception) {
            toast("Export failed: ${e.message}")
        }
    }

    private fun switchTab(index: Int) {
        tabEntry.visibility = if (index == 0) View.VISIBLE else View.GONE
        tabWhatsapp.visibility = if (index == 1) View.VISIBLE else View.GONE
        tabFiles.visibility = if (index == 2) View.VISIBLE else View.GONE

        val active = ContextCompat.getColor(this, R.color.primary)
        val muted = ContextCompat.getColor(this, R.color.text_muted)
        navEntry.setTextColor(if (index == 0) active else muted)
        navWhatsapp.setTextColor(if (index == 1) active else muted)
        navFiles.setTextColor(if (index == 2) active else muted)

        if (index == 1) tvWaPreview.text = buildReportText()
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
