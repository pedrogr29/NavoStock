package mx.navostock.sale.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class SaleRequestValidationTest {

    @Test
    void carritoVacioCantidadInvalidaYPagoFaltanteSeRechazan() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            BigDecimal cien = new BigDecimal("100");

            assertThat(validator.validate(new SaleRequest(List.of(), cien))).hasSize(1);
            assertThat(validator.validate(new SaleRequest(List.of(new SaleItemRequest(1L, 0)), cien))).hasSize(1);
            assertThat(validator.validate(new SaleRequest(List.of(new SaleItemRequest(1L, 2)), null))).hasSize(1);
            assertThat(validator.validate(new SaleRequest(List.of(new SaleItemRequest(1L, 2)), cien))).isEmpty();
        }
    }
}
