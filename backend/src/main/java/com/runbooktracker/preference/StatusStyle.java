package com.runbooktracker.preference;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** The colours of one status in one skin. */
@Entity
@Table(name = "status_style")
public class StatusStyle {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Skin skin;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private StyledStatus status;

  @Column(nullable = false)
  private String fill;

  @Column(name = "text_colour", nullable = false)
  private String textColour;

  protected StatusStyle() {}

  public StatusStyle(Skin skin, StyledStatus status, String fill, String textColour) {
    this.skin = skin;
    this.status = status;
    recolour(fill, textColour);
  }

  /** Sets both colours. Each must be #RRGGBB. */
  public void recolour(String newFill, String newText) {
    this.fill = Colour.require(newFill);
    this.textColour = Colour.require(newText);
  }

  public Skin getSkin() {
    return skin;
  }

  public StyledStatus getStatus() {
    return status;
  }

  public String getFill() {
    return fill;
  }

  public String getTextColour() {
    return textColour;
  }
}
