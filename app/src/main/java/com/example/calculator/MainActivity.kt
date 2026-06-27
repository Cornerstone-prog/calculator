package com.example.calculator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.compose.runtime.getValue
import kotlin.math.*
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.calculator.ui.theme.CalculatorTheme

class CalculatorViewModel : ViewModel() {
    var displayText by mutableStateOf("0")
        private set
    var expressionText by mutableStateOf("")
        private set

    private var firstOperand: Double? = null
    private var currentOperator: String? = null
    private var shouldResetDisplay = false

    fun onDigitClick(digit: String) {
        if (digit == "." && displayText.contains(".")) return
        if ((displayText == "0" && digit != ".") || shouldResetDisplay) {
            displayText = digit
            shouldResetDisplay = false
        } else {
            displayText += digit
        }
    }

    fun onTrigClick(function: String) {
        val currentVal = displayText.toDoubleOrNull() ?: return
        val result = when (function) {
            "sin" -> sin(Math.toRadians(currentVal))
            "cos" -> cos(Math.toRadians(currentVal))
            "tan" -> tan(Math.toRadians(currentVal))
            "asin" -> Math.toDegrees(asin(currentVal))
            "acos" -> Math.toDegrees(acos(currentVal))
            "atan" -> Math.toDegrees(atan(currentVal))
            else -> currentVal
        }
        
        // Update expression to include trig function
        if (expressionText.endsWith("=") || expressionText.isEmpty()) {
            expressionText = "$function($displayText)"
        } else {
            // Check if we already have a partial expression like "1 +"
            expressionText = "$expressionText $function($displayText)"
        }
        
        displayText = formatResult(result)
        shouldResetDisplay = true
    }

    fun onOperatorClick(operator: String) {
        val currentVal = displayText.toDoubleOrNull() ?: return
        
        if (shouldResetDisplay && currentOperator != null && !expressionText.endsWith(")")) {
            // Change operator if user clicks another one immediately
            currentOperator = operator
            expressionText = expressionText.substringBeforeLast(" ") + " " + operator
            return
        }

        if (firstOperand == null) {
            firstOperand = currentVal
            expressionText = "$displayText $operator"
        } else if (currentOperator != null) {
            val result = calculate(firstOperand!!, currentOperator!!, currentVal)
            firstOperand = result
            displayText = formatResult(result)
            expressionText = "$expressionText $currentVal $operator"
        }
        
        currentOperator = operator
        shouldResetDisplay = true
    }

    fun onEqualClick() {
        val secondOperand = displayText.toDoubleOrNull() ?: return
        if (firstOperand != null && currentOperator != null) {
            val result = calculate(firstOperand!!, currentOperator!!, secondOperand)
            expressionText = "$expressionText $secondOperand ="
            displayText = formatResult(result)
            firstOperand = null
            currentOperator = null
            shouldResetDisplay = true
        }
    }

    private fun calculate(first: Double, op: String, second: Double): Double {
        return when (op) {
            "+" -> first + second
            "-" -> first - second
            "*" -> first * second
            "/" -> if (second != 0.0) first / second else Double.NaN
            else -> second
        }
    }

    fun onClearClick() {
        displayText = "0"
        expressionText = ""
        firstOperand = null
        currentOperator = null
        shouldResetDisplay = false
    }

    private fun formatResult(result: Double): String {
        if (result.isNaN()) return "Error"
        if (result.isInfinite()) return "Infinity"
        
        // Check if it's an integer
        if (result % 1 == 0.0 && result < 1e12 && result > -1e12) {
            return result.toLong().toString()
        }
        
        // Format to avoid too many decimal places
        val s = "%.8f".format(result).trimEnd('0').trimEnd('.')
        return if (s.length > 12) "%.4e".format(result) else s
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CalculatorTheme {
                val viewModel = remember { CalculatorViewModel() }
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    CalculatorScreen(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = Color(0xFF17171C) // Dark background for modern look
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            // Display Area with improved spacing to prevent overlapping
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = viewModel.expressionText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    fontSize = 28.sp,
                    color = Color(0xFF7C7C7C),
                    textAlign = TextAlign.End,
                    maxLines = 1
                )
                Text(
                    text = viewModel.displayText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    fontSize = 60.sp,
                    fontWeight = FontWeight.Light,
                    color = Color.White,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false
                )
            }

            val buttons = listOf(
                listOf("asin", "acos", "atan", "AC"),
                listOf("sin", "cos", "tan", "/"),
                listOf("7", "8", "9", "*"),
                listOf("4", "5", "6", "-"),
                listOf("1", "2", "3", "+"),
                listOf("0", ".", "=")
            )

            buttons.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { char ->
                        CalculatorButton(
                            text = char,
                            modifier = Modifier
                                .weight(if (char == "0") 2.1f else 1f)
                                .aspectRatio(if (char == "0") 2.1f else 1f),
                            containerColor = when (char) {
                                "AC" -> Color(0xFFA5A5A5)
                                "sin", "cos", "tan", "asin", "acos", "atan" -> Color(0xFF4B4B4B)
                                "=", "/", "*", "-", "+" -> Color(0xFFFF9F0A)
                                else -> Color(0xFF333333)
                            },
                            contentColor = if (char == "AC") Color.Black else Color.White,
                            onClick = {
                                when (char) {
                                    "AC" -> viewModel.onClearClick()
                                    "=" -> viewModel.onEqualClick()
                                    "sin", "cos", "tan", "asin", "acos", "atan" -> viewModel.onTrigClick(char)
                                    "/", "*", "-", "+" -> viewModel.onOperatorClick(char)
                                    else -> viewModel.onDigitClick(char)
                                }
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CalculatorPreview() {
    CalculatorTheme {
        CalculatorScreen(viewModel = CalculatorViewModel())
    }
}

@Composable
fun CalculatorButton(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color,
    contentColor: Color = Color.White,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(
            text = text,
            fontSize = when {
                text.length > 3 -> 16.sp
                text.length > 2 -> 18.sp
                else -> 28.sp
            },
            fontWeight = FontWeight.Medium
        )
    }
}
