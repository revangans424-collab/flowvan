package com.example

import com.example.overlay.evaluateCalculatorExpression
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun calculatorExpression_handlesPrecedenceAndOperators() {
    assertEquals("14", evaluateCalculatorExpression("2+3×4"))
    assertEquals("2.5", evaluateCalculatorExpression("5÷2"))
    assertEquals("110", evaluateCalculatorExpression("100+10%"))
    assertEquals("Error", evaluateCalculatorExpression("5÷0"))
  }
}
