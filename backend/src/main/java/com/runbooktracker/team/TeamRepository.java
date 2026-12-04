package com.runbooktracker.team;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence for {@link Team}. */
public interface TeamRepository extends JpaRepository<Team, Long> {

  Optional<Team> findByNameIgnoreCase(String name);

  List<Team> findAllByOrderByDisplayOrderAscNameAsc();
}
