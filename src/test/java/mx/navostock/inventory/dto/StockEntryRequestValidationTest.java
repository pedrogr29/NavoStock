package mx.navostock.inventory.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StockEntryRequestValidationTest {

    @Test
    @DisplayName("HU-06 CA2: una cantidad vacía, 0 o negativa se rechaza")
    void cantidadInvalidaSeRechaza() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();

            assertThat(validator.validate(new StockEntryRequest(1L, null, null))).hasSize(1);
            assertThat(validator.validate(new StockEntryRequest(1L, 0, null))).hasSize(1);
            assertThat(validator.validate(new StockEntryRequest(1L, -3, null))).hasSize(1);
            assertThat(validator.validate(new StockEntryRequest(1L, 10, "Factura 1520"))).isEmpty();
        }
    }
}
