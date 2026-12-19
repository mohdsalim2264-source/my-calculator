
package com.example.mycalculator

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.math.BigDecimal
import java.math.RoundingMode

class MainActivity : Activity() {

    private lateinit var display: TextView
    private lateinit var history: TextView
    private var expression = ""
    private var evaluated = false

    private val bg = Color.rgb(16, 19, 28)
    private val panel = Color.rgb(25, 30, 43)
    private val purple = Color.rgb(139, 124, 255)
    private val white = Color.WHITE
    private val muted = Color.rgb(145, 153, 172)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        createUI()
    }

    private fun createUI() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 30, 22, 20)
            setBackgroundColor(bg)
        }

        val title = TextView(this).apply {
            text = "MY CALCULATOR"
            textSize = 18f
            setTextColor(purple)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        root.addView(title)

        val displayArea = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.BOTTOM or Gravity.END
            setPadding(5, 20, 5, 25)
        }

        history = TextView(this).apply {
            textSize = 22f
            setTextColor(muted)
            gravity = Gravity.END
        }

        display = TextView(this).apply {
            text = "0"
            textSize = 48f
            setTextColor(white)
            gravity = Gravity.END
            typeface = Typeface.DEFAULT
            maxLines = 1
        }

        displayArea.addView(history)
        displayArea.addView(display)

        root.addView(displayArea,
            LinearLayout.LayoutParams(
                -1, 0, 1f
            )
        )

        val keys = listOf(
            listOf("AC", "⌫", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "−"),
            listOf("1", "2", "3", "+"),
            listOf("±", "0", ".", "=")
        )

        val grid = GridLayout(this).apply {
            columnCount = 4
            rowCount = 5
        }

        keys.forEachIndexed { r, row ->
            row.forEachIndexed { c, key ->
                val button = Button(this).apply {
                    text = key
                    textSize = 22f
                    isAllCaps = false
                    typeface = Typeface.DEFAULT_BOLD

                    setTextColor(
                        if (key in listOf("+", "−", "×", "÷", "%", "AC", "⌫", "±"))
                            purple else white
                    )

                    background = GradientDrawable().apply {
                        setColor(
                            when (key) {
                                "=" -> purple
                                "+", "−", "×", "÷", "%", "AC", "⌫", "±" ->
                                    Color.rgb(48, 43, 78)
                                else -> panel
                            }
                        )
                        cornerRadius = 28f
                    }

                    setOnClickListener { onKey(key) }
                }

                val params = GridLayout.LayoutParams(
                    GridLayout.spec(r, 1f),
                    GridLayout.spec(c, 1f)
                ).apply {
                    width = 0
                    height = 66.dp()
                    setMargins(5.dp(), 5.dp(), 5.dp(), 5.dp())
                }

                grid.addView(button, params)
            }
        }

        root.addView(grid,
            LinearLayout.LayoutParams(-1, 370.dp())
        )

        setContentView(root)
    }

    private fun onKey(key: String) {
        when (key) {
            "AC" -> {
                expression = ""
                history.text = ""
                evaluated = false
            }

            "⌫" -> {
                expression = expression.dropLast(1)
                evaluated = false
            }

            "=" -> calculate()

            "±" -> {
                if (expression.isNotEmpty()) {
                    expression = if (expression.startsWith("-"))
                        expression.drop(1) else "-$expression"
                }
            }

            else -> {
                if (evaluated && (key.firstOrNull()?.isDigit() == true || key == ".")) {
                    expression = ""
                }
                evaluated = false

                val value = when (key) {
                    "÷" -> "/"
                    "×" -> "*"
                    "−" -> "-"
                    else -> key
                }

                if (value in listOf("+", "-", "*", "/")) {
                    if (expression.isEmpty()) {
                        if (value == "-") expression = "-"
                    } else if (expression.last().toString() in
                        listOf("+", "-", "*", "/")) {
                        expression = expression.dropLast(1) + value
                    } else {
                        expression += value
                    }
                } else if (value == "%") {
                    expression += "%"
                } else if (value == ".") {
                    val current = expression.takeLastWhile {
                        it.isDigit() || it == '.'
                    }
                    if (!current.contains(".")) {
                        expression += if (current.isEmpty()) "0." else "."
                    }
                } else {
                    expression += value
                }
            }
        }
        updateDisplay()
    }

    private fun calculate() {
        if (expression.isEmpty()) return

        try {
            val result = Parser(expression).parse()
            val answer = BigDecimal(result.toString())
                .setScale(8, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString()

            history.text = expression
                .replace("*", "×")
                .replace("/", "÷") + " ="

            expression = answer
            display.text = answer
            evaluated = true

        } catch (_: Exception) {
            display.text = "Error"
            evaluated = true
        }
    }

    private fun updateDisplay() {
        history.text = ""
        display.text = if (expression.isEmpty()) "0"
        else expression.replace("*", "×").replace("/", "÷")
    }

    private fun Int.dp(): Int =
        (this * resources.displayMetrics.density).toInt()

    private class Parser(private val input: String) {
        private var pos = 0

        fun parse(): Double {
            val result = expression()
            if (pos != input.length || !result.isFinite()) {
                throw IllegalArgumentException()
            }
            return result
        }

        private fun expression(): Double {
            var value = term()
            while (pos < input.length) {
                when (input[pos]) {
                    '+' -> { pos++; value += term() }
                    '-' -> { pos++; value -= term() }
                    else -> return value
                }
            }
            return value
        }

        private fun term(): Double {
            var value = factor()
            while (pos < input.length) {
                when (input[pos]) {
                    '*' -> { pos++; value *= factor() }
                    '/' -> {
                        pos++
                        val divisor = factor()
                        if (divisor == 0.0) throw ArithmeticException()
                        value /= divisor
                    }
                    '%' -> { pos++; value /= 100.0 }
                    else -> return value
                }
            }
            return value
        }

        private fun factor(): Double {
            if (pos >= input.length) throw IllegalArgumentException()

            if (input[pos] == '-') {
                pos++
                return -factor()
            }

            if (input[pos] == '+') {
                pos++
                return factor()
            }

            val start = pos
            var dots = 0

            while (pos < input.length &&
                (input[pos].isDigit() || input[pos] == '.')) {
                if (input[pos] == '.') dots++
                if (dots > 1) throw IllegalArgumentException()
                pos++
            }

            if (start == pos) throw IllegalArgumentException()
            return input.substring(start, pos).toDouble()
        }
    }
}
