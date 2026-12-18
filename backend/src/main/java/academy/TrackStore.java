package academy;

import java.util.*;
import java.time.*;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.*;

/** Supplied helpers for the RB workflow. Learner rules stay in your own service code. */
@Repository
class TrackStore {
    private final JdbcTemplate db;
    TrackStore(JdbcTemplate db) { this.db = db; }

    Map<String,Object> row(String sql, Object... params) {
        var rows=db.queryForList(sql,params);
        if (rows.isEmpty()) throw new Problem(404,"NOT_FOUND");
        return rows.get(0);
    }

    void check(boolean valid) { if(!valid) throw new Problem(400,"INVALID_INPUT"); }
    void blocked(String sql, Object... params) {
        if (!db.queryForList(sql,params).isEmpty()) throw new Problem(409,"DEPENDENT_RECORD");
    }
    static String name(String value, String field) {
        String v = value == null ? "" : value.strip();
        if (v.length() < 2 || v.length() > 100) throw Problem.field(field, "2 to 100 characters");
        return v;
    }

    @Transactional(propagation=Propagation.MANDATORY)
    void audit(Actor actor, String entity, long id, String action, int delta) {
        db.update("insert into events(actor_id,entity_type,entity_id,action,quantity_delta) values(?,?,?,?,?)",
                actor.id(),entity,id,action,delta);
    }

    /** Locks one booking row and refuses anything that is no longer PENDING. Call it first in a decision. */
    @Transactional(propagation=Propagation.MANDATORY)
    Map<String,Object> lockOpen(long id) {
        var record=row("select * from bookings where id=? for update",id);
        if(!"PENDING".equals(record.get("status"))) throw new Problem(409,"ALREADY_DECIDED");
        return record;
    }

    /** Fixed Manila clock: now is Monday 22 June 2026 08:00 local. Manila is UTC+8 all year (no daylight saving). */
    static final ZoneId MANILA=ZoneId.of("Asia/Manila");
    static final Instant NOW=Instant.parse("2026-06-22T00:00:00Z");
    /** Timestamp conversion • bookings store UTC DATETIME values; windows and the UI use Manila local time. */
    static LocalDateTime toUtc(LocalDateTime manila) {
        return manila.atZone(MANILA).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }
    static LocalDateTime toManila(LocalDateTime utc) {
        return utc.atZone(ZoneOffset.UTC).withZoneSameInstant(MANILA).toLocalDateTime();
    }

    record Edit(String name, Integer capacity) {}
    record Change(LocalTime opens,LocalTime closes) {}
    void allowRead(Actor actor,long id) {}
    void edit(long id,Edit e) {
        String name = name(e.name(), "name");
        if (e.capacity()==null || e.capacity()<1 || e.capacity()>100) throw Problem.field("capacity", "1 to 100");
        blocked("select id from bookings where room_id=? and status='CONFIRMED' and ends_at>? and attendees>?",id,NOW,e.capacity());
        db.update("update rooms set name=?,capacity=? where id=?",name,e.capacity(),id);
    }
    void checkDeactivation(long id) {
        blocked("select id from bookings where room_id=? and (status='PENDING' or (status='CONFIRMED' and ends_at>?))",id,NOW);
    }
    /** 15-minute grid. */
    boolean onGrid(LocalTime t) { return t!=null && t.getMinute()%15==0 && t.getSecond()==0 && t.getNano()==0; }
    void change(long id,Map<String,Object> old,Change e) {
        if (!onGrid(e.opens())) throw Problem.field("opens", "quarter hour");
        if (!onGrid(e.closes())) throw Problem.field("closes", "quarter hour");
        if (!e.opens().isBefore(e.closes())) throw Problem.field("closes", "after opens, same day");
        // Bookings are UTC; + interval 8 hour converts them to Manila local time (fixed offset, no DST).
        blocked("select id from bookings where room_id=? and status='CONFIRMED' and ends_at>? and weekday(starts_at+interval 8 hour)+1=? "
              + "and (time(starts_at+interval 8 hour)<? or time(ends_at+interval 8 hour)>?)",
            old.get("room_id"),NOW,old.get("weekday"),e.opens(),e.closes());
        db.update("update windows set opens=?,closes=? where id=?",e.opens(),e.closes(),id);
    }

    /**
     * Window containment • true when the UTC interval falls on one Manila day and inside that room's opening
     * window for that weekday. No matching window means closed. It only answers; refusing is your code's job.
     */
    boolean insideWindow(long room, LocalDateTime utcStart, LocalDateTime utcEnd) {
        LocalDateTime start = toManila(utcStart), end = toManila(utcEnd);
        if (!start.toLocalDate().equals(end.toLocalDate())) return false;
        var window = db.query("select opens,closes from windows where room_id=? and weekday=?",
                (rs, n) -> new LocalTime[]{rs.getObject("opens", LocalTime.class), rs.getObject("closes", LocalTime.class)},
                room, start.getDayOfWeek().getValue());
        if (window.isEmpty()) return false;
        return !start.toLocalTime().isBefore(window.get(0)[0]) && !end.toLocalTime().isAfter(window.get(0)[1]);
    }

    /**
     * Lock and list • locks the active room row, then returns that room's CONFIRMED intervals
     * (starts_at, ends_at as UTC LocalDateTime), locked until commit. Checking them is your T20 rule.
     */
    @Transactional(propagation=Propagation.MANDATORY)
    List<Map<String,Object>> schedule(long room) {
        row("select id from rooms where id=? and active=1 for update",room);
        return db.queryForList("select starts_at,ends_at from bookings where room_id=? and status='CONFIRMED' for update",room);
    }

    /**
     * Supplied confirmation writer • Marks the booking CONFIRMED and records one event.
     * It checks nothing: pass the row returned by lockOpen, after your role, eligibility and overlap checks,
     * inside the same transaction.
     */
    @Transactional(propagation=Propagation.MANDATORY)
    void writeDecision(Map<String,Object> lockedBooking, Actor actor) {
        long id=((Number)lockedBooking.get("id")).longValue();
        db.update("update bookings set status='CONFIRMED',decided_by=?,decided_at=utc_timestamp(6) where id=?",actor.id(),id);
        Faults.check("decision");
        audit(actor,"bookings",id,"CONFIRMED",0);
    }

    /** Supplied decline action. */
    void other(long id,Actor actor,String reason) {
        String r = reason == null ? "" : reason.strip();
        if (r.length() < 3 || r.length() > 200) throw Problem.field("reason", "3 to 200 characters");
        lockOpen(id);
        db.update("update bookings set status='DECLINED',decided_by=?,decided_at=utc_timestamp(6),decline_reason=? where id=?",actor.id(),r,id);
    }
}
