package academy;

import jakarta.persistence.*;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;

// A complete read-only example. Follow the path from the browser to a tenant table.
@Entity
@Table(name="practice_notes")
class Note {
    @Id Long id;
    @Column(nullable=false) String title;
    protected Note() {}
}
interface NoteRepository extends JpaRepository<Note,Long> {
    List<Note> findAllByOrderByIdAsc();
}
record NoteView(long id, String title) {}

@Service
class NoteService {
    private final NoteRepository repository;
    NoteService(NoteRepository repository) { this.repository = repository; }
    List<NoteView> list() {
        return repository.findAllByOrderByIdAsc().stream()
                .map(n -> new NoteView(n.id,n.title)).toList();
    }
}
@RestController
class Example {
    private final NoteService service;
    Example(NoteService service) { this.service = service; }
    @GetMapping("/api/example")
    List<NoteView> notes() { return service.list(); }
}
