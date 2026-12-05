package com.runbooktracker.preference;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence for {@link StatusStyle}. */
public interface StatusStyleRepository extends JpaRepository<StatusStyle, Long> {

  List<StatusStyle> findBySkin(Skin skin);
}
