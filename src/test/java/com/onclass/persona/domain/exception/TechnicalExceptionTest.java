package com.onclass.persona.domain.exception;

import com.onclass.persona.domain.enums.TechnicalMessage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

class TechnicalExceptionTest {

    @Test
    void shouldExposeTechnicalMessageAndUseItsMessage() {
        TechnicalMessage tm = TechnicalMessage.BOOTCAMP_SERVICE_ERROR;

        TechnicalException exception = new TechnicalException(tm);

        assertSame(tm, exception.getTechnicalMessage());
        assertEquals(tm.getMessage(), exception.getMessage());
        assertInstanceOf(RuntimeException.class, exception);
    }
}
