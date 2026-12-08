package com.loschicharros.api.people.dto;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Teléfono de una persona (contrato OpenAPI, {@code Phone}): opcional, con prefijo {@code +} si
 * quiere, y de 9 a 19 cifras o espacios. Vacío vale: se guarda como {@code null}.
 */
@Documented
@Constraint(validatedBy = {})
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@ReportAsSingleViolation
@Size(max = 20)
@Pattern(regexp = "^\\s*(\\+?[0-9 ]{9,19})?\\s*$")
public @interface Phone {

  String message() default "Escribe el teléfono con sus cifras, por ejemplo 612 345 678";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
