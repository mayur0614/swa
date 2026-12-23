package com.swa.workalloc.report;

import com.swa.workalloc.account.AccountStatus;
import com.swa.workalloc.account.LoginAccount;
import com.swa.workalloc.account.LoginAccountRepository;
import com.swa.workalloc.allocation.Allocation;
import com.swa.workalloc.allocation.AllocationRepository;
import com.swa.workalloc.common.ApiException;
import com.swa.workalloc.employee.Employee;
import com.swa.workalloc.employee.EmployeeRepository;
import com.swa.workalloc.faculty.Faculty;
import com.swa.workalloc.faculty.FacultyRepository;
import com.swa.workalloc.task.Task;
import com.swa.workalloc.task.TaskRepository;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Builds the Excel report: one row per allocation, a per-employee summary and the employee details. */
@Service
public class ReportService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private final TaskRepository tasks;
    private final AllocationRepository allocations;
    private final EmployeeRepository employees;
    private final FacultyRepository faculty;
    private final LoginAccountRepository accounts;

    public ReportService(TaskRepository tasks, AllocationRepository allocations, EmployeeRepository employees,
                         FacultyRepository faculty, LoginAccountRepository accounts) {
        this.tasks = tasks;
        this.allocations = allocations;
        this.employees = employees;
        this.faculty = faculty;
        this.accounts = accounts;
    }

    /** allocation is null for a task that nobody has been given. */
    private record Line(Task task, Allocation allocation, String result) {
    }

    @Transactional(readOnly = true)
    public byte[] excel(Long organizationId, ReportFilter filter) {
        if (filter.from() != null && filter.to() != null && filter.to().isBefore(filter.from())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "to: must not be before from.");
        }
        List<Employee> people = employees.findByOrganizationIdOrderByFullNameAsc(organizationId).stream()
                .filter(e -> filter.employeeId() == null || e.getId().equals(filter.employeeId()))
                .toList();
        if (filter.employeeId() != null && people.isEmpty()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Employee not found.");
        }
        Map<Long, Employee> byId = people.stream().collect(Collectors.toMap(Employee::getId, Function.identity()));
        Map<Long, String> facultyNames = faculty.findByOrganizationIdOrderByFullNameAsc(organizationId).stream()
                .collect(Collectors.toMap(Faculty::getId, Faculty::getFullName));
        List<Line> lines = lines(organizationId, filter);

        try (XSSFWorkbook book = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle header = book.createCellStyle();
            Font bold = book.createFont();
            bold.setBold(true);
            header.setFont(bold);
            CellStyle date = book.createCellStyle();
            date.setDataFormat(book.createDataFormat().getFormat("dd-mmm-yyyy hh:mm"));

            Sheet taskSheet = sheet(book, header, "Tasks", "Task ID", "Title", "Description", "Work type",
                    "Faculty", "Employee", "Start", "Due", "Assigned", "Accepted", "Completed", "Rejected",
                    "Reject reason", "Result");
            for (Line line : lines) {
                Task t = line.task();
                Allocation a = line.allocation();
                Employee e = a == null ? null : byId.get(a.getEmployeeId());
                row(taskSheet, date, t.getId(), t.getTitle(), t.getDescription(), t.getWorkType().name(),
                        t.getFacultyId() == null ? null : facultyNames.get(t.getFacultyId()),
                        e == null ? null : e.getFullName(), t.getStartAt(), t.getDueAt(),
                        a == null ? null : a.getAllocatedAt(), a == null ? null : a.getAcceptedAt(),
                        a == null ? null : a.getCompletedAt(), a == null ? null : a.getRejectedAt(),
                        a == null ? null : a.getRejectReason(), line.result());
            }

            Sheet summary = sheet(book, header, "Summary", "Employee", "Given", "Completed on time",
                    "Completed late", "Not completed", "Of which overdue", "Rejected");
            for (Employee e : people) {
                List<String> results = lines.stream()
                        .filter(l -> l.allocation() != null && l.allocation().getEmployeeId().equals(e.getId()))
                        .map(Line::result).toList();
                long onTime = count(results, "Completed on time");
                long late = count(results, "Completed late");
                long rejected = count(results, "Rejected");
                row(summary, date, e.getFullName(), results.size(), onTime, late,
                        results.size() - onTime - late - rejected, count(results, "Overdue"), rejected);
            }

            Map<Long, LoginAccount> logins = accounts
                    .findAllById(people.stream().map(Employee::getAccountId).toList())
                    .stream().collect(Collectors.toMap(LoginAccount::getId, Function.identity()));
            Sheet details = sheet(book, header, "Employees", "Name", "Email", "Date of birth", "Age",
                    "Heavy work", "Light work", "Availability", "Work state", "Account");
            for (Employee e : people) {
                LoginAccount login = logins.get(e.getAccountId());
                row(details, date, e.getFullName(), login.getEmail(), e.getDateOfBirth().toString(), e.getAge(),
                        e.isCanHeavy() ? "Yes" : "No", e.isCanLight() ? "Yes" : "No",
                        e.getAvailability().name(), e.getWorkState().name(),
                        login.getStatus() == AccountStatus.ACTIVE ? "Active" : "Disabled");
            }

            book.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private List<Line> lines(Long organizationId, ReportFilter filter) {
        List<Task> all = tasks.findByOrganizationIdOrderByIdDesc(organizationId);
        Map<Long, List<Allocation>> byTask = allocations.findByTaskIdIn(all.stream().map(Task::getId).toList())
                .stream().collect(Collectors.groupingBy(Allocation::getTaskId));
        Instant now = Instant.now();
        List<Line> lines = new ArrayList<>();
        for (Task task : all) {
            if (filter.facultyId() != null && !filter.facultyId().equals(task.getFacultyId())) {
                continue;
            }
            List<Allocation> mine = byTask.getOrDefault(task.getId(), List.of());
            for (Allocation a : mine) {
                add(lines, filter, new Line(task, a, result(task, a, now)));
            }
            if (mine.stream().noneMatch(a -> a.getRejectedAt() == null)) {
                add(lines, filter, new Line(task, null, "Not assigned"));
            }
        }
        return lines;
    }

    private String result(Task task, Allocation a, Instant now) {
        if (a.getRejectedAt() != null) {
            return "Rejected";
        }
        Instant due = task.getDueAt();
        if (a.getCompletedAt() != null) {
            return due != null && a.getCompletedAt().isAfter(due) ? "Completed late" : "Completed on time";
        }
        if (due != null && now.isAfter(due)) {
            return "Overdue";
        }
        return a.getAcceptedAt() == null ? "Awaiting response" : "In progress";
    }

    private void add(List<Line> lines, ReportFilter filter, Line line) {
        Allocation a = line.allocation();
        if (filter.employeeId() != null && (a == null || !a.getEmployeeId().equals(filter.employeeId()))) {
            return;
        }
        boolean wanted = switch (filter.outcome()) {
            case ALL -> true;
            case COMPLETED -> line.result().startsWith("Completed");
            case NOT_COMPLETED -> !line.result().startsWith("Completed") && !line.result().equals("Rejected");
            case OVERDUE -> line.result().equals("Overdue");
            case REJECTED -> line.result().equals("Rejected");
        };
        if (!wanted || !inRange(line, filter)) {
            return;
        }
        lines.add(line);
    }

    private boolean inRange(Line line, ReportFilter filter) {
        if (filter.from() == null && filter.to() == null) {
            return true;
        }
        Task t = line.task();
        Allocation a = line.allocation();
        Instant when = switch (filter.dateField()) {
            case START -> t.getStartAt() != null ? t.getStartAt() : t.getCreatedAt();
            case DUE -> t.getDueAt();
            case ASSIGNED -> a == null ? null : a.getAllocatedAt();
            case COMPLETED -> a == null ? null : a.getCompletedAt();
        };
        if (when == null) {
            return false;
        }
        LocalDate day = LocalDate.ofInstant(when, ZONE);
        return (filter.from() == null || !day.isBefore(filter.from()))
                && (filter.to() == null || !day.isAfter(filter.to()));
    }

    private static long count(List<String> results, String value) {
        return results.stream().filter(value::equals).count();
    }

    // Fixed column widths: automatic sizing needs fonts that a server image may not have.
    private static Sheet sheet(XSSFWorkbook book, CellStyle header, String name, String... titles) {
        Sheet sheet = book.createSheet(name);
        Row row = sheet.createRow(0);
        for (int i = 0; i < titles.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(titles[i]);
            cell.setCellStyle(header);
            sheet.setColumnWidth(i, 20 * 256);
        }
        sheet.createFreezePane(0, 1);
        sheet.setAutoFilter(new CellRangeAddress(0, 0, 0, titles.length - 1));
        return sheet;
    }

    private static void row(Sheet sheet, CellStyle date, Object... values) {
        Row row = sheet.createRow(sheet.getLastRowNum() + 1);
        for (int i = 0; i < values.length; i++) {
            Cell cell = row.createCell(i);
            if (values[i] instanceof Instant instant) {
                cell.setCellValue(LocalDateTime.ofInstant(instant, ZONE));
                cell.setCellStyle(date);
            } else if (values[i] instanceof Number number) {
                cell.setCellValue(number.doubleValue());
            } else if (values[i] != null) {
                cell.setCellValue(values[i].toString());
            }
        }
    }
}
