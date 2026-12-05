package com.runbooktracker.common;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Proves the JSON error shape and stable codes for Spring MVC's own exceptions. */
class GlobalExceptionHandlerWebTest {

  private MockMvc mvc;

  @BeforeEach
  void setUp() {
    LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
    validator.afterPropertiesSet();
    Clock clock = Clock.fixed(Instant.parse("2026-12-04T10:00:00Z"), ZoneOffset.UTC);
    mvc =
        MockMvcBuilders.standaloneSetup(new DummyController())
            .setControllerAdvice(new GlobalExceptionHandler(clock))
            .setValidator(validator)
            .build();
  }

  @Test
  void malformedJsonIs400MalformedBody() throws Exception {
    mvc.perform(post("/dummy").contentType(MediaType.APPLICATION_JSON).content("{not json"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("MALFORMED_BODY"))
        .andExpect(jsonPath("$.timestamp").value("2026-12-04T10:00:00Z"));
  }

  @Test
  void beanValidationIs400WithFieldDetails() throws Exception {
    mvc.perform(post("/dummy").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
        .andExpect(jsonPath("$.details[0]").value(startsWith("name:")));
  }

  @Test
  void typeMismatchNamesTheParameterWithoutJavaTypes() throws Exception {
    mvc.perform(get("/dummy").param("count", "lots"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("BAD_PARAMETER"))
        .andExpect(jsonPath("$.message").value("Value of 'count' is not valid"));
  }

  @Test
  void missingParameterIs400() throws Exception {
    mvc.perform(get("/dummy"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("BAD_PARAMETER"))
        .andExpect(jsonPath("$.message").value("Parameter 'count' is required"));
  }

  @Test
  void missingHeaderIs400() throws Exception {
    mvc.perform(get("/dummy/header"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("BAD_PARAMETER"));
  }

  @Test
  void headerConstraintIs400ValidationFailed() throws Exception {
    mvc.perform(get("/dummy/header").header("X-User", "x".repeat(121)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
  }

  @Test
  void wrongMethodIs405() throws Exception {
    mvc.perform(delete("/dummy"))
        .andExpect(status().isMethodNotAllowed())
        .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
  }

  @Test
  void wrongContentTypeIs415() throws Exception {
    mvc.perform(post("/dummy").contentType(MediaType.TEXT_PLAIN).content("hi"))
        .andExpect(status().isUnsupportedMediaType())
        .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
  }

  @Test
  void unexpectedErrorIs500WithoutInternals() throws Exception {
    mvc.perform(get("/dummy/boom"))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
        .andExpect(jsonPath("$.message").value("Something went wrong"));
  }

  record Body(@NotBlank String name) {}

  @RestController
  static class DummyController {

    @PostMapping("/dummy")
    String create(@Valid @RequestBody Body body) {
      return body.name();
    }

    @GetMapping("/dummy")
    int count(@RequestParam int count) {
      return count;
    }

    @GetMapping("/dummy/header")
    String header(@RequestHeader("X-User") @NotBlank @Size(max = 120) String user) {
      return user;
    }

    @GetMapping("/dummy/boom")
    String boom() {
      throw new IllegalStateException("database password is hunter2");
    }
  }
}
