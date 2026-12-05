package com.runbooktracker.runbook;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.Objects;

/** A logical group of steps within a runbook, for example "DB migration". */
@Entity
@Table(name = "phase")
public class Phase {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "runbook_id")
  private Runbook runbook;

  @Column(nullable = false)
  private String name;

  @Column(nullable = false)
  private int seq;

  protected Phase() {}

  public Phase(Runbook runbook, String name, int seq) {
    this.runbook = Objects.requireNonNull(runbook);
    this.name = Objects.requireNonNull(name);
    this.seq = seq;
  }

  public Long getId() {
    return id;
  }

  public Runbook getRunbook() {
    return runbook;
  }

  public String getName() {
    return name;
  }

  public int getSeq() {
    return seq;
  }
}
