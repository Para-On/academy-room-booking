package academy;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api")
class TrainingApi {
    private final JdbcTemplate db;
    private final TrackStore store;
    TrainingApi(JdbcTemplate db, TrackStore store) { this.db = db; this.store = store; }

    // Supplied lookup for directory forms and filters.
    @GetMapping("/sites")
    Object sites(@SessionAttribute Actor actor) {
        return Rows.camel(db.queryForList("select id,name from sites order by name"));
    }

    @GetMapping("/rooms")
    Object list(@SessionAttribute Actor actor, @RequestParam(defaultValue="") String q) {
        // T10: implement the scoped filters with the supplied Paging.page helper.
        throw Problem.exercise("T10");
    }

    /** Supplied request DTO for T09. Validation and normalization are yours. */
    record RoomInput(String code, String name, Long siteId, Integer capacity) {}

    @PostMapping("/rooms")
    @Allow("admin")
    Object create(@SessionAttribute Actor actor, @RequestBody RoomInput body) {
        throw Problem.exercise("T09");
    }

    @GetMapping("/rooms/{id}")
    Object detail(@SessionAttribute Actor actor, @PathVariable long id) {
        store.allowRead(actor,id);
        return Rows.camel(store.row("select * from rooms where id=?",id));
    }

    @PutMapping("/rooms/{id}")
    @Allow("admin")
    @Transactional
    Object edit(@SessionAttribute Actor actor, @PathVariable long id, @RequestBody TrackStore.Edit input) {
        store.row("select id from rooms where id=? for update",id);
        store.edit(id,input);
        store.audit(actor,"rooms",id,"EDIT",0);
        return detail(actor,id);
    }

    @DeleteMapping("/rooms/{id}")
    @Allow("admin")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    void deactivate(@SessionAttribute Actor actor, @PathVariable long id) {
        var old=store.row("select active from rooms where id=? for update",id);
        if ("0".equals(old.get("active").toString()) || Boolean.FALSE.equals(old.get("active"))) return;
        store.checkDeactivation(id);
        db.update("update rooms set active=false where id=?",id);
        store.audit(actor,"rooms",id,"DEACTIVATE",0);
    }

    // Every signed-in role reads windows. q matches the room code or name; roomId narrows to one room.
    @GetMapping("/windows")
    Object related(@SessionAttribute Actor actor, @RequestParam(defaultValue="") String q,
            @RequestParam(required=false) Long roomId,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        String like = "%" + q.strip() + "%";
        String from = "from windows w join rooms r on r.id=w.room_id where (r.code like ? or r.name like ?)";
        if (roomId == null)
            return Paging.page(db, "w.*", from, "r.code, w.weekday, w.id", List.of(like, like), page, size);
        return Paging.page(db, "w.*", from + " and w.room_id=?", "r.code, w.weekday, w.id",
                List.of(like, like, roomId), page, size);
    }

    @GetMapping("/windows/{id}")
    Object relatedDetail(@SessionAttribute Actor actor, @PathVariable long id) {
        return Rows.camel(store.row("select * from windows where id=?",id));
    }

    @PostMapping("/windows")
    @Allow("admin")
    Object addRelated(@SessionAttribute Actor actor, @RequestBody Map<String,Object> body) {
        throw Problem.exercise("T16");
    }

    @PutMapping("/windows/{id}")
    @Allow("admin")
    @Transactional
    Object updateRelated(@SessionAttribute Actor actor, @PathVariable long id, @RequestBody TrackStore.Change input) {
        var current=store.row("select * from windows where id=? for update",id);
        store.change(id,current,input);
        store.audit(actor,"windows",id,"EDIT",0);
        return relatedDetail(actor,id);
    }

    @PostMapping("/bookings")
    @Allow("employee")
    Object submit(@SessionAttribute Actor actor, @RequestBody Map<String,Object> body) {
        throw Problem.exercise("T19");
    }

    @GetMapping("/bookings")
    Object scoped(@SessionAttribute Actor actor) {
        // T24: fail closed until a role-scoped query is implemented.
        throw Problem.exercise("T24");
    }

    @PostMapping("/bookings/{id}/confirm")
    @Transactional
    Object decide(@SessionAttribute Actor actor, @PathVariable long id) {
        // T23: add and test a server role check here before enabling the action.
        // T20: lock with store.lockOpen(id) and store.schedule(roomId), check eligibility and overlap,
        //      then call store.writeDecision(lockedBooking, actor).
        throw Problem.exercise("T20");
    }

    record NoteInput(String reason) {}
    @PostMapping("/bookings/{id}/decline")
    @Allow("coordinator")
    @Transactional
    Object other(@SessionAttribute Actor actor, @PathVariable long id, @RequestBody NoteInput input) {
        store.other(id, actor, input.reason());
        store.audit(actor,"bookings",id,"DECLINED",0);
        return Rows.camel(store.row("select * from bookings where id=?",id));
    }

    @GetMapping("/events")
    @Allow({"admin","auditor"})
    Object events(@SessionAttribute Actor actor) {
        return Rows.camel(db.queryForList("select * from events order by occurred_at desc,id desc limit 100"));
    }
}
