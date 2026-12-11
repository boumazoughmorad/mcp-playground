package com.example.mcp.server.tools;

import com.example.mcp.server.tools.CalculatorTools.CalculationResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CalculatorToolsTest {

    private final CalculatorTools calculatorTools = new CalculatorTools();

    @Test
    void shouldAddSubtractMultiplyDivide() {
        CalculationResult add = calculatorTools.add(12, 8);
        assertTrue(add.success());
        assertEquals(20.0, add.result());

        CalculationResult sub = calculatorTools.subtract(12, 8);
        assertTrue(sub.success());
        assertEquals(4.0, sub.result());

        CalculationResult mul = calculatorTools.multiply(6, 7);
        assertTrue(mul.success());
        assertEquals(42.0, mul.result());

        CalculationResult div = calculatorTools.divide(20, 4);
        assertTrue(div.success());
        assertEquals(5.0, div.result());
    }

    @Test
    void shouldHandleDivisionByZeroGracefully() {
        CalculationResult result = calculatorTools.divide(10, 0);
        assertFalse(result.success());
        assertNull(result.result());
        assertNotNull(result.error());
        assertTrue(result.error().toLowerCase().contains("zero"));
    }

    @Test
    void shouldRejectNaNAndInfinity() {
        CalculationResult nanResult = calculatorTools.add(Double.NaN, 1);
        assertFalse(nanResult.success());
        assertNotNull(nanResult.error());

        CalculationResult infResult = calculatorTools.multiply(Double.POSITIVE_INFINITY, 2);
        assertFalse(infResult.success());
        assertNotNull(infResult.error());
    }
}
