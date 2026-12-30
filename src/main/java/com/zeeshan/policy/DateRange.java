package com.zeeshan.policy;

import java.time.LocalDate;

/**
 * Both days are included.
 */
record DateRange(LocalDate from, LocalDate to) {
}
