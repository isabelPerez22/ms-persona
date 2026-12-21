package com.onclass.persona.domain.exception;

import com.onclass.persona.domain.enums.TechnicalMessage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

class BusinessExceptionTest {

    @Test
    void shouldExposeTechnicalMessageAndUseItsMessage() {
        TechnicalMessage tm = TechnicalMessage.PERSONA_ALREADY_EXISTS;

        BusinessException exception = new BusinessException(tm);

        assertSame(tm, exception.getTechnicalMessage());
        assertEquals(tm.getMessage(), exception.getMessage());
        assertInstanceOf(RuntimeException.class, exception);
    }
}
