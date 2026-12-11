package com.example.mcp.server.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

/**
 * Calculator MCP Tools.
 *
 * <h3>Teaching Guide (How this tool works in MCP + Gemini)</h3>
 * <ul>
 *   <li><b>What it does:</b> Performs validated arithmetic ({@code add}, {@code subtract},
 *       {@code multiply}, {@code divide}) and returns structured JSON results.</li>
 *   <li><b>How it is registered:</b> Spring scans this {@code @Component} and passes it into
 *       {@code MethodToolCallbackProvider} in {@code McpServerConfig}.</li>
 *   <li><b>How MCP exposes it:</b> Spring AI MCP Server inspects {@code @Tool} and
 *       {@code @ToolParam} annotations, generates a JSON Schema for each method, and serves them
 *       over STDIO in response to JSON-RPC {@code tools/list}.</li>
 *   <li><b>How the client discovers it:</b> On startup, {@code spring-ai-starter-mcp-client}
 *       calls {@code tools/list} and wraps each tool into a Spring AI {@code ToolCallback}.</li>
 *   <li><b>How Gemini decides to invoke it:</b> Gemini receives the tool names, descriptions, and
 *       parameter schemas in its prompt metadata. When a user asks a math question, Gemini emits a
 *       structured function-call request instead of guessing.</li>
 *   <li><b>How the result is returned:</b> Spring AI routes the call over STDIO ({@code tools/call}),
 *       this Java method executes, Jackson serializes {@link CalculationResult} to JSON, and
 *       Spring AI feeds that JSON back to Gemini to formulate the final answer.</li>
 * </ul>
 */
@Component
public class CalculatorTools {

    public record CalculationResult(
            boolean success,
            String operation,
            double a,
            double b,
            Double result,
            String error
    ) {
        public static CalculationResult ok(String operation, double a, double b, double result) {
            return new CalculationResult(true, operation, a, b, result, null);
        }

        public static CalculationResult fail(String operation, double a, double b, String error) {
            return new CalculationResult(false, operation, a, b, null, error);
        }
    }

    @Tool(name = "add", description = "Add two numbers (a + b) and return a structured calculation result.")
    public CalculationResult add(
            @ToolParam(description = "First number") double a,
            @ToolParam(description = "Second number") double b) {
        String validationError = validateFinite("add", a, b);
        if (validationError != null) {
            return CalculationResult.fail("add", a, b, validationError);
        }
        return CalculationResult.ok("add", a, b, a + b);
    }

    @Tool(name = "subtract", description = "Subtract the second number from the first (a - b) and return a structured calculation result.")
    public CalculationResult subtract(
            @ToolParam(description = "Number to subtract from") double a,
            @ToolParam(description = "Number to subtract") double b) {
        String validationError = validateFinite("subtract", a, b);
        if (validationError != null) {
            return CalculationResult.fail("subtract", a, b, validationError);
        }
        return CalculationResult.ok("subtract", a, b, a - b);
    }

    @Tool(name = "multiply", description = "Multiply two numbers (a * b) and return a structured calculation result.")
    public CalculationResult multiply(
            @ToolParam(description = "First factor") double a,
            @ToolParam(description = "Second factor") double b) {
        String validationError = validateFinite("multiply", a, b);
        if (validationError != null) {
            return CalculationResult.fail("multiply", a, b, validationError);
        }
        return CalculationResult.ok("multiply", a, b, a * b);
    }

    @Tool(name = "divide", description = "Divide the first number by the second (a / b). Safely handles division by zero.")
    public CalculationResult divide(
            @ToolParam(description = "Dividend (numerator)") double a,
            @ToolParam(description = "Divisor (denominator, must not be zero)") double b) {
        String validationError = validateFinite("divide", a, b);
        if (validationError != null) {
            return CalculationResult.fail("divide", a, b, validationError);
        }
        if (b == 0.0) {
            return CalculationResult.fail("divide", a, b, "Division by zero is not allowed.");
        }
        return CalculationResult.ok("divide", a, b, a / b);
    }

    private String validateFinite(String operation, double a, double b) {
        if (Double.isNaN(a) || Double.isInfinite(a) || Double.isNaN(b) || Double.isInfinite(b)) {
            return "Inputs for '" + operation + "' must be finite numbers (not NaN or Infinity).";
        }
        return null;
    }
}
