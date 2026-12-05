package com.runbooktracker.team;

import java.util.List;

/** Default team colours, handed out in order to teams created by an import. */
final class TeamColourPalette {

  private static final List<String> COLOURS =
      List.of(
          "#85B7EB", "#AFA9EC", "#5DCAA5", "#F0997B", "#ED93B1", "#97C459", "#FAC775", "#B4B2A9",
          "#7FB3D5", "#C39BD3", "#76D7C4", "#F5B041", "#EC7063", "#58D68D", "#AAB7B8");

  private TeamColourPalette() {}

  static String colourFor(int index) {
    return COLOURS.get(Math.floorMod(index, COLOURS.size()));
  }
}
