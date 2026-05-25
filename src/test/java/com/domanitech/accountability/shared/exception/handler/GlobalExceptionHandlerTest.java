package com.domanitech.accountability.shared.exception.handler;

import com.domanitech.accountability.shared.exception.error.ErrorResponse;
import com.domanitech.accountability.shared.exception.http.BadRequestException;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.ConflictException.UnauthorizedException;
import com.domanitech.accountability.shared.exception.http.ForbiddenException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest  request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = new MockHttpServletRequest();
        request.setRequestURI("/api/test");
    }

    // ── resolveStatus for each BusinessException subtype ──────────────────────

    @Test
    void handleBaseException_forNotFoundException_returns404() {
        ResponseEntity<ErrorResponse> response =
                handler.handleBaseException(new NotFoundException("not found"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(404);
        assertThat(response.getBody().message()).isEqualTo("not found");
        assertThat(response.getBody().path()).isEqualTo("/api/test");
    }

    @Test
    void handleBaseException_forConflictException_returns409() {
        ResponseEntity<ErrorResponse> response =
                handler.handleBaseException(new ConflictException("conflict"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().status()).isEqualTo(409);
    }

    @Test
    void handleBaseException_forForbiddenException_returns403() {
        ResponseEntity<ErrorResponse> response =
                handler.handleBaseException(new ForbiddenException("forbidden"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody().status()).isEqualTo(403);
    }

    @Test
    void handleBaseException_forBadRequestException_returns400() {
        ResponseEntity<ErrorResponse> response =
                handler.handleBaseException(new BadRequestException("bad input"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().status()).isEqualTo(400);
    }

    @Test
    void handleBaseException_forUnauthorizedException_returns401() {
        ResponseEntity<ErrorResponse> response =
                handler.handleBaseException(new UnauthorizedException("unauthorized"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody().status()).isEqualTo(401);
    }

    // ── timestamp and path are always present ─────────────────────────────────

    @Test
    void handleBaseException_responseBodyHasTimestampAndPath() {
        ResponseEntity<ErrorResponse> response =
                handler.handleBaseException(new NotFoundException("any"), request);

        assertThat(response.getBody().timestamp()).isNotNull();
        assertThat(response.getBody().path()).isEqualTo("/api/test");
    }

    // ── unexpected exceptions ─────────────────────────────────────────────────

    @Test
    void handleUnexpected_returns500() {
        ResponseEntity<ErrorResponse> response =
                handler.handleUnexpected(new RuntimeException("boom"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().status()).isEqualTo(500);
        assertThat(response.getBody().message()).doesNotContain("boom");
    }

    @Test
    void handleUnexpected_hidesInternalDetails() {
        ResponseEntity<ErrorResponse> response =
                handler.handleUnexpected(new RuntimeException("secret db error"), request);

        assertThat(response.getBody().message()).doesNotContain("secret db error");
    }
}
