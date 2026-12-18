package com.resik.api.config;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleMalformedJsonBody_mengembalikan400TanpaCrash() {
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException("Invalid JSON", (HttpInputMessage) null);
        ResponseEntity<Map<String, Object>> res = handler.handleMalformedBody(ex);

        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
        assertEquals("GAGAL", res.getBody().get("status"));
        assertTrue(res.getBody().get("error").toString().contains("JSON"));
    }

    @Test
    void handleTypeMismatchDanMissingParam_mengembalikan400() {
        MethodArgumentTypeMismatchException mismatch = new MethodArgumentTypeMismatchException(
                "abc", Long.class, "id", null, new NumberFormatException("For input string: \"abc\""));
        ResponseEntity<Map<String, Object>> res1 = handler.handleTypeMismatch(mismatch);
        assertEquals(HttpStatus.BAD_REQUEST, res1.getStatusCode());
        assertTrue(res1.getBody().get("error").toString().contains("id"));

        MissingServletRequestParameterException missing = new MissingServletRequestParameterException("q", "String");
        ResponseEntity<Map<String, Object>> res2 = handler.handleMissingParam(missing);
        assertEquals(HttpStatus.BAD_REQUEST, res2.getStatusCode());
        assertTrue(res2.getBody().get("error").toString().contains("q"));
    }

    @Test
    void handleDataIntegrityDanFallback_menjagaResponJsonTerstruktur() {
        ResponseEntity<Map<String, Object>> fkRes = handler.handleDataIntegrity(
                new DataIntegrityViolationException("FK constraint"));
        assertEquals(HttpStatus.CONFLICT, fkRes.getStatusCode());
        assertEquals("GAGAL", fkRes.getBody().get("status"));

        ResponseEntity<Map<String, Object>> fallbackRes = handler.handleFallback(new Exception("unexpected"));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, fallbackRes.getStatusCode());
        assertEquals("GAGAL", fallbackRes.getBody().get("status"));
        assertFalse(fallbackRes.getBody().get("error").toString().contains("unexpected"));
    }
}
