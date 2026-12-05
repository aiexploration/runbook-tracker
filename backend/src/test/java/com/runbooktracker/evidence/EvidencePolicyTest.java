package com.runbooktracker.evidence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.runbooktracker.common.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class EvidencePolicyTest {

  private final EvidencePolicy policy = new EvidencePolicy();

  @ParameterizedTest
  @CsvSource({
    "failover.LOG,       text/plain",
    "lag.png,            image/png",
    "report.pdf,         application/pdf",
    "counts.xlsx,        application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
  })
  void allowedTypesGetTheirContentType(String name, String type) {
    assertThat(policy.contentTypeFor(name)).isEqualTo(type);
  }

  @ParameterizedTest
  @ValueSource(strings = {"run.sh", "page.html", "image.svg", "noextension", "app.exe"})
  void otherTypesAreRejected(String name) {
    assertThatThrownBy(() -> policy.contentTypeFor(name))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void cleanNameStripsPathsAndControlCharacters() {
    assertThat(policy.cleanName("C:\\Users\\rp\\..\\lag\n.png")).isEqualTo("lag.png");
    assertThat(policy.cleanName("../../etc/passwd.txt")).isEqualTo("passwd.txt");
  }

  @Test
  void cleanNameKeepsTheEndOfVeryLongNames() {
    String name = "a".repeat(300) + ".png";

    assertThat(policy.cleanName(name)).hasSize(EvidencePolicy.MAX_NAME).endsWith(".png");
  }

  @Test
  void emptyNameIsRejected() {
    assertThatThrownBy(() -> policy.cleanName("  ")).isInstanceOf(InvalidRequestException.class);
  }
}
