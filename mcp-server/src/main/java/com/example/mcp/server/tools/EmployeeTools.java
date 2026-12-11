package com.example.mcp.server.tools;

import com.example.mcp.server.model.Employee;
import com.example.mcp.server.services.EmployeeService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Employee Management MCP Tools.
 *
 * <h3>Teaching Guide (How this tool works in MCP + Gemini)</h3>
 * <ul>
 *   <li><b>What it does:</b> Queries an in-memory directory of 12 fictional employees
 *       (list all, lookup by ID, search by name/department, filter by department, and compute
 *       average salary).</li>
 *   <li><b>How it is registered:</b> Managed as a Spring {@code @Component} and exposed through
 *       {@code MethodToolCallbackProvider} in {@code McpServerConfig}.</li>
 *   <li><b>How MCP exposes it:</b> Each {@code @Tool} method becomes an MCP tool entry with an
 *       auto-generated JSON Schema describing its parameters (e.g., {@code id}, {@code name},
 *       {@code department}).</li>
 *   <li><b>How the client discovers it:</b> The MCP Client calls {@code tools/list} over STDIO
 *       and registers all 5 employee tools with Spring AI's {@code ChatClient}.</li>
 *   <li><b>How Gemini decides to invoke it:</b> When the user asks about employees, salaries,
 *       or departments, Gemini matches the intent to the tool descriptions and emits a
 *       {@code tools/call} request (potentially chaining multiple calls in one turn).</li>
 *   <li><b>How the result is returned:</b> Structured Java records/lists are serialized to JSON
 *       over STDOUT and passed back to Gemini as the tool observation.</li>
 * </ul>
 */
@Component
public class EmployeeTools {

    private final EmployeeService employeeService;

    public EmployeeTools(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    public record EmployeeLookupResult(boolean found, Employee employee, String message) {
    }

    public record DepartmentSalaryResult(
            boolean found,
            String department,
            int employeeCount,
            Double averageSalary,
            String currency,
            String message
    ) {
    }

    @Tool(name = "get_all_employees", description = "Retrieve the complete list of all employees in the company.")
    public List<Employee> getAllEmployees() {
        return employeeService.findAll();
    }

    @Tool(name = "get_employee_by_id", description = "Retrieve a single employee by their numeric employee ID.")
    public EmployeeLookupResult getEmployeeById(
            @ToolParam(description = "Numeric employee ID (for example, 1)") int id) {
        if (id <= 0) {
            return new EmployeeLookupResult(false, null, "Employee ID must be a positive integer.");
        }
        Optional<Employee> employee = employeeService.findById(id);
        return employee
                .map(value -> new EmployeeLookupResult(true, value, "Employee found."))
                .orElseGet(() -> new EmployeeLookupResult(false, null, "No employee found with ID " + id + "."));
    }

    @Tool(name = "search_employees", description = "Search employees by optional partial name and/or exact department name.")
    public List<Employee> searchEmployees(
            @ToolParam(description = "Partial employee name to match (case-insensitive), or empty string", required = false) String name,
            @ToolParam(description = "Department name to filter by (e.g., Engineering, Product, Design, HR, Finance), or empty string", required = false) String department) {
        return employeeService.search(name, department);
    }

    @Tool(name = "get_employees_by_department", description = "List all employees belonging to a specific department.")
    public List<Employee> getEmployeesByDepartment(
            @ToolParam(description = "Department name (e.g., Engineering, Product, Design, HR, Finance)") String department) {
        return employeeService.findByDepartment(department);
    }

    @Tool(name = "get_average_salary", description = "Calculate the average monthly salary (in MAD) for a specific department, or across all employees if department is omitted.")
    public DepartmentSalaryResult getAverageSalary(
            @ToolParam(description = "Department name (e.g., Engineering), or leave empty for company-wide average", required = false) String department) {
        String scope = (department == null || department.isBlank()) ? "All Departments" : department.trim();
        List<Employee> matches = (department == null || department.isBlank())
                ? employeeService.findAll()
                : employeeService.findByDepartment(department);

        Optional<Double> avg = employeeService.calculateAverageSalary(department);
        if (avg.isEmpty()) {
            return new DepartmentSalaryResult(false, scope, 0, null, "MAD",
                    "No employees found for department: " + scope);
        }

        double rounded = Math.round(avg.get() * 100.0) / 100.0;
        return new DepartmentSalaryResult(true, scope, matches.size(), rounded, "MAD",
                "Calculated average salary for " + matches.size() + " employee(s) in " + scope + ".");
    }
}
