package com.example.mcp.server.tools;

import com.example.mcp.server.model.Employee;
import com.example.mcp.server.services.EmployeeService;
import com.example.mcp.server.tools.EmployeeTools.DepartmentSalaryResult;
import com.example.mcp.server.tools.EmployeeTools.EmployeeLookupResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EmployeeToolsTest {

    private final EmployeeTools employeeTools = new EmployeeTools(new EmployeeService());

    @Test
    void shouldReturnAtLeastTenEmployees() {
        List<Employee> all = employeeTools.getAllEmployees();
        assertTrue(all.size() >= 10);
    }

    @Test
    void shouldFindEmployeeByIdAndHandleMissing() {
        EmployeeLookupResult found = employeeTools.getEmployeeById(1);
        assertTrue(found.found());
        assertNotNull(found.employee());
        assertEquals("Salma Benali", found.employee().name());

        EmployeeLookupResult missing = employeeTools.getEmployeeById(999);
        assertFalse(missing.found());
        assertNull(missing.employee());
    }

    @Test
    void shouldSearchAndFilterByDepartment() {
        List<Employee> engineering = employeeTools.getEmployeesByDepartment("engineering");
        assertEquals(4, engineering.size());

        List<Employee> search = employeeTools.searchEmployees("salma", "Engineering");
        assertEquals(1, search.size());
        assertEquals(1, search.get(0).id());
    }

    @Test
    void shouldCalculateAverageSalaryForEngineering() {
        DepartmentSalaryResult result = employeeTools.getAverageSalary("Engineering");
        assertTrue(result.found());
        assertEquals(4, result.employeeCount());
        assertEquals(12500.0, result.averageSalary());
        assertEquals("MAD", result.currency());
    }
}
