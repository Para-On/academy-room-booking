package academy;

import java.time.*;

/**
 * Supplied fixture builders for RB tests. Each builder returns the new row's id. Call LabData.reset() first.
 * Times are Manila local on Monday 22 June 2026, the frozen lab day, and are stored as UTC like the API does.
 */
final class Fixtures {
    static final LocalDate MONDAY = LocalDate.of(2026, 6, 22);
    private final LabData lab;
    Fixtures(LabData lab) { this.lab = lab; }

    /** A PENDING booking, inserted directly so workflow tests do not depend on your submit code. */
    long pendingBooking(String company, int requesterId, long roomId, String localStart, String localEnd, int attendees) {
        return booking(company, requesterId, roomId, localStart, localEnd, attendees, "PENDING");
    }

    /** A CONFIRMED booking, for overlap, capacity and window checks. */
    long confirmedBooking(String company, int requesterId, long roomId, String localStart, String localEnd, int attendees) {
        return booking(company, requesterId, roomId, localStart, localEnd, attendees, "CONFIRMED");
    }

    private long booking(String company, int requesterId, long roomId, String localStart, String localEnd,
            int attendees, String status) {
        var start = TrackStore.toUtc(MONDAY.atTime(LocalTime.parse(localStart)));
        var end = TrackStore.toUtc(MONDAY.atTime(LocalTime.parse(localEnd)));
        return lab.in(company, () -> {
            lab.db.update("insert into bookings(room_id,requester_id,starts_at,ends_at,attendees,purpose,status)"
                    + " values(?,?,?,?,?,?,?)", roomId, requesterId, start, end, attendees, "Fixture meeting", status);
            return lab.db.queryForObject("select max(id) from bookings", Long.class);
        });
    }

    String status(String company, long bookingId) {
        return lab.in(company, () -> lab.db.queryForObject("select status from bookings where id=?", String.class, bookingId));
    }

    int events(String company) {
        return lab.count(company, "select count(*) from events");
    }

    /** The stored window as "HH:MM:SS-HH:MM:SS". */
    String window(String company, long windowId) {
        return lab.in(company, () -> lab.db.queryForObject("select concat(opens,'-',closes) from windows where id=?",
                String.class, windowId));
    }

    int capacity(String company, long roomId) {
        return lab.count(company, "select capacity from rooms where id=?", roomId);
    }
}
