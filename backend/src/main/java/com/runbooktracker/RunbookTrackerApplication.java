package com.runbooktracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point for the Runbook Tracker REST service. */
@SpringBootApplication
public class RunbookTrackerApplication {

  public static void main(String[] args) {
    SpringApplication.run(RunbookTrackerApplication.class, args);
  }
}
