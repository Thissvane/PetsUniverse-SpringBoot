package com.example.petsuniverse.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.LocalDate;

public class MayorEdadValidator implements ConstraintValidator<MayorEdad, LocalDate> {
    @Override
    public boolean isValid(LocalDate fechaNacimiento, ConstraintValidatorContext context) {
        return fechaNacimiento == null
                || !fechaNacimiento.plusYears(18).isAfter(LocalDate.now());
    }
}
