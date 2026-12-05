package com.runbooktracker.team;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TeamTest {

  @Test
  void normalisesColourToUppercase() {
    Team team = new Team("Infra", "#85b7eb", 0);

    assertThat(team.getColour()).isEqualTo("#85B7EB");
  }

  @ParameterizedTest
  @ValueSource(strings = {"85B7EB", "#85B7E", "#GGGGGG", "red", ""})
  void rejectsColoursThatAreNotHex(String colour) {
    assertThatThrownBy(() -> new Team("Infra", colour, 0))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
