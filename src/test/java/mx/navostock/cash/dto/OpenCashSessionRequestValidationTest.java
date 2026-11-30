package mx.navostock.cash.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OpenCashSessionRequestValidationTest {

    @Test
    @DisplayName("HU-04 CA3: fondo vacío o negativo se rechaza")
    void fondoVacioONegativoSeRechaza() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();

            assertThat(validator.validate(new OpenCashSessionRequest(null))).hasSize(1);
            assertThat(validator.validate(new OpenCashSessionRequest(new BigDecimal("-1")))).hasSize(1);
            assertThat(validator.validate(new OpenCashSessionRequest(BigDecimal.ZERO))).isEmpty();
        }
    }
}
