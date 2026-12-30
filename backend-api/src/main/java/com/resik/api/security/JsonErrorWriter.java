package com.resik.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Menulis error dari lapisan filter dengan format JSON yang sama seperti GlobalExceptionHandler. */
public final class JsonErrorWriter {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonErrorWriter() { }

    public static void write(HttpServletResponse response, int status, String error, String kode) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "GAGAL");
        body.put("error", error);
        if (kode != null) body.put("kode", kode);
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        MAPPER.writeValue(response.getWriter(), body);
    }
}
