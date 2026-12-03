package com.hellobizusa.directory.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class CsvParserTest {
    private static List<List<String>> parse(String s) {
        return BulkImportService.parse(new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void handlesQuotesCommasNewlinesAndBom() {
        var rows = parse("﻿name,city\r\n\"Café, \"\"Best\"\"\",\"Phoenix\nAZ\"\nPlain,Mesa");
        assertThat(rows).hasSize(3);
        assertThat(rows.get(0)).containsExactly("name", "city");
        assertThat(rows.get(1)).containsExactly("Café, \"Best\"", "Phoenix\nAZ");
        assertThat(rows.get(2)).containsExactly("Plain", "Mesa");
    }

    @Test
    void keepsEmptyCells() {
        assertThat(parse("a,,c\n").get(0)).containsExactly("a", "", "c");
    }
}
