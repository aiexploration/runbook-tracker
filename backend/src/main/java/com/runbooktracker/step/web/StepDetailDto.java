package com.runbooktracker.step.web;

/** A step together with the runbook's own text for it. */
public record StepDetailDto(
    StepDto step, String description, String instructions, String rollback) {}
