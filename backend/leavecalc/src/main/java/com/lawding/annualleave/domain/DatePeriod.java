package com.lawding.annualleave.domain;

import java.time.LocalDate;

public record DatePeriod(
    LocalDate startDate,
    LocalDate endDate) {

    public DatePeriod minusEndDateDays(long days) {
        return new DatePeriod(startDate, endDate.minusDays(days));
    }
}
