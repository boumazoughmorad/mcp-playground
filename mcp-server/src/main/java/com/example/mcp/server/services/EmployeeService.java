package com.example.mcp.server.services;

import com.example.mcp.server.model.Employee;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * In-memory employee directory service with 12 fictional employees across 5 departments.
 *
 * <p>Notice that the 4 Engineering employees have salaries of 10,000, 12,000, 13,000,
 * and 15,000 MAD, yielding an exact average of 12,500.00 MAD.</p>
 */
@Service
public class EmployeeService {

    private final List<Employee> employees = List.of(
            new Employee(1, "Salma Benali", "Engineering", "Senior Java Engineer", 15000.0, "MAD", "Casablanca", "2022-03-15"),
            new Employee(2, "Youssef El Amrani", "Engineering", "AI Platform Engineer", 13000.0, "MAD", "Rabat", "2023-01-10"),
            new Employee(3, "Amina Idrissi", "Engineering", "Backend Developer", 12000.0, "MAD", "Casablanca", "2023-07-01"),
            new Employee(4, "Omar Tazi", "Engineering", "Junior Software Engineer", 10000.0, "MAD", "Casablanca", "2024-09-02"),
            new Employee(5, "Kenza Berrada", "Product", "Lead Product Manager", 16000.0, "MAD", "Casablanca", "2021-11-20"),
            new Employee(6, "Mehdi Chraibi", "Product", "Technical Product Analyst", 11500.0, "MAD", "Rabat", "2024-02-12"),
            new Employee(7, "Nadia Fassi", "Design", "Senior UI/UX Designer", 12500.0, "MAD", "Casablanca", "2022-06-05"),
            new Employee(8, "Tariq Alaoui", "Design", "Product Designer", 10500.0, "MAD", "Rabat", "2024-04-18"),
            new Employee(9, "Hajar Zemmouri", "HR", "People Operations Manager", 11000.0, "MAD", "Casablanca", "2021-08-09"),
            new Employee(10, "Rachid Ouazzani", "HR", "Talent Acquisition Specialist", 9000.0, "MAD", "Rabat", "2023-10-14"),
            new Employee(11, "Sara Kettani", "Finance", "Finance Controller", 14000.0, "MAD", "Casablanca", "2022-01-24"),
            new Employee(12, "Karim Benjelloun", "Finance", "Payroll & Compliance Analyst", 9500.0, "MAD", "Casablanca", "2024-05-06")
    );

    public List<Employee> findAll() {
        return employees;
    }

    public Optional<Employee> findById(int id) {
        return employees.stream()
                .filter(e -> e.id() == id)
                .findFirst();
    }

    public List<Employee> findByDepartment(String department) {
        if (department == null || department.isBlank()) {
            return List.of();
        }
        String normalized = department.trim().toLowerCase(Locale.ROOT);
        return employees.stream()
                .filter(e -> e.department().toLowerCase(Locale.ROOT).equals(normalized))
                .toList();
    }

    public List<Employee> search(String name, String department) {
        String nameFilter = (name == null) ? "" : name.trim().toLowerCase(Locale.ROOT);
        String deptFilter = (department == null) ? "" : department.trim().toLowerCase(Locale.ROOT);

        return employees.stream()
                .filter(e -> nameFilter.isEmpty() || e.name().toLowerCase(Locale.ROOT).contains(nameFilter))
                .filter(e -> deptFilter.isEmpty() || e.department().toLowerCase(Locale.ROOT).equals(deptFilter))
                .toList();
    }

    public Optional<Double> calculateAverageSalary(String department) {
        List<Employee> matches = (department == null || department.isBlank())
                ? employees
                : findByDepartment(department);

        if (matches.isEmpty()) {
            return Optional.empty();
        }

        double avg = matches.stream()
                .mapToDouble(Employee::salary)
                .average()
                .orElse(0.0);
        return Optional.of(avg);
    }
}
