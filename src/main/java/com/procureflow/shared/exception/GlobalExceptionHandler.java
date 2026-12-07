package com.procureflow.shared.exception;

import java.util.stream.Collectors;

import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.procureflow.identity.exception.InvalidRefreshTokenException;
import com.procureflow.purchasing.exception.InvalidPurchaseOrderDataException;
import com.procureflow.purchasing.exception.InvalidPurchaseOrderStateException;
import com.procureflow.purchasing.exception.PurchaseOrderNotFoundException;
import com.procureflow.payables.exception.DuplicateSupplierInvoiceException;
import com.procureflow.payables.exception.InvalidInvoiceDataException;
import com.procureflow.payables.exception.InvalidInvoiceStateException;
import com.procureflow.payables.exception.PaymentNotFoundException;
import com.procureflow.payables.exception.SupplierInvoiceNotFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(SupplierNotFoundException.class)
    public ProblemDetail handleSupplierNotFound(SupplierNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(DuplicateTaxIdException.class)
    public ProblemDetail handleDuplicateTaxId(DuplicateTaxIdException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {

        String errors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining(", "));

        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleConstraintViolation(ConstraintViolationException ex) {
        String errors = ex.getConstraintViolations().stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .collect(Collectors.joining(", "));
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, errors);
    }

    @ExceptionHandler(InvalidRefreshTokenException.class)
    public ProblemDetail handleInvalidRefreshToken(InvalidRefreshTokenException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, ex.getMessage());
        problem.setTitle("Invalid refresh token");
        return problem;
    }

    @ExceptionHandler(PurchaseOrderNotFoundException.class)
    public ProblemDetail handlePurchaseOrderNotFound(PurchaseOrderNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(InvalidPurchaseOrderStateException.class)
    public ProblemDetail handleInvalidPurchaseOrderState(InvalidPurchaseOrderStateException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(InvalidPurchaseOrderDataException.class)
    public ProblemDetail handleInvalidPurchaseOrderData(InvalidPurchaseOrderDataException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(SupplierInvoiceNotFoundException.class)
    public ProblemDetail handleSupplierInvoiceNotFound(SupplierInvoiceNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(PaymentNotFoundException.class)
    public ProblemDetail handlePaymentNotFound(PaymentNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(DuplicateSupplierInvoiceException.class)
    public ProblemDetail handleDuplicateSupplierInvoice(DuplicateSupplierInvoiceException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(InvalidInvoiceStateException.class)
    public ProblemDetail handleInvalidInvoiceState(InvalidInvoiceStateException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(InvalidInvoiceDataException.class)
    public ProblemDetail handleInvalidInvoiceData(InvalidInvoiceDataException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

}
