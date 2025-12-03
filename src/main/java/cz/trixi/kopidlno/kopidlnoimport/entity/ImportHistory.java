package cz.trixi.kopidlno.kopidlnoimport.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "import_history")
@Getter
@Setter
public class ImportHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private LocalDateTime startTime;

    private LocalDateTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ImportStatus status;

    private String contentHash;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    public enum ImportStatus {
        STARTED,
        SUCCESS,
        FAILED
    }
}