# Starter map

The Example tab is complete. The Directory, Setup and Workflow pages are learner entry points. This is an exercise baseline, not a finished product.

| Area | Supplied | Your change |
| --- | --- | --- |
| Identity | POST /api/session, GET /api/session, session-selected tenant | Use the trusted actor and prove cross-company isolation |
| Sample | GET /api/example reads via JPA | Trace the request before building a new endpoint |
| Directory | GET, PUT and DELETE /api/rooms/{id} | T07–10 implement a practice migration, mapping, creation and search |
| Related data | GET /api/windows and PUT /api/windows/{id} | T16 implement creation and one constraint |
| Workflow | TrackStore.writeDecision, audit, locks, POST /api/bookings/{id}/decline | T19–24 implement submit, eligibility, primary action, authorization and scoped list |
| Tests | JUnit, MySQL and browser smoke tests | Supply your own business assertions and fixtures |

The routing filter selects a catalog before a transaction begins. Call the decision writer only from a guarded transaction. Exercise hooks return 501 until you replace them. Raw JDBC helper rows use database column names. Map them to your API DTOs where the product requires camelCase.

The shared database has synthetic baseline tables. Practice new DDL in scratch. For T07 use an additive V3 migration and a distinct table such as practice_directory, then compare the mapping to the reference table before connecting the new handlers. For T16 use V4. Preserve applied history.

## Verification notes

Copy this record for each assignment in your private work area.

- Work and acceptance IDs
- Initial state, catalog and actor
- Steps, expected and actual result
- Failing command and corrected rerun
- Commit, changed rows and rollback plan
- Help received and known gaps
