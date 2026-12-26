package com.ehub.repository.dashboard;

import java.time.LocalDate;

public record ActivityCountRow(LocalDate date, String metric, long count) {}
