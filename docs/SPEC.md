# Room Booking | Training contract

The full target behavior is described below. See [daily work](LABS.md) for what to implement. The starting branch intentionally leaves learner tasks open.


An office coordinator must confirm meetings without double-booking rooms. Employees can propose overlapping times while requests are pending. Adjacent confirmed meetings must remain possible.

## Roles and reset values

Employees 11 and 12 read rooms and windows, submit and see their own bookings only. Coordinator 21 sees the company queue and confirms or declines. Administrator 31 maintains rooms and windows. Auditor 41 reads all scoped records. Only coordinator decides.

Room 11 R011 Bay seats 6 and room 12 R012 Cove seats 3 at site 1 North. Site 2 South starts empty. Both rooms open Monday 09:00–17:00. Use Monday 22 June 2026 and freeze now at 08:00 local that day. Bamboo room 11 seats 12 and has exclusive room 199. Cedar has sites only. Actors 11 and 12 are employees independent of room IDs. All unqualified examples start in Acacia. Reset before each independent scenario. Use three isolated MySQL schemas. Credentials, routing, audit writer, lookups and authenticated sessions are supplied in the starter.

## Data dictionary

Use BIGINT id primary keys, indexed same-company foreign keys with restricted deletion, bounded text, UTC timestamps and explicit database constraints. Decisions, ownership and terminal timestamps are nullable until the action occurs. Each write and corresponding event commit together. Use the common contract for list envelopes, paging, field errors and action responses.

- **sites** • id, name. Supplied lookup.
- **rooms** • code unique, name, site_id, capacity INT 1–100 and active.
- **windows** • room_id, weekday ISO 1–7, opens TIME, closes TIME. Unique room and weekday. One continuous same-day interval per weekday.
- **bookings** • room_id, requester_id, starts_at, ends_at, attendees, purpose, status, submitted_at, decided_at, decided_by, decline_reason. Index room, status and start. Store instants as UTC.

## Functional rules and endpoint contract

Use the common /api prefix. GET /rooms and GET /rooms/{id} serve the directory. POST, PUT and DELETE follow the common directory contract. GET and POST /windows and PUT /windows/{id} manage the related list. GET /bookings/{id} applies the same scope as the workflow list. Return persisted records with generated IDs and domain field names in camelCase.

**RB-01** • Admin creates a room with code, name, siteId and capacity. Edit name or capacity only. Filter by siteId. Refuse a capacity reduction below any upcoming confirmed headcount. Block deactivation with pending or upcoming confirmed bookings.

**RB-02** • Admin creates a window with roomId, weekday, opens and closes. Permit changes to times only. Reject reversed times, non-quarter hours and overnight ranges with 400. Refuse edits excluding an upcoming confirmed booking. No matching window means closed.

**RB-03** • POST /bookings takes roomId, startsAt, endsAt, attendees and purpose. Require an active room, future start, 15-minute grid, whole attendees from 1 through capacity and duration 15–120 minutes. Require full containment in a single local opening window. Reject an identical pending submission (same room, start and end) by the same actor with 409 DUPLICATE_PENDING. Other pending requests may overlap.

**RB-04** • POST /bookings/{id}/confirm locks the room and rechecks status, capacity, future time, window and confirmed conflicts. Conflict exists if new start is before existing end AND new end is after existing start. Return 409 BOOKING_CONFLICT without changing PENDING on conflict. Otherwise mark CONFIRMED once.

**RB-05** • POST /bookings/{id}/decline with reason marks DECLINED with actor and time. Terminal rows cannot change. GET /bookings supports status and roomId. Show only own rows for employees. No recurring or multi-day bookings.

**RB-06** • Show code, site and seats in the room list. Pair the selected room’s opening window with date, start, end and attendees. The coordinator queue shows local time and duration. Explain overlap without revealing another requester’s name. Preserve keyboard access, validation feedback, retry and state refresh from the common interface.

**RB-07** • Apply session, permission, audit and isolation rules to every write and read. Test direct API denials. The common release checks apply unchanged.

## Case register

Cases 01–04 cover rule 01, 05–06 cover rule 02, 07–08 cover rule 03, 09–11 cover rules 04–05, and 12–16 cover the interface and cross-cutting rules. Reference cases as RB-AC01 etc. Assert both response and persisted effect. Unless specified, malformed values return 400, domain conflicts 409, role failures 403 and private or missing rows 404.

- **RB-AC01** • Create room R013 Reef with site 1 and 8 seats. Rename and reload. Site stays North.
- **RB-AC02** • Duplicate r011 gives 409. Capacity 0, 101 or 1.5 gives 400. Accept 1 and 100.
- **RB-AC03** • Refuse deactivation with a pending meeting. A room without bookings can be hidden and found using includeInactive.
- **RB-AC04** • Filter North by “cov” for Cove only. South is empty. Verify paging by code.
- **RB-AC05** • Add a Tuesday 09:00–17:00 window. Same room and weekday twice conflicts. Reject 10:07 or a reversed range.
- **RB-AC06** • Tighten closing to 16:00 with a confirmed 16:00–17:00 meeting. Expect 409 and unchanged window.
- **RB-AC07** • Bay accepts Monday 09:00–11:00 for 6. Reject 7 attendees, 08:45 opening violation or 135 minutes.
- **RB-AC08** • Two people can propose 09:00–10:00 for Bay. One person cannot repeat the identical pending request.
- **RB-AC09** • Confirm 09:00–10:00 then 10:00–11:00 in Bay. Both succeed. 09:45–10:15 conflicts. Cove is unaffected.
- **RB-AC10** • Decline requires a reason. Declined time can be reused. Repeated decisions conflict.
- **RB-AC11** • Race two overlapping confirmations. One remains pending, one confirmed. Injected failure must leave no booking change or event.
- **RB-AC12** • Check no session, wrong role, allowed role and read-only auditor. Denials never change state or history.
- **RB-AC13** • Read ID 199 from Acacia for 404. Repeat a same-ID write and verify Bamboo unchanged. Cedar directory count is zero. Reject forged identity. Verify another employee cannot read a private record by ID or count.
- **RB-AC14** • Filter the workflow by state. Expect only visible matching rows and total. Verify newest activity first with descending ID tie-break. One event per committed change, none for rollback.
- **RB-AC15** • Create by keyboard, double-click under delay, wait for one save and reload. Retain invalid data, focus the error and provide retry for a failed list. Check 390 and 1280 pixels.
- **RB-AC16** • Smoke the previous and new sandbox image. Verify health, sign-in, a scoped read and a persisted action. Recover to a compatible image and verify data again.

## Scope and revision

Implement just the base flow. No notifications, integrations, external accounts, dashboards or bulk exports. Treat any capstone as a separate assigned extension. If a ticket asks for a new behavior, record the question and have the mentor issue a revision first. Record a failed case, implementation and passing verification for a defect.
