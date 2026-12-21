package com.onclass.persona.domain.exception;

import com.onclass.persona.domain.enums.TechnicalMessage;
import lombok.Getter;

@Getter
public class TechnicalException extends RuntimeException {

    private final transient TechnicalMessage technicalMessage;

    public TechnicalException(TechnicalMessage technicalMessage) {
        super(technicalMessage.getMessage());
        this.technicalMessage = technicalMessage;
    }
}
