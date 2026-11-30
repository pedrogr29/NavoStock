package mx.navostock.product.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.util.Set;
import mx.navostock.product.model.UnitOfMeasure;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProductRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    @Test
    @DisplayName("HU-02 CA3: falta un campo obligatorio y se señala cuál")
    void faltaCampoObligatorio() {
        ProductRequest request = new ProductRequest("", "7501055300075", 2L, UnitOfMeasure.PIECE,
                new BigDecimal("16.50"), new BigDecimal("20.00"), null, false);

        Set<ConstraintViolation<ProductRequest>> violations = validator.validate(request);

        assertThat(violations).extracting(violation -> violation.getPropertyPath().toString())
                .containsExactly("name");
    }

    @Test
    void solicitudCompletaEsValida() {
        ProductRequest request = new ProductRequest("Coca-Cola 600 ml", "7501055300075", 2L, UnitOfMeasure.PIECE,
                new BigDecimal("16.50"), new BigDecimal("20.00"), 12, false);

        assertThat(validator.validate(request)).isEmpty();
    }
}
