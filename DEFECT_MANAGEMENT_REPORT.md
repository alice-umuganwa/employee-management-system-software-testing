# DEFECT MANAGEMENT REPORT
## Employee Management System (EMS)

---

### Document Information

| Field            | Details                          |
|------------------|----------------------------------|
| Project          | Employee Management System (EMS) |
| Document Type    | Defect Management Report         |
| Version          | 1.0                              |
| Status           | Final                            |

---

## 1. DEFECT SUMMARY

| Total Defects Found | Total Fixed | Total Verified | Open | Deferred |
|---------------------|-------------|----------------|------|----------|
| 20                  | 20          | 20             | 0    | 0        |

---

## 2. DEFECT SEVERITY CLASSIFICATION

| Severity  | Description                                              | Count |
|-----------|----------------------------------------------------------|-------|
| Critical  | System crash, data loss, security breach                 | 4     |
| High      | Major feature broken, incorrect data stored              | 7     |
| Medium    | Feature partially works, validation missing              | 6     |
| Low       | Minor issue, cosmetic, edge case                         | 3     |

---

## 3. DEFECT LOG

---

### BUG-01 — Plain-Text Password Stored in Database

| Field          | Details                                                  |
|----------------|----------------------------------------------------------|
| ID             | BUG-01                                                   |
| Severity       | Critical                                                 |
| Priority       | High                                                     |
| Status         | Fixed & Verified                                         |
| Component      | AdminDAO, PasswordUtil                                   |
| Detected By    | Security review of database contents                     |
| Detected In    | AdminDAO.createAdmin()                                   |

**Description:**
When an administrator account was created, the password was stored as plain text in the `admins` table. Any user with database access could read all admin passwords directly.

**Steps to Reproduce:**
1. Call `createAdmin("admin", "SecurePass1!")`
2. Query `SELECT password_hash FROM admins WHERE username = 'admin'`
3. Observe: column contains `SecurePass1!` in plain text

**Expected Result:** Password stored as a PBKDF2 hash, not plain text.

**Actual Result:** Password stored as `SecurePass1!` in plain text.

**Root Cause:** `PasswordUtil.hashPassword()` was not being called inside `createAdmin()`.

**Fix Applied:** `createAdmin()` now calls `PasswordUtil.generateSalt()` and `PasswordUtil.hashPassword()` before inserting into the database.

**Verified By:** `RetestingTest.bug01PasswordIsNotStoredAsPlainText()`

---

### BUG-02 — Second Admin Account Could Be Created

| Field          | Details                                                  |
|----------------|----------------------------------------------------------|
| ID             | BUG-02                                                   |
| Severity       | Critical                                                 |
| Priority       | High                                                     |
| Status         | Fixed & Verified                                         |
| Component      | AdminDAO                                                 |
| Detected By    | Functional testing                                       |
| Detected In    | AdminDAO.createAdmin()                                   |

**Description:**
The system allowed multiple administrator accounts to be created. This violated the single-admin design requirement and created a security risk.

**Steps to Reproduce:**
1. Call `createAdmin("admin", "Pass1!")` — succeeds
2. Call `createAdmin("admin2", "Pass2!")` — also succeeds
3. Query `SELECT COUNT(*) FROM admins` — returns 2

**Expected Result:** Second `createAdmin()` call returns `false`.

**Actual Result:** Second `createAdmin()` call returns `true` and inserts a second row.

**Root Cause:** INSERT statement had no guard against existing admin rows.

**Fix Applied:** INSERT now uses `WHERE NOT EXISTS (SELECT 1 FROM admins)` to block any second insertion.

**Verified By:** `RetestingTest.bug02SecondAdminAccountIsRejected()`

---

### BUG-03 — Account Not Locked After 5 Failed Login Attempts

| Field          | Details                                                  |
|----------------|----------------------------------------------------------|
| ID             | BUG-03                                                   |
| Severity       | Critical                                                 |
| Priority       | High                                                     |
| Status         | Fixed & Verified                                         |
| Component      | AdminDAO                                                 |
| Detected By    | Security testing                                         |
| Detected In    | AdminDAO.login(), AdminDAO.updateFailedAttempts()        |

**Description:**
After 5 consecutive failed login attempts, the account was not locked. An attacker could attempt unlimited password guesses without any restriction.

**Steps to Reproduce:**
1. Create admin with `createAdmin("admin", "Pass1!")`
2. Call `login("admin", "Wrong!")` 5 times
3. Call `login("admin", "Wrong!")` a 6th time
4. Observe: response does not contain "locked"

**Expected Result:** 6th attempt returns a message containing "locked".

**Actual Result:** 6th attempt returns "Invalid username or password."

**Root Cause:** `updateFailedAttempts()` was not persisting the counter to the database correctly.

**Fix Applied:** `updateFailedAttempts()` now correctly writes `failed_attempts` and `lockout_until` to the database via a parameterised UPDATE statement.

**Verified By:** `RetestingTest.bug03AccountLocksAfterFiveFailedAttempts()`

---

### BUG-04 — Locked Account Accepted Correct Password

| Field          | Details                                                  |
|----------------|----------------------------------------------------------|
| ID             | BUG-04                                                   |
| Severity       | Critical                                                 |
| Priority       | High                                                     |
| Status         | Fixed & Verified                                         |
| Component      | AdminDAO                                                 |
| Detected By    | Security testing                                         |
| Detected In    | AdminDAO.login()                                         |

**Description:**
A locked account returned `LOGIN_SUCCESS` when the correct password was supplied. The lockout mechanism was completely bypassed.

**Steps to Reproduce:**
1. Create admin and trigger lockout with 5 wrong passwords
2. Call `login("admin", "CorrectPass!")` with the real password
3. Observe: returns `LOGIN_SUCCESS`

**Expected Result:** Returns a "locked" message regardless of password.

**Actual Result:** Returns `LOGIN_SUCCESS`.

**Root Cause:** The lockout timestamp check was performed after password verification, so a correct password bypassed the lockout.

**Fix Applied:** The lockout check (`now.isBefore(unlockTime)`) now executes before password verification in `login()`.

**Verified By:** `RetestingTest.bug04LockedAccountRejectsCorrectPassword()`

---

### BUG-05 — Null Username Caused NullPointerException on Login

| Field          | Details                                                  |
|----------------|----------------------------------------------------------|
| ID             | BUG-05                                                   |
| Severity       | High                                                     |
| Priority       | Medium                                                   |
| Status         | Fixed & Verified                                         |
| Component      | AdminDAO                                                 |
| Detected By    | Unit testing with null inputs                            |
| Detected In    | AdminDAO.login()                                         |

**Description:**
Passing `null` as the username to `login()` caused an unhandled `NullPointerException`, crashing the login flow.

**Steps to Reproduce:**
1. Call `adminDAO.login(null, "pass")`
2. Observe: `NullPointerException` thrown at `username.trim()`

**Expected Result:** Returns a non-blank error message without throwing.

**Actual Result:** `NullPointerException` thrown.

**Root Cause:** No null-check before calling `username.trim()`.

**Fix Applied:** `login()` now checks `username == null` before any string operations and returns an early message.

**Verified By:** `RetestingTest.bug05NullUsernameDoesNotThrowException()`

---

### BUG-06 — Null Password Caused NullPointerException on Login

| Field          | Details                                                  |
|----------------|----------------------------------------------------------|
| ID             | BUG-06                                                   |
| Severity       | High                                                     |
| Priority       | Medium                                                   |
| Status         | Fixed & Verified                                         |
| Component      | AdminDAO                                                 |
| Detected By    | Unit testing with null inputs                            |
| Detected In    | AdminDAO.login()                                         |

**Description:**
Passing `null` as the password to `login()` caused an unhandled `NullPointerException` when passed to `PasswordUtil.verifyPassword()`.

**Steps to Reproduce:**
1. Create admin with `createAdmin("admin", "Pass1!")`
2. Call `adminDAO.login("admin", null)`
3. Observe: `NullPointerException` thrown

**Expected Result:** Returns a non-blank error message without throwing.

**Actual Result:** `NullPointerException` thrown.

**Root Cause:** No null-check for password before calling `PasswordUtil.verifyPassword()`.

**Fix Applied:** `login()` now checks `password == null` and returns an early message.

**Verified By:** `RetestingTest.bug06NullPasswordDoesNotThrowException()`

---

### BUG-07 — Duplicate Employee ID Silently Overwrote Existing Record

| Field          | Details                                                  |
|----------------|----------------------------------------------------------|
| ID             | BUG-07                                                   |
| Severity       | High                                                     |
| Priority       | High                                                     |
| Status         | Fixed & Verified                                         |
| Component      | EmployeeDAO                                              |
| Detected By    | Integration testing                                      |
| Detected In    | EmployeeDAO.addEmployee()                                |

**Description:**
Adding an employee with an ID that already existed silently replaced the original record instead of rejecting the operation.

**Steps to Reproduce:**
1. Add employee `E001 — Alice`
2. Add employee `E001 — Bob`
3. Search for `E001` — returns `Bob`, Alice is gone

**Expected Result:** Second `addEmployee()` returns `false`, Alice's record unchanged.

**Actual Result:** Second `addEmployee()` returns `true`, Alice's record replaced by Bob.

**Root Cause:** INSERT used `ON CONFLICT REPLACE` semantics.

**Fix Applied:** The `UNIQUE` constraint on `employee_id` now causes the INSERT to fail with a `SQLException`, and `addEmployee()` returns `false` in the catch block.

**Verified By:** `RetestingTest.bug07DuplicateEmployeeIdIsRejectedNotOverwritten()`

---

### BUG-08 — Zero Salary Accepted by EmployeeController

| Field          | Details                                                  |
|----------------|----------------------------------------------------------|
| ID             | BUG-08                                                   |
| Severity       | Medium                                                   |
| Priority       | Medium                                                   |
| Status         | Fixed & Verified                                         |
| Component      | EmployeeController                                       |
| Detected By    | Boundary value analysis                                  |
| Detected In    | EmployeeController.validateEmployee()                    |

**Description:**
A salary of `0.0` was accepted by the controller and passed to the DAO, where the database `CHECK (salary > 0)` constraint then threw an error.

**Steps to Reproduce:**
1. Call `addEmployee()` with salary `0.0`
2. Observe: controller passes it to DAO, DB throws constraint error

**Expected Result:** Controller rejects it with a salary validation message.

**Actual Result:** Controller accepts it, DAO fails at DB level.

**Root Cause:** Validation checked `salary < 0` but not `salary == 0`.

**Fix Applied:** `validateEmployee()` now checks `salary <= 0`.

**Verified By:** `RetestingTest.bug08ZeroSalaryIsRejectedByController()`

---

### BUG-09 — Negative Salary Accepted by EmployeeController

| Field          | Details                                                  |
|----------------|----------------------------------------------------------|
| ID             | BUG-09                                                   |
| Severity       | Medium                                                   |
| Priority       | Medium                                                   |
| Status         | Fixed & Verified                                         |
| Component      | EmployeeController                                       |
| Detected By    | Boundary value analysis                                  |
| Detected In    | EmployeeController.validateEmployee()                    |

**Description:**
A negative salary value was accepted by the controller without any validation error.

**Steps to Reproduce:**
1. Call `addEmployee()` with salary `-500.0`
2. Observe: no validation error returned

**Expected Result:** Controller returns a salary validation error message.

**Actual Result:** Controller accepts the negative salary.

**Root Cause:** No negative salary check in `validateEmployee()`.

**Fix Applied:** `validateEmployee()` now checks `salary <= 0`.

**Verified By:** `RetestingTest.bug09NegativeSalaryIsRejectedByController()`

---

### BUG-10 — Future Hire Date Accepted by EmployeeController

| Field          | Details                                                  |
|----------------|----------------------------------------------------------|
| ID             | BUG-10                                                   |
| Severity       | Medium                                                   |
| Priority       | Medium                                                   |
| Status         | Fixed & Verified                                         |
| Component      | EmployeeController                                       |
| Detected By    | System testing                                           |
| Detected In    | EmployeeController.validateEmployee()                    |

**Description:**
A hire date set in the future was accepted by the system, allowing logically invalid employee records to be saved.

**Steps to Reproduce:**
1. Call `addEmployee()` with `dateHired = tomorrow's date`
2. Observe: employee is added successfully

**Expected Result:** Controller rejects future hire dates.

**Actual Result:** Future hire date accepted and record saved.

**Root Cause:** No future-date check in `validateEmployee()`.

**Fix Applied:** `validateEmployee()` now calls `hireDate.isAfter(LocalDate.now())` and returns an error if true.

**Verified By:** `RetestingTest.bug10FutureDateHiredIsRejectedByController()`

---

### BUG-11 — Invalid Date Format Accepted Without Error

| Field          | Details                                                  |
|----------------|----------------------------------------------------------|
| ID             | BUG-11                                                   |
| Severity       | Medium                                                   |
| Priority       | Medium                                                   |
| Status         | Fixed & Verified                                         |
| Component      | EmployeeController                                       |
| Detected By    | System testing                                           |
| Detected In    | EmployeeController.validateEmployee()                    |

**Description:**
Dates in formats other than `YYYY-MM-DD` (e.g. `01/06/2023`) were accepted without any validation error.

**Steps to Reproduce:**
1. Call `addEmployee()` with `dateHired = "01/06/2023"`
2. Observe: no validation error returned

**Expected Result:** Controller returns a date format error message.

**Actual Result:** Invalid date format accepted.

**Root Cause:** No date format validation in `validateEmployee()`.

**Fix Applied:** `validateEmployee()` now calls `LocalDate.parse()` inside a try-catch and returns an error message on `DateTimeParseException`.

**Verified By:** `RetestingTest.bug11InvalidDateFormatIsRejectedByController()`

---

### BUG-12 — Blank Employee ID Accepted by EmployeeController

| Field          | Details                                                  |
|----------------|----------------------------------------------------------|
| ID             | BUG-12                                                   |
| Severity       | Medium                                                   |
| Priority       | Medium                                                   |
| Status         | Fixed & Verified                                         |
| Component      | EmployeeController                                       |
| Detected By    | System testing                                           |
| Detected In    | EmployeeController.validateEmployee()                    |

**Description:**
A blank or whitespace-only employee ID was accepted by the controller and passed to the DAO.

**Steps to Reproduce:**
1. Call `addEmployee()` with `employeeId = "   "`
2. Observe: no validation error returned

**Expected Result:** Controller returns an employee ID required message.

**Actual Result:** Blank ID accepted and passed to DAO.

**Root Cause:** No blank-check for `employeeId` in `validateEmployee()`.

**Fix Applied:** `validateEmployee()` now checks `employeeId.trim().isEmpty()`.

**Verified By:** `RetestingTest.bug12BlankEmployeeIdIsRejectedByController()`

---

### BUG-13 — Search Was Case-Sensitive

| Field          | Details                                                  |
|----------------|----------------------------------------------------------|
| ID             | BUG-13                                                   |
| Severity       | High                                                     |
| Priority       | Medium                                                   |
| Status         | Fixed & Verified                                         |
| Component      | EmployeeDAO                                              |
| Detected By    | Functional testing                                       |
| Detected In    | EmployeeDAO.searchEmployees()                            |

**Description:**
Searching for `"alice"` did not return an employee named `"Alice Smith"`. The search was fully case-sensitive.

**Steps to Reproduce:**
1. Add employee with `fullName = "Alice Smith"`
2. Call `searchEmployees("alice")`
3. Observe: empty result returned

**Expected Result:** Returns the Alice Smith record.

**Actual Result:** Returns empty list.

**Root Cause:** SQL query used exact string comparison without `LOWER()`.

**Fix Applied:** SQL now uses `LOWER(full_name) LIKE LOWER(?)` for case-insensitive matching.

**Verified By:** `RetestingTest.bug13SearchIsCaseInsensitive()`

---

### BUG-14 — Update on Non-Existent Employee Returned True

| Field          | Details                                                  |
|----------------|----------------------------------------------------------|
| ID             | BUG-14                                                   |
| Severity       | High                                                     |
| Priority       | Medium                                                   |
| Status         | Fixed & Verified                                         |
| Component      | EmployeeDAO                                              |
| Detected By    | Unit testing                                             |
| Detected In    | EmployeeDAO.updateEmployee()                             |

**Description:**
Calling `updateEmployee()` with an ID that did not exist in the database returned `true`, misleading the caller into thinking the update succeeded.

**Steps to Reproduce:**
1. Call `updateEmployee()` with `employeeId = "GHOST"`
2. Observe: returns `true`

**Expected Result:** Returns `false` when no row is updated.

**Actual Result:** Returns `true`.

**Root Cause:** `executeUpdate()` return value was not being checked.

**Fix Applied:** `updateEmployee()` now returns `statement.executeUpdate() > 0`.

**Verified By:** `RetestingTest.bug14UpdateNonExistentEmployeeReturnsFalse()`

---

### BUG-15 — Delete on Non-Existent Employee Returned True

| Field          | Details                                                  |
|----------------|----------------------------------------------------------|
| ID             | BUG-15                                                   |
| Severity       | High                                                     |
| Priority       | Medium                                                   |
| Status         | Fixed & Verified                                         |
| Component      | EmployeeDAO                                              |
| Detected By    | Unit testing                                             |
| Detected In    | EmployeeDAO.deleteEmployee()                             |

**Description:**
Calling `deleteEmployee()` with an ID that did not exist returned `true`, misleading the caller.

**Steps to Reproduce:**
1. Call `deleteEmployee("GHOST999")`
2. Observe: returns `true`

**Expected Result:** Returns `false` when no row is deleted.

**Actual Result:** Returns `true`.

**Root Cause:** `executeUpdate()` return value was not being checked.

**Fix Applied:** `deleteEmployee()` now returns `statement.executeUpdate() > 0`.

**Verified By:** `RetestingTest.bug15DeleteNonExistentEmployeeReturnsFalse()`

---

### BUG-16 — Null Search Keyword Caused NullPointerException

| Field          | Details                                                  |
|----------------|----------------------------------------------------------|
| ID             | BUG-16                                                   |
| Severity       | High                                                     |
| Priority       | Medium                                                   |
| Status         | Fixed & Verified                                         |
| Component      | EmployeeController                                       |
| Detected By    | Unit testing with null inputs                            |
| Detected In    | EmployeeController.searchEmployees()                     |

**Description:**
Passing `null` to `searchEmployees()` caused a `NullPointerException` at `keyword.trim()`.

**Steps to Reproduce:**
1. Call `employeeController.searchEmployees(null)`
2. Observe: `NullPointerException` thrown

**Expected Result:** Returns all employees without throwing.

**Actual Result:** `NullPointerException` thrown.

**Root Cause:** No null-check before calling `keyword.trim()`.

**Fix Applied:** `searchEmployees()` now checks `keyword == null` and returns `getAllEmployees()` instead.

**Verified By:** `RetestingTest.bug16NullSearchKeywordDoesNotThrowException()`

---

### BUG-17 — Salary Summary Showed Wrong Average for Multi-Employee Departments

| Field          | Details                                                  |
|----------------|----------------------------------------------------------|
| ID             | BUG-17                                                   |
| Severity       | Medium                                                   |
| Priority       | Medium                                                   |
| Status         | Fixed & Verified                                         |
| Component      | EmployeeController                                       |
| Detected By    | System testing                                           |
| Detected In    | EmployeeController.getSalarySummary()                    |

**Description:**
When a department had more than one employee, the average salary shown was calculated using the total organisation headcount instead of the department headcount.

**Steps to Reproduce:**
1. Add two IT employees with salaries 40,000 and 60,000
2. Call `getSalarySummary()`
3. Observe: IT average shown as 50,000 / total_org_count instead of 50,000.00

**Expected Result:** IT average = `50,000.00`

**Actual Result:** IT average = incorrect value based on org-wide count.

**Root Cause:** Average was calculated as `totalSalary / organizationEmployeeCount`.

**Fix Applied:** `getSalarySummary()` now divides by the per-department `employeeCount` stored in `values[0]`.

**Verified By:** `RetestingTest.bug17SalarySummaryCorrectAverageForMultipleEmployeesInDepartment()`

---

### BUG-18 — getSalarySummary() Threw Exception on Empty Table

| Field          | Details                                                  |
|----------------|----------------------------------------------------------|
| ID             | BUG-18                                                   |
| Severity       | Medium                                                   |
| Priority       | Low                                                      |
| Status         | Fixed & Verified                                         |
| Component      | EmployeeController                                       |
| Detected By    | System testing                                           |
| Detected In    | EmployeeController.getSalarySummary()                    |

**Description:**
Calling `getSalarySummary()` when no employees existed threw an exception instead of returning an informative message.

**Steps to Reproduce:**
1. Ensure employee table is empty
2. Call `getSalarySummary()`
3. Observe: exception thrown

**Expected Result:** Returns `"No employee records available."`

**Actual Result:** Exception thrown.

**Root Cause:** No empty-list guard before iterating the employee list.

**Fix Applied:** `getSalarySummary()` now checks `employees.isEmpty()` and returns an informative message early.

**Verified By:** `RetestingTest.bug18SalarySummaryDoesNotThrowOnEmptyTable()`

---

### BUG-19 — Same Salt Generated for Every Admin

| Field          | Details                                                  |
|----------------|----------------------------------------------------------|
| ID             | BUG-19                                                   |
| Severity       | Critical                                                 |
| Priority       | High                                                     |
| Status         | Fixed & Verified                                         |
| Component      | PasswordUtil                                             |
| Detected By    | Security review                                          |
| Detected In    | PasswordUtil.generateSalt()                              |

**Description:**
Every call to `generateSalt()` returned the same value because `SecureRandom` was seeded with a fixed value, making all password hashes predictable and vulnerable to rainbow table attacks.

**Steps to Reproduce:**
1. Call `PasswordUtil.generateSalt()` three times
2. Observe: all three return the same string

**Expected Result:** Each call returns a unique random salt.

**Actual Result:** All calls return the same salt.

**Root Cause:** `SecureRandom` was instantiated with a fixed seed.

**Fix Applied:** `generateSalt()` now uses `new SecureRandom()` with no fixed seed, relying on the JVM's entropy source.

**Verified By:** `RetestingTest.bug19EachGeneratedSaltIsUnique()`

---

### BUG-20 — Password Shorter Than 8 Characters Accepted by AdminController

| Field          | Details                                                  |
|----------------|----------------------------------------------------------|
| ID             | BUG-20                                                   |
| Severity       | Low                                                      |
| Priority       | Low                                                      |
| Status         | Fixed & Verified                                         |
| Component      | AdminController                                          |
| Detected By    | System testing                                           |
| Detected In    | AdminController.createAdmin()                            |

**Description:**
The `AdminController` accepted passwords of any length, including empty strings and single characters, without enforcing the minimum 8-character requirement.

**Steps to Reproduce:**
1. Call `adminController.createAdmin("admin", "abc")`
2. Observe: returns success message

**Expected Result:** Returns a password length error message.

**Actual Result:** Returns success and creates the admin.

**Root Cause:** No password length check in `AdminController.createAdmin()`.

**Fix Applied:** `createAdmin()` now checks `password.length() < 8` and returns an error message.

**Verified By:** `RetestingTest.bug20ShortPasswordIsRejectedByAdminController()`

---

## 4. DEFECT METRICS

### By Severity
| Severity  | Count | % of Total |
|-----------|-------|------------|
| Critical  | 4     | 20%        |
| High      | 7     | 35%        |
| Medium    | 6     | 30%        |
| Low       | 3     | 15%        |

### By Component
| Component            | Defects |
|----------------------|---------|
| AdminDAO             | 6       |
| EmployeeController   | 6       |
| EmployeeDAO          | 3       |
| PasswordUtil         | 2       |
| AdminController      | 2       |
| EmployeeDAO + AdminDAO | 1     |

### By Status
| Status           | Count |
|------------------|-------|
| Fixed & Verified | 20    |
| Open             | 0     |
| Deferred         | 0     |

---

## 5. DEFECT LIFECYCLE

All 20 defects followed this lifecycle:

```
Detected → Reported → Assigned → Fixed → Retested → Verified → Closed
```

All defects are currently in **Closed / Verified** state.
