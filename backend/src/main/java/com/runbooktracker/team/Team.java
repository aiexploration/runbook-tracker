package com.runbooktracker.team;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;

/** A team that owns runbook steps, with the colour used for its rows and upcoming bars. */
@Entity
@Table(name = "team")
public class Team {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true)
  private String name;

  @Column(nullable = false)
  private String colour;

  @Column(name = "display_order", nullable = false)
  private int displayOrder;

  @Column(name = "oncall_contact")
  private String oncallContact;

  protected Team() {}

  public Team(String name, String colour, int displayOrder) {
    this.name = Objects.requireNonNull(name);
    changeColour(colour);
    this.displayOrder = displayOrder;
  }

  /** Changes the team colour. Accepts only #RRGGBB so the UI can always render it. */
  public void changeColour(String newColour) {
    if (newColour == null || !newColour.matches("^#[0-9A-Fa-f]{6}$")) {
      throw new IllegalArgumentException("Colour must be #RRGGBB, was " + newColour);
    }
    this.colour = newColour.toUpperCase();
  }

  public Long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getColour() {
    return colour;
  }

  public int getDisplayOrder() {
    return displayOrder;
  }

  public String getOncallContact() {
    return oncallContact;
  }

  public void setOncallContact(String oncallContact) {
    this.oncallContact = oncallContact;
  }
}
