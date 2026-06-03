package com.asteroidalert.asteroidalert.infrastructure.persistence.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "users")
@Getter
@Setter
@AllArgsConstructor
@Builder
public class UserEntity {

    @Id
    @Column(nullable = false, length = 36)
    private String id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, length = 20)
    private String role;

    @Column(name = "team_id", nullable = false, length = 36)
    private String teamId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    private List<SearchHistoryEntity> searches = new ArrayList<>();

    // Constructor vacío requerido por JPA
    protected UserEntity() {}

    public UserEntity(String id, String name, String email,
                      String password, String role, String teamId, List<SearchHistoryEntity> searches) {
        this.id        = id;
        this.name      = name;
        this.email     = email;
        this.password  = password;
        this.role      = role;
        this.teamId    = teamId;
        this.createdAt = LocalDateTime.now();
        this.searches = searches;
    }

    public String getId()       { return id; }
    public String getName()     { return name; }
    public String getEmail()    { return email; }
    public String getPassword() { return password; }
    public String getRole()     { return role; }
    public String getTeamId()   { return teamId; }
    public List<SearchHistoryEntity> getsearches() {return searches; }
}
