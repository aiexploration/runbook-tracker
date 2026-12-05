package com.runbooktracker.preference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.runbooktracker.common.InvalidRequestException;
import com.runbooktracker.common.SupportedZone;
import com.runbooktracker.preference.PreferenceDtos.PreferencesDto;
import com.runbooktracker.preference.PreferenceDtos.StatusStyleDto;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PreferenceServiceIntegrationTest {

  @Autowired private PreferenceService service;

  @Test
  void seededStylesMatchTheDefaultsForBothSkins() {
    for (Skin skin : Skin.values()) {
      assertThat(service.statusStyles(skin))
          .hasSize(StyledStatus.values().length)
          .allSatisfy(
              s -> {
                assertThat(s.fill()).isEqualTo(s.status().defaultFor(skin).fill());
                assertThat(s.text()).isEqualTo(s.status().defaultFor(skin).text());
              });
    }
  }

  @Test
  void changingOneSkinLeavesTheOtherAlone() {
    service.updateStatusStyles(
        Skin.DARK, List.of(new StatusStyleDto(StyledStatus.STARTED, "#112233", "#aabbcc")));

    assertThat(service.statusStyles(Skin.DARK))
        .filteredOn(s -> s.status() == StyledStatus.STARTED)
        .singleElement()
        .satisfies(s -> assertThat(s.text()).isEqualTo("#AABBCC"));
    assertThat(service.statusStyles(Skin.LIGHT))
        .filteredOn(s -> s.status() == StyledStatus.STARTED)
        .singleElement()
        .satisfies(s -> assertThat(s.fill()).isEqualTo("#FFD8A8"));
  }

  @Test
  void resetRestoresDefaults() {
    service.updateStatusStyles(
        Skin.LIGHT, List.of(new StatusStyleDto(StyledStatus.FAILED, "#000000", "#000000")));

    service.resetStatusStyles(Skin.LIGHT);

    assertThat(service.statusStyles(Skin.LIGHT))
        .filteredOn(s -> s.status() == StyledStatus.FAILED)
        .singleElement()
        .satisfies(s -> assertThat(s.fill()).isEqualTo("#8E1F1F"));
  }

  @Test
  void newUserGetsDefaults() {
    assertThat(service.preferences("new.person"))
        .isEqualTo(new PreferencesDto(SupportedZone.UTC, 8, 30, Skin.LIGHT));
  }

  @Test
  void savedPreferencesComeBack() {
    service.savePreferences("r.patel", new PreferencesDto(SupportedZone.IST, 12, 15, Skin.DARK));

    assertThat(service.preferences("r.patel"))
        .isEqualTo(new PreferencesDto(SupportedZone.IST, 12, 15, Skin.DARK));
  }

  @Test
  void unsupportedGridIsRejected() {
    assertThatThrownBy(
            () ->
                service.savePreferences(
                    "r.patel", new PreferencesDto(SupportedZone.UTC, 8, 20, Skin.LIGHT)))
        .isInstanceOf(InvalidRequestException.class);
  }
}
