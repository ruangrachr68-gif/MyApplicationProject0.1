package com.example.myapplicationproject

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private var currentCount = 0
    private var adminName = ""
    private lateinit var dbHelper: DBHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // เรียกเปิดตัวฐานข้อมูล SQLite ภายในเครื่อง
        dbHelper = DBHelper(this)

        // ผูกตัวแปรหน้าจอที่ 1 (Login)
        val layoutLogin = findViewById<LinearLayout>(R.id.layoutLogin)
        val edtLoginName = findViewById<EditText>(R.id.edtLoginName)
        val btnLoginSubmit = findViewById<Button>(R.id.btnLoginSubmit)

        // ผูกตัวแปรหน้าจอที่ 2 (Main App)
        val layoutMainApp = findViewById<ScrollView>(R.id.layoutMainApp)
        val txtHeaderWelcome = findViewById<TextView>(R.id.txtHeaderWelcome)
        val txtProfileBadge = findViewById<TextView>(R.id.txtProfileBadge)
        val txtCount = findViewById<TextView>(R.id.txtCount)
        val txtLastUpdate = findViewById<TextView>(R.id.txtLastUpdate)
        val txtHistoryLog = findViewById<TextView>(R.id.txtHistoryLog)

        val btnPlus = findViewById<Button>(R.id.btnPlus)
        val btnMinus = findViewById<Button>(R.id.btnMinus)
        val btnReset = findViewById<Button>(R.id.btnReset)

        val edtRunnerName = findViewById<EditText>(R.id.edtRunnerName)
        val edtKm = findViewById<EditText>(R.id.edtKm)
        val edtMeter = findViewById<EditText>(R.id.edtMeter)
        val btnSave = findViewById<Button>(R.id.btnSave)

        // โหลดข้อมูลประวัติทั้งหมดที่บันทึกไว้ในเครื่องมาโชว์ล่วงหน้า
        showDatabaseHistory(txtHistoryLog)

        // ========================================================
        // LOGIC หน้าที่ 1: การล็อกอินเข้าสู่ระบบ (ในฐานะผู้บันทึก/Admin)
        // ========================================================
        btnLoginSubmit.setOnClickListener {
            val adminInput = edtLoginName.text.toString().trim()

            if (adminInput.isEmpty()) {
                Toast.makeText(this, "กรุณากรอกชื่อผู้ดูแลระบบก่อน!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            adminName = adminInput

            // แปลงชื่อเป็นตัวอักษรย่อโปรไฟล์มุมขวาบน (เช่น Admin -> AD)
            val badgeText = if (adminName.length >= 2) {
                adminName.substring(0, 2).uppercase()
            } else {
                adminName.uppercase()
            }

            // แสดงผลชื่อผู้ดูแลระบบบนหัวแอป
            txtHeaderWelcome.text = "ผู้ดูแล: $adminName"
            txtProfileBadge.text = badgeText

            // สลับการมองเห็น: ปิดหน้าล็อกอิน -> เปิดหน้าจอการใช้งานหลักทันที
            layoutLogin.visibility = View.GONE
            layoutMainApp.visibility = View.VISIBLE

            Toast.makeText(this, "ยินดีต้อนรับคุณ $adminName เข้าสู่ระบบ", Toast.LENGTH_SHORT).show()
        }

        // ========================================================
        // LOGIC หน้าที่ 2: ระบบปุ่มกดนับรอบ
        // ========================================================
        btnPlus.setOnClickListener {
            currentCount++
            txtCount.text = currentCount.toString()
        }

        btnMinus.setOnClickListener {
            if (currentCount > 0) {
                currentCount--
                txtCount.text = currentCount.toString()
            }
        }

        btnReset.setOnClickListener {
            currentCount = 0
            txtCount.text = currentCount.toString()
        }

        // ========================================================
        // LOGIC หน้าที่ 2: การบันทึกข้อมูลแบบระบุชื่อผู้วิ่ง (บันทึกใครก็ได้)
        // ========================================================
        btnSave.setOnClickListener {
            val runnerName = edtRunnerName.text.toString().trim()
            val kmStr = edtKm.text.toString()
            val meterStr = edtMeter.text.toString()

            // ดัก Error กรณีที่ผู้ใช้ลืมกรอกชื่อคนที่เราต้องการจะเซฟให้
            if (runnerName.isEmpty()) {
                Toast.makeText(this, "กรุณากรอกชื่อผู้ที่ต้องการบันทึกข้อมูลก่อน!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val km = if (kmStr.isNotEmpty()) kmStr.toDouble() else 0.0
            val meter = if (meterStr.isNotEmpty()) meterStr.toDouble() else 0.0
            val totalTarget = (km * 1000) + meter

            // นำจำนวนค่านับปัจจุบัน คูณด้วยสเต็ป 25.5 เมตรเพื่อหาค่าระยะที่วิ่งได้จริง
            val finalActualDistance = currentCount * 25.5

            val timeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            val currentDateTime = timeFormat.format(Date())

            // คำสั่งเขียนข้อมูลลงฐานข้อมูล SQLite ภายในเครื่องเครื่องถาวร
            val db = dbHelper.writableDatabase
            val values = ContentValues().apply {
                put("name", runnerName) // บันทึกตามชื่อที่เรากรอกในช่อง (จะกรอกชื่อคนอื่น หรือชื่อตัวเองก็ได้)
                put("target", totalTarget)
                put("actual", finalActualDistance)
                put("timestamp", currentDateTime)
            }
            db.insert("runner_table", null, values)

            txtLastUpdate.text = "บันทึกล่าสุดเมื่อ: ${currentDateTime.substring(11)} (${runnerName})"
            Toast.makeText(this, "บันทึกข้อมูลของ $runnerName เรียบร้อยแล้ว!", Toast.LENGTH_SHORT).show()

            // เคลียร์ค่าในช่องต่างๆ (ยกเว้นช่องชื่อเพื่อความสะดวกในการบันทึกซ้ำ) และรีเซ็ตค่าตัวนับ
            edtKm.text.clear()
            edtMeter.text.clear()
            currentCount = 0
            txtCount.text = "0"

            // อัปเดตรีเฟรชกล่องประวัติด้านล่างให้แสดงรายชื่อล่าสุดทันที
            showDatabaseHistory(txtHistoryLog)
        }
    }

    // ฟังก์ชันดึงประวัติทั้งหมดจากฐานข้อมูล SQLite มาเรียงโชว์ด้านล่างหน้าจอ
    private fun showDatabaseHistory(textView: TextView) {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery("SELECT * FROM runner_table ORDER BY id DESC", null)

        if (cursor.count == 0) {
            textView.text = "ยังไม่มีประวัติข้อมูลใดๆ บันทึกไว้ในระบบ"
            cursor.close()
            return
        }

        val textBuilder = StringBuilder()
        while (cursor.moveToNext()) {
            val name = cursor.getString(cursor.getColumnIndexOrThrow("name"))
            val timestamp = cursor.getString(cursor.getColumnIndexOrThrow("timestamp"))
            val target = cursor.getDouble(cursor.getColumnIndexOrThrow("target"))
            val actual = cursor.getDouble(cursor.getColumnIndexOrThrow("actual"))

            textBuilder.append("👤 ชื่อผู้วิ่ง: $name\n")
            textBuilder.append("⏱️ เวลาบันทึก: $timestamp\n")
            textBuilder.append("🎯 เป้าหมาย: $target ม. | 🏃 วิ่งได้จริง: $actual ม.\n")
            textBuilder.append("===============================\n")
        }
        cursor.close()
        textView.text = textBuilder.toString()
    }
}

// คลาสจัดการฐานข้อมูล SQLite (วางต่อท้ายไฟล์เดียวกันได้เลย ไม่แดงแน่นอน)
class DBHelper(context: Context) : SQLiteOpenHelper(context, "RunnerGroupDB.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE runner_table (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, target REAL, actual REAL, timestamp TEXT)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS runner_table")
        onCreate(db)
    }
}