package org.vaadin.firitin;

import org.junit.jupiter.api.Test;
import org.vaadin.firitin.components.DynamicFileDownloader;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

import static java.nio.charset.StandardCharsets.UTF_8;

public class Junit {

    @Test
    public void test() {
        /*
         * 764799099074L 1427746932000L
         */

        long utc = LocalDate.of(2001, 1, 1).atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli();
        System.out.println(utc);

        Instant instant = Instant.ofEpochMilli(utc);
        System.out.println(instant);

        Instant minus = Instant.now().minus(10 * 365, ChronoUnit.DAYS);
    }

}