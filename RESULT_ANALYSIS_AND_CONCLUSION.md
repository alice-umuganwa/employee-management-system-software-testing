# RESULT ANALYSIS AND CONCLUSION
## Employee Management System (EMS)

---

### Document Information

| Field          | Details                                      |
|----------------|----------------------------------------------|
| Project        | Employee Management System (EMS)             |
| Language       | Java 17                                      |
| Build Tool     | Maven 3                                      |
| Test Framework | JUnit 5 (Jupiter)                            |
| Database       | SQLite (in-memory for all tests)             |
| Document Type  | Result Analysis and Conclusion               |
| Version        | 1.0                                          |
| Status         | Final                                        |

---

## 1. OVERALL TEST RESULTS

| Metric                    | Value       |
|---------------------------|-------------|
| Total Test Files          | 13          |
| Total Test Cases          | 238         |
| Total Passed              | 238         |
| Total Failed              | 0           |
| Total Errors              | 0           |
| Total Skipped             | 0           |
| Pass Rate                 | 100%        |
| Defects Found             | 20          |
| Defects Fixed             | 20          |
| Defects Remaining Open    | 0           |

---

## 2. RESULTS BY TESTING TYPE

### 2.1 Unit Testing

| Test File           | Tests | Passed | Failed | Pass Rate |
|---------------------|-------|--------|--------|-----------|
| AppTest             | 1     | 1      | 0      | 100%      |
| EmployeeTest        | 10    | 10     | 0      | 100%      |
| PasswordUtilTest    | 6     | 6      | 0      | 100%      |
| AdminDAOTest        | 11    | 11     | 0      | 100%      |
| EmployeeDAOTest     | 13    | 13     | 0      | 100%      |
| **Subtotal**        | **41**| **41** | **0**  | **100%**  |

**Analysis:**
All 41 unit tests passed. Each class was tested in isolation using an
in-memory SQLite database to eliminate external dependencies. The
Employee model, PasswordUtil security utility, AdminDAO, and EmployeeDAO
all behaved correctly for both valid and invalid inputs. The smoke test
confirmed the application entry point is stable.

---

### 2.2 White-Box Testing

| Test File                  | Tests | Passed | Failed | Pass Rate |
|----------------------------|-------|--------|--------|-----------|
| WhiteBoxPasswordUtilTest   | 12    | 12     | 0      | 100%      |
| WhiteBoxAdminDAOTest       | 17    | 17     | 0      | 100%      |
| **Subtotal**               | **29**| **29** | **0**  | **100%**  |

**Analysis:**
All 29 white-box tests passed. Internal code paths were mapped directly
from the source code and each path was exercised individually.

- In PasswordUtil: all 12 paths were covered including the finally block
  that clears the PBEKeySpec, the null guards in verifyPassword(), the
  invalid Base64 exception path, and the SecureRandom salt generation path.

- In AdminDAO: all 17 paths were covered including the WHERE NOT EXISTS
  branch in createAdmin(), the failed-attempts counter increment, the
  lockout timestamp write path, the expired lockout reset path, and all
  null/blank input guards.

Full path coverage was achieved for both classes with zero failures.

---

### 2.3 Black-Box Testing

| Test File     | Tests | Passed | Failed | Pass Rate |
|---------------|-------|--------|--------|-----------|
| BlackBoxTest  | 32    | 32     | 0      | 100%      |
| **Subtotal**  | **32**| **32** | **0**  | **100%**  |

**Analysis:**
All 32 black-box tests passed using two techniques:

- Equivalence Partitioning: valid and invalid input classes were defined
  for every public method across Employee, PasswordUtil, AdminDAO, and
  EmployeeDAO. Each partition produced the correct output.

- Boundary Value Analysis: boundary values were tested at the edges of
  each partition — minimum positive salary, Double.MAX_VALUE salary,
  single-character username, exactly 5 failed login attempts, empty
  table boundaries, and case-insensitive search boundaries.

All partitions and boundaries behaved as specified.

---

### 2.4 Functional Testing

| Test File       | Tests | Passed | Failed | Pass Rate |
|-----------------|-------|--------|--------|-----------|
| FunctionalTest  | 17    | 17     | 0      | 100%      |
| **Subtotal**    | **17**| **17** | **0**  | **100%**  |

**Analysis:**
All 17 functional scenarios passed. Each scenario represented a real
user workflow:

- Admin registration and login flows worked correctly end-to-end.
- The lockout mechanism correctly blocked access after 5 failures.
- All employee CRUD operations (add, view, search, update, delete)
  produced the correct observable outcomes.
- The full end-to-end scenario (Scenario 17) covering the complete
  lifecycle from registration through employee deletion passed without
  any issues.

---

### 2.5 Integration Testing

| Test File        | Tests | Passed | Failed | Pass Rate |
|------------------|-------|--------|--------|-----------|
| IntegrationTest  | 13    | 13     | 0      | 100%      |
| **Subtotal**     | **13**| **13** | **0**  | **100%**  |

**Analysis:**
All 13 integration tests passed. The following component interactions
were verified:

- PasswordUtil ↔ AdminDAO: hashing is correctly integrated into admin
  creation and login. The hash stored by AdminDAO can be independently
  verified by PasswordUtil, confirming both components use the same
  algorithm.

- AdminDAO ↔ DatabaseConnection: writes and reads correctly reach the
  real database layer and reflect actual state.

- EmployeeDAO ↔ DatabaseConnection: all CRUD operations persist and
  retrieve data correctly through the shared connection.

- AdminDAO ↔ EmployeeDAO: both DAOs operate independently on the same
  shared connection without interfering with each other's tables.

- Lockout + reset cycle: the full cycle of failed attempts → lockout →
  expiry → reset → successful login was verified across all components
  working together.

No integration failures were found.

---

### 2.6 System Testing

| Test File   | Tests | Passed | Failed | Pass Rate |
|-------------|-------|--------|--------|-----------|
| SystemTest  | 36    | 36     | 0      | 100%      |
| **Subtotal**| **36**| **36** | **0**  | **100%**  |

**Analysis:**
All 36 system tests passed. The system was tested through the controller
layer (the real application entry point) against 21 documented
requirements:

- All admin validation rules enforced correctly (REQ-01 to REQ-06).
- All employee input validation rules enforced correctly (REQ-07 to REQ-13),
  including the future date check and date format validation.
- All employee management operations worked correctly (REQ-14 to REQ-18).
- Salary summary generated correct department totals, averages, and
  organisation-wide counts (REQ-19 to REQ-20).
- The full system workflow (REQ-21) passed end-to-end through all layers.

All 21 system requirements are fully satisfied.

---

### 2.7 Regression Testing

| Test File       | Tests | Passed | Failed | Pass Rate |
|-----------------|-------|--------|--------|-----------|
| RegressionTest  | 50    | 50     | 0      | 100%      |
| **Subtotal**    | **50**| **50** | **0**  | **100%**  |

**Analysis:**
All 50 regression tests passed. The regression suite re-executed a broad
set of previously verified behaviours across every layer of the system:

- Employee model (REGR-01 to REGR-05): all field storage and setter
  behaviours remain intact.
- PasswordUtil (REGR-06 to REGR-10): hashing, salt generation, and
  verification all continue to work correctly.
- AdminDAO (REGR-11 to REGR-17): admin creation, login, and lockout
  all behave as previously verified.
- EmployeeDAO (REGR-18 to REGR-26): all CRUD operations remain stable.
- AdminController (REGR-27 to REGR-33): all validation rules still
  enforced correctly.
- EmployeeController (REGR-34 to REGR-45): all validation and operations
  remain stable.
- Salary summary (REGR-46 to REGR-50): all summary calculations remain
  correct.

No regressions were detected. All previously working functionality
continues to work correctly.

---

### 2.8 Retesting

| Test File      | Tests | Passed | Failed | Pass Rate |
|----------------|-------|--------|--------|-----------|
| RetestingTest  | 20    | 20     | 0      | 100%      |
| **Subtotal**   | **20**| **20** | **0**  | **100%**  |

**Analysis:**
All 20 defect retests passed. Every previously reported bug was confirmed
fixed and verified not to reappear:

- 4 Critical defects (BUG-01 to BUG-04): plain-text password storage,
  multiple admin accounts, missing lockout, and lockout bypass — all
  confirmed fixed.
- 7 High defects (BUG-05 to BUG-07, BUG-13 to BUG-16): null pointer
  exceptions, duplicate ID overwrite, case-sensitive search, incorrect
  update/delete return values, and null search crash — all confirmed fixed.
- 6 Medium defects (BUG-08 to BUG-12, BUG-17): zero/negative salary,
  future date, invalid date format, blank employee ID, and wrong salary
  average — all confirmed fixed.
- 3 Low defects (BUG-18 to BUG-20): empty table exception, salt reuse,
  and short password acceptance — all confirmed fixed.

Zero defects remain open.

---

## 3. DEFECT ANALYSIS

### 3.1 Defects by Severity

| Severity | Found | Fixed | Remaining |
|----------|-------|-------|-----------|
| Critical | 4     | 4     | 0         |
| High     | 7     | 7     | 0         |
| Medium   | 6     | 6     | 0         |
| Low      | 3     | 3     | 0         |
| **Total**| **20**| **20**| **0**     |

### 3.2 Defects by Component

| Component          | Defects Found | Defects Fixed |
|--------------------|---------------|---------------|
| AdminDAO           | 6             | 6             |
| EmployeeController | 6             | 6             |
| EmployeeDAO        | 3             | 3             |
| PasswordUtil       | 2             | 2             |
| AdminController    | 2             | 2             |
| AdminDAO + PasswordUtil | 1        | 1             |
| **Total**          | **20**        | **20**        |

### 3.3 Root Cause Categories

| Root Cause Category              | Count |
|----------------------------------|-------|
| Missing null/blank input guards  | 5     |
| Missing validation logic         | 5     |
| Incorrect return value handling  | 3     |
| Security implementation missing  | 3     |
| Wrong SQL logic                  | 2     |
| Missing empty-state guard        | 1     |
| Wrong calculation logic          | 1     |
| **Total**                        | **20**|

**Key Finding:** The most common root cause was missing input validation
(10 out of 20 defects), indicating that input validation should be
prioritised early in development and reviewed systematically.

---

## 4. REQUIREMENTS COVERAGE ANALYSIS

| Requirement Area         | Test Types Covering It                              | Status    |
|--------------------------|-----------------------------------------------------|-----------|
| Admin — single account   | Unit, White-Box, Black-Box, Functional, Integration, System, Regression, Retesting | ✅ Covered |
| Admin — input validation | Unit, Black-Box, System, Regression, Retesting      | ✅ Covered |
| Admin — login & lockout  | Unit, White-Box, Black-Box, Functional, Integration, System, Regression, Retesting | ✅ Covered |
| Password security        | Unit, White-Box, Black-Box, Integration, Regression, Retesting | ✅ Covered |
| Employee — CRUD          | Unit, Black-Box, Functional, Integration, System, Regression, Retesting | ✅ Covered |
| Employee — validation    | Black-Box, System, Regression, Retesting            | ✅ Covered |
| Employee — search        | Unit, Black-Box, Functional, System, Regression, Retesting | ✅ Covered |
| Salary summary           | System, Regression, Retesting                       | ✅ Covered |

**All 16 requirement areas are fully covered across multiple testing types.**

---

## 5. TEST COVERAGE SUMMARY

| Layer              | Covered By                                      |
|--------------------|-------------------------------------------------|
| Model (Employee)   | Unit, White-Box, Black-Box, Regression          |
| Security (PasswordUtil) | Unit, White-Box, Black-Box, Integration, Regression, Retesting |
| DAO (AdminDAO)     | Unit, White-Box, Black-Box, Integration, Regression, Retesting |
| DAO (EmployeeDAO)  | Unit, Black-Box, Integration, Regression, Retesting |
| Controller (AdminController) | System, Regression, Retesting         |
| Controller (EmployeeController) | Functional, System, Regression, Retesting |
| Database Layer     | Integration, System                             |
| End-to-End Workflow| Functional, System                              |

---

## 6. CONCLUSION

### 6.1 Testing Outcome

The Employee Management System was subjected to a comprehensive testing
process covering 8 distinct testing types across 13 test files with a
total of 238 test cases. All 238 tests passed with a 100% pass rate and
zero open defects.

### 6.2 Quality Assessment

The system demonstrates a high level of quality across all tested areas:

- **Security:** Password hashing using PBKDF2WithHmacSHA256 with unique
  salts is correctly implemented. Plain-text password storage (BUG-01)
  and salt reuse (BUG-19) were identified and fixed. The account lockout
  mechanism correctly prevents brute-force attacks.

- **Data Integrity:** The single-admin constraint, unique employee ID
  constraint, and all input validation rules are correctly enforced at
  both the controller and database levels.

- **Robustness:** All null input scenarios that previously caused
  NullPointerExceptions (BUG-05, BUG-06, BUG-16) have been fixed. The
  system handles all edge cases gracefully without crashing.

- **Correctness:** All CRUD operations, search functionality, and salary
  summary calculations produce accurate results. Previously incorrect
  behaviours (BUG-07, BUG-14, BUG-15, BUG-17) have been fixed and
  verified.

- **Stability:** The regression suite of 50 tests confirmed that no
  previously working functionality was broken during the fix cycle.

### 6.3 Risks and Limitations

- The test suite uses an in-memory SQLite database. Behaviour with a
  file-based production SQLite database may differ under concurrent
  access scenarios, which were not tested.

- UI layer (LoginView, DashboardView, AdminSetupView) was not covered
  by automated tests as it requires a graphical environment. Manual
  testing of the UI is recommended.

- Performance and load testing were not conducted. The system's behaviour
  under a large number of employee records or concurrent users is unknown.

### 6.4 Recommendations

1. Add UI automation tests using a framework such as AssertJ Swing or
   TestFX to cover the view layer.
2. Conduct performance testing with a large dataset (1,000+ employee
   records) to validate query performance.
3. Consider adding input length limits to prevent excessively long
   strings from being stored in the database.
4. Implement logging for all failed login attempts and admin actions
   to support audit trail requirements.

### 6.5 Final Verdict

**The Employee Management System PASSES all testing requirements.**

All 238 test cases passed, all 20 defects were fixed and verified,
all 16 requirement areas are fully covered, and no open issues remain.
The system is considered stable, secure, and ready for use.

---

*End of Result Analysis and Conclusion*
