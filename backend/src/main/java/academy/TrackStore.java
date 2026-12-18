package academy;

import java.util.*;
import java.time.*;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.*;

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

    @Transactional(propagation=Propagation.MANDATORY)
    void audit(Actor actor, String entity, long id, String action, int delta) {
        db.update("insert into events(actor_id,entity_type,entity_id,action,quantity_delta) values(?,?,?,?,?)",
                actor.id(),entity,id,action,delta);
    }

    @Transactional(propagation=Propagation.MANDATORY)
    Map<String,Object> lockOpen(long id) {
        var record=row("select * from bookings where id=? for update",id);
        if(!"PENDING".equals(record.get("status"))) throw new Problem(409,"ALREADY_DECIDED");
        return record;
    }


    static final ZoneId MANILA=ZoneId.of("Asia/Manila");
    static final Instant NOW=Instant.parse("2026-06-22T00:00:00Z");
    record Edit(String name,int capacity) {}
    record Change(LocalTime opens,LocalTime closes) {}
    void allowRead(Actor actor,long id) {}
    void edit(long id,Edit e) {
        check(e.name()!=null && e.name().strip().length()>=2 && e.capacity()>=1 && e.capacity()<=100);
        blocked("select id from bookings where room_id=? and status='CONFIRMED' and ends_at>? and attendees>?",id,NOW,e.capacity());
        db.update("update rooms set name=?,capacity=? where id=?",e.name().strip(),e.capacity(),id);
    }
    void checkDeactivation(long id) {
        blocked("select id from bookings where room_id=? and (status='PENDING' or (status='CONFIRMED' and ends_at>?))",id,NOW);
    }
    boolean onGrid(LocalTime t) { return t!=null && t.getMinute()%15==0 && t.getSecond()==0 && t.getNano()==0; }
    void change(long id,Map<String,Object> old,Change e) {
        check(onGrid(e.opens()) && onGrid(e.closes()) && e.opens().isBefore(e.closes()));
        blocked("select id from bookings where room_id=? and status='CONFIRMED' and ends_at>? and weekday(starts_at+interval 8 hour)+1=? "
              + "and (time(starts_at+interval 8 hour)<? or time(ends_at+interval 8 hour)>?)",
            old.get("room_id"),NOW,old.get("weekday"),e.opens(),e.closes());
        db.update("update windows set opens=?,closes=? where id=?",e.opens(),e.closes(),id);
    }
    List<Map<String,Object>> schedule(long room) {
        row("select id from rooms where id=? and active=1 for update",room);
        return db.queryForList("select starts_at,ends_at from bookings where room_id=? and status='CONFIRMED' for update",room);
    }
    // Call after validating the interval against schedule() in this same transaction.
    @Transactional(propagation=Propagation.MANDATORY)
    void writeDecision(long id, Actor actor) {
        actor.require("coordinator");
        lockOpen(id);
        db.update("update bookings set status='CONFIRMED',decided_by=?,decided_at=utc_timestamp(6) where id=?",actor.id(),id);
        audit(actor,"bookings",id,"CONFIRMED",0);
    }
    void other(long id,Actor actor,String reason) {
        check(reason!=null && reason.strip().length()>=3 && reason.strip().length()<=200);
        lockOpen(id);
        db.update("update bookings set status='DECLINED',decided_by=?,decided_at=utc_timestamp(6),decline_reason=? where id=?",actor.id(),reason.strip(),id);
    }
}
