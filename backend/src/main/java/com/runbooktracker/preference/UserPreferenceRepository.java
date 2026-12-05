package com.runbooktracker.preference;

import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence for {@link UserPreference}. */
public interface UserPreferenceRepository extends JpaRepository<UserPreference, String> {}
